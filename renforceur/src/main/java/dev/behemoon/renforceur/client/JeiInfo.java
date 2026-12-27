package dev.behemoon.renforceur.client;

import dev.behemoon.renforceur.Reinforcement;
import dev.behemoon.renforceur.Renforceur;
import dev.behemoon.renforceur.RenforceurConfig;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** 1.3.0 - what the Reinforcer does and what it asks, in JEI (the figures come from the config). */
@JeiPlugin
public class JeiInfo implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Renforceur.MODID, "jei");
    }

    private static Component price(boolean behemoon) {
        Reinforcement.Cost c = RenforceurConfig.cost(behemoon);
        return Component.translatable("jei.renforceur.price", c.levels(), c.firstCount(), c.first().getDescription(), c.secondCount(), c.second().getDescription());
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        r.addIngredientInfo(new ItemStack(Renforceur.REINFORCER.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.renforceur.info").append(" ").append(price(false)),
                Component.translatable("jei.renforceur.info.behemoon", RenforceurConfig.BEHEMOON_BONUS.get()).append(" ").append(price(true)));
    }
}
