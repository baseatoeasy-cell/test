package fr.behemoon.varkhun;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import static fr.behemoon.varkhun.VarkhunModule.id;

@Mod.EventBusSubscriber(modid=VarkhunModule.MOD,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VarkhunClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(VarkhunModule.DRAGON.get(),DragonView::new);
        event.registerEntityRenderer(VarkhunModule.PART.get(),NoopRenderer::new);
        event.registerEntityRenderer(VarkhunModule.SUN.get(),SunView::new);
    }
    static final ResourceLocation GEO=id("geo/varkhun.geo.json");
    static final ResourceLocation SKIN=id("textures/entity/varkhun.png");
    static final ResourceLocation GLOW=id("textures/entity/varkhun_glowmask.png");
    static final ResourceLocation CLIPS=id("animations/varkhun.animation.json");
    static final ResourceLocation WHITE=id("textures/effect/varkhun_heat.png");
    static final class Model extends GeoModel<Varkhun> {
        @Override public ResourceLocation getModelResource(Varkhun a){return GEO;}
        @Override public ResourceLocation getTextureResource(Varkhun a){return SKIN;}
        @Override public ResourceLocation getAnimationResource(Varkhun a){return CLIPS;}
    }
    static final class Heat extends GeoRenderLayer<Varkhun> {
        Heat(DragonView view){super(view);}
        @Override public void render(PoseStack pose,Varkhun d,BakedGeoModel model,RenderType original,
             MultiBufferSource source,VertexConsumer ignored,float pt,int light,int overlay) {
            if(d.isInvisible())return;
            RenderType rt=RenderType.eyes(GLOW);
            float strength=switch(d.action()){
                case SLEEP -> .23f;
                case ORB,FLAME,ROAR,QUAKE -> 1f;
                case DEATH -> Mth.clamp(1f-(d.time()+pt)/76,0,1);
                default -> .70f-.19f*(float)Math.cos((d.time()+pt)*.085)+.1f*(1-d.getHealth()/d.getMaxHealth());
            };
            getRenderer().reRender(model,pose,source,d,rt,source.getBuffer(rt),pt,LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,strength,strength,strength,1);
        }
    }
    static final class DragonView extends GeoEntityRenderer<Varkhun> {
        DragonView(EntityRendererProvider.Context ctx){super(ctx,new Model());shadowRadius=4;addRenderLayer(new Heat(this));}
        @Override protected float getDeathMaxRotation(Varkhun d){return 0;}
        @Override public void render(Varkhun d,float yaw,float pt,PoseStack pose,MultiBufferSource source,int light) {
            pose.pushPose();
            // v2.34.0 - bank and pitch in flight, about the body's centre
            float bank=Mth.lerp(pt,d.bankO,d.bank),tilt=Mth.lerp(pt,d.tiltO,d.tilt);
            if(Math.abs(bank)>.1f||Math.abs(tilt)>.1f) {
                float by=(float)Math.toRadians(Mth.rotLerp(pt,d.yBodyRotO,d.yBodyRot));
                float fx=-Mth.sin(by),fz=Mth.cos(by);
                pose.translate(0,7,0);
                pose.mulPose(new org.joml.Quaternionf().rotateAxis((float)Math.toRadians(bank),fx,0,fz));
                pose.mulPose(new org.joml.Quaternionf().rotateAxis((float)Math.toRadians(tilt),fz,0,-fx));
                pose.translate(0,-7,0);
            }
            super.render(d,yaw,pt,pose,source,light);
            pose.popPose();
            if(d.isInvisible())return;
            float age=d.time()+pt;
            Vec3 base=d.getPosition(pt);
            Vec3 mouth=d.point(0,pt).add(d.headAxis(pt).scale(.8)).subtract(base);
            Vec3 dir=Vec3.directionFromRotation(0,Mth.rotLerp(pt,d.yBodyRotO,d.yBodyRot));
            HeatMesh fx=new HeatMesh(pose,source,age);
            if(d.breathing()) {
                // v2.33.0 - fire breathed from the air
                Vec3 end=d.end(pt).subtract(base);
                if(end.distanceToSqr(mouth)>.1){fx.stream(mouth,end,1);fx.ring(end,3.4,1.5);}
            }
            switch(d.action()) {
                case ORB -> {
                    if(age>=8&&age<28){
                        double f=Mth.clamp((age-8)/18,0,1);
                        fx.sphere(mouth.add(dir.scale(1.19*f)),2.17*f);
                    }
                }
                case FLAME -> {
                    if(age>=20&&age<88) {
                        double s=Mth.clamp(Math.min((age-20)/6,(88-age)/6),0,1);
                        Vec3 end=d.end(pt).subtract(base);
                        if(end.distanceToSqr(mouth)>.1){
                            fx.stream(mouth,end,s);fx.ring(end,3.8*s,1.66*s);
                        }
                    }
                }
                case QUAKE -> {
                    Vec3 anchor=dir.scale(5).add(0,.27,0);
                    if(age>10 && age<35)fx.ring(anchor,4,.32);
                    if(age>=35&&age<62) {
                        double f=(age-35)/27.;
                        fx.ring(anchor,4+26*f,3.6*(1-f));
                        fx.ring(anchor,3+24*f,1.2*(1-f));
                    }
                }
                case TAIL -> {
                    if(age>=15&&age<42)fx.trail(age,Mth.rotLerp(pt,d.yBodyRotO,d.yBodyRot));
                }
                case LAND -> {if(age>=23&&age<42)fx.ring(new Vec3(0,.28,0),4+(age-23)*.86,1.5*(42-age)/19);}
                case DIVE -> {if(age>=28&&age<45)fx.ring(d.end(pt).subtract(base),4+(age-28)*.92,1.9*(45-age)/17);}
                default -> {}
            }
        }
    }
    static final class SunView extends EntityRenderer<BlackSun> {
        SunView(EntityRendererProvider.Context ctx){super(ctx);}
        @Override public ResourceLocation getTextureLocation(BlackSun unused){return WHITE;}
        @Override public void render(BlackSun e,float yaw,float pt,PoseStack stack,MultiBufferSource source,int light) {
            HeatMesh fx=new HeatMesh(stack,source,e.tickCount+pt);
            if(e.impact()==0) {
                fx.sphere(Vec3.ZERO,2.14);
                Vec3 back=e.getDeltaMovement().normalize().scale(-7);
                if(back.lengthSqr()>1)fx.stream(Vec3.ZERO,back,.43);
            }else{
                double t=e.impact()-1+pt;
                if(t<11)fx.sphere(Vec3.ZERO,2.1+5.7*Math.sin(t*Math.PI/11));
                fx.ring(Vec3.ZERO,1+17*t/20,4.2*(1-t/20));
                fx.ring(Vec3.ZERO,1+13*t/20,2.4*(1-t/20));
                fx.sparks(Vec3.ZERO,t);
            }
        }
    }
}

