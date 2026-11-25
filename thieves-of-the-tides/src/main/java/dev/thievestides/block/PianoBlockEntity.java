package dev.thievestides.block;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.entity.Seafarer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The piano's music: "What shall we do with the drunken sailor" (traditional), an eighth note every 4 ticks. The
 * piano plays the tune and the bass; a fiddler nearby doubles the tune an octave up, a lute player strums the chords
 * with a tambourine on the off-beats.
 */
public class PianoBlockEntity extends BlockEntity {
    /** Tune in eighths: harp pitch (0 = F#3) and length; -1 = rest. Eight lines of two bars (16 eighths). */
    private static final int[][] LINES = {
            {15, 2, 15, 1, 15, 1, 15, 2, 15, 1, 15, 1, 15, 2, 8, 2, 11, 2, 15, 2},
            {13, 2, 13, 1, 13, 1, 13, 2, 13, 1, 13, 1, 13, 2, 6, 2, 10, 2, 13, 2},
            {15, 2, 15, 1, 15, 1, 15, 2, 15, 1, 15, 1, 15, 2, 17, 2, 18, 2, 20, 2},
            {18, 2, 15, 2, 13, 2, 10, 2, 8, 4, -1, 4},
            {15, 4, 15, 4, 15, 2, 8, 2, 11, 2, 15, 2},
            {13, 4, 13, 4, 13, 2, 6, 2, 10, 2, 13, 2},
            {15, 4, 15, 4, 15, 2, 17, 2, 18, 2, 20, 2},
            {18, 2, 15, 2, 13, 2, 10, 2, 8, 4, -1, 4}};
    /** Chord of each bar: 0 = D minor, 1 = C major. */
    private static final int[] BARS = {0, 0, 1, 1, 0, 0, 1, 0, 0, 0, 1, 1, 0, 0, 1, 0};
    private static final int[] TUNE = new int[16 * LINES.length];
    private static final int STEP = 4;

    static {
        int i = 0;
        for (int[] line : LINES) {
            for (int k = 0; k < line.length; k += 2) {
                TUNE[i] = line[k];
                for (int r = 1; r < line[k + 1]; r++) TUNE[i + r] = -2;
                i += line[k + 1];
            }
        }
    }

    private int step;
    private long playerUntil;

    public PianoBlockEntity(BlockPos pos, BlockState state) {
        super(ThievesTides.PIANO_BE.get(), pos, state);
    }

    public void toggle(Player player) {
        if (level == null) return;
        if (playerUntil > level.getGameTime()) {
            playerUntil = 0;
        } else {
            playerUntil = level.getGameTime() + 20 * 120;
            step = 0;
            player.displayClientMessage(Component.translatable("message.thieves_tides.piano").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        }
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PianoBlockEntity piano) {
        if (level.getGameTime() % STEP != 0 || !(level instanceof ServerLevel server)) return;
        Vec3 c = Vec3.atCenterOf(pos);
        boolean byHand = piano.playerUntil > level.getGameTime();
        List<PirateEntity> band = level.getEntitiesOfClass(PirateEntity.class, new AABB(pos).inflate(12.0, 4.0, 12.0),
                p -> p.isAlive() && p.role() != 0 && !p.isAggressive());
        boolean pianist = band.stream().anyMatch(p -> p.role() == Seafarer.ROLE_PIANO && p.distanceToSqr(c) < 3.5 * 3.5);
        if (!pianist && !byHand) {
            piano.step = 0;
            return;
        }
        if (level.getNearestPlayer(c.x, c.y, c.z, 48.0, false) == null) return;
        boolean fiddle = band.stream().anyMatch(p -> p.role() == Seafarer.ROLE_FIDDLE);
        boolean lute = band.stream().anyMatch(p -> p.role() == Seafarer.ROLE_LUTE);
        int i = piano.step % TUNE.length;
        int note = TUNE[i];
        int beat = i % 8;                          // eighths within the bar
        int chord = BARS[(i / 8) % BARS.length];
        if (note >= 0) {
            play(server, pos, SoundEvents.NOTE_BLOCK_HARP, note, 1.0F);
            if (fiddle) play(server, pos, SoundEvents.NOTE_BLOCK_FLUTE, note, 0.55F);
            server.sendParticles(ParticleTypes.NOTE, c.x, c.y + 1.1, c.z, 1, 0.4, 0.1, 0.4, note / 24.0);
        }
        // the left hand: root on the first beat, fifth on the third
        if (beat == 0) play(server, pos, SoundEvents.NOTE_BLOCK_BASS, chord == 0 ? 8 : 6, 0.9F);
        if (beat == 4) play(server, pos, SoundEvents.NOTE_BLOCK_BASS, chord == 0 ? 3 : 1, 0.8F);
        if (lute && (beat == 2 || beat == 6)) {
            int[] tri = chord == 0 ? new int[]{8, 11, 15} : new int[]{6, 10, 13};
            for (int n : tri) play(server, pos, SoundEvents.NOTE_BLOCK_GUITAR, n, 0.5F);
            play(server, pos, SoundEvents.NOTE_BLOCK_HAT, 12, 0.35F);
        }
        if (lute && beat % 4 == 0) play(server, pos, SoundEvents.NOTE_BLOCK_BASEDRUM, 6, 0.4F);
        piano.step++;
    }

    private static void play(ServerLevel level, BlockPos pos, Holder<SoundEvent> sound, int note, float volume) {
        float pitch = (float) Math.pow(2.0, (note - 12) / 12.0);
        level.playSound(null, pos, sound.value(), SoundSource.RECORDS, volume * 1.6F, pitch);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("PlayerUntil", playerUntil);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        playerUntil = tag.getLong("PlayerUntil");
    }
}
