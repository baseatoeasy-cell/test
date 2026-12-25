package fr.behemoon.syrkha;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** CPU-built glowing surfaces, not particle emitters. No global OpenGL state. */
final class HeatMesh {
    private static final double TAU=2*PI;
    private static final Vec3 UP=new Vec3(0,1,0);
    private final PoseStack.Pose matrix;
    private final MultiBufferSource source;
    private VertexConsumer mesh;
    private final double t;
    /** The fire thins out near the eyes: who stands in it still sees. */
    boolean soft;
    HeatMesh(PoseStack pose,MultiBufferSource s,double age){matrix=pose.last();source=s;t=age;}
    private void vertex(Vec3 p,int rgb,double alpha) {
        if(soft){
            var e=matrix.pose().transformPosition((float)p.x,(float)p.y,(float)p.z,new org.joml.Vector3f());
            alpha*=Mth.clamp((e.length()-1.8)/7,.05,1);
        }
        rgb=dev.behemothmoon.client.fx.KharZuulTeinte.argb(rgb); // (his, when he fights in the memory of the stone; nothing changes elsewhere)
        if(mesh==null)mesh=source.getBuffer(RenderType.entityTranslucentEmissive(SyrkhaClient.WHITE));
        mesh.vertex(matrix.pose(),(float)p.x,(float)p.y,(float)p.z)
            .color((rgb>>16)&255,(rgb>>8)&255,rgb&255,(int)(255*Mth.clamp(alpha,0,1)))
            .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
            .normal(matrix.normal(),0,1,0).endVertex();
    }
    private void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double x,double y){
        vertex(a,color,x);vertex(b,color,x);vertex(c,color,y);vertex(d,color,y);
    }
    private static Vec3 polar(double r,double angle,double h){return new Vec3(r*cos(angle),h,r*sin(angle));}
    void ring(Vec3 o,double radius,double height){
        Vec3 a=null,b=null;
        for(int i=0;i<=84;i++){
            double w=i*TAU/84,r=radius+.27*sin(7*w+t*.41);
            Vec3 u=o.add(polar(r,w,.08));
            Vec3 v=o.add(polar(r+.53,w,height*(.83+.24*sin(w*17-t))));
            if(i!=0){
                quad(a,u,v,b,0xff4610,.95,.02);
                quad(a,u,u.lerp(v,.21),a.lerp(b,.21),0xffed92,1,.48);
            }
            a=u;b=v;
        }
    }
    void stream(Vec3 from,Vec3 to,double size){
        Vec3 path=to.subtract(from),axis=path.normalize();
        Vec3 right=axis.cross(abs(axis.y)>.94?new Vec3(1,0,0):UP).normalize(),up=axis.cross(right);
        Vec3[] belt=new Vec3[15];
        for(int j=0;j<3;j++){
            for(int i=0;i<=33;i++){
                double z=i/33.;
                Vec3 last=null,prior=null;
                for(int k=0;k<=14;k++){
                    double a=TAU*k/14.;
                    double turbulence=sin(z*26+a*3-t*1.2)+.5*cos(z*39-a*5-t*1.81)+.35*sin(z*61+a*6-t*2.7);
                    double radius=size*(.46+2.67*z)*(.57+.43*j)*(1+.22*turbulence);
                    Vec3 p=from.add(path.scale(min(1,z+z*.035*turbulence)))
                        .add(right.scale(radius*cos(a))).add(up.scale(radius*sin(a)));
                    Vec3 old=belt[k];
                    if(i>0&&k>0){
                        int rgb=j==0?0xfff6af:j==1?(turbulence>.12?0xffb312:0xff6a00):0xff2506;
                        double a1=j==0?1:j==1?.68:.27;
                        quad(prior,old,p,last,rgb,a1,min(1,a1*(1-.41*turbulence)));
                    }
                    prior=old;last=p;belt[k]=p;
                }
            }
        }
        for(int j=0;j<7;j++){
            Vec3 a=null,b=null;
            for(int i=0;i<=40;i++){
                double z=i/40.,angle=z*13-t*.46+j*2.4;
                Vec3 radial=right.scale(cos(angle)).add(up.scale(sin(angle)));
                Vec3 p=from.add(path.scale(z)).add(radial.scale(size*(.6+z*4.15)*(.86+.23*sin(t*.4+j))));
                Vec3 q=p.add(radial.scale(size*(.25+.17*z)));
                if(i>0)quad(a,p,q,b,j%2==0?0xffb121:0xff4002,.94,.11);
                a=p;b=q;
            }
        }
    }
    void sphere(Vec3 o,double r){
        Vec3[] belt=new Vec3[33];
        for(int j=0;j<=17;j++){
            double angle=PI*j/17;
            Vec3 prior=null,last=null;
            for(int i=0;i<=32;i++) {
                double a=TAU*i/32;
                double n=sin(a*5+angle*5+t*.34)*sin(angle*8-a*2+t*.14)*sin(angle)+.7*cos(angle*11+sin(a*4+t*.12)*3+t*.21);
                double l=r*(1+n*.11);
                Vec3 p=o.add(polar(l*sin(angle),a,l*cos(angle)));
                Vec3 old=belt[i];
                if(i>0&&j>0)quad(prior,old,p,last,n>.52?0x351222:n>.24?0xff3305:n>-.33?0xff9708:0xfff1a4,1,1);
                prior=old;last=p;belt[i]=p;
            }
        }
        for(int j=0;j<3;j++){
            Vec3 a=null,b=null;
            for(int i=0;i<=54;i++){
                double w=i*TAU/54,tilt=j*1.104+t*.065;
                Vec3 vec=polar(r*1.26,w,.21*r*sin(5*w+t*.42));
                Vec3 p=o.add(vec.xRot((float)tilt).yRot((float)(tilt-t*.17)));
                Vec3 q=o.add(p.subtract(o).scale(1.11));
                if(i>0)quad(a,p,q,b,j==0?0xff4706:0xffd355,.99,.08);
                a=p;b=q;
            }
        }
    }
    void trail(float age,float yaw){
        for(int j=0;j<7;j++){
            float s=age-7+j;
            for(int i=2;i<4;i++)quad(Act.STING.point(i,s,yaw),Act.STING.point(i+1,s,yaw),
                Act.STING.point(i+1,s+1,yaw),Act.STING.point(i,s+1,yaw),j==6?0xffbf32:0xff3605,j*.1,(j+1)*.1);
        }
    }
    void sparks(Vec3 o,double elapsed){
        for(int i=0;i<60;i++){
            double f=elapsed*.077,r=f*(3+2.7*cos(31*i));
            Vec3 p=o.add(polar(r,i*2.4,f*(6+4*sin(4*i))-6*f*f));
            Vec3 v=polar(.119,i*2.4+PI/2,0),u=polar(.68,i*2.4,1-f*2);
            quad(p.subtract(v),p.add(v),p.add(u),p.add(u).subtract(v),0xff9b0a,1-f,.04);
        }
    }

    void slipstream(Vec3 tip,Vec3 dir){
        Vec3 a=tip,b=tip;
        for(int i=1;i<=24;i++) {
            double u=i/24.;
            Vec3 edge=tip.subtract(dir.scale(4.11*u)).add(0,.145*sin(u*7+t*.2)*u,0);
            Vec3 border=edge.add(0,.095*(1-u*.48),0);
            quad(a,edge,border,b,0xff481a,.78*(1-u),.09);
            a=edge;b=border;
        }
    }
    void wind(Vec3 forward){
        Vec3 right=forward.cross(UP).normalize();
        for(int j=0;j<3;j++){
            double f=(t-12-j*2)/21.;
            if(f<=0||f>=1)continue;
            Vec3 a=null,b=null,center=forward.scale(2.63+11.42*f).add(0,2.42,0);
            for(int i=0;i<=72;i++){
                double w=i*TAU/72,rad=1+4*f+.16*sin(w*5-t*.8);
                Vec3 p=center.add(right.scale(rad*cos(w))).add(0,rad*.55*sin(w),0);
                Vec3 q=p.subtract(forward.scale(.39));
                if(i!=0)quad(a,p,q,b,0xff9563,.74*(1-f),.017);
                a=p;b=q;
            }
        }
    }
}
