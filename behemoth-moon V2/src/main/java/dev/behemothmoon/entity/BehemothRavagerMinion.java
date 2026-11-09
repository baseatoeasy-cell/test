package dev.behemothmoon.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A Ravager Minion: a small Behemoth Ravager born from the big one's death. It hunts the player who killed it,
 * relentlessly: it never forgets them (saved), never despawns, keeps chasing after their death, and if it is left
 * far behind it bursts out of the ground near them. No shockwave; the same smash, weaker.
 */
public class BehemothRavagerMinion extends BehemothRavager {

    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.78F, 0.30F, 1.0F), 1.5F);

    private static final byte EVENT_EMERGE = 75;
    private static final int EMERGE_LENGTH = 16;

    /** Bursting out of the Ravager's remains or out of the ground. */
    public final net.minecraft.world.entity.AnimationState emergeState = new net.minecraft.world.entity.AnimationState();

    @Nullable
    private UUID avengeId;
    private int farTicks;
    private int emergeTicks = EMERGE_LENGTH + 1;
    private int emergeAnimTick = -100;
    /** False when loaded from a save: it only emerges when it is born. */
    private boolean fresh = true;

    public BehemothRavagerMinion(EntityType<? extends BehemothRavager> type, Level level) {
        super(type, level);
        this.xpReward = 10;
        this.setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createMinionAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new SmashGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected boolean spawnsMinions() {
        return false;
    }

    @Override
    protected int attackLength() {
        return 12;   // 0.6 s
    }

    @Override
    protected int attackImpact() {
        return 6;    // 0.3 s
    }

    private void emerge() {
        emergeTicks = EMERGE_LENGTH;
        level().broadcastEntityEvent(this, EVENT_EMERGE);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_EMERGE) {
            emergeAnimTick = tickCount;
            emergeState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Swears revenge on this player. */
    public void avenge(Player player) {
        avengeId = player.getUUID();
        setTarget(player);
        setPersistenceRequired();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (emergeState.isStarted() && tickCount - emergeAnimTick > EMERGE_LENGTH) {
                emergeState.stop();
            }
            return;
        }
        // Freshly born: wait one tick so clients know it, then play the emerge animation, frozen in place.
        if (fresh && tickCount == 2) {
            emerge();
        }
        if (emergeTicks <= EMERGE_LENGTH && emergeTicks > 0) {
            emergeTicks--;
            getNavigation().stop();
        }
        if (avengeId == null || tickCount % 20 != 0) {
            return;
        }
        if (!(level().getPlayerByUUID(avengeId) instanceof ServerPlayer player) || !player.isAlive()
                || player.isSpectator() || player.isCreative()) {
            return; // not here right now (other dimension, dead, offline): it waits
        }
        if (getTarget() != player) {
            setTarget(player);
        }
        double distance = distanceTo(player);
        farTicks = distance > 40.0 ? farTicks + 20 : 0;
        // Left far behind for 8 seconds: it bursts out of the ground near its prey.
        if (farTicks >= 160 && level() instanceof ServerLevel server) {
            farTicks = 0;
            for (int tries = 0; tries < 10; tries++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double r = 12.0 + random.nextDouble() * 8.0;
                int x = Mth.floor(player.getX() + Math.cos(angle) * r);
                int z = Mth.floor(player.getZ() + Math.sin(angle) * r);
                int y = server.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - player.getY()) > 10) {
                    continue;
                }
                server.sendParticles(VIOLET, getX(), getY() + 0.8, getZ(), 20, 0.4, 0.6, 0.4, 0.0);
                moveTo(x + 0.5, y, z + 0.5, getYRot(), getXRot());
                if (!server.noCollision(this)) {
                    continue;
                }
                getNavigation().stop();
                emerge();
                server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 2, 0.3, 0.3, 0.3, 0.0);
                server.sendParticles(VIOLET, getX(), getY() + 0.8, getZ(), 30, 0.5, 0.6, 0.5, 0.0);
                playSound(SoundEvents.STONE_BREAK, 1.5F, 0.6F);
                break;
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return avengeId == null && super.removeWhenFarAway(distance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (avengeId != null) {
            tag.putUUID("Avenge", avengeId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fresh = false;
        if (tag.hasUUID("Avenge")) {
            avengeId = tag.getUUID("Avenge");
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.95F + random.nextFloat() * 0.15F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.9F;
    }
}
