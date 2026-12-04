package dev.behemothmoon.creature;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * v2.17.0 - the common body of the bestiary's creatures: a mob drawn from its GLB, whose clip is chosen by the server
 * and synchronised (clip name, game time it started, looping or not). Without an action clip, the server picks the
 * standing / walking / running clip from the real ground speed; the client plays it at the speed that keeps the
 * feet on the ground (the clips are cycles in place: the entity moves once, by its own physics).
 * <p>This first version has a plain wandering behaviour; each species gets its own behaviour from its sheet later.
 */
public class BehemoonCreature extends PathfinderMob {

    private static final EntityDataAccessor<String> CLIP = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> CLIP_START = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLIP_LOOP = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    /** A clip forced by the test command: kept until another command. */
    private static final EntityDataAccessor<Boolean> CLIP_HELD = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.BOOLEAN);
    /** Index in the species' variants (Valcorne: male, female, young); 0 when it has none. */
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BehemoonCreature.class, EntityDataSerializers.INT);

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

    public int variant() {
        return entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        entityData.set(VARIANT, variant);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (VARIANT.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        CreatureSpecies s = species();
        return net.minecraft.world.entity.EntityDimensions.scalable(s.width, s.height);
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType reason,
            @org.jetbrains.annotations.Nullable net.minecraft.world.entity.SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag) {
        CreatureSpecies b = baseSpecies();
        if (!b.variants.isEmpty() && (tag == null || !tag.contains("Variant"))) {
            int total = b.variantWeights.stream().mapToInt(Integer::intValue).sum();
            int roll = getRandom().nextInt(Math.max(1, total));
            for (int i = 0; i < b.variants.size(); i++) {
                roll -= b.variantWeights.get(i);
                if (roll < 0) {
                    setVariant(i);
                    break;
                }
            }
        }
        applySpeciesAttributes();
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    /** A variant has its own health and speed (the young Valcorne is not the male). */
    private void applySpeciesAttributes() {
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
                .add(Attributes.ATTACK_DAMAGE, Math.max(1.0, s.attack))
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CLIP, "");
        entityData.define(CLIP_START, 0);
        entityData.define(CLIP_LOOP, true);
        entityData.define(CLIP_HELD, false);
        entityData.define(VARIANT, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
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
            return true;
        }
        if (!species().clips.containsKey(clip)) {
            return false;
        }
        play(clip, true);
        entityData.set(CLIP_HELD, true);
        return true;
    }

    /** Ground speed in blocks per second (for the clip choice and its playback speed). */
    public float groundSpeed() {
        double dx = getX() - xo;
        double dz = getZ() - zo;
        return (float) Math.sqrt(dx * dx + dz * dz) * 20.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            updateClip();
        }
    }

    /** No action under way: the standing, walking or running cycle that matches the movement. */
    protected void updateClip() {
        if (entityData.get(CLIP_HELD)) {
            return;
        }
        CreatureSpecies s = species();
        String current = clip();
        boolean actionRunning = !clipLoops() && !current.isEmpty()
                && level().getGameTime() - clipStart() < s.duration(current) * 20.0F;
        if (actionRunning) {
            return;
        }
        float v = groundSpeed();
        String wanted = v > (s.walkSpeed + s.runSpeed) * 0.5F && !s.run.isEmpty() ? s.run
                : v > 0.15F && !s.walk.isEmpty() ? s.walk : s.idle;
        if (!wanted.isEmpty() && (!wanted.equals(current) || !clipLoops())) {
            play(wanted, true);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CreatureSpecies b = baseSpecies();
        if (!b.variants.isEmpty()) {
            tag.putString("Variant", b.variants.get(Math.floorMod(variant(), b.variants.size())));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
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
