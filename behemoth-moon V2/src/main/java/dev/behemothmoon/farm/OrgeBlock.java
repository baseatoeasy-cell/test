package dev.behemothmoon.farm;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

import java.util.function.Supplier;

/**
 * v2.20.0 - Orge d'Ilun (sheet 02): a crop of eight ages on tilled earth, growing with the random ticks like wheat
 * (faster on hydrated, lit ground). Its seeds plant it; the loot table gives 1-2 sheaves and 1-2 seeds when ripe, one
 * seed before.
 */
public class OrgeBlock extends CropBlock {

    private final Supplier<Item> seed;

    public OrgeBlock(Properties properties, Supplier<Item> seed) {
        super(properties);
        this.seed = seed;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seed.get();
    }
}
