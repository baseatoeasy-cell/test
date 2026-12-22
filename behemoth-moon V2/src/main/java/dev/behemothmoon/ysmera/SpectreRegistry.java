package dev.behemothmoon.ysmera;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Appeler install une seule fois depuis le constructeur du mod avec le bus MOD. */
public final class SpectreRegistry {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"behemothmoon");
    public static final RegistryObject<EntityType<SpectreInfernal>> TYPE=TYPES.register("spectre_infernal",SpectreInfernal::type);
    private SpectreRegistry(){}
    public static void install(IEventBus modBus){
        TYPES.register(modBus);
        modBus.addListener(SpectreRegistry::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent event){
        event.put(TYPE.get(),SpectreInfernal.attributes().build());
    }
}
