"""III: the Vale holds. Shields and spears, spells against spells, stone against bronze."""
import math,numpy as np
import anim as M, vivants as V, armees as A, magie as X, foule as F
from plateau import wob,k01,front
from vivants import Being,gaze
import plans as Q
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,travel,ATT,free,run_in,colossus
def p13(S): Q.p07(S)
def p14(S):
    """The wall of the Vale: shields that take the blow, spears that answer between them, all together."""
    f=front(9); fl=lambda y:f; z=L0(S,f,6); zone(S,(-16,18,-10,40,0,9),420); g=np.random.default_rng(14); N=17; beat=[.62,1.58,2.52,3.45]; thrust=[1.05,2.0,2.95]
    for i in range(N):
        y=-3.2+i*1.24; c=('jade','ivoire','turquoise')[(i//6)%3]; b=Being(V.colour('rempart_jade',c),(f-.62,y),90,seed=i); [b.do(t-.24+.03*((i*5)%4),'parade',.0,1.,.66,fade=.12,out=.24) for t in beat]; S.beings.append(b)
        l=Being(V.colour('lancier_jade',c),None,90,seed=i+40); ks=[(-2,0.)]
        for t in thrust: tt=t+.03*((i*3)%5); l.do(tt-.42,'hast',.44,1.,.95,fade=.16,out=.25); ks+=[(tt-.35,0.),(tt,.55),(tt+.45,.02)]
        kc=C(ks+[(9,0.)]); l.path=lambda T,kc=kc,y=y+.62:np.stack([f-2.15+kc(T)[:,0],np.full(len(T),y)],1); S.beings.append(l)
    for i in range(N):
        y=-3.2+i*1.24+.1*g.normal(); n='briseur_ecarlate' if i%5==3 else 'legionnaire_de_ligne'; x=f+1.12+(.25 if n[0]=='b' else 0); e=Being(n,None,-90,seed=i+80); kx=[(-2,x+.4)]; dead=None
        for j,t in enumerate(beat):
            tt=t+.03*((i*5)%4); q=ATT[n][int(g.integers(2))]; e.do(tt-q[2]*.9,q[0],q[1]-q[2]*.9,1.,q[2]*.9+q[3],fade=.16,out=.22); kx+=[(tt-.4,x+.35),(tt,x),(tt+.3,x+.22)]; S.hits.append((tt,f+.15,y,1.2+.5*g.random()))
            if j<3 and g.random()<.28: dead=thrust[j]+.03*((i*3)%5); break
        if dead: e.L=[l for l in e.L if l[0]<dead-.1]; e.do(dead,'chute',.10,1.05,hold=True,free=True,fade=.12); kx=[q for q in kx if q[0]<dead]+[(dead,x+.2),(dead+.6,x+.75),(dead+3,x+.8)]; S.hits.append((dead,x-.1,y,1.3))
        else: [e.do(t+.05,'impact',0,1.,.4,fade=.08,out=.2,w=.5) for t in thrust[:3:2]]; kx+=[(9,x+.3)]
        kc=C(sorted(kx)); e.path=lambda T,kc=kc,y=y:np.stack([kc(T)[:,0],np.full(len(T),y)],1); S.beings.append(e)
        if dead:       # the next one steps over
            r=Being('legionnaire_de_ligne',C([(-2,f+3.0,y),(dead+.5,f+3.0,y),(dead+1.25,f+1.7,y+.35),(9,f+1.6,y+.35)]),-90,seed=i+120); r.do(dead+1.2,'taille',.1,1.,1.1); S.beings.append(r)
        else: S.beings.append(Being('legionnaire_de_ligne' if i%4 else 'briseur_ecarlate',(f+3.2,y),-90,seed=i+120))
    S.occ+=[(f+q,-3+i*2.,1.4) for q in (-3,-1,1,3.) for i in range(11)]
    kw=dict(line=fl); A.unit(S,['lancier_ivoire','lancier_jade','lancier'],0,3.7,-6,20,1,1.3,1.4,3,occ=False,**kw); bw=A.unit(S,['archer_ivoire','archer_jade'],0,6.6,-10,60,3,1.5,1.7,4,('loop','archerie'),**kw); A.unit(S,['prismiste_jade','prismiste'],0,12.4,-6,40,1,2.4,1.,5,('loop','eclats'),**kw); A.unit(S,'golem_de_selenite',0,16,-4,60,1,7.,1.,6,scale=1.4)
    A.unit(S,'legionnaire_de_ligne',1,4.7,-6,60,3,1.3,1.45,3,**kw); A.unit(S,'briseur_ecarlate',1,9.4,-6,60,2,1.8,1.8,4,**kw); nd=A.unit(S,'aiguilleur_de_sang',1,13.6,-6,60,1,2.,1.,5,('loop','salve'),**kw); mg=A.unit(S,'graveur_des_sceaux',1,16.,-4,60,1,3.4,1.,5,('loop','zone'),**kw); A.seals(S,mg,-3,9,1.3); A.unit(S,'titan_de_korvath',1,20,0,60,1,8.,1.,6,scale=1.4)
    A.clash(S,20,64,14,(-1.4,.8),2.05); Q.volleys(S,bw,nd,14); A.standards(S,None,0,-4,60,5.4,14.,3.); A.standards(S,None,1,-4,60,7.4,14.,3.)
    S.cam=C([(0,f-4.6,-7.0,z+3.3),(1.8,f-2.0,-7.0,z+3.1),(3.6,f+.5,-6.6,z+2.7)]); S.to=C([(0,f-.2,4,z+1.2),(1.8,f+.05,3.4,z+1.1),(3.6,f+.2,3.4,z+1.0)]); S.fov=lambda t:56.; S.shake=lambda t:.18+sum(.7*math.exp(-(t-q)*8) for q in beat if t>=q); lens(S,f-3,-6,z+4,420,(1.,.85,.7))
def p15(S):
    """Spell against spell. Two lights push each other over the field."""
    f=front(9); y0=9.; z=L0(S,f,y0); zone(S,(-18,18,-8,36,0,10),420); g=S.g; TE=3.05; fl=lambda y:f
    xm=C([(-1,.8),(.6,.9),(1.2,-1.0),(1.9,-2.2),(2.5,-.4),(3.0,3.2),(9,3.4)]); P_=lambda T:np.stack([f+xm(T)[:,0]+.10*np.sin(np.asarray(T)*37),np.full(len(np.asarray(T)),y0),z+1.75+.05*np.sin(np.asarray(T)*29)],1)
    GR=[]; VA=[]
    for i,(dx,dy) in enumerate(((0,0),(1.2,2.3),(1.2,-2.3))):
        b=Being(('prismiste_jade','prismiste_ivoire','prismiste')[i],(f-6.3-dx,y0+dy),90+dy*2.,1.04,seed=i); b.do(-.35,'prisme',.4,.55,fade=.3,hold=True); S.beings.append(b); VA.append((f-5.6-dx,y0+dy)); r=Being('graveur_des_sceaux',(f+6.9+dx,y0+dy),-90+dy*2.,1.1,seed=i); r.do(-.35,'rayon',.55,.42,fade=.3,hold=True); r.blast(TE+.10+.05*i,(6.5,dy*1.2),6.2,-250,i+3); S.beings.append(r); GR.append((f+5.9+dx,y0+dy))
    for i,((ax,ay),(bx,by)) in enumerate(zip(VA,GR)):
        w=.15 if i==0 else .085; X.beam(S,lambda T,ax=ax,ay=ay:np.tile([ax+.3,ay,z+1.72],(len(T),1)),P_,.10+.12*i,TE+.35,w,(.08,.62,.75),3.2,'raival%d'%(i>0),i==0,(.35,.95,1.)); X.beam(S,lambda T,bx=bx,by=by:np.tile([bx,by,z+1.85],(len(T),1)),P_,.05+.12*i,TE,w,(1.,.09,.04),3.6,'raileg%d'%(i>0),i==0,(1.,.55,.35)); X.seal(S,(bx-.5,by,z+1.85),.8 if i==0 else .55,-.4,TE,False,-90,strength=5.,spin=2.4)
        X.seal(S,(ax+.6,ay,z+1.72),.62 if i==0 else .45,-.4,TE+.4,False,90,(.12,.85,.95),4.,-2.4,'prisme')
    X.orb(S,P_,lambda T:.20+.06*np.sin(T*23)+.18*M.sm(1.,2.9,T),0.05,TE,(1.,.70,.55),4.,'choc'); S.lamp(lambda t:P_(np.array([t]))[0]+np.array([0,-.8,.3]),lambda t:(1500+900*k01(1.,3.,t))*(1+.25*wob(t,2,11))*k01(.05,.2,t)*(1-k01(TE,TE+.1,t)),(1.,.72,.62),.8)
    p=P_(np.array([TE]))[0]; S.dust(TE,p[0]+3,y0,50,13,2.4,(.13,.20,.20),up=6,life=1.1,a=.32); flash(S,TE,p[0]+3,y0,z+1.4,14,1.9,3); sparks(S,TE,p[0]+4,y0,z+1.5,120,10,(1.4,8.,9.)); S.lamp(lambda t:np.array([p[0]+4,y0-1,z+2.6]),lambda t:0. if t<TE else 14000*math.exp(-(t-TE)*5),(.35,.95,1.),1.5)
    # the needlers slip through the blood; the scouts are waiting
    an=Being('aiguilleur_de_sang',C([(-2,f+2.6,y0-3.4),(.55,f+2.6,y0-3.4),(.56,f-3.2,y0-3.2),(9,f-3.2,y0-3.2)]),C([(-2,-90),(.55,-90),(.56,-60),(9,-60)]),1.,seed=5); an.do(-.3,'teleportation',.0,1.45,.8,fade=.1); an.do(.62,'salve',.35,1.2,.7,fade=.12); an.do(1.52,'chute' if 'chute' in V.skel('aiguilleur_de_sang').clips else 'attente',.1,1.05,hold=True,fade=.12) if False else an.blast(1.52,(2.6,.8),3.2,-200,8); S.beings.append(an)
    for x,y,t in ((f+2.6,y0-3.4,.5),(f-3.2,y0-3.2,.56)): g2=np.random.default_rng(int(t*100)); n=90; q=g2.normal(size=(n,3)); S.sim.add(n,t0=t-.06+.12*g2.random(n),life=.35+.5*g2.random(n),x=x+q[:,0]*.3,y=y+q[:,1]*.3,z=z+1.1+q[:,2]*.6,vx=q[:,0]*2,vy=q[:,1]*2,vz=q[:,2]*2+.8,drag=2.,rise=.5,s0=.10,s1=.24,a=.6,kind=1,r=.30,g=.01,b=.015)
    ec=Being('eclaireuse_ivoire',C([(-2,f-7.0,y0-4.6),(.75,f-6.8,y0-4.5),(1.45,f-4.2,y0-3.6),(1.9,f-3.8,y0-3.4),(9,f-3.8,y0-3.4)]),face(1,.55),seed=6); ec.do(1.06,'assaut',.0,1.,1.3,fade=.15,out=.4); S.beings.append(ec); S.hits.append((1.52,f-3.4,y0-3.3,1.3))
    X.arrows(S,[(.95+.06*k,(f-3.2,y0-3.,z+1.6),(f-6.6,y0-1.6+.5*k,z+1.),26.,.1) for k in range(3)],(1.,.10,.05),'aiguille',(7.,.8,.3))
    sk=lambda x,y:(abs(y-y0)<3.9 or y<y0) and abs(x-f)<10.5; bw=A.unit(S,['archer_jade','archer_ivoire','archer'],0,12,-8,60,3,1.6,1.7,4,('loop','archerie'),skip=sk,line=fl); A.unit(S,['prismiste_jade','prismiste','prismiste_ivoire'],0,9.6,y0+5,60,2,2.3,1.8,5,('loop','eclats'),skip=sk,line=fl); mg=A.unit(S,'graveur_des_sceaux',1,10.,y0+5,60,2,3.,2.2,5,('loop','zone'),skip=sk,line=fl); A.seals(S,mg,-3,9,1.3); nd=A.unit(S,'aiguilleur_de_sang',1,14.6,-8,60,2,1.9,1.8,6,('loop','salve'),skip=sk,line=fl); A.unit(S,'legionnaire_de_ligne',1,19,-8,60,3,1.3,1.5,6,line=fl); A.clash(S,y0+5.4,62,15,(-2.2,0,2.2),2.1); Q.volleys(S,bw,nd,15); A.standards(S,None,0,-8,60,16); A.standards(S,None,1,-8,60,18)
    for k in range(5):      # others trade rays behind
        y=y0+8+k*6.; t0=.2+.55*k; X.beam(S,lambda T,y=y:np.tile([f-9,y,z+1.8],(len(T),1)),lambda T,y=y:np.tile([f+9.5,y+1.5,z+1.4],(len(T),1)),t0,t0+.9,.12,(.10,.85,.95),4.,'raival1',False) if k%2 else X.beam(S,lambda T,y=y:np.tile([f+9.5,y,z+1.9],(len(T),1)),lambda T,y=y:np.tile([f-9,y-1.,z+1.2],(len(T),1)),t0,t0+.9,.12,(1.,.09,.04),4.,'raileg1',False)
    S.dark=lambda t:.72; S.cam=C([(0,f-6.6,-1.2,z+2.6),(1.6,f-3.4,-.4,z+2.0),(2.9,f+.2,-1.6,z+1.9),(4.0,f+1.4,-2.6,z+2.1)]); S.to=C([(0,f+1.,y0,z+1.8),(1.6,f-2.4,y0,z+1.7),(2.9,f+2.2,y0,z+1.9),(4.0,f+4.4,y0,z+2.5)]); S.fov=lambda t:62.; S.shake=lambda t:.22+.3*k01(1.,2.8,t)+(1.6*math.exp(-(t-TE)*3) if t>=TE else 0)
def p16(S):
    """Three of jade against three of bronze."""
    Q.p09(S); y0=9.; f=front(y0)
    for k,(x,y,sd) in enumerate(((-5.2,17.5,3),(6.4,18.5,4),(-.5,27.,7))): colossus(S,front(y)+x,y,sd)
def p17(S):
    """All of it, from the sky."""
    f=front(20); z=L0(S,f,10); zone(S,(-44,44,-40,110,2,24),900); g=S.g; clear(S,-60,-8,-60,0)
    co=[(front(y)+x,y) for x,y in ((1.,-14),(-2.,6),(2.,25),(-1.5,44),(1.,66),(0,88))]
    for k,(x,y) in enumerate(co): colossus(S,x,y,k+2)
    Q.melee(S,-34,112,17,(-4.8,-2.4,0,2.4,4.8),2.0,kills=.35,skip=lambda x,y:any(math.hypot(x-a,y-b)<4. for a,b in co),reserve=1.)
    for k,(x,y,r) in enumerate(((-15,12,6.),(-15.5,52,6.))): X.dome(S,front(y)+x,y,r,-2,9,hits=[(.3*q+.1*k,-1+2*g.random(),g.random()*.8) for q in range(16)],strength=1.4)
    for k in range(9):
        y=-20+k*14; t0=.15+.5*(k%5)+.2*g.random(); s=1 if k%2 else -1; col,nm=((.10,.85,.95),'raival1') if s>0 else ((1.,.09,.04),'raileg1'); X.beam(S,lambda T,y=y,s=s:np.tile([front(y)-s*15,y,z+2.2],(len(T),1)),lambda T,y=y,s=s:np.stack([np.full(len(T),front(y)+s*9.),y+3+2.*np.asarray(T),np.full(len(T),z+.6)],1),t0,t0+1.1,.22,col,5.,nm)
    for k in range(13):
        y=-24+k*9.6+4*g.random(); s=1 if k%2 else -1; t=.35+4.*((k*.618)%1); x=front(y)+s*(8+5*g.random()); S.dust(t,x,y,26,9,2.6,(.12,.2,.2) if s>0 else (.22,.12,.09),up=8,life=1.4,a=.34); flash(S,t,x,y,z+1,22,2.6,3 if s>0 else 0); sparks(S,t,x,y,z+1,50,9,(1.2,8.,9.) if s>0 else (11.,3.,.6)); S.lamp(lambda t_,x=x,y=y:np.array([x,y,z+3]),lambda t_,t=t:0. if t_<t else 15000*math.exp(-(t_-t)*5),(.35,.95,1.) if s>0 else (1.,.4,.13),1.5)
        for q in S.crowd.I:
            if 'fly' not in q and q.get('n') and not q['path'] and V.base(q['n']) not in F.HV and q['n'] not in F.HV and math.hypot(q['x']-x,q['y']-y)<3.4: S.crowd.throw(q,t+.05,np.array([q['x']-x+.01,q['y']-y]),q['n'])
    for k in range(6): A.mob(S,['lancier_jade','rempart_ivoire','lancier'] if k%2 else ['legionnaire_de_ligne','briseur_ecarlate'],10,((f-34,f-26) if k%2 else (f+24,f+32))+(-20+k*18,-10+k*18),(1 if k%2 else -1,0),3.8,k)
    S.cam=C([(0,f-26,-44,z+27),(2.5,f-13,-27,z+20),(5.2,f+2.,-13,z+13.5)]); S.to=C([(0,f-1,4,z-3),(2.5,f,12,z-1),(5.2,f+0,28,z+0)]); S.fov=lambda t:58.; S.shake=lambda t:.12
def p18(S): Q.p10(S)
