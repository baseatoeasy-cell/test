package dev.sentinelles.turret;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/** Which valid target a turret picks first. */
public enum TargetPriority {
    CLOSEST,
    WEAKEST,
    STRONGEST;

    public Comparator<LivingEntity> comparator(Vec3 from) {
        Comparator<LivingEntity> byDistance = Comparator.comparingDouble(e -> e.distanceToSqr(from));
        return switch (this) {
            case CLOSEST -> byDistance;
            case WEAKEST -> Comparator.<LivingEntity>comparingDouble(LivingEntity::getHealth).thenComparing(byDistance);
            case STRONGEST -> Comparator.<LivingEntity>comparingDouble(e -> -e.getMaxHealth()).thenComparing(byDistance);
        };
    }

    public TargetPriority next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static TargetPriority byIndex(int index) {
        return index >= 0 && index < values().length ? values()[index] : CLOSEST;
    }
}
