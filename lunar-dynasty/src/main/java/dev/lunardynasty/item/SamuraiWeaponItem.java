package dev.lunardynasty.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Katana, wakizashi, naginata, odachi. Plain sword items (sword enchantments work); the 3D model is drawn by
 * AzureLib, the attack animations come from Better Combat (weapon_attributes) or Epic Fight (capabilities).
 */
public class SamuraiWeaponItem extends SwordItem {
    private final SamuraiTheme theme;
    private final WeaponKind kind;

    public SamuraiWeaponItem(SamuraiTheme theme, WeaponKind kind, Properties properties) {
        super(theme.tier(), kind.damageModifier(theme), kind.attackSpeed(), properties);
        this.theme = theme;
        this.kind = kind;
    }

    public SamuraiTheme theme() {
        return theme;
    }

    public WeaponKind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        SetBonusText.appendWeapon(theme, tooltip);
    }
}
