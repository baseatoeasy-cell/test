package dev.behemothmoon.creature;

public final class Doctrine {
    public static final int CAST=30, CONTACT=49, CATCH=68, LAND=123, VERDICT_CD=1200;
    public static final int[] ERUPT={80,100,120};
    public static final double[] RINGS={5,11,17};
    public static boolean ultimate(int phase,int now,int ready,double range) {
        return phase==3 && now>=ready && range<=22;
    }
    public static String order(int i){return switch(Math.floorMod(i,3)){case 0->"charge";case 1->"cercle";default->"rempart";};}
    public static double travel(double t) {
        double x=Math.min(t-CAST,CATCH-t)/19.;
        x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);
    }
    public static int release(boolean combo){return combo?LAND:CONTACT+12;}
    public static boolean inside(int band,double r){return Math.abs(r-RINGS[band])<=1.6;}
    public static double radius(int tick){
        double t=Math.min(1,Math.max(0,(tick-150)/27.));return 25*(1-(1-t)*(1-t));
    }
    public static boolean wave(int t,double r,double above){
        return t>=150&&t<=177&&above<.68&&above>=-1.6&&r<=25&&r>=radius(t-1)-.37&&r<=radius(t)+.37;
    }
    public static void shift(float[] p,double time,float x,float y,float z){
        float w=(float)travel(time);
        if(w<=0||p.length!=23950*3)return;
        for(int i=15782;i<19406;i++){p[i*3]+=x*w;p[i*3+1]+=y*w;p[i*3+2]+=z*w;}
        for(int i=23770;i<23950;i++){
            int ring=(i-23770)/20, edge=(i-23770)%4;
            if(edge==1||edge==2)ring++;
            float q=(float)travel(time-.52*ring);
            p[i*3]+=x*q;p[i*3+1]+=y*q;p[i*3+2]+=z*q;
        }
    }
}
