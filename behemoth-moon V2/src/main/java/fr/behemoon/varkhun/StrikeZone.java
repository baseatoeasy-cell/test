package fr.behemoon.varkhun;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;

/** Short-lived, unsaved hit volumes. Only the parent owns health, loot and XP. */
public final class StrikeZone extends Entity {
    private Varkhun owner;
    private int slot;
    StrikeZone(EntityType<? extends StrikeZone> type,Level level){super(type,level);noPhysics=true;}
    void attach(Varkhun v,int i){owner=v;slot=i;}
    @Override public boolean isPickable(){return !isRemoved();}
    @Override public boolean hurt(DamageSource source,float dmg){
        if(level().isClientSide)return true;
        if(owner==null||!owner.isAlive()||source.getEntity()==null||source.getEntity()==owner)return false;
        return owner.hurt(source,dmg*(slot==0?1.3f:slot>=3?.68f:1f));
    }
    @Override public void tick(){
        super.tick();
        if(!level().isClientSide&&(owner==null||!owner.isAlive()||distanceToSqr(owner)>48*48))discard();
    }
    @Override protected void defineSynchedData(){}
    @Override protected void addAdditionalSaveData(CompoundTag n){}
    @Override protected void readAdditionalSaveData(CompoundTag n){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return new ClientboundAddEntityPacket(this);}
}

