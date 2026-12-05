package dev.thievestides.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.thievestides.ThievesTides;
import dev.thievestides.net.TidesNetwork;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.client.Camera;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Sailing a captured ship. Her captain at the wheel sees her from above and behind in third person (the mouse turns
 * the view around her, his keys steer her); the other players aboard each stand at a gun: left click fires it, Ctrl goes to the next one.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipHelmClient {
    public static final KeyMapping NEXT_GUN = new KeyMapping("key.thieves_tides.next_gun", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories.thieves_tides");
    /** (05/12) Lunge: forward with a sword enchanted with Lunge. */
    public static final KeyMapping LUNGE = new KeyMapping("key.thieves_tides.lunge", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.thieves_tides");

    private static CameraType before;

    private ShipHelmClient() {}

    @Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(NEXT_GUN);
            event.register(LUNGE);
        }
    }

    /** The captured ship this player sails or serves a gun on, or null. */
    public static ShipEntity ownedShip(Player player) {
        return player != null && player.getVehicle() instanceof ShipEntity s && s.isOwned() ? s : null;
    }

    public static boolean atHelm(Player player) {
        ShipEntity s = ownedShip(player);
        return s != null && s.gunOf(player) < 0;
    }

    public static boolean atShipGun(Player player) {
        ShipEntity s = ownedShip(player);
        return s != null && s.gunOf(player) >= 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (NEXT_GUN.consumeClick()) {
            if (mc.player != null && atShipGun(mc.player)) TidesNetwork.send(TidesNetwork.SHIP_NEXT_GUN);
        }
        while (LUNGE.consumeClick()) {
            if (mc.player != null && mc.screen == null && dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.LUNGE, mc.player.getMainHandItem()) > 0) {
                TidesNetwork.send(TidesNetwork.LUNGE);
            }
        }
    }

    /** At a gun, the left click fires it instead of punching. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null || !atShipGun(mc.player)) return;
        TidesNetwork.send(TidesNetwork.SHIP_FIRE);
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    /**
     * At the wheel the view stays the player's own (so the keys keep steering her); in third person it is simply pulled
     * up and back to frame the whole ship: same yaw as the mouse, looking a little down at her, a distance that
     * grows with her length. F5 back to first person gives the normal view.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Camera camera = event.getCamera();
        if (player == null || camera.getEntity() != player || !camera.isDetached()) return;
        ShipEntity ship = atHelm(player) ? ownedShip(player) : null;
        if (ship == null) return;
        float yaw = event.getYaw();
        float pitch = Mth.clamp(event.getPitch() + 18.0F, 8.0F, 65.0F);
        double dist = 9.0 + ship.cls.length * 0.45;
        Vec3 centre = ship.getPosition((float) event.getPartialTick()).add(0.0, 5.0, 0.0);
        Vec3 behind = Vec3.directionFromRotation(pitch, yaw).scale(-dist);
        if (camera.getEntity() == player && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) behind = behind.scale(-1.0);
        if (setPosition(camera, centre.add(behind))) event.setPitch(mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT ? -pitch : pitch);
    }

    private static java.lang.reflect.Method setPos;
    private static boolean looked;

    /** Camera#setPosition(Vec3) is protected: found by its signature (the only one taking a single Vec3). */
    private static boolean setPosition(Camera camera, Vec3 at) {
        if (!looked) {
            looked = true;
            for (java.lang.reflect.Method m : Camera.class.getDeclaredMethods()) {
                if (m.getReturnType() == void.class && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Vec3.class) {
                    m.setAccessible(true);
                    setPos = m;
                }
            }
        }
        if (setPos == null) return false;
        try {
            setPos.invoke(camera, at);
            return true;
        } catch (ReflectiveOperationException e) {
            setPos = null;
            return false;
        }
    }

    /** Taking the wheel switches to the third person view once (F5 still works); letting go puts the old view back. */
    @SubscribeEvent
    public static void view(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean helm = mc.player != null && atHelm(mc.player);
        if (helm && before == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!helm && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }
}
