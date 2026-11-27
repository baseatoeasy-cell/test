package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.world.ArsenalEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Thick violet fog while the Behemoth Moon is up (the player carries the marker effect). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class ClientFog {

    /** 0 = no fog effect, 1 = full Behemoth fog. Fades in/out over ~5 seconds. */
    private static float strength = 0.0F;
    private static float previousStrength = 0.0F;

    private ClientFog() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        boolean active = player != null && BMConfig.getB(BMConfig.FOG_ENABLED) && player.hasEffect(ModEffects.BEHEMOTH_MOON.get())
                && !dev.behemothmoon.world.Behemoon.is(player.level()); // no Behemoth Moon up on Behemoon (v2.11.0)
        previousStrength = strength;
        strength = Mth.clamp(strength + (active ? 0.01F : -0.02F), 0.0F, 1.0F);
    }

    /** 0..1, how thick the Behemoth fog is right now (the Presences fade in it). */
    public static float strengthNow(float partialTick) {
        return strength(partialTick);
    }

    private static float strength(double partialTick) {
        return Mth.lerp((float) partialTick, previousStrength, strength);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        float s = strength(event.getPartialTick());
        if (s <= 0.0F || event.getType() != FogType.NONE || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        float factor = (float) BMConfig.getD(BMConfig.FOG_DISTANCE_FACTOR);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && BMConfig.getB(BMConfig.SET_BONUS) && ArsenalEvents.hasFullSet(player)) {
            factor = Math.min(1.0F, factor + (1.0F - factor) * 0.6F); // the colossus' eyes pierce the fog
        }
        float far = event.getFarPlaneDistance();
        float newFar = Mth.lerp(s, far, far * factor);
        event.setFarPlaneDistance(newFar);
        event.setNearPlaneDistance(Mth.lerp(s, event.getNearPlaneDistance(), newFar * 0.05F));
        event.setCanceled(true); // required by Forge for the new distances to apply
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float s = strength(event.getPartialTick());
        if (s <= 0.0F || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        float tint = s * (float) BMConfig.getD(BMConfig.FOG_TINT_STRENGTH);
        int rgb = BMConfig.rgb(BMConfig.get(BMConfig.FOG_COLOR), 0x3A0A33);
        event.setRed(Mth.lerp(tint, event.getRed(), ((rgb >> 16) & 0xFF) / 255.0F));
        event.setGreen(Mth.lerp(tint, event.getGreen(), ((rgb >> 8) & 0xFF) / 255.0F));
        event.setBlue(Mth.lerp(tint, event.getBlue(), (rgb & 0xFF) / 255.0F));
    }
}
