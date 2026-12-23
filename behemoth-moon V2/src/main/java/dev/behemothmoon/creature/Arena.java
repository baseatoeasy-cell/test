package dev.behemothmoon.creature;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import dev.behemothmoon.client.glb.GlbPose;

@Mod.EventBusSubscriber(modid="behemothmoon",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class Arena {
    private static SimpleSoundInstance track;
    private static int score;
    private static float eclipse;
    private static final RegieVerdict direction=new RegieVerdict();
    private static void pov(Minecraft mc, boolean inWaves) {
        var view=direction.advance(inWaves,mc.options.getCameraType()==CameraType.THIRD_PERSON_BACK);
        if(view==RegieVerdict.View.UNCHANGED)return;
        boolean rear=view==RegieVerdict.View.BACK;
        mc.options.setCameraType(rear?CameraType.THIRD_PERSON_BACK:CameraType.FIRST_PERSON);
        if(mc.level!=null && mc.player!=null){
            mc.gameRenderer.checkEntityPostEffect(rear?null:mc.getCameraEntity());
            mc.levelRenderer.needsUpdate();
        }
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        pov(Minecraft.getInstance(),false);
    }
    public static void home(Object entity, GlbPose pose,float partial){
        if(!(entity instanceof Korvath k)||!("korvath.rappel".equals(k.sourceClip())||"korvath.jugement".equals(k.sourceClip())))return;
        var d=k.course();
        Doctrine.shift(pose.positions[0][0],k.sourceTime(partial)*20,d.x,d.y,d.z);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        Minecraft mc=Minecraft.getInstance();
        if(e.phase!=TickEvent.Phase.END)return;
        if(mc.level==null || mc.player==null || mc.player.isSpectator() || !mc.player.isAlive()
                || mc.getCameraEntity()!=mc.player)pov(mc,false);
        if(mc.isPaused())return;
        boolean waves=false;
        int tier=0;boolean silence=false;double nearest=48*48;
        if(mc.level!=null&&mc.player!=null){
            var r=mc.level.random;var o=mc.player.position();
            for(Korvath k:mc.level.getEntitiesOfClass(Korvath.class,mc.player.getBoundingBox().inflate(48))){
                double range=k.distanceToSqr(mc.player);
                if(!k.isAlive()||k.variant()==0)continue;
                Vec3 c=k.position();
                if("korvath.verdict".equals(k.sourceClip()) && mc.getCameraEntity()==mc.player &&
                       mc.player.isAlive() && !mc.player.isSpectator()){
                    Vec3 diff=o.subtract(c.add(Vec3.directionFromRotation(0,k.getYRot()).scale(2.878)));
                    waves|=RegieVerdict.waves(k.sourceTime(0)*20.0+.0001,diff.horizontalDistanceSqr(),diff.y);
                }
                if(k.onGround()&&k.groundSpeed()>.01 && k.tickCount%3==0)
                    mc.level.addParticle(ParticleTypes.POOF,c.x+r.nextDouble()-.5,c.y+.12,c.z+r.nextDouble()-.5,0,.026,0);
                if(k.variant()>1)for(int i=0;i<(k.variant()-1)*2;i++){
                    double a=r.nextDouble()*6.283;
                    mc.level.addParticle(ParticleTypes.FLAME,c.x+1.14*Math.sin(a),c.y+r.nextDouble()*3.47,c.z+1.14*Math.cos(a),0,.064,0);
                }
                if(range<nearest){nearest=range;tier=k.variant();silence="korvath.verdict".equals(k.sourceClip());}
            }
            for(int i=0;i<2*tier;i++){
                double a=r.nextDouble()*6.283185,rad=r.nextDouble()*12;
                mc.level.addParticle(ParticleTypes.ASH,o.x+rad*Math.sin(a),o.y+r.nextDouble()*8,o.z+rad*Math.cos(a),0,-.013,0);
            }
        }
        pov(mc,waves);
        eclipse=mc.level==null?0:eclipse+(.16f*tier-eclipse)*.054f;
        int wanted=silence?0:tier;
        var mgr=mc.getSoundManager();
        if(wanted!=score||track!=null&&!mgr.isActive(track)){
            if(track!=null)mgr.stop(track);
            track=null;score=wanted;
            if(score>0){
                track=SimpleSoundInstance.forMusic(SoundEvent.createVariableRangeEvent(new ResourceLocation("behemothmoon","creature.korvath.musique_"+score)));
                mgr.play(track);
            }
        }
    }
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e){
        e.setRed(e.getRed()*(1-.45f*eclipse));e.setGreen(e.getGreen()*(1-eclipse));e.setBlue(e.getBlue()*(1-.86f*eclipse));
    }
    private static void quad(BufferBuilder buf,Matrix4f mat,double a,double r,double b,double s,double y,double h,int green,int alpha){
        vertex(buf,mat,a,r,y,green,alpha);vertex(buf,mat,b,r,y,green,alpha);
        vertex(buf,mat,b,s,h,green,alpha);vertex(buf,mat,a,s,h,green,alpha);
    }
    private static void vertex(BufferBuilder buf,Matrix4f mat,double a,double r,double h,int g,int alpha){
        buf.vertex(mat,(float)(r*Math.cos(a)),(float)h,(float)(r*Math.sin(a))).color(255,g,27,alpha).endVertex();
    }
    @SubscribeEvent public static void draw(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null)return;
        for(var boss:mc.level.getEntitiesOfClass(Korvath.class,mc.player.getBoundingBox().inflate(64))){
            if(!boss.isAlive()||!"korvath.verdict".equals(boss.sourceClip()))continue;
            double t=boss.sourceTime(e.getPartialTick())*20;
            if(t<=31||t>=179)continue;
            var stack=e.getPoseStack();
            Vec3 center=boss.position().add(Vec3.directionFromRotation(0,boss.getYRot()).scale(2.878)).subtract(e.getCamera().getPosition());
            stack.pushPose();stack.translate(center.x,center.y+.056,center.z);
            Matrix4f mat=stack.last().pose();
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            try{
                var buf=Tesselator.getInstance().getBuilder();
                buf.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
                for(int j=0;j<18;j++){
                    double a=j*Math.PI/9;
                    for(int i=0;i<Math.min(50,(t-31)*.54);i++){
                        double u=i*.5,r=u+.5,d=.073/(.5+u);
                        double start=a+Math.sin(j*3+i*7)*d*1.52;
                        quad(buf,mat,start,u,start+d,r,0,.013,82,(int)Math.min(207,Math.max(1,(179-t)*8)));
                    }
                }
                for(int k=0;k<3;k++){
                    double age=t-Doctrine.ERUPT[k],r=Doctrine.RINGS[k];
                    if(age< -38 || age>18)continue;
                    for(int i=0;i<144;i++){
                        double a=i*Math.PI/72,b=a+Math.PI/72;
                        int glow=(int)(110+70*Math.cos(age*.58));
                        quad(buf,mat,a,r-1.6,b,r+1.6,.01,.01,53,age<0?66:109);
                        for(double band:new double[]{r-1.6,r+1.6})quad(buf,mat,a,band-.065,b,band+.065,.02,.02,glow,230);
                        double v=(age-(i%4))/14;
                        if(v>=0&&v<1){
                            double x=r+.85*Math.sin(i*31.7);
                            double height=4*v*(1-v)*(3.1+1.59*Math.cos(23.7*i));
                            quad(buf,mat,a,x,b,x-.16,0,height,89,235);
                            quad(buf,mat,a,x+.01,b,x-.08,0,height*.55,219,247);
                        }
                    }
                }
                if(t>=150 && t<178){
                    double x=Math.min(1.,(t-150)/27.),r=25*x*(2-x);
                    for(int i=0;i<192;i++){
                        double a=i*Math.PI/96,b=(i+1)*Math.PI/96;
                        quad(buf,mat,a,Math.max(0,r-.37),b,r+.37,.03,.03,91,181);
                        quad(buf,mat,a,r,b,r+.075,.065,.065,227,251);
                        quad(buf,mat,a,r,b,r+.012,.06,.27+.13*Math.cos(i*2.7+t),175,127);
                    }
                }
                BufferUploader.drawWithShader(buf.end());
            } finally {stack.popPose();RenderSystem.depthMask(true);RenderSystem.enableCull();RenderSystem.disableBlend();}
        }
    }
}
