package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.ShipWheelBlock;
import dev.thievestides.ship.Faction;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipDesign;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a ship under sail from her block design. The block models are baked once per class into a list of quads
 * already moved to their place (faces hidden inside the hull removed) and drawn in one pass. The wheel turns with
 * the helm, burning decks show flames, and a health bar floats above the masts. An anchored ship is real blocks:
 * nothing is drawn here.
 */
public class ShipRenderer extends EntityRenderer<ShipEntity> {
    public static final ResourceLocation WHEEL_STAND = ThievesTides.id("block/ship_wheel_stand");
    public static final ResourceLocation WHEEL = ThievesTides.id("block/ship_wheel_wheel");
    public static final ResourceLocation LORD_WHEEL_STAND = ThievesTides.id("block/lord_wheel_stand");
    public static final ResourceLocation LORD_WHEEL = ThievesTides.id("block/lord_wheel_wheel");
    public static final ResourceLocation LORD_WHEEL_HEAD = ThievesTides.id("block/lord_wheel_head");
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    /** Baked quads of each class, by part: 0 hull, 1+i mast i, 100+k cannon k. */
    private static final Map<ShipClass, Map<Integer, List<BakedQuad>>> CACHE = new EnumMap<>(ShipClass.class);
    private static final int STRIDE = 8; // ints per vertex in the BLOCK vertex format

    public ShipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.0F;
    }

    public static void clearCache() {
        synchronized (CACHE) {
            CACHE.clear();
        }
        ShipBuffers.clear();
        RINGS.clear();
    }

    private static Map<Integer, List<BakedQuad>> quads(ShipClass cls) {
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(cls, ShipRenderer::bake);
        }
    }

    private static Map<Integer, List<BakedQuad>> bake(ShipClass cls) {
        ShipDesign design = ShipDesign.get(cls);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create(42L);
        Map<Integer, List<BakedQuad>> parts = new java.util.TreeMap<>();
        for (int i = 0; i < design.positions.length; i++) {
            List<BakedQuad> out = parts.computeIfAbsent(design.groups[i], g -> new ArrayList<>());
            BlockState state = design.states[i];
            int mask = design.masks[i];
            if (mask == 0 || state.getRenderShape() != RenderShape.MODEL || state.getBlock() instanceof ShipWheelBlock) continue;
            BlockPos pos = design.positions[i];
            BakedModel model = dispatcher.getBlockModel(state);
            boolean solid = state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            for (Direction dir : Direction.values()) {
                if (solid && (mask & (1 << dir.ordinal())) == 0) continue;
                random.setSeed(42L);
                for (BakedQuad q : model.getQuads(state, dir, random, ModelData.EMPTY, null)) out.add(offset(q, pos));
            }
            random.setSeed(42L);
            for (BakedQuad q : model.getQuads(state, null, random, ModelData.EMPTY, null)) out.add(offset(q, pos));
        }
        return parts;
    }

    /** Copies a quad, moving its vertices so that the block's centre sits at (x, y + 0.5, z). */
    private static BakedQuad offset(BakedQuad quad, BlockPos pos) {
        int[] v = quad.getVertices().clone();
        float dx = pos.getX() - 0.5F, dy = pos.getY(), dz = pos.getZ() - 0.5F;
        for (int i = 0; i + 2 < v.length; i += STRIDE) {
            v[i] = Float.floatToRawIntBits(Float.intBitsToFloat(v[i]) + dx);
            v[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(v[i + 1]) + dy);
            v[i + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(v[i + 2]) + dz);
        }
        return new BakedQuad(v, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    @Override
    public void render(ShipEntity ship, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ShipDesign design = ship.design();
        float yaw = Mth.rotLerp(partialTick, ship.yRotO, ship.getYRot());
        if (ship.cls.isLords() && ship.sinkingTicks() == 0) ghostSea(ship, design, yaw, ship.tickCount + partialTick, pose, buffers);
        if (ship.isAnchored()) {
            // real blocks now: only the health bar
            if (entityRenderDispatcher.distanceToSqr(ship) < 128 * 128) renderBar(ship, design, pose, buffers);
            return;
        }
        float time = ship.tickCount + partialTick;
        int sinking = ship.sinkingTicks();
        int overlay = OverlayTexture.NO_OVERLAY;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        // Gentle rocking on the swell.
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.05F) * 1.4F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.037F + 1.3F) * 0.7F));
        double y = -design.draft + Mth.sin(time * 0.06F) * 0.08;
        if (sinking > 0) {
            float s = sinking + partialTick;
            y -= s * 0.09;
            pose.mulPose(Axis.XP.rotationDegrees(Math.min(25.0F, s * 0.3F)));
            pose.mulPose(Axis.ZP.rotationDegrees(Math.min(18.0F, s * 0.2F)));
        }
        if (ship.hitTime() > 0) {
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(ship.hitTime() * 1.7F) * ship.hitTime() * 0.2F));
        }
        pose.translate(0.0, y, 0.0);

        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose last = pose.last();
        if (ShipBuffers.usable(design)) {
            // the biggest ships: from buffers on the graphics card, one draw per part
            for (Map.Entry<Integer, com.mojang.blaze3d.vertex.VertexBuffer> part : ShipBuffers.parts(design).entrySet()) {
                int g = part.getKey();
                if (g >= 100 && ship.cannonMissing(g - 100)) continue;
                if (g >= 1 && g < 100) {
                    float t = ship.mastFall(g - 1, partialTick);
                    if (t >= 0.0F) {
                        if (t > 70.0F || g - 1 >= design.mastBases.size()) continue;
                        pose.pushPose();
                        fallPose(pose, design.mastBases.get(g - 1), g, t);
                        ShipBuffers.draw(part.getValue(), pose.last());
                        pose.popPose();
                        continue;
                    }
                }
                ShipBuffers.draw(part.getValue(), last);
            }
        } else for (Map.Entry<Integer, List<BakedQuad>> part : quads(ship.cls).entrySet()) {
            int g = part.getKey();
            if (g >= 100 && ship.cannonMissing(g - 100)) continue;
            if (g >= 1 && g < 100) {
                float t = ship.mastFall(g - 1, partialTick);
                if (t >= 0.0F) {
                    // The mast breaks at the deck and goes over the side, then sinks.
                    if (t > 70.0F || g - 1 >= design.mastBases.size()) continue;
                    pose.pushPose();
                    fallPose(pose, design.mastBases.get(g - 1), g, t);
                    PoseStack.Pose fallen = pose.last();
                    for (BakedQuad q : part.getValue()) {
                        float f = shade(q);
                        vc.putBulkData(fallen, q, f, f, f, light, overlay);
                    }
                    pose.popPose();
                    continue;
                }
            }
            for (BakedQuad q : part.getValue()) {
                float f = shade(q);
                vc.putBulkData(last, q, f, f, f, light, overlay);
            }
        }

        // The wheel, turning with the helm (the Lord's own: black, a skull of green light on its axle).
        if (design.wheel != null) {
            pose.pushPose();
            pose.translate(design.wheel.getX() - 0.5, design.wheel.getY(), design.wheel.getZ() - 0.5);
            var models = Minecraft.getInstance().getModelManager();
            if (ship.cls.isLords()) {
                // the giant's wheel: the post, then from the block above the drum (with its skulls) and the wheel
                dispatcher.getModelRenderer().renderModel(pose.last(), vc, null, models.getModel(LORD_WHEEL_STAND), 1.0F, 1.0F, 1.0F, light, overlay);
                pose.translate(0.0, 1.0, 0.0);
                dispatcher.getModelRenderer().renderModel(pose.last(), vc, null, models.getModel(LORD_WHEEL_HEAD), 1.0F, 1.0F, 1.0F, light, overlay);
                pose.translate(0.5, 20.0 / 16.0, 0.0);
                pose.mulPose(Axis.ZP.rotationDegrees(ship.wheelAngle(partialTick)));
                pose.translate(-0.5, -20.0 / 16.0, 0.0);
                dispatcher.getModelRenderer().renderModel(pose.last(), vc, null, models.getModel(LORD_WHEEL), 1.0F, 1.0F, 1.0F, light, overlay);
            } else {
                dispatcher.getModelRenderer().renderModel(pose.last(), vc, null, models.getModel(WHEEL_STAND), 1.0F, 1.0F, 1.0F, light, overlay);
                pose.translate(0.5, 18.5 / 16.0, 0.0);
                pose.mulPose(Axis.ZP.rotationDegrees(ship.wheelAngle(partialTick)));
                pose.translate(-0.5, -18.5 / 16.0, 0.0);
                dispatcher.getModelRenderer().renderModel(pose.last(), vc, null, models.getModel(WHEEL), 1.0F, 1.0F, 1.0F, light, overlay);
            }
            pose.popPose();
        }

        // Turrets (Sentinelles) on her decks: the real blocks move a block at a time and are hidden ("carried"); they
        // are drawn here, with the ship.
        for (BlockPos[] t : ship.deckTurrets()) {
            net.minecraft.world.level.block.entity.BlockEntity be = ship.level().getBlockEntity(t[1]);
            if (be == null) continue;
            pose.pushPose();
            pose.translate(t[0].getX(), t[0].getY(), t[0].getZ());
            pose.mulPose(Axis.YP.rotationDegrees(yaw));      // the turret aims in world space: undo her heading
            pose.translate(-0.5, 0.0, -0.5);
            drawCarried(be, partialTick, pose, buffers, light, overlay);
            pose.popPose();
        }

        // Fires on deck.
        int fire = ship.fireLevel();
        if (fire > 0 && sinking == 0 && !design.fire.isEmpty()) {
            int n = Math.min(design.fire.size(), 1 + fire * design.fire.size() / 160);
            BlockState flames = Blocks.FIRE.defaultBlockState();
            for (int i = 0; i < n; i++) {
                BlockPos c = design.fire.get((i * 7) % design.fire.size());
                pose.pushPose();
                pose.translate(c.getX() - 0.5, c.getY(), c.getZ() - 0.5);
                dispatcher.renderSingleBlock(flames, pose, buffers, 0xF000F0, overlay, ModelData.EMPTY, null);
                pose.popPose();
            }
        }
        pose.popPose();

        if (sinking == 0 && entityRenderDispatcher.distanceToSqr(ship) < 128 * 128) renderBar(ship, design, pose, buffers);
        super.render(ship, entityYaw, partialTick, pose, buffers, light);
    }

    /** A falling mast: it breaks at the deck and goes over the side, then sinks. */
    private static void fallPose(PoseStack pose, BlockPos base, int g, float t) {
        float k = Mth.clamp(t / 30.0F, 0.0F, 1.0F);
        float angle = 92.0F * k * k;
        float side = (g % 2 == 0) ? 1.0F : -1.0F;
        pose.translate(base.getX(), base.getY() + 1.0, base.getZ());
        pose.mulPose(Axis.ZP.rotationDegrees(angle * side));
        pose.translate(-base.getX(), -(base.getY() + 1.0) - Math.max(0.0F, t - 30.0F) * 0.12F, -base.getZ());
    }

    // ------------------------------------------------------------------ the Lord's ghostly sea

    private static final int RING_STEPS = 128;
    private static final float[] RING_T = {0.0F, 0.08F, 0.2F, 0.38F, 0.6F, 0.8F, 1.0F}, RING_GLOW = {1.0F, 0.92F, 0.75F, 0.52F, 0.3F, 0.12F, 0.0F};
    private static final Map<ShipClass, float[]> RINGS = new EnumMap<>(ShipClass.class);

    /** How far the hull reaches at the waterline, by bearing from her centre (RING_STEPS bearings). */
    private static float[] ringInner(ShipDesign d) {
        synchronized (RINGS) {
            return RINGS.computeIfAbsent(d.cls, c -> {
                java.util.Set<Long> foot = new java.util.HashSet<>();
                for (BlockPos p : d.positions) {
                    if (p.getY() >= d.draft - 2 && p.getY() <= d.draft + 1) foot.add(((long) p.getX() << 32) ^ (p.getZ() & 0xFFFFFFFFL));
                }
                float cz = (d.minZ + d.maxZ) * 0.5F;
                float[] r = new float[RING_STEPS];
                for (int i = 0; i < RING_STEPS; i++) {
                    double a = i * Math.PI * 2 / RING_STEPS;
                    float far = 0.0F;
                    for (float s = 0.0F; s < d.maxZ - d.minZ; s += 0.25F) {
                        int x = Mth.floor(Math.sin(a) * s + 0.5), z = Mth.floor(cz + Math.cos(a) * s + 0.5);
                        if (foot.contains(((long) x << 32) ^ (z & 0xFFFFFFFFL))) far = s;
                    }
                    r[i] = far + 0.6F;
                }
                return r;
            });
        }
    }

    /** Round her hull the sea turns pale and ghostly, almost luminous, fading out into the dark water around; slow
     *  swells of light run outwards. Drawn flat on the water (her rocking does not tilt it), anchored or not. */
    private static void ghostSea(ShipEntity ship, ShipDesign d, float yaw, float time, PoseStack pose, MultiBufferSource buffers) {
        float[] inner = ringInner(d);
        float cz = (d.minZ + d.maxZ) * 0.5F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(0.0, 0.07, 0.0);
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(WHITE));
        float width = 28.0F;
        for (int i = 0; i < RING_STEPS; i++) {
            int j = (i + 1) % RING_STEPS;
            double a0 = i * Math.PI * 2 / RING_STEPS, a1 = j * Math.PI * 2 / RING_STEPS;
            for (int k = 0; k + 1 < RING_T.length; k++) {
                float r00 = inner[i] + RING_T[k] * width, r01 = inner[i] + RING_T[k + 1] * width;
                float r10 = inner[j] + RING_T[k] * width, r11 = inner[j] + RING_T[k + 1] * width;
                float g0 = glow(RING_GLOW[k], RING_T[k], time, a0), g1 = glow(RING_GLOW[k + 1], RING_T[k + 1], time, a0);
                float h0 = glow(RING_GLOW[k], RING_T[k], time, a1), h1 = glow(RING_GLOW[k + 1], RING_T[k + 1], time, a1);
                seaVertex(vc, m, n, (float) Math.sin(a0) * r00, cz + (float) Math.cos(a0) * r00, g0);
                seaVertex(vc, m, n, (float) Math.sin(a0) * r01, cz + (float) Math.cos(a0) * r01, g1);
                seaVertex(vc, m, n, (float) Math.sin(a1) * r11, cz + (float) Math.cos(a1) * r11, h1);
                seaVertex(vc, m, n, (float) Math.sin(a1) * r10, cz + (float) Math.cos(a1) * r10, h0);
            }
        }
        pose.popPose();
    }

    private static float glow(float base, float t, float time, double a) {
        float swell = 0.78F + 0.22F * Mth.sin(time * 0.07F - t * 9.0F + (float) a * 3.0F);
        return base * swell;
    }

    private static void seaVertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float z, float g) {
        // the Lord's sea-green (his aura), added to the water: brighter where it is strong
        vc.vertex(m, x, 0.0F, z).color(g * 0.36F, g * 0.95F, g * 0.86F, 1.0F).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }

    /** Name and health bar above the masts, always facing the camera. */
    private void renderBar(ShipEntity ship, ShipDesign design, PoseStack pose, MultiBufferSource buffers) {
        float ratio = Mth.clamp(ship.health() / ship.cls.maxHealth, 0.0F, 1.0F);
        pose.pushPose();
        pose.translate(0.0, design.topOfMasts() + 4.5, 0.0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(-0.07F, -0.07F, 0.07F);
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        float w = 44.0F, h = 3.0F, split = -w + 2 * w * ratio;
        int[] fill = ship.cls.faction == Faction.PIRATE ? new int[]{200, 40, 40} : ship.cls.faction == Faction.NAVY ? new int[]{60, 110, 220} : new int[]{70, 180, 80};
        if (ship.fireLevel() > 0) fill = new int[]{240, 140, 30};
        quad(vc, m, n, -w - 1, -h - 1, w + 1, -h, 0, 0, 0);          // frame
        quad(vc, m, n, -w - 1, h, w + 1, h + 1, 0, 0, 0);
        quad(vc, m, n, -w - 1, -h, -w, h, 0, 0, 0);
        quad(vc, m, n, w, -h, w + 1, h, 0, 0, 0);
        if (ratio > 0.0F) quad(vc, m, n, -w, -h, split, h, fill[0], fill[1], fill[2]);
        if (ratio < 1.0F) quad(vc, m, n, split, -h, w, h, 44, 40, 44);
        Font font = getFont();
        Component name = ship.shipName();
        font.drawInBatch(name, -font.width(name) / 2.0F, -h - 12.0F, 0xFFFFFFFF, false, m, buffers, Font.DisplayMode.NORMAL, 0x50000000, 0xF000F0);
        pose.popPose();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, float x0, float y0, float x1, float y1, int r, int g, int b) {
        vertex(vc, m, n, x0, y0, r, g, b);
        vertex(vc, m, n, x0, y1, r, g, b);
        vertex(vc, m, n, x1, y1, r, g, b);
        vertex(vc, m, n, x1, y0, r, g, b);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, int r, int g, int b) {
        vc.vertex(m, x, y, 0.0F).color(r, g, b, 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ShipEntity ship) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    /** The same face shading as blocks in the world (top bright, sides darker, bottom darkest), so a sailing ship
     *  looks like the anchored one instead of flat. */
    private static float shade(BakedQuad q) {
        if (!q.isShade()) return 1.0F;
        return switch (q.getDirection()) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    private static java.lang.reflect.Method renderCarried;
    private static boolean lookedCarried;

    /** Sentinelles' TurretRenderer.renderCarried (1.5.1+), found by reflection: base and head of a carried turret. */
    private static void drawCarried(net.minecraft.world.level.block.entity.BlockEntity be, float partialTick, PoseStack pose,
                                    MultiBufferSource buffers, int light, int overlay) {
        if (!lookedCarried) {
            lookedCarried = true;
            try {
                Class<?> renderer = Class.forName("dev.sentinelles.client.TurretRenderer");
                Class<?> turret = Class.forName("dev.sentinelles.turret.TurretBlockEntity");
                renderCarried = renderer.getMethod("renderCarried", turret, float.class, PoseStack.class, MultiBufferSource.class, int.class, int.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                renderCarried = null;
            }
        }
        if (renderCarried == null || !renderCarried.getParameterTypes()[0].isInstance(be)) return;
        try {
            renderCarried.invoke(null, be, partialTick, pose, buffers, light, overlay);
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
