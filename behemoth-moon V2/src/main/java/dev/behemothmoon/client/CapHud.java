package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.val.Eclaireuse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.36.0 - the way lit by the Great Guardian: over the player's life, an arrow that turns with his eyes, how far it is, and
 * a word when it is above or below. Nothing in another world but the name of the place to go back to.
 */
public final class CapHud {
    private static final ResourceLocation ARROW = BehemothMoon.id("textures/gui/cap_ilun.png");
    private static Eclaireuse.Cap cap;
    private static float shown, spin;
    private static long last;

    private CapHud() {
    }

    public static void set(Eclaireuse.Cap c) {
        cap = c.kind() == 0 ? null : c;
    }

    /** (The CI reads it.) */
    public static Eclaireuse.Cap cap() {
        return cap;
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "cap_ilun", CapHud::draw);
        }
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
    public static final class Out {
        @SubscribeEvent
        public static void out(ClientPlayerNetworkEvent.LoggingOut e) {
            cap = null;
        }
    }

    private static void draw(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (cap == null || mc.player == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - last) / 1.0E9F);
        last = now;
        boolean here = mc.level.dimension().location().toString().equals(cap.world());
        double dx = cap.to().getX() + 0.5 - mc.player.getX(), dz = cap.to().getZ() + 0.5 - mc.player.getZ(), dy = cap.to().getY() - mc.player.getY();
        double far = Math.sqrt(dx * dx + dz * dz);
        Component where = Component.translatable("behemothmoon.cap." + cap.kind());
        String dist = !here ? "" : far < 6 ? "" : Math.round(far) + " m" + (Math.abs(dy) > 12 ? dy > 0 ? " ↑" : " ↓" : "");
        Component line = !here ? Component.translatable("behemothmoon.cap.monde") : where;
        // (over the hearts and the armour, whatever rows they take; at the same place in creative)
        int x = width / 2 - 91, y = height - Math.max(gui.leftHeight, 49) - 15;
        int w = 22 + mc.font.width(line) + (dist.isEmpty() ? 0 : 6 + mc.font.width(dist)) + 5;
        RenderSystem.enableBlend();
        g.fillGradient(x - 2, y - 2, x + w, y + 14, 0xB0082A2C, 0xB0041618);
        g.fill(x - 2, y - 2, x - 1, y + 14, 0xFFE3C46C);
        float want = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90 - mc.player.getViewYRot(partial);
        shown = Mth.rotLerp(1 - (float) Math.exp(-dt * 14), shown, want);
        spin += dt;
        g.pose().pushPose();
        g.pose().translate(x + 9, y + 6, 0);
        if (here && far < 6) {
            // there: the arrow points down and beats
            g.pose().translate(0, Math.sin(spin * 5) * 1.5, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(180));
        } else if (here) {
            g.pose().mulPose(Axis.ZP.rotationDegrees(shown));
        }
        float k = 1 + 0.05F * (float) Math.sin(spin * 3);
        g.pose().scale(k, k, 1);
        g.blit(ARROW, -8, -8, 16, 16, 0, 0, 32, 32, 32, 32);
        g.pose().popPose();
        g.drawString(mc.font, line, x + 21, y + 2, 0xFFBFF3E6, true);
        if (!dist.isEmpty()) {
            g.drawString(mc.font, dist, x + 27 + mc.font.width(line), y + 2, 0xFFF1D58A, true);
        }
        RenderSystem.disableBlend();
        gui.leftHeight += 17;
    }
}
