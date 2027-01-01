"""Lumière et boîtes de collision des blocs, lues dans le code Java du mod (Val, Légion, Croissant, meubles)."""
import re, os
ICI = os.path.dirname(os.path.realpath(__file__)); JAVA = os.path.join(ICI, '../../src/main/java/dev/behemothmoon/')
LUM, COLL, ORIENTE = {}, {}, {}
def num(s): return [eval(v) for v in s.split(',')]
def architecture(f, pre):
    t = open(JAVA+f).read(); V = {}
    for noms, corps in re.findall(r'case ((?:"\w+"(?:, ?)?)+) -> (.*?);\n', t[t.index('VoxelShape volume('):]):
        b = [(o == 'boite(d,', tuple(num(c))) for o, c in re.findall(r'(boite\(d,|Block\.box\()([\d., -]+)\)', corps)]
        for n in re.findall(r'"(\w+)"', noms):
            if b: V[n] = b
    if 'rive' in V and 'angle' in V: V['angle'] = V['rive']+V['angle']
    for i, forme, reste in re.findall(r'definir\("(\w+)", \(\) -> new \w+\((.*?)(materiau\(.*)\);', t):
        n = pre+i; q = re.findall(r'"(\w+)"', forme); l = int(re.search(r'materiau\("\w+",(\d+)', reste)[1])
        if l: LUM[n] = l
        if 'noCollission' in reste: COLL[n] = []
        elif q and q[-1] in V: COLL[n] = [c for _, c in V[q[-1]]]; ORIENTE[n] = any(o for o, _ in V[q[-1]])
architecture('val/ArchitectureVal.java', 'val_'); architecture('legion/ArchitectureLegion.java', 'legion_'); architecture('croissant/ArchitectureCroissant.java', 'croissant_')
for i, b, l in re.findall(r'add\("(\w+)", Block\.box\(([^)]*)\), (\d+)', open(JAVA+'val/Meubles.java').read()): COLL[i] = [tuple(num(b))]; LUM[i] = int(l)
for i, h in re.findall(r'[A-Z]+\("(\w+)", (\d+), [\d.]+\)', open(JAVA+'val/ValInnBlocks.java').read()): COLL[i] = [(0,0,0,16,int(h),16)]
COLL['tabouret_val'] = [(2.5,0,2.5,13.5,9,13.5)]
for i, b in re.findall(r'new Desk\([^"]*"(\w+)".*?new Box\(([^)]*)\)', open(JAVA+'val/ValStations.java').read()): COLL.setdefault(i, [tuple(num(b))])
POSTES = {i: j.lower() for j, i in re.findall(r'Job\.(\w+), "(\w+)"', open(JAVA+'val/ValStations.java').read())}
for i, l, h, a, b in re.findall(r'poste\(new Fiche\("(\w+)", (\d), ([\d.]+), (\d+), (\d+)', open(JAVA+'croissant/EscalePostes.java').read()): COLL[i] = [(0 if l == '2' else 1, 0, int(a), 16 if l == '2' else 15, float(h), int(b))]; ORIENTE[i] = True
POSTES.update({i: j.lower() for j, i in re.findall(r'([A-Z]+)\("(\w+)"\)[,;]', open(JAVA+'croissant/Escales.java').read())}); LUM['marmite_des_escales'] = 7
for i in ('jade', 'crescent', 'charred'): COLL[i+'_chest'] = [(1,0,1,15,14,15)]
LUM.update(jade_blossom_leaves=10, jade_door=5, jade_trapdoor=4, firefly_jar=14, jade_moss=3, crescent_moss=3, lumen_crystal=12, jade_vines=3, violet_vines=3, moonbloom=6, starpetal=3, starlace=2, selenite_rose=7, moon_lantern=11,
           crescent_door=5, crescent_trapdoor=4, charred_door=5, charred_trapdoor=4, enclume_selenite=0, fumoir_de_campagne=13, lumen_frond=9, melon_lanterne=4)
