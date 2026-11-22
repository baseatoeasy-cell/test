package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Manning a cannon, Sea of Thieves style: the gunner stands glued behind the gun (no walking, sneak to let go), both
 * hands on it, and the view is limited to the gun's traverse and elevation so the barrel follows the camera.
 * Arms: a two-handed vanilla arm pose; with Epic Fight (which animates players itself) its two-handed "hold a map"
 * animation is played instead, through its UpdatePlayerMotionEvent (reflection: Epic Fight stays optional).
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CannonClient {
    private CannonClient() {
    }

    public static final HumanoidModel.ArmPose AT_GUN = HumanoidModel.ArmPose.create("THIEVES_TIDES_AT_GUN", true, (model, entity, arm) -> {
        // both fists on the cascabel, forearms forward and down
        model.rightArm.xRot = -0.95F;
        model.leftArm.xRot = -0.95F;
        model.rightArm.yRot = -0.32F;
        model.leftArm.yRot = 0.32F;
        model.rightArm.zRot = 0.0F;
        model.leftArm.zRot = 0.0F;
    });

    private static int scan;
    private static PirateCannonBlockEntity current;

    /** The cannon the local player is manning (rescanned every few ticks). */
    public static PirateCannonBlockEntity manned() {
        return current;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            current = null;
            return;
        }
        if (current != null && (current.isRemoved() || !player.getUUID().equals(current.getManner()))) current = null;
        if (current == null && ++scan % 5 == 0) current = PirateCannonBlockEntity.mannedBy(mc.level, player);
        if (current != null) clampView(player, current);
    }

    /** The camera can only turn as far as the gun does. */
    private static void clampView(Player player, PirateCannonBlockEntity cannon) {
        float base = cannon.facingYaw();
        float rel = Mth.wrapDegrees(player.getYRot() - base);
        float limit = PirateCannonBlockEntity.MAX_TRAVERSE;
        if (Math.abs(rel) > limit) {
            float y = base + Mth.clamp(rel, -limit, limit);
            player.setYRot(y);
            player.yRotO = y;
        }
        float x = Mth.clamp(player.getXRot(), -PirateCannonBlockEntity.MAX_PITCH, -PirateCannonBlockEntity.MIN_PITCH);
        if (x != player.getXRot()) {
            player.setXRot(x);
            player.xRotO = x;
        }
    }

    /** Every frame (not only every tick): the camera never swings past the gun's limits, so it never jerks back. */
    @SubscribeEvent
    public static void camera(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        if (current == null || event.getCamera().getEntity() != Minecraft.getInstance().player) return;
        Player player = Minecraft.getInstance().player;
        clampView(player, current);
        float base = current.facingYaw();
        event.setYaw(base + Mth.clamp(Mth.wrapDegrees(event.getYaw() - base), -PirateCannonBlockEntity.MAX_TRAVERSE, PirateCannonBlockEntity.MAX_TRAVERSE));
        event.setPitch(Mth.clamp(event.getPitch(), -PirateCannonBlockEntity.MAX_PITCH, -PirateCannonBlockEntity.MIN_PITCH));
    }

    @SubscribeEvent
    public static void lockMovement(MovementInputUpdateEvent event) {
        if (current == null || event.getEntity() != Minecraft.getInstance().player) return;
        var in = event.getInput();
        in.forwardImpulse = 0.0F;
        in.leftImpulse = 0.0F;
        in.up = in.down = in.left = in.right = false;
        in.jumping = false;
    }

    /** Vanilla player model: both hands on the gun (anybody seen manning a cannon, not only the local player). */
    @SubscribeEvent
    public static void pose(RenderPlayerEvent.Pre event) {
        if (!atGun(event.getEntity())) return;
        HumanoidModel<?> model = event.getRenderer().getModel();
        model.rightArmPose = AT_GUN;
        model.leftArmPose = AT_GUN;
    }

    /** The pistol has no Epic Fight capability (so it is held normally); aiming it plays the crossbow aim. */
    public static boolean aimingPistol(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof dev.thievestides.item.FlintlockItem gun && !gun.isLong();
    }

    public static boolean atGun(Player player) {
        // at the wheel or at a gun of a captured ship under sail: both hands on it, standing
        if (ShipHelmClient.ownedShip(player) != null) return true;
        if (player == Minecraft.getInstance().player) return current != null;
        return PirateCannonBlockEntity.mannedBy(player.level(), player) != null;
    }

    // ------------------------------------------------------------------ Epic Fight (optional, by reflection)

    private static boolean epicFightHooked;

    /** Called from the client setup: makes Epic Fight play its two-handed hold while a player mans a cannon. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void hookEpicFight() {
        if (epicFightHooked) return;
        epicFightHooked = true;
        try {
            Class<?> motions = Class.forName("yesman.epicfight.api.animation.LivingMotions");
            Class<?> motionType = Class.forName("yesman.epicfight.api.animation.LivingMotion");
            Object admire = motions.getField("ADMIRE").get(null);
            Object confront = motions.getField("CONFRONT").get(null);
            Class<?> anims = Class.forName("yesman.epicfight.gameasset.Animations");
            Object hold = anims.getField("BIPED_HOLD_MAP_TWOHAND").get(null);
            Object crossbowAim = anims.getField("BIPED_CROSSBOW_AIM").get(null);
            Class<?> accessor = Class.forName("yesman.epicfight.api.asset.AssetAccessor");
            Class<? extends Event> init = (Class<? extends Event>) Class.forName("yesman.epicfight.api.forgeevent.InitAnimatorEvent");
            Method getPatch = init.getMethod("getEntityPatch");
            Method getAnimator = init.getMethod("getAnimator");
            Class<?> playerPatch = Class.forName("yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch");
            Method addLiving = Class.forName("yesman.epicfight.api.animation.Animator").getMethod("addLivingAnimation", motionType, accessor);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, (Class) init, (Consumer<Event>) e -> {
                try {
                    if (playerPatch.isInstance(getPatch.invoke(e))) {
                        Object animator = getAnimator.invoke(e);
                        addLiving.invoke(animator, admire, hold);      // manning a cannon: both hands on it
                        // aiming the pistol: our duellist's aim (right arm straight out), the crossbow aim if it is missing
                        Object aim = dev.thievestides.EpicFightAnimations.pistolAim;
                        addLiving.invoke(animator, confront, aim != null ? aim : crossbowAim);
                    }
                } catch (ReflectiveOperationException ignored) {
                }
            });
            Class<? extends Event> composite = (Class<? extends Event>) Class.forName("yesman.epicfight.api.client.forgeevent.UpdatePlayerMotionEvent$CompositeLayer");
            Class<? extends Event> baseLayer = (Class<? extends Event>) Class.forName("yesman.epicfight.api.client.forgeevent.UpdatePlayerMotionEvent$BaseLayer");
            Object idle = motions.getField("IDLE").get(null);
            Method getOriginal = Class.forName("yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch").getMethod("getOriginal");
            Method patchOf = Class.forName("yesman.epicfight.api.client.forgeevent.UpdatePlayerMotionEvent").getMethod("getPlayerPatch");
            Method setMotion = Class.forName("yesman.epicfight.api.client.forgeevent.UpdatePlayerMotionEvent").getMethod("setMotion", motionType);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, (Class) composite, (Consumer<Event>) e -> {
                try {
                    if (getOriginal.invoke(patchOf.invoke(e)) instanceof Player p) {
                        if (atGun(p)) setMotion.invoke(e, admire);
                        else if (aimingPistol(p)) setMotion.invoke(e, confront);
                    }
                } catch (ReflectiveOperationException ignored) {
                }
            });
            // aboard a captured ship (wheel or gun) a player stands: no "riding" sitting pose
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, (Class) baseLayer, (Consumer<Event>) e -> {
                try {
                    if (getOriginal.invoke(patchOf.invoke(e)) instanceof Player p && ShipHelmClient.ownedShip(p) != null) setMotion.invoke(e, idle);
                } catch (ReflectiveOperationException ignored) {
                }
            });
            com.mojang.logging.LogUtils.getLogger().info("Thieves of the Tides: Epic Fight cannon pose hooked");
        } catch (ReflectiveOperationException | LinkageError e) {
            // Epic Fight not installed (or changed): the vanilla arm pose is used
        }
    }
}
