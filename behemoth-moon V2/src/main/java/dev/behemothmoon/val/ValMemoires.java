package dev.behemothmoon.val;
import java.util.*;

/** Noyau indépendant du client. L'appelant charge les faits de campagne et les prix V5 du joueur. */
public final class ValMemoires {
    public enum Rang { VOYAGEUR, ALLIE, PROTECTEUR, CHAMPION, HEROS }
    public record Faits(Rang rang, boolean aParleAThalven, boolean aRencontreAelthir,
                        boolean victoireKharZuul, boolean aEntenduRefrain, boolean aRameneLaLanterne,
                        String prochainService, long blessureJusqua, long mortJusqua) {
        public Faits { Objects.requireNonNull(rang); Objects.requireNonNull(prochainService); }
        public boolean permet(String cle) {
            return switch(cle) {
                case "public" -> true;
                case "allie" -> rang.ordinal()>=Rang.ALLIE.ordinal();
                case "protecteur" -> rang.ordinal()>=Rang.PROTECTEUR.ordinal();
                case "thalven" -> aParleAThalven;
                case "aelthir" -> aRencontreAelthir;
                case "victoire" -> victoireKharZuul;
                case "refrain" -> aEntenduRefrain;
                case "eclaireuse" -> aRameneLaLanterne;
                default -> false;
            };
        }
        public int hausse(long tickOverworld) {
            if(mortJusqua>tickOverworld) return 50;
            return blessureJusqua>tickOverworld?25:0;
        }
    }
    public record Entree(String id,String chapitre,String nom,String titre,String bref,
                         String relance,String detail,String renvoi,String si) {}
    public record Signet(String id,boolean detail) {}
    public record Titre(String id,String chapitre,String nom) {}
    public record Position(Rang rang,String service,int hausse) {}
    public record Reponse(Signet page,String question,String texte,Titre voirAussi,Position position) {}
    private final Map<String,Entree> registre=new LinkedHashMap<>();
    private static Titre nom(Entree f){return new Titre(f.id,f.chapitre,f.nom);}
    public ValMemoires(List<Entree> recits){
        for (var f:recits) if(registre.putIfAbsent(f.id,f)!=null) throw new IllegalArgumentException(f.id);
        if(!registre.containsKey("lunes")||!"public".equals(registre.get("lunes").si)) throw new IllegalArgumentException("Accueil absent");
        for(var f:recits) if(!registre.containsKey(f.renvoi))throw new IllegalArgumentException("Renvoi "+f.renvoi);
    }
    public List<Titre> sommaire(Faits faits){
        return registre.values().stream().filter(f->faits.permet(f.si)).map(ValMemoires::nom).toList();
    }
    /** Contrôler distance, PNJ, dimension et session dans le gestionnaire réseau avant cet appel. */
    public Optional<Reponse> consulter(Faits faits,Signet demande,long tickOverworld){
        if(demande==null)return Optional.empty();
        var f=registre.get(demande.id);
        if(f==null||!faits.permet(f.si))return Optional.empty();
        var v=registre.get(f.renvoi);
        var position="place".equals(f.id)?new Position(faits.rang,faits.prochainService,faits.hausse(tickOverworld)):null;
        return Optional.of(new Reponse(demande,demande.detail?f.relance:f.titre,demande.detail?f.detail:f.bref,
            faits.permet(v.si)?nom(v):null,position));
    }
    /** Le dernier feuillet et le signet facultatif appartiennent au joueur, jamais au PNJ. */
    public Reponse reprendre(Faits f, Signet dernier,long maintenant){
        return consulter(f,dernier,maintenant).orElseGet(()->consulter(f,new Signet("lunes",false),maintenant).orElseThrow());
    }

    /** Un seul contrôleur par ancien. Aucun contenu privé dans la pose envoyée aux témoins. */
    public static final class Pupitre {
        public enum Phase {
            LIRE("lire","lire",null,80), SALUT("accueillir","lire",null,60),
            PAGE("tourner","tourner",null,56), SORT("invoquer","relire","invoquer",40),
            LUNES("expliquer","relire","expliquer",120), FIN("dissiper","relire","dissiper",40),
            RETOUR("revenir","revenir",null,56);
            public final String ancien,livre,projection;
            public final int duree;
            Phase(String a,String l,String p,int d){ancien=a;livre=l;projection=p;duree=d;}
        }
        public record Pose(Phase phase,long depart,long serie) {
            public float temps(long tick,float fraction){
                return Math.max(0,Math.min(phase.duree,tick-depart+fraction))/20f;
            }
            public Optional<String> effet(){
                return switch(phase){
                    case LIRE,LUNES->Optional.empty();
                    default->Optional.of("val.memoires."+phase.ancien);
                };
            }
        }
        private Phase phase=Phase.LIRE;
        private long depart,serie;
        private boolean souhaiteLunes;
        private void lancer(Phase p,long date){phase=p;depart=date;serie++;}
        public void accueillir(long tick){if(phase==Phase.LIRE)lancer(Phase.SALUT,tick);}
        public void illustrer(Reponse r,long tick){
            var id=r.page.id;
            if(id.equals("lunes")||id.equals("soleils")){
                if(phase==Phase.SALUT)souhaiteLunes=true;
                else if(phase==Phase.LIRE)lancer(Phase.PAGE,tick);
            }
        }
        public Pose avancer(long tick,boolean maisonPrete,boolean alerte){
            if(!maisonPrete||alerte){
                souhaiteLunes=false;
                if(phase!=Phase.LIRE)lancer(Phase.LIRE,tick);
                return new Pose(phase,depart,serie);
            }
            while(tick-depart>=phase.duree){
                if(phase==Phase.LIRE){depart=tick-(tick-depart)%80;break;}
                long fin=depart+phase.duree;
                Phase suite=switch(phase){
                    case SALUT -> souhaiteLunes?Phase.PAGE:Phase.LIRE;
                    case PAGE -> Phase.SORT;
                    case SORT -> Phase.LUNES;
                    case LUNES -> Phase.FIN;
                    case FIN -> Phase.RETOUR;
                    default -> Phase.LIRE;
                };
                souhaiteLunes=false;lancer(suite,fin);
            }
            return new Pose(phase,depart,serie);
        }
    }
}
