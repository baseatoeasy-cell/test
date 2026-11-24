package dev.thievestides.fort;

import dev.thievestides.Grudge;
import dev.thievestides.PirateRaids;
import dev.thievestides.PiratesConfig;
import dev.thievestides.Standing;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.ship.SeaSpawner;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Raids on a Navy fort: the land party marches up from the land side, the ships lay siege from the sea (the guns first,
 * then a stretch of wall until it gives), then run in and board through the breach. Three endgame raids ("bonus") open
 * after the threat 10 raid: whole fleets. The spoils wait at the officer.
 */
public final class FortRaids {
    /** The endgame raids: ships and the pirates already ashore. */
    public record Bonus(ShipClass[] ships, int ground, int corsairs, int captains) {}

    public static final Bonus[] BONUS = {
            null,
            new Bonus(new ShipClass[]{ShipClass.PIRATE_BRIG, ShipClass.PIRATE_FRIGATE}, 20, 0, 2),
            new Bonus(new ShipClass[]{ShipClass.PIRATE_FRIGATE, ShipClass.PIRATE_BRIG, ShipClass.PIRATE_BRIG, ShipClass.PIRATE_SLOOP}, 40, 1, 3),
            new Bonus(new ShipClass[]{ShipClass.PIRATE_MAN_OF_WAR, ShipClass.PIRATE_MAN_OF_WAR, ShipClass.PIRATE_BRIG, ShipClass.PIRATE_BRIG,
                    ShipClass.PIRATE_BRIG, ShipClass.PIRATE_SLOOP, ShipClass.PIRATE_SLOOP}, 50, 2, 4),
    };

    private FortRaids() {}

    // ------------------------------------------------------------------ where things are

    /** The guns of the fort as built (world positions of the muzzles). */
    static List<BlockPos> guns(FortData.Fort f) {
        List<BlockPos> out = new ArrayList<>();
        Rotation rot = f.rotation();
        for (Map.Entry<Long, BlockState> e : Forts.standing(f).entrySet()) {
            BlockState st = e.getValue();
            if (st.is(ThievesTides.CANNON.get()) && st.getValue(PirateCannonBlock.PART) == BedPart.HEAD) {
                out.add(FortPlans.world(f.base, rot, BlockPos.of(e.getKey())));
            }
        }
        return out;
    }

    /** Stretches of the sea front to breach: the first wall met coming from the sea, at a man's height, one block in. */
    static List<BlockPos> breaches(FortData.Fort f) {
        Map<Long, BlockState> full = FortPlans.full(Forts.built(f));
        FortPlans.Plan plan = FortPlans.get(Forts.built(f));
        List<BlockPos> out = new ArrayList<>();
        for (int x : new int[]{-3, 3, -9, 8, -14, 13, 0, -6, 6}) {
            for (int z = plan.minZ - 1; z <= 2; z++) {
                BlockState st = full.get(BlockPos.asLong(x, 2, z));
                if (st != null && !st.isAir() && !st.is(ThievesTides.CANNON.get())) {
                    out.add(FortPlans.world(f.base, f.rotation(), new BlockPos(x, 2, z + 1)));
                    break;
                }
            }
        }
        if (out.isEmpty()) out.add(FortPlans.world(f.base, f.rotation(), new BlockPos(0, 2, plan.minZ + 1)));
        return out;
    }

    // ------------------------------------------------------------------ starting a raid

    /** A raid of the schedule: part of the party by sea from the third raid on, the rest from the land side. */
    static void start(ServerLevel level, FortData data, FortData.Fort f, ServerPlayer warden) {
        List<EntityType<? extends PirateEntity>> types = PirateRaids.partyFor(Forts.raidPoints(f)).types();
        f.raidShips.clear();
        if (f.threat >= 3 && types.size() >= 4) {
            int half = types.size() / 2;
            List<EntityType<? extends Mob>> crew = new ArrayList<>(types.subList(types.size() - half, types.size()));
            ShipEntity ship = siegeShip(level, f, ShipClass.hunter(Math.min(5, (f.threat + 1) / 2)), crew, 0, 1);
            if (ship != null) {
                types = new ArrayList<>(types.subList(0, types.size() - half));
                Forts.tell(level, f, "message.thieves_tides.fort.ship", ChatFormatting.DARK_RED, ship.shipName());
            }
        }
        f.bonusActive = 0;
        land(level, f, new ArrayList<>(types));
        begin(level, data, f);
        Forts.tell(level, f, "message.thieves_tides.fort.raid", ChatFormatting.DARK_RED, f.threat);
    }

    /** An endgame raid, called at the desk. */
    public static void startBonus(ServerLevel level, FortData data, FortData.Fort f, int n) {
        Bonus b = BONUS[n];
        f.raidShips.clear();
        for (int i = 0; i < b.ships().length; i++) {
            ShipClass cls = b.ships()[i];
            ShipEntity ship = siegeShip(level, f, cls, null, i, b.ships().length);
            if (ship != null) Forts.tell(level, f, "message.thieves_tides.fort.ship", ChatFormatting.DARK_RED, ship.shipName());
        }
        List<EntityType<? extends PirateEntity>> ground = new ArrayList<>();
        for (int i = 0; i < b.corsairs(); i++) ground.add(ThievesTides.GRAND_CORSAIR.get());
        for (int i = 0; i < b.captains(); i++) ground.add(ThievesTides.PIRATE_CAPTAIN.get());
        while (ground.size() < b.ground()) ground.add(ground.size() % 3 == 0 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get());
        f.bonusActive = n;
        land(level, f, ground);
        begin(level, data, f);
        Forts.tell(level, f, "message.thieves_tides.fort.bonus.start", ChatFormatting.DARK_RED, Component.translatable("fort.thieves_tides.bonus." + n));
        level.playSound(null, f.center(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    private static void begin(ServerLevel level, FortData data, FortData.Fort f) {
        f.raid = true;
        f.raidStart = level.getGameTime();
        data.setDirty();
        level.playSound(null, f.center(), ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 3.0F, 0.9F);
    }

    /** A ship laying siege to the fort from the sea, with this crew (null: her usual crew). */
    private static ShipEntity siegeShip(ServerLevel level, FortData.Fort f, ShipClass cls, List<EntityType<? extends Mob>> crew, int i, int of) {
        int r = Forts.radius(f);
        int side = of <= 1 ? 0 : (i - (of - 1) / 2) * 28;
        List<EntityType<? extends Mob>> people = new ArrayList<>();
        people.add(ThievesTides.PIRATE.get());                 // stays at the wheel while the others board
        if (crew != null) people.addAll(crew);
        // off the sea front first; if the sea is not there (a shore of ice, a bay too small), further and wider round
        ShipEntity ship = null;
        int[][] tries = {{side, r + 70 + (i % 2) * 18}, {side + 30, r + 90}, {side - 30, r + 90}, {side, r + 120}, {side + 60, r + 60},
                {side - 60, r + 60}, {side + 90, r + 30}, {side - 90, r + 30}, {side, r + 150}};
        for (int[] t : tries) {
            BlockPos sea = FortPlans.world(f.base, f.rotation(), new BlockPos(t[0], 0, -t[1]));
            ship = crew != null ? SeaSpawner.spawnWithCrew(level, cls, sea.getX(), sea.getZ(), null, people)
                    : SeaSpawner.spawnShip(level, cls, sea.getX(), sea.getZ(), null);
            if (ship != null) break;
        }
        if (ship == null) return null;
        List<BlockPos> breaches = breaches(f);
        int min = f.bonusActive > 0 || crew == null ? 20 * 120 : 20 * (75 + Math.min(10, f.threat) * 8);
        ship.setSiege(Forts.officerPost(f), breaches.get(i % breaches.size()), guns(f), min, min + 20 * 120);
        f.raidShips.add(ship.getUUID());
        return ship;
    }

    /** The land party comes up from the land side (the plan's south); beyond the config's cap, in waves. */
    private static void land(ServerLevel level, FortData.Fort f, List<EntityType<? extends PirateEntity>> types) {
        int cap = PiratesConfig.FORT_RAID_MAX_ASHORE.get();
        f.reserve = 0;
        if (types.size() > cap) {
            f.reserve = types.size() - cap;
            types = types.subList(0, cap);
        }
        BlockPos landing = landing(level, f);
        for (EntityType<? extends PirateEntity> type : types) spawnRaider(level, f, type, landing);
    }

    private static BlockPos landing(ServerLevel level, FortData.Fort f) {
        int r = Forts.radius(f);
        BlockPos land = FortPlans.world(f.base, f.rotation(), new BlockPos(0, 0, r + 12));
        BlockPos landing = PirateRaids.standableNear(level, land, level.random, 8);
        if (landing == null) landing = PirateRaids.findLanding(level, f.center(), level.random);
        return landing == null ? land.above() : landing;
    }

    private static void spawnRaider(ServerLevel level, FortData.Fort f, EntityType<? extends PirateEntity> type, BlockPos landing) {
        PirateEntity pirate = type.create(level);
        if (pirate == null) return;
        BlockPos spot = PirateRaids.spotNear(level, landing, level.random);
        pirate.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
        pirate.startRaid(Forts.officerPost(f), landing);
        level.addFreshEntity(pirate);
    }

    // ------------------------------------------------------------------ during the raid

    /** @return true when the raid is over (every raider dead or the time out), false while it goes on */
    static boolean over(ServerLevel level, FortData.Fort f) {
        long t = level.getGameTime() - f.raidStart;
        List<PirateEntity> ashore = level.getEntitiesOfClass(PirateEntity.class, Forts.box(f, 64), p -> p.isAlive() && p.isRaider() && !p.isPassenger());
        int cap = PiratesConfig.FORT_RAID_MAX_ASHORE.get();
        if (f.reserve > 0 && ashore.size() < cap / 2) {
            // the next wave
            BlockPos landing = landing(level, f);
            int n = Math.min(f.reserve, cap - ashore.size());
            for (int i = 0; i < n; i++) spawnRaider(level, f, i % 3 == 0 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get(), landing);
            f.reserve -= n;
            return false;
        }
        boolean sieging = false;
        for (UUID id : f.raidShips) {
            if (level.getEntity(id) instanceof ShipEntity s && s.isSieging()) sieging = true;
        }
        long limit = 20L * 60 * (f.bonusActive > 0 ? 25 : 14);
        return (t > 600 && ashore.isEmpty() && !sieging && f.reserve == 0) || t > limit;
    }

    /** The raid is over: its ships go down at once, whoever is aboard. */
    static void sinkShips(ServerLevel level, FortData.Fort f) {
        for (UUID id : f.raidShips) {
            if (level.getEntity(id) instanceof ShipEntity s) s.sinkNow();
        }
        f.raidShips.clear();
        f.reserve = 0;
    }

    /** Repelled: the defenders' spoils wait at the officer; an endgame raid won opens the next one. */
    static void reward(ServerLevel level, FortData.Fort f, int threatBefore) {
        String tier;
        int bonus = f.bonusActive;
        if (bonus > 0) {
            tier = "bonus" + bonus;
            f.bonusWon = Math.max(f.bonusWon, bonus);
            f.bonusOpen = Math.max(f.bonusOpen, Math.min(BONUS.length - 1, bonus + 1));
        } else {
            tier = threatBefore <= 2 ? "small" : threatBefore <= 4 ? "medium" : threatBefore <= 7 ? "large" : "huge";
            if (threatBefore >= Forts.MAX_THREAT) f.bonusOpen = Math.max(f.bonusOpen, 1);
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(f.center().getCenter()) > 96 * 96 || p.isSpectator()) continue;
            f.rewards.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(tier);
            p.sendSystemMessage(Component.translatable("message.thieves_tides.fort.reward_waiting").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            if (bonus > 0) Grudge.award(p, "fort_bonus_" + bonus);
        }
        if (bonus > 0) {
            Forts.tell(level, f, "message.thieves_tides.fort.bonus.won", ChatFormatting.GOLD, Component.translatable("fort.thieves_tides.bonus." + bonus));
            if (f.bonusOpen > bonus) {
                Forts.tell(level, f, "message.thieves_tides.fort.bonus.open", ChatFormatting.AQUA,
                        Component.translatable("fort.thieves_tides.bonus." + f.bonusOpen));
            }
        } else if (threatBefore >= Forts.MAX_THREAT && f.bonusWon == 0) {
            Forts.tell(level, f, "message.thieves_tides.fort.bonus.open", ChatFormatting.AQUA, Component.translatable("fort.thieves_tides.bonus.1"));
        }
        f.bonusActive = 0;
    }

    /** At the officer: the spoils of every raid this player helped repel since he last came. */
    static void claim(ServerPlayer player, FortData.Fort f) {
        List<String> owed = f.rewards.remove(player.getUUID());
        if (owed == null || owed.isEmpty()) return;
        ServerLevel level = player.serverLevel();
        int doubloons = 0;
        for (String tier : owed) {
            int rolls = 1;
            String table = tier;
            if (tier.equals("retake")) {
                rolls = 2;
                table = "large";
                doubloons += 32;
            } else if (tier.startsWith("bonus")) {
                int n = Math.max(1, tier.charAt(5) - '0');
                rolls = n + 1;
                table = "huge";
                doubloons += 24 * n;
                Standing.add(player, 10 * n);
            }
            for (int i = 0; i < rolls; i++) {
                var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, player.position())
                        .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
                for (ItemStack stack : level.getServer().getLootData().getLootTable(ThievesTides.id("chests/" + table + "/pirate_hoard")).getRandomItems(params)) {
                    give(player, stack);
                }
            }
        }
        while (doubloons > 0) {
            int n = Math.min(64, doubloons);
            give(player, new ItemStack(ThievesTides.DOUBLOON.get(), n));
            doubloons -= n;
        }
        player.sendSystemMessage(Component.translatable("message.thieves_tides.fort.reward_given", owed.size()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        FortData.get(level).setDirty();
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
