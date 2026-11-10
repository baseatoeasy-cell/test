package dev.linkedcrafting.devtest;

import com.mojang.blaze3d.platform.Window;
import dev.linkedcrafting.LinkedCrafting;
import dev.linkedcrafting.ModRegistry;
import dev.linkedcrafting.block.LinkedCraftingTableBlock;
import dev.linkedcrafting.menu.LinkedCraftingMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * DEV ONLY (excluded from the jar). With LINKEDCRAFTING_UITEST=1, runClient creates a flat world, builds a
 * storage setup, opens the table, takes screenshots (run/screenshots) and quits. Used by CI to check the GUI.
 */
@Mod.EventBusSubscriber(modid = LinkedCrafting.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class UiScreenshotTest {

    private static final boolean ENABLED = "1".equals(System.getenv("LINKEDCRAFTING_UITEST"));
    private static int stage;
    private static int timer;
    private static BlockPos tablePos;

    private UiScreenshotTest() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!ENABLED || stage != 0 || !(event.getScreen() instanceof TitleScreen)) {
            return;
        }
        stage = 1;
        Minecraft mc = Minecraft.getInstance();
        LinkedCrafting.LOGGER.info("[uitest] creating world");
        mc.createWorldOpenFlows().createFreshLevel("uitest",
                new LevelSettings("uitest", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(42L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END || stage == 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.player == null || mc.level == null || server == null) {
            return;
        }
        timer++;
        switch (stage) {
            case 1 -> {
                if (timer > 60) {
                    server.execute(() -> setup(server));
                    next();
                }
            }
            case 2 -> {
                if (timer > 50 && mc.screen instanceof AbstractContainerScreen<?>) {
                    shot(mc, "1_gui.png");
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) mc.screen;
                    moveMouse(mc, screen.getGuiLeft() + 8 + 8, screen.getGuiTop() + 32 + 8);
                    next();
                } else if (timer > 400) {
                    LinkedCrafting.LOGGER.error("[uitest] screen did not open");
                    mc.stop();
                }
            }
            case 3 -> {
                if (timer > 15) {
                    shot(mc, "2_tooltip.png");
                    AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) mc.screen;
                    if (screen != null) {
                        // click the search field, then type
                        screen.mouseClicked(screen.getGuiLeft() + 30, screen.getGuiTop() + 21, 0);
                        for (char c : "lingot".toCharArray()) {
                            screen.charTyped(c, 0);
                        }
                        moveMouse(mc, screen.getGuiLeft() + 160, screen.getGuiTop() + 4);
                    }
                    next();
                }
            }
            case 4 -> {
                if (timer > 15) {
                    shot(mc, "3_search.png");
                    mc.player.closeContainer();
                    server.execute(() -> placeCamera(server));
                    mc.options.hideGui = true;
                    next();
                }
            }
            case 5 -> {
                if (timer > 60) {
                    shot(mc, "4_world.png");
                    next();
                }
            }
            case 6 -> {
                if (timer > 10) {
                    LinkedCrafting.LOGGER.info("[uitest] done");
                    mc.stop();
                }
            }
            default -> {
            }
        }
    }

    private static void next() {
        stage++;
        timer = 0;
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "linkedcrafting_" + name, mc.getMainRenderTarget(),
                msg -> LinkedCrafting.LOGGER.info("[uitest] {}", msg.getString()));
    }

    private static void moveMouse(Minecraft mc, double guiX, double guiY) {
        Window window = mc.getWindow();
        double scale = window.getGuiScale();
        GLFW.glfwSetCursorPos(window.getWindow(), guiX * scale, guiY * scale);
        try {
            // Xvfb does not always echo the cursor move back: feed the mouse handler directly (dev names).
            java.lang.reflect.Method onMove = mc.mouseHandler.getClass().getDeclaredMethod("onMove", long.class, double.class, double.class);
            onMove.setAccessible(true);
            onMove.invoke(mc.mouseHandler, window.getWindow(), guiX * scale, guiY * scale);
        } catch (ReflectiveOperationException e) {
            LinkedCrafting.LOGGER.warn("[uitest] could not move the mouse", e);
        }
    }

    private static void setup(MinecraftServer server) {
        ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = sp.serverLevel();
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);

        BlockPos p = sp.blockPosition();
        tablePos = p.offset(0, 0, -3);
        BlockState table = ModRegistry.LINKED_CRAFTING_TABLE.get().defaultBlockState().setValue(LinkedCraftingTableBlock.FACING, Direction.SOUTH);
        level.setBlockAndUpdate(tablePos, table);

        // west: double chest (facing south)
        BlockPos w1 = tablePos.west();
        BlockPos w2 = tablePos.west(2);
        level.setBlockAndUpdate(w2, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        level.setBlockAndUpdate(w1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        // east: chest, barrel chained behind it, chest on top of the first one
        BlockPos e1 = tablePos.east();
        level.setBlockAndUpdate(e1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(e1.east(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(e1.above(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));

        fill(level, w2, Items.COBBLESTONE, 27);
        fill(level, w1, new Item[]{Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.OAK_LOG, Items.STICK, Items.TORCH,
                Items.GLASS, Items.STONE, Items.ANDESITE, Items.GRANITE, Items.DIORITE, Items.DIRT, Items.SAND, Items.GRAVEL});
        fill(level, e1, new Item[]{Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.DIAMOND, Items.EMERALD, Items.REDSTONE,
                Items.LAPIS_LAZULI, Items.COAL, Items.QUARTZ, Items.AMETHYST_SHARD, Items.NETHERITE_SCRAP, Items.IRON_NUGGET, Items.GOLD_NUGGET});
        fill(level, e1.above(), new Item[]{Items.STRING, Items.LEATHER, Items.FEATHER, Items.FLINT, Items.BONE, Items.GUNPOWDER,
                Items.SLIME_BALL, Items.ENDER_PEARL, Items.BLAZE_ROD, Items.PAPER, Items.BOOK, Items.WHEAT, Items.SUGAR_CANE});
        if (level.getBlockEntity(e1.east()) instanceof Container barrel) {
            barrel.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
            ItemStack worn = new ItemStack(Items.IRON_SWORD);
            worn.setDamageValue(180);
            barrel.setItem(1, worn);
            barrel.setItem(2, new ItemStack(Items.BUCKET, 3));
            barrel.setItem(3, new ItemStack(Items.REDSTONE, 64));
        }

        NetworkHooks.openScreen(sp, table.getMenuProvider(level, tablePos), tablePos);
        if (sp.containerMenu instanceof LinkedCraftingMenu menu) {
            // piston recipe, like the JEI '+' button would send it
            List<List<ItemStack>> options = new ArrayList<>();
            Item[] recipe = {Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.COBBLESTONE, Items.IRON_INGOT, Items.COBBLESTONE,
                    Items.COBBLESTONE, Items.REDSTONE, Items.COBBLESTONE};
            for (Item item : recipe) {
                options.add(List.of(new ItemStack(item)));
            }
            menu.fillGrid(sp, options, false);
        }
    }

    private static void fill(ServerLevel level, BlockPos pos, Item item, int stacks) {
        if (level.getBlockEntity(pos) instanceof Container c) {
            for (int i = 0; i < Math.min(stacks, c.getContainerSize()); i++) {
                c.setItem(i, new ItemStack(item, 64));
            }
        }
    }

    private static void fill(ServerLevel level, BlockPos pos, Item[] items) {
        if (level.getBlockEntity(pos) instanceof Container c) {
            for (int i = 0; i < items.length && i < c.getContainerSize(); i++) {
                c.setItem(i, new ItemStack(items[i], 16 + (i * 7) % 49));
            }
        }
    }

    private static void placeCamera(MinecraftServer server) {
        ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = sp.serverLevel();
        // stand south-east of the setup, a bit above, looking at the table
        double x = tablePos.getX() + 3.2;
        double y = tablePos.getY() + 1.2;
        double z = tablePos.getZ() + 3.6;
        sp.teleportTo(level, x, y, z, 138f, 28f);
    }
}
