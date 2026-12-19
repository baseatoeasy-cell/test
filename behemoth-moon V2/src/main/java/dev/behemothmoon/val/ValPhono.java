package dev.behemothmoon.val;
import java.util.*;

/** État d'un phonographe, sans classe client. Le serveur détient le catalogue. */
public final class ValPhono {
 public enum Action { CHOISIR, LECTURE, STOP, SUIVANT, PRECEDENT, MODE, POSITION, VOLUME }
 public enum Mode { LISTE, BOUCLE, UNIQUE }
 public record Piste(String id,String titre,String artiste,int duree_ms,String pochette) {
  public Piste {
   if(id==null || !id.matches("[a-z0-9_]{1,60}") || duree_ms<100 || titre.isBlank() || artiste.isBlank()
     || !List.of("jade","ambre","feuille","amethyste").contains(pochette))throw new IllegalArgumentException("Piste incorrecte");
  }
 }
 public record Etat(String id,int positionMs,boolean lecture,Mode mode,int volume,long origineTick,long revision) {
  public int position(long tick,int duree){return lecture?(int)Math.min(duree,positionMs+Math.max(0,tick-origineTick)*50L):positionMs;}
 }
 public record Ordre(Action action,int valeur,long revision) {}
 public final List<Piste> titres;
 private final Map<String,Integer> ids=new HashMap<>();
 private Etat e;
 public ValPhono(List<Piste> listes){
  titres=List.copyOf(listes);if(titres.isEmpty())throw new IllegalArgumentException("Catalogue vide");
  for(int i=0;i<titres.size();i++)if(ids.put(titres.get(i).id(),i)!=null)throw new IllegalArgumentException("Doublon");
  e=new Etat(titres.get(0).id(),0,false,Mode.LISTE,72,0,0);
 }
 public Etat etat(){return e;}
 public int index(){return ids.get(e.id());}
 public Piste piste(){return titres.get(index());}
 public void restaurer(Etat s,long tick){
  int i=ids.getOrDefault(s.id(),-1);if(i<0){e=new Etat(titres.get(0).id(),0,false,Mode.LISTE,72,tick,e.revision()+1);return;}
  e=new Etat(s.id(),Math.max(0,Math.min(piste(i).duree_ms()-1,s.positionMs())),s.lecture(),s.mode(),Math.max(0,Math.min(s.volume(),100)),tick,s.revision());
 }
 public Piste piste(int i){return titres.get(i);}
 public Etat instantane(long tick){return new Etat(e.id(),e.position(tick,piste().duree_ms()),e.lecture(),e.mode(),e.volume(),tick,e.revision());}
 public boolean avancer(long tick){
  if(!e.lecture())return false;
  long instant=e.positionMs()+Math.max(0,tick-e.origineTick())*50L;
  if(instant<piste().duree_ms())return false;
  int i=index();boolean play=true;
  switch(e.mode()){
   case UNIQUE -> {instant=0;play=false;}
   case BOUCLE -> instant%=piste().duree_ms();
   case LISTE -> {
    long cycle=0;for(Piste p:titres)cycle+=p.duree_ms();instant%=cycle;
    while(instant>=piste(i).duree_ms()){instant-=piste(i).duree_ms();i=(i+1)%titres.size();}
   }
  }
  e=new Etat(piste(i).id(),(int)instant,play,e.mode(),e.volume(),tick,e.revision()+1);return true;
 }
 /** Le raccord réseau contrôle aussi le bloc, la dimension et l'autorisation du joueur. */
 public boolean executer(Ordre o,long tick,double distanceCarree,boolean interactionAutorisee){
  if(!interactionAutorisee || !Double.isFinite(distanceCarree)||distanceCarree<0||distanceCarree>64 || o==null||o.action()==null||o.revision()!=e.revision())return false;
  int v=o.valeur(),i=index(),p=e.position(tick,piste().duree_ms()),vol=e.volume();
  Mode mode=e.mode();boolean play=e.lecture();
  switch(o.action()){
   case CHOISIR -> {if(v<0||v>=titres.size())return false;i=v;p=0;play=true;}
   case SUIVANT,PRECEDENT -> {i=Math.floorMod(i+(o.action()==Action.SUIVANT?1:-1),titres.size());play=true;p=0;}
   case STOP -> {play=false;p=0;}
   case LECTURE -> play=!play;
   case MODE -> mode=Mode.values()[(mode.ordinal()+1)%3];
   case POSITION -> {if(v<0||v>=piste().duree_ms())return false;p=v;}
   case VOLUME -> {if(v<0||v>100)return false;vol=v;}
  }
  e=new Etat(piste(i).id(),Math.min(p,piste(i).duree_ms()-1),play,mode,vol,tick,e.revision()+1);
  return true;
 }
}
