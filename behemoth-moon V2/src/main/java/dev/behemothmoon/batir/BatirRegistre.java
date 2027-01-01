package dev.behemothmoon.batir;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** v2.51.0 - what the new blocks of the three peoples need besides themselves (the blocks are declared with the others of their people: ArchitectureVal, ArchitectureLegion...). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class BatirRegistre {
    private static final DeferredRegister<BlockEntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);

    /** Every block of this kind in the mod (the game's blocks are all there when these are asked). */
    private static Block[] tous(Class<? extends Block> c) {
        return ForgeRegistries.BLOCKS.getEntries().stream().filter(e -> e.getKey().location().getNamespace().equals(BehemothMoon.MOD_ID) && c.isInstance(e.getValue())).map(java.util.Map.Entry::getValue).toArray(Block[]::new);
    }

    @SuppressWarnings("DataFlowIssue")
    private static <T extends BlockEntity> RegistryObject<BlockEntityType<T>> entite(String id, BlockEntityType.BlockEntitySupplier<T> f, Class<? extends Block> c) {
        return ENTITES.register(id, () -> BlockEntityType.Builder.of(f, tous(c)).build(null));
    }

    public static final RegistryObject<BlockEntityType<Rangement.Entite>> RANGEMENT = entite("rangement", Rangement.Entite::new, Rangement.class);
    public static final RegistryObject<BlockEntityType<Lit.Entite>> LIT = entite("lit", Lit.Entite::new, Lit.class);
    public static final RegistryObject<BlockEntityType<Levee.Entite>> LEVEE = entite("levee", Levee.Entite::new, Levee.class);
    public static final RegistryObject<BlockEntityType<Mannequin.Entite>> MANNEQUIN = entite("mannequin", Mannequin.Entite::new, Mannequin.class);

    public static final RegistryObject<BlockEntityType<Gardes.PierreEntite>> PIERRE_DE_GARDE = entite("pierre_de_garde", Gardes.PierreEntite::new, Gardes.Pierre.class);
    public static final RegistryObject<BlockEntityType<Gardes.CarillonEntite>> CARILLON = entite("carillon", Gardes.CarillonEntite::new, Gardes.Carillon.class);
    public static final RegistryObject<BlockEntityType<Gardes.CercleEntite>> CERCLE = entite("cercle", Gardes.CercleEntite::new, Gardes.Cercle.class);

    public static final RegistryObject<EntityType<Mannequin.Corps>> CORPS_DE_PAILLE = TYPES.register("corps_de_paille", () -> EntityType.Builder.<Mannequin.Corps>of(Mannequin.Corps::new, MobCategory.MISC)
            .sized(0.72F, 1.95F).clientTrackingRange(6).noSave().build("corps_de_paille"));
    public static final RegistryObject<EntityType<Poudre.Charge>> CHARGE = TYPES.register("baril_de_poudre", () -> EntityType.Builder.<Poudre.Charge>of(Poudre.Charge::new, MobCategory.MISC)
            .fireImmune().sized(0.9F, 0.98F).clientTrackingRange(10).updateInterval(10).build("baril_de_poudre"));
    public static final RegistryObject<EntityType<Wagonnet.Chariot>> CHARIOT = TYPES.register("wagonnet_de_la_legion", () -> EntityType.Builder.<Wagonnet.Chariot>of(Wagonnet.Chariot::new, MobCategory.MISC)
            .sized(0.98F, 0.8F).clientTrackingRange(8).build("wagonnet_de_la_legion"));
    public static final RegistryObject<Item> WAGONNET = RegistryObject.create(BehemothMoon.id("legion_wagonnet"), ForgeRegistries.ITEMS);

    private BatirRegistre() {
    }

    public static void register(IEventBus bus) {
        ENTITES.register(bus);
        TYPES.register(bus);
        bus.addListener(BatirRegistre::attributs);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Lit::maisons));
    }

    private static void attributs(EntityAttributeCreationEvent e) {
        e.put(CORPS_DE_PAILLE.get(), LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
    }

    static List<Block> lits() {
        return List.of(tous(Lit.class));
    }

    // ------------------------------------------------------------------ in so many ticks

    private record Tache(ServerLevel l, long quand, Runnable r) {
    }

    private static final List<Tache> TACHES = new ArrayList<>();

    /** (Forgotten if the world closes before.) */
    public static void plusTard(ServerLevel l, int ticks, Runnable r) {
        TACHES.add(new Tache(l, l.getGameTime() + ticks, r));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TACHES.isEmpty()) {
            return;
        }
        List<Tache> faites = new ArrayList<>();
        for (Tache t : TACHES) {
            if (t.l.getGameTime() >= t.quand) {
                faites.add(t);
            }
        }
        TACHES.removeAll(faites);
        faites.forEach(t -> t.r.run());
    }
}
