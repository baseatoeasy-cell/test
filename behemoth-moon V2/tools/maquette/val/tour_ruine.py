"""Tour en ruine : un jade a poussé au milieu et la tient debout."""
from val.petites import *
s = Maison(773); C = 5; R0 = 5.2; s.g = BAS
mur = lambda *a: s.R.choices(['lunar_stone_bricks','cracked_lunar_stone_bricks','cobbled_lunar_stone','jade_moss'],[4,4,3,1])[0]
def haut(x,z):
    """la hauteur qui reste : haute au nord-ouest, éventrée au sud-est"""
    a = math.atan2(z-C, x-C); return max(1, round(7.5+5*math.cos(a+2.3)+1.3*math.sin(a*5)))
for x in range(0,11):
    for z in range(0,11):
        d = math.hypot(x-C,z-C)
        if d < R0+.35:
            s.p(x,-1,z,'cobbled_lunar_stone'); s.p(x,0,z,s.R.choice(['val_pave','cobbled_lunar_stone','selenian_grass_block','jade_moss','selenian_grass_block']) if d < R0-.7 else 'lunar_stone_bricks')
        if R0-.72 <= d < R0+.35: s.boite(x,1,z,x,haut(x,z),z,mur)
# la porte, au sud ; une arche encore debout
s.vide(C-0,1,9,C,3,10); s.vide(C-1,1,9,C+1,2,10); s.p(C-1,3,10,'lunar_stone_bricks'); s.p(C,3,10,'val_claveau') if 0 else s.p(C,3,10,'lunar_stone_bricks'); s.p(C+1,3,10,'lunar_stone_bricks'); s.p(C,4,10,'cracked_lunar_stone_bricks')
for x in (C-2,C+2): s.boite(x,1,10,x,3,10,'lunar_stone_bricks') if math.hypot(x-C,5) < R0+.35 else None
for x in (C-1,C,C+1): s.p(x,0,10,'val_pave'); s.p(x,0,9,'val_pave')
# ce qui reste de l'escalier, le long du mur : il mène à un palier d'où l'on voit loin
pts = [(1,6,'north'),(1,5,'north'),(1,4,'north')]
for k,(x,z,f) in enumerate(pts): s.vide(x,k+1,z,x,k+4,z); s.marche(x,k+1,z,'val_brique',f); s.boite(x,1,z,x,k,z,'lunar_stone_bricks') if k else None
for x,z in ((1,3),(2,3),(2,2)): s.vide(x,4,z,x,6,z); s.boite(x,1,z,x,3,z,'lunar_stone_bricks')
for k,(x,z) in enumerate(((3,2),(4,2),(5,2))): s.vide(x,4+k,z,x,7+k,z); s.boite(x,1,z,x,3+k,z,'lunar_stone_bricks'); s.marche(x,4+k,z,'val_brique','east')
for x,z in ((6,1),(7,1),(7,2),(6,2)): s.vide(x,7,z,x,9,z); s.p(x,6,z,'val_brique'); s.p(x,5,z,'lunar_stone_bricks')
s.p(7,1,1,'lunar_stone_bricks') if 0 else None
# le jade, un peu penché, ses racines dans les murs
s.g = JARDIN
s.log(C,3,C,C,3,C); s.log(C,6,C+1,C,6,C+1)
for y in range(0,9): s.log(C+(y > 5),y,C+(y > 2),C+(y > 5),y,C+(y > 2))
for x,z,a in ((4,5,'x'),(6,5,'x'),(7,5,'x'),(5,4,'z'),(8,5,'x'),(5,7,'z')): s.log(x,1 if (x,z) not in ((7,5),(8,5)) else 1,z,x,1,z,a)
_a = set(s.b)
for cx,cy,cz,r in ((6,11,6,3.6),(3,9,7,2.6),(8,9,4,2.6),(5,10,3,2.2)):
    for x in range(cx-4,cx+5):
        for y in range(cy-3,cy+4):
            for z in range(cz-4,cz+5):
                e = math.hypot(x-cx,(y-cy)/.62,z-cz)
                if e <= r and not (e > r-.8 and s.R.random() < .35) and (x,y,z) not in s.b and not (y < 10 and 5 <= x <= 8 and z <= 3): s.p(x,y,z,'jade_blossom_leaves' if s.R.random() < .2 else 'jade_leaves')
s.log(5,8,6,4,8,6,'x'); s.log(7,8,6,7,8,6,'x'); s.log(8,8,5,8,8,5,'z'); s.log(7,8,5,7,8,5,'x'); s.log(3,8,6,3,8,6,'x')
elaguer(s)
# pierres tombées
for x,z,h in ((12,9,1),(13,8,1),(11,11,2),(12,11,1),(14,10,1),(9,12,1),(12,5,1)): s.boite(x,1,z,x,h,z,mur)
s.p(11,3,11,'bloc_mousse_douce'); s.p(13,1,9,'jade_fern'); s.p(12,2,9,'tapis_mousse_douce')
# le coffre, sous le palier ; une veine de sélénite dans le mur
s.g = BAS; s.vide(2,1,3,2,2,3) if 0 else None; s.coffre(3,1,3,'south','ruine'); s.p(1,2,2,'selenite_ore') if (1,2,2) in s.b else None; s.p(8,2,2,'selenite_ore') if (8,2,2) in s.b else None; s.p(7,0,7,'jade_moss'); s.p(3,0,7,'jade_moss')
s.g = JARDIN
for x,z,f in ((3,7,'jade_fern'),(7,7,'moonbloom'),(4,3,'jade_fern'),(7,4,'starlace')):
    if (x,1,z) not in s.b: s.p(x,0,z,'jade_moss'); s.p(x,1,z,f)
s.pnj(11,3+1,11,'sonde_roche',-120,'veille',.4); s.pnj(4,1,8,'mousselet_des_corniches',160,'mousselet.pature',.4)
s.fleurs([(-1,4,'jade_fern'),(-1,6,'moonbloom'),(3,11,'jade_fern'),(7,11,'starpetal')])
globals().update(petite(s, 'Tour en ruine', fiche("Plus personne, depuis longtemps. Un Sonde-roche et un Mousselet s’en contentent.",
  "un jade a poussé au milieu. Ses racines sont dans les murs : c’est lui qui tient la tour, maintenant.", "une pierre vient de tomber ; le Sonde-roche a déjà le bec dessus.",
  "rien n’est dit sur ceux qui l’ont bâtie, ni sur ce qui l’a fait tomber."),
  (-2,-2,15,13), (5,1,15), CENTRE=(6,5), PIECES={'dedans': (4,1,8) if 0 else (5,1,8)}, BUTS={'coffre': (3,1,4), 'palier du haut': (7,7,1)}, rue=sentier([(5,10),(5,13)],(-2,-2,15,13))))
