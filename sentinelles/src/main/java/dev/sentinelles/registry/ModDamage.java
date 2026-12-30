package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Turret damage types (data/sentinelles/damage_type/*.json). The sonic one bypasses armor (tags). */
public final class ModDamage {

    public static final ResourceKey<DamageType> TURRET = ResourceKey.create(Registries.DAMAGE_TYPE, Sentinelles.id("turret"));
    public static final ResourceKey<DamageType> TURRET_FIRE = ResourceKey.create(Registries.DAMAGE_TYPE, Sentinelles.id("turret_fire"));
    public static final ResourceKey<DamageType> TURRET_SONIC = ResourceKey.create(Registries.DAMAGE_TYPE, Sentinelles.id("turret_sonic"));

    public static final ResourceKey<DamageType> TURRET_SOLAR = ResourceKey.create(Registries.DAMAGE_TYPE, Sentinelles.id("turret_solar"));

    public static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    /** Turret damage credited to a player (no direct entity): the victim then drops XP and player loot. */
    public static DamageSource source(Level level, ResourceKey<DamageType> key, @Nullable Entity credit) {
        if (credit == null) {
            return source(level, key);
        }
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key),
                null, credit);
    }

    public static boolean isTurretDamage(DamageSource source) {
        return source.is(TURRET) || source.is(TURRET_SONIC) || source.is(TURRET_FIRE) || source.is(TURRET_SOLAR);
    }

    private ModDamage() {
    }
}
