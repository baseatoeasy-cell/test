package dev.behemothmoon.client.glb;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.vesh.AncreVesh;
import dev.behemothmoon.vesh.CoeurTombe;
import dev.behemothmoon.vesh.PoingDeVesh;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The moon of Vesh's own things: its anchors, Khar'Zuul's fist out of the sky, its fallen heart (their light: client/fx/VeshCiel). */
public final class VeshRendus {

    private VeshRendus() {
    }

    private abstract static class Chose<T extends Entity> extends EntityRenderer<T> {
        private GlbPose pose;

        Chose(EntityRendererProvider.Context c) {
            super(c);
        }

        final GlbPose pose(GlbModels.Loaded m, String clip, float t) {
            if (pose == null || pose.glb() != m.glb) {
                pose = new GlbPose(m.glb);
            }
            pose.rest();
            Glb.Clip c = clip == null ? null : m.glb.clips.get(clip);
            if (c != null) {
                pose.apply(c, Math.min(t, c.duration), 1.0F);
            }
            pose.bake();
            return pose;
        }

        @Override
        public ResourceLocation getTextureLocation(T e) {
            return MissingTextureAtlasSprite.getLocation();
        }

        @Override
        public boolean shouldRender(T e, Frustum f, double x, double y, double z) {
            return e.shouldRender(x, y, z); // (drawn a few at a time: seen whole or not at all)
        }
    }

    public static final class Ancre extends Chose<AncreVesh> {
        public Ancre(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public void render(AncreVesh a, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
            GlbModels.Loaded m = GlbModels.INSTANCE.get("ancre_de_vesh");
            float r = a.rompue(partial);
            if (m == null || r >= 1) {
                return;
            }
            ps.pushPose();
            float coup = a.tickCount - a.touchee < 5 ? (5 - (a.tickCount - a.touchee + partial)) / 5 : 0;
            ps.mulPose(Axis.YP.rotationDegrees(180 - a.getYRot()));
            ps.mulPose(Axis.ZP.rotationDegrees(3 * coup * Mth.sin(a.tickCount * 2.1F)));
            // broken, it sinks and leans
            ps.translate(0, -5.5 * r * r, 0);
            ps.mulPose(Axis.XP.rotationDegrees(24 * r));
            ps.scale(1.25F, 1.25F, 1.25F);
            GlbCreatureRenderer.draw(m, pose(m, null, 0), ps, buffers, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
            super.render(a, yaw, partial, ps, buffers, light);
        }
    }

    public static final class Coeur extends Chose<CoeurTombe> {
        public Coeur(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public void render(CoeurTombe a, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
            GlbModels.Loaded m = GlbModels.INSTANCE.get("coeur_tombe");
            if (m == null) {
                return;
            }
            float t = (a.tickCount + partial) / 38 % 1.0F * 1.9F, b = (float) (Math.exp(-t * 4) + (t > 0.34F ? 0.5 * Math.exp(-(t - 0.34F) * 5) : 0));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(180 - a.getYRot()));
            float s = 1 + 0.035F * b;
            ps.scale(s, s, s);
            GlbCreatureRenderer.draw(m, pose(m, null, 0), ps, buffers, LightTexture.pack(Math.max(LightTexture.block(light), 9), LightTexture.sky(light)), OverlayTexture.NO_OVERLAY);
            ps.popPose();
            super.render(a, yaw, partial, ps, buffers, light);
        }
    }

    /** His right arm, from the elbow down, on the image where it strikes, brought down through the door in the sky. */
    public static final class Poing extends Chose<PoingDeVesh> {
        /** That image; the middle of the arm (x, y) and, ahead of him, its elbow and its knuckles (kz: anim17/glb.py on khar_zuul_ii). */
        private static final float IMAGE = 1.35F, X = -1.20F, Y = 8.00F, COUDE = 7.98F, BOUT = 12.28F;

        public Poing(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public void render(PoingDeVesh a, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
            GlbModels.Loaded m = GlbModels.INSTANCE.get("khar_zuul_ii");
            float s = a.sorti(partial), k = PoingDeVesh.TAILLE;
            if (m == null || s <= 0.01F || a.porte(partial) <= 0.2F) {
                return;
            }
            // (whoever stands under it does not look at it from the inside)
            var oeil = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double ox = oeil.x - a.getX(), oz = oeil.z - a.getZ();
            if (ox * ox + oz * oz < 2.9 * 2.9 && oeil.y < a.getY() + PoingDeVesh.HAUT && oeil.y > a.getY() + PoingDeVesh.HAUT * (1 - s) - 1.2) {
                return;
            }
            float rentre = (1 - s) * (BOUT - COUDE);
            Vector3f z = new Vector3f(0, -1, 0), x = new Vector3f(Mth.cos(a.getYRot() * Mth.DEG_TO_RAD), 0, Mth.sin(a.getYRot() * Mth.DEG_TO_RAD)), y = new Vector3f(z).cross(x);
            ps.pushPose();
            ps.translate(0, PoingDeVesh.HAUT, 0);
            ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
            ps.scale(k, k, k);
            ps.translate(-X, -Y, -COUDE - rentre);
            GlbCreatureRenderer.bras(m, pose(m, "khar_zuul.portails", IMAGE), ps, buffers, LightTexture.pack(7, 15), 1, COUDE + rentre, 1); // (lit where it is, not at its foot)
            ps.popPose();
            super.render(a, yaw, partial, ps, buffers, light);
        }
    }
}
