import sys; sys.path.insert(0,'/tmp/bat/w')
import numpy as np, math, plateau as P; sys.modules['plateau']=P
import bpy,scene as SC,plans,foule as FO
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); SC.reset((64,64),1); SC.sky_group()
for n in range(6,46):
    S=P.Shot(n); plans.PLANS[n][1](S); tr=getattr(S,'troops',None)
    if not tr: continue
    G=P.Ground(S.L); r={}
    for lot in range(3):
        ts=np.linspace(S.T*lot/3,S.T*(lot+1)/3,11); tm=np.linspace(0,S.T,13); cam=[P.camera_at(S,t) for t in tm]; tc=np.array([S.clock(t) for t in tm]); cf=[P.camera_at(S,t) for t in ts]; tf=np.array([S.clock(t) for t in ts])
        for i in range(tr.N):
            if 'molosse' not in tr.w.names[i] or i in getattr(tr,'absent',()): continue
            rad=5.1; p=tr.at(i,tc); z=G(p[:,0],p[:,1])+1; dist=min(float(np.linalg.norm(np.array([*a,b])-m[:3,3])) for a,b,(m,f) in zip(p,z,cam)); q=tr.at(i,tf); zf=G(q[:,0],q[:,1])+1; on=False
            for a,b,(m,fov) in zip(q,zf,cf):
                d=(np.array([*a,b])-m[:3,3])@m[:3,:3]; zz=-d[2]
                if np.linalg.norm(d)<rad+4 or (zz>0 and abs(d[0])<zz*math.tan(math.radians(fov/2))*1.05+rad and abs(d[1])<zz*math.tan(math.radians(fov/2))*.54+rad+1): on=True; break
            if on: k=('pres' if dist<tr.near else 'moyen' if dist<tr.mid else 'loin'); r.setdefault(lot,{}).setdefault(k,0); r[lot][k]+=1
    if r:
        O=np.array([0,0,float(G(np.array([0.]),np.array([0.]))[0])+1.4]); s=[]
        for t in np.linspace(0,S.T,7): m,fov=P.camera_at(S,t); d=(O-m[:3,3])@m[:3,:3]; z=-d[2]; k=960/math.tan(math.radians(fov/2)); s.append((int(960+d[0]/z*k),int(448-d[1]/z*k),int(k*2.2/z)) if z>0 else None)
        print(n,r,'centre a l ecran (x,y,taille)',s,flush=True)
