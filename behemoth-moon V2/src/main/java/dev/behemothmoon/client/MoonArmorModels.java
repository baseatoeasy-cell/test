package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.MoonArmorModel;
import dev.behemothmoon.item.MoonMaterials;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.EnumMap;
import java.util.Map;

/** The three baked 3D armour models of Behemoon (v2.12.0), built on first use. */
public final class MoonArmorModels {

    private static final Map<MoonMaterials.MoonArmor, MoonArmorModel> MODELS = new EnumMap<>(MoonMaterials.MoonArmor.class);
    private static boolean broken;

    private MoonArmorModels() {
    }

    public static MoonArmorModel get(MoonMaterials.MoonArmor material) {
        if (broken) {
            return null;
        }
        try {
            return MODELS.computeIfAbsent(material, m -> new MoonArmorModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(MoonArmorModel.layer(m.id))));
        } catch (RuntimeException e) {
            broken = true;
            BehemothMoon.LOGGER.warn("[Behemoon] the 3D armour models could not be built, the flat ones are used: {}", e.toString());
            return null;
        }
    }

    public static MoonArmorModel forSlot(MoonMaterials.MoonArmor material, EquipmentSlot slot) {
        MoonArmorModel model = get(material);
        return model == null ? null : model.forSlot(slot);
    }

    /** Whether the 3D model can be used (on a dedicated server, or if it failed: no). */
    public static boolean available(MoonMaterials.MoonArmor material) {
        try {
            return !broken && net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient() && get(material) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
