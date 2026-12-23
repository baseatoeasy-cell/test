package dev.behemothmoon.creature;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** v2.36.0 - a Titan of Korvath's fight: it takes no more orders, it fights like any Titan of the Legion. */
public final class KorvathTitan extends BehemoonCreature {
    private UUID captain;
    public KorvathTitan(EntityType<? extends BehemoonCreature> type, Level level){super(type,level);}
    public void bind(Korvath boss){captain=boss.getUUID();setVariant(1);}
    public boolean under(Korvath boss){return isAlive()&&boss.getUUID().equals(captain);}
    @Override public CreatureSpecies species(){return variant()==1?CreatureSpecies.get("titan_hommage"):super.species();}
    @Override public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);
        if(captain!=null)t.putUUID("KvCaptain",captain);
    }
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);
        setNoAi(false);
        if(t.hasUUID("KvCaptain")){captain=t.getUUID("KvCaptain");setVariant(1);}
    }
}
