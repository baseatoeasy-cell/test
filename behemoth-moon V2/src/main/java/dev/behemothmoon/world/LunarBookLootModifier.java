package dev.behemothmoon.world;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.config.BMConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/** Sometimes slips a Behemoth enchanted book into the loot chests listed in the config (arsenal.lunar_book_chests). */
public class LunarBookLootModifier extends LootModifier {

    public static final Supplier<Codec<LunarBookLootModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, LunarBookLootModifier::new)));

    protected LunarBookLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!BMConfig.getB(BMConfig.ENCHANTS_IN_LOOT)) {
            return generatedLoot;
        }
        ResourceLocation table = context.getQueriedLootTableId();
        Double chance = BMConfig.lunarBookChests().get(table);
        if (chance != null && context.getRandom().nextDouble() < chance) {
            generatedLoot.add(ArsenalEvents.randomLunarBook(context.getRandom(), false));
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
