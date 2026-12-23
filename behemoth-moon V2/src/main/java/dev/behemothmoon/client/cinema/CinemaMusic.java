package dev.behemothmoon.client.cinema;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** v2.38.0 - the film's music and the air of each land: heard everywhere alike, coming in and going out gently. */
public final class CinemaMusic extends AbstractTickableSoundInstance {

    private final float full;
    private final float in;
    private float level, out = -1;

    private CinemaMusic(SoundEvent sound, SoundSource source, float in, float full) {
        super(sound, source, SoundInstance.createUnseededRandom());
        this.full = full;
        this.in = in;
        this.level = in <= 0 ? 1 : 0.02F;
        this.volume = level * full;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.looping = false;
    }

    static CinemaMusic play(SoundEvent sound, SoundSource source, float in, float full) {
        CinemaMusic m = new CinemaMusic(sound, source, in, full);
        Minecraft.getInstance().getSoundManager().play(m);
        return m;
    }

    void fade(float seconds) {
        out = Math.max(0.05F, seconds);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (out > 0) {
            level -= 0.05F / out;
            if (level <= 0) {
                stop();
                return;
            }
        } else if (level < 1) {
            level = Math.min(1, level + 0.05F / Math.max(0.05F, in));
        }
        volume = level * full;
    }
}
