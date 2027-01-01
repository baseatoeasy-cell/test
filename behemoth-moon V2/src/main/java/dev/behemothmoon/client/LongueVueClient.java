package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.51.0 - looking through the great spyglass of the Vigies: until one steps away, sneaks or clicks again. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class LongueVueClient {
    private static final ResourceLocation RONDE = new ResourceLocation("textures/misc/spyglass_scope.png");
    private static BlockPos ou;
    private static Vec3 pied;
    private static int depuis;
    private static float vue;

    private LongueVueClient() {
    }

    public static void regarder(BlockPos p, Direction vers) {
        var j = Minecraft.getInstance().player;
        if (j == null) {
            return;
        }
        if (ou != null) {
            finir();
            return;
        }
        ou = p;
        pied = j.position();
        depuis = j.tickCount;
        vue = 1;
        j.setYRot(vers.toYRot());
        j.setXRot(4);
        j.playSound(SoundEvents.SPYGLASS_USE, 1, 1);
    }

    private static void finir() {
        ou = null;
        var j = Minecraft.getInstance().player;
        if (j != null) {
            j.playSound(SoundEvents.SPYGLASS_STOP_USING, 1, 1);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance();
        if (e.phase == TickEvent.Phase.END && ou != null) {
            vue += (0.1F - vue) * 0.6F;
            if (mc.player == null || mc.level == null || mc.player.isShiftKeyDown() || mc.player.position().distanceToSqr(pied) > 0.5 || !mc.options.getCameraType().isFirstPerson()
                    || !(mc.level.getBlockState(ou).getBlock() instanceof dev.behemothmoon.batir.Objets.LongueVue)) {
                finir();
            }
        }
    }

    @SubscribeEvent
    public static void clic(InputEvent.InteractionKeyMappingTriggered e) {
        var j = Minecraft.getInstance().player;
        if (ou != null && j != null && j.tickCount > depuis + 4) {
            finir();
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void champ(ViewportEvent.ComputeFov e) {
        if (ou != null && e.usedConfiguredFov()) {
            e.setFOV(e.getFOV() * vue);
        }
    }

    @SubscribeEvent
    public static void main(RenderHandEvent e) {
        if (ou != null) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void cadre(RenderGuiEvent.Pre e) {
        if (ou == null || Minecraft.getInstance().screen != null) {
            return;
        }
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth(), h = e.getWindow().getGuiScaledHeight(), c = (int) (Math.min(w, h) * 1.1F), x = (w - c) / 2, y = (h - c) / 2;
        RenderSystem.enableBlend();
        g.blit(RONDE, x, y, -90, 0, 0, c, c, c, c);
        RenderSystem.disableBlend();
        g.fill(0, y + c, w, h, -90, 0xFF000000);
        g.fill(0, 0, w, y, -90, 0xFF000000);
        g.fill(0, y, x, y + c, -90, 0xFF000000);
        g.fill(x + c, y, w, y + c, -90, 0xFF000000);
    }
}
