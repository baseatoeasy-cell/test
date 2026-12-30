"""Cercle de pierres chantantes."""
from val.petites import *
s = Maison(727); s.g = JARDIN; R0 = 6
for x in range(-8,9):
    for z in range(-8,9):
        d = math.hypot(x,z)
        if d < 1.5: s.p(x,0,z,'val_pave')
        elif 5.2 < d < 6.9: s.p(x,0,z,s.R.choice(['jade_moss','jade_moss','selenian_grass_block','bloc_mousse_douce']))
        elif 2.4 < d < 3.4: s.p(x,0,z,s.R.choice(['cobbled_lunar_stone','jade_moss','selenian_path']))
s.p(0,0,0,'val_rosace'); s.p(0,1,0,'val_socle'); s.p(0,2,0,'lumen_crystal')
N = 9; H = (6,4,7,5,3,None,6,4,5)
for k,h in enumerate(H):
    a = k*2*math.pi/N+.35; u,v = R0*math.sin(a), R0*math.cos(a+math.pi); x,z = round(u), round(v)
    if h is None: chute = (x,z); continue
    tx,tz = (1 if x <= 0 else -1, 0) if abs(z) >= abs(x) else (0, 1 if z <= 0 else -1)          # une dalle dressée : deux blocs de large, le haut cassé
    roc = lambda *q: s.R.choice(['lunar_stone','lunar_stone','lunar_stone','cobbled_lunar_stone'])
    for q in ((x,z),(x+tx,z+tz)): s.p(q[0],0,q[1],'cobbled_lunar_stone'); s.p(q[0],-1,q[1],'lunar_stone')
    s.boite(x,1,z,x,h,z,roc); s.boite(x+tx,1,z+tz,x+tx,h-1-k%2,z+tz,roc); s.p(x,2+k%2,z,'selenite_ore'); s.p(x+tx,h-2-k%2,z+tz,'selenite_ore') if h > 4 else None
# celle qui est tombée, tournée vers le centre
x,z = chute
for i,(a,b) in enumerate(((x,z),(x+1,z-1) if 0 else (x+1,z),(x+2,z),(x+3,z))): s.p(a,1,b,'selenite_ore' if i == 1 else 'lunar_stone')
s.p(x,1,z+1,'bloc_mousse_douce'); s.p(x+1,1,z+1,'jade_fern'); s.p(x+1,0,z+1,'jade_moss')
s.pnj(x+2,1,z+2,'val_accordeur_turquoise',180,'repos',.4)
for a,b in ((2,-3),(-3,1),(3,3),(-1,4),(-4,-3)): s.p(a,0,b,'selenian_grass_block'); s.p(a,1,b,s.R.choice(['moonbloom','starlace','lunar_lily']))
globals().update(petite(s, 'Cercle des pierres chantantes', fiche("Personne. Au village on dit seulement que les pierres étaient là avant.",
  "la pierre couchée. Les autres sonnent quand le vent passe ; c’est pourtant celle-là que l’accordeur vient écouter.", "l’accordeur a posé l’oreille contre elle, et il n’a pas bougé depuis.",
  "à montrer à Alexandre : personne ne dit qui les a dressées. Rien n’est affirmé, à lui de décider si un texte en parle."),
  (-9,-9,9,9), (0,1,11), PIECES={'centre': (0,1,2)}, BUTS={'pierre couchée': (chute[0]+1,1,chute[1]+2)}, rue=sentier([(0,2),(1,9)],(-9,-9,9,9))))
