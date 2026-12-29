"""Outils des places de village : pavage en rond, étals, bancs, arbres. Le centre d'une place est en (0,0) ; les rues y arrivent des quatre côtés."""
from val.style import *
def rond(s, r, sol=None, trou=()):
    """pavage usé, en anneaux ; r : rayon"""
    for x in range(-r-1,r+2):
        for z in range(-r-1,r+2):
            d = math.hypot(x,z)+s.R.random()*.9-.3
            if d > r or (x,z) in trou: continue
            a = math.hypot(x,z); m = 'val_liseret_jade' if abs(a-r*.62) < .5 else s.R.choices(['val_pave','cobbled_lunar_stone','lunar_stone_bricks'],[7,1.6,.5] if a < r*.62 else [3,2.4,1])[0]
            s.p(x,0,z,m); s.p(x,-1,z,'selenian_soil')
def etal(s, x,z,f,toile,biens,l=3):
    """étal de l pas : comptoir, marchandises, toile tendue sur quatre poteaux ; f : le côté du client. (x,z) : milieu du comptoir"""
    d = DV[f]; c = DV[CCW[f]]; k = l//2; q = lambda a,b,y: (x+c[0]*a-d[0]*b, y, z+c[2]*a-d[2]*b)
    for a in range(-k,k+1):
        X,Y,Z = q(a,0,1); s.p(X,Y,Z,'val_caisse' if (a+k)%2 else 'val_tonneau'); b = biens[(a+k)%len(biens)]; s.p(X,Y+1,Z,b)
    for a in (-k-1,k+1):
        for b in (0,2): X,Y,Z = q(a,b,1); s.boite(X,1,Z,X,3 if b == 0 else 4,Z,'jade_fence')
    for a in range(-k-1,k+2):
        for b in (0,1,2):
            X,Y,Z = q(a,b,4 if b < 2 else 5); s.p(X,Y,Z,'val_etoffe' if 0 else toile[(a+k+1)%2]+'_dalle',type='bottom') if b != 2 else s.p(X,Y,Z,toile[(a+k+1)%2]+'_dalle',type='bottom')
    for b in (1,): 
        for a in (-k-1,k+1): X,Y,Z = q(a,b,3); s.p(X,Y,Z,'jade_fence')
def lampadaire(s, x,z):
    s.p(x,1,z,'val_socle'); s.boite(x,2,z,x,3,z,'jade_fence'); s.p(x,4,z,'val_lampe_miel')
def massif(s, x0,z0,x1,z1):
    """parterre bordé, tout en fleurs"""
    fl = ['jade_bell','dawn_tulip','moonbloom','starpetal','selenite_rose','jade_fern']
    for x in range(x0,x1+1):
        for z in range(z0,z1+1): s.p(x,0,z,'selenian_grass_block'); s.p(x,1,z,s.R.choice(fl))
def grand_arbre(s, x,z,y,h,r):
    """arbre de jade deux fois deux, à la mesure d'une place ; (x,z) : angle nord-ouest du tronc"""
    g = s.g; s.g = JARDIN
    for a in (0,1):
        for b in (0,1): s.log(x+a,y,z+b,x+a,y+h,z+b)
    for a,b,ax in ((-1,0,'x'),(2,1,'x'),(0,2,'z'),(1,-1,'z')): s.log(x+a,y,z+b,x+a,y,z+b,ax)
    B = [(.5,h+1.5,.5,r)]
    for k,(dx,dz) in enumerate(((1,0),(0,1),(-1,0),(0,-1))):
        l = r-1; yy = y+h-3+k%2
        for i in range(1,l+1): s.log(x+(1 if dx > 0 else 0)+dx*i, yy+(i > l//2), z+(1 if dz > 0 else 0)+dz*i, x+(1 if dx > 0 else 0)+dx*i, yy+(i > l//2), z+(1 if dz > 0 else 0)+dz*i, 'x' if dx else 'z')
        B.append((dx*l+.5, h-1+k%2, dz*l+.5, r*.62))
    bouts = []
    for a,c,b,q in B:
        for i in range(int(a-q)-1,int(a+q)+2):
            for j in range(int(c-q*.6)-1,int(c+q*.6)+2):
                for k in range(int(b-q)-1,int(b+q)+2):
                    e = math.hypot(i-a,(j-c)/.6,k-b); p = (x+i,y+j,z+k)
                    if e <= q and not (e > q-1 and s.R.random() < .3) and p not in s.b: s.p(*p,'jade_blossom_leaves' if s.R.random() < .14 else 'jade_leaves')
    bas = {}
    for (i,j,k),(e,_) in s.b.items():
        if 'leaves' in e and abs(i-x) <= 2*r and abs(k-z) <= 2*r: bas[i,k] = min(j, bas.get((i,k),99))
    V = [q for q in sorted(bas) if math.hypot(q[0]-x-.5,q[1]-z-.5) > 2.5]; s.R.shuffle(V)
    for i,k in V[:r*3]:
        n = s.R.choice([1,2,2,3]); j = bas[i,k]
        if j-n < y+4: continue
        s.log(i,j,k,i,j,k)
        for t in range(1,n+1): s.p(i,j-t,k,'jade_vines',tip=t == n)
    s.g = g
def module_place(s, r, titre, texte, detail, avant, pieces, haut=30):
    return dict(BAT=s.fini(), PARCELLE=(-r-2,-r-2,r+2,r+2), DEPART=(0,1,r+4), CENTRE=(0,0), RECUL=40, METIER=None, DEDANS=[], OUVERT=[], TERRASSES=[(-r-2,-1,-r-2,r+2,12,r+2)], BAIES=[], PIECES=pieces, BUTS={}, TITRE=titre, SOUS='Place de village', FICHE=fiche(texte, detail, avant),
                rue=rue([(0,r+3)], (-r-2,-r-2,r+2,r+2)))
