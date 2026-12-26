package dev.behemothmoon.creature;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.*;
import net.minecraftforge.common.util.FakePlayerFactory;

@Mod.EventBusSubscriber(modid="behemothmoon",bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class Autorite {
    private record Seal(Korvath owner,Vec3 anchor,int expiry){}
    private static final Map<UUID,Seal> seals=new HashMap<>();
    private static final TagKey<Block> BREAKABLE=TagKey.create(Registries.BLOCK,new ResourceLocation("behemothmoon","passage_korvath"));
    private static Seal active(ServerPlayer p){
        Seal a=seals.get(p.getUUID());
        if(a!=null && (p.tickCount>=a.expiry || !p.isAlive() || p.isCreative() || p.isSpectator() ||
            p.level()!=a.owner.level() || !a.owner.isAlive() || a.owner.isRemoved())){
            seals.remove(p.getUUID());return null;
        }
        return a;
    }
    public static void lock(Korvath boss,ServerPlayer p,int duration){
        p.stopRiding();p.stopUsingItem();p.setDeltaMovement(Vec3.ZERO);
        seals.put(p.getUUID(),new Seal(boss,p.position(),p.tickCount+duration+3));
    }
    public static void clear(Korvath boss){seals.entrySet().removeIf(x->x.getValue().owner==boss);}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p))return;
        Seal a=active(p);if(a==null)return;
        p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;p.stopUsingItem();
        Vec3 b=a.anchor;
        if(p.position().distanceToSqr(b)>.0016 && p.level().noCollision(p,p.getBoundingBox().move(b.subtract(p.position()))))
            p.connection.teleport(b.x,b.y,b.z,p.getYRot(),p.getXRot());
    }
    @SubscribeEvent public static void attack(AttackEntityEvent e){
        if(e.getEntity() instanceof ServerPlayer p && active(p)!=null)e.setCanceled(true);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent e){
        if(e.isCancelable() && e.getEntity() instanceof ServerPlayer p && active(p)!=null)e.setCanceled(true);
    }
    @SubscribeEvent public static void mining(BlockEvent.BreakEvent e){
        if(e.getPlayer() instanceof ServerPlayer p && active(p)!=null)e.setCanceled(true);
    }
    @SubscribeEvent public static void disconnect(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)seals.remove(p.getUUID());}
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)seals.remove(p.getUUID());}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)seals.remove(p.getUUID());}
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){seals.clear();}
    public static boolean breach(ServerLevel w,net.minecraft.world.entity.LivingEntity boss,BlockPos pos){
        if(dev.behemothmoon.vesh.LuneVesh.tient(boss))return false; // (in a night of Vesh the Titans and the dragons alone break blocks)
        if(!w.hasChunkAt(pos)||!w.getWorldBorder().isWithinBounds(pos))return false;
        var block=w.getBlockState(pos);
        if(block.isAir() || block.hasBlockEntity() || !block.is(BREAKABLE) || block.getDestroySpeed(w,pos)<0 ||
             !ForgeEventFactory.getMobGriefingEvent(w,boss) || !ForgeEventFactory.onEntityDestroyBlock(boss,pos,block))return false;
        var fake=FakePlayerFactory.getMinecraft(w);
        if(!w.mayInteract(fake,pos)||MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w,pos,block,fake)))return false;
        return w.destroyBlock(pos,false,boss);
    }
}
