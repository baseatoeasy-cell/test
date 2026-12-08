package dev.behemothmoon.farm;

import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** v2.20.0 - a Fève de treille is planted only against a support (fence or wall), with the block above free. */
public class FeveSeedItem extends ItemNameBlockItem {

    public FeveSeedItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean canPlace(BlockPlaceContext ctx, BlockState state) {
        return FeveBlock.supported(ctx.getLevel(), ctx.getClickedPos()) && ctx.getLevel().getBlockState(ctx.getClickedPos().above()).isAir()
                && super.canPlace(ctx, state);
    }
}
