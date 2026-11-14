package dev.behemothmoon.world;

import com.mojang.datafixers.util.Pair;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.SelenianAltarBlock;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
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
 * No other way in or out: any other change of dimension to or from Behemoon (Waystones, portals...) is cancelled -
 * except for operators in creative mode.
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
    private static final int ARRIVAL_HEIGHT = 36;
    private static final DustParticleOptions TURQUOISE = new DustParticleOptions(new Vector3f(0.30F, 0.95F, 0.86F), 1.3F);

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static final Map<UUID, Ascent> ASCENTS = new HashMap<>();
    /** Just arrived: the light does not take them again until they have left the beam (last tick seen in one). */
    private static final Map<UUID, Long> MUST_LEAVE = new HashMap<>();
    /** Players this mod itself is moving between dimensions (the only travels allowed to and from Behemoon). */
    private static final Set<UUID> ALLOWED = new HashSet<>();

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
        ALLOWED.add(player.getUUID());
        try {
            player.teleportTo(target, altar.getX() + 0.5, altar.getY() + ARRIVAL_HEIGHT, altar.getZ() + 0.5, player.getYRot(), player.getXRot());
        } finally {
            ALLOWED.remove(player.getUUID());
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20, 0, false, false, true));
        MUST_LEAVE.put(player.getUUID(), server.overworld().getGameTime() + AFTER_ARRIVAL);
        BMNetwork.bifrost(player, 1);
        target.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 0.8F);
        target.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.7F);
        if (toMoon) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 80, 30));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("☾ Behemoon ☾").withStyle(s -> s.withColor(0x5FE8D6))));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("behemothmoon.bifrost.arrived_subtitle")
                    .withStyle(s -> s.withColor(0xC9F7EF).withItalic(true))));
            dev.behemothmoon.advancement.ModTriggers.award(player, "behemoon");
        }
    }

    // ------------------------------------------------------------------ the altar on the moon

    /** The arrival altar on Behemoon, in the Selenian vale; built (already awake) the first time someone comes. */
    private static BlockPos arrivalAltar(ServerLevel moon, BehemoonData data) {
        if (data.arrival != null) {
            return data.arrival;
        }
        Pair<BlockPos, Holder<Biome>> vale = moon.findClosestBiome3d(h -> h.is(Behemoon.SELENIAN_VALE), new BlockPos(0, 80, 0), 6400, 32, 64);
        BlockPos centre = vale != null ? vale.getFirst() : new BlockPos(0, 80, 0);
        BlockPos site = null;
        for (int r = 0; r <= 64 && site == null; r += 4) {
            for (int i = 0; i < Math.max(1, r * 2) && site == null; i++) {
                double a = Math.PI * 2.0 * i / Math.max(1, r * 2);
                int x = centre.getX() + (int) Math.round(Math.cos(a) * r);
                int z = centre.getZ() + (int) Math.round(Math.sin(a) * r);
                int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos ground = new BlockPos(x, y - 1, z);
                if (moon.getFluidState(ground).isEmpty() && moon.getFluidState(ground.above()).isEmpty()
                        && moon.getBiome(ground).is(Behemoon.SELENIAN_VALE)) {
                    site = ground.above();
                }
            }
        }
        if (site == null) {
            site = new BlockPos(centre.getX(), moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ()), centre.getZ());
        }
        buildAltar(moon, site);
        data.arrival = site;
        data.setDirty();
        return site;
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
        if (!moon || ALLOWED.contains(entity.getUUID())) {
            return;
        }
        if (entity instanceof ServerPlayer player && player.isCreative() && player.hasPermissions(2)) {
            return; // operators in creative mode (tests)
        }
        event.setCanceled(true);
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("behemothmoon.bifrost.blocked").withStyle(s -> s.withColor(0xFF8A6A).withItalic(true)), true);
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
