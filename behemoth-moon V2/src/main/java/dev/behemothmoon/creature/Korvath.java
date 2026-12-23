package dev.behemothmoon.creature;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import dev.behemothmoon.registry.ModCreatures;

/**
 * Korvath, the Scarlet Executioner. v2.36.0 - his fight written anew on Duel (Alexandre, 22/12: "il est lent, il fait que
 * donner des ordres à ses titans"): no more orders, his Titans fight by themselves; he runs, charges with the shoulder,
 * leaps, and chains his hammer's blows at a fighter's pace (tools/v236/tempo.py), three to five in a row by the end.
 * The hammer thrown can now be dodged: it goes where its mark was as it left the hand.
 */
public final class Korvath extends Duel {
    private static final double HEAD=2.878; // (where the hammer comes down, ahead of him)
    private int titans;
    private UUID marked;
    private Vec3 previousHead,adjust=Vec3.ZERO,mark;
    private boolean caught;
    private double leapLength,landingY;
    private static final net.minecraft.network.syncher.EntityDataAccessor<org.joml.Vector3f> CORRECTION=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Korvath.class,net.minecraft.network.syncher.EntityDataSerializers.VECTOR3);

    public static EntityType.EntityFactory<BehemoonCreature> factory(String id){
        if("titan_de_korvath".equals(id))return KorvathTitan::new;
        return "korvath".equals(id) ? Korvath::new : BehemoonCreature::new;
    }
    public Korvath(EntityType<? extends BehemoonCreature> type, Level world){
        super(type,world,w->new Voix(w,"korvath",0xFF5743,0xFFC66F,0xFFE1C6),BossEvent.BossBarColor.RED);
    }
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(CORRECTION,new org.joml.Vector3f());}
    public org.joml.Vector3f course(){return entityData.get(CORRECTION);}
    @Override public CreatureSpecies species() {
        return switch(variant()){
            case 1->CreatureSpecies.get("korvath_i");
            case 2->CreatureSpecies.get("korvath_ii");
            case 3->CreatureSpecies.get("korvath_iii");
            default->baseSpecies();
        };
    }
    @Override protected float[] thresholds(){return new float[]{.6f,.4f};}
    @Override protected String opening(int phase){return switch(phase){case 1->"defi";case 2->"fureur";default->"folie";};}
    @Override protected String rest(){return "korvath.repos";}
    @Override protected String guard(){return "korvath.garde";}
    @Override protected String asleepClip(){return "korvath.agenouille";}
    @Override protected void woken(){begin("releve");}
    @Override protected double closeness(){return 2.7;}
    @Override protected int chain(int p){return p+1+random.nextInt(2);}

    @Override protected void moves(List<Move> all){
        all.add(move("releve","korvath.releve").weight(0,0).turn(4,2).beat(at(.1f,()->voice.once("reveil"))));
        all.add(move("defi","korvath.defi").weight(0,0).turn(6,1).beat(at(.1f,()->voice.once("defi")),transform(2.3f,1),at(2.7f,()->{voice.once("titans");rise(2);})));
        all.add(move("fureur","korvath.fureur").weight(0,0).turn(0,0).beat(at(.1f,()->voice.once("force")),transform(1.2f,2),at(1.7f,()->voice.once("accord")),at(1.8f,()->rise(1)),repel(1.2f)));
        all.add(move("folie","korvath.folie").weight(0,0).turn(0,0).beat(at(.1f,()->voice.once("assez")),transform(1.5f,3),at(1.9f,()->voice.once("sentence")),at(2f,()->rise(1)),repel(1.5f)));

        // his hammer from one side to the other, then what comes back from it
        all.add(move("taille","korvath.taille").range(0,4.6).weight(6,26).end(.70f).turn(13,.40f).family("marteau").then("remontee","fracas","coup_de_pied")
            .beat(dash(.14f,.46f,2.2,2.3),swing(.42f,.57f,4.3,130,1.0,.55,.1,false)));
        all.add(move("remontee","korvath.remontee").range(0,5.4).weight(6,10).end(.64f).turn(16,.26f).family("marteau").only().then("fracas","tourbillon","plongeon","epaule")
            .beat(dash(.05f,.36f,2.6,2.3),swing(.28f,.46f,4.4,140,1.15,1.15,.22,false)));
        all.add(move("double","korvath.double").range(0,4.4).weight(4,72).end(1.18f).turn(12,.40f).family("marteau").then("fracas","epaule","coup_de_pied")
            .beat(dash(.10f,.46f,2.0,2.2),swing(.42f,.57f,4.3,130,.9,.3,.05,false),dash(.62f,.86f,1.8,2.2),swing(.80f,.97f,4.3,130,1.2,1.2,.2,false)));
        all.add(move("fracas","korvath.fracas").range(.8,5.6).weight(5,80).end(1.16f).turn(11,.50f).family("sol").then("taille","epaule","contre")
            .beat(dash(.10f,.50f,2.4,2.7),wave(.67f,.42f,HEAD,5.6,1.55,.55,1.05,.42,true),burst(.68f)));
        all.add(move("tourbillon","korvath.tourbillon").range(0,6).weight(3,165).from(2).crowd().end(1.62f).turn(0,0).family("marteau").then("plongeon","taille")
            .beat(whirl(.32f,1.46f)));
        all.add(move("plongeon","korvath.plongeon").range(4.2,16).weight(7,105).end(1.18f).turn(14,.22f).family("sol").blind().then("taille","double","coup_de_pied")
            .beat(leap(.22f,.94f,14.5,2.7,HEAD-.3),wave(.94f,.36f,HEAD,4.7,1.5,.55,.95,.45,true),burst(.95f)));
        all.add(move("epaule","korvath.epaule").range(5,20).weight(6,120).loop().turn(9,.3f).family("course").then("remontee","fracas").says("charge")
            .when((t,d)->Math.abs(t.getY()-getY())<2.5).beat(ram()));
        all.add(move("coup_de_pied","korvath.coup_de_pied").range(0,2.5).weight(3,62).end(.52f).turn(14,.28f).family("pied").then("taille","fracas","plongeon")
            .more(t->t.isBlocking()?14:0).beat(swing(.29f,.42f,2.9,110,.7,1.75,.42,true)));
        all.add(move("contre","korvath.contre").range(0,4).weight(2,140).end(.80f).turn(16,.52f).family("garde").then("remontee","fracas","epaule")
            .more(t->struckLately>=2?16:0).beat(swing(.54f,.68f,3.9,120,1.15,1.5,.3,false)));
        all.add(move("lancer","korvath.lancer").range(7,24).weight(5,150).end(1.34f).turn(9,.62f).family("lancer").then("epaule","plongeon").beat(hammer()));
        all.add(move("sentence","korvath.sentence").range(6,16.5).weight(4,360).from(2).turn(9,.62f).family("lancer").when((t,d)->Math.abs(t.getY()-getY())<1.3)
            .beat(hammer(),executioner(),burst(2.26f)));
        all.add(move("verdict","korvath.jugement_dernier").range(0,22).weight(9,900).from(3).turn(0,0).family("jugement").says("verdict").beat(last()));
    }

    /** The first call on the hammer's blow: the ground answers. */
    private Beat burst(float t){return at(t,()->{
        if(!(level() instanceof ServerLevel w))return;
        Vec3 c=position().add(ahead(aim).scale(HEAD));
        w.sendParticles(ParticleTypes.LAVA,c.x,c.y+.16,c.z,18,.6,.1,.6,.07);
        w.sendParticles(ParticleTypes.FLAME,c.x,c.y+.2,c.z,30,.4,.1,.4,.16);
        var s=w.getBlockState(BlockPos.containing(c.x,c.y-.3,c.z));
        if(!s.isAir())w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,s),c.x,c.y+.2,c.z,46,1.3,.2,1.3,.2);
    });}
    private Beat repel(float t){return at(t,()->{for(LivingEntity e:around(6))strike(e,.25,1.9,.4,false);});}
    private Beat transform(float t,int phase){return new Beat(){
        boolean done;
        @Override void reset(){done=false;}
        @Override void tick(float before,float now){
            if(!(level() instanceof ServerLevel w))return;
            float a=now-t;
            if(a>=0&&!done){done=true;if(phase()<phase)setPhase(phase);w.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,getX(),getY()+1.93,getZ(),143,1.06,1.32,1.06,.342);}
            if(a>=-.6f&&a<=.9f)for(int j=0;j<7;j++){
                double th=2*Math.PI*j/7+now*4.2,r=1.5+.23*Math.cos(now*9+j);
                w.sendParticles(ParticleTypes.END_ROD,getX()+r*Math.cos(th),getY()+.24+((int)(now*20)+j*6)%20*.199,getZ()+r*Math.sin(th),2,.072,.16,.072,.042);
            }
        }
    };}
    @Override protected void phaseBegins(int p){
        if(p==1)title("KORVATH");
        bar.setColor(p==1?BossEvent.BossBarColor.RED:BossEvent.BossBarColor.YELLOW);
        if(p==3)delay("verdict",90);
    }
    @Override protected void boost(int p){super.boost(p);setVariant(p);}

    /** The whirl: he walks into his foes, the hammer all around him. */
    private Beat whirl(float t0,float t1){return new Beat(){
        int turn;
        @Override void reset(){super.reset();turn=-1;}
        @Override void tick(float before,float now){
            if(now<t0||before>=t1)return;
            int n=(int)((now-t0)/.4f);
            if(n!=turn){turn=n;hit.clear();}
            LivingEntity t=getTarget();
            if(t!=null&&flat(t)>1.2){aim=Mth.approachDegrees(aim,yawTo(t.position()),7);Vec3 v=ahead(aim).scale(.24*(1+bonus(phase())));Korvath.this.move(MoverType.SELF,new Vec3(v.x,-.08,v.z));}
            for(LivingEntity e:around(5.5))if(!hit.contains(e.getId())&&within(e,4.2,360)){hit.add(e.getId());strike(e,.8,.75,.18,false);}
        }
    };}
    /** The charge: straight, through what he can break, until he meets someone or a wall. */
    private Beat ram(){return new Beat(){
        double gone;
        @Override void reset(){super.reset();gone=0;}
        @Override void tick(float before,float now){
            LivingEntity t=getTarget();
            if(now<.22f)return;
            if(t!=null)aim=Mth.approachDegrees(aim,yawTo(t.position()),now<.7f?6:2.2f);
            double step=.5*(1+.6*bonus(phase()));
            Vec3 was=position(),f=ahead(aim);
            Korvath.this.move(MoverType.SELF,new Vec3(f.x*step,-.12,f.z*step));
            gone+=step;
            if(level() instanceof ServerLevel w&&tickCount%2==0)w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,getX(),getY()+.1,getZ(),3,.5,.04,.5,.01);
            boolean met=false;
            for(LivingEntity e:around(2.2))if(!hit.contains(e.getId())&&within(e,2.1,150)){hit.add(e.getId());strike(e,1.1,2.4,.55,true);met|=e==t||e instanceof Player;}
            boolean stuck=horizontalCollision&&position().distanceToSqr(was)<step*step*.2;
            if(stuck&&level() instanceof ServerLevel w)stuck=!breach(w,f);
            if(met||stuck||gone>21||now>2.6f||t!=null&&Math.abs(Mth.wrapDegrees(yawTo(t.position())-aim))>100){
                if(met||stuck)dev.behemothmoon.network.BMNetwork.shake((ServerLevel)level(),position(),12,1.6f,8);
                follow(met?"remontee":null);
            }
        }
    };}
    private void follow(String id){
        if(id!=null&&getTarget()!=null)begin(id);
        else finish(level().getGameTime());
    }
    private boolean breach(ServerLevel w,Vec3 f){
        boolean any=false;
        for(double l:new double[]{.9,1.6})for(double x:new double[]{-.7,0,.7})for(int h=0;h<5;h++)
            any|=Autorite.breach(w,this,BlockPos.containing(position().add(f.scale(l)).add(x*f.z,h+.13,-x*f.x)));
        return any;
    }
    @Override protected void obstructed(ServerLevel w,LivingEntity t){
        breach(w,t.position().subtract(position()).multiply(1,0,1).normalize());
    }

    private Vec3 head(float frame){
        float[] local=species().fxAt(sourceClip()+"@marteau",frame*.05f);
        return local==null||local.length<6?null:fxWorld(local,aim)[0];
    }
    /**
     * The hammer thrown and called back (frames of the source clip: it leaves at 30, strikes at 49, is in his hand at 68).
     * Its aim is settled as it leaves: who has moved away is only brushed by the wind of it.
     */
    private Beat hammer(){return new Beat(){
        float f0;
        @Override void reset(){super.reset();f0=0;marked=null;mark=null;caught=false;adjust=Vec3.ZERO;previousHead=null;}
        @Override void tick(float before,float now){
            if(!(level() instanceof ServerLevel w))return;
            float f=sourceTime(0)*20;
            LivingEntity t=getTarget();
            if(f>=29&&mark==null){
                marked=t==null?null:t.getUUID();
                mark=t==null?position().add(ahead(aim).scale(10)).add(0,1,0):t.position().add(0,t.getBbHeight()*.58,0).add((t.getX()-t.xo)*4,0,(t.getZ()-t.zo)*4);
                previousHead=head(30);Vec3 at=head(49);
                adjust=at==null?Vec3.ZERO:mark.subtract(at);
                Vec3 local=adjust.yRot((float)Math.toRadians(aim));
                entityData.set(CORRECTION,new org.joml.Vector3f((float)local.x,(float)local.y,(float)local.z));
            }
            if(mark==null||f>69){if(f>69&&mark!=null)entityData.set(CORRECTION,new org.joml.Vector3f());return;}
            Vec3 p=head(f);if(p==null||previousHead==null)return;
            Vec3 b=p.add(adjust.scale(Doctrine.travel(f))),a=previousHead;previousHead=b;
            if(f<=49){int n=Math.min(128,1+(int)(a.distanceTo(b)*4));Set<BlockPos> seen=new HashSet<>();
                for(int i=1;i<=n;i++)for(double h:new double[]{-.37,.37}){BlockPos q=BlockPos.containing(a.lerp(b,i/(double)n).add(0,h,0));if(seen.add(q))Autorite.breach(w,Korvath.this,q);}}
            if(f0<49&&f>=49){hit.clear();w.sendParticles(ParticleTypes.END_ROD,b.x,b.y,b.z,30,.19,.19,.19,.139);}
            for(LivingEntity e:w.getEntitiesOfClass(LivingEntity.class,new AABB(a,b).inflate(1.4),Korvath.this::enemy)){
                AABB body=e.getBoundingBox().inflate(f<49.5?.62:.45);
                if(hit.contains(e.getId())||!(body.contains(b)||body.clip(a,b).isPresent()))continue;
                hit.add(e.getId());
                boolean out=f<=52;
                strike(e,out?1.15:.75,out?.35:-.55,.1,out);
                if(out&&e.getUUID().equals(marked)&&e instanceof ServerPlayer sp&&sp.isAlive()){
                    caught=true;
                    Autorite.lock(Korvath.this,sp,doing("sentence")?29:9);
                }
            }
            f0=f;
        }
    };}
    /** What follows the hammer: the leap of the executioner on the one it caught (or where he stood). */
    private Beat executioner(){return new Beat(){
        double x0;boolean set,done;
        @Override void reset(){x0=0;set=false;done=false;}
        @Override void tick(float before,float now){
            if(!(level() instanceof ServerLevel w))return;
            float f=sourceTime(0)*20;
            LivingEntity t=marked!=null&&w.getEntity(marked) instanceof LivingEntity e&&enemy(e)?e:getTarget();
            if(f>=70&&f<88&&t!=null)aim=Mth.approachDegrees(aim,yawTo(t.position()),12);
            if(f>=88&&!set){set=true;
                leapLength=t==null?6:Mth.clamp(t.position().subtract(position()).dot(ahead(aim))-HEAD,0,14.6);
                while(leapLength>0&&!corridor(leapLength,aim))leapLength=Math.max(0,leapLength-1);
                landingY=getY();
            }
            if(set&&f>=91&&!done){
                double x=Math.min(1,(f-91)/32.),dx=leapLength*(ease(x)-ease(x0));
                setNoGravity(x<1);setDeltaMovement(Vec3.ZERO);
                Korvath.this.move(MoverType.SELF,ahead(aim).scale(dx).add(0,Phases.height(x)-Phases.height(x0),0));x0=x;fallDistance=0;
                Vec3 c=position().add(ahead(aim).scale(leapLength*(1-ease(x))+HEAD));
                if(tickCount%2==0)for(int j=0;j<20;j++){double a=j*Math.PI*.1+f*.055;w.sendParticles(ParticleTypes.FLAME,c.x+1.5*Math.cos(a),landingY+.12,c.z+1.5*Math.sin(a),1,.018,.02,.018,.001);}
                if(x>=1){done=true;setNoGravity(false);
                    Autorite.clear(Korvath.this);
                    dev.behemothmoon.network.BMNetwork.shake(w,position(),16,2.6f,14);
                    Vec3 at=position().add(ahead(aim).scale(HEAD));
                    for(LivingEntity e:w.getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(6,3,6),Korvath.this::enemy)){
                        double d=e.position().subtract(at).horizontalDistance();
                        if(d<5.6)strikeFrom(at,e,d<1.9?1.9:.85,1.2,.5,d<1.9);
                    }
                }
            }
        }
    };}
    /** The Judgment: three rings of fire, then the wave to be jumped (frames of the source clip, as the light drawn). */
    private Beat last(){return new Beat(){
        float f0;
        @Override void reset(){super.reset();f0=0;}
        @Override void tick(float before,float now){
            if(!(level() instanceof ServerLevel w))return;
            float f=sourceTime(0)*20;
            Vec3 c=position().add(ahead(aim).scale(HEAD));
            for(int k=0;k<3;k++)if(f0<Doctrine.ERUPT[k]&&f>=Doctrine.ERUPT[k]){
                dev.behemothmoon.network.BMNetwork.shake(w,c,20,1.5f,8);
                for(LivingEntity e:around(24)){Vec3 v=e.position().subtract(c);if(Math.abs(v.y)<3.8&&Doctrine.inside(k,v.horizontalDistance()))strikeFrom(c,e,1.2,.85,.4,false);}
            }
            if(f>=150){double r0=Doctrine.radius((int)f0),r=Doctrine.radius((int)f);
                if(f0<150)dev.behemothmoon.network.BMNetwork.shake(w,c,30,3f,16);
                for(LivingEntity e:around(30)){Vec3 v=e.position().subtract(c);double d=v.horizontalDistance();
                    if(!hit.contains(e.getId())&&v.y<.68&&v.y>-1.6&&d<=r+.4&&d>=(f0<150?0:r0-.6)){hit.add(e.getId());strikeFrom(c,e,1.6,1.7,.5,true);}}
            }
            f0=f;
        }
    };}
    private static double ease(double x){return x*x*(3-2*x);}

    // the counter: what strikes him from the front while his hammer is up slides off it
    @Override protected float received(DamageSource source,float amount){
        if(doing("contre")&&now()<.52f&&source.getEntity()!=null&&Math.abs(Mth.wrapDegrees(yawTo(source.getEntity().position())-getYRot()))<65){
            level().playSound(null,getX(),getY()+2,getZ(),net.minecraft.sounds.SoundEvents.ANVIL_LAND,net.minecraft.sounds.SoundSource.HOSTILE,.7f,1.3f);
            if(level() instanceof ServerLevel w)BloodFx.shield(w,position().add(0,2,0).add(ahead(getYRot()).scale(1.1)),ahead(getYRot()));
            return amount*.3f;
        }
        return amount;
    }
    @Override public AABB getBoundingBoxForCulling(){
        AABB box=super.getBoundingBoxForCulling().inflate(3,3,3);
        String c=sourceClip();
        if("korvath.verdict".equals(c))return box.inflate(28);
        return "korvath.rappel".equals(c)||"korvath.jugement".equals(c)?box.inflate(46):box;
    }
    @Override protected void leave(){
        super.leave();
        if(!level().isClientSide){entityData.set(CORRECTION,new org.joml.Vector3f());Autorite.clear(this);}
    }
    private void rise(int n){
        if(!(level() instanceof ServerLevel w))return;
        long alive=level().getEntitiesOfClass(KorvathTitan.class,getBoundingBox().inflate(64),t->t.under(this)).size();
        for(int i=0;i<n&&alive+i<3;i++)if(titan(w,titans))titans++;
    }
    private boolean corridor(double travel,float yaw){
        Vec3 heading=Vec3.directionFromRotation(0,yaw);
        // Include the overhead swing in the clearance check. The mesh peaks at 9.59 blocks.
        for(int i=0;i<=16;i++){
            double x=i/16.;
            AABB b=getBoundingBox().move(heading.scale(ease(x)*travel)).move(0,Phases.height(x)+.016,0).expandTowards(0,2.52,0);
            if(!level().getWorldBorder().isWithinBounds(b)||level().getBlockCollisions(this,b).iterator().hasNext())return false;
        }
        return true;
    }
    private boolean titan(ServerLevel w,int slot){
        var registry=ModCreatures.TYPES.get("titan_de_korvath");
        if(registry==null||!registry.isPresent())return false;
        var guard=registry.get().create(w);
        if(guard==null)return false;
        for(int i=0;i<24;i++){
            double angle=Math.toRadians(aim+(slot%2==0?1:-1)*(104+slot/2*25+37*i));
            double r=4.5+slot/2*.93+i%3;
            BlockPos p=BlockPos.containing(getX()-Math.sin(angle)*r,getY(),getZ()+Math.cos(angle)*r);
            if(!w.hasChunkAt(p))continue;
            for(int dy:new int[]{0,1,-1,2,-2}){
                BlockPos b=p.offset(0,dy,0);
                if(!w.getBlockState(b.below()).isFaceSturdy(w,b.below(),net.minecraft.core.Direction.UP))continue;
                guard.moveTo(b.getX()+.5,b.getY(),b.getZ()+.5,aim,0);
                if(!w.getWorldBorder().isWithinBounds(guard.getBoundingBox())||w.containsAnyLiquid(guard.getBoundingBox())||!w.noCollision(guard)||
                   !w.getEntities(guard,guard.getBoundingBox()).isEmpty())continue;
                guard.finalizeSpawn(w,w.getCurrentDifficultyAt(b),MobSpawnType.MOB_SUMMONED,null,null);
                guard.setPersistenceRequired();guard.home=b;
                if(guard instanceof KorvathTitan t)t.bind(this);
                if(getTarget()!=null)guard.setTarget(getTarget());
                if(!w.addFreshEntity(guard))return false;
                w.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,guard.getX(),guard.getY()+1.7,guard.getZ(),90,.55,1.18,.55,.19);
                return true;
            }
        }
        return false;
    }
    @Override protected void giveUp(){
        super.giveUp();titans=0;
        for(var t:level().getEntitiesOfClass(KorvathTitan.class,getBoundingBox().inflate(80),t->t.under(this)))t.discard();
    }
    @Override protected void tickDeath(){
        if(!level().isClientSide){
            if(deathTime==5)voice.once("pardon");
            if(deathTime==46)voice.once("seigneur");
        }
        super.tickDeath();
    }
    @Override public void remove(Entity.RemovalReason reason){if(!level().isClientSide)Autorite.clear(this);super.remove(reason);}
    @Override public void addAdditionalSaveData(CompoundTag t){super.addAdditionalSaveData(t);t.putInt("KVTitans",titans);}
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);titans=t.getInt("KVTitans");
        if(t.contains("KVPhase")&&!t.contains("DuelMode")&&t.getInt("KVHigh")>0){setMode(FIGHT);goal=Math.max(1,t.getInt("KVHigh"));boost(Mth.clamp(t.getInt("KVLook"),0,3));} // (a fight of 2.35)
    }
}
