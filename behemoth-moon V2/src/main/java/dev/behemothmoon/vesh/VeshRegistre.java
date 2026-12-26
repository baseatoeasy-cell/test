package dev.behemothmoon.vesh;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** What the moon of Vesh brings: its anchors, the fist, its fallen heart, and what one takes out of it. */
public final class VeshRegistre {

    public static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);

    public static final RegistryObject<EntityType<AncreVesh>> ANCRE = ENTITES.register("ancre_de_vesh",
            () -> EntityType.Builder.<AncreVesh>of(AncreVesh::new, MobCategory.MISC).sized(3.0F, 8.0F).clientTrackingRange(12).updateInterval(10).fireImmune().build("ancre_de_vesh"));
    public static final RegistryObject<EntityType<PoingDeVesh>> POING = ENTITES.register("poing_de_vesh",
            () -> EntityType.Builder.<PoingDeVesh>of(PoingDeVesh::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(20).fireImmune().noSave().noSummon().build("poing_de_vesh"));
    public static final RegistryObject<EntityType<CoeurTombe>> COEUR_TOMBE = ENTITES.register("coeur_tombe",
            () -> EntityType.Builder.<CoeurTombe>of(CoeurTombe::new, MobCategory.MISC).sized(2.4F, 2.2F).clientTrackingRange(10).updateInterval(20).fireImmune().build("coeur_tombe"));

    public static final RegistryObject<Item> COEUR = OBJETS.register("coeur_de_vesh", CoeurDeVesh::new);
    public static final RegistryObject<Item> BRAISE = OBJETS.register("braise_de_vesh", Braises.Objet::new);
    public static final RegistryObject<Item> MAIN = OBJETS.register("main_de_vesh", MainDeVesh::new);

    private VeshRegistre() {
    }

    public static void register(IEventBus bus) {
        OBJETS.register(bus);
        ENTITES.register(bus);
    }
}
