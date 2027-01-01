package dev.thievestides.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.thievestides.block.ShipWheelBlock;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipDesign;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * The biggest ships (the Lord of the Seas' flagship: 14 000 blocks, some 50 000 faces) are drawn from vertex buffers
 * kept on the graphics card, baked once per class and part (hull, each mast, each gun): sending them quad by quad
 * every frame, as for the other ships, would cost a weak computer most of its frame. Each part is then a single draw
 * with the ship's pose. The light is baked in: daylight on every face (the lightmap darkens it at night), glowing
 * blocks at full light. The flagship's hull takes a cold blue cast, deeper near the water, where the ghostly sea
 * around her shines on it.
 *
 * With a shader pack on (Oculus), the pack expects its own vertex data: the ship is then drawn the usual way.
 */
final class ShipBuffers {
    /** Designs with more blocks than this use buffers. */
    static final int BIG = 6000;
    private static final Map<ShipClass, Map<Integer, VertexBuffer>> CACHE = new EnumMap<>(ShipClass.class);
    /** The same, for a ship wearing Crescent Sails. */
    private static final Map<ShipClass, Map<Integer, VertexBuffer>> CRESCENT = new EnumMap<>(ShipClass.class);

    private ShipBuffers() {
    }

    static boolean usable(ShipDesign design) {
        return design.positions.length > BIG && !shaderPackOn();
    }

    static synchronized void clear() {
        for (Map<Integer, VertexBuffer> parts : CACHE.values()) for (VertexBuffer v : parts.values()) v.close();
        for (Map<Integer, VertexBuffer> parts : CRESCENT.values()) for (VertexBuffer v : parts.values()) v.close();
        CACHE.clear();
        CRESCENT.clear();
    }

    static synchronized Map<Integer, VertexBuffer> parts(ShipDesign design, boolean crescent) {
        if (crescent) return CRESCENT.computeIfAbsent(design.cls, c -> bake(design, design.crescent()));
        return CACHE.computeIfAbsent(design.cls, c -> bake(design, design.states));
    }

    private static Map<Integer, VertexBuffer> bake(ShipDesign design, BlockState[] states) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create(42L);
        Map<Integer, BufferBuilder> builders = new HashMap<>();
        PoseStack pose = new PoseStack();
        boolean lords = design.cls.isLords();
        int day = LightTexture.pack(0, 15), lit = LightTexture.FULL_BRIGHT;
        for (int i = 0; i < design.positions.length; i++) {
            BlockState state = states[i];
            int mask = design.masks[i];
            if (mask == 0 || state.getRenderShape() != RenderShape.MODEL || state.getBlock() instanceof ShipWheelBlock) continue;
            BlockPos pos = design.positions[i];
            BufferBuilder bb = builders.computeIfAbsent(design.groups[i], g -> {
                BufferBuilder b = new BufferBuilder(1 << 16);
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
                return b;
            });
            BakedModel model = dispatcher.getBlockModel(state);
            boolean solid = state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            int light = state.getLightEmission() > 0 ? lit : day;
            // the flagship: a light cold blue over her (no dark cast), and lit up near the water by the ghostly sea
            float tr = 1.0F, tg = 1.0F, tb = 1.0F;
            if (lords) {
                tr = 0.9F;
                tg = 0.96F;
                if (Math.abs(pos.getY() - design.draft) <= 2) light = lit;
            }
            pose.pushPose();
            pose.translate(pos.getX() - 0.5F, pos.getY(), pos.getZ() - 0.5F);
            for (Direction dir : Direction.values()) {
                if (solid && (mask & (1 << dir.ordinal())) == 0) continue;
                random.setSeed(42L);
                for (BakedQuad q : model.getQuads(state, dir, random, ModelData.EMPTY, null)) put(bb, pose, q, tr, tg, tb, light, lords);
            }
            random.setSeed(42L);
            for (BakedQuad q : model.getQuads(state, null, random, ModelData.EMPTY, null)) put(bb, pose, q, tr, tg, tb, light, lords);
            pose.popPose();
        }
        Map<Integer, VertexBuffer> parts = new java.util.TreeMap<>();
        for (Map.Entry<Integer, BufferBuilder> e : builders.entrySet()) {
            BufferBuilder.RenderedBuffer rendered = e.getValue().end();
            VertexBuffer vbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
            vbo.bind();
            vbo.upload(rendered);
            VertexBuffer.unbind();
            parts.put(e.getKey(), vbo);
        }
        return parts;
    }

    private static void put(BufferBuilder bb, PoseStack pose, BakedQuad q, float r, float g, float b, int light, boolean soft) {
        float f = soft ? 0.82F + 0.18F * shade(q) : shade(q);         // the flagship: hardly any shading (no dark sides)
        bb.putBulkData(pose.last(), q, r * f, g * f, b * f, light, OverlayTexture.NO_OVERLAY);
    }

    private static float shade(BakedQuad q) {
        if (!q.isShade()) return 1.0F;
        return switch (q.getDirection()) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    /** One part, drawn now with this pose (the entity's, camera-relative). */
    static void draw(VertexBuffer vbo, PoseStack.Pose pose) {
        RenderType type = RenderType.cutoutMipped();
        type.setupRenderState();
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.pose());
        vbo.bind();
        vbo.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        VertexBuffer.unbind();
        type.clearRenderState();
    }

    private static boolean lookedIris;
    private static Object iris;
    private static Method inUse;

    /** Oculus / Iris with a shader pack in use. */
    static boolean shaderPackOn() {
        if (!lookedIris) {
            lookedIris = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                iris = api.getMethod("getInstance").invoke(null);
                inUse = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError e) {
                inUse = null;
            }
        }
        if (inUse == null) return false;
        try {
            return (Boolean) inUse.invoke(iris);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
