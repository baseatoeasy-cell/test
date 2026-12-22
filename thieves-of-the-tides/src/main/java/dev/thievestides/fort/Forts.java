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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Living Navy forts. They grow in 10 levels (outpost to legendary fortress, see tools/make_forts.py), each one built on
 * top of the last by a construction site of a few seconds. A player takes charge of a fort at the officer's desk; from
 * then on the pirates raid it on a schedule, each raid repelled making the next one harder, and he buys the next level at
 * the desk between raids. If the officer falls during a raid, the fort falls: pirate banners, pirate guns, a pirate
 * garrison, until it is taken back.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Forts {
    public static final String FORT_KEY = "TidesFort";
    public static final String ROT_KEY = "TidesFortRot";
    public static final String PLANS_KEY = "TidesFortPlans";
    public static final String GUARD_TAG = "thieves_tides_fort_guard";
    public static final String PIRATE_TAG = "thieves_tides_fort_pirate";
    /** The pirate chief of a fallen fort: he keeps to the officer's desk; the fort is the Navy's again when he dies. */
    public static final String CHIEF_TAG = "thieves_tides_fort_chief";
    public static final int MAX_THREAT = 10;
    private static final int REPAIR_COST = 8;

    public static final int TRADE = 0, TAKE = 1, RELEASE = 2, UPGRADE = 3, REPAIR = 6, HIRE = 10, BONUS = 20;

    private Forts() {}

    public static long interval() {
        return PiratesConfig.FORT_RAID_MINUTES.get() * 1200L;
    }

    /** The Navy standing a fort level needs from its commander. */
    public static Standing.Rank rankFor(int level) {
        return level >= 10 ? Standing.Rank.HERO : level >= 8 ? Standing.Rank.PRIVATEER : level >= 5 ? Standing.Rank.ALLY : Standing.Rank.STRANGER;
    }

    // ------------------------------------------------------------------ which fort

    /** The fort this officer keeps, or null (an officer on a ship, say). Old forts are recognised by their layout. */
    @Nullable
    public static FortData.Fort fortOf(NavyOfficerEntity officer) {
        if (!(officer.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return null;
        if (officer.getTags().contains(FortGarrison.RECRUIT_TAG)) return null;     // a second officer hired at the desk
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
        boolean known = data.get(base) != null;
        FortData.Fort f = data.getOrCreate(base);
        if (!known) {
            if (officer.getPersistentData().contains(ROT_KEY)) {
                f.rot = officer.getPersistentData().getInt(ROT_KEY);      // a fort generated with the new plans
                f.level = f.builtLevel = 1;
                f.plans = officer.getPersistentData().contains(PLANS_KEY) ? officer.getPersistentData().getInt(PLANS_KEY) : 1;
            } else {
                f.level = 1;                                              // the fort of the earlier versions
                f.builtLevel = 0;
                f.rot = -1;
            }
            data.setDirty();
        }
        if (f.officer == null || !f.officer.equals(officer.getUUID())) {
            f.officer = officer.getUUID();
            data.setDirty();
        }
        return f;
    }

    public static int upgradeCost(Player player, FortData.Fort f) {
        if (f.level >= FortPlans.MAX) return -1;
        float k = Math.max(0.5F, Standing.rank(player).prices);
        return Math.max(1, Math.round(FortPlans.COST[f.level + 1] * k));
    }

    public static int repairCost(Player player) {
        return Math.max(1, Math.round(REPAIR_COST * Math.max(0.5F, Standing.rank(player).prices)));
    }

    /** Pirates (points of grudge) the next raid will bring: grows with every raid repelled. */
    public static int raidPoints(FortData.Fort f) {
        return 15 + f.threat * 10;
    }

    public static int built(FortData.Fort f) {
        return Math.max(1, f.builtLevel);
    }

    /** A rough figure of how strong the fort is, to compare with the raid. */
    public static int strength(FortData.Fort f) {
        return 10 + f.builtLevel * 12 + FortPlans.get(built(f)).cannons * 3 + garrisonSize(f) * 2;
    }

    public static int garrisonSize(FortData.Fort f) {
        return 2 + built(f) + (built(f) >= 7 ? 1 : 0);
    }

    public static int radius(FortData.Fort f) {
        return f.builtLevel <= 0 ? 9 : FortPlans.get(f.builtLevel).radius();
    }

    /** For the commands: the fort nearest to a spot (within 96 blocks). */
    @Nullable
    public static FortData.Fort nearest(ServerLevel level, BlockPos pos) {
        FortData.Fort best = null;
        double bd = 96 * 96;
        for (FortData.Fort f : FortData.get(level).all()) {
            double d = f.base.distSqr(pos);
            if (d < bd) {
                bd = d;
                best = f;
            }
        }
        return best;
    }

    /** /tides fort level n: raise the nearest fort to level n (the works run as for a bought level). */
    public static boolean commandLevel(ServerPlayer player, int n) {
        FortData.Fort f = nearest(player.serverLevel(), player.blockPosition());
        if (f == null || f.fallen || f.raid || n <= Math.max(f.level, f.builtLevel) || n > FortPlans.MAX) return false;
        f.level = n;
        if (f.builtLevel == 0) f.renovate = true;
        FortData.get(player.serverLevel()).setDirty();
        return true;
    }

    /** /tides fort fall: the nearest fort falls to the pirates now (tests). */
    public static boolean commandFall(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        FortData.Fort f = nearest(level, player.blockPosition());
        if (f == null || f.fallen || f.job != null || f.builtLevel <= 0) return false;
        NavyOfficerEntity o = officer(level, f);
        if (o != null) o.discard();
        fall(level, FortData.get(level), f);
        return true;
    }

    /** /tides fort bonus n: opens the endgame raid n at the nearest fort and launches it now (tests). */
    public static boolean commandBonus(ServerPlayer player, int n) {
        ServerLevel level = player.serverLevel();
        FortData.Fort f = nearest(level, player.blockPosition());
        if (f == null || f.fallen || f.raid || f.job != null || f.builtLevel <= 0) return false;
        if (f.warden == null) {
            f.warden = player.getUUID();
            f.wardenName = player.getGameProfile().getName();
        }
        f.bonusOpen = Math.max(f.bonusOpen, n);
        FortRaids.startBonus(level, FortData.get(level), f, n);
        return true;
    }

    /** /tides fort raid: the nearest fort is raided as soon as possible (the player becomes its commander if it has none). */
    public static boolean commandRaid(ServerPlayer player) {
        FortData.Fort f = nearest(player.serverLevel(), player.blockPosition());
        if (f == null || f.fallen || f.raid) return false;
        if (f.warden == null) {
            f.warden = player.getUUID();
            f.wardenName = player.getGameProfile().getName();
        }
        f.nextRaid = player.level().getGameTime();
        f.warned = true;
        FortData.get(player.serverLevel()).setDirty();
        return true;
    }

    // ------------------------------------------------------------------ the officer's desk

    public static void openDesk(ServerPlayer player, NavyOfficerEntity officer, FortData.Fort f) {
        if (!f.raid) FortRaids.claim(player, f);
        if (f.builtLevel == 0 && !f.renovate) {
            f.renovate = true;                       // an old fort: the Navy rebuilds it to the new plans
            FortData.get(player.serverLevel()).setDirty();
            say(player, "message.thieves_tides.fort.renovate", ChatFormatting.AQUA);
        }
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
                FortData.Fort other = data.byWarden(player.getUUID());
                if (f.warden != null && !warden) {
                    say(player, "message.thieves_tides.fort.taken", ChatFormatting.RED, f.wardenName);
                } else if (Standing.rank(player).ordinal() < Standing.Rank.STRANGER.ordinal()) {
                    say(player, "message.thieves_tides.fort.distrust", ChatFormatting.RED);
                } else if (other != null && other != f) {
                    say(player, "message.thieves_tides.fort.already", ChatFormatting.RED, other.base.getX(), other.base.getZ());
                } else if (!warden) {
                    f.warden = player.getUUID();
                    f.wardenName = player.getGameProfile().getName();
                    f.nextRaid = level.getGameTime() + interval() / 2;   // a first respite to get ready
                    f.warned = false;
                    say(player, "message.thieves_tides.fort.took", ChatFormatting.AQUA, Math.max(1, interval() / 2400));
                    Grudge.award(player, "fort_warden");
                    if (f.job == null && f.builtLevel > 0) refillGarrison(level, f);
                }
            }
            case RELEASE -> {
                if (warden && !f.raid) {
                    f.warden = null;
                    f.wardenName = "";
                    say(player, "message.thieves_tides.fort.released", ChatFormatting.GRAY);
                }
            }
            case UPGRADE -> {
                if (!warden) {
                    say(player, "message.thieves_tides.fort.not_warden", ChatFormatting.RED);
                } else if (f.raid || f.fallen) {
                    say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
                } else if (f.job != null || f.builtLevel < f.level) {
                    say(player, "message.thieves_tides.fort.building", ChatFormatting.GOLD);
                } else if (f.level >= FortPlans.MAX) {
                    break;
                } else if (Standing.rank(player).ordinal() < rankFor(f.level + 1).ordinal()) {
                    say(player, "message.thieves_tides.fort.rank", ChatFormatting.RED, rankFor(f.level + 1).title());
                } else if (pay(player, upgradeCost(player, f))) {
                    f.level++;
                    say(player, "message.thieves_tides.fort.works", ChatFormatting.GOLD,
                            Component.translatable("fort.thieves_tides.level." + f.level), f.level);
                    level.playSound(null, f.center(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
                }
            }
            case REPAIR -> {
                if (f.raid || f.fallen || f.builtLevel <= 0) {
                    say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
                } else if (f.job != null) {
                    say(player, "message.thieves_tides.fort.building", ChatFormatting.GOLD);
                } else if (pay(player, repairCost(player))) {
                    f.job = FortBuilder.repairJob(f.builtLevel, guns(f));
                    say(player, "message.thieves_tides.fort.repairing", ChatFormatting.GOLD);
                }
            }
            default -> {
                if (action >= HIRE && action < HIRE + FortGarrison.RECRUIT_COST.length) {
                    FortGarrison.hire(player, f, action - HIRE);
                } else if (action > BONUS && action < BONUS + FortRaids.BONUS.length) {
                    int n = action - BONUS;
                    if (!warden) {
                        say(player, "message.thieves_tides.fort.not_warden", ChatFormatting.RED);
                    } else if (f.raid || f.fallen || f.job != null || f.builtLevel <= 0) {
                        say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
                    } else if (n > f.bonusOpen) {
                        say(player, "message.thieves_tides.fort.bonus.locked", ChatFormatting.RED);
                    } else {
                        FortRaids.startBonus(level, data, f, n);
                    }
                }
            }
        }
        data.setDirty();
        openDesk(player, officer, f);
    }

    static boolean pay(ServerPlayer player, int cost) {
        if (cost < 0) return false;
        if (player.isCreative()) return true;
        int have = doubloons(player);
        if (have < cost) {
            say(player, "message.thieves_tides.ransom.poor", ChatFormatting.RED, cost, have);
            return false;
        }
        var inv = player.getInventory();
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

    static void say(ServerPlayer player, String key, ChatFormatting color, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args).withStyle(color));
    }

    // ------------------------------------------------------------------ the schedule and the works

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        FortData data = FortData.get(level);
        long now = level.getGameTime();
        boolean slow = now % 100 == 37;
        for (FortData.Fort f : new ArrayList<>(data.all())) {
            // the chunk and its entities (officer, garrison): never judge a fort whose people are not loaded yet
            if (!level.isLoaded(f.base) || !level.areEntitiesLoaded(ChunkPos.asLong(f.base))) continue;
            if (f.job != null) {
                if (FortBuilder.tick(level, f, f.job)) finishJob(level, data, f);
                continue;
            }
            if (now % 20 == 11 && !f.fallen && f.builtLevel > 0) FortGarrison.orders(level, f);
            if (now % 20 == 11 && f.fallen) keepChief(level, f);
            if (!slow) continue;
            if (!f.fallen && !f.raid && f.builtLevel > 0) FortGarrison.refill(level, f);
            if (f.fallen) {
                if (f.warden != null || nearPlayer(level, f, 64) != null) checkRetake(level, data, f);
                continue;
            }
            if (f.raid) {
                checkRaid(level, data, f);
                continue;
            }
            if (f.builtLevel > 0 && f.plans < FortPlans.VERSION) {
                // built with older plans: taken down exactly and raised again to the new ones, same level
                f.job = FortBuilder.rebuildJob(f.builtLevel, f.plans, guns(f));
                data.setDirty();
                tell(level, f, "message.thieves_tides.fort.works_start", ChatFormatting.GOLD,
                        Component.translatable("fort.thieves_tides.level." + f.builtLevel));
                continue;
            }
            if (f.builtLevel < f.level && (f.builtLevel > 0 || f.warden != null || f.renovate)) {
                startWorks(level, data, f);
                continue;
            }
            if (f.warden == null) continue;
            ServerPlayer outlaw = level.getServer().getPlayerList().getPlayer(f.warden);
            if (outlaw != null && Standing.rank(outlaw) == Standing.Rank.OUTLAW) {
                // the Navy does not leave a fort in the hands of an outlaw: the command is withdrawn
                f.warden = null;
                f.wardenName = "";
                data.setDirty();
                outlaw.sendSystemMessage(Component.translatable("message.thieves_tides.fort.revoked").withStyle(ChatFormatting.RED));
                continue;
            }
            replaceOfficer(level, data, f);
            ServerPlayer warden = level.getServer().getPlayerList().getPlayer(f.warden);
            boolean home = warden != null && warden.level() == level && warden.isAlive() && warden.distanceToSqr(f.center().getCenter()) < 160 * 160;
            if (warden != null && !dev.thievestides.PaliersLink.raidsAllowed(warden)) {
                // Behemoon : Paliers: the pirates leave his fort alone until he is an Expert
                if (now >= f.nextRaid - 1200) {
                    f.nextRaid = now + 1200L * Math.max(2, PiratesConfig.FORT_RAID_MINUTES.get() / 2);
                    f.warned = false;
                    data.setDirty();
                }
                continue;
            }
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

    private static void startWorks(ServerLevel level, FortData data, FortData.Fort f) {
        boolean legacy = f.builtLevel <= 0;
        if (f.rot < 0) f.rot = seaRotation(level, f.base);
        f.job = FortBuilder.levelJob(f.builtLevel + 1, legacy);
        data.setDirty();
        tell(level, f, "message.thieves_tides.fort.works_start", ChatFormatting.GOLD,
                Component.translatable("fort.thieves_tides.level." + (f.builtLevel + 1)));
    }

    private static void finishJob(ServerLevel level, FortData data, FortData.Fort f) {
        FortBuilder.Job job = f.job;
        f.job = null;
        if (!job.repair) {
            f.builtLevel = job.level;
            f.plans = FortPlans.VERSION;
            f.renovate = false;
        }
        data.setDirty();
        afterBuild(level, data, f);
        if (job.repair && f.fallen) {
            tell(level, f, "message.thieves_tides.fort.pirates_mended", ChatFormatting.DARK_RED);
        } else if (job.repair) {
            tell(level, f, "message.thieves_tides.fort.repaired", ChatFormatting.GOLD, FortBuilder.integrity(level, f));
        } else if (job.extra > 0) {
            tell(level, f, "message.thieves_tides.fort.guns_mounted", ChatFormatting.GOLD, FortPlans.extra(job.extra).cannons);
            level.playSound(null, f.center(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.5F, 1.0F);
        } else {
            tell(level, f, "message.thieves_tides.fort.built", ChatFormatting.GOLD,
                    Component.translatable("fort.thieves_tides.level." + f.builtLevel), f.builtLevel);
            level.playSound(null, f.center(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.5F, 1.0F);
            ServerPlayer w = f.warden != null ? level.getServer().getPlayerList().getPlayer(f.warden) : null;
            if (f.builtLevel >= FortPlans.MAX && w != null) Grudge.award(w, "fortress");
        }
    }

    /** Banners, gun crews, the officer at his (maybe new) post, the garrison, nobody stuck in a new wall. */
    private static void afterBuild(ServerLevel level, FortData data, FortData.Fort f) {
        FortPlans.Plan plan = FortPlans.get(built(f));
        Rotation rot = f.rotation();
        FortPlans.banners(level, f.base, rot, plan, f.fallen);
        FortBuilder.crews(level, f, f.fallen ? PirateCannonBlockEntity.Crew.PIRATE : PirateCannonBlockEntity.Crew.NAVY);
        if (!f.fallen) {
            NavyOfficerEntity o = officer(level, f);
            BlockPos post = officerPost(f);
            if (o != null) {
                o.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, o.getYRot(), 0.0F);
                o.getNavigation().stop();
                o.restrictTo(post, 4);
                o.getPersistentData().putLong(FORT_KEY, f.base.asLong());
                o.getPersistentData().putInt(ROT_KEY, Math.max(0, f.rot));
            } else {
                spawnOfficer(level, data, f);
            }
            refillGarrison(level, f);
        }
        List<FortPlans.Marker> guards = plan.all("guard");
        // nobody stuck in a new wall, a floor, or under a bed: back to a free post (the officer to his desk). Only what
        // fills the body counts: a carpet, a slab or a step underfoot is not being stuck
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box(f, 4), e -> e.isAlive() && !e.isSpectator() && stuck(level, e))) {
            if (e instanceof NavyOfficerEntity o && officer(level, f) == o) {
                BlockPos post = officerPost(f);
                o.teleportTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
                continue;
            }
            if (guards.isEmpty()) break;
            BlockPos to = FortPlans.world(f.base, rot, guards.get(level.random.nextInt(guards.size())).pos());
            e.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        }
    }

    /** Guns bought at the war table and mounted (legendary fortress only). */
    static int guns(FortData.Fort f) {
        return f.builtLevel >= FortPlans.MAX ? f.upgrade(FortUpgrades.GUNS) : 0;
    }

    /** What the fort stands made of now (its level, and the war table's guns). */
    static java.util.Map<Long, net.minecraft.world.level.block.state.BlockState> standing(FortData.Fort f) {
        return FortPlans.standing(built(f), guns(f));
    }

    static boolean stuck(ServerLevel level, LivingEntity e) {
        net.minecraft.world.phys.AABB b = e.getBoundingBox();
        net.minecraft.world.phys.AABB body = new net.minecraft.world.phys.AABB(b.minX + 0.05, b.minY + 0.6, b.minZ + 0.05, b.maxX - 0.05,
                Math.max(b.minY + 0.7, b.maxY - 0.15), b.maxZ - 0.05);
        return !level.noCollision(e, body);
    }

    /** Which way the sea is from this fort: the plan's north is turned that way. */
    private static int seaRotation(ServerLevel level, BlockPos base) {
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int best = 0, bestScore = -1;
        for (int i = 0; i < 4; i++) {
            int score = 0;
            for (int d = 10; d <= 40; d += 3) {
                for (int side = -6; side <= 6; side += 6) {
                    BlockPos p = base.relative(dirs[i], d).relative(dirs[i].getClockWise(), side);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p);
                    if (level.getBlockState(top.below()).is(Blocks.WATER)) score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;     // NONE, CLOCKWISE_90 (north -> east), CLOCKWISE_180, COUNTERCLOCKWISE_90 (north -> west)
    }

    @Nullable
    static ServerPlayer nearPlayer(ServerLevel level, FortData.Fort f, double r) {
        for (ServerPlayer p : level.players()) if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(f.center().getCenter()) < r * r) return p;
        return null;
    }

    static void tell(ServerLevel level, FortData.Fort f, String key, ChatFormatting color, Object... args) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(f.center().getCenter()) < 160 * 160 || p.getUUID().equals(f.warden)) {
                p.sendSystemMessage(Component.translatable(key, args).withStyle(color, ChatFormatting.BOLD));
            }
        }
    }

    static AABB box(FortData.Fort f, double grow) {
        int r = radius(f);
        BlockPos b = f.base;
        return new AABB(b.getX() - r - grow, b.getY() - 4 - grow, b.getZ() - r - grow, b.getX() + r + 1 + grow, b.getY() + 34 + grow,
                b.getZ() + r + 1 + grow);
    }

    static BlockPos officerPost(FortData.Fort f) {
        FortPlans.Marker m = FortPlans.get(built(f)).marker("officer");
        return m == null ? f.center() : FortPlans.world(f.base, f.rotation(), m.pos());
    }

    // ------------------------------------------------------------------ a raid on the fort

    private static void startRaid(ServerLevel level, FortData data, FortData.Fort f, ServerPlayer warden) {
        FortRaids.start(level, data, f, warden);
    }

    private static void checkRaid(ServerLevel level, FortData data, FortData.Fort f) {
        if (officer(level, f) == null) {
            fall(level, data, f);
            return;
        }
        if (FortRaids.over(level, f)) repelled(level, data, f);
    }

    @Nullable
    static NavyOfficerEntity officer(ServerLevel level, FortData.Fort f) {
        if (f.officer != null && level.getEntity(f.officer) instanceof NavyOfficerEntity o && o.isAlive()) return o;
        for (NavyOfficerEntity o : level.getEntitiesOfClass(NavyOfficerEntity.class, box(f, 4), NavyOfficerEntity::isAlive)) {
            if (fortOf(o) == f) return o;
        }
        return null;
    }

    private static void repelled(ServerLevel level, FortData data, FortData.Fort f) {
        f.raid = false;
        f.repelled++;
        int before = f.threat;
        boolean bonus = f.bonusActive > 0;
        if (!bonus) f.threat = Math.min(MAX_THREAT, f.threat + 1);
        f.nextRaid = level.getGameTime() + interval();
        f.warned = false;
        data.setDirty();
        FortRaids.sinkShips(level, f);
        FortGarrison.recall(level, f);
        tell(level, f, "message.thieves_tides.fort.repelled", ChatFormatting.GOLD, f.repelled, f.threat);
        level.playSound(null, f.center(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.5F, 1.0F);
        // the spoils wait at the officer (no chest in the yard)
        FortRaids.reward(level, f, before);
        if (f.repelled == 10 && f.warden != null) {
            // ten raids held: the officer hands over what the Navy knows of the pirates' den
            ServerPlayer warden = level.getServer().getPlayerList().getPlayer(f.warden);
            net.minecraft.world.item.ItemStack map = dev.thievestides.Tortuga.map(level, f.center());
            if (warden != null && !map.isEmpty()) {
                if (!warden.getInventory().add(map)) warden.drop(map, false);
                warden.sendSystemMessage(Component.translatable("message.thieves_tides.tortuga.map_navy").withStyle(ChatFormatting.AQUA));
            }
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
        FortRaids.sinkShips(level, f);
        f.bonusActive = 0;
        f.raid = false;
        f.fallen = true;
        f.officer = null;
        f.job = null;
        data.setDirty();
        FortPlans.banners(level, f.base, f.rotation(), FortPlans.get(built(f)), true);
        FortBuilder.crews(level, f, PirateCannonBlockEntity.Crew.PIRATE);
        // the raiders settle in, and a captain takes command
        for (PirateEntity p : level.getEntitiesOfClass(PirateEntity.class, box(f, 30), PirateEntity::isRaider)) p.discard();
        spawnChief(level, f);
        for (int i = 0; i < 3 + f.threat / 2 + built(f) / 3; i++) {
            Mob m = spawnInFort(level, f, i % 3 == 1 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get());
            if (m != null) m.addTag(PIRATE_TAG);
        }
        // the pirates mend their prize at once: the fort stands whole again, under the black flag
        f.job = FortBuilder.repairJob(built(f), guns(f));
        tell(level, f, "message.thieves_tides.fort.fallen", ChatFormatting.DARK_RED);
        ServerPlayer warden = f.warden != null ? level.getServer().getPlayerList().getPlayer(f.warden) : null;
        if (warden != null) Standing.add(warden, -8);
    }

    /** The pirate chief (a Grand Corsair from threat 6) at the officer's desk. */
    private static void spawnChief(ServerLevel level, FortData.Fort f) {
        Mob chief = spawnInFort(level, f, f.threat >= 6 ? ThievesTides.GRAND_CORSAIR.get() : ThievesTides.PIRATE_CAPTAIN.get());
        if (chief == null) return;
        chief.addTag(PIRATE_TAG);
        chief.addTag(CHIEF_TAG);
        chief.setPersistenceRequired();
        BlockPos post = officerPost(f);
        chief.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, chief.getYRot(), 0.0F);
        chief.restrictTo(post, 3);
        f.chief = chief.getUUID();
    }

    /** The pirate chief keeps to the desk like the officer did (back there when he strays, put back if lost). */
    private static void keepChief(ServerLevel level, FortData.Fort f) {
        if (f.chief == null || !(level.getEntity(f.chief) instanceof Mob chief) || !chief.isAlive()) return;
        BlockPos post = officerPost(f);
        double d = chief.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
        if (d <= 4.0) {
            f.officerAway = 0;
            return;
        }
        boolean fighting = chief.getTarget() != null && chief.getTarget().distanceToSqr(chief) < 64.0;
        if (!fighting && (++f.officerAway > 25 || d > 40 * 40)) {
            chief.teleportTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
            chief.getNavigation().stop();
            f.officerAway = 0;
        } else if (!fighting) {
            chief.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.9);
        }
    }

    private static void checkRetake(ServerLevel level, FortData data, FortData.Fort f) {
        boolean held = !level.getEntitiesOfClass(Mob.class, box(f, 10), p -> p.isAlive() && p.getTags().contains(CHIEF_TAG)).isEmpty();
        if (held) return;
        if (f.chief == null) {
            // a fort fallen before there were chiefs: one takes command now
            spawnChief(level, f);
            data.setDirty();
            return;
        }
        f.chief = null;
        f.fallen = false;
        f.threat = Math.max(1, f.threat - 2);
        f.nextRaid = level.getGameTime() + interval();
        f.warned = false;
        data.setDirty();
        afterBuild(level, data, f);
        // the Navy mends its fort, and owes those who took it back
        f.job = FortBuilder.repairJob(built(f), guns(f));
        tell(level, f, "message.thieves_tides.fort.retaken", ChatFormatting.AQUA);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(f.center().getCenter()) < 64 * 64 && !p.isSpectator()) {
                Standing.add(p, 15);
                Grudge.award(p, "fort_retaken");
                f.rewards.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add("retake");
                p.sendSystemMessage(Component.translatable("message.thieves_tides.fort.retake_reward").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    // ------------------------------------------------------------------ the people of the fort

    @Nullable
    static Mob spawnInFort(ServerLevel level, FortData.Fort f, EntityType<? extends Mob> type) {
        List<FortPlans.Marker> guards = FortPlans.get(built(f)).all("guard");
        BlockPos pos = guards.isEmpty() ? f.center()
                : FortPlans.world(f.base, f.rotation(), guards.get(level.random.nextInt(guards.size())).pos());
        Mob mob = type.create(level);
        if (mob == null) return null;
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        if (mob instanceof PathfinderMob pm) pm.restrictTo(f.center(), radius(f));
        level.addFreshEntity(mob);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.3, 0.5, 0.3, 0.02);
        return mob;
    }

    /** Back to full strength: 3 sailors at the outpost, one more per level, and a commander from the citadel on. */
    public static void refillGarrison(ServerLevel level, FortData.Fort f) {
        if (f.fallen || f.builtLevel <= 0) return;
        List<NavyEntity> guards = level.getEntitiesOfClass(NavyEntity.class, box(f, 3), n -> n.isAlive() && !(n instanceof NavyOfficerEntity)
                && !n.getTags().contains(FortGarrison.RECRUIT_TAG));
        boolean commander = guards.stream().anyMatch(n -> n instanceof dev.thievestides.entity.NavyCommanderEntity);
        int missing = garrisonSize(f) - guards.size();
        for (int i = 0; i < missing; i++) {
            EntityType<? extends Mob> type = built(f) >= 7 && !commander ? ThievesTides.NAVY_COMMANDER.get()
                    : (guards.size() + i) % 2 == 0 ? ThievesTides.MARINE.get() : ThievesTides.NAVY_SWORDSMAN.get();
            if (type == ThievesTides.NAVY_COMMANDER.get()) commander = true;
            Mob m = spawnInFort(level, f, type);
            if (m != null) m.addTag(GUARD_TAG);
        }
    }

    private static void spawnOfficer(ServerLevel level, FortData data, FortData.Fort f) {
        NavyOfficerEntity o = ThievesTides.NAVY_OFFICER.get().create(level);
        if (o == null) return;
        BlockPos pos = officerPost(f);
        o.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        o.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        o.setPersistenceRequired();
        o.restrictTo(pos, 4);
        o.getPersistentData().putLong(FORT_KEY, f.base.asLong());
        o.getPersistentData().putInt(ROT_KEY, Math.max(0, f.rot));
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
