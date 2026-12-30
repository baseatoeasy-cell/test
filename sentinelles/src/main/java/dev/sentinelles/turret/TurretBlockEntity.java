package dev.sentinelles.turret;

import com.mojang.authlib.GameProfile;
import dev.sentinelles.config.SConfig;
import dev.sentinelles.entity.MortarShell;
import dev.sentinelles.item.UpgradeItem;
import dev.sentinelles.menu.TurretMenu;
import dev.sentinelles.registry.ModBlocks;
import dev.sentinelles.registry.ModDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Brain of every turret.
 * <p>
 * Server side: finds a target every few ticks (not every tick), keeps it while it stays valid, fires when the
 * cooldown is over and the turret has ammunition / fuel / energy. Hitscan weapons (gatling, flak, tesla, frost,
 * sculk) create no entity at all; only the crossbow (arrows) and the mortar (shells) spawn projectiles.
 * <p>
 * Client side: only the head animation and the shot effects. The server sends the current target's id when it
 * changes (block update) and one block event per shot.
 */
public class TurretBlockEntity extends BlockEntity implements MenuProvider {

    // ---- block events (server -> clients), parameter = entity id
    public static final int EVENT_SHOT = 1;
    public static final int EVENT_CHAIN = 2;
    public static final int EVENT_FLAK = 3;
    public static final int EVENT_SONIC = 4;
    public static final int EVENT_CHARGE = 5;
    public static final int EVENT_HEAL = 6;

    /** Heliorite: pulses on one target before the beam is at its strongest, and how many times stronger it is then. */
    public static final int FOCUS_MAX = 10;
    public static final float FOCUS_POWER = 3.0F;

    // ---- status shown in the menu
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_NO_AMMO = 2;
    public static final int STATUS_NO_ENERGY = 3;
    public static final int STATUS_OVERHEATED = 4;
    public static final int STATUS_REDSTONE = 5;
    public static final int STATUS_DISABLED = 6;
    public static final int STATUS_CHARGING = 7;
    public static final int STATUS_NO_FUEL = 8;

    // ---- synced menu data
    public static final int DATA_FLAGS = 0;
    public static final int DATA_PRIORITY = 1;
    public static final int DATA_REDSTONE = 2;
    public static final int DATA_ENERGY_PERMILLE = 3;
    public static final int DATA_ENERGY_K = 4;
    public static final int DATA_HEAT = 5;
    public static final int DATA_CHARGES = 6;
    public static final int DATA_STATUS = 7;
    public static final int DATA_AMMO = 8;
    public static final int DATA_BURN_PERMILLE = 9;
    public static final int DATA_FUEL = 10;
    public static final int DATA_COUNT = 11;

    public static final int MAX_HEAT = 100;
    private static final int HEAT_RESUME = 30;
    private static final int SCULK_CHARGE_TICKS = 34;
    private static final int TESLA_CHAIN = 4;
    public static final String TURRET_PROJECTILE_TAG = "sentinelles_turret";
    public static final String TURRET_OWNER_TAG = "sentinelles_owner";
    /** Gets the kill credit (XP, equipment, player loot) when the turret's owner is offline. */
    private static final GameProfile KILL_CREDIT_PROFILE =
            new GameProfile(UUID.fromString("5e471e11-e5c0-4d1e-9a7a-7e5e471e11e5"), "[Sentinelles]");
    public static final double ARROW_SPEED = 3.0;
    private static final double SHELL_MAX_SPEED = 8.0;
    private static final double[] MORTAR_ANGLES = {75.0, 68.0, 81.0, 60.0};

    private final TurretType type;
    private final TurretInventory inventory;
    private final TurretEnergy energy;
    private final IItemHandler automationInput;
    private LazyOptional<IItemHandler> itemCap;
    private LazyOptional<IEnergyStorage> energyCap;

    // ---- owner
    @Nullable
    private UUID owner;
    private String ownerName = "";

    // ---- settings (menu)
    private boolean targetHostile = true;
    private boolean targetPassive = false;
    private boolean targetPlayers = false;
    private TargetPriority priority = TargetPriority.CLOSEST;
    private RedstoneMode redstone = RedstoneMode.IGNORE;

    // ---- server state
    private int cooldown;
    private int scanTimer;
    private int idleScans;
    private int heat;
    private boolean overheated;
    private int charges;
    private int chargeTicks;
    private int burnTicks;
    private int burnTotal = 1;
    private boolean powered;
    private int status;
    @Nullable
    private LivingEntity target;
    private int rangeModules;
    private int speedModules;
    private int damageModules;
    private int efficiencyModules;

    // ---- synced to clients
    private int syncedTargetId = -1;
    private boolean syncedLoaded;

    // ---- heliorite: what the beam has gathered (server)
    private int focus;
    private int focusId = -1;
    private long focusTime;

    // ---- client animation (degrees)
    public float yaw;
    public float pitch;
    public float prevYaw;
    public float prevPitch;
    public int recoil;
    private int lastChainId = -1;
    /** Client: ballista (ticks since the last bolt, ticks to draw the next), heliorite (beam and ring). */
    public int sinceShot = 200;
    public int drawTicks = 36;
    public int beamTicks;
    public int beamFocus;
    private int beamId = -1;
    public float spin;
    public float prevSpin;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_FLAGS -> (targetHostile ? 1 : 0) | (targetPassive ? 2 : 0) | (targetPlayers ? 4 : 0)
                        | (SConfig.allowPlayerTargeting() ? 8 : 0);
                case DATA_PRIORITY -> priority.ordinal();
                case DATA_REDSTONE -> redstone.ordinal();
                case DATA_ENERGY_PERMILLE -> energy.getMaxEnergyStored() <= 0 ? 0
                        : (int) (1000L * energy.getEnergyStored() / energy.getMaxEnergyStored());
                case DATA_ENERGY_K -> energy.getEnergyStored() / 1000;
                case DATA_HEAT -> type.focuses() ? focus * 100 / FOCUS_MAX : heat;
                case DATA_CHARGES -> Math.min(charges, Short.MAX_VALUE);
                case DATA_STATUS -> status;
                case DATA_AMMO -> inventory.countAmmo();
                case DATA_BURN_PERMILLE -> burnTicks <= 0 ? 0 : (int) Math.min(1000, 1000L * burnTicks / Math.max(1, burnTotal));
                case DATA_FUEL -> inventory.countFuel();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // read-only: the server is the authority, the menu buttons go through clickMenuButton
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public TurretBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TURRET_ENTITY.get(), pos, state);
        this.type = state.getBlock() instanceof TurretBlock block ? block.type() : TurretType.CROSSBOW;
        this.inventory = new TurretInventory(type, this::onInventoryChanged);
        this.energy = new TurretEnergy(Math.max(1, type.energyCapacity()), this::setChanged);
        this.automationInput = new AutomationInput(inventory);
        this.itemCap = LazyOptional.of(() -> automationInput);
        this.energyCap = LazyOptional.of(() -> energy);
        this.scanTimer = (int) (Math.abs(pos.asLong()) % 10); // spreads the scans of many turrets over ticks
    }

    // =================================================================== accessors

    public TurretType type() {
        return type;
    }

    public TurretInventory inventory() {
        return inventory;
    }

    public ContainerData data() {
        return data;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public void setOwner(@Nullable UUID id, String name) {
        this.owner = id;
        this.ownerName = name == null ? "" : name;
        setChanged();
        syncToClients();
    }

    private void onInventoryChanged() {
        rangeModules = inventory.countUpgrades(UpgradeItem.Kind.RANGE);
        speedModules = inventory.countUpgrades(UpgradeItem.Kind.SPEED);
        damageModules = inventory.countUpgrades(UpgradeItem.Kind.DAMAGE);
        efficiencyModules = inventory.countUpgrades(UpgradeItem.Kind.EFFICIENCY);
        setChanged();
        if (type == TurretType.BALLISTA && syncedLoaded != inventory.countAmmo() > 0) {
            syncedLoaded = !syncedLoaded;
            syncToClients();
        }
    }

    // ---- effective stats (config x modules)

    public double range() {
        return SConfig.range(type) * (1.0 + 0.2 * rangeModules);
    }

    public int cooldownTicks() {
        return Math.max(1, (int) Math.round(SConfig.cooldown(type) * Math.pow(0.8, speedModules)));
    }

    public float damage() {
        return (float) (SConfig.damage(type) * (1.0 + 0.25 * damageModules));
    }

    private int energyCost() {
        return (int) Math.ceil(SConfig.energyPerShot(type) * Math.pow(0.75, efficiencyModules));
    }

    /** Powered item turrets (aquatic): enough FE for one more shot? */
    private boolean hasPower() {
        return !type.needsPower() || type.usesEnergy() || energy.has(energyCost());
    }

    // =================================================================== access / allies

    /** Can this player open, configure and break the turret? */
    public boolean canAccess(Player player) {
        if (owner == null || !SConfig.protect()) {
            return true;
        }
        if (player.getUUID().equals(owner)) {
            return true;
        }
        if (SConfig.opsBypass() && player.hasPermissions(2)) {
            return true;
        }
        PlayerTeam team = ownerTeam();
        return team != null && team.getPlayers().contains(player.getGameProfile().getName());
    }

    @Nullable
    private PlayerTeam ownerTeam() {
        if (level == null || ownerName.isEmpty()) {
            return null;
        }
        return level.getScoreboard().getPlayersTeam(ownerName);
    }

    private boolean isAllyUuid(UUID id) {
        if (id.equals(owner)) {
            return true;
        }
        PlayerTeam team = ownerTeam();
        if (team == null || !(level instanceof ServerLevel server)) {
            return false;
        }
        String name = TurretRules.nameOf(server.getServer(), id);
        return name != null && team.getPlayers().contains(name);
    }

    /** Owner, players of the owner's team, their pets / recruits / summons, and entities in the owner's team. */
    public boolean isAlly(Entity entity) {
        if (owner == null) {
            return false;
        }
        if (entity instanceof Player player) {
            if (player.getUUID().equals(owner)) {
                return true;
            }
            PlayerTeam team = ownerTeam();
            return team != null && team.getPlayers().contains(player.getGameProfile().getName());
        }
        UUID petOwner = TurretRules.ownerOf(entity);
        if (petOwner != null && isAllyUuid(petOwner)) {
            return true;
        }
        PlayerTeam team = ownerTeam();
        return team != null && entity.getTeam() == team;
    }

    /** The menu's switches decide what is a target. Allies are never targets. Range is not checked here. */
    public boolean isValidTarget(LivingEntity entity) {
        if (!entity.isAlive() || entity.isRemoved() || entity.isSpectator() || TurretRules.isIgnored(entity)) {
            return false;
        }
        if (isAlly(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            if (player.isCreative() || !targetPlayers || !SConfig.allowPlayerTargeting()) {
                return false;
            }
        } else if (TurretRules.isHostile(entity)) {
            if (!targetHostile) {
                return false;
            }
        } else if (!targetPassive) {
            return false;
        }
        if (type == TurretType.FLAK) {
            return TurretRules.isFlying(entity);
        }
        if (type == TurretType.AQUATIC) {
            return TurretRules.isInWater(entity);
        }
        if (type == TurretType.MORTAR) {
            return !entity.isUnderWater(); // shells explode on the water surface
        }
        if (type == TurretType.FLAMETHROWER) {
            // no energy wasted on what cannot burn
            return !entity.fireImmune() && !entity.hasEffect(MobEffects.FIRE_RESISTANCE) && !entity.isInWaterOrBubble();
        }
        return true;
    }

    // =================================================================== menu buttons

    public void handleButton(int id) {
        switch (id) {
            case 0 -> targetHostile = !targetHostile;
            case 1 -> targetPassive = !targetPassive;
            case 2 -> targetPlayers = !targetPlayers;
            case 3 -> priority = priority.next();
            case 4 -> redstone = redstone.next();
            default -> {
                return;
            }
        }
        clearTarget();
        scanTimer = 1;
        setChanged();
    }

    // =================================================================== geometry

    /** Where the turret is attached: floor (UP), ceiling (DOWN) or a wall. */
    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(TurretBlock.FACING) ? state.getValue(TurretBlock.FACING) : Direction.UP;
    }

    /** Center of the head (rotation point), in world coordinates, wherever the turret is attached. */
    public Vec3 pivot() {
        Vec3 local = TurretOrientation.localToBlock(facing(), 0.5, type.pivotY(), 0.5);
        return new Vec3(worldPosition.getX() + local.x, worldPosition.getY() + local.y, worldPosition.getZ() + local.z);
    }

    /** Where mortar shells leave the tube: above the head, away from the support block. */
    private Vec3 shellStart() {
        return pivot().add(TurretOrientation.up(facing()).scale(0.6));
    }

    private static Vec3 aimPoint(Entity entity) {
        return new Vec3(entity.getX(), entity.getY(0.5), entity.getZ());
    }

    private boolean canSee(LivingEntity entity) {
        if (!type.needsLineOfSight() || level == null) {
            return true;
        }
        Vec3 from = pivot();
        Vec3 to = aimPoint(entity);
        Vec3 start = from.add(to.subtract(from).normalize().scale(0.8));
        if (clear(start, to, entity)) {
            return true;
        }
        return clear(start, entity.getEyePosition(), entity);
    }

    /**
     * Hitscan turrets see and shoot through glass (VISUAL shapes: glass has none), so a base can keep its windows.
     * The crossbow fires real arrows, which glass stops: it needs a free path (COLLIDER shapes).
     */
    private boolean clear(Vec3 from, Vec3 to, Entity entity) {
        ClipContext.Block mode = type == TurretType.CROSSBOW || type == TurretType.BALLISTA ? ClipContext.Block.COLLIDER : ClipContext.Block.VISUAL;
        // only the aquatic turret sees (and shoots) through water
        ClipContext.Fluid fluid = type == TurretType.AQUATIC ? ClipContext.Fluid.NONE : ClipContext.Fluid.ANY;
        return level.clip(new ClipContext(from, to, mode, fluid, entity)).getType() == HitResult.Type.MISS;
    }

    private boolean inRange(LivingEntity entity) {
        Vec3 pivot = pivot();
        double max = range();
        if (type == TurretType.MORTAR) {
            double dx = entity.getX() - pivot.x;
            double dz = entity.getZ() - pivot.z;
            double horizontal = dx * dx + dz * dz;
            double dy = entity.getY() - pivot.y;
            double min = type.minRange();
            return horizontal <= max * max && horizontal >= min * min && dy <= type.maxHeightAbove() && dy >= -max;
        }
        return entity.distanceToSqr(pivot) <= max * max;
    }

    private AABB searchBox() {
        Vec3 c = pivot();
        double range = range();
        double up = type == TurretType.MORTAR ? Math.max(range, type.maxHeightAbove()) : range;
        return new AABB(c.x - range, c.y - range, c.z - range, c.x + range, c.y + up, c.z + range);
    }

    // =================================================================== firing solutions ("sure to hit")

    /**
     * A shot is only taken when it will hit: hitscan turrets need a clear line (glass is see-through),
     * arrows and shells need a free trajectory (no block, no bystander) that ends on the target.
     * Returns the launch velocity for projectiles, Vec3.ZERO for hitscan, or null when the shot would miss.
     */
    @Nullable
    private Vec3 firingSolution(LivingEntity entity) {
        return switch (type) {
            case CROSSBOW, BALLISTA -> arrowSolution(entity);
            case MORTAR -> mortarSolution(entity);
            default -> canSee(entity) ? Vec3.ZERO : null;
        };
    }

    @Nullable
    private Vec3 arrowSolution(LivingEntity entity) {
        Vec3 from = pivot();
        Vec3 aim = aimPoint(entity);
        Vec3 velocity = null;
        // two passes: aim, then lead the target by the flight time
        for (int pass = 0; pass < 2; pass++) {
            Vec3 point = aim;
            if (velocity != null) {
                double ticks = aim.distanceTo(from) / ARROW_SPEED;
                point = aim.add(entity.getDeltaMovement().multiply(ticks, 0.0, ticks));
            }
            Vec3 v = Ballistics.solveFixedSpeed(from, point, ARROW_SPEED, Ballistics.ARROW_GRAVITY);
            if (v == null) {
                return null;
            }
            velocity = v;
        }
        Vec3 start = from.add(velocity.normalize().scale(0.9));
        List<Vec3> path = Ballistics.path(start, velocity, Ballistics.ARROW_GRAVITY, aim.y - 4.0, range() + 4.0);
        return pathHits(path, entity, 0.0) ? velocity : null;
    }

    @Nullable
    private Vec3 mortarSolution(LivingEntity entity) {
        Vec3 from = shellStart();
        Vec3 aim = entity.position();
        double radius = shellRadius();
        for (double degrees : MORTAR_ANGLES) {
            double angle = Math.toRadians(degrees);
            Vec3 v = Ballistics.solveFixedAngle(from, aim, angle, Ballistics.SHELL_GRAVITY, SHELL_MAX_SPEED);
            if (v == null) {
                continue;
            }
            // lead a moving target by the flight time
            List<Vec3> first = Ballistics.path(from, v, Ballistics.SHELL_GRAVITY, aim.y, range() * 2);
            int ticks = first.size();
            Vec3 led = aim.add(entity.getDeltaMovement().multiply(ticks, 0.0, ticks));
            Vec3 refined = Ballistics.solveFixedAngle(from, led, angle, Ballistics.SHELL_GRAVITY, SHELL_MAX_SPEED);
            if (refined != null) {
                v = refined;
            }
            List<Vec3> path = Ballistics.path(from, v, Ballistics.SHELL_GRAVITY, led.y, range() * 2);
            if (pathHits(path, entity, Math.max(1.5, radius * 0.7))) {
                return v;
            }
        }
        return null;
    }

    /**
     * Walks the trajectory: true if it reaches the target (its hitbox, or within {@code blastRadius} of it for a
     * shell) before a block or a bystander. Bystanders are any living entity that is not a valid target.
     */
    private boolean pathHits(List<Vec3> path, LivingEntity entity, double blastRadius) {
        if (level == null) {
            return false;
        }
        AABB targetBox = entity.getBoundingBox().inflate(0.3);
        AABB whole = new AABB(path.get(0), path.get(0));
        for (Vec3 p : path) {
            whole = whole.minmax(new AABB(p, p));
        }
        List<LivingEntity> bystanders = level.getEntitiesOfClass(LivingEntity.class, whole.inflate(1.0),
                e -> e != entity && e.isAlive() && !e.isSpectator() && !isValidTarget(e));
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1);
            Vec3 b = path.get(i);
            Vec3 end = b;
            // water stops arrows and makes shells explode: it counts as an obstacle
            HitResult block = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
            boolean blocked = block.getType() != HitResult.Type.MISS;
            if (blocked) {
                end = block.getLocation();
            }
            if (targetBox.contains(a) || targetBox.clip(a, end).isPresent()) {
                return true;
            }
            for (LivingEntity other : bystanders) {
                AABB box = other.getBoundingBox().inflate(0.3);
                if (box.contains(a) || box.clip(a, end).isPresent()) {
                    return false; // an ally or a bystander is in the way
                }
            }
            if (blocked) {
                return blastRadius > 0 && end.distanceTo(entity.position()) <= blastRadius;
            }
        }
        if (blastRadius > 0) {
            return path.get(path.size() - 1).distanceTo(entity.position()) <= blastRadius + 1.0;
        }
        return false;
    }

    private float shellRadius() {
        return 3.0F + 0.5F * damageModules;
    }

    // =================================================================== server tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, TurretBlockEntity turret) {
        if (level instanceof ServerLevel server) {
            turret.tickServer(server);
        }
    }

    private void tickServer(ServerLevel level) {
        if (cooldown > 0) {
            cooldown--;
        }
        if (heat > 0) {
            heat--;
            if (overheated && heat <= HEAT_RESUME) {
                overheated = false;
            }
        }
        if (level.getGameTime() % 5 == 0) {
            powered = level.hasNeighborSignal(worldPosition);
        }
        if (!SConfig.enabled(type)) {
            status = STATUS_DISABLED;
            clearTarget();
            return;
        }
        if (!redstone.allows(powered)) {
            status = STATUS_REDSTONE;
            chargeTicks = 0;
            clearTarget();
            return;
        }
        if (type.isSupport()) {
            tickSupport(level);
            return;
        }

        if (target != null && !(target.level() == level && isValidTarget(target) && inRange(target))) {
            clearTarget();
        }
        if (target == null && --scanTimer <= 0) {
            acquireTarget(level);
            int interval = SConfig.scanInterval();
            scanTimer = target == null && idleScans >= 6 ? interval * 2 : interval;
        }
        if (target == null) {
            chargeTicks = 0;
            if (focus > 0 && level.getGameTime() - focusTime > 40) {
                focus = 0;
            }
            status = idleStatus();
            return;
        }

        if (type == TurretType.SCULK && chargeTicks > 0) {
            if (--chargeTicks == 0) {
                fireSculk(level, target);
            }
            return;
        }
        if (overheated) {
            status = STATUS_OVERHEATED;
            return;
        }
        if (!hasResource()) {
            status = type.usesEnergy() ? STATUS_NO_ENERGY : STATUS_NO_AMMO;
            return;
        }
        if (!hasPower()) {
            status = STATUS_NO_ENERGY;
            return;
        }
        // mechanical turrets burn fuel every tick they spend in combat
        if (!burnFuel()) {
            status = STATUS_NO_FUEL;
            return;
        }
        if (cooldown > 0) {
            return;
        }
        Vec3 solution = firingSolution(target);
        if (solution == null) {
            // no sure shot on this target right now: look for another one soon, do not waste ammunition
            clearTarget();
            scanTimer = Math.min(scanTimer, 4);
            return;
        }

        status = STATUS_ACTIVE;
        cooldown = cooldownTicks();
        switch (type) {
            case CROSSBOW -> fireCrossbow(level, target, solution);
            case GATLING -> fireGatling(level, target);
            case MORTAR -> fireMortar(level, target, solution);
            case FLAK -> fireFlak(level, target);
            case AQUATIC -> fireAquatic(level, target);
            case FLAMETHROWER -> fireFlames(level, target);
            case TESLA -> fireTesla(level, target);
            case FROST -> fireFrost(level, target);
            case HELIORITE -> fireSun(level, target);
            case BALLISTA -> fireBallista(level, target, solution);
            case SCULK -> {
                chargeTicks = SCULK_CHARGE_TICKS;
                status = STATUS_CHARGING;
                level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_CHARGE, target.getId());
                playSound(SoundEvents.WARDEN_SONIC_CHARGE, 1.5F, 1.0F);
            }
            default -> {
            }
        }
    }

    /** Status of a turret without target: keeps showing what is missing, if anything. */
    private int idleStatus() {
        if (overheated) {
            return STATUS_OVERHEATED;
        }
        if (type.needsPower() && !energy.has(energyCost())) {
            return STATUS_NO_ENERGY;
        }
        if (type.usesItems() && type.resource() != TurretType.Resource.ARCANE && inventory.countAmmo() == 0) {
            return STATUS_NO_AMMO;
        }
        if (SConfig.fuelPerTick(type) > 0 && burnTicks <= 0 && inventory.countFuel() == 0) {
            return STATUS_NO_FUEL;
        }
        return STATUS_IDLE;
    }

    private void acquireTarget(ServerLevel level) {
        Vec3 center = pivot();
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox(),
                e -> isValidTarget(e) && inRange(e));
        if (candidates.isEmpty()) {
            idleScans++;
            return;
        }
        candidates.sort(priority.comparator(center));
        int checks = 0;
        for (LivingEntity candidate : candidates) {
            if (checks++ >= 8) {
                break;
            }
            if (firingSolution(candidate) != null) {
                setTarget(candidate);
                idleScans = 0;
                return;
            }
        }
        idleScans++;
    }

    private void setTarget(@Nullable LivingEntity entity) {
        target = entity;
        int id = entity == null ? -1 : entity.getId();
        if (id != syncedTargetId) {
            syncedTargetId = id;
            syncToClients();
        }
    }

    private void clearTarget() {
        if (target != null || syncedTargetId != -1) {
            setTarget(null);
        }
    }

    // =================================================================== resources

    private boolean hasResource() {
        return switch (type.resource()) {
            case ENERGY -> energy.has(energyCost());
            case ARCANE -> refuel() >= SConfig.cost(type);
            default -> inventory.countAmmo() >= Math.max(1, SConfig.cost(type));
        };
    }

    /** One tick of combat for a fuel-burning turret. False when there is nothing left to burn. */
    private boolean burnFuel() {
        int rate = SConfig.fuelPerTick(type);
        if (rate <= 0) {
            return true;
        }
        while (burnTicks < rate) {
            int time = inventory.burnOneFuel();
            if (time <= 0) {
                return false;
            }
            burnTicks += time;
            burnTotal = Math.max(1, burnTicks);
        }
        burnTicks -= rate;
        setChanged();
        return true;
    }

    /** Burns arcane fuel items into charges until there are enough for one shot. */
    private int refuel() {
        int cost = SConfig.cost(type);
        while (charges < cost) {
            ItemStack fuel = inventory.peekAmmo();
            if (fuel.isEmpty()) {
                break;
            }
            int value = TurretType.arcaneValue(fuel);
            if (inventory.consumeAmmo(1) == 0) {
                break;
            }
            charges += Math.max(1, value);
            setChanged();
        }
        return charges;
    }

    private void consume() {
        if (type.needsPower() && !type.usesEnergy()) {
            energy.use(energyCost());
        }
        switch (type.resource()) {
            case ENERGY -> energy.use(energyCost());
            case ARCANE -> {
                if (!saveByEfficiency()) {
                    charges = Math.max(0, charges - SConfig.cost(type));
                    setChanged();
                }
            }
            default -> {
                int cost = Math.max(1, SConfig.cost(type));
                int used = 0;
                for (int i = 0; i < cost; i++) {
                    if (!saveByEfficiency()) {
                        used++;
                    }
                }
                inventory.consumeAmmo(used);
            }
        }
        if (type.usesHeat()) {
            heat += (int) Math.ceil(SConfig.heatPerShot() * Math.pow(0.8, efficiencyModules));
            if (heat >= MAX_HEAT) {
                heat = MAX_HEAT;
                overheated = true;
                playSound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 1.2F);
            }
        }
    }

    private boolean saveByEfficiency() {
        return efficiencyModules > 0 && level != null
                && level.random.nextDouble() < 1.0 - Math.pow(0.75, efficiencyModules);
    }

    // =================================================================== damage

    /** Turret damage with the boss rule, the "count as player kill" rule and no invulnerability frames. */
    public boolean hurt(LivingEntity victim, float amount, ResourceKey<DamageType> damageType) {
        if (level == null || amount <= 0) {
            return false;
        }
        float dealt = amount;
        dealt *= (float) bossFactor(victim);
        Player credit = level instanceof ServerLevel server ? killCredit(server, victim, owner) : null;
        Vec3 motion = victim.getDeltaMovement();
        victim.invulnerableTime = 0;
        boolean hurt = victim.hurt(ModDamage.source(level, damageType, credit), dealt);
        if (credit != null) {
            victim.setDeltaMovement(motion); // no knockback toward the (possibly far away) credited player
            calm(victim, credit);
        }
        return hurt;
    }

    /** What this victim takes of a blow: all of it, or the bosses' part (less still from the two turrets of Behemoon). */
    private double bossFactor(LivingEntity victim) {
        return !countsAsBoss(victim) ? 1 : SConfig.bossMultiplier() * (TurretRules.isTrueBoss(victim) ? type.bossShare() : 1);
    }

    /** The turrets made of Behemoon's materials strike its large common creatures at full strength; bosses never. */
    private boolean countsAsBoss(LivingEntity victim) {
        return TurretRules.isBoss(victim) && !(type.fromBehemoon() && victim.getType().is(dev.sentinelles.registry.ModTags.FULL_DAMAGE));
    }

    /**
     * The player a turret hit is credited to, so that the victim drops its XP, its equipment and its player-only
     * loot when it dies: the owner if online, otherwise a fake player. Null for player victims (PvP rules apply
     * normally) or when the config turns this off.
     */
    @Nullable
    public static Player killCredit(ServerLevel level, LivingEntity victim, @Nullable UUID owner) {
        if (!SConfig.killsDropXp() || victim instanceof Player) {
            return null;
        }
        Player credit = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        return credit != null ? credit : FakePlayerFactory.get(level, KILL_CREDIT_PROFILE);
    }

    /** The victim must not start hunting the credited player (who may be far away, or fake). */
    public static void calm(LivingEntity victim, Entity credit) {
        if (victim.getLastHurtByMob() == credit) {
            victim.setLastHurtByMob(null);
        }
        if (victim instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == credit) {
            mob.setTarget(null);
        }
        if (victim instanceof net.minecraft.world.entity.NeutralMob neutral && credit.getUUID().equals(neutral.getPersistentAngerTarget())) {
            neutral.stopBeingAngry();
        }
    }

    /** Test / debug helper: why this entity is or is not shot. */
    public String explain(LivingEntity entity) {
        Vec3 from = pivot();
        Vec3 to = aimPoint(entity);
        Vec3 start = from.add(to.subtract(from).normalize().scale(0.8));
        ClipContext.Block mode = type == TurretType.CROSSBOW || type == TurretType.BALLISTA ? ClipContext.Block.COLLIDER : ClipContext.Block.VISUAL;
        ClipContext.Fluid fluid = type == TurretType.AQUATIC ? ClipContext.Fluid.NONE : ClipContext.Fluid.ANY;
        net.minecraft.world.phys.BlockHitResult hit = level.clip(new ClipContext(start, to, mode, fluid, entity));
        String los = hit.getType() == HitResult.Type.MISS ? "clear"
                : "blocked by " + level.getBlockState(hit.getBlockPos()) + " at " + hit.getBlockPos() + " (turret " + worldPosition + ")";
        return "valid=" + isValidTarget(entity) + " inRange=" + inRange(entity) + " sees=" + canSee(entity)
                + " solution=" + (firingSolution(entity) != null) + " los=" + los;
    }

    // =================================================================== weapons

    private void fireCrossbow(ServerLevel level, LivingEntity victim, Vec3 velocity) {
        ItemStack ammo = inventory.peekAmmo();
        double speed = ARROW_SPEED;
        Vec3 dir = velocity.normalize();
        Vec3 spawn = pivot().add(dir.scale(0.9));

        Player credit = killCredit(level, victim, owner);
        AbstractArrow arrow;
        if (ammo.is(Items.SPECTRAL_ARROW)) {
            arrow = new SpectralArrow(net.minecraft.world.entity.EntityType.SPECTRAL_ARROW, level) {
                @Override
                protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hit) {
                    super.onHitEntity(hit);
                    calmAfterArrow(hit, credit);
                }
            };
        } else {
            Arrow plain = new Arrow(net.minecraft.world.entity.EntityType.ARROW, level) {
                @Override
                protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hit) {
                    super.onHitEntity(hit);
                    calmAfterArrow(hit, credit);
                }
            };
            if (ammo.is(Items.TIPPED_ARROW)) {
                plain.setEffectsFromItem(ammo);
            }
            arrow = plain;
        }
        arrow.setPos(spawn.x, spawn.y, spawn.z);
        if (credit != null) {
            arrow.setOwner(credit); // the arrow's damage is credited to a player: XP and loot drop
        }
        float dmg = damage();
        if (TurretRules.isBoss(victim)) {
            dmg *= (float) SConfig.bossMultiplier();
        }
        arrow.setBaseDamage(dmg / speed);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.getPersistentData().putBoolean(TURRET_PROJECTILE_TAG, true);
        if (owner != null) {
            arrow.getPersistentData().putUUID(TURRET_OWNER_TAG, owner);
        }
        arrow.shoot(dir.x, dir.y, dir.z, (float) speed, 0.0F);
        level.addFreshEntity(arrow);

        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.CROSSBOW_SHOOT, 1.0F, 1.0F + level.random.nextFloat() * 0.2F);
    }

    private static void calmAfterArrow(net.minecraft.world.phys.EntityHitResult hit, @Nullable Player credit) {
        if (credit != null && hit.getEntity() instanceof LivingEntity living) {
            calm(living, credit);
        }
    }

    private void fireGatling(ServerLevel level, LivingEntity victim) {
        hurt(victim, damage(), ModDamage.TURRET);
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.45F, 1.7F + level.random.nextFloat() * 0.3F);
    }

    private void fireMortar(ServerLevel level, LivingEntity victim, Vec3 velocity) {
        Vec3 from = shellStart();
        MortarShell shell = new MortarShell(level, from.x, from.y, from.z);
        shell.configure(worldPosition, damage(), shellRadius());
        shell.setDeltaMovement(velocity);
        level.addFreshEntity(shell);

        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.GENERIC_EXPLODE, 0.5F, 1.6F);
    }

    private void fireFlak(ServerLevel level, LivingEntity victim) {
        float dmg = damage();
        hurt(victim, dmg, ModDamage.TURRET);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(3.0),
                e -> e != victim && isValidTarget(e))) {
            hurt(near, dmg * 0.6F, ModDamage.TURRET);
        }
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_FLAK, victim.getId());
        playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.8F, 0.8F);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                0.5F * SConfig.volume(), 1.4F);
    }

    private void fireAquatic(ServerLevel level, LivingEntity victim) {
        if (hurt(victim, damage(), ModDamage.TURRET)) {
            // the harpoon drags its victim a little toward the turret
            Vec3 pull = pivot().subtract(victim.position()).normalize().scale(0.35);
            victim.push(pull.x, pull.y * 0.5, pull.z);
            victim.hurtMarked = true;
        }
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.TRIDENT_THROW, 1.0F, 1.2F);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.BLOCKS,
                0.8F * SConfig.volume(), 1.0F);
    }

    /**
     * A 20 degree cone of fire toward the target: burns every valid target in it. Only entities are set on fire
     * (setSecondsOnFire); the turret never places a fire block, so nothing in the world can catch fire.
     */
    private void fireFlames(ServerLevel level, LivingEntity victim) {
        Vec3 from = pivot();
        Vec3 dir = aimPoint(victim).subtract(from).normalize();
        double range = range();
        double cone = Math.cos(Math.toRadians(20));
        float dmg = damage();
        int seconds = 4 + damageModules;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(range),
                this::isValidTarget)) {
            Vec3 to = aimPoint(e).subtract(from);
            if (to.length() > range) {
                continue;
            }
            if (e != victim && (to.normalize().dot(dir) < cone || !canSee(e))) {
                continue;
            }
            if (hurt(e, dmg, ModDamage.TURRET_FIRE) && !e.isInWaterRainOrBubble()) {
                e.setSecondsOnFire(seconds);
            }
        }
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        if (level.random.nextInt(3) == 0) {
            playSound(SoundEvents.FIRECHARGE_USE, 0.5F, 0.6F + level.random.nextFloat() * 0.2F);
        }
        playSound(SoundEvents.FIRE_AMBIENT, 1.0F, 1.6F);
    }

    private void fireTesla(ServerLevel level, LivingEntity first) {
        float dmg = damage();
        Set<LivingEntity> hit = new HashSet<>();
        LivingEntity current = first;
        for (int i = 0; i < TESLA_CHAIN && current != null; i++) {
            hit.add(current);
            hurt(current, dmg, ModDamage.TURRET);
            level.blockEvent(worldPosition, getBlockState().getBlock(), i == 0 ? EVENT_SHOT : EVENT_CHAIN, current.getId());
            dmg *= 0.8F;
            LivingEntity from = current;
            current = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity next : level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(5.0),
                    e -> !hit.contains(e) && isValidTarget(e))) {
                double d = next.distanceToSqr(from);
                if (d < best) {
                    best = d;
                    current = next;
                }
            }
        }
        consume();
        playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.6F + level.random.nextFloat() * 0.3F);
    }

    private void fireFrost(ServerLevel level, LivingEntity victim) {
        hurt(victim, damage(), ModDamage.TURRET);
        int duration = 60 + 20 * damageModules;
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(2.5),
                e -> e == victim || isValidTarget(e))) {
            near.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 2));
            if (near.canFreeze()) {
                near.setTicksFrozen(Math.max(near.getTicksFrozen(), near.getTicksRequiredToFreeze() + 40));
            }
        }
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.GLASS_BREAK, 0.6F, 1.6F);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.7F);
    }

    /**
     * One pulse of the beam. On the same target each pulse is stronger than the last, up to three times after ten of them;
     * turned to another, it keeps half of what it had gathered; two seconds without a target and all is lost.
     */
    private void fireSun(ServerLevel level, LivingEntity victim) {
        long now = level.getGameTime();
        if (now - focusTime > 40) {
            focus = 0;
        } else if (victim.getId() != focusId) {
            focus /= 2;
        } else {
            focus = Math.min(FOCUS_MAX, focus + 1);
        }
        focusId = victim.getId();
        focusTime = now;
        hurt(victim, damage() * (1.0F + (FOCUS_POWER - 1.0F) * focus / FOCUS_MAX), ModDamage.TURRET_SOLAR);
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F, 0.6F + 0.9F * focus / FOCUS_MAX);
        if (focus == 0) {
            playSound(SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.6F);
        }
    }

    private void fireBallista(ServerLevel level, LivingEntity victim, Vec3 velocity) {
        Vec3 dir = velocity.normalize();
        Vec3 spawn = pivot().add(dir.scale(0.9));
        Player credit = killCredit(level, victim, owner);
        dev.sentinelles.entity.BallistaBolt bolt = new dev.sentinelles.entity.BallistaBolt(level, spawn, damage(),
                this::isValidTarget, this::bossFactor);
        if (credit != null) {
            bolt.setOwner(credit);
        }
        bolt.getPersistentData().putBoolean(TURRET_PROJECTILE_TAG, true);
        if (owner != null) {
            bolt.getPersistentData().putUUID(TURRET_OWNER_TAG, owner);
        }
        bolt.shoot(dir.x, dir.y, dir.z, (float) ARROW_SPEED, 0.0F);
        level.addFreshEntity(bolt);
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SHOT, victim.getId());
        playSound(SoundEvents.CROSSBOW_SHOOT, 1.6F, 0.55F);
        playSound(SoundEvents.TRIDENT_RIPTIDE_1, 0.5F, 0.8F);
    }

    private void fireSculk(ServerLevel level, LivingEntity victim) {
        if (!victim.isAlive() || !inRange(victim) || !isValidTarget(victim) || !energy.has(energyCost())) {
            status = STATUS_IDLE;
            cooldown = 20;
            return;
        }
        Vec3 from = pivot();
        Vec3 to = aimPoint(victim);
        Vec3 dir = to.subtract(from).normalize();
        float dmg = damage();
        // the wave hits everything valid along its path, walls included
        AABB path = new AABB(from, to).inflate(1.5);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, path, this::isValidTarget)) {
            if (e != victim && distanceToSegment(aimPoint(e), from, to) > 1.5) {
                continue;
            }
            if (hurt(e, dmg, ModDamage.TURRET_SONIC)) {
                double resist = e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                double horizontal = 2.5 * (1.0 - resist);
                double vertical = 0.5 * (1.0 - resist);
                e.push(dir.x * horizontal, dir.y * vertical + 0.1, dir.z * horizontal);
                e.hurtMarked = true;
                if (e instanceof Player) {
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
                }
            }
        }
        consume();
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_SONIC, victim.getId());
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 1.0F);
        status = STATUS_ACTIVE;
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len = ab.lengthSqr();
        if (len < 1.0E-6) {
            return p.distanceTo(a);
        }
        double t = Mth.clamp(p.subtract(a).dot(ab) / len, 0.0, 1.0);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    // =================================================================== support turret

    private void tickSupport(ServerLevel level) {
        if (cooldown > 0) {
            return;
        }
        cooldown = cooldownTicks();
        if (!hasResource()) {
            status = type.usesEnergy() ? STATUS_NO_ENERGY : STATUS_NO_AMMO;
            return;
        }
        Vec3 center = pivot();
        double range = range();
        float heal = damage();
        List<LivingEntity> patients = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range),
                e -> e.isAlive() && e.distanceToSqr(center) <= range * range && shouldHeal(e))) {
            if (e.getHealth() < e.getMaxHealth()) {
                patients.add(e);
            }
        }
        if (patients.isEmpty()) {
            status = STATUS_IDLE;
            return;
        }
        for (LivingEntity e : patients) {
            e.heal(heal);
            e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, true));
            if (damageModules >= 2) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, true, true));
            }
            level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(),
                    2, 0.3, 0.2, 0.3, 0.0);
        }
        consume();
        status = STATUS_ACTIVE;
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_HEAL, 0);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.4F);
    }

    /** Support: allies always; passive mobs / other players if their switch is on; never hostiles. */
    private boolean shouldHeal(LivingEntity e) {
        if (e.isSpectator() || TurretRules.isIgnored(e)) {
            return false;
        }
        if (isAlly(e)) {
            return true;
        }
        if (e instanceof Player) {
            return targetPlayers;
        }
        return !TurretRules.isHostile(e) && targetPassive;
    }

    // =================================================================== sounds

    private void playSound(SoundEvent sound, float volume, float pitch) {
        float v = volume * SConfig.volume();
        if (level != null && v > 0) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, v, pitch);
        }
    }

    // =================================================================== client side

    public static void clientTick(Level level, BlockPos pos, BlockState state, TurretBlockEntity turret) {
        turret.tickClient(level);
    }

    private void tickClient(Level level) {
        prevYaw = yaw;
        prevPitch = pitch;
        if (recoil > 0) {
            recoil--;
        }
        if (sinceShot < 1000) {
            sinceShot++;
        }
        if (type == TurretType.BALLISTA && sinceShot == drawTicks && syncedLoaded) {
            level.playLocalSound(worldPosition, SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 0.6F * SConfig.volume(), 0.7F, false);
        }
        if (type.focuses()) {
            prevSpin = spin;
            if (beamTicks > 0) {
                beamTicks--;
            } else if (beamFocus > 0 && level.getGameTime() % 4 == 0) {
                beamFocus--;
            }
            spin += 0.8F + (beamTicks > 0 ? 3.0F + 1.5F * beamFocus : 0.9F * beamFocus);
            if (spin > 720) {
                spin -= 360;
                prevSpin -= 360;
            }
        }
        Entity aimed = syncedTargetId >= 0 ? level.getEntity(syncedTargetId) : null;
        float wantedYaw;
        float wantedPitch;
        if (aimed != null && !type.isSupport()) {
            Vec3 d = TurretOrientation.worldToLocalDir(facing(), aimPoint(aimed).subtract(pivot()));
            double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
            wantedYaw = (float) (Mth.atan2(-d.x, -d.z) * Mth.RAD_TO_DEG);
            wantedPitch = (float) (Mth.atan2(d.y, horizontal) * Mth.RAD_TO_DEG);
            if (type == TurretType.MORTAR) {
                wantedPitch = 55.0F;
            }
        } else {
            wantedYaw = yaw + (type.isSupport() ? 2.0F : 0.6F);
            wantedPitch = type == TurretType.MORTAR ? 30.0F : 0.0F;
        }
        yaw = approach(yaw, wantedYaw, 12.0F);
        pitch = approach(pitch, Mth.clamp(wantedPitch, -40.0F, 90.0F), 8.0F);
    }

    /** Client: is there a bolt on the ballista? */
    public boolean loaded() {
        return syncedLoaded;
    }

    /** Client: what the beam is on, or null. */
    @Nullable
    public Entity beamTarget() {
        return beamTicks > 0 && beamId >= 0 && level != null ? level.getEntity(beamId) : null;
    }

    private static float approach(float current, float wanted, float maxStep) {
        float delta = Mth.wrapDegrees(wanted - current);
        return current + Mth.clamp(delta, -maxStep, maxStep);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (level != null && level.isClientSide) {
            playEffect(level, id, param);
        }
        return true;
    }

    /** Client: particles for one shot. Uses only common APIs (level.addParticle), safe on a dedicated server. */
    private void playEffect(Level level, int id, int param) {
        Entity hit = level.getEntity(param);
        Vec3 from = pivot();
        switch (id) {
            case EVENT_SHOT -> {
                recoil = 4;
                lastChainId = param;
                if (hit == null) {
                    return;
                }
                Vec3 to = aimPoint(hit);
                Vec3 muzzle = from.add(to.subtract(from).normalize().scale(0.7));
                switch (type) {
                    case HELIORITE -> {
                        recoil = 0;
                        beamFocus = param == beamId ? Math.min(FOCUS_MAX, beamFocus + 1) : beamFocus / 2;
                        beamId = param;
                        beamTicks = 14;
                        burst(level, ParticleTypes.END_ROD, to, 2 + beamFocus / 2, 0.5);
                        burst(level, new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.82F, 0.42F), 1.2F), to, 5, 0.9);
                    }
                    case BALLISTA -> {
                        drawTicks = Mth.clamp(sinceShot - 8, 8, 36);
                        sinceShot = 0;
                        burst(level, ParticleTypes.CRIT, muzzle, 6, 0.4);
                    }
                    case GATLING -> {
                        level.addParticle(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 0, 0.02, 0);
                        line(level, ParticleTypes.CRIT, muzzle, to, 1.6, 0.0);
                    }
                    case TESLA -> line(level, ParticleTypes.ELECTRIC_SPARK, muzzle, to, 0.35, 0.15);
                    case FLAMETHROWER -> {
                        Vec3 dir = to.subtract(muzzle).normalize();
                        double length = to.distanceTo(muzzle);
                        for (int i = 0; i < 18; i++) {
                            double speed = 0.35 + level.random.nextDouble() * 0.35;
                            Vec3 v = dir.scale(speed).add((level.random.nextDouble() - 0.5) * 0.12,
                                    (level.random.nextDouble() - 0.5) * 0.12, (level.random.nextDouble() - 0.5) * 0.12);
                            level.addParticle(i % 4 == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME,
                                    muzzle.x, muzzle.y, muzzle.z, v.x, v.y, v.z);
                        }
                        burst(level, ParticleTypes.FLAME, to, Math.min(10, (int) length + 2), 0.8);
                    }
                    case AQUATIC -> {
                        Vec3 delta = to.subtract(muzzle);
                        double length = delta.length();
                        for (double d = 0; d < length; d += 0.5) {
                            Vec3 p = muzzle.add(delta.scale(d / length));
                            boolean wet = level.getFluidState(BlockPos.containing(p)).is(net.minecraft.tags.FluidTags.WATER);
                            level.addParticle(wet ? ParticleTypes.BUBBLE : ParticleTypes.CRIT, p.x, p.y, p.z, 0, 0.02, 0);
                        }
                        burst(level, ParticleTypes.BUBBLE, to, 12, 0.8);
                    }
                    case FROST -> {
                        line(level, ParticleTypes.SNOWFLAKE, muzzle, to, 0.45, 0.05);
                        burst(level, ParticleTypes.SNOWFLAKE, to, 18, 1.2);
                    }
                    case MORTAR -> {
                        for (int i = 0; i < 6; i++) {
                            level.addParticle(ParticleTypes.LARGE_SMOKE, from.x, from.y + 0.7, from.z,
                                    (level.random.nextDouble() - 0.5) * 0.1, 0.08, (level.random.nextDouble() - 0.5) * 0.1);
                        }
                    }
                    default -> {
                    }
                }
            }
            case EVENT_CHAIN -> {
                Entity previous = level.getEntity(lastChainId);
                lastChainId = param;
                if (hit != null && previous != null) {
                    line(level, ParticleTypes.ELECTRIC_SPARK, aimPoint(previous), aimPoint(hit), 0.35, 0.15);
                }
            }
            case EVENT_FLAK -> {
                recoil = 5;
                if (hit == null) {
                    return;
                }
                Vec3 to = aimPoint(hit);
                Vec3 muzzle = from.add(to.subtract(from).normalize().scale(0.7));
                level.addParticle(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, 0, 0.03, 0);
                line(level, ParticleTypes.SMOKE, muzzle, to, 2.0, 0.0);
                level.addParticle(ParticleTypes.EXPLOSION, to.x, to.y, to.z, 0, 0, 0);
                burst(level, ParticleTypes.LARGE_SMOKE, to, 6, 1.5);
            }
            case EVENT_CHARGE -> {
                burst(level, ParticleTypes.SCULK_SOUL, from.add(0, 0.3, 0), 8, 0.5);
                burst(level, ParticleTypes.SCULK_CHARGE_POP, from.add(0, 0.3, 0), 10, 0.6);
            }
            case EVENT_SONIC -> {
                recoil = 8;
                if (hit == null) {
                    return;
                }
                Vec3 to = aimPoint(hit);
                Vec3 dir = to.subtract(from).normalize();
                double length = to.distanceTo(from);
                for (double d = 1.0; d < length + 0.5; d += 1.0) {
                    Vec3 p = from.add(dir.scale(d));
                    level.addParticle(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 0, 0, 0);
                }
            }
            case EVENT_HEAL -> burst(level, ParticleTypes.HAPPY_VILLAGER, from.add(0, 0.4, 0), 10, 0.8);
            default -> {
            }
        }
    }

    private static void line(Level level, ParticleOptions particle, Vec3 from, Vec3 to, double step, double jitter) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 0.01) {
            return;
        }
        Vec3 dir = delta.scale(1.0 / length);
        for (double d = 0; d < length; d += step) {
            Vec3 p = from.add(dir.scale(d));
            double jx = jitter == 0 ? 0 : (level.random.nextDouble() - 0.5) * jitter * 2;
            double jy = jitter == 0 ? 0 : (level.random.nextDouble() - 0.5) * jitter * 2;
            double jz = jitter == 0 ? 0 : (level.random.nextDouble() - 0.5) * jitter * 2;
            level.addParticle(particle, p.x + jx, p.y + jy, p.z + jz, 0, 0, 0);
        }
    }

    private static void burst(Level level, ParticleOptions particle, Vec3 at, int count, double spread) {
        for (int i = 0; i < count; i++) {
            level.addParticle(particle,
                    at.x + (level.random.nextDouble() - 0.5) * spread,
                    at.y + (level.random.nextDouble() - 0.5) * spread,
                    at.z + (level.random.nextDouble() - 0.5) * spread,
                    (level.random.nextDouble() - 0.5) * 0.05, level.random.nextDouble() * 0.05,
                    (level.random.nextDouble() - 0.5) * 0.05);
        }
    }

    // =================================================================== sync

    private void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Target", syncedTargetId);
        tag.putString("OwnerName", ownerName);
        tag.putBoolean("Loaded", inventory.countAmmo() > 0);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        readClientTag(tag);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            readClientTag(tag);
        }
    }

    private void readClientTag(CompoundTag tag) {
        syncedTargetId = tag.contains("Target") ? tag.getInt("Target") : -1;
        syncedLoaded = tag.getBoolean("Loaded");
        ownerName = tag.getString("OwnerName");
    }

    // =================================================================== save / load

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        tag.put("Energy", energy.serializeNBT());
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putString("OwnerName", ownerName);
        tag.putBoolean("Hostile", targetHostile);
        tag.putBoolean("Passive", targetPassive);
        tag.putBoolean("Players", targetPlayers);
        tag.putInt("Priority", priority.ordinal());
        tag.putInt("Redstone", redstone.ordinal());
        tag.putInt("Heat", heat);
        tag.putBoolean("Overheated", overheated);
        tag.putInt("Charges", charges);
        tag.putInt("Burn", burnTicks);
        tag.putInt("BurnTotal", burnTotal);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(tag.getCompound("Inventory"));
        }
        if (tag.contains("Energy")) {
            energy.set(tag.getInt("Energy"));
        }
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        targetHostile = !tag.contains("Hostile") || tag.getBoolean("Hostile");
        targetPassive = tag.getBoolean("Passive");
        targetPlayers = tag.getBoolean("Players");
        priority = TargetPriority.byIndex(tag.getInt("Priority"));
        redstone = RedstoneMode.byIndex(tag.getInt("Redstone"));
        heat = tag.getInt("Heat");
        overheated = tag.getBoolean("Overheated");
        charges = tag.getInt("Charges");
        burnTicks = tag.getInt("Burn");
        burnTotal = Math.max(1, tag.getInt("BurnTotal"));
        onInventoryChanged();
    }

    // =================================================================== capabilities

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && type.usesItems()) {
            return itemCap.cast();
        }
        if (capability == ForgeCapabilities.ENERGY && type.needsPower()) {
            return energyCap.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCap.invalidate();
        energyCap.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        itemCap = LazyOptional.of(() -> automationInput);
        energyCap = LazyOptional.of(() -> energy);
    }

    /** The head (barrels) sticks out of the block: keep rendering it when only the barrel is on screen. */
    @Override
    public AABB getRenderBoundingBox() {
        // (the beam reaches as far as the turret does)
        return new AABB(worldPosition).inflate(type.focuses() && beamTicks > 0 ? range() + 2.0 : 1.5);
    }

    // =================================================================== menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player player) {
        return new TurretMenu(windowId, playerInventory, this);
    }

    /** What hoppers, pipes, Create funnels, AE2 / RS export buses see: insert-only ammo and fuel slots. */
    private static final class AutomationInput implements IItemHandler {

        private static final int[] SLOTS = {0, 1, 2, 3, TurretInventory.FIRST_FUEL, TurretInventory.FIRST_FUEL + 1};
        private final TurretInventory inventory;

        private AutomationInput(TurretInventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public int getSlots() {
            return SLOTS.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(SLOTS[slot]);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inventory.insertItem(SLOTS[slot], stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY; // pipes may fill a turret, never empty it
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(SLOTS[slot]);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.isItemValid(SLOTS[slot], stack);
        }
    }
}
