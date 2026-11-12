package dev.lunardynasty.item;

import dev.lunardynasty.client.ClientAccess;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Tooltip lines describing a set bonus, highlighted when the client player wears the full set. */
public final class SetBonusText {
    private SetBonusText() {
    }

    public static List<String> bonusKeys(SamuraiTheme theme) {
        return theme == SamuraiTheme.ENDERITE
                ? List.of("dodge", "pearl", "speed")
                : List.of("moon", "damage", "glow");
    }

    public static Component setName(SamuraiTheme theme) {
        return Component.translatable("tooltip.lunardynasty.set." + theme.id());
    }

    public static void appendArmor(SamuraiTheme theme, @Nullable Level level, List<Component> tooltip) {
        int worn = level != null && level.isClientSide ? ClientAccess.wornPieces(theme) : 0;
        boolean active = worn >= 4;
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.lunardynasty.set_header", setName(theme), worn)
                .withStyle(theme.color()));
        tooltip.add(Component.translatable("tooltip.lunardynasty.set_bonus").withStyle(ChatFormatting.GRAY));
        for (String key : bonusKeys(theme)) {
            tooltip.add(Component.literal(" ").append(
                    Component.translatable("tooltip.lunardynasty.bonus." + theme.id() + "." + key))
                    .withStyle(active ? theme.highlight() : ChatFormatting.DARK_GRAY));
        }
    }

    public static void appendWeapon(SamuraiTheme theme, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.lunardynasty.weapon_of", setName(theme)).withStyle(theme.color()));
        if (theme == SamuraiTheme.BEHEMOTH) {
            tooltip.add(Component.literal(" ").append(Component.translatable("tooltip.lunardynasty.bonus.behemoth.damage"))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
