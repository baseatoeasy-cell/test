"""v2.44.0 (Alexandre, 27/12): what is added must never stand in the way of the tiers or of the quests. Behemoon comes after them, so nothing of
another mod may be taken away or changed by ours: no recipe, loot table or advancement written under another mod's name, no recipe
removed, no recipe of ours that takes the place of another's, and no recipe of another mod's thing without something of Behemoon
in it (it would be a short cut on the way there). Run by the build; it fails with the list."""
import json, os, re, sys
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main'); D = os.path.join(R, 'resources', 'data'); M = 'behemothmoon'; bad = []
for n in os.listdir(D):
    if n in (M, 'forge', 'curios'): continue
    for k in ('recipes', 'loot_tables', 'advancements', 'loot_modifiers'):
        for d, _, f in os.walk(os.path.join(D, n, k)): bad += [f'{n}/{k}/{x}: written under another name' for x in f]
for d, _, f in os.walk(os.path.join(R, 'java')):
    for x in f:
        s = open(os.path.join(d, x), encoding='utf-8').read() if x.endswith('.java') else ''
        if 'replaceRecipes(' in s: bad.append(x + ': recipes are taken away')
def things(o, out):
    if isinstance(o, dict):
        for k, v in o.items():
            if k in ('item', 'tag', 'id', 'block', 'gas', 'slurry', 'type') and isinstance(v, str): out.append(v)
            things(v, out)
    elif isinstance(o, list): [things(v, out) for v in o]
    return out
OUR = re.compile(r'behemothmoon|lunar_silver|sanguinite|selenite|heliorite|lunar_coal|valcorne|drake_de_vesh|lava_golem|behemoon'); n = 0
for d, _, f in os.walk(os.path.join(D, M, 'recipes')):
    for x in f:
        o = json.load(open(os.path.join(d, x), encoding='utf-8')); outs = [o[k] for k in ('result', 'results', 'output', 'mainOutput', 'secondaryOutput') if k in o]; inn = {k: v for k, v in o.items() if k not in ('result', 'results', 'output', 'mainOutput', 'secondaryOutput', 'conditions')}
        given = [v for v in things(outs, [v for v in outs if isinstance(v, str)]) if ':' in v]; n += 1
        if given and not any(OUR.search(v) for v in given) and not any(OUR.search(v) for v in things(inn, []) + [json.dumps(inn)]): bad.append(f'{x}: gives {given} for nothing of Behemoon')
print(f'tiers and quests: {n} recipes read, {len(bad)} in the way'); print('\n'.join(bad)); sys.exit(bool(bad))
