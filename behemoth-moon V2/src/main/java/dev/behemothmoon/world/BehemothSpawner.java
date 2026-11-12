package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Behemoth Moon's own spawner. Normal natural spawning is blocked during the moon; this places the
 * configured mobs around each player directly, so the mobs' own spawn rules (biome lists, 5% spawn chances,
 * light checks...) cannot starve the walkers while the flyers take over.
 */
public final class BehemothSpawner {

    /** Mob tag: serial of the Behemoth Moon that spawned it. */
    public static final String TAG_MOON = "behemothmoon_moon";
    /** Old tag from version 1.0.0 (day index); such mobs are removed on sight. */
    public static final String TAG_LEGACY = "behemothmoon_night";

    private static final double COUNT_RADIUS = 96.0;
    private static final int POSITION_TRIES = 12;

    /** True while this class is adding mobs: followers spawned by a mob's own setup get tagged too. */
    private static boolean spawning = false;
    private static long tagSerial = 0;
    private static final Set<String> WARNED = new HashSet<>();

    private BehemothSpawner() {
    }

    public static boolean isSpawning() {
        return spawning;
    }

    public static void tagIfSpawning(Entity entity) {
        if (spawning && entity instanceof Mob) {
            entity.getPersistentData().putLong(TAG_MOON, tagSerial);
        }
    }

    public static boolean isBehemothMob(Entity entity) {
        return entity instanceof dev.behemothmoon.entity.BehemothCreature
                || entity.getPersistentData().contains(TAG_MOON) || entity.getPersistentData().contains(TAG_LEGACY);
    }

    public static void reset() {
        spawning = false;
        WARNED.clear();
    }

    // ------------------------------------------------------------------ main entry

    public static void tick(ServerLevel level, long moonSerial) {
        // The cap grows with every wave (x1, x1.5, x2, x2.5, x3 by default).
        int wave = Math.max(1, MoonWaves.currentWave(level));
        int max = (int) Math.round(BMConfig.getI(BMConfig.MAX_MOBS_PER_PLAYER) * MoonWaves.capMultiplier(wave));
        if (max <= 0) {
            return;
        }
        List<Weighted> ground = resolve(BMConfig.groundMobs());
        List<Weighted> flying = resolve(BMConfig.flyingMobs());
        List<Weighted> sea = resolve(BMConfig.seaMobs());
        List<Weighted> cave = resolve(BMConfig.caveMobs());
        // the mod's own cave dwellers, always in the pool (their weight is a config value of its own)
        addOwn(cave, dev.behemothmoon.registry.ModEntities.BEHEMOTH_BURROWER.get(), BMConfig.getI(BMConfig.BURROWER_WEIGHT), 1, 2);
        addOwn(cave, dev.behemothmoon.registry.ModEntities.BEHEMOTH_DEEP_BURROWER.get(), BMConfig.getI(BMConfig.DEEP_BURROWER_WEIGHT), 1, 1);
        if (ground.isEmpty() && flying.isEmpty() && sea.isEmpty() && cave.isEmpty()) {
            return;
        }
        int maxFlying = (int) Math.round(max * BMConfig.getD(BMConfig.FLYING_SHARE));
        Set<EntityType<?>> flyingTypes = new HashSet<>();
        flying.forEach(w -> flyingTypes.add(w.type));

        RandomSource random = level.random;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) {
                continue;
            }
            AABB area = player.getBoundingBox().inflate(COUNT_RADIUS, 128.0, COUNT_RADIUS);
            // The mod's own creatures (the wave, the minions) do not take room from the regular moon mobs.
            List<Mob> nearby = level.getEntitiesOfClass(Mob.class, area,
                    e -> isBehemothMob(e) && !(e instanceof dev.behemothmoon.entity.BehemothRavager)
                            && !(e instanceof dev.behemothmoon.entity.BehemothStalker));
            if (nearby.size() >= max) {
                continue;
            }
            // At sea (swimming, in a boat, on water): the sea monsters come for them.
            if (!sea.isEmpty() && isAtSea(level, player)) {
                Weighted seaPick = pick(sea, random);
                if (seaPick != null) {
                    int group = Math.min(max - nearby.size(), Mth.nextInt(random, seaPick.entry.minCount(), seaPick.entry.maxCount()));
                    if (spawnSeaGroup(level, player, seaPick, group, moonSerial, random)) {
                        continue;
                    }
                }
            }
            // Underground (caves, mines, a bunker): the cave monsters come for them, sized to the cave.
            // Surface mobs would never reach them and would only fill the cap, so nothing else spawns.
            if (!cave.isEmpty() && isInCave(level, player)) {
                spawnCaveGroup(level, player, cave, max - nearby.size(), moonSerial, random);
                continue;
            }
            // Out of reach of the walkers (gliding with an elytra, on a sky base, a pillar, a tall tower...):
            // only flyers, at the player's own altitude, and no flyer cap.
            if (!flying.isEmpty() && isHighUp(level, player)) {
                Weighted airPick = pick(flying, random);
                if (airPick != null) {
                    int group = Math.min(max - nearby.size(), Mth.nextInt(random, airPick.entry.minCount(), airPick.entry.maxCount()) + 1);
                    if (spawnAirGroup(level, player, airPick, group, moonSerial, random)) {
                        continue;
                    }
                }
            }
            int flyingCount = 0;
            for (Mob mob : nearby) {
                if (flyingTypes.contains(mob.getType())) {
                    flyingCount++;
                }
            }
            // Flyers are capped at their share; walkers can always fill the rest.
            boolean canFly = !flying.isEmpty() && flyingCount < maxFlying;
            boolean canWalk = !ground.isEmpty();
            if (!canFly && !canWalk) {
                continue;
            }
            boolean useFlying = canFly && (!canWalk || random.nextDouble() < BMConfig.getD(BMConfig.FLYING_SHARE));

            Weighted pick = pick(useFlying ? flying : ground, random);
            if (pick == null) {
                continue;
            }
            int room = useFlying ? Math.min(max - nearby.size(), maxFlying - flyingCount) : max - nearby.size();
            int group = Math.min(room, Mth.nextInt(random, pick.entry.minCount(), pick.entry.maxCount()));
            spawnGroup(level, player, pick, group, useFlying, moonSerial, random);
        }
    }

    // ------------------------------------------------------------------ spawning

    private static void spawnGroup(ServerLevel level, ServerPlayer player, Weighted pick, int count, boolean flying, long moonSerial, RandomSource random) {
        BlockPos anchor = findPosition(level, player, pick.type, flying, random, null);
        if (anchor == null) {
            return;
        }
        spawnOne(level, pick.type, anchor, moonSerial, random);
        for (int i = 1; i < count; i++) {
            BlockPos near = findPosition(level, player, pick.type, flying, random, anchor);
            if (near != null) {
                spawnOne(level, pick.type, near, moonSerial, random);
            }
        }
    }

    private static void spawnOne(ServerLevel level, EntityType<?> type, BlockPos pos, long moonSerial, RandomSource random) {
        Entity entity = type.create(level);
        if (!(entity instanceof Mob mob)) {
            if (entity != null) {
                entity.discard();
            }
            return;
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        mob.getPersistentData().putLong(TAG_MOON, moonSerial);
        spawning = true;
        tagSerial = moonSerial;
        try {
            ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            MoonWaves.prepare(level, mob); // the current wave's bonus + the hunt range, from birth
            level.addFreshEntityWithPassengers(mob);
        } catch (Throwable t) {
            if (WARNED.add(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type)))) {
                BehemothMoon.LOGGER.error("Behemoth Moon: failed to spawn {}", ForgeRegistries.ENTITY_TYPES.getKey(type), t);
            }
        } finally {
            spawning = false;
        }
    }

    private static BlockPos findPosition(ServerLevel level, ServerPlayer player, EntityType<?> type, boolean flying, RandomSource random, BlockPos around) {
        int minDist = BMConfig.getI(BMConfig.SPAWN_DISTANCE_MIN);
        int maxDist = Math.max(minDist + 1, BMConfig.getI(BMConfig.SPAWN_DISTANCE_MAX));
        for (int attempt = 0; attempt < POSITION_TRIES; attempt++) {
            int x;
            int z;
            if (around == null) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double distance = minDist + random.nextDouble() * (maxDist - minDist);
                x = Mth.floor(player.getX() + Math.cos(angle) * distance);
                z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            } else {
                x = around.getX() + random.nextInt(7) - 3;
                z = around.getZ() + random.nextInt(7) - 3;
            }
            BlockPos column = new BlockPos(x, 0, z);
            if (!level.hasChunkAt(column)) {
                continue;
            }
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, flying ? surface + 8 + random.nextInt(13) : surface, z);
            if (!flying && !isGoodGround(level, pos)) {
                continue;
            }
            if (pos.getY() >= level.getMaxBuildHeight() - 4) {
                continue;
            }
            if (tooCloseToPlayers(level, pos, minDist * 0.75)) {
                continue;
            }
            AABB box = type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (!level.noCollision(box) || level.containsAnyLiquid(box)) {
                continue;
            }
            return pos;
        }
        return null;
    }

    // ------------------------------------------------------------------ the wave: 1 Ravager + 4 Stalkers per player

    private static final java.util.Map<java.util.UUID, Long> WAVE_DUE = new java.util.HashMap<>();

    public static void tickWave(ServerLevel level, long moonSerial) {
        int ravagers = BMConfig.getI(BMConfig.WAVE_RAVAGERS);
        int stalkers = BMConfig.getI(BMConfig.WAVE_STALKERS);
        if (ravagers + stalkers <= 0) {
            return;
        }
        BehemothSavedData data = BehemothSavedData.get(level);
        if (data.waveSerial != moonSerial) {
            data.waveSerial = moonSerial;
            data.waveDone.clear();
            WAVE_DUE.clear();
            data.setDirty();
        }
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || data.waveDone.contains(player.getUUID())) {
                continue;
            }
            long due = WAVE_DUE.computeIfAbsent(player.getUUID(), id -> now + 20L * (30 + level.random.nextInt(91)));
            if (now < due || isAtSea(level, player)) {
                continue; // not yet, or at sea: they cannot reach it there, they wait for land
            }
            if (isInCave(level, player)) {
                // Underground: the pack comes down the cave, if the cave is big enough for them (else later).
                if (spawnCaveWave(level, player, ravagers, stalkers, moonSerial)) {
                    data.waveDone.add(player.getUUID());
                    data.setDirty();
                }
                continue;
            }
            if (spawnWave(level, player, ravagers, stalkers, moonSerial)) {
                data.waveDone.add(player.getUUID());
                data.setDirty();
            }
        }
    }

    private static boolean spawnWave(ServerLevel level, ServerPlayer player, int ravagers, int stalkers, long moonSerial) {
        RandomSource random = level.random;
        EntityType<?> ravagerType = dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get();
        EntityType<?> stalkerType = dev.behemothmoon.registry.ModEntities.BEHEMOTH_STALKER.get();
        BlockPos ravagerPos = ravagers > 0 ? findPosition(level, player, ravagerType, false, random, null) : null;
        BlockPos packPos = stalkers > 0 ? findPosition(level, player, stalkerType, false, random, null) : null;
        if ((ravagers > 0 && ravagerPos == null) || (stalkers > 0 && packPos == null)) {
            return false; // no room on land right now: try again at the next tick
        }
        for (int i = 0; i < ravagers; i++) {
            BlockPos pos = i == 0 ? ravagerPos : findPosition(level, player, ravagerType, false, random, ravagerPos);
            if (pos != null) {
                spawnOne(level, ravagerType, pos, moonSerial, random);
            }
        }
        for (int i = 0; i < stalkers; i++) {
            BlockPos pos = i == 0 ? packPos : findPosition(level, player, stalkerType, false, random, packPos);
            if (pos != null) {
                spawnOne(level, stalkerType, pos, moonSerial, random);
            }
        }
        return true;
    }


    // ------------------------------------------------------------------ caves

    /** Underground: no sky above, 8+ blocks under the surface of the column, and (almost) no skylight. */
    public static boolean isInCave(ServerLevel level, ServerPlayer player) {
        if (player.isFallFlying() || isAtSea(level, player)) {
            return false;
        }
        BlockPos pos = player.blockPosition();
        if (level.canSeeSky(pos) || level.canSeeSky(pos.above())) {
            return false;
        }
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        return surface - player.getY() >= 8.0 && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos.above()) <= 6;
    }

    /** A group of cave monsters: the spot is found first, then only the monsters that fit there can be picked. */
    private static void spawnCaveGroup(ServerLevel level, ServerPlayer player, List<Weighted> cave, int room, long moonSerial, RandomSource random) {
        if (room <= 0) {
            return;
        }
        for (int attempt = 0; attempt < 3; attempt++) {
            BlockPos anchor = findCavePosition(level, player, random, null);
            if (anchor == null) {
                continue;
            }
            List<Weighted> fitting = new ArrayList<>();
            for (Weighted w : cave) {
                if (fits(level, w.type, anchor)) {
                    fitting.add(w);
                }
            }
            Weighted pick = pick(fitting, random);
            if (pick == null) {
                continue; // a crack too small for anything: try another spot
            }
            int count = Math.min(room, Mth.nextInt(random, pick.entry.minCount(), pick.entry.maxCount()));
            spawnOne(level, pick.type, anchor, moonSerial, random);
            for (int i = 1; i < count; i++) {
                BlockPos near = findCavePosition(level, player, random, anchor);
                if (near != null && fits(level, pick.type, near)) {
                    spawnOne(level, pick.type, near, moonSerial, random);
                }
            }
            return;
        }
    }

    private static boolean spawnCaveWave(ServerLevel level, ServerPlayer player, int ravagers, int stalkers, long moonSerial) {
        RandomSource random = level.random;
        EntityType<?> ravagerType = dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get();
        EntityType<?> stalkerType = dev.behemothmoon.registry.ModEntities.BEHEMOTH_STALKER.get();
        BlockPos ravagerPos = null;
        BlockPos packPos = null;
        for (int attempt = 0; attempt < 6 && ((ravagers > 0 && ravagerPos == null) || (stalkers > 0 && packPos == null)); attempt++) {
            BlockPos pos = findCavePosition(level, player, random, null);
            if (pos == null) {
                continue;
            }
            if (ravagers > 0 && ravagerPos == null && fits(level, ravagerType, pos)) {
                ravagerPos = pos;
            } else if (stalkers > 0 && packPos == null && fits(level, stalkerType, pos)) {
                packPos = pos;
            }
        }
        if ((ravagers > 0 && ravagerPos == null) || (stalkers > 0 && packPos == null)) {
            return false; // the cave is too tight here: they wait
        }
        for (int i = 0; i < ravagers; i++) {
            BlockPos pos = i == 0 ? ravagerPos : findCavePosition(level, player, random, ravagerPos);
            if (pos != null && fits(level, ravagerType, pos)) {
                spawnOne(level, ravagerType, pos, moonSerial, random);
            }
        }
        for (int i = 0; i < stalkers; i++) {
            BlockPos pos = i == 0 ? packPos : findCavePosition(level, player, random, packPos);
            if (pos != null && fits(level, stalkerType, pos)) {
                spawnOne(level, stalkerType, pos, moonSerial, random);
            }
        }
        return true;
    }

    private static boolean fits(ServerLevel level, EntityType<?> type, BlockPos pos) {
        AABB box = type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return level.noCollision(box) && !level.containsAnyLiquid(box);
    }

    /**
     * A cave floor 10 to 28 blocks from the player, within 10 blocks of their height: open air on a sturdy floor,
     * no sky, under the surface. Two free blocks at least (the fit of each monster is checked afterwards).
     */
    private static BlockPos findCavePosition(ServerLevel level, ServerPlayer player, RandomSource random, BlockPos around) {
        for (int attempt = 0; attempt < POSITION_TRIES * 3; attempt++) {
            int x;
            int z;
            int startY;
            if (around == null) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double distance = 10 + random.nextDouble() * 18;
                x = Mth.floor(player.getX() + Math.cos(angle) * distance);
                z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
                startY = Mth.floor(player.getY()) + 10;
            } else {
                x = around.getX() + random.nextInt(5) - 2;
                z = around.getZ() + random.nextInt(5) - 2;
                startY = around.getY() + 3;
            }
            BlockPos column = new BlockPos(x, startY, z);
            if (!level.hasChunkAt(column)) {
                continue;
            }
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int bottom = Math.max(level.getMinBuildHeight() + 1, startY - (around == null ? 20 : 7));
            // Several floors can stack in a cave system: collect them and take one at random.
            List<BlockPos> floors = new ArrayList<>();
            for (int y = Math.min(startY, surface - 4); y >= bottom; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (isCaveFloor(level, pos)) {
                    floors.add(pos);
                    y -= 2;
                }
            }
            if (floors.isEmpty()) {
                continue;
            }
            BlockPos pos = floors.get(random.nextInt(floors.size()));
            if (level.canSeeSky(pos) || tooCloseToPlayers(level, pos, 8.0)) {
                continue;
            }
            return pos;
        }
        return null;
    }

    private static boolean isCaveFloor(ServerLevel level, BlockPos pos) {
        return isGoodGround(level, pos)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos.above()).isEmpty();
    }

    // ------------------------------------------------------------------ air

    /** Gliding, or standing/hovering 10+ blocks above the ground around (median of 16 samples, 8 and 16 blocks away). */
    public static boolean isHighUp(ServerLevel level, ServerPlayer player) {
        if (player.isFallFlying()) {
            return true;
        }
        int[] heights = new int[16];
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0 * (i % 8) / 8.0;
            double r = i < 8 ? 8.0 : 16.0;
            int x = Mth.floor(player.getX() + Math.cos(angle) * r);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * r);
            heights[i] = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        java.util.Arrays.sort(heights);
        int ground = (heights[7] + heights[8]) / 2;
        return player.getY() - ground >= 10.0;
    }

    /** Spawns up to 'count' monsters of this type in the air around the player (the Endgels). Returns how many came. */
    public static int spawnInAir(ServerLevel level, ServerPlayer player, EntityType<?> type, int count, long moonSerial) {
        int spawned = 0;
        BlockPos anchor = null;
        for (int i = 0; i < count; i++) {
            BlockPos pos = findAirPosition(level, player, type, level.random, anchor);
            if (pos == null && anchor != null) {
                pos = findAirPosition(level, player, type, level.random, null);
            }
            if (pos != null) {
                spawnOne(level, type, pos, moonSerial, level.random);
                anchor = pos;
                spawned++;
            }
        }
        return spawned;
    }

    private static boolean spawnAirGroup(ServerLevel level, ServerPlayer player, Weighted pick, int count, long moonSerial, RandomSource random) {
        BlockPos anchor = findAirPosition(level, player, pick.type, random, null);
        if (anchor == null) {
            return false;
        }
        spawnOne(level, pick.type, anchor, moonSerial, random);
        for (int i = 1; i < count; i++) {
            BlockPos near = findAirPosition(level, player, pick.type, random, anchor);
            if (near != null) {
                spawnOne(level, pick.type, near, moonSerial, random);
            }
        }
        return true;
    }

    /** Open air around the player's own altitude, 16 to 32 blocks away; ahead of them when they glide. */
    private static BlockPos findAirPosition(ServerLevel level, ServerPlayer player, EntityType<?> type, RandomSource random, BlockPos around) {
        double baseAngle = player.isFallFlying() ? Math.atan2(player.getLookAngle().z, player.getLookAngle().x) : random.nextDouble() * Math.PI * 2.0;
        for (int attempt = 0; attempt < POSITION_TRIES * 2; attempt++) {
            int x;
            int y;
            int z;
            if (around == null) {
                double angle = player.isFallFlying() ? baseAngle + (random.nextDouble() - 0.5) * 1.6 : random.nextDouble() * Math.PI * 2.0;
                double distance = (player.isFallFlying() ? 28 : 16) + random.nextDouble() * 16;
                x = Mth.floor(player.getX() + Math.cos(angle) * distance);
                z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
                y = Mth.floor(player.getY()) - 4 + random.nextInt(13);
            } else {
                x = around.getX() + random.nextInt(7) - 3;
                y = around.getY() + random.nextInt(5) - 2;
                z = around.getZ() + random.nextInt(7) - 3;
            }
            y = Mth.clamp(y, level.getMinBuildHeight() + 2, level.getMaxBuildHeight() - 4);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            AABB box = type.getAABB(x + 0.5, y, z + 0.5);
            if (!level.noCollision(box) || level.containsAnyLiquid(box) || tooCloseToPlayers(level, pos, 10.0)) {
                continue;
            }
            return pos;
        }
        return null;
    }

    // ------------------------------------------------------------------ sea

    /** Swimming, in a boat or on a raft, or standing in water. */
    public static boolean isAtSea(ServerLevel level, ServerPlayer player) {
        if (player.isInWater() || player.isUnderWater()) {
            return true;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle != null && (vehicle.isInWater() || isWaterAt(level, vehicle.blockPosition().below()) || isWaterAt(level, vehicle.blockPosition()))) {
            return true;
        }
        return isWaterAt(level, player.blockPosition().below()) && isWaterAt(level, player.blockPosition().below(2));
    }

    private static boolean isWaterAt(ServerLevel level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    private static boolean spawnSeaGroup(ServerLevel level, ServerPlayer player, Weighted pick, int count, long moonSerial, RandomSource random) {
        BlockPos anchor = findSeaPosition(level, player, pick.type, random, null);
        if (anchor == null) {
            return false;
        }
        spawnOne(level, pick.type, anchor, moonSerial, random);
        for (int i = 1; i < count; i++) {
            BlockPos near = findSeaPosition(level, player, pick.type, random, anchor);
            if (near != null) {
                spawnOne(level, pick.type, near, moonSerial, random);
            }
        }
        return true;
    }

    /** A spot in open water, a few blocks under the surface, 12 to 32 blocks from the player. */
    private static BlockPos findSeaPosition(ServerLevel level, ServerPlayer player, EntityType<?> type, RandomSource random, BlockPos around) {
        for (int attempt = 0; attempt < POSITION_TRIES * 2; attempt++) {
            int x;
            int z;
            if (around == null) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double distance = 12 + random.nextDouble() * 20;
                x = Mth.floor(player.getX() + Math.cos(angle) * distance);
                z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            } else {
                x = around.getX() + random.nextInt(7) - 3;
                z = around.getZ() + random.nextInt(7) - 3;
            }
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            if (!isWaterAt(level, new BlockPos(x, top, z))) {
                continue; // not open water here
            }
            int depth = 0;
            while (depth < 24 && isWaterAt(level, new BlockPos(x, top - depth - 1, z))) {
                depth++;
            }
            if (depth < 2) {
                continue; // too shallow
            }
            int y = top - 1 - random.nextInt(Math.min(depth, 10));
            BlockPos pos = new BlockPos(x, y, z);
            AABB box = type.getAABB(x + 0.5, y, z + 0.5);
            if (!level.noCollision(box)) {
                continue;
            }
            if (tooCloseToPlayers(level, pos, 8.0)) {
                continue;
            }
            return pos;
        }
        return null;
    }

    private static boolean isGoodGround(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return ground.getFluidState().isEmpty()
                && ground.isFaceSturdy(level, below, Direction.UP)
                && level.getFluidState(pos).isEmpty();
    }

    private static boolean tooCloseToPlayers(ServerLevel level, BlockPos pos, double distance) {
        double sq = distance * distance;
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < sq) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ helpers

    private static void addOwn(List<Weighted> pool, EntityType<?> type, int weight, int min, int max) {
        if (weight > 0) {
            net.minecraft.resources.ResourceLocation id = EntityType.getKey(type);
            pool.add(new Weighted(new BMConfig.SpawnEntry(id + ", " + weight + ", " + min + ", " + max, id, weight, min, max, false), type));
        }
    }

    private record Weighted(BMConfig.SpawnEntry entry, EntityType<?> type) {
    }

    private static List<Weighted> resolve(List<BMConfig.SpawnEntry> entries) {
        List<Weighted> out = new ArrayList<>();
        for (BMConfig.SpawnEntry entry : entries) {
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(entry.id())) {
                continue; // reported once at server start and by /behemothmoon check
            }
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(entry.id());
            if (type != null) {
                out.add(new Weighted(entry, type));
            }
        }
        return out;
    }

    private static Weighted pick(List<Weighted> list, RandomSource random) {
        int total = 0;
        for (Weighted w : list) {
            total += w.entry.weight();
        }
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (Weighted w : list) {
            roll -= w.entry.weight();
            if (roll < 0) {
                return w;
            }
        }
        return list.get(list.size() - 1);
    }
}
