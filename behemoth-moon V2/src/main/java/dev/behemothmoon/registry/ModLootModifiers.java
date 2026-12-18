package dev.behemothmoon.registry;

import com.mojang.serialization.Codec;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.HappyDayCropModifier;
import dev.behemothmoon.world.LunarBookLootModifier;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModLootModifiers {

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, BehemothMoon.MOD_ID);

    public static final RegistryObject<Codec<HappyDayCropModifier>> HAPPY_DAY_CROPS =
            SERIALIZERS.register("happy_day_crops", HappyDayCropModifier.CODEC);

    public static final RegistryObject<Codec<dev.behemothmoon.world.LunarFortuneModifier>> LUNAR_FORTUNE =
            SERIALIZERS.register("lunar_fortune", dev.behemothmoon.world.LunarFortuneModifier.CODEC);

    /** v2.20.0: fishing in the Vale. */
    public static final RegistryObject<Codec<dev.behemothmoon.farm.ValeFishingModifier>> VALE_FISHING =
            SERIALIZERS.register("vale_fishing", dev.behemothmoon.farm.ValeFishingModifier.CODEC);

    /** v2.23.0: fishing in the Mers de Regolithe. */
    public static final RegistryObject<Codec<dev.behemothmoon.farm.RegolithFishingModifier>> REGOLITH_FISHING =
            SERIALIZERS.register("regolith_fishing", dev.behemothmoon.farm.RegolithFishingModifier.CODEC);
    // v2.26.0 - the Mer ecarlate
    public static final RegistryObject<Codec<dev.behemothmoon.farm.ScarletFishingModifier>> SCARLET_FISHING =
            SERIALIZERS.register("scarlet_fishing", dev.behemothmoon.farm.ScarletFishingModifier.CODEC);

    /** v2.31.0 - the rank IV tempered pickaxe smelts what it mines. */
    public static final RegistryObject<Codec<dev.behemothmoon.camp.TemperSmeltModifier>> TEMPER_SMELT =
            SERIALIZERS.register("temper_smelt", dev.behemothmoon.camp.TemperSmeltModifier.CODEC);

    /** v2.31.0 - the Isles' and the scarlet rods' double catches. */
    public static final RegistryObject<Codec<dev.behemothmoon.farm.BiomeRod.Twice>> ROD_TWICE =
            SERIALIZERS.register("rod_twice", dev.behemothmoon.farm.BiomeRod.Twice.CODEC);

    /** v2.32.0 - Béhémoon's items stay out of chests opened outside Béhémoon. */
    public static final RegistryObject<Codec<dev.behemothmoon.world.BehemoonOnlyLoot>> BEHEMOON_ONLY =
            SERIALIZERS.register("behemoon_only", dev.behemothmoon.world.BehemoonOnlyLoot.CODEC);

    public static final RegistryObject<Codec<LunarBookLootModifier>> LUNAR_BOOKS =
            SERIALIZERS.register("lunar_books", LunarBookLootModifier.CODEC);

    private ModLootModifiers() {
    }
}
