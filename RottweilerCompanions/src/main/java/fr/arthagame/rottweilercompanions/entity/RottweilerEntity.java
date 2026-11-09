package fr.arthagame.rottweilercompanions.entity;

import fr.arthagame.rottweilercompanions.ModAdvancements;
import fr.arthagame.rottweilercompanions.item.DogArmorItem;
import fr.arthagame.rottweilercompanions.item.RottweilerCollarItem;
import fr.arthagame.rottweilercompanions.menu.RottweilerMenu;
import fr.arthagame.rottweilercompanions.registry.ModEntities;
import fr.arthagame.rottweilercompanions.registry.ModItems;
import fr.arthagame.rottweilercompanions.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

public class RottweilerEntity extends TamableAnimal implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(RottweilerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_EATING = SynchedEntityData.defineId(RottweilerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PETTING = SynchedEntityData.defineId(RottweilerEntity.class, EntityDataSerializers.BOOLEAN);
    /** Croissance en pourcentage (0 = nouveau-né, 100 = adulte). */
    private static final EntityDataAccessor<Integer> DATA_GROWTH = SynchedEntityData.defineId(RottweilerEntity.class, EntityDataSerializers.INT);
    /** Sous l'effet du Biscuit de rage (yeux rouges). */
    private static final EntityDataAccessor<Boolean> DATA_ENRAGED = SynchedEntityData.defineId(RottweilerEntity.class, EntityDataSerializers.BOOLEAN);
    /** Armure portée (synchronisée pour l'affichage). */
    private static final EntityDataAccessor<ItemStack> DATA_ARMOR = SynchedEntityData.defineId(RottweilerEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final UUID ARMOR_UUID = UUID.fromString("6c1b2c55-6f0e-4b7e-9d1e-2d4f3a7b9e01");
    private static final UUID ARMOR_TOUGHNESS_UUID = UUID.fromString("6c1b2c55-6f0e-4b7e-9d1e-2d4f3a7b9e02");
    private static final UUID ARMOR_KNOCKBACK_UUID = UUID.fromString("6c1b2c55-6f0e-4b7e-9d1e-2d4f3a7b9e03");
    /** Bouton du menu : retirer l'armure. */
    public static final int BUTTON_REMOVE_ARMOR = 20;

    /** Âge de départ d'un chiot (en ticks). */
    public static final int PUPPY_START_AGE = -120000;
    /** Croissance gagnée par morceau de viande (en ticks) : 6000 => 5 % => 20 viandes pour être adulte. */
    private static final int GROWTH_PER_MEAT = 6000;

    // Statistiques selon la croissance : chiot (0 %) -> adulte (100 %)
    private static final double HEALTH_PUPPY = 10.0D;
    private static final double HEALTH_ADULT = 30.0D;
    private static final double DAMAGE_PUPPY = 2.0D;
    private static final double DAMAGE_ADULT = 6.0D;
    private static final double SPEED_PUPPY = 0.24D;
    public static final double SPEED_ADULT = 0.30D;
    private static final double BASE_ARMOR = 3.0D;

    // Progression (niveaux / points de compétence)
    /** 5 stats x 15 rangs = 75 points : un chien niveau max peut tout maxer. */
    public static final int MAX_LEVEL = 75;
    /** XP donnée par un biscuit de dressage. */
    public static final int BISCUIT_XP = 30;
    /** Rayon (en blocs) autour du poste de garde. */
    public static final int GUARD_RADIUS = 14;
    /** Durée du Biscuit de rage : 5 minutes. */
    public static final int RAGE_DURATION = 5 * 60 * 20;
    /** Récupération de base quand il est couché : 1 PV toutes les 3 secondes. */
    private static final float BASE_LYING_REGEN_PER_TICK = 1.0F / 60.0F;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int eatingTicks;
    private int pettingTicks;
    private int previousGrowth = -1;
    private boolean wasAggressive;
    private int barkCooldown;
    private int runningTicks;
    private int pantingTicks;
    private boolean collarDropped;
    private float regenProgress;
    private int rageTicks;

    private int dogLevel;
    private int dogXp;
    private int skillPoints;
    private int kills;
    private final int[] statRanks = new int[DogStat.values().length];
    @Nullable
    private BlockPos guardPos;

    // lissage de la vitesse (côté client) pour choisir l'allure
    private double smoothSpeed = 0.0D;
    private int lastSpeedTick = -1;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.rottweiler.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.rottweiler.walk");
    private static final RawAnimation TROT = RawAnimation.begin().thenLoop("animation.rottweiler.trot");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.rottweiler.run");
    private static final RawAnimation ATTACK_RUN = RawAnimation.begin().thenLoop("animation.rottweiler.attack_run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.rottweiler.sit");
    private static final RawAnimation LIE = RawAnimation.begin().thenPlay("animation.rottweiler.lie_down").thenLoop("animation.rottweiler.lie");
    private static final RawAnimation GUARD = RawAnimation.begin().thenLoop("animation.rottweiler.guard");
    private static final RawAnimation BITE = RawAnimation.begin().thenLoop("animation.rottweiler.bite");
    private static final RawAnimation EAT = RawAnimation.begin().thenPlay("animation.rottweiler.eat");
    private static final RawAnimation PET = RawAnimation.begin().thenPlay("animation.rottweiler.pet");

    /** L'ordre des valeurs est sauvegardé (ordinal) : ne pas réordonner, ajouter à la fin. */
    public enum DogMode {
        FOLLOW("follow"), SIT("sit"), GUARD("guard"), LIE("lie");

        private final String id;

        DogMode(String id) { this.id = id; }

        public String translationKey() { return "mode.rottweilercompanions." + id; }

        public String descriptionKey() { return "mode.rottweilercompanions." + id + ".desc"; }

        public boolean isStaying() { return this == SIT || this == LIE; }

        public static DogMode byIndex(int index) {
            DogMode[] values = values();
            return values[Math.max(0, Math.min(values.length - 1, index))];
        }
    }

    public enum GrowthStage { PUPPY, YOUNG, ADULT }

    public RottweilerEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH_ADULT)
                .add(Attributes.MOVEMENT_SPEED, SPEED_ADULT)
                .add(Attributes.ATTACK_DAMAGE, DAMAGE_ADULT)
                .add(Attributes.ARMOR, BASE_ARMOR)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    // ------------------------------------------------------------------ IA

    /** Assis / couché : le chien reste sur place. */
    private static class DogStayGoal extends Goal {
        private final RottweilerEntity dog;

        DogStayGoal(RottweilerEntity dog) {
            this.dog = dog;
            this.setFlags(EnumSet.of(Goal.Flag.JUMP, Goal.Flag.MOVE));
        }

        private boolean shouldStay() {
            return dog.isTame() && !dog.isInWaterOrBubble() && dog.getMode().isStaying();
        }

        @Override
        public boolean canUse() { return shouldStay(); }

        @Override
        public boolean canContinueToUse() { return shouldStay(); }

        @Override
        public void start() {
            dog.getNavigation().stop();
            dog.setInSittingPose(true);
        }

        @Override
        public void stop() { dog.setInSittingPose(false); }
    }

    /** Mode garde : revient à son poste quand il n'a plus de cible. */
    private static class ReturnToGuardPostGoal extends Goal {
        private final RottweilerEntity dog;

        ReturnToGuardPostGoal(RottweilerEntity dog) {
            this.dog = dog;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        private boolean awayFromPost(double minDistance) {
            BlockPos post = dog.guardPos;
            return post != null && dog.distanceToSqr(post.getX() + 0.5D, post.getY(), post.getZ() + 0.5D) > minDistance * minDistance;
        }

        @Override
        public boolean canUse() {
            return dog.getMode() == DogMode.GUARD && dog.getTarget() == null && awayFromPost(2.5D);
        }

        @Override
        public boolean canContinueToUse() {
            return dog.getMode() == DogMode.GUARD && dog.getTarget() == null && awayFromPost(1.5D) && !dog.getNavigation().isDone();
        }

        @Override
        public void start() {
            BlockPos post = dog.guardPos;
            if (post != null) dog.getNavigation().moveTo(post.getX() + 0.5D, post.getY(), post.getZ() + 0.5D, 1.0D);
        }

        @Override
        public void stop() { dog.getNavigation().stop(); }
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new RottweilerNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new DogStayGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0D, 5.0F, 2.0F, false) {
            @Override
            public boolean canUse() {
                return RottweilerEntity.this.getMode() == DogMode.FOLLOW && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return RottweilerEntity.this.getMode() == DogMode.FOLLOW && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new ReturnToGuardPostGoal(this));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        // monstres hostiles uniquement : pas de creeper (explosion près du joueur) ni de mobs neutres (enderman, piglin zombifié)
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !(target instanceof Creeper) && !(target instanceof NeutralMob)));
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof Creeper || target instanceof Ghast) return false;
        if (target instanceof TamableAnimal tamable && tamable.isTame() && tamable.getOwner() == owner) return false;
        if (target instanceof AbstractHorse horse && horse.isTamed()) return false;
        if (target instanceof Player targetPlayer && owner instanceof Player ownerPlayer && !ownerPlayer.canHarmPlayer(targetPlayer)) return false;
        return target != owner;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_MODE, DogMode.FOLLOW.ordinal());
        this.entityData.define(DATA_EATING, false);
        this.entityData.define(DATA_PETTING, false);
        this.entityData.define(DATA_GROWTH, 0);
        this.entityData.define(DATA_ENRAGED, false);
        this.entityData.define(DATA_ARMOR, ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------ modes

    public DogMode getMode() {
        return DogMode.byIndex(this.entityData.get(DATA_MODE));
    }

    /** Change le mode en gardant le poste de garde existant (utilisé au chargement). */
    public void setMode(DogMode mode) {
        this.entityData.set(DATA_MODE, mode.ordinal());
        this.setOrderedToSit(mode.isStaying());
        if (mode == DogMode.GUARD) {
            if (this.guardPos == null) this.guardPos = this.blockPosition();
            this.restrictTo(this.guardPos, GUARD_RADIUS);
        } else {
            this.clearRestriction();
        }
        if (mode.isStaying()) {
            this.getNavigation().stop();
            this.setTarget(null);
        }
    }

    /** Ordre donné par le joueur : en garde, le poste devient la position actuelle. */
    public void commandMode(DogMode mode) {
        if (mode == DogMode.GUARD) this.guardPos = this.blockPosition();
        this.setMode(mode);
    }

    public boolean isEatingTreat() {
        return this.entityData.get(DATA_EATING);
    }

    public boolean isBeingPetted() {
        return this.entityData.get(DATA_PETTING);
    }

    // ------------------------------------------------------------------ croissance

    public int getGrowthPercent() {
        return Math.max(0, Math.min(100, this.entityData.get(DATA_GROWTH)));
    }

    public GrowthStage getGrowthStage() {
        int pct = getGrowthPercent();
        if (pct >= 100) return GrowthStage.ADULT;
        if (pct >= 34) return GrowthStage.YOUNG;
        return GrowthStage.PUPPY;
    }

    /** Échelle visuelle et hitbox : 55 % de la taille adulte à la naissance, 100 % à l'âge adulte. */
    public float getGrowthScale() {
        return 0.55F + 0.45F * (getGrowthPercent() / 100.0F);
    }

    private static int percentForAge(int age) {
        if (age >= 0) return 100;
        long pct = ((long) (-PUPPY_START_AGE + age)) * 100L / (-PUPPY_START_AGE);
        return (int) Math.max(0L, Math.min(99L, pct));
    }

    /** Recalcule la croissance depuis l'âge, puis la vie, les dégâts, la vitesse et l'armure. */
    public void synchronizeGrowthStage() {
        if (this.level().isClientSide) return;
        int pct = percentForAge(this.getAge());
        this.entityData.set(DATA_GROWTH, pct);
        this.previousGrowth = pct;
        applyStats(pct);
    }

    /** Statistiques = base selon la croissance + bonus des points investis. */
    private void applyStats(int pct) {
        float p = pct / 100.0F;
        double health = HEALTH_PUPPY + (HEALTH_ADULT - HEALTH_PUPPY) * p + getStatBonus(DogStat.VITALITY);
        double damage = DAMAGE_PUPPY + (DAMAGE_ADULT - DAMAGE_PUPPY) * p + getStatBonus(DogStat.STRENGTH);
        double speed = (SPEED_PUPPY + (SPEED_ADULT - SPEED_PUPPY) * p) * (1.0D + getStatBonus(DogStat.AGILITY));
        double armor = BASE_ARMOR + getStatBonus(DogStat.TOUGHNESS);
        double knockback = getStatRank(DogStat.TOUGHNESS) * DogStat.KNOCKBACK_RES_PER_TOUGHNESS;

        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null && Math.abs(maxHealth.getBaseValue() - health) > 0.01D) {
            double diff = health - maxHealth.getBaseValue();
            maxHealth.setBaseValue(health);
            if (diff > 0.0D) this.heal((float) diff);
            else if (this.getHealth() > health) this.setHealth((float) health);
        }
        setBase(Attributes.ATTACK_DAMAGE, damage);
        setBase(Attributes.MOVEMENT_SPEED, speed);
        setBase(Attributes.ARMOR, armor);
        setBase(Attributes.KNOCKBACK_RESISTANCE, knockback);
    }

    private void setBase(net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GROWTH.equals(key) || DATA_MODE.equals(key)) this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions dims = super.getDimensions(pose).scale(this.getGrowthScale());
        return this.getMode() == DogMode.LIE ? dims.scale(1.0F, 0.62F) : dims;
    }

    // ------------------------------------------------------------------ progression

    public int getDogLevel() { return dogLevel; }

    public int getDogXp() { return dogXp; }

    public int getSkillPoints() { return skillPoints; }

    public int getKills() { return kills; }

    public int getStatRank(DogStat stat) { return statRanks[stat.ordinal()]; }

    public double getStatBonus(DogStat stat) { return getStatRank(stat) * stat.perRank(); }

    /** PV récupérés par tick quand il est couché. */
    public float getLyingRegenPerTick() {
        return BASE_LYING_REGEN_PER_TICK * (float) (1.0D + getStatBonus(DogStat.RECOVERY));
    }

    public ItemStack getArmorStack() {
        return this.entityData.get(DATA_ARMOR);
    }

    /** Équipe (ou retire avec ItemStack.EMPTY) l'armure et met à jour les attributs. */
    public void setArmorStack(ItemStack stack) {
        this.entityData.set(DATA_ARMOR, stack.copy());
        if (this.level().isClientSide) return;
        AttributeInstance armorAttr = this.getAttribute(Attributes.ARMOR);
        AttributeInstance toughAttr = this.getAttribute(Attributes.ARMOR_TOUGHNESS);
        AttributeInstance kbAttr = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (armorAttr != null) armorAttr.removeModifier(ARMOR_UUID);
        if (toughAttr != null) toughAttr.removeModifier(ARMOR_TOUGHNESS_UUID);
        if (kbAttr != null) kbAttr.removeModifier(ARMOR_KNOCKBACK_UUID);
        if (stack.getItem() instanceof DogArmorItem armor) {
            if (armorAttr != null) armorAttr.addTransientModifier(new AttributeModifier(ARMOR_UUID, "Rottweiler armor", armor.armor(), AttributeModifier.Operation.ADDITION));
            if (toughAttr != null && armor.toughness() > 0) toughAttr.addTransientModifier(new AttributeModifier(ARMOR_TOUGHNESS_UUID, "Rottweiler armor toughness", armor.toughness(), AttributeModifier.Operation.ADDITION));
            if (kbAttr != null && armor.knockbackResistance() > 0) kbAttr.addTransientModifier(new AttributeModifier(ARMOR_KNOCKBACK_UUID, "Rottweiler armor knockback", armor.knockbackResistance(), AttributeModifier.Operation.ADDITION));
        }
    }

    private void giveOrDrop(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private void awardOwner(String id) {
        if (this.getOwner() instanceof ServerPlayer player) ModAdvancements.award(player, id);
    }

    public boolean isEnraged() {
        return this.entityData.get(DATA_ENRAGED);
    }

    public int getRageTicks() {
        return rageTicks;
    }

    /** Biscuit de rage : 5 minutes de Force V, Résistance II, Résistance au feu et Régénération. */
    public void applyRage() {
        this.rageTicks = RAGE_DURATION;
        this.entityData.set(DATA_ENRAGED, true);
        this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, RAGE_DURATION, 4));
        this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, RAGE_DURATION, 1));
        this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, RAGE_DURATION, 0));
        this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, RAGE_DURATION, 0));
        this.awardOwner("rage");
        this.playSound(ModSounds.GROWL.get(), 1.2F, this.getVoicePitch() * 0.95F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY() + this.getBbHeight() + 0.2D, this.getZ(), 5, 0.4D, 0.2D, 0.4D, 0.0D);
            server.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(), 25, 0.5D, 0.4D, 0.5D, 0.02D);
        }
    }

    /** XP nécessaire pour passer du niveau {@code level} au suivant. */
    public static int xpForNextLevel(int level) {
        return 20 + 5 * level;
    }

    public void addDogXp(int amount) {
        if (this.level().isClientSide || amount <= 0 || this.dogLevel >= MAX_LEVEL) return;
        this.dogXp += amount;
        boolean leveled = false;
        while (this.dogLevel < MAX_LEVEL && this.dogXp >= xpForNextLevel(this.dogLevel)) {
            this.dogXp -= xpForNextLevel(this.dogLevel);
            this.dogLevel++;
            this.skillPoints++;
            leveled = true;
        }
        if (this.dogLevel >= MAX_LEVEL) this.dogXp = 0;
        if (leveled) {
            onLevelUp();
            if (this.dogLevel >= 10) this.awardOwner("level_10");
            if (this.dogLevel >= 25) this.awardOwner("level_25");
            if (this.dogLevel >= MAX_LEVEL) this.awardOwner("level_max");
        }
    }

    private void onLevelUp() {
        this.heal(4.0F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.45F, 1.5F);
        this.playSound(ModSounds.BARK.get(), 1.2F, this.getVoicePitch());
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + this.getBbHeight() + 0.3D, this.getZ(), 12, 0.4D, 0.3D, 0.4D, 0.02D);
        }
        if (this.getOwner() instanceof Player owner) {
            owner.displayClientMessage(Component.translatable("message.rottweilercompanions.level_up", this.getDisplayName(), this.dogLevel, this.skillPoints), true);
        }
    }

    /** Appelé quand le chien tue une créature (voir ModEvents). */
    public void onKilledEntity(LivingEntity victim) {
        if (this.level().isClientSide) return;
        this.kills = Math.min(32000, this.kills + 1);
        if (this.getMode() == DogMode.GUARD && victim instanceof net.minecraft.world.entity.monster.Enemy) this.awardOwner("guard_kill");
        int xp = (int) Math.min(150, 2 + Math.round(victim.getMaxHealth() * 0.6F));
        this.addDogXp(xp);
    }

    /** Dépense un point dans une stat. Renvoie vrai si l'amélioration a eu lieu. */
    public boolean upgradeStat(DogStat stat) {
        if (this.skillPoints <= 0 || getStatRank(stat) >= DogStat.MAX_RANK) return false;
        this.skillPoints--;
        this.statRanks[stat.ordinal()]++;
        this.applyStats(this.getGrowthPercent());
        if (getStatRank(stat) >= DogStat.MAX_RANK) {
            this.awardOwner("max_stat");
            boolean all = true;
            for (DogStat s : DogStat.values()) all &= getStatRank(s) >= DogStat.MAX_RANK;
            if (all) this.awardOwner("all_max");
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.6F, 0.8F + 0.1F * getStatRank(stat) / 2.0F);
        return true;
    }

    // ------------------------------------------------------------------ menu

    /** Boutons du menu : 0..3 = modes, 10..13 = amélioration de stats. */
    public static final int BUTTON_STAT_OFFSET = 10;

    public boolean handleMenuButton(Player player, int id) {
        if (!this.isOwnedBy(player)) return false;
        if (id >= 0 && id < DogMode.values().length) {
            DogMode mode = DogMode.byIndex(id);
            this.commandMode(mode);
            if (mode == DogMode.GUARD) this.playSound(ModSounds.BARK.get(), 1.0F, this.getVoicePitch());
            else this.playSound(ModSounds.WOOF.get(), mode == DogMode.LIE ? 0.6F : 0.85F, this.getVoicePitch());
            return true;
        }
        if (id == BUTTON_REMOVE_ARMOR) {
            ItemStack armor = this.getArmorStack();
            if (armor.isEmpty()) return false;
            this.setArmorStack(ItemStack.EMPTY);
            this.giveOrDrop(player, armor);
            this.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 0.8F, 0.9F);
            return true;
        }
        DogStat stat = DogStat.byIndex(id - BUTTON_STAT_OFFSET);
        return stat != null && this.upgradeStat(stat);
    }

    /** Valeurs synchronisées vers l'écran (voir {@link RottweilerMenu} pour les index). */
    public ContainerData createMenuData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                RottweilerEntity dog = RottweilerEntity.this;
                if (index >= RottweilerMenu.D_RANK_0 && index < RottweilerMenu.D_RANK_0 + DogStat.values().length) {
                    return dog.statRanks[index - RottweilerMenu.D_RANK_0];
                }
                return switch (index) {
                    case RottweilerMenu.D_MODE -> dog.getMode().ordinal();
                    case RottweilerMenu.D_LEVEL -> dog.dogLevel;
                    case RottweilerMenu.D_XP -> dog.dogXp;
                    case RottweilerMenu.D_XP_NEXT -> dog.dogLevel >= MAX_LEVEL ? 0 : xpForNextLevel(dog.dogLevel);
                    case RottweilerMenu.D_POINTS -> dog.skillPoints;
                    case RottweilerMenu.D_GROWTH -> dog.getGrowthPercent();
                    case RottweilerMenu.D_HEALTH -> Math.round(dog.getHealth() * 10.0F);
                    case RottweilerMenu.D_MAX_HEALTH -> Math.round(dog.getMaxHealth() * 10.0F);
                    case RottweilerMenu.D_DAMAGE -> (int) Math.round(dog.getAttributeValue(Attributes.ATTACK_DAMAGE) * 10.0D);
                    case RottweilerMenu.D_ARMOR -> (int) Math.round(dog.getAttributeValue(Attributes.ARMOR) * 10.0D);
                    case RottweilerMenu.D_SPEED -> (int) Math.round(dog.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1000.0D);
                    case RottweilerMenu.D_KILLS -> dog.kills;
                    case RottweilerMenu.D_REGEN -> Math.round(dog.getLyingRegenPerTick() * 20.0F * 100.0F);
                    case RottweilerMenu.D_RAGE_SECONDS -> (dog.rageTicks + 19) / 20;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() { return RottweilerMenu.DATA_COUNT; }
        };
    }

    private void openMenu(ServerPlayer player) {
        this.getNavigation().stop();
        NetworkHooks.openScreen(player,
                new SimpleMenuProvider((id, inventory, p) -> new RottweilerMenu(id, inventory, this), this.getDisplayName()),
                buf -> buf.writeVarInt(this.getId()));
    }

    // ------------------------------------------------------------------ comportement

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            // pas de croissance naturelle : le chiot ne grandit qu'en mangeant
            if (this.getAge() < 0) this.setAge(this.getAge() - 1);

            int pct = percentForAge(this.getAge());
            if (pct != this.previousGrowth) {
                this.entityData.set(DATA_GROWTH, pct);
                this.previousGrowth = pct;
                this.applyStats(pct);
                this.refreshDimensions();
            }
            if (this.eatingTicks > 0 && --this.eatingTicks == 0) {
                this.entityData.set(DATA_EATING, false);
            }
            if (this.pettingTicks > 0 && --this.pettingTicks == 0) {
                this.entityData.set(DATA_PETTING, false);
            }
            if (this.getGrowthStage() == GrowthStage.PUPPY && this.getTarget() != null) this.setTarget(null);

            // couché : il récupère (1 PV / 3 s de base, + 20 % par rang de Récupération)
            if (this.getMode() == DogMode.LIE && this.getHealth() < this.getMaxHealth()) {
                this.regenProgress += getLyingRegenPerTick();
                if (this.regenProgress >= 1.0F) {
                    this.regenProgress -= 1.0F;
                    this.heal(1.0F);
                }
            } else {
                this.regenProgress = 0.0F;
            }

            // Biscuit de rage
            if (this.rageTicks > 0) {
                this.rageTicks--;
                if (this.tickCount % 12 == 0 && this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + this.getBbHeight() * 0.7D, this.getZ(), 2, 0.3D, 0.3D, 0.3D, 0.0D);
                }
            }
            boolean enraged = this.rageTicks > 0;
            if (enraged != this.entityData.get(DATA_ENRAGED)) this.entityData.set(DATA_ENRAGED, enraged);

            // essoufflement après une course -> halètement
            if (this.getDeltaMovement().horizontalDistanceSqr() > 0.03D) {
                if (++this.runningTicks > 60) this.pantingTicks = 300;
            } else {
                this.runningTicks = Math.max(0, this.runningTicks - 2);
            }
            if (this.pantingTicks > 0) this.pantingTicks--;

            // aboiements / grognements pendant l'attaque
            boolean aggressive = this.isAggressive();
            if (aggressive && !this.wasAggressive) {
                this.barkCooldown = 25 + this.random.nextInt(20);
                if (this.random.nextInt(3) == 0) this.growl(); else this.bark();
            } else if (aggressive && --this.barkCooldown <= 0) {
                this.barkCooldown = 40 + this.random.nextInt(60);
                if (this.random.nextInt(4) == 0) this.growl(); else this.bark();
            }
            this.wasAggressive = aggressive;
        }
    }

    /** Voix grave pour l'adulte, plus aiguë pour le chiot (les sons sont enregistrés à la hauteur adulte). */
    @Override
    public float getVoicePitch() {
        float p = this.getGrowthPercent() / 100.0F;
        return 1.38F - 0.38F * p + (this.random.nextFloat() - 0.5F) * 0.07F;
    }

    private void bark() {
        this.playSound(ModSounds.BARK.get(), 1.5F, this.getVoicePitch());
    }

    private void growl() {
        this.playSound(ModSounds.GROWL.get(), 1.1F, this.getVoicePitch());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.getGrowthStage() != GrowthStage.PUPPY && !this.getMode().isStaying() && super.canAttack(target);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        // pas de reproduction au blé : les chiots viennent de la niche
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = this.level().isClientSide;

        // chien sauvage (ex. /summon) : s'apprivoise à la viande, comme un loup
        if (!this.isTame()) {
            if (isMeat(stack)) {
                if (!client) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    if (this.random.nextInt(3) == 0 && !net.minecraftforge.event.ForgeEventFactory.onAnimalTame(this, player)) {
                        this.tame(player);
                        this.commandMode(DogMode.FOLLOW);
                        this.level().broadcastEntityEvent(this, (byte) 7);
                    } else {
                        this.level().broadcastEntityEvent(this, (byte) 6);
                    }
                }
                return InteractionResult.sidedSuccess(client);
            }
            return super.mobInteract(player, hand);
        }

        if (!this.isOwnedBy(player)) return super.mobInteract(player, hand);

        if (isMeat(stack)) {
            if (!client) {
                this.heal(4.0F);
                boolean wasAdult = this.getGrowthPercent() >= 100;
                if (this.getAge() < 0) this.setAge(Math.min(0, this.getAge() + GROWTH_PER_MEAT));
                this.synchronizeGrowthStage();
                if (!wasAdult && this.getGrowthPercent() >= 100) this.awardOwner("grown_up");
                startEating();
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (stack.getItem() instanceof DogArmorItem armorItem) {
            if (!client) {
                ItemStack old = this.getArmorStack();
                ItemStack toWear = stack.copy();
                toWear.setCount(1);
                this.setArmorStack(toWear);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                this.giveOrDrop(player, old);
                this.playSound(armorItem.equipSound(), 1.0F, 1.0F);
                this.awardOwner("armored");
                if ("netherite".equals(armorItem.tier())) this.awardOwner("netherite_armor");
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (stack.is(ModItems.RAGE_BISCUIT.get())) {
            if (!client) {
                startEating();
                this.applyRage();
                if (!player.getAbilities().instabuild) stack.shrink(1);
                player.displayClientMessage(Component.translatable("message.rottweilercompanions.rage", this.getDisplayName()), true);
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (stack.is(ModItems.DOG_BISCUIT.get())) {
            if (!client) {
                this.heal(2.0F);
                startEating();
                this.addDogXp(BISCUIT_XP);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + this.getBbHeight(), this.getZ(), 4, 0.3D, 0.2D, 0.3D, 0.0D);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (stack.isEmpty() && player.isShiftKeyDown()) {
            if (!client) pet();
            return InteractionResult.sidedSuccess(client);
        }

        if (stack.isEmpty()) {
            if (!client && player instanceof ServerPlayer serverPlayer) openMenu(serverPlayer);
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    private void startEating() {
        this.entityData.set(DATA_EATING, true);
        this.eatingTicks = 24;
        this.playSound(ModSounds.EAT.get(), 0.9F, this.getVoicePitch());
    }

    private void pet() {
        this.entityData.set(DATA_PETTING, true);
        this.pettingTicks = 30;
        this.playSound(this.random.nextBoolean() ? ModSounds.WOOF.get() : ModSounds.HUFF.get(), 0.7F, this.getVoicePitch());
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + this.getBbHeight() + 0.2D, this.getZ(), 2, 0.3D, 0.1D, 0.3D, 0.0D);
        }
    }

    /** Même test que le loup vanilla en 1.20.1 : nourriture de type viande. */
    private static boolean isMeat(ItemStack stack) {
        Item item = stack.getItem();
        return item.isEdible() && item.getFoodProperties() != null && item.getFoodProperties().isMeat();
    }

    // ------------------------------------------------------------------ mort -> collier

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide || !this.dead || this.collarDropped || !this.isTame()) return;
        this.collarDropped = true;
        ItemStack collar = RottweilerCollarItem.fromDog(this);
        LivingEntity owner = this.getOwner();
        if (owner instanceof Player player && player.isAlive()) {
            if (!player.getInventory().add(collar)) player.drop(collar, false);
            player.displayClientMessage(Component.translatable("message.rottweilercompanions.collar_recovered", this.getDisplayName()), false);
        } else {
            this.spawnAtLocation(collar);
        }
    }

    // ------------------------------------------------------------------ sauvegarde

    /** Progression transférable (sauvegarde de l'entité et collier). */
    public void writeProgress(CompoundTag tag) {
        tag.putInt("Level", this.dogLevel);
        tag.putInt("Xp", this.dogXp);
        tag.putInt("Points", this.skillPoints);
        tag.putInt("Kills", this.kills);
        tag.putIntArray("Ranks", this.statRanks.clone());
    }

    public void readProgress(CompoundTag tag) {
        this.dogLevel = Math.max(0, Math.min(MAX_LEVEL, tag.getInt("Level")));
        this.dogXp = Math.max(0, tag.getInt("Xp"));
        this.skillPoints = Math.max(0, tag.getInt("Points"));
        this.kills = Math.max(0, tag.getInt("Kills"));
        int[] ranks = tag.getIntArray("Ranks");
        for (int i = 0; i < this.statRanks.length; i++) {
            this.statRanks[i] = i < ranks.length ? Math.max(0, Math.min(DogStat.MAX_RANK, ranks[i])) : 0;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RottweilerMode", this.getMode().ordinal());
        CompoundTag progress = new CompoundTag();
        this.writeProgress(progress);
        tag.put("RottweilerProgress", progress);
        tag.putInt("RageTicks", this.rageTicks);
        if (!this.getArmorStack().isEmpty()) tag.put("DogArmor", this.getArmorStack().save(new CompoundTag()));
        if (this.guardPos != null) {
            tag.putInt("GuardX", this.guardPos.getX());
            tag.putInt("GuardY", this.guardPos.getY());
            tag.putInt("GuardZ", this.guardPos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("RottweilerProgress")) this.readProgress(tag.getCompound("RottweilerProgress"));
        this.rageTicks = tag.getInt("RageTicks");
        this.setArmorStack(tag.contains("DogArmor") ? ItemStack.of(tag.getCompound("DogArmor")) : ItemStack.EMPTY);
        if (tag.contains("GuardX")) this.guardPos = new BlockPos(tag.getInt("GuardX"), tag.getInt("GuardY"), tag.getInt("GuardZ"));
        this.synchronizeGrowthStage();
        this.setMode(DogMode.byIndex(tag.getInt("RottweilerMode")));
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return ModEntities.ROTTWEILER.get().create(level);
    }

    // ------------------------------------------------------------------ sons

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (this.isAggressive() || this.getTarget() != null) return ModSounds.GROWL.get();
        if (this.isTame() && this.getHealth() < this.getMaxHealth() * 0.3F) return ModSounds.WHINE.get();
        if (this.getMode() == DogMode.LIE) return this.random.nextInt(3) == 0 ? ModSounds.HUFF.get() : null;
        if (this.pantingTicks > 0) return ModSounds.PANT.get();
        int roll = this.random.nextInt(12);
        if (roll < 4) return ModSounds.SNIFF.get();
        if (roll < 7) return ModSounds.PANT.get();
        if (roll < 8) return ModSounds.WOOF.get();
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return ModSounds.YELP.get(); }

    @Override
    protected SoundEvent getDeathSound() { return ModSounds.WHINE.get(); }

    // ------------------------------------------------------------------ animations

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rottweiler_controller", 6, state -> {
            // vitesse réelle (blocs/tick), lissée, calculée côté client
            if (this.tickCount != this.lastSpeedTick) {
                this.lastSpeedTick = this.tickCount;
                double dx = this.getX() - this.xo;
                double dz = this.getZ() - this.zo;
                double speed = Math.sqrt(dx * dx + dz * dz);
                this.smoothSpeed += (speed - this.smoothSpeed) * 0.35D;
            }
            boolean moving = this.smoothSpeed > 0.03D;
            DogMode mode = this.getMode();

            if (mode == DogMode.LIE && !this.isInWaterOrBubble()) {
                state.getController().setAnimation(LIE);
            } else if (this.isEatingTreat()) {
                state.getController().setAnimation(EAT);
            } else if (this.isBeingPetted()) {
                state.getController().setAnimation(PET);
            } else if (mode == DogMode.SIT) {
                state.getController().setAnimation(SIT);
            } else if (this.isAggressive() && this.getGrowthStage() != GrowthStage.PUPPY) {
                state.getController().setAnimation(moving ? ATTACK_RUN : BITE);
            } else if (moving) {
                if (this.smoothSpeed > 0.33D) state.getController().setAnimation(RUN);
                else if (this.smoothSpeed > 0.12D) state.getController().setAnimation(TROT);
                else state.getController().setAnimation(WALK);
            } else if (mode == DogMode.GUARD) {
                state.getController().setAnimation(GUARD);
            } else {
                state.getController().setAnimation(IDLE);
            }
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Nullable
    public BlockPos getGuardPos() {
        return guardPos;
    }
}
