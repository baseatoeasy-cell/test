package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * v2.20.0 - Balise d'écho (sheet 05): a marker of lunar stone; when a Clochette de jade rings within 24 blocks, the three
 * nearest answer one after the other with a short sound from their block and a flash of their face.
 */
public class BaliseEchoBlock extends HorizontalDirectionalBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public BaliseEchoBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) {
            EchoBeacons.get((ServerLevel) level).add(pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !newState.is(this)) {
            EchoBeacons.get((ServerLevel) level).remove(pos);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    /** The answer: a sound from the block and its face lit for half a second. */
    public static void answer(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof BaliseEchoBlock)) {
            EchoBeacons.get(level).remove(pos);
            return;
        }
        level.setBlock(pos, s.setValue(LIT, true), 3);
        level.scheduleTick(pos, s.getBlock(), 10);
        net.minecraft.sounds.SoundEvent e = dev.behemothmoon.registry.ModCreatureSounds.byName("echo.balise");
        if (e != null) {
            level.playSound(null, pos, e, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.setBlock(pos, state.setValue(LIT, false), 3);
        }
    }
}
