package dev.behemothmoon.ysmera;

import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Petit attaquant volant temporaire. Animation partagée avec les clients qui le suivent. */
public final class SpectreInfernal extends FlyingMob {
    public static final String ID="behemothmoon:spectre_infernal";
    public static final int LIFETIME=480, PERIOD=67;
    private static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(SpectreInfernal.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SINCE=SynchedEntityData.defineId(SpectreInfernal.class,EntityDataSerializers.LONG);
    private static final String[] CLIPS={"spectre.sortie","spectre.vol","spectre.taille","spectre.dissipation","spectre.veille"};
    private Mob caster;
    private int index;
    private long born, next, contact=Long.MIN_VALUE;
    private LivingEntity victim;
    public SpectreInfernal(EntityType<? extends SpectreInfernal> type,Level level){
        super(type,level);
        setNoGravity(true);xpReward=0;
    }
    public static EntityType<SpectreInfernal> type(){
        return EntityType.Builder.<SpectreInfernal>of(SpectreInfernal::new,MobCategory.MONSTER)
                .sized(.65f,1.31f).fireImmune().noSave().clientTrackingRange(10).updateInterval(1).build(ID);
    }
    public static AttributeSupplier.Builder attributes(){
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,24).add(Attributes.ARMOR,3)
                .add(Attributes.FLYING_SPEED,.38).add(Attributes.FOLLOW_RANGE,36).add(Attributes.ATTACK_DAMAGE,15);
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(MOTION,0);entityData.define(SINCE,0L);
    }
    private void pose(int i,long time){
        if(entityData.get(MOTION)!=i){entityData.set(MOTION,i);entityData.set(SINCE,time);}
    }
    public String clip(){return CLIPS[entityData.get(MOTION)];}
    public float seconds(float partial){return Math.max(0,level().getGameTime()-entityData.get(SINCE)+partial)/20f;}
    public Mob caster(){return caster;}
    /** v2.35.0 - its own voice (Ysmera's sound files), its passing breath, and how it goes out when it is struck down. */
    private void cry(String kind,float volume){
        var e=dev.behemothmoon.registry.ModCreatureSounds.get("ysmera",kind);
        if(e!=null)playSound(e,volume,.94f+random.nextFloat()*.12f);
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return dev.behemothmoon.registry.ModCreatureSounds.get("ysmera","souffle");}
    @Override public int getAmbientSoundInterval(){return 90;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s){return net.minecraft.sounds.SoundEvents.VEX_HURT;}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return net.minecraft.sounds.SoundEvents.VEX_DEATH;}
    @Override public void die(net.minecraft.world.damagesource.DamageSource s){
        super.die(s);
        if(!level().isClientSide)pose(3,level().getGameTime());
    }
    public int slot(){return index;}
    void call(Mob owner,LivingEntity aim,int i){
        caster=owner;index=i;born=level().getGameTime();next=born+81+8L*i;
        entityData.set(SINCE,born);setTarget(aim);
        setPersistenceRequired();
    }
    @Override public boolean isAlliedTo(Entity e){
        return e==caster || (caster!=null && e instanceof SpectreInfernal s && s.caster==caster) || super.isAlliedTo(e);
    }
    @Override public boolean removeWhenFarAway(double dist){return false;}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        long now=level().getGameTime(), age=now-born;
        if(caster==null||!caster.isAlive()||caster.level()!=level()||age>=LIFETIME){discard();return;}
        if(age>=LIFETIME-20){
            pose(3,now);setDeltaMovement(0,.026,0);return;
        }
        LivingEntity enemy=getTarget();
        if(age<28){setDeltaMovement(0,.022,0);return;}
        final LivingEntity p=enemy;
        if(p==null||!p.isAlive()||p instanceof net.minecraft.world.entity.player.Player q&&(q.isCreative()||q.isSpectator())||p.level()!=level()){
            pose(4,now);victim=null;
            setDeltaMovement(caster.position().add(0,2,0).subtract(position()).scale(.075));
            return;
        }
        double a=index*2.39996+age*.061;
        Vec3 goal=p.position().add(2.34*Math.sin(a),1.53+.67*Math.sin(age*.109+index),2.34*Math.cos(a));
        double speed=.43;
        if(now>=next && distanceToSqr(p)<20 && hasLineOfSight(p)){
            pose(2,now);victim=p;contact=now+13;next=now+PERIOD;
        }
        if(entityData.get(MOTION)==2 && victim==p && now<contact+13){
            if(now<=contact+2){
                Vec3 away=position().subtract(p.position()).multiply(1,0,1).normalize();
                goal=p.position().add(away.scale(.79)).add(0,.47,0);
                speed=.61;
            }
            if(now==contact-4)cry("lame",.8f);
            if(now==contact && distanceToSqr(p)<=3.24 && hasLineOfSight(p))doHurtTarget(p);
        }else{pose(1,now);victim=null;}
        Vec3 v=goal.subtract(position());
        if(v.length()>speed)v=v.normalize().scale(speed);
        if(horizontalCollision)v=v.add(0,.25,0);
        setDeltaMovement(getDeltaMovement().lerp(v,.62));
        getLookControl().setLookAt(p,55,50);
        setYRot((float)Math.toDegrees(Math.atan2(getX()-p.getX(),p.getZ()-getZ())));
        setYBodyRot(getYRot());
    }
}
