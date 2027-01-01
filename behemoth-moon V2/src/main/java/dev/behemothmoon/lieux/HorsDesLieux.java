package dev.behemothmoon.lieux;

import com.mojang.serialization.Codec;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** v2.51.0 - "behemothmoon:hors_des_lieux", in a placed feature: no tree, lake or nest grows where a village or a stronghold stands. */
public final class HorsDesLieux extends PlacementFilter {
    public static final HorsDesLieux UN = new HorsDesLieux();
    public static final Codec<HorsDesLieux> CODEC = Codec.unit(UN);
    public static final DeferredRegister<PlacementModifierType<?>> TYPES = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, BehemothMoon.MOD_ID);
    public static final RegistryObject<PlacementModifierType<HorsDesLieux>> TYPE = TYPES.register("hors_des_lieux", () -> () -> CODEC);

    @Override
    protected boolean shouldPlace(PlacementContext c, RandomSource r, BlockPos p) {
        if (Pose.ancien) {
            return true;
        }
        var l = c.getLevel();
        return Lieux.sur(new Lieux.Monde(c.generator(), l.getLevel().getChunkSource().randomState(), l.getSeed(), l), p.getX() - 7, p.getZ() - 7, p.getX() + 7, p.getZ() + 7, null).isEmpty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE.get();
    }
}
