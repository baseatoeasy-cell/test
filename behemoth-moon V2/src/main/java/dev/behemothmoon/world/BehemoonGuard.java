package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The second lock of Behemoon (v2.10.0). Some mods move players between dimensions without asking the game first
 * (a Waystone could still take you from Behemoon home), so whoever arrives in or leaves Behemoon any other way than
 * the altar's light is sent straight back where they stood. Dying is not a journey: respawning elsewhere is fine.
 * And any portal that some mod manages to light on Behemoon goes out at once.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class BehemoonGuard {

    private record Spot(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot) {
    }

    /** Where each player last stood (refreshed every few ticks). */
    private static final Map<UUID, Spot> LAST = new HashMap<>();
    /** Players to send back on the next tick: where to. */
    private static final Map<UUID, Spot> SEND_BACK = new HashMap<>();
    /** Dead players: their respawn is not a journey. */
    private static final Set<UUID> DEAD = new HashSet<>();
    private static final Map<UUID, Long> WARNED = new HashMap<>();

    private BehemoonGuard() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 5 != 0
                || !player.isAlive()) {
            return;
        }
        LAST.put(player.getUUID(), new Spot(player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DEAD.add(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        DEAD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean moon = event.getFrom().equals(Behemoon.LEVEL) || event.getTo().equals(Behemoon.LEVEL);
        if (!moon || BifrostTravel.allowed(player) || DEAD.contains(player.getUUID())) {
            return;
        }
        Spot last = LAST.get(player.getUUID());
        Spot back = last != null && last.dimension().equals(event.getFrom()) ? last : new Spot(event.getFrom(), null, player.getYRot(), player.getXRot());
        SEND_BACK.put(player.getUUID(), back);
        BehemothMoon.LOGGER.info("[Behemoon] {} went {} -> {} another way than the altar's light: sent back",
                player.getGameProfile().getName(), event.getFrom().location(), event.getTo().location());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (!SEND_BACK.isEmpty()) {
            Map<UUID, Spot> todo = new HashMap<>(SEND_BACK);
            SEND_BACK.clear();
            todo.forEach((id, spot) -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                ServerLevel level = server.getLevel(spot.dimension());
                if (player == null || level == null || !player.isAlive()) {
                    return;
                }
                Vec3 pos = spot.pos();
                if (pos == null) {
                    BlockPos at = spot.dimension().equals(Behemoon.LEVEL) && BifrostTravel.arrival(server) != null
                            ? BifrostTravel.arrival(server).above() : level.getSharedSpawnPos();
                    level.getChunk(at.getX() >> 4, at.getZ() >> 4);
                    int y = Math.max(at.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()));
                    pos = new Vec3(at.getX() + 0.5, y, at.getZ() + 0.5);
                }
                BifrostTravel.carry(player, level, pos, spot.yRot(), spot.xRot());
                player.displayClientMessage(Component.translatable("behemothmoon.bifrost.blocked")
                        .withStyle(s -> s.withColor(0xFF8A6A).withItalic(true)), true);
            });
        }
        // portals lit on Behemoon go out
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
        if (moon == null) {
            return;
        }
        // the Behemoth Moon and the Happy Day belong to the Overworld: their marks fade up here (v2.11.0)
        for (ServerPlayer player : moon.players()) {
            player.removeEffect(dev.behemothmoon.registry.ModEffects.BEHEMOTH_MOON.get());
            player.removeEffect(dev.behemothmoon.registry.ModEffects.HAPPY_DAY.get());
            player.removeEffect(dev.behemothmoon.registry.ModEffects.JOUR_DE_GLOIRE.get());
        }
        for (ServerPlayer player : moon.players()) {
            BlockPos centre = player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-8, -6, -8), centre.offset(8, 6, 8))) {
                if (isPortal(moon.getBlockState(pos))) {
                    snuff(moon, pos.immutable(), player);
                }
            }
        }
    }

    private static boolean isPortal(BlockState state) {
        return state.is(BlockTags.PORTALS) || state.getBlock() instanceof NetherPortalBlock;
    }

    private static void snuff(ServerLevel level, BlockPos start, ServerPlayer near) {
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        todo.add(start);
        int removed = 0;
        while (!todo.isEmpty() && removed < 512) {
            BlockPos pos = todo.poll();
            if (!seen.add(pos) || !isPortal(level.getBlockState(pos))) {
                continue;
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            removed++;
            if (removed % 3 == 0) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
            }
            for (BlockPos n : new BlockPos[]{pos.above(), pos.below(), pos.north(), pos.south(), pos.east(), pos.west()}) {
                todo.add(n);
            }
        }
        level.playSound(null, start, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        long now = level.getGameTime();
        Long warned = WARNED.get(near.getUUID());
        if (warned == null || now - warned > 200) {
            WARNED.put(near.getUUID(), now);
            near.displayClientMessage(Component.translatable("behemothmoon.bifrost.blocked").withStyle(s -> s.withColor(0xFF8A6A).withItalic(true)), true);
        }
    }
}
