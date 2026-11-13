package dev.behemoon.renforceur.mixin;

import dev.behemoon.renforceur.Reinforcement;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reinforced items get twice the durability (and a durability bar that matches). */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true)
    private void renforceur$doubleMaxDamage(CallbackInfoReturnable<Integer> cir) {
        if (Reinforcement.isReinforced((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue() * 2);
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
