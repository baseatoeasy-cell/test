"""Navire de guerre de la Légion, trois mâts. Pose un navire dont la poupe regarde le sud ; sert au port et peut se poser seul en mer."""
from legion.style import *
def navire(s, cx, zs, EAU=-2):
    """cx : axe ; zs : poupe (sud) ; la proue est au nord. Pont à y=2 (on marche à 3), entrepont à y=-3 (on marche à -2)"""
    L = 34; BAS_, HAUT_ = -6, 2; s.g = BAS
    def w(z,y):
        l = L-(0 if y > 0 else 1.2 if y > -2 else 1.2+(-1-y)*.8); t = (zs-z)/l
        if t < 0 or t > 1: return -1
        q = 4.5 if t < .5 else 4.5*math.sqrt(max(0,1-((t-.5)/.5)**2.2))
        if t < .14: q = 3.6+.9*t/.14
        return q-{2:0,1:0,0:0,-1:0,-2:.3,-3:.8,-4:1.7,-5:2.8,-6:4.1}[min(2,y)]
    dans = lambda x,y,z: abs(x-cx) <= w(z,y)
    Z = range(zs-L,zs+1); C = set()
    for z in Z:
        for y in range(BAS_,HAUT_+1):
            for x in range(cx-5,cx+6):
                if dans(x,y,z): C.add((x,y,z))
    peau = lambda q: any((q[0]+a,q[1]+b,q[2]+c) not in C for a,b,c in ((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,-1,0)))
    bord = lambda z,y=2: [x for x in range(cx-5,cx+6) if dans(x,y,z) and (not dans(x-1,y,z) or not dans(x+1,y,z) or not dans(x,y,z-1) or not dans(x,y,z+1))]
    for x,y,z in C:
        if y == 2: s.p(x,y,z,'charred_log',axis='z') if x in bord(z) else s.p(x,y,z,BO)
        elif peau((x,y,z)) or z <= zs-30: s.p(x,y,z,'charred_log' if y == 0 else BO if y > -2 else 'charred_planks',**({'axis':'z'} if y == 0 else {}))
        elif y <= -3: s.p(x,y,z,BO if y == -3 else 'charred_planks')
        else: s.p(x,y,z,'air')
    # pavois
    for z in Z:
        for x in bord(z): s.p(x,3,z,'legion_frise'); s.p(x,4,z,BO+'_dalle',type='bottom')
    # hublots de l'entrepont
    for z in range(zs-24,zs-5,4):
        for sg,f in ((-1,'west'),(1,'east')):
            x = next(x for x in (range(cx-5,cx) if sg < 0 else range(cx+5,cx,-1)) if dans(x,1,z)); s.o(x,1,z,'hublot',f)
    # château arrière : la cabine, puis la dunette au-dessus
    ar = range(zs-8,zs+1); s.g = ETAGE
    for z in ar:
        for x in range(cx-5,cx+6):
            if not dans(x,2,z): continue
            if x in bord(z) or z == zs-8: s.boite(x,3,z,x,5,z,BO)
            else: s.vide(x,3,z,x,5,z)
            s.p(x,6,z,BO)
            if x in bord(z): s.p(x,6,z,'charred_log',axis='z'); s.p(x,7,z,'legion_frise'); s.p(x,8,z,BO+'_dalle',type='bottom')
    for x in range(cx-4,cx+5):
        if dans(x,2,zs): s.p(x,6,zs+1,BO+'_dalle',type='bottom'); s.p(x,2,zs+1,BO+'_dalle',type='top') if abs(x-cx) < 4 else None
    for p in range(9): s.p(cx-1+p%3,3+p//3,zs,'legion_rosace',facing='south',part=p); s.BAIES.append((cx-1+p%3,3+p//3,zs))
    for x in (cx-3,cx+3): s.log(x,1,zs,x,8,zs); s.p(x,9,zs,'legion_plaque'); s.p(x,10,zs,'legion_fanal',facing='south',lit=True)
    s.p(cx,7,zs,'legion_plaque'); s.p(cx,8,zs,'legion_plaque'); s.p(cx,9,zs,'legion_fanal',facing='south',lit=True)
    for z in (zs-3,zs-6):
        for sg,f in ((-1,'west'),(1,'east')):
            x = next(x for x in (range(cx-5,cx) if sg < 0 else range(cx+5,cx,-1)) if dans(x,2,z)); s.o(x,4,z,'barreaux',f,raccord=0); s.BAIES.append((x,4,z))
    zp = zs-8; s.vide(cx,3,zp,cx,5,zp); s.p(cx,3,zp,'charred_door',facing='south',half='lower',hinge='left',open=False,powered=False); s.p(cx,4,zp,'charred_door',facing='south',half='upper',hinge='left',open=False,powered=False); s.p(cx,5,zp,BO)
    s.haut2(cx-2,4,zp-1,'legion_banniere_chef','north') ; s.haut2(cx+2,4,zp-1,'legion_banniere_chef','north') if 0 else None
    # montée à la dunette, à bâbord et à tribord
    for x in (cx+3,): s.volee([(x,3+i,zp-4+i) for i in range(4)],'south'); s.vide(x,7,zp,x,8,zp);
    s.p(cx+3,6,zp-1,BO,'x') if 0 else None
    for x in range(cx-4,cx+5):
        if x != cx+3 and dans(x,2,zp): s.o(x,7,zp,'bastingage','north',raccord=0) if x not in bord(zp) else None
    s.o(cx,7,zs-5,'tapis') if 0 else None; s.p(cx,7,zs-5,'legion_carte',facing='north',lit=False)
    # gaillard d'avant, plein : deux marches au-dessus du pont
    zf = zs-26
    for z in range(zs-L,zf+1):
        for x in range(cx-5,cx+6):
            if dans(x,2,z): s.boite(x,3,z,x,4,z,BO); s.p(x,5,z,'legion_frise') if x in bord(z) else None; s.p(x,6,z,BO+'_dalle',type='bottom') if x in bord(z) else None
    for x in (cx-1,cx,cx+1): s.marche(x,3,zf+2,BO,'north'); s.marche(x,4,zf+1,BO,'north'); s.p(x,3,zf+1,BO)
    for x in range(cx-4,cx+5):
        if abs(x-cx) > 1 and dans(x,2,zf) and x not in bord(zf): s.o(x,5,zf,'bastingage','south',raccord=0)
    zb = zs-L; s.log(cx,5,zb+2,cx,5,zb-1,'z'); s.log(cx,6,zb-2,cx,6,zb-4,'z'); s.log(cx,7,zb-5,cx,7,zb-7,'z'); s.p(cx,6,zb-1,BO); s.p(cx,7,zb-4,BO+'_dalle',type='bottom')
    s.o(cx,3,zb-1,'proue','north'); s.o(cx,4,zb-1,'tusker','north')
    # mâts, vergues, voiles : la toile tient sur l'avant du mât
    def mat(z,y0,y1,V):
        s.g = ETAGE
        for y in range(y0,y1+1): s.o(cx,y,z,'mat')
        s.o(cx,y1+1,z,'fleche')
        for y,l,h in V:                                         # vergue à y, demi-largeur l, toile de h blocs dessous
            for x in range(cx-l-1,cx+l+2):
                if x != cx: s.o(x,y,z,'vergue')
            for x in range(cx-l,cx+l+1):
                for j in range(1,h+1): s.o(x,y-j,z-1,'laize','north')
                s.p(x,y,z-1,BO+'_dalle',type='top') if 0 else None
            if h >= 5 and l >= 3:
                c = y-(h+1)//2-1
                for p in range(9): s.o(cx+1-p%3,c+p//3,z-1,'voile','north',part=p)
    mat(zs-4,7,24,[(20,3,5),(23,2,2)]); mat(zs-15,3,31,[(16,5,7),(24,4,6),(29,3,3)]); mat(zs-26-1,5,26,[(16,4,6),(23,3,5)])
    for x in (cx-1,cx+1):
        for z in (zs-14,zs-15,zs-16): s.p(x,25,z,BO+'_dalle',type='bottom')
    s.p(cx,25,zs-14,BO+'_dalle',type='bottom')
    s.haut2(cx,22,zs-14,'legion_banniere_chef','south') if 0 else None
    # ---- pont
    s.o(cx,3,zs-19,'treuil','north',lit=False) if 0 else None
    for sg,f in ((-1,'west'),(1,'east')):
        for z in (zs-11 if sg < 0 else zs-14,zs-20): s.o(cx+3*sg if z > zs-20 else cx+3*sg,3,z,'baliste',f)
    zt = zs-18                                                   # l'écoutille
    s.volee([(cx-1,-2+i,zt+1-i) for i in range(5)],'north'); s.vide(cx-1,2,zt-1,cx-1,2,zt+1)
    s.log(cx-1,-2,zt-2,cx-1,-1,zt-2)
    for z in (zt-2,zt-1,zt,zt+1): s.o(cx-2,3,z,'bastingage','west',raccord=0); s.o(cx,3,z,'bastingage','east',raccord=0)
    s.o(cx-1,3,zt+2,'bastingage','south',raccord=0)
    s.o(cx+2,3,zs-10,'baril') if 0 else None; s.o(cx-3,3,zs-23,'caisse'); s.o(cx-3,4,zs-23,'baril'); s.o(cx+3,3,zs-23,'caisse','east'); s.o(cx-2,3,zs-24,'caisse','east') if 0 else None
    s.p(cx+3,3,zs-9,'legion_gong',facing='north',lit=False) if 0 else None
    # ---- cabine du capitaine
    s.g = BAS
    s.p(cx,3,zs-4,'legion_carte',facing='north',lit=True) if 0 else s.p(cx,3,zs-4,'legion_carte',facing='north',lit=False); s.haut2(cx,3,zs-2,'legion_siege','north'); s.o(cx-2,3,zs-1,'rayonnage','north'); s.o(cx-2,4,zs-1,'rayonnage','north'); s.p(cx+2,3,zs-1,'legion_codex',facing='north',lit=True)
    s.o(cx+3,3,zs-4,'paillasse','south'); s.coffre(cx-3,3,zs-4,'east','navire'); s.o(cx-3,3,zs-5,'caisse','east'); s.o(cx-3,3,zs-6,'baril'); s.haut2(cx+3,3,zs-6,'legion_arsenal','west'); s.o(cx,5,zs-6,'lanterne_haute'); s.o(cx-2,5,zs-3,'lanterne_haute'); s.o(cx,3,zs-6,'tapis') if 0 else None; s.p(cx-3,3,zs-3,'croissant_atlas',facing='east') if 0 else None
    # ---- entrepont : hamacs, baril, balistes de rechange
    s.g = BAS; y = -2
    for z in range(zs-13,zs-5,3): s.o(cx-3,y,z,'paillasse','east'); s.o(cx+3,y,z,'paillasse','west')
    for z in (zs-6,zs-9): s.o(cx-3,y,z-0,'caisse') if (cx-3,y,z) not in s.b or s.b[cx-3,y,z][0] == 'air' else None
    s.coffre(cx+2,y,zs-4,'north','navire'); s.tonneau(cx+1,y,zs-4,'navire'); s.tonneau(cx,y,zs-4,'navire'); s.o(cx-1,y,zs-4,'baril'); s.o(cx,y+1,zs-4,'baril'); s.o(cx-2,y,zs-4,'caisse')
    for z in (zs-17,zs-20): s.haut2(cx+3,y,z,'legion_arsenal','west')
    s.p(cx+1,y,zs-23,'legion_poudre'); s.p(cx,y,zs-23,'legion_poudre'); s.p(cx+2,y,zs-23,'legion_poudre'); s.p(cx+1,y+1,zs-23,'legion_poudre'); s.coffre(cx-1,y,zs-23,'south','navire'); s.tonneau(cx-2,y,zs-23,'navire')
    s.o(cx+1,y,zs-12,'tabouret'); s.p(cx,y,zs-12,BO+'_dalle',type='top'); s.o(cx,y+1,zs-12,'gamelle'); s.o(cx-1,y,zs-12,'tabouret')
    for z in (zs-6,zs-10,zs-15,zs-21): s.o(cx+1,1,z,'lanterne_haute')
    # cages vides, sous le gaillard : les prisonniers que le navire devait ramener
    zc = zs-22
    return dict(pont=(cx,3,zs-13), cabine=(cx+1,3,zs-6), dunette=(cx+1,7,zs-5), entrepont=(cx,-2,zs-15), gaillard=(cx,5,zs-29), w=w)
