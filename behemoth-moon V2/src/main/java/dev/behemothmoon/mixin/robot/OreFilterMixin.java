package dev.behemothmoon.mixin.robot;

import dev.behemothmoon.robot.Minerais;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

/** AutonomRobotic: any item that an ore gives shows the Create robot what to look for ({@link Minerais}). */
@Pseudo
@Mixin(targets = "fr.behemoon.robotics.behavior.mechanical.OreFilter", remap = false)
public abstract class OreFilterMixin {

    /** The family of an item: also the very ores it comes from (so that what it carries home is counted as what was asked). */
    @Inject(method = "families", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$familles(ItemStack stack, CallbackInfoReturnable<Set<String>> ci) {
        Set<Block> de = Minerais.donnent(stack);
        if (!de.isEmpty()) {
            Set<String> l = new HashSet<>(ci.getReturnValue());
            de.forEach(b -> l.add("ore:" + BuiltInRegistries.BLOCK.getKey(b)));
            ci.setReturnValue(l);
        }
    }

    @Inject(method = "blocks", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$blocs(ItemStack stack, CallbackInfoReturnable<Set<Block>> ci) {
        Set<Block> de = Minerais.donnent(stack);
        if (!de.isEmpty()) {
            Set<Block> l = new HashSet<>(ci.getReturnValue());
            l.addAll(de);
            ci.setReturnValue(l);
        }
    }

    @Inject(method = "valid", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void behemothmoon$valable(ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() && !Minerais.donnent(stack).isEmpty()) {
            ci.setReturnValue(true);
        }
    }
}
