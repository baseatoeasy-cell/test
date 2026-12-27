"""I to III, played by the war itself (guerre.py) from one order of battle (campagne.py)."""
import math,numpy as np
import anim as M, vivants as V, magie as X, armees as A
from plateau import wob,k01,front,ramp
from vivants import Being
import plans as Q, campagne as K, ouverture as O, tenue as H
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,flat,colossus
ARCH=['archer_jade','archer_ivoire','archer']
def p03(S):
    """Behind the bows, the mages of the Vale open their books; further back the golems wake."""
    clear(S,-60,-6,-16,40); keep=A.unit; A.unit=lambda *a,**k:[]
    try: O.p03(S,-9.8)
    finally: A.unit=keep
    A.unit(S,ARCH,0,8.6,-16,44,3,1.55,1.6,3); A.unit(S,['lancier_jade','lancier_ivoire','lancier'],0,3.3,-10,44,3,1.35,1.5,4)
def p05(S):
    """Behind the breakers: the engravers of seals, and the needlers of blood."""
    U=A.unit; A.unit=lambda S,n,sd,d,*a,**k:U(S,n,sd,d+2.,*a,**k) if n in('graveur_des_sceaux','aiguilleur_de_sang','titan_de_korvath') else []
    try: O.p05(S,2.)
    finally: A.unit=U
    A.unit(S,'briseur_ecarlate',1,4.9,13,60,2,1.7,1.8,5); A.unit(S,'legionnaire_de_ligne',1,0.,13,60,3,1.25,1.45,3)
def p06(S):
    """Every bow of the Vale at once; behind them the mages, whose crystals leave with the arrows."""
    clear(S,-46,2,-30,16); zone(S,(-34,20,-14,40,0,14),400); f=front(8); z=L0(S,f-16,2)
    S.cam=C([(0,f-22.6,-9.4,z+3.0),(.9,f-22.0,-8.8,z+3.1),(2.6,f-19.6,-8.,z+5.4)]); S.to=C([(0,f-14,3,z+1.5),(.9,f-12.5,5,z+2.2),(1.7,f-4,10,z+5.2),(2.6,f+6,16,z+6.6)]); S.fov=lambda t:62.; S.shake=lambda t:.12
    def b(w):
        K.eye(S,w); o={'shield':'hold','spear':'hold','bow':[(-99,'hold'),(-1.12,'volley')],'mage':[(-99,'hold'),(-.12,'volley')],'heal':[(-99,'hold'),(-.2,'volley')],'golem':'hold'}; K.army(w,0,-12,84,0.,o,seed=0)
        K.army(w,1,-14,84,27.,{'*':[(-99,'hold'),(-2.,'march',1.5)]},seed=1)
    K.go(S,b,4.,flags=7,cap=(330,0,0,40,0))
def p07(S):
    """Under the volley: the Legion walks behind its shields; the crystals open them."""
    f=front(10); z=L0(S,f+8,8); zone(S,(-6,26,-10,40,0,10),400); g=S.g; H_=[(1.30,front(14)+8.4,14.),(1.62,front(21)+10.,21.4),(1.86,front(9)+11.6,9.4),(2.1,front(28)+8.,27.6),(2.3,front(17)+12.4,18.4)]; AR=[]; hit=[]
    for i in range(170):
        y=-4+40*g.random(); x=front(y)+4+13*g.random(); t=.15+2.2*g.random(); AR.append((t-.9,(x-26,y+g.normal()*2,z+3),(x,y,L0(S,x,y)+(.9 if g.random()<.5 else -.1)),30.,6.)); (sparks(S,t,x,y,z+1.6,7,3.) if i%2 else None); (hit.append((t,x,y)) if i%9==0 else None)
    X.arrows(S,AR)
    for t,x,y in H_:
        a=np.array([x-24,y-3,z+4.]); b_=np.array([x,y,z+.6]); X.shard(S,lambda T,a=a,b_=b_,t=t:a+(b_-a)*np.clip((T-t+.9)/.9,0,1)[:,None]+np.array([0,0,1.])*(28*np.clip((T-t+.9)/.9,0,1)*(1-np.clip((T-t+.9)/.9,0,1)))[:,None],lambda T:.6+0*T,t-.9,t,spin=9.); S.dust(t,x,y,34,9,2.2,(.12,.20,.20),up=7,life=1.1,a=.34); flash(S,t,x,y,z+1,22,2.2,3); sparks(S,t,x,y,z+1,70,9,(1.2,8.,9.)); S.lamp(lambda t_,x=x,y=y:np.array([x,y,z+2]),lambda t_,t=t:0. if t_<t else 7000*math.exp(-(t_-t)*6),(.3,.95,.9),1.5)
    lens(S,f+3,-6,z+4,1100,(.7,.9,1.)); S.cam=C([(0,f+1.6,-6.8,z+1.7),(3.2,f-1.2,-4.4,z+2.3)]); S.to=C([(0,f+7.0,6,z+3.2),(.9,f+7.6,8,z+2.2),(3.2,f+6.6,14,z+1.7)]); S.fov=lambda t:60.; S.shake=lambda t:.12+min(1.4,sum(1.0*math.exp(-(t-q[0])*5) for q in H_ if t>=q[0]))
    def b(w):
        K.eye(S,w); K.army(w,1,-8,70,9.5,{'line':[(-99,'march',1.35)],'*':[(-99,'march',1.35)],'needle':[(-99,'march',1.35)]},seed=1,without=('beast',)); w.shieldup=True
        for t,x,y in H_: w.blast(t,x,y,3.2,7.,7.,side=0,warn=.25)
        for t,x,y in hit: w.blast(t,x,y,.95,1.3,1.6,side=0,warn=0)
    tr=K.go(S,b,2.,flags=6,arrows=False); tr.cover=('legionnaire_de_ligne',.10,9.)
def p08(S):
    """The answer in blood: needles and rays against a veil of jade, and the Vale that shoots back from under it."""
    f=front(8); x0,y0=f-10.5,9.; R=5.6
    with K.quiet(S,stand=True): O.p08(S)
    S.occ=[]; out=lambda x,y:math.hypot(x-x0,y-y0)<R+.8 or (y<y0 and abs(x-x0-1)<9)
    def b(w):
        K.eye(S,w); w.solid.append((x0,y0,R+.3)); K.army(w,0,-10,70,3.6,{'shield':'guard','spear':'hold','bow':'shoot','golem':'hold'},skip=out,seed=0); K.army(w,1,-16,70,11.,{'*':[(-99,'march',1.0)],'needle':'shoot','seal':'shoot'},seed=1)
    K.go(S,b,3.,flags=6)
def p09(S):
    """Bronze and tusks charge the wall of spears. From the wing the riders of the Vale turn and shoot: they never go in."""
    f=front(8)-1.; fl=lambda y:f; z=L0(S,f,8); clear(S,-40,4,-30,8); zone(S,(-24,24,-8,40,0,9),450); g=S.g; tm=1.35; S.clock=lambda t:t if t<1.25 else 1.25+(t-1.25)*.42 if t<2.2 else 1.649+(t-2.2)*.42+.31*max(0,t-2.4)**1.5; S.Tw=S.clock(S.T)
    S.cam=C([(0,f+1.2,-16.4,z+4.2),(1.25,f+1.6,-12.6,z+3.7),(3.2,f+1.0,-10.2,z+3.4)]); S.to=C([(0,f+1.0,5,z+1.0),(1.25,f+1.0,5,z+1.0),(3.2,f+.8,6,z+1.0)]); S.fov=lambda t:62-6*k01(.2,1.4,t); S.shake=lambda t:.35+1.3*math.exp(-max(0,t-1.3)*2.6)*(t>1.3)
    def b(w):
        K.eye(S,w,.9); K.army(w,0,-2.6,72,0.,{'shield':'guard','spear':'hold','bow':'shoot'},line=fl,seed=0,width=20,alley=1.2,heavy=False)
        for r,(d,v) in enumerate(((19.6,7.4),(26.6,7.4),(33.6,7.2))):
            K.rows(w,'cavalier_de_bronze',1,f+d,-1.+1.7*(r%2),1,22,1,3.3,-90,[(-99,'hold'),(-1.6+.02*r,'charge',v)],seed=r)
        w.unit('molosse_de_garde_de_korvath',1,[(f+16.4+.9*(i%2),.65+3.3*i) for i in (0,1,3,4,6,7,9,11,13)],-90,[(-99,'hold'),(-1.9,'charge',6.6)]); w.unit('tusker',1,[(f+23.,5.6+9.9*i) for i in range(6)],-90,[(-99,'hold'),(-1.6,'charge',6.2)])
        for i,y in enumerate(np.arange(-1.,62,3.3)): w.strike(tm+.05*(i%4),f+.9,y,90,270,0.,1.75,6.,5.2,.05,.8,1,warn=0,m=3) if i%3!=2 else w.blast(tm+.10+.04*(i%3),f+1.5,y,1.3,2.4,2.6,side=0,warn=0)
        K.army(w,1,-12,72,44,{'*':[(-99,'march',2.2)]},line=fl,seed=1,without=('beast',)); w.unit(['cavalier_jade','cavalier_ivoire','cavalier'],0,[(f-3.8,-9.)]*8,90,[(-99,'ride',5.2,(5.2,2.6))]) if False else w.unit(['cavalier_jade','cavalier_ivoire','cavalier'],0,[(f-7.0+4.2*math.sin(a),-6.8+3.0*math.cos(a)) for a in np.linspace(0,6.283,7,endpoint=False)],90,[(-99,'ride',5.2,(2.8,4.2))])
    for i,y in enumerate(np.arange(-1.,40,3.3)): sparks(S,tm+.05*(i%4),f+.9,y,z+1.7,46,6.); S.dust(tm,f+1,y,9,6,1.5,(.24,.19,.15),up=2,life=1.,a=.18)
    S.jolt=(tm,fl,13.); K.go(S,b,2.6,flags=5,dusty=1.)
    tr=S.troops; tr.extra={}         # the horses that are stopped by the spears rear up
    for i,n in enumerate(tr.w.names):
        if n!='cavalier_de_bronze' or tr.w.dead[i]<9: continue
        T=np.arange(.9,S.Tw,.02); x=tr.at(i,T)[:,0]; k=np.nonzero(x<f+4.6)[0]
        if len(k): t0=max(1.12,float(T[k[0]])+.10*max(0.,float(x[-1]-f-1.5)))+.07*float(g.random()); tr.extra[i]=lambda q,t0=t0,d=36+12*float(g.random()),h=.30+.25*float(g.random()),r=float(g.random())*6:V.rear(q,t0,t0+.40,t0+.44+h,t0+1.0+h,d,r)
    print('cabres',len(tr.extra),round(float(f),2),sorted(tr.extra)[:8],flush=True)
def runners(S,side,f,v,seed):
    pass
def p10(S):
    """The line of the Vale runs, whole: shields and spears, golems among them. The bows stay behind, and shoot over."""
    clear(S,-60,0,-16,3); zone(S,(-30,14,-10,40,0,8),300); f=front(6); z=L0(S,f-16,4); v=4.6; Xx=lambda t:f-21+v*(t+.7); S.cam=lambda t:np.array([Xx(t)+4.8-1.0*t,-6.4+.5*t,z+2.0+.10*math.sin(t*10.6)]); S.to=lambda t:np.array([Xx(t)-1.8-.3*t,5.2,z+1.6]); S.fov=lambda t:62.; S.shake=lambda t:.42
    def b(w):
        o=[(-99,'hold'),(-1.6,'charge',v)]; x=f-21+v*.7-v*.0-1.; N=[['rempart_jade','lancier_jade','rempart_ivoire','lancier_ivoire','rempart','lancier'],['lancier','eclaireuse_jade','lancier_ivoire','lancier_jade']]
        for r in range(8): K.rows(w,N[r%2]+(['gardien_espadon','gardien_gantelets'] if r==0 else []),0,x-4.6*1.6+.6-r*1.75,-1.4+.6*(r%2),1,40,1,1.45,90,[(-99,'hold'),(-1.6-.05*(r%3),'charge',v)],seed=r,jit=.16)
        K.rows(w,'golem_de_selenite',0,x-4.6*1.6-5.,7.,1,6,1,11,90,[(-99,'hold'),(-2.,'charge',3.9)],seed=20)
    K.go(S,b,3.,flags=5,arrows=False,dusty=1.2)
def p11(S):
    """The Legion runs at us, whole."""
    zone(S,(-4,30,-10,30,0,8),400); v=4.2; f=front(4); z=L0(S,f+3,3); lens(S,f-2,-1.5,z+3.4,1100); S.cam=C([(0,f-2.6,.6,z+1.05),(2.4,f-5.4,1.,z+1.15)]); S.to=C([(0,f+8,1.6,z+2.0),(2.4,f+4.6,1.9,z+1.75)]); S.fov=lambda t:60.; S.shake=lambda t:.25+.5*k01(.6,2.3,t)
    def b(w):
        for r in range(8): K.rows(w,['legionnaire_de_ligne']*3+['briseur_ecarlate'] if r%3 else 'legionnaire_de_ligne',1,f+9.8+v*1.4+r*1.8,-17+.7*(r%2),1,42,1,1.5,-90,[(-99,'hold'),(-1.4-.05*(r%3),'charge',v)],seed=r,jit=.16)
        for y,n in ((-7,'tusker'),(4.6,'molosse_de_garde_de_korvath'),(12.,'tusker'),(22,'molosse_de_garde_de_korvath'),(30,'tusker')): w.unit(n,1,[(f+13.4+v*1.4,y)],-90,[(-99,'hold'),(-1.4,'charge',v+.35)])
        K.rows(w,'titan_de_korvath',1,f+27.,-12,1,6,1,11,-90,[(-99,'hold'),(-1.8,'charge',3.4)],seed=30)
    K.go(S,b,2.8,flags=5,arrows=False,dusty=1.2)
def p12(S):
    """The shock. Time holds its breath."""
    tm=.62; S.clock=lambda t:t if t<.55 else .55+(t-.55)*.26 if t<1.85 else .888+((t-1.85)-.37*(1-math.exp(-(t-1.85)*2.))*1.); S.Tw=S.clock(S.T); zone(S,(-14,14,-10,40,0,8),400); f=front(4); fl=lambda y:f; z=L0(S,f,-6); g=S.g
    S.cam=C([(0,f-2.6,-13.6,z+6.4),(.6,f-2.0,-12.4,z+5.8),(1.8,f-.8,-10.6,z+4.9),(3.6,f+.4,-9.6,z+4.5)]); S.to=C([(0,f,3,z+.8),(1.6,f+.1,1.8,z+.7),(3.6,f,1.8,z+.7)]); S.fov=lambda t:58-5*k01(.4,1.7,t); S.shake=lambda t:.3+1.2*math.exp(-max(0,t-.62)*2.4)*(t>.6); v=4.6
    def b(w):
        K.eye(S,w,.9); gap=v*(tm+1.5)
        for r in range(7):
            K.rows(w,[['rempart_jade','lancier_jade','rempart_ivoire','gardien_espadon','lancier','rempart'],['lancier_jade','lancier_ivoire','lancier','eclaireuse_jade']][r%2],0,f-gap-.55-r*1.95,-5.2+.8*(r%2),1,35,1,1.7,90,[(-99,'hold'),(-1.75,'charge',v),(1.0,'fight')],seed=r,jit=.14); K.rows(w,['legionnaire_de_ligne']*3+['briseur_ecarlate'],1,f+gap+.55+r*1.95,-5.6+.8*(r%2),1,35,1,1.7,-90,[(-99,'hold'),(-1.75,'charge',v),(1.0,'fight')],seed=r+20,jit=.14)
        for s,n in ((0,'golem_de_selenite'),(1,'titan_de_korvath')): K.rows(w,n,s,f-(1-2*s)*(gap+7.),5.+5*s,1,5,1,12,90-180*s,[(-99,'hold'),(-2.,'charge',3.4),(1.4,'fight')],seed=30+s)
        for i,y in enumerate(np.arange(-3.6,50,1.55)):
            if i%4==1: w.blast(tm+.05*(i%3),f+.5,y,1.15,6.2,6.6,side=0,warn=0,m=3,to=(2.2,0))
            if i%4==3: w.blast(tm+.05*(i%3),f-.5,y,1.1,5.6,6.0,side=1,warn=0,m=3,to=(-2.2,0))
    for i,y in enumerate(np.arange(-3.6,50,1.55)): tt=tm+.03*(i%5); sparks(S,tt,f,y,z+1.4,30,4.6); S.dust(tt,f,y,7,3,1.3,(.24,.19,.15),up=2.2,life=1.3,a=.24)
    K.go(S,b,2.4,flags=4,arrows=False,dusty=1.)
def p13(S):
    """Down the line of the fight."""
    zone(S,(-16,18,-12,50,0,9),450); f=front(0); z=L0(S,f,0)
    S.cam=C([(0,f-4.2,-10.6,z+3.7),(2.,f-3.4,-7.0,z+3.1),(4.,front(4)-3.0,-3.6,z+2.7)]); S.to=C([(0,f-.4,3.,z+1.0),(2.,f-.6,6.,z+1.0),(4.,front(8)-.8,9,z+1.1)]); S.fov=lambda t:58.; S.shake=lambda t:.26; lens(S,f-4,-6,z+4,700,(1.,.8,.62))
    def b(w): K.eye(S,w,1.); K.mess(w,(-10,10,-7,58),seed=13); K.shots(w,-4,60,14,seed=13); w.unit('golem_de_selenite',0,[(front(14)-3,14),(front(38)-3,38)],90,[(-99,'fight')]); w.unit('titan_de_korvath',1,[(front(20)+4,20),(front(44)+3,44)],-90,[(-99,'fight')])
    K.go(S,b,5.,flags=4)
def p14(S):
    """The wall of the Vale: shields that take the blow, spears that answer between them; the Legion that comes on, wave after wave."""
    with K.quiet(S): H.p14(S)
    S.occ=[]; f=front(9); z=L0(S,f,6); fl=lambda y:f; near=lambda k,x,y:-4.<y<18 and abs(x-f)<3.6
    def b(w):
        w.solid+=[(f+q,y,1.5) for q in(-1.6,1.7) for y in np.arange(-3,17.5,1.7)]; K.eye(S,w,.8); K.army(w,0,-3.2,64,0.,{'shield':'fight','spear':'fight','golem':'hold'},line=fl,cut=near,seed=0,width=22,alley=3.); K.army(w,1,-3.2,64,.8,{'line':'fight','break':'fight','titan':'hold','beast':'hold'},line=fl,cut=near,seed=1,width=22,alley=3.)
        K.rows(w,['legionnaire_de_ligne','briseur_ecarlate'],1,f+13.,-6,2,22,2.,1.6,-90,[(-99,'hold'),(0,'charge',2.4)],seed=5) if False else None
    S.cam=C([(0,f-3.0,-8.4,z+3.9),(1.8,f-1.4,-7.4,z+3.4),(3.6,f-.2,-6.6,z+3.0)]); S.to=C([(0,f-.2,4,z+.9),(1.8,f+.05,3.4,z+.9),(3.6,f+.2,3.2,z+.8)])
    K.go(S,b,4.,flags=6)
def p15(S):
    """Spell against spell. Around them the battle does not stop."""
    with K.quiet(S,stand=True): H.p15(S)
    S.occ=[]; f=front(9); y0=9.; fl=lambda y:f; sk=lambda x,y:(abs(y-y0)<4.4 or y<y0) and abs(x-f)<10.5
    def b(w): w.solid+=[(f+q,y0,4.6) for q in(-8,-4,0,4,8)]; K.eye(S,w,1.); K.mess(w,(-9,9,y0+4.6,62),line=fl,seed=15,skip=sk); K.shots(w,-8,60,12.5,line=fl,seed=15,skip=sk)
    K.go(S,b,5.,flags=5)
def p16(S):
    """Stone against bronze, in the middle of the others."""
    y0=9.; f=front(y0); co=[(front(17.5)-5.2,17.5),(front(18.5)+6.4,18.5),(front(27)-.5,27.)]
    with K.quiet(S): H.p16(S) if False else Q.p09(S)
    big=[b for b in S.beings]
    for k,(x,y) in enumerate(co): colossus(S,x,y,(3,4,7)[k])
    S.occ=[]
    def b(w): w.solid+=[(f+q,y0,2.3) for q in(-2.6,0,2.8)]+[(x+q,y,2.2) for x,y in co for q in(-1.7,1.7)]; K.eye(S,w,1.); K.mess(w,(-11,11,2,52),seed=16,skip=lambda x,y:math.hypot(x-f,y-y0)<4.6 or y<y0-1 and abs(x-f)<6 or any(math.hypot(x-a,y-b_)<3.8 for a,b_ in co)); K.shots(w,2,54,14.5,seed=16)
    K.go(S,b,5.,flags=4)
def p17(S):
    """All of it, from the sky."""
    f=front(20); z=L0(S,f,10); zone(S,(-44,44,-40,110,2,24),900); g=S.g; clear(S,-60,-8,-60,0); EX=[]
    for k,(x,y,r) in enumerate(((-17,12,6.),(-17.5,52,6.))): X.dome(S,front(y)+x,y,r,-2,9,hits=[(.3*q+.1*k,-1+2*g.random(),g.random()*.8) for q in range(16)],strength=1.4)
    for k in range(9):
        y=-20+k*14; t0=.15+.5*(k%5)+.2*g.random(); s=1 if k%2 else -1; col,nm=((.10,.85,.95),'raival1') if s>0 else ((1.,.09,.04),'raileg1'); X.beam(S,lambda T,y=y,s=s:np.tile([front(y)-s*17,y,z+2.2],(len(T),1)),lambda T,y=y,s=s:np.stack([np.full(len(T),front(y)+s*9.),y+3+2.*np.asarray(T),np.full(len(T),z+.6)],1),t0,t0+1.1,.22,col,5.,nm)
    for k in range(13):
        y=-24+k*9.6+4*g.random(); s=1 if k%2 else -1; t=.35+4.*((k*.618)%1); x=front(y)+s*(6+5*g.random()); EX.append((t,x,y,s)); S.dust(t,x,y,26,9,2.6,(.12,.2,.2) if s>0 else (.22,.12,.09),up=8,life=1.4,a=.34); flash(S,t,x,y,z+1,22,2.6,3 if s>0 else 0); sparks(S,t,x,y,z+1,50,9,(1.2,8.,9.) if s>0 else (11.,3.,.6)); S.lamp(lambda t_,x=x,y=y:np.array([x,y,z+3]),lambda t_,t=t:0. if t_<t else 15000*math.exp(-(t_-t)*5),(.35,.95,1.) if s>0 else (1.,.4,.13),1.5)
    S.cam=C([(0,f-26,-44,z+27),(2.5,f-13,-27,z+20),(5.2,f+2.,-13,z+13.5)]); S.to=C([(0,f-1,4,z-3),(2.5,f,12,z-1),(5.2,f+0,28,z+0)]); S.fov=lambda t:58.; S.shake=lambda t:.12
    def b(w):
        K.mess(w,(-13,13,-36,100),seed=17,step=2.25); K.shots(w,-34,100,16.5,seed=17,rows=2); 
        for y in np.arange(-26,98,20): w.unit('golem_de_selenite',0,[(front(y)-3,y),(front(y+9)-5,y+9)],90,[(-99,'fight')]); w.unit('titan_de_korvath',1,[(front(y+3)+4,y+3),(front(y+13)+4,y+13)],-90,[(-99,'fight')]); w.unit('tusker',1,[(front(y+7)+9,y+7)],-90,[(-99,'fight')]); w.unit('molosse_de_garde_de_korvath',1,[(front(y+11)+6,y+10.6),(front(y+11)+7,y+13.8),(front(y)+8,y-2)],-90,[(-99,'fight')]); 
        for y in (-22,8,38,68): w.unit(['cavalier_jade','cavalier_ivoire','cavalier'],0,[(front(y)-27+3.5*math.sin(a),y+9*math.cos(a)) for a in np.linspace(0,6.283,8,endpoint=False)],90,[(-99,'ride',5.4,(9.,3.6))])
        for k in range(3): K.rows(w,['lancier_jade','rempart_ivoire','lancier','rempart_jade'],0,f-40,-22+k*40,3,12,2.,1.8,90,[(-99,'charge',3.8),(3.5,'fight')],seed=k); K.rows(w,['legionnaire_de_ligne','briseur_ecarlate'],1,f+34,-4+k*40,3,12,2.,1.8,-90,[(-99,'charge',3.8),(3.5,'fight')],seed=k+9)
        for t,x,y,s in EX: w.blast(t,x,y,3.4,7.,8.,side=(0 if s>0 else 1),warn=.4,m=9)
    K.go(S,b,3.5,flags=9,cap=(260,150,40,30,16),dusty=.8)
def p18(S):
    """The guards of the crown break the line. Then a shadow."""
    y0=5.; f=front(y0)
    with K.quiet(S): Q.p10(S)
    S.occ=[]
    def b(w): w.solid+=[(f+q,y0+.2,2.6) for q in(-3,-.5,2)]; K.eye(S,w,1.); K.mess(w,(-11,11,1,50),seed=18,skip=lambda x,y:math.hypot(x-f,y-y0)<4.4 or (y<y0+1 and abs(x-f)<6)); K.shots(w,2,52,14,seed=18)
    K.go(S,b,5.,flags=4)
