package dev.behemothmoon.heritage;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * v2.37.0 - what a heritage sends through the air: Korvath's hammer (it goes, strikes, and comes back to the hand), the sword's
 * crescent of fire, an arrow of the Bow of the Three Stars (it turns towards its prey, five degrees a tick at most).
 */
public final class Trait extends Projectile {
    public static final int MARTEAU = 0, CROISSANT = 1, FLECHE = 2, GRANDE = 3;
    private static final EntityDataAccessor<Byte> SORTE = SynchedEntityData.defineId(Trait.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> REVIENT = SynchedEntityData.defineId(Trait.class, EntityDataSerializers.BOOLEAN);
    private static final double VITE = 1.5, FLECHE_VITE = 2.6;
    /** How far the great arrow goes before it opens (blocks). */
    private static final double OUVRE = 7;

    private final Set<Integer> touches = new HashSet<>();
    private float coup;
    /** v2.46.0 - thrown by a spell: the spell does the harm itself. */
    java.util.function.Consumer<LivingEntity> parSort;
    private boolean feu;
    private Vec3 depart = Vec3.ZERO;
    private Entity proie;
    private net.minecraft.world.item.ItemStack munition = net.minecraft.world.item.ItemStack.EMPTY;

    public Trait(EntityType<? extends Trait> t, Level l) {
        super(t, l);
        noPhysics = true;
    }

    private static Trait neuf(ServerPlayer p, int kind, Vec3 at, Vec3 dir, double speed) {
        Trait t = new Trait(Heritages.TRAIT.get(), p.level());
        t.setOwner(p);
        t.entityData.set(SORTE, (byte) kind);
        t.moveTo(at.x, at.y - 0.3, at.z, p.getYRot(), p.getXRot());
        t.depart = at;
        t.setDeltaMovement(dir.normalize().scale(speed));
        t.tourner();
        return t;
    }

    static Trait marteau(ServerPlayer p) {
        Trait t = neuf(p, MARTEAU, p.getEyePosition().add(p.getLookAngle().scale(0.6)), p.getLookAngle(), VITE);
        t.coup = Pouvoirs.LANCE * Pouvoirs.force(p);
        p.level().addFreshEntity(t);
        return t;
    }

    static Trait croissant(ServerPlayer p, Set<Integer> already, float damage) {
        Trait t = neuf(p, CROISSANT, p.getEyePosition().add(p.getLookAngle().scale(1.0)), p.getLookAngle(), 1.0);
        t.touches.addAll(already);
        t.coup = damage;
        p.level().addFreshEntity(t);
        return t;
    }

    /** v2.38.0 - the bow's great arrow: the three are in it. */
    static void grande(ServerPlayer p, Vec3 at, Vec3 dir, LivingEntity prey, float damage, boolean fire, float power, net.minecraft.world.item.ItemStack ammo) {
        Trait t = neuf(p, GRANDE, at, dir, FLECHE_VITE * (0.55 + 0.45 * power));
        t.proie = prey;
        t.coup = damage;
        t.feu = fire;
        t.munition = ammo;
        p.level().addFreshEntity(t);
    }

    /** It opens: three arrows, one in the middle, two that spread and bend back to the prey. */
    private void ouvrir(ServerPlayer p) {
        Vec3 v = getDeltaMovement().normalize(), at = position().add(0, 0.3, 0);
        for (int i = -1; i <= 1; i++) {
            Trait t = neuf(p, FLECHE, at, v.yRot((float) Math.toRadians(-13 * i)).add(0, i == 0 ? 0.02 : 0.05, 0), FLECHE_VITE);
            t.proie = proie;
            t.coup = coup;
            t.feu = feu;
            t.munition = munition;
            t.depart = depart;
            level().addFreshEntity(t);
        }
        level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.6F, 0.6F);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F, 0.7F);
        Pouvoirs.montrer(p, Pouvoirs.OUVRE, net.minecraft.world.InteractionHand.MAIN_HAND, java.util.List.of(), java.util.List.of(at, v));
        discard();
    }

    /** What the arrow carried goes into the wound. */
    private void munition(ServerPlayer p, LivingEntity x) {
        for (var e : net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(munition)) {
            if (e.getEffect().isInstantenous()) {
                e.getEffect().applyInstantenousEffect(this, p, x, e.getAmplifier(), 1.0);
            } else {
                x.addEffect(new net.minecraft.world.effect.MobEffectInstance(e.getEffect(), Math.max(1, munition.is(net.minecraft.world.item.Items.TIPPED_ARROW) ? e.getDuration() / 8 : e.getDuration()), e.getAmplifier()), p);
            }
        }
        if (munition.is(net.minecraft.world.item.Items.SPECTRAL_ARROW)) {
            x.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200), p);
        }
    }

    public int sorte() {
        return entityData.get(SORTE);
    }

    public boolean revient() {
        return entityData.get(REVIENT);
    }

    private void tourner() {
        Vec3 v = getDeltaMovement();
        if (v.lengthSqr() > 1.0E-6) {
            setYRot((float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG));
            setXRot((float) (Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG));
            if (tickCount == 0) {
                yRotO = getYRot();
                xRotO = getXRot();
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SORTE, (byte) 0);
        entityData.define(REVIENT, false);
    }

    @Override
    public void tick() {
        super.tick();
        ServerPlayer p = getOwner() instanceof ServerPlayer s && s.isAlive() && s.level() == level() ? s : null;
        if (!level().isClientSide && p == null) {
            discard();
            return;
        }
        if (!level().isClientSide) {
            switch (sorte()) {
                case MARTEAU -> marteauVole(p);
                case CROISSANT -> croissantVole(p);
                default -> flecheVole(p);
            }
            if (isRemoved()) {
                return;
            }
        } else if (sorte() == CROISSANT && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.FLAME, getX(), getY() + random.nextDouble() * 1.6 - 0.5, getZ(), 0, 0.02, 0);
        }
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        tourner();
    }

    private void marteauVole(ServerPlayer p) {
        Vec3 hand = p.position().add(0, p.getBbHeight() * 0.6, 0);
        if (revient()) {
            Vec3 v = hand.subtract(position());
            if (v.length() < 1.9 || tickCount > 200) {
                Pouvoirs.rattrape(p);
                discard();
                return;
            }
            setDeltaMovement(v.normalize().scale(Math.min(2.4, 1.2 + (tickCount % 100) * 0.05)));
            return;
        }
        HitResult hit = heurt(p);
        if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity x) {
            Pouvoirs.frapper(p, x, damageSources().thrown(this, p), coup, 0.6);
            if (!Pouvoirs.lourd(x)) {
                x.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false), p);
            }
            for (LivingEntity o : Pouvoirs.autour(p, x.position(), 2.5, o -> o != x && Pouvoirs.victime(p, o))) {
                Pouvoirs.frapper(p, o, damageSources().thrown(this, p), coup * Pouvoirs.ONDE_LANCE / Pouvoirs.LANCE, 0.4);
            }
            impact(p, x.position());
        } else if (hit != null) {
            impact(p, hit.getLocation());
        }
        if (hit != null || position().distanceTo(depart) >= 18 || tickCount > 40) {
            entityData.set(REVIENT, true);
        }
    }

    private void impact(ServerPlayer p, Vec3 at) {
        level().playSound(null, at.x, at.y, at.z, Pouvoirs.or("creature.korvath.choc", SoundEvents.ANVIL_LAND), SoundSource.PLAYERS, 1.0F, 1.1F);
        ((ServerLevel) level()).sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.4, at.z, 8, 0.2, 0.2, 0.2, 0);
        Pouvoirs.montrer(p, Pouvoirs.CHOC, net.minecraft.world.InteractionHand.MAIN_HAND, java.util.List.of(26), java.util.List.of(at));
    }

    /** The first thing on this tick's way: a wall, or someone who may be struck. */
    private HitResult heurt(ServerPlayer p) {
        Vec3 a = position().add(0, 0.3, 0), b = a.add(getDeltaMovement());
        BlockHitResult wall = level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            b = wall.getLocation();
        }
        EntityHitResult e = ProjectileUtil.getEntityHitResult(level(), this, a, b, new AABB(a, b).inflate(1.2), x -> !touches.contains(x.getId()) && Pouvoirs.victime(p, x), 0.45F);
        return e != null ? e : wall.getType() == HitResult.Type.MISS ? null : wall;
    }

    private void croissantVole(ServerPlayer p) {
        Vec3 a = position().add(0, 0.3, 0), b = a.add(getDeltaMovement());
        BlockHitResult wall = level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hit = false;
        for (LivingEntity x : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, wall.getType() == HitResult.Type.MISS ? b : wall.getLocation()).inflate(0.8, 1.5, 0.8), x -> !touches.contains(x.getId()) && Pouvoirs.victime(p, x))) {
            touches.add(x.getId());
            if (parSort != null) {
                parSort.accept(x);
                continue;
            }
            if (Pouvoirs.frapper(p, x, damageSources().thrown(this, p), coup, 0.35)) {
                hit = true;
                Pouvoirs.bruler(x, 4);
            }
        }
        if (hit) {
            Pouvoirs.riposte(p);
        }
        if (wall.getType() != HitResult.Type.MISS || tickCount >= 18) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, a.x, a.y, a.z, 16, 0.2, 0.7, 0.2, 0.04);
            discard();
        }
    }

    private void flecheVole(ServerPlayer p) {
        boolean great = sorte() == GRANDE;
        if (great && position().add(0, 0.3, 0).distanceTo(depart) >= OUVRE) {
            ouvrir(p);
            return;
        }
        if (tickCount > 40) {
            discard();
            return;
        }
        if (proie != null && proie.isAlive() && proie.level() == level()) {
            // where the prey will be in a moment; it never turns back
            Vec3 aim = new Vec3(proie.getX(), proie.getY(0.55), proie.getZ()).add(proie.getDeltaMovement().scale(Math.min(4, distanceTo(proie) / FLECHE_VITE)));
            Vec3 v = getDeltaMovement().normalize(), w = aim.subtract(position().add(0, 0.3, 0)).normalize();
            double a = Math.acos(Mth.clamp(v.dot(w), -1, 1)), max = Math.toRadians(great ? 2 : 9);
            if (a > 1.0E-3 && a < Math.PI * 0.6) {
                double k = Math.min(1, max / a), s = Math.sin(a);
                Vec3 n = v.scale(Math.sin((1 - k) * a) / s).add(w.scale(Math.sin(k * a) / s));
                setDeltaMovement(n.normalize().scale(getDeltaMovement().length()));
            }
        }
        HitResult hit = heurt(p);
        if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity x) {
            if (Pouvoirs.frapper(p, x, damageSources().thrown(this, p), great ? coup * 3 : coup, 0)) {
                munition(p, x);
                if (feu) {
                    Pouvoirs.bruler(x, 5);
                }
            }
        }
        if (hit != null) {
            Vec3 at = hit.getLocation();
            level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 0.7F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.CRIMSON_SPORE, at.x, at.y, at.z, 14, 0.15, 0.15, 0.15, 0.05);
            discard();
        }
    }

    @Override
    public void remove(RemovalReason why) {
        super.remove(why);
        if (!level().isClientSide && sorte() == MARTEAU && getOwner() instanceof ServerPlayer p) {
            Pouvoirs.perdu(p);
        }
    }

    /** (Nothing of this is kept with the world: it lives a second or two.) */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource s, float a) {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 96 * 96;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
