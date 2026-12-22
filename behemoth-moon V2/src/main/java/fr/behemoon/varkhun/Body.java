package fr.behemoon.varkhun;

import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * v2.35.0 - Varkhûn's body at any moment (Alexandre, 21/12: "une nouvelle approche"), computed alike on the server (where
 * the jaws, the fire and the tail are) and on the client (what is drawn), so a blow lands where it is seen. Over the clip:
 * the change from one clip to the next carried by an offset that fades (nothing jumps), the head that follows its prey
 * with the whole neck, the tail that trails behind the turns, the bank and pitch of flight, the paws and the trunk laid
 * on the slope of the ground, a flinch under a blow.
 */
final class Body {
    private static final int N=Moves.BONES,B=N*3,SIZE=Moves.SIZE;
    private static final int BODY=Moves.bone("body"),SKULL=Moves.bone("skull"),MUZZLE=Moves.bone("muzzle");
    private static final int[] NECK={Moves.bone("neck0"),Moves.bone("neck1"),Moves.bone("neck2"),Moves.bone("neck3"),SKULL};
    private static final float[] SHARE={.17f,.20f,.22f,.23f,.18f};
    private static final int[] TAIL=new int[12];
    static {for(int i=0;i<12;i++)TAIL[i]=Moves.bone("tail"+i);}
    private static final String[] LEGS={"fl","fr","hl","hr"};
    private static final int[][] LEG=new int[4][];
    static {for(int i=0;i<4;i++)LEG[i]=new int[]{Moves.bone("arm"+LEGS[i]),Moves.bone("shin"+LEGS[i]),Moves.bone("paw"+LEGS[i])};}
    /** The points the server asks for, at rest (model px): muzzle, nape, three along the tail, the trunk, the forepaws. */
    private static final float[][] POINT={Moves.PIVOT[MUZZLE],{0,148.8f,-204},Moves.PIVOT[TAIL[4]],Moves.PIVOT[TAIL[8]],Moves.PIVOT[TAIL[11]],{0,112,0},
        {-56,12,-95},{56,12,-95}};
    private static final int[] POINT_BONE={MUZZLE,SKULL,TAIL[4],TAIL[8],TAIL[11],BODY,LEG[0][2],LEG[1][2]};

    private final Varkhun d;
    private Act act;
    private long start=Long.MIN_VALUE;
    /** The clip's time for the gaits and the flight, driven by the distance covered. */
    private float phase,phaseO;
    /** The offset carried over from the clip before, its age and its length in ticks. */
    private final float[] off=new float[SIZE];
    private float offAge=1,offLen=1;
    /** Layers, then a tick before: aim yaw and pitch, coil, trunk pitch, roll and lift, flinch, 4 paws, 12 tail yaws, 12 tail pitches. */
    private static final int AY=0,AP=1,COIL=2,TP=3,TR=4,TL=5,FL=6,PAW=7,TY=11,TPI=23,LAYERS=35;
    private float[] now=new float[LAYERS],old=new float[LAYERS];
    private float ay,ap,flinch;
    private final float[] yaws=new float[40],tilts=new float[40];
    private int head;
    private boolean fresh=true;
    private float lastYaw;
    private final float[] tmp=new float[SIZE],tmp2=new float[SIZE];
    private final Matrix4f[] world=new Matrix4f[N];
    private Vec3 lastPos;
    private int drawn=-1;

    Body(Varkhun d){this.d=d;for(int i=0;i<N;i++)world[i]=new Matrix4f();}

    // ---- the clip and its carry-over ------------------------------------------------------------------------------

    private static int blend(Act from,Act to) {
        if(from.ground()&&to.ground())return 9;
        return switch(to){case BITE,CLAW_L,CLAW_R,TAIL,POUNCE->6;case RECOIL->4;case FLIGHT,GLIDE->12;case DEATH->8;default->10;};
    }
    private float clipTime(Act a,float partial) {
        return a==Act.WALK||a==Act.RUN||a==Act.FLIGHT?Mth.lerp(partial,phaseO,phase):d.time()+partial;
    }
    private void base(float partial,float[] out) {
        Moves.sample(act.clip,clipTime(act,partial),out);
        float x=(offAge+partial)/offLen;
        if(x<1) {
            float k=1-x*x*x*(10-15*x+6*x*x);
            for(int i=0;i<SIZE;i++)out[i]+=off[i]*k;
        }
    }

    /** Once a tick, both sides. */
    void tick() {
        float yaw=d.yBodyRot;
        Vec3 pos=d.position();
        if(fresh) {
            fresh=false;lastPos=pos;lastYaw=yaw;
            java.util.Arrays.fill(yaws,yaw);
        }
        Act a=d.action();
        long s=d.started();
        double moved=Math.hypot(pos.x-lastPos.x,pos.z-lastPos.z);
        double climb=pos.y-lastPos.y;
        lastPos=pos;
        if(act==null){act=a;start=s;}
        phaseO=phase;
        if(a!=act||s!=start) {
            // what was seen last, minus where the new clip starts: it fades instead of jumping
            base(0,tmp);
            Act before=act;
            act=a;start=s;
            if((a==Act.WALK||a==Act.RUN)&&!(before==Act.WALK||before==Act.RUN)){phase=phaseO=0;}
            else if(before==Act.WALK&&a==Act.RUN)phase=phaseO=phase/Act.WALK.length*Act.RUN.length;
            else if(before==Act.RUN&&a==Act.WALK)phase=phaseO=phase/Act.RUN.length*Act.WALK.length;
            else if(a==Act.FLIGHT)phase=phaseO=before==Act.TAKEOFF?0:4;
            Moves.sample(act.clip,clipTime(act,0),tmp2);
            for(int i=0;i<SIZE;i++)off[i]=i<B?Moves.near(tmp[i],tmp2[i])-tmp2[i]:tmp[i]-tmp2[i];
            offAge=0;offLen=blend(before,a);
        } else offAge++;
        if(act==Act.WALK)phase+=(moved/Moves.STRIDE_WALK+Math.abs(Mth.wrapDegrees(yaw-lastYaw))/95f*Math.max(0,1-moved*6))*act.length;   // it steps round on the spot too
        else if(act==Act.RUN)phase+=moved/Moves.STRIDE_RUN*act.length;
        else if(act==Act.FLIGHT)phase+=Mth.clamp(.92+climb*.9-(moved>1?.12:0),.62,1.5);     // it beats harder as it climbs

        float[] t=old;old=now;now=t;
        // the tail and the neck in the turns: each joint takes the heading the body had a little before
        head=(head+1)%yaws.length;
        yaws[head]=Moves.near(yaw,yaws[(head+yaws.length-1)%yaws.length]);
        float turn=Mth.wrapDegrees(yaw-lastYaw);lastYaw=yaw;
        boolean air=act.air()||act==Act.TAKEOFF&&d.time()>14||act==Act.LAND&&d.time()<25;
        boolean asleep=act==Act.SLEEP||act==Act.LIE||act==Act.WAKE||act==Act.DEATH;
        float lagT=act==Act.TAIL?.5f:air?1.5f:1.25f;
        for(int i=0;i<12;i++) {
            float rel=asleep?0:Mth.clamp(back(yaws,(i+1)*lagT)-back(yaws,i*lagT),-13,13);
            now[TY+i]=Mth.lerp(.6f,old[TY+i],rel);
        }
        // the trunk: bank and pitch in flight, the slope on the ground
        float bank=air?Mth.clamp(turn*6.5f,-38,38):0,tilt=air?Mth.clamp((float)climb*30f,-34,32):0;
        float[] h={0,0,0,0};
        float lift=0;
        if(!air && d.onGround() || !air && d.level().isClientSide && act!=Act.POUNCE && act!=Act.RECOIL) {
            float cy=Mth.cos(yaw*Mth.DEG_TO_RAD),sy=Mth.sin(yaw*Mth.DEG_TO_RAD);
            for(int i=0;i<4;i++) {
                double lx=(i%2==0?-3.6:3.6),lz=i<2?4.6:-5.0;      // right, forward (blocks)
                h[i]=ground(pos.x-lx*cy-lz*sy,pos.y,pos.z-lx*sy+lz*cy);
            }
            float f=(h[0]+h[1])/2,b=(h[2]+h[3])/2,l=(h[0]+h[2])/2,r=(h[1]+h[3])/2;
            tilt=Mth.clamp((float)Math.toDegrees(Math.atan2(f-b,9.6))*.8f,-20,20);
            bank=Mth.clamp((float)Math.toDegrees(Math.atan2(l-r,7.2))*.55f,-10,10);
            lift=Mth.clamp((f+b)/2,-2.2f,1.5f)*.7f;
        }
        float ease=air?.14f:.22f;
        now[TP]=Mth.lerp(ease,old[TP],tilt);now[TR]=Mth.lerp(ease,old[TR],bank);now[TL]=Mth.lerp(ease,old[TL],lift);
        for(int i=0;i<4;i++)now[PAW+i]=Mth.lerp(.35f,old[PAW+i],h[i]);
        tilts[head]=now[TP];
        for(int i=0;i<12;i++)now[TPI+i]=air?Mth.clamp((back(tilts,i*1.5f)-back(tilts,(i+1)*1.5f)),-7,7):old[TPI+i]*.8f;
        // a blow taken: the neck jerks and comes back
        if(d.hurtTime==9&&d.level().random.nextInt(3)==0)flinch=d.getId()%2==0^d.tickCount%2==0?1:-1;
        now[FL]=Mth.lerp(.45f,old[FL],flinch*9);flinch*=.72f;
        aim();
    }
    private float back(float[] ring,float ago) {
        int i=(int)ago;float f=ago-i;
        int n=ring.length;
        return Mth.lerp(f,ring[Math.floorMod(head-i,n)],ring[Math.floorMod(head-i-1,n)]);
    }
    /** The ground's height under a paw, from the dragon's feet (blocks, three either way). */
    private float ground(double x,double y,double z) {
        Vec3 a=new Vec3(x,y+3.2,z);
        if(!d.level().hasChunkAt(net.minecraft.core.BlockPos.containing(a)))return 0;
        var hit=d.level().clip(new ClipContext(a,a.add(0,-6.2,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,d));
        return hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS?-1.2f:(float)Mth.clamp(hit.getLocation().y-y,-3,3);
    }

    // ---- the head on its prey -------------------------------------------------------------------------------------

    /** How far each act lets the head follow the prey. */
    private float follow() {
        int t=d.time();
        return switch(act) {
            case IDLE,FLAME,FLIGHT,GLIDE->1f;
            case WALK->.95f;
            case RUN->.8f;
            case ORB->t<30?1f:.6f;
            case BITE->t<19?1f:.6f;
            case CLAW_L,CLAW_R,RECOIL,POUNCE,LAND->.7f;
            case TAKEOFF,DIVE->.5f;
            case QUAKE->t<8||t>40?.6f:.25f;
            case ROAR->t<12||t>46?.6f:.2f;
            case TAIL->t>26?.7f:.15f;
            default->0f;
        };
    }
    private void aim() {
        Vec3 at=d.focus();
        float w=at==null?0:follow();
        float wantY=0,wantP=0,coil=0;
        float keepY=ay,keepP=ap;
        now[COIL]=old[COIL];
        if(w>0) {
            double dist=Math.hypot(at.x-d.getX(),at.z-d.getZ());
            // a prey under its jaws: the neck draws up and back to look down at it
            if(act.ground()||act==Act.FLAME||act==Act.ORB)coil=(float)Mth.clamp((17-dist)/9,0,1);
            now[COIL]=Mth.lerp(.12f,old[COIL],coil);
            for(int k=0;k<4;k++) {
                now[AY]=wantY;now[AP]=wantP;
                compose(1,tmp,now,now,false);
                chain(tmp);
                Vec3 m=point(0,d.yBodyRot),n=point(1,d.yBodyRot);
                Vec3 axis=m.subtract(n);
                Vec3 to=at.subtract(d.position()).subtract(n);
                float e=Mth.wrapDegrees(yawOf(to)-yawOf(axis)),p=pitchOf(to)-pitchOf(axis);
                if(to.horizontalDistanceSqr()<4)e*=.3f;
                wantY=Mth.clamp(wantY+e,-100,100);wantP=Mth.clamp(wantP+p,-85,70);
            }
            wantY*=w;wantP*=w;
        } else now[COIL]=Mth.lerp(.12f,old[COIL],0);
        // quick to turn, never instant: what a player outruns by dodging
        float k=act==Act.BITE?.34f:act==Act.FLAME?.20f:.24f,max=act==Act.BITE?15:act==Act.FLAME?6.5f:9;
        ay=keepY+Mth.clamp((wantY-keepY)*k,-max,max);
        ap=keepP+Mth.clamp((wantP-keepP)*k,-max,max);
        now[AY]=ay;now[AP]=ap;
    }
    private static float yawOf(Vec3 v){return (float)Math.toDegrees(Math.atan2(-v.x,v.z));}
    private static float pitchOf(Vec3 v){return (float)Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()));}

    // ---- the whole pose -------------------------------------------------------------------------------------------

    /** The pose at a moment of this tick; the legs are solved again on the slope when asked (the drawing). */
    void pose(float partial,float[] out,boolean legs){compose(partial,out,old,now,legs);}

    private void compose(float partial,float[] o,float[] a,float[] b,boolean legs) {
        base(partial,o);
        float yaw=Mth.lerp(partial,a[AY],b[AY]),up=Mth.lerp(partial,a[AP],b[AP]),c=Mth.lerp(partial,a[COIL],b[COIL]),f=Mth.lerp(partial,a[FL],b[FL]);
        float tp=Mth.lerp(partial,a[TP],b[TP]),tr=Mth.lerp(partial,a[TR],b[TR]),tl=Mth.lerp(partial,a[TL],b[TL]);
        float[] draw={24,15,-13,-26,0};
        for(int i=0;i<5;i++) {
            int k=NECK[i]*3;
            o[k]-=up*SHARE[i]+draw[i]*c;
            o[k+1]+=yaw*SHARE[i]+f*(i<3?.3f:-.2f);
            if(i==4)o[k+2]+=f*.8f+yaw*.10f;
        }
        for(int i=0;i<12;i++) {
            int k=TAIL[i]*3;
            o[k+1]+=Mth.lerp(partial,a[TY+i],b[TY+i]);
            o[k]+=Mth.lerp(partial,a[TPI+i],b[TPI+i]);
        }
        int bk=BODY*3;
        if(legs&&!act.air()) {
            // the paws as the clip puts them, then each at its own ground under the leaning trunk
            chain(o);
            Vector3f[] paw=new Vector3f[4];
            float[] sole=new float[4];
            for(int i=0;i<4;i++) {
                float[] p=Moves.PIVOT[LEG[i][2]];
                paw[i]=world[LEG[i][2]].transformPosition(new Vector3f(p[0],p[1],p[2]));
                paw[i].y+=Mth.lerp(partial,a[PAW+i],b[PAW+i])*16;
                sole[i]=-(o[LEG[i][0]*3]+o[LEG[i][1]*3]+o[LEG[i][2]*3]+o[bk]);
            }
            lean(o,bk,tp,tr,tl);
            Matrix4f body=local(o,BODY,new Matrix4f());
            for(int i=0;i<4;i++)leg(o,i,body,paw[i],sole[i]);
        } else lean(o,bk,tp,tr,tl);
    }
    private static void lean(float[] o,int bk,float tp,float tr,float tl) {
        o[bk]-=tp;o[bk+2]-=tr;o[B+1]+=tl*16;
    }
    /** Two-bone IK of a leg toward a paw's place (model px), its sole at a given pitch. */
    private static void leg(float[] o,int i,Matrix4f body,Vector3f paw,float sole) {
        int a=LEG[i][0],s=LEG[i][1],p=LEG[i][2];
        float[] H=Moves.PIVOT[a],K=Moves.PIVOT[s],E=Moves.PIVOT[p];
        float l1=H[1]-K[1],l2=K[1]-E[1];
        Vector3f t=new Matrix4f(body).invert().transformPosition(new Vector3f(paw)).sub(H[0],H[1],H[2]);
        double phi=Math.atan2(t.x,-t.y),r=Math.hypot(t.x,t.y);
        double D=Math.max(Math.abs(l1-l2)+4,Math.min(Math.hypot(r,t.z),l1+l2-.6));
        double al=Math.atan2(-t.z,r),b1=Math.acos(Mth.clamp((l1*l1+D*D-l2*l2)/(2*l1*D),-1,1)),b2=Math.acos(Mth.clamp((l2*l2+D*D-l1*l1)/(2*l2*D),-1,1));
        int sg=i<2?1:-1;
        double th1=al-sg*b1,th2=al+sg*b2;
        o[a*3]=(float)-Math.toDegrees(th1);o[a*3+1]=0;o[a*3+2]=(float)Math.toDegrees(phi);
        o[s*3]=(float)-Math.toDegrees(th2-th1);o[s*3+1]=0;o[s*3+2]=0;
        o[p*3]=(float)-(sole-Math.toDegrees(th2)+o[BODY*3]);
        o[p*3+2]=(float)-Math.toDegrees(phi);
    }
    private static Matrix4f local(float[] o,int i,Matrix4f m) {
        float[] c=Moves.PIVOT[i];
        m.identity();
        if(i==BODY)m.translate(-o[B],o[B+1],o[B+2]);
        m.translate(c[0],c[1],c[2]);
        m.rotateZYX(o[i*3+2]*Mth.DEG_TO_RAD,-o[i*3+1]*Mth.DEG_TO_RAD,-o[i*3]*Mth.DEG_TO_RAD);
        return m.translate(-c[0],-c[1],-c[2]);
    }
    private final Matrix4f scratch=new Matrix4f();
    private void chain(float[] o) {
        for(int i=0;i<N;i++) {
            local(o,i,scratch);
            if(Moves.PARENT[i]<0)world[i].set(scratch);else world[Moves.PARENT[i]].mul(scratch,world[i]);
        }
    }
    private final Vector3f v=new Vector3f();
    /** A point of the last pose chained, from the dragon's feet, in blocks, turned to its heading. */
    private Vec3 point(int slot,float yaw) {
        float[] p=POINT[slot];
        world[POINT_BONE[slot]].transformPosition(v.set(p[0],p[1],p[2]));
        return new Vec3(v.x/16,v.y/16,v.z/16).yRot((180-yaw)*Mth.DEG_TO_RAD);
    }
    /** Points of the body at a moment of this tick (from the feet). */
    Vec3[] points(float partial,float yaw,int... slots) {
        pose(partial,tmp,partialLegs(slots));
        chain(tmp);
        Vec3[] r=new Vec3[slots.length];
        for(int i=0;i<r.length;i++)r[i]=point(slots[i],yaw);
        return r;
    }
    private static boolean partialLegs(int[] slots){for(int s:slots)if(s>=6)return true;return false;}
}
