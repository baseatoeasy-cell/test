package dev.behemothmoon.creature;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * v2.17.0 - the common body of the bestiary's creatures: a mob drawn from its GLB, whose clip is chosen by the server
 * and synchronised (clip name, game time it started, looping or not). Without an action clip, the server picks the
 * standing / walking / running clip from the real ground speed; the client plays it at the speed that keeps the
 * feet on the ground (the clips are cycles in place: the entity moves once, by its own physics).
 * <p>v2.18.0 - each species lives by its sheet (CreatureBrain): movement kind (ground, swim, hover, glide, flyer),
 * routine actions played as clip sequences (the body holds still and keeps its heading meanwhile), reactions.
 */
public class BehemoonCreature extends PathfinderMob implements net.minecraft.world.entity.OwnableEntity {

    private static final EntityDataAccessor<String> CLIP = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.STRING);
    /** v2.49.0 - a player's familiar: it is in nobody's way. */
    private static final EntityDataAccessor<Boolean> FAMILIER = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CLIP_START = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLIP_LOOP = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    /** A clip forced by the test command: kept until another command. */
    private static final EntityDataAccessor<Boolean> CLIP_HELD = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    /** Index in the species' variants (Valcorne: male, female, young); 0 when it has none. */
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.INT);
    /** v2.20.0 - how far a young has grown (0-1): it gets bigger before becoming an adult. */
    private static final EntityDataAccessor<Float> GROWTH = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.FLOAT);
    /** v2.23.0 - a young of a species without a young model (Sautefaille): the adult drawn smaller (52 % to 100 %). */
    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    /** v2.21.0 - the whole body's pitch in degrees (-90: nose up), for the Papillon clinging to a hanging vine. */
    private static final EntityDataAccessor<Float> BODY_PITCH = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.FLOAT);
    /** v2.25.1 - state bits drawn by the client: 1 the Gecko without its tail, 2 a Detritivore buried, 4 a Lava Golem asleep. */
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.INT);
    /** v2.28.0 - on a wall (the Tarantula climbs as a spider): the renderer stands its body up against it. */
    /** v2.50.0 - a captive: his weapon is not drawn. */
    private static final EntityDataAccessor<Boolean> DESARME = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);

    private CreatureSpecies base;
    private CreatureSpecies species;
    private int speciesVariant = -1;

    public BehemoonCreature(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
    }

    /** The species of the entity type (with its list of variants, if any). */
    public CreatureSpecies baseSpecies() {
        if (base == null) {
            var key = ForgeRegistries.ENTITY_TYPES.getKey(getType());
            base = CreatureSpecies.get(key == null ? "unknown" : key.getPath());
        }
        return base;
    }

    /** What this one is drawn and moved as: its variant's species, or the base one. */
    public CreatureSpecies species() {
        int v = entityData.get(VARIANT);
        if (species == null || v != speciesVariant) {
            CreatureSpecies b = baseSpecies();
            species = b.variants.isEmpty() ? b : CreatureSpecies.get(b.variants.get(Math.floorMod(v, b.variants.size())));
            speciesVariant = v;
        }
        return species;
    }

    public boolean desarme() {
        return entityData.get(DESARME);
    }

    public void desarmer(boolean b) {
        entityData.set(DESARME, b);
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        entityData.set(VARIANT, variant);
        refreshDimensions();
    }

    public float growth() {
        return entityData.get(GROWTH);
    }

    public void setGrowth(float g) {
        entityData.set(GROWTH, g);
        refreshDimensions();
    }

    /** Render and body scale of a growing young (1 to 1.6 before it becomes an adult; a Sautefaille young 0.52 to 1). */
    public float growthScale() {
        return baby() ? 0.52F + 0.48F * growth() : 1.0F + 0.6F * growth();
    }

    public boolean baby() {
        return entityData.get(BABY);
    }

    public void setBaby(boolean b) {
        entityData.set(BABY, b);
        refreshDimensions();
    }

    @Override
    public boolean isBaby() {
        return baby();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (VARIANT.equals(key) || GROWTH.equals(key) || BABY.equals(key) || STATE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        CreatureSpecies s = species();
        float k = growthScale();
        // a buried Detritivore shows only its eyes: its box goes down with it (sheet)
        float h = (state() & 2) != 0 ? 0.3F : 1.0F;
        return net.minecraft.world.entity.EntityDimensions.scalable(s.width * k, s.height * k * h);
    }

    public int state() {
        return entityData.get(STATE);
    }

    public void setState(int bit, boolean on) {
        int v = entityData.get(STATE);
        entityData.set(STATE, on ? v | bit : v & ~bit);
    }

    /** v2.25.1 - the scarlet region's creatures: their own timers (Gecko's tail, Golem's last alarm...). */
    public long tailAt = -1L;
    public long lastSignal = -1000L;
    public net.minecraft.world.phys.Vec3 signalAt;

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @org.jetbrains.annotations.Nullable net.minecraft.world.entity.SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag) {
        CreatureSpecies b = baseSpecies();
        if (!b.variants.isEmpty() && (tag == null || !tag.contains("Variant"))) {
            // v2.21.0: a spawn egg (or a command) gives an adult, male or female alike, as in the Overworld
            boolean adultOnly = reason == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG || reason == net.minecraft.world.entity.MobSpawnType.COMMAND
                    || reason == net.minecraft.world.entity.MobSpawnType.DISPENSER;
            int total = 0;
            for (int i = 0; i < b.variants.size(); i++) {
                total += adultOnly && b.variants.get(i).endsWith("_petit") ? 0 : adultOnly ? 1 : b.variantWeights.get(i);
            }
            int roll = getRandom().nextInt(Math.max(1, total));
            for (int i = 0; i < b.variants.size(); i++) {
                roll -= adultOnly && b.variants.get(i).endsWith("_petit") ? 0 : adultOnly ? 1 : b.variantWeights.get(i);
                if (roll < 0) {
                    setVariant(i);
                    break;
                }
            }
        }
        applySpeciesAttributes();
        if (home == null) {
            home = blockPosition();
        }
        if ("hover".equals(baseSpecies().move()) || "fixed".equals(baseSpecies().move())) {
            setNoGravity(true);
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    /** A variant has its own health and speed (the young Valcorne is not the male). */
    public void applySpeciesAttributes() {
        CreatureSpecies s = species();
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getBaseValue() != s.health) {
            health.setBaseValue(s.health);
            setHealth(getMaxHealth());
        }
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(s.speed);
        }
        // v2.21.1 - the fighting figures follow the species file too (a world saved before keeps nothing old)
        setBase(Attributes.ATTACK_DAMAGE, Math.max(1.0, s.attack));
        setBase(Attributes.ARMOR, s.armor);
        setBase(Attributes.ARMOR_TOUGHNESS, s.toughness);
        setBase(Attributes.KNOCKBACK_RESISTANCE, s.knockback);
    }

    private void setBase(net.minecraft.world.entity.ai.attributes.Attribute a, double v) {
        var inst = getAttribute(a);
        if (inst != null && inst.getBaseValue() != v) {
            inst.setBaseValue(v);
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return species().aquatic || super.canBreatheUnderwater();
    }

    @Override
    public boolean isPushedByFluid() {
        return !species().aquatic && super.isPushedByFluid();
    }

    public static AttributeSupplier.Builder attributes(CreatureSpecies s) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, s.health)
                .add(Attributes.MOVEMENT_SPEED, s.speed)
                .add(Attributes.ARMOR, s.armor)
                .add(Attributes.ARMOR_TOUGHNESS, s.toughness)
                .add(Attributes.KNOCKBACK_RESISTANCE, s.knockback)
                .add(Attributes.ATTACK_DAMAGE, Math.max(1.0, s.attack))
                // the Jade Dragon follows 64 blocks (up out of its den, over its territory); the others 24, or (v2.27.0) as
                // far as their behaviour says (the Fauchecendre's long pursuit, the Lava Golem that never gives up)
                .add(Attributes.FOLLOW_RANGE, s.id.equals("dragon_de_jade") ? 64.0
                        : s.behavior != null && s.behavior.has("follow") ? s.behavior.get("follow").getAsDouble() : 24.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FAMILIER, false);
        entityData.define(CLIP, "");
        entityData.define(CLIP_START, 0);
        entityData.define(CLIP_LOOP, true);
        entityData.define(CLIP_HELD, false);
        entityData.define(VARIANT, 0);
        entityData.define(GROWTH, 0.0F);
        entityData.define(BABY, false);
        entityData.define(BODY_PITCH, 0.0F);
        entityData.define(STATE, 0);
        entityData.define(CLIMBING, false);
        entityData.define(DESARME, false);
    }

    public boolean climbing() {
        return entityData.get(CLIMBING);
    }

    /** v2.28.0 - climbs the walls it runs into, as a spider does (the Gecko, the Tarantula). */
    public boolean climber() {
        return baseSpecies().behavior.has("gecko") || baseSpecies().behavior.has("climber");
    }

    public float bodyPitch() {
        return entityData.get(BODY_PITCH);
    }

    public void setBodyPitch(float degrees) {
        if (Math.abs(degrees - bodyPitch()) > 0.5F) {
            entityData.set(BODY_PITCH, degrees);
        }
    }

    @Override
    protected void registerGoals() {
        CreatureBrain.install(this, goalSelector, targetSelector);
    }

    // ------------------------------------------------------------------ movement kinds (v2.18.0)

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        String move = baseSpecies().move();
        if ("swim".equals(move)) {
            moveControl = new net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl(this, 85, 10, 1.0F, 0.1F, false);
            lookControl = new net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl(this, 10);
            setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.WATER, 0.0F);
            return new net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation(this, level);
        }
        if (baseSpecies().behavior.has("gecko") || baseSpecies().behavior.has("climber")) {
            // v2.25.1 - the Gecko climbs the walls like a spider (v2.28.0: the Tarantula too)
            return new net.minecraft.world.entity.ai.navigation.WallClimberNavigation(this, level);
        }
        if ("amphibious".equals(move)) {
            // v2.22.0 - the Fendecume: walks on the rocks and swims in the pools (as the axolotl does)
            moveControl = new net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl(this, 85, 10, 0.5F, 1.0F, false);
            lookControl = new net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl(this, 20);
            setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.WATER, 0.0F);
            setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.WATER_BORDER, 0.0F);
            return new net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation(this, level);
        }
        if (baseSpecies().behavior.has("wade")) {
            setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.WATER, 0.0F);
            setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.WATER_BORDER, 0.0F);
        }
        // v2.42.0 - a way asked for in mid-jump cannot be drawn, and the game then forgets the one that was being followed: whoever asked again
        // while hopping up a step fell back at its foot, for ever (Alexandre, 27/12: "il y a des blocs, ils les sautent pas")
        return new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(this, level) {
            @Override
            public boolean moveTo(@org.jetbrains.annotations.Nullable net.minecraft.world.level.pathfinder.Path p, double speed) {
                if (p == null && !canUpdatePath() && path != null && !path.isDone()) {
                    return true;
                }
                return super.moveTo(p, speed);
            }
        };
    }

    public boolean swimmer() {
        return "swim".equals(baseSpecies().move());
    }

    /** Hover (Oriflamme) or in flight / gliding: moved by steer(), without gravity. */
    public boolean airborne() {
        return airborne || "hover".equals(baseSpecies().move());
    }

    public void setAirborne(boolean on) {
        airborne = on;
        setNoGravity(on || "hover".equals(baseSpecies().move()));
        if (!on) {
            motion = null;
        }
    }

    /** Ground-speed multiplier (of the movement attribute) that gives this ground speed in blocks per second. */
    public double modifierFor(float blocksPerSecond) {
        CreatureSpecies s = species();
        double attr = Math.max(0.01, getAttributeValue(Attributes.MOVEMENT_SPEED));
        if (swimmer()) {
            return blocksPerSecond * s.speedFactor / 20.0 / attr;
        }
        return Math.sqrt(blocksPerSecond * s.speedFactor / 44.0) / attr;
    }

    public double walkModifier() {
        return modifierFor(species().walkSpeed);
    }

    public double runModifier() {
        CreatureSpecies s = species();
        return modifierFor(s.has(s.run) ? s.runSpeed : s.walkSpeed * 2.2F);
    }

    /** Flies / glides / hovers toward a point at this speed (blocks per second), turning at most turn degrees a tick. */
    public void steer(net.minecraft.world.phys.Vec3 target, double blocksPerSecond, float turn) {
        net.minecraft.world.phys.Vec3 d = target.subtract(position());
        double len = d.length();
        net.minecraft.world.phys.Vec3 want = len < 1.0E-3 ? net.minecraft.world.phys.Vec3.ZERO
                : d.scale(Math.min(blocksPerSecond / 20.0, len) / len);
        setDeltaMovement(getDeltaMovement().lerp(want, 0.12));
        net.minecraft.world.phys.Vec3 v = getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1.0E-4) {
            faceYaw((float) (net.minecraft.util.Mth.atan2(v.z, v.x) * (180.0 / Math.PI)) - 90.0F, turn);
        }
    }

    /** Turns the whole body toward a heading, at most turn degrees. */
    public void faceYaw(float yaw, float turn) {
        float y = net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, turn);
        setYRot(y);
        yBodyRot = y;
        yHeadRot = y;
    }

    public float yawTo(net.minecraft.world.phys.Vec3 p) {
        return (float) (net.minecraft.util.Mth.atan2(p.z - getZ(), p.x - getX()) * (180.0 / Math.PI)) - 90.0F;
    }

    @Override
    public void travel(net.minecraft.world.phys.Vec3 input) {
        if (isEffectiveAi() && airborne()) {
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.96));
            calculateEntityAnimation(false);
            return;
        }
        if ("fixed".equals(baseSpecies().move())) {
            // v2.22.0 - the Rosace des tombants stays where it grew, its back to the rock
            setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            return;
        }
        if (isEffectiveAi() && "amphibious".equals(baseSpecies().move()) && isInWater()) {
            moveRelative(getSpeed(), input);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            // v2.28.0 (Alexandre: a Prionosuchus could not get back up a bank) - against a bank, it heaves itself up
            // and out, as the Overworld's creatures do in water
            if (horizontalCollision && isFree(getDeltaMovement().x, 1.2, getDeltaMovement().z)
                    && (!navigation.isDone() || input.lengthSqr() > 1.0E-4)) {
                setDeltaMovement(getDeltaMovement().x, 0.42, getDeltaMovement().z);
            }
            return;
        }
        if (isEffectiveAi() && swimmer() && isInWater()) {
            net.minecraft.world.phys.Vec3 dir = new net.minecraft.world.phys.Vec3(xxa, yya, zza);
            if (dir.lengthSqr() > 1.0E-6) {
                dir = dir.normalize();
            }
            moveRelative(getSpeed() * 0.1F, dir);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            if (getTarget() == null && navigation.isDone()) {
                // a fish holds its depth: no rise to the surface
                setDeltaMovement(getDeltaMovement().add(0.0, -0.003, 0.0));
            }
            return;
        }
        super.travel(input);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && swimmer() && !isInWater() && onGround() && verticalCollision && getRandom().nextInt(12) == 0) {
            // out of the water: it flops (no walking on land), toward the water when there is some
            setDeltaMovement(getDeltaMovement().add((getRandom().nextFloat() * 2.0F - 1.0F) * 0.05F, 0.35, (getRandom().nextFloat() * 2.0F - 1.0F) * 0.05F));
            setOnGround(false);
            hasImpulse = true;
        }
    }

    /** The swimmers suffocate out of the water (15 s), like the fish. */
    @Override
    public void baseTick() {
        int air = getAirSupply();
        super.baseTick();
        if (!swimmer() || level().isClientSide) {
            return;
        }
        if (isAlive() && !isInWaterOrBubble()) {
            setAirSupply(air - 1);
            if (getAirSupply() == -20) {
                setAirSupply(0);
                hurt(damageSources().drown(), 2.0F);
            }
        } else {
            setAirSupply(300);
        }
    }

    @Override
    public int getMaxAirSupply() {
        return swimmer() ? 300 : super.getMaxAirSupply();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        String move = baseSpecies().move();
        return !"hover".equals(move) && !"glide".equals(move) && !"flyer".equals(move) && !"perch".equals(move)
                && super.causeFallDamage(distance, multiplier, source); // v2.22.0: nor the Picore-lune (CI: hurt by fall)
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
        if (!airborne()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    /** The Plieur climbs the jade trunks it walks into. */
    @Override
    public boolean onClimbable() {
        if (("glide".equals(baseSpecies().move()) || climber()) && horizontalCollision) {
            return true;
        }
        if (climber() && climbing()) {
            return true; // the client knows it climbs too (no jitter)
        }
        return super.onClimbable();
    }

    /**
     * v2.35.0 - a body between 0.75 and 1 block wide standing at the exact centre of a block (an egg sets it there) never
     * counted the first point of its way as reached, by a rounding of the game's own check, and stood like a statue
     * (seen in the CI with the Rempart): the point it stands on is passed.
     */
    @Override
    protected void customServerAiStep() {
        if (familier) {
            dev.behemothmoon.alliances.Familier.voler(this); // v2.49.0
            return;
        }
        super.customServerAiStep();
        if (dev.behemothmoon.alliances.Serviteurs.est(this)) {
            dev.behemothmoon.alliances.Serviteurs.vivre(this);
            if (isRemoved()) {
                return;
            }
        }
        if (pierre != null && tickCount % 40 == 3) {
            dev.behemothmoon.ronde.Soldats.verifier(this);
        }
        if (tickCount % 20 == 0 && baseSpecies().behavior.has("mend") && getHealth() < getMaxHealth() && tickCount - getLastHurtByMobTimestamp() > 120) {
            heal(getMaxHealth() * LegionBrain.f(baseSpecies().behavior, "mend", 0.0F)); // v2.36.0 - left in peace, the golem closes its cracks
        }
        float w = getBbWidth();
        var path = w > 0.75F && w < 1.0F ? getNavigation().getPath() : null;
        if (path != null && !path.isDone()) {
            net.minecraft.core.BlockPos n = path.getNextNodePos();
            if (Math.abs(getX() - n.getX() - 0.5) < 0.08 && Math.abs(getZ() - n.getZ() - 0.5) < 0.08 && Math.abs(getY() - n.getY()) < 1.0) {
                path.advance();
            }
        }
    }

    /** The world position and direction of a model-space effect point ({x,y,z,dx,dy,dz}), for the body's heading. */
    public net.minecraft.world.phys.Vec3[] fxWorld(float[] local, float yaw) {
        float r = yaw * net.minecraft.util.Mth.DEG_TO_RAD;
        float c = net.minecraft.util.Mth.cos(r), sn = net.minecraft.util.Mth.sin(r);
        net.minecraft.world.phys.Vec3 p = position().add(local[0] * c - local[2] * sn, local[1], local[0] * sn + local[2] * c);
        net.minecraft.world.phys.Vec3 d = new net.minecraft.world.phys.Vec3(local[3] * c - local[5] * sn, local[4], local[3] * sn + local[5] * c);
        return new net.minecraft.world.phys.Vec3[]{p, d.normalize()};
    }

    /** v2.26.0 - the Legion is not led on a lead; a Tusker calmed with a Ration de siege is. */
    @Override
    public boolean canBeLeashed(Player player) {
        if (LegionBrain.legion(this) && !(TuskerLife.is(this) && TuskerLife.calmed(this))) {
            return false;
        }
        return super.canBeLeashed(player);
    }

    /** v2.19.0 - the Dragon does not choke in the roots of its den (its box is small for its body). */
    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        if (baseSpecies().behavior.has("no_suffocation") && source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    /** v2.18.1 - the swimmers spawn in the water (a plain mob refuses any liquid in its box: no fish ever spawned). */
    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return swimmer() ? level.isUnobstructed(this) : super.checkSpawnObstruction(level);
    }

    /**
     * v2.21.0 - the small life ValLife places (canopies, air, galleries, caves) stays while someone is within 96 blocks
     * (it used to vanish at random beyond 32 blocks, before anyone could see it); the caps keep their number low.
     */
    @Override
    public void checkDespawn() {
        if ("ambient".equals(baseSpecies().category) && !baseSpecies().behavior.has("persistent") && !hasCustomName() && !isPersistenceRequired()) {
            if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && shouldDespawnInPeaceful()) {
                discard();
                return;
            }
            Player p = level().getNearestPlayer(this, -1.0);
            if (p == null || p.distanceToSqr(this) > 96.0 * 96.0) {
                discard();
            } else {
                noActionTime = 0;
            }
            return;
        }
        super.checkDespawn();
    }

    /**
     * v2.21.0 (Alexandre: noises for nothing all the time; the CI counted 2 000 splashes in 2 minutes) - the fish live
     * in the water: no splash each time their back breaks the surface, no generic swimming sound (their clips have
     * their own, soft); the others splash at most once every 5 s.
     */
    private int lastSplash = -1000;

    @Override
    protected void doWaterSplashEffect() {
        if (swimmer() || tickCount - lastSplash < 100) {
            return;
        }
        lastSplash = tickCount;
        super.doWaterSplashEffect();
    }

    private int lastSwim = -1000;
    private int lastDive = -1000;

    @Override
    protected void playSwimSound(float volume) {
        if (tickCount - lastSwim < (swimmer() ? 60 : 40)) {
            return;
        }
        lastSwim = tickCount;
        if (swimmer()) {
            playKind("swim"); // its own soft swish, at most every 3 s
        } else {
            super.playSwimSound(volume * 0.5F);
        }
    }

    /** v2.21.0 - experience when a player kills it, as the Overworld's creatures ("xp": [min, max] in the species file). */
    @Override
    public int getExperienceReward() {
        CreatureSpecies s = baseSpecies();
        int min = s.xp[0], max = s.xp[1];
        return min + (max > min ? getRandom().nextInt(max - min + 1) : 0);
    }

    @Override
    public boolean shouldDropExperience() {
        return !dev.behemothmoon.alliances.Serviteurs.est(this) && !(ValcorneLife.is(this) && ValcorneLife.young(this)) && !baby() && super.shouldDropExperience();
    }

    /** v2.21.0 - the variant says what it is: "Valcorne mâle", "Valcorne femelle", "Petit Valcorne". */
    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        // (v2.36.0 - the Val's soldiers: three looks of one soldier, one name)
        if (!baseSpecies().variants.isEmpty() && !baseSpecies().behavior.has("guard")) {
            return net.minecraft.network.chat.Component.translatable("entity.behemothmoon." + species().id);
        }
        return super.getTypeName();
    }

    /** v2.25.0 - the Legion's soldiers are monsters: none in Peaceful. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return "monster".equals(baseSpecies().category);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !baseSpecies().behavior.has("persistent") && !hasCustomName() && owner == null;
    }

    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (!level().isClientSide && dev.behemothmoon.alliances.Serviteurs.est(this)) {
            return dev.behemothmoon.alliances.Serviteurs.clic(this, player, hand); // v2.49.0
        }
        net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof net.minecraft.world.item.SpawnEggItem egg && egg.spawnsEntity(held.getTag(), getType())
                && ValcorneLife.is(this) && !ValcorneLife.young(this)) {
            // v2.21.0: as in the Overworld, a spawn egg used on an adult gives a young
            if (!level().isClientSide) {
                ValcorneLife.youngFromEgg(this, player);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (dev.behemothmoon.val.GolemDuVal.is(this)) {
            net.minecraft.world.InteractionResult mended = dev.behemothmoon.val.GolemDuVal.mend(this, player, hand); // v2.35.0
            if (mended != null) {
                return mended;
            }
        }
        net.minecraft.world.InteractionResult scaled = dev.behemothmoon.farm.FaunaGoods.scale(this, player, hand);
        if (scaled != null) {
            return scaled;
        }
        net.minecraft.world.InteractionResult r = CreatureBrain.interact(this, player, hand);
        return r != null ? r : super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // v2.26.0 - what it does not feel (a golem in its recess, a bat on its vault) wakes nothing and drops no tail
        if (!level().isClientSide && isInvulnerableTo(source)) {
            return false;
        }
        if (!level().isClientSide && dev.behemothmoon.alliances.Serviteurs.est(this) && dev.behemothmoon.alliances.Serviteurs.epargne(this, source)) {
            return false; // v2.49.0
        }
        // v2.27.0 - the Graveur's rune of repulsion
        if (!level().isClientSide) {
            LegionBrain.repulse(this, source);
        }
        // v2.25.0 - a Legionnaire's shield stops a blow from the front; the Legion does not hurt itself
        if (!level().isClientSide && (LegionBrain.legion(this) && LegionBrain.legion(source.getEntity()) || LegionBrain.blocks(this, source))) {
            return false;
        }
        if (!level().isClientSide && ScarletFauna.intercept(this, source)) {
            return false;
        }
        if (baseSpecies().behavior.has("absorb") && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= 1.0F - LegionBrain.f(baseSpecies().behavior, "absorb", 0.0F); // v2.36.0 - the golem: its stone turns part of every blow
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            CreatureBrain.onHurt(this, source);
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.world.damagesource.DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (ValcorneLife.is(this)) {
            ValcorneLife.drops(this, source, looting);
        }
    }

    /** With a defeat clip, the body stays the time of the clip before vanishing. */
    @Override
    protected void tickDeath() {
        CreatureSpecies s = species();
        if (s.has(s.death)) {
            if (deathTime == 0 && !level().isClientSide) {
                steps.clear();
                play(s.death, false);
            }
            ++deathTime;
            if (deathTime >= (int) (s.duration(s.death) * 20.0F) + 10 && !level().isClientSide && !isRemoved()) {
                level().broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
            return;
        }
        super.tickDeath();
    }

    // ------------------------------------------------------------------ sounds (v2.19.0)

    /** The sound event of a kind in the species' "sounds" block (young variants try "young_<kind>" first). */
    public net.minecraft.sounds.SoundEvent sound(String kind) {
        CreatureSpecies s = species();
        if (!s.behaviorSounds().has("events")) {
            return null;
        }
        var ev = s.behaviorSounds().getAsJsonObject("events");
        if (s.id.endsWith("_petit") && ev.has("young_" + kind)) {
            kind = "young_" + kind;
        }
        return ev.has(kind) ? dev.behemothmoon.registry.ModCreatureSounds.byName(ev.get(kind).getAsString()) : null;
    }

    public void playKind(String kind) {
        net.minecraft.sounds.SoundEvent e = sound(kind);
        if (e != null) {
            playSound(e, getSoundVolume(), getVoicePitch());
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        if (isInWater() && swimmer() || clip().endsWith("sommeil") || asleep) {
            return null;
        }
        return sound("ambient");
    }

    @Override
    public int getAmbientSoundInterval() {
        var snd = species().behaviorSounds();
        return snd.has("interval") ? snd.get("interval").getAsInt() : 240;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        net.minecraft.sounds.SoundEvent e = sound("hurt");
        return e != null ? e : super.getHurtSound(source);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        net.minecraft.sounds.SoundEvent e = sound("death");
        return e != null ? e : super.getDeathSound();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.sounds.SoundEvent e = isInWater() && sound("wade") != null ? sound("wade") : sound("step");
        // v2.33.0 - its running steps, when it has its own (the royal guards)
        if (!isInWater() && clip().equals(species().run) && sound("run_step") != null) {
            e = sound("run_step");
        }
        if (e != null) {
            playSound(e, 1.0F, getVoicePitch());
        } else if (!airborne()) {
            super.playStepSound(pos, state);
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.95F + getRandom().nextFloat() * 0.1F;
    }

    private String soundClip = "";
    private float soundClipTime = -1.0F;

    /** Server: the sounds a clip carries at given times ("sondage": the two knocks), every cycle for the loops. */
    private void tickClipSounds() {
        CreatureSpecies s = species();
        var snd = s.behaviorSounds();
        String c = clip();
        if (!snd.has("clips") || c.isEmpty()) {
            return;
        }
        float dur = s.duration(c);
        float t = (level().getGameTime() - clipStart()) / 20.0F;
        if (!c.equals(soundClip)) {
            soundClip = c;
            soundClipTime = -0.001F;
        }
        if (clipLoops() && dur > 0.0F) {
            t = t % dur;
        }
        float prev = soundClipTime;
        soundClipTime = t;
        dev.behemothmoon.farm.FaunaGoods.tick(this, c, prev, t);
        var clips = snd.getAsJsonObject("clips");
        if (!clips.has(c)) {
            return;
        }
        for (var e : clips.getAsJsonArray(c)) {
            var a = e.getAsJsonArray();
            float at = a.get(0).getAsFloat();
            boolean crossed = prev <= t ? prev < at && at <= t : at > prev || at <= t;
            if (crossed) {
                playKind(a.get(1).getAsString());
            }
        }
    }

    // ------------------------------------------------------------------ actions (v2.18.0)

    /** One clip of an action: looping ones are held for their ticks, the others play once. */
    private record Step(String clip, boolean loop, int ticks) {
    }

    private final java.util.ArrayDeque<Step> steps = new java.util.ArrayDeque<>();
    private long stepEnd;
    private float lockedYaw = Float.NaN;
    /** v2.35.0 - the points of the prism mage's crystal fault under way (ValArts). */
    java.util.List<net.minecraft.world.phys.Vec3> arts;
    /** v2.35.0 - on its round along the patrol paving, leading or following (ValArts.RoundGoal). */
    boolean patrol;
    private boolean airborne;
    /** A looping clip imposed by a goal while it moves the creature (flight, glide, stalking); null otherwise. */
    public String motion;
    /** v2.28.0 - asleep (the Drake on its nest): it sees no one. */
    public boolean asleep;
    /** v2.29.0 - a Valcorne fed by hand or born of breeding (the trough draws only these), the trough's benefit's end,
     * a Lava Golem breaking through a wall (the seismograph's "drilling"). */
    public boolean domestic;
    public long drinkUntil;
    public long drillUntil;
    /** Fleeing: its run clip as soon as it moves. */
    public boolean fleeing;
    private int movingTicks;
    private int stillTicks;
    private boolean moving;
    private float yawRate;
    /** Territory anchor (Dragon) and trust gained with fodder (Valcorne). */
    public net.minecraft.core.BlockPos home;
    /** v2.41.0 - the round stone he belongs to (ronde/PierreDeRonde), his rank among its soldiers, how far apart they stand, its orders. */
    public net.minecraft.core.BlockPos pierre;
    public int rang, effectif;
    /** v2.50.0 - posted high in a stronghold: he sees and strikes far, and keeps his place. */
    public boolean guet;
    public double ecart = 1.6;
    public dev.behemothmoon.ronde.PierreDeRonde.Consigne consigne;
    /** Laid down with a building that was saved with its soldiers: not one of them. */
    public boolean copie;
    public int habituation;
    /** v2.20.0 - Valcorne husbandry (ValcorneLife): feeding, pairing, recovery, growth, moult; game-time deadlines. */
    public long lastFeed = -1000L;
    /** v2.21.0 - called by the herder's horn: who, and until when (not saved). */
    public java.util.UUID calledBy;
    public long calledUntil;
    public long loveUntil;
    public java.util.UUID partner;
    public long pairSince;
    public long breedCooldownUntil;
    public long bornAt = -1L;
    public int sex = -1;
    public long mueNext;
    /** v2.20.0 - deadlines of what the creature leaves (FaunaGoods): [0] pollen/plaquette/scales, [1] membrane. */
    public final long[] goodsNext = new long[2];
    /** Last alarm (hit, herd call) and where the threat was. */
    public long lastAlarm = -1000L;
    public net.minecraft.world.phys.Vec3 threat;
    /** Oriflamme: rising until this game time. */
    public long riseUntil;
    /** A flight asked for (Echassier fleeing, Dragon changing spot): where to land; low = skims the ground or water. */
    public net.minecraft.world.phys.Vec3 flightTarget;
    public boolean flightLow;
    public boolean flying;
    /** v2.22.0 - the Kraken's hold: who it holds and until when (not saved: a reload frees him). */
    public java.util.UUID held;
    public long heldUntil;
    /** v2.22.0 - the Pelerin's wake, open to the Fusants until this game time. */
    public long wakeUntil;
    /** v2.22.1 - the prey a hunter is after (the pack shares it); not saved. */
    public LivingEntity hunting;
    /** v2.23.0 - the player who tamed it (Loup des iles), saved. */
    public java.util.UUID owner;
    /** v2.49.0 - a soldier of the Legion in its owner's service (alliances.Serviteurs): the ticks left to it; raised by the Scarlet Focus or bound by the oath. */
    public int service;
    public boolean releve;
    /** v2.49.0 - a familiar Moonpecker (alliances.Familier): nothing of it is saved. */
    public boolean familier;
    public int immobile, coups, patience;
    public net.minecraft.core.BlockPos minerai;
    public net.minecraft.world.item.ItemStack trouvaille = net.minecraft.world.item.ItemStack.EMPTY;

    public void familier(boolean on) {
        familier = on;
        entityData.set(FAMILIER, on);
    }

    @Override
    public boolean shouldBeSaved() {
        return !familier && super.shouldBeSaved();
    }

    @Override
    public boolean isPickable() {
        return !entityData.get(FAMILIER) && super.isPickable();
    }

    @Override
    protected void pushEntities() {
        if (!entityData.get(FAMILIER)) {
            super.pushEntities();
        }
    }

    /** What the other mods read: only a servant of the Legion says whose it is (the tamed wolves are as before). */
    @Override
    public java.util.UUID getOwnerUUID() {
        return dev.behemothmoon.alliances.Serviteurs.est(this) ? owner : null;
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity e) {
        return dev.behemothmoon.alliances.Serviteurs.est(this) && e != null && e.getUUID().equals(owner) || super.isAlliedTo(e);
    }

    @Override
    protected void dropAllDeathLoot(net.minecraft.world.damagesource.DamageSource source) {
        if (!dev.behemothmoon.alliances.Serviteurs.est(this)) {
            super.dropAllDeathLoot(source);
        }
    }
    /** v2.23.0 - a tamed wolf: sitting, harnessed, its next brushing, called back by the whistle until. */
    public boolean sitting;
    public boolean harnessed;
    public long brushNext;
    public long recalled;

    /**
     * Plays a sequence ("se-couche", "sommeil*", "se-releve": the starred clip loops for hold ticks) with the body
     * still, facing yaw (NaN = as it is).
     */
    public void perform(int hold, float yaw, String... seq) {
        steps.clear();
        CreatureSpecies s = species();
        for (String c : seq) {
            boolean loop = c.endsWith("*");
            String clip = loop ? c.substring(0, c.length() - 1) : c;
            if (s.has(clip)) {
                steps.add(new Step(clip, loop, loop ? Math.max(20, hold) : Math.max(1, (int) (s.duration(clip) * 20.0F))));
            }
        }
        lockedYaw = Float.isNaN(yaw) ? getYRot() : yaw;
        stepEnd = 0;
        advanceStep();
    }

    /** v2.25.0 - an action that keeps facing its foe until its blow (the Legion). */
    public void setLockedYaw(float yaw) {
        if (!Float.isNaN(lockedYaw)) {
            lockedYaw = yaw;
        }
    }

    public boolean busy() {
        return !steps.isEmpty() || stepEnd > level().getGameTime();
    }

    public void stopActions() {
        steps.clear();
        stepEnd = 0;
        lockedYaw = Float.NaN;
    }

    /** v2.36.0 - the model's own clip being played, and the time in it (a clip may be another one at its own pace). */
    public String sourceClip() {
        return species().source(clip());
    }

    public float sourceTime(float partial) {
        return species().sourceTime(clip(), clipTime() + partial / 20.0F);
    }

    /** Time (seconds) since the current action clip started. */
    public float clipTime() {
        return (level().getGameTime() - clipStart()) / 20.0F;
    }

    private void advanceStep() {
        Step st = steps.poll();
        if (st == null) {
            stepEnd = 0;
            lockedYaw = Float.NaN;
            return;
        }
        play(st.clip, st.loop);
        stepEnd = level().getGameTime() + st.ticks;
    }

    private void tickActions() {
        if (stepEnd == 0 && steps.isEmpty()) {
            return;
        }
        if (level().getGameTime() >= stepEnd) {
            advanceStep();
        }
        if (!Float.isNaN(lockedYaw)) {
            navigation.stop();
            setYRot(lockedYaw);
            yBodyRot = lockedYaw;
            yHeadRot = lockedYaw;
            setXxa(0.0F);
            setZza(0.0F);
        }
    }

    // ------------------------------------------------------------------ clips

    public String clip() {
        return entityData.get(CLIP);
    }

    public int clipStart() {
        return entityData.get(CLIP_START);
    }

    public boolean clipLoops() {
        return entityData.get(CLIP_LOOP);
    }

    /** Khar'Zuul - speed an action clip plays at (1: as made). */
    public float clipRate() {
        return 1.0F;
    }

    /** Khar'Zuul - blocks per second a loop was made for, besides the species' own walk and run (0: it keeps its own pace). */
    public float loopSpeed(String clip) {
        CreatureSpecies s = species();
        if (s.peace != null) { // (the walk and the run with the weapons away keep the ground as the others do)
            return clip.equals(s.peace[1]) ? s.walkSpeed : clip.equals(s.peace[2]) ? s.runSpeed : 0.0F;
        }
        return 0.0F;
    }

    /** Server: plays a clip from its start (loop: a cycle; otherwise an action, then back to moving). */
    public void play(String clip, boolean loop) {
        if (level().isClientSide || !species().clips.containsKey(clip)) {
            return;
        }
        entityData.set(CLIP, clip);
        entityData.set(CLIP_START, (int) level().getGameTime());
        entityData.set(CLIP_LOOP, loop);
    }

    /** Test command: plays this clip and keeps it (looping) until released. */
    public boolean hold(String clip) {
        if (clip == null || clip.isEmpty()) {
            entityData.set(CLIP_HELD, false);
            lockedYaw = Float.NaN;
            return true;
        }
        stopActions();
        if (!species().clips.containsKey(clip)) {
            return false;
        }
        play(clip, true);
        entityData.set(CLIP_HELD, true);
        lockedYaw = getYRot();
        return true;
    }

    /** Ground speed in blocks per second (for the clip choice and its playback speed). */
    public float groundSpeed() {
        double dx = getX() - xo;
        double dz = getZ() - zo;
        return (float) Math.sqrt(dx * dx + dz * dz) * 20.0F;
    }

    /** v2.22.0 - a leap that plays its clips ("jump": [leap, landing]; Sautefaille, Loup des iles); landing pending. */
    private boolean leapt;
    private boolean wasInWater;

    @Override
    protected void jumpFromGround() {
        super.jumpFromGround();
        CreatureSpecies s = species();
        if (!level().isClientSide && s.behavior.has("jump") && !busy()) {
            var seq = s.behavior.getAsJsonArray("jump");
            if (seq.size() > 0 && s.has(seq.get(0).getAsString())) {
                play(seq.get(0).getAsString(), false);
                leapt = true;
            }
        }
    }

    @Override
    public boolean isPushable() {
        return !"fixed".equals(baseSpecies().move()) && !entityData.get(FAMILIER) && super.isPushable();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            CreatureSpecies sp = species();
            if (leapt && onGround() && tickCount > 1) {
                leapt = false;
                var seq = sp.behavior.has("jump") ? sp.behavior.getAsJsonArray("jump") : null;
                if (seq != null && seq.size() > 1 && !busy()) {
                    play(seq.get(1).getAsString(), false);
                }
            }
            if (climber()) {
                boolean c = horizontalCollision && !isInWater();
                if (c != climbing()) {
                    entityData.set(CLIMBING, c);
                }
            }
            boolean inWater = isInWater();
            if (inWater && !wasInWater && sp.behavior.has("dive") && !busy() && tickCount > 20 && tickCount - lastDive > 200) {
                // v2.28.0 (Alexandre: a Prionosuchus stuck at a bank splashed without end) - at most every 10 s
                lastDive = tickCount;
                play(sp.behavior.get("dive").getAsString(), false); // Fendecume: plongee as it goes in
            }
            wasInWater = inWater;
            if (isAlive()) {
                RegolithBrain.tick(this);
            }
            if (entityData.get(CLIP_HELD)) {
                // test command: the clip plays in place, facing where it was (the dragon's crystals stay in their axis)
                navigation.stop();
                if (Float.isNaN(lockedYaw)) {
                    lockedYaw = getYRot();
                }
                setYRot(lockedYaw);
                yBodyRot = lockedYaw;
                yHeadRot = lockedYaw;
            } else {
                tickActions();
            }
            updateClip();
            tickClipSounds();
            if (tickCount % 10 == 0 && isAlive() && baseSpecies().id.equals("sautefaille_du_croissant")) {
                dev.behemothmoon.farm.RegolithGoods.tickSautefaille(this); // v2.23.0
            }
            if (tickCount % 10 == 3 && isAlive() && TuskerLife.is(this)) {
                TuskerLife.tick(this); // v2.26.0: the kept Tusker
            }
            if (tickCount % 20 == 7 && isAlive()) {
                dev.behemothmoon.farm.RegolithGoods.moult(this); // v2.23.0: the Regolithe's moults
            }
            if (tickCount % 10 == 0 && ValcorneLife.is(this) && isAlive()) {
                ValcorneLife.tick(this);
            }
        }
    }

    /** v2.44.0 - the weapons are out, and until when they stay so (the scouts of the Vale). */
    private boolean armes;
    private long guerreJusque;

    /** A foe is there: are the weapons still on their way out of their scabbards? (Begins it if they are not out.) */
    public boolean degaine() {
        CreatureSpecies s = species();
        if (s.peace == null) {
            return false;
        }
        if (!armes) {
            armes = true;
            guerreJusque = level().getGameTime() + 80;
            play(s.peace[moving ? 4 : 3], false);
            return true;
        }
        return (clip().equals(s.peace[3]) || clip().equals(s.peace[4])) && level().getGameTime() - clipStart() < s.duration(clip()) * 20.0F;
    }

    /**
     * No action under way: the standing, walking or running cycle that matches the movement, with some hysteresis
     * (no flicker between standing and walking), or the motion clip a goal imposes.
     */
    protected void updateClip() { // (v2.44.0: and, for those who put their weapons away, only drawn while there is a foe)
        if (entityData.get(CLIP_HELD) || isDeadOrDying()) {
            return;
        }
        CreatureSpecies s = species();
        String current = clip();
        long maintenant = level().getGameTime();
        if (s.peace != null && (getTarget() != null && getTarget().isAlive() || hurtTime > 0)) {
            guerreJusque = maintenant + 80; // (the blades stay out four seconds after the last foe)
        }
        if (stepEnd != 0 || !steps.isEmpty()) {
            armes |= s.peace != null && maintenant < guerreJusque; // (struck at once: no time to draw)
            return;
        }
        boolean actionRunning = !clipLoops() && !current.isEmpty()
                && level().getGameTime() - clipStart() < s.duration(current) * 20.0F;
        if (actionRunning) {
            return;
        }
        if (!Float.isNaN(lockedYaw) && entityData.get(CLIP_HELD) == Boolean.FALSE) {
            lockedYaw = Float.NaN;
        }
        float v = swimmer() || airborne() ? (float) getDeltaMovement().length() * 20.0F : groundSpeed();
        if (v > 0.25F) {
            movingTicks++;
            stillTicks = 0;
        } else if (v < 0.1F) {
            stillTicks++;
            movingTicks = 0;
        }
        if (!moving && movingTicks >= 3) {
            moving = true;
        } else if (moving && stillTicks >= 6) {
            moving = false;
        }
        yawRate += (Math.abs(net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO)) - yawRate) * 0.3F;
        boolean paix = s.peace != null && !armes;
        if (s.peace != null && armes != maintenant < guerreJusque && !isInWater()) {
            armes = !armes;
            play(s.peace[(armes ? 3 : 5) + (moving ? 1 : 0)], false);
            return;
        }
        String wanted;
        String waterMove = s.behavior.has("water_move") ? s.behavior.get("water_move").getAsString() : "";
        if (motion != null && s.has(motion)) {
            wanted = motion;
        } else if (!waterMove.isEmpty() && isInWater() && !onGround()) {
            // v2.22.0 - an amphibian swims in the water (Fendecume: nage), on the lookout when still (affut)
            wanted = moving ? waterMove : s.behavior.has("water_idle") ? s.behavior.get("water_idle").getAsString() : s.idle;
        } else if (swimmer() && !isInWater()) {
            wanted = s.has("hors-eau") ? "hors-eau" : s.idle;
        } else if (moving && fleeing && s.has(s.run)) {
            wanted = s.peace != null && !armes ? s.peace[2] : s.run;
        } else if (moving) {
            String turn = s.behavior.has("turn_clip") ? s.behavior.get("turn_clip").getAsString() : "";
            if (s.has(turn) && yawRate > 7.0F && getRandom().nextInt(4) == 0) {
                play(turn, false);
                return;
            }
            boolean run = s.has(s.run) && v > (s.walkSpeed + s.runSpeed) * 0.5F * s.speedFactor
                    && !(current.equals(paix ? s.peace[1] : s.walk) && v < (s.walkSpeed + s.runSpeed) * 0.6F * s.speedFactor);
            wanted = paix ? s.peace[run ? 2 : 1] : run ? s.run : s.has(s.walk) ? s.walk : s.idle;
        } else {
            // v2.34.0 - a rest of its own while it fights (the royal guard: sword planted at rest, on guard in a fight)
            wanted = paix ? s.peace[0] : getTarget() != null && s.behavior.has("combat_idle") ? s.behavior.get("combat_idle").getAsString() : s.idle;
        }
        if (!wanted.isEmpty() && (!wanted.equals(current) || !clipLoops())) {
            play(wanted, true);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ScarletState", entityData.get(STATE));
        if (desarme()) {
            tag.putBoolean("Desarme", true);
        }
        if (tailAt >= 0) {
            tag.putLong("TailAt", tailAt);
        }
        CreatureSpecies b = baseSpecies();
        if (!b.variants.isEmpty()) {
            tag.putString("Variant", b.variants.get(Math.floorMod(variant(), b.variants.size())));
        }
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
        if (pierre != null) {
            tag.putLong("PierreDeRonde", pierre.asLong());
            tag.putUUID("PierreMoi", getUUID());
        }
        if (habituation > 0) {
            tag.putInt("Habituation", habituation);
        }
        tag.putLongArray("GoodsNext", goodsNext);
        // v2.23.0 - the Regolithe: moults, the Sautefaille's young and love, the tamed wolf
        tag.putLong("MoultNext", mueNext);
        if (baby()) {
            tag.putBoolean("Baby", true);
        }
        if (baseSpecies().id.equals("sautefaille_du_croissant") || TuskerLife.is(this)) {
            tag.putLong("LoveUntil", loveUntil);
            tag.putLong("BreedCooldownUntil", breedCooldownUntil);
            tag.putLong("BornAt2", bornAt);
            tag.putFloat("Growth", growth());
        }
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putBoolean("Sitting", sitting);
            tag.putBoolean("Harnessed", harnessed);
            tag.putLong("BrushNext", brushNext);
            tag.putInt("Service", service);
            tag.putBoolean("Raised", releve);
        }
        if (ValcorneLife.is(this)) {
            tag.putLong("LoveUntil", loveUntil);
            if (partner != null) {
                tag.putUUID("Partner", partner);
            }
            tag.putLong("PairSince", pairSince);
            tag.putLong("BreedCooldownUntil", breedCooldownUntil);
            tag.putLong("BornAt", bornAt);
            tag.putInt("Sex", sex);
            tag.putLong("MoultNext", mueNext);
            tag.putFloat("Growth", growth());
            tag.putBoolean("Domestic", domestic);
            tag.putLong("DrinkUntil", drinkUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        desarmer(tag.getBoolean("Desarme"));
        entityData.set(STATE, tag.getInt("ScarletState"));
        tailAt = tag.contains("TailAt") ? tag.getLong("TailAt") : -1L;
        if (tag.contains("Home")) {
            home = net.minecraft.core.BlockPos.of(tag.getLong("Home"));
        }
        if (tag.contains("PierreDeRonde")) {
            pierre = net.minecraft.core.BlockPos.of(tag.getLong("PierreDeRonde"));
            copie = !tag.hasUUID("PierreMoi") || !tag.getUUID("PierreMoi").equals(getUUID());
        }
        habituation = tag.getInt("Habituation");
        if (tag.contains("MoultNext")) {
            mueNext = tag.getLong("MoultNext");
        }
        if (tag.getBoolean("Baby")) {
            setBaby(true);
        }
        if (tag.contains("BornAt2")) {
            loveUntil = tag.getLong("LoveUntil");
            breedCooldownUntil = tag.getLong("BreedCooldownUntil");
            bornAt = tag.getLong("BornAt2");
            setGrowth(tag.getFloat("Growth"));
        }
        if (tag.hasUUID("Owner")) {
            owner = tag.getUUID("Owner");
            service = tag.getInt("Service");
            releve = tag.getBoolean("Raised");
            sitting = tag.getBoolean("Sitting");
            brushNext = tag.getLong("BrushNext");
            if (tag.getBoolean("Harnessed")) {
                dev.behemothmoon.farm.RegolithGoods.harness(this, true);
            }
        }
        long[] gn = tag.getLongArray("GoodsNext");
        System.arraycopy(gn, 0, goodsNext, 0, Math.min(gn.length, goodsNext.length));
        if (tag.contains("BornAt")) {
            loveUntil = tag.getLong("LoveUntil");
            partner = tag.hasUUID("Partner") ? tag.getUUID("Partner") : null;
            pairSince = tag.getLong("PairSince");
            breedCooldownUntil = tag.getLong("BreedCooldownUntil");
            bornAt = tag.getLong("BornAt");
            sex = tag.getInt("Sex");
            mueNext = tag.getLong("MoultNext");
            setGrowth(tag.getFloat("Growth"));
            domestic = tag.getBoolean("Domestic");
            drinkUntil = tag.getLong("DrinkUntil");
        }
        CreatureSpecies b = baseSpecies();
        if (tag.contains("Variant") && !b.variants.isEmpty()) {
            String name = tag.getString("Variant");
            for (int i = 0; i < b.variants.size(); i++) {
                // "valcorne_petit" or just "petit"
                if (b.variants.get(i).equals(name) || b.variants.get(i).endsWith("_" + name)) {
                    setVariant(i);
                    applySpeciesAttributes();
                }
            }
        }
    }

    /** The big ones are drawn beyond their hitbox (wings, tails): keep them on screen. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        CreatureSpecies s = species();
        double r = Math.max(s.width, s.height) * 1.5 * Math.max(1.0F, s.scale);
        return getBoundingBox().inflate(r, r * 0.5, r);
    }
}
