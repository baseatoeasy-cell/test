package dev.thievestides;

import dev.thievestides.entity.PirateEntity;
import dev.thievestides.ship.SeaSpawner;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The pirates' answer to a grudge. The bigger the grudge (0-100), the bigger the party:
 * 10 points = 3 swords + 2 pistols, 50 = a captain with 5 + 5, 100 = a Grand Corsair, 2 captains and 10 + 10.
 * They come by ship to the coast, by ship at sea when the player sails, and on foot when he lives far inland.
 */
public final class PirateRaids {
    private static final String LAST_RAID = "TidesRaid";
    private static final int[] COOLDOWN_MINUTES = {25, 20, 16, 13, 10};

    public record Party(int melee, int ranged, int captains, int corsairs) {
        public int size() {
            return melee + ranged + captains + corsairs;
        }

        /** Highest rank first: he takes the helm and leads. */
        public List<EntityType<? extends PirateEntity>> types() {
            List<EntityType<? extends PirateEntity>> list = new ArrayList<>();
            for (int i = 0; i < corsairs; i++) list.add(ThievesTides.GRAND_CORSAIR.get());
            for (int i = 0; i < captains; i++) list.add(ThievesTides.PIRATE_CAPTAIN.get());
            for (int i = 0; i < ranged; i++) list.add(ThievesTides.PIRATE_GUNNER.get());
            for (int i = 0; i < melee; i++) list.add(ThievesTides.PIRATE.get());
            return list;
        }
    }

    private PirateRaids() {}

    private static int between(int points, int p0, int v0, int p1, int v1) {
        return Math.round(v0 + (v1 - v0) * Mth.clamp((points - p0) / (float) (p1 - p0), 0.0F, 1.0F));
    }

    public static Party partyFor(int points) {
        int p = Mth.clamp(points, 1, Grudge.MAX);
        double scale = PiratesConfig.RAID_SIZE_SCALE.get();
        int melee = p <= 50 ? between(p, 10, 3, 50, 5) : between(p, 50, 5, 100, 10);
        int ranged = p <= 50 ? between(p, 10, 2, 50, 5) : between(p, 50, 5, 100, 10);
        int captains = p >= 80 ? 2 : p >= 40 ? 1 : 0;
        int corsairs = p >= 80 ? 1 : 0;
        return new Party(Math.max(1, (int) Math.round(melee * scale)), Math.max(1, (int) Math.round(ranged * scale)), captains, corsairs);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 400 != 211 || !PiratesConfig.RAIDS_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
            weathered(level, player);
            int grudge = Grudge.level(player);
            if (grudge <= 0) continue;
            CompoundTag data = persisted(player);
            long cooldown = (long) (COOLDOWN_MINUTES[grudge - 1] * PiratesConfig.RAID_COOLDOWN_SCALE.get() * 1200L);
            if (level.getGameTime() - data.getLong(LAST_RAID) < cooldown) continue;
            if (player.getRandom().nextFloat() >= 0.3F) continue;
            if (launch(level, player)) {
                data.putLong(LAST_RAID, level.getGameTime());
                data.putBoolean(RAID_ACTIVE, true);
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            }
        }
    }

    private static final String RAID_ACTIVE = "TidesRaidActive";

    /**
     * For the logbook: -1 = the pirates don't hunt this player, -2 = a raid is under way, 0 = one may come at any
     * moment, n = at least n minutes of peace left.
     */
    public static int minutesToRaid(ServerPlayer player) {
        int grudge = Grudge.level(player);
        if (grudge <= 0 || !PiratesConfig.RAIDS_ENABLED.get()) return -1;
        CompoundTag data = persisted(player);
        if (data.getBoolean(RAID_ACTIVE)) return -2;
        long cooldown = (long) (COOLDOWN_MINUTES[grudge - 1] * PiratesConfig.RAID_COOLDOWN_SCALE.get() * 1200L);
        long left = cooldown - (player.level().getGameTime() - data.getLong(LAST_RAID));
        return left <= 0 ? 0 : (int) ((left + 1199) / 1200);
    }

    /** A raid on this player is over (2 min at least, no raider or hunting ship left around him) and he is alive. */
    private static void weathered(ServerLevel level, ServerPlayer player) {
        CompoundTag data = persisted(player);
        if (!data.getBoolean(RAID_ACTIVE) || level.getGameTime() - data.getLong(LAST_RAID) < 2400) return;
        if (!level.getEntitiesOfClass(dev.thievestides.entity.PirateEntity.class, player.getBoundingBox().inflate(96), p -> p.isRaider() && p.isAlive()).isEmpty()) return;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(160))) {
            if (ship.cls.isPirate() && ship.isHunting(player)) return;
        }
        data.putBoolean(RAID_ACTIVE, false);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        Grudge.award(player, "weathered_raid");
    }

    private static CompoundTag persisted(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Sends the party that matches the player's grudge. @return true if the pirates are on their way. */
    public static boolean launch(ServerLevel level, ServerPlayer player) {
        int points = Math.max(1, Grudge.points(player));
        Party party = partyFor(points);
        ShipClass cls = ShipClass.hunter(Math.max(1, Grudge.levelFor(points)));
        boolean sailing = atSea(level, player);
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(240))) {
            if (ship.cls.isPirate() && ship.isHunting(player)) return false; // already one on the way
        }
        if (sailing || nearCoast(level, player.blockPosition())) {
            ShipEntity ship = SeaSpawner.spawnHunter(level, player, cls, party, !sailing);
            if (ship != null) {
                player.sendSystemMessage(Component.translatable(sailing ? "message.thieves_tides.hunter" : "message.thieves_tides.raid_ship", ship.shipName())
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                player.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
                return true;
            }
            if (sailing) return false;
        }
        return landRaid(level, player, party);
    }

    public static boolean atSea(ServerLevel level, Player player) {
        Entity root = player.getRootVehicle();
        BlockPos p = root.blockPosition();
        boolean wet = root.isInWater() || level.getFluidState(p).is(FluidTags.WATER) || level.getFluidState(p.below()).is(FluidTags.WATER);
        return wet && SeaSpawner.canSail(level, ShipClass.PIRATE_SLOOP, p.getX(), p.getZ());
    }

    public static boolean nearCoast(ServerLevel level, BlockPos pos) {
        int sea = level.getSeaLevel();
        if (pos.getY() < sea - 12 || pos.getY() > sea + 40) return false;
        for (int r = 16; r <= 80; r += 16) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                Holder<Biome> biome = level.getBiome(new BlockPos(pos.getX() + (int) (Math.cos(a) * r), sea, pos.getZ() + (int) (Math.sin(a) * r)));
                if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH)) return true;
            }
        }
        return false;
    }

    /** Far from the sea: the party arrives on foot, some 30 to 45 blocks away. */
    public static boolean landRaid(ServerLevel level, ServerPlayer player, Party party) {
        RandomSource random = level.random;
        BlockPos landing = findLanding(level, player.blockPosition(), random);
        if (landing == null) return false;
        for (EntityType<? extends PirateEntity> type : party.types()) {
            PirateEntity pirate = type.create(level);
            if (pirate == null) continue;
            BlockPos spot = spotNear(level, landing, random);
            pirate.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
            pirate.startRaid(player.blockPosition(), landing);
            level.addFreshEntity(pirate);
        }
        Component message = Component.translatable("message.thieves_tides.raid").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(landing, 96.0)) {
                p.sendSystemMessage(message);
                p.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
            }
        }
        return true;
    }

    @Nullable
    private static BlockPos findLanding(ServerLevel level, BlockPos center, RandomSource random) {
        for (int i = 0; i < 80; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            int d = 30 + random.nextInt(16);
            int x = center.getX() + (int) (Math.cos(a) * d);
            int z = center.getZ() + (int) (Math.sin(a) * d);
            if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
            BlockPos pos = standable(level, x, z);
            if (pos != null && Math.abs(pos.getY() - center.getY()) < 24) return pos;
        }
        return null;
    }

    private static BlockPos spotNear(ServerLevel level, BlockPos landing, RandomSource random) {
        for (int i = 0; i < 10; i++) {
            BlockPos pos = standable(level, landing.getX() + random.nextInt(9) - 4, landing.getZ() + random.nextInt(9) - 4);
            if (pos != null && Math.abs(pos.getY() - landing.getY()) <= 3) return pos;
        }
        return landing;
    }

    /** A spot where a mob can stand within the given radius of a position. */
    @Nullable
    public static BlockPos standableNear(ServerLevel level, BlockPos center, RandomSource random, int radius) {
        BlockPos at = standable(level, center.getX(), center.getZ());
        if (at != null) return at;
        for (int i = 0; i < 40; i++) {
            BlockPos pos = standable(level, center.getX() + random.nextInt(radius * 2 + 1) - radius, center.getZ() + random.nextInt(radius * 2 + 1) - radius);
            if (pos != null) return pos;
        }
        return null;
    }

    @Nullable
    private static BlockPos standable(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, pos.below(), Direction.UP)) return null;
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return null;
        if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return null;
        return pos;
    }
}
