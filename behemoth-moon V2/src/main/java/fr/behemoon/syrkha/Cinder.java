package fr.behemoon.syrkha;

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
public final class Cinder extends Entity {
    private static final EntityDataAccessor<Integer> IMPACT=SynchedEntityData.defineId(Cinder.class,EntityDataSerializers.INT);
    private Syrkha caster;
    Cinder(EntityType<? extends Cinder> type,Level level){super(type,level);noPhysics=true;}
    void launch(Syrkha owner,Vec3 pos,Vec3 velocity){
        caster=owner;setPos(pos);setDeltaMovement(velocity);
    }
    @Override public void recreateFromPacket(ClientboundAddEntityPacket packet){
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(),packet.getYa(),packet.getZa());
    }
    int impact(){return entityData.get(IMPACT);}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(10);}
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            if(impact()==0)setPos(position().add(getDeltaMovement()));
            return;
        }
        if(impact()!=0){
            if(impact()>12)discard();else entityData.set(IMPACT,impact()+1);
            return;
        }
        Vec3 from=position(),to=from.add(getDeltaMovement());
        if(caster==null||caster.isRemoved()||tickCount>39||!level().hasChunkAt(BlockPos.containing(to))){discard();return;}
        BlockHitResult block=level().clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
        Vec3 stop=block.getLocation();
        boolean collide=block.getType()!=HitResult.Type.MISS;
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,new AABB(from,stop).inflate(.77),caster::edible)) {
            AABB b=e.getBoundingBox().inflate(.71);
            Vec3 hit=b.contains(from)?from:b.clip(from,stop).orElse(null);
            if(hit!=null){stop=hit;collide=true;}
        }
        if(!collide){setPos(to);return;}
        Vec3 p=stop.subtract(getDeltaMovement().normalize().scale(.12));
        setPos(p);setDeltaMovement(Vec3.ZERO);hurtMarked=true;
        entityData.set(IMPACT,1);
        level().playSound(null,blockPosition(),SyrkhaModule.SOUNDS.get("burst").get(),SoundSource.HOSTILE,2.1f,1.16f);
        if(!caster.ash())dev.behemothmoon.creature.DragonFire.crater(level(),p,3.2,caster); // v2.33.0 - bigger
        for(LivingEntity e:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(5.5),caster::edible)){
            Vec3 center=e.getBoundingBox().getCenter();
            double d=Math.sqrt(e.getBoundingBox().distanceToSqr(p));
            if(d>5.5||level().clip(new ClipContext(p,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS)continue;
            if(e.hurt(SyrkhaModule.heat(caster,this),(float)((30-3.0*d)*caster.power()))) {
                e.setSecondsOnFire(3);e.knockback(.61,p.x-e.getX(),p.z-e.getZ());e.hurtMarked=true;
            }
        }
    }
    @Override protected void defineSynchedData(){entityData.define(IMPACT,0);}
    @Override protected void addAdditionalSaveData(CompoundTag n){}
    @Override protected void readAdditionalSaveData(CompoundTag n){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return new ClientboundAddEntityPacket(this);}
}

