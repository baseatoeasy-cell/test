package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
                default -> MobCategory.CREATURE;
            };
            RegistryObject<EntityType<BehemoonCreature>> type = ModEntities.ENTITIES.register(id,
                    () -> EntityType.Builder.<BehemoonCreature>of(BehemoonCreature::new, category)
                            .sized(s.width, s.height)
                            .clientTrackingRange(Math.max(8, (int) Math.ceil(s.width * 4)))
                            .build(BehemothMoon.MOD_ID + ":" + id));
            TYPES.put(id, type);
            int[] c = e.getValue();
            SPAWN_EGGS.put(id, ModItems.ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, c[0], c[1], new Item.Properties())));
        }
    }

    private ModCreatures() {
    }

    /** Called from ModEntities.onAttributes. */
    public static void attributes(EntityAttributeCreationEvent event) {
        TYPES.forEach((id, type) -> event.put(type.get(), BehemoonCreature.attributes(CreatureSpecies.get(id)).build()));
    }

    /** Forces the static registration (before the registries are frozen). */
    public static void init() {
    }
}
