package dev.behemothmoon.val;
import java.util.*;
import static dev.behemothmoon.val.ValPhono.*;

/** Même atlas et mêmes coordonnées que la démonstration. Unités d'interface de 344 × 220. */
public final class ValPhonoVue {
 public static final int W=344,H=220,ATLAS=512;
 @FunctionalInterface public interface Blit {void copier(int x,int y,int largeur,int hauteur,int u,int v,int w,int h);}
 final Map<String,int[]> zones,sprites;
 final Blit g;
 public int page;
 private int dernierVolume=72;
 public ValPhonoVue(Map<String,int[]> zones, Map<String,int[]> sprites,Blit blit){this.zones=zones;this.sprites=sprites;this.g=blit;}
 public String cible(int x,int y,int nb){
  for(var z:zones.entrySet()){
   String k=z.getKey();int[] a=z.getValue();
   if((k.equals("retour")||k.equals("page"))&&nb<=4)continue;
   if(k.matches("t[0-3]")&&page*4+k.charAt(1)-48>=nb)continue;
   if(x>=a[0]&&x<a[0]+a[2]&&y>=a[1]&&y<a[1]+a[3])return k;
  }
  return "";
 }
 private void img(String id,int x,int y,int w,int h){
  int[] a=sprites.get(id);if(w!=0&&h!=0)g.copier(x,y,w<0?a[2]:w,h<0?a[3]:h,a[0],a[1],a[2],a[3]);
 }
 void img(String id,int x,int y){img(id,x,y,-1,-1);}
 static String min(int ms){int s=ms/1000;return s/60+":"+(s%60<10?"0":"")+s%60;}
 String glyphe(int f,char c){String k="f"+f+"_"+(int)c;return sprites.containsKey(k)?k:"f"+f+"_63";}
 int largeur(String t){int z=-1;for(int i=0;i<t.length();i++)z+=sprites.get(glyphe(0,t.charAt(i)))[2]+1;return z;}
 void texte(String t,int x,int y,int f,boolean fin,int max){
  int n=0,r=-1;
  for(;n<t.length();n++){r+=sprites.get(glyphe(0,t.charAt(n)))[2]+1;if(r>max)break;}
  if(n<t.length()){t=t.substring(0,n);while(!t.isEmpty()&&largeur(t+"…")>max)t=t.substring(0,t.length()-1);t+="…";}
  if(fin)x-=largeur(t);
  for(int j=0;j<t.length();j++){String k=glyphe(f,t.charAt(j));img(k,x,y-2);x+=sprites.get(k)[2]+1;}
 }
 void texte(String t,int x,int y,int f){texte(t,x,y,f,false,200);}
 static String h(String k,String actif){return k.equals(actif)?"1":"0";}
 public void dessiner(ValPhono p,long tick,int curseurX,int curseurY){
  Etat e=p.instantane(tick);
  int index=p.index(),n=p.titres.size(),pages=(n+3)/4,pos=e.positionMs();
  page=Math.min(pages-1,Math.max(0,page));String sur=cible(curseurX,curseurY,n);
  img("fond",0,0);img(p.piste().pochette(),20,43);
  for(int j=0;j<4;j++){
   int numero=page*4+j;if(numero>=n)break;
   var t=p.piste(numero);int x=138,y=39+29*j;
   boolean act=index==numero,hover=sur.equals("t"+j);
   img("ligne"+(act?1:hover?2:0),x,y);
   img("disque"+List.of("jade","ambre","feuille","amethyste").indexOf(t.pochette()),x+5,y+3);
   texte(t.titre(),x+31,y+5,act?0:4,false,104);texte(t.artiste(),x+31,y+15,act?2:1,false,110);
   if(act&&e.lecture())img("note"+(pos/100%8),x+141,y+6);else if(act||hover)img("page1",x+139,y+5);
   texte(min(t.duree_ms()),x+181,y+10,act?0:1,true,50);
  }
  if(pages>1){
   for(String k:List.of("retour","page"))img(k+h(k,sur),zones.get(k)[0],130);
   img("brun",43,132,56,13);String v=(page+1)+" / "+pages;texte(v,71-largeur(v)/2,135,0);
  }
  for(String k:List.of("fermer","avant","lecture","suite","stop")){
   int[] z=zones.get(k);img((k.equals("lecture")&&e.lecture()?"pause":k)+h(k,sur),z[0],z[1]);
  }
  int m=e.mode().ordinal();
  img(List.of("liste","repete","unique").get(m)+h("mode",sur),20,182);
  texte(List.of("Liste","En boucle","Un titre").get(m),42,187,sur.equals("mode")?2:0);
  texte(min(pos),18,163,0);texte(min(p.piste().duree_ms()),326,163,0,true,50);
  int l=(int)Math.round(pos*245./p.piste().duree_ms());
  img(sur.equals("temps")?"or":"vert",49,165,l,3);img("curseur",43+l,160);
  int vol=e.volume();img("son"+(vol==0?0:vol<50?1:2)+h("son",sur),243,182);
  int iv=(int)Math.round(vol*.55);img("sombre",266,189,56,3);img("vert",266,189,iv,3);img("petit",262+iv,186);
 }
 public Ordre clic(ValPhono p,int x,int y){
  int n=p.titres.size(),pages=(n+3)/4,v=0;
  String k=cible(x,y,n);Action a;
  switch(k){
   case "page","retour" -> {page=Math.floorMod(page+(k.equals("page")?1:-1),pages);return null;}
   case "avant" -> {a=Action.PRECEDENT;page=Math.floorMod(p.index()-1,n)/4;}
   case "suite" -> {a=Action.SUIVANT;page=(p.index()+1)%n/4;}
   case "lecture" -> a=Action.LECTURE;
   case "stop" -> a=Action.STOP;
   case "mode" -> a=Action.MODE;
   case "temps" -> {a=Action.POSITION;v=(int)Math.min(p.piste().duree_ms()-1,Math.max(0,Math.round((x-49)*(double)p.piste().duree_ms()/245.0)));}
   case "son" -> {a=Action.VOLUME;if(p.etat().volume()==0)v=dernierVolume;else dernierVolume=p.etat().volume();}
   case "volume" -> {a=Action.VOLUME;v=Math.min(100,Math.max(0,(int)Math.round((x-266)*100./55)));}
   case "t0","t1","t2","t3" -> {a=Action.CHOISIR;v=page*4+k.charAt(1)-48;}
   default -> {return null;}
  }
  return new Ordre(a,v,p.etat().revision());
 }
}
