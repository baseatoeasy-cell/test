"""The dragon of jade, remade for the film: long neck and tail, great wings that bend like sails, a flight cycle of its own."""
import bpy,numpy as np,math,anim as M
G2='doigt_%s_%s'
def remodel(m):
    B=m.arm.data.bones; names=[b.name for b in B]; idx={n:i for i,n in enumerate(names)}; par=[idx[b.parent.name] if b.parent else -1 for b in B]; piv=np.array([list(b.head_local) for b in B]); tail=np.array([list(b.tail_local) for b in B]); I=np.eye(3)
    def along(d,k): d=d/np.linalg.norm(d); return I+(k-1)*np.outer(d,d)
    K=[I*1. for _ in names]; nxt={'cou_1':'cou_2','cou_2':'cou_3','cou_3':'tete',**{'queue_%d'%i:'queue_%d'%(i+1) for i in range(1,10)}}
    for a,b in nxt.items(): K[idx[a]]=along(piv[idx[b]]-piv[idx[a]],1.5 if a[0]=='c' else 1.55)@(I*(.94 if a[0]=='c' else 1.))
    K[idx['queue_10']]=I*1.35; K[idx['corps']]=np.diag([.84,1.22,.93]); K[idx['poitrail']]=np.diag([.88,1.1,.96]); K[idx['tete']]=I*.95; K[idx['machoire']]=I*.95
    for n in names:
        if n.startswith(('aile','poignet','doigt')): K[idx[n]]=I*2.15
        if n.startswith(('avant','arriere')): K[idx[n]]=I*.92
    new=piv.copy(); done=[]
    while len(done)<len(names):
        for i in range(len(names)):
            if i in done or (par[i]>=0 and par[i] not in done): continue
            if par[i]>=0: p=par[i]; new[i]=new[p]+K[p]@(piv[i]-piv[p])
            done.append(i)
    me=m.mesh.data; vg=m.mesh.vertex_groups; gi=[idx.get(g.name,-1) for g in vg]; X=np.array([list(v.co) for v in me.vertices]); W=np.zeros((len(X),len(names)))
    for v in me.vertices:
        for g in v.groups:
            if gi[g.group]>=0: W[v.index,gi[g.group]]+=g.weight
    W/=np.maximum(W.sum(1,keepdims=True),1e-6); Y=np.zeros_like(X)
    for i in range(len(names)): Y+=W[:,i:i+1]*(new[i]+(X-piv[i])@K[i].T)
    me.vertices.foreach_set('co',Y.astype(np.float32).ravel())
    # new bones: the ends of the fingers
    bpy.context.view_layer.objects.active=m.arm; m.arm.hide_set(False); bpy.ops.object.mode_set(mode='EDIT'); eb=m.arm.data.edit_bones; rest={n:(eb[n].matrix.copy()) for n in names}
    for n in names: q=rest[n].copy(); q.translation=new[idx[n]]; eb[n].matrix=q
    ends={}
    for D in 'GD':
        w=idx['poignet_'+D]; o=W.argmax(1)
        for f in('ext','med','int'):
            i=idx['doigt_%s_%s'%(f,D)]; v=Y[o==i]; far=v[np.linalg.norm(v-new[i],axis=1)>np.quantile(np.linalg.norm(v-new[i],axis=1),.85)].mean(0); n='doigt2_%s_%s'%(f,D); b=eb.new(n); b.parent=eb['doigt_%s_%s'%(f,D)]; q=rest['doigt_%s_%s'%(f,D)].copy(); b.head=(0,0,0); b.tail=(0,0,.3); q.translation=new[i]+(far-new[i])*.55; b.matrix=q; b.length=.3; b.use_deform=True; ends[f,D]=(new[i],far)
    bpy.ops.object.mode_set(mode='OBJECT')
    # the sails follow the fingers softly
    for D in 'GD':
        w=idx['poignet_'+D]; ids=[idx['doigt_%s_%s'%(f,D)] for f in('ext','med','int')]; o=W.argmax(1); s=np.isin(o,[w]+ids); V=Y[s]; c=new[w]; dirs=np.array([ends[f,D][1]-c for f in('ext','med','int')]); R=np.linalg.norm(dirs,axis=1); u=dirs/R[:,None]; r=np.linalg.norm(V-c,axis=1); e=(V-c)/(r[:,None]+1e-6); an=np.arccos(np.clip(e@u.T,-1,1)); fw=np.exp(-(an/.20)**2)+1e-9; fw/=fw.sum(1,keepdims=True); t=r/(fw@R); a=M.sm(.10,.42,t); b=M.sm(.45,.92,t); vi=np.nonzero(s)[0]
        for g in vg: g.remove(vi.tolist())
        gw=vg.get('poignet_'+D); gf=[vg.get('doigt_%s_%s'%(f,D)) for f in('ext','med','int')]; gt=[vg.new(name='doigt2_%s_%s'%(f,D)) for f in('ext','med','int')]
        for q,v in enumerate(vi):
            v=[int(v)]; gw.add(v,float(1-a[q]),'REPLACE')
            for k in range(3):
                x=float(a[q]*fw[q,k])
                if x>1e-3: gf[k].add(v,x*float(1-b[q]),'REPLACE'); gt[k].add(v,x*float(b[q]),'REPLACE')
    # the crystal columns belong to a spell: out
    cg=[g.index for g in vg if g.name.startswith('colonne')]; bad={v.index for v in me.vertices if v.groups and max(v.groups,key=lambda q:q.weight).group in cg}
    import bmesh; bm=bmesh.new(); bm.from_mesh(me); bm.verts.ensure_lookup_table(); bmesh.ops.delete(bm,geom=[bm.verts[i] for i in bad],context='VERTS'); bm.to_mesh(me); bm.free()
    old=m.bones; m.bones=[b.name for b in m.arm.data.bones]; 
    for c,d in m.clips.items():
        z=np.zeros((len(d),len(m.bones),10),np.float32); z[:,:,3]=1; z[:,:,7:]=1
        for j,n in enumerate(m.bones):
            if n in old: z[:,j]=d[:,old.index(n)]
        m.clips[c]=z
    for pb in m.arm.pose.bones: pb.rotation_mode='QUATERNION'
    return m
def cycles(s):
    """A wing beat drawn by hand: a strong stroke down, the wrist folds on the way up, the fingers and their ends arrive late."""
    base=[x.mean(0) for x in s.loop('plane')]; base[0]=s.at('plane',np.array([.0]))[0][0]; F=69; th=np.arange(F+1)/F*2*math.pi
    def clip(name,A,off,fold,lag,wave,legs):
        n=len(th); lq=np.repeat(base[0][None],n,0); lp=np.repeat(base[1][None],n,0); Q,P=s.world(lq,lp); fwd=np.array([0,-1.,0]); up=np.array([0,0,1.])
        w=th-.28*np.sin(th)*1.   # quicker going down
        T=lambda b,ax,d: M.turn(s,Q,P,b,ax,d)
        for D,sg in (('G',1.),('D',-1.)):
            c=lambda ph:np.cos(w-ph); up_=np.maximum(0,-np.sin(w-.15))**1.3*0+M.sm(-.2,1.,np.sin(-(w))) # 1 while it rises
            ax=np.array([0,1.,0])*-sg   # raises that wing
            T('aile_'+D,ax,off+A*c(0)); T('aile_'+D,up*sg,-10*up_*fold); T('poignet_'+D,ax,A*.50*c(lag)-26*fold*up_); T('poignet_'+D,up*sg,30*fold*up_)
            for k,(f,g) in enumerate((('ext',1.),('med',.9),('int',.75))): T('doigt_%s_%s'%(f,D),ax,A*.34*g*c(lag*1.9)-8*fold*up_); T('doigt2_%s_%s'%(f,D),ax,A*.42*g*c(lag*2.8)); T('doigt_%s_%s'%(f,D),up*sg,(k*5.)*fold*up_)
        side=np.array([1.,0,0])
        for i in range(1,11): T('queue_%d'%i,side,wave*(.35+.12*i)*np.cos(w-.6-i*.42)+1.2); T('queue_%d'%i,up,wave*.25*np.sin(th-i*.4))
        for i,b in enumerate(('cou_1','cou_2','cou_3')): T(b,side,wave*.8*np.cos(w+.5-i*.3)+(-6 if i<2 else 0))
        T('tete',side,-wave*1.7*np.cos(w+.2)+10)
        for D in 'GD':
            ph=.5 if D=='G' else 0
            T('avant_%s_haut'%D,side,legs*48+3*np.cos(w-ph)); T('avant_%s_bas'%D,side,-legs*62); T('avant_%s_pied'%D,side,legs*42+5*np.cos(w-.7-ph)); T('arriere_%s_haut'%D,side,legs*58+4*np.cos(w-.4-ph)); T('arriere_%s_bas'%D,side,legs*14); T('arriere_%s_pied'%D,side,legs*52+5*np.cos(w-1.-ph))
        s.add(name,Q,P,np.ones((n,len(s.names),3))); s.cyc.pop(name,None); s.cyc[name]=s.clips[name]
    clip('vol',38.,10.,1.,.85,4.,.22); clip('plane',4.,14.,0.,.8,2.2,.22)
    # 69 samples = 1.15 s
