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

    // v2.26.0 - Ysmera's blood magic (Graveur des sceaux, Aiguilleur de sang) and the Legion's shield: drawn by
    // client/BloodMagic (additive light). With a count of 0, the three "speeds" carry the particle's own data.
    public static final RegistryObject<SimpleParticleType> SCEAU_SANG = PARTICLES.register("sceau_sang", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ANNEAU_SANG = PARTICLES.register("anneau_sang", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ANNEAU_OR = PARTICLES.register("anneau_or", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> LUEUR_SANG = PARTICLES.register("lueur_sang", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> ECLAT_SANG = PARTICLES.register("eclat_sang", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> ETINCELLE = PARTICLES.register("etincelle", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> RAYON_SANG = PARTICLES.register("rayon_sang", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> RUNE_SANG = PARTICLES.register("rune_sang", () -> new SimpleParticleType(false));

    // v2.27.0 - the Drake de Vesh's fire (its jet, its fireball) and the embers: drawn as light too
    public static final RegistryObject<SimpleParticleType> FLAMME_DRAKE = PARTICLES.register("flamme_drake", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> BRAISE = PARTICLES.register("braise", () -> new SimpleParticleType(false));

    // Khar'Zuul's fight (client/BloodMagic): gold, embers and red, drawn as light
    public static final RegistryObject<SimpleParticleType> KHAR_OR = PARTICLES.register("khar_or", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> KHAR_BRAISE = PARTICLES.register("khar_braise", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> KHAR_CENDRE = PARTICLES.register("khar_cendre", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> KHAR_ROUGE = PARTICLES.register("khar_rouge", () -> new SimpleParticleType(true));

    /** v2.38.0 - the billows of the Dragon Gauntlet (client/Flammes). */
    public static final RegistryObject<SimpleParticleType> BRASIER = PARTICLES.register("brasier", () -> new SimpleParticleType(true));

    // v2.31.0 - the regional anvils' forge sparks, one family per anvil (client/ForgeSparks)
    public static final RegistryObject<SimpleParticleType> FORGE_SELENITE = PARTICLES.register("forge_selenite", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FORGE_ARGENT = PARTICLES.register("forge_argent", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FORGE_SANGUINITE = PARTICLES.register("forge_sanguinite", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FORGE_HELIORITE = PARTICLES.register("forge_heliorite", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FORGE_FLASH = PARTICLES.register("forge_flash", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
