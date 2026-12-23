package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.MoonArmorModel;
import dev.behemothmoon.item.MoonMaterials;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;

/**
 * The baked 3D armour models of Behemoon (v2.13.0: two per material, like the Behemoth armour - outer for the helmet,
 * chestplate and boots, inner for the leggings), built on first use.
 */
public final class MoonArmorModels {

    private static final Map<String, MoonArmorModel> MODELS = new HashMap<>();
    private static boolean broken;

    private MoonArmorModels() {
    }

    public static MoonArmorModel forSlot(MoonMaterials.MoonArmor material, EquipmentSlot slot) {
        if (material.id.startsWith("heritage_")) {
            return HeritageArmorModel.forSlot(material.id.substring(9), slot); // v2.37.0
        }
        if (broken) {
            return null;
        }
        boolean inner = slot == EquipmentSlot.LEGS;
        try {
            return MODELS.computeIfAbsent(material.id + (inner ? "/inner" : "/outer"), k -> new MoonArmorModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(MoonArmorModel.layer(material.id, inner))));
        } catch (RuntimeException e) {
            broken = true;
            BehemothMoon.LOGGER.warn("[Behemoon] the 3D armour models could not be built, the flat ones are used: {}", e.toString());
            return null;
        }
    }

    /** Whether the 3D models can be used (on a dedicated server, or if they failed: no). */
    public static boolean available(MoonMaterials.MoonArmor material) {
        try {
            return !broken && net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient() && forSlot(material, EquipmentSlot.CHEST) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
