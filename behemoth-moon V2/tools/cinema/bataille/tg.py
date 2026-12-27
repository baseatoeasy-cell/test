import scene as S,numpy as np,time,sys,plateau as P; sys.modules['plateau']=P
import plans,guerre as G,vivants as V
S.reset((64,64),1); S.sky_group()
w=G.War(3); g=np.random.default_rng(1)
for c,n in enumerate(('rempart_jade','lancier_jade','lancier_ivoire','rempart_ivoire','lancier')): w.unit(n,0,[(-3-c*1.4,y+.6*(c%2)) for y in np.arange(-20,40,1.3)],90,[(-99,'charge',3.6),(-8,'fight')])
for c in range(3): w.unit('archer_jade',0,[(-14-c*1.7,y) for y in np.arange(-20,40,1.7)],90,[(-99,'shoot')])
for c,n in enumerate(('legionnaire_de_ligne','legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne','briseur_ecarlate')): w.unit(n,1,[(3+c*1.6,y+.6*(c%2)) for y in np.arange(-20,40,1.4)],-90,[(-99,'charge',3.6),(-8,'fight')])
w.unit('golem_de_selenite',0,[(-6,-5),(-6,12),(-6,28)],90,[(-99,'fight')]); w.unit('titan_de_korvath',1,[(7,-2),(7,15),(7,30)],-90,[(-99,'fight')]); w.unit('tusker',1,[(12,3),(12,22)],-90,[(-99,'fight')])
t=time.time(); w.play(-10,5); print(len(w.A),time.time()-t,w.stats()); w.save('/tmp/sim.npz'); import os; print(os.path.getsize('/tmp/sim.npz'))
