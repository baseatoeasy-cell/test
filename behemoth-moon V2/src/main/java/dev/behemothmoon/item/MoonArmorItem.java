package dev.behemothmoon.item;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * A piece of selenite, lunar silver or sanguinite armour (v2.12.0): worn, it is drawn with its own 3D model (the art
 * director's geometry, like the Behemoth armour), and its details glow in the dark (BehemothArmorGlowLayer).
 */
public class MoonArmorItem extends ArmorItem {

    public final MoonMaterials.MoonArmor moon;

    public MoonArmorItem(MoonMaterials.MoonArmor material, Type type, Properties properties) {
        super(material, type, properties);
        this.moon = material;
    }

    /** The texture of the 3D model of this slot (outer: helmet, chestplate, boots; inner: leggings). */
    public String atlas(EquipmentSlot slot) {
        return "behemothmoon:textures/models/armor/" + moon.id + (slot == EquipmentSlot.LEGS ? "_inner.png" : "_outer.png");
    }

    /** Its glowing parts, drawn full-bright by BehemothArmorGlowLayer. */
    public String glow(EquipmentSlot slot) {
        return "behemothmoon:textures/models/armor/" + moon.id + (slot == EquipmentSlot.LEGS ? "_inner_glow.png" : "_outer_glow.png");
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        if (dev.behemothmoon.client.MoonArmorModels.available(moon)) {
            return atlas(slot);
        }
        return "behemothmoon:textures/models/armor/" + moon.id + (slot == EquipmentSlot.LEGS ? "_layer_2.png" : "_layer_1.png");
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                HumanoidModel<?> model = dev.behemothmoon.client.MoonArmorModels.forSlot(moon, slot);
                if (model instanceof dev.behemothmoon.client.HeritageArmorModel h) {
                    h.porter(entity, net.minecraft.client.Minecraft.getInstance().getFrameTime());
                }
                return model != null ? model : original;
            }
        });
    }
}
