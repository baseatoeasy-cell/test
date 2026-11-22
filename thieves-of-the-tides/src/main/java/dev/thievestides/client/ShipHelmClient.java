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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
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
 * Sailing a captured ship. Her captain at the wheel sees her from high above and behind (the mouse turns the view
 * around her); the other players aboard each stand at a gun: left click fires it, Ctrl goes to the next one.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipHelmClient {
    public static final KeyMapping NEXT_GUN = new KeyMapping("key.thieves_tides.next_gun", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories.thieves_tides");

    private static ArmorStand eye;
    private static CameraType before;

    private ShipHelmClient() {}

    @Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(NEXT_GUN);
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

    /** Every frame: the helmsman's camera hangs above and behind his ship, looking the way he looks. */
    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ShipEntity ship = player != null && atHelm(player) ? ownedShip(player) : null;
        if (ship == null || mc.level == null) {
            release(mc);
            return;
        }
        if (eye == null || eye.level() != mc.level) {
            eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            eye.setInvisible(true);
        }
        if (before == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);   // no hands floating in front of the sky view
        }
        float pt = event.renderTickTime;
        float yaw = player.getViewYRot(pt);
        float pitch = Mth.clamp(player.getViewXRot(pt) + 25.0F, 15.0F, 80.0F);
        double dist = 10.0 + ship.cls.length * 0.55;
        Vec3 centre = ship.getPosition(pt).add(0.0, 4.0, 0.0);
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        Vec3 at = centre.subtract(look.scale(dist)).subtract(0.0, eye.getEyeHeight(), 0.0);
        eye.setPos(at.x, at.y, at.z);
        eye.xo = eye.xOld = at.x;
        eye.yo = eye.yOld = at.y;
        eye.zo = eye.zOld = at.z;
        eye.setYRot(yaw);
        eye.yRotO = yaw;
        eye.setXRot(pitch);
        eye.xRotO = pitch;
        if (mc.getCameraEntity() != eye) mc.setCameraEntity(eye);
    }

    private static void release(Minecraft mc) {
        if (eye != null && mc.getCameraEntity() == eye && mc.player != null) mc.setCameraEntity(mc.player);
        if (before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
        if (mc.level == null) eye = null;
    }
}
