// Compile-time stub of an Epic Fight class (signatures copied from Epic Fight 20.14.17).
// Not packaged: build.gradle excludes yesman/** from the jar; the real class comes from Epic Fight at runtime.
package yesman.epicfight.client.renderer.patched.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class PatchedLayer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<E>, R extends RenderLayer<E, M>> {
    public PatchedLayer() {
    }

    protected abstract void renderLayer(T entitypatch, E entity, R vanillaLayer, PoseStack poseStack, MultiBufferSource buffers,
                                        int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks);
}
