package dev.behemothmoon.robot;

import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * v2.52.0 (Alexandre, 02/01/2027: the Create robot may build to reach the ores above it, with blocks that the player can break, that the robot
 * does not take back, and that vanish after a minute or two so as not to litter the place). Makeshift planks: they wear out in three steps, then
 * vanish and leave the place as it was (air, a plant, or the lava they were laid in). Never under somebody's feet: they wait.
 */
public class Planches extends BaseEntityBlock {

    public static final IntegerProperty USURE = IntegerProperty.create("wear", 0, 2);

    public Planches() {
        super(Properties.of().mapColor(MapColor.WOOD).strength(0.4F).sound(SoundType.WOOD).noLootTable().pushReaction(PushReaction.DESTROY));
        registerDefaultState(stateDefinition.any().setValue(USURE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(USURE);
    }

    private static int etape() {
        return Math.max(20, BMConfig.ROBOT_PLANKS_SECONDS.get() * 20 / 3);
    }

    @Override
    public void onPlace(BlockState s, Level w, BlockPos at, BlockState avant, boolean pousse) {
        if (!avant.is(this)) {
            w.scheduleTick(at, this, etape());
        }
    }

    @Override
    public void tick(BlockState s, ServerLevel w, BlockPos at, RandomSource h) {
        if (s.getValue(USURE) < 2) {
            w.setBlock(at, s.setValue(USURE, s.getValue(USURE) + 1), Block.UPDATE_CLIENTS);
            w.scheduleTick(at, this, etape());
        } else if (!w.getEntitiesOfClass(LivingEntity.class, new AABB(at).move(0.0D, 1.0D, 0.0D).inflate(0.3D, 0.0D, 0.3D), LivingEntity::isAlive).isEmpty()) {
            w.scheduleTick(at, this, 40);
        } else {
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D, 18, 0.3D, 0.3D, 0.3D, 0.02D);
            w.playSound(null, at, SoundType.WOOD.getBreakSound(), SoundSource.BLOCKS, 0.35F, 0.8F + h.nextFloat() * 0.3F);
            w.setBlock(at, avant(w, at), Block.UPDATE_ALL);
        }
    }

    /** What was there before them. */
    static BlockState avant(Level w, BlockPos at) {
        return w.getBlockEntity(at) instanceof Entite e ? e.avant : Blocks.AIR.defaultBlockState();
    }

    /** Broken before their time: the lava or the water they were laid in comes back. */
    @Override
    public void onRemove(BlockState s, Level w, BlockPos at, BlockState apres, boolean pousse) {
        BlockState avant = avant(w, at);
        super.onRemove(s, w, at, apres, pousse);
        if (apres.isAir() && !avant.getFluidState().isEmpty() && w.getServer() != null) {
            BlockPos la = at.immutable();
            w.getServer().tell(new TickTask(w.getServer().getTickCount() + 1, () -> {
                if (w.isLoaded(la) && w.getBlockState(la).isAir()) {
                    w.setBlock(la, avant, Block.UPDATE_ALL);
                }
            }));
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter w, BlockPos at, BlockState s) {
        return ItemStack.EMPTY;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos at, BlockState s) {
        return new Entite(at, s);
    }

    /** Remembers what the planks stand in the place of. */
    public static class Entite extends BlockEntity {

        private BlockState avant = Blocks.AIR.defaultBlockState();

        public Entite(BlockPos at, BlockState s) {
            super(ModBlocks.PLANCHES_ENTITE.get(), at, s);
        }

        void avant(BlockState s) {
            avant = s;
            setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.put("Before", NbtUtils.writeBlockState(avant));
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            avant = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), t.getCompound("Before"));
        }
    }
}
