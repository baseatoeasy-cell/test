package dev.sentinelles;

import com.mojang.logging.LogUtils;
import dev.sentinelles.config.SConfig;
import dev.sentinelles.registry.ModBlocks;
import dev.sentinelles.registry.ModCreativeTabs;
import dev.sentinelles.registry.ModEntities;
import dev.sentinelles.registry.ModItems;
import dev.sentinelles.registry.ModMenus;
import dev.sentinelles.registry.ModVillagers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Sentinelles: automatic defense turrets for multiplayer servers.
 * <p>
 * Every turret is a block with a rotating head. It belongs to the player who placed it; that player and the
 * members of their vanilla team (/team) are its allies. Its menu chooses what it shoots (hostile mobs, passive
 * mobs, players), in which order, and how it reacts to redstone. Balance lives in
 * serverconfig/sentinelles-server.toml (per world, synced to the clients).
 */
@Mod(Sentinelles.MOD_ID)
public final class Sentinelles {

    public static final String MOD_ID = "sentinelles";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Sentinelles() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SConfig.SPEC);

        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModVillagers.POI_TYPES.register(modBus);
        ModVillagers.PROFESSIONS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
