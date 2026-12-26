package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v2.17.0 - the creatures of the DA's bestiary drawn from their GLB (lot 0: the three pilots of the animation
 * pipeline). Each has its entity, a spawn egg (creative, spawn eggs tab) and its test statistics from
 * /behemothmoon_creatures/&lt;id&gt;.json. No natural spawn yet.
 */
public final class ModCreatures {

    /** id -> egg colours (base, spots). */
    private static final Map<String, int[]> EGGS = new LinkedHashMap<>();

    static {
        EGGS.put("picore_lune", new int[]{0x5B4479, 0xC9B8FF});
        EGGS.put("lynx_du_val", new int[]{0x55796B, 0x5FE8D6});
        EGGS.put("dragon_de_jade", new int[]{0x1F6B55, 0x9BE8C8});
        // lot 2a - the Val selenien
        EGGS.put("valcorne", new int[]{0x6E8C6A, 0x5FE8D6});
        EGGS.put("plieur_de_cime", new int[]{0x2F6E5C, 0xF2E6A8});
        EGGS.put("oriflamme_du_val", new int[]{0xE8F4EE, 0x6FD9C8});
        EGGS.put("deux_rames", new int[]{0x3E8C7A, 0xCFF5EC});
        EGGS.put("sonde_roche", new int[]{0x5B6470, 0x7FE0D0});
        EGGS.put("echassier_ilun", new int[]{0xD8E8E4, 0x3FB8A8});
        EGGS.put("poisson_de_jade", new int[]{0x2E9C7E, 0xBFF2E4});
        // v2.21.0 - the Vale's caves
        EGGS.put("papillon_des_voutes", new int[]{0xEFE6CF, 0x6FD9C8});
        EGGS.put("mousselet_des_corniches", new int[]{0x9C8A72, 0x6FA15A});
        // v2.22.0 - lot 3: the Mers de Regolithe (the Picore-lune, a pilot of lot 0, is one of them)
        EGGS.put("sautefaille_du_croissant", new int[]{0x6E5C86, 0xC9B8FF});
        EGGS.put("loup_des_iles", new int[]{0x7A6E8C, 0xB79CFF});
        EGGS.put("fendecume", new int[]{0x2E2740, 0xA77BFF});
        EGGS.put("kraken_des_profondeurs", new int[]{0x241C38, 0x9C7BE8});
        EGGS.put("meduse_lanterne", new int[]{0x6A7FD0, 0xE6DAFF});
        EGGS.put("voilier_des_brisants", new int[]{0x3B3F5C, 0xD8CCFF});
        EGGS.put("retourne_galet", new int[]{0x5C5470, 0xB8A6D9});
        EGGS.put("fusant_amethyste", new int[]{0x3A2F6B, 0xC7C9E0});
        EGGS.put("pelerin_du_croissant", new int[]{0x2F3366, 0xE0D4FF});
        EGGS.put("rosace_des_tombants", new int[]{0x7E5AA8, 0xF0C8FF});
        // v2.25.0 - lot 4a: the Scarlet Legion's army (blackened iron, bronze, scarlet)
        EGGS.put("legionnaire_de_ligne", new int[]{0x2A2426, 0xB0221A});
        EGGS.put("briseur_ecarlate", new int[]{0x1C1718, 0xFF6A20});
        EGGS.put("cavalier_de_bronze", new int[]{0x6E4A26, 0xB0221A});
        EGGS.put("vigie_des_cretes", new int[]{0x5E1E1A, 0xFFB040});
        EGGS.put("korvath", new int[]{0x302935, 0xB1282E});
        EGGS.put("titan_de_korvath", new int[]{0x302A2C, 0xFF6A20});
        EGGS.put("molosse_de_garde_de_korvath", new int[]{0x2E2426, 0xC48A3A});
        EGGS.put("tusker", new int[]{0x6E2A2C, 0x34405A});
        EGGS.put("graveur_des_sceaux", new int[]{0x161213, 0xB0221A});
        EGGS.put("aiguilleur_de_sang", new int[]{0x552B20, 0xFF4030});
        // v2.25.1 - the scarlet region's wildlife (land, sea, caves)
        EGGS.put("fauchecendre", new int[]{0x6E6A66, 0xC4502A});
        EGGS.put("charognard_ecarlate", new int[]{0x2A1E1C, 0xE8DCC8});
        EGGS.put("detritivore_volcanique", new int[]{0x4E2A5A, 0xFF8A30});
        EGGS.put("prionosuchus_des_greves", new int[]{0x6A6A5A, 0xB04030});
        EGGS.put("mosasaure_des_gouffres", new int[]{0x3A4A5A, 0xFF8040});
        EGGS.put("tarantule_des_failles", new int[]{0x2E1A1C, 0xFF5020});
        EGGS.put("lava_golem", new int[]{0x2A2426, 0xFF7A20});
        EGGS.put("roussette_des_fumerolles", new int[]{0x3A2E2A, 0xE0A050});
        EGGS.put("gecko_des_lianes", new int[]{0xB0221A, 0xE8C080});
        EGGS.put("queue_de_gecko", new int[]{0xB0221A, 0x6E1A14});
        // v2.33.0 - the Val's royal guards (jade and turquoise)
        EGGS.put("gardien_espadon", new int[]{0xE8E2D0, 0x2FB89A});
        EGGS.put("gardien_gantelets", new int[]{0xE8E2D0, 0x3FD8E0});
        // v2.35.0 - Ysmera; the Val's seven soldiers, its golem (built, the egg is for trials) and its two elders
        EGGS.put("eclaireuse_tombee", new int[]{0, 0});
        EGGS.put("thalven", new int[]{0x43245E, 0xC27CFF});
        EGGS.put("thalven_voyageur", new int[]{0, 0});
        EGGS.put("chef_des_legions", new int[]{0x17131C, 0xE0252A});
        EGGS.put("ombre_de_korvath", new int[]{0, 0});
        EGGS.put("ombre_d_ysmera", new int[]{0, 0});
        EGGS.put("ysmera", new int[]{0xEFE6D8, 0xD02418});
        EGGS.put("garde_lancier", new int[]{0xDCE8E4, 0x3F8FB0});
        EGGS.put("garde_rempart", new int[]{0xB8C8C8, 0x2E7F96});
        EGGS.put("garde_archer", new int[]{0xDCE8E4, 0x4C9A6A});
        EGGS.put("garde_soigneuse", new int[]{0xF2F0E4, 0x59FF9D});
        EGGS.put("garde_prismiste", new int[]{0xE4E8F4, 0x54CBFF});
        EGGS.put("garde_cavalier", new int[]{0xC8D4C8, 0x6E8C6A});
        EGGS.put("garde_eclaireuse", new int[]{0xD8E4D4, 0x2F6E5C});
        EGGS.put("golem_de_selenite", new int[]{0x5FCFC0, 0xE0C060});
        EGGS.put("gardien_des_memoires", new int[]{0x4E6E9A, 0xF2F2F2});
        EGGS.put("grand_gardien", new int[]{0xF2EEDC, 0x3FC8B0});
        // test branch - Khar'Zuul, and what he calls out of the dark
        EGGS.put("khar_zuul", new int[]{0xD8D2C8, 0x8E1420});
        EGGS.put("ombre_khar_zuul", new int[]{0x140A0E, 0xFF4A1A});
    }

    public static final Map<String, RegistryObject<EntityType<BehemoonCreature>>> TYPES = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> SPAWN_EGGS = new LinkedHashMap<>();

    static {
        for (Map.Entry<String, int[]> e : EGGS.entrySet()) {
            String id = e.getKey();
            CreatureSpecies s = CreatureSpecies.get(id);
            MobCategory category = switch (s.category) {
                case "monster" -> MobCategory.MONSTER;
                case "water" -> MobCategory.WATER_CREATURE;
                case "fish" -> MobCategory.WATER_AMBIENT;
                // v2.18.0: canopy, air and gallery dwellers - spawned by ValLife near the players, not by the biome
                case "ambient" -> MobCategory.AMBIENT;
                default -> MobCategory.CREATURE;
            };
            RegistryObject<EntityType<BehemoonCreature>> type = ModEntities.ENTITIES.register(id, () -> {
                EntityType.Builder<BehemoonCreature> b = EntityType.Builder.<BehemoonCreature>of(factory(id), category)
                        .sized(s.width, s.height)
                        .clientTrackingRange(Math.max(8, (int) Math.ceil(s.width * 4)));
                if (id.equals("khar_zuul") || id.equals("ombre_khar_zuul")) {
                    b.updateInterval(1); // (he moves fast: every tick, not one out of three)
                }
                // v2.25.0 - the Legion is immune to lava, fire and the Scarlet Magma (Alexandre)
                return (s.fireImmune ? b.fireImmune() : b).build(BehemothMoon.MOD_ID + ":" + id);
            });
            TYPES.put(id, type);
            int[] c = e.getValue();
            if (id.equals("eclaireuse_tombee") || id.equals("thalven_voyageur") || id.startsWith("ombre_d")) {
                continue; // (v2.36.0 - brought by her quest alone)
            }
            SPAWN_EGGS.put(id, ModItems.ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, c[0], c[1], new Item.Properties())));
        }
    }

    private ModCreatures() {
    }

    /** v2.35.0 - those who have a class of their own. */
    private static EntityType.EntityFactory<BehemoonCreature> factory(String id) {
        return switch (id) {
            case "eclaireuse_tombee" -> dev.behemothmoon.val.Eclaireuse.Tombee::new;
            case "thalven" -> dev.behemothmoon.creature.Thalven::new;
            case "thalven_voyageur" -> dev.behemothmoon.creature.VoyageurLibere::new;
            case "chef_des_legions" -> dev.behemothmoon.creature.ChefDesLegions::new;
            case "ombre_de_korvath", "ombre_d_ysmera" -> dev.behemothmoon.creature.OmbreDuBras::new;
            case "ysmera" -> dev.behemothmoon.ysmera.Ysmera::new;
            case "gardien_des_memoires" -> dev.behemothmoon.val.GardienMemoires::new;
            case "grand_gardien" -> dev.behemothmoon.val.GrandGardien::new;
            case "khar_zuul" -> dev.behemothmoon.kharzuul.KharZuul::new;
            case "ombre_khar_zuul" -> dev.behemothmoon.kharzuul.Ombre::new;
            default -> dev.behemothmoon.creature.Korvath.factory(id);
        };
    }

    /** Called from ModEntities.onAttributes. */
    public static void attributes(EntityAttributeCreationEvent event) {
        TYPES.forEach((id, type) -> event.put(type.get(), BehemoonCreature.attributes(CreatureSpecies.get(id)).build()));
    }

    /**
     * v2.18.0 - where the biome may make them appear (the Vale's biome lists Valcorne, Lynx, Echassier and the two
     * fish; the canopy, air and gallery ones come from dev.behemothmoon.world.ValLife).
     */
    public static void placements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) {
        var ground = net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND;
        var water = net.minecraft.world.entity.SpawnPlacements.Type.IN_WATER;
        var surface = net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        var floor = net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR;
        var replace = net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE;
        TYPES.forEach((id, type) -> {
            switch (id) {
                case "valcorne", "lynx_du_val" -> event.register(type.get(), ground, surface, (t, level, reason, pos, random) ->
                        level.getBlockState(pos.below()).is(BehemoonBlocks.SELENIAN_GRASS_BLOCK.get()) && level.getRawBrightness(pos, 0) > 8, replace);
                case "echassier_ilun" -> event.register(type.get(), ground, surface, (t, level, reason, pos, random) -> {
                    if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                        return false;
                    }
                    for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 0, 4))) {
                        // at world generation the level is a one-chunk region: never read past it
                        if (level.hasChunkAt(p) && level.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) {
                            return true;
                        }
                    }
                    return false;
                }, replace);
                case "deux_rames" -> event.register(type.get(), water, floor, (t, level, reason, pos, random) ->
                        level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) && depth(level, pos) <= 3, replace);
                case "poisson_de_jade" -> event.register(type.get(), water, floor, (t, level, reason, pos, random) ->
                        level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) && level.getFluidState(pos.above()).is(net.minecraft.tags.FluidTags.WATER), replace);
                // v2.22.0 - the Mers de Regolithe: the herds and packs on the islands' firm ground, the schools in open water
                case "sautefaille_du_croissant", "loup_des_iles" -> event.register(type.get(), ground, surface, (t, level, reason, pos, random) -> {
                    var under = level.getBlockState(pos.below());
                    return (under.is(ModBlocks.REGOLITH.get()) || under.is(BlockTags.DIRT) || under.is(BlockTags.BASE_STONE_OVERWORLD)
                            || under.getSoundType() == net.minecraft.world.level.block.SoundType.STONE) && level.getRawBrightness(pos, 0) > 8
                            && level.getFluidState(pos).isEmpty() && level.getFluidState(pos.below()).isEmpty()
                            && level.canSeeSky(pos); // on the islands, not in their caves (CI 2.22.0: some spawned 60 blocks down)
                }, replace);
                case "fusant_amethyste" -> event.register(type.get(), water, floor, (t, level, reason, pos, random) ->
                        level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) && depth(level, pos) >= 5, replace);
                case "meduse_lanterne", "voilier_des_brisants" -> event.register(type.get(), water, floor, (t, level, reason, pos, random) ->
                        level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) && depth(level, pos) >= 3, replace);
                default -> event.register(type.get(), net.minecraft.world.entity.SpawnPlacements.Type.NO_RESTRICTIONS, surface,
                        (t, level, reason, pos, random) -> true, replace);
            }
        });
    }

    /** Blocks of water above this one, up to the surface. */
    private static int depth(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        int d = 0;
        BlockPos p = pos;
        while (d < 8 && level.getFluidState(p.above()).is(net.minecraft.tags.FluidTags.WATER)) {
            p = p.above();
            d++;
        }
        return d + 1;
    }

    /** Forces the static registration (before the registries are frozen). */
    public static void init() {
    }
}
