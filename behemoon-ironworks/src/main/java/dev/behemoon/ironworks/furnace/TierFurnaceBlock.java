package dev.behemoon.ironworks.furnace;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import ironfurnaces.blocks.furnaces.BlockIronFurnaceBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/** A furnace of Iron Furnaces (its screen, its augments, its settings), made of Enderite or of a metal of Behemoon. */
public class TierFurnaceBlock extends BlockIronFurnaceBase implements Tier.Holder {

    private final Tier tier;

    public TierFurnaceBlock(Tier tier) {
        super(BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK).strength(5.0F, 1200.0F)
                .lightLevel(state -> Math.max(tier.light, state.getValue(BlockStateProperties.LIT) ? 14 : 0)));
        this.tier = tier;
    }

    @Override
    public Tier tier() {
        return tier;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FurnaceEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != Ironworks.FURNACE_ENTITY.get() ? null : (l, pos, s, entity) -> ((FurnaceEntity) entity).work(l, pos, s);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BlockStateProperties.LIT)) {
            return;
        }
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        if (random.nextDouble() < 0.1D) {
            level.playLocalSound(x, pos.getY(), z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        double side = random.nextDouble() * 0.6D - 0.3D;
        double px = x + (facing.getAxis() == Direction.Axis.X ? facing.getStepX() * 0.52D : side);
        double pz = z + (facing.getAxis() == Direction.Axis.Z ? facing.getStepZ() * 0.52D : side);
        double py = pos.getY() + random.nextDouble() * 6.0D / 16.0D;
        level.addParticle(ParticleTypes.SMOKE, px, py, pz, 0.0D, 0.0D, 0.0D);
        level.addParticle(switch (tier) {
            case ENDERITE -> ParticleTypes.REVERSE_PORTAL;
            case LUNAR_SILVER -> ParticleTypes.END_ROD;
            case SANGUINITE -> ParticleTypes.CRIMSON_SPORE;
            case SELENITE -> ParticleTypes.SOUL_FIRE_FLAME;
            case HELIORITE -> ParticleTypes.SMALL_FLAME;
        }, px, py, pz, 0.0D, 0.0D, 0.0D);
    }
}
