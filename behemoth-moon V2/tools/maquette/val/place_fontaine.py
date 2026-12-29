"""Place à la fontaine : un dragon de jade au milieu d'un bassin rond."""
from val.places import *
s = Maison(503); s.g = BAS; rond(s, 10)
for x in range(-4,5):
    for z in range(-4,5):
        d = math.hypot(x,z)
        if d < 3.4: s.p(x,-1,z,'val_pave'); s.p(x,0,z,'eau')
        elif d < 4.5: s.p(x,0,z,'val_appareil'); s.p(x,1,z,'val_appareil_dalle',type='bottom')
for x in (-1,0,1):
    for z in (-1,0,1): s.p(x,0,z,'val_appareil'); s.p(x,-1,z,'val_pave')
s.p(0,1,0,'val_appareil'); s.p(0,2,0,'val_dragon',facing='south',part=0); s.p(0,3,0,'val_dragon',facing='south',part=1)
for x,z in ((1,1),(-1,1),(1,-1),(-1,-1)): s.p(x,1,z,'val_lampe_sel')
for x,z in ((2,1),(-2,-2),(-1,2)): s.p(x,1,z,'val_nenuphar') if s.b[x,0,z][0] == 'eau' else None
s.g = JARDIN
for sx in (-1,1):
    for sz in (-1,1): lampadaire(s, sx*6, sz*6); s.meuble(sx*6,1,sz*4,'val_banc','west' if sx > 0 else 'east') ; massif(s, *(sorted((sx*7,sx*8))[0], sorted((sz*6,sz*7))[0], sorted((sx*7,sx*8))[1], sorted((sz*6,sz*7))[1]))
etal(s, 0+5,-8,'south',('val_tuile','val_pierre'),['melon_lanterne','val_vase','bloc_mousse_douce']); etal(s, -5,-8,'south',('val_boiserie','val_brique'),['bloc_frondes_sechees','val_vase','melon_lanterne'])
s.pnj(5,1,-9,'val_habitant_jade_echarpe',0); s.pnj(3,1,6,'val_habitant_turquoise',160); s.pnj(-5,1,1,'val_enfant_turquoise',90)
globals().update(module_place(s, 10, 'Place à la fontaine', "On y remplit sa cruche, on y attend quelqu’un, on y vend ce qui reste de la récolte.", "le dragon de jade tourné vers le sud, poli par les mains.", "un enfant a fait le tour du bassin sans tomber.", {'place': (0,1,7), 'étal': (5,1,-6)}))
