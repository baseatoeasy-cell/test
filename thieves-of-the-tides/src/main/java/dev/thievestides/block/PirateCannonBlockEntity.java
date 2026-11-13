package dev.thievestides.block;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.CannonballEntity;
import dev.thievestides.Grudge;
import dev.thievestides.entity.MarineEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public class PirateCannonBlockEntity extends BlockEntity {
    private static final double RANGE = 40.0;
    private static final float SPEED = 2.0F;
    private static final float GRAVITY = 0.03F;

    /** true: generated on a pirate island (hostile to players); false: placed by a player (hostile to pirates/monsters). */
    private boolean pirate = true;
    private int cooldown = 40;

    public PirateCannonBlockEntity(BlockPos pos, BlockState state) {
        super(ThievesTides.CANNON_BE.get(), pos, state);
    }

    public void setPirate(boolean pirate) {
        this.pirate = pirate;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PirateCannonBlockEntity cannon) {
        if (--cannon.cooldown > 0) return;
        cannon.cooldown = 20;
        Entity target = cannon.findTarget(level, pos);
        if (target == null) return;
        cannon.fire((ServerLevel) level, pos, state, target);
        cannon.cooldown = 80 + level.random.nextInt(30);
    }

    @Nullable
    private Entity findTarget(Level level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        AABB area = new AABB(pos).inflate(RANGE, 24.0, RANGE);
        Entity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, this::isHostileTo)) {
            double d = e.distanceToSqr(center);
            double range = RANGE;
            // Before the grudge, island cannons only fire at players who come close.
            if (pirate && e instanceof Player p && !Grudge.has(p)) range = 20.0;
            if (d < 25.0 || d > range * range || d >= bestDist) continue;
            bestDist = d;
            best = e;
        }
        if (!pirate) {
            for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, area, s -> s.cls.isPirate() && s.sinkingTicks() == 0)) {
                double d = ship.distanceToSqr(center);
                if (d > RANGE * RANGE || d >= bestDist) continue;
                bestDist = d;
                best = ship;
            }
        }
        if (best == null) return null;
        // Aim at the boat/ship the target is sailing, if any.
        return best.getRootVehicle();
    }

    private boolean isHostileTo(LivingEntity e) {
        if (!e.isAlive()) return false;
        if (pirate) {
            if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
            if (e instanceof MarineEntity || e instanceof NavyOfficerEntity) return true;
            var id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            return id != null && id.getNamespace().equals("recruits");
        }
        return e instanceof PirateEntity || e instanceof Enemy;
    }

    private void fire(ServerLevel level, BlockPos pos, BlockState state, Entity target) {
        Direction facing = state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        double sx = pos.getX() + 0.5 + facing.getStepX() * 0.9;
        double sy = pos.getY() + 0.75;
        double sz = pos.getZ() + 0.5 + facing.getStepZ() * 0.9;

        double tx = target.getX() - sx;
        double tz = target.getZ() - sz;
        double ty = target.getY(0.5) - sy;
        double horizontal = Math.sqrt(tx * tx + tz * tz) * 1.08; // a little extra for air drag
        double v2 = SPEED * SPEED;
        double disc = v2 * v2 - GRAVITY * (GRAVITY * horizontal * horizontal + 2 * ty * v2);
        double angle = disc < 0 ? Math.PI / 4 : Math.atan((v2 - Math.sqrt(disc)) / (GRAVITY * horizontal));

        double dirX = tx / Math.max(0.001, Math.sqrt(tx * tx + tz * tz));
        double dirZ = tz / Math.max(0.001, Math.sqrt(tx * tx + tz * tz));
        CannonballEntity ball = new CannonballEntity(level, sx, sy, sz);
        ball.shoot(dirX * Math.cos(angle), Math.sin(angle), dirZ * Math.cos(angle), SPEED, 2.5F);
        level.addFreshEntity(ball);

        level.playSound(null, pos, ThievesTides.CANNON_FIRE.get(), SoundSource.BLOCKS, 4.0F, 0.9F + level.random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.EXPLOSION, sx, sy, sz, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, sx, sy, sz, 20, 0.2, 0.2, 0.2, 0.05);
        level.sendParticles(ParticleTypes.FLAME, sx, sy, sz, 6, 0.1, 0.1, 0.1, 0.03);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Pirate", pirate);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Pirate")) pirate = tag.getBoolean("Pirate");
    }
}
