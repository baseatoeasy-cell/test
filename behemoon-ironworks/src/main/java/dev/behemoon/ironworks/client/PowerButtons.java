package dev.behemoon.ironworks.client;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Net;
import dev.behemoon.ironworks.Tier;
import dev.behemoon.ironworks.chest.ChestPowers;
import dev.behemoon.ironworks.chest.RemoteChestMenu;
import dev.behemoon.ironworks.chest.TierChestBlock;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;

/** The switches of the magnet and of the refill, on the left of the chest's screen, below its upgrades. */
@Mod.EventBusSubscriber(modid = Ironworks.MODID, value = Dist.CLIENT)
public final class PowerButtons {

    private static final ResourceLocation CHEST = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final ResourceLocation ICONS = Ironworks.id("textures/gui/buttons.png");
    private static final String[] NAMES = {"magnet", "refill"};
    private static int menu = -1;
    private static int on;

    private PowerButtons() {
    }

    /** What the server says of the chest that is open. */
    public static void receive(int id, int switches) {
        menu = id;
        on = switches;
    }

    @Nullable
    private static Tier tier(AbstractContainerMenu menu) {
        return menu instanceof RemoteChestMenu remote ? remote.tier
                : menu instanceof StorageContainerMenu storage && storage.getStorageBlockEntity().getBlockState().getBlock() instanceof TierChestBlock block ? block.tier() : null;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof StorageScreenBase<?> screen)) {
            return;
        }
        Tier tier = tier(screen.getMenu());
        if (tier == null) {
            return;
        }
        int y = screen.getGuiTop() + screen.getUpgradeHeight() + 3;
        Rect2i sort = screen.getSortButtonsRectangle().orElse(null);
        if (sort != null && sort.getX() < screen.getGuiLeft() && sort.getY() < y + 20) { // the sorting buttons were put there in the settings
            y = sort.getY() + sort.getHeight() + 3;
        }
        for (int power = 0; power < ChestPowers.COUNT; power++) {
            if (ChestPowers.has(tier, power)) {
                event.addListener(new PowerButton(screen.getGuiLeft() - 21, y, power, screen.getMenu().containerId));
                y += 21;
            }
        }
    }

    /** JEI must leave them their place. */
    public static List<Rect2i> places(StorageScreenBase<?> screen) {
        List<Rect2i> places = new ArrayList<>();
        for (GuiEventListener widget : screen.children()) {
            if (widget instanceof PowerButton button) {
                places.add(new Rect2i(button.getX(), button.getY(), button.getWidth(), button.getHeight()));
            }
        }
        return places;
    }

    public static final class PowerButton extends AbstractButton {

        private final int power;
        private final int container;
        private Boolean shown;

        private PowerButton(int x, int y, int power, int container) {
            super(x, y, 20, 20, Component.translatable("gui.behemoon_ironworks." + NAMES[power]));
            this.power = power;
            this.container = container;
        }

        public boolean isOn() {
            return menu != container || (on >> power & 1) != 0;
        }

        @Override
        public void onPress() {
            Net.press(container, power);
            setFocused(false);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (shown == null || shown != isOn()) {
                shown = isOn();
                Component title = Component.empty().append(getMessage()).append(": ").append(Component.translatable("gui.behemoon_ironworks." + (shown ? "on" : "off")).withStyle(shown ? ChatFormatting.GREEN : ChatFormatting.RED));
                setTooltip(Tooltip.create(Component.empty().append(title).append("\n").append(Component.translatable("gui.behemoon_ironworks." + NAMES[power] + ".tip").withStyle(ChatFormatting.GRAY))));
            }
            panel(graphics, getX(), getY(), width, height);
            graphics.blit(ICONS, getX() + 2, getY() + 2, power * 16, shown ? 0 : 16, 16, 16, 48, 32);
            if (isHovered()) {
                graphics.fill(getX() + 3, getY() + 3, getX() + width - 3, getY() + height - 3, 0x40FFFFFF);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** The background of the game's chest screen, at any size: its corners, its sides and its middle. */
    private static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        int c = 4;
        graphics.blit(CHEST, x, y, 0, 0, c, c);
        graphics.blit(CHEST, x + width - c, y, 176 - c, 0, c, c);
        graphics.blit(CHEST, x, y + height - c, 0, 222 - c, c, c);
        graphics.blit(CHEST, x + width - c, y + height - c, 176 - c, 222 - c, c, c);
        graphics.blit(CHEST, x + c, y, width - 2 * c, c, c, 0, 1, c, 256, 256);
        graphics.blit(CHEST, x + c, y + height - c, width - 2 * c, c, c, 222 - c, 1, c, 256, 256);
        graphics.blit(CHEST, x, y + c, c, height - 2 * c, 0, c, c, 1, 256, 256);
        graphics.blit(CHEST, x + width - c, y + c, c, height - 2 * c, 176 - c, c, c, 1, 256, 256);
        graphics.blit(CHEST, x + c, y + c, width - 2 * c, height - 2 * c, c, c, 1, 1, 256, 256);
    }
}
