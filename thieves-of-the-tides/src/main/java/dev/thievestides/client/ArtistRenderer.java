package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.CabaretArtistEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The singers and dancers: one texture per outfit; the dance turns, sways and bounces her whole body. */
public class ArtistRenderer extends MobRenderer<CabaretArtistEntity, ArtistModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThievesTides.id("cabaret_artist"), "main");
    private static final float SCALE = 0.94F;
    private final ResourceLocation[] textures = new ResourceLocation[CabaretArtistEntity.VARIANTS];

    public ArtistRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ArtistModel(ctx.bakeLayer(LAYER)), 0.45F);
        for (int i = 0; i < textures.length; i++) textures[i] = ThievesTides.id("textures/entity/cabaret_artist/" + i + ".png");
    }

    private static int variant(CabaretArtistEntity e) {
        return Math.floorMod(e.variant(), CabaretArtistEntity.VARIANTS);
    }

    @Override
    public void render(CabaretArtistEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model.configure(ArtistMeshes.FLAGS[variant(e) % ArtistMeshes.FLAGS.length]);
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void setupRotations(CabaretArtistEntity e, PoseStack pose, float bob, float bodyYaw, float partial) {
        super.setupRotations(e, pose, bob, bodyYaw, partial);
        if (e.state() == CabaretArtistEntity.DANCING) {
            float b = e.showTime(partial) / ArtistModel.BEAT;
            pose.translate(ArtistModel.sway(b), -ArtistModel.bounce(b), 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(ArtistModel.spin(b)));
        }
    }

    @Override
    protected void scale(CabaretArtistEntity e, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(CabaretArtistEntity e) {
        return textures[variant(e)];
    }
}
