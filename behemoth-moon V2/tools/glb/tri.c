// v2.36.0 - fast textured triangles for the model previews. gcc -O3 -march=native -ffast-math -shared -fPIC -o /tmp/tri.so tri.c -lm
#include <math.h>
void draw(int n,const int*I,const float*P,const float*UV,const float*L,const unsigned char*tex,const unsigned char*glow,int tw,int th,int w,int h,unsigned char*img,float*z){
  for(int k=0;k<n;k++){
    const float*a=P+3*I[3*k],*b=P+3*I[3*k+1],*c=P+3*I[3*k+2]; const float*A=UV+2*I[3*k],*B=UV+2*I[3*k+1],*C=UV+2*I[3*k+2];
    float ar=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]); if(fabsf(ar)<1e-7f)continue;
    float ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2],vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];
    float nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx,l=sqrtf(nx*nx+ny*ny+nz*nz)+1e-9f; if(nz>0){nx=-nx;ny=-ny;nz=-nz;}
    float s=(nx*L[0]+ny*L[1]+nz*L[2])/l; s=0.5f+0.55f*(s>0?s:0);
    int x0=floorf(fminf(a[0],fminf(b[0],c[0]))),x1=ceilf(fmaxf(a[0],fmaxf(b[0],c[0]))),y0=floorf(fminf(a[1],fminf(b[1],c[1]))),y1=ceilf(fmaxf(a[1],fmaxf(b[1],c[1])));
    if(x0<0)x0=0; if(y0<0)y0=0; if(x1>w)x1=w; if(y1>h)y1=h;
    for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){
      float px=x+.5f,py=y+.5f,v=((px-a[0])*(c[1]-a[1])-(py-a[1])*(c[0]-a[0]))/ar,q=((b[0]-a[0])*(py-a[1])-(b[1]-a[1])*(px-a[0]))/ar,u=1-v-q;
      if(u<-1e-5f||v<-1e-5f||q<-1e-5f)continue; float d=u*a[2]+v*b[2]+q*c[2]; float*Z=z+y*w+x; if(d>=*Z)continue;
      float tu=u*A[0]+v*B[0]+q*C[0],tv=u*A[1]+v*B[1]+q*C[1]; tu-=floorf(tu); tv-=floorf(tv);
      int tx=tu*tw,ty=tv*th; if(tx>=tw)tx=tw-1; if(ty>=th)ty=th-1; const unsigned char*p=tex+4*(ty*tw+tx),*g=glow+4*(ty*tw+tx); if(p[3]<25)continue;
      *Z=d; unsigned char*o=img+3*(y*w+x); for(int i=0;i<3;i++){float e=p[i]*s+g[i]*(g[3]/255.f); o[i]=e>255?255:(unsigned char)e;}
    }
  }
}
