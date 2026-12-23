package dev.behemothmoon.world;

import com.mojang.datafixers.util.Pair;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.SelenianAltarBlock;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The way to Behemoon and back (v2.8.0), like a Bifrost of turquoise light. Stand still for three seconds in the beam
 * of an awakened Selenian altar: the light takes hold of you and carries you up into the sky, faster and faster, the
 * world rushing away beneath you in a blaze of light (the client draws it, BifrostOverlay) - then you come down slowly
 * in the beam of the altar on the other side. On Behemoon, that altar stands in the Selenian vale (built the first time
 * someone comes); it brings you back to the altar you left from.
 * <p>
 * No other way in or out: any other change of dimension to or from Behemoon (Waystones, portals, commands...) is
 * cancelled, for everyone, and no portal can even be lit on Behemoon (v2.9.0).
 * <p>
 * v2.9.0: the light sets you down gently on the altar, held in its beam; the title and the advancement come once you
 * stand on it (no more advancement sounds lost in the loading screen). The arrival altar always stands on the surface:
 * the chunks are generated before their height is read, and an altar a former version left underground is rebuilt.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class BifrostTravel {

    /** Ticks standing still in the beam before the light takes hold. */
    public static final int CHARGE_TICKS = 60;
    /** Ticks of the ascent, from the altar to the sky. */
    public static final int ASCENT_TICKS = 70;
    /** After arriving, the light does not take you again for at least this many ticks (and until you step out). */
    private static final int AFTER_ARRIVAL = 200;
    /** Height above the altar where the traveller appears, before coming down slowly in its beam. */
    private static final int ARRIVAL_HEIGHT = 28;
    /**
     * On Behemoon the light sets the traveller down from much higher (v2.11.0), above the great jade trees: about ten
     * seconds of descent with the whole Vale in view.
     */
    private static final int MOON_ARRIVAL_HEIGHT = 60;
    /** Looking a little down at the arrival on Behemoon, so the Vale and its horizon fill the view (degrees). */
    private static final float MOON_ARRIVAL_PITCH = 16.0F;
    /** The arrival altar stands where the Vale reaches at least this far all around (blocks). */
    private static final int HEART_REACH = 160;
    /** Longest the descent may last once the traveller moves (ticks), and in all (a very slow loading screen). */
    private static final int DESCENT_MAX = 400;
    private static final int DESCENT_GIVE_UP = 1800;
    private static final DustParticleOptions TURQUOISE = new DustParticleOptions(new Vector3f(0.30F, 0.95F, 0.86F), 1.3F);

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static final Map<UUID, Ascent> ASCENTS = new HashMap<>();
    /** Just arrived: the light does not take them again until they have left the beam (last tick seen in one). */
    private static final Map<UUID, Long> MUST_LEAVE = new HashMap<>();
    /** Players this mod itself is moving between dimensions (the only travels allowed to and from Behemoon). */
    private static final Set<UUID> ALLOWED = new HashSet<>();
    /** Allowed a little longer than the teleport itself, in case another mod delays the change of dimension. */
    private static final Map<UUID, Long> ALLOWED_UNTIL = new HashMap<>();
    /** Coming down in the beam of the altar on the other side, until they stand on it. */
    private static final Map<UUID, Descent> DESCENTS = new HashMap<>();
    /**
     * Journeys another mod has put off (v2.11.0: a teleport-animation mod such as TwilightTeleport plays its own effect
     * first and changes the world a few seconds later): the descent begins when the traveller really arrives.
     */
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private record Pending(ServerLevel target, BlockPos altar, boolean toMoon, long until) {
    }

    private static final class Charge {
        final BlockPos altar;
        Vec3 last;
        int ticks;
        long seen;

        Charge(BlockPos altar, Vec3 at) {
            this.altar = altar;
            this.last = at;
        }
    }

    private static final class Ascent {
        final BlockPos altar;
        final ResourceKey<Level> from;
        int ticks;

        Ascent(BlockPos altar, ResourceKey<Level> from) {
            this.altar = altar;
            this.from = from;
        }
    }

    private static final class Descent {
        final BlockPos altar;
        final ResourceKey<Level> dimension;
        final boolean toMoon;
        final Vec3 start;
        boolean moving;
        /** Ticks the traveller actually came down (not while their game is still loading the world). */
        int ticks;
        int total;
        double lastY;

        Descent(BlockPos altar, ResourceKey<Level> dimension, boolean toMoon, Vec3 start) {
            this.altar = altar;
            this.dimension = dimension;
            this.toMoon = toMoon;
            this.start = start;
            this.lastY = start.y;
        }
    }

    private BifrostTravel() {
    }

    // ------------------------------------------------------------------ in the beam

    /** Every tick, by an awakened altar: the players standing still in its beam are taken by the light. */
    public static void tickAltar(ServerLevel level, BlockPos altar) {
        AABB beam = new AABB(altar.above()).expandTowards(0.0, 4.0, 0.0).inflate(0.35, 0.0, 0.35);
        long now = level.getGameTime();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, beam)) {
            UUID id = player.getUUID();
            if (MUST_LEAVE.containsKey(id)) {
                MUST_LEAVE.put(id, Math.max(MUST_LEAVE.get(id), now)); // still in the beam they came down in
                continue;
            }
            if (dev.behemothmoon.cinema.Cinema.watching(player)) {
                MUST_LEAVE.put(id, now + AFTER_ARRIVAL); // the film is playing: the light waits
                continue;
            }
            if (player.isSpectator() || ASCENTS.containsKey(id)) {
                continue;
            }
            Charge charge = CHARGES.get(id);
            if (charge == null || !charge.altar.equals(altar)) {
                charge = new Charge(altar, player.position());
                CHARGES.put(id, charge);
            }
            boolean still = player.position().distanceToSqr(charge.last) < 0.0016 && player.onGround();
            charge.last = player.position();
            charge.seen = now;
            charge.ticks = still ? charge.ticks + 1 : 0;
            if (charge.ticks > 0 && (charge.ticks % 4 == 1)) {
                player.displayClientMessage(Component.translatable("behemothmoon.bifrost.charging", bar(charge.ticks))
                        .withStyle(s -> s.withColor(0x5FE8D6)), true);
            }
            if (charge.ticks > 0) {
                // the light winds around the traveller, faster and higher as it takes hold
                double f = charge.ticks / (double) CHARGE_TICKS;
                double a = charge.ticks * 0.45;
                for (int i = 0; i < 2; i++) {
                    double b = a + i * Math.PI;
                    level.sendParticles(TURQUOISE, player.getX() + Math.cos(b) * 0.7, player.getY() + f * 2.2, player.getZ() + Math.sin(b) * 0.7,
                            1, 0.0, 0.0, 0.0, 0.0);
                }
                if (charge.ticks % 20 == 1) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS,
                            1.2F, 0.8F + (float) f * 0.8F);
                }
            } else if (!still) {
                player.displayClientMessage(Component.translatable("behemothmoon.bifrost.stand_still").withStyle(s -> s.withColor(0x5FE8D6)), true);
            }
            if (charge.ticks >= CHARGE_TICKS) {
                CHARGES.remove(id);
                ascend(player, level, altar);
            }
        }
    }

    private static String bar(int ticks) {
        int filled = Math.min(10, ticks * 10 / CHARGE_TICKS);
        return "▮".repeat(filled) + "▯".repeat(10 - filled);
    }

    /** The light takes hold: the ascent begins. */
    private static void ascend(ServerPlayer player, ServerLevel level, BlockPos altar) {
        if (!Behemoon.is(level) && level.getServer().getLevel(Behemoon.LEVEL) == null) {
            player.displayClientMessage(Component.translatable("behemothmoon.bifrost.no_moon").withStyle(s -> s.withColor(0xFF8A6A)), false);
            return;
        }
        if (!Behemoon.is(level) && !EmissaryEvents.legendForVoyage(level.getServer(), player.getUUID())) {
            player.displayClientMessage(Component.translatable("behemothmoon.bifrost.need_legend").withStyle(s -> s.withColor(0xFF8A6A)), false);
            return;
        }
        dev.behemothmoon.cinema.Cinema.prepare(level.getServer());
        ASCENTS.put(player.getUUID(), new Ascent(altar, level.dimension()));
        BMNetwork.bifrost(player, 0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0F, 0.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 0.8F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    // ------------------------------------------------------------------ the ascent

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        long now = server.overworld().getGameTime();
        firstSteps(server, now);
        CHARGES.values().removeIf(c -> now - c.seen > 4); // left the beam
        MUST_LEAVE.values().removeIf(t -> now - t > 4);
        Iterator<Map.Entry<UUID, Ascent>> it = ASCENTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Ascent> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                it.remove();
                continue;
            }
            Ascent ascent = entry.getValue();
            ascent.ticks++;
            // faster and faster, held in the middle of the beam
            double v = 0.1 + 0.0005 * ascent.ticks * ascent.ticks;
            double cx = ascent.altar.getX() + 0.5 - player.getX();
            double cz = ascent.altar.getZ() + 0.5 - player.getZ();
            player.setDeltaMovement(cx * 0.3, Math.min(2.6, v), cz * 0.3);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() - 0.5, player.getZ(), 4, 0.4, 0.8, 0.4, 0.05);
            level.sendParticles(TURQUOISE, player.getX(), player.getY() - 1.0, player.getZ(), 6, 0.5, 1.5, 0.5, 0.0);
            if (ascent.ticks % 20 == 0) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS,
                        1.5F, 0.8F + ascent.ticks / 100.0F);
            }
            if (ascent.ticks >= ASCENT_TICKS) {
                it.remove();
                arrive(player, ascent);
            }
        }
        tickPending(server);
        Iterator<Map.Entry<UUID, Descent>> down = DESCENTS.entrySet().iterator();
        while (down.hasNext()) {
            Map.Entry<UUID, Descent> entry = down.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Descent descent = entry.getValue();
            if (player == null || !player.isAlive() || !player.level().dimension().equals(descent.dimension)) {
                down.remove();
                continue;
            }
            descent.total++;
            // the client is still on its loading screen as long as the traveller has not moved
            if (!descent.moving && player.position().distanceToSqr(descent.start) > 0.01) {
                descent.moving = true;
            }
            // v2.11.0: only the ticks where the traveller comes down count (a game slow to load the moon held the
            // traveller up there, and the descent was cut short in mid-air)
            if (descent.moving && player.getY() < descent.lastY - 0.005) {
                descent.ticks++;
            }
            descent.lastY = player.getY();
            double floor = descent.altar.getY() + 1.0;
            double height = player.getY() - floor;
            MUST_LEAVE.put(player.getUUID(), now + AFTER_ARRIVAL);
            if (player.onGround() && (descent.moving || descent.total > 60) || height < 0.15
                    || descent.ticks > DESCENT_MAX || descent.total > DESCENT_GIVE_UP) {
                down.remove();
                land(player, descent);
                continue;
            }
            // gently down the middle of the beam, slower near the end
            double cx = descent.altar.getX() + 0.5 - player.getX();
            double cz = descent.altar.getZ() + 0.5 - player.getZ();
            double vy = descent.toMoon ? -Mth.clamp(0.08 + height * 0.012, 0.08, 0.45) // slower, from higher (v2.11.0)
                    : -Mth.clamp(0.06 + height * 0.025, 0.06, 0.55);
            player.setDeltaMovement(cx * 0.25, vy, cz * 0.25);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            if (descent.moving && descent.ticks % 2 == 0) {
                ServerLevel level = player.serverLevel();
                // the others see the traveller come down in sparks; the traveller does not (v2.11.0 captures: right
                // in front of their eyes, the sparks hid the Vale as big white squares)
                for (ServerPlayer other : level.players()) {
                    if (other != player && other.distanceToSqr(player) < 96.0 * 96.0) {
                        level.sendParticles(other, ParticleTypes.END_ROD, false, player.getX(), player.getY() + 0.5, player.getZ(), 2, 0.35, 0.6, 0.35, 0.01);
                        level.sendParticles(other, TURQUOISE, false, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.45, 1.0, 0.45, 0.0);
                    }
                }
            }
        }
    }

    /**
     * Nothing may stand between the sky and the arrival altar: trees grown over it (leaves, logs, plants) are cleared
     * in a 3x3 column, so the light sets the traveller down on the altar and not on a branch. Returns the height above
     * the altar where the traveller appears (lower if something built by players stands in the way).
     */
    private static int clearPath(ServerLevel moon, BlockPos altar) {
        int height = MOON_ARRIVAL_HEIGHT;
        for (int dy = 1; dy <= MOON_ARRIVAL_HEIGHT + 3; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = altar.offset(dx, dy, dz);
                    BlockState state = moon.getBlockState(p);
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.LOGS) || state.canBeReplaced()) {
                        moon.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    } else if (dx == 0 && dz == 0 && dy - 3 < height) {
                        height = Math.max(2, dy - 3); // a player's roof: appear under it
                    }
                }
            }
        }
        return height;
    }

    /** The traveller stands on the altar: welcome (the title and the advancement come now, after the loading screen). */
    private static void land(ServerPlayer player, Descent descent) {
        ServerLevel level = player.serverLevel();
        BehemothMoon.LOGGER.info("[Behemoon] {} landed at {} in {}", player.getGameProfile().getName(), player.blockPosition().toShortString(),
                level.dimension().location());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.removeEffect(MobEffects.SLOW_FALLING);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.9F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        level.sendParticles(TURQUOISE, player.getX(), player.getY() + 0.1, player.getZ(), 40, 1.2, 0.1, 1.2, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.2, player.getZ(), 16, 0.8, 0.2, 0.8, 0.06);
        if (descent.toMoon) {
            if (dev.behemothmoon.cinema.Cinema.due(player)) {
                dev.behemothmoon.cinema.Cinema.begin(player, descent.altar); // v2.38.0: the first time, the film; then welcome()
            } else {
                BMNetwork.bifrost(player, 2); // the title of Behemoon, in the mod's lettering
                welcome(player, descent.altar);
            }
        }
    }

    /** What the arrival gives, once the traveller has their eyes and hands back: the advancement, and Ascendant at their first steps. */
    public static void welcome(ServerPlayer player, BlockPos altar) {
        dev.behemothmoon.advancement.ModTriggers.award(player, "behemoon");
        STEPS.put(player.getUUID(), new Steps(altar, player.server.overworld().getGameTime()));
    }

    /** v2.18.0: who landed on Behemoon and has not yet walked off the altar (for Paliers' Ascendant). */
    private record Steps(BlockPos altar, long landed) {
    }

    private static final Map<UUID, Steps> STEPS = new java.util.HashMap<>();

    /**
     * v2.18.0 (Alexandre): Ascendant only once the traveller has truly set foot on Behemoon - the title has gone (6 s),
     * they walked off the altar (3.5 blocks from its centre) and stand on the ground. Then Paliers is told
     * (dev.behemoon.paliers.logic.AstralTiers.firstSteps), which gives the tier to a Legend; nothing without Paliers.
     */
    private static void firstSteps(MinecraftServer server, long now) {
        if (STEPS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Steps>> it = STEPS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Steps> e = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            if (player == null || !Behemoon.is(player.level())) {
                it.remove();
                continue;
            }
            Steps st = e.getValue();
            double dx = player.getX() - (st.altar.getX() + 0.5);
            double dz = player.getZ() - (st.altar.getZ() + 0.5);
            if (now - st.landed < 120 || !player.onGround() || dx * dx + dz * dz < 3.5 * 3.5) {
                continue;
            }
            it.remove();
            try {
                Class.forName("dev.behemoon.paliers.logic.AstralTiers").getMethod("firstSteps", ServerPlayer.class).invoke(null, player);
            } catch (ClassNotFoundException | NoSuchMethodException absent) {
                // no Paliers (or an older one): nothing to give
            } catch (ReflectiveOperationException | RuntimeException | LinkageError err) {
                BehemothMoon.LOGGER.warn("Behemoth Moon: Paliers' Ascendant could not be given ({})", err.toString());
            }
        }
    }

    /** At the top of the light: to Behemoon, or back home. */
    private static void arrive(ServerPlayer player, Ascent ascent) {
        MinecraftServer server = player.server;
        BehemoonData data = BehemoonData.get(server.overworld());
        ServerLevel target;
        BlockPos altar;
        boolean toMoon = !ascent.from.equals(Behemoon.LEVEL);
        if (toMoon) {
            target = server.getLevel(Behemoon.LEVEL);
            if (target == null) {
                return;
            }
            altar = arrivalAltar(target, data);
            data.origins.put(player.getUUID(), new BehemoonData.Origin(ascent.from.location().toString(), ascent.altar));
            data.setDirty();
        } else {
            BehemoonData.Origin origin = data.origins.get(player.getUUID());
            ServerLevel home = origin != null ? server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(origin.dimension()))) : null;
            if (home != null) {
                target = home;
                altar = origin.altar();
            } else {
                target = server.overworld();
                BlockPos spawn = target.getSharedSpawnPos();
                altar = target.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn).below();
            }
        }
        int height = toMoon ? clearPath(target, altar) : ARRIVAL_HEIGHT;
        float yaw = player.getYRot();
        if (toMoon) {
            if (Float.isNaN(data.arrivalYaw)) {
                data.arrivalYaw = openView(target, altar);
                data.setDirty();
            }
            yaw = data.arrivalYaw;
        }
        BehemothMoon.LOGGER.info("[Behemoon] {} rides the light from {} to {} (altar at {})",
                player.getGameProfile().getName(), ascent.from.location(), target.dimension().location(), altar.toShortString());
        ALLOWED.add(player.getUUID());
        ALLOWED_UNTIL.put(player.getUUID(), server.overworld().getGameTime() + PENDING_TICKS);
        // carried gently even if another mod holds the traveller in this world a few seconds before the change
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90 * 20, 0, false, false, false));
        try {
            player.teleportTo(target, altar.getX() + 0.5, altar.getY() + height, altar.getZ() + 0.5, yaw,
                    toMoon ? MOON_ARRIVAL_PITCH : player.getXRot());
        } finally {
            ALLOWED.remove(player.getUUID());
        }
        if (!player.level().dimension().equals(target.dimension())) {
            BehemothMoon.LOGGER.info("[Behemoon] {} is not on {} yet (another mod puts the change of world off): waiting for them",
                    player.getGameProfile().getName(), target.dimension().location());
            PENDING.put(player.getUUID(), new Pending(target, altar, toMoon, server.overworld().getGameTime() + PENDING_TICKS));
            return;
        }
        arrived(player, target, altar, toMoon);
    }

    /** How long another mod may put the change of world off (ticks). */
    private static final long PENDING_TICKS = 600L;

    /** Journeys put off by another mod: the traveller has arrived, or the light gives up. */
    private static void tickPending(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Pending> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Pending pending = entry.getValue();
            if (player == null || !player.isAlive()) {
                it.remove();
            } else if (player.level().dimension().equals(pending.target().dimension())) {
                it.remove();
                BehemothMoon.LOGGER.info("[Behemoon] {} arrived on {} after another mod's delay", player.getGameProfile().getName(),
                        pending.target().dimension().location());
                arrived(player, pending.target(), pending.altar(), pending.toMoon());
            } else if (now > pending.until()) {
                it.remove();
                ALLOWED_UNTIL.remove(player.getUUID());
                BehemothMoon.LOGGER.warn("[Behemoon] {} could not be carried to {}: another mod refused the change of dimension",
                        player.getGameProfile().getName(), pending.target().dimension().location());
                player.displayClientMessage(Component.literal("The light could not carry you: another mod refused the journey (see the log).")
                        .withStyle(s -> s.withColor(0xFF8A6A).withItalic(true)), false);
            }
        }
    }

    /** The traveller is in the world the light brought them to: the descent begins. */
    private static void arrived(ServerPlayer player, ServerLevel target, BlockPos altar, boolean toMoon) {
        MinecraftServer server = player.server;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90 * 20, 0, false, false, false));
        MUST_LEAVE.put(player.getUUID(), server.overworld().getGameTime() + AFTER_ARRIVAL);
        DESCENTS.put(player.getUUID(), new Descent(altar, target.dimension(), toMoon, player.position()));
        ALLOWED_UNTIL.remove(player.getUUID());
        // 3: the film of the arrival on Behemoon (BehemoonArrival); 4: the same, the very first time (the title comes after the film)
        BMNetwork.bifrost(player, !toMoon ? 1 : dev.behemothmoon.cinema.Cinema.due(player) ? 4 : 3);
        target.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.8F);
    }

    // ------------------------------------------------------------------ the altar on the moon

    /** The arrival altar on Behemoon, in the Selenian vale; built (already awake) the first time someone comes. */
    private static BlockPos arrivalAltar(ServerLevel moon, BehemoonData data) {
        if (data.arrival != null) {
            BlockPos saved = data.arrival;
            // a former version could build it at the bottom of the world (heights read before the chunks were generated)
            if (moon.getBlockState(saved).is(ModBlocks.SELENIAN_ALTAR.get()) && saved.getY() >= moon.getSeaLevel() && moon.canSeeSky(saved.above())) {
                if (data.arrivalVersion >= 2) {
                    return saved;
                }
                // v2.11.0: an altar built on the edge of the Vale (the Seas of Regolith in view and in its sky) moves once
                // to the heart of the Vale; the former one stays, awake, and still brings travellers home
                data.arrivalVersion = 2;
                data.setDirty();
                if (BiomeHeart.reach(moon, Behemoon.SELENIAN_VALE, saved.getX(), saved.getZ()) >= HEART_REACH / 2) {
                    return saved;
                }
                BehemothMoon.LOGGER.info("[Behemoon] the arrival altar at {} stands on the edge of the Vale: a new one is built in its heart",
                        saved.toShortString());
            }
            data.arrival = null;
        }
        Pair<BlockPos, Holder<Biome>> vale = moon.findClosestBiome3d(h -> h.is(Behemoon.SELENIAN_VALE), new BlockPos(0, 80, 0), 6400, 32, 64);
        BlockPos closest = vale != null ? vale.getFirst() : new BlockPos(0, 80, 0);
        // the heart of the Vale: its prairies and its sky all around (v2.11.0)
        BlockPos centre = BiomeHeart.find(moon, Behemoon.SELENIAN_VALE, closest, HEART_REACH);
        BehemothMoon.LOGGER.info("[Behemoon] the heart of the Vale: {} (the Vale reaches {} blocks around it)", centre.toShortString(),
                BiomeHeart.reach(moon, Behemoon.SELENIAN_VALE, centre.getX(), centre.getZ()));
        BlockPos site = null;
        BlockPos dry = null;
        // first in a clearing (v2.11.0: the light comes down beside no great tree, and the Vale opens all around), then
        // anywhere open, dry and flat enough
        for (int pass = 0; pass < 2 && site == null; pass++)
        for (int r = 0; r <= 96 && site == null; r += 4) {
            for (int i = 0; i < Math.max(1, r * 2) && site == null; i++) {
                double a = Math.PI * 2.0 * i / Math.max(1, r * 2);
                int x = centre.getX() + (int) Math.round(Math.cos(a) * r);
                int z = centre.getZ() + (int) Math.round(Math.sin(a) * r);
                int y = surface(moon, x, z);
                BlockPos ground = new BlockPos(x, y - 1, z);
                if (y <= moon.getSeaLevel() || !moon.getFluidState(ground).isEmpty() || !moon.getFluidState(ground.above()).isEmpty()
                        || moon.getBlockState(ground).is(net.minecraft.tags.BlockTags.LOGS)) {
                    continue;
                }
                if (dry == null) {
                    dry = ground.above();
                }
                boolean open = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) <= y + 1;
                if (open && moon.getBiome(ground).is(Behemoon.SELENIAN_VALE) && flat(moon, x, y, z) && (pass == 1 || clearing(moon, x, y, z))) {
                    site = ground.above();
                }
            }
        }
        if (site == null) {
            site = dry != null ? dry : new BlockPos(centre.getX(), Math.max(moon.getSeaLevel() + 1, surface(moon, centre.getX(), centre.getZ())), centre.getZ());
        }
        buildAltar(moon, site);
        data.arrival = site;
        data.arrivalVersion = 2;
        data.arrivalYaw = Float.NaN;
        data.setDirty();
        return site;
    }

    /** No tree or rock rises more than a few blocks around that place, up to 12 blocks away. */
    private static boolean clearing(ServerLevel moon, int x, int y, int z) {
        for (int r : new int[]{6, 12}) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2.0 * i / 8.0;
                int px = x + (int) Math.round(Math.cos(a) * r), pz = z + (int) Math.round(Math.sin(a) * r);
                moon.getChunk(px >> 4, pz >> 4);
                if (moon.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz) > y + 4) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The way to face when set down above the altar (v2.11.0): of 16 directions, the one where the land (trees
     * included) stays lowest up to 64 blocks away, so the Vale opens wide in front of the traveller.
     */
    private static float openView(ServerLevel moon, BlockPos altar) {
        float best = 0.0F;
        double bestScore = -Double.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            float yaw = i * 22.5F;
            double dx = -Math.sin(Math.toRadians(yaw)), dz = Math.cos(Math.toRadians(yaw));
            double score = 0.0;
            for (int d = 16; d <= 64; d += 16) {
                int x = altar.getX() + (int) Math.round(dx * d), z = altar.getZ() + (int) Math.round(dz * d);
                moon.getChunk(x >> 4, z >> 4);
                score -= Math.max(0, moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - altar.getY());
            }
            if (score > bestScore) {
                bestScore = score;
                best = yaw;
            }
        }
        BehemothMoon.LOGGER.info("[Behemoon] the arrival faces yaw {} (the most open view over the Vale)", best);
        return best;
    }

    /** The surface height there (the chunk is generated first: an unloaded chunk would read as the bottom of the world). */
    private static int surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** Level enough for the platform: the corners of a 5x5 square within 2 blocks of the centre. */
    private static boolean flat(ServerLevel level, int x, int y, int z) {
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            if (Math.abs(surface(level, x + c[0], z + c[1]) - y) > 2) {
                return false;
            }
        }
        return true;
    }

    /** The altar as the Chronicles draw it: a 5x5 platform, four pillars two high crowned with selenite, the altar awake. */
    private static void buildAltar(ServerLevel level, BlockPos altar) {
        BlockState polished = ModBlocks.POLISHED_SELENITE.get().defaultBlockState();
        BlockState pillar = ModBlocks.SELENITE_PILLAR.get().defaultBlockState();
        BlockState crown = ModBlocks.SELENITE.get().defaultBlockState();
        BlockState rock = ModBlocks.LUNAR_STONE.get().defaultBlockState();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 0; dy <= 8; dy++) {
                    level.setBlock(altar.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    level.setBlock(altar.offset(dx, -1, dz), polished, 2);
                    for (int dy = -2; dy >= -5 && level.getBlockState(altar.offset(dx, dy, dz)).getCollisionShape(level, altar.offset(dx, dy, dz)).isEmpty(); dy--) {
                        level.setBlock(altar.offset(dx, dy, dz), rock, 2); // a foundation if the ground dips
                    }
                }
            }
        }
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            level.setBlock(altar.offset(c[0], 0, c[1]), pillar, 2);
            level.setBlock(altar.offset(c[0], 1, c[1]), pillar, 2);
            level.setBlock(altar.offset(c[0], 2, c[1]), crown, 2);
        }
        level.setBlock(altar, ModBlocks.SELENIAN_ALTAR.get().defaultBlockState().setValue(SelenianAltarBlock.AWAKE, true), 3);
    }

    // ------------------------------------------------------------------ no other way

    /** Any other change of dimension to or from Behemoon is cancelled (Waystones, portals, commands...). */
    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        boolean moon = event.getDimension().equals(Behemoon.LEVEL) || entity.level().dimension().equals(Behemoon.LEVEL);
        if (!moon || allowed(entity)) {
            return;
        }
        event.setCanceled(true);
        if (entity instanceof ServerPlayer player) {
            BehemothMoon.LOGGER.info("[Behemoon] {} tried to change dimension ({} -> {}) another way than the altar's light: refused",
                    player.getGameProfile().getName(), entity.level().dimension().location(), event.getDimension().location());
            player.displayClientMessage(Component.translatable("behemothmoon.bifrost.blocked").withStyle(s -> s.withColor(0xFF8A6A).withItalic(true)), true);
        }
    }

    /** Whether this entity is being carried by the light right now (or was a moment ago). */
    public static boolean allowed(Entity entity) {
        Long until = ALLOWED_UNTIL.get(entity.getUUID());
        return ALLOWED.contains(entity.getUUID())
                || until != null && entity.getServer() != null && entity.getServer().overworld().getGameTime() <= until;
    }

    /** Moves a player to another dimension past the guard (used to send back those who came another way). */
    public static void carry(ServerPlayer player, ServerLevel level, Vec3 pos, float yRot, float xRot) {
        ALLOWED.add(player.getUUID());
        try {
            player.teleportTo(level, pos.x, pos.y, pos.z, yRot, xRot);
        } finally {
            ALLOWED.remove(player.getUUID());
        }
    }

    /** No portal can be lit on Behemoon (Nether portals, and those of other mods that use this event). */
    @SubscribeEvent
    public static void onPortalSpawn(net.minecraftforge.event.level.BlockEvent.PortalSpawnEvent event) {
        if (event.getLevel() instanceof Level level && Behemoon.is(level)) {
            event.setCanceled(true);
        }
    }

    /** For the command: sends this player up the light now, from where they stand. */
    public static void sendNow(ServerPlayer player) {
        ascend(player, player.serverLevel(), player.blockPosition().below());
    }

    @Nullable
    public static BlockPos arrival(MinecraftServer server) {
        return BehemoonData.get(server.overworld()).arrival;
    }
}
