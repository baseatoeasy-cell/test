package dev.behemothmoon.creature;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * v2.36.0 - what is left of Korvath and Ysmera when their Lord calls them: a shape of fire that strikes once - his hammer on
 * the ground, her sun ray - and goes out. It cannot be hurt, and leaves nothing.
 */
public final class OmbreDuBras extends BehemoonCreature {
    private static final EntityDataAccessor<Integer> AIMED = SynchedEntityData.defineId(OmbreDuBras.class, EntityDataSerializers.INT);
    /** Born, strikes from, gone (ticks). */
    public static final int RISE = 14, LIFE_K = 60, LIFE_Y = 92;
    private ChefDesLegions master;
    private float aim;

    public OmbreDuBras(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AIMED, -1);
    }

    @Override
    protected void registerGoals() {
    }

    public boolean weaver() {
        return baseSpecies().id.equals("ombre_d_ysmera");
    }

    public LivingEntity aimed() {
        return level().getEntity(entityData.get(AIMED)) instanceof LivingEntity e ? e : null;
    }

    void serve(ChefDesLegions m, LivingEntity t) {
        master = m;
        entityData.set(AIMED, t == null ? -1 : t.getId());
        aim = getYRot();
        yBodyRot = yHeadRot = aim;
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel w)) {
            return;
        }
        if (master == null || !master.isAlive() || tickCount > (weaver() ? LIFE_Y : LIFE_K)) {
            discard();
            return;
        }
        LivingEntity t = aimed();
        String clip = weaver() ? "ysmera.rayon" : "korvath.fracas";
        if (tickCount < RISE) {
            String rest = weaver() ? "ysmera.veille" : "korvath.garde";
            if (!clip().equals(rest)) {
                play(rest, true);
            }
        } else if (!clip().equals(clip)) {
            play(clip, false);
        }
        if (t != null && (weaver() || tickCount < RISE + 9)) {
            aim = Mth.approachDegrees(aim, yawTo(t.position()), weaver() ? 3.2F : 14);
        }
        setYRot(aim);
        yBodyRot = yHeadRot = aim;
        int k = tickCount - RISE;
        if (!weaver() && k == 13) {
            // the hammer: a wave six blocks wide, two and a half ahead of him
            Vec3 c = position().add(Vec3.directionFromRotation(0, aim).scale(2.9));
            BMNetwork.shake(w, c, 18, 2.2F, 12);
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(9, 2.5, 9), master::enemy)) {
                double d = e.position().subtract(c).horizontalDistance() - e.getBbWidth() * 0.5;
                if (d < 8.5) {
                    master.strikeFrom(c, e, d < 3 ? 1.2 : 0.7, 1.0, 0.45, d < 3);
                }
            }
        }
        // her ray (the clip's own window: 25 to 82), one blow every ten ticks, stopped by a wall
        if (weaver() && k >= 25 && k <= 75 && (k - 25) % 10 == 0) {
            Vec3 a = position().add(0, 2.1, 0), b = end(a, Vec3.directionFromRotation(pitchTo(t), aim));
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1), master::enemy)) {
                if (e.getBoundingBox().inflate(0.5).clip(a, b).isPresent()) {
                    master.strikeFrom(a, e, 0.5, 0.1, 0, false);
                }
            }
        }
    }

    public float pitchTo(LivingEntity t) {
        if (t == null) {
            return 0;
        }
        Vec3 v = t.position().add(0, t.getBbHeight() * 0.6, 0).subtract(position().add(0, 2.1, 0));
        return (float) -(Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    /** Where her ray stops. */
    public Vec3 end(Vec3 a, Vec3 dir) {
        Vec3 b = a.add(dir.scale(26));
        var h = level().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        return h.getLocation();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        return LegionBrain.legion(e) || super.isAlliedTo(e);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(weaver() ? 26 : 9);
    }
}
