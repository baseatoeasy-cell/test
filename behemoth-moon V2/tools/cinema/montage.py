import json,subprocess,sys,random,os,numpy as np
# montage.py out.mp4 : cuts the takes together, with the bars, the fades, the music and the sounds
F='/tmp/final/'; R='/home/claude/bm/behemoth-moon V2/src/main/resources/assets/behemothmoon/'; SR=48000
TAKE={1:'f1',2:'f2',3:'f3',4:'f4',5:'f4',6:'f6',7:'f7',8:'f8',9:'f9',10:'f1'}
TAKE.update(json.loads(os.environ.get('TAKES','{}'),object_hook=lambda d:{int(k):v for k,v in d.items()}))
SOFT={(1,2),(3,4),(5,6),(6,7),(7,8),(8,9),(9,10)}  # through the black; the others are plain cuts
run=lambda *a,**k:subprocess.run(a,capture_output=True,**k)
def rd(f): return np.frombuffer(run('ffmpeg','-loglevel','error','-i',f,'-f','f32le','-ac','2','-ar',str(SR),'-').stdout,np.float32).reshape(-1,2).copy()
fil=lambda n:f'{F}{TAKE[n]}/cinema-studio-plan{n}'
dur={n:float(run('ffprobe','-v','error','-show_entries','stream=nb_frames','-of','csv=p=0',fil(n)+'.mp4',text=True).stdout.strip().strip(','))/60 for n in TAKE}
T={};t=0
for n in range(1,11): T[n]=t; t+=dur[n]
end=t; print({k:round(v,2) for k,v in T.items()},round(end,2))
inp=[];fc=''
for i,n in enumerate(range(1,11)):
    inp+=['-i',fil(n)+'.mp4']; c=f'[{i}:v]setpts=PTS-STARTPTS'
    if n==6: c+=',eq=gamma=1.15'
    if n==1 or (n-1,n) in SOFT: c+=f',fade=t=in:st=0:d={0.8 if n==1 else 0.4}'
    if (n,n+1) in SOFT: c+=f',fade=t=out:st={dur[n]-0.4:.3f}:d=0.4'
    fc+=c+f'[v{i}];'
fc+=''.join(f'[v{i}]' for i in range(10))+'concat=n=10:v=1[c];[c]drawbox=0:0:iw:92:black:fill,drawbox=0:988:iw:92:black:fill[o]'
S=json.load(open(R+'sounds.json')); N=int(end*SR); mix=np.zeros((N,2)); random.seed(4)
def put(p,at,g,stop=None,fade=.8):
    f=random.choice(S[p]['sounds']); f=f if isinstance(f,str) else f['name']; a=rd(R+'sounds/'+f.split(':')[-1]+'.ogg')
    if stop is not None: a=a[:max(1,int((stop-at)*SR))]
    i=int(at*SR); a=a[:max(0,N-i)]; r=min(int(fade*SR),len(a)); a[len(a)-r:]*=np.linspace(1,0,r)[:,None]; mix[i:i+len(a)]+=a*g
put('cinema.voyage',0,.85,T[9]+2.2,2.2); put('cinema.ciel',T[9],1)
for n,p in {2:'air_val',4:'air_mer',5:'air_fond',6:'air_grotte',7:'air_cendre',8:'air_rivage',9:'air_nuit'}.items():
    put('cinema.'+p,T[n],.85,T[4] if n==2 else T[n+1]+(.1 if n==4 else 0),.5)
k=0
for n in range(1,11):
    off={5:dur[4]}.get(n,0); L=[l.split() for l in open(fil(n)+'-sons.txt')]
    if n==10 and TAKE[10]=='f1': off=dur[1]
    for t,loc,src in L:
        p=loc.split(':')[1]; t=float(t)-off
        if loc.startswith('behemothmoon') and p in S and not p.startswith('cinema.') and -.1<=t<dur[n]:
            put(p,max(0,T[n]+t),.75 if p.startswith('creature.') else .5,T[n+1]+.3 if n<10 else None,.5); k+=1
mix=np.tanh(mix*.95)*.62; r=int(1.2*SR); mix[-r:]*=np.linspace(1,0,r)[:,None]; print(k,'sons, crete',abs(mix).max())
p=subprocess.run(['ffmpeg','-y','-loglevel','error',*inp,'-f','f32le','-ar',str(SR),'-ac','2','-i','-','-filter_complex',fc,'-map','[o]','-map','10:a','-r','60','-c:v','libx264','-preset','medium','-crf','19','-maxrate','12M','-bufsize','24M','-pix_fmt','yuv420p','-c:a','aac','-b:a','256k','-movflags','+faststart',sys.argv[1]],input=mix.astype(np.float32).tobytes()); print(p.returncode)
