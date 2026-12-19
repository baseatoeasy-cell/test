package dev.behemothmoon.val;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.33.0 - client: the inn's furniture and the stool drawn from their GLB, playing the clip of the gesture done at
 * them from the gesture's own tick and then holding the state it leaves (the cut roots on the block, the meal on the
 * table), turned to face their worker; the same models in the inventory; the phonograph's renderer and screen.
 */
@Mod.EventBusSubscriber(modid = "behemothmoon", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ValInnClient {

    private static final Map<ValInnBlocks.Kind, String> MODELS = new EnumMap<>(ValInnBlocks.Kind.class);
    private static Items items;

    static {
        for (ValInnBlocks.Kind k : ValInnBlocks.Kind.values()) {
            MODELS.put(k, k.id);
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ValInnBlocks.PIECE.get(), Pieces::new);
        e.registerBlockEntityRenderer(PhonoBloc.TYPE.get(), PhonoRendu::new);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(PhonoEcran::raccorder);
    }

    static BlockEntityWithoutLevelRenderer items() {
        if (items == null) {
            items = new Items();
        }
        return items;
    }

    /** One pose of a piece: its clip at this time (or the rest state's end), turned to face its worker. */
    static void draw(ValInnBlocks.Kind kind, String clip, float seconds, net.minecraft.core.Direction face, GlbPose[] cache, PoseStack ps,
                     MultiBufferSource buffers, int light, int overlay) {
        GlbModels.Loaded m = GlbModels.INSTANCE.get(MODELS.get(kind));
        if (m == null) {
            return;
        }
        if (cache[0] == null || cache[0].glb() != m.glb) {
            cache[0] = new GlbPose(m.glb);
        }
        GlbPose pose = cache[0];
        pose.rest();
        Glb.Clip c = m.glb.clips.get(clip);
        if (c == null) {
            c = m.glb.clips.get("repos");
        }
        if (c != null) {
            pose.apply(c, c.duration <= 0 ? 0 : Math.min(seconds, c.duration), 1.0F);
        }
        pose.bake();
        ps.pushPose();
        ps.translate(0.5F, 0.0F, 0.5F);
        // the GLB's worker stands on its -Z side: that side turned to the block's face
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - face.toYRot()));
        GlbCreatureRenderer.draw(m, pose, ps, buffers, light, overlay);
        ps.popPose();
    }

    static final class Pieces implements BlockEntityRenderer<ValInnBlocks.Piece> {
        private final Map<ValInnBlocks.Piece, GlbPose[]> poses = new WeakHashMap<>();

        Pieces(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(ValInnBlocks.Piece be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            if (be.getLevel() == null) {
                return;
            }
            double t = (be.getLevel().getGameTime() - be.start + pt) / 20.0;
            GlbModels.Loaded m = GlbModels.INSTANCE.get(MODELS.get(be.kind()));
            String clip = be.clip;
            float seconds = (float) Math.max(0, t);
            if (m != null && !clip.equals(be.rest)) {
                Glb.Clip c = m.glb.clips.get(clip);
                if (c == null || t > c.duration) {
                    clip = be.rest;
                    seconds = 999.0F; // the state's last pose
                }
            } else if (clip.equals(be.rest)) {
                seconds = 999.0F;
            }
            draw(be.kind(), clip, seconds, ValInnBlocks.face(be.getBlockState()), poses.computeIfAbsent(be, k -> new GlbPose[1]), ps, buffers, light, overlay);
        }
    }

    static final class Items extends BlockEntityWithoutLevelRenderer {
        private final Map<ValInnBlocks.Kind, GlbPose[]> poses = new EnumMap<>(ValInnBlocks.Kind.class);

        Items() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            if (!(stack.getItem() instanceof ValInnBlocks.FurnitureItem fi)) {
                return;
            }
            ps.pushPose();
            if (fi.kind == ValInnBlocks.Kind.TABOURET) {
                ps.translate(0.15F, 0.0F, 0.15F);
                ps.scale(0.7F, 0.7F, 0.7F);
            }
            draw(fi.kind, "repos", 0.0F, net.minecraft.core.Direction.SOUTH, poses.computeIfAbsent(fi.kind, k -> new GlbPose[1]), ps, buffers, light, overlay);
            ps.popPose();
        }
    }

    private ValInnClient() {
    }
}
