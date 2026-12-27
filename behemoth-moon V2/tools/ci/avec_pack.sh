#!/bin/bash
# avec_pack.sh <game dir> <tools dir> [version]: Oculus, Embeddium and Complementary Reimagined, as in the modpack (CI only)
G="$1"; T="$2"; V="${3:-r5.10}"
python3 "$T/modrinth_get.py" embeddium "$G/mods" 0.3.31
python3 "$T/modrinth_get.py" oculus "$G/mods" 1.8.0
PACK=$(python3 "$T/modrinth_get.py" complementary-reimagined "$G/shaderpacks" "$V" iris | tail -1)
echo "shader pack: $PACK"
printf 'enableShaders=true\nshaderPack=%s\n' "$PACK" > "$G/config/oculus.properties"
cp "$G/config/oculus.properties" "$G/config/iris.properties"
# (a processor paints here, not a graphics card: the same programs, with the pack's own lightest settings. $LEGER 1: without its clouds,
# which never end on a processor in some views; 2: without its reflections and its shadows either)
case "$LEGER" in
  1) O="CLOUD_STYLE_DEFINE=0 SHADOW_QUALITY=0 shadowDistance=64.0 SSAO_QUALI_DEFINE=0 WATER_REFLECT_QUALITY=0 BLOCK_REFLECT_QUALITY=0 LIGHTSHAFT_QUALI_DEFINE=0 ENTITY_SHADOW=-1" ;;
  2) O="CLOUD_STYLE_DEFINE=0 SHADOW_QUALITY=-1 SSAO_QUALI_DEFINE=0 WATER_REFLECT_QUALITY=-1 BLOCK_REFLECT_QUALITY=0 LIGHTSHAFT_QUALI_DEFINE=0 ENTITY_SHADOW=-1 FXAA_DEFINE=-1 TAA_MODE=0" ;;
  *) O="" ;;
esac
rm -f "$G/shaderpacks/$PACK.txt"
[ -n "$O" ] && echo "$O" | tr ' ' '\n' > "$G/shaderpacks/$PACK.txt"
true
