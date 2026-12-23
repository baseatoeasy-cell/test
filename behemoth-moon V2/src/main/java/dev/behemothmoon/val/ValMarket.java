package dev.behemothmoon.val;

import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.ForgeRegistries;
import static dev.behemothmoon.val.ValBrain.Job;

/** v2.32.0 (ChatGPT's commerce V5) - côté serveur. Le prix de base de l'offre et son second ingrédient restent intacts. */
public final class ValMarket {
    private static final String HIT="BMValHitUntil",KILL="BMValKillUntil";
    public static void install(IEventBus modBus){
        ValTreasures.register(modBus);
        IEventBus bus=MinecraftForge.EVENT_BUS;
        bus.addListener(ValMarket::trades);
        bus.addListener(ValMarket::opening);
        bus.addListener(EventPriority.LOWEST,false,LivingDamageEvent.class,ValMarket::hurt);
        bus.addListener(EventPriority.LOWEST,false,LivingDeathEvent.class,ValMarket::death);
    }
    private static ItemStack stack(ValPrices.Stack s){
        if(s==null)return ItemStack.EMPTY;
        var id=new ResourceLocation(s.id());
        Item item=ForgeRegistries.ITEMS.getValue(id);
        if(item==null||item==Items.AIR)return ItemStack.EMPTY;
        ItemStack a=new ItemStack(item,s.n());
        return s.n()>0&&s.n()<=a.getMaxStackSize()?a:ItemStack.EMPTY;
    }
    private static MerchantOffer make(ValPrices.Deal d){
        ItemStack a=stack(d.a()),b=stack(d.b()),out=stack(d.out());
        if(out.isEmpty())out=stack(d.fallback());
        if(a.isEmpty()||d.b()!=null&&b.isEmpty()||out.isEmpty()||ValPrices.price(a.getCount(),50)>a.getMaxStackSize())
            {com.mojang.logging.LogUtils.getLogger().warn("Behemoth Moon: Val offer {} invalid or stack too small",d.key());return null;}
        // La pénalité est calculée séparément. Évite le cumul avec le multiplicateur de rumeur.
        return new MerchantOffer(a,b,out,d.uses(),d.xp(),0.0F);
    }
    private static void trades(VillagerTradesEvent e){
        for(Job job:Job.values()){
            var reg=ValCitizens.JOBS.get(job);
            if(reg==null||!reg.isPresent()||reg.get()!=e.getType())continue;
            for(var d:ValPrices.forJob(job)){
                e.getTrades().get(d.rank()).add((merchant,random)->make(d));
            }
        }
    }
    private static CompoundTag saved(ServerPlayer p){
        var tag=p.getPersistentData();
        if(!tag.contains(Player.PERSISTED_NBT_TAG,10))tag.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return tag.getCompound(Player.PERSISTED_NBT_TAG);
    }
    private static long time(ServerPlayer player){return player.serverLevel().getServer().overworld().getGameTime();}
    public static int penalty(ServerPlayer p){
        var tag=saved(p);return ValPrices.penalty(time(p),tag.getLong(HIT),tag.getLong(KILL));
    }
    private static void mark(ServerPlayer p,boolean killed){
        if(p.isSpectator())return;
        var tag=saved(p);String key=killed?KILL:HIT;
        tag.putLong(key,Math.max(tag.getLong(key),time(p)+(killed?72000:24000)));
        if(p.containerMenu instanceof MerchantMenu)p.closeContainer();
    }
    private static void hurt(LivingDamageEvent e){
        if(!e.isCanceled()&&e.getAmount()>0&&e.getEntity() instanceof Villager v&&ValFamily.folk(v)!=0
            &&e.getSource().getEntity() instanceof ServerPlayer p)mark(p,false);
    }
    private static void death(LivingDeathEvent e){
        if(!e.isCanceled()&&e.getEntity() instanceof Villager v&&ValFamily.folk(v)!=0
            &&e.getSource().getEntity() instanceof ServerPlayer p)mark(p,true);
    }
    /** Appeler après la préparation native, avant l'envoi des offres. Les ajustements sont
     * effacés par le villageois à l'arrêt du commerce. Aucune taxe sur la sortie. */
    public static void quote(ServerPlayer p,MerchantMenu menu,Villager v){
        int penalty=penalty(p);
        if(ValFamily.folk(v)==0||ValCitizens.job(v)==null&&dev.behemothmoon.croissant.Escales.metier(v)==null)return;
        for(var offer:menu.getOffers()){
            int n=offer.getBaseCostA().getCount();
            // Le tarif sélénien remplace les variations natives, sans cumul à la réouverture.
            offer.setSpecialPriceDiff(ValPrices.price(n,penalty)-n);
        }
    }
    private static void opening(PlayerContainerEvent.Open e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!(e.getContainer() instanceof MerchantMenu m))return;
        for(Villager v:p.serverLevel().getEntitiesOfClass(Villager.class,p.getBoundingBox().inflate(10),
                v->v.getTradingPlayer()==p&&ValFamily.folk(v)!=0)){
            if(v.getOffers()!=m.getOffers())continue;
            quote(p,m,v);dev.behemothmoon.croissant.EscaleServices.ouvrir(p,v);break;
        }
    }
}
