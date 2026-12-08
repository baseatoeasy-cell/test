package dev.behemothmoon.farm;

import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;

/**
 * v2.21.0 - Selenian farmland (Alexandre: tilled earth on the moon is Selenian, like in the Overworld but in the moon's
 * colours). A hoe on Selenian grass or soil makes it (with nothing above). It behaves like the Overworld's farmland:
 * wet when water is within 4 blocks (or rain), dries otherwise and goes back to Selenian soil if nothing grows on it,
 * goes back to soil when trodden by a jump or covered; every crop grows on it - the Vale's and the Overworld's - and
 * twice as fast when wet. The Overworld's farmland keeps working for the Vale's crops too.
 */
public class SelenianFarmlandBlock extends FarmBlock {

    public SelenianFarmlandBlock(Properties properties) {
        super(properties);
    }

    public static BlockState soil() {
        return BehemoonBlocks.SELENIAN_SOIL.get().defaultBlockState();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return !defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos()) ? soil() : super.getStateForPlacement(context);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            toSoil(null, state, level, pos);
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int moisture = state.getValue(MOISTURE);
        if (!nearWater(level, pos) && !level.isRainingAt(pos.above())) {
            if (moisture > 0) {
                level.setBlock(pos, state.setValue(MOISTURE, moisture - 1), 2);
            } else if (!cropAbove(level, pos)) {
                toSoil(null, state, level, pos);
            }
        } else if (moisture < 7) {
            level.setBlock(pos, state.setValue(MOISTURE, 7), 2);
        }
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        if (!level.isClientSide && net.minecraftforge.common.ForgeHooks.onFarmlandTrample(level, pos, soil(), distance, entity)) {
            toSoil(entity, state, level, pos);
        }
        // the damage of the fall, as on any block (FarmBlock's own would turn it into dirt)
        entity.causeFallDamage(distance, 1.0F, entity.damageSources().fall());
    }

    public static void toSoil(Entity entity, BlockState state, Level level, BlockPos pos) {
        BlockState soil = pushEntitiesUp(state, soil(), level, pos);
        level.setBlockAndUpdate(pos, soil);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, soil));
    }

    private static boolean cropAbove(BlockGetter level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.getBlock() instanceof IPlantable plantable && level.getBlockState(pos).canSustainPlant(level, pos, Direction.UP, plantable)
                || above.is(net.minecraft.tags.BlockTags.MAINTAINS_FARMLAND);
    }

    private static boolean nearWater(LevelReader level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 1, 4))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) {
                return true;
            }
        }
        return net.minecraftforge.common.FarmlandWaterManager.hasBlockWaterTicket(level, pos);
    }

    /** Every crop: the Vale's, the Overworld's, the stems; and what grows on farmland anyway. */
    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        PlantType type = plantable.getPlantType(level, pos.relative(facing));
        if (PlantType.CROP.equals(type)) {
            return true;
        }
        return super.canSustainPlant(state, level, pos, facing, plantable);
    }

    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(MOISTURE) > 0;
    }

    /** For the Vale's crops: Overworld or Selenian farmland. */
    public static boolean isFarmland(BlockState state) {
        return state.getBlock() instanceof FarmBlock;
    }

}
