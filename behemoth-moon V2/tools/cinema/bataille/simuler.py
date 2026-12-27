"""python simuler.py 13 14 ... : plays the battle of these shots again and keeps it in sim/"""
import os,sys; os.environ['SIM']='1'
import scene as S,plateau as P,time; sys.modules['plateau']=P
import plans
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); S.reset((64,64),1); S.sky_group()
for n in map(int,sys.argv[1:]): t=time.time(); q=P.Shot(n); plans.PLANS[n][1](q); print('plan',n,round(time.time()-t,1),flush=True)
