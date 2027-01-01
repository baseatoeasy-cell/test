package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.batir.BatirRegistre;
import dev.behemothmoon.batir.Poudre;
import dev.behemothmoon.batir.Wagonnet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** v2.50.0 - the mine cart that rolls and the powder keg about to go off: their blocks, drawn where they are. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BatirClient {
    private BatirClient() {
    }

    @SubscribeEvent
    public static void rendus(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(BatirRegistre.CORPS_DE_PAILLE.get(), NoopRenderer::new);
        e.registerEntityRenderer(BatirRegistre.CHARGE.get(), Charge::new);
        e.registerEntityRenderer(BatirRegistre.CHARIOT.get(), Chariot::new);
    }

    private static BlockState etat(String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(BehemothMoon.id(id));
        return b == null ? net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState() : b.defaultBlockState();
    }

    private static final class Charge extends EntityRenderer<Poudre.Charge> {
        Charge(EntityRendererProvider.Context c) {
            super(c);
            shadowRadius = 0.5F;
        }

        @Override
        public void render(Poudre.Charge e, float yaw, float pt, PoseStack p, MultiBufferSource b, int light) {
            p.pushPose();
            float f = e.getFuse() - pt + 1;
            if (f < 10) {
                float g = Mth.clamp(1 - f / 10, 0, 1), s = 1 + g * g * g * g * 0.3F;
                p.translate(0, 0.5, 0);
                p.scale(s, s, s);
                p.translate(0, -0.5, 0);
            }
            p.translate(-0.5, 0, -0.5);
            TntMinecartRenderer.renderWhiteSolidBlock(Minecraft.getInstance().getBlockRenderer(), etat("legion_poudre"), p, b, light, e.getFuse() / 5 % 2 == 0);
            p.popPose();
            super.render(e, yaw, pt, p, b, light);
        }

        @Override
        public ResourceLocation getTextureLocation(Poudre.Charge e) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }

    /** (The way the game places a minecart on its rail, with our cart.) */
    private static final class Chariot extends EntityRenderer<Wagonnet.Chariot> {
        Chariot(EntityRendererProvider.Context c) {
            super(c);
            shadowRadius = 0.7F;
        }

        @Override
        public void render(Wagonnet.Chariot e, float yaw, float pt, PoseStack p, MultiBufferSource b, int light) {
            super.render(e, yaw, pt, p, b, light);
            p.pushPose();
            double x = Mth.lerp(pt, e.xOld, e.getX()), y = Mth.lerp(pt, e.yOld, e.getY()), z = Mth.lerp(pt, e.zOld, e.getZ());
            Vec3 v = e.getPos(x, y, z);
            float pitch = Mth.lerp(pt, e.xRotO, e.getXRot());
            if (v != null) {
                Vec3 a = e.getPosOffs(x, y, z, 0.3), c = e.getPosOffs(x, y, z, -0.3);
                a = a == null ? v : a;
                c = c == null ? v : c;
                p.translate(v.x - x, (a.y + c.y) / 2 - y, v.z - z);
                Vec3 d = c.add(-a.x, -a.y, -a.z);
                if (d.length() != 0) {
                    d = d.normalize();
                    yaw = (float) (Math.atan2(d.z, d.x) * 180 / Math.PI);
                    pitch = (float) (Math.atan(d.y) * 73);
                }
            }
            p.translate(0, 0.375, 0);
            p.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            p.mulPose(Axis.ZP.rotationDegrees(-pitch));
            float h = e.getHurtTime() - pt, g = Math.max(0, e.getDamage() - pt);
            if (h > 0) {
                p.mulPose(Axis.XP.rotationDegrees(Mth.sin(h) * h * g / 10 * e.getHurtDir()));
            }
            p.translate(0, -0.4, 0);
            p.mulPose(Axis.YP.rotationDegrees(90)); // (the block's wheels run from north to south)
            p.translate(-0.5, 0, -0.5);
            BlockState s = etat("legion_wagonnet");
            if (s.hasProperty(Wagonnet.CHARGE)) {
                s = s.setValue(Wagonnet.CHARGE, e.charge()).setValue(Wagonnet.FACING, Direction.SOUTH);
            }
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(s, p, b, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            p.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(Wagonnet.Chariot e) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
