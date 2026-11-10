package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.entity.MortarShell;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Sentinelles.MOD_ID);

    public static final RegistryObject<EntityType<MortarShell>> MORTAR_SHELL = ENTITIES.register("mortar_shell",
            () -> EntityType.Builder.<MortarShell>of(MortarShell::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(Sentinelles.MOD_ID + ":mortar_shell"));

    private ModEntities() {
    }
}
