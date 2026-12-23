package dev.behemothmoon.ysmera;

import java.util.*;

/** Une instance par Ysmera. Tous les appels se font sur le fil serveur. */
public final class YsmeraCombat {
    public static final int LOCK_TICKS = 400, BIND_TICK = 32, WARNING = 11;
    public static final double CHAIN_HP = 200, RANGE = 16, HIT_RADIUS = 1.55;
    public enum Phase {
        I(1.15, 2, 17, .89), II(1.30, 3, 12, 1.35), III(1.40, 5, 8, 1.93);
        public final double factor, beamWidth;
        public final int count, interval;
        Phase(double f,int n,int delay,double w){factor=f;count=n;interval=delay;beamWidth=w;}
    }
    public enum Spell {
        RAY("ysmera.rayon",112), STORM("ysmera.feu_celeste",216), BIND("ysmera.chaines",72),
        SPECTRES("ysmera.spectres",84), ASCENSION("ysmera.ascension",144), ECLIPSE("ysmera.eclipse",164);
        public boolean transition(){return this==ASCENSION||this==ECLIPSE;}
        public final int ticks;
        public final String clip;
        Spell(String c,int n){clip=c;ticks=n;}
    }
    public enum End { DAMAGE, TIME, LEFT, RESET }
    public record Pos(double x,double y,double z){
        public double squaredXZ(Pos q){
            double dx=x-q.x, dz=z-q.z;
            return dx*dx+dz*dz;
        }
    }
    /** Liste fournie par le serveur, filtrée sur l'arène, le monde et l'éligibilité. */
    public record Player(UUID id,Pos feet,Pos chest,boolean chainable) {}
    public record Base(double maxHP,double speed,double armor,double damage){
        public Base {
            for (double d:new double[]{maxHP,speed,armor,damage})
                if(!Double.isFinite(d)||d<0) throw new IllegalArgumentException("Invalid base stat");
            if(maxHP<=0) throw new IllegalArgumentException("Invalid HP");
        }
    }
    public record Stats(Phase phase,double maxHP,double hp,double speed,double armor,double damage) {}
    public record Chain(UUID owner,Pos anchor,double hp,long expires) {}
    public record Release(UUID owner,End reason) {}
    public record Ray(UUID target,Pos destination,double width,boolean hit,double damage) {}
    public record Bolt(long impact,Pos ground,int index) {}
    public record Gate(Phase rank,boolean engraver) {
        public String id(){return "behemothmoon:"+(engraver?"graveur_des_sceaux":"aiguilleur_de_sang");}
    }
    public record Spirit(int index,int total,UUID enemy) {}
    public record Frame(Spell spell,int age,Phase phase,List<UUID> charging,Ray ray,
                        List<Bolt> warnings,List<Bolt> impacts,
                        List<Chain> held,List<Release> released,boolean invulnerable,
                        List<Gate> mages,List<Spirit> spirits) {}
    @FunctionalInterface public interface Floor { Pos project(double x,double z,double referenceY); }
    private final Base base;
    private Phase phase=Phase.I;
    private final Map<UUID,Chain> links=new LinkedHashMap<>();
    private final List<Release> released=new ArrayList<>();
    private final List<Bolt> pending=new ArrayList<>();
    private long clock=Long.MIN_VALUE, start, nextWave, bindAfter=Long.MIN_VALUE;
    private int volley;
    private Spell spell;
    private UUID target;
    public YsmeraCombat(Base stats) {base=Objects.requireNonNull(stats);}
    public Phase phase(){return phase;}
    public boolean busy(long now){return spell!=null && now<start+spell.ticks;}
    public Collection<Chain> links(){return List.copyOf(links.values());}
    private Phase goal=Phase.I;
    private final EnumSet<Phase> called=EnumSet.noneOf(Phase.class);
    private int spiritIndex;
    public boolean changing(long now){return busy(now)&&spell.transition();}
    public boolean invulnerable(long now){
        if(!busy(now)||now<start)return false;
        long age=now-start;
        return spell.transition() || (spell==Spell.RAY && age>=19 && age<88);
    }
    public static int quantity(Phase p){return 3+p.ordinal();}
    private static Phase threshold(double ratio){
        if(!Double.isFinite(ratio))throw new IllegalArgumentException("Invalid HP fraction");
        return ratio<=.4000001 ? Phase.III : ratio<=.6000001 ? Phase.II : Phase.I;
    }
    public Stats stats(double fraction){
        if(!Double.isFinite(fraction))throw new IllegalArgumentException("Invalid HP fraction");
        fraction=Math.max(0,Math.min(1,fraction));
        double m=phase.factor;
        return new Stats(phase,base.maxHP*m,base.maxHP*m*fraction,
                         base.speed*m,base.armor*m,base.damage*m);
    }
    /** Avant le choix de l'IA et avant tick. Un double franchissement attend la première réception. */
    public void advance(long now,double ratio){
        if(now<=clock)throw new IllegalArgumentException("advance before tick");
        if(ratio<=0)return;
        Phase next=threshold(ratio);
        if(next.ordinal()>goal.ordinal())goal=next;
        if(changing(now))return;
        if(goal.ordinal()>phase.ordinal()){
            start=now;spell=phase==Phase.I?Spell.ASCENSION:Spell.ECLIPSE;
            target=null;pending.clear();
        }
    }
    private void reinforce(Phase rank,List<Gate> requests){
        if(called.add(rank)){
            requests.add(new Gate(rank,true));requests.add(new Gate(rank,false));
        }
    }
    /** Appeler avant tick(now). Les entraves ont leur propre horloge. */
    public boolean cast(Spell action,long now,UUID aimed){
        Objects.requireNonNull(action);
        if(goal.ordinal()>phase.ordinal()||action.transition()||now<=clock||busy(now)||action==Spell.RAY&&aimed==null)return false;
        if(action==Spell.BIND && (now<bindAfter||!links.isEmpty()))return false;
        start=now;spell=action;target=aimed;volley=spiritIndex=0;nextWave=now+33;
        return true;
    }
    private void free(UUID id,End cause){
        if(links.remove(id)!=null)released.add(new Release(id,cause));
    }
    /** Dégâts finaux calculés côté serveur. Un seul coup validé par attaque. */
    public boolean damage(UUID owner,double amount,long now){
        Chain c=links.get(owner);
        if(c==null||!Double.isFinite(amount)||amount<=0||now<clock)return false;
        if(now>=c.expires){free(owner,End.TIME);return false;}
        if(amount>=c.hp)free(owner,End.DAMAGE);
        else links.put(owner,new Chain(owner,c.anchor,c.hp-amount,c.expires));
        return true;
    }
    public void leave(UUID id){free(id,End.LEFT);}
    public List<Release> reset(){
        for(UUID id:List.copyOf(links.keySet()))free(id,End.RESET);
        phase=goal=Phase.I;called.clear();spiritIndex=0;spell=null;target=null;pending.clear();
        clock=bindAfter=Long.MIN_VALUE;
        return drain();
    }
    private List<Release> drain(){
        List<Release> out=List.copyOf(released);released.clear();return out;
    }
    /** Une fois par tick, même si le lanceur n'a plus de cible. */
    public Frame tick(long now,Pos origin,Collection<Player> fighters,Floor terrain){
        if(now<=clock)throw new IllegalArgumentException("Tick already processed");
        clock=now;
        if(!busy(now)){spell=null;target=null;}
        var roster=new LinkedHashMap<UUID,Player>();
        for(Player f:fighters)roster.put(f.id,f);
        for(Chain c:List.copyOf(links.values())){
            if(!roster.containsKey(c.owner))free(c.owner,End.LEFT);
            else if(now>=c.expires)free(c.owner,End.TIME);
        }
        int age=spell==null?-1:(int)(now-start);
        var mages=new ArrayList<Gate>();
        var spirits=new ArrayList<Spirit>();
        reinforce(Phase.I,mages);
        if(spell==Spell.ASCENSION||spell==Spell.ECLIPSE){
            boolean third=spell==Spell.ECLIPSE;
            if(age>=(third?84:68))phase=third?Phase.III:Phase.II;
            if(age>=(third?90:74))reinforce(phase,mages);
        }
        if(spell==Spell.SPECTRES){
            var ids=new ArrayList<>(roster.keySet());
            if(target!=null&&ids.remove(target))ids.add(0,target);
            int total=quantity(phase);
            while(spiritIndex<total&&age>=Math.round(36.8+2.6*spiritIndex)){
                if(!ids.isEmpty())spirits.add(new Spirit(spiritIndex,total,ids.get(spiritIndex%ids.size())));
                spiritIndex++;
            }
        }
        Ray ray=null;
        if(spell==Spell.RAY){
            Player p=roster.get(target);
            if(p==null){spell=null;age=-1;target=null;}
            else {
                // Envoi de la direction à chaque tick, y compris pendant la charge.
                boolean hurt=age>=25&&age<=82&&(age-25)%10==0;
                ray=new Ray(p.id,p.chest,phase.beamWidth,hurt,base.damage*phase.factor);
            }
        }
        var charging=new ArrayList<UUID>();
        if(spell==Spell.BIND && age<=BIND_TICK){
            for(Player p:roster.values()){
                if(!p.chainable||p.feet.squaredXZ(origin)>RANGE*RANGE)continue;
                if(age<BIND_TICK)charging.add(p.id);
                else links.putIfAbsent(p.id,new Chain(p.id,p.feet,CHAIN_HP,now+LOCK_TICKS));
            }
            // Intervalle minimal entre deux captures, même si tout le groupe se libère tôt.
            if(age==BIND_TICK)bindAfter=now+LOCK_TICKS;
        }
        var warnings=new ArrayList<Bolt>();
        if(spell==Spell.STORM && nextWave-start<=132 && now>=nextWave-WARNING){
            int n=phase.count;
            for(int j=0;j<n;j++){
                double a=2.39996323*volley+Math.PI*2*j/n+.29;
                double r=4.3+11.5*((volley*7+j*11+4)%19)/18.;
                Pos floor=terrain.project(origin.x+r*Math.sin(a),origin.z+r*Math.cos(a),origin.y);
                if(floor==null)continue; // Aucun bloc valide ou zone non chargée.
                Bolt b=new Bolt(nextWave,floor,volley*8+j);
                warnings.add(b);pending.add(b);
            }
            volley++;nextWave+=phase.interval;
        }
        var impacts=new ArrayList<Bolt>();
        pending.removeIf(b->{if(b.impact>now)return false;impacts.add(b);return true;});
        return new Frame(spell,age,phase,List.copyOf(charging),ray,List.copyOf(warnings),
                         List.copyOf(impacts),List.copyOf(links.values()),drain(),
                         invulnerable(now),List.copyOf(mages),List.copyOf(spirits));
    }
}
