"""From the war (guerre.py) to bodies: paths, legs, blows, falls, arrows. Three distances: A armature with blur, B own pose skinned each frame, C shared poses."""
import math,os,numpy as np
import anim as M, vivants as V, foule as F, guerre as G
from vivants import Being
NEAR,MID=15.,58.; HORSE=('cavalier_de_bronze','molosse_de_garde_de_korvath','tusker')
def clean(X,dt):
    """Those who only shift their weight stand still; those who move, move smoothly."""
    n=len(X); P=X[...,:2].astype(float).copy(); Y=np.degrees(np.unwrap(np.radians(X[...,2].astype(float)),axis=0)); w=max(1,int(.3/dt)); S_=M.gauss(P,.10/dt); sp=np.zeros(P.shape[:2]); a=np.minimum(np.arange(n)+w,n-1); b=np.maximum(np.arange(n)-w,0); sp=np.linalg.norm(S_[a]-S_[b],axis=2)/((a-b)*dt)[:,None]; still=sp<.26
    for i in range(P.shape[1]):
        c=S_[:,i].copy(); off=np.zeros(2)
        for u,v in M.runs(still[:,i]):
            if (v-u)*dt<.35: continue
            c[u:v+1]=S_[u:v+1,i].mean(0)
        P[:,i]=c
    return M.gauss(P,.085/dt),M.gauss(Y,.07/dt)
class Troops:
    def __init__(s,S,war,scale=None,near=NEAR,mid=MID):
        s.S=S; s.w=war; s.sc=scale or {}; s.near,s.mid=near,mid; s.dt=getattr(war,'dt',G.DT); s.P,s.Y=clean(war.X,s.dt); s.T=war.t0+np.arange(len(s.P))*s.dt; s.N=len(war.names); s.ev=[[] for _ in range(s.N)]
        war.E=[e if not(e[1]=='coup' and e[3]=='briser') else (*e[:3],'fracas',1.25,*e[5:]) for e in war.E]
        for e in war.E: s.ev[e[2]].append(e)
        S.troops=s; s.hits()
    def at(s,i,T):
        T=np.asarray(T,float); return np.stack([np.interp(T,s.T,s.P[:,i,0]),np.interp(T,s.T,s.P[:,i,1])],1)
    def yaw(s,i,T): return np.interp(np.asarray(T,float),s.T,s.Y[:,i])
    def scale(s,i): return s.sc.get(G.fam(s.w.names[i]),1.25 if s.w.names[i] in('golem_de_selenite','titan_de_korvath') else 1.)
    def hits(s):
        S=s.S
        for e in s.w.E:
            if e[1]=='coup' and e[7]!=-1:
                t=e[0]+e[5]; j=e[7]; i=e[2]; p=s.at(i,[t])[0]; q=s.at(j,[t])[0] if j>=0 else p+np.array([math.sin(math.radians(s.yaw(i,[t])[0])),-math.cos(math.radians(s.yaw(i,[t])[0]))])*1.6; m=p*.42+q*.58; big=G.fam(s.w.names[i]) in G.HEAVY; S.hits.append((t,m[0],m[1],1.3 if not big else 2.4))
    def being(s,i):
        """One of them as a hero of the film would be."""
        import plans
        n=s.w.names[i]; b=Being(n,lambda T,i=i:s.at(i,T),lambda T,i=i:s.yaw(i,T),s.scale(i),seed=1000+i); b.L=[]; g=np.random.default_rng([i,7]); k=b.sk; last=-9.
        jo=getattr(s.S,'jolt',None)
        if jo and s.w.side[i]==0 and G.fam(n) in('lancier','rempart'): d=abs(s.at(i,[jo[0]])[0][0]-jo[1](s.at(i,[jo[0]])[0][1])); b.jolt=[(jo[0]+.035*d+.05*float(g.random()),jo[2]*math.exp(-d/4.))]
        cv=getattr(s,'cover',None)
        if cv and n==cv[0]: d=plans.DEF[n]; u=float(g.random())*.35; b.do(cv[1]+u,d[0],0,1.,d[1]+.06,fade=.2,out=.2,upper=True); b.do(cv[1]+u+d[1]+.03,d[0],d[1]+.03,.012,cv[2],fade=.05,out=.4,upper=True)
        for e in sorted(s.ev[i],key=lambda e:e[0]):
            t,kind=e[0],e[1]
            if kind=='coup':
                c,h,le,ta=e[3:7]
                if c in k.clips: b.do(t,c,max(0,h-le),1.,le+ta,fade=.20,out=.30); last=t+le+ta
            elif kind=='tir':
                c=e[3]
                if c in k.clips: b.do(t,c,0.,1.,None,fade=.25,out=.35,upper=G.fam(n)=='cavalier')
                if G.fam(n)=='cavalier':
                    j=e[5]; tp=s.at(j,[t+1.5])[0] if j>=0 else np.asarray(s.w.B[-2-j].pos(t+1.5),float)[:2] if j<=-2 else None
                    if tp is not None:
                        def turn(q,T,Q,P,t=t,tp=tp): p=q.xy(T); y=q.yaw(T); a=(np.degrees(np.arctan2(tp[0]-p[:,0],-(tp[1]-p[:,1])))-y+180)%360-180; M.turn(q.sk,Q,P,q.sk.roles['chest'],np.tile([0,0,1.],(len(T),1)),np.clip(a,-115,115)*M.sm(t+.2,t+.9,T)*(1-M.sm(t+1.8,t+2.6,T))); return Q,P
                        b.edits.append(turn)
            elif kind=='garde':
                d=plans.DEF.get(n) if n in plans.DEF else None
                if d: b.do(t-.3,d[0],0,1.,d[1]+.06,fade=.2,out=.2,upper=True); b.do(t+d[1]-.27,d[0],d[1]+.03,.012,e[3],fade=.05,out=.4,upper=True)
            elif kind in('pare','recule'):
                d=plans.DEF.get(n) if n in plans.DEF else None
                if kind=='pare' and d: b.do(t-d[1],d[0],0.,1.,.62,fade=.14,out=.26)
                elif 'impact' in k.clips: b.do(t-.03,'impact',.02,.95,.42,fade=.09,out=.28,w=.45 if kind=='pare' else .85)
                elif 'choc' in k.clips: b.do(t-.03,'choc',0,1.,.6,fade=.1,out=.3,w=.8)
            elif kind=='tombe':
                if 'chute' in k.clips: b.L=[l for l in b.L if l[0]<t]; b.do(t-.02,'chute',.10,1.05,hold=True,free=True,fade=.14)
                else: b.blast(t,(e[4]*2.,e[5]*2.),2.2,95*(1 if i%2 else -1),i)
            elif kind in('vole','brule'):
                b.L=[l for l in b.L if l[0]<t]
                if kind=='brule': v=np.array([e[4],e[5]])*(4.5+3.5*g.random())+g.normal(size=2)*1.2; up=4.6+3.6*g.random()
                elif len(e)>6: v=np.array([e[4],e[5]])*(.75+.5*g.random())+g.normal(size=2)*1.; up=e[6]*(.7+.5*g.random())
                else: v=np.array([e[4],e[5]])*(4.5+2.5*g.random()); up=3.6+2*g.random()
                b.blast(t,v,up*(.6 if n in HORSE or G.fam(n)=='cavalier' else 1),(1 if g.random()<.5 else -1)*(170+190*g.random()) if not(n in HORSE or G.fam(n)=='cavalier') else (1 if g.random()<.5 else -1)*110,i)
        x=getattr(s,'extra',{}).get(i)
        if x: x(b)
        return b
    # ------------------------------------------------ on the film
    def ready(s,fr,TW,Gd,SC):
        import bpy,plateau
        S=s.S; tm=np.linspace(0,S.T,13); cam=[plateau.camera_at(S,t) for t in tm]; tc=np.array([S.clock(t) for t in tm]); ts=[f/plateau.FPS for f in fr]; cf=[plateau.camera_at(S,t) for t in ts[::max(1,len(ts)//10)]+ts[-1:]]; tf=np.array([S.clock(t) for t in ts[::max(1,len(ts)//10)]+ts[-1:]]); fr=list(fr); s.fr={f:k for k,f in enumerate(fr)}; s.TW=np.asarray(TW,float); s.bl=[]; s.cl=[]; cnt=[0,0,0]; T=np.arange(-.75,S.Tw+.45,1/60.); col=bpy.context.collection; s.Z=Gd
        for i in range(s.N):
            if i in getattr(s,'absent',()): continue
            sc=s.scale(i); rad=2.6*sc+(2.5 if s.w.names[i] in F.HV else 0); p=s.at(i,tc); z=Gd(p[:,0],p[:,1])+1; dist=min(float(np.linalg.norm(np.array([*a,b])-m[:3,3])) for a,b,(m,f) in zip(p,z,cam)); on=False
            q=s.at(i,tf); zf=Gd(q[:,0],q[:,1])+1
            for a,b,(m,fov) in zip(q,zf,cf):
                d=(np.array([*a,b])-m[:3,3])@m[:3,:3]; zz=-d[2]
                if np.linalg.norm(d)<rad+4 or (zz>0 and abs(d[0])<zz*math.tan(math.radians(fov/2))*1.05+rad and abs(d[1])<zz*math.tan(math.radians(fov/2))*.54+rad+1): on=True; break
            if not on: continue
            if dist<1.7+sc*.5 and min(float(np.hypot(a[0]-m[0,3],a[1]-m[1,3])) for a,(m,f) in zip(p,cam))<.9 and min(m[2,3]-b for b,(m,f) in zip(z,cam))<1.6: continue      # nobody inside the lens
            if dist<s.near: b=s.being(i); b.always=True; Q,P=b.solve(T,Gd); V.write(b,T,fr,Q,P,s.TW); cnt[0]+=1; continue
            if dist<s.mid:
                b=s.being(i); Q,P=b.solve(T,Gd); u=np.clip((s.TW-T[0])*60,0,len(T)-1.001); a=u.astype(int); f=(u-a)[:,None,None]; Qf=M.nl(Q[a],Q[a+1],f).astype(np.float32); Pf=(P[a]*(1-f)+P[a+1]*f).astype(np.float32); sf=b.sc[a].astype(np.float32); o=bpy.data.objects.new('soldat',b.sk.model.mesh.data.copy()); col.objects.link(o); s.bl.append((o,b.sk,Qf,Pf,sf,b.scale)); cnt[1]+=1; continue
            s.cl.append(i); cnt[2]+=1
        s.co={}; 
        for i in s.cl: o=bpy.data.objects.new('loin',V.skel(s.w.names[i]).model.mesh.data.copy() if False else V.skel(s.w.names[i]).model.mesh.data); col.objects.link(o); o.scale=[1.]*3; s.co[i]=o
        s.pool={}; s.D=np.concatenate([np.zeros((1,s.N)),np.cumsum(np.linalg.norm(np.diff(s.P,axis=0),axis=2),axis=0)]); print('soldats',s.N,'proches/moyens/loin',cnt,flush=True)
    def far(s,i,t):
        """(loop, seconds in it, yaw or None) of one who is far."""
        n=s.w.names[i]; sc=s.scale(i); ph=(i*.618)%1
        for e in reversed(s.ev[i]):
            if e[0]>t: continue
            if e[1] in('vole','brule','tombe'):
                if 'hips' in V.skel(n).roles and n not in F.HV[2:]:
                    d=np.array([e[4],e[5]],float) if len(e)>5 else np.array([1.,0]); a=math.degrees(math.atan2(-d[0],d[1])); y=float(s.yaw(i,[e[0]])[0]); return F.fly(n,int(round((y-a)/90.))%4,i%3,sc),min(t-e[0],3.6),a
                return F.rest(n,scale=sc),0.,None
            if e[1]=='coup' and t<e[0]+e[5]+e[6] and e[3] in V.skel(n).clips: return F.once(n,e[3],max(0.,e[4]-e[5]),1.,sc,round(.6+e[5]+e[6]+.4,2)),.6+t-e[0],None
            if e[1]=='tir' and t<e[0]+3.6 and e[3] in V.skel(n).clips and G.fam(n)!='cavalier': return F.once(n,e[3],0.,1.,sc),min(.6+t-e[0],F.once(n,e[3],0.,1.,sc).len-.01),None
        k=(t-s.T[0])/s.dt; j=int(np.clip(k,1,len(s.T)-2)); v=(s.D[j+1,i]-s.D[j-1,i])/(2*s.dt); kd=G.KIND[G.fam(n)]
        if v>.45: l=F.run(n,kd[2] if v>(kd[1]+kd[2])*.5 else kd[1],sc); d=s.D[j,i]+(k-j)*(s.D[min(j+1,len(s.D)-1),i]-s.D[j,i]); return l,(d/l.v+ph*l.len),None
        l=F.rest(n,scale=sc); return l,t*.95+ph*l.len,None
    def tick(s,f):
        k=s.fr[f]; t=float(s.TW[k])
        for o,sk,Q,P,sc,scale in s.bl: o.data.vertices.foreach_set('co',F.skin(sk,Q[k],P[k],sc[k],scale).astype(np.float32).ravel()); o.data.update()
        use={}; done={}
        for i in s.cl:
            l,u,a=s.far(i,t); u=round(u*30)/30. if not l.cyc else round((u%l.len)*30)/30.; q=(id(l),round(u,3)); o=s.co[i]
            if q not in use:
                L=s.pool.setdefault(l.k.name,[]); j=done.get(l.k.name,0); done[l.k.name]=j+1
                if j>=len(L): L.append(l.k.model.mesh.data.copy())
                L[j].vertices.foreach_set('co',l.verts(u).astype(np.float32).ravel()); L[j].update(); use[q]=L[j]
            o.data=use[q]; p=s.at(i,[t])[0]; o.location=(p[0],p[1],float(s.Z(np.array([p[0]]),np.array([p[1]]))[0])); o.rotation_euler=(0,0,math.radians(a if a is not None else float(s.yaw(i,[t])[0])))
# ------------------------------------------------------------------ what they send
def traits(S,tr,cap=(230,150,60,30,26)):
    """Arrows, bolts, needles, crystals and seals, from the hands of those who really shoot, to where the foe really is."""
    import magie as X, plans, plateau
    w=tr.w; g=np.random.default_rng(77); A=[];B=[];N=[];C=[];Z=[];H=[]; c0=np.array(S.cam(S.T*.5))
    for e in w.E:
        if e[1]!='tir' or not -2.2<e[0]<S.Tw+.1: continue
        t,_,i,clip,h,j=e[:6]; n=w.names[i]; f=G.fam(n); th=t+h; p=tr.at(i,[th])[0]; y=math.radians(tr.yaw(i,[th])[0]); d=np.array([math.sin(y),-math.cos(y)]); d=d if f!='cavalier' or j<0 else (tr.at(j,[th])[0]-p)/(np.linalg.norm(tr.at(j,[th])[0]-p)+1e-6); z=float(S.L.z(*p))
        if j<=-2:
            O=w.B[-2-j]; q=np.asarray(O.pos(th+.6),float)[:2]; zt=(float(S.L.z(*q))+1.8+1.6*g.random()) if O.z is None else (O.z(th+.6) if callable(O.z) else O.z)+g.normal()*1.; q=q+g.normal(size=2)*.5
            if O.veil: v=np.array([p[0]-q[0],p[1]-q[1],z+1.4-zt]); v=v/np.linalg.norm(v)+g.normal(size=3)*.12; q=q+v[:2]*O.veil; zt=zt+v[2]*O.veil
        elif j>=0: q=tr.at(j,[th+.6])[0]+g.normal(size=2)*.5; zt=float(S.L.z(*q))+(1.1 if g.random()<.55 else -.05)
        else: q=p+d*(16+8*g.random())+g.normal(size=2)*1.5; zt=float(S.L.z(*q))-.05
        G1=(1,) if zt>float(S.L.z(*q))+.4 else (); hv=j<=-2; L=float(np.linalg.norm(q-p)); near=float(np.hypot(*(p-c0[:2])))
        if f=='archer': A.append((near,(th,(p[0]+d[0]*.7,p[1]+d[1]*.7,z+1.45),(q[0],q[1],zt),30.,(.04*L+.5+1.4*g.random())*(1 if not hv else .4),*G1))); (H.append((near,(th+L/30.,q[0],q[1],zt))) if hv else None)
        elif f=='cavalier': B.append((near,(th,(p[0]+d[0]*1.,p[1]+d[1]*1.,z+2.9),(q[0],q[1],zt),44.,.25,*G1)))
        elif f=='aiguilleur_de_sang': [N.append((near,(th+.09*k,(p[0]+d[0]*.7,p[1]+d[1]*.7,z+1.55),(q[0]+.35*(k-1),q[1],zt),32.,.5,*G1))) for k in range(3)]
        elif f=='prismiste': C.append((near,(th,p+d*.7,z+1.6,q,zt,L,hv)))
        elif f=='graveur_des_sceaux': Z.append((near,(t,th,p,z,q,float(S.L.z(*q)),i)))
    cut=lambda L,n:[b for _,b in sorted(L,key=lambda a:a[0])[:n]]
    if A: X.arrows(S,cut(A,cap[0]))
    if B: X.arrows(S,cut(B,cap[2]),(.45,1.,.55),'carreau',(1.2,4.4,2.))
    if N: X.arrows(S,cut(N,cap[1]),(1.,.10,.05),'aiguille',(7.,.8,.3))
    for t,x,y,zz in cut(H,90): plans.sparks(S,t,x,y,zz,7,3.2,(4.,8.,6.))
    for th,p,z,q,zt,L,hv in cut(C,cap[3]):
        D=max(.35,L/26.); a=np.array([p[0],p[1],z]); b=np.array([q[0],q[1],zt]); X.shard(S,lambda T,a=a,b=b,th=th,D=D,L=L:a+(b-a)*np.clip((T-th)/D,0,1)[:,None]+np.array([0,0,1.])*(.35*L*np.clip((T-th)/D,0,1)*(1-np.clip((T-th)/D,0,1)))[:,None],lambda T:.26+0*T,th,th+D,spin=9.); plans.sparks(S,th+D,b[0],b[1],b[2]+.4,26,5.,(1.2,7.,8.)); (plans.flash(S,th+D,b[0],b[1],b[2]+.3,6,1.0,3) if not hv else None)
    for t,th,p,z,q,zq,i in cut(Z,cap[4]):
        X.seal(S,(p[0],p[1],z+.06),1.15,t+.2,th+1.3,strength=4.); X.seal(S,(q[0],q[1],zq+.07),1.3,th-.35,th+.55,strength=5.,spin=2.); plans.sparks(S,th+.35,q[0],q[1],zq+.4,40,6.5,(11.,1.4,.4)); plans.flash(S,th+.35,q[0],q[1],zq+.6,9,1.4)
