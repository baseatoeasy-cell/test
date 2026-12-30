package dev.behemothmoon.alliances.ae2;

import appeng.api.client.StorageCellModels;
import appeng.api.stacks.AEKeyType;
import appeng.items.storage.BasicStorageCell;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.arsenal.Arsenal;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** v2.49.0 - the heliorite cells of Applied Energistics: 64 M bytes, 256 times its greatest, for things or for fluids. */
public final class Cellules {

    /** In kilobytes, as the network counts them. */
    public static final int KILO = 65_536;

    private Cellules() {
    }

    public static void enregistrer(IEventBus bus) {
        Alliances.ITEMS.register("composant_heliorite", () -> new Alliances.Chose("composant_heliorite", 64, Rarity.RARE, ChatFormatting.GOLD));
        Alliances.ITEMS.register("cellule_heliorite", () -> new Cellule("cellule_heliorite", "item_cell_housing", 63, AEKeyType.items()));
        Alliances.ITEMS.register("cellule_heliorite_fluide", () -> new Cellule("cellule_heliorite_fluide", "fluid_cell_housing", 18, AEKeyType.fluids()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(Modeles::poser));
        }
    }

    private static ItemLike ae(String id) {
        return () -> ForgeRegistries.ITEMS.getValue(new ResourceLocation("ae2", id));
    }

    static final class Cellule extends BasicStorageCell {
        private final String cle;

        Cellule(String cle, String coque, int types, AEKeyType t) {
            super(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), () -> Arsenal.objet("composant_heliorite"), ae(coque), 5.0, KILO, 65_536, types, t);
            this.cle = cle;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            Alliances.lignes(cle, t, ChatFormatting.GOLD);
            super.appendHoverText(s, l, t, f);
        }
    }

    private static final class Modeles {
        static void poser() {
            StorageCellModels.registerModel(Arsenal.objet("cellule_heliorite"), new ResourceLocation("ae2", "block/drive/cells/256k_item_cell"));
            StorageCellModels.registerModel(Arsenal.objet("cellule_heliorite_fluide"), new ResourceLocation("ae2", "block/drive/cells/256k_fluid_cell"));
        }
    }
}
