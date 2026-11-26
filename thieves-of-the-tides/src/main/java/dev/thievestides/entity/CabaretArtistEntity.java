package dev.thievestides.entity;

import dev.thievestides.CabaretArtists;
import dev.thievestides.Songs;
import dev.thievestides.ThievesTides;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A singer or a dancer of the cabaret. She waits in the hall; paid in doubloons (a singer: for the song chosen), she
 * takes her guest up to one of the rooms of the gallery and sings, or dances for thirty seconds, then comes back down.
 * Nobody can hurt her.
 */
public class CabaretArtistEntity extends PathfinderMob {
    public static final int IDLE = 0, LEADING = 1, WAITING = 2, SINGING = 3, DANCING = 4, RETURNING = 5;
    public static final int VARIANTS = 6;
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(CabaretArtistEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> VARIANT = SynchedEntityData.defineId(CabaretArtistEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(CabaretArtistEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> SHOW_START = SynchedEntityData.defineId(CabaretArtistEntity.class, EntityDataSerializers.INT);
    /** In Da Club on the piano: free (not working for a guest), she dances her own dance until it stops. */
    private static final EntityDataAccessor<Boolean> PARTY = SynchedEntityData.defineId(CabaretArtistEntity.class, EntityDataSerializers.BOOLEAN);
    private long partyUntil;
    @Nullable private BlockPos post;
    private long[] rooms = new long[0];
    private float[] roomYaw = new float[0];
    private int room = -1;
    @Nullable private UUID customer;
    private int song;
    private int stateTicks;
    /** The way up to the rooms: shared steps, then two per room (before its door, inside). */
    private long[] path = new long[0];
    private long[] doors = new long[0];
    private int step;
    private double lastDist = Double.MAX_VALUE;
    private int stuck;

    public CabaretArtistEntity(EntityType<? extends CabaretArtistEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        if (getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav) nav.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.45) {
            @Override
            public boolean canUse() {
                return state() == IDLE && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, (byte) 0);
        entityData.define(VARIANT, (byte) 0);
        entityData.define(STATE, (byte) IDLE);
        entityData.define(SHOW_START, 0);
        entityData.define(PARTY, false);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public boolean partying() {
        return entityData.get(PARTY);
    }

    /** The party tune plays within earshot: she dances, if she is not busy with a guest. */
    public void party(long until) {
        if (state() != IDLE) return;
        partyUntil = until;
        if (!partying()) entityData.set(PARTY, true);
    }

    public int state() {
        return entityData.get(STATE);
    }

    /** Ticks since her song or her dance began (client and server). */
    public float showTime(float partial) {
        return (int) level().getGameTime() - entityData.get(SHOW_START) + partial;
    }

    private void setState(int s) {
        entityData.set(STATE, (byte) s);
        stateTicks = 0;
    }

    /** Where she waits in the hall, the rooms of the gallery (and which way she faces in each), what she does. */
    public void settle(BlockPos post, long[] rooms, float[] yaws, int kind) {
        this.post = post.immutable();
        this.rooms = rooms;
        this.roomYaw = yaws;
        entityData.set(KIND, (byte) kind);
        restrictTo(post, 5);
    }

    public void setRoutes(long[] path, long[] doors) {
        this.path = path;
        this.doors = doors;
    }

    /** The steps from the hall to the spot of room k. */
    private BlockPos[] route(int k) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (long l : path) out.add(BlockPos.of(l));
        if (doors.length >= k * 2 + 2) {
            if (doors[k * 2] != 0L) out.add(BlockPos.of(doors[k * 2]));
            if (doors[k * 2 + 1] != 0L) out.add(BlockPos.of(doors[k * 2 + 1]));
        }
        out.add(BlockPos.of(rooms[k]));
        return out.toArray(new BlockPos[0]);
    }

    /** Walks towards a point; true once there. Hops over what blocks her if she makes no headway for three seconds. */
    private boolean walkTo(BlockPos to, double speed) {
        Vec3 at = Vec3.atBottomCenterOf(to);
        double dx = at.x - getX(), dz = at.z - getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.9 && Math.abs(at.y - getY()) < 1.6) {
            stuck = 0;
            lastDist = Double.MAX_VALUE;
            return true;
        }
        if (!getNavigation().isInProgress() || tickCount % 20 == 0) getNavigation().moveTo(at.x, at.y, at.z, speed);
        if (d < lastDist - 0.3) {
            lastDist = d;
            stuck = 0;
        } else if (++stuck > 60) {
            stuck = 0;
            lastDist = Double.MAX_VALUE;
            getNavigation().stop();
            moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            return true;
        }
        return false;
    }

    public int price() {
        return kind() == CabaretArtists.SINGER ? CabaretArtists.SINGER_PRICE : CabaretArtists.DANCER_PRICE;
    }

    public boolean busyFor(Player player) {
        return state() != IDLE && !player.getUUID().equals(customer);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
        entityData.set(VARIANT, (byte) level.getRandom().nextInt(VARIANTS));
        setCustomName(Component.literal(CabaretArtists.NAMES[level.getRandom().nextInt(CabaretArtists.NAMES.length)]));
        setCustomNameVisible(false);
        return out;
    }

    // ------------------------------------------------------------------ nobody hurts her

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return state() == IDLE || state() == LEADING || state() == RETURNING;
    }

    // ------------------------------------------------------------------ talk and pay

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (state() != IDLE && state() != RETURNING && sp.getUUID().equals(customer)) {
            TidesNetwork.sendArtist(sp, this, 2);           // "shall she stop?"
            return InteractionResult.CONSUME;
        }
        if (state() != IDLE) {
            say(sp, "busy");
            return InteractionResult.CONSUME;
        }
        getNavigation().stop();
        getLookControl().setLookAt(sp);
        TidesNetwork.sendArtist(sp, this, 0);
        return InteractionResult.CONSUME;
    }

    private void say(ServerPlayer p, String what, Object... args) {
        p.sendSystemMessage(Component.translatable("talk.thieves_tides.say", getDisplayName(),
                Component.translatable("talk.thieves_tides.artist." + what, args)).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public void answer(ServerPlayer player, int action, int arg) {
        if (action == TidesNetwork.ARTIST_STOP) {
            if (player.getUUID().equals(customer) && state() != IDLE && state() != RETURNING) {
                stopMusic();
                say(player, "stopped");
                setState(RETURNING);
            }
            return;
        }
        if (action != TidesNetwork.ARTIST_PAY || state() != IDLE) return;
        int free = freeRoom();
        if (free < 0) {
            say(player, "rooms_full");
            return;
        }
        if (!CabaretArtists.take(player, price())) {
            say(player, "too_poor", price());
            return;
        }
        customer = player.getUUID();
        room = free;
        step = 0;
        song = Mth.clamp(arg, 0, Songs.SINGER.length - 1);
        setState(LEADING);
        say(player, kind() == CabaretArtists.SINGER ? "lead_singer" : "lead_dancer");
        playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 1.3F);
    }

    /** A room of the gallery no other artist is taking a guest to (dancers like the big middle one). */
    private int freeRoom() {
        if (rooms.length == 0) return -1;
        int[] order = new int[rooms.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        if (kind() == CabaretArtists.DANCER && order.length > 1) {
            order[0] = 1;
            order[1] = 0;
        }
        for (int i : order) {
            BlockPos at = BlockPos.of(rooms[i]);
            boolean taken = !level().getEntitiesOfClass(CabaretArtistEntity.class, getBoundingBox().inflate(64.0),
                    a -> a != this && a.room == i && a.state() != IDLE && a.state() != RETURNING).isEmpty();
            if (!taken && level().isLoaded(at)) return i;
        }
        return -1;
    }

    @Nullable
    private ServerPlayer guest() {
        return customer == null || !(level() instanceof ServerLevel s) ? null : (ServerPlayer) s.getPlayerByUUID(customer);
    }

    // ------------------------------------------------------------------ her evening

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        stateTicks++;
        ServerPlayer guest = guest();
        int s = state();
        if (partying()) {
            if (s != IDLE || level().getGameTime() > partyUntil) {
                entityData.set(PARTY, false);
            } else {
                getNavigation().stop();
                return;
            }
        }
        if (s != IDLE && s != RETURNING && (guest == null || !guest.isAlive() || guest.distanceToSqr(this) > 40 * 40)) {
            stopMusic();
            setState(RETURNING);
            return;
        }
        switch (s) {
            case IDLE -> {
                if (post != null && distanceToSqr(Vec3.atBottomCenterOf(post)) > 7 * 7 && tickCount % 40 == 0) {
                    getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.6);
                }
            }
            case LEADING -> {
                BlockPos[] way = route(room);
                if (guest.distanceToSqr(this) > 10 * 10) {
                    // she waits for her guest, and looks back at him
                    getNavigation().stop();
                    getLookControl().setLookAt(guest);
                    stuck = 0;
                    if (stateTicks % 200 == 100) say(guest, "this_way");
                } else if (step >= way.length || walkTo(way[step], 0.7) && ++step >= way.length) {
                    getNavigation().stop();
                    setState(WAITING);
                }
            }
            case WAITING -> {
                hold();
                getLookControl().setLookAt(guest);
                if (guest.distanceToSqr(this) < 5.5 * 5.5) startShow(guest);
                else if (stateTicks % 200 == 60) say(guest, "come_in");
                if (stateTicks > 1800) setState(RETURNING);
            }
            case SINGING, DANCING -> {
                hold();
                float t = showTime(0.0F);
                int length = s == SINGING ? Songs.SINGER[song] : Songs.DANCE;
                if (guest.distanceToSqr(this) > 16 * 16) {
                    stopMusic();
                    say(guest, "left");
                    setState(RETURNING);
                } else if (t >= length) {
                    say(guest, s == SINGING ? "thanks_song" : "thanks_dance");
                    setState(RETURNING);
                } else if (level() instanceof ServerLevel server && tickCount % (s == SINGING ? 12 : 8) == 0) {
                    server.sendParticles(ParticleTypes.NOTE, getX(), getY() + 2.3, getZ(), 1, 0.4, 0.15, 0.4, random.nextDouble());
                }
            }
            case RETURNING -> {
                customer = null;
                if (post == null) {
                    setState(IDLE);
                    break;
                }
                if (stateTicks == 1) step = room >= 0 && room < rooms.length ? route(room).length - 2 : -1;
                // back the way she came, then to her place in the hall
                if (step >= 0 && room >= 0 && room < rooms.length) {
                    if (walkTo(route(room)[step], 0.6)) step--;
                } else if (walkTo(post, 0.6)) {
                    room = -1;
                    setState(IDLE);
                }
            }
            default -> {
            }
        }
    }

    /** Stays on her spot of the room, facing her guest's chairs. */
    private void hold() {
        getNavigation().stop();
        if (room < 0 || room >= rooms.length) return;
        BlockPos to = BlockPos.of(rooms[room]);
        Vec3 at = Vec3.atBottomCenterOf(to);
        if (distanceToSqr(at.x, getY(), at.z) > 0.25) moveTo(at.x, getY(), at.z, roomYaw[room], 0.0F);
        setYRot(roomYaw[room]);
        yBodyRot = roomYaw[room];
        if (state() != WAITING) yHeadRot = roomYaw[room];
    }

    private void startShow(ServerPlayer guest) {
        boolean singer = kind() == CabaretArtists.SINGER;
        entityData.set(SHOW_START, (int) level().getGameTime());
        setState(singer ? SINGING : DANCING);
        SoundEvent sound = singer ? ThievesTides.SINGER_SONGS.get(song).get() : ThievesTides.DANCE_SONG.get();
        level().playSound(null, getX(), getY() + 1.5, getZ(), sound, SoundSource.RECORDS, 1.0F, 1.0F);
        say(guest, singer ? "begin_song" : "begin_dance", Component.translatable("song.thieves_tides.singer." + song));
    }

    private void stopMusic() {
        if (!(level() instanceof ServerLevel server)) return;
        int s = state();
        if (s != SINGING && s != DANCING) return;
        ResourceLocation id = s == SINGING ? ThievesTides.SINGER_SONGS.get(song).getId() : ThievesTides.DANCE_SONG.getId();
        for (ServerPlayer p : server.players()) {
            if (p.distanceToSqr(this) < 64 * 64) p.connection.send(new ClientboundStopSoundPacket(id, SoundSource.RECORDS));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        stopMusic();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ data

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Kind", (byte) kind());
        tag.putByte("Variant", (byte) variant());
        if (post != null) tag.putLong("Post", post.asLong());
        tag.putLongArray("Rooms", rooms);
        tag.putLongArray("Path", path);
        tag.putLongArray("Doors", doors);
        int[] yaws = new int[roomYaw.length];
        for (int i = 0; i < yaws.length; i++) yaws[i] = Math.round(roomYaw[i]);
        tag.putIntArray("RoomYaw", yaws);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(KIND, tag.getByte("Kind"));
        entityData.set(VARIANT, tag.getByte("Variant"));
        if (tag.contains("Post")) {
            post = BlockPos.of(tag.getLong("Post"));
            restrictTo(post, 5);
        }
        rooms = tag.getLongArray("Rooms");
        path = tag.getLongArray("Path");
        doors = tag.getLongArray("Doors");
        int[] yaws = tag.getIntArray("RoomYaw");
        roomYaw = new float[rooms.length];
        for (int i = 0; i < roomYaw.length && i < yaws.length; i++) roomYaw[i] = yaws[i];
        setState(IDLE);
    }
}
