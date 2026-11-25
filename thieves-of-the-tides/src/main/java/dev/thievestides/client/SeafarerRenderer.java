package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.NavySwordsmanEntity;
import dev.thievestides.entity.Seafarer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** One renderer for every crew member: picks the texture and the extras of the variant, hides sheathed weapons. */
public class SeafarerRenderer<T extends Mob & Seafarer> extends MobRenderer<T, SeafarerModel<T>> {
    private final ResourceLocation[] textures;
    private final int[] flags;
    private final float scale;

    public SeafarerRenderer(EntityRendererProvider.Context ctx, String style, int[] flags, float scale) {
        super(ctx, new SeafarerModel<>(ctx.bakeLayer(layer(style))), 0.5F * scale);
        this.flags = flags;
        this.scale = scale;
        this.textures = new ResourceLocation[flags.length];
        for (int i = 0; i < flags.length; i++) textures[i] = ThievesTides.id("textures/entity/" + style + "/" + i + ".png");
        addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()) {
            @Override
            protected void renderArmWithItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose,
                                             MultiBufferSource buffers, int light) {
                if (arm == entity.getMainArm() && entity instanceof Seafarer crew && crew.isSheathed()) return;
                super.renderArmWithItem(entity, stack, context, arm, pose, buffers, light);
            }
        });
    }

    public static ModelLayerLocation layer(String style) {
        return new ModelLayerLocation(ThievesTides.id(style), "main");
    }

    private int index(T entity) {
        return Math.floorMod(entity.getVariant(), textures.length);
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model.configure(flags[index(entity)], entity instanceof NavySwordsmanEntity);
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void setupRotations(T entity, PoseStack pose, float bob, float bodyYaw, float partialTick) {
        super.setupRotations(entity, pose, bob, bodyYaw, partialTick);
        if (entity.role() == Seafarer.ROLE_PIANO && !entity.isAggressive()) pose.translate(0.0F, -0.5F * scale, 0.0F);   // seated at the piano
        float p = entity.crew().progress(entity.tickCount, partialTick);
        if (p >= 0.0F && entity.crew().anim == Seafarer.SPIN) {
            float t = p * p * (3.0F - 2.0F * p);
            pose.mulPose(Axis.YP.rotationDegrees(t * 360.0F));
        }
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return textures[index(entity)];
    }
}
