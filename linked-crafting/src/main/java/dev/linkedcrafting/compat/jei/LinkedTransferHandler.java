package dev.linkedcrafting.compat.jei;

import dev.linkedcrafting.ModRegistry;
import dev.linkedcrafting.menu.LinkedCraftingMenu;
import dev.linkedcrafting.network.FillGridPacket;
import dev.linkedcrafting.network.ModNetwork;
import dev.linkedcrafting.storage.ItemKey;
import dev.linkedcrafting.storage.StorageEntry;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JEI '+' button. The check (red slots when something is missing) uses what the client knows:
 * the synced storage content, the player's inventory and what is already in the grid.
 * The actual move is done by the server ({@link LinkedCraftingMenu#fillGrid}).
 */
public class LinkedTransferHandler implements IRecipeTransferHandler<LinkedCraftingMenu, CraftingRecipe> {

    private final IRecipeTransferHandlerHelper helper;

    public LinkedTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    @Override
    public Class<? extends LinkedCraftingMenu> getContainerClass() {
        return LinkedCraftingMenu.class;
    }

    @Override
    public Optional<MenuType<LinkedCraftingMenu>> getMenuType() {
        return Optional.of(ModRegistry.LINKED_CRAFTING_MENU.get());
    }

    @Override
    public RecipeType<CraftingRecipe> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    @Override
    @Nullable
    @SuppressWarnings("removal")
    public IRecipeTransferError transferRecipe(LinkedCraftingMenu menu, CraftingRecipe recipe, IRecipeSlotsView recipeSlots,
                                               Player player, boolean maxTransfer, boolean doTransfer) {
        List<IRecipeSlotView> inputs = recipeSlots.getSlotViews(RecipeIngredientRole.INPUT);
        if (inputs.size() > FillGridPacket.MAX_SLOTS) {
            return helper.createInternalError();
        }

        List<List<ItemStack>> options = new ArrayList<>(inputs.size());
        for (IRecipeSlotView slot : inputs) {
            List<ItemStack> list = new ArrayList<>();
            // displayed ingredient first: it is the one the player is looking at
            slot.getDisplayedItemStack().ifPresent(s -> list.add(s.copyWithCount(1)));
            slot.getItemStacks()
                    .filter(s -> !s.isEmpty())
                    .limit(FillGridPacket.MAX_OPTIONS)
                    .forEach(s -> {
                        if (list.size() < FillGridPacket.MAX_OPTIONS && list.stream().noneMatch(o -> ItemStack.isSameItemSameTags(o, s))) {
                            list.add(s.copyWithCount(1));
                        }
                    });
            options.add(list);
        }

        // What can we use? (storage + inventory + current grid)
        List<PoolEntry> pool = new ArrayList<>();
        for (StorageEntry e : menu.getClientEntries()) {
            pool.add(new PoolEntry(e.stack(), e.count()));
        }
        for (int i = 0; i < 36; i++) {
            addToPool(pool, player.getInventory().getItem(i));
        }
        for (int i = 0; i < menu.getCraftSlots().getContainerSize(); i++) {
            addToPool(pool, menu.getCraftSlots().getItem(i));
        }

        List<IRecipeSlotView> missing = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            List<ItemStack> slotOptions = options.get(i);
            if (slotOptions.isEmpty()) {
                continue;
            }
            if (!takeFromPool(pool, slotOptions)) {
                missing.add(inputs.get(i));
            }
        }
        if (!missing.isEmpty()) {
            return helper.createUserErrorForMissingSlots(Component.translatable("jei.linkedcrafting.missing"), missing);
        }

        if (doTransfer) {
            List<List<ItemStack>> bySlot = new ArrayList<>(FillGridPacket.MAX_SLOTS);
            for (int i = 0; i < FillGridPacket.MAX_SLOTS; i++) {
                bySlot.add(i < options.size() ? options.get(i) : List.of());
            }
            ModNetwork.sendToServer(new FillGridPacket(menu.containerId, bySlot, maxTransfer));
        }
        return null;
    }

    private static void addToPool(List<PoolEntry> pool, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (PoolEntry p : pool) {
            if (p.key.matches(stack)) {
                p.count += stack.getCount();
                return;
            }
        }
        pool.add(new PoolEntry(stack, stack.getCount()));
    }

    private static boolean takeFromPool(List<PoolEntry> pool, List<ItemStack> slotOptions) {
        // same order as the server: exact matches first, then same item with other NBT
        for (int pass = 0; pass < 2; pass++) {
            for (ItemStack option : slotOptions) {
                for (PoolEntry p : pool) {
                    if (p.count <= 0) {
                        continue;
                    }
                    boolean ok = pass == 0 ? new ItemKey(option).matches(p.stack) : p.stack.is(option.getItem());
                    if (ok) {
                        p.count--;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static final class PoolEntry {
        final ItemStack stack;
        final ItemKey key;
        long count;

        PoolEntry(ItemStack stack, long count) {
            this.stack = stack;
            this.key = new ItemKey(stack);
            this.count = count;
        }
    }
}
