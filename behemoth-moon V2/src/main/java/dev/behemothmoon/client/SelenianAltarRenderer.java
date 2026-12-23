package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.block.SelenianAltarBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * An awakened Selenian altar: its turquoise beam rising toward Behemoon and the aura turning on its platform; during
 * the awakening, the beam gathers then bursts, and a shockwave of light rolls out over the ground.
 */
public class SelenianAltarRenderer implements BlockEntityRenderer<SelenianAltarBlockEntity> {

    public SelenianAltarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SelenianAltarBlockEntity altar, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        if (altar.getLevel() == null || !altar.isAwake()) {
            return;
        }
        long time = altar.getLevel().getGameTime();
        float age = altar.awakeningAge(partialTick);
        float strength = 1.0F;
        float halo = 1.0F;
        if (age >= 0.0F) {
            int charge = SelenianAltarBlockEntity.CHARGE;
            if (age < charge) {
                // gathering: a thin beam that flickers and swells, the halo lighting up
                float f = age / charge;
                strength = (0.06F + 0.3F * f * f) * (0.8F + 0.2F * Mth.sin(age * 1.7F));
                halo = f;
            } else {
                // the burst: the beam overshoots then settles; the shockwave rolls out over the ground
                float after = age - charge;
                strength = 1.0F + 1.2F * (float) Math.exp(-after / 6.0F);
                float wave = after / SelenianAltarBlockEntity.WAVE;
                if (wave < 1.0F) {
                    float eased = 1.0F - (1.0F - wave) * (1.0F - wave);
                    boolean low = altar.getLevel().getBlockState(altar.getBlockPos().below()).is(dev.behemothmoon.registry.ModBlocks.POLISHED_SELENITE.get());
                    SelenianLight.shockwave(poseStack, buffers, low ? 0.08F : 1.08F, 1.0F + 13.0F * eased, 1.0F - wave, SelenianLight.TURQUOISE);
                }
            }
        }
        float shown = dev.behemothmoon.client.cinema.CinemaClient.beam(); // v2.38.0: it goes out as the film of the arrival opens
        if (shown <= 0.01F) {
            return;
        }
        strength *= shown;
        halo *= shown;
        SelenianLight.render(poseStack, buffers, partialTick, time, 1, strength);
        // the aura on the platform: under the altar if it stands on it, level with its top if the altar is set into it
        boolean onPlatform = altar.getLevel().getBlockState(altar.getBlockPos().below()).is(dev.behemothmoon.registry.ModBlocks.POLISHED_SELENITE.get());
        SelenianLight.halo(poseStack, buffers, partialTick, time, onPlatform ? 0.03F : 1.03F, halo, SelenianLight.TURQUOISE);
    }

    @Override
    public boolean shouldRenderOffScreen(SelenianAltarBlockEntity altar) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(SelenianAltarBlockEntity altar, Vec3 camera) {
        return Vec3.atCenterOf(altar.getBlockPos()).multiply(1.0, 0.0, 1.0).closerThan(camera.multiply(1.0, 0.0, 1.0), getViewDistance());
    }
}
