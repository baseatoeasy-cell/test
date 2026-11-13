package dev.thievestides.ship;

import dev.thievestides.Grudge;
import dev.thievestides.PirateRaids;
import dev.thievestides.PiratesConfig;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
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
 * until you hurt one of them). Once the pirates hold a grudge, they send hunters after you; the bigger the
 * grudge, the bigger the ship.
 */
public final class SeaSpawner {
    private static final String LAST_HUNT = "TidesLastHunt";
    private static final String DECAY_DAY = "TidesDecayDay";

    private SeaSpawner() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        long time = level.getGameTime();
        if (time % 400 != 37) return;
        long day = level.getDayTime() / 24000L;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            decay(player, day);
            if (!PiratesConfig.SHIPS_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL) continue;
            if (!player.isCreative()) tryHunter(level, player, time);
            tryAmbient(level, player);
        }
    }

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void decay(ServerPlayer player, long day) {
        CompoundTag data = data(player);
        long last = data.getLong(DECAY_DAY);
        if (last == 0 || last > day) {
            data.putLong(DECAY_DAY, Math.max(1, day));
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            return;
        }
        if (day > last) {
            data.putLong(DECAY_DAY, day);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            for (long d = last; d < day && d < last + 10; d++) Grudge.dailyDecay(player);
        }
    }

    private static boolean nearSea(ServerLevel level, ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        int sea = level.getSeaLevel();
        if (pos.getY() < sea - 8 || pos.getY() > sea + 30) return false;
        return level.getBiome(pos).is(BiomeTags.IS_OCEAN) || PirateRaids.nearCoast(level, pos);
    }

    private static int shipsAround(ServerLevel level, Player player, double radius) {
        return level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(radius)).size();
    }

    // ------------------------------------------------------------------ ambient traffic

    private static void tryAmbient(ServerLevel level, ServerPlayer player) {
        RandomSource random = player.getRandom();
        if (random.nextDouble() >= PiratesConfig.SHIP_CHANCE.get()) return;
        if (!level.getBiome(player.blockPosition()).is(BiomeTags.IS_OCEAN) && !PirateRaids.nearCoast(level, player.blockPosition())) return;
        if (shipsAround(level, player, 192) >= PiratesConfig.MAX_SHIPS.get()) return;
        long day = level.getDayTime() / 24000L;
        int roll = random.nextInt(100);
        ShipClass cls;
        if (roll < 34) cls = ShipClass.MERCHANT_SHIP;
        else if (roll < 54) cls = ShipClass.NAVY_FRIGATE;
        else if (roll < 80) cls = ShipClass.PIRATE_SLOOP;
        else if (roll < 92) cls = ShipClass.PIRATE_BRIG;
        else if (roll < 98) cls = day >= 10 ? ShipClass.PIRATE_FRIGATE : ShipClass.PIRATE_BRIG;
        else cls = day >= 25 ? ShipClass.PIRATE_MAN_OF_WAR : ShipClass.PIRATE_SLOOP;
        spawnAround(level, player, cls, 110, 170);
    }

    // ------------------------------------------------------------------ hunters

    private static void tryHunter(ServerLevel level, ServerPlayer player, long time) {
        int grudge = Grudge.level(player);
        if (grudge <= 0) return;
        CompoundTag data = data(player);
        int[] cooldownMinutes = {0, 20, 15, 12, 9};
        long cooldown = (long) (cooldownMinutes[grudge] * PiratesConfig.HUNT_COOLDOWN_SCALE.get() * 1200L);
        if (time - data.getLong(LAST_HUNT) < cooldown) return;
        if (player.getRandom().nextFloat() >= 0.25F) return;
        if (!nearSea(level, player)) return;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(220))) {
            if (ship.cls.isPirate() && ship.isHunting(player)) return; // already one on the way
        }
        ShipClass cls = pickHunter(grudge, player.getRandom());
        ShipEntity ship = spawnAround(level, player, cls, 90, 140);
        if (ship == null) {
            // No open water in reach: the crew comes ashore instead.
            if (PirateRaids.startRaid(level, player, false)) {
                data.putLong(LAST_HUNT, time);
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            }
            return;
        }
        ship.setHunting(player.getUUID());
        data.putLong(LAST_HUNT, time);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.hunter", Component.translatable("entity.thieves_tides." + cls.id))
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        player.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 1.0F, 0.75F);
    }

    /** Mostly the biggest ship the grudge allows, sometimes a smaller one. */
    private static ShipClass pickHunter(int grudge, RandomSource random) {
        List<ShipClass> allowed = new ArrayList<>();
        for (ShipClass c : ShipClass.values()) if (c.isPirate() && c.huntLevel <= grudge) allowed.add(c);
        int index = allowed.size() - 1;
        if (index > 0 && random.nextFloat() < 0.35F) index -= 1 + random.nextInt(index);
        return allowed.get(index);
    }

    // ------------------------------------------------------------------ spawning

    @Nullable
    private static ShipEntity spawnAround(ServerLevel level, ServerPlayer player, ShipClass cls, int min, int max) {
        RandomSource random = player.getRandom();
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            int d = min + random.nextInt(Math.max(1, max - min));
            int x = player.getBlockX() + (int) (Math.cos(a) * d);
            int z = player.getBlockZ() + (int) (Math.sin(a) * d);
            if (canSail(level, cls, x, z)) {
                ShipEntity ship = create(level, cls, x, z, player);
                if (ship != null) return ship;
            }
        }
        return null;
    }

    /** Spawns a ship as close as possible to (x, z). */
    @Nullable
    public static ShipEntity spawnShip(ServerLevel level, ShipClass cls, int x, int z, @Nullable Player facing) {
        if (canSail(level, cls, x, z)) return create(level, cls, x, z, facing);
        RandomSource random = level.random;
        for (int i = 0; i < 40; i++) {
            int r = 8 + i * 2;
            double a = random.nextDouble() * Math.PI * 2;
            int px = x + (int) (Math.cos(a) * r), pz = z + (int) (Math.sin(a) * r);
            if (canSail(level, cls, px, pz)) return create(level, cls, px, pz, facing);
        }
        return null;
    }

    public static boolean canSail(ServerLevel level, ShipClass cls, int x, int z) {
        int sea = level.getSeaLevel();
        int depth = cls.depth >= 5 ? 3 : 2;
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

    @Nullable
    private static ShipEntity create(ServerLevel level, ShipClass cls, int x, int z, @Nullable Player facing) {
        ShipEntity ship = ThievesTides.ship(cls).create(level);
        if (ship == null) return null;
        float yaw = facing != null
                ? (float) Math.toDegrees(Math.atan2(facing.getZ() - z, facing.getX() - x)) - 90.0F + (level.random.nextFloat() - 0.5F) * 60.0F
                : level.random.nextFloat() * 360.0F;
        ship.moveTo(x + 0.5, level.getSeaLevel(), z + 0.5, yaw, 0.0F);
        ship.init();
        level.addFreshEntity(ship);
        spawnCrew(level, ship);
        return ship;
    }

    private static void spawnCrew(ServerLevel level, ShipEntity ship) {
        List<EntityType<? extends Mob>> crew = new ArrayList<>();
        switch (ship.cls) {
            case PIRATE_SLOOP -> add(crew, 0, 3, 1, 0);
            case PIRATE_BRIG -> add(crew, 1, 4, 2, 0);
            case PIRATE_FRIGATE -> add(crew, 1, 3, 2, 2);
            case PIRATE_MAN_OF_WAR -> add(crew, 1, 3, 3, 4);
            case MERCHANT_SHIP -> {
                for (int i = 0; i < 3; i++) crew.add(ThievesTides.MERCHANT_SAILOR.get());
            }
            case NAVY_FRIGATE -> {
                crew.add(ThievesTides.NAVY_OFFICER.get());
                for (int i = 0; i < 5; i++) crew.add(ThievesTides.MARINE.get());
            }
        }
        for (EntityType<? extends Mob> type : crew) {
            Mob mob = type.create(level);
            if (mob == null) continue;
            mob.moveTo(ship.getX(), ship.getY() + 2, ship.getZ(), ship.getYRot(), 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(ship.blockPosition()), MobSpawnType.EVENT, null, null);
            if (mob instanceof PirateEntity pirate) pirate.setMothership(ship.getUUID());
            level.addFreshEntity(mob);
            mob.startRiding(ship, true);
        }
    }

    /** Captain first so he takes the quarterdeck seat. */
    private static void add(List<EntityType<? extends Mob>> crew, int captains, int sailors, int gunners, int corsairs) {
        for (int i = 0; i < captains; i++) crew.add(ThievesTides.PIRATE_CAPTAIN.get());
        for (int i = 0; i < corsairs; i++) crew.add(ThievesTides.CORSAIR.get());
        for (int i = 0; i < gunners; i++) crew.add(ThievesTides.PIRATE_GUNNER.get());
        for (int i = 0; i < sailors; i++) crew.add(ThievesTides.PIRATE.get());
    }
}
