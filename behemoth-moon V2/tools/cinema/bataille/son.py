"""The sound of the test phase: war drums, brass, and the mod's own creatures. python son.py <cinema_music.py> <assets> <out.wav>"""
import os,sys,re,json,random,subprocess,numpy as np
src=open(sys.argv[1]).read().split('def save(')[0].replace('OUT = sys.argv[1]','OUT = ""'); exec(src.replace('@njit(cache=True)','@njit'))
R=sys.argv[2]+'/'; J=json.load(open(R+'sounds.json')); random.seed(5)
CUT=[0,3.6,7.6,10.2,13.6,18.8]; END=20.4; TI=13.6+1.75
ALT={'creature.titan_de_korvath.slam':('varkhun.step',.9),'creature.legionnaire_de_ligne.swing':('creature.garde_eclaireuse.epee',.8),'creature.briseur_ecarlate.swing':('creature.chef_des_legions.taille',1.),'creature.legionnaire_de_ligne.bash':('creature.garde_rempart.battement',.9),
 'creature.briseur_ecarlate.heavy':('creature.chef_des_legions.taille',.8),'creature.briseur_ecarlate.fall':('creature.chef_des_legions.plaques',.8),'creature.briseur_ecarlate.roar':('syrkha.growl',1.35),'creature.dragon_de_jade.warn':('varkhun.roar',1.38),'creature.dragon_de_jade.hurt':('varkhun.death',1.45),
 'creature.dragon_de_jade.bite':('varkhun.bite',1.1),'creature.dragon_de_jade.wings':('varkhun.wing',1.25),'creature.dragon_de_jade.breath':('varkhun.flame',1.5),'creature.legionnaire_de_ligne.hurt':('creature.chef_des_legions.plaques',1.2),'creature.garde_lancier.hurt':('creature.garde_lancier.mouvement',.9),'creature.garde_rempart.hurt':('creature.garde_rempart.battement',1.1)}
def smp(k,rate=1.):
    if k in ALT: k,q=ALT[k]; rate=rate*q
    L=[q if isinstance(q,str) else q['name'] for q in J[k]['sounds']]; L=[q for q in L if os.path.exists(R+'sounds/'+q.split(':')[-1]+'.ogg')]
    if not L: MISS.add(k); return np.zeros((10,2))
    f=random.choice(L); x=np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',R+'sounds/'+f.split(':')[-1]+'.ogg','-af','asetrate=%d,aresample=44100'%int(44100*rate) if False else 'aresample=44100','-f','f32le','-ac','2','-ar','44100','-'],capture_output=True).stdout,np.float32).reshape(-1,2).astype(float)
    if rate!=1: n=int(len(x)/rate); i=np.arange(n)*rate; x=np.stack([np.interp(i,np.arange(len(x)),x[:,c]) for c in (0,1)],1)
    m=np.abs(x).max(); return x/max(m,1e-3)
MISS=set()
def bus(m,decay,bright,k):
    n=int(decay*1.2*SR); t=np.arange(n)/SR; ir=np.zeros((n,2))
    for c in range(2): ir[:,c]=lp(rng.standard_normal(n),700+(bright-700)*np.exp(-t*4/decay),.7)*np.exp(-6.9*t/decay)*np.minimum(1,t/.02)
    ir/=np.sqrt((ir**2).sum(0)); N=1<<int(np.ceil(np.log2(m.n+n))); w=np.fft.irfft(np.fft.rfft(m.wet,N,axis=0)*np.fft.rfft(ir,N,axis=0),N,axis=0)[:m.n]
    y=m.dry+w*k
    for c in range(2): y[:,c]=hp1(y[:,c],34.)
    return y
# ------------ music
M=Mix(END); beat=60/126.
def boom(t,g=1.,f=46): M.add(t,drum(f,2.2,.5),g*.95,0,.35)
def tom(t,g=.5,p=0.,f=88): M.add(t,drum(f,.7,.35)*1.,g,p,.3)
t=0.; k=0
while t<7.5:                                  # the war drums, faster and faster under the fire
    b=k%8; 
    if b in (0,3,6): boom(t,.85 if b==0 else .55)
    tom(t+beat/2,.26,.4 if k%2 else -.4,96 if k%2 else 78)
    if t>3.4: tom(t+beat*.25,.2,.5,120); tom(t+beat*.75,.2,-.5,120)
    t+=beat; k+=1
for a,b,ns,g in ((0,1.9,(38,45,50),.30),(1.9,3.7,(36,43,48),.34),(3.7,5.6,(34,41,46,53),.42),(5.6,7.8,(33,40,45,52),.5)):
    for n in ns: M.add(a,brass(n,b-a+.35,.08,.35,900+500*g),g*.62,(n-44)/22,.4)
for i in range(int(7.6/ (beat/2))): M.add(i*beat/2,brass(50+[0,0,1,0,3,1,0,-2][i%8]+(-2 if i*beat/2>3.7 else 0),.22,.01,.12,1700),.15,.25,.25)   # strings that saw
M.add(2.1,noise(1.5,300,7000,.7,200)*np.linspace(0,1,int(1.5*SR))[:,None]**2,.30,0,.3); boom(3.6,1.,40)
for n in (34,41,46): M.add(7.6,brass(n,2.7,.1,.5,1500),.33,(n-40)/14,.4)
for i in range(6): boom(7.6+i*beat,.6 if i%2==0 else .4); tom(7.6+(i+.5)*beat,.3,.3)
# the jade answers: a high call, choir and horns
for a,ns,l in ((10.15,(50,57,62,66),1.35),(11.5,(55,62,67,71),1.2),(12.6,(52,59,64,67),1.0)):
    for n in ns: M.add(a,brass(n,l+.5,.06,.5,2100),.30,(n-60)/16,.45); 
    for n in ns[1:]: M.add(a,choir(n+12,l+.7,.12,.6),.30,(60-n)/16,.6)
    boom(a,.8)
for i in range(7): tom(10.2+i*beat,.32,.4*(-1)**i,84); tom(10.2+(i+.5)*beat,.22,-.4*(-1)**i,110)
# silence, then it falls
M.add(13.6,low(26,1.9,.5,.1),.5,0,.3); M.add(13.9,noise(1.42,140,5200,.8,60)*np.linspace(0,1,int(1.42*SR))[:,None]**2.4,.62,0,.2); M.add(14.2,low(38,1.13,1.0,.02)*np.linspace(.2,1,int(1.13*SR)),.4,0,.2)
boom(TI,1.5,34); boom(TI+.03,1.1,52)
for n in (26,33,38): M.add(TI,brass(n,3.2,.02,1.6,1300),.55,(n-32)/12,.5)
M.add(TI+1.35,brass(25,2.2,.05,.9,1700),.6,-.2,.5); M.add(TI+1.35,brass(32,2.2,.05,.9,1700),.5,.2,.5); M.add(TI+1.35,brass(37,2.2,.05,.9,1500),.42,0,.5); boom(TI+1.35,1.1,38)
mus=bus(M,2.2,4200,.45); print('mus',np.abs(mus).max())
# ---------------------------------------------------------------- the field
F=Mix(END)
def put(k,t,g=.6,p=0.,r=1.,send=.15,stop=None):
    x=smp(k,r)
    if stop: x=x[:int(stop*SR)].copy(); n=min(len(x),int(.12*SR)); x[-n:]*=np.linspace(1,0,n)[:,None]
    x=x*np.array([min(1,1-p),min(1,1+p)]); F.add(max(0,t),x,g,0,send)
hit=['creature.garde_rempart.garde','creature.garde_lancier.touche','creature.legionnaire_de_ligne.swing','creature.legionnaire_de_ligne.bash','creature.briseur_ecarlate.swing','creature.garde_rempart.epee','creature.garde_eclaireuse.epee','creature.garde_rempart.touche']
g=random.Random(3)
for i in range(34): put(g.choice(hit),g.random()*3.5,.16+.16*g.random(),g.random()*1.4-.7,.85+.3*g.random())
for i in range(9): put(g.choice(['creature.legionnaire_de_ligne.hurt','creature.garde_lancier.hurt','creature.briseur_ecarlate.roar','creature.garde_rempart.hurt']),g.random()*3.2,.22,g.random()*1.2-.6)
for i in range(6): put('creature.garde_archer.tir',.2+g.random()*3,.18,-.6)
put('val.cor',.05,.42,-.4); put('creature.briseur_ecarlate.heavy',0.02,.6,.3); put('creature.garde_rempart.garde',.62,.6,0); put('creature.chef_des_legions.lame',.72,.5,.1); put('creature.briseur_ecarlate.fall',1.35,.5,.3); put('creature.titan_de_korvath.slam',.55,.38,.2); put('creature.golem_de_selenite.fracas',1.7,.34,-.2)
put('syrkha.cry',2.35,.75,.3,.92,.4); put('syrkha.wing',2.7,.6,.3); put('syrkha.wing',3.15,.7,.2)
# shot 2: fire along the line
a=3.6; put('syrkha.swoop',a+.1,.6,0,.9); put('syrkha.inhale',a+.35,.6); put('syrkha.fire',a+.92,.95,-.05,1.,.2); put('syrkha.fire',a+1.05,.7,.1,.72,.2)
n=int(2.6*SR); e=np.interp(np.arange(n)/SR,[0,.2,1.6,2.05,2.6],[0,.25,.8,1.,0]); F.add(a+.95,noise(2.6,260,1500,.6)*e[:,None],.55,0,.15); F.add(a+.95,noise(2.6,60,160,.9)*e[:,None],.55,0,.1)
for i in range(16): u=i/15; put('syrkha.burst',a+1.+u*1.95,.14+.42*u**2,g.random()*.8-.4,.7+.25*g.random(),stop=1.2)
for i in range(12): u=g.random(); put(g.choice(['creature.chef_des_legions.plaques','creature.garde_rempart.battement','creature.korvath.chute','creature.garde_lancier.touche']),a+1.1+1.9*u,.12+.3*u,g.random()*1.2-.6)
put('syrkha.wing',a+2.75,.8,0,.8); put('syrkha.wing',a+3.2,.6,0,.85); put('varkhun.burst',a+2.95,.7,0,.8)
# shot 3
a=7.6; 
for i in range(3): put('syrkha.wing',a+.1+i*.85,.5,-.2,.9)
put('syrkha.fire',a+.72,.95,.2,.95,.2); n=int(1.9*SR); F.add(a+.75,noise(1.9,300,1100,.6)*np.interp(np.arange(n)/SR,[0,.15,1.7,1.9],[0,1,1,0])[:,None],.5,.1,.1)
for i in range(7): put('syrkha.burst',a+.95+i*.24,.24,g.random()*.6-.6,.75,stop=1.)
# shot 4
a=10.2; put('creature.dragon_de_jade.warn',a+.02,.9,-.4,.9,.4); put('creature.dragon_de_jade.wings',a+.3,.5,-.4); put('creature.dragon_de_jade.wings',a+.85,.6,-.3); put('syrkha.cry',a+.5,.5,.5,1.05,.3)
put('creature.dragon_de_jade.bite',a+1.3,1.,-.1,.85); put('creature.chef_des_legions.reception',a+1.33,.9,0,.8); put('syrkha.growl',a+1.5,.7,.1); put('syrkha.death',a+1.75,.6,.1,1.05,.3,stop=1.7); put('creature.dragon_de_jade.breath',a+1.6,.4,-.7,1.,stop=1.5); put('creature.dragon_de_jade.bite',a+2.1,.5,.4,.95)
# shot 5
a=13.6; put('creature.dragon_de_jade.warn',a+.05,.25,-.5); put('varkhun.wing',a+.45,.55,0,.7,.4); put('varkhun.wing',a+1.05,.8,0,.7,.4); put('creature.dragon_de_jade.hurt',a+1.25,.6,-.1,.8,.4)
put('varkhun.quake',TI-.03,1.2,0,.8,.3); put('varkhun.quake',TI+.02,.9,0,.55,.3); put('creature.korvath.seisme',TI,.8,0,.75,.3); F.add(TI,noise(2.2,900,60,.7)*np.exp(-np.arange(int(2.2*SR))/SR*2.)[:,None],1.4,0,.3)
for i in range(22): put('creature.chef_des_legions.pierre',TI+.55+g.random()*1.25,.12+.16*g.random(),g.random()*1.6-.8,.7+.5*g.random())
put('varkhun.growl',TI+.75,.5,0,.8); put('varkhun.roar',TI+1.28,1.25,0,.88,.45); put('varkhun.roar',TI+1.31,.7,0,.62,.45)
def env_(pts): return np.interp(np.arange(int(END*SR))/SR,[p[0] for p in pts],[p[1] for p in pts])[:,None]
fld=bus(F,1.8,5200,.4); print('champ',np.abs(fld).max())
duck=env_([(0,.75),(2.2,.75),(3.6,.8),(4.5,.62),(7.6,.62),(10.1,.7),(10.3,.95),(13.45,.9),(13.6,.7),(TI-.12,.75),(TI-.1,.15),(TI-.02,.15),(TI,1.35),(TI+.6,1.2),(TI+1.2,.8),(TI+1.4,.65),(END,.6)])
y=mus[:int(END*SR)]*duck*.36+fld[:int(END*SR)]*.62; pk=np.percentile(np.abs(y),99.93); print('pic',pk); y=np.tanh(y/pk*1.15)*.9; y*=env_([(0,0),(.03,1),(18.8,1),(18.85,.8),(END-.05,0),(END,0)])
import wave; w=wave.open(sys.argv[3],'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(y,-1,1)*32767).astype('<i2').tobytes()); w.close(); print('absents',MISS); print('ok',len(y)/SR,np.sqrt((y**2).mean()))
