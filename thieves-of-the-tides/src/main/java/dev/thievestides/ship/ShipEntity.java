package dev.thievestides.ship;

import dev.thievestides.Grudge;
import dev.thievestides.NavyDesk;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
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
import java.util.UUID;

/**
 * An AI ship sailing on the ocean. It is drawn from its {@link ShipDesign}, carries its crew as passengers,
 * sails with the wind, avoids land, fights with broadsides, lands raiders on coasts and sinks with its loot.
 */
public class ShipEntity extends Entity implements Merchant {
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SINKING = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HIT_TIME = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.INT);

    public enum Mode { WANDER, HUNT, FLEE, RAID_APPROACH, RAID_WAIT, LEAVE }

    public final ShipClass cls;
    private Mode mode = Mode.WANDER;
    private double speed;
    @Nullable private Vec3 destination;
    @Nullable private UUID huntPlayer;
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
    @Nullable private Player lastAttacker;
    @Nullable private ServerBossEvent bossBar;

    // Merchant
    @Nullable private Player tradingPlayer;
    @Nullable private MerchantOffers offers;

    // Client interpolation
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot;

    public ShipEntity(EntityType<? extends ShipEntity> type, Level level, ShipClass cls) {
        super(type, level);
        this.cls = cls;
        this.blocksBuilding = false;
        this.noPhysics = true;
        entityData.set(HEALTH, cls.maxHealth);
        if (cls.isPirate() && cls.huntLevel >= 3) {
            bossBar = new ServerBossEvent(Component.translatable("entity.thieves_tides." + cls.id), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        }
    }

    public ShipDesign design() {
        return ShipDesign.get(cls);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HEALTH, 1.0F);
        entityData.define(SINKING, 0);
        entityData.define(HIT_TIME, 0);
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

    public void setHunting(UUID player) {
        huntPlayer = player;
        mode = Mode.HUNT;
        persistent = true;
    }

    public boolean isHunting(Player player) {
        return player.getUUID().equals(huntPlayer);
    }

    public void setPersistent() {
        persistent = true;
    }

    public void setDestination(Vec3 dest) {
        destination = dest;
    }

    // ------------------------------------------------------------------ geometry

    /** Local (design) coordinates -> world position. */
    public Vec3 toWorld(Vec3 local) {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double c = Mth.cos(yaw), s = Mth.sin(yaw);
        double x = local.x * c - local.z * s;
        double z = local.x * s + local.z * c;
        return new Vec3(getX() + x, getY() + local.y, getZ() + z);
    }

    /** World position -> local frame (x: port +, z: bow +). */
    public Vec3 toLocalFrame(Vec3 world) {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double c = Mth.cos(yaw), s = Mth.sin(yaw);
        double dx = world.x - getX(), dz = world.z - getZ();
        return new Vec3(dx * c + dz * s, world.y - getY(), -dx * s + dz * c);
    }

    private static Vec3 forward(float yawDeg) {
        float yaw = yawDeg * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    private static float headingTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private int requiredDepth() {
        return cls.depth >= 5 ? 3 : 2;
    }

    private boolean isOpenWater(double x, double z) {
        int sea = level().getSeaLevel();
        BlockPos top = BlockPos.containing(x, sea - 1, z);
        if (!level().hasChunkAt(top)) return false;
        for (int d = 0; d < requiredDepth(); d++) {
            if (!level().getFluidState(top.below(d)).is(FluidTags.WATER)) return false;
        }
        return level().getBlockState(top.above()).getCollisionShape(level(), top.above()).isEmpty();
    }

    private boolean pathClear(float heading, double distance) {
        Vec3 fwd = forward(heading);
        double half = cls.length / 2.0;
        for (double d = half; d <= half + distance; d += 2.0) {
            if (!isOpenWater(getX() + fwd.x * d, getZ() + fwd.z * d)) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            tickLerp();
            if (sinkingTicks() > 0 && random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.BUBBLE_COLUMN_UP, getX() + random.nextGaussian() * 2, getY() + 0.5, getZ() + random.nextGaussian() * 2, 0, 0.1, 0);
            }
            return;
        }
        if (entityData.get(HIT_TIME) > 0) entityData.set(HIT_TIME, entityData.get(HIT_TIME) - 1);
        if (sinkingTicks() > 0) {
            tickSinking();
            return;
        }
        if (++retargetTicks >= 20) {
            retargetTicks = 0;
            think();
            updateBossBar();
            tickDespawn();
        }
        steer();
        fireVolley();
        modeTicks++;
        age++;
    }

    /** Re-evaluate targets and behaviour twice a second. */
    private void think() {
        ServerLevel level = (ServerLevel) level();
        Player hunted = huntPlayer != null ? level.getPlayerByUUID(huntPlayer) : null;
        if (hunted != null && (!hunted.isAlive() || hunted.isSpectator() || hunted.distanceToSqr(this) > 200 * 200)) hunted = null;

        switch (cls.faction) {
            case PIRATE -> target = findPirateTarget(level, hunted);
            case NAVY -> target = findNavyTarget(level);
            case MERCHANT -> target = findThreat(level);
        }

        if (mode == Mode.RAID_WAIT) {
            if (modeTicks > dev.thievestides.PiratesConfig.RAID_DURATION.get() * 20 + 1200 || allCrewBack()) {
                mode = Mode.LEAVE;
                modeTicks = 0;
            }
            return;
        }
        if (mode == Mode.LEAVE) return;

        if (cls.faction == Faction.MERCHANT) {
            mode = target != null ? Mode.FLEE : Mode.WANDER;
            return;
        }
        if (hunted != null && target == hunted.getRootVehicle() && !atSea(hunted) && cls.isPirate()) {
            mode = Mode.RAID_APPROACH;
        } else {
            mode = target != null ? Mode.HUNT : Mode.WANDER;
        }
    }

    private boolean atSea(Player player) {
        Entity root = player.getRootVehicle();
        BlockPos p = root.blockPosition();
        return root.isInWater() || level().getFluidState(p).is(FluidTags.WATER) || level().getFluidState(p.below()).is(FluidTags.WATER);
    }

    @Nullable
    private Entity findPirateTarget(ServerLevel level, @Nullable Player hunted) {
        if (hunted != null) return hunted.getRootVehicle();
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Player p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this);
            boolean grudge = Grudge.has(p);
            boolean provoked = provokedBy.contains(p.getUUID());
            double range = provoked ? 72 : grudge ? 56 : 22;
            if (d < range * range && d < bestDist) {
                bestDist = d;
                best = p.getRootVehicle();
            }
        }
        if (best != null) return best;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(56), s -> s != this && !s.cls.isPirate() && s.sinkingTicks() == 0)) {
            double d = ship.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = ship;
            }
        }
        return best;
    }

    @Nullable
    private Entity findNavyTarget(ServerLevel level) {
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(72), s -> s.cls.isPirate() && s.sinkingTicks() == 0)) {
            double d = ship.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = ship;
            }
        }
        if (best != null) return best;
        for (UUID id : provokedBy) {
            Player p = level.getPlayerByUUID(id);
            if (p != null && p.isAlive() && !p.isCreative() && p.distanceToSqr(this) < 72 * 72) return p.getRootVehicle();
        }
        return null;
    }

    @Nullable
    private Entity findThreat(ServerLevel level) {
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(48), s -> s.cls.isPirate() && s.sinkingTicks() == 0)) {
            return ship;
        }
        for (UUID id : provokedBy) {
            Player p = level.getPlayerByUUID(id);
            if (p != null && p.distanceToSqr(this) < 40 * 40) return p.getRootVehicle();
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
                    Vec3 f = forward(h);
                    destination = pos.add(f.scale(120 + random.nextInt(120)));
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
                if (dist > 34) {
                    desired = bearing;
                } else {
                    // Present the broadside: sail perpendicular to the target, on the side closest to our heading.
                    float a = bearing + 90.0F, b = bearing - 90.0F;
                    desired = Math.abs(Mth.wrapDegrees(a - getYRot())) < Math.abs(Mth.wrapDegrees(b - getYRot())) ? a : b;
                    if (dist < 12) desired += (desired == a ? 20.0F : -20.0F); // open the range a bit
                    wanted *= 0.75;
                    tryBroadside(target);
                    if (cls.isPirate() && dist < 9 && target instanceof LivingEntity || cls.isPirate() && dist < 9 && !target.getPassengers().isEmpty()) {
                        tryBoard(target);
                    }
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
                Player hunted = huntPlayer != null ? level().getPlayerByUUID(huntPlayer) : null;
                if (hunted == null) {
                    mode = Mode.LEAVE;
                    break;
                }
                Vec3 tp = hunted.position();
                desired = headingTo(pos, tp);
                double dist = Math.sqrt(tp.distanceToSqr(pos));
                if (dist < 70) tryBroadside(hunted);
                if (dist < 26 || (dist < 72 && !pathClear(desired, 6))) {
                    unloadRaiders(hunted);
                    wanted = 0;
                }
            }
            case RAID_WAIT -> wanted = 0;
            case LEAVE -> {
                Player near = level().getNearestPlayer(this, 400);
                desired = near != null ? headingTo(near.position(), pos) : getYRot();
            }
        }
        if (tradingPlayer != null) wanted = 0;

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

        // Turn.
        float diff = Mth.wrapDegrees(desired - getYRot());
        float turn = Mth.clamp(diff, -cls.turnRate, cls.turnRate);
        setYRot(Mth.wrapDegrees(getYRot() + turn));

        // Accelerate with the wind.
        double target = wanted * Wind.factor(level(), getYRot());
        speed += Mth.clamp(target - speed, -0.006, 0.004);
        if (speed < 0.001) speed = 0;
        Vec3 f = forward(getYRot()).scale(speed);
        double nx = getX() + f.x, nz = getZ() + f.z;
        if (speed > 0 && !isOpenWater(nx + forward(getYRot()).x * cls.length * 0.5, nz + forward(getYRot()).z * cls.length * 0.5)) {
            speed = 0;
            return;
        }
        double y = level().getSeaLevel();
        setPos(nx, y, nz);
        setDeltaMovement(f);
    }

    // ------------------------------------------------------------------ combat

    private void tryBroadside(Entity target) {
        if (cannonCooldown > 0) {
            cannonCooldown--;
            return;
        }
        if (!volley.isEmpty()) return;
        Vec3 local = toLocalFrame(target.position());
        int side = local.x > 0 ? 1 : -1;
        if (Math.abs(local.z) > Math.abs(local.x) * 1.8) return; // not abeam
        List<ShipDesign.Cannon> cannons = design().cannons;
        int delay = 0;
        for (int i = 0; i < cannons.size(); i++) {
            if (cannons.get(i).side() == side) {
                volley.add(new int[]{delay, i});
                delay += 4 + random.nextInt(4);
            }
        }
        cannonCooldown = 70 + random.nextInt(40) - cls.cannonsPerSide * 4;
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
                Vec3 from = toWorld(design().toLocal(c.local().x, c.local().y, c.local().z));
                Vec3 aim = target.position().add(0, target.getBbHeight() * 0.4, 0);
                Ballistics.fire((ServerLevel) level(), from, aim, 3.0F + random.nextFloat() * 2.0F, this);
            }
        }
    }

    /** Pirates jump across when alongside a ship or a player's boat. */
    private void tryBoard(Entity target) {
        if (modeTicks % 100 != 0) return;
        for (Entity e : new ArrayList<>(getPassengers())) {
            if (e instanceof PirateEntity pirate && !(pirate.getMainHandItem().is(ThievesTides.FLINTLOCK.get()))) {
                pirate.stopRiding();
                Vec3 dir = target.position().subtract(position()).normalize();
                pirate.setPos(getX() + dir.x * (cls.beam / 2.0 + 0.5), getY() + design().deckTop - design().draft, getZ() + dir.z * (cls.beam / 2.0 + 0.5));
                pirate.setDeltaMovement(dir.x * 0.9, 0.55, dir.z * 0.9);
                if (target instanceof LivingEntity living) pirate.setTarget(living);
                else if (!target.getPassengers().isEmpty() && target.getPassengers().get(0) instanceof LivingEntity rider) pirate.setTarget(rider);
                return;
            }
        }
    }

    /** Hunting ship reached the coast: the crew goes ashore to plunder. */
    private void unloadRaiders(Player hunted) {
        BlockPos shore = findShore(hunted.position());
        if (shore == null) {
            mode = Mode.LEAVE;
            return;
        }
        landing = shore;
        for (Entity e : new ArrayList<>(getPassengers())) {
            if (e instanceof PirateEntity pirate && !pirate.getMainHandItem().is(ThievesTides.FLINTLOCK.get())) {
                pirate.stopRiding();
                pirate.teleportTo(shore.getX() + 0.5 + random.nextInt(3) - 1, shore.getY(), shore.getZ() + 0.5 + random.nextInt(3) - 1);
                pirate.startRaid(hunted.blockPosition(), shore);
                pirate.setMothership(getUUID());
                landedCrew.add(pirate.getUUID());
            }
        }
        mode = Mode.RAID_WAIT;
        modeTicks = 0;
        level().playSound(null, shore, ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
        if (hunted instanceof ServerPlayer sp) {
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.raid").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
    }

    @Nullable
    private BlockPos findShore(Vec3 toward) {
        Vec3 dir = toward.subtract(position()).normalize();
        for (int d = cls.length / 2; d < cls.length / 2 + 30; d++) {
            for (int w = -3; w <= 3; w++) {
                double x = getX() + dir.x * d - dir.z * w;
                double z = getZ() + dir.z * d + dir.x * w;
                int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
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

    /** A raider coming back aboard. */
    public boolean reboard(PirateEntity pirate) {
        if (sinkingTicks() > 0 || getPassengers().size() >= design().seats.size()) return false;
        return pirate.startRiding(this, true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || sinkingTicks() > 0) return false;
        if (level().isClientSide) return true;
        if (source.getDirectEntity() instanceof dev.thievestides.entity.CannonballEntity) return false; // handled by ShipHits
        float dmg = source.is(DamageTypeTags.IS_EXPLOSION) ? amount : amount * 0.5F;
        return damage(source.getEntity(), dmg);
    }

    /** True if a world position lies inside the hull or the rigging's lower part. */
    public boolean contains(Vec3 point) {
        Vec3 local = toLocalFrame(point);
        ShipDesign d = design();
        double top = d.deckTop - d.draft + cls.quarterDeck + 1.5;
        return Math.abs(local.x) <= cls.beam / 2.0 + 1.0 && local.z >= d.minZ - 1.0 && local.z <= d.maxZ + 1.5
                && local.y >= -d.draft - 1.0 && local.y <= top;
    }

    /** Damage from any cause, with the attacker (may be null). */
    public boolean damage(@Nullable Entity attacker, float dmg) {
        if (sinkingTicks() > 0 || level().isClientSide) return false;
        if (attacker != null && (attacker == this || attacker.getVehicle() == this)) return false;
        if (attacker instanceof ShipEntity other && other.cls.faction == cls.faction) return false;
        if (attacker != null && attacker.getVehicle() instanceof ShipEntity other && other.cls.faction == cls.faction) return false;

        entityData.set(HEALTH, health() - dmg);
        entityData.set(HIT_TIME, 10);
        playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.0F, 0.6F + random.nextFloat() * 0.3F);
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, cls.hull().defaultBlockState()),
                getX(), getY() + 1, getZ(), 20, cls.beam / 3.0, 0.5, cls.beam / 3.0, 0.1);

        if (attacker instanceof Player player && !player.isCreative()) {
            lastAttacker = player;
            boolean first = provokedBy.add(player.getUUID());
            if (cls.isPirate() && player instanceof ServerPlayer sp) Grudge.offend(sp);
            if (first && cls.faction != Faction.PIRATE && player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable(cls.faction == Faction.NAVY ? "message.thieves_tides.navy_angry" : "message.thieves_tides.merchant_angry")
                        .withStyle(cls.faction == Faction.NAVY ? ChatFormatting.BLUE : ChatFormatting.YELLOW));
            }
            if (first) {
                // The crew turns on the attacker.
                for (Entity e : getPassengers()) if (e instanceof Mob mob) mob.setTarget(player);
            }
        } else if (attacker instanceof Player player) {
            lastAttacker = player;
        }
        if (attacker != null && !(attacker instanceof Player)) {
            Entity root = attacker.getRootVehicle();
            if (root instanceof ShipEntity) target = root;
        }
        if (health() <= 0) sink();
        return true;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    private void sink() {
        entityData.set(SINKING, 1);
        level().playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 3.0F, 0.6F);
        for (Entity e : new ArrayList<>(getPassengers())) e.stopRiding();
        if (bossBar != null) bossBar.removeAllPlayers();
        dropLoot();
        if (lastAttacker instanceof ServerPlayer sp && cls.isPirate()) {
            Grudge.add(sp, cls.grudgePoints);
            Grudge.award(sp, "sink_ship");
            sp.sendSystemMessage(Component.translatable("message.thieves_tides.sunk", Component.translatable("entity.thieves_tides." + cls.id))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    private void dropLoot() {
        ServerLevel level = (ServerLevel) level();
        ResourceLocation id = ThievesTides.id("ships/" + cls.id);
        LootTable table = level.getServer().getLootData().getLootTable(id);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withOptionalParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.CHEST);
        for (ItemStack stack : table.getRandomItems(params)) {
            net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(level,
                    getX() + random.nextGaussian() * 1.5, getY() + 1.0, getZ() + random.nextGaussian() * 1.5, stack);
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
        if (t > 120) discard();
    }

    private void updateBossBar() {
        if (bossBar == null) return;
        bossBar.setProgress(Math.max(0, health() / cls.maxHealth));
        boolean show = mode == Mode.HUNT || mode == Mode.RAID_APPROACH;
        for (ServerPlayer p : new ArrayList<>(bossBar.getPlayers())) {
            if (!show || p.distanceToSqr(this) > 90 * 90 || !p.isAlive()) bossBar.removePlayer(p);
        }
        if (show) {
            for (ServerPlayer p : ((ServerLevel) level()).players()) {
                if (p.distanceToSqr(this) < 80 * 80) bossBar.addPlayer(p);
            }
        }
    }

    private void tickDespawn() {
        // Old ambient ships sail away once nobody is watching.
        if (!persistent && age > 24000 && level().getNearestPlayer(this, 96) == null) {
            removeWithCrew();
            return;
        }
        Player near = level().getNearestPlayer(this, 176);
        if (near != null) {
            lonelyTicks = 0;
            return;
        }
        lonelyTicks += 20;
        if (lonelyTicks > (persistent && mode != Mode.LEAVE ? 20 * 300 : 20 * 30)) removeWithCrew();
    }

    private void removeWithCrew() {
        for (Entity e : new ArrayList<>(getPassengers())) e.discard();
        if (bossBar != null) bossBar.removeAllPlayers();
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossBar != null) bossBar.removeAllPlayers();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ crew

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Mob && getPassengers().size() < design().seats.size();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        int index = getPassengers().indexOf(passenger);
        if (index < 0) return;
        List<Vec3> seats = design().seats;
        Vec3 seat = seats.get(Math.min(index, seats.size() - 1));
        Vec3 world = toWorld(design().toLocal(seat.x - 0.5, seat.y, seat.z - 0.5));
        move.accept(passenger, world.x, world.y - sinkingTicks() * 0.05, world.z);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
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
        double r = cls.length / 2.0 + 4;
        return new AABB(getX() - r, getY() - cls.depth, getZ() - r, getX() + r, getY() + cls.depth + cls.mastHeight + 4, getZ() + r);
    }

    // ------------------------------------------------------------------ interaction (trade / quests)

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (sinkingTicks() > 0) return InteractionResult.PASS;
        if (cls.faction == Faction.NAVY && !provokedBy.contains(player.getUUID())) {
            return NavyDesk.interact(player, hand, this, Component.translatable("entity.thieves_tides." + cls.id));
        }
        if (cls.faction == Faction.MERCHANT && !provokedBy.contains(player.getUUID())) {
            if (!level().isClientSide && tradingPlayer == null) {
                setTradingPlayer(player);
                openTradingScreen(player, Component.translatable("entity.thieves_tides." + cls.id), 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) {
            offers = cls.faction == Faction.NAVY ? NavyDesk.navyOffers(random) : NavyDesk.merchantOffers(random);
        }
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(SoundEvents.VILLAGER_YES, 1.0F, 0.8F);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    // ------------------------------------------------------------------ client interpolation

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpSteps = 8;
    }

    private void tickLerp() {
        if (lerpSteps > 0) {
            double nx = getX() + (lerpX - getX()) / lerpSteps;
            double ny = getY() + (lerpY - getY()) / lerpSteps;
            double nz = getZ() + (lerpZ - getZ()) / lerpSteps;
            float yr = (float) Mth.wrapDegrees(lerpYRot - getYRot());
            setYRot(getYRot() + yr / lerpSteps);
            lerpSteps--;
            setPos(nx, ny, nz);
        }
    }

    // ------------------------------------------------------------------ save

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Health", health());
        tag.putString("Mode", mode.name());
        tag.putBoolean("Persistent", persistent);
        tag.putInt("Age", age);
        if (huntPlayer != null) tag.putUUID("Hunting", huntPlayer);
        if (landing != null) tag.put("Landing", NbtUtils.writeBlockPos(landing));
        if (offers != null) tag.put("Offers", offers.createTag());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Health")) entityData.set(HEALTH, tag.getFloat("Health"));
        try {
            mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException e) {
            mode = Mode.WANDER;
        }
        if (mode == Mode.RAID_WAIT || mode == Mode.RAID_APPROACH) mode = Mode.LEAVE;
        persistent = tag.getBoolean("Persistent");
        age = tag.getInt("Age");
        if (tag.hasUUID("Hunting")) huntPlayer = tag.getUUID("Hunting");
        if (tag.contains("Landing")) landing = NbtUtils.readBlockPos(tag.getCompound("Landing"));
        if (tag.contains("Offers", Tag.TAG_COMPOUND)) offers = new MerchantOffers(tag.getCompound("Offers"));
    }
}
