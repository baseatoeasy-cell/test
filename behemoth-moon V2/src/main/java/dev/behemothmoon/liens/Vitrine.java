package dev.behemothmoon.liens;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.fusion.Fusions;
import dev.behemothmoon.fusion.Greffes;
import dev.behemothmoon.fusion.Souvenirs;
import dev.behemothmoon.fusion.Transcendance;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Heritages.Tenue;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.46.0 (Alexandre, 29/12: he looked for it in creative) - the creative tab "Behemoon and the Other Mods": everything the links brought,
 * in the order in which one uses it, with what is long to make already made: suits transcended, weapons grafted, a shard that remembers.
 */
public final class Vitrine {

    private Vitrine() {
    }

    /** One of another mod's things, with its tag; EMPTY without that mod. */
    public static ItemStack de(String id, String nbt) {
        Item i = ForgeRegistries.ITEMS.getValue(id.contains(":") ? new ResourceLocation(id) : BehemothMoon.id(id));
        if (i == null || i == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack s = new ItemStack(i);
        if (nbt != null) {
            try {
                s.setTag(TagParser.parseTag(nbt));
            } catch (CommandSyntaxException e) {
                BehemothMoon.LOGGER.warn("[Behemoon] {}: {}", id, nbt);
            }
        }
        return s;
    }

    private static void tous(List<ItemStack> l, String ids) {
        for (String i : ids.split(" ")) {
            l.add(de(i, null));
        }
    }

    public static List<ItemStack> objets() {
        List<ItemStack> l = new ArrayList<>();
        // the anvil that sets it all, the alloy and what makes it
        tous(l, "enclume_heliorite alliage_des_arts feuille_heliorite heliorite_chargee circuit_lunaire processeur_lunaire ame_de_sanguinite mysticalagriculture:heliorite_essence");
        tous(l, "blason_des_cinq");
        for (Tenue t : Tenue.values()) {
            for (String p : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                l.add(Transcendance.avec(new ItemStack(Heritages.objet(t.id + "_" + p))));
            }
        }
        for (Tenue t : Tenue.values()) {
            l.add(de("greffon_" + t.id, null));
        }
        for (Tenue t : Tenue.values()) {
            l.add(Greffes.avec(new ItemStack(Items.NETHERITE_SWORD), t));
        }
        tous(l, "sentinelles:ballista_turret sentinelles:heliorite_turret sentinelles:ballista_bolt"); // v2.47.0
        // v2.48.0 - the arsenal: what its mod is there to make
        tous(l, "peuples_lame peuples_arc peuples_marteau");
        for (String[] x : new String[][]{{"iceandfire", "lame_des_dragons"}, {"lunardynasty", "katana_khar_zuul"}, {"goldenwarden", "marteau_dore"}, {"artifacts", "relique_val relique_croissant relique_legion"},
                {"enigmaticlegacy", "anneau_coeur_noir"}, {"cataclysm", "ignitium_ecarlate cursium_lunaire"}, {"forbidden_arcanus", "sceau_eternel"},
                {"farmersdelight", "festin_des_trois_peuples plat_val plat_croissant plat_legion"}, {"behemoon_robotics", "tete_selenienne"},
                // v2.49.0 - lot 7
                {"behemothmoon", "black_nickel_ore raw_black_nickel black_nickel_ingot black_nickel_block etoile_tombee verre_d_etoile"}, {"create", "bruleur_de_vesh"}, {"mekanism", "module_lunaire"},
                {"ae2", "composant_heliorite cellule_heliorite cellule_heliorite_fluide"}, {"refinedstorage", "disque_heliorite disque_heliorite_fluide"}, {"ars_nouveau", "glyph_sceau_de_sang glyph_lumiere_de_jade glyph_maree_lunaire"},
                {"occultism", "serment_legionnaire sifflet_picore_lune"}, {"goety", "focus_ecarlate"}, {"evilcraft", "@sang soif_ysmera"}, {"immersive_aircraft", "quille_selenite"}}) {
            if (net.minecraftforge.fml.ModList.get().isLoaded(x[0])) {
                tous(l, x[1].replace("@sang ", ""));
                if (x[1].startsWith("@sang")) {
                    ItemStack f = de("sang_ysmera", null);
                    dev.behemothmoon.alliances.SangYsmera.met(f, dev.behemothmoon.alliances.SangYsmera.FIOLE, dev.behemothmoon.alliances.SangYsmera.FIOLE);
                    l.add(f);
                }
            }
        }
        tous(l, "prisme_des_mondes eclat_de_memoire");
        l.add(Souvenirs.de(EntityType.WITHER));
        tous(l, "statue_de_khar_zuul foyer_de_vesh eclat_de_faille cle_des_mondes");
        if (net.minecraftforge.fml.ModList.get().isLoaded("irons_spellbooks")) {
            l.addAll(dev.behemothmoon.sorts.Parchemins.tous());
        }
        // the machines' ways
        tous(l, "crushed_raw_lunar_silver crushed_raw_sanguinite dust_lunar_silver dust_sanguinite dirty_dust_lunar_silver dirty_dust_sanguinite clump_lunar_silver clump_sanguinite shard_lunar_silver shard_sanguinite");
        // seeds, bees, models, gems
        for (String c : new String[]{"lunar_silver", "sanguinite", "selenite", "heliorite", "drake_de_vesh", "lava_golem", "valcorne"}) {
            tous(l, "mysticalagriculture:" + c + "_seeds mysticalagriculture:" + c + "_essence");
        }
        for (String b : new String[]{"jade_du_val", "lunar_silver", "sanguinite", "heliorite"}) {
            l.add(de("productivebees:spawn_egg_configurable_bee", "{EntityTag:{type:\"behemothmoon:" + b + "\"}}"));
            l.add(de("productivebees:configurable_honeycomb", "{EntityTag:{type:\"behemothmoon:" + b + "\"}}"));
        }
        for (String m : new String[]{"tracker", "legionnaire", "drake_de_vesh", "lava_golem"}) {
            l.add(de("hostilenetworks:data_model", "{data_model:{id:\"behemothmoon:" + m + "\",data:0}}"));
        }
        tous(l, "behemoon_prediction");
        for (String g : new String[]{"val", "croissant", "legion", "vesh"}) {
            l.add(de("apotheosis:gem", "{gem:\"behemothmoon:" + g + "\",affix_data:{rarity:\"apotheosis:mythic\"}}"));
        }
        // (whatever the lists above forget)
        for (var r : List.of(Fusions.ITEMS, Liens.ITEMS)) {
            r.getEntries().forEach(i -> {
                if (l.stream().noneMatch(s -> s.is(i.get()))) {
                    l.add(new ItemStack(i.get()));
                }
            });
        }
        l.removeIf(ItemStack::isEmpty);
        return l;
    }
}
