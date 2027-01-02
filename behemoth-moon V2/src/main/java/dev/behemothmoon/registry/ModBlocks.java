package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.MeteorBeaconBlock;
import dev.behemothmoon.block.MeteorBeaconBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);

    /** 9 Behemoth Ingots. The strongest base for the Meteor Beacon's pyramid. */
    public static final RegistryObject<Block> BEHEMOTH_BLOCK = BLOCKS.register("behemoth_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 4)));

    public static final RegistryObject<Block> METEOR_BEACON = BLOCKS.register("meteor_beacon",
            () -> new MeteorBeaconBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops()
                    .strength(5.0F, 1200.0F).sound(SoundType.AMETHYST).lightLevel(state -> 15).noOcclusion()));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<MeteorBeaconBlockEntity>> METEOR_BEACON_ENTITY = BLOCK_ENTITIES.register("meteor_beacon",
            () -> BlockEntityType.Builder.of(MeteorBeaconBlockEntity::new, METEOR_BEACON.get()).build(null));

    // ------------------------------------------------------------------ Selenian (v2.5: the Emissary)

    /** Raw selenite: the turquoise crystal of the Emissary's meteorite. */
    public static final RegistryObject<Block> SELENITE = BLOCKS.register("selenite",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).requiresCorrectToolForDrops()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).lightLevel(state -> 10)));
    /** The meteoric rock around it, veined with turquoise light. */
    public static final RegistryObject<Block> SELENIAN_METEORITE = BLOCKS.register("selenian_meteorite",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops()
                    .strength(4.0F, 9.0F).sound(SoundType.BASALT).lightLevel(state -> 4)));
    public static final RegistryObject<Block> POLISHED_SELENITE = BLOCKS.register("polished_selenite",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).requiresCorrectToolForDrops()
                    .strength(2.5F, 6.0F).sound(SoundType.CALCITE).lightLevel(state -> 3)));
    public static final RegistryObject<Block> SELENITE_PILLAR = BLOCKS.register("selenite_pillar",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops().strength(2.5F, 6.0F).sound(SoundType.CALCITE).lightLevel(state -> 3)));
    /** The heart of the altar that leads to Behemoon, forged around the Selenian Heart. */
    public static final RegistryObject<Block> SELENIAN_ALTAR = BLOCKS.register("selenian_altar",
            () -> new dev.behemothmoon.block.SelenianAltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops().strength(5.0F, 1200.0F).sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(dev.behemothmoon.block.SelenianAltarBlock.AWAKE) ? 15 : 7)));

    /** Behemoon's base blocks (v2.8.0): the moon's rock, the Crescent's regolith, the Legion's ash. */
    public static final RegistryObject<Block> LUNAR_STONE = BLOCKS.register("lunar_stone",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).requiresCorrectToolForDrops()
                    .strength(1.5F, 6.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> REGOLITH = BLOCKS.register("regolith",
            () -> new net.minecraft.world.level.block.SandBlock(0x8A7FA0, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.5F).sound(SoundType.SAND)));
    public static final RegistryObject<Block> SCARLET_ASH = BLOCKS.register("scarlet_ash",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(0.6F).sound(SoundType.SOUL_SOIL)));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<dev.behemothmoon.block.SelenianAltarBlockEntity>> SELENIAN_ALTAR_ENTITY =
            BLOCK_ENTITIES.register("selenian_altar", () -> BlockEntityType.Builder.of(dev.behemothmoon.block.SelenianAltarBlockEntity::new,
                    SELENIAN_ALTAR.get()).build(null));

    // ------------------------------------------------------------------ v2.36.0: the vigil stones of the Legion's masters

    private static RegistryObject<Block> vigil(String id, String boss) {
        return BLOCKS.register(id, () -> new dev.behemothmoon.block.VeilleBlock(boss, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.NETHERITE_BLOCK)
                .lightLevel(s -> s.getValue(dev.behemothmoon.block.VeilleBlock.LIT) ? 9 : 0)));
    }

    public static final RegistryObject<Block> VEILLE_KORVATH = vigil("veille_de_korvath", "korvath");
    public static final RegistryObject<Block> VEILLE_YSMERA = vigil("veille_d_ysmera", "ysmera");
    public static final RegistryObject<Block> VEILLE_CHEF = vigil("veille_du_chef", "chef_des_legions");
    /** Thalven's, in his sanctuary: it goes out for good once he is freed. */
    public static final RegistryObject<Block> VEILLE_THALVEN = vigil("veille_de_thalven", "thalven");
    /** Khar'Zuul's: set in the ground of his island, it keeps his throne. */
    public static final RegistryObject<Block> VEILLE_KHAR_ZUUL = vigil("veille_de_khar_zuul", "khar_zuul");
    /** Khar'Zuul in stone, 4 x 4 x 8: what he leaves behind him (block/StatueBlock). */
    public static final RegistryObject<Block> STATUE_KHAR_ZUUL = BLOCKS.register("statue_de_khar_zuul", () -> new dev.behemothmoon.block.StatueBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(4.0F, 1200.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    /** Fenwillow in jade, 1 x 1 x 2 (block/FenwillowBlock). */
    public static final RegistryObject<Block> STATUE_FENWILLOW = BLOCKS.register("statue_de_fenwillow", dev.behemothmoon.block.FenwillowBlock::new);
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<dev.behemothmoon.block.VeilleBlock.Entite>> VEILLE = BLOCK_ENTITIES.register("veille",
            () -> BlockEntityType.Builder.of(dev.behemothmoon.block.VeilleBlock.Entite::new, VEILLE_KORVATH.get(), VEILLE_YSMERA.get(), VEILLE_CHEF.get(), VEILLE_THALVEN.get(), VEILLE_KHAR_ZUUL.get()).build(null));

    /** v2.41.0 - the round stones (ronde/PierreDeRonde): in creative they give soldiers their orders, in survival they are carved stones. */
    public static final RegistryObject<Block> RONDE_LEGION = BLOCKS.register("pierre_de_ronde_legion", () -> new dev.behemothmoon.ronde.PierreDeRonde(dev.behemothmoon.ronde.PierreDeRonde.LEGION));
    public static final RegistryObject<Block> RONDE_VAL = BLOCKS.register("pierre_de_ronde_val", () -> new dev.behemothmoon.ronde.PierreDeRonde(dev.behemothmoon.ronde.PierreDeRonde.VAL));
    /** v2.51.0: the same, unseen: one soldier's post in a building of the world. */
    public static final RegistryObject<Block> POSTE_LEGION = BLOCKS.register("poste_de_la_legion", () -> new dev.behemothmoon.ronde.PierreDeRonde(dev.behemothmoon.ronde.PierreDeRonde.LEGION, true));
    public static final RegistryObject<Block> POSTE_VAL = BLOCKS.register("poste_du_val", () -> new dev.behemothmoon.ronde.PierreDeRonde(dev.behemothmoon.ronde.PierreDeRonde.VAL, true));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<dev.behemothmoon.ronde.PierreDeRonde.Entite>> RONDE = BLOCK_ENTITIES.register("pierre_de_ronde",
            () -> BlockEntityType.Builder.of(dev.behemothmoon.ronde.PierreDeRonde.Entite::new, RONDE_LEGION.get(), RONDE_VAL.get(), POSTE_LEGION.get(), POSTE_VAL.get()).build(null));

    /** v2.36.0 - the ballista (legion/Baliste); its block is registered with the Legion's architecture. */
    public static final RegistryObject<BlockEntityType<dev.behemothmoon.legion.Baliste.Affut>> BALISTE = BLOCK_ENTITIES.register("baliste",
            () -> BlockEntityType.Builder.of(dev.behemothmoon.legion.Baliste.Affut::new, ForgeRegistries.BLOCKS.getValue(BehemothMoon.id("legion_baliste"))).build(null));

    /** v2.52.0 - what the Create robot of AutonomRobotic stands on where there is nothing (robot/Planches); no item. */
    public static final RegistryObject<Block> PLANCHES = BLOCKS.register("robot_planks", dev.behemothmoon.robot.Planches::new);
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<dev.behemothmoon.robot.Planches.Entite>> PLANCHES_ENTITE = BLOCK_ENTITIES.register("robot_planks",
            () -> BlockEntityType.Builder.of(dev.behemothmoon.robot.Planches.Entite::new, PLANCHES.get()).build(null));

    private ModBlocks() {
    }
}
