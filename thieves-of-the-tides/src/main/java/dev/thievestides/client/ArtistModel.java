package dev.thievestides.client;

import dev.thievestides.entity.CabaretArtistEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The cabaret's singers and dancers. At rest a hand on the hip; she beckons her guest on the way to her room; singing,
 * one hand reaching out to him and the other on her heart; dancing, thirty seconds of zouk and afro moves in seven
 * figures: hip sway, step-touch, body roll, spins with the skirt flaring, shoulder shimmy, stepping with arm punches,
 * and a last spin to finish arms up.
 */
public class ArtistModel extends HumanoidModel<CabaretArtistEntity> {
    private static final int SKIRT = 1, HAIR_LONG = 2, BANDANA = 4, TOPHAT = 8, TRICORNE = 16, WRAP = 32, FLOWER = 64, POUCHES = 128, SASH = 256,
            EARRINGS = 512, HAIR_SIDES = 1024;
    /** Ticks per beat (112 beats a minute). */
    public static final float BEAT = 20.0F * 60.0F / dev.thievestides.Songs.DANCE_BPM;
    /** Each figure lasts six beats: the seven of them fill the track (42 beats). */
    public static final float FIGURE = 6.0F;
    @Nullable private final ModelPart bust, hairBack, hairSides, skirtF, skirtB, skirtL, skirtR, knot, knotR, knotL, tophat, tricorne, triL, triR, triB,
            feather, wrap, flower, earrings, pouches, sashTail;
    private int flags;

    public ArtistModel(ModelPart root) {
        super(root);
        bust = opt(body, "bust");
        hairBack = opt(head, "hair_back");
        hairSides = opt(head, "hair_sides");
        skirtF = opt(body, "skirt_front");
        skirtB = opt(body, "skirt_back");
        skirtL = opt(body, "skirt_left");
        skirtR = opt(body, "skirt_right");
        knot = opt(head, "knot");
        knotR = opt(head, "knot_tail_r");
        knotL = opt(head, "knot_tail_l");
        tophat = opt(head, "tophat");
        tricorne = opt(head, "tricorne");
        triL = opt(head, "tri_left");
        triR = opt(head, "tri_right");
        triB = opt(head, "tri_back");
        feather = opt(head, "feather");
        wrap = opt(head, "wrap");
        flower = opt(head, "flower");
        earrings = opt(head, "earrings");
        pouches = opt(body, "pouches");
        sashTail = opt(body, "sash_tail");
    }

    @Nullable
    private static ModelPart opt(ModelPart parent, String name) {
        return parent.hasChild(name) ? parent.getChild(name) : null;
    }

    private static void show(@Nullable ModelPart p, boolean v) {
        if (p != null) p.visible = v;
    }

    public void configure(int flags) {
        this.flags = flags;
        show(skirtF, (flags & SKIRT) != 0);
        show(skirtB, (flags & SKIRT) != 0);
        show(skirtL, (flags & SKIRT) != 0);
        show(skirtR, (flags & SKIRT) != 0);
        show(hairBack, (flags & HAIR_LONG) != 0);
        show(hairSides, (flags & HAIR_SIDES) != 0);
        show(knot, (flags & BANDANA) != 0);
        show(knotR, (flags & BANDANA) != 0);
        show(knotL, (flags & BANDANA) != 0);
        show(tophat, (flags & TOPHAT) != 0);
        for (ModelPart p : new ModelPart[]{tricorne, triL, triR, triB, feather}) show(p, (flags & TRICORNE) != 0);
        show(wrap, (flags & WRAP) != 0);
        show(flower, (flags & FLOWER) != 0);
        show(earrings, (flags & EARRINGS) != 0);
        show(pouches, (flags & POUCHES) != 0);
        show(sashTail, (flags & SASH) != 0);
    }

    // ------------------------------------------------------------------ the dance, shared with the renderer (spins, hips, bounce)

    /** Which figure of the dance at beat b (0..6). */
    public static int figure(float b) {
        return Mth.clamp((int) (b / FIGURE), 0, 6);
    }

    /** The turn of her whole body, in degrees. */
    public static float spin(float b) {
        int fig = figure(b);
        float inBar = b % 4.0F;
        if (fig == 3 && inBar < 2.0F) return ease(inBar / 2.0F) * 360.0F;
        if (fig == 6 && b >= 38.0F && b < 40.0F) return ease((b - 38.0F) / 2.0F) * 720.0F;
        return 0.0F;
    }

    /** How fast she turns (0..1): the skirt flares with it. */
    public static float flare(float b) {
        int fig = figure(b);
        float inBar = b % 4.0F;
        if (fig == 3 && inBar < 2.0F) return Mth.sin(inBar / 2.0F * Mth.PI);
        if (fig == 6 && b >= 38.0F && b < 40.0F) return Mth.sin((b - 38.0F) / 2.0F * Mth.PI);
        return 0.0F;
    }

    /** The hips, side to side (blocks). */
    public static float sway(float b) {
        int fig = figure(b);
        return fig == 0 || fig == 1 || fig == 6 ? Mth.sin(b * Mth.PI) * 0.07F : fig == 4 ? Mth.sin(b * Mth.PI * 2.0F) * 0.02F : 0.0F;
    }

    /** Knees bending on the beat (blocks, downwards). */
    public static float bounce(float b) {
        int fig = figure(b);
        return fig == 5 || fig == 1 ? Math.abs(Mth.sin(b * Mth.PI)) * 0.08F : fig == 2 ? (1.0F - Mth.cos(b * Mth.PI * 0.5F)) * 0.05F : 0.0F;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void setupAnim(CabaretArtistEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        body.xRot = body.yRot = body.zRot = 0.0F;
        for (ModelPart p : new ModelPart[]{skirtF, skirtB, skirtL, skirtR, hairBack, knotR, knotL, sashTail}) if (p != null) p.resetPose();
        super.setupAnim(e, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        rightLeg.zRot = leftLeg.zRot = 0.0F;
        int state = e.state();
        float flareAmt = 0.0F;
        if (state == CabaretArtistEntity.SINGING) {
            sing(e.showTime(age - e.tickCount));
        } else if (state == CabaretArtistEntity.DANCING) {
            float b = e.showTime(age - e.tickCount) / BEAT;
            dance(b);
            flareAmt = flare(b) * 0.75F + Math.abs(sway(b)) * 2.0F;
        } else if (state == CabaretArtistEntity.IDLE && e.partying()) {
            flareAmt = party(age + e.getId() * 2.3F);
        } else if (limbSwingAmount < 0.08F) {
            // at rest: arms loose along the body, her weight on one hip, a little sway
            float s = Mth.sin(age * 0.05F);
            leftArm.xRot = 0.05F + s * 0.03F;
            leftArm.yRot = 0.0F;
            leftArm.zRot = -0.07F - s * 0.02F;
            rightArm.xRot = -0.05F - s * 0.03F;
            rightArm.zRot = 0.07F + s * 0.02F;
            body.zRot = s * 0.025F;
            rightLeg.zRot = 0.05F;
            leftLeg.zRot = -0.02F;
        } else if (state == CabaretArtistEntity.LEADING && (int) (age / 40.0F) % 3 == 0) {
            // "this way": she beckons over her shoulder
            rightArm.xRot = -1.3F + Mth.sin(age * 0.6F) * 0.25F;
            rightArm.yRot = -0.4F;
        }
        // the skirt follows the legs and flares when she turns or sways
        float legF = Math.min(0.0F, Math.min(rightLeg.xRot, leftLeg.xRot));
        float legB = Math.max(0.0F, Math.max(rightLeg.xRot, leftLeg.xRot));
        if (skirtF != null) skirtF.xRot += legF * 0.7F - flareAmt;
        if (skirtB != null) skirtB.xRot += legB * 0.7F + flareAmt;
        if (skirtL != null) skirtL.zRot -= flareAmt + Math.max(0.0F, -leftLeg.zRot) * 0.8F;
        if (skirtR != null) skirtR.zRot += flareAmt + Math.max(0.0F, rightLeg.zRot) * 0.8F;
        if (hairBack != null) hairBack.xRot += limbSwingAmount * 0.25F + flareAmt * 0.4F;
        if (sashTail != null) sashTail.xRot -= flareAmt * 0.5F;
        hat.copyFrom(head);
    }

    private void sing(float t) {
        float open = ease(Mth.clamp((Mth.sin(t * 0.025F) - 0.6F) * 3.0F, 0.0F, 1.0F));     // now and then both arms open wide
        rightArm.xRot = Mth.lerp(open, -1.45F + Mth.sin(t * 0.07F) * 0.22F, -1.75F);
        rightArm.yRot = Mth.lerp(open, -0.25F + Mth.sin(t * 0.05F) * 0.3F, -0.85F);
        rightArm.zRot = 0.08F;
        leftArm.xRot = Mth.lerp(open, -1.05F + Mth.sin(t * 0.06F + 1.0F) * 0.1F, -1.75F);
        leftArm.yRot = Mth.lerp(open, 0.75F, 0.85F);
        leftArm.zRot = 0.0F;
        head.xRot = -0.18F + Mth.sin(t * 0.08F) * 0.08F - open * 0.15F;
        head.zRot = Mth.sin(t * 0.04F) * 0.1F;
        body.zRot = Mth.sin(t * 0.05F) * 0.04F;
        rightLeg.zRot = 0.05F + Mth.sin(t * 0.05F) * 0.03F;
        leftLeg.zRot = -0.03F;
        rightLeg.xRot = leftLeg.xRot = 0.0F;
    }

    /**
     * In Da Club (90 bpm): her own dance. Eight beats bent forward, hands on the thighs, the hips bouncing twice a beat
     * (a twerk), then eight beats upright shaking the shoulders and the chest (a shimmy), and again. Returns the skirt's flare.
     * The body leans about the neck (HumanoidModel), so the hips go back by themselves; the legs and the arms are moved
     * to stay attached to it.
     */
    private float party(float age) {
        float b = age / (20.0F * 60.0F / 90.0F);
        float cycle = b % 16.0F;
        float s = Mth.sin(b * Mth.PI);
        if (cycle < 8.0F) {
            float in = Mth.clamp(cycle * 2.0F, 0.0F, 1.0F) * Mth.clamp((8.0F - cycle) * 2.0F, 0.0F, 1.0F);   // eases in and out of the crouch
            float pop = Math.abs(Mth.sin(b * Mth.PI * 2.0F));                                          // twice a beat
            float lean = in * (0.52F + pop * 0.14F);
            float splay = in * 0.32F;
            body.xRot = lean;
            body.zRot = Mth.sin(b * Mth.PI) * 0.04F * in;
            // the hips' place, the body turning about the neck
            float hipY = 12.0F * Mth.cos(lean), hipZ = 12.0F * Mth.sin(lean);
            float drop = 24.0F - hipY - 12.0F * Mth.cos(splay);            // so that her feet stay on the ground
            body.y = drop;
            head.y = drop;
            head.xRot = -lean * 0.9F + pop * 0.06F * in;
            rightLeg.y = leftLeg.y = drop + hipY;
            rightLeg.z = leftLeg.z = hipZ - 0.5F * in;
            rightLeg.xRot = leftLeg.xRot = 0.0F;
            rightLeg.zRot = splay + pop * 0.04F * in;
            leftLeg.zRot = -splay - pop * 0.04F * in;
            // hands on the thighs
            float shY = 2.0F * Mth.cos(lean), shZ = 2.0F * Mth.sin(lean);
            rightArm.y = leftArm.y = drop + shY;
            rightArm.z = leftArm.z = shZ;
            rightArm.xRot = leftArm.xRot = 0.35F * in;
            rightArm.yRot = leftArm.yRot = 0.0F;
            rightArm.zRot = 0.32F * in;
            leftArm.zRot = -0.32F * in;
            return pop * 0.3F * in;
        }
        // upright, the chest out: a shimmy, the shoulders shaking fast (four times a beat), hands by the hips
        float u = cycle - 8.0F;
        float in = Mth.clamp(u * 2.0F, 0.0F, 1.0F) * Mth.clamp((8.0F - u) * 2.0F, 0.0F, 1.0F);
        float shake = Mth.sin(b * Mth.PI * 4.0F);
        body.xRot = -0.08F * in;
        body.yRot = shake * 0.15F * in;
        body.zRot = Mth.sin(b * Mth.PI * 0.5F) * 0.05F * in;
        rightArm.xRot = (-0.25F - shake * 0.25F) * in;
        leftArm.xRot = (-0.25F + shake * 0.25F) * in;
        rightArm.zRot = 0.55F * in;
        leftArm.zRot = -0.55F * in;
        rightArm.z = -shake * 0.6F * in;
        leftArm.z = shake * 0.6F * in;
        rightLeg.zRot = 0.08F * in;
        leftLeg.zRot = -0.08F * in;
        head.yRot = -shake * 0.06F * in;
        head.xRot = (0.05F + Math.abs(s) * 0.06F) * in;
        return Math.abs(shake) * 0.1F * in;
    }

    private void dance(float b) {
        int fig = figure(b);
        float beat = b * Mth.PI;                     // one half-wave per beat
        float s = Mth.sin(beat);
        rightLeg.xRot = leftLeg.xRot = 0.0F;
        head.yRot = 0.0F;
        switch (fig) {
            case 0 -> {
                // hip sway, arms waving low
                body.zRot = -s * 0.1F;
                rightLeg.zRot = Math.max(0.0F, s) * 0.12F;
                leftLeg.zRot = Math.min(0.0F, s) * 0.12F;
                rightArm.xRot = -0.35F + Mth.sin(beat * 0.5F) * 0.3F;
                rightArm.zRot = 0.35F + s * 0.15F;
                leftArm.xRot = -0.35F - Mth.sin(beat * 0.5F) * 0.3F;
                leftArm.zRot = -0.35F + s * 0.15F;
                head.zRot = s * 0.08F;
            }
            case 1 -> {
                // step-touch, the arms up on two and four
                float up = Math.max(0.0F, Mth.sin(b * Mth.PI * 0.5F));
                rightLeg.zRot = Math.max(0.0F, s) * 0.35F;
                leftLeg.zRot = Math.min(0.0F, s) * 0.35F;
                body.zRot = -s * 0.06F;
                rightArm.xRot = -0.3F - up * 2.5F;
                leftArm.xRot = -0.3F - up * 2.5F;
                rightArm.zRot = 0.2F + up * 0.2F;
                leftArm.zRot = -0.2F - up * 0.2F;
                head.xRot = -0.15F * up;
            }
            case 2 -> {
                // body roll: the wave runs from the chest to the hips, the arms roll in front of her
                float w = Mth.sin(beat * 0.5F);
                body.xRot = w * 0.2F;
                head.xRot = -w * 0.25F;
                rightArm.xRot = -1.1F + Mth.sin(beat) * 0.45F;
                leftArm.xRot = -1.1F + Mth.sin(beat + Mth.PI) * 0.45F;
                rightArm.yRot = -0.3F;
                leftArm.yRot = 0.3F;
                rightLeg.xRot = -w * 0.15F;
                leftLeg.xRot = -w * 0.15F;
            }
            case 3 -> {
                // spins: arms open wide while she turns, then a pose
                float f = flare(b);
                rightArm.zRot = 0.3F + f * 1.0F;
                leftArm.zRot = -0.3F - f * 1.0F;
                rightArm.xRot = -0.2F - (1.0F - f) * 1.2F * Math.max(0.0F, Mth.sin((b % 4.0F - 2.0F) * Mth.PI * 0.5F));
                leftArm.xRot = -0.2F;
                head.xRot = -0.1F;
            }
            case 4 -> {
                // shoulder shimmy, hands on the hips
                float sh = Mth.sin(b * Mth.PI * 4.0F);
                body.yRot = sh * 0.12F;
                rightArm.xRot = 0.15F;
                rightArm.yRot = 0.35F + sh * 0.12F;
                rightArm.zRot = 0.8F;
                leftArm.xRot = 0.15F;
                leftArm.yRot = -0.35F + sh * 0.12F;
                leftArm.zRot = -0.8F;
                head.zRot = -sh * 0.05F;
                rightLeg.xRot = s * 0.12F;
                leftLeg.xRot = -s * 0.12F;
            }
            case 5 -> {
                // steps on the beat, arm punches to the front and to the sky, in turn
                boolean even = ((int) b) % 2 == 0;
                float hit = Math.abs(s);
                rightArm.xRot = even ? -1.55F - hit * 0.9F : -0.4F;
                leftArm.xRot = even ? -0.4F : -1.55F - hit * 0.9F;
                rightArm.zRot = 0.1F;
                leftArm.zRot = -0.1F;
                rightLeg.xRot = even ? -0.35F * hit : 0.15F;
                leftLeg.xRot = even ? 0.15F : -0.35F * hit;
                body.yRot = (even ? 0.2F : -0.2F) * hit;
                head.xRot = 0.1F * hit;
            }
            default -> {
                // the last figure: hips again, the big double spin, and the arms up to finish
                float end = ease((b - 40.0F) / 1.5F);
                body.zRot = -s * 0.1F * (1.0F - end);
                rightLeg.zRot = Math.max(0.0F, s) * 0.12F * (1.0F - end);
                leftLeg.zRot = Math.min(0.0F, s) * 0.12F * (1.0F - end);
                float f = flare(b);
                rightArm.zRot = 0.3F + f * 1.0F + end * 0.3F;
                leftArm.zRot = -0.3F - f * 1.0F - end * 0.3F;
                rightArm.xRot = -0.3F - end * 2.6F;
                leftArm.xRot = -0.3F - end * 2.6F;
                head.xRot = -0.25F * end;
            }
        }
    }
}
