package dev.behemothmoon.compat;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.fusion.Foyer;
import dev.behemothmoon.fusion.Greffes;
import dev.behemothmoon.fusion.Transcendance;
import dev.behemothmoon.heritage.Heritages.Tenue;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.45.0 (Alexandre, 28/12: "for the items that are harder to use, do not hesitate to put illustrations in JEI") - the tab "Step by step":
 * three pictures and three short sentences a page, on U as on R. A picture is either taken in the game (textures/gui/guide) or made of the
 * things themselves, that one can point at.
 */
public final class PasAPas {

    static final int W = 178, H = 150, PW = 66, PH = 40, HAUT = 13, PAS = 45;
    private static final int ENCRE = 0xFF404040, TITRE = 0xFF6B2A8C, NUIT = 0xFF241C2E, BORD = 0xFF120C18, CLAIR = 0xFF5A4A6C;

    /** A thing in a picture. */
    record Place(int x, int y, List<ItemStack> objets, boolean sortie) {
    }

    /** A line of a page: a picture of the game (or none), the things on it, the signs between them. */
    record Ligne(String photo, List<Place> places, String signes) {
    }

    /** A page: its name, what it is found on, its three lines; or a table (the fuels of the hearth). */
    public record Page(String cle, List<ItemStack> sur, List<Ligne> lignes, boolean tableau) {
    }

    static final RecipeType<Page> TYPE = RecipeType.create(BehemothMoon.MOD_ID, "pas_a_pas", Page.class);

    private PasAPas() {
    }

    // ------------------------------------------------------------------ small helpers

    private static ItemStack it(String id) {
        Item i = ForgeRegistries.ITEMS.getValue(id.contains(":") ? new ResourceLocation(id) : BehemothMoon.id(id));
        return i == null || i == Items.AIR ? ItemStack.EMPTY : new ItemStack(i);
    }

    private static ItemStack it(String id, int n) {
        ItemStack s = it(id);
        s.setCount(s.isEmpty() ? 0 : n);
        return s;
    }

    private static ItemStack avec(ItemStack s, String nbt) {
        try {
            if (!s.isEmpty()) {
                s.setTag(net.minecraft.nbt.TagParser.parseTag(nbt));
            }
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            BehemothMoon.LOGGER.warn("[Behemoon] JEI: {}", nbt);
        }
        return s;
    }

    private static List<ItemStack> tous(String ids) {
        List<ItemStack> l = new ArrayList<>();
        for (String i : ids.split(" ")) {
            l.add(it(i));
        }
        l.removeIf(ItemStack::isEmpty);
        return l;
    }

    private static Ligne photo(String nom) {
        return new Ligne(nom, List.of(), "");
    }

    /** One or two things, an arrow, what comes out. */
    private static Ligne donne(List<ItemStack> a, List<ItemStack> b, List<ItemStack> c) {
        return b == null ? new Ligne(null, List.of(new Place(8, 12, a, false), new Place(42, 12, c, true)), " >") : new Ligne(null, List.of(new Place(2, 12, a, false), new Place(23, 12, b, false), new Place(48, 12, c, true)), "+>");
    }

    /** v2.46.0 - the same at the Heliorite anvil, that stands under it. */
    private static Ligne enclume(List<ItemStack> a, List<ItemStack> b, List<ItemStack> c) {
        return new Ligne(null, List.of(new Place(2, 3, a, false), new Place(23, 3, b, false), new Place(48, 3, c, true), new Place(23, 21, un(it("enclume_heliorite")), false)), "e+>");
    }

    /** Things in rows of three. */
    private static Ligne rang(List<List<ItemStack>> l) {
        List<Place> p = new ArrayList<>();
        int lignes = (l.size() + 2) / 3;
        for (int i = 0; i < l.size(); i++) {
            int dans = Math.min(3, l.size() - i / 3 * 3);
            p.add(new Place(33 - dans * 10 + i % 3 * 20 + 2, 20 - lignes * 9 + i / 3 * 18 + 1, l.get(i), false));
        }
        return new Ligne(null, p, "");
    }

    private static Ligne rang(ItemStack... s) {
        List<List<ItemStack>> l = new ArrayList<>();
        for (ItemStack i : s) {
            if (!i.isEmpty()) {
                l.add(List.of(i));
            }
        }
        return rang(l);
    }

    private static List<ItemStack> un(ItemStack s) {
        return List.of(s);
    }

    private static ItemStack abeille(String b) {
        return avec(it("productivebees:spawn_egg_configurable_bee"), "{EntityTag:{type:\"behemothmoon:" + b + "\"}}");
    }

    private static ItemStack rayon(String b) {
        return avec(it("productivebees:configurable_honeycomb"), "{EntityTag:{type:\"behemothmoon:" + b + "\"}}");
    }

    private static ItemStack modele(String m) {
        return avec(it("hostilenetworks:data_model"), "{data_model:{id:\"behemothmoon:" + m + "\",data:12}}");
    }

    // ------------------------------------------------------------------ the pages

    private static void page(List<Page> l, String cle, String mods, String sur, Ligne... lignes) {
        for (String m : mods.split(" ")) {
            if (!m.isEmpty() && !ModList.get().isLoaded(m)) {
                return;
            }
        }
        for (Ligne g : lignes) {
            for (Place p : g.places) {
                if (p.objets.isEmpty() || p.objets.stream().anyMatch(ItemStack::isEmpty)) {
                    BehemothMoon.LOGGER.warn("[Behemoon] JEI: something is missing on the page {}", cle);
                    return;
                }
            }
        }
        l.add(new Page(cle, tous(sur), List.of(lignes), false));
    }

    public static List<Page> pages() {
        List<Page> l = new ArrayList<>();
        ItemStack epee = new ItemStack(Items.NETHERITE_SWORD), pleine = dev.behemothmoon.fusion.Souvenirs.de(net.minecraft.world.entity.EntityType.WITHER);
        String greffons = "greffon_thalven greffon_korvath greffon_ysmera greffon_legion greffon_khar_zuul";
        List<ItemStack> tousGreffons = tous(greffons), greffees = new ArrayList<>();
        for (Tenue t : Tenue.values()) {
            greffees.add(Greffes.avec(epee.copy(), t));
        }
        // the shard of memory
        page(l, "souvenir", "", "eclat_de_memoire statue_de_khar_zuul", donne(un(it("eclat_de_memoire")), un(new ItemStack(Items.WITHER_SPAWN_EGG)), un(pleine)), photo("souvenir_choix"), photo("souvenir_arene"));
        // the grafts
        page(l, "greffe", "", greffons + " enclume_heliorite", enclume(List.of(epee), tousGreffons, greffees), rang(new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.NETHERITE_AXE), new ItemStack(Items.BOW), new ItemStack(Items.CROSSBOW), new ItemStack(Items.TRIDENT)), photo("greffe_korvath"));
        page(l, "greffe_pouvoirs", "", greffons, photo("greffe_thalven"), photo("greffe_korvath"), photo("greffe_ysmera"));
        page(l, "greffe_pouvoirs2", "", greffons, photo("greffe_legion"), photo("greffe_khar_zuul"), rang(it("thalven_claw"), it("korvath_hammer"), it("legion_sword")));
        // the alloy of the five arts
        String arts = "alliage_des_arts feuille_heliorite heliorite_chargee circuit_lunaire processeur_lunaire ame_de_sanguinite";
        page(l, "alliage", "create mekanism ae2", arts, donne(un(it("heliorite")), List.of(it("sanguinite_ingot"), new ItemStack(Items.LAVA_BUCKET)), un(it("feuille_heliorite"))), donne(un(it("heliorite")), un(it("mekanism:pellet_antimatter")), un(it("heliorite_chargee"))),
                donne(un(it("circuit_lunaire")), List.of(it("ae2:fluix_crystal"), it("ae2:printed_silicon")), un(it("processeur_lunaire"))));
        page(l, "alliage2", "ars_nouveau mysticalagriculture draconicevolution mysticalagradditions", arts, donne(un(it("sanguinite_block")), List.of(it("ars_nouveau:source_gem"), it("fragment_de_basalte"), it("ecaille_de_vesh")), un(it("ame_de_sanguinite"))), rang(it("mysticalagriculture:heliorite_essence"), it("braise_de_vesh"), it("draconicevolution:awakened_draconium_ingot", 2)),
                donne(un(it("selenite_block")), List.of(it("feuille_heliorite"), it("heliorite_chargee"), it("processeur_lunaire"), it("ame_de_sanguinite"), it("mysticalagriculture:heliorite_essence")), un(it("alliage_des_arts"))));
        // the transcended suits
        List<ItemStack> avant = tous("thalven_chestplate korvath_chestplate ysmera_chestplate legion_chestplate khar_zuul_chestplate"), apres = new ArrayList<>();
        avant.forEach(s -> apres.add(Transcendance.avec(s.copy())));
        String pieces = "alliage_des_arts";
        for (Tenue t : Tenue.values()) {
            for (String p : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                pieces += " " + t.id + "_" + p;
            }
        }
        page(l, "transcendance", "", pieces + " enclume_heliorite", enclume(avant, un(it("alliage_des_arts")), apres), rang(Transcendance.avec(it("khar_zuul_helmet")), Transcendance.avec(it("khar_zuul_chestplate")), Transcendance.avec(it("khar_zuul_leggings")), Transcendance.avec(it("khar_zuul_boots"))), photo("transcendance"));
        // the prism
        page(l, "prisme", "", "prisme_des_mondes", photo("prisme_relique"), rang(it("heliorite_helmet"), it("thalven_chestplate"), it("legion_sword"), it("sanguinite_leggings"), it("selenite_boots"), it("ysmera_bracelet")),
                famille(Items.IRON_SWORD, "irons_spellbooks:gold_spell_book mekanism:mekasuit_helmet twilightforest:fiery_sword create:brass_hand"));
        page(l, "prisme2", "", "prisme_des_mondes", rang(new ItemStack(Items.SHIELD)), rang(new ItemStack(Items.TOTEM_OF_UNDYING)), rang(new ItemStack(Items.NETHERITE_SWORD)));
        // the turrets of Sentinelles made of Behemoon's materials
        page(l, "baliste", "sentinelles", "sentinelles:ballista_turret sentinelles:ballista_bolt legion_baliste", donne(un(it("legion_baliste")), List.of(it("sentinelles:turret_frame"), it("sanguinite_ingot", 4), it("fragment_de_basalte", 2), new ItemStack(Items.REDSTONE_BLOCK)), un(it("sentinelles:ballista_turret"))),
                rang(it("sentinelles:ballista_bolt"), new ItemStack(Items.COAL)), photo("tourelle_baliste"));
        page(l, "soleil", "sentinelles", "sentinelles:heliorite_turret", donne(un(it("sentinelles:sculk_turret")), List.of(it("heliorite", 3), it("selenite_gem", 2), it("sanguinite_block", 2), it("coeur_de_lava_golem")), un(it("sentinelles:heliorite_turret"))),
                photo("tourelle_soleil_1"), photo("tourelle_soleil_2"));
        // v2.48.0 - the arsenal
        page(l, "peuples", "", "peuples_lame peuples_arc peuples_marteau", donne(tous("selenite_sword lunar_silver_sword sanguinite_sword"), List.of(it("alliage_des_arts"), it("heliorite_block", 3), it("braise_de_vesh")), un(it("peuples_lame"))),
                rang(it("peuples_lame"), it("peuples_arc"), it("peuples_marteau")), photo("arme_marque"));
        if (ModList.get().isLoaded("iceandfire") || ModList.get().isLoaded("lunardynasty")) {
            page(l, "lames", "", "lame_des_dragons katana_khar_zuul", photo("dragon_souffle"), photo("katana_pas"), donne(un(it("lunardynasty:behemoth_katana").isEmpty() ? it("heliorite_sword") : it("lunardynasty:behemoth_katana")), un(it("khar_zuul_meteor")), un(it("katana_khar_zuul"))));
        }
        List<ItemStack> armes = tous("cataclysm:the_incinerator cataclysm:soul_render cataclysm:the_annihilator cataclysm:ancient_spear cataclysm:gauntlet_of_bulwark cataclysm:infernal_forge cataclysm:void_forge cataclysm:cursed_bow");
        if (!armes.isEmpty()) {
            page(l, "plaque", "cataclysm", "ignitium_ecarlate cursium_lunaire enclume_heliorite", enclume(armes, tous("ignitium_ecarlate cursium_lunaire"), armes.stream().map(s -> dev.behemothmoon.arsenal.Alliages.plaquer(s, "ignitium")).toList()),
                    rang(it("ignitium_ecarlate")), rang(it("cursium_lunaire")));
        }
        page(l, "sceau", "forbidden_arcanus", "sceau_eternel enclume_heliorite", enclume(un(it("khar_zuul_chestplate")), un(it("sceau_eternel")), un(dev.behemothmoon.arsenal.Alliages.sceller(it("khar_zuul_chestplate")))),
                rang(it("heliorite_sword"), it("peuples_lame"), it("vesh_chestplate"), it("khar_zuul_bow"), it("heliorite_pickaxe"), it("legion_dragon")), rang(it("sceau_eternel")));
        page(l, "reliques", "artifacts", "relique_val relique_croissant relique_legion", photo("reliques_curios"), rang(it("legionnaire_de_ligne_spawn_egg"), it("behemoth_ravager_spawn_egg"), it("lava_golem_spawn_egg")), rang(it("relique_val"), it("relique_croissant"), it("relique_legion")));
        page(l, "anneau", "enigmaticlegacy", "anneau_coeur_noir", rang(it("anneau_coeur_noir")), rang(new ItemStack(Items.GLISTERING_MELON_SLICE), new ItemStack(Items.GOLDEN_APPLE)), donne(un(it("anneau_coeur_noir")), un(it("braise_de_vesh")), un(it("anneau_coeur_noir"))));
        page(l, "marteau", "goldenwarden", "marteau_dore", donne(un(it("goldenwarden:ancient_golden_pickaxe")), List.of(it("goldenwarden:ancient_gold_block", 4), it("coeur_de_lava_golem"), it("heliorite_block")), un(it("marteau_dore"))), photo("marteau_cadre"), rang(new ItemStack(Items.STONE)));
        page(l, "festin", "farmersdelight", "festin_des_trois_peuples plat_val plat_croissant plat_legion", rang(it("plat_val"), it("plat_croissant"), it("plat_legion"), it("farmersdelight:cooking_pot")), photo("festin_table"), photo("festin_table2"));
        page(l, "automate", "", "tete_selenienne", rang(it("tete_selenienne"), it("selenite_block"), it("selenite_block")), photo("automate_gemmes"), photo("automate_rayon"));
        // v2.49.0 - lot 7
        page(l, "nickel", "", "black_nickel_ore raw_black_nickel black_nickel_ingot black_nickel_block", photo("nickel_noir"), rang(dev.behemothmoon.camp.Tempering.temper(it("heliorite_pickaxe"), 3)),
                rang(tous("bruleur_de_vesh module_lunaire cellule_heliorite disque_heliorite quille_selenite soif_ysmera").toArray(new ItemStack[0])));
        List<ItemStack> gemmes = new ArrayList<>(), montees = new ArrayList<>();
        for (String g : new String[]{"val", "croissant", "legion", "vesh"}) {
            gemmes.add(dev.behemothmoon.liens.Liens.gemme(g, "epic", net.minecraft.util.RandomSource.create()));
            montees.add(dev.behemothmoon.liens.Liens.gemme(g, "mythic", net.minecraft.util.RandomSource.create()));
        }
        gemmes.removeIf(ItemStack::isEmpty);
        montees.removeIf(ItemStack::isEmpty);
        page(l, "etoile", "", "etoile_tombee verre_d_etoile", photo("etoile_chute"), photo("etoile_au_sol"), gemmes.isEmpty() ? rang(it("verre_d_etoile")) : enclume(gemmes, un(it("verre_d_etoile")), montees));
        page(l, "bruleur", "create", "bruleur_de_vesh", donne(un(it("bruleur_de_vesh")), tous("braise_de_vesh ecaille_de_vesh"), un(it("bruleur_de_vesh"))), photo("bruleur"), photo("bruleur_bassine"));
        page(l, "fontes", "create", "bruleur_de_vesh raw_black_nickel raw_sanguinite raw_lunar_silver ignitium_ecarlate cursium_lunaire", donne(un(it("raw_black_nickel", 2)), un(it("lunar_coal")), un(it("black_nickel_ingot", 5))),
                donne(List.of(it("raw_sanguinite", 4), it("raw_lunar_silver", 4)), un(it("lunar_coal")), List.of(it("sanguinite_ingot", 14), it("lunar_silver_ingot", 14))),
                it("cataclysm:ignitium_ingot").isEmpty() ? rang(it("ignitium_ecarlate", 2)) : donne(List.of(it("cataclysm:ignitium_ingot"), it("cataclysm:cursium_ingot")), List.of(it("sanguinite_ingot", 4), it("heliorite")), List.of(it("ignitium_ecarlate", 2), it("cursium_lunaire", 2))));
        page(l, "cellules", "ae2", "composant_heliorite cellule_heliorite cellule_heliorite_fluide disque_heliorite disque_heliorite_fluide",
                donne(un(it("composant_heliorite")), tous("ae2:item_cell_housing ae2:fluid_cell_housing"), tous("cellule_heliorite cellule_heliorite_fluide")), rang(it("cellule_heliorite"), it("ae2:drive"), it("cellule_heliorite_fluide")),
                rang(tous("disque_heliorite refinedstorage:disk_drive disque_heliorite_fluide").toArray(new ItemStack[0])));
        page(l, "glyphes", "ars_nouveau", "glyph_sceau_de_sang glyph_lumiere_de_jade glyph_maree_lunaire", photo("glyphe_sang"), photo("glyphe_jade"), photo("glyphe_maree"));
        page(l, "serment", "occultism", "serment_legionnaire", rang(it("occultism:golden_sacrificial_bowl"), it("occultism:book_of_binding_bound_afrit"), it("serment_legionnaire")), photo("serment"), photo("serviteur"));
        page(l, "picore", "occultism", "sifflet_picore_lune", rang(it("occultism:golden_sacrificial_bowl"), it("occultism:book_of_binding_bound_foliot"), it("sifflet_picore_lune")), photo("picore_epaule"), photo("picore_minerai"));
        page(l, "pirates", "thieves_tides", "thieves_tides:basalt_cannonball thieves_tides:crescent_sails", donne(un(it("thieves_tides:cannonball", 8)), un(it("fragment_de_basalte")), un(it("thieves_tides:basalt_cannonball", 8))), photo("boulet_basalte"), photo("voiles_croissant"));
        page(l, "focus", "goety", "focus_ecarlate", rang(it("legionnaire_de_ligne_spawn_egg"), it("focus_ecarlate"), it("briseur_ecarlate_spawn_egg")), donne(un(it("focus_ecarlate")), un(it("goety:dark_wand")), un(it("legionnaire_de_ligne_spawn_egg"))), photo("releves"));
        page(l, "sang", "evilcraft", "sang_ysmera soif_ysmera", donne(un(it("sang_ysmera")), un(it("evilcraft:dark_tank")), un(it("evilcraft:bucket_blood"))), rang(it("soif_ysmera")), photo("soif_nova"));
        // v2.50.0 - the Lunar Module step by step; the furnaces and the chests of Behemoon Ironworks; AutonomRobotic's Create robot before every ore
        page(l, "module", "mekanism", "module_lunaire", photo("module_station"), donne(un(it("mekanism:mekasuit_bodyarmor")), un(it("module_lunaire")), un(it("mekanism:mekasuit_bodyarmor"))), rang(new ItemStack(Items.LAVA_BUCKET), it("legion_dragon")));
        String fours = "", coffres = "", iw = "behemoon_ironworks:";
        for (String t : new String[]{"enderite", "lunar_silver", "sanguinite", "selenite", "heliorite"}) {
            fours += iw + t + "_furnace " + iw + t + "_furnace_upgrade ";
            coffres += iw + t + "_chest " + iw + t + "_chest_upgrade ";
        }
        page(l, "fours", "behemoon_ironworks", fours.trim(), photo("fours_rangee"), donne(un(it("ironfurnaces:netherite_furnace")), un(it(iw + "enderite_furnace_upgrade")), un(it(iw + "enderite_furnace"))), rang(it("sanguinite_ingot"), it("selenite_gem"), it("heliorite")));
        page(l, "lien", "behemoon_ironworks", fours + iw + "ender_link " + iw + "heliorite_chest", rang(it(iw + "ender_link"), new ItemStack(Items.CHEST)), photo("lien_four"), rang(it(iw + "ender_link"), it(iw + "heliorite_chest")));
        page(l, "coffres", "behemoon_ironworks", coffres.trim(), photo("coffres_rangee"), photo("coffre_ecran"), rang(it(iw + "lunar_silver_chest"), it(iw + "sanguinite_chest"), it(iw + "selenite_chest"), it(iw + "heliorite_chest")));
        page(l, "robot", "behemoon_robotics", "behemoon_robotics:mechanical_head behemoon_robotics:create_robot_spawn_egg", rang(new ItemStack(Items.NETHERITE_PICKAXE), new ItemStack(Items.RAW_IRON), new ItemStack(Items.CHEST)),
                rang(it("deep_heliorite_ore"), it("selenite_gem"), new ItemStack(Items.ANCIENT_DEBRIS), new ItemStack(Items.DIAMOND)), rang(new ItemStack(Items.DEEPSLATE), new ItemStack(Items.NETHERRACK), new ItemStack(Items.END_STONE), it("deep_lunar_stone")));
        // the crest of the five
        List<ItemStack> plastrons = new ArrayList<>(apres);
        page(l, "blason", "", "blason_des_cinq", donne(plastrons, List.of(it("khar_zuul_meteor"), it("heliorite_block", 3)), un(it("blason_des_cinq"))), photo("blason_roue"), photo("blason_change"));
        // the bosses' spells
        if (ModList.get().isLoaded("irons_spellbooks")) {
            List<ItemStack> un = new ArrayList<>(), deux = new ArrayList<>();
            for (Tenue t : Tenue.values()) {
                un.add(dev.behemothmoon.sorts.Parchemins.de(t, 1));
                deux.add(dev.behemothmoon.sorts.Parchemins.de(t, 2));
            }
            String m = "thalven_geode korvath_ingot ysmera_sun legion_scale khar_zuul_meteor";
            page(l, "sorts", "irons_spellbooks", m, donne(tous(m), List.of(it("irons_spellbooks:legendary_ink"), it("heliorite"), new ItemStack(Items.PAPER)), un), rang(it("irons_spellbooks:gold_spell_book")),
                    donne(un, un(it("irons_spellbooks:legendary_ink")), deux));
            page(l, "sorts2", "irons_spellbooks", m, photo("sort_thalven"), photo("sort_korvath"), photo("sort_ysmera"));
            page(l, "sorts3", "irons_spellbooks", m, photo("sort_legion"), photo("sort_khar_zuul"), rang(un.toArray(new ItemStack[0])));
        }
        // the hearth of Vesh
        page(l, "foyer", "", "foyer_de_vesh lunar_coal lunar_coal_block ecaille_de_vesh braise_de_vesh coeur_de_lava_golem", rang(it("lunar_coal"), it("ecaille_de_vesh"), it("braise_de_vesh"), it("coeur_de_lava_golem"), it("lunar_coal_block")), photo("foyer"), rang(it("seal_vesh_moon"), it("foyer_de_vesh")));
        l.add(new Page("foyer_feux", tous("foyer_de_vesh lunar_coal lunar_coal_block ecaille_de_vesh braise_de_vesh coeur_de_lava_golem"), List.of(), true));
        // the rifts, the key
        page(l, "faille", "", "eclat_de_faille cle_des_mondes", photo("faille"), photo("faille_vague"), photo("faille_butin"));
        page(l, "cle", "", "eclat_de_faille cle_des_mondes", donne(un(it("eclat_de_faille", 4)), un(it("heliorite")), un(it("cle_des_mondes"))), donne(un(it("cle_des_mondes")), null, tous("minecraft:netherrack minecraft:end_stone twilightforest:twilight_oak_log aether:holystone undergarden:depthrock deeperdarker:sculk_stone the_bumblezone:honeycomb_block")), photo("cle_sol"));
        // the seeds
        page(l, "graines", "mysticalagriculture", "mysticalagriculture:lunar_silver_seeds mysticalagriculture:sanguinite_seeds mysticalagriculture:selenite_seeds mysticalagriculture:lunar_silver_essence mysticalagriculture:sanguinite_essence mysticalagriculture:selenite_essence",
                donne(un(it("mysticalagriculture:prosperity_seed_base")), List.of(it("lunar_silver_ingot", 4), it("mysticalagriculture:supremium_essence", 4)), un(it("mysticalagriculture:lunar_silver_seeds"))), photo("graines"),
                donne(un(it("mysticalagriculture:lunar_silver_essence", 8)), null, un(it("lunar_silver_ingot", 2))));
        page(l, "graine_heliorite", "mysticalagriculture mysticalagradditions", "mysticalagriculture:heliorite_seeds mysticalagriculture:heliorite_essence", donne(un(it("mysticalagriculture:prosperity_seed_base")), List.of(it("heliorite_block", 2), it("mysticalagradditions:insanium_essence", 4), it("syrkha_crystal"), it("coeur_de_lava_golem")), un(it("mysticalagriculture:heliorite_seeds"))),
                photo("graine_heliorite"), donne(un(it("mysticalagriculture:heliorite_essence", 9)), null, un(it("heliorite"))));
        // the bees
        String ruche = "productivebees:stone_nest pollen_jade";
        page(l, "abeilles", "productivebees", ruche + " lunar_silver_block sanguinite_block", donne(un(it("productivebees:stone_nest")), un(it("pollen_jade")), un(abeille("jade_du_val"))), donne(un(abeille("jade_du_val")), un(it("lunar_silver_block")), un(abeille("lunar_silver"))), donne(un(abeille("jade_du_val")), un(it("sanguinite_block")), un(abeille("sanguinite"))));
        page(l, "abeilles2", "productivebees", ruche + " jade_bell selenite_rose jade_fern", rang(it("jade_bell"), it("selenite_rose"), it("jade_fern"), it("jade_blossom_leaves")), donne(un(abeille("lunar_silver")), un(abeille("sanguinite")), un(abeille("heliorite"))),
                donne(List.of(rayon("jade_du_val"), rayon("lunar_silver"), rayon("sanguinite"), rayon("heliorite")), un(it("productivebees:centrifuge")), List.of(it("pollen_jade"), it("raw_lunar_silver"), it("raw_sanguinite"), it("heliorite"))));
        // the models
        page(l, "modeles", "hostilenetworks", "hostilenetworks:blank_data_model hostilenetworks:data_model behemoon_prediction", donne(un(it("hostilenetworks:blank_data_model")), tous("legionnaire_de_ligne_spawn_egg drake_de_vesh_spawn_egg lava_golem_spawn_egg"), List.of(modele("legionnaire"), modele("drake_de_vesh"), modele("lava_golem"))),
                donne(un(modele("legionnaire")), un(it("hostilenetworks:sim_chamber")), un(it("behemoon_prediction"))), donne(un(it("behemoon_prediction", 4)), un(new ItemStack(Items.IRON_INGOT)), tous("raw_lunar_silver selenite_gem lunar_coal")));
        return l;
    }

    /** Up to three things of the mods that are there; else one ordinary thing. */
    private static Ligne famille(Item sinon, String ids) {
        List<ItemStack> l = tous(ids);
        return rang(l.isEmpty() ? new ItemStack[]{new ItemStack(sinon)} : l.subList(0, Math.min(3, l.size())).toArray(new ItemStack[0]));
    }

    // ------------------------------------------------------------------ JEI

    static void categories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new Onglet(reg.getJeiHelpers().getGuiHelper()));
    }

    static void recipes(IRecipeRegistration reg) {
        List<Page> l = pages();
        reg.addRecipes(TYPE, l);
        BehemothMoon.LOGGER.info("[Behemoon] JEI: {} pages step by step", l.size());
    }

    public static Component texte(String cle, int i) {
        return Component.translatable("behemothmoon.pas." + cle + "." + i);
    }

    private static final class Onglet implements IRecipeCategory<Page> {
        private final IDrawable fond, icone;

        Onglet(IGuiHelper gui) {
            fond = gui.createBlankDrawable(W, H);
            icone = gui.createDrawableItemStack(it("eclat_de_memoire"));
        }

        @Override
        public RecipeType<Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("behemothmoon.pas");
        }

        @Override
        public IDrawable getBackground() {
            return fond;
        }

        @Override
        public IDrawable getIcon() {
            return icone;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Page r, IFocusGroup focuses) {
            b.addInvisibleIngredients(RecipeIngredientRole.INPUT).addItemStacks(r.sur);
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStacks(r.sur);
            for (int i = 0; i < r.lignes.size(); i++) {
                for (Place p : r.lignes.get(i).places) { // (seen and pointed at, but the page is only found on what it is about)
                    b.addSlot(RecipeIngredientRole.RENDER_ONLY, p.x, HAUT + i * PAS + p.y).addItemStacks(p.objets);
                }
            }
            if (r.tableau) {
                int y = HAUT + 13;
                for (String f : Foyer.feux().keySet()) {
                    b.addSlot(RecipeIngredientRole.RENDER_ONLY, 4, y).addItemStack(it(f));
                    y += 21;
                }
            }
        }

        @Override
        public void draw(Page r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
            var font = Minecraft.getInstance().font;
            Component t = Component.translatable("behemothmoon.pas." + r.cle);
            g.drawString(font, t, (W - font.width(t)) / 2, 2, TITRE, false);
            if (r.tableau) {
                table(g);
                return;
            }
            for (int i = 0; i < r.lignes.size(); i++) {
                Ligne l = r.lignes.get(i);
                int y = HAUT + i * PAS;
                cadre(g, 0, y, PW, PH);
                if (l.photo != null) {
                    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                    g.blit(BehemothMoon.id("textures/gui/guide/" + l.photo + ".png"), 1, y + 1, PW - 2, PH - 2, 0, 0, 192, 114, 192, 114);
                }
                for (Place p : l.places) {
                    g.fill(p.x - 1, y + p.y - 1, p.x + 17, y + p.y + 17, 0xFF15101C);
                    g.fill(p.x, y + p.y, p.x + 16, y + p.y + 16, 0xFF55496A);
                }
                int dy = l.signes.startsWith("e") ? -9 : 0;
                if (l.signes.contains("+")) {
                    g.drawString(font, "+", 18, y + dy + 16, 0xFFFFFFFF, false);
                }
                if (l.signes.contains(">")) {
                    int x = l.places.size() > 2 ? 41 : 28;
                    for (int k = 0; k < 4; k++) { // (a little arrow)
                        g.fill(x + k, y + dy + 16 + k, x + k + 1, y + dy + 24 - k, 0xFFFFFFFF);
                    }
                }
                List<net.minecraft.util.FormattedCharSequence> s = font.split(texte(r.cle, i + 1), W - PW - 5);
                int h = s.size() * 9, ty = y + Math.max(0, (PH - h) / 2) + 1;
                for (var x : s) {
                    g.drawString(font, x, PW + 5, ty, ENCRE, false);
                    ty += 9;
                }
            }
        }

        private static void cadre(GuiGraphics g, int x, int y, int w, int h) {
            g.fill(x, y, x + w, y + h, BORD);
            g.fill(x + 1, y + 1, x + w, y + h, CLAIR);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, NUIT);
        }

        /** The fuels of the hearth: what each gives, and for how long. */
        private static void table(GuiGraphics g) {
            var font = Minecraft.getInstance().font;
            int y = HAUT + 1;
            for (int i = 0; i < 3; i++) {
                g.drawString(font, Component.translatable("behemothmoon.pas.foyer_feux." + (i + 1)), new int[]{26, 84, 130}[i], y, 0xFF6A6A6A, false);
            }
            y += 12;
            for (var f : Foyer.feux().values()) {
                g.fill(0, y - 1, W, y + 18, 0x14000000);
                g.drawString(font, dev.behemothmoon.client.FoyerEcran.court(f.parTick()), 26, y + 5, ENCRE, false);
                g.drawString(font, String.format("%d:%02d", f.duree() / 1200, f.duree() / 20 % 60), 84, y + 5, ENCRE, false);
                g.drawString(font, dev.behemothmoon.client.FoyerEcran.court((long) f.parTick() * f.duree()), 130, y + 5, ENCRE, false);
                y += 21;
            }
            for (var x : font.split(Component.translatable("behemothmoon.pas.foyer_feux.4"), W - 4)) {
                g.drawString(font, x, 2, y, 0xFF6A6A6A, false);
                y += 9;
            }
        }
    }
}
