import json,numpy as np,plateau as P,sys; sys.modules['plateau']=P
import scene as SC,plans
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); SC.FPS=60; SC.reset(); SC.sky_group(); S=P.Shot(38); plans.PLANS[38][1](S); F=np.arange(0,S.T,1/60.); TW=[S.clock(t) for t in F]; t0=sum(v[0] for k,v in plans.PLANS.items() if k<38); json.dump({k:round(t0+float(np.interp(w,TW,F)),3) for k,w in S.marks.items()},open('/tmp/bat/marks.json','w')); print(t0,open('/tmp/bat/marks.json').read())
