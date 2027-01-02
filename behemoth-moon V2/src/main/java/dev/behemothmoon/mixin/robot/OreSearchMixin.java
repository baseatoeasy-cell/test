package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.config.BMConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** AutonomRobotic: now that it can climb, the Create robot looks as high above it as around it (32 blocks, not 16). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.OreSearch", remap = false)
public abstract class OreSearchMixin {

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 16, ordinal = 0), remap = false, require = 0)
    private int behemothmoon$haut(int n) {
        return BMConfig.ROBOT_BUILDS.get() ? 32 : n;
    }

    @ModifyConstant(method = "step", constant = @Constant(intValue = 16), remap = false, require = 0)
    private int behemothmoon$hautAussi(int n) {
        return BMConfig.ROBOT_BUILDS.get() ? 32 : n;
    }
}
