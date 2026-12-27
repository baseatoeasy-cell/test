package dev.behemothmoon.entity;

import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.registry.ModSounds;
import dev.behemothmoon.world.BehemothSpawner;
import dev.behemothmoon.world.HappyDayRewards;
import dev.behemothmoon.world.MoonTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Super Kaelun Merchant (formerly the Moon Merchant): a merchant of the People of the Crescent, more gifted than
 * the others of his people because he travels between Behemoon and our world at will. He comes down from the Behemoth
 * Moon like a violet comet at dawn of the Happy Day, next to one player, in a shower of harmless shooting stars. He
 * floats (on land, over water, in the air), cannot be hurt, congratulates the player, gives them a gift that depends on
 * the monsters they slew, and sells the mod's materials and seals. When the Happy Day ends, a violet beam opens on him
 * and he rises back to the moon - the way the Selenian Emissary leaves, in the Crescent's colour (v2.7).
 */
public class MoonMerchant extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> FALLING = SynchedEntityData.defineId(MoonMerchant.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.78F, 0.30F, 0.98F), 1.6F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.45F), 1.0F);
    private static final double FALL_SPEED = 1.35;
    public static final byte EVENT_GREET = 76;
    public static final byte EVENT_LAND = 77;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState fallState = new AnimationState();
    public final AnimationState landState = new AnimationState();
    public final AnimationState greetState = new AnimationState();

    @Nullable
    private UUID owner;
    private double hoverY = Double.NaN;
    private int starsLeft;
    /** Ticks since he started going home; -1 while he stays. */
    private int departing = -1;
    private static final int DEPART_STAND = 50;
    private static final int DEPART_RISE = 100;
    public static final double MAX_HEALTH = 150.0;

    public MoonMerchant(EntityType<? extends MoonMerchant> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FALLING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12.0F, 1.0F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public boolean isFalling() {
        return entityData.get(FALLING);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    // ------------------------------------------------------------------ arrival

    /**
     * Sends a Moon Merchant down to this player. False if there is no room near them right now (the caller retries).
     * On land he floats a hand above the floor; at sea, just above the water; high up with no floor, at their side.
     */
    public static boolean arrive(ServerLevel level, ServerPlayer player) {
        MoonMerchant merchant = ModEntities.MOON_MERCHANT.get().create(level);
        if (merchant == null) {
            return false;
        }
        Vec3 spot = findSpot(level, player, merchant, level.random);
        if (spot == null) {
            merchant.discard();
            return false;
        }
        merchant.owner = player.getUUID();
        merchant.hoverY = spot.y;
        merchant.starsLeft = BMConfig.getB(BMConfig.STAR_SHOWER) ? BMConfig.getI(BMConfig.STAR_COUNT) : 0;
        float yaw = (float) (Mth.atan2(player.getZ() - spot.z, player.getX() - spot.x) * (180.0 / Math.PI)) - 90.0F;
        boolean openSky = level.canSeeSky(BlockPos.containing(spot.x, spot.y + 2.5, spot.z));
        double startY = openSky ? Math.min(level.getMaxBuildHeight() - 3, spot.y + 70.0) : spot.y;
        merchant.moveTo(spot.x, startY, spot.z, yaw, 0.0F);
        merchant.setYHeadRot(yaw);
        merchant.setYBodyRot(yaw);
        merchant.setCustomName(BMConfig.text(BMConfig.MOON_MERCHANT_NAME, "behemothmoon.moon_merchant.name")
                .withStyle(s -> s.withColor(0xD98CFF).withBold(true)));
        merchant.setCustomNameVisible(true);
        merchant.entityData.set(FALLING, openSky);
        if (!level.addFreshEntity(merchant)) {
            return false;
        }
        if (openSky) {
            merchant.noPhysics = true;
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STAR_LAUNCH.get(), SoundSource.AMBIENT, 1.2F, 0.6F);
            player.sendSystemMessage(Component.translatable(dev.behemothmoon.world.BehemothSavedData.get(player.server.overworld()).gloire ? "behemothmoon.moon_merchant.incoming.gloire" : "behemothmoon.moon_merchant.incoming").withStyle(s -> s.withColor(0xD98CFF).withItalic(true)));
        } else {
            merchant.land(level);
        }
        return true;
    }

    @Nullable
    private static Vec3 findSpot(ServerLevel level, ServerPlayer player, MoonMerchant merchant, RandomSource random) {
        EntityType<?> type = merchant.getType();
        // 1. at sea: just above the water, 3 to 6 blocks away
        if (BehemothSpawner.isAtSea(level, player)) {
            for (int attempt = 0; attempt < 30; attempt++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double r = 3.0 + random.nextDouble() * 3.0;
                int x = Mth.floor(player.getX() + Math.cos(angle) * r);
                int z = Mth.floor(player.getZ() + Math.sin(angle) * r);
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (level.getFluidState(new BlockPos(x, top - 1, z)).is(FluidTags.WATER) && free(level, type, x + 0.5, top + 0.4, z + 0.5)) {
                    return new Vec3(x + 0.5, top + 0.4, z + 0.5);
                }
            }
        }
        // 2. a floor near the player, at about their height (ground, a sky base, a tower...)
        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = 3.0 + random.nextDouble() * 3.5;
            int x = Mth.floor(player.getX() + Math.cos(angle) * r);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * r);
            for (int dy = 0; dy <= 4; dy++) {
                for (int sign : new int[]{1, -1}) {
                    BlockPos pos = new BlockPos(x, Mth.floor(player.getY()) + dy * sign, z);
                    BlockPos below = pos.below();
                    if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                            && level.getFluidState(pos).isEmpty()
                            && free(level, type, x + 0.5, pos.getY() + 0.3, z + 0.5)) {
                        return new Vec3(x + 0.5, pos.getY() + 0.3, z + 0.5);
                    }
                }
            }
        }
        // 3. nothing to stand on (a pillar, flying with a jetpack...): he floats at the player's side
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = 2.5 + random.nextDouble() * 1.5;
            double x = player.getX() + Math.cos(angle) * r;
            double z = player.getZ() + Math.sin(angle) * r;
            if (free(level, type, x, player.getY(), z)) {
                return new Vec3(x, player.getY(), z);
            }
        }
        return null;
    }

    private static boolean free(ServerLevel level, EntityType<?> type, double x, double y, double z) {
        AABB box = type.getAABB(x, y, z);
        return level.noCollision(box) && !level.containsAnyLiquid(box);
    }

    private void land(ServerLevel level) {
        entityData.set(FALLING, false);
        noPhysics = false;
        setPos(getX(), hoverY, getZ());
        level.broadcastEntityEvent(this, EVENT_LAND);
        // impact: a flash, a violet shock ring and sparks, without hurting anything
        level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 0.5, getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 3, 0.6, 0.2, 0.6, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 70, 0.4, 0.8, 0.4, 0.25);
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2.0 * i / 36.0;
            for (double r : new double[]{1.6, 2.8}) {
                level.sendParticles(VIOLET, getX() + Math.cos(a) * r, getY() + 0.15, getZ() + Math.sin(a) * r, 1, 0, 0.02, 0, 0);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), ModSounds.STAR_IMPACT.get(), SoundSource.AMBIENT, 2.0F, 0.55F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 2.0F, 0.7F);
        if (owner != null && level.getPlayerByUUID(owner) instanceof ServerPlayer player) {
            HappyDayRewards.greet(level, player, this);
        }
    }

    /**
     * Back to Behemoon, the way the Selenian Emissary leaves: a violet beam (the Crescent's colour) opens on him, he
     * stands a moment in the light, then rises into the sky and vanishes among the stars.
     */
    public void leave() {
        if (departing >= 0) {
            return;
        }
        if (!(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        departing = 0;
        entityData.set(FALLING, false);
        SelenianBeam beam = dev.behemothmoon.registry.ModEntities.SELENIAN_BEAM.get().create(level);
        if (beam != null) {
            beam.setColour(SelenianBeam.VIOLET);
            beam.moveTo(getX(), getY() - 0.5, getZ(), 0.0F, 0.0F);
            level.addFreshEntity(beam);
        }
        level.broadcastEntityEvent(this, EVENT_GREET);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 2.0F, 0.9F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 2.0F, 1.2F);
    }

    public boolean isDeparting() {
        return departing >= 0;
    }

    private void departTick(ServerLevel level) {
        departing++;
        if (departing % 4 == 0) {
            level.sendParticles(VIOLET, getX(), getY() + 1.0, getZ(), 4, 0.3, 0.8, 0.3, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 2, 0.3, 0.8, 0.3, 0.03);
        }
        if (departing == DEPART_STAND) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.AMBIENT, 2.0F, 1.1F);
        }
        if (departing > DEPART_STAND) {
            double speed = Math.min(1.1, (departing - DEPART_STAND) * 0.02);
            setPos(getX(), getY() + speed, getZ());
        }
        if (departing >= DEPART_STAND + DEPART_RISE) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 40, 0.6, 0.6, 0.6, 0.15);
            level.sendParticles(VIOLET, getX(), getY() + 1.0, getZ(), 30, 0.6, 0.6, 0.6, 0.0);
            discard();
        }
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        if (isFalling()) {
            noPhysics = true;
        }
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        Level level = level();
        if (level.isClientSide()) {
            if (isFalling()) {
                idleState.stop();
                fallState.startIfStopped(tickCount);
                for (int i = 0; i < 4; i++) {
                    level.addParticle(VIOLET, getX() + (random.nextDouble() - 0.5) * 0.8, getY() + random.nextDouble() * 4.0,
                            getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.05, 0);
                }
                level.addParticle(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 0, 0.3, 0);
                level.addParticle(ParticleTypes.FIREWORK, getX(), getY() + 2.0, getZ(), 0, 0.2, 0);
            } else {
                fallState.stop();
                idleState.startIfStopped(tickCount);
                if (random.nextInt(4) == 0) {
                    level.addParticle(random.nextBoolean() ? VIOLET : GOLD, getX() + (random.nextDouble() - 0.5) * 1.2,
                            getY() + random.nextDouble() * 0.4, getZ() + (random.nextDouble() - 0.5) * 1.2, 0, -0.02, 0);
                }
                if (random.nextInt(10) == 0) {
                    level.addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5), getY() + 1.0 + random.nextDouble(),
                            getZ() + (random.nextDouble() - 0.5), 0, 0.01, 0);
                }
            }
            return;
        }
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (departing >= 0) {
            departTick(server); // going home: nothing else holds him any more
            return;
        }
        if (Double.isNaN(hoverY)) {
            hoverY = getY(); // summoned by command: he floats where he appeared
        }
        if (isFalling()) {
            double y = getY() - FALL_SPEED;
            if (y <= hoverY) {
                land(server);
            } else {
                setPos(getX(), y, getZ());
                if (tickCount % 2 == 0) {
                    server.sendParticles(VIOLET, getX(), getY() + 2.5, getZ(), 6, 0.3, 1.2, 0.3, 0);
                    server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.0, getZ(), 3, 0.2, 1.0, 0.2, 0.02);
                }
            }
        } else if (Math.abs(getY() - hoverY) > 0.05) {
            setPos(getX(), hoverY, getZ()); // nothing moves him
        }
        if (starsLeft > 0 && tickCount % 4 == 0) {
            starsLeft--;
            shootingStar(server);
        }
        if (tickCount % 40 == 0 && !MoonTracker.isHappyDay(server)) {
            leave(); // the Happy Day is over
        }
    }

    /** One harmless shooting star falling around the player (or around him). */
    private void shootingStar(ServerLevel level) {
        Entity center = owner != null && level.getPlayerByUUID(owner) instanceof ServerPlayer p ? p : this;
        double angle = random.nextDouble() * Math.PI * 2.0;
        double r = 4.0 + random.nextDouble() * 16.0;
        double tx = center.getX() + Math.cos(angle) * r;
        double tz = center.getZ() + Math.sin(angle) * r;
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(tx), Mth.floor(tz));
        double ty = Math.max(ground, center.getY() - 6.0);
        double skew = random.nextDouble() * Math.PI * 2.0;
        Vec3 start = new Vec3(tx + Math.cos(skew) * 22.0, Math.min(level.getMaxBuildHeight() - 2, ty + 36.0 + random.nextDouble() * 10.0),
                tz + Math.sin(skew) * 22.0);
        Vec3 velocity = new Vec3(tx, ty, tz).subtract(start).normalize().scale(1.1);
        boolean shard = random.nextDouble() < BMConfig.getD(BMConfig.STAR_SHARD_CHANCE);
        level.addFreshEntity(MeteorEntity.shower(level, start, velocity, shard));
    }

    // ------------------------------------------------------------------ interaction

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isFalling() || departing >= 0) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && level() instanceof ServerLevel level) {
            level.broadcastEntityEvent(this, EVENT_GREET);
            HappyDayRewards.open(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_GREET -> greetState.start(tickCount);
            case EVENT_LAND -> landState.start(tickCount);
            default -> super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ a celestial guest: nothing touches him

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean shouldShowName() {
        return !isFalling() && super.shouldShowName();
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        if (!Double.isNaN(hoverY)) {
            tag.putDouble("HoverY", hoverY);
        }
        tag.putBoolean("Falling", isFalling());
        tag.putInt("StarsLeft", starsLeft);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        hoverY = tag.contains("HoverY") ? tag.getDouble("HoverY") : Double.NaN;
        entityData.set(FALLING, tag.getBoolean("Falling"));
        starsLeft = tag.getInt("StarsLeft");
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getBaseValue() != MAX_HEALTH) {
            health.setBaseValue(MAX_HEALTH); // the saved attribute of an older version must not win
            setHealth(getMaxHealth());
        }
    }
}
