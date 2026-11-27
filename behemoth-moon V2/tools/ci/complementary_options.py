"""Looks inside the Complementary shader pack for its sun / moon / stars / clouds options (CI only), prints them, and
writes an options file that switches the shader's own sun and moon to the "vanilla" style (they then come from the
game's textures, which Behemoon replaces with its own suns and moons): the user can choose the same in the shader's
settings. Nothing in the pack itself is changed.

    python complementary_options.py <pack.zip> <options file to write>
"""
import re
import sys
import zipfile

pack, out = sys.argv[1], sys.argv[2]
z = zipfile.ZipFile(pack)
names = z.namelist()
settings = [n for n in names if n.endswith(".glsl")]
lang = [n for n in names if n.lower().endswith("en_us.lang")]
print("pack files:", len(names), "glsl:", len(settings), "lang:", lang[:3])
defines = {}
for n in settings:
    for line in z.read(n).decode("utf-8", "replace").splitlines():
        m = re.match(r"\s*#define\s+(\w+)\s+(\S+)\s*//\s*\[([^\]]*)\]", line)
        if m and re.search(r"SUN|MOON|STAR|CLOUD|SKY", m.group(1)):
            defines[m.group(1)] = (m.group(2), m.group(3) + "  in " + n)
toggles = {}
for n in settings:
    for line in z.read(n).decode("utf-8", "replace").splitlines():
        m = re.match(r"\s*(//)?\s*#define\s+(\w*(?:SUN|MOON|STAR|CLOUD)\w*)\s*(//.*)?$", line)
        if m and n.endswith("common.glsl"):
            toggles[m.group(2)] = ("off" if m.group(1) else "on") + "  " + (m.group(3) or "")
for k, v in sorted(toggles.items()):
    print(f"toggle {k}: {v}")
labels = {}
for n in lang:
    for line in z.read(n).decode("utf-8", "replace").splitlines():
        m = re.match(r"value\.(\w+)\.(-?\w+)\s*=(.*)", line)
        if m and m.group(1) in defines:
            labels.setdefault(m.group(1), {})[m.group(2)] = m.group(3).strip()
        m = re.match(r"option\.(\w+)\s*=(.*)", line)
        if m and m.group(1) in defines:
            labels.setdefault(m.group(1), {})["(name)"] = m.group(2).strip()
for k, (default, values) in sorted(defines.items()):
    print(f"{k} = {default}   [{values}]   {labels.get(k, {})}")
chosen = {}
for k in defines:
    if "SUN_MOON_STYLE" in k or "CLOUD_STYLE" in k:
        for v, label in labels.get(k, {}).items():
            if v != "(name)" and "vanilla" in re.sub(r"§.", "", label).lower():
                chosen[k] = v
with open(out, "w") as f:
    for k, v in chosen.items():
        f.write(f"{k}={v}\n")
print("options written:", chosen)
