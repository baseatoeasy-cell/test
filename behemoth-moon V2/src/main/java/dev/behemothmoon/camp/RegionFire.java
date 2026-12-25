package dev.behemothmoon.camp;

import dev.behemothmoon.registry.CampFarm;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * v2.29.0 - the three regional camp fires (Alexandre's board 01, catalogue rows feu_val / feu_croissants / feu_legion):
 * <ul>
 * <li>Like a campfire with more places and quicker: the Vale's 6 at twice the speed, the Crescents' 6 at twice, the
 * Legion's 8 at four times. A food with a campfire recipe is put on a free place (right-click); bare-handed, a cooked
 * portion is taken back (it stays on the fire until then). Every food on it is shown.</li>
 * <li>Its region's ingredient charges it: one pollen of jade / lunar silver ingot / sanguinite ingot = 8 meals, at most
 * 32 in store. Each portion cooked while charged spends one and is marked by the region (its data kept; marked portions
 * do not stack with others); eaten, it gives its bonus: the Vale Regeneration II 10 s, the Crescents Night Vision and
 * Water Breathing 180 s, the Legion Fire Resistance 180 s. At zero it goes on cooking as a plain fire.</li>
 * <li>Its aura, checked once a second, never raising a stronger effect: the Vale Regeneration I within 8 blocks to whoever
 * has neither dealt nor taken damage for 10 s, the Crescents Night Vision within 10 (renewed early enough never to
 * flicker), the Legion Fire Resistance within 8.</li>
 * <li>Put out with water or a shovel, lit again with a flint and steel or a fire charge; put out, it cooks nothing,
 * gives no aura, no light, no sound.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = dev.behemothmoon.BehemothMoon.MOD_ID)
public final class RegionFire {

    public static final String MARK = "behemothmoon_feu";

    public enum Region {
        VAL("val", 6, 2, 8, () -> ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", "pollen_jade")),
                MobEffects.REGENERATION, ChatFormatting.GREEN),
        CROISSANTS("croissants", 6, 2, 10, () -> ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", "lunar_silver_ingot")),
                MobEffects.NIGHT_VISION, ChatFormatting.LIGHT_PURPLE),
        LEGION("legion", 8, 4, 8, () -> ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", "sanguinite_ingot")),
                MobEffects.FIRE_RESISTANCE, ChatFormatting.RED);

        public final String id;
        public final int places;
        public final int speed;
        public final int radius;
        private final Supplier<Item> charge;
        public final MobEffect aura;
        public final ChatFormatting color;

        Region(String id, int places, int speed, int radius, Supplier<Item> charge, MobEffect aura, ChatFormatting color) {
            this.id = id;
            this.places = places;
            this.speed = speed;
            this.radius = radius;
            this.charge = charge;
            this.aura = aura;
            this.color = color;
        }

        public Item charge() {
            return charge.get();
        }

        static Region of(String id) {
            for (Region r : values()) {
                if (r.id.equals(id)) {
                    return r;
                }
            }
            return null;
        }

        /** The marked meal's bonus, once eaten. */
        void bonus(LivingEntity e) {
            switch (this) {
                case VAL -> e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                case CROISSANTS -> {
                    e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 3600, 0));
                }
                case LEGION -> e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600, 0));
            }
        }
    }

    public static final int PER_CHARGE = 8;
    public static final int MAX_CHARGE = 32;
    private static final Map<UUID, Long> LAST_FIGHT = new HashMap<>();

    private RegionFire() {
    }

    // ---------------------------------------------------------------- the block

    public static class FireBlock extends BaseEntityBlock {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 7, 16);
        public final Region region;

        public FireBlock(Region region, Properties p) {
            super(p);
            this.region = region;
            registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(LIT, FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new FireEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type, CampFarm.FEU_BE.get(), (l, p, s, be) -> be.serverTick(s));
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof FireEntity fire)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            boolean lit = state.getValue(LIT);
            if (lit && (held.is(Items.WATER_BUCKET) || held.getItem() instanceof net.minecraft.world.item.ShovelItem || held.canPerformAction(ToolActions.SHOVEL_FLATTEN))) {
                if (!level.isClientSide) {
                    douse(level, pos, state);
                    if (held.is(Items.WATER_BUCKET)) {
                        if (!player.getAbilities().instabuild) {
                            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                        }
                    } else {
                        held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!lit && (held.getItem() instanceof FlintAndSteelItem || held.getItem() instanceof FireChargeItem)) {
                if (!level.isClientSide) {
                    level.setBlock(pos, state.setValue(LIT, true), 11);
                    if (held.getItem() instanceof FireChargeItem) {
                        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                        if (!player.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                    } else {
                        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                        held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!held.isEmpty() && held.is(region.charge())) {
                if (!level.isClientSide) {
                    if (fire.charge + PER_CHARGE > MAX_CHARGE) {
                        player.displayClientMessage(Component.translatable("behemothmoon.feu.plein", fire.charge, MAX_CHARGE), true);
                    } else {
                        fire.charge += PER_CHARGE;
                        fire.changed();
                        if (!player.getAbilities().instabuild) {
                            held.shrink(1);
                        }
                        level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.35F, 1.6F);
                        ((ServerLevel) level).sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 12, 0.25, 0.25, 0.25, 0.02);
                        player.displayClientMessage(Component.translatable("behemothmoon.feu.charge", fire.charge, MAX_CHARGE), true);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!held.isEmpty()) {
                Optional<CampfireCookingRecipe> r = fire.recipe(held);
                if (r.isPresent()) {
                    if (!level.isClientSide) {
                        if (fire.place(player, player.getAbilities().instabuild ? held.copy() : held, r.get())) {
                            level.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.2F);
                        } else {
                            player.displayClientMessage(Component.translatable("behemothmoon.feu.complet"), true);
                        }
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                ItemStack taken = fire.takeReady();
                if (taken.isEmpty()) {
                    player.displayClientMessage(Component.translatable("behemothmoon.feu.etat", fire.charge, MAX_CHARGE, fire.cooking()), true);
                } else {
                    if (!player.getInventory().add(taken)) {
                        player.drop(taken, false);
                    }
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.1F);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        static void douse(Level level, BlockPos pos, BlockState state) {
            level.setBlock(pos, state.setValue(LIT, false), 11);
            level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.25, 0.2, 0.25, 0.01);
            }
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof FireEntity fire) {
                Containers.dropContents(level, pos, fire.items);
            }
            super.onRemove(state, level, pos, next, moving);
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
            if (state.getValue(LIT) && e instanceof LivingEntity le && !EnchantmentHelper.hasFrostWalker(le) && !e.fireImmune()) {
                e.hurt(level.damageSources().inFire(), 1.0F);
            }
            super.entityInside(state, level, pos, e);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (!state.getValue(LIT)) {
                return;
            }
            if (r.nextInt(10) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                        0.5F + r.nextFloat(), r.nextFloat() * 0.7F + 0.6F, false);
            }
            if (r.nextInt(3) == 0) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.5 + r.nextDouble() / 3.0 * (r.nextBoolean() ? 1 : -1),
                        pos.getY() + 0.6 + r.nextDouble(), pos.getZ() + 0.5 + r.nextDouble() / 3.0 * (r.nextBoolean() ? 1 : -1), 0.0, 0.07, 0.0);
            }
            if (r.nextInt(4) == 0) {
                level.addParticle(region == Region.VAL ? ParticleTypes.HAPPY_VILLAGER : region == Region.CROISSANTS ? ParticleTypes.WITCH : ParticleTypes.LAVA,
                        pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.5, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.02, 0);
            }
        }
    }

    // ---------------------------------------------------------------- its block entity

    public static class FireEntity extends BlockEntity {
        public final NonNullList<ItemStack> items = NonNullList.withSize(8, ItemStack.EMPTY);
        private final int[] time = new int[8];
        private final int[] total = new int[8];
        public final boolean[] done = new boolean[8];
        public int charge;
        private int auraTick;

        public FireEntity(BlockPos pos, BlockState state) {
            super(CampFarm.FEU_BE.get(), pos, state);
        }

        public Region region() {
            return getBlockState().getBlock() instanceof FireBlock b ? b.region : Region.VAL;
        }

        Optional<CampfireCookingRecipe> recipe(ItemStack s) {
            if (level == null) {
                return Optional.empty();
            }
            return level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SimpleContainer(s), level);
        }

        boolean place(Player p, ItemStack held, CampfireCookingRecipe r) {
            for (int i = 0; i < region().places; i++) {
                if (items.get(i).isEmpty()) {
                    items.set(i, held.split(1));
                    time[i] = 0;
                    total[i] = Math.max(1, r.getCookingTime());
                    done[i] = false;
                    changed();
                    return true;
                }
            }
            return false;
        }

        ItemStack takeReady() {
            for (int i = 0; i < 8; i++) {
                if (done[i] && !items.get(i).isEmpty()) {
                    ItemStack s = items.get(i);
                    items.set(i, ItemStack.EMPTY);
                    done[i] = false;
                    changed();
                    return s;
                }
            }
            return ItemStack.EMPTY;
        }

        int cooking() {
            int n = 0;
            for (int i = 0; i < 8; i++) {
                if (!items.get(i).isEmpty() && !done[i]) {
                    n++;
                }
            }
            return n;
        }

        void serverTick(BlockState state) {
            if (!state.getValue(FireBlock.LIT)) {
                return;
            }
            Region reg = region();
            boolean changed = false;
            for (int i = 0; i < reg.places; i++) {
                ItemStack s = items.get(i);
                if (s.isEmpty() || done[i]) {
                    continue;
                }
                time[i] += reg.speed;
                if (time[i] >= total[i]) {
                    Optional<CampfireCookingRecipe> r = recipe(s);
                    ItemStack out = r.map(x -> x.assemble(new SimpleContainer(s), level.registryAccess())).orElse(s);
                    if (charge > 0 && out.isEdible()) {
                        out.getOrCreateTag().putString(MARK, reg.id);
                        charge--;
                    }
                    items.set(i, out);
                    done[i] = true;
                    changed = true;
                    level.playSound(null, worldPosition, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 0.8F);
                }
            }
            if (changed) {
                changed();
            }
            if (++auraTick >= 20) {
                auraTick = 0;
                aura(reg);
            }
        }

        private void aura(Region reg) {
            if (level.dimension() == dev.behemothmoon.kharzuul.Revanche.MONDE) {
                return; // (in the memory of the stone they are only light)
            }
            long now = level.getGameTime();
            AABB box = new AABB(worldPosition).inflate(reg.radius);
            double r2 = reg.radius * reg.radius;
            for (Player p : level.getEntitiesOfClass(Player.class, box, pl -> pl.isAlive() && !pl.isSpectator())) {
                if (p.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) > r2) {
                    continue;
                }
                MobEffectInstance cur = p.getEffect(reg.aura);
                switch (reg) {
                    case VAL -> {
                        // the Regeneration I of a potion: once its 100 ticks are gone, a new one (1 HP per 50 ticks)
                        if (cur == null && now - LAST_FIGHT.getOrDefault(p.getUUID(), -1000L) >= 200) {
                            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, true));
                        }
                    }
                    case CROISSANTS -> {
                        if (cur == null || cur.getAmplifier() == 0 && cur.getDuration() < 300) {
                            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, true, true));
                        }
                    }
                    case LEGION -> {
                        if (cur == null || cur.getAmplifier() == 0 && cur.getDuration() < 60) {
                            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, true));
                        }
                    }
                }
            }
        }

        public void changed() {
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            net.minecraft.world.ContainerHelper.saveAllItems(tag, items, true);
            tag.putIntArray("Time", time);
            tag.putIntArray("Total", total);
            byte[] d = new byte[8];
            for (int i = 0; i < 8; i++) {
                d[i] = (byte) (done[i] ? 1 : 0);
            }
            tag.putByteArray("Done", d);
            tag.putInt("Charge", charge);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            for (int i = 0; i < 8; i++) {
                items.set(i, ItemStack.EMPTY);
            }
            net.minecraft.world.ContainerHelper.loadAllItems(tag, items);
            int[] t = tag.getIntArray("Time");
            int[] n = tag.getIntArray("Total");
            byte[] d = tag.getByteArray("Done");
            for (int i = 0; i < 8; i++) {
                time[i] = i < t.length ? t[i] : 0;
                total[i] = i < n.length ? n[i] : 600;
                done[i] = i < d.length && d[i] != 0;
            }
            charge = tag.getInt("Charge");
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag t = new CompoundTag();
            saveAdditional(t);
            return t;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    // ---------------------------------------------------------------- the marked meals

    public static Region mark(ItemStack s) {
        CompoundTag t = s.getTag();
        return t == null || !t.contains(MARK) ? null : Region.of(t.getString(MARK));
    }

    @SubscribeEvent
    public static void eaten(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity().level().isClientSide) {
            return;
        }
        Region r = mark(e.getItem());
        if (r != null && e.getItem().isEdible()) {
            r.bonus(e.getEntity());
        }
    }

    @SubscribeEvent
    public static void fought(LivingHurtEvent e) {
        long now = e.getEntity().level().getGameTime();
        if (e.getEntity() instanceof Player p) {
            LAST_FIGHT.put(p.getUUID(), now);
            calm(p);
        }
        if (e.getSource().getEntity() instanceof Player p) {
            LAST_FIGHT.put(p.getUUID(), now);
            calm(p);
        }
    }

    /** The Vale's fire's Regeneration (I, 100 ticks at most) stops when its bearer fights. */
    private static void calm(Player p) {
        MobEffectInstance r = p.getEffect(MobEffects.REGENERATION);
        if (r != null && r.getAmplifier() == 0 && r.getDuration() <= 100 && r.isAmbient()) {
            p.removeEffect(MobEffects.REGENERATION);
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        Region r = mark(e.getItemStack());
        if (r != null) {
            List<Component> t = e.getToolTip();
            t.add(Component.translatable("behemothmoon.feu.marque." + r.id).withStyle(r.color));
        }
        if (e.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof FireBlock fb) {
            e.getToolTip().add(Component.translatable("behemothmoon.feu.info." + fb.region.id).withStyle(ChatFormatting.GRAY));
        }
    }
}
