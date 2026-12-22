package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.Vantaux;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.36.0 - the moving leaves of the great doors (block/Vantaux). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class VantauxRenderer implements BlockEntityRenderer<Vantaux.Entite> {

    private static final Object[][] PARTS = {{"val/huis", 6}, {"val/grande_porte", 20}, {"legion/herse", 9}, {"legion/cachot", 2}, {"croissant/rideau", 6}};

    public VantauxRenderer(BlockEntityRendererProvider.Context c) {
    }

    private static ResourceLocation leaf(String model, int part) {
        return BehemothMoon.id("block/" + model + "_feuille_" + part);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional e) {
        for (Object[] p : PARTS) {
            for (int i = 0; i < (int) p[1]; i++) {
                e.register(leaf((String) p[0], i));
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(Vantaux.Entite e) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(Vantaux.Entite e, float partial, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        BlockState s = e.getBlockState();
        if (e.getLevel() == null || !(s.getBlock() instanceof Vantaux.Porte door)) {
            return;
        }
        boolean open = s.getValue(BlockStateProperties.OPEN);
        float k = e.ouverture(e.getLevel().getGameTime() + partial, door.duree());
        if (!open && !s.getValue(Vantaux.MOUVEMENT)) {
            return; // (shut and still: the blocks draw the whole door)
        }
        Direction d = s.getValue(BlockStateProperties.HORIZONTAL_FACING);
        int w = door.largeur(), h = door.hauteur();
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-d.toYRot()));
        ps.translate(-0.5, 0, -0.5);
        var models = Minecraft.getInstance().getModelManager();
        var renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        for (int i = 0; i < w * h; i++) {
            int col = i % w, row = i / w;
            BakedModel m = models.getModel(leaf(door.modele(), i));
            ps.pushPose();
            boolean left = col < (w + 1) / 2;
            switch (door.genre()) {
                case BATTANTS, BATTANT -> {
                    // each leaf about its back corner, inward: open, it stands flat against the jamb's inner side
                    float in = 1.7F / 16.0F;
                    float x = left ? 0.02F : w - 0.02F;
                    ps.translate(x, 0, in);
                    ps.mulPose(Axis.YP.rotationDegrees((left ? 1 : -1) * 94.0F * k));
                    ps.translate(-x, 0, -in);
                    ps.translate(col, row, 0);
                }
                case HERSE -> {
                    float up = k * (h - 0.42F), y = row + up, top = h;
                    float left0 = Math.max(0.0F, Math.min(1.0F, top - y));
                    if (left0 <= 0.01F) {
                        ps.popPose();
                        continue;
                    }
                    ps.translate(col, y, 0);
                    ps.scale(1, left0, 1);
                }
                case RIDEAU -> {
                    float edge = left ? 0 : w, sx = 1 - 0.80F * k;
                    float wave = (float) Math.sin(k * Math.PI) * 0.05F * (float) Math.sin(e.getLevel().getGameTime() * 0.6 + partial * 0.6 + row);
                    ps.translate(edge, 0, wave);
                    ps.scale(sx, 1, 1 + 0.35F * k);
                    ps.translate(-edge, 0, -0.5 * 0.35F * k / (1 + 0.35F * k));
                    ps.translate(col, row, 0);
                }
            }
            int lit = LevelRenderer.getLightColor(e.getLevel(), e.getBlockPos().relative(d.getCounterClockWise(), col).above(row));
            RenderType type = RenderType.cutoutMipped();
            renderer.renderModel(ps.last(), buffers.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()), s, m, 1, 1, 1, lit, OverlayTexture.NO_OVERLAY,
                    net.minecraftforge.client.model.data.ModelData.EMPTY, type);
            ps.popPose();
        }
        ps.popPose();
    }
}
