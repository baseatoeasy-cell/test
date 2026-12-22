package dev.behemothmoon.ysmera;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;

/**
 * Cible serveur facultative. Le support invisible est répliqué comme un porte-armure.
 * Il suit le regard du prisonnier pour qu'un coup d'épée reste possible à la première personne.
 * Un rendu custom peut remplacer ce support sans toucher aux PV des maillons.
 */
final class ChainTarget extends ArmorStand {
    private final ServerPlayer captive;
    private final YsmeraForge arena;
    ChainTarget(ServerPlayer p,YsmeraForge arena){
        super(p.level(),p.getX(),p.getY(),p.getZ());
        this.captive=p;this.arena=arena;
        setInvisible(true);setNoGravity(true);setSilent(true);
        noPhysics=true;
        addTag("behemothmoon.ysmera_link");
        follow();
    }
    void follow(){
        Vec3 center=captive.getEyePosition().add(captive.getLookAngle().scale(.89));
        setPos(center.x,center.y-getBbHeight()*.5,center.z);
        setDeltaMovement(Vec3.ZERO);
    }
    @Override public boolean isPickable(){return true;}
    @Override public boolean shouldBeSaved(){return false;}
    @Override public boolean skipAttackInteraction(Entity entity){return entity!=captive;}
    @Override public InteractionResult interactAt(Player p,Vec3 at,InteractionHand hand){
        return InteractionResult.PASS;
    }
    @Override public boolean hurt(DamageSource source,float amount){
        // v2.35.0 - any blow of the captive's own hand counts (the pack's weapons are not all SwordItem)
        if(captive==null||source.getEntity()!=captive || source.getDirectEntity()!=captive || isRemoved())return false;
        return arena.hitOwnChain(captive,captive.getUUID(),amount);
    }
}
