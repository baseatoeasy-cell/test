package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.entity.CrescentExplorer;
import dev.behemothmoon.entity.SelenianEmissary;
import dev.behemothmoon.entity.SelenianNpc;
import dev.behemothmoon.entity.SelenianStarfall;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.registry.ModItems;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;

/**
 * The Selenian Emissary (v2.5).
 * <ul>
 *     <li>Each Behemoth Moon in which a player slays enough of its monsters counts as fought - only once they reached
 *     the Master tier of the Paliers mod (without Paliers, from the start).</li>
 *     <li>At the 25th, during the day, a great turquoise meteorite falls near them, away from their base: a crater, a
 *     boulder of selenite, and the Selenian Emissary walks out of it with two Crescent explorers. They stay there.</li>
 *     <li>The Emissary tells the story of Behemoon and gives the Chronicles of Behemoon and the Selenian Heart, with
 *     which the player builds the altar that will lead to the moon.</li>
 *     <li>They cannot stay long: at the dusk of the day they came (v2.5.1), a turquoise beam opens on them and they go
 *     back up to Behemoon. If the player never came to talk, the Emissary leaves his gifts for them.</li>
 * </ul>
 */
public final class EmissaryEvents {

    private static final int TURQUOISE = 0x5FE8D6;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.25F, 0.92F, 0.85F), 2.5F);
    private static final int CRATER_RADIUS = 6;
    /** The island raised when the star falls into the sea: wide enough for the crater and its rim. */
    private static final int ISLAND_RADIUS = 10;
    /** A launched meteorite that has not landed after this long (chunk unloaded...) is sent again. */
    private static final long LAUNCH_TIMEOUT = 20L * 60L * 3L;

    private EmissaryEvents() {
    }

    // ------------------------------------------------------------------ counting the moons fought

    /** Dawn after a Behemoth Moon: every player who slew enough of its monsters has fought one more. */
    public static void countMoon(ServerLevel overworld, BehemothSavedData moon) {
        if (!BMConfig.getB(BMConfig.EMISSARY_ENABLED) || moon.killSerial != moon.moonSerial) {
            return;
        }
        EmissaryData data = EmissaryData.get(overworld);
        int needed = BMConfig.getI(BMConfig.EMISSARY_KILLS);
        moon.kills.forEach((id, kills) -> {
            if (kills >= needed && counts(overworld.getServer(), id)) {
                data.fought.merge(id, 1, Integer::sum);
                data.setDirty();
            }
        });
    }

    /** Whether this player's moons count: Paliers Master tier or above (or no Paliers, or the option is off). */
    public static boolean counts(MinecraftServer server, UUID player) {
        if (!BMConfig.getB(BMConfig.EMISSARY_PALIERS_MASTER)) {
            return true;
        }
        int tier = paliersTier(server, player);
        return tier == NO_PALIERS || tier >= paliersMaster();
    }

    private static final int NO_PALIERS = Integer.MIN_VALUE;
    private static boolean paliersResolved;
    @Nullable
    private static Method paliersGet;
    @Nullable
    private static Method paliersPeek;
    @Nullable
    private static Field paliersTierField;
    private static int paliersMasterTier = 3;

    /** The player's Paliers tier, read from the Paliers mod by reflection; NO_PALIERS if it is not installed. */
    private static int paliersTier(MinecraftServer server, UUID player) {
        if (!net.minecraftforge.fml.ModList.get().isLoaded("paliers")) {
            return NO_PALIERS;
        }
        try {
            if (!paliersResolved) {
                paliersResolved = true;
                Class<?> data = Class.forName("dev.behemoon.paliers.data.PaliersData");
                paliersGet = data.getMethod("get", MinecraftServer.class);
                paliersPeek = data.getMethod("peek", UUID.class);
                paliersTierField = Class.forName("dev.behemoon.paliers.data.PlayerProgress").getField("tier");
                paliersMasterTier = Class.forName("dev.behemoon.paliers.Tier").getField("MAITRE").getInt(null);
            }
            if (paliersGet == null || paliersPeek == null || paliersTierField == null) {
                return NO_PALIERS;
            }
            Object data = paliersGet.invoke(null, server);
            Object progress = paliersPeek.invoke(data, player);
            return progress == null ? 0 : paliersTierField.getInt(progress);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (paliersGet != null || paliersResolved) {
                BehemothMoon.LOGGER.warn("Behemoth Moon: could not read the Paliers tier ({}); every moon fought counts.", e.toString());
            }
            paliersGet = null;
            return NO_PALIERS;
        }
    }

    private static int paliersMaster() {
        return paliersMasterTier;
    }

    private static int paliersLegendTier = 4;

    /**
     * v2.16.0 (Alexandre's decision, 04/12): the altar's beam only carries to Behemoon players who reached the Legend
     * tier of Paliers, so that Ascendant (given on arrival) always comes after Legend. True without Paliers or with the
     * option off.
     */
    public static boolean legendForVoyage(MinecraftServer server, UUID player) {
        if (!BMConfig.getB(BMConfig.ALTAR_REQUIRES_LEGEND)) {
            return true;
        }
        int tier = paliersTier(server, player);
        if (tier == NO_PALIERS) {
            return true;
        }
        try {
            paliersLegendTier = Class.forName("dev.behemoon.paliers.Tier").getField("LEGENDE").getInt(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // keep 4
        }
        return tier >= paliersLegendTier;
    }

    private static int paliersAstralTier = 6;

    /** v2.38.2-vesh2 (Alexandre, 27/12): the moon of Vesh is for the last tier of Paliers, Heros astral. True without Paliers. */
    public static boolean astralHero(MinecraftServer server, UUID player) {
        int tier = paliersTier(server, player);
        if (tier == NO_PALIERS) {
            return true;
        }
        try {
            paliersAstralTier = Class.forName("dev.behemoon.paliers.Tier").getField("HEROS_ASTRAL").getInt(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // keep 6
        }
        return tier >= paliersAstralTier;
    }

    // ------------------------------------------------------------------ the arrival

    /** Every second (Overworld): sends the meteorite to whoever has fought enough moons, by day, outdoors (one try every 5 s). */
    public static void tick(ServerLevel overworld) {
        if (!BMConfig.getB(BMConfig.EMISSARY_ENABLED)) {
            return;
        }
        EmissaryData data = EmissaryData.get(overworld);
        departures(overworld, data);
        int needed = BMConfig.getI(BMConfig.EMISSARY_MOONS);
        long now = overworld.getGameTime();
        long time = Math.floorMod(overworld.getDayTime(), 24000L);
        boolean day = time >= 600L && time < 11500L;
        for (ServerPlayer player : overworld.players()) {
            UUID id = player.getUUID();
            if (data.owed.remove(id)) {
                data.setDirty();
                leaveGifts(player);
            }
            if (data.arrived.contains(id) || data.foughtBy(id) < needed || player.isSpectator() || !player.isAlive()) {
                continue;
            }
            Long launched = data.launched.get(id);
            if (launched != null && now - launched < LAUNCH_TIMEOUT) {
                continue; // on its way
            }
            if (!day || MoonTracker.isBehemothActive(overworld) || Math.floorMod(now / 20L + id.hashCode(), 5L) != 0) {
                continue;
            }
            // under the stone, he waits for the player to come out until midday; then he comes down anyway, to the
            // surface above them, and tells them where. In the air (elytra, flight) he simply comes down below them.
            if (BehemothSpawner.isInCave(overworld, player) && time < 6000L) {
                continue;
            }
            send(overworld, player);
        }
    }

    /** Launches the meteorite towards a natural spot near the player. False if there is none here (tried again later). */
    public static boolean send(ServerLevel level, ServerPlayer player) {
        BlockPos site = findSite(level, player, level.random);
        if (site == null) {
            return false;
        }
        EmissaryData data = EmissaryData.get(level);
        data.launched.put(player.getUUID(), level.getGameTime());
        data.setDirty();
        level.addFreshEntity(SelenianStarfall.create(level, site, player.getUUID()));
        Component message;
        if (!level.getFluidState(site).isEmpty()) {
            message = Component.translatable("behemothmoon.emissary.incoming_sea", direction(player, site));
        } else if (BehemothSpawner.isInCave(level, player)) {
            message = Component.translatable("behemothmoon.emissary.incoming_cave", direction(player, site));
        } else {
            message = Component.translatable("behemothmoon.emissary.incoming");
        }
        player.sendSystemMessage(message.copy().withStyle(s -> s.withColor(TURQUOISE).withItalic(true)));
        player.playNotifySound(ModSounds.STAR_LAUNCH.get(), SoundSource.AMBIENT, 1.5F, 0.5F);
        player.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 1.0F, 0.6F);
        return true;
    }

    /** The meteorite strikes: crater, selenite boulder, the three visitors, a turquoise flash. */
    public static void impact(ServerLevel level, BlockPos center, @Nullable UUID owner) {
        RandomSource random = level.random;
        if (!level.getFluidState(center).isEmpty()) {
            center = raiseIsland(level, center, random); // fell into the sea
        }
        BlockPos floor = buildCrater(level, center, random);
        Vec3 c = Vec3.atBottomCenterOf(floor);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 2, c.z, 3, 0.5, 0.5, 0.5, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 2, 1.0, 0.5, 1.0, 0);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 2, c.z, 160, 2.5, 2.0, 2.5, 0.35);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y + 1, c.z, 80, 3.0, 1.0, 3.0, 0.08);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 1, c.z, 40, 3.0, 1.0, 3.0, 0.03);
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2.0 * i / 64.0;
            for (double r : new double[]{3.0, 6.0, 9.0}) {
                level.sendParticles(DUST, c.x + Math.cos(a) * r, c.y + 0.6, c.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0);
            }
        }
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, 6.0F, 0.6F);
        level.playSound(null, c.x, c.y, c.z, ModSounds.STAR_IMPACT.get(), SoundSource.AMBIENT, 6.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.AMBIENT, 4.0F, 0.6F);
        level.playSound(null, c.x, c.y, c.z, ModSounds.PRESENCE_DAWN_GAZE.get(), SoundSource.AMBIENT, 4.0F, 1.0F);

        ServerPlayer player = owner != null ? level.getServer().getPlayerList().getPlayer(owner) : null;
        spawnVisitors(level, floor, owner, player, random);

        if (owner != null) {
            EmissaryData data = EmissaryData.get(level.getServer().overworld());
            data.arrived.add(owner);
            data.launched.remove(owner);
            data.camps.put(owner, floor);
            data.departed.remove(owner);
            data.leaves.put(owner, leaveTime(level.getServer().overworld().getDayTime()));
            data.setDirty();
        }
        for (ServerPlayer near : level.players()) {
            if (near.distanceToSqr(c) < 160 * 160) {
                near.sendSystemMessage(Component.translatable("behemothmoon.emissary.landed").withStyle(s -> s.withColor(TURQUOISE).withItalic(true)));
            }
        }
        if (player != null) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 30));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("behemothmoon.emissary.title")
                    .withStyle(s -> s.withColor(TURQUOISE))));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("behemothmoon.emissary.subtitle")
                    .withStyle(s -> s.withColor(0xD9F7F2).withItalic(true))));
            ModTriggers.award(player, "selenian_emissary");
        }
    }

    private static void spawnVisitors(ServerLevel level, BlockPos camp, @Nullable UUID owner, @Nullable ServerPlayer player, RandomSource random) {
        // they walk out on the side of the crater facing the player
        double angle = player != null ? Math.atan2(player.getZ() - camp.getZ(), player.getX() - camp.getX()) : random.nextDouble() * Math.PI * 2;
        double[][] offsets = {{3.2, 0.0}, {2.6, -0.75}, {2.6, 0.75}};
        int firstSkin = 0;
        for (int i = 0; i < 3; i++) {
            double a = angle + offsets[i][1];
            double r = offsets[i][0];
            int x = Mth.floor(camp.getX() + 0.5 + Math.cos(a) * r);
            int z = Mth.floor(camp.getZ() + 0.5 + Math.sin(a) * r);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            SelenianNpc npc = i == 0 ? ModEntities.SELENIAN_EMISSARY.get().create(level) : ModEntities.CRESCENT_EXPLORER.get().create(level);
            if (npc == null) {
                continue;
            }
            float yaw = player != null ? (float) (Mth.atan2(player.getZ() - (z + 0.5), player.getX() - (x + 0.5)) * (180.0 / Math.PI)) - 90.0F
                    : random.nextFloat() * 360.0F;
            npc.moveTo(x + 0.5, y, z + 0.5, yaw, 0.0F);
            npc.setYHeadRot(yaw);
            npc.setYBodyRot(yaw);
            npc.setCamp(camp);
            npc.setOwner(owner);
            if (npc instanceof CrescentExplorer explorer) {
                explorer.setVariant(i - 1);
                if (i == 1) {
                    firstSkin = explorer.skin();
                } else {
                    explorer.setSkin(dev.behemothmoon.entity.CrescentSkins.other(firstSkin, random)); // never two alike
                }
                npc.setCustomName(Component.translatable("entity.behemothmoon.crescent_explorer").withStyle(s -> s.withColor(0xC9A0FF)));
            } else {
                npc.setCustomName(Component.translatable("entity.behemothmoon.selenian_emissary").withStyle(s -> s.withColor(TURQUOISE).withBold(true)));
            }
            npc.setCustomNameVisible(true);
            npc.finalizeSpawn(level, level.getCurrentDifficultyAt(npc.blockPosition()), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(npc);
            level.sendParticles(ParticleTypes.END_ROD, x + 0.5, y + 1.0, z + 0.5, 30, 0.3, 1.0, 0.3, 0.08);
            npc.greet();
        }
    }

    // ------------------------------------------------------------------ where it falls

    /**
     * A natural spot near the player, away from any construction, flat enough, on dry ground. Three passes, each one
     * less picky than the one before (farther, steeper, trees overhead allowed...), so that the meteorite always
     * finds somewhere to land unless the player stands in the middle of the sea or of a city.
     */
    @Nullable
    private static BlockPos findSite(ServerLevel level, ServerPlayer player, RandomSource random) {
        BlockPos respawn = player.getRespawnDimension() == level.dimension() ? player.getRespawnPosition() : null;
        for (int pass = 0; pass < 3; pass++) {
            double reach = pass == 0 ? 44.0 : pass == 1 ? 64.0 : 80.0;
            int awayFromBed = pass == 0 ? 40 : pass == 1 ? 24 : 12;
            for (int attempt = 0; attempt < 64; attempt++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double distance = 24.0 + random.nextDouble() * (reach - 24.0);
                int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
                int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
                if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                    continue;
                }
                if (respawn != null && respawn.distSqr(new BlockPos(x, respawn.getY(), z)) < awayFromBed * awayFromBed) {
                    continue;
                }
                BlockPos site = naturalSite(level, x, z, pass);
                if (site != null) {
                    return site;
                }
            }
        }
        // nothing but water around (the player sails, or swims far from the shore): the star falls into the sea and
        // its rock raises an island for the camp
        for (int attempt = 0; attempt < 64; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 24.0 + random.nextDouble() * 24.0;
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            if (level.hasChunkAt(new BlockPos(x, 0, z))) {
                BlockPos site = seaSite(level, x, z);
                if (site != null) {
                    return site;
                }
            }
        }
        return null;
    }

    /** The water surface at (x, z) if it is open sea (water all around, nothing built): null otherwise. */
    @Nullable
    private static BlockPos seaSite(ServerLevel level, int x, int z) {
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -ISLAND_RADIUS; dx <= ISLAND_RADIUS; dx += 2) {
            for (int dz = -ISLAND_RADIUS; dz <= ISLAND_RADIUS; dz += 2) {
                if (dx * dx + dz * dz > ISLAND_RADIUS * ISLAND_RADIUS) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz) - 1;
                pos.set(x + dx, top, z + dz);
                if (top != surface || !level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) {
                    return null; // not open, level water everywhere (shore, ice, a boat dock...)
                }
                for (int y = top - 3; y <= top + 3; y++) {
                    pos.set(x + dx, y, z + dz);
                    if (isBuilt(level.getBlockState(pos)) || level.getBlockEntity(pos) != null) {
                        return null;
                    }
                }
            }
        }
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(new BlockPos(x, surface, z)).inflate(ISLAND_RADIUS + 2),
                e -> e instanceof net.minecraft.world.entity.vehicle.Boat || e instanceof SelenianNpc).isEmpty()) {
            return null;
        }
        return new BlockPos(x, surface, z);
    }

    /**
     * The star fell into the sea: its rock spreads and cools into a round island of meteoric stone, a little above the
     * waves, thick in the middle and sloping under the water at the edge - the crater is then dug in it as on land.
     */
    private static BlockPos raiseIsland(ServerLevel level, BlockPos water, RandomSource random) {
        // natural stone only (tuff, gravel, coarse earth): the crater is dug into it, and adds its meteoric rock
        BlockState tuff = Blocks.TUFF.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = water.getY() + 1; // the island rises one block above the waves
        for (int dx = -ISLAND_RADIUS - 1; dx <= ISLAND_RADIUS + 1; dx++) {
            for (int dz = -ISLAND_RADIUS - 1; dz <= ISLAND_RADIUS + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + random.nextDouble() * 0.8;
                if (d > ISLAND_RADIUS + 1) {
                    continue;
                }
                int surface = d <= ISLAND_RADIUS - 1 ? top : top - 1 - (int) (d - (ISLAND_RADIUS - 1)); // the shore slopes down
                int depth = 3 + (int) Math.round(5.0 * (1.0 - (d / (ISLAND_RADIUS + 1)) * (d / (ISLAND_RADIUS + 1))));
                for (int y = surface; y >= surface - depth; y--) {
                    pos.set(water.getX() + dx, y, water.getZ() + dz);
                    BlockState here = level.getBlockState(pos);
                    if (!here.isAir() && level.getFluidState(pos).isEmpty()) {
                        break; // the sea bed
                    }
                    double roll = random.nextDouble();
                    BlockState block = y == surface
                            ? (roll < 0.25 ? Blocks.GRAVEL.defaultBlockState() : roll < 0.45 ? Blocks.COARSE_DIRT.defaultBlockState() : tuff)
                            : tuff;
                    level.setBlock(pos, block, 2);
                }
            }
        }
        return new BlockPos(water.getX(), top, water.getZ());
    }

    /** "north", "south-east"... from the player toward this spot. */
    private static String direction(ServerPlayer player, BlockPos at) {
        double angle = Math.toDegrees(Math.atan2(at.getX() + 0.5 - player.getX(), -(at.getZ() + 0.5 - player.getZ())));
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[Math.floorMod((int) Math.round(angle / 45.0), 8)];
    }

    /** The ground at (x, z) if a crater can be dug there; null if it is built on, wet, too steep or too close to people. */
    @Nullable
    private static BlockPos naturalSite(ServerLevel level, int x, int z, int pass) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos ground = new BlockPos(x, top, z);
        if (!level.getFluidState(ground).isEmpty() || !level.getFluidState(ground.above()).isEmpty()) {
            return null;
        }
        if (pass == 0 && !level.canSeeSky(ground.above())) {
            return null; // first choice: out in the open (later, under trees too: the impact clears them)
        }
        int builtRadius = pass == 0 ? 10 : pass == 1 ? 8 : 6;
        int wetRadius = pass == 0 ? 7 : 3;
        int steep = pass == 0 ? 4 : pass == 1 ? 6 : 9;
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -builtRadius; dx <= builtRadius; dx++) {
            for (int dz = -builtRadius; dz <= builtRadius; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > builtRadius * builtRadius) {
                    continue;
                }
                int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
                if (d2 <= 49) {
                    min = Math.min(min, h);
                    max = Math.max(max, h);
                }
                if (d2 <= wetRadius * wetRadius && !level.getFluidState(pos.set(x + dx, h, z + dz)).isEmpty()) {
                    return null;
                }
                for (int y = h - 3; y <= h + 4; y++) {
                    pos.set(x + dx, y, z + dz);
                    net.minecraft.world.level.block.entity.BlockEntity entity = level.getBlockEntity(pos);
                    if ((entity != null && !(pass > 0 && naturalBlockEntity(entity))) || isBuilt(level.getBlockState(pos))) {
                        return null;
                    }
                }
            }
        }
        if (max - min > steep) {
            return null;
        }
        AABB around = new AABB(ground).inflate(16.0);
        if (!level.getEntitiesOfClass(AbstractVillager.class, around).isEmpty()
                || !level.getEntitiesOfClass(SelenianNpc.class, around.inflate(pass == 0 ? 48.0 : 0.0), npc -> !npc.isDeparting()).isEmpty()) {
            return null;
        }
        return ground;
    }

    /** Block entities that grow in the wild (bee nests in trees, suspicious sand, dungeon spawners), not signs of a base. */
    private static boolean naturalBlockEntity(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return entity instanceof net.minecraft.world.level.block.entity.BeehiveBlockEntity
                || entity instanceof net.minecraft.world.level.block.entity.BrushableBlockEntity
                || entity instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity;
    }

    /** Removes this player's visitors still in the world (before calling them again, by command). */
    public static void removeVisitors(ServerLevel overworld, UUID owner) {
        EmissaryData data = EmissaryData.get(overworld);
        BlockPos camp = data.camps.get(owner);
        if (camp != null && overworld.isLoaded(camp)) {
            for (SelenianNpc npc : overworld.getEntitiesOfClass(SelenianNpc.class, new AABB(camp).inflate(40.0), n -> belongsTo(n, owner, camp))) {
                npc.discard();
            }
        }
    }

    /** Anything that looks built by someone: planks, bricks, glass, paths, farmland, crops, lights, furniture... */
    public static boolean isBuilt(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (state.is(BlockTags.PLANKS) || state.is(BlockTags.SLABS) || state.is(BlockTags.STAIRS) || state.is(BlockTags.WALLS)
                || state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS)
                || state.is(BlockTags.BEDS) || state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS) || state.is(BlockTags.CANDLES)
                || state.is(BlockTags.BANNERS) || state.is(BlockTags.BUTTONS) || state.is(BlockTags.PRESSURE_PLATES) || state.is(BlockTags.RAILS)
                || state.is(BlockTags.CROPS) || state.is(BlockTags.FLOWER_POTS) || state.is(BlockTags.ALL_SIGNS) || state.is(BlockTags.STONE_BRICKS)
                || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE)) {
            return true;
        }
        var key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (key == null) {
            return false;
        }
        String path = key.getPath().toLowerCase(Locale.ROOT);
        return path.contains("brick") || path.contains("glass") || path.contains("concrete") || path.contains("polished")
                || path.contains("torch") || path.contains("lantern") || path.contains("chiseled") || path.contains("smooth_")
                || path.contains("cut_") || path.contains("tile") || path.contains("planks") || path.contains("lamp")
                || path.contains("chain") || path.contains("ladder") || path.contains("scaffolding") || path.contains("pane")
                || path.contains("bars") || path.contains("rope") || path.contains("shingle") || path.contains("roof");
    }

    /** What the crater may dig through: ground, rock, sand, snow, plants, trees. */
    private static boolean diggable(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.GRAVEL)
                || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.REPLACEABLE)
                || state.is(BlockTags.SNOW) || state.is(BlockTags.ICE) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.CLAY)
                || state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                || state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.SAPLINGS) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.CALCITE) || state.is(Blocks.TUFF) || state.is(Blocks.MUD) || state.is(Blocks.PACKED_MUD);
    }

    // ------------------------------------------------------------------ the crater

    /** Digs the crater, scorches its rim, sets the meteorite in it. Returns the centre of the crater floor. */
    private static BlockPos buildCrater(ServerLevel level, BlockPos center, RandomSource random) {
        int groundY = center.getY();
        BlockState rock = ModBlocks.SELENIAN_METEORITE.get().defaultBlockState();
        BlockState selenite = ModBlocks.SELENITE.get().defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r = CRATER_RADIUS;
        int floorCenter = groundY - 3;
        for (int dx = -r - 3; dx <= r + 3; dx++) {
            for (int dz = -r - 3; dz <= r + 3; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + random.nextDouble() * 0.6;
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                if (d <= r) {
                    int depth = (int) Math.round(3.4 * (1.0 - (d / r) * (d / r)));
                    int floor = groundY - depth;
                    for (int y = Math.max(top, groundY) + 6; y > floor; y--) {
                        pos.set(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir() && level.getFluidState(pos).isEmpty() && level.getBlockEntity(pos) == null && diggable(state)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                    pos.set(x, floor, z);
                    BlockState under = level.getBlockState(pos);
                    if (level.getBlockEntity(pos) == null && (under.isAir() || diggable(under))) {
                        double roll = random.nextDouble();
                        BlockState scorched = roll < 0.12 ? rock : roll < 0.20 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                                : roll < 0.45 ? Blocks.GRAVEL.defaultBlockState() : roll < 0.75 ? Blocks.COARSE_DIRT.defaultBlockState()
                                : Blocks.BLACKSTONE.defaultBlockState();
                        level.setBlock(pos, scorched, 2);
                    }
                } else if (d <= r + 3) {
                    pos.set(x, top, z);
                    BlockState state = level.getBlockState(pos);
                    if (level.getBlockEntity(pos) == null && diggable(state) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
                        // scorched ground, and a raised lip of thrown-out earth close to the edge
                        if (state.is(BlockTags.REPLACEABLE) || state.is(BlockTags.FLOWERS)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                            pos.move(0, -1, 0);
                        }
                        if (random.nextDouble() < 0.6) {
                            level.setBlock(pos, random.nextBoolean() ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState(), 2);
                        }
                        if (d <= r + 1.2 && random.nextDouble() < 0.7 && level.getBlockState(pos.above()).isAir()) {
                            level.setBlock(pos.above(), random.nextDouble() < 0.15 ? rock : Blocks.COARSE_DIRT.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        // the boulder: meteoric rock around a selenite heart, crystals bursting out of it
        BlockPos core = new BlockPos(center.getX(), floorCenter + 2, center.getZ());
        int placed = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double e = (dx * dx) / 7.3 + (dy * dy) / 5.5 + (dz * dz) / 7.3 + random.nextDouble() * 0.25;
                    if (e > 1.0) {
                        continue;
                    }
                    pos.set(core.getX() + dx, core.getY() + dy, core.getZ() + dz);
                    BlockState here = level.getBlockState(pos);
                    if (level.getBlockEntity(pos) != null || !(here.isAir() || diggable(here) || here.is(Blocks.MAGMA_BLOCK) || here.is(Blocks.BLACKSTONE))) {
                        continue;
                    }
                    boolean heart = (dx * dx + dy * dy + dz * dz) <= 3;
                    level.setBlock(pos, heart || random.nextDouble() < 0.14 ? selenite : rock, 2);
                    if (heart) {
                        placed++;
                    }
                }
            }
        }
        // crystal spikes
        int spikes = 7 + random.nextInt(3);
        for (int i = 0; i < spikes; i++) {
            double yaw = random.nextDouble() * Math.PI * 2.0;
            double pitch = 0.35 + random.nextDouble() * 0.9;
            int length = 3 + random.nextInt(3);
            for (int step = 2; step < 2 + length; step++) {
                pos.set(core.getX() + Math.round(Math.cos(yaw) * Math.cos(pitch) * step), core.getY() + Math.round(Math.sin(pitch) * step),
                        core.getZ() + Math.round(Math.sin(yaw) * Math.cos(pitch) * step));
                BlockState here = level.getBlockState(pos);
                if (level.getBlockEntity(pos) == null && (here.isAir() || diggable(here) || here.is(rock.getBlock()))) {
                    level.setBlock(pos, selenite, 2);
                    placed++;
                }
            }
        }
        // shards of selenite thrown across the crater floor, until there is enough for an altar
        for (int tries = 0; tries < 200 && placed < 60; tries++) {
            int dx = random.nextInt(2 * r - 1) - (r - 1);
            int dz = random.nextInt(2 * r - 1) - (r - 1);
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            pos.set(x, y, z);
            if (level.getBlockState(pos).isAir() && Math.abs(y - floorCenter) < 5) {
                level.setBlock(pos, selenite, 2);
                placed++;
            }
        }
        // a small camp: a soul fire on the rim
        double a = random.nextDouble() * Math.PI * 2.0;
        int fx = Mth.floor(center.getX() + Math.cos(a) * (r + 2));
        int fz = Mth.floor(center.getZ() + Math.sin(a) * (r + 2));
        int fy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz);
        BlockPos fire = new BlockPos(fx, fy, fz);
        if (level.getBlockState(fire).isAir() && level.getBlockState(fire.below()).isFaceSturdy(level, fire.below(), net.minecraft.core.Direction.UP)) {
            level.setBlock(fire, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
        }
        int floorY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX() + r - 2, center.getZ());
        return new BlockPos(center.getX(), Math.min(floorY, groundY), center.getZ());
    }

    // ------------------------------------------------------------------ the departure

    /** Players warned that their visitors leave soon (not saved: at worst, warned twice). */
    private static final java.util.Set<UUID> WARNED = new java.util.HashSet<>();

    /** The day time the visitors leave at: the dusk of the day they came, and never less than five minutes after. */
    public static long leaveTime(long dayTime) {
        long timeOfDay = Math.floorMod(dayTime, 24000L);
        long dusk = dayTime - timeOfDay + 12500L;
        if (timeOfDay >= 12500L) {
            dusk += 24000L; // they came at night (by command): they stay until the next dusk
        }
        return Math.max(dusk, dayTime + 6000L);
    }

    /** Every second: the visitors whose day is over go back to Behemoon (warned a minute before). */
    private static void departures(ServerLevel overworld, EmissaryData data) {
        long dayTime = overworld.getDayTime();
        for (UUID owner : java.util.List.copyOf(data.arrived)) {
            if (data.departed.contains(owner)) {
                continue;
            }
            Long leave = data.leaves.get(owner);
            if (leave == null) { // came before v2.5.1
                data.leaves.put(owner, leaveTime(dayTime));
                data.setDirty();
                continue;
            }
            if (dayTime >= leave) {
                depart(overworld, data, owner);
            } else if (dayTime >= leave - 1200L && WARNED.add(owner)) {
                ServerPlayer player = overworld.getServer().getPlayerList().getPlayer(owner);
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("behemothmoon.emissary.leaving_soon").withStyle(s -> s.withColor(TURQUOISE).withItalic(true)));
                }
            }
        }
    }

    /** The beam opens on the visitors and they rise back to Behemoon; the gifts reach the player if they never came. */
    public static void depart(ServerLevel overworld, EmissaryData data, UUID owner) {
        data.departed.add(owner);
        data.leaves.remove(owner);
        WARNED.remove(owner);
        data.setDirty();
        BlockPos camp = data.camps.get(owner);
        if (camp != null && overworld.isLoaded(camp)) {
            boolean any = false;
            for (SelenianNpc npc : overworld.getEntitiesOfClass(SelenianNpc.class, new AABB(camp).inflate(40.0), n -> belongsTo(n, owner, camp))) {
                npc.setOwner(owner);
                npc.depart();
                any = true;
            }
            if (any) {
                Vec3 c = Vec3.atCenterOf(camp);
                for (ServerPlayer near : overworld.players()) {
                    if (near.distanceToSqr(c) < 160 * 160) {
                        near.sendSystemMessage(Component.translatable("behemothmoon.emissary.departing").withStyle(s -> s.withColor(TURQUOISE).withItalic(true)));
                    }
                }
            }
        }
        if (!data.gifted.contains(owner)) {
            data.gifted.add(owner);
            ServerPlayer player = overworld.getServer().getPlayerList().getPlayer(owner);
            if (player != null) {
                leaveGifts(player);
            } else {
                data.owed.add(owner);
            }
        }
    }

    private static boolean belongsTo(SelenianNpc npc, UUID owner, BlockPos camp) {
        return owner.equals(npc.owner()) || (npc.owner() == null && camp.equals(npc.camp()));
    }

    /**
     * Called by the visitors every second: if their visit is over (they left while their camp was not loaded), they
     * are simply gone. Returns true if this one was removed.
     */
    public static boolean visitOver(ServerLevel level, SelenianNpc npc) {
        if (npc.camp() == null || npc.isDeparting()) {
            return false;
        }
        EmissaryData data = EmissaryData.get(level.getServer().overworld());
        UUID owner = npc.owner();
        if (owner == null) { // came before v2.5.1: find whose camp this is
            for (var entry : data.camps.entrySet()) {
                if (entry.getValue().equals(npc.camp())) {
                    owner = entry.getKey();
                    npc.setOwner(owner);
                    break;
                }
            }
            if (owner == null) {
                return false;
            }
        }
        BlockPos current = data.camps.get(owner);
        if (data.departed.contains(owner) || (current != null && !current.equals(npc.camp()))) {
            npc.discard(); // gone home, or left over from an earlier visit
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ talking

    /** Right-click on the Emissary or an explorer: their dialogue screen. */
    public static void talk(ServerPlayer player, SelenianNpc npc) {
        int kind = npc instanceof SelenianEmissary ? 0 : 1;
        int variant = npc instanceof CrescentExplorer explorer ? explorer.variant() : 0;
        boolean hasBook = has(player, ModItems.CHRONICLES_OF_BEHEMOON.get());
        // v2.16.0: the Emissary no longer gives the Star of Passage (it is crafted): only the book matters here
        BMNetwork.openEmissary(player, npc.getId(), kind, variant, hasBook, true);
    }

    /** From the dialogue screen. action 0: receive the Chronicles of Behemoon. */
    public static void action(ServerPlayer player, int entityId, int action) {
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof SelenianEmissary emissary) || player.distanceToSqr(entity) > 10 * 10 || action != 0) {
            return;
        }
        boolean gave = giveGifts(player);
        EmissaryData data = EmissaryData.get(player.server.overworld());
        if (data.gifted.add(player.getUUID())) {
            data.setDirty();
        }
        if (gave) {
            emissary.greet();
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.2F);
            ModTriggers.award(player, "chronicles");
        }
        talk(player, emissary);
    }

    /**
     * The Chronicles of Behemoon, if the player does not have them. v2.16.0: the Emissary only gives the book - it
     * explains how to craft the Star of Passage (behemothmoon:selenian_heart, the former Selenian Heart), which he no
     * longer hands out, in person or carried by the light.
     */
    private static boolean giveGifts(ServerPlayer player) {
        if (!has(player, ModItems.CHRONICLES_OF_BEHEMOON.get())) {
            give(player, new ItemStack(ModItems.CHRONICLES_OF_BEHEMOON.get()));
            return true;
        }
        return false;
    }

    /** The Emissary went away before the player came to him: his gifts reach them anyway, carried by the light. */
    private static void leaveGifts(ServerPlayer player) {
        if (giveGifts(player)) {
            player.sendSystemMessage(Component.translatable("behemothmoon.emissary.gifts_left").withStyle(s -> s.withColor(TURQUOISE).withItalic(true)));
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.2F);
        }
    }

    private static boolean has(ServerPlayer player, Item item) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return true;
            }
        }
        return player.getOffhandItem().is(item);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ------------------------------------------------------------------ the almanac

    /**
     * The almanac's lines about the Emissary: how many valid Behemoth Moons are still needed before he comes (and how
     * tonight's is going), that he is coming, that he waits at his crater, or that he went back to Behemoon.
     */
    public static java.util.List<Component> almanacLines(ServerLevel overworld, ServerPlayer player) {
        java.util.List<Component> out = new java.util.ArrayList<>();
        if (!BMConfig.getB(BMConfig.EMISSARY_ENABLED)) {
            return out;
        }
        EmissaryData data = EmissaryData.get(overworld);
        UUID id = player.getUUID();
        int color = 0x1E7F78;
        if (data.departed.contains(id)) {
            out.add(Component.translatable("behemothmoon.almanac.emissary_gone").withStyle(s -> s.withColor(color)));
            return out;
        }
        if (data.arrived.contains(id)) {
            out.add(Component.translatable("behemothmoon.almanac.emissary_waits").withStyle(s -> s.withColor(color)));
            return out;
        }
        int needed = BMConfig.getI(BMConfig.EMISSARY_MOONS);
        int kills = BMConfig.getI(BMConfig.EMISSARY_KILLS);
        if (!counts(overworld.getServer(), id)) {
            out.add(Component.translatable("behemothmoon.almanac.emissary_master", needed).withStyle(s -> s.withColor(color)));
            return out;
        }
        int fought = Math.min(needed, data.foughtBy(id));
        if (fought >= needed) {
            out.add(Component.translatable(data.launched.containsKey(id) ? "behemothmoon.almanac.emissary_falling" : "behemothmoon.almanac.emissary_soon")
                    .withStyle(s -> s.withColor(color)));
            return out;
        }
        out.add(Component.translatable("behemothmoon.almanac.moons_left", needed - fought).withStyle(s -> s.withColor(color).withBold(true)));
        out.add(Component.translatable("behemothmoon.almanac.moons_rule", kills, fought, needed).withStyle(s -> s.withColor(0x6F7F78)));
        if (MoonTracker.isBehemothActive(overworld)) {
            BehemothSavedData moon = BehemothSavedData.get(overworld);
            int slain = moon.killSerial == moon.moonSerial ? moon.killsOf(id) : 0;
            out.add(Component.translatable(slain >= kills ? "behemothmoon.almanac.moon_valid" : "behemothmoon.almanac.moon_progress", Math.min(slain, kills), kills)
                    .withStyle(s -> s.withColor(slain >= kills ? 0x1FA89C : 0x8A6416)));
        }
        return out;
    }
}
