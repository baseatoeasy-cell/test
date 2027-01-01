package dev.thievestides.ship;

import net.minecraft.world.InteractionResult;

import dev.thievestides.Contracts;
import dev.thievestides.Grudge;
import dev.thievestides.PiratesConfig;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.Clearable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

/**
 * An AI ship. Under sail she is one entity drawn from her {@link ShipDesign}: she follows the wind, avoids land,
 * fires broadsides from her manned cannons, can catch fire and sinks with her loot. When she stops for a boarding
 * (pirates), a port call (Navy, merchants) or because nobody is left at the wheel, she drops anchor and becomes
 * real blocks: decks, cabins, hold and chests can be walked and fought on, and her crew moves about freely.
 */
public class ShipEntity extends Entity {
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SINKING = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HIT_TIME = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FIRE = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ANCHORED = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    /** The Lord's flagship coming out of the fog (LordHunt): ticks left of her arrival. */
    private static final EntityDataAccessor<Integer> ARRIVAL = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Bit k: cannon k was taken off the ship (she sails without it). */
    private static final EntityDataAccessor<Integer> MISSING_GUNS = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Guns 32 to 63 (the Lord of the Seas' ship has 40). */
    private static final EntityDataAccessor<Integer> MISSING_GUNS_HI = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Bit i: mast i has fallen (below 20 % health; it comes back when the ship has recovered). */
    private static final EntityDataAccessor<Integer> MASTS_DOWN = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    /** Crescent Sails sewn on by her captain (Behemoth Moon). */
    private static final EntityDataAccessor<Boolean> CRESCENT = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    /** Captured ship under sail: which gun each player aboard (but her captain) stands at (player UUID -> cannon index). */
    private static final EntityDataAccessor<CompoundTag> GUNNERS = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Captured ship: her captain (the one who sails her), so that the clients know too. */
    private static final EntityDataAccessor<Boolean> OWNED = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.BOOLEAN);
    /** Deck turrets under sail, for the renderer: local cell and the block where the real turret stands now. */
    private static final EntityDataAccessor<java.util.Optional<UUID>> CAPTAIN_ID = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<CompoundTag> DECK = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Anchored ships of each level, for the block guard (they cannot be taken apart). */
    private static final Map<Level, Set<ShipEntity>> ANCHORED_SHIPS = new java.util.WeakHashMap<>();
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public enum Mode { WANDER, HUNT, FLEE, RAID_APPROACH, RAID_WAIT, LEAVE }

    private enum Phase { SAILING, ANCHORING, ANCHORED }

    public final ShipClass cls;
    private Mode mode = Mode.WANDER;
    private Phase phase = Phase.SAILING;
    private double speed;
    @Nullable private Vec3 destination;
    @Nullable private UUID huntPlayer;
    /** The Lord's flagship sent after a player (LordHunt): she gives up when he is out of reach, then vanishes. */
    private boolean lordsHunt;
    private int lostTicks;
    @Nullable private Entity target;
    private final Set<UUID> provokedBy = new HashSet<>();
    private final List<UUID> landedCrew = new ArrayList<>();
    @Nullable private BlockPos landing;
    private int modeTicks;
    private int retargetTicks;
    private int cannonCooldown = 60;
    private final List<int[]> volley = new ArrayList<>(); // {delay, cannonIndex}
    private int avoidTicks;
    private float avoidHeading;
    private int lonelyTicks;
    private int age;
    private boolean persistent;
    /** A raid ship only carries raiders to the coast: she never turns into blocks. */
    private boolean raid;
    @Nullable private Player lastAttacker;

    // anchoring
    private int anchorTicks;
    private int anchorCooldown;
    private int anchoredTicks;
    private int awayTicks;
    /** Ticks spent at battle stations since she anchored (a foe at sea delays her leaving, a minute at most). */
    private int battleTicks;
    /** The Lord's flagship: treasure blocks of her hold already broken off (design indices; never put back). */
    private final Set<Integer> taken = new HashSet<>();
    private int abandonedTicks;
    private boolean abandoned;
    @Nullable private BlockPos anchorOrigin;
    private Rotation anchorRot = Rotation.NONE;
    private final List<UUID> crewIds = new ArrayList<>();
    private boolean lootPlaced;
    /** The player who took her: a captured ship is his, he sails her from the wheel. */
    @Nullable
    private UUID captain;
    /** Contents of her chests, barrels and cannons while she sails (design index -> block entity data). */
    private final Map<Integer, CompoundTag> cargo = new java.util.HashMap<>();
    private float throttle;
    private int helmless;
    private boolean docking;
    /** Turrets (Sentinelles) her captain set on her decks: local cell, block (as at heading 0), where it stands now. */
    private final List<DeckGun> deckGuns = new ArrayList<>();

    private static final class DeckGun {
        final BlockPos local;
        final BlockState state;
        @Nullable
        BlockPos live;

        DeckGun(BlockPos local, BlockState state, @Nullable BlockPos live) {
            this.local = local;
            this.state = state;
            this.live = live;
        }
    }
    @Nullable
    private UUID remount;
    /** Carried by every crew member: they belong to a ship and never despawn like a stray monster. */
    public static final String CREW_TAG = "thieves_tides_crew";
    private final List<UUID> prisonerIds = new ArrayList<>();
    /** Every block this ship put in the world when she anchored, so she always takes exactly those away again. */
    private long[] placed = new long[0];
    private int placedLayout;
    private boolean rebuild;
    private boolean prisonersFreed;
    private int lastHurtTick = -10000;
    private int triggerCheck;
    /** Client: when each mast started to fall (tickCount), for the animation. */
    private final int[] mastFallStart = new int[8];

    // client
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot;
    private float wheelAngle, wheelAngleO, turnSmooth;

    public ShipEntity(EntityType<? extends ShipEntity> type, Level level, ShipClass cls) {
        super(type, level);
        this.cls = cls;
        this.blocksBuilding = false;
        this.noPhysics = true;
        entityData.set(HEALTH, cls.maxHealth);
    }

    public ShipDesign design() {
        return ShipDesign.get(cls);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HEALTH, 1.0F);
        entityData.define(GUNNERS, new CompoundTag());
        entityData.define(OWNED, false);
        entityData.define(DECK, new CompoundTag());
        entityData.define(CAPTAIN_ID, java.util.Optional.empty());
        entityData.define(SINKING, 0);
        entityData.define(HIT_TIME, 0);
        entityData.define(FIRE, 0);
        entityData.define(ANCHORED, false);
        entityData.define(ARRIVAL, 0);
        entityData.define(MISSING_GUNS, 0);
        entityData.define(MISSING_GUNS_HI, 0);
        entityData.define(MASTS_DOWN, 0);
        entityData.define(CRESCENT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == MASTS_DOWN && level().isClientSide) {
            int down = entityData.get(MASTS_DOWN);
            for (int i = 0; i < mastFallStart.length; i++) {
                if ((down & (1 << i)) != 0 && mastFallStart[i] == 0) mastFallStart[i] = tickCount > 5 ? tickCount : -1000;
                if ((down & (1 << i)) == 0) mastFallStart[i] = 0;
            }
        }
    }

    public boolean cannonMissing(int k) {
        return k < 32 ? (entityData.get(MISSING_GUNS) & (1 << k)) != 0 : (entityData.get(MISSING_GUNS_HI) & (1 << (k - 32))) != 0;
    }

    public boolean mastDown(int i) {
        return (entityData.get(MASTS_DOWN) & (1 << i)) != 0;
    }

    /** Client: ticks since mast i started to fall (-1 if it stands). */
    public float mastFall(int i, float partial) {
        if (i >= mastFallStart.length || !mastDown(i)) return -1.0F;
        return tickCount - mastFallStart[i] + partial;
    }

    /** True if the design block i must not be placed or drawn now (fallen mast, cannon taken off). */
    public boolean skipped(int i) {
        if (!taken.isEmpty() && taken.contains(i)) return true;
        int g = design().groups[i];
        if (g >= 100) return cannonMissing(g - 100);
        return g >= 1 && mastDown(g - 1);
    }

    // ------------------------------------------------------------------ guard of the anchored ships

    /** The anchored ship that owns this block, or null. */
    @Nullable
    public static ShipEntity owner(Level level, BlockPos pos) {
        Set<ShipEntity> ships;
        synchronized (ANCHORED_SHIPS) {
            ships = ANCHORED_SHIPS.get(level);
            if (ships == null || ships.isEmpty()) return null;
            ships = new HashSet<>(ships);
        }
        for (ShipEntity ship : ships) {
            if (ship.isRemoved() || ship.anchorOrigin == null) continue;
            if (ship.blockIndex(pos) >= 0) return ship;
        }
        return null;
    }

    /** Design index of the block at this world position (anchored ship), or -1. */
    public int blockIndex(BlockPos pos) {
        if (anchorOrigin == null) return -1;
        Rotation inv = switch (anchorRot) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> anchorRot;
        };
        BlockPos cell = pos.subtract(anchorOrigin).rotate(inv);
        return design().indexOf(cell);
    }

    /** True if the position is within the anchored hull (no building there). */
    public boolean inside(BlockPos pos) {
        return anchorOrigin != null && contains(Vec3.atCenterOf(pos));
    }

    /** A cannon block of this anchored ship was broken: she will sail without it. */
    public void cannonRemoved(int designIndex) {
        int g = design().groups[designIndex];
        if (g >= 100) gunGone(g - 100);
    }

    /** The Lord's flagship only: the treasure of her hold can be broken off (diamond, netherite, gold, iron, source). */
    public boolean treasureBlock(int designIndex) {
        if (!cls.isLords()) return false;
        String id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(design().states[designIndex].getBlock()).toString();
        return id.equals("minecraft:diamond_block") || id.equals("minecraft:netherite_block") || id.equals("minecraft:iron_block")
                || id.equals("minecraft:gold_block") || id.equals("ars_nouveau:source_gem_block") || id.equals("minecraft:amethyst_block");
    }

    public void treasureTaken(int designIndex) {
        taken.add(designIndex);
    }

    public static Set<ShipEntity> anchoredIn(Level level) {
        synchronized (ANCHORED_SHIPS) {
            Set<ShipEntity> set = ANCHORED_SHIPS.get(level);
            return set == null ? Set.of() : new HashSet<>(set);
        }
    }

    /** The anchored ship this mob is crew of (null when none). */
    @Nullable
    public static ShipEntity anchoredShipOf(Entity mob) {
        if (!mob.getTags().contains(CREW_TAG)) return null;
        for (ShipEntity s : anchoredIn(mob.level())) {
            if (s.anchorOrigin != null && s.phase == Phase.ANCHORED && s.crewIds.contains(mob.getUUID())) return s;
        }
        return null;
    }

    /** At anchor: where her wheel's helmsman stands (world), or null. */
    @Nullable
    public BlockPos helmSpot() {
        return anchorOrigin == null || design().helm == null ? null : world(design().helm);
    }

    /** At anchor: one of the spots of her upper decks (world), where the crew walks. */
    @Nullable
    public BlockPos deckSpot(net.minecraft.util.RandomSource random) {
        ShipDesign d = design();
        if (anchorOrigin == null || d.deckSpots.isEmpty()) return helmSpot();
        return world(d.deckSpots.get(random.nextInt(d.deckSpots.size())));
    }

    /** At anchor, nobody left aboard: her helmsman is called back to the wheel, she is about to sail. */
    public boolean recalling() {
        return phase == Phase.ANCHORED && recall >= 0;
    }

    private void register(boolean anchored) {
        synchronized (ANCHORED_SHIPS) {
            Set<ShipEntity> set = ANCHORED_SHIPS.computeIfAbsent(level(), l -> new HashSet<>());
            if (anchored) set.add(this);
            else set.remove(this);
        }
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide && phase == Phase.ANCHORED) register(true);
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (!level().isClientSide) register(false);
    }

    public void init() {
        entityData.set(HEALTH, cls.maxHealth);
    }

    public float health() {
        return entityData.get(HEALTH);
    }

    public int sinkingTicks() {
        return entityData.get(SINKING);
    }

    public int hitTime() {
        return entityData.get(HIT_TIME);
    }

    /** 0 (no fire) to 100 (ablaze). */
    public int fireLevel() {
        return entityData.get(FIRE);
    }

    /** A glowing ball in her timbers: this much more fire aboard. */
    public void kindle(int more) {
        if (level().isClientSide || sinkingTicks() > 0) return;
        if (!isAnchored()) {
            setFire(fireLevel() + more);
            return;
        }
        List<BlockPos> spots = design().fire;
        if (spots.isEmpty()) return;
        BlockPos p = world(spots.get(random.nextInt(spots.size())));
        if (level().getBlockState(p).isAir()) level().setBlock(p, BaseFireBlock.getState(level(), p), 3);
    }

    private void setFire(int value) {
        entityData.set(FIRE, Mth.clamp(value, 0, 100));
    }

    public boolean isAnchored() {
        return entityData.get(ANCHORED);
    }

    public Component shipName() {
        return Component.translatable("entity.thieves_tides." + cls.id);
    }

    public void setHunting(UUID player) {
        huntPlayer = player;
        mode = Mode.HUNT;
        persistent = true;
    }

    public void setLordsHunt(boolean on) {
        lordsHunt = on;
        lostTicks = 0;
    }

    public boolean lordsHunt() {
        return lordsHunt;
    }

    /** The Lord's hunt, once a second: out of her reach (ashore, far, gone) for 2 minutes, she loses his trail. */
    private void huntWatch(ServerLevel level) {
        if (!lordsHunt || huntPlayer == null || phase != Phase.SAILING) return;
        Player hp = level.getPlayerByUUID(huntPlayer);
        boolean reach = hp != null && hp.isAlive() && hp.distanceToSqr(this) < 220 * 220 && LordHunt.atSea(hp);
        lostTicks = reach ? 0 : lostTicks + 20;
        if (lostTicks < 20 * 120) return;
        // a player who respawned meanwhile (his entity is newer than the chase) was caught, not lost
        if (hp instanceof ServerPlayer sp && sp.tickCount > lostTicks) LordHunt.lost(sp);
        huntPlayer = null;
        mode = Mode.LEAVE;
        modeTicks = 0;
    }

    /** Length of her arrival: the fog rolls in, she comes down out of it, lands, and the fog clears. */
    public static final int ARRIVAL_TICKS = 170, LANDS_AT = 45;

    /** The Lord's flagship sent after a player comes out of a fog and a storm, down from the sky onto the sea. */
    public void beginArrival() {
        entityData.set(ARRIVAL, ARRIVAL_TICKS);
    }

    public int arrival() {
        return entityData.get(ARRIVAL);
    }

    /** How high above the sea she is during her arrival (blocks), coming down slower and slower until she lands. */
    public float arrivalLift(float partial) {
        float t = entityData.get(ARRIVAL) - partial;
        if (t <= LANDS_AT) return 0.0F;
        float u = Math.min(1.0F, (t - LANDS_AT) / (ARRIVAL_TICKS - 25 - LANDS_AT));
        return 60.0F * u * u;
    }

    /** 0 to 1: how thick her arrival's fog is (rolling in, then clearing once she has landed). */
    public float arrivalFog(float partial) {
        float t = entityData.get(ARRIVAL) - partial;
        if (t <= 0.0F) return 0.0F;
        if (t > ARRIVAL_TICKS - 25) return (ARRIVAL_TICKS - t) / 25.0F;
        if (t < LANDS_AT) return t / LANDS_AT;
        return 1.0F;
    }

    private void tickArrival() {
        ServerLevel level = (ServerLevel) level();
        int t = entityData.get(ARRIVAL) - 1;
        entityData.set(ARRIVAL, t);
        setDeltaMovement(Vec3.ZERO);
        speed = 0;
        double sea = level.getSeaLevel();
        if (t == ARRIVAL_TICKS - 1) {
            level.playSound(null, getX(), sea, getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 4.0F, 0.5F);
        }
        // the storm: lightning all around her while she comes down
        if (t > LANDS_AT - 10 && t % 7 == 0) {
            double a = random.nextDouble() * Math.PI * 2, r = 20 + random.nextDouble() * 60;
            net.minecraft.world.entity.LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(getX() + Math.cos(a) * r, sea, getZ() + Math.sin(a) * r);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        if (t > LANDS_AT && t % 4 == 0) {
            // mist pouring off her as she comes down
            double lift = arrivalLift(0.0F);
            level.sendParticles(ParticleTypes.CLOUD, getX(), sea + lift + 6, getZ(), 30, cls.length * 0.3, 4.0, cls.length * 0.3, 0.02);
        }
        if (t == LANDS_AT) {
            // she lands: a great splash all along her hull, the horn
            ShipDesign d = design();
            for (int z = d.minZ; z <= d.maxZ; z += 3) {
                Vec3 w = toWorld(new Vec3(0, 0, z));
                level.sendParticles(ParticleTypes.SPLASH, w.x, sea + 0.5, w.z, 60, d.halfBeam * 0.8, 0.4, 1.5, 0.4);
                level.sendParticles(ParticleTypes.CLOUD, w.x, sea + 1.0, w.z, 8, d.halfBeam * 0.8, 0.5, 1.5, 0.08);
            }
            level.playSound(null, getX(), sea, getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 6.0F, 0.5F);
            level.playSound(null, getX(), sea, getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 8.0F, 0.6F);
            level.playSound(null, getX(), sea, getZ(), ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 6.0F, 0.6F);
        }
    }

    public boolean isHunting(Player player) {
        return player.getUUID().equals(huntPlayer);
    }

    public void setPersistent() {
        persistent = true;
    }

    // ------------------------------------------------------------------ the siege of a Navy fort

    /** Where the landed party goes (the officer), the stretch of sea wall she pounds to open a breach, the fort's guns. */
    @Nullable private BlockPos siegeTarget, siegeBreach;
    private final List<BlockPos> siegeGuns = new ArrayList<>();
    private int siegeTicks, siegeMin, siegeMax, breachAir = -1;
    private boolean siegeLanding, landed;

    /**
     * A fort raid: she heaves to off the fort and pounds it (its guns first, then a stretch of wall), for at least
     * minTicks; once a breach is open or the guns facing her are silenced (or after maxTicks) she runs in at the breach
     * and her crew climbs in through it, or onto the wall.
     */
    public void setSiege(BlockPos target, BlockPos breach, List<BlockPos> guns, int minTicks, int maxTicks) {
        siegeTarget = target.immutable();
        siegeBreach = breach.immutable();
        siegeGuns.clear();
        siegeGuns.addAll(guns);
        siegeMin = minTicks;
        siegeMax = maxTicks;
        raid = true;
        persistent = true;
        mode = Mode.RAID_APPROACH;
        modeTicks = 0;
    }

    public boolean isSieging() {
        return siegeBreach != null && !landed && sinkingTicks() == 0 && !isRemoved();
    }

    /** End of a fort raid: she goes down at once, whoever is aboard (players are put off, her pirates go with her). */
    public void sinkNow() {
        if (sinkingTicks() > 0 || isRemoved()) return;
        if (phase == Phase.ANCHORED || isAnchored()) disassemble();
        phase = Phase.SAILING;
        entityData.set(SINKING, 1);
        setCaptain(null);
        for (Entity e : new ArrayList<>(getPassengers())) {
            e.stopRiding();
            if (e instanceof PirateEntity) e.discard();
        }
        level().playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 2.0F, 0.6F);
    }

    private int breachAir(ServerLevel level) {
        int air = 0;
        for (BlockPos p : BlockPos.betweenClosed(siegeBreach.offset(-1, -1, -1), siegeBreach.offset(1, 1, 1))) {
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) air++;
        }
        return air;
    }

    private boolean gunsSilenced(ServerLevel level) {
        boolean any = false;
        for (BlockPos g : siegeGuns) {
            if (g.distSqr(blockPosition()) > 70 * 70) continue;
            any = true;
            if (level.getBlockState(g).is(ThievesTides.CANNON.get())) return false;
        }
        return any;
    }

    /** One volley at the fort: at a gun still firing on her, or at the stretch of wall to breach. */
    private void siegeVolley() {
        ServerLevel level = (ServerLevel) level();
        int shots = 1 + cls.length / 15;
        List<BlockPos> guns = new ArrayList<>();
        for (BlockPos g : siegeGuns) if (g.distSqr(blockPosition()) < 64 * 64 && level.getBlockState(g).is(ThievesTides.CANNON.get())) guns.add(g);
        for (int i = 0; i < shots; i++) {
            Vec3 aim;
            if (!guns.isEmpty() && random.nextInt(3) != 0) {
                BlockPos g = guns.get(random.nextInt(guns.size()));
                aim = Vec3.atCenterOf(g);
            } else {
                aim = Vec3.atCenterOf(siegeBreach).add((random.nextDouble() - 0.5) * 3.0, (random.nextDouble() - 0.5) * 2.0, (random.nextDouble() - 0.5) * 3.0);
            }
            Vec3 dir = aim.subtract(position()).multiply(1, 0, 1).normalize();
            Vec3 from = position().add(dir.scale(cls.beam / 2.0 + 1.0)).add(0, design().draft > 0 ? 2.5 : 2.0, 0);
            Ballistics.fire(level, from, aim, 1.0F, this, 12.0F, true);
        }
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.7F);
    }

    /** Spots her crew can climb to around the breach: the floor of the breach, the wall-walk, the yard behind. */
    private List<BlockPos> boardingSpots(ServerLevel level) {
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int y = siegeBreach.getY() + 8; y >= siegeBreach.getY() - 3; y--) {
                    BlockPos p = siegeBreach.offset(dx, y - siegeBreach.getY(), dz);
                    BlockState below = level.getBlockState(p.below());
                    if (!below.isFaceSturdy(level, p.below(), Direction.UP) || below.is(ThievesTides.CANNON.get())) continue;
                    if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) continue;
                    if (!level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
                    out.add(p);
                    break;
                }
            }
        }
        out.sort((a, b) -> Double.compare(a.distSqr(siegeBreach), b.distSqr(siegeBreach)));
        return out.size() > 14 ? new ArrayList<>(out.subList(0, 14)) : out;
    }

    /** She ran in at the breach: her crew climbs in (grapnels and ladders), the helmsman stays at the wheel. */
    private void boardFort() {
        ServerLevel level = (ServerLevel) level();
        List<BlockPos> spots = boardingSpots(level);
        if (spots.isEmpty()) {
            BlockPos shore = findShore(Vec3.atCenterOf(siegeBreach));
            if (shore != null) spots.add(shore);
        }
        if (spots.isEmpty()) spots.add(siegeBreach.above());
        landing = spots.get(0);
        List<Entity> crew = new ArrayList<>(getPassengers());
        for (int i = 1; i < crew.size(); i++) {
            if (crew.get(i) instanceof PirateEntity pirate) {
                BlockPos s = spots.get(i % spots.size());
                pirate.stopRiding();
                pirate.teleportTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
                pirate.startRaid(siegeTarget, s);
                pirate.setMothership(getUUID());
                landedCrew.add(pirate.getUUID());
                level.sendParticles(ParticleTypes.CLOUD, s.getX() + 0.5, s.getY() + 0.5, s.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
            }
        }
        landed = true;
        mode = Mode.RAID_WAIT;
        modeTicks = 0;
        level.playSound(null, landing, ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 2.5F, 1.0F);
    }

    /** Shots left to fire at the coast before landing the party (raid bombardment). */
    private int bombardShots;
    @Nullable private Vec3 bombardAt;

    public void setBombard(int shots) {
        bombardShots = shots;
    }

    /** One shot at the hunted player's surroundings, from her side facing the shore. */
    private void bombard(Player hunted) {
        ServerLevel level = (ServerLevel) level();
        if (bombardAt == null) bombardAt = hunted.position();
        double x = bombardAt.x + (random.nextDouble() - 0.5) * 24, z = bombardAt.z + (random.nextDouble() - 0.5) * 24;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        Vec3 aim = new Vec3(x, y, z);
        Vec3 dir = aim.subtract(position()).multiply(1, 0, 1).normalize();
        Vec3 from = position().add(dir.scale(cls.beam / 2.0 + 1.0)).add(0, design().draft > 0 ? 2.5 : 2.0, 0);
        Ballistics.fire(level, from, aim, 1.5F, this, 12.0F, true);
        bombardShots--;
    }

    public void setRaid(boolean raid) {
        this.raid = raid;
    }

    public void setDestination(Vec3 dest) {
        destination = dest;
    }

    public boolean isHelmsman(Entity entity) {
        return getFirstPassenger() == entity;
    }

    /** How dangerous a crew member is: the most dangerous one takes the wheel. */
    public static int rank(EntityType<?> t) {
        if (t == ThievesTides.SEA_LORD.get()) return 5;
        if (t == ThievesTides.GRAND_CORSAIR.get() || t == ThievesTides.NAVY_COMMANDER.get()) return 4;
        if (t == ThievesTides.PIRATE_CAPTAIN.get() || t == ThievesTides.NAVY_OFFICER.get()) return 3;
        if (t == ThievesTides.PIRATE_GUNNER.get() || t == ThievesTides.MARINE.get() || t == ThievesTides.NAVY_SWORDSMAN.get()) return 2;
        return 1;
    }

    public static int rank(Entity e) {
        return rank(e.getType());
    }

    /** True for a crewman standing at one of the guns (both hands on it). */
    public boolean atGun(Entity entity) {
        int i = getPassengers().indexOf(entity);
        return i >= 1 && i <= design().gunners.size() && !cannonMissing(i - 1);
    }

    /** -1..1: how hard the wheel is over, for the helmsman's arms. */
    public float wheelTurn(float partial) {
        return turnSmooth;
    }

    /** Angle of the wheel in degrees. */
    public float wheelAngle(float partial) {
        // the Lord's wheel is put over and held (30 degrees), his hands on it, rather than spun
        if (cls.isLords()) return Mth.clamp(turnSmooth, -1.0F, 1.0F) * 30.0F;
        return Mth.lerp(partial, wheelAngleO, wheelAngle);
    }

    // ------------------------------------------------------------------ geometry

    /** Local (design) coordinates -> world position. */
    public Vec3 toWorld(Vec3 local) {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double c = Mth.cos(yaw), s = Mth.sin(yaw);
        return new Vec3(getX() + local.x * c - local.z * s, getY() + local.y, getZ() + local.x * s + local.z * c);
    }

    /** World position -> local frame (x: port +, z: bow +). */
    public Vec3 toLocalFrame(Vec3 world) {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double c = Mth.cos(yaw), s = Mth.sin(yaw);
        double dx = world.x - getX(), dz = world.z - getZ();
        return new Vec3(dx * c + dz * s, world.y - getY(), -dx * s + dz * c);
    }

    /** True if a world position lies inside the hull or just above the decks. */
    public boolean contains(Vec3 point) {
        Vec3 local = toLocalFrame(point);
        ShipDesign d = design();
        return Math.abs(local.x) <= d.halfBeam + 1.2 && local.z >= d.minZ - 1.5 && local.z <= d.maxZ + 2.0
                && local.y >= -d.draft - 1.0 && local.y <= d.deck - d.draft + 7.0;
    }

    private static Vec3 forward(float yawDeg) {
        float yaw = yawDeg * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    private static float headingTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private boolean isOpenWater(double x, double z) {
        int sea = level().getSeaLevel();
        BlockPos top = BlockPos.containing(x, sea - 1, z);
        if (!level().hasChunkAt(top)) return false;
        int depth = design().draft + 1;
        for (int d = 0; d < depth; d++) {
            if (!level().getFluidState(top.below(d)).is(FluidTags.WATER)) return false;
        }
        return level().getBlockState(top.above()).getCollisionShape(level(), top.above()).isEmpty();
    }

    private boolean pathClear(float heading, double distance) {
        Vec3 fwd = forward(heading);
        double half = cls.length / 2.0;
        double side = cls.beam / 2.0;
        for (double d = half; d <= half + distance; d += 2.0) {
            double cx = getX() + fwd.x * d, cz = getZ() + fwd.z * d;
            if (!isOpenWater(cx, cz) || !isOpenWater(cx - fwd.z * side, cz + fwd.x * side) || !isOpenWater(cx + fwd.z * side, cz - fwd.x * side)) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        if (entityData.get(HIT_TIME) > 0) entityData.set(HIT_TIME, entityData.get(HIT_TIME) - 1);
        if (sinkingTicks() > 0) {
            tickSinking();
            return;
        }
        if (entityData.get(ARRIVAL) > 0) {
            tickArrival();
            return;
        }
        if (tickCount % 20 == 7) welcomeAboard();
        if (anchorCooldown > 0) anchorCooldown--;
        if (phase == Phase.ANCHORED) {
            tickAnchored();
            return;
        }
        if (captain != null) {
            tickOwned();
            return;
        }
        if (++retargetTicks >= 20) {
            retargetTicks = 0;
            think();
            tickFire();
            if (!isRemoved() && sinkingTicks() == 0) tickDespawn();
            if (isRemoved() || sinkingTicks() > 0) return;
        }
        if (phase == Phase.SAILING && ++triggerCheck % 2 == 0) checkBoarding();
        if (phase == Phase.ANCHORING) tickAnchoring();
        else steer();
        catchForeignShots();
        fireVolley();
        modeTicks++;
        age++;
    }

    /** Whoever stands on (or rides) a ship of the Navy, of the pirates or of a merchant has been aboard. */
    private void welcomeAboard() {
        for (Player p : level().players()) {
            if (p instanceof ServerPlayer sp && !p.isSpectator() && p.isAlive() && (p.getRootVehicle() == this || contains(p.position()))) {
                Grudge.award(sp, "aboard");
            }
        }
    }

    private void clientTick() {
        wheelAngleO = wheelAngle;
        if (cls.isLords() && sinkingTicks() == 0) lordsAura();
        if (isAnchored()) {
            // where the server set her down (her blocks are laid from there): taken at once
            if (lerpSteps > 0) {
                setPos(lerpX, lerpY, lerpZ);
                setYRot((float) lerpYRot);
                yRotO = getYRot();
                xo = lerpX;
                zo = lerpZ;
            }
            lerpSteps = 0;
            turnSmooth *= 0.8F;
            return;
        }
        float before = getYRot();
        if (lerpSteps > 0) {
            double nx = getX() + (lerpX - getX()) / lerpSteps;
            double ny = getY() + (lerpY - getY()) / lerpSteps;
            double nz = getZ() + (lerpZ - getZ()) / lerpSteps;
            float yr = (float) Mth.wrapDegrees(lerpYRot - getYRot());
            setYRot(getYRot() + yr / lerpSteps);
            lerpSteps--;
            setPos(nx, ny, nz);
        }
        float turn = Mth.wrapDegrees(getYRot() - before);
        turnSmooth += (Mth.clamp(turn / Math.max(0.1F, cls.turnRate), -1.0F, 1.0F) - turnSmooth) * 0.15F;
        wheelAngle += turn * 14.0F;
        int sink = sinkingTicks();
        if (sink > 0 && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.BUBBLE_COLUMN_UP, getX() + random.nextGaussian() * 2, getY() + 0.5, getZ() + random.nextGaussian() * 2, 0, 0.1, 0);
        }
        int fire = fireLevel();
        if (fire > 0 && sink == 0) {
            List<BlockPos> spots = design().fire;
            int n = Math.min(spots.size(), 1 + fire * spots.size() / 160);
            for (int i = 0; i < n; i++) {
                if (random.nextInt(3) != 0) continue;
                BlockPos c = spots.get((i * 7) % spots.size());
                Vec3 w = toWorld(design().local(c));
                level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, w.x + random.nextGaussian() * 0.3, w.y + 0.2, w.z + random.nextGaussian() * 0.3, 0, 0.03, 0);
                level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, w.x, w.y + 1.0, w.z, random.nextGaussian() * 0.01, 0.07, random.nextGaussian() * 0.01);
            }
        }
    }

    private static final net.minecraft.core.particles.DustParticleOptions LORD_DUST =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.28F, 0.86F, 0.8F), 1.8F);

    /** The flagship gives off the Lord's sea-green aura: motes rising from her hull, a glow and pale blue flames
     *  along her waterline (the ghostly water round her is drawn by ShipRenderer). */
    private void lordsAura() {
        ShipDesign d = design();
        List<BlockPos> line = d.waterline();
        if (line.isEmpty()) return;
        for (int i = 0; i < 2; i++) {
            BlockPos c = line.get(random.nextInt(line.size()));
            Vec3 w = toWorld(d.local(c));
            level().addParticle(ParticleTypes.GLOW, true, w.x + random.nextGaussian() * 0.6, w.y + 0.3, w.z + random.nextGaussian() * 0.6,
                    0.0, 0.04 + random.nextDouble() * 0.04, 0.0);
        }
        if (random.nextInt(3) == 0) {
            BlockPos c = line.get(random.nextInt(line.size()));
            Vec3 w = toWorld(d.local(c));
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, w.x, w.y + 0.2, w.z, 0.0, 0.02, 0.0);
        }
        for (int i = 0; i < 3; i++) {
            int k = random.nextInt(d.positions.length);
            if (d.masks[k] == 0) continue;
            Vec3 w = toWorld(d.local(d.positions[k]));
            level().addParticle(LORD_DUST, true, w.x + random.nextGaussian() * 0.5, w.y + 0.5, w.z + random.nextGaussian() * 0.5, 0.0, 0.03, 0.0);
        }
    }

    /** Re-evaluate targets and behaviour once a second. */
    private void think() {
        ServerLevel level = (ServerLevel) level();
        if (getPassengers().isEmpty() && mode != Mode.RAID_WAIT) {
            // Nobody left aboard: the ship drifts, then can be taken.
            abandonedTicks += 20;
            target = null;
            if (abandonedTicks >= 100 && phase == Phase.SAILING) {
                abandoned = true;
                if (raid) sink();
                else startAnchoring();
            }
            return;
        }
        abandonedTicks = 0;
        huntWatch(level);
        Player hunted = huntPlayer != null ? level.getPlayerByUUID(huntPlayer) : null;
        if (hunted != null && (!hunted.isAlive() || hunted.isSpectator() || hunted.distanceToSqr(this) > 220 * 220)) hunted = null;

        switch (cls.faction) {
            case PIRATE -> target = findPirateTarget(level, hunted);
            case NAVY -> target = findNavyTarget(level);
            case MERCHANT -> target = findThreat(level);
        }
        if (phase != Phase.SAILING) return;
        if (mode == Mode.RAID_WAIT) {
            if (modeTicks > PiratesConfig.RAID_DURATION.get() * 20 + 1200 || allCrewBack()) {
                mode = Mode.LEAVE;
                modeTicks = 0;
            }
            return;
        }
        if (mode == Mode.LEAVE) return;
        recover();
        if (cls.faction == Faction.MERCHANT) {
            mode = target != null ? Mode.FLEE : Mode.WANDER;
            return;
        }
        if (siegeBreach != null && !landed) {
            mode = Mode.RAID_APPROACH;
        } else if (raid && hunted != null) {
            mode = Mode.RAID_APPROACH;
        } else {
            mode = target != null ? Mode.HUNT : Mode.WANDER;
        }
    }

    /** A player close enough to board (pirates), to be boarded, or to come alongside peacefully (Navy, merchants). */
    private boolean wantsToAnchor(ServerLevel level) {
        double reach = cls.length / 2.0 + 10.0;
        for (Player p : level.players()) {
            if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(this) > reach * reach) continue;
            if (cls.isPirate() || provokedBy.contains(p.getUUID())) {
                if (!p.isCreative()) return true;
            } else if (!(target instanceof ShipEntity)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private Entity findPirateTarget(ServerLevel level, @Nullable Player hunted) {
        if (hunted != null) return hunted.getRootVehicle();
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Player p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this);
            double range = provokedBy.contains(p.getUUID()) ? 80 : Grudge.has(p) ? 60 : 24;
            if (d < range * range && d < bestDist) {
                bestDist = d;
                best = p.getRootVehicle();
            }
        }
        if (best != null) return best;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(60), s -> s != this && (!s.cls.isPirate() || s.isOwned()) && s.sinkingTicks() == 0)) {
            double d = ship.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = ship;
            }
        }
        if (best != null) return best;
        // passing a Navy fort: she trades shots with the sailors on its walls
        for (dev.thievestides.entity.NavyEntity n : level.getEntitiesOfClass(dev.thievestides.entity.NavyEntity.class, getBoundingBox().inflate(48, 24, 48),
                n -> n.isAlive() && !n.isPassenger() && n.getTags().contains(dev.thievestides.fort.Forts.GUARD_TAG))) {
            double d = n.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = n;
            }
        }
        return best;
    }

    @Nullable
    private Entity findNavyTarget(ServerLevel level) {
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(76), s -> s.cls.isPirate() && !s.isOwned() && s.sinkingTicks() == 0)) {
            double d = ship.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = ship;
            }
        }
        if (best != null) return best;
        // the watchtowers of Tortuga, whose gunners fire on the Navy
        for (dev.thievestides.entity.PirateEntity w : level.getEntitiesOfClass(dev.thievestides.entity.PirateEntity.class, getBoundingBox().inflate(70, 40, 70),
                p -> p.isAlive() && p.getTags().contains(dev.thievestides.Tortuga.WATCH))) {
            double d = w.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = w;
            }
        }
        if (best != null) return best;
        for (UUID id : provokedBy) {
            Player p = level.getPlayerByUUID(id);
            if (p != null && p.isAlive() && !p.isCreative() && p.distanceToSqr(this) < 76 * 76) return p.getRootVehicle();
        }
        return null;
    }

    @Nullable
    private Entity findThreat(ServerLevel level) {
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(50), s -> s.cls.isPirate() && !s.isOwned() && s.sinkingTicks() == 0)) {
            return ship;
        }
        for (UUID id : provokedBy) {
            Player p = level.getPlayerByUUID(id);
            if (p != null && p.distanceToSqr(this) < 44 * 44) return p.getRootVehicle();
        }
        return null;
    }

    /** Pick a heading, avoid land, turn and move. */
    private void steer() {
        Vec3 pos = position();
        float desired = getYRot();
        double wanted = cls.speed;

        switch (mode) {
            case WANDER -> {
                if (destination == null || pos.distanceToSqr(destination) < 20 * 20 || modeTicks % 1200 == 0) {
                    float h = getYRot() + (random.nextFloat() - 0.5F) * 140.0F;
                    destination = pos.add(forward(h).scale(120 + random.nextInt(120)));
                }
                desired = headingTo(pos, destination);
                wanted *= 0.7;
            }
            case HUNT -> {
                if (target == null || !target.isAlive()) {
                    mode = Mode.WANDER;
                    break;
                }
                Vec3 tp = target.position();
                double dist = Math.sqrt(tp.distanceToSqr(pos));
                float bearing = headingTo(pos, tp);
                if (dist > 36) {
                    desired = bearing;
                } else {
                    // Present the broadside: sail across the target, on the side closest to our heading.
                    float a = bearing + 90.0F, b = bearing - 90.0F;
                    boolean useA = Math.abs(Mth.wrapDegrees(a - getYRot())) < Math.abs(Mth.wrapDegrees(b - getYRot()));
                    desired = useA ? a : b;
                    if (dist > 22) desired += useA ? -25.0F : 25.0F;   // close in slowly
                    wanted *= 0.75;
                    tryBroadside(target);
                }
            }
            case FLEE -> {
                if (target == null) {
                    mode = Mode.WANDER;
                    break;
                }
                desired = headingTo(target.position(), pos);
                wanted *= 1.15;
            }
            case RAID_APPROACH -> {
                if (siegeBreach != null) {
                    ServerLevel sl = (ServerLevel) level();
                    Vec3 br = Vec3.atCenterOf(siegeBreach);
                    double dist = Math.sqrt(br.distanceToSqr(pos.x, br.y, pos.z));
                    float bearing = headingTo(pos, br);
                    siegeTicks++;
                    if (siegeLanding) {
                        // runs in at the breach, all sails out
                        desired = bearing;
                        if (dist < cls.length / 2.0 + 7 || (dist < 45 && !pathClear(desired, 5)) || siegeTicks > siegeMax + 1200) {
                            boardFort();
                            wanted = 0;
                        }
                        break;
                    }
                    if (dist > 44) {
                        desired = bearing;
                        break;
                    }
                    if (breachAir < 0) breachAir = breachAir(sl);
                    // her broadside to the fort, crossing slowly in front of it
                    float a = bearing + 90.0F, b = bearing - 90.0F;
                    boolean useA = Math.abs(Mth.wrapDegrees(a - getYRot())) < Math.abs(Mth.wrapDegrees(b - getYRot()));
                    desired = useA ? a : b;
                    if (dist > 36) desired += useA ? -20.0F : 20.0F;
                    else if (dist < 26) desired += useA ? 20.0F : -20.0F;
                    wanted *= 0.35;
                    if (siegeTicks % 50 == 0) siegeVolley();
                    boolean breach = breachAir(sl) >= breachAir + 6;
                    if (siegeTicks > siegeMin && (breach || gunsSilenced(sl) || siegeTicks > siegeMax)) {
                        siegeLanding = true;
                        sl.playSound(null, blockPosition(), ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 3.0F, 0.8F);
                    }
                    break;
                }
                Player hunted = huntPlayer != null ? level().getPlayerByUUID(huntPlayer) : null;
                if (hunted == null) {
                    mode = Mode.LEAVE;
                    break;
                }
                Vec3 tp = hunted.position();
                desired = headingTo(pos, tp);
                double dist = Math.sqrt(tp.distanceToSqr(pos));
                if (bombardShots > 0 && dist < 85 && modeTicks < 20 * 150) {
                    // the bombardment: she heaves to off the coast and fires on the place before the party lands
                    wanted = 0;
                    if (modeTicks % 40 == 0) bombard(hunted);
                    break;
                }
                if (dist < 70) tryBroadside(hunted);
                if (dist < 28 || (dist < 90 && !pathClear(desired, 6)) || modeTicks > 20 * 90) {
                    unloadRaiders(hunted);
                    wanted = 0;
                }
            }
            case RAID_WAIT -> {
                wanted = 0;
                if (target != null && target.isAlive() && target.distanceToSqr(this) < 70 * 70) tryBroadside(target);
            }
            case LEAVE -> {
                Player near = level().getNearestPlayer(this, 400);
                desired = near != null ? headingTo(near.position(), pos) : getYRot();
            }
        }

        // Obstacle avoidance.
        if (avoidTicks > 0) {
            avoidTicks--;
            desired = avoidHeading;
        } else if (wanted > 0 && !pathClear(desired, 4 + cls.length * 0.5)) {
            float[] tries = {35, -35, 70, -70, 110, -110, 150, -150, 180};
            for (float t : tries) {
                if (pathClear(desired + t, 6 + cls.length * 0.5)) {
                    avoidHeading = desired + t;
                    avoidTicks = 40;
                    desired = avoidHeading;
                    break;
                }
            }
            if (avoidTicks == 0) wanted = 0; // boxed in: drift
        }

        float diff = Mth.wrapDegrees(desired - getYRot());
        setYRot(Mth.wrapDegrees(getYRot() + Mth.clamp(diff, -cls.turnRate, cls.turnRate)));
        double goal = wanted * Wind.factor(level(), getYRot()) * (1.0 - fireLevel() / 250.0) * (entityData.get(MASTS_DOWN) != 0 ? 0.55 : 1.0);
        speed += Mth.clamp(goal - speed, -0.006, 0.004);
        advance();
    }

    private void advance() {
        if (speed < 0.001) speed = 0;
        Vec3 f = forward(getYRot());
        double nx = getX() + f.x * speed, nz = getZ() + f.z * speed;
        if (speed > 0 && !isOpenWater(nx + f.x * cls.length * 0.5, nz + f.z * cls.length * 0.5)) {
            speed = 0;
            return;
        }
        setPos(nx, level().getSeaLevel(), nz);
        setDeltaMovement(f.scale(speed));
    }

    // ------------------------------------------------------------------ anchoring: entity <-> real blocks

    private void startAnchoring() {
        phase = Phase.ANCHORING;
        anchorTicks = 0;
        volley.clear();
    }

    /** Tests: weigh anchor now. */
    public void weighNow() {
        if (phase == Phase.ANCHORED) weigh(false);
    }

    /** Tests: the cells of her design that are containers, as they stand in the world now. */
    public List<BlockEntity> containersNow() {
        List<BlockEntity> out = new ArrayList<>();
        if (anchorOrigin == null) return out;
        for (ShipDesign.Chest c : design().chests) {
            BlockEntity be = level().getBlockEntity(world(c.pos()));
            if (be != null) out.add(be);
        }
        return out;
    }

    /** Tests: the first cell in the way of her anchoring here, or "free". */
    public String whyNotAnchored() {
        ShipDesign d = design();
        anchorOrigin = BlockPos.containing(getX(), level().getSeaLevel() - d.draft, getZ());
        anchorRot = ShipDesign.rotation(getYRot());
        for (BlockPos c : d.positions) if (!free(world(c))) return "blocked at " + world(c) + " by " + level().getBlockState(world(c)) + " loaded " + level().hasChunkAt(world(c));
        for (BlockPos c : d.clear) if (!free(world(c))) return "hold blocked at " + world(c);
        return "free, phase " + phase;
    }

    public int prisonersAboard() {
        int n = 0;
        if (level() instanceof ServerLevel sl) for (UUID id : prisonerIds) {
            Entity e = sl.getEntity(id);
            if (e != null && e.isAlive()) n++;
        }
        return n;
    }

    /** Asks the ship to drop anchor as soon as she can (command). */
    public boolean forceAnchor() {
        if (phase != Phase.SAILING || sinkingTicks() > 0) return false;
        raid = false;
        anchorCooldown = 0;
        startAnchoring();
        return true;
    }

    private void tickAnchoring() {
        anchorTicks++;
        float goal = Math.round(getYRot() / 90.0F) * 90.0F;
        float diff = Mth.wrapDegrees(goal - getYRot());
        setYRot(Mth.wrapDegrees(getYRot() + Mth.clamp(diff, -cls.turnRate * 1.5F, cls.turnRate * 1.5F)));
        speed = Math.max(0.0, speed - 0.008);
        advance();
        if (Math.abs(diff) < 0.6F && speed <= 0.001) {
            setYRot(goal);
            setPos(Mth.floor(getX()) + 0.5, level().getSeaLevel(), Mth.floor(getZ()) + 0.5);
            if (canAssemble()) assemble();
            else failAnchor();
        } else if (anchorTicks > 300) {
            failAnchor();
        }
    }

    private void failAnchor() {
        phase = Phase.SAILING;
        anchorCooldown = 300;
        if (abandoned) sink();
    }

    private BlockPos world(BlockPos cell) {
        return anchorOrigin.offset(cell.rotate(anchorRot));
    }

    private boolean canAssemble() {
        ShipDesign d = design();
        anchorOrigin = BlockPos.containing(getX(), level().getSeaLevel() - d.draft, getZ());
        anchorRot = ShipDesign.rotation(getYRot());
        for (BlockPos c : d.positions) if (!free(world(c))) return false;
        for (BlockPos c : d.clear) if (!free(world(c))) return false;
        return true;
    }

    private boolean free(BlockPos p) {
        if (!level().hasChunkAt(p)) return false;
        BlockState s = level().getBlockState(p);
        return s.isAir() || s.canBeReplaced() || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT)
                || (s.getFluidState().is(FluidTags.WATER) && s.getCollisionShape(level(), p).isEmpty());
    }

    private void assemble() {
        ServerLevel level = (ServerLevel) level();
        ShipDesign d = design();
        long[] put = new long[d.clear.size() + d.positions.length];
        int n = 0;
        for (BlockPos c : d.clear) {
            BlockPos w = world(c);
            level.setBlock(w, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
            put[n++] = w.asLong();
        }
        for (int i = 0; i < d.positions.length; i++) {
            if (skipped(i)) continue;
            BlockPos w = world(d.positions[i]);
            level.setBlock(w, blocks()[i].rotate(anchorRot), PLACE_FLAGS);
            put[n++] = w.asLong();
        }
        placed = java.util.Arrays.copyOf(put, n);
        placedLayout = d.layout;
        register(true);
        // Loot only the first time: the same ship cannot be emptied twice. The bigger the ship, the richer, and the more
        // of her chests and barrels hold something (the others are empty: no sloop full of the same ores).
        int tier = lootTier();
        Map<String, Integer> filled = new java.util.HashMap<>();
        boolean firstLoot = !lootPlaced;
        for (ShipDesign.Chest chest : d.chests) {
            if (lootPlaced || chest.type().isEmpty()) continue;
            if (chest.type().startsWith("lord_")) {
                // the Lord's ship: every container filled, the deeper the richer, his office his own
                if (level.getBlockEntity(world(chest.pos())) instanceof RandomizableContainerBlockEntity box) {
                    if (chest.type().equals("lord_office")) LordLoot.fillOffice(box, random);
                    else box.setLootTable(ThievesTides.id("chests/lord/" + chest.type().substring(5)), random.nextLong());
                }
                continue;
            }
            int count = filled.merge(chest.type(), 1, Integer::sum);
            if (count > LOOT_CAP[tier] * (chest.type().equals("cargo") ? 3 : 1)) continue;   // a merchantman is all cargo
            if (level.getBlockEntity(world(chest.pos())) instanceof RandomizableContainerBlockEntity box) {
                // Pirate ships carry their plunder: their treasure chests are a hoard.
                String table = cls.isPirate() && chest.type().equals("treasure") ? "pirate_hoard" : "ship_" + chest.type();
                box.setLootTable(ThievesTides.id("chests/" + LOOT_TIERS[tier] + "/" + table), random.nextLong());
            }
        }
        lootPlaced = true;
        if (cls.isLords() && captain == null && !cargo.isEmpty()) {
            for (Map.Entry<Integer, CompoundTag> e : cargo.entrySet()) {
                int i = e.getKey();
                if (i < 0 || i >= d.positions.length || skipped(i)) continue;
                BlockEntity be = level.getBlockEntity(world(d.positions[i]));
                if (be == null) continue;
                be.load(e.getValue());
                be.setChanged();
            }
            cargo.clear();
        }
        for (ShipDesign.Data data : firstLoot ? d.blockData : List.<ShipDesign.Data>of()) {
            BlockEntity be = level.getBlockEntity(world(data.pos()));
            if (be == null) continue;
            try {
                be.load(data.tag().copy());
                be.setChanged();
            } catch (RuntimeException e) {
                // another mod's block entity that will not take it: left as it is
            }
        }
        PirateCannonBlockEntity.Crew gunCrew = captain != null ? PirateCannonBlockEntity.Crew.PLAYER : switch (cls.faction) {
            case PIRATE -> PirateCannonBlockEntity.Crew.PIRATE;
            case NAVY -> PirateCannonBlockEntity.Crew.NAVY;
            case MERCHANT -> PirateCannonBlockEntity.Crew.MERCHANT;
        };
        for (ShipDesign.Cannon cannon : d.cannons) {
            if (level.getBlockEntity(world(cannon.pos())) instanceof PirateCannonBlockEntity be) be.setCrew(gunCrew);
        }
        boolean caged = placePrisoners(level);
        int fires = fireLevel() * d.fire.size() / 200;
        for (int i = 0; i < fires; i++) {
            BlockPos p = world(d.fire.get((i * 7) % d.fire.size()));
            if (level.getBlockState(p).isAir()) level.setBlock(p, BaseFireBlock.getState(level, p), 3);
        }
        setFire(0);

        // The crew goes to its stations on the real decks.
        BlockPos centre = world(new BlockPos(0, d.deck + 1, 0));
        crewIds.clear();
        List<Entity> crew = new ArrayList<>(getPassengers());
        int stall = 0;
        for (int i = 0; i < crew.size(); i++) {
            Entity e = crew.get(i);
            BlockPos seat = berth(d, i);
            if (e instanceof MerchantEntity && stall < d.stalls.size()) seat = d.stalls.get(stall++);
            BlockPos w = world(seat);
            e.stopRiding();
            e.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, getYRot(), 0.0F);
            e.setDeltaMovement(Vec3.ZERO);
            crewIds.add(e.getUUID());
            e.addTag(CREW_TAG);
            if (e instanceof PathfinderMob mob) mob.restrictTo(centre, cls.length / 2 + 4);
        }
        entityData.set(ANCHORED, true);
        phase = Phase.ANCHORED;
        anchoredTicks = 0;
        awayTicks = 0;
        battleTicks = 0;
        speed = 0;
        setDeltaMovement(Vec3.ZERO);
        level.playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 3.0F, 0.5F);
        level.playSound(null, blockPosition(), ThievesTides.SHIP_BELL.get(), SoundSource.NEUTRAL, 3.0F, 1.0F);
        if (captain != null) return;      // her captain's own ship: no crew, nothing to announce
        if (abandoned || crew.isEmpty()) {
            captured();
            return;
        }
        boolean hostile = cls.isPirate();
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(this) > 72 * 72) continue;
            boolean foe = hostile || provokedBy.contains(p.getUUID());
            p.sendSystemMessage(Component.translatable(foe ? "message.thieves_tides.boarding" : "message.thieves_tides.anchored", shipName())
                    .withStyle(foe ? ChatFormatting.RED : ChatFormatting.AQUA));
            if (caged && p.distanceToSqr(this) < 40 * 40) p.sendSystemMessage(Component.translatable("message.thieves_tides.prisoners").withStyle(ChatFormatting.GOLD));
        }
    }

    private static final String[] LOOT_TIERS = {"small", "medium", "large", "huge"};
    /** Containers of each kind that hold loot, per tier (treasure, supplies, ammo, food, cargo alike). */
    private static final int[] LOOT_CAP = {1, 2, 3, 4};

    private int lootTier() {
        return cls.length <= 20 ? 0 : cls.length <= 31 ? 1 : cls.length <= 40 ? 2 : 3;
    }

    /** Takes the blocks back. @return how many of them were burning. */
    private int disassemble() {
        if (anchorOrigin == null) return 0;
        ServerLevel level = (ServerLevel) level();
        ShipDesign d = design();
        int sea = level.getSeaLevel();
        int fires = 0;
        List<BlockPos> cells = new ArrayList<>(d.positions.length + d.clear.size());
        if (placed.length > 0) {
            for (long l : placed) cells.add(BlockPos.of(l));     // exactly what was put down, whatever the layout now
        } else {
            for (BlockPos c : d.positions) cells.add(world(c));
            for (BlockPos c : d.clear) cells.add(world(c));
        }
        placed = new long[0];
        for (BlockPos p : cells) {
            if (!level.hasChunkAt(p)) continue;
            BlockEntity be = level.getBlockEntity(p);
            if (be != null) {
                // emptied and taken away first: removing the block must never spill what it held (no duplicates)
                Clearable.tryClear(be);
                level.removeBlockEntity(p);
            }
            if (level.getBlockState(p).is(Blocks.FIRE)) fires++;
            level.setBlock(p, p.getY() < sea ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
        }
        // whatever another mod's container still spilled while her blocks went away (their contents travel in her
        // cargo or were the NPC ship's loot): gone, so nothing can be picked up twice
        for (net.minecraft.world.entity.item.ItemEntity drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                getBoundingBox().inflate(cls.length * 0.6 + 4.0, 24.0, cls.length * 0.6 + 4.0), e -> e.tickCount <= 1)) {
            drop.discard();
        }
        for (BlockPos c : d.positions) {
            BlockPos above = world(c).above();
            if (level.hasChunkAt(above) && level.getBlockState(above).is(Blocks.FIRE)) {
                fires++;
                level.setBlock(above, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
            }
        }
        entityData.set(ANCHORED, false);
        register(false);
        return fires;
    }

    private void tickAnchored() {
        anchoredTicks++;
        if (anchoredTicks % 40 == 1) pumpBilge();
        if (rebuild && anchorOrigin != null) {
            // anchored with an older layout of this ship (the mod was updated): take the old blocks away, build the new one
            rebuild = false;
            disassemble();
            lootPlaced = false;     // the old chests were emptied with the old blocks
            assemble();
            entityData.set(ANCHORED, true);
        }
        if (anchoredTicks % 20 != 0 || captain != null) return;
        ServerLevel level = (ServerLevel) level();
        int alive = 0;
        for (UUID id : crewIds) {
            Entity e = level.getEntity(id);
            if (e != null && e.isAlive() && e.distanceToSqr(this) < 72 * 72) alive++;
        }
        if (alive == 0) {
            captured();
            return;
        }
        boolean aboard = false;
        for (Player p : level.players()) {
            if (!p.isSpectator() && contains(p.position())) {
                aboard = true;
                if (cls.isLords() && p instanceof ServerPlayer sp) Grudge.award(sp, "lord_flagship");
            }
        }
        for (Mob m : strays(level)) {
            // a sailor of her side who climbed aboard is one of her crew from now on
            if (!contains(m.position()) || m.isInWater()) continue;
            crewIds.add(m.getUUID());
            m.addTag(CREW_TAG);
            if (m instanceof PathfinderMob pm) pm.restrictTo(world(new BlockPos(0, design().deck + 1, 0)), cls.length / 2 + 4);
        }
        boolean battle = battleStations(level);
        // 10 seconds after the last player went ashore (or back to his own boat), the most dangerous of the crew walks
        // back to the wheel, then she sails.
        if (aboard) {
            awayTicks = 0;
        } else if (battle && battleTicks < 1200) {
            battleTicks += 20;
            awayTicks = 0;
        } else {
            awayTicks += 20;
        }
        if (awayTicks < 200) {
            recall = -1;
            helmWatch(level);
        } else if (backAtTheWheel(level)) {
            weigh(false);
        }
    }

    /**
     * Sailors of her side on her decks or on her ladders who are not her crew (yet): pirates for a pirate ship, Navy
     * sailors (not prisoners) for a Navy ship. Never another ship's crew, nor traders.
     */
    private List<Mob> strays(ServerLevel level) {
        List<Mob> out = new ArrayList<>();
        if (anchorOrigin == null || cls.faction == Faction.MERCHANT || captain != null) return out;
        double r = cls.length / 2.0 + 6.0;
        AABB box = new AABB(getX() - r, getY() - design().draft - 2, getZ() - r, getX() + r, getY() + design().top + 2, getZ() + r);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, e -> e.isAlive() && !e.isPassenger())) {
            if (crewIds.contains(m.getUUID()) || prisonerIds.contains(m.getUUID())) continue;
            boolean ours = cls.isPirate() ? m instanceof PirateEntity && !(m instanceof dev.thievestides.entity.TortugaTraderEntity)
                    && !(m instanceof dev.thievestides.entity.CopixEntity) && !((PirateEntity) m).isEmissary()
                    || m instanceof dev.thievestides.entity.SeaLordEntity
                    : m instanceof dev.thievestides.entity.NavyEntity n && !n.prisoner();
            if (!ours) continue;
            ShipEntity other = anchoredShipOf(m);
            if (other != null && other != this) continue;
            Vec3 g = nearestGangway(m.position());
            if (contains(m.position()) && !m.isInWater() || g != null && g.distanceToSqr(m.position()) < 5.0 * 5.0) out.add(m);
        }
        return out;
    }

    /** No water inside the hull at anchor (whatever let it in: rain on an open hatch, a splash, a mod...). */
    private void pumpBilge() {
        if (anchorOrigin == null) return;
        Level level = level();
        for (BlockPos c : design().dry) {
            BlockPos p = world(c);
            BlockState s = level.getBlockState(p);
            if (!s.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) continue;
            if (s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            } else if (s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
                level.setBlock(p, s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false), Block.UPDATE_ALL);
            }
        }
    }

    /** The most dangerous of the crew still standing: he holds the wheel (his successor when he falls). */
    @Nullable
    private Mob helmsman(ServerLevel level) {
        Mob helm = null;
        for (UUID id : crewIds) {
            if (level.getEntity(id) instanceof Mob m && m.isAlive() && m.distanceToSqr(this) < 64 * 64 && (helm == null || rank(m) > rank(helm))) helm = m;
        }
        return helm;
    }

    /** At anchor the helmsman fights like the others, and goes back to the wheel each time he has nobody left to fight. */
    private void helmWatch(ServerLevel level) {
        ShipDesign d = design();
        Mob helm = helmsman(level);
        if (helm == null || d.helm == null || anchorOrigin == null || helm.getTarget() != null) return;
        if (helm instanceof dev.thievestides.entity.SeaLordEntity) return;     // he walks his own deck (DeckGoal)
        BlockPos at = world(d.helm);
        if (!helm.blockPosition().closerThan(at, 1.5) && helm.getNavigation().isDone()) {
            helm.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1.0);
        }
    }

    private boolean hostileShip(ShipEntity s) {
        // pirates against every other ship, the Navy against pirates only
        return s != this && s.sinkingTicks() == 0 && (cls.isPirate() ? !s.cls.isPirate() || s.isOwned()
                : cls.faction == Faction.NAVY && s.cls.isPirate() && !s.isOwned());
    }

    /**
     * At anchor with an enemy ship in cannon range: the crew does not jump into the sea after her, it mans the guns on
     * the side facing her (the guns fire by themselves once a sailor stands behind them). True while it lasts.
     */
    private boolean battleStations(ServerLevel level) {
        ShipDesign d = design();
        if (d.cannons.isEmpty() || anchorOrigin == null || cls.faction == Faction.MERCHANT || captain != null) return false;
        ShipEntity foe = null;
        double best = 60 * 60;
        for (ShipEntity s : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(60), this::hostileShip)) {
            double dd = s.distanceToSqr(this);
            if (dd < best) {
                best = dd;
                foe = s;
            }
        }
        if (foe == null) return false;
        Vec3 centre = Vec3.atCenterOf(world(new BlockPos(0, d.deck + 1, 0)));
        Vec3 toFoe = foe.position().subtract(centre).multiply(1, 0, 1);
        List<Mob> hands = new ArrayList<>();
        for (UUID id : crewIds) {
            if (!(level.getEntity(id) instanceof Mob m) || !m.isAlive() || m instanceof MerchantEntity) continue;
            LivingEntity t = m.getTarget();
            if (t != null && contains(t.position()) && !t.isInWater()) continue;     // busy with a boarder on our decks
            if (t != null) m.setTarget(null);                                      // a foe out there: the guns will answer
            hands.add(m);
        }
        for (int k = 0; k < d.cannons.size() && !hands.isEmpty(); k++) {
            if (cannonMissing(k)) continue;
            BlockPos gun = world(d.cannons.get(k).pos());
            if (Vec3.atCenterOf(gun).subtract(centre).multiply(1, 0, 1).dot(toFoe) <= 0) continue;   // other broadside
            BlockPos post = gunnerPost(d, k);
            Mob best2 = null;
            for (Mob m : hands) if (best2 == null || m.distanceToSqr(Vec3.atCenterOf(post)) < best2.distanceToSqr(Vec3.atCenterOf(post))) best2 = m;
            hands.remove(best2);
            if (!best2.blockPosition().closerThan(post, 1.5)) best2.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1.15);
            else best2.getLookControl().setLookAt(foe);
        }
        return true;
    }

    /** Where the gunner of cannon k stands (behind the breech). */
    private BlockPos gunnerPost(ShipDesign d, int k) {
        return world(gunnerPost(d, k, false));
    }

    /** Local cell where the gunner of cannon k stands (behind the breech). */
    private static BlockPos gunnerPost(ShipDesign d, int k, boolean unused) {
        BlockPos c = d.cannons.get(k).pos();
        BlockPos post = null;
        for (BlockPos g : d.gunners) if (post == null || g.distSqr(c) < post.distSqr(c)) post = g;
        return post == null ? c : post;
    }

    private int recall = -1;

    /** The helmsman walks back to the wheel (at most 40 s, then he is assumed there). */
    private boolean backAtTheWheel(ServerLevel level) {
        recall++;
        Mob helm = helmsman(level);
        ShipDesign d = design();
        if (helm == null || d.helm == null || anchorOrigin == null) return true;
        BlockPos at = world(d.helm);
        if (helm.blockPosition().closerThan(at, 2.0) || recall >= 40) {
            crewIds.remove(helm.getUUID());
            crewIds.add(0, helm.getUUID());       // first back aboard: he takes the wheel
            return true;
        }
        if (helm.getTarget() == null) helm.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1.1);
        return false;
    }

    /** Anchor up: the blocks go, the crew still around comes back aboard and the ship sails again. */
    private void weigh(boolean leave) {
        ServerLevel level = (ServerLevel) level();
        collectPrisoners(level);
        if (cls.isLords() && anchorOrigin != null) {
            // what is left in her chests and barrels (and on the pedestal) sails with her, to be found next time
            ShipDesign d = design();
            cargo.clear();
            for (int i = 0; i < d.positions.length; i++) {
                if (skipped(i)) continue;
                BlockEntity be = level.getBlockEntity(world(d.positions[i]));
                if (be instanceof net.minecraft.world.Container) cargo.put(i, be.saveWithoutMetadata());
            }
        }
        List<Mob> aboardNow = strays(level);
        int fires = disassemble();
        phase = Phase.SAILING;
        anchorCooldown = 100;
        double gather = cls.isLords() ? 160.0 : 56.0;     // the Lord calls all his men back aboard, wherever they are
        for (UUID id : crewIds) {
            Entity e = level.getEntity(id);
            if (e == null || !e.isAlive() || e.distanceToSqr(this) > gather * gather) continue;
            if (e instanceof PathfinderMob mob) mob.clearRestriction();
            if (e instanceof PirateEntity pirate) pirate.clearHome();
            e.startRiding(this, true);
        }
        crewIds.clear();
        // and whoever of her side climbed aboard (or is still on her ladders) sails with her too
        for (Mob m : aboardNow) {
            if (!m.isAlive() || m.isPassenger()) continue;
            if (m instanceof PathfinderMob pm) pm.clearRestriction();
            if (m instanceof PirateEntity pirate) pirate.clearHome();
            m.startRiding(this, true);
        }
        if (fires > 0) setFire(Math.min(100, 10 + fires * 4));
        mode = leave ? Mode.LEAVE : Mode.WANDER;
        modeTicks = 0;
        level.playSound(null, blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 3.0F, 0.5F);
    }

    /** No crew left: the ship stays where she is, as blocks, for whoever took her. */
    private void captured() {
        ServerLevel level = (ServerLevel) level();
        Player hero = lastAttacker != null && lastAttacker.isAlive() ? lastAttacker : level.getNearestPlayer(this, 72);
        if (cls.isPirate() && hero instanceof ServerPlayer sp && !sp.isCreative()) {
            Grudge.add(sp, cls.grudgePoints);
            dev.thievestides.Standing.add(sp, cls.grudgePoints);
            Contracts.onShip(sp, cls);
            Grudge.award(sp, "capture_ship");
        }
        prisonerIds.clear();
        if (hero instanceof ServerPlayer sp && phase == Phase.ANCHORED && anchorOrigin != null) {
            // she is his now: she stays at anchor, guarded like any ship, and he can sail her from the wheel
            setCaptain(sp.getUUID());
            crewIds.clear();
            ShipDesign d = design();
            for (ShipDesign.Cannon cannon : d.cannons) {
                if (level.getBlockEntity(world(cannon.pos())) instanceof PirateCannonBlockEntity be) be.setCrew(PirateCannonBlockEntity.Crew.PLAYER);
            }
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.captured", shipName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.ship_yours").withStyle(ChatFormatting.YELLOW));
            if (cls.length > 40) Grudge.award(sp, "ship_of_the_line");
            if (cls.isLords()) Grudge.award(sp, "lord_captured");
            sp.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
            return;
        }
        register(false);
        if (hero instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.captured", shipName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            sp.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
        }
        discard();
    }

    /** Client and server: is this player her captain? */
    public boolean isCaptain(Player player) {
        return entityData.get(CAPTAIN_ID).map(player.getUUID()::equals).orElse(false);
    }

    /**
     * Her captain scuttles her (button in his inventory): she goes down and vanishes without a wreck, loot or anything
     * left on the water. What was in her holds goes down with her; turrets mounted on her decks go back to him.
     */
    public void scuttle(ServerPlayer player) {
        if (!player.getUUID().equals(captain) || sinkingTicks() > 0 || isRemoved()) return;
        ServerLevel level = (ServerLevel) level();
        // her deck turrets: given back to her captain
        List<BlockPos> turrets = new ArrayList<>();
        for (DeckGun g : deckGuns) if (g.live != null) turrets.add(g.live);
        deckGuns.clear();
        if (phase == Phase.ANCHORED && anchorOrigin != null) {
            ShipDesign d = design();
            for (int x = -d.halfBeam - 1; x <= d.halfBeam + 1; x++) {
                for (int y = 0; y <= d.top + 1; y++) {
                    for (int z = d.minZ - 1; z <= d.maxZ + 1; z++) {
                        BlockPos c = new BlockPos(x, y, z);
                        if (d.indexOf(c) >= 0) continue;
                        BlockPos w = world(c);
                        if (DeckGuns.carried(level.getBlockState(w))) turrets.add(w);
                    }
                }
            }
        }
        List<ItemStack> back = new ArrayList<>();
        for (BlockPos w : turrets) {
            BlockState st = level.getBlockState(w);
            if (!DeckGuns.carried(st)) continue;
            ItemStack item = new ItemStack(st.getBlock().asItem());
            DeckGuns.lift(level, w);
            if (!item.isEmpty()) back.add(item);
        }
        syncDeck();
        if (phase == Phase.ANCHORED && anchorOrigin != null) {
            // what her crew put on her decks (torches, chests, beds...) goes too: nothing floats where she was
            ShipDesign d = design();
            int sea = level.getSeaLevel();
            for (int x = -d.halfBeam; x <= d.halfBeam; x++) {
                for (int z = d.minZ; z <= d.maxZ; z++) {
                    int floor = Integer.MAX_VALUE;
                    for (int y = 0; y <= d.top; y++) if (d.indexOf(new BlockPos(x, y, z)) >= 0) { floor = y; break; }
                    if (floor == Integer.MAX_VALUE) continue;
                    for (int y = floor; y <= d.top + 2; y++) {
                        BlockPos c = new BlockPos(x, y, z);
                        if (d.indexOf(c) >= 0) continue;
                        BlockPos w = world(c);
                        BlockState st = level.getBlockState(w);
                        if (st.isAir() || st.is(Blocks.WATER)) continue;
                        BlockEntity be = level.getBlockEntity(w);
                        if (be != null) {
                            Clearable.tryClear(be);
                            level.removeBlockEntity(w);
                        }
                        level.setBlock(w, w.getY() < sea ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
                    }
                }
            }
            disassemble();
        }
        cargo.clear();
        for (ItemStack item : back) if (!player.getInventory().add(item)) player.drop(item, false);
        phase = Phase.SAILING;
        // sinking first: whoever leaves her helm now must not drop her anchor (that put her blocks back down)
        entityData.set(SINKING, 1);
        setCaptain(null);
        for (Entity e : new ArrayList<>(getPassengers())) e.stopRiding();
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 1.6F, 0.5F);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.scuttled", shipName()).withStyle(ChatFormatting.GRAY));
    }

    /** Server: the ship this captain may scuttle (the one he is aboard, else his nearest within 64 blocks). */
    @Nullable
    public static ShipEntity captainsShip(ServerPlayer player) {
        if (player.getVehicle() instanceof ShipEntity s && player.getUUID().equals(s.captain)) return s;
        ShipEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (ShipEntity s : player.level().getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(64), s -> player.getUUID().equals(s.captain) && s.sinkingTicks() == 0)) {
            double dd = s.contains(player.position()) ? -1 : s.distanceToSqr(player);
            if (dd < bestD) { bestD = dd; best = s; }
        }
        return best;
    }

    public boolean isOwned() {
        return level().isClientSide ? entityData.get(OWNED) : captain != null;
    }

    // ------------------------------------------------------------------ Crescent Sails (Behemoth Moon)

    /** With the sails of the Crescent she makes this much more way, and no wind slows her down. */
    public static final double CRESCENT_SPEED = 1.3;

    public boolean crescentSails() {
        return entityData.get(CRESCENT);
    }

    /** Her blocks as she wears them: her own, or with pale sails marked with a crescent moon. */
    public BlockState[] blocks() {
        return crescentSails() ? design().crescent() : design().states;
    }

    /** What the wind gives her on this heading. */
    private double wind() {
        return crescentSails() ? CRESCENT_SPEED : Wind.factor(level(), getYRot());
    }

    /** Her captain right-clicks her wheel with Crescent Sails: they replace hers, for good (they go down with her). */
    public InteractionResult sewSails(ServerPlayer player, net.minecraft.world.item.ItemStack sails) {
        if (captain == null) return InteractionResult.PASS;
        if (!player.getUUID().equals(captain)) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.not_your_ship").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        if (phase != Phase.ANCHORED || sinkingTicks() > 0 || anchorOrigin == null) return InteractionResult.CONSUME;
        if (crescentSails()) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.crescent_already").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        ServerLevel level = (ServerLevel) level();
        ShipDesign d = design();
        BlockState[] old = d.states, pale = d.crescent();
        entityData.set(CRESCENT, true);
        for (int i = 0; i < old.length; i++) {
            if (old[i] == pale[i]) continue;
            BlockPos w = world(d.positions[i]);
            if (!level.getBlockState(w).is(old[i].getBlock())) continue;       // a torn sail stays torn
            level.setBlock(w, pale[i], PLACE_FLAGS);
            if (random.nextInt(6) == 0) level.sendParticles(ParticleTypes.END_ROD, w.getX() + 0.5, w.getY() + 0.5, w.getZ() + 0.5, 1, 0.4, 0.4, 0.4, 0.01);
        }
        if (!player.getAbilities().instabuild) sails.shrink(1);
        level.playSound(null, blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 3.0F, 0.7F);
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 3.0F, 0.8F);
        player.displayClientMessage(Component.translatable("message.thieves_tides.crescent_sewn").withStyle(ChatFormatting.AQUA), false);
        Grudge.award(player, "crescent_sails");
        return InteractionResult.SUCCESS;
    }

    private void setCaptain(@Nullable UUID id) {
        captain = id;
        entityData.set(OWNED, id != null);
        entityData.set(CAPTAIN_ID, java.util.Optional.ofNullable(id));
    }

    // ------------------------------------------------------------------ players at the guns of a captured ship

    /** As many players aboard as she has guns (her captain at the wheel counts as one). */
    private int playerBerths() {
        int guns = 0;
        for (int k = 0; k < design().cannons.size(); k++) if (!cannonMissing(k)) guns++;
        return Math.max(1, guns);
    }

    /** The gun this player stands at, or -1 (her captain, or nobody). */
    public int gunOf(Entity e) {
        CompoundTag t = entityData.get(GUNNERS);
        String key = e.getUUID().toString();
        return t.contains(key) ? t.getInt(key) : -1;
    }

    private void setGun(Entity e, int k) {
        CompoundTag t = entityData.get(GUNNERS).copy();
        if (k < 0) t.remove(e.getUUID().toString());
        else t.putInt(e.getUUID().toString(), k);
        entityData.set(GUNNERS, t);
    }

    /** First gun from k (wrapping round) that is still aboard and free; -1 if none. */
    private int freeGun(int from, @Nullable Entity self) {
        int n = design().cannons.size();
        CompoundTag t = entityData.get(GUNNERS);
        for (int i = 0; i < n; i++) {
            int k = Math.floorMod(from + i, n);
            if (cannonMissing(k)) continue;
            boolean taken = false;
            for (String key : t.getAllKeys()) {
                if (t.getInt(key) == k && (self == null || !key.equals(self.getUUID().toString()))) taken = true;
            }
            if (!taken) return k;
        }
        return -1;
    }

    /** Ctrl at a gun: go to the next free one. */
    public void nextGun(ServerPlayer player) {
        int k = gunOf(player);
        if (k < 0 || phase != Phase.SAILING) return;
        int next = freeGun(k + 1, player);
        if (next >= 0 && next != k) {
            setGun(player, next);
            player.displayClientMessage(Component.translatable("message.thieves_tides.gun_number", next + 1, design().cannons.size()).withStyle(ChatFormatting.AQUA), true);
        }
    }

    private final Map<UUID, Long> lastGunShot = new java.util.HashMap<>();
    private final Map<UUID, Long> leftAt = new java.util.HashMap<>();

    /** Left click at a gun: fire it where the player looks (out over her side), 2 s between shots, powder and ball from his pack. */
    public void gunnerFire(ServerPlayer player) {
        int k = gunOf(player);
        if (k < 0 || phase != Phase.SAILING || cannonMissing(k) || sinkingTicks() > 0) return;
        ServerLevel level = (ServerLevel) level();
        long now = level.getGameTime();
        Long last = lastGunShot.get(player.getUUID());
        if (last != null && now - last < 40) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.cannon.cooling",
                    String.format(java.util.Locale.ROOT, "%.1f", (40 - (now - last)) / 20.0F)).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ShipDesign.Cannon c = design().cannons.get(k);
        Vec3 look = player.getLookAngle();
        Vec3 out = toWorld(design().local(c.pos()).add(c.out())).subtract(toWorld(design().local(c.pos()))).normalize();
        if (look.dot(out) < 0.15) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.gun_wrong_side").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        net.minecraft.world.item.ItemStack ball = PirateCannonBlockEntity.firstBall(player);
        if (!player.getAbilities().instabuild) {
            boolean powder = false;
            var inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(net.minecraft.world.item.Items.GUNPOWDER)) powder = true;
            }
            if (!powder || ball.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.thieves_tides.gun_need_ammo").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            PirateCannonBlockEntity.take(player, s -> s.is(net.minecraft.world.item.Items.GUNPOWDER));
            ball = PirateCannonBlockEntity.takeBall(player);
        }
        lastGunShot.put(player.getUUID(), now);
        Vec3 from = toWorld(design().local(c.pos()).add(c.out().scale(1.3)).add(0, 0.6, 0));
        dev.thievestides.entity.CannonballEntity shot = new dev.thievestides.entity.CannonballEntity(level, from.x, from.y, from.z);
        shot.setDamage(14.0F);
        if (ball.is(dev.thievestides.ThievesTides.BASALT_CANNONBALL.get())) shot.basalt();
        shot.setOwner(player);
        shot.shoot(look.x, look.y, look.z, Ballistics.SPEED, 0.6F);
        level.addFreshEntity(shot);
        Ballistics.blast(level, from, SoundSource.PLAYERS);
        Grudge.award(player, "broadside");
        if (shot.isBasalt()) Grudge.award(player, "basalt_shot");
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide && captain != null && passenger instanceof Player p && !p.getUUID().equals(captain)) {
            int k = freeGun(0, p);
            if (k >= 0) {
                setGun(p, k);
                if (p instanceof ServerPlayer gunner) {
                    Grudge.award(gunner, "gun_crew");
                    if (level().getPlayerByUUID(captain) instanceof ServerPlayer cap) Grudge.award(cap, "gun_crew");
                }
                p.displayClientMessage(Component.translatable("message.thieves_tides.gunner_help").withStyle(ChatFormatting.YELLOW), false);
            }
        }
    }

    /** Client side of a click on a wheel: swing the arm only where the server may answer (an anchored ship's wheel). */
    public static InteractionResult ownedWheelHint(Level level, BlockPos pos) {
        return owner(level, pos) != null ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ a captured ship sailed by her captain

    /** Right-click on her wheel at anchor: her captain weighs anchor and takes the helm (other players aboard come along). */
    public InteractionResult takeHelm(ServerPlayer player) {
        if (captain == null) return InteractionResult.PASS;
        if (!player.getUUID().equals(captain)) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.not_your_ship").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        if (phase != Phase.ANCHORED || sinkingTicks() > 0 || anchorOrigin == null) return InteractionResult.CONSUME;
        ServerLevel level = (ServerLevel) level();
        ShipDesign d = design();
        List<Player> mates = new ArrayList<>();
        for (Player p : level.players()) {
            if (p != player && p.isAlive() && !p.isSpectator() && !p.isPassenger() && contains(p.position())) mates.add(p);
        }
        // turrets on her decks sail with her (they stay real blocks, moved along with her)
        deckGuns.clear();
        for (int x = -d.halfBeam - 1; x <= d.halfBeam + 1; x++) {
            for (int y = 0; y <= d.top + 1; y++) {
                for (int z = d.minZ - 1; z <= d.maxZ + 1; z++) {
                    BlockPos c = new BlockPos(x, y, z);
                    if (d.indexOf(c) >= 0) continue;
                    BlockPos w = world(c);
                    BlockState st = level.getBlockState(w);
                    if (DeckGuns.carried(st)) deckGuns.add(new DeckGun(c, st.rotate(DeckGuns.inverse(anchorRot)), w));
                }
            }
        }
        // what is in her chests, barrels and guns sails with her
        cargo.clear();
        for (int i = 0; i < d.positions.length; i++) {
            if (skipped(i)) continue;
            BlockEntity be = level.getBlockEntity(world(d.positions[i]));
            if (be != null) cargo.put(i, be.saveWithoutMetadata());
        }
        disassemble();
        phase = Phase.SAILING;
        anchorCooldown = 0;
        mode = Mode.WANDER;
        speed = 0;
        throttle = 0;
        helmless = 0;
        player.startRiding(this, true);
        for (Player p : mates) {
            if (canAddPassenger(p)) p.startRiding(this, true);     // each to a gun, as many as she has guns
        }
        level.playSound(null, blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 3.0F, 0.5F);
        player.displayClientMessage(Component.translatable("message.thieves_tides.helm_help").withStyle(ChatFormatting.YELLOW), false);
        Grudge.award(player, "at_the_helm");
        if (cls.isPirate()) Grudge.award(player, "pirate_helm");
        if (!deckGuns.isEmpty()) Grudge.award(player, "floating_fortress");
        syncDeck();
        return InteractionResult.SUCCESS;
    }

    /** Sailing under her captain's hand: forward / back trim the sails, left / right turn the wheel. */
    private void tickOwned() {
        if (remount != null) {
            Player p = level().getPlayerByUUID(remount);
            remount = null;
            if (p != null && p.isAlive() && !p.isPassenger() && p.distanceToSqr(this) < 32 * 32) p.startRiding(this, true);
        }
        Player helm = null;
        for (Entity e : getPassengers()) if (e instanceof Player p && p.getUUID().equals(captain)) helm = p;
        if (helm == null) {
            throttle = Math.max(0.0F, throttle - 0.02F);
            if (++helmless > 60 && dock(null)) return;     // nobody at the wheel: she drops anchor where she is
        } else {
            helmless = 0;
        }
        if (++retargetTicks >= 20) {
            retargetTicks = 0;
            tickFire();
            if (isRemoved() || sinkingTicks() > 0) return;
            recover();
        }
        float turn = 0.0F;
        if (helm != null) {
            if (helm.zza > 0.1F) throttle = Math.min(1.0F, throttle + 0.015F);
            else if (helm.zza < -0.1F) throttle = Math.max(0.0F, throttle - 0.03F);
            if (Math.abs(helm.xxa) > 0.1F) turn = -Math.signum(helm.xxa) * cls.turnRate;
            if (age % 10 == 0 && helm instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.thieves_tides.helm_status", Math.round(throttle * 100)).withStyle(ChatFormatting.AQUA), true);
            }
        }
        // she answers the wheel better with way on
        float way = (float) Mth.clamp(speed / Math.max(0.01, cls.speed), 0.0, 1.0);
        setYRot(Mth.wrapDegrees(getYRot() + turn * (0.35F + 0.65F * way)));
        double goal = cls.speed * throttle * wind() * (1.0 - fireLevel() / 250.0) * (entityData.get(MASTS_DOWN) != 0 ? 0.55 : 1.0);
        speed += Mth.clamp(goal - speed, -0.006, 0.004);
        advance();
        catchForeignShots();
        carryDeckGuns();
        // a player climbing back aboard (from the sea, a boat...) takes a free gun
        if (age % 10 == 0 && helm != null) {
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(2.0))) {
                if (p.isPassenger() || !p.isAlive() || p.isSpectator() || !contains(p.position())) continue;
                Long left = leftAt.get(p.getUUID());
                if (left != null && level().getGameTime() - left < 60) continue;
                if (canAddPassenger(p)) p.startRiding(this, true);
            }
        }
        age++;
    }

    /** Each deck turret follows her, block by block (it waits a tick when something is in the way). */
    private void carryDeckGuns() {
        if (deckGuns.isEmpty()) return;
        ServerLevel level = (ServerLevel) level();
        for (DeckGun g : deckGuns) {
            if (g.live == null) continue;
            if (!DeckGuns.carried(level.getBlockState(g.live))) {
                g.live = null;          // broken or picked up: no longer aboard
                continue;
            }
            BlockState now = level.getBlockState(g.live);
            if (now != DeckGuns.carriedState(now, true)) {
                now = DeckGuns.carriedState(now, true);          // drawn with the ship from now on
                level.setBlock(g.live, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            BlockPos to = BlockPos.containing(toWorld(design().local(g.local).add(0.5, 0.5, 0.5)));
            if (to.equals(g.live) || !level.getBlockState(to).isAir()) continue;
            DeckGuns.move(level, g.live, to, now);
            g.live = to;
        }
        syncDeck();
    }

    private void syncDeck() {
        CompoundTag t = new CompoundTag();
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (DeckGun g : deckGuns) {
            if (g.live == null) continue;
            CompoundTag c = new CompoundTag();
            c.put("L", net.minecraft.nbt.NbtUtils.writeBlockPos(g.local));
            c.put("W", net.minecraft.nbt.NbtUtils.writeBlockPos(g.live));
            list.add(c);
        }
        t.put("G", list);
        if (!t.equals(entityData.get(DECK))) entityData.set(DECK, t);
    }

    /** Client: deck turrets to draw with the ship, as {local cell, real block} pairs. */
    public List<BlockPos[]> deckTurrets() {
        List<BlockPos[]> out = new ArrayList<>();
        for (Tag t : entityData.get(DECK).getList("G", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.add(new BlockPos[]{net.minecraft.nbt.NbtUtils.readBlockPos(c.getCompound("L")), net.minecraft.nbt.NbtUtils.readBlockPos(c.getCompound("W"))});
        }
        return out;
    }

    /**
     * Her captain lets go of the wheel: she drops anchor right here (squared to the nearest quarter, moved a few blocks
     * if a rock is in the way) and everyone aboard stands on her decks again. False if there is no room here.
     */
    private boolean dock(@Nullable ServerPlayer leaving) {
        if (phase != Phase.SAILING || sinkingTicks() > 0) return false;
        float yaw = getYRot();
        double ox = getX(), oz = getZ();
        setYRot(Math.round(yaw / 90.0F) * 90.0F);
        double bx = Mth.floor(ox) + 0.5, bz = Mth.floor(oz) + 0.5;
        boolean ok = false;
        search:
        for (int r = 0; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    setPos(bx + dx, level().getSeaLevel(), bz + dz);
                    if (canAssemble()) {
                        ok = true;
                        break search;
                    }
                }
            }
        }
        if (!ok) {
            setYRot(yaw);
            setPos(ox, level().getSeaLevel(), oz);
            return false;
        }
        // everyone aboard stands again where he was: her captain at the wheel, the others at their guns
        List<Entity> aboard = new ArrayList<>();
        List<BlockPos> spots = new ArrayList<>();
        ShipDesign dd = design();
        if (leaving != null) {
            aboard.add(leaving);
            spots.add(dd.helm != null ? dd.helm : dd.seats.get(0));
        }
        for (Entity e : getPassengers()) {
            int gun = gunOf(e);
            aboard.add(e);
            spots.add(gun >= 0 ? gunnerPost(dd, gun, false) : dd.helm != null && aboard.size() == 1 ? dd.helm : dd.seats.get(Math.min(aboard.size() - 1, dd.seats.size() - 1)));
        }
        docking = true;
        for (Entity e : new ArrayList<>(getPassengers())) e.stopRiding();
        docking = false;
        speed = 0;
        throttle = 0;
        raid = false;
        ServerLevel lvl = (ServerLevel) level();
        List<CompoundTag> turretData = new ArrayList<>();
        for (DeckGun g : deckGuns) turretData.add(g.live != null && DeckGuns.carried(lvl.getBlockState(g.live)) ? DeckGuns.lift(lvl, g.live) : null);
        assemble();
        for (int i = 0; i < deckGuns.size(); i++) {
            DeckGun g = deckGuns.get(i);
            if (g.live == null) continue;
            DeckGuns.put(lvl, world(g.local), DeckGuns.carriedState(g.state, false).rotate(anchorRot), turretData.get(i));
        }
        deckGuns.clear();
        syncDeck();
        ServerLevel level = (ServerLevel) level();
        ShipDesign d = design();
        for (Map.Entry<Integer, CompoundTag> e : cargo.entrySet()) {
            int i = e.getKey();
            if (i < 0 || i >= d.positions.length || skipped(i)) continue;
            BlockPos w = world(d.positions[i]);
            BlockEntity be = level.getBlockEntity(w);
            if (be == null) continue;
            be.load(e.getValue());
            be.setChanged();
            level.sendBlockUpdated(w, be.getBlockState(), be.getBlockState(), Block.UPDATE_ALL);
        }
        cargo.clear();
        for (net.minecraft.world.entity.item.ItemEntity drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                getBoundingBox().inflate(cls.length * 0.6 + 4.0, 24.0, cls.length * 0.6 + 4.0), e -> e.tickCount <= 1)) {
            drop.discard();       // nothing spilled while she was put back together can be picked up (no duplicates)
        }
        for (int i = 0; i < aboard.size(); i++) {
            BlockPos w = world(spots.get(i));
            Entity e = aboard.get(i);
            e.teleportTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5);
            e.setDeltaMovement(Vec3.ZERO);
            e.fallDistance = 0.0F;
        }
        return true;
    }

    /** Leaving her: he stays where he is (behind the wheel when she drops anchor), never on top of her box. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide && gunOf(passenger) >= 0) setGun(passenger, -1);
        if (!level().isClientSide && passenger instanceof Player) leftAt.put(passenger.getUUID(), level().getGameTime());
        if (level().isClientSide || docking || captain == null || phase != Phase.SAILING || isRemoved() || sinkingTicks() > 0) return;
        if (passenger instanceof ServerPlayer p && p.getUUID().equals(captain) && p.isAlive() && !p.hasDisconnected()) {
            if (!dock(p)) {
                // no room to anchor here (rocks, another hull): he stays at the wheel
                p.displayClientMessage(Component.translatable("message.thieves_tides.cannot_anchor").withStyle(ChatFormatting.GRAY), true);
                remount = p.getUUID();
            }
        }
    }

    // ------------------------------------------------------------------ boarding, recovery, fallen mast, prisoners

    /**
     * A player grabbing one of the boarding ladders, or landing on the wheel from above, stops the ship at once:
     * she drops anchor where she is (turned to the nearest quarter, the player kept on his ladder).
     */
    private void checkBoarding() {
        if (sinkingTicks() > 0 || anchorCooldown > 0) return;
        ShipDesign d = design();
        double reach = cls.length / 2.0 + 6.0;
        for (Player p : level().players()) {
            if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(this) > reach * reach) continue;
            Vec3 local = toLocalFrame(p.position());
            double ly = local.y + d.draft;   // design height of the player's feet
            if (cls.isLords()) {
                if (lordsBoarding(d, p, local, ly)) {
                    anchorNow(p);
                    return;
                }
                continue;
            }
            boolean touch = false;
            for (BlockPos g : d.gangways) {
                if (Math.abs(local.x - g.getX()) < 2.4 && Math.abs(local.z - g.getZ()) < 2.0 && ly > d.draft - 3 && ly < d.deck + 3) touch = true;
            }
            // anywhere against or on the hull counts too (climbing her side, jumping on deck from a boat)
            if (Math.abs(local.x) <= d.halfBeam + 1.0 && local.z >= d.minZ - 1.0 && local.z <= d.maxZ + 1.0
                    && ly > d.draft - 2 && ly < d.deck + 4) touch = true;
            if (d.wheel != null && Math.abs(local.x - d.wheel.getX()) < 1.6 && Math.abs(local.z - d.wheel.getZ()) < 1.6
                    && ly > d.wheel.getY() - 1 && ly < d.wheel.getY() + 4) touch = true;
            if (touch) {
                anchorNow(p);
                return;
            }
        }
    }

    /** The flagship heaves to only for a swimmer at one of her boarding ladders (in the water or on its rungs), or for
     *  someone coming in close to her wheel: brushing past her hull or her rigging does not stop her. */
    private boolean lordsBoarding(ShipDesign d, Player p, Vec3 local, double ly) {
        for (BlockPos g : d.gangways) {
            if (Math.abs(local.x - g.getX()) < 2.0 && Math.abs(local.z - g.getZ()) < 2.0 && ly > d.draft - 3 && ly < g.getY() + 1.5
                    && (p.isInWater() || p.onClimbable() || ly < d.draft + 1.5)) return true;
        }
        return d.wheel != null && Math.abs(local.x - d.wheel.getX()) < 3.0 && Math.abs(local.z - d.wheel.getZ()) < 3.0
                && ly > d.wheel.getY() - 1 && ly < d.wheel.getY() + 5;
    }

    private void anchorNow(Player boarder) {
        Vec3 local = toLocalFrame(boarder.position());
        float yaw = Math.round(getYRot() / 90.0F) * 90.0F;
        setYRot(Mth.wrapDegrees(yaw));
        double bx = Mth.floor(getX()) + 0.5, bz = Mth.floor(getZ()) + 0.5;
        speed = 0;
        // a rock, kelp bed or another hull in the way: try the spots around before giving up
        boolean ok = false;
        search:
        for (int r = 0; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    setPos(bx + dx, level().getSeaLevel(), bz + dz);
                    if (canAssemble()) {
                        ok = true;
                        break search;
                    }
                }
            }
        }
        if (!ok) {
            setPos(bx, level().getSeaLevel(), bz);
            boarder.displayClientMessage(Component.translatable("message.thieves_tides.cannot_anchor").withStyle(ChatFormatting.GRAY), true);
            anchorCooldown = 40;
            return;
        }
        raid = false;
        assemble();
        Vec3 w = toWorld(local);
        boarder.teleportTo(w.x, w.y, w.z);
        boarder.fallDistance = 0;
    }

    /** Out of combat, the crew patches the hull; the mast goes back up once she is in a fair state. */
    private void recover() {
        if (sinkingTicks() > 0 || fireLevel() > 0 || target != null || tickCount - lastHurtTick < 600) return;
        if (health() < cls.maxHealth) entityData.set(HEALTH, Math.min(cls.maxHealth, health() + cls.maxHealth * 0.01F));
        if (entityData.get(MASTS_DOWN) != 0 && health() >= cls.maxHealth * (cls.isLords() ? 0.65F : 0.5F)) {
            entityData.set(MASTS_DOWN, 0);
            level().playSound(null, blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 2.0F, 0.6F);
        }
    }

    /** A shot landing right on a gun can dismount it: the ship fights on without it. */
    private void knockOutGun(ServerLevel level, Vec3 at) {
        if (isAnchored()) return;   // anchored, the gun is a real block: explosions and pickaxes take it off
        ShipDesign d = design();
        Vec3 local = toLocalFrame(at);
        for (int k = 0; k < d.cannons.size(); k++) {
            if (cannonMissing(k)) continue;
            Vec3 c = d.local(d.cannons.get(k).pos());
            if (c.distanceToSqr(local.x, local.y, local.z) < 2.5 * 2.5 && random.nextFloat() < 0.4F) {
                gunGone(k);
                Vec3 w = toWorld(c);
                level.playSound(null, w.x, w.y, w.z, SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.5F, 0.5F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.defaultBlockState()), w.x, w.y + 0.5, w.z, 30, 0.4, 0.3, 0.4, 0.15);
                return;
            }
        }
    }

    private void gunGone(int k) {
        if (k < 32) entityData.set(MISSING_GUNS, entityData.get(MISSING_GUNS) | (1 << k));
        else if (k < 64) entityData.set(MISSING_GUNS_HI, entityData.get(MISSING_GUNS_HI) | (1 << (k - 32)));
    }

    /** How many masts are down at this share of her life: one at 20 %; the Lord's ship loses hers at 60, 40 and 20 %. */
    private int mastsWanted(float ratio) {
        if (cls.isLords()) return (ratio <= 0.6F ? 1 : 0) + (ratio <= 0.4F ? 1 : 0) + (ratio <= 0.2F ? 1 : 0);
        return ratio <= 0.2F ? 1 : 0;
    }

    private void fallMast(ServerLevel level) {
        if (isAnchored()) return;
        ShipDesign d = design();
        if (d.mastBases.isEmpty()) return;
        int down = entityData.get(MASTS_DOWN);
        if (Integer.bitCount(down) >= Math.min(d.mastBases.size(), mastsWanted(health() / cls.maxHealth))) return;
        // the tallest mast still standing goes
        int best = -1, bestCount = -1;
        for (int i = 0; i < d.mastBases.size(); i++) {
            if ((down & (1 << i)) != 0) continue;
            int count = 0;
            for (int g : d.groups) if (g == i + 1) count++;
            if (count > bestCount) {
                bestCount = count;
                best = i;
            }
        }
        if (best < 0) return;
        entityData.set(MASTS_DOWN, down | (1 << best));
        Vec3 at = toWorld(d.local(d.mastBases.get(best)));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 3.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 3.0F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_LOG.defaultBlockState()), at.x, at.y + 1, at.z, 60, 0.5, 1.5, 0.5, 0.2);
    }

    /** Big pirate ships keep prisoners in the brig of the hold: freed when the ship is taken, or when they get out. */
    private boolean placePrisoners(ServerLevel level) {
        ShipDesign d = design();
        if (!cls.isPirate() || d.prisoners.isEmpty() || prisonersFreed) return false;
        prisonerIds.removeIf(id -> level.getEntity(id) == null);
        if (!prisonerIds.isEmpty()) return true;
        for (int i = 0; i < d.prisoners.size(); i++) {
            BlockPos w = world(d.prisoners.get(i));
            Mob mob = cls.isLords() ? (i % 4 == 3 ? ThievesTides.NAVY_OFFICER.get().create(level) : ThievesTides.MARINE.get().create(level))
                    : i % 2 == 0 ? EntityType.VILLAGER.create(level) : ThievesTides.MERCHANT.get().create(level);
            if (mob == null) continue;
            mob.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            mob.addTag("thieves_tides_prisoner");
            if (mob instanceof dev.thievestides.entity.NavyEntity navy) navy.imprison();
            level.addFreshEntity(mob);
            prisonerIds.add(mob.getUUID());
        }
        return !prisonerIds.isEmpty();
    }

    /** Before sailing: prisoners still in their cell go with the ship (they come back next time); the others are free. */
    private void collectPrisoners(ServerLevel level) {
        if (prisonerIds.isEmpty()) return;
        ShipDesign d = design();
        boolean anyFree = false;
        for (UUID id : new ArrayList<>(prisonerIds)) {
            Entity e = level.getEntity(id);
            if (e == null || !e.isAlive()) continue;
            // still aboard (in his cell or wandering her decks): he sails on with her, put back in his cell next time;
            // only one a player led off the ship is free
            boolean caged = contains(e.position()) || e.distanceToSqr(this) < 4.0;
            for (BlockPos c : d.prisoners) if (e.blockPosition().closerThan(world(c), 6.0)) caged = true;
            if (caged) e.discard();
            else anyFree = true;
        }
        prisonerIds.clear();
        if (anyFree) prisonersFreed = true;
    }

    // ------------------------------------------------------------------ combat

    private boolean manned(int cannonIndex) {
        if (cls.isLords()) return !cannonMissing(cannonIndex);        // the sea mans every gun of the Lord's ship
        return getPassengers().size() > 1 + cannonIndex && !cannonMissing(cannonIndex);
    }

    private void tryBroadside(Entity target) {
        if (cannonCooldown > 0) {
            cannonCooldown--;
            return;
        }
        if (!volley.isEmpty()) return;
        Vec3 local = toLocalFrame(target.position());
        int side = local.x > 0 ? 1 : -1;
        boolean abeam = Math.abs(local.z) <= Math.abs(local.x) * 1.8;
        // the chasers: guns at the bow (or the stern) fire at what is ahead (or astern)
        boolean ahead = local.z > 0 && Math.abs(local.x) < local.z * 0.8, astern = local.z < 0 && Math.abs(local.x) < -local.z * 0.8;
        if (!abeam && !ahead && !astern) return;
        List<ShipDesign.Cannon> cannons = design().cannons;
        int delay = 0;
        for (int i = 0; i < cannons.size(); i++) {
            int s = cannons.get(i).side();
            boolean bears = abeam && s == side || ahead && s == 2 || astern && s == -2;
            if (bears && manned(i)) {
                volley.add(new int[]{delay, i});
                delay += 3 + random.nextInt(4);
            }
        }
        cannonCooldown = 80 + random.nextInt(40);
        this.target = target;
    }

    private void fireVolley() {
        if (volley.isEmpty()) return;
        if (target == null || !target.isAlive()) {
            volley.clear();
            return;
        }
        for (int[] shot : new ArrayList<>(volley)) {
            if (--shot[0] <= 0) {
                volley.remove(shot);
                ShipDesign.Cannon c = design().cannons.get(shot[1]);
                Vec3 from = toWorld(design().local(c.pos()).add(c.out().scale(1.3)).add(0, 0.6, 0));
                Vec3 aim = target.position().add(0, target.getBbHeight() * 0.4, 0);
                Ballistics.fire((ServerLevel) level(), from, aim, 2.5F + random.nextFloat() * 2.0F, this, 14.0F);
            }
        }
    }

    /** Cannonballs of other mods (Small Ships...) fly through a ship under sail, which has no blocks: count the ones that cross the hull. */
    private void catchForeignShots() {
        if (tickCount % 2 != 0) return;
        for (net.minecraft.world.entity.projectile.Projectile shot : level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,
                getBoundingBoxForCulling(), p -> p.isAlive() && !(p instanceof dev.thievestides.entity.CannonballEntity))) {
            var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(shot.getType());
            if (id == null || !id.getPath().contains("cannon") || !contains(shot.position())) continue;
            Entity owner = shot.getOwner();
            if (owner != null && owner.getVehicle() != null) {
                Entity crewOf = owner.getVehicle();
                if (crewOf == this) continue;
            }
            Vec3 at = shot.position();
            if (damage(owner, 25.0F, at)) {
                ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.3, 0.3, 0.3, 0);
                shot.discard();
            }
        }
    }

    /** A raid ship reached the coast: the crew goes ashore to fight and plunder. */
    private void unloadRaiders(Player hunted) {
        BlockPos shore = findShore(hunted.position());
        if (shore == null) {
            mode = Mode.LEAVE;
            return;
        }
        landing = shore;
        List<Entity> crew = new ArrayList<>(getPassengers());
        for (int i = 1; i < crew.size(); i++) {      // the helmsman stays at the wheel
            if (crew.get(i) instanceof PirateEntity pirate) {
                pirate.stopRiding();
                pirate.teleportTo(shore.getX() + 0.5 + random.nextInt(5) - 2, shore.getY(), shore.getZ() + 0.5 + random.nextInt(5) - 2);
                pirate.startRaid(hunted.blockPosition(), shore);
                pirate.setMothership(getUUID());
                landedCrew.add(pirate.getUUID());
            }
        }
        mode = Mode.RAID_WAIT;
        modeTicks = 0;
        level().playSound(null, shore, ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        if (hunted instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.raid").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
    }

    @Nullable
    private BlockPos findShore(Vec3 toward) {
        Vec3 dir = toward.subtract(position()).multiply(1, 0, 1).normalize();
        for (int d = cls.length / 2; d < cls.length / 2 + 40; d++) {
            for (int w = -4; w <= 4; w++) {
                double x = getX() + dir.x * d - dir.z * w;
                double z = getZ() + dir.z * d + dir.x * w;
                int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
                BlockPos p = BlockPos.containing(x, y, z);
                if (y > level().getSeaLevel() - 1 && level().getFluidState(p.below()).isEmpty()
                        && level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) return p;
            }
        }
        return null;
    }

    private boolean allCrewBack() {
        ServerLevel level = (ServerLevel) level();
        for (UUID id : landedCrew) {
            Entity e = level.getEntity(id);
            if (e != null && e.isAlive() && e.getVehicle() != this) return false;
        }
        return true;
    }

    /** Where a swimmer climbs aboard: the boarding ladder nearest to him (world position), or null. */
    @Nullable
    public Vec3 nearestGangway(Vec3 from) {
        ShipDesign d = design();
        Vec3 best = null;
        for (BlockPos g : d.gangways) {
            Vec3 w = isAnchored() && anchorOrigin != null ? Vec3.atBottomCenterOf(world(g)) : toWorld(d.local(g));
            if (best == null || w.distanceToSqr(from) < best.distanceToSqr(from)) best = w;
        }
        return best;
    }

    /** A swimmer at the ladder climbs aboard: on deck with the crew (anchored) or back at a free station (under sail). */
    public boolean takeAboard(Mob mob) {
        if (sinkingTicks() > 0 || !isAlive()) return false;
        ShipDesign d = design();
        if (isAnchored() && anchorOrigin != null) {
            BlockPos deck = world(new BlockPos(0, d.deck + 1, 0));
            Vec3 g = nearestGangway(mob.position());
            if (g == null) return false;
            // two steps inboard of the gate, on the main deck
            Vec3 in = new Vec3(deck.getX() + 0.5 - g.x, 0, deck.getZ() + 0.5 - g.z);
            in = in.lengthSqr() > 1.0E-4 ? in.normalize().scale(2.2) : Vec3.ZERO;
            mob.teleportTo(g.x + in.x, deck.getY(), g.z + in.z);
            mob.setDeltaMovement(Vec3.ZERO);
            if (!crewIds.contains(mob.getUUID())) crewIds.add(mob.getUUID());
            mob.addTag(CREW_TAG);
            if (mob instanceof PathfinderMob pm) pm.restrictTo(deck, cls.length / 2 + 4);
            return true;
        }
        if (getPassengers().size() >= mobBerths()) return false;
        return mob.startRiding(this, true);
    }

    /** A raider coming back aboard. */
    public boolean reboard(PirateEntity pirate) {
        if (sinkingTicks() > 0 || isAnchored() || getPassengers().size() >= mobBerths()) return false;
        pirate.clearHome();
        return pirate.startRiding(this, true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || sinkingTicks() > 0 || isAnchored()) return false;
        if (level().isClientSide) return true;
        if (source.getDirectEntity() instanceof dev.thievestides.entity.CannonballEntity) return false; // handled where the ball lands
        float dmg = source.is(DamageTypeTags.IS_EXPLOSION) ? amount : amount * 0.4F;
        return damage(source.getEntity(), dmg, position().add(0, 1, 0));
    }

    /** Damage from any cause, with the attacker (may be null) and where it struck. */
    public boolean damage(@Nullable Entity attacker, float dmg, Vec3 at) {
        if (sinkingTicks() > 0 || level().isClientSide) return false;
        if (attacker != null && (attacker == this || attacker.getVehicle() == this)) return false;
        if (attacker instanceof ShipEntity other && other.cls.faction == cls.faction) return false;
        if (attacker != null && attacker.getVehicle() instanceof ShipEntity other && other.cls.faction == cls.faction) return false;
        ServerLevel level = (ServerLevel) level();

        entityData.set(HEALTH, health() - dmg);
        entityData.set(HIT_TIME, 10);
        lastHurtTick = tickCount;
        if (health() > 0 && mastsWanted(health() / cls.maxHealth) > 0) fallMast(level);
        knockOutGun(level, at);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.NEUTRAL, 1.5F, 0.6F + random.nextFloat() * 0.3F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), at.x, at.y, at.z, 24, 0.6, 0.6, 0.6, 0.1);

        // Cannon fire can set her ablaze.
        if (dmg >= 10.0F && random.nextFloat() < 0.3F) {
            if (isAnchored()) {
                List<BlockPos> spots = design().fire;
                if (!spots.isEmpty()) {
                    BlockPos p = world(spots.get(random.nextInt(spots.size())));
                    if (level.getBlockState(p).isAir()) level.setBlock(p, BaseFireBlock.getState(level, p), 3);
                }
            } else {
                setFire(fireLevel() + 18 + random.nextInt(18));
            }
        }

        if (attacker instanceof Player player) {
            lastAttacker = player;
            if (!player.isCreative()) {
                boolean first = provokedBy.add(player.getUUID());
                if (cls.isPirate() && player instanceof ServerPlayer sp) Grudge.offend(sp);
                if (first && !cls.isPirate() && player instanceof ServerPlayer sp) {
                    dev.thievestides.Standing.add(sp, -5);
                    sp.sendSystemMessage(Component.translatable(cls.faction == Faction.NAVY ? "message.thieves_tides.navy_angry" : "message.thieves_tides.merchant_angry")
                            .withStyle(cls.faction == Faction.NAVY ? ChatFormatting.BLUE : ChatFormatting.YELLOW));
                }
                if (first && cls.faction != Faction.MERCHANT) {
                    for (Entity e : getPassengers()) if (e instanceof Mob mob) mob.setTarget(player);
                    for (UUID id : crewIds) if (level.getEntity(id) instanceof Mob mob) mob.setTarget(player);
                }
            }
        } else if (attacker != null) {
            Entity root = attacker.getRootVehicle();
            if (root instanceof ShipEntity) target = root;
            else if (attacker instanceof ShipEntity) target = attacker;
        }
        if (health() <= 0) sink();
        return true;
    }

    private void tickFire() {
        int fire = fireLevel();
        if (fire <= 0) return;
        entityData.set(HEALTH, health() - (1.0F + fire / 20.0F));
        int crew = getPassengers().size();
        int delta = (fire >= 60 ? 2 : -1) - crew / 3;
        if (level().isRainingAt(blockPosition().above(design().deck))) delta -= 3;
        setFire(fire + delta);
        if (fire > 40 && random.nextInt(4) == 0) {
            for (Entity e : getPassengers()) {
                if (e instanceof LivingEntity living && random.nextInt(4) == 0) living.hurt(damageSources().onFire(), 2.0F);
            }
        }
        if (health() <= 0) sink();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    private void sink() {
        if (level() instanceof ServerLevel sl) {
            for (DeckGun g : deckGuns) {
                if (g.live == null || !DeckGuns.carried(sl.getBlockState(g.live))) continue;
                sl.setBlock(g.live, DeckGuns.carriedState(sl.getBlockState(g.live), false), Block.UPDATE_CLIENTS);
                sl.destroyBlock(g.live, true);
            }
            deckGuns.clear();
            syncDeck();
        }
        if (sinkingTicks() > 0) return;
        if (phase == Phase.ANCHORED || isAnchored()) disassemble();
        phase = Phase.SAILING;
        entityData.set(SINKING, 1);
        level().playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 2.0F, 0.6F);
        for (Entity e : new ArrayList<>(getPassengers())) e.stopRiding();
        dropLoot();
        if (lastAttacker instanceof ServerPlayer sp && !cls.isPirate() && !isOwned() && !sp.isCreative()) {
            dev.thievestides.Standing.add(sp, cls.faction == Faction.NAVY ? -30 : -20);   // sank a Navy or merchant ship
            dev.thievestides.CopixJobs.onSunk(sp, cls.faction);
        }
        if (lastAttacker instanceof ServerPlayer sp && cls.isPirate() && !isOwned() && !sp.isCreative()) dev.thievestides.AdmiralJobs.onSunk(sp, cls.faction);
        if (lastAttacker instanceof ServerPlayer sp && cls.isPirate() && !sp.isCreative()) {
            Grudge.add(sp, cls.grudgePoints);
            dev.thievestides.Standing.add(sp, cls.grudgePoints);
            Contracts.onShip(sp, cls);
            Grudge.award(sp, "sink_ship");
            if (cls.isLords()) Grudge.award(sp, "lord_sunk");
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.sunk", shipName()).withStyle(ChatFormatting.GOLD));
        }
    }

    private void dropLoot() {
        ServerLevel level = (ServerLevel) level();
        LootTable table = level.getServer().getLootData().getLootTable(ThievesTides.id("ships/" + cls.id));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withOptionalParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.CHEST);
        for (ItemStack stack : table.getRandomItems(params)) {
            ItemEntity item = new ItemEntity(level, getX() + random.nextGaussian() * 1.5, getY() + 1.0, getZ() + random.nextGaussian() * 1.5, stack);
            item.setDeltaMovement(random.nextGaussian() * 0.1, 0.3, random.nextGaussian() * 0.1);
            item.setExtendedLifetime();
            level.addFreshEntity(item);
        }
    }

    private void tickSinking() {
        int t = sinkingTicks() + 1;
        entityData.set(SINKING, t);
        if (t % 10 == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 30, cls.beam / 2.0, 0.2, cls.length / 3.0, 0.2);
            playSound(SoundEvents.GENERIC_SPLASH, 1.5F, 0.6F);
        }
        if (t > 160) discard();
    }

    private void tickDespawn() {
        if (phase == Phase.SAILING && cls.isLords() && lordsHunt && huntPlayer == null) {
            // she lost her prey: she fades into the fog once nobody sees her
            if (level().getNearestPlayer(this, 160) != null) lonelyTicks = 0;
            else if ((lonelyTicks += 20) > 20 * 30) removeWithCrew();
            return;
        }
        if (phase != Phase.SAILING || cls.isLords()) return;      // the Lord's flagship never sails off on her own
        // Old ambient ships sail away once nobody is watching.
        if (!persistent && age > 24000 && level().getNearestPlayer(this, 96) == null) {
            removeWithCrew();
            return;
        }
        if (level().getNearestPlayer(this, 190) != null) {
            lonelyTicks = 0;
            return;
        }
        lonelyTicks += 20;
        if (lonelyTicks > (persistent && mode != Mode.LEAVE ? 20 * 300 : 20 * 30)) removeWithCrew();
    }

    private void removeWithCrew() {
        for (Entity e : new ArrayList<>(getPassengers())) e.discard();
        discard();
    }

    // ------------------------------------------------------------------ crew

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (passenger instanceof Player) {
            if (!isOwned()) return false;
            int players = 0;
            for (Entity e : getPassengers()) if (e instanceof Player) players++;
            return players < playerBerths() && getPassengers().size() < design().seats.size();
        }
        return passenger instanceof Mob && getPassengers().size() < mobBerths();
    }

    /** Sailors she carries at most: one per post, and as many again standing on her decks (whoever climbed aboard). */
    private int mobBerths() {
        return design().seats.size() * 2;
    }

    /** Where passenger number index stands (design cell): the wheel, the guns, the deck spots, then extra hands on deck. */
    private static BlockPos berth(ShipDesign d, int index) {
        if (index < d.seats.size()) return d.seats.get(index);
        if (d.deckSpots.isEmpty()) return d.seats.get(d.seats.size() - 1);
        return d.deckSpots.get((index - d.seats.size()) % d.deckSpots.size());
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        int index = getPassengers().indexOf(passenger);
        if (index < 0) return;
        List<BlockPos> seats = design().seats;
        int gun = passenger instanceof Player ? gunOf(passenger) : -1;
        // a player at a gun stands behind it; her captain at the wheel
        BlockPos spot = gun >= 0 && gun < design().cannons.size() ? gunnerPost(design(), gun, false)
                : passenger instanceof Player && design().helm != null ? design().helm
                : berth(design(), index);
        Vec3 at = design().local(spot);
        if (index >= seats.size() && !(passenger instanceof Player)) {
            // an extra hand beside the one already standing there
            int k = (index - seats.size()) / Math.max(1, design().deckSpots.size()) + 1;
            at = at.add((k % 2 == 0 ? -0.55 : 0.55) * ((k + 1) / 2), 0.0, 0.0);
        }
        if (index == 0 && passenger instanceof dev.thievestides.entity.SeaLordEntity && spot.equals(design().helm)) {
            // the giant at his wheel: a step back from it, his feet on the deck
            at = at.add(0.0, -design().floorDrop(spot), -0.35);
        }
        Vec3 world = toWorld(at);
        move.accept(passenger, world.x, world.y - sinkingTicks() * 0.05 + arrivalLift(0.0F), world.z);
        if (index == 0 && passenger instanceof Mob living) {
            // The helmsman faces forward.
            living.yBodyRot = getYRot();
            living.setYRot(getYRot());
        }
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isAnchored();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = cls.length / 2.0 + 6;
        ShipDesign d = design();
        return new AABB(getX() - r, getY() - d.draft - 1, getZ() - r, getX() + r, getY() + d.top - d.draft + 8, getZ() + r);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpSteps = 8;
    }

    // ------------------------------------------------------------------ save

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Health", health());
        if (captain != null) {
            tag.putUUID("Captain", captain);
            if (crescentSails()) tag.putBoolean("CrescentSails", true);
            tag.putFloat("Throttle", throttle);
            net.minecraft.nbt.ListTag hold = new net.minecraft.nbt.ListTag();
            for (Map.Entry<Integer, CompoundTag> e : cargo.entrySet()) {
                CompoundTag c = new CompoundTag();
                c.putInt("Index", e.getKey());
                c.put("Data", e.getValue());
                hold.add(c);
            }
            tag.put("Cargo", hold);
            net.minecraft.nbt.ListTag guns = new net.minecraft.nbt.ListTag();
            for (DeckGun g : deckGuns) {
                CompoundTag c = new CompoundTag();
                c.put("Local", net.minecraft.nbt.NbtUtils.writeBlockPos(g.local));
                c.put("State", net.minecraft.nbt.NbtUtils.writeBlockState(g.state));
                if (g.live != null) c.put("Live", net.minecraft.nbt.NbtUtils.writeBlockPos(g.live));
                guns.add(c);
            }
            tag.put("DeckGuns", guns);
        }
        tag.putString("Mode", mode.name());
        tag.putBoolean("Persistent", persistent);
        tag.putBoolean("Raid", raid);
        tag.putInt("Age", age);
        tag.putInt("Fire", fireLevel());
        tag.putBoolean("LootPlaced", lootPlaced);
        if (!taken.isEmpty()) tag.putIntArray("Taken", taken.stream().mapToInt(Integer::intValue).toArray());
        if (captain == null && cls.isLords() && !cargo.isEmpty()) {
            net.minecraft.nbt.ListTag hold = new net.minecraft.nbt.ListTag();
            for (Map.Entry<Integer, CompoundTag> e : cargo.entrySet()) {
                CompoundTag c = new CompoundTag();
                c.putInt("Index", e.getKey());
                c.put("Data", e.getValue());
                hold.add(c);
            }
            tag.put("Cargo", hold);
        }
        tag.putLongArray("Placed", placed);
        tag.putInt("PlacedLayout", placedLayout);
        tag.putInt("MissingGuns", entityData.get(MISSING_GUNS));
        tag.putInt("MissingGunsHi", entityData.get(MISSING_GUNS_HI));
        tag.putInt("MastsDown", entityData.get(MASTS_DOWN));
        tag.putBoolean("PrisonersFreed", prisonersFreed);
        ListTag pris = new ListTag();
        for (UUID id : prisonerIds) pris.add(NbtUtils.createUUID(id));
        tag.put("Prisoners", pris);
        if (huntPlayer != null) tag.putUUID("Hunting", huntPlayer);
        tag.putBoolean("LordsHunt", lordsHunt);
        tag.putInt("LostTicks", lostTicks);
        if (landing != null) tag.put("Landing", NbtUtils.writeBlockPos(landing));
        tag.putInt("BombardShots", bombardShots);
        if (siegeBreach != null && siegeTarget != null) {
            tag.put("SiegeBreach", NbtUtils.writeBlockPos(siegeBreach));
            tag.put("SiegeTarget", NbtUtils.writeBlockPos(siegeTarget));
            tag.putLongArray("SiegeGuns", siegeGuns.stream().mapToLong(BlockPos::asLong).toArray());
            tag.putIntArray("Siege", new int[]{siegeTicks, siegeMin, siegeMax, breachAir, siegeLanding ? 1 : 0, landed ? 1 : 0});
        }
        if (phase == Phase.ANCHORED && anchorOrigin != null) {
            tag.put("AnchorOrigin", NbtUtils.writeBlockPos(anchorOrigin));
            tag.putInt("AnchorRot", anchorRot.ordinal());
            ListTag crew = new ListTag();
            for (UUID id : crewIds) crew.add(NbtUtils.createUUID(id));
            tag.put("Crew", crew);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Health")) entityData.set(HEALTH, tag.getFloat("Health"));
        setCaptain(tag.hasUUID("Captain") ? tag.getUUID("Captain") : null);
        entityData.set(CRESCENT, tag.getBoolean("CrescentSails"));
        throttle = tag.getFloat("Throttle");
        cargo.clear();
        for (Tag t : tag.getList("Cargo", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            cargo.put(c.getInt("Index"), c.getCompound("Data"));
        }
        deckGuns.clear();
        for (Tag t : tag.getList("DeckGuns", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            deckGuns.add(new DeckGun(net.minecraft.nbt.NbtUtils.readBlockPos(c.getCompound("Local")),
                    net.minecraft.nbt.NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), c.getCompound("State")),
                    c.contains("Live") ? net.minecraft.nbt.NbtUtils.readBlockPos(c.getCompound("Live")) : null));
        }
        try {
            mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException e) {
            mode = Mode.WANDER;
        }
        if (mode == Mode.RAID_WAIT || mode == Mode.RAID_APPROACH) mode = Mode.LEAVE;
        persistent = tag.getBoolean("Persistent");
        raid = tag.getBoolean("Raid");
        age = tag.getInt("Age");
        setFire(tag.getInt("Fire"));
        lootPlaced = tag.getBoolean("LootPlaced");
        taken.clear();
        for (int i : tag.getIntArray("Taken")) taken.add(i);
        placed = tag.getLongArray("Placed");
        placedLayout = tag.getInt("PlacedLayout");
        rebuild = tag.contains("AnchorOrigin") && placedLayout != design().layout;
        entityData.set(MISSING_GUNS, tag.getInt("MissingGuns"));
        entityData.set(MISSING_GUNS_HI, tag.getInt("MissingGunsHi"));
        entityData.set(MASTS_DOWN, tag.getInt("MastsDown"));
        prisonersFreed = tag.getBoolean("PrisonersFreed");
        prisonerIds.clear();
        for (Tag t : tag.getList("Prisoners", Tag.TAG_INT_ARRAY)) prisonerIds.add(NbtUtils.loadUUID(t));
        if (tag.hasUUID("Hunting")) huntPlayer = tag.getUUID("Hunting");
        lordsHunt = tag.getBoolean("LordsHunt");
        lostTicks = tag.getInt("LostTicks");
        if (tag.contains("Landing")) landing = NbtUtils.readBlockPos(tag.getCompound("Landing"));
        bombardShots = tag.getInt("BombardShots");
        if (tag.contains("SiegeBreach")) {
            siegeBreach = NbtUtils.readBlockPos(tag.getCompound("SiegeBreach"));
            siegeTarget = NbtUtils.readBlockPos(tag.getCompound("SiegeTarget"));
            siegeGuns.clear();
            for (long l : tag.getLongArray("SiegeGuns")) siegeGuns.add(BlockPos.of(l));
            int[] s = tag.getIntArray("Siege");
            if (s.length >= 6) {
                siegeTicks = s[0];
                siegeMin = s[1];
                siegeMax = s[2];
                breachAir = s[3];
                siegeLanding = s[4] != 0;
                landed = s[5] != 0;
            }
        }
        if (tag.contains("AnchorOrigin")) {
            anchorOrigin = NbtUtils.readBlockPos(tag.getCompound("AnchorOrigin"));
            anchorRot = Rotation.values()[Mth.clamp(tag.getInt("AnchorRot"), 0, 3)];
            crewIds.clear();
            for (Tag t : tag.getList("Crew", Tag.TAG_INT_ARRAY)) crewIds.add(NbtUtils.loadUUID(t));
            phase = Phase.ANCHORED;
            entityData.set(ANCHORED, true);
            if (!level().isClientSide) register(true);
        }
    }
}
