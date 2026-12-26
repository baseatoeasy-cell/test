package dev.behemothmoon.croissant;

import com.google.common.collect.ImmutableSet;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.val.ValCitizens;
import dev.behemothmoon.val.ValFamily;
import dev.behemothmoon.val.ValSeat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * v2.36.0 - the people of the Crescent (ChatGPT's lot "Les escales du Croissant", 22/12), settled as the Val's are
 * (Alexandre: "comme ceux du Val, mais en moins"): three trades - the cartographer, the stewardess, the sailmaker - and the
 * travellers who have none. True villagers: their VillagerType gives one of three outfits, their profession the trade; they
 * claim their own three posts, sleep, trade, breed (ValFamily) and sit (ValSeat) as the Séléniens do. Two blocks tall, as the
 * Crescent's explorers.
 */
public final class Escales {

    public enum Metier {
        CARTOGRAPHE("table_des_cartes"), INTENDANTE("marmite_des_escales"), VOILIER("table_du_voilier");

        public final String poste;

        Metier(String poste) {
            this.poste = poste;
        }

        public String id() {
            return "croissant_" + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final DeferredRegister<VillagerType> TYPES = DeferredRegister.create(Registries.VILLAGER_TYPE, BehemothMoon.MOD_ID);
    private static final DeferredRegister<PoiType> SITES = DeferredRegister.create(ForgeRegistries.POI_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<VillagerProfession> TRADES = DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BehemothMoon.MOD_ID);

    public static final Map<Metier, RegistryObject<VillagerProfession>> METIERS = new EnumMap<>(Metier.class);
    private static final Map<Metier, RegistryObject<PoiType>> SITE = new EnumMap<>(Metier.class);
    private static final RegistryObject<VillagerType>[] VARIANTES = variantes();
    public static final RegistryObject<Item> OEUF = ITEMS.register("croissant_spawn_egg", () -> new Oeuf(new Item.Properties()));
    /** bois, carte, cordage, echange, feu, marmite, plume, refus. */
    private static final Map<String, RegistryObject<SoundEvent>> SONS = new java.util.HashMap<>();

    private static Map<VillagerType, Integer> parType;
    private static Map<VillagerProfession, Metier> parMetier;
    private static Map<PoiType, Metier> parPoste;
    private static final Predicate<Holder<PoiType>> POSTE = h -> postes().containsKey(h.value());

    static {
        for (Metier m : Metier.values()) {
            String key = m.id();
            RegistryObject<PoiType> poi = SITES.register(key, () -> new PoiType(ImmutableSet.copyOf(EscalePostes.etats(m.poste)), 1, 1));
            SITE.put(m, poi);
            METIERS.put(m, TRADES.register(key, () -> new VillagerProfession(key, h -> h.value() == poi.get(), h -> h.value() == poi.get(), ImmutableSet.of(), ImmutableSet.of(), net.minecraft.sounds.SoundEvents.EMPTY)));
        }
        for (String s : new String[]{"bois", "carte", "cordage", "echange", "feu", "marmite", "plume", "refus"}) {
            SONS.put(s, SOUNDS.register("croissant." + s, () -> SoundEvent.createVariableRangeEvent(BehemothMoon.id("croissant." + s))));
        }
    }

    private Escales() {
    }

    @SuppressWarnings("unchecked")
    private static RegistryObject<VillagerType>[] variantes() {
        RegistryObject<VillagerType>[] all = new RegistryObject[3];
        for (int i = 0; i < 3; i++) {
            String key = "croissant_" + (i + 1);
            all[i] = TYPES.register(key, () -> new VillagerType(key));
        }
        return all;
    }

    public static void register(IEventBus modBus) {
        EscalePostes.register(modBus);
        EscaleObjets.register(modBus);
        TYPES.register(modBus);
        SITES.register(modBus);
        TRADES.register(modBus);
        ITEMS.register(modBus);
        SOUNDS.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(Escales::bebe);
        MinecraftForge.EVENT_BUS.addListener(Escales::conversion);
        MinecraftForge.EVENT_BUS.addListener(Escales::tick);
        EscaleMarche.installer();
        EscaleGestes.installer();
    }

    public static SoundEvent son(String s) {
        return SONS.get(s).get();
    }

    private static Map<PoiType, Metier> postes() {
        if (parPoste == null) {
            Map<PoiType, Metier> m = new IdentityHashMap<>();
            SITE.forEach((k, o) -> m.put(o.get(), k));
            parPoste = m;
        }
        return parPoste;
    }

    /** Which of the three outfits this villager of the Crescent wears (1 to 3), 0 for any other villager. */
    public static int variante(Villager v) {
        if (parType == null) {
            Map<VillagerType, Integer> m = new IdentityHashMap<>();
            for (int i = 0; i < 3; i++) {
                m.put(VARIANTES[i].get(), i + 1);
            }
            parType = m;
        }
        return parType.getOrDefault(v.getVillagerData().getType(), 0);
    }

    /** His trade of the Crescent, or null. */
    public static Metier metier(Villager v) {
        if (parMetier == null) {
            Map<VillagerProfession, Metier> m = new IdentityHashMap<>();
            METIERS.forEach((k, o) -> m.put(o.get(), k));
            parMetier = m;
        }
        return parMetier.get(v.getVillagerData().getProfession());
    }

    /** The highest rank, above Master: a bundle strapped with him before a departure (EscalePostes). */
    public static boolean grand(Villager v) {
        return v.getPersistentData().getBoolean("CroissantGrand");
    }

    public static void heriter(Villager a, Villager b, Villager child) {
        int va = variante(a), vb = variante(b);
        if (va > 0 && vb > 0) {
            int n = child.getRandom().nextInt(4);
            child.setVillagerData(new VillagerData(VARIANTES[(n < 2 ? va : n < 3 ? vb : 1 + child.getRandom().nextInt(3)) - 1].get(), VillagerProfession.NONE, 1));
        }
    }

    private static void bebe(BabyEntitySpawnEvent e) {
        if (!e.isCanceled() && e.getParentA() instanceof Villager a && e.getParentB() instanceof Villager b && e.getChild() instanceof Villager child && !child.level().isClientSide) {
            heriter(a, b, child);
        }
    }

    private static void conversion(LivingConversionEvent.Pre e) {
        if (e.getEntity() instanceof Villager v && e.getOutcome() == EntityType.ZOMBIE_VILLAGER && variante(v) > 0) {
            e.setCanceled(true);
        }
    }

    private static void tick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Villager v) || !(v.level() instanceof ServerLevel level) || variante(v) == 0) {
            return;
        }
        ValFamily.tick(v, level, (v.tickCount + v.getId()) % 80);
        int phase = (v.tickCount + v.getId()) % 20;
        if (phase == 7 && !EscaleGestes.occupe(v)) {
            ValSeat.consider(v, level);
        }
        if (v.isBaby()) {
            return;
        }
        EscaleGestes.tick(v, level);
        if (metier(v) == null && phase % 10 == 0) {
            ValCitizens.seek(v, level, POSTE, t -> postes().containsKey(t) ? METIERS.get(postes().get(t)).get() : null);
        }
    }

    /** One egg for the whole people: a grown traveller without a trade, in one of the three outfits. */
    public static final class Oeuf extends Item {
        Oeuf(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel level)) {
                return InteractionResult.SUCCESS;
            }
            BlockPos clicked = c.getClickedPos();
            Direction face = c.getClickedFace();
            BlockState st = level.getBlockState(clicked);
            BlockPos at = st.getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(face);
            ItemStack stack = c.getItemInHand();
            Villager v = EntityType.VILLAGER.spawn(level, stack, c.getPlayer(), at, MobSpawnType.SPAWN_EGG, true, !Objects.equals(clicked, at) && face == Direction.UP);
            if (v != null) {
                v.setVillagerData(new VillagerData(VARIANTES[level.random.nextInt(3)].get(), VillagerProfession.NONE, 1));
                if (c.getPlayer() == null || !c.getPlayer().getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.gameEvent(c.getPlayer(), GameEvent.ENTITY_PLACE, clicked);
            }
            return InteractionResult.CONSUME;
        }
    }
}
