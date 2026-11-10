package dev.sentinelles.registry;

import com.google.common.collect.ImmutableSet;
import dev.sentinelles.Sentinelles;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The Sentinel Armorer: a villager profession whose job site is the engineer's workbench. */
public final class ModVillagers {

    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(ForgeRegistries.POI_TYPES, Sentinelles.MOD_ID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, Sentinelles.MOD_ID);

    public static final String ARMORER_ID = "sentinel_armorer";

    public static final RegistryObject<PoiType> WORKBENCH_POI = POI_TYPES.register("engineer_workbench",
            () -> new PoiType(ImmutableSet.copyOf(ModBlocks.ENGINEER_WORKBENCH.get().getStateDefinition().getPossibleStates()),
                    1, 1));

    public static final RegistryObject<VillagerProfession> SENTINEL_ARMORER = PROFESSIONS.register(ARMORER_ID,
            () -> new VillagerProfession(ARMORER_ID,
                    holder -> holder.get() == WORKBENCH_POI.get(),
                    holder -> holder.get() == WORKBENCH_POI.get(),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_TOOLSMITH));

    private ModVillagers() {
    }
}
