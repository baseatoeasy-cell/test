package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipDesign;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Lord's ghostly sea: round his hull the water glows sea-green, brightest against her sides and fading smoothly
 * out into the dark (the distance to her waterline, rounded, not her blocks); slow swells of light run outwards and two
 * veils of thin wisps drift across each other, so the glow flows.
 * <p>
 * Drawn on the very surface of the water, after the water itself (added to it, her hull hiding it), so it never shows
 * as a line floating above the sea nor gets dimmed by the water drawn over it.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GhostSea {
    private static final ResourceLocation TEX = ThievesTides.id("textures/misc/ghost_sea.png");
    /** Grid step (blocks), reach of the glow beyond her sides, its fall-off length. */
    private static final float STEP = 2.0F, REACH = 30.0F, FALL = 9.0F;
    /** Top of a still sea's water (a source block below the sea level, as the game draws it), a hair above. */
    private static final double SURFACE = -1.0 + 8.0 / 9.0 + 0.012;

    private record Field(float x0, float z0, int nx, int nz, float[] dist) {
        float at(int i, int k) {
            return dist[i * nz + k];
        }
    }

    private static final Map<ShipClass, Field> FIELDS = new EnumMap<>(ShipClass.class);

    private GhostSea() {
    }

    public static void clearCache() {
        synchronized (FIELDS) {
            FIELDS.clear();
        }
    }

    /** Distance (blocks) from each grid point to her waterline footprint, smoothed: 0 on her sides, negative inside. */
    private static Field field(ShipDesign d) {
        synchronized (FIELDS) {
            return FIELDS.computeIfAbsent(d.cls, c -> {
                java.util.Set<Long> foot = new java.util.HashSet<>();
                for (BlockPos p : d.positions) {
                    if (p.getY() >= d.draft - 2 && p.getY() <= d.draft + 1) foot.add(key(p.getX(), p.getZ()));
                }
                // her outline: footprint cells with an empty neighbour
                java.util.List<int[]> edge = new java.util.ArrayList<>();
                for (long k : foot) {
                    int x = (int) (k >> 32), z = (int) k;
                    if (!foot.contains(key(x + 1, z)) || !foot.contains(key(x - 1, z)) || !foot.contains(key(x, z + 1)) || !foot.contains(key(x, z - 1))) {
                        edge.add(new int[]{x, z});
                    }
                }
                float x0 = -d.halfBeam - REACH - 2, z0 = d.minZ - REACH - 2;
                int nx = (int) Math.ceil((2 * (d.halfBeam + REACH + 2)) / STEP) + 1;
                int nz = (int) Math.ceil((d.maxZ - d.minZ + 2 * (REACH + 2)) / STEP) + 1;
                float[] raw = new float[nx * nz];
                for (int i = 0; i < nx; i++) {
                    for (int k = 0; k < nz; k++) {
                        float x = x0 + i * STEP, z = z0 + k * STEP;
                        float best = Float.MAX_VALUE;
                        for (int[] e : edge) {
                            float dx = x - e[0], dz = z - e[1];
                            float dd = dx * dx + dz * dz;
                            if (dd < best) best = dd;
                        }
                        float dist = edge.isEmpty() ? REACH : (float) Math.sqrt(best) - 0.5F;
                        if (foot.contains(key(Math.round(x), Math.round(z)))) dist = -dist;
                        raw[i * nz + k] = dist;
                    }
                }
                // smoothed twice (3 x 3): a rounded outline, no steps of blocks
                float[] a = raw;
                for (int pass = 0; pass < 2; pass++) {
                    float[] b = new float[a.length];
                    for (int i = 0; i < nx; i++) {
                        for (int k = 0; k < nz; k++) {
                            float s = 0;
                            int n = 0;
                            for (int di = -1; di <= 1; di++) {
                                for (int dk = -1; dk <= 1; dk++) {
                                    int ii = i + di, kk = k + dk;
                                    if (ii < 0 || kk < 0 || ii >= nx || kk >= nz) continue;
                                    s += a[ii * nz + kk];
                                    n++;
                                }
                            }
                            b[i * nz + k] = s / n;
                        }
                    }
                    a = b;
                }
                return new Field(x0, z0, nx, nz, a);
            });
        }
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        MultiBufferSource.BufferSource src = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.eyes(TEX);
        boolean any = false;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ShipEntity ship) || !ship.cls.isLords() || ship.sinkingTicks() > 0) continue;
            if (ship.distanceToSqr(cam) > 320.0 * 320.0) continue;
            // coming down out of the fog: the glow only once she touches the water
            int arrival = ship.arrival();
            if (arrival > ShipEntity.LANDS_AT) continue;
            float fade = arrival > 0 ? 1.0F - (arrival - partial) / ShipEntity.LANDS_AT : 1.0F;
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            double x = Mth.lerp(partial, ship.xo, ship.getX()), z = Mth.lerp(partial, ship.zo, ship.getZ());
            float yaw = Mth.rotLerp(partial, ship.yRotO, ship.getYRot());
            if (ship.isAnchored()) {
                // at anchor she is real blocks, set on the block grid and turned to the nearest quarter
                x = Mth.floor(ship.getX()) + 0.5;
                z = Mth.floor(ship.getZ()) + 0.5;
                yaw = Math.round(ship.getYRot() / 90.0F) * 90.0F;
            }
            double y = mc.level.getSeaLevel() + SURFACE;
            pose.translate(x - cam.x, y - cam.y, z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            draw(ship.design(), ship.tickCount + partial, Mth.clamp(fade, 0.0F, 1.0F), pose, src.getBuffer(type));
            pose.popPose();
            any = true;
        }
        if (any) src.endBatch(type);
    }

    private static void draw(ShipDesign d, float time, float fade, PoseStack pose, VertexConsumer vc) {
        Field f = field(d);
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float[] g = new float[f.nx * f.nz];
        for (int i = 0; i < f.nx; i++) for (int k = 0; k < f.nz; k++) g[i * f.nz + k] = glow(f.at(i, k), time);
        // two veils of wisps drifting across each other
        for (int layer = 0; layer < 2; layer++) {
            float scale = layer == 0 ? 1.0F / 15.0F : 1.0F / 10.0F;
            float su = layer == 0 ? time * 0.0011F : -time * 0.0009F, sv = layer == 0 ? time * 0.0006F : time * 0.0014F;
            float strength = (layer == 0 ? 0.76F : 0.58F) * fade;
            for (int i = 0; i + 1 < f.nx; i++) {
                for (int k = 0; k + 1 < f.nz; k++) {
                    float g00 = g[i * f.nz + k], g10 = g[(i + 1) * f.nz + k], g11 = g[(i + 1) * f.nz + k + 1], g01 = g[i * f.nz + k + 1];
                    if (g00 + g10 + g11 + g01 <= 0.004F) continue;
                    // well inside her hull: hidden anyway
                    if (f.at(i, k) < -3 && f.at(i + 1, k) < -3 && f.at(i + 1, k + 1) < -3 && f.at(i, k + 1) < -3) continue;
                    float xa = f.x0 + i * STEP, xb = xa + STEP, za = f.z0 + k * STEP, zb = za + STEP;
                    vertex(vc, m, n, xa, za, g00 * strength, layer, scale, su, sv);
                    vertex(vc, m, n, xa, zb, g01 * strength, layer, scale, su, sv);
                    vertex(vc, m, n, xb, zb, g11 * strength, layer, scale, su, sv);
                    vertex(vc, m, n, xb, za, g10 * strength, layer, scale, su, sv);
                }
            }
        }
    }

    /** Brightness at this distance from her sides: full against them, smoothly to nothing 30 blocks out, slow swells running outwards. */
    private static float glow(float dist, float time) {
        float d = Math.max(0.0F, dist);
        if (d >= REACH) return 0.0F;
        float fall = (float) Math.exp(-d / FALL);
        float edge = 1.0F - smooth((d - REACH * 0.55F) / (REACH * 0.45F));
        float swell = 0.8F + 0.2F * Mth.sin(d * 0.35F - time * 0.06F);
        return fall * edge * swell;
    }

    private static float smooth(float u) {
        u = Mth.clamp(u, 0.0F, 1.0F);
        return u * u * (3.0F - 2.0F * u);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float z, float g, int layer, float scale, float su, float sv) {
        float u = layer == 0 ? x * scale + su : -z * scale + su;
        float v = layer == 0 ? z * scale + sv : x * scale + sv;
        // the Lord's sea-green (his aura), added to the water
        vc.vertex(m, x, 0.0F, z).color(g * 0.34F, g * 0.95F, g * 0.88F, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
