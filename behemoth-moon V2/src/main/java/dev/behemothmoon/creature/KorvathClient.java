package dev.behemothmoon.creature;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Local vibration. Does not change the player's position, aim or server state. */
@Mod.EventBusSubscriber(modid="behemothmoon",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class KorvathClient {
    private KorvathClient(){}
    private static double strength, last;
    private static int world;
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles ev){
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || mc.isPaused())return;
        double scale=mc.options.screenEffectScale().get();
        if(scale<=0)return;
        var pos=ev.getCamera().getPosition();
        double time=mc.level.getGameTime()+ev.getPartialTick();
        int uid=System.identityHashCode(mc.level);
        if(world!=uid || time<last || time-last>5){
            strength=0;
            world=uid;
            last=time;
        }
        double wanted=0;
        for(var boss:mc.level.getEntitiesOfClass(Korvath.class,new AABB(pos,pos).inflate(10))){
            if(!boss.isAlive() || !boss.onGround())continue;
            String name=boss.clip();
            if(!("korvath.marche".equals(name)||"korvath.assaut".equals(name)||"korvath.course".equals(name)||"korvath.epaule".equals(name)))continue;
            double near=Math.max(0,1-pos.distanceTo(boss.position())/10.);
            double speed=Math.min(1,boss.groundSpeed()/.76);
            double beat=Math.pow(.5+.5*Math.cos((time-boss.clipStart())*Math.PI*2/(name.endsWith("marche")?18:name.endsWith("course")?7.2:name.endsWith("epaule")?5.2:12)),6);
            wanted=Math.max(wanted,near*speed*(.44+.56*beat));
        }
        strength+=(wanted-strength)*(1-Math.exp(-.96*Math.max(0,time-last)));
        last=time;
        double a=strength*scale;
        if(a<.0001)return;
        ev.setPitch(ev.getPitch()+(float)(a*(.24*Math.sin(time*1.73)+.08*Math.sin(time*2.39))));
        ev.setRoll(ev.getRoll()+(float)(a*.103*Math.sin(time*1.21)));
    }
}
