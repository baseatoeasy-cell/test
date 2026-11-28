"""
The art director's asset kit (v2.12.0, tools/art_kit2/ressources: woods, stones, ores, armour, tools, boats), copied
over the mod's resources. Run last: make_behemoon_blocks.py and make_behemoon_dimension.py call it at their end, so the
kit's improved logs, planks and lunar stone are never painted over by the procedural ones.

    python tools/apply_assets_kit.py
"""
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "art_kit2", "ressources", "assets", "behemothmoon")
DST = os.path.join(HERE, "..", "src", "main", "resources", "assets", "behemothmoon")


def main():
    n = 0
    for root, _, files in os.walk(SRC):
        for f in files:
            src = os.path.join(root, f)
            dst = os.path.join(DST, os.path.relpath(src, SRC))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copyfile(src, dst)
            n += 1
    print(f"asset kit applied: {n} files")
    # v2.13.0: over the kit, our redrawn items (32 x 32, 3D in the hand) and the light of ores, doors, boats and caves
    import make_moon_items
    import make_moon_glow
    make_moon_items.main()
    make_moon_glow.main()


if __name__ == "__main__":
    main()
