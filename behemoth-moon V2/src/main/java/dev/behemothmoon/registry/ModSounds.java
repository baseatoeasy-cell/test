package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BehemothMoon.MOD_ID);

    static {
        // v2.19.0: the creatures' own sounds
        ModCreatureSounds.init();
    }

    /** One-shot boss roar played when the Behemoth Moon rises. */
    public static final RegistryObject<SoundEvent> BEHEMOTH_RISE = register("behemoth_rise");
    /** Looping dark drone used as the moon's soundtrack by Enhanced Celestials. */
    public static final RegistryObject<SoundEvent> BEHEMOTH_AMBIENCE = register("behemoth_ambience");
    /** Bright jingle at the start of the Happy Day. */
    public static final RegistryObject<SoundEvent> HAPPY_DAY = register("happy_day");
    /** Fanfare for EPIC and LEGENDARY advancements. */
    public static final RegistryObject<SoundEvent> EPIC_UNLOCK = register("epic_unlock");
    /** Chime for RARE advancements. */
    public static final RegistryObject<SoundEvent> RARE_UNLOCK = register("rare_unlock");
    /** A falling star leaving the Meteor Beacon's beam (rushing air + glint). */
    public static final RegistryObject<SoundEvent> STAR_LAUNCH = register("star_launch");
    /** A falling star hitting its target (thump + crackling debris). */
    public static final RegistryObject<SoundEvent> STAR_IMPACT = register("star_impact");

    /** The hum of the Watcher of the Dawn (looping choir), heard when you look at it. */
    public static final RegistryObject<SoundEvent> PRESENCE_DAWN = register("presence_dawn");
    /** The hum of the Watcher of the Dusk (looping drone, breath and heartbeat), heard when you look at it. */
    public static final RegistryObject<SoundEvent> PRESENCE_DUSK = register("presence_dusk");
    /** Meeting the Dawn's eyes. */
    public static final RegistryObject<SoundEvent> PRESENCE_DAWN_GAZE = register("presence_dawn_gaze");
    /** Meeting the Dusk's eyes. */
    public static final RegistryObject<SoundEvent> PRESENCE_DUSK_GAZE = register("presence_dusk_gaze");

    // v2.38.0 - the film of the first arrival: its two pieces (the journey, the sky and the title) and the air of each land
    public static final RegistryObject<SoundEvent> CINEMA_VOYAGE = register("cinema.voyage");
    public static final RegistryObject<SoundEvent> CINEMA_CIEL = register("cinema.ciel");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_VAL = register("cinema.air_val");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_MER = register("cinema.air_mer");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_FOND = register("cinema.air_fond");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_GROTTE = register("cinema.air_grotte");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_CENDRE = register("cinema.air_cendre");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_RIVAGE = register("cinema.air_rivage");
    public static final RegistryObject<SoundEvent> CINEMA_AIR_NUIT = register("cinema.air_nuit");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(BehemothMoon.id(name)));
    }

    private ModSounds() {
    }
}
