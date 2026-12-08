package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.MoonPlantBlock;
import dev.behemothmoon.block.MoonSaplingBlock;
import dev.behemothmoon.block.JarBlock;
import dev.behemothmoon.block.UnderwaterPlantBlock;
import dev.behemothmoon.item.GlassJarItem;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The blocks of Behemoon's lands (v2.9.0): nothing of the Overworld grows or lies on the moon. Textures, models, loot,
 * tags and recipes: tools/make_behemoon_blocks.py. Where they appear: tools/make_behemoon_dimension.py.
 */
public final class BehemoonBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    /** In the order of the creative tabs. */
    public static final List<RegistryObject<Item>> NATURAL = new ArrayList<>();

    private static final Predicate<BlockState> SELENIAN_GROUND = s -> s.is(BlockTags.DIRT);
    // v2.11.1: the regolith itself (the islands' ground): until now the violets only found the rare sand
    private static final Predicate<BlockState> CRESCENT_GROUND = s -> s.is(BlockTags.SAND) || s.is(BlockTags.DIRT)
            || s.is(ModBlocks.REGOLITH.get()) || s.is(ModBlocks.LUNAR_STONE.get());
    private static final Predicate<BlockState> LEGION_GROUND = s -> s.is(ModBlocks.SCARLET_ASH.get()) || s.is(BehemoonBlocks.SCORCHED_ROCK.get())
            || s.is(BlockTags.DIRT);

    // ------------------------------------------------------------------ ground

    /** The Seleniens' jade grass. */
    public static final RegistryObject<Block> SELENIAN_GRASS_BLOCK = block("selenian_grass_block",
            () -> new dev.behemothmoon.farm.SelenianGrassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.6F)
                    .randomTicks().sound(SoundType.GRASS)));
    public static final RegistryObject<Block> SELENIAN_SOIL = block("selenian_soil",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).strength(0.5F).sound(SoundType.GRAVEL)));
    /** The white sand of the vale's shores and rivers. */
    public static final RegistryObject<Block> PALE_SAND = block("pale_sand",
            () -> new SandBlock(0xE6ECEC, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5F).sound(SoundType.SAND)));
    /** The Legion's burnt rock, under the ash, on the mountains and around the lava. */
    public static final RegistryObject<Block> SCORCHED_ROCK = block("scorched_rock",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops()
                    .strength(1.5F, 6.0F).sound(SoundType.BASALT)));
    /** The floor of the moon: it cannot be broken. */
    public static final RegistryObject<Block> LUNAR_BEDROCK = block("lunar_bedrock",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(-1.0F, 3600000.0F).noLootTable()
                    .isValidSpawn((s, l, p, e) -> false).pushReaction(PushReaction.BLOCK)));

    // ------------------------------------------------------------------ plants

    public static final RegistryObject<Block> SELENIAN_GRASS = block("selenian_grass",
            () -> new dev.behemothmoon.farm.SelenianShortGrassBlock(SELENIAN_GROUND, plant(MapColor.COLOR_CYAN, 0)));
    public static final RegistryObject<Block> JADE_FERN = block("jade_fern",
            () -> new MoonPlantBlock(SELENIAN_GROUND, plant(MapColor.COLOR_GREEN, 0)));
    /** A turquoise flower that glows softly at night. */
    public static final RegistryObject<Block> MOONBLOOM = block("moonbloom",
            () -> new FlowerBlock(() -> MobEffects.NIGHT_VISION, 5, flower(MapColor.COLOR_CYAN, 6)));
    public static final RegistryObject<Block> STARPETAL = block("starpetal",
            () -> new FlowerBlock(() -> MobEffects.REGENERATION, 4, flower(MapColor.SNOW, 3)));
    public static final RegistryObject<Block> LUNAR_LILY = block("lunar_lily",
            () -> new FlowerBlock(() -> MobEffects.SLOW_FALLING, 6, flower(MapColor.COLOR_PURPLE, 0)));
    public static final RegistryObject<Block> JADE_BELL = block("jade_bell",
            () -> new FlowerBlock(() -> MobEffects.LUCK, 8, flower(MapColor.COLOR_CYAN, 0)));
    public static final RegistryObject<Block> STARLACE = block("starlace",
            () -> new FlowerBlock(() -> MobEffects.GLOWING, 6, flower(MapColor.SNOW, 2)));
    public static final RegistryObject<Block> DAWN_TULIP = block("dawn_tulip",
            () -> new FlowerBlock(() -> MobEffects.ABSORPTION, 5, flower(MapColor.GOLD, 0)));
    /** An icy flower of selenite: it glows. */
    public static final RegistryObject<Block> SELENITE_ROSE = block("selenite_rose",
            () -> new FlowerBlock(() -> MobEffects.DAMAGE_RESISTANCE, 4, flower(MapColor.ICE, 7)));
    public static final RegistryObject<Block> NIGHT_ORCHID = block("night_orchid",
            () -> new FlowerBlock(() -> MobEffects.JUMP, 6, flower(MapColor.COLOR_BLUE, 0)));
    public static final RegistryObject<Block> TALL_SELENIAN_GRASS = block("tall_selenian_grass",
            () -> new net.minecraft.world.level.block.DoublePlantBlock(plant(MapColor.COLOR_CYAN, 0)));
    /** A tall flower with a glowing bulb. */
    public static final RegistryObject<Block> MOON_LANTERN = block("moon_lantern",
            () -> new net.minecraft.world.level.block.TallFlowerBlock(flower(MapColor.COLOR_CYAN, 11)));
    public static final RegistryObject<Block> VIOLET_TUFT = block("violet_tuft",
            () -> new MoonPlantBlock(CRESCENT_GROUND, plant(MapColor.COLOR_PURPLE, 0)));
    /** Dead twigs still glowing with embers. */
    public static final RegistryObject<Block> EMBER_SHRUB = block("ember_shrub",
            () -> new MoonPlantBlock(LEGION_GROUND, plant(MapColor.COLOR_RED, 3)));

    // ------------------------------------------------------------------ woods

    public static final RegistryObject<Block> JADE_LOG = block("jade_log", () -> log(MapColor.COLOR_CYAN));
    public static final RegistryObject<Block> JADE_LEAVES = block("jade_leaves", () -> leaves(0));
    /** Jade leaves in bloom: their flowers glow at night (on the great trees). */
    public static final RegistryObject<Block> JADE_BLOSSOM_LEAVES = block("jade_blossom_leaves", () -> leaves(10));
    public static final RegistryObject<Block> JADE_PLANKS = block("jade_planks", () -> planks(MapColor.COLOR_CYAN));
    public static final RegistryObject<Block> JADE_SAPLING = block("jade_sapling",
            () -> new MoonSaplingBlock(BehemothMoon.id("behemoon/jade_tree"), SELENIAN_GROUND, BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING)));
    public static final RegistryObject<Block> CRESCENT_LOG = block("crescent_log", () -> log(MapColor.COLOR_PURPLE));
    public static final RegistryObject<Block> CRESCENT_LEAVES = block("crescent_leaves", () -> leaves(2));
    public static final RegistryObject<Block> CRESCENT_PLANKS = block("crescent_planks", () -> planks(MapColor.COLOR_PURPLE));
    public static final RegistryObject<Block> CRESCENT_SAPLING = block("crescent_sapling",
            () -> new MoonSaplingBlock(BehemothMoon.id("behemoon/crescent_tree"), CRESCENT_GROUND, BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING)));
    /** What the Legion's fires left of the trees. */
    public static final RegistryObject<Block> CHARRED_LOG = block("charred_log", () -> log(MapColor.COLOR_BLACK));
    public static final RegistryObject<Block> CHARRED_PLANKS = block("charred_planks", () -> planks(MapColor.COLOR_BLACK));

    // ------------------------------------------------------------------ v2.11.0: the vale's rivers, the fireflies

    /** Ribbons of turquoise seagrass (no light). */
    public static final RegistryObject<Block> SELENIAN_SEAGRASS = block("selenian_seagrass", () -> new UnderwaterPlantBlock(water(MapColor.COLOR_CYAN, 0).replaceable()));
    /** A pale fan of coral (no light). */
    public static final RegistryObject<Block> OPAL_CORAL = block("opal_coral", () -> new UnderwaterPlantBlock(water(MapColor.TERRACOTTA_WHITE, 0)));
    /** A frond that glows turquoise under the water. */
    // v2.20.0: it grows (ages 0-3, the world's fronds are mature) and is harvested with shears
    public static final RegistryObject<Block> LUMEN_FROND = block("lumen_frond", () -> new dev.behemothmoon.farm.LumenFrondBlock(
            water(MapColor.COLOR_LIGHT_BLUE, 9).lightLevel(dev.behemothmoon.farm.LumenFrondBlock::light)));
    /** Pearls of moonlight on the riverbed: the brightest light of the rivers. */
    public static final RegistryObject<Block> MOON_PEARLS = block("moon_pearls", () -> new UnderwaterPlantBlock(water(MapColor.SNOW, 13)));
    /** A glass jar: place it like a lantern, or catch fireflies with it at night in the vale. */
    public static final RegistryObject<Block> GLASS_JAR = BLOCKS.register("glass_jar", () -> new JarBlock(false, jar(0)));
    public static final RegistryObject<Item> GLASS_JAR_ITEM = item("glass_jar", () -> new GlassJarItem(GLASS_JAR.get(), new Item.Properties()));
    /** A jar of fireflies: a soft light that lives. */
    public static final RegistryObject<Block> FIREFLY_JAR = block("firefly_jar", () -> new JarBlock(true, jar(14)));

    // ------------------------------------------------------------------ v2.11.1: colour and light for the Crescent and the Legion

    /** A small violet that glows on the regolith of the Crescent's islands. */
    public static final RegistryObject<Block> MOON_VIOLET = block("moon_violet",
            () -> new MoonPlantBlock(CRESCENT_GROUND, flower(MapColor.COLOR_PURPLE, 9)));
    /** Long violet ribbons in the Crescent's seas (no light). */
    public static final RegistryObject<Block> CRESCENT_KELP = block("crescent_kelp", () -> new UnderwaterPlantBlock(water(MapColor.COLOR_PURPLE, 0).replaceable()));
    /** A lilac fan of coral on the seabed (no light). */
    public static final RegistryObject<Block> REGOLITH_CORAL = block("regolith_coral", () -> new UnderwaterPlantBlock(water(MapColor.COLOR_MAGENTA, 0)));
    /** A pale anemone whose arms glow like stars on the seabed. */
    public static final RegistryObject<Block> STAR_ANEMONE = block("star_anemone", () -> new UnderwaterPlantBlock(water(MapColor.COLOR_PINK, 11)));
    /** A flower of embers on the Legion's ash: it lights the burnt lands at night. */
    public static final RegistryObject<Block> EMBER_BLOOM = block("ember_bloom",
            () -> new MoonPlantBlock(LEGION_GROUND, flower(MapColor.COLOR_ORANGE, 10)));
    /** Rock still molten under the ash: it glows, and burns those who walk on it like magma, four times as hard. */
    public static final RegistryObject<Block> SCARLET_MAGMA = block("scarlet_magma",
            () -> new dev.behemothmoon.block.ScarletMagmaBlock(BlockBehaviour.Properties.copy(Blocks.MAGMA_BLOCK)
                    .mapColor(MapColor.COLOR_RED).lightLevel(s -> 12)));

    // ------------------------------------------------------------------ v2.11.2: the Crescent's seas

    /** Violet crystal of the reefs, on the floor of the Crescent's seas. */
    public static final RegistryObject<Block> CRESCENT_CRYSTAL = block("crescent_crystal",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F).sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()));
    /** The reefs' glowing crystal. */
    public static final RegistryObject<Block> LUMEN_CRYSTAL = block("lumen_crystal",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(1.5F).sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops().lightLevel(s -> 12)));
    /** The top of a chimney of lunar stone on the seabed: it glows, and bubbles rise from it. */
    public static final RegistryObject<Block> LUNAR_VENT = block("lunar_vent",
            () -> new dev.behemothmoon.block.LunarVentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.5F, 6.0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops().lightLevel(s -> 10)));
    /** A water lily of the Crescent's seas: its flower glows softly. */
    public static final RegistryObject<Block> MOON_LILY = BLOCKS.register("moon_lily",
            () -> new dev.behemothmoon.block.MoonLilyBlock(BlockBehaviour.Properties.copy(Blocks.LILY_PAD).mapColor(MapColor.COLOR_PURPLE)
                    .lightLevel(s -> 8)));
    public static final RegistryObject<Item> MOON_LILY_ITEM = item("moon_lily",
            () -> new net.minecraft.world.item.PlaceOnWaterBlockItem(MOON_LILY.get(), new Item.Properties()));

    private BehemoonBlocks() {
    }

    private static RegistryObject<Item> item(String name, Supplier<Item> item) {
        RegistryObject<Item> registered = ITEMS.register(name, item);
        NATURAL.add(registered);
        return registered;
    }

    private static BlockBehaviour.Properties water(MapColor colour, int light) {
        return BlockBehaviour.Properties.of().mapColor(colour).noCollission().instabreak().sound(SoundType.WET_GRASS)
                .pushReaction(PushReaction.DESTROY).lightLevel(s -> light);
    }

    private static BlockBehaviour.Properties jar(int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS).noOcclusion()
                .pushReaction(PushReaction.DESTROY).lightLevel(s -> light);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> block) {
        RegistryObject<Block> registered = BLOCKS.register(name, block);
        NATURAL.add(ITEMS.register(name, () -> new BlockItem(registered.get(), new Item.Properties())));
        return registered;
    }

    private static BlockBehaviour.Properties plant(MapColor colour, int light) {
        return flower(colour, light).replaceable();
    }

    private static BlockBehaviour.Properties flower(MapColor colour, int light) {
        return BlockBehaviour.Properties.of().mapColor(colour).noCollission().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).lightLevel(s -> light);
    }

    private static Block log(MapColor colour) {
        return new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(colour).strength(2.0F).sound(SoundType.WOOD));
    }

    private static Block planks(MapColor colour) {
        return new Block(BlockBehaviour.Properties.of().mapColor(colour).strength(2.0F, 3.0F).sound(SoundType.WOOD));
    }

    private static Block leaves(int light) {
        return new LeavesBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LEAVES).lightLevel(s -> light));
    }
}
