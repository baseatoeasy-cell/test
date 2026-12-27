#!/bin/bash
# avec_pack.sh <game dir> <tools dir> [version]: Oculus, Embeddium and Complementary Reimagined, as in the modpack (CI only)
G="$1"; T="$2"; V="${3:-r5.10}"
python3 "$T/modrinth_get.py" embeddium "$G/mods" 0.3.31
python3 "$T/modrinth_get.py" oculus "$G/mods" 1.8.0
PACK=$(python3 "$T/modrinth_get.py" complementary-reimagined "$G/shaderpacks" "$V" iris | tail -1)
echo "shader pack: $PACK"
printf 'enableShaders=true\nshaderPack=%s\n' "$PACK" > "$G/config/oculus.properties"
cp "$G/config/oculus.properties" "$G/config/iris.properties"
