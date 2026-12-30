"""
Generates the data files of Sentinelles: recipes, block loot tables, tags, damage types.

    python tools/make_data.py

Recipes that use items of other mods (Create, Mekanism, Ars Nouveau, Iron's Spells, Deeper and Darker) carry a
forge:item_exists condition for each of those items, and a vanilla fallback recipe is active only when they are
missing. A wrong or missing id therefore never breaks a recipe: the fallback simply takes over.
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
MOD = "sentinelles"
TYPES = ["crossbow", "gatling", "mortar", "flak", "aquatic", "tesla", "flamethrower", "frost", "support", "sculk"]
# made of Behemoth Moon's materials: no recipe without it, and not asked by the old "all turrets" advancements
BEHEMOON = ["heliorite", "ballista"]


def write(data, *path):
    out = os.path.join(DATA, *path)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def ing(value):
    return {"tag": value[1:]} if value.startswith("#") else {"item": value}


def mod_items(key):
    return sorted({v for v in key.values() if ":" in v and not v.startswith("#") and not v.startswith("minecraft:")
                   and not v.startswith(MOD + ":")})


def exists(items):
    return [{"type": "forge:item_exists", "item": i} for i in items]


def not_all_exist(items):
    """True when at least one of the items is missing (the modded recipe is off)."""
    if len(items) == 1:
        return [{"type": "forge:not", "value": {"type": "forge:item_exists", "item": items[0]}}]
    return [{"type": "forge:not", "value": {"type": "forge:and", "values": exists(items)}}]


def shaped(name, pattern, key, result, count=1, conditions=None):
    data = {}
    if conditions:
        data["conditions"] = conditions
    data.update({
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": pattern,
        "key": {k: ing(v) for k, v in key.items()},
        "result": {"item": result, "count": count},
    })
    write(data, MOD, "recipes", name + ".json")


def shapeless(name, ingredients, result, count=1, conditions=None):
    data = {}
    if conditions:
        data["conditions"] = conditions
    data.update({
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [ing(i) for i in ingredients],
        "result": {"item": result, "count": count},
    })
    write(data, MOD, "recipes", name + ".json")


def modded_with_fallback(name, pattern, key_mod, key_vanilla, result):
    """One recipe with the mods' items, one vanilla recipe used only when they are not all present."""
    needed = mod_items(key_mod)
    shaped(name, pattern, key_mod, result, conditions=exists(needed))
    shaped(name + "_vanilla", pattern, key_vanilla, result, conditions=not_all_exist(needed))


def recipes():
    frame = f"{MOD}:turret_frame"

    # ---------------- components and ammunition
    shaped("turret_frame", ["IRI", "RCR", "SSS"],
           {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "C": "minecraft:copper_ingot",
            "S": "minecraft:smooth_stone"}, frame)
    shapeless("bullets", ["minecraft:iron_ingot", "minecraft:gunpowder"], f"{MOD}:bullets", 16)
    shapeless("bullets_from_copper", ["minecraft:copper_ingot", "minecraft:gunpowder"], f"{MOD}:bullets", 12)
    shapeless("bullets_from_brass", ["create:brass_ingot", "minecraft:gunpowder"], f"{MOD}:bullets", 20,
              conditions=exists(["create:brass_ingot"]))
    shaped("mortar_shell", ["IGI", "GTG", "IGI"],
           {"I": "minecraft:iron_ingot", "G": "minecraft:gunpowder", "T": "minecraft:tnt"}, f"{MOD}:mortar_shell", 8)
    shapeless("harpoon", ["minecraft:iron_ingot", "minecraft:prismarine_shard", "minecraft:string"], f"{MOD}:harpoon", 8)
    shaped("blank_module", ["NRN", "RQR", "NRN"],
           {"N": "minecraft:gold_nugget", "R": "minecraft:redstone", "Q": "minecraft:quartz"}, f"{MOD}:blank_module", 2)
    blank = f"{MOD}:blank_module"
    shapeless("range_module", [blank, "minecraft:ender_pearl", "minecraft:amethyst_shard"], f"{MOD}:range_module")
    shapeless("speed_module", [blank, "minecraft:sugar", "minecraft:glowstone_dust", "minecraft:redstone"],
              f"{MOD}:speed_module")
    shapeless("damage_module", [blank, "minecraft:blaze_powder", "minecraft:diamond"], f"{MOD}:damage_module")
    shapeless("efficiency_module", [blank, "minecraft:emerald", "minecraft:lapis_lazuli"], f"{MOD}:efficiency_module")

    # ---------------- job site of the Sentinel Armorer
    shaped("engineer_workbench", ["IRI", "CTC", "P P"],
           {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "C": "minecraft:copper_ingot",
            "T": "minecraft:crafting_table", "P": "#minecraft:planks"}, f"{MOD}:engineer_workbench")

    # ---------------- early game
    shaped("crossbow_turret", ["PCP", "IFI", "SDS"],
           {"P": "#minecraft:planks", "C": "minecraft:crossbow", "I": "minecraft:iron_ingot", "F": frame,
            "S": "minecraft:cobblestone", "D": "minecraft:dispenser"}, f"{MOD}:crossbow_turret")

    # ---------------- Create branch
    modded_with_fallback("gatling_turret", ["BMB", "AFA", "ICI"],
                         {"B": "create:brass_ingot", "M": "create:precision_mechanism", "A": "create:andesite_alloy",
                          "F": frame, "I": "minecraft:iron_ingot", "C": "create:brass_casing"},
                         {"B": "minecraft:iron_ingot", "M": "minecraft:dispenser", "A": "minecraft:redstone",
                          "F": frame, "I": "minecraft:iron_ingot", "C": "minecraft:iron_block"},
                         f"{MOD}:gatling_turret")
    modded_with_fallback("mortar_turret", ["ACA", "GFG", "BBB"],
                         {"A": "create:andesite_alloy", "C": "minecraft:cauldron", "G": "create:cogwheel",
                          "F": frame, "B": "create:andesite_casing"},
                         {"A": "minecraft:iron_ingot", "C": "minecraft:cauldron", "G": "minecraft:piston",
                          "F": frame, "B": "minecraft:smooth_stone"},
                         f"{MOD}:mortar_turret")
    modded_with_fallback("flak_turret", ["BSB", "MFM", "BCB"],
                         {"B": "create:brass_ingot", "S": "minecraft:spyglass", "M": "create:precision_mechanism",
                          "F": frame, "C": "create:brass_casing"},
                         {"B": "minecraft:iron_ingot", "S": "minecraft:spyglass", "M": "minecraft:dispenser",
                          "F": frame, "C": "minecraft:iron_block"},
                         f"{MOD}:flak_turret")

    # ---------------- aquatic: Create mechanism, or a nautilus shell in vanilla
    modded_with_fallback("aquatic_turret", ["PMP", "SFS", "PCP"],
                         {"P": "minecraft:prismarine_bricks", "M": "create:precision_mechanism",
                          "S": "minecraft:prismarine_shard", "F": frame, "C": "create:copper_casing"},
                         {"P": "minecraft:prismarine_bricks", "M": "minecraft:nautilus_shell",
                          "S": "minecraft:prismarine_shard", "F": frame, "C": "minecraft:dispenser"},
                         f"{MOD}:aquatic_turret")

    # ---------------- Mekanism branch
    modded_with_fallback("tesla_turret", ["ALA", "CFC", "SES"],
                         {"A": "mekanism:alloy_infused", "L": "minecraft:lightning_rod",
                          "C": "mekanism:basic_control_circuit", "F": frame, "S": "mekanism:ingot_steel",
                          "E": "mekanism:energy_tablet"},
                         {"A": "minecraft:copper_block", "L": "minecraft:lightning_rod", "C": "minecraft:redstone_block",
                          "F": frame, "S": "minecraft:iron_ingot", "E": "minecraft:diamond"},
                         f"{MOD}:tesla_turret")

    # ---------------- flamethrower: Mekanism parts, or blaze rods and magma in vanilla
    modded_with_fallback("flamethrower_turret", ["TBT", "CFC", "SNS"],
                         {"T": "mekanism:alloy_infused", "B": "minecraft:blaze_rod",
                          "C": "mekanism:basic_control_circuit", "F": frame, "S": "mekanism:ingot_steel",
                          "N": "minecraft:fire_charge"},
                         {"T": "minecraft:magma_block", "B": "minecraft:blaze_rod",
                          "C": "minecraft:redstone_block", "F": frame, "S": "minecraft:iron_ingot",
                          "N": "minecraft:fire_charge"},
                         f"{MOD}:flamethrower_turret")

    # ---------------- magic branch: Ars Nouveau and Iron's Spells recipes can both be active
    ars_gem = "ars_nouveau:source_gem_block"
    irons = "irons_spellbooks:arcane_essence"
    no_magic = [{"type": "forge:not", "value": {"type": "forge:item_exists", "item": ars_gem}},
                {"type": "forge:not", "value": {"type": "forge:item_exists", "item": irons}}]

    frost_pattern = ["BAB", "SFS", "BAB"]
    frost_key = {"B": "minecraft:blue_ice", "A": "minecraft:amethyst_shard", "F": frame}
    shaped("frost_turret_ars", frost_pattern, {**frost_key, "S": ars_gem}, f"{MOD}:frost_turret", conditions=exists([ars_gem]))
    shaped("frost_turret_irons", frost_pattern, {**frost_key, "S": irons}, f"{MOD}:frost_turret", conditions=exists([irons]))
    shaped("frost_turret_vanilla", frost_pattern, {**frost_key, "S": "minecraft:lapis_block"}, f"{MOD}:frost_turret",
           conditions=no_magic)

    support_pattern = ["GOG", "MFM", "GBG"]
    support_key = {"G": "minecraft:gold_ingot", "M": "minecraft:glistering_melon_slice", "F": frame,
                   "B": "minecraft:brewing_stand"}
    shaped("support_turret_ars", support_pattern, {**support_key, "O": ars_gem}, f"{MOD}:support_turret",
           conditions=exists([ars_gem]))
    shaped("support_turret_irons", support_pattern, {**support_key, "O": irons}, f"{MOD}:support_turret",
           conditions=exists([irons]))
    shaped("support_turret_vanilla", support_pattern, {**support_key, "O": "minecraft:golden_apple"},
           f"{MOD}:support_turret", conditions=no_magic)

    # ---------------- endgame: Deeper and Darker, or the Wither's star without it
    modded_with_fallback("sculk_turret", ["CSC", "EFE", "NHN"],
                         {"C": "deeperdarker:warden_carapace", "S": "minecraft:sculk_shrieker",
                          "E": "minecraft:echo_shard", "F": frame, "N": "minecraft:netherite_ingot",
                          "H": "deeperdarker:heart_of_the_deep"},
                         {"C": "minecraft:sculk_catalyst", "S": "minecraft:sculk_shrieker",
                          "E": "minecraft:echo_shard", "F": frame, "N": "minecraft:netherite_ingot",
                          "H": "minecraft:nether_star"},
                         f"{MOD}:sculk_turret")


    # ---------------- Behemoth Moon: the Legion's own ballista set on a frame; the sun over a sculk turret. No fallback: they
    # are made of Behemoon, the last dimension of all, and of what its creatures leave (basalt and heart of the Lava Golem)
    bm = "behemothmoon:"
    key = {"S": bm + "sanguinite_ingot", "R": "minecraft:redstone_block", "B": bm + "legion_baliste", "F": frame, "V": bm + "fragment_de_basalte"}
    shaped("ballista_turret", ["SRS", "SBS", "VFV"], key, f"{MOD}:ballista_turret", conditions=exists(mod_items(key)))
    key = {"G": bm + "selenite_gem", "H": bm + "heliorite", "T": f"{MOD}:sculk_turret", "B": bm + "sanguinite_block", "C": bm + "coeur_de_lava_golem"}
    shaped("heliorite_turret", ["GHG", "HTH", "BCB"], key, f"{MOD}:heliorite_turret", conditions=exists(mod_items(key)))
    bolt = [bm + "sanguinite_ingot", bm + "charred_planks", "minecraft:string"]
    shapeless("ballista_bolt", bolt, f"{MOD}:ballista_bolt", 12, conditions=exists(bolt[:2]))


def loot_tables():
    for name in [f"{t}_turret" for t in TYPES + BEHEMOON] + ["engineer_workbench"]:
        write({
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        }, MOD, "loot_tables", "blocks", name + ".json")


def optional(*ids):
    return [{"id": i, "required": False} for i in ids]


def tags():
    turrets = [f"{MOD}:{t}_turret" for t in TYPES + BEHEMOON] + [f"{MOD}:engineer_workbench"]
    write({"replace": False, "values": turrets}, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")

    write({"replace": False, "values": ["minecraft:lapis_lazuli", "minecraft:amethyst_shard"]
           + optional("ars_nouveau:source_gem", "irons_spellbooks:arcane_essence")},
          MOD, "tags", "items", "arcane_fuel.json")
    write({"replace": False, "values": ["minecraft:lapis_block"]}, MOD, "tags", "items", "arcane_fuel_rich.json")

    # (nothing hurts the vengeance spirits of EvilCraft but its own weapons)
    write({"replace": False, "values": ["minecraft:armor_stand"] + optional("evilcraft:vengeance_spirit")}, MOD, "tags", "entity_types", "ignored.json")
    write({"replace": False, "values": ["minecraft:wither", "minecraft:ender_dragon", "minecraft:elder_guardian",
                                        "minecraft:warden"]
           + optional("cataclysm:ender_guardian", "cataclysm:netherite_monstrosity", "cataclysm:ignis",
                      "cataclysm:the_harbinger", "cataclysm:the_leviathan", "cataclysm:ancient_remnant",
                      "cataclysm:maledictus", "cataclysm:scylla")},
          MOD, "tags", "entity_types", "bosses.json")
    # large but common there: the two turrets made of Behemoon's materials strike them at full strength
    write({"replace": False, "values": optional("#behemothmoon:scarlet_natives", *("behemothmoon:" + i for i in (
        "drake_de_vesh", "spectre_infernal", "behemoth_ravager", "behemoth_ravager_minion", "behemoth_stalker", "behemoth_burrower",
        "behemoth_deep_burrower", "behemoth_burrower_fragment", "sautefaille_du_croissant", "kraken_des_profondeurs")))},
          MOD, "tags", "entity_types", "full_damage.json")
    write({"replace": False, "values": ["minecraft:phantom", "minecraft:ghast", "minecraft:vex", "minecraft:blaze"]},
          MOD, "tags", "entity_types", "flying.json")

    # the sonic turret ignores armor and protection enchantments, like the Warden
    write({"replace": False, "values": [f"{MOD}:turret_sonic"]}, "minecraft", "tags", "damage_type", "bypasses_armor.json")
    write({"replace": False, "values": [f"{MOD}:turret_sonic"]}, "minecraft", "tags", "damage_type",
          "bypasses_enchantments.json")
    # villagers only apply for job sites listed here: without it nobody would become a Sentinel Armorer
    write({"replace": False, "values": [f"{MOD}:engineer_workbench"]}, "minecraft", "tags", "point_of_interest_type",
          "acquirable_job_site.json")
    write({"replace": False, "values": [f"{MOD}:turret", f"{MOD}:turret_sonic", f"{MOD}:turret_fire", f"{MOD}:turret_solar"]}, MOD, "tags",
          "damage_type", "is_turret.json")
    # fire damage: fire-immune mobs and Fire Resistance ignore it
    write({"replace": False, "values": [f"{MOD}:turret_fire"]}, "minecraft", "tags", "damage_type", "is_fire.json")
    write({"replace": False, "values": [f"{MOD}:turret_fire"]}, MOD, "tags", "damage_type", "is_flame.json")
    write({"replace": False, "values": [f"{MOD}:turret_sonic"]}, MOD, "tags", "damage_type", "is_sonic.json")
    write({"replace": False, "values": [f"{MOD}:turret_solar"]}, MOD, "tags", "damage_type", "is_solar.json")


def damage_types():
    write({"exhaustion": 0.0, "message_id": f"{MOD}.turret", "scaling": "never"}, MOD, "damage_type", "turret.json")
    write({"exhaustion": 0.0, "message_id": f"{MOD}.turret_sonic", "scaling": "never"}, MOD, "damage_type",
          "turret_sonic.json")
    write({"exhaustion": 0.0, "message_id": f"{MOD}.turret_solar", "scaling": "never"}, MOD, "damage_type", "turret_solar.json")
    write({"exhaustion": 0.0, "message_id": f"{MOD}.turret_fire", "scaling": "never", "effects": "burning"}, MOD,
          "damage_type", "turret_fire.json")


# =========================================================================== advancements

TURRET_KILL = {"tags": [{"id": f"{MOD}:is_turret", "expected": True}]}
ARROW_KILL = {"direct_entity": {"nbt": "{ForgeData:{sentinelles_turret:1b}}"}}


def has(*items):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(items)}]}}


def turret_kills(entity=None, blow=None):
    """Criteria for 'killed by one of my turrets' (owner online gets the kill credit)."""
    out = {}
    for name, b in (("turret", blow or TURRET_KILL), ("arrow", ARROW_KILL)):
        if blow is not None and name == "arrow":
            continue
        cond = {"killing_blow": b}
        if entity:
            cond["entity"] = entity
        out[name] = {"trigger": "minecraft:player_killed_entity", "conditions": cond}
    return out


def advancement(name, parent, icon, criteria, frame="task", requirements=None, hidden=False, background=None, mod=None):
    display = {
        "icon": {"item": icon},
        "title": {"translate": f"advancements.{MOD}.{name}.title"},
        "description": {"translate": f"advancements.{MOD}.{name}.description"},
        "frame": frame,
        "show_toast": True,
        "announce_to_chat": True,
        "hidden": hidden,
    }
    if background:
        display["background"] = background
    data = {}
    if mod:
        data["conditions"] = [{"type": "forge:mod_loaded", "modid": mod}]
    if parent:
        data["parent"] = f"{MOD}:{parent}"
    data["display"] = display
    data["criteria"] = criteria
    data["requirements"] = requirements or [list(criteria.keys())]
    write(data, MOD, "advancements", name + ".json")


def advancements():
    t = lambda n: f"{MOD}:{n}_turret"
    advancement("root", None, f"{MOD}:turret_frame", {"frame": has(f"{MOD}:turret_frame")},
                background=f"{MOD}:textures/block/gun_metal.png")
    # early game and first kills
    advancement("crossbow_turret", "root", t("crossbow"), {"has": has(t("crossbow"))})
    advancement("first_blood", "crossbow_turret", "minecraft:bone", turret_kills())
    advancement("defuse", "first_blood", "minecraft:creeper_head", turret_kills({"type": "minecraft:creeper"}))
    advancement("raid_defense", "first_blood", "minecraft:crossbow",
                turret_kills({"type": "#minecraft:raiders"}), frame="goal")
    advancement("giant_hunter", "first_blood", "minecraft:nether_star",
                turret_kills({"type": "#forge:bosses"}), frame="challenge")
    # Create branch
    advancement("bullets", "root", f"{MOD}:bullets", {"has": has(f"{MOD}:bullets")})
    advancement("gatling_turret", "bullets", t("gatling"), {"has": has(t("gatling"))})
    advancement("flak_turret", "bullets", t("flak"), {"has": has(t("flak"))})
    advancement("clear_skies", "flak_turret", "minecraft:phantom_membrane",
                turret_kills({"type": "minecraft:phantom"}), frame="goal")
    advancement("mortar_shell", "bullets", f"{MOD}:mortar_shell", {"has": has(f"{MOD}:mortar_shell")})
    advancement("mortar_turret", "mortar_shell", t("mortar"), {"has": has(t("mortar"))})
    # aquatic
    advancement("harpoon", "root", f"{MOD}:harpoon", {"has": has(f"{MOD}:harpoon")})
    advancement("aquatic_turret", "harpoon", t("aquatic"), {"has": has(t("aquatic"))})
    advancement("deep_hunt", "aquatic_turret", "minecraft:trident",
                turret_kills({"type": "minecraft:drowned"}), frame="goal")
    # energy and magic
    advancement("tesla_turret", "root", t("tesla"), {"has": has(t("tesla"))})
    advancement("frost_turret", "root", t("frost"), {"has": has(t("frost"))})
    advancement("flamethrower_turret", "tesla_turret", t("flamethrower"), {"has": has(t("flamethrower"))})
    advancement("barbecue", "flamethrower_turret", "minecraft:cooked_porkchop",
                turret_kills(blow={"tags": [{"id": f"{MOD}:is_flame", "expected": True}]}), frame="goal")
    advancement("support_turret", "root", t("support"), {"has": has(t("support"))})
    # modules
    advancement("blank_module", "root", f"{MOD}:blank_module", {"has": has(f"{MOD}:blank_module")})
    modules = {m: has(f"{MOD}:{m}_module") for m in ("range", "speed", "damage", "efficiency")}
    advancement("all_modules", "blank_module", f"{MOD}:speed_module", modules, frame="goal",
                requirements=[[m] for m in modules])
    # endgame
    advancement("sculk_turret", "tesla_turret", t("sculk"), {"has": has(t("sculk"))}, frame="challenge")
    advancement("total_silence", "sculk_turret", "minecraft:echo_shard",
                turret_kills(blow={"tags": [{"id": f"{MOD}:is_sonic", "expected": True}]}), frame="goal")
    # Behemoth Moon
    bm = "behemothmoon"
    advancement("ballista_bolt", "root", f"{MOD}:ballista_bolt", {"has": has(f"{MOD}:ballista_bolt")}, mod=bm)
    advancement("ballista_turret", "ballista_bolt", t("ballista"), {"has": has(t("ballista"))}, frame="goal", mod=bm)
    advancement("own_medicine", "ballista_turret", "behemothmoon:legion_banniere_korvath",
                {"bolt": {"trigger": "minecraft:player_killed_entity", "conditions": {
                    "entity": {"type": "#behemothmoon:scarlet_natives"},
                    "killing_blow": {"direct_entity": {"type": f"{MOD}:ballista_bolt"}}}}}, frame="goal", mod=bm)
    advancement("heliorite_turret", "sculk_turret", t("heliorite"), {"has": has(t("heliorite"))}, frame="challenge", mod=bm)
    advancement("high_noon", "heliorite_turret", "behemothmoon:heliorite",
                turret_kills(blow={"tags": [{"id": f"{MOD}:is_solar", "expected": True}]}), frame="goal", mod=bm)
    # the Sentinel Armorer
    armorer = "{VillagerData:{profession:\"sentinelles:sentinel_armorer\"}}"
    advancement("engineer_workbench", "root", f"{MOD}:engineer_workbench", {"has": has(f"{MOD}:engineer_workbench")})
    advancement("arms_dealer", "engineer_workbench", "minecraft:emerald",
                {"trade": {"trigger": "minecraft:villager_trade", "conditions": {"villager": {"nbt": armorer}}}})
    advancement("prestige_purchase", "arms_dealer", t("tesla"),
                {"trade": {"trigger": "minecraft:villager_trade", "conditions": {
                    "villager": {"nbt": armorer}, "item": {"items": [t(ty) for ty in TYPES]}}}}, frame="goal")
    arsenal = {ty: has(t(ty)) for ty in TYPES}
    advancement("arsenal", "root", t("gatling"), arsenal, frame="challenge", requirements=[[k] for k in arsenal])


if __name__ == "__main__":
    advancements()
    recipes()
    loot_tables()
    tags()
    damage_types()
    print("data written to", DATA)
