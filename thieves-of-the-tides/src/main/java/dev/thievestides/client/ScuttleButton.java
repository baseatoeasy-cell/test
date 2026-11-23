package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.net.TidesNetwork;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * "Scuttle the ship" in the inventory of a captain whose ship is near (or who is aboard her). Two clicks: the first
 * arms it (red, for 5 seconds), the second sends her to the bottom.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ScuttleButton {
    private static final int WIDTH = 120;
    private static Button button;
    private static long armedUntil;

    private ScuttleButton() {}

    /** Client: his ship, aboard or within 64 blocks. */
    static ShipEntity captainsShip(Player player) {
        if (player.getVehicle() instanceof ShipEntity s && s.isCaptain(player)) return s;
        ShipEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (ShipEntity s : player.level().getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(64), s -> s.isCaptain(player) && s.sinkingTicks() == 0)) {
            double d = s.distanceToSqr(player);
            if (d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        button = null;
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || captainsShip(mc.player) == null) return;
        armedUntil = 0;
        button = Button.builder(label(false), b -> press(screen))
                .bounds(screen.getGuiLeft() + (176 - WIDTH) / 2, screen.getGuiTop() - 24, WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.thieves_tides.scuttle.tooltip")))
                .build();
        event.addListener(button);
    }

    private static Component label(boolean armed) {
        return armed ? Component.translatable("gui.thieves_tides.scuttle.confirm").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                : Component.translatable("gui.thieves_tides.scuttle");
    }

    private static void press(InventoryScreen screen) {
        long now = System.currentTimeMillis();
        if (now > armedUntil) {
            armedUntil = now + 5000;
            button.setMessage(label(true));
            return;
        }
        armedUntil = 0;
        TidesNetwork.send(TidesNetwork.SHIP_SCUTTLE);
        screen.onClose();
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Pre event) {
        if (button == null || !(event.getScreen() instanceof InventoryScreen screen)) return;
        // the recipe book moves the inventory sideways; the ship may also have gone meanwhile
        button.setX(screen.getGuiLeft() + (176 - WIDTH) / 2);
        Minecraft mc = Minecraft.getInstance();
        button.visible = mc.player != null && captainsShip(mc.player) != null;
        if (armedUntil != 0 && System.currentTimeMillis() > armedUntil) {
            armedUntil = 0;
            button.setMessage(label(false));
        }
    }
}
