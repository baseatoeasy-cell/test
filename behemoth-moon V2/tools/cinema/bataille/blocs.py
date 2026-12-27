"""The battlefield: block world as numpy arrays, turned into one Blender mesh (atlas, burn time per face)."""
import numpy as np, os
from PIL import Image
A=os.environ.get('MOD_ASSETS','/tmp/bat/A')+'/'
T=A+'textures/block/'
rng=np.random.default_rng(7)

# ---------------------------------------------------------------- noise
def vnoise(x,y,seed=0):
    xi=np.floor(x).astype(np.int64); yi=np.floor(y).astype(np.int64); fx=x-xi; fy=y-yi
    fx=fx*fx*(3-2*fx); fy=fy*fy*(3-2*fy)
    def h(a,b):
        n=(a*374761393+b*668265263+seed*982451653)&0xffffffff
        n=((n^(n>>13))*1274126177)&0xffffffff
        return ((n^(n>>16))&0xffff)/65535.0
    return (h(xi,yi)*(1-fx)+h(xi+1,yi)*fx)*(1-fy)+(h(xi,yi+1)*(1-fx)+h(xi+1,yi+1)*fx)*fy
def fbm(x,y,seed=0,o=4):
    s=0;a=.5;t=0
    for i in range(o): s=s+a*vnoise(x*2**i,y*2**i,seed+i*17); t+=a; a*=.5
    return s/t
def sm(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)

# ---------------------------------------------------------------- blocks: name -> (top, side, bottom), glow
B={'grass':('selenian_grass_block_top','selenian_grass_block_side','selenian_soil'),'soil':('selenian_soil',)*3,'moss':('jade_moss',)*3,
 'stone':('lunar_stone',)*3,'cobble':('cobbled_lunar_stone',)*3,'jlog':('jade_log_top','jade_log','jade_log_top'),'jleaf':('jade_leaves',)*3,'jbloom':('jade_blossom_leaves',)*3,
 'ash':('scarlet_ash',)*3,'scorch':('scorched_rock',)*3,'magma':('scarlet_magma',)*3,'lava':('@lava',)*3,'clog':('charred_log_top','charred_log','charred_log_top'),
 'braise':('roche_de_braise',)*3,'spike':('scarlet_spike_top','scarlet_spike','scarlet_spike_top'),'deep':('deep_lunar_stone',)*3,'hot':('ecarlate_cendre_chaude',)*3,'crust':('ecarlate_scories_croute',)*3,
 'basalt':('legion/basalte',)*3}
PLANT=['selenian_grass','tall_selenian_grass_bottom','tall_selenian_grass_top','jade_fern','starpetal','moonbloom','night_orchid','lumen_frond','jade_vines','jade_vines_tip','ember_shrub','ember_bloom','scarlet_crystal']
CUT={'jleaf','jbloom'}
NAMES=[None]+list(B); ID={n:i for i,n in enumerate(NAMES)}
TILES=[];TI={}
def tile(n):
    if n not in TI: TI[n]=len(TILES); TILES.append(n)
    return TI[n]
for b in B.values():
    for t in b: tile(t)
for p in PLANT: tile(p)
# what a face becomes once burnt
tile('ecarlate_cendre_chaude'); tile('scorched_rock')
COLS=16
def load(n):
    if n=='@lava':
        y,x=np.mgrid[0:16,0:16]; v=fbm(x/5.,y/5.,3,3); v=(v-v.min())/(v.max()-v.min())
        c=np.stack([np.full_like(v,1.),.22+.42*v**1.5,.05+.25*v**3,np.ones_like(v)],-1); return (c*255).astype(np.uint8)
    im=Image.open(T+n+'.png').convert('RGBA'); w=im.size[0]; im=im.crop((0,0,w,w))
    if w!=16: im=im.resize((16,16),Image.BOX)
    return np.array(im)
def atlas(path):
    rows=(len(TILES)+COLS-1)//COLS; S=COLS; A=np.zeros((S*16,S*16,4),np.uint8); E=np.zeros((S*16,S*16,4),np.uint8)
    for i,n in enumerate(TILES):
        t=load(n); r,c=divmod(i,COLS); A[r*16:r*16+16,c*16:c*16+16]=t
        f=t[...,:3].astype(float)/255; e=np.zeros(16*16).reshape(16,16)
        if n=='@lava': e[:]=1
        elif n in ('scarlet_magma','scorched_rock','roche_de_braise','ecarlate_cendre_chaude','ecarlate_scories_croute','ember_bloom','ember_shrub'):
            e=np.clip((f[...,0]-f[...,2]-.33)*2.2,0,1)*(f[...,0]>.62)
        elif n in ('jade_vines_tip','lumen_frond','moonbloom'): e=np.clip((f.min(-1)-.45)*1.6,0,1)
        elif n=='scarlet_crystal': e=np.full((16,16),.35)
        g=np.zeros((16,16,4)); g[...,:3]=f*e[...,None]; g[...,3]=1; E[r*16:r*16+16,c*16:c*16+16]=(g*255).astype(np.uint8)
    Image.fromarray(A).save(path+'_a.png'); Image.fromarray(E).save(path+'_e.png')

# ---------------------------------------------------------------- the land
class Land:
    """x: from the Vale (-) to the Legion (+); y: along the border; z up. Index = world + O."""
    def __init__(s,X=(-130,140),Y=(-90,170),H=72,base=20):
        s.x0,s.x1=X; s.y0,s.y1=Y; s.H=H; s.base=base
        nx,ny=X[1]-X[0],Y[1]-Y[0]; s.V=np.zeros((nx,ny,H),np.uint8)
        x,y=np.meshgrid(np.arange(*X)+.5,np.arange(*Y)+.5,indexing='ij')
        front=9*(fbm(y/38.,y*0+3.3,5,3)-.5)*2
        s.w=np.clip((x-front)/34.+.5+ (fbm(x/9.,y/9.,11,3)-.5)*1.1,0,1)       # 0 Vale, 1 Legion
        flat=sm(26,75,np.abs(x))
        war=1-sm(36,52,np.abs(x-front)); flat=sm(40,85,np.abs(x)); h=(.95+1.7*flat)*(fbm(x/26.,y/26.,21,4)-.5)*2*(1-war)+.4+ flat*( 26*np.maximum(0,fbm(x/46.,y/46.,31,4)-.33) )
        red=26*np.maximum(0,fbm(x/40.,y/40.,41,4)-.4); red=np.floor(red/3.2)*3.2   # terraces of the Legion
        h=np.where(x>0,h*(1-flat)+flat*red*1.5,h)
        far=sm(70,150,y); h=h+far*14*np.maximum(0,fbm(x/30.,y/30.,51,3)-.35)*np.abs(x)/60
        s.h=np.floor(h).astype(int)
        n1=fbm(x/5.,y/5.,61,2); n2=fbm(x/3.,y/3.,62,2); n3=fbm(x/11.,y/11.,63,3)
        top=np.full(h.shape,ID['grass'])
        top[(s.w<.35)&(n1>.66)]=ID['moss']
        mid=(s.w>=.40)&(s.w<.62); top[mid]=np.where(n1[mid]>.52,ID['ash'],np.where(n2[mid]>.55,ID['soil'],ID['grass']))
        red=s.w>=.62; top[red]=np.where(n1[red]>.62,ID['scorch'],ID['ash'])
        top[red&(n3>.66)]=ID['magma']; top[red&(n3>.71)]=ID['lava']
        s.top=top; zz=np.arange(H)[None,None,:]; g=(s.h+base)[...,None]
        under=np.where(s.w[...,None]>.55,ID['basalt'],ID['soil']); deep=np.where(s.w[...,None]>.55,ID['scorch'],ID['stone'])
        s.V[:]=np.where(zz<g-3,deep,np.where(zz<g,under,0)); s.V[np.arange(nx)[:,None],np.arange(ny)[None,:],s.h+base]=top
        s.plants=[]      # x,y,z,tile
        s.burn=np.full(s.V.shape,1e6,np.float32)
        s.gone=np.zeros(s.V.shape,bool)  # taken out of the ground during the shot (drawn apart)
    def ix(s,x,y): return int(np.floor(x))-s.x0,int(np.floor(y))-s.y0
    def z(s,x,y):
        """Height a foot stands on."""
        i,j=s.ix(x,y); return s.h[np.clip(i,0,s.h.shape[0]-1),np.clip(j,0,s.h.shape[1]-1)]+1.0
    def put(s,x,y,z,n,soft=False):
        i,j=x-s.x0,y-s.y0; k=z+s.base
        if 0<=i<s.V.shape[0] and 0<=j<s.V.shape[1] and 0<=k<s.H and not(soft and s.V[i,j,k]): s.V[i,j,k]=ID[n]
    def jade(s,x,y,H,r=None):
        g=np.random.default_rng(abs(x*7919+y*104729)%2**31); z0=int(s.z(x,y)); w=2 if H>16 else 1
        for z in range(-2,H):
            for a in range(w):
                for b in range(w): s.put(x+a,y+b,z0+z,'jlog')
        if w==2:
            for a,b in ((-1,0),(2,1),(0,-1),(1,2)):
                for z in range(-2,g.integers(2,5)): s.put(x+a,y+b,z0+z,'jlog')
        def blob(cx,cy,cz,R,h):
            for i in range(-R,R+1):
                for j in range(-R,R+1):
                    d=np.hypot(i,j)/R
                    if d>1.02: continue
                    t=int(round(h*np.sqrt(max(0,1-d*d))-.3))
                    for k in range(0,t+1): s.put(cx+i,cy+j,cz+k,'jbloom' if g.random()<.12 else 'jleaf',True)
                    if d>.72 and g.random()<.42:
                        for k in range(1,g.integers(2,5+R)): s.put(cx+i,cy+j,cz-k,'jleaf',True)
        R=r or max(3,H//5); blob(x,y,z0+H-2,R,2); blob(x+1,y-1,z0+int(H*.72),R+1,1) if H>12 else None
        for q in range(1+H//6):
            a=g.random()*6.28; d=R*1.25+g.random()*3; zz=z0+int(H*(.40+.5*g.random())); n=int(d)
            for t in range(n): s.put(int(x+np.cos(a)*t),int(y+np.sin(a)*t),zz-1,'jlog')
            blob(int(x+np.cos(a)*d),int(y+np.sin(a)*d),zz,max(2,R-1-g.integers(0,2)),1)
    def dead(s,x,y,H):
        g=np.random.default_rng(abs(x*31+y*17)); z0=int(s.z(x,y))
        for z in range(-2,H): s.put(x,y,z0+z,'clog')
        for q in range(g.integers(2,5)):
            a,b=[(1,0),(-1,0),(0,1),(0,-1)][g.integers(4)]; z=z0+g.integers(H//2,H); n=g.integers(2,5)
            for t in range(1,n): s.put(x+a*t,y+b*t,z,'clog')
            for u in range(1,g.integers(2,4)): s.put(x+a*(n-1),y+b*(n-1),z+u,'clog')
    def spire(s,x,y,H,R):
        z0=int(s.z(x,y))
        for z in range(-3,H):
            r=R*(1-z/H)**.8
            for i in range(-R,R+1):
                for j in range(-R,R+1):
                    if np.hypot(i+.6*np.sin(z*.5),j)<=r: s.put(x+i,y+j,z0+z,'spike' if (i*3+j*5+z)%11==0 else 'scorch' if (i+j+z//3)%5 else 'braise')
    def dress(s,clear=lambda x,y:False,seed=5):
        g=np.random.default_rng(seed); nx,ny=s.h.shape; r=g.random((nx,ny)); r2=g.random((nx,ny))
        for i in range(nx):
            for j in range(ny):
                x,y=i+s.x0,j+s.y0
                if abs(x)>80 or y<-45 or y>120: continue
                z=s.h[i,j]+1; wn=9*(fbm(np.array([y/38.]),np.array([3.3]),5,3)[0]-.5)*2 if j%1==0 else 0; war=abs(x-wn)<34 and -60<y<130
                if war and r2[i,j]<.88: continue
                if s.V[i,j,z+s.base]: continue
                t=s.top[i,j]
                if t in (ID['grass'],ID['moss']):
                    if r[i,j]<.30: s.plants.append((x,y,z,'selenian_grass'))
                    elif r[i,j]<.37: s.plants+=[(x,y,z,'tall_selenian_grass_bottom'),(x,y,z+1,'tall_selenian_grass_top')]
                    elif r[i,j]<.40: s.plants.append((x,y,z,['jade_fern','starpetal','moonbloom','night_orchid','lumen_frond'][int(r2[i,j]*5)]))
                elif t in (ID['ash'],) and r[i,j]<.025: s.plants.append((x,y,z,['ember_shrub','ember_bloom','scarlet_crystal'][int(r2[i,j]*3)]))
    # ------------------------------------------------------------ mesh
    def mesh(s):
        """verts, uvs (n,4,2), burn, seed for every visible face."""
        V=np.where(s.gone,0,s.V); solid=(V>0); cut=np.isin(V,[ID[c] for c in CUT]); op=solid&~cut
        P=[];U=[];F=[];K=[];BR=[]
        D=[((0,0,1),0,[(0,0,1),(1,0,1),(1,1,1),(0,1,1)]),((0,0,-1),2,[(0,1,0),(1,1,0),(1,0,0),(0,0,0)]),
           ((1,0,0),1,[(1,0,0),(1,1,0),(1,1,1),(1,0,1)]),((-1,0,0),1,[(0,1,0),(0,0,0),(0,0,1),(0,1,1)]),
           ((0,1,0),1,[(1,1,0),(0,1,0),(0,1,1),(1,1,1)]),((0,-1,0),1,[(0,0,0),(1,0,0),(1,0,1),(0,0,1)])]
        tab=np.zeros((len(NAMES),3),int)
        for n,t in B.items(): tab[ID[n]]=[TI[q] for q in t]
        for (dx,dy,dz),f,q in D:
            nb=np.ones_like(op); 
            sl=lambda d,n:(slice(max(0,-d),n-max(0,d)),slice(max(0,d),n+min(0,d)))
            a,b,c=[sl(d,n) for d,n in zip((dx,dy,dz),V.shape)]
            nb[a[0],b[0],c[0]]=op[a[1],b[1],c[1]]
            if dz==1: nb[:,:,-1]=False
            vis=solid&~nb
            if f==1 or dz==-1: vis[[0,-1],:]=False; vis[:,[0,-1]]=False
            if dz==-1: vis&=np.arange(s.H)[None,None,:]>s.base-14
            i,j,k=np.nonzero(vis); base=np.stack([i+s.x0,j+s.y0,k-s.base],-1).astype(np.float32)
            P.append((base[:,None,:]+np.array(q,np.float32)[None]).reshape(-1,4,3)); t=tab[V[i,j,k],f]
            U.append(uv(t)); BR.append(s.burn[i,j,k]); K.append(cut[i,j,k].astype(np.float32))
        if s.plants:
            pp=np.array([(a,b,c,TI[t]) for a,b,c,t in s.plants],float); g=np.random.default_rng(1)
            pp[:,0]+=g.random(len(pp))*.3-.15; pp[:,1]+=g.random(len(pp))*.3-.15
            i=np.clip(np.floor(pp[:,0]).astype(int)-s.x0,0,V.shape[0]-1); j=np.clip(np.floor(pp[:,1]).astype(int)-s.y0,0,V.shape[1]-1); br=s.burn[i,j,s.h[i,j]+s.base]
            keep=~s.gone[i,j,s.h[i,j]+s.base]|True
            for q in ([(.1,.1,0),(.9,.9,0),(.9,.9,1),(.1,.1,1)],[(.1,.9,0),(.9,.1,0),(.9,.1,1),(.1,.9,1)]):
                P.append((pp[keep,None,:3]+np.array(q)[None]).astype(np.float32)); U.append(uv(pp[keep,3].astype(int))); BR.append(br[keep]); K.append(np.full(keep.sum(),2.,np.float32))
        return np.concatenate(P),np.concatenate(U),np.concatenate(BR),np.concatenate(K)
def uv(t):
    r,c=t//COLS,t%COLS; e=.02/16; n=COLS
    x0,x1=(c+e)/n,(c+1-e)/n; y0,y1=1-(r+1-e)/n,1-(r+e)/n
    return np.stack([np.stack([x0,y0],-1),np.stack([x1,y0],-1),np.stack([x1,y1],-1),np.stack([x0,y1],-1)],1).astype(np.float32)

def battlefield():
    L=Land()
    g=np.random.default_rng(12)
    spots=[(-30,34,26),(-46,8,22),(-22,62,30),(-55,48,27),(-38,86,28),(-70,20,24),(-66,75,26),(-18,100,22),(-50,-18,24),(-88,50,26),(-30,-32,18),(-90,100,28),(-52,118,30)]
    spots=[(x-(26 if x>-60 else 8),y,int(H*1.3)) for x,y,H in spots]
    for x,y,H in spots: L.jade(x,y,H)
    for k in range(26):
        x,y=int(-g.random()*66-44),int(g.random()*200-65)
        if min(np.hypot(x-a,y-b) for a,b,_ in spots)>11: L.jade(x,y,int(8+g.random()*8))
    for k in range(60):
        x,y=int(g.random()*76+42),int(g.random()*190-60); L.dead(x,y,int(6+g.random()*9))
    for x,y,H,R in ((62,60,30,6),(84,22,38,8),(48,104,34,7),(100,85,44,10),(70,-20,26,6),(40,140,40,9)): L.spire(x,y,H,R)
    L.dress(); return L
