package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Minerais;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AutonomRobotic: the Create robot also finds its way through what is dug with a shovel (snow, mud...), as it digs it ({@link Minerais#vitesse}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.ExcavationPath", remap = false)
public abstract class ExcavationPathMixin {

    @Inject(method = "computeBlockCost", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void behemothmoon$cout(BlockPos pos, CallbackInfoReturnable<Double> ci) {
        if (Double.isInfinite(ci.getReturnValueD()) && Minerais.alaPelle(this, pos)) {
            ci.setReturnValue(4.0D);
        }
    }
}
