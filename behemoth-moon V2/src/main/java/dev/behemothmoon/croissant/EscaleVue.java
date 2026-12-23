package dev.behemothmoon.croissant;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** The Crescent's people: which model (v2.36.1: on the Séléniens' body, drawn by {@link dev.behemothmoon.val.ValDisplay}); and their stations. */
public final class EscaleVue {
    /** The tools a gesture puts in their hands: hidden while one holds out an item. */
    public static final Set<String> OUTILS = Set.of("outil", "ballot", "lunette", "plume", "releve", "louche", "poisson", "plateau", "aiguille", "cordage", "etoile");

    private EscaleVue() {
    }

    /** The model of a villager of the Crescent (or of anyone with one of their trades); null for every other villager. */
    public static String modele(Villager v) {
        int n = Escales.variante(v);
        Escales.Metier m = Escales.metier(v);
        if (n == 0 && m == null) {
            return null;
        }
        n = Math.max(1, n);
        return v.isBaby() ? "croissant_enfant_" + n : (m == null ? "croissant_voyageur" : m.id()) + "_" + n;
    }

    /** The six stations; the fish line has its fish when there are some. */
    public static final class Postes implements BlockEntityRenderer<EscalePostes.Etat> {
        private final Map<String, GlbPose> poses = new HashMap<>();

        public Postes(BlockEntityRendererProvider.Context c) {
        }

        @Override
        public void render(EscalePostes.Etat be, float partial, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var s = be.getBlockState();
            var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(s.getBlock());
            EscalePostes.Fiche f = key == null ? null : EscalePostes.FICHES.get(key.getPath());
            if (f == null || !EscalePostes.premier(s)) {
                return;
            }
            Direction face = s.getValue(HorizontalDirectionalBlock.FACING);
            Vec3 at = f.place(net.minecraft.core.BlockPos.ZERO, face, 0.625);
            ps.pushPose();
            ps.translate(at.x, 0, at.z);
            ps.mulPose(Axis.YP.rotationDegrees(-face.getOpposite().toYRot()));
            dessiner(f.id().equals("etendoir_du_croissant") ? "etendoir_" + be.poissons() : f.id(), ps, buffers, light, overlay);
            ps.popPose();
        }

        void dessiner(String name, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            GlbModels.Loaded m = GlbModels.INSTANCE.get(name);
            if (m == null) {
                return;
            }
            GlbPose p = poses.get(name);
            if (p == null || p.glb() != m.glb) {
                poses.put(name, p = new GlbPose(m.glb));
                p.rest();
                p.bake();
            }
            GlbCreatureRenderer.draw(m, p, ps, buffers, light, overlay);
        }
    }

    private static Seul seul;

    /** v2.37.0 - a station drawn alone, out of the world (Easy Villagers' trader block). */
    static net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer seul() {
        if (seul == null) {
            seul = new Seul();
        }
        return seul;
    }

    private static final class Seul extends net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer {
        private final Postes postes = new Postes(null);

        Seul() {
            super(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(), net.minecraft.client.Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            if (!(stack.getItem() instanceof EscalePostes.Objet o)) {
                return;
            }
            // (its keeper stands on the north side, his place at 0.625 of the middle: the pair is centred, and brought within the block)
            ps.pushPose();
            ps.translate(0.5, 0, 0.5);
            float k = o.fiche.large() > 1 ? 0.92F : 1.0F;
            ps.scale(k, k, k);
            ps.translate(0, 0, -0.625);
            postes.dessiner(o.fiche.id().equals("etendoir_du_croissant") ? "etendoir_0" : o.fiche.id(), ps, buffers, light, overlay);
            ps.popPose();
        }
    }
}
