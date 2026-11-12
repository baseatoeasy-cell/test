// Compile-time stub of an Epic Fight class (signatures copied from Epic Fight 20.14.17).
// Not packaged: build.gradle excludes yesman/** from the jar; the real class comes from Epic Fight at runtime.
package yesman.epicfight.api.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

public class SkinnedMesh {
    public void draw(PoseStack poseStack, MultiBufferSource buffers, RenderType renderType, int packedLight,
                     float r, float g, float b, float a, int overlay, Armature armature, OpenMatrix4f[] poses) {
        throw new UnsupportedOperationException("stub");
    }
}
