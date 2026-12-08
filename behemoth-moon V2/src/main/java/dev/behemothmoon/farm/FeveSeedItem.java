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
        boolean ok = FeveBlock.supported(ctx.getLevel(), ctx.getClickedPos()) && ctx.getLevel().getBlockState(ctx.getClickedPos().above()).isAir()
                && super.canPlace(ctx, state);
        if (!ok && ctx.getLevel().isClientSide && ctx.getPlayer() != null) {
            // v2.21.0 (Alexandre: nothing tells where it goes): what it needs, in the action bar
            boolean farmland = ctx.getLevel().getBlockState(ctx.getClickedPos().below()).getBlock() instanceof net.minecraft.world.level.block.FarmBlock;
            ctx.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    !farmland ? "behemothmoon.feve.need_farmland" : !FeveBlock.supported(ctx.getLevel(), ctx.getClickedPos())
                            ? "behemothmoon.feve.need_support" : "behemothmoon.feve.need_room"), true);
        }
        return ok;
    }
}
