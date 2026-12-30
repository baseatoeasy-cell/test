package dev.sentinelles.client;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.config.SConfig;
import dev.sentinelles.item.UpgradeItem;
import dev.sentinelles.menu.TurretMenu;
import dev.sentinelles.turret.RedstoneMode;
import dev.sentinelles.turret.TargetPriority;
import dev.sentinelles.turret.TurretBlockEntity;
import dev.sentinelles.turret.TurretType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The turret menu. All numbers come from the server (menu data + synced server config). */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {

    private static final ResourceLocation TEXTURE = Sentinelles.id("textures/gui/turret.png");
    private static final int PANEL = 0xFFC6C6C6;
    private static final int BAR_BACK = 0xFF2B2B2B;

    private final List<Button> buttons = new ArrayList<>();

    public TurretScreen(TurretMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 224;
        this.inventoryLabelY = 10_000; // hidden: the owner line takes its place
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        boolean support = menu.type().isSupport();
        String[] tips = support
                ? new String[]{"gui.sentinelles.tip.hostile_support", "gui.sentinelles.tip.heal_passive",
                "gui.sentinelles.tip.heal_players", "gui.sentinelles.tip.priority_support", "gui.sentinelles.tip.redstone"}
                : new String[]{"gui.sentinelles.tip.hostile", "gui.sentinelles.tip.passive", "gui.sentinelles.tip.players",
                "gui.sentinelles.tip.priority", "gui.sentinelles.tip.redstone"};
        for (int i = 0; i < 5; i++) {
            final int id = i;
            Button button = Button.builder(Component.empty(), b -> press(id))
                    .bounds(leftPos + 92, topPos + 16 + i * 14, 78, 13)
                    .tooltip(Tooltip.create(Component.translatable(tips[i])))
                    .build();
            buttons.add(addRenderableWidget(button));
        }
        refreshButtons();
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    private void refreshButtons() {
        if (buttons.size() < 5) {
            return;
        }
        int flags = menu.data(TurretBlockEntity.DATA_FLAGS);
        boolean hostile = (flags & 1) != 0;
        boolean passive = (flags & 2) != 0;
        boolean players = (flags & 4) != 0;
        boolean playersAllowed = (flags & 8) != 0;
        boolean support = menu.type().isSupport();

        if (support) {
            buttons.get(0).setMessage(Component.translatable("gui.sentinelles.hostile_never").withStyle(ChatFormatting.DARK_GRAY));
            buttons.get(0).active = false;
            buttons.get(1).setMessage(toggle("gui.sentinelles.heal_passive", passive));
            buttons.get(2).setMessage(toggle("gui.sentinelles.heal_players", players));
            buttons.get(3).setMessage(Component.translatable("gui.sentinelles.priority_support").withStyle(ChatFormatting.DARK_GRAY));
            buttons.get(3).active = false;
        } else {
            buttons.get(0).setMessage(toggle("gui.sentinelles.hostile", hostile));
            buttons.get(1).setMessage(toggle("gui.sentinelles.passive", passive));
            if (playersAllowed) {
                buttons.get(2).setMessage(toggle("gui.sentinelles.players", players));
                buttons.get(2).active = true;
            } else {
                buttons.get(2).setMessage(Component.translatable("gui.sentinelles.players_forbidden").withStyle(ChatFormatting.DARK_GRAY));
                buttons.get(2).active = false;
            }
            TargetPriority priority = TargetPriority.byIndex(menu.data(TurretBlockEntity.DATA_PRIORITY));
            buttons.get(3).setMessage(Component.translatable("gui.sentinelles.priority",
                    Component.translatable("gui.sentinelles.priority." + priority.name().toLowerCase(Locale.ROOT))));
        }
        RedstoneMode redstone = RedstoneMode.byIndex(menu.data(TurretBlockEntity.DATA_REDSTONE));
        buttons.get(4).setMessage(Component.translatable("gui.sentinelles.redstone",
                Component.translatable("gui.sentinelles.redstone." + redstone.name().toLowerCase(Locale.ROOT))));
    }

    private static Component toggle(String key, boolean on) {
        MutableComponent mark = on
                ? Component.literal("✔").withStyle(ChatFormatting.GREEN)
                : Component.literal("✘").withStyle(ChatFormatting.RED);
        return Component.translatable(key).append(" ").append(mark);
    }

    // =================================================================== drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderBarTooltips(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        TurretType type = menu.type();

        if (type.usesEnergy()) {
            // no ammo slots: an energy gauge instead
            graphics.fill(x + 7, y + 17, x + 81, y + 37, PANEL);
            int permille = menu.data(TurretBlockEntity.DATA_ENERGY_PERMILLE);
            graphics.fill(x + 8, y + 19, x + 80, y + 35, BAR_BACK);
            int width = (int) (70 * permille / 1000.0);
            graphics.fill(x + 9, y + 20, x + 9 + width, y + 34, 0xFFD83A3A);
            graphics.fill(x + 9, y + 20, x + 9 + width, y + 22, 0xFFFF7A6A);
        }
        if (type.needsFuel()) {
            // flame gauge next to the two fuel slots
            int permille = menu.data(TurretBlockEntity.DATA_BURN_PERMILLE);
            graphics.fill(x + 48, y + 63, x + 62, y + 79, BAR_BACK);
            int height = (int) Math.ceil(14 * permille / 1000.0);
            if (height > 0) {
                graphics.fill(x + 49, y + 78 - height, x + 61, y + 78, 0xFFFF8A1F);
                graphics.fill(x + 52, y + 78 - Math.max(1, height * 2 / 3), x + 58, y + 78, 0xFFFFE066);
            }
        } else {
            graphics.fill(x + 7, y + 61, x + 81, y + 81, PANEL);
            if (type.needsPower() && !type.usesEnergy()) {
                // ammo + power (aquatic): the energy gauge takes the fuel row
                int permille = menu.data(TurretBlockEntity.DATA_ENERGY_PERMILLE);
                graphics.fill(x + 8, y + 63, x + 80, y + 79, BAR_BACK);
                int width = (int) (70 * permille / 1000.0);
                graphics.fill(x + 9, y + 64, x + 9 + width, y + 78, 0xFFD83A3A);
                graphics.fill(x + 9, y + 64, x + 9 + width, y + 66, 0xFFFF7A6A);
            }
        }
        if (type.focuses()) {
            int focus = menu.data(TurretBlockEntity.DATA_HEAT);
            graphics.fill(x + 8, y + 64, x + 80, y + 78, BAR_BACK);
            int width = (int) (70 * Math.min(focus, 100) / 100.0);
            graphics.fill(x + 9, y + 65, x + 9 + width, y + 77, 0xFFE0A030);
            graphics.fill(x + 9, y + 65, x + 9 + width, y + 68, 0xFFFFE9A8);
        }
        if (type.usesHeat()) {
            int heat = menu.data(TurretBlockEntity.DATA_HEAT);
            graphics.fill(x + 8, y + 83, x + 80, y + 89, BAR_BACK);
            int width = (int) (70 * Math.min(heat, TurretBlockEntity.MAX_HEAT) / (double) TurretBlockEntity.MAX_HEAT);
            int color = heat >= 80 ? 0xFFFF3B1F : heat >= 50 ? 0xFFFF9A1F : 0xFFFFD34D;
            graphics.fill(x + 9, y + 84, x + 9 + width, y + 88, color);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x404040, false);
        TurretType type = menu.type();

        if (type.needsPower()) {
            int k = menu.data(TurretBlockEntity.DATA_ENERGY_K);
            Component text = Component.literal(type.energyCapacity() >= 1_000_000 ? String.format(java.util.Locale.ROOT, "%.2fM / %dM FE", k / 1000.0, type.energyCapacity() / 1_000_000)
                    : k + "k / " + (type.energyCapacity() / 1000) + "k FE");
            int textY = type.usesEnergy() ? 23 : 67;
            graphics.drawString(font, text, 44 - font.width(text) / 2, textY, 0xFFFFFF, true);
        }
        if (type.focuses()) {
            Component text = Component.translatable("gui.sentinelles.focus", String.format(Locale.ROOT, "%.1f",
                    1.0 + (TurretBlockEntity.FOCUS_POWER - 1.0) * menu.data(TurretBlockEntity.DATA_HEAT) / 100.0));
            graphics.drawString(font, text, 44 - font.width(text) / 2, 67, 0xFFFFFF, true);
        }
        int status = menu.data(TurretBlockEntity.DATA_STATUS);
        graphics.drawString(font, Component.translatable("gui.sentinelles.status." + status), 8, 96, statusColor(status), false);
        graphics.drawString(font, infoLine(type), 8, 106, 0x404040, false);
        graphics.drawString(font, statsLine(type), 8, 116, 0x404040, false);
        String owner = ownerName();
        if (!owner.isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.sentinelles.owner", owner), 8, 127, 0x606060, false);
        }
    }

    private Component infoLine(TurretType type) {
        return switch (type.resource()) {
            case ENERGY -> Component.translatable("gui.sentinelles.info.energy", SConfig.cost(type));
            case ARCANE -> Component.translatable("gui.sentinelles.info.arcane", menu.data(TurretBlockEntity.DATA_CHARGES),
                    menu.data(TurretBlockEntity.DATA_AMMO));
            default -> Component.translatable("gui.sentinelles.info.ammo." + type.resource().name().toLowerCase(Locale.ROOT),
                    menu.data(TurretBlockEntity.DATA_AMMO));
        };
    }

    private Component statsLine(TurretType type) {
        double range = SConfig.range(type) * (1.0 + 0.2 * menu.modules(UpgradeItem.Kind.RANGE));
        double damage = SConfig.damage(type) * (1.0 + 0.25 * menu.modules(UpgradeItem.Kind.DAMAGE));
        double seconds = Math.max(1, Math.round(SConfig.cooldown(type) * Math.pow(0.8, menu.modules(UpgradeItem.Kind.SPEED)))) / 20.0;
        String key = type.isSupport() ? "gui.sentinelles.stats_support" : "gui.sentinelles.stats";
        return Component.translatable(key, fmt(range), fmt(damage), fmt(seconds));
    }

    private String ownerName() {
        ClientLevel level = minecraft == null ? null : minecraft.level;
        if (level != null && level.getBlockEntity(menu.pos()) instanceof TurretBlockEntity turret) {
            return turret.ownerName();
        }
        return "";
    }

    private static int statusColor(int status) {
        return switch (status) {
            case TurretBlockEntity.STATUS_ACTIVE, TurretBlockEntity.STATUS_CHARGING -> 0x1F7A1F;
            case TurretBlockEntity.STATUS_IDLE -> 0x404040;
            case TurretBlockEntity.STATUS_OVERHEATED -> 0xC05000;
            default -> 0xB02020;
        };
    }

    private static String fmt(double value) {
        if (Math.abs(value - Math.round(value)) < 0.05) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private void renderBarTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        int rx = mouseX - leftPos;
        int ry = mouseY - topPos;
        TurretType type = menu.type();
        if (type.needsPower() && rx >= 8 && rx < 80
                && (type.usesEnergy() ? ry >= 19 && ry < 35 : ry >= 63 && ry < 79)) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.energy"), mouseX, mouseY);
        } else if (type.needsFuel() && rx >= 48 && rx < 62 && ry >= 63 && ry < 79) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.burn",
                    menu.data(TurretBlockEntity.DATA_BURN_PERMILLE) / 10, menu.data(TurretBlockEntity.DATA_FUEL)), mouseX, mouseY);
        } else if (type.needsFuel() && rx >= 8 && rx < 44 && ry >= 62 && ry < 80 && isEmptyHover()) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.fuel"), mouseX, mouseY);
        } else if (type.focuses() && rx >= 8 && rx < 80 && ry >= 64 && ry < 78) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.focus"), mouseX, mouseY);
        } else if (type.usesHeat() && rx >= 8 && rx < 80 && ry >= 83 && ry < 89) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.heat",
                    menu.data(TurretBlockEntity.DATA_HEAT)), mouseX, mouseY);
        } else if (rx >= 8 && rx < 80 && ry >= 18 && ry < 36 && type.usesItems() && isEmptyHover()) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.ammo." + type.resource().name()
                    .toLowerCase(Locale.ROOT)), mouseX, mouseY);
        } else if (rx >= 8 && rx < 80 && ry >= 40 && ry < 58 && isEmptyHover()) {
            graphics.renderTooltip(font, Component.translatable("gui.sentinelles.tip.modules"), mouseX, mouseY);
        }
    }

    private boolean isEmptyHover() {
        return hoveredSlot == null || !hoveredSlot.hasItem();
    }
}
