package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.Tier;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

/** The chests in the hand. What a chest holds when it is broken waits in the world's save, as with every packed chest of Sophisticated Storage. */
public class ChestItem extends ChestBlockItem {

    /** Where the version 1.0.0 wrote the number of what the chest held ({@link ChestStore}). */
    private static final String FIRST_VERSION = "IronworksChest";

    private final TierChestBlock block;
    private final Tier tier;

    public ChestItem(TierChestBlock block, Item.Properties properties) {
        super(block, properties);
        this.block = block;
        this.tier = block.tier();
    }

    /** A chest picked up with the version 1.0.0: what it holds goes where Sophisticated Storage keeps it. */
    static void update(ServerLevel level, ItemStack stack) {
        CompoundTag old = stack.getTagElement(FIRST_VERSION);
        if (old == null || !(stack.getItem() instanceof ChestItem item)) {
            return;
        }
        stack.removeTagKey(FIRST_VERSION);
        CompoundTag content = old.hasUUID("Id") ? ChestStore.of(level.getServer()).take(old.getUUID("Id")) : null;
        if (content != null) {
            ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ZERO, item.block.defaultBlockState());
            ChestContent.fillFromFirstVersion(chest, content);
            item.block.addDropData(stack, chest);
        }
    }

    private static boolean isFull(ItemStack stack) {
        return isPacked(stack) || stack.getTagElement(FIRST_VERSION) != null;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level instanceof ServerLevel server) {
            update(server, stack);
        }
    }

    /** No dye. */
    @Override
    public boolean isTintable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** A full chest is never lost: nothing destroys it on the ground, it does not vanish with time, the void gives it back. */
    @Override
    public boolean canBeHurtBy(DamageSource source) {
        return false;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!entity.level().isClientSide) {
            if (entity.getAge() >= 0 && isFull(stack)) {
                entity.setUnlimitedLifetime();
            }
            if (entity.getY() < entity.level().getMinBuildHeight() + 1) {
                entity.setNoGravity(true);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.setPos(entity.getX(), entity.level().getMinBuildHeight() + 2, entity.getZ());
                entity.setGlowingTag(true);
            }
        }
        return super.onEntityItemUpdate(stack, entity);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return isFull(stack) ? 1 : super.getMaxStackSize(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        boolean twice = TierChestBlock.isDouble(stack);
        if (twice) {
            lines.add(Component.translatable("tooltip.behemoon_ironworks.chest.double").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.translatable("tooltip.behemoon_ironworks.chest.slots", tier.slots * (twice ? 2 : 1), tier.upgrades).withStyle(tier.format));
        for (Tier power : Tier.values()) {
            if (tier.has(power)) {
                lines.add(Component.literal("• ").append(Component.translatable("tooltip.behemoon_ironworks.chest." + power.id)).withStyle(power == tier ? ChatFormatting.WHITE : ChatFormatting.GRAY));
            }
        }
        super.appendHoverText(stack, level, lines, flag);
    }
}
