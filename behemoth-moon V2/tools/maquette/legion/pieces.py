"""Grandes pièces communes à la Légion : tour ronde de pierre, châtelet à deux herses, grue à contrepoids, courtine."""
from legion.style import *
disque = lambda cx,cz,r,r0=-1: [(x,z) for x in range(int(cx-r)-1,int(cx+r)+2) for z in range(int(cz-r)-1,int(cz+r)+2) if (r0 < 0 or math.hypot(x-cx,z-cz) > r0) and math.hypot(x-cx,z-cz) <= r]
def vers(a,b): return ('east' if a > 0 else 'west') if abs(a) > abs(b) else ('south' if b > 0 else 'north')
def herse(s, x0,y,z,f,ouverte=True, inv=None):
    """herse de 3 × 3 ; x0,y,z : coin bas à gauche quand on la regarde ; levée, deux cases sont vides (à remettre dans le schematic)"""
    d = {'south':(1,0),'north':(-1,0),'east':(0,-1),'west':(0,1)}[f]
    for i in range(9):
        q = (x0+d[0]*(i%3),y+i//3,z+d[1]*(i%3))
        if ouverte and i in (1,4):
            if inv is not None: inv[q] = f'legion_herse[facing={f},mouvement=false,open=true,part={i}]'
        else: s.p(*q,'legion_herse',facing=f,part=i,open=ouverte,mouvement=False)
def cone(s, cx,cz,y,R=(6.1,5.45,4.8,4.15,3.5,2.95,2.4,1.9,1.45,1,.5)):
    g = s.g; s.g = TOIT
    for i,q in enumerate(R):
        n = R[i+1] if i+1 < len(R) else 0
        for x,z in disque(cx,cz,q,n-1.1 if n > 2 else -1):
            m = BO if i == 0 else TU; plein = math.hypot(x-cx,z-cz) <= q-.33 or q < 1.5
            s.p(x,y+i,z,m if plein else m+'_dalle',force=(x,y+i,z) not in s.b,**({} if plein else dict(type='bottom')))
    y += len(R); s.p(cx,y,cz,R4); s.p(cx,y+1,cz,'legion_plaque'); s.o(cx,y+2,cz,'fleche'); s.g = g
def tour_ronde(s, cx,cz,n,portes=(),prof=7,sens=(1,1),toit=True,y0=0,meurtrieres=True,tourne=False):
    """tour de pierre de 4,4 de rayon ; pleine jusqu'à y0, puis n niveaux de six blocs, escalier intérieur, guet à mâchicoulis ; portes : (x, sol, z), percées sur trois de haut
    sens : retourne l'escalier du premier niveau (marches en (2,-1)…(2,2), puis (1,2), (0,2)) ; renvoie la hauteur du sol du guet"""
    S = s.pierre; top = y0+6*n; s.g = BAS
    for x,z in disque(cx,cz,4.4):
        s.boite(x,-prof,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV)
        if y0: s.boite(x,1,z,x,y0,z,'scorched_rock' if math.hypot(x-cx,z-cz) <= 3.4 else S); s.p(x,y0,z,PV)
    for x,z in disque(cx,cz,5.4,4.4):
        if (x,1,z) not in s.b: s.boite(x,-prof,z,x,0,z,R4); s.marche(x,1,z,R4,OPP[vers(x-cx,z-cz)])        # talus
    for e in range(n):
        F = y0+6*e; s.g = BAS if e == 0 else ETAGE; k = 1 if e%2 == 0 else -1; sx,sz = sens[0]*k,sens[1]*k; m = (lambda a,b,c: (cx+sx*b,c,cz+sz*a)) if tourne else (lambda a,b,c: (cx+sx*a,c,cz+sz*b))
        for x,z in disque(cx,cz,4.4): s.vide(x,F+1,z,x,F+5,z); s.p(x,F+6,z,BO if e < n-1 else PV)
        for x,z in disque(cx,cz,4.4,3.4): s.boite(x,F+1,z,x,F+5,z,S); s.p(x,F+6,z,'legion_frise' if e == n-1 else R4)
        s.volee([m(2,-1,F+1),m(2,0,F+2),m(2,1,F+3),m(2,2,F+4)],('east' if sx > 0 else 'west') if tourne else 'south' if sz > 0 else 'north'); s.volee([m(1,2,F+5),m(0,2,F+6)],('north' if sz > 0 else 'south') if tourne else 'west' if sx > 0 else 'east')
        if meurtrieres:
            for a,b in ((4,0),(-4,0),(0,4),(0,-4)):
                if not any(abs(cx+a-p[0]) < 2 and abs(cz+b-p[2]) < 2 and p[1] == F for p in portes): s.archere(cx+a,F+3,cz+b,vers(a,b))
        s.o(cx-sx,F+5,cz-sz,'lanterne_haute')
    for x,y,z in portes: s.vide(x,y+1,z,x,y+3,z); s.BAIES += [(x,y+i,z) for i in (1,2,3)]
    s.g = ETAGE
    for x,z in disque(cx,cz,5.4,4.4): s.p(x,top-1,z,R4+'_dalle',type='top'); s.p(x,top,z,PV)
    for x,z in disque(cx,cz,5.4,4.55):
        a,b = x-cx,z-cz; f = vers(a,b)
        if toit and ((abs(a),abs(b)) in ((5,1),(1,5)) and a*b > 0 or (abs(a),abs(b)) == (4,3)): s.log(x,top+1,z,x,top+4,z)
        elif (a+b)%2: s.o(x,top+1,z,'merlon',f)
        else: s.p(x,top+1,z,R4+'_dalle',type='bottom')
        s.BAIES += [(x,top+i,z) for i in range(1,5)]
    if toit:
        for x,z in disque(cx,cz,5.4,4.55): s.p(x,top+5,z,BO)
        s.log(cx-4,top+5,cz,cx+4,top+5,cz,'x'); s.o(cx-1,top+4,cz,'lanterne_haute'); cone(s,cx,cz,top+5)
    s.VOL = getattr(s,'VOL',[])+[(cx-3,y0,cz-3,cx+3,top-1,cz+3)]; s.VENT = getattr(s,'VENT',[])+[(cx-4,top,cz-4,cx+4,top+18,cz+4)]
    return top
def chatelet(s, dz=0, table=None, inv=None, h=11):
    """porte fortifiée au sud (13 × 8) : deux herses levées, passage voûté, salle basse à ciel ouvert au-dessus, deux tourelles ; dz : décalage vers le sud"""
    S = s.pierre; s.g = BAS; Z = lambda z: z+dz
    s.boite(-6,-7,Z(20),6,-1,Z(27),'scorched_rock'); s.boite(-6,0,Z(20),6,0,Z(27),PV); s.boite(-6,1,Z(20),6,3,Z(27),S); s.boite(-6,4,Z(20),6,4,Z(27),'legion_frise'); s.boite(-6,5,Z(20),6,5,Z(27),PV)
    s.vide(-1,1,Z(20),1,4,Z(27)); s.vide(-2,1,Z(22),2,4,Z(25)); s.boite(-2,5,Z(20),2,5,Z(27),BO)
    for z,f,x0 in ((27,'south',-1),(20,'north',1)): s.boite(-1,4,Z(z),1,4,Z(z),'legion_plaque'); herse(s,x0,1,Z(z),f,True,inv)
    for x in (-6,-2,2,6): s.boite(x,-7,Z(28),x,-1,Z(28),'scorched_rock'); s.p(x,0,Z(28),PV); s.pilastre(x,Z(28),'south')
    for x in (-4,4): s.o(x,3,Z(28),'lanterne'); s.o(x,2,Z(28),'console')
    s.o(0,5,Z(28),'tusker'); s.g = ETAGE
    for x in range(-6,7):
        if abs(x) < 4: s.creneau(x,6,Z(27),'south',x)
        s.creneau(x,6,Z(20),'north',x)
    for x,f in ((-6,'west'),(6,'east')):
        for z in (21,24): s.creneau(x,6,Z(z),f,z)
        for z in (22,23): s.marche(x+(1 if x > 0 else -1),5,Z(z),BO,'west' if x > 0 else 'east')
    for x0 in (-6,4): s.boite(x0,6,Z(25),x0+2,h,Z(27),S); s.pavillon(x0-1,Z(24),x0+3,Z(28),h,[2,2]); s.g = ETAGE; s.haut2(x0+1,7,Z(28),'legion_banniere_chef','south')
    s.p(0,6,Z(23),'legion_gong',facing='south',lit=False); s.o(-2,6,Z(21),'baril')
    if table: s.coffre(3,6,Z(21),'south',table); s.o(2,6,Z(21),'caisse')
def grue(s, x,z,f,h,bras,prof,charge,y=0,queue=6):
    """mât carré, flèche vers f, contrepoids derrière, nacelle au bout de la chaîne"""
    dx,_,dz = DV[f]; px,pz = abs(dz),abs(dx); ax = 'x' if dx else 'z'; g = s.g; s.g = ETAGE; H = y+h
    for i in (-1,1):
        for j in (-1,1): s.log(x+i,y+1,z+j,x+i,H-1,z+j)
    for k in (y+4,H-1):
        for i in (-1,1): s.log(x-1,k,z+i,x+1,k,z+i,'x')
        for i in (-1,1): s.log(x+i,k,z,x+i,k,z,'z')
    s.boite(x-1,H,z-1,x+1,H,z+1,BO); s.log(x,H+1,z,x,H+4,z); s.p(x,H+5,z,BO+'_dalle',type='bottom')
    for k in range(-queue,bras+1):
        if k: s.log(x+dx*k,H+1,z+dz*k,x+dx*k,H+1,z+dz*k,ax)
    for k,j in ((1,4),(2,4),(3,3),(4,3),(5,2),(6,2),(-1,4),(-2,3),(-3,3),(-4,2),(-5,2)):
        if k < -queue: continue
        if (k > 0 and k%2 == 0) or k in (-2,-4): s.marche(x+dx*k,H+j,z+dz*k,BO,OPP[f] if k > 0 else f)
        else: s.p(x+dx*k,H+j,z+dz*k,BO)
    for k in (-queue,1-queue):
        for j in (H,H-1): s.p(x+dx*k,j,z+dz*k,R4)
    s.p(x-dx*queue,H-2,z-dz*queue,'legion_plaque'); s.p(x-dx*(queue-1),H-2,z-dz*(queue-1),R4)
    ex,ez = x+dx*bras,z+dz*bras
    for j in range(prof+3,H+1): s.o(ex,j,ez,'chaine')
    s.log(ex-px,prof+2,ez-pz,ex+px,prof+2,ez+pz,'z' if dx else 'x')
    for i in (-1,0,1):
        for j in (-1,0,1): s.p(ex+i,prof,ez+j,BO+'_dalle',type='top')
    for i in (-1,1): s.p(ex+px*i,prof+1,ez+pz*i,'charred_fence')
    s.p(ex,prof+1,ez,charge); s.o(x,y+2,z,'treuil',f,lit=False); s.log(x-dx,y+1,z-dz,x-dx,y+3,z-dz); s.g = g
def deplace(s, avant, dx,dz):
    """décale tout ce qui a été posé depuis la copie avant = (cases, baies, butins, surface)"""
    b,ba,bu,su = avant; N = {q:v for q,v in s.b.items() if b.get(q) is not v}; s.b.clear(); s.b.update(b); s.b.update({(q[0]+dx,q[1],q[2]+dz):v for q,v in N.items()})
    s.BAIES[:] = ba+[(q[0]+dx,q[1],q[2]+dz) for q in s.BAIES[len(ba):]]
    nb = {q:v for q,v in s.butin.items() if q not in bu}; s.butin = {**bu,**{(q[0]+dx,q[1],q[2]+dz):v for q,v in nb.items()}}
    s.surface = {**su,**{(q[0]+dx,q[1]+dz):v for q,v in getattr(s,'surface',{}).items() if q not in su}}
copie = lambda s: (dict(s.b),list(s.BAIES),dict(s.butin),dict(getattr(s,'surface',{})))
def corde(s, a, b, force=False):
    """fil d'Ysmera tendu de a à b (compris), droit ou à 45 degrés ; passe derrière ce qui est déjà posé"""
    d = [b[i]-a[i] for i in range(3)]; n = max(map(abs,d)); u = [(v > 0)-(v < 0) for v in d]; assert all(abs(v) in (0,n) for v in d), (a,b)
    if u[1] == 0: f = 'x' if not u[2] else 'z' if not u[0] else 'xz' if u[0] == u[2] else 'zx'
    elif not u[0] and not u[2]: f = 'y'
    else: k = u[1]; f = 'monte_'+({1:'est',-1:'ouest'}[u[0]*k] if u[0] else {1:'sud',-1:'nord'}[u[2]*k])
    for i in range(n+1):
        q = tuple(a[j]+u[j]*i for j in range(3)); v = s.b.get(q)
        if v and v[0].startswith('legion_fil'): s.b[q] = ('legion_fil[forme=noeud]',v[1])
        elif not v or force: s.p(*q,'legion_fil',forme=f)
def bobine(s, x,y,z,h=2,r=1):
    """grosse bobine de soie, debout"""
    for i in range(-r,r+1):
        for j in range(-r,r+1):
            if r == 1 or abs(i)+abs(j) <= r+1: s.p(x+i,y,z+j,BO+'_dalle',type='bottom'); s.p(x+i,y+h+1,z+j,BO+'_dalle',type='bottom')
    if r == 1: s.boite(x,y,z,x,y+h,z,'legion_soie'); s.p(x,y+h+1,z,BO+'_dalle',type='bottom')
def membre(s, pts, mat, epais=lambda y: 1, garde=lambda q: False):
    """membrure continue (cases qui se touchent par une face) passant par les points pts ; mat(y) : (bloc, propriétés)"""
    C = []
    for (x,y,z),(X,Y,Z) in zip(pts,pts[1:]):
        n = max(abs(X-x),abs(Y-y),abs(Z-z),1)*3; p = (x,y,z)
        for i in range(n+1):
            q = (round(x+(X-x)*i/n),round(y+(Y-y)*i/n),round(z+(Z-z)*i/n)); c = list(p)
            for a in (1,0,2):
                while c[a] != q[a]: c[a] += 1 if q[a] > c[a] else -1; C.append(tuple(c))
            p = q
        C.append(p)
    for q in dict.fromkeys([tuple(pts[0])]+C):
        if garde(q) or (q in s.b and not s.b[q][0].startswith(('air','legion_fil'))): continue
        m,k = mat(q[1]); s.p(*q,m,**k)
def vis_de_puits(s, cx,cz,w0,F,m=BO,cage=True):
    """escalier de bois qui tourne dans un puits de 7 × 7 déjà vide ; w0 et F : hauteurs où l'on marche en haut et en bas (écart multiple de 3) ; on y entre par le coin sud-ouest"""
    COINS = [(-3,2),(2,2),(2,-3),(-3,-3)]; w = w0; k = 0
    def palier(c,w): s.boite(cx+c[0],w-1-(w == 1),cz+c[1],cx+c[0]+1,w-1,cz+c[1]+1,m)
    palier(COINS[0],w0)
    while w > F:
        i = k%4
        for j in range(3):
            y = w-1-j
            for e in (0,1):
                a,b = [(-1+j,2+e),(2+e,1-j),(1-j,-3+e),(-3+e,-1+j)][i]; x,z = cx+a,cz+b; f = ['west','south','east','north'][i]
                for h in range(1,5):
                    if (x,y+h,z) in s.b and y+h < w0+4: s.p(x,y+h,z,'air')
                s.marche(x,y,z,m,f)
                if y > F: s.marche(x,y-1,z,m,OPP[f],True); s.p(x,-1,z,m) if y == 1 else None
        w -= 3; k += 1
        if w > F: palier(COINS[k%4],w)
    if cage:
        for a in (-1,1):
            for b in (-1,1): s.log(cx+a,F,cz+b,cx+a,w0,cz+b)
        for a,b in ((0,-1),(0,1),(-1,0),(1,0)):
            s.boite(cx+a,F+3,cz+b,cx+a,w0,cz+b,'charred_fence')
            for y in range(F+3,w0,6): s.log(cx+a,y,cz+b,cx+a,y,cz+b,'x' if a == 0 else 'z')
        s.boite(cx,F,cz,cx,w0,cz,'air')
def mur(s, x0,z0,x1,z1,f,saute=lambda x,z: False):
    """courtine droite de trois d'épaisseur ; x0..z1 : la ligne extérieure ; f : dehors ; chemin de ronde à y=4"""
    dx,_,dz = DV[OPP[f]]; g = s.g; s.g = BAS
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            for e in range(3):
                X,Z = x+dx*e,z+dz*e
                if saute(X,Z): continue
                s.boite(X,-7,Z,X,-1,Z,'scorched_rock'); s.p(X,0,Z,PV); s.boite(X,1,Z,X,3,Z,s.pierre if e in (0,2) else 'scorched_rock')
                if e: s.p(X,4,Z,PV); continue
                s.p(X,4,Z,'legion_frise'); s.p(X,5,Z,s.pierre())
                if (x+z)%2 == 0: s.p(X,6,Z,R4); s.o(X,7,Z,'merlon',f)
            if (x+z)%6 == 0 and not saute(x-dx,z-dz) and not saute(x,z): X,Z = x-dx,z-dz; s.boite(X,-7,Z,X,-1,Z,'scorched_rock'); s.p(X,0,Z,PV); s.contrefort(X,Z,OPP[f],1,4)
    s.g = g
# ================================================================ grandes pièces des lieux de combat (30/12)
def levee(s, x,y,z,troupe='ligne'):
    """brasier de levée allumé ; troupe : qui en sort (ligne, briseur, mage, bete, cavalier, vigie), rangé dans s.LEVEES pour le .nbt"""
    s.p(x,y,z,'legion_levee',lit=True); s.LEVEES = {**getattr(s,'LEVEES',{}), (x,y,z): troupe}
def pique(s, x,y,z): s.p(x,y,z,'scarlet_spike',thickness='tip',vertical_direction='up',waterlogged=False)
def fut(s, x,z,y0,y1,f='south'):
    """colonne d'un bloc : base, fût, tête"""
    s.o(x,y0,z,'socle',f); s.boite(x,y0+1,z,x,y1-1,z,'legion_pilier',facing='south'); s.o(x,y1,z,'chapiteau',f)
def pile(s, x,z,y0,y1,r=1,ban=None,vers_=(),lampe=5):
    """pile carrée de 2r+1, socle et tête débordants, bandeaux ; vers_ : faces qui portent bannière et lanterne"""
    s.boite(x-r,y0,z-r,x+r,y1,z+r,R4)
    for y in range(y0+8,y1-2,9): s.boite(x-r,y,z-r,x+r,y,z+r,'legion_frise')
    for y,h in ((y0,False),(y1,True)):
        for a in range(-r-1,r+2):
            for b in range(-r-1,r+2):
                if max(abs(a),abs(b)) == r+1:
                    if abs(a) == abs(b): s.p(x+a,y,z+b,R4+'_dalle',type='top' if h else 'bottom')
                    else: s.marche(x+a,y,z+b,R4,OPP[vers(a,b)],h)
    for f in vers_:
        dx,_,dz = DV[f]; X,Z = x+dx*(r+1),z+dz*(r+1)
        if lampe: s.o(X,y0+lampe-1,Z,'console',f); s.o(X,y0+lampe,Z,'lanterne')
        if ban: s.haut2(X,y0+lampe+4,Z,ban,f)
def monte2(s, X,z0,n,F,pas,m=BO,garde=True,axe='z'):
    """grand escalier droit de n marches, sol F -> F+n ; X : les colonnes (ou rangées si axe = x) ; trémie et garde-corps à l'étage"""
    P = (lambda t,u,y: (t,y,u)) if axe == 'z' else (lambda t,u,y: (u,y,t))
    f = ('south' if pas > 0 else 'north') if axe == 'z' else ('east' if pas > 0 else 'west')
    s.volee([P(x,z0+pas*i,F+1+i) for i in range(n) for x in X],f,m=m)
    for i in range(max(0,n-5),n-1):
        for x in X: q = P(x,z0+pas*i,F+n); s.vide(*q,*q)
    if not garde: return
    c = min(X)-1 if abs(min(X)) < abs(max(X)) else max(X)+1; g = c < min(X); u0 = max(0,n-5); lat = ('west' if g else 'east') if axe == 'z' else ('north' if g else 'south')
    for i in range(u0,n): s.o(*P(c,z0+pas*i,F+n+1),'bastingage',lat,raccord=0)
    for x in X: s.o(*P(x,z0+pas*(u0-1),F+n+1),'bastingage',OPP[f],raccord=0)
    s.poteau(*P(c,z0+pas*(u0-1),F+n+1))
    e = max(X)+1 if g else min(X)-1                              # l'autre bord, s'il donne sur la pièce
    for i in range(u0-1,n):
        q = P(e,z0+pas*i,F+n+1); b = (q[0],q[1]-1,q[2])
        if q not in s.b and b in s.b: s.o(*q,'bastingage',OPP[lat],raccord=0) if i >= u0 else s.poteau(*q)
def cone2(s, cx,cz,y,R,h):
    """grand toit conique, légèrement creusé"""
    cone(s,cx,cz,y,[max(.5,R*(1-i/h)**1.12) for i in range(h)])
def grosse_tour(s, cx,cz,n,y0=0,h=8,R=8.4,portes=(),toit=True,k=1,prof=9,ban=None,feu=True,creuse=True,tourne=False):
    """tour ronde de R de rayon : pleine jusqu'à y0, puis n étages de h blocs, escalier de deux de large le long du mur est ou ouest (k), guet à mâchicoulis"""
    S = s.pierre; top = y0+n*h; s.g = BAS; ri = R-1.2; a = next(a for a in range(9,1,-1) if math.hypot(a+1,h/2+1) <= ri)
    for x,z in disque(cx,cz,R):
        s.boite(x,-prof,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); plein = math.hypot(x-cx,z-cz) <= ri
        if y0: s.boite(x,1,z,x,y0-1,z,'scorched_rock' if plein else S); s.p(x,y0,z,PV)
    for x,z in disque(cx,cz,R+1.9,R):                            # talus en deux marches
        d = math.hypot(x-cx,z-cz); H = 3 if d <= R+.95 else 1
        if (x,1,z) in s.b: continue
        s.boite(x,-prof,z,x,0,z,R4); s.boite(x,1,z,x,H,z,R4); s.marche(x,H+1,z,R4,OPP[vers(x-cx,z-cz)])
    for e in range(n):
        F = y0+h*e; s.g = BAS if e == 0 else ETAGE; q = k*(1 if e%2 == 0 else -1)
        for x,z in disque(cx,cz,R): s.vide(x,F+1,z,x,F+h-1,z); s.p(x,F+h,z,BO if e < n-1 else PV)
        for x,z in disque(cx,cz,R,ri): s.boite(x,F+1,z,x,F+h-1,z,S); s.p(x,F+h,z,'legion_frise')
        if tourne: monte2(s,sorted((cz+q*a,cz+q*(a+1))),cx-q*(h//2),h,F,q,axe='x')
        else: monte2(s,sorted((cx+q*a,cx+q*(a+1))),cz-q*(h//2),h,F,q)
        for i,j in ((1,0),(-1,0),(0,1),(0,-1)):
            if any(abs(cx+i*R-p[0]) < 4 and abs(cz+j*R-p[2]) < 4 and p[1] == F for p in portes) or (j if tourne else i) == q: continue
            for d in range(int(R),0,-1):
                c = (cx+i*d,F+3,cz+j*d)
                if math.hypot(i*d,j*d) <= ri: break
                for y in (F+3,F+4): s.archere(c[0],y,c[2],vers(i,j))
        for i,j in ((-q*2,-3),(-q*2,3)): s.o(cx+i,F+h-1,cz+j,'lanterne_haute')
    for x,y,z in portes: s.vide(x,y+1,z,x,y+4,z); s.BAIES += [(x,y+i,z) for i in (1,2,3,4)]
    s.g = ETAGE
    for x,z in disque(cx,cz,R+1,R): s.p(x,top-1,z,R4+'_escalier',facing=OPP[vers(x-cx,z-cz)],half='top',shape='straight'); s.p(x,top,z,PV)
    for x,z in disque(cx,cz,R+1,R+.15):
        i,j = x-cx,z-cz; f = vers(i,j); t = math.degrees(math.atan2(j,i))%45
        if toit and 17 < t < 28 : s.boite(x,top+1,z,x,top+6,z,R4)
        elif (i+j)%2: s.p(x,top+1,z,R4); s.o(x,top+2,z,'merlon',f)
        else: s.p(x,top+1,z,R4+'_dalle',type='bottom')
        s.BAIES += [(x,top+i_,z) for i_ in range(1,7)]
    if toit:
        for x,z in disque(cx,cz,R+1,R-.4): s.p(x,top+7,z,BO)
        s.log(cx-int(R),top+7,cz,cx+int(R),top+7,cz,'x'); s.log(cx,top+7,cz-int(R),cx,top+7,cz-1,'z'); s.log(cx,top+7,cz+1,cx,top+7,cz+int(R),'z'); [s.o(cx+i,top+6,cz+j,'lanterne_haute') for i,j in ((-int(R)+1,0),(int(R)-1,0),(0,-int(R)+1),(0,int(R)-1),(-1,0))]; cone2(s,cx,cz,top+7,R+2.2,int(R*2.3))
    elif feu: s.boite(cx-1,top+1,cz-1,cx+1,top+1,cz+1,R4); s.p(cx,top+2,cz,'feu_legion',facing='south',lit=True)
    if ban:
        for i,j,f in ((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')):
            d = next(d for d in range(int(R)+3,0,-1) if math.hypot(i*d,j*d) <= R); s.haut2(cx+i*(d+1),top-6,cz+j*(d+1),ban,f)
    s.VOL = getattr(s,'VOL',[])+[(cx-int(R),y0,cz-int(R),cx+int(R),top-1,cz+int(R))]; s.VENT = getattr(s,'VENT',[])+[(cx-int(R),top,cz-int(R),cx+int(R),top+30,cz+int(R))]
    return top
def etendard(s, x,y,z,f):
    """grand étendard de 3 × 3 au centre x, bas y, plaqué au mur"""
    u = {'south':(1,0),'north':(-1,0),'east':(0,-1),'west':(0,1)}[f]
    for p in range(9): s.p(x+u[0]*(p%3-1),y+p//3,z+u[1]*(p%3-1),'legion_voile',facing=f,part=p)
def rosace(s, x,y,z,f):
    u = {'south':(1,0),'north':(-1,0),'east':(0,-1),'west':(0,1)}[f]
    for p in range(9): q = (x+u[0]*(p%3-1),y+p//3,z+u[1]*(p%3-1)); s.p(*q,'legion_rosace',facing=f,part=p); s.BAIES.append(q)
def gibet(s, x,z,f='east'):
    """potence et cage vide"""
    dx,_,dz = DV[f]; s.boite(x-1,1,z-1,x+1,1,z+1,R4+'_dalle',type='bottom'); s.log(x,1,z,x,8,z); s.log(x+dx,8,z+dz,x+3*dx,8,z+3*dz,'x' if dx else 'z'); s.marche(x+dx,7,z+dz,BO,OPP[f],True)
    a,b = x+3*dx,z+3*dz; s.o(a,7,b,'chaine'); s.p(a,6,b,'legion_plaque'); s.p(a,3,b,BO+'_dalle',type='top')
    for y in (4,5):
        for g in ('north','south','east','west'): X,Z = a+DV[g][0],b+DV[g][2]; 
    for y in (4,5): s.p(a,y,b,'charred_fence')
def braise(s, x,y,z,h=2):
    """grand feu sur un dé de pierre"""
    s.boite(x-1,y,z-1,x+1,y,z+1,R4+'_dalle',type='bottom') if h > 1 else None; s.boite(x,y,z,x,y+h-1,z,R4); s.p(x,y+h,z,'feu_legion',facing='south',lit=True)

def tourelle(s, cx,cz,R,y0,y1,prof=0,h=None,ban=None,toit=True):
    """tourelle ronde pleine, bandeaux, couronne en encorbellement, toit pointu"""
    g = s.g; S = s.pierre; s.g = BAS
    for x,z in disque(cx,cz,R):
        d = math.hypot(x-cx,z-cz); m = S if d > R-1.3 else 'scorched_rock'
        if prof: s.boite(x,-prof,z,x,y0-1,z,m)
        s.boite(x,y0,z,x,y1,z,m)
        if d > R-1.3:
            for y in range(y0+9,y1-3,13): s.p(x,y,z,'legion_frise')
    s.g = ETAGE
    for x,z in disque(cx,cz,R+1.1):
        d = math.hypot(x-cx,z-cz); f = vers(x-cx,z-cz)
        if d > R and (x,y1-1,z) not in s.b: s.marche(x,y1-1,z,R4,OPP[f],True)
        s.p(x,y1,z,'legion_frise' if d > R else PV)
        if d > R:
            if (x+z)%2 == 0: s.p(x,y1+1,z,R4); s.o(x,y1+2,z,'merlon',f)
            else: s.p(x,y1+1,z,R4+'_dalle',type='bottom')
        elif toit: s.boite(x,y1+1,z,x,y1+4,z,S)
    if toit: cone2(s,cx,cz,y1+4,R+1.6,h or int(R*3.2))
    else: s.boite(cx,y1+1,cz,cx,y1+1,cz,R4); s.p(cx,y1+2,cz,'feu_legion',facing='south',lit=True)
    if ban:
        for i,j,f in ((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')):
            q = (cx+i*(int(R)+1),cz+j*(int(R)+1))
            for y in (y1-5,y1-18):
                if y > y0+4 and (q[0],y,q[1]) not in s.b and (cx+i*int(R),y,cz+j*int(R)) in s.b: s.haut2(q[0],y,q[1],ban,f)
    s.g = g
def epee(s, x,y,z,h=20,axe='x'):
    """épée géante plantée dans la pierre"""
    P = (lambda k,j: (x+k,y+j,z)) if axe == 'x' else (lambda k,j: (x,y+j,z+k))
    for i in range(-2,3):
        for j in range(-2,3):
            if abs(i)+abs(j) < 4: s.p(x+i,y,z+j,R4); s.p(x+i,y+1,z+j,R4+'_dalle',type='bottom') if max(abs(i),abs(j)) == 2 else s.p(x+i,y+1,z+j,R4)
    for j in range(2,h-6):
        s.p(*P(0,j),'legion_email')
        if j > 2:
            for k in (-1,1): s.p(*P(k,j),R4)
    for k in range(-4,5): s.p(*P(k,h-6),'legion_plaque'); s.p(*P(k,h-5),R4) if abs(k) > 2 else None
    for j in range(h-5,h-1): s.p(*P(0,j),'charred_log',axis='y')
    s.p(*P(0,h-1),'legion_plaque')
def lustre(s, x,y,z,h,r=2):
    """lustre : chaîne de h maillons sous y, croix de bois, lanternes au bout des bras"""
    for j in range(h): s.o(x,y-j,z,'chaine')
    Y = y-h; s.p(x,Y,z,'legion_plaque')
    for f,(i,j) in dict(e=(1,0),w=(-1,0),s=(0,1),n=(0,-1)).items():
        for k in range(1,r+1): s.log(x+i*k,Y,z+j*k,x+i*k,Y,z+j*k,'x' if i else 'z')
        s.o(x+i*r,Y-1,z+j*r,'lanterne_haute')
    s.o(x,Y-1,z,'lanterne_haute')
def appliques(s, x0,z0,x1,z1,F,pas=6,h=4,dec=3):
    """lanternes sur les murs d'une pièce rectangulaire (x0..z1 : les cases libres), là où le mur est plein et la place vide"""
    L = [(x,z,f) for x in range(x0+dec,x1+1,pas) for z,f in ((z0,'south'),(z1,'north'))]+[(x,z,f) for z in range(z0+dec,z1+1,pas) for x,f in ((x0,'east'),(x1,'west'))]
    for x,z,f in L:
        b = (x-DV[f][0],z-DV[f][2])
        if all(s.b.get((b[0],y,b[1]),('air',))[0] in (R4,PV,'legion_frise','scorched_rock') for y in (F+h,F+h+1)) and all((x,y,z) not in s.b for y in range(F+h-1,F+h+3)): s.o(x,F+h,z,'console',f); s.o(x,F+h+1,z,'lanterne')
def leve_ici(s, x,y,z,troupe='ligne',r=6):
    """pose un brasier de levée à la place libre la plus proche (deux de haut, tour dégagé, sol plein)"""
    L = lambda q: s.b.get(q,('air',))[0]; mou = lambda e: e == 'air' or e.startswith('legion_tapis')
    def sol(q):
        e = L(q).split('[')[0]; return q[1] == 0 and q not in s.b or e not in ('air','legion_rail','scarlet_spike','water','eau') and not e.startswith(('pnj','legion_lanterne','legion_fil','legion_bastingage','charred_fence')) and 'escalier' not in e
    C = sorted(((i*i+j*j,x+i,z+j) for i in range(-r,r+1) for j in range(-r,r+1)))
    for _,a,b in C:
        if (a,y,b) in s.b and L((a,y,b)) != 'air': continue
        if all(mou(L((a+i,y+h,b+j))) and sol((a+i,y-1,b+j)) for i in (-1,0,1) for j in (-1,0,1) for h in (0,1)): levee(s,a,y,b,troupe); return a,y,b
    print('pas de place pour une levée',(x,y,z))

def poste(s, x,y,z,yaw,qui='aiguilleur_de_sang',geste='aiguilleur.attente',t=0.,r=3):
    """met un habitant à la case libre la plus proche de (x, y, z)"""
    for _,a,b in sorted(((i*i+j*j,x+i,z+j) for i in range(-r,r+1) for j in range(-r,r+1))):
        if all(s.b.get((a,y+h,b),('air',))[0] == 'air' for h in (0,1,2)) and s.b.get((a,y-1,b),('air',))[0].split('[')[0] in (PV,R4,BO,'legion_plaque','legion_frise'): s.pnj(a,y,b,qui,yaw,geste,t); return a,b
    print('pas de place pour',qui,(x,y,z))
def mages(s, cx,cz,y,yaws,R=5):
    """garde de mages en haut d'une tour : un par direction (yaw : 0 sud, 90 ouest, 180 nord, -90 est), et le brasier qui les relève"""
    for i,w in enumerate(yaws):
        a = math.radians(w); poste(s,round(cx-R*math.sin(a)),y,round(cz+R*math.cos(a)),w,*(('graveur_des_sceaux','graveur.attente') if i%3 == 2 else ('aiguilleur_de_sang','aiguilleur.attente')),t=.3*i)
    leve_ici(s,cx+(2 if yaws[0] != -90 else -2),y,cz,'mage')
