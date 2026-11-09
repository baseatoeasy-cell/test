package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BehemothMoon.MOD_ID);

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

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(BehemothMoon.id(name)));
    }

    private ModSounds() {
    }
}
