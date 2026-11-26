package dev.thievestides.block;

import dev.thievestides.Songs;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.entity.Seafarer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * The piano's music. Its pianist plays his list of five tunes while someone is there to hear; a player can ask for a
 * tune on the piano's menu. Tune 0, "What shall we do with the drunken sailor" (traditional), is played on note
 * blocks, an eighth every 4 ticks: the piano plays the tune and the bass, the fiddler doubles the tune and the lute
 * player strums the chords, each from where he stands. Tunes 1 to 4 are recordings, heard from the middle of the band.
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
    /** The tune being played: -1 none, 0 the drunken sailor on note blocks, 1..4 the recorded tunes. */
    private int song = -1;
    private long songStart;
    /** A player asked for this tune: it is played once, then the pianist goes back to his own list. */
    private boolean requested;
    /** Silence asked for on the menu: the pianist does not play again until then (a whole day), or until a tune is asked for. */
    private long silentUntil;
    /** The tune that makes the whole room dance (the piano's menu, third line: In Da Club). */
    public static final int PARTY_SONG = 2;

    public PianoBlockEntity(BlockPos pos, BlockState state) {
        super(ThievesTides.PIANO_BE.get(), pos, state);
    }

    public int song() {
        return song;
    }

    /** A player chose a tune on the piano's menu (-1: silence). */
    public void request(ServerPlayer player, int tune) {
        if (level == null || tune < -1 || tune >= Songs.PIANO.length) return;
        start((ServerLevel) level, tune);
        requested = tune >= 0;
        silentUntil = tune < 0 ? level.getGameTime() + 24000L : 0L;
        if (tune >= 0) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.piano.playing",
                    Component.translatable("song.thieves_tides.piano." + tune)).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        }
    }

    private void start(ServerLevel level, int tune) {
        stopRecording(level);
        song = tune;
        songStart = level.getGameTime();
        step = 0;
        if (tune >= 1) {
            Vec3 c = stage(level);
            level.playSound(null, c.x, c.y, c.z, ThievesTides.PIANO_SONGS.get(tune - 1).get(), SoundSource.RECORDS, 1.2F, 1.0F);
        }
        setChanged();
    }

    /** Stops a recorded tune for everyone around (a note-block tune just stops being played). */
    private void stopRecording(ServerLevel level) {
        if (song < 1) return;
        var id = ThievesTides.PIANO_SONGS.get(song - 1).getId();
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(Vec3.atCenterOf(worldPosition)) < 80 * 80) p.connection.send(new ClientboundStopSoundPacket(id, SoundSource.RECORDS));
        }
    }

    /** The middle of the band: the piano and its musicians. */
    private Vec3 stage(ServerLevel level) {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        List<PirateEntity> band = level.getEntitiesOfClass(PirateEntity.class, new AABB(worldPosition).inflate(12.0, 4.0, 12.0), p -> p.isAlive() && p.role() != 0);
        if (band.isEmpty()) return c;
        double x = c.x, y = c.y, z = c.z;
        for (PirateEntity p : band) {
            x += p.getX();
            y += p.getY() + 1.0;
            z += p.getZ();
        }
        return new Vec3(x / (band.size() + 1), y / (band.size() + 1), z / (band.size() + 1));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PianoBlockEntity piano) {
        if (!(level instanceof ServerLevel server)) return;
        long now = level.getGameTime();
        Vec3 c = Vec3.atCenterOf(pos);
        if (now % 20 == 0) {
            List<PirateEntity> band = level.getEntitiesOfClass(PirateEntity.class, new AABB(pos).inflate(12.0, 4.0, 12.0),
                    p -> p.isAlive() && p.role() != 0 && !p.isAggressive());
            boolean pianist = band.stream().anyMatch(p -> p.role() == Seafarer.ROLE_PIANO && p.distanceToSqr(c) < 3.5 * 3.5);
            boolean audience = level.getNearestPlayer(c.x, c.y, c.z, 40.0, false) != null && now >= piano.silentUntil;
            if (piano.song >= 0 && now - piano.songStart >= Songs.PIANO[piano.song]) {
                // the tune is over: the pianist plays the next one of his list, or the piano falls silent
                int next = pianist && audience ? (piano.song + 1) % Songs.PIANO.length : -1;
                piano.requested = false;
                piano.start(server, next);
            } else if (piano.song < 0 && pianist && audience) {
                piano.start(server, 0);
            } else if (piano.song >= 0 && !piano.requested && (!pianist || !audience)) {
                piano.start(server, -1);
            }
        }
        if (piano.song == PARTY_SONG && now % 20 == 10) {
            // In Da Club: every pirate who can hear it dances (not Copix, not the pianist playing it)
            for (PirateEntity p : level.getEntitiesOfClass(PirateEntity.class, new AABB(pos).inflate(32.0, 10.0, 32.0),
                    p -> p.isAlive() && !(p instanceof dev.thievestides.entity.CopixEntity) && p.role() != Seafarer.ROLE_PIANO)) {
                p.dance(now + 45);
            }
            // and the singers and dancers who are free dance their own (CabaretArtistEntity, ArtistModel.twerk)
            for (dev.thievestides.entity.CabaretArtistEntity a : level.getEntitiesOfClass(dev.thievestides.entity.CabaretArtistEntity.class,
                    new AABB(pos).inflate(32.0, 10.0, 32.0), a -> a.isAlive())) {
                a.party(now + 45);
            }
        }
        if (piano.song != 0 || now % STEP != 0) return;
        // the drunken sailor on note blocks: each musician plays his part from where he stands
        List<PirateEntity> band = level.getEntitiesOfClass(PirateEntity.class, new AABB(pos).inflate(12.0, 4.0, 12.0),
                p -> p.isAlive() && p.role() != 0 && !p.isAggressive());
        PirateEntity fiddler = band.stream().filter(p -> p.role() == Seafarer.ROLE_FIDDLE).findFirst().orElse(null);
        PirateEntity luter = band.stream().filter(p -> p.role() == Seafarer.ROLE_LUTE).findFirst().orElse(null);
        int i = piano.step % TUNE.length;
        int note = TUNE[i];
        int beat = i % 8;                          // eighths within the bar
        int chord = BARS[(i / 8) % BARS.length];
        if (note >= 0) {
            play(server, c, SoundEvents.NOTE_BLOCK_HARP, note, 1.0F);
            server.sendParticles(ParticleTypes.NOTE, c.x, c.y + 1.1, c.z, 1, 0.4, 0.1, 0.4, note / 24.0);
            if (fiddler != null) {
                Vec3 f = fiddler.position().add(0, 1.5, 0);
                play(server, f, SoundEvents.NOTE_BLOCK_FLUTE, note, 0.6F);
                if (beat % 2 == 0) server.sendParticles(ParticleTypes.NOTE, f.x, f.y + 0.6, f.z, 1, 0.2, 0.1, 0.2, (note + 6) / 24.0);
            }
        }
        // the left hand: root on the first beat, fifth on the third
        if (beat == 0) play(server, c, SoundEvents.NOTE_BLOCK_BASS, chord == 0 ? 8 : 6, 0.9F);
        if (beat == 4) play(server, c, SoundEvents.NOTE_BLOCK_BASS, chord == 0 ? 3 : 1, 0.8F);
        if (luter != null) {
            Vec3 l = luter.position().add(0, 1.0, 0);
            if (beat == 2 || beat == 6) {
                int[] tri = chord == 0 ? new int[]{8, 11, 15} : new int[]{6, 10, 13};
                for (int n : tri) play(server, l, SoundEvents.NOTE_BLOCK_GUITAR, n, 0.55F);
                play(server, l, SoundEvents.NOTE_BLOCK_HAT, 12, 0.35F);
                server.sendParticles(ParticleTypes.NOTE, l.x, l.y + 1.2, l.z, 1, 0.2, 0.1, 0.2, tri[1] / 24.0);
            }
            if (beat % 4 == 0) play(server, l, SoundEvents.NOTE_BLOCK_BASEDRUM, 6, 0.4F);
        }
        piano.step++;
    }

    private static void play(ServerLevel level, Vec3 at, Holder<SoundEvent> sound, int note, float volume) {
        float pitch = (float) Math.pow(2.0, (note - 12) / 12.0);
        level.playSound(null, at.x, at.y, at.z, sound.value(), SoundSource.RECORDS, volume * 1.6F, pitch);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Song", song);
        tag.putLong("SongStart", songStart);
        tag.putLong("SilentUntil", silentUntil);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        song = tag.contains("Song") ? tag.getInt("Song") : -1;
        songStart = tag.getLong("SongStart");
        silentUntil = tag.getLong("SilentUntil");
    }
}
