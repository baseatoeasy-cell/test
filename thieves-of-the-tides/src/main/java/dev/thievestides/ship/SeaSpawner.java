package dev.thievestides.ship;

import dev.thievestides.Grudge;
import dev.thievestides.PirateRaids;
import dev.thievestides.PiratesConfig;
import dev.thievestides.ThievesTides;
import dev.thievestides.TradeBook;
import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Puts ships on the sea around players: merchants, Navy patrols and pirates (who leave you alone at a distance
 * until you hurt one of them), and builds the crews. Also lets the grudge fade day after day.
 */
public final class SeaSpawner {
    private static final String DECAY_DAY = "TidesDecayDay";

    private SeaSpawner() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 400 != 37) return;
        long day = level.getDayTime() / 24000L;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            decay(player, day);
            if (!PiratesConfig.SHIPS_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL) continue;
            tryAmbient(level, player, day);
        }
    }

    private static void decay(ServerPlayer player, long day) {
        CompoundTag data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        long last = data.getLong(DECAY_DAY);
        if (last == 0 || last > day) {
            data.putLong(DECAY_DAY, Math.max(1, day));
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            return;
        }
        if (day > last) {
            data.putLong(DECAY_DAY, day);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            for (long d = last; d < day && d < last + 10; d++) {
                Grudge.dailyDecay(player);
                dev.thievestides.Standing.daily(player);
                dev.thievestides.PirateStanding.daily(player);
            }
        }
    }

    private static void tryAmbient(ServerLevel level, ServerPlayer player, long day) {
        RandomSource random = player.getRandom();
        if (random.nextDouble() >= PiratesConfig.SHIP_CHANCE.get()) return;
        if (!level.getBiome(player.blockPosition()).is(BiomeTags.IS_OCEAN) && !PirateRaids.nearCoast(level, player.blockPosition())) return;
        if (level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(200)).size() >= PiratesConfig.MAX_SHIPS.get()) return;
        int roll = random.nextInt(100);
        ShipClass cls;
        if (roll < 30) cls = ShipClass.MERCHANT_SHIP;
        else if (roll < 46) cls = ShipClass.NAVY_FRIGATE;
        else if (roll < 50) cls = ShipClass.NAVY_MAN_OF_WAR;
        else if (roll < 76) cls = ShipClass.PIRATE_SLOOP;
        else if (roll < 90) cls = ShipClass.PIRATE_BRIG;
        else if (roll < 98) cls = day >= 8 ? ShipClass.PIRATE_FRIGATE : ShipClass.PIRATE_BRIG;
        else cls = day >= 20 ? ShipClass.PIRATE_MAN_OF_WAR : ShipClass.PIRATE_SLOOP;
        BlockPos spot = findWater(level, player, cls, 120, 180);
        if (spot != null) spawnShip(level, cls, spot.getX(), spot.getZ(), player);
    }

    // ------------------------------------------------------------------ spawning

    @Nullable
    private static BlockPos findWater(ServerLevel level, Player player, ShipClass cls, int min, int max) {
        RandomSource random = player.getRandom();
        for (int i = 0; i < 30; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            int d = min + random.nextInt(Math.max(1, max - min));
            int x = player.getBlockX() + (int) (Math.cos(a) * d);
            int z = player.getBlockZ() + (int) (Math.sin(a) * d);
            if (canSail(level, cls, x, z)) return new BlockPos(x, level.getSeaLevel(), z);
        }
        return null;
    }

    public static boolean canSail(ServerLevel level, ShipClass cls, int x, int z) {
        int sea = level.getSeaLevel();
        int depth = ShipDesign.get(cls).draft + 1;          // (3 or 4 for the usual ships, 11 for the Lord's)
        int r = cls.length / 2 + 2;
        for (int dx = -r; dx <= r; dx += 3) {
            for (int dz = -r; dz <= r; dz += 3) {
                BlockPos top = new BlockPos(x + dx, sea - 1, z + dz);
                if (!level.hasChunkAt(top)) return false;
                for (int k = 0; k < depth; k++) {
                    if (!level.getFluidState(top.below(k)).is(FluidTags.WATER)) return false;
                }
                if (!level.getBlockState(top.above()).getCollisionShape(level, top.above()).isEmpty()) return false;
            }
        }
        return true;
    }

    /** A ship with her usual crew, as close as possible to (x, z). */
    @Nullable
    public static ShipEntity spawnShip(ServerLevel level, ShipClass cls, int x, int z, @Nullable Player facing) {
        return spawnWithCrew(level, cls, x, z, facing, usualCrew(cls, level.random));
    }

    @Nullable
    public static ShipEntity spawnWithCrew(ServerLevel level, ShipClass cls, int x, int z, @Nullable Player facing, List<EntityType<? extends Mob>> crew) {
        BlockPos spot = null;
        if (canSail(level, cls, x, z)) {
            spot = new BlockPos(x, 0, z);
        } else {
            for (int i = 0; i < 40 && spot == null; i++) {
                int r = 8 + i * 2;
                double a = level.random.nextDouble() * Math.PI * 2;
                int px = x + (int) (Math.cos(a) * r), pz = z + (int) (Math.sin(a) * r);
                if (canSail(level, cls, px, pz)) spot = new BlockPos(px, 0, pz);
            }
        }
        if (spot == null) return null;
        ShipEntity ship = ThievesTides.ship(cls).create(level);
        if (ship == null) return null;
        float yaw = facing != null
                ? (float) Math.toDegrees(Math.atan2(facing.getZ() - spot.getZ(), facing.getX() - spot.getX())) - 90.0F + (level.random.nextFloat() - 0.5F) * 60.0F
                : level.random.nextFloat() * 360.0F;
        ship.moveTo(spot.getX() + 0.5, level.getSeaLevel(), spot.getZ() + 0.5, yaw, 0.0F);
        ship.init();
        level.addFreshEntity(ship);
        embark(level, ship, crew);
        return ship;
    }

    /** /tides sealord ship: his flagship, out on deep water ahead of the player (never met by chance). She stays
     *  until she is sunk or taken: she never sails off on her own. */
    @Nullable
    public static ShipEntity spawnLordsShip(ServerLevel level, ServerPlayer player) {
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        double h = Math.max(0.01, Math.sqrt(look.x * look.x + look.z * look.z));
        ShipEntity ship = null;
        for (int d = 80; d <= 160 && ship == null; d += 20) {
            int x = player.getBlockX() + (int) (look.x / h * d), z = player.getBlockZ() + (int) (look.z / h * d);
            if (canSail(level, ShipClass.SEA_LORD_SHIP, x, z)) ship = spawnShip(level, ShipClass.SEA_LORD_SHIP, x, z, player);
        }
        if (ship == null) {
            BlockPos spot = findWater(level, player, ShipClass.SEA_LORD_SHIP, 70, 180);
            if (spot != null) ship = spawnShip(level, ShipClass.SEA_LORD_SHIP, spot.getX(), spot.getZ(), player);
        }
        if (ship != null) ship.setPersistent();
        return ship;
    }

    /** The Lord's hunt: his flagship 55 to 95 blocks before the player's eyes (else anywhere on open water around). */
    @Nullable
    public static ShipEntity spawnLordsShipNear(ServerLevel level, ServerPlayer player) {
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        double h = Math.max(0.01, Math.sqrt(look.x * look.x + look.z * look.z));
        ShipEntity ship = null;
        for (int d = 55; d <= 95 && ship == null; d += 10) {
            for (int side = 0; side < 3 && ship == null; side++) {
                double a = Math.atan2(look.z / h, look.x / h) + (side == 0 ? 0 : side == 1 ? 0.5 : -0.5);
                int x = player.getBlockX() + (int) (Math.cos(a) * d), z = player.getBlockZ() + (int) (Math.sin(a) * d);
                if (canSail(level, ShipClass.SEA_LORD_SHIP, x, z)) ship = spawnShip(level, ShipClass.SEA_LORD_SHIP, x, z, player);
            }
        }
        if (ship == null) {
            BlockPos spot = findWater(level, player, ShipClass.SEA_LORD_SHIP, 55, 140);
            if (spot != null) ship = spawnShip(level, ShipClass.SEA_LORD_SHIP, spot.getX(), spot.getZ(), player);
        }
        if (ship != null) ship.setPersistent();
        return ship;
    }

    /** The flagship and her crew exactly here, water or not (the CI's pictures, on a flat world). */
    public static ShipEntity placeLordsShip(ServerLevel level, double x, double y, double z, float yaw) {
        ShipEntity ship = ThievesTides.ship(ShipClass.SEA_LORD_SHIP).create(level);
        ship.moveTo(x, y, z, yaw, 0.0F);
        ship.init();
        ship.setPersistent();
        level.addFreshEntity(ship);
        embark(level, ship, usualCrew(ShipClass.SEA_LORD_SHIP, level.random));
        return ship;
    }

    /** The pirates sent after a player: at sea a fighting ship, on the coast a ship that lands the party. */
    @Nullable
    public static ShipEntity spawnHunter(ServerLevel level, ServerPlayer player, ShipClass cls, PirateRaids.Party party, boolean raid) {
        BlockPos spot = findWater(level, player, cls, 96, 150);
        if (spot == null && cls != ShipClass.PIRATE_SLOOP) {
            cls = ShipClass.PIRATE_BRIG;
            spot = findWater(level, player, cls, 80, 150);
        }
        if (spot == null) return null;
        List<EntityType<? extends Mob>> crew = new ArrayList<>();
        if (raid) crew.add(ThievesTides.PIRATE.get());      // stays at the wheel while the others land
        crew.addAll(party.types());
        ShipEntity ship = spawnWithCrew(level, cls, spot.getX(), spot.getZ(), player, crew);
        if (ship == null) return null;
        ship.setRaid(raid);
        ship.setHunting(player.getUUID());
        return ship;
    }

    private static List<EntityType<? extends Mob>> usualCrew(ShipClass cls, RandomSource random) {
        List<EntityType<? extends Mob>> crew = new ArrayList<>();
        switch (cls) {
            case PIRATE_SLOOP -> add(crew, ThievesTides.PIRATE.get(), 1, ThievesTides.PIRATE_GUNNER.get(), 2, ThievesTides.PIRATE.get(), 2);
            case PIRATE_BRIG -> add(crew, random.nextFloat() < 0.4F ? ThievesTides.PIRATE_CAPTAIN.get() : ThievesTides.PIRATE.get(), 1,
                    ThievesTides.PIRATE_GUNNER.get(), 3, ThievesTides.PIRATE.get(), 4);
            case PIRATE_FRIGATE -> add(crew, ThievesTides.PIRATE_CAPTAIN.get(), 1, ThievesTides.PIRATE_GUNNER.get(), 5, ThievesTides.PIRATE.get(), 6);
            case PIRATE_MAN_OF_WAR -> add(crew, ThievesTides.GRAND_CORSAIR.get(), 1, ThievesTides.PIRATE_CAPTAIN.get(), 2,
                    ThievesTides.PIRATE_GUNNER.get(), 8, ThievesTides.PIRATE.get(), 8);
            case MERCHANT_SHIP -> add(crew, ThievesTides.MERCHANT.get(), 4);
            case NAVY_FRIGATE -> add(crew, ThievesTides.NAVY_OFFICER.get(), 1, ThievesTides.MARINE.get(), 5, ThievesTides.NAVY_SWORDSMAN.get(), 4);
            case NAVY_MAN_OF_WAR -> add(crew, ThievesTides.NAVY_COMMANDER.get(), 1, ThievesTides.NAVY_OFFICER.get(), 1,
                    ThievesTides.MARINE.get(), 8, ThievesTides.NAVY_SWORDSMAN.get(), 6);
            // the Lord at his wheel, his two Grand Corsairs, his captains, gunners and a deck full of pirates
            case SEA_LORD_SHIP -> add(crew, ThievesTides.SEA_LORD.get(), 1, ThievesTides.GRAND_CORSAIR.get(), 4, ThievesTides.PIRATE_CAPTAIN.get(), 6,
                    ThievesTides.PIRATE_GUNNER.get(), 10, ThievesTides.PIRATE.get(), 20);
        }
        return crew;
    }

    @SuppressWarnings("unchecked")
    private static void add(List<EntityType<? extends Mob>> crew, Object... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            for (int k = 0; k < (Integer) pairs[i + 1]; k++) crew.add((EntityType<? extends Mob>) pairs[i]);
        }
    }

    private static void embark(ServerLevel level, ShipEntity ship, List<EntityType<? extends Mob>> crew) {
        List<String> trades = TradeBook.categories();
        int merchant = level.random.nextInt(Math.max(1, trades.size()));
        // The first to board takes the wheel: the most dangerous of the crew (captain, Grand Corsair, commander).
        crew = new ArrayList<>(crew);
        crew.sort((a, b) -> Integer.compare(ShipEntity.rank(b), ShipEntity.rank(a)));
        for (EntityType<? extends Mob> type : crew) {
            Mob mob = type.create(level);
            if (mob == null) continue;
            mob.moveTo(ship.getX(), ship.getY() + 2, ship.getZ(), ship.getYRot(), 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(ship.blockPosition()), MobSpawnType.EVENT, null, null);
            mob.addTag(ShipEntity.CREW_TAG);
            if (mob instanceof PirateEntity pirate) pirate.setMothership(ship.getUUID());
            if (mob instanceof MerchantEntity trader && !trades.isEmpty()) trader.setSpeciality(trades.get(merchant++ % trades.size()));
            level.addFreshEntity(mob);
            mob.startRiding(ship, true);
        }
    }
}
