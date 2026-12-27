"""Music and sounds of the whole battle. python son.py <cinema_music.py> <assets> <events.json> <out.wav>"""
import os,sys,re,json,random,subprocess,numpy as np
src=open(sys.argv[1]).read().split('def save(')[0].replace('OUT = sys.argv[1]','OUT = ""'); exec(src.replace('@njit(cache=True)','@njit'))
R=sys.argv[2]+'/'; J=json.load(open(R+'sounds.json')); random.seed(5); EV=json.load(open(sys.argv[3])); C={n:t for n,t,_ in EV['cuts']}; END=EV['cuts'][-1][1]+EV['cuts'][-1][2]+1.6
ALT={'creature.legionnaire_de_ligne.bash': ('creature.garde_rempart.battement', 0.72), 'creature.legionnaire_de_ligne.hurt': ('creature.chef_des_legions.plaques', 1.25), 'creature.legionnaire_de_ligne.death': ('creature.korvath.chute', 1.25), 'creature.legionnaire_de_ligne.fall': ('creature.korvath.chute', 1.3), 'creature.legionnaire_de_ligne.step': ('creature.chef_des_legions.plaques', 1.15), 'creature.legionnaire_de_ligne.swing': ('creature.chef_des_legions.lame', 1.2), 'creature.briseur_ecarlate.heavy': ('creature.korvath.choc', 1.15), 'creature.briseur_ecarlate.swing': ('creature.korvath.taille', 1.15), 'creature.briseur_ecarlate.hurt': ('creature.chef_des_legions.plaques', 1.0), 'creature.briseur_ecarlate.fall': ('creature.korvath.chute', 1.1), 'creature.briseur_ecarlate.death': ('creature.korvath.chute', 1.05), 'creature.briseur_ecarlate.roar': ('creature.korvath.fureur', 1.15), 'creature.titan_de_korvath.alert': ('varkhun.growl', 1.35), 'creature.titan_de_korvath.step': ('varkhun.step', 1.0), 'creature.titan_de_korvath.slam': ('creature.golem_de_selenite.fracas', 0.8), 'creature.titan_de_korvath.impact': ('creature.korvath.choc', 0.75), 'creature.titan_de_korvath.swing': ('creature.korvath.taille', 0.75), 'creature.titan_de_korvath.death': ('creature.korvath.chute', 0.75), 'creature.graveur_des_sceaux.seal': ('creature.ysmera.garde', 0.8), 'creature.graveur_des_sceaux.cast': ('creature.ysmera.appel', 0.7), 'creature.graveur_des_sceaux.beam': ('creature.ysmera.rayon', 0.85), 'creature.graveur_des_sceaux.death': ('creature.ysmera.rupture', 0.8), 'creature.aiguilleur_de_sang.cast': ('creature.ysmera.tintement', 0.7), 'creature.aiguilleur_de_sang.needle': ('creature.ysmera.lame', 1.3), 'creature.aiguilleur_de_sang.blink': ('creature.ysmera.souffle', 1.3), 'creature.aiguilleur_de_sang.death': ('creature.ysmera.rupture', 1.1), 'creature.cavalier_de_bronze.gallop': ('creature.garde_cavalier.pas', 0.85), 'creature.valcorne.step': ('creature.garde_cavalier.pas', 1.1), 'creature.cavalier_de_bronze.charge': ('creature.korvath.charge', 1.2), 'creature.cavalier_de_bronze.thrust': ('creature.garde_lancier.touche', 0.8), 'creature.cavalier_de_bronze.hurt': ('creature.korvath.chute', 1.2), 'creature.valcorne.warn': ('creature.valcorne.call', 1.2), 'creature.valcorne.hurt': ('creature.valcorne.call', 0.85), 'creature.tusker.impact': ('creature.korvath.choc', 0.85), 'creature.tusker.charge': ('varkhun.growl', 1.5), 'creature.tusker.grunt': ('varkhun.growl', 1.6), 'creature.molosse_de_garde_de_korvath.alert': ('syrkha.growl', 1.25), 'creature.molosse_de_garde_de_korvath.breath': ('syrkha.fire', 1.4), 'creature.garde_rempart.hurt': ('creature.garde_rempart.touche', 0.75), 'creature.garde_lancier.hurt': ('creature.garde_lancier.touche', 0.8), 'creature.garde_archer.hurt': ('creature.garde_archer.touche', 0.8), 'creature.legionnaire_de_ligne.ambient': ('creature.chef_des_legions.plaques', 0.9),'titan':('varkhun.step',.9),'hurt':('creature.chef_des_legions.plaques',1.2),'jade.warn':('varkhun.roar',1.38),'jade.hurt':('varkhun.death',1.45),'jade.bite':('varkhun.bite',1.1),'jade.wings':('varkhun.wing',1.25),'jade.breath':('varkhun.flame',1.5)}
MISS=set(); CACHE={}
def smp(k,rate=1.):
    if k in ALT and not any(os.path.exists(R+'sounds/'+(q if isinstance(q,str) else q['name']).split(':')[-1]+'.ogg') for q in J.get(k,{'sounds':[]})['sounds']): k,q=ALT[k]; rate*=q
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
MK=EV['marks']; HS=[EV['marks']['coup%d'%k] for k in range(4) if 'coup%d'%k in EV['marks']]; HC=HS.pop()       # the strokes of the Chief, in the time of the film
# I. face to face: one low note, a heart, a far horn; each host has its own voice
c=lambda n,q=0.: C[n]+q
M.add(0,low(26,C[6]-.6,2.5,1.),.40,0,.2); M.add(0,pad(38,12.,3.,1.5,900),.32,0,.4); M.add(2.4,pad(45,10.,3.,1.2,1000),.22,.2,.4)
B=60/72.
for i in range(24):
    t=.9+i*B
    if t<C[6]-.4: boom(t,(.42+.02*i)*(1. if i%2==0 else .6),44)
horn(2.2,((0,50,.7),(.8,57,1.4),(2.3,55,.5),(2.85,53,1.2)),.28,1100)
for n,k in ((50,-.2),(57,.2),(62,0)): M.add(c(2),pad(n,3.7,.5,.8,1400),.24,k,.45)
horn(c(2,.3),((0,62,.9),(1.,65,.5),(1.5,69,1.6)),.32,1700,False); [snare(c(2)+i*.21,.08+.004*i,.3) for i in range(17)]
for n,k in ((62,-.3),(69,.3),(74,0)): M.add(c(3,.2),choir(n,3.5,.8,.9,.5),.26,k,.7)
for i,n in enumerate((74,81,86,81,77,84,89,86,81,77)): M.add(c(3,.35+.32*i),bell(n,2.4,.2),.10,(-1)**i*.5,.8)
chord(c(4),(38,39,45),3.4,.44,1200,.2); [tom(c(4)+i*.31,.30+.02*i,(-1)**i*.4,70) for i in range(11)]; horn(c(4,.5),((0,38,.9),(.95,39,.8),(1.8,41,1.3)),.46,1400,False)
chord(c(5),(37,44,49),3.8,.42,1300,.3); [boom(c(5,.75+.24*i),.7+.06*i,40) for i in range(5)]; M.add(c(5,.5),choir(49,3.2,.8,.6,.3),.34,-.2,.7); M.add(c(5,.5),choir(56,3.2,.8,.6,.3),.30,.2,.7); rise(c(5,1.6),c(6)-.05,.35)
# II. the volleys, the riders, the charge
B=60/140.; march(c(6),c(9)-.05,B,.62,True); saw(c(6),c(9),B/2,(50,50,53,50,55,53,50,49),.15,1800)
for a,l,ns in ((c(6),2.5,(38,45,50,53)),(c(7),1.55,(39,46,51,54)),(c(7,1.6),1.5,(41,48,53,57)),(c(8),1.6,(37,44,49,53)),(c(8,1.6),1.6,(36,43,48,52))): chord(a,ns,l,.40,1700)
rise(c(6),c(6,.98),.35); boom(c(6,.98),1.); horn(c(6,1.),((0,69,1.4),),.36,2100); [boom(c(7,q),.8,46) for q in (1.30,1.62,1.86,2.1,2.3)]
B=60/160.; march(c(9),c(12)+.55,B,.86,True); saw(c(9),c(12)+.6,B/2,(50,50,51,50,53,51,50,48),.19,2000); chord(c(9),(38,45,50),1.25,.46,1700); impact(c(9,1.32),.9,26); chord(c(9,2.),(34,41,46,53),1.2,.46,1800); chord(c(10),(39,46,51,55),2.4,.48,2000); horn(c(10,.1),((0,62,.55),(.6,69,.7),(1.35,67,.3),(1.7,70,.7)),.42,2300); chord(c(11),(37,44,49,52),1.2,.5,1700); chord(c(11,1.2),(36,43,48,51),1.7,.55,2000); rise(c(10,1.2),c(12,.60),.6)
for i in range(18): snare(c(12)-.32+i*.05,.10+.012*i)
IM=c(12,.64); impact(IM,1.2,26)
for n,k in ((62,-.3),(69,.3)): M.add(IM+.25,choir(n,2.4,.5,1.2,.7),.34,k,.7)
M.add(IM+.25,low(26,2.4,.2,.8),.4,0,.2)
# III. the Vale holds: its theme, over the drums
B=60/132.; T0=c(13); E3=c(18,2.5); march(T0,E3,B,.72,True); saw(T0,E3,B/2,(50,57,50,55,50,53,52,53),.14,1800); P=((38,45,50,53),(34,41,46,53),(36,43,48,55),(38,45,50,57),(41,48,53,57),(36,43,48,52),(34,41,46,50),(33,40,45,49)); k=0; t=T0
while t<E3-.3: chord(t,P[k%8],min(3.8*B,E3-t),.36,1600); t+=4*B; k+=1
TH=((0,62,1.5),(1.5,69,2.),(3.5,67,.5),(4,65,1.),(5,64,1.),(6,65,1.),(7,62,1.),(8,60,1.5),(9.5,67,2.),(11.5,65,.5),(12,69,3.5)); T2=((0,69,1.5),(1.5,72,1.5),(3,70,1.),(4,67,1.5),(5.5,64,1.),(6.5,67,1.5),(8,65,1.),(9,62,1.),(10,58,1.5),(12,69,1.),(13,70,1.),(14,72,2.))
horn(T0,[(q*B,n,l*B*.92) for q,n,l in TH],.40,2100); horn(T0+16*B,[(q*B,n,l*B*.92) for q,n,l in T2],.44,2300); U0=T0+32*B; horn(U0,[(q*B,n,l*B*.92) for q,n,l in TH if U0+q*B<E3-.6],.50,2500)
for q,n in ((16,62),(16,69),(20,64),(20,67),(24,62),(24,65),(32,62),(32,69),(32,74),(36,58),(36,65),(36,70),(40,60),(40,67),(40,72)):
    if T0+q*B<E3-1: M.add(T0+q*B,choir(n,4*B+.4,.2,.6,.7),.26,(n-65)/8,.6)
impact(c(15,3.05),.7,26); boom(c(16,.83),1.,38); boom(c(16,1.68),1.,38); boom(c(16,2.96),1.2,36)
# IV. wings: the scarlet ones
chord(c(18,2.45),(39,46,51,54),1.6,.5,1500); rise(c(18,2.6),c(19,1.05),.5); X1=c(19,1.05); impact(X1,.95,25); B=60/144.; march(X1,c(22)-.05,B,.82,True); saw(X1,c(22),B/2,(49,49,50,49,52,50,49,46),.19,2000)
t=X1; k=0; P=((37,44,49,52),(36,43,48,51),(34,41,46,49),(33,40,45,51))
while t<c(22)-.3: chord(t,P[k%4],min(4*B,c(22)-t),.46,1800); t+=4*B; k+=1
impact(c(20,.98),1.15,25); boom(c(20,2.45),1.,40); rise(c(20,2.3),c(20,3.1),.4)
# the jade ones answer
B=60/138.; J_=((0,(50,57,62,66),1.7),(1.75,(55,62,67,71),1.7),(3.5,(52,59,64,67),1.7),(5.25,(57,64,69,73),1.6),(7.0,(50,57,62,66),1.7),(8.7,(55,62,67,71),1.4),(10.1,(45,52,57,61),1.2)); EJ=c(25)
for a,ns,l in J_:
    if c(22,a)<EJ-.2: chord(c(22,a),ns,l,.44,2300,.04,.4,True); boom(c(22,a),.95)
march(c(22),EJ,B,.66,True); saw(c(23),EJ,B/4,(62,65,69,65,62,64,67,64),.12,2400); horn(c(23,.95),((0,74,1.3),(1.35,72,.6),(2.,69,1.6)),.46,2700)
boom(c(22,1.32),1.05,44); impact(c(22,2.12),1.,26); impact(c(23,1.0),.8,26)
# Varkhun
t=C[25]; TI=MK['mord']; TP=MK['pose']; TS=MK['secoue']; TJ=MK['jette']; TE=MK['ecrase']; TR=MK['rugit']; M.add(t,low(25,TI-t+.3,.3,.1),.55,0,.3); rise(t+.2,TI-.08,.7,120,5200); impact(TI,1.45,25); M.add(TI+.1,low(25,TP-TI+.2,.1,.2),.5,0,.3); impact(TP,1.35,24)
for i,a in enumerate((0.,.35,.67,.97)): boom(TS+.10+a,.9,40); chord(TS+.10+a,((37,38,44),(37,43,49),(38,44,50),(39,45,51))[i],.42,.46,1700+250*i,.03,.2)
rise(TJ-.5,TJ+.02,.45); impact(TE,.95,26); [M.add(TR+.05,brass(n,2.6,.05,1.,1700),g_,k,.5) for n,g_,k in ((25,.6,-.2),(32,.5,.2),(37,.44,0))]; boom(TR+.05,1.1,38)
B=60/100.; march(c(26),c(28)-.05,B/2,.85,True); saw(c(26),c(28),B/4,(49,49,52,49,50,49,46,49),.2,2100); chord(c(26),(37,44,49,53),1.7,.5,1900); chord(c(26,1.7),(36,43,48,51),1.7,.5,1900); chord(c(27),(34,41,46,49),1.5,.5,1900); impact(c(27,1.13),1.3,25)
# V. Korvath: the steps are the drum
t=C[28]; M.add(t-.1,low(24,7.,.4,.8),.42,0,.2); M.add(t,pad(36,6.6,1.5,1.,800),.30,0,.4)
for x in EV['ev']:
    if x[1]=='pas' and x[0]<C[30]: boom(x[0],1.15,38); M.add(x[0],brass(24,.8,.02,.4,900),.42,0,.4); tom(x[0]+.02,.4,0,60)
chord(c(29,.2),(36,43,48),1.6,.34,1100,.4); chord(c(29,1.9),(37,44,49),1.8,.44,1400,.3)
B=60/112.; march(c(30),c(32,1.5),B,.9,True); saw(c(30),c(32,1.6),B/2,(48,48,49,48,51,49,48,43),.2,1900); KK=((c(30),1.5,(36,43,48,51)),(c(30,1.5),1.4,(37,44,49,52)),(c(30,2.9),1.4,(34,41,46,50)),(c(31),.9,(36,43,48,51)),(c(31,.9),1.5,(39,46,51,54)),(c(31,2.4),1.2,(37,44,49,52)),(c(32),1.5,(38,45,50,53))); [chord(a,ns,l,.5,1800) for a,l,ns in KK]
horn(c(30,1.5),((0,48,.9),(.95,51,.45),(1.45,49,1.2)),.5,1700); boom(c(30,1.6),1.2,36); boom(c(31,1.15),1.2,36); boom(c(31,1.7),1.1,36); rise(c(32,.5),c(32,1.70),.5); impact(c(32,1.74),1.45,24)
# VI. Ysmera: the air stops
t=C[33]; M.add(t-.4,pad(50,5.,1.6,1.,1500,.2),.20,-.2,.6); M.add(t-.2,choir(74,4.8,1.4,1.2,.15,.1),.26,-.3,.8); M.add(t+.6,choir(75,4.,1.4,1.,.15,.1),.20,.35,.8); M.add(t+1.8,choir(81,2.9,1.,1.,.1,.1),.20,.1,.8)
for i,(q,n) in enumerate(((.3,86),(1.,81),(1.7,87),(2.3,82),(2.9,86),(3.4,89),(3.9,81))): M.add(t+q,bell(n,3.4,.2),.13,(-1)**i*.5,.8)
t=C[34]; B=.42; [boom(t+.62+i*B,.7+.05*i,42) for i in range(7)]; saw(t+.4,c(35),B/4,(62,63,62,68,62,63,69,63),.12,2100)
for n in (50,56,62): M.add(t+.55,choir(n+12,3.1,.4,.5,.6),.30,(n-56)/8,.6); M.add(t+.55,brass(n-12,2.9,.4,.5,1500),.3,(56-n)/8,.4)
impact(t+3.28,.8,26); t=C[35]; rise(t,t+.76,.4); impact(t+.80,1.,26); saw(t+.8,t+3.5,B/4,(62,68,63,69,62,68,65,71),.15,2400)
for a,ns in ((.8,(38,44,50,56)),(1.62,(39,45,51,57)),(2.5,(41,47,53,59))): chord(t+a,ns,.95,.5,1900+300*a,.05,.35,True)
boom(t+1.62,1.2,38); t=C[36]
for i in range(17): boom(t+.72+i*.135,.42+.03*i,44+i%3*6)
for a,ns in ((0.,(38,44,50,56)),(1.1,(39,45,51,57)),(2.2,(41,47,53,59))): chord(t+a,ns,1.1,.5,1700+300*a,.05,.35,True)
# VII. the Chief
t=C[37]; M.add(t-.1,low(26,5.2,.1,.6),.5,0,.2); B=4.8/8
for i in range(8): boom(t+i*B,1.05 if i%2==0 else .6,40); snare(t+i*B+B/2,.22); [snare(t+i*B+B*.75+j*.05,.10) for j in range(3)]
for a,ns in ((0,(38,45,50,53)),(2,(37,44,49,53)),(4,(34,41,46,50)),(6,(36,43,48,51))): chord(t+a*B,ns,2*B*.95,.52,1600,.05,.4,True)
CH=((0,50,1.8),(2,56,.9),(3,55,.9),(4,53,1.8),(6,51,1.9)); horn(t,[(q*B,n,l*B) for q,n,l in CH],.5,1700)
t=C[38]; B=60/168.; march(t,HC-.35,B,.85,True); saw(t,HC-.2,B/2,(50,53,50,56,50,53,55,53),.2,2200); k=0
while t+k*4*B<HC-.6: chord(t+k*4*B,((38,45,50),(37,44,49),(39,46,51),(41,48,53))[k%4],3.8*B,.46,1900+100*k); k+=1
for h in HS: boom(h,1.25,40); boom(h+.03,.8,56); M.add(h,brass(38,.9,.01,.5,2200),.5,0,.4); M.add(h,brass(44,.9,.01,.5,2200),.36,.2,.4)
rise(HC-1.2,HC-.04,.6); impact(HC,1.5,26); M.add(HC+.03,noise(1.9,3800,90,.8)*(1-ramp(int(1.9*SR),.6)),.5,0,.5); M.add(HC+.2,choir(62,1.5,.3,.7,.3),.28,0,.7); M.add(HC+.2,choir(68,1.5,.3,.7,.3),.24,0,.7)
t=C[39]; M.add(t-.3,low(26,5.4,.5,.5),.5,0,.3); M.add(t,pad(38,5.2,.8,.5,900),.34,0,.4); M.add(t+.2,choir(50,4.6,1.2,.6,.1),.3,-.2,.6); M.add(t+1.,choir(56,3.8,1.4,.6,.15),.3,.2,.6); boom(t+.35,.8,38); boom(t+.95,.9,38)
for i,n in enumerate((50,53,56,59,62,65,68,71)): M.add(t+1.0+i*.24,brass(n,.5,.02,.3,1500),.20+.02*i,(-1)**i*.4,.4)
boom(t+2.9,1.1,36); rise(t+3.4,c(40)-.02,.35); t=C[40]; [boom(t+q,.8+.2*i,38) for i,q in enumerate((0.,.7,1.4,2.0,2.4))]; M.add(t,low(25,2.8,.1,.1),.5,0,.3); chord(t+.1,(37,38,44),2.5,.36,1100,.6); rise(t+.9,c(41,.52),.7,140,6000)
t=C[41]; impact(t+.55,1.4,25); B=60/132.; march(t+.55,c(43)-.4,B,.9,True); saw(t+.55,c(43)-.4,B/2,(49,50,49,55,49,50,52,50),.2,2300)
for a,ns in ((.55,(37,44,49,53)),(2.4,(38,44,50,56)),(4.4,(39,46,51,54)),(6.2,(41,47,53,59))): chord(t+a,ns,1.8,.54,2000,.05,.4,True)
horn(t+.6,((0,61,1.6),(1.7,67,.8),(2.6,66,1.),(3.7,64,1.7),(5.5,62,1.8)),.5,2300)
# VIII. those who are left: the theme again, slowly, almost alone
t=C[43]; B=60/72.; M.add(t,pad(38,4.6,1.,1.2,1100),.32,0,.5); M.add(t+.2,pad(50,4.3,1.,1.2,1300),.28,-.2,.5); M.add(t+.3,pad(57,4.2,1.,1.,1500),.24,.2,.5); M.add(C[44]-.3,pad(34,4.,.8,1.,1100),.34,0,.5); M.add(C[44]-.2,pad(53,3.9,.8,1.,1500),.28,.2,.5); M.add(C[44]-.2,pad(58,3.9,.8,1.,1500),.24,-.2,.5)
SL=((0,62,1.5),(1.5,69,2.),(3.5,67,.5),(4,65,1.),(5,64,1.),(6,65,1.),(7,62,1.6)); horn(t+.3,[(q*B,n,l*B*.98) for q,n,l in SL],.34,1300,False)
for i in range(9): boom(t+i*B,.34 if i%2 else .5,44)
t=C[45]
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
VH=['creature.garde_rempart.hurt','creature.garde_lancier.hurt','creature.garde_rempart.touche','creature.garde_rempart.battement','creature.garde_lancier.touche']
for t,k,d,p in EV['ev']:          # every blow that is seen is heard, by its distance
    v=min(1.,3.6/(d+1.))
    if k=='choc':
        if v<.16 and g.random()<.72 or t-last<.035 and v<.5: continue
        last=t; put(g.choice(steel),t-.02,.62*v,p*.8,.85+.32*g.random(),.12+.2*(1-v))
    elif k in('tir_val','tir_leg','tir_mage','tir_sceau','arbalete'):
        if v<.12 and g.random()<.8: continue
        q=dict(tir_val='creature.garde_archer.tir',tir_leg='creature.aiguilleur_de_sang.needle',tir_mage='creature.garde_prismiste.geode',tir_sceau='creature.graveur_des_sceaux.seal',arbalete='creature.garde_archer.tir')[k]; put(q,t,.5*v,p*.8,(.72 if k=='arbalete' else .9)+.25*g.random(),.15+.2*(1-v))
    elif k=='projete_val' and g.random()<.6: put(g.choice(['creature.garde_lancier.mouvement','creature.garde_eclaireuse.elan','creature.garde_rempart.battement','creature.garde_eclaireuse.atterri']),t,.5*v,p*.8,.8+.3*g.random())
    elif k=='projete_legion' and g.random()<.7: put(g.choice(['creature.chef_des_legions.plaques','creature.korvath.chute','creature.chef_des_legions.reception']),t,.5*v,p*.8,1.05+.3*g.random())
def crowd(t0,t1,g_,n):            # feet and iron of the many
    for i in range(int(n*(t1-t0))): put(g.choice(['creature.garde_lancier.step','creature.garde_rempart.step','creature.garde_archer.step','creature.chef_des_legions.plaques','creature.garde_lancier.mouvement','creature.gardien_espadon.run_step']),t0+g.random()*(t1-t0),g_*(.5+.7*g.random()),g.random()*1.6-.8,.8+.4*g.random(),.2)
L_=['creature.legionnaire_de_ligne.swing','creature.legionnaire_de_ligne.bash','creature.briseur_ecarlate.swing']; hum=lambda t0,t1,g_: (F.add(t0,noise(t1-t0,180,420,.7,40)[:int((t1-t0)*SR)]*np.minimum(1,np.minimum(np.arange(int((t1-t0)*SR))/(.3*SR),(int((t1-t0)*SR)-np.arange(int((t1-t0)*SR)))/(.3*SR)))[:,None],g_,0,.2))
def blast(t,g_=1.,f=900): F.add(t,noise(2.,f,60,.7)*np.exp(-np.arange(int(2.*SR))/SR*2.)[:,None],g_,0,.3)
def many(k,t0,t1,n,g_,r=(.85,1.15),pan=.8,**kw): [put(g.choice(k) if isinstance(k,list) else k,t0+g.random()*(t1-t0),g_*(.6+.6*g.random()),(g.random()*2-1)*pan,r[0]+(r[1]-r[0])*g.random(),**kw) for _ in range(n)]
# I
wind(0,C[6],.22); crowd(1.,C[6],.11,7); [put('val.fanion',q,.3,p) for q,p in ((.6,-.4),(5.2,.2),(7.1,-.3),(14.,.3))]; put('creature.valcorne.call',2.6,.3,-.5); put('val.cor',C[2]+.5,.5,-.3,1.,.45); put('creature.gardien_espadon.levee',C[2]+.8,.4,-.1); crowd(C[2],C[3],.16,9)
t=C[3]; [put('creature.garde_prismiste.pages',t+.35+.16*i,.35,-.6+.15*i,.9+.2*g.random()) for i in range(8)]; put('creature.garde_prismiste.elan',t+.9,.55,-.1); put('creature.garde_soigneuse.aura',t+1.0,.5,.2); [put('creature.golem_de_selenite.step',t+q,.55,-.3+.2*i,.85) for i,q in enumerate((1.3,1.9,2.5,3.1))]
t=C[4]; [put('creature.legionnaire_de_ligne.step',t+.1+.1*i,.3,g.random()-.5,.8) for i in range(20)]; put('creature.titan_de_korvath.alert',t+1.0,.7,.3,.9,.35); put('creature.molosse_de_garde_de_korvath.alert',t+.7,.55,-.3,.95); put('creature.vigie_des_cretes.bell',t+.1,.4,.5,.8,.4); fire(t,C[6],.16)
t=C[5]; [put('creature.graveur_des_sceaux.seal',t+.70+.24*i,.6,.5-.25*i,.85+.06*i,.3) for i in range(5)]; put('creature.graveur_des_sceaux.cast',t+.4,.6,.2,.8,.4); put('creature.aiguilleur_de_sang.cast',t+1.7,.45,.4); put('creature.tusker.grunt',t+1.5,.7,.6,.9,.3); put('creature.vigie_des_cretes.alarm',t+2.2,.6,.3,.9,.45)
# II
t=C[6]; many('creature.garde_archer.tension',t+.1,t+.8,10,.22); [put('creature.garde_archer.tir',t+.93+.03*i+.02*g.random(),.32,-.7+.045*i,.8+.35*g.random()) for i in range(32)]; [put('creature.garde_prismiste.geode',t+1.0+.06*i,.35,-.5+.15*i,1.1) for i in range(6)]
t=C[7]; many('creature.garde_archer.touche',t+.1,t+1.9,26,.3,(.8,1.3)); put('creature.legionnaire_de_ligne.bash',t+.2,.6,.1,.8); many('creature.legionnaire_de_ligne.bash',t+.15,t+.6,9,.35)
for i,q in enumerate((1.30,1.62,1.86,2.1,2.3)): put('creature.garde_prismiste.geode',t+q-.03,.7,.1-.1*i,.85); put('creature.garde_prismiste.verre',t+q,.7,.1-.1*i,.75); put('varkhun.burst',t+q,.45,0,1.3); many(['creature.legionnaire_de_ligne.fall','creature.briseur_ecarlate.fall'],t+q+.3,t+q+.9,3,.4)
t=C[8]; hum(t-.05,C[9],.10); [put('creature.garde_prismiste.verre',t+.35+.085*i,.22,g.random()-.5,1.1+.5*g.random()) for i in range(26)]; many('creature.aiguilleur_de_sang.needle',t,t+2.8,14,.3); put('creature.graveur_des_sceaux.beam',t+.85,.8,.5,.9,.25); put('creature.graveur_des_sceaux.beam',t+1.28,.7,.3,1.05,.25); put('creature.garde_prismiste.brume',t+.05,.6,-.2)
t=C[9]; many(['creature.cavalier_de_bronze.gallop','creature.garde_cavalier.pas','creature.valcorne.step'],t-.1,t+3.1,46,.42); put('creature.tusker.charge',t+.3,.8,.4,.9); put('creature.valcorne.warn',t+.15,.6,-.5); put('creature.cavalier_de_bronze.charge',t+.5,.7,.5)
for q in (1.32,1.4,1.5,1.62,1.8): put('creature.tusker.impact',t+q,.8,g.random()-.5,.85+.2*g.random(),.25); put('creature.cavalier_de_bronze.thrust',t+q,.6,g.random()-.5); put(g.choice(steel),t+q,.7,g.random()-.5,.7)
blast(t+1.34,.7); put('creature.valcorne.hurt',t+1.9,.5,-.2); [put('creature.cavalier_de_bronze.hurt',t+q,v,p,r,.3) for q,v,p,r in ((1.45,.8,.2,1.05),(1.75,.6,-.3,.9),(2.15,.75,.35,1.1),(2.7,.5,.1,.95))]; [put('creature.molosse_de_garde_de_korvath.leap',t+q,.55,p,.95+.1*i,.2) for i,(q,p) in enumerate(((.35,.3),(.7,.1),(1.05,-.1)))]; [put('creature.molosse_de_garde_de_korvath.bite',t+q,.65,p,.95,.2) for q,p in ((1.38,0.),(1.95,.2),(2.6,-.2))]
crowd(C[10],C[12]+.5,.36,30); wind(C[10],C[12]+.6,.2,500,900); [put('creature.golem_de_selenite.step',C[10]+.3*i,.45,-.3) for i in range(8)]; put('val.cor',C[10],.7,-.2,1.05,.4); put('creature.briseur_ecarlate.roar',C[11]+.05,.8,.1,.9,.3); put('creature.legionnaire_de_ligne.ambient',C[11]+.4,.4,.3); [put('creature.titan_de_korvath.step',C[11]+.25+.45*i,.6,.2) for i in range(5)]; put('creature.molosse_de_garde_de_korvath.breath',C[11]+1.,.5,.3); put('creature.tusker.charge',C[11]+.5,.6,0.)
for i in range(26): put(g.choice(steel),IM-.04+.02*i+g.random()*.05,.5,g.random()*1.4-.7,.6+.3*g.random(),.3)
put('creature.korvath.seisme',IM-.02,.7,0,1.1,.3); blast(IM,.9)
# III
crowd(C[13],C[18]+2.4,.20,16); wind(C[12]+1.,C[18]+2.5,.14); many(L_,C[13],C[18]+2.2,40,.16); many('creature.garde_archer.tir',C[13],C[18],34,.13); many('creature.aiguilleur_de_sang.needle',C[13],C[18],20,.12)
t=C[14]
for q in (.62,1.58,2.52,3.45): [put(k,t+q-.03+.03*i,.62,-.4+.2*i,.8+.2*g.random(),.2) for i,k in enumerate(['creature.garde_rempart.garde','creature.legionnaire_de_ligne.bash','creature.garde_rempart.garde','creature.briseur_ecarlate.heavy'])]
for q in (1.05,2.0,2.95): [put('creature.garde_lancier.mouvement',t+q-.12+.03*i,.5,-.5+.3*i,.9+.2*g.random()) for i in range(3)]; [put('creature.garde_lancier.touche',t+q+.03*i,.6,-.4+.3*i,.85+.2*g.random()) for i in range(3)]; put('creature.legionnaire_de_ligne.hurt',t+q+.05,.5,.2)
t=C[15]; put('creature.graveur_des_sceaux.beam',t+.02,.9,.6,.9,.25); put('creature.garde_prismiste.beam',t+.05,1.,-.6,.95,.25); put('creature.graveur_des_sceaux.beam',t+1.5,.8,.5,.8,.25); put('creature.garde_prismiste.beam',t+1.5,.9,-.5,1.1,.25); hum(t+.1,t+3.05,.35); put('creature.aiguilleur_de_sang.blink',t+.5,.8,0.); put('creature.aiguilleur_de_sang.needle',t+.95,.7,-.4); put('creature.garde_eclaireuse.elan',t+1.2,.6,-.5); put('creature.garde_eclaireuse.dague',t+1.5,.9,-.3); put('creature.aiguilleur_de_sang.death',t+1.56,.7,-.2); put('creature.garde_prismiste.geode',t+3.02,1.,.3,.75,.3); put('varkhun.burst',t+3.05,.8,.3,.9); put('creature.graveur_des_sceaux.death',t+3.15,.7,.5); blast(t+3.05,.8)
t=C[16]; put('creature.golem_de_selenite.hurt',t+.8,.8,-.1,.8); put('creature.titan_de_korvath.swing',t+.6,.8,.1); put('creature.titan_de_korvath.impact',t+.82,1.,0,.85); put('creature.golem_de_selenite.revers',t+1.25,.8,0); put('creature.korvath.choc',t+1.67,.9,.1,.8); put('creature.golem_de_selenite.soulever',t+2.1,.6,0); put('creature.golem_de_selenite.fracas',t+2.94,1.1,.1,.85); put('creature.titan_de_korvath.death',t+3.05,.8,.3,.9); [put('creature.golem_de_selenite.fracas',t+q,.35,p,.9) for q,p in ((1.1,-.6),(2.4,.6),(1.9,-.7))]; [put('creature.titan_de_korvath.slam',t+q,.35,p,.9) for q,p in ((.5,.6),(1.5,-.6),(2.8,.7))]
t=C[17]; [put('varkhun.burst',t+.35+4.*((k*.618)%1),.32,(k%2)*.8-.4,1.+.3*g.random(),.35) for k in range(13)]; [put('creature.garde_prismiste.beam' if k%2 else 'creature.graveur_des_sceaux.beam',t+.15+.5*(k%5)+.1*g.random(),.3,.5-(k%2),1.,.4,stop=1.2) for k in range(9)]; many(steel,t,t+5.1,40,.16,send=.4); put('val.cor',t+.3,.35,-.6,1.,.6); put('creature.vigie_des_cretes.alarm',t+2.4,.3,.6,1.,.6)
t=C[18]; [put(k,t+q,v,p) for k,q,v,p in (('creature.gardien_espadon.taille_1',.28,.8,-.1),('creature.gardien_espadon.taille_2',1.5,.9,0),('creature.gardien_gantelets.direct',1.05,.9,-.1),('creature.gardien_gantelets.uppercut',2.05,.9,.1),('creature.briseur_ecarlate.death',1.75,.6,.2),('creature.legionnaire_de_ligne.death',.5,.5,.1))]; put('syrkha.cry',t+2.45,.8,.3,.9,.45); put('syrkha.wing',t+2.8,.6,.3); put('syrkha.wing',t+3.3,.7,.1)
# IV
t=C[19]; put('syrkha.swoop',t+.1,.7,0,.9); put('syrkha.inhale',t+.45,.7); put('syrkha.fire',t+1.02,1.,-.05,1.,.2); put('syrkha.fire',t+1.15,.75,.1,.72,.2); fire(t+1.05,t+3.3,1.)
for i in range(16): u=i/15; put('syrkha.burst',t+1.1+u*1.95,.14+.45*u**2,g.random()*.8-.4,.7+.25*g.random(),stop=1.2)
put('syrkha.wing',t+2.8,.8,0,.8); put('syrkha.wing',t+3.3,.6,0,.85); put('varkhun.burst',t+3.05,.75,0,.8); fire(t+3.2,t+4.3,.5); many(['creature.garde_lancier.hurt','creature.garde_rempart.hurt','creature.garde_archer.hurt'],t+1.4,t+3.2,9,.4)
t=C[20]; put('syrkha.swoop',t+.1,.9,.2,.8); put('syrkha.land',t+.92,1.2,0,.8,.3); put('varkhun.quake',t+.95,.9,0,.95,.3); blast(t+.98,1.); put('syrkha.growl',t+1.4,.6,0,.85); put('syrkha.gust',t+2.2,.9,-.3,.85); put('syrkha.sting',t+2.4,1.,.2,.8); put('varkhun.sweep',t+2.35,.9,0,1.1); many(['creature.garde_lancier.hurt','creature.garde_rempart.battement','creature.garde_rempart.touche'],t+1.,t+1.5,8,.45); many(['creature.garde_lancier.hurt','creature.garde_rempart.battement'],t+2.5,t+3.1,8,.45); put('syrkha.inhale',t+2.75,.7); put('syrkha.fire',t+3.02,1.,0,.95,.2); fire(t+3.05,t+3.9,1.1)
t=C[21]; [put('syrkha.wing',t+.1+i*.85,.5,-.2,.9) for i in range(4)]; put('syrkha.fire',t+.52,.95,.2,.95,.2); fire(t+.55,t+2.6,.9); fire(t,t+3.2,.3); [put('syrkha.burst',t+.75+i*.24,.24,g.random()*.6-.6,.75,stop=1.) for i in range(8)]; crowd(t,t+3.,.12,8)
t=C[22]; put('syrkha.fire',t+.02,1.,.2,1.,.25,stop=1.5); fire(t,t+1.35,.9); fire(t+1.3,t+3.6,.35); put('jade.warn',t+.30,1.,-.3,.95,.4); put('jade.wings',t+.55,.6,-.3); put('jade.wings',t+.95,.7,-.2); put('jade.bite',t+1.28,1.,-.1,.85,.25); put('creature.chef_des_legions.reception',t+1.32,1.,0,.75,.3); blast(t+1.33,.6); put('syrkha.cry',t+1.40,1.,.1,.9,.35); put('syrkha.growl',t+1.75,.6,.1); [put('syrkha.wing',t+1.5+.2*i,.5,-.1+.1*(-1)**i,1.15) for i in range(4)]
put('varkhun.quake',t+2.10,1.05,0,.95,.3); put('creature.korvath.seisme',t+2.12,.8,0,.85,.3); blast(t+2.12,1.1); put('syrkha.death',t+2.25,.7,.1,1.05,.3,stop=1.5); [put('creature.chef_des_legions.pierre',t+2.15+g.random()*1.25,.18+.2*g.random(),g.random()*1.4-.7,.7+.5*g.random()) for _ in range(18)]; many(VH,t+2.15,t+3.3,14,.45); many(steel,t+2.15,t+3.2,12,.4); many('creature.garde_rempart.battement',t+2.2,t+3.3,8,.35)
t=C[23]; put('jade.warn',t+.0,1.,0,.8,.4); put('jade.wings',t+.3,.7,0,.8); put('jade.breath',t+.9,1.2,0,.85,.25); put('jade.breath',t+1.6,1.,.1,.75,.25); [put('creature.garde_prismiste.geode',t+1.05+.1*i,.25+.025*i,g.random()*.8-.4,.65+.25*g.random(),.25) for i in range(20)]; [put('creature.garde_prismiste.verre',t+1.08+.2*i,.35+.03*i,g.random()*.8-.4,.6) for i in range(10)]; many(['creature.legionnaire_de_ligne.fall','creature.briseur_ecarlate.hurt','creature.legionnaire_de_ligne.hurt'],t+1.3,t+3.4,16,.42); blast(t+2.95,.6); put('jade.wings',t+3.0,.9,0,.75)
t=C[24]; [put('jade.wings',t+.05+.55*i,.55,-.1,1.05) for i in range(6)]; put('syrkha.cry',t+.05,.6,-.4,1.1,.3); put('syrkha.fire',t+.5,.9,-.25,1.1,.2,stop=1.6); fire(t+.55,t+2.,.8); wind(t,t+3.6,.32,700,1500); put('syrkha.gust',t+1.0,.7,0); put('jade.breath',t+1.72,1.,.4,1.,.2,stop=1.5); put('jade.warn',t+1.6,.5,.5,1.05,.3); put('syrkha.death',t+2.25,.85,.1,1.,.35)
t=C[25]; put('jade.warn',t+.02,1.,-.4,.95,.4); put('jade.wings',t+.15,.6,-.4); put('varkhun.wing',t+.25,.7,.4,.7,.4); put('jade.breath',t+.2,1.,-.3,.9,.3,stop=TI-t-.15); put('varkhun.wing',t+.85,1.,.2,.7,.4)
put('varkhun.bite' if 'varkhun.bite' in J else 'syrkha.bite',TI-.04,1.35,0,.62,.3); put('jade.bite',TI-.02,1.1,0,.6,.3); put('creature.chef_des_legions.reception',TI,1.05,0,.65,.3); blast(TI,1.); put('jade.hurt',TI+.06,1.2,-.1,.8,.45); put('creature.garde_prismiste.verre',TI+.03,.9,0,.6,.4)
put('varkhun.quake',TP-.03,1.25,0,.8,.3); put('varkhun.quake',TP+.02,.95,0,.55,.3); put('creature.korvath.seisme',TP,.85,0,.75,.3); blast(TP,1.4)
for i in range(22): put('creature.chef_des_legions.pierre',TP+.3+g.random()*1.1,.12+.16*g.random(),g.random()*1.6-.8,.7+.5*g.random())
put('varkhun.growl',TS-.25,1.,0,.75,.3); [(put('creature.chef_des_legions.reception',TS+.10+a,.75,(-1)**i*.4,.8+.05*i,.25),put('jade.wings',TS+.05+a,.7,(-1)**i*.5,1.1),put('creature.garde_prismiste.verre',TS+.12+a,.45,(-1)**i*.4,.8+.1*i,.3)) for i,a in enumerate((0.,.35,.67,.97))]; put('jade.hurt',TS+.45,.7,0,.68,.4)
put('syrkha.gust',TJ,1.,-.2,.7,.3); put('jade.wings',TJ+.05,.7,-.4,.8); put('creature.korvath.seisme',TE,.95,-.5,.95,.3); put('varkhun.quake',TE,.8,-.5,1.05,.3); blast(TE,1.1); many('creature.chef_des_legions.pierre',TE,TE+.9,16,.3); many(VH,TE,TE+.8,10,.4)
put('varkhun.roar',TR+.05,1.3,0,.88,.45); put('varkhun.roar',TR+.08,.75,0,.62,.45); fire(TP+.4,C[26],.3)
t=C[26]; put('varkhun.charge',t+.0,.7,0,1.); put('varkhun.flame',t+.5,1.2,.2,.9,.25); put('varkhun.flame',t+.55,.8,-.1,.65,.25); fire(t+.55,t+3.3,1.35); crowd(t,t+2.,.26,16); [put('varkhun.burst',t+.8+.21*i,.35+.03*i,.8-.16*i,.8+.2*g.random(),stop=1.3) for i in range(10)]; many(['creature.garde_lancier.hurt','creature.garde_archer.hurt','creature.garde_rempart.hurt'],t+.8,t+2.8,12,.4)
t=C[27]; put('varkhun.growl',t+.0,.6,.1,.8); put('varkhun.roar',t+.05,.7,.1,.95,.3,stop=1.); put('varkhun.quake',t+1.09,1.3,0,.8,.3); put('varkhun.quake',t+1.13,.9,0,.6,.3); blast(t+1.13,1.3); many(['creature.garde_rempart.battement','creature.garde_lancier.hurt','creature.garde_rempart.touche','creature.garde_lancier.touche'],t+1.1,t+2.1,30,.42); put('varkhun.growl',t+2.1,.8,0,.8)
# V
fire(C[28],C[33]+.3,.24); wind(C[28],C[33]+.2,.16,200,400)
for x,k,d,p in EV['ev']:
    if k=='pas' and x<C[30]: put('creature.korvath.marche',x-.03,1.05,p*.4,.9,.35); put('titan',x-.02,.6,0,.62,.3); put('creature.chef_des_legions.plaques',x+.1,.3,.1,.8)
    elif k=='pas': put('creature.chef_des_legions.step',x-.03,1.,0,.85,.35); put('titan',x-.02,.45,0,.7,.3); put('creature.chef_des_legions.plaques',x+.08,.35,0,.9)
put('creature.korvath.defi',C[29]+1.5,.6,.1,.9,.35); crowd(C[29]+.2,C[29]+3.6,.14,6)

t=C[30]; put('creature.korvath.lancer',t+.2,.9,.1,1.,.25); put('creature.korvath.fureur',t+.15,.6,.2,.95,.3); put('creature.korvath.tourbillon',t+1.45,1.1,0,.9,.3); blast(t+1.7,.7); many(VH,t+1.7,t+3.2,30,.5); put('creature.korvath.rappel',t+2.75,.9,-.2,1.,.3); put('creature.korvath.tourbillon',t+2.9,.8,-.2,1.15,.2); put('creature.korvath.choc',t+3.72,1.1,.1,.85,.25)
t=C[31]; put('creature.korvath.rotation',t+.45,1.1,0,1.,.25); put('creature.korvath.tourbillon',t+.75,1.1,0,.85,.25); put('creature.korvath.tourbillon',t+1.5,1.,0,.95,.25); many(VH,t+.9,t+2.7,40,.5); [put('creature.korvath.choc',t+q,.6,p,.9+.2*g.random()) for q,p in ((1.,.4),(1.3,-.4),(1.65,.4),(2.,-.4),(2.3,.2))]; put('creature.korvath.folie',t+2.6,.6,0,.9,.3); crowd(t+1.,t+3.6,.2,10)
t=C[32]; put('creature.golem_de_selenite.step',t+.2,.6,-.4); put('creature.golem_de_selenite.step',t+.7,.7,-.3); put('creature.korvath.remontee',t+.45,.7,.2); put('creature.korvath.seisme',t+1.68,1.3,.1,.85,.35); put('varkhun.quake',t+1.72,.9,0,.8,.3); put('creature.golem_de_selenite.death',t+1.8,1.,-.2,.85,.35); put('creature.garde_prismiste.verre',t+1.78,.8,-.2,.7); blast(t+1.74,1.); [put('creature.chef_des_legions.pierre',t+2.1+g.random()*1.7,.16+.16*g.random(),g.random()*1.6-.8,.7+.4*g.random()) for i in range(16)]
# VI
wind(C[33],C[34]+1.2,.10,240,420,.5); t=C[33]; put('creature.ysmera.souffle',t+.1,.5,0,.8,.6); put('creature.ysmera.ascension',t+.5,.45,0,.8,.5,stop=3.4); [put('creature.garde_archer.tir',t+1.95+.045*i,.35,-.5+.12*i,.9+.2*g.random(),.4) for i in range(9)]; put('creature.ysmera.bouclier',t+2.55,.7,0,1.,.6); [put('creature.ysmera.tintement',t+2.5+.06*i,.3,-.6+.13*i,.9+.4*g.random(),.7) for i in range(9)]
t=C[34]; put('creature.ysmera.chaines',t+.45,1.1,0,1.,.35); [put('creature.ysmera.tintement',t+1.02+.1*i,.4,-.7+.28*i,.7+.1*i,.4) for i in range(6)]; [put('creature.garde_rempart.battement',t+1.05+.1*i,.4,-.7+.28*i,.8) for i in range(6)]; [put('creature.korvath.chute',t+3.36+.1*i-.05,.6,-.7+.28*i,1.1) for i in range(5)]; put('creature.ysmera.lame',t+2.9,.6,0,.8); fire(t,C[37],.22)
t=C[35]; put('creature.ysmera.appel',t+.05,.7,.2,1.,.5); put('creature.ysmera.rayon',t+.70,1.3,.1,.9,.3); put('creature.ysmera.rayon',t+1.6,1.,-.1,1.1,.3); hum(t+.78,t+3.35,.5); fire(t+.8,t+3.6,.8); put('creature.garde_prismiste.verre',t+1.60,1.2,0,.6,.4); put('creature.garde_prismiste.geode',t+1.62,1.,0,.7,.4); put('creature.ysmera.rupture',t+1.62,.9,0,1.,.4); [put('varkhun.burst',t+.85+.22*i,.35,.4-.09*i,1.1+.2*g.random(),stop=1.1) for i in range(11)]; many(VH,t+1.,t+3.3,18,.4)
t=C[36]; put('creature.ysmera.eclipse',t-.3,.7,.2,1.,.4,stop=3.4); [put('varkhun.burst',t+.70+.135*i,.45+.02*i,g.random()*1.4-.7,.9+.3*g.random(),.25,stop=1.4) for i in range(17)]; [put('syrkha.burst',t+.71+.135*i,.4,g.random()*1.4-.7,1.2,.2,stop=.9) for i in range(17)]; crowd(t,t+3.2,.28,20); fire(t+.8,t+3.5,.6)
# VII
t=C[37]; fire(t-.1,t+5.,.28); [put('creature.chef_des_legions.plaques',t+.25+.45*i,.16,(-1)**i*.6,.9) for i in range(10)]; put('creature.chef_des_legions.dragon',t+3.3,.6,.3,.8,.35); put('creature.chef_des_legions.souffle',t+.9,.4,0,.8,.3); many('creature.legionnaire_de_ligne.step',t,t+3.,18,.25)
for q in range(12): put('varkhun.burst',HC+.08+.055*q,.75-.03*q,-.05-.05*q,.85-.02*q,.35,stop=1.5)
put('varkhun.quake',HC,1.1,0,.75,.35); put('creature.korvath.seisme',HC+.02,1.,0,.7,.35); fire(HC+.05,C[39]+.1,1.1); many('creature.chef_des_legions.pierre',HC+.1,HC+1.5,24,.35)
t=C[38]; crowd(t,t+4.,.3,18); put('creature.chef_des_legions.armement',t+.1,.8,0,.9); fire(t,C[39],.26)
for i,h in enumerate(HS):
  if h<HC-.1: put('syrkha.gust',h+.03,1.1,0,.6,.4); put('varkhun.burst',h+.04,.8,(-1)**i*.2,.7,.4); blast(h+.02,.9); put('creature.korvath.tourbillon',h+.05,.9,0,.7,.35); many(VH,h+.05,h+.9,22,.55); many('creature.garde_rempart.battement',h+.08,h+.9,10,.4); many(steel,h+.05,h+.8,12,.4)
  put('creature.chef_des_legions.taille',h-.09,1.15,(-1)**i*.2,.85+.08*i,.3); put('creature.chef_des_legions.lame',h-.02,.9,0,.8,.3); put('varkhun.burst',h,.35,0,1.3); many(VH,h,h+.35,6,.5); many(['creature.gardien_espadon.levee','creature.garde_lancier.mouvement'],h-.4,h-.1,2,.4)
put('creature.chef_des_legions.salve',HC-.9,.6,0,.7,.3); put('creature.chef_des_legions.taille',HC-.08,1.35,0,.7,.4); put('creature.chef_des_legions.taille',HC-.04,.9,.1,.5,.4); put('creature.chef_des_legions.foudre',HC,.9,0,.8,.4); put('creature.chef_des_legions.faille',HC+.1,.6,0,.6,.4); [put('creature.garde_rempart.touche',HC+.02+.05*i,.45,-.7+.2*i,.55,.5) for i in range(9)]; blast(HC,.9)
t=C[39]; put('creature.chef_des_legions.lame',t+.2,.7,-.2,.8,.3); put('creature.korvath.choc',t+.57,.9,-.2,1.,.35); put('creature.chef_des_legions.pierre',t+.62,.6,-.2,.8,.3); put('creature.chef_des_legions.souffle',t+.1,.5,0,.75,.35); put('creature.chef_des_legions.dragon',t+.75,1.,.3,.8,.4); put('syrkha.growl',t+.8,.5,.3,.7,.3); [put('creature.chef_des_legions.plaques',t+1.+.14*i,.40,.5-.1*i,.7+.05*i,.2) for i in range(13)]; [put('syrkha.step',t+1.0+.17*i,.30,.4-.08*i,1.2) for i in range(11)]; put('syrkha.mantle',t+1.05,.7,.1,.8,.3); put('syrkha.bite',t+2.84,1.,-.2,.75,.3); put('creature.chef_des_legions.armement',t+2.9,.9,-.2,.75,.3); put('syrkha.growl',t+3.3,.8,-.2,.6,.4); put('syrkha.inhale',t+3.7,.9,-.2,.7,.3); fire(t+3.5,C[40]+.1,.35); fire(t,t+4.9,.16)
t=C[40]; put('syrkha.growl',t+.1,.7,.2,.55,.3); many('creature.garde_rempart.battement',t+.2,t+1.2,8,.22); put('syrkha.inhale',t+1.2,1.,.1,.6,.3); put('syrkha.inhale',t+2.0,1.,.1,.8,.3); fire(t+.9,t+2.85,.5); put('creature.garde_rempart.garde',t+.6,.4,-.3)
t=C[41]; put('syrkha.fire',t+.5,1.3,.1,.8,.25); put('varkhun.flame',t+.5,1.2,-.1,.95,.25); put('varkhun.flame',t+1.9,1.,-.2,.8,.25); blast(t+.55,.9); fire(t+.5,t+4.4,1.4); [put('varkhun.burst',t+.8+.2*i,.35+.02*i,-.6+.06*i,.75+.3*g.random(),stop=1.3) for i in range(16)]; many(VH,t+.9,t+3.9,30,.4)
t=C[42]; put('syrkha.fire',t+.1,1.1,.2,.7,.35); put('varkhun.flame',t+.1,1.,0,.8,.35); fire(t,t+3.7,1.3); [put('varkhun.burst',t+.3+.2*i,.35,-.5+.07*i,.65+.3*g.random(),.35,stop=1.5) for i in range(15)]; crowd(t,t+3.5,.22,16); many(VH,t+.4,t+3.2,20,.28,send=.35)
# VIII
t=C[43]; put('val.cor',t+.05,.7,-.4,.86,.6); fire(t-.1,C[45]+7.,.34); crowd(t,t+3.8,.24,14); put('creature.garde_soigneuse.soin',t+.9,.4,.1); put('creature.valcorne.call',t+1.8,.3,.2,.9); put('syrkha.cry',t+2.2,.3,.6,.9,.5); [put('creature.golem_de_selenite.step',t+.4+.6*i,.4,-.3) for i in range(6)]
t=C[44]; crowd(t,t+3.,.2,8); put('creature.gardien_espadon.sceau',t+1.45,.45,-.2); put('val.cor',C[45]-.1,.34,-.6,.8,.7)
t=C[45]; crowd(t,t+3.,.13,8); put('varkhun.growl',t+1.9,.5,0,.8,.4); put('varkhun.roar',t+2.95,1.,0,.8,.55); put('varkhun.roar',t+3.,.6,0,.55,.55); wind(t+3.,t+9.,.22,300,600,1.); put('val.clochette',t+6.1,.3,-.3,.8,.7)
def env_(p): return np.interp(np.arange(int(END*SR))/SR,[a for a,_ in p],[b for _,b in p])[:,None]
fld=bus(F,1.8,5200,.4); N=int(END*SR)
S=lambda t,b,a,h=.45:[(t-.12,b),(t-.10,.18),(t-.02,.18),(t,1.4),(t+h,1.2),(t+h+.9,a)]      # a hole just before the blow
duck=env_([(0,.9),(C[6],.86)]+S(IM,.95,.8)+[(C[13]+.1,.84),(C[18]+2.4,.74),(C[19]+.9,.7),(C[22]-.1,.72),(C[22]+.1,.92),(C[25]-.2,.9),(C[25],.7)]+S(MK['mord'],.75,.85,.25)+[(MK['pose'],1.1),(MK['pose']+.7,.72),(MK['jette'],.8),(MK['rugit']+.1,.72)]+[(C[28],.85),(C[30],.9)]+S(C[32]+1.74,.85,.8)+[(C[33],1.),(C[34],.9),(C[37]-.1,.9),(C[37]+.1,1.05)]+S(HC,.95,.95)+[(C[39],.95),(C[40],.85),(C[41]+.3,.7),(C[43]-.3,.75),(C[43],1.1),(END,1.15)])
y=mus[:N]*duck*.36+fld[:N]*env_([(0,.95),(C[6],.85),(C[12]+.6,.72),(C[43],.62),(C[45]+2.4,.55),(C[45]+3.,.85),(END,.7)])*.62; 
def tilt(x):          # less mud, more edge
    X=np.fft.rfft(x,axis=0); f=np.fft.rfftfreq(len(x),1/SR)+1e-3; g=10**((-4.5/(1+(f/110)**2)+3.2/(1+(2600/f)**2)-1.5*np.exp(-(np.log2(f/280)/.7)**2))/20); return np.fft.irfft(X*g[:,None],len(x),axis=0)
y=tilt(y); pk=np.percentile(np.abs(y),99.93); print('pic',pk); y=np.tanh(y/pk*1.12)*.9; y*=env_([(0,0),(.6,1),(END-2.6,1),(END-.1,0),(END,0)])
import wave; w=wave.open(sys.argv[4],'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(y,-1,1)*32767).astype('<i2').tobytes()); w.close(); print('absents',MISS); print('ok',len(y)/SR)
for i in range(0,int(END),4): q=y[i*SR:(i+4)*SR]; print(i,round(20*np.log10(np.sqrt((q**2).mean())+1e-6),1),end=' | ')
