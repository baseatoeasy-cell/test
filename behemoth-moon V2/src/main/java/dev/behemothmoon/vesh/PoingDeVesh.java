package dev.behemothmoon.vesh;

import dev.behemothmoon.kharzuul.Sorts;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Khar'Zuul's fist out of a door in the sky. The ground shows where it will fall, two seconds before; it breaks no block. The moon throws it
 * at whoever it holds; the Hand of Vesh throws it for whoever carries it.
 */
public final class PoingDeVesh extends Entity {

    /** Ticks: the door opens, the blow, the fist goes back up, gone. */
    public static final int PORTE = 12, COUP = 40, REMONTE = 56, FIN = 76;
    /** The door above the ground, how many times his own size. */
    public static final double HAUT = 11.6;
    public static final float TAILLE = 2.7F;
    private static final double RAYON = 5.2;
    private static final EntityDataAccessor<Boolean> ALLIE = SynchedEntityData.defineId(PoingDeVesh.class, EntityDataSerializers.BOOLEAN);

    private Player maitre;
    private float degats = 80;

    public PoingDeVesh(EntityType<? extends PoingDeVesh> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** At a point of the ground; for whom (null: the moon itself). */
    static void tomber(ServerLevel w, Vec3 c, Player maitre, float degats) {
        PoingDeVesh p = new PoingDeVesh(VeshRegistre.POING.get(), w);
        p.moveTo(c.x, c.y, c.z, w.random.nextFloat() * 360, 0);
        p.maitre = maitre;
        p.degats = degats;
        p.entityData.set(ALLIE, maitre != null);
        w.addFreshEntity(p);
        Sorts.envoyer(w, c, Sorts.MARQUE, RAYON, COUP);
        Siege.son(w, c.add(0, 6, 0), "creature.khar_zuul.portail", 5.0F, 0.7F);
    }

    public boolean allie() {
        return entityData.get(ALLIE);
    }

    /** How far out of the door the fist is: 0 inside, 1 on the ground. */
    public float sorti(float partial) {
        float t = tickCount + partial;
        if (t < COUP) {
            float a = Mth.clamp((t - PORTE) / 14, 0, 1), b = Mth.clamp((t - (COUP - 7)) / 7, 0, 1);
            return 0.42F * a * a * (3 - 2 * a) - 0.10F * Mth.sin(Mth.PI * Mth.clamp((t - (COUP - 14)) / 9, 0, 1)) + 0.58F * b * b * b;
        }
        float c = Mth.clamp((t - REMONTE) / (FIN - 5 - REMONTE), 0, 1);
        return 1 - c * c * (3 - 2 * c);
    }

    /** How wide the door is. */
    public float porte(float partial) {
        float t = tickCount + partial, a = Mth.clamp(t / PORTE, 0, 1), b = Mth.clamp((FIN - t) / 6, 0, 1);
        return a * a * (3 - 2 * a) * b;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ALLIE, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel w)) {
            return;
        }
        if (tickCount == COUP - 7) {
            Siege.son(w, position().add(0, 5, 0), "creature.khar_zuul.elan", 4.0F, 0.7F);
        }
        if (tickCount == COUP) {
            frapper(w);
        }
        if (tickCount >= FIN) {
            discard();
        }
    }

    private void frapper(ServerLevel w) {
        Vec3 c = position();
        Sorts.envoyer(w, c, Sorts.IMPACT, 1.7);
        Sorts.envoyer(w, c, Sorts.ONDE, 16, 8.5, 1.8);
        BMNetwork.shake(w, c, 44, 1.8F, 18);
        Siege.son(w, c, "creature.khar_zuul.poing", 5.0F, 0.65F);
        DamageSource s = maitre != null ? damageSources().indirectMagic(this, maitre) : damageSources().source(net.minecraft.world.damagesource.DamageTypes.MOB_PROJECTILE, this);
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(RAYON + 1, 6, RAYON + 1), LivingEntity::isAlive)) {
            if (maitre != null ? e == maitre || e instanceof Player p && !maitre.canHarmPlayer(p) || maitre.isAlliedTo(e) || e instanceof net.minecraft.world.entity.OwnableEntity o && maitre.getUUID().equals(o.getOwnerUUID())
                    : LuneVesh.tient(e) || e instanceof Player p && (p.isCreative() || p.isSpectator()) || !(e instanceof Player)) {
                continue;
            }
            double dx = e.getX() - c.x, dz = e.getZ() - c.z, d = Math.max(0, Math.sqrt(dx * dx + dz * dz) - e.getBbWidth() / 2);
            if (d > RAYON || e.getY() > c.y + 5.5) {
                continue;
            }
            float k = d < 2.6 ? 1 : (float) Mth.lerp((d - 2.6) / (RAYON - 2.6), 0.85, 0.45);
            e.invulnerableTime = 0;
            if (e.hurt(s, degats * k)) {
                double l = Math.max(0.2, Math.sqrt(dx * dx + dz * dz));
                e.setDeltaMovement(e.getDeltaMovement().add(dx / l * 0.9, 0.55, dz / l * 0.9));
                e.hurtMarked = true;
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 150 * 150;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(9, 16, 9);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
