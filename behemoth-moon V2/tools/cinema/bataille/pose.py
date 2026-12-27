"""Paints the particles over the renders, then the light of the film: bloom, tone, vignette. python pose.py <dir> <out dir> [height]"""
import sys,os,glob,pickle,math
os.environ['OPENCV_IO_ENABLE_OPENEXR']='1'
import numpy as np, cv2, fx
import OpenEXR
SKYV=((.10,.20,.23),(.33,.47,.46)); 
def read(p):
    with OpenEXR.File(p) as f:
        ch=f.parts[0].channels if len(f.parts)==1 else {k:v for q in f.parts for k,v in q.channels.items()}
        c=[v for k,v in ch.items() if 'Combined' in k or k in('RGBA','RGB')]; z=[v for k,v in ch.items() if 'Depth' in k or k.endswith('Z')]
        if c: img=c[0].pixels[...,:3]
        else:
            g=lambda q:[v for k,v in ch.items() if k.endswith('Combined.'+q) or k==q][0].pixels; img=np.stack([g('R'),g('G'),g('B')],-1)
        return np.ascontiguousarray(img.astype(np.float32)),np.ascontiguousarray(z[0].pixels.astype(np.float32).reshape(img.shape[:2]))
def sky(d,s):
    x,z=d[:,0],np.minimum(np.abs(d[:,2])**.55,1)[:,None]; side=np.clip(x*.75+.5,0,1)[:,None]; f=lambda a:np.array(a[1])*(1-z)+np.array(a[0])*z
    D=np.array(s['sun_dir'],float); D/=np.linalg.norm(D); return f(s['val'])*(1-side)+f(s['leg'])*side+np.maximum(d@D,0)[:,None]**26*.75*np.array(s['sun'])
def tone(x):
    x=np.maximum(x,0); l=x@np.array([.2126,.7152,.0722],np.float32); 
    # highlights lose their colour slowly, like film
    a,b,c,d,e=2.51,.03,2.43,.59,.14; y=x*.78; t=np.clip(y*(a*y+b)/(y*(c*y+d)+e),0,1); m=x.max(-1,keepdims=True); k=np.clip((m-3)/14,0,.55); return t*(1-k)+t.max(-1,keepdims=True)*k
def grade(img,t=0,f=0):
    h,w=img.shape[:2]; b=np.maximum(img-1.1,0); b=np.minimum(b,30); acc=0
    for s,k in ((.006,.34),(.02,.22),(.07,.16)):
        q=max(1,int(s*w/4)); sm=cv2.resize(b,(max(8,w//q),max(8,h//q)),interpolation=cv2.INTER_AREA); sm=cv2.GaussianBlur(sm,(0,0),4); acc=acc+k*cv2.resize(sm,(w,h),interpolation=cv2.INTER_CUBIC)
    x=img+np.maximum(acc,0)*.55; x=tone(x.astype(np.float32)*1.12); x=np.power(np.clip(x,0,1),1/2.2); x=x+(x-x*x)*(x-.5)*.55   # contrast
    g_=np.maximum(x[...,1]-np.maximum(x[...,0],x[...,2]),0); x[...,2]+=.52*g_; x[...,1]-=.06*g_; x[...,0]+=.05*g_   # the Vale is jade, not lawn
    l=x.mean(-1,keepdims=True); x=l+(x-l)*1.12; x+=np.array([.006,.0,-.004])*(l) + np.array([-.008,.004,.012])*(1-l)*.6
    yy,xx=np.mgrid[0:h,0:w]; r=np.hypot((xx/w-.5)*1.05,(yy/h-.5)*.85); x*= (1-.55*np.clip(r-.28,0,1)**1.4*1.6)[...,None]; g=np.random.default_rng(f).normal(size=(h,w,1)).astype(np.float32)*.011; return (np.clip(x+g*(1-l*.6),0,1)*255+.5).astype(np.uint8)
def main(d,o,only=None):
    import importlib; os.makedirs(o,exist_ok=True); PT=fx.Painter(); M={}
    import re as _r; S=eval(_r.search(r'^SKY=(.*)$',open(fx.W+'scene.py').read(),_r.M).group(1))
    try: S=eval(open(fx.W+'ciel.txt').read())
    except Exception: pass
    for p in glob.glob(d+'/s*_*.pkl'):
        m=pickle.load(open(p,'rb')); n=int(os.path.basename(p)[1:3]); 
        for f in m['cam']: M[n,f]=m
    sims={}
    for p in sorted(glob.glob(d+'/s*.exr')):

        n,f=int(os.path.basename(p)[1:3]),int(os.path.basename(p)[4:8]); q=o+'/s%02d_%04d.png'%(n,f)
        if os.path.exists(q) or (n,f) not in M: continue
        m=M[n,f]; img,z=read(p); h,w=z.shape; z=cv2.medianBlur(np.where(z>1e4,1e4,z).astype(np.float32),5); m4,fov,v,tw,dt=m['cam'][f]; F=w/2/math.tan(math.radians(fov)/2); cam=dict(M=m4,f=F,cx=w/2,cy=h/2,w=w,h=h,v=v); L=m['lights'][f]; dk=m['dark'][f]
        # planar depth from the ray length is not needed: Cycles gives the planar one
        sim=sims.setdefault(id(m['sim']),fx.Sim()); sim.A=m['sim']
        def light(X,t):
            c=np.tile(np.array([[1.0,1.02,1.08]])*(.35+.65*dk),(len(X),1))
            for P,E,col in L:
                if E>1: r2=((X-P)**2).sum(-1)+9; c+=np.minimum(E/ (4*math.pi*r2)*.055,6)[:,None]*np.array(col)
            return c
        def fog(X,dd): D=X-m4[:3,3]; D/=np.linalg.norm(D,axis=1,keepdims=True)+1e-6; return sky(D,S)*(.45+.55*dk),1-np.exp(-(np.maximum(dd,0)/S['haze'])**1.5)
        P=fx.sprites(sim,tw,cam,light,shut=dt,fog=fog); PT.draw(img,z,P); cv2.imwrite(q,grade(img,f=f)[...,::-1]); print(n,f,len(P),flush=True)
if __name__=='__main__': main(*sys.argv[1:3])
