package dev.sentinelles.config;

import dev.sentinelles.turret.TurretType;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Server config: [world]/serverconfig/sentinelles-server.toml (put a copy in defaultconfigs/ to apply it to new
 * worlds). Forge sends it to every client that joins, so the menus and tooltips show the server's numbers.
 */
public final class SConfig {

    public static final ForgeConfigSpec SPEC;

    // ---------------- General ----------------
    public static final ForgeConfigSpec.BooleanValue ALLOW_PLAYER_TARGETING;
    public static final ForgeConfigSpec.IntValue SCAN_INTERVAL;
    public static final ForgeConfigSpec.IntValue MAX_TURRETS_PER_PLAYER;
    public static final ForgeConfigSpec.IntValue MAX_SCULK_PER_PLAYER;
    public static final ForgeConfigSpec.IntValue MAX_HELIORITE_PER_PLAYER;
    public static final ForgeConfigSpec.BooleanValue PROTECT_TURRETS;
    public static final ForgeConfigSpec.BooleanValue OPS_BYPASS;
    public static final ForgeConfigSpec.DoubleValue SOUND_VOLUME;

    // ---------------- Balance ----------------
    public static final ForgeConfigSpec.DoubleValue BOSS_DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BOSS_HEALTH_THRESHOLD;
    public static final ForgeConfigSpec.BooleanValue KILLS_DROP_XP;
    public static final ForgeConfigSpec.DoubleValue FUEL_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue KILLS_DROP_LOOT;
    public static final ForgeConfigSpec.IntValue GATLING_HEAT_PER_SHOT;

    // ---------------- Per turret ----------------
    public static final Map<TurretType, TypeValues> TYPES = new EnumMap<>(TurretType.class);

    public record TypeValues(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.DoubleValue damage,
                             ForgeConfigSpec.IntValue range, ForgeConfigSpec.IntValue cooldown,
                             ForgeConfigSpec.IntValue cost, ForgeConfigSpec.IntValue fuelPerTick,
                             ForgeConfigSpec.IntValue energyPerShot) {
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("general");
        ALLOW_PLAYER_TARGETING = b.comment("Allow turrets to shoot players at all. When false, the 'Players' switch of the",
                        "turret menu does nothing (pure PvE server). Allies (owner + same /team) are never shot.")
                .define("allowPlayerTargeting", true);
        SCAN_INTERVAL = b.comment("Ticks between two target searches of an idle turret (20 ticks = 1 s).",
                        "Higher = lighter for the server, slower reaction.")
                .defineInRange("scanIntervalTicks", 10, 2, 100);
        MAX_TURRETS_PER_PLAYER = b.comment("Maximum number of turrets one player can own (0 = no limit).")
                .defineInRange("maxTurretsPerPlayer", 24, 0, 10_000);
        MAX_SCULK_PER_PLAYER = b.comment("Maximum number of sculk turrets one player can own (0 = no limit).")
                .defineInRange("maxSculkTurretsPerPlayer", 3, 0, 10_000);
        MAX_HELIORITE_PER_PLAYER = b.comment("Maximum number of heliorite turrets one player can own (0 = no limit).")
                .defineInRange("maxHelioriteTurretsPerPlayer", 3, 0, 10_000);
        PROTECT_TURRETS = b.comment("Only the owner and their team can open or break a turret.")
                .define("protectTurrets", true);
        OPS_BYPASS = b.comment("Operators (permission level 2+) can open and break any turret.")
                .define("opsBypassProtection", true);
        SOUND_VOLUME = b.comment("Volume of turret sounds (0 = silent).")
                .defineInRange("soundVolume", 1.0, 0.0, 2.0);
        b.pop();

        b.push("balance");
        BOSS_DAMAGE_MULTIPLIER = b.comment("Damage multiplier against bosses (entity tag forge:bosses or sentinelles:bosses,",
                        "or any mob with at least bossHealthThreshold max health). Keeps boss fights for players.")
                .defineInRange("bossDamageMultiplier", 0.3, 0.0, 10.0);
        BOSS_HEALTH_THRESHOLD = b.comment("Mobs with this much max health or more count as bosses (0 = only tagged bosses).")
                .defineInRange("bossHealthThreshold", 150.0, 0.0, 100_000.0);
        KILLS_DROP_XP = b.comment("Turret kills count as player kills: the mob drops its XP, its equipment and its",
                        "player-only loot, exactly as if a player had killed it. The kill is credited to the owner when online,",
                        "otherwise to a fake player. Set false to make turrets drop no XP.")
                .define("turretKillsDropXpAndEquipment", true);
        FUEL_MULTIPLIER = b.comment("Multiplier of the fuel burnt in combat by the crossbow, gatling, mortar and flak",
                        "(0 = they need no fuel). Each turret's base rate is its fuelPerTick below; coal = 1600.")
                .defineInRange("fuelMultiplier", 1.0, 0.0, 100.0);
        KILLS_DROP_LOOT = b.comment("When false, mobs killed by turrets drop nothing at all.")
                .define("turretKillsDropLoot", true);
        GATLING_HEAT_PER_SHOT = b.comment("Heat added by each gatling / flak shot. Heat cools by 1 per tick;",
                        "at 100 the turret overheats and stops until it is back to 30.")
                .defineInRange("heatPerShot", 5, 0, 100);
        b.pop();

        b.comment("Per-turret values. damage: hearts x2 (support: healing). range: blocks. cooldown: ticks between shots.",
                "cost: items per shot (arrows, bullets, shells), arcane charges per shot, or FE per shot.");
        b.push("turrets");
        for (TurretType type : TurretType.values()) {
            b.push(type.configKey());
            ForgeConfigSpec.BooleanValue enabled = b.comment("Can this turret be placed and used? (false: it refuses to be placed and existing ones stop.)").define("enabled", true);
            ForgeConfigSpec.DoubleValue damage = b.defineInRange("damage", type.defaultDamage(), 0.0, 1000.0);
            ForgeConfigSpec.IntValue range = b.defineInRange("range", type.defaultRange(), 2, 64);
            ForgeConfigSpec.IntValue cooldown = b.defineInRange("cooldownTicks", type.defaultCooldown(), 1, 1200);
            int maxCost = type.usesEnergy() ? type.energyCapacity() : 64;
            ForgeConfigSpec.IntValue cost = b.defineInRange("cost", type.defaultCost(), 0, maxCost);
            ForgeConfigSpec.IntValue fuel = type.needsFuel()
                    ? b.comment("Burn time used per tick while in combat (coal = 1600, plank = 300).")
                    .defineInRange("fuelPerTick", type.defaultFuelPerTick(), 0, 1000)
                    : null;
            ForgeConfigSpec.IntValue power = type.needsPower() && !type.usesEnergy()
                    ? b.comment("FE used per shot, on top of the ammunition.")
                    .defineInRange("energyPerShot", type.defaultEnergyPerShot(), 0, type.energyCapacity())
                    : null;
            TYPES.put(type, new TypeValues(enabled, damage, range, cooldown, cost, fuel, power));
            b.pop();
        }
        b.pop();

        SPEC = b.build();
    }

    private SConfig() {
    }

    /** Reads a value, or the fallback when the config is not loaded (main menu, tooltips before joining). */
    public static <T> T get(Supplier<T> value, T fallback) {
        if (!SPEC.isLoaded()) {
            return fallback;
        }
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled(TurretType type) {
        return get(() -> TYPES.get(type).enabled().get(), true);
    }

    public static double damage(TurretType type) {
        return get(() -> TYPES.get(type).damage().get(), type.defaultDamage());
    }

    public static int range(TurretType type) {
        return get(() -> TYPES.get(type).range().get(), type.defaultRange());
    }

    public static int cooldown(TurretType type) {
        return get(() -> TYPES.get(type).cooldown().get(), type.defaultCooldown());
    }

    public static int cost(TurretType type) {
        return get(() -> TYPES.get(type).cost().get(), type.defaultCost());
    }

    public static boolean allowPlayerTargeting() {
        return get(ALLOW_PLAYER_TARGETING::get, true);
    }

    public static int scanInterval() {
        return get(SCAN_INTERVAL::get, 10);
    }

    public static int maxTurrets() {
        return get(MAX_TURRETS_PER_PLAYER::get, 24);
    }

    public static int maxSculk() {
        return get(MAX_SCULK_PER_PLAYER::get, 3);
    }

    public static int maxHeliorite() {
        return get(MAX_HELIORITE_PER_PLAYER::get, 3);
    }

    public static boolean protect() {
        return get(PROTECT_TURRETS::get, true);
    }

    public static boolean opsBypass() {
        return get(OPS_BYPASS::get, true);
    }

    public static float volume() {
        return get(() -> SOUND_VOLUME.get().floatValue(), 1.0F);
    }

    public static double bossMultiplier() {
        return get(BOSS_DAMAGE_MULTIPLIER::get, 0.3);
    }

    public static double bossThreshold() {
        return get(BOSS_HEALTH_THRESHOLD::get, 150.0);
    }

    public static boolean killsDropXp() {
        return get(KILLS_DROP_XP::get, true);
    }

    /** FE per shot: the cost of energy turrets, the energyPerShot of powered item turrets, else 0. */
    public static int energyPerShot(TurretType type) {
        if (type.usesEnergy()) {
            return cost(type);
        }
        if (!type.needsPower()) {
            return 0;
        }
        return get(() -> TYPES.get(type).energyPerShot().get(), type.defaultEnergyPerShot());
    }

    /** Burn time used per tick of combat, 0 when the turret needs no fuel. */
    public static int fuelPerTick(TurretType type) {
        if (!type.needsFuel()) {
            return 0;
        }
        double multiplier = get(FUEL_MULTIPLIER::get, 1.0);
        int base = get(() -> TYPES.get(type).fuelPerTick().get(), type.defaultFuelPerTick());
        return (int) Math.ceil(base * multiplier);
    }

    public static boolean killsDropLoot() {
        return get(KILLS_DROP_LOOT::get, true);
    }

    public static int heatPerShot() {
        return get(GATLING_HEAT_PER_SHOT::get, 5);
    }
}
