package dev.behemothmoon.recipe;

import com.google.gson.JsonObject;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/**
 * v2.16.0: the recipe condition "behemothmoon:star_of_passage_recipe" - the provisional crafting grid of the Star of
 * Passage is loaded only while the common config option star_of_passage_recipe is true (it is by default).
 */
public final class StarRecipeCondition implements ICondition {

    public static final ResourceLocation ID = BehemothMoon.id("star_of_passage_recipe");
    public static final StarRecipeCondition INSTANCE = new StarRecipeCondition();

    private StarRecipeCondition() {
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        try {
            return BMConfig.getB(BMConfig.STAR_OF_PASSAGE_RECIPE);
        } catch (RuntimeException e) {
            return true; // config not loaded yet: keep the default
        }
    }

    public static final IConditionSerializer<StarRecipeCondition> SERIALIZER = new IConditionSerializer<>() {
        @Override
        public void write(JsonObject json, StarRecipeCondition value) {
        }

        @Override
        public StarRecipeCondition read(JsonObject json) {
            return INSTANCE;
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    };
}
