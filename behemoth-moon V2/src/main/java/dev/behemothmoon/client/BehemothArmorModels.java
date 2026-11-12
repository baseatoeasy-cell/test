package dev.behemothmoon.client;

import dev.behemothmoon.client.model.BehemothArmorModel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;

/** The two baked 3D armour models (outer: helmet, chestplate, boots; inner: leggings), built on first use. */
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
                }
                return inner;
            }
            if (outer == null) {
                outer = new BehemothArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(BehemothArmorModel.OUTER));
            }
            return outer;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
