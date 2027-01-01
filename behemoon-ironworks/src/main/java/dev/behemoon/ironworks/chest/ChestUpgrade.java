package dev.behemoon.ironworks.chest;

import com.progwml6.ironchest.common.block.IronChestsBlocks;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Nameable;
import net.minecraft.world.SimpleContainer;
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
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Turns a placed chest into the next one, with everything it holds. */
public class ChestUpgrade extends Item {

    private final Tier tier;

    public ChestUpgrade(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    private List<Block> from() {
        return tier == Tier.ENDERITE ? List.of(IronChestsBlocks.DIAMOND_CHEST.get(), IronChestsBlocks.CRYSTAL_CHEST.get(), IronChestsBlocks.OBSIDIAN_CHEST.get())
                : List.of(Ironworks.CHESTS.get(Tier.values()[tier.ordinal() - 1]).get());
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState before = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        Player player = context.getPlayer();
        if (player == null || !from().contains(before.getBlock()) || !(entity instanceof Container container)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!container.stillValid(player) || level.players().stream().anyMatch(p -> p != player && p.containerMenu != p.inventoryMenu && p.distanceToSqr(pos.getCenter()) < 100.0D)) {
            player.displayClientMessage(Component.translatable("message.behemoon_ironworks.in_use").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        SimpleContainer held = new SimpleContainer(container.getContainerSize());
        for (int i = 0; i < held.getContainerSize(); i++) {
            held.setItem(i, container.getItem(i).copy());
        }
        Component name = entity instanceof Nameable nameable ? nameable.getCustomName() : null;
        ChestEntity old = entity instanceof ChestEntity chest ? chest : null;
        container.clearContent();
        level.removeBlockEntity(pos);
        Direction facing = before.getValue(BlockStateProperties.HORIZONTAL_FACING);
        boolean wet = before.hasProperty(BlockStateProperties.WATERLOGGED) && before.getValue(BlockStateProperties.WATERLOGGED);
        level.setBlock(pos, Ironworks.CHESTS.get(tier).get().defaultBlockState().setValue(TierChestBlock.FACING, facing).setValue(TierChestBlock.WATERLOGGED, wet), 3);
        if (level.getBlockEntity(pos) instanceof ChestEntity chest) {
            chest.copyFrom(held);
            if (old != null) {
                chest.copySettings(old);
            } else {
                chest.setOwner(player.getUUID());
            }
            if (name != null) {
                chest.setCustomName(name);
            }
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add((tier == Tier.ENDERITE ? Component.translatable("tooltip.behemoon_ironworks.chest_upgrade.enderite")
                : Component.translatable("tooltip.behemoon_ironworks.upgrade", from().get(0).getName())).withStyle(ChatFormatting.GRAY));
    }
}
