"""Trials: 93 the hound, 94 sizes of the dragons."""
import math,numpy as np
import anim as M, vivants as V, plans as Q
from vivants import Being,Flier
from plateau import front
def p93(S):
    f=front(10)+6; Q.flat(S,f-20,f+24,-10,40); Q.clear(S,f-40,f+30,-30,50); z=Q.L0(S,f,10); n='molosse_de_garde_de_korvath'
    for k,(y,v) in enumerate(((10.,1.35),(13.5,3.),(17.5,6.5))): S.beings.append(Being(n,lambda T,y=y,v=v:np.stack([f+6-v*(np.asarray(T)),np.full(len(T),y)],1),-90,1.,seed=k))
    b=Being(n,(f-3.,6.5),-90,1.,seed=5); b.do(.1,'morsure_centrale'); b.do(1.4,'triple_morsure'); S.beings.append(b)
    S.cam=lambda t:np.array([f-3.,-3.,z+3.]); S.to=lambda t:np.array([f-1.,11,z+.8]); S.fov=lambda t:58.; S.shake=lambda t:0.
def p94(S):
    y0=28.; x0=front(y0)-1; Q.flat(S,x0-30,x0+30,-6,50); Q.clear(S,-60,40,-30,50); z=Q.L0(S,x0,y0); zf=z+112*1.08/16
    v=Flier('varkhun',lambda T:np.tile([x0,y0,zf],(len(T),1)).astype(float),1.08,glide=lambda t:1.,heave=0.); v.do(-3,'idle',0,1.,loop=True,hold=True,fade=.01); v.do(.2,'bite'); v.ori=lambda t:(-60,0,0,1.); v.ground=lambda t:1.; v.always=True; S.beings.append(v)
    j=Q.jade(S,lambda T:np.tile([x0-13,y0-8,z+6.],(len(T),1)).astype(float),1.25); j.ori=lambda t:(-60,0,0,1.); j.always=True
    S.beings.append(Being('lancier_jade',(x0-4,y0-14),0,seed=1))
    S.cam=lambda t:np.array([x0-14.,-12.,z+7.]); S.to=lambda t:np.array([x0-3.,y0,z+7]); S.fov=lambda t:62.; S.shake=lambda t:0.
