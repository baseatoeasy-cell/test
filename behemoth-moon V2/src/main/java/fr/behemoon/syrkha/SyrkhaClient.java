package fr.behemoon.syrkha;

import dev.behemothmoon.client.fx.KharZuulTeinte;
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
import static fr.behemoon.syrkha.SyrkhaModule.id;

@Mod.EventBusSubscriber(modid=SyrkhaModule.MOD,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class SyrkhaClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SyrkhaModule.DRAGON.get(),DragonView::new);
        event.registerEntityRenderer(SyrkhaModule.PART.get(),NoopRenderer::new);
        event.registerEntityRenderer(SyrkhaModule.CINDER.get(),CinderView::new);
    }
    static final ResourceLocation GEO=id("geo/syrkha.geo.json");
    static final ResourceLocation SKIN=id("textures/entity/syrkha.png");
    static final ResourceLocation GLOW=id("textures/entity/syrkha_glowmask.png");
    static final ResourceLocation CLIPS=id("animations/syrkha.animation.json");
    // Khar'Zuul's: torn wings, a pale crust of ash, the last embers (the sources package: anim11/wyverne.py)
    static final ResourceLocation ASH_GEO=id("geo/syrkha_cendre.geo.json");
    static final ResourceLocation ASH_SKIN=id("textures/entity/syrkha_cendre.png");
    static final ResourceLocation ASH_GLOW=id("textures/entity/syrkha_cendre_lueur.png");
    static final ResourceLocation WHITE=id("textures/effect/syrkha_heat.png");
    static final class Model extends GeoModel<Syrkha> {
        @Override public ResourceLocation getModelResource(Syrkha a){return a.ash()?ASH_GEO:GEO;}
        @Override public ResourceLocation getTextureResource(Syrkha a){return a.ash()?KharZuulTeinte.de(ASH_SKIN,KharZuulTeinte.Matiere.CENDRE,KharZuulTeinte.niveau()):SKIN;}
        @Override public ResourceLocation getAnimationResource(Syrkha a){return CLIPS;}
    }
    static final class Heat extends GeoRenderLayer<Syrkha> {
        Heat(DragonView view){super(view);}
        @Override public void render(PoseStack pose,Syrkha d,BakedGeoModel model,RenderType original,
             MultiBufferSource source,VertexConsumer ignored,float pt,int light,int overlay) {
            if(d.isInvisible())return;
            RenderType rt=RenderType.eyes(d.ash()?KharZuulTeinte.de(ASH_GLOW,KharZuulTeinte.Matiere.LUEUR,KharZuulTeinte.niveau()):GLOW);
            float strength=switch(d.action()){
                case SLEEP -> .23f;
                case VOLLEY,FIRE,CRY,GUST,STING -> 1f;
                case DEATH -> Mth.clamp(1f-(d.time()+pt)/62,0,1);
                default -> .70f-.19f*(float)Math.cos((d.time()+pt)*.085)+.1f*(1-d.getHealth()/d.getMaxHealth());
            };
            getRenderer().reRender(model,pose,source,d,rt,source.getBuffer(rt),pt,LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,strength,strength,strength,1);
        }
    }
    static final class DragonView extends GeoEntityRenderer<Syrkha> {
        DragonView(EntityRendererProvider.Context ctx){super(ctx,new Model());shadowRadius=1.6f;addRenderLayer(new Heat(this));}
        @Override protected float getDeathMaxRotation(Syrkha d){return 0;}
        @Override protected int getBlockLightLevel(Syrkha d,net.minecraft.core.BlockPos at){return d.ash()?Math.max(11,super.getBlockLightLevel(d,at)):super.getBlockLightLevel(d,at);}
        @Override public void render(Syrkha d,float yaw,float pt,PoseStack pose,MultiBufferSource source,int light) {
            pose.pushPose();
            if(d.ash()) {
                // it grows out of the hole
                float u=Mth.clamp((d.tickCount+pt)/13f,0,1),s=.28f+.72f*u*u*(3-2*u);
                pose.translate(0,2.8f*(1-s),0);pose.scale(s,s,s);
            }
            super.render(d,yaw,pt,pose,source,light);
            pose.popPose();
            if(d.isInvisible())return;
            float age=d.time()+pt;
            Vec3 base=d.getPosition(pt);
            Vec3 mouth=d.point(0,pt).subtract(base);
            Vec3 dir=Vec3.directionFromRotation(0,Mth.rotLerp(pt,d.yBodyRotO,d.yBodyRot));
            HeatMesh fx=new HeatMesh(pose,source,age);fx.soft=d.ash();
            if(d.action()==Act.GLIDE || d.action()==Act.BANK_LEFT || d.action()==Act.BANK_RIGHT || d.action()==Act.SWOOP) {
                for(int i=6;i<8;i++)fx.slipstream(d.point(i,pt).subtract(base),dir);
            }
            // (those of ash breathe his fire: KharZuulScene draws it. From inside, the sides of this mesh were a pale veil over everything)
            boolean his=d.ash()&&dev.behemothmoon.client.fx.KharZuulScene.pret();
            if(d.breathing()&&!his) {
                // v2.33.0 - fire breathed while it hovers
                Vec3 end=d.end(pt).subtract(base);
                if(end.distanceToSqr(mouth)>.36){fx.stream(mouth,end,.6);fx.ring(end,1.8,1.5);}
            }
            switch(d.action()){
                case FIRE -> {
                    if(age>=14 && age<70 && !his){
                        double gain=Mth.clamp(Math.min((age-14)/6,(70-age)/5),0,1);
                        Vec3 end=d.end(pt).subtract(base);
                        if(end.distanceToSqr(mouth)>.36) {
                            fx.stream(mouth,end,.522*gain);
                            fx.ring(end,1.66*gain,1.47*gain);
                        }
                    }
                }
                case VOLLEY -> {
                    for(int release=16;release<=44;release+=14) {
                        float k=1+(age-release)/10;
                        if(k>0 && k<=1)fx.sphere(mouth.add(dir.scale(.55*k)),.848*k);
                    }
                }
                case STING -> {if(age>8&&age<38)fx.trail(age,Mth.rotLerp(pt,d.yBodyRotO,d.yBodyRot));}
                case GUST,LAND,SWOOP -> {
                    boolean gust=d.action()==Act.GUST,swoop=d.action()==Act.SWOOP;
                    if(gust)fx.wind(dir);
                    float u=(age-(gust?16:swoop?25:20))/(gust?18:14);
                    if(u>0&&u<1) {
                        Vec3 center=swoop?d.end(pt).subtract(base):dir.scale(2.14).add(0,.15,0);
                        fx.ring(center,1.5+u*(gust?12:6),1.57*(1-u));
                        fx.sparks(center,u*13);
                    }
                }
                default -> {}
            }
        }
    }
    static final class CinderView extends EntityRenderer<Cinder> {
        CinderView(EntityRendererProvider.Context ctx){super(ctx);shadowRadius=0;}
        @Override public ResourceLocation getTextureLocation(Cinder c){return WHITE;}
        @Override public void render(Cinder c,float yaw,float pt,PoseStack pose,MultiBufferSource source,int light){
            if(c.isInvisible())return;
            double age=c.tickCount+pt;
            HeatMesh fx=new HeatMesh(pose,source,age);
            if(c.impact()==0) {
                fx.sphere(Vec3.ZERO,.848);
                Vec3 back=c.getDeltaMovement().normalize().scale(-Math.min(4.59,age*1.57));
                if(back.lengthSqr()>.01)fx.stream(Vec3.ZERO,back,.178);
            } else {
                double dt=c.impact()-1+pt,k=dt/13.;
                if(dt<8)fx.sphere(Vec3.ZERO,3.54*Mth.clamp(Math.min((dt+.8)/2,(8-dt)/5),0,1));
                fx.ring(Vec3.ZERO,k*6.67,2.77*(1-k));
                fx.sparks(Vec3.ZERO,dt);
            }
        }
    }
}
