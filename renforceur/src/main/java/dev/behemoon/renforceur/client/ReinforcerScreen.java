package dev.behemoon.renforceur.client;

import dev.behemoon.renforceur.Reinforcement;
import dev.behemoon.renforceur.ReinforcerMenu;
import dev.behemoon.renforceur.Renforceur;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ReinforcerScreen extends AbstractContainerScreen<ReinforcerMenu> {
    private static final ResourceLocation BG = new ResourceLocation(Renforceur.MODID, "textures/gui/reinforcer.png");
    private Button button;

    public ReinforcerScreen(ReinforcerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        button = addRenderableWidget(Button.builder(Component.translatable("gui.renforceur.button"),
                        b -> {
                            if (minecraft != null && minecraft.gameMode != null) {
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                            }
                        })
                .bounds(leftPos + 104, topPos + 33, 64, 20)
                .build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        button.active = menu.getSlot(ReinforcerMenu.TARGET).hasItem();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        Reinforcement.Cost c = menu.cost();
        ghost(g, c.first(), c.firstCount(), ReinforcerMenu.FIRST, 62);
        ghost(g, c.second(), c.secondCount(), ReinforcerMenu.SECOND, 80);
    }

    /** Shows the required ingredient, greyed out, in an empty cost slot. */
    private void ghost(GuiGraphics g, Item item, int count, int slot, int x) {
        if (count <= 0 || menu.getSlot(slot).hasItem()) return;
        ItemStack stack = new ItemStack(item, count);
        int px = leftPos + x, py = topPos + 35;
        g.renderFakeItem(stack, px, py);
        g.renderItemDecorations(font, stack, px, py);
        g.fill(RenderType.guiGhostRecipeOverlay(), px, py, px + 16, py + 16, 0x808B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        if (minecraft == null || minecraft.player == null) return;
        Reinforcement.Status status = menu.status(minecraft.player);
        int color = switch (status) {
            case READY -> 0x2E7D32;
            case EMPTY -> 0x404040;
            default -> 0xB71C1C;
        };
        ItemStack target = menu.getSlot(ReinforcerMenu.TARGET).getItem();
        Component text = status == Reinforcement.Status.READY && Reinforcement.isBehemoth(target)
                ? Component.translatable("gui.renforceur.status.ready_behemoon", (int) Math.round(Reinforcement.factor(target) * 100 - 100))
                : Component.translatable(status.key());
        g.drawString(font, text, (imageWidth - font.width(text)) / 2, 20, color, false);

        Reinforcement.Cost c = menu.cost();
        if (c.levels() > 0) {
            boolean enough = minecraft.player.getAbilities().instabuild || minecraft.player.experienceLevel >= c.levels();
            Component levels = Component.translatable("gui.renforceur.levels", c.levels());
            g.drawString(font, levels, 136 - font.width(levels) / 2, 58, enough ? 0x80FF20 : 0xFF6060, true);
        }
    }
}
