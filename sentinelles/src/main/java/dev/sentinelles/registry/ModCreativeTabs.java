package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.turret.TurretType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Sentinelles.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("sentinelles", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.sentinelles"))
            .icon(() -> new ItemStack(ModItems.TURRETS.get(TurretType.GATLING).get()))
            .displayItems((parameters, output) -> ModItems.ITEMS.getEntries().forEach(item -> {
                if (net.minecraftforge.fml.ModList.get().isLoaded("behemothmoon") || !behemoon(item.get())) {
                    output.accept(item.get());
                }
            }))
            .build());

    private static boolean behemoon(net.minecraft.world.item.Item item) {
        return item == ModItems.BALLISTA_BOLT.get()
                || item instanceof dev.sentinelles.item.TurretBlockItem turret && turret.type().fromBehemoon();
    }

    private ModCreativeTabs() {
    }
}
