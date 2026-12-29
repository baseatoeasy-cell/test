package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The mod's own creative tab: every item of the mod, the lunar enchanted books and the spawn eggs. */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BehemothMoon.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("behemothmoon", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.behemothmoon"))
            .icon(() -> new ItemStack(ModItems.SEAL_BEHEMOTH_MOON.get()))
            .displayItems((parameters, output) -> {
                ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                BehemoonBlocks.NATURAL.forEach(item -> output.accept(item.get()));
                ValeFarm.ITEMS.getEntries().forEach(item -> output.accept(item.get())); // v2.20.0
                RegolithFarm.ITEMS.getEntries().forEach(item -> output.accept(item.get())); // v2.23.0
                ScarletFarm.ITEMS.getEntries().forEach(item -> output.accept(item.get())); // v2.25.0
                CampFarm.ITEMS.getEntries().forEach(item -> output.accept(item.get())); // v2.29.0
                for (var item : java.util.List.of(fr.behemoon.syrkha.SyrkhaModule.EGG, fr.behemoon.syrkha.SyrkhaModule.MEMBRANE, fr.behemoon.syrkha.SyrkhaModule.CRYSTAL,
                        fr.behemoon.syrkha.SyrkhaModule.STINGER, fr.behemoon.syrkha.SyrkhaModule.MANTLE)) {
                    output.accept(item.get()); // v2.30.0: the Drake de Vesh (Syrkha)
                }
                for (var item : java.util.List.of(fr.behemoon.varkhun.VarkhunModule.EGG, fr.behemoon.varkhun.VarkhunModule.SCALE,
                        fr.behemoon.varkhun.VarkhunModule.FANG, fr.behemoon.varkhun.VarkhunModule.HEART, fr.behemoon.varkhun.VarkhunModule.RELIC)) {
                    output.accept(item.get()); // v2.31.0: Varkhûn, egg only
                }
                dev.behemothmoon.gear.VeshGear.ITEMS.getEntries().forEach(item -> output.accept(item.get())); // v2.31.0: the Vesh gear
                dev.behemothmoon.farm.BiomeRod.ITEMS.getEntries().forEach(item -> output.accept(item.get())); // v2.31.0: the rods
                output.accept(dev.behemothmoon.val.ValCitizens.EGG.get()); // v2.32.0: the Val's people, their posts, the masters' treasures
                dev.behemothmoon.val.ValPostBlocks.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                dev.behemothmoon.val.ValInnBlocks.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                dev.behemothmoon.val.ValTreasures.ALL.forEach(item -> output.accept(item.get()));
                output.accept(dev.behemothmoon.croissant.Escales.OEUF.get()); // v2.36.0: the Crescent's people
                dev.behemothmoon.croissant.EscalePostes.objets().forEach(output::accept);
                dev.behemothmoon.croissant.EscaleObjets.objets().forEach(output::accept);
                output.accept(dev.behemothmoon.thalven.Astrolabe.OBJET.get());
                output.accept(dev.behemothmoon.boussole.Boussole.OBJET.get());
                dev.behemothmoon.vesh.VeshRegistre.OBJETS.getEntries().forEach(item -> output.accept(item.get())); // the moon of Vesh
                MoonSets.TAB.forEach(item -> output.accept(item.get())); // v2.12.0: stones, ores, woods, tools, armours
                for (RegistryObject<Enchantment> enchantment : ModEnchantments.all()) {
                    for (int level = 1; level <= enchantment.get().getMaxLevel(); level++) {
                        output.accept(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment.get(), level)));
                    }
                }
            })
            .build());

    /** v2.35.0 - the 184 building blocks of the Val, the Legion and the Crescent people, apart. */
    public static final RegistryObject<CreativeModeTab> ARCHITECTURE = TABS.register("architecture", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.behemothmoon.architecture"))
            .icon(() -> new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id("val_claveau"))))
            .withTabsBefore(MAIN.getKey())
            .displayItems((parameters, output) -> {
                dev.behemothmoon.val.ArchitectureVal.objets().forEach(item -> output.accept(item.get()));
                dev.behemothmoon.legion.ArchitectureLegion.objets().forEach(item -> output.accept(item.get()));
                dev.behemothmoon.croissant.ArchitectureCroissant.objets().forEach(item -> output.accept(item.get()));
                output.accept(dev.behemothmoon.aelthir.MiroirAelthir.OBJET.get());
                for (var v : java.util.List.of(ModBlocks.VEILLE_KORVATH, ModBlocks.VEILLE_YSMERA, ModBlocks.VEILLE_CHEF, ModBlocks.VEILLE_THALVEN, ModBlocks.VEILLE_KHAR_ZUUL)) {
                    output.accept(v.get());
                }
                output.accept(ModItems.RONDE_LEGION.get());
                output.accept(ModItems.RONDE_VAL.get());
                output.accept(ModItems.STATUE_KHAR_ZUUL.get());
                output.accept(ModItems.STATUE_FENWILLOW.get());
                dev.behemothmoon.val.Meubles.objets().forEach(output::accept);
            })
            .build());

    /** v2.46.0 - what links Behemoon to the other mods, apart (Alexandre, 29/12). */
    public static final RegistryObject<CreativeModeTab> LIENS = TABS.register("autres_mods", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.behemothmoon.autres_mods"))
            .icon(() -> new ItemStack(dev.behemothmoon.fusion.Fusions.objet("alliage_des_arts")))
            .withTabsBefore(MAIN.getKey(), ARCHITECTURE.getKey())
            .displayItems((parameters, output) -> dev.behemothmoon.liens.Vitrine.objets().forEach(output::accept))
            .build());

    private ModCreativeTabs() {
    }
}
