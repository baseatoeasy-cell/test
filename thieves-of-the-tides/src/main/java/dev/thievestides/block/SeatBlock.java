package dev.thievestides.block;

import dev.thievestides.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A chair, a stool or a bench: right click to sit down (sneak to get up). */
public class SeatBlock extends DecorBlock {
    private final double seat;

    /** @param seat height of the seat in pixels */
    public SeatBlock(Properties props, double[] box, double seat) {
        super(props, box, false, true);
        this.seat = seat / 16.0;
    }

    public double seatHeight() {
        return seat;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isPassenger()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return SeatEntity.sit(player, pos) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }
}
