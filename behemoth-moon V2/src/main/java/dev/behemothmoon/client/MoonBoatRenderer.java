package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.MoonBoatModel;
import dev.behemothmoon.entity.MoonBoat;
import dev.behemothmoon.entity.MoonChestBoat;
import dev.behemothmoon.registry.MoonSets;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.Boat;
import org.joml.Quaternionf;

/**
 * Draws the boats of Behemoon's woods (v2.12.0) with the art director's geometries (textures/entity/boats_3d/), as the
 * game draws its boats: the rocking when hit, the bubble column's tilt, the paddles, and the patch that keeps the
 * water out of the hull.
 */
public class MoonBoatRenderer extends EntityRenderer<Boat> {

    private final MoonBoatModel[] models = new MoonBoatModel[MoonSets.WOODS.length];
    private final ResourceLocation[] textures = new ResourceLocation[MoonSets.WOODS.length];
    /** v2.13.0: the glowing inlays along the gunwales (and the chest's lock), drawn full-bright. */
    private final ResourceLocation[] glows = new ResourceLocation[MoonSets.WOODS.length];

    public MoonBoatRenderer(EntityRendererProvider.Context context, boolean chest) {
        super(context);
        this.shadowRadius = 0.8F;
        for (int i = 0; i < MoonSets.WOODS.length; i++) {
            String wood = MoonSets.WOODS[i].name;
            models[i] = new MoonBoatModel(context.bakeLayer(layer(wood, chest)));
            textures[i] = BehemothMoon.id("textures/entity/boats_3d/" + wood + (chest ? "_chest_boat" : "_boat") + ".png");
            glows[i] = BehemothMoon.id("textures/entity/boats_3d/" + wood + (chest ? "_chest_boat" : "_boat") + "_glow.png");
        }
    }

    public static ModelLayerLocation layer(String wood, boolean chest) {
        return new ModelLayerLocation(BehemothMoon.id(wood + (chest ? "_chest_boat" : "_boat")), "main");
    }

    private static int wood(Boat boat) {
        if (boat instanceof MoonBoat moon) {
            return moon.wood();
        }
        return boat instanceof MoonChestBoat moon ? moon.wood() : 0;
    }

    @Override
    public void render(Boat boat, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0F, 0.375F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        float hurt = boat.getHurtTime() - partialTicks;
        float damage = Math.max(0.0F, boat.getDamage() - partialTicks);
        if (hurt > 0.0F) {
            pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * boat.getHurtDir()));
        }
        float bubble = boat.getBubbleAngle(partialTicks);
        if (!Mth.equal(bubble, 0.0F)) {
            pose.mulPose(new Quaternionf().setAngleAxis(bubble * ((float) Math.PI / 180.0F), 1.0F, 0.0F, 1.0F));
        }
        pose.scale(-1.0F, -1.0F, 1.0F); // the model's bow (-Z) goes where the boat faces, its +X to the boat's left
        int wood = wood(boat);
        MoonBoatModel model = models[wood];
        model.setupAnim(boat, partialTicks, 0.0F, -0.1F, 0.0F, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(textures[wood])), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glows[wood])), net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        if (!boat.isUnderWater()) {
            model.waterPatch().render(pose, buffers.getBuffer(RenderType.waterMask()), light, OverlayTexture.NO_OVERLAY);
        }
        if (boat instanceof MoonBoat moon && moon.hasSail()) {
            sail(moon, pose, buffers, light);
        }
        pose.popPose();
        super.render(boat, yaw, partialTicks, pose, buffers, light);
    }

    private static final ResourceLocation SAIL = BehemothMoon.id("textures/entity/voile_de_traversee.png");
    private static final ResourceLocation MAST = BehemothMoon.id("textures/block/stripped_crescent_log.png");

    /**
     * The Voile de traversee (v2.24.0, Alexandre: the mast stood in the pilot's face, the wood looked stretched): the mast
     * stands at the bow, 0.62 ahead of the centre, with a yard and a boom; the square sail hangs across the boat from 1.55
     * to 2.80 above the water line, bowed forward by the wind, lit on both faces. The wood is the stripped crescent log,
     * tiled block by block along its grain. For the pilot in first person the mast below the sail is not drawn: the way
     * ahead stays clear, the sail is above the horizon. Drawn in the model's frame (y down, the bow at -Z).
     */
    private static void sail(MoonBoat boat, PoseStack pose, MultiBufferSource buffers, int light) {
        org.joml.Matrix4f m = pose.last().pose();
        org.joml.Matrix3f n = pose.last().normal();
        // the model's frame: 0.375 above the boat's origin, y down
        float top = -(2.80F - 0.375F), bottom = -(1.55F - 0.375F), half = 0.6F, z0 = -0.62F;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        boolean pilotView = mc.options.getCameraType().isFirstPerson() && mc.player != null && boat.hasPassenger(mc.player);
        com.mojang.blaze3d.vertex.VertexConsumer wood = buffers.getBuffer(RenderType.entityCutout(MAST));
        float w = 0.045F;
        // the mast: from the hull (or, for the pilot, from the boom) up past the yard
        log(wood, m, n, light, -w, pilotView ? bottom : 0.2F, z0 - w, w, top - 0.12F, z0 + w, true);
        // the yard and the boom, across
        log(wood, m, n, light, -half - 0.08F, top + 0.035F, z0 - 0.035F, half + 0.08F, top - 0.035F, z0 + 0.035F, false);
        log(wood, m, n, light, -half - 0.04F, bottom + 0.03F, z0 - 0.03F, half + 0.04F, bottom - 0.03F, z0 + 0.03F, false);
        com.mojang.blaze3d.vertex.VertexConsumer cloth = buffers.getBuffer(RenderType.entityCutoutNoCull(SAIL));
        float bow = 0.05F + 0.24F * boat.wind;
        int strips = 8;
        for (int i = 0; i < strips; i++) {
            float u0 = i / (float) strips, u1 = (i + 1) / (float) strips;
            float x0 = -half + 2 * half * u0, x1 = -half + 2 * half * u1;
            // the belly of the sail bows towards the bow (-Z); its head, held by the yard, bows a third as much
            float d0 = bow * Mth.sin((float) Math.PI * u0), d1 = bow * Mth.sin((float) Math.PI * u1);
            float zb0 = z0 - 0.05F - d0, zb1 = z0 - 0.05F - d1, zt0 = z0 - 0.05F - d0 * 0.35F, zt1 = z0 - 0.05F - d1 * 0.35F;
            // the face towards the stern, then the face towards the bow
            quad(cloth, m, n, light, x0, top, zt0, x0, bottom, zb0, x1, bottom, zb1, x1, top, zt1, u0, u1, 0.0F, 0.0F, 1.0F);
            quad(cloth, m, n, light, x1, top, zt1, x1, bottom, zb1, x0, bottom, zb0, x0, top, zt0, u1, u0, 0.0F, 0.0F, -1.0F);
        }
    }

    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer c, org.joml.Matrix4f m, org.joml.Matrix3f n, int light,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                             float ua, float ub, float nx, float ny, float nz) {
        c.vertex(m, ax, ay, az).color(255, 255, 255, 255).uv(ua, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        c.vertex(m, bx, by, bz).color(255, 255, 255, 255).uv(ua, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        c.vertex(m, cx, cy, cz).color(255, 255, 255, 255).uv(ub, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        c.vertex(m, dx, dy, dz).color(255, 255, 255, 255).uv(ub, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    /**
     * A pole of stripped crescent log from (x0,y0,z0) to (x1,y1,z1): along y when vertical, along x otherwise; the bark's
     * grain runs along the pole and the texture repeats every block (no stretching), its width taken from the pole's.
     */
    private static void log(com.mojang.blaze3d.vertex.VertexConsumer c, org.joml.Matrix4f m, org.joml.Matrix3f n, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1, boolean vertical) {
        float len = vertical ? Math.abs(y1 - y0) : Math.abs(x1 - x0);
        int pieces = Math.max(1, (int) Math.ceil(len));
        for (int k = 0; k < pieces; k++) {
            float f0 = k / (float) pieces, f1 = (k + 1) / (float) pieces;
            float seg = len / pieces;
            float ax = x0, bx = x1, ay = y0, by = y1;
            if (vertical) {
                ay = Mth.lerp(f0, y0, y1);
                by = Mth.lerp(f1, y0, y1);
            } else {
                ax = Mth.lerp(f0, x0, x1);
                bx = Mth.lerp(f1, x0, x1);
            }
            float across = vertical ? Math.abs(x1 - x0) : Math.abs(y1 - y0);
            box(c, m, n, light, ax, ay, az(z0), bx, by, az(z1), Math.min(1.0F, across), Math.min(1.0F, seg), vertical);
        }
    }

    private static float az(float z) {
        return z;
    }

    /** A box whose side faces show [0..uw] x [0..vh] of the texture, the v axis along the pole. */
    private static void box(com.mojang.blaze3d.vertex.VertexConsumer c, org.joml.Matrix4f m, org.joml.Matrix3f n, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1, float uw, float vh, boolean vertical) {
        float[][] faces = {
                {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1},
                {x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1},
                {x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0},
                {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0},
                {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0},
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0}};
        // vertical pole: v runs along y (corners 0-1 at y0, 2-3 at y1); horizontal: v runs along x
        float[][] uvV = {{0, 0}, {uw, 0}, {uw, vh}, {0, vh}};
        float[][] uvH = {{0, 0}, {0, vh}, {uw, vh}, {uw, 0}};
        for (float[] f : faces) {
            float[][] uv = vertical ? uvV : uvH;
            for (int k = 0; k < 4; k++) {
                c.vertex(m, f[k * 3], f[k * 3 + 1], f[k * 3 + 2]).color(255, 255, 255, 255).uv(uv[k][0], uv[k][1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, f[12], f[13], f[14]).endVertex();
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Boat boat) {
        return textures[wood(boat)];
    }
}
