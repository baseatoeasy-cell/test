package dev.behemothmoon.client;

import dev.behemothmoon.client.model.BehemothArmorModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The two baked 3D armour models (outer: helmet, chestplate, boots; inner: leggings), built on first use, each with the
 * vanilla-shaped shell its armour trims are drawn on.
 */
public final class BehemothArmorModels {

    private static BehemothArmorModel outer;
    private static BehemothArmorModel inner;

    private BehemothArmorModels() {
    }

    public static BehemothArmorModel forSlot(EquipmentSlot slot) {
        try {
            if (slot == EquipmentSlot.LEGS) {
                if (inner == null) {
                    inner = new BehemothArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(BehemothArmorModel.INNER));
                    inner.trimShell = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(BehemothArmorModel.INNER_TRIM));
                }
                return inner;
            }
            if (outer == null) {
                outer = new BehemothArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(BehemothArmorModel.OUTER));
                outer.trimShell = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(BehemothArmorModel.OUTER_TRIM));
            }
            return outer;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
