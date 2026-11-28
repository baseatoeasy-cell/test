package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The name of each land of Behemoon as you enter it (v2.11.2, asked by Alexandre): its name in the mod's lettering
 * (textures/gui/lands/&lt;land&gt;_en|fr.png, tools/make_behemoon_title.py), in the land's colours, and a line under it.
 * Shown once you have stayed two seconds in a new land, never during the film of the arrival, and not again for the
 * same land before you have been in another one.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class LandTitle {

    private static final String[] LANDS = {"selenian_vale", "regolith_seas", "scarlet_wastes", "scarlet_sea"};
    @SuppressWarnings("unchecked")
    private static final ResourceKey<Biome>[] KEYS = new ResourceKey[]{Behemoon.SELENIAN_VALE, Behemoon.REGOLITH_SEAS,
            Behemoon.SCARLET_WASTES, Behemoon.SCARLET_SEA};
    private static final int[] SUB_COLOUR = {0xC9F7EF, 0xE4D4FF, 0xFFD2B8, 0xFFC4BC};
    private static final float IN = 1.0F, HOLD = 3.5F, OUT = 1.4F, SETTLE = 2.0F;

    private static int candidate = -1, lastShown = -1, shown = -1;
    private static long candidateSince, start = -1L;

    private LandTitle() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.level.dimension().equals(Behemoon.LEVEL)) {
            candidate = -1;
            lastShown = -1;
            return;
        }
        if (BehemoonArrival.active()) {
            candidateSince = System.currentTimeMillis(); // after the film, not over it
            return;
        }
        Holder<Biome> biome = mc.level.getBiome(mc.player.blockPosition());
        int land = -1;
        for (int i = 0; i < KEYS.length; i++) {
            if (biome.is(KEYS[i])) {
                land = i;
            }
        }
        long now = System.currentTimeMillis();
        if (land != candidate) {
            candidate = land;
            candidateSince = now;
        } else if (land >= 0 && land != lastShown && now - candidateSince > SETTLE * 1000.0F) {
            lastShown = land;
            shown = land;
            start = now;
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (start < 0L || shown < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = (System.currentTimeMillis() - start) / 1000.0F;
        if (t > IN + HOLD + OUT || mc.player == null) {
            start = -1L;
            return;
        }
        float alpha = Mth.clamp(t < IN ? t / IN : t < IN + HOLD ? 1.0F : 1.0F - (t - IN - HOLD) / OUT, 0.0F, 1.0F);
        alpha = alpha * alpha * (3.0F - 2.0F * alpha);
        String lang = mc.options.languageCode == null ? "en_us" : mc.options.languageCode;
        ResourceLocation texture = BehemothMoon.id("textures/gui/lands/" + LANDS[shown] + (lang.startsWith("fr") ? "_fr" : "_en") + ".png");
        GuiGraphics g = event.getGuiGraphics();
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        int w = (int) Math.min(sw * 0.5F, 420.0F);
        int h = w * 160 / 1024;
        int x = (sw - w) / 2;
        int y = (int) (sh * 0.2F) - h / 2;
        mc.getTextureManager().getTexture(texture).setFilter(true, false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(texture, x, y, w, h, 0.0F, 0.0F, 1024, 160, 1024, 160);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (alpha > 0.05F) {
            int a = (int) (alpha * 255.0F) << 24;
            g.drawCenteredString(mc.font, Component.translatable("behemothmoon.land." + LANDS[shown] + ".subtitle"), sw / 2, y + h, a | SUB_COLOUR[shown]);
        }
        RenderSystem.disableBlend();
    }
}
