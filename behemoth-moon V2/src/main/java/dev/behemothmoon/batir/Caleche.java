package dev.behemothmoon.batir;

import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** v2.51.0 - what a cart of the Crescent is made of: wheel, side boards, hood, shafts; and the split geode of its caves. */
public final class Caleche {
    private Caleche() {
    }

    /** A board, a piece of the hood: its back on the side it looks at. */
    public static class Bord extends HorizontalDirectionalBlock {
        private final Map<Direction, VoxelShape> formes;
        private final boolean doux;

        public Bord(Properties p, boolean doux, Map<Direction, VoxelShape> f) {
            super(p);
            this.doux = doux;
            formes = f;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection());
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return formes.get(s.getValue(FACING));
        }

        @Override
        public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float d) {
            if (doux) {
                e.causeFallDamage(0, 0, l.damageSources().fall());
            } else {
                super.fallOn(l, s, p, e, d);
            }
        }
    }

    /** The shafts: the last one has a foot that rests on the ground (a bare hand takes it off or puts it back). */
    public static final class Brancard extends Bord {
        public static final BooleanProperty BOUT = BooleanProperty.create("bout");

        public Brancard(Properties p, Map<Direction, VoxelShape> f) {
            super(p, false, f);
            registerDefaultState(defaultBlockState().setValue(BOUT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, BOUT);
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            if (!j.getItemInHand(h).isEmpty() || !j.mayBuild()) {
                return InteractionResult.PASS;
            }
            l.setBlock(p, s.cycle(BOUT), 3);
            l.playSound(j, p, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }

    public enum Pose implements StringRepresentable {
        MONTEE, SEULE, COUCHEE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** A wheel, two blocks by two: against a cart (it carries the board's edge), standing alone, or lying on the ground. */
    public static final class Roue extends HorizontalDirectionalBlock {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
        public static final EnumProperty<Pose> POSE = EnumProperty.create("pose", Pose.class);
        private static final Map<Direction, VoxelShape> DEBOUT = Tissus.partout(d -> Tissus.boite(d.getOpposite(), 0, 0, 0, 16, 16, 6));
        private static final VoxelShape PLAT = box(0, 0, 0, 16, 5, 16);

        public Roue(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PART, 0).setValue(POSE, Pose.SEULE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, PART, POSE);
        }

        static BlockPos cellule(BlockPos o, BlockState s, int i) {
            return s.getValue(POSE) == Pose.COUCHEE ? o.offset(i / 2, 0, i % 2) : o.relative(s.getValue(FACING).getCounterClockWise(), i % 2).above(i / 2);
        }

        static BlockPos origine(BlockPos p, BlockState s) {
            int i = s.getValue(PART);
            return s.getValue(POSE) == Pose.COUCHEE ? p.offset(-(i / 2), 0, -(i % 2)) : p.relative(s.getValue(FACING).getCounterClockWise(), -(i % 2)).below(i / 2);
        }

        /** On a cart's floor or its boards: mounted; sneaking on the ground: lying; else standing alone. */
        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
            s = s.setValue(POSE, c.isSecondaryUseActive() && c.getClickedFace() == Direction.UP ? Pose.COUCHEE : c.getClickedFace().getAxis().isHorizontal() ? Pose.MONTEE : Pose.SEULE);
            if (s.getValue(POSE) == Pose.MONTEE) {
                s = s.setValue(FACING, c.getClickedFace());
            }
            for (int i = 1; i < 4; i++) {
                BlockPos q = cellule(c.getClickedPos(), s, i);
                if (c.getLevel().isOutsideBuildHeight(q) || !c.getLevel().getBlockState(q).canBeReplaced(c)) {
                    return null;
                }
            }
            return s;
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) {
            for (int k = 1; k < 4; k++) {
                l.setBlock(cellule(p, s, k), s.setValue(PART, k), 3);
            }
        }

        @Override
        public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moving) {
            if (!now.is(this) && !l.isClientSide) {
                BlockPos o = origine(p, s);
                for (int i = 0; i < 4; i++) {
                    BlockPos q = cellule(o, s, i);
                    BlockState t = l.getBlockState(q);
                    if (!q.equals(p) && t.is(this) && t.getValue(PART) == i) {
                        l.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
                    }
                }
            }
            super.onRemove(s, l, p, now, moving);
        }

        @Override
        public void playerDestroy(Level l, Player j, BlockPos p, BlockState s, @Nullable net.minecraft.world.level.block.entity.BlockEntity b, ItemStack i) {
            super.playerDestroy(l, j, p, s.setValue(PART, 0), b, i);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(POSE) == Pose.COUCHEE ? PLAT : DEBOUT.get(s.getValue(FACING));
        }
    }

    /** The Crescent's answer to the Legion's brazier: a split geode, and the beasts of the Behemoth that come out of it. */
    public static final class Geode extends Levee {
        public static final BooleanProperty EVEILLEE = BooleanProperty.create("eveillee");
        private static final VoxelShape FORME = box(0, 0, 0, 16, 8, 16);

        public Geode(Properties p) {
            super(p, 3, 8, 20);
        }

        @Override
        protected BooleanProperty feu() {
            return EVEILLEE;
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return FORME;
        }

        @Override
        protected boolean combustible(ItemStack i) {
            return Gardes.gemme(i);
        }

        @Nullable
        @Override
        protected Mob creer(ServerLevel w, BlockPos p, String troupe, Player j) {
            EntityType<? extends Mob> t = switch (w.random.nextInt(5)) {
                case 0, 1 -> ModEntities.BEHEMOTH_STALKER.get();
                case 2, 3 -> ModEntities.BEHEMOTH_BURROWER_FRAGMENT.get();
                default -> ModEntities.BEHEMOTH_RAVAGER_MINION.get();
            };
            Vec3 ou = place(w, p, t);
            Mob m = ou == null ? null : t.create(w);
            if (m != null) {
                m.moveTo(ou.x, ou.y, ou.z, 0, 0);
            }
            return m;
        }

        @Override
        protected void paraitre(ServerLevel w, BlockPos p, Entity m) {
            w.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY(0.5), m.getZ(), 40, 0.4, 0.5, 0.4, 0.4);
            w.sendParticles(ParticleTypes.WITCH, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0);
            w.playSound(null, p, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.2F, 0.5F);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, net.minecraft.util.RandomSource r) {
            if (s.getValue(EVEILLEE)) {
                l.addParticle(ParticleTypes.WITCH, p.getX() + 0.2 + r.nextDouble() * 0.6, p.getY() + 0.5, p.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.02, 0);
                if (r.nextInt(16) == 0) {
                    l.playLocalSound(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.7F, 0.5F, false);
                }
            }
        }
    }
}
