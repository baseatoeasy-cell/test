"""v2.35.0 - merges the three architecture deliveries (Val V1, Légion, Croissant V2; ChatGPT) into the mod and corrects
them: the phrases written in French in the code become translated keys, the seats can be sat on, tags are merged.

    python3 tools/v235/archi_merge.py <val dir> <legion dir> <croissant dir>     (each prepared by the delivery's fusion.py)
"""
import json, os, re, shutil, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MAIN = os.path.join(ROOT, "src", "main")
SEAT = '''
    /** v2.35.0 - a seat one sits on (right-click; sneak to get up), as the Val's stools. */
    private static final class Assis extends Oriente implements dev.behemothmoon.val.Assise {
        private final double haut;
        Assis(String nom, BlockBehaviour.Properties p, double haut) {super(nom,p);this.haut=haut;}
        @Override public double siege(BlockState s) {return haut;}
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            return dev.behemothmoon.val.ValSeat.use(joueur,l,p);
        }
    }
'''
THRONE = '''
    private static final class Trone extends DoubleHauteur implements dev.behemothmoon.val.Assise {
        Trone(BlockBehaviour.Properties p) {super("banc",p);}
        @Override public double siege(BlockState s) {return s.getValue(partie())==0 ? 9/16.0 : -1;}
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            return dev.behemothmoon.val.ValSeat.use(joueur,l,origine(p,s));
        }
    }
'''
KEYS = [
    ("dire(joueur,NOMS[i])", 'dire(joueur,"signe."+i)'),
    ('"Un treuil ou un signal de redstone commande la grille."', '"grille"'),
    ('"Le verrou résiste. Le codex indique l’ordre des trois signes."', '"verrou"'),
    ('"Passage ouvert pendant huit secondes."', '"passage"'),
    ('"Face à l’œil, lis de gauche à droite. Les crocs précèdent l’œil. La lance ferme la marche."', '"codex"'),
    ('dire(joueur,"Portes de cellule à proximité • "+libres+" ouvertes sur "+n)', 'dire(joueur,"registre",libres,n)'),
    ('"Route du large"', '"large"'), ('"Route côtière"', '"cote"'),
]


def java(path):
    s = open(path, encoding="utf-8").read()
    for a, b in KEYS:
        s = s.replace(a, b)
    s = s.replace('''    private static void dire(Player p,String texte) {
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(texte),true);''', '''    private static void dire(Player p,String cle,Object... valeurs) {
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.legion."+cle,valeurs),true);''')
    s = s.replace('static final String[] NOMS = {"Vide","Crocs","Œil","Lance"};\n', "")
    seats = {"chaise": ("siege", "8/16.0"), "tabouret": ("pouf", "8.6/16"), "pouf": ("pouf", "6.5/16"), "banc": ("banc", "8/16.0")}
    n = 0
    for k, (vol, h) in seats.items():
        s, m = re.subn(r'definir\("%s", \(\) -> new Oriente\("%s",(materiau\([^)]*\))\)\);' % (k, vol), r'definir("%s", () -> new Assis("%s",\1,%s));' % (k, vol, h), s); n += m
    s, m = re.subn(r'definir\("siege", \(\) -> new DoubleHauteur\("banc",(materiau\([^)]*\))\)\);', r'definir("siege", () -> new Trone(\1));', s)
    add = SEAT + (THRONE if m else "")
    s = s.replace("private static final class DoubleHauteur", "private static class DoubleHauteur")
    i = s.rindex("}")
    s = s[:i] + add + "\n    /** Every item of the pack, in catalogue order (the creative tab). */\n    public static java.util.Collection<RegistryObject<Item>> objets() {return OBJETS.getEntries();}\n}\n"
    print(os.path.basename(path), "seats", n + m, "literals left", len(re.findall(r'dire\(joueur,"[A-ZÀ-Ý]', s)))
    open(path, "w", encoding="utf-8").write(s)


for d in sys.argv[1:4]:
    k = 0
    for base, _, files in os.walk(d):
        for f in files:
            src = os.path.join(base, f); rel = os.path.relpath(src, d); dst = os.path.join(MAIN, rel)
            if rel.endswith("lang/fr_fr.json"):
                continue                      # the names come from tools/v235/noms.py, in three languages
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            if "tags/blocks/mineable" in rel and os.path.exists(dst):
                a, b = json.load(open(dst)), json.load(open(src))
                a["values"] += [v for v in b["values"] if v not in a["values"]]
                json.dump(a, open(dst, "w"), indent=2)
            else:
                shutil.copyfile(src, dst)
            k += 1
            if rel.endswith(".java"):
                java(dst)
    print(d, k, "files")
