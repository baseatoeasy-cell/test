"""Fire, smoke, sparks, dust: particles drawn over the render with its depth (soft edges), in light, by a small C program."""
import numpy as np, ctypes, os, subprocess
W=os.path.dirname(os.path.abspath(__file__))+'/'
C=r'''
#include <math.h>
#include <string.h>
typedef struct{float x,y,d,rx,ry,c,s; float r,g,b; float a,heat,erode,soft; int tex,mode;} P;
/* mode 0: fire (ramp), 1: smoke/dust (colour), 2: spark (colour, additive), 3: green fire */
void draw(float*img,const float*z,int w,int h,const P*p,int n,const float*tex,int ts,const float*ramp,const float*ramp2){
#pragma omp parallel for schedule(dynamic,1)
 for(int band=0;band<(h+31)/32;band++){int y0b=band*32,y1b=y0b+32>h?h:y0b+32;
 for(int i=0;i<n;i++){const P*q=p+i; float ex=fabsf(q->c)*q->rx+fabsf(q->s)*q->ry,ey=fabsf(q->s)*q->rx+fabsf(q->c)*q->ry;
  int x0=(int)floorf(q->x-ex),x1=(int)ceilf(q->x+ex),y0=(int)floorf(q->y-ey),y1=(int)ceilf(q->y+ey);
  if(x0<0)x0=0; if(x1>w-1)x1=w-1; if(y0<y0b)y0=y0b; if(y1>y1b-1)y1=y1b-1; if(x0>x1||y0>y1)continue;
  const float*T=tex+(size_t)q->tex*ts*ts;
  for(int y=y0;y<=y1;y++){float*o=img+(size_t)(y*w+x0)*3; const float*zz=z+(size_t)y*w+x0;
   for(int x=x0;x<=x1;x++,o+=3,zz++){ float k=(*zz-q->d)/q->soft; if(k<=0)continue; if(k>1)k=1;
    float dx=x-q->x,dy=y-q->y,u=(dx*q->c+dy*q->s)/q->rx,v=(-dx*q->s+dy*q->c)/q->ry; if(u<=-1||u>=1||v<=-1||v>=1)continue;
    if(q->mode==2){float r=1-u*u,t=1-v*v; float a=r*t*t*t*k*q->a; o[0]+=q->r*a;o[1]+=q->g*a;o[2]+=q->b*a;continue;}
    float fx=(u+1)*.5f*(ts-1.001f),fy=(v+1)*.5f*(ts-1.001f); int ix=(int)fx,iy=(int)fy; float ax=fx-ix,ay=fy-iy; const float*t=T+iy*ts+ix;
    float d=(t[0]*(1-ax)+t[1]*ax)*(1-ay)+(t[ts]*(1-ax)+t[ts+1]*ax)*ay; d=(d-q->erode)/(1.0001f-q->erode); if(d<=0)continue;
    if(q->mode==1){float a=d*1.6f; if(a>1)a=1; a*=q->a*k; float l=.62f+.55f*d; o[0]=o[0]*(1-a)+q->r*l*a;o[1]=o[1]*(1-a)+q->g*l*a;o[2]=o[2]*(1-a)+q->b*l*a;continue;}
    float a=d*2.2f; if(a>1)a=1; a*=k*q->a; float he=q->heat*(.35f+.9f*d); if(he>1)he=1; if(he<0)he=0; const float*R=(q->mode==3?ramp2:ramp)+3*(int)(he*255);
    float cov=a*.62f; o[0]=o[0]*(1-cov)+R[0]*a;o[1]=o[1]*(1-cov)+R[1]*a;o[2]=o[2]*(1-cov)+R[2]*a;
   }}}}}
'''
def lib():
    p=W+'_peintre.so'
    if not os.path.exists(p) or os.path.getmtime(p)<os.path.getmtime(__file__):
        open(W+'_peintre.c','w').write(C); subprocess.check_call(['gcc','-O3','-march=native','-ffast-math','-fopenmp','-shared','-fPIC',W+'_peintre.c','-o',p,'-lm'])
    return ctypes.CDLL(p)
DT=np.dtype([(k,'f4') for k in 'x y d rx ry c s r g b a heat erode soft'.split()]+[('tex','i4'),('mode','i4')])
def textures(n=24,s=160,seed=3):
    import blocs as B
    y,x=np.mgrid[0:s,0:s]/(s-1)*2-1; out=[]
    for i in range(n):
        q=B.fbm(x*1.6+7*i,y*1.6+3*i,seed+i,3)-.5; r=B.fbm(x*1.6+31+7*i,y*1.6+3*i,seed+90+i,3)-.5
        f=B.fbm((x+q*1.1)*2.6+5*i,(y+r*1.1)*2.6,seed+200+i,5); f=1-np.abs(2*f-1)*1.5  # billows
        g=B.fbm((x+q)*1.3+5*i,(y+r)*1.3,seed+400+i,3)
        d=np.hypot(x+q*.5,y+r*.5); m=np.clip(1-d**2.2/.86,0,1); v=m*(.35+.45*f+.55*g); edge=np.clip((1-np.maximum(abs(x),abs(y)))*6,0,1); v=np.clip(v*edge,0,None); out.append((v/v.max()).astype(np.float32))
    return np.stack(out)
def ramps():
    h=np.linspace(0,1,256)[:,None]
    def r(st): p=[a for a,_ in st]; return np.stack([np.interp(h[:,0],p,[c[k] for _,c in st]) for k in range(3)],-1).astype(np.float32)
    fire=r([(0,(0,0,0)),(.15,(.10,.012,.002)),(.33,(.62,.055,.004)),(.52,(1.9,.27,.015)),(.72,(4.0,.95,.06)),(.88,(6.4,2.3,.24)),(1,(9.,4.6,.9))])
    jade=r([(0,(0,0,0)),(.15,(.002,.06,.04)),(.35,(.02,.75,.42)),(.55,(.05,1.5,.85)),(.75,(.25,3.4,2.0)),(1,(2.6,7,4.8))]); return fire,jade
class Painter:
    def __init__(s): s.L=lib(); s.T=textures(); s.R=ramps()
    def draw(s,img,z,p):
        p=np.ascontiguousarray(p); f=lambda a: a.ctypes.data_as(ctypes.c_void_p); s.L.draw(f(img),f(z),img.shape[1],img.shape[0],f(p),len(p),f(s.T),s.T.shape[1],f(s.R[0]),f(s.R[1]))
# ------------------------------------------------------------------ simulation
class Sim:
    """Everything from a list of births: arrays of t0,life,x0,v,drag,rise,size0,size1,kind... evaluated in closed form at any time."""
    F='t0 life x y z vx vy vz drag rise s0 s1 heat a kind tex spin ang r g b ground upright'.split()
    def __init__(s): s.L=[]
    def add(s,n,**k):
        a=np.zeros((n,len(s.F)),np.float32)
        for q,v in dict(drag=2.,life=1.,s0=.3,s1=1.,heat=1.,a=1.,ground=-1e3,**k).items() if False else {**dict(drag=2.,life=1.,s0=.3,s1=1.,heat=1.,a=1.,ground=-1e3),**k}.items(): a[:,s.F.index(q)]=v
        g=np.random.default_rng(len(s.L)*13+n); a[:,s.F.index('tex')]=g.integers(0,24,n); a[:,s.F.index('ang')]=g.random(n)*6.28
        if 'spin' not in k: a[:,s.F.index('spin')]=(g.random(n)-.5)*1.6
        s.L.append(a)
    def done(s): s.A=np.concatenate(s.L) if s.L else np.zeros((0,len(s.F)),np.float32); return s.A
    def at(s,t,wind=(1.2,-.6,0)):
        A=s.A; A=A[(A[:,0]<=t)&(A[:,0]+A[:,1]>t)]; c={k:A[:,i] for i,k in enumerate(s.F)}; u=t-c['t0']; k=np.maximum(c['drag'],.01); e=(1-np.exp(-k*u))/k
        X=c['x']+c['vx']*e; Y=c['y']+c['vy']*e; Z=c['z']+c['vz']*e+c['rise']*(u-e*.8); kw=1-np.exp(-k*u*.5); X=X+wind[0]*u*kw; Y=Y+wind[1]*u*kw
        # turbulence
        f=np.minimum(u,1.5)*(.25+.35*c['s1']); X=X+f*np.sin(Y*.9+c['ang']+u*2.1)*.6; Y=Y+f*np.cos(X*.8+c['ang']*2+u*1.7)*.6; Z=Z+f*np.sin(X*.7+c['ang']*3+u*2.4)*.35
        under=c['ground']-Z; hit=under>0; Z=np.where(hit,c['ground']+.15+.15*np.minimum(under,2),Z)
        push=np.where(hit,np.minimum(under,6)*.55,0); X=X+push*np.cos(c['ang']*7); Y=Y+push*np.sin(c['ang']*7)
        vx=c['vx']*np.exp(-k*u); vy=c['vy']*np.exp(-k*u); vz=np.where(hit,0,c['vz']*np.exp(-k*u)+c['rise']); return c,u,np.stack([X,Y,Z],-1),np.stack([vx,vy,vz],-1)
def project(X,cam):
    R=cam['M'][:3,:3]; p=(X-cam['M'][:3,3])@R; d=-p[:,2]; d1=np.maximum(d,.05); return cam['cx']+p[:,0]/d1*cam['f'],cam['cy']-p[:,1]/d1*cam['f'],d
def sprites(sim,t,cam,light,shut=.5/30,fog=None):
    c,u,X,V=sim.at(t); 
    if not len(u): return np.zeros(0,DT)
    x,y,d=project(X,cam); x2,y2,_=project(X+(V-np.array(cam['v']))*shut,cam); q=u/c['life']; size=c['s0']+(c['s1']-c['s0'])*(1-(1-q)**2); r=size*cam['f']/np.maximum(d,.3)
    k=c['kind'].astype(int); P=np.zeros(len(u),DT); P['x']=x;P['y']=y;P['d']=d;P['tex']=c['tex']
    dx,dy=x2-x,y2-y; l=np.hypot(dx,dy); st=np.minimum(l,r*2.2); an=c['ang']+c['spin']*u
    sp=(k==2); P['c']=np.where(sp,dx/np.maximum(l,1e-3),np.cos(an)); P['s']=np.where(sp,dy/np.maximum(l,1e-3),np.sin(an)); mv=(~sp)&(l>r*.25)&(c['upright']<.5); up=c['upright']>.5; sway=np.sin(c['ang']*5+u*7)*.25; P['c']=np.where(up,np.cos(sway),P['c']); P['s']=np.where(up,np.sin(sway),P['s']); P['c']=np.where(mv,dx/np.maximum(l,1e-3),P['c']); P['s']=np.where(mv,dy/np.maximum(l,1e-3),P['s'])
    P['rx']=np.where(sp,np.maximum(r,.55)+l*.6,r+np.where(mv,st*.6,0)); P['ry']=np.maximum(r,.55); P['rx']=np.where(up,r*.62,P['rx']); P['ry']=np.where(up,r*1.55,P['ry'])
    fade=np.clip(q/.08,0,1)*np.clip((1-q)/.35,0,1); P['mode']=np.where(k==4,1,k)
    P['a']=c['a']*np.where(sp,np.clip((1-q)*2,0,1)*np.clip(r/.55,.05,1),np.where(k==1,fade,np.clip((1-q)/.25,0,1)))
    P['heat']=c['heat']*np.clip(1.05-q*.95,0,1); P['erode']=np.where((k==0)|(k==3),.08+.72*q**1.3,.06+.35*q); P['soft']=np.where(sp,.3,np.maximum(.35,size*.7))
    col=np.stack([c['r'],c['g'],c['b']],-1)
    sm=(k==1); 
    if sm.any() and light is not None: col[sm]=col[sm]*light(X[sm],t)
    if fog is not None:
        fc,fk=fog(X,d); col=np.where(sm[:,None],col*(1-fk[:,None])+fc*fk[:,None],col); P['a']=np.where(sm,P['a'],P['a']*(1-.6*fk))
    P['r'],P['g'],P['b']=col.T; near=np.where((k==0)|(k==3),np.clip((d-1.6)/3.2,0,1),np.where(k==2,np.clip((d-1.8)/1.8,0,1),np.clip((d-.6)/1.6,0,1))); P['a']*=near
    ok=(d>.5)&(r<4000)&(P['a']>.004)&(x+P['rx']+P['ry']>0)&(x-P['rx']-P['ry']<cam['w'])&(y+P['rx']+P['ry']>0)&(y-P['rx']-P['ry']<cam['h']); P=P[ok]; return P[np.argsort(-P['d'],kind='stable')]
