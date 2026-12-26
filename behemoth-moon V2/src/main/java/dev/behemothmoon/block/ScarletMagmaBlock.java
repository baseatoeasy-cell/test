package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.MagmaBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Scarlet magma (v2.11.1): rock still molten under the Legion's ash. Like the game's magma block (no harm while
 * sneaking, nor to the fire-immune, nor with Frost Walker), but it burns four times as hard.
 * (To remember: the Legion's creatures, when they come, take no harm from it, nor from lava and fire.)
 */
public class ScarletMagmaBlock extends MagmaBlock {

    /** Four times the game's magma block (1). */
    public static final float DAMAGE = 4.0F;

    public ScarletMagmaBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level.dimension() == dev.behemothmoon.kharzuul.Revanche.MONDE) {
            return; // (the memory of the stone: its fires light the way, they are not one more enemy)
        }
        if (!entity.isSteppingCarefully() && entity instanceof LivingEntity living && !EnchantmentHelper.hasFrostWalker(living)) {
            entity.hurt(level.damageSources().hotFloor(), DAMAGE);
        }
        // not the game's own magma step, which would burn once more
    }
}
