package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Minerais;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AutonomRobotic: the Create robot digs its way through the rock of every dimension ({@link Minerais}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.MechanicalExcavation", remap = false)
public abstract class MechanicalExcavationMixin {

    @Inject(method = "terrain", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$roche(BlockState state, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() && Minerais.roche(state)) {
            ci.setReturnValue(true);
        }
    }
}
