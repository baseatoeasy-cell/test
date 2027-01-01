package dev.behemothmoon.entity;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/**
 * The Crescent travellers (v2.6): people of the Crescent who left Behemoon to flee the war, and wander every world with
 * their wheelbarrow - an explorer and a mage. They want no trouble and talk to whoever is kind to them; but they
 * come from the endgame moon, and whoever attacks one of them faces both, and they hit very hard.
 * <p>
 * This base holds what both share: their partner, the visit's end (they leave the world after a while), the dialogue,
 * the alarm when one of them is attacked, and their wandering (they travel in one direction, they do not mill around).
 */
public abstract class TravellerMob extends PathfinderMob {

    /** Their own kinds of damage: they hurt as much on every difficulty (they come from the endgame moon). */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> BLADE =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, dev.behemothmoon.BehemothMoon.id("crescent_blade"));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> ASTRAL =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, dev.behemothmoon.BehemothMoon.id("astral_bolt"));

    public static final byte EVENT_GREET = 89;
    public static final byte EVENT_TALK = 90;
    protected static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.70F, 0.40F, 1.0F), 0.9F);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState greetState = new AnimationState();
    public final AnimationState talkState = new AnimationState();

    /** The other traveller of the pair (explorer <-> mage). */
    @Nullable
    protected UUID partnerId;
    /** Spawned by a visit (not by an egg or a command): they leave the world when it ends. */
    protected boolean wanderer;
    /** Game time the visit ends at. */
    protected long expires;
    /** Ticks they stand still after someone spoke to them. */
    private int listening;
    /** The way they travel (radians), kept for a while so they really go somewhere. */
    private float heading;

    /** v2.51.0 - one of a camp's or a refuge's own: he stays there and defends it, and comes back a day after his death (lieux/Retours). */
    @Nullable
    protected net.minecraft.core.BlockPos chezLui;

    @Nullable
    public net.minecraft.core.BlockPos chezLui() {
        return chezLui;
    }

    public void rester(net.minecraft.core.BlockPos p) {
        chezLui = p.immutable();
        wanderer = false;
    }

    /** At peace: a few steps around his place, back to it if he has gone too far; and an eye on what comes near. */
    private void garderSaPlace() {
        if (getTarget() == null) {
            LivingEntity e = null;
            double best = 18 * 18;
            for (LivingEntity l : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(18, 8, 18), dev.behemothmoon.batir.Gardes::ennemi)) {
                double d = l.distanceToSqr(this);
                if (d < best && hasLineOfSight(l)) {
                    best = d;
                    e = l;
                }
            }
            if (e != null && canAttack(e)) {
                setTarget(e);
                return;
            }
            double d = distanceToSqr(Vec3.atBottomCenterOf(chezLui));
            if (d > 9 * 9 || getNavigation().isDone() && random.nextInt(9) == 0) {
                Vec3 to = d > 9 * 9 ? Vec3.atBottomCenterOf(chezLui) : DefaultRandomPos.getPosTowards(this, 6, 3, Vec3.atBottomCenterOf(chezLui), Math.PI);
                if (to != null && to.distanceToSqr(Vec3.atBottomCenterOf(chezLui)) < 9 * 9) {
                    getNavigation().moveTo(to.x, to.y, to.z, d > 9 * 9 ? 0.8 : 0.5);
                }
            }
        } else if (getTarget().distanceToSqr(Vec3.atBottomCenterOf(chezLui)) > 40 * 40) {
            setTarget(null); // (he does not leave his people to hunt)
        }
    }

    protected TravellerMob(EntityType<? extends TravellerMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        heading = random.nextFloat() * Mth.TWO_PI;
        xpReward = 60;
    }

    /** 2 for the explorer, 3 for the mage (EmissaryScreen). */
    protected abstract int dialogueKind();

    public void setPartner(@Nullable UUID partner) {
        this.partnerId = partner;
    }

    public void setVisit(long expires) {
        this.wanderer = true;
        this.expires = expires;
    }

    @Nullable
    public TravellerMob partner() {
        if (partnerId == null || !(level() instanceof ServerLevel server)) {
            return null;
        }
        Entity entity = server.getEntity(partnerId);
        return entity instanceof TravellerMob mob && mob.isAlive() ? mob : null;
    }

    /** Damage of this kind, dealt by them (directly, or through a bolt). */
    public DamageSource travellerDamage(net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> type, @Nullable Entity direct) {
        return new DamageSource(level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(type),
                direct == null ? this : direct, this);
    }

    /** They kill the monsters that come after them (any monster that hunts players hunts them too, see TravellerEvents). */
    protected void addDefenceGoals(int priority) {
        targetSelector.addGoal(priority, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,
                net.minecraft.world.entity.Mob.class, 5, true, false,
                e -> e instanceof net.minecraft.world.entity.monster.Enemy && e instanceof net.minecraft.world.entity.Mob m
                        && m.getTarget() instanceof TravellerMob));
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof TravellerMob || other instanceof CrescentCart || super.isAlliedTo(other);
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleState.startIfStopped(tickCount);
            if (random.nextInt(4) == 0) {
                level().addParticle(VIOLET, getRandomX(0.6), getY() + 0.4 + random.nextDouble() * 1.4, getRandomZ(0.6), 0, 0.02, 0);
            }
            return;
        }
        if (listening > 0) {
            listening--;
            getNavigation().stop();
        }
        if (tickCount % 10 == 0 && getTarget() == null) {
            // they fight together: whatever one of them fights, the other fights too
            TravellerMob partner = partner();
            LivingEntity enemy = partner != null ? partner.getTarget() : null;
            if (enemy != null && enemy.isAlive() && !(enemy instanceof TravellerMob) && canAttack(enemy)) {
                setTarget(enemy);
            }
        }
        if (tickCount % 20 == 0) {
            if (getTarget() == null && getHealth() < getMaxHealth()) {
                heal(4.0F); // they patch themselves up between fights
            }
            if (chezLui != null) {
                garderSaPlace();
            }
            if (wanderer && level() instanceof ServerLevel server && server.getGameTime() > expires && getTarget() == null
                    && server.getNearestPlayer(this, 40.0) == null) {
                leaveTheWorld();
            }
        }
    }

    /** The visit is over: the mage opens a way to another world, and they are gone (with their cart). */
    public void leaveTheWorld() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        TravellerMob partner = partner();
        for (Entity e : new Entity[]{this, partner}) {
            if (e != null) {
                server.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1.0, e.getZ(), 60, 0.4, 0.8, 0.4, 0.3);
                server.sendParticles(VIOLET, e.getX(), e.getY() + 1.0, e.getZ(), 30, 0.4, 0.8, 0.4, 0.0);
            }
        }
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 0.5F);
        onLeave(server);
        if (partner != null) {
            partner.onLeave(server);
            partner.discard();
        }
        discard();
    }

    /** What else goes with them (the explorer takes the cart). */
    protected void onLeave(ServerLevel server) {
    }

    // ------------------------------------------------------------------ fighting back

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof TravellerMob)
                && attacker.isAlive() && !(attacker instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            // whoever strikes one faces both
            TravellerMob partner = partner();
            if (partner != null && partner.getTarget() == null) {
                partner.setTarget(attacker);
            }
            if (getTarget() == null) {
                setTarget(attacker);
            }
        }
        return hurt;
    }

    // ------------------------------------------------------------------ talking

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(level() instanceof ServerLevel)) {
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (getTarget() == player || (partner() != null && partner().getTarget() == player)) {
            player.displayClientMessage(Component.translatable("behemothmoon.traveller.busy").withStyle(s -> s.withColor(0xC9A0FF).withItalic(true)), true);
            return InteractionResult.CONSUME;
        }
        if (getTarget() != null) {
            return InteractionResult.PASS;
        }
        listening = 200;
        getNavigation().stop();
        lookAt(player, 180.0F, 180.0F);
        level().broadcastEntityEvent(this, EVENT_TALK);
        TravellerMob partner = partner();
        if (partner != null && partner.distanceToSqr(this) < 64.0) {
            partner.listening = 200;
            partner.getNavigation().stop();
            partner.lookAt(player, 180.0F, 180.0F);
        }
        BMNetwork.openEmissary(serverPlayer, getId(), dialogueKind(), 0, true, true);
        if (this instanceof CrescentTraveller) {
            dev.behemothmoon.farm.RegolithGoods.seedsGift(this, serverPlayer); // v2.23.0: the first seeds and cuttings
        }
        return InteractionResult.CONSUME;
    }

    public void greet() {
        level().broadcastEntityEvent(this, EVENT_GREET);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_GREET -> greetState.start(tickCount);
            case EVENT_TALK -> talkState.start(tickCount);
            default -> super.handleEntityEvent(id);
        }
    }

    public boolean isListening() {
        return listening > 0;
    }

    // ------------------------------------------------------------------ the road

    /** Travels on in one direction, a stretch at a time, sometimes turning; pauses now and then. */
    protected class TravelGoal extends Goal {
        private final double speed;
        @Nullable
        private Vec3 goal;

        protected TravelGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (chezLui != null || getTarget() != null || isListening() || isVehicle() || random.nextInt(30) != 0) {
                return false;
            }
            if (random.nextInt(6) == 0) {
                heading += (random.nextFloat() - 0.5F) * Mth.HALF_PI; // the road bends
            }
            Vec3 ahead = position().add(Mth.cos(heading) * 16.0, 0.0, Mth.sin(heading) * 16.0);
            goal = DefaultRandomPos.getPosTowards(TravellerMob.this, 14, 6, ahead, Math.PI / 3.0);
            if (goal == null) {
                heading += Mth.PI * (0.5F + random.nextFloat()); // blocked: turn away
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            if (goal != null) {
                getNavigation().moveTo(goal.x, goal.y, goal.z, speed);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && getTarget() == null && !isListening();
        }
    }

    // ------------------------------------------------------------------ misc

    /** Max health saved in an older version is replaced by the current one (and health kept within it). */
    protected void enforceMaxHealth(double max) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance attribute = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attribute != null && attribute.getBaseValue() != max) {
            float ratio = getHealth() / getMaxHealth();
            attribute.setBaseValue(max);
            setHealth(Math.max(1.0F, ratio * getMaxHealth()));
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    /** A safe spot near (x, y, z) - for the mage's blink and for gathering the group. */
    protected static boolean standable(Level level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (partnerId != null) {
            tag.putUUID("Partner", partnerId);
        }
        if (chezLui != null) {
            tag.putLong("ChezLui", chezLui.asLong());
        }
        tag.putBoolean("Wanderer", wanderer);
        tag.putLong("Expires", expires);
        tag.putFloat("Heading", heading);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        partnerId = tag.hasUUID("Partner") ? tag.getUUID("Partner") : null;
        chezLui = tag.contains("ChezLui") ? net.minecraft.core.BlockPos.of(tag.getLong("ChezLui")) : null;
        wanderer = tag.getBoolean("Wanderer");
        expires = tag.getLong("Expires");
        heading = tag.getFloat("Heading");
    }
}
