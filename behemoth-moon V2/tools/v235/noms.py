"""v2.35.0 - names (FR, EN) and JEI pages of the ten deliveries; tools/vale221_data.py imports NAMES and JEI."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__))
NAMES, JEI = {}, {}

EN = {
 "val": {
  "pierre": "Pale Vale Stone", "brique": "Nacre Bricks", "appareil": "Selenite Bricks", "pave": "Forecourt Paving", "tuile": "Deep Tiles", "ecaille": "Jade Tiles",
  "rosace": "Forecourt Rosette", "lisere": "Jade Band", "borne": "Patrol Paving", "liseret_jade": "Valley Frieze", "socle": "Column Base", "fut": "Fluted Ilun Shaft",
  "chapiteau": "Four-Leaf Capital", "claveau": "Ilun Keystone", "arche": "Carved Arch Bracket", "corniche": "Nacre Cornice", "balustre": "Forecourt Balustrade", "faitage": "Ilun Roof Ridge",
  "fleuron": "Roof Finial", "lampe_sel": "Selenite Lantern", "lampe_sel_haute": "Hanging Selenite Lantern", "lampe_miel": "Amber Lantern", "lampe_miel_haute": "Hanging Amber Lantern",
  "brasero": "Watch Brazier", "ogive": "Lozenge Stained Glass", "oculus": "Garden Window", "tenture_ilun": "Ilun Banner", "tapis_ilun": "Ilun Rug", "tenture_jardin": "Garden Banner",
  "tapis_jardin": "Garden Rug", "passage": "Vale Path", "table": "Vale Inn Table", "chaise": "Riverside Chair", "banc": "Travellers' Bench", "archives": "Sage's Shelves", "buffet": "Jade Sideboard",
  "vase": "Vase of Dawn Flowers", "service": "Banquet Tray", "rive": "Spring Coping", "angle": "Spring Corner", "bassin": "Basin Water", "source": "Ilun Fountain", "valcorne": "Carved Valcorne",
  "dragon": "Carved Jade Dragon", "grande_porte": "Monumental Ilun Gate", "huis": "Orchard Door"},
 "legion": {
  "rempart": "Charred Bricks", "pave": "Cohort Paving", "tuile": "Cinder Tiles", "bordage": "Tarred Planking", "frise": "Conquest Frieze", "plaque": "Riveted Plate", "conduit": "Ember Gutter",
  "archere": "Armoured Arrow Slit", "socle": "Buttress Base", "pilier": "Legion Pillar", "chapiteau": "Siege Capital", "console": "Machicolation Bracket", "merlon": "Three-Fang Merlon",
  "herse": "Korvath's Portcullis", "cachot": "Cell Door", "treuil": "Portcullis Winch", "gong": "Muster Gong", "fanal": "Sentry Beacon", "brasero": "Campaign Brazier", "lanterne": "Guard Lantern",
  "lanterne_haute": "Hanging Soot Lantern", "tusker": "Tusker Mask", "sentinelle": "Bronze Sentinel", "banniere_chef": "Commander's Standard", "banniere_korvath": "Korvath's Banner",
  "banniere_ysmera": "Ysmera's Pennant", "tapis": "Conquest Carpet", "rosace": "Eye of Ysmera", "arsenal": "Spear Rack", "barreaux": "Fortress Bars", "anneaux": "Captive's Irons", "paillasse": "Cell Pallet",
  "gamelle": "Captive's Bowl", "registre": "Register of Captives", "chaine": "Garrison Chain", "tabouret": "Studded Stool", "caisse": "Convoy Crate", "carte": "Campaign Table", "codex": "Weaver's Codex",
  "sceau": "Disc of the Three Signs", "autel": "Altar of the Three Signs", "prisme": "Blood Prism", "bassin": "Engravers' Basin", "rayonnage": "Front Archives", "fleche": "Citadel Spire", "voile": "Legion Sail",
  "laize": "Scarlet Sailcloth", "vergue": "War Yard", "mat": "Banded Mast", "proue": "Ram Spur", "hublot": "Ember Porthole", "bastingage": "Bronze Bulwark", "baril": "Ship's Keg", "amarre": "Mooring Bitt",
  "baliste": "Deck Ballista", "siege": "Captain's Seat"},
 "croissant": {
  "gres": "Shore Sandstone", "ruines": "Old Port Bricks", "quai": "Tarred Decking", "tuile": "Night Scales", "fissure": "Salt-Eaten Bricks", "rose_vents": "Crescent Compass Rose", "frise": "Kaelun Frieze",
  "base": "Lost Cities Plinth", "colonne": "Old City Pillar", "bris": "Broken Pillar", "arc": "Port Arcade Bracket", "cle": "Starry Keystone", "piquet": "Lashed Pole", "vergue": "Awning Yard",
  "hauban": "Ferrymen's Rope", "crochet": "Iron-Shod Pole Foot", "toile_nuit": "Long Voyage Canvas", "pente_nuit": "Long Voyage Tent Slope", "frange_nuit": "Long Voyage Valance", "toile_marche": "Merchants' Canvas",
  "pente_marche": "Merchants' Tent Slope", "frange_marche": "Merchants' Valance", "rideau": "Passage Curtains", "crete": "Ridge Crescent", "lanterne": "Stopover Lantern", "lanterne_s": "Hanging Stopover Lantern",
  "meduse": "Jellyfish Lantern", "meduse_s": "Hanging Jellyfish Lantern", "guirlande": "Departure Garland", "hublot": "Kaelun Porthole", "traversee": "Window of Crossings", "memoire": "Stele of the Lost Cities",
  "tenture_kaelun": "Kaelun Banner", "tenture_route": "Barrow Banner", "tenture_veille": "Lantern Banner", "natte": "Woven Mat", "couloir": "Market Path", "tapis": "Travellers' Rug", "pouf": "Resting Cushion",
  "duvet": "Travel Pallet", "banc": "Pontoon Bench", "table": "Folding Table", "etal": "Crescent Counter", "prunelles": "Crate of Sloes", "poissons": "Tray of Gobies", "pains": "Basket of Spray Bread",
  "fardeaux": "Travel Bundles", "brouette": "Stopover Barrow", "astrolabe": "Crescent Astrolabe", "carte": "Map of the Changing Sky", "atlas": "Sea Chart Case", "lunette": "Standing Spyglass",
  "amarrage": "Mooring Post", "filet": "Rope Railing", "voiles": "Rolls of Canvas", "barque": "Miniature Boat"}}
SUFFIX = {"dalle": "Slab", "escalier": "Stairs"}
SITES = {
 "val": ("du Val", "of the Vale", "Constructions d'exemple à poser par commande : /place template behemothmoon:val/atelier (les 56 blocs), val/parvis, val/salle.",
         "Example builds, placed by command: /place template behemothmoon:val/atelier (the 56 blocks), val/parvis, val/salle."),
 "legion": ("de la Légion écarlate", "of the Scarlet Legion", "Constructions d'exemple à poser par commande : /place template behemothmoon:legion/atelier (les 64 blocs), legion/bastion, legion/prison, legion/sanctuaire, legion/nef.",
            "Example builds, placed by command: /place template behemothmoon:legion/atelier (the 64 blocks), legion/bastion, legion/prison, legion/sanctuaire, legion/nef."),
 "croissant": ("du peuple du Croissant", "of the Crescent people", "Constructions d'exemple à poser par commande : /place template behemothmoon:croissant/atelier (les 64 blocs), croissant/bivouac, croissant/ruine, croissant/escale.",
               "Example builds, placed by command: /place template behemothmoon:croissant/atelier (the 64 blocks), croissant/bivouac, croissant/ruine, croissant/escale.")}
SIT = ("On s'y assoit : clic droit, accroupi pour se lever.", "You can sit on it: right-click, sneak to get up.")
BIG = ("Pose la pièce en bas à gauche en regardant de face ; laisse libre toute la place ({}). La casser rend un seul objet.",
       "Place the bottom-left piece while facing it; leave the whole space free ({}). Breaking it gives a single item back.")


def big(fr, en):
    return BIG[0].format(fr), BIG[1].format(en)


USE = {
 "val_chaise": [SIT], "val_banc": [SIT], "legion_tabouret": [SIT], "legion_siege": [SIT], "croissant_pouf": [SIT], "croissant_banc": [SIT],
 "val_grande_porte": [("Un clic l'ouvre ou la ferme ; un signal de redstone la tient ouverte. Elle ne se referme pas sur quelqu'un. Ses vantaux tournent vraiment : on passe entre eux dès qu'ils sont ouverts.", "A click opens or closes it; a redstone signal keeps it open. It never closes on anyone. Its leaves really turn: you walk between them once they are open."), big("4 × 5", "4 × 5")],
 "val_huis": [("Un clic l'ouvre ou la ferme ; un signal de redstone la tient ouverte.", "A click opens or closes it; a redstone signal keeps it open."), big("2 × 3", "2 × 3")],
 "val_borne": [("Pose-en un tous les 2 à 12 blocs : les soldats du Val au repos les suivent l'un après l'autre, en file, et font demi-tour au bout du chemin.", "Set one every 2 to 12 blocks: the Vale's soldiers at rest walk from one to the next, in file, and turn back at the end of the way.")],
 "val_oculus": [big("3 × 3", "3 × 3")],
 "val_source": [("Au centre d'un bassin : 4 angles et 4 margelles pour 3 × 3 ; 4 angles, 12 margelles et 8 eaux de bassin pour 5 × 5. Son eau est un décor.", "In the middle of a basin: 4 corners and 4 copings for 3 x 3; 4 corners, 12 copings and 8 basin waters for 5 x 5. Its water is decorative.")],
 "legion_herse": [("Un treuil voisin ou un signal de redstone sur une seule de ses cases l'ouvre tout entière. Elle attend que le passage soit libre pour retomber.", "A winch beside it, or a redstone signal on any one of its cells, opens it all. It waits for the way to be clear before falling."), big("3 × 3", "3 × 3")],
 "legion_cachot": [("S'ouvre avec un treuil voisin ou un signal de redstone.", "Opens with a winch beside it or a redstone signal.")],
 "legion_treuil": [("Un clic l'enclenche ou le relâche : signal de redstone continu.", "A click engages or releases it: a steady redstone signal.")],
 "legion_gong": [("Un clic le fait sonner : signal de redstone de 2 s.", "A click rings it: a 2-second redstone signal.")],
 "legion_fanal": [("Un clic l'allume ou l'éteint (lumière 15, lisible au comparateur).", "A click lights it or puts it out (light 15, read by a comparator).")],
 "legion_brasero": [("Un clic l'allume ou l'éteint (lumière 14, lisible au comparateur).", "A click lights it or puts it out (light 14, read by a comparator).")],
 "legion_registre": [("Un clic compte les portes de cellule à 7 blocs et celles qui sont ouvertes.", "A click counts the cell doors within 7 blocks and those that stand open.")],
 "legion_carte": [("Un clic change le tracé des pions (comparateur 0 ou 15).", "A click changes the pieces' route (comparator 0 or 15).")],
 "legion_codex": [("Un clic l'ouvre : il donne l'ordre des trois signes.", "A click opens it: it gives the order of the three signs.")],
 "legion_sceau": [("Un clic fait défiler ses signes : vide, crocs, œil, lance (comparateur 0, 5, 10, 15).", "A click turns its signs: blank, fangs, eye, spear (comparator 0, 5, 10, 15).")],
 "legion_autel": [("Trois disques posés deux blocs devant, un bloc plus bas, de gauche à droite : crocs, œil, lance. L'autel ouvre alors la porte de cellule posée juste à sa droite pendant 8 s. Par-derrière, il s'ouvre toujours.",
                   "Three discs set two blocks in front, one block lower, left to right: fangs, eye, spear. The altar then opens the cell door set just to its right for 8 s. From behind, it always opens.")],
 "legion_rosace": [big("3 × 3", "3 × 3")], "legion_voile": [big("3 × 3", "3 × 3")],
 "legion_barreaux": [("Les pans se raccordent seuls dans les angles.", "The panes join by themselves at corners.")], "legion_bastingage": [("Les pans se raccordent seuls dans les angles.", "The panes join by themselves at corners.")],
 "croissant_rideau": [("Un clic les ouvre ou les ferme ; un signal de redstone les tient ouvertes.", "A click opens or closes them; a redstone signal keeps them open."), big("2 × 3", "2 × 3")],
 "croissant_traversee": [big("3 × 3", "3 × 3")], "croissant_brouette": [big("2 × 1", "2 × 1")],
 "croissant_toile_nuit": [("Pose une toile dans la case du coude : l'angle de la tente se ferme seul.", "Set a canvas in the corner cell: the tent's corner closes by itself.")],
 "croissant_toile_marche": [("Pose une toile dans la case du coude : l'angle de l'étal se ferme seul.", "Set a canvas in the corner cell: the stall's corner closes by itself.")],
 "croissant_pente_nuit": [("Le bord bas te fait face, la crête à l'opposé : monte d'un bloc par rang, retourne les pans de l'autre côté.", "The low edge faces you, the ridge away: go up one block a row, turn the slopes round on the other side.")],
 "croissant_pente_marche": [("Le bord bas te fait face, la crête à l'opposé : monte d'un bloc par rang, retourne les pans de l'autre côté.", "The low edge faces you, the ridge away: go up one block a row, turn the slopes round on the other side.")],
}
for pack, en in EN.items():
    fr = json.load(open(os.path.join(HERE, f"noms_{pack}.json"), encoding="utf-8"))
    for key, name in fr.items():
        bid = key.split(".")[-1]; base = bid[len(pack) + 1:]
        name = name.replace("claire du val", "claire du Val").replace("’", "'")
        if base in en:
            e = en[base]
        else:
            root, suf = base.rsplit("_", 1)
            e = f"{en[root]} {SUFFIX[suf]}"
        NAMES[key] = (name, e)
        f0, e0, f1, e1 = SITES[pack]
        use = USE.get(bid, [])
        JEI[bid] = ("|".join([f"Bloc de construction et de décoration {f0}." ] + [u[0] for u in use] + [f1]), "|".join([f"Building and decoration block {e0}."] + [u[1] for u in use] + [e1]))

NAMES.update({
    "itemGroup.behemothmoon.architecture": ("Béhémoon : architecture", "Behemoon: Architecture"),
    "behemothmoon.legion.signe.0": ("Vide", "Blank"), "behemothmoon.legion.signe.1": ("Crocs", "Fangs"), "behemothmoon.legion.signe.2": ("Œil", "Eye"), "behemothmoon.legion.signe.3": ("Lance", "Spear"),
    "behemothmoon.legion.grille": ("Un treuil ou un signal de redstone commande la grille.", "A winch or a redstone signal works the gate."),
    "behemothmoon.legion.verrou": ("Le verrou résiste. Le codex indique l'ordre des trois signes.", "The lock holds. The codex gives the order of the three signs."),
    "behemothmoon.legion.passage": ("Passage ouvert pendant huit secondes.", "The way is open for eight seconds."),
    "behemothmoon.legion.codex": ("Face à l'œil, lis de gauche à droite. Les crocs précèdent l'œil. La lance ferme la marche.", "Facing the eye, read from left to right. The fangs come before the eye. The spear closes the march."),
    "behemothmoon.legion.registre": ("Portes de cellule à proximité : %s ouvertes sur %s", "Cell doors nearby: %s open out of %s"),
    "behemothmoon.legion.large": ("Route du large", "Open sea route"), "behemothmoon.legion.cote": ("Route côtière", "Coastal route"),
})
if __name__ == "__main__":
    print(len(NAMES), "names", len(JEI), "pages")

import textes as _t  # noqa: E402  - creatures, bosses, elders, mirror, trophies
NAMES.update(_t.NAMES)
JEI.update(_t.JEI)
