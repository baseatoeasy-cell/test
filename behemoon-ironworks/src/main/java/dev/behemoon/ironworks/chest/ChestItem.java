package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.Tier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** The chests in the hand. What a chest holds when it is broken waits in the world's save ({@link ChestStore}). */
public class ChestItem extends BlockItem {

    private static final String KEY = "IronworksChest";

    private final Tier tier;

    public ChestItem(TierChestBlock block, Item.Properties properties) {
        super(block, properties);
        this.tier = block.tier();
    }

    static void store(ServerLevel level, ChestEntity chest, ItemStack stack) {
        if (chest.hasCustomName()) {
            stack.setHoverName(chest.getCustomName());
        }
        if (chest.isEmpty()) {
            return;
        }
        int used = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            used += chest.getItem(i).isEmpty() ? 0 : 1;
        }
        CompoundTag tag = stack.getOrCreateTagElement(KEY);
        tag.putUUID("Id", ChestStore.of(level.getServer()).put(chest.saveWithoutMetadata()));
        tag.putInt("Used", used);
    }

    static void giveBack(ServerLevel level, ChestEntity chest, ItemStack stack) {
        CompoundTag tag = stack.getTagElement(KEY);
        CompoundTag content = tag == null || !tag.hasUUID("Id") ? null : ChestStore.of(level.getServer()).take(tag.getUUID("Id"));
        if (content != null) {
            chest.load(content);
            chest.setChanged();
        }
    }

    public static int used(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(KEY);
        return tag == null ? 0 : tag.getInt("Used");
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
            if (entity.getAge() >= 0 && used(stack) > 0) {
                entity.setUnlimitedLifetime();
            }
            if (entity.getY() < entity.level().getMinBuildHeight() + 1) {
                entity.setNoGravity(true);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.setPos(entity.getX(), entity.level().getMinBuildHeight() + 2, entity.getZ());
                entity.setGlowingTag(true);
            }
        }
        return false;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return used(stack) > 0 ? 1 : super.getMaxStackSize(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.behemoon_ironworks.chest.slots", tier.slots).withStyle(tier.format));
        for (Tier power : Tier.values()) {
            if (tier.has(power)) {
                lines.add(Component.literal("• ").append(Component.translatable("tooltip.behemoon_ironworks.chest." + power.id)).withStyle(power == tier ? ChatFormatting.WHITE : ChatFormatting.GRAY));
            }
        }
        if (used(stack) > 0) {
            lines.add(Component.translatable("tooltip.behemoon_ironworks.chest.holds", used(stack), tier.slots).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return dev.behemoon.ironworks.client.TierChestRenderer.ItemRenderer.get();
            }
        });
    }
}
