package mezz.jei.api.registration;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Compile-time stub (JEI 15.x); not packaged. */
public interface IRecipeRegistration {
    void addItemStackInfo(ItemStack ingredient, Component... descriptionComponents);
}
