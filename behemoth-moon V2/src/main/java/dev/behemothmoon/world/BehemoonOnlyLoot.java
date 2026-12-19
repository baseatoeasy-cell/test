package dev.behemothmoon.world;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * v2.32.0 - Béhémoon's loot and gear are found in Béhémoon only (Alexandre: "les loot et équipements de Béhémoon ne
 * doivent être trouvables que dans Béhémoon"). Any chest-like roll (a chest, a barrel, a minecart, suspicious sand,
 * a gift: an origin, no block broken, no killing blow, no tool) made outside the Béhémoon dimension loses every item
 * of the dimension, whichever mod's loot table put it there. Kept: the Overworld side of Behemoth Moon (the behemoth
 * gear, the almanac, the hourglass, the seals, the altar, the meteorite...) and the lunar enchanted books.
 * Mob drops, block drops and fishing are never touched: an egg-spawned drake still drops its scales anywhere.
 */
public class BehemoonOnlyLoot extends LootModifier {

    public static final Supplier<Codec<BehemoonOnlyLoot>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, BehemoonOnlyLoot::new)));
    /** Terrain of the dimension registered with the Overworld items. */
    private static final Set<String> TERRAIN = Set.of("lunar_stone", "regolith", "scarlet_ash");
    private static Set<Item> overworld;

    public BehemoonOnlyLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    /** v2.33.0 - also the Séléniens' food (any food of the dimension). */
    public static boolean behemoon(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null || !BehemothMoon.MOD_ID.equals(id.getNamespace())) {
            return false;
        }
        if (overworld == null) {
            Set<Item> set = new HashSet<>();
            for (RegistryObject<Item> o : ModItems.ITEMS.getEntries()) {
                if (o.isPresent() && !TERRAIN.contains(o.getId().getPath())) {
                    set.add(o.get());
                }
            }
            overworld = set;
        }
        return !overworld.contains(item);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (Behemoon.is(context.getLevel()) || !context.hasParam(LootContextParams.ORIGIN)
                || context.hasParam(LootContextParams.BLOCK_STATE) || context.hasParam(LootContextParams.DAMAGE_SOURCE)
                || context.hasParam(LootContextParams.TOOL)) {
            return loot;
        }
        loot.removeIf(stack -> !stack.isEmpty() && behemoon(stack.getItem()));
        return loot;
    }

    @Override
    public Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
