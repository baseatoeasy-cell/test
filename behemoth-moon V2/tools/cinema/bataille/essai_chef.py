"""python essai_chef.py first last step w h spp out : the Chief alone, on a plain ground."""
import sys,math,numpy as np,os
import scene as S,vivants as V,anim as M,foule as F,pantin as PT,chef as CH,magie as X,bpy
a,b,st,w,h,spp=map(int,sys.argv[1:7]); out=sys.argv[7]; os.makedirs(out,exist_ok=True)
S.FPS=30; sc=S.reset((w,h),spp); S.sky_group(); S.world(1.); S.sun(6.); S.fill() if hasattr(S,'fill') else None
v=1.02; go=lambda T:np.minimum(np.maximum(np.asarray(T,float)+1.2,0)*v,6.2) 
dist=PT.pchip([(-3,0),(-1.2,0.),(1.9,3.0),(3.0,4.0),(4.1,5.0),(5.4,5.35),(6.4,5.4),(12,5.4)])
path=lambda T:np.stack([0*np.asarray(T,float),-dist(T)[:,0]],1); yaw=lambda T:0*np.asarray(T,float)
# steps on the strokes
P={'R':[(-3,-.42,.15,-8)],'L':[(-3,.42,.0,8)]}
seq=[(-.55,'R'),(.15,'L'),(.90,'R'),(1.68,'L'),(2.95,'R'),(4.02,'L'),(5.9,'R')]
for t,d in seq: s=1 if d=='L' else -1; y=-float(dist(np.array([t+.34]))[0,0]); P[d].append((t,.36*s,y-(.34 if t in(1.68,4.02,2.95) else 0),9*s))
c=CH.Chief(path,yaw,P,look=[(-9,0,4,0),(1.2,-6,4,0),(1.9,12,2,0),(3.0,-10,2,0),(4.,0,-6,0),(4.35,0,12,0),(6.0,0,6,0),(7,8,3,0)]); mk=CH.strokes(c,1.45); FEU=os.environ.get('FEU'); 
if FEU:
    c.h=[];c.d=[];c.bodyk=[];c.lh=[]; path=lambda T:np.zeros((len(np.atleast_1d(T)),2)); dist=PT.pchip([(-3,0),(12,0)]); c.path=path; c.feet={'R':[(-3,-.46,.30,-16)],'L':[(-3,.40,-.28,8)]}; CH.plant_sword(c,.6); c.key(12,(-.84,-.56,2.34),(.0,.02,-1.),(-8,-14,3,0,.03,.02)); c.left(-2,(1.04,-.04,1.80)); c.left(.6,(1.06,-.1,1.84)); tg=lambda T:np.stack([-4*np.sin(np.asarray(T)*.7-2.5),np.full(len(np.atleast_1d(T)),-14.),np.full(len(np.atleast_1d(T)),2.2)],1); c.aim=(tg,PT.pchip([(-1,0),(1.1,0),(2.2,1),(12,1)])); c.look=[(-9,0,4,0),(1.,0,5,0),(1.6,16,14,0),(2.6,10,4,0),(3.4,4,3,0)]
p=c.make(); opn=lambda T:M.sm(3.0,3.5,np.asarray(T))
if FEU: p.edits.append(CH.beast(1.05,2.75,tg,opn))
T=np.arange(-1.2,9.,1/60.); Q,Pw=p.solve(T,F.FLAT); p.Tw,p.Qw,p.Pw=T,Q,Pw
fr=list(range(a-1,b+2)); V.write(p,T,fr,Q,Pw)
import blocs as B
me=bpy.data.meshes.new('sol'); me.from_pydata([(-60,-60,1),(60,-60,1),(60,60,1),(-60,60,1)],[],[(0,1,2,3)]); o=bpy.data.objects.new('sol',me); m=bpy.data.materials.new('s'); m.use_nodes=True; m.node_tree.nodes['Principled BSDF'].inputs[0].default_value=(.23,.17,.13,1); me.materials.append(m); bpy.context.collection.objects.link(o)
class SS: pass
Z=SS(); Z.tick=[]; Z.fx=[]; ea,eb=X.ends(p.sk,'espadon'); X.trail(Z,X.blade(p,'espadon',ea*.62+eb*.38,eb),1.6,6.2,.12,(1.,.06,.03),3.,'lame'); [f(S,fr,np.array(fr)/30.) for f in Z.fx]
cam=S.camera(); k=sc.render.image_settings; k.media_type='IMAGE'; k.file_format='PNG'
view=os.environ.get('VUE','trois')
for f in range(a,b+1,st):
    t=f/30.; y=-float(dist(np.array([t-.2]))[0,0])*.9; at={'trois':((-6.6,y-7.6,3.0),(-.1,y-.6,3.7)),'cote':((-10.5,y-1.2,3.2),(0,y-1.2,3.7)),'face':((1.,y-10.5,2.6),(0,y,3.7))}[view]; S.look(cam,at[0],at[1],50 if view!='face' else 46); sc.frame_set(f); [q(f) for q in Z.tick]; sc.render.filepath=out+'/%04d.png'%f; bpy.ops.render.render(write_still=True)
ac=np.abs(np.linalg.norm(Pw[2:]-2*Pw[1:-1]+Pw[:-2],axis=2)); i,j=np.unravel_index(ac.argmax(),ac.shape); print('saccade',ac.max().round(3),p.sk.names[j],round(T[i+1],2))
