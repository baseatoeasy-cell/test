"""Music and sounds of the whole battle. python son.py <cinema_music.py> <assets> <events.json> <out.wav>"""
import os,sys,re,json,random,subprocess,numpy as np
src=open(sys.argv[1]).read().split('def save(')[0].replace('OUT = sys.argv[1]','OUT = ""'); exec(src.replace('@njit(cache=True)','@njit'))
R=sys.argv[2]+'/'; J=json.load(open(R+'sounds.json')); random.seed(5); EV=json.load(open(sys.argv[3])); C={n:t for n,t,_ in EV['cuts']}; END=EV['cuts'][-1][1]+EV['cuts'][-1][2]+1.6
ALT={'titan':('varkhun.step',.9),'hurt':('creature.chef_des_legions.plaques',1.2),'jade.warn':('varkhun.roar',1.38),'jade.hurt':('varkhun.death',1.45),'jade.bite':('varkhun.bite',1.1),'jade.wings':('varkhun.wing',1.25),'jade.breath':('varkhun.flame',1.5)}
MISS=set(); CACHE={}
def smp(k,rate=1.):
    if k in ALT: k,q=ALT[k]; rate*=q
    L=[q if isinstance(q,str) else q['name'] for q in J.get(k,{'sounds':[]})['sounds']]; L=[q for q in L if os.path.exists(R+'sounds/'+q.split(':')[-1]+'.ogg')]
    if not L: MISS.add(k); return np.zeros((10,2))
    f=random.choice(L)
    if f not in CACHE: x=np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',R+'sounds/'+f.split(':')[-1]+'.ogg','-f','f32le','-ac','2','-ar','44100','-'],capture_output=True).stdout,np.float32).reshape(-1,2).astype(float); CACHE[f]=x/max(np.abs(x).max(),1e-3)
    x=CACHE[f]
    if rate!=1: n=int(len(x)/rate); i=np.arange(n)*rate; x=np.stack([np.interp(i,np.arange(len(x)),x[:,c]) for c in (0,1)],1)
    return x
def bus(m,decay,bright,k):
    n=int(decay*1.2*SR); t=np.arange(n)/SR; ir=np.zeros((n,2))
    for c in range(2): ir[:,c]=lp(rng.standard_normal(n),700+(bright-700)*np.exp(-t*4/decay),.7)*np.exp(-6.9*t/decay)*np.minimum(1,t/.02)
    ir/=np.sqrt((ir**2).sum(0)); N=1<<int(np.ceil(np.log2(m.n+n))); w=np.fft.irfft(np.fft.rfft(m.wet,N,axis=0)*np.fft.rfft(ir,N,axis=0),N,axis=0)[:m.n]; y=m.dry+w*k
    for c in range(2): y[:,c]=hp1(y[:,c],32.)
    return y
def ramp(n,p=2.): return np.linspace(0,1,n)[:,None]**p
# ===================================================================== the score
M=Mix(END)
def boom(t,g=1.,f=46): M.add(t,drum(f,2.4,.5),g*.95,0,.35)
def tom(t,g=.5,p=0.,f=88): M.add(t,drum(f,.75,.35),g,p,.3)
def snare(t,g=.2,p=0.): n=int(.22*SR); x=np.stack([lp(rng.standard_normal(n),np.full(n,5200.),.7) for _ in range(2)],1)*np.exp(-np.arange(n)/SR*22)[:,None]; M.add(t,x,g*.7,p,.35)
def chord(t,ns,l,g=.3,b=1300,a=.08,r=.5,voice=False):
    for n in ns:
        M.add(t,brass(n,l+r*.6,a,r,b),g*.62,(n-50)/22,.42)
        if voice: M.add(t,choir(n+12,l+r,max(.12,a),r+.3,.5),g*.55,(50-n)/20,.6)
def horn(t,ns,g=.42,b=1500,oct=True):
    """ns: (seconds from t, note, length)"""
    for q,n,l in ns:
        M.add(t+q,brass(n,l+.35,.05,.35,b),g,-.12,.5); M.add(t+q,brass(n,l+.35,.07,.4,b*.8),g*.7,.22,.5)
        if oct: M.add(t+q,brass(n-12,l+.3,.06,.35,b*.7),g*.55,0,.4)
def saw(t0,t1,beat,pat,g=.15,b=1700):
    i=0; t=t0
    while t<t1-.02: M.add(t,brass(pat[i%len(pat)],beat*.9,.01,.10,b),g*(1.25 if i%4==0 else 1.),.28 if i%2 else -.28,.22); t+=beat; i+=1
def march(t0,t1,beat,g=.6,double=False):
    i=0; t=t0
    while t<t1-.05:
        if i%4 in(0,3): boom(t,g*(1. if i%4==0 else .65))
        tom(t+beat/2,g*.42,.4*(-1)**i,96 if i%2 else 78)
        if double: tom(t+beat*.25,g*.3,.5,120); tom(t+beat*.75,g*.3,-.5,120); snare(t+beat/2,g*.30,.2)
        t+=beat; i+=1
def rise(t0,t1,g=.4,f0=160,f1=6500): n=int((t1-t0)*SR); M.add(t0,noise(t1-t0,f0,f1,.8,120)[:n]*ramp(n,2.3),g,0,.3)
def impact(t,g=1.,root=26): boom(t,1.4*g,36); boom(t+.02,1.*g,54); [M.add(t,brass(n,3.,.02,1.6,1400),.5*g,(n-root-7)/12,.5) for n in(root,root+7,root+12)]
# I. face to face: one low note, a heart, a far horn
M.add(0,low(26,12.2,2.5,1.),.40,0,.2); M.add(0,pad(38,12.,3.,1.5,900),.32,0,.4); M.add(2.4,pad(45,9.6,3.,1.2,1000),.22,.2,.4); M.add(5.,pad(50,7.2,2.,1.,1200),.22,-.2,.4); M.add(8.4,pad(51,3.6,1.,.6,1300),.26,.1,.4)
for t,g in ((1.,.5),(1.35,.32),(3.,.5),(3.35,.32),(5.,.6),(5.35,.4),(6.4,.62),(6.75,.42),(7.8,.7),(8.15,.45),(9.,.75),(9.35,.5),(10.1,.8),(10.4,.55),(11.,.85),(11.25,.6)): boom(t,g,44)
horn(5.1,((0,50,.5),(.55,57,1.1),(1.75,55,.4),(2.2,53,.9)),.26,1100); horn(8.7,((0,38,1.),(1.05,39,.9),(2.05,38,.9)),.42,1300,False)
# the charge
B=60/152.; march(11.8,16.9,B,.8,True); saw(11.8,17.,B/2,(50,50,51,50,53,51,50,48),.19,1900); chord(11.8,(38,45,50),2.1,.4,1500); chord(14.,(39,46,51),1.5,.45,1700); chord(15.5,(41,48,53),1.4,.55,2000); rise(14.6,17.02,.55)
for i in range(16): snare(16.2+i*.05,.10+.012*i)
impact(17.04,1.15,26); M.add(17.3,choir(62,2.3,.5,1.2,.7),.34,-.3,.7); M.add(17.3,choir(69,2.3,.5,1.2,.7),.30,.3,.7); M.add(17.3,low(26,2.2,.2,.8),.4,0,.2)
# II. the Vale holds: its theme, over the drums
B=60/132.; T0=19.6; march(T0,34.0,B,.72,True); saw(T0,34.0,B/2,(50,57,50,55,50,53,52,53),.15,1800)
for a,ns in ((0,(38,45,50,53)),(4,(34,41,46,53)),(8,(36,43,48,55)),(12,(38,45,50,57)),(16,(41,48,53,57)),(20,(36,43,48,52)),(24,(34,41,46,50)),(28,(33,40,45,49))): chord(T0+a*B,ns,3.8*B,.36,1600)
TH=((0,62,1.5),(1.5,69,2.),(3.5,67,.5),(4,65,1.),(5,64,1.),(6,65,1.),(7,62,1.),(8,60,1.5),(9.5,67,2.),(11.5,65,.5),(12,69,3.5)); horn(T0,[(q*B,n,l*B*.92) for q,n,l in TH],.40,2100); horn(T0+16*B,[(q*B,n+0,l*B*.92) for q,n,l in ((0,69,1.5),(1.5,72,1.5),(3,70,1.),(4,67,1.5),(5.5,64,1.),(6.5,67,1.5),(8,65,1.),(9,62,1.),(10,58,1.5))],.44,2300)
for q,n in ((16,62),(16,69),(20,64),(20,67),(24,62),(24,65)): M.add(T0+q*B,choir(n,4*B+.4,.2,.6,.7),.24,(n-65)/6,.6)
# III. wings: the scarlet ones
chord(32.9,(39,46,51,54),1.6,.5,1500); rise(33.2,35.05,.5); impact(35.05,.9,25); B=60/144.; march(35.05,41.3,B,.8,True); saw(35.05,41.3,B/2,(49,49,50,49,52,50,49,46),.19,2000)
for a,b,ns in ((35.05,2.,(37,44,49,52)),(37.1,1.1,(36,43,48,51)),(38.2,1.7,(34,41,46,49)),(39.9,1.4,(33,40,45,51))): chord(a,ns,b,.46,1800)
# the jade ones answer
B=60/138.; 
for a,ns,l in ((41.4,(50,57,62,66),1.25),(42.75,(55,62,67,71),1.0),(43.8,(52,59,64,67),1.1)): chord(a,ns,l,.44,2300,.04,.4,True); boom(a,.95)
march(41.4,48.4,B,.62,True); saw(45.,48.5,B/4,(62,65,69,65,62,64,67,64),.13,2400); chord(45.,(38,45,50,57),1.6,.42,2000); chord(46.7,(43,50,55,59),1.0,.5,2400,.04,.4,True); chord(47.7,(45,52,57,61),.8,.5,2500,.04,.3,True)
# Varkhun
t=C[15]; TI=t+1.75; M.add(t,low(25,1.9,.4,.1),.55,0,.3); rise(t+.25,TI-.08,.7,120,5200); impact(TI,1.5,25); M.add(TI+1.1,brass(25,2.6,.05,1.,1700),.6,-.2,.5); M.add(TI+1.1,brass(32,2.6,.05,1.,1700),.5,.2,.5); M.add(TI+1.1,brass(37,2.6,.05,1.,1600),.44,0,.5); boom(TI+1.1,1.1,38)
B=60/100.; march(54.,57.2,B/2,.85,True); saw(54.,57.3,B/4,(49,49,52,49,50,49,46,49),.2,2100); chord(54.,(37,44,49,53),1.6,.5,1900); chord(55.6,(36,43,48,51),1.7,.5,1900)
# IV. Korvath: the steps are the drum
t=C[17]; M.add(t-.1,low(24,7.2,.4,.8),.42,0,.2); M.add(t,pad(36,7.,1.5,1.,800),.30,0,.4)
for x in EV['ev']:
    if x[1]=='pas' and x[0]<C[19]: boom(x[0],1.15,38); M.add(x[0],brass(24,.8,.02,.4,900),.42,0,.4); tom(x[0]+.02,.4,0,60)
chord(C[18]+.2,(36,43,48),1.6,.34,1100,.4); chord(C[18]+1.9,(37,44,49),1.8,.44,1400,.3); B=60/92.; march(C[19],C[19]+1.5,B/2,.8); chord(C[19],(38,45,50,53),1.3,.5,1700); rise(C[19]+.5,C[19]+1.70,.5); impact(C[19]+1.74,1.45,24)
# Ysmera: the air stops
t=C[20]; M.add(t-.4,pad(50,5.,1.6,1.,1500,.2),.20,-.2,.6); M.add(t-.2,choir(74,4.8,1.4,1.2,.15,.1),.26,-.3,.8); M.add(t+.6,choir(75,4.,1.4,1.,.15,.1),.20,.35,.8); M.add(t+1.8,choir(81,2.9,1.,1.,.1,.1),.20,.1,.8)
for i,(q,n) in enumerate(((.3,86),(1.,81),(1.7,87),(2.3,82),(2.9,86),(3.4,89),(3.9,81))): M.add(t+q,bell(n,3.4,.2),.13,(-1)**i*.5,.8)
t=C[21]; B=.42; [boom(t+.62+i*B,.7+.05*i,42) for i in range(7)]; saw(t+.4,t+3.3,B/4,(62,63,62,68,62,63,69,63),.12,2100); 
for n in (50,56,62): M.add(t+.55,choir(n+12,3.1,.4,.5,.6),.30,(n-56)/8,.6); M.add(t+.55,brass(n-12,2.9,.4,.5,1500),.3,(56-n)/8,.4)
impact(t+3.28,.8,26); t=C[22]; 
for i in range(17): boom(t+.72+i*.135,.42+.03*i,44+i%3*6)
for a,ns in ((0.,(38,44,50,56)),(1.1,(39,45,51,57)),(2.2,(41,47,53,59))): chord(t+a,ns,1.1,.5,1700+300*a,.05,.35,True)
# the Chief
t=C[23]; M.add(t-.1,low(26,5.4,.1,.6),.5,0,.2); B=5./8
for i in range(8): boom(t+i*B,1.05 if i%2==0 else .6,40); snare(t+i*B+B/2,.22); [snare(t+i*B+B*.75+j*.05,.10) for j in range(3)]
for a,ns in ((0,(38,45,50,53)),(2,(37,44,49,53)),(4,(34,41,46,50)),(6,(36,43,48,51))): chord(t+a*B,ns,2*B*.95,.52,1600,.05,.4,True)
horn(t,[(q*B,n,l*B) for q,n,l in ((0,50,1.8),(2,56,.9),(3,55,.9),(4,53,1.8),(6,51,1.9))],.5,1700)
t=C[24]; B=60/168.; march(t,t+1.75,B,.85,True); saw(t,t+1.9,B/2,(50,53,50,56,50,53,55,53),.2,2200); chord(t,(38,45,50),1.7,.45,2000); rise(t+.6,t+1.98,.6); impact(t+2.02,1.5,26); M.add(t+2.05,noise(2.4,3800,90,.8)*(1-ramp(int(2.4*SR),.6)),.5,0,.5); M.add(t+2.3,choir(62,1.9,.4,.9,.3),.28,0,.7); M.add(t+2.3,choir(68,1.9,.4,.9,.3),.24,0,.7)
t=C[25]; M.add(t-.6,low(26,3.8,.3,.6),.48,0,.3); M.add(t,pad(38,3.,.8,.5,900),.34,0,.4); M.add(t+.2,choir(50,2.6,.8,.7,.1),.3,0,.6); boom(t+.3,.8,38); boom(t+1.6,.9,38)
# V. those who are left: the theme again, slowly, almost alone
t=C[26]; B=60/72.; M.add(t,pad(38,4.6,1.,1.2,1100),.32,0,.5); M.add(t+.2,pad(50,4.3,1.,1.2,1300),.28,-.2,.5); M.add(t+.3,pad(57,4.2,1.,1.,1500),.24,.2,.5); M.add(C[27]-.3,pad(34,4.,.8,1.,1100),.34,0,.5); M.add(C[27]-.2,pad(53,3.9,.8,1.,1500),.28,.2,.5); M.add(C[27]-.2,pad(58,3.9,.8,1.,1500),.24,-.2,.5)
SL=((0,62,1.5),(1.5,69,2.),(3.5,67,.5),(4,65,1.),(5,64,1.),(6,65,1.),(7,62,1.6)); horn(t+.3,[(q*B,n,l*B*.98) for q,n,l in SL],.34,1300,False)
for i in range(9): boom(t+i*B,.34 if i%2 else .5,44)
t=C[28]; 
for a,l,ns in ((-.2,3.0,(43,50,55,58)),(2.7,2.6,(39,46,51,55)),(5.1,3.4,(38,45,50,54))):
    for n in ns: M.add(t+a,pad(n,l+.9,.6,1.1,1500),.26,(n-50)/14,.5); M.add(t+a,choir(n+12,l+.9,.6,1.2,.45),.26,(50-n)/14,.7)
    boom(t+a+.2,.7,40)
horn(t,((.2,67,1.1),(1.35,74,1.6),(3.,72,.6),(3.65,70,.8),(4.5,67,.6),(5.15,66,2.6)),.36,1500,False); M.add(t+2.9,brass(26,2.4,.1,1.2,1300),.4,0,.5); M.add(t+5.,low(26,3.6,.6,2.),.42,0,.3)
mus=bus(M,2.6,4600,.5)
# ===================================================================== the field
F=Mix(END)
def put(k,t,g=.6,p=0.,r=1.,send=.15,stop=None,start=0.):
    x=smp(k,r)[int(start*SR):]
    if stop: x=x[:int(stop*SR)].copy(); n=min(len(x),int(.12*SR)); x[-n:]*=np.linspace(1,0,n)[:,None]
    if t<0: x=x[int(-t*SR):]; t=0
    F.add(t,x*np.array([min(1,1-p),min(1,1+p)]),g,0,send)
def wind(t0,t1,g=.2,f0=300,f1=700,f=.3): n=int((t1-t0)*SR); e=np.minimum(1,np.minimum(np.arange(n)/(f*SR),(n-np.arange(n))/(f*SR)))[:,None]; F.add(t0,noise(t1-t0,f0,f1,.6,60)[:n]*e*(1+.35*np.sin(np.arange(n)/SR*1.7)[:,None]),g,0,.1)
def fire(t0,t1,g=.5):
    n=int((t1-t0)*SR); e=np.minimum(1,np.minimum(np.arange(n)/(.2*SR),(n-np.arange(n))/(.25*SR)))[:,None]; F.add(t0,noise(t1-t0,260,1400,.6)[:n]*e,g*.55,0,.12); F.add(t0,noise(t1-t0,60,150,.9)[:n]*e,g*.6,0,.1)
g=random.Random(3); steel=['creature.garde_rempart.garde','creature.garde_lancier.touche','creature.garde_rempart.epee','creature.garde_eclaireuse.epee','creature.garde_rempart.touche','creature.chef_des_legions.lame','creature.gardien_espadon.taille_1','creature.garde_rempart.battement']
last=-1.
for t,k,d,p in EV['ev']:          # every blow that is seen is heard, by its distance
    v=min(1.,3.6/(d+1.))
    if k=='choc':
        if v<.16 and g.random()<.72 or t-last<.035 and v<.5: continue
        last=t; put(g.choice(steel),t-.02,.62*v,p*.8,.85+.32*g.random(),.12+.2*(1-v))
    elif k=='projete_val' and g.random()<.6: put(g.choice(['creature.garde_lancier.mouvement','creature.garde_eclaireuse.elan','creature.garde_rempart.battement','creature.garde_eclaireuse.atterri']),t,.5*v,p*.8,.8+.3*g.random())
    elif k=='projete_legion' and g.random()<.7: put(g.choice(['creature.chef_des_legions.plaques','creature.korvath.chute','creature.chef_des_legions.reception']),t,.5*v,p*.8,1.05+.3*g.random())
def crowd(t0,t1,g_,n):            # feet and iron of the many
    for i in range(int(n*(t1-t0))): put(g.choice(['creature.garde_lancier.step','creature.garde_rempart.step','creature.garde_archer.step','creature.chef_des_legions.plaques','creature.garde_lancier.mouvement','creature.gardien_espadon.run_step']),t0+g.random()*(t1-t0),g_*(.5+.7*g.random()),g.random()*1.6-.8,.8+.4*g.random(),.2)
wind(0,12.2,.22); crowd(2.,11.6,.10,5); put('val.fanion',.8,.3,-.4); put('val.cor',6.2,.55,-.45,1.,.45); put('creature.vigie_des_cretes.bell',9.4,.5,.5,.8,.4); put('creature.korvath.musique_1',10.1,.0); put('creature.valcorne.call',3.4,.3,-.5); put('syrkha.growl',10.4,.32,.4,.7,.4); put('creature.gardien_espadon.levee',7.2,.4,-.1)
crowd(11.8,16.8,.34,24); wind(11.8,17.,.2,500,900); put('creature.golem_de_selenite.step',12.2,.4,-.3); put('creature.golem_de_selenite.step',13.,.45,-.3); put('titan',14.6,.4,.2,1.2); put('titan',15.4,.5,.2,1.2); put('syrkha.growl',14.3,.5,.1,1.3)
for i in range(16): put(g.choice(steel),17.0+.02*i+g.random()*.05,.5,g.random()*1.4-.7,.6+.3*g.random(),.3)
put('creature.korvath.seisme',17.02,.7,0,1.1,.3); crowd(18.,34.,.20,13); wind(17.,34.,.14)
t=C[8]; 
for i in range(9): put('creature.garde_archer.tension',t+.35+.07*i,.22,-.6+.13*i,.9+.2*g.random())
for i in range(20): put('creature.garde_archer.tir',t+.93+.055*i+.02*g.random(),.34,-.7+.07*i,.85+.3*g.random())
for i,q in enumerate((2.0,2.15,2.35,2.5)): put('creature.garde_prismiste.geode',t+q-.03,.6,.1+.15*i,.9); put('creature.garde_prismiste.verre',t+q,.6,.1+.15*i,.8); put('varkhun.burst',t+q,.4,.2,1.3)
put('creature.garde_prismiste.elan',t+1.4,.4,-.2)
t=C[9]; put('creature.golem_de_selenite.hurt',t+.8,.8,-.1,.8); put('titan',t+.82,1.,0,.8); put('creature.golem_de_selenite.revers',t+1.25,.8,0); put('creature.korvath.choc',t+1.67,.9,.1,.8); put('creature.golem_de_selenite.soulever',t+2.1,.6,0); put('creature.golem_de_selenite.fracas',t+2.94,1.1,.1,.85); put('creature.korvath.chute',t+3.2,.8,.3,.8); put('creature.golem_de_selenite.step',t+.3,.5,-.2); put('syrkha.growl',t+.35,.5,.3,.75)
t=C[10]; [put(k,t+q,v,p) for k,q,v,p in (('creature.gardien_espadon.taille_1',.28,.8,-.1),('creature.gardien_espadon.taille_2',1.5,.9,0),('creature.gardien_gantelets.direct',1.05,.9,-.1),('creature.gardien_gantelets.uppercut',2.05,.9,.1),('creature.korvath.chute',1.75,.6,.2))]; put('syrkha.cry',t+2.45,.8,.3,.9,.45); put('syrkha.wing',t+2.8,.6,.3); put('syrkha.wing',t+3.3,.7,.1)
# the first fire
t=C[11]; put('syrkha.swoop',t+.1,.7,0,.9); put('syrkha.inhale',t+.45,.7); put('syrkha.fire',t+1.02,1.,-.05,1.,.2); put('syrkha.fire',t+1.15,.75,.1,.72,.2); fire(t+1.05,t+3.3,1.)
for i in range(16): u=i/15; put('syrkha.burst',t+1.1+u*1.95,.14+.45*u**2,g.random()*.8-.4,.7+.25*g.random(),stop=1.2)
put('syrkha.wing',t+2.8,.8,0,.8); put('syrkha.wing',t+3.3,.6,0,.85); put('varkhun.burst',t+3.05,.75,0,.8); fire(t+3.2,t+4.3,.5)
t=C[12]; [put('syrkha.wing',t+.1+i*.85,.5,-.2,.9) for i in range(4)]; put('syrkha.fire',t+.52,.95,.2,.95,.2); fire(t+.55,t+2.6,.9); fire(t,t+3.2,.3); [put('syrkha.burst',t+.75+i*.24,.24,g.random()*.6-.6,.75,stop=1.) for i in range(8)]; crowd(t,t+3.,.12,8)
t=C[13]; put('jade.warn',t+.02,.95,-.4,.9,.4); put('jade.wings',t+.3,.5,-.4); put('jade.wings',t+.85,.6,-.3); put('syrkha.cry',t+.5,.5,.5,1.05,.3); put('jade.bite',t+1.3,1.,-.1,.85); put('creature.chef_des_legions.reception',t+1.33,.9,0,.8); put('syrkha.growl',t+1.5,.8,.1); put('syrkha.death',t+1.8,.6,.1,1.05,.3,stop=1.7); put('jade.breath',t+1.75,.4,-.7,1.,stop=1.4); put('jade.bite',t+2.35,.45,.5,.95); [put('syrkha.wing',t+1.6+.33*i,.5,-.1+.1*(-1)**i,1.1) for i in range(6)]; fire(t,t+3.5,.18)
t=C[14]; [put('jade.wings',t+.05+.55*i,.55,-.1,1.05) for i in range(6)]; put('syrkha.cry',t+.05,.6,-.4,1.1,.3); put('syrkha.fire',t+.5,.9,-.25,1.1,.2,stop=1.6); fire(t+.55,t+2.,.8); wind(t,t+3.6,.32,700,1500); put('syrkha.gust',t+1.0,.7,0); put('jade.breath',t+1.72,1.,.4,1.,.2,stop=1.5); put('jade.warn',t+1.6,.5,.5,1.05,.3); put('syrkha.death',t+2.25,.85,.1,1.,.35)
# Varkhun
t=C[15]; TI=t+1.75; put('jade.warn',t+.05,.3,-.5); put('varkhun.wing',t+.45,.6,0,.7,.4); put('varkhun.wing',t+1.05,.9,0,.7,.4); put('jade.hurt',t+1.05,.7,-.1,.8,.4); put('varkhun.quake',TI-.03,1.25,0,.8,.3); put('varkhun.quake',TI+.02,.95,0,.55,.3); put('creature.korvath.seisme',TI,.85,0,.75,.3); F.add(TI,noise(2.2,900,60,.7)*np.exp(-np.arange(int(2.2*SR))/SR*2.)[:,None],1.4,0,.3)
for i in range(22): put('creature.chef_des_legions.pierre',TI+.5+g.random()*1.25,.12+.16*g.random(),g.random()*1.6-.8,.7+.5*g.random())
put('varkhun.growl',TI+.6,.5,0,.8); put('varkhun.roar',TI+1.22,1.3,0,.88,.45); put('varkhun.roar',TI+1.25,.75,0,.62,.45); fire(TI+.4,C[16],.3)
t=C[16]; put('varkhun.charge',t+.0,.7,0,1.); put('varkhun.flame',t+.5,1.2,.2,.9,.25); put('varkhun.flame',t+.55,.8,-.1,.65,.25); fire(t+.55,t+3.3,1.35); crowd(t,t+2.,.26,16); [put('varkhun.burst',t+.8+.21*i,.35+.03*i,.8-.16*i,.8+.2*g.random(),stop=1.3) for i in range(10)]; put('jade.hurt',t+2.4,.3,.5)
# Korvath
fire(C[17],C[20]+.3,.24); wind(C[17],C[20]+.2,.16,200,400); put('creature.garde_lancier.mouvement',C[17]+.6,.3,-.5)
for t,k,d,p in EV['ev']:
    if k=='pas' and t<C[19]: put('creature.korvath.marche',t-.03,1.05,p*.4,.9,.35); put('titan',t-.02,.6,0,.62,.3); put('creature.chef_des_legions.plaques',t+.1,.3,.1,.8)
    elif k=='pas': put('creature.chef_des_legions.step',t-.03,1.,0,.85,.35); put('titan',t-.02,.45,0,.7,.3); put('creature.chef_des_legions.plaques',t+.08,.35,0,.9)
put('creature.korvath.defi',C[18]+1.5,.6,.1,.9,.35); crowd(C[18]+.2,C[18]+3.6,.14,6)
t=C[19]; put('creature.golem_de_selenite.step',t+.2,.6,-.4); put('creature.golem_de_selenite.step',t+.7,.7,-.3); put('creature.korvath.remontee',t+.45,.7,.2); put('creature.korvath.seisme',t+1.68,1.3,.1,.85,.35); put('varkhun.quake',t+1.72,.9,0,.8,.3); put('creature.golem_de_selenite.death',t+1.8,1.,-.2,.85,.35); put('creature.garde_prismiste.verre',t+1.78,.8,-.2,.7); F.add(t+1.74,noise(2.,800,60,.7)*np.exp(-np.arange(int(2.*SR))/SR*2.)[:,None],1.,0,.3); [put('creature.chef_des_legions.pierre',t+2.1+g.random()*1.7,.16+.16*g.random(),g.random()*1.6-.8,.7+.4*g.random()) for i in range(16)]
# Ysmera
wind(C[20],C[21]+1.2,.10,240,420,.5); t=C[20]; put('creature.ysmera.souffle',t+.1,.5,0,.8,.6); put('creature.ysmera.ascension',t+.5,.45,0,.8,.5,stop=3.4); [put('creature.garde_archer.tir',t+1.95+.045*i,.35,-.5+.12*i,.9+.2*g.random(),.4) for i in range(9)]; put('creature.ysmera.bouclier',t+2.55,.7,0,1.,.6); [put('creature.ysmera.tintement',t+2.5+.06*i,.3,-.6+.13*i,.9+.4*g.random(),.7) for i in range(9)]
t=C[21]; put('creature.ysmera.chaines',t+.45,1.1,0,1.,.35); [put('creature.ysmera.tintement',t+1.02+.1*i,.4,-.7+.28*i,.7+.1*i,.4) for i in range(6)]; [put('creature.garde_rempart.battement',t+1.05+.1*i,.4,-.7+.28*i,.8) for i in range(6)]; [put('creature.korvath.chute',t+3.36+.1*i-.05,.6,-.7+.28*i,1.1) for i in range(5)]; put('creature.ysmera.lame',t+2.9,.6,0,.8); fire(t,C[23],.22)
t=C[22]; put('creature.ysmera.eclipse',t-.3,.7,.2,1.,.4,stop=3.4); put('creature.ysmera.rayon',t+.55,.7,.1,1.,.3); [put('varkhun.burst',t+.70+.135*i,.45+.02*i,g.random()*1.4-.7,.9+.3*g.random(),.25,stop=1.4) for i in range(17)]; [put('syrkha.burst',t+.71+.135*i,.4,g.random()*1.4-.7,1.2,.2,stop=.9) for i in range(17)]; crowd(t,t+3.2,.22,14); fire(t+.8,t+3.5,.6)
# the Chief
t=C[23]; fire(t-.1,t+5.1,.28); [put('creature.chef_des_legions.plaques',t+.25+.45*i,.16,(-1)**i*.6,.9) for i in range(10)]; put('creature.chef_des_legions.dragon',t+3.3,.6,.3,.8,.35); put('creature.chef_des_legions.souffle',t+.9,.4,0,.8,.3)
t=C[24]; crowd(t,t+1.7,.3,16); put('creature.chef_des_legions.armement',t+.55,.8,0,.9); put('creature.gardien_espadon.levee',t+1.,.6,-.4); put('creature.chef_des_legions.taille',t+1.93,1.35,0,.7,.4); put('creature.chef_des_legions.taille',t+1.97,.9,.1,.5,.4); put('creature.chef_des_legions.foudre',t+2.,.9,0,.8,.4); put('creature.chef_des_legions.faille',t+2.1,.6,0,.6,.4); [put('creature.garde_rempart.touche',t+2.02+.05*i,.45,-.7+.2*i,.55,.5) for i in range(8)]; [put(g.choice(['creature.korvath.chute','creature.garde_rempart.battement','creature.chef_des_legions.reception']),t+3.4+.12*i,.5,-.7+.2*i,.9,.3) for i in range(8)]; fire(t,C[25]+2.8,.26)
put('creature.chef_des_legions.souffle',C[25]+.5,.7,0,.75,.35); put('creature.chef_des_legions.dragon',C[25]+1.5,.35,.3,.7,.4)
# those who leave
t=C[26]; put('val.cor',t+.05,.7,-.4,.86,.6); fire(t-.1,C[28]+7.,.34); crowd(t,t+3.8,.2,11); put('creature.garde_soigneuse.soin',t+.9,.4,.1); put('creature.valcorne.call',t+1.8,.3,.2,.9); put('syrkha.cry',t+2.2,.3,.6,.9,.5)
t=C[27]; crowd(t,t+3.,.2,8); put('creature.gardien_espadon.sceau',t+1.45,.45,-.2); put('val.cor',C[28]-.1,.34,-.6,.8,.7)
t=C[28]; crowd(t,t+3.,.13,8); put('varkhun.growl',t+1.9,.5,0,.8,.4); put('varkhun.roar',t+2.95,1.,0,.8,.55); put('varkhun.roar',t+3.,.6,0,.55,.55); wind(t+3.,t+9.,.22,300,600,1.); put('val.clochette',t+6.1,.3,-.3,.8,.7)
def env_(p): return np.interp(np.arange(int(END*SR))/SR,[a for a,_ in p],[b for _,b in p])[:,None]
fld=bus(F,1.8,5200,.4); N=int(END*SR)
S=lambda t,b,a,h=.45:[(t-.12,b),(t-.10,.18),(t-.02,.18),(t,1.4),(t+h,1.2),(t+h+.9,a)]      # a hole just before the blow
duck=env_([(0,.9),(11.,.9)]+S(17.04,.95,.8)+[(33.8,.74),(35.,.7),(41.2,.7),(41.5,.92),(48.4,.9),(48.6,.7)]+S(C[15]+1.75,.75,.72)+[(C[17],.85)]+S(C[19]+1.74,.85,.8)+[(C[20],1.),(C[21],.9),(C[23]-.1,.9),(C[23]+.1,1.05)]+S(C[24]+2.02,.95,.95)+[(C[26],1.1),(END,1.15)])
y=mus[:N]*duck*.36+fld[:N]*env_([(0,.9),(11.8,.8),(17,.7),(C[26],.62),(C[28]+2.4,.55),(C[28]+3.,.85),(END,.7)])*.62; 
def tilt(x):          # less mud, more edge
    X=np.fft.rfft(x,axis=0); f=np.fft.rfftfreq(len(x),1/SR)+1e-3; g=10**((-4.5/(1+(f/110)**2)+3.2/(1+(2600/f)**2)-1.5*np.exp(-(np.log2(f/280)/.7)**2))/20); return np.fft.irfft(X*g[:,None],len(x),axis=0)
y=tilt(y); pk=np.percentile(np.abs(y),99.93); print('pic',pk); y=np.tanh(y/pk*1.12)*.9; y*=env_([(0,0),(.6,1),(END-2.6,1),(END-.1,0),(END,0)])
import wave; w=wave.open(sys.argv[4],'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(y,-1,1)*32767).astype('<i2').tobytes()); w.close(); print('absents',MISS); print('ok',len(y)/SR)
for i in range(0,int(END),4): q=y[i*SR:(i+4)*SR]; print(i,round(20*np.log10(np.sqrt((q**2).mean())+1e-6),1),end=' | ')
