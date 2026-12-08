package dev.thievestides;

import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.MarineEntity;
import dev.thievestides.entity.NavyCommanderEntity;
import dev.thievestides.entity.AdmiralEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.NavySwordsmanEntity;
import dev.thievestides.entity.NavyWardenEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.entity.SeatEntity;
import dev.thievestides.fort.FortPlans;
import dev.thievestides.ship.ShipEntity;
import dev.thievestides.world.NavyBasePiece;
import dev.thievestides.world.TortugaPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Admiral's base (world/NavyBasePiece) once raised: its garrison's orders, given once a second while a player is
 * near.
 * <ul>
 * <li>the gunners of the towers, of the pier and of every other gun of the walls stay by their guns (a gun fires only
 * with a sailor beside it);</li>
 * <li>(05/12) the patrols walk their stretch of rampart back and forth (never off it: one gone astray is brought back);
 * when a pirate ship comes within range, they run to the guns of the walls that bear on her; the guards of the prison
 * walk the corridors of their floor;</li>
 * <li>(05/12) the garrison lives there: breakfast, classes, the library, the training ground and the workshops in the
 * morning, lunch, duty again (the officers in the war room), dinner, the courtyard, the dormitories at night; the cooks
 * at their stoves, the instructors before their classes; the bell for the meals, the horn at dawn;</li>
 * <li>the guards hold the front stairs and the pier; the officers and commanders sit at their desks, the guards of
 * the prison at theirs, up from their chairs the moment there is someone to fight, back when it is over;</li>
 * <li>the wounded go to the rest rooms, lie down on a free bed until they are well, then go back to their posts;</li>
 * <li>the fallen are replaced, one every two minutes when there is no fight;</li>
 * <li>its prisoners (and everyone's: Tortuga's, the captives taken with handcuffs) fight nobody and nobody fights
 * them; the Behemoth Ravager in its cage likewise.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NavyBase {
    public static final ResourceKey<Structure> STRUCTURE = ResourceKey.create(Registries.STRUCTURE, ThievesTides.id("navy_base"));
    public static final TagKey<Structure> TAG = TagKey.create(Registries.STRUCTURE, ThievesTides.id("navy_base"));
    /** Every man of a base (his base, role, post and facing in his persistent data). */
    public static final String MEMBER = "thieves_tides_base";
    public static final String ROLE_GUNNER = "gunner", ROLE_PATROL = "patrol", ROLE_GUARD = "guard", ROLE_SEATED = "seated";
    /** (05/12) A round (its route: "round:w3", "round:p0"), a man who lives in the fortress (his day: NavyBase.day). */
    public static final String ROLE_ROUND = "round:", ROLE_RESIDENT = "resident";
    private static final String K_BASE = "TidesBase", K_ROLE = "TidesRole", K_POST = "TidesPost", K_YAW = "TidesYaw", K_STEP = "TidesStep", K_TYPE = "TidesType";
    private static final String K_DIR = "TidesDir", K_IDX = "TidesIdx", K_DUTY = "TidesDuty", K_LOST = "TidesLost", K_LAST = "TidesLast";
    /** A cfm chair's seat, above its block. */
    private static final double CHAIR = NavyEntity.CHAIR;
    private static final int RESPAWN = 2400;

    private NavyBase() {}

    /** Makes him a man of the base at `base`: his role and his post (a gun, a round, a door, his chair). */
    public static void enlist(NavyEntity n, BlockPos base, String role, BlockPos post, float yaw) {
        n.addTag(MEMBER);
        CompoundTag d = n.getPersistentData();
        d.putLong(K_BASE, base.asLong());
        d.putString(K_ROLE, role);
        d.putLong(K_POST, post.asLong());
        d.putFloat(K_YAW, yaw);
        d.putString(K_TYPE, EntityType.getKey(n.getType()).toString());
        n.setPersistenceRequired();
    }

    /** The beast in its cage: a prisoner too (no fight, no target), kept where it is. */
    public static void chain(Mob beast, BlockPos cage) {
        beast.addTag(NavyEntity.PRISONER);
        beast.setPersistenceRequired();
        if (beast instanceof net.minecraft.world.entity.PathfinderMob pm) pm.restrictTo(cage, 3);
    }

    public static boolean prisoner(Entity e) {
        return e != null && e.getTags().contains(NavyEntity.PRISONER);
    }

    // ------------------------------------------------------------------ prisoners fight nobody

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity who = event.getEntity(), to = event.getNewTarget();
        if (to == null) return;
        if (prisoner(who) || prisoner(to) && !(who instanceof Player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (prisoner(event.getSource().getEntity())) event.setCanceled(true);
    }

    // ------------------------------------------------------------------ the bases

    record Base(BlockPos center, Rotation rot) {}

    /** Plan markers of a base, in the world. */
    private static final Map<BlockPos, Map<String, List<BlockPos>>> MARKERS = new HashMap<>();

    static Map<String, List<BlockPos>> markers(Base b) {
        return MARKERS.computeIfAbsent(b.center.immutable(), k -> {
            Map<String, List<BlockPos>> out = new HashMap<>();
            Map<String, List<FortPlans.Marker>> routes = new HashMap<>();
            for (FortPlans.Marker m : TortugaPlan.navyBase().markers) {
                if (m.kind().equals("route")) {
                    routes.computeIfAbsent("route:" + m.arg().split(",")[0].trim(), x -> new ArrayList<>()).add(m);
                    continue;
                }
                if (m.kind().equals("act")) continue;                  // NavyBase.acts
                String key = m.kind() + (m.kind().equals("navy_gun") || m.kind().equals("gunner") ? ":" + m.arg() : "");
                out.computeIfAbsent(key, x -> new ArrayList<>()).add(FortPlans.world(b.center, b.rot, m.pos()));
            }
            // the rounds, their points in order
            routes.forEach((key, ms) -> {
                ms.sort(java.util.Comparator.comparingInt(m -> Integer.parseInt(m.arg().split(",")[1].trim())));
                List<BlockPos> w = new ArrayList<>();
                for (FortPlans.Marker m : ms) w.add(FortPlans.world(b.center, b.rot, m.pos()));
                out.put(key, w);
            });
            return out;
        });
    }

    /** A place where a man of the garrison spends an hour: where, facing where, with what in hand ("": as he is). */
    public record Spot(BlockPos pos, float yaw, String prop) {}

    private static final Map<BlockPos, Map<String, List<Spot>>> ACTS = new HashMap<>();

    /** The places of the day, by what is done there (eat, study, read, meet, teach, train, work, cook, sleep, lounge). */
    static Map<String, List<Spot>> acts(Base b) {
        return ACTS.computeIfAbsent(b.center.immutable(), k -> {
            Map<String, List<Spot>> out = new HashMap<>();
            for (FortPlans.Marker m : TortugaPlan.navyBase().markers) {
                if (!m.kind().equals("act")) continue;
                String[] a = m.arg().split(",", 3);
                float yaw = a.length > 1 ? yaw(b.rot, a[1]) : 0.0F;
                out.computeIfAbsent(a[0].trim(), x -> new ArrayList<>()).add(new Spot(FortPlans.world(b.center, b.rot, m.pos()), yaw, a.length > 2 ? a[2].trim() : ""));
            }
            return out;
        });
    }

    /** A yaw of the plan (degrees, 0: south), turned with the base. */
    public static float yaw(Rotation rot, String s) {
        try {
            float y = Float.parseFloat(s.trim());
            return rot.rotate(net.minecraft.core.Direction.fromYRot(y)).toYRot();
        } catch (NumberFormatException e) {
            return 0.0F;
        }
    }

    /** A man of the garrison, as the plan places him: his role, his kind, his post (where he is first raised). */
    public record Slot(String role, EntityType<? extends NavyEntity> type, BlockPos post, float yaw, int idx, String duty, int rank) {}

    /** The man of the garrison a marker of the plan stands for, or null (not a man, or not raised: wall gunners are the patrols'). */
    @Nullable
    public static Slot slot(FortPlans.Marker m, BlockPos w, Rotation rot) {
        String[] a = m.arg().split(",");
        return switch (m.kind()) {
            case "gunner" -> "post".equals(m.arg()) ? new Slot(ROLE_GUNNER, ThievesTides.MARINE.get(), w, 0.0F, 0, "", 0) : null;
            case "guard" -> new Slot(ROLE_GUARD, ThievesTides.NAVY_SWORDSMAN.get(), w, 0.0F, 0, "", 0);
            case "officer" -> new Slot(ROLE_SEATED, ThievesTides.NAVY_OFFICER.get(), w, yaw(rot, m.arg()), 0, "", 0);
            case "commander" -> new Slot(ROLE_SEATED, ThievesTides.NAVY_COMMANDER.get(), w, yaw(rot, m.arg()), 0, "", 0);
            case "jailer" -> new Slot(ROLE_SEATED, ThievesTides.NAVY_WARDEN.get(), w, yaw(rot, a.length > 1 ? a[1] : "0"), 0, "", num(a[0]));
            case "patroller" -> new Slot(ROLE_ROUND + a[0].trim(), num(a[1]) % 2 == 0 ? ThievesTides.NAVY_SWORDSMAN.get() : ThievesTides.MARINE.get(), w, 0.0F, 0, "", 0);
            case "warden" -> new Slot(ROLE_ROUND + "p" + a[0].trim(), ThievesTides.NAVY_WARDEN.get(), w, 0.0F, 0, "", num(a[0]));
            case "resident" -> {
                int i = num(a[0]);
                String duty = a.length > 1 ? a[1].trim() : "";
                EntityType<? extends NavyEntity> t = duty.equals("cook") ? ThievesTides.MARINE.get() : duty.equals("teach") || i % 5 == 4 ? ThievesTides.NAVY_OFFICER.get()
                        : i % 2 == 1 ? ThievesTides.NAVY_SWORDSMAN.get() : ThievesTides.MARINE.get();
                yield new Slot(ROLE_RESIDENT, t, w, 0.0F, i, duty, 0);
            }
            default -> null;
        };
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Raises the man of a slot at `at` (not yet added to the world), enlisted in the base at `center`. */
    @Nullable
    public static NavyEntity recruit(net.minecraft.world.level.ServerLevelAccessor level, Slot s, BlockPos center, BlockPos at, MobSpawnType why) {
        NavyEntity n = s.type().create(level.getLevel());
        if (n == null) return null;
        double y = at.getY() + (level.getBlockState(at).getBlock() instanceof BedBlock ? 0.6 : 0.0);
        n.moveTo(at.getX() + 0.5, y, at.getZ() + 0.5, s.role().equals(ROLE_SEATED) ? s.yaw() : level.getRandom().nextFloat() * 360.0F, 0.0F);
        n.finalizeSpawn(level, level.getCurrentDifficultyAt(at), why, null, null);
        if (n instanceof NavyWardenEntity w) w.setRank(s.rank());
        enlist(n, center, s.role(), s.post(), s.yaw());
        CompoundTag d = n.getPersistentData();
        d.putInt(K_IDX, s.idx());
        d.putString(K_DUTY, s.duty());
        // a man of the fortress finds his way across it (the dormitories are far from the mess halls)
        if (!s.role().startsWith(ROLE_GUNNER)) n.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(48.0);
        return n;
    }

    private static final Map<BlockPos, List<Slot>> SLOTS = new HashMap<>();

    static List<Slot> slots(Base b) {
        return SLOTS.computeIfAbsent(b.center.immutable(), k -> {
            List<Slot> out = new ArrayList<>();
            for (FortPlans.Marker m : TortugaPlan.navyBase().markers) {
                Slot s = slot(m, FortPlans.world(b.center, b.rot, m.pos()), b.rot);
                if (s != null) out.add(s);
            }
            return out;
        });
    }

    public static AABB box(BlockPos center) {
        return new AABB(center).inflate(100, 60, 100);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        long t = level.getGameTime();
        if (t % 20 != 13) return;
        Data data = Data.get(level);
        if (t % 100 == 13) discover(level, data);
        for (Data.Entry e : data.bases) {
            if (!level.isLoaded(e.base.center)) continue;
            boolean near = false;
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator() || p.distanceToSqr(e.base.center.getCenter()) >= 200 * 200) continue;
                near = true;
                // the deepest floor of the prison
                if (p.getY() < e.base.center.getY() - 24 && Math.abs(p.getX() - e.base.center.getX()) < 40 && Math.abs(p.getZ() - e.base.center.getZ()) < 40) {
                    Grudge.award(p, "navy_base_prison");
                }
            }
            if (near) orders(level, data, e);
        }
    }

    /** Where a player is, or near: the base he is in (its piece), remembered. */
    private static void discover(ServerLevel level, Data data) {
        for (ServerPlayer p : level.players()) {
            for (int dx = -96; dx <= 96; dx += 96) {
                for (int dz = -96; dz <= 96; dz += 96) {
                    BlockPos at = p.blockPosition().offset(dx, 0, dz);
                    if (!level.isLoaded(at)) continue;
                    StructureStart start = level.structureManager().getStructureWithPieceAt(at.atY(level.getSeaLevel()), STRUCTURE);
                    if (!start.isValid()) continue;
                    for (StructurePiece piece : start.getPieces()) {
                        if (piece instanceof NavyBasePiece nb && data.find(nb.center()) == null) {
                            data.bases.add(new Data.Entry(new Base(nb.center(), nb.rotation())));
                            data.setDirty();
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ orders

    private static String role(NavyEntity n) {
        return n.getPersistentData().getString(K_ROLE);
    }

    private static BlockPos post(NavyEntity n) {
        return BlockPos.of(n.getPersistentData().getLong(K_POST));
    }

    static List<NavyEntity> men(ServerLevel level, Base b) {
        long key = b.center.asLong();
        return level.getEntitiesOfClass(NavyEntity.class, box(b.center), n -> n.isAlive() && n.getTags().contains(MEMBER)
                && n.getPersistentData().getLong(K_BASE) == key);
    }

    static void orders(ServerLevel level, Data data, Data.Entry e) {
        Base b = e.base;
        Map<String, List<BlockPos>> mk = markers(b);
        List<NavyEntity> men = men(level, b);
        List<ShipEntity> ships = level.getEntitiesOfClass(ShipEntity.class, box(b.center).inflate(40, 0, 40),
                s -> s.cls.isPirate() && !s.isOwned() && s.sinkingTicks() == 0);
        List<BlockPos> wallGuns = mk.getOrDefault("navy_gun:wall", List.of()), wallSpots = mk.getOrDefault("gunner:wall", List.of());
        // the guns of the walls that bear on an enemy ship
        List<BlockPos> wanted = new ArrayList<>();
        if (!ships.isEmpty()) {
            for (BlockPos g : wallGuns) {
                if (!(level.getBlockEntity(g) instanceof PirateCannonBlockEntity gun)) continue;
                for (ShipEntity s : ships) {
                    if (gun.nearlyCovers(s)) {
                        BlockPos spot = nearest(wallSpots, g);
                        if (spot != null && spot.distSqr(g) < 9) wanted.add(spot);
                        break;
                    }
                }
            }
        }
        boolean fight = !ships.isEmpty();
        List<NavyEntity> free = new ArrayList<>(), rounds = new ArrayList<>(), residents = new ArrayList<>();
        for (NavyEntity n : men) {
            String role = role(n);
            BlockPos post = post(n);
            if (n.getTarget() != null) fight = true;
            // the wounded: to the rest rooms, until they are well (a man asleep in his own bed at night is not wounded)
            boolean resident = ROLE_RESIDENT.equals(role);
            boolean hurt = n.getHealth() < n.getMaxHealth() * 0.6F || n.isSleeping() && n.getHealth() < n.getMaxHealth() * 0.95F;
            if (hurt && n.getTarget() == null && !ROLE_SEATED.equals(role) && !(resident && n.isSleeping() && n.hasTask())
                    || n.isSleeping() && !resident) {
                n.manGun(null);
                n.guard(null);
                n.task(null, 0.0F, "", "");
                if (n.isPassenger()) n.stopRiding();
                if (!n.isSleeping() && n.tickCount % 3 == 0) {
                    BlockPos bed = freeBed(level, mk.getOrDefault("infirmary", List.of()), n.blockPosition());
                    if (bed != null && bed.distSqr(n.blockPosition()) > 100) n.walkTo(bed);
                }
                continue;
            }
            if (role.startsWith(ROLE_PATROL)) {
                // a patrol of the old rounds (before 05/12): to the stretch of rampart nearest him
                role = ROLE_ROUND + nearestRoute(mk, n.blockPosition(), "w");
                n.getPersistentData().putString(K_ROLE, role);
            }
            switch (role) {
                case ROLE_GUNNER -> n.manGun(post);
                case ROLE_GUARD -> n.guard(post);
                case ROLE_SEATED -> seat(n, post);
                case ROLE_RESIDENT -> residents.add(n);
                default -> {
                    if (role.startsWith(ROLE_ROUND)) {
                        rounds.add(n);
                        if (role.startsWith(ROLE_ROUND + "w")) free.add(n);
                    }
                }
            }
        }
        // the patrols of the walls: to the guns that bear, or on their round
        for (BlockPos spot : wanted) {
            NavyEntity best = null;
            double bd = Double.MAX_VALUE;
            for (NavyEntity n : free) {
                double d = n.blockPosition().distSqr(spot);
                if (d < bd) {
                    bd = d;
                    best = n;
                }
            }
            if (best == null) break;
            best.walkTo(null);
            best.manGun(spot);
            free.remove(best);
            rounds.remove(best);
        }
        for (NavyEntity n : rounds) {
            n.manGun(null);
            List<BlockPos> round = mk.getOrDefault("route:" + role(n).substring(ROLE_ROUND.length()), List.of());
            if (round.isEmpty() || n.getTarget() != null) continue;
            walkRound(level, n, round);
        }
        day(level, b, residents);
        admiral(level, b, mk);
        if (fight) e.quiet = 0;
        else e.quiet += 20;
        // the fallen are replaced, one every two minutes of quiet
        if (!fight && e.quiet >= RESPAWN && level.getNearestPlayer(b.center.getX(), b.center.getY(), b.center.getZ(), 150, false) != null) {
            e.quiet = RESPAWN - 400;
            replace(level, b, men);
        }
    }

    // ------------------------------------------------------------------ (05/12) the rounds

    /** The route (its id: "w3") of this kind ("w": the walls, "p": the prison) nearest to `at`. */
    private static String nearestRoute(Map<String, List<BlockPos>> mk, BlockPos at, String kind) {
        String best = kind + "0";
        double bd = Double.MAX_VALUE;
        for (Map.Entry<String, List<BlockPos>> en : mk.entrySet()) {
            if (!en.getKey().startsWith("route:" + kind)) continue;
            for (BlockPos p : en.getValue()) {
                double d = p.distSqr(at);
                if (d < bd) {
                    bd = d;
                    best = en.getKey().substring(6);
                }
            }
        }
        return best;
    }

    /**
     * Back and forth along his route, point after point. Gone astray (off the route for half a minute, pushed off a
     * wall, lost in the courtyard), he is brought back to it when no player is there to see it.
     */
    private static void walkRound(ServerLevel level, NavyEntity n, List<BlockPos> round) {
        CompoundTag d = n.getPersistentData();
        int dir = d.getInt(K_DIR) == 0 ? 1 : d.getInt(K_DIR);
        int step = Mth.clamp(d.getInt(K_STEP), 0, round.size() - 1);
        BlockPos near = nearest(round, n.blockPosition());
        if (near != null && near.distSqr(n.blockPosition()) > 10 * 10) {
            int lost = d.getInt(K_LOST) + 20;
            d.putInt(K_LOST, lost);
            if (lost >= 600 && unseen(level, n.blockPosition(), near)) {
                n.teleportTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
                n.getNavigation().stop();
                step = round.indexOf(near);
                d.putInt(K_LOST, 0);
            }
        } else {
            d.putInt(K_LOST, 0);
        }
        BlockPos to = round.get(step);
        if (round.size() > 1 && (n.blockPosition().distSqr(to) < 5 || n.idle() && n.tickCount % 200 < 20)) {
            if (step + dir < 0 || step + dir >= round.size()) dir = -dir;
            step += dir;
            to = round.get(step);
        }
        d.putInt(K_STEP, step);
        d.putInt(K_DIR, dir);
        n.walkTo(to);
    }

    /** No player near enough to see a man moved from `a` to `b`. */
    private static boolean unseen(ServerLevel level, BlockPos a, BlockPos b) {
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            if (p.blockPosition().distSqr(a) < 20 * 20 || p.blockPosition().distSqr(b) < 20 * 20) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ (05/12) the Admiral's inspection

    /** When the Admiral goes round (day time: half past eight in the morning, half past three in the afternoon). */
    public static final int[] INSPECTIONS = {2600, 9800};

    private static void admiral(ServerLevel level, Base b, Map<String, List<BlockPos>> mk) {
        List<BlockPos> way = mk.getOrDefault("route:adm", List.of());
        List<BlockPos> exit = mk.getOrDefault("inspect_exit", List.of());
        if (way.isEmpty() || exit.isEmpty()) return;
        int t = (int) Math.floorMod(level.getDayTime(), 24000L);
        for (AdmiralEntity a : level.getEntitiesOfClass(AdmiralEntity.class, box(b.center), AdmiralEntity::isAlive)) {
            a.setInspection(way, exit.get(0));
            for (int when : INSPECTIONS) {
                if (t >= when && t < when + 20 && !a.inspecting() && a.desk() != null) a.startInspection(0);
            }
        }
    }

    /** The Admiral of the bases near a player off on his inspection now, at `step` of his way (/tides admiral inspect, the pictures). */
    public static int inspectNow(ServerLevel level, int step) {
        Data data = Data.get(level);
        int n = 0;
        for (Data.Entry e : data.bases) {
            if (!level.isLoaded(e.base.center)) continue;
            Map<String, List<BlockPos>> mk = markers(e.base);
            admiral(level, e.base, mk);
            for (AdmiralEntity a : level.getEntitiesOfClass(AdmiralEntity.class, box(e.base.center), AdmiralEntity::isAlive)) {
                if (a.startInspection(step)) n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ (05/12) the day of the garrison

    /** Morning duties, in turn by man; the officers in the war room in the afternoon. */
    private static final String[] MORNING = {"study", "read", "train", "work"}, AFTERNOON = {"train", "work", "read", "study"};
    /** Lines said aloud now and then (talk.thieves_tides.life.&lt;kind&gt;.N): how many by kind. */
    private static final Map<String, Integer> LINES = Map.of("teach", 8, "cook", 5, "eat", 5, "train", 4, "lounge", 4, "work", 3);

    /**
     * What a man of the fortress does at this hour of the day (day time 0: six in the morning): breakfast, duty, lunch,
     * duty, the courtyard, dinner, the courtyard, his bed; the cooks at their stoves from dawn to the evening meal, the
     * instructors before their classes when the others have duty.
     */
    public static String hour(long dayTime, int idx, String duty, boolean officer) {
        int t = (int) Math.floorMod(dayTime, 24000L);
        if (t >= 13500 && t < 23000) return "sleep";
        if (t >= 23000) return "lounge";
        if (duty.equals("cook")) return t < 12500 ? "cook" : "lounge";
        if (t < 1000 || t >= 5000 && t < 6500 || t >= 11000 && t < 12500) return "eat";
        if (t >= 10500) return "lounge";
        if (duty.equals("teach")) return "teach";
        if (t < 5000) return MORNING[Math.floorMod(idx, MORNING.length)];
        return officer ? "meet" : AFTERNOON[Math.floorMod(idx + 1, AFTERNOON.length)];
    }

    private static void day(ServerLevel level, Base b, List<NavyEntity> residents) {
        Map<String, List<Spot>> acts = acts(b);
        long time = level.getDayTime();
        int t = (int) Math.floorMod(time, 24000L);
        // the bell for the meals, the horn at dawn
        if (!residents.isEmpty()) {
            List<Spot> stoves = acts.getOrDefault("cook", List.of());
            BlockPos kitchen = stoves.isEmpty() ? b.center.above(9) : stoves.get(0).pos();
            for (int meal : new int[]{0, 5000, 11000}) {
                if (t >= meal && t < meal + 20) {
                    level.playSound(null, kitchen, net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.NEUTRAL, 3.0F, 1.0F);
                    level.playSound(null, b.center.above(9), net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.NEUTRAL, 3.0F, 0.9F);
                }
            }
            if (t >= 23000 && t < 23020) {
                level.playSound(null, b.center.above(12), net.minecraft.sounds.SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(),
                        net.minecraft.sounds.SoundSource.NEUTRAL, 6.0F, 1.0F);
            }
        }
        residents.sort(java.util.Comparator.comparingInt(n -> n.getPersistentData().getInt(K_IDX)));
        Map<String, Integer> taken = new HashMap<>();
        for (NavyEntity n : residents) {
            if (n.getTarget() != null) continue;
            CompoundTag d = n.getPersistentData();
            String what = hour(time, d.getInt(K_IDX), d.getString(K_DUTY), n instanceof NavyOfficerEntity);
            Spot spot;
            if (what.equals("sleep")) {
                BlockPos bed = post(n);
                BlockState st = level.getBlockState(bed);
                boolean mine = n.isSleeping() && n.getSleepingPos().map(bed::equals).orElse(false);
                if (!(st.getBlock() instanceof BedBlock) || st.getValue(BedBlock.OCCUPIED) && !mine) {
                    // his bed is taken (a wounded man in it): the nearest free one
                    BlockPos other = n.isSleeping() ? n.getSleepingPos().orElse(null) : freeBed(level, acts.getOrDefault("sleep", List.of()).stream().map(Spot::pos).toList(), bed);
                    if (other == null) continue;
                    bed = other;
                }
                spot = new Spot(bed, 0.0F, "");
            } else {
                List<Spot> list = acts.getOrDefault(what, List.of());
                if (list.isEmpty()) {
                    n.task(null, 0.0F, "", "");
                    continue;
                }
                int j = taken.merge(what, 1, Integer::sum) - 1;
                spot = list.get(j % list.size());
            }
            n.task(spot.pos(), spot.yaw(), what, spot.prop());
            astray(level, n, spot.pos());
            if (n.atTask()) life(level, n, what);
        }
    }

    /** A man who cannot find his way (half a minute without getting closer): put there when nobody sees it. */
    private static void astray(ServerLevel level, NavyEntity n, BlockPos to) {
        CompoundTag d = n.getPersistentData();
        float dist = (float) Math.sqrt(n.blockPosition().distSqr(to));
        if (dist < 3.0F || n.atTask()) {
            d.putInt(K_LOST, 0);
            d.putFloat(K_LAST, dist);
            return;
        }
        if (dist < d.getFloat(K_LAST) - 0.75F) {
            d.putInt(K_LOST, 0);
            d.putFloat(K_LAST, dist);
            return;
        }
        int lost = d.getInt(K_LOST) + 20;
        d.putInt(K_LOST, lost);
        if (lost >= 600 && unseen(level, n.blockPosition(), to)) {
            if (n.isPassenger()) n.stopRiding();
            n.teleportTo(to.getX() + 0.5, to.getY() + (level.getBlockState(to).getBlock() instanceof BedBlock ? 0.6 : 0.0), to.getZ() + 0.5);
            n.getNavigation().stop();
            d.putInt(K_LOST, 0);
            d.putFloat(K_LAST, 0.0F);
        }
    }

    /** What is heard near a man at his task: a line now and then (the instructor more often), the advancements. */
    private static void life(ServerLevel level, NavyEntity n, String what) {
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.distanceToSqr(n) < 12 * 12) near.add(p);
        if (near.isEmpty()) return;
        if (what.equals("eat")) for (ServerPlayer p : near) if (p.distanceToSqr(n) < 8 * 8) Grudge.award(p, "navy_base_mess");
        Integer count = LINES.get(what);
        if (count == null || level.random.nextInt(what.equals("teach") ? 10 : 45) != 0) return;
        net.minecraft.network.chat.Component msg = net.minecraft.network.chat.Component.empty()
                .append(net.minecraft.network.chat.Component.literal("<").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
                .append(n.getDisplayName().copy().withStyle(net.minecraft.ChatFormatting.DARK_AQUA))
                .append(net.minecraft.network.chat.Component.literal("> ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
                .append(net.minecraft.network.chat.Component.translatable("talk.thieves_tides.life." + what + "." + level.random.nextInt(count))
                        .withStyle(net.minecraft.ChatFormatting.ITALIC));
        for (ServerPlayer p : near) {
            p.sendSystemMessage(msg);
            if (what.equals("teach")) Grudge.award(p, "navy_base_class");
        }
    }

    /** Sits him at his desk when there is nobody to fight; up when there is. */
    private static void seat(NavyEntity n, BlockPos chair) {
        float yaw = n.getPersistentData().getFloat(K_YAW);
        if (n.getTarget() != null) {
            if (n.isPassenger()) n.stopRiding();
            n.guard(chair);
            return;
        }
        if (n.isPassenger()) return;
        double d = n.distanceToSqr(chair.getX() + 0.5, chair.getY(), chair.getZ() + 0.5);
        if (d < 2.5 * 2.5) {
            n.getNavigation().stop();
            if (!SeatEntity.sitAt(n, chair, yaw, CHAIR) && d < 1.5) {
                n.setYRot(yaw);
                n.setYBodyRot(yaw);
            }
        } else {
            n.guard(chair);
            n.getNavigation().moveTo(chair.getX() + 0.5, chair.getY(), chair.getZ() + 0.5, 0.9);
            if (d > 40 * 40) n.teleportTo(chair.getX() + 0.5, chair.getY(), chair.getZ() + 0.5);
        }
    }

    @Nullable
    private static BlockPos nearest(List<BlockPos> list, BlockPos to) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : list) {
            double d = p.distSqr(to);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    @Nullable
    private static BlockPos freeBed(ServerLevel level, List<BlockPos> beds, BlockPos from) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : beds) {
            BlockState st = level.getBlockState(p);
            if (!(st.getBlock() instanceof BedBlock) || st.getValue(BedBlock.OCCUPIED)) continue;
            double d = p.distSqr(from);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    /** A post whose man is gone (dead): a new one, come out of the rest rooms. */
    private static void replace(ServerLevel level, Base b, List<NavyEntity> men) {
        Map<String, List<BlockPos>> mk = markers(b);
        java.util.Set<Long> held = new java.util.HashSet<>();
        for (NavyEntity n : men) held.add(n.getPersistentData().getLong(K_POST));
        Slot slot = null;
        for (Slot s : slots(b)) {
            if (!held.contains(s.post().asLong())) {
                slot = s;
                break;
            }
        }
        if (slot == null) return;
        List<BlockPos> beds = mk.getOrDefault("infirmary", List.of());
        if (beds.isEmpty()) return;
        BlockPos from = beds.get(level.random.nextInt(beds.size())).above();
        NavyEntity n = recruit(level, slot, b.center, from, MobSpawnType.EVENT);
        if (n != null) level.addFreshEntity(n);
    }

    // ------------------------------------------------------------------ saved

    static final class Data extends SavedData {
        static final class Entry {
            final Base base;
            int quiet;

            Entry(Base base) {
                this.base = base;
            }
        }

        final List<Entry> bases = new ArrayList<>();

        @Nullable
        Entry find(BlockPos center) {
            for (Entry e : bases) if (e.base.center.equals(center)) return e;
            return null;
        }

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "thieves_tides_navy_bases");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            ListTag list = tag.getList("Bases", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                d.bases.add(new Entry(new Base(BlockPos.of(t.getLong("Center")), Rotation.values()[Math.floorMod(t.getInt("Rot"), 4)])));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Entry e : bases) {
                CompoundTag t = new CompoundTag();
                t.putLong("Center", e.base.center.asLong());
                t.putInt("Rot", e.base.rot.ordinal());
                list.add(t);
            }
            tag.put("Bases", list);
            return tag;
        }
    }

    /**
     * Everyone of the bases near a player at once where his hour wants him (the residents at their places, the rounds on
     * their routes): for the pictures (AutoShot) and /tides navybase settle.
     */
    public static void settle(ServerLevel level) {
        Data data = Data.get(level);
        for (Data.Entry e : data.bases) {
            if (!level.isLoaded(e.base.center)) continue;
            orders(level, data, e);
            Map<String, List<BlockPos>> mk = markers(e.base);
            for (NavyEntity n : men(level, e.base)) {
                String role = role(n);
                BlockPos to = null;
                if (ROLE_RESIDENT.equals(role)) to = n.taskAt();
                else if (role.startsWith(ROLE_ROUND)) {
                    List<BlockPos> round = mk.getOrDefault("route:" + role.substring(ROLE_ROUND.length()), List.of());
                    if (!round.isEmpty()) to = round.get(Mth.clamp(n.getPersistentData().getInt(K_STEP), 0, round.size() - 1));
                }
                if (to == null || n.atTask()) continue;
                if (n.isPassenger()) n.stopRiding();
                if (n.isSleeping()) n.stopSleeping();
                boolean bed = level.getBlockState(to).getBlock() instanceof BedBlock;
                // beside a seat or a bed (he sits or lies down by himself), on a spot to stand on
                n.teleportTo(to.getX() + 0.5, to.getY() + (bed ? 0.6 : 0.0), to.getZ() + 0.5);
                n.getNavigation().stop();
            }
        }
    }

    /** A base placed by hand (/tides navybase build): known at once. */
    public static void register(ServerLevel level, BlockPos center, Rotation rot) {
        Data d = Data.get(level);
        if (d.find(center) == null) {
            d.bases.add(new Data.Entry(new Base(center, rot)));
            d.setDirty();
        }
    }
}
