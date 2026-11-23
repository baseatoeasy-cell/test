package dev.thievestides.fort;

import dev.thievestides.Grudge;
import dev.thievestides.NavyDesk;
import dev.thievestides.PirateRaids;
import dev.thievestides.PiratesConfig;
import dev.thievestides.Standing;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.net.TidesNetwork;
import dev.thievestides.ship.SeaSpawner;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Living Navy forts. A player takes charge of one at the officer's desk; from then on the pirates raid it on a fixed
 * schedule, each raid repelled making the next one harder. Between raids he buys upgrades at the desk (battlements,
 * guns, garrison) and repairs. If the officer falls during a raid, the fort falls: pirate flag, pirate garrison, until
 * it is taken back.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Forts {
    public static final String FORT_KEY = "TidesFort";
    public static final String GUARD_TAG = "thieves_tides_fort_guard";
    public static final String PIRATE_TAG = "thieves_tides_fort_pirate";
    public static final int MAX_THREAT = 10, MAX_LEVEL = 3;
    public static final int[] WALL_COST = {24, 48, 96}, GUN_COST = {20, 40, 80}, GARRISON_COST = {16, 32, 64};
    private static final int REPAIR_COST = 8;

    public static final int TRADE = 0, TAKE = 1, RELEASE = 2, WALLS = 3, CANNONS = 4, GARRISON = 5, REPAIR = 6;

    private Forts() {}

    public static long interval() {
        return PiratesConfig.FORT_RAID_MINUTES.get() * 1200L;
    }

    // ------------------------------------------------------------------ which fort

    /** The fort this officer keeps, or null (an officer on a ship, say). Old forts are recognised by their layout. */
    @Nullable
    public static FortData.Fort fortOf(NavyOfficerEntity officer) {
        if (!(officer.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return null;
        BlockPos base = null;
        if (officer.getPersistentData().contains(FORT_KEY)) {
            base = BlockPos.of(officer.getPersistentData().getLong(FORT_KEY));
        } else if (officer.hasRestriction() && officer.getVehicle() == null) {
            BlockPos guess = officer.getRestrictCenter().below();
            if (FortBuilder.looksLikeFort(level, guess)) {
                base = guess;
                officer.getPersistentData().putLong(FORT_KEY, base.asLong());
            }
        }
        if (base == null) return null;
        FortData data = FortData.get(level);
        FortData.Fort f = data.getOrCreate(base);
        if (f.officer == null || !f.officer.equals(officer.getUUID())) {
            f.officer = officer.getUUID();
            data.setDirty();
        }
        return f;
    }

    public static int cost(Player player, int[] table, int level) {
        float k = Math.max(0.5F, Standing.rank(player).prices);
        return level >= MAX_LEVEL ? -1 : Math.max(1, Math.round(table[level] * k));
    }

    public static int repairCost(Player player) {
        return Math.max(1, Math.round(REPAIR_COST * Math.max(0.5F, Standing.rank(player).prices)));
    }

    /** Pirates (points of grudge) the next raid will bring: grows with every raid repelled. */
    public static int raidPoints(FortData.Fort f) {
        return 15 + f.threat * 10;
    }

    /** A rough figure of how strong the fort is, to compare with the raid. */
    public static int strength(FortData.Fort f) {
        return 10 + f.walls * 10 + FortBuilder.cannonCount(f) * 4 + garrisonSize(f) * 3;
    }

    public static int garrisonSize(FortData.Fort f) {
        return 4 + 2 * f.garrison + (f.garrison >= MAX_LEVEL ? 1 : 0);
    }

    // ------------------------------------------------------------------ the officer's desk

    public static void openDesk(ServerPlayer player, NavyOfficerEntity officer, FortData.Fort f) {
        TidesNetwork.sendFortDesk(player, officer, f);
    }

    public static void action(ServerPlayer player, NavyOfficerEntity officer, int action) {
        if (player.distanceToSqr(officer) > 10 * 10 || !officer.isAlive()) return;
        FortData.Fort f = fortOf(officer);
        if (action == TRADE || f == null) {
            NavyDesk.openTrade(player, officer, officer.getDisplayName());
            return;
        }
        ServerLevel level = player.serverLevel();
        FortData data = FortData.get(level);
        boolean warden = player.getUUID().equals(f.warden);
        switch (action) {
            case TAKE -> {
                if (f.warden != null && !warden) {
                    say(player, "message.thieves_tides.fort.taken", ChatFormatting.RED, f.wardenName);
                } else if (Standing.rank(player).ordinal() < Standing.Rank.STRANGER.ordinal()) {
                    say(player, "message.thieves_tides.fort.distrust", ChatFormatting.RED);
                } else if (data.byWarden(player.getUUID()) != null && data.byWarden(player.getUUID()) != f) {
                    BlockPos o = data.byWarden(player.getUUID()).base;
                    say(player, "message.thieves_tides.fort.already", ChatFormatting.RED, o.getX(), o.getZ());
                } else if (!warden) {
                    f.warden = player.getUUID();
                    f.wardenName = player.getGameProfile().getName();
                    f.nextRaid = level.getGameTime() + interval() / 2;   // a first respite to get ready
                    f.warned = false;
                    say(player, "message.thieves_tides.fort.took", ChatFormatting.AQUA, Math.max(1, interval() / 2400));
                    Grudge.award(player, "fort_warden");
                    refillGarrison(level, f);
                }
            }
            case RELEASE -> {
                if (warden && !f.raid) {
                    f.warden = null;
                    f.wardenName = "";
                    say(player, "message.thieves_tides.fort.released", ChatFormatting.GRAY);
                }
            }
            case WALLS, CANNONS, GARRISON -> {
                if (!warden) {
                    say(player, "message.thieves_tides.fort.not_warden", ChatFormatting.RED);
                    break;
                }
                if (f.raid) {
                    say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
                    break;
                }
                int lvl = action == WALLS ? f.walls : action == CANNONS ? f.cannons : f.garrison;
                int cost = cost(player, action == WALLS ? WALL_COST : action == CANNONS ? GUN_COST : GARRISON_COST, lvl);
                if (cost < 0 || !pay(player, cost)) break;
                if (action == WALLS) {
                    f.walls++;
                    FortBuilder.walls(level, f.base, f.walls, false);
                } else if (action == CANNONS) {
                    f.cannons++;
                    FortBuilder.cannons(level, f, PirateCannonBlockEntity.Crew.NAVY);
                } else {
                    f.garrison++;
                    refillGarrison(level, f);
                }
                level.playSound(null, f.center(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, f.center().getX() + 0.5, f.center().getY() + 1, f.center().getZ() + 0.5, 30, 5, 2, 5, 0);
                say(player, "message.thieves_tides.fort.upgraded." + (action == WALLS ? "walls" : action == CANNONS ? "cannons" : "garrison"),
                        ChatFormatting.GOLD, lvl + 1);
                if (f.walls >= MAX_LEVEL && f.cannons >= MAX_LEVEL && f.garrison >= MAX_LEVEL) Grudge.award(player, "fortress");
            }
            case REPAIR -> {
                if (f.raid) {
                    say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
                    break;
                }
                if (!pay(player, repairCost(player))) break;
                FortBuilder.repair(level, f);
                say(player, "message.thieves_tides.fort.repaired", ChatFormatting.GOLD);
            }
            default -> {
            }
        }
        data.setDirty();
        openDesk(player, officer, f);
    }

    private static boolean pay(ServerPlayer player, int cost) {
        if (player.isCreative()) return true;
        var inv = player.getInventory();
        int have = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(ThievesTides.DOUBLOON.get())) have += inv.getItem(i).getCount();
        if (have < cost) {
            say(player, "message.thieves_tides.ransom.poor", ChatFormatting.RED, cost, have);
            return false;
        }
        for (int i = 0; i < inv.getContainerSize() && cost > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(ThievesTides.DOUBLOON.get())) continue;
            int take = Math.min(cost, s.getCount());
            s.shrink(take);
            cost -= take;
        }
        return true;
    }

    public static int doubloons(Player player) {
        int have = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(ThievesTides.DOUBLOON.get())) have += inv.getItem(i).getCount();
        return have;
    }

    private static void say(ServerPlayer player, String key, ChatFormatting color, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args).withStyle(color));
    }

    // ------------------------------------------------------------------ the schedule

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 100 != 37) return;
        FortData data = FortData.get(level);
        long now = level.getGameTime();
        for (FortData.Fort f : new ArrayList<>(data.all())) {
            // the chunk and its entities (officer, garrison): never judge a fort whose people are not loaded yet
            if (!level.isLoaded(f.base) || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(f.base))) continue;
            if (f.fallen) {
                if (f.warden != null || nearPlayer(level, f, 64) != null) checkRetake(level, data, f);
                continue;
            }
            if (f.warden == null) continue;
            if (f.raid) {
                checkRaid(level, data, f);
                continue;
            }
            replaceOfficer(level, data, f);
            ServerPlayer warden = level.getServer().getPlayerList().getPlayer(f.warden);
            boolean home = warden != null && warden.level() == level && warden.isAlive() && warden.distanceToSqr(f.center().getCenter()) < 160 * 160;
            if (!f.warned && now >= f.nextRaid - 1200 && home) {
                f.warned = true;
                data.setDirty();
                tell(level, f, "message.thieves_tides.fort.sails", ChatFormatting.GOLD);
            }
            if (now >= f.nextRaid && home && PiratesConfig.RAIDS_ENABLED.get() && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
                startRaid(level, data, f, warden);
            }
        }
    }

    @Nullable
    private static ServerPlayer nearPlayer(ServerLevel level, FortData.Fort f, double r) {
        for (ServerPlayer p : level.players()) if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(f.center().getCenter()) < r * r) return p;
        return null;
    }

    private static void tell(ServerLevel level, FortData.Fort f, String key, ChatFormatting color, Object... args) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(f.center().getCenter()) < 160 * 160 || p.getUUID().equals(f.warden)) {
                p.sendSystemMessage(Component.translatable(key, args).withStyle(color, ChatFormatting.BOLD));
            }
        }
    }

    private static AABB box(FortData.Fort f, double grow) {
        return new AABB(f.base).inflate(FortBuilder.R + grow, 8 + grow, FortBuilder.R + grow);
    }

    // ------------------------------------------------------------------ a raid on the fort

    private static void startRaid(ServerLevel level, FortData data, FortData.Fort f, ServerPlayer warden) {
        BlockPos center = f.center();
        List<EntityType<? extends PirateEntity>> types = PirateRaids.partyFor(raidPoints(f)).types();
        // from the third raid, part of them come by sea and bombard the fort first
        if (f.threat >= 3 && types.size() >= 4) {
            int half = types.size() / 2;
            int melee = 0, ranged = 0, captains = 0, corsairs = 0;
            for (EntityType<? extends PirateEntity> t : types.subList(types.size() - half, types.size())) {
                if (t == ThievesTides.PIRATE_GUNNER.get()) ranged++;
                else if (t == ThievesTides.PIRATE_CAPTAIN.get()) captains++;
                else if (t == ThievesTides.GRAND_CORSAIR.get()) corsairs++;
                else melee++;
            }
            ShipEntity ship = SeaSpawner.spawnHunter(level, warden, ShipClass.hunter(Math.min(5, (f.threat + 1) / 2)),
                    new PirateRaids.Party(melee, ranged, captains, corsairs), true);
            if (ship != null) {
                if (PiratesConfig.BOMBARD.get()) ship.setBombard(3 + f.threat);
                types = new ArrayList<>(types.subList(0, types.size() - half));
                tell(level, f, "message.thieves_tides.fort.ship", ChatFormatting.DARK_RED, ship.shipName());
            }
        }
        BlockPos landing = PirateRaids.findLanding(level, center, level.random);
        if (landing == null) landing = PirateRaids.standableNear(level, center.offset(0, 0, FortBuilder.R + 12), level.random, 10);
        if (landing == null) landing = center.offset(0, 0, FortBuilder.R + 3);
        for (EntityType<? extends PirateEntity> type : types) {
            PirateEntity pirate = type.create(level);
            if (pirate == null) continue;
            BlockPos spot = PirateRaids.spotNear(level, landing, level.random);
            pirate.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
            pirate.startRaid(center, landing);
            level.addFreshEntity(pirate);
        }
        f.raid = true;
        f.raidStart = level.getGameTime();
        data.setDirty();
        tell(level, f, "message.thieves_tides.fort.raid", ChatFormatting.DARK_RED, f.threat);
        level.playSound(null, center, ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 3.0F, 0.9F);
    }

    private static void checkRaid(ServerLevel level, FortData data, FortData.Fort f) {
        if (officer(level, f) == null) {
            fall(level, data, f);
            return;
        }
        long t = level.getGameTime() - f.raidStart;
        boolean pirates = !level.getEntitiesOfClass(PirateEntity.class, box(f, 56), p -> p.isAlive() && p.isRaider()).isEmpty();
        ServerPlayer warden = f.warden != null ? level.getServer().getPlayerList().getPlayer(f.warden) : null;
        boolean ship = false;
        if (warden != null) {
            for (ShipEntity s : level.getEntitiesOfClass(ShipEntity.class, box(f, 180))) if (s.cls.isPirate() && s.isHunting(warden)) ship = true;
        }
        if ((t > 1200 && !pirates && !ship) || t > 20 * 60 * 12) repelled(level, data, f);
    }

    @Nullable
    private static NavyOfficerEntity officer(ServerLevel level, FortData.Fort f) {
        if (f.officer != null && level.getEntity(f.officer) instanceof NavyOfficerEntity o && o.isAlive()) return o;
        for (NavyOfficerEntity o : level.getEntitiesOfClass(NavyOfficerEntity.class, box(f, 4), NavyOfficerEntity::isAlive)) {
            if (fortOf(o) == f) return o;
        }
        return null;
    }

    private static void repelled(ServerLevel level, FortData data, FortData.Fort f) {
        f.raid = false;
        f.repelled++;
        f.threat = Math.min(MAX_THREAT, f.threat + 1);
        f.nextRaid = level.getGameTime() + interval();
        f.warned = false;
        data.setDirty();
        tell(level, f, "message.thieves_tides.fort.repelled", ChatFormatting.GOLD, f.repelled, f.threat);
        level.playSound(null, f.center(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.5F, 1.0F);
        // the spoils, in the courtyard
        String tier = f.threat <= 2 ? "small" : f.threat <= 4 ? "medium" : f.threat <= 7 ? "large" : "huge";
        BlockPos chest = null;
        for (int[] o : new int[][]{{-4, 2}, {4, 2}, {-3, 4}, {3, 4}, {0, 4}}) {
            BlockPos p = f.base.offset(o[0], 1, o[1]);
            if (level.getBlockState(p).isAir()) {
                chest = p;
                break;
            }
        }
        if (chest != null) {
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.SOUTH), 3);
            RandomizableContainerBlockEntity.setLootTable(level, level.random, chest, ThievesTides.id("chests/" + tier + "/pirate_hoard"));
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(f.center().getCenter()) < 96 * 96 && !p.isSpectator()) {
                Standing.add(p, 4 + f.threat);
                Grudge.award(p, "fort_defended");
            }
        }
        refillGarrison(level, f);
    }

    private static void fall(ServerLevel level, FortData data, FortData.Fort f) {
        f.raid = false;
        f.fallen = true;
        f.officer = null;
        data.setDirty();
        FortBuilder.flag(level, f.base, true);
        FortBuilder.cannons(level, f, PirateCannonBlockEntity.Crew.PIRATE);
        // the raiders settle in, and a captain takes command
        for (PirateEntity p : level.getEntitiesOfClass(PirateEntity.class, box(f, 30), PirateEntity::isRaider)) p.discard();
        List<EntityType<? extends PirateEntity>> garrison = new ArrayList<>();
        garrison.add(f.threat >= 6 ? ThievesTides.GRAND_CORSAIR.get() : ThievesTides.PIRATE_CAPTAIN.get());
        for (int i = 0; i < 3 + f.threat / 2; i++) garrison.add(i % 3 == 1 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get());
        for (EntityType<? extends PirateEntity> type : garrison) {
            Mob m = spawnInFort(level, f, type);
            if (m != null) m.addTag(PIRATE_TAG);
        }
        tell(level, f, "message.thieves_tides.fort.fallen", ChatFormatting.DARK_RED);
        ServerPlayer warden = f.warden != null ? level.getServer().getPlayerList().getPlayer(f.warden) : null;
        if (warden != null) Standing.add(warden, -8);
    }

    private static void checkRetake(ServerLevel level, FortData data, FortData.Fort f) {
        boolean held = !level.getEntitiesOfClass(PirateEntity.class, box(f, 10), p -> p.isAlive() && p.getTags().contains(PIRATE_TAG)).isEmpty();
        if (held) return;
        f.fallen = false;
        f.threat = Math.max(1, f.threat - 2);
        f.nextRaid = level.getGameTime() + interval();
        f.warned = false;
        data.setDirty();
        FortBuilder.flag(level, f.base, false);
        FortBuilder.cannons(level, f, PirateCannonBlockEntity.Crew.NAVY);
        spawnOfficer(level, data, f);
        refillGarrison(level, f);
        tell(level, f, "message.thieves_tides.fort.retaken", ChatFormatting.AQUA);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(f.center().getCenter()) < 64 * 64 && !p.isSpectator()) {
                Standing.add(p, 10);
                Grudge.award(p, "fort_retaken");
            }
        }
    }

    // ------------------------------------------------------------------ the people of the fort

    @Nullable
    private static Mob spawnInFort(ServerLevel level, FortData.Fort f, EntityType<? extends Mob> type) {
        int[][] spots = {{-4, 4}, {4, -4}, {4, 4}, {-4, -4}, {-5, 0}, {5, 0}, {0, -5}, {0, 5}, {-3, 5}, {3, 5}, {-5, -3}, {5, -3}};
        int[] o = spots[level.random.nextInt(spots.length)];
        BlockPos pos = f.base.offset(o[0], 1, o[1]);
        Mob mob = type.create(level);
        if (mob == null) return null;
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        if (mob instanceof PathfinderMob pm) pm.restrictTo(f.center(), FortBuilder.R);
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.3, 0.5, 0.3, 0.02);
        return mob;
    }

    /** Back to full strength: 4 sailors, +2 per garrison level, and a commander at the top level. */
    public static void refillGarrison(ServerLevel level, FortData.Fort f) {
        if (f.fallen) return;
        List<NavyEntity> guards = level.getEntitiesOfClass(NavyEntity.class, box(f, 3), n -> n.isAlive() && !(n instanceof NavyOfficerEntity));
        boolean commander = guards.stream().anyMatch(n -> n instanceof dev.thievestides.entity.NavyCommanderEntity);
        int missing = garrisonSize(f) - guards.size();
        for (int i = 0; i < missing; i++) {
            EntityType<? extends Mob> type = f.garrison >= MAX_LEVEL && !commander ? ThievesTides.NAVY_COMMANDER.get()
                    : (guards.size() + i) % 2 == 0 ? ThievesTides.MARINE.get() : ThievesTides.NAVY_SWORDSMAN.get();
            if (type == ThievesTides.NAVY_COMMANDER.get()) commander = true;
            Mob m = spawnInFort(level, f, type);
            if (m != null) m.addTag(GUARD_TAG);
        }
    }

    private static void spawnOfficer(ServerLevel level, FortData data, FortData.Fort f) {
        NavyOfficerEntity o = ThievesTides.NAVY_OFFICER.get().create(level);
        if (o == null) return;
        BlockPos pos = f.center();
        o.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        o.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        o.setPersistenceRequired();
        o.restrictTo(pos, 5);
        o.getPersistentData().putLong(FORT_KEY, f.base.asLong());
        level.addFreshEntity(o);
        f.officer = o.getUUID();
        f.officerLostAt = 0;
        data.setDirty();
    }

    /** An officer killed between raids is replaced after two minutes. */
    private static void replaceOfficer(ServerLevel level, FortData data, FortData.Fort f) {
        if (officer(level, f) != null) {
            if (f.officerLostAt != 0) {
                f.officerLostAt = 0;
                data.setDirty();
            }
            return;
        }
        long now = level.getGameTime();
        if (f.officerLostAt == 0) {
            f.officerLostAt = now;
            data.setDirty();
        } else if (now - f.officerLostAt > 2400) {
            spawnOfficer(level, data, f);
        }
    }

    /** The officer falls during a raid: the fort falls at once. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof NavyOfficerEntity officer) || !(officer.level() instanceof ServerLevel level)) return;
        if (!officer.getPersistentData().contains(FORT_KEY)) return;
        FortData data = FortData.get(level);
        FortData.Fort f = data.get(BlockPos.of(officer.getPersistentData().getLong(FORT_KEY)));
        if (f != null && f.raid && !f.fallen) {
            f.officer = null;
            fall(level, data, f);
        }
    }
}
