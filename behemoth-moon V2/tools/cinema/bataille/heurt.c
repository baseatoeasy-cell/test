#include <math.h>
/* bodies keep their room: circles (three for the long ones), pushed apart by weight */
void heurt(int n,double*P,const double*H,const double*lg,const double*R,const double*m,const unsigned char*al,int reps){
 static double C[4096*2]; static int I[400000],J[400000]; int k=0;
 for(int i=0;i<n;i++)if(al[i])for(int j=i+1;j<n;j++)if(al[j]){double a=P[2*i]-P[2*j],b=P[2*i+1]-P[2*j+1];double l=R[i]+R[j]+lg[i]+lg[j]+.6; if(a*a+b*b<l*l&&k<400000){I[k]=i;J[k++]=j;}}
 for(int r=0;r<reps;r++){ for(int i=0;i<2*n;i++)C[i]=0;
  for(int q=0;q<k;q++){int i=I[q],j=J[q];int na=lg[i]>0,nb=lg[j]>0;
   for(int a=-na;a<=na;a++)for(int b=-nb;b<=nb;b++){double dx=P[2*j]+H[2*j]*b*lg[j]-P[2*i]-H[2*i]*a*lg[i],dy=P[2*j+1]+H[2*j+1]*b*lg[j]-P[2*i+1]-H[2*i+1]*a*lg[i];double L=sqrt(dx*dx+dy*dy)+1e-6,ov=R[i]+R[j]+.05-L;if(ov>0){double f=m[j]/(m[i]+m[j]);dx/=L;dy/=L;C[2*i]-=dx*ov*f;C[2*i+1]-=dy*ov*f;C[2*j]+=dx*ov*(1-f);C[2*j+1]+=dy*ov*(1-f);}}}
  for(int i=0;i<n;i++){double c=hypot(C[2*i],C[2*i+1]);double s=c>.30?.30/c:1;P[2*i]+=C[2*i]*s*.8;P[2*i+1]+=C[2*i+1]*s*.8;}}}
