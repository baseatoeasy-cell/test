package dev.behemothmoon.val;
import java.util.*;
import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class PhonoEcran extends Screen {
    public record Atlas(Map<String,int[]> zones,Map<String,int[]> sprites){}
    private static Atlas atlas;
    private static ResourceManager version;
    private static final ResourceLocation IMAGE=new ResourceLocation("behemothmoon","textures/gui/phonographe_ilun.png");
    public static void raccorder(){
        PhonoBloc.OUVRIR=b->{charger();Minecraft.getInstance().setScreen(new PhonoEcran(b));};
        PhonoBloc.AUDIO=b->{charger();PhonoSon.actualiser(b);};
        PhonoBloc.QUITTER=PhonoSon::arreter;
    }
    private static void charger(){
        var rm=Minecraft.getInstance().getResourceManager();
        if(version==rm)return;
        try(var a=rm.openAsReader(new ResourceLocation("behemothmoon","val/phonographe/atlas.json"));
            var b=rm.openAsReader(PhonoEntite.LISTE)){
            var gson=new Gson();atlas=gson.fromJson(a,Atlas.class);
            PhonoEntite.client=List.of(gson.fromJson(b,ValPhono.Piste[].class));version=rm;
        }catch(Exception e){throw new IllegalStateException("Ressources du phonographe",e);}
    }
    private final PhonoEntite bloc;
    private final ValPhonoVue vue;
    private GuiGraphics g;
    private float taille;
    private int gauche,haut,dernier;
    private PhonoEcran(PhonoEntite b){
        super(Component.translatable("screen.behemothmoon.phonographe_ilun"));bloc=b;
        vue=new ValPhonoVue(atlas.zones(),atlas.sprites(),(x,y,w,h,u,v,a,c)->g.blit(IMAGE,x,y,w,h,(float)u,(float)v,a,c,512,512));
        dernier=bloc.lecteur().index();vue.page=dernier/4;
    }
    public boolean isPauseScreen(){return false;}
    protected void init(){
        taille=Math.min(1f,Math.min((width-6)/344f,(height-6)/220f));
        gauche=(int)((width-344*taille)/2);haut=(int)((height-220*taille)/2);
    }
    private int x(double a){return (int)Math.floor((a-gauche)/taille);}
    private int y(double b){return (int)Math.floor((b-haut)/taille);}
    public void tick(){
        var p=minecraft.player;
        if(bloc.isRemoved()||p==null||minecraft.level!=bloc.getLevel()||p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(bloc.getBlockPos()))>64)onClose();
    }
    public void render(GuiGraphics gg,int mx,int my,float part){
        renderBackground(gg);
        var p=bloc.lecteur();if(p.index()!=dernier){dernier=p.index();vue.page=dernier/4;}
        g=gg;g.pose().pushPose();g.pose().translate(gauche,haut,0);g.pose().scale(taille,taille,1f);
        vue.dessiner(p,bloc.getLevel().getGameTime(),x(mx),y(my));
        g.pose().popPose();
        String key=vue.cible(x(mx),y(my),p.titres.size());
        // v2.33.0 - the hints in the player's language
        String k="screen.behemothmoon.phonographe_ilun.";
        Component hint=switch(key){
            case "fermer"->Component.translatable(k+"fermer");
            case "mode"->Component.translatable(k+"mode");
            case "avant"->Component.translatable(k+"avant");
            case "suite"->Component.translatable(k+"suite");
            case "lecture"->Component.translatable(k+(p.etat().lecture()?"pause":"lecture"));
            case "stop"->Component.translatable(k+"stop");
            case "son","volume"->Component.translatable(k+"volume",p.etat().volume());
            case "retour"->Component.translatable(k+"retour");
            case "page"->Component.translatable(k+"page");
            case "t0","t1","t2","t3"->vue.page*4+key.charAt(1)-48<p.titres.size()?Component.literal(p.piste(vue.page*4+key.charAt(1)-48).titre()):null;
            default->null;
        };
        if(hint!=null)g.renderTooltip(font,hint,mx,my);
        g=null;
    }
    public boolean mouseClicked(double mx,double my,int bouton){
        if(bouton!=0)return false;var p=bloc.lecteur();int x=x(mx),y=y(my);
        if("fermer".equals(vue.cible(x,y,p.titres.size()))){onClose();return true;}
        var ordre=vue.clic(p,x,y);if(ordre!=null)PhonoOrdre.envoyer(bloc,ordre);
        return true;
    }
}
