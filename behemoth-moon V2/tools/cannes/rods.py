"""v2.31.0 - three fishing rods, one per biome (Alexandre, 15/12), close to the vanilla rod but in the biome's wood and
line, at 32 px: the Val's (jade wood, a pollen lure that lights the water), the Isles' (crescent wood, a pearl-veil line,
a Sautefaille-skin grip), the scarlet one (charred wood, a sanguinite reel, a Fendecume-membrane line, an ember hook
that fishes in lava). Each has its "cast" sprite (the line out), the models with the vanilla rod's hands, the recipes
and the lava catch table.  python3 tools/cannes/rods.py [--preview out.png]"""
import json, os, sys
import numpy as np
from PIL import Image
TOOLS = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, TOOLS)
import make_moon_items as mi  # noqa: E402
ROOT = os.path.dirname(TOOLS)
A = os.path.join(ROOT, "src/main/resources/assets/behemothmoon")
D = os.path.join(ROOT, "src/main/resources/data/behemothmoon")
hx = mi.hexes
RODS = {
    "canne_du_val": dict(wood=hx("#0b2420", "#14403a", "#1f6157", "#2f8676", "#4dab97", "#7fd3bd"),
                         line=hx("#9aa6a0", "#d8e2dc"), grip=hx("#1c1408", "#3a2a12", "#5c4420", "#806030", "#a8824a", "#d4ac70"),
                         lure=hx("#7a5a10", "#d8a628", "#ffe070", "#fff4c0"), glow=True),
    "canne_des_iles": dict(wood=hx("#1d1230", "#33204f", "#4d3274", "#6d4a9a", "#9474c0", "#c2a8e6"),
                           line=hx("#a8a2c8", "#f0ecff"), grip=hx("#2a2018", "#4a3a2c", "#6c5844", "#8f7a60", "#b49e80", "#d8c6a8"),
                           lure=hx("#3a3a58", "#8a8ac0", "#d0d4ff", "#ffffff"), glow=False),
    "canne_ecarlate": dict(wood=hx("#0c0808", "#1c1212", "#2e1c1a", "#452822", "#5e3a30", "#7e5444"),
                           line=hx("#7a1a14", "#d0402c"), grip=mi.RAMP["sanguinite"],
                           lure=hx("#5a1206", "#cc4a16", "#ff9a3a", "#ffe2a4"), glow=True),
}


def rod(spec, cast):
    s = mi.Sprite()
    s.part("shaft", spec["wood"], 1.4)
    s.line("shaft", (4, 28), (27.5, 4.5), 1.6)
    s.part("grip", spec["grip"], 2.0)
    s.line("grip", (3, 29), (9, 23), 2.6)
    s.part("reel", spec["grip"], 2.4)
    s.disc("reel", (10.5, 23.5), 2.1)
    s.part("tip", spec["grip"], 1.6)
    s.disc("tip", (27.5, 4.5), 1.0)
    if not cast:
        for y in range(6, 21):   # the line: one pixel, no outline
            s.extra.append((y, 28, spec["line"][1] if y % 3 else spec["line"][0], False))
        s.part("lure", [spec["lure"][0], spec["lure"][1], spec["lure"][1], spec["lure"][2], spec["lure"][3], spec["lure"][3]], 1.6)
        s.disc("lure", (28.5, 22.5), 1.5)
        if spec["glow"]:
            s.glow_px([(28, 22), (29, 22), (28, 23)], spec["lure"][3])
    return s


def main(preview=None):
    TEX, MOD = os.path.join(A, "textures/item"), os.path.join(A, "models/item")
    rows = []
    for name, spec in RODS.items():
        for cast in (False, True):
            n = name + ("_cast" if cast else "")
            rgba = rod(spec, cast).save(n)
            rows.append(rgba)
            m = {"parent": "minecraft:item/handheld_rod", "textures": {"layer0": "behemothmoon:item/" + n}}
            if not cast:
                m["overrides"] = [{"predicate": {"cast": 1}, "model": "behemothmoon:item/" + name + "_cast"}]
            json.dump(m, open(os.path.join(MOD, n + ".json"), "w"), indent=1)
    R = {"canne_du_val": (["  J", " JS", "P S"], {"J": "behemothmoon:jade_planks", "S": "minecraft:string", "P": "behemothmoon:pollen_jade"}),
         "canne_des_iles": (["  C", " CV", "K V"], {"C": "behemothmoon:crescent_planks", "V": "behemothmoon:voile_nacre", "K": "behemothmoon:peau_de_sautefaille"}),
         "canne_ecarlate": (["  B", " BM", "G M"], {"B": "behemothmoon:charred_planks", "M": "behemothmoon:membrane_de_fendecume", "G": "behemothmoon:sanguinite_ingot"})}
    for name, (pat, key) in R.items():
        json.dump({"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pat, "key": {k: {"item": v} for k, v in key.items()},
                   "result": {"item": "behemothmoon:" + name}}, open(os.path.join(D, "recipes", name + ".json"), "w"), indent=2)
    # what the scarlet rod brings out of the lava: the vents' eels first, embers of the sea floor, sanguinite, rarely a Vesh scale
    def e(item, w, lo=1, hi=1):
        x = {"type": "minecraft:item", "name": "behemothmoon:" + item, "weight": w}
        if hi > 1:
            x["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        return x
    table = {"type": "minecraft:fishing", "pools": [{"rolls": 1, "entries": [
        e("anguille_des_events_cru", 40), e("scorie_vitrifiee", 14, 1, 2), e("roche_de_braise", 10), e("corail_de_braise", 8),
        e("sanguinite_nugget", 12, 2, 5), e("raw_sanguinite", 8), e("sel_ecarlate", 8, 1, 3),
        {"type": "minecraft:item", "name": "behemothmoon:ecaille_de_vesh", "weight": 1, "quality": 2}]}]}
    os.makedirs(os.path.join(D, "loot_tables/gameplay"), exist_ok=True)
    json.dump(table, open(os.path.join(D, "loot_tables/gameplay/peche_lave.json"), "w"), indent=2)
    print("rods: 3 rods, 6 sprites, recipes, lava table")
    if preview:
        S = 6
        sheet = Image.new("RGBA", (len(rows) * (32 * S + 8), 32 * S + 8), (38, 38, 46, 255))
        for i, rgba in enumerate(rows):
            im = Image.fromarray((np.clip(rgba, 0, 1) * 255).astype(np.uint8), "RGBA").resize((32 * S, 32 * S), Image.NEAREST)
            sheet.alpha_composite(im, (i * (32 * S + 8) + 4, 4))
        sheet.save(preview)


if __name__ == "__main__":
    main(sys.argv[sys.argv.index("--preview") + 1] if "--preview" in sys.argv else None)
