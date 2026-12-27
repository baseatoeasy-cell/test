import cv2,glob,sys,numpy as np
D=sys.argv[1]; F=sorted(glob.glob(D+'/p??-*.mp4')); R=[]; n=0; fz=0
def rd(f):
    c=cv2.VideoCapture(f); o=[]
    while True:
        k,i=c.read()
        if not k: return o
        o.append(cv2.resize(i,(320,150),interpolation=cv2.INTER_AREA).astype(np.int16))
prev=None
for f in F:
    v=rd(f); n+=len(v); d=[float(np.abs(a-b).mean()) for a,b in zip(v[:-1],v[1:])]; fz+=sum(x<.02 for x in d)
    if prev and prev[0]==f.split('/')[-1][:3]: j=float(np.abs(prev[1]-v[0]).mean()); R.append((round(j/max(.3,np.median(prev[2]+d[:6])),2),f.split('/')[-1]))
    prev=(f.split('/')[-1][:3],v[-1],d[-6:]); m=int(np.argmax(d)) if d else 0
    if d and d[m]>4*np.median(d)+6: print('saut',f.split('/')[-1],m,round(d[m],1),round(float(np.median(d)),1))
print('images',n,'figees',fz,'raccords',sorted(R,reverse=True)[:8])
