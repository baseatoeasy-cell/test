package dev.behemothmoon.item;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Behemoth armour pieces: worn, they are drawn with their own 3D model (horns, pauldrons, crystals...) and their
 * crystals, seams and runes glow in the dark (see BehemothArmorGlowLayer).
 */
public class BehemothArmorItem extends ArmorItem {

    public static final String OUTER_TEXTURE = "behemothmoon:textures/models/armor/behemoth_outer.png";
    public static final String INNER_TEXTURE = "behemothmoon:textures/models/armor/behemoth_inner.png";

    public BehemothArmorItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return slot == EquipmentSlot.LEGS ? INNER_TEXTURE : OUTER_TEXTURE;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                                    EquipmentSlot slot, HumanoidModel<?> original) {
                HumanoidModel<?> model = dev.behemothmoon.client.BehemothArmorModels.forSlot(slot);
                return model != null ? model : original;
            }
        });
    }
}
