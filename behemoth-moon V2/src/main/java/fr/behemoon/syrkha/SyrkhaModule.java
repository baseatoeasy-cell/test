package fr.behemoon.syrkha;

import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Call register(modEventBus) once from the existing Behemoth Moon constructor. */
public final class SyrkhaModule {
    public static final String MOD = "behemothmoon";
    static ResourceLocation id(String key) {return new ResourceLocation(MOD, key);}
    static final TagKey<EntityType<?>> EXEMPT = TagKey.create(Registries.ENTITY_TYPE,id("syrkha_exempt"));
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,MOD);
    private static final DeferredRegister<SoundEvent> AUDIO=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,MOD);
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,MOD);
    public static final RegistryObject<EntityType<Syrkha>> DRAGON=TYPES.register("drake_de_vesh",()->
        EntityType.Builder.<Syrkha>of(Syrkha::new,MobCategory.CREATURE).sized(3.2f,3.8f)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(id("drake_de_vesh").toString()));
    static final RegistryObject<EntityType<StrikeZone>> PART=TYPES.register("syrkha_zone",()->
        EntityType.Builder.<StrikeZone>of(StrikeZone::new,MobCategory.MISC).sized(1.61f,1.61f).noSave().noSummon()
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(id("syrkha_zone").toString()));
    static final RegistryObject<EntityType<Cinder>> CINDER=TYPES.register("syrkha_cinder",()->
        EntityType.Builder.<Cinder>of(Cinder::new,MobCategory.MISC).sized(.62f,.62f).noSave().noSummon()
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(id("syrkha_cinder").toString()));
    public static final Map<String,RegistryObject<SoundEvent>> SOUNDS=new LinkedHashMap<>();
    static {
        for (String name:"cry growl death wake sleep listen wing step bite sting gust swoop land inhale fire launch burst mantle".split(" ")) {
            String path="syrkha."+name;
            SOUNDS.put(name,AUDIO.register(path,()->SoundEvent.createVariableRangeEvent(id(path))));
        }
    }
    public static final RegistryObject<Item> MEMBRANE=ITEMS.register("syrkha_membrane",()->new Item(new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CRYSTAL=ITEMS.register("syrkha_crystal",()->new Item(new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STINGER=ITEMS.register("syrkha_stinger",()->new Item(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> MANTLE=ITEMS.register("syrkha_mantle",Mantle::new);
    /** Behemoth Moon: she is the Drake de Vesh (Alexandre, 15/12), and keeps its spawn egg. */
    public static final RegistryObject<Item> EGG=ITEMS.register("drake_de_vesh_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(DRAGON,0x5A1A16,0xFF6A20,new Item.Properties()));

    public static void register(IEventBus modBus) {
        software.bernie.geckolib.GeckoLib.initialize();
        TYPES.register(modBus);
        AUDIO.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(SyrkhaModule::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(DRAGON.get(), Syrkha.attributes().build());
    }
    static DamageSource heat(Syrkha owner,Entity direct) {
        var types=owner.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(types.getHolderOrThrow(direct==owner?DamageTypes.IN_FIRE:DamageTypes.FIREBALL),direct,owner);
    }
    public static final class Mantle extends Item {
        Mantle(){super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));}
        @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flags) {
            lines.add(Component.translatable("hint.behemothmoon.syrkha_mantle.flight"));
            lines.add(Component.translatable("hint.behemothmoon.syrkha_mantle.cooldown"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
            ItemStack stack=user.getItemInHand(hand);
            if (!level.isClientSide && !user.getCooldowns().isOnCooldown(this)) {
                if(user.isPassenger() || user.isFallFlying())return InteractionResultHolder.fail(stack);
                var dir=user.getLookAngle();
                var impulse=new net.minecraft.world.phys.Vec3(dir.x,0,dir.z).normalize().scale(1.23);
                user.setDeltaMovement(impulse.x,.67,impulse.z);
                user.hurtMarked=true;
                user.fallDistance=0;
                user.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,120,0));
                user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,100,0));
                user.getCooldowns().addCooldown(this,600);
                level.playSound(null,user.blockPosition(),SOUNDS.get("mantle").get(),SoundSource.PLAYERS,1f,1f);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }
}

