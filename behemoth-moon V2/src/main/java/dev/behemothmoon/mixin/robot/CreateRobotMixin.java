package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Chantier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** AutonomRobotic: on soul sand, the Create robot is in the block above it, and not in the sand ({@link Chantier#pieds}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.entity.create.CreateRobotEntity", remap = false)
public abstract class CreateRobotMixin extends PathfinderMob {

    protected CreateRobotMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public BlockPos blockPosition() {
        return Chantier.pieds(this, super.blockPosition());
    }

    @Override
    public int getBlockY() {
        return blockPosition().getY();
    }
}
