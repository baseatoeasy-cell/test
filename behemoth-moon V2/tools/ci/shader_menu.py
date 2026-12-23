"""Prints every setting of a shader pack (name = default [values]): python shader_menu.py pack.zip"""
import re, sys, zipfile
z = zipfile.ZipFile(sys.argv[1]); seen = {}
for n in z.namelist():
    if n.endswith((".glsl", ".settings", ".fsh", ".vsh")):
        for l in z.read(n).decode("utf-8", "replace").splitlines():
            m = re.match(r"\s*(//)?\s*#define\s+(\w+)\s+(\S+)\s*//\s*\[([^\]]*)\]", l)
            if m: seen[m[2]] = f"{m[2]} = {m[3]} [{m[4]}]"
            else:
                m = re.match(r"\s*(//)?\s*#define\s+([A-Z]\w+)\s*(//.*)?$", l)
                if m and "common" in n: seen.setdefault(m[2], f"{m[2]} : {'off' if m[1] else 'on'}")
print("\n".join(sorted(seen.values())))
