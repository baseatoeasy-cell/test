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

    private CreatureSpecies species;

    public BehemoonCreature(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
    }

    public CreatureSpecies species() {
        if (species == null) {
            var key = ForgeRegistries.ENTITY_TYPES.getKey(getType());
            species = CreatureSpecies.get(key == null ? "unknown" : key.getPath());
        }
        return species;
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    /** The big ones are drawn beyond their hitbox (wings, tails): keep them on screen. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        CreatureSpecies s = species();
        double r = Math.max(s.width, s.height) * 1.5 * Math.max(1.0F, s.scale);
        return getBoundingBox().inflate(r, r * 0.5, r);
    }
}
