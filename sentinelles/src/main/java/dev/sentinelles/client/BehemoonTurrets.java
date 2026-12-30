package dev.sentinelles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.sentinelles.Sentinelles;
import dev.sentinelles.turret.TurretBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.stream.Stream;

/** The moving parts of the two turrets made of Behemoon's materials: the ballista that is drawn again, the sun ring and its beam. */
final class BehemoonTurrets {

    /** Extra models (models/block/behemoon/*.json, written by tools/make_behemoon.py). */
    static final List<ResourceLocation> PARTS = Stream.of("fork", "stock", "winch", "arm", "rope", "bolt", "claw", "ring")
            .map(BehemoonTurrets::id).toList();
    private static final ResourceLocation BEAM = Sentinelles.id("textures/entity/solar_beam.png");
    private static final ResourceLocation FLARE = Sentinelles.id("textures/entity/solar_flare.png");
    private static final float P = 1 / 16.0F;
    /** The ballista is modelled at the size of the Legion's deck ballista. */
    private static final float SCALE = 0.56F;

    private BehemoonTurrets() {
    }

    private static ResourceLocation id(String part) {
        return Sentinelles.id("block/behemoon/" + part);
    }

    static void part(String name, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                mc.getModelManager().getModel(id(name)), 1.0F, 1.0F, 1.0F, light, overlay);
    }

    // =================================================================== the ballista

    /** Called with the pose at the head's pivot, already turned to the target (yaw). */
    static void ballista(TurretBlockEntity turret, float partialTick, float pitch, PoseStack pose, MultiBufferSource buffers,
                         int light, int overlay) {
        pose.pushPose();
        toModel(pose);
        part("fork", pose, buffers, light, overlay);
        pose.popPose();
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        toModel(pose);
        part("stock", pose, buffers, light, overlay);

        float since = turret.sinceShot + partialTick;
        float drawn = !turret.loaded() ? 0 : Mth.clamp((since - 8) / Math.max(1, turret.drawTicks - 8), 0, 1);
        // the winch turns while it draws
        pose.pushPose();
        pose.translate(0.5, 19.3 * P, -10.3 * P);
        pose.mulPose(Axis.XP.rotationDegrees(drawn < 1 ? -drawn * 1080 : 0));
        pose.translate(-0.5, -19.3 * P, 10.3 * P);
        part("winch", pose, buffers, light, overlay);
        pose.popPose();
        // the arms: thrown forward by the shot, quivering, then drawn back
        float bend = -16 + 50 * drawn + (drawn == 0 ? (float) (-9 * Math.exp(-since * 0.5) * Math.cos(since * 2.4)) : 0);
        float nut = Mth.lerp(drawn, 21.5F, 0.6F);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate((side < 0 ? 2.1F : 13.9F) * P, 0, 21 * P);
            if (side > 0) {
                pose.mulPose(Axis.YP.rotationDegrees(180));
            }
            pose.mulPose(Axis.YP.rotationDegrees(side < 0 ? bend : -bend));
            pose.translate(-2.1F * P, 0, -21 * P);
            part("arm", pose, buffers, light, overlay);
            pose.popPose();
            double r = Math.toRadians(bend);
            rope(pose, buffers, light, overlay, new Vec3(8 + side * (5.9 + 13.6 * Math.cos(r)), 21, 21 - 13.6 * Math.sin(r)),
                    new Vec3(8 + side * 0.4, 22.6, nut));
        }
        if (drawn > 0) {
            pose.pushPose();
            pose.translate(0, 0, (nut - 0.6F) * P);
            part("claw", pose, buffers, light, overlay);
            pose.popPose();
        }
        if (drawn > 0.86F) {
            pose.pushPose();
            pose.translate(0, 14.9 * P, 9.6 * P);
            part("bolt", pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    /** From the head's pivot (forward = north) to the ballista's own space (forward = south, axis at 8, 20, 8). */
    private static void toModel(PoseStack pose) {
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.5F, -20 * P, -0.5F);
    }

    private static void rope(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Vec3 a, Vec3 b) {
        Vec3 v = b.subtract(a);
        pose.pushPose();
        pose.translate(a.x * P, a.y * P, a.z * P);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(v.x, v.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(v.y, v.horizontalDistance())));
        pose.scale(1, 1, (float) (v.length() / 16));
        pose.translate(-0.5, -0.5, 0);
        part("rope", pose, buffers, light, overlay);
        pose.popPose();
    }

    // =================================================================== the heliorite turret

    /** The sun ring turns about the beam's axis, faster as the beam gathers strength. Called in the head's space. */
    static void ring(TurretBlockEntity turret, float partialTick, PoseStack pose, MultiBufferSource buffers, int overlay) {
        pose.pushPose();
        pose.translate(0.5F, 12 * P, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, turret.prevSpin, turret.spin)));
        pose.translate(-0.5F, -12 * P, 0);
        part("ring", pose, buffers, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
    }

    /** From the ring's heart to the target: a white core in a golden sheath, a flare at each end. Pose at the block's corner. */
    static void beam(TurretBlockEntity turret, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Entity target = turret.beamTarget();
        if (target == null || turret.getLevel() == null) {
            return;
        }
        Vec3 corner = Vec3.atLowerCornerOf(turret.getBlockPos());
        Vec3 to = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0).subtract(corner);
        Vec3 from = turret.pivot().subtract(corner);
        Vec3 dir = to.subtract(from).normalize();
        from = from.add(dir.scale(0.72));
        float fade = Mth.clamp((turret.beamTicks - partialTick) / 5.0F, 0, 1);
        float strength = Mth.clamp(turret.beamFocus / (float) TurretBlockEntity.FOCUS_MAX, 0, 1);
        float time = turret.getLevel().getGameTime() % 24000 + partialTick;
        float pulse = 1 + 0.12F * Mth.sin(time * 1.1F);
        float width = (0.05F + 0.09F * strength) * pulse * (0.4F + 0.6F * fade);
        int green = (int) Mth.lerp(strength, 176, 226);
        int blue = (int) Mth.lerp(strength, 74, 168);
        VertexConsumer glow = buffers.getBuffer(RenderType.beaconBeam(BEAM, true));
        strip(pose, glow, from, to, width * 2.6F, 255, green, blue, (int) (120 * fade), time * -0.11F);
        strip(pose, glow, from, to, width, 255, 250, 226, (int) (250 * fade), time * -0.19F);
        VertexConsumer flare = buffers.getBuffer(RenderType.beaconBeam(FLARE, true));
        flare(pose, flare, from, 0.28F + 0.22F * strength, time * 2, 255, green, blue, (int) (230 * fade));
        flare(pose, flare, to.subtract(dir.scale(target.getBbWidth() * 0.55)), (0.45F + 0.55F * strength) * pulse, time * -5, 255, green, blue, (int) (240 * fade));
    }

    /** Three crossed ribbons along the line, seen from both sides. */
    private static void strip(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, float width, int red, int green, int blue, int alpha, float scroll) {
        Vec3 dir = b.subtract(a);
        double length = dir.length();
        dir = dir.normalize();
        Vec3 side = Math.abs(dir.y) > 0.98 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        float v0 = scroll, v1 = scroll + (float) length;
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI / 3;
            Vec3 w = side.scale(Math.cos(angle) * width).add(up.scale(Math.sin(angle) * width));
            quad(pose, out, a.subtract(w), a.add(w), b.add(w), b.subtract(w), v0, v1, red, green, blue, alpha);
        }
    }

    /** A star that faces the camera. */
    private static void flare(PoseStack pose, VertexConsumer out, Vec3 at, float size, float degrees, int red, int green, int blue, int alpha) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 left = new Vec3(camera.getLeftVector()), up = new Vec3(camera.getUpVector());
        Vec3 near = at.subtract(new Vec3(camera.getLookVector()).scale(0.12));
        for (int i = 0; i < 2; i++) {
            double angle = Math.toRadians(degrees * (i == 0 ? 1 : -0.6) + i * 30), s = size * (i == 0 ? 1 : 0.7);
            Vec3 x = left.scale(Math.cos(angle) * s).add(up.scale(Math.sin(angle) * s)), y = left.scale(-Math.sin(angle) * s).add(up.scale(Math.cos(angle) * s));
            quad(pose, out, near.subtract(x).subtract(y), near.add(x).subtract(y), near.add(x).add(y), near.subtract(x).add(y), 0, 1, red, green, blue, alpha);
        }
    }

    private static void quad(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float v0, float v1, int red, int green, int blue, int alpha) {
        vertex(pose, out, a, 0, v0, red, green, blue, alpha);
        vertex(pose, out, b, 1, v0, red, green, blue, alpha);
        vertex(pose, out, c, 1, v1, red, green, blue, alpha);
        vertex(pose, out, d, 0, v1, red, green, blue, alpha);
        vertex(pose, out, d, 0, v1, red, green, blue, alpha);
        vertex(pose, out, c, 1, v1, red, green, blue, alpha);
        vertex(pose, out, b, 1, v0, red, green, blue, alpha);
        vertex(pose, out, a, 0, v0, red, green, blue, alpha);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, Vec3 p, float u, float v, int red, int green, int blue, int alpha) {
        out.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z).color(red, green, blue, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }
}
