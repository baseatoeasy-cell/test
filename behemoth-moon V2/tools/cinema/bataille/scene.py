"""Blender side: materials, sky, land, camera, render."""
import bpy,numpy as np,math,sys,os
from mathutils import Matrix,Vector,Quaternion
W=os.path.dirname(os.path.abspath(__file__))+'/'
FPS=30
def reset(res=(960,540),spp=24):
    bpy.ops.wm.read_factory_settings(use_empty=True); s=bpy.context.scene
    s.render.engine='CYCLES'; c=s.cycles; c.device='CPU'; c.samples=spp; c.use_adaptive_sampling=True; c.adaptive_threshold=.04
    c.use_denoising=True; c.denoiser='OPENIMAGEDENOISE'; c.max_bounces=4; c.diffuse_bounces=2; c.glossy_bounces=2; c.transmission_bounces=0; c.transparent_max_bounces=12
    c.sample_clamp_indirect=4; c.use_light_tree=True; c.caustics_reflective=False; c.caustics_refractive=False
    s.render.use_persistent_data=True; s.render.fps=FPS; s.render.resolution_x,s.render.resolution_y=res; s.render.resolution_percentage=100
    s.render.use_motion_blur=True; s.render.motion_blur_shutter=.5
    s.view_settings.view_transform='Standard'; s.view_layers[0].use_pass_z=True; s.view_layers[0].cycles.denoising_store_passes=False
    im=s.render.image_settings; 
    try: im.media_type='MULTI_LAYER_IMAGE'
    except Exception: pass
    im.file_format='OPEN_EXR_MULTILAYER'; im.color_depth='16'; im.exr_codec='DWAA'
    return s
class N:
    """Small helper to write node trees."""
    def __init__(s,t): s.t=t
    def __call__(s,kind,_in={},**kw):
        n=s.t.nodes.new(kind)
        for k,v in kw.items(): setattr(n,k,v)
        for k,v in _in.items():
            i=n.inputs[k]
            if isinstance(v,bpy.types.NodeSocket): s.t.links.new(v,i)
            elif isinstance(v,bpy.types.Node): s.t.links.new(v.outputs[0],i)
            else: i.default_value=v
        return n
    def m(s,op,a,b=0.,c=0.,clamp=False): 
        n=s('ShaderNodeMath',{0:a,1:b,2:c},operation=op); n.use_clamp=clamp; return n.outputs[0]
    def mix(s,f,a,b,blend='MIX'):
        n=s.t.nodes.new('ShaderNodeMix'); n.data_type='RGBA'; n.blend_type=blend
        for k,v in ((0,f),(6,a),(7,b)):
            if isinstance(v,bpy.types.NodeSocket): s.t.links.new(v,n.inputs[k])
            else: n.inputs[k].default_value=v
        return n.outputs[2]
    def ramp(s,f,stops):
        n=s('ShaderNodeValToRGB',{0:f}); e=n.color_ramp.elements
        while len(e)<len(stops): e.new(.5)
        for q,(p,c) in zip(e,stops): q.position=p; q.color=(*c,1)
        return n.outputs[0]
SKY=dict(val=((.035,.09,.125),(.15,.27,.29)),leg=((.045,.012,.017),(.36,.072,.024)),sun=(1.,.56,.28),sun_dir=(.50,.72,.42),haze=235.)
def sky_group():
    """direction -> colour of the sky (and of the haze): the Vale's side teal, the Legion's side ember."""
    g=bpy.data.node_groups.new('ciel','ShaderNodeTree'); g.interface.new_socket('d',in_out='INPUT',socket_type='NodeSocketVector'); g.interface.new_socket('c',in_out='OUTPUT',socket_type='NodeSocketColor')
    n=N(g); i=n('NodeGroupInput'); o=n('NodeGroupOutput'); sp=n('ShaderNodeSeparateXYZ',{0:i.outputs[0]}); x,y,z=sp.outputs
    side=n.m('MULTIPLY_ADD',x,.75,.5,True); up=n.m('POWER',n.m('ABSOLUTE',z),.55); up=n.m('MINIMUM',up,1.)
    v=n.mix(up,(*SKY['val'][1],1),(*SKY['val'][0],1)); l=n.mix(up,(*SKY['leg'][1],1),(*SKY['leg'][0],1)); c=n.mix(side,v,l)
    dot=n('ShaderNodeVectorMath',{0:i.outputs[0],1:Vector(SKY['sun_dir']).normalized()},operation='DOT_PRODUCT').outputs[1]
    glow=n.m('MULTIPLY',n.m('POWER',n.m('MAXIMUM',dot,0.),26.),.75); c=n.mix(1.,c,n.mix(glow,(0,0,0,1),(*SKY['sun'],1)),'ADD')
    g.links.new(c,o.inputs[0]); return g
def world(strength=1.):
    w=bpy.data.worlds.new('w'); bpy.context.scene.world=w; w.use_nodes=True; t=w.node_tree; t.nodes.clear(); n=N(t)
    co=n('ShaderNodeTexCoord'); G=n('ShaderNodeGroup',node_tree=bpy.data.node_groups['ciel']); t.links.new(co.outputs['Generated'],G.inputs[0])
    # clouds of ash: two layers of noise on a plane above
    sp=n('ShaderNodeSeparateXYZ',{0:co.outputs['Generated']}); z=n.m('MAXIMUM',sp.outputs[2],.03)
    uvw=n('ShaderNodeCombineXYZ',{0:n.m('DIVIDE',sp.outputs[0],z),1:n.m('DIVIDE',sp.outputs[1],z),2:0.})
    nz=n('ShaderNodeTexNoise',{'Vector':uvw.outputs[0],'Scale':.55,'Detail':7.,'Roughness':.58}); 
    a=n('ShaderNodeMapRange',{0:nz.outputs[0],1:.42,2:.62}); a.interpolation_type='SMOOTHSTEP'
    fade=n('ShaderNodeMapRange',{0:sp.outputs[2],1:.03,2:.22}); k=n.m('MULTIPLY',n.m('MULTIPLY',a.outputs[0],fade.outputs[0]),.88)
    side=n.m('MULTIPLY_ADD',sp.outputs[0],.75,.5,True); cc=n.mix(side,(.022,.032,.040,1),(.026,.009,.010,1))
    c=n.mix(k,G.outputs[0],cc); bg=n('ShaderNodeBackground',{0:c,1:strength}); o=n('ShaderNodeOutputWorld'); t.links.new(bg.outputs[0],o.inputs[0])
def sun(energy=5.5):
    d=Vector(SKY['sun_dir']).normalized(); l=bpy.data.lights.new('soleil','SUN'); l.energy=energy; l.color=SKY['sun']; l.angle=math.radians(1.2)
    o=bpy.data.objects.new('soleil',l); bpy.context.collection.objects.link(o); o.rotation_mode='QUATERNION'; o.rotation_quaternion=d.to_track_quat('Z','Y'); return o
def fill(energy=1.1):
    """A faint cool light from behind the lens, so that the dark armours read."""
    l=bpy.data.lights.new('ciel','SUN'); l.energy=energy; l.color=(.55,.78,1.); l.angle=math.radians(40); o=bpy.data.objects.new('ciel',l); bpy.context.collection.objects.link(o); o.rotation_mode='QUATERNION'; o.rotation_quaternion=Vector((-.45,-.8,.55)).to_track_quat('Z','Y'); l.use_shadow=True; return o
def fogged(n,shader):
    """Haze: what is far takes the colour of the sky behind it."""
    cam=n('ShaderNodeCameraData'); geo=n('ShaderNodeNewGeometry'); neg=n('ShaderNodeVectorMath',{0:geo.outputs['Incoming'],1:(-1,-1,-1)},operation='MULTIPLY')
    G=n('ShaderNodeGroup',{0:neg.outputs[0]},node_tree=bpy.data.node_groups['ciel']); em=n('ShaderNodeEmission',{0:G.outputs[0],1:1.})
    k=n.m('SUBTRACT',1.,n.m('EXPONENT',n.m('MULTIPLY',n.m('POWER',n.m('DIVIDE',cam.outputs['View Distance'],SKY['haze']),1.5),-1.)))
    lp=n('ShaderNodeLightPath'); k=n.m('MULTIPLY',k,lp.outputs['Is Camera Ray']); return n('ShaderNodeMixShader',{0:k,1:shader,2:em.outputs[0]}).outputs[0]
TIME=None
def clock(n):
    v=n('ShaderNodeValue'); v.label='temps'; d=v.outputs[0].driver_add('default_value').driver; d.expression='frame/%d'%FPS; return v.outputs[0]
def img(p,**k):
    i=bpy.data.images.load(p,check_existing=True)
    for a,b in k.items(): setattr(i,a,b)
    return i
def block_material(atlas,hot_tile,ash_tile,cols=16):
    m=bpy.data.materials.new('blocs'); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); n=N(t)
    uvn=n('ShaderNodeUVMap',uv_map='uv'); a=n('ShaderNodeTexImage',{0:uvn.outputs[0]},interpolation='Closest',image=img(atlas+'_a.png')); e=n('ShaderNodeTexImage',{0:uvn.outputs[0]},interpolation='Closest',image=img(atlas+'_e.png'))
    burn=n('ShaderNodeAttribute',attribute_name='burn').outputs[2]; kind=n('ShaderNodeAttribute',attribute_name='kind').outputs[2]; T=clock(n)
    age=n.m('SUBTRACT',T,burn); done=n('ShaderNodeMapRange',{0:age,1:0.,2:.35}).outputs[0]
    # the same place of the burnt tiles
    geo=n('ShaderNodeNewGeometry'); nz=n('ShaderNodeTexWhiteNoise',noise_dimensions='3D'); oc=n('ShaderNodeTexCoord'); sn=n('ShaderNodeVectorMath',{0:oc.outputs['Object'],1:(16,16,16)},operation='MULTIPLY'); fl=n('ShaderNodeVectorMath',{0:sn.outputs[0]},operation='FLOOR'); t.links.new(fl.outputs[0],nz.inputs[0])
    big=n('ShaderNodeTexNoise',{'Vector':oc.outputs['Object'],'Scale':.9,'Detail':3.}); r=nz.outputs[0]
    char=n.ramp(n.m('MULTIPLY_ADD',r,.45,n.m('MULTIPLY',big.outputs[0],.5)),[(0,(.010,.008,.008)),(.55,(.028,.021,.019)),(1,(.075,.062,.056))])
    base=n.mix(done,a.outputs[0],char)
    ember=n.m('MULTIPLY',n.m('GREATER_THAN',n.m('MULTIPLY_ADD',big.outputs[0],1.2,n.m('MULTIPLY',r,.55)),.985),done)
    cool=n.m('EXPONENT',n.m('MULTIPLY',n.m('MAXIMUM',age,0.),-.42)); ember=n.m('MULTIPLY',n.m('MULTIPLY',ember,cool),n.m('MULTIPLY_ADD',n.m('LESS_THAN',kind,-.5),-.8,1.))
    flash=n.m('MULTIPLY',done,n.m('EXPONENT',n.m('MULTIPLY',n.m('MAXIMUM',age,0.),-4.)))
    glow=n.mix(done,e.outputs[0],(0,0,0,1)); glow=n('ShaderNodeVectorMath',{0:glow,1:(2.6,2.6,2.6)},operation='MULTIPLY').outputs[0]
    hot=n('ShaderNodeVectorMath',{0:(1.,.24,.035),'Scale':n.m('MULTIPLY_ADD',ember,3.6,n.m('MULTIPLY',flash,.9))},operation='SCALE').outputs[0]
    em=n('ShaderNodeVectorMath',{0:glow,1:hot},operation='ADD').outputs[0]
    bs=n('ShaderNodeBsdfPrincipled',{'Base Color':base,'Roughness':.85,'Specular IOR Level':.25,'Emission Color':em,'Emission Strength':1.})
    # leaves and grass burn away
    leaf=n.m('GREATER_THAN',kind,.5); life=n.m('MULTIPLY_ADD',r,1.1,.15); eaten=n.m('MULTIPLY',leaf,n.m('GREATER_THAN',age,life)); al=n.m('MULTIPLY',a.outputs[1],n.m('SUBTRACT',1.,eaten)); al=n.m('GREATER_THAN',al,.5)
    tr=n('ShaderNodeBsdfTransparent'); trl=n('ShaderNodeBsdfTranslucent',{0:base}); s2=n('ShaderNodeMixShader',{0:n.m('MULTIPLY',leaf,.35),1:bs.outputs[0],2:trl.outputs[0]})
    s3=n('ShaderNodeMixShader',{0:al,1:tr.outputs[0],2:fogged(n,s2.outputs[0])}); o=n('ShaderNodeOutputMaterial'); t.links.new(s3.outputs[0],o.inputs[0])
    m.cycles.emission_sampling='NONE'
    return m
def quads(name,P,U,mat,**attrs):
    """P (n,4,3), U (n,4,2), face attributes."""
    n=len(P); me=bpy.data.meshes.new(name); me.vertices.add(n*4); me.vertices.foreach_set('co',P.astype(np.float32).ravel()); me.loops.add(n*4); me.loops.foreach_set('vertex_index',np.arange(n*4,dtype=np.int32))
    me.polygons.add(n); me.polygons.foreach_set('loop_start',np.arange(0,n*4,4,dtype=np.int32))
    l=me.uv_layers.new(name='uv'); l.uv.foreach_set('vector',U.astype(np.float32).ravel())
    for k,v in attrs.items(): a=me.attributes.new(k,'FLOAT','FACE'); a.data.foreach_set('value',v.astype(np.float32))
    me.update(calc_edges=True); me.materials.append(mat); o=bpy.data.objects.new(name,me); bpy.context.collection.objects.link(o); return o
def camera():
    c=bpy.data.cameras.new('cam'); o=bpy.data.objects.new('cam',c); bpy.context.collection.objects.link(o); bpy.context.scene.camera=o; o.rotation_mode='QUATERNION'; c.clip_end=900; c.sensor_width=36; return o
def look(o,at,to,fov,roll=0.):
    d=Vector(to)-Vector(at); q=d.to_track_quat('-Z','Y')@Quaternion((0,0,1),math.radians(roll)); o.location=at; o.rotation_quaternion=q; o.data.angle=math.radians(fov)
