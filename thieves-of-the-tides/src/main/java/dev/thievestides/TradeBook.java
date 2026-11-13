package dev.thievestides;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the sea merchants sell and buy, all in doubloons. The list lives in config/thieves_tides_trades.json
 * (written with the defaults the first time) so a modpack can change it; items of mods that are not installed are skipped.
 */
public final class TradeBook {
    private record Entry(String item, int count, int price) {}

    private static final Map<String, List<Entry>> SELLS = new LinkedHashMap<>();
    private static final List<Entry> BUYS = new ArrayList<>();
    private static boolean loaded;

    private TradeBook() {}

    private static void sell(String category, String item, int count, int price) {
        SELLS.computeIfAbsent(category, k -> new ArrayList<>()).add(new Entry(item, count, price));
    }

    private static void defaults() {
        SELLS.clear();
        BUYS.clear();
        String a = "armory", p = "provisions", e = "exotic", m = "materials", s = "shipwright";
        sell(a, "thieves_tides:pirate_saber", 1, 14);
        sell(a, "thieves_tides:navy_cutlass", 1, 22);
        sell(a, "thieves_tides:flintlock_pistol", 1, 20);
        sell(a, "thieves_tides:musket", 1, 32);
        sell(a, "thieves_tides:pirate_cannon", 1, 22);
        sell(a, "thieves_tides:cannonball", 8, 6);
        sell(a, "minecraft:gunpowder", 8, 4);
        sell(a, "minecraft:crossbow", 1, 8);
        sell(a, "minecraft:shield", 1, 6);
        sell(a, "smallships:cannon", 1, 28);
        sell(a, "smallships:cannon_ball", 8, 8);
        sell(a, "supplementaries:cannonball", 4, 6);
        sell(a, "simple_weapons:electrum_scimitar", 1, 30);
        sell(p, "thieves_tides:rum", 2, 3);
        sell(p, "minecraft:bread", 8, 2);
        sell(p, "minecraft:cooked_cod", 8, 3);
        sell(p, "minecraft:golden_carrot", 8, 5);
        sell(p, "minecraft:cake", 1, 3);
        sell(p, "minecraft:honey_bottle", 3, 3);
        sell(p, "farmersdelight:rope", 8, 3);
        sell(p, "farmersdelight:canvas", 4, 4);
        sell(p, "aquamirae:sea_stew", 1, 3);
        sell(p, "aquamirae:poseidons_breakfast", 1, 6);
        sell(p, "upgrade_aquatic:cooked_pike", 4, 3);
        sell(p, "naturalist:cooked_catfish", 4, 3);
        sell(e, "minecraft:nautilus_shell", 1, 4);
        sell(e, "minecraft:heart_of_the_sea", 1, 28);
        sell(e, "minecraft:prismarine_crystals", 8, 5);
        sell(e, "minecraft:sponge", 2, 5);
        sell(e, "minecraft:name_tag", 1, 8);
        sell(e, "minecraft:saddle", 1, 8);
        sell(e, "minecraft:ender_pearl", 2, 6);
        sell(e, "minecraft:experience_bottle", 8, 8);
        sell(e, "aquamirae:pirate_pouch", 1, 10);
        sell(e, "aquamirae:treasure_pouch", 1, 14);
        sell(e, "aquamirae:ship_graveyard_echo", 1, 18);
        sell(e, "upgrade_aquatic:thrasher_tooth", 2, 8);
        sell(e, "waystones:warp_scroll", 1, 10);
        sell(e, "waystones:warp_stone", 1, 44);
        sell(e, "irons_spellbooks:arcane_essence", 4, 8);
        sell(e, "ars_nouveau:source_gem", 4, 6);
        sell(e, "artifacts:snorkel", 1, 30);
        sell(e, "artifacts:flippers", 1, 36);
        sell(e, "artifacts:golden_hook", 1, 40);
        sell(e, "artifacts:anglers_hat", 1, 30);
        sell(m, "minecraft:iron_ingot", 8, 4);
        sell(m, "minecraft:gold_ingot", 4, 5);
        sell(m, "minecraft:diamond", 1, 10);
        sell(m, "minecraft:emerald", 2, 5);
        sell(m, "minecraft:redstone", 16, 4);
        sell(m, "create:andesite_alloy", 8, 5);
        sell(m, "create:brass_ingot", 4, 8);
        sell(m, "create:zinc_ingot", 8, 5);
        sell(m, "mekanism:ingot_osmium", 8, 6);
        sell(m, "mekanism:ingot_steel", 4, 6);
        sell(m, "mysticalagriculture:prosperity_shard", 8, 6);
        sell(m, "mysticalagriculture:inferium_essence", 16, 5);
        sell(m, "powah:steel_energized", 2, 12);
        sell(m, "iceandfire:silver_ingot", 8, 5);
        sell(m, "twilightforest:ironwood_ingot", 4, 8);
        sell(s, "thieves_tides:ship_wheel", 1, 10);
        sell(s, "minecraft:compass", 1, 4);
        sell(s, "minecraft:map", 1, 2);
        sell(s, "minecraft:lantern", 4, 2);
        sell(s, "minecraft:spyglass", 1, 8);
        sell(s, "smallships:sail", 1, 10);
        sell(s, "smallships:oak_cog", 1, 30);
        sell(s, "smallships:spruce_brigg", 1, 60);
        sell(s, "smallships:dark_oak_galleon", 1, 96);
        sell(s, "create:white_sail", 8, 4);
        sell(s, "create:rope_pulley", 1, 8);
        sell(s, "supplementaries:rope", 16, 4);
        for (Object[] b : new Object[][]{{"minecraft:cod", 12, 2}, {"minecraft:salmon", 12, 2}, {"minecraft:leather", 8, 2}, {"minecraft:sugar_cane", 24, 2},
                {"minecraft:wheat", 24, 2}, {"minecraft:paper", 24, 2}, {"minecraft:iron_ingot", 8, 3}, {"minecraft:gold_ingot", 4, 4}, {"minecraft:emerald", 2, 5},
                {"minecraft:diamond", 1, 8}, {"minecraft:nautilus_shell", 1, 3}, {"minecraft:white_wool", 16, 2}, {"aquamirae:spinefish", 6, 3}}) {
            BUYS.add(new Entry((String) b[0], (Integer) b[1], (Integer) b[2]));
        }
    }

    private static JsonObject entryJson(Entry e) {
        JsonObject o = new JsonObject();
        o.addProperty("item", e.item());
        o.addProperty("count", e.count());
        o.addProperty("price", e.price());
        return o;
    }

    private static Entry entry(JsonElement el) {
        JsonObject o = el.getAsJsonObject();
        return new Entry(o.get("item").getAsString(), o.has("count") ? o.get("count").getAsInt() : 1, o.get("price").getAsInt());
    }

    /** Reads the trade file (or writes it the first time). */
    public static synchronized void load() {
        defaults();
        loaded = true;
        Path file = FMLPaths.CONFIGDIR.get().resolve("thieves_tides_trades.json");
        try {
            if (Files.exists(file)) {
                JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                Map<String, List<Entry>> sells = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> cat : root.getAsJsonObject("sells").entrySet()) {
                    List<Entry> list = new ArrayList<>();
                    for (JsonElement el : cat.getValue().getAsJsonArray()) list.add(entry(el));
                    sells.put(cat.getKey(), list);
                }
                List<Entry> buys = new ArrayList<>();
                for (JsonElement el : root.getAsJsonArray("buys")) buys.add(entry(el));
                if (!sells.isEmpty()) {
                    SELLS.clear();
                    SELLS.putAll(sells);
                    BUYS.clear();
                    BUYS.addAll(buys);
                }
            } else {
                JsonObject root = new JsonObject();
                root.addProperty("_comment", "Sea merchants of Thieves of the Tides. 'sells': what each kind of merchant sells (price in doubloons). 'buys': what they pay doubloons for.");
                JsonObject sells = new JsonObject();
                for (Map.Entry<String, List<Entry>> cat : SELLS.entrySet()) {
                    JsonArray arr = new JsonArray();
                    for (Entry e : cat.getValue()) arr.add(entryJson(e));
                    sells.add(cat.getKey(), arr);
                }
                root.add("sells", sells);
                JsonArray buys = new JsonArray();
                for (Entry e : BUYS) buys.add(entryJson(e));
                root.add("buys", buys);
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                Files.writeString(file, gson.toJson(root), StandardCharsets.UTF_8);
            }
        } catch (Exception ex) {
            LogUtils.getLogger().warn("Thieves of the Tides: could not read thieves_tides_trades.json, using the defaults", ex);
            defaults();
        }
    }

    private static void ensure() {
        if (!loaded) load();
    }

    public static synchronized List<String> categories() {
        ensure();
        return new ArrayList<>(SELLS.keySet());
    }

    public static String randomCategory(RandomSource random) {
        List<String> all = categories();
        return all.isEmpty() ? "armory" : all.get(random.nextInt(all.size()));
    }

    private static ItemStack stack(Entry e) {
        ResourceLocation id = ResourceLocation.tryParse(e.item());
        if (id == null || !ForgeRegistries.ITEMS.containsKey(id)) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, Math.min(e.count(), item.getMaxStackSize())));
    }

    public static synchronized MerchantOffers offers(String category, RandomSource random) {
        ensure();
        MerchantOffers offers = new MerchantOffers();
        List<Entry> pool = new ArrayList<>(SELLS.getOrDefault(category, List.of()));
        int n = 0;
        while (!pool.isEmpty() && n < 12) {
            Entry e = pool.remove(random.nextInt(pool.size()));
            ItemStack result = stack(e);
            if (result.isEmpty()) continue;
            int price = Math.max(1, Math.min(128, e.price()));
            ItemStack a = new ItemStack(ThievesTides.DOUBLOON.get(), Math.min(64, price));
            ItemStack b = price > 64 ? new ItemStack(ThievesTides.DOUBLOON.get(), price - 64) : ItemStack.EMPTY;
            offers.add(new MerchantOffer(a, b, result, 9999, 0, 0.0F));
            n++;
        }
        List<Entry> buys = new ArrayList<>(BUYS);
        int k = 0;
        while (!buys.isEmpty() && k < 4) {
            Entry e = buys.remove(random.nextInt(buys.size()));
            ItemStack cost = stack(e);
            if (cost.isEmpty()) continue;
            offers.add(new MerchantOffer(cost, new ItemStack(ThievesTides.DOUBLOON.get(), Math.max(1, Math.min(64, e.price()))), 9999, 0, 0.0F));
            k++;
        }
        return offers;
    }
}
