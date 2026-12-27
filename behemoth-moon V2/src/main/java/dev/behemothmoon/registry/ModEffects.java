package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.effect.MarkerEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, BehemothMoon.MOD_ID);

    /** Given to players by Enhanced Celestials while the Behemoth Moon is up. */
    public static final RegistryObject<MobEffect> BEHEMOTH_MOON = EFFECTS.register("behemoth_moon",
            () -> new MarkerEffect(MobEffectCategory.HARMFUL, 0xC2185B));

    /** Shown to players during the Happy Day (its timer counts down to dusk). */
    public static final RegistryObject<MobEffect> HAPPY_DAY = EFFECTS.register("happy_day",
            () -> new MarkerEffect(MobEffectCategory.BENEFICIAL, 0xFFCC33));

    /** v2.38.2-vesh2 - shown to players during a Day of Glory, the day after the moon of Vesh has been broken. */
    public static final RegistryObject<MobEffect> JOUR_DE_GLOIRE = EFFECTS.register("jour_de_gloire",
            () -> new MarkerEffect(MobEffectCategory.BENEFICIAL, 0xFF4D7A));

    /** v2.27.0 - caught in a Tarantule des failles' web: 40 % slower. */
    public static final RegistryObject<MobEffect> WEBBED = EFFECTS.register("toile_collante", dev.behemothmoon.effect.WebbedEffect::new);

    private ModEffects() {
    }
}
