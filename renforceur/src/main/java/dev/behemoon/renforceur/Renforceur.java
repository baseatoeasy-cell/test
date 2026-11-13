package dev.behemoon.renforceur;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Renforceur.MODID)
public class Renforceur {
    public static final String MODID = "renforceur";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);

    public static final ReinforceTrigger TRIGGER = new ReinforceTrigger();

    public static final RegistryObject<SoundEvent> REINFORCE_SOUND = sound("reinforce");
    public static final RegistryObject<SoundEvent> AMBIENT_SOUND = sound("ambient");
    public static final RegistryObject<SoundEvent> DENY_SOUND = sound("deny");

    public static final RegistryObject<Block> REINFORCER = BLOCKS.register("reinforcer", () -> new ReinforcerBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .lightLevel(state -> 15)));

    public static final RegistryObject<Item> REINFORCER_ITEM = ITEMS.register("reinforcer",
            () -> new BlockItem(REINFORCER.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }
            });

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<ReinforcerBlockEntity>> REINFORCER_BE = BLOCK_ENTITIES.register("reinforcer",
            () -> BlockEntityType.Builder.of(ReinforcerBlockEntity::new, REINFORCER.get()).build(null));

    public static final RegistryObject<MenuType<ReinforcerMenu>> MENU = MENUS.register("reinforcer",
            () -> IForgeMenuType.create((id, inv, buf) -> new ReinforcerMenu(id, inv)));

    public Renforceur() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(this::creativeTabs);
        modBus.addListener(this::commonSetup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RenforceurConfig.SPEC);
        // LOWEST: runs after every other mod (Attributizer, Epic Fight, Apotheosis...), so nothing can overwrite the x2
        // and every stat the item ends up with is doubled.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, Reinforcement::onAttributes);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MODID, name)));
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CriteriaTriggers.register(TRIGGER));
    }

    private void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(REINFORCER_ITEM);
        }
    }
}
