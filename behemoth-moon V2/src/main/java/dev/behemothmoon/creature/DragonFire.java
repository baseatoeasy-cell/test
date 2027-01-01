package dev.behemothmoon.creature;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * v2.32.0 - the dragons' fire (Drake de Vesh, Varkhûn). Alexandre, under an enchanted golden apple (Fire Resistance),
 * took nothing from their breath and fireballs: their fire is now its own damage ({@code behemothmoon:dragon_fire},
 * outside the minecraft:is_fire tag), which Fire Resistance does not stop and armour still reduces. Also the fireballs'
 * craters, the burning ground under a breath, and (v2.33.0) the way they force through everything.
 */
public final class DragonFire {

    public static final ResourceKey<DamageType> KEY = ResourceKey.create(Registries.DAMAGE_TYPE, BehemothMoon.id("dragon_fire"));

    private DragonFire() {
    }

    public static DamageSource source(Level level, Entity direct, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KEY), direct, owner);
    }

    public static boolean is(DamageSource s) {
        return s.is(KEY);
    }

    /**
     * v2.33.0 - may the dragons break blocks here? Alexandre: they break everything but the blocks that hold items,
     * whatever the mobGriefing rule says. A protection mod that explicitly forbids it (a claimed chunk) is still obeyed.
     */
    public static boolean mayBreak(Level level, Entity dragon) {
        if (dragon != null && dragon.getPersistentData().contains("Antre")) {
            return false; // v2.50.0: under the Chief's castle he breaks nothing
        }
        if (!(level instanceof ServerLevel) || dragon == null) {
            return level instanceof ServerLevel;
        }
        var ev = new net.minecraftforge.event.entity.EntityMobGriefingEvent(dragon);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(ev);
        return ev.getResult() != net.minecraftforge.eventbus.api.Event.Result.DENY;
    }

    /** Whether a dragon may break this block: not air, not a liquid, not unbreakable, not a block holding items. */
    public static boolean breakable(Level level, BlockPos p, BlockState s) {
        return !s.isAir() && !(s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) && s.getDestroySpeed(level, p) >= 0 && !s.hasBlockEntity();
    }

    /** A crater: every block within the radius is destroyed (a third drop), embers set around. */
    public static void crater(Level level, Vec3 c, double radius, Entity owner) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        sl.sendParticles(radius > 3 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, c.x, c.y, c.z, radius > 3 ? 1 : 3, radius * .3, radius * .2, radius * .3, 0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, (float) (1.5 + radius * .4), 0.8F + level.random.nextFloat() * 0.2F);
        Entity who = owner;
        if (!mayBreak(level, who)) {
            return;
        }
        int r = (int) Math.ceil(radius);
        BlockPos o = BlockPos.containing(c);
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, -r, -r), o.offset(r, r, r))) {
            double d = Math.sqrt(p.distToCenterSqr(c));
            if (d > radius - level.random.nextDouble() * 0.6) {
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (!breakable(level, p, s)) {
                continue;
            }
            level.destroyBlock(p, level.random.nextInt(3) == 0, owner);
        }
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, -r, -r), o.offset(r, r, r))) {
            if (level.random.nextInt(4) == 0) {
                ignite(level, p.immutable(), owner);
            }
        }
    }

    /** The end of a breath against a wall: it burns through (blocks within the radius gone, some fire). */
    public static void burn(Level level, Vec3 c, double radius, Entity dragon) {
        if (!mayBreak(level, dragon)) {
            return;
        }
        int r = (int) Math.ceil(radius);
        BlockPos o = BlockPos.containing(c);
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, -r, -r), o.offset(r, r, r))) {
            if (p.distToCenterSqr(c) > radius * radius) {
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (breakable(level, p, s)) {
                level.destroyBlock(p, level.random.nextInt(5) == 0, dragon);
                n++;
            }
        }
        if (n > 0 || level.random.nextInt(2) == 0) {
            ignite(level, o, dragon);
        }
    }

    /**
     * v2.33.0 - a dragon forces its way: every block in the box it is about to fill goes (a quarter drop, some with
     * the breaking dust), so trees, walls and rock never hold it, and it digs down to a prey hidden underground.
     * At most {@code max} blocks a tick.
     */
    public static int plough(Level level, net.minecraft.world.phys.AABB box, Entity dragon, int max) {
        if (!mayBreak(level, dragon)) {
            return 0;
        }
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(net.minecraft.util.Mth.floor(box.minX), net.minecraft.util.Mth.floor(box.minY), net.minecraft.util.Mth.floor(box.minZ),
                net.minecraft.util.Mth.floor(box.maxX - 1e-6), net.minecraft.util.Mth.floor(box.maxY - 1e-6), net.minecraft.util.Mth.floor(box.maxZ - 1e-6))) {
            BlockState s = level.getBlockState(p);
            if (!breakable(level, p, s) || s.getCollisionShape(level, p).isEmpty() && !s.is(net.minecraft.tags.BlockTags.LEAVES)) {
                continue;
            }
            if (level.random.nextInt(4) == 0) {
                level.destroyBlock(p, true, dragon);
            } else {
                if (level.random.nextInt(3) == 0) {
                    level.levelEvent(2001, p, net.minecraft.world.level.block.Block.getId(s));
                }
                level.removeBlock(p, false);
            }
            if (++n >= max) {
                break;
            }
        }
        return n;
    }

    /** Fire on the ground at a point (on the first solid block under it, within 3 blocks). */
    public static void ignite(Level level, BlockPos at, Entity dragon) {
        if (!mayBreak(level, dragon)) {
            return;
        }
        for (int k = 0; k < 3; k++) {
            BlockPos p = at.below(k);
            if (level.getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(level, p, net.minecraft.core.Direction.UP)
                    && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) {
                level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
                return;
            }
        }
    }

    /** The fire a breath leaves on the ground under its end. */
    public static void scorch(Level level, Vec3 end, Entity dragon) {
        if (level.random.nextInt(2) == 0) {
            ignite(level, BlockPos.containing(end.x + level.random.nextGaussian() * .8, end.y + .5, end.z + level.random.nextGaussian() * .8), dragon);
        }
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();
}
