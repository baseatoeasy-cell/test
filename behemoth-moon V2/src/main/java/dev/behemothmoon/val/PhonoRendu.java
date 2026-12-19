package dev.behemothmoon.val;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Pour le GLB livré, un seul maillage indexé, une primitive, UV et atlas intégrés. */
public final class PhonoRendu implements BlockEntityRenderer<PhonoEntite> {
    private GlbPose pose;
    // Le moteur rend plusieurs blocs avec la même instance de renderer.
    private static final class Bras {
        double horloge;
        float poseBras, disque;
        boolean connu;
    }
    private final java.util.WeakHashMap<PhonoEntite,Bras> bras=new java.util.WeakHashMap<>();
    public PhonoRendu(BlockEntityRendererProvider.Context ctx){}
    public void render(PhonoEntite be,float part,PoseStack ps,MultiBufferSource buffers,int light,int overlay){
        var m=GlbModels.INSTANCE.get("phonographe_ilun");
        if(m==null||be.getLevel()==null||PhonoEntite.client.isEmpty())return;
        if(pose==null||pose.glb()!=m.glb)pose=new GlbPose(m.glb);
        var p=be.lecteur();var e=p.instantane(be.getLevel().getGameTime());
        boolean bouge=e.lecture()||e.positionMs()>0;
        double instant=be.getLevel().getGameTime()+(double)part;
        var a=bras.computeIfAbsent(be,b->new Bras());
        if(!a.connu){
            a.poseBras=bouge?Math.min(.6f,e.positionMs()*.001f):0f;
            a.connu=true;a.horloge=instant;
        }
        float dt=(float)Math.max(0,instant-a.horloge)*.05f;
        a.horloge=instant;
        a.poseBras=Math.max(0f,Math.min(.6f,a.poseBras+(bouge?dt:-dt)));
        if(bouge)a.disque=((e.positionMs()%2000)/1000f+(e.lecture()?part*.05f:0f))%2;
        pose.rest();
        if(bouge || a.poseBras>0f)pose.apply(m.glb.clips.get("lecture"),a.disque,1f);
        else pose.apply(m.glb.clips.get("repos"),0f,1f);
        // Les deux clips du bras ne contiennent aucune clé de rotation du disque.
        if(bouge && a.poseBras<.6f)pose.apply(m.glb.clips.get("demarrer"),a.poseBras,1f);
        else if(!bouge && a.poseBras>0f)pose.apply(m.glb.clips.get("arreter"),.6f-a.poseBras,1f);
        pose.bake();
        var primitive=m.glb.meshes.get(0).primitives.get(0);
        var direction=be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        ps.pushPose();ps.translate(.5,0,.5);ps.mulPose(Axis.YP.rotationDegrees(-direction.toYRot()));
        var mat=ps.last();
        var buffer=buffers.getBuffer(RenderType.entityCutoutNoCull(m.textures[0]));
        float[] pos=pose.positions[0][0],norm=pose.normals[0][0],uv=primitive.uvs;
        for(int i=0;i<primitive.indices.length;i+=3)for(int j=0;j<4;j++){
            int n=primitive.indices[i+Math.min(2,j)],ia=3*n,ib=2*n;
            int lumiere=primitive.joints[n*4]>=3&&e.lecture()?LightTexture.FULL_BRIGHT:light;
            buffer.vertex(mat.pose(),pos[ia],pos[ia+1],pos[ia+2]).color(255,255,255,255)
                .uv(uv[ib],uv[ib+1]).overlayCoords(overlay).uv2(lumiere).normal(mat.normal(),norm[ia],norm[ia+1],norm[ia+2]).endVertex();
        }
        ps.popPose();
    }
}
