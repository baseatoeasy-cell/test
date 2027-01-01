package dev.behemoon.ironworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import dev.behemoon.ironworks.chest.ChestEntity;
import dev.behemoon.ironworks.chest.TierChestBlock;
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

/** The game's own chest, with the textures of each tier (textures/entity/chest/&lt;tier&gt;.png). */
public class TierChestRenderer extends ChestRenderer<ChestEntity> {

    private static final Material[] MATERIALS = new Material[Tier.values().length];

    static {
        for (Tier tier : Tier.values()) {
            MATERIALS[tier.ordinal()] = new Material(Sheets.CHEST_SHEET, Ironworks.id("entity/chest/" + tier.id));
        }
    }

    public TierChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Material getMaterial(ChestEntity chest, ChestType type) {
        return MATERIALS[chest.tier.ordinal()];
    }

    /** Draws the chests in the hand, in the inventory, in item frames. */
    public static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {

        private static ItemRenderer instance;
        private final ChestEntity[] chests = new ChestEntity[Tier.values().length];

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
            if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof TierChestBlock block)) {
                return;
            }
            int tier = block.tier().ordinal();
            if (chests[tier] == null) {
                chests[tier] = new ChestEntity(BlockPos.ZERO, block.defaultBlockState());
            }
            Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(chests[tier], pose, buffers, light, overlay);
        }
    }
}
