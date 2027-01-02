"""Models, texts, recipes, loot tables, tags and advancements of the mod. Run: python3 tools/make_data.py (from the project root)"""
import json, os

R = "src/main/resources/"
A = R + "assets/behemoon_ironworks/"
D = R + "data/"
M = "behemoon_ironworks:"
BM = "behemothmoon:"
MC = "minecraft:"

TIERS = ["enderite", "lunar_silver", "sanguinite", "selenite", "heliorite"]
EN = dict(zip(TIERS, ["Enderite", "Lunar Silver", "Sanguinite", "Selenite", "Heliorite"]))
FR = dict(zip(TIERS, ["en Enderite", "en argent lunaire", "en sanguinite", "en sélénite", "en héliorite"]))
SPEED = dict(zip(TIERS, [20, 40, 80, 160, 320]))
SLOTS = dict(zip(TIERS, [144, 180, 216, 264, 324]))
UPGRADES = dict(zip(TIERS, [6, 7, 8, 9, 10]))


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


en, fr = {}, {}


def t(key, e, f):
    assert key not in en, key
    en[key], fr[key] = e, f


# ---- blocks and items
t("itemGroup.behemoon_ironworks", "Behemoon - Ironworks", "Behemoon - Fours et coffres")
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
for i, k in enumerate(TIERS):
    f, c = k + "_furnace", k + "_chest"
    t("block.behemoon_ironworks." + f, EN[k] + " Furnace", "Four " + FR[k])
    t("block.behemoon_ironworks." + c, EN[k] + " Chest", "Coffre " + FR[k])
    t("container.behemoon_ironworks." + f, EN[k] + " Furnace", "Four " + FR[k])
    t("item.behemoon_ironworks.%s_furnace_upgrade" % k, (EN[TIERS[i - 1]] if i else "Netherite") + " to " + EN[k] + " Furnace Upgrade", "Amélioration de four : " + FR[k][3:])
    t("item.behemoon_ironworks.%s_chest_upgrade" % k, (EN[TIERS[i - 1]] if i else "Diamond") + " to " + EN[k] + " Chest Upgrade", "Amélioration de coffre : " + FR[k][3:])
    # the furnace: off or lit, normal, smoker or blast furnace, and the two disguises of Iron Furnaces
    variants = {}
    for skin, model in ((0, M + "block/" + f), (1, "ironfurnaces:block/spooky_furnace"), (2, "ironfurnaces:block/xmas_furnace")):
        for lit in (False, True):
            for kind, end in ((0, ""), (1, "_smoke"), (2, "_blast")):
                for side, y in ROT.items():
                    v = {"model": model + ("_on" if lit else "") + end}
                    if y:
                        v["y"] = y
                    variants["facing=%s,jovial=%d,lit=%s,type=%d" % (side, skin, str(lit).lower(), kind)] = v
    w(A + "blockstates/%s.json" % f, {"variants": variants})
    b = M + "block/" + f + "_"
    for on in ("", "_on"):
        for end in ("", "_smoke", "_blast"):
            w(A + "models/block/%s%s%s.json" % (f, on, end), {"parent": "minecraft:block/orientable_with_bottom", "textures": {
                "top": b + ("top_smoke" if end == "_smoke" else "side"), "bottom": b + "side", "side": b + "side", "front": b + "front" + on + end}})
    w(A + "models/item/%s.json" % f, {"parent": M + "block/" + f})
    w(A + "blockstates/%s.json" % c, {"variants": {"": {"model": M + "block/" + c}}})
    w(A + "models/block/%s.json" % c, {"textures": {"particle": M + "block/" + c}})
    w(A + "models/item/%s.json" % c, {"parent": "minecraft:item/chest", "textures": {"particle": M + "block/" + c}})
    for n in ("furnace_upgrade", "chest_upgrade"):
        w(A + "models/item/%s_%s.json" % (k, n), {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/%s_%s" % (k, n)}})
    w(D + "behemoon_ironworks/loot_tables/blocks/%s.json" % f, {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + f, "functions": [
        {"function": "minecraft:copy_name", "source": "block_entity"},
        {"function": "minecraft:copy_nbt", "source": "block_entity", "ops": [{"source": s, "target": "BlockEntityTag." + s, "op": "replace"} for s in ("Augment", "Jovial", "Tag", "EnderLink")]}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
t("item.behemoon_ironworks.ender_link", "Ender Link", "Lien de l'Ender")
w(A + "models/item/ender_link.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/ender_link"}})

# ---- tags
FURNACES, CHESTS = [M + k + "_furnace" for k in TIERS], [M + k + "_chest" for k in TIERS]
for path, values in {
    "minecraft/tags/blocks/mineable/pickaxe": FURNACES + CHESTS,
    "minecraft/tags/blocks/wither_immune": CHESTS, "minecraft/tags/blocks/dragon_immune": CHESTS,
    "minecraft/tags/blocks/guarded_by_piglins": CHESTS,
    "forge/tags/blocks/chests": CHESTS, "forge/tags/items/chests": CHESTS,
    "forge/tags/items/furnaces": FURNACES, "behemoon_ironworks/tags/items/furnaces": FURNACES, "behemoon_ironworks/tags/items/chests": CHESTS,
    "behemoon_ironworks/tags/items/furnace_upgrades": [M + k + "_furnace_upgrade" for k in TIERS],
    "behemoon_ironworks/tags/items/chest_upgrades": [M + k + "_chest_upgrade" for k in TIERS],
    "behemoon_ironworks/tags/items/not_repaired": [],
}.items():
    w(D + path + ".json", {"replace": False, "values": values})


# ---- recipes
def loaded(mod):
    return {"type": "forge:mod_loaded", "modid": mod}


def missing(mod):
    return {"type": "forge:not", "value": loaded(mod)}


def shaped(name, pattern, key, result, conditions, kind="minecraft:crafting_shaped"):
    o = {"type": kind, "category": "misc", "pattern": pattern, "key": key, "result": {"item": result}}
    if conditions:
        o["conditions"] = conditions
    w(D + "behemoon_ironworks/recipes/%s.json" % name, o)


def item(i):
    return {"tag": i[1:]} if i[0] == "#" else {"item": i}


METAL = {"enderite": "enderite:enderite_ingot", "lunar_silver": BM + "lunar_silver_ingot", "sanguinite": BM + "sanguinite_ingot",
         "selenite": BM + "selenite_gem", "heliorite": BM + "heliorite"}
# what goes on the sides, and what goes below
FURNACE = {"enderite": (MC + "ender_eye", MC + "crying_obsidian"), "lunar_silver": (BM + "lunar_coal", BM + "lunar_silver_block"),
           "sanguinite": (BM + "legion_scale", BM + "sanguinite_block"), "selenite": (MC + "experience_bottle", BM + "selenite_block"),
           "heliorite": (BM + "verre_d_etoile", BM + "coeur_de_lava_golem")}
CHEST = {"enderite": (MC + "ender_eye", MC + "ender_chest"), "lunar_silver": (BM + "lunar_silver_nugget", MC + "lodestone"),
         "sanguinite": (BM + "legion_scale", BM + "sanguinite_block"), "selenite": (MC + "experience_bottle", BM + "selenite_block"),
         "heliorite": (BM + "verre_d_etoile", MC + "nether_star")}
PATTERN = ["N#N", "#X#", "NSN"]
KEEP = M + "keep_content"  # a full chest gives a full chest
for i, k in enumerate(TIERS):
    need = [loaded("enderite" if k == "enderite" else "behemothmoon")]
    for what, sides, first, core in (("furnace", FURNACE, "ironfurnaces:netherite_furnace", None), ("chest", CHEST, None, "#forge:glass")):
        key = {"N": item(METAL[k]), "#": item(sides[k][0]), "S": item(sides[k][1])}
        before = M + TIERS[i - 1] + "_" + what if i else None
        if i == 0 and what == "chest":  # any of the three that hold 108 stacks
            for wood in ("diamond", "crystal", "obsidian"):
                shaped("enderite_chest_from_" + wood, PATTERN, {**key, "X": item("ironchest:%s_chest" % wood)}, M + "enderite_chest", need)
        else:
            shaped("%s_%s" % (k, what), PATTERN, {**key, "X": item(before or first)}, M + "%s_%s" % (k, what), need + ([loaded("enderite")] if i == 1 else []),
                   KEEP if what == "chest" else "minecraft:crafting_shaped")
        if what == "chest" and i < 2:  # from the best chests of Sophisticated Storage, and what they hold is kept
            for wood in ("diamond", "netherite"):
                shaped("%s_chest_from_sophisticated_%s" % (k, wood), PATTERN, {**key, "X": item("sophisticatedstorage:%s_chest" % wood)}, M + k + "_chest",
                       need + ([missing("enderite")] if i == 1 else []), KEEP)
        if i == 1:  # without the Enderite mod, straight from the best of the other mod
            shaped("%s_%s_without_enderite" % (k, what), PATTERN, {**key, "X": item(first or "ironchest:diamond_chest")}, M + "%s_%s" % (k, what), need + [missing("enderite")])
        shaped("%s_%s_upgrade" % (k, what), PATTERN, {**key, "X": item(core or (METAL[TIERS[i - 1]] if i else MC + "netherite_ingot"))}, M + "%s_%s_upgrade" % (k, what),
               need + ([loaded("enderite")] if i == 1 else []))
shaped("ender_link", ["PC ", "C C", " CE"], {"P": item(MC + "ender_pearl"), "C": item(MC + "chain"), "E": item(MC + "ender_eye")}, M + "ender_link", [])

# ---- tooltips, messages, screen
t("tooltip.behemoon_ironworks.furnace.speed", "Cooks %s items per second", "Cuit %s objets par seconde")
t("tooltip.behemoon_ironworks.furnace.enderite", "Ender Link: its results go to a linked chest, anywhere", "Lien de l'Ender : ce qui est cuit part dans un coffre lié, n'importe où")
t("tooltip.behemoon_ironworks.furnace.lunar_silver", "No fuel at night under the sky, and never on Behemoon", "Sans carburant la nuit sous le ciel, et toujours sur Béhémoon")
t("tooltip.behemoon_ironworks.furnace.sanguinite", "Ores and raw ores give 50% more", "Les minerais (bruts ou en bloc) donnent 50 % de plus")
t("tooltip.behemoon_ironworks.furnace.selenite", "Experience x3, and furnaces within 8 blocks cook twice as fast", "Expérience ×3, et les fours à moins de 8 blocs cuisent deux fois plus vite")
t("tooltip.behemoon_ironworks.furnace.heliorite", "Never needs fuel, and ores and raw ores give double", "Jamais de carburant, et les minerais (bruts ou en bloc) donnent le double")
t("tooltip.behemoon_ironworks.chest.slots", "%s slots, %s upgrades", "%s emplacements, %s améliorations")
t("tooltip.behemoon_ironworks.chest.double", "Double chest: needs two blocks side by side", "Coffre double : il lui faut deux blocs côte à côte")
t("tooltip.behemoon_ironworks.chest.enderite", "Keeps its content when broken; no explosion, lava or void destroys it", "Garde son contenu quand on le casse ; ni explosion, ni lave, ni vide ne le détruit")
t("tooltip.behemoon_ironworks.chest.lunar_silver", "Magnet: takes in the items dropped within 8 blocks", "Aimant : ramasse les objets tombés à moins de 8 blocs")
t("tooltip.behemoon_ironworks.chest.sanguinite", "Refill: keeps your hotbar stacks full within 16 blocks", "Réserve : garde pleines les piles de ta barre à moins de 16 blocs")
t("tooltip.behemoon_ironworks.chest.selenite", "Repairs the tools, weapons and armors it holds", "Répare les outils, armes et armures rangés dedans")
t("tooltip.behemoon_ironworks.chest.heliorite", "Opens from anywhere with an Ender Link, its chunk always loaded", "S'ouvre de n'importe où avec un Lien de l'Ender, son chunk toujours chargé")
t("tooltip.behemoon_ironworks.linked", "Linked to: %s", "Lié à : %s")
t("tooltip.behemoon_ironworks.upgrade", "Right-click a placed %s: it keeps everything inside", "Clic droit sur un %s posé : tout ce qu'il contient est gardé")
t("tooltip.behemoon_ironworks.chest_upgrade.enderite", "Right-click a placed Diamond, Crystal or Obsidian Chest (Iron Chests), or a Diamond or Netherite Chest (Sophisticated Storage): it keeps everything inside",
  "Clic droit sur un coffre posé en diamant, en cristal ou en obsidienne (Iron Chests), ou en diamant ou en Netherite (Sophisticated Storage) : tout ce qu'il contient est gardé")
t("tooltip.behemoon_ironworks.chest_upgrade.double", "A double chest takes two of them", "Il en faut deux pour un coffre double")
t("tooltip.behemoon_ironworks.link.1", "1. Right-click a chest to remember it", "1. Clic droit sur un coffre : il est retenu")
t("tooltip.behemoon_ironworks.link.2", "2. Right-click an Enderite Furnace or better: its results go there (sneak to unlink)", "2. Clic droit sur un four en Enderite ou mieux : ce qu'il cuit part dedans (accroupi pour délier)")
t("tooltip.behemoon_ironworks.link.3", "Right-click in the air: opens the remembered Heliorite Chest", "Clic droit dans le vide : ouvre le coffre en héliorite retenu")
for k, e, f in (
    ("remembered", "Remembered: %s. Now right-click an Enderite Furnace or better", "Retenu : %s. Maintenant, clic droit sur un four en Enderite ou mieux"),
    ("remembered_heliorite", "Remembered: %s. Right-click in the air to open it from anywhere", "Retenu : %s. Clic droit dans le vide pour l'ouvrir de n'importe où"),
    ("linked", "Linked: the results now go to %s", "Lié : ce qui est cuit part maintenant dans %s"),
    ("unlinked", "This furnace is no longer linked", "Ce four n'est plus lié"),
    ("empty", "First, right-click a chest with the Ender Link", "D'abord, clic droit sur un coffre avec le Lien de l'Ender"),
    ("low_furnace", "Only an Enderite Furnace or better can be linked", "Seul un four en Enderite ou mieux peut être lié"),
    ("not_heliorite", "Only a Heliorite Chest opens from afar", "Seul un coffre en héliorite s'ouvre à distance"),
    ("far", "This chest is not loaded: it cannot be reached", "Ce coffre n'est pas chargé : impossible de l'atteindre"),
    ("in_use", "Someone is using a chest nearby", "Quelqu'un se sert d'un coffre à côté"),
    ("two_upgrades", "A double chest takes two upgrades", "Il faut deux améliorations pour un coffre double"),
    ("linked_storage", "This chest is linked to others by Sophisticated Storage: unlink it first", "Ce coffre est lié à d'autres par Sophisticated Storage : délie-le d'abord"),
    ("no_tape", "No need for packing tape: this chest always keeps what it holds", "Pas besoin de ruban adhésif : ce coffre garde toujours ce qu'il contient"),
    ("settings_far", "These settings are changed at the chest itself", "Ces réglages se changent devant le coffre"),
):
    t("message.behemoon_ironworks." + k, e, f)
for k, e, f in (
    ("on", "on", "activé"), ("off", "off", "coupé"),
    ("magnet", "Magnet", "Aimant"), ("magnet.tip", "Takes in the items dropped within 8 blocks", "Ramasse les objets tombés à moins de 8 blocs"),
    ("refill", "Refill", "Réserve"), ("refill.tip", "Keeps the stacks of your hotbar full, within 16 blocks", "Garde pleines les piles de ta barre, à moins de 16 blocs"),
):
    t("gui.behemoon_ironworks." + k, e, f)

# ---- JEI
J = "jei.behemoon_ironworks."
t(J + "furnace.enderite", "Enderite Furnace: 20 items per second (the Netherite Furnace cooks 4).\n\nIts power, the Ender Link: take an Ender Link, right-click a chest, then right-click the furnace. Everything it cooks goes straight into that chest, even in another dimension, as long as the chest is loaded. If it is not, the results wait in the furnace. Sneak and right-click the furnace to unlink it.",
  "Four en Enderite : 20 objets par seconde (le four en Netherite en cuit 4).\n\nSon pouvoir, le Lien de l'Ender : prends un Lien de l'Ender, clic droit sur un coffre, puis clic droit sur le four. Tout ce qu'il cuit part directement dans ce coffre, même dans une autre dimension, tant que le coffre est chargé. Sinon, le résultat attend dans le four. Accroupi + clic droit sur le four pour le délier.")
t(J + "furnace.lunar_silver", "Lunar Silver Furnace: 40 items per second.\n\nIts power: at night, if it sees the sky, it burns on moonlight and needs no fuel. On Behemoon it never needs any. By day, it uses fuel like the others. It keeps the Ender Link.",
  "Four en argent lunaire : 40 objets par seconde.\n\nSon pouvoir : la nuit, s'il voit le ciel, il brûle au clair de lune et n'a besoin d'aucun carburant. Sur Béhémoon, il n'en a jamais besoin. Le jour, il en consomme comme les autres. Il garde le Lien de l'Ender.")
t(J + "furnace.sanguinite", "Sanguinite Furnace: 80 items per second.\n\nIts power: ores and raw ores give 50% more (2 raw iron give 3 ingots). Everything else cooks as usual. It keeps the powers of the furnaces before it.",
  "Four en sanguinite : 80 objets par seconde.\n\nSon pouvoir : les minerais, bruts ou en bloc, donnent 50 % de plus (2 fers bruts donnent 3 lingots). Le reste cuit normalement. Il garde les pouvoirs des fours d'avant.")
t(J + "furnace.selenite", "Selenite Furnace: 160 items per second.\n\nIts powers: it gives three times the experience, and every furnace within 8 blocks (vanilla or of Iron Furnaces) cooks twice as fast, for the same fuel per item. Several Selenite Furnaces do not add up. It keeps the powers of the furnaces before it.",
  "Four en sélénite : 160 objets par seconde.\n\nSes pouvoirs : il donne trois fois plus d'expérience, et tous les fours à moins de 8 blocs (ceux du jeu et ceux d'Iron Furnaces) cuisent deux fois plus vite, pour le même carburant par objet. Plusieurs fours en sélénite ne se cumulent pas. Il garde les pouvoirs des fours d'avant.")
t(J + "furnace.heliorite", "Heliorite Furnace: 320 items per second, the fastest of all.\n\nIts powers: it never needs fuel, anywhere, and ores and raw ores give double. With the Factory Augment, it needs no energy either. It keeps the Ender Link, the experience x3 and the hurried furnaces around it. Link it to a chest: otherwise its output slot fills at once.",
  "Four en héliorite : 320 objets par seconde, le plus rapide de tous.\n\nSes pouvoirs : il n'a jamais besoin de carburant, où qu'il soit, et les minerais, bruts ou en bloc, donnent le double. Avec l'augment Factory, il n'a pas besoin d'énergie non plus. Il garde le Lien de l'Ender, l'expérience ×3 et les fours voisins accélérés. Lie-le à un coffre : sinon sa case de sortie se remplit d'un coup.")
t(J + "furnace.all", "It is a furnace of Iron Furnaces: same screen, same augments (blasting, smoking, speed, fuel, factory, generator), same settings. Its upgrade item turns a furnace already placed into this one: right-click it, everything inside is kept.",
  "C'est un four d'Iron Furnaces : même écran, mêmes augments (blasting, smoking, speed, fuel, factory, generator), mêmes réglages. Son objet d'amélioration transforme un four déjà posé : clic droit dessus, tout ce qu'il contient est gardé.")
t(J + "chest.enderite", "Enderite Chest: 144 slots and 6 upgrades.\n\nIts power: broken, it keeps everything it holds, like a shulker box. No explosion breaks it. Dropped, it does not burn, does not vanish, and the void gives it back.",
  "Coffre en Enderite : 144 emplacements et 6 améliorations.\n\nSon pouvoir : quand on le casse, il garde tout ce qu'il contient, comme une boîte de Shulker. Aucune explosion ne le casse. Tombé par terre, il ne brûle pas, ne disparaît pas, et le vide le rend.")
t(J + "chest.lunar_silver", "Lunar Silver Chest: 180 slots and 7 upgrades.\n\nIts power, the Magnet: the items dropped within 8 blocks come into the chest. Perfect under a farm. The magnet button on the left of its screen turns it on or off. It keeps the power of the chest before it.",
  "Coffre en argent lunaire : 180 emplacements et 7 améliorations.\n\nSon pouvoir, l'Aimant : les objets tombés à moins de 8 blocs rentrent dans le coffre. Parfait sous une ferme. Le bouton aimant, à gauche de son écran, l'active ou le coupe. Il garde le pouvoir du coffre d'avant.")
t(J + "chest.sanguinite", "Sanguinite Chest: 216 slots and 8 upgrades.\n\nIts power, the Refill: within 16 blocks, the stacks of your hotbar and of your other hand stay full as long as the chest holds the same item (torches, blocks, arrows...). Only for the player who placed it. Its button on the left of the screen turns it on or off. It keeps the powers of the chests before it.",
  "Coffre en sanguinite : 216 emplacements et 8 améliorations.\n\nSon pouvoir, la Réserve : à moins de 16 blocs, les piles de ta barre et de ton autre main restent pleines tant que le coffre contient le même objet (torches, blocs, flèches...). Seulement pour le joueur qui l'a posé. Son bouton, à gauche de l'écran, l'active ou la coupe. Il garde les pouvoirs des coffres d'avant.")
t(J + "chest.selenite", "Selenite Chest: 264 slots and 9 upgrades.\n\nIts power: the tools, weapons and armors stored in it mend, 2% of their durability per second. Items whose uses are counted (grafts, seals...) are left as they are. It keeps the powers of the chests before it.",
  "Coffre en sélénite : 264 emplacements et 9 améliorations.\n\nSon pouvoir : les outils, armes et armures rangés dedans se réparent, de 2 % de leur durabilité par seconde. Les objets dont les utilisations sont comptées (greffons, sceaux...) restent comme ils sont. Il garde les pouvoirs des coffres d'avant.")
t(J + "chest.heliorite", "Heliorite Chest: 324 slots and 10 upgrades, the largest of all.\n\nIts power: it opens from anywhere, in any dimension. Right-click it with an Ender Link, then right-click in the air with that link. It keeps its own chunk loaded, so the furnaces linked to it can always send it what they cook. It keeps the powers of the chests before it.",
  "Coffre en héliorite : 324 emplacements et 10 améliorations, le plus grand de tous.\n\nSon pouvoir : il s'ouvre de n'importe où, dans n'importe quelle dimension. Clic droit dessus avec un Lien de l'Ender, puis clic droit dans le vide avec ce lien. Il garde son propre chunk chargé : les fours qui lui sont liés peuvent toujours lui envoyer ce qu'ils cuisent. Il garde les pouvoirs des coffres d'avant.")
t(J + "chest.all", "Double chest: place a second one of the same metal beside it, as with the game's chests (sneak to keep them apart). It holds twice as much. Broken full, the two come as one item, with everything inside; broken empty, one half at a time.\n\nUpgrades: it is a true chest of Sophisticated Storage. The slots on the left of its screen take every upgrade of that mod (Stack Upgrades and Downgrades, Void, Filter, Pickup, Magnet, Compacting, Crafting, Smelting, Hopper...), and the Storage Controller sees it. Its screen sorts, searches (a name, or @ and the name of a mod) and scrolls.",
  "Coffre double : pose-en un deuxième du même métal à côté, comme avec les coffres du jeu (accroupi pour les garder séparés). Il contient deux fois plus. Cassé plein, les deux viennent en un seul objet, avec tout dedans ; cassé vide, une moitié à la fois.\n\nAméliorations : c'est un vrai coffre de Sophisticated Storage. Les emplacements à gauche de son écran prennent toutes les améliorations de ce mod (Stack Upgrade et Downgrade, Void, Filter, Pickup, Magnet, Compacting, Crafting, Smelting, Hopper...), et le Storage Controller le voit. Son écran range, cherche (un nom, ou @ puis le nom d'un mod) et défile.")
t(J + "chest.before", "Where it comes from: the Enderite Chest is made from a Diamond, Crystal or Obsidian Chest of Iron Chests, or from a Diamond or Netherite Chest of Sophisticated Storage; each of the next ones from the chest before it. A full chest put in the recipe gives a full chest.\n\nIts upgrade item does the same to a chest already placed: right-click it, and its content, its upgrades and its settings stay. A double chest takes two of them.",
  "D'où il vient : le coffre en Enderite se fabrique à partir d'un coffre en diamant, en cristal ou en obsidienne d'Iron Chests, ou d'un coffre en diamant ou en Netherite de Sophisticated Storage ; les suivants, chacun à partir du coffre d'avant. Un coffre plein mis dans la recette donne un coffre plein.\n\nSon objet d'amélioration fait la même chose à un coffre déjà posé : clic droit dessus, et son contenu, ses améliorations et ses réglages restent. Il en faut deux pour un coffre double.")
t(J + "link", "Ender Link\n\n1. Right-click any chest (or machine that stores items): the link remembers it.\n2. Right-click an Enderite Furnace or better: everything it cooks now goes to that chest, wherever it is, as long as it is loaded. One link can serve for as many furnaces as you want. Sneak and right-click a furnace to unlink it.\n\nIf what it remembers is a Heliorite Chest, right-click in the air to open it from anywhere.",
  "Lien de l'Ender\n\n1. Clic droit sur n'importe quel coffre (ou machine qui range des objets) : le lien le retient.\n2. Clic droit sur un four en Enderite ou mieux : tout ce qu'il cuit part maintenant dans ce coffre, où qu'il soit, tant qu'il est chargé. Un même lien sert pour autant de fours que tu veux. Accroupi + clic droit sur un four pour le délier.\n\nSi c'est un coffre en héliorite qui est retenu, clic droit dans le vide pour l'ouvrir de n'importe où.")
t(J + "netherite", "The Netherite Furnace can go further: with Enderite, then with the metals of Behemoon (Lunar Silver, Sanguinite, Selenite, Heliorite), each furnace twice as fast as the one before.",
  "Le four en Netherite peut aller plus loin : avec de l'Enderite, puis avec les métaux de Béhémoon (argent lunaire, sanguinite, sélénite, héliorite), chaque four deux fois plus rapide que celui d'avant.")


# ---- advancements
def adv(name, icon, frame, parent, xp, title, desc, items, mod=None):
    """items: one entry = any item of the list (or a tag); several entries = all of them; None = given by the code."""
    a = "advancements.behemoon_ironworks.%s." % name
    t(a + "title", *title)
    t(a + "description", *desc)
    display = {"icon": {"item": icon}, "title": {"translate": a + "title"}, "description": {"translate": a + "description"}, "frame": frame}
    if parent is None:
        display.update({"background": "minecraft:textures/block/polished_blackstone_bricks.png", "show_toast": False, "announce_to_chat": False})
    o = {"conditions": [loaded(mod)]} if mod else {}
    if parent:
        o["parent"] = M + parent
    o["display"] = display
    o["criteria"] = {"done": {"trigger": "minecraft:impossible"}} if items is None else {"has_%d" % i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"tag": g[1:]} if isinstance(g, str) else {"items": g}]}} for i, g in enumerate(items)}
    if xp:
        o["rewards"] = {"experience": xp}
    w(D + "behemoon_ironworks/advancements/%s.json" % name, o)


adv("root", M + "enderite_furnace", "task", None, 0, ("Behemoon - Ironworks", "Behemoon - Fours et coffres"), ("Forge fires worthy of the moon", "Des feux de forge dignes de la lune"),
    [["ironfurnaces:netherite_furnace", "ironchest:diamond_chest", "ironchest:crystal_chest", "ironchest:obsidian_chest", "sophisticatedstorage:diamond_chest", "sophisticatedstorage:netherite_chest"] + FURNACES + CHESTS])
ADV = {
    "enderite": ("goal", 100, ("Cooked in the End", "Cuit dans l'End"), ("Nothing Gets Lost", "Rien ne se perd")),
    "lunar_silver": ("goal", 150, ("By Moonlight", "Au clair de lune"), ("Everything Comes to Me", "Tout vient à moi")),
    "sanguinite": ("goal", 200, ("The Legion's Share", "La part de la Légion"), ("Never Run Out", "Jamais à court")),
    "selenite": ("goal", 300, ("The Whole Street Is Cooking", "Toute la rue cuisine"), ("Good as New", "Comme neuf")),
    "heliorite": ("challenge", 500, ("A Sun in a Box", "Un soleil en boîte"), ("My Base Is Everywhere", "Ma base est partout")),
}
for i, k in enumerate(TIERS):
    frame, xp, f, c = ADV[k]
    mod = "behemothmoon" if i else None
    adv(k + "_furnace", M + k + "_furnace", frame, TIERS[i - 1] + "_furnace" if i else "root", xp, f,
        ("Craft the %s Furnace: %d items per second" % (EN[k], SPEED[k]), "Fabrique le four %s : %d objets par seconde" % (FR[k], SPEED[k])), [[M + k + "_furnace"]], mod)
    adv(k + "_chest", M + k + "_chest", frame, TIERS[i - 1] + "_chest" if i else "root", xp, c,
        ("Craft the %s Chest: %d slots" % (EN[k], SLOTS[k]), "Fabrique le coffre %s : %d emplacements" % (FR[k], SLOTS[k])), [[M + k + "_chest"]], mod)
adv("ender_link", M + "ender_link", "task", "enderite_furnace", 50, ("Special Delivery", "Livraison spéciale"),
    ("Craft an Ender Link, to send what a furnace cooks into a chest", "Fabrique un Lien de l'Ender, pour envoyer ce qu'un four cuit dans un coffre"), [[M + "ender_link"]])
adv("furnace_upgrade", M + "enderite_furnace_upgrade", "task", "enderite_furnace", 50, ("Without Putting Out the Fire", "Sans éteindre le feu"),
    ("Craft a furnace upgrade: a placed furnace becomes the next one", "Fabrique une amélioration de four : un four posé devient le suivant"), ["#" + M + "furnace_upgrades"])
adv("chest_upgrade", M + "enderite_chest_upgrade", "task", "enderite_chest", 50, ("Without Emptying It", "Sans rien vider"),
    ("Craft a chest upgrade: a placed chest becomes the next one", "Fabrique une amélioration de coffre : un coffre posé devient le suivant"), ["#" + M + "chest_upgrades"])

adv("double_chest", M + "enderite_chest", "task", "enderite_chest", 50, ("Two Are Better Than One", "Deux valent mieux qu'un"),
    ("Place two of these chests side by side: a double chest", "Pose deux de ces coffres côte à côte : un coffre double"), None)
adv("chest_upgrades_in", "sophisticatedstorage:stack_upgrade_tier_1", "task", "enderite_chest", 50, ("More in the Same Box", "Plus dans la même boîte"),
    ("Put an upgrade of Sophisticated Storage in one of these chests", "Mets une amélioration de Sophisticated Storage dans un de ces coffres"), None)

w(A + "lang/en_us.json", en)
w(A + "lang/fr_fr.json", fr)
w(A + "lang/fr_ca.json", fr)
print("ok", len(en), "texts")
