package dev.behemothmoon.client.glb;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.val.BehemoonElder;
import dev.behemothmoon.val.Meubles;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

/** v2.35.0 - the elders' furniture, drawn from its GLB; the book, the planter and the table move with the elder at them. */
public final class MeubleRenderer implements BlockEntityRenderer<Meubles.Meuble> {

    private final Map<String, GlbPose> poses = new HashMap<>();

    public MeubleRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** The clip a piece plays for the elder's own clip (the lectern has names of its own), or null. */
    private static String clip(String model, String elder) {
        return switch (model) {
            case "pupitre_des_memoires" -> switch (elder) {
                case "lire", "accueillir" -> "lire";
                case "tourner", "revenir" -> elder;
                case "invoquer", "expliquer", "dissiper" -> "relire";
                default -> null;
            };
            case "jardiniere_de_jade" -> "floraison".equals(elder) ? elder : null;
            case "table_du_val" -> "projection".equals(elder) ? elder : null;
            case "lanterne_de_releve" -> "rallumer".equals(elder) ? elder : null;
            default -> null;
        };
    }

    @Override
    public void render(Meubles.Meuble be, float partial, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof Meubles.Bloc b) || be.getLevel() == null) {
            return;
        }
        GlbModels.Loaded model = GlbModels.INSTANCE.get(b.model);
        if (model == null) {
            return;
        }
        GlbPose pose = poses.get(b.model);
        if (pose == null || pose.glb() != model.glb) {
            poses.put(b.model, pose = new GlbPose(model.glb));
        }
        pose.rest();
        Glb.Clip c = null;
        float t = 0;
        if (!b.model.equals("fauteuil_des_memoires") && !b.model.equals("banc_du_temple") && !b.model.startsWith("trophee_")) {
            for (BehemoonCreature e : be.getLevel().getEntitiesOfClass(BehemoonElder.class, new AABB(be.getBlockPos()).inflate(1.3))) {
                String k = clip(b.model, e.clip());
                if (k != null && (c = model.glb.clips.get(k)) != null) {
                    t = (float) ((be.getLevel().getGameTime() - e.clipStart() + partial) / 20.0);
                    float d = e.species().duration(e.clip());
                    t = e.clipLoops() && d > 0 ? t % d : Math.min(t, d);
                    break;
                }
            }
            if (c == null) { // at rest: as its gesture ends (the planter in flower, the lantern lit), the book open at its page
                String k = switch (b.model) {
                    case "pupitre_des_memoires" -> "lire";
                    case "jardiniere_de_jade" -> "floraison";
                    case "lanterne_de_releve" -> "rallumer";
                    default -> "projection";
                };
                c = model.glb.clips.get(k);
                t = c == null || k.equals("lire") ? 0 : c.duration;
            }
        }
        if (c != null) {
            pose.apply(c, t, 1.0F);
        }
        pose.bake();
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(Meubles.Bloc.FACING).toYRot()));
        GlbCreatureRenderer.draw(model, pose, ps, buffers, light, overlay);
        ps.popPose();
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
