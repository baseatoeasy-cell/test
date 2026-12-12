package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * v2.25.0 - the Terres et Mer ecarlates' goods (Fiches 01-03 of the delivery). Lot 4a: the Tusker's meat (Korvath's
 * siege beast leaves 1 to 3 pieces). Behemoon's foods feed more than the Overworld's and give a short, useful effect
 * (Alexandre): raw 4 (pork 3), roasted 10 (pork 8) with Resistance I for 30 s - the meat of a siege beast.
 */
public final class ScarletFarm {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    private ScarletFarm() {
    }

    /** v2.25.1 - the red vines hanging in the scarlet caves (the Gecko's ground); drawn by Claude after the jade vines. */
    public static final RegistryObject<net.minecraft.world.level.block.Block> LIANE = BLOCKS.register("liane_ecarlate",
            () -> new dev.behemothmoon.block.MoonVineBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED).noCollission().instabreak()
                    .sound(net.minecraft.world.level.block.SoundType.CAVE_VINES).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .lightLevel(st -> st.getValue(dev.behemothmoon.block.MoonVineBlock.TIP) ? 10 : 2)));
    public static final RegistryObject<Item> LIANE_ITEM = ITEMS.register("liane_ecarlate",
            () -> new net.minecraft.world.item.BlockItem(LIANE.get(), new Item.Properties()));

    public static final RegistryObject<Item> TUSKER_CRU = ITEMS.register("viande_de_tusker",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationMod(0.3F).meat().build())));
    public static final RegistryObject<Item> TUSKER_ROTI = ITEMS.register("viande_de_tusker_rotie",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(10).saturationMod(0.8F).meat()
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0), 1.0F).build())));
}
