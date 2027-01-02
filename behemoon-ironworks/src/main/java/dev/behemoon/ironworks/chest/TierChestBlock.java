package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.Tier;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

/**
 * The chests: true chests of Sophisticated Storage (two side by side make a double chest, its upgrades, its controller, its
 * sorting...), with the powers of their metal on top ({@link ChestPowers}). Broken, they keep what they hold: the two halves
 * of a double chest come as one item.
 */
public class TierChestBlock extends ChestBlock implements Tier.Holder {

    private final Tier tier;

    public TierChestBlock(Tier tier) {
        super(() -> tier.slots, () -> tier.upgrades, 3600000.0F);
        this.tier = tier;
    }

    @Override
    public Tier tier() {
        return tier;
    }

    // ---- the metal: the class below is made of wood

    @Override
    public SoundType getSoundType(BlockState state) {
        return SoundType.NETHERITE_BLOCK;
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return super.getDestroyProgress(state, player, level, pos) / 2.0F;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return tier.light;
    }

    /** Whatever tool breaks it, it drops: what it holds must never be lost. */
    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return true;
    }

    /** No wood in it, and no dye on it: two chests of the same metal always match. */
    @Override
    public ChestBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        ChestBlockEntity chest = new ChestBlockEntity(pos, state);
        chest.setWoodType(WoodType.ACACIA);
        return chest;
    }

    @Override
    protected void setRenderBlockRenderProperties(ItemStack stack, WoodStorageBlockEntity chest) {
        chest.setUpdateBlockRender();
    }

    @Override
    protected void addNameWoodAndTintData(ItemStack stack, WoodStorageBlockEntity chest) {
        if (chest.hasCustomName()) {
            stack.setHoverName(chest.getCustomName());
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(4) == 0) {
            level.addParticle(ChestPowers.particle(tier), pos.getX() + 0.1D + random.nextDouble() * 0.8D, pos.getY() + 0.9D, pos.getZ() + 0.1D + random.nextDouble() * 0.8D, 0.0D, 0.02D, 0.0D);
        }
    }

    // ---- its powers work even when no upgrade does

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        BlockEntityTicker<T> upgrades = super.getTicker(level, state, type);
        if (level.isClientSide || type != ModBlocks.CHEST_BLOCK_ENTITY_TYPE.get()) {
            return upgrades;
        }
        return (l, pos, s, entity) -> {
            if (upgrades != null) {
                upgrades.tick(l, pos, s, entity);
            }
            if (l instanceof ServerLevel server && entity instanceof ChestBlockEntity chest) {
                ChestPowers.work(server, pos, chest);
            }
        };
    }

    /** As the chests it comes from, but nothing above it keeps it shut. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity half)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide || hand == InteractionHand.OFF_HAND) {
            return InteractionResult.SUCCESS;
        }
        ChestBlockEntity chest = ChestContent.main(half);
        if (half.isPacked()) {
            ChestContent.giveBack(half);
        }
        if (tryItemInteraction(player, hand, chest, player.getItemInHand(hand), state.getValue(FACING), hit)) {
            return InteractionResult.SUCCESS;
        }
        player.awardStat(Stats.CUSTOM.get(Stats.OPEN_CHEST));
        BlockPos main = chest.getBlockPos();
        NetworkHooks.openScreen((ServerPlayer) player, new SimpleMenuProvider((id, inventory, p) -> new StorageContainerMenu(id, p, main), chest.getMenuDisplayName()),
                buffer -> StorageContainerMenu.writeMenuData(buffer, player, main));
        PiglinAi.angerNearbyPiglins(player, true);
        return InteractionResult.CONSUME;
    }

    /** Packing tape: of no use here. */
    @Override
    protected void packStorage(Player player, InteractionHand hand, WoodStorageBlockEntity chest, ItemStack tape) {
        player.displayClientMessage(Component.translatable("message.behemoon_ironworks.no_tape"), true);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server) {
            ChestItem.update(server, stack);
        }
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            ChestPowers.placed(chest, placer instanceof Player player ? player.getUUID() : null);
            if (placer instanceof Player player && chest.getBlockState().getValue(TYPE) != ChestType.SINGLE) {
                ChestPowers.grant(player, "double_chest");
            }
        }
    }

    // ---- broken, it keeps what it holds

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof ChestBlockEntity half) {
            if (half.isPacked()) {
                ChestContent.giveBack(half);
            }
            ChestBlockEntity main = ChestContent.main(half);
            if (!main.isLinkedStorage() && !ChestContent.isEmpty(main)) {
                ChestContent.copyExtras(main, half);
                half.setPacked(true); // from here on, the chest below does as with packing tape
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void addDropData(ItemStack stack, StorageBlockEntity entity) {
        if (entity instanceof ChestBlockEntity half) {
            ChestContent.take(half);
        }
        super.addDropData(stack, entity);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ChestBlockEntity chest) {
            addDropData(stack, chest);
        }
        return List.of(stack);
    }

    /** Removed by something that asked for no drop (a command, another mod): the full chest falls on the ground, not its hundreds of stacks. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel server) {
            if (tier.has(Tier.HELIORITE)) {
                ChestPowers.keepLoaded(server, pos, false);
            }
            if (!moving && level.getBlockEntity(pos) instanceof ChestBlockEntity half && !half.isBeingUpgraded() && !half.isPacked() && ChestContent.take(half)) {
                ItemStack stack = new ItemStack(this);
                addDropData(stack, half);
                ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack);
                item.setDefaultPickUpDelay();
                level.addFreshEntity(item);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** The place of the other half of a double chest. */
    @Nullable
    public static BlockPos otherHalf(BlockPos pos, BlockState state) {
        return state.getValue(TYPE) == ChestType.SINGLE ? null : pos.relative(getConnectedDirection(state));
    }

    public static boolean isDouble(ItemStack stack) {
        return ChestBlockItem.isDoubleChest(stack);
    }

    public static Direction facing(BlockState state) {
        return state.getValue(FACING);
    }
}
