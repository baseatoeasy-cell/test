package dev.behemothmoon.block;

import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * The Meteor Beacon: on a beacon-like pyramid, it calls falling stars onto the monsters around.
 * Right-click opens its menu (pyramid, power, range, materials, on/off).
 */
public class MeteorBeaconBlock extends BaseEntityBlock {

    public MeteorBeaconBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MeteorBeaconBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, ModBlocks.METEOR_BEACON_ENTITY.get(), MeteorBeaconBlockEntity::clientTick)
                : createTickerHelper(type, ModBlocks.METEOR_BEACON_ENTITY.get(), MeteorBeaconBlockEntity::serverTick);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MeteorBeaconBlockEntity beacon) {
            beacon.recompute();
            beacon.awardFor(serverPlayer);
            BMNetwork.openBeacon(serverPlayer, beacon.info());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
