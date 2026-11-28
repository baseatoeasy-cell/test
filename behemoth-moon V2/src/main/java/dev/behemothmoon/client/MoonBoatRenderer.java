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
        pose.popPose();
        super.render(boat, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Boat boat) {
        return textures[wood(boat)];
    }
}
