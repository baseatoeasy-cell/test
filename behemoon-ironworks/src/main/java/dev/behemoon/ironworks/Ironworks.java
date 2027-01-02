package dev.behemoon.ironworks;

import dev.behemoon.ironworks.chest.ChestItem;
import dev.behemoon.ironworks.chest.ChestUpgrade;
import dev.behemoon.ironworks.chest.FirstVersionChest;
import dev.behemoon.ironworks.chest.KeepRecipe;
import dev.behemoon.ironworks.chest.RemoteChestMenu;
import dev.behemoon.ironworks.chest.TierChestBlock;
import dev.behemoon.ironworks.furnace.FurnaceEntity;
import dev.behemoon.ironworks.furnace.FurnaceItem;
import dev.behemoon.ironworks.furnace.FurnaceMenu;
import dev.behemoon.ironworks.furnace.FurnaceUpgrade;
import dev.behemoon.ironworks.furnace.TierFurnaceBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@Mod(Ironworks.MODID)
public class Ironworks {

    public static final String MODID = "behemoon_ironworks";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final Map<Tier, RegistryObject<TierFurnaceBlock>> FURNACES = new EnumMap<>(Tier.class);
    public static final Map<Tier, RegistryObject<TierChestBlock>> CHESTS = new EnumMap<>(Tier.class);
    public static final Map<Tier, RegistryObject<Item>> FURNACE_UPGRADES = new EnumMap<>(Tier.class);
    public static final Map<Tier, RegistryObject<Item>> CHEST_UPGRADES = new EnumMap<>(Tier.class);

    static {
        for (Tier tier : Tier.values()) {
            RegistryObject<TierFurnaceBlock> furnace = BLOCKS.register(tier.id + "_furnace", () -> new TierFurnaceBlock(tier));
            FURNACES.put(tier, furnace);
            ITEMS.register(tier.id + "_furnace", () -> new FurnaceItem(furnace.get(), properties(tier)));
        }
        for (Tier tier : Tier.values()) {
            RegistryObject<TierChestBlock> chest = BLOCKS.register(tier.id + "_chest", () -> new TierChestBlock(tier));
            CHESTS.put(tier, chest);
            ITEMS.register(tier.id + "_chest", () -> new ChestItem(chest.get(), properties(tier)));
        }
        for (Tier tier : Tier.values()) {
            FURNACE_UPGRADES.put(tier, ITEMS.register(tier.id + "_furnace_upgrade", () -> new FurnaceUpgrade(tier, properties(tier))));
        }
        for (Tier tier : Tier.values()) {
            CHEST_UPGRADES.put(tier, ITEMS.register(tier.id + "_chest_upgrade", () -> new ChestUpgrade(tier, properties(tier))));
        }
    }

    public static final RegistryObject<Item> ENDER_LINK = ITEMS.register("ender_link",
            () -> new EnderLink(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()));

    public static final RegistryObject<BlockEntityType<FurnaceEntity>> FURNACE_ENTITY = ENTITIES.register("furnace",
            () -> BlockEntityType.Builder.of(FurnaceEntity::new, blocks(FURNACES)).build(null));
    /** The name under which the chests placed with the version 1.0.0 were saved: see {@link FirstVersionChest}. */
    public static final RegistryObject<BlockEntityType<FirstVersionChest>> FIRST_VERSION_CHEST = ENTITIES.register("chest",
            () -> BlockEntityType.Builder.of(FirstVersionChest::new, blocks(CHESTS)).build(null));

    public static final RegistryObject<MenuType<FurnaceMenu>> FURNACE_MENU = MENUS.register("furnace",
            () -> IForgeMenuType.create((id, inventory, data) -> new FurnaceMenu(id, inventory, data.readBlockPos())));
    public static final RegistryObject<MenuType<RemoteChestMenu>> REMOTE_MENU = MENUS.register("remote_chest",
            () -> IForgeMenuType.create(RemoteChestMenu::read));
    public static final RegistryObject<RecipeSerializer<KeepRecipe>> KEEP_RECIPE = RECIPES.register("keep_content", KeepRecipe.Serializer::new);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.behemoon_ironworks"))
            .icon(() -> new ItemStack(FURNACES.get(Tier.HELIORITE).get()))
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    public Ironworks() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPES.register(bus);
        TABS.register(bus);
        bus.addListener(this::setup);
        Net.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, IWConfig.SPEC);
    }

    private void setup(FMLCommonSetupEvent event) {
        // Our chests are chests of Sophisticated Storage: its block entity must accept them as its own.
        event.enqueueWork(() -> {
            BlockEntityType<?> type = ModBlocks.CHEST_BLOCK_ENTITY_TYPE.get();
            Set<Block> valid = new HashSet<>(type.validBlocks);
            valid.addAll(List.of(blocks(CHESTS)));
            type.validBlocks = valid;
        });
        // The chunks kept loaded by the Heliorite Chests: forgotten when the chest is no longer there.
        event.enqueueWork(() -> ForgeChunkManager.setForcedChunkLoadingCallback(MODID, (level, tickets) ->
                tickets.getBlockTickets().keySet().stream().filter(pos -> !IWConfig.HELIORITE_KEEPS_LOADED.get()
                        || !(level.getBlockState(pos).getBlock() instanceof TierChestBlock)).toList().forEach(tickets::removeAllTickets)));
    }

    private static Item.Properties properties(Tier tier) {
        return new Item.Properties().fireResistant().rarity(tier == Tier.HELIORITE ? Rarity.EPIC : tier == Tier.ENDERITE ? Rarity.UNCOMMON : Rarity.RARE);
    }

    private static Block[] blocks(Map<Tier, ? extends Supplier<? extends Block>> map) {
        return map.values().stream().map(Supplier::get).toArray(Block[]::new);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}
