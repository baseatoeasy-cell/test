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
    public static final float PIVOT_Y = 9.6F / 16.0F;
    private static final double RANGE = 44.0;
    private static final float ARC = 60.0F;

    private Crew crew = Crew.PIRATE;
    private boolean powder;
    private boolean ball;
    private float yaw;
    private float pitch;
    private int cooldown = 40;
    private int fuse;
    @Nullable private UUID gunner;
    /** Client: ticks of recoil animation left. */
    public int recoil;

    public PirateCannonBlockEntity(BlockPos pos, BlockState state) {
        super(ThievesTides.CANNON_BE.get(), pos, state);
        yaw = facingYaw();
    }

    private float facingYaw() {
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
                if (!player.getAbilities().instabuild) held.shrink(1);
                level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 0.6F);
                say(player, "message.thieves_tides.cannon.loaded", ChatFormatting.GREEN);
                sync();
            }
        } else if (powder && ball) {
            float base = facingYaw();
            yaw = base + Mth.clamp(Mth.wrapDegrees(player.getYRot() - base), -55.0F, 55.0F);
            pitch = Mth.clamp(-player.getXRot(), -8.0F, 42.0F);
            showAimedBarrel();
            if (held.is(Items.FLINT_AND_STEEL)) held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            lightFuse(player);
        } else {
            say(player, powder ? "message.thieves_tides.cannon.need_ball" : "message.thieves_tides.cannon.empty", ChatFormatting.GRAY);
        }
        return InteractionResult.CONSUME;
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

    private Vec3 pivot() {
        return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + PIVOT_Y, worldPosition.getZ() + 0.5);
    }

    private void fireLoaded(ServerLevel level) {
        Vec3 dir = direction();
        Vec3 from = pivot().add(dir.scale(1.35));
        CannonballEntity shot = new CannonballEntity(level, from.x, from.y, from.z);
        shot.setDamage(20.0F);
        if (gunner != null) {
            Player owner = level.getPlayerByUUID(gunner);
            if (owner != null) shot.setOwner(owner);
        }
        shot.shoot(dir.x, dir.y, dir.z, 2.4F, 0.6F);
        level.addFreshEntity(shot);
        Ballistics.blast(level, from, SoundSource.BLOCKS);
        powder = false;
        ball = false;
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
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 0.0, 0.03, 0.0);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PirateCannonBlockEntity cannon) {
        ServerLevel server = (ServerLevel) level;
        if (cannon.fuse > 0) {
            if (cannon.fuse % 4 == 0) server.sendParticles(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 1, 0.02, 0.02, 0.02, 0.0);
            if (--cannon.fuse == 0) cannon.fireLoaded(server);
            return;
        }
        if (cannon.crew == Crew.PLAYER || --cannon.cooldown > 0) return;
        cannon.cooldown = 20;
        if (!cannon.hasOperator(3.6)) return;
        Entity target = cannon.findTarget(server, pos);
        if (target == null) return;
        cannon.fireAt(server, target);
        cannon.cooldown = 90 + level.random.nextInt(40);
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
    private Entity findTarget(ServerLevel level, BlockPos pos) {
        Vec3 center = pivot();
        AABB area = new AABB(pos).inflate(RANGE, 24.0, RANGE);
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, this::isHostileTo)) {
            double d = e.distanceToSqr(center);
            double range = RANGE;
            // Before the grudge, pirate cannons only fire at players who come close.
            if (crew == Crew.PIRATE && e instanceof Player p && !Grudge.has(p)) range = 20.0;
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
        return crew == Crew.PIRATE ? ship.cls.faction != Faction.PIRATE : ship.cls.faction == Faction.PIRATE;
    }

    private boolean isHostileTo(LivingEntity e) {
        if (!e.isAlive()) return false;
        if (crew == Crew.PIRATE) {
            if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
            if (e instanceof NavyEntity) return true;
            var id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            return id != null && id.getNamespace().equals("recruits");
        }
        return e instanceof PirateEntity || (crew == Crew.NAVY && e instanceof Enemy);
    }

    private void fireAt(ServerLevel level, Entity target) {
        Vec3 from = pivot();
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.4, 0);
        double dx = aim.x - from.x, dz = aim.z - from.z;
        yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        Vec3 flat = new Vec3(dx, 0, dz).normalize();
        Vec3 muzzle = from.add(flat.scale(1.35));
        pitch = (float) Math.toDegrees(Ballistics.fire(level, muzzle, aim, 2.5F, null, 14.0F));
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
        tag.putFloat("Yaw", yaw);
        tag.putFloat("Pitch", pitch);
        tag.putInt("Fuse", fuse);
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
        powder = tag.getBoolean("Powder");
        ball = tag.getBoolean("Ball");
        if (tag.contains("Yaw")) yaw = tag.getFloat("Yaw");
        pitch = tag.getFloat("Pitch");
        fuse = tag.getInt("Fuse");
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
        return new AABB(worldPosition).inflate(1.5);
    }
}
