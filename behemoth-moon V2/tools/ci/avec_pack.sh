#!/bin/bash
# avec_pack.sh <game dir> <tools dir> [version]: Oculus, Embeddium and Complementary Reimagined, as in the modpack (CI only)
G="$1"; T="$2"; V="${3:-r5.10}"
python3 "$T/modrinth_get.py" embeddium "$G/mods" 0.3.31
python3 "$T/modrinth_get.py" oculus "$G/mods" 1.8.0
PACK=$(python3 "$T/modrinth_get.py" complementary-reimagined "$G/shaderpacks" "$V" iris | tail -1)
echo "shader pack: $PACK"
printf 'enableShaders=true\nshaderPack=%s\n' "$PACK" > "$G/config/oculus.properties"
cp "$G/config/oculus.properties" "$G/config/iris.properties"
# (a processor paints here, not a graphics card: the same programs, with the pack's own lightest settings)
[ -n "$LEGER" ] && printf 'SHADOW_QUALITY=0\nshadowDistance=64.0\nCLOUD_QUALITY=1\nSSAO_QUALI_DEFINE=0\nWATER_REFLECT_QUALITY=0\nBLOCK_REFLECT_QUALITY=0\nLIGHTSHAFT_QUALI_DEFINE=0\nFXAA_DEFINE=1\nENTITY_SHADOWS_DEFINE=-1\n' > "$G/shaderpacks/$PACK.txt"
unzip -p "$G/shaderpacks/$PACK" shaders/lib/common.glsl 2>/dev/null | grep -nE "#define (SHADOW_QUALITY|CLOUD_QUALITY|SSAO_QUALI|WATER_REFLECT|LIGHTSHAFT|ENTITY_SHADOW|DETAIL_QUALITY|FXAA|SUN_ANGLE)|shadowDistance|shadowMapResolution" | head -30
true
