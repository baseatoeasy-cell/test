package fr.arthagame.rottweilercompanions.registry;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RottweilerCompanions.MOD_ID);
    public static final RegistryObject<EntityType<RottweilerEntity>> ROTTWEILER = ENTITY_TYPES.register("rottweiler",
            () -> EntityType.Builder.of(RottweilerEntity::new, MobCategory.CREATURE)
                    .sized(0.95F, 1.15F).clientTrackingRange(10).build("rottweiler"));
    private ModEntities() {}
}
