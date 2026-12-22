#version 150

// Le liseré utilise fwidth afin de rester lisible sur une cible vue de biais.
uniform vec3 A;
const vec3 eye=vec3(0.);
uniform float time,k,vital,seed;
uniform int K;
in vec2 uv;
in vec3 local;
in vec4 extra;
out vec4 fragColor;
const float tau=6.28318530718;
const vec3 sun=vec3(1.,.616,.128);
const vec3 light=vec3(1.,.886,.493);
const vec3 flame=vec3(1.,.255,.021);
const vec3 red=vec3(1.,.063,.008);
float rnd(vec2 p){
 vec3 q=fract(p.xyx*vec3(.1031,.1030,.0973));
 q+=dot(q,q.yzx+33.33);
 return fract((q.x+q.y)*q.z);
}
float noise2(vec2 p){
 vec2 a=floor(p),f=fract(p); f=f*f*(3.-2.*f);
 return mix(mix(rnd(a),rnd(a+vec2(1,0)),f.x),mix(rnd(a+vec2(0,1)),rnd(a+vec2(1)),f.x),f.y);
}
float stroke(float d,float w){
 return 1.-smoothstep(w,w+max(.0001,fwidth(d)*.883),abs(d));
}
float g(float x){return exp(-abs(x));}
float ring(float x,float r,float w){return stroke(x-r,w);}
vec3 rosette(float a,float r){
 float p=a+time*(K==2?1.463:.491);
 float f=abs(fract(p*12./tau)-.5)*2.;
 float tick=abs(fract((a-time*.14)*72./tau)-.5);
 float linear=ring(r,.86,.0033)+ring(r,.776,.0019)*.81+ring(r,.677,.0022)+.741*ring(r,.652,.0031);
 float glyph=step(tick,.073)*step(.788,r)*step(r,.831+.022*step(.74,cos(24.*(a-time*.14))));
 float inner=.289+.354*pow(abs(cos(p*3.)),2.3);
 float petals=ring(r,inner,.005)+ring(r,inner*.9,.0019);
 float diamond=ring(abs(r-.714)*17.+f*2.7,.76,.072);
 float fire=pow(max(0.,cos(p*12.)),23.)*g((r-.745)*9.1);
 float wave=g(35.*(r-.854))+.64*g(34.*(r-inner));
 return sun*(linear+glyph*.67+diamond+petals*.75)+light*(fire*.81+.29*wave)+flame*.116*g((r-.753)*4.53);
}
void main(){
 float ar=0.,t=time;
 vec3 cc=vec3(0);
 if(K==20||K==24){
    float r=length(uv); if(r>1.) discard;
    float a=atan(uv.y,uv.x);
    float s=a+.76*time;
    float m=noise2(uv*16.+vec2(1.,time*3.));
    float n=noise2(uv*45.+vec2(time,0.));
    if(K==20){
      float y=r+.011*sin(8.*s+1.972*time)+.071*(m-.5)+.026*(n-.5);
      float spikes=pow(.5+.5*cos(s*10.+r*7.),11.);
      float rays=abs(cos(21.*a+time*4.18));
      cc=(seed<.5?red:flame)*1.207*g(11.*(y-.596))*(.8+spikes+rays*.512+n);
      cc+=light*g(73.*(y-.59))*(1.26+sin(28.*s+r*8.));
      cc+=rosette(a,r)*vec3(1.,.839,.77)*1.066;
      cc+=sun*(ring(r,.515,.004)+ring(r,.897,.003)+ring(r,.446+.039*cos(a*7.+time*2.),.004)*.8);
      float shape=abs(fract(a*18./tau-time*.88)-.5);
      cc+=sun*g(84.*(abs(r-.926)*3.73+shape-.299))*(.718+.342*sin(a*6.));
      if(seed>.5){
        ar=(1.-smoothstep(.565,.615,r))*.98;
        cc*=smoothstep(.476,.573,r);
        cc+=red*.37*g(15.*(y-.526));
      }
    }else{
      float rim=r+.159*(m-.5)+.059*(n-.5);
      float streak=.5+.5*cos(7.*a+time*3.+6.2*rim+3.*m);
      cc=red*g(8.*(rim-.69))*(1.162+streak*2.1)+sun*g(34.*(rim-.677))*(.5+streak*1.72);
      cc+=flame*g(13.*(r-.54))*(.2+.67*streak);
      cc+=rosette(a,r)*smoothstep(.451,.833,r)*vec3(1.4,.51,.31);
      ar=(1.-smoothstep(.64,.721,r))*.941;
    }
    cc*=1.-smoothstep(.951,1.,r);
 }else if(K==21){
    float v=.5+.5*uv.y;
    float x=abs(uv.x);
    float d=x-((1.-v)*.702+.234*max(.0,1.-4.*abs(.365-v)));
    if(d>.15)discard;
    cc=red*.479*g(4.*d)+sun*1.61*g(26.*d)+light*1.21*g(28.*x)*smoothstep(.0,.673,v);
    cc+=flame*.27*step(d,0.);
    cc*=smoothstep(.0,.29,v)*(1.-smoothstep(.918,1.,v));
 }else if(K==22||K==26){
    float r=abs(uv.x)+abs(uv.y); if(r>1.)discard;
    cc=(K==22?mix(red,light,extra.y):mix(red,flame,extra.z))*4.3*pow(1.-r,1.3);
    cc*=sin(extra.x*3.141592);
 }else if(K==23){
    float r=length(uv);
    cc=(sun*2.1*g(68.*(r-.808))+red*1.156*g(19.*(r-.809)))*(.742+.206*cos(33.*atan(uv.y,uv.x)));
 }else if(K==25){
    cc=(light*1.95*g(7.7*uv.y)+red*1.7*g(2.6*uv.y)+sun*.35*g(4.*uv.y))*(1.-smoothstep(.75,1.,abs(uv.y))*.14);
 }else if(K==16||K==17){
   vec3 norm=normalize(local);
   float lit=dot(norm,normalize(vec3(.24,.84,-.35)));
   float burn=g(15.*(extra.x-fract(.73*time+seed*3.1)))*.87;
   float x=K==16?.97:1.55;
   float heat=max(.0,1.15-1.6*abs(time-1.53))+.735*step(30.,time)+.35*burn;
   cc=vec3(.261,.031,.037)+vec3(.38,.112,.067)*max(0.,lit);
   cc+=vec3(.794,.171,.021)*pow(abs(lit),6.)+vec3(.985,.49,.103)*pow(abs(extra.z),6.)*.53;
   cc+=x*(.279+heat)*vec3(1.,.087,.012)+(.21+heat)*vec3(.97,.291,.029)*pow(abs(extra.w),6.);
   cc+=vec3(1.,.72,.263)*pow(max(0.,lit),16.);
   ar=1.;
 }else if(K==18){
   cc=uv.x*uv.x*(flame*2.7*g(3.38*uv.y)+red*.69*g(1.72*uv.y)+sun*.06*g(6.*uv.y));
 }else if(K==19){
   ar=.71*(1.-smoothstep(.11,.95,length(uv)));
   cc=vec3(.035,.025,.048)*ar;
 }else if(K==0){
   vec3 n=normalize(local);
   float view=abs(dot(n,normalize(eye-A-k*n)));
   float freq=atan(n.y,n.x);
   float x=asin(clamp(n.z,-1.,1.));
   vec2 si=vec2(1.7*x-3.*t,14.*freq+1.388*sin(x*3.-t*3.)+t*5.);
   float v=noise2(si)+.47*noise2(si*1.76);
   float qi=pow(1.-view,3.);
   float edge=pow(1.-view,12.);
   float bright=pow(v,5.);
   float flow=(.13*bright+.034*v)*smoothstep(-1.6,-.54,x);
   float amp=.65+.35*sin(t*4.-x*5.+sin(freq*4.77));
   float bands=pow(max(0.,cos(5.*freq+2.6*x-t*1.402)),22.);
   cc=light*(.99*edge+.48*bands*bright*amp+.64*g(view*44.))+sun*(.156*qi+flow*(.182+.516*qi)+.031*amp+.013*v);
   cc*=.61+.366*amp;
   ar=.054;
 }else if(K==1||K==2||K==11){
   float r=length(uv);if(r>1.) discard;
   float a=atan(uv.y,uv.x);
   cc=rosette(a,r)*(K==11?.73:1.);
   if(K==2){
    cc+=light*g(7.5*r)*2.403+sun*ring(r,.327,.005);
    cc+=.234*flame*g(r*2.);
   }
   if(K==11)cc*=vec3(1.67,.532,.393);
 }else if(K==3||K==13){
   float r=length(uv);
   if(r>1.) discard;
   float a=atan(uv.y,uv.x);
   float spoke=.72+.13*cos(t*17.+14.*a)+.15*cos(10.*a-9.*t);
   float b=pow(abs(cos(a*3.+t*.489)),61.)*g(r*3.)+pow(abs(cos(a*4.-t*1.077)),57.)*g(r*5.);
   cc=light*(g(r*12./spoke)*6.7+1.48*b+.56*g(95.*uv.y)*g(2.84*uv.x));
   cc+=sun*(.662*g(4.566*r)+.843*g(21.*uv.x)*g(5.2*uv.y));
   cc*=1.-smoothstep(.72,1.,r);
   if(K==13)cc*=vec3(1.,.665,.198);
 }else if(K==4||K==6){
   float u=uv.x;
   float f=noise2(vec2(u*16.-t*17.,uv.y*4.+t*3.7));
   float d=abs(uv.y+.007*(f-.5)+.011*sin(u*42.-t*28.));
   if(K==4){
    float w=(.133-.057*u+.041*f)*(.95+.059*sin(t*28.));
    cc=light*vec3(1.,1.04,1.66)*2.98*stroke(d,.78*w)+light*1.84*g(d*10.)+sun*.53*g(d*4.73);
    cc+=.543*light*g(48.*(d-w))*(.6+f);
   }else{
    float w=(.15+.105*f+.055*sin(u*19.+t*11.))*(.18+.82*(1.-smoothstep(.048,.44,t)));
    d+=.052*(f-.5)+.026*sin(22.*u-4.*t);
    d=abs(d);
    float e=clamp(1.47-.521*t-.44*f,.31,1.);
    float soft=g(d*4.32);
    cc=light*stroke(d,w)*vec3(2.7,1.92,.63)*e+sun*g(13.*d)*(1.57-.56*smoothstep(.04,.48,t))+flame*soft*.84;
    cc*=1.-smoothstep(.29,.91,t)*(1.-max(0.,sin(u*32.+t*14.)));
   }
   cc*=1.-smoothstep(.78,1.,d);
 }else if(K==5||K==12){
   float z=uv.x,y=abs(uv.y);
   float d=pow(.5+.5*cos(z*11.-t*(7.+extra.x*5.)+extra.z*6.28),2.);
   float roll=.61+.37*sin(z*18.+7.*t+extra.y*6.28);
   cc=(K==5?light:sun)*((g(15.*y)*2.11+g(3.77*y))*(.19+.81*d)*roll);
 }else if(K==7||K==9||K==10){
   float r=length(uv);
   if(r>1.) discard;
   vec3 c0=seed<-.1?light:flame;
   cc=mix(c0,sun,extra.y)*extra.w*(2.732*pow(1.-r,1.64)+.86*stroke(r,.248));
 }else if(K==8||K==14){
   // empreinte radiale, fissures ramifiées et bord en fusion
   float r=length(uv);
   if(r>1.) discard;
   float a=atan(uv.y,uv.x)+seed;
   float p=noise2(uv*16.+seed);
   float high=noise2(uv*44.+19.*seed);
   float n=.66*(p-.5)+.34*(high-.5);
   float rr=r+.094*n;
   float ang=sin(a*15.+9.*r+2.*p)+.72*sin(a*22.-6.6*r)+.25*sin(a*43.+r*7.8);
   float spoke=(.041+.089*max(0.,ang))*(.46+n);
   float cir=abs(fract(a*18./tau+r*.15+.224*n)-.5);
   float dust=1.-smoothstep(.236,.561,rr-.12*ang);
   float cut=stroke(cir,.051+spoke)*(1.-smoothstep(.12,.95,r-.051*ang));
   float cells=abs(fract(a*9./tau-r*1.01-.421*n)-.5);
   float branch=stroke(cells,.031)*(1.-smoothstep(.16,.68,rr));
   float cool=1.-smoothstep(1.63,4.27,t);
   float opacity=clamp(.895*cut+.748*branch+.852*dust,0.,.962)*cool;
   float flash=exp(-5.96*t);
   float glow=exp(-3.19*t);
   float melt=smoothstep(.48,.78,p+.22*high-.21*r);
   float swirl=sin(a*4.-t*12.+rr*16.);
   float beat=sin(a*3.+t*18.-2.*r);
   float front=.544*(1.-exp(-t*13.));
   float ring0=abs(rr-front-.019*swirl);
   float edge=abs(rr-front*.843-.023*beat);
   float spurt=(g(ring0*134.)+.71*g(88.*edge))*(.91+.46*beat);
   float bang=flash*(.26+5.*g(27.*abs(rr-.136)))*dust;
   cc=flame*glow*(6.4*spurt+g(6.39*abs(r-front))*.732)+sun*(flash*13.56*spurt+bang*1.6);
   cc+=mix(red,sun,glow)*((cut+branch)*melt*3.25*dust*exp(-1.61*t)+glow*dust*(.26+2.38*melt));
   cc+=light*4.*g(9.49*r)*flash;
   cc+=sun*flash*(g(abs(r-front*1.6)*32.)*.846*(.75+.76*swirl));
   ar=opacity;
   if(K==14){
     float f=1.-smoothstep(3.,4.117,t);
     cc=mix(flame,light,f)*((cut+branch)*(.39+.76*melt)*dust*1.54+g(6.*r)*1.143)*(.682+.87*f);
     ar=dust*.54;
   }
 }
 fragColor=vec4(cc*vital,min(1.,ar*vital));
}
