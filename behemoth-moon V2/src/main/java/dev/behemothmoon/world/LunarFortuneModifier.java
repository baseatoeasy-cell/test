package dev.behemothmoon.world;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.config.BMConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Lunar Fortune: during the Happy Day, a block mined by a player drops as if the tool had Fortune III.
 * The block's loot table is rolled again with a copy of the tool enchanted with Fortune III (raw roll: the other loot
 * modifiers are not applied twice). Tools with Silk Touch, or Fortune III or more already, are left alone.
 */
public class LunarFortuneModifier extends LootModifier {

    public static final Supplier<Codec<LunarFortuneModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, LunarFortuneModifier::new)));

    protected LunarFortuneModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        Entity breaker = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (state == null || tool == null || tool.isEmpty() || origin == null || !(breaker instanceof Player)) {
            return generatedLoot;
        }
        ServerLevel level = context.getLevel();
        if (!MoonTracker.isHappyDay(level)) {
            return generatedLoot;
        }
        int fortune = MoonTracker.isGloryDay(level) ? BMConfig.getI(BMConfig.GLOIRE_FORTUNE) : BMConfig.getB(BMConfig.HAPPY_FORTUNE) ? 3 : 0;
        if (tool.getEnchantmentLevel(Enchantments.SILK_TOUCH) > 0 || tool.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE) >= fortune) {
            return generatedLoot;
        }
        ResourceLocation tableId = state.getBlock().getLootTable();
        if (!tableId.equals(context.getQueriedLootTableId())) {
            return generatedLoot; // only the block's own drops
        }
        LootTable table = level.getServer().getLootData().getLootTable(tableId);
        if (table == LootTable.EMPTY) {
            return generatedLoot;
        }
        ItemStack lucky = tool.copy();
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(lucky);
        enchantments.put(Enchantments.BLOCK_FORTUNE, fortune);
        EnchantmentHelper.setEnchantments(enchantments, lucky);

        LootParams.Builder params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.TOOL, lucky)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, breaker)
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, context.getParamOrNull(LootContextParams.BLOCK_ENTITY))
                .withOptionalParameter(LootContextParams.EXPLOSION_RADIUS, context.getParamOrNull(LootContextParams.EXPLOSION_RADIUS))
                .withLuck(context.getLuck());
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
        try {
            table.getRandomItemsRaw(params.create(LootContextParamSets.BLOCK), stack -> {
                // split stacks larger than their maximum, like the vanilla roll does
                int count = stack.getCount();
                while (count > 0) {
                    ItemStack part = stack.copy();
                    part.setCount(Math.min(count, stack.getMaxStackSize()));
                    count -= part.getCount();
                    result.add(part);
                }
            });
        } catch (RuntimeException e) {
            return generatedLoot;
        }
        return result;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
