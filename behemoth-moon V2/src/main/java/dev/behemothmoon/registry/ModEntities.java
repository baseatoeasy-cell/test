package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.BehemothRavager;
import dev.behemothmoon.entity.BehemothRavagerMinion;
import dev.behemothmoon.entity.BehemothStalker;
import dev.behemothmoon.entity.MeteorEntity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);

    /** The falling star shot by the Meteor Beacon (and called by the Starfall enchantment). */
    public static final RegistryObject<EntityType<MeteorEntity>> METEOR = ENTITIES.register("meteor",
            () -> EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(BehemothMoon.MOD_ID + ":meteor"));

    /** Hulking golem of violet stone and Behemoth crystal (about 3.5 blocks tall). */
    public static final RegistryObject<EntityType<BehemothRavager>> BEHEMOTH_RAVAGER = ENTITIES.register("behemoth_ravager",
            () -> EntityType.Builder.<BehemothRavager>of(BehemothRavager::new, MobCategory.MONSTER)
                    .sized(2.2F, 3.5F)
                    .clientTrackingRange(10)
                    .build(BehemothMoon.MOD_ID + ":behemoth_ravager"));

    /** Small Ravager born from the big one's death; hunts its killer. */
    public static final RegistryObject<EntityType<BehemothRavagerMinion>> BEHEMOTH_RAVAGER_MINION = ENTITIES.register("behemoth_ravager_minion",
            () -> EntityType.Builder.<BehemothRavagerMinion>of(BehemothRavagerMinion::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.5F)
                    .clientTrackingRange(10)
                    .build(BehemothMoon.MOD_ID + ":behemoth_ravager_minion"));

    /** Huge, fast wolf-like hunter. */
    public static final RegistryObject<EntityType<BehemothStalker>> BEHEMOTH_STALKER = ENTITIES.register("behemoth_stalker",
            () -> EntityType.Builder.<BehemothStalker>of(BehemothStalker::new, MobCategory.MONSTER)
                    .sized(1.3F, 1.5F)
                    .clientTrackingRange(10)
                    .build(BehemothMoon.MOD_ID + ":behemoth_stalker"));

    /** Cave dwellers of the Behemoth Moon (the mini-Burrower is the same creature, half size). */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.BehemothBurrower>> BEHEMOTH_BURROWER = ENTITIES.register("behemoth_burrower",
            () -> EntityType.Builder.<dev.behemothmoon.entity.BehemothBurrower>of(dev.behemothmoon.entity.BehemothBurrower::new, MobCategory.MONSTER)
                    .sized(1.1F, 0.95F)
                    .clientTrackingRange(10)
                    .build(BehemothMoon.MOD_ID + ":behemoth_burrower"));

    public static final RegistryObject<EntityType<dev.behemothmoon.entity.BehemothDeepBurrower>> BEHEMOTH_DEEP_BURROWER = ENTITIES.register("behemoth_deep_burrower",
            () -> EntityType.Builder.<dev.behemothmoon.entity.BehemothDeepBurrower>of(dev.behemothmoon.entity.BehemothDeepBurrower::new, MobCategory.MONSTER)
                    .sized(1.9F, 2.3F)
                    .clientTrackingRange(10)
                    .build(BehemothMoon.MOD_ID + ":behemoth_deep_burrower"));

    /** A living chunk of a dead Burrower. */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.BehemothBurrowerFragment>> BEHEMOTH_BURROWER_FRAGMENT = ENTITIES.register("behemoth_burrower_fragment",
            () -> EntityType.Builder.<dev.behemothmoon.entity.BehemothBurrowerFragment>of(dev.behemothmoon.entity.BehemothBurrowerFragment::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.55F)
                    .clientTrackingRange(8)
                    .build(BehemothMoon.MOD_ID + ":behemoth_burrower_fragment"));

    /** The Happy Day's celestial visitor (villager-sized, floats). */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.MoonMerchant>> MOON_MERCHANT = ENTITIES.register("moon_merchant",
            () -> EntityType.Builder.<dev.behemothmoon.entity.MoonMerchant>of(dev.behemothmoon.entity.MoonMerchant::new, MobCategory.MISC)
                    .sized(0.6F, 2.1F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .fireImmune()
                    .build(BehemothMoon.MOD_ID + ":moon_merchant"));

    /** The Selenian Emissary and the two Crescent explorers (v2.5), and the meteorite they come down in. */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.SelenianEmissary>> SELENIAN_EMISSARY = ENTITIES.register("selenian_emissary",
            () -> EntityType.Builder.<dev.behemothmoon.entity.SelenianEmissary>of(dev.behemothmoon.entity.SelenianEmissary::new, MobCategory.MISC)
                    .sized(0.7F, 2.5F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(BehemothMoon.MOD_ID + ":selenian_emissary"));
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.CrescentExplorer>> CRESCENT_EXPLORER = ENTITIES.register("crescent_explorer",
            () -> EntityType.Builder.<dev.behemothmoon.entity.CrescentExplorer>of(dev.behemothmoon.entity.CrescentExplorer::new, MobCategory.MISC)
                    .sized(0.6F, 2.0F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(BehemothMoon.MOD_ID + ":crescent_explorer"));
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.SelenianStarfall>> SELENIAN_STARFALL = ENTITIES.register("selenian_starfall",
            () -> EntityType.Builder.<dev.behemothmoon.entity.SelenianStarfall>of(dev.behemothmoon.entity.SelenianStarfall::new, MobCategory.MISC)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build(BehemothMoon.MOD_ID + ":selenian_starfall"));
    /** The turquoise beam the visitors go back to Behemoon in (v2.5.1). */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.SelenianBeam>> SELENIAN_BEAM = ENTITIES.register("selenian_beam",
            () -> EntityType.Builder.<dev.behemothmoon.entity.SelenianBeam>of(dev.behemothmoon.entity.SelenianBeam::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .fireImmune()
                    .noSave()
                    .build(BehemothMoon.MOD_ID + ":selenian_beam"));

    /** The Crescent travellers (v2.6): explorer, mage, their wheelbarrow, and the mage's astral bolt. */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.CrescentTraveller>> CRESCENT_TRAVELLER = ENTITIES.register("crescent_traveller",
            () -> EntityType.Builder.<dev.behemothmoon.entity.CrescentTraveller>of(dev.behemothmoon.entity.CrescentTraveller::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(BehemothMoon.MOD_ID + ":crescent_traveller"));
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.CrescentMage>> CRESCENT_MAGE = ENTITIES.register("crescent_mage",
            () -> EntityType.Builder.<dev.behemothmoon.entity.CrescentMage>of(dev.behemothmoon.entity.CrescentMage::new, MobCategory.MISC)
                    .sized(0.6F, 2.05F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(BehemothMoon.MOD_ID + ":crescent_mage"));
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.CrescentCart>> CRESCENT_CART = ENTITIES.register("crescent_cart",
            () -> EntityType.Builder.<dev.behemothmoon.entity.CrescentCart>of(dev.behemothmoon.entity.CrescentCart::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build(BehemothMoon.MOD_ID + ":crescent_cart"));
    /** v2.34.0 - the seat of a Val stool (players and Séléniens sit on it). */
    public static final RegistryObject<EntityType<dev.behemothmoon.val.ValSeat>> SIEGE_VAL = ENTITIES.register("siege_val",
            () -> EntityType.Builder.<dev.behemothmoon.val.ValSeat>of(dev.behemothmoon.val.ValSeat::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .fireImmune()
                    .noSummon()
                    .build(BehemothMoon.MOD_ID + ":siege_val"));
    /** v2.25.1 - the Drake de Vesh's fireball. */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.DrakeFireball>> DRAKE_FIREBALL = ENTITIES.register("boule_de_feu_du_drake",
            () -> EntityType.Builder.<dev.behemothmoon.entity.DrakeFireball>of(dev.behemothmoon.entity.DrakeFireball::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(BehemothMoon.MOD_ID + ":boule_de_feu_du_drake"));
    /** v2.27.0 - the Tarantule des failles' web. */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.TarantulaWeb>> TARANTULA_WEB = ENTITIES.register("toile_de_tarantule",
            () -> EntityType.Builder.<dev.behemothmoon.entity.TarantulaWeb>of(dev.behemothmoon.entity.TarantulaWeb::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(BehemothMoon.MOD_ID + ":toile_de_tarantule"));
    /** v2.36.0 - the ballista's bolt, and the gunner's place behind it. */
    public static final RegistryObject<EntityType<dev.behemothmoon.legion.Baliste.Carreau>> CARREAU = ENTITIES.register("carreau_de_baliste",
            () -> EntityType.Builder.<dev.behemothmoon.legion.Baliste.Carreau>of(dev.behemothmoon.legion.Baliste.Carreau::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).setShouldReceiveVelocityUpdates(true).build(BehemothMoon.MOD_ID + ":carreau_de_baliste"));
    public static final RegistryObject<EntityType<dev.behemothmoon.legion.Baliste.Poste>> POSTE_BALISTE = ENTITIES.register("poste_de_baliste",
            () -> EntityType.Builder.<dev.behemothmoon.legion.Baliste.Poste>of(dev.behemothmoon.legion.Baliste.Poste::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(8).updateInterval(20).noSave().noSummon().build(BehemothMoon.MOD_ID + ":poste_de_baliste"));
    /** v2.25.0 - the Aiguilleur de sang's needle. */
    /** v2.35.0 - the Val soldiers' arrow, saddle bolt and selenite shard. */
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.ValBolt>> VAL_BOLT = ENTITIES.register("trait_du_val",
            () -> EntityType.Builder.<dev.behemothmoon.entity.ValBolt>of(dev.behemothmoon.entity.ValBolt::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .fireImmune()
                    .noSave()
                    .build(BehemothMoon.MOD_ID + ":trait_du_val"));

    public static final RegistryObject<EntityType<dev.behemothmoon.entity.BloodNeedle>> BLOOD_NEEDLE = ENTITIES.register("aiguille_de_sang",
            () -> EntityType.Builder.<dev.behemothmoon.entity.BloodNeedle>of(dev.behemothmoon.entity.BloodNeedle::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .fireImmune()
                    .noSave()
                    .build(BehemothMoon.MOD_ID + ":aiguille_de_sang"));
    public static final RegistryObject<EntityType<dev.behemothmoon.entity.AstralBolt>> ASTRAL_BOLT = ENTITIES.register("astral_bolt",
            () -> EntityType.Builder.<dev.behemothmoon.entity.AstralBolt>of(dev.behemothmoon.entity.AstralBolt::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true)
                    .fireImmune()
                    .noSave()
                    .build(BehemothMoon.MOD_ID + ":astral_bolt"));

    /** The Deep Burrower's natural spawns in the deep caves (the biome modifier adds it to the Overworld's monsters). */
    public static void onSpawnPlacements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) {
        event.register(BEHEMOTH_DEEP_BURROWER.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                dev.behemothmoon.entity.BehemothDeepBurrower::checkNaturalSpawn,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        ModCreatures.placements(event);
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        ModCreatures.attributes(event);
        event.put(MOON_MERCHANT.get(), dev.behemothmoon.entity.MoonMerchant.createAttributes().build());
        event.put(SELENIAN_EMISSARY.get(), dev.behemothmoon.entity.SelenianEmissary.createAttributes().build());
        event.put(CRESCENT_EXPLORER.get(), dev.behemothmoon.entity.CrescentExplorer.createAttributes().build());
        event.put(CRESCENT_TRAVELLER.get(), dev.behemothmoon.entity.CrescentTraveller.createAttributes().build());
        event.put(CRESCENT_MAGE.get(), dev.behemothmoon.entity.CrescentMage.createAttributes().build());
        event.put(BEHEMOTH_BURROWER.get(), dev.behemothmoon.entity.BehemothBurrower.createAttributes().build());
        event.put(BEHEMOTH_DEEP_BURROWER.get(), dev.behemothmoon.entity.BehemothDeepBurrower.createAttributes().build());
        event.put(BEHEMOTH_BURROWER_FRAGMENT.get(), dev.behemothmoon.entity.BehemothBurrowerFragment.createAttributes().build());
        event.put(BEHEMOTH_RAVAGER.get(), BehemothRavager.createAttributes().build());
        event.put(BEHEMOTH_STALKER.get(), BehemothStalker.createAttributes().build());
        event.put(BEHEMOTH_RAVAGER_MINION.get(), BehemothRavagerMinion.createMinionAttributes().build());
    }

    private ModEntities() {
    }
}
