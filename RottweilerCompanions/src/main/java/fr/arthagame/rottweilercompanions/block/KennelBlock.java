package fr.arthagame.rottweilercompanions.block;

import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import fr.arthagame.rottweilercompanions.registry.ModEntities;
import fr.arthagame.rottweilercompanions.item.RottweilerCollarItem;
import fr.arthagame.rottweilercompanions.registry.ModItems;
import fr.arthagame.rottweilercompanions.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerLevel;

public class KennelBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public KennelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        boolean seal = stack.is(ModItems.LINEAGE_SEAL.get());
        boolean collar = stack.is(ModItems.ROTTWEILER_COLLAR.get());
        if (!seal && !collar) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerLevel serverLevel = (ServerLevel) level;
        RottweilerEntity dog = ModEntities.ROTTWEILER.get().create(serverLevel);
        if (dog == null) return InteractionResult.FAIL;
        dog.moveTo(pos.getX() + 0.5D, pos.getY() + 1.02D, pos.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        if (collar) {
            // retour d'un chien tombé au combat : nom, âge, niveau et stats conservés
            RottweilerCollarItem.applyTo(stack, dog);
        } else {
            dog.setAge(RottweilerEntity.PUPPY_START_AGE);
        }
        dog.synchronizeGrowthStage();
        dog.tame(player);
        dog.commandMode(RottweilerEntity.DogMode.FOLLOW);
        if (collar) dog.setHealth(dog.getMaxHealth() * 0.5F);
        if (!serverLevel.addFreshEntity(dog)) return InteractionResult.FAIL;
        if (!player.getAbilities().instabuild || collar) stack.shrink(1);
        level.playSound(null, pos, ModSounds.WOOF.get(), SoundSource.NEUTRAL, 0.9F, collar ? 1.0F : 1.35F);
        serverLevel.sendParticles(collar ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.HEART,
                pos.getX() + 0.5D, pos.getY() + 1.4D, pos.getZ() + 0.5D, 6, 0.4D, 0.3D, 0.4D, 0.0D);
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            fr.arthagame.rottweilercompanions.ModAdvancements.award(serverPlayer, collar ? "revived" : "first_puppy");
        }
        if (collar) {
            player.displayClientMessage(Component.translatable("message.rottweilercompanions.revived", dog.getDisplayName()), true);
        }
        return InteractionResult.CONSUME;
    }
}
