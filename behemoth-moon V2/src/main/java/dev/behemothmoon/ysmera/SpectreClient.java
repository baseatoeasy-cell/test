package dev.behemothmoon.ysmera;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Côté client uniquement. Le modèle et les textures suivent le rechargement du lecteur du mod. */
@Mod.EventBusSubscriber(modid="behemothmoon",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class SpectreClient extends EntityRenderer<SpectreInfernal> {
    private GlbPose pose;
    private static final ResourceLocation EMPTY=new ResourceLocation("minecraft","textures/misc/white.png");
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers ev){
        ev.registerEntityRenderer(SpectreRegistry.TYPE.get(),SpectreClient::new);
    }
    public SpectreClient(EntityRendererProvider.Context c){super(c);shadowRadius=.12f;}
    private GlbModels.Loaded load(){return GlbModels.INSTANCE.get("spectre_infernal");}
    @Override public ResourceLocation getTextureLocation(SpectreInfernal m){
        var model=load();return model==null?EMPTY:model.textures[0];
    }
    @Override public void render(SpectreInfernal m,float yaw,float partial,PoseStack ps,MultiBufferSource buffers,int light){
        var data=load();if(data==null)return;
        if(pose==null||pose.glb()!=data.glb)pose=new GlbPose(data.glb);
        String action=m.clip();
        var clip=data.glb.clips.get(action);if(clip==null)return;
        float age=m.seconds(partial);
        float time=(action.endsWith(".vol")||action.endsWith(".veille"))?
                age%clip.duration:Math.min(age,clip.duration-.0001f);
        pose.rest();pose.apply(clip,time,1f);pose.bake();
        float k=1;
        if(action.endsWith(".sortie"))k=Math.min(1,age/.42f);
        if(action.endsWith(".dissipation"))k=Math.max(0,1-age);
        if(k<.001f)return;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.translate(0,.728*(1-k),0);ps.scale(k,k,k);
        var mesh=data.glb.meshes.get(0).primitives.get(0);
        var mat=data.glb.materials.get(mesh.material);
        pass(ps.last(),buffers.getBuffer(RenderType.entityCutoutNoCull(data.textures[mat.colorTexture])),mesh,light);
        if(mat.emissiveTexture>=0)
            pass(ps.last(),buffers.getBuffer(RenderType.eyes(data.textures[mat.emissiveTexture])),mesh,LightTexture.FULL_BRIGHT);
        ps.popPose();
        super.render(m,yaw,partial,ps,buffers,light);
    }
    private void pass(PoseStack.Pose xf,VertexConsumer out,Glb.Primitive primitive,int light){
        float[] p=pose.positions[0][0],n=pose.normals[0][0],uv=primitive.uvs;
        int[] ix=primitive.indices;
        // RenderType attend des quads. Le dernier sommet est répété pour chaque triangle.
        for(int i=0;i<ix.length;i+=3)for(int j=0;j<4;j++){
            int a=ix[i+Math.min(j,2)],b=3*a;
            out.vertex(xf.pose(),p[b],p[b+1],p[b+2]).color(255,255,255,255)
               .uv(uv[2*a],uv[2*a+1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
               .normal(xf.normal(),n[b],n[b+1],n[b+2]).endVertex();
        }
    }
}
