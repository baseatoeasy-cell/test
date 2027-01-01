package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * v2.51.0 - the recruits' dummy. The block is what one sees; what takes the blows is an unseen body in its place, so that every weapon counts, those of
 * other mods too. It shows each blow's damage and never breaks; dressed as a soldier of the Vale, it takes them as someone in armour.
 */
public final class Mannequin extends DeuxHauteurs implements EntityBlock {
    public enum Tenue implements StringRepresentable {
        PAILLE, VAL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Tenue> TENUE = EnumProperty.create("tenue", Tenue.class);

    public Mannequin(Properties p) {
        super(p, box(3, 0, 3, 13, 16, 13), box(2, 0, 4, 14, 15, 12));
        registerDefaultState(defaultBlockState().setValue(TENUE, Tenue.PAILLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART, TENUE);
    }

    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
        return habiller(s, l, p, j);
    }

    private static InteractionResult habiller(BlockState s, Level l, BlockPos p, Player j) {
        if (!j.mayBuild()) {
            return InteractionResult.PASS;
        }
        BlockPos pied = pied(s, p);
        Tenue t = s.getValue(TENUE) == Tenue.PAILLE ? Tenue.VAL : Tenue.PAILLE;
        for (int i = 0; i < 2; i++) {
            BlockState q = l.getBlockState(pied.above(i));
            if (q.getBlock() instanceof Mannequin) {
                l.setBlock(pied.above(i), q.setValue(TENUE, t), 18);
            }
        }
        l.playSound(j, p, t == Tenue.VAL ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, 1);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new Entite(p, s);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide || s.getValue(PART) != 0 ? null : (w, p, q, e) -> Entite.veiller((ServerLevel) w, p);
    }

    public static final class Entite extends BlockEntity {
        public Entite(BlockPos p, BlockState s) {
            super(BatirRegistre.MANNEQUIN.get(), p, s);
        }

        static void veiller(ServerLevel w, BlockPos p) {
            if (Math.floorMod(w.getGameTime() + p.asLong(), 40L) == 0 && w.hasNearbyAlivePlayer(p.getX(), p.getY(), p.getZ(), 24)
                    && w.getEntitiesOfClass(Corps.class, new AABB(p)).isEmpty()) {
                Corps c = BatirRegistre.CORPS_DE_PAILLE.get().create(w);
                if (c != null) {
                    c.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                    w.addFreshEntity(c);
                }
            }
        }
    }

    /** The body that takes the blows. Never saved: the block brings it back. */
    public static final class Corps extends LivingEntity {
        private float somme;
        private long dernier = -100;

        public Corps(EntityType<? extends Corps> t, Level l) {
            super(t, l);
            setNoGravity(true);
        }

        private BlockState bloc() {
            return level().getBlockState(blockPosition());
        }

        @Override
        public void tick() {
            if (!level().isClientSide && tickCount % 10 == 1 && !(bloc().getBlock() instanceof Mannequin)) {
                discard();
                return;
            }
            setDeltaMovement(Vec3.ZERO);
            baseTick();
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void pushEntities() {
        }

        @Override
        public void knockback(double a, double b, double c) {
        }

        @Override
        public boolean canBeSeenAsEnemy() {
            return false; // (no soldier goes for it)
        }

        @Override
        public boolean isAffectedByPotions() {
            return false;
        }

        @Override
        public boolean ignoreExplosion() {
            return true;
        }

        @Override
        public boolean hurt(DamageSource s, float d) {
            if (!(level() instanceof ServerLevel w) || !(s.getEntity() instanceof Player j) || d <= 0) {
                return false;
            }
            BlockState b = bloc();
            if (j.isShiftKeyDown() && j.getMainHandItem().isEmpty() && j.mayBuild() && b.getBlock() instanceof Mannequin) { // (sneaking, bare hands: it is taken down)
                w.destroyBlock(blockPosition(), !j.isCreative(), j);
                discard();
                return true;
            }
            if (b.getBlock() instanceof Mannequin && b.getValue(TENUE) == Tenue.VAL) {
                d = CombatRules.getDamageAfterAbsorb(d, 15, 0);
            }
            long now = w.getGameTime();
            somme = now - dernier > 60 ? d : somme + d;
            dernier = now;
            montrer(w, d);
            j.displayClientMessage(Component.translatable("behemothmoon.mannequin.coup", un(d), un(somme)), true);
            w.playSound(null, blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1, 0.8F);
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.HAY_BLOCK.defaultBlockState()), getX(), getY() + 1.2, getZ(), 6 + (int) Math.min(20, d), 0.25, 0.35, 0.25, 0.05);
            return true;
        }

        private static String un(float d) {
            return String.format(java.util.Locale.ROOT, "%.1f", d);
        }

        /** The number rises above it for a second. */
        private void montrer(ServerLevel w, float d) {
            CompoundTag t = new CompoundTag();
            t.putString("id", "minecraft:text_display");
            t.putString("text", Component.Serializer.toJson(Component.literal(un(d)).withStyle(d >= 20 ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.RED)));
            t.putString("billboard", "center");
            t.putInt("background", 0);
            t.putBoolean("shadow", true);
            EntityType.create(t, w).ifPresent(e -> {
                if (e instanceof Display) {
                    e.moveTo(getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 2.1 + random.nextDouble() * 0.5, getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0);
                    w.addFreshEntity(e);
                    w.getServer().tell(new net.minecraft.server.TickTask(w.getServer().getTickCount(), () -> BatirRegistre.plusTard(w, 22, e::discard)));
                }
            });
        }

        @Override
        public InteractionResult interact(Player j, InteractionHand h) {
            BlockState b = bloc();
            return h == InteractionHand.MAIN_HAND && b.getBlock() instanceof Mannequin ? habiller(b, level(), blockPosition(), j) : InteractionResult.PASS;
        }

        @Override
        public ItemStack getPickResult() {
            return new ItemStack(bloc().getBlock());
        }

        @Override
        public Iterable<ItemStack> getArmorSlots() {
            return NonNullList.withSize(4, ItemStack.EMPTY);
        }

        @Override
        public ItemStack getItemBySlot(EquipmentSlot s) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItemSlot(EquipmentSlot s, ItemStack i) {
        }

        @Override
        public HumanoidArm getMainArm() {
            return HumanoidArm.RIGHT;
        }
    }
}
