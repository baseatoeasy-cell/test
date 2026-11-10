package dev.sentinelles.item;

import dev.sentinelles.config.SConfig;
import dev.sentinelles.turret.TurretBlock;
import dev.sentinelles.turret.TurretType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** Turret item: role, resource and (with Shift) the server's numbers. */
public class TurretBlockItem extends BlockItem {

    private final TurretType type;

    public TurretBlockItem(TurretBlock block, Properties properties) {
        super(block, properties);
        this.type = block.type();
    }

    public TurretType type() {
        return type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sentinelles." + type.id() + ".role").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.sentinelles.resource." + type.resource().name().toLowerCase(Locale.ROOT))
                .withStyle(ChatFormatting.DARK_AQUA));
        if (type.needsFuel()) {
            tooltip.add(Component.translatable("tooltip.sentinelles.needs_fuel").withStyle(ChatFormatting.GOLD));
        }
        if (type.needsPower() && !type.usesEnergy()) {
            tooltip.add(Component.translatable("tooltip.sentinelles.needs_power", SConfig.energyPerShot(type))
                    .withStyle(ChatFormatting.GOLD));
        }
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.translatable("tooltip.sentinelles.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        String damageKey = type.isSupport() ? "tooltip.sentinelles.stat.healing" : "tooltip.sentinelles.stat.damage";
        tooltip.add(Component.translatable(damageKey, fmt(SConfig.damage(type))).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.sentinelles.stat.range", SConfig.range(type)).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.sentinelles.stat.rate", fmt(SConfig.cooldown(type) / 20.0))
                .withStyle(ChatFormatting.YELLOW));
        String costKey = "tooltip.sentinelles.cost." + type.resource().name().toLowerCase(Locale.ROOT);
        tooltip.add(Component.translatable(costKey, SConfig.cost(type)).withStyle(ChatFormatting.AQUA));
        if (type.needsPower()) {
            tooltip.add(Component.translatable("tooltip.sentinelles.stat.capacity", type.energyCapacity())
                    .withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.sentinelles." + type.id() + ".details").withStyle(ChatFormatting.GRAY));
    }

    private static String fmt(double value) {
        return value == Math.floor(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.2f", value);
    }
}
