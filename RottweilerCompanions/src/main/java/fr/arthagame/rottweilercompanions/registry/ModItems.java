package fr.arthagame.rottweilercompanions.registry;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.item.RottweilerCollarItem;
import fr.arthagame.rottweilercompanions.item.TooltipItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, RottweilerCompanions.MOD_ID);

    public static final RegistryObject<Item> LINEAGE_SEAL = ITEMS.register("lineage_seal",
            () -> new TooltipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), "tooltip.rottweilercompanions.lineage_seal"));
    public static final RegistryObject<Item> DOG_BISCUIT = ITEMS.register("dog_biscuit",
            () -> new TooltipItem(new Item.Properties(), "tooltip.rottweilercompanions.dog_biscuit"));
    public static final RegistryObject<Item> RAGE_BISCUIT = ITEMS.register("rage_biscuit",
            () -> new TooltipItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE), "tooltip.rottweilercompanions.rage_biscuit") {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) { return true; }
            });
    public static final RegistryObject<Item> ROTTWEILER_COLLAR = ITEMS.register("rottweiler_collar",
            () -> new RottweilerCollarItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ROTTWEILER_KENNEL_ITEM = ITEMS.register("rottweiler_kennel",
            () -> new BlockItem(ModBlocks.ROTTWEILER_KENNEL.get(), new Item.Properties()));

    private ModItems() {}
}
