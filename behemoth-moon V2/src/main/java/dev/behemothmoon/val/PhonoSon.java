package dev.behemothmoon.val;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Une source spatialisée au plus par bloc. Utiliser stream=true dans sounds.json. */
final class PhonoSon extends AbstractTickableSoundInstance {
    private static final Map<PhonoEntite,PhonoSon> actifs=new IdentityHashMap<>();
    private final PhonoEntite bloc;
    private final String cle;
    private final int debut;
    private final long depuis;
    private PhonoSon(PhonoEntite b,ValPhono.Etat s,long now){
        super(SoundEvent.createVariableRangeEvent(new ResourceLocation("behemothmoon","val.phonographe."+s.id())),SoundSource.RECORDS,RandomSource.create());
        var pos=Vec3.atCenterOf(b.getBlockPos());x=pos.x;y=pos.y;z=pos.z;volume=s.volume()*.01f;
        bloc=b;cle=s.id();debut=s.positionMs();depuis=now;
        looping=false;delay=0;pitch=1.0F;
    }
    static void arreter(PhonoEntite b){
        var s=actifs.remove(b);
        if(s!=null){s.stop();Minecraft.getInstance().getSoundManager().stop(s);}
    }
    static void actualiser(PhonoEntite b){
        var mc=Minecraft.getInstance();var l=b.getLevel();
        if(l==null||mc.level!=l||b.isRemoved()||mc.player==null||mc.player.distanceToSqr(Vec3.atCenterOf(b.getBlockPos()))>256){
            arreter(b);return;
        }
        var p=b.lecteur();long now=l.getGameTime();var e=p.instantane(now);
        if(!e.lecture()||e.volume()==0||e.positionMs()>=p.piste().duree_ms()){arreter(b);return;}
        var s=actifs.get(b);
        if(s!=null&&!s.isStopped()&&s.cle.equals(e.id())&&Math.abs((now-s.depuis)*50L+s.debut-e.positionMs())<50){
            s.volume=e.volume()*.01f;return;
        }
        arreter(b);s=new PhonoSon(b,e,now);actifs.put(b,s);mc.getSoundManager().play(s);
    }
    public void tick(){
        if(bloc.isRemoved()||bloc.getLevel()!=Minecraft.getInstance().level||actifs.get(bloc)!=this){
            actifs.remove(bloc,this);stop();
        }
    }
    @Override public CompletableFuture<AudioStream> getStream(SoundBufferLibrary lib,Sound sound,boolean boucle){
        return lib.getStream(sound.getPath(),false).thenApplyAsync(a->{
            try{return debut==0?a:new Reprise(a,debut);}
            catch(IOException e){try{a.close();}catch(IOException ignored){}throw new CompletionException(e);}
        });
    }
    /** Lecture des paquets de Vorbis en tâche de fond. Préserver le surplus du dernier paquet. */
    private static final class Reprise implements AudioStream {
        final AudioStream source;
        ByteBuffer reste;
        Reprise(AudioStream flux,int ms)throws IOException{
            source=flux;var f=flux.getFormat();
            long skip=Math.round(ms*(double)f.getFrameRate()/1000.)*f.getFrameSize();
            while(skip>0){
                ByteBuffer q=flux.read((int)Math.min(65536,skip));
                if(!q.hasRemaining())break;
                int nb=(int)Math.min(q.remaining(),skip);
                skip-=nb;q.position(q.position()+nb);
                if(q.hasRemaining())reste=q.slice().order(q.order());
            }
        }
        public AudioFormat getFormat(){return source.getFormat();}
        public ByteBuffer read(int n)throws IOException{
            if(reste==null)return source.read(n);
            ByteBuffer debut=reste;reste=null;
            if(debut.remaining()>=n)return debut;
            ByteBuffer suite=source.read(n-debut.remaining());
            ByteBuffer tout=ByteBuffer.allocateDirect(debut.remaining()+suite.remaining()).order(debut.order());
            tout.put(debut).put(suite).flip();return tout;
        }
        public void close()throws IOException{source.close();}
    }
}
