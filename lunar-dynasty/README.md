# Lunar Dynasty

Add-on for **Samurai Dynasty** (Minecraft 1.20.1, Forge 47.4.0): samurai armor and weapons in **Enderite**
(Enderite CJ Edition) and in **Behemoth stone** (Behemoth Moon). Nothing is added to the other mods.

Required: Samurai Dynasty (+ AzureLib 3.2), Enderite CJ Edition, Behemoth Moon. Optional: Better Combat, Epic Fight.

## Content

| | Enderite | Behemoth |
|---|---|---|
| Armor (helmet/chest/legs/boots) | 5 / 10 / 8 / 5, toughness 4.5 | 8 / 17 / 13 / 8, toughness 8 |
| Wakizashi / Katana / Naginata / Odachi | 8 / 10 / 11 / 13 damage | 16 / 18 / 19 / 21 damage |
| Upgrade (smithing table) | Netherite samurai piece + Enderite upgrade template + Enderite ingot | Netherite samurai piece + Lunar template + Behemoth ingot |
| Full set bonus | 25% projectile dodge by teleport, no ender pearl damage, Speed I in the End | Strength I + Resistance I under the Behemoth Moon, +20% damage vs Behemoth monsters with the set's weapons, brighter glow under the moon |

Lunar template: 7 Behemoth shards + 1 Behemoth ingot + 1 Netherite upgrade template (duplicate: template + 7 shards + obsidian -> 2).

## How things are drawn

- **Armor**: classic Minecraft armor models (`HumanoidModel`, data generated into `client/ArmorMeshes.java`), so both
  vanilla and Epic Fight draw them (Epic Fight cannot read AzureLib 3 armor). The glowing parts (crystals, eyes) are
  a second, full-bright pass with the `_glowmask` textures: `client/SamuraiGlowLayer.java` in vanilla rendering, and
  `client/compat/EpicFightGlow.java` on players animated by Epic Fight (it draws Epic Fight's own mesh of the armor
  again, with the same pose). That class is compiled against small stubs in `src/efstubs` (signatures from Epic
  Fight 20.14.17), which are left out of the jar.
- **Weapons in the hand**: AzureLib 3 models (`geo/item`), with glow masks.
- **Inventory icons**: Samurai Dynasty's own icons and item models, recoloured on the player's computer by Minecraft's
  `paletted_permutations` atlas source (`assets/minecraft/atlases/blocks.json` + `textures/palettes`). Samurai
  Dynasty's textures are "All Rights Reserved": none of them is copied into this mod, only colour palettes.

## Layout

- `src/main/java/dev/lunardynasty`: items, set bonuses, AzureLib renderers, Behemoth Moon bridge (reflection).
- `tools/`: Python that generates every model, texture, glow mask, palette, item model, data file and translation
  (`export_assets.py`, `export_data.py`, `palettes.py`), previews (`preview_*.py`) and checks (`validate.py`).
- Build: `.github/workflows/build-dynasty.yml` (branch `dynasty`) downloads AzureLib for compiling and publishes the
  jar on the `builds-dynasty` branch.
