import scene as S,numpy as np,time,sys,plateau as P; sys.modules['plateau']=P
import plans,guerre as G,campagne as K
S.reset((64,64),1); S.sky_group()
for st,so in ((2.15,11),(2.3,30),(2.0,30)):
    w=G.War(5); o=K.mess(w,(-10,10,-5,50),step=st,soft=so,seed=13); t=time.time(); w.play(-7,5); n=len(w.A)
    k=[e for e in w.E if e[1]=='coup' and e[0]>0]; who=len({e[2] for e in k}); print(st,so,len(o[0]),len(o[1]),w.stats(),'coups/s/homme',round(len(k)/5/n,3),'frappent',round(who/n,2),round(time.time()-t,1))
