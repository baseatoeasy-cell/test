package dev.linkedcrafting.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Identity of a kind of item: the item plus its NBT. Two stacks with the same key can be merged.
 */
public final class ItemKey {

    private final Item item;
    @Nullable
    private final CompoundTag tag;
    private final int hash;

    public ItemKey(ItemStack stack) {
        this.item = stack.getItem();
        CompoundTag t = stack.getTag();
        this.tag = t == null || t.isEmpty() ? null : t.copy();
        this.hash = 31 * System.identityHashCode(item) + (tag == null ? 0 : tag.hashCode());
    }

    public Item item() {
        return item;
    }

    public ItemStack toStack(int count) {
        ItemStack stack = new ItemStack(item, count);
        if (tag != null) {
            stack.setTag(tag.copy());
        }
        return stack;
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != item) {
            return false;
        }
        CompoundTag t = stack.getTag();
        if (t == null || t.isEmpty()) {
            return tag == null;
        }
        return t.equals(tag);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemKey other)) return false;
        return item == other.item && Objects.equals(tag, other.tag);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
