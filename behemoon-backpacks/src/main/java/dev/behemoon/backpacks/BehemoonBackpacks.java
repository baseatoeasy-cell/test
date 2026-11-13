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

    public static final RegistryObject<BackpackItem> ENDERITE_BACKPACK = ITEMS.register("enderite_backpack",
            () -> new BackpackItem(BBConfig.ENDERITE_SLOTS::get, BBConfig.ENDERITE_UPGRADES::get, ENDERITE_BACKPACK_BLOCK, Item.Properties::fireResistant));
    public static final RegistryObject<BackpackItem> BEHEMOTH_BACKPACK = ITEMS.register("behemoth_backpack",
            () -> new BackpackItem(BBConfig.BEHEMOTH_SLOTS::get, BBConfig.BEHEMOTH_UPGRADES::get, BEHEMOTH_BACKPACK_BLOCK, Item.Properties::fireResistant));

    // Tier 4 is x16 in Sophisticated Backpacks: Enderite x32, Behemoth x64 (Omega stays above).
    public static final RegistryObject<StackUpgradeItem> STACK_UPGRADE_ENDERITE = ITEMS.register("stack_upgrade_enderite_tier",
            () -> new StackUpgradeItem(32.0, Config.SERVER.maxUpgradesPerStorage));
    public static final RegistryObject<StackUpgradeItem> STACK_UPGRADE_BEHEMOTH = ITEMS.register("stack_upgrade_behemoth_tier",
            () -> new StackUpgradeItem(64.0, Config.SERVER.maxUpgradesPerStorage));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.behemoon_backpacks"))
            .icon(() -> new ItemStack(BEHEMOTH_BACKPACK.get()))
            .displayItems((params, out) -> {
                out.accept(ENDERITE_BACKPACK.get());
                out.accept(BEHEMOTH_BACKPACK.get());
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

    /** The placed backpack uses Sophisticated Backpacks' block entity: our two blocks must be declared valid for it. */
    @SuppressWarnings("unchecked")
    private static void addBlocksToBackpackBlockEntity() {
        BlockEntityType<?> type = ModBlocks.BACKPACK_TILE_TYPE.get();
        try {
            for (Field field : BlockEntityType.class.getDeclaredFields()) {
                if (!Set.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Set<Block> valid = new HashSet<>((Set<Block>) field.get(type));
                valid.add(ENDERITE_BACKPACK_BLOCK.get());
                valid.add(BEHEMOTH_BACKPACK_BLOCK.get());
                field.set(type, valid);
                return;
            }
            LOGGER.error("Behemoon Backpacks: valid block set not found on the backpack block entity type");
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Behemoon Backpacks: could not register the backpack blocks on the block entity type", e);
        }
    }
}
