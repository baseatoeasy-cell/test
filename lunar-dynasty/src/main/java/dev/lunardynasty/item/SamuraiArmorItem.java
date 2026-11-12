package dev.lunardynasty.item;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.client.SamuraiArmorModels;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * A piece of samurai armor. Its 3D model is a classic armor model (client/SamuraiArmorModels) so both vanilla and
 * Epic Fight draw it; the glowing parts are added by client/SamuraiGlowLayer.
 */
public class SamuraiArmorItem extends ArmorItem {
    private final SamuraiTheme theme;

    public SamuraiArmorItem(SamuraiTheme theme, Type type, Properties properties) {
        super(theme.armorMaterial(), type, properties);
        this.theme = theme;
    }

    public SamuraiTheme theme() {
        return theme;
    }

    /** Number of pieces of this theme worn by the entity (0..4). */
    public static int countWorn(LivingEntity entity, SamuraiTheme theme) {
        int n = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (entity.getItemBySlot(slot).getItem() instanceof SamuraiArmorItem armor && armor.theme == theme) {
                n++;
            }
        }
        return n;
    }

    public static boolean hasFullSet(LivingEntity entity, SamuraiTheme theme) {
        return countWorn(entity, theme) >= 4;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                          HumanoidModel<?> original) {
                return SamuraiArmorModels.get(theme, slot);
            }
        });
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return LunarDynasty.MOD_ID + ":textures/armor/" + theme.id() + "_samurai_armor.png";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        SetBonusText.appendArmor(theme, level, tooltip);
    }
}
