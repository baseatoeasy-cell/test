package fr.behemoon.syrkha;

import java.util.Locale;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.RawAnimation;

/** The server and renderer interpolate identical, baked landmarks. */
enum Act {
    IDLE(Rig.idle,true), WATCH(Rig.watch), WALK(Rig.walk,true), RUN(Rig.run,true),
    LIE(Rig.lie), SLEEP(Rig.sleep,true), WAKE(Rig.wake), CRY(Rig.cry),
    TAKEOFF(Rig.takeoff), FLIGHT(Rig.flight,true), GLIDE(Rig.glide,true),
    BANK_LEFT(Rig.bank_left), BANK_RIGHT(Rig.bank_right), HOVER(Rig.hover,true),
    SWOOP(Rig.swoop), LAND(Rig.land), BITE(Rig.bite), STING(Rig.sting),
    GUST(Rig.gust), FIRE(Rig.fire), VOLLEY(Rig.volley), DEATH(Rig.death);

    final float[] data;
    final int length;
    final RawAnimation animation;
    final boolean loop;
    Act(float[] data) {this(data,false);}
    Act(float[] data,boolean loop) {
        this.data=data;
        this.loop=loop;
        length=2*(data.length/24-1);
        String key="animation.syrkha."+name().toLowerCase(Locale.ROOT);
        animation=loop?RawAnimation.begin().thenLoop(key):RawAnimation.begin().thenPlayAndHold(key);
    }
    Vec3 point(int slot,float age,float yaw) {
        float t=Math.max(0,age);
        t=(loop?t%length:Math.min(t,length))*.5f;
        int i=Math.min((int)t,length/2-1),k=24*i+3*slot;
        return new Vec3(coord(k,t-i),coord(k+1,t-i),coord(k+2,t-i)).yRot((float)Math.toRadians(180-yaw));
    }
    private double coord(int k,float u) {return data[k]+(data[k+24]-data[k])*u;}
}

