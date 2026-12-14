package dev.behemothmoon.camp;

import dev.behemothmoon.creature.BehemoonCreature;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;

/**
 * v2.29.0 - the islands' drying rack (Alexandre's board 02, catalogue row sechoir): three hooks, each on its own, no fuel,
 * one product a cycle of 60 s.
 * <ul>
 * <li>A raw fish of Behemoon hung on a hook → a dried fish (its species kept): it feeds a little more than the cooked
 * one and fills much more.</li>
 * <li>On a dried fish hung, a Crescent kelp strip → a dried bait for that fish's species: in the off hand, the next
 * catch where that species can bite counts it twice as likely (one bait spent then).</li>
 * <li>On a dried fish hung, cooked Sautefaille meat → an island wolf's treat (heals a Loup des iles 6 HP, fed by hand).</li>
 * <li>On a dried fish hung, a spray bread → an islands' ration (8 hunger, 12 saturation).</li>
 * </ul>
 * Right-click bare-handed takes what is ready. The fish hang on the hooks as they really are.
 */
@Mod.EventBusSubscriber(modid = dev.behemothmoon.BehemothMoon.MOD_ID)
public final class Sechoir {

    public static final int HOOKS = 3;
    public static final int CYCLE = 1200;
    public static final String SPECIES = "espece";
    /** Behemoon's raw fish (the Vale's, the Crescent seas', the Scarlet Sea's). */
    static final Set<String> FISH = Set.of("truite_ilun_cru", "anguille_racines_cru", "deux_rames_cru", "poisson_jade_cru", "goujon_fronde_cru",
            "gobie_des_greves_cru", "hareng_de_brume_cru", "chabot_du_corail_cru", "fusant_amethyste_cru", "voilier_des_brisants_cru",
            "gobie_des_scories_cru", "hareng_de_braise_cru", "raie_des_cendres_cru", "anguille_des_events_cru");

    private Sechoir() {
    }

    static boolean rawFish(ItemStack s) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
        return id != null && "behemothmoon".equals(id.getNamespace()) && FISH.contains(id.getPath());
    }

    static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("behemothmoon", id));
    }

    /** What a secondary ingredient makes of a dried fish, or null. */
    static ItemStack product(ItemStack dried, ItemStack extra) {
        if (extra.is(item("lamelle_varech_du_croissant"))) {
            ItemStack b = new ItemStack(CampFarm.APPAT_SECHE.get());
            b.getOrCreateTag().putString(SPECIES, dried.getOrCreateTag().getString(SPECIES));
            return b;
        }
        if (extra.is(item("sautefaille_cuit"))) {
            return new ItemStack(CampFarm.FRIANDISE.get());
        }
        if (extra.is(item("pain_des_embruns"))) {
            return new ItemStack(CampFarm.RATION_ILES.get());
        }
        return ItemStack.EMPTY;
    }

    public static Component species(ItemStack s) {
        String id = s.hasTag() ? s.getTag().getString(SPECIES) : "";
        Item i = id.isEmpty() ? null : ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return i == null ? Component.literal("?") : i.getDescription();
    }

    // ---------------------------------------------------------------- the items

    /** The dried fish: its species in its data; 6 hunger with a saturation of 1.0 (12), more filling than the cooked fish. */
    public static class DriedFish extends Item {
        public DriedFish(Properties p) {
            super(p.food(new FoodProperties.Builder().nutrition(6).saturationMod(1.0F).build()));
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.sechoir.espece", species(s)).withStyle(ChatFormatting.GRAY));
        }
    }

    public static class Bait extends Item {
        public Bait(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.sechoir.appat", species(s)).withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * The dried bait in the off hand: the weight of its species doubled for the next catch where it can bite, the bait
     * spent then. Returns the weights to draw with.
     */
    public static int[] bait(Player angler, Item[] fish, int[] weights) {
        if (angler == null) {
            return weights;
        }
        ItemStack b = angler.getOffhandItem();
        if (!b.is(CampFarm.APPAT_SECHE.get()) || !b.hasTag()) {
            return weights;
        }
        String sp = b.getTag().getString(SPECIES);
        for (int i = 0; i < fish.length; i++) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(fish[i]);
            if (id != null && id.toString().equals(sp) && weights[i] > 0) {
                int[] w = weights.clone();
                w[i] *= 2;
                if (!angler.getAbilities().instabuild) {
                    b.shrink(1);
                }
                return w;
            }
        }
        return weights;
    }

    /** Who fishes, from a fishing loot context. */
    public static Player angler(net.minecraft.world.level.storage.loot.LootContext ctx) {
        if (ctx.getParamOrNull(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY) instanceof net.minecraft.world.entity.projectile.FishingHook h) {
            return h.getPlayerOwner();
        }
        return ctx.getParamOrNull(net.minecraft.world.level.storage.loot.parameters.LootContextParams.KILLER_ENTITY) instanceof Player p ? p : null;
    }

    /** The island wolf's treat: fed by hand to a hurt Loup des iles, 6 HP. */
    @SubscribeEvent
    public static void treat(PlayerInteractEvent.EntityInteract e) {
        ItemStack s = e.getItemStack();
        if (!s.is(CampFarm.FRIANDISE.get()) || !(e.getTarget() instanceof BehemoonCreature w) || !"loup_des_iles".equals(w.baseSpecies().id)) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (e.getLevel().isClientSide || w.getHealth() >= w.getMaxHealth()) {
            return;
        }
        w.heal(6.0F);
        if (!e.getEntity().getAbilities().instabuild) {
            s.shrink(1);
        }
        ((ServerLevel) e.getLevel()).sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + w.getBbHeight(), w.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        e.getLevel().playSound(null, w.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.2F);
    }

    // ---------------------------------------------------------------- the block

    public static class RackBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape X = Block.box(0, 0, 3, 16, 16, 13);
        private static final VoxelShape Z = Block.box(3, 0, 0, 13, 16, 16);

        public RackBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(FACING).getAxis() == Direction.Axis.Z ? X : Z;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new RackEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type, CampFarm.SECHOIR_BE.get(), (l, p, s, be) -> be.serverTick());
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof RackEntity r)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            if (level.isClientSide) {
                return held.isEmpty() || rawFish(held) || held.is(CampFarm.POISSON_SECHE.get()) || !product(new ItemStack(CampFarm.POISSON_SECHE.get()), held).isEmpty()
                        ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            if (held.isEmpty()) {
                ItemStack out = r.take();
                if (!out.isEmpty()) {
                    if (!player.getInventory().add(out)) {
                        player.drop(out, false);
                    }
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("behemothmoon.sechoir.etat", r.busy(), HOOKS), true);
                }
                return InteractionResult.SUCCESS;
            }
            if (rawFish(held) || held.is(CampFarm.POISSON_SECHE.get())) {
                if (!r.hang(held, player.getAbilities().instabuild)) {
                    player.displayClientMessage(Component.translatable("behemothmoon.sechoir.complet"), true);
                }
                return InteractionResult.SUCCESS;
            }
            if (!product(new ItemStack(CampFarm.POISSON_SECHE.get()), held).isEmpty()) {
                if (!r.add(held, player.getAbilities().instabuild)) {
                    player.displayClientMessage(Component.translatable("behemothmoon.sechoir.sans_poisson"), true);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof RackEntity r) {
                Containers.dropContents(level, pos, r.hooks);
                Containers.dropContents(level, pos, r.extra);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static class RackEntity extends BlockEntity {
        public final NonNullList<ItemStack> hooks = NonNullList.withSize(HOOKS, ItemStack.EMPTY);
        public final NonNullList<ItemStack> extra = NonNullList.withSize(HOOKS, ItemStack.EMPTY);
        public final int[] time = new int[HOOKS];
        /** Client: how far each piece has dried, 0 to 1. */
        public final float[] dried = new float[HOOKS];

        public RackEntity(BlockPos pos, BlockState state) {
            super(CampFarm.SECHOIR_BE.get(), pos, state);
        }

        boolean ready(int i) {
            return !hooks.get(i).isEmpty() && time[i] >= CYCLE;
        }

        int busy() {
            int n = 0;
            for (ItemStack s : hooks) {
                n += s.isEmpty() ? 0 : 1;
            }
            return n;
        }

        boolean hang(ItemStack held, boolean creative) {
            for (int i = 0; i < HOOKS; i++) {
                if (hooks.get(i).isEmpty()) {
                    boolean dried = held.is(CampFarm.POISSON_SECHE.get());
                    hooks.set(i, creative ? held.copyWithCount(1) : held.split(1));
                    time[i] = dried ? CYCLE : 0; // a dried fish hung back has nothing more to dry: it waits for its ingredient
                    changed();
                    level.playSound(null, worldPosition, SoundEvents.FISH_SWIM, SoundSource.BLOCKS, 0.5F, 1.3F);
                    return true;
                }
            }
            return false;
        }

        /** A secondary ingredient on the first dried fish hung without one: the cycle starts again. */
        boolean add(ItemStack held, boolean creative) {
            for (int i = 0; i < HOOKS; i++) {
                if (hooks.get(i).is(CampFarm.POISSON_SECHE.get()) && extra.get(i).isEmpty()) {
                    extra.set(i, creative ? held.copyWithCount(1) : held.split(1));
                    time[i] = 0;
                    changed();
                    level.playSound(null, worldPosition, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                    return true;
                }
            }
            return false;
        }

        ItemStack take() {
            for (int i = 0; i < HOOKS; i++) {
                if (ready(i)) {
                    ItemStack s = hooks.get(i);
                    hooks.set(i, ItemStack.EMPTY);
                    time[i] = 0;
                    changed();
                    return s;
                }
            }
            return ItemStack.EMPTY;
        }

        void serverTick() {
            for (int i = 0; i < HOOKS; i++) {
                if (hooks.get(i).isEmpty() || time[i] >= CYCLE) {
                    continue;
                }
                time[i]++;
                if (time[i] % 200 == 0 || time[i] == CYCLE) {
                    if (time[i] == CYCLE) {
                        ItemStack s = hooks.get(i);
                        if (!extra.get(i).isEmpty()) {
                            hooks.set(i, product(s, extra.get(i)));
                            extra.set(i, ItemStack.EMPTY);
                        } else if (rawFish(s)) {
                            ItemStack d = new ItemStack(CampFarm.POISSON_SECHE.get());
                            d.getOrCreateTag().putString(SPECIES, ForgeRegistries.ITEMS.getKey(s.getItem()).toString());
                            hooks.set(i, d);
                        }
                        level.playSound(null, worldPosition, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.5F, 0.8F);
                    }
                    changed();
                }
            }
        }

        void changed() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            CompoundTag h = new CompoundTag();
            net.minecraft.world.ContainerHelper.saveAllItems(h, hooks, true);
            tag.put("Hooks", h);
            CompoundTag x = new CompoundTag();
            net.minecraft.world.ContainerHelper.saveAllItems(x, extra, true);
            tag.put("Extra", x);
            tag.putIntArray("Time", time);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            for (int i = 0; i < HOOKS; i++) {
                hooks.set(i, ItemStack.EMPTY);
                extra.set(i, ItemStack.EMPTY);
            }
            net.minecraft.world.ContainerHelper.loadAllItems(tag.getCompound("Hooks"), hooks);
            net.minecraft.world.ContainerHelper.loadAllItems(tag.getCompound("Extra"), extra);
            int[] t = tag.getIntArray("Time");
            for (int i = 0; i < HOOKS; i++) {
                time[i] = i < t.length ? t[i] : 0;
                dried[i] = Math.min(1.0F, time[i] / (float) CYCLE);
            }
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
}
