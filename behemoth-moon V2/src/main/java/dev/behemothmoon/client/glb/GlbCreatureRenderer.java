package dev.behemothmoon.client.glb;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.17.0 - draws a bestiary creature from its GLB: the pose of the synchronised clip (with a short fade from the
 * previous one), skinned on the CPU, as triangles in the entity render types - the colour atlas (cutout, or
 * translucent for the BLEND materials), then the emissive atlas full-bright and additive (the "eyes" pass, which
 * shader packs treat as emissive). glTF +Y up and +Z forward = the entity's facing.
 */
public class GlbCreatureRenderer<T extends BehemoonCreature> extends EntityRenderer<T> {

    private static final float FADE = 0.2F;

    private static final class State {
        final GlbPose pose;
        String clip = "";
        int start;
        /** v2.36.0 - the pose on screen when the clip changed: every fade starts from what is seen, never from a clip's own time. */
        float[][] kept;
        double fadeStart = -1.0;
        /** v2.18.0 - the looping clips advance by an accumulated phase at a smoothed rate (no jumps when the speed changes). */
        float phase;
        float rate = 1.0F;
        double last = -1.0;
        float speed;
        /** v2.21.0 - the body's pitch, eased toward the entity's. */
        float pitch;
        /** v2.22.0 - the side walk (Retourne-galet): the body turned a quarter to its heading while it walks. */
        float side;
        float climb;
        final Map<String, Integer> bones = new java.util.HashMap<>();
        final Map<String, GlbPose> with = new java.util.HashMap<>();

        State(Glb glb) {
            pose = new GlbPose(glb);
            for (int i = 0; i < glb.nodes.size(); i++) {
                bones.putIfAbsent(glb.nodes.get(i).name, i);
            }
        }
    }

    private final Map<T, State> states = new WeakHashMap<>();

    public GlbCreatureRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation();
    }

    private static final String[] DESARMES = {"lance", "arc", "fleche", "etui", "epee", "pavois", "dague", "volume-1", "volume1", "runes-1", "runes1", "reliure", "outil"};

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (entity instanceof dev.behemothmoon.kharzuul.KharZuul && entity.isInvisible()) {
            return; // the night has him
        }
        light = dev.behemothmoon.client.fx.KharZuulFx.lumiere(entity, light);
        CreatureSpecies species = entity.species();
        GlbModels.Loaded model = GlbModels.INSTANCE.get(species.model);
        if (model == null) {
            super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
            return;
        }
        shadowRadius = species.width * 0.5F * species.scale;
        State st = states.get(entity);
        if (st == null || st.pose == null) {
            st = new State(model.glb);
            states.put(entity, st);
        } else if (st.pose.glb() != model.glb) {
            // v2.35.0 - it changed its body in the middle of a clip (Korvath's armours): the movement goes on
            State old = st;
            st = new State(model.glb);
            st.clip = old.clip;
            st.start = old.start;
            st.phase = old.phase;
            st.rate = old.rate;
            st.last = old.last;
            st.speed = old.speed;
            st.fadeStart = -1;
            states.put(entity, st);
        }
        double now = entity.level().getGameTime() + partialTick;
        String clip = entity.clip();
        if (!clip.equals(st.clip) || entity.clipStart() != st.start) {
            // fade from what was on screen
            if (!st.clip.isEmpty()) {
                st.kept = st.pose.keep(st.kept);
                st.fadeStart = now;
            }
            st.clip = clip;
            st.start = entity.clipStart();
            st.phase = 0.0F;
        }
        advance(entity, species, st, now);
        GlbPose pose = st.pose;
        pose.rest();
        Glb.Clip current = model.glb.clips.get(species.source(clip));
        if (current != null) {
            pose.apply(current, species.sourceTime(clip, st.phase), 1.0F);
        }
        // v2.18.0 - the species' pose corrections, weighted like the clips they belong to
        for (CreatureSpecies.Correction c : species.corrections) {
            Integer bone = st.bones.get(c.bone);
            if (current != null && bone != null && c.clips.contains(clip)) {
                pose.rotateLocal(bone, c.ax, c.ay, c.az, c.angle * c.weight(clip, st.phase, species.duration(clip)));
            }
        }
        float k = st.fadeStart < 0 ? 1.0F : (float) Mth.clamp((now - st.fadeStart) / 20.0 / FADE, 0.0, 1.0);
        if (k < 1.0F && st.kept != null) {
            pose.toward(st.kept, 1.0F - k * k * (3.0F - 2.0F * k));
        }
        // v2.35.0 - what the hand no longer holds at that time of the clip (the archer's arrow once it has left)
        if (species.behavior.has("vanish") && species.behavior.getAsJsonObject("vanish").has(clip)) {
            for (var v : species.behavior.getAsJsonObject("vanish").getAsJsonArray(clip)) {
                var a = v.getAsJsonArray();
                Integer bone = st.bones.get(a.get(0).getAsString());
                if (bone != null && st.phase >= a.get(1).getAsFloat() && st.phase <= a.get(2).getAsFloat()) {
                    pose.shrink(bone);
                }
            }
        }
        if (entity instanceof dev.behemothmoon.creature.BehemoonCreature d && d.desarme()) { // v2.50.0: a captive
            for (String n : DESARMES) {
                Integer o = st.bones.get(n);
                if (o != null) {
                    pose.shrink(o);
                }
            }
        }
        dev.behemothmoon.client.fx.KharZuulFx.regard(entity, pose, st.bones, partialTick);
        dev.behemothmoon.client.fx.KharZuulFx.sursaut(entity, pose, st.bones, partialTick);
        if (entity instanceof dev.behemothmoon.creature.ChefDesLegions c && st.bones.get("dragon") != null) {
            var by = dev.behemothmoon.client.fx.FeuDuChef.dragon(c, partialTick);
            if (by != null) {
                pose.carry(st.bones.get("dragon"), by);
            }
        }
        if (entity instanceof dev.behemothmoon.creature.Thalven t) {
            // v2.36.0 - the crystals of the curse: on his arms and chest from the second phase, the crown at the third
            for (var b : st.bones.entrySet()) {
                boolean arm = b.getKey().startsWith("gangue"), crown = b.getKey().startsWith("couronne");
                if (arm || crown) {
                    float full = t.deathTime > 0 ? 0 : arm ? t.phase() >= 2 ? 1 : clip.equals("thalven.resonance") ? Mth.clamp((st.phase - 0.55F) / 0.45F, 0, 1) : 0
                            : t.phase() >= 3 ? 1 : clip.equals("thalven.eclipse") ? Mth.clamp((st.phase - 0.55F) / 0.45F, 0, 1) : 0;
                    pose.grow(b.getValue(), full);
                }
            }
        }
        pose.bake();
        dev.behemothmoon.creature.Arena.home(entity, pose, partialTick); // (Korvath's hammer follows the one it was thrown at)

        poseStack.pushPose();
        float originY = poseStack.last().pose().m31(); // the entity's feet, camera-relative (for the ground shadow)
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        // v2.22.0 - a crab walks sideways: its flank leads while the side-walk clip plays
        float sideTarget = species.behavior.has("sideways") && clip.equals(species.walk) ? -90.0F : 0.0F;
        st.side += (sideTarget - st.side) * 0.15F;
        // v2.28.0 - a climber on a wall: its body stands up against it, belly to the stone, head up
        st.climb += ((entity.climbing() ? 1.0F : 0.0F) - st.climb) * 0.25F;
        if (st.climb > 0.01F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
            float half = entity.getBbWidth() * 0.5F;
            poseStack.translate(0.0F, st.climb * half, st.climb * (half - 0.35F));
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F * st.climb));
            poseStack.mulPose(Axis.YP.rotationDegrees(species.yaw + st.side));
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw + species.yaw + st.side));
        }
        // v2.21.0 - the whole body pitched (the Papillon des voutes clings head up to a hanging vine)
        st.pitch += (entity.bodyPitch() - st.pitch) * 0.2F;
        if (Math.abs(st.pitch) > 0.05F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(st.pitch));
        }
        if (entity.deathTime > 0 && !species.has(species.death)) {
            float f = Math.min(1.0F, (entity.deathTime + partialTick - 1.0F) / 20.0F * 1.6F);
            poseStack.mulPose(Axis.ZP.rotationDegrees((float) Math.sqrt(f) * 90.0F));
        }
        float growK = species.scale * entity.growthScale(); // v2.20.0: a growing young gets bigger
        if (entity.deathTime > 0 && species.behavior.has("dissolve")) {
            // v2.35.0 - Ysmera goes out in her own light: nothing is left of her body when it breaks
            float left = species.duration(species.death) - (entity.deathTime + partialTick) / 20.0F;
            float cut = species.behavior.get("dissolve").getAsFloat();
            growK *= Mth.clamp((left - cut + 0.3F) / 0.3F, 0.001F, 1.0F);
        }
        if (entity instanceof dev.behemothmoon.creature.OmbreDuBras o) {
            // v2.36.0 - a shade: it rises out of the fire, dark and red, and falls back into it
            float age = o.tickCount + partialTick, life = o.weaver() ? dev.behemothmoon.creature.OmbreDuBras.LIFE_Y : dev.behemothmoon.creature.OmbreDuBras.LIFE_K;
            growK *= Mth.clamp(Math.min(age / 8.0F, (life - age) / 8.0F), 0.001F, 1.0F);
            light = 0;
        }
        poseStack.scale(growK, growK, growK);
        int overlay = entity instanceof dev.behemothmoon.creature.OmbreDuBras ? net.minecraft.client.renderer.texture.OverlayTexture.pack(0.0F, true) : (entity instanceof dev.behemothmoon.creature.Thalven || entity instanceof dev.behemothmoon.kharzuul.KharZuul) && entity.deathTime > 0 || entity instanceof dev.behemothmoon.kharzuul.KharZuul && entity.hurtTime < 8 ? net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY : LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        // v2.25.1 - parts hidden by the creature's state (the Gecko's dropped tail)
        java.util.Set<String> hidden = java.util.Collections.emptySet();
        if (species.behavior.has("hide") && entity.state() != 0) {
            hidden = new java.util.HashSet<>();
            for (var e : species.behavior.getAsJsonObject("hide").entrySet()) {
                if ((entity.state() & e.getValue().getAsInt()) != 0) {
                    hidden.add(e.getKey());
                }
            }
        }
        cendre = (entity.state() & dev.behemothmoon.kharzuul.KharZuul.CENDRE) != 0;
        teinte = dev.behemothmoon.client.fx.KharZuulTeinte.pour(entity);
        lueur = dev.behemothmoon.client.fx.TroneFx.lueur(entity);
        coupe = dev.behemothmoon.client.fx.AdieuFx.coupe(entity, partialTick);
        java.util.List<dev.behemothmoon.kharzuul.Sorts> portes = entity instanceof dev.behemothmoon.kharzuul.KharZuul k2 && clip.endsWith(".portails") ? dev.behemothmoon.client.fx.KharZuulScene.passages(k2) : java.util.List.of();
        for (dev.behemothmoon.kharzuul.Sorts s : portes) {
            if (s.v(5) == 1) {
                avantDroit = s.v(8);
            } else {
                avantGauche = s.v(8);
            }
        }
        dev.behemothmoon.client.fx.KharZuulAura.prendre(entity, model, pose, poseStack.last().pose(), coupe, avantDroit, avantGauche);
        draw(model, pose, poseStack, buffers, light, overlay, hidden);
        avantDroit = avantGauche = SANS;
        cendre = false;
        lueur = 1.0F;
        coupe = -1.0E9F;
        dev.behemothmoon.client.fx.TroneFx.pierre(entity, model, pose, poseStack, buffers, light);
        if (entity instanceof dev.behemothmoon.ysmera.Ysmera y && y.cocoon()) {
            dev.behemothmoon.client.fx.SangCocon.draw(poseStack, buffers, now, light);
        }
        // v2.35.0 - models that play along with it (the golem's selenite light, the blocks it is built of)
        if (species.behavior.has("overlay")) {
            for (var e : species.behavior.getAsJsonArray("overlay")) {
                overlay(st, e.getAsJsonObject(), clip, poseStack, buffers, light, overlay);
            }
        }
        if (species.behavior.has("trails") && entity.deathTime == 0) {
            dev.behemothmoon.client.fx.LightPart.trails(species.behavior.getAsJsonObject("trails"), species, clip, st.phase, poseStack, buffers);
        }
        dev.behemothmoon.client.fx.KharZuulAura.fini();
        // v2.33.0 - the royal guards' jade trails, in the model's own frame
        if (species.behavior.has("jfx") && entity.deathTime == 0) {
            JadeFx.draw(species.behavior.getAsJsonObject("jfx"), clip, st.phase, poseStack, buffers);
        }
        // v2.28.0 (Alexandre: the sheet asks for its shadow on the ground, of its own shape) - a great flyer in the air
        // casts the shape of its body and wings on the ground under it, fainter the higher it flies
        if (species.behavior.has("ground_shadow") && entity.level() != null) { // (the client does not know "airborne": by its height)
            int gx = Mth.floor(entity.getX()), gz = Mth.floor(entity.getZ());
            double ground = entity.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, gx, gz);
            double h = Mth.lerp(partialTick, entity.yo, entity.getY()) - ground;
            if (h > 1.5 && h < 48.0) {
                float alpha = (float) (0.17 * (1.0 - h / 48.0));
                shadow(model, pose, poseStack.last().pose(), buffers, originY + (float) -h + 0.04F, alpha, hidden);
            }
        }
        poseStack.popPose();
        for (dev.behemothmoon.kharzuul.Sorts s : portes) {
            sortie(entity, s, model, pose, poseStack, buffers, light, overlay, partialTick);
        }
        dev.behemothmoon.client.fx.TroneFx.trone(entity, poseStack, buffers, partialTick);
        teinte = 0;
        dev.behemothmoon.client.fx.KharZuulFx.ciel(entity, poseStack, buffers, partialTick);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
    }

    /** A model of the mod drawn with the creature, on the same clip and the same clock, over a span of the clip. */
    private static void overlay(State st, com.google.gson.JsonObject o, String clip, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (o.has("clips") && !o.getAsJsonObject("clips").has(clip)) {
            return;
        }
        if (o.has("clips")) {
            var span = o.getAsJsonObject("clips").getAsJsonArray(clip);
            if (st.phase < span.get(0).getAsFloat() || st.phase > span.get(1).getAsFloat()) {
                return;
            }
        }
        String name = o.get("model").getAsString();
        GlbModels.Loaded model = GlbModels.INSTANCE.get(name);
        Glb.Clip c = model == null ? null : model.glb.clips.get(clip);
        if (c == null) {
            return;
        }
        GlbPose p = st.with.get(name);
        if (p == null || p.glb() != model.glb) {
            p = new GlbPose(model.glb);
            st.with.put(name, p);
        }
        p.rest();
        p.apply(c, st.phase, 1.0F);
        p.bake();
        ps.pushPose();
        if (o.has("at")) {
            var at = o.getAsJsonArray("at");
            ps.translate(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
        }
        dev.behemothmoon.client.fx.KharZuulAura.avec(model, p, ps.last().pose());
        draw(model, p, ps, buffers, light, overlay);
        ps.popPose();
    }

    /**
     * v2.18.0 - moves the clip time on. Actions (not looping) follow the server's clock from their start; cycles add
     * up their own phase at a rate that eases toward the one keeping the feet on the ground (walk / run / swim).
     */
    private static void advance(BehemoonCreature entity, CreatureSpecies species, State st, double now) {
        float duration = species.duration(st.clip);
        double dt = st.last < 0.0 ? 0.0 : Mth.clamp(now - st.last, 0.0, 10.0);
        st.last = now;
        if (st.clip.isEmpty() || duration <= 0.0F) {
            st.phase = 0.0F;
            return;
        }
        if (!entity.clipLoops()) {
            st.phase = (float) Mth.clamp((now - st.start) / 20.0 * entity.clipRate(), 0.0, duration);
            return;
        }
        st.speed += (entity.groundSpeed() - st.speed) * (float) Math.min(1.0, dt * 0.25);
        float target = 1.0F;
        if (st.clip.equals(species.walk) && species.walkSpeed > 0.0F) {
            target = Mth.clamp(st.speed / species.walkSpeed, 0.6F, 2.5F);
        } else if (st.clip.equals(species.run) && species.runSpeed > 0.0F) {
            target = Mth.clamp(st.speed / species.runSpeed, 0.6F, 2.5F);
        } else if (entity.loopSpeed(st.clip) > 0.0F) {
            target = Mth.clamp(st.speed / entity.loopSpeed(st.clip), 0.6F, 2.5F);
        }
        st.rate += (target - st.rate) * (float) Math.min(1.0, dt * 0.15);
        st.phase = (float) ((st.phase + dt / 20.0 * st.rate) % duration);
    }

    /** Khar'Zuul - what he raises is drawn as burnt stone (render thread only). */
    private static boolean cendre;
    /** Khar'Zuul and his - 0: their own colours; 1: hard, redder; 2: the nightmare, violet. */
    private static int teinte;
    /** How bright what glows in him is (he is stone on his throne). */
    private static float lueur = 1.0F;
    /** What is further back than this (the model's own depth) has gone through the door: it is laid flat on it, unseen. */
    private static float coupe = -1.0E9F;

    /** Khar'Zuul's arms: what is further ahead than this (the model's own depth) has gone through a door; and the only arm to draw (1 right, 2 left). */
    private static final float SANS = 1.0E9F;
    private static float avantDroit = SANS, avantGauche = SANS, avant = SANS;
    private static int seul;
    private static final Map<Glb, int[]> BRAS = new WeakHashMap<>();

    /** Which arm each part of a body belongs to, from the elbow down: 1 the right one, 2 the left one, 0 none. */
    public static int[] bras(Glb glb) {
        return BRAS.computeIfAbsent(glb, g -> {
            int[] l = new int[g.nodes.size()];
            for (int i = 0; i < l.length; i++) {
                String n = g.nodes.get(i).name;
                if (n != null && n.matches("(avant_bras|poignet|paume|index|doigts|pouce)_[dg](_\\d)?")) {
                    l[i] = n.matches("(avant_bras|poignet|paume|index|doigts|pouce)_d.*") ? 1 : 2;
                }
            }
            return l;
        });
    }

    /** His arm out of the other door: the same arm, on the same image, moved from the door it went in to the one it comes out of. */
    private static void sortie(BehemoonCreature entity, dev.behemothmoon.kharzuul.Sorts s, GlbModels.Loaded model, GlbPose pose, PoseStack ps, MultiBufferSource buffers, int light, int overlay, float partial) {
        net.minecraft.world.phys.Vec3 e = entity.getPosition(partial);
        org.joml.Vector3f z = new org.joml.Vector3f(s.v(0), s.v(1), s.v(2)).normalize(), x = new org.joml.Vector3f(0, 1, 0).cross(z).normalize(), y = new org.joml.Vector3f(z).cross(x);
        ps.pushPose();
        ps.translate(s.x() - e.x, s.y() - e.y, s.z() - e.z);
        ps.mulPose(new org.joml.Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
        ps.translate(-s.v(6), -s.v(7), -s.v(8));
        seul = (int) s.v(5);
        coupe = s.v(8);
        draw(model, pose, ps, buffers, light, overlay);
        seul = 0;
        coupe = -1.0E9F;
        ps.popPose();
    }

    private static final ResourceLocation PLAIN = new ResourceLocation("behemothmoon", "textures/entity/glb_plain.png");

    public static void draw(GlbModels.Loaded model, GlbPose pose, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        draw(model, pose, poseStack, buffers, light, overlay, java.util.Collections.emptySet());
    }

    public static void draw(GlbModels.Loaded model, GlbPose pose, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay, java.util.Set<String> hidden) {
        Glb glb = model.glb;
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        int[] bras = seul != 0 || avantDroit < SANS || avantGauche < SANS ? bras(glb) : null;
        for (int i = 0; i < glb.nodes.size(); i++) {
            Glb.Node node = glb.nodes.get(i);
            if (node.mesh < 0 || !hidden.isEmpty() && hidden.contains(node.name) || seul != 0 && bras[i] != seul) {
                continue;
            }
            avant = bras == null || seul != 0 || bras[i] == 0 ? SANS : bras[i] == 1 ? avantDroit : avantGauche;
            Glb.Mesh mesh = glb.meshes.get(node.mesh);
            for (int p = 0; p < mesh.primitives.size(); p++) {
                Glb.Primitive prim = mesh.primitives.get(p);
                Glb.Material mat = prim.material >= 0 && prim.material < glb.materials.size() ? glb.materials.get(prim.material) : null;
                ResourceLocation color = mat != null && mat.colorTexture >= 0 && mat.colorTexture < model.textures.length
                        ? model.textures[mat.colorTexture] : null;
                float[] tint = mat != null ? mat.colorFactor : new float[]{1, 1, 1, 1};
                if (color == null) {
                    if (mat == null || mat.colorTexture >= 0) {
                        continue;
                    }
                    // v2.25.0 - a plain material (the Titan's metals): its own colour, linear in the GLB, shown as in Blender
                    color = PLAIN;
                    tint = new float[]{(float) Math.pow(tint[0], 1 / 2.2), (float) Math.pow(tint[1], 1 / 2.2), (float) Math.pow(tint[2], 1 / 2.2), tint[3]};
                }
                if (cendre) {
                    tint = teinte == 2 ? new float[]{tint[0] * 0.46F, tint[1] * 0.36F, tint[2] * 0.56F, tint[3]} : new float[]{tint[0] * (teinte == 1 ? 0.60F : 0.50F), tint[1] * 0.35F, tint[2] * 0.38F, tint[3]};
                }
                if (teinte > 0 && color != PLAIN) {
                    color = dev.behemothmoon.client.fx.KharZuulTeinte.de(color, cendre ? dev.behemothmoon.client.fx.KharZuulTeinte.Matiere.CENDRE : dev.behemothmoon.client.fx.KharZuulTeinte.Matiere.CORPS, teinte);
                }
                float[] pos = pose.positions[node.mesh][p];
                float[] nor = pose.normals[node.mesh][p];
                RenderType base = mat.blend ? RenderType.entityTranslucent(color) : RenderType.entityCutoutNoCull(color);
                triangles(buffers.getBuffer(base), m, n, prim, pos, nor, tint[0], tint[1], tint[2], tint[3], light, overlay);
                if (mat.emissiveTexture >= 0 && mat.emissiveTexture < model.textures.length && model.textures[mat.emissiveTexture] != null) {
                    ResourceLocation vif = teinte == 0 ? model.textures[mat.emissiveTexture] : dev.behemothmoon.client.fx.KharZuulTeinte.de(model.textures[mat.emissiveTexture], dev.behemothmoon.client.fx.KharZuulTeinte.Matiere.LUEUR, teinte);
                    triangles(buffers.getBuffer(RenderType.eyes(vif)), m, n, prim, pos, nor,
                            lueur, lueur, lueur, 1.0F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            }
        }
        avant = SANS;
    }

    /** One arm alone, from the elbow down (1 right, 2 left), nothing of it further back than a depth of the model; coloured 0, 1 or 2 (see teinte). */
    static void bras(GlbModels.Loaded model, GlbPose pose, PoseStack ps, MultiBufferSource buffers, int light, int lequel, float depuis, int couleur) {
        seul = lequel;
        coupe = depuis;
        teinte = couleur;
        draw(model, pose, ps, buffers, light, OverlayTexture.NO_OVERLAY);
        seul = teinte = 0;
        coupe = -1.0E9F;
    }

    /** v2.28.0 - the model squashed flat at a height (camera-relative), dark and see-through: its shadow. */
    private static void shadow(GlbModels.Loaded model, GlbPose pose, Matrix4f m, MultiBufferSource buffers, float y, float alpha, java.util.Set<String> hidden) {
        Glb glb = model.glb;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(PLAIN));
        for (int i = 0; i < glb.nodes.size(); i++) {
            Glb.Node node = glb.nodes.get(i);
            if (node.mesh < 0 || hidden.contains(node.name)) {
                continue;
            }
            Glb.Mesh mesh = glb.meshes.get(node.mesh);
            for (int p = 0; p < mesh.primitives.size(); p++) {
                Glb.Primitive prim = mesh.primitives.get(p);
                float[] pos = pose.positions[node.mesh][p];
                int[] idx = prim.indices;
                for (int t = 0; t + 2 < idx.length; t += 3) {
                    for (int c = 0; c < 4; c++) {
                        int v = idx[t + Math.min(c, 2)];
                        float x = pos[v * 3], yy = pos[v * 3 + 1], z = pos[v * 3 + 2];
                        float px = m.m00() * x + m.m10() * yy + m.m20() * z + m.m30();
                        float pz = m.m02() * x + m.m12() * yy + m.m22() * z + m.m32();
                        out.vertex(px, y, pz, 0.0F, 0.0F, 0.0F, alpha, 0.5F, 0.5F, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0.0F, 1.0F, 0.0F);
                    }
                }
            }
        }
    }

    /** Each triangle as a quad whose last corner repeats the third (the entity render types are quads). */
    public static void triangles(VertexConsumer out, Matrix4f m, Matrix3f n, Glb.Primitive prim, float[] pos, float[] nor,
                                  float r, float g, float b, float a, int light, int overlay) {
        int[] idx = prim.indices;
        float[] uv = prim.uvs;
        for (int t = 0; t + 2 < idx.length; t += 3) {
            if (coupe > -1.0E8F && pos[idx[t] * 3 + 2] < coupe && pos[idx[t + 1] * 3 + 2] < coupe && pos[idx[t + 2] * 3 + 2] < coupe) {
                continue;
            }
            if (avant < SANS && pos[idx[t] * 3 + 2] > avant && pos[idx[t + 1] * 3 + 2] > avant && pos[idx[t + 2] * 3 + 2] > avant) {
                continue;
            }
            for (int c = 0; c < 4; c++) {
                int v = idx[t + Math.min(c, 2)];
                float x = pos[v * 3];
                float y = pos[v * 3 + 1];
                float z = Math.min(avant, Math.max(coupe, pos[v * 3 + 2]));
                float px = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
                float py = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
                float pz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
                float nx = nor[v * 3];
                float ny = nor[v * 3 + 1];
                float nz = nor[v * 3 + 2];
                float qx = n.m00() * nx + n.m10() * ny + n.m20() * nz;
                float qy = n.m01() * nx + n.m11() * ny + n.m21() * nz;
                float qz = n.m02() * nx + n.m12() * ny + n.m22() * nz;
                out.vertex(px, py, pz, r, g, b, a, uv[v * 2], uv[v * 2 + 1], overlay, light, qx, qy, qz);
            }
        }
    }
}
