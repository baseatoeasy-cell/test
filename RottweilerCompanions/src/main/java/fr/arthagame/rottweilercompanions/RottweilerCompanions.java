package fr.arthagame.rottweilercompanions;

import fr.arthagame.rottweilercompanions.registry.ModBlocks;
import fr.arthagame.rottweilercompanions.registry.ModEntities;
import fr.arthagame.rottweilercompanions.registry.ModItems;
import fr.arthagame.rottweilercompanions.registry.ModMenus;
import fr.arthagame.rottweilercompanions.registry.ModSounds;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RottweilerCompanions.MOD_ID)
public class RottweilerCompanions {
    public static final String MOD_ID = "rottweilercompanions";

    public RottweilerCompanions() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModMenus.MENUS.register(modBus);
        modBus.addListener(this::registerAttributes);
        modBus.addListener(this::addCreativeItems);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.ROTTWEILER.get(), fr.arthagame.rottweilercompanions.entity.RottweilerEntity.createAttributes().build());
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.ROTTWEILER_KENNEL_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.LINEAGE_SEAL);
            event.accept(ModItems.DOG_BISCUIT);
            event.accept(ModItems.RAGE_BISCUIT);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.ARMOR_IRON);
            event.accept(ModItems.ARMOR_DIAMOND);
            event.accept(ModItems.ARMOR_NETHERITE);
        }
    }
}
