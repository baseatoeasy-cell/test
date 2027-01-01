package dev.behemothmoon.entity;

import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The Crescent traveller mage: an old astral mage. He follows the explorer; in a fight he keeps his distance and hurls
 * astral bolts (a volley of three every third cast), blinks away from whoever comes too close, and mends the explorer's
 * wounds. If the explorer falls, he fights on, then vanishes into another world.
 */
public class CrescentMage extends TravellerMob {

    public static final byte EVENT_CAST = 92;

    public final AnimationState castState = new AnimationState();

    /** How far from the explorer he lets himself be, in a fight. */
    private static final double GUARD_RANGE = 6.0;

    private int castCooldown = 20;
    /** The cast under way: whom it aims at, ticks before the bolt leaves, ticks he keeps the staff on the target. */
    @javax.annotation.Nullable
    private LivingEntity aimed;
    private int castDelay;
    private int aimTicks;
    private int casts;
    private int blinkCooldown;
    private int healCooldown = 100;
    /** The explorer fell: once the fight is over, he leaves this world. */
    private int mourning = -1;

    public CrescentMage(EntityType<? extends CrescentMage> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 280.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected int dialogueKind() {
        return 3;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new CombatGoal());
        goalSelector.addGoal(4, new FollowPartnerGoal());
        // he only travels on his own if he has lost the explorer: otherwise he walks at his side
        goalSelector.addGoal(5, new TravelGoal(0.5) {
            @Override
            public boolean canUse() {
                return partner() == null && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, TravellerMob.class));
        addDefenceGoals(2);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    /** An old man's voice. */
    @Override
    public float getVoicePitch() {
        return 0.82F + (random.nextFloat() - 0.5F) * 0.08F;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            // his ward of starlight rings as it cracks
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.0F, 0.6F + random.nextFloat() * 0.2F);
        }
        return hurt;
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        enforceMaxHealth(280.0); // the saved attribute of an older version must not win
    }

    /** The explorer fell. */
    void mourn() {
        mourning = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (random.nextInt(3) == 0) {
                // the rune-stones shed astral sparks
                double a = (tickCount * 0.105) + random.nextInt(3) * Mth.TWO_PI / 3.0;
                level().addParticle(ParticleTypes.END_ROD, getX() + Math.cos(a) * 0.7, getY() + 1.0, getZ() + Math.sin(a) * 0.7, 0, 0.01, 0);
            }
            return;
        }
        if (aimTicks > 0) {
            aimTicks--;
            getNavigation().stop();
            if (aimed != null && aimed.isAlive()) {
                face(aimed); // keeps the staff on the enemy while it points
            }
        }
        if (castDelay > 0 && --castDelay == 0 && aimed != null && aimed.isAlive()) {
            fire(aimed);
        }
        if (blinkCooldown > 0) {
            blinkCooldown--;
        }
        if (healCooldown > 0) {
            healCooldown--;
        }
        LivingEntity target = getTarget();
        if (target != null && blinkCooldown == 0 && distanceToSqr(target) < 3.5 * 3.5) {
            blink(target);
        }
        TravellerMob partner = partner();
        if (healCooldown == 0 && partner != null && partner.getHealth() < partner.getMaxHealth() * 0.7F && distanceToSqr(partner) < 20 * 20) {
            mend(partner);
        }
        if (chezLui() != null) {
            veiller((ServerLevel) level(), target);
        }
        if (chezLui() == null && mourning >= 0 && target == null && ++mourning > 60) {
            leaveTheWorld();
        }
    }

    // ------------------------------------------------------------------ v2.51.0: the mages who guard a place (Alexandre, 01/01)

    private int voile, voileCooldown;
    private Vec3 voileAt;
    /** How wide the veil of moonlight is. */
    private static final double VOILE = 6.0;

    /** Someone needs him: he is there at once, a few steps from the danger. */
    public void appeler(LivingEntity danger) {
        if (!(level() instanceof ServerLevel server) || chezLui() == null || danger.blockPosition().distSqr(chezLui()) > 52 * 52) {
            return;
        }
        if (distanceToSqr(danger) > 14 * 14) {
            for (int i = 0; i < 24; i++) {
                double a = random.nextDouble() * Math.PI * 2, d = 7 + random.nextDouble() * 5;
                BlockPos p = BlockPos.containing(danger.getX() + Math.cos(a) * d, danger.getY() + 3, danger.getZ() + Math.sin(a) * d);
                boolean fait = false;
                for (int dy = 0; dy < 7 && !fait; dy++) {
                    BlockPos q = p.below(dy);
                    if (standable(server, q)) {
                        server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0, getZ(), 40, 0.3, 0.8, 0.3, 0.1);
                        teleportTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                        getNavigation().stop();
                        server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0, getZ(), 40, 0.3, 0.8, 0.3, 0.1);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.4F);
                        fait = true;
                    }
                }
                if (fait) {
                    break;
                }
            }
        }
        if (canAttack(danger)) {
            setTarget(danger);
        }
    }

    /** The veil against arrows and spells, the wounded of the camp, the stones to fill again at night. */
    private void veiller(ServerLevel server, LivingEntity target) {
        if (voileCooldown > 0) {
            voileCooldown--;
        }
        if (voile > 0) {
            voile--;
            if (voile % 3 == 0) {
                for (int i = 0; i < 14; i++) {
                    double a = random.nextDouble() * Math.PI * 2, h = random.nextDouble(), r = Math.sqrt(1 - h * h) * VOILE;
                    server.sendParticles(i % 4 == 0 ? ParticleTypes.END_ROD : VIOLET, voileAt.x + Math.cos(a) * r, voileAt.y + h * VOILE, voileAt.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
            for (net.minecraft.world.entity.projectile.Projectile p : server.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,
                    new net.minecraft.world.phys.AABB(voileAt, voileAt).inflate(VOILE + 1.5), p -> !(p.getOwner() instanceof TravellerMob))) {
                double d = p.position().distanceTo(voileAt), dans = p.position().add(p.getDeltaMovement()).distanceTo(voileAt);
                boolean amie = p.getOwner() instanceof Player j && target != j;
                if (!amie && dans < VOILE && d > VOILE - 2.5) {
                    server.sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY(), p.getZ(), 10, 0.1, 0.1, 0.1, 0.2);
                    server.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.NEUTRAL, 1.2F, 1.4F);
                    p.discard();
                }
            }
        } else if (voileCooldown == 0 && target != null && tickCount % 10 == 0 && (getHealth() < getMaxHealth() * 0.8F || target.distanceToSqr(this) > 8 * 8)) {
            voile = 200;
            voileCooldown = 1200;
            voileAt = position();
            level().broadcastEntityEvent(this, EVENT_CAST);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 1.0F, 1.7F);
        }
        if (healCooldown == 0 && tickCount % 20 == 0) {
            for (LivingEntity l : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16, 6, 16), dev.behemothmoon.batir.Gardes::desLeurs)) {
                if (l != this && l.isAlive() && l.getHealth() < l.getMaxHealth() * 0.7F) {
                    mend(l);
                    break;
                }
            }
        }
        if (target == null && tickCount % 100 == 0 && server.isNight()) {
            BlockPos p = dev.behemothmoon.batir.Gardes.aRecharger(server, blockPosition(), 24);
            if (p != null) {
                if (p.distSqr(blockPosition()) < 4 * 4) {
                    level().broadcastEntityEvent(this, EVENT_CAST);
                    dev.behemothmoon.batir.Gardes.recharger(server, p);
                } else {
                    getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.7);
                }
            }
        }
    }

    /** Vanishes in a flash of violet light and reappears a little farther away. */
    private void blink(LivingEntity from) {
        ServerLevel server = (ServerLevel) level();
        TravellerMob partner = partner();
        Vec3 centre = partner != null ? partner.position() : position();
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            // beside the explorer if he is here (to guard him), otherwise a little farther away
            double d = partner != null ? 2.5 + random.nextDouble() * 2.5 : 7.0 + random.nextDouble() * 5.0;
            BlockPos pos = BlockPos.containing(centre.x + Math.cos(a) * d, centre.y + 2, centre.z + Math.sin(a) * d);
            for (int dy = 0; dy < 6; dy++) {
                BlockPos p = pos.below(dy);
                if (standable(server, p) && from.distanceToSqr(Vec3.atBottomCenterOf(p)) > 25.0) {
                    server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0, getZ(), 40, 0.3, 0.8, 0.3, 0.1);
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.4F);
                    teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    getNavigation().stop();
                    server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0, getZ(), 40, 0.3, 0.8, 0.3, 0.1);
                    blinkCooldown = 100;
                    return;
                }
            }
        }
        blinkCooldown = 40;
    }

    /** Closes the explorer's wounds: a thread of light between them. */
    private void mend(LivingEntity partner) {
        ServerLevel server = (ServerLevel) level();
        face(partner); // the staff points at the explorer
        aimTicks = 14;
        aimed = null;
        partner.heal(50.0F);
        Vec3 from = position().add(0, 1.6, 0);
        Vec3 to = partner.position().add(0, 1.0, 0);
        for (int i = 0; i <= 20; i++) {
            Vec3 p = from.lerp(to, i / 20.0);
            server.sendParticles(VIOLET, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        server.sendParticles(ParticleTypes.HAPPY_VILLAGER, to.x, to.y, to.z, 12, 0.4, 0.6, 0.4, 0.0);
        server.playSound(null, partner.getX(), partner.getY(), partner.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.5F, 0.8F);
        level().broadcastEntityEvent(this, EVENT_CAST);
        healCooldown = 200;
    }

    /** Astral bolts: one, or a volley of three every third cast. */
    private void cast(LivingEntity target) {
        // the staff is swung back, then levelled at the enemy: the bolt leaves the orb when it points (CAST, 0.45 s)
        level().broadcastEntityEvent(this, EVENT_CAST);
        aimed = target;
        castDelay = 9;
        aimTicks = 17;
        face(target);
        getNavigation().stop();
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0F, 1.4F);
    }

    /** The bolts leave the orb at the end of the levelled staff. */
    private void fire(LivingEntity target) {
        ServerLevel server = (ServerLevel) level();
        casts++;
        int volley = casts % 3 == 0 ? 3 : 1;
        Vec3 orb = orbPosition();
        Vec3 aim = target.getEyePosition().subtract(0.0, 0.3, 0.0).subtract(orb).normalize();
        for (int i = 0; i < volley; i++) {
            AstralBolt bolt = ModEntities.ASTRAL_BOLT.get().create(server);
            if (bolt == null) {
                continue;
            }
            float spread = volley == 1 ? 0.0F : (i - 1) * 14.0F;
            Vec3 dir = aim.yRot(spread * Mth.DEG_TO_RAD);
            bolt.setOwner(this);
            bolt.setTarget(target);
            bolt.moveTo(orb.x, orb.y, orb.z, 0.0F, 0.0F);
            bolt.setDeltaMovement(dir.scale(AstralBolt.SPEED));
            server.addFreshEntity(bolt);
        }
        server.sendParticles(VIOLET, orb.x, orb.y, orb.z, 12, 0.15, 0.15, 0.15, 0.0);
        server.sendParticles(ParticleTypes.END_ROD, orb.x, orb.y, orb.z, 6, 0.05, 0.05, 0.05, 0.06);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.2F, 1.3F);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    /** Where the orb of the staff is when it points ahead (right hand, chest height, a staff's length in front). */
    private Vec3 orbPosition() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        return position().add(forward.scale(2.2)).add(right.scale(0.35)).add(0.0, 1.35, 0.0);
    }

    /** Turns his whole body toward this entity (to point the staff at it). */
    private void face(net.minecraft.world.entity.Entity entity) {
        float yaw = (float) (Mth.atan2(entity.getZ() - getZ(), entity.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_CAST) {
            castState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    /** Keeps his distance from the enemy, closes in when he cannot see it, casts. */
    private class CombatGoal extends Goal {
        CombatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            double d = distanceTo(target);
            boolean sees = hasLineOfSight(target);
            TravellerMob partner = partner();
            if (aimTicks > 0) {
                // he stands still while he aims
            } else if (partner != null && distanceToSqr(partner) > GUARD_RANGE * GUARD_RANGE) {
                // he protects the explorer: back to his side first
                if (tickCount % 5 == 0) {
                    getNavigation().moveTo(partner, 1.2);
                }
            } else if (d < 5.0) {
                if (getNavigation().isDone()) {
                    // step back from the enemy, but never away from the explorer
                    Vec3 away = DefaultRandomPos.getPosAway(CrescentMage.this, 6, 3, target.position());
                    if (away != null && (partner == null || partner.position().distanceToSqr(away) < GUARD_RANGE * GUARD_RANGE)) {
                        getNavigation().moveTo(away.x, away.y, away.z, 1.1);
                    }
                }
            } else if (partner == null && (d > 14.0 || !sees)) {
                getNavigation().moveTo(target, 0.9);
            } else if (partner != null && !sees && tickCount % 10 == 0) {
                getNavigation().moveTo(partner, 1.0); // no line of sight: stay with him, the enemy will come
            } else if (sees) {
                getNavigation().stop();
            }
            if (castCooldown > 0) {
                castCooldown--;
            } else if (sees && d < 28.0 && aimTicks == 0) {
                cast(target);
                castCooldown = 34;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Walks with the explorer; catches up by magic if left too far behind. */
    private class FollowPartnerGoal extends Goal {
        FollowPartnerGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            TravellerMob partner = partner();
            return getTarget() == null && !isListening() && partner != null && distanceToSqr(partner) > 3.5 * 3.5;
        }

        @Override
        public boolean canContinueToUse() {
            TravellerMob partner = partner();
            return getTarget() == null && !isListening() && partner != null && distanceToSqr(partner) > 2.2 * 2.2;
        }

        @Override
        public void tick() {
            TravellerMob partner = partner();
            if (partner == null) {
                return;
            }
            if (distanceToSqr(partner) > 14 * 14) {
                BlockPos p = partner.blockPosition();
                if (standable(level(), p)) {
                    teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                }
                return;
            }
            if (tickCount % 5 == 0) {
                getNavigation().moveTo(partner, distanceToSqr(partner) > 6 * 6 ? 1.0 : 0.75);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
