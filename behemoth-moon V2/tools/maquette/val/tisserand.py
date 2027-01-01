"""Maison du tisserand de jade."""
from val.style import *
TITRE, SOUS, METIER = 'Maison du tisserand', 'Le tisserand de jade', 'tisserand'
FICHE = fiche("Un tisserand de jade. Il cultive ses fleurs à teinture, rince ses étoffes au bassin, les monte par l’escalier de pierre et les fait sécher dans la galerie. Il tisse à l’étage, sous la verrière, et vend au comptoir de la rue.",
  "les étoffes qui sèchent au-dessus de la rue.", "il a cueilli une fleur violette et laissé le portillon du jardin ouvert.")
s = Maison(29); F = 4; pierre, clair, log = s.pierre, s.clair, s.log
def ogive(x,y,z,f): s.p(x,y,z,'val_ogive',facing=f)
# -------------------------------------------------------------- bas
s.g = BAS
s.murs(0,0,8,8,1,3,pierre,((0,0),(8,0),(0,8),(8,8),(3,8)),'val_boiserie')
s.murs(9,1,15,4,1,3,lambda *q: pierre(*q) if q[1] == 1 else 'val_brique',((15,1),(15,4)),'val_boiserie')
s.boite(9,-3,5,15,-1,7,'cobbled_lunar_stone'); s.boite(9,0,5,15,0,7,'val_pave'); log(15,1,7,15,3,7)
s.vide(9,1,2,9,3,3); s.boite(9,0,2,9,0,3,'val_boiserie')                                 # la réserve s'ouvre sur la maison
s.p(9,3,7,'val_arche',facing='south'); s.p(14,3,7,'val_arche',facing='north')
s.entree(1,1,8,'south'); s.p(2,1,8,'lunar_stone_bricks'); ogive(2,2,8,'south')
s.vide(5,2,8,6,3,8); s.BAIES += [(5,2,8),(6,2,8),(5,3,8),(6,3,8)]
for x in (5,6): s.p(x,1,9,'jade_trapdoor',facing='south',half='top',open=False)
for x in (4,7):
    for y in (2,3): s.volet(x,y,9,'south')
s.p(5,2,9,'tapis_mousse_douce'); s.p(6,2,9,'val_tapis_ilun',facing='south')
s.entree(6,1,0,'north')
for x in (5,6,7): s.marche(x,3,-1,'val_tuile','south')
for x in (5,7): s.p(x,2,-1,'val_arche',facing='east')
s.fenetre(0,2,2,'west'); ogive(12,2,4,'south'); ogive(15,2,2,'east'); s.porte(10,1,4,'north')
s.entree(8,1,2,'east',haut=False); s.p(8,3,2,'lunar_stone_bricks')
for z,h in ((6,2),(7,2)): s.boite(-1,1,z,-1,h,z,'jade_log',axis='x'); s.p(-1,3,z,'jade_slab',type='bottom')
# -------------------------------------------------------------- étage
s.g = ETAGE
s.plancher(0,0,8,8,F); s.plancher(9,1,15,7,F,'jade_planks'); s.plancher(3,9,8,9,F)
s.murs(0,0,8,8,5,7,clair,((0,0),(4,0),(8,0),(0,4),(0,8),(8,4),(8,8)))
log(0,F,0,8,F,0,'x'); log(0,F,1,0,F,8,'z'); log(8,F,1,8,F,8,'z'); log(0,F,8,2,F,8,'x'); log(3,F,9,8,F,9,'x')
log(9,F,7,15,F,7,'x'); log(9,F,1,15,F,1,'x'); log(15,F,2,15,F,6,'z')
s.vide(4,5,8,7,7,8); s.boite(3,5,9,8,7,9,clair); log(3,5,9,3,7,9); log(8,5,9,8,7,9); s.boite(3,5,8,3,7,8,clair)
for x in range(0,9): s.colonnes[x,9] = clair; s.colonnes.pop((x,8), None)
s.verriere(4,5,9,'south')
log(0,8,9,8,8,9,'x'); log(0,8,0,8,8,0,'x'); log(1,8,4,7,8,4,'x')
for x in (3,8): s.p(x,3,9,'val_arche',facing='west')
s.boite(0,F,9,2,F,9,'jade_planks')                                                      # balcon
for x in (0,1,2): s.marche(x,F,10,'jade','north',True); s.p(x,8,8,'jade_planks')
s.p(0,3,9,'val_arche',facing='west')
s.porte(1,5,8,'north','right'); ogive(2,6,8,'south'); log(0,5,9,0,7,9); s.p(0,5,10,'jade_fence')
for x,f in ((1,'dawn_tulip'),(2,'lunar_lily')): s.p(x,5,10,'selenian_grass_block'); s.p(x,6,10,f); s.volet(x,5,11,'south')
for z in (2,6): s.fenetre(0,6,z,'west')
s.fenetre(2,6,0,'north'); s.fenetre(6,6,0,'north')
for x,z in ((15,7),(15,1),(9,1)): log(x,5,z,x,7,z)                                       # galerie
for z in (1,7): log(9,8,z,15,8,z,'x')
log(15,8,2,15,8,6,'z'); log(12,8,2,12,8,6,'z'); log(9,8,4,11,8,4,'x'); log(13,8,4,14,8,4,'x')
for x in range(9,15): s.p(x,5,7,'jade_fence')
for y in (6,7): s.p(12,y,7,'jade_fence'); s.p(15,y,4,'jade_fence')
for z in range(2,7): s.p(15,5,z,'jade_fence')
for x in (11,12,13,14): s.p(x,5,1,'val_pierre'); s.p(x,6,1,'jade_fence'); s.p(x,7,1,'jade_fence')
s.porte(8,5,5,'west')
# -------------------------------------------------------------- escalier de pierre
s.g = BAS
for i,x in enumerate((14,13,12,11)): s.boite(x,-1,0,x,i,0,pierre); s.marche(x,1+i,0,'val_appareil','west')
s.boite(9,F,-1,10,F,0,'jade_planks'); log(9,1,-1,9,3,-1); s.p(9,0,-1,'cobbled_lunar_stone'); s.p(10,3,-1,'val_arche',facing='south')
for q in ((9,-1),(10,-1),(9,0)): s.p(q[0],5,q[1],'jade_fence')
log(10,1,0,10,2,0,'z'); s.p(9,1,0,'jade_log',axis='z')
# -------------------------------------------------------------- toits
s.toit(prisme(-1,-1,9,10,7,[1,2,2,1]), prisme(4,0,16,8,8,axe='x',bouts=(False,True)))
s.g = TOIT
for z in (-1,10):
    for c,f in ((-1,'west'),(1,'east')):
        for d,y in ((4,7),(3,8),(2,10),(1,12)):
            if (4+c*d,y,z) not in s.b: s.marche(4+c*d,y,z,'val_brique',f,True)
for c,f in ((-1,'north'),(1,'south')):
    for d,y in ((3,8),(2,9),(1,10)): s.marche(16,y,4+c*d,'val_brique',f,True)
s.p(4,14,10,'val_fleuron'); s.p(16,12,4,'val_fleuron')
for x,y,z in ((11,9,7),(12,9,7),(12,10,6)): s.marche(x,y,z,'jade','north')               # la réparation
s.g = ETAGE
for z,f in ((9,'south'),(0,'north')): log(4,11,z,4,12,z); ogive(4,9,z,f); ogive(4,10,z,f)
log(4,12,10,4,12,11,'z'); s.lampe(4,11,11); log(15,9,4,15,10,4)
s.g = BAS; s.boite(-1,-1,3,-1,4,5,pierre); s.g = ETAGE; s.boite(-1,5,3,-1,6,5,'val_brique')
s.marche(-1,7,3,'val_brique','south'); s.marche(-1,7,5,'val_brique','north'); s.cheminee(-1,4,7,13); s.perce |= {(-1,7,3),(-1,7,5)}
# -------------------------------------------------------------- dedans, en bas : la salle et la boutique
s.g = BAS
s.escalier(5,1,1,'west')
s.p(3,1,1,'val_tonneau'); s.p(2,1,1,'val_caisse'); s.p(2,2,1,'bloc_frondes_sechees')
s.boite(0,1,3,0,2,5,'val_brique'); s.p(0,1,4,'feu_val',facing='east',lit=True); s.boite(0,3,3,0,3,5,'val_brique')
s.p(1,3,4,'val_corniche',facing='west'); s.p(1,0,4,'val_pave'); s.p(1,1,3,'val_vase')
s.tablee(3,1,4,'south',('east','south'))
s.boite(2,1,5,2,1,6,'val_tapis_jardin',facing='east')
for z,g in ((4,'etoffes'),(5,'etoffes'),(6,'pots')): s.etagere(7,2,z,'west',g)
s.p(7,1,4,'val_buffet',facing='west'); s.p(7,1,5,'bloc_mousse_douce'); s.p(7,1,6,'bloc_mousse_douce'); s.p(7,2,7,'val_tapis_ilun',facing='south'); s.p(7,1,7,'val_caisse')
s.p(3,1,7,'val_buffet',facing='north'); s.p(3,2,7,'val_vase'); s.etagere(3,3,7,'north','vaisselle') if 0 else None
s.lampe(4,3,4); s.lampe(6,3,6)
# réserve : teintures et ballots
for x,g in ((10,'pots'),(11,'pots'),(13,'etoffes'),(14,'bocaux')): s.etagere(x,2,2,'south',g)
s.p(14,1,2,'val_tonneau'); s.p(13,1,2,'val_tonneau'); s.p(14,1,3,'val_caisse'); s.p(11,1,2,'bloc_frondes_sechees'); s.p(10,1,2,'bloc_mousse_douce'); s.lampe(12,3,3)
# dedans, en haut : l'atelier sous la verrière et le coin nuit
s.g = ETAGE
s.p(5,5,7,'metier_jade',facing='north'); s.pnj(5,5,6,'val_tisserand_jade',0,'travail',.6)
s.p(7,5,8,'val_caisse'); s.p(7,6,8,'bloc_mousse_douce'); s.p(4,5,8,'val_vase'); s.etagere(7,6,3,'west','pots'); s.p(7,5,3,'val_buffet',facing='west'); s.p(7,5,2,'val_tonneau'); s.etagere(7,6,2,'west','bocaux')
s.lit(1,5,3,'north'); s.p(1,5,5,'val_buffet',facing='east'); s.p(1,6,5,'val_lampe_miel')
s.p(2,5,3,'val_tapis_ilun',facing='east'); s.p(2,5,4,'val_tapis_ilun',facing='east'); s.p(4,5,5,'val_tapis_jardin',facing='south'); s.p(5,5,5,'val_tapis_jardin',facing='south'); s.p(6,5,5,'val_tapis_jardin',facing='south')
s.tenture(3,6,1,'ilun','south') if 0 else None
s.etoffe(3,7,4,'violet','south',2); s.lampe(5,7,4); s.lampe(2,7,4)
# galerie : tout ce qui sèche
for x,c,n in ((10,'ilun',2),(11,'miel',2),(13,'violet',2),(14,'jade',2)): s.etoffe(x,7,7,c,'south',n)
for x,c,n in ((10,'violet',3),(13,'ecru',3),(14,'miel',2)): s.etoffe(x,7,4,c,'south',n)
for z,c in ((3,'jade'),(5,'ilun')): s.etoffe(15,7,z,c,'east',2)
for x,t in ((9,'jardin'),(14,'ilun')): s.tenture(x,4,8,t,'south')
s.p(12,5,2,'val_caisse'); s.p(13,5,2,'bloc_frondes_sechees'); s.p(14,5,6,'val_banc',facing='west'); s.lampe(12,7,3)
# -------------------------------------------------------------- dehors
s.g = JARDIN
s.lampe(11,3,6); s.p(14,1,5,'bloc_frondes_sechees'); s.p(13,1,5,'bloc_mousse_douce'); s.p(14,1,6,'val_caisse'); s.p(14,2,5,'bloc_mousse_douce')
s.p(1,1,9,'val_passage',facing='south'); s.p(9,1,6,'val_banc',facing='east')
for x,z,f in ((-1,8,'jade_fern'),(-1,9,'dawn_tulip'),(3,10,'jade_bell'),(4,10,'starpetal'),(8,10,'selenite_rose'),(8,9,'jade_fern'),(16,8,'jade_fern'),(16,5,'dawn_tulip'),(16,3,'lunar_lily'),(16,2,'jade_fern'),(-1,2,'selenite_rose'),(-2,4,'jade_fern'),(-2,5,'dawn_tulip')): s.p(x,1,z,f)
s.potence(9,12,'west')
for z,f in ((-4,'jade_bell'),(-6,'dawn_tulip'),(-8,'lunar_lily')):
    for x in range(0,6):
        nu = z == -4 and x > 3; s.p(x,0,z,'selenian_soil' if nu else 'selenian_grass_block')
        if not nu and (x,z) != (2,-8): s.p(x,1,z,f)
    for x in range(-1,7): s.p(x,0,z+1,'selenian_path')
for z in range(-9,0): s.p(6,0,z,'selenian_path')
s.boite(6,0,-2,17,0,-1,'selenian_path'); s.boite(15,0,0,17,0,0,'selenian_path'); s.p(9,0,-1,'cobbled_lunar_stone')
s.bassin(11,-6,15,-4); s.boite(10,0,-3,16,0,-3,'val_pave'); s.boite(10,0,-6,10,0,-4,'val_pave')
s.p(10,1,-4,'val_tonneau'); s.p(10,1,-5,'bloc_mousse_douce')
for x in (11,15): s.boite(x,1,-9,x,3,-9,'jade_fence')
s.boite(12,3,-9,14,3,-9,'jade_fence')
for x,c in ((12,'ilun'),(13,'miel'),(14,'violet')): s.etoffe(x,2,-9,c,'south',2)
s.p(8,1,-4,'val_banc',facing='west'); s.pnj(3,1,-7,'val_habitant_ivoire',200)
s.cloture(-3,-11,18,1,sauf=[(18,-1)]+[(x,1) for x in range(0,16)]); s.portillon(18,-1,'east')
for x,z in ((-3,-11),(18,-11)): s.p(x,2,z,'firefly_jar',hanging=False)
s.garnir(10,2,14,3,1,coffre='tisserand')
# les murs encore nus
s.garnir(1,1,7,7,1,'salle',.6); s.garnir(1,1,7,7,5,'chambre',.5)
BAT = s.fini(); PARCELLE = (-3,-11,18,12); DEPART = (1,1,13)
_r = rue([(1,9),(6,10),(12,8)], PARCELLE)
def sol(h):
    o = _r(h)
    for x in range(9,16): o[x,8] = 'val_pave'
    for x in (19,20,21): o[x,-1] = 'selenian_path'
    return o
rue = sol
DEDANS = [(0,0,0,8,3,8),(0,F,0,8,16,8),(3,F,9,8,16,9),(9,0,1,15,3,4)]; OUVERT = [(9,F,1,15,16,7),(9,0,5,15,3,7),(0,F,9,2,16,10)]; BAIES = s.BAIES; ENCLOS = {'jardin': (2,1,-3)}
PIECES = {'salle': (4,1,5), 'réserve': (11,1,3), 'atelier': (5,5,5), 'coin nuit': (2,5,4), 'balcon': (1,5,9), 'galerie': (11,5,3)}
BUTS = {"porte d'entrée": (1,1,8), 'porte du jardin': (6,1,0), 'porche': (12,1,6), "haut de l'escalier": (10,5,0), 'bassin': (10,1,-3), 'étendoir': (13,1,-8), 'rang 2': (2,1,-5)}
PAR_DEHORS = {"haut de l'escalier": (10,5,0), 'bassin': (10,1,-3)}
