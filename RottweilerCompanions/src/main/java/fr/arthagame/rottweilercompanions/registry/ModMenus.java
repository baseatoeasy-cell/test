package fr.arthagame.rottweilercompanions.registry;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.menu.RottweilerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, RottweilerCompanions.MOD_ID);

    public static final RegistryObject<MenuType<RottweilerMenu>> ROTTWEILER = MENUS.register("rottweiler",
            () -> IForgeMenuType.<RottweilerMenu>create((id, inventory, buf) -> new RottweilerMenu(id, inventory, buf)));

    private ModMenus() {}
}
