package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Chantier;
import dev.behemothmoon.robot.Minerais;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AutonomRobotic: the Create robot digs its way through the rock of every dimension ({@link Minerais}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.MechanicalExcavation", remap = false)
public abstract class MechanicalExcavationMixin {

    @Inject(method = "terrain", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$roche(BlockState state, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() && (Minerais.roche(state) || Chantier.planche(state))) {
            ci.setReturnValue(true);
        }
    }

    /** An ore that is dug with a shovel (in mud, in sand) is dug too; the black nickel waits for its tempered pickaxe, instead of being lost. */
    @Inject(method = "speed", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$vitesse(@Coerce Mob robot, BlockPos pos, CallbackInfoReturnable<Float> ci) {
        float avant = ci.getReturnValueF();
        float v = Minerais.vitesse(robot, pos, avant);
        if (v != avant) {
            ci.setReturnValue(v);
        }
    }

    @Inject(method = "allowed", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$permis(@Coerce Mob robot, BlockPos pos, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() && Minerais.permis(robot, pos)) {
            ci.setReturnValue(true);
        }
    }
}
