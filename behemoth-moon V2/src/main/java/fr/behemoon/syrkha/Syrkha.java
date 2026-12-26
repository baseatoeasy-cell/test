package fr.behemoon.syrkha;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import static fr.behemoon.syrkha.Act.*;

public final class Syrkha extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(Syrkha.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(Syrkha.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> GOAL=SynchedEntityData.defineId(Syrkha.class,EntityDataSerializers.VECTOR3);
    /** v2.33.0 - breathing fire while it hovers (the client draws the stream). */
    private static final EntityDataAccessor<Boolean> BREATH=SynchedEntityData.defineId(Syrkha.class,EntityDataSerializers.BOOLEAN);
    /** Khar'Zuul's: called back from the hole above him, in ash. */
    private static final EntityDataAccessor<Boolean> ASH=SynchedEntityData.defineId(Syrkha.class,EntityDataSerializers.BOOLEAN);
    /** What is left of it: health and strength, over a living one's. */
    public static final double ASH_HEALTH=.35, ASH_STRENGTH=.60;
    private static final UUID ASH_ID=UUID.fromString("6b1d2c9e-5f0a-4f7e-9f5e-2c0b8a1d3e77");
    private UUID king;
    /** Ticks before it hunts by itself: it comes out of the hole and circles above its master. */
    private int emerging;
    private Vec3 outward=Vec3.ZERO, birth=Vec3.ZERO;
    private static final Act[] ACTS=Act.values();
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.NOTCHED_10);
    private final EnumMap<Act,Integer> cooldown=new EnumMap<>(Act.class);
    private final Set<UUID> struck=new HashSet<>();
    private final StrikeZone[] zones=new StrikeZone[6];
    private BlockPos nest;
    private Vec3 destination, impact=Vec3.ZERO, aim=Vec3.ZERO, planned=Vec3.ZERO, velocity=Vec3.ZERO;
    private int rest=840, slumber=720, rearm, airborne, lost, wayTime, provoked, stuck, nextFlight=260;
    private boolean returning, aerial;
    private int turnSign, orbitTicks;
    /** Of ash: 0 for the first pair, 1 for the one that circles wider and higher when four are called. */
    private int rank;
    private Vec3 runIn=Vec3.ZERO;
    /** v2.32.0 - where it lands to go on fighting (null: its nest); ticks a victim has stood under its chest. */
    private Vec3 landAt;
    private int under, fireRun;
    /** v2.33.0 - swoops this flight, ticks stuck in the air. */
    private int swoops, airStuck;
    /** v2.33.0 - ranged attacks since its last blow at close quarters: after one, it charges. */
    private int ranged;
    private Act previous;
    private int stage=1;

    public Syrkha(EntityType<? extends Syrkha> type,Level level) {
        super(type,level);
        xpReward=850;
        setPersistenceRequired();
        setMaxUpStep(1.27f);
    }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,520)
            .add(Attributes.ARMOR,14).add(Attributes.ARMOR_TOUGHNESS,4)
            .add(Attributes.ATTACK_DAMAGE,22).add(Attributes.MOVEMENT_SPEED,.31)
            .add(Attributes.FOLLOW_RANGE,72).add(Attributes.KNOCKBACK_RESISTANCE,.68);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOTION,0);entityData.define(START,0L);entityData.define(GOAL,new Vector3f());entityData.define(BREATH,false);entityData.define(ASH,false);
    }
    Act action(){return ACTS[entityData.get(MOTION)];}
    boolean breathing(){return entityData.get(BREATH);}
    /** Its breath on this image, for whoever draws it (KharZuulScene, for those of ash): out of its mouth, up to there, how strong. */
    public record Breath(Vec3 from,Vec3 to,float force){}
    public Breath breath(float partial) {
        float age=time()+partial,force=0;
        if(breathing())force=Math.min((age-5)/5,(47-age)/4);
        else if(action()==FIRE)force=Math.min((age-14)/6,(70-age)/5);
        return force<=0 || !isAlive()?null:new Breath(point(0,partial),end(partial),Math.min(1,force));
    }
    public boolean ash(){return entityData.get(ASH);}
    /** For the reports. */
    public String doing(){return action()+(breathing()?" + souffle":"")+(emerging>0?" (sortie)":"");}

    /** Out of the hole, dead and burning: 35 % of its health, nothing to loot, no eyes but for its master's enemies. */
    public static Syrkha raise(ServerLevel world,UUID master,Vec3 feet,Vec3 from,Vec3 out,int side,int rank,LivingEntity prey) {
        Syrkha s=SyrkhaModule.DRAGON.get().create(world);
        if(s==null)return null;
        s.entityData.set(ASH,true);
        s.bar.setVisible(false); // (his own bars are enough)
        s.king=master;s.xpReward=0;s.nest=BlockPos.containing(feet);
        s.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(ASH_ID,"Raised from ash",ASH_HEALTH-1,AttributeModifier.Operation.MULTIPLY_TOTAL));
        s.getAttribute(Attributes.ATTACK_DAMAGE).addPermanentModifier(new AttributeModifier(ASH_ID,"Raised from ash",ASH_STRENGTH-1,AttributeModifier.Operation.MULTIPLY_TOTAL));
        s.setHealth(s.getMaxHealth());
        s.outward=out.normalize();s.birth=from;s.emerging=90;s.aerial=true;s.setNoGravity(true);s.velocity=s.outward.scale(.8);
        float yaw=(float)Math.toDegrees(Math.atan2(-out.x,out.z));
        s.moveTo(from.x,from.y-2.8,from.z,yaw,0);s.yBodyRot=s.yHeadRot=yaw;s.yBodyRotO=s.yHeadRotO=yaw;
        s.entityData.set(MOTION,FLIGHT.ordinal());s.entityData.set(START,world.getGameTime());
        s.turnSign=side>=0?1:-1;s.rank=rank;
        s.setTarget(prey);
        return s;
    }
    /** Its master has pointed at someone. */
    public void loose(LivingEntity prey) {
        emerging=0;if(prey!=null)setTarget(prey);
        cooldown.put(SWOOP,20+random.nextInt(30));
        sound("cry",3f);
    }
    /** The others its master called. */
    private java.util.List<Syrkha> kin() {
        return level().getEntitiesOfClass(Syrkha.class,getBoundingBox().inflate(56),x->x!=this && x.ash() && x.isAlive() && king!=null && king.equals(x.king));
    }
    private boolean striking(){return action()==HOVER||action()==SWOOP;}
    /** Two at most burn or dive at the same time, and never side by side: the rest circle and wait. */
    private static boolean turn(Syrkha me,java.util.List<Syrkha> kin) {
        int n=0;
        for(Syrkha s:kin) {
            double d=s.position().distanceToSqr(me.position());
            if(s.striking())n++;
            if(d<13*13 || s.striking() && d<17*17)return false;
        }
        return n<2;
    }
    /** Every tick of its second life. True: it is still coming out, nothing else to decide. */
    private boolean ashes() {
        if(tickCount<8)setHealth(getMaxHealth());
        returning=false;rest=840;slumber=0;
        if(tickCount%10==0) {
            Entity k=level() instanceof ServerLevel w && king!=null?w.getEntity(king):null;
            if(!(k instanceof dev.behemothmoon.kharzuul.KharZuul z) || !z.isAlive()){hurt(damageSources().genericKill(),Float.MAX_VALUE);return true;}
            nest=z.blockPosition();
            if(!edible(getTarget()))setTarget(z.prey(random));
        }
        if(emerging<=0)return false;
        emerging--;airborne=0;swoops=0;
        int age=tickCount;
        double turn=(age-14)*.045*turnSign;
        Vec3 way=new Vec3(outward.x,0,outward.z).normalize().yRot((float)Math.max(0,Math.abs(turn))*(turnSign>0?1:-1));
        Vec3 goal=age<14?birth.add(outward.scale(22)):Vec3.atBottomCenterOf(nest).add(way.scale(19+8*rank)).add(0,17+8*rank+3*Math.sin(age*.09),0);
        face(goal.add(way.yRot(turnSign*.9f).scale(age<14?0:12)),age<14?4f:7f);
        airStep(goal,age<14?1.25:.95,age<14?.35:.16);
        if(action()!=FLIGHT)change(FLIGHT);
        if(age%26==5)sound("wing",2.5f);
        return true;
    }
    @Override public Component getName(){return ash()&&!hasCustomName()?Component.translatable("entity.behemothmoon.drake_de_vesh.cendre"):super.getName();}
    /** It falls apart as it flies. */
    private void shed() {
        for(int i=0;i<(deathTime>0?9:3);i++) {
            Vec3 tip=point(random.nextBoolean()?6:7,1),mid=point(5,1),p=mid.lerp(tip,random.nextFloat());
            if(random.nextInt(4)==0)p=mid.lerp(point(random.nextBoolean()?1:3,1),random.nextFloat());
            p=p.add(random.nextGaussian()*.4,random.nextGaussian()*.25,random.nextGaussian()*.4);
            if(level().getNearestPlayer(p.x,p.y,p.z,7,false)!=null)continue; // (right before the eyes a flake of ash is a black square)
            net.minecraft.core.particles.ParticleOptions kind=random.nextInt(4)==0?dev.behemothmoon.registry.ModParticles.KHAR_BRAISE.get():dev.behemothmoon.registry.ModParticles.KHAR_CENDRE.get();
            level().addParticle(kind,true,p.x,p.y,p.z,random.nextGaussian()*.02,-.05,random.nextGaussian()*.02);
        }
    }
    int time(){return (int)Math.max(0,Math.min(10000000L,level().getGameTime()-entityData.get(START)));}
    Vec3 point(int slot,float partial) {
        return getPosition(partial).add(action().point(slot,time()+partial,Mth.rotLerp(partial,yBodyRotO,yBodyRot)));
    }
    Vec3 end(float partial) {
        Vector3f vec=entityData.get(GOAL);
        return getPosition(partial).add(vec.x,vec.y,vec.z);
    }
    private void endpoint(Vec3 target) {entityData.set(GOAL,target.subtract(position()).toVector3f());}
    private void change(Act next) {
        if (next==action()) return;
        int offset=next==WAKE && action()==LIE?Math.min(32,(int)((1-time()/(double)LIE.length)*32)):0;
        entityData.set(MOTION,next.ordinal());
        entityData.set(START,level().getGameTime()-Math.max(0,offset));
        struck.clear();
        if (getTarget()!=null) aim=getTarget().getBoundingBox().getCenter();
        if(next==SWOOP){impact=aim;runIn=position();endpoint(aim);}
        switch(next) {
            case WAKE -> sound("wake",2);
            case WATCH -> sound("listen",.93f);
            case CRY -> sound("cry",2.72f);
            case TAKEOFF -> {sound("wing",2.4f);airborne=0;orbitTicks=0;if(!ash())turnSign=random.nextBoolean()?1:-1;velocity=Vec3.ZERO;}
            case FIRE,VOLLEY -> {sound("inhale",2); endpoint(point(0,1));}
            case GUST -> sound("wing",1.85f);
            case SWOOP -> sound("swoop",2.83f);
            case LAND -> sound("wing",2.5f);
            case SLEEP -> {slumber=560+random.nextInt(521);sound("sleep",1.3f);}
            default -> {}
        }
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar reg) {
        reg.add(new AnimationController<Syrkha>(this,"body",3,state->{
            Act a=action();
            state.getController().transitionLength(a.loop?4:2);
            return state.setAndContinue(a.animation);
        }) {
            // Recover the server phase after a late tracking start or a client-side cull.
            @Override protected double adjustTick(double tick) {
                double local=super.adjustTick(tick);
                if(getAnimationState()!=State.RUNNING)return local;
                Act clip=Syrkha.this.action();
                double age=Syrkha.this.time()+tick-Math.floor(tick);
                return clip.loop?age%clip.length:Math.min(clip.length-.001,age);
            }
        });
    }
    @Override public void startSeenByPlayer(ServerPlayer player){super.startSeenByPlayer(player);bar.addPlayer(player);}
    @Override public void stopSeenByPlayer(ServerPlayer player){super.stopSeenByPlayer(player);bar.removePlayer(player);}
    @Override protected SoundEvent getHurtSound(DamageSource s){return SyrkhaModule.SOUNDS.get("growl").get();}
    @Override protected SoundEvent getDeathSound(){return SyrkhaModule.SOUNDS.get("death").get();}
    @Override protected float getSoundVolume(){return 1.65f;}
    @Override public boolean causeFallDamage(float h,float m,DamageSource source){return false;}
    @Override public EntityDimensions getDimensions(Pose pose) {
        if(entityData!=null && entityData.get(MOTION)==SLEEP.ordinal())return EntityDimensions.scalable(3.2f,2.1f);
        return super.getDimensions(pose);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if(MOTION.equals(key))refreshDimensions();
    }
    @Override public boolean isPushable(){return false;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public boolean removeWhenFarAway(double d){return false;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(27);}
    @Override public void addAdditionalSaveData(CompoundTag n) {
        super.addAdditionalSaveData(n);
        if(nest!=null)n.putLong("SyrkhaNest",nest.asLong());
        n.putBoolean("SyrkhaAsleep",action()==SLEEP||action()==LIE);
        n.putBoolean("SyrkhaAir",aerial);n.putInt("SyrkhaStage",stage);
        n.putInt("SyrkhaRest",rest);n.putInt("SyrkhaSlumber",slumber);
        n.putBoolean("SyrkhaReturn",returning);
        if(ash()){n.putBoolean("SyrkhaAsh",true);if(king!=null)n.putUUID("SyrkhaKing",king);}
    }
    @Override public void readAdditionalSaveData(CompoundTag n) {
        super.readAdditionalSaveData(n);
        if(n.getBoolean("SyrkhaAsh")){entityData.set(ASH,true);xpReward=0;king=n.hasUUID("SyrkhaKing")?n.getUUID("SyrkhaKing"):null;}
        nest=n.contains("SyrkhaNest")?BlockPos.of(n.getLong("SyrkhaNest")):null;
        stage=Mth.clamp(n.getInt("SyrkhaStage"),1,3);
        if(n.contains("SyrkhaRest"))rest=n.getInt("SyrkhaRest");
        if(n.contains("SyrkhaSlumber"))slumber=n.getInt("SyrkhaSlumber");
        returning=n.getBoolean("SyrkhaReturn");aerial=n.getBoolean("SyrkhaAir");turnSign=(getId()&1)==0?1:-1;
        // Never replay an interrupted hit or a projectile on chunk load.
        entityData.set(MOTION,(isDeadOrDying()?DEATH:aerial?FLIGHT:n.getBoolean("SyrkhaAsleep")?SLEEP:IDLE).ordinal());
        entityData.set(START,level().getGameTime());rearm=35;
    }
    @Override public boolean hurt(DamageSource hit,float amount) {
        if (hit.getEntity()==this || hit.getEntity() instanceof Syrkha) return false;
        boolean ok=super.hurt(hit,amount);
        if(ok && isAlive() && !level().isClientSide) {
            if(hit.getEntity() instanceof LivingEntity e && edible(e)){setTarget(e);provoked=140;lost=0;if(flat(e.position(),home())<140)returning=false;}
            if(action()==SLEEP || action()==LIE)change(WAKE);
        }
        return ok;
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        if(!level().isClientSide && isDeadOrDying()){change(DEATH);bar.removeAllPlayers();clearZones();aerial=false;setNoGravity(false);}
    }
    @Override protected void tickDeath() {
        if(ash() && level() instanceof ServerLevel w) {
            Vec3 c=getBoundingBox().getCenter();
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,c.x,c.y,c.z,6,2.4,.8,2.4,.02);
            w.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new Vector3f(.17f,.15f,.16f),1.5f),c.x,c.y,c.z,16,3.2,.9,3.2,.05);
        }
        if(deathTime<(ash()?38:77))deathTime++;
        else super.tickDeath();
    }
    @Override public void remove(RemovalReason why) {
        if(!level().isClientSide){bar.removeAllPlayers();clearZones();}
        super.remove(why);
    }
    private void clearZones() {
        for(StrikeZone z:zones)if(z!=null&&!z.isRemoved())z.discard();
    }
    private void placeZones() {
        Vec3[] p={point(0,1).lerp(point(1,1),.45),point(1,1).lerp(point(5,1),.34),
            point(1,1).lerp(point(5,1),.67),point(2,1),point(3,1),point(4,1)};
        for(int i=0;i<p.length;i++){
            if(!level().hasChunkAt(BlockPos.containing(p[i]))){
                if(zones[i]!=null)zones[i].discard();
                zones[i]=null;
                continue;
            }
            StrikeZone z=zones[i];
            if(z==null||z.isRemoved()) {
                z=new StrikeZone(SyrkhaModule.PART.get(),level());
                z.attach(this,i);z.setPos(p[i].add(0,-.8,0));
                if(level().addFreshEntity(z))zones[i]=z;
            }else z.setPos(p[i].add(0,-.8,0));
        }
    }
    private void sound(String key,float v) {
        if(!isSilent())level().playSound(null,getX(),getY()+2.65,getZ(),SyrkhaModule.SOUNDS.get(key).get(),SoundSource.HOSTILE,v,.95f+random.nextFloat()*.1f);
    }
    private Vec3 home(){return nest==null?position():Vec3.atBottomCenterOf(nest);}
    static double flat(Vec3 a,Vec3 b){return Math.hypot(a.x-b.x,a.z-b.z);}
    boolean edible(LivingEntity e) {
        if(e==null||!e.isAlive()||e.level()!=level()||e instanceof Syrkha||e instanceof ArmorStand
            ||e.isInvulnerable()||e.isSpectator()||e.getType().is(SyrkhaModule.EXEMPT)||isAlliedTo(e))return false;
        if(level().getDifficulty()==Difficulty.PEACEFUL || (e instanceof Player p && p.isCreative()))return false;
        if(ash())return level() instanceof ServerLevel w && king!=null && w.getEntity(king) instanceof dev.behemothmoon.kharzuul.KharZuul z && z.fights(e);
        return true;
    }
    private boolean visible(Vec3 from,Vec3 to){return clip(from,to).distanceToSqr(to)<.09;}
    private Vec3 clip(Vec3 a,Vec3 b) {
        return level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getLocation();
    }
    private void hunt(boolean sleeping) {
        if(level().getDifficulty()==Difficulty.PEACEFUL || returning){setTarget(null);return;}
        if(ash()){lost=0;if(!edible(getTarget()))setTarget(null);return;}
        LivingEntity victim=getTarget();
        if(!edible(victim)||flat(victim.position(),home())>180||distanceTo(victim)>160||lost>900) {
            setTarget(null);lost=0;
        }
        if(getTarget()!=null) {
            if(tickCount%10==0)lost=visible(point(1,1),getTarget().getEyePosition())?0:lost+10;
            return;
        }
        if(tickCount%12!=0||returning||level().getDifficulty()==Difficulty.PEACEFUL)return;
        double radius=sleeping?13:62,score=Double.MAX_VALUE;
        List<LivingEntity> candidates=level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius,52,radius),this::edible);
        for(LivingEntity e:candidates){
            double d=distanceTo(e);
            if(d>(sleeping&&e.isShiftKeyDown()?6.5:radius)||flat(e.position(),home())>120)continue;
            double s=d*(e instanceof Player?.72:1);
            if(s<score && visible(point(1,1),e.getEyePosition())){score=s;setTarget(e);}
        }
    }
    private float yawTo(Vec3 point){
        return (float)Math.toDegrees(Math.atan2(getX()-point.x,point.z-getZ()));
    }
    private Vec3 facing(){return Vec3.directionFromRotation(0,getYRot());}
    private void face(Vec3 dest,float speed) {
        setYRot(Mth.approachDegrees(getYRot(),yawTo(dest),speed));
        yHeadRot=yBodyRot=getYRot();
    }
    private void fullStop(){planned=Vec3.ZERO;velocity=Vec3.ZERO;}
    @Override public void travel(Vec3 input) {
        if(!isEffectiveAi() || !isAlive()){super.travel(input);return;}
        Vec3 step=planned;
        if(aerial)fallDistance=0;
        if(!aerial) {
            double vy=onGround()?-.09:Math.max(-1.22,getDeltaMovement().y-.08);
            step=new Vec3(step.x,vy,step.z);
        }
        if(!level().hasChunkAt(BlockPos.containing(position().add(step.scale(4))))) {
            step=Vec3.ZERO;
            returning=true;
        }
        // v2.33.0 - trees, walls, rock: it goes through (Alexandre: "il devrait pouvoir casser les arbres")
        if(!ash() && (getTarget()!=null||stuck>3||airStuck>10) && step.horizontalDistanceSqr()+step.y*step.y>1e-4) {
            AABB next=getBoundingBox().move(step).inflate(.25);
            if(!aerial)next=new AABB(next.minX,next.minY+.55,next.minZ,next.maxX,next.maxY,next.maxZ);
            dev.behemothmoon.creature.DragonFire.plough(level(),next,this,60);
        }
        setDeltaMovement(step);
        move(MoverType.SELF,step);
        if(aerial)airStuck=horizontalCollision||verticalCollision&&step.y>0?airStuck+1:Math.max(0,airStuck-1);
        if(action()!=HOVER && breathing())entityData.set(BREATH,false);
        if(!aerial)setDeltaMovement(0,onGround()?0:step.y,0);
        else setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(aerial);
    }
    @Override public void tick(){
        super.tick();
        if(!level().isClientSide && isAlive()) {
            yBodyRot=yHeadRot=getYRot();
            placeZones();
        }
        if(level().isClientSide && ash())shed();
    }
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(nest==null){nest=blockPosition();entityData.set(START,level().getGameTime());}
        if(isNoGravity()!=aerial)setNoGravity(aerial);
        bar.setProgress(Mth.clamp(getHealth()/getMaxHealth(),0,1));
        bar.setVisible(!ash() && (getTarget()!=null||provoked>0||action()==CRY));
        cooldown.replaceAll((a,t)->Math.max(0,t-1));
        planned=Vec3.ZERO;
        if(rearm>0)rearm--;
        if(provoked>0)provoked--;
        if(nextFlight>0)nextFlight--;
        if(ash() && ashes())return;
        Act a=action();
        int t=time();
        if(flat(position(),home())>150 || getTarget()==null && flat(position(),home())>92)returning=true;
        hunt(a==SLEEP||a==LIE);
        if(a==SLEEP){
            if(getTarget()!=null||--slumber<=0)change(WAKE);
            else if(t%96==0)sound("sleep",1.3f);
            return;
        }
        if(!a.loop){sequence(a,t);return;}
        if(aerial){fly(t);return;}
        int phase=getHealth()<getMaxHealth()*.30f?3:getHealth()<getMaxHealth()*.65f?2:1;
        if(phase>stage && !ash()){stage=phase;change(CRY);return;}
        if(getTarget()!=null){combat(getTarget());return;}
        patrol();
    }

    private boolean canAscend(){
        BlockPos top=blockPosition().above(14);
        return top.getY()<level().getMaxBuildHeight() &&
            visible(position().add(0,3.8,0),Vec3.atCenterOf(top));
    }
    private int surface(Vec3 pos) {
        BlockPos b=BlockPos.containing(pos);
        return level().hasChunkAt(b)?level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,b.getX(),b.getZ()):nest.getY();
    }
    private void patrol() {
        double range=flat(position(),home());
        if(--rest<=0||range>43)returning=true;
        if(returning && range<1.6 && Math.abs(getY()-home().y)<2){
            returning=false;destination=null;fullStop();
            if(rest<=0)change(LIE);else change(IDLE);
            return;
        }
        if(!returning && nextFlight==0 && canAscend()){
            destination=null;change(TAKEOFF);return;
        }
        if(returning)destination=home();
        else if(destination==null || --wayTime<1 || flat(position(),destination)<3) {
            destination=null;
            if(action()==WALK){change(WATCH);return;}
            if(action()==IDLE && time()<32)return;
            double a=random.nextDouble()*2*Math.PI;
            double r=14+random.nextInt(16);
            destination=home().add(Math.cos(a)*r,0,Math.sin(a)*r);wayTime=270;
        }
        approach(destination,false);
    }
    private void approach(Vec3 target,boolean sprint) {
        face(target,sprint?7:4.7f);
        if(Math.abs(Mth.wrapDegrees(yawTo(target)-getYRot()))>43){change(IDLE);return;}
        Vec3 front=position().add(facing().scale(3));
        boolean cliff=front.y-surface(front)>3;
        if(horizontalCollision||isInWater()||isInLava()||cliff||flat(position(),target)<.9)stuck++;else stuck=0;
        if(stuck>6) {
            stuck=0;
            if(canAscend())change(TAKEOFF);
            else {destination=null;change(WATCH);}
            return;
        }
        if(cliff){change(IDLE);return;}
        change(sprint?RUN:WALK);planned=facing().scale(sprint?.319:.157);
        if(time()%(sprint?9:14)==0)sound("step",sprint?1.26f:.89f);
    }

    private void airStep(Vec3 dest,double speed,double rate){
        Vec3 delta=dest.subtract(position());
        Vec3 desired=delta.normalize().scale(Math.min(speed,delta.length()*.34));
        velocity=velocity.lerp(desired,rate);
        if(horizontalCollision)velocity=velocity.add(0,.35,0);
        planned=velocity;
    }
    private void fly(int t){
        ++airborne;
        LivingEntity victim=getTarget();
        if(victim==null && (airborne>245 || --rest<=0))returning=true;
        if(victim!=null && landAt==null && action()!=HOVER && action()!=SWOOP) {
            boolean grounded=victim.onGround() || victim.getY()-surface(victim.position())<3;
            if(grounded && !ash() && (swoops>=2 || airborne>360) || airStuck>40) {
                Vec3 side=position().subtract(victim.position());
                side=new Vec3(side.x,0,side.z);
                side=side.lengthSqr()<1?facing().scale(-1):side.normalize();
                Vec3 spot=victim.position().add(side.scale(8));
                landAt=new Vec3(spot.x,surface(spot),spot.z);
            }
        }
        if(landAt!=null && !returning){
            if(action()!=FLIGHT)change(FLIGHT);
            double distance=flat(position(),landAt);
            if(distance<3.2 && getY()<landAt.y+19 || airStuck>60){fullStop();runIn=position();change(LAND);return;}
            face(distance>=3.2?landAt:victim!=null?victim.position():landAt,7f);
            airStep(landAt.add(0,distance>12?11:7,0),1.2,.28);
            if(time()%26==5)sound("wing",2.32f);
            return;
        }
        if(returning){
            if(action()!=FLIGHT)change(FLIGHT);
            double distance=flat(position(),home());
            if(distance<2.8 && getY()<home().y+19) {
                fullStop();runIn=position();change(LAND);return;
            }
            if(distance>=2.8)face(home(),6.2f);
            airStep(home().add(0,distance>14?16:11,0),1.08,.24);
            if(time()%26==5)sound("wing",2.32f);
            return;
        }
        if(action()==HOVER){
            // v2.33.0 - it hovers to burn its prey from above (2 s of breath), then swoops on it, through any cover
            if(victim==null){entityData.set(BREATH,false);change(FLIGHT);return;}
            face(victim.position(),8f);
            if(t%24==4)sound("wing",2.27f);
            if(t==6)sound("fire",2.7f);
            if(t>=6 && t<46) {
                entityData.set(BREATH,true);
                Vec3 o=point(0,1);
                Vec3 want=victim.getBoundingBox().getCenter();
                Vec3 step=want.subtract(aim);
                aim=step.lengthSqr()>.36?aim.add(step.normalize().scale(.6)):want;
                Vec3 e=clip(o,o.add(aim.subtract(o).normalize().scale(36)));
                endpoint(e);
                if((t-6)%8==0){struck.clear();line(o,e,2.2,16,true);}
                if(t%(ash()?9:3)==0){
                    if(!ash() && e.distanceToSqr(want)>4)dev.behemothmoon.creature.DragonFire.burn(level(),e,1.4,this);
                    if(!ash())dev.behemothmoon.creature.DragonFire.scorch(level(),e,this); // (the fire of those of ash is his: drawn, never set down)
                }
            }
            if(t>=46) {
                entityData.set(BREATH,false);
                aim=victim.getBoundingBox().getCenter();
                runIn=position();swoops++;
                // one of ash burns twice before it dives, and never settles on the ground
                java.util.List<Syrkha> kin=ash()?kin():java.util.List.of();
                if(ash() && (swoops%3!=0 || kin.stream().anyMatch(x->x.action()==SWOOP))){cooldown.put(SWOOP,34+26*Math.max(0,kin.size()-1));change(FLIGHT);}
                else attack(SWOOP,70);
            }
            return;
        }
        Vec3 goal;
        if(victim!=null){
            double d=flat(position(),victim.position());
            face(victim.position(),6.5f);
            // (in the memory of the stone there is no light of the sky, so nothing ever "sees" it: those of ash took it for a roof and never
            // burned nor dived. Their master breaks the roofs: they always hunt from above)
            boolean exposed=ash() || (level().dimensionType().hasSkyLight()?level().canSeeSky(victim.blockPosition().above()):surface(victim.position())<=victim.getY()+1.5);
            if(!exposed) {
                // under a roof or underground: straight at it, through everything
                airStep(victim.getBoundingBox().getCenter(),1.05,.3);
                if(d<5 && Math.abs(victim.getY()-getY())<5){fullStop();runIn=position();landAt=position();change(LAND);}
                return;
            }
            java.util.List<Syrkha> kin=ash()?kin():java.util.List.of();
            boolean clear=turn(this,kin);
            if(clear && cooldown.getOrDefault(SWOOP,0)==0 && d>=7 && d<40 && Math.abs(Mth.wrapDegrees(yawTo(victim.position())-getYRot()))<35){
                fullStop();aim=victim.getBoundingBox().getCenter();change(HOVER);return;
            }
            if(ash()) {
                // each on its own side of the prey, their master between them: never one through the other
                Vec3 k=nest==null?facing().scale(-1):Vec3.atBottomCenterOf(nest).subtract(victim.position());
                k=new Vec3(k.x,0,k.z);k=k.lengthSqr()<1?facing().scale(-1):k.normalize();
                Vec3 side=k.yRot((float)(turnSign*(rank==0?1.2+.5*Math.sin(airborne*.031):2.35+.4*Math.sin(airborne*.027)))).scale(16+8*rank);
                goal=victim.position().add(side).add(0,9+7*rank+2*Math.sin(airborne*.05+turnSign),0);
                for(Syrkha other:kin) {
                    Vec3 off=position().subtract(other.position());
                    if(off.lengthSqr()<15*15)goal=goal.add(off.lengthSqr()<.01?side:off.normalize().scale(9));
                }
                airStep(goal,1.05,.16);
                if(action()==FLIGHT){if(t%26==5)sound("wing",2.4f);if(t>=78)change(FLIGHT);}
                else change(FLIGHT);
                return;
            }
            // a pass over its prey at speed, then back
            goal=d<10?victim.position().subtract(facing().scale(24)):victim.position();
            int terrain=Math.max(surface(position().add(facing().scale(8))),surface(goal));
            airStep(new Vec3(goal.x,Math.min(level().getMaxBuildHeight()-7,Math.max(victim.getY()+7,terrain+9)),goal.z),1.15,.16);
        }else{
            double a=turnSign*(++orbitTicks)*.024+getId();
            goal=home().add(34*Math.sin(a),0,34*Math.cos(a));
            face(goal,4.6f);
            int terrain=Math.max(surface(position().add(facing().scale(8))),surface(goal));
            airStep(new Vec3(goal.x,Math.min(level().getMaxBuildHeight()-7,Math.max(home().y,terrain)+12+2.2*Math.sin(airborne*.041)),goal.z),.85,.119);
        }
        if(action()==FLIGHT) {
            if(t%26==5)sound("wing",2.4f);
            if(t>=78)change(turnSign<0?BANK_RIGHT:BANK_LEFT);
        } else if(t>=GLIDE.length)change(FLIGHT);
    }
    private boolean ready(Act a) {return cooldown.getOrDefault(a,0)==0 && previous!=a;}
    private void attack(Act a,int cd) {previous=a;cooldown.put(a,cd);change(a);}
    private void combat(LivingEntity victim){
        if(ash() && canAscend()){blast(6,.9);change(TAKEOFF);return;}
        double d=flat(position(),victim.position());
        float angle=Math.abs(Mth.wrapDegrees(yawTo(victim.position())-getYRot()));
        boolean los=visible(point(1,1),victim.getEyePosition());
        // v2.32.0 - under its chest (Alexandre: "juste en restant en dessous de lui il spam ailes et morsure"): after
        // 2.5 s it blasts everyone away with its wings as it takes off, then dives on its prey
        under=d<4.2 && victim.getY()<getY()+3.2 ? under+1 : Math.max(0,under-2);
        if(under>50){under=0;blast(9,1.9);nextFlight=0;swoops=0;change(TAKEOFF);return;}
        if(rearm==0 && d<=9.4 && angle>94 && ready(STING)){attack(STING,112);return;}
        face(victim.position(),stage==1?6.5f:8f);
        if(rearm>0||angle>34){change(IDLE);return;}
        boolean flying=!victim.onGround() && victim.getY()-surface(victim.position())>3;
        if(nextFlight==0 && (flying||d>30||Math.abs(victim.getY()-getY())>7||stage>=2&&d>21||d>14&&!ready(FIRE)&&!ready(VOLLEY))) {
            blast(7,1.3);swoops=0;change(TAKEOFF);return;
        }
        // v2.33.0 (Alexandre: "il doit vraiment chasser, charger") - one shot from afar, then it charges to close quarters
        if(nextFlight>80)nextFlight=80;
        boolean pressing=ranged>=1;
        if(!pressing && los && d>=16 && d<59 && ready(VOLLEY) && (d>26 || !ready(FIRE) || random.nextInt(4)==0)){attack(VOLLEY,145);ranged++;}
        else if(!pressing && d>=6 && d<32 && Math.abs(victim.getY()-getY())<d*.7 && ready(FIRE)){attack(FIRE,140);ranged++;}
        else if(d<7.9 && d>1.3 && ready(BITE)){attack(BITE,62);ranged=0;}
        else if(d<11 && ready(GUST)){attack(GUST,149);ranged=0;}
        else if(d>7 || !los)approach(victim.position(),true);
        else {
            change(IDLE);
            if(time()>33)previous=null;
            if(d<=2.3)planned=facing().scale(-.145);
        }
    }

    private void sequence(Act a,int t) {
        LivingEntity victim=getTarget();
        if(victim!=null && (a==FIRE && t<14 || a==BITE && t<9 || a==VOLLEY && (t<=11 || t>=18&&t<=25 || t>=32&&t<=39))){
            face(victim.position(),3.6f);
            aim=victim.getBoundingBox().getCenter().add(victim.getDeltaMovement().scale(a==VOLLEY?5:1.5));
        }
        switch(a) {
            case LIE -> {if(victim!=null){change(WAKE);return;}}
            case WATCH -> {if(victim!=null){change(IDLE);return;}}
            case TAKEOFF -> {
                if(t==8){aerial=true;setNoGravity(true);runIn=position();sound("wing",2.3f);}
                if(t>=8)airStep(runIn.add(facing().scale(6)).add(0,13,0),.63,.32);
            }
            case BANK_LEFT,BANK_RIGHT -> {
                airborne++;orbitTicks++;
                if(t==8||t==32)sound("wing",1.94f);
                float turn=(a==BANK_LEFT?-1:1)*1.8f;
                if(victim!=null)face(victim.position(),3.2f);
                else {setYRot(getYRot()+turn);yBodyRot=yHeadRot=getYRot();}
                Vec3 lead=position().add(facing().scale(8));
                airStep(lead.add(0,Math.max(home().y,surface(lead))+12-getY(),0),.81,.22);
            }
            case LAND -> {
                if(aerial) {
                    Vec3 p=runIn.lerp(landAt!=null?landAt:home(),Mth.clamp(t/20.,0,1));
                    planned=p.subtract(position());
                    if(planned.length()>1.4)planned=planned.normalize().scale(1.4);
                    if(onGround() || t>20) {
                        fullStop();aerial=false;setNoGravity(false);sound("land",2.6f);
                    }
                }
            }
            case SWOOP -> dive(t);
            case BITE -> {
                if(t==5)sound("bite",1.75f);
                if(t>=12 && t<=16) {
                    Vec3 from=position().add(facing().scale(1.95)).add(0,1.52,0);
                    line(from,point(0,1).add(0,-.72,0),1.49,32,false);
                }
            }
            case STING -> {
                if(t==6)sound("sting",2.3f);
                if(t>=11 && t<=32) {
                    Vec3 from=position().add(0,1.8,0);
                    for(int i=2;i<=4;i++) {
                        Vec3 tip=point(i,1);
                        line(from,tip,1.42,14,false);
                        Vec3 prior=position().add(STING.point(i,t-1,getYRot()));
                        if(prior.distanceToSqr(tip)>1)line(prior,tip,1.42,14,false);
                        from=tip;
                    }
                }
            }
            case GUST -> {
                if(t==8)sound("gust",2.6f);
                if(t>=16 && t<=34){
                    Vec3 base=position().add(facing().scale(2.14));
                    double r=1.5+(t-16)*12./18.;
                    for(LivingEntity e:around(base,15,4)) {
                        double dist=flat(base,e.position());
                        if((Math.abs(dist-r)<1.24||t==16&&dist<1.6)&&e.getY()<base.y+2.35)
                            hit(e,base.add(0,1.2,0),12,1.45,false);
                    }
                }
            }
            case FIRE -> {
                if(t==14)sound("fire",2.7f);
                if(t>=14 && t<=70) {
                    Vec3 o=point(0,1);
                    // v2.31.0 - the breath follows a moving victim (the head turns, 0.55 block a tick at most), and the
                    // neck cannot point to the sky: the cone stays within 40 degrees of the horizontal
                    if(victim!=null && edible(victim)) {
                        Vec3 want=victim.getBoundingBox().getCenter();
                        Vec3 step=want.subtract(aim);
                        aim=step.lengthSqr()>.3025?aim.add(step.normalize().scale(.55)):want;
                        face(victim.position(),2.4f);
                    }
                    Vec3 flatAim=aim.subtract(o);
                    double horiz=Math.max(.5,Math.hypot(flatAim.x,flatAim.z));
                    double lift=Mth.clamp(flatAim.y,-horiz*.84,horiz*.84);
                    Vec3 d=new Vec3(flatAim.x,lift,flatAim.z).normalize().yRot((float)(.27*Math.sin((t-16)*Math.PI*2/42)));
                    if(d.dot(facing())<.5)d=facing().scale(.87).add(0,d.y*.5,0).normalize();
                    double grow=Mth.clamp((t-14)/6.,0,1);
                    double full=32*grow;
                    Vec3 e=clip(o,o.add(d.scale(full)));
                    endpoint(e);
                    if(t>=18 && t<=66 && (t-18)%8==0 && e.distanceToSqr(o)>.36) {
                        struck.clear();line(o,e,2.2,16,true);
                    }
                    if(t>=18 && t%3==0) {
                        if(!ash() && e.distanceTo(o)<full-1)dev.behemothmoon.creature.DragonFire.burn(level(),e,1.4,this);
                        if(!ash())dev.behemothmoon.creature.DragonFire.scorch(level(),e,this);
                    }
                }
            }
            case VOLLEY -> {
                if(t==16 || t==30 || t==44) {
                    Vec3 o=point(0,1);
                    Vec3 dir=aim.subtract(o).normalize().yRot((float)((t-30)/14.*.084));
                    if(visible(position().add(0,2.7,0),o) && facing().dot(dir)>.22){
                        sound("launch",2.35f);
                        Cinder ball=new Cinder(SyrkhaModule.CINDER.get(),level());
                        ball.launch(this,o,dir.scale(1.57));
                        level().addFreshEntity(ball);
                    }
                }
            }
            default -> {}
        }
        if(t<a.length)return;
        switch(a) {
            case LIE -> change(SLEEP);
            case TAKEOFF,SWOOP -> change(FLIGHT);
            case BANK_LEFT,BANK_RIGHT -> change(GLIDE);
            case LAND -> {nextFlight=getTarget()!=null?60:350;landAt=null;airborne=0;swoops=0;returning=false;destination=null;rearm=getTarget()!=null?6:28;change(IDLE);}
            case WAKE -> {rest=870+random.nextInt(501);nextFlight=220+random.nextInt(101);rearm=20;change(IDLE);}
            case WATCH -> change(IDLE);
            default -> {rearm=stage==1?30:stage==2?25:21;change(IDLE);}
        }
    }

    private void dive(int t) {
        // Commit to one line at the end of the hover. A sprint sideways can avoid it.
        Vec3 close=aim.add(0,getTarget()!=null&&!getTarget().onGround()?0:.35,0);
        Vec3 route=new Vec3(close.x-runIn.x,0,close.z-runIn.z).normalize();
        if(t<=27) {
            double u=t/27.;
            Vec3 path=runIn.lerp(close,u).add(0,1.4*Math.sin(u*Math.PI),0);
            planned=path.subtract(position());
            if(planned.length()>1.9)planned=planned.normalize().scale(1.9);
            velocity=planned;
        }else airStep(close.add(route.scale(16)).add(0,13,0),1.21,.31);
        if(t==25) {
            sound("land",2.1f);
            impact=new Vec3(getX(),Math.min(getY(),surface(position())+.13),getZ());
        }
        if(t>=25 && t<40)endpoint(impact);
        if(t>=24 && t<=30) {
            Vec3 talons=position().add(0,.24,0);
            for(LivingEntity e:around(talons,3.8,3.3))
                if(e.getBoundingBox().distanceToSqr(talons)<10.24)hit(e,talons,21,1.18,false);
        }
    }
    /** v2.32.0 - the beat of its wings as it rises: everything around is thrown back (its own kind and allies spared). */
    private void blast(double radius,double push){
        sound("gust",2.8f);
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius,3,radius),x->x!=this&&!(x instanceof Syrkha)&&!isAlliedTo(x)&&!x.isSpectator())){
            Vec3 q=e.position().subtract(position());
            double k=push*(1-Math.min(1,Math.hypot(q.x,q.z)/radius)*.5);
            e.knockback(k,-q.x,-q.z);
            e.setDeltaMovement(e.getDeltaMovement().add(0,.45,0));
            e.hurtMarked=true;
        }
        if(level() instanceof net.minecraft.server.level.ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,getX(),getY()+.3,getZ(),40,radius*.4,.2,radius*.4,.08);
    }
    private List<LivingEntity> around(Vec3 c,double r,double h){
        return level().getEntitiesOfClass(LivingEntity.class,AABB.ofSize(c,2*r,2*h,2*r),this::edible);
    }
    private void line(Vec3 from,Vec3 to,double radius,float damage,boolean fire) {
        Vec3 d=to.subtract(from);
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,new AABB(from,to).inflate(radius),this::edible)) {
            double u=Mth.clamp(e.getBoundingBox().getCenter().subtract(from).dot(d)/Math.max(.00001,d.lengthSqr()),0,1);
            double width=fire?.48+(radius-.48)*u:radius;
            if(e.getBoundingBox().distanceToSqr(from.add(d.scale(u)))<=width*width)
                hit(e,from,damage,action()==STING?.91:fire?.17:.78,fire);
        }
    }
    /** v2.31.0 - every hard-coded blow is tuned for an attack of 16; the attribute (22, raised by Paliers) scales them. */
    float power(){return (float)(getAttributeValue(Attributes.ATTACK_DAMAGE)/16.0);}
    private void hit(LivingEntity e,Vec3 origin,float amount,double push,boolean fire) {
        if(struck.contains(e.getUUID())||!visible(origin,e.getBoundingBox().getCenter()))return;
        if(!fire && !visible(position().add(0,2,0),e.getBoundingBox().getCenter()))return;
        struck.add(e.getUUID());
        if(e.hurt(fire?SyrkhaModule.heat(this,this):damageSources().mobAttack(this),amount*power()*(stage==3?1.12f:1f))) {
            if(fire)e.setSecondsOnFire(ash()?1:3);
            if(action()==STING)e.addEffect(new MobEffectInstance(MobEffects.POISON,80,0),this);
            Vec3 q=e.position().subtract(origin);
            e.knockback(push,-q.x,-q.z);
            e.hurtMarked=true;
        }
    }
}
