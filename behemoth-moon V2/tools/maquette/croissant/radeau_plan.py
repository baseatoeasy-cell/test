"""Le radeau habite, version 1. Repere local : x 0..6, z 0 (arriere) .. 8 (avant). D = premier niveau au-dessus du pont."""
import random,json
EAU,PONT,D=7,8,9;OX,OZ=12,13;W,H,L=31,24,35
F=lambda i,f,**k:(i+'['+','.join(f'{a}={b}' for a,b in sorted(dict(facing=f,**k).items()))+']')
TOIT,VOILE,VIE,GENS=1,2,3,4
def radeau():
    B={}
    def p(x,y,z,k,g=0):
        assert (x,y,z) not in B,('deux blocs',x,y,z,k,B[x,y,z]);B[x,y,z]=(k,g)
    # rondins : quatre, un bloc de plus que le pont a chaque bout
    for x in(0,2,4,6):
        for z in range(-1,10):p(x,EAU,z,'crescent_log[axis=z]')
    # pont ; a l'avant, une marche basse entre les bouts de rondins et le pont
    for x in range(7):
        for z in range(9):
            p(x,PONT,z,'crescent_log[axis=z]' if x in(0,6) else 'croissant_quai_dalle[type=bottom]' if z==8 else 'croissant_quai')
    # demi-tente a l'arriere, ouverte sur l'avant et a droite
    for x in range(6):
        p(x,D,0,F('croissant_toile_nuit','north',raccord=0),TOIT)
        p(x,D+1,0,F('croissant_pente_nuit','north'),TOIT);p(x,D+2,1,F('croissant_pente_nuit','north'),TOIT)
        p(x,D+2,2,F('croissant_frange_nuit','south'),TOIT)
    p(0,D,1,F('croissant_toile_nuit','east',raccord=0),TOIT);p(0,D+1,1,F('croissant_toile_nuit','east',raccord=0),TOIT)
    for x in(0,5):
        for y in(D,D+1):p(x,y,2,'croissant_piquet',TOIT)
    # deux matelas, tete au fond ; la paillasse de l'enfant et sa lampe
    for x in(1,2):p(x,D,1,F('croissant_matelas','north',part='head'),VIE);p(x,D,2,F('croissant_matelas','north',part='foot'),VIE)
    p(4,D,1,F('croissant_duvet','south'),VIE);p(4,D+1,1,'croissant_meduse_s',VIE);p(4,D,2,F('croissant_barque','west'),VIE);p(5,D,1,F('croissant_atlas','south'),VIE);p(3,D,1,F('croissant_natte','south'),VIE);p(3,D,2,F('croissant_natte','south'),VIE)
    # coin des affaires
    p(6,D,0,F('croissant_fardeaux','south'),VIE);p(6,D,1,F('crescent_chest','west'),VIE)
    # mat decale, voile rayee, carre rapiece
    for y in range(D,D+9):p(2,y,3,'croissant_piquet',VOILE)
    for i,x in enumerate(range(0,5)):
        p(x,D+2,4,F('croissant_vergue','south'),VOILE)
        for y in range(D+3,D+8):
            t='nuit' if i%2==0 else 'marche'
            if (x,y) in((1,D+4),):t='nuit'
            p(x,y,4,F('croissant_toile_'+t,'south',raccord=0),VOILE)
        p(x,D+8,4,'croissant_quai_dalle[type=bottom]',VOILE)
    # la vie : feu, marmite, banc, table du voilier
    p(3,D,6,F('feu_croissants','south',lit='true'),VIE)
    p(0,D,6,F('marmite_des_escales','east'),VIE)
    p(0,D,5,F('croissant_poissons','east'),VIE);p(0,D,4,F('croissant_prunelles','east'),VIE)
    p(3,D,4,F('croissant_banc','south'),VIE)
    p(6,D,4,F('table_du_voilier','west',part='0'),VIE);p(6,D,5,F('table_du_voilier','west',part='1'),VIE)
    p(4,D,7,F('croissant_pouf','north'),VIE)
    p(6,D,6,F('croissant_voiles','west'),VIE)
    # amarrage, garde-corps, perche plantee avec sa lampe
    p(0,D,8,'croissant_amarrage',VIE)
    p(6,D,7,F('croissant_filet','east'),VIE);p(0,D,7,F('croissant_filet','west'),VIE)
    for y in range(D-7,D+2):p(7,y,8,f"crescent_fence[east=false,north=false,south=false,waterlogged={'true' if y<=EAU else 'false'},west={'true' if y in(EAU,PONT) else 'false'}]",VIE)
    p(7,D+2,8,'croissant_meduse',VIE)
    # raccords des toiles, comme le bloc les calcule en jeu
    V=dict(north=(0,-1),south=(0,1),west=(-1,0),east=(1,0))
    for (x,y,z),(k,g) in list(B.items()):
        if 'croissant_toile' in k:
            f=k.split('facing=')[1].split(',')[0];r=0
            for bit,s in((1,1),(2,-1)):
                v=B.get((x+s*V[f][0],y,z+s*V[f][1]),('',))[0]
                if 'croissant_toile' in v and (v.split('facing=')[1][0] in 'ns')!=(f[0] in 'ns'):r|=bit
            B[x,y,z]=(k.replace('raccord=0',f'raccord={r}'),g)
    return B
def habitants():
    return {(1,D,6):('pnj:croissant_intendante_1[geste=mijoter,t=1.2,yaw=90]',GENS),(5,D,5):('pnj:croissant_voilier_1[geste=coudre,t=1,yaw=270]',GENS)}
def scene():
    r=random.Random(4);S={}
    for x in range(W):
        for z in range(L):
            h=1+(r.random()<.25)
            for y in range(h):S[x,y,z]='regolith'
            for y in range(h,EAU+1):S[x,y,z]='eau'
    for (x,y,z),v in {**radeau(),**habitants()}.items():S[x+OX,y,z+OZ]=v
    return S
