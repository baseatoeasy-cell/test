"""python lots.py <scale%> <spp> <frames a piece> [shots] : what the machines have to render (60 images a second)."""
import json,re,sys,os
FPS=int(os.environ.get('FPS','60')); W=os.path.dirname(os.path.abspath(__file__))+'/'; L=re.search(r'^PLANS=\{(.*)\}$',open(W+'plans.py').read(),re.M).group(1); L={int(a):round(float(b)*FPS) for a,b in re.findall(r'(\d+):\(([\d.]+),(?:\w\.)?p',L)}
L.update({int(a):round(float(b)*FPS) for a,b in re.findall(r'(\d+):\(([\d.]+),ES\.p',open(W+'plans.py').read())}) # PLANS.update
scale,spp,size=map(int,sys.argv[1:4]); only=[int(x) for x in sys.argv[4].split(',')] if len(sys.argv)>4 else sorted(L); out=[]
for s in only:
    n=max(1,round(L[s]/size)); c=[round(i*L[s]/n) for i in range(n+1)]; out+=[{"s":s,"a":a,"b":b-1,"n":"p%02d-%04d"%(s,a)} for a,b in zip(c[:-1],c[1:])]
print(json.dumps({"scale":scale,"fps":FPS,"spp":spp,"lots":out},indent=1)); print(sum(L.values()),'images',sum(L.values())/FPS,'s',len(out),'lots',file=sys.stderr)
