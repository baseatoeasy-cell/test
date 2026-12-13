package dev.behemothmoon.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** v2.27.0 - caught in a Tarantule des failles' web: 40 % slower (Alexandre 13/12). */
public class WebbedEffect extends MobEffect {
    public WebbedEffect() {
        super(MobEffectCategory.HARMFUL, 0xE8E2D6);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f1d2b8a-3c5e-4b77-9a21-7d0c5e2f4a91", -0.40, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
