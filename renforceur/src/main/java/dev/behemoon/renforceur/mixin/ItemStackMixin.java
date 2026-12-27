package dev.behemoon.renforceur.mixin;

import com.google.common.collect.Multimap;
import dev.behemoon.renforceur.Reinforcement;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reinforced items: every stat and the durability doubled (Behemoon's gear: +50 %) (and a durability bar that matches).
 * High priority so this runs after other mods' mixins on the same methods.
 */
@Mixin(value = ItemStack.class, priority = 2000)
public abstract class ItemStackMixin {

    /**
     * Runs at the very end of getAttributeModifiers, after Forge's ItemAttributeModifierEvent and every mod listening
     * to it (Attributizer, Epic Fight, Apotheosis...): nothing can overwrite the x2 any more.
     */
    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void renforceur$doubleStats(EquipmentSlot slot, CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (Reinforcement.isReinforced(self)) {
            cir.setReturnValue(Reinforcement.raised(cir.getReturnValue(), Reinforcement.factor(self)));
        }
    }

    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true)
    private void renforceur$doubleMaxDamage(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (Reinforcement.isReinforced(self)) {
            cir.setReturnValue((int) Math.round(cir.getReturnValue() * Reinforcement.factor(self)));
        }
    }

    @Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
    private void renforceur$barWidth(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (Reinforcement.isReinforced(self) && self.isDamageableItem()) {
            int max = self.getMaxDamage();
            if (max > 0) cir.setReturnValue(Math.round(13.0F - (float) self.getDamageValue() * 13.0F / (float) max));
        }
    }

    @Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
    private void renforceur$barColor(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (Reinforcement.isReinforced(self) && self.isDamageableItem()) {
            int max = self.getMaxDamage();
            if (max > 0) {
                float f = Math.max(0.0F, ((float) max - (float) self.getDamageValue()) / (float) max);
                cir.setReturnValue(Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F));
            }
        }
    }
}
