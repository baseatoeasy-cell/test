package dev.behemothmoon.world;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.config.BMConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/** Multiplies the drops of fully grown crops harvested during a Happy Day. */
public class HappyDayCropModifier extends LootModifier {

    public static final Supplier<Codec<HappyDayCropModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, HappyDayCropModifier::new)));

    protected HappyDayCropModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        // Only mature crops: doubling the seeds of a young crop would allow infinite seed duplication.
        if (state == null || !(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return generatedLoot;
        }
        if (!MoonTracker.isHappyDay(context.getLevel())) {
            return generatedLoot;
        }
        double multiplier = BMConfig.getD(MoonTracker.isGloryDay(context.getLevel()) ? BMConfig.GLOIRE_CROPS : BMConfig.HAPPY_CROP_MULTIPLIER);
        if (multiplier <= 1.0) {
            return generatedLoot;
        }

        ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
        for (ItemStack stack : generatedLoot) {
            int total = (int) Math.round(stack.getCount() * multiplier);
            while (total > 0) {
                int count = Math.min(total, stack.getMaxStackSize());
                ItemStack copy = stack.copy();
                copy.setCount(count);
                result.add(copy);
                total -= count;
            }
        }
        return result;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
