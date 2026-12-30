"""Ferme brûlée par la Légion, près de la frontière. Quelqu'un est revenu planter."""
from val.petites import *
s = Maison(797); s.g = BAS
cendre = lambda *a: s.R.choices(['scorched_rock','selenian_soil','selenian_path','selenian_grass_block'],[3,4,3,1])[0]
for x in range(-3,17):
    for z in range(-3,13):
        d = math.hypot((x-6)/9.5,(z-4)/7.5)+s.R.random()*.3
        if d < 1: s.p(x,0,z,cendre())
# les murs : pierre noircie, de plus en plus basse vers l'est
H = lambda x,z: max(1, round(4.2-x*.27+1.1*math.sin(x*1.7+z*2.3)))
noir = lambda *a: s.R.choices(['cracked_lunar_stone_bricks','lunar_stone_bricks','deep_lunar_stone_bricks','cobbled_deep_lunar_stone'],[3,2,3,2])[0]
for x in range(0,12):
    for z in range(0,8):
        s.p(x,-1,z,'cobbled_lunar_stone')
        if x in (0,11) or z in (0,7): s.p(x,0,z,'lunar_stone_bricks'); s.boite(x,1,z,x,min(4,H(x,z)),z,noir)
        else: s.p(x,0,z,s.R.choice(['charred_planks','charred_planks','val_boiserie','scorched_rock']))
s.vide(4,1,7,4,3,7); s.p(4,0,7,'val_pave'); s.boite(3,1,7,3,3,7,noir); s.boite(5,1,7,5,3,7,noir); s.log(3,4,7,5,4,7,'x','charred_log')
s.vide(8,1,0,9,3,0); s.vide(11,1,3,11,3,4)
# charpente calcinée : les fermes de l'ouest tiennent encore
s.g = TOIT
for x in range(0,7):
    for k in range(4):                                                  # un chevron sur deux, puis plus rien
        tuile = x < 3 and k < 3 and (x+k) % 4 != 3
        if x in (0,2) or tuile: s.marche(x,4+k,k-1+1 if 0 else k,'val_tuile' if tuile and x != 2 else 'charred','south') if not (x == 4 and k == 1) else s.p(x,4+k,k,'charred_log',axis='z')
        if x in (0,2): s.marche(x,4+k,7-k,'charred','north')
s.log(0,8,3,5,8,3,'x','charred_log') if 0 else None
s.log(0,7,3,5,7,3,'x','charred_log'); s.log(0,7,4,3,7,4,'x','charred_log')
s.g = BAS; s.log(6,1,2,9,1,2,'x','charred_log'); s.log(9,1,5,9,2,5,'y','charred_log'); s.p(10,1,1,'cobbled_deep_lunar_stone'); s.p(6,1,3,'charred_planks') if 0 else None
# la cheminée, elle, n'a pas bougé
s.boite(-1,1,3,-1,8,4,s.pierre); s.boite(0,1,3,0,5,4,s.pierre); s.p(0,1,3,'val_pave') if 0 else None
# l'étendard : on sait qui est passé
s.g = JARDIN
for y in (0,1): s.p(13,1+y,9,'legion_banniere_chef',facing='south',part=y)
# ce qui a échappé au feu
s.g = BAS; s.coffre(1,1,1,'south','maison'); s.p(1,1,6,'val_tonneau'); s.p(2,1,6,'val_vase')
# celui qui est revenu : une toile, un lit, un feu, et des pousses
s.g = JARDIN
for x,z in ((-3,8),(-3,11)): s.boite(x,1,z,x,2,z,'jade_fence')
s.boite(-3,3,8,-3,3,11,'jade_fence'); s.boite(-2,3,8,-1,3,11,'jade_slab',type='bottom') if 0 else None
for z in (8,9,10,11): s.p(-2,3,z,'val_auvent',facing='east',toile='ilun') if 0 else None
for x in range(4,12): s.p(x,0,11,'selenian_farmland',moisture=7); s.p(x,1,11,f'orge_ilun_culture[age={s.R.choice([1,2,2,3])}]'); s.p(x,0,10,'selenian_path')
s.p(3,0,11,'selenian_grass_block'); s.p(3,1,11,'jade_sapling'); s.p(12,0,11,'val_pave'); s.p(12,1,11,'val_lampe_miel'); s.p(5,1,9,'val_vase')
s.b = {q: v for q, v in s.b.items() if not (q[0] == -3 and q[1] > 0)}
s.pnj(8,1,10,'val_cultivateur_ivoire_echarpe',-20,'repos',.4)
s.p(-2,1,9,'feu_val',facing='south',lit=True); s.meuble(-2,1,11,'val_banc','north')
globals().update(petite(s, 'Ferme brûlée', fiche("Une famille y vivait. La Légion est passée.",
  "devant les murs noirs, un rang d’orge vient de lever et un jeune jade est planté. Quelqu’un est revenu.", "il arrosait. Il n’a pas encore touché à l’étendard.",
  "à montrer à Alexandre : la Légion brûle des fermes du Val, près de la frontière. C’est une structure des deux peuples ; aucun texte écrit."),
  (-4,-4,17,13), (4,1,15), CENTRE=(6,4), PIECES={'dedans': (4,1,5)}, BUTS={'coffre': (1,1,2), 'pousses': (6,1,10), 'feu': (-1,1,10)}, rue=sentier([(4,8),(2,11),(3,13)],(-4,-4,17,13))))
