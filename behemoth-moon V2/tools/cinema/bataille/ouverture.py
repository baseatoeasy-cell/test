"""I and II: the two hosts, the first volleys, the riders, the charge."""
import math,numpy as np
import anim as M, vivants as V, armees as A, magie as X, foule as F
from plateau import wob,k01,front
from vivants import Being,gaze
import plans as Q
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,travel,ATT,free
def leg_line(S,y0,y1,d,seed=1,**k): return A.host(S,1,y0,y1,d,seed,**k)
def p02(S):
    """Along the shields of the Vale."""
    zone(S,(-20,8,-14,40,0,8),300); f=front(4); z=L0(S,f-6,4); g=np.random.default_rng(8); order=['lancier_jade','rempart_jade','rempart_ivoire','gardien_espadon','rempart_ivoire','rempart_jade','eclaireuse_jade','rempart','lancier_ivoire','rempart','gardien_gantelets','rempart_jade','lancier','rempart_jade']
    for i in range(18): n=order[i%14]; stand(S,n,front(-3+i*1.45)-7+g.normal()*.08,-3+i*1.45,90+g.normal()*3,scale=1.06 if 'gardien' in n else 1.)
    a=A.host(S,0,-9,52,8.5,3,13.,3.6,ranks=(1,3),straight=False); A.standards(S,a,0,-9,52,8.5,13.,3.6,0,line=front); A.unit(S,'golem_de_selenite',0,21,-6,50,1,6.5,1.,4,scale=1.35); A.unit(S,'cavalier_jade',0,27,-6,50,1,4.5,1.,5)
    z1=L0(S,f-7,14); S.cam=C([(0,f-3.0,-3.4,z+1.9),(3.6,f-3.2,8.0,z1+2.0)]); S.to=C([(0,f-7.8,2.4,z+1.9),(3.6,f-8.2,14.,z1+2.2)]); S.fov=lambda t:50.; S.shake=lambda t:.07; S.focus=(lambda t:5.6,1.6)
FR=front
def p03(S,dx=0.):
    """The mages of the Vale open their books; behind them the golems wake."""
    front=lambda y:FR(y)+dx; f=front(6); z=L0(S,f-8,4); zone(S,(-24+dx,6+dx,-10,30,0,10),340); K=['prismiste_jade','prismiste_ivoire','soigneuse','prismiste','prismiste_jade','soigneuse_ivoire','prismiste_ivoire','prismiste','soigneuse_turquoise','prismiste_jade']
    for i in range(10):
        y=-2.4+i*2.25; x=front(y)-7.4+(.5 if i%2 else 0); n=K[i]; b=stand(S,n,x,y,90,seed=i); t0=.35+.16*i
        if n.startswith('soigneuse'): b.do(t0,'aura',.2,1.05,fade=.35); X.seal(S,(x,y,L0(S,x,y)+.06),1.25,t0+.5,9,col=(.25,1.,.45),strength=3.2,name='soin',spin=.8); S.lamp(lambda t,x=x,y=y:np.array([x+.6,y-.5,z+2.2]),lambda t,t0=t0:26*k01(t0+.4,t0+1.,t),(.35,1.,.55),.5)
        else:
            b.do(t0,'prisme',.2,1.,fade=.35); X.seal(S,(x,y,L0(S,x,y)+.06),1.1,t0+.5,9,col=(.15,.85,1.),strength=3.4,name='prisme',spin=-.7)
            for k in range(3): X.shard(S,lambda T,x=x,y=y,k=k,t0=t0:np.stack([x+.75+.62*np.cos(T*1.7+k*2.09),y+.62*np.sin(T*1.7+k*2.09),z+1.2+1.5*M.sm(t0+.4,t0+1.5,T)+.12*np.sin(T*2.3+k)],1),lambda T,t0=t0:.19*M.sm(t0+.4,t0+.9,T),t0,99)
            S.lamp(lambda t,x=x,y=y:np.array([x+.9,y-.3,z+2.6]),lambda t,t0=t0:30*k01(t0+.4,t0+1.2,t),(.35,.9,1.),.5)
    A.unit(S,['archer_jade','archer_ivoire','archer'],0,10.6,-8,42,3,1.6,1.7,3,straight_=None) if False else A.unit(S,['archer_jade','archer_ivoire','archer'],0,10.2,-8,42,2,1.6,1.6,3)
    for i in range(9): y=-5+i*4.6; b=Being('golem_de_selenite',(lambda T,y=y,i=i:np.stack([front(y)-17.5+1.35*np.maximum(0,np.asarray(T)-.7-.05*(i%3)),np.full(len(T),y)],1)),90,1.7,seed=i); S.beings.append(b)
    S.cam=C([(0,f-3.2,-6.2,z+1.25),(3.6,f-3.0,1.2,z+1.7)]); S.to=C([(0,f-7.4,.6,z+1.75),(3.6,f-8.6,9.4,z+3.0)]); S.fov=lambda t:54.; S.shake=lambda t:.07+.1*k01(1,3,t); S.focus=(lambda t:6.,1.8); S.dark=lambda t:1-.22*k01(.4,1.6,t)
def p04(S):
    """The Legion: shields like a wall, and what comes behind."""
    zone(S,(-4,30,-14,30,0,9),420); f=front(6); z=L0(S,f+7,4); g=np.random.default_rng(18)
    for i in range(13): y=15-i*1.36; stand(S,'legionnaire_de_ligne',front(y)+7+g.normal()*.06,y,-90+g.normal()*2)
    for i in range(10): y=15-i*1.8; stand(S,'briseur_ecarlate',front(y)+9.4+g.normal()*.1,y,-90+g.normal()*3)
    b=A.host(S,1,-14,60,11.6,2,14.,4.,straight=False); A.standards(S,b,1,-12,60,8.2,9.,2.,0,line=front,h=6.); A.seals(S,b['mage'],-2,9,1.4); A.unit(S,'titan_de_korvath',1,20,-6,50,1,8.,1.,5,scale=1.45)
    stand(S,'titan_de_korvath',front(3)+15,3,-90,scale=1.4).do(.8,'alerte',0,.8); stand(S,'molosse_de_garde_de_korvath',front(9)+4.6,9.4,-80,scale=1.).do(.5,'alerte',0,1.); lens(S,f+2.5,-3.5,z+3.5,900); fires(S,((front(10)+12,11),(front(-1)+12,-1)),2600,3.)
    S.cam=C([(0,f+1.2,-4.2,z+1.35),(3.4,f+2.4,-1.6,z+1.5)]); S.to=C([(0,f+8.5,5.4,z+2.3),(3.4,f+8.7,6.6,z+2.6)]); S.fov=lambda t:54-5*k01(0,3.4,t); S.shake=lambda t:.08+.22*k01(1.1,1.6,t)*(1-k01(2.4,3.2,t)); S.focus=(lambda t:7.5,1.8)
def p05(S,dx=0.):
    """The engravers of seals and the needlers of blood."""
    front=lambda y:FR(y)+dx; f=front(4); z=L0(S,f+8,3); zone(S,(-2,26,-12,26,0,9),420)
    for i in range(5):
        y=-1.6+i*3.1; x=front(y)+8.; b=stand(S,'graveur_des_sceaux',x,y,-90,scale=1.12,seed=i); t0=.30+.24*i; b.do(t0,'zone',.1,.92,fade=.35); X.seal(S,(x,y,L0(S,x,y)+.06),1.75,t0+.45,9,strength=5.); X.seal(S,(x-1.5,y,z+1.75),.62,t0+.75,9,False,-90,strength=5.,spin=1.6); S.lamp(lambda t,x=x,y=y:np.array([x-1.2,y-.7,z+1.1]),lambda t,t0=t0,i=i:360*k01(t0+.4,t0+1.,t)*(1+.15*wob(t,i,7)),(1.,.16,.07),.6)
        g=S.g; n=70; T=t0+.5+3*g.random(n); an=g.random(n)*6.28; S.sim.add(n,t0=T,life=1.1+.6*g.random(n),x=x+np.cos(an)*1.7,y=y+np.sin(an)*1.7,z=z+.1,vx=-np.sin(an)*.8,vy=np.cos(an)*.8,vz=1.2+.8*g.random(n),drag=.4,rise=.4,s0=.03,s1=.01,a=1.,kind=2,r=9.,g=.9,b=.3)
    for i in range(9): y=-3+i*1.72; b=stand(S,'aiguilleur_de_sang',front(y)+10.6+.7*(i%2),y,-90,seed=i); b.do(1.2+.1*i,'salve',.1,.55,fade=.4,hold=True)
    N=[(-9,(front(y)+9.3+.7*(i%2),y+.35*(k-1),z+2.0+.22*(k%2)),(front(y)+9.3+.7*(i%2)-1,y+.35*(k-1),z+2.0+.22*(k%2)),1,0) for i in range(9) for y in (-3+i*1.72,) for k in range(3)]
    b=A.unit(S,'legionnaire_de_ligne',1,13.4,-10,50,3,1.3,1.5,3); A.unit(S,'graveur_des_sceaux',1,8,14,52,1,3.1,1.,4,('clip','zone',1.6,0,1,1.2)); A.unit(S,'aiguilleur_de_sang',1,10.8,13,52,2,1.8,1.4,4); A.unit(S,'briseur_ecarlate',1,18.6,-10,50,2,1.8,1.8,5); A.unit(S,'titan_de_korvath',1,23,-8,50,1,7.,1.,6,scale=1.4)
    tk=stand(S,'tusker',front(13.4)+14.,-5.,-86,scale=1.15,seed=2); tk.do(1.3,'grognement',0,1.); stand(S,'vigie_des_cretes',front(6)+12.2,6.4,-90,scale=1.).do(.4,'Signal',.3,1.); A.standards(S,None,1,-8,50,14.,11.,3.,1,h=6.2)
    S.cam=C([(0,f+2.6,-6.0,z+1.25),(3.8,f+3.6,2.2,z+1.5)]); S.to=C([(0,f+8.2,-.2,z+1.6),(3.8,f+8.6,9.6,z+1.75)]); S.fov=lambda t:52.; S.shake=lambda t:.08; S.focus=(lambda t:6.6,1.7); S.dark=lambda t:1-.3*k01(.3,1.4,t); lens(S,f+2,-4,z+4,500)
def p06(S):
    """Every bow of the Vale at once."""
    clear(S,-30,2,-20,12); zone(S,(-24,20,-14,40,0,14),400); f=front(8); z=L0(S,f-9,2); g=S.g; AR=[]
    for r in range(4):
        for i in range(17):
            y=-5+i*1.7+(r%2)*.85; x=front(y)-9.2-r*1.9; n=V.colour('archer_jade',('jade','ivoire','turquoise')[(i//6)%3]); tr=.95+.035*i+.05*g.random(); b=Being(n,(x,y),90+g.normal()*3,seed=i*7+r); b.do(tr-Q.SHOT,'archerie',0,1.,fade=.3); S.beings.append(b); AR.append((tr,(x+.7,y,z+1.45),(front(y)+8+12*g.random(),y+g.normal()*4,0),31+3*g.random(),4.6+g.random()*1.6))
    for q in range(120): x,y=front(4)-26-12*g.random(),-6+70*g.random(); AR.append((.95+.6*g.random(),(x,y,z+1.6),(front(y)+7+14*g.random(),y+g.normal()*4,0),32+3*g.random(),5.+2*g.random()))
    AR=[(t,a,(b[0],b[1],L0(S,b[0],b[1])-.1),v,h) for t,a,b,v,h in AR]; X.arrows(S,AR); u=A.unit(S,['prismiste_jade','prismiste_ivoire','prismiste'],0,17.6,-6,40,1,2.4,1.,3,('clip','eclats',-.15,0,1.,.5)); A.host(S,0,24,80,9.2,4,shoot=('clip','archerie',-1.1,0,1.,.3),d0_=None) if False else A.host(S,0,27,82,6.,4,shoot=('clip','archerie',-1.1,0,1.,.3)); A.host(S,1,-14,80,8.,5)
    for i,q in enumerate(u):
        t=.95+.05*(i%7); a=np.array([q['x']+.6,q['y'],z+2.2]); b=np.array([front(q['y'])+9+8*g.random(),q['y']+g.normal()*3,z+.5]); X.shard(S,lambda T,a=a,b=b,t=t:a+(b-a)*np.clip((T-t)/1.5,0,1)[:,None]+np.array([0,0,1.])*(4*6.*np.clip((T-t)/1.5,0,1)*(1-np.clip((T-t)/1.5,0,1)))[:,None],lambda T:.42+0*T,t,t+1.5,spin=9.)
        S.lamp(lambda t_,q=q:np.array([q['x']+1,q['y'],z+2.5]),lambda t_,t=t:0. if t_<t else 1500*math.exp(-(t_-t)*6),(.3,.9,1.),.8) if i%2==0 else None
    A.standards(S,None,0,-4,40,14.8,13.,3.,0)
    S.cam=C([(0,f-15.0,-9.6,z+2.5),(.9,f-14.4,-9.0,z+2.6),(2.6,f-12.4,-8.,z+4.6)]); S.to=C([(0,f-9,3,z+1.7),(.9,f-7.5,5,z+2.3),(1.7,f-2,10,z+5.2),(2.6,f+6,16,z+6.8)]); S.fov=lambda t:62.; S.shake=lambda t:.12
def p07(S):
    """Under the volley: the shields of the Legion close; the crystals open them."""
    f=front(10); z=L0(S,f+8,8); zone(S,(-6,26,-10,40,0,10),400); g=S.g; b=A.host(S,1,-6,60,6.4,6,15.,3.6,ranks=(3,3)); A.shields_up(S,b['shield'],.10,1.9); A.standards(S,b,1,-6,60,6.4,15.,3.6,1); A.host(S,0,-30,90,22,7,heavy=False,back=False)
    H=[(1.30,front(14)+9.4,14.),(1.62,front(21)+11.,21.4),(1.86,front(9)+12.6,9.4),(2.1,front(28)+9.,27.6),(2.3,front(17)+13.4,18.4)]; AR=[]
    for i in range(150): y=-4+40*g.random(); x=front(y)+6+12*g.random(); t=.15+1.7*g.random(); AR.append((t-.9,(x-26,y+g.normal()*2,z+3),(x,y,L0(S,x,y)+(.9 if g.random()<.5 else -.1)),30.,6.)); (sparks(S,t,x,y,z+1.6,7,3.) if i%2 else None)
    X.arrows(S,AR)
    for t,x,y in H:
        a=np.array([x-24,y-3,z+4.]); b_=np.array([x,y,z+.6]); X.shard(S,lambda T,a=a,b_=b_,t=t:a+(b_-a)*np.clip((T-t+.9)/.9,0,1)[:,None]+np.array([0,0,1.])*(28*np.clip((T-t+.9)/.9,0,1)*(1-np.clip((T-t+.9)/.9,0,1)))[:,None],lambda T:.6+0*T,t-.9,t,spin=9.); S.dust(t,x,y,34,9,2.2,(.12,.20,.20),up=7,life=1.1,a=.34); flash(S,t,x,y,z+1,22,2.2,3); sparks(S,t,x,y,z+1,70,9,(1.2,8.,9.)); S.lamp(lambda t_,x=x,y=y:np.array([x,y,z+2]),lambda t_,t=t:0. if t_<t else 7000*math.exp(-(t_-t)*6),(.3,.95,.9),1.5)
        for q in S.crowd.I:
            if q.get('n') in('legionnaire_de_ligne','briseur_ecarlate','aiguilleur_de_sang') and 'fly' not in q:
                d=np.array([q['x']-x,q['y']-y]); r=np.linalg.norm(d)
                if r<3.4: S.crowd.throw(q,t+r*.02,d/(r+.1),q['n'])
    lens(S,f+3,-6,z+4,1100,(.7,.9,1.)); S.cam=C([(0,f+3.4,-6.4,z+1.5),(3.2,f+3.6,-2.6,z+2.0)]); S.to=C([(0,f+7.4,6,z+3.2),(.9,f+8.2,8,z+2.2),(3.2,f+9.4,14,z+1.9)]); S.fov=lambda t:62.; S.shake=lambda t:.12+min(1.4,sum(1.0*math.exp(-(t-q[0])*5) for q in H if t>=q[0]))
def p08(S):
    """The answer in blood: needles and rays against a veil of jade."""
    f=front(8); x0,y0=f-10.5,9.; z=L0(S,x0,y0); zone(S,(-24,14,-8,34,0,10),380); g=S.g; R=5.6; hits=[(.35+.085*i+.03*g.random(),math.radians(-60+120*g.random()),.15+.7*g.random()) for i in range(26)]; X.dome(S,x0,y0,R,-.4,9,hits=hits)
    for i in range(3): y=y0-2.6+i*2.6; stand(S,('prismiste_jade','prismiste_ivoire','prismiste')[i],x0-1.2-.6*(i%2),y,90,seed=i).do(-.6,'geode',.8,.42,fade=.1,hold=True); S.lamp(lambda t,y=y:np.array([x0,y,z+2.4]),lambda t:260,(.3,1.,.75),.6)
    for i in range(7): stand(S,('rempart_jade','rempart_ivoire','rempart')[i%3],x0+2.8-.10*(i-3)**2,y0-3.6+i*1.2,90,seed=i).do(-.5,'parade',.2,.02,fade=.05,hold=True)
    for i in range(8): stand(S,('archer_jade','archer','lancier_ivoire','archer_ivoire')[i%4],x0-2.9-1.1*(i%2),y0-3.2+i*.95,90,seed=i+9)
    out=lambda x,y:math.hypot(x-x0,y-y0)<R+.6 or (y<y0 and abs(x-x0-1)<9); a=A.host(S,0,-10,70,5.,3,15.,4.,skip=out); b=A.host(S,1,-16,70,8.,5,15.,4.,cast=('loop','rayon'),shoot=('loop','salve')); A.seals(S,b['mage'],-3,9,1.5); A.standards(S,a,0,y0+8,70,5.,15.,4.)
    N=[]
    for t,an,h in hits:
        e=h*math.pi/2; p=np.array([x0+R*math.cos(an)*math.cos(e),y0+R*math.sin(an)*math.cos(e),z+R*.62*math.sin(e)]); s_=np.array([f+14+4*g.random(),y0+math.sin(an)*14,z+2.]); [N.append((t-.55+.02*k,s_+[0,.3*k,0],p,np.linalg.norm(s_-p)/.55,.9)) for k in range(2)]; sparks(S,t,*p,16,4.,(9.,1.2,.5)); sparks(S,t,*p,10,3.,(1.,7.,5.))
    for i in range(60): y=-8+60*g.random(); x=front(y)-5-9*g.random(); (N.append((-.4+3*g.random(),(x+26,y+g.normal()*3,z+2),(x,y,L0(S,x,y)),32.,2.)) if not out(x,y) else None)
    X.arrows(S,N,(1.,.10,.05),'aiguille',(7.,.8,.3)); e=.55
    for k,(ya,t0,t1) in enumerate(((y0-5.,.9,2.2),(y0+6.,1.3,2.8))): 
        P_=lambda T,k=k:np.stack([np.full(len(T),x0+R*.80),y0+(-2.2+1.5*np.asarray(T) if k==0 else 3.-1.3*np.asarray(T)),np.full(len(T),z+2.0)],1); X.beam(S,lambda T,ya=ya:np.tile([f+14.,ya,z+2.2],(len(T),1)),P_,t0,t1,.30,(1.,.10,.04),6.,'raisang',core=(1.,.62,.4)); S.lamp(lambda t,P_=P_:P_(np.array([t]))[0]+np.array([.6,0,.2]),lambda t,t0=t0,t1=t1:2600*k01(t0,t0+.1,t)*(1-k01(t1-.1,t1,t))*(1+.3*wob(t,3,11)),(1.,.3,.14),.8)
    S.cam=C([(0,x0-7.6,y0-8.8,z+2.4),(3.2,x0-5.2,y0-9.2,z+1.9)]); S.to=C([(0,x0+4,y0+1.5,z+2.),(3.2,x0+3.6,y0+1.,z+1.9)]); S.fov=lambda t:58.; S.shake=lambda t:.2+.45*k01(.8,1.,t); lens(S,x0-5,y0-8,z+4,500,(.7,.95,1.))
def riders(S,tm):
    pass
def p09(S):
    """The riders go first: horns of jade against bronze and tusks."""
    f=front(8); z=L0(S,f,8); zone(S,(-24,24,-8,40,0,9),450); g=S.g; tm=1.35; S.clock=lambda t:t if t<1.25 else 1.25+(t-1.25)*.38 if t<2.4 else 1.687+(t-2.4)*.38+.31*max(0,t-2.6)**1.5; S.Tw=S.clock(S.T); K=0
    for i in range(16):
        y=.6+(i%8)*3.1+(i//8)*1.5; tt=tm+.05*(i%8)+.42*(i//8)+.05*g.random(); a=('cavalier_jade','cavalier_ivoire','cavalier')[i%3]; b='tusker' if i%3==1 else 'cavalier_de_bronze'; xm=front(8)+g.normal()*.3; dl=-.95 if i%2 else .95
        for s,n,v,o in ((1,a,6.6,dl),(-1,b,6. if b=='tusker' else 7.2,-dl)):
            gap=1.9 if n!='tusker' else 2.3; f_=lambda T,s=s,v=v,tt=tt,y=y,o=o,gap=gap,xm=xm,n=n:np.stack([xm+s*np.where(np.asarray(T)<tt+.45*(o*s>0)*0,v*(np.asarray(T)-tt),v*(np.asarray(T)-tt)*(.55 if n!='tusker' else .8))-s*gap*.5,np.full(len(np.asarray(T)),y+o)],1)
            def path(T,f_=f_): r=f_(T); return np.concatenate([M.gauss(r[:,:1],6.),r[:,1:]],1) if len(r)>8 else r
            c=Being(n,path,90*s,1.05,seed=i*2+(s<0)); 
            if n.startswith('cavalier_de'): c.do(tt-.5,'coup_de_lance',0.,1.1,1.1,fade=.2,upper=False) if 'coup_de_lance' in V.skel(n).clips else None
            if n=='tusker': c.do(tt-.35,'coup_de_defenses',.1,1.,.8,fade=.2)
            c.always=True; S.beings.append(c)
        sparks(S,tt,xm,y,z+2.1,60,6.); S.dust(tt,xm,y,9,6,1.5,(.24,.19,.15),up=2,life=1.,a=.18); flash(S,tt,xm,y,z+2.,8,1.4); S.hits.append((tt,xm,y,2.1))
        S.lamp(lambda t,y=y:np.array([xm,y-1.4,z+2.4]),lambda t,tt=tt:0. if t<tt else 1500*math.exp(-(t-tt)*9),(1.,.75,.45),.7)
    for i in range(16):
        y=30+i*3.3; [A.unit(S,n,sd,24-8*0,y,y+.1,1,9,1,i,('run',6.8,0)) for sd,n in ((0,'cavalier_jade'),(1,'cavalier_de_bronze'))]
    for q in range(60): t=-.4+q*.03; s=1 if q%2 else -1; S.dust(t,f-s*(6.6*max(0,tm-t)+4+4*g.random()),32*g.random()+2,5,2.,1.5,(.24,.19,.15),up=1.5,life=.8,a=.15)
    A.host(S,0,-20,90,21,3); A.host(S,1,-20,90,21,4); A.standards(S,None,0,-20,90,21); A.standards(S,None,1,-20,90,21)
    S.cam=C([(0,f-4.6,-14.2,z+2.3),(1.25,f-1.2,-9.6,z+1.8),(3.6,f-1.8,-8.2,z+2.2)]); S.to=C([(0,f-1.5,8,z+2.6),(1.25,f+.1,8,z+2.3),(3.6,f+.2,8,z+2.4)]); S.fov=lambda t:62-8*k01(.2,1.4,t); S.shake=lambda t:.35+1.3*math.exp(-max(0,t-1.3)*2.6)*(t>1.3)
def p10(S):
    """The Vale runs, whole."""
    g=S.g; clear(S,-60,0,-16,3); zone(S,(-30,14,-10,40,0,8),300); f=front(6); z=L0(S,f-16,4); v=4.6
    for r in range(3):
        for i in range(12):
            y=-1+i*1.7+(r%2)*.8+g.normal()*.15; n=[['rempart_jade','lancier_jade','gardien_espadon','rempart_ivoire','lancier_ivoire','rempart'],['lancier','eclaireuse_jade','lancier_ivoire','lancier_jade'],['lancier_jade','rempart','eclaireuse_ivoire']][r]; n=n[i%len(n)]; x=f-21-r*2.0+g.normal()*.25; vv=v*(.97+.06*g.random()); b=Being(n,lambda T,x=x,y=y,vv=vv:np.stack([x+vv*(np.asarray(T)+.7),np.full(len(T),y)],1),90+g.normal()*3,1.05 if 'gardien' in n else 1.,seed=int(g.integers(1e6))); S.beings.append(b)
    kw=dict(line=lambda y:f,occ=False)
    for k,n in enumerate(('lancier_jade','lancier_ivoire','rempart','lancier','archer_jade','archer_ivoire')): A.unit(S,n,0,24.2+k*1.9,-1,62,1,1.45,1,k+3,('run',v,0),**kw)
    for k,n in enumerate(('rempart_jade','lancier_ivoire','lancier')): A.unit(S,n,0,18+k*2,21,62,1,1.45,1,k+13,('run',v,0),**kw)
    for y in (6.,16.,26.,38.): S.beings.append(Being('golem_de_selenite',lambda T,y=y:np.stack([f-27.5+v*(np.asarray(T)+.7),np.full(len(T),y)],1),90,1.35,seed=int(y)))
    import etendard as E
    for y in (3.4,12.6,24.): E.plant(S,'ilun' if y<10 else 'jardin',0,0,90,4.8,1.3,path=lambda T,y=y:np.stack([f-22.4+v*(np.asarray(T)+.7),np.full(len(T),y)],1),seed=y,wind=2.2,tilt=-8)
    for q in range(90): t=-.4+q*.035; S.dust(t,f-21+v*(t+.7)-1.5-9*g.random(),44*g.random()-1,5,1.4,1.4,(.20,.20,.16),up=1.2,life=.9,a=.2)
    Xx=lambda t:f-21+v*(t+.7); S.cam=lambda t:np.array([Xx(t)+4.8-1.0*t,-6.4+.5*t,z+1.9+.10*math.sin(t*10.6)]); S.to=lambda t:np.array([Xx(t)-1.8-.3*t,5.2,z+1.7]); S.fov=lambda t:62.; S.shake=lambda t:.42
def p11(S):
    """The Legion runs at us, whole."""
    g=S.g; zone(S,(-4,30,-10,30,0,8),400); v=4.0; f=front(4); z=L0(S,f+3,3)
    for r in range(3):
        for i in range(12): y=-8+i*1.6+(r%2)*.8+g.normal()*.12; n='briseur_ecarlate' if (i*7+r*3)%5==0 else 'legionnaire_de_ligne'; x=f+12.5+r*2.2+g.normal()*.2; vv=v*(.97+.06*g.random()); S.beings.append(Being(n,lambda T,x=x,y=y,vv=vv:np.stack([x-vv*(np.asarray(T)+.7),np.full(len(T),y)],1),-90+g.normal()*3,seed=int(g.integers(1e6))))
    kw=dict(line=lambda y:f,occ=False)
    for k,n in enumerate(('legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne','aiguilleur_de_sang','legionnaire_de_ligne','briseur_ecarlate')): A.unit(S,n,1,19.6+k*2.,-16,44,1,1.45 if n[0]!='b' else 1.9,1,k+3,('run',v if n[0]!='a' else 3.2,0),**kw)
    for k,n in enumerate(('legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne')): A.unit(S,n,1,13+k*2.2,11.6,44,1,1.5,1,k+13,('run',v,0),**kw)
    for y,x in ((-1.4,15.2),(7.,17.)): S.beings.append(Being('cavalier_de_bronze',lambda T,y=y,x=x:np.stack([f+x-6.2*(np.asarray(T)+.7),np.full(len(T),y)],1),-90,seed=2))
    S.beings.append(Being('tusker',lambda T:np.stack([f+17.4-5.4*(np.asarray(T)+.7),np.full(len(T),3.2)],1),-90,1.1,seed=2)); S.beings.append(Being('molosse_de_garde_de_korvath',lambda T:np.stack([f+14.-5.6*(np.asarray(T)+.7),np.full(len(T),10.4)],1),-90,seed=2)); lens(S,f-2,-1.5,z+3.4,1100)
    for y in (-6.,9.,22.): S.beings.append(Being('titan_de_korvath',lambda T,y=y:np.stack([f+23-3.*(np.asarray(T)+.7),np.full(len(T),y)],1),-90,1.4,seed=int(y+9)))
    import etendard as E
    for y in (-4.6,5.4,15.): E.plant(S,('chef','korvath','ysmera')[int(y)%3],0,0,-90,5.,1.4,path=lambda T,y=y:np.stack([f+15.2-v*(np.asarray(T)+.7),np.full(len(T),y)],1),seed=y,wind=2.2,tilt=-8)
    for q in range(80): t=-.4+q*.04; S.dust(t,f+12.5-v*(t+.7)+1.5+10*g.random(),40*g.random()-10,5,1.4,1.4,(.26,.13,.09),up=1.2,life=.9,a=.2)
    S.cam=C([(0,f-2.6,.6,z+.95),(2.4,f-5.4,1.,z+1.05)]); S.to=C([(0,f+8,1.6,z+2.0),(2.4,f+4.6,1.9,z+1.75)]); S.fov=lambda t:60.; S.shake=lambda t:.25+.5*k01(.6,2.3,t)
def p12(S):
    """The shock. Time holds its breath."""
    Q.p06(S)
    f=front(1); z=L0(S,f,-6); kw=dict(line=lambda y:front(12))
    for sd,names in ((0,('lancier_jade','rempart_ivoire','lancier','archer_jade')),(1,('legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne','legionnaire_de_ligne'))):
        for k,n in enumerate(names):
            for q in A.unit(S,n,sd,11.5+k*1.9,-3,60,1,1.5 if n[0]!='b' else 1.9,1,k+20,('run',4.,0),occ=False,**kw): q['ok']=False
    A.unit(S,'golem_de_selenite',0,15,3,60,1,11.,1.,3,scale=1.35); A.unit(S,'titan_de_korvath',1,15,6,60,1,11.,1.,3,scale=1.35); A.standards(S,None,0,2,60,12.); A.standards(S,None,1,2,60,12.)
