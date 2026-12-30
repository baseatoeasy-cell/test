package dev.behemothmoon.alliances.mekanism;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.arsenal.Arsenal;
import dev.behemothmoon.world.Behemoon;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.MekanismAPI;
import mekanism.api.MekanismIMC;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.ModuleData;
import mekanism.api.math.FloatingLong;
import mekanism.api.providers.IModuleDataProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * v2.49.0 - the lunar module of the MekaSuit (Mekanism): on the body, neither the dragons' fire, nor the Scarlet Magma, nor lava, nor any flame
 * reaches him any more; and under the open sky of Behemoon the moon's light charges the suit.
 */
public final class ModuleLunaire implements ICustomModule<ModuleLunaire> {

    /** Joules a tick, under Behemoon's sky (2.5 J = 1 FE: 20 000 FE a second). */
    public static final long LUMIERE = 2_500;
    private static final ResourceKey<DamageType> DRAGON = ResourceKey.create(Registries.DAMAGE_TYPE, BehemothMoon.id("dragon_fire"));
    private static final DeferredRegister<ModuleData<?>> MODULES = DeferredRegister.create(MekanismAPI.MODULE_REGISTRY_NAME, BehemothMoon.MOD_ID);
    private static RegistryObject<Item> OBJET;
    private static final RegistryObject<ModuleData<ModuleLunaire>> MODULE = MODULES.register("module_lunaire",
            () -> new ModuleData<>(ModuleData.ModuleDataBuilder.custom(ModuleLunaire::new, () -> OBJET.get()).rarity(Rarity.EPIC)));

    private static final IModuleDataProvider<ModuleLunaire> OFFRE = new IModuleDataProvider<>() {
        @Override
        public ModuleData<ModuleLunaire> getModuleData() {
            return MODULE.get();
        }
    };

    public static void enregistrer(IEventBus bus) {
        OBJET = Alliances.ITEMS.register("module_lunaire", () -> IModuleHelper.INSTANCE.createModuleItem(OFFRE, new Item.Properties()));
        MODULES.register(bus);
        bus.addListener((InterModEnqueueEvent e) -> MekanismIMC.addMekaSuitBodyarmorModules(OFFRE));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, ModuleLunaire::attaque);
    }

    public static boolean brulure(DamageSource s) {
        return s.is(DamageTypeTags.IS_FIRE) || s.is(DRAGON) || s.is(DamageTypes.LAVA) || s.is(DamageTypes.HOT_FLOOR) || s.is(DamageTypes.DRAGON_BREATH);
    }

    public static boolean porte(LivingEntity e) {
        return IModuleHelper.INSTANCE.isEnabled(e.getItemBySlot(EquipmentSlot.CHEST), OFFRE);
    }

    private static void attaque(LivingAttackEvent e) {
        if (brulure(e.getSource()) && porte(e.getEntity())) {
            e.setCanceled(true);
            e.getEntity().clearFire();
            if (e.getEntity() instanceof ServerPlayer p && (e.getSource().is(DRAGON) || e.getSource().is(DamageTypes.HOT_FLOOR))) {
                ModTriggers.award(p, "module_lunaire_porte");
            }
        }
    }

    @Override
    public void tickServer(IModule<ModuleLunaire> m, Player p) {
        if (p.isOnFire()) {
            p.clearFire();
        }
        if (p.level() instanceof ServerLevel w && w.dimension() == Behemoon.LEVEL && w.canSeeSky(p.blockPosition().above())) {
            var c = m.getEnergyContainer();
            if (c != null) {
                c.insert(FloatingLong.create(LUMIERE), Action.EXECUTE, AutomationType.MANUAL);
            }
        }
    }

    /** (Its item, for who asks.) */
    public static Item objet() {
        return Arsenal.objet("module_lunaire");
    }
}
