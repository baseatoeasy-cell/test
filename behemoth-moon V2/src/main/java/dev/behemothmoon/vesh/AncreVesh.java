package dev.behemothmoon.vesh;

import dev.behemothmoon.kharzuul.Sorts;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** One of the three anchors that hold the moon of Vesh: a claw of black stone planted in the ground, sealed as long as its guard stands. */
public final class AncreVesh extends Entity {

    private static final EntityDataAccessor<Boolean> GARDEE = SynchedEntityData.defineId(AncreVesh.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GENRE = SynchedEntityData.defineId(AncreVesh.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VIE = SynchedEntityData.defineId(AncreVesh.class, EntityDataSerializers.FLOAT);
    /** Tick of its end (its own age), 0: it stands. */
    private static final EntityDataAccessor<Integer> FIN = SynchedEntityData.defineId(AncreVesh.class, EntityDataSerializers.INT);
    /** Whatever one strikes with, it takes at least this many blows. */
    private static final float COUPS = 12;
    public static final int ROMPT = 44;

    private float max = 900, vie = 900;
    private int onde, frappee;
    /** Client: when it was last struck, for its light. */
    public int touchee = -100;
    private float vue = 1;

    public AncreVesh(EntityType<? extends AncreVesh> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    void poser(int genre, int n) {
        entityData.set(GENRE, genre);
        max = vie = 900 * (1 + 0.6F * (Math.max(1, n) - 1));
    }

    void garder(boolean oui) {
        if (entityData.get(GARDEE) != oui) {
            entityData.set(GARDEE, oui);
            if (!oui && level() instanceof ServerLevel w) {
                Siege.son(w, position(), "creature.khar_zuul.bride", 4.0F, 0.8F);
                Sorts.envoyer(w, position(), Sorts.ONDE, 13, 9, 1.6);
            }
        }
    }

    public boolean gardee() {
        return entityData.get(GARDEE);
    }

    public int genre() {
        return entityData.get(GENRE);
    }

    public float vie() {
        return entityData.get(VIE);
    }

    /** 0: whole; to 1 as it falls apart. */
    public float rompue(float partial) {
        int f = entityData.get(FIN);
        return f == 0 ? 0 : Math.min(1, Math.max(0, (tickCount + partial - f) / ROMPT));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(GARDEE, true);
        entityData.define(GENRE, 0);
        entityData.define(VIE, 1.0F);
        entityData.define(FIN, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (level().isClientSide && VIE.equals(k)) {
            if (vie() < vue) {
                touchee = tickCount;
            }
            vue = vie();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel w) {
            int f = entityData.get(FIN);
            if (f > 0 && tickCount - f >= ROMPT) {
                discard();
            } else if (tickCount % 38 == 0 && f == 0) {
                Siege.son(w, position(), "vesh_battement", 1.6F, 0.9F + 0.1F * genre());
            }
        }
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (!(level() instanceof ServerLevel w) || entityData.get(FIN) > 0 || isRemoved()) {
            return false;
        }
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            rompre();
            return true;
        }
        if (!(s.getEntity() instanceof LivingEntity e) || dev.behemothmoon.creature.LegionBrain.legion(e)) {
            return false;
        }
        if (gardee()) {
            if (tickCount - frappee > 12) {
                frappee = tickCount;
                Siege.son(w, position().add(0, 2, 0), "creature.khar_zuul.bouclier", 1.6F, 0.7F);
                if (e instanceof ServerPlayer p) {
                    p.displayClientMessage(Component.translatable("behemothmoon.vesh.gardee").withStyle(x -> x.withColor(0xFF9BB5)), true);
                }
            }
            return false;
        }
        vie -= Math.min(amount, max / COUPS);
        entityData.set(VIE, Math.max(0, vie / max));
        Siege.son(w, position().add(0, 2, 0), "creature.khar_zuul.pierre", 1.6F, 0.9F + random.nextFloat() * 0.3F);
        if (vie <= 0) {
            rompre();
        } else if (onde < 2 && vie < max * (onde == 0 ? 0.66F : 0.33F)) {
            // it defends itself: whoever strikes it is thrown back
            onde++;
            Sorts.envoyer(w, position(), Sorts.ONDE, 15, 11, 2.2);
            Siege.son(w, position(), "creature.khar_zuul.onde", 3.0F, 0.9F);
            for (LivingEntity l : w.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(9, 5, 9), x -> x.isAlive() && !dev.behemothmoon.creature.LegionBrain.legion(x))) {
                Vec3 d = l.position().subtract(position()).multiply(1, 0, 1);
                d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
                l.setDeltaMovement(d.x * 1.5, 0.55, d.z * 1.5);
                l.hurtMarked = true;
            }
        }
        return true;
    }

    /** It gives way. */
    void rompre() {
        if (!(level() instanceof ServerLevel w) || entityData.get(FIN) > 0) {
            return;
        }
        entityData.set(VIE, 0.0F);
        entityData.set(FIN, tickCount);
        Siege.son(w, position(), "creature.khar_zuul.coeur", 5.0F, 0.7F);
        Siege.son(w, position(), "creature.khar_zuul.eveil", 4.0F, 1.1F);
        Sorts.envoyer(w, position(), Sorts.ECLAT, 0.8);
        dev.behemothmoon.network.BMNetwork.shake(w, position(), 48, 1.6F, 22);
        Siege s = LuneVesh.siege((Entity) this);
        if (s != null) {
            s.brisee(w, this);
        }
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && entityData.get(FIN) == 0;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved() && entityData.get(FIN) == 0;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 180 * 180;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4, 130, 4);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        entityData.set(GENRE, t.getInt("Genre"));
        entityData.set(GARDEE, t.getBoolean("Gardee"));
        max = t.contains("Max") ? t.getFloat("Max") : 900;
        vie = t.contains("Vie") ? t.getFloat("Vie") : max;
        onde = t.getInt("Onde");
        entityData.set(VIE, vie / max);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putInt("Genre", genre());
        t.putBoolean("Gardee", gardee());
        t.putFloat("Max", max);
        t.putFloat("Vie", vie);
        t.putInt("Onde", onde);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
