package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.MoonChestBlock;
import dev.behemothmoon.registry.MoonSets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The chests of Behemoon's woods (v2.15.0): the game's chest renderer, with each wood's textures. */
public class MoonChestRenderer extends ChestRenderer<MoonChestBlock.Entity> {

    private static final Material[][] MATERIALS = new Material[MoonSets.WOODS.length][3];

    static {
        for (int i = 0; i < MoonSets.WOODS.length; i++) {
            String wood = MoonSets.WOODS[i].name;
            MATERIALS[i][0] = new Material(Sheets.CHEST_SHEET, BehemothMoon.id("entity/chest/" + wood));
            MATERIALS[i][1] = new Material(Sheets.CHEST_SHEET, BehemothMoon.id("entity/chest/" + wood + "_left"));
            MATERIALS[i][2] = new Material(Sheets.CHEST_SHEET, BehemothMoon.id("entity/chest/" + wood + "_right"));
        }
    }

    public MoonChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Material getMaterial(MoonChestBlock.Entity chest, ChestType type) {
        int wood = chest.getBlockState().getBlock() instanceof MoonChestBlock block ? block.wood : 0;
        return MATERIALS[wood][type == ChestType.LEFT ? 1 : type == ChestType.RIGHT ? 2 : 0];
    }

    /** Draws the chest items (in the hand, the inventory, item frames). */
    public static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {

        private static ItemRenderer instance;
        private final MoonChestBlock.Entity[] chests = new MoonChestBlock.Entity[MoonSets.WOODS.length];

        private ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        public static ItemRenderer get() {
            if (instance == null) {
                instance = new ItemRenderer();
            }
            return instance;
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof MoonChestBlock block)) {
                return;
            }
            if (chests[block.wood] == null) {
                chests[block.wood] = new MoonChestBlock.Entity(BlockPos.ZERO, block.defaultBlockState());
            }
            Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(chests[block.wood], pose, buffers, light, overlay);
        }
    }
}
