package dev.thievestides;

import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.CannonballEntity;
import dev.thievestides.block.ShipWheelBlock;
import dev.thievestides.entity.GrandCorsairEntity;
import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.NavyCommanderEntity;
import dev.thievestides.entity.NavyWardenEntity;
import dev.thievestides.entity.NavySwordsmanEntity;
import dev.thievestides.item.NavyContractItem;
import dev.thievestides.entity.MarineEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.item.CaptainMedallionItem;
import dev.thievestides.item.WantedPosterItem;
import dev.thievestides.ship.SeaSpawner;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import dev.thievestides.ship.ShipHits;
import dev.thievestides.world.NavyFortPiece;
import dev.thievestides.world.NavyFortStructure;
import dev.thievestides.entity.MusketBallEntity;
import dev.thievestides.entity.PirateCaptainEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.entity.PirateGunnerEntity;
import dev.thievestides.item.FlintlockItem;
import dev.thievestides.item.RumItem;
import dev.thievestides.world.PirateIslandPiece;
import dev.thievestides.world.PirateIslandStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

@Mod(ThievesTides.MODID)
public class ThievesTides {
    public static final String MODID = "thieves_tides";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MODID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MODID);
    public static final DeferredRegister<net.minecraft.world.entity.decoration.PaintingVariant> PAINTINGS =
            DeferredRegister.create(Registries.PAINTING_VARIANT, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ------------------------------------------------------------------ entities
    public static final RegistryObject<EntityType<PirateEntity>> PIRATE = ENTITIES.register("pirate",
            () -> EntityType.Builder.<PirateEntity>of(PirateEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(10).build("pirate"));
    public static final RegistryObject<EntityType<PirateGunnerEntity>> PIRATE_GUNNER = ENTITIES.register("pirate_gunner",
            () -> EntityType.Builder.<PirateGunnerEntity>of(PirateGunnerEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(10).build("pirate_gunner"));
    public static final RegistryObject<EntityType<PirateCaptainEntity>> PIRATE_CAPTAIN = ENTITIES.register("pirate_captain",
            () -> EntityType.Builder.<PirateCaptainEntity>of(PirateCaptainEntity::new, MobCategory.MONSTER).sized(0.7F, 2.2F).clientTrackingRange(10).build("pirate_captain"));
    public static final RegistryObject<EntityType<CannonballEntity>> CANNONBALL = ENTITIES.register("cannonball",
            () -> EntityType.Builder.<CannonballEntity>of(CannonballEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(5).build("cannonball"));
    public static final RegistryObject<EntityType<MusketBallEntity>> MUSKET_BALL = ENTITIES.register("musket_ball",
            () -> EntityType.Builder.<MusketBallEntity>of(MusketBallEntity::new, MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(6).updateInterval(5).build("musket_ball"));

    public static final RegistryObject<EntityType<GrandCorsairEntity>> GRAND_CORSAIR = ENTITIES.register("grand_corsair",
            () -> EntityType.Builder.<GrandCorsairEntity>of(GrandCorsairEntity::new, MobCategory.MONSTER).sized(0.85F, 2.62F).clientTrackingRange(10).build("grand_corsair"));
    public static final RegistryObject<EntityType<MarineEntity>> MARINE = ENTITIES.register("marine",
            () -> EntityType.Builder.<MarineEntity>of(MarineEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("marine"));
    public static final RegistryObject<EntityType<NavySwordsmanEntity>> NAVY_SWORDSMAN = ENTITIES.register("navy_swordsman",
            () -> EntityType.Builder.<NavySwordsmanEntity>of(NavySwordsmanEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("navy_swordsman"));
    public static final RegistryObject<EntityType<NavyOfficerEntity>> NAVY_OFFICER = ENTITIES.register("navy_officer",
            () -> EntityType.Builder.<NavyOfficerEntity>of(NavyOfficerEntity::new, MobCategory.MISC).sized(0.65F, 2.1F).clientTrackingRange(10).build("navy_officer"));
    public static final RegistryObject<EntityType<NavyCommanderEntity>> NAVY_COMMANDER = ENTITIES.register("navy_commander",
            () -> EntityType.Builder.<NavyCommanderEntity>of(NavyCommanderEntity::new, MobCategory.MISC).sized(0.75F, 2.38F).clientTrackingRange(10).build("navy_commander"));
    public static final RegistryObject<EntityType<NavyWardenEntity>> NAVY_WARDEN = ENTITIES.register("navy_warden",
            () -> EntityType.Builder.<NavyWardenEntity>of(NavyWardenEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("navy_warden"));
    public static final RegistryObject<EntityType<MerchantEntity>> MERCHANT = ENTITIES.register("merchant",
            () -> EntityType.Builder.<MerchantEntity>of(MerchantEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("merchant"));

    public static final RegistryObject<EntityType<dev.thievestides.entity.CopixEntity>> COPIX = ENTITIES.register("copix",
            () -> EntityType.Builder.<dev.thievestides.entity.CopixEntity>of(dev.thievestides.entity.CopixEntity::new, MobCategory.MONSTER)
                    .sized(0.95F, 3.0F).clientTrackingRange(12).build("copix"));
    /** The Lord of the Seas (Seigneur des Mers): no natural spawn yet, egg and /tides sealord only. */
    public static final RegistryObject<EntityType<dev.thievestides.entity.SeaLordEntity>> SEA_LORD = ENTITIES.register("sea_lord",
            () -> EntityType.Builder.<dev.thievestides.entity.SeaLordEntity>of(dev.thievestides.entity.SeaLordEntity::new, MobCategory.MONSTER)
                    .sized(1.7F, 5.6F).clientTrackingRange(16).build("sea_lord"));
    /** The Admiral, "the Mad Dog" (l'Amiral, le Chien fou): no natural spawn yet (his fortress will come), egg and /tides admiral only. */
    public static final RegistryObject<EntityType<dev.thievestides.entity.AdmiralEntity>> ADMIRAL = ENTITIES.register("admiral",
            () -> EntityType.Builder.<dev.thievestides.entity.AdmiralEntity>of(dev.thievestides.entity.AdmiralEntity::new, MobCategory.MISC)
                    .sized(1.5F, 4.6F).fireImmune().clientTrackingRange(16).build("admiral"));
    /** The Admiral's fire on the ground: patches, geysers, the spreading ring. */
    public static final RegistryObject<EntityType<dev.thievestides.entity.AdmiralFireEntity>> ADMIRAL_FIRE = ENTITIES.register("admiral_fire",
            () -> EntityType.Builder.<dev.thievestides.entity.AdmiralFireEntity>of(dev.thievestides.entity.AdmiralFireEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.6F).fireImmune().clientTrackingRange(10).updateInterval(2).noSummon().build("admiral_fire"));
    /** The Lord of the Seas' water blade (sent along the ground by a sweep of his sabre). */
    public static final RegistryObject<EntityType<dev.thievestides.entity.WaterBladeEntity>> WATER_BLADE = ENTITIES.register("water_blade",
            () -> EntityType.Builder.<dev.thievestides.entity.WaterBladeEntity>of(dev.thievestides.entity.WaterBladeEntity::new, MobCategory.MISC)
                    .sized(2.6F, 1.8F).clientTrackingRange(10).updateInterval(1).noSummon().build("water_blade"));
    /** The Lord of the Seas' empty rum barrel, thrown away once drunk. */
    public static final RegistryObject<EntityType<dev.thievestides.entity.ThrownKegEntity>> THROWN_KEG = ENTITIES.register("thrown_keg",
            () -> EntityType.Builder.<dev.thievestides.entity.ThrownKegEntity>of(dev.thievestides.entity.ThrownKegEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).clientTrackingRange(10).updateInterval(1).noSummon().build("thrown_keg"));
    public static final RegistryObject<EntityType<dev.thievestides.entity.TortugaTraderEntity>> TORTUGA_TRADER = ENTITIES.register("tortuga_trader",
            () -> EntityType.Builder.<dev.thievestides.entity.TortugaTraderEntity>of(dev.thievestides.entity.TortugaTraderEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("tortuga_trader"));
    public static final RegistryObject<EntityType<dev.thievestides.entity.SeatEntity>> SEAT = ENTITIES.register("seat",
            () -> EntityType.Builder.<dev.thievestides.entity.SeatEntity>of(dev.thievestides.entity.SeatEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).noSummon().build("seat"));
    public static final RegistryObject<EntityType<dev.thievestides.entity.CabaretArtistEntity>> CABARET_ARTIST = ENTITIES.register("cabaret_artist",
            () -> EntityType.Builder.<dev.thievestides.entity.CabaretArtistEntity>of(dev.thievestides.entity.CabaretArtistEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.85F).clientTrackingRange(10).build("cabaret_artist"));

    private static final Map<ShipClass, RegistryObject<EntityType<ShipEntity>>> SHIPS = new EnumMap<>(ShipClass.class);

    static {
        for (ShipClass cls : ShipClass.values()) {
            float width = Math.max(cls.beam, cls.length * 0.6F);
            SHIPS.put(cls, ENTITIES.register(cls.id, () -> EntityType.Builder.<ShipEntity>of((type, level) -> new ShipEntity(type, level, cls), MobCategory.MISC)
                    .sized(width, cls.height).clientTrackingRange(16).updateInterval(2).fireImmune().build(cls.id)));
        }
    }

    public static EntityType<ShipEntity> ship(ShipClass cls) {
        return SHIPS.get(cls).get();
    }

    // ------------------------------------------------------------------ blocks
    public static final RegistryObject<Block> CANNON = BLOCKS.register("pirate_cannon", () -> new PirateCannonBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F, 3.0F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> SHIP_WHEEL = BLOCKS.register("ship_wheel", () -> new ShipWheelBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 5.0F).sound(SoundType.WOOD).noOcclusion()));
    /** The wheel of the Lord of the Seas' flagship: black wood and iron, a skull of green light on its axle. */
    public static final RegistryObject<Block> LORD_WHEEL = BLOCKS.register("lord_wheel", () -> new ShipWheelBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 5.0F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 7)));
    /** The war table of a legendary Navy fortress: unbreakable, never dropped, never crafted. */
    public static final RegistryObject<Block> WAR_TABLE = BLOCKS.register("war_table", () -> new dev.thievestides.block.WarTableBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.WOOD)
                    .noOcclusion().lightLevel(s -> 7)));
    /** Heaps of doubloons in Tortuga's vaults: eight layers, like snow. */
    public static final RegistryObject<Block> DOUBLOON_PILE = BLOCKS.register("treasure_pile", () -> new dev.thievestides.block.PileBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.8F).sound(SoundType.CHAIN).noOcclusion()));
    /** Tortuga's decoration. */
    public static final RegistryObject<Block> RUM_BARREL = BLOCKS.register("rum_barrel", () -> new dev.thievestides.block.DecorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion(), new double[]{1, 0, 0, 15, 14, 16}, false, true));
    public static final RegistryObject<Block> ROPE_COIL = BLOCKS.register("rope_coil", () -> new dev.thievestides.block.DecorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5F).sound(SoundType.WOOL).noOcclusion(), new double[]{2, 0, 2, 14, 5, 14}, false, true));
    public static final RegistryObject<Block> HANGING_CAGE = BLOCKS.register("hanging_cage", () -> new dev.thievestides.block.DecorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.CHAIN).noOcclusion(), new double[]{3, 0, 3, 13, 16, 13}, false, true));
    public static final RegistryObject<Block> FISHING_NET = BLOCKS.register("fishing_net", () -> new dev.thievestides.block.DecorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.3F).sound(SoundType.WOOL).noOcclusion().noCollission(), new double[]{0, 0, 15, 16, 16, 16}, true, false));
    public static final RegistryObject<Block> BOUNTY_POSTER = BLOCKS.register("bounty_poster", () -> new dev.thievestides.block.DecorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.3F).sound(SoundType.WOOL).noOcclusion().noCollission(), new double[]{3, 2, 15, 13, 14, 16}, true, false));
    /** Furniture of the tavern and the cabaret: tables, and chairs, stools and benches one can sit on. */
    public static final RegistryObject<Block> TAVERN_TABLE = BLOCKS.register("tavern_table", () -> new dev.thievestides.block.DecorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion()
                    .isValidSpawn((st, l, p, t) -> false), new double[]{0, 0, 0, 16, 16, 16}, false, true));
    public static final RegistryObject<Block> TAVERN_CHAIR = BLOCKS.register("tavern_chair", () -> new dev.thievestides.block.SeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().isValidSpawn((st, l, p, t) -> false), new double[]{2, 0, 2, 14, 9, 14}, 9));
    public static final RegistryObject<Block> BAR_STOOL = BLOCKS.register("bar_stool", () -> new dev.thievestides.block.SeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().isValidSpawn((st, l, p, t) -> false), new double[]{3, 0, 3, 13, 12, 13}, 12));
    public static final RegistryObject<Block> TAVERN_BENCH = BLOCKS.register("tavern_bench", () -> new dev.thievestides.block.SeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().isValidSpawn((st, l, p, t) -> false), new double[]{0, 0, 3, 16, 8, 13}, 8));
    /** Copix's throne, built to his size: he sits on it in his hall when nothing calls him away. */
    public static final RegistryObject<Block> COPIX_THRONE = BLOCKS.register("copix_throne", () -> new dev.thievestides.block.SeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F, 6.0F).sound(SoundType.WOOD).noOcclusion().isValidSpawn((st, l, p, t) -> false), new double[]{0, 0, 0, 16, 12, 16}, 12, 2));
    /** The Admiral's office, built to his size: his seat, and his desk three blocks wide. */
    public static final RegistryObject<Block> ADMIRAL_SEAT = BLOCKS.register("admiral_seat", () -> new dev.thievestides.block.AdmiralSeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.0F, 6.0F).sound(SoundType.WOOD).noOcclusion().isValidSpawn((st, l, p, t) -> false), new double[]{0, 0, 0, 16, 16, 16}, 16, 3));
    public static final RegistryObject<Block> ADMIRAL_DESK = BLOCKS.register("admiral_desk", () -> new dev.thievestides.block.AdmiralDeskBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F, 6.0F).sound(SoundType.WOOD).noOcclusion().isValidSpawn((st, l, p, t) -> false)));
    /** The cabaret's grand piano (2 by 2 blocks). */
    public static final RegistryObject<Block> PIANO = BLOCKS.register("piano", () -> new dev.thievestides.block.PianoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<dev.thievestides.block.PianoBlockEntity>> PIANO_BE = BLOCK_ENTITIES.register("piano",
            () -> BlockEntityType.Builder.of(dev.thievestides.block.PianoBlockEntity::new, PIANO.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<PirateCannonBlockEntity>> CANNON_BE = BLOCK_ENTITIES.register("pirate_cannon",
            () -> BlockEntityType.Builder.of(PirateCannonBlockEntity::new, CANNON.get()).build(null));

    // ------------------------------------------------------------------ items
    public static final RegistryObject<Item> CANNON_ITEM = ITEMS.register("pirate_cannon", () -> new BlockItem(CANNON.get(), new Item.Properties()));
    public static final RegistryObject<Item> SHIP_WHEEL_ITEM = ITEMS.register("ship_wheel", () -> new BlockItem(SHIP_WHEEL.get(), new Item.Properties()));
    /** The Lord of the Seas' tricorne: dropped when he falls, worn for show. */
    public static final RegistryObject<Item> LORD_HAT = ITEMS.register("lord_hat", dev.thievestides.item.LordHatItem::new);
    public static final RegistryObject<Item> LORD_WHEEL_ITEM = ITEMS.register("lord_wheel", () -> new BlockItem(LORD_WHEEL.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> WAR_TABLE_ITEM = ITEMS.register("war_table", () -> new BlockItem(WAR_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DOUBLOON_PILE_ITEM = ITEMS.register("treasure_pile", () -> new BlockItem(DOUBLOON_PILE.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUM_BARREL_ITEM = ITEMS.register("rum_barrel", () -> new BlockItem(RUM_BARREL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROPE_COIL_ITEM = ITEMS.register("rope_coil", () -> new BlockItem(ROPE_COIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> HANGING_CAGE_ITEM = ITEMS.register("hanging_cage", () -> new BlockItem(HANGING_CAGE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FISHING_NET_ITEM = ITEMS.register("fishing_net", () -> new BlockItem(FISHING_NET.get(), new Item.Properties()));
    public static final RegistryObject<Item> BOUNTY_POSTER_ITEM = ITEMS.register("bounty_poster", () -> new BlockItem(BOUNTY_POSTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> TAVERN_TABLE_ITEM = ITEMS.register("tavern_table", () -> new BlockItem(TAVERN_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> TAVERN_CHAIR_ITEM = ITEMS.register("tavern_chair", () -> new BlockItem(TAVERN_CHAIR.get(), new Item.Properties()));
    public static final RegistryObject<Item> COPIX_THRONE_ITEM = ITEMS.register("copix_throne", () -> new BlockItem(COPIX_THRONE.get(), new Item.Properties()));
    /** To take a pirate alive (the Admiral's order of captures). */
    public static final RegistryObject<Item> HANDCUFFS = ITEMS.register("handcuffs", () -> new dev.thievestides.item.HandcuffsItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ADMIRAL_SEAT_ITEM = ITEMS.register("admiral_seat", () -> new BlockItem(ADMIRAL_SEAT.get(), new Item.Properties()));
    public static final RegistryObject<Item> ADMIRAL_DESK_ITEM = ITEMS.register("admiral_desk", () -> new BlockItem(ADMIRAL_DESK.get(), new Item.Properties()));
    public static final RegistryObject<Item> BAR_STOOL_ITEM = ITEMS.register("bar_stool", () -> new BlockItem(BAR_STOOL.get(), new Item.Properties()));
    public static final RegistryObject<Item> TAVERN_BENCH_ITEM = ITEMS.register("tavern_bench", () -> new BlockItem(TAVERN_BENCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIANO_ITEM = ITEMS.register("piano", () -> new BlockItem(PIANO.get(), new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CANNONBALL_ITEM = ITEMS.register("cannonball", () -> new Item(new Item.Properties().stacksTo(16)));
    /** Behemoth Moon's gifts to sailors (crafted only when that mod is there). */
    public static final RegistryObject<Item> BASALT_CANNONBALL = ITEMS.register("basalt_cannonball",
            () -> new dev.thievestides.item.TippedItem(new Item.Properties().stacksTo(16).fireResistant(), 2));
    public static final RegistryObject<Item> CRESCENT_SAILS = ITEMS.register("crescent_sails",
            () -> new dev.thievestides.item.TippedItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 3));
    public static final RegistryObject<Item> DOUBLOON = ITEMS.register("doubloon", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> RUM = ITEMS.register("rum", () -> new RumItem(new Item.Properties().stacksTo(16)));
    // Attack damage shown in game: pirate saber 9, navy cutlass 10, captain's saber 11, great saber 13.
    public static final RegistryObject<Item> PIRATE_SABER = ITEMS.register("pirate_saber",
            () -> new SwordItem(Tiers.IRON, 6, -2.2F, new Item.Properties()));
    public static final RegistryObject<Item> CAPTAIN_SABER = ITEMS.register("captain_saber",
            () -> new SwordItem(Tiers.DIAMOND, 7, -2.2F, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> NAVY_CUTLASS = ITEMS.register("navy_cutlass",
            () -> new SwordItem(Tiers.DIAMOND, 6, -2.1F, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> GREAT_SABER = ITEMS.register("great_saber",
            () -> new SwordItem(Tiers.DIAMOND, 9, -2.7F, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FLINTLOCK = ITEMS.register("flintlock_pistol",
            () -> new FlintlockItem(new Item.Properties().durability(250), 10.0F, 30, false));
    public static final RegistryObject<Item> MUSKET = ITEMS.register("musket",
            () -> new FlintlockItem(new Item.Properties().durability(320), 16.0F, 60, true));
    public static final RegistryObject<Item> MEDALLION = ITEMS.register("captain_medallion",
            () -> new CaptainMedallionItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> WANTED_POSTER = ITEMS.register("wanted_poster",
            () -> new WantedPosterItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CONTRACT = ITEMS.register("navy_contract",
            () -> new NavyContractItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LOGBOOK = ITEMS.register("logbook",
            () -> new dev.thievestides.item.LogbookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PIRATE_EGG = ITEMS.register("pirate_spawn_egg",
            () -> new ForgeSpawnEggItem(PIRATE, 0x8B1A1A, 0xE8D9B0, new Item.Properties()));
    public static final RegistryObject<Item> GUNNER_EGG = ITEMS.register("pirate_gunner_spawn_egg",
            () -> new ForgeSpawnEggItem(PIRATE_GUNNER, 0x1F3A63, 0xC9A23F, new Item.Properties()));
    public static final RegistryObject<Item> CAPTAIN_EGG = ITEMS.register("pirate_captain_spawn_egg",
            () -> new ForgeSpawnEggItem(PIRATE_CAPTAIN, 0x5A0E0E, 0xF2C14E, new Item.Properties()));
    public static final RegistryObject<Item> CORSAIR_EGG = ITEMS.register("grand_corsair_spawn_egg",
            () -> new ForgeSpawnEggItem(GRAND_CORSAIR, 0x1E1C22, 0xA0161E, new Item.Properties()));
    public static final RegistryObject<Item> MARINE_EGG = ITEMS.register("marine_spawn_egg",
            () -> new ForgeSpawnEggItem(MARINE, 0x1E2C5C, 0xE8E2D2, new Item.Properties()));
    public static final RegistryObject<Item> SWORDSMAN_EGG = ITEMS.register("navy_swordsman_spawn_egg",
            () -> new ForgeSpawnEggItem(NAVY_SWORDSMAN, 0x1E2C5C, 0xAA1E24, new Item.Properties()));
    public static final RegistryObject<Item> OFFICER_EGG = ITEMS.register("navy_officer_spawn_egg",
            () -> new ForgeSpawnEggItem(NAVY_OFFICER, 0x182450, 0xE0B440, new Item.Properties()));
    public static final RegistryObject<Item> COMMANDER_EGG = ITEMS.register("navy_commander_spawn_egg",
            () -> new ForgeSpawnEggItem(NAVY_COMMANDER, 0x121C42, 0xF4F0E4, new Item.Properties()));
    public static final RegistryObject<Item> WARDEN_EGG = ITEMS.register("navy_warden_spawn_egg",
            () -> new ForgeSpawnEggItem(NAVY_WARDEN, 0x3E4048, 0x9AA0AC, new Item.Properties()));
    public static final RegistryObject<Item> SEA_LORD_EGG = ITEMS.register("sea_lord_spawn_egg",
            () -> new ForgeSpawnEggItem(SEA_LORD, 0x1A1F2B, 0x52E0C8, new Item.Properties()));
    public static final RegistryObject<Item> ADMIRAL_EGG = ITEMS.register("admiral_spawn_egg",
            () -> new ForgeSpawnEggItem(ADMIRAL, 0x5C0D12, 0xD8CBA6, new Item.Properties()));
    public static final RegistryObject<Item> COPIX_EGG = ITEMS.register("copix_spawn_egg",
            () -> new ForgeSpawnEggItem(COPIX, 0x2A1C16, 0x9E1B1B, new Item.Properties()));
    public static final RegistryObject<Item> TRADER_EGG = ITEMS.register("tortuga_trader_spawn_egg",
            () -> new ForgeSpawnEggItem(TORTUGA_TRADER, 0x6B3F22, 0xD9B44A, new Item.Properties()));
    public static final RegistryObject<Item> MERCHANT_EGG = ITEMS.register("merchant_spawn_egg",
            () -> new ForgeSpawnEggItem(MERCHANT, 0x682C7C, 0xE8BE3E, new Item.Properties()));

    // ------------------------------------------------------------------ sounds
    public static final RegistryObject<SoundEvent> CANNON_FIRE = sound("cannon_fire");
    public static final RegistryObject<SoundEvent> PISTOL_SHOT = sound("pistol_shot");
    public static final RegistryObject<SoundEvent> RAID_HORN = sound("raid_horn");
    public static final RegistryObject<SoundEvent> MUSKET_SHOT = sound("musket_shot");
    public static final RegistryObject<SoundEvent> WAR_DRUM = sound("war_drum");
    public static final RegistryObject<SoundEvent> SHIP_BELL = sound("ship_bell");
    /** The cabaret's music (streamed): the piano's tunes 1 to 4 (0 is played on note blocks), the singers' songs, the dance. */
    public static final java.util.List<RegistryObject<SoundEvent>> PIANO_SONGS = java.util.List.of(sound("piano.song.1"), sound("piano.song.2"),
            sound("piano.song.3"), sound("piano.song.4"));
    public static final java.util.List<RegistryObject<SoundEvent>> SINGER_SONGS = java.util.List.of(sound("singer.song.0"), sound("singer.song.1"),
            sound("singer.song.2"), sound("singer.song.3"), sound("singer.song.4"));
    public static final RegistryObject<SoundEvent> DANCE_SONG = sound("dance.song");
    /** The Lord of the Seas' flagship: her dark music, looping, heard around her. */
    public static final RegistryObject<SoundEvent> LORD_SHIP_MUSIC = sound("lord_ship.music");

    // ------------------------------------------------------------------ world generation
    public static final RegistryObject<StructureType<PirateIslandStructure>> ISLAND_TYPE = STRUCTURE_TYPES.register("pirate_island",
            () -> () -> PirateIslandStructure.CODEC);
    public static final RegistryObject<StructurePieceType> ISLAND_PIECE = STRUCTURE_PIECES.register("pirate_island",
            () -> (StructurePieceType.ContextlessType) PirateIslandPiece::new);
    public static final RegistryObject<StructureType<NavyFortStructure>> FORT_TYPE = STRUCTURE_TYPES.register("navy_fort",
            () -> () -> NavyFortStructure.CODEC);
    public static final RegistryObject<StructurePieceType> FORT_PIECE = STRUCTURE_PIECES.register("navy_fort",
            () -> (StructurePieceType.ContextlessType) NavyFortPiece::new);

    public static final RegistryObject<StructureType<dev.thievestides.world.TortugaStructure>> TORTUGA_TYPE = STRUCTURE_TYPES.register("tortuga",
            () -> () -> dev.thievestides.world.TortugaStructure.CODEC);
    public static final RegistryObject<StructurePieceType> TORTUGA_PIECE = STRUCTURE_PIECES.register("tortuga",
            () -> (StructurePieceType.ContextlessType) dev.thievestides.world.TortugaPiece::new);
    public static final RegistryObject<StructureType<dev.thievestides.world.NavyBaseStructure>> NAVY_BASE_TYPE = STRUCTURE_TYPES.register("navy_base",
            () -> () -> dev.thievestides.world.NavyBaseStructure.CODEC);
    public static final RegistryObject<StructurePieceType> NAVY_BASE_PIECE = STRUCTURE_PIECES.register("navy_base",
            () -> (StructurePieceType.ContextlessType) dev.thievestides.world.NavyBasePiece::new);

    /** Pirate paintings (Tortuga's walls; also hung at random by the painting item). */
    public static final String[][] PAINTING_SIZES = {{"jolly_roger", "2", "2"}, {"kraken", "4", "2"}, {"copix_portrait", "2", "3"},
            {"treasure_map", "2", "2"}, {"skull_cove", "4", "3"}, {"broadside", "4", "2"}, {"sea_lord", "2", "2"}};

    static {
        for (String[] p : PAINTING_SIZES) {
            PAINTINGS.register(p[0], () -> new net.minecraft.world.entity.decoration.PaintingVariant(16 * Integer.parseInt(p[1]), 16 * Integer.parseInt(p[2])));
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.thieves_tides"))
            .icon(() -> new ItemStack(CAPTAIN_SABER.get()))
            .displayItems((params, out) -> {
                for (RegistryObject<Item> item : new RegistryObject[]{PIRATE_SABER, NAVY_CUTLASS, CAPTAIN_SABER, GREAT_SABER, FLINTLOCK, MUSKET, CANNON_ITEM,
                        CANNONBALL_ITEM, BASALT_CANNONBALL, CRESCENT_SAILS, SHIP_WHEEL_ITEM, LORD_WHEEL_ITEM, LORD_HAT, RUM, DOUBLOON, LOGBOOK, WANTED_POSTER, MEDALLION, PIRATE_EGG, GUNNER_EGG, CAPTAIN_EGG, CORSAIR_EGG,
                        MARINE_EGG, SWORDSMAN_EGG, OFFICER_EGG, COMMANDER_EGG, WARDEN_EGG, MERCHANT_EGG, COPIX_EGG, SEA_LORD_EGG, ADMIRAL_EGG, TRADER_EGG, DOUBLOON_PILE_ITEM, RUM_BARREL_ITEM, ROPE_COIL_ITEM, HANGING_CAGE_ITEM,
                        FISHING_NET_ITEM, BOUNTY_POSTER_ITEM, PIANO_ITEM, TAVERN_TABLE_ITEM, TAVERN_CHAIR_ITEM, BAR_STOOL_ITEM, TAVERN_BENCH_ITEM, COPIX_THRONE_ITEM, ADMIRAL_SEAT_ITEM, ADMIRAL_DESK_ITEM, HANDCUFFS}) {
                    out.accept(item.get());
                }
                for (Contracts.Type type : Contracts.Type.values()) out.accept(Contracts.create(type));
            })
            .build());

    public ThievesTides() {
        raiseHealthCap();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
        TABS.register(modBus);
        PAINTINGS.register(modBus);
        TidesEnchantments.ENCHANTMENTS.register(modBus);
        modBus.addListener(this::attributes);
        EpicFightAnimations.register(modBus);
        dev.thievestides.net.TidesNetwork.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PiratesConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(PirateRaids.class);
        MinecraftForge.EVENT_BUS.register(SeaSpawner.class);
        MinecraftForge.EVENT_BUS.register(ShipHits.class);
        MinecraftForge.EVENT_BUS.register(dev.thievestides.ship.ShipGuard.class);
        MinecraftForge.EVENT_BUS.register(Bounties.class);
        MinecraftForge.EVENT_BUS.register(TidesCommands.class);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerAboutToStartEvent e) -> TradeBook.load());
    }

    /** The game keeps every creature's max health at 1024 or less; the Lord of the Seas has 1500. Raised once, by
     *  finding the 1024 field of the max health attribute (its name differs between dev and the real game), unless
     *  another mod (AttributeFix and the like) already raised it. */
    static void raiseHealthCap() {
        if (!(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH
                instanceof net.minecraft.world.entity.ai.attributes.RangedAttribute ranged)) return;
        try {
            // the cap is the one double field of the attribute at 1024 (left alone if another mod already raised it)
            for (java.lang.reflect.Field f : net.minecraft.world.entity.ai.attributes.RangedAttribute.class.getDeclaredFields()) {
                if (f.getType() != double.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                if (f.getDouble(ranged) == 1024.0) {
                    f.setDouble(ranged, 4096.0);
                    break;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger(MODID).warn("Could not raise the max health cap (the Lord of the Seas stays at 1024)", e);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(PIRATE.get(), PirateEntity.createAttributes().build());
        event.put(CABARET_ARTIST.get(), dev.thievestides.entity.CabaretArtistEntity.createAttributes().build());
        event.put(PIRATE_GUNNER.get(), PirateGunnerEntity.createGunnerAttributes().build());
        event.put(PIRATE_CAPTAIN.get(), PirateCaptainEntity.createCaptainAttributes().build());
        event.put(GRAND_CORSAIR.get(), GrandCorsairEntity.createCorsairAttributes().build());
        event.put(MARINE.get(), MarineEntity.createAttributes().build());
        event.put(NAVY_SWORDSMAN.get(), NavySwordsmanEntity.createAttributes().build());
        event.put(NAVY_OFFICER.get(), NavyOfficerEntity.createAttributes().build());
        event.put(NAVY_COMMANDER.get(), NavyCommanderEntity.createAttributes().build());
        event.put(NAVY_WARDEN.get(), NavyWardenEntity.createAttributes().build());
        event.put(MERCHANT.get(), MerchantEntity.createAttributes().build());
        event.put(COPIX.get(), dev.thievestides.entity.CopixEntity.createCopixAttributes().build());
        event.put(SEA_LORD.get(), dev.thievestides.entity.SeaLordEntity.createAttributes().build());
        event.put(ADMIRAL.get(), dev.thievestides.entity.AdmiralEntity.createAttributes().build());
        event.put(TORTUGA_TRADER.get(), PirateEntity.createAttributes().build());
    }
}
