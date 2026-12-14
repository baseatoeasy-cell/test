package dev.behemothmoon.camp;

import dev.behemothmoon.registry.CampFarm;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.UUID;

/**
 * v2.29.0 - the jade loom (Alexandre's board 02, catalogue row metier_jade; 01-REGLES "Métier de jade"): it weaves a
 * lining into an armour piece from a moult cloth (the moss-green cloth) and a special material, loaded on the loom by
 * right-click; then a right-click with the piece lines it (its tempering and enchantments kept). A piece already lined
 * with another lining asks a second right-click within 5 s to replace it.
 * <ul>
 * <li>Valcorne mane → cold: freezing (powder snow) builds up that much slower;</li>
 * <li>Plieur moult membrane → fall: that much less fall damage;</li>
 * <li>jade cloth → poison: poison that much shorter;</li>
 * <li>Lynx fur → hush: the beasts of Behemoon that wake or turn at the sound of steps and running (the Drake asleep, the
 * Lava Golem asleep) hear them from that much nearer. Mining and blows are never hidden from the Golem.</li>
 * </ul>
 * 15 % a lined piece worn, 60 % at most.
 */
@Mod.EventBusSubscriber(modid = dev.behemothmoon.BehemothMoon.MOD_ID)
public final class Loom {

    public static final String KEY = "behemothmoon_doublure";
    private static final Map<String, String> MATERIAL = Map.of(
            "criniere_valcorne", "froid", "membrane_mue_plieur", "chute", "etoffe_de_jade", "poison", "fourrure_de_lynx", "discretion");
    private static final ThreadLocal<Boolean> RE_ADD = ThreadLocal.withInitial(() -> false);

    private Loom() {
    }

    static String lining(ItemStack material) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(material.getItem());
        return id == null || !"behemothmoon".equals(id.getNamespace()) ? null : MATERIAL.get(id.getPath());
    }

    static boolean cloth(ItemStack s) {
        return s.is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("behemothmoon", "etoffe_vert_mousse")));
    }

    /** The share of a lining on someone: 15 % a lined piece worn, 60 % at most. */
    public static float share(LivingEntity e, String kind) {
        int n = 0;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack a = e.getItemBySlot(s);
            if (a.hasTag() && kind.equals(a.getTag().getString(KEY))) {
                n++;
            }
        }
        return Math.min(0.6F, 0.15F * n);
    }

    /** How near a beast must be to hear this one's steps and running, as a factor of its usual reach. */
    public static double hearing(LivingEntity e) {
        return 1.0 - share(e, "discretion");
    }

    // ---------------------------------------------------------------- the effects

    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        float s = share(e.getEntity(), "chute");
        if (s > 0) {
            e.setDamageMultiplier(e.getDamageMultiplier() * (1.0F - s));
        }
    }

    @SubscribeEvent
    public static void cold(TickEvent.PlayerTickEvent e) {
        Player p = e.player;
        if (e.phase != TickEvent.Phase.END || p.level().isClientSide || p.getTicksFrozen() <= 0 || !p.isInPowderSnow) {
            return;
        }
        float s = share(p, "froid");
        if (s > 0 && p.getRandom().nextFloat() < s) {
            p.setTicksFrozen(p.getTicksFrozen() - 1); // that share of the build-up undone
        }
    }

    @SubscribeEvent
    public static void poison(MobEffectEvent.Applicable e) {
        MobEffectInstance i = e.getEffectInstance();
        if (RE_ADD.get() || i.getEffect() != MobEffects.POISON || e.getEntity().level().isClientSide) {
            return;
        }
        float s = share(e.getEntity(), "poison");
        if (s <= 0) {
            return;
        }
        e.setResult(Event.Result.DENY);
        RE_ADD.set(true);
        try {
            e.getEntity().addEffect(new MobEffectInstance(MobEffects.POISON, Math.max(1, Math.round(i.getDuration() * (1.0F - s))), i.getAmplifier(),
                    i.isAmbient(), i.isVisible(), i.showIcon()));
        } finally {
            RE_ADD.set(false);
        }
    }

    /** The Lynx du Val's fur: 0 or 1 (plus looting) when a player kills it, for the hush lining. */
    @SubscribeEvent
    public static void lynx(net.minecraftforge.event.entity.living.LivingDropsEvent e) {
        if (e.getEntity() instanceof dev.behemothmoon.creature.BehemoonCreature c && "lynx_du_val".equals(c.baseSpecies().id)
                && e.getSource().getEntity() instanceof Player && !c.isBaby()) {
            int n = c.getRandom().nextInt(2 + e.getLootingLevel());
            if (n > 0) {
                e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(c.level(), c.getX(), c.getY() + 0.5, c.getZ(),
                        new ItemStack(CampFarm.FOURRURE_LYNX.get(), Math.min(n, 2))));
            }
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (s.hasTag() && s.getTag().contains(KEY)) {
            e.getToolTip().add(Component.translatable("behemothmoon.doublure." + s.getTag().getString(KEY)).withStyle(ChatFormatting.DARK_GREEN));
        }
    }

    // ---------------------------------------------------------------- the block

    public static class LoomBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape SHAPE = Block.box(0.5, 0, 1.5, 15.5, 15, 14.5);
        private static final VoxelShape SHAPE_X = Block.box(1.5, 0, 0.5, 14.5, 15, 15.5);

        public LoomBlock(Properties p) {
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
            return s.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE : SHAPE_X;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LoomEntity(pos, state);
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof LoomEntity l)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            boolean creative = player.getAbilities().instabuild;
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (cloth(held) && l.box.getItem(0).isEmpty()) {
                l.box.setItem(0, creative ? held.copyWithCount(1) : held.split(1));
                l.changed();
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.0F);
                return InteractionResult.SUCCESS;
            }
            if (lining(held) != null && l.box.getItem(1).isEmpty()) {
                l.box.setItem(1, creative ? held.copyWithCount(1) : held.split(1));
                l.changed();
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
                return InteractionResult.SUCCESS;
            }
            if (held.getItem() instanceof ArmorItem) {
                if (l.box.getItem(0).isEmpty() || l.box.getItem(1).isEmpty()) {
                    player.displayClientMessage(Component.translatable("behemothmoon.metier.charger"), true);
                    return InteractionResult.SUCCESS;
                }
                String kind = lining(l.box.getItem(1));
                String old = held.hasTag() ? held.getTag().getString(KEY) : "";
                long now = level.getGameTime();
                if (!old.isEmpty() && !old.equals(kind) && !(player.getUUID().equals(l.asker) && now - l.askedAt < 100)) {
                    l.asker = player.getUUID();
                    l.askedAt = now;
                    player.displayClientMessage(Component.translatable("behemothmoon.metier.remplacer",
                            Component.translatable("behemothmoon.doublure." + old), Component.translatable("behemothmoon.doublure." + kind)), true);
                    return InteractionResult.SUCCESS;
                }
                if (old.equals(kind)) {
                    player.displayClientMessage(Component.translatable("behemothmoon.metier.deja"), true);
                    return InteractionResult.SUCCESS;
                }
                held.getOrCreateTag().putString(KEY, kind);
                l.box.setItem(0, ItemStack.EMPTY);
                l.box.setItem(1, ItemStack.EMPTY);
                l.asker = null;
                l.changed();
                level.playSound(null, pos, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F);
                ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.0);
                return InteractionResult.SUCCESS;
            }
            if (held.isEmpty() && player.isShiftKeyDown()) {
                for (int i = 1; i >= 0; i--) {
                    if (!l.box.getItem(i).isEmpty()) {
                        ItemStack s = l.box.removeItemNoUpdate(i);
                        if (!player.getInventory().add(s)) {
                            player.drop(s, false);
                        }
                        l.changed();
                        return InteractionResult.SUCCESS;
                    }
                }
            }
            if (held.isEmpty()) {
                player.displayClientMessage(Component.translatable("behemothmoon.metier.etat",
                        l.box.getItem(0).isEmpty() ? Component.literal("—") : l.box.getItem(0).getHoverName(),
                        l.box.getItem(1).isEmpty() ? Component.literal("—") : l.box.getItem(1).getHoverName()), true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof LoomEntity l) {
                Containers.dropContents(level, pos, l.box);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static class LoomEntity extends BlockEntity {
        public final SimpleContainer box = new SimpleContainer(2);
        UUID asker;
        long askedAt;

        public LoomEntity(BlockPos pos, BlockState state) {
            super(CampFarm.METIER_BE.get(), pos, state);
        }

        void changed() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.put("Cloth", box.getItem(0).save(new CompoundTag()));
            tag.put("Material", box.getItem(1).save(new CompoundTag()));
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            box.setItem(0, ItemStack.of(tag.getCompound("Cloth")));
            box.setItem(1, ItemStack.of(tag.getCompound("Material")));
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
