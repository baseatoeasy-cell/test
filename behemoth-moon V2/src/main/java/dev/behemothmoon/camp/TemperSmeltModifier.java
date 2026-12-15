package dev.behemothmoon.camp;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * v2.31.0 - a pickaxe (or shovel, hoe) tempered to rank IV smelts the raw ores it mines: each drop in forge:raw_materials,
 * or the ore block itself, comes out as its furnace result, with the furnace's experience. Silk Touch keeps the block.
 */
public class TemperSmeltModifier extends LootModifier {

    public static final Supplier<Codec<TemperSmeltModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, TemperSmeltModifier::new)));
    private static final TagKey<Item> RAW = ItemTags.create(new ResourceLocation("forge", "raw_materials"));
    private static final TagKey<Item> ORES = ItemTags.create(new ResourceLocation("forge", "ores"));

    protected TemperSmeltModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (state == null || tool == null || origin == null || Tempering.rank(tool) < 4 || tool.getEnchantmentLevel(Enchantments.SILK_TOUCH) > 0) {
            return loot;
        }
        String cat = Tempering.cat(tool);
        if (!"pioche".equals(cat) && !"outil".equals(cat)) {
            return loot;
        }
        ServerLevel level = context.getLevel();
        ObjectArrayList<ItemStack> out = new ObjectArrayList<>();
        float xp = 0;
        for (ItemStack drop : loot) {
            if (!drop.is(RAW) && !drop.is(ORES)) {
                out.add(drop);
                continue;
            }
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(drop.copyWithCount(1)), level);
            if (recipe.isEmpty()) {
                out.add(drop);
                continue;
            }
            ItemStack smelted = recipe.get().getResultItem(level.registryAccess()).copy();
            smelted.setCount(Math.min(smelted.getMaxStackSize(), smelted.getCount() * drop.getCount()));
            xp += recipe.get().getExperience() * drop.getCount();
            out.add(smelted);
        }
        int whole = (int) xp;
        if (level.random.nextFloat() < xp - whole) {
            whole++;
        }
        if (whole > 0) {
            ExperienceOrb.award(level, origin, whole);
        }
        return out;
    }

    @Override
    public Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
