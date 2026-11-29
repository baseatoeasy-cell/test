package dev.behemothmoon.item;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** The item of a chest of Behemoon's woods (v2.15.0): drawn as the chest itself, as the game's chests are. */
public class MoonChestItem extends BlockItem {

    public MoonChestItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return dev.behemothmoon.client.MoonChestRenderer.ItemRenderer.get();
            }
        });
    }
}
