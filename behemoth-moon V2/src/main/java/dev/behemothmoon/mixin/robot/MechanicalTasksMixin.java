package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Chantier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;

/** AutonomRobotic: the Create robot goes on over soul sand, and lays planks where there is nothing under its next step ({@link Chantier}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.MechanicalTasks", remap = false)
public abstract class MechanicalTasksMixin {

    @Shadow(remap = false)
    private ArrayDeque<BlockPos> route;
    @Shadow(remap = false)
    private BlockPos routeGoal;
    @Shadow(remap = false)
    private boolean routeToDepot;
    @Shadow(remap = false)
    private int stuck;

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void behemothmoon$arrive(BlockPos but, boolean coffre, CallbackInfo ci) {
        if (but.equals(routeGoal) && coffre == routeToDepot && Chantier.arrive(this, route.peek())) {
            route.remove();
            stuck = 0;
            ci.cancel();
        }
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;m_60783_(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", remap = false), remap = false, require = 0)
    private boolean behemothmoon$sol(BlockState s, BlockGetter w, BlockPos at, Direction haut) {
        return Chantier.pose(this, w, at, s);
    }
}
