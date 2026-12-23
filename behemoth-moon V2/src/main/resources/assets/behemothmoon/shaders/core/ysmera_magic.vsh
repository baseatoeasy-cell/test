#version 150

// Ysmera • vertex shader commun à la visionneuse et au rendu
// (v2.35.0: positions are given relative to the eye; the game's own matrices place them)
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 A,B;
uniform int K;
uniform float time,k,vital,seed,heading;
const vec3 eye=vec3(0.);
out vec2 uv;
out vec3 local;
out vec4 extra;
float rnd(float j) {
 vec3 p=fract(vec3(j,j+.65,j+6.78)*vec3(.1031,.11369,.13787));
 p+=dot(p,p.yzx+19.19);
 return fract((p.x+p.y)*p.z);
}
const float tau=6.28318530718;
mat2 whirl(float a){float c=cos(a),s=sin(a);return mat2(c,s,-s,c);}
vec3 ribbon(float u){
 if(K==17){
   float a=seed+u*tau*2.35;
   float x=.485+sin(u*9.42)*.008;
   float wide=B.x>0.?B.x:1.,high=B.y>0.?B.y:1.; // (v2.38.0: round a creature of any size)
   return A+vec3(sin(a)*x*wide, (.38+1.014*u+.075*sin(a))*high, cos(a)*x*wide);
 }
 vec3 r=mix(A,B,u);
 float h=sin(3.141593*clamp(u,0.,1.));
 vec2 e=normalize((B-A).xz);
 r.xz+=vec2(e.y,-e.x)*h*(.18*(1.-k)+.035)*sin(time*10.4-6.28*u);
 r.y+=h*(.116+.39*(1.-k)+.14*exp(-abs(time-1.6)*6.)*cos(time*30.));
 return r;
}
vec3 links(vec2 st,float j,float f){
 int id=gl_VertexID/6;
 float a=(float(id%12)+st.x)*tau/12.;
 float b=(float(id/12)+st.y)*tau/5.;
 float L=K==17?36.:floor(length(B-A)/.201+.5);
 float u=(j+.5)/L;
 vec3 cc=ribbon(u);
 vec3 dir=normalize(ribbon(u+.006)-ribbon(u-.006));
 vec3 edg=normalize(cross(dir,vec3(0,1,0)));
 vec3 front=cross(dir,edg);
 float m=mod(j,2.)*1.570796+.323+seed*.251+.23*sin(5.*u-time*3.)*exp(-2.*abs(time-1.6));
 vec3 out0=edg*cos(m)+front*sin(m);
 vec3 out1=cross(dir,out0);
 vec3 radius=normalize(cos(a)*dir+.523*sin(a)*out0);
 vec3 normal=radius*cos(b)+out1*sin(b);
 vec3 link=dir*.130*cos(a)+out0*.064*sin(a)+normal*.021;
 float grow=smoothstep(-.077,.0,k-u);
 float broken=max(.0,time-30.);
 if(broken>0.){
    vec3 go=vec3(sin(29.*f),.61+f,cos(29.*f));
    cc+=go*broken*(1.9+f*2.4)-vec3(0.,broken*broken*6.,0.);
    link.xy=whirl(broken*f*14.)*link.xy;
    grow*=1.-smoothstep(.15,.55,broken);
 }
 local=normal;extra=vec4(u,f,cos(b),cos(a));
 return cc+link*grow*(K==17&&B.x>1.?min(3.,.45+.55*B.x):1.);
}
void main(){
 float j=float(gl_InstanceID);
 int it=gl_VertexID%6;
 vec2 st=vec2((it==1||it==2||it==4)?1.:0.,(it==2||it==4||it==5)?1.:0.);
 uv=st*2.-1.;local=vec3(0);extra=vec4(0);
 mat3 turn=mat3(ModelViewMat);
 mat3 basis=transpose(turn);
 vec3 p=A;
 float e=17.321*seed+j;
 float l=rnd(e+3.1),f=rnd(e+5.23),g=rnd(e+8.66),h=rnd(e+17.44);
 if(K==20){
   p=A+k*vec3(uv,0.);
 }else if(K==21){
   float u=(j+.5)/(12.+6.*seed);
   float a=u*tau+time*(.34+seed*.29);
   vec2 axis=vec2(cos(a),sin(a));
   vec2 side=vec2(-axis.y,axis.x);
   float r=(.796+.059*sin(j*7.61+time*3.1)+.161*mod(j,2.));
   p=A+k*vec3(axis*(r+uv.y*.327)+side*uv.x*.089,0.);
 }else if(K==22){
   float u=fract(l+time*(.393+.236*g));
   float a=j*2.39+time*(1.55+.18*h)+u*.8;
   float r=k*(.43+.75*g+.17*sin(a*3.+4.*u));
   vec3 c=A+vec3(r*cos(a),u*(5.2+3.546*f),r*sin(a));
   p=c+(.024+.049*f)*(uv.x*basis[0]+(1.64+2.35*g)*uv.y*basis[1]);
   extra=vec4(u,h,g,f);
 }else if(K==23){
   p=A+k*(basis[0]*uv.x+basis[1]*uv.y);
 }else if(K==24){
   p=A+k*vec3(uv.x,uv.y,uv.x*seed*.319);
 }else if(K==25){
   vec3 tangent=normalize(B-A+vec3(0.,0.,.00005));
   vec3 crossV=cross(tangent,normalize(eye-A));
   vec3 span=length(crossV)<.001?basis[0]:normalize(crossV);
   p=mix(A,B,st.x)+span*uv.y*k+tangent*uv.x*.009;
 }else if(K==26){
   vec3 q=mix(A,B,l);
   p=q+(uv.x*basis[0]+uv.y*basis[1])*.075*f+vec3(sin(j*2.41+4.*time),cos(j*2.41+4.*time),sin(j*.75))*k*sqrt(l);
   extra=vec4(l,h,g,f);
 }else if(K==16||K==17){
    p=links(st,j,f);
 }else if(K==18){
    float u=(float(gl_VertexID/6)+st.x)/52.;
    float a=seed+3.868*u+8.53*time;
    float rr=k*(.24+.77*u-.28*sin(time*4.+u)+.051*uv.y);
    p=A+vec3(sin(a)*rr,(-.63+.89*u)*k+uv.y*.109,cos(a)*rr);
    uv.x=u;
 }else if(K==19){
    p=A+vec3(uv.x*k,0,uv.y*k);
 }else if(K==0){
   int id=gl_VertexID/6;
   vec2 co=(vec2(id%92,id/92)+st)/vec2(92.,48.);
   float a=co.x*tau,b=(co.y-.5)*3.14159265;
   local=vec3(sin(a)*cos(b),sin(b),cos(a)*cos(b));
   p=A+k*local;
   uv=co;
 }else if(K==1||K==8||K==11){
   p=A+k*vec3(uv.x,0.,uv.y);
 }else if(K==2||K==14){
   p=A+k*vec3(uv,0.);
 }else if(K==3||K==13){
   p=A+k*(basis[0]*uv.x+basis[1]*uv.y);
 }else if(K==4||K==6||K==5||K==12){
   vec3 axis=normalize(B-A);
   if(K==5||K==12){
     float u=(float(gl_VertexID/6)+st.x)/80.;
     vec3 axis0=normalize(cross(axis,abs(axis.y)<.8?vec3(0,1,0):vec3(0,0,1)));
     vec3 axis1=cross(axis0,axis);
     float phase=tau*l+u*(8.+10.*f)-time*(6.+5.7*g);
     float env=pow(max(0.,sin(u*3.14159265)),.73);
     float amp=K==5? (.212+.75*f+.183*sin(u*15.+e-time*6.))*env+.08 : (.22+.23*l)*(.04+.96*smoothstep(0.,.17,u));
     if(K==12)phase=8.*sqrt(u)+l*6.283-time*5.7;
     vec3 off=axis0*cos(phase)+axis1*sin(phase);
     vec3 xx=mix(A,B,u)+off*amp;
     vec3 side=normalize(cross(axis,eye-xx));
     p=xx+side*(uv.y*k*(.54+.7*h));
     uv.x=u;
     extra=vec4(f,g,h,l);
   }else{
     float u=st.x;
     vec3 xx=mix(A,B,u);
     vec3 side=normalize(cross(axis,eye-xx));
     p=xx+side*(k*uv.y);
     uv.x=u;
   }
 }else{
   float a=tau*l;
   float z=1.,size=.02;
   vec3 off=vec3(0);
   vec3 trail=basis[1];
   if(K==7){
    float age=time-f*.193;
    float u=clamp(age/(.28+.86*h),0.,1.);
    z=step(0.,age)*pow(1.-u,1.1);
    float r=(.16+.86*g)*(.256+1.02*(1.-exp(-3.2*u)));
    vec3 dir=vec3(cos(a),0,sin(a));
    off=dir*k*r+vec3(0,max(.012,(.64+4.4*f)*sin(2.94*u)*(.32+.68*g)),0);
    if(seed<-.1){
      float t=fract(time*(1.+.7*g)+h);
      z=(1.-t)*smoothstep(0.,.071,t);
      off=k*(vec3(cos(a),sin(a),-.91*g-.061)*(.053+1.21*t)*(.12+f)+vec3(0.,-1.6*t*t,0.));
      dir=normalize(off);
    }
    trail=normalize(dir*.84+vec3(0,seed<-.1?-.76:.54-1.42*u,0));
    size=.017+.049*l;
   }
   if(K==9){
    float th=6.283*fract(f+time*(.21+.53*g));
    float b=acos(1.95*l-.975);
    vec3 j0=vec3(sin(b)*cos(th),sin(b)*sin(th),cos(b));
    off=k*j0*mix(.849,1.,h);
    size=.015+.023*g;
    z=.81*pow(.5+.5*sin(time*6.+tau*g),1.45);
   }
   if(K==10){
     float u=fract(l+time*(.53+.67*f));
     off=mix(A,B,u)-A+vec3(sin(a),cos(a),0)*(.23+.81*h)*sin(3.14*u);
     trail=normalize(B-A);
     z=sin(u*3.14)*(.53+.45*cos(a+5.*time));
     size=.009+.024*g;
   }
   vec3 vel=normalize(basis[1]*.015+trail-basis[2]*dot(basis[2],trail));
   p=A+off+size*(uv.x*cross(vel,basis[2])+uv.y*vel*(K==10?6.6:(K==7?1.77:1.04)));
   extra=vec4(f,g,h,z);
 }
 // what is drawn in the caster's own plane (seals before her hands, crown, rifts) turns with her
 if(K==2||K==14||K==20||K==21||K==24){
   vec3 o=p-A;float c=cos(heading),s=sin(heading);
   p=A+vec3(o.x*c+o.z*s,o.y,-o.x*s+o.z*c);
 }
 gl_Position=ProjMat*ModelViewMat*vec4(p,1.);
}
