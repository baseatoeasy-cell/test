package fr.behemoon.varkhun;

import java.util.Locale;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.RawAnimation;

/** The server and renderer interpolate identical, baked landmarks. */
enum Act {
    IDLE(Rig.idle,true), WALK(Rig.walk,true), LIE(Rig.lie), SLEEP(Rig.sleep,true), WAKE(Rig.wake),
    ROAR(Rig.roar), TAKEOFF(Rig.takeoff), FLIGHT(Rig.flight,true), GLIDE(Rig.glide,true), LAND(Rig.land),
    BITE(Rig.bite), TAIL(Rig.tail), FLAME(Rig.flame), ORB(Rig.orb), QUAKE(Rig.quake), DIVE(Rig.dive), DEATH(Rig.death);

    final float[] data;
    final int length;
    final RawAnimation animation;
    final boolean loop;
    Act(float[] data) {this(data,false);}
    Act(float[] data,boolean loop) {
        this.data=data;
        this.loop=loop;
        length=2*(data.length/18-1);
        String key="animation.varkhun."+name().toLowerCase(Locale.ROOT);
        animation=loop?RawAnimation.begin().thenLoop(key):RawAnimation.begin().thenPlayAndHold(key);
    }
    Vec3 point(int slot,float age,float yaw) {
        float t=Math.max(0,age);
        t=(loop?t%length:Math.min(t,length))*.5f;
        int i=Math.min((int)t,length/2-1),k=18*i+3*slot;
        return new Vec3(coord(k,t-i),coord(k+1,t-i),coord(k+2,t-i)).yRot((float)Math.toRadians(180-yaw));
    }
    private double coord(int k,float u) {return data[k]+(data[k+18]-data[k])*u;}
}

