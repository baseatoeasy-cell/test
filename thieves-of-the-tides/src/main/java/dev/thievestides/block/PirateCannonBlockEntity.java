package dev.thievestides.block;

import dev.thievestides.Grudge;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.CannonballEntity;
import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.ship.Ballistics;
import dev.thievestides.ship.Faction;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class PirateCannonBlockEntity extends BlockEntity {
    /** Who serves the cannon. A player loads and fires by hand; the others fire by themselves while a crew member stands next to it. */
    public enum Crew { PLAYER, PIRATE, NAVY, MERCHANT }

    public static final TagKey<Item> CANNONBALLS = TagKey.create(Registries.ITEM, ThievesTides.id("cannonballs"));
    /** Trunnions (barrel elevation axis) in the head block, cannon facing NORTH; the gun turns about the middle of its two blocks. */
    public static final float TRUNNION_Y = 13.0F / 16.0F, TRUNNION_Z = 11.0F / 16.0F, TRAVERSE_Z = 1.0F;
    public static final float MAX_TRAVERSE = 35.0F, MIN_PITCH = -8.0F, MAX_PITCH = 35.0F;
    private static final float MUZZLE = 20.0F / 16.0F;
    private static final double RANGE = 44.0;
    private static final float ARC = MAX_TRAVERSE;
    private static final double MAN_RANGE = 3.2;

    private Crew crew = Crew.PIRATE;
    /** A gun of Tortuga's watchtowers: fires on the Navy and on the island's enemies, never on merchants. */
    private boolean tortuga;
    private boolean powder;
    private boolean ball;
    /** The ball in the barrel is one of Behemoon's basalt. */
    private boolean basalt;
    private float yaw;
    private float pitch;
    private int cooldown = 40;
    /** Game time of the last shot: the barrel can't be reloaded for 2 s after a shot. */
    private long lastShot = -1000L;
    private static final int RELOAD_DELAY = 40;
    private int fuse;
    @Nullable private UUID gunner;
    /** The player standing at the breech: the gun follows where he looks, left click fires. */
    @Nullable private UUID manner;
    /** Client: ticks of recoil animation left. */
    public int recoil;

    public PirateCannonBlockEntity(BlockPos pos, BlockState state) {
        super(ThievesTides.CANNON_BE.get(), pos, state);
        yaw = facingYaw();
    }

    public float facingYaw() {
        BlockState state = getBlockState();
        return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING).toYRot() : 0.0F;
    }

    public void setCrew(Crew crew) {
        this.crew = crew;
        setChanged();
    }

    /** Kept for the island generator: true = pirates, false = Navy. */
    public void setPirate(boolean pirate) {
        setCrew(pirate ? Crew.PIRATE : Crew.NAVY);
    }

    public void setTortuga(boolean tortuga) {
        this.tortuga = tortuga;
        setChanged();
    }

    public Crew getCrew() {
        return crew;
    }

    /** True if this gun can fire on e: in range and within its arc. */
    public boolean covers(Entity e) {
        Vec3 c = pivot();
        double d = e.distanceToSqr(c);
        return d >= 30.0 && d <= RANGE * RANGE && inArc(c, e);
    }

    /** Nearly in its arc and range: a gun worth manning against this ship. */
    public boolean nearlyCovers(Entity e) {
        Vec3 c = pivot();
        double d = e.distanceToSqr(c);
        if (d > (RANGE + 24) * (RANGE + 24)) return false;
        float to = (float) (Mth.atan2(e.getZ() - c.z, e.getX() - c.x) * Mth.RAD_TO_DEG) - 90.0F;
        return Math.abs(Mth.wrapDegrees(to - facingYaw())) <= ARC + 30.0F;
    }

    public boolean isPlayerOperated() {
        return crew == Crew.PLAYER;
    }

    public boolean hasPowder() {
        return powder;
    }

    public boolean hasBall() {
        return ball;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    // ------------------------------------------------------------------ loading and firing by hand

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (crew != Crew.PLAYER) {
            if (hasOperator(6.0)) {
                say(player, "message.thieves_tides.cannon.guarded", ChatFormatting.RED);
                return InteractionResult.CONSUME;
            }
            crew = Crew.PLAYER;
            powder = false;
            ball = false;
            sync();
            say(player, "message.thieves_tides.cannon.captured", ChatFormatting.GOLD);
            return InteractionResult.CONSUME;
        }
        if (fuse > 0) return InteractionResult.CONSUME;
        if ((held.is(Items.GUNPOWDER) || held.is(CANNONBALLS)) && cooling(player)) return InteractionResult.CONSUME;
        if (held.is(Items.GUNPOWDER)) {
            if (powder) {
                say(player, "message.thieves_tides.cannon.has_powder", ChatFormatting.YELLOW);
            } else {
                powder = true;
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.7F);
                say(player, "message.thieves_tides.cannon.powder", ChatFormatting.GRAY);
                sync();
            }
        } else if (held.is(CANNONBALLS)) {
            if (!powder) {
                say(player, "message.thieves_tides.cannon.need_powder", ChatFormatting.YELLOW);
            } else if (ball) {
                say(player, "message.thieves_tides.cannon.loaded", ChatFormatting.GREEN);
            } else {
                ball = true;
                basalt = held.is(ThievesTides.BASALT_CANNONBALL.get());
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 0.6F);
                say(player, "message.thieves_tides.cannon.loaded", ChatFormatting.GREEN);
                sync();
            }
        } else if (player.getUUID().equals(manner)) {
            release();
        } else {
            manner = player.getUUID();
            showAimedBarrel();
            // Sea of Thieves: the gunner steps behind the gun, both hands on it, facing down the barrel
            Vec3 st = breech();
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) sp.connection.teleport(st.x, st.y, st.z, facingYaw(), 0.0F);
            aimAlong(player, 1.0F);
            sync();
            say(player, powder && ball ? "message.thieves_tides.cannon.manned_ready" : "message.thieves_tides.cannon.manned", ChatFormatting.GOLD);
        }
        return InteractionResult.CONSUME;
    }

    private void release() {
        manner = null;
        sync();
    }

    /** Server: the player who left-clicked while manning a cannon (TidesNetwork). */
    public static void fireManned(Player player) {
        PirateCannonBlockEntity cannon = mannedBy(player.level(), player);
        if (cannon == null) return;
        if (!cannon.powder || !cannon.ball) {
            say(player, cannon.powder ? "message.thieves_tides.cannon.need_ball" : "message.thieves_tides.cannon.empty", ChatFormatting.GRAY);
            return;
        }
        cannon.aimAlong(player, 1.0F);
        cannon.gunner = player.getUUID();
        cannon.fireLoaded((ServerLevel) player.level(), 0.12F);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) dev.thievestides.Grudge.award(sp, "broadside");
    }

    /** Server: right click while manning: load powder then ball from the inventory, without leaving the gun. */
    public static void reloadManned(Player player) {
        PirateCannonBlockEntity cannon = mannedBy(player.level(), player);
        if (cannon == null || cannon.fuse > 0 || cannon.cooling(player)) return;
        if (cannon.powder && cannon.ball) {
            say(player, "message.thieves_tides.cannon.loaded", ChatFormatting.GREEN);
            return;
        }
        boolean free = player.getAbilities().instabuild;
        if (!cannon.powder) {
            if (!free && !take(player, s -> s.is(Items.GUNPOWDER))) {
                say(player, "message.thieves_tides.cannon.need_powder", ChatFormatting.YELLOW);
                return;
            }
            cannon.powder = true;
            cannon.level.playSound(null, cannon.worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
        if (!cannon.ball) {
            ItemStack shot = free ? firstBall(player) : takeBall(player);
            if (!free && shot.isEmpty()) {
                say(player, "message.thieves_tides.cannon.need_ball", ChatFormatting.YELLOW);
                cannon.sync();
                return;
            }
            cannon.ball = true;
            cannon.basalt = shot.is(ThievesTides.BASALT_CANNONBALL.get());
            cannon.level.playSound(null, cannon.worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 0.6F);
        }
        cannon.sync();
        say(player, "message.thieves_tides.cannon.manned_ready", ChatFormatting.GREEN);
    }

    /** The next ball this player would load: the off hand first (to pick his shot), then the first in his pack. */
    public static ItemStack firstBall(Player player) {
        if (player.getOffhandItem().is(CANNONBALLS)) return player.getOffhandItem();
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(CANNONBALLS)) return inv.getItem(i);
        return ItemStack.EMPTY;
    }

    /** Takes that ball out of his pack; empty when he has none. */
    public static ItemStack takeBall(Player player) {
        ItemStack s = firstBall(player);
        return s.isEmpty() ? s : s.split(1);
    }

    public static boolean take(Player player, java.util.function.Predicate<ItemStack> what) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && what.test(s)) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** The cannon this player is manning (both sides), or null. */
    @Nullable
    public static PirateCannonBlockEntity mannedBy(@Nullable Level level, Player player) {
        if (level == null) return null;
        BlockPos at = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 2, 4))) {
            if (level.getBlockEntity(p) instanceof PirateCannonBlockEntity c && player.getUUID().equals(c.manner) && c.canMan(player)) return c;
        }
        return null;
    }

    @Nullable
    public UUID getManner() {
        return manner;
    }

    private boolean canMan(Player player) {
        return player.isAlive() && !player.isSpectator() && player.position().distanceTo(breech()) <= MAN_RANGE;
    }

    /** Turns the gun towards where the player looks, within its traverse and elevation. */
    public void aimAlong(Player player, float partial) {
        float base = facingYaw();
        yaw = base + Mth.clamp(Mth.wrapDegrees(player.getYRot() - base), -MAX_TRAVERSE, MAX_TRAVERSE);
        pitch = Mth.clamp(-player.getXRot(), MIN_PITCH, MAX_PITCH);
    }

    /** Behind the cannon, where its gunner stands. */
    public Vec3 breech() {
        Vec3 back = Vec3.atLowerCornerOf(getBlockState().getValue(HorizontalDirectionalBlock.FACING).getOpposite().getNormal());
        return Vec3.atBottomCenterOf(worldPosition).add(back.scale(1.9));
    }

    private static void say(Player player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }

    public void lightFuse(@Nullable Player player) {
        if (crew != Crew.PLAYER || !powder || !ball || fuse > 0 || level == null) return;
        fuse = 22;
        gunner = player != null ? player.getUUID() : null;
        level.playSound(null, worldPosition, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.3F);
        sync();
    }

    private void showAimedBarrel() {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(PirateCannonBlock.BARREL) && state.getValue(PirateCannonBlock.BARREL)) {
            level.setBlock(worldPosition, state.setValue(PirateCannonBlock.BARREL, false), 3);
        }
    }

    private Vec3 direction() {
        float y = yaw * Mth.DEG_TO_RAD, p = pitch * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y) * Mth.cos(p), Mth.sin(p), Mth.cos(y) * Mth.cos(p));
    }

    /** The trunnions, in the world, for the current aim. */
    private Vec3 pivot() {
        Vec3 back = Vec3.atLowerCornerOf(getBlockState().getValue(HorizontalDirectionalBlock.FACING).getOpposite().getNormal());
        Vec3 traverse = Vec3.atBottomCenterOf(worldPosition).add(back.scale(TRAVERSE_Z - 0.5F));
        float y = yaw * Mth.DEG_TO_RAD;
        return traverse.add(-Mth.sin(y) * (TRAVERSE_Z - TRUNNION_Z), TRUNNION_Y, Mth.cos(y) * (TRAVERSE_Z - TRUNNION_Z));
    }

    private void fireLoaded(ServerLevel level) {
        fireLoaded(level, 0.25F);
    }

    private boolean cooling(Player player) {
        long left = lastShot + RELOAD_DELAY - level.getGameTime();
        if (left <= 0) return false;
        player.displayClientMessage(Component.translatable("message.thieves_tides.cannon.cooling", String.format(java.util.Locale.ROOT, "%.1f", left / 20.0F))
                .withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    private void fireLoaded(ServerLevel level, float spread) {
        lastShot = level.getGameTime();
        Vec3 dir = direction();
        Vec3 from = pivot().add(dir.scale(MUZZLE));
        CannonballEntity shot = new CannonballEntity(level, from.x, from.y, from.z);
        shot.setDamage(20.0F);
        if (basalt) shot.basalt();
        if (gunner != null) {
            Player owner = level.getPlayerByUUID(gunner);
            if (owner != null) shot.setOwner(owner);
            if (basalt && owner instanceof net.minecraft.server.level.ServerPlayer sp) dev.thievestides.Grudge.award(sp, "basalt_shot");
        }
        shot.shoot(dir.x, dir.y, dir.z, 2.4F, spread);
        level.addFreshEntity(shot);
        Ballistics.blast(level, from, SoundSource.BLOCKS);
        powder = false;
        ball = false;
        basalt = false;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        sync();
    }

    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            recoil = 10;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ ticking

    public static void clientTick(Level level, BlockPos pos, BlockState state, PirateCannonBlockEntity cannon) {
        if (cannon.recoil > 0) cannon.recoil--;
        if (cannon.fuse > 0 && level.random.nextInt(2) == 0) {
            Vec3 v = cannon.pivot().add(cannon.direction().scale(-0.9));
            level.addParticle(ParticleTypes.SMOKE, v.x, v.y + 0.25, v.z, 0.0, 0.03, 0.0);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PirateCannonBlockEntity cannon) {
        ServerLevel server = (ServerLevel) level;
        if (cannon.manner != null) {
            Player p = level.getPlayerByUUID(cannon.manner);
            if (p == null || !cannon.canMan(p) || p.isShiftKeyDown()) {
                cannon.release();
            } else {
                // stays glued behind the gun (the client also blocks walking); sneak to let go
                Vec3 st = cannon.breech();
                if (p instanceof net.minecraft.server.level.ServerPlayer sp && p.position().distanceToSqr(st) > 0.36) {
                    sp.connection.teleport(st.x, st.y, st.z, 0.0F, 0.0F, java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.X_ROT, net.minecraft.world.entity.RelativeMovement.Y_ROT));
                }
                cannon.aimAlong(p, 1.0F);
                if (level.getGameTime() % 10 == 0) cannon.setChanged();
            }
        }
        if (cannon.fuse > 0) {
            Vec3 v = cannon.pivot().add(cannon.direction().scale(-0.9));
            if (cannon.fuse % 4 == 0) server.sendParticles(ParticleTypes.SMALL_FLAME, v.x, v.y + 0.25, v.z, 1, 0.02, 0.02, 0.02, 0.0);
            if (--cannon.fuse == 0) cannon.fireLoaded(server);
            return;
        }
        if (cannon.crew == Crew.PLAYER || --cannon.cooldown > 0) return;
        cannon.cooldown = 20;
        boolean manned = cannon.hasOperator(3.6);
        // the war table of a legendary fortress can make its guns fire by themselves
        // and a fort taken by the pirates fires at will, on anyone who is not one of them
        int auto = cannon.crew == Crew.PIRATE || cannon.crew == Crew.NAVY ? dev.thievestides.fort.FortUpgrades.autoFire(server, pos, cannon.crew) : 0;
        if (cannon.crew == Crew.NAVY && manned) auto = 0;
        if (!manned && auto == 0) return;
        Entity target = cannon.findTarget(server, pos, cannon.crew == Crew.PIRATE && auto > 0);
        if (target == null) return;
        cannon.fireAt(server, target);
        cannon.cooldown = 90 + level.random.nextInt(40);
        if (!manned && auto == 1) cannon.cooldown *= 2;
    }

    private boolean belongs(LivingEntity e) {
        return switch (crew) {
            case PIRATE -> e instanceof PirateEntity;
            case NAVY -> e instanceof NavyEntity;
            case MERCHANT -> e instanceof MerchantEntity;
            case PLAYER -> false;
        };
    }

    private boolean hasOperator(double radius) {
        if (level == null) return false;
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(radius, 2.0, radius), e -> e.isAlive() && belongs(e)).isEmpty();
    }

    private boolean inArc(Vec3 from, Entity e) {
        float to = (float) (Mth.atan2(e.getZ() - from.z, e.getX() - from.x) * Mth.RAD_TO_DEG) - 90.0F;
        return Math.abs(Mth.wrapDegrees(to - facingYaw())) <= ARC;
    }

    @Nullable
    private Entity findTarget(ServerLevel level, BlockPos pos, boolean pirateFort) {
        Vec3 center = pivot();
        AABB area = new AABB(pos).inflate(RANGE, 24.0, RANGE);
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, e -> isHostileTo(e)
                || pirateFort && e.isAlive() && e instanceof net.minecraft.world.entity.monster.Enemy && !(e instanceof PirateEntity))) {
            double d = e.distanceToSqr(center);
            double range = RANGE;
            // Before the grudge, pirate cannons only fire at players who come close (not those of a pirate fort).
            if (crew == Crew.PIRATE && !pirateFort && !tortuga && e instanceof Player p && !Grudge.has(p)) range = 20.0;
            if (d < 30.0 || d > range * range || d >= bestDist || !inArc(center, e)) continue;
            bestDist = d;
            best = e;
        }
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, area, s -> s.sinkingTicks() == 0 && isEnemyShip(s))) {
            double d = ship.distanceToSqr(center);
            if (d < 30.0 || d > RANGE * RANGE || d >= bestDist || !inArc(center, ship)) continue;
            bestDist = d;
            best = ship;
        }
        return best == null ? null : best.getRootVehicle();
    }

    private boolean isEnemyShip(ShipEntity ship) {
        if (tortuga) return ship.cls.faction == Faction.NAVY;
        return crew == Crew.PIRATE ? ship.cls.faction != Faction.PIRATE : ship.cls.faction == Faction.PIRATE;
    }

    private boolean isHostileTo(LivingEntity e) {
        if (!e.isAlive() || e.getTags().contains(NavyEntity.PRISONER)) return false;
        if (tortuga) {
            // Tortuga's guns: the Navy, and the players the island counts as enemies
            if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && !dev.thievestides.PirateStanding.friend(p);
            return e instanceof NavyEntity;
        }
        if (crew == Crew.PIRATE) {
            if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
            if (e instanceof NavyEntity || e instanceof dev.thievestides.entity.MerchantEntity) return true;
            var id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            return id != null && id.getNamespace().equals("recruits");
        }
        if (crew == Crew.NAVY && e instanceof Player p && !p.isCreative() && !p.isSpectator()
                && dev.thievestides.Standing.rank(p) == dev.thievestides.Standing.Rank.OUTLAW) return true;   // like the Navy's ships
        return e instanceof PirateEntity || (crew == Crew.NAVY && e instanceof Enemy);
    }

    private void fireAt(ServerLevel level, Entity target) {
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.4, 0);
        Vec3 c = pivot();
        float base = facingYaw();
        yaw = base + Mth.clamp(Mth.wrapDegrees((float) (Mth.atan2(aim.z - c.z, aim.x - c.x) * Mth.RAD_TO_DEG) - 90.0F - base), -MAX_TRAVERSE, MAX_TRAVERSE);
        Vec3 from = pivot();
        float y = yaw * Mth.DEG_TO_RAD;
        Vec3 muzzle = from.add(new Vec3(-Mth.sin(y), 0, Mth.cos(y)).scale(MUZZLE));
        pitch = Mth.clamp((float) Math.toDegrees(Ballistics.fire(level, muzzle, aim, 2.5F, null, 14.0F)), MIN_PITCH, MAX_PITCH);
        showAimedBarrel();
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        sync();
    }

    // ------------------------------------------------------------------ data

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Crew", crew.name());
        tag.putBoolean("Powder", powder);
        tag.putBoolean("Ball", ball);
        if (basalt) tag.putBoolean("Basalt", true);
        tag.putFloat("Yaw", yaw);
        if (tortuga) tag.putBoolean("Tortuga", true);
        tag.putFloat("Pitch", pitch);
        tag.putInt("Fuse", fuse);
        if (manner != null) tag.putUUID("Manner", manner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Crew")) {
            try {
                crew = Crew.valueOf(tag.getString("Crew"));
            } catch (IllegalArgumentException e) {
                crew = Crew.PIRATE;
            }
        } else if (tag.contains("Pirate")) {
            crew = tag.getBoolean("Pirate") ? Crew.PIRATE : Crew.PLAYER;
        }
        tortuga = tag.getBoolean("Tortuga");
        powder = tag.getBoolean("Powder");
        ball = tag.getBoolean("Ball");
        basalt = tag.getBoolean("Basalt");
        if (tag.contains("Yaw")) yaw = tag.getFloat("Yaw");
        pitch = tag.getFloat("Pitch");
        fuse = tag.getInt("Fuse");
        manner = tag.hasUUID("Manner") ? tag.getUUID("Manner") : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(2.5);
    }
}
