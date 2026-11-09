package fr.arthagame.rottweilercompanions.item;

import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import fr.arthagame.rottweilercompanions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Collier clouté : récupéré à la mort d'un Rottweiler apprivoisé.
 * Il garde son nom, son âge, son niveau et ses stats ; utilisé sur une niche, il ramène le chien.
 */
public class RottweilerCollarItem extends Item {
    public static final String TAG_DATA = "RottweilerData";
    public static final String TAG_AGE = "DogAge";
    public static final String TAG_NAME = "DogName";
    public static final String TAG_ARMOR = "DogArmor";

    public RottweilerCollarItem(Properties properties) {
        super(properties);
    }

    public static ItemStack fromDog(RottweilerEntity dog) {
        ItemStack stack = new ItemStack(ModItems.ROTTWEILER_COLLAR.get());
        CompoundTag data = new CompoundTag();
        dog.writeProgress(data);
        data.putInt(TAG_AGE, dog.getAge());
        if (dog.hasCustomName() && dog.getCustomName() != null) {
            data.putString(TAG_NAME, Component.Serializer.toJson(dog.getCustomName()));
        }
        if (!dog.getArmorStack().isEmpty()) data.put(TAG_ARMOR, dog.getArmorStack().save(new CompoundTag()));
        stack.getOrCreateTag().put(TAG_DATA, data);
        return stack;
    }

    @Nullable
    public static CompoundTag getData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_DATA) ? tag.getCompound(TAG_DATA) : null;
    }

    /** Applique le contenu du collier à un chien fraîchement créé. */
    public static void applyTo(ItemStack stack, RottweilerEntity dog) {
        CompoundTag data = getData(stack);
        if (data == null) {
            dog.setAge(RottweilerEntity.PUPPY_START_AGE);
            return;
        }
        dog.readProgress(data);
        dog.setAge(data.contains(TAG_AGE) ? data.getInt(TAG_AGE) : 0);
        if (data.contains(TAG_ARMOR)) dog.setArmorStack(ItemStack.of(data.getCompound(TAG_ARMOR)));
        if (data.contains(TAG_NAME)) {
            Component name = Component.Serializer.fromJson(data.getString(TAG_NAME));
            if (name != null) dog.setCustomName(name);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getData(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = getData(stack);
        if (data != null) {
            if (data.contains(TAG_NAME)) {
                Component name = Component.Serializer.fromJson(data.getString(TAG_NAME));
                if (name != null) tooltip.add(name.copy().withStyle(ChatFormatting.GOLD));
            }
            tooltip.add(Component.translatable("tooltip.rottweilercompanions.collar.level", data.getInt("Level")).withStyle(ChatFormatting.GRAY));
            if (data.contains(TAG_ARMOR)) {
                tooltip.add(ItemStack.of(data.getCompound(TAG_ARMOR)).getHoverName().copy().withStyle(ChatFormatting.BLUE));
            }
        }
        tooltip.add(Component.translatable("tooltip.rottweilercompanions.collar").withStyle(ChatFormatting.DARK_GRAY));
    }
}
