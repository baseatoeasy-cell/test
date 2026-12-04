"""
Generates the mod's advancement tree (data/behemothmoon/advancements/*.json).

    python tools/make_advancements.py

Rarity -> frame: COMMON/RARE = task, EPIC = goal or challenge, LEGENDARY = challenge.
The chat announcement (with the rarity) and the sounds are done in AdvancementEvents.java,
so "announce_to_chat" is false here. Titles/descriptions are lang keys
advancements.behemothmoon.<name>.title / .description (en_us + fr_fr).
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "behemothmoon", "advancements")
HIDDEN = {"kharzuul_first_victory"}
XP = {"common": 0, "rare": 20, "epic": 100, "legendary": 300}


def has(*items):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(items)}]}}


def event(name):
    return {"trigger": "behemothmoon:event", "conditions": {"event": name}}


def book(enchantment):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{
        "items": ["minecraft:enchanted_book"],
        "stored_enchantments": [{"enchantment": "behemothmoon:" + enchantment}]}]}}


# name: (parent, icon, frame, rarity, criteria, requirements = "any" | "all")
TREE = {
    "lunar_almanac": ("root", "behemothmoon:lunar_almanac", "task", "common",
                      {"almanac": has("behemothmoon:lunar_almanac")}, "any"),
    "lunar_hourglass": ("lunar_almanac", "behemothmoon:lunar_hourglass", "task", "common",
                        {"hourglass": has("behemothmoon:lunar_hourglass")}, "any"),
    "seal_used": ("lunar_almanac", "behemothmoon:seal_blood_moon", "task", "rare",
                  {"seal": event("seal_used")}, "any"),
    "seal_behemoth": ("seal_used", "behemothmoon:seal_behemoth_moon", "challenge", "legendary",
                      {"seal": event("seal_behemoth")}, "any"),

    "behemoth_moon_seen": ("root", "behemothmoon:seal_behemoth_moon", "task", "rare",
                           {"seen": event("behemoth_moon_seen")}, "any"),
    "survived_behemoth_moon": ("behemoth_moon_seen", "minecraft:totem_of_undying", "goal", "epic",
                               {"dawn": event("survived_behemoth_moon")}, "any"),
    "happy_merchant": ("survived_behemoth_moon", "minecraft:emerald", "task", "rare",
                       {"trade": {"trigger": "minecraft:villager_trade", "conditions": {
                           "villager": {"nbt": "{ForgeData:{behemothmoon_merchant:1b}}"}}}}, "any"),

    "moon_merchant": ("survived_behemoth_moon", "minecraft:amethyst_cluster", "task", "rare",
                      {"talk": event("moon_merchant")}, "any"),
    "chosen_book": ("moon_merchant", "minecraft:enchanted_book", "goal", "epic",
                    {"book": event("chosen_book")}, "any"),
    "well_fought": ("moon_merchant", "minecraft:nether_star", "challenge", "legendary",
                    {"gift": event("well_fought")}, "any"),
    "mended_by_moon": ("survived_behemoth_moon", "behemothmoon:behemoth_chestplate", "goal", "epic",
                       {"mended": event("mended_by_moon")}, "any"),

    "first_behemoth_kill": ("behemoth_moon_seen", "minecraft:netherite_sword", "task", "rare",
                            {"kill": event("behemoth_kill")}, "any"),
    "behemoth_hunter": ("first_behemoth_kill", "minecraft:wither_skeleton_skull", "goal", "epic",
                        {"kills": event("behemoth_kill_25")}, "any"),
    "behemoth_bane": ("behemoth_hunter", "minecraft:dragon_head", "challenge", "legendary",
                      {"kills": event("behemoth_kill_100")}, "any"),

    "unearthed": ("first_behemoth_kill", "behemothmoon:behemoth_burrower_spawn_egg", "task", "rare",
                  {"kill": event("unearthed")}, "any"),
    "abyss_slayer": ("unearthed", "behemothmoon:behemoth_deep_burrower_spawn_egg", "goal", "epic",
                     {"kill": event("abyss_slayer")}, "any"),
    "nowhere_to_hide": ("first_behemoth_kill", "minecraft:lantern", "goal", "epic",
                        {"cave": event("nowhere_to_hide")}, "any"),
    "behemoth_shard": ("first_behemoth_kill", "behemothmoon:behemoth_shard", "task", "common",
                       {"shard": has("behemothmoon:behemoth_shard")}, "any"),
    "behemoth_ingot": ("behemoth_shard", "behemothmoon:behemoth_ingot", "task", "rare",
                       {"ingot": has("behemothmoon:behemoth_ingot")}, "any"),
    "behemoth_sword": ("behemoth_ingot", "behemothmoon:behemoth_sword", "goal", "epic",
                       {"sword": has("behemothmoon:behemoth_sword")}, "any"),
    "behemoth_warhammer": ("behemoth_ingot", "behemothmoon:behemoth_warhammer", "goal", "epic",
                           {"hammer": has("behemothmoon:behemoth_warhammer")}, "any"),
    "earthshaker": ("behemoth_warhammer", "minecraft:tnt", "goal", "epic",
                    {"shockwave": event("earthshaker")}, "any"),
    "full_behemoth_armor": ("behemoth_ingot", "behemothmoon:behemoth_chestplate", "challenge", "epic",
                            {"armor": event("full_behemoth_armor")}, "any"),
    "meteor_beacon": ("behemoth_ingot", "behemothmoon:meteor_beacon", "goal", "epic",
                      {"beacon": event("meteor_beacon_active")}, "any"),
    "meteor_beacon_full": ("meteor_beacon", "behemothmoon:behemoth_block", "challenge", "legendary",
                           {"beacon": event("meteor_beacon_full")}, "any"),

    # v2.5: the Selenian Emissary
    "selenian_emissary": ("survived_behemoth_moon", "behemothmoon:selenite", "challenge", "legendary",
                          {"star": event("selenian_emissary")}, "any"),
    "chronicles": ("selenian_emissary", "behemothmoon:chronicles_of_behemoon", "goal", "epic",
                   {"book": event("chronicles")}, "any"),
    "selenian_altar": ("chronicles", "behemothmoon:selenian_altar", "challenge", "legendary",
                       {"altar": event("selenian_altar")}, "any"),
    # v2.8: the journey
    "behemoon": ("selenian_altar", "behemothmoon:lunar_stone", "challenge", "legendary",
                 {"light": event("behemoon")}, "any"),

    # v2.16.0: reserved for the first narrative victory over Khar'Zuul (granted by the future fight; read by Paliers
    # 1.5.0 for the Astral Hero tier). Hidden until earned.
    "kharzuul_first_victory": ("behemoon", "minecraft:nether_star", "challenge", "legendary",
                               {"victory": event("kharzuul_first_victory")}, "any"),

    "lunar_book": ("behemoth_shard", "minecraft:enchanted_book", "task", "rare",
                   {"colossus_slayer": book("colossus_slayer"), "starfall": book("starfall"),
                    "lunar_aegis": book("lunar_aegis")}, "any"),
    "starfall_kill": ("lunar_book", "minecraft:fire_charge", "goal", "epic",
                      {"star": event("starfall_kill")}, "any"),
    "all_lunar_books": ("lunar_book", "minecraft:enchanted_book", "challenge", "legendary",
                        {"colossus_slayer": book("colossus_slayer"), "starfall": book("starfall"),
                         "lunar_aegis": book("lunar_aegis")}, "all"),
}


def display(name, icon, frame, toast=True, background=None):
    d = {
        "icon": {"item": icon},
        "title": {"translate": f"advancements.behemothmoon.{name}.title"},
        "description": {"translate": f"advancements.behemothmoon.{name}.description"},
        "frame": frame,
        "show_toast": toast,
        "announce_to_chat": False,
        "hidden": False,
    }
    if background:
        d["background"] = background
    return d


def main():
    os.makedirs(OUT, exist_ok=True)
    for old in os.listdir(OUT):
        os.remove(os.path.join(OUT, old))
    root = {
        "display": display("root", "behemothmoon:seal_behemoth_moon", "task", toast=False,
                           background="behemothmoon:textures/block/behemoth_block.png"),
        "criteria": {
            "almanac": has("behemothmoon:lunar_almanac"),
            "shard": has("behemothmoon:behemoth_shard"),
            "seal": has("behemothmoon:blank_lunar_seal"),
            "seen": event("behemoth_moon_seen"),
        },
        "requirements": [["almanac", "shard", "seal", "seen"]],
    }
    files = {"root": root}
    for name, (parent, icon, frame, rarity, criteria, req) in TREE.items():
        adv = {
            "parent": "behemothmoon:" + parent,
            "display": display(name, icon, frame),
            **({"_hidden": True} if name in HIDDEN else {}),
            "criteria": criteria,
            "requirements": [list(criteria)] if req == "any" else [[c] for c in criteria],
        }
        if XP[rarity]:
            adv["rewards"] = {"experience": XP[rarity]}
        if adv.pop("_hidden", False):
            adv["display"]["hidden"] = True
        files[name] = adv
    for name, adv in files.items():
        with open(os.path.join(OUT, name + ".json"), "w") as f:
            json.dump(adv, f, indent=2)
    print(len(files), "advancements")


if __name__ == "__main__":
    main()
