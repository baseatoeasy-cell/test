package dev.thievestides;

import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.MarineEntity;
import dev.thievestides.entity.NavyCommanderEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.NavySwordsmanEntity;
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
 * <li>the gunners of the towers and of the pier stay by their guns (a gun fires only with a sailor beside it);</li>
 * <li>the patrols walk their round of the ramparts or of the quay; when a pirate ship comes within range, they run to
 * the guns of the walls that bear on her;</li>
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
    private static final String K_BASE = "TidesBase", K_ROLE = "TidesRole", K_POST = "TidesPost", K_YAW = "TidesYaw", K_STEP = "TidesStep", K_TYPE = "TidesType";
    /** A cfm chair's seat, above its block. */
    private static final double CHAIR = 0.55;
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
            for (FortPlans.Marker m : TortugaPlan.navyBase().markers) {
                String key = m.kind() + (m.kind().equals("patrol") ? ":" + m.arg().split(",")[0] : m.kind().equals("navy_gun") || m.kind().equals("gunner") ? ":" + m.arg() : "");
                out.computeIfAbsent(key, x -> new ArrayList<>()).add(FortPlans.world(b.center, b.rot, m.pos()));
            }
            // the rounds in their order
            for (String ring : new String[]{"patrol:0", "patrol:1"}) {
                List<FortPlans.Marker> ms = new ArrayList<>();
                for (FortPlans.Marker m : TortugaPlan.navyBase().markers) if (m.kind().equals("patrol") && m.arg().startsWith(ring.substring(7) + ",")) ms.add(m);
                ms.sort(java.util.Comparator.comparingInt(m -> Integer.parseInt(m.arg().split(",")[1].trim())));
                List<BlockPos> w = new ArrayList<>();
                for (FortPlans.Marker m : ms) w.add(FortPlans.world(b.center, b.rot, m.pos()));
                out.put(ring, w);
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
        List<NavyEntity> free = new ArrayList<>();
        for (NavyEntity n : men) {
            String role = role(n);
            BlockPos post = post(n);
            if (n.getTarget() != null) fight = true;
            // the wounded: to the rest rooms, until they are well
            boolean hurt = n.getHealth() < n.getMaxHealth() * 0.6F || n.isSleeping() && n.getHealth() < n.getMaxHealth() * 0.95F;
            if (hurt && n.getTarget() == null && !ROLE_SEATED.equals(role) || n.isSleeping()) {
                n.manGun(null);
                n.guard(null);
                if (n.isPassenger()) n.stopRiding();
                if (!n.isSleeping() && n.tickCount % 3 == 0) {
                    BlockPos bed = freeBed(level, mk.getOrDefault("infirmary", List.of()), n.blockPosition());
                    if (bed != null && bed.distSqr(n.blockPosition()) > 100) n.walkTo(bed);
                }
                continue;
            }
            switch (role) {
                case ROLE_GUNNER -> n.manGun(post);
                case ROLE_GUARD -> n.guard(post);
                case ROLE_SEATED -> seat(n, post);
                default -> {
                    if (role.startsWith(ROLE_PATROL)) free.add(n);
                }
            }
        }
        // the patrols: to the guns that bear, or on their round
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
        }
        for (NavyEntity n : free) {
            n.manGun(null);
            List<BlockPos> round = mk.getOrDefault(ROLE_PATROL + ":" + role(n).substring(ROLE_PATROL.length()), List.of());
            if (round.isEmpty() || n.getTarget() != null) continue;
            CompoundTag d = n.getPersistentData();
            int step = Math.floorMod(d.getInt(K_STEP), round.size());
            BlockPos to = round.get(step);
            if (n.blockPosition().distSqr(to) < 6 || n.idle() && n.tickCount % 200 < 20) {
                step = (step + 1) % round.size();
                d.putInt(K_STEP, step);
                to = round.get(step);
            }
            n.walkTo(to);
        }
        if (fight) e.quiet = 0;
        else e.quiet += 20;
        // the fallen are replaced, one every two minutes of quiet
        if (!fight && e.quiet >= RESPAWN && level.getNearestPlayer(b.center.getX(), b.center.getY(), b.center.getZ(), 150, false) != null) {
            e.quiet = RESPAWN - 400;
            replace(level, b, men);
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
        String role = null, type = null;
        BlockPos post = null;
        float yaw = 0.0F;
        for (BlockPos p : mk.getOrDefault("gunner:post", List.of())) {
            if (!held.contains(p.asLong())) {
                role = ROLE_GUNNER;
                post = p;
                type = "thieves_tides:marine";
                break;
            }
        }
        if (post == null) {
            for (BlockPos p : mk.getOrDefault("guard", List.of())) {
                if (!held.contains(p.asLong())) {
                    role = ROLE_GUARD;
                    post = p;
                    type = "thieves_tides:navy_swordsman";
                    break;
                }
            }
        }
        if (post == null) return;
        List<BlockPos> beds = mk.getOrDefault("infirmary", List.of());
        if (beds.isEmpty()) return;
        BlockPos from = beds.get(level.random.nextInt(beds.size())).above();
        EntityType<?> t = EntityType.byString(type).orElse(null);
        if (t == null || !(t.create(level) instanceof NavyEntity n)) return;
        n.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        n.finalizeSpawn(level, level.getCurrentDifficultyAt(from), MobSpawnType.EVENT, null, null);
        enlist(n, b.center, role, post, yaw);
        level.addFreshEntity(n);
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

    /** A base placed by hand (/tides navybase build): known at once. */
    public static void register(ServerLevel level, BlockPos center, Rotation rot) {
        Data d = Data.get(level);
        if (d.find(center) == null) {
            d.bases.add(new Data.Entry(new Base(center, rot)));
            d.setDirty();
        }
    }
}
