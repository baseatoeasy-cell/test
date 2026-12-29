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
