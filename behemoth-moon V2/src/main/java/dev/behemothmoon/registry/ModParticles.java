package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The mod's particles (v2.11.0): the fireflies of the Selenian vale, free or in a jar. */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, BehemothMoon.MOD_ID);

    public static final RegistryObject<SimpleParticleType> FIREFLY = PARTICLES.register("firefly", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> JAR_FIREFLY = PARTICLES.register("jar_firefly", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
