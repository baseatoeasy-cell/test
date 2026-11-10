package dev.linkedcrafting;

import dev.linkedcrafting.block.LinkedCraftingTableBlock;
import dev.linkedcrafting.block.LinkedCraftingTableItem;
import dev.linkedcrafting.menu.LinkedCraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LinkedCrafting.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LinkedCrafting.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, LinkedCrafting.MOD_ID);

    public static final RegistryObject<Block> LINKED_CRAFTING_TABLE = BLOCKS.register("linked_crafting_table",
            () -> new LinkedCraftingTableBlock(BlockBehaviour.Properties.copy(Blocks.CRAFTING_TABLE)));

    public static final RegistryObject<Item> LINKED_CRAFTING_TABLE_ITEM = ITEMS.register("linked_crafting_table",
            () -> new LinkedCraftingTableItem(LINKED_CRAFTING_TABLE.get(), new Item.Properties()));

    public static final RegistryObject<MenuType<LinkedCraftingMenu>> LINKED_CRAFTING_MENU = MENUS.register("linked_crafting_table",
            () -> IForgeMenuType.create((windowId, inventory, buf) -> new LinkedCraftingMenu(windowId, inventory, buf)));

    private ModRegistry() {
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
    }
}
