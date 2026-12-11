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
    private static final ResourceLocation MAST = BehemothMoon.id("textures/block/crescent_planks.png");

    /**
     * v2.23.0 - the Voile de traversee: a mast amidships, a yard, and the sail across the boat (1.3 wide, from 1.55 to
     * 2.85 above the water line), bowed forward by the wind. Drawn in the model's frame (y down, the bow at -Z).
     */
    private static void sail(MoonBoat boat, PoseStack pose, MultiBufferSource buffers, int light) {
        org.joml.Matrix4f m = pose.last().pose();
        org.joml.Matrix3f n = pose.last().normal();
        // the model's frame: 0.375 above the boat's origin, y down; the sail from 1.55 to 2.85 above the boat
        float top = -(2.85F - 0.375F), bottom = -(1.55F - 0.375F), half = 0.65F, z0 = -0.15F;
        com.mojang.blaze3d.vertex.VertexConsumer wood = buffers.getBuffer(RenderType.entityCutout(MAST));
        box(wood, m, n, light, -0.05F, top - 0.12F, z0 - 0.05F, 0.05F, 0.3F, z0 + 0.05F); // the mast
        box(wood, m, n, light, -half - 0.08F, top - 0.05F, z0 - 0.04F, half + 0.08F, top + 0.03F, z0 + 0.04F); // the yard
        box(wood, m, n, light, -half - 0.04F, bottom - 0.02F, z0 - 0.03F, half + 0.04F, bottom + 0.04F, z0 + 0.03F); // the boom
        com.mojang.blaze3d.vertex.VertexConsumer cloth = buffers.getBuffer(RenderType.entityCutoutNoCull(SAIL));
        float bow = 0.06F + 0.22F * boat.wind;
        int strips = 6;
        for (int i = 0; i < strips; i++) {
            float u0 = i / (float) strips, u1 = (i + 1) / (float) strips;
            float x0 = -half + 2 * half * u0, x1 = -half + 2 * half * u1;
            float b0 = z0 + 0.06F - bow * Mth.sin((float) Math.PI * u0), b1 = z0 + 0.06F - bow * Mth.sin((float) Math.PI * u1);
            // the bottom bows more than the head, held by the yard
            vertex(cloth, m, n, light, x0, top, z0 + 0.06F - (b0 - z0 - 0.06F) * -0.35F, u0, 0.0F);
            vertex(cloth, m, n, light, x0, bottom, b0, u0, 1.0F);
            vertex(cloth, m, n, light, x1, bottom, b1, u1, 1.0F);
            vertex(cloth, m, n, light, x1, top, z0 + 0.06F - (b1 - z0 - 0.06F) * -0.35F, u1, 0.0F);
        }
    }

    private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer c, org.joml.Matrix4f m, org.joml.Matrix3f n, int light, float x, float y, float z, float u, float v) {
        c.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
    }

    /** A plank-textured box (the mast, the yard, the boom). */
    private static void box(com.mojang.blaze3d.vertex.VertexConsumer c, org.joml.Matrix4f m, org.joml.Matrix3f n, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1) {
        float[][] faces = {
                {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1},
                {x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1},
                {x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0},
                {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0},
                {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0},
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0}};
        float[][] uv = {{0, 0}, {0.25F, 0}, {0.25F, 1}, {0, 1}};
        for (float[] f : faces) {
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
