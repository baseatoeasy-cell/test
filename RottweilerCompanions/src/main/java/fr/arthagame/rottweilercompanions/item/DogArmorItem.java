package fr.arthagame.rottweilercompanions.item;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Armure pour Rottweiler : clic droit sur son chien pour l'équiper. */
public class DogArmorItem extends Item {
    private final String tier;
    private final double armor;
    private final double toughness;
    private final double knockbackResistance;
    /** Part des dégâts reçus annulée (0.1 = -10 %). */
    private final float damageReduction;
    private final SoundEvent equipSound;
    private final ResourceLocation texture;

    public DogArmorItem(Properties properties, String tier, double armor, double toughness, double knockbackResistance, float damageReduction, SoundEvent equipSound) {
        super(properties);
        this.tier = tier;
        this.armor = armor;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.damageReduction = damageReduction;
        this.equipSound = equipSound;
        this.texture = new ResourceLocation(RottweilerCompanions.MOD_ID, "textures/entity/armor/rottweiler_armor_" + tier + ".png");
    }

    public String tier() { return tier; }

    public double armor() { return armor; }

    public double toughness() { return toughness; }

    public double knockbackResistance() { return knockbackResistance; }

    public float damageReduction() { return damageReduction; }

    public SoundEvent equipSound() { return equipSound; }

    public ResourceLocation texture() { return texture; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rottweilercompanions.armor.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.rottweilercompanions.armor.value", (int) armor).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.rottweilercompanions.armor.reduction", Math.round(damageReduction * 100)).withStyle(ChatFormatting.BLUE));
        if (toughness > 0) {
            tooltip.add(Component.translatable("tooltip.rottweilercompanions.armor.toughness", (int) toughness).withStyle(ChatFormatting.BLUE));
        }
        if (knockbackResistance > 0) {
            tooltip.add(Component.translatable("tooltip.rottweilercompanions.armor.knockback", Math.round(knockbackResistance * 100)).withStyle(ChatFormatting.BLUE));
        }
    }
}
