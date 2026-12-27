"""python evenements.py <out.json> : when and where things strike, in the time of the film: [t, kind, distance, pan]."""
import sys,json,math,numpy as np
import plateau as P; sys.modules['plateau']=P
import bpy,scene as SC,plans
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); out=[]; MK={}; t0=0.; cuts=[]
for n in sorted(k for k in plans.PLANS if k<90):
    SC.FPS=60; SC.reset(); SC.sky_group(); plans.V.SK.clear(); plans.V.Z.Model.cache.clear(); plans.V.Z.Wyvern.cache.clear(); plans.V.MESH.clear(); S=P.Shot(n); plans.PLANS[n][1](S); G=S.G=P.Ground(S.L); F=np.arange(0,S.T,1/60.); TW=np.array([S.clock(t) for t in F]); cuts.append((n,round(t0,3),S.T))
    def ev(tw,kind,x,y,z):
        if tw<TW[0]-.05 or tw>TW[-1]: return
        t=float(np.interp(tw,TW,F)); m,fov=P.camera_at(S,t); d=(np.array([x,y,z])-m[:3,3])@m[:3,:3]; r=float(np.linalg.norm(d)); out.append([round(t0+t,3),kind,round(r,1),round(float(d[0]/(r+1e-6)),2)])
    for t,x,y,z in S.hits: ev(t,'choc',x,y,float(G(x,y))+z)
    for b in S.beings:
        if b.fate and b.fate[0]<S.Tw: X=b.xy(np.array([b.fate[0]-.01,b.fate[0]]))[1]; ev(b.fate[0],'projete_'+('val' if b.name in plans.VAL or 'gardien' in b.name else 'golem' if 'golem' in b.name or 'titan' in b.name else 'legion'),X[0],X[1],float(G(X[0],X[1]))+1)
    C_=[q for q in S.crowd.I if 'fly' in q]; C_=C_[::max(1,len(C_)//40)]
    for q in C_:
        t,p,a=q['fly']; nm=q['seg'][0][1].k.name; ev(t,'projete_'+('legion' if nm in('legionnaire_de_ligne','briseur_ecarlate','aiguilleur_de_sang','graveur_des_sceaux') else 'val'),p[0],p[1],2.)
    tr=getattr(S,'troops',None)
    if tr:
        w=tr.w; import guerre as GU; KT=dict(archer='tir_val',cavalier='arbalete',aiguilleur_de_sang='tir_leg',prismiste='tir_mage',graveur_des_sceaux='tir_sceau')
        for e in w.E:
            i=e[2]; nm=w.names[i]
            if e[1] in('vole','brule','tombe'): X=tr.at(i,[e[0]])[0]; ev(e[0],'projete_'+('golem' if GU.fam(nm) in('golem_de_selenite','titan_de_korvath') else 'val' if w.side[i]==0 else 'legion'),X[0],X[1],2.)
            elif e[1]=='tir' and GU.fam(nm) in KT: X=tr.at(i,[e[0]+e[4]])[0]; ev(e[0]+e[4],KT[GU.fam(nm)],X[0],X[1],2.)
    T=np.arange(-.7,S.Tw+.4,1/60.)
    if any(getattr(b,'keep',False) for b in S.beings) and n in(28,29):
        for b in S.beings:
            if getattr(b,'keep',False): Q,X=b.solve(T,G); b.Tw,b.Qw,b.Pw=T,Q,X
        for f in S.late: f(S)
        for t,_ in S.steps: ev(t,'pas',0,0,0)
    if n==37: [ev(t,'pas',0,0,0) for t,_ in S.steps]
    for k,w in getattr(S,'marks',{}).items(): MK[k]=round(t0+float(np.interp(w,TW,F)),3)
    t0+=S.T
json.dump(dict(cuts=cuts,ev=sorted(out),marks=MK),open(sys.argv[1],'w')); print(len(out),cuts)
