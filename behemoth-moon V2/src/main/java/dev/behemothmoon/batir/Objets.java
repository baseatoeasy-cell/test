package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** v2.50.0 - what answers when one uses it: the Vale's bell, the recruits' target, the spyglass of the Vigies, and the thing at the bottom. */
public final class Objets {
    private Objets() {
    }

    /** The bell of a chapel, under its beam. Villagers hear it as they hear any bell. */
    public static final class Cloche extends Block {
        private static final VoxelShape FORME = box(1, 0, 1, 15, 16, 15);

        public Cloche(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.POWERED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(BlockStateProperties.POWERED);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return FORME;
        }

        @Override
        public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
            return !l.getBlockState(p.above()).isAir();
        }

        public static void sonner(Level l, BlockPos p) {
            l.playSound(null, p, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 4.0F, 0.72F);
            l.gameEvent(null, GameEvent.BLOCK_CHANGE, p);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(48))) {
                if (e.getBrain().hasMemoryValue(MemoryModuleType.HEARD_BELL_TIME) || e instanceof net.minecraft.world.entity.npc.Villager) {
                    e.getBrain().setMemory(MemoryModuleType.HEARD_BELL_TIME, l.getGameTime());
                }
            }
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            if (!l.isClientSide) {
                sonner(l, p);
                j.awardStat(Stats.BELL_RING);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }

        @Override
        public void onProjectileHit(Level l, BlockState s, BlockHitResult hit, Projectile q) {
            if (!l.isClientSide) {
                sonner(l, hit.getBlockPos());
            }
        }

        @Override
        public void neighborChanged(BlockState s, Level l, BlockPos p, Block b, BlockPos q, boolean piston) {
            boolean a = l.hasNeighborSignal(p);
            if (a != s.getValue(BlockStateProperties.POWERED)) {
                if (a && !l.isClientSide) {
                    sonner(l, p);
                }
                l.setBlock(p, s.setValue(BlockStateProperties.POWERED, a), 3);
            }
        }
    }

    /** The recruits' target: an arrow gives a signal, stronger at its middle. */
    public static final class Cible extends HorizontalDirectionalBlock {
        private static final IntegerProperty FORCE = BlockStateProperties.POWER;
        private final java.util.Map<Direction, VoxelShape> formes = Tissus.partout(d -> Tissus.boite(d, 0.6, 0, 3, 15.4, 16, 15.5));

        public Cible(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(FORCE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, FORCE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return formes.get(s.getValue(FACING));
        }

        @Override
        public void onProjectileHit(Level l, BlockState s, BlockHitResult hit, Projectile q) {
            if (l.isClientSide || hit.getDirection() != s.getValue(FACING)) {
                return;
            }
            BlockPos p = hit.getBlockPos();
            Vec3 v = hit.getLocation().subtract(Vec3.atCenterOf(p));
            double d = Math.max(Math.abs(s.getValue(FACING).getAxis() == Direction.Axis.Z ? v.x : v.z), Math.abs(v.y));
            int f = Math.max(1, Mth.ceil(15.0 * Mth.clamp((0.5 - d) / 0.5, 0.0, 1.0)));
            l.setBlock(p, s.setValue(FORCE, f), 3);
            l.scheduleTick(p, this, q instanceof AbstractArrow ? 20 : 8);
            l.playSound(null, p, SoundEvents.ARROW_HIT, SoundSource.BLOCKS, 0.7F, 0.6F + f / 20.0F);
            if (q.getOwner() instanceof net.minecraft.server.level.ServerPlayer j) {
                j.awardStat(Stats.TARGET_HIT);
                net.minecraft.advancements.CriteriaTriggers.TARGET_BLOCK_HIT.trigger(j, q, hit.getLocation(), f);
            }
        }

        @Override
        public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (s.getValue(FORCE) != 0) {
                l.setBlock(p, s.setValue(FORCE, 0), 3);
            }
        }

        @Override
        public boolean isSignalSource(BlockState s) {
            return true;
        }

        @Override
        public int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) {
            return s.getValue(FORCE);
        }
    }

    /** The great spyglass of the Vigies (client/LongueVueClient looks through it). */
    public static final class LongueVue extends DeuxHauteurs {
        public LongueVue(Properties p) {
            super(p, box(5, 0, 5, 11, 16, 11), box(2, 0, 2, 14, 14, 14));
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            if (l.isClientSide) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> dev.behemothmoon.client.LongueVueClient.regarder(pied(s, p), s.getValue(FACING)));
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }

    /** What the Legion dug down to. Nothing cuts into it; its veins beat, and slower when someone is near, as if it listened. */
    public static final class Paroi extends Block {
        public enum Veine implements StringRepresentable {
            LISSE, VEINE, NOEUD;

            @Override
            public String getSerializedName() {
                return name().toLowerCase(java.util.Locale.ROOT);
            }
        }

        public static final EnumProperty<Veine> VEINE = EnumProperty.create("veine", Veine.class);

        public Paroi(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(VEINE, Veine.LISSE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(VEINE);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (s.getValue(VEINE) != Veine.NOEUD) {
                return;
            }
            Player j = l.getNearestPlayer(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 32, false);
            if (j == null) {
                return;
            }
            double d = Math.sqrt(j.distanceToSqr(Vec3.atCenterOf(p)));
            long pas = d < 6 ? 90 : d < 12 ? 62 : d < 20 ? 44 : 32; // (one beat in so many ticks, the same for every knot of it)
            if (Math.floorMod(l.getGameTime(), pas) < 3) {
                l.playLocalSound(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 0.9F, 0.55F, false);
            }
        }
    }
}
