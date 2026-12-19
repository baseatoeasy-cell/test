package dev.behemothmoon.val;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public record PhonoOrdre(BlockPos pos,ValPhono.Ordre ordre){
    private static SimpleChannel reseau;
    public static void envoyer(PhonoEntite be,ValPhono.Ordre ordre){
        reseau.sendToServer(new PhonoOrdre(be.getBlockPos(),ordre));
    }
    public static void enregistrer(SimpleChannel canal,int id){
        reseau=canal;
        canal.registerMessage(id,PhonoOrdre.class,(p,b)->{
            b.writeBlockPos(p.pos);b.writeEnum(p.ordre.action());b.writeInt(p.ordre.valeur());b.writeLong(p.ordre.revision());
        },b->new PhonoOrdre(b.readBlockPos(),new ValPhono.Ordre(b.readEnum(ValPhono.Action.class),b.readInt(),b.readLong())),
        (p,ref)->{
            var ctx=ref.get();var joueur=ctx.getSender();
            if(joueur!=null)ctx.enqueueWork(()->{
                var monde=joueur.serverLevel();
                if(monde.hasChunkAt(p.pos)&&monde.getBlockEntity(p.pos) instanceof PhonoEntite bloc)bloc.recevoir(joueur,p.ordre);
            });
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
