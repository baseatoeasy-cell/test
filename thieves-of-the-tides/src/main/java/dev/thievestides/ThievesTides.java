package dev.thievestides;

import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.CannonballEntity;
import dev.thievestides.entity.CorsairEntity;
import dev.thievestides.entity.MarineEntity;
import dev.thievestides.entity.MerchantSailorEntity;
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

    public static final RegistryObject<EntityType<CorsairEntity>> CORSAIR = ENTITIES.register("corsair",
            () -> EntityType.Builder.<CorsairEntity>of(CorsairEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(10).build("corsair"));
    public static final RegistryObject<EntityType<MarineEntity>> MARINE = ENTITIES.register("marine",
            () -> EntityType.Builder.<MarineEntity>of(MarineEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("marine"));
    public static final RegistryObject<EntityType<MerchantSailorEntity>> MERCHANT_SAILOR = ENTITIES.register("merchant_sailor",
            () -> EntityType.Builder.<MerchantSailorEntity>of(MerchantSailorEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("merchant_sailor"));
    public static final RegistryObject<EntityType<NavyOfficerEntity>> NAVY_OFFICER = ENTITIES.register("navy_officer",
            () -> EntityType.Builder.<NavyOfficerEntity>of(NavyOfficerEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build("navy_officer"));

    private static final Map<ShipClass, RegistryObject<EntityType<ShipEntity>>> SHIPS = new EnumMap<>(ShipClass.class);

    static {
        for (ShipClass cls : ShipClass.values()) {
            float width = Math.max(cls.beam, cls.length * 0.7F);
            SHIPS.put(cls, ENTITIES.register(cls.id, () -> EntityType.Builder.<ShipEntity>of((type, level) -> new ShipEntity(type, level, cls), MobCategory.MISC)
                    .sized(width, cls.depth + 2.0F).clientTrackingRange(16).updateInterval(2).fireImmune().build(cls.id)));
        }
    }

    public static EntityType<ShipEntity> ship(ShipClass cls) {
        return SHIPS.get(cls).get();
    }

    // ------------------------------------------------------------------ blocks
    public static final RegistryObject<Block> CANNON = BLOCKS.register("pirate_cannon", () -> new PirateCannonBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(4.0F, 20.0F).sound(SoundType.WOOD).noOcclusion()));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<PirateCannonBlockEntity>> CANNON_BE = BLOCK_ENTITIES.register("pirate_cannon",
            () -> BlockEntityType.Builder.of(PirateCannonBlockEntity::new, CANNON.get()).build(null));

    // ------------------------------------------------------------------ items
    public static final RegistryObject<Item> CANNON_ITEM = ITEMS.register("pirate_cannon", () -> new BlockItem(CANNON.get(), new Item.Properties()));
    public static final RegistryObject<Item> CANNONBALL_ITEM = ITEMS.register("cannonball", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> DOUBLOON = ITEMS.register("doubloon", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> RUM = ITEMS.register("rum", () -> new RumItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PIRATE_SABER = ITEMS.register("pirate_saber",
            () -> new SwordItem(Tiers.IRON, 3, -2.2F, new Item.Properties()));
    public static final RegistryObject<Item> CAPTAIN_SABER = ITEMS.register("captain_saber",
            () -> new SwordItem(Tiers.DIAMOND, 4, -2.2F, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> FLINTLOCK = ITEMS.register("flintlock_pistol",
            () -> new FlintlockItem(new Item.Properties().durability(250)));
    public static final RegistryObject<Item> PIRATE_EGG = ITEMS.register("pirate_spawn_egg",
            () -> new ForgeSpawnEggItem(PIRATE, 0x8B1A1A, 0xE8D9B0, new Item.Properties()));
    public static final RegistryObject<Item> GUNNER_EGG = ITEMS.register("pirate_gunner_spawn_egg",
            () -> new ForgeSpawnEggItem(PIRATE_GUNNER, 0x1F3A63, 0xC9A23F, new Item.Properties()));
    public static final RegistryObject<Item> CAPTAIN_EGG = ITEMS.register("pirate_captain_spawn_egg",
            () -> new ForgeSpawnEggItem(PIRATE_CAPTAIN, 0x5A0E0E, 0xF2C14E, new Item.Properties()));

    public static final RegistryObject<Item> NAVY_CUTLASS = ITEMS.register("navy_cutlass",
            () -> new SwordItem(Tiers.DIAMOND, 3, -2.1F, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> MEDALLION = ITEMS.register("captain_medallion",
            () -> new CaptainMedallionItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> WANTED_POSTER = ITEMS.register("wanted_poster",
            () -> new WantedPosterItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CORSAIR_EGG = ITEMS.register("corsair_spawn_egg",
            () -> new ForgeSpawnEggItem(CORSAIR, 0x24483A, 0x96181E, new Item.Properties()));
    public static final RegistryObject<Item> MARINE_EGG = ITEMS.register("marine_spawn_egg",
            () -> new ForgeSpawnEggItem(MARINE, 0x284696, 0xE8E2D2, new Item.Properties()));
    public static final RegistryObject<Item> MERCHANT_EGG = ITEMS.register("merchant_sailor_spawn_egg",
            () -> new ForgeSpawnEggItem(MERCHANT_SAILOR, 0xE8E2D2, 0x5C3C22, new Item.Properties()));
    public static final RegistryObject<Item> OFFICER_EGG = ITEMS.register("navy_officer_spawn_egg",
            () -> new ForgeSpawnEggItem(NAVY_OFFICER, 0x22305C, 0xE0B440, new Item.Properties()));

    // ------------------------------------------------------------------ sounds
    public static final RegistryObject<SoundEvent> CANNON_FIRE = sound("cannon_fire");
    public static final RegistryObject<SoundEvent> PISTOL_SHOT = sound("pistol_shot");
    public static final RegistryObject<SoundEvent> RAID_HORN = sound("raid_horn");

    // ------------------------------------------------------------------ world generation
    public static final RegistryObject<StructureType<PirateIslandStructure>> ISLAND_TYPE = STRUCTURE_TYPES.register("pirate_island",
            () -> () -> PirateIslandStructure.CODEC);
    public static final RegistryObject<StructurePieceType> ISLAND_PIECE = STRUCTURE_PIECES.register("pirate_island",
            () -> (StructurePieceType.ContextlessType) PirateIslandPiece::new);
    public static final RegistryObject<StructureType<NavyFortStructure>> FORT_TYPE = STRUCTURE_TYPES.register("navy_fort",
            () -> () -> NavyFortStructure.CODEC);
    public static final RegistryObject<StructurePieceType> FORT_PIECE = STRUCTURE_PIECES.register("navy_fort",
            () -> (StructurePieceType.ContextlessType) NavyFortPiece::new);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.thieves_tides"))
            .icon(() -> new ItemStack(CAPTAIN_SABER.get()))
            .displayItems((params, out) -> {
                out.accept(PIRATE_SABER.get());
                out.accept(CAPTAIN_SABER.get());
                out.accept(FLINTLOCK.get());
                out.accept(CANNON_ITEM.get());
                out.accept(CANNONBALL_ITEM.get());
                out.accept(RUM.get());
                out.accept(DOUBLOON.get());
                out.accept(PIRATE_EGG.get());
                out.accept(GUNNER_EGG.get());
                out.accept(CAPTAIN_EGG.get());
                out.accept(CORSAIR_EGG.get());
                out.accept(MARINE_EGG.get());
                out.accept(MERCHANT_EGG.get());
                out.accept(OFFICER_EGG.get());
                out.accept(NAVY_CUTLASS.get());
                out.accept(WANTED_POSTER.get());
                out.accept(MEDALLION.get());
            })
            .build());

    public ThievesTides() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
        TABS.register(modBus);
        modBus.addListener(this::attributes);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PiratesConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(PirateRaids.class);
        MinecraftForge.EVENT_BUS.register(SeaSpawner.class);
        MinecraftForge.EVENT_BUS.register(ShipHits.class);
        MinecraftForge.EVENT_BUS.register(Bounties.class);
        MinecraftForge.EVENT_BUS.register(TidesCommands.class);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(PIRATE.get(), PirateEntity.createAttributes().build());
        event.put(PIRATE_GUNNER.get(), PirateGunnerEntity.createGunnerAttributes().build());
        event.put(PIRATE_CAPTAIN.get(), PirateCaptainEntity.createCaptainAttributes().build());
        event.put(CORSAIR.get(), CorsairEntity.createCorsairAttributes().build());
        event.put(MARINE.get(), MarineEntity.createAttributes().build());
        event.put(MERCHANT_SAILOR.get(), MerchantSailorEntity.createAttributes().build());
        event.put(NAVY_OFFICER.get(), NavyOfficerEntity.createAttributes().build());
    }
}
