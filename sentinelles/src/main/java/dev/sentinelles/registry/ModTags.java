package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** Tags pack makers can edit with a data pack or KubeJS. */
public final class ModTags {

    /** 4 arcane charges per item (lapis, amethyst, source gem, arcane essence...). */
    public static final TagKey<Item> ARCANE_FUEL = item("arcane_fuel");
    /** 36 arcane charges per item (lapis block, source gem block...). */
    public static final TagKey<Item> ARCANE_FUEL_RICH = item("arcane_fuel_rich");

    /** Turrets never shoot these (armor stands, NPCs...). */
    public static final TagKey<EntityType<?>> IGNORED = entity("ignored");
    /** Extra bosses (on top of forge:bosses): turrets deal reduced damage to them. */
    public static final TagKey<EntityType<?>> BOSSES = entity("bosses");
    /** Large but common creatures of Behemoon: the turrets made there strike them at full strength (they are no bosses). */
    public static final TagKey<EntityType<?>> FULL_DAMAGE = entity("full_damage");
    /** Extra flying mobs for the flak turret (on top of the automatic detection). */
    public static final TagKey<EntityType<?>> FLYING = entity("flying");
    public static final TagKey<EntityType<?>> FORGE_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("forge", "bosses"));

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, Sentinelles.id(path));
    }

    private static TagKey<EntityType<?>> entity(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, Sentinelles.id(path));
    }

    private ModTags() {
    }
}
