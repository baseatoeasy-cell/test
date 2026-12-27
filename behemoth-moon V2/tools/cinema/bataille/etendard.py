"""Standards of the mod over the units: cloth that lives in the wind, on a pole that stands or runs with its bearer."""
import math,os,numpy as np
import scene as SC0
T=os.environ.get('MOD_ASSETS','/tmp/bat/A')+'/textures/block/'
KIND={'ilun':('val/fanion_ilun_haut','val/fanion_ilun_bas'),'jardin':('val/fanion_jardin_haut','val/fanion_jardin_bas'),'chef':('legion/chef0','legion/chef1'),'korvath':('legion/korvath0','legion/korvath1'),'ysmera':('legion/ysmera0','legion/ysmera1')}
MATS={}
def cloth(SC,tex):
    import bpy
    if tex in MATS:
        try: MATS[tex].name; return MATS[tex]
        except ReferenceError: pass
    m=bpy.data.materials.new(tex); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); n=SC.N(t); uv=n('ShaderNodeUVMap',uv_map='uv'); a=n('ShaderNodeTexImage',{0:uv.outputs[0]},interpolation='Closest',image=SC.img(T+tex+'.png')); b=n('ShaderNodeBsdfPrincipled',{'Base Color':a.outputs[0],'Roughness':.8,'Specular IOR Level':.2}); l=n('ShaderNodeBsdfTranslucent',{0:a.outputs[0]}); s=n('ShaderNodeMixShader',{0:.45,1:b.outputs[0],2:l.outputs[0]}); tr=n('ShaderNodeBsdfTransparent'); c=n('ShaderNodeMixShader',{0:n.m('GREATER_THAN',a.outputs[1],.4),1:tr.outputs[0],2:SC.fogged(n,s.outputs[0])}); o=n('ShaderNodeOutputMaterial'); t.links.new(c.outputs[0],o.inputs[0]); MATS[tex]=m; return m
def wood(SC,legion):
    import bpy
    k='mat%d'%legion
    if k in MATS:
        try: MATS[k].name; return MATS[k]
        except ReferenceError: pass
    m=bpy.data.materials.new(k); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); n=SC.N(t); b=n('ShaderNodeBsdfPrincipled',{'Base Color':(.035,.02,.02,1) if legion else (.42,.27,.10,1),'Roughness':.6}); o=n('ShaderNodeOutputMaterial'); t.links.new(SC.fogged(n,b.outputs[0]),o.inputs[0]); MATS[k]=m; return m
def plant(S,kind,x,y,yaw,h=5.2,w=1.5,path=None,tilt=0.,seed=0,wind=1.):
    """yaw: where its face looks (0 = -y). path(T)->(n,2)."""
    S.__dict__.setdefault('flags',[]).append((kind,x,y,yaw,h,w,path,tilt,seed,wind))
    if len(S.flags)==1: S.fx.append(lambda SC,fr,TW:raise_(S,SC,fr,TW))
NU,NV=5,14
def raise_(S,SC,fr,TW):
    import bpy,magie as X,anim as M
    G=S.G; F={f:t for f,t in zip(fr,TW)}; items=[]
    CP=np.array([S.cam(t) for t in np.linspace(0,S.T,9)],float)[:,:2]
    for kind,x,y,yaw,h,w,path,tilt,seed,wind in S.flags:
        if not path and np.hypot(CP[:,0]-x,CP[:,1]-y).min()<S.__dict__.get('flagfree',11.): continue
        L=w*2.; tx=KIND[kind]; mats=[cloth(SC,q) for q in tx]; Q=[];U=[]
        for part in (0,1):
            for j in range(NV//2):
                for i in range(NU): a,b,c,d=i/NU,(i+1)/NU,1-j/(NV//2),1-(j+1)/(NV//2); U.append([(a,d),(b,d),(b,c),(a,c)])
        o=SC.quads('drap',np.zeros((NU*NV,4,3),np.float32),np.array(U,np.float32),mats[0]); o.data.materials.append(mats[1]); o.data.polygons.foreach_set('material_index',np.repeat([0,1],NU*NV//2).astype(np.int32)); p=SC.quads('hampe',np.array(X.box(-.05,.05,-.05,.05,0,h+.35)+X.box(-w*.58,w*.58,-.045,.045,h-.05,h+.05)+X.box(-.10,.10,-.10,.10,h+.35,h+.62),np.float32),np.zeros((18,4,2),np.float32),wood(SC,kind in('chef','korvath','ysmera')))
        for q in (o,p):
            q.rotation_euler=(math.radians(tilt),0,math.radians(yaw))
            if path: P=np.asarray(path(TW)); X.keys(q,'location',fr,np.stack([P[:,0],P[:,1],M.gauss(G(P[:,0],P[:,1]),3.) if len(TW)>3 else G(P[:,0],P[:,1])],1))
            else: q.location=(x,y,float(S.L.z(x,y)))
        items.append((o,h,w,L,seed*1.7,wind))
    u=np.linspace(-.5,.5,NU+1); v=np.linspace(0,1,NV+1)
    def tick(f):
        t=F[f]
        for o,h,w,L,ph,wd in items:
            UU,VV=np.meshgrid(u,v); sw=VV**1.3; a=t*3.1+ph; Y=-.09-wd*L*(.16*sw+.13*sw*np.sin(a-VV*5.2+UU*1.3)+.05*sw*np.sin(a*2.3-VV*9+UU*3)); Xx=UU*w*(1-.05*VV)+wd*.10*L*sw*np.sin(a*.7-VV*2.5); Z=h-.06-np.sqrt(np.maximum((VV*L)**2-Y**2*.6,0)); P=np.stack([Xx,Y,Z],-1); Q=np.stack([P[1:,:-1],P[1:,1:],P[:-1,1:],P[:-1,:-1]],2).reshape(-1,3); o.data.vertices.foreach_set('co',Q.astype(np.float32).ravel()); o.data.update()
    S.tick.append(tick)
