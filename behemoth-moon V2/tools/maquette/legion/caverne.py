"""L'antre de Varkhûn, sous le château : dôme de 128 × 152 et 62 de haut, île de roche entourée de magma, piliers géants, stalactites, coulées. La grotte est calculée d'un bloc (numpy), puis la maçonnerie se pose dessus."""
import numpy as np, math, random
import plan
CX, CZ, RX, RZ, FY, H = -8, -44, 64, 76, -96, 62                # centre, rayons, sol, hauteur
_terrain = plan.terrain
def terrain(bat, nom, naturel, parcelle, marge=7, eau=None, dim=None, o=None, graine=4, arbres=(), rue=None, sols=plan.VAL, lit=None):
    """comme l'outil commun, mais sans remplir la roche que personne ne voit : seulement la surface et les bords de la coupe (sinon des millions de blocs)"""
    if o[1] < 60: return _terrain(bat,nom,naturel,parcelle,marge,eau,dim,o,graine,arbres,rue,sols,lit)
    R = random.Random(graine); W,h,L = dim; m = {}; tops = {}; x0,z0,x1,z1 = parcelle
    for X in range(W):
        for Z in range(L):
            x,z = X-o[0],Z-o[2]; d = math.hypot(max(x0-x,0,x-x1),max(z0-z,0,z-z1)); t = round(naturel(x,z)*plan.lisse(d/marge)); tops[x,z] = t; bord = X in (0,W-1) or Z in (0,L-1)
            for y in range(-o[1] if bord else t-6,t+1): m[X,y+o[1],Z] = (sols['roche'] if y < t-3 else sols['terre'] if y < t else sols['herbe'],0)
            m[X,0,Z] = (sols['roche'],0)
            if X%6 == 0 and Z%6 == 0:                            # liaisons invisibles : la grotte tient au monde
                y = 1
                while y < o[1]-6 and (x,y-o[1],z) not in bat: m[X,y,Z] = (sols['roche'],0); y += 1
    if rue:
        for (x,z),e in rue(lambda x,z: tops.get((x,z),0)).items():
            if (x,z) in tops: m[x+o[0],tops[x,z]+o[1],z+o[2]] = (e,0)
    occ = {(x,z) for (x,y,z) in bat if y >= 0}
    for (x,z),t in tops.items():
        q = (x+o[0],t+1+o[1],z+o[2])
        if (x,z) in occ or m[q[0],q[1]-1,q[2]][0] != sols['herbe']: continue
        r = R.random()
        if r < .24: m[q] = (sols['brin'],0)
        elif r < .27: m[q] = (R.choice(sols['plantes']),0)
    for (x,y,z),v in bat.items():
        if 0 <= x+o[0] < W and 0 <= z+o[2] < L: m[x+o[0],y+o[1],z+o[2]] = v
    return {k:v for k,v in m.items() if v[0] != 'air' and 0 <= k[1] < h}, tops
plan.terrain = terrain
def creuse(s, groupe, garder=(), degager=()):
    """garder : volumes (x0,z0,x1,z1) sans pilier ni aiguille ; degager : volumes d'air (x0,y0,z0,x1,y1,z1) à ouvrir en plus. Rend le sol {(x,z): y où l'on marche}"""
    r = random.Random(23); X0,Z0,Y0 = CX-RX-6,CZ-RZ-6,FY-6; N = (2*RX+13,H+18,2*RZ+13)
    x = np.arange(N[0])[:,None,None]+X0; y = np.arange(N[1])[None,:,None]+Y0; z = np.arange(N[2])[None,None,:]+Z0
    a = np.arctan2(z-CZ,x-CX); d = np.hypot((x-CX)/RX,(z-CZ)/RZ)*(1+.045*np.sin(5*a+1)+.03*np.sin(9*a+2)+.018*np.sin(17*a))
    d = np.clip(d,0,2); dome = H*np.clip(1-d**3,0,None)**(1/3)+2.2*np.sin(x*.19+1)*np.cos(z*.17)+1.2*np.sin(x*.47)*np.sin(z*.41)
    rho = np.hypot(x-CX,z-CZ); bosse = np.clip((d-.76)*30,0,9)+np.where(d > .7,.9*np.sin(x*.5)*np.cos(z*.43),0)
    libre = np.ones((N[0],1,N[2]),bool)
    for q in garder: libre &= ~((x >= q[0])&(x <= q[2])&(z >= q[1])&(z <= q[3]))
    bosse = np.where(libre,np.round(np.clip(bosse,0,None)),0); bague = (rho > 31+1.6*np.sin(6*a)+np.sin(11*a))&(rho < 40+1.5*np.sin(5*a+2)+np.sin(13*a))
    sol = FY+bosse-np.where(bague,1,0)                             # dernier bloc plein du sol
    A = (y > sol)&(y < FY+dome)&(d < 1)
    pleins = []
    for k,(an,ra,e) in enumerate(((20,50,1.15),(62,55,.9),(118,52,1.),(160,49,1.2),(205,51,1.),(248,57,1.25),(292,58,1.05),(332,50,.95))):        # piliers en sablier, du sol à la voûte
        px,pz = CX+ra*math.cos(math.radians(an)),CZ+ra*math.sin(math.radians(an))*1.12
        if any(q[0]-5 <= px <= q[2]+5 and q[1]-5 <= pz <= q[3]+5 for q in garder): continue
        t = np.abs((y-FY)/H-.42)/.58; rr = e*(3.1+6*np.clip(t,0,1)**2.6)*(1+.12*np.sin(3*np.arctan2(z-pz,x-px)+y*.13)); A &= ~(np.hypot(x-px,z-pz) < rr)
    n = 0
    while n < 95:                                                 # stalactites partout, stalagmites loin de l'île et du passage
        px,pz = r.uniform(CX-RX,CX+RX),r.uniform(CZ-RZ,CZ+RZ); dd = math.hypot((px-CX)/RX,(pz-CZ)/RZ); n += 1
        if dd > .93: continue
        top = FY+H*(1-dd**3)**(1/3); l = r.uniform(7,24)*(1.15-dd*.5); e = r.uniform(1.5,3.9)
        if not any(q[0]-3 <= px <= q[2]+3 and q[1]-3 <= pz <= q[3]+3 for q in garder): A &= ~(np.hypot(x-px,z-pz) < e*np.clip((y-(top-l))/l,0,1.3)**.8-.25*(y < top-l))
        if n%2 and math.hypot(px-CX,pz-CZ) > 45 and not any(q[0]-4 <= px <= q[2]+4 and q[1]-4 <= pz <= q[3]+4 for q in garder): h = r.uniform(4,15); A &= ~((np.hypot(x-px,z-pz) < e*.95*np.clip((FY+h+3-y)/(h+3),0,1.2)**.8-.2)&(y < FY+h+3))
    for q in degager: A |= (x >= q[0])&(x <= q[3])&(y >= q[1])&(y <= q[4])&(z >= q[2])&(z <= q[5])
    V = A
    for ax in range(3): V = V|np.roll(V,1,ax)|np.roll(V,-1,ax)      # coque d'un bloc, angles compris, pour que tout se tienne
    V &= ~A; s.g = groupe; b = s.b; a2 = np.broadcast_to(a,A.shape)
    coulees = [math.radians(v) for v in (8,40,75,108,140,165,182,205,228,252,270,292,312,340)]
    for i,j,k in np.argwhere(A): b[int(i)+X0,int(j)+Y0,int(k)+Z0] = ('air',groupe)
    bg = np.broadcast_to(bague,(N[0],1,N[2]))
    for i,j,k in np.argwhere(V):
        q = (int(i)+X0,int(j)+Y0,int(k)+Z0); u = r.random(); h = q[1]-FY; bas = j+1 < N[1] and A[i,j+1,k]; haut = j > 0 and A[i,j-1,k]; an = a2[i,min(j,a2.shape[1]-1),k]; ro = math.hypot(q[0]-CX,q[2]-CZ)
        if bas and bg[i,0,k] and h <= 0: m = 'scarlet_magma' if u < .93 else 'scorched_rock'
        elif ro > 40 and h > -1 and not haut and any(abs((an-c+math.pi)%(2*math.pi)-math.pi)*ro < 1.9+1.3*math.sin(h*.35+c*9) for c in coulees): m = 'scarlet_magma'
        elif haut and abs(math.sin(q[0]*.13+1.3*math.sin(q[2]*.11))+math.sin(q[2]*.15+1.1*math.cos(q[0]*.09))) < .085: m = 'scarlet_magma'                   # failles ardentes de la voûte
        elif bas and (ro < 29 or ro > 43) and abs(math.sin(q[0]*.21+1.7*math.sin(q[2]*.17))+math.sin(q[2]*.19+1.4*math.cos(q[0]*.23))) < .07: m = 'scarlet_magma'
        elif haut: m = 'ember_vein' if u < .03+.05*(math.sin(q[0]*.21)*math.cos(q[2]*.19) > .55) else 'scorched_rock'
        elif bas: m = 'scarlet_magma' if ro < 31 and u < .02 or ro >= 31 and u < .008 else 'scarlet_ash' if u < .3+.25*math.sin(q[0]*.3+q[2]*.2) else 'scorched_rock'
        else: m = 'ember_vein' if u < .03 or ro < 44 and u < .04 else 'scorched_rock'
        b[q] = (m,groupe)
    F = {}
    for i in range(N[0]):
        for k in range(N[2]):
            c = np.flatnonzero(A[i,:,k]); 
            if len(c): F[i+X0,k+Z0] = int(c[0])+Y0
    return F
def colmate(s, y1=-8):
    """toute case d'air creusée touche de la roche, jamais le vide : à appeler quand la maçonnerie est posée"""
    b = s.b
    for q in [q for q,v in b.items() if v[0] == 'air' and q[1] < y1]:
        for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            n = (q[0]+d[0],q[1]+d[1],q[2]+d[2])
            if n not in b: b[n] = ('scorched_rock',b[q][1])
