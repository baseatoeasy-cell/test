package dev.behemothmoon.block;

import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A glass jar (v2.11.0), standing or hanging like a lantern. Empty, it is a plain jar; full of fireflies caught in the
 * Selenian vale, it glows and its fireflies drift inside. Sneak and use a full jar with an empty hand to set them free.
 */
public class JarBlock extends LanternBlock {

    private static final VoxelShape SHAPE_STANDING = Shapes.or(Block.box(5.0, 0.0, 5.0, 11.0, 9.0, 11.0), Block.box(6.0, 9.0, 6.0, 10.0, 10.0, 10.0));
    private static final VoxelShape SHAPE_HANGING = Shapes.or(Block.box(5.0, 2.0, 5.0, 11.0, 11.0, 11.0), Block.box(6.0, 11.0, 6.0, 10.0, 12.0, 10.0));
    private final boolean fireflies;

    public JarBlock(boolean fireflies, Properties properties) {
        super(properties);
        this.fireflies = fireflies;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? SHAPE_HANGING : SHAPE_STANDING;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!fireflies || !player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, BehemoonBlocks.GLASS_JAR.get().defaultBlockState()
                    .setValue(HANGING, state.getValue(HANGING)).setValue(WATERLOGGED, state.getValue(WATERLOGGED)), 3);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.6F);
        } else {
            RandomSource random = level.getRandom();
            for (int i = 0; i < 14; i++) {
                level.addParticle(ModParticles.FIREFLY.get(), pos.getX() + 0.5 + random.nextGaussian() * 0.15, pos.getY() + 0.5,
                        pos.getZ() + 0.5 + random.nextGaussian() * 0.15, random.nextGaussian() * 0.04, 0.03 + random.nextFloat() * 0.04,
                        random.nextGaussian() * 0.04);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!fireflies || random.nextInt(3) != 0) {
            return;
        }
        double base = state.getValue(HANGING) ? 2.0 / 16.0 : 0.0;
        // a firefly drifting inside the glass (the particle knows it is jarred: it stays small and close)
        level.addParticle(ModParticles.JAR_FIREFLY.get(), pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.22,
                pos.getY() + base + 0.12 + random.nextDouble() * 0.36, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22, 0, 0, 0);
    }
}
