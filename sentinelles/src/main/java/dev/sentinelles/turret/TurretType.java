package dev.sentinelles.turret;

import dev.sentinelles.registry.ModItems;
import dev.sentinelles.registry.ModTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/**
 * The eight turrets. Default values here are only the defaults of the server config
 * (serverconfig/sentinelles-server.toml), where every number can be changed.
 */
public enum TurretType {

    /** Early game: shoots real arrows (tipped and spectral arrows keep their effect). */
    CROSSBOW("crossbow", Resource.ARROWS, 6.0, 16, 30, 1, 0, false, true, 1),
    /** Create tier: very fast hitscan bullets, overheats when it fires too long. */
    GATLING("gatling", Resource.BULLETS, 2.5, 20, 3, 1, 0, true, true, 2),
    /** Create tier: lobs shells high over walls (no line of sight needed), area damage, minimum range. */
    MORTAR("mortar", Resource.SHELLS, 12.0, 30, 70, 1, 0, false, false, 1),
    /** Create tier: anti-air only (phantoms, ghasts, elytra / aircraft pilots), area burst at the target. */
    FLAK("flak", Resource.BULLETS, 8.0, 36, 16, 2, 0, true, true, 2),
    /** Harpoon gun: only shoots what is in the water, works underwater (other turrets cannot see through water). */
    AQUATIC("aquatic", Resource.HARPOONS, 7.0, 20, 20, 1, 20_000, false, true, 0),
    /** Mekanism tier: chain lightning (FE energy). */
    TESLA("tesla", Resource.ENERGY, 7.0, 14, 30, 1500, 100_000, false, true, 0),
    /** Short-range cone of fire (FE energy). Sets mobs on fire, never blocks. Ignores fire-immune mobs. */
    FLAMETHROWER("flamethrower", Resource.ENERGY, 2.0, 8, 5, 120, 60_000, false, true, 0),
    /** Magic tier: ice bolt that slows and freezes everything around the target (arcane fuel). */
    FROST("frost", Resource.ARCANE, 2.0, 16, 25, 1, 0, false, true, 0),
    /** Never shoots; heals and protects allies around it (FE energy). */
    SUPPORT("support", Resource.ENERGY, 3.0, 10, 60, 400, 50_000, false, false, 0),
    /** Endgame: Warden-like sonic boom. Goes through walls, ignores armor. Very energy hungry. */
    SCULK("sculk", Resource.ENERGY, 18.0, 22, 100, 25_000, 500_000, false, false, 0),
    /** Behemoth Moon: a beam of sunlight that burns harder the longer it stays on the same target (FE energy). */
    HELIORITE("heliorite", Resource.ENERGY, 60.0, 28, 10, 50_000, 10_000_000, false, true, 0),
    /** Behemoth Moon: the Scarlet Legion's ballista. Slow, very long range, heavy bolts that go through a whole line. */
    BALLISTA("ballista", Resource.BOLTS, 200.0, 44, 60, 1, 0, false, true, 10);

    public enum Resource {
        ARROWS, BULLETS, SHELLS, HARPOONS, ARCANE, ENERGY, BOLTS
    }

    private final String id;
    private final Resource resource;
    private final double defaultDamage;
    private final int defaultRange;
    private final int defaultCooldown;
    private final int defaultCost;
    private final int energyCapacity;
    private final boolean usesHeat;
    private final boolean needsLineOfSight;
    private final int defaultFuelPerTick;

    TurretType(String id, Resource resource, double damage, int range, int cooldown, int cost, int energyCapacity,
               boolean usesHeat, boolean needsLineOfSight, int fuelPerTick) {
        this.id = id;
        this.resource = resource;
        this.defaultDamage = damage;
        this.defaultRange = range;
        this.defaultCooldown = cooldown;
        this.defaultCost = cost;
        this.energyCapacity = energyCapacity;
        this.usesHeat = usesHeat;
        this.needsLineOfSight = needsLineOfSight;
        this.defaultFuelPerTick = fuelPerTick;
    }

    /** Mechanical turrets burn furnace fuel (coal, wood, any mod's fuel) while they are in combat. */
    public boolean needsFuel() {
        return defaultFuelPerTick > 0;
    }

    /** Burn time used per tick of combat (coal = 1600). */
    public int defaultFuelPerTick() {
        return defaultFuelPerTick;
    }

    public String id() {
        return id;
    }

    public String blockId() {
        return id + "_turret";
    }

    public Resource resource() {
        return resource;
    }

    public double defaultDamage() {
        return defaultDamage;
    }

    public int defaultRange() {
        return defaultRange;
    }

    public int defaultCooldown() {
        return defaultCooldown;
    }

    /** Items per shot, FE per shot, or arcane charges per shot depending on the resource. */
    public int defaultCost() {
        return defaultCost;
    }

    public int energyCapacity() {
        return energyCapacity;
    }

    public boolean usesHeat() {
        return usesHeat;
    }

    public boolean needsLineOfSight() {
        return needsLineOfSight;
    }

    /** Energy is the turret's only resource (tesla, support, sculk). */
    public boolean usesEnergy() {
        return resource == Resource.ENERGY;
    }

    /** Has an FE buffer: energy turrets, and item turrets that also need power (aquatic). */
    public boolean needsPower() {
        return energyCapacity > 0;
    }

    /** FE per shot of an item turret that also needs power (the energy turrets use their "cost"). */
    public int defaultEnergyPerShot() {
        return this == AQUATIC ? 250 : 0;
    }

    public boolean usesItems() {
        return resource != Resource.ENERGY;
    }

    /** Made of Behemoth Moon's materials: without that mod these turrets have no recipe and stay out of the menus. */
    public boolean fromBehemoon() {
        return this == HELIORITE || this == BALLISTA;
    }

    /** The heliorite turret: its beam gathers strength on one target. */
    public boolean focuses() {
        return this == HELIORITE;
    }

    /** The support turret heals instead of shooting. */
    public boolean isSupport() {
        return this == SUPPORT;
    }

    /** Height of the head's pivot above the block's bottom, in blocks. */
    public double pivotY() {
        return 0.75;
    }

    /** Mortar: closest target it can hit (horizontal distance). */
    public double minRange() {
        return this == MORTAR ? 5.0 : 0.0;
    }

    /** Mortar: how high above itself it can still hit (blocks). */
    public double maxHeightAbove() {
        return 40.0;
    }

    public boolean acceptsAmmo(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return switch (resource) {
            case ARROWS -> stack.is(ItemTags.ARROWS);
            case BULLETS -> stack.is(ModItems.BULLETS.get());
            case SHELLS -> stack.is(ModItems.MORTAR_SHELL.get());
            case HARPOONS -> stack.is(ModItems.HARPOON.get());
            case ARCANE -> arcaneValue(stack) > 0;
            case ENERGY -> false;
            case BOLTS -> stack.is(ModItems.BALLISTA_BOLT.get());
        };
    }

    /** Arcane charges given by one item of arcane fuel (0 = not a fuel). */
    public static int arcaneValue(ItemStack stack) {
        if (stack.is(ModTags.ARCANE_FUEL_RICH)) {
            return 36;
        }
        if (stack.is(ModTags.ARCANE_FUEL)) {
            return 4;
        }
        return 0;
    }

    public static TurretType byId(String id) {
        for (TurretType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return CROSSBOW;
    }

    /** 1.6.1: these two became far stronger; under a new name, their old numbers in a config already written do not hold them back. */
    public String configKey() {
        return fromBehemoon() ? id + "_v2" : id;
    }

    /** What a true boss still takes of them: no more than what they did to him before 1.6.1 (14 a pulse, 45 a bolt). */
    public double bossShare() {
        return this == HELIORITE ? 14.0 / 60.0 : this == BALLISTA ? 45.0 / 200.0 : 1.0;
    }
}
