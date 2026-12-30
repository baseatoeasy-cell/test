package dev.behemoon.backpacks;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod(BehemoonBackpacks.MODID)
public class BehemoonBackpacks {
    public static final String MODID = "behemoon_backpacks";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Same blast resistance as the Netherite backpack.
    public static final RegistryObject<BackpackBlock> ENDERITE_BACKPACK_BLOCK = BLOCKS.register("enderite_backpack", () -> new BackpackBlock(1200.0F));
    public static final RegistryObject<BackpackBlock> BEHEMOTH_BACKPACK_BLOCK = BLOCKS.register("behemoth_backpack", () -> new BackpackBlock(1200.0F));

    // 1.1.0: the materials of the Behemoth Moon, from the Lunar Silver to the Heliorite.
    public static final RegistryObject<BackpackBlock> LUNAR_SILVER_BACKPACK_BLOCK = BLOCKS.register("lunar_silver_backpack", () -> new BackpackBlock(1200.0F));
    public static final RegistryObject<BackpackBlock> SANGUINITE_BACKPACK_BLOCK = BLOCKS.register("sanguinite_backpack", () -> new BackpackBlock(1200.0F));
    public static final RegistryObject<BackpackBlock> SELENITE_BACKPACK_BLOCK = BLOCKS.register("selenite_backpack", () -> new BackpackBlock(1200.0F));
    public static final RegistryObject<BackpackBlock> HELIORITE_BACKPACK_BLOCK = BLOCKS.register("heliorite_backpack", () -> new BackpackBlock(1200.0F));
    // 1.2.0: after the Heliorite, a Black Heart sewn in it.
    public static final RegistryObject<BackpackBlock> VESH_BACKPACK_BLOCK = BLOCKS.register("vesh_backpack", () -> new BackpackBlock(1200.0F));

    public static final RegistryObject<BackpackItem> ENDERITE_BACKPACK = ITEMS.register("enderite_backpack",
            () -> new BackpackItem(BBConfig.ENDERITE_SLOTS::get, BBConfig.ENDERITE_UPGRADES::get, ENDERITE_BACKPACK_BLOCK, Item.Properties::fireResistant));
    public static final RegistryObject<BackpackItem> BEHEMOTH_BACKPACK = ITEMS.register("behemoth_backpack",
            () -> new BackpackItem(BBConfig.BEHEMOTH_SLOTS::get, BBConfig.BEHEMOTH_UPGRADES::get, BEHEMOTH_BACKPACK_BLOCK, Item.Properties::fireResistant));

    public static final RegistryObject<BackpackItem> LUNAR_SILVER_BACKPACK = ITEMS.register("lunar_silver_backpack",
            () -> new BackpackItem(BBConfig.LUNAR_SILVER_SLOTS::get, BBConfig.LUNAR_SILVER_UPGRADES::get, LUNAR_SILVER_BACKPACK_BLOCK, Item.Properties::fireResistant));
    public static final RegistryObject<BackpackItem> SANGUINITE_BACKPACK = ITEMS.register("sanguinite_backpack",
            () -> new BackpackItem(BBConfig.SANGUINITE_SLOTS::get, BBConfig.SANGUINITE_UPGRADES::get, SANGUINITE_BACKPACK_BLOCK, Item.Properties::fireResistant));
    public static final RegistryObject<BackpackItem> SELENITE_BACKPACK = ITEMS.register("selenite_backpack",
            () -> new BackpackItem(BBConfig.SELENITE_SLOTS::get, BBConfig.SELENITE_UPGRADES::get, SELENITE_BACKPACK_BLOCK, Item.Properties::fireResistant));
    public static final RegistryObject<BackpackItem> HELIORITE_BACKPACK = ITEMS.register("heliorite_backpack",
            () -> new BackpackItem(BBConfig.HELIORITE_SLOTS::get, BBConfig.HELIORITE_UPGRADES::get, HELIORITE_BACKPACK_BLOCK, Item.Properties::fireResistant));
    public static final RegistryObject<BackpackItem> VESH_BACKPACK = ITEMS.register("vesh_backpack",
            () -> new BackpackItem(BBConfig.VESH_SLOTS::get, BBConfig.VESH_UPGRADES::get, VESH_BACKPACK_BLOCK, Item.Properties::fireResistant));

    /** Every backpack of the mod, from the smallest to the greatest. */
    public static final List<RegistryObject<BackpackItem>> BACKPACKS = List.of(ENDERITE_BACKPACK, BEHEMOTH_BACKPACK,
            LUNAR_SILVER_BACKPACK, SANGUINITE_BACKPACK, SELENITE_BACKPACK, HELIORITE_BACKPACK, VESH_BACKPACK);
    public static final List<RegistryObject<BackpackBlock>> BACKPACK_BLOCKS = List.of(ENDERITE_BACKPACK_BLOCK, BEHEMOTH_BACKPACK_BLOCK,
            LUNAR_SILVER_BACKPACK_BLOCK, SANGUINITE_BACKPACK_BLOCK, SELENITE_BACKPACK_BLOCK, HELIORITE_BACKPACK_BLOCK, VESH_BACKPACK_BLOCK);

    // Tier 4 is x16 in Sophisticated Backpacks: Enderite x32, Behemoth x64 (Omega stays above).
    public static final RegistryObject<StackUpgradeItem> STACK_UPGRADE_ENDERITE = ITEMS.register("stack_upgrade_enderite_tier",
            () -> new StackUpgradeItem(32.0, Config.SERVER.maxUpgradesPerStorage));
    public static final RegistryObject<StackUpgradeItem> STACK_UPGRADE_BEHEMOTH = ITEMS.register("stack_upgrade_behemoth_tier",
            () -> new StackUpgradeItem(64.0, Config.SERVER.maxUpgradesPerStorage));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.behemoon_backpacks"))
            .icon(() -> new ItemStack(HELIORITE_BACKPACK.get()))
            .displayItems((params, out) -> {
                BACKPACKS.forEach(b -> out.accept(b.get()));
                out.accept(STACK_UPGRADE_ENDERITE.get());
                out.accept(STACK_UPGRADE_BEHEMOTH.get());
            })
            .build());

    public BehemoonBackpacks() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(this::commonSetup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BBConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(BehemoonBackpacks::addBlocksToBackpackBlockEntity);
    }

    /** The placed backpack uses Sophisticated Backpacks' block entity: our blocks must be declared valid for it. */
    @SuppressWarnings("unchecked")
    private static void addBlocksToBackpackBlockEntity() {
        BlockEntityType<?> type = ModBlocks.BACKPACK_TILE_TYPE.get();
        try {
            for (Field field : BlockEntityType.class.getDeclaredFields()) {
                if (!Set.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Set<Block> valid = new HashSet<>((Set<Block>) field.get(type));
                BACKPACK_BLOCKS.forEach(b -> valid.add(b.get()));
                field.set(type, valid);
                return;
            }
            LOGGER.error("Behemoon Backpacks: valid block set not found on the backpack block entity type");
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Behemoon Backpacks: could not register the backpack blocks on the block entity type", e);
        }
    }
}
