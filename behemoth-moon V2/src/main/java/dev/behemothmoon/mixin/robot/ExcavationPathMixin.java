package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Chantier;
import dev.behemothmoon.robot.Minerais;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AutonomRobotic: the Create robot also finds its way through what is dug with a shovel (snow, mud...), as it digs it ({@link Minerais#vitesse});
 * and where there is nothing to stand on, as it lays planks there ({@link Chantier}).
 */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.ExcavationPath", remap = false)
public abstract class ExcavationPathMixin {

    @Shadow(remap = false)
    private double blockCost(BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "computeBlockCost", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void behemothmoon$cout(BlockPos pos, CallbackInfoReturnable<Double> ci) {
        double c = ci.getReturnValueD();
        if (Double.isInfinite(c)) {
            if (Minerais.alaPelle(this, pos)) {
                ci.setReturnValue(4.0D);
            } else if (Minerais.planches(this, pos)) {
                ci.setReturnValue(0.5D);
            }
        } else if (c == 0.0D) {
            double mal = Chantier.malsain(this, pos);
            if (mal > 0.0D) {
                ci.setReturnValue(mal);
            }
        }
    }

    /** What it costs to stand there: the three blocks to clear, and the floor to lay if there is none. */
    @Inject(method = "lambda$standingCost$0", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void behemothmoon$debout(BlockPos pos, CallbackInfoReturnable<Double> ci) {
        if (ci.getReturnValue() != null && Double.isInfinite(ci.getReturnValue())) {
            double sol = Chantier.sol(this, pos.below());
            if (Double.isFinite(sol)) {
                ci.setReturnValue(sol + blockCost(pos) + blockCost(pos.above()) + blockCost(pos.above(2)));
            }
        }
    }

    /** More ways to look at: more of them at a time, so that the robot does not stand there thinking. */
    @ModifyConstant(method = "step", constant = @Constant(intValue = 128), remap = false, require = 0)
    private int behemothmoon$vite(int n) {
        return 600;
    }

    @ModifyConstant(method = "step", constant = @Constant(intValue = 16000), remap = false, require = 0)
    private int behemothmoon$loin(int n) {
        return 48000;
    }
}
