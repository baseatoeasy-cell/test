package dev.behemothmoon.liens;

import com.blakebr0.mysticalagriculture.api.IMysticalAgriculturePlugin;
import com.blakebr0.mysticalagriculture.api.MysticalAgriculturePlugin;
import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.api.crop.CropTextures;
import com.blakebr0.mysticalagriculture.api.crop.CropTier;
import com.blakebr0.mysticalagriculture.api.crop.CropType;
import com.blakebr0.mysticalagriculture.api.lib.LazyIngredient;
import com.blakebr0.mysticalagriculture.api.registry.ICropRegistry;
import com.blakebr0.mysticalagriculture.api.registry.IMobSoulTypeRegistry;
import com.blakebr0.mysticalagriculture.api.soul.MobSoulType;
import com.blakebr0.mysticalagriculture.api.util.MobSoulUtils;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.43.0 - the seeds of Behemoon, given to Mystical Agriculture by its own door (found and read by that mod only: nothing here is loaded
 * without it). Three ores at the rank of supremium, heliorite at the rank of insanium - on its block, and four times slower - and three
 * creatures, whose souls are taken with the soulium dagger as for any other.
 */
@MysticalAgriculturePlugin
public final class CulturesMystiques implements IMysticalAgriculturePlugin {

    private final List<Crop> creatures = new ArrayList<>();
    private Crop heliorite;

    @Override
    public void onRegisterMobSoulTypes(IMobSoulTypeRegistry registry) {
        ame(registry, "drake_de_vesh", 4, 0xE0482C);
        ame(registry, "lava_golem", 5, 0xFF8A2A);
        ame(registry, "valcorne", 8, 0xA6D29B);
    }

    private void ame(IMobSoulTypeRegistry registry, String id, double ames, int color) {
        MobSoulType t = new MobSoulType(BehemothMoon.id(id), BehemothMoon.id(id), ames, color);
        registry.register(t);
        creatures.add(new Crop(BehemothMoon.id(id), id.equals("valcorne") ? CropTier.FOUR : CropTier.FIVE, CropType.MOB, new CropTextures(),
                LazyIngredient.item("mysticalagriculture:soul_jar", MobSoulUtils.makeTag(t))));
    }

    @Override
    public void onRegisterCrops(ICropRegistry registry) {
        registry.register(new Crop(BehemothMoon.id("lunar_silver"), CropTier.FIVE, CropType.RESOURCE, new CropTextures(), LazyIngredient.tag("forge:ingots/lunar_silver")));
        registry.register(new Crop(BehemothMoon.id("sanguinite"), CropTier.FIVE, CropType.RESOURCE, new CropTextures(), LazyIngredient.tag("forge:ingots/sanguinite")));
        registry.register(new Crop(BehemothMoon.id("selenite"), CropTier.FIVE, CropType.RESOURCE, new CropTextures(), LazyIngredient.tag("forge:gems/selenite")));
        creatures.forEach(registry::register);
        CropTier six = insanium(registry);
        if (six != null) {
            heliorite = new Crop(BehemothMoon.id("heliorite"), six, CropType.RESOURCE, new CropTextures(), LazyIngredient.item("behemothmoon:heliorite"));
            heliorite.getRecipeConfig().setSeedInfusionRecipeEnabled(false).setSeedCraftingRecipeEnabled(false); // (its own recipe: recipes/liens)
            CultureLente bloc = new CultureLente(heliorite);
            heliorite.setCropBlock(() -> bloc, true);
            registry.register(heliorite);
        }
    }

    @Override
    public void onPostRegisterCrops(ICropRegistry registry) {
        if (heliorite != null) {
            heliorite.setCruxBlock(() -> bloc("heliorite_block"));
        }
    }

    private static Block bloc(String id) {
        return ForgeRegistries.BLOCKS.getValue(BehemothMoon.id(id));
    }

    /** The sixth rank belongs to Mystical Agradditions, which may speak after us: its own object is taken where it is. */
    private static CropTier insanium(ICropRegistry registry) {
        if (!Liens.la("mysticalagradditions")) {
            return null;
        }
        CropTier t = registry.getTierById(new ResourceLocation("mysticalagradditions", "6"));
        if (t != null) {
            return t;
        }
        try {
            return (CropTier) Class.forName("com.blakebr0.mysticalagradditions.init.ModCropTiers").getField("SIX").get(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            BehemothMoon.LOGGER.warn("[Behemoon] no insanium rank for the heliorite seeds: {}", e.toString());
            return null;
        }
    }
}
