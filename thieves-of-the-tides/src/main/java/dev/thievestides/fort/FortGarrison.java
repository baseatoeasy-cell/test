package dev.thievestides.fort;

import dev.thievestides.Standing;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.MarineEntity;
import dev.thievestides.entity.NavyCommanderEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The people of a fort between and during raids: in peace they walk their rounds from building to building; when a
 * pirate ship comes within range the sailors run to the guns that bear on her (a gun fires only with a sailor beside it);
 * when pirates come over land, the others gather round the officer. The fallen come back one by one, and the commander
 * can hire more at the desk.
 */
public final class FortGarrison {
    public static final String RECRUIT_TAG = "thieves_tides_fort_recruit";
    /** Hired at the desk: swordsman, rifleman, second officer, commander. Base prices in doubloons. */
    public static final int[] RECRUIT_COST = {8, 10, 30, 60};

    /** (sailor's spot, gun muzzle) of each gun of a fort level, world positions. */
    private static final Map<Long, List<BlockPos[]>> POSTS = new HashMap<>();

    private FortGarrison() {}

    static List<BlockPos[]> gunPosts(FortData.Fort f) {
        long key = (f.base.asLong() * 31 + Forts.built(f) * 4L + Math.max(0, f.rot)) * 7 + Forts.guns(f);
        return POSTS.computeIfAbsent(key, k -> {
            List<BlockPos[]> out = new ArrayList<>();
            List<BlockPos> heads = new ArrayList<>();
            for (Map.Entry<Long, BlockState> e : Forts.standing(f).entrySet()) {
                BlockState st = e.getValue();
                if (st.is(ThievesTides.CANNON.get()) && st.getValue(PirateCannonBlock.PART) == BedPart.HEAD) heads.add(BlockPos.of(e.getKey()));
            }
            List<FortPlans.Marker> gunners = new ArrayList<>(FortPlans.get(Forts.built(f)).all("gunner"));
            for (int t = 1; t <= Forts.guns(f); t++) gunners.addAll(FortPlans.extra(t).all("gunner"));
            for (FortPlans.Marker m : gunners) {
                BlockPos best = null;
                double bd = 6.5;
                for (BlockPos h : heads) {
                    double d = h.distSqr(m.pos());
                    if (d <= bd) {
                        bd = d;
                        best = h;
                    }
                }
                if (best != null) out.add(new BlockPos[]{FortPlans.world(f.base, f.rotation(), m.pos()), FortPlans.world(f.base, f.rotation(), best)});
            }
            return out;
        });
    }

    private static boolean recruit(Entity e) {
        return e.getTags().contains(RECRUIT_TAG);
    }

    /** The sailors of the fort (not the officer at his desk), recruits included. */
    static List<NavyEntity> men(ServerLevel level, FortData.Fort f) {
        return level.getEntitiesOfClass(NavyEntity.class, Forts.box(f, 3), n -> n.isAlive() && !n.isPassenger()
                && (!(n instanceof NavyOfficerEntity) || recruit(n)));
    }

    private static final Map<Long, List<BlockPos>> BEDS = new HashMap<>();

    /** The beds of the fort as built (world positions of their heads), where the hurt go to heal. */
    public static List<BlockPos> beds(FortData.Fort f) {
        long key = f.base.asLong() * 31 + Forts.built(f) * 4L + Math.max(0, f.rot);
        return BEDS.computeIfAbsent(key, k -> {
            List<BlockPos> out = new ArrayList<>();
            for (Map.Entry<Long, BlockState> e : FortPlans.full(Forts.built(f)).entrySet()) {
                BlockState st = e.getValue();
                if (st.getBlock() instanceof net.minecraft.world.level.block.BedBlock && st.getValue(net.minecraft.world.level.block.BedBlock.PART) == BedPart.HEAD) {
                    out.add(FortPlans.world(f.base, f.rotation(), BlockPos.of(e.getKey())));
                }
            }
            return out;
        });
    }

    /** How dangerous a sailor is: the strongest guard the officer. */
    static double strength(NavyEntity n) {
        var attack = n.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        return n.getMaxHealth() + 3.0 * (attack == null ? 0.0 : attack.getValue())
                + (n instanceof NavyCommanderEntity ? 40 : n instanceof NavyOfficerEntity ? 20 : 0);
    }

    /** The officer keeps to his desk: back there when he strays, put back if he cannot find his way. */
    static void keepOfficer(ServerLevel level, FortData.Fort f) {
        NavyOfficerEntity o = Forts.officer(level, f);
        if (o == null) return;
        BlockPos post = Forts.officerPost(f);
        o.restrictTo(post, 2);
        double d = o.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
        if (d <= 2.25) {
            f.officerAway = 0;
            return;
        }
        if (++f.officerAway > 20 || d > 32 * 32) {
            o.teleportTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
            o.getNavigation().stop();
            f.officerAway = 0;
        } else if (o.getTarget() == null || o.getTarget().distanceToSqr(o) > 25.0) {
            o.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.9);
        }
    }

    /** Upgrades of the war table on the men: drill (health, blows), infirmary (healing in bed). */
    private static final java.util.UUID DRILL_HEALTH = java.util.UUID.fromString("6c1f7a3e-2b1d-4c8e-9a51-7f0d3e2b9c41");
    private static final java.util.UUID DRILL_ATTACK = java.util.UUID.fromString("0e9d5b72-8f34-4a6c-b1e2-5c7a9d3f1e08");

    private static void drill(NavyEntity n, java.util.UUID id, net.minecraft.world.entity.ai.attributes.Attribute attr, double amount) {
        var inst = n.getAttribute(attr);
        if (inst == null) return;
        var mod = inst.getModifier(id);
        if (mod != null && mod.getAmount() == amount) return;
        if (mod != null) inst.removeModifier(id);
        if (amount > 0) {
            inst.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, "Fort drill", amount,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static void upkeep(FortData.Fort f, List<NavyEntity> men) {
        double drill = 0.25 * f.upgrade(FortUpgrades.DRILL);
        int infirmary = f.upgrade(FortUpgrades.INFIRMARY);
        for (NavyEntity n : men) {
            drill(n, DRILL_HEALTH, net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, drill);
            drill(n, DRILL_ATTACK, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, drill);
            if (infirmary > 0 && n.isSleeping()) n.heal(infirmary);
        }
    }

    /** Once a second: alert or peace, and what each one does. */
    static void orders(ServerLevel level, FortData.Fort f) {
        keepOfficer(level, f);
        List<NavyEntity> men = men(level, f);
        if (men.isEmpty()) return;
        upkeep(f, men);
        List<ShipEntity> ships = level.getEntitiesOfClass(ShipEntity.class, Forts.box(f, 60),
                s -> s.cls.isPirate() && !s.isOwned() && s.sinkingTicks() == 0);
        List<PirateEntity> raiders = level.getEntitiesOfClass(PirateEntity.class, Forts.box(f, 16), p -> p.isAlive() && !p.isPassenger());
        boolean alert = !ships.isEmpty() || !raiders.isEmpty();
        BlockPos officer = Forts.officerPost(f);
        // the four strongest stay by the officer, always (one fewer when that would leave no gunner against a ship)
        List<NavyEntity> byStrength = new ArrayList<>(men);
        byStrength.sort((a, b) -> Double.compare(strength(b), strength(a)));
        int escort = Math.min(4, men.size());
        if (!ships.isEmpty() && men.size() <= 4 && men.size() > 1) escort = men.size() - 1;
        for (int i = 0; i < byStrength.size(); i++) {
            NavyEntity n = byStrength.get(i);
            if (i < escort) {
                n.manGun(null);
                n.walkTo(null);
                n.guard(officer);
            }
        }
        List<NavyEntity> free = new ArrayList<>(byStrength.subList(escort, byStrength.size()));
        if (!alert) {
            peace(level, f, free);
            return;
        }
        // the guns that bear (or nearly) on an enemy get a gunner, riflemen first
        free.sort((a, b) -> Integer.compare(a instanceof MarineEntity ? 0 : 1, b instanceof MarineEntity ? 0 : 1));
        List<BlockPos[]> posts = new ArrayList<>(gunPosts(f));
        // with raiders inside, half of the others go for them with blade and musket
        int hunters = raiders.isEmpty() ? 0 : (free.size() + 1) / 2;
        for (BlockPos[] post : posts) {
            if (free.size() <= hunters) break;
            if (!(level.getBlockEntity(post[1]) instanceof PirateCannonBlockEntity gun) || gun.getCrew() != PirateCannonBlockEntity.Crew.NAVY) continue;
            boolean bears = false;
            for (ShipEntity s : ships) if (gun.nearlyCovers(s)) bears = true;
            for (PirateEntity p : raiders) if (!bears && gun.covers(p)) bears = true;
            if (!bears) continue;
            NavyEntity best = null;
            double bd = Double.MAX_VALUE;
            for (NavyEntity n : free) {
                double d = n.blockPosition().distSqr(post[0]) * (n.gunPost() != null && n.gunPost().equals(post[0]) ? 0.01 : 1.0);
                if (d < bd) {
                    bd = d;
                    best = n;
                }
            }
            if (best == null) break;
            best.walkTo(null);
            best.guard(null);
            best.manGun(post[0]);
            free.remove(best);
        }
        for (NavyEntity n : free) {
            n.manGun(null);
            n.guard(null);
            PirateEntity nearest = null;
            double bd = Double.MAX_VALUE;
            for (PirateEntity p : raiders) {
                double d = p.distanceToSqr(n);
                if (d < bd) {
                    bd = d;
                    nearest = p;
                }
            }
            if (nearest != null) {
                if (n.getTarget() == null || !n.getTarget().isAlive()) n.setTarget(nearest);
                n.walkTo(nearest.blockPosition());
            } else {
                n.guard(officer);
            }
        }
    }

    /** Peace: rounds from post to post, a visit to a building, the walls, a tower; the hurt go to bed. */
    private static void peace(ServerLevel level, FortData.Fort f, List<NavyEntity> men) {
        FortPlans.Plan plan = FortPlans.get(Forts.built(f));
        List<FortPlans.Marker> spots = new ArrayList<>(plan.all("patrol"));
        spots.addAll(plan.all("guard"));
        List<BlockPos> beds = beds(f);
        BlockPos centre = f.center();
        int r = Forts.radius(f);
        for (NavyEntity n : men) {
            n.manGun(null);
            n.guard(null);
            // back inside the walls after a fight, and on with the rounds
            double away = n.distanceToSqr(centre.getX() + 0.5, n.getY(), centre.getZ() + 0.5);
            if (away > (r + 2.0) * (r + 2.0) && n.getTarget() == null && !spots.isEmpty()) {
                BlockPos to = FortPlans.world(f.base, f.rotation(), spots.get(level.random.nextInt(spots.size())).pos());
                if (away > (r + 48.0) * (r + 48.0)) n.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                else if (n.getNavigation().isDone()) n.walkTo(to);
                continue;
            }
            if (!n.idle() || n.isSleeping()) continue;
            if (n.getHealth() < n.getMaxHealth() * 0.75F && !beds.isEmpty()) {
                BlockPos bed = null;
                double bd = Double.MAX_VALUE;
                for (BlockPos b : beds) {
                    double d = b.distSqr(n.blockPosition());
                    if (d < bd) {
                        bd = d;
                        bed = b;
                    }
                }
                if (bd > 100) n.walkTo(bed);           // close enough, the sailor finds a free bed himself
                continue;
            }
            if (!spots.isEmpty() && level.random.nextInt(14) == 0) {
                BlockPos to = FortPlans.world(f.base, f.rotation(), spots.get(level.random.nextInt(spots.size())).pos());
                n.walkTo(to);
            }
        }
    }

    /** The raid is over: everyone lets go of the chase and goes back to the rounds. */
    static void recall(ServerLevel level, FortData.Fort f) {
        FortPlans.Plan plan = FortPlans.get(Forts.built(f));
        List<FortPlans.Marker> spots = new ArrayList<>(plan.all("patrol"));
        spots.addAll(plan.all("guard"));
        for (NavyEntity n : men(level, f)) {
            n.manGun(null);
            n.guard(null);
            if (n.getTarget() != null && !(n.getTarget() instanceof net.minecraft.world.entity.player.Player)) n.setTarget(null);
            if (!spots.isEmpty()) n.walkTo(FortPlans.world(f.base, f.rotation(), spots.get(level.random.nextInt(spots.size())).pos()));
        }
    }

    /** Between raids the fallen are replaced, one every minute. */
    static void refill(ServerLevel level, FortData.Fort f) {
        long now = level.getGameTime();
        if (now - f.refillAt < 1200) return;
        f.refillAt = now;
        List<NavyEntity> guards = level.getEntitiesOfClass(NavyEntity.class, Forts.box(f, 3), n -> n.isAlive() && !(n instanceof NavyOfficerEntity) && !recruit(n));
        if (guards.size() >= Forts.garrisonSize(f)) return;
        boolean commander = guards.stream().anyMatch(n -> n instanceof NavyCommanderEntity);
        EntityType<? extends Mob> type = Forts.built(f) >= 7 && !commander ? ThievesTides.NAVY_COMMANDER.get()
                : guards.size() % 2 == 0 ? ThievesTides.MARINE.get() : ThievesTides.NAVY_SWORDSMAN.get();
        Mob m = Forts.spawnInFort(level, f, type);
        if (m != null) m.addTag(Forts.GUARD_TAG);
    }

    /** Guns of the fort: still standing, of the plan, served right now. */
    public static int[] gunCount(ServerLevel level, FortData.Fort f) {
        int standing = 0, total = 0;
        for (Map.Entry<Long, BlockState> e : Forts.standing(f).entrySet()) {
            BlockState st = e.getValue();
            if (!st.is(ThievesTides.CANNON.get()) || st.getValue(PirateCannonBlock.PART) != BedPart.HEAD) continue;
            total++;
            if (level.getBlockState(FortPlans.world(f.base, f.rotation(), BlockPos.of(e.getKey()))).is(ThievesTides.CANNON.get())) standing++;
        }
        int served = 0;
        for (NavyEntity n : men(level, f)) {
            if (n.gunPost() != null && n.distanceToSqr(n.gunPost().getX() + 0.5, n.gunPost().getY(), n.gunPost().getZ() + 0.5) < 4.0) served++;
        }
        return new int[]{standing, total, served};
    }

    public static int regulars(ServerLevel level, FortData.Fort f) {
        return level.getEntitiesOfClass(NavyEntity.class, Forts.box(f, 3), n -> n.isAlive() && !(n instanceof NavyOfficerEntity) && !recruit(n)).size();
    }

    public static int recruits(ServerLevel level, FortData.Fort f) {
        return level.getEntitiesOfClass(NavyEntity.class, Forts.box(f, 3), n -> n.isAlive() && recruit(n)).size();
    }

    public static int maxRecruits(FortData.Fort f) {
        return 4 + Forts.built(f);
    }

    public static int recruitCost(ServerPlayer player, int kind) {
        return Math.max(1, Math.round(RECRUIT_COST[kind] * Math.max(0.5F, Standing.rank(player).prices)));
    }

    /** The commander hires a sailor at the desk (kind 0 swordsman, 1 rifleman, 2 second officer, 3 commander). */
    static void hire(ServerPlayer player, FortData.Fort f, int kind) {
        ServerLevel level = player.serverLevel();
        if (!player.getUUID().equals(f.warden)) {
            Forts.say(player, "message.thieves_tides.fort.not_warden", ChatFormatting.RED);
            return;
        }
        if (f.fallen || f.builtLevel <= 0 || f.job != null) {
            Forts.say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
            return;
        }
        if (recruits(level, f) >= maxRecruits(f)) {
            Forts.say(player, "message.thieves_tides.fort.recruit_full", ChatFormatting.RED, maxRecruits(f));
            return;
        }
        if (!Forts.pay(player, recruitCost(player, kind))) return;
        EntityType<? extends Mob> type = switch (kind) {
            case 1 -> ThievesTides.MARINE.get();
            case 2 -> ThievesTides.NAVY_OFFICER.get();
            case 3 -> ThievesTides.NAVY_COMMANDER.get();
            default -> ThievesTides.NAVY_SWORDSMAN.get();
        };
        Mob m = Forts.spawnInFort(level, f, type);
        if (m == null) return;
        m.addTag(Forts.GUARD_TAG);
        m.addTag(RECRUIT_TAG);
        Forts.say(player, "message.thieves_tides.fort.recruited", ChatFormatting.AQUA, m.getType().getDescription());
        level.playSound(null, m.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }
}
