package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/** v2.32.0 - the twelve gestures' sounds (ChatGPT's Val V4 audio, mono 48 kHz), played once by the server on the beat. */
public final class ValSounds {

    private static final DeferredRegister<SoundEvent> REG = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BehemothMoon.MOD_ID);
    private static final Map<ValBrain.Job, RegistryObject<SoundEvent>> EVENTS = new EnumMap<>(ValBrain.Job.class);

    static {
        for (ValBrain.Job j : ValBrain.Job.values()) {
            EVENTS.put(j, REG.register(j.sound, () -> SoundEvent.createVariableRangeEvent(BehemothMoon.id(j.sound))));
        }
    }

    public static void register(IEventBus modBus) {
        REG.register(modBus);
    }

    public static SoundEvent of(ValBrain.Job job) {
        return EVENTS.get(job).get();
    }

    private ValSounds() {
    }
}
