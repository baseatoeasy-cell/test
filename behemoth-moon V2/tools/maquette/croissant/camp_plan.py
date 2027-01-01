"""Pièces du campement : chaque fonction rend un petit plan, entrée au sud (+z), y = 1 : posé sur le sol. poser() le tourne et le place."""
import re
from croissant.radeau_plan import F
from croissant.radeaux_plan import P as Base, V
TOIT, VOILE, VIE, GENS = 1, 2, 3, 4
TOUR = dict(north='east', east='south', south='west', west='north')
class P(Base):
    def tente(s, x, w, z0, z1, h, a, b, mur='nuit', fond=True):
        """toile à deux pentes, faîte du nord au sud ; w impair ; h : hauteur des murs ; a, b : couleurs des pans, du bas vers le faîte"""
        m = w//2; c = x+m
        for z in range(z0, z1+1):
            for i in range(m):
                k = a if i % 2 == 0 else b
                s.p(x+i, h+1+i, z, F(f'croissant_pente_{k}','west'), TOIT); s.p(x+w-1-i, h+1+i, z, F(f'croissant_pente_{k}','east'), TOIT)
            s.p(c, h+1+m, z, 'croissant_quai_dalle[type=bottom]', TOIT)
            for X, f in ((x,'west'), (x+w-1,'east')):
                for y in range(1, h+1): s.p(X, y, z, F(f'croissant_toile_{mur}', f, raccord=0), TOIT)
        if fond:
            for X in range(x+1, x+w-1):
                for y in range(1, h+1+min(X-x, x+w-1-X)): s.p(X, y, z0, F(f'croissant_toile_{mur}','north',raccord=0), TOIT)
    def mats(s, l, h):
        for x, z in l:
            for y in range(1, h+1): s.p(x, y, z, 'croissant_piquet', TOIT)
    def fini(s):
        for q, (k, g) in list(s.items()): s[q] = (k, g)
        return super().fini()
def tourner(b, n):
    for _ in range(n % 4):
        r = {}
        for (x, y, z), (k, g) in b.items():
            k = re.sub(r'facing=(\w+)', lambda m: 'facing='+TOUR[m[1]], k)
            k = re.sub(r'axis=([xz])', lambda m: 'axis='+('z' if m[1] == 'x' else 'x'), k)
            k = re.sub(r'yaw=(\d+)', lambda m: f'yaw={(int(m[1])+90) % 360}', k); r[-z, y, x] = (k, g)
        b = r
    return b
def poser(tout, b, x, z, n=0, y=0):
    for (a, j, c), v in tourner(b, n).items(): tout.p(a+x, j+y, c+z, *v)
# ---------------------------------------------------------------- tentes
def petite(a='nuit', b='marche', lits=1, extra=0):
    """5 × 4 : un ou deux couchages"""
    s = P(); s.tente(0, 5, 0, 3, 1, a, b)
    s.lit(1, 1, 'north', 1)
    if lits > 1: s.lit(3, 1, 'north', 1)
    else: s.p(3,1,1,F('croissant_fardeaux','west'),VIE); s.p(3,1,2,F(('croissant_pouf','croissant_astrolabe')[0],'west'),VIE)
    s.p(2,1,1,'croissant_meduse',VIE)
    for z in (2,3): s.p(2,1,z,F('croissant_couloir','south'),VIE)
    if extra: s.p(5,1,2,F('croissant_voiles','east'),VIE)
    return s
def grande():
    """9 × 6, murs de deux : la tente des cartes"""
    s = P(); s.tente(0, 9, 0, 5, 2, 'nuit', 'marche'); s.mats([(4,3)], 6)
    for x in (1,2,3,5,6,7): s.p(x, 3+min(x,8-x), 5, F('croissant_frange_nuit','south'), TOIT) if 0 else None
    s.deux('table_des_cartes', 3, 1, 1, 'south'); s.p(1,1,1,F('croissant_atlas','south'),VIE); s.p(2,1,1,F('croissant_atlas','south'),VIE); s.p(6,1,1,F('croissant_carte','south'),VIE); s.p(5,1,1,'croissant_meduse',VIE)
    s.lit(7, 1, 'north', 1); s.p(7,1,3,F('crescent_chest','west'),VIE); s.p(7,1,4,F('croissant_fardeaux','west'),VIE)
    s.p(1,1,3,F('croissant_pouf','east'),VIE); s.p(1,1,4,F('croissant_table','east'),VIE); s.p(1,2,4,F('croissant_pains','east'),VIE)
    for x, z in ((3,3),(3,4),(5,3),(5,4)): s.p(x,1,z,F('croissant_tapis','south'),VIE)
    s.p(4,1,5,F('croissant_couloir','south'),VIE); s.p(4,1,4,F('croissant_couloir','south'),VIE); s.p(4,5,2,'croissant_meduse_s',VIE)
    s.p(9,1,5,F('croissant_lunette','south'),VIE)
    return s
def cuisine():
    """auvent ouvert : la marmite, le comptoir, le poisson qui sèche"""
    s = P(); s.mats([(0,3),(6,3)], 2)
    for x in range(7):
        k = 'marche' if x % 2 == 0 else 'nuit'
        s.p(x,2,0,F('croissant_pente_'+k,'north'),TOIT); s.p(x,3,1,F('croissant_pente_'+k,'north'),TOIT); s.p(x,3,3,F('croissant_frange_'+k,'south'),TOIT); s.p(x,4,2,'croissant_quai_dalle[type=bottom]',TOIT)
        s.p(x,1,0,F('croissant_toile_nuit','north',raccord=0),TOIT)
    s.p(0,1,1,F('croissant_toile_nuit','west',raccord=0),TOIT); s.p(0,2,1,F('croissant_toile_nuit','west',raccord=0),TOIT)
    s.p(3,1,1,F('marmite_des_escales','south'),VIE); s.p(1,1,1,F('croissant_prunelles','south'),VIE); s.p(2,1,1,F('croissant_pains','south'),VIE); s.p(5,1,1,F('crescent_chest','south'),VIE); s.p(6,1,1,F('croissant_fardeaux','west'),VIE); s.p(4,1,1,F('croissant_poissons','south'),VIE)
    s.p(1,1,3,F('croissant_etal','south'),VIE); s.p(2,1,3,F('croissant_etal','south'),VIE); s.p(2,2,3,F('croissant_poissons','south'),VIE)
    s.p(5,3,2,'croissant_meduse_s',VIE); s.deux('etendoir_du_croissant', 7, 1, 1, 'east') if 0 else s.p(7,1,1,F('sechoir','east'),VIE)
    return s
def voilerie():
    """toit sur quatre mâts, ouvert de tous côtés : le voilier et sa toile"""
    s = P(); s.tente(0, 5, 0, 5, 0, 'marche', 'nuit', fond=False)
    r = {(x,y+2,z): v for (x,y,z), v in s.items()}; s.clear(); s.update(r); s.mats([(0,0),(4,0),(0,5),(4,5)], 2)
    for z in (0,5):                                                # pignons de toile
        for x, y in ((1,3),(2,3),(3,3),(2,4)): s.p(x,y,z,F('croissant_toile_marche','north' if z == 0 else 'south',raccord=0),TOIT)
    s.deux('table_du_voilier', 1, 1, 2, 'south'); s.p(3,1,1,F('croissant_voiles','south'),VIE); s.p(1,1,1,F('croissant_voiles','east'),VIE); s.p(4,1,2,F('croissant_voiles','west'),VIE)
    s.p(0,1,4,F('treuil_du_croissant','east'),VIE); s.p(4,1,4,F('croissant_banc','west'),VIE); s.p(2,4,3,'croissant_meduse_s',VIE)
    return s
def demontee():
    """l'armature nue d'une tente qu'on plie"""
    s = P(); s.mats([(0,0),(4,0),(0,3),(4,3)], 1)
    for z in (0,3):
        for y in (1,2,3): s.p(2,y,z,'croissant_piquet',TOIT)
    for z in range(4): s.p(2,4,z,'croissant_quai_dalle[type=bottom]',TOIT)
    s.p(1,1,1,F('croissant_voiles','south'),VIE); s.p(1,1,2,F('croissant_voiles','south'),VIE); s.p(3,1,2,F('croissant_fardeaux','west'),VIE); s.p(3,1,1,F('croissant_duvet','south'),VIE)
    return s
# ---------------------------------------------------------------- calèche : l'avant au nord, le marchepied au sud
def caleche(long=5, garnie='lits'):
    s = P(); L = long
    for z in range(-1, L):
        for x in range(3): s.p(x, 1, z, 'croissant_quai_dalle[type=top]', VIE)
    for z in range(L):
        for x, f in ((-1,'west'), (3,'east')):
            if z in (0,1) or z in (L-2,L-1): continue
            s.p(x, 2, z, F('croissant_ridelle', f), VIE)
        for x, f in ((-1,'west'), (3,'east')): s.p(x, 3, z, F('croissant_bache_flanc', f), TOIT)
        s.p(0,4,z,F('croissant_bache_courbe','west'),TOIT); s.p(2,4,z,F('croissant_bache_courbe','east'),TOIT); s.p(1,4,z,F('croissant_bache_dessus','west'),TOIT)
    for z in (0, L-2):                                             # roues : la case 0 est au nord côté ouest, au sud côté est
        for i in range(4):
            s.p(-1, 1+i//2, z+i%2, F('croissant_roue','west',part=i,pose='montee'), VIE); s.p(3, 1+i//2, z+1-i%2, F('croissant_roue','east',part=i,pose='montee'), VIE)
    s.p(1,2,-1,F('croissant_banc','north'),VIE); s.p(0,2,-1,'croissant_meduse',VIE); s.p(2,2,-1,F('croissant_fardeaux','north'),VIE)
    for x in (0,2): s.p(x,1,-2,F('croissant_brancard','north',bout='false'),VIE); s.p(x,1,-3,F('croissant_brancard','north',bout='true'),VIE)
    s.p(1,1,L,'croissant_quai_escalier[facing=north,half=bottom,shape=straight]',VIE)
    if garnie == 'lits':
        s.lit(0,1,'north',2); s.lit(2,1,'north',2); s.p(1,2,0,'croissant_meduse',VIE)
        for z in range(1,L): s.p(1,2,z,F('croissant_couloir','south'),VIE)
        s.p(0,2,3,F('croissant_voiles','east'),VIE); s.p(2,2,3,F('croissant_fardeaux','west'),VIE); s.p(2,2,0,F('croissant_atlas','south'),VIE); s.p(0,2,0,F('croissant_prunelles','south'),VIE)
    else:                                                          # chargée jusqu'au fond, prête à partir
        for q, k in (((0,2,0),'croissant_fardeaux'),((1,2,0),'croissant_fardeaux'),((2,2,0),'croissant_voiles'),((0,2,1),'croissant_voiles'),((2,2,1),'croissant_fardeaux'),((0,2,2),'croissant_fardeaux'),((1,2,1),'croissant_voiles'),((2,2,3),'croissant_prunelles')): s.p(*q, F(k,'south'), VIE)
        s.p(1,3,0,F('croissant_voiles','south'),VIE); s.p(0,2,3,'croissant_meduse',VIE)
    return s
def fini(b): 
    q = P(); q.update(b); return q.fini()
