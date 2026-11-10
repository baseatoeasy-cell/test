package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/** Turret damage types (data/sentinelles/damage_type/*.json). The sonic one bypasses armor (tags). */
public final class ModDamage {

    public static final ResourceKey<DamageType> TURRET = ResourceKey.create(Registries.DAMAGE_TYPE, Sentinelles.id("turret"));
    public static final ResourceKey<DamageType> TURRET_SONIC = ResourceKey.create(Registries.DAMAGE_TYPE, Sentinelles.id("turret_sonic"));

    public static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    public static boolean isTurretDamage(DamageSource source) {
        return source.is(TURRET) || source.is(TURRET_SONIC);
    }

    private ModDamage() {
    }
}
