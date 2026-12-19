package fr.behemoon.varkhun;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.syncher.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;

/** Swept collisions. No block destruction or lingering fire blocks. */
public final class BlackSun extends Entity {
    private static final EntityDataAccessor<Integer> IMPACT=SynchedEntityData.defineId(BlackSun.class,EntityDataSerializers.INT);
    private Varkhun caster;
    BlackSun(EntityType<? extends BlackSun> type,Level level){super(type,level);noPhysics=true;}
    void launch(Varkhun owner,Vec3 pos,Vec3 velocity){
        caster=owner;setPos(pos);setDeltaMovement(velocity);
    }
    int impact(){return entityData.get(IMPACT);}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(21);}
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            if(impact()==0)setPos(position().add(getDeltaMovement()));
            return;
        }
        if(impact()!=0){
            if(impact()>19)discard();else entityData.set(IMPACT,impact()+1);
            return;
        }
        Vec3 from=position(),to=from.add(getDeltaMovement());
        if(caster==null||caster.isRemoved()||tickCount>55||!level().hasChunkAt(BlockPos.containing(to))){discard();return;}
        BlockHitResult block=level().clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
        Vec3 stop=block.getLocation();
        boolean collide=block.getType()!=HitResult.Type.MISS;
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,new AABB(from,stop).inflate(1.55),caster::edible)) {
            AABB b=e.getBoundingBox().inflate(1.38);
            Vec3 hit=b.contains(from)?from:b.clip(from,stop).orElse(null);
            if(hit!=null){stop=hit;collide=true;}
        }
        if(!collide){setPos(to);return;}
        Vec3 p=stop.subtract(getDeltaMovement().normalize().scale(.12));
        setPos(p);setDeltaMovement(Vec3.ZERO);hurtMarked=true;
        entityData.set(IMPACT,1);
        level().playSound(null,blockPosition(),VarkhunModule.SOUNDS.get("burst").get(),SoundSource.HOSTILE,3.6f,1);
        dev.behemothmoon.creature.DragonFire.crater(level(),p,6.0,caster); // v2.33.0 - a bigger crater
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(16),caster::edible)){
            Vec3 center=e.getBoundingBox().getCenter();
            double d=Math.sqrt(e.getBoundingBox().distanceToSqr(p));
            if(d>16||level().clip(new ClipContext(p,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS)continue;
            if(e.hurt(VarkhunModule.heat(caster,this),(float)((90-5.0*d)*caster.power()))) {
                e.setSecondsOnFire(6);e.knockback(1.47,p.x-e.getX(),p.z-e.getZ());e.hurtMarked=true;
            }
        }
    }
    @Override protected void defineSynchedData(){entityData.define(IMPACT,0);}
    @Override protected void addAdditionalSaveData(CompoundTag n){}
    @Override protected void readAdditionalSaveData(CompoundTag n){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return new ClientboundAddEntityPacket(this);}
}

