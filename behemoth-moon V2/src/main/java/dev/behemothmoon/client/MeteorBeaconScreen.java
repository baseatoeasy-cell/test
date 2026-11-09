package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.network.BeaconInfo;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/** The Meteor Beacon's menu: pyramid, power, range, fire rate, damage, materials, and an on/off switch. */
public class MeteorBeaconScreen extends Screen {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/gui/meteor_beacon.png");
    private static final int W = 232;
    private static final int H = 200;

    private static final int TITLE = 0xFFE7B0;
    private static final int LABEL = 0xB99BDB;
    private static final int VALUE = 0xF4ECFF;
    private static final int MUTED = 0x8E7AA8;
    private static final int ACTIVE = 0xE070FF;
    private static final int OFF = 0x9A9A9A;
    private static final int WARN = 0xFF7A8A;

    private BeaconInfo info;
    private int left;
    private int top;

    public MeteorBeaconScreen(BeaconInfo info) {
        super(Component.translatable("block.behemothmoon.meteor_beacon"));
        this.info = info;
    }

    /** Opens the menu, or refreshes it if it is already open on this beacon. */
    public static void open(BeaconInfo info) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MeteorBeaconScreen screen && screen.info.pos().equals(info.pos())) {
            screen.info = info;
            screen.clearWidgets();
            screen.init();
            return;
        }
        mc.setScreen(new MeteorBeaconScreen(info));
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("behemothmoon.beacon.menu." + key, args);
    }

    private static String num(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        boolean canRun = info.layers() > 0;
        addRenderableWidget(new ToggleButton(left + W / 2 - 104, top + H - 26, 100, 18,
                info.enabled() ? t("disable") : t("enable"), info.enabled(), canRun, false));
        addRenderableWidget(new ToggleButton(left + W / 2 + 4, top + H - 26, 100, 18,
                info.silent() ? t("sound_on") : t("sound_off"), !info.silent(), true, true));
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(Vec3.atCenterOf(info.pos())) > 8.5 * 8.5) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.blit(TEXTURE, left, top, 0, 0, W, H, 256, 256);

        // ---- header
        ItemStack icon = new ItemStack(ModItems.METEOR_BEACON.get());
        g.renderItem(icon, left + 10, top + 7);
        g.renderItem(icon, left + W - 26, top + 7);
        g.drawCenteredString(font, title, left + W / 2, top + 9, TITLE);
        Component status;
        int statusColor;
        if (info.layers() <= 0) {
            status = t("status.no_pyramid");
            statusColor = WARN;
        } else if (!info.enabled()) {
            status = t("status.disabled");
            statusColor = OFF;
        } else {
            status = t("status.active");
            statusColor = ACTIVE;
        }
        g.drawCenteredString(font, Component.literal("● ").append(status), left + W / 2, top + 22, statusColor);

        // ---- pyramid diagram (left)
        int px = left + 14;
        int py = top + 40;
        renderPyramid(g, px, py);
        g.drawCenteredString(font, t("layers", info.layers()), px + 40, py + 66, VALUE);
        if (info.layers() < 4) {
            int side = 2 * (info.layers() + 1) + 1;
            drawCenteredSmall(g, t("next_layer", side * side, side, side), px + 40, py + 78, MUTED);
        } else {
            drawCenteredSmall(g, t("full"), px + 40, py + 78, TITLE);
        }

        // ---- stats (right)
        int sx = left + 102;
        int sy = top + 40;
        boolean on = info.layers() > 0;
        g.drawString(font, t("power"), sx, sy, LABEL, false);
        g.drawString(font, on ? "×" + num(info.power(), 2) : "-", sx + 118 - font.width(on ? "×" + num(info.power(), 2) : "-"), sy, VALUE, false);
        renderGauge(g, sx, sy + 10, 118, on ? info.power() / 4.0 : 0.0);
        line(g, sx, sy + 20, t("range"), on ? t("range_value", info.range()) : Component.literal("-"));
        line(g, sx, sy + 32, t("rate"), on ? t("rate_value", num(info.intervalTicks() / 20.0, 1)) : Component.literal("-"));
        line(g, sx, sy + 44, t("damage"), Component.literal(on ? num(info.damage(), 1) + " ♥" : "-"));
        line(g, sx, sy + 56, t("shots"), Component.literal(on ? String.valueOf(info.shots()) : "-"));
        if (on && info.shots() < 2) {
            drawSmall(g, t("shots_hint"), sx, sy + 67, MUTED);
        }

        // ---- materials
        int my = top + 128;
        g.drawString(font, t("materials"), left + 14, my, LABEL, false);
        Component hovered = null;
        if (info.materials().isEmpty()) {
            g.drawString(font, "-", left + 14, my + 14, MUTED, false);
        }
        for (int i = 0; i < info.materials().size(); i++) {
            BeaconInfo.Material m = info.materials().get(i);
            Block block = ForgeRegistries.BLOCKS.getValue(m.block());
            Item item = block == null ? Items.BARRIER : block.asItem();
            ItemStack stack = new ItemStack(item == Items.AIR ? Items.BARRIER : item);
            int ix = left + 14 + i * 34;
            int iy = my + 11;
            g.renderItem(stack, ix, iy);
            g.drawString(font, "×" + m.count(), ix + 17, iy + 5, VALUE, false);
            if (mouseX >= ix && mouseX < ix + 32 && mouseY >= iy && mouseY < iy + 16) {
                hovered = stack.getHoverName().copy().append(Component.literal("  ")).append(t("material_value", num(m.value(), 2)));
            }
        }
        if (info.roofed() && on) {
            drawCenteredSmall(g, t("roofed"), left + W / 2, top + H - 40, WARN);
        } else {
            drawCenteredSmall(g, t("tip"), left + W / 2, top + H - 40, MUTED);
        }

        super.render(g, mouseX, mouseY, partialTick);
        if (hovered != null) {
            g.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private void line(GuiGraphics g, int x, int y, Component label, Component value) {
        g.drawString(font, label, x, y, LABEL, false);
        g.drawString(font, value, x + 118 - font.width(value), y, VALUE, false);
    }

    /** Text at 75% size, for hints. */
    private void drawSmall(GuiGraphics g, Component text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawCenteredSmall(GuiGraphics g, Component text, int centerX, int y, int color) {
        drawSmall(g, text, Math.round(centerX - font.width(text) * 0.375F), y, color);
    }

    /** Four stacked layers, bottom widest; built layers glow violet. */
    private void renderPyramid(GuiGraphics g, int x, int y) {
        int center = x + 40;
        g.renderItem(new ItemStack(ModItems.METEOR_BEACON.get()), center - 8, y);
        for (int layer = 1; layer <= 4; layer++) {
            int half = 6 + layer * 8;
            int y0 = y + 6 + layer * 12;
            boolean built = layer <= info.layers();
            int border = built ? 0xFFE59CFF : 0xFF4A3A63;
            g.fill(center - half - 1, y0 - 1, center + half + 1, y0 + 10, border);
            if (built) {
                g.fillGradient(center - half, y0, center + half, y0 + 9, 0xFFB64BE0, 0xFF5E1C86);
                g.fill(center - half, y0, center + half, y0 + 1, 0x66FFFFFF);
            } else {
                g.fill(center - half, y0, center + half, y0 + 9, 0xFF1B1228);
            }
        }
        if (info.layers() > 0 && info.enabled()) {
            // a little beam above the beacon icon
            float pulse = 0.6F + 0.4F * Mth.sin((Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime()) * 0.15F);
            int alpha = (int) (pulse * 200) << 24;
            g.fill(center - 1, y - 8, center + 1, y + 1, alpha | 0xF0A0FF);
        }
    }

    private void renderGauge(GuiGraphics g, int x, int y, int width, double fraction) {
        g.fill(x, y, x + width, y + 5, 0xFF1B1228);
        int filled = (int) Math.round(width * Mth.clamp(fraction, 0.0, 1.0));
        if (filled > 0) {
            g.fillGradient(x, y, x + filled, y + 5, 0xFFF0A0FF, 0xFF8A2BC2);
        }
        for (int i = 1; i < 4; i++) {
            int tick = x + width * i / 4;
            g.fill(tick, y, tick + 1, y + 5, 0x80000000);
        }
    }

    /** A violet on/off switch matching the panel. */
    private class ToggleButton extends AbstractButton {

        private final boolean on;
        private final boolean sound;

        ToggleButton(int x, int y, int width, int height, Component message, boolean on, boolean active, boolean sound) {
            super(x, y, width, height, message);
            this.on = on;
            this.active = active;
            this.sound = sound;
        }

        @Override
        public void onPress() {
            if (sound) {
                BMNetwork.toggleBeaconSound(info.pos());
            } else {
                BMNetwork.toggleBeacon(info.pos());
            }
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int border = !active ? 0xFF3A3047 : isHoveredOrFocused() ? 0xFFFFE7B0 : 0xFFB064E0;
            g.fill(x, y, x + width, y + height, border);
            int topColor = !active ? 0xFF241B30 : on ? 0xFF5A2A6E : 0xFF7E2FB0;
            int bottomColor = !active ? 0xFF1A1324 : on ? 0xFF2E1640 : 0xFF4A1870;
            g.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, topColor, bottomColor);
            int color = active ? 0xFFF4ECFF : 0xFF6E6280;
            g.drawCenteredString(font, getMessage(), x + width / 2, y + (height - 8) / 2, color);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
