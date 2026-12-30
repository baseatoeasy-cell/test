package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Poignet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.lang.reflect.Proxy;
import java.util.function.Supplier;

/**
 * v2.38.0 - the Binding Bracelet worn at the wrist, on the player's side: it is seen on his arm, a right click on a creature asks for the
 * chains (the mouse itself is read: whatever a combat mod does with the click, the bracelet hears it), its recharge shows by the hotbar.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class PoignetClient {
    private static final double LOIN = 16;
    /** For the tests: creatures asked for. */
    public static int demandes;
    /** For the tests: times the prism was to be drawn on someone. */
    public static int rien;

    private PoignetClient() {
    }

    @SubscribeEvent
    public static void souris(InputEvent.MouseButton.Post e) {
        if (e.getAction() == 1 && Minecraft.getInstance().options.keyUse.matchesMouse(e.getButton())) {
            tenter();
        }
    }

    @SubscribeEvent
    public static void touche(InputEvent.Key e) {
        if (e.getAction() == 1 && Minecraft.getInstance().options.keyUse.matches(e.getKey(), e.getScanCode())) {
            tenter();
        }
    }

    /** v2.47.0 - the relic's place is never drawn on anyone. */
    @SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && mc.level != null && mc.level.getGameTime() % 10 == 0 && Poignet.existe()) {
            mc.level.players().forEach(p -> Poignet.cacher(p, dev.behemothmoon.fusion.Prisme.PLACE));
        }
    }

    private static void tenter() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null || p.isSpectator() || Poignet.porte(p).isEmpty()) {
            return;
        }
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof Heritages.Relief && !(held.getItem() instanceof Heritages.Matiere) || p.getOffhandItem().getItem() instanceof Heritages.Relique) {
            return; // (that click is theirs)
        }
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(LOIN));
        var wall = mc.level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.level, p, eye, to, new AABB(eye, to).inflate(1.5), x -> x instanceof LivingEntity l && l.isAlive() && !x.isSpectator() && x.getRootVehicle() != p.getRootVehicle(), 0.3F);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity t) || t instanceof AbstractVillager) {
            return; // (a villager trades)
        }
        if ((t instanceof Animal || t instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())) && !held.isEmpty()) {
            return; // (one feeds a beast, one saddles it: with an empty hand only)
        }
        demandes++;
        Poignet.demander(t.getId());
    }

    // ------------------------------------------------------------------ on the arm

    private static void dessiner(ItemStack s, LivingEntity who, PoseStack ps, RenderLayerParent<?, ?> parent, MultiBufferSource buffers, int light) {
        EntityModel<?> m = parent.getModel();
        if (!(m instanceof HumanoidModel<?> h)) {
            return;
        }
        HumanoidArm arm = who.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        ps.pushPose();
        h.translateToHand(arm, ps);
        ps.mulPose(Axis.XP.rotationDegrees(-90));
        ps.mulPose(Axis.YP.rotationDegrees(180));
        ps.translate(side / 16.0F, 0.125F, -0.625F);
        SurLeCorps.tenu = true;
        try {
            Minecraft.getInstance().getItemRenderer().renderStatic(s, arm == HumanoidArm.RIGHT ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, light, OverlayTexture.NO_OVERLAY, ps, buffers, who.level(), who.getId());
        } finally {
            SurLeCorps.tenu = false;
        }
        ps.popPose();
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Installer {
        /** Curios's own way of drawing what is worn, found by its name (so that what follows it, Epic Fight's bridge too, sees ours). */
        @SubscribeEvent
        public static void pret(FMLClientSetupEvent e) {
            if (!Poignet.existe()) {
                return;
            }
            e.enqueueWork(() -> {
                try {
                    rendu(Heritages.objet("ysmera_bracelet"), a -> {
                        Object who = a[1].getClass().getMethod("entity").invoke(a[1]);
                        dessiner((ItemStack) a[0], (LivingEntity) who, (PoseStack) a[2], (RenderLayerParent<?, ?>) a[3], (MultiBufferSource) a[4], (int) a[5]);
                    });
                    rendu(dev.behemothmoon.fusion.Fusions.objet("prisme_des_mondes"), a -> {
                        rien++; // v2.47.0 - (the prism has its drawing: nothing; so that none is made up for it)
                    });
                    for (String i : new String[]{"relique_val", "relique_croissant", "relique_legion", "anneau_coeur_noir"}) { // v2.48.0
                        rendu(dev.behemothmoon.arsenal.Arsenal.objet(i), a -> rien++);
                    }
                } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
                    BehemothMoon.LOGGER.warn("[Behemoon] the bracelet cannot be drawn at the wrist: {}", x.toString());
                }
            });
        }

        private static void rendu(Item i, Trait t) throws ReflectiveOperationException {
            Class<?> kind = Class.forName("top.theillusivec4.curios.api.client.ICurioRenderer");
            Object mine = Proxy.newProxyInstance(kind.getClassLoader(), new Class<?>[]{kind}, (self, m, a) -> {
                if (m.getName().equals("render") && a != null && a.length >= 6) {
                    t.dessiner(a);
                    return null;
                }
                return switch (m.getName()) {
                    case "hashCode" -> System.identityHashCode(self);
                    case "equals" -> self == a[0];
                    case "toString" -> "behemothmoon:" + i;
                    default -> null;
                };
            });
            Class.forName("top.theillusivec4.curios.api.client.CuriosRendererRegistry").getMethod("register", Item.class, Supplier.class).invoke(null, i, (Supplier<Object>) () -> mine);
        }

        private interface Trait {
            void dessiner(Object[] a) throws ReflectiveOperationException;
        }

        /** While the chains come back: the bracelet by the hotbar, with the game's own veil of recharge. */
        @SubscribeEvent
        public static void ecran(RegisterGuiOverlaysEvent e) {
            e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "bracelet", (gui, g, partial, w, h) -> recharge(g, w, h));
        }
    }

    private static void recharge(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        Item b = Heritages.objet("ysmera_bracelet");
        if (p == null || mc.options.hideGui || !p.getCooldowns().isOnCooldown(b)) {
            return;
        }
        ItemStack worn = Poignet.porte(p);
        if (!worn.isEmpty()) {
            int x = w / 2 + 98 + (p.getOffhandItem().isEmpty() || p.getMainArm() == HumanoidArm.RIGHT ? 0 : 28), y = h - 19;
            g.renderItem(worn, x, y);
            g.renderItemDecorations(mc.font, worn, x, y);
        }
    }
}
