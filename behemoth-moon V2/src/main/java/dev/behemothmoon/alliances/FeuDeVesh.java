package dev.behemothmoon.alliances;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** v2.49.0 - what melts in a basin over the Vesh Burner, by itself: {"ingredients": [{"item": ..., "count": 2}, ...], "result": {...}, "time": 200}. */
public final class FeuDeVesh implements Recipe<Container> {

    public record Part(Ingredient quoi, int combien) {
    }

    private final ResourceLocation id;
    public final List<Part> parts;
    public final ItemStack resultat;
    public final int temps;

    FeuDeVesh(ResourceLocation id, List<Part> parts, ItemStack resultat, int temps) {
        this.id = id;
        this.parts = parts;
        this.resultat = resultat;
        this.temps = temps;
    }

    /** How much to take from each of these places; null: something is missing. */
    @org.jetbrains.annotations.Nullable
    public int[] prend(List<ItemStack> places) {
        int[] n = new int[places.size()];
        for (Part q : parts) {
            int reste = q.combien;
            for (int i = 0; i < n.length && reste > 0; i++) {
                ItemStack s = places.get(i);
                if (!s.isEmpty() && q.quoi.test(s)) {
                    int k = Math.min(reste, s.getCount() - n[i]);
                    n[i] += k;
                    reste -= k;
                }
            }
            if (reste > 0) {
                return null;
            }
        }
        return n;
    }

    @Override
    public boolean matches(Container c, Level l) {
        return false; // (only the burner reads it)
    }

    @Override
    public ItemStack assemble(Container c, RegistryAccess a) {
        return resultat.copy();
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess a) {
        return resultat;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Alliances.LECTEUR_FEU.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Alliances.FEU.get();
    }

    static final class Lecteur implements RecipeSerializer<FeuDeVesh> {
        @Override
        public FeuDeVesh fromJson(ResourceLocation id, JsonObject o) {
            List<Part> l = new ArrayList<>();
            JsonArray a = GsonHelper.getAsJsonArray(o, "ingredients");
            for (JsonElement e : a) {
                l.add(new Part(Ingredient.fromJson(e), GsonHelper.getAsInt(e.getAsJsonObject(), "count", 1)));
            }
            return new FeuDeVesh(id, l, ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(o, "result")), GsonHelper.getAsInt(o, "time", 200));
        }

        @Override
        public FeuDeVesh fromNetwork(ResourceLocation id, FriendlyByteBuf b) {
            List<Part> l = b.readList(x -> new Part(Ingredient.fromNetwork(x), x.readVarInt()));
            return new FeuDeVesh(id, l, b.readItem(), b.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf b, FeuDeVesh r) {
            b.writeCollection(r.parts, (x, q) -> {
                q.quoi.toNetwork(x);
                x.writeVarInt(q.combien);
            });
            b.writeItem(r.resultat);
            b.writeVarInt(r.temps);
        }
    }
}
