package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** v2.50.0 - something two blocks tall: part 0 at its foot, part 1 above; one falls with the other. */
public abstract class DeuxHauteurs extends HorizontalDirectionalBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);
    private final VoxelShape bas, haut;

    protected DeuxHauteurs(Properties p, VoxelShape bas, VoxelShape haut) {
        super(p);
        this.bas = bas;
        this.haut = haut;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART);
    }

    public static BlockPos pied(BlockState s, BlockPos p) {
        return s.getValue(PART) == 0 ? p : p.below();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockPos p = c.getClickedPos();
        return p.getY() < c.getLevel().getMaxBuildHeight() - 1 && c.getLevel().getBlockState(p.above()).canBeReplaced(c) ? defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()) : null;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) {
        l.setBlock(p.above(), s.setValue(PART, 1), 3);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos q) {
        boolean autre = d == (s.getValue(PART) == 0 ? Direction.UP : Direction.DOWN);
        return autre && !(o.is(this) && !o.getValue(PART).equals(s.getValue(PART))) ? Blocks.AIR.defaultBlockState() : s;
    }

    /** (Broken by its top in creative: its foot must not fall as an item.) */
    @Override
    public void playerWillDestroy(Level l, BlockPos p, BlockState s, net.minecraft.world.entity.player.Player j) {
        if (!l.isClientSide && j.isCreative() && s.getValue(PART) == 1 && l.getBlockState(p.below()).is(this)) {
            l.setBlock(p.below(), Blocks.AIR.defaultBlockState(), 35);
        }
        super.playerWillDestroy(l, p, s, j);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(PART) == 0 ? bas : haut;
    }
}
