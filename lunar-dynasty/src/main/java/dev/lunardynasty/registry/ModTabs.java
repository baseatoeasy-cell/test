package dev.lunardynasty.registry;

import dev.lunardynasty.LunarDynasty;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModTabs {
    private ModTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LunarDynasty.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.lunardynasty"))
            .icon(() -> new ItemStack(ModItems.BEHEMOTH_SAMURAI_HELMET.get()))
            .displayItems((params, output) -> ModItems.displayOrder().forEach(item -> output.accept(item.get())))
            .build());
}
