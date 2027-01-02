package dev.linkedcrafting.gametest;

import dev.linkedcrafting.LinkedConfig;
import dev.linkedcrafting.LinkedCrafting;
import dev.linkedcrafting.ModRegistry;
import dev.linkedcrafting.menu.LinkedCraftingMenu;
import dev.linkedcrafting.storage.ItemKey;
import dev.linkedcrafting.storage.StorageNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Run with {@code ./gradlew runGameTestServer}. Each test builds a small setup on a stone platform.
 */
@GameTestHolder(LinkedCrafting.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LinkedCraftingGameTests {

    private static final BlockPos TABLE = new BlockPos(3, 1, 3);

    private LinkedCraftingGameTests() {
    }

    /** The tests stand side by side: the table must not see the chests of the next one. */
    private static void placeTable(GameTestHelper helper) {
        LinkedConfig.SEARCH_RADIUS.set(0);
        helper.setBlock(TABLE, ModRegistry.LINKED_CRAFTING_TABLE.get().defaultBlockState());
    }

    private static Container container(GameTestHelper helper, BlockPos rel) {
        if (helper.getBlockEntity(rel) instanceof Container c) {
            return c;
        }
        throw new IllegalStateException("No container at " + rel);
    }

    private static long countIn(Container c, net.minecraft.world.item.Item item) {
        long n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (c.getItem(i).is(item)) {
                n += c.getItem(i).getCount();
            }
        }
        return n;
    }

    private static long countIn(Player p, net.minecraft.world.item.Item item) {
        long n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(item)) {
                n += p.getInventory().getItem(i).getCount();
            }
        }
        return n;
    }

    @GameTest(template = "platform")
    public static void scanFindsChainsAndCountsDoubleChestOnce(GameTestHelper helper) {
        placeTable(helper);
        // chest touching the table, barrel touching the chest (chain)
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.CHEST);
        helper.setBlock(new BlockPos(5, 1, 3), Blocks.BARREL);
        // double chest: one half touches the table, the other half does not
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        // furnace touching the table (only what it has cooked), and a chest only reachable through the furnace
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.FURNACE);
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.CHEST);

        container(helper, new BlockPos(4, 1, 3)).setItem(0, new ItemStack(Items.DIRT, 10));
        container(helper, new BlockPos(5, 1, 3)).setItem(0, new ItemStack(Items.DIRT, 5));
        container(helper, new BlockPos(2, 1, 4)).setItem(0, new ItemStack(Items.DIAMOND, 7));
        container(helper, new BlockPos(3, 1, 4)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        container(helper, new BlockPos(3, 1, 2)).setItem(1, new ItemStack(Items.COAL, 4));
        container(helper, new BlockPos(3, 1, 2)).setItem(2, new ItemStack(Items.GLASS, 6));
        container(helper, new BlockPos(3, 1, 1)).setItem(0, new ItemStack(Items.EMERALD, 1));

        StorageNetwork network = new StorageNetwork(helper.getLevel(), helper.absolutePos(TABLE));
        network.rescan();

        helper.assertTrue(network.sources().size() == 4, "expected 4 inventories, got " + network.sources().size());
        helper.assertTrue(network.storageBlockCount() == 5, "expected 5 storage blocks, got " + network.storageBlockCount());

        Map<ItemKey, Long> totals = network.aggregate();
        long dirt = totals.getOrDefault(new ItemKey(new ItemStack(Items.DIRT)), 0L);
        long diamonds = totals.getOrDefault(new ItemKey(new ItemStack(Items.DIAMOND)), 0L);
        helper.assertTrue(dirt == 15, "expected 15 dirt, got " + dirt);
        helper.assertTrue(diamonds == 10, "double chest counted twice or missed: " + diamonds + " diamonds");
        helper.assertTrue(!totals.containsKey(new ItemKey(new ItemStack(Items.COAL))), "the fuel of a furnace must not be used");
        helper.assertTrue(totals.getOrDefault(new ItemKey(new ItemStack(Items.GLASS)), 0L) == 6, "what the furnace has cooked is missing");
        helper.assertTrue(!totals.containsKey(new ItemKey(new ItemStack(Items.EMERALD))), "chest behind a furnace must not be reached");

        // within the radius, everything is, and nothing goes in the furnace
        LinkedConfig.SEARCH_RADIUS.set(2);
        network.rescan();
        LinkedConfig.SEARCH_RADIUS.set(0);
        totals = network.aggregate();
        helper.assertTrue(totals.getOrDefault(new ItemKey(new ItemStack(Items.EMERALD)), 0L) == 1, "a chest two blocks away must be reached");
        helper.assertTrue(totals.getOrDefault(new ItemKey(new ItemStack(Items.DIAMOND)), 0L) == 10, "double chest counted twice: " + totals);
        helper.assertTrue(network.extract(s -> s.is(Items.GLASS), 4, false).getCount() == 4 && container(helper, new BlockPos(3, 1, 2)).getItem(2).getCount() == 2, "what is cooked can be taken");
        helper.assertTrue(network.insert(new ItemStack(Items.GLASS, 3), false).isEmpty() && container(helper, new BlockPos(3, 1, 2)).getItem(2).getCount() == 2, "nothing is put in a furnace");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void brokenChestIsNeverUsedAgain(GameTestHelper helper) {
        placeTable(helper);
        BlockPos chest = new BlockPos(4, 1, 3);
        helper.setBlock(chest, Blocks.CHEST);
        container(helper, chest).setItem(0, new ItemStack(Items.IRON_INGOT, 32));

        StorageNetwork network = new StorageNetwork(helper.getLevel(), helper.absolutePos(TABLE));
        network.rescan();
        helper.assertTrue(network.count(s -> s.is(Items.IRON_INGOT)) == 32, "iron not seen");

        helper.setBlock(chest, Blocks.AIR); // removes the block entity
        ItemStack got = network.extract(s -> s.is(Items.IRON_INGOT), 10, false);
        helper.assertTrue(got.isEmpty(), "extracted " + got + " from a removed chest (dupe)");
        helper.assertTrue(network.sources().isEmpty(), "removed chest still connected");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void insertFillsExistingStacksFirst(GameTestHelper helper) {
        placeTable(helper);
        BlockPos a = new BlockPos(4, 1, 3);
        BlockPos b = new BlockPos(2, 1, 3);
        helper.setBlock(a, Blocks.CHEST);
        helper.setBlock(b, Blocks.BARREL);
        container(helper, b).setItem(5, new ItemStack(Items.COBBLESTONE, 60));

        StorageNetwork network = new StorageNetwork(helper.getLevel(), helper.absolutePos(TABLE));
        network.rescan();
        ItemStack rest = network.insert(new ItemStack(Items.COBBLESTONE, 10), false);
        helper.assertTrue(rest.isEmpty(), "insert left " + rest);
        helper.assertTrue(container(helper, b).getItem(5).getCount() == 64, "existing stack not topped up first");
        helper.assertTrue(countIn(container(helper, a), Items.COBBLESTONE) + countIn(container(helper, b), Items.COBBLESTONE) == 70, "items lost");

        ItemStack taken = network.extract(s -> s.is(Items.COBBLESTONE), 40, false);
        helper.assertTrue(taken.getCount() == 40, "extracted " + taken.getCount());
        helper.assertTrue(network.count(s -> s.is(Items.COBBLESTONE)) == 30, "wrong remaining count");
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void shiftCraftingRefillsFromStorage(GameTestHelper helper) {
        placeTable(helper);
        BlockPos chest = new BlockPos(4, 1, 3);
        helper.setBlock(chest, Blocks.CHEST);
        container(helper, chest).setItem(0, new ItemStack(Items.OAK_PLANKS, 64));

        ServerLevel level = helper.getLevel();
        Player player = FakePlayerFactory.getMinecraft(level);
        player.getInventory().clearContent();
        LinkedCraftingMenu menu = new LinkedCraftingMenu(100, player.getInventory(), ContainerLevelAccess.create(level, helper.absolutePos(TABLE)));

        // same thing the JEI '+' button sends for the stick recipe (planks in slots 0 and 3)
        List<List<ItemStack>> options = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            options.add(i == 0 || i == 3 ? List.of(new ItemStack(Items.OAK_PLANKS)) : List.of());
        }
        menu.fillGrid(player, options, false);

        ItemStack result = menu.getSlot(LinkedCraftingMenu.RESULT_SLOT).getItem();
        helper.assertTrue(result.is(Items.STICK) && result.getCount() == 4, "expected 4 sticks in the result slot, got " + result);

        menu.clicked(LinkedCraftingMenu.RESULT_SLOT, 0, ClickType.QUICK_MOVE, player);

        long sticks = countIn(player, Items.STICK);
        long planksLeft = countIn(container(helper, chest), Items.OAK_PLANKS);
        helper.assertTrue(sticks == 128, "expected 128 sticks after shift-click, got " + sticks);
        helper.assertTrue(planksLeft == 0, "expected the chest to be used up, " + planksLeft + " planks left");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void maxTransferAndClearGrid(GameTestHelper helper) {
        placeTable(helper);
        BlockPos chest = new BlockPos(3, 2, 3); // on top of the table
        helper.setBlock(chest, Blocks.CHEST);
        container(helper, chest).setItem(0, new ItemStack(Items.COBBLESTONE, 20));

        ServerLevel level = helper.getLevel();
        Player player = FakePlayerFactory.getMinecraft(level);
        player.getInventory().clearContent();
        LinkedCraftingMenu menu = new LinkedCraftingMenu(101, player.getInventory(), ContainerLevelAccess.create(level, helper.absolutePos(TABLE)));

        // furnace: ring of 8 cobblestone
        List<List<ItemStack>> options = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            options.add(i == 4 ? List.of() : List.of(new ItemStack(Items.COBBLESTONE)));
        }
        menu.fillGrid(player, options, true);

        helper.assertTrue(menu.getCraftSlots().getItem(0).getCount() == 2, "expected 2 sets, got " + menu.getCraftSlots().getItem(0));
        helper.assertTrue(menu.getCraftSlots().getItem(4).isEmpty(), "centre must stay empty");
        helper.assertTrue(countIn(container(helper, chest), Items.COBBLESTONE) == 4, "expected 4 cobblestone left in the chest");
        ItemStack result = menu.getSlot(LinkedCraftingMenu.RESULT_SLOT).getItem();
        helper.assertTrue(result.is(Items.FURNACE), "expected a furnace, got " + result);

        menu.clearGridToStorage(player);
        helper.assertTrue(countIn(container(helper, chest), Items.COBBLESTONE) == 20, "clear grid did not return everything");
        helper.assertTrue(countIn(player, Items.COBBLESTONE) == 0, "items went to the player instead of the storage");
        menu.removed(player);
        helper.succeed();
    }

    @GameTest(template = "platform")
    public static void advancementsAreLoaded(GameTestHelper helper) {
        for (String name : List.of("root", "linked", "one_click", "endless_craft", "tidy_up", "web", "library")) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements()
                    .getAdvancement(new net.minecraft.resources.ResourceLocation("linkedcrafting", name)) != null, "missing advancement " + name);
        }
        helper.succeed();
    }
}
