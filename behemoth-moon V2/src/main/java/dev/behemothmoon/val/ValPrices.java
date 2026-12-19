package dev.behemothmoon.val;
import java.util.*;
import static dev.behemothmoon.val.ValBrain.Job;
/** v2.32.0 - the Val's trades (ChatGPT's commerce V5): 10 offers a trade, 120 in all, no emerald; Echanges.json is the working copy. */
public final class ValPrices {
    public record Stack(String id,int n){}
    public record Deal(String key,int rank,Stack a,Stack b,Stack out,Stack fallback,int uses,int xp){}
    public static final int[] XP={0,10,70,150,250};
    public static int price(int n,int penalty){return n+(n*penalty+99)/100;}
    public static int penalty(long now,long hitUntil,long killUntil){return now<killUntil?50:now<hitUntil?25:0;}
    public static List<Deal> forJob(Job job){
        return switch(job){
            case CULTIVATEUR -> List.of(
                new Deal("val_cultivateur_01",1,new Stack("behemothmoon:orge_ilun",12),null,new Stack("behemothmoon:pain_ilun",4),null,12,2),
                new Deal("val_cultivateur_02",1,new Stack("minecraft:wheat",10),null,new Stack("behemothmoon:graines_orge_ilun",3),null,12,2),
                new Deal("val_cultivateur_03",2,new Stack("behemothmoon:feve_treille",10),new Stack("behemothmoon:orge_ilun",8),new Stack("behemothmoon:fourrage_val",6),null,8,6),
                new Deal("val_cultivateur_04",2,new Stack("behemothmoon:navet_nacre",12),null,new Stack("farmersdelight:tomato",8),new Stack("behemothmoon:graines_melon_lanterne",6),8,8),
                new Deal("val_cultivateur_05",3,new Stack("behemothmoon:tranche_melon_lanterne",16),new Stack("behemothmoon:pain_ilun",6),new Stack("behemothmoon:navet_nacre_roti",12),null,8,10),
                new Deal("val_cultivateur_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:orge_ilun",8),new Stack("behemothmoon:selenite_hoe",1),null,4,12),
                new Deal("val_cultivateur_07",4,new Stack("behemothmoon:feve_treille",32),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_cultivateur_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:navet_nacre",16),new Stack("behemothmoon:pollen_jade",6),null,3,20),
                new Deal("val_cultivateur_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:pollen_jade",8),new Stack("botanypots:terracotta_hopper_botany_pot",1),new Stack("behemothmoon:selenite_gem",12),2,0),
                new Deal("val_cultivateur_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:selenite_gem",6),new Stack("behemothmoon:faucille_ilun",1),null,1,0));
            case PATRE -> List.of(
                new Deal("val_patre_01",1,new Stack("behemothmoon:orge_ilun",12),null,new Stack("behemothmoon:fourrage_val",5),null,12,2),
                new Deal("val_patre_02",1,new Stack("behemothmoon:viande_valcorne_crue",8),null,new Stack("behemothmoon:viande_valcorne_cuite",8),null,12,2),
                new Deal("val_patre_03",2,new Stack("behemothmoon:fourrage_val",10),null,new Stack("behemothmoon:criniere_valcorne",2),null,8,6),
                new Deal("val_patre_04",2,new Stack("behemothmoon:viande_valcorne_cuite",12),null,new Stack("rottweilercompanions:dog_biscuit",5),new Stack("behemothmoon:friandise_du_loup",4),8,8),
                new Deal("val_patre_05",3,new Stack("behemothmoon:peau_valcorne",6),new Stack("behemothmoon:criniere_valcorne",3),new Stack("behemothmoon:etoffe_de_jade",2),null,8,10),
                new Deal("val_patre_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:ramure_valcorne",4),new Stack("behemothmoon:cor_patre",1),null,4,12),
                new Deal("val_patre_07",4,new Stack("behemothmoon:ramure_valcorne",8),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_patre_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:peau_valcorne",8),new Stack("behemothmoon:harnais_du_croissant",1),null,3,20),
                new Deal("val_patre_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:ramure_valcorne",6),new Stack("rottweilercompanions:rottweiler_armor_diamond",1),new Stack("behemothmoon:selenite_boots",1),2,0),
                new Deal("val_patre_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:criniere_valcorne",8),new Stack("behemothmoon:grelot_prairies",1),null,1,0));
            case TISSERAND -> List.of(
                new Deal("val_tisserand_01",1,new Stack("minecraft:string",12),null,new Stack("behemothmoon:etoffe_vert_mousse",2),null,12,2),
                new Deal("val_tisserand_02",1,new Stack("behemothmoon:peau_valcorne",8),null,new Stack("minecraft:leather",10),null,12,2),
                new Deal("val_tisserand_03",2,new Stack("behemothmoon:criniere_valcorne",6),null,new Stack("behemothmoon:etoffe_de_jade",2),null,8,6),
                new Deal("val_tisserand_04",2,new Stack("behemothmoon:etoffe_vert_mousse",8),null,new Stack("sophisticatedbackpacks:backpack",1),new Stack("behemothmoon:etoffe_de_jade",4),8,8),
                new Deal("val_tisserand_05",3,new Stack("behemothmoon:etoffe_de_jade",4),new Stack("behemothmoon:plume_lilas",6),new Stack("behemothmoon:membrane_de_voile",1),null,8,10),
                new Deal("val_tisserand_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:etoffe_de_jade",6),new Stack("behemothmoon:voile_de_traversee",1),null,4,12),
                new Deal("val_tisserand_07",4,new Stack("behemothmoon:etoffe_de_jade",16),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_tisserand_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:peau_de_sautefaille",5),new Stack("behemothmoon:voile_nacre",1),null,3,20),
                new Deal("val_tisserand_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:fourrure_de_lynx",4),new Stack("sophisticatedbackpacks:gold_backpack",1),new Stack("behemothmoon:selenite_leggings",1),2,0),
                new Deal("val_tisserand_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:membrane_mue_plieur",2),new Stack("behemothmoon:bobine_brume",1),null,1,0));
            case FLEURISTE -> List.of(
                new Deal("val_fleuriste_01",1,new Stack("behemothmoon:jade_fern",10),null,new Stack("behemothmoon:moonbloom",3),null,12,2),
                new Deal("val_fleuriste_02",1,new Stack("minecraft:bone_meal",8),null,new Stack("behemothmoon:jade_sapling",2),null,12,2),
                new Deal("val_fleuriste_03",2,new Stack("behemothmoon:starpetal",8),null,new Stack("behemothmoon:selenite_rose",4),null,8,6),
                new Deal("val_fleuriste_04",2,new Stack("behemothmoon:moonbloom",10),null,new Stack("ars_nouveau:sourceberry_bush",4),new Stack("behemothmoon:night_orchid",3),8,8),
                new Deal("val_fleuriste_05",3,new Stack("behemothmoon:mousse_douce",12),new Stack("behemothmoon:moonbloom",6),new Stack("behemothmoon:pollen_jade",2),null,8,10),
                new Deal("val_fleuriste_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:pollen_jade",4),new Stack("behemothmoon:crescent_sapling",12),null,4,12),
                new Deal("val_fleuriste_07",4,new Stack("behemothmoon:pollen_jade",10),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_fleuriste_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:night_orchid",6),new Stack("behemothmoon:moon_pearls",8),null,3,20),
                new Deal("val_fleuriste_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:selenite_rose",6),new Stack("botanypots:green_terracotta_hopper_botany_pot",1),new Stack("behemothmoon:lumen_crystal",12),2,0),
                new Deal("val_fleuriste_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:pollen_jade",6),new Stack("behemothmoon:rosee_cimes",1),null,1,0));
            case PASSEUR -> List.of(
                new Deal("val_passeur_01",1,new Stack("minecraft:stick",12),null,new Stack("behemothmoon:jade_sign",3),null,12,2),
                new Deal("val_passeur_02",1,new Stack("behemothmoon:jade_log",8),null,new Stack("behemothmoon:jade_boat",1),null,12,2),
                new Deal("val_passeur_03",2,new Stack("behemothmoon:jade_sign",4),new Stack("behemothmoon:jade_log",6),new Stack("behemothmoon:jade_chest_boat",1),null,8,6),
                new Deal("val_passeur_04",2,new Stack("behemothmoon:poisson_seche",8),null,new Stack("thieves_tides:doubloon",1),new Stack("behemothmoon:appat_des_chenaux",4),8,8),
                new Deal("val_passeur_05",3,new Stack("behemothmoon:etoffe_de_jade",8),new Stack("behemothmoon:membrane_de_voile",3),new Stack("behemothmoon:voile_de_traversee",1),null,8,10),
                new Deal("val_passeur_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:membrane_de_voile",5),new Stack("behemothmoon:voile_nacre",1),null,4,12),
                new Deal("val_passeur_07",4,new Stack("behemothmoon:membrane_de_voile",6),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_passeur_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:membrane_de_fendecume",4),new Stack("behemothmoon:palmes_des_criques",1),null,3,20),
                new Deal("val_passeur_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:tendon_abyssal",4),new Stack("behemothmoon:grappin_de_plongee",1),null,2,0),
                new Deal("val_passeur_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:moon_pearls",4),new Stack("behemothmoon:amphore_gue",1),null,1,0));
            case PECHEUR -> List.of(
                new Deal("val_pecheur_01",1,new Stack("behemothmoon:poisson_jade_cru",6),null,new Stack("behemothmoon:poisson_jade_cuit",6),null,12,2),
                new Deal("val_pecheur_02",1,new Stack("behemothmoon:fronde_sechee",8),null,new Stack("behemothmoon:appat_des_chenaux",6),null,12,2),
                new Deal("val_pecheur_03",2,new Stack("behemothmoon:deux_rames_cru",5),null,new Stack("behemothmoon:deux_rames_cuit",5),null,8,6),
                new Deal("val_pecheur_04",2,new Stack("behemothmoon:truite_ilun_cru",8),null,new Stack("farmersdelight:fish_stew",1),new Stack("behemothmoon:poisson_seche",8),8,8),
                new Deal("val_pecheur_05",3,new Stack("behemothmoon:anguille_racines_cru",6),new Stack("behemothmoon:sel_ecarlate",6),new Stack("behemothmoon:filet_sale",12),null,8,10),
                new Deal("val_pecheur_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:deux_rames_cru",8),new Stack("behemothmoon:moon_pearls",8),null,4,12),
                new Deal("val_pecheur_07",4,new Stack("behemothmoon:anguille_racines_cru",12),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_pecheur_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:truite_ilun_cru",8),new Stack("behemothmoon:palmes_des_criques",1),null,3,20),
                new Deal("val_pecheur_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:voilier_des_brisants_cru",2),new Stack("behemothmoon:grappin_de_plongee",1),null,2,0),
                new Deal("val_pecheur_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:moon_pearls",5),new Stack("behemothmoon:nacre_racines",1),null,1,0));
            case ACCORDEUR -> List.of(
                new Deal("val_accordeur_01",1,new Stack("minecraft:amethyst_shard",12),null,new Stack("behemothmoon:lumen_crystal",3),null,12,2),
                new Deal("val_accordeur_02",1,new Stack("behemothmoon:lunar_coal",10),null,new Stack("behemothmoon:paillette_voute",4),null,12,2),
                new Deal("val_accordeur_03",2,new Stack("behemothmoon:plaquette_resonance",6),null,new Stack("behemothmoon:clochette_jade",1),null,8,6),
                new Deal("val_accordeur_04",2,new Stack("behemothmoon:lumen_crystal",8),null,new Stack("create:electron_tube",2),new Stack("behemothmoon:selenite_gem",4),8,8),
                new Deal("val_accordeur_05",3,new Stack("behemothmoon:plaquette_resonance",8),new Stack("behemothmoon:lumen_crystal",2),new Stack("behemothmoon:balise_echo",1),null,8,10),
                new Deal("val_accordeur_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:plaquette_resonance",4),new Stack("behemothmoon:sismographe_portatif",1),null,4,12),
                new Deal("val_accordeur_07",4,new Stack("behemothmoon:plaquette_resonance",16),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_accordeur_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:paillette_voute",8),new Stack("behemothmoon:balise_echo",4),null,3,20),
                new Deal("val_accordeur_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:plaquette_resonance",4),new Stack("goldenwarden:resonant_fragment",1),new Stack("behemothmoon:selenite_gem",12),2,0),
                new Deal("val_accordeur_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:plaquette_resonance",8),new Stack("behemothmoon:diapason_voutes",1),null,1,0));
            case FORGERON -> List.of(
                new Deal("val_forgeron_01",1,new Stack("minecraft:iron_ingot",16),null,new Stack("behemothmoon:lunar_coal",12),null,12,2),
                new Deal("val_forgeron_02",1,new Stack("behemothmoon:lunar_coal",10),null,new Stack("behemothmoon:selenite_gem",2),null,12,2),
                new Deal("val_forgeron_03",2,new Stack("behemothmoon:raw_lunar_silver",8),null,new Stack("behemothmoon:lunar_silver_ingot",8),null,8,6),
                new Deal("val_forgeron_04",2,new Stack("behemothmoon:lunar_coal",10),new Stack("minecraft:iron_ingot",4),new Stack("create:brass_ingot",4),new Stack("behemothmoon:lunar_silver_ingot",4),8,8),
                new Deal("val_forgeron_05",3,new Stack("behemothmoon:raw_sanguinite",8),new Stack("behemothmoon:lunar_coal",2),new Stack("behemothmoon:sanguinite_ingot",9),null,8,10),
                new Deal("val_forgeron_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:selenite_gem",3),new Stack("behemothmoon:selenite_pickaxe",1),null,4,12),
                new Deal("val_forgeron_07",4,new Stack("behemothmoon:sanguinite_ingot",16),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_forgeron_08",4,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:selenite_gem",6),new Stack("behemothmoon:selenite_chestplate",1),null,3,20),
                new Deal("val_forgeron_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:sanguinite_ingot",6),new Stack("behemothmoon:selenite_leggings",1),null,2,0),
                new Deal("val_forgeron_10",5,new Stack("behemothmoon:behemoth_ingot",4),new Stack("behemothmoon:selenite_gem",8),new Stack("behemothmoon:etau_nomade",1),null,1,0));
            case VEILLEUR -> List.of(
                new Deal("val_veilleur_01",1,new Stack("minecraft:torch",10),null,new Stack("behemothmoon:fronde_sechee",4),null,12,2),
                new Deal("val_veilleur_02",1,new Stack("behemothmoon:jade_log",8),null,new Stack("behemothmoon:jade_sign",5),null,12,2),
                new Deal("val_veilleur_03",2,new Stack("behemothmoon:lumen_frond",6),new Stack("behemothmoon:jade_sign",5),new Stack("behemothmoon:moon_lantern",2),null,8,6),
                new Deal("val_veilleur_04",2,new Stack("behemothmoon:lunar_silver_ingot",8),null,new Stack("sentinelles:blank_module",1),new Stack("behemothmoon:clochette_jade",2),8,8),
                new Deal("val_veilleur_05",3,new Stack("behemothmoon:plaquette_resonance",5),new Stack("behemothmoon:lumen_frond",6),new Stack("behemothmoon:balise_echo",1),null,8,10),
                new Deal("val_veilleur_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:fourrure_de_lynx",3),new Stack("behemothmoon:selenite_boots",1),null,4,12),
                new Deal("val_veilleur_07",4,new Stack("behemothmoon:fourrure_de_lynx",6),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_veilleur_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:plaquette_resonance",4),new Stack("behemothmoon:sismographe_portatif",1),null,3,20),
                new Deal("val_veilleur_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:fourrure_de_lynx",4),new Stack("behemothmoon:selenite_helmet",1),null,2,0),
                new Deal("val_veilleur_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:lumen_crystal",6),new Stack("behemothmoon:lanterne_ronde",1),null,1,0));
            case SOIGNEUR -> List.of(
                new Deal("val_soigneur_01",1,new Stack("behemothmoon:mousse_douce",12),null,new Stack("behemothmoon:lumen_frond",4),null,12,2),
                new Deal("val_soigneur_02",1,new Stack("behemothmoon:navet_nacre",8),null,new Stack("behemothmoon:navet_nacre_roti",8),null,12,2),
                new Deal("val_soigneur_03",2,new Stack("behemothmoon:lumen_frond",8),new Stack("behemothmoon:feve_treille",4),new Stack("behemothmoon:ragout_treille",1),null,8,6),
                new Deal("val_soigneur_04",2,new Stack("behemothmoon:poudre_ramure",8),null,new Stack("farmersdelight:melon_juice",1),new Stack("behemothmoon:compote_de_prunelles",4),8,8),
                new Deal("val_soigneur_05",3,new Stack("behemothmoon:fronde_sechee",12),new Stack("behemothmoon:poudre_ramure",8),new Stack("minecraft:golden_apple",1),null,8,10),
                new Deal("val_soigneur_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:mousse_douce",8),new Stack("minecraft:golden_carrot",32),null,4,12),
                new Deal("val_soigneur_07",4,new Stack("behemothmoon:poudre_ramure",16),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_soigneur_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:lumen_frond",8),new Stack("minecraft:golden_apple",6),null,3,20),
                new Deal("val_soigneur_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:moon_pearls",8),new Stack("minecraft:totem_of_undying",1),null,2,0),
                new Deal("val_soigneur_10",5,new Stack("behemothmoon:behemoth_ingot",4),new Stack("behemothmoon:pollen_jade",8),new Stack("behemothmoon:encensoir_frondes",1),null,1,0));
            case INTENDANT -> List.of(
                new Deal("val_intendant_01",1,new Stack("minecraft:paper",12),null,new Stack("behemothmoon:jade_sign",4),null,12,2),
                new Deal("val_intendant_02",1,new Stack("behemothmoon:pain_ilun",10),null,new Stack("behemothmoon:fourrage_val",5),null,12,2),
                new Deal("val_intendant_03",2,new Stack("behemothmoon:etoffe_vert_mousse",10),new Stack("behemothmoon:pain_ilun",6),new Stack("behemothmoon:ration_des_iles",4),null,8,6),
                new Deal("val_intendant_04",2,new Stack("behemothmoon:filet_sale",12),null,new Stack("thieves_tides:doubloon",1),new Stack("behemothmoon:poisson_seche",6),8,8),
                new Deal("val_intendant_05",3,new Stack("behemothmoon:ration_des_iles",6),new Stack("behemothmoon:etoffe_de_jade",3),new Stack("behemothmoon:jade_chest_boat",1),null,8,10),
                new Deal("val_intendant_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:etoffe_de_jade",6),new Stack("sophisticatedbackpacks:iron_backpack",1),new Stack("behemothmoon:harnais_du_croissant",1),4,12),
                new Deal("val_intendant_07",4,new Stack("behemothmoon:ration_des_iles",16),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_intendant_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:ration_des_iles",6),new Stack("waystones:warp_stone",1),new Stack("behemothmoon:voile_de_traversee",1),3,20),
                new Deal("val_intendant_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:etoffe_de_jade",8),new Stack("sophisticatedbackpacks:gold_backpack",1),new Stack("behemothmoon:voile_nacre",1),2,0),
                new Deal("val_intendant_10",5,new Stack("behemothmoon:behemoth_ingot",3),new Stack("behemothmoon:etoffe_de_jade",6),new Stack("behemothmoon:sceau_courrier",1),null,1,0));
            case ASTRONOME -> List.of(
                new Deal("val_astronome_01",1,new Stack("minecraft:paper",12),null,new Stack("behemothmoon:lunar_almanac",1),null,12,2),
                new Deal("val_astronome_02",1,new Stack("behemothmoon:starpetal",8),null,new Stack("behemothmoon:paillette_voute",4),null,12,2),
                new Deal("val_astronome_03",2,new Stack("behemothmoon:paillette_voute",10),null,new Stack("behemothmoon:lumen_crystal",4),null,8,6),
                new Deal("val_astronome_04",2,new Stack("behemothmoon:lumen_crystal",10),null,new Stack("ae2:certus_quartz_crystal",4),new Stack("behemothmoon:moon_pearls",4),8,8),
                new Deal("val_astronome_05",3,new Stack("behemothmoon:moon_pearls",8),new Stack("behemothmoon:starpetal",8),new Stack("behemothmoon:blank_lunar_seal",1),null,8,10),
                new Deal("val_astronome_06",3,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:paillette_voute",6),new Stack("behemothmoon:lunar_hourglass",1),null,4,12),
                new Deal("val_astronome_07",4,new Stack("behemothmoon:moon_pearls",20),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_astronome_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:blank_lunar_seal",1),new Stack("behemothmoon:seal_harvest_moon",1),null,3,20),
                new Deal("val_astronome_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:blank_lunar_seal",1),new Stack("behemothmoon:seal_blue_moon",1),null,2,0),
                new Deal("val_astronome_10",5,new Stack("behemothmoon:behemoth_ingot",4),new Stack("behemothmoon:lumen_crystal",8),new Stack("behemothmoon:oculaire_ilun",1),null,1,0));
            // v2.33.0 - the inn and the music (Alexandre: "tu les fais")
            case AUBERGISTE -> List.of(
                new Deal("val_aubergiste_01",1,new Stack("behemothmoon:orge_ilun",12),null,new Stack("behemothmoon:boisson_orge_mousseuse",3),null,12,2),
                new Deal("val_aubergiste_02",1,new Stack("behemothmoon:navet_nacre",10),null,new Stack("behemothmoon:navet_nacre_roti",6),null,12,2),
                new Deal("val_aubergiste_03",2,new Stack("behemothmoon:viande_valcorne_crue",8),null,new Stack("behemothmoon:viande_valcorne_cuite",8),null,8,6),
                new Deal("val_aubergiste_04",2,new Stack("behemothmoon:jade_planks",12),null,new Stack("behemothmoon:table_auberge",1),null,8,8),
                new Deal("val_aubergiste_05",3,new Stack("behemothmoon:feve_treille",10),new Stack("behemothmoon:pain_ilun",2),new Stack("behemothmoon:ragout_treille",3),null,8,10),
                new Deal("val_aubergiste_06",3,new Stack("behemothmoon:jade_log",6),new Stack("behemothmoon:selenite_gem",2),new Stack("behemothmoon:tireuse_auberge",1),null,4,12),
                new Deal("val_aubergiste_07",4,new Stack("behemothmoon:orge_ilun",32),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_aubergiste_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:pain_ilun",8),new Stack("behemothmoon:ration_des_iles",8),null,3,20),
                new Deal("val_aubergiste_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:boisson_orge_mousseuse",4),new Stack("farmersdelight:cooking_pot",1),new Stack("behemothmoon:fourneau_auberge",1),2,0),
                new Deal("val_aubergiste_10",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:selenite_gem",6),new Stack("behemothmoon:phonographe_ilun",1),null,1,0));
            case MUSICIEN -> List.of(
                new Deal("val_musicien_01",1,new Stack("minecraft:string",12),null,new Stack("minecraft:note_block",1),null,12,2),
                new Deal("val_musicien_02",1,new Stack("behemothmoon:jade_planks",12),null,new Stack("behemothmoon:tabouret_val",1),null,12,2),
                new Deal("val_musicien_03",2,new Stack("behemothmoon:selenite_gem",4),null,new Stack("minecraft:music_disc_cat",1),null,4,6),
                new Deal("val_musicien_04",2,new Stack("behemothmoon:selenite_gem",4),null,new Stack("minecraft:music_disc_blocks",1),null,4,8),
                new Deal("val_musicien_05",3,new Stack("behemothmoon:selenite_gem",6),new Stack("minecraft:string",8),new Stack("minecraft:music_disc_mall",1),null,4,10),
                new Deal("val_musicien_06",3,new Stack("behemothmoon:selenite_gem",6),null,new Stack("minecraft:music_disc_mellohi",1),null,4,12),
                new Deal("val_musicien_07",4,new Stack("minecraft:string",32),new Stack("minecraft:netherite_ingot",1),new Stack("behemothmoon:behemoth_ingot",1),null,1,20),
                new Deal("val_musicien_08",4,new Stack("behemothmoon:behemoth_ingot",1),new Stack("behemothmoon:selenite_gem",4),new Stack("minecraft:music_disc_pigstep",1),null,2,20),
                new Deal("val_musicien_09",5,new Stack("behemothmoon:behemoth_ingot",2),new Stack("behemothmoon:selenite_gem",8),new Stack("minecraft:music_disc_otherside",1),null,2,0),
                new Deal("val_musicien_10",5,new Stack("behemothmoon:behemoth_ingot",3),null,new Stack("minecraft:music_disc_relic",1),null,1,0));
        };
    }
}
