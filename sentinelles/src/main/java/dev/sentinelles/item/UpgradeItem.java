package dev.sentinelles.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Goes in one of the 4 module slots of a turret. Several modules of the same kind stack their effect. */
public class UpgradeItem extends Item {

    public enum Kind {
        /** +20 % range each. */
        RANGE("range"),
        /** -20 % time between shots each (multiplicative). */
        SPEED("speed"),
        /** +25 % damage (or healing) each. */
        DAMAGE("damage"),
        /** -25 % energy per shot, 25 % chance to save ammo / fuel, -20 % heat, each. */
        EFFICIENCY("efficiency");

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }
    }

    private final Kind kind;

    public UpgradeItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.sentinelles." + kind.id() + "_module.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.sentinelles.module_stack").withStyle(ChatFormatting.DARK_GRAY));
    }
}
