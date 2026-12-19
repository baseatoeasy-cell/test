package dev.behemothmoon.val;
import java.util.*;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Un état indépendant par position. Aucun import de classe réservée au client. */
public final class PhonoEntite extends BlockEntity {
    public static final ResourceLocation LISTE=new ResourceLocation("behemothmoon","val/phonographe/catalogue.json");
    public static List<ValPhono.Piste> client=List.of();
    private ValPhono moteur;
    private CompoundTag attente;
    private static Object version;
    private static List<ValPhono.Piste> serveur;
    private Object versionLocale;
    private long prochain;
    public PhonoEntite(BlockPos p,BlockState s){super(PhonoBloc.TYPE.get(),p,s);}
    public ValPhono lecteur(){
        if(level==null)throw new IllegalStateException("Bloc sans niveau");
        Object marque=level.isClientSide?client:level.getServer().getResourceManager();
        if(moteur==null||marque!=versionLocale){
            if(moteur!=null&&attente==null)attente=getUpdateTag();
            if(!level.isClientSide && marque!=version){
                try(var r=level.getServer().getResourceManager().openAsReader(LISTE)){
                    serveur=List.of(new Gson().fromJson(r,ValPhono.Piste[].class));version=marque;
                }catch(Exception exc){throw new IllegalStateException("Catalogue du phonographe",exc);}
            }
            moteur=new ValPhono(level.isClientSide?client:serveur);
            versionLocale=marque;
        }
        if(attente!=null){
            var n=attente;attente=null;
            long maintenant=level.getGameTime();
            long depart=level.isClientSide && n.contains("TickLecture")?Math.min(maintenant,n.getLong("TickLecture")):maintenant;
            moteur.restaurer(new ValPhono.Etat(n.getString("Piste"),n.getInt("Position"),n.getBoolean("Lecture"),
               ValPhono.Mode.values()[Math.floorMod(n.getInt("Mode"),3)],n.getInt("Volume"),depart,n.getLong("Revision")),depart);
        }
        return moteur;
    }
    public void tick(){
        if(level.isClientSide){PhonoBloc.AUDIO.accept(this);return;}
        if(lecteur().avancer(level.getGameTime()))publier();
    }
    public void recevoir(ServerPlayer joueur,ValPhono.Ordre ordre){
        if(level==null||joueur.level()!=level||joueur.isSpectator()||isRemoved())return;
        double d=joueur.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5);
        long now=level.getGameTime();
        if(now<prochain)return;
        if(lecteur().executer(ordre,now,d,level.mayInteract(joueur,worldPosition))){prochain=now+1;publier();}
    }
    private void publier(){
        setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    public void setRemoved(){if(level!=null && level.isClientSide)PhonoBloc.QUITTER.accept(this);super.setRemoved();}
    public void load(CompoundTag n){super.load(n);attente=n.contains("Piste")?n.copy():null;}
    protected void saveAdditional(CompoundTag n){
        super.saveAdditional(n);
        if(attente!=null){n.merge(attente);return;}
        if(moteur==null||level==null)return;
        var e=moteur.instantane(level.getGameTime());
        n.putString("Piste",e.id());n.putInt("Position",e.positionMs());n.putBoolean("Lecture",e.lecture());
        n.putInt("Volume",e.volume());n.putInt("Mode",e.mode().ordinal());n.putLong("Revision",e.revision());n.putLong("TickLecture",level.getGameTime());
    }
    public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
