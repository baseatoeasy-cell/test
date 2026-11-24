package dev.thievestides.fort;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.thievestides.ThievesTides;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The fort plans written by tools/make_forts.py: level n is what changes from level n-1 (blocks, AIR to take away),
 * plus the markers of level n (officer's post, guard posts, the spoils chest, banners). Plan space: the sea is to the
 * north; a fort turns its plan with its {@link Rotation} so that the north faces the water.
 */
public final class FortPlans {
    public static final int MAX = 10;
    /** The plans in use: 3 since 24/11 evening (forts built with older plans are taken down exactly and rebuilt to these). */
    public static final int VERSION = 4;
    /** Doubloons to reach each level (index = level). */
    public static final int[] COST = {0, 0, 32, 48, 72, 96, 128, 160, 200, 256, 320};

    public record Entry(BlockPos pos, BlockState state) {}

    public record Marker(BlockPos pos, String kind, String arg) {}

    public static final class Plan {
        public final int level;
        public final String name;
        public final List<Entry> blocks = new ArrayList<>();
        public final List<Marker> markers = new ArrayList<>();
        /** (x, z) columns with a floor block: the foundations go under them. */
        public final List<long[]> footprint = new ArrayList<>();
        public int minX, minY, minZ, maxX, maxZ, top, cannons;

        Plan(int level, String name) {
            this.level = level;
            this.name = name;
        }

        /** How far the fort reaches from its centre, whatever way it is turned. */
        public int radius() {
            return Math.max(Math.max(-minX, maxX), Math.max(-minZ, maxZ));
        }

        @Nullable
        public Marker marker(String kind) {
            for (Marker m : markers) if (m.kind.equals(kind)) return m;
            return null;
        }

        public List<Marker> all(String kind) {
            List<Marker> out = new ArrayList<>();
            for (Marker m : markers) if (m.kind.equals(kind)) out.add(m);
            return out;
        }
    }

    private static final java.util.Map<Integer, Plan> PLANS = new java.util.HashMap<>();
    private static final java.util.Map<Integer, java.util.Map<Long, BlockState>> FULL = new java.util.HashMap<>();

    /** Everything levels 1..n stand made of (plan space, packed positions): what the land clearing must leave alone. */
    public static java.util.Map<Long, BlockState> full(int n) {
        return full(VERSION, n);
    }

    public static synchronized java.util.Map<Long, BlockState> full(int version, int n) {
        if (n <= 0) return java.util.Map.of();
        java.util.Map<Long, BlockState> m = FULL.get(version * 100 + n);
        if (m != null) return m;
        m = new java.util.HashMap<>(full(version, n - 1));
        for (Entry e : get(version, n).blocks) {
            if (e.state().isAir()) m.remove(e.pos().asLong());
            else m.put(e.pos().asLong(), e.state());
        }
        FULL.put(version * 100 + n, m);
        return m;
    }

    private FortPlans() {}

    public static Plan get(int level) {
        return get(VERSION, level);
    }

    public static synchronized Plan get(int version, int level) {
        int n = Math.max(1, Math.min(MAX, level));
        return PLANS.computeIfAbsent(version * 100 + n, k -> load(version, n));
    }

    /** The pirate island (tools/make_island.py): y 0 is the first layer above the sea. */
    public static synchronized Plan island() {
        return PLANS.computeIfAbsent(-1, k -> load("/data/" + ThievesTides.MODID + "/islands/pirate_island.json", 0));
    }

    /** The guns the war table adds to the legendary fortress, rank 1 or 2 (a delta over level 10, then over rank 1). */
    public static synchronized Plan extra(int tier) {
        return PLANS.computeIfAbsent(VERSION * 100 + 50 + tier, k -> load("/data/" + ThievesTides.MODID + "/forts/fort_10_guns" + tier + ".json", MAX));
    }

    /** What a fort stands made of: its level, plus at level 10 the guns bought at the war table. */
    public static synchronized java.util.Map<Long, BlockState> standing(int level, int guns) {
        if (level < MAX || guns <= 0) return full(level);
        java.util.Map<Long, BlockState> m = FULL.get(VERSION * 100 + 60 + guns);
        if (m != null) return m;
        m = new java.util.HashMap<>(standing(level, guns - 1));
        for (Entry e : extra(guns).blocks) {
            if (e.state().isAir()) m.remove(e.pos().asLong());
            else m.put(e.pos().asLong(), e.state());
        }
        FULL.put(VERSION * 100 + 60 + guns, m);
        return m;
    }

    private static Plan load(int version, int n) {
        return load("/data/" + ThievesTides.MODID + "/forts/" + (version == VERSION ? "" : "v" + version + "/") + "fort_" + n + ".json", n);
    }

    private static Plan load(String path, int n) {
        try (InputStream in = FortPlans.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing " + path);
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Plan plan = new Plan(n, o.get("name").getAsString());
            List<BlockState> palette = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("palette")) palette.add(parse(e.getAsString()));
            for (JsonElement e : o.getAsJsonArray("blocks")) {
                JsonArray a = e.getAsJsonArray();
                plan.blocks.add(new Entry(new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()), palette.get(a.get(3).getAsInt())));
            }
            for (JsonElement e : o.getAsJsonArray("markers")) {
                JsonArray a = e.getAsJsonArray();
                String m = a.get(3).getAsString().substring(1);
                String kind = m, arg = "";
                int i = m.indexOf('[');
                if (i >= 0) {
                    kind = m.substring(0, i);
                    String inside = m.substring(i + 1, m.length() - 1);
                    arg = inside.contains("=") ? inside.substring(inside.indexOf('=') + 1) : inside;
                }
                plan.markers.add(new Marker(new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()), kind, arg));
            }
            for (JsonElement e : o.getAsJsonArray("footprint")) {
                JsonArray a = e.getAsJsonArray();
                plan.footprint.add(new long[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
            }
            JsonArray b = o.getAsJsonArray("bounds");
            plan.minX = b.get(0).getAsInt();
            plan.minY = b.get(1).getAsInt();
            plan.minZ = b.get(2).getAsInt();
            plan.maxX = b.get(3).getAsInt();
            plan.top = b.get(4).getAsInt();
            plan.maxZ = b.get(5).getAsInt();
            plan.cannons = o.get("cannons").getAsInt();
            return plan;
        } catch (Exception e) {
            throw new IllegalStateException("Thieves of the Tides: cannot read fort plan " + n, e);
        }
    }

    /**
     * "mod:block[k=v,...]|minecraft:fallback[...]": the first block that exists; properties it does not have are ignored
     * (blocks of other mods: Supplementaries, Comforts... are optional).
     */
    private static BlockState parse(String s) {
        for (String alt : s.split("\\|")) {
            String id = alt.contains("[") ? alt.substring(0, alt.indexOf('[')) : alt;
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
            if (rl == null || !BuiltInRegistries.BLOCK.containsKey(rl)) continue;
            Block block = BuiltInRegistries.BLOCK.get(rl);
            BlockState st = block.defaultBlockState();
            if (alt.contains("[")) {
                for (String kv : alt.substring(alt.indexOf('[') + 1, alt.length() - 1).split(",")) {
                    int i = kv.indexOf('=');
                    if (i < 0) continue;
                    net.minecraft.world.level.block.state.properties.Property<?> prop = block.getStateDefinition().getProperty(kv.substring(0, i));
                    if (prop != null) st = with(st, prop, kv.substring(i + 1));
                }
            }
            return st;
        }
        com.mojang.logging.LogUtils.getLogger().warn("Fort plan: unknown block {}", s);
        return Blocks.STONE_BRICKS.defaultBlockState();
    }

    private static <T extends Comparable<T>> BlockState with(BlockState st, net.minecraft.world.level.block.state.properties.Property<T> prop, String value) {
        return prop.getValue(value).map(v -> st.setValue(prop, v)).orElse(st);
    }

    // ------------------------------------------------------------------ placing

    public static BlockPos world(BlockPos base, Rotation rot, BlockPos local) {
        return base.offset(local.rotate(rot));
    }

    /** Blocks of the land the fort is built on and may be cut away: soil, rock, sand, snow, plants, trees. */
    public static boolean natural(BlockState s) {
        if (s.isAir()) return false;
        if (s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.VINE)
                || s.is(Blocks.GLOW_LICHEN) || s.is(Blocks.MOSS_CARPET) || s.is(BlockTags.WART_BLOCKS) || s.is(Blocks.BEE_NEST)
                || s.is(Blocks.COCOA) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.MUDDY_MANGROVE_ROOTS)
                || s.is(BlockTags.CAVE_VINES) || s.is(Blocks.SEAGRASS) || s.is(Blocks.TALL_SEAGRASS) || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT)
                || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.CALCITE) || s.is(Blocks.MUD)) return true;
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.LEAVES)
                || s.is(BlockTags.LOGS) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY)
                || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.POWDER_SNOW)
                || s.canBeReplaced() && !s.liquid() || s.is(BlockTags.FLOWERS) || s.is(Blocks.MOSS_BLOCK) || s.is(BlockTags.SAPLINGS)
                || s.is(Blocks.BAMBOO) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.SWEET_BERRY_BUSH);
    }

    /** Somewhere a foundation block may go: nothing solid there. */
    public static boolean hollow(BlockState s) {
        return s.isAir() || s.liquid() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(Blocks.SNOW);
    }

    public static BlockState foundation(BlockPos p) {
        int h = (int) ((p.asLong() * 2654435761L >>> 16) & 7);
        return h < 3 ? Blocks.COBBLESTONE.defaultBlockState() : h < 5 ? Blocks.STONE_BRICKS.defaultBlockState()
                : h < 6 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
    }

    /** A Navy (blue, white cross, gold border) or pirate (black, white skull, red border) banner at a marker. */
    public static void banner(LevelAccessor level, BlockPos pos, Marker m, Rotation rot, boolean pirate, int flags) {
        BlockState st;
        if (m.kind.equals("banner_wall")) {
            Direction f = Direction.byName(m.arg);
            st = (pirate ? Blocks.BLACK_WALL_BANNER : Blocks.BLUE_WALL_BANNER).defaultBlockState()
                    .setValue(WallBannerBlock.FACING, f == null ? Direction.SOUTH : f).rotate(rot);
        } else {
            int r = 0;
            try {
                r = Integer.parseInt(m.arg);
            } catch (NumberFormatException ignored) {
            }
            st = (pirate ? Blocks.BLACK_BANNER : Blocks.BLUE_BANNER).defaultBlockState().setValue(BannerBlock.ROTATION, r & 15).rotate(rot);
        }
        level.setBlock(pos, st, flags);
        if (level.getBlockEntity(pos) instanceof BannerBlockEntity be) {
            CompoundTag t = be.saveWithoutMetadata();
            ListTag patterns = new ListTag();
            patterns.add(pattern(pirate ? "sku" : "cs", DyeColor.WHITE));
            patterns.add(pattern("bo", pirate ? DyeColor.RED : DyeColor.YELLOW));
            t.put("Patterns", patterns);
            be.load(t);
            be.setChanged();
        }
    }

    private static CompoundTag pattern(String id, DyeColor color) {
        CompoundTag p = new CompoundTag();
        p.putString("Pattern", id);
        p.putInt("Color", color.getId());
        return p;
    }

    /** The banners of a level, swapped to the pirates' or back to the Navy's. */
    public static void banners(LevelAccessor level, BlockPos base, Rotation rot, Plan plan, boolean pirate) {
        for (Marker m : plan.markers) {
            if (!m.kind.startsWith("banner")) continue;
            banner(level, world(base, rot, m.pos), m, rot, pirate, Block.UPDATE_CLIENTS);
        }
    }
}
