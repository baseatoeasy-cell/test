package fr.behemoon.varkhun;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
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
import static fr.behemoon.varkhun.Act.*;

public final class Varkhun extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(Varkhun.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(Varkhun.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> GOAL=SynchedEntityData.defineId(Varkhun.class,EntityDataSerializers.VECTOR3);
    /** v2.33.0 - breathing fire from the air (the client draws the stream during the flight clips). */
    private static final EntityDataAccessor<Boolean> BREATH=SynchedEntityData.defineId(Varkhun.class,EntityDataSerializers.BOOLEAN);
    /** v2.35.0 - whom the head follows (the client's own layer reads it). */
    private static final EntityDataAccessor<Integer> PREY=SynchedEntityData.defineId(Varkhun.class,EntityDataSerializers.INT);
    private static final Act[] ACTS=Act.values();
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.NOTCHED_10);
    private final EnumMap<Act,Integer> cooldown=new EnumMap<>(Act.class);
    private final Set<UUID> struck=new HashSet<>();
    private final StrikeZone[] zones=new StrikeZone[6];
    private BlockPos nest;
    /** v2.51.0 - the lair under the Chief's castle (Alexandre, 30/12: "Varkhûn dort... le joueur doit le frapper pour le réveiller"): he sleeps on his island until a blow
     * wakes him, never leaves the cave, breaks nothing, flies under its roof, and goes back to sleep once alone. Written in his ForgeData by lieux/Antre. */
    private boolean antre(){return getPersistentData().contains("Antre");}
    private static final double VOUTE=42;
    public void coucher(BlockPos ile){nest=ile.immutable();rest=0;entityData.set(MOTION,SLEEP.ordinal());entityData.set(START,level().getGameTime());}
    /** In the cave: is there this much air above? Outside: is there the sky? */
    private boolean ciel(BlockPos p){
        if(!antre())return level().canSeeSky(p);
        for(int i=0;i<16;i++)if(!level().getBlockState(p.above(i)).getCollisionShape(level(),p.above(i)).isEmpty())return false;
        return true;
    }
    private boolean dansAntre(Vec3 p){return Math.abs(p.x-home().x)<100&&Math.abs(p.z-home().z)<100&&p.y<home().y+58&&p.y>home().y-20;}
    private Vec3 destination, impact=Vec3.ZERO, aim=Vec3.ZERO, planned=Vec3.ZERO, velocity=Vec3.ZERO;
    private int rest=660, slumber=880, rearm, airborne, lost, wayTime, provoked, stuck, nextFlight=345;
    private boolean returning, aerial;
    private Act previous;
    private int stage=1;
    /** v2.32.0 - where it lands to fight on (null: its nest); ranged attacks in a row (after two it comes to blows). */
    private Vec3 landAt;
    private int ranged;
    /** v2.33.0 - dives made in this flight, the air breath (ticks left, recharge), stuck ticks in the air. */
    private int dives, breath, breathCd, airStuck;
    /** v2.34.0 - smoothed ground speed; the tail lash's pivot heading; strafing passes made; damage taken lately. */
    private Vec3 groundVel=Vec3.ZERO;
    private float pivot=Float.NaN;
    private int passes, hurtTimer;
    private boolean inPass;
    /** v2.34.0 - ticks of the current run in / fly-past. */
    private int runT;
    private float hurtRecent;
    /** v2.35.0 - the pose, the same on both sides. */
    final Body body=new Body(this);
    /** Client: where the lashing tail was in the last ticks. */
    final List<Vec3[]> lash=new ArrayList<>();
    /** v2.35.0 - blows in a row, the side it circles on, how long it does; under its belly; a flight of its own (pounce, spring back). */
    private int chain, orbit=1, orbitTime, underT, idleT;
    private boolean landed;
    private float turned, turnFrom;
    private Vec3 leapFrom, leapTo, forced;

    public Varkhun(EntityType<? extends Varkhun> type,Level level) {
        super(type,level);
        xpReward=2500;
        setPersistenceRequired();
        setMaxUpStep(2.1f);
    }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,900)
            .add(Attributes.ARMOR,18).add(Attributes.ARMOR_TOUGHNESS,8)
            .add(Attributes.ATTACK_DAMAGE,26).add(Attributes.MOVEMENT_SPEED,.23)
            .add(Attributes.FOLLOW_RANGE,96).add(Attributes.KNOCKBACK_RESISTANCE,1);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOTION,0);entityData.define(START,0L);entityData.define(GOAL,new Vector3f());entityData.define(BREATH,false);entityData.define(PREY,-1);
    }
    Act action(){return ACTS[entityData.get(MOTION)];}
    public String doing(){return action().name();}
    boolean breathing(){return entityData.get(BREATH);}
    int time(){return (int)Math.max(0,Math.min(10000000L,level().getGameTime()-entityData.get(START)));}
    long started(){return entityData.get(START);}
    /** v2.35.0 - points of its body as it stands now (Body: muzzle, nape, three of the tail, trunk, forepaws). */
    private Vec3[] points(float partial,int... slots) {
        Vec3[] p=body.points(partial,Mth.rotLerp(partial,yBodyRotO,yBodyRot),slots);
        Vec3 at=getPosition(partial);
        for(int i=0;i<p.length;i++)p[i]=p[i].add(at);
        return p;
    }
    Vec3 point(int slot,float partial){return points(partial,slot)[0];}
    /** What the head follows: its prey's chest, or nothing. */
    Vec3 focus() {
        Entity e=level().isClientSide?level().getEntity(entityData.get(PREY)):getTarget();
        return e==null||!e.isAlive()?null:e.position().add(0,e.getBbHeight()*.6,0);
    }
    Vec3 end(float partial) {
        Vector3f vec=entityData.get(GOAL);
        return getPosition(partial).add(vec.x,vec.y,vec.z);
    }
    private void endpoint(Vec3 target) {entityData.set(GOAL,target.subtract(position()).toVector3f());}
    /** v2.34.0 - the test harness's ear (null in play). */
    public static java.util.function.Consumer<String> TRACE;
    private void change(Act next) {
        if (next==action()) return;
        if (TRACE!=null) TRACE.accept(next+(getTarget()!=null?String.format(" d%.0f dy%.0f",distanceTo(getTarget()),getY()-getTarget().getY()):""));
        int offset=next==WAKE && action()==LIE?Math.min(50,(int)((1-time()/(double)LIE.length)*50)):0;
        entityData.set(MOTION,next.ordinal());
        entityData.set(START,level().getGameTime()-Math.max(0,offset));
        struck.clear();landed=false;leapFrom=leapTo=forced=null;
        if (getTarget()!=null) aim=getTarget().getBoundingBox().getCenter();
        if(next==DIVE)impact=aim;
        switch(next) {
            case WAKE -> sound("wake",3);
            case ROAR -> sound("roar",4);
            case TAKEOFF -> {sound("wing",3);airborne=0;velocity=Vec3.ZERO;inPass=false;runT=0;}
            case POUNCE -> sound("growl",2.6f);
            case CLAW_L,CLAW_R -> sound("growl",1.4f);
            case RECOIL -> sound("wing",3.2f);
            case FLAME,ORB -> {sound("charge",3); endpoint(point(0,1));}
            case QUAKE -> sound("growl",2);
            case LAND -> sound("wing",2.5f);
            case SLEEP -> {slumber=760+random.nextInt(650);sound("sleep",1.3f);}
            default -> {}
        }
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    /** v2.35.0 - no GeckoLib clip: the pose is Body's (VarkhunClient.Model.setCustomAnimations). */
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar reg) {}
    @Override public void startSeenByPlayer(ServerPlayer player){super.startSeenByPlayer(player);bar.addPlayer(player);}
    @Override public void stopSeenByPlayer(ServerPlayer player){super.stopSeenByPlayer(player);bar.removePlayer(player);}
    @Override protected SoundEvent getHurtSound(DamageSource s){return VarkhunModule.SOUNDS.get("growl").get();}
    @Override protected SoundEvent getDeathSound(){return VarkhunModule.SOUNDS.get("death").get();}
    @Override protected float getSoundVolume(){return 2.4f;}
    @Override public boolean causeFallDamage(float h,float m,DamageSource source){return false;}
    @Override public EntityDimensions getDimensions(Pose pose) {
        if(entityData!=null && entityData.get(MOTION)==SLEEP.ordinal())return EntityDimensions.scalable(8.6f,6.65f);
        return super.getDimensions(pose);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if(MOTION.equals(key))refreshDimensions();
    }
    @Override public boolean isPushable(){return false;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public boolean removeWhenFarAway(double d){return false;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(45);}
    @Override public void addAdditionalSaveData(CompoundTag n) {
        super.addAdditionalSaveData(n);
        if(nest!=null)n.putLong("VarkhunNest",nest.asLong());
        n.putBoolean("VarkhunAsleep",action()==SLEEP||action()==LIE);
        n.putBoolean("VarkhunAir",aerial);n.putInt("VarkhunStage",stage);
        n.putInt("VarkhunRest",rest);n.putInt("VarkhunSlumber",slumber);
        n.putBoolean("VarkhunReturn",returning);
    }
    @Override public void readAdditionalSaveData(CompoundTag n) {
        super.readAdditionalSaveData(n);
        nest=n.contains("VarkhunNest")?BlockPos.of(n.getLong("VarkhunNest")):null;
        stage=Mth.clamp(n.getInt("VarkhunStage"),1,3);
        if(n.contains("VarkhunRest"))rest=n.getInt("VarkhunRest");
        if(n.contains("VarkhunSlumber"))slumber=n.getInt("VarkhunSlumber");
        returning=n.getBoolean("VarkhunReturn");aerial=n.getBoolean("VarkhunAir");
        // Never replay an interrupted hit or a projectile on chunk load.
        entityData.set(MOTION,(isDeadOrDying()?DEATH:aerial?FLIGHT:n.getBoolean("VarkhunAsleep")?SLEEP:IDLE).ordinal());
        entityData.set(START,level().getGameTime());rearm=35;
    }
    @Override public boolean hurt(DamageSource hit,float amount) {
        if (hit.getEntity()==this || hit.getEntity() instanceof Varkhun) return false;
        boolean ok=super.hurt(hit,amount);
        if(ok && isAlive() && !level().isClientSide) {
            hurtRecent+=amount;hurtTimer=100;
            if(hit.getEntity() instanceof LivingEntity e && edible(e)){setTarget(e);provoked=180;}
            if(action()==SLEEP || action()==LIE)change(WAKE);
            if(antre() && hit.getEntity() instanceof net.minecraft.server.level.ServerPlayer j)dev.behemothmoon.advancement.ModTriggers.award(j,"varkhun_reveille");
        }
        return ok;
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        if(!level().isClientSide && isDeadOrDying()){change(DEATH);bar.removeAllPlayers();clearZones();aerial=false;setNoGravity(false);}
    }
    @Override protected void tickDeath() {
        if(deathTime<95)deathTime++;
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
        Vec3[] q=points(0,0,1,5,2,3,4);
        Vec3[] p={q[0].lerp(q[1],.45),q[1].lerp(q[2],.34),q[1].lerp(q[2],.67),q[3],q[4],q[5]};
        for(int i=0;i<p.length;i++){
            if(!level().hasChunkAt(BlockPos.containing(p[i]))){
                if(zones[i]!=null)zones[i].discard();
                zones[i]=null;
                continue;
            }
            StrikeZone z=zones[i];
            if(z==null||z.isRemoved()) {
                z=new StrikeZone(VarkhunModule.PART.get(),level());
                z.attach(this,i);z.setPos(p[i].add(0,-2,0));
                if(level().addFreshEntity(z))zones[i]=z;
            }else z.setPos(p[i].add(0,-2,0));
        }
    }
    private void sound(String key,float v) {
        if(!isSilent())level().playSound(null,getX(),getY()+5,getZ(),VarkhunModule.SOUNDS.get(key).get(),SoundSource.HOSTILE,v,.95f+random.nextFloat()*.1f);
    }
    private Vec3 home(){return nest==null?position():Vec3.atBottomCenterOf(nest);}
    static double flat(Vec3 a,Vec3 b){return Math.hypot(a.x-b.x,a.z-b.z);}
    boolean edible(LivingEntity e) {
        if(e==null||!e.isAlive()||e.level()!=level()||e instanceof Varkhun||e instanceof ArmorStand
            ||dev.behemothmoon.creature.LegionBrain.legion(e)&&antre()||e.isInvulnerable()||e.isSpectator()||e.getType().is(VarkhunModule.EXEMPT)||isAlliedTo(e))return false;
        if(level().getDifficulty()==Difficulty.PEACEFUL || (e instanceof Player p && p.isCreative()))return false;
        return true;
    }
    private boolean visible(Vec3 from,Vec3 to){return clip(from,to).distanceToSqr(to)<.09;}
    private Vec3 clip(Vec3 a,Vec3 b) {
        return level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getLocation();
    }
    private void hunt(boolean sleeping) {
        if(level().getDifficulty()==Difficulty.PEACEFUL){setTarget(null);return;}
        LivingEntity victim=getTarget();
        if(!edible(victim)||antre()&&(!dansAntre(victim.position())||lost>500)||flat(victim.position(),home())>220||distanceTo(victim)>220||lost>1200) {
            setTarget(null);lost=0;
        }
        if(getTarget()!=null) {
            if(tickCount%10==0)lost=visible(point(1,1),getTarget().getEyePosition())?0:lost+10;
            return;
        }
        if(antre()||tickCount%15!=0||returning||level().getDifficulty()==Difficulty.PEACEFUL)return;
        double radius=sleeping?20:84,score=Double.MAX_VALUE;
        List<LivingEntity> candidates=level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius,52,radius),this::edible);
        for(LivingEntity e:candidates){
            double d=distanceTo(e);
            if(d>(sleeping&&e.isShiftKeyDown()?10:radius)||flat(e.position(),home())>116)continue;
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
    private void fullStop(){planned=Vec3.ZERO;velocity=Vec3.ZERO;groundVel=Vec3.ZERO;}
    /** v2.34.0 - the head's own axis (from the neck point to the mouth) at this moment of its clip. */
    Vec3 headAxis(float partial) {
        Vec3[] p=points(partial,0,1);
        Vec3 h=p[0].subtract(p[1]);
        return h.lengthSqr()<1e-4?facing():h.normalize();
    }
    /**
     * v2.34.0 (Alexandre: "le feu sort pas bien de sa bouche, des fois il crache sous ses pieds alors que sa tête n'y
     * pointe pas") - the breath leaves along the head, turned toward the prey by 28 degrees at most.
     */
    private Vec3 breathDir(Vec3 want) {
        // v2.35.0 - the whole neck follows the prey now: the fire leaves along the head, 12 degrees off at most
        Vec3 h=headAxis(0);
        Vec3 w=want.subtract(mouth()).normalize();
        double max=Math.cos(Math.toRadians(12));
        if(h.dot(w)>=max)return w;
        Vec3 axis=h.cross(w);
        if(axis.lengthSqr()<1e-8)return h;
        axis=axis.normalize();
        double a=Math.toRadians(12),c=Math.cos(a),sn=Math.sin(a);
        // Rodrigues: h turned toward w
        return h.scale(c).add(axis.cross(h).scale(sn)).add(axis.scale(axis.dot(h)*(1-c))).normalize();
    }
    /** The breath's origin: just past the jaws, on the head's axis. */
    Vec3 mouth(){return mouth(0);}
    Vec3 mouth(float partial) {
        Vec3[] p=points(partial,0,1);
        Vec3 h=p[0].subtract(p[1]);
        return h.lengthSqr()<1e-4?p[0]:p[0].add(h.normalize().scale(.8));
    }
    /** v2.34.0 - stop where it stands: it slows down (no clip change of its own). */
    private void stand(){planned=Vec3.ZERO;}
    @Override public void travel(Vec3 input) {
        if(!isEffectiveAi() || !isAlive()){super.travel(input);return;}
        Vec3 step=planned;
        if(forced!=null) {
            // v2.35.0 - the pounce and the spring back: an arc of its own
            step=forced;groundVel=new Vec3(forced.x,0,forced.z).scale(.35);
        } else if(!aerial) {
            // v2.34.0 - it gathers speed and slows down instead of starting and stopping dead
            groundVel=groundVel.lerp(new Vec3(planned.x,0,planned.z),planned.horizontalDistance()>groundVel.horizontalDistance()?.13:.2);
            double vy=onGround()?-.09:Math.max(-1.22,getDeltaMovement().y-.08);
            step=new Vec3(groundVel.x,vy,groundVel.z);
            Act now=action();
            double sp=groundVel.horizontalDistance();
            // v2.35.0 - it walks, then gallops, as fast as it goes (the paws' pace follows the ground covered)
            turned=Mth.lerp(.4f,turned,Math.abs(Mth.wrapDegrees(getYRot()-turnFrom)));turnFrom=getYRot();
            if(now==IDLE && (sp>.05||turned>2.2f))change(sp>.27?RUN:WALK);
            else if(now==WALK && sp<.022 && turned<.8f)change(IDLE);
            else if(now==WALK && sp>.29)change(RUN);
            else if(now==RUN && sp<.21)change(sp<.022?IDLE:WALK);
        } else groundVel=Vec3.ZERO;
        if(!level().hasChunkAt(BlockPos.containing(position().add(step.scale(4))))) {
            step=Vec3.ZERO;
            returning=true;
        }
        // v2.33.0 - it forces its way (Alexandre: "quels que soient les obstacles, il doit tout casser pour me retrouver")
        if((getTarget()!=null||stuck>3||airStuck>10) && step.horizontalDistanceSqr()+step.y*step.y>1e-4) {
            AABB next=getBoundingBox().move(step).inflate(.3);
            if(!aerial && forced==null)next=new AABB(next.minX,next.minY+.55,next.minZ,next.maxX,next.maxY,next.maxZ);
            dev.behemothmoon.creature.DragonFire.plough(level(),next,this,110);
        }
        if(antre() && aerial && getY()+step.y>home().y+VOUTE)step=new Vec3(step.x,Math.min(step.y,-.1),step.z);
        setDeltaMovement(step);
        move(MoverType.SELF,step);
        if(aerial)airStuck=horizontalCollision||verticalCollision&&step.y>0?airStuck+1:Math.max(0,airStuck-1);
        fallDistance=0;
        if(!aerial)setDeltaMovement(0,onGround()||forced!=null?0:step.y,0);
        else setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(aerial);
    }
    @Override public void tick(){
        super.tick();
        if(!level().isClientSide && isAlive()) {
            yBodyRot=yHeadRot=getYRot();
            LivingEntity prey=getTarget();
            entityData.set(PREY,prey==null?-1:prey.getId());
        }
        body.tick();
        if(!level().isClientSide && isAlive())placeZones();
        if(level().isClientSide) {
            int t=time();
            if(action()==TAIL && t>=12 && t<=27){lash.add(points(0,2,3,4));if(lash.size()>8)lash.remove(0);}
            else if(!lash.isEmpty())lash.remove(0);
        }
    }
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(nest==null){nest=blockPosition();entityData.set(START,level().getGameTime());}
        if(isNoGravity()!=aerial)setNoGravity(aerial);
        bar.setProgress(Mth.clamp(getHealth()/getMaxHealth(),0,1));
        bar.setVisible(getTarget()!=null||provoked>0||action()==ROAR);
        cooldown.replaceAll((a,t)->Math.max(0,t-1));
        planned=Vec3.ZERO; rearm=Math.max(0,rearm-1);provoked=Math.max(0,provoked-1);
        if(breathCd>0)breathCd--;
        if(hurtTimer>0 && --hurtTimer==0)hurtRecent=0;
        if(breath>0 && (!aerial||getTarget()==null)){breath=0;entityData.set(BREATH,false);}
        if(nextFlight>0)nextFlight--;
        int t=time();Act a=action();
        if(flat(position(),home())>180){returning=true;setTarget(null);}
        hunt(a==SLEEP||a==LIE);
        if(getTarget()!=null && flat(position(),home())<170)returning=false;
        if(a==SLEEP){
            if(getTarget()!=null||!antre()&&--slumber<=0){rest=1100+random.nextInt(500);change(WAKE);}
            else if(t%108==0)sound("sleep",1.3f);
            return;
        }
        if(!a.loop){sequence(a,t);return;}
        if(getTarget()==null && !returning && !aerial && flat(position(),home())>67)returning=true;
        if(aerial){fly(t);return;}
        int phase=getHealth()<getMaxHealth()*.30f?3:getHealth()<getMaxHealth()*.65f?2:1;
        if(phase>stage){stage=phase;change(ROAR);return;}
        if(getTarget()!=null)combat(getTarget());
        else patrol();
    }
    private void patrol() {
        if(--rest<=0||antre()){returning=true;rest=Math.min(rest,0);}
        if(returning && flat(position(),home())<2.8 && Math.abs(getY()-home().y)<3){
            returning=false;destination=null;fullStop();
            if(rest<=0)change(LIE);else change(IDLE);
            return;
        }
        if(!returning && nextFlight==0 && ciel(blockPosition().above(11))){
            destination=null;change(TAKEOFF);return;
        }
        if(returning)destination=home();
        else if(destination==null || --wayTime<1 || flat(position(),destination)<4) {
            if(action()!=IDLE){wayTime=0;destination=null;return;}
            if(action()==IDLE && time()<55)return;
            double a=random.nextDouble()*2*Math.PI;
            destination=home().add(Math.cos(a)*44,0,Math.sin(a)*44);wayTime=285;
        }
        if(action()==IDLE && time()<50)return;
        approach(destination);
    }
    private void approach(Vec3 target) {
        face(target,4.5f);
        float off=Math.abs(Mth.wrapDegrees(yawTo(target)-getYRot()));
        if(off>110){stand();return;}
        Vec3 front=position().add(facing().scale(5.5));
        boolean cliff=front.y-surface(front)>4;
        if(horizontalCollision||isInWater()||isInLava()||cliff||flat(position(),target)<1)stuck++;else stuck=0;
        if(cliff && stuck<=7)return;
        if(stuck>7) {
            stuck=0;
            if(ciel(blockPosition().above(10)))change(TAKEOFF);
            else destination=null;
            return;
        }
        planned=facing().scale(.192*Math.max(.3,Math.cos(Math.toRadians(off))));
        step();
    }
    private int surface(Vec3 pos) {
        BlockPos b=BlockPos.containing(pos);
        if(antre()) { // (the cave's floor, not the castle's roofs)
            BlockPos.MutableBlockPos m=new BlockPos.MutableBlockPos(b.getX(),Math.min(b.getY()+3,(int)home().y+40),b.getZ());
            for(int i=0;i<70;i++,m.move(0,-1,0))if(!level().getBlockState(m).getCollisionShape(level(),m).isEmpty())return m.getY()+1;
            return (int)home().y;
        }
        return level().hasChunkAt(b)?level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,b.getX(),b.getZ()):nest.getY();
    }
    /** v2.34.0 - flight at a steady speed that turns at most {@code turn} degrees a tick (wide, banked turns). */
    private void airTurn(Vec3 dest,double speed,float turn){
        Vec3 flatV=new Vec3(velocity.x,0,velocity.z);
        double cur=flatV.length();
        float curYaw=cur<.05?getYRot():(float)Math.toDegrees(Math.atan2(-flatV.x,flatV.z));
        Vec3 to=dest.subtract(position());
        float want=(float)Math.toDegrees(Math.atan2(-to.x,to.z));
        float yaw=Mth.approachDegrees(curYaw,want,turn);
        double sp=Mth.lerp(.08,cur,speed);
        Vec3 dir=Vec3.directionFromRotation(0,yaw);
        double vy=Mth.clamp((dest.y-getY())*.08,-.6,.6);
        velocity=new Vec3(dir.x*sp,Mth.lerp(.15,velocity.y,vy),dir.z*sp);
        if(horizontalCollision)velocity=velocity.add(0,.37,0);
        planned=velocity;
    }
    private void airStep(Vec3 dest,double speed,double rate){
        Vec3 delta=dest.subtract(position());
        Vec3 desired=delta.normalize().scale(Math.min(speed,delta.length()*.28));
        velocity=velocity.lerp(desired,rate);
        if(horizontalCollision)velocity=velocity.add(0,.37,0);
        planned=velocity;
    }
    private void fly(int t) {
        airborne++;
        LivingEntity target=getTarget();
        if(target==null && (airborne>245||--rest<=0))returning=true;
        if(landAt!=null && !returning) {
            double distance=flat(position(),landAt);
            if(distance<4 && getY()<landAt.y+27 || airStuck>40){fullStop();wingBlast(14,2.2);change(LAND);return;}
            face(landAt,6);
            airStep(landAt.add(0,distance>18?16:9,0),1.4,.24);
            if(target!=null) {
                float r=Mth.wrapDegrees(yawTo(target.position())-getYRot());
                double dd=flat(position(),target.position());
                if(breath>0 || Math.abs(r)<45 && dd>6 && dd<44)breathe(target,t);
            }
            if(action()==FLIGHT && t%38==7)sound("wing",3.1f);
            return;
        }
        if(returning || target==null) {
            if(returning) {
                face(home(),5);
                double distance=flat(position(),home());
                if(distance<3.7&&getY()<home().y+27) {fullStop();change(LAND);return;}
                airStep(home().add(0,distance>24?29:19,0),1.31,.2);
            }else{
                double a=airborne*.021+getId();
                Vec3 goal=home().add(53*Math.sin(a),0,53*Math.cos(a));
                face(goal,3.8f);
                double ground=Math.max(surface(position().add(facing().scale(16))),surface(goal));
                airStep(new Vec3(goal.x,Math.max(home().y,ground)+23+3*Math.sin(a),goal.z),1.24,.11);
            }
            wings(t);
            return;
        }
        // v2.34.0 - aerial combat as a dragon flies (Alexandre: "ses déplacements dans les airs pas fluides"): strafing
        // runs - it comes in at the prey breathing fire, flies on past it, banks round in a wide turn, and comes again;
        // dives now and then; after three runs it lands by its prey. Its heading follows its flight.
        double d=flat(position(),target.position());
        Vec3 prey=target.getBoundingBox().getCenter();
        boolean exposed=antre()||level().canSeeSky(target.blockPosition().above());
        boolean grounded=target.onGround() || target.getY()-surface(target.position())<3;
        if(!exposed) {
            // the prey hides underground or under a roof: straight at it, through the rock
            face(target.position(),6);
            airStep(prey,1.25,.3);
            breathe(target,t);
            wings(t);
            if(d<8 && Math.abs(target.getY()-getY())<6){fullStop();landAt=position();change(LAND);}
            return;
        }
        // v2.34.0 - strafing runs (CI showed the old turn, aimed off its own heading, circling the prey for ever): in at
        // the prey, breathing fire; past it (overhead, or when the prey slips inside its turn) straight on to 28 blocks;
        // then round again in a wide banked turn (5 degrees a tick at full speed). After three runs it lands by its prey.
        float rel=Mth.wrapDegrees(yawTo(target.position())-getYRot());
        runT++;
        if(inPass) {
            if(d>28 || runT>70){inPass=false;runT=0;passes++;if(TRACE!=null)TRACE.accept("pass "+passes);}
        } else if(d<9 || d<16 && Math.abs(rel)>60 || runT>140) {inPass=true;runT=0;}
        if(grounded && d<48 && (passes>=3 || dives>=2 || airborne>600)) {
            Vec3 side=position().subtract(target.position());
            side=new Vec3(side.x,0,side.z);
            side=side.lengthSqr()<1?facing().scale(-1):side.normalize();
            Vec3 spot=target.position().add(side.scale(10));
            landAt=new Vec3(spot.x,surface(spot),spot.z);
            passes=0;
            return;
        }
        if(!inPass && breath==0 && cd(DIVE) && d>14 && d<56 && Math.abs(rel)<20 && random.nextInt(40)==0) {attack(DIVE,130);dives++;return;}
        double alt=Math.max(target.getY(),surface(target.position()))+12;
        Vec3 dest;
        if(inPass) {
            Vec3 on=new Vec3(velocity.x,0,velocity.z);
            on=on.lengthSqr()<.01?facing():on.normalize();
            dest=position().add(on.scale(30));
        } else dest=target.position();
        airTurn(new Vec3(dest.x,alt,dest.z),1.35,inPass?1.5f:5f);
        // fire on the run in, the prey before its head, from 6 to 44 blocks
        if(breath>0 || !inPass && Math.abs(rel)<45 && d<44 && d>6)breathe(target,t);
        if(TRACE!=null && airborne%10==0)TRACE.accept(String.format("fly d%.0f rel%.0f %s breath%d",d,rel,inPass?"past":"in",breath));
        // the heading follows the flight (it does not slide sideways)
        if(velocity.horizontalDistanceSqr()>.01)setYRot(Mth.approachDegrees(getYRot(),(float)Math.toDegrees(Math.atan2(-velocity.x,velocity.z)),10f));
        yHeadRot=yBodyRot=getYRot();
        wings(t);
    }
    private void wings(int t) {
        // v2.35.0 - it beats its wings to climb or gather speed, and glides the rest of the time
        if(action()==FLIGHT) {
            if(t%36==7)sound("wing",3.1f);
            if(t>=40 && velocity.y<.06 && velocity.horizontalDistance()>.9)change(GLIDE);
        }else if(t>=26 && (velocity.y>.14||velocity.horizontalDistance()<.7||t>84))change(FLIGHT);
    }
    /** v2.33.0 - fire from the air: 3 s of breath on the prey, every 8 s, that burns through cover. */
    private void breathe(LivingEntity target,int t) {
        if(breath==0 && breathCd==0 && distanceTo(target)<48) {
            breath=64;breathCd=aerial?80:120;sound("flame",3.4f); // v2.34.0 - in the air, fire on every run
            if (TRACE!=null) {
                Vec3 w0=target.getBoundingBox().getCenter().subtract(mouth()).normalize();
                TRACE.accept(String.format("breath: head-to-prey %.0f deg, mouth %.1f above feet", Math.toDegrees(Math.acos(Mth.clamp(headAxis(1).dot(w0),-1,1))), mouth().y-getY()));
            }
        }
        if(breath<=0)return;
        breath--;
        entityData.set(BREATH,breath>0);
        Vec3 o=mouth();
        Vec3 want=target.getBoundingBox().getCenter().add(target.getDeltaMovement().scale(4));
        Vec3 dir=breathDir(want);
        Vec3 e=clip(o,o.add(dir.scale(48)));
        endpoint(e);
        if(breath%8==0){struck.clear();line(o,e,3.2,22,true);}
        if(breath%3==0){
            if(e.distanceToSqr(want)>4)dev.behemothmoon.creature.DragonFire.burn(level(),e,1.9,this);
            dev.behemothmoon.creature.DragonFire.scorch(level(),e,this);
        }
    }
    private boolean ready(Act a) {return cooldown.getOrDefault(a,0)==0&&previous!=a;}
    private void attack(Act a,int cd) {previous=a;cooldown.put(a,cd);change(a);}
    private boolean cd(Act a){return cooldown.getOrDefault(a,0)==0;}
    /**
     * v2.35.0 - a dragon that thinks (Alexandre, 21/12: "une nouvelle approche pour fluidifier ses attaques, ses
     * mouvements, son IA"). It never stands and waits: between two exchanges it prowls round its prey, its head on it.
     * It picks its blow by where the prey is (jaws, claws, tail, weight, pounce, fire), chains them while they land,
     * springs back from who hides under its belly, runs down who flees, and takes to the air as before.
     */
    private void combat(LivingEntity prey) {
        Vec3 at=prey.position();
        double d=flat(position(),at);
        float rel=Mth.wrapDegrees(yawTo(at)-getYRot());
        float angle=Math.abs(rel);
        double up=at.y-getY();
        Vec3 run=new Vec3(prey.getX()-prey.xo,0,prey.getZ()-prey.zo);
        Vec3 out=new Vec3(at.x-getX(),0,at.z-getZ()).normalize();
        boolean flees=d>13 && run.dot(out)>.13;
        boolean flying=!prey.onGround() && at.y-surface(at)>4;
        boolean wounded=hurtRecent>getMaxHealth()*.1f;
        if(rearm==0 && nextFlight==0 && (flying || d>48 || up>10 || wounded)) {wingBlast(16,2.6);dives=0;passes=0;hurtRecent=0;chain=0;change(TAKEOFF);return;}
        // under its belly: it springs back with a beat of its wings
        underT=d<5.5&&Math.abs(up)<7?underT+1:Math.max(0,underT-2);
        if(underT>12 && cd(RECOIL)){underT=0;attack(RECOIL,80);return;}
        // behind it, or at its flank: the tail
        if(rearm<8 && angle>95 && d<20 && cd(TAIL)) {lashAt(rel);return;}
        if(rearm>0){prowl(prey,d);return;}
        if(angle>48) {
            face(at,stage==3?10f:8f);
            if(d>9)planned=facing().scale(.12);
            return;
        }
        boolean los=visible(point(1,0),prey.getEyePosition());
        List<Act> options=new ArrayList<>();
        List<Integer> weights=new ArrayList<>();
        if(d>6.5 && d<20 && up<11 && cd(BITE)){options.add(BITE);weights.add(d>10?6:3);}
        Act rake=rel>0?CLAW_R:CLAW_L;
        if(d<12 && up<6 && cd(rake)){options.add(rake);weights.add(d<9?6:3);}
        if(d<17 && up<4 && cd(QUAKE)){options.add(QUAKE);weights.add(prey.isBlocking()||around(position(),14,5).size()>1?4:2);}
        if(d<19 && cd(TAIL)){options.add(TAIL);weights.add(2);}
        if(d<14 && stage>1 && cd(ROAR)){options.add(ROAR);weights.add(1);}
        if(d>9 && d<50 && ranged<2 && cd(FLAME) && (los||d<30)){options.add(FLAME);weights.add(d>20?3:2);}
        if(d>16 && d<34 && up<9 && up>-9 && cd(POUNCE) && los){options.add(POUNCE);weights.add(flees?12:6);}
        if(d>24 && d<70 && ranged<2 && cd(ORB)){options.add(ORB);weights.add(3);}
        int k=options.indexOf(previous);
        if(k>=0){options.remove(k);weights.remove(k);}
        int total=weights.stream().mapToInt(Integer::intValue).sum();
        if(total>0 && !(flees && d>34)) {
            int roll=random.nextInt(total);
            Act pick=options.get(options.size()-1);
            for(int n=0;n<options.size();n++){roll-=weights.get(n);if(roll<0){pick=options.get(n);break;}}
            idleT=0;
            if(pick==TAIL){lashAt(rel);return;}
            boolean shot=pick==FLAME||pick==ORB;
            ranged=shot?ranged+1:0;
            attack(pick,switch(pick){case BITE->16;case CLAW_L,CLAW_R->14;case QUAKE->130;case ROAR->260;case POUNCE->110;case FLAME->170;default->140;});
            return;
        }
        if(d>17 || !los)charge(at.add(run.scale(8)));
        else if(++idleT>25){idleT=0;rearm=20;}      // nothing fits: a turn round it, then again
        else prowl(prey,d);
    }
    /** The lash goes round clockwise from its right flank: it turns so the prey stands in the path of the whip. */
    private void lashAt(float rel) {
        float spin=rel>25&&rel<150?rel-150:Mth.positiveModulo(rel+110,360);
        if(spin>200)spin-=360;
        pivot=getYRot()+Mth.clamp(spin,-130,150);
        ranged=0;
        attack(TAIL,55);
    }
    /** Round the prey at some seventeen blocks, its flank half turned, its head on it. */
    private void prowl(LivingEntity prey,double d) {
        if(--orbitTime<=0){orbitTime=50+random.nextInt(60);if(random.nextInt(3)==0)orbit=-orbit;}
        if(horizontalCollision&&orbitTime<40){orbit=-orbit;orbitTime=60;}
        float lead=Mth.clamp((float)(d-17)*7f,-58,62);
        float heading=yawTo(prey.position())+orbit*(82-lead);
        turnTo(heading,5.5f);
        double speed=Math.max(.35,Math.cos(Math.toRadians(Math.min(85,Math.abs(Mth.wrapDegrees(heading-getYRot()))))));
        planned=facing().scale(.215*speed);
        step();
    }
    private void turnTo(float heading,float speed) {
        setYRot(Mth.approachDegrees(getYRot(),heading,speed));
        yHeadRot=yBodyRot=getYRot();
    }
    private float stride;
    /** A footfall every quarter of a stride. */
    private void step() {
        double was=stride;
        stride+=(float)groundVel.horizontalDistance();
        double q=action()==RUN?Moves.STRIDE_RUN/2:Moves.STRIDE_WALK/4;
        if(action()!=IDLE && Math.floor(was/q)!=Math.floor(stride/q))sound("step",action()==RUN?1.7f:1.26f);
    }
    /** Straight at the prey (where it will be), at a gallop, turning as it runs, through whatever stands in the way. */
    private void charge(Vec3 target) {
        face(target,7);
        float off=Math.abs(Mth.wrapDegrees(yawTo(target)-getYRot()));
        if(off>110){planned=facing().scale(.1);return;}
        planned=facing().scale((stage==3?.56:.5)*Math.max(.35,Math.cos(Math.toRadians(off))));
        step();
    }
    /** After a blow: another at once while they land and the prey is near (two in a row, then three, then four), else a pause. */
    private boolean follow(double reach) {
        LivingEntity v=getTarget();
        return v!=null && chain<stage+1 && flat(position(),v.position())<reach && random.nextFloat()<(landed?.8f:.5f);
    }
    /** An arc flown by the server over some ticks (from t0 to t1). */
    private void arc(int t,int t0,int t1,double rise) {
        double u=Mth.clamp((t+1-t0)/(double)(t1-t0),0,1);
        Vec3 want=leapFrom.lerp(leapTo,u).add(0,4*rise*u*(1-u),0);
        forced=want.subtract(position());
    }

    private void sequence(Act a,int t) {
        LivingEntity victim=getTarget();
        forced=null;
        if((a==ORB||a==FLAME||a==BITE||a==CLAW_L||a==CLAW_R||a==POUNCE||a==QUAKE) && victim!=null && t<(a==ORB||a==FLAME?19:9)) {
            face(victim.position(),a==ORB||a==FLAME?2.5f:5f);
            aim=victim.getBoundingBox().getCenter().add(victim.getDeltaMovement().scale(a==ORB?7:2));
        }
        switch(a) {
            case LIE -> {if(victim!=null){change(WAKE);return;}}
            case TAKEOFF -> {
                if(t==14){aerial=true;setNoGravity(true);sound("quake",1.6f);}
                if(t>=14)airStep(position().add(facing().scale(5)).add(0,home().y+25-getY(),0),1.21,.31);
            }
            case LAND -> {
                if(aerial) {
                    Vec3 to=landAt!=null?landAt:home();
                    double diff=to.y-getY();
                    planned=new Vec3((to.x-getX())*.17,Math.max(-1.44,Math.min(-.13,diff*.25)),(to.z-getZ())*.17);
                    if(onGround()||Math.abs(diff)<.24||t>=29) {
                        fullStop();aerial=false;setNoGravity(false);sound("quake",2.4f);
                    }
                }
            }
            case DIVE -> {
                if(t==1){impact=aim;endpoint(aim);}
                if(t<=28)airStep(aim.add(0,getTarget()!=null&&!getTarget().onGround()?0:2.1,0),2.7,.46);
                else airStep(position().add(facing().scale(8)).add(0,15,0),1.52,.23);
                if(t==28) {
                    sound("quake",3.4f);
                    impact=new Vec3(getX(),Math.min(getY(),surface(position())+.27),getZ());
                }
                if(t>=28 && t<=45)endpoint(impact);
                if(t>=25&&t<=32)blast(position(),11,40,2.2,false);
            }
            case BITE -> {
                // v2.35.0 - the whole body goes with the jaws, or draws back if the prey is under the chin
                if(t==7)sound("bite",2.3f);
                if(t>=4 && t<=10 && victim!=null)planned=facing().scale(Mth.clamp((flat(position(),victim.position())-14.5)/6,-.45,.95));
                if(t>=10&&t<=13) {
                    Vec3[] p=points(0,1,0);
                    landed|=sweep(p[0],p[1].add(p[1].subtract(p[0]).normalize().scale(1.6)),3.3,5,56,.9);
                }
                if(t==20 && follow(20))next();
            }
            case CLAW_L,CLAW_R -> {
                if(t==9)sound("sweep",2.2f);
                if(t>=4 && t<=11 && victim!=null)planned=facing().scale(Mth.clamp((flat(position(),victim.position())-8)/7,-.3,.6));
                if(t>=11&&t<=14) {
                    Vec3 paw=point(a==CLAW_L?6:7,0);
                    landed|=sweep(position().add(facing().scale(3)).add(0,3,0),paw.add(facing().scale(1.5)),3.6,5,44,1.6);
                }
                if(t==19 && follow(17))next();
            }
            case TAIL -> {
                // v2.34.0 - it spins on itself to bring its tail round on the prey, then lashes
                if(t<18 && !Float.isNaN(pivot))turnTo(pivot,t<6?4:12);
                if(t==18)pivot=Float.NaN;
                if(t==12)sound("sweep",2.9f);
                if(t>=13&&t<=25) {
                    // v2.35.0 - what the tail itself touches, from its root to its tip
                    Vec3[] p=points(0,5,2,3,4);
                    for(int i=0;i<3;i++)landed|=sweep(p[i],p[i+1],3.6,6,38,3.0);
                }
                if(t==31 && follow(18))next();
            }
            case POUNCE -> {
                if(t==9 && victim!=null) {
                    Vec3 to=victim.position().add(new Vec3(victim.getX()-victim.xo,0,victim.getZ()-victim.zo).scale(9)),f=new Vec3(to.x-getX(),0,to.z-getZ());
                    double len=f.length(),go=Mth.clamp(len-7.5,2,30);
                    leapFrom=position();leapTo=position().add(f.scale(go/Math.max(.01,len)));
                    leapTo=new Vec3(leapTo.x,Mth.clamp(to.y,getY()-10,getY()+10),leapTo.z);
                    turnTo(yawTo(to),30);sound("wing",3f);
                }
                if(t>=10 && t<22) {
                    if(leapFrom==null){change(IDLE);return;}
                    arc(t,10,22,Math.max(3,leapFrom.distanceTo(leapTo)*.2));
                }
                if(t==22) {
                    Vec3 c=position().add(facing().scale(5.5)).add(0,1,0);
                    sound("quake",3.6f);
                    blast(c,9,52,2.0,false);landed=!struck.isEmpty();
                    for(int k=0;k<4;k++)dev.behemothmoon.creature.DragonFire.burn(level(),c.add(random.nextGaussian()*2.6,-2,random.nextGaussian()*2.6),1.5,this);
                }
                if(t==29 && follow(20))next();
            }
            case RECOIL -> {
                if(t==5) {
                    wingBlast(12,2.4);
                    leapFrom=position();leapTo=position().add(facing().scale(-12));
                    leapTo=new Vec3(leapTo.x,Mth.clamp(surface(leapTo),getY()-6,getY()+4),leapTo.z);
                }
                if(t>=6 && t<16 && leapFrom!=null)arc(t,6,16,3.2);
                if(t==16)sound("quake",1.6f);
            }
            case FLAME -> {
                if(t==20)sound("flame",3.4f);
                if(t>=20 && t<=86) {
                    // v2.33.0 - longer (3.3 s), farther (52 blocks), harder (22 a puff), and it burns through cover
                    if(victim!=null && edible(victim)) {
                        Vec3 want=victim.getBoundingBox().getCenter();
                        Vec3 step=want.subtract(aim);
                        aim=step.lengthSqr()>.49?aim.add(step.normalize().scale(.7)):want;
                        face(victim.position(),3.5f);
                    }
                    Vec3 o=mouth();
                    Vec3 d=breathDir(aim);
                    double full=52*Mth.clamp((t-20)/7.,0,1);
                    Vec3 e=clip(o,o.add(d.scale(full)));
                    endpoint(e);
                    if(t>=24 && t<=84 && (t-24)%8==0) {struck.clear();line(o,e,3.8,22,true);}
                    if(t>=24 && t<=84 && t%3==0) {
                        if(e.distanceTo(o)<full-1)dev.behemothmoon.creature.DragonFire.burn(level(),e,1.9,this);
                        dev.behemothmoon.creature.DragonFire.scorch(level(),e,this);
                    }
                }
            }
            case ORB -> {
                if(t==28) {
                    Vec3 o=mouth();
                    Vec3 dir=breathDir(aim);
                    sound("launch",3.1f);
                    BlackSun sun=new BlackSun(VarkhunModule.SUN.get(),level());
                    sun.launch(this,o,dir.scale(1.86));
                    level().addFreshEntity(sun);
                }
            }
            case ROAR -> {
                // v2.33.0 - its roar is a blast of wings and heat: everything within 15 blocks thrown back and hurt
                if(t==22 && getTarget()!=null) {
                    wingBlast(15,3.0);
                    for(LivingEntity e:around(position(),15,8))if(flat(position(),e.position())<15)hit(e,position().add(0,3,0),24,0.4,true);
                }
            }
            case QUAKE -> {
                if(t==26)sound("quake",3.7f);
                if(t==26) {
                    // the ground breaks under the stomp
                    Vec3 b0=position().add(facing().scale(5));
                    for(int k=0;k<6;k++)dev.behemothmoon.creature.DragonFire.burn(level(),b0.add(random.nextGaussian()*3,-1,random.nextGaussian()*3),1.6,this);
                }
                if(t>=26 && t<=53){
                    Vec3 base=position().add(facing().scale(5));
                    double r=4+(t-26)*26./27.;
                    for(LivingEntity e:around(base,32,5)) {
                        double dist=flat(base,e.position());
                        if((Math.abs(dist-r)<1.9||t==26&&dist<6)&&e.getY()<base.y+1.6)
                            {hit(e,base.add(0,1.6,0),42,3.6,false);e.setDeltaMovement(e.getDeltaMovement().add(0,.7,0));}
                    }
                }
            }
            default -> {}
        }
        if(t<a.length)return;
        switch(a) {
            case LIE -> change(SLEEP);
            case TAKEOFF,DIVE -> change(FLIGHT);
            case LAND -> {nextFlight=getTarget()!=null?70:480;landAt=null;airborne=0;dives=0;ranged=0;returning=false;destination=null;rearm=getTarget()!=null?6:33;change(IDLE);}
            case WAKE -> {rest=1240;rearm=20;change(IDLE);}
            case RECOIL -> {rearm=4;change(IDLE);}
            default -> {chain=0;rearm=stage==1?34:stage==2?24:14;change(IDLE);}
        }
    }
    /** v2.35.0 - straight on with another blow (the clips blend, the recovery is cut short). */
    private void next() {
        chain++;rearm=0;
        change(IDLE);
        LivingEntity v=getTarget();
        if(v!=null)combat(v);
    }
    /** What a limb passing from a to b strikes: near it seen from above, and within some height of it. */
    private boolean sweep(Vec3 a,Vec3 b,double radius,double tall,float damage,double push) {
        boolean any=false;
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,new AABB(a,b).inflate(radius,tall,radius),this::edible)) {
            Vec3 c=e.position();
            double dx=b.x-a.x,dz=b.z-a.z,l=dx*dx+dz*dz;
            double u=l<1e-6?0:Mth.clamp(((c.x-a.x)*dx+(c.z-a.z)*dz)/l,0,1);
            double off=Math.hypot(a.x+dx*u-c.x,a.z+dz*u-c.z)-e.getBbWidth()/2,h=a.y+(b.y-a.y)*u;
            if(off>radius || c.y>h+tall*.6 || c.y+e.getBbHeight()<h-tall)continue;
            int n=struck.size();
            hit(e,position().add(0,4,0),damage,push,false);
            any|=struck.size()>n;
        }
        return any;
    }
    private List<LivingEntity> around(Vec3 c,double r,double h){
        return level().getEntitiesOfClass(LivingEntity.class,AABB.ofSize(c,2*r,2*h,2*r),this::edible);
    }
    private void line(Vec3 from,Vec3 to,double radius,float damage,boolean fire) {
        Vec3 d=to.subtract(from);
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,new AABB(from,to).inflate(radius),this::edible)) {
            double u=Mth.clamp(e.getBoundingBox().getCenter().subtract(from).dot(d)/Math.max(.00001,d.lengthSqr()),0,1);
            double width=fire?.9+(radius-.9)*u:radius;
            if(e.getBoundingBox().distanceToSqr(from.add(d.scale(u)))<=width*width)
                hit(e,from,damage,action()==TAIL?3.0:fire?.17:.78,fire);
        }
    }
    private void blast(Vec3 p,double r,float damage,double push,boolean fire) {
        for(LivingEntity e:around(p,r,r))if(e.getBoundingBox().distanceToSqr(p)<r*r)hit(e,p,damage,push,fire);
    }
    /** v2.32.0 - the blows are tuned for an attack of 26; the attribute (raised by Paliers) scales them. */
    float power(){return (float)(getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)/26.0);}
    /** v2.32.0 - the beat of its wings as it rises: everything around is thrown back (its own kind and allies spared). */
    private void wingBlast(double radius,double push){
        sound("wing",3.4f);
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius,4,radius),x->x!=this&&!(x instanceof Varkhun)&&!isAlliedTo(x)&&!x.isSpectator())){
            Vec3 q=e.position().subtract(position());
            e.knockback(push*(1-Math.min(1,Math.hypot(q.x,q.z)/radius)*.5),-q.x,-q.z);
            e.setDeltaMovement(e.getDeltaMovement().add(0,.55,0));
            e.hurtMarked=true;
        }
        if(level() instanceof net.minecraft.server.level.ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,getX(),getY()+.4,getZ(),70,radius*.4,.3,radius*.4,.12);
    }
    private void hit(LivingEntity e,Vec3 origin,float amount,double push,boolean fire) {
        if(struck.contains(e.getUUID())||!visible(origin,e.getBoundingBox().getCenter()))return;
        struck.add(e.getUUID());
        if(e.hurt(fire?VarkhunModule.heat(this,this):damageSources().mobAttack(this),amount*power()*(stage==3?1.12f:1f))) {
            if(fire)e.setSecondsOnFire(4);
            Vec3 q=e.position().subtract(origin);
            e.knockback(push,-q.x,-q.z);
            e.hurtMarked=true;
        }
    }
}

