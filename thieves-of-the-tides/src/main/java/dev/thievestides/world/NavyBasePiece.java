package dev.thievestides.world;

import dev.thievestides.NavyBase;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.fort.FortPlans;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * The Admiral's base raised from the sea (TortugaPlan.navyBase, tools/make_navy_base.py): each column of the plan is
 * the sea (water below its surface, air above) except for its runs, the rock it stands on carried down to the sea
 * floor. Then its guns (crewed by the Navy), chests, the data of its banners and signs, and its people: the gunners of
 * the towers and the pier, the patrols, the guards, the officers and commanders at their desks, the guards of the
 * prison and their prisoners, the Behemoth Ravager in its cage. NavyBase gives them their orders afterwards.
 */
public class NavyBasePiece extends StructurePiece {
    public static final ResourceLocation NAVY_LOOT = ThievesTides.id("chests/navy_fort");
    public static final ResourceLocation FOOD_LOOT = ThievesTides.id("chests/small/ship_food");
    public static final ResourceLocation AMMO_LOOT = ThievesTides.id("chests/small/ship_ammo");

    private final BlockPos center;
    private final Rotation rot;

    public NavyBasePiece(BlockPos center, Rotation rot) {
        super(ThievesTides.NAVY_BASE_PIECE.get(), 0, box(center, rot));
        this.center = center;
        this.rot = rot;
    }

    public NavyBasePiece(CompoundTag tag) {
        super(ThievesTides.NAVY_BASE_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"));
        this.rot = Rotation.values()[Math.floorMod(tag.getInt("Rot"), 4)];
    }

    public BlockPos center() {
        return center;
    }

    public Rotation rotation() {
        return rot;
    }

    public static BoundingBox box(BlockPos c, Rotation rot) {
        TortugaPlan plan = TortugaPlan.navyBase();
        BlockPos a = FortPlans.world(c, rot, new BlockPos(plan.minX, 0, plan.minZ));
        BlockPos b = FortPlans.world(c, rot, new BlockPos(plan.maxX, 0, plan.maxZ));
        return new BoundingBox(Math.min(a.getX(), b.getX()), c.getY() + plan.minY - 42, Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), c.getY() + plan.top + 2, Math.max(a.getZ(), b.getZ()));
    }

    /** Raises it here and now (/tides navybase build): every chunk it covers, its garrison known at once. */
    public static void buildNow(net.minecraft.server.level.ServerLevel level, BlockPos center, Rotation rot) {
        NavyBasePiece piece = new NavyBasePiece(center, rot);
        BoundingBox all = piece.getBoundingBox();
        RandomSource random = level.getRandom();
        for (int cx = all.minX() >> 4; cx <= all.maxX() >> 4; cx++) {
            for (int cz = all.minZ() >> 4; cz <= all.maxZ() >> 4; cz++) {
                BoundingBox box = new BoundingBox(cx << 4, all.minY(), cz << 4, (cx << 4) + 15, all.maxY(), (cz << 4) + 15);
                level.getChunk(cx, cz);
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), random, box, new ChunkPos(cx, cz), center);
            }
        }
        NavyBase.register(level, center, rot);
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

    private BlockPos local(int x, int y, int z) {
        return new BlockPos(x - center.getX(), y, z - center.getZ()).rotate(inverse(rot));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        TortugaPlan plan = TortugaPlan.navyBase();
        BlockPos a = local(chunkBox.minX(), 0, chunkBox.minZ()), b = local(chunkBox.maxX(), 0, chunkBox.maxZ());
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX()), z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        for (int bx = x0 >> 4; bx <= x1 >> 4; bx++) {
            for (int bz = z0 >> 4; bz <= z1 >> 4; bz++) {
                List<TortugaPlan.Column> cols = plan.buckets.get(TortugaPlan.bucket(bx << 4, bz << 4));
                if (cols == null) continue;
                for (TortugaPlan.Column c : cols) {
                    BlockPos w = FortPlans.world(center, rot, new BlockPos(c.x(), 0, c.z()));
                    if (w.getX() < chunkBox.minX() || w.getX() > chunkBox.maxX() || w.getZ() < chunkBox.minZ() || w.getZ() > chunkBox.maxZ()) continue;
                    column(level, plan, c, w.getX(), w.getZ());
                }
            }
        }
        for (int bx = x0 >> 4; bx <= x1 >> 4; bx++) {
            for (int bz = z0 >> 4; bz <= z1 >> 4; bz++) {
                List<FortPlans.Marker> ms = plan.markerBuckets.get(TortugaPlan.bucket(bx << 4, bz << 4));
                if (ms == null) continue;
                for (FortPlans.Marker m : ms) {
                    BlockPos w = FortPlans.world(center, rot, m.pos());
                    if (!chunkBox.isInside(w)) continue;
                    try {
                        marker(level, random, m, w);
                    } catch (RuntimeException e) {
                        com.mojang.logging.LogUtils.getLogger().warn("Navy base: marker {} at {} failed", m.kind(), w, e);
                    }
                }
            }
        }
    }

    private void column(WorldGenLevel level, TortugaPlan plan, TortugaPlan.Column c, int x, int z) {
        int sea = center.getY();
        int bottom = sea + plan.minY;
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        if (c.base() >= 0) {
            // the rock under the build, down to the sea floor
            BlockState fill = plan.palette.get(c.base());
            int floor = level.getHeight(level instanceof net.minecraft.server.level.ServerLevel ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            for (int y = Math.max(floor, bottom - 40); y < bottom; y++) level.setBlock(p.set(x, y, z), fill, 2);
        }
        int[] r = c.runs();
        int y = bottom;
        for (int i = 0; i + 2 < r.length; i += 3) {
            int y0 = sea + r[i];
            for (; y < y0; y++) sea(level, p.set(x, y, z), y < sea ? water : air);
            BlockState st = plan.palette.get(r[i + 1]).rotate(rot);
            for (int k = 0; k < r[i + 2]; k++, y++) level.setBlock(p.set(x, y, z), st, 2);
        }
        for (; y <= sea + plan.top + 2; y++) sea(level, p.set(x, y, z), y < sea ? water : air);
    }

    /** The sea where the plan has nothing: only changed when it is not already water (below) or air (above). */
    private void sea(WorldGenLevel level, BlockPos p, BlockState want) {
        BlockState now = level.getBlockState(p);
        if (want.isAir()) {
            if (!now.isAir()) level.setBlock(p, want, 2);
        } else if (!now.is(Blocks.WATER) && (!FortPlans.natural(now) && !now.is(Blocks.GRAVEL) || p.getY() > center.getY() - 6)) {
            // the natural sea floor stays where it is (no pit under the base); the harbour is kept clear near the surface
            level.setBlock(p, want, 2);
        }
    }

    private void marker(WorldGenLevel level, RandomSource random, FortPlans.Marker m, BlockPos w) {
        switch (m.kind()) {
            case "loot" -> RandomizableContainerBlockEntity.setLootTable(level, random, w, switch (m.arg()) {
                case "food" -> FOOD_LOOT;
                case "ammo" -> AMMO_LOOT;
                default -> NAVY_LOOT;
            });
            case "nbt" -> {
                BlockEntity be = level.getBlockEntity(w);
                if (be == null) return;
                try {
                    CompoundTag tag = TagParser.parseTag(m.arg());
                    tag.putInt("x", w.getX());
                    tag.putInt("y", w.getY());
                    tag.putInt("z", w.getZ());
                    be.load(tag);
                    be.setChanged();
                } catch (Exception ignored) {
                }
            }
            case "frame" -> {
                // an item frame on the wall behind it (the Admiral's sabres and guns)
                String[] a = m.arg().split(",");
                net.minecraft.core.Direction d = rot.rotate(net.minecraft.core.Direction.byName(a[0].trim()));
                net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new ResourceLocation(a[1].trim()));
                if (d == null) return;
                net.minecraft.world.entity.decoration.ItemFrame frame = new net.minecraft.world.entity.decoration.ItemFrame(level.getLevel(), w, d);
                frame.setItem(new net.minecraft.world.item.ItemStack(item), false);
                frame.setRotation(1);
                level.addFreshEntity(frame);
            }
            case "painting" -> {
                String[] a = m.arg().split(",");
                net.minecraft.core.Direction d = rot.rotate(net.minecraft.core.Direction.byName(a[1].trim()));
                var variant = net.minecraft.core.registries.BuiltInRegistries.PAINTING_VARIANT.getHolder(net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.PAINTING_VARIANT, new ResourceLocation(a[0].trim())));
                if (d == null || variant.isEmpty()) return;
                level.addFreshEntity(new net.minecraft.world.entity.decoration.Painting(level.getLevel(), w, d, variant.get()));
            }
            case "navy_gun" -> {
                if (level.getBlockEntity(w) instanceof dev.thievestides.block.PirateCannonBlockEntity gun) {
                    gun.setCrew(dev.thievestides.block.PirateCannonBlockEntity.Crew.NAVY);
                }
            }
            case "gunner" -> {
                if ("post".equals(m.arg())) navy(level, ThievesTides.MARINE.get(), w, random.nextFloat() * 360.0F, NavyBase.ROLE_GUNNER, w);
            }
            case "patrol" -> {
                String[] a = m.arg().split(",");
                int ring = Integer.parseInt(a[0].trim()), i = Integer.parseInt(a[1].trim());
                // a few men walk each round: one every so many points
                if (i % (ring == 0 ? 6 : 5) == 0) {
                    EntityType<? extends NavyEntity> type = i % 2 == 0 ? ThievesTides.NAVY_SWORDSMAN.get() : ThievesTides.MARINE.get();
                    navy(level, type, w, random.nextFloat() * 360.0F, NavyBase.ROLE_PATROL + ring, w);
                }
            }
            case "guard" -> navy(level, ThievesTides.NAVY_SWORDSMAN.get(), w, random.nextFloat() * 360.0F, NavyBase.ROLE_GUARD, w);
            case "officer" -> navy(level, ThievesTides.NAVY_OFFICER.get(), w, yaw(m.arg()), NavyBase.ROLE_SEATED, w);
            case "commander" -> navy(level, ThievesTides.NAVY_COMMANDER.get(), w, yaw(m.arg()), NavyBase.ROLE_SEATED, w);
            case "jailer" -> {
                String[] a = m.arg().split(",");
                EntityType<? extends NavyEntity> type = switch (a[0]) {
                    case "commander" -> ThievesTides.NAVY_COMMANDER.get();
                    case "officer" -> ThievesTides.NAVY_OFFICER.get();
                    default -> ThievesTides.NAVY_SWORDSMAN.get();
                };
                navy(level, type, w, yaw(a.length > 1 ? a[1] : "0"), NavyBase.ROLE_SEATED, w);
            }
            case "prisoner" -> {
                EntityType<? extends PirateEntity> type = switch (m.arg()) {
                    case "corsair" -> ThievesTides.GRAND_CORSAIR.get();
                    case "captain" -> ThievesTides.PIRATE_CAPTAIN.get();
                    case "gunner" -> ThievesTides.PIRATE_GUNNER.get();
                    default -> ThievesTides.PIRATE.get();
                };
                PirateEntity p = type.create(level.getLevel());
                if (p == null) return;
                p.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                p.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                p.imprison(w);
                level.addFreshEntityWithPassengers(p);
            }
            case "admiral" -> {
                // (04/12) the Admiral at his desk: seated in his seat, at work, from the moment the fortress rises
                if (!(level.getBlockState(w).getBlock() instanceof dev.thievestides.block.SeatBlock seat)) return;
                net.minecraft.core.Direction face = level.getBlockState(w).getValue(dev.thievestides.block.SeatBlock.FACING);
                dev.thievestides.entity.AdmiralEntity adm = ThievesTides.ADMIRAL.get().create(level.getLevel());
                dev.thievestides.entity.SeatEntity mount = ThievesTides.SEAT.get().create(level.getLevel());
                if (adm == null || mount == null) return;
                double x = w.getX() + 0.5 + face.getStepX() * seat.forward(), z = w.getZ() + 0.5 + face.getStepZ() * seat.forward();
                mount.moveTo(x, w.getY() + seat.seatHeight(), z, face.toYRot(), 0.0F);
                adm.moveTo(x, w.getY(), z, face.toYRot(), 0.0F);
                adm.setYBodyRot(face.toYRot());
                adm.setYHeadRot(face.toYRot());
                adm.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                adm.seatAt(w, mount);
                level.addFreshEntityWithPassengers(mount);
            }
            case "beast" -> {
                EntityType<?> type = EntityType.byString("behemothmoon:behemoth_ravager").orElse(EntityType.RAVAGER);
                if (!(type.create(level.getLevel()) instanceof Mob beast)) return;
                beast.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, 180.0F, 0.0F);
                beast.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                NavyBase.chain(beast, w);
                level.addFreshEntityWithPassengers(beast);
            }
            default -> {
            }
        }
    }

    private float yaw(String s) {
        try {
            return rot.rotate(net.minecraft.core.Direction.fromYRot(Float.parseFloat(s.trim()))).toYRot();
        } catch (NumberFormatException e) {
            return 0.0F;
        }
    }

    private void navy(WorldGenLevel level, EntityType<? extends NavyEntity> type, BlockPos w, float yaw, String role, BlockPos post) {
        NavyEntity n = type.create(level.getLevel());
        if (n == null) return;
        n.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, yaw, 0.0F);
        n.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
        NavyBase.enlist(n, center, role, post, yaw);
        level.addFreshEntityWithPassengers(n);
    }
}
