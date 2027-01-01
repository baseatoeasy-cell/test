package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Minerais;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AutonomRobotic: every ore of every mod is one for the robots ({@link Minerais}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.RobotWork", remap = false)
public abstract class RobotWorkMixin {

    @Inject(method = "isOre", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$minerai(BlockState state, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() && Minerais.minerai(state)) {
            ci.setReturnValue(true);
        }
    }
}
