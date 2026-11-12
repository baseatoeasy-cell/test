// Compile-time stub of an Epic Fight class (signatures copied from Epic Fight 20.14.17).
// Not packaged: build.gradle excludes yesman/** from the jar; the real class comes from Epic Fight at runtime.
package yesman.epicfight.client.renderer.patched.entity;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

public abstract class PatchedLivingEntityRenderer<E extends LivingEntity, T extends LivingEntityPatch<E>, M extends EntityModel<E>, R extends LivingEntityRenderer<E, M>, AM extends SkinnedMesh>
        extends PatchedEntityRenderer<E, T, R, AM> {
    public void addPatchedLayerAlways(Class<?> layerClass, PatchedLayer<E, T, M, ? extends RenderLayer<E, M>> layer) {
        throw new UnsupportedOperationException("stub");
    }
}
