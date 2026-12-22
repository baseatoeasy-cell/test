// v2.35.0 - Varkhun's workshop: a z-buffered textured quad renderer (previews) and the ambient-occlusion rays of the skin.
// gcc -O3 -march=native -ffast-math -shared -fPIC -o /tmp/rast.so rast.c -lm
#include <math.h>
#include <stdlib.h>
#include <string.h>
// quads: n x 4 x 5 floats (screen x, y, depth, u, v in texels), shade: n floats; tex/glow RGBA8 tw x th
void draw(int n,const float*q,const float*shade,const unsigned char*tex,const unsigned char*glow,int tw,int th,int w,int h,unsigned char*img,float*z){
  for(int k=0;k<n;k++){
    const float*Q=q+k*20; static const int T[2][3]={{0,1,2},{0,2,3}};
    for(int t=0;t<2;t++){
      const float*a=Q+T[t][0]*5,*b=Q+T[t][1]*5,*c=Q+T[t][2]*5;
      float ar=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]); if(fabsf(ar)<1e-6f)continue;
      int x0=floorf(fminf(a[0],fminf(b[0],c[0]))),x1=ceilf(fmaxf(a[0],fmaxf(b[0],c[0])));
      int y0=floorf(fminf(a[1],fminf(b[1],c[1]))),y1=ceilf(fmaxf(a[1],fmaxf(b[1],c[1])));
      if(x0<0)x0=0; if(y0<0)y0=0; if(x1>w)x1=w; if(y1>h)y1=h;
      for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){
        float px=x+.5f,py=y+.5f;
        float v=((px-a[0])*(c[1]-a[1])-(py-a[1])*(c[0]-a[0]))/ar, ww=((b[0]-a[0])*(py-a[1])-(b[1]-a[1])*(px-a[0]))/ar, u=1-v-ww;
        if(u<0||v<0||ww<0)continue;
        float d=u*a[2]+v*b[2]+ww*c[2]; float*Z=z+y*w+x; if(d>=*Z)continue;
        int tx=(int)(u*a[3]+v*b[3]+ww*c[3]),ty=(int)(u*a[4]+v*b[4]+ww*c[4]);
        if(tx<0)tx=0;if(ty<0)ty=0;if(tx>=tw)tx=tw-1;if(ty>=th)ty=th-1;
        const unsigned char*p=tex+4*(ty*tw+tx),*g=glow+4*(ty*tw+tx); if(p[3]<20)continue;
        *Z=d; unsigned char*o=img+3*(y*w+x);
        for(int i=0;i<3;i++){float c0=p[i]*shade[k]+g[i]*(g[3]/255.f); o[i]=c0>255?255:(unsigned char)c0;}
      }
    }
  }
}
// boxes: m x 15 (center 3, half 3, rows of the inverse rotation 9). points n x 6 (pos, normal). own: box index of each point.
static unsigned rs=12345; static float rnd(){rs^=rs<<13;rs^=rs>>17;rs^=rs<<5;return (rs&0xffffff)/16777216.f;}
void occlude(int n,const float*P,const int*own,int m,const float*B,const int*nb,const int*nbn,int maxn,int rays,float reach,float*out,float*inside){
  float D[256][3]; for(int r=0;r<rays;r++){float u=(r+.5f)/rays,a=r*2.399963f,s=sqrtf(u);D[r][0]=s*cosf(a);D[r][1]=s*sinf(a);D[r][2]=sqrtf(1-u);}
  for(int i=0;i<n;i++){
    const float*p=P+6*i; float nx=p[3],ny=p[4],nz=p[5],tx,ty,tz; if(fabsf(nx)<.8f){tx=0;ty=nz;tz=-ny;}else{tx=-nz;ty=0;tz=nx;}
    float l=1/sqrtf(tx*tx+ty*ty+tz*tz);tx*=l;ty*=l;tz*=l; float bx=ny*tz-nz*ty,by=nz*tx-nx*tz,bz=nx*ty-ny*tx;
    float occ=0; const int*L=nb+(long)own[i]*maxn; int c=nbn[own[i]]; int in=0;
    float ox=p[0]+nx*.35f,oy=p[1]+ny*.35f,oz=p[2]+nz*.35f;
    for(int k=0;k<c&&!in;k++){const float*b=B+15*L[k];float dx=ox-b[0],dy=oy-b[1],dz=oz-b[2];
      if(fabsf(b[6]*dx+b[7]*dy+b[8]*dz)<b[3]&&fabsf(b[9]*dx+b[10]*dy+b[11]*dz)<b[4]&&fabsf(b[12]*dx+b[13]*dy+b[14]*dz)<b[5])in=1;}
    inside[i]=in; if(in){out[i]=1;continue;}
    for(int r=0;r<rays;r++){
      float*d=D[r],dx=tx*d[0]+bx*d[1]+nx*d[2],dy=ty*d[0]+by*d[1]+ny*d[2],dz=tz*d[0]+bz*d[1]+nz*d[2]; float best=reach;
      for(int k=0;k<c;k++){const float*b=B+15*L[k];float qx=ox-b[0],qy=oy-b[1],qz=oz-b[2],t0=0,t1=best;int ok=1;
        for(int a=0;a<3&&ok;a++){const float*R=b+6+3*a;float o=R[0]*qx+R[1]*qy+R[2]*qz,e=R[0]*dx+R[1]*dy+R[2]*dz,hh=b[3+a];
          if(fabsf(e)<1e-7f){if(fabsf(o)>hh)ok=0;}else{float a0=(-hh-o)/e,a1=(hh-o)/e;if(a0>a1){float t=a0;a0=a1;a1=t;}if(a0>t0)t0=a0;if(a1<t1)t1=a1;if(t0>t1)ok=0;}}
        if(ok&&t0<best)best=t0;}
      occ+=1-best/reach;
    }
    out[i]=occ/rays;
  }
}
