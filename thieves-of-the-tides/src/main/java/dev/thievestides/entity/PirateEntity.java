package dev.thievestides.entity;

import dev.thievestides.Grudge;
import dev.thievestides.ThievesTides;
import dev.thievestides.PiratesConfig;
import dev.thievestides.ship.ShipEntity;
import dev.thievestides.Contracts;
import dev.thievestides.entity.ai.DrinkRumGoal;
import dev.thievestides.entity.ai.LootChestGoal;
import dev.thievestides.entity.ai.SaberAttackGoal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import dev.thievestides.entity.ai.RaidFleeGoal;
import dev.thievestides.entity.ai.RaidMarchGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A pirate: attacks every living thing (except other pirates), opens and closes doors but never breaks blocks,
 * steals from chests and barrels and drops its loot when killed. Raiders land on coasts, then run back to the sea.
 * Fights with wind-up saber moves and drinks rum to heal when wounded.
 */
public class PirateEntity extends Monster implements Seafarer {
    public static final String RAIDER_TAG = "TidesRaider";
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(PirateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> CREW_FLAGS = SynchedEntityData.defineId(PirateEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ROLE = SynchedEntityData.defineId(PirateEntity.class, EntityDataSerializers.BYTE);
    /** Dancing to the piano (In Da Club): until danceUntil, or until someone attacks him. */
    private static final EntityDataAccessor<Boolean> DANCING = SynchedEntityData.defineId(PirateEntity.class, EntityDataSerializers.BOOLEAN);
    private long danceUntil;
    private float roleYaw;

    private final CrewState crewState = new CrewState();
    private int rum;

    private final SimpleContainer loot = new SimpleContainer(9);
    private boolean raider;
    private boolean fleeing;
    private int raidTicks;
    @Nullable private BlockPos raidTarget;
    @Nullable private BlockPos landing;
    @Nullable private BlockPos home;
    private int homeRadius = 10;
    /** Tortuga: where he sits at night (in the tavern or the cabaret); a sitter sits there day and night. */
    @Nullable private BlockPos nightSeat;
    private boolean sitter;
    private int travel;
    @Nullable private UUID mothership;

    public PirateEntity(EntityType<? extends PirateEntity> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanFloat(true);
        }
        xpReward = 10;
        setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    // ------------------------------------------------------------------ look, animations, rum

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
        entityData.define(CREW_FLAGS, (byte) 0);
        entityData.define(ROLE, (byte) 0);
        entityData.define(DANCING, false);
    }

    @Override
    public int role() {
        return entityData.get(ROLE);
    }

    /** Makes him one of the cabaret's musicians, facing this way. */
    public void setRole(int role, float yaw) {
        entityData.set(ROLE, (byte) role);
        roleYaw = yaw;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** How many texture variants this kind of pirate has. */
    protected int variantCount() {
        return 6;
    }

    protected int startingRum() {
        return 1;
    }

    @Override
    public CrewState crew() {
        return crewState;
    }

    @Override
    public int getVariant() {
        return entityData.get(VARIANT);
    }

    private void setFlag(int bit, boolean on) {
        byte b = entityData.get(CREW_FLAGS);
        entityData.set(CREW_FLAGS, (byte) (on ? b | bit : b & ~bit));
    }

    @Override
    public boolean isAiming() {
        return (entityData.get(CREW_FLAGS) & 1) != 0;
    }

    @Override
    public void setAiming(boolean aiming) {
        if (aiming != isAiming()) setFlag(1, aiming);
    }

    @Override
    public boolean hasRum() {
        return (entityData.get(CREW_FLAGS) & 2) != 0;
    }

    @Override
    public void useRum() {
        rum = Math.max(0, rum - 1);
        setFlag(2, rum > 0);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (!crewState.handle(id, tickCount)) super.handleEntityEvent(id);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DrinkRumGoal(this));
        goalSelector.addGoal(1, new dev.thievestides.entity.ai.CastawayGoal(this, dev.thievestides.ship.Faction.PIRATE));
        goalSelector.addGoal(3, new dev.thievestides.entity.ai.RestGoal(this));
        registerAttackGoal();
        goalSelector.addGoal(3, new RaidFleeGoal(this));
        goalSelector.addGoal(4, new LootChestGoal(this));
        goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        goalSelector.addGoal(6, new RaidMarchGoal(this));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, PirateEntity.class));
        // they notice anyone in sight up to 20 blocks
        targetSelector.addGoal(2, new SpotGoal<>(this, Player.class, this::wantsToAttack));
        targetSelector.addGoal(3, new SpotGoal<>(this, LivingEntity.class, PirateEntity::isPrey));
    }

    /**
     * Before the grudge pirates only go for players who come close (10 blocks).
     * Once a player has hurt them, they attack on sight.
     */
    /** Nearest visible prey within 20 blocks (whatever the follow range, which stays longer for the chase). */
    static class SpotGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
        SpotGoal(net.minecraft.world.entity.Mob mob, Class<T> type, java.util.function.Predicate<LivingEntity> which) {
            super(mob, type, 5, true, false, which);
        }

        @Override
        protected double getFollowDistance() {
            return 20.0;
        }
    }

    protected boolean wantsToAttack(LivingEntity e) {
        // pirates attack every player they see (survival); the grudge only makes them hunt from farther away.
        // In Tortuga the friends of the Brethren walk in peace, and a legend of Tortuga is let alone everywhere.
        return e instanceof Player p && !dev.thievestides.PirateStanding.spares(this, p);
    }

    /** Drinks with the hand that holds the weapon (Copix has no other). */
    public boolean drinksWithWeaponHand() {
        return false;
    }

    /** Grudge points earned by killing this pirate. */
    public int grudgeValue() {
        return 1;
    }

    public void setMothership(UUID ship) {
        mothership = ship;
    }

    protected void registerAttackGoal() {
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.2, 15, () -> true, SLASH_R, SLASH_L, OVERHEAD, SLASH_R));
    }

    /** Everything is prey, except pirates, bosses, armor stands and sea creatures they can't reach. */
    /**
     * What pirates attack on sight besides players: every creature, passive or hostile. Never invisible or invulnerable
     * things (markers, spirits, parts of other mods' creatures), never bosses, never what they cannot see.
     */
    public static boolean isPrey(LivingEntity e) {
        if (e instanceof PirateEntity || e instanceof Player || e instanceof ArmorStand || e instanceof WaterAnimal || e instanceof CabaretArtistEntity) return false;
        if (e.getType().is(Tags.EntityTypes.BOSSES) || !Seafarer.worthFighting(e)) return false;
        // every creature they can reach, passive or hostile (not bats and other ambient flyers, not their own prisoners)
        if (e.getTags().contains("thieves_tides_prisoner")) return false;
        // Behemoth Moon creatures are under the moon's truce with every monster: pirates' blows would never land
        if (e.getPersistentData().contains("behemothmoon_moon") || e.getPersistentData().contains("behemothmoon_night")
                || "behemothmoon".equals(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).getNamespace())) return false;
        if (e.getPersistentData().getLong("thieves_tides_untouchable_pirate") > e.level().getGameTime()) return false;
        // what cannot be hurt is not prey (Ars Nouveau's Drygmys, Starbuncles... are invulnerable: endless blows)
        if (e.isInvulnerable() || !e.isAttackable()) return false;
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if (id != null && id.getNamespace().startsWith("ars_")) return false;
        return e instanceof net.minecraft.world.entity.Mob && !(e instanceof net.minecraft.world.entity.ambient.AmbientCreature);
    }

    // ------------------------------------------------------------------ spawning & equipment

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setLeftHanded(false);
        entityData.set(VARIANT, level.getRandom().nextInt(variantCount()));
        rum = startingRum();
        setFlag(2, rum > 0);
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return result;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.PIRATE_SABER.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.08F);
    }

    // ------------------------------------------------------------------ raids

    public void startRaid(BlockPos target, BlockPos landingPos) {
        raider = true;
        fleeing = false;
        raidTicks = 0;
        raidTarget = target.immutable();
        landing = landingPos.immutable();
        setPersistenceRequired();
    }

    // ------------------------------------------------------------------ prisoners and captives

    /** A prisoner of the Navy: locked in his cell (the Admiral's base), disarmed; he fights nobody, nobody fights him. */
    public void imprison(BlockPos cell) {
        addTag(NavyEntity.PRISONER);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
        setHome(cell, 3);
        setCanPickUpLoot(false);
    }

    public boolean prisoner() {
        return getTags().contains(NavyEntity.PRISONER);
    }

    /** Handcuffed by a player (item/HandcuffsItem): he follows him, a prisoner, until he is handed over to the Navy. */
    @Nullable private java.util.UUID captor;

    public void capture(Player by) {
        captor = by.getUUID();
        addTag(NavyEntity.PRISONER);
        setTarget(null);
        setAggressive(false);
        if (getVehicle() != null) stopRiding();
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
        setPersistenceRequired();
        clearRestriction();
        home = null;
        nightSeat = null;
    }

    @Nullable
    public java.util.UUID captor() {
        return captor;
    }

    private int captorLost;

    /** The captive follows his captor (by the chain), and is brought along when he falls too far behind. */
    private void followCaptor() {
        Player p = level().getPlayerByUUID(captor);
        if (p == null || !p.isAlive() || p.level() != level()) {
            getNavigation().stop();
            // left alone a minute: he slips his cuffs
            if (++captorLost > 1200) {
                captor = null;
                captorLost = 0;
                removeTag(NavyEntity.PRISONER);
            }
            return;
        }
        captorLost = 0;
        if (tickCount % 20 == 0 && p instanceof net.minecraft.server.level.ServerPlayer sp && handOver(sp)) return;
        double d = distanceToSqr(p);
        if (d > 24 * 24 || p.isPassenger() && d > 6 * 6) {
            moveTo(p.getX(), p.getY(), p.getZ(), getYRot(), 0.0F);
            getNavigation().stop();
        } else if (d > 2.6 * 2.6) {
            if (tickCount % 10 == 0 || getNavigation().isDone()) getNavigation().moveTo(p, d > 64 ? 1.2 : 1.0);
        } else {
            getNavigation().stop();
        }
        getLookControl().setLookAt(p, 30.0F, 30.0F);
    }

    /** Near an officer, a commander or the Admiral (his captor not far): handed over to the Navy, taken away. */
    private boolean handOver(net.minecraft.server.level.ServerPlayer by) {
        if (distanceToSqr(by) > 10 * 10) return false;
        LivingEntity taker = null;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0),
                e -> e.isAlive() && (e instanceof NavyOfficerEntity || e instanceof NavyCommanderEntity || e instanceof AdmiralEntity))) {
            taker = e;
            break;
        }
        if (taker == null) return false;
        dev.thievestides.AdmiralJobs.onDelivered(by);
        dev.thievestides.Standing.add(by, 3);
        net.minecraft.world.item.ItemStack pay = new net.minecraft.world.item.ItemStack(dev.thievestides.ThievesTides.DOUBLOON.get(), 4);
        if (!by.getInventory().add(pay)) by.drop(pay, false);
        by.sendSystemMessage(Component.translatable("message.thieves_tides.handcuffs.delivered", getDisplayName(), taker.getDisplayName())
                .withStyle(net.minecraft.ChatFormatting.AQUA));
        dev.thievestides.Grudge.award(by, "prisoner_delivered");
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, getX(), getY() + 1.0, getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        }
        playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.8F);
        discard();
        return true;
    }

    public void setHome(BlockPos pos, int radius) {
        home = pos.immutable();
        homeRadius = radius;
        restrictTo(home, radius);
        setPersistenceRequired();
    }

    /** Tortuga's evenings: where he sits (a sitter stays there all day too). */
    public void setNightSeat(@Nullable BlockPos seat, boolean sitter) {
        this.nightSeat = seat == null ? null : seat.immutable();
        this.sitter = sitter;
    }

    public static boolean night(Level level) {
        long t = level.getDayTime() % 24000L;
        return t >= 12800L && t < 23200L;
    }

    /**
     * The people of Tortuga: at nightfall they all go and sit in the tavern or the cabaret, drink and listen to the
     * music; at dawn they get up and go home. The gunners of the watchtowers, the traders and the musicians stay at
     * their posts.
     */
    private void tickNightLife() {
        if (nightSeat == null || role() != 0 || getTags().contains(dev.thievestides.Tortuga.WATCH) || this instanceof TortugaTraderEntity) return;
        boolean seated = getVehicle() instanceof SeatEntity;
        if (getTarget() != null || isAggressive()) return;
        if (seated && random.nextInt(600) == 0 && crew().anim == 0) playAnim(DRINK);      // a swig of rum now and then
        if (tickCount % 20 != 7) return;
        boolean want = sitter || night(level());
        if (want) {
            if (seated) {
                travel = 0;
                return;
            }
            if (distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(nightSeat)) < 2.2 * 2.2) {
                getNavigation().stop();
                if (!SeatEntity.sit(this, nightSeat)) {
                    BlockPos other = freeSeatNear(nightSeat, 6);
                    if (other != null) {
                        nightSeat = other;
                    } else if (!sitter) {
                        restrictTo(nightSeat, 5);
                    }
                }
                travel = 0;
                return;
            }
            restrictTo(nightSeat, 3);
            travel += 20;
            if (!getNavigation().isInProgress() || travel % 100 == 0) {
                getNavigation().moveTo(nightSeat.getX() + 0.5, nightSeat.getY(), nightSeat.getZ() + 0.5, 0.9);
            }
            if (travel > 2400 && level().getNearestPlayer(this, 24.0) == null
                    && level().getNearestPlayer(nightSeat.getX() + 0.5, nightSeat.getY(), nightSeat.getZ() + 0.5, 24.0, false) == null) {
                // nobody watching: the long way round is skipped
                getNavigation().stop();
                moveTo(nightSeat.getX() + 0.5, nightSeat.getY(), nightSeat.getZ() + 0.5, getYRot(), 0.0F);
            }
        } else {
            if (seated) stopRiding();
            travel = 0;
            if (home != null && !home.equals(getRestrictCenter())) restrictTo(home, homeRadius);
        }
    }

    @Nullable
    private BlockPos freeSeatNear(BlockPos at, int r) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -2, -r), at.offset(r, 2, r))) {
            if (level().getBlockState(p).getBlock() instanceof dev.thievestides.block.SeatBlock && !SeatEntity.occupied(level(), p)) return p.immutable();
        }
        return null;
    }

    /** Free to roam again (back aboard). */
    public void clearHome() {
        home = null;
        clearRestriction();
    }

    public boolean isRaider() {
        return raider;
    }

    public boolean isFleeing() {
        return fleeing;
    }

    @Nullable
    public BlockPos getRaidTarget() {
        return raidTarget;
    }

    @Nullable
    public BlockPos getLanding() {
        return landing;
    }

    public SimpleContainer getLoot() {
        return loot;
    }

    public int lootStacks() {
        int n = 0;
        for (int i = 0; i < loot.getContainerSize(); i++) {
            if (!loot.getItem(i).isEmpty()) n++;
        }
        return n;
    }

    public boolean canLoot() {
        return raider && PiratesConfig.LOOT_CHESTS.get() && !fleeing && lootStacks() < loot.getContainerSize();
    }

    private int blind;

    // ------------------------------------------------------------------ the emissary (white flag, ransom)

    @Nullable private java.util.UUID emissaryFor;
    private int ransom;
    private long ransomDeadline;
    private boolean offered;

    public boolean isEmissary() {
        return emissaryFor != null;
    }

    @Nullable
    public java.util.UUID emissaryFor() {
        return emissaryFor;
    }

    public int ransom() {
        return ransom;
    }

    public void becomeEmissary(ServerPlayer player, int cost) {
        emissaryFor = player.getUUID();
        ransom = cost;
        offered = false;
        ransomDeadline = level().getGameTime() + 20 * 150;      // he has 2 min 30 to find the player
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.WHITE_BANNER));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        setCustomName(Component.translatable("entity.thieves_tides.emissary"));
        setCustomNameVisible(true);
        setPersistenceRequired();
    }

    /** Deal over: he leaves in peace (paid) or draws his saber (refused). */
    public void endEmissary(boolean fight) {
        emissaryFor = null;
        setCustomName(null);
        setCustomNameVisible(false);
        if (fight && isAlive()) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.PIRATE_SABER.get()));
            setDropChance(EquipmentSlot.MAINHAND, 0.08F);
        }
    }

    public void leaveInPeace() {
        emissaryFor = null;
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 1, getZ(), 20, 0.3, 0.6, 0.3, 0.02);
        }
        discard();
    }

    private void tickEmissary() {
        setTarget(null);
        if (isAggressive()) setAggressive(false);
        if (!(level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        long now = sl.getGameTime();
        Player p = sl.getPlayerByUUID(emissaryFor);
        if (p == null || !p.isAlive()) {
            if (now > ransomDeadline) leaveInPeace();           // nobody to talk to
            return;
        }
        double d = distanceTo(p);
        if (d > 4.0) {
            if (tickCount % 20 == 0) getNavigation().moveTo(p, 1.0);
        } else {
            getNavigation().stop();
            getLookControl().setLookAt(p);
            if (!offered && p instanceof ServerPlayer sp) {
                offered = true;
                ransomDeadline = now + 20 * 60;                     // one minute to decide
                dev.thievestides.PirateRaids.offerRansom(sl, this, sp);
            }
        }
        if (offered && p instanceof ServerPlayer sp && (ransomDeadline - now) == 20 * 15) {
            sp.displayClientMessage(Component.translatable("message.thieves_tides.ransom.hurry").withStyle(ChatFormatting.GOLD), true);
        }
        if (now > ransomDeadline) dev.thievestides.PirateRaids.ransomRefused(this, "message.thieves_tides.ransom.refused");
    }

    @Override
    protected InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (isEmissary() && hand == net.minecraft.world.InteractionHand.MAIN_HAND) {
            if (player instanceof ServerPlayer sp) {
                if (player.getItemInHand(hand).is(ThievesTides.DOUBLOON.get())) dev.thievestides.PirateRaids.payRansom(sp);
                else dev.thievestides.PirateRaids.offerRansom((net.minecraft.server.level.ServerLevel) level(), this, sp);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    public boolean dancing() {
        return entityData.get(DANCING);
    }

    /** The piano plays the party tune: he dances (getting up from his seat) until the given time, unless he is fighting. */
    public void dance(long until) {
        if (getTarget() != null || isAggressive() || !isAlive() || isInWater()) return;
        danceUntil = until;
        if (!dancing()) {
            entityData.set(DANCING, true);
            if (getVehicle() instanceof SeatEntity) stopRiding();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (prisoner()) {
            // a prisoner never fights: no target, no weapon; a captive follows the one who took him
            if (getTarget() != null) super.setTarget(null);
            if (isAggressive()) setAggressive(false);
            if (tickCount % 100 == 0 && !getMainHandItem().isEmpty()) setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
            if (getVehicle() instanceof SeatEntity) stopRiding();
            if (captor != null) followCaptor();
            return;
        }
        if (dancing()) {
            if (getTarget() != null || isAggressive() || level().getGameTime() > danceUntil) {
                entityData.set(DANCING, false);
            } else {
                // he stays where he is and dances: nothing else moves him
                getNavigation().stop();
                getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
                return;
            }
        }
        if (getTarget() != null && getVehicle() instanceof SeatEntity) stopRiding();      // up from his chair to fight
        tickNightLife();
        if (role() != 0 && getTarget() == null && getLastHurtByMob() == null) {
            // a musician stays at his place and plays (the piano plays the tune, see PianoBlockEntity); the pianist on his bench
            getNavigation().stop();
            if (role() == ROLE_PIANO && home != null && !(getVehicle() instanceof SeatEntity) && tickCount % 20 == 3
                    && level().getBlockState(home).getBlock() instanceof dev.thievestides.block.SeatBlock) {
                SeatEntity.sit(this, home);
            }
            if (home != null && !(getVehicle() instanceof SeatEntity) && distanceToSqr(home.getX() + 0.5, getY(), home.getZ() + 0.5) > 0.6) {
                moveTo(home.getX() + 0.5, getY(), home.getZ() + 0.5, roleYaw, 0.0F);
            }
            setYRot(roleYaw);
            yBodyRot = roleYaw;
            if (tickCount % 40 == 0) yHeadRot = roleYaw + (random.nextFloat() - 0.5F) * 30.0F;
        }
        if (emissaryFor != null) {
            tickEmissary();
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
        Seafarer.retargetNearest(this, e -> isPrey(e) || e instanceof Player p && !p.isCreative() && !p.isSpectator()
                && !dev.thievestides.PirateStanding.spares(this, p) || e == getLastHurtByMob());
        if (!raider) return;
        raidTicks++;
        // full pockets don't send them home at once: they stay and fight (and burn) a good while before running off
        if (!fleeing && (raidTicks > PiratesConfig.RAID_DURATION.get() * 20
                || lootStacks() >= 5 && raidTicks > PiratesConfig.RAID_MIN_STAY.get() * 20)) {
            fleeing = true;
        }
        if (fleeing && mothership != null && landing != null && blockPosition().closerThan(landing, 5.0)
                && level() instanceof net.minecraft.server.level.ServerLevel server && server.getEntity(mothership) instanceof ShipEntity ship
                && ship.isAlive() && ship.reboard(this)) {
            raider = false;
            fleeing = false;
            return;
        }
        if (fleeing && landing != null && blockPosition().closerThan(landing, 4.0) && level().getNearestPlayer(this, 24.0) == null) {
            escape();
        } else if (raidTicks > PiratesConfig.RAID_DURATION.get() * 60 && level().getNearestPlayer(this, 64.0) == null) {
            escape();
        }
    }

    /** The raider gets away, with everything it stole. */
    private void escape() {
        if (lootStacks() > 0) {
            for (Player p : level().players()) {
                if (p instanceof ServerPlayer sp && sp.distanceToSqr(this) < 128 * 128) {
                    sp.sendSystemMessage(Component.translatable("message.thieves_tides.escaped").withStyle(ChatFormatting.DARK_RED));
                }
            }
        }
        discard();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        // a ship's crew (aboard while she sails, kept around her while she lies at anchor) never just vanishes
        return !raider && !(getVehicle() instanceof ShipEntity) && !hasRestriction() && !getTags().contains(ShipEntity.CREW_TAG)
                && super.removeWhenFarAway(distance);
    }

    // ------------------------------------------------------------------ combat

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && dancing()) {
            danceUntil = 0L;
            entityData.set(DANCING, false);              // attacked: the party is over for him
        }
        if (hurt && source.getEntity() instanceof ServerPlayer player && !player.isCreative()) Grudge.offend(player);
        if (hurt && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof PirateEntity)) {
            // The whole crew answers.
            for (PirateEntity mate : level().getEntitiesOfClass(PirateEntity.class, getBoundingBox().inflate(16.0))) {
                if (mate != this && mate.getTarget() == null && Seafarer.worthFighting(attacker) && mate.getSensing().hasLineOfSight(attacker)) mate.setTarget(attacker);
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && isEmissary()) {
            dev.thievestides.PirateRaids.ransomRefused(this, source.getEntity() instanceof Player
                    ? "message.thieves_tides.ransom.killed" : "message.thieves_tides.ransom.lost");
        }
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            Grudge.add(player, grudgeValue());
            Contracts.onKill(player, this);
        }
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean hitByPlayer) {
        super.dropCustomDeathLoot(source, looting, hitByPlayer);
        for (int i = 0; i < loot.getContainerSize(); i++) {
            ItemStack stack = loot.getItem(i);
            if (!stack.isEmpty()) spawnAtLocation(stack.copy());
        }
        loot.clearContent();
    }

    // ------------------------------------------------------------------ sounds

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

    // ------------------------------------------------------------------ save / load

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (captor != null) tag.putUUID("Captor", captor);
        tag.put("PirateLoot", loot.createTag());
        tag.putInt("Variant", getVariant());
        tag.putInt("Rum", rum);
        if (role() != 0) {
            tag.putInt("Role", role());
            tag.putFloat("RoleYaw", roleYaw);
        }
        tag.putBoolean(RAIDER_TAG, raider);
        tag.putBoolean("Fleeing", fleeing);
        tag.putInt("RaidTicks", raidTicks);
        if (emissaryFor != null) {
            tag.putUUID("EmissaryFor", emissaryFor);
            tag.putInt("Ransom", ransom);
            tag.putLong("RansomDeadline", ransomDeadline);
            tag.putBoolean("RansomOffered", offered);
        }
        if (raidTarget != null) tag.put("RaidTarget", NbtUtils.writeBlockPos(raidTarget));
        if (landing != null) tag.put("Landing", NbtUtils.writeBlockPos(landing));
        if (mothership != null) tag.putUUID("Mothership", mothership);
        if (home != null) {
            tag.put("PirateHome", NbtUtils.writeBlockPos(home));
            tag.putInt("PirateHomeRadius", homeRadius);
        }
        if (nightSeat != null) {
            tag.putLong("NightSeat", nightSeat.asLong());
            tag.putBoolean("Sitter", sitter);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        captor = tag.hasUUID("Captor") ? tag.getUUID("Captor") : null;
        if (tag.contains("PirateLoot", Tag.TAG_LIST)) loot.fromTag(tag.getList("PirateLoot", Tag.TAG_COMPOUND));
        if (tag.hasUUID("EmissaryFor")) {
            emissaryFor = tag.getUUID("EmissaryFor");
            ransom = tag.getInt("Ransom");
            ransomDeadline = tag.getLong("RansomDeadline");
            offered = tag.getBoolean("RansomOffered");
        }
        entityData.set(VARIANT, tag.getInt("Variant"));
        rum = tag.getInt("Rum");
        if (tag.contains("Role")) setRole(tag.getInt("Role"), tag.getFloat("RoleYaw"));
        if (tag.contains("NightSeat")) {
            nightSeat = BlockPos.of(tag.getLong("NightSeat"));
            sitter = tag.getBoolean("Sitter");
        }
        setFlag(2, rum > 0);
        raider = tag.getBoolean(RAIDER_TAG);
        fleeing = tag.getBoolean("Fleeing");
        raidTicks = tag.getInt("RaidTicks");
        if (tag.contains("RaidTarget")) raidTarget = NbtUtils.readBlockPos(tag.getCompound("RaidTarget"));
        if (tag.contains("Landing")) landing = NbtUtils.readBlockPos(tag.getCompound("Landing"));
        if (tag.hasUUID("Mothership")) mothership = tag.getUUID("Mothership");
        if (tag.contains("PirateHome")) {
            home = NbtUtils.readBlockPos(tag.getCompound("PirateHome"));
            homeRadius = tag.getInt("PirateHomeRadius");
            restrictTo(home, role() != 0 || this instanceof TortugaTraderEntity ? homeRadius : Math.max(8, homeRadius));
        }
    }
}
