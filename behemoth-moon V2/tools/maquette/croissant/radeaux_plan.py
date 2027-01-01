"""Lot 2 du Croissant : trois radeaux. Meme repere que radeau.py : EAU = couche de la surface, PONT = pont haut, D = dessus du pont."""
from croissant.radeau_plan import F,EAU,PONT,D,TOIT,VOILE,VIE,GENS
V=dict(north=(0,-1),south=(0,1),west=(-1,0),east=(1,0))
class P(dict):
    def p(s,x,y,z,k,g=0):
        assert (x,y,z) not in s,('deux blocs',x,y,z,k,s[x,y,z]);s[x,y,z]=(k,g)
    def lit(s,x,z,f,y=D):   # tete en (x,z), f : du pied vers la tete
        s.p(x,y,z,F('croissant_matelas',f,part='head'),VIE);s.p(x-V[f][0],y,z-V[f][1],F('croissant_matelas',f,part='foot'),VIE)
    def deux(s,n,x,y,z,f):  # meuble de deux cases : la seconde est au sens inverse des aiguilles
        c=dict(north='west',west='south',south='east',east='north')[f];s.p(x,y,z,F(n,f,part='0'),VIE);s.p(x+V[c][0],y,z+V[c][1],F(n,f,part='1'),VIE)
    def perche(s,x,z,haut):
        for y in range(2,haut+1):s.p(x,y,z,'crescent_fence',VIE)
    def fini(s):
        plein=('crescent_log','croissant_quai','croissant_rose','crescent_moss','charred_planks')
        for (x,y,z),(k,g) in list(s.items()):
            if 'croissant_toile' in k:
                f=k.split('facing=')[1].split(',')[0];r=0
                for bit,e in((1,1),(2,-1)):
                    v=s.get((x+e*V[f][0],y,z+e*V[f][1]),('',))[0]
                    if 'croissant_toile' in v and (v.split('facing=')[1][0] in 'ns')!=(f[0] in 'ns'):r|=bit
                s[x,y,z]=(k.replace('raccord=0',f'raccord={r}'),g)
            if k=='crescent_fence':
                q={d:str(any(s.get((x+a,y,z+b),('',))[0].startswith(t) and 'dalle' not in s[x+a,y,z+b][0] for t in plein)).lower() for d,(a,b) in V.items()}
                s[x,y,z]=('crescent_fence['+','.join(f'{a}={b}' for a,b in sorted({**q,'waterlogged':str(y<=EAU).lower()}.items()))+']',g)
        return s
def pecheur():
    """Au ras de l'eau : le pont est la couche de l'eau. Un trou de peche, une lampe au-dessus."""
    B=P();p=B.p;d=EAU+1
    fin={0:(-1,9),2:(0,10),4:(-1,10)}
    for x,(a,b) in fin.items():
        for z in range(a,b+1):
            if not(x==2 and z in(5,6)):p(x,EAU,z,'crescent_log[axis=z]')
    for x in(1,3):
        for z in range(10):p(x,EAU,z,'croissant_quai')
    # tente a deux pentes, ouverte vers l'avant
    for z in range(3):
        p(0,d+1,z,F('croissant_pente_nuit','west'),TOIT);p(1,d+2,z,F('croissant_pente_nuit','west'),TOIT)
        p(3,d+2,z,F('croissant_pente_marche','east'),TOIT);p(4,d+1,z,F('croissant_pente_nuit','east'),TOIT)
        p(2,d+3,z,'croissant_quai_dalle[type=bottom]',TOIT)
        for x in(0,4):p(x,d,z,F('croissant_toile_nuit','east' if x else 'west',raccord=0),TOIT)
    for x,y in((1,0),(2,0),(3,0),(1,1),(2,1),(3,1),(2,2)):p(x,d+y,0,F('croissant_toile_nuit','north',raccord=0),TOIT)
    B.lit(1,1,'north',d);p(3,d,1,F('crescent_chest','west'),VIE);p(3,d,2,F('croissant_fardeaux','west'),VIE);p(2,d,1,F('croissant_natte','south'),VIE)
    # le trou de peche : portique, lampe et ligne qui descend dans l'eau
    for z in(4,7):
        for y in(0,1):p(2,d+y,z,'croissant_piquet',VOILE)
    for z in range(4,8):p(2,d+2,z,'croissant_quai_dalle[type=bottom]',VOILE)
    p(2,d+1,5,'croissant_meduse_s',VIE)
    for y in(0,1):p(2,d+y,6,'croissant_hauban',VIE)
    # sa peche, son feu
    B.deux('etendoir_du_croissant',4,d,5,'west');p(4,d,4,F('croissant_poissons','west'),VIE);p(0,d,4,F('sechoir','east'),VIE)
    p(0,d,7,F('croissant_filet','west'),VIE);p(0,d,8,F('croissant_filet','west'),VIE)
    p(3,d,8,F('feu_croissants','south',lit='true'),VIE);p(1,d,8,F('croissant_pouf','east'),VIE);p(4,d,10,'croissant_amarrage',VIE)
    B.perche(5,3,d+1)
    return B.fini(),{(1,d,6):('pnj:croissant_voyageur_2[geste=repos,t=1,yaw=270]',GENS)}
def double():
    """Deux radeaux relies par une passerelle basse : la table des cartes d'un cote, la vie de l'autre."""
    B=P();p=B.p
    for z in(2,4):
        for x in range(-1,16):p(x,EAU,z,'crescent_log[axis=x]')
    for x in range(-1,7):p(x,EAU,0,'crescent_log[axis=x]')
    for x in range(8,16):p(x,EAU,6,'crescent_log[axis=x]')
    for x in range(6,9):p(x,EAU,3,'croissant_quai')
    for x in(6,8):
        for z in(2,3,4):p(x,PONT,z,'croissant_quai_dalle[type=bottom]')
    for z,f in((2,'north'),(4,'south')):p(7,PONT,z,F('croissant_filet',f),VIE)
    def pont(x0,x1,z0,z1,rose=None):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):p(x,PONT,z,'crescent_log[axis=x]' if z in(z0,z1) else F('croissant_rose_vents','south') if (x,z)==rose else 'croissant_quai')
    pont(0,5,0,5,(3,3));pont(9,14,2,7)
    # auvent cuivre du cartographe : deux pentes sur quatre mats
    for x in(0,5):
        for z in(0,4):
            for y in(0,1):p(x,D+y,z,'croissant_piquet',TOIT)
        for z in(1,2,3):p(x,D+2,z,F('croissant_toile_marche','east',raccord=0),TOIT)
    for x in range(6):
        for y,z,f in((2,0,'north'),(3,1,'north'),(3,3,'south'),(2,4,'south')):p(x,D+y,z,F('croissant_pente_'+('nuit' if x in(1,4) else 'marche'),f),TOIT)
        p(x,D+4,2,'croissant_quai_dalle[type=bottom]',TOIT)
    for x in(0,5):p(x,D+3,2,F('croissant_toile_marche','east',raccord=0),TOIT)
    p(2,D+3,2,'croissant_meduse_s',VIE)
    B.deux('table_des_cartes',2,D,1,'south')
    p(0,D,1,F('croissant_atlas','east'),VIE);p(0,D,2,F('croissant_atlas','east'),VIE)
    p(1,D,4,F('croissant_etal','south'),VIE);p(2,D,4,F('croissant_etal','south'),VIE);p(1,D+1,4,F('croissant_carte','south'),VIE)
    p(5,D,1,F('croissant_voiles','west'),VIE)
    p(0,D,5,F('croissant_lunette','south'),VIE)
    # l'autre radeau : mat, voile en escalier, tente basse ouverte vers la passerelle
    for y in range(D,D+9):p(10,y,3,'croissant_piquet',VOILE)
    for i,h in enumerate((8,7,6,5)):
        p(10+i,D+2,2,F('croissant_vergue','north'),VOILE)
        for y in range(D+3,D+h+1):p(10+i,y,2,F('croissant_toile_'+('marche' if i%2 else 'nuit'),'north',raccord=0),VOILE)
    for z in range(3,7):
        p(14,D,z,F('croissant_toile_nuit','east',raccord=0),TOIT);p(14,D+1,z,F('croissant_pente_nuit','east'),TOIT);p(13,D+2,z,F('croissant_pente_nuit','east'),TOIT);p(12,D+2,z,F('croissant_frange_nuit','west'),TOIT)
    for y in(0,1):p(13,D+y,3,F('croissant_toile_nuit','north',raccord=0),TOIT)
    for z in(3,6):
        for y in(0,1):p(12,D+y,z,'croissant_piquet',TOIT)
    B.lit(13,4,'east');B.lit(13,5,'east');p(13,D+1,5,'croissant_meduse_s',VIE)
    p(13,D,6,F('croissant_fardeaux','west'),VIE)
    p(10,D,5,F('feu_croissants','south',lit='true'),VIE);p(10,D,7,F('croissant_banc','north'),VIE)
    p(14,D,7,F('crescent_chest','north'),VIE);p(13,D,7,F('croissant_prunelles','north'),VIE);p(9,D,7,'croissant_amarrage',VIE);p(14,D,2,F('croissant_filet','north'),VIE)
    B.perche(15,5,D+1);p(15,D+2,5,'croissant_meduse',VIE);p(9,D,6,F('croissant_carillon','south'),VIE)
    return B.fini(),{(3,D,2):('pnj:croissant_cartographe_3[geste=repos,t=1,yaw=180]',GENS),(9,D,4):('pnj:croissant_voyageur_1[geste=repos,t=2,yaw=300]',GENS),(11,D,6):('pnj:crescent_mage[geste=repos,t=1,yaw=20]',GENS)}
def epave():
    """Eventre par un eperon de la Legion. Le seul radeau du peuple avec une lampe orange."""
    B=P();p=B.p
    for x,a,b in((0,-1,9),(2,-1,7),(4,-1,6)):
        for z in range(a,b+1):p(x,EAU,z,'crescent_log[axis=z]')
    for x in range(4,9):p(x,EAU,7,'crescent_log[axis=x]')          # le rondin arrache, reste coince de travers
    B.perche(-1,3,PONT)          # la perche, cassee, tient encore l'epave en place
    trous={(5,4),(3,4),(4,5),(5,5),(5,6),(4,6),(3,6),(3,5),(5,2),(5,0)}
    brule={(4,3),(4,4),(3,5),(5,4),(5,3),(2,6),(2,5)};mousse={(0,0),(0,1),(1,0),(0,4),(1,3),(2,0)}
    for x in range(6):
        for z in range(7):
            if (x,z) not in trous:p(x,PONT,z,'charred_planks' if (x,z) in brule else 'crescent_moss' if (x,z) in mousse else 'crescent_log[axis=z]' if x==0 else 'croissant_quai')
    # la pointe du belier, cassee net dans le flanc
    p(5,PONT,4,F('legion_proue','west'),VIE);p(6,PONT,4,'charred_log[axis=x]',VIE);p(7,PONT,4,'charred_log[axis=x]',VIE)
    # tente en loques
    for x in(0,1,2):p(x,D,0,F('croissant_toile_nuit','north',raccord=0),TOIT)
    for x in(0,1):p(x,D+1,0,F('croissant_pente_nuit','north'),TOIT)
    p(0,D,1,F('croissant_toile_nuit','east',raccord=0),TOIT);p(0,D+1,1,F('croissant_toile_nuit','east',raccord=0),TOIT);p(0,D+2,1,F('croissant_pente_nuit','north'),TOIT)
    for y in(0,1):p(0,D+y,2,'croissant_piquet',TOIT)
    p(0,D+2,2,F('croissant_frange_nuit','south'),TOIT)
    # mat casse net ; la lampe orange est restee accrochee au moignon ; la voile s'est affalee sur le mat tombe
    for y in range(D,D+3):p(2,y,3,'croissant_piquet',VOILE)
    p(2,D+3,3,'croissant_lanterne',VIE)
    for x in range(3,8):p(x,D,1,'crescent_log[axis=x]',VOILE)
    for x,t in((3,'nuit'),(4,'marche'),(6,'nuit')):p(x,D,2,F('croissant_pente_'+t,'south'),VOILE) if x!=6 else None
    p(3,D,0,F('croissant_pente_marche','north'),VOILE);p(4,D,0,F('croissant_pente_nuit','north'),VOILE)
    # ce qu'ils ont laisse
    p(1,D,1,F('croissant_duvet','south'),VIE);p(2,D,1,F('croissant_duvet','east'),VIE)
    p(0,D,5,F('crescent_chest','east'),VIE);p(0,D,6,'croissant_amarrage',VIE);p(2,D,5,F('feu_croissants','east',lit='false'),VIE);p(1,D,6,F('croissant_fardeaux','north'),VIE)
    for x,z in((0,4),(1,3)):p(x,D,z,'violet_tuft',VIE)
    return B.fini(),{}
