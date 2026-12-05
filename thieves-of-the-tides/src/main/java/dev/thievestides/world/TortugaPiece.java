package dev.thievestides.world;

import dev.thievestides.ThievesTides;
import dev.thievestides.Tortuga;
import dev.thievestides.TortugaTrade;
import dev.thievestides.entity.CopixEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.entity.Seafarer;
import dev.thievestides.entity.TortugaTraderEntity;
import dev.thievestides.fort.FortPlans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Tortuga, raised from the sea floor column by column (see TortugaPlan): rock under the island, the harbour's water,
 * the town, Copix's lair; then its chests, banners, paintings and people.
 */
public class TortugaPiece extends StructurePiece {
    public static final ResourceLocation VAULT = ThievesTides.id("chests/tortuga_vault");
    public static final ResourceLocation STORES = ThievesTides.id("chests/pirate_supplies");
    public static final ResourceLocation HOARD = ThievesTides.id("chests/medium/pirate_hoard");
    public static final ResourceLocation SHIP_HOLD = ThievesTides.id("chests/ship_cargo");

    private final BlockPos center;
    private final Rotation rot;

    public TortugaPiece(BlockPos center, Rotation rot) {
        super(ThievesTides.TORTUGA_PIECE.get(), 0, box(center, rot));
        this.center = center;
        this.rot = rot;
    }

    public TortugaPiece(CompoundTag tag) {
        super(ThievesTides.TORTUGA_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"));
        this.rot = Rotation.values()[Math.floorMod(tag.getInt("Rot"), 4)];
    }

    private static BoundingBox box(BlockPos c, Rotation rot) {
        TortugaPlan plan = TortugaPlan.get();
        BlockPos a = FortPlans.world(c, rot, new BlockPos(plan.minX, 0, plan.minZ));
        BlockPos b = FortPlans.world(c, rot, new BlockPos(plan.maxX, 0, plan.maxZ));
        return new BoundingBox(Math.min(a.getX(), b.getX()), c.getY() - 60, Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), c.getY() + plan.top + 2, Math.max(a.getZ(), b.getZ()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("CX", center.getX());
        tag.putInt("CY", center.getY());
        tag.putInt("CZ", center.getZ());
        tag.putInt("Rot", rot.ordinal());
    }

    private static Rotation inverse(Rotation r) {
        return switch (r) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> r;
        };
    }

    /** Plan space of a world position. */
    private BlockPos local(int x, int y, int z) {
        return new BlockPos(x - center.getX(), y, z - center.getZ()).rotate(inverse(rot));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        TortugaPlan plan = TortugaPlan.get();
        int sea = center.getY();
        BlockPos a = local(chunkBox.minX(), 0, chunkBox.minZ()), b = local(chunkBox.maxX(), 0, chunkBox.maxZ());
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX()), z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        for (int bx = x0 >> 4; bx <= x1 >> 4; bx++) {
            for (int bz = z0 >> 4; bz <= z1 >> 4; bz++) {
                List<TortugaPlan.Column> cols = plan.buckets.get(((long) bx << 32) | (bz & 0xFFFFFFFFL));
                if (cols == null) continue;
                for (TortugaPlan.Column c : cols) {
                    BlockPos w = FortPlans.world(center, rot, new BlockPos(c.x(), 0, c.z()));
                    if (w.getX() < chunkBox.minX() || w.getX() > chunkBox.maxX() || w.getZ() < chunkBox.minZ() || w.getZ() > chunkBox.maxZ()) continue;
                    column(level, plan, c, w.getX(), w.getZ(), sea, air, water);
                }
            }
        }
        // chests, banners, paintings, then the people (the whole island's places go to Copix)
        for (int bx = x0 >> 4; bx <= x1 >> 4; bx++) {
            for (int bz = z0 >> 4; bz <= z1 >> 4; bz++) {
                List<FortPlans.Marker> ms = plan.markerBuckets.get(((long) bx << 32) | (bz & 0xFFFFFFFFL));
                if (ms == null) continue;
                for (FortPlans.Marker m : ms) {
                    BlockPos w = FortPlans.world(center, rot, m.pos());
                    if (!chunkBox.isInside(w)) continue;
                    marker(level, random, m, w);
                }
            }
        }
    }

    private void column(WorldGenLevel level, TortugaPlan plan, TortugaPlan.Column c, int x, int z, int sea, BlockState air, BlockState water) {
        int[] r = c.runs();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int first = r.length >= 3 ? r[0] : 0;
        // under the plan: its rock (or the pier's piles) down to the sea floor
        if (c.base() >= 0) {
            BlockState fill = plan.palette.get(c.base());
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            for (int y = Math.max(floor, sea - 56); y < sea + first; y++) level.setBlock(p.set(x, y, z), fill, 2);
        }
        int y = sea + first;
        for (int i = 0; i + 2 < r.length; i += 3) {
            int y0 = sea + r[i];
            for (; y < y0; y++) level.setBlock(p.set(x, y, z), y < sea ? water : air, 2);
            BlockState st = plan.palette.get(r[i + 1]).rotate(level, p, rot);     // (05/12) the Forge rotate: MrCrayfish's furniture only turns with it
            for (int k = 0; k < r[i + 2]; k++, y++) level.setBlock(p.set(x, y, z), st, 2);
        }
        // nothing left standing over the island (trees, snow, the sea's surface where the land now is)
        for (; y <= sea + plan.top + 2; y++) {
            if (!level.getBlockState(p.set(x, y, z)).isAir()) level.setBlock(p, air, 2);
        }
    }

    private void marker(WorldGenLevel level, RandomSource random, FortPlans.Marker m, BlockPos w) {
        switch (m.kind()) {
            case "loot" -> RandomizableContainerBlockEntity.setLootTable(level, random, w, switch (m.arg()) {
                case "vault" -> VAULT;
                case "hoard" -> HOARD;
                case "ship" -> SHIP_HOLD;
                default -> STORES;
            });
            case "banner", "banner_wall" -> FortPlans.banner(level, w, m, rot, true, 2);
            case "painting" -> {
                String[] a = m.arg().split(",");
                Direction d = Direction.byName(a.length > 1 ? a[1] : "south");
                var holder = BuiltInRegistries.PAINTING_VARIANT.getHolder(ResourceKey.create(Registries.PAINTING_VARIANT, ThievesTides.id(a[0])));
                if (d == null || holder.isEmpty()) return;
                Painting painting = new Painting(level.getLevel(), w, rot.rotate(d), holder.get());
                level.addFreshEntity(painting);
            }
            case "resident", "resident_gunner" -> {
                EntityType<? extends PirateEntity> type = m.kind().equals("resident") ? ThievesTides.PIRATE.get() : ThievesTides.PIRATE_GUNNER.get();
                PirateEntity pirate = type.create(level.getLevel());
                if (pirate == null) return;
                pirate.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                pirate.addTag(Tortuga.RESIDENT);
                if ("watch".equals(m.arg())) {
                    pirate.addTag(Tortuga.WATCH);
                    pirate.setHome(w, 2);
                } else if ("sit".equals(m.arg())) {
                    // a regular: his chair in the tavern or the cabaret, day and night
                    pirate.setHome(w, 4);
                    pirate.setNightSeat(w, true);
                } else {
                    pirate.setHome(w, 10);
                    long[] seats = seats();
                    if (seats.length > 0) pirate.setNightSeat(BlockPos.of(seats[Math.floorMod(w.hashCode() * 31 + 7, seats.length)]), false);
                }
                pirate.setPersistenceRequired();
                level.addFreshEntityWithPassengers(pirate);
            }
            case "musician" -> {
                String[] a = m.arg().split(",");
                int role = switch (a[0]) {
                    case "piano" -> Seafarer.ROLE_PIANO;
                    case "fiddle" -> Seafarer.ROLE_FIDDLE;
                    default -> Seafarer.ROLE_LUTE;
                };
                Direction d = Direction.byName(a.length > 1 ? a[1] : "south");
                PirateEntity pirate = ThievesTides.PIRATE.get().create(level.getLevel());
                if (pirate == null) return;
                float yaw = d == null ? 0.0F : rot.rotate(d).toYRot();
                pirate.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, yaw, 0.0F);
                pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                pirate.addTag(Tortuga.RESIDENT);
                pirate.setHome(w, 0);
                pirate.setRole(role, yaw);
                pirate.setPersistenceRequired();
                level.addFreshEntityWithPassengers(pirate);
            }
            case "prisoner" -> {
                // Copix's prisoners: a Navy officer and his commando, behind bars
                EntityType<? extends dev.thievestides.entity.NavyEntity> type = switch (m.arg()) {
                    case "officer" -> ThievesTides.NAVY_OFFICER.get();
                    case "marine" -> ThievesTides.MARINE.get();
                    default -> ThievesTides.NAVY_SWORDSMAN.get();
                };
                dev.thievestides.entity.NavyEntity n = type.create(level.getLevel());
                if (n == null) return;
                n.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                n.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                n.imprison();
                level.addFreshEntityWithPassengers(n);
            }
            case "guard" -> {
                EntityType<? extends PirateEntity> type = "gunner".equals(m.arg()) ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get();
                PirateEntity g = type.create(level.getLevel());
                if (g == null) return;
                g.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                g.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                g.addTag(Tortuga.RESIDENT);
                g.addTag(Tortuga.GUARD);
                g.setHome(w, 3);
                level.addFreshEntityWithPassengers(g);
            }
            case "artist" -> {
                dev.thievestides.entity.CabaretArtistEntity a = ThievesTides.CABARET_ARTIST.get().create(level.getLevel());
                if (a == null) return;
                a.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                a.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                List<FortPlans.Marker> rooms = new ArrayList<>();
                for (FortPlans.Marker r : TortugaPlan.get().markers) if (r.kind().equals("artist_room")) rooms.add(r);
                rooms.sort(java.util.Comparator.comparingInt(r -> Integer.parseInt(r.arg().split(",")[0])));
                long[] at = new long[rooms.size()];
                float[] yaw = new float[rooms.size()];
                for (int i = 0; i < at.length; i++) {
                    at[i] = FortPlans.world(center, rot, rooms.get(i).pos()).asLong();
                    String[] a2 = rooms.get(i).arg().split(",");
                    Direction d = Direction.byName(a2.length > 1 ? a2[1] : "south");
                    yaw[i] = d == null ? 0.0F : rot.rotate(d).toYRot();
                }
                // the way up: the foot of the stairs, the stairs, the gallery, then before and inside each room's door
                List<FortPlans.Marker> path = new ArrayList<>();
                List<FortPlans.Marker> doors = new ArrayList<>();
                for (FortPlans.Marker r : TortugaPlan.get().markers) {
                    if (r.kind().equals("artist_path")) path.add(r);
                    if (r.kind().equals("artist_door")) doors.add(r);
                }
                path.sort(java.util.Comparator.comparingInt(r -> Integer.parseInt(r.arg().trim())));
                long[] way = new long[path.size()];
                for (int i = 0; i < way.length; i++) way[i] = FortPlans.world(center, rot, path.get(i).pos()).asLong();
                long[] door = new long[rooms.size() * 2];
                for (FortPlans.Marker r : doors) {
                    String[] a2 = r.arg().split(",");
                    int k = Integer.parseInt(a2[0].trim()), i = Integer.parseInt(a2[1].trim());
                    if (k * 2 + i < door.length) door[k * 2 + i] = FortPlans.world(center, rot, r.pos()).asLong();
                }
                a.settle(w, at, yaw, "dancer".equals(m.arg()) ? dev.thievestides.CabaretArtists.DANCER : dev.thievestides.CabaretArtists.SINGER);
                a.setRoutes(way, door);
                level.addFreshEntityWithPassengers(a);
            }
            case "tortuga_gun" -> {
                if (level.getBlockEntity(w) instanceof dev.thievestides.block.PirateCannonBlockEntity gun) gun.setTortuga(true);
            }
            case "trader" -> {
                TortugaTraderEntity t = ThievesTides.TORTUGA_TRADER.get().create(level.getLevel());
                if (t == null) return;
                t.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                t.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                t.setKind(m.arg());
                t.setHome(w, 1);                       // behind his counter or his stall: he stays there
                level.addFreshEntityWithPassengers(t);
            }
            case "copix" -> {
                CopixEntity copix = ThievesTides.COPIX.get().create(level.getLevel());
                if (copix == null) return;
                copix.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, 180.0F, 0.0F);
                copix.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                copix.settle(w, spots());
                level.addFreshEntityWithPassengers(copix);
            }
            default -> {
            }
        }
    }

    private long[] seats;

    /** Every chair, stool and bench of the tavern and the cabaret (where the people of the island spend the night). */
    private long[] seats() {
        if (seats != null) return seats;
        List<Long> out = new ArrayList<>();
        for (FortPlans.Marker m : TortugaPlan.get().markers) {
            if (m.kind().equals("seat") || m.kind().equals("resident") && "sit".equals(m.arg())) out.add(FortPlans.world(center, rot, m.pos()).asLong());
        }
        seats = new long[out.size()];
        for (int i = 0; i < seats.length; i++) seats[i] = out.get(i);
        return seats;
    }

    /** Where the people of the island live, for Copix to fill the empty places: [pos, kind] pairs. */
    private long[] spots() {
        List<Long> out = new ArrayList<>();
        for (FortPlans.Marker m : TortugaPlan.get().markers) {
            int kind = switch (m.kind()) {
                case "resident" -> "sit".equals(m.arg()) ? 8 : 0;
                case "seat" -> 9;
                case "guard" -> "gunner".equals(m.arg()) ? 7 : 6;
                case "resident_gunner" -> "watch".equals(m.arg()) ? 2 : 1;
                case "musician" -> 3 + switch (m.arg().split(",")[0]) {
                    case "piano" -> 0;
                    case "fiddle" -> 1;
                    default -> 2;
                };
                case "trader" -> 10 + TortugaTrade.kindIndex(m.arg());
                default -> -1;
            };
            if (kind < 0) continue;
            out.add(FortPlans.world(center, rot, m.pos()).asLong());
            out.add((long) kind);
        }
        long[] a = new long[out.size()];
        for (int i = 0; i < a.length; i++) a[i] = out.get(i);
        return a;
    }
}
