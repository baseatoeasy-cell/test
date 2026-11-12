package dev.lunardynasty;

import com.mojang.logging.LogUtils;
import dev.lunardynasty.network.ModNetwork;
import dev.lunardynasty.registry.ModItems;
import dev.lunardynasty.registry.ModTabs;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Lunar Dynasty: samurai armor and weapons in Enderite and in Behemoth stone, upgraded from Samurai Dynasty's
 * Netherite samurai gear. Depends on Samurai Dynasty (+ AzureLib), Enderite CJ Edition and Behemoth Moon.
 * Nothing is added to the other mods: their items are only referenced by id (recipes, repair) or looked up at runtime.
 */
@Mod(LunarDynasty.MOD_ID)
public class LunarDynasty {
    public static final String MOD_ID = "lunardynasty";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LunarDynasty() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModTabs.TABS.register(modBus);
        modBus.addListener(this::commonSetup);
        if (FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("epicfight")) {
            // Glow of the armor on players animated by Epic Fight (the class is only loaded when Epic Fight is there).
            dev.lunardynasty.client.compat.EpicFightGlow.register(modBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
