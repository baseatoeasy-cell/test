package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.menu.TurretMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Sentinelles.MOD_ID);

    public static final RegistryObject<MenuType<TurretMenu>> TURRET = MENUS.register("turret",
            () -> IForgeMenuType.create((windowId, inventory, data) -> new TurretMenu(windowId, inventory, data.readBlockPos())));

    private ModMenus() {
    }
}
