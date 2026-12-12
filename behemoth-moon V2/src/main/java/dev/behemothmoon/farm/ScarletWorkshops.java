package dev.behemothmoon.farm;

import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ScarletFarm;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * v2.25.1 - the Terres ecarlates' workshops (Fiches/01-Foyers-et-salines.md): the Bac a scories heats scarlet ash on the
 * scarlet magma into vitrified slag, the Saline de basalte dries the Scarlet Sea's water into scarlet salt. Their stages
 * are the block states of the delivered models; the work goes on by scheduled ticks while the condition holds (magma
 * under the bac; open sky over the saline) and waits when it does not. Harvest and refill are distinct gestures.
 */
public final class ScarletWorkshops {

    private ScarletWorkshops() {
    }

    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 3);
    public static final BooleanProperty CHARGE = BooleanProperty.create("charge");
    public static final BooleanProperty REMPLIE = BooleanProperty.create("remplie");

    static void drop(Level level, BlockPos pos, ItemStack stack) {
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, stack));
    }

    /** Bac a scories: 1 scarlet ash on the magma, 3 stages of 1 600 ticks (80 s), 2 vitrified slag. */
    public static class Bac extends Block {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 6, 15);
        private static final VoxelShape FULL = Block.box(1, 0, 1, 15, 11, 15);
        public static final int STEP = 1600;

        public Bac(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(CHARGE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AGE, CHARGE);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(CHARGE) && s.getValue(AGE) == 3 ? FULL : SHAPE;
        }

        static boolean heated(Level level, BlockPos pos) {
            return level.getBlockState(pos.below()).is(BehemoonBlocks.SCARLET_MAGMA.get());
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack held = player.getItemInHand(hand);
            if (!state.getValue(CHARGE)) {
                if (!held.is(dev.behemothmoon.registry.ModBlocks.SCARLET_ASH.get().asItem())) {
                    return InteractionResult.PASS;
                }
                if (!level.isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    level.setBlock(pos, state.setValue(CHARGE, true).setValue(AGE, 0), 3);
                    level.scheduleTick(pos, this, STEP);
                    level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (state.getValue(AGE) < 3) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                // the ripe slag: 2 vitrified slag, the bac empty again
                drop(level, pos, new ItemStack(ScarletFarm.SCORIE.get(), 2));
                level.setBlock(pos, state.setValue(CHARGE, false).setValue(AGE, 0), 3);
                level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.getValue(CHARGE) || state.getValue(AGE) >= 3) {
                return;
            }
            if (heated(level, pos)) {
                level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), 3);
                level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 3, 0.25, 0.05, 0.25, 0.0);
            }
            // no magma under it: the heating waits (and starts again when magma is back)
            level.scheduleTick(pos, this, STEP);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (state.getValue(CHARGE) && state.getValue(AGE) > 0 && state.getValue(AGE) < 3 && heated(level, pos) && r.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() + 0.4, pos.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.01, 0);
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0, 0.03, 0);
            }
        }

        @Override
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!level.isClientSide && !now.is(this) && state.getValue(CHARGE)) {
                // the load goes back while it heats; the product if it is ready
                drop(level, pos, state.getValue(AGE) >= 3 ? new ItemStack(ScarletFarm.SCORIE.get(), 2) : new ItemStack(dev.behemothmoon.registry.ModBlocks.SCARLET_ASH.get()));
            }
            super.onRemove(state, level, pos, now, moved);
        }
    }

    /** Saline de basalte: filled by the Scarlet Sea's water (a source beside it), 3 stages of 2 000 ticks under the open sky, 2 scarlet salt. */
    public static class Saline extends Block {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 5, 15);
        public static final int STEP = 2000;

        public Saline(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(REMPLIE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AGE, REMPLIE);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        /** A water source of the Scarlet Sea touching it on a side. */
        static boolean seaBeside(Level level, BlockPos pos) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = pos.relative(d);
                if (level.getFluidState(q).is(FluidTags.WATER) && level.getFluidState(q).isSource() && level.getBiome(q).is(Behemoon.SCARLET_SEA)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!state.getValue(REMPLIE)) {
                if (!seaBeside(level, pos)) {
                    if (!level.isClientSide) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.saline.no_sea"), true);
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                if (!level.isClientSide) {
                    level.setBlock(pos, state.setValue(REMPLIE, true).setValue(AGE, 0), 3);
                    level.scheduleTick(pos, this, STEP);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (state.getValue(AGE) < 3) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                drop(level, pos, new ItemStack(ScarletFarm.SEL.get(), 2));
                level.setBlock(pos, state.setValue(REMPLIE, false).setValue(AGE, 0), 3);
                level.playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 1.0F, 1.1F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.getValue(REMPLIE) || state.getValue(AGE) >= 3) {
                return;
            }
            if (level.canSeeSky(pos.above())) {
                level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), 3);
            }
            // covered: the brine keeps, the drying waits
            level.scheduleTick(pos, this, STEP);
        }

        @Override
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!level.isClientSide && !now.is(this) && state.getValue(REMPLIE) && state.getValue(AGE) >= 3) {
                drop(level, pos, new ItemStack(ScarletFarm.SEL.get(), 2));
            }
            super.onRemove(state, level, pos, now, moved);
        }
    }
}
