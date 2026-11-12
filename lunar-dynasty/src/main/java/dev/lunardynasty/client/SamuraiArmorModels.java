package dev.lunardynasty.client;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.item.SamuraiTheme;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * The samurai armor as classic Minecraft armor models (one HumanoidModel per set and slot), built from
 * {@link ArmorMeshes}. Being plain HumanoidModels, they are drawn by vanilla's armor layer and turned into meshes by
 * Epic Fight, like any custom armor.
 */
public final class SamuraiArmorModels {
    private static final Map<String, HumanoidModel<LivingEntity>> CACHE = new HashMap<>();

    private SamuraiArmorModels() {
    }

    public static String slotName(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "head";
            case CHEST -> "chest";
            case LEGS -> "legs";
            case FEET -> "feet";
            default -> "none";
        };
    }

    public static HumanoidModel<LivingEntity> get(SamuraiTheme theme, EquipmentSlot slot) {
        return CACHE.computeIfAbsent(theme.id() + "/" + slotName(slot), key -> build(theme, slotName(slot)));
    }

    public static String texture(SamuraiTheme theme) {
        return LunarDynasty.MOD_ID + ":textures/armor/" + theme.id() + "_samurai_armor.png";
    }

    public static ResourceLocation glowTexture(SamuraiTheme theme) {
        return LunarDynasty.id("textures/armor/" + theme.id() + "_samurai_armor_glowmask.png");
    }

    private static HumanoidModel<LivingEntity> build(SamuraiTheme theme, String slot) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", cubes(theme, slot, "head"), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", cubes(theme, slot, "body"), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", cubes(theme, slot, "right_arm"), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", cubes(theme, slot, "left_arm"), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", cubes(theme, slot, "right_leg"), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", cubes(theme, slot, "left_leg"), PartPose.offset(1.9F, 12.0F, 0.0F));
        LayerDefinition layer = LayerDefinition.create(mesh,
                ArmorMeshes.textureWidth(theme.id()), ArmorMeshes.textureHeight(theme.id()));
        return new HumanoidModel<>(layer.bakeRoot());
    }

    private static CubeListBuilder cubes(SamuraiTheme theme, String slot, String part) {
        CubeListBuilder builder = CubeListBuilder.create();
        String data = ArmorMeshes.cubes(theme.id(), slot, part);
        if (data.isEmpty()) {
            return builder;
        }
        for (String cube : data.split(";")) {
            String[] v = cube.trim().split(" ");
            builder.texOffs(Integer.parseInt(v[0]), Integer.parseInt(v[1]))
                    .addBox(f(v[2]), f(v[3]), f(v[4]), f(v[5]), f(v[6]), f(v[7]), new CubeDeformation(f(v[8])));
        }
        return builder;
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }
}
