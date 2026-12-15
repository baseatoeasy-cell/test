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
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * v2.32.0 - the dragons' fire (Drake de Vesh, Varkhûn). Alexandre, under an enchanted golden apple (Fire Resistance),
 * took nothing from their breath and fireballs: their fire is now its own damage ({@code behemothmoon:dragon_fire},
 * outside the minecraft:is_fire tag), which Fire Resistance does not stop and armour still reduces. Also the fireballs'
 * craters (blocks broken, embers set; mobGriefing respected) and the burning ground under a breath.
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

    /** A crater: blocks within the radius that an explosion could break (blast resistance under 9) are destroyed (a third drop). */
    public static void crater(Level level, Vec3 c, double radius, Entity owner) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        sl.sendParticles(radius > 3 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, c.x, c.y, c.z, radius > 3 ? 1 : 3, radius * .3, radius * .2, radius * .3, 0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, (float) (1.5 + radius * .4), 0.8F + level.random.nextFloat() * 0.2F);
        if (!sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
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
            if (s.isAir() || !s.getFluidState().isEmpty() || s.getDestroySpeed(level, p) < 0 || s.getBlock().getExplosionResistance() >= 9.0F || s.hasBlockEntity()) {
                continue;
            }
            level.destroyBlock(p, level.random.nextInt(3) == 0, owner);
        }
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, -r, -r), o.offset(r, r, r))) {
            if (level.random.nextInt(4) == 0) {
                ignite(level, p.immutable());
            }
        }
    }

    /** Fire on the ground at a point (on the first solid block under it, within 3 blocks), mobGriefing respected. */
    public static void ignite(Level level, BlockPos at) {
        if (!(level instanceof ServerLevel sl) || !sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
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
    public static void scorch(Level level, Vec3 end) {
        if (level.random.nextInt(3) == 0) {
            ignite(level, BlockPos.containing(end.x + level.random.nextGaussian() * .8, end.y + .5, end.z + level.random.nextGaussian() * .8));
        }
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();
}
