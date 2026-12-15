package fr.behemoon.varkhun;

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
public final class VarkhunModule {
    public static final String MOD = "behemothmoon";
    static ResourceLocation id(String key) {return new ResourceLocation(MOD, key);}
    static final TagKey<EntityType<?>> EXEMPT = TagKey.create(Registries.ENTITY_TYPE,id("varkhun_exempt"));
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,MOD);
    private static final DeferredRegister<SoundEvent> AUDIO=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,MOD);
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,MOD);
    public static final RegistryObject<EntityType<Varkhun>> DRAGON=TYPES.register("varkhun",()->
        EntityType.Builder.<Varkhun>of(Varkhun::new,MobCategory.CREATURE).sized(8.6f,10f)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(id("varkhun").toString()));
    static final RegistryObject<EntityType<StrikeZone>> PART=TYPES.register("varkhun_zone",()->
        EntityType.Builder.<StrikeZone>of(StrikeZone::new,MobCategory.MISC).sized(4,4).noSave().noSummon()
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(id("varkhun_zone").toString()));
    static final RegistryObject<EntityType<BlackSun>> SUN=TYPES.register("varkhun_sun",()->
        EntityType.Builder.<BlackSun>of(BlackSun::new,MobCategory.MISC).sized(.85f,.85f).noSave().noSummon()
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(id("varkhun_sun").toString()));
    static final Map<String,RegistryObject<SoundEvent>> SOUNDS=new LinkedHashMap<>();
    static {
        for (String name:"roar death wake sleep growl wing step bite sweep quake charge flame launch burst relic".split(" ")) {
            String path="varkhun."+name;
            SOUNDS.put(name,AUDIO.register(path,()->SoundEvent.createVariableRangeEvent(id(path))));
        }
    }
    public static final RegistryObject<Item> SCALE=ITEMS.register("varkhun_scale",()->new Item(new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FANG=ITEMS.register("varkhun_fang",()->new Item(new Item.Properties().fireResistant().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HEART=ITEMS.register("varkhun_heart",()->new Item(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    /** v2.31.0 - egg only, for Alexandre's tests (no nest in the world yet). */
    public static final RegistryObject<Item> EGG=ITEMS.register("varkhun_spawn_egg",()->
        new net.minecraftforge.common.ForgeSpawnEggItem(DRAGON,0x201A23,0xEC0E05,new Item.Properties()));
    public static final RegistryObject<Item> RELIC=ITEMS.register("varkhun_sigil",Sigil::new);

    public static void register(IEventBus modBus) {
        software.bernie.geckolib.GeckoLib.initialize();
        TYPES.register(modBus);
        AUDIO.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(VarkhunModule::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(DRAGON.get(), Varkhun.attributes().build());
    }
    static DamageSource heat(Varkhun owner,Entity direct) {
        var types=owner.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(types.getHolderOrThrow(direct==owner?DamageTypes.IN_FIRE:DamageTypes.FIREBALL),direct,owner);
    }
    public static final class Sigil extends Item {
        Sigil(){super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));}
        @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flags) {
            lines.add(Component.translatable("hint.behemothmoon.varkhun_sigil.fire"));
            lines.add(Component.translatable("hint.behemothmoon.varkhun_sigil.cooldown"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
            ItemStack stack=user.getItemInHand(hand);
            if (!level.isClientSide && !user.getCooldowns().isOnCooldown(this)) {
                user.clearFire();
                user.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,600,0));
                user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,140,0));
                user.getCooldowns().addCooldown(this,1800);
                level.playSound(null,user.blockPosition(),SOUNDS.get("relic").get(),SoundSource.PLAYERS,1f,1f);
            }
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }
}

