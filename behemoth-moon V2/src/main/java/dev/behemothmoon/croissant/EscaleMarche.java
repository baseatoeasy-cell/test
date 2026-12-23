package dev.behemothmoon.croissant;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;

/**
 * v2.36.0 - the Crescent's trades: two a rank, the first being ChatGPT's own (Interactions.json) and the second one that ties
 * the trade to the seas. Each gives 10 XP, so that a trade is an Apprentice after one exchange and a Master after 25, as in
 * his design; no emerald, the mod's own metals. Prices rise with a player who strikes them, as in the Val (ValMarket).
 */
public final class EscaleMarche {

    /** rank, first price, second price (or null), what is given, how many times. */
    public record Offre(int rang, String a, int na, String b, int nb, String out, int n, int fois) {
    }

    private static final String M = "behemothmoon:", V = "minecraft:";

    public static final Map<Escales.Metier, List<Offre>> OFFRES = Map.of(
            Escales.Metier.CARTOGRAPHE, List.of(
                    new Offre(1, V + "map", 1, V + "paper", 2, M + "carte_cotiere", 1, 12),
                    new Offre(1, M + "crescent_log", 6, null, 0, V + "paper", 12, 12),
                    new Offre(2, V + "paper", 3, M + "lunar_silver_ingot", 2, M + "carte_des_fonds", 1, 12),
                    new Offre(2, M + "lunar_silver_ingot", 3, V + "redstone", 2, V + "compass", 1, 8),
                    new Offre(3, M + "carte_cotiere", 1, M + "lunar_silver_ingot", 4, M + "carte_des_courants", 1, 8),
                    new Offre(3, M + "crescent_crystal", 4, M + "selenite_gem", 4, V + "spyglass", 1, 8),
                    new Offre(4, M + "behemoth_ingot", 1, M + "moon_pearls", 6, M + "balise_de_plongee", 3, 6),
                    new Offre(4, M + "behemoth_ingot", 3, M + "crescent_crystal", 12, M + "grappin_de_plongee", 1, 2),
                    new Offre(5, V + "compass", 1, M + "behemoth_ingot", 2, "aiguille", 1, 4),
                    // (v2.37.0, Alexandre: the way to Thalven is his very last trade, at Master)
                    new Offre(5, V + "map", 1, V + "paper", 4, M + "carte_des_ruines", 1, 3)),
            Escales.Metier.INTENDANTE, List.of(
                    new Offre(1, M + "gobie_des_greves_cru", 1, null, 0, M + "poisson_seche", 1, 16),
                    new Offre(1, M + "lamelle_varech_du_croissant", 8, null, 0, M + "prunelle_du_croissant", 5, 12),
                    new Offre(2, M + "seigle_embruns", 3, null, 0, M + "pain_des_embruns", 1, 16),
                    new Offre(2, M + "hareng_de_brume_cru", 8, null, 0, M + "lunar_silver_ingot", 1, 12),
                    new Offre(3, M + "gobie_des_greves_cru", 4, M + "crescent_log", 1, M + "gobie_des_greves_cuit", 4, 16),
                    new Offre(3, M + "sautefaille_cru", 4, M + "poisson_seche", 1, M + "friandise_du_loup", 4, 12),
                    new Offre(4, M + "prunelle_du_croissant", 4, null, 0, M + "compote_de_prunelles", 1, 16),
                    new Offre(4, M + "poisson_seche", 2, M + "lunar_silver_ingot", 1, M + "appat_des_chenaux", 6, 12),
                    new Offre(5, M + "poisson_seche", 1, M + "pain_des_embruns", 1, M + "ration_des_iles", 1, 16),
                    new Offre(5, M + "behemoth_ingot", 2, M + "voile_nacre", 1, M + "canne_des_iles", 1, 2)),
            Escales.Metier.VOILIER, List.of(
                    new Offre(1, V + "string", 3, null, 0, M + "cordage_du_croissant", 1, 16),
                    new Offre(1, M + "crescent_log", 4, null, 0, M + "crescent_boat", 1, 8),
                    new Offre(2, V + "white_wool", 2, V + "string", 1, M + "toile_du_croissant", 1, 16),
                    new Offre(2, M + "cordage_du_croissant", 2, M + "lunar_silver_ingot", 1, V + "lead", 2, 8),
                    new Offre(3, M + "cordage_du_croissant", 1, M + "crescent_log", 1, M + "amarre_du_croissant", 1, 12),
                    new Offre(3, M + "toile_du_croissant", 3, null, 0, M + "croissant_toile_nuit", 12, 12),
                    new Offre(4, M + "crescent_log", 2, M + "cordage_du_croissant", 1, M + "kit_de_radoub", 1, 12),
                    new Offre(4, M + "behemoth_ingot", 1, M + "toile_du_croissant", 4, M + "palmes_des_criques", 1, 3),
                    new Offre(5, M + "toile_du_croissant", 2, M + "cordage_du_croissant", 1, M + "voile_de_traversee", 1, 6),
                    new Offre(5, M + "behemoth_ingot", 3, M + "peau_de_sautefaille", 4, M + "harnais_du_croissant", 1, 2)));

    private EscaleMarche() {
    }

    static void installer() {
        MinecraftForge.EVENT_BUS.addListener(EscaleMarche::trades);
    }

    private static ItemStack stack(String id, int n) {
        Item i = id == null ? null : ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(id));
        return i == null || i == Items.AIR ? ItemStack.EMPTY : new ItemStack(i, n);
    }

    /** The goods of an offer; the needle points to this cartographer's own table. */
    public static ItemStack marchandise(Offre o, Entity trader) {
        if (!"aiguille".equals(o.out)) {
            return stack(o.out, o.n);
        }
        GlobalPos g = trader instanceof Villager v ? v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null) : null;
        return trader == null ? new ItemStack(Items.COMPASS) : EscaleObjets.aiguille(trader.level(), g == null ? trader.blockPosition() : g.pos());
    }

    private static void trades(VillagerTradesEvent e) {
        for (Escales.Metier m : Escales.Metier.values()) {
            var reg = Escales.METIERS.get(m);
            if (!reg.isPresent() || reg.get() != e.getType()) {
                continue;
            }
            for (Offre o : OFFRES.get(m)) {
                e.getTrades().get(o.rang).add((trader, random) -> {
                    ItemStack a = stack(o.a, o.na), b = stack(o.b, o.nb), out = marchandise(o, trader);
                    if (a.isEmpty() || out.isEmpty() || o.b != null && b.isEmpty()) {
                        BehemothMoon.LOGGER.warn("Behemoth Moon: the Crescent's offer {} is not possible", o);
                        return null;
                    }
                    return new MerchantOffer(a, b, out, o.fois, 10, 0.0F);
                });
            }
        }
    }
}
