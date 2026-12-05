package dev.thievestides.client;

import dev.thievestides.entity.Seafarer;
import dev.thievestides.item.FlintlockItem;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.jetbrains.annotations.Nullable;

/**
 * Humanoid with real 3D gear (hats, capes, coat tails, scabbards, holsters, bottles...) and hand-made combat
 * animations: saber cuts, thrusts, spins, aiming and reloading firearms, drinking rum, steering the wheel.
 */
public class SeafarerModel<T extends Mob & Seafarer> extends HumanoidModel<T> {
    private static final int BEARD = 1, PONY = 2, EARRING = 4, FEATHER = 8, ONE_ARM = 32;
    @Nullable private final ModelPart beard, ponytail, earring, feather, feather2, cape, tailBack, tailL, tailR, tailFl, tailFr, sashTail,
            knotR, knotL, sheathed, holstered, bottle, musketBack, scabbard, pack, stump, rags, ragSide, fiddle, bow, lute, luteNeck, swig, swigR;
    private int flags;
    private boolean marineSword;

    public SeafarerModel(ModelPart root) {
        super(root);
        beard = opt(head, "beard");
        ponytail = opt(head, "ponytail");
        earring = opt(head, "earring");
        ModelPart hatPart = first(head, "tricorne", "hat_brim", "bicorne", "beret");
        feather = hatPart == null ? null : opt(hatPart, "feather");
        feather2 = hatPart == null ? null : opt(hatPart, "feather2");
        knotR = opt(head, "knot_tail_r");
        knotL = opt(head, "knot_tail_l");
        cape = opt(body, "cape");
        tailBack = opt(body, "tail_back");
        tailL = opt(body, "tail_l");
        tailR = opt(body, "tail_r");
        tailFl = opt(body, "tail_fl");
        tailFr = opt(body, "tail_fr");
        sashTail = opt(body, "sash_tail");
        scabbard = opt(body, "scabbard");
        sheathed = scabbard == null ? null : opt(scabbard, "sheathed");
        ModelPart holster = opt(body, "holster");
        holstered = holster == null ? null : opt(holster, "holstered");
        bottle = opt(body, "bottle");
        swig = opt(leftArm, "swig");
        swigR = opt(rightArm, "swig_r");
        musketBack = opt(body, "musket_back");
        pack = opt(body, "pack");
        stump = opt(body, "stump");
        fiddle = opt(leftArm, "fiddle");
        bow = opt(rightArm, "bow");
        lute = opt(body, "lute");
        luteNeck = opt(body, "lute_neck");
        rags = opt(body, "rags");
        ragSide = opt(body, "rag_side");
    }

    @Nullable
    private static ModelPart opt(ModelPart parent, String name) {
        return parent.hasChild(name) ? parent.getChild(name) : null;
    }

    @Nullable
    private static ModelPart first(ModelPart parent, String... names) {
        for (String n : names) if (parent.hasChild(n)) return parent.getChild(n);
        return null;
    }

    /** Per-variant extras (beard, ponytail, earring, feather) and the swordsman/rifleman switch of the marines. */
    public void configure(int flags, boolean marineSword) {
        this.flags = flags;
        this.marineSword = marineSword;
    }

    private static void show(@Nullable ModelPart part, boolean visible) {
        if (part != null) part.visible = visible;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Value going a -> b over [t0, t1] of the animation. */
    /** The musicians of the cabaret: at the piano (seated), with the fiddle under the chin, with the lute. */
    /** Dancing to In Da Club (90 bpm): three ways of doing it, picked by who he is. */
    private void dance(int style, float age) {
        float b = age / (20.0F * 60.0F / 90.0F);            // in beats
        float beat = Mth.sin(b * Mth.PI);                     // a half swing per beat
        float bob = Math.abs(beat);
        float bar = Mth.sin(b * Mth.PI * 0.5F);               // a whole swing over two beats
        rightLeg.yRot = leftLeg.yRot = 0.0F;
        switch (style) {
            case 0 -> {
                // the fist in the air on every beat, the other hand on the belt, nodding
                rightArm.xRot = -2.55F - bob * 0.45F;
                rightArm.yRot = -0.1F;
                rightArm.zRot = 0.15F;
                leftArm.xRot = -0.35F;
                leftArm.zRot = -0.45F;
                head.xRot = 0.05F + bob * 0.3F;
                body.zRot = bar * 0.07F;
                rightLeg.xRot = -beat * 0.18F;
                leftLeg.xRot = beat * 0.18F;
            }
            case 1 -> {
                // side steps, the arms swinging bent in front, the shoulders turning
                rightArm.xRot = -0.85F + beat * 0.55F;
                leftArm.xRot = -0.85F - beat * 0.55F;
                rightArm.zRot = 0.2F;
                leftArm.zRot = -0.2F;
                body.yRot = bar * 0.35F;
                head.yRot = bar * 0.25F;
                head.xRot = bob * 0.18F;
                rightLeg.zRot = 0.08F + Math.max(0.0F, bar) * 0.25F;
                leftLeg.zRot = -0.08F + Math.min(0.0F, bar) * 0.25F;
                rightLeg.xRot = leftLeg.xRot = 0.0F;
            }
            default -> {
                // both hands up, waving from side to side
                rightArm.xRot = -2.85F;
                leftArm.xRot = -2.85F;
                rightArm.zRot = 0.25F + bar * 0.35F;
                leftArm.zRot = -0.25F + bar * 0.35F;
                body.zRot = bar * 0.12F;
                head.zRot = bar * 0.1F;
                head.xRot = bob * 0.15F;
                rightLeg.xRot = beat * 0.12F;
                leftLeg.xRot = -beat * 0.12F;
            }
        }
        // the knees give on every beat
        float drop = bob * 1.2F;
        head.y += drop;
        body.y += drop;
        rightArm.y += drop;
        leftArm.y += drop;
    }

    private void musician(int role, float age) {
        float beat = age * 0.31F;
        head.zRot = 0.0F;
        switch (role) {
            case Seafarer.ROLE_PIANO -> {
                rightLeg.xRot = leftLeg.xRot = -1.42F;
                rightLeg.yRot = 0.12F;
                leftLeg.yRot = -0.12F;
                rightArm.xRot = -0.95F + Mth.sin(age * 0.9F) * 0.07F;
                leftArm.xRot = -0.95F + Mth.sin(age * 0.9F + 1.7F) * 0.07F;
                rightArm.yRot = -0.15F + Mth.sin(age * 0.23F) * 0.22F;
                leftArm.yRot = 0.15F + Mth.sin(age * 0.19F + 1.0F) * 0.22F;
                rightArm.zRot = leftArm.zRot = 0.0F;
                head.xRot = 0.3F + Mth.sin(beat) * 0.08F;
                body.yRot = Mth.sin(age * 0.1F) * 0.05F;
            }
            case Seafarer.ROLE_FIDDLE -> {
                leftArm.xRot = -1.55F;
                leftArm.yRot = 0.55F;
                leftArm.zRot = 0.0F;
                rightArm.xRot = -1.15F + Mth.sin(beat * 2.0F) * 0.08F;
                rightArm.yRot = -0.15F + Mth.sin(beat * 2.0F) * 0.45F;
                rightArm.zRot = 0.0F;
                head.yRot = 0.35F;
                head.xRot = 0.15F;
                head.zRot = 0.3F;
                body.yRot = Mth.sin(beat) * 0.06F;
                rightLeg.xRot = 0.0F;
                leftLeg.xRot = Math.max(0.0F, Mth.sin(beat * 2.0F)) * -0.25F;
            }
            default -> {
                leftArm.xRot = -1.0F;
                leftArm.yRot = -0.3F;
                leftArm.zRot = -0.2F;
                rightArm.xRot = -0.55F + Mth.sin(age * 1.1F) * 0.18F;
                rightArm.yRot = -0.5F;
                rightArm.zRot = 0.0F;
                head.xRot = 0.25F + Mth.sin(beat) * 0.08F;
                body.yRot = Mth.sin(beat) * 0.05F;
                rightLeg.xRot = 0.0F;
                leftLeg.xRot = Math.max(0.0F, Mth.sin(beat * 2.0F)) * -0.25F;
            }
        }
    }

    /** The arms and the head at a task of the fortress, looping with the time `a` (its phase differs from man to man). */
    private void activity(int act, float a) {
        switch (act) {
            case dev.thievestides.entity.NavyEntity.ACT_EAT -> {
                // the food to the mouth and back to the table, every two seconds; the other hand on the table
                float c = (a % 40.0F) / 40.0F;
                float up = c < 0.25F ? ease(c / 0.25F) : c < 0.5F ? 1.0F : c < 0.7F ? 1.0F - ease((c - 0.5F) / 0.2F) : 0.0F;
                rightArm.xRot = Mth.lerp(up, -0.75F, -1.95F);
                rightArm.yRot = Mth.lerp(up, -0.1F, 0.45F);
                rightArm.zRot = 0.0F;
                leftArm.xRot = -0.7F;
                leftArm.yRot = 0.2F;
                leftArm.zRot = 0.0F;
                head.xRot = Mth.lerp(up, 0.35F, 0.05F) + Mth.sin(a * 0.9F) * up * 0.04F;
                head.yRot *= 0.3F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_READ -> {
                // the book in both hands, the eyes down on it; a page turned now and then
                float turn = Math.max(0.0F, Mth.sin(a * 0.04F) - 0.9F) * 8.0F;
                rightArm.xRot = -0.95F;
                rightArm.yRot = -0.35F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -0.95F + turn * 0.15F;
                leftArm.yRot = 0.4F - turn * 0.5F;
                leftArm.zRot = 0.0F;
                head.xRot = 0.5F;
                head.yRot = Mth.sin(a * 0.05F) * 0.12F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_MEET -> {
                // bent over the map on the war room's table, a finger on it, now and then pointing out a place
                float point = Math.max(0.0F, Mth.sin(a * 0.035F) - 0.6F) * 2.5F;
                rightArm.xRot = -0.8F - point * 0.45F;
                rightArm.yRot = -0.15F + point * 0.25F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -0.65F;
                leftArm.yRot = 0.35F;
                leftArm.zRot = 0.0F;
                head.xRot = 0.55F - point * 0.3F;
                head.yRot = Mth.sin(a * 0.02F) * 0.25F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_WORK -> {
                // at the bench: the right hand works (the hammer's blows), the left holds the piece
                float blow = Mth.sin(a * 0.3F);
                rightArm.xRot = -1.25F + blow * 0.55F;
                rightArm.yRot = -0.1F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -0.85F;
                leftArm.yRot = 0.35F;
                leftArm.zRot = 0.0F;
                head.xRot = 0.55F;
                head.yRot *= 0.2F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_COOK -> {
                // stirring the pan on the stove, the other hand on its handle
                rightArm.xRot = -0.95F + Mth.cos(a * 0.25F) * 0.12F;
                rightArm.yRot = -0.15F + Mth.sin(a * 0.25F) * 0.2F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -0.7F;
                leftArm.yRot = 0.3F;
                leftArm.zRot = 0.0F;
                head.xRot = 0.45F;
                head.yRot = Mth.sin(a * 0.03F) * 0.15F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_TEACH -> {
                // before the class: the pointer raised to the board, the eyes sweeping the rows, the left hand behind the back
                float sweep = Mth.sin(a * 0.03F);
                float raise = Math.max(0.0F, Mth.sin(a * 0.05F + 1.0F));
                rightArm.xRot = -0.6F - raise * 1.3F;
                rightArm.yRot = -0.2F + sweep * 0.35F;
                rightArm.zRot = 0.0F;
                leftArm.xRot = 0.45F;
                leftArm.yRot = 0.0F;
                leftArm.zRot = -0.15F;
                head.yRot = sweep * 0.45F;
                head.xRot = -0.05F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_SALUTE -> {
                // to attention: the right hand to the brow, the left arm straight down, the chin up
                rightArm.xRot = -2.8F;
                rightArm.yRot = -0.6F;
                rightArm.zRot = -0.05F;
                leftArm.xRot = 0.0F;
                leftArm.yRot = 0.0F;
                leftArm.zRot = -0.04F;
                rightLeg.xRot = 0.0F;
                leftLeg.xRot = 0.0F;
                head.xRot = -0.08F;
            }
            case dev.thievestides.entity.NavyEntity.ACT_CHAT -> {
                // standing at ease, the hands behind the back; now and then a gesture as he speaks
                float talk = Math.max(0.0F, Mth.sin(a * 0.06F) - 0.55F) * 2.2F;
                rightArm.xRot = Mth.lerp(talk, 0.4F, -0.9F + Mth.sin(a * 0.5F) * 0.15F);
                rightArm.yRot = Mth.lerp(talk, 0.0F, -0.3F);
                rightArm.zRot = Mth.lerp(talk, 0.15F, 0.0F);
                leftArm.xRot = 0.4F;
                leftArm.yRot = 0.0F;
                leftArm.zRot = -0.15F;
                head.xRot = Mth.sin(a * 0.11F) * 0.06F;
            }
            default -> {
            }
        }
    }

    private static float key(float p, float t0, float t1, float a, float b) {
        return a + (b - a) * ease((p - t0) / (t1 - t0));
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        ItemStack main = entity.getMainHandItem();
        boolean gun = main.getItem() instanceof FlintlockItem;
        boolean longGun = gun && ((FlintlockItem) main.getItem()).isLong();
        boolean sword = main.getItem() instanceof SwordItem;
        boolean put = entity.isSheathed();
        rightArmPose = main.isEmpty() || (put && (sword || gun)) ? ArmPose.EMPTY : ArmPose.ITEM;
        rightLeg.z = leftLeg.z = 0.0F;
        rightLeg.y = leftLeg.y = 12.0F;
        body.xRot = 0.0F;
        leftArmPose = entity.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        attackTime = 0.0F;
        for (ModelPart part : new ModelPart[]{cape, tailBack, tailL, tailR, tailFl, tailFr, sashTail, knotR, knotL, feather, feather2, rags, ragSide, scabbard}) {
            if (part != null) part.resetPose();
        }
        show(rags, true);
        show(ragSide, true);
        super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);

        // ---- gear that depends on the variant and on what is in the hands
        show(beard, (flags & BEARD) != 0);
        show(ponytail, (flags & PONY) != 0);
        show(earring, (flags & EARRING) != 0);
        show(feather, (flags & FEATHER) != 0);
        show(feather2, (flags & FEATHER) != 0);
        show(sheathed, !sword || put);
        show(holstered, !gun || put);
        show(bottle, entity.hasRum());
        show(musketBack, !longGun);
        boolean oneArm = (flags & ONE_ARM) != 0;
        leftArm.visible = !oneArm;
        show(stump, oneArm);
        if (pack != null) {
            pack.visible = !marineSword;
            show(scabbard, marineSword);
        }

        // ---- cloth: capes and coat tails fly when moving
        float sway = Mth.sin(age * 0.07F);
        if (cape != null) cape.xRot += limbSwingAmount * 0.75F + sway * 0.03F + (riding ? 0.0F : 0.0F);
        if (tailBack != null) tailBack.xRot += limbSwingAmount * 0.45F + sway * 0.02F;
        if (rags != null) rags.xRot += limbSwingAmount * 0.55F + sway * 0.04F;
        if (tailFl != null) tailFl.xRot = Math.min(0.0F, leftLeg.xRot) * 0.8F;
        if (tailFr != null) tailFr.xRot = Math.min(0.0F, rightLeg.xRot) * 0.8F;
        if (tailL != null) tailL.zRot = -limbSwingAmount * 0.12F;
        if (tailR != null) tailR.zRot = limbSwingAmount * 0.12F;
        if (sashTail != null) sashTail.zRot += Mth.cos(limbSwing * 0.6662F) * limbSwingAmount * 0.25F;
        if (knotR != null) knotR.xRot += limbSwingAmount * 0.5F + sway * 0.05F;
        if (knotL != null) knotL.xRot += limbSwingAmount * 0.6F - sway * 0.05F;
        if (feather != null) feather.zRot += sway * 0.05F;
        if (feather2 != null) feather2.zRot -= sway * 0.05F;

        // ---- standing poses
        float p = entity.crew().progress(entity.tickCount, age - entity.tickCount);
        int anim = p < 0.0F ? 0 : entity.crew().anim;
        show(swig, anim == Seafarer.DRINK);             // the bottle in the hand while he drinks
        show(swigR, anim == Seafarer.DRINK);
        int role = entity.isAggressive() ? 0 : entity.role();
        show(fiddle, role == Seafarer.ROLE_FIDDLE);
        show(bow, role == Seafarer.ROLE_FIDDLE);
        show(lute, role == Seafarer.ROLE_LUTE);
        show(luteNeck, role == Seafarer.ROLE_LUTE);
        if (anim == 0 && entity instanceof dev.thievestides.entity.PirateEntity pe && pe.dancing()) {
            show(fiddle, false);
            show(bow, false);
            show(lute, false);
            show(luteNeck, false);
            dance(entity.getId() % 3, age + entity.getId() * 3.7F);
            hat.copyFrom(head);
            return;
        }
        if (role != 0 && anim == 0) {
            musician(role, age);
            hat.copyFrom(head);                 // the hat and the beard follow the head (the overlay is a separate part)
            return;
        }
        if (entity.getVehicle() instanceof ShipEntity ship) {
            rightLeg.xRot = 0.0F;
            leftLeg.xRot = 0.0F;
            rightLeg.yRot = 0.0F;
            leftLeg.yRot = 0.0F;
            if (ship.isHelmsman(entity) && anim == 0 && !entity.isAiming()) {
                float turn = Mth.clamp(ship.wheelTurn(age - entity.tickCount), -1.0F, 1.0F);
                rightArm.xRot = -1.25F - turn * 0.45F;
                leftArm.xRot = -1.25F + turn * 0.45F;
                rightArm.yRot = -0.22F;
                leftArm.yRot = 0.22F;
                rightArm.zRot = 0.0F;
                leftArm.zRot = 0.0F;
                body.yRot = 0.0F;
            } else if (ship.atGun(entity) && anim == 0 && !entity.isAiming()) {
                // both fists on the cascabel of the gun, leaning in
                rightArm.xRot = -0.95F;
                leftArm.xRot = -0.95F;
                rightArm.yRot = -0.32F;
                leftArm.yRot = 0.32F;
                rightArm.zRot = 0.0F;
                leftArm.zRot = 0.0F;
                body.yRot = 0.0F;
            }
        }
        if (gun && !put) {
            if (entity.isAiming()) {
                if (longGun) {
                    // same hold as the vanilla crossbow: the musket's item transform is crossbow-equivalent (tools/gunpose.py)
                    rightArm.xRot = -Mth.HALF_PI + head.xRot + 0.1F;
                    rightArm.yRot = -0.3F + head.yRot;
                    leftArm.xRot = -1.5F + head.xRot;
                    leftArm.yRot = 0.6F + head.yRot;
                } else {
                    rightArm.xRot = -Mth.HALF_PI + head.xRot;
                    rightArm.yRot = -0.1F + head.yRot;
                }
            } else if (longGun) {
                // musket at the low ready, both hands on it
                rightArm.xRot = -1.05F;
                rightArm.yRot = -0.25F;
                leftArm.xRot = -1.15F;
                leftArm.yRot = 0.6F;
            }
        }

        // ---- sword fighting: guard stance between blows, keyframed cuts (MeleeMoves)
        boolean twoHanded = sword && main.getItem() == dev.thievestides.ThievesTides.GREAT_SABER.get()
                && (entity instanceof dev.thievestides.entity.GrandCorsairEntity || entity instanceof dev.thievestides.entity.NavyCommanderEntity);
        boolean melee = MeleeMoves.has(anim);
        if (sword && !put && (melee || entity.isAggressive())) {
            float[] pose = melee ? MeleeMoves.sample(anim, p, twoHanded) : (twoHanded ? MeleeMoves.GUARD_2H : MeleeMoves.GUARD_1H);
            float moving = Mth.clamp(limbSwingAmount * 2.5F, 0.0F, 1.0F);
            float breathe = Mth.sin(age * 0.09F) * 0.04F;
            rightArm.xRot = pose[0] + breathe;
            rightArm.yRot = pose[1];
            rightArm.zRot = pose[2];
            leftArm.xRot = pose[3] + (twoHanded ? breathe : 0.0F);
            leftArm.yRot = pose[4];
            leftArm.zRot = pose[5];
            float bodyY = pose[6];
            body.xRot = pose[7];
            head.xRot += pose[7] * 0.6F;
            if (!(entity.getVehicle() instanceof ShipEntity)) {
                rightLeg.xRot = Mth.lerp(melee ? 0.85F : 1.0F - moving, rightLeg.xRot, pose[8]);
                leftLeg.xRot = Mth.lerp(melee ? 0.85F : 1.0F - moving, leftLeg.xRot, pose[9]);
                if (body.xRot != 0.0F) {
                    // lean from the hips: keep the legs under the body
                    rightLeg.z = leftLeg.z = Mth.sin(body.xRot) * 12.0F;
                    rightLeg.y = leftLeg.y = 12.0F * Mth.cos(body.xRot);
                }
            }
            twist(bodyY);
            if (twoHanded) {
                // second hand on the grip: follow the right hand
                leftArm.xRot = rightArm.xRot + pose[3];
                leftArm.yRot = rightArm.yRot + pose[4];
                leftArm.zRot = rightArm.zRot + pose[5];
            }
        }

        // ---- (05/12) the garrison at its tasks: loops of the arms and the head (NavyEntity.ACT_*)
        if (anim == 0 && !entity.isAggressive() && entity instanceof dev.thievestides.entity.NavyEntity ne && ne.activity() != 0) {
            activity(ne.activity(), age + entity.getId() * 13.0F);
        }

        // ---- one-shot animations
        switch (melee ? 0 : anim) {
            case Seafarer.SLASH_R -> {
                float twist = p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, -0.45F) : p < 0.62F ? key(p, 0.4F, 0.62F, -0.45F, 0.55F) : key(p, 0.62F, 1.0F, 0.55F, 0.0F);
                twist(twist);
                rightArm.xRot = p < 0.4F ? key(p, 0.0F, 0.4F, rightArm.xRot, -2.5F) : p < 0.62F ? key(p, 0.4F, 0.62F, -2.5F, -0.55F) : key(p, 0.62F, 1.0F, -0.55F, -0.2F);
                rightArm.yRot += p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, -0.5F) : p < 0.62F ? key(p, 0.4F, 0.62F, -0.5F, -0.9F) : key(p, 0.62F, 1.0F, -0.9F, 0.0F);
                rightArm.zRot = p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, 0.6F) : key(p, 0.4F, 1.0F, 0.6F, 0.0F);
                leftArm.xRot = 0.35F * Mth.sin(p * Mth.PI);
            }
            case Seafarer.SLASH_L -> {
                float twist = p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, 0.5F) : p < 0.62F ? key(p, 0.4F, 0.62F, 0.5F, -0.5F) : key(p, 0.62F, 1.0F, -0.5F, 0.0F);
                twist(twist);
                rightArm.xRot = p < 0.4F ? key(p, 0.0F, 0.4F, rightArm.xRot, -1.5F) : p < 0.62F ? key(p, 0.4F, 0.62F, -1.5F, -1.25F) : key(p, 0.62F, 1.0F, -1.25F, -0.2F);
                rightArm.yRot += p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, -1.2F) : p < 0.62F ? key(p, 0.4F, 0.62F, -1.2F, 0.7F) : key(p, 0.62F, 1.0F, 0.7F, 0.0F);
                leftArm.xRot = 0.3F * Mth.sin(p * Mth.PI);
            }
            case Seafarer.OVERHEAD -> {
                rightArm.xRot = p < 0.45F ? key(p, 0.0F, 0.45F, rightArm.xRot, -3.0F) : p < 0.65F ? key(p, 0.45F, 0.65F, -3.0F, -0.5F) : key(p, 0.65F, 1.0F, -0.5F, -0.2F);
                rightArm.zRot = 0.15F * Mth.sin(p * Mth.PI);
                leftArm.xRot = p < 0.45F ? key(p, 0.0F, 0.45F, 0.0F, -0.6F) : key(p, 0.45F, 1.0F, -0.6F, 0.0F);
                head.xRot += p < 0.45F ? key(p, 0.0F, 0.45F, 0.0F, -0.2F) : key(p, 0.45F, 1.0F, 0.15F, 0.0F);
            }
            case Seafarer.THRUST, Seafarer.LUNGE -> {
                float twist = p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, -0.35F) : p < 0.6F ? key(p, 0.4F, 0.6F, -0.35F, 0.35F) : key(p, 0.6F, 1.0F, 0.35F, 0.0F);
                twist(twist);
                rightArm.xRot = p < 0.4F ? key(p, 0.0F, 0.4F, rightArm.xRot, -0.5F) : p < 0.6F ? key(p, 0.4F, 0.6F, -0.5F, -1.55F) : key(p, 0.6F, 1.0F, -1.55F, -0.3F);
                rightArm.yRot += p < 0.4F ? key(p, 0.0F, 0.4F, 0.0F, -0.5F) : key(p, 0.4F, 1.0F, -0.5F, 0.0F);
                if (longGun) {
                    leftArm.xRot = rightArm.xRot;
                    leftArm.yRot = 0.5F;
                } else {
                    leftArm.xRot = 0.5F * Mth.sin(p * Mth.PI);
                }
                if (anim == Seafarer.LUNGE) {
                    rightLeg.xRot = -0.7F * Mth.sin(p * Mth.PI);
                    leftLeg.xRot = 0.6F * Mth.sin(p * Mth.PI);
                }
            }
            case Seafarer.SPIN -> {
                rightArm.xRot = -1.45F;
                rightArm.yRot = -1.0F * Mth.sin(p * Mth.PI);
                rightArm.zRot = 0.2F;
                leftArm.xRot = -0.4F;
                leftArm.zRot = -0.5F;
            }
            case Seafarer.SHOOT -> {
                float kick = Mth.sin(p * Mth.PI) * 0.45F;
                rightArm.xRot -= kick;
                if (longGun) leftArm.xRot -= kick;
            }
            case Seafarer.RELOAD -> {
                float in = Math.min(1.0F, p * 5.0F) * Math.min(1.0F, (1.0F - p) * 5.0F);
                rightArm.xRot = Mth.lerp(in, rightArm.xRot, -0.85F);
                rightArm.yRot = Mth.lerp(in, rightArm.yRot, -0.45F);
                leftArm.xRot = Mth.lerp(in, leftArm.xRot, -1.25F + Mth.sin(p * Mth.PI * 6.0F) * 0.28F);
                leftArm.yRot = Mth.lerp(in, leftArm.yRot, 0.75F);
                head.xRot = Mth.lerp(in, head.xRot, 0.4F);
            }
            case Seafarer.DRINK -> {
                float in = Math.min(1.0F, p * 4.0F) * Math.min(1.0F, (1.0F - p) * 6.0F);
                if ((flags & ONE_ARM) != 0) {
                    // the only hand left: bottle in the sword hand, head thrown back
                    rightArm.xRot = Mth.lerp(in, rightArm.xRot, -2.15F + Mth.sin(p * Mth.PI * 5.0F) * 0.06F);
                    rightArm.yRot = Mth.lerp(in, rightArm.yRot, -0.45F);
                    rightArm.zRot = Mth.lerp(in, rightArm.zRot, -0.1F);
                    head.xRot = Mth.lerp(in, head.xRot, -0.5F);
                    head.yRot = Mth.lerp(in, head.yRot, 0.0F);
                    break;
                }
                leftArm.xRot = Mth.lerp(in, leftArm.xRot, -2.15F + Mth.sin(p * Mth.PI * 5.0F) * 0.06F);
                leftArm.yRot = Mth.lerp(in, leftArm.yRot, 0.45F);
                leftArm.zRot = Mth.lerp(in, leftArm.zRot, 0.1F);
                head.xRot = Mth.lerp(in, head.xRot, -0.5F);
                head.yRot = Mth.lerp(in, head.yRot, 0.0F);
            }
            case Seafarer.RALLY -> {
                float in = Math.min(1.0F, p * 4.0F) * Math.min(1.0F, (1.0F - p) * 4.0F);
                rightArm.xRot = Mth.lerp(in, rightArm.xRot, -2.9F + Mth.sin(p * Mth.PI * 4.0F) * 0.12F);
                rightArm.zRot = Mth.lerp(in, rightArm.zRot, 0.25F);
                head.xRot = Mth.lerp(in, head.xRot, -0.3F);
            }
            default -> {
            }
        }
        if (riding && entity instanceof dev.thievestides.entity.CopixEntity) throne(age);
        hat.copyFrom(head);
    }

    /**
     * Copix on his throne (SeatEntity puts his thighs on the cushion): settled back against it, the legs out to his
     * footstool and a little apart, the hand on his knee; what hangs from his belt is laid along his thigh or under him.
     */
    private void throne(float age) {
        float breathe = Mth.sin(age * 0.06F);
        body.xRot = 0.0F;
        body.yRot = 0.0F;
        body.zRot = 0.0F;
        rightLeg.xRot = -1.4F;
        leftLeg.xRot = -1.4F;
        rightLeg.yRot = 0.16F;
        leftLeg.yRot = -0.16F;
        rightLeg.zRot = 0.0F;
        leftLeg.zRot = 0.0F;
        rightArm.xRot = -0.62F + breathe * 0.02F;
        rightArm.yRot = 0.1F;
        rightArm.zRot = -0.04F;
        leftArm.xRot = -0.88F;
        leftArm.yRot = -0.1F;
        leftArm.zRot = -0.12F;
        if (scabbard != null) {
            scabbard.xRot = -1.36F;
            scabbard.zRot = -0.08F;
        }
        if (sashTail != null) sashTail.xRot = -1.35F;
        show(rags, false);
        show(ragSide, false);
    }

    /** Turns the shoulders like a vanilla swing does: the arms follow the body. */
    private void twist(float angle) {
        body.yRot = angle;
        rightArm.z = Mth.sin(angle) * 5.0F;
        rightArm.x = -Mth.cos(angle) * 5.0F;
        leftArm.z = -Mth.sin(angle) * 5.0F;
        leftArm.x = Mth.cos(angle) * 5.0F;
        rightArm.yRot += angle;
        leftArm.yRot += angle;
    }
}
