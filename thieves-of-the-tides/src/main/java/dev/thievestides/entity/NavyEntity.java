package dev.thievestides.entity;

import dev.thievestides.ship.ShipEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Base of the Navy: hunts pirates and monsters, only turns on a player who attacked the Navy. */
public abstract class NavyEntity extends PathfinderMob implements Seafarer {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(NavyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> CREW_FLAGS = SynchedEntityData.defineId(NavyEntity.class, EntityDataSerializers.BYTE);
    /** (05/12) What he is busy with in his fortress (ACT_*: the arms' loop on the client), 0: nothing. */
    private static final EntityDataAccessor<Byte> ACTIVITY = SynchedEntityData.defineId(NavyEntity.class, EntityDataSerializers.BYTE);
    private final CrewState crewState = new CrewState();

    protected NavyEntity(EntityType<? extends NavyEntity> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanFloat(true);
        }
        xpReward = 5;
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new Nav(this, level);
    }

    /**
     * (05/12) His legs, with a second, longer reach: across the whole fortress to the place of his task (from a
     * dormitory to the mess hall, three floors down), in one path rather than by guesses at what lies closer. The
     * ordinary paths (a foe, a post nearby) keep the short reach, and their cost.
     */
    public static final class Nav extends GroundPathNavigation {
        private static final float FAR = 96.0F;
        private net.minecraft.world.level.pathfinder.PathFinder far;
        private net.minecraft.world.level.pathfinder.WalkNodeEvaluator farNodes;

        Nav(Mob mob, Level level) {
            super(mob, level);
        }

        /** A path the whole way to `to` (false: there is none, even far round). */
        public boolean goFar(net.minecraft.core.BlockPos to, double speed) {
            if (far == null) {
                farNodes = new net.minecraft.world.level.pathfinder.WalkNodeEvaluator();
                farNodes.setCanPassDoors(true);
                farNodes.setCanOpenDoors(true);
                farNodes.setCanFloat(true);
                far = new net.minecraft.world.level.pathfinder.PathFinder(farNodes, 4000);
            }
            net.minecraft.core.BlockPos from = mob.blockPosition();
            int r = (int) FAR + 8;
            net.minecraft.world.level.PathNavigationRegion region = new net.minecraft.world.level.PathNavigationRegion(level, from.offset(-r, -r, -r), from.offset(r, r, r));
            net.minecraft.world.level.pathfinder.Path path = far.findPath(region, mob, com.google.common.collect.ImmutableSet.of(to), FAR, 1, 1.0F);
            if (path == null) return false;
            moveTo(path, speed);
            return path.canReach();
        }
    }

    public static AttributeSupplier.Builder navyAttributes(double health, double damage, double armor) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    protected abstract int variantCount();

    protected abstract void registerAttackGoals();

    protected abstract void equip();

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
        entityData.define(CREW_FLAGS, (byte) 0);
        entityData.define(ACTIVITY, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new dev.thievestides.entity.ai.CastawayGoal(this, dev.thievestides.ship.Faction.NAVY));
        goalSelector.addGoal(3, new dev.thievestides.entity.ai.RestGoal(this));
        registerAttackGoals();
        goalSelector.addGoal(1, new PostGoal(this, Post.GUN));
        goalSelector.addGoal(4, new PostGoal(this, Post.GUARD));
        goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new SaluteGoal(this));
        goalSelector.addGoal(5, new TaskGoal(this));
        goalSelector.addGoal(6, new PostGoal(this, Post.WALK));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, NavyEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, PirateEntity.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SeaLordEntity.class, true));
        // an outlaw of the Navy is fought on sight, like the pirates (forts, ships, patrols)
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && dev.thievestides.Standing.rank(p) == dev.thievestides.Standing.Rank.OUTLAW));
        // anything else (monsters, players...) only when it attacks them first (HurtByTargetGoal above)
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        entityData.set(VARIANT, level.getRandom().nextInt(variantCount()));
        equip();
        return result;
    }

    private int blind;

    /** Orders of the fort (given again every second or so by the fort, never saved). */
    public enum Post { GUN, GUARD, WALK }
    @Nullable private net.minecraft.core.BlockPos gunPost, guardPost, walkTo;
    private long ordersAt, walkAt;

    /** Serve the gun from this spot (beside its breech). */
    public void manGun(@Nullable net.minecraft.core.BlockPos spot) {
        if (spot != null) walkTo = null;
        gunPost = spot;
        ordersAt = level().getGameTime();
    }

    /** Hold near this spot (the officer), fighting whoever comes. */
    public void guard(@Nullable net.minecraft.core.BlockPos spot) {
        if (spot != null) walkTo = null;
        guardPost = spot;
        ordersAt = level().getGameTime();
    }

    /** A walk to this spot of the fort (a round, a visit to a building). */
    public void walkTo(@Nullable net.minecraft.core.BlockPos spot) {
        walkTo = spot;
        walkAt = level().getGameTime();
    }

    @Nullable
    public net.minecraft.core.BlockPos gunPost() {
        return gunPost;
    }

    public boolean idle() {
        return gunPost == null && guardPost == null && walkTo == null && getTarget() == null && getNavigation().isDone();
    }

    @Nullable
    private net.minecraft.core.BlockPos post(Post kind) {
        if (level().getGameTime() - ordersAt > 200) gunPost = guardPost = null;   // orders not renewed: the fort forgot them
        if (level().getGameTime() - walkAt > 900) walkTo = null;                  // a walk that leads nowhere is given up
        return switch (kind) {
            case GUN -> gunPost;
            case GUARD -> guardPost;
            case WALK -> walkTo;
        };
    }

    /** Going to a post and staying there. A gunner stays at his gun unless a foe comes within a few blocks. */
    static final class PostGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final NavyEntity mob;
        private final Post kind;
        private int repath;

        PostGoal(NavyEntity mob, Post kind) {
            this.mob = mob;
            this.kind = kind;
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        private boolean wanted() {
            net.minecraft.core.BlockPos p = mob.post(kind);
            if (p == null || mob.isPassenger()) return false;
            LivingEntity t = mob.getTarget();
            double d = mob.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            return switch (kind) {
                case GUN -> t == null || t.distanceToSqr(mob) > 25.0 || d > 4.0;
                case GUARD -> t == null && d > 36.0;
                case WALK -> t == null;
            };
        }

        @Override
        public boolean canUse() {
            return wanted();
        }

        @Override
        public boolean canContinueToUse() {
            return wanted();
        }

        @Override
        public void tick() {
            net.minecraft.core.BlockPos p = mob.post(kind);
            if (p == null) return;
            double d = mob.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            if (kind == Post.GUN && d < 1.0) {
                mob.getNavigation().stop();
                return;
            }
            if (kind == Post.WALK && d < 4.0) {
                mob.walkTo = null;
                return;
            }
            if (--repath <= 0 || mob.getNavigation().isDone()) {
                repath = 20;
                mob.getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, kind == Post.WALK ? 0.6 : 1.0);
            }
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------ (05/12) the day of the fortress

    public static final int ACT_EAT = 1, ACT_READ = 2, ACT_WORK = 3, ACT_COOK = 4, ACT_TEACH = 5, ACT_MEET = 6, ACT_CHAT = 7, ACT_TRAIN = 8, ACT_SALUTE = 9;
    /** A chair's seat above its block (a cfm chair, a bench). */
    public static final double CHAIR = 0.55;
    private static final String[] MEALS = {"minecraft:bread", "minecraft:cooked_cod", "minecraft:baked_potato", "farmersdelight:fish_stew|minecraft:mushroom_stew",
            "minecraft:cooked_beef", "minecraft:cooked_salmon", "farmersdelight:beef_stew|minecraft:rabbit_stew", "minecraft:apple"};
    @Nullable private net.minecraft.core.BlockPos taskAt;
    private float taskYaw;
    private String taskKind = "";
    private String taskProp = "";
    private long taskTime;

    public int activity() {
        return entityData.get(ACTIVITY);
    }

    private void setActivity(int a) {
        if (activity() != a) entityData.set(ACTIVITY, (byte) a);
    }

    /**
     * His task of the hour, given by the fortress (and given again every second, or forgotten): where (a seat, a bed,
     * a spot to stand on), facing where, what (eat, study, read, meet, teach, train, work, cook, sleep, lounge) and with
     * what in his hand ("" for his own weapon, "a|b": a, or b without the mod of a).
     */
    public void task(@Nullable net.minecraft.core.BlockPos at, float yaw, String kind, String prop) {
        if (at == null) {
            if (taskAt != null) leaveTask();
            taskAt = null;
            return;
        }
        if (!at.equals(taskAt) || !kind.equals(taskKind)) leaveTask();
        taskAt = at.immutable();
        taskYaw = yaw;
        taskKind = kind;
        taskProp = prop;
        taskTime = level().getGameTime();
    }

    public boolean hasTask() {
        return taskAt != null && level().getGameTime() - taskTime <= 200;
    }

    @Nullable
    public net.minecraft.core.BlockPos taskAt() {
        return hasTask() ? taskAt : null;
    }

    public String taskKind() {
        return hasTask() ? taskKind : "";
    }

    /** At his task: in his seat, in his bed, or on his spot. */
    public boolean atTask() {
        net.minecraft.core.BlockPos p = taskAt();
        if (p == null) return false;
        return isSleeping() || getVehicle() instanceof SeatEntity || distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5) < 0.8;
    }

    /** Up from his seat or his bed. */
    private void leaveTask() {
        if (getVehicle() instanceof SeatEntity) stopRiding();
        if (isSleeping() && "sleep".equals(taskKind)) stopSleeping();
        setActivity(0);
    }

    private void setProp(String id) {
        net.minecraft.world.item.Item item = null;
        for (String one : id.split("\\|")) {
            item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(one.trim()));
            if (item != null && item != net.minecraft.world.item.Items.AIR) break;
            item = null;
        }
        if (item == null) return;
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(item));
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
        entityData.set(CREW_FLAGS, (byte) (entityData.get(CREW_FLAGS) | 2));
    }

    /** His own weapon back in his hand. */
    public void clearProp() {
        if (!holdsProp()) return;
        entityData.set(CREW_FLAGS, (byte) (entityData.get(CREW_FLAGS) & ~2));
        equip();
    }

    private String propFor(String kind) {
        return switch (kind) {
            case "eat" -> MEALS[Math.floorMod(getId() + (int) (level().getDayTime() / 24000L), MEALS.length)];
            case "study", "read" -> "minecraft:book";
            case "teach" -> "minecraft:stick";
            case "meet" -> "minecraft:map";
            case "train" -> "minecraft:wooden_sword";
            default -> taskProp;
        };
    }

    private int actOf(String kind, boolean seated) {
        return switch (kind) {
            case "eat" -> ACT_EAT;
            case "study", "read" -> ACT_READ;
            case "meet" -> ACT_MEET;
            case "work" -> ACT_WORK;
            case "cook" -> ACT_COOK;
            case "teach" -> ACT_TEACH;
            case "train" -> ACT_TRAIN;
            case "lounge" -> seated ? 0 : ACT_CHAT;
            default -> 0;
        };
    }

    /** The sounds and the gestures of the task, once there (each tick). */
    private void doTask(int t, boolean seated) {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        String kind = taskKind;
        String prop = propFor(kind);
        if (!prop.isEmpty() && !holdsProp()) setProp(prop);
        setActivity(actOf(kind, seated));
        int phase = (t + getId() * 7) % 400;
        double fx = -Math.sin(Math.toRadians(taskYaw)), fz = Math.cos(Math.toRadians(taskYaw));
        net.minecraft.world.phys.Vec3 front = position().add(fx, 0.0, fz);
        switch (kind) {
            case "eat" -> {
                if (phase % 40 == 16) {
                    playSound(SoundEvents.GENERIC_EAT, 0.35F, 0.9F + random.nextFloat() * 0.2F);
                    sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, getMainHandItem()),
                            getX() + fx * 0.3, getEyeY() - 0.15, getZ() + fz * 0.3, 4, 0.08, 0.05, 0.08, 0.04);
                }
            }
            case "study", "read", "meet" -> {
                if (phase % 160 == 40) playSound(SoundEvents.BOOK_PAGE_TURN, 0.5F, 0.9F + random.nextFloat() * 0.2F);
            }
            case "train" -> {
                if (phase % 22 == 0) playAnim(new int[]{SLASH_R, SLASH_L, THRUST, OVERHEAD}[random.nextInt(4)]);
                if (phase % 22 == 9) {
                    playSound(SoundEvents.ARMOR_STAND_HIT, 0.5F, 0.8F + random.nextFloat() * 0.3F);
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, getX() + fx * 2.0, getY() + 1.3, getZ() + fz * 2.0, 4, 0.2, 0.2, 0.2, 0.1);
                }
            }
            case "work" -> {
                if (prop.contains("iron")) {
                    if (phase % 21 == 5) playSound(SoundEvents.ANVIL_USE, 0.18F, 1.4F + random.nextFloat() * 0.2F);
                } else if (phase % 80 == 30) {
                    playSound(prop.contains("arrow") ? SoundEvents.VILLAGER_WORK_FLETCHER : SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 0.6F, 1.0F);
                }
            }
            case "cook" -> {
                if (phase % 60 == 10) playSound(SoundEvents.CAMPFIRE_CRACKLE, 0.8F, 1.0F);
                if (phase % 12 == 0) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, front.x, getY() + 1.05, front.z, 1, 0.15, 0.02, 0.15, 0.01);
                if (phase % 90 == 45) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, front.x, getY() + 1.1, front.z, 1, 0.05, 0.0, 0.05, 0.01);
            }
            default -> {
            }
        }
    }

    /**
     * (05/12) The Admiral passes on his inspection: up from his seat, his task left, the man stands to attention facing
     * him, the hand to the brow, until he has gone by (once a pass); then back to what he was doing.
     */
    static final class SaluteGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final NavyEntity mob;
        @Nullable private AdmiralEntity admiral;
        private int t, rest, look;

        SaluteGoal(NavyEntity mob) {
            this.mob = mob;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean free() {
            return mob.getTarget() == null && !mob.prisoner() && !mob.isSleeping() && !(mob.getVehicle() instanceof ShipEntity);
        }

        @Override
        public boolean canUse() {
            // looked for twice a second (canUse runs every other tick: a modulo of the tick count could never match)
            if (++look < 5) return false;
            look = 0;
            if (rest > 0) {
                rest -= 10;
                return false;
            }
            if (!free()) return false;
            for (AdmiralEntity a : mob.level().getEntitiesOfClass(AdmiralEntity.class, mob.getBoundingBox().inflate(12.0, 4.0, 12.0))) {
                // seen, or so close he cannot be missed (a dummy, a crate between them)
                if (a.isAlive() && a.inspecting() && a.getTarget() == null && (mob.distanceToSqr(a) < 5.0 * 5.0 || mob.hasLineOfSight(a))) {
                    admiral = a;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return admiral != null && admiral.isAlive() && admiral.inspecting() && admiral.getTarget() == null && free()
                    && mob.distanceToSqr(admiral) < 14.0 * 14.0 && t < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = 0;
            if (mob.getVehicle() instanceof SeatEntity) mob.stopRiding();
            mob.clearProp();
            mob.getNavigation().stop();
            if (admiral != null && mob.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                for (net.minecraft.server.level.ServerPlayer p : sl.players()) {
                    if (!p.isSpectator() && p.distanceToSqr(admiral) < 16.0 * 16.0) dev.thievestides.Grudge.award(p, "admiral_inspection");
                }
            }
        }

        @Override
        public void stop() {
            mob.setActivity(0);
            admiral = null;
            rest = 600;                                      // not twice in the same pass
        }

        @Override
        public void tick() {
            t++;
            if (admiral == null) return;
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(admiral, 30.0F, 30.0F);
            double dx = admiral.getX() - mob.getX(), dz = admiral.getZ() - mob.getZ();
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setActivity(t > 6 ? ACT_SALUTE : 0);           // a beat to turn, then the salute
        }
    }

    /** Going to the task of the hour and doing it: in a seat, in a bed, or standing on the spot, facing his work. */
    static final class TaskGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final NavyEntity mob;
        private int repath, t;

        TaskGoal(NavyEntity mob) {
            this.mob = mob;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean wanted() {
            return mob.hasTask() && mob.getTarget() == null && !mob.prisoner() && !(mob.getVehicle() instanceof ShipEntity);
        }

        @Override
        public boolean canUse() {
            return wanted();
        }

        @Override
        public boolean canContinueToUse() {
            return wanted();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = 0;
            repath = 100;
        }

        @Override
        public void stop() {
            mob.leaveTask();
            mob.clearProp();
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            t++;
            net.minecraft.core.BlockPos p = mob.taskAt;
            if (p == null) return;
            net.minecraft.world.level.block.state.BlockState st = mob.level().getBlockState(p);
            boolean bed = st.getBlock() instanceof net.minecraft.world.level.block.BedBlock, seat = !bed && SeatEntity.isSeat(st);
            double ex = p.getX() + 0.5, ez = p.getZ() + 0.5;
            if (mob.isSleeping() || mob.getVehicle() instanceof SeatEntity) {
                mob.getNavigation().stop();
                if (!mob.isSleeping()) {
                    look();
                    mob.doTask(t, true);
                }
                return;
            }
            double d = mob.distanceToSqr(ex, p.getY(), ez);
            if ((seat || bed) && d < 2.2 * 2.2) {
                mob.getNavigation().stop();
                if (bed) {
                    if (!st.getValue(net.minecraft.world.level.block.BedBlock.OCCUPIED)) mob.startSleeping(p);
                } else if (!SeatEntity.sitAt(mob, p, mob.taskYaw, CHAIR)) {
                    face();                                         // his seat is taken: he stands by it
                }
                return;
            }
            if (!seat && !bed && d < 1.6 * 1.6) {
                mob.getNavigation().stop();
                if (d > 0.04) mob.getMoveControl().setWantedPosition(ex, p.getY(), ez, 0.5);
                if (d < 0.8) {
                    face();
                    mob.doTask(t, false);
                }
                return;
            }
            mob.setActivity(0);
            // straight there: one path the whole way, again only when it is walked (or every 5 s, the way changed)
            repath++;
            if (repath >= 100 || mob.getNavigation().isDone() && repath >= 20) {
                repath = 0;
                if (!(mob.getNavigation() instanceof Nav nav && nav.goFar(p, 0.85))) mob.getNavigation().moveTo(ex, p.getY(), ez, 0.85);
            }
        }

        private void face() {
            mob.setYRot(mob.taskYaw);
            mob.setYBodyRot(mob.taskYaw);
            look();
        }

        /** At his work, the eyes on it (or on a player who comes close). */
        private void look() {
            Player near = mob.level().getNearestPlayer(mob, 3.5);
            if (near != null && !near.isSpectator()) {
                mob.getLookControl().setLookAt(near);
                return;
            }
            double fx = -Math.sin(Math.toRadians(mob.taskYaw)), fz = Math.cos(Math.toRadians(mob.taskYaw));
            double down = switch (mob.taskKind) {
                case "teach", "lounge" -> 0.0;
                case "train" -> 0.2;
                default -> 0.9;
            };
            mob.getLookControl().setLookAt(mob.getX() + fx * 2.0, mob.getEyeY() - down, mob.getZ() + fz * 2.0);
        }
    }

    /** Locked up in a cell (Copix's hall at Tortuga): disarmed, he never fights, never targets anyone. */
    public static final String PRISONER = "thieves_tides_prisoner";

    public boolean prisoner() {
        return getTags().contains(PRISONER);
    }

    public void imprison() {
        addTag(PRISONER);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setPersistenceRequired();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && prisoner()) return;
        super.setTarget(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 == 7 && holdsProp() && (getTarget() != null || !hasTask())) clearProp();
        if (prisoner()) {
            if (isAggressive()) setAggressive(false);
            if (tickCount % 100 == 0 && !getMainHandItem().isEmpty()) setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
            return;
        }
        if (tickCount % 5 == 0) {
            LivingEntity target = getTarget();
            if (target != null && !Seafarer.worthFighting(target)) {
                // dead, gone, invisible or out of reach of the fight: forget it, never strike the air
                setTarget(null);
                target = null;
            }
            // no aggro through walls: a foe not seen for 3 seconds is forgotten
            blind = target != null && !getSensing().hasLineOfSight(target) ? blind + 5 : 0;
            if (blind > 60) {
                setTarget(null);
                target = null;
                blind = 0;
            }
            boolean fighting = target != null && target.isAlive();
            if (fighting != isAggressive()) setAggressive(fighting);
        }
        // pirates, and whoever attacks the Navy (this one or a shipmate)
        Seafarer.retargetNearest(this, e -> e instanceof PirateEntity || e == getLastHurtByMob()
                || e instanceof Player p && !p.isCreative() && !p.isSpectator() && dev.thievestides.Standing.rank(p) == dev.thievestides.Standing.Rank.OUTLAW
                || e instanceof Mob m && m.getTarget() instanceof NavyEntity);
    }

    @Override
    public CrewState crew() {
        return crewState;
    }

    @Override
    public int getVariant() {
        return entityData.get(VARIANT);
    }

    protected void setVariant(int v) {
        entityData.set(VARIANT, v);
    }

    @Override
    public boolean isAiming() {
        return (entityData.get(CREW_FLAGS) & 1) != 0;
    }

    @Override
    public void setAiming(boolean aiming) {
        if (aiming != isAiming()) entityData.set(CREW_FLAGS, (byte) (entityData.get(CREW_FLAGS) & ~1 | (aiming ? 1 : 0)));
    }

    /** Holding the tool of his task (a book, a spoon, a practice sword...): shown, never sheathed. */
    public boolean holdsProp() {
        return (entityData.get(CREW_FLAGS) & 2) != 0;
    }

    @Override
    public boolean isSheathed() {
        return !holdsProp() && Seafarer.super.isSheathed();
    }

    @Override
    public boolean hasRum() {
        return false;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (!crewState.handle(id, tickCount)) super.handleEntityEvent(id);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !(getVehicle() instanceof ShipEntity) && !hasRestriction() && !getTags().contains(ShipEntity.CREW_TAG) && super.removeWhenFarAway(distance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        if (holdsProp()) tag.putBoolean("TidesProp", true);
        if (hasRestriction()) {
            tag.put("TidesHome", NbtUtils.writeBlockPos(getRestrictCenter()));
            tag.putInt("TidesHomeRadius", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("Variant"));
        if (tag.getBoolean("TidesProp")) entityData.set(CREW_FLAGS, (byte) (entityData.get(CREW_FLAGS) | 2));
        if (tag.contains("TidesHome")) restrictTo(NbtUtils.readBlockPos(tag.getCompound("TidesHome")), Math.max(4, tag.getInt("TidesHomeRadius")));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    /** Right click on a sailor of the Navy: he tells you what the Navy (and the pirates) think of you. */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || !isAlive() || getTarget() == player) return net.minecraft.world.InteractionResult.PASS;
        if (prisoner()) {
            if (!level().isClientSide) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("<").append(getDisplayName()).append("> ")
                        .append(net.minecraft.network.chat.Component.translatable("talk.thieves_tides.prisoner." + (this instanceof NavyOfficerEntity ? "officer." : "") + random.nextInt(3))
                                .withStyle(net.minecraft.ChatFormatting.ITALIC)));
                getLookControl().setLookAt(player);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            dev.thievestides.Standing.talk(sp, getDisplayName(), false);
            getLookControl().setLookAt(player);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }
}
