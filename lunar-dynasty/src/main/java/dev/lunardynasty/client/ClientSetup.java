package dev.lunardynasty.client;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.item.SamuraiTheme;
import dev.lunardynasty.item.WeaponKind;
import dev.lunardynasty.registry.ModItems;
import mod.azure.azurelib.render.armor.AzArmorRendererRegistry;
import mod.azure.azurelib.render.item.AzItemRendererRegistry;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = LunarDynasty.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        for (SamuraiTheme theme : SamuraiTheme.values()) {
            Item[] set = ModItems.armorSet(theme).stream().map(RegistryObject::get).toArray(Item[]::new);
            AzArmorRendererRegistry.register(() -> new SamuraiArmorRenderer(theme), set[0], set[1], set[2], set[3]);
            for (WeaponKind kind : WeaponKind.values()) {
                String name = theme.id() + "_" + kind.id();
                AzItemRendererRegistry.register(() -> new SamuraiWeaponRenderer(name), ModItems.WEAPONS.get(theme).get(kind).get());
            }
        }
    }
}
