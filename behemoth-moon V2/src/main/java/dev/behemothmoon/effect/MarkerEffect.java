package dev.behemothmoon.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * An effect with no gameplay impact, used as a visible status ("Behemoth Moon", "Happy Day")
 * and as a reliable signal: Enhanced Celestials applies the Behemoth one to players while our
 * lunar event is active, which lets this mod react without depending on EC's internal code.
 */
public class MarkerEffect extends MobEffect {

    public MarkerEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    /** Milk must not remove the marker. */
    @Override
    public List<ItemStack> getCurativeItems() {
        return new ArrayList<>();
    }
}
