"""Creatures of the mod in Blender: GLB soldiers (clips sampled, blended, re-timed by us) and the two wyverns (Gecko geometry)."""
import bpy,json,math,numpy as np
from mathutils import Matrix,Vector,Quaternion,Euler
import scene as S
import os
A=os.environ.get('MOD_ASSETS','/tmp/bat/A')+'/'
GF=24.0  # the importer's frame rate is the scene's; clips are kept in seconds
def smooth(x): x=np.clip(x,0,1); return x*x*(3-2*x)
# ------------------------------------------------------------------ GLB
class Model:
    cache={}
    def __init__(s,name):
        s.name=name; fps=bpy.context.scene.render.fps
        b=set(bpy.data.objects); ba=set(bpy.data.actions)
        bpy.ops.import_scene.gltf(filepath=A+'creatures/'+name+'.glb')
        new=[o for o in bpy.data.objects if o not in b]; s.arm=[o for o in new if o.type=='ARMATURE'][0]
        for o in [o for o in new if o.name.startswith('Icosphere')]: bpy.data.objects.remove(o); new.remove(o)
        s.arm.animation_data_clear()
        for pb in s.arm.pose.bones: pb.rotation_mode='QUATERNION'; pb.matrix_basis=Matrix(); pb.custom_shape=None
        bpy.context.view_layer.update()
        ms=[o for o in new if o.type=='MESH']
        # one mesh: pieces parented to bones get their weight
        for o in ms:
            if o.parent_type=='BONE' or not any(m.type=='ARMATURE' for m in o.modifiers):
                bone=o.parent_bone; mw=s.arm.matrix_world.inverted()@o.matrix_world; o.data=o.data.copy(); o.data.transform(mw); o.parent=s.arm; o.parent_type='OBJECT'; o.matrix_basis=Matrix(); o.matrix_parent_inverse=Matrix()
                o.vertex_groups.clear(); g=o.vertex_groups.new(name=bone or s.arm.data.bones[0].name); g.add(range(len(o.data.vertices)),1.,'REPLACE')
        bpy.ops.object.select_all(action='DESELECT')
        for o in ms: o.select_set(True)
        bpy.context.view_layer.objects.active=ms[0]
        if len(ms)>1: bpy.ops.object.join()
        s.mesh=ms[0]
        if s.mesh.data.shape_keys: s.mesh.shape_key_clear()      # with shape keys the points that we set are ignored: the hounds stayed in a heap at the middle of the land
        if not any(m.type=='ARMATURE' for m in s.mesh.modifiers): s.mesh.modifiers.new('a','ARMATURE').object=s.arm
        for m in s.mesh.data.materials: tune(m)
        s.bones=[b.name for b in s.arm.data.bones]; s.clips={}
        for a in [a for a in bpy.data.actions if a not in ba]:
            n=a.name.rsplit('.',1)[0] if a.name.rsplit('.',1)[-1].isdigit() else a.name
            s.clips[n]=s.sample(a,fps)
        s.arm.hide_render=s.mesh.hide_render=True; s.h=max((s.mesh.matrix_world@v.co).z for v in s.mesh.data.vertices)
    def sample(s,a,fps):
        bag=a.layers[0].strips[0].channelbags[0]; f0,f1=a.frame_range; n=max(2,int(round((f1-f0)/fps*60))+1); fr=np.linspace(f0,f1,n)
        d=np.zeros((n,len(s.bones),10),np.float32); d[:,:,3]=1; d[:,:,7:]=1; idx={b:i for i,b in enumerate(s.bones)}; off={'location':0,'rotation_quaternion':3,'scale':7}
        qk={}
        for fc in bag.fcurves:
            if not fc.data_path.startswith('pose.bones'): continue
            b=fc.data_path.split('"')[1]; p=fc.data_path.rsplit('.',1)[1]
            if b not in idx or p not in off: continue
            k=len(fc.keyframe_points); co=np.empty(k*2,np.float32); fc.keyframe_points.foreach_get('co',co)
            if p=='rotation_quaternion': qk.setdefault(b,{})[fc.array_index]=(co[0::2].copy(),co[1::2].copy()); continue
            d[:,idx[b],off[p]+fc.array_index]=np.interp(fr,co[0::2],co[1::2])
        for b,c in qk.items():      # the same sign from key to key, then between the keys
            t=np.unique(np.concatenate([v[0] for v in c.values()])); K=np.stack([np.interp(t,*c[i]) if i in c else np.full(len(t),float(i==0)) for i in range(4)],1)
            for i in range(1,len(K)):
                if (K[i]*K[i-1]).sum()<0: K[i]*=-1
            for i in range(4): d[:,idx[b],3+i]=np.interp(fr,t,K[:,i])
        q=d[:,:,3:7]; 
        for i in range(1,n): q[i]*=np.where((q[i]*q[i-1]).sum(-1,keepdims=True)<0,-1,1)
        q/=np.linalg.norm(q,axis=-1,keepdims=True)+1e-9; return d
def get(name):
    if name not in Model.cache:
        Model.cache[name]=Model(name)
        if name=='dragon_de_jade': import jade; jade.remodel(Model.cache[name])
    return Model.cache[name]
def tune(m):
    if not m or not m.use_nodes or m.get('ok'): return
    m['ok']=1; t=m.node_tree
    for n in t.nodes:
        if n.type=='TEX_IMAGE': n.interpolation='Closest'
        if n.type=='BSDF_PRINCIPLED':
            for k,v in (('Specular IOR Level',.35),): n.inputs[k].default_value=v
            r=n.inputs['Roughness']
            if not r.is_linked: r.default_value=max(.55,r.default_value)
            e=n.inputs['Emission Strength']
            if not e.is_linked: e.default_value*=3.
    out=[n for n in t.nodes if n.type=='OUTPUT_MATERIAL'][0]; l=out.inputs[0].links
    if l: src=l[0].from_socket; h=S.N(t); t.links.new(S.fogged(h,src),out.inputs[0])
    m.cycles.emission_sampling='NONE'
def qmul(a,b):
    w1,x1,y1,z1=np.moveaxis(a,-1,0); w2,x2,y2,z2=np.moveaxis(b,-1,0)
    return np.stack([w1*w2-x1*x2-y1*y2-z1*z2,w1*x2+x1*w2+y1*z2-z1*y2,w1*y2-x1*z2+y1*w2+z1*x2,w1*z2+x1*y2-y1*x2+z1*w2],-1)
class Actor:
    """parts: [(t0, clip, start, speed, loop)] blended over `fade` s; add: {bone: f(t)->(rx,ry,rz) degrees, model axes}; way: f(t)->(x,y,z,yaw,pitch,roll)."""
    def __init__(s,name,scale=1.):
        s.m=get(name); s.arm=s.m.arm.copy(); s.mesh=s.m.mesh.copy(); s.mesh.parent=s.arm
        for md in s.mesh.modifiers:
            if md.type=='ARMATURE': md.object=s.arm
        for o in (s.arm,s.mesh): bpy.context.collection.objects.link(o); o.hide_render=False
        s.arm.hide_render=True; s.parts=[]; s.add={}; s.scale=scale; s.fade=.18; s.base=s.arm.matrix_world.to_quaternion().copy()
    def play(s,t,clip,start=0.,speed=1.,loop=False,fade=None): s.parts.append((t,clip,start,speed,loop,s.fade if fade is None else fade)); return s
    def pose(s,t):
        d=None
        for t0,c,st,sp,lp,fd in s.parts:
            if d is not None and t<t0: break
            a=s.m.clips[c]; L=(len(a)-1)/60.; u=st+(t-t0)*sp; u=u%L if lp else min(max(u,0),L); k=u*60; i=min(int(k),len(a)-2); f=k-i; x=a[i]*(1-f)+a[i+1]*f
            if d is None or fd<=0: d=x
            else:
                w=float(smooth((t-t0)/fd)); q=x[:,3:7]*np.where((x[:,3:7]*d[:,3:7]).sum(-1,keepdims=True)<0,-1,1); d=d*(1-w)+x*w; d[:,3:7]=(d[:,3:7]-x[:,3:7]*w)+q*w
        d=d.copy(); d[:,3:7]/=np.linalg.norm(d[:,3:7],axis=-1,keepdims=True); return d
    def bake(s,way,f0,f1,pre=2):
        """Keys every frame from f0 to f1."""
        fr=np.arange(f0-pre,f1+pre+1); T=fr/S.FPS; D=np.stack([s.pose(t) for t in T]); names=s.m.bones
        for b,fn in s.add.items():
            i=names.index(b); R=s.m.arm.data.bones[b].matrix_local.to_quaternion()
            for k,t in enumerate(T):
                e=fn(t)
                if not any(e): continue
                q=R.inverted()@Euler([math.radians(v) for v in e]).to_quaternion()@R; D[k,i,3:7]=qmul(np.array(q)[None],D[k,i,3:7][None])[0]
        for i in range(1,len(D)): D[i,:,3:7]*=np.where((D[i,:,3:7]*D[i-1,:,3:7]).sum(-1,keepdims=True)<0,-1,1)
        ac=bpy.data.actions.new('a'); sl=ac.slots.new('OBJECT','a'); bag=ac.layers.new('l').strips.new(type='KEYFRAME').channelbag(sl,ensure=True)
        co=np.empty(len(fr)*2,np.float32); co[0::2]=fr
        def curve(path,i,v):
            fc=bag.fcurves.new(path,index=i); fc.keyframe_points.add(len(fr)); co[1::2]=v; fc.keyframe_points.foreach_set('co',co); fc.keyframe_points.foreach_set('interpolation',np.ones(len(fr),np.int32)); fc.update()
        for j,b in enumerate(names):
            for p,o,n in (('location',0,3),('rotation_quaternion',3,4),('scale',7,3)):
                X=D[:,j,o:o+n]
                if np.ptp(X,axis=0).max()<1e-5 and np.allclose(X[0],[1,0,0,0] if n==4 else (0 if o==0 else 1),atol=1e-4): continue
                for i in range(n): curve('pose.bones["%s"].%s'%(b,p),i,X[:,i])
        s.arm.rotation_mode='QUATERNION'; W=np.array([way(t) for t in T]); Q=[]
        for w in W:
            y,p,r=[math.radians(v) for v in w[3:6]]; q=Quaternion((0,0,1),y)@Quaternion((1,0,0),p)@Quaternion((0,1,0),r)
            if Q and Q[-1].dot(q)<0: q=-q
            Q.append(q)
        for i in range(3): curve('location',i,W[:,i])
        for i in range(4): curve('rotation_quaternion',i,[ (q@s.base)[i] for q in Q])
        s.arm.scale=[s.scale]*3; ad=s.arm.animation_data_create(); ad.action=ac; ad.action_slot=sl; return s
# ------------------------------------------------------------------ the wyverns
def gecko_material(n):
    m=bpy.data.materials.new(n); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); h=S.N(t); uv=h('ShaderNodeUVMap',uv_map='uv')
    a=h('ShaderNodeTexImage',{0:uv.outputs[0]},interpolation='Closest',image=S.img(A+'textures/entity/%s.png'%n)); g=h('ShaderNodeTexImage',{0:uv.outputs[0]},interpolation='Closest',image=S.img(A+'textures/entity/%s_glowmask.png'%n))
    em=h('ShaderNodeVectorMath',{0:g.outputs[0],'Scale':h.m('MULTIPLY',g.outputs[1],5.)},operation='SCALE').outputs[0]
    b=h('ShaderNodeBsdfPrincipled',{'Base Color':a.outputs[0],'Roughness':.6,'Specular IOR Level':.45,'Emission Color':em,'Emission Strength':1.})
    tl=h('ShaderNodeBsdfTranslucent',{0:a.outputs[0]}); mem=h('ShaderNodeAttribute',attribute_name='mince').outputs[2]; mx=h('ShaderNodeMixShader',{0:h.m('MULTIPLY',mem,.45),1:b.outputs[0],2:tl.outputs[0]})
    tr=h('ShaderNodeBsdfTransparent'); s=h('ShaderNodeMixShader',{0:h.m('GREATER_THAN',a.outputs[1],.1),1:tr.outputs[0],2:S.fogged(h,mx.outputs[0])}); o=h('ShaderNodeOutputMaterial'); t.links.new(s.outputs[0],o.inputs[0]); m.cycles.emission_sampling='NONE'; return m
C=np.array([[1,0,0],[0,0,-1],[0,1,0]],float)  # block-bench (Y up, -Z ahead) -> Blender (Z up, +Y ahead)
def rot(rx,ry,rz):
    rx,ry,rz=[math.radians(v) for v in (rx,ry,rz)]; c,s=math.cos,math.sin
    X=np.array([[1,0,0],[0,c(rx),-s(rx)],[0,s(rx),c(rx)]]);Y=np.array([[c(ry),0,s(ry)],[0,1,0],[-s(ry),0,c(ry)]]);Z=np.array([[c(rz),-s(rz),0],[s(rz),c(rz),0],[0,0,1]]); return Z@Y@X
class Wyvern:
    cache={}
    def __init__(s,name,scale=1.):
        s.name=name; s.scale=scale
        if name not in Wyvern.cache:
            g=json.load(open(A+'geo/%s.geo.json'%name))['minecraft:geometry'][0]; an=json.load(open(A+'animations/%s.animation.json'%name))['animations']
            Wyvern.cache[name]=(g,{k.split('.')[-1]:v for k,v in an.items()},gecko_material(name),{})
        s.geo,s.an,mat,meshes=Wyvern.cache[name]; tw,th=s.geo['description']['texture_width'],s.geo['description']['texture_height']
        s.bones=[b['name'] for b in s.geo['bones']]; s.par=[s.bones.index(b['parent']) if b.get('parent') else -1 for b in s.geo['bones']]
        s.piv=np.array([(-b['pivot'][0],b['pivot'][1],b['pivot'][2]) for b in s.geo['bones']],float)/16; s.ob=[]
        for i,b in enumerate(s.geo['bones']):
            if not b.get('cubes'): s.ob.append(None); continue
            if i not in meshes: meshes[i]=s.build(b,s.piv[i],tw,th,mat).data
            o=bpy.data.objects.new(b['name'],meshes[i]); bpy.context.collection.objects.link(o); s.ob.append(o); o.rotation_mode='QUATERNION'
        s.parts=[]; s.add={}; s.fade=.35
    def build(s,b,pv,tw,th,mat):
        P=[];U=[];TH=[]
        for c in b['cubes']:
            o=np.array(c['origin'],float); z=np.array(c['size'],float); i=c.get('inflate',0); o-=i; z=z+2*i; x0,x1=-(o[0]+z[0]),-o[0]; y0,y1=o[1],o[1]+z[1]; z0,z1=o[2],o[2]+z[2]
            R=rot(-c['rotation'][0],-c['rotation'][1],c['rotation'][2]) if 'rotation' in c else np.eye(3); p=np.array([-c['pivot'][0],c['pivot'][1],c['pivot'][2]],float) if 'pivot' in c else np.zeros(3)
            fs={'north':[(x1,y0,z0),(x0,y0,z0),(x0,y1,z0),(x1,y1,z0)],'south':[(x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)],'east':[(x1,y0,z1),(x1,y0,z0),(x1,y1,z0),(x1,y1,z1)],'west':[(x0,y0,z0),(x0,y0,z1),(x0,y1,z1),(x0,y1,z0)],'up':[(x0,y1,z1),(x1,y1,z1),(x1,y1,z0),(x0,y1,z0)],'down':[(x0,y0,z0),(x1,y0,z0),(x1,y0,z1),(x0,y0,z1)]}
            thin=min(z)<1.7 and sorted(z)[1]>9
            for f,q in fs.items():
                if f not in c['uv']: continue
                u=c['uv'][f]; a0,b0=u['uv']; a1,b1=a0+u['uv_size'][0],b0+u['uv_size'][1]; v=(np.array(q)-p)@R.T+p; P.append((v/16-pv)@C.T); U.append([(a0/tw,1-b1/th),(a1/tw,1-b1/th),(a1/tw,1-b0/th),(a0/tw,1-b0/th)]); TH.append(float(thin))
        o=S.quads(s.name+b['name'],np.array(P),np.array(U),mat,mince=np.array(TH)); bpy.data.objects.remove(o); 
        class R_: pass
        r=R_(); r.data=[m for m in bpy.data.meshes if m.name.startswith(s.name+b['name'])][-1]; return r
    def play(s,t,clip,start=0.,speed=1.,loop=False,fade=None): s.parts.append((t,clip,start,speed,loop,s.fade if fade is None else fade)); return s
    def clip(s,c,u,lp):
        a=s.an[c]; L=a['animation_length']; u=u%L if lp else min(max(u,0),L); D=np.zeros((len(s.bones),9)); D[:,6:]=1
        for b,ch in a['bones'].items():
            i=s.bones.index(b)
            for k,o in (('rotation',0),('position',3),('scale',6)):
                if k not in ch: continue
                v=ch[k]
                if isinstance(v,list): D[i,o:o+3]=v; continue
                ts=v.get('_t')
                if ts is None: 
                    kk=sorted((float(q),w) for q,w in v.items() if q!='_t'); v['_t']=ts=np.array([q for q,_ in kk]); v['_v']=np.array([w for _,w in kk],float)
                X=v['_v']; j=int(np.clip(np.searchsorted(ts,u)-1,0,max(0,len(ts)-2)))
                if len(ts)==1: D[i,o:o+3]=X[0]; continue
                f=np.clip((u-ts[j])/(ts[j+1]-ts[j]),0,1); p0=X[j-1] if j>0 else X[j]; p3=X[j+2] if j+2<len(ts) else X[j+1]; p1,p2=X[j],X[j+1]
                D[i,o:o+3]=.5*(2*p1+(p2-p0)*f+(2*p0-5*p1+4*p2-p3)*f*f+(3*p1-p0-3*p2+p3)*f**3)
        return D
    def pose(s,t):
        d=None
        for t0,c,st,sp,lp,fd in s.parts:
            if d is not None and t<t0: break
            x=s.clip(c,st+(t-t0)*sp,lp)
            if d is None: d=x
            else: w=float(smooth((t-t0)/max(fd,1e-3))); d=d*(1-w)+x*w
        return d
    def world(s,t,way):
        """Matrix of every bone in the world at that time."""
        D=s.pose(t); 
        for b,fn in s.add.items(): D[s.bones.index(b),:3]+=fn(t)
        x,y,z,yaw,pitch,roll=way(t); q=Quaternion((0,0,1),math.radians(yaw))@Quaternion((1,0,0),math.radians(pitch))@Quaternion((0,1,0),math.radians(roll))
        G=np.eye(4); G[:3,:3]=np.array(q.to_matrix())*s.scale; G[:3,3]=(x,y,z); piv0=C@s.piv[0]; M=[]
        for i in range(len(s.bones)):
            R=C@rot(-D[i,0],-D[i,1],D[i,2])@C.T; m=np.eye(4); m[:3,:3]=R*D[i,6:9][None][:, [0,2,1]]; off=C@(np.array([-D[i,3],D[i,4],D[i,5]])/16)
            if s.par[i]<0: m[:3,3]=off; M.append(G@m)      # the body's pivot is the creature's origin (easier to fly)
            else: m[:3,3]=C@(s.piv[i]-s.piv[s.par[i]])+off; M.append(M[s.par[i]]@m)
        return M
    def bake(s,way,f0,f1,pre=2):
        fr=np.arange(f0-pre,f1+pre+1); s.way=way; MM=[s.world(f/S.FPS,way) for f in fr]; co=np.empty(len(fr)*2,np.float32); co[0::2]=fr
        for i,o in enumerate(s.ob):
            if o is None: continue
            L=[];Q=[];Z=[]
            for M in MM:
                l,q,z=Matrix(M[i]).decompose()
                if Q and Q[-1].dot(q)<0: q=-q
                L.append(l);Q.append(q);Z.append(z)
            ac=bpy.data.actions.new('w'); sl=ac.slots.new('OBJECT','w'); bag=ac.layers.new('l').strips.new(type='KEYFRAME').channelbag(sl,ensure=True)
            for p,X in (('location',L),('rotation_quaternion',Q),('scale',Z)):
                X=np.array([list(v) for v in X])
                for k in range(X.shape[1]): fc=bag.fcurves.new(p,index=k); fc.keyframe_points.add(len(fr)); co[1::2]=X[:,k]; fc.keyframe_points.foreach_set('co',co); fc.keyframe_points.foreach_set('interpolation',np.ones(len(fr),np.int32)); fc.update()
            ad=o.animation_data_create(); ad.action=ac; ad.action_slot=sl
        return s
    def at(s,bone,t): return s.world(t,s.way)[s.bones.index(bone)]
