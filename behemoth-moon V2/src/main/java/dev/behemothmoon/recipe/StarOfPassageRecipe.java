package dev.behemothmoon.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;

/**
 * v2.18.0 - the Star of Passage's grid that never disappears: a shaped recipe whose keys may list alternatives, the
 * first item that exists in this game being used (the mod's item, else a vanilla stand-in decided with Alexandre:
 * "replace the slot"). The recipe itself is a plain shaped recipe (same as JEI, the book and the network see).
 */
public final class StarOfPassageRecipe {

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, BehemothMoon.MOD_ID);

    public static final RegistryObject<RecipeSerializer<ShapedRecipe>> SERIALIZER = SERIALIZERS.register("shaped_alternatives", Serializer::new);
    /** v2.20.0: grafts that keep the grafted item's tag (Plastron d'Envol de jade). */
    /** v2.46.0 - the bosses' scrolls (the class behind it is only opened by its recipes, that ask for Iron's Spells). */
    public static final RegistryObject<RecipeSerializer<net.minecraft.world.item.crafting.ShapelessRecipe>> PARCHEMIN = SERIALIZERS.register("parchemin", dev.behemothmoon.sorts.RecetteDeParchemin::new);
    public static final RegistryObject<RecipeSerializer<GraftRecipe>> GRAFT = SERIALIZERS.register("graft", () -> GraftRecipe.SERIALIZER);

    private StarOfPassageRecipe() {
    }

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }

    private static final class Serializer implements RecipeSerializer<ShapedRecipe> {
        @Override
        public ShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject copy = json.deepCopy();
            JsonObject key = copy.getAsJsonObject("key");
            for (Map.Entry<String, JsonElement> e : key.deepCopy().entrySet()) {
                if (e.getValue().isJsonArray()) {
                    JsonArray options = e.getValue().getAsJsonArray();
                    JsonElement chosen = options.get(options.size() - 1);
                    for (JsonElement o : options) {
                        String item = o.getAsJsonObject().get("item").getAsString();
                        if (ForgeRegistries.ITEMS.containsKey(new ResourceLocation(item))) {
                            chosen = o;
                            break;
                        }
                        BehemothMoon.LOGGER.info("Behemoth Moon: {} - {} is not in this game, its slot takes the next choice", id, item);
                    }
                    key.add(e.getKey(), chosen);
                }
            }
            return RecipeSerializer.SHAPED_RECIPE.fromJson(id, copy);
        }

        @Override
        public ShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ShapedRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    }
}
