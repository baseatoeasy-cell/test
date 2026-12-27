"""The war, played for real: every soldier sees the others, keeps his room, walks to a foe, strikes, parries, falls, runs from fire.
Played once per shot (simuler.py) and kept in sim/NN.npz, so that every machine films the same battle."""
import math,os,numpy as np
import anim as M, vivants as V
W_=os.path.dirname(os.path.abspath(__file__))+'/'; DT=1/30.
# radius, walk, run, reach, weight, role
KIND={'rempart':(.52,1.5,3.6,1.6,1.3,'m'),'lancier':(.46,1.6,3.8,2.05,1.,'m'),'archer':(.46,1.7,3.8,1.4,1.,'a'),'prismiste':(.46,1.5,3.4,1.4,1.,'g'),'eclaireuse':(.42,1.9,4.6,1.5,.9,'m'),'soigneuse':(.46,1.5,3.5,1.4,1.,'h'),'cavalier':(1.15,2.6,6.2,1.6,4.,'r'),'gardien_espadon':(.52,1.6,3.9,2.0,1.6,'m'),'gardien_gantelets':(.52,1.6,4.1,1.5,1.6,'m'),'golem_de_selenite':(1.55,1.7,3.0,2.9,14.,'H'),
 'legionnaire_de_ligne':(.50,1.5,3.6,1.6,1.2,'m'),'briseur_ecarlate':(.60,1.45,3.3,1.9,1.6,'m'),'cavalier_de_bronze':(1.15,2.6,7.4,2.3,5.,'c'),'vigie_des_cretes':(.45,1.5,3.,1.4,1.,'g'),'titan_de_korvath':(1.6,1.6,2.8,2.9,15.,'H'),'molosse_de_garde_de_korvath':(1.1,2.2,5.6,1.9,4.,'c'),'tusker':(1.5,2.,5.4,2.7,12.,'c'),'graveur_des_sceaux':(.55,1.3,2.8,1.5,1.2,'g'),'aiguilleur_de_sang':(.45,1.6,3.4,1.4,1.,'a')}
LONG={'cavalier':1.0,'cavalier_de_bronze':1.0,'tusker':1.35,'molosse_de_garde_de_korvath':.8}      # half length: a second and third circle, before and behind
def fam(n):
    b=V.base(n); b='soigneuse' if b=='soigneuse' else b[:-5] if b.endswith('_jade') else b; return b
SHOOT={'archer':('archerie',2.05,3.3),'prismiste':('eclats',1.0,3.0),'aiguilleur_de_sang':('salve',1.05,2.6),'graveur_des_sceaux':('zone',1.1,3.0),'cavalier':('salve',1.5,3.5),'soigneuse':('soin',1.2,3.1),'vigie_des_cretes':('Signal',1.,4.2)}
HEAVY={'golem_de_selenite':[('fracas',1.25,.9,.9),('revers',.5,.45,.7)],'titan_de_korvath':[('double_frappe',.78,.65,.9),('coup_de_tete',.55,.5,.6),('coup_de_pied',.6,.5,.7)],'tusker':[('coup_de_defenses',.45,.4,.6)],'cavalier_de_bronze':[('coup_de_lance',.6,.5,.5),('estocades',.55,.45,.8)],'molosse_de_garde_de_korvath':[('morsure_centrale',.55,.5,.6),('triple_morsure',.6,.5,1.4),('bond_attaque',.95,.75,.7)]}
def ATT_():
    import plans; return plans.ATT
def heurt(P,H,lg,R,m,al,reps,L=[None]):
    if L[0] is None:
        import ctypes,subprocess,tempfile; f=tempfile.mkdtemp()+'/heurt.so'; subprocess.check_call(['gcc','-O3','-march=native','-ffast-math','-shared','-fPIC','-o',f,W_+'heurt.c','-lm']); L[0]=ctypes.CDLL(f).heurt
    import ctypes; d=lambda a:a.ctypes.data_as(ctypes.POINTER(ctypes.c_double)); c=lambda a:np.ascontiguousarray(a,float); H,lg,R,m=c(H),c(lg),c(R),c(m); u=np.ascontiguousarray(al,np.uint8); L[0](len(P),d(P),d(H),d(lg),d(R),d(m),u.ctypes.data_as(ctypes.POINTER(ctypes.c_ubyte)),reps)
class Boss:
    """Someone bigger than the battle. pos(t)->(x,y); side; solid radius; how many dare to come at him; ring where the others wait."""
    def __init__(s,pos,side=1,r=1.4,dare=14,ring=7.5,see=26.,reach=2.4,fear=.35,z=None,veil=0.): s.z=z;s.veil=veil;s.pos=pos;s.side=side;s.r=r;s.dare=dare;s.ring=ring;s.see=see;s.reach=reach;s.fear=fear
class War:
    def __init__(s,seed=1): s.g=np.random.default_rng([seed,2024]); s.A=[]; s.U=[]; s.B=[]; s.ST=[]; s.D=[]; s.kill=.05; s.solid=[]; s.ev=[]; s.sight=13.; s.maxkill=.4; s.tstop=None
    # ------------------------------------------------ who and what
    def unit(s,names,side,pts,yaw,order,way=None,unit=None):
        """pts: [(x,y)]. order: [(t,'hold'|'march'|'charge'|'fight'|'shoot'|'ride'|'back'|'flee'|'follow',speed)]."""
        names=[names] if isinstance(names,str) else names; u=len(s.U); w=way or ((1.,0.) if side==0 else (-1.,0.)); s.U.append(dict(order=sorted(order),way=np.array(w,float)/np.linalg.norm(w),n=len(pts)))
        for x,y in pts: n=names[int(s.g.integers(len(names)))]; s.A.append((n,side,x,y,yaw,u))
        return u
    def boss(s,*a,**k): b=Boss(*a,**k); s.B.append(b); return b
    def strike(s,t,x,y,a0,a1,r0,r1,v=8.,up=6.,dur=.0,radial=.4,side=1,lift=0,to=None,warn=.62,m=20): 
        """An arc that hits (degrees, world): those inside are thrown along the blow, one after the other."""
        s.ST.append(dict(t=t,x=x,y=y,a0=a0,a1=a1,r0=r0,r1=r1,v=v,up=up,dur=dur,rad=radial,side=side,to=to,warn=warn,m=m))
    def blast(s,t,x,y,r,v=7.,up=7.,side=None,speed=30.,warn=.62,m=20,to=None): s.ST.append(dict(t=t,x=x,y=y,a0=0,a1=360,r0=0,r1=r,v=v,up=up,dur=r/speed,rad=1.,side=-1 if side is None else side,ring=True,warn=warn,m=m,to=to))
    def fire(s,f,side=1,ahead=.55): s.D.append((f,side,ahead))      # f(t)->[(x,y,r)] that burns; those of the other side run from where it will be
    # ------------------------------------------------ play
    def play(s,t0,t1,keep=-.8):
        g=s.g; A=s.A; N=len(A); names=[a[0] for a in A]; F=[fam(n) for n in names]; K=[KIND[f] for f in F]; s.names=names; side=np.array([a[1] for a in A]); P=np.array([[a[2],a[3]] for a in A],float).reshape(N,2); yaw=np.array([a[4] for a in A],float); un=np.array([a[5] for a in A]); R=np.array([k[0] for k in K]); vw=np.array([k[1] for k in K])*(.92+.16*g.random(N)); vr=np.array([k[2] for k in K])*(.93+.14*g.random(N)); rc=np.array([k[3] for k in K]); mass=np.array([k[4] for k in K]); role=np.array([k[5] for k in K]); lg=np.array([LONG.get(f,0.) for f in F]); melee=np.isin(role,['m','H','c'])
        Vv=np.zeros((N,2)); slot=P.copy(); alive=np.ones(N,bool); busy=np.full(N,-1e9); cool=t0+g.random(N)*2.2; tgt=np.full(N,-1); brave=g.random(N); ph=g.random(N)*6.28; E=[]; nst=int(round((t1-t0)/DT))+1; X=np.zeros((nst,N,3),np.float32); dead=np.full(N,1e9); base=np.zeros((len(s.U),2)); cur=[None]*len(s.U); ST=sorted(s.ST,key=lambda q:q['t']); hitby=[set() for _ in ST]; burnt=np.zeros(N,bool); way=np.array([s.U[u]['way'] for u in un]).reshape(N,2); react=.18+.30*g.random(N); lastfoe=np.full(N,99.); corpse=[]; ntot=[max(1,(side==q).sum()) for q in (0,1)]
        eye=np.eye(N,dtype=bool); seen=set(); thr=np.zeros((N,2)); taunt=t0+g.random(N)*5
        for it in range(nst):
            t=t0+it*DT; al=np.nonzero(alive)[0]; D=P[None,:,:]-P[:,None,:]; d2=(D**2).sum(-1); d=np.sqrt(d2); foe=(side[:,None]!=side[None,:])&alive[None,:]&alive[:,None]; df=np.where(foe,d,1e3); near=df.argmin(1); dn=df[np.arange(N),near] if N else np.zeros(0)
            od=[]
            for u,U in enumerate(s.U):
                o=[q for q in U['order'] if q[0]<=t]; o=o[-1] if o else (t0,'hold',0); od.append(o[1]); sp=o[2] if len(o)>2 else 0
                if o[1] in('march','charge','flee','back','follow'): base[u]+=U['way']*sp*DT*(1 if o[1]!='back' else -1)
            od=np.array(od)[un]; spd=np.array([([q for q in U['order'] if q[0]<=t] or [(0,'hold',0)])[-1][2] if len(([q for q in U['order'] if q[0]<=t] or [(0,'hold',0)])[-1])>2 else 0 for U in s.U],float)[un]
            vd=np.zeros((N,2)); look=np.full(N,np.nan); free=t>busy
            BP=[np.asarray(b.pos(t),float) for b in s.B]; BV=[(np.asarray(b.pos(t+.1),float)-np.asarray(b.pos(t-.1),float))/.2 for b in s.B]
            # --- whom to fight (now and then)
            if it%4==0:
                load=np.zeros(N+len(s.B)); 
                eng=(tgt>=0)&alive
                for i in np.nonzero(eng)[0]:
                    j=tgt[i]
                    if j<N and (not alive[j] or d[i,j]>s.sight+4): tgt[i]=-1
                    else: load[j]+=1
                want=np.nonzero(alive&melee&(tgt<0)&np.isin(od,['fight','charge','march','ride','follow','hold']))[0]; sg=np.where(od=='fight',s.sight,np.where(od=='charge',4.2,np.where(od=='hold',3.4,3.4)))
                for i in want[np.argsort(dn[want],kind='stable')]:
                    c=np.nonzero(df[i]<sg[i])[0]
                    if len(c):
                        hv=mass[i]>6; cost=d[i,c]+3.2*load[c]*(1 if not hv else .2)-(2.5*(mass[c]>6) if hv else 0)+(1.6*(mass[c]>6) if not hv else 0)+.8*(~melee[c]); ang=(D[i,c]*way[i]).sum(1)/np.maximum(d[i,c],.1); cost=cost-1.2*ang; cap=np.where(mass[c]>6,5,2); cost=np.where(load[c]>=cap,99,cost); j=c[int(cost.argmin())]
                        if cost.min()<90: tgt[i]=j; load[j]+=1
            # --- those who face a boss
            foeb=np.full(N,-1)
            for b,(B,bp,bv) in enumerate(zip(s.B,BP,BV)):
                r=np.hypot(P[:,0]-bp[0],P[:,1]-bp[1]); m=alive&(side!=B.side)&(r<B.see); foeb[m]=b
                if m.any():
                    q=np.nonzero(m&melee)[0]; q=q[np.argsort(r[q]+brave[q]*6,kind='stable')]; dar=q[:B.dare]; oth=np.setdiff1d(q,dar)
                    for i in dar: tgt[i]=-2-b
                    k=oth[r[oth]<B.ring+9]; 
                    if len(k):
                        o_=(P[k]-bp)/np.maximum(r[k],.1)[:,None]; w_=np.clip(B.ring+2.6*brave[k]-r[k],-1.6,2.2); vd[k]=o_*w_[:,None]*vw[k][:,None]*.9+np.stack([-o_[:,1],o_[:,0]],1)*(.55*np.sin(t*.7+ph[k]))[:,None]; look[k]=np.degrees(np.arctan2(bp[0]-P[k,0],-(bp[1]-P[k,1]))); tgt[k]=-1
                    lk=np.nonzero(m&~melee)[0]; look[lk]=np.degrees(np.arctan2(bp[0]-P[lk,0],-(bp[1]-P[lk,1])))
            # --- march
            mv=alive&np.isin(od,['march','charge','flee','back','follow'])&(tgt==-1)&((foeb<0)|(od=='flee')|(od=='back')); q=slot+base[un]; w=np.where(np.isin(od,['back']),-1,1)[:,None]*way*spd[:,None]+np.clip((q-P)*1.1,-1.4,1.4); vd=np.where(mv[:,None],w,vd)
            # --- fight: go to him, keep the length of the weapons
            e=np.nonzero(alive&(tgt!=-1))[0]
            for i in e:
                j=tgt[i]
                if j<=-2: b=-2-j; p=BP[b]; rr=s.B[b].r+R[i]+rc[i]*.62; c=(brave[i]-.5)*2.; 
                else: p=P[j]; rr=(rc[i]+rc[j])/2+max(0,R[i]-.6)*.75+max(0,R[j]-.6)*.75; c=0
                dx=p-P[i]; L=math.hypot(*dx)+1e-6; n=dx/L; gap=L-rr; vmax=vr[i] if gap>2.2 else vw[i]*1.25; v=np.clip(gap*2.4,-1.3,vmax) if abs(gap)>.10 else 0.
                if t<busy[i]: v=np.clip(gap*1.2,-.5,.7) if abs(gap)>.15 else 0
                vd[i]=n*v+(np.array([-n[1],n[0]])*.45*math.sin(t*.8+ph[i]+c) if (gap<1.2 and t>=busy[i] and j>=0 and mass[i]<6) else 0); look[i]=math.degrees(math.atan2(dx[0],-dx[1]))
                if gap<.55 and t>cool[i] and t>busy[i] and abs((yaw[i]-look[i]+180)%360-180)<32:
                    if F[i] in HEAVY: c_,h,le,ta=HEAVY[F[i]][int(g.integers(len(HEAVY[F[i]])))]
                    else:
                        import plans; c_,h,le,ta=plans.ATT[names[i]][int(g.integers(len(plans.ATT[names[i]])))] if names[i] in plans.ATT else ('taille',.5,.4,.4)
                    tc=t+le; busy[i]=tc+ta; cool[i]=busy[i]+.05+.55*g.random(); E.append((t,'coup',i,c_,h,le,ta,j))
                    if j>=0 and alive[j]:
                        big=mass[i]>3 and mass[j]<3; u=g.random(); dies=u<(s.kill if not big else .75) and dead[j]>1e8 and (~alive&(side==side[j])).sum()<s.maxkill*ntot[side[j]] and mass[j]<9
                        if dies: dead[j]=tc; E.append((tc,'tombe' if not big else 'vole',j,i,float(n[0]),float(n[1]))); 
                        elif t>busy[j]: E.append((tc,'pare' if u<.72 else 'recule',j,i)); busy[j]=max(busy[j],tc+.35); cool[j]=min(cool[j],tc+.35+.3*g.random())
            # --- nobody to fight: press forward, shift, never a statue
            idle=alive&(tgt==-1)&(foeb<0)&melee&(od=='fight'); k=np.nonzero(idle)[0]
            if len(k): room=np.array([((D[i]@way[i]>.2)&(D[i]@way[i]<2.1)&(np.abs(D[i]@np.array([-way[i][1],way[i][0]]))<.8)&alive&~eye[i]).any() for i in k]); vd[k]=way[k]*np.where(room,.15,vw[k]*1.15 if True else 0)[:,None]+np.stack([-way[k,1],way[k,0]],1)*(.55*np.sin(t*.55+ph[k]))[:,None]; look[k]=np.degrees(np.arctan2(way[k,0],-way[k,1]))+14*np.sin(t*.6+ph[k]*2)
            k=np.nonzero(alive&(tgt==-1)&melee&(mass<3)&np.isin(od,['fight','hold','guard','follow'])&(t>busy)&(t>cool))[0]
            for i in k:
                if (dn[i]<7 or foeb[i]>=0) and names[i] in ATT_():
                    c_,h,le,ta=ATT_()[names[i]][int(g.integers(len(ATT_()[names[i]])))]; busy[i]=t+le+ta; cool[i]=busy[i]+1.+2.8*g.random(); E.append((t,'coup',int(i),c_,h,le,ta,-1))
                else: cool[i]=t+.6+1.5*g.random()
            # --- bows, needles, spells
            if it==0: vol={}; grd=set()
            for u,U in enumerate(s.U):
                o=[q for q in U['order'] if q[0]<=t]
                if o and o[-1][1]=='volley' and vol.get(u)!=o[-1][0]: vol[u]=o[-1][0]; k_=np.nonzero(un==u)[0]; busy[k_]=-1e9; cool[k_]=t+.32*brave[k_]
                if o and o[-1][1]=='guard' and u not in grd:
                    grd.add(u)
                    for i in np.nonzero((un==u)&alive)[0]: E.append((t+.35*brave[i],'garde',int(i),o[-1][2] if len(o[-1])>2 else 9.))
            od=np.where(od=='volley','shoot',np.where(od=='guard','hold',od))
            rg=np.nonzero(alive&np.isin(role,['a','g','h','r'])&np.isin(od,['shoot','fight','ride','hold','back']))[0]
            for i in rg:
                b=foeb[i]; tp=BP[b] if b>=0 else (P[near[i]] if dn[i]<60 else P[i]+way[i]*20); L=math.hypot(*(tp-P[i])); n=(tp-P[i])/(L+1e-6)
                if od[i]=='ride':
                    pass
                elif od[i]!='hold':
                    lo=7. if role[i]=='a' else 9.; v=-vr[i]*.8 if L<lo*.7 else -vw[i]*.8 if L<lo else vw[i]*.9 if L>26 else 0
                    if t>busy[i]: vd[i]=n*v+np.array([-n[1],n[0]])*(.35*math.sin(t*.5+ph[i]) if v==0 else 0)
                    look[i]=math.degrees(math.atan2(n[0],-n[1]))
                if od[i] in('shoot','fight','ride','back') and t>cool[i] and t>busy[i] and L<46 and F[i] in SHOOT:
                    c_,h,ln=SHOOT[F[i]]; busy[i]=t+ln if role[i]!='r' else t; cool[i]=t+ln+.25+1.6*g.random(); c0=np.nonzero(df[i]<44)[0]; j=int(c0[int(g.integers(len(c0)))]) if len(c0) and b<0 else (-2-b if b>=0 else -1); E.append((t,'tir',i,c_,h,j)); 
            # --- riders with crossbows: they run along the line, they never go into it
            rd=np.nonzero(alive&(od=='ride'))[0]
            for i in rd:
                U=s.U[un[i]]; k_=np.nonzero(un==un[i])[0]
                if 'ring' not in U: U['ring']=(slot[k_].mean(0),U['order'][-1][3] if len(U['order'][-1])>3 else (9.,3.6))
                c0,(ra,rb)=U['ring']; w_=way[i]; sd_=np.array([-w_[1],w_[0]]); per=2*math.pi*math.sqrt((ra*ra+rb*rb)/2); v=spd[i] or 5.; th=2*math.pi*(np.searchsorted(k_,i)/len(k_))+(t-t0)*v/per*2*math.pi; q_=c0+sd_*ra*math.cos(th)+w_*rb*math.sin(th); tg_=-sd_*ra*math.sin(th)+w_*rb*math.cos(th); vd[i]=tg_/(np.linalg.norm(tg_)+1e-6)*v+np.clip((q_-P[i])*1.6,-2.5,2.5); near_=math.sin(th)>.15
                if not near_: cool[i]=max(cool[i],t+.12)
            # --- fire: away from where it will be
            for f,sd,ah in s.D:
                for (x,y,r) in f(t):
                    q=np.hypot(P[:,0]-x,P[:,1]-y); h=np.nonzero(alive&(side!=sd)&(q<r))[0]
                    for i in h: alive[i]=False; dead[i]=t; o=(P[i]-np.array([x,y])); o=o/(np.linalg.norm(o)+.2); E.append((t,'brule',int(i),-1,float(o[0]),float(o[1]))); tgt[tgt==i]=-1
                fu=f(t+ah)+f(t+ah*.5)
                if fu:
                    C=np.array(fu); q=np.hypot(P[:,None,0]-C[None,:,0],P[:,None,1]-C[None,:,1])-C[None,:,2]; m=q.argmin(1); qq=q[np.arange(N),m]; h=np.nonzero(alive&(side!=sd)&(qq<4.6)&(brave>.12))[0]; o=P[h]-C[m[h],:2]; o=o/(np.linalg.norm(o,axis=1,keepdims=True)+.1); vd[h]=o*vr[h][:,None]*1.08-way[h]*vr[h][:,None]*.35; look[h]=np.nan; tgt[h]=-1; busy[h]=np.minimum(busy[h],t); cool[h]=np.maximum(cool[h],t+.6)
            # --- they see it coming: a step back, a shield
            for q,S_ in enumerate(ST):
                if S_['warn']<=0 or not S_['t']-S_['warn']<t<S_['t']+S_['dur']: continue
                bx,by=S_['x'],S_['y']; bx=bx(t) if callable(bx) else bx; by=by(t) if callable(by) else by; dx,dy=P[:,0]-bx,P[:,1]-by; r=np.hypot(dx,dy)+1e-6; h=np.nonzero(alive&(side!=S_['side'])&(r<S_['r1']+3.5)&(brave<.72)&(t>S_['t']-S_['warn']*(1-.8*brave)))[0]
                if len(h):
                    vd[h]=np.stack([dx[h],dy[h]],1)/r[h][:,None]*(vw[h]*1.35)[:,None]; look[h]=np.degrees(np.arctan2(-dx[h],dy[h]))
                    for i in h:
                        if (q,i) not in seen and t>busy[i]: seen.add((q,i)); busy[i]=t+.5; (E.append((t+.2,'pare',int(i),-1)) if F[i] in('rempart','lancier','legionnaire_de_ligne') else None)
            # --- the great blows
            for q,S_ in enumerate(ST):
                if t<S_['t']-DT or t>S_['t']+S_['dur']+DT*1.5: continue
                bx,by=S_['x'],S_['y']; bx=bx(S_['t']) if callable(bx) else bx; by=by(S_['t']) if callable(by) else by; dx,dy=P[:,0]-bx,P[:,1]-by; r=np.hypot(dx,dy); an=np.degrees(np.arctan2(dy,dx)); span=S_['a1']-S_['a0']; u=((an-S_['a0'])*(1 if span>=0 else -1))%360
                inside=(r>S_['r0'])&(r<S_['r1']+R*.5)&(u<=abs(span)); when=(S_['t']+S_['law'](r)) if S_.get('law') else S_['t']+S_['dur']*(r/max(S_['r1'],.1) if S_.get('ring') else u/max(abs(span),1e-3)); h=np.nonzero(alive&inside&(t>=when-DT*.5)&(side!=S_['side'])&(mass<S_.get('m',20)))[0]
                for i in h:
                    ra=np.array([dx[i],dy[i]])/(r[i]+.1); ta=np.array([-ra[1],ra[0]])*(1 if span>=0 else -1); o=ra*S_['rad']+ta*(1-S_['rad']); o/=np.linalg.norm(o)+1e-6; o=o if S_.get('to') is None else o*.55+np.array(S_['to'])*.8; alive[i]=False; dead[i]=t; tgt[tgt==i]=-1; thr[i]=o*S_['v']*S_['up']/9.2*.9; E.append((max(t,when[i]),'vole',int(i),-1,float(o[0]*S_['v']),float(o[1]*S_['v']),float(S_['up'])))
            # --- the bodies
            nb=(d<2.4)&alive[None,:]&alive[:,None]&~eye; 
            if nb.any():      # step aside for the one who is in the way
                I,J=np.nonzero(nb); rel=D[I,J]; vv=vd[I]; sp=np.linalg.norm(vv,axis=1)+1e-6; fw=(rel*vv).sum(1)/sp; lat=(rel[:,0]*-vv[:,1]+rel[:,1]*vv[:,0])/sp; lim=R[I]+R[J]+.12; m=(fw>0)&(fw<2.1)&(np.abs(lat)<lim)&(sp>.4)&(tgt[I]!=J); I,J,lat,vv,sp,fw=I[m],J[m],lat[m],vv[m],sp[m],fw[m]; k=np.where(lat>0,-1,1)*(1-fw/2.3)*1.5; ad=np.zeros((N,2)); np.add.at(ad,I,np.stack([-vv[:,1]/sp,vv[:,0]/sp],1)*k[:,None]); al_=np.linalg.norm(ad,axis=1,keepdims=True); ad=ad/np.maximum(1,al_/1.6); bl=np.zeros(N); np.maximum.at(bl,I,np.clip(1.25-fw,0,1)); vd=vd*(1-.55*bl[:,None])+ad
            dn_=np.nonzero(~alive&(dead<t-.8))[0]
            if len(dn_):
                o=P[:,None]-(P[dn_]+thr[dn_])[None]; q=np.sqrt((o**2).sum(-1))+1e-6; ov=np.clip(.95-q,0,.6)*(mass<6)[:,None]; vd=vd+(o/q[...,None]*ov[...,None]).sum(1)*2.2
            vd[~alive]=0; sp=np.linalg.norm(vd,axis=1); vd[sp<.16]=0; ac=np.where(mass>3,7.,10.)[:,None]*DT; dv=vd-Vv; L=np.linalg.norm(dv,axis=1,keepdims=True); Vv=Vv+dv*np.minimum(1,ac/np.maximum(L,1e-6)); Vv[~alive]=0; P0=P.copy(); P=np.ascontiguousarray(P+Vv*DT)
            hd=np.stack([np.sin(np.radians(yaw)),-np.cos(np.radians(yaw))],1)
            heurt(P,hd,lg,R,mass,alive,3)
            for rep in range(2):
                for B,bp in zip(s.B,BP): o=P-bp; L=np.linalg.norm(o,axis=1)+1e-6; ov=np.clip(B.r+R-L,0,.5)*alive; P=P+o/L[:,None]*ov[:,None]
                for x,y,r in s.solid: o=P-np.array([x,y]); L=np.linalg.norm(o,axis=1)+1e-6; ov=np.clip(r+R-L,0,.4)*alive; P=P+o/L[:,None]*ov[:,None]
            Vv=np.where((alive&(np.linalg.norm(vd,axis=1)>.01))[:,None],.5*Vv+.5*np.clip((P-P0)/DT,-8,8),Vv*.6)
            # --- turn: towards the foe when he is close, else where the feet go
            sp=np.linalg.norm(Vv,axis=1); mvd=np.degrees(np.arctan2(Vv[:,0],-Vv[:,1])); face=np.where(np.isnan(look),np.where(sp>.45,mvd,yaw),look); face=np.where((sp>2.4)&(np.abs((mvd-face+180)%360-180)>70)&(lg==0),mvd,face); face=np.where((lg>0)&(sp>.5),mvd,face); dy=(face-yaw+180)%360-180; mx=np.where(lg>0,130,330)*DT; yaw=yaw+np.clip(dy*.22,-mx,mx)*alive
            for i in np.nonzero(alive&(dead<=t))[0]: alive[i]=False; tgt[tgt==i]=-1; tgt[i]=-1
            X[it,:,0:2]=P; X[it,:,2]=yaw
        k0=max(0,int(round((keep-t0)/DT))); s.t0=t0+k0*DT; s.X=X[k0:]; s.X0=X; s.tt0=t0; s.dead=dead; s.E=[e for e in E if e[0]>keep-4.5 or e[1] in('tombe','vole','brule')]; s.side=side; return s
    # ------------------------------------------------ what the others need
    def stats(s):
        """How alive is it? share of the living who move, strike or shoot; overlaps; speed of turning legs."""
        X=s.X; N=X.shape[1]; al=(s.dead[None,:]>(s.t0+np.arange(len(X))*DT)[:,None]); P=X[...,:2]; mn=1e9; bad=0
        R=np.array([KIND[fam(n)][0] for n in s.names]); 
        for it in range(0,len(X),6):
            k=np.nonzero(al[it])[0]; p=P[it,k]; d=np.hypot(p[:,None,0]-p[None,:,0],p[:,None,1]-p[None,:,1])+np.eye(len(k))*9; bad=max(bad,int(((d<(R[k][:,None]+R[k][None,:])*.78).any(1)).sum()))
        act=np.zeros(N,bool); [act.__setitem__(e[2],True) for e in s.E if e[1] in('coup','tir','garde','pare','recule','tombe','vole','brule') and e[0]>s.t0]; mv=np.linalg.norm(P[-1]-P[0],axis=1)>.6; mv|=(np.linalg.norm(np.diff(P[::10],axis=0),axis=2).sum(0)>1.); live=(act|mv)
        return dict(n=N,vivants=int(al[-1].sum()),actifs=round(float(live.mean()),2),bougent=round(float(mv.mean()),2),collisions=bad,coups=sum(e[1]=='coup' and e[0]>s.t0 for e in s.E),tirs=sum(e[1]=='tir' and e[0]>s.t0 for e in s.E),morts=int((s.dead<1e8).sum()))
    def save(s,p):
        import json; os.makedirs(os.path.dirname(p),exist_ok=True); st=2; X=s.X[::st]; o=X[0].copy(); q=np.round((X-o)*np.array([200,200,20])).astype(np.int16); np.savez_compressed(p,q=np.diff(q,axis=0,prepend=0).astype(np.int16),o=o.astype(np.float32),t0=s.t0,st=st,dead=s.dead.astype(np.float32),side=s.side.astype(np.int8),names=np.array(s.names),E=json.dumps([[round(float(v),3) if isinstance(v,(float,np.floating)) else (int(v) if isinstance(v,(int,np.integer)) else v) for v in e] for e in s.E]))
    def load(s,p):
        import json; z=np.load(p); s.X=np.cumsum(z['q'].astype(np.int32),axis=0)/np.array([200.,200,20])+z['o']; s.dt=float(z['st'])*DT; s.t0=float(z['t0']); s.dead=z['dead'].astype(float); s.side=z['side']; s.names=[str(n) for n in z['names']]; s.E=[tuple(e) for e in json.loads(str(z['E']))]; return s
