package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.MoonSigns;
import dev.behemothmoon.entity.MoonBoat;
import dev.behemothmoon.entity.MoonChestBoat;
import dev.behemothmoon.item.MoonArmorItem;
import dev.behemothmoon.item.MoonBoatItem;
import dev.behemothmoon.item.MoonMaterials.MoonArmor;
import dev.behemothmoon.item.MoonMaterials.MoonTier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Behemoon's materials (v2.12.0), from the art director's kit (tools/art_kit2): the lunar stone family and the deep
 * lunar stone under it, three ores (selenite under the Vale, lunar silver under the Crescent's seas, sanguinite deep
 * under the Legion's lands), their tools and 3D armours, the cave blocks, and the three woods in full (stripped logs,
 * slabs, stairs, fences, gates, doors, trapdoors, buttons, pressure plates, signs, hanging signs, boats with and
 * without a chest). Data (loot, recipes, tags, world generation): tools/make_behemoon_sets.py.
 */
public final class MoonSets {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);
    /** In the order of the creative tab. */
    public static final List<RegistryObject<Item>> TAB = new ArrayList<>();

    // ------------------------------------------------------------------ the lunar stone and the deep lunar stone

    public static final RegistryObject<Block> COBBLED_LUNAR_STONE = block("cobbled_lunar_stone", () -> new Block(stone(2.0F)));
    public static final RegistryObject<Block> POLISHED_LUNAR_STONE = block("polished_lunar_stone", () -> new Block(stone(1.5F)));
    public static final RegistryObject<Block> LUNAR_STONE_BRICKS = block("lunar_stone_bricks", () -> new Block(stone(1.5F)));
    public static final RegistryObject<Block> CRACKED_LUNAR_STONE_BRICKS = block("cracked_lunar_stone_bricks", () -> new Block(stone(1.5F)));
    public static final RegistryObject<Block> CHISELED_LUNAR_STONE = block("chiseled_lunar_stone", () -> new Block(stone(1.5F)));
    /** Under Y = 0, like the deepslate: darker, in layers. */
    public static final RegistryObject<Block> DEEP_LUNAR_STONE = block("deep_lunar_stone", () -> new RotatedPillarBlock(deep(3.0F)));
    public static final RegistryObject<Block> COBBLED_DEEP_LUNAR_STONE = block("cobbled_deep_lunar_stone", () -> new Block(deep(3.5F)));
    public static final RegistryObject<Block> POLISHED_DEEP_LUNAR_STONE = block("polished_deep_lunar_stone", () -> new Block(deep(3.5F)));
    public static final RegistryObject<Block> DEEP_LUNAR_STONE_BRICKS = block("deep_lunar_stone_bricks", () -> new Block(deep(3.5F)));

    // ------------------------------------------------------------------ ores

    public static final RegistryObject<Block> SELENITE_ORE = block("selenite_ore", () -> new DropExperienceBlock(stone(3.0F).lightLevel(s -> 7), UniformInt.of(3, 7)));
    public static final RegistryObject<Block> DEEP_SELENITE_ORE = block("deep_selenite_ore", () -> new DropExperienceBlock(deep(4.5F).lightLevel(s -> 7), UniformInt.of(3, 7)));
    public static final RegistryObject<Block> LUNAR_SILVER_ORE = block("lunar_silver_ore", () -> new Block(stone(3.0F).lightLevel(s -> 6)));
    public static final RegistryObject<Block> DEEP_LUNAR_SILVER_ORE = block("deep_lunar_silver_ore", () -> new Block(deep(4.5F).lightLevel(s -> 6)));
    public static final RegistryObject<Block> SANGUINITE_ORE = block("sanguinite_ore", () -> new Block(stone(3.0F).lightLevel(s -> 7)));
    public static final RegistryObject<Block> DEEP_SANGUINITE_ORE = block("deep_sanguinite_ore", () -> new Block(deep(4.5F).lightLevel(s -> 7)));

    public static final RegistryObject<Block> SELENITE_BLOCK = block("selenite_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DIAMOND_BLOCK).mapColor(MapColor.COLOR_CYAN).lightLevel(s -> 4)));
    public static final RegistryObject<Block> LUNAR_SILVER_BLOCK = block("lunar_silver_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> SANGUINITE_BLOCK = block("sanguinite_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK).mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> RAW_LUNAR_SILVER_BLOCK = block("raw_lunar_silver_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> RAW_SANGUINITE_BLOCK = block("raw_sanguinite_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_RED).strength(5.0F, 6.0F)));

    /** The gem: the altar's block keeps the id behemothmoon:selenite. */
    public static final RegistryObject<Item> SELENITE_GEM = item("selenite_gem", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RAW_LUNAR_SILVER = item("raw_lunar_silver", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> LUNAR_SILVER_INGOT = item("lunar_silver_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> LUNAR_SILVER_NUGGET = item("lunar_silver_nugget", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RAW_SANGUINITE = item("raw_sanguinite", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> SANGUINITE_INGOT = item("sanguinite_ingot", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> SANGUINITE_NUGGET = item("sanguinite_nugget", () -> new Item(new Item.Properties().fireResistant()));

    // ------------------------------------------------------------------ v2.14.0: the Behemoth's shards in the rock, and the heliorite

    /** The shards that fall from the sky after the red moon come from here: common in every land, they glow. */
    public static final RegistryObject<Block> BEHEMOTH_ORE = block("behemoth_ore", () -> new DropExperienceBlock(stone(3.5F).lightLevel(s -> 6), UniformInt.of(2, 5)));
    public static final RegistryObject<Block> DEEP_BEHEMOTH_ORE = block("deep_behemoth_ore", () -> new DropExperienceBlock(deep(5.0F).lightLevel(s -> 6), UniformInt.of(2, 5)));
    /** Heliorite: rare, deep in every land (kit Héliorite). */
    public static final RegistryObject<Block> DEEP_HELIORITE_ORE = block("deep_heliorite_ore",
            () -> new DropExperienceBlock(deep(6.0F).lightLevel(s -> 9), UniformInt.of(6, 12)));
    public static final RegistryObject<Block> HELIORITE_BLOCK = block("heliorite_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK).mapColor(MapColor.GOLD).lightLevel(s -> 7)));
    /** v2.15.0: the coal of the moon - a very strong fuel (64 items), lights torches and campfires (#minecraft:coals). */
    public static final RegistryObject<Item> LUNAR_COAL = item("lunar_coal", () -> new Item(new Item.Properties()) {
        @Override
        public int getBurnTime(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.item.crafting.RecipeType<?> type) {
            return 12800;
        }
    });
    /** v2.15.0: nine lunar coals packed - the strongest fuel (640 items, see MoonSetEvents.onFuel). */
    public static final RegistryObject<Block> LUNAR_COAL_BLOCK = block("lunar_coal_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.COAL_BLOCK).mapColor(MapColor.COLOR_PURPLE).lightLevel(s -> 3)));
    /** v2.15.0: the template of the heliorite upgrade, in the game's own style (the netherite template, recoloured). */
    public static final RegistryObject<Item> HELIORITE_UPGRADE_TEMPLATE = item("heliorite_upgrade_smithing_template",
            dev.behemothmoon.item.HelioriteTemplate::create);
    public static final RegistryObject<Item> HELIORITE = item("heliorite", () -> new Item(new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));

    // ------------------------------------------------------------------ caves

    /** Turquoise lichen, flat on the walls under the Vale. */
    public static final RegistryObject<Block> SELENITE_LICHEN = block("selenite_lichen",
            () -> new GlowLichenBlock(BlockBehaviour.Properties.copy(Blocks.GLOW_LICHEN).mapColor(MapColor.COLOR_CYAN)));
    /** The violet geodes under the Crescent's seas, and the crystal buds that grow inside them. */
    public static final RegistryObject<Block> CRESCENT_GEODE = block("crescent_geode",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CRESCENT_BUD = block("crescent_bud",
            () -> new AmethystClusterBlock(5, 3, BlockBehaviour.Properties.copy(Blocks.LARGE_AMETHYST_BUD).mapColor(MapColor.COLOR_PURPLE).lightLevel(s -> 10)));
    /** Lunar stone veined with embers, near the lava under the Legion's lands. */
    public static final RegistryObject<Block> EMBER_VEIN = block("ember_vein", () -> new Block(stone(3.0F).lightLevel(s -> 8)));

    // ------------------------------------------------------------------ v2.13.0: the great caves

    /** Coal in the lunar stone, everywhere under Behemoon. */
    public static final RegistryObject<Block> LUNAR_COAL_ORE = block("lunar_coal_ore", () -> new DropExperienceBlock(stone(3.0F), UniformInt.of(0, 2)));
    public static final RegistryObject<Block> DEEP_LUNAR_COAL_ORE = block("deep_lunar_coal_ore", () -> new DropExperienceBlock(deep(4.5F), UniformInt.of(0, 2)));
    /** The mosses of the caves: jade under the Vale, violet under the Crescent (plants of their land grow on them). */
    public static final RegistryObject<Block> JADE_MOSS = block("jade_moss",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.MOSS_BLOCK).mapColor(MapColor.COLOR_CYAN).lightLevel(s -> 3)));
    public static final RegistryObject<Block> CRESCENT_MOSS = block("crescent_moss",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.MOSS_BLOCK).mapColor(MapColor.COLOR_PURPLE).lightLevel(s -> 3)));
    /** Hanging vines with a glowing bud at their tip. */
    public static final RegistryObject<Block> JADE_VINES = block("jade_vines", () -> new dev.behemothmoon.block.MoonVineBlock(vine(MapColor.COLOR_CYAN)));
    public static final RegistryObject<Block> VIOLET_VINES = block("violet_vines", () -> new dev.behemothmoon.block.MoonVineBlock(vine(MapColor.COLOR_PURPLE)));
    /** Crystal stalagmites and stalactites. */
    public static final RegistryObject<Block> JADE_SPIKE = block("jade_spike", () -> new dev.behemothmoon.block.MoonSpikeBlock(spike(MapColor.COLOR_CYAN, 8)));
    public static final RegistryObject<Block> CRESCENT_SPIKE = block("crescent_spike", () -> new dev.behemothmoon.block.MoonSpikeBlock(spike(MapColor.COLOR_PURPLE, 8)));
    public static final RegistryObject<Block> SCARLET_SPIKE = block("scarlet_spike", () -> new dev.behemothmoon.block.MoonSpikeBlock(spike(MapColor.COLOR_RED, 7)));
    /** The Legion's red crystal: geodes, and clusters on the walls of its caves. */
    public static final RegistryObject<Block> SCARLET_CRYSTAL_BLOCK = block("scarlet_crystal_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.COLOR_RED).lightLevel(s -> 6).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SCARLET_CRYSTAL = block("scarlet_crystal",
            () -> new AmethystClusterBlock(7, 3, BlockBehaviour.Properties.copy(Blocks.AMETHYST_CLUSTER).mapColor(MapColor.COLOR_RED).lightLevel(s -> 10)));

    // ------------------------------------------------------------------ tools and armour

    public static final RegistryObject<Item> SELENITE_SWORD = sword("selenite", MoonTier.SELENITE);
    public static final RegistryObject<Item> SELENITE_PICKAXE = item("selenite_pickaxe", () -> new PickaxeItem(MoonTier.SELENITE, 1, -2.8F, tool(false)));
    public static final RegistryObject<Item> SELENITE_AXE = axe("selenite", MoonTier.SELENITE);
    public static final RegistryObject<Item> SELENITE_SHOVEL = item("selenite_shovel", () -> new ShovelItem(MoonTier.SELENITE, 1.5F, -3.0F, tool(false)));
    public static final RegistryObject<Item> SELENITE_HOE = hoe("selenite", MoonTier.SELENITE);
    public static final RegistryObject<Item> LUNAR_SILVER_SWORD = sword("lunar_silver", MoonTier.LUNAR_SILVER);
    public static final RegistryObject<Item> LUNAR_SILVER_PICKAXE = item("lunar_silver_pickaxe", () -> new PickaxeItem(MoonTier.LUNAR_SILVER, 1, -2.8F, tool(false)));
    public static final RegistryObject<Item> LUNAR_SILVER_AXE = axe("lunar_silver", MoonTier.LUNAR_SILVER);
    public static final RegistryObject<Item> LUNAR_SILVER_SHOVEL = item("lunar_silver_shovel", () -> new ShovelItem(MoonTier.LUNAR_SILVER, 1.5F, -3.0F, tool(false)));
    public static final RegistryObject<Item> LUNAR_SILVER_HOE = hoe("lunar_silver", MoonTier.LUNAR_SILVER);
    public static final RegistryObject<Item> SANGUINITE_SWORD = sword("sanguinite", MoonTier.SANGUINITE);
    public static final RegistryObject<Item> SANGUINITE_PICKAXE = item("sanguinite_pickaxe", () -> new PickaxeItem(MoonTier.SANGUINITE, 1, -2.8F, tool(true)));
    public static final RegistryObject<Item> SANGUINITE_AXE = axe("sanguinite", MoonTier.SANGUINITE);
    public static final RegistryObject<Item> SANGUINITE_SHOVEL = item("sanguinite_shovel", () -> new ShovelItem(MoonTier.SANGUINITE, 1.5F, -3.0F, tool(true)));
    public static final RegistryObject<Item> SANGUINITE_HOE = hoe("sanguinite", MoonTier.SANGUINITE);
    public static final RegistryObject<Item> HELIORITE_SWORD = item("heliorite_sword",
            () -> new SwordItem(MoonTier.HELIORITE, 29, -2.5F, epic()));
    public static final RegistryObject<Item> HELIORITE_PICKAXE = item("heliorite_pickaxe", () -> new PickaxeItem(MoonTier.HELIORITE, 12, -2.8F, epic()));
    public static final RegistryObject<Item> HELIORITE_AXE = item("heliorite_axe", () -> new AxeItem(MoonTier.HELIORITE, 21.0F, -2.95F, epic()));
    public static final RegistryObject<Item> HELIORITE_SHOVEL = item("heliorite_shovel", () -> new ShovelItem(MoonTier.HELIORITE, 8.0F, -3.0F, epic()));
    public static final RegistryObject<Item> HELIORITE_HOE = item("heliorite_hoe", () -> new HoeItem(MoonTier.HELIORITE, 1, -2.0F, epic()));

    public static final RegistryObject<Item> SELENITE_HELMET = armor("selenite_helmet", MoonArmor.SELENITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> SELENITE_CHESTPLATE = armor("selenite_chestplate", MoonArmor.SELENITE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> SELENITE_LEGGINGS = armor("selenite_leggings", MoonArmor.SELENITE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> SELENITE_BOOTS = armor("selenite_boots", MoonArmor.SELENITE, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> LUNAR_SILVER_HELMET = armor("lunar_silver_helmet", MoonArmor.LUNAR_SILVER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> LUNAR_SILVER_CHESTPLATE = armor("lunar_silver_chestplate", MoonArmor.LUNAR_SILVER, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> LUNAR_SILVER_LEGGINGS = armor("lunar_silver_leggings", MoonArmor.LUNAR_SILVER, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> LUNAR_SILVER_BOOTS = armor("lunar_silver_boots", MoonArmor.LUNAR_SILVER, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> SANGUINITE_HELMET = armor("sanguinite_helmet", MoonArmor.SANGUINITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> SANGUINITE_CHESTPLATE = armor("sanguinite_chestplate", MoonArmor.SANGUINITE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> SANGUINITE_LEGGINGS = armor("sanguinite_leggings", MoonArmor.SANGUINITE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> SANGUINITE_BOOTS = armor("sanguinite_boots", MoonArmor.SANGUINITE, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> HELIORITE_HELMET = armor("heliorite_helmet", MoonArmor.HELIORITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> HELIORITE_CHESTPLATE = armor("heliorite_chestplate", MoonArmor.HELIORITE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> HELIORITE_LEGGINGS = armor("heliorite_leggings", MoonArmor.HELIORITE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> HELIORITE_BOOTS = armor("heliorite_boots", MoonArmor.HELIORITE, ArmorItem.Type.BOOTS);

    // ------------------------------------------------------------------ the three woods

    public static final Wood JADE = new Wood(0, "jade", BehemoonBlocks.JADE_PLANKS, MapColor.COLOR_CYAN);
    public static final Wood CRESCENT = new Wood(1, "crescent", BehemoonBlocks.CRESCENT_PLANKS, MapColor.COLOR_PURPLE);
    public static final Wood CHARRED = new Wood(2, "charred", BehemoonBlocks.CHARRED_PLANKS, MapColor.COLOR_BLACK);
    public static final Wood[] WOODS = {JADE, CRESCENT, CHARRED};
    public static final WoodType[] WOOD_TYPES = {JADE.type, CRESCENT.type, CHARRED.type};

    public static final RegistryObject<BlockEntityType<MoonSigns.SignEntity>> SIGN_ENTITY = BLOCK_ENTITIES.register("sign",
            () -> BlockEntityType.Builder.of(MoonSigns.SignEntity::new, JADE.sign.get(), JADE.wallSign.get(), CRESCENT.sign.get(),
                    CRESCENT.wallSign.get(), CHARRED.sign.get(), CHARRED.wallSign.get()).build(null));
    public static final RegistryObject<BlockEntityType<MoonSigns.HangingSignEntity>> HANGING_SIGN_ENTITY = BLOCK_ENTITIES.register("hanging_sign",
            () -> BlockEntityType.Builder.of(MoonSigns.HangingSignEntity::new, JADE.hangingSign.get(), JADE.wallHangingSign.get(),
                    CRESCENT.hangingSign.get(), CRESCENT.wallHangingSign.get(), CHARRED.hangingSign.get(), CHARRED.wallHangingSign.get()).build(null));

    public static final RegistryObject<BlockEntityType<dev.behemothmoon.block.MoonChestBlock.Entity>> CHEST_ENTITY = BLOCK_ENTITIES.register("chest",
            () -> BlockEntityType.Builder.of(dev.behemothmoon.block.MoonChestBlock.Entity::new, JADE.chest.get(), CRESCENT.chest.get(),
                    CHARRED.chest.get()).build(null));

    public static final RegistryObject<EntityType<MoonBoat>> BOAT = ENTITIES.register("boat",
            () -> EntityType.Builder.<MoonBoat>of(MoonBoat::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build("boat"));
    public static final RegistryObject<EntityType<MoonChestBoat>> CHEST_BOAT = ENTITIES.register("chest_boat",
            () -> EntityType.Builder.<MoonChestBoat>of(MoonChestBoat::new, MobCategory.MISC).sized(1.375F, 0.5625F).clientTrackingRange(10).build("chest_boat"));

    /** One wood of Behemoon and its whole family. */
    public static final class Wood {
        public final int index;
        public final String name;
        public final BlockSetType set;
        public final WoodType type;
        public final RegistryObject<Block> strippedLog, slab, stairs, fence, fenceGate, door, trapdoor, button, pressurePlate;
        public final RegistryObject<Block> sign, wallSign, hangingSign, wallHangingSign;
        public final RegistryObject<Item> signItem, hangingSignItem, boat, chestBoat;
        /** v2.15.0: a crafting table and a chest of this wood. */
        public final RegistryObject<Block> craftingTable, chest;

        Wood(int index, String name, Supplier<Block> planks, MapColor colour) {
            this.index = index;
            this.name = name;
            this.set = BlockSetType.OAK; // the sounds and the hand-opening of the oak
            this.type = WoodType.register(new WoodType(BehemothMoon.MOD_ID + ":" + name, set));
            Supplier<BlockBehaviour.Properties> wood = () -> BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).mapColor(colour);
            strippedLog = block("stripped_" + name + "_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.STRIPPED_OAK_LOG).mapColor(colour)));
            slab = block(name + "_slab", () -> new SlabBlock(wood.get()));
            stairs = block(name + "_stairs", () -> new StairBlock(() -> planks.get().defaultBlockState(), wood.get()));
            fence = block(name + "_fence", () -> new FenceBlock(wood.get()));
            fenceGate = block(name + "_fence_gate", () -> new FenceGateBlock(wood.get(), type));
            // v2.13.0: their inlays glow (turquoise, violet, embers): a soft light
            door = BLOCKS.register(name + "_door", () -> new DoorBlock(BlockBehaviour.Properties.copy(Blocks.OAK_DOOR).mapColor(colour).lightLevel(s -> 5), set));
            item(name + "_door", () -> new DoubleHighBlockItem(door.get(), new Item.Properties()));
            trapdoor = block(name + "_trapdoor", () -> new TrapDoorBlock(BlockBehaviour.Properties.copy(Blocks.OAK_TRAPDOOR).mapColor(colour).lightLevel(s -> 4), set));
            button = block(name + "_button", () -> new ButtonBlock(BlockBehaviour.Properties.copy(Blocks.OAK_BUTTON), set, 30, true));
            pressurePlate = block(name + "_pressure_plate", () -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING,
                    BlockBehaviour.Properties.copy(Blocks.OAK_PRESSURE_PLATE).mapColor(colour), set));
            sign = BLOCKS.register(name + "_sign", () -> new MoonSigns.Standing(BlockBehaviour.Properties.copy(Blocks.OAK_SIGN).mapColor(colour), type));
            wallSign = BLOCKS.register(name + "_wall_sign", () -> new MoonSigns.Wall(BlockBehaviour.Properties.copy(Blocks.OAK_WALL_SIGN)
                    .mapColor(colour).dropsLike(sign.get()), type));
            hangingSign = BLOCKS.register(name + "_hanging_sign", () -> new MoonSigns.Ceiling(BlockBehaviour.Properties.copy(Blocks.OAK_HANGING_SIGN)
                    .mapColor(colour), type));
            wallHangingSign = BLOCKS.register(name + "_wall_hanging_sign", () -> new MoonSigns.WallHanging(
                    BlockBehaviour.Properties.copy(Blocks.OAK_WALL_HANGING_SIGN).mapColor(colour).dropsLike(hangingSign.get()), type));
            signItem = item(name + "_sign", () -> new SignItem(new Item.Properties().stacksTo(16), sign.get(), wallSign.get()));
            hangingSignItem = item(name + "_hanging_sign", () -> new HangingSignItem(hangingSign.get(), wallHangingSign.get(), new Item.Properties().stacksTo(16)));
            boat = item(name + "_boat", () -> new MoonBoatItem(index, false, new Item.Properties().stacksTo(1)));
            chestBoat = item(name + "_chest_boat", () -> new MoonBoatItem(index, true, new Item.Properties().stacksTo(1)));
            craftingTable = block(name + "_crafting_table", () -> new dev.behemothmoon.block.MoonCraftingTable(
                    BlockBehaviour.Properties.copy(Blocks.CRAFTING_TABLE).mapColor(colour)));
            chest = BLOCKS.register(name + "_chest", () -> new dev.behemothmoon.block.MoonChestBlock(
                    BlockBehaviour.Properties.copy(Blocks.CHEST).mapColor(colour), index));
            item(name + "_chest", () -> new dev.behemothmoon.item.MoonChestItem(chest.get(), new Item.Properties()));
        }
    }

    private MoonSets() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ENTITIES.register(bus);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> block) {
        RegistryObject<Block> registered = BLOCKS.register(name, block);
        item(name, () -> new BlockItem(registered.get(), new Item.Properties()));
        return registered;
    }

    private static RegistryObject<Item> item(String name, Supplier<Item> item) {
        RegistryObject<Item> registered = ITEMS.register(name, item);
        TAB.add(registered);
        return registered;
    }

    private static BlockBehaviour.Properties stone(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(hardness, 6.0F).sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties deep(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).requiresCorrectToolForDrops().strength(hardness, 6.0F).sound(SoundType.DEEPSLATE);
    }

    private static BlockBehaviour.Properties vine(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).noCollission().instabreak().sound(SoundType.CAVE_VINES)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                .lightLevel(s -> s.getValue(dev.behemothmoon.block.MoonVineBlock.TIP) ? 12 : 3);
    }

    private static BlockBehaviour.Properties spike(MapColor colour, int light) {
        return BlockBehaviour.Properties.of().mapColor(colour).noOcclusion().strength(1.5F, 3.0F).sound(SoundType.AMETHYST)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(s -> light);
    }

    private static Item.Properties tool(boolean fireproof) {
        Item.Properties properties = new Item.Properties();
        return fireproof ? properties.fireResistant() : properties;
    }

    private static RegistryObject<Item> sword(String material, MoonTier tier) {
        return item(material + "_sword", () -> new SwordItem(tier, tier.swordDamage, tier.swordSpeed, tool(tier == MoonTier.SANGUINITE)));
    }

    /** An axe strikes a little less hard than the sword and more slowly. */
    private static RegistryObject<Item> axe(String material, MoonTier tier) {
        return item(material + "_axe", () -> new AxeItem(tier, tier.swordDamage - 1, -3.0F, tool(tier == MoonTier.SANGUINITE)));
    }

    private static RegistryObject<Item> hoe(String material, MoonTier tier) {
        return item(material + "_hoe", () -> new HoeItem(tier, -(int) tier.getAttackDamageBonus(), 0.0F, tool(tier == MoonTier.SANGUINITE)));
    }

    private static Item.Properties epic() {
        return new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC);
    }

    private static RegistryObject<Item> armor(String name, MoonArmor material, ArmorItem.Type type) {
        return item(name, () -> new MoonArmorItem(material, type, material == MoonArmor.HELIORITE ? epic()
                : material == MoonArmor.SANGUINITE ? new Item.Properties().fireResistant() : new Item.Properties()));
    }
}
