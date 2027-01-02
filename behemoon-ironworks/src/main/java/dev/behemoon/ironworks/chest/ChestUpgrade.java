package dev.behemoon.ironworks.chest;

import com.progwml6.ironchest.common.block.IronChestsBlocks;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

/** Turns a placed chest (of Iron Chests, of Sophisticated Storage or the one before) into the next one, with everything it holds. A double chest takes two. */
public class ChestUpgrade extends Item {

    private final Tier tier;

    public ChestUpgrade(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public List<Block> from() {
        return tier != Tier.ENDERITE ? List.of(Ironworks.CHESTS.get(Tier.values()[tier.ordinal() - 1]).get())
                : List.of(IronChestsBlocks.DIAMOND_CHEST.get(), IronChestsBlocks.CRYSTAL_CHEST.get(), IronChestsBlocks.OBSIDIAN_CHEST.get(),
                ModBlocks.DIAMOND_CHEST.get(), ModBlocks.NETHERITE_CHEST.get());
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState before = level.getBlockState(pos);
        Player player = context.getPlayer();
        if (player == null || !from().contains(before.getBlock())) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        int used;
        if (entity instanceof ChestBlockEntity half) {
            ChestBlockEntity chest = ChestContent.main(half);
            BlockPos other = TierChestBlock.otherHalf(chest.getBlockPos(), chest.getBlockState());
            used = other == null ? 1 : 2;
            if (chest.isOpen() || chest.isPacked()) {
                return refuse(player, "in_use");
            }
            if (chest.isLinkedStorage()) {
                return refuse(player, "linked_storage");
            }
            if (stack.getCount() < used && !player.getAbilities().instabuild) {
                return refuse(player, "two_upgrades");
            }
            replace(server, chest, other, player);
        } else if (entity instanceof Container container) {
            used = 1;
            if (!container.stillValid(player) || level.players().stream().anyMatch(p -> p != player && p.containerMenu != p.inventoryMenu && p.distanceToSqr(pos.getCenter()) < 100.0D)) {
                return refuse(player, "in_use");
            }
            replace(server, pos, before, container, entity instanceof Nameable nameable ? nameable.getCustomName() : null, player);
        } else {
            return InteractionResult.PASS;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(used);
        }
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult refuse(Player player, String why) {
        player.displayClientMessage(Component.translatable("message.behemoon_ironworks." + why).withStyle(ChatFormatting.RED), true);
        return InteractionResult.FAIL;
    }

    /** A chest of Iron Chests. */
    private void replace(ServerLevel level, BlockPos pos, BlockState before, Container container, @Nullable Component name, Player player) {
        Map<Integer, ItemStack> held = new HashMap<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            held.put(i, container.getItem(i).copy());
        }
        container.clearContent();
        level.removeBlockEntity(pos);
        level.setBlock(pos, Ironworks.CHESTS.get(tier).get().defaultBlockState().setValue(TierChestBlock.FACING, before.getValue(BlockStateProperties.HORIZONTAL_FACING))
                .setValue(TierChestBlock.WATERLOGGED, before.hasProperty(BlockStateProperties.WATERLOGGED) && before.getValue(BlockStateProperties.WATERLOGGED)), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            ChestContent.fill(chest, held);
            if (name != null) {
                chest.setCustomName(name);
            }
            chest.getStorageWrapper().onInit(level);
            ChestPowers.placed(chest, player.getUUID());
            chest.tryToAddToController();
            WorldHelper.notifyBlockUpdate(chest);
        }
    }

    /** A chest of Sophisticated Storage, or one of ours: everything in it, its upgrades and its settings stay as they are. */
    private void replace(ServerLevel level, ChestBlockEntity main, @Nullable BlockPos otherPos, Player player) {
        List<BlockPos> halves = new ArrayList<>();
        halves.add(main.getBlockPos());
        if (otherPos != null) {
            halves.add(otherPos);
        }
        TierChestBlock block = Ironworks.CHESTS.get(tier).get();
        List<CompoundTag> saved = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        for (BlockPos pos : halves) {
            BlockState before = level.getBlockState(pos);
            states.add(block.defaultBlockState().setValue(TierChestBlock.FACING, before.getValue(TierChestBlock.FACING)).setValue(TierChestBlock.TYPE, before.getValue(TierChestBlock.TYPE))
                    .setValue(TierChestBlock.TICKING, before.getValue(TierChestBlock.TICKING)).setValue(TierChestBlock.WATERLOGGED, before.getValue(TierChestBlock.WATERLOGGED)));
            CompoundTag tag = new CompoundTag();
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity half) {
                half.closeMenusForThisBlock();
                half.setBeingUpgraded(true);
                half.saveAdditional(tag);
            }
            saved.add(tag);
        }
        halves.forEach(level::removeBlockEntity);
        for (int i = 0; i < halves.size(); i++) {
            level.setBlock(halves.get(i), states.get(i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        List<ChestBlockEntity> fresh = new ArrayList<>();
        for (int i = 0; i < halves.size(); i++) {
            if (level.getBlockEntity(halves.get(i)) instanceof ChestBlockEntity half) {
                half.setBeingUpgraded(true);
                half.load(saved.get(i));
                half.setWoodType(WoodType.ACACIA);
                StorageWrapper storage = half.getStorageWrapper();
                storage.setColors(-1, -1);
                half.changeStorageSize(tier.slots * (i == 0 ? halves.size() : 1) - storage.getInventoryHandler().getSlots(), tier.upgrades - storage.getUpgradeHandler().getSlots());
                fresh.add(half);
            }
        }
        for (ChestBlockEntity half : fresh) {
            half.setBeingUpgraded(false);
            half.getStorageWrapper().onInit(level);
            half.invalidateCaps();
            half.setChanged();
            half.setUpdateBlockRender();
            WorldHelper.notifyBlockUpdate(half);
            level.updateNeighborsAt(half.getBlockPos(), block);
        }
        ChestBlockEntity chest = fresh.get(0);
        chest.changeSlots(chest.getStorageWrapper().getInventoryHandler().getSlots());
        ChestPowers.placed(chest, player.getUUID());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add((tier == Tier.ENDERITE ? Component.translatable("tooltip.behemoon_ironworks.chest_upgrade.enderite")
                : Component.translatable("tooltip.behemoon_ironworks.upgrade", from().get(0).getName())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.behemoon_ironworks.chest_upgrade.double").withStyle(ChatFormatting.GRAY));
    }
}
