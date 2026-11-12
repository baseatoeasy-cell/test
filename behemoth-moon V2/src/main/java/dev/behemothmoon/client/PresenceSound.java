package dev.behemothmoon.client;

import dev.behemothmoon.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * The hum of a Presence: a looping chord (the Dawn) or drone (the Dusk) that swells as you turn your eyes toward it
 * and fades when you look away. Not positional: it is everywhere at once.
 */
final class PresenceSound extends AbstractTickableSoundInstance {

    private static PresenceSound playing;
    private static long clientTicks;

    private final int kind;
    private long lastTick;

    private PresenceSound(int kind) {
        super((kind == 1 ? ModSounds.PRESENCE_DAWN : ModSounds.PRESENCE_DUSK).get(), SoundSource.AMBIENT,
                SoundInstance.createUnseededRandom());
        this.kind = kind;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.lastTick = clientTicks;
    }

    static void clientTick() {
        clientTicks++;
    }

    /** Keeps the hum of this Presence alive while it should be heard. */
    static void keep(int kind, float target) {
        if (playing != null && (playing.isStopped() || clientTicks - playing.lastTick > 40L)) {
            playing = null; // stopped, or dropped by the sound engine (world change, sound reload...)
        }
        if (target > 0.02F && (playing == null || playing.kind != kind)) {
            if (playing != null) {
                playing.stop();
            }
            playing = new PresenceSound(kind);
            Minecraft.getInstance().getSoundManager().play(playing);
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        this.lastTick = clientTicks;
        float target = SkyWatcherRenderer.humVolume(this.kind);
        this.volume += (target - this.volume) * 0.08F;
        if (target <= 0.0F && this.volume < 0.005F) {
            this.stop();
        }
    }
}
