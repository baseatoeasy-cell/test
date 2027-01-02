package dev.behemoon.ironworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import dev.behemoon.ironworks.chest.TierChestBlock;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.p3pp3rf1y.sophisticatedcore.renderdata.DisplaySide;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderInfo;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.DisplayItemRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.LockRenderer;

/**
 * Draws the chests of Sophisticated Storage as it does, and ours in their metal (textures/entity/chest/&lt;tier&gt;[_left|_right].png).
 * The game's chest has its lid and its body overlap by one pixel, which flickers as soon as the two do not have the very same colours
 * there: here the body stops where the lid begins.
 */
public class TierChestRenderer extends ChestRenderer {

    private static final Map<ChestType, ModelLayerLocation> LAYERS = new EnumMap<>(ChestType.class);
    private static final Map<Tier, Map<ChestType, Material>> MATERIALS = new EnumMap<>(Tier.class);

    static {
        for (ChestType type : ChestType.values()) {
            LAYERS.put(type, new ModelLayerLocation(Ironworks.id("chest"), type.getSerializedName()));
        }
        for (Tier tier : Tier.values()) {
            Map<ChestType, Material> sheets = new EnumMap<>(ChestType.class);
            for (ChestType type : ChestType.values()) {
                sheets.put(type, new Material(Sheets.CHEST_SHEET, Ironworks.id("entity/chest/" + tier.id + (type == ChestType.SINGLE ? "" : "_" + type.getSerializedName()))));
            }
            MATERIALS.put(tier, sheets);
        }
    }

    private final Map<ChestType, ModelPart> models = new EnumMap<>(ChestType.class);
    private final DisplayItemRenderer items = new DisplayItemRenderer(0.5D * (14.01D / 16.0D), new Vec3(-1 / 16.0D, 0.0D, -0.0075D));

    public TierChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        LAYERS.forEach((type, layer) -> models.put(type, context.bakeLayer(layer)));
    }

    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LAYERS.forEach((type, layer) -> event.registerLayerDefinition(layer, () -> body(type)));
    }

    /** As the game's chest, seen from the back: the right half goes from 1 to 16, the left one from 0 to 15. */
    private static LayerDefinition body(ChestType type) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float x = type == ChestType.LEFT ? 0.0F : 1.0F;
        float width = type == ChestType.SINGLE ? 14.0F : 15.0F;
        root.addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 19).addBox(x, 0.0F, 1.0F, width, 9.0F, 14.0F), PartPose.ZERO);
        root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 0).addBox(x, 0.0F, 0.0F, width, 5.0F, 14.0F), PartPose.offset(0.0F, 9.0F, 1.0F));
        float lock = type == ChestType.SINGLE ? 7.0F : type == ChestType.RIGHT ? 15.0F : 0.0F;
        root.addOrReplaceChild("lock", CubeListBuilder.create().texOffs(0, 0).addBox(lock, -2.0F, 14.0F, type == ChestType.SINGLE ? 2.0F : 1.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 9.0F, 1.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(ChestBlockEntity chest, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean closed) {
        BlockState state = chest.getBlockState();
        if (!(state.getBlock() instanceof TierChestBlock block)) {
            super.render(chest, partialTick, pose, buffers, light, overlay, closed);
            return;
        }
        ChestType type = state.getValue(TierChestBlock.TYPE);
        ModelPart model = models.get(type);
        float open = closed ? 0.0F : 1.0F - chest.getOpenNess(partialTick);
        open = closed ? 0.0F : 1.0F - open * open * open;
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(TierChestBlock.FACING).toYRot()));
        pose.translate(-0.5D, -0.5D, -0.5D);

        RenderInfo.DisplayItem shown = chest.getMainStorageWrapper().getRenderInfo().getItemDisplayRenderInfo().getDisplayItem().orElse(null);
        VertexConsumer buffer = MATERIALS.get(block.tier()).get(type).buffer(buffers, RenderType::entityCutout);
        ModelPart lid = model.getChild("lid");
        ModelPart lock = model.getChild("lock");
        lid.xRot = -(open * (float) Math.PI / 2.0F);
        lock.xRot = lid.xRot;
        lid.render(pose, buffer, light, overlay);
        if (shown == null || shown.getDisplaySide() != DisplaySide.FRONT) {
            lock.render(pose, buffer, light, overlay);
        }
        model.getChild("bottom").render(pose, buffer, light, overlay);

        if (chest.isMainChest()) {
            pose.translate(0.5D, 0.5D, 0.5D);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            extras(chest, type, shown, open, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    /** What the tools and the settings of Sophisticated Storage show on a chest: its upgrades, its lock, the item on it. */
    private void extras(ChestBlockEntity chest, ChestType type, RenderInfo.DisplayItem shown, float open, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(-0.5D, -0.5D, -(0.5D - 1 / 16.0D));
        if (chest.shouldShowUpgrades() || holdsItemThatShowsUpgrades()) {
            pose.pushPose();
            if (type == ChestType.LEFT) {
                pose.translate(1.0D, 0.0D, 0.0D);
            }
            if (chest.showUpgradesOnTop) {
                withLid(pose, open);
                pose.translate(0.5D, 0.5D, 0.5D - 1 / 16.0D);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.translate(-0.5D, -(0.5D - 1 / 16.0D), -(0.5D - 2 / 16.0D));
            }
            items.renderUpgradeItems(chest, pose, buffers, light, overlay, holdsItemThatShowsUpgrades(), shouldShowDisabledUpgradesDisplay(chest));
            pose.popPose();
        }
        pose.pushPose();
        withLid(pose, open);
        pose.translate(type == ChestType.LEFT ? 0.5D : type == ChestType.RIGHT ? -0.5D : 0.0D, 0.0D, 0.0D);
        LockRenderer.renderLock(chest, pose, buffers, light, overlay, 13.0F / 16.0F, this::holdsToolInToggleLockOrLockDisplay);
        pose.popPose();
        pose.popPose();
        if (shown != null) {
            DisplaySide side = shown.getDisplaySide();
            if (side == DisplaySide.FRONT) {
                pose.translate(type == ChestType.RIGHT ? -0.5D : type == ChestType.LEFT ? 0.5D : 0.0D, 0.0D, 0.0D);
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(side == DisplaySide.LEFT ? -90.0F : 90.0F));
                if (type == (side == DisplaySide.LEFT ? ChestType.LEFT : ChestType.RIGHT)) {
                    pose.translate(0.0D, 0.0D, -1.0D);
                }
            }
            pose.translate(-0.5D, -0.5D, -(0.5D - 1 / 16.0D));
            items.renderDisplayItem(pose, buffers, light, overlay, shown);
        }
    }

    private static void withLid(PoseStack pose, float open) {
        if (open > 0.0F) {
            pose.translate(0.0D, 9 / 16.0D, 14 / 16.0D);
            pose.mulPose(Axis.XP.rotationDegrees(open * 90.0F));
            pose.translate(0.0D, -9 / 16.0D, -14 / 16.0D);
        }
    }
}
