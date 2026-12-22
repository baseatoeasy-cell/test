package fr.behemoon.varkhun;

import java.io.*;
import java.util.*;

/**
 * v2.35.0 - Varkhûn's movements (tools/varkhun/puppet.py), read alike by the server and the client: 46 bones, 20 poses a
 * second, sampled with Catmull-Rom. File conventions: degrees as in an animation file, positions in model pixels.
 */
final class Moves {
    record Clip(String name,boolean loop,int frames,short[] data) {
        /** The length in ticks: a loop's period, else its last frame. */
        int length(){return loop?frames:frames-1;}
    }
    static final int BONES;
    static final String[] NAMES;
    static final int[] PARENT;
    /** Pivots, model px, x mirrored as GeckoLib bakes them. */
    static final float[][] PIVOT;
    static final float STRIDE_WALK,STRIDE_RUN;
    static final Map<String,Clip> CLIPS=new HashMap<>();
    static final Map<String,Integer> BONE=new HashMap<>();
    /** Floats of a pose: three rotations a bone, then the body's position. */
    static final int SIZE;
    static {
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(
                Moves.class.getResourceAsStream("/behemothmoon_varkhun/moves.bin"),"moves.bin")))) {
            in.readInt();
            BONES=in.readUnsignedShort();NAMES=new String[BONES];PARENT=new int[BONES];PIVOT=new float[BONES][];SIZE=BONES*3+3;
            for(int i=0;i<BONES;i++) {
                NAMES[i]=name(in);PARENT[i]=in.readShort();PIVOT[i]=new float[]{in.readFloat(),in.readFloat(),in.readFloat()};
                BONE.put(NAMES[i],i);
            }
            STRIDE_WALK=in.readFloat();STRIDE_RUN=in.readFloat();
            int n=in.readUnsignedShort();
            for(int c=0;c<n;c++) {
                String name=name(in);boolean loop=in.readUnsignedByte()==1;int f=in.readUnsignedShort();
                short[] d=new short[f*SIZE];
                for(int k=0;k<f;k++) {
                    for(int j=0;j<3;j++)d[k*SIZE+BONES*3+j]=in.readShort();
                    for(int j=0;j<BONES*3;j++)d[k*SIZE+j]=in.readShort();
                }
                CLIPS.put(name,new Clip(name,loop,f,d));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    private static String name(DataInputStream in) throws IOException {
        byte[] b=new byte[in.readUnsignedByte()];in.readFully(b);return new String(b,java.nio.charset.StandardCharsets.US_ASCII);
    }
    static int bone(String n){return BONE.get(n);}

    /** The clip's pose at a time in ticks. */
    static void sample(Clip c,float t,float[] out) {
        int n=c.frames;
        if(c.loop){t%=n;if(t<0)t+=n;}else t=Math.max(0,Math.min(t,n-1));
        int i=Math.min((int)t,c.loop?n-1:Math.max(0,n-2));
        float u=t-i,u2=u*u,u3=u2*u;
        int a=c.loop?Math.floorMod(i-1,n):Math.max(0,i-1),b=i,d=c.loop?(i+1)%n:Math.min(n-1,i+1),e=c.loop?(i+2)%n:Math.min(n-1,i+2);
        float wa=.5f*(-u+2*u2-u3),wb=.5f*(2-5*u2+3*u3),wd=.5f*(u+4*u2-3*u3),we=.5f*(-u2+u3);
        a*=SIZE;b*=SIZE;d*=SIZE;e*=SIZE;
        for(int k=0;k<SIZE;k++) {
            float s=k<BONES*3?1/128f:1/32f;
            float p1=c.data[b+k]*s,p0=c.data[a+k]*s,p2=c.data[d+k]*s,p3=c.data[e+k]*s;
            if(k<BONES*3){p0=near(p0,p1);p2=near(p2,p1);p3=near(p3,p2);}
            out[k]=wa*p0+wb*p1+wd*p2+we*p3;
        }
    }
    /** The same angle, on the side of another. */
    static float near(float x,float to){while(x-to>180)x-=360;while(x-to<-180)x+=360;return x;}
}
