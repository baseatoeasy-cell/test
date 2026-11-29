"""Solves the Admiral's arm on the hilt (29/11: the sword worn slanted on his left hip, drawn across the body): the
right hand's pose that holds the sword exactly where it lies in its scabbard (PULL = 0), or pulled out along it
(PULL in blocks), from the draw's own pose (body bounded: a little lean, a little twist). Prints the bone values
make_admiral.py keeps (REACH, PULL_OUT).

    python3 tools/blender/admiral_reach.py [PULL]       (the model built at /tmp/adm/v3.blend)
"""
import sys, math, json
sys.path.insert(0,'tools/blender'); sys.path.insert(0,'tools')
import bpy
from mathutils import Vector, Matrix
import numpy as np
from scipy.optimize import minimize
bpy.ops.wm.open_mainfile(filepath='/tmp/adm/v3.blend')
import make_admiral as ma, admiral_model as am
ma.build_anims()
rig=bpy.data.objects['AdmiralRig']
B=rig.data.bones
C=Matrix(((1,0,0),(0,0,1),(0,-1,0)))
def R(r):
    rx,ry,rz=r
    return C@(Matrix.Rotation(rz,3,'Z')@Matrix.Rotation(ry,3,'Y')@Matrix.Rotation(rx,3,'X'))@C.inverted()
def fk(rots, offs, name):
    chain=[]; b=B[name]
    while b: chain.append(b); b=b.parent
    chain.reverse()
    W=Matrix.Identity(3); pos=None; prev=None
    for b in chain:
        h=b.head_local.copy()
        off=offs.get(b.name,(0,0,0)); o=C@Vector(off)/16
        if prev is None: pos=h+o
        else: pos=pos+W@(h-prev.head_local+o)
        W=W@R(rots.get(b.name,(0,0,0))); prev=b
    return pos,W
PULL=float(sys.argv[1]) if len(sys.argv)>1 else 0.0
base_r,base_o=ma.pose_at('turn_draw',9 if PULL==0 else 13)
# target: the sheathed sword's frame, carried by the pelvis
Ms=am._scabbard_rot().to_3x3()
grip=am.sabre_grip(); guard_rest=grip+Vector((0,-am.GRIP_MID,0))
PARAMS=[('torso',1),('chest',1),('torso',0),('chest',0),('shoulder_r',1),('shoulder_r',2),('pelvis',1),('arm_r',0),('arm_r',1),('arm_r',2),('forearm_r',0),('hand_r',0),('hand_r',1),('hand_r',2)]
x0=np.array([base_r.get(b,(0,0,0))[k] for b,k in PARAMS])
def rots_of(x):
    r={k:list(v) for k,v in base_r.items()}
    for (b,k),v in zip(PARAMS,x):
        r.setdefault(b,[0,0,0]); r[b][k]=v
    return {k:tuple(v) for k,v in r.items()}
BOUNDS={('torso',1):(-0.1,0.55),('chest',1):(-0.1,0.6),('torso',0):(0.0,0.2),('chest',0):(-0.05,0.12),('shoulder_r',1):(-0.45,0.45),
        ('shoulder_r',2):(-0.4,0.4),('pelvis',1):(-0.1,0.45),('forearm_r',0):(-2.4,0.0)}
bnds=[BOUNDS.get(p,(-3.2,3.2)) for p in PARAMS]
def cost(x, verbose=False):
    r=rots_of(x)
    pp,Wp=fk(r,base_o,'pelvis'); hp=B['pelvis'].head_local
    tgt_o=pp+Wp@(am.HILT-am.SCAB_DIR.normalized()*PULL-hp); tgt_M=Wp@Ms
    ps,Ws=fk(r,base_o,'sabre'); hs=B['sabre'].head_local
    o=ps+Ws@(guard_rest-hs); M=Ws    # in-hand frame axes = Ws @ I
    e=(o-tgt_o).length**2*25 + (M.col[1]-tgt_M.col[1]).length**2*0.8 + ((M.col[0]-tgt_M.col[0]).length**2+(M.col[2]-tgt_M.col[2]).length**2)*0.15
    reg=0.02*np.sum((x-x0)**2)
    if verbose: print('pos err',round((o-tgt_o).length,3),'axes',[round((M.col[i]-tgt_M.col[i]).length,3) for i in range(3)])
    return e+reg
best=None
for seed in range(12):
    rng=np.random.default_rng(seed)
    start=np.clip(x0+rng.normal(0,0.5,len(x0))*(seed>0),[b[0] for b in bnds],[b[1] for b in bnds])
    res=minimize(cost,start,method='Powell',bounds=bnds,options={'maxiter':20000,'xtol':1e-4,'ftol':1e-7})
    if best is None or res.fun<best.fun: best=res
cost(best.x,True)
print(json.dumps({f'{b}.{k}':round(float(v),3) for (b,k),v in zip(PARAMS,best.x)}))
