package dev.behemothmoon.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Everything players / pack makers can tune. File: config/behemothmoon-common.toml
 * <p>
 * Settings marked [WORLD RESTART] end up inside the Enhanced Celestials lunar event and are applied when a
 * world is loaded. Everything else is read live.
 */
public final class BMConfig {

    private static final Pattern MOB_ENTRY = Pattern.compile("^\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*(,\\s*\\d+\\s*){0,3}$");
    private static final Pattern EFFECT_ENTRY = Pattern.compile("^\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*(,\\s*\\d+\\s*)?$");
    private static final Pattern TRADE_ENTRY = Pattern.compile(
            "^\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*,\\s*\\d+\\s*,\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*,\\s*\\d+\\s*(,\\s*\\d+\\s*)?$");
    private static final Pattern WEIGHT_ENTRY = Pattern.compile("^\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*,\\s*\\d+\\s*$");
    private static final Pattern HEX_COLOR = Pattern.compile("^#?[0-9a-fA-F]{6}$");

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue HERITAGE_AURAS;

    // ---------------- Behemoth Moon: frequency ----------------
    public static final ForgeConfigSpec.DoubleValue CHANCE;
    public static final ForgeConfigSpec.IntValue MIN_NIGHTS_BETWEEN;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> MOON_PHASES;
    public static final ForgeConfigSpec.BooleanValue BLOCK_SLEEPING;

    // ---------------- Moon cycle ----------------
    public static final ForgeConfigSpec.BooleanValue CYCLE_ENABLED;
    public static final ForgeConfigSpec.IntValue CYCLE_INTERVAL;
    /** The moon of Vesh. */
    public static final ForgeConfigSpec.BooleanValue VESH_ENABLED, VESH_SIEGE, VESH_LONGUE, GLOIRE_ENABLED;
    public static final ForgeConfigSpec.DoubleValue VESH_CHANCE, GLOIRE_XP, GLOIRE_CROPS;
    public static final ForgeConfigSpec.IntValue GLOIRE_FORTUNE;
    /** v2.45.0 - the rifts of the worlds. */
    public static final ForgeConfigSpec.IntValue RIFT_MINUTES;
    public static final ForgeConfigSpec.IntValue STAR_MINUTES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GLOIRE_EFFECTS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CYCLE_WEIGHTS;

    // ---------------- Arsenal ----------------
    public static final ForgeConfigSpec.DoubleValue SHARD_DROP_CHANCE;
    public static final ForgeConfigSpec.DoubleValue SHARDS_PER_60_HEALTH;
    public static final ForgeConfigSpec.BooleanValue SET_BONUS;
    public static final ForgeConfigSpec.BooleanValue ENCHANTS_IN_LOOT;
    public static final ForgeConfigSpec.BooleanValue ENCHANTS_IN_TRADES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LUNAR_BOOK_CHESTS;
    public static final ForgeConfigSpec.BooleanValue MERCHANT_LUNAR_BOOK;
    public static final ForgeConfigSpec.IntValue MERCHANT_LUNAR_BOOK_LEVEL;

    // ---------------- Behemoth Moon: spawns ----------------
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GROUND_MOBS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> FLYING_MOBS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SEA_MOBS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CAVE_MOBS;
    public static final ForgeConfigSpec.IntValue BURROWER_WEIGHT;
    public static final ForgeConfigSpec.IntValue DEEP_BURROWER_WEIGHT;
    public static final ForgeConfigSpec.BooleanValue DEEP_BURROWER_DIGS;
    public static final ForgeConfigSpec.BooleanValue ENDGELS_ENABLED;
    public static final ForgeConfigSpec.IntValue ENDGELS_MIN;
    public static final ForgeConfigSpec.IntValue ENDGELS_MAX;
    public static final ForgeConfigSpec.BooleanValue WATCHERS_ENABLED;
    public static final ForgeConfigSpec.BooleanValue EMISSARY_ENABLED;
    public static final ForgeConfigSpec.IntValue EMISSARY_MOONS;
    public static final ForgeConfigSpec.IntValue EMISSARY_KILLS;
    public static final ForgeConfigSpec.BooleanValue EMISSARY_PALIERS_MASTER;
    public static final ForgeConfigSpec.BooleanValue ALTAR_ANY_TIME;
    public static final ForgeConfigSpec.BooleanValue ALTAR_REQUIRES_LEGEND;
    public static final ForgeConfigSpec.BooleanValue STAR_OF_PASSAGE_RECIPE;
    public static final ForgeConfigSpec.BooleanValue TRAVELLERS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue TRAVELLERS_MIN_DAYS;
    public static final ForgeConfigSpec.DoubleValue TRAVELLERS_MAX_DAYS;
    public static final ForgeConfigSpec.DoubleValue TRAVELLERS_VISIT_DAYS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TRAVELLERS_EXCLUDED_DIMENSIONS;
    public static final ForgeConfigSpec.DoubleValue WATCHER_DAWN_CHANCE;
    public static final ForgeConfigSpec.DoubleValue WATCHER_DUSK_CHANCE;
    public static final ForgeConfigSpec.BooleanValue DEEP_BURROWER_NATURAL;
    public static final ForgeConfigSpec.IntValue DEEP_BURROWER_MAX_Y;
    public static final ForgeConfigSpec.DoubleValue DEEP_BURROWER_NATURAL_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DEEP_BURROWER_BIOME_BLACKLIST;
    public static final ForgeConfigSpec.IntValue WAVE_RAVAGERS;
    public static final ForgeConfigSpec.IntValue WAVE_STALKERS;
    public static final ForgeConfigSpec.IntValue MAX_MOBS_PER_PLAYER;
    public static final ForgeConfigSpec.DoubleValue FLYING_SHARE;
    public static final ForgeConfigSpec.IntValue SPAWN_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue SPAWN_DISTANCE_MIN;
    public static final ForgeConfigSpec.IntValue SPAWN_DISTANCE_MAX;
    public static final ForgeConfigSpec.DoubleValue BEHEMOTH_XP_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue DESPAWN_WHEN_MOON_ENDS;
    public static final ForgeConfigSpec.BooleanValue WAVES_ENABLED;
    public static final ForgeConfigSpec.IntValue WAVE_COUNT;
    public static final ForgeConfigSpec.IntValue WAVE_SECONDS;
    public static final ForgeConfigSpec.DoubleValue WAVE_STAT_BONUS;
    public static final ForgeConfigSpec.DoubleValue WAVE_SPAWN_BOOST;
    public static final ForgeConfigSpec.DoubleValue WAVE_INTERVAL_CUT;
    public static final ForgeConfigSpec.DoubleValue HUNT_RANGE;
    public static final ForgeConfigSpec.BooleanValue CLEAR_SKIES;

    // ---------------- Behemoth Moon: messages / visuals ----------------
    public static final ForgeConfigSpec.ConfigValue<String> MOON_NAME;
    public static final ForgeConfigSpec.ConfigValue<String> RISE_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> SET_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> MESSAGE_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> MOON_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> SKY_LIGHT_COLOR;
    public static final ForgeConfigSpec.DoubleValue MOON_SIZE;
    public static final ForgeConfigSpec.BooleanValue CUSTOM_MOON_TEXTURE;
    public static final ForgeConfigSpec.BooleanValue RISE_SOUND;
    public static final ForgeConfigSpec.DoubleValue RISE_SOUND_VOLUME;
    public static final ForgeConfigSpec.BooleanValue AMBIENT_MUSIC;

    // ---------------- Happy Day ----------------
    public static final ForgeConfigSpec.BooleanValue HAPPY_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<String> HAPPY_START_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> HAPPY_END_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> HAPPY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> HAPPY_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue HAPPY_BLOCK_HOSTILES;
    public static final ForgeConfigSpec.DoubleValue HAPPY_XP_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue HAPPY_CROP_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue HAPPY_HEAL;
    public static final ForgeConfigSpec.BooleanValue HAPPY_FIREWORKS;
    public static final ForgeConfigSpec.BooleanValue HAPPY_SOUND;

    // ---------------- Happy Day merchant ----------------
    public static final ForgeConfigSpec.BooleanValue MERCHANT_ENABLED;
    public static final ForgeConfigSpec.BooleanValue HAPPY_FORTUNE;
    public static final ForgeConfigSpec.BooleanValue HAPPY_REPAIR;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> KILL_TIERS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> REPAIR_PERCENTS;
    public static final ForgeConfigSpec.BooleanValue MOON_MERCHANT_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<String> MOON_MERCHANT_NAME;
    public static final ForgeConfigSpec.BooleanValue STAR_SHOWER;
    public static final ForgeConfigSpec.IntValue STAR_COUNT;
    public static final ForgeConfigSpec.DoubleValue STAR_SHARD_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOON_SHOP;
    public static final ForgeConfigSpec.IntValue MOON_BOOK_PRICE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> GIFT_SHARDS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> GIFT_ROLLS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GIFT_TIER_1;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GIFT_TIER_2;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GIFT_TIER_3;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GIFT_TIER_4;
    public static final ForgeConfigSpec.ConfigValue<String> MERCHANT_NAME;
    public static final ForgeConfigSpec.IntValue MERCHANT_RANDOM_OFFERS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MERCHANT_GUARANTEED;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MERCHANT_POOL;

    // ---------------- Client visuals ----------------
    public static final ForgeConfigSpec.BooleanValue FOG_ENABLED;
    public static final ForgeConfigSpec.DoubleValue FOG_DISTANCE_FACTOR;
    public static final ForgeConfigSpec.DoubleValue FOG_TINT_STRENGTH;
    public static final ForgeConfigSpec.ConfigValue<String> FOG_COLOR;
    public static final ForgeConfigSpec.BooleanValue HOURGLASS_ACTIONBAR;

    // ---------------- v2.29.0: the tempering's rank III specialization, capped per kind ----------------
    public static final ForgeConfigSpec.DoubleValue TREMPE_EPEE;
    public static final ForgeConfigSpec.DoubleValue TREMPE_HACHE;
    public static final ForgeConfigSpec.DoubleValue TREMPE_PIOCHE;
    public static final ForgeConfigSpec.DoubleValue TREMPE_ARMURE;
    public static final ForgeConfigSpec.DoubleValue TREMPE_ARC;
    public static final ForgeConfigSpec.DoubleValue TREMPE_BOUCLIER;
    /** v2.52.0 - the Create robot of AutonomRobotic builds its way with planks that vanish (robot/Chantier). */
    public static final ForgeConfigSpec.BooleanValue ROBOT_BUILDS;
    public static final ForgeConfigSpec.IntValue ROBOT_PLANKS_SECONDS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment(
                "==============================================================",
                " BEHEMOTH MOON - a violet-scarlet moon for Enhanced Celestials",
                "==============================================================",
                " Settings marked [WORLD RESTART] are baked into the Enhanced Celestials event when a world loads:",
                " after changing them, restart the world, then run  /ec lunarForecast recompute",
                " Everything else applies live.",
                " Force the moon for testing:  /ec setLunarEvent behemothmoon:behemoth_moon"
        ).push("behemoth_moon");

        b.comment("Only used when moon_cycle.enabled = false (Enhanced Celestials then plans the moons itself).").push("frequency");
        CHANCE = b.comment("[WORLD RESTART] Chance (0.0 - 1.0) that an eligible night becomes a Behemoth Moon.",
                        "For comparison, Enhanced Celestials' Blood/Blue/Harvest moons use 0.1. Set 0 to disable the moon.")
                .defineInRange("chance", 0.06, 0.0, 1.0);
        MIN_NIGHTS_BETWEEN = b.comment("[WORLD RESTART] Minimum number of nights between two Behemoth Moons.")
                .defineInRange("min_nights_between", 12, 0, 1000);
        MOON_PHASES = b.comment("[WORLD RESTART] Moon phases on which it can happen (0 = full moon ... 4 = new moon ... 7).")
                .defineListAllowEmpty("valid_moon_phases", List.of(0, 1, 2, 3, 4, 5, 6, 7),
                        o -> o instanceof Number n && n.intValue() >= 0 && n.intValue() <= 7);
        BLOCK_SLEEPING = b.comment("[WORLD RESTART] Players cannot sleep during the Behemoth Moon.")
                .define("block_sleeping", true);
        b.pop();

        b.comment(
                "The Behemoth Moon has its OWN spawner: during the moon, ALL normal natural spawns are blocked and",
                "only the mobs below appear, placed directly around each player (their mods' own spawn rules,",
                "biome limits or spawn chances do not apply). All settings here apply live.",
                "Mob format: \"modid:mob_id, weight, min_group, max_group\"  (weight = how often, relative to the same list)",
                "Unknown ids are skipped safely. In game:  /behemothmoon check  and  /behemothmoon mobs <modid>"
        ).push("spawns");
        GROUND_MOBS = b.comment("Mobs that walk. Spawned on the surface.")
                .defineListAllowEmpty("ground_mobs", List.of(
                        // Mutant Monsters
                        "mutantmonsters:mutant_zombie, 12, 1, 1",
                        "mutantmonsters:mutant_skeleton, 12, 1, 1",
                        "mutantmonsters:mutant_creeper, 9, 1, 1",
                        "mutantmonsters:mutant_enderman, 7, 1, 1",
                        // Born in Chaos (strongest)
                        "born_in_chaos_v1:nightmare_stalker, 9, 1, 1",
                        "born_in_chaos_v1:lifestealer, 9, 1, 1",
                        "born_in_chaos_v1:scarlet_persecutor, 9, 1, 1",
                        "born_in_chaos_v1:skeleton_thrasher, 10, 1, 2",
                        "born_in_chaos_v1:zombie_bruiser, 10, 1, 2",
                        // Mowzie's Mobs (strongest walkers)
                        "mowziesmobs:umvuthana_raptor, 5, 1, 1",
                        "mowziesmobs:frostmaw, 2, 1, 1"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        FLYING_MOBS = b.comment("Mobs that fly. Spawned 8-20 blocks above the surface (their share is capped by flying_share).",
                        "A player out of reach of the walkers (gliding, sky base, pillar, tall tower: 10+ blocks above the ground",
                        "around) only gets flyers, around their own altitude, with no share cap.")
                .defineListAllowEmpty("flying_mobs", List.of(
                        "iceandfire:stymphalian_bird, 6, 1, 2",
                        "saintsdragons:latcher, 8, 1, 2",
                        "saintsdragons:whettled, 8, 1, 2",
                        "mowziesmobs:naga, 6, 1, 1",
                        // Alex's Caves, The Aether, Twilight Forest, vanilla
                        "alexscaves:vesper, 6, 1, 2",
                        "aether:zephyr, 5, 1, 1",
                        "twilightforest:wraith, 5, 1, 2",
                        "twilightforest:carminite_ghastguard, 3, 1, 1",
                        "minecraft:phantom, 6, 2, 3",
                        "minecraft:blaze, 4, 1, 2"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        SEA_MOBS = b.comment("Sea monsters: used for a player who is IN or ON water (swimming, in a boat, on a raft),",
                        "so nobody escapes the moon by going to sea. Spawned under the water surface around that player.",
                        "Leave empty to disable.")
                .defineListAllowEmpty("sea_mobs", List.of(
                        // L_Ender's Cataclysm
                        "cataclysm:deepling_brute, 10, 1, 2",
                        "cataclysm:deepling_angler, 8, 1, 2",
                        "cataclysm:deepling_warlock, 5, 1, 1",
                        "cataclysm:deepling_priest, 5, 1, 1",
                        "cataclysm:lionfish, 6, 1, 3",
                        "cataclysm:coralssus, 2, 1, 1",
                        // Upgrade Aquatic
                        "upgrade_aquatic:great_thrasher, 5, 1, 1",
                        "upgrade_aquatic:thrasher, 9, 1, 2",
                        // Alex's Caves
                        "alexscaves:deep_one_knight, 7, 1, 2",
                        "alexscaves:deep_one_mage, 4, 1, 1",
                        "alexscaves:deep_one, 6, 1, 2",
                        // Aquamirae
                        "aquamirae:maw, 7, 1, 2",
                        "aquamirae:anglerfish, 7, 1, 2",
                        "aquamirae:eel, 4, 1, 1",
                        // Undergarden, Deeper and Darker, vanilla
                        "undergarden:gwib, 5, 1, 2",
                        "deeperdarker:angler_fish, 4, 1, 2",
                        "minecraft:drowned, 5, 2, 3",
                        "minecraft:guardian, 4, 1, 2",
                        // Ice and Fire
                        "iceandfire:siren, 3, 1, 1",
                        "iceandfire:sea_serpent, 2, 1, 1"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        CAVE_MOBS = b.comment("Cave monsters: used for a player who is UNDERGROUND (no sky above, 8+ blocks under the surface),",
                        "so nobody escapes the moon by digging in. Spawned on the cave floor 10 to 28 blocks away, only where",
                        "they fit: the small ones crawl into narrow tunnels, the giants only come in large caverns.",
                        "Leave empty to disable.")
                .defineListAllowEmpty("cave_mobs", List.of(
                        // Alex's Caves
                        "alexscaves:vallumraptor, 5, 2, 3",
                        "alexscaves:tremorsaurus, 3, 1, 1",
                        "alexscaves:underzealot, 5, 1, 2",
                        "alexscaves:watcher, 3, 1, 1",
                        "alexscaves:corrodent, 5, 1, 2",
                        "alexscaves:magnetron, 3, 1, 1",
                        "alexscaves:teletor, 3, 1, 1",
                        "alexscaves:boundroid, 2, 1, 1",
                        "alexscaves:brainiac, 3, 1, 1",
                        "alexscaves:caniac, 3, 1, 2",
                        "alexscaves:licowitch, 2, 1, 1",
                        "alexscaves:forsaken, 1, 1, 1",
                        // Deeper and Darker
                        "deeperdarker:shattered, 5, 1, 2",
                        "deeperdarker:sculk_centipede, 4, 1, 2",
                        "deeperdarker:sludge, 3, 1, 1",
                        "deeperdarker:stalker, 2, 1, 1",
                        // The Undergarden
                        "undergarden:rotling, 4, 2, 3",
                        "undergarden:rotwalker, 5, 1, 2",
                        "undergarden:rotbeast, 2, 1, 1",
                        "undergarden:nargoyle, 3, 1, 1",
                        "undergarden:muncher, 3, 1, 2",
                        "undergarden:sploogie, 3, 1, 2",
                        "undergarden:forgotten, 4, 1, 2",
                        // The Twilight Forest
                        "twilightforest:troll, 4, 1, 2",
                        "twilightforest:minotaur, 4, 1, 2",
                        "twilightforest:king_spider, 3, 1, 1",
                        "twilightforest:fire_beetle, 3, 1, 2",
                        "twilightforest:pinch_beetle, 3, 1, 2",
                        "twilightforest:redcap, 3, 2, 3",
                        "twilightforest:blockchain_goblin, 3, 1, 1",
                        "twilightforest:lower_goblin_knight, 2, 1, 1",
                        // Ice and Fire
                        "iceandfire:myrmex_soldier, 3, 1, 2",
                        "iceandfire:myrmex_sentinel, 2, 1, 1",
                        "iceandfire:dread_ghoul, 4, 1, 2",
                        "iceandfire:dread_thrall, 4, 2, 3",
                        "iceandfire:dread_knight, 2, 1, 1",
                        "iceandfire:dread_scuttler, 2, 1, 1",
                        // L_Ender's Cataclysm
                        "cataclysm:amethyst_crab, 2, 1, 1",
                        "cataclysm:koboleton, 4, 1, 2"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        BURROWER_WEIGHT = b.comment("The Burrower (the mod's own cave creature, groups of 1-2): its weight among the cave monsters. 0 = never.")
                .defineInRange("burrower_weight", 10, 0, 1000);
        DEEP_BURROWER_WEIGHT = b.comment("The Deep Burrower (the mod's own cave brute, alone): its weight among the cave monsters. 0 = never.")
                .defineInRange("deep_burrower_weight", 4, 0, 1000);
        DEEP_BURROWER_DIGS = b.comment("The Deep Burrower tears through blocks to reach its prey (also needs the mobGriefing gamerule).",
                        "It never breaks containers / block entities, obsidian or bedrock; the blocks drop as items.")
                .define("deep_burrower_digs", true);
        ENDGELS_ENABLED = b.comment("Hedge's Bestiary Endgels (hedges_bestiary:endgel) join the Behemoth Moon for players in the air or high up:",
                        "endgels_min to endgels_max of them per wave, around each such player.")
                .define("endgels_enabled", true);
        ENDGELS_MIN = b.defineInRange("endgels_min", 1, 0, 10);
        ENDGELS_MAX = b.defineInRange("endgels_max", 2, 0, 10);
        DEEP_BURROWER_NATURAL = b.comment("The Deep Burrower also lives in the deep caves OUTSIDE the Behemoth Moon (day and night, it is dark",
                        "down there): natural spawns in the Overworld's caves, below deep_burrower_max_y, in the dark, out of the sky.",
                        "It is the only creature of the mod that does. Rare-ish: about as common as an Enderman in caves.")
                .define("deep_burrower_natural_spawns", true);
        DEEP_BURROWER_MAX_Y = b.comment("Highest Y level where the Deep Burrower spawns naturally (0 = the deepslate layers and below).")
                .defineInRange("deep_burrower_max_y", 0, -64, 320);
        DEEP_BURROWER_NATURAL_CHANCE = b.comment("Chance that a natural spawn of the Deep Burrower is allowed (lower it to make it rarer: 0.5 = half as many).")
                .defineInRange("deep_burrower_natural_chance", 1.0, 0.0, 1.0);
        DEEP_BURROWER_BIOME_BLACKLIST = b.comment("Cave biomes where it never spawns naturally (the special, hand-made caves of other mods).",
                        "\"namespace:*\" = every biome of a mod, \"#namespace:tag\" = a biome tag.")
                .defineListAllowEmpty("deep_burrower_biome_blacklist", List.of(
                        "alexscaves:*",
                        "minecraft:deep_dark",
                        "biomesoplenty:glowing_grotto",
                        "biomesoplenty:spider_nest",
                        "regions_unexplored:ancient_delta",
                        "regions_unexplored:bioshroom_caves",
                        "regions_unexplored:prismachasm",
                        "regions_unexplored:redstone_caves",
                        "deeperdarker:*",
                        "undergarden:*"
                ), o -> o instanceof String s && !s.isBlank());
        WAVE_RAVAGERS = b.comment("Once per Behemoth Moon, around EACH player (30 s to 2 min after the moon rises, on land only):",
                        "this many Behemoth Ravagers... (in addition to the mobs above; they do not count in max_mobs_per_player)")
                .defineInRange("wave_ravagers", 1, 0, 10);
        WAVE_STALKERS = b.comment("...and this many Behemoth Stalkers, as a pack.")
                .defineInRange("wave_stalkers", 4, 0, 20);
        MAX_MOBS_PER_PLAYER = b.comment("Maximum Behemoth mobs alive around each player (within ~96 blocks). Few, but tough.")
                .defineInRange("max_mobs_per_player", 10, 0, 100);
        FLYING_SHARE = b.comment("Part of those that can be flyers (0.25 = at most 25% flyers, the rest walks). 0 = no flyers.")
                .defineInRange("flying_share", 0.25, 0.0, 1.0);
        SPAWN_INTERVAL_SECONDS = b.comment("Seconds between two spawn attempts around each player.")
                .defineInRange("spawn_interval_seconds", 4, 1, 600);
        SPAWN_DISTANCE_MIN = b.comment("Minimum horizontal distance from a player where mobs appear.")
                .defineInRange("spawn_distance_min", 24, 8, 128);
        SPAWN_DISTANCE_MAX = b.comment("Maximum horizontal distance from a player where mobs appear.")
                .defineInRange("spawn_distance_max", 48, 8, 128);
        BEHEMOTH_XP_MULTIPLIER = b.comment("XP multiplier for the Behemoth mobs (risk -> reward).")
                .defineInRange("xp_multiplier", 2.0, 0.0, 100.0);
        DESPAWN_WHEN_MOON_ENDS = b.comment("When the moon ends (dawn), every Behemoth mob vanishes in a puff of smoke,",
                        "including those in unloaded chunks (they vanish when the chunk loads). Name-tagged mobs are kept.")
                .define("despawn_when_moon_ends", true);
        WAVES_ENABLED = b.comment("Waves: the Behemoth Moon gets worse every few minutes (stronger monsters, more of them, faster).")
                .define("waves_enabled", true);
        WAVE_COUNT = b.comment("Number of waves in a Behemoth night (the last one lasts until dawn).")
                .defineInRange("wave_count", 5, 1, 20);
        WAVE_SECONDS = b.comment("Length of a wave, in seconds (120 = a new wave every 2 minutes).")
                .defineInRange("wave_seconds", 120, 10, 3600);
        WAVE_STAT_BONUS = b.comment("Health and attack bonus PER WAVE for every monster of the moon (0.15 = +15% at wave 2, +30% at wave 3...).",
                        "Applied to the monsters already alive too.")
                .defineInRange("wave_stat_bonus", 0.15, 0.0, 10.0);
        WAVE_SPAWN_BOOST = b.comment("Extra monsters PER WAVE (0.5 = max_mobs_per_player x1, x1.5, x2, x2.5, x3).")
                .defineInRange("wave_spawn_boost", 0.5, 0.0, 10.0);
        WAVE_INTERVAL_CUT = b.comment("Spawner speed-up PER WAVE (0.15 = spawn_interval_seconds -15% each wave: 4 s, 3.4 s, 2.8 s, 2.2 s, 1.6 s).")
                .defineInRange("wave_interval_cut", 0.15, 0.0, 0.9);
        HUNT_RANGE = b.comment("The monsters of the moon smell players this far away (blocks), THROUGH WALLS, pick one and never",
                        "let go for the rest of the night. 0 = vanilla behaviour.")
                .defineInRange("hunt_range", 64.0, 0.0, 128.0);
        CLEAR_SKIES = b.comment("The Behemoth Moon chases the clouds: no rain or storm from dusk to dawn on a Behemoth night",
                        "(Enhanced Celestials hides every moon, and its fog, while it rains).")
                .define("clear_skies", true);
        b.pop();

        b.push("messages");
        MOON_NAME = b.comment("[WORLD RESTART] Name shown in /ec lunarForecast and in the Lunar Almanac.").define("name", "Behemoth Moon");
        RISE_MESSAGE = b.comment("[WORLD RESTART] Chat message when the moon rises.").define("rise_message", "The Heavy Hitters Are Out...");
        SET_MESSAGE = b.comment("[WORLD RESTART] Chat message when the moon sets. Leave empty for none.")
                .define("set_message", "The Behemoth Moon fades. The heavy hitters retreat into the dark.");
        MESSAGE_COLOR = b.comment("[WORLD RESTART] Colour of the messages (hex).")
                .define("color", "c2185b", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        b.pop();

        b.push("visuals_and_sounds");
        HERITAGE_AURAS = b.comment("The aura, the steps and the particles of a player who wears a boss's whole suit (Thalven, Korvath, Ysmera, the Lord of the Legions, Khar'Zuul). Read by each player's own game.")
                .define("heritage_auras", true);
        MOON_COLOR = b.comment("[WORLD RESTART] Moon tint (hex).")
                .define("moon_color", "d81b72", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        SKY_LIGHT_COLOR = b.comment("[WORLD RESTART] Tint of the night light on the world (hex).")
                .define("sky_light_color", "7a1060", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        MOON_SIZE = b.comment("[WORLD RESTART] Moon size (vanilla/EC normal = 20, EC super moons = 40).")
                .defineInRange("moon_size", 34.0, 1.0, 200.0);
        CUSTOM_MOON_TEXTURE = b.comment("[WORLD RESTART] Use the cracked, glowing Behemoth moon texture (false = vanilla moon, tinted).")
                .define("custom_moon_texture", true);
        RISE_SOUND = b.comment("Play the boss roar to every player when the moon rises.").define("rise_sound", true);
        RISE_SOUND_VOLUME = b.comment("Volume of the boss roar (1.0 = normal).").defineInRange("rise_sound_volume", 1.0, 0.0, 4.0);
        AMBIENT_MUSIC = b.comment("[WORLD RESTART] Dark ambient drone looping during the whole night (like EC's moon music).")
                .define("ambient_music", true);
        b.pop();

        b.pop(); // behemoth_moon

        b.comment(
                "==============================================================",
                " MOON CYCLE - who rises, and how often",
                "==============================================================",
                " When enabled, Behemoth Moon plans ALL the special moons (Enhanced Celestials' and its own).",
                " Every 'roll_every_nights' night(s), the sky rolls once with the weights below;",
                " 'behemothmoon:ordinary_night' = no special moon.",
                " Chance of a moon on a rolled night = its weight / total weight.",
                " Defaults (total 300), every night: Behemoth 21 -> 7%, the 4 Super moons 15 each -> 20% together,",
                " Blood/Blue/Harvest 40 each -> 40% together, ordinary night 99 -> 33%.",
                " Applies live (the forecast is rewritten within a few seconds)."
        ).push("moon_cycle");
        CYCLE_ENABLED = b.define("enabled", true);
        CYCLE_INTERVAL = b.comment("Roll a moon every N nights (1 = every night; nights in between are ordinary).")
                .defineInRange("roll_every_nights", 1, 1, 30);
        CYCLE_WEIGHTS = b.comment("Format: \"lunar_event_id, weight\". Unknown ids are ignored. Weight 0 = never.")
                .defineListAllowEmpty("moon_weights", List.of(
                        "behemothmoon:behemoth_moon, 21",
                        "enhancedcelestials:super_blood_moon, 15",
                        "enhancedcelestials:super_blue_moon, 15",
                        "enhancedcelestials:super_harvest_moon, 15",
                        "enhancedcelestials:super_moon, 15",
                        "enhancedcelestials:blood_moon, 40",
                        "enhancedcelestials:blue_moon, 40",
                        "enhancedcelestials:harvest_moon, 40",
                        "behemothmoon:ordinary_night, 99"
                ), o -> o instanceof String s && WEIGHT_ENTRY.matcher(s).matches());
        b.pop();

        b.comment(" Rifts of the worlds: on Behemoon, outside the Vale, another dimension of the pack may tear the sky near a player.").push("rifts");
        RIFT_MINUTES = b.comment("About how many minutes a player waits between two rifts (0: none open by themselves; the key of worlds still works).").defineInRange("minutes_between_rifts", 20, 0, 1440);
        b.pop();

        b.comment(" Falling stars: on Behemoon, now and then, one comes down near a player and leaves star glass. It breaks nothing.").push("falling_stars");
        STAR_MINUTES = b.comment("About how many minutes a player waits between two stars (0: none).").defineInRange("minutes_between_stars", 15, 0, 1440);
        b.pop();

        b.comment(
                "==============================================================",
                " THE MOON OF VESH - the last and the rarest",
                "==============================================================",
                " It can only come once Khar'Zuul has been beaten in this world: the first time by itself on the next night,",
                " then with its own chance every night (apart from the weights above), or with its seal."
        ).push("vesh_moon");
        VESH_ENABLED = b.define("enabled", true);
        VESH_CHANCE = b.comment("Chance per night, once Khar'Zuul has been beaten (0.01 = 1%).").defineInRange("chance_per_night", 0.01, 0.0, 1.0);
        VESH_SIEGE = b.comment("The night of combat for those who have beaten him (false: only the sky).").define("siege", true);
        VESH_LONGUE = b.comment("That night lasts twice as long.").define("long_night", true);
        b.comment(" The Day of Glory: the day after the moon of Vesh has been broken. All of the Happy Day, only stronger.").push("day_of_glory");
        GLOIRE_ENABLED = b.define("enabled", true);
        GLOIRE_EFFECTS = b.comment("Effects given to every player in the Overworld during the whole day. Format: \"modid:effect, amplifier\" (0 = level I).")
                .defineListAllowEmpty("effects", List.of(
                        "minecraft:haste, 2",
                        "minecraft:speed, 1",
                        "minecraft:luck, 3",
                        "minecraft:hero_of_the_village, 2",
                        "minecraft:strength, 1",
                        "minecraft:resistance, 0",
                        "minecraft:regeneration, 0"
                ), o -> o instanceof String s && EFFECT_ENTRY.matcher(s).matches());
        GLOIRE_XP = b.comment("XP multiplier for mobs killed by players (Happy Day: 2).").defineInRange("xp_multiplier", 4.0, 0.0, 100.0);
        GLOIRE_CROPS = b.comment("Drop multiplier for fully grown crops (Happy Day: 2).").defineInRange("crop_multiplier", 4.0, 1.0, 16.0);
        GLOIRE_FORTUNE = b.comment("Every block mined drops as with this level of Fortune (Happy Day: 3; 0 = off).").defineInRange("fortune", 5, 0, 10);
        b.pop();
        b.pop();

        b.comment(
                "==============================================================",
                " ARSENAL - Behemoth Shards and the gear forged from them",
                "=============================================================="
        ).push("arsenal");
        SHARD_DROP_CHANCE = b.comment("Chance that a Behemoth mob killed by a player drops Behemoth Shards.")
                .defineInRange("shard_drop_chance", 0.6, 0.0, 1.0);
        SHARDS_PER_60_HEALTH = b.comment("Extra shards per 60 max health of the mob (big mobs drop more). 0 = always 1 shard.")
                .defineInRange("shards_per_60_health", 1.0, 0.0, 10.0);
        SET_BONUS = b.comment("Full Behemoth armor: Strength I + Resistance I during the Behemoth Moon, +1 shard per kill,",
                        "and the violet fog becomes thinner.")
                .define("set_bonus", true);
        ENCHANTS_IN_LOOT = b.comment("Colossus Slayer, Starfall and Lunar Aegis can appear on random enchanted books and gear in loot chests",
                        "(like Mending: never at the enchanting table). The books can still be crafted.")
                .define("enchants_in_loot", true);
        ENCHANTS_IN_TRADES = b.comment("Librarian villagers can sell Colossus Slayer, Starfall and Lunar Aegis books.")
                .define("enchants_in_trades", true);
        LUNAR_BOOK_CHESTS = b.comment("Extra chance (percent) that these loot chests also contain a Behemoth enchanted book.",
                        "Format: \"loot_table_id, percent\". Only used if enchants_in_loot = true.")
                .defineListAllowEmpty("lunar_book_chests", List.of(
                        "minecraft:chests/ancient_city, 25",
                        "minecraft:chests/end_city_treasure, 25",
                        "minecraft:chests/bastion_treasure, 25",
                        "minecraft:chests/stronghold_library, 20",
                        "minecraft:chests/woodland_mansion, 15",
                        "minecraft:chests/desert_pyramid, 8",
                        "minecraft:chests/jungle_temple, 8",
                        "minecraft:chests/simple_dungeon, 6",
                        "minecraft:chests/abandoned_mineshaft, 4"
                ), o -> o instanceof String s && WEIGHT_ENTRY.matcher(s).matches());
        MERCHANT_LUNAR_BOOK = b.comment("The Moon Merchant (Happy Day) sells a Behemoth enchanted book of your choice, once per Happy Day.")
                .define("merchant_sells_lunar_book", true);
        MERCHANT_LUNAR_BOOK_LEVEL = b.comment("Level of that book (3 = the maximum of the three lunar enchantments).")
                .defineInRange("merchant_lunar_book_level", 3, 1, 3);
        b.pop();

        b.comment(
                "==============================================================",
                " HAPPY DAY - always follows a Behemoth Moon",
                "==============================================================",
                " Starts as soon as the Behemoth Moon ends (dawn) and lasts until dusk. Applies live."
        ).push("happy_day");
        HAPPY_ENABLED = b.comment("Enable the Happy Day after each Behemoth Moon.").define("enabled", true);
        HAPPY_START_MESSAGE = b.define("start_message", "☀ A Happy Day dawns! The survivors of the Behemoth Moon are blessed.");
        HAPPY_END_MESSAGE = b.comment("Leave empty for none.").define("end_message", "The Happy Day comes to an end. Rest well.");
        HAPPY_COLOR = b.comment("Colour of the Happy Day messages (hex).")
                .define("color", "ffcc33", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        HAPPY_EFFECTS = b.comment("Effects given to every player in the Overworld during the whole Happy Day.",
                        "Format: \"modid:effect, amplifier\"  (amplifier 0 = level I, 1 = level II...)")
                .defineListAllowEmpty("effects", List.of(
                        "minecraft:haste, 0",
                        "minecraft:speed, 0",
                        "minecraft:luck, 1",
                        "minecraft:hero_of_the_village, 0"
                ), o -> o instanceof String s && EFFECT_ENTRY.matcher(s).matches());
        HAPPY_BLOCK_HOSTILES = b.comment("No hostile mob spawns naturally during the Happy Day (caves included). Spawners still work.")
                .define("block_hostile_spawns", true);
        HAPPY_XP_MULTIPLIER = b.comment("XP multiplier for mobs killed by players during the Happy Day.")
                .defineInRange("xp_multiplier", 2.0, 0.0, 100.0);
        HAPPY_CROP_MULTIPLIER = b.comment("Drop multiplier for fully grown crops harvested during the Happy Day (1.0 = off).")
                .defineInRange("crop_multiplier", 2.0, 1.0, 16.0);
        HAPPY_HEAL = b.comment("Fully heal and feed every player when the Happy Day starts.").define("heal_at_dawn", true);
        HAPPY_FIREWORKS = b.comment("Launch harmless fireworks around players when the Happy Day starts.").define("fireworks", true);
        HAPPY_SOUND = b.comment("Play the Happy Day jingle at dawn.").define("jingle", true);
        HAPPY_FORTUNE = b.comment("Lunar Fortune: during the Happy Day, every block a player mines drops as if mined with Fortune III",
                        "(tools that already have Fortune III or more, or Silk Touch, are left alone).")
                .define("fortune_iii", true);
        HAPPY_REPAIR = b.comment("At dawn, the Moon mends each player's worn armor, depending on the Behemoth monsters they slew that night.")
                .define("armor_repair", true);
        KILL_TIERS = b.comment("Kills of Behemoth Moon monsters needed for tiers 2, 3 and 4 (tier 1 = below the first number).",
                        "Used by the armor repair and by the Moon Merchant's gift.")
                .defineList("kill_tiers", List.of(20, 45, 80), o -> o instanceof Integer i && i >= 0);
        REPAIR_PERCENTS = b.comment("Armor durability restored at tiers 1, 2, 3, 4 (percent of the maximum durability).")
                .defineList("repair_percents", List.of(25, 50, 75, 100), o -> o instanceof Integer i && i >= 0 && i <= 100);

        b.comment(
                "A special Wandering Trader visits a player when the Happy Day starts and leaves at dusk.",
                "Offer format: \"result_item, result_count, price_item, price_count, max_uses\"",
                "  e.g. \"create:brass_ingot, 8, minecraft:emerald, 4, 12\" = 8 brass ingots for 4 emeralds, 12 times.",
                "Offers whose items do not exist in the pack are skipped (see /behemothmoon check)."
        ).push("merchant");
        MERCHANT_ENABLED = b.define("enabled", true);
        MERCHANT_NAME = b.define("name", "Happy Day Merchant");
        MERCHANT_RANDOM_OFFERS = b.comment("How many offers are drawn at random from offer_pool (in addition to the guaranteed ones).")
                .defineInRange("random_offers", 9, 0, 40);
        MERCHANT_GUARANTEED = b.comment("Offers the merchant always has.")
                .defineListAllowEmpty("guaranteed_offers", List.of(
                        "minecraft:experience_bottle, 16, minecraft:emerald, 6, 8",
                        "minecraft:golden_apple, 2, minecraft:emerald, 5, 6",
                        "minecraft:enchanted_golden_apple, 1, minecraft:emerald_block, 4, 1"
                ), o -> o instanceof String s && TRADE_ENTRY.matcher(s).matches());
        MERCHANT_POOL = b.comment("Offers drawn at random each Happy Day.")
                .defineListAllowEmpty("offer_pool", List.of(
                        // Create
                        "create:brass_ingot, 8, minecraft:emerald, 4, 12",
                        "create:precision_mechanism, 2, minecraft:emerald, 6, 8",
                        "create:rose_quartz, 8, minecraft:emerald, 3, 12",
                        "create:experience_nugget, 32, minecraft:emerald, 4, 8",
                        // Mekanism
                        "mekanism:ingot_osmium, 12, minecraft:emerald, 4, 12",
                        "mekanism:alloy_infused, 4, minecraft:emerald, 4, 8",
                        "mekanism:alloy_reinforced, 2, minecraft:emerald, 8, 6",
                        "mekanism:basic_control_circuit, 4, minecraft:emerald, 5, 8",
                        "mekanism:ingot_refined_obsidian, 2, minecraft:emerald, 12, 4",
                        // Mystical Agriculture
                        "mysticalagriculture:inferium_essence, 32, minecraft:emerald, 3, 12",
                        "mysticalagriculture:prosperity_shard, 8, minecraft:emerald, 5, 8",
                        "mysticalagriculture:supremium_essence, 2, minecraft:emerald, 16, 3",
                        // Ars Nouveau / Iron's Spells
                        "ars_nouveau:source_gem, 8, minecraft:emerald, 5, 8",
                        "ars_nouveau:wilden_horn, 2, minecraft:emerald, 6, 6",
                        "irons_spellbooks:arcane_essence, 8, minecraft:emerald, 6, 8",
                        "irons_spellbooks:arcane_ingot, 1, minecraft:emerald, 12, 4",
                        // Ice and Fire
                        "iceandfire:silver_ingot, 8, minecraft:emerald, 4, 12",
                        "iceandfire:sapphire_gem, 3, minecraft:emerald, 6, 8",
                        "iceandfire:dragonbone, 4, minecraft:emerald, 10, 6",
                        "iceandfire:fire_dragon_blood, 1, minecraft:emerald, 20, 2",
                        "iceandfire:ice_dragon_blood, 1, minecraft:emerald, 20, 2",
                        // Twilight Forest
                        "twilightforest:raven_feather, 6, minecraft:emerald, 3, 8",
                        "twilightforest:ironwood_ingot, 4, minecraft:emerald, 6, 8",
                        "twilightforest:steeleaf_ingot, 4, minecraft:emerald, 6, 8",
                        "twilightforest:knightmetal_ingot, 3, minecraft:emerald, 10, 6",
                        "twilightforest:carminite, 4, minecraft:emerald, 8, 6",
                        "twilightforest:fiery_ingot, 1, minecraft:emerald, 16, 3",
                        // Apotheosis / Enigmatic Legacy
                        "apotheosis:gem_dust, 16, minecraft:emerald, 6, 8",
                        "apotheosis:rare_material, 4, minecraft:emerald, 10, 6",
                        "apotheosis:epic_material, 2, minecraft:emerald, 16, 4",
                        "apotheosis:sigil_of_socketing, 1, minecraft:emerald, 20, 3",
                        "enigmaticlegacy:astral_dust, 4, minecraft:emerald, 10, 4",
                        "enigmaticlegacy:etherium_ingot, 1, minecraft:emerald, 24, 2",
                        // Draconic Evolution / Occultism / Nature's Aura / Aether
                        "draconicevolution:draconium_ingot, 2, minecraft:emerald, 14, 4",
                        "occultism:spirit_attuned_gem, 2, minecraft:emerald, 10, 6",
                        "naturesaura:gold_leaf, 8, minecraft:emerald, 6, 8",
                        "naturesaura:sky_ingot, 2, minecraft:emerald, 14, 4",
                        "aether:ambrosium_shard, 16, minecraft:emerald, 4, 8",
                        "aether:zanite_gemstone, 6, minecraft:emerald, 6, 8",
                        // Food & vanilla treats
                        "farmersdelight:honey_glazed_ham_block, 1, minecraft:emerald, 8, 4",
                        "minecraft:diamond, 2, minecraft:emerald, 8, 8",
                        "minecraft:netherite_scrap, 1, minecraft:emerald, 24, 2",
                        "minecraft:totem_of_undying, 1, minecraft:emerald_block, 3, 1",
                        "minecraft:name_tag, 2, minecraft:emerald, 4, 4"
                ), o -> o instanceof String s && TRADE_ENTRY.matcher(s).matches());
        b.pop(); // merchant

        b.comment(
                "The Moon Merchant: falls from the Behemoth Moon like a violet comet, next to EACH player (on land, over water,",
                "in the air), at dawn of the Happy Day, in a shower of harmless shooting stars. Players underground get him as",
                "soon as they come back up. He congratulates them, gives a gift that depends on the monsters they slew, and",
                "sells the mod's materials and seals (plus a lunar book of their choice). He leaves when the Happy Day ends.",
                "Offer format: \"result_item, result_count, price_item, price_count, max_uses\".",
                "Gift format: \"item, weight, min_count, max_count\" (items missing from the pack are skipped)."
        ).push("moon_merchant");
        MOON_MERCHANT_ENABLED = b.define("enabled", true);
        MOON_MERCHANT_NAME = b.comment("His name (left at the default, it follows the game language; \"Moon Merchant\", the old default, counts as the default).")
                .define("name", "Super Kaelun Merchant");
        STAR_SHOWER = b.comment("A shower of harmless shooting stars accompanies his arrival.").define("star_shower", true);
        STAR_COUNT = b.comment("Shooting stars per arrival.").defineInRange("star_count", 14, 0, 64);
        STAR_SHARD_CHANCE = b.comment("Chance that a shooting star leaves a Behemoth Shard where it lands.")
                .defineInRange("star_shard_chance", 0.5, 0.0, 1.0);
        MOON_SHOP = b.comment("What he sells (materials with emeralds, lunar items with Behemoth Shards).")
                .defineListAllowEmpty("offers", List.of(
                        "behemothmoon:behemoth_shard, 3, minecraft:emerald, 8, 10",
                        "behemothmoon:behemoth_ingot, 1, minecraft:emerald_block, 3, 3",
                        "behemothmoon:behemoth_block, 8, minecraft:emerald, 10, 4",
                        "behemothmoon:blank_lunar_seal, 2, behemothmoon:behemoth_shard, 4, 4",
                        "behemothmoon:seal_super_moon, 1, behemothmoon:behemoth_shard, 8, 2",
                        "behemothmoon:seal_harvest_moon, 1, behemothmoon:behemoth_shard, 8, 2",
                        "behemothmoon:seal_blue_moon, 1, behemothmoon:behemoth_shard, 8, 2",
                        "behemothmoon:seal_blood_moon, 1, behemothmoon:behemoth_shard, 8, 2",
                        "behemothmoon:seal_super_harvest_moon, 1, behemothmoon:behemoth_shard, 14, 1",
                        "behemothmoon:seal_super_blue_moon, 1, behemothmoon:behemoth_shard, 14, 1",
                        "behemothmoon:seal_super_blood_moon, 1, behemothmoon:behemoth_shard, 14, 1",
                        "behemothmoon:seal_behemoth_moon, 1, behemothmoon:behemoth_shard, 24, 1"
                ), o -> o instanceof String s && TRADE_ENTRY.matcher(s).matches());
        MOON_BOOK_PRICE = b.comment("Price of the lunar book of your choice, in Behemoth Shards (level: arsenal.merchant_lunar_book_level).")
                .defineInRange("lunar_book_price", 32, 0, 64);
        GIFT_SHARDS = b.comment("Behemoth Shards in the gift at tiers 1, 2, 3, 4.")
                .defineList("gift_shards", List.of(3, 6, 10, 16), o -> o instanceof Integer i && i >= 0 && i <= 64);
        GIFT_ROLLS = b.comment("Number of items drawn from the tier's list (tiers 1, 2, 3, 4).")
                .defineList("gift_rolls", List.of(2, 3, 4, 5), o -> o instanceof Integer i && i >= 0 && i <= 12);
        GIFT_TIER_1 = b.comment("Tier 1 (\"Survivor\") gift list.")
                .defineListAllowEmpty("gift_tier_1", List.of(
                        "minecraft:golden_apple, 5, 1, 2",
                        "minecraft:experience_bottle, 5, 8, 16",
                        "minecraft:diamond, 4, 1, 3",
                        "mysticalagriculture:inferium_essence, 4, 16, 32",
                        "ars_nouveau:source_gem, 3, 4, 8",
                        "iceandfire:silver_ingot, 3, 4, 8",
                        "apotheosis:gem_dust, 3, 8, 16",
                        "apotheosis:common_material, 3, 4, 8",
                        "aether:ambrosium_shard, 3, 8, 16"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        GIFT_TIER_2 = b.comment("Tier 2 (\"Fighter\") gift list.")
                .defineListAllowEmpty("gift_tier_2", List.of(
                        "minecraft:diamond, 5, 3, 6",
                        "minecraft:emerald_block, 4, 1, 3",
                        "minecraft:netherite_scrap, 3, 1, 2",
                        "apotheosis:uncommon_material, 4, 3, 6",
                        "apotheosis:rare_material, 3, 2, 4",
                        "mysticalagriculture:prudentium_essence, 4, 8, 16",
                        "twilightforest:knightmetal_ingot, 3, 2, 4",
                        "iceandfire:sapphire_gem, 3, 2, 4",
                        "irons_spellbooks:arcane_essence, 3, 4, 8",
                        "ars_nouveau:wilden_horn, 2, 1, 2"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        GIFT_TIER_3 = b.comment("Tier 3 (\"Champion\") gift list.")
                .defineListAllowEmpty("gift_tier_3", List.of(
                        "minecraft:netherite_ingot, 3, 1, 1",
                        "minecraft:enchanted_golden_apple, 3, 1, 1",
                        "apotheosis:epic_material, 4, 1, 3",
                        "mysticalagriculture:imperium_essence, 3, 4, 8",
                        "iceandfire:dragonbone, 3, 4, 8",
                        "iceandfire:fire_dragon_blood, 2, 1, 1",
                        "twilightforest:carminite, 3, 4, 6",
                        "draconicevolution:draconium_ingot, 3, 4, 8",
                        "mekanism:ingot_refined_obsidian, 3, 2, 4",
                        "irons_spellbooks:arcane_ingot, 3, 1, 2",
                        "artifacts:feral_claws, 1, 1, 1",
                        "artifacts:power_glove, 1, 1, 1",
                        "artifacts:running_shoes, 1, 1, 1",
                        "artifacts:lucky_scarf, 1, 1, 1",
                        "artifacts:flame_pendant, 1, 1, 1",
                        "artifacts:shock_pendant, 1, 1, 1",
                        "artifacts:digging_claws, 1, 1, 1"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        GIFT_TIER_4 = b.comment("Tier 4 (\"Legend\") gift list.")
                .defineListAllowEmpty("gift_tier_4", List.of(
                        "minecraft:netherite_ingot, 4, 2, 3",
                        "minecraft:enchanted_golden_apple, 3, 1, 2",
                        "minecraft:totem_of_undying, 3, 1, 1",
                        "apotheosis:mythic_material, 4, 1, 2",
                        "mysticalagriculture:supremium_essence, 3, 4, 8",
                        "draconicevolution:awakened_draconium_ingot, 2, 1, 3",
                        "draconicevolution:wyvern_core, 2, 1, 1",
                        "enigmaticlegacy:etherium_ingot, 3, 2, 4",
                        "enigmaticlegacy:cosmic_heart, 1, 1, 1",
                        "iceandfire:ice_dragon_blood, 2, 1, 1",
                        "twilightforest:fiery_ingot, 3, 2, 4",
                        "mekanism:alloy_atomic, 3, 4, 8",
                        "artifacts:crystal_heart, 1, 1, 1",
                        "artifacts:vampiric_glove, 1, 1, 1",
                        "artifacts:cross_necklace, 1, 1, 1",
                        "artifacts:chorus_totem, 1, 1, 1"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        b.pop(); // moon_merchant

        b.pop(); // happy_day

        b.comment(
                "The Presences: purely visual. On some days a colossal sage of jade and gold rises beyond the horizon and",
                "watches the world until dusk; on some nights (any moon, special or not) a colossal crimson tyrant does.",
                "A line in the chat announces them. They change nothing else."
        ).push("presences");
        WATCHERS_ENABLED = b.define("enabled", true);
        WATCHER_DAWN_CHANCE = b.comment("Chance, each day, that the Watcher of the Dawn appears (0.1 = one day in ten).")
                .defineInRange("dawn_chance", 0.1, 0.0, 1.0);
        WATCHER_DUSK_CHANCE = b.comment("Chance, each night, that the Watcher of the Dusk appears (0.1 = one night in ten).")
                .defineInRange("dusk_chance", 0.1, 0.0, 1.0);
        b.pop();

        b.comment(
                "The Selenian Emissary: after enough Behemoth Moons fought, a turquoise meteorite falls near the player",
                "(during the day, away from their base) and the Emissary of the Seleniens walks out of it with two",
                "Crescent explorers. They stay at the crater: he gives the Chronicles of Behemoon (which explain how to craft the Star of Passage)."
        ).push("emissary");
        EMISSARY_ENABLED = b.define("enabled", true);
        EMISSARY_MOONS = b.comment("Behemoth Moons a player must fight before the Emissary comes to them.")
                .defineInRange("moons_fought", 25, 1, 1000);
        EMISSARY_KILLS = b.comment("Monsters of the moon a player must slay during a Behemoth Moon for it to count as fought.")
                .defineInRange("kills_per_moon", 10, 0, 1000);
        EMISSARY_PALIERS_MASTER = b.comment("With the Paliers mod: only moons fought once the player has reached the Master tier",
                        "(or above) count. Without Paliers, every moon fought counts.")
                .define("count_from_paliers_master", true);
        ALTAR_ANY_TIME = b.comment("The Selenian altar can be awakened at any hour, day or night, whatever the moon (it still needs the open sky).",
                        "false: only at night (from dusk to dawn).")
                .define("altar_any_time", true);
        ALTAR_REQUIRES_LEGEND = b.comment("With the Paliers mod: the altar's beam only carries to Behemoon players who reached the Legend tier",
                        "(Ascendant, given on arrival, then always follows Legend). Coming back from Behemoon is never blocked.")
                .define("altar_requires_legend", true);
        STAR_OF_PASSAGE_RECIPE = b.comment("The provisional crafting grid of the Star of Passage (behemothmoon:selenian_heart): nine blocks and items",
                        "of Cataclysm, Create, Golden Warden, Ars Nouveau, Mystical Agradditions, Mekanism, AE2, Draconic Evolution and",
                        "a Behemoth block. A slot whose mod is missing takes a vanilla stand-in; false removes the recipe (needs a restart).")
                .define("star_of_passage_recipe", true);
        b.pop();

        b.comment(
                "The Crescent travellers: an explorer and a mage of the People of the Crescent, fleeing the war with their",
                "wheelbarrow, wander every dimension. Sometimes they pass near a player, sometimes far away (a message tells",
                "where). They talk to whoever is kind, and they fight back very hard if attacked."
        ).push("explorers");
        TRAVELLERS_ENABLED = b.define("enabled", true);
        TRAVELLERS_MIN_DAYS = b.comment("Shortest time between two meetings, per player (in-game days).")
                .defineInRange("min_days_between", 2.0, 0.1, 100.0);
        TRAVELLERS_MAX_DAYS = b.comment("Longest time between two meetings, per player (in-game days).")
                .defineInRange("max_days_between", 4.0, 0.1, 100.0);
        TRAVELLERS_VISIT_DAYS = b.comment("How long they stay in the world before going on to another one (in-game days).")
                .defineInRange("visit_days", 1.5, 0.1, 30.0);
        TRAVELLERS_EXCLUDED_DIMENSIONS = b.comment("Dimensions where they never appear (regular expressions on the dimension id).",
                        "They come to every other world: the Nether, the End, the Aether, the Twilight Forest...")
                .defineListAllowEmpty("excluded_dimensions", List.of(
                        "minecraft:overworld", "ae2:spatial_storage", "irons_spellbooks:pocket_dimension", "flying_stuff:.*"),
                        o -> o instanceof String);
        b.pop();

        b.comment("Tempering (Sanguinite and Heliorite anvils): the rank III specialization's share per kind of piece, worked out on",
                "the piece's own base value (0.10 = +10 %). Kept at rank IV, one per piece.").push("tempering");
        TREMPE_EPEE = b.comment("Sword: base attack damage.").defineInRange("sword", 0.10, 0.0, 0.5);
        TREMPE_HACHE = b.comment("Axe: base attack damage.").defineInRange("axe", 0.15, 0.0, 0.5);
        TREMPE_PIOCHE = b.comment("Pickaxe: mining speed.").defineInRange("pickaxe", 0.25, 0.0, 1.0);
        TREMPE_ARMURE = b.comment("Armour piece: its armour toughness.").defineInRange("armor", 0.10, 0.0, 0.5);
        TREMPE_ARC = b.comment("Bow and crossbow: the arrow's damage.").defineInRange("bow", 0.10, 0.0, 0.5);
        TREMPE_BOUCLIER = b.comment("Shield: shorter disabled time.").defineInRange("shield", 0.25, 0.0, 0.75);
        b.pop();

        b.comment("AutonomRobotic's Create robot, at the mine.").push("robot");
        ROBOT_BUILDS = b.comment("It lays planks where it has nothing to stand on (ores high above it, holes): they vanish by themselves.").define("builds", true);
        ROBOT_PLANKS_SECONDS = b.comment("How long these planks last, in seconds. They never vanish under somebody's feet.").defineInRange("planks_seconds", 90, 5, 3600);
        b.pop();
        b.comment("Client-side settings (each player can change these in their own config).").push("client");
        FOG_ENABLED = b.comment("Thick violet fog during the Behemoth Moon.").define("fog", true);
        FOG_DISTANCE_FACTOR = b.comment("How far you can see in the fog (1.0 = normal render distance, 0.3 = very foggy).")
                .defineInRange("fog_distance_factor", 0.4, 0.05, 1.0);
        FOG_TINT_STRENGTH = b.comment("How strongly the fog/sky is tinted (0 = no tint, 1 = full colour).")
                .defineInRange("fog_tint_strength", 0.55, 0.0, 1.0);
        FOG_COLOR = b.comment("Fog colour (hex).")
                .define("fog_color", "3a0a33", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        HOURGLASS_ACTIONBAR = b.comment("Show the time left above the hotbar while holding the Lunar Hourglass.")
                .define("hourglass_actionbar", true);
        b.pop();

        SPEC = b.build();
    }

    private BMConfig() {
    }

    /** Reads a value, falling back to its default if the config file is not loaded yet. */
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoadedYet) {
            return value.getDefault();
        }
    }

    /**
     * A config text left at its default value becomes a translation key, so each player reads it in their own
     * language (fr_fr, fr_ca...). A text changed by the pack maker is shown exactly as written.
     */
    public static String textKey(ForgeConfigSpec.ConfigValue<String> value, String key) {
        String text = get(value);
        boolean legacy = value == MOON_MERCHANT_NAME && "Moon Merchant".equals(text); // the default before v2.7
        return text != null && (text.equals(value.getDefault()) || legacy) ? key : text;
    }

    public static net.minecraft.network.chat.MutableComponent text(ForgeConfigSpec.ConfigValue<String> value, String key) {
        String text = get(value);
        boolean legacy = value == MOON_MERCHANT_NAME && "Moon Merchant".equals(text); // the default before v2.7
        return text != null && (text.equals(value.getDefault()) || legacy)
                ? net.minecraft.network.chat.Component.translatable(key)
                : net.minecraft.network.chat.Component.literal(text == null ? "" : text);
    }

    public static double getD(ForgeConfigSpec.DoubleValue value) {
        return get(value);
    }

    public static boolean getB(ForgeConfigSpec.BooleanValue value) {
        return get(value);
    }

    public static int getI(ForgeConfigSpec.IntValue value) {
        return get(value);
    }

    public static int rgb(String hex, int fallback) {
        try {
            return Integer.parseInt(hex.trim().replace("#", ""), 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------ parsed entries

    public record SpawnEntry(String raw, ResourceLocation id, int weight, int minCount, int maxCount, boolean flying) {
    }

    public record EffectEntry(String raw, ResourceLocation id, int amplifier) {
    }

    public record TradeEntry(String raw, ResourceLocation result, int resultCount, ResourceLocation price, int priceCount, int maxUses) {
    }

    public static List<SpawnEntry> groundMobs() {
        return spawnEntries(get(GROUND_MOBS), false);
    }

    public static List<SpawnEntry> flyingMobs() {
        return spawnEntries(get(FLYING_MOBS), true);
    }

    public static List<SpawnEntry> seaMobs() {
        return spawnEntries(get(SEA_MOBS), false);
    }

    /** Gift lists use the mob entry format: "item, weight, min, max". tier = 1..4 */
    public static List<SpawnEntry> giftEntries(int tier) {
        ForgeConfigSpec.ConfigValue<List<? extends String>> list = switch (tier) {
            case 1 -> GIFT_TIER_1;
            case 2 -> GIFT_TIER_2;
            case 3 -> GIFT_TIER_3;
            default -> GIFT_TIER_4;
        };
        return spawnEntries(get(list), false);
    }

    public static List<TradeEntry> moonShop() {
        return tradeEntries(get(MOON_SHOP));
    }

    /** The value at index (tier - 1) of an integer list, or the fallback. */
    public static int tierValue(ForgeConfigSpec.ConfigValue<List<? extends Integer>> list, int tier, int fallback) {
        try {
            List<? extends Integer> values = get(list);
            if (tier - 1 < values.size()) {
                return values.get(tier - 1);
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    public static List<SpawnEntry> caveMobs() {
        return spawnEntries(get(CAVE_MOBS), false);
    }

    public static List<SpawnEntry> allMobs() {
        List<SpawnEntry> all = new ArrayList<>(groundMobs());
        all.addAll(flyingMobs());
        all.addAll(seaMobs());
        all.addAll(caveMobs());
        return all;
    }

    private static List<SpawnEntry> spawnEntries(List<? extends String> raws, boolean flying) {
        List<SpawnEntry> out = new ArrayList<>();
        for (String raw : raws) {
            String[] parts = raw.split(",");
            ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
            if (id == null) {
                continue;
            }
            int weight = parts.length > 1 ? parseInt(parts[1], 10) : 10;
            int min = parts.length > 2 ? parseInt(parts[2], 1) : 1;
            int max = parts.length > 3 ? parseInt(parts[3], min) : min;
            weight = Math.max(1, weight);
            min = Math.max(1, min);
            max = Math.max(min, max);
            out.add(new SpawnEntry(raw.trim(), id, weight, min, max, flying));
        }
        return out;
    }

    public static List<EffectEntry> happyEffects() {
        return effects(get(HAPPY_EFFECTS));
    }

    public static List<EffectEntry> gloryEffects() {
        return effects(get(GLOIRE_EFFECTS));
    }

    private static List<EffectEntry> effects(List<? extends String> raws) {
        List<EffectEntry> out = new ArrayList<>();
        for (String raw : raws) {
            String[] parts = raw.split(",");
            ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
            if (id == null) {
                continue;
            }
            int amplifier = parts.length > 1 ? parseInt(parts[1], 0) : 0;
            out.add(new EffectEntry(raw.trim(), id, Math.max(0, Math.min(255, amplifier))));
        }
        return out;
    }

    public static List<TradeEntry> guaranteedTrades() {
        return tradeEntries(get(MERCHANT_GUARANTEED));
    }

    public static List<TradeEntry> poolTrades() {
        return tradeEntries(get(MERCHANT_POOL));
    }

    private static List<TradeEntry> tradeEntries(List<? extends String> raws) {
        List<TradeEntry> out = new ArrayList<>();
        for (String raw : raws) {
            String[] parts = raw.split(",");
            if (parts.length < 4) {
                continue;
            }
            ResourceLocation result = ResourceLocation.tryParse(parts[0].trim());
            ResourceLocation price = ResourceLocation.tryParse(parts[2].trim());
            if (result == null || price == null) {
                continue;
            }
            int resultCount = Math.max(1, parseInt(parts[1], 1));
            int priceCount = Math.max(1, parseInt(parts[3], 1));
            int maxUses = parts.length > 4 ? Math.max(1, parseInt(parts[4], 8)) : 8;
            out.add(new TradeEntry(raw.trim(), result, resultCount, price, priceCount, maxUses));
        }
        return out;
    }

    public record WeightEntry(ResourceLocation id, int weight) {
    }

    public static List<WeightEntry> cycleWeights() {
        List<WeightEntry> out = new ArrayList<>();
        for (String raw : get(CYCLE_WEIGHTS)) {
            String[] parts = raw.split(",");
            ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
            if (id != null && parts.length > 1) {
                int weight = Math.max(0, parseInt(parts[1], 0));
                if (weight > 0) {
                    out.add(new WeightEntry(id, weight));
                }
            }
        }
        return out;
    }

    /** Loot table id -> chance (0..1) of an extra Behemoth enchanted book. */
    public static java.util.Map<ResourceLocation, Double> lunarBookChests() {
        java.util.Map<ResourceLocation, Double> out = new java.util.HashMap<>();
        for (String raw : get(LUNAR_BOOK_CHESTS)) {
            String[] parts = raw.split(",");
            ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
            if (id != null && parts.length > 1) {
                int percent = Math.max(0, Math.min(100, parseInt(parts[1], 0)));
                if (percent > 0) {
                    out.put(id, percent / 100.0);
                }
            }
        }
        return out;
    }

    public static List<Integer> moonPhases() {
        List<Integer> out = new ArrayList<>();
        for (Object phase : get(MOON_PHASES)) { // TOML may hand back Long or Integer
            int p = ((Number) phase).intValue();
            if (p >= 0 && p <= 7 && !out.contains(p)) {
                out.add(p);
            }
        }
        return out;
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Whether the Crescent travellers may appear in this dimension. */
    public static boolean explorersAllowedIn(String dimension) {
        for (String pattern : get(TRAVELLERS_EXCLUDED_DIMENSIONS)) {
            try {
                if (dimension.matches(pattern.trim())) {
                    return false;
                }
            } catch (java.util.regex.PatternSyntaxException e) {
                if (dimension.equals(pattern.trim())) {
                    return false;
                }
            }
        }
        return true;
    }
}
