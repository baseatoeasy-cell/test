package dev.behemothmoon.val;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import net.minecraft.world.entity.schedule.ScheduleBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * v2.32.0 - the Séléniens are true villagers (ChatGPT's Val V4): their VillagerType gives the looks (3 skins × 3
 * outfits), their profession the trade, and the game's own brain does the rest: claiming a post, working, restocking,
 * trading, sleeping in a bed, gossiping, making children. Kept apart from the Overworld's villagers: the twelve Val
 * posts are not "acquirable" job sites (an ordinary villager never looks for them), a Sélénien claims a free Val post
 * himself (within 48 blocks, reachable: the trade is his at once, he walks to it at work time) and lets go of any other. Children take a parent's skin and any outfit. A Sélénien killed by a zombie does
 * not rise as a zombie villager. One generic egg for now; the villages come later.
 */
public final class ValCitizens {

    private static final DeferredRegister<VillagerType> TYPES = DeferredRegister.create(Registries.VILLAGER_TYPE, BehemothMoon.MOD_ID);
    private static final DeferredRegister<PoiType> SITES = DeferredRegister.create(ForgeRegistries.POI_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<VillagerProfession> TRADES = DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<Schedule> SCHEDULES = DeferredRegister.create(ForgeRegistries.SCHEDULES, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    public static final Map<ValBrain.Job, RegistryObject<VillagerProfession>> JOBS = new EnumMap<>(ValBrain.Job.class);
    public static final Map<ValBrain.Job, RegistryObject<PoiType>> POSTS = new EnumMap<>(ValBrain.Job.class);
    public static final Map<ValLife.Look, RegistryObject<VillagerType>> LOOKS = new LinkedHashMap<>();
    /** The astronome watches the sky: asleep by day, at his telescope by night. */
    public static final RegistryObject<Schedule> NIGHT = SCHEDULES.register("val_astronome", () -> new ScheduleBuilder(new Schedule())
            .changeActivityAt(10, Activity.IDLE).changeActivityAt(1000, Activity.REST).changeActivityAt(9000, Activity.MEET)
            .changeActivityAt(11000, Activity.IDLE).changeActivityAt(13000, Activity.WORK).changeActivityAt(23000, Activity.IDLE).build());
    public static final RegistryObject<Item> EGG = ITEMS.register("selenien_spawn_egg", () -> new Egg(new Item.Properties()));

    private static Map<VillagerType, ValLife.Look> byType;
    private static Map<VillagerProfession, ValBrain.Job> byProfession;
    private static Set<PoiType> valPosts;
    private static final Predicate<Holder<PoiType>> VAL_POST = h -> posts().contains(h.value());
    private static final Map<Villager, Long> NEXT_SEARCH = new WeakHashMap<>();

    static {
        for (int i = 0; i < 9; i++) {
            ValLife.Look look = new ValLife.Look(i % 3, i / 3);
            String key = "selenien_" + look.suffix();
            LOOKS.put(look, TYPES.register(key, () -> new VillagerType(key)));
        }
        for (ValStations.Desk d : ValStations.ALL) {
            String key = d.job().id();
            RegistryObject<PoiType> poi = SITES.register(key, () -> new PoiType(ImmutableSet.copyOf(station(d).getStateDefinition().getPossibleStates()), 1, 1));
            POSTS.put(d.job(), poi);
            JOBS.put(d.job(), TRADES.register(key, () -> new VillagerProfession(key, h -> h.value() == poi.get(), h -> h.value() == poi.get(),
                    ImmutableSet.of(), ImmutableSet.of(), net.minecraft.sounds.SoundEvents.EMPTY)));
        }
    }

    private static Block station(ValStations.Desk d) {
        Block b = ForgeRegistries.BLOCKS.getValue(BehemothMoon.id(d.block()));
        if (b == null || b == net.minecraft.world.level.block.Blocks.AIR) {
            throw new IllegalStateException("Val post block missing: " + d.block());
        }
        return b;
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        SITES.register(modBus);
        TRADES.register(modBus);
        SCHEDULES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ValCitizens::setup);
        MinecraftForge.EVENT_BUS.addListener(ValCitizens::baby);
        MinecraftForge.EVENT_BUS.addListener(ValCitizens::conversion);
        MinecraftForge.EVENT_BUS.addListener(ValCitizens::tick);
        ValMarket.install(modBus);
    }

    private static Set<PoiType> posts() {
        if (valPosts == null) {
            Set<PoiType> s = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            POSTS.values().forEach(o -> s.add(o.get()));
            valPosts = s;
        }
        return valPosts;
    }

    /** The Sélénien's looks, or null for any other villager. */
    public static ValLife.Look look(Villager v) {
        if (byType == null) {
            Map<VillagerType, ValLife.Look> m = new IdentityHashMap<>();
            LOOKS.forEach((k, o) -> m.put(o.get(), k));
            byType = m;
        }
        return byType.get(v.getVillagerData().getType());
    }

    /** His Val trade, or null. */
    public static ValBrain.Job job(Villager v) {
        if (byProfession == null) {
            Map<VillagerProfession, ValBrain.Job> m = new IdentityHashMap<>();
            JOBS.forEach((k, o) -> m.put(o.get(), k));
            byProfession = m;
        }
        return byProfession.get(v.getVillagerData().getProfession());
    }

    public static boolean inheritIfBoth(Villager a, Villager b, Villager child) {
        ValLife.Look ma = look(a), mb = look(b);
        if (ma == null || mb == null) {
            return false;
        }
        ValLife.Look next = ValLife.Look.inherit(ma, mb, child.getRandom().nextBoolean(), child.getRandom().nextInt(3));
        child.setVillagerData(new VillagerData(LOOKS.get(next).get(), VillagerProfession.NONE, 1));
        return true;
    }

    private static void baby(BabyEntitySpawnEvent event) {
        if (!event.isCanceled() && event.getParentA() instanceof Villager a && event.getParentB() instanceof Villager b
                && event.getChild() instanceof Villager child && !child.level().isClientSide) {
            inheritIfBoth(a, b, child);
        }
    }

    private static void conversion(LivingConversionEvent.Pre event) {
        if (event.getEntity() instanceof Villager v && event.getOutcome() == EntityType.ZOMBIE_VILLAGER && look(v) != null) {
            event.setCanceled(true);
        }
    }

    private static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager v) || v.level().isClientSide || look(v) == null) {
            return;
        }
        ValBrain.Job job = job(v);
        ValFamily.tick(v, (ServerLevel) v.level(), (v.tickCount + v.getId()) % 80);
        int phase = (v.tickCount + v.getId()) % 20;
        if (phase == 7) {
            ValSeat.consider(v, (ServerLevel) v.level()); // v2.34.0 - a stool to sit on
        }
        if (job != null) {
            ValWork.tick(v, job);
            if (phase == 0) {
                Schedule wanted = job == ValBrain.Job.ASTRONOME ? NIGHT.get() : Schedule.VILLAGER_DEFAULT;
                if (!v.isBaby() && v.getBrain().getSchedule() != wanted) {
                    v.getBrain().setSchedule(wanted);
                }
            }
        } else if (!v.isBaby() && phase % 10 == 0) {
            seek(v, (ServerLevel) v.level(), VAL_POST, t -> {
                ValBrain.Job j = jobOf(t);
                return j == null ? null : JOBS.get(j).get();
            });
        }
    }

    /** A Sélénien without a trade: lets go of any Overworld post, and claims the nearest free Val post he can reach. */
    public static void seek(Villager v, ServerLevel level, Predicate<Holder<PoiType>> mine, java.util.function.Function<PoiType, VillagerProfession> trade) {
        Brain<Villager> b = v.getBrain();
        VillagerProfession prof = v.getVillagerData().getProfession();
        if (prof == VillagerProfession.NITWIT) {
            return;
        }
        if (prof != VillagerProfession.NONE) {
            // an Overworld trade taken before he could be stopped: given back, as long as he never traded
            if (v.getVillagerXp() == 0 && v.getVillagerData().getLevel() <= 1) {
                b.getMemory(MemoryModuleType.JOB_SITE).ifPresent(gp -> release(level, gp));
                b.eraseMemory(MemoryModuleType.JOB_SITE);
                v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.NONE));
                v.refreshBrain(level);
            }
            return;
        }
        Optional<GlobalPos> potential = b.getMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
        if (potential.isPresent()) {
            if (!isPost(level, potential.get(), mine)) {
                release(level, potential.get());
                b.eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            } else {
                return;
            }
        }
        if (b.hasMemoryValue(MemoryModuleType.JOB_SITE)) {
            return;
        }
        long now = level.getGameTime();
        Long next = NEXT_SEARCH.get(v);
        if (next != null && now < next) {
            return;
        }
        NEXT_SEARCH.put(v, now + 40 + v.getRandom().nextInt(20));
        PoiManager poi = level.getPoiManager();
        // v2.34.0 - the five nearest free posts in turn, not the nearest alone (Alexandre, 19/12: many Séléniens around
        // several counters, only some took the trade - an unreachable nearest post held the others back for good)
        BlockPos me = v.blockPosition();
        List<BlockPos> free = poi.findAll(mine, p -> true, me, 48, PoiManager.Occupancy.HAS_SPACE)
                .map(BlockPos::immutable).sorted(java.util.Comparator.comparingDouble(p -> p.distSqr(me))).limit(5).toList();
        if (free.isEmpty()) {
            return;
        }
        BlockPos at = null;
        for (BlockPos p : free) {
            Path path = v.getNavigation().createPath(p, 2);
            if (path != null && path.canReach()) {
                at = p;
                break;
            }
        }
        if (at == null) {
            NEXT_SEARCH.put(v, now + 200 + v.getRandom().nextInt(100));
            return;
        }
        VillagerProfession job = poi.getType(at).map(h -> trade.apply(h.value())).orElse(null);
        BlockPos post = at;
        if (job == null || poi.take(mine, (h, p) -> p.equals(post), post, 1).isEmpty()) {
            return;
        }
        // The game's own path (a "potential" site, then the trade on arrival) is unusable here: an unemployed villager's
        // check of that site only accepts the Overworld's job sites, and drops it (keeping its ticket) the moment he
        // comes within 16 blocks. So the post is his at once: his trade, then he walks to it at work time.
        b.setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), at));
        v.setVillagerData(v.getVillagerData().setProfession(job));
        v.refreshBrain(level);
        level.broadcastEntityEvent(v, (byte) 14);
    }

    private static ValBrain.Job jobOf(PoiType type) {
        for (var e : POSTS.entrySet()) {
            if (e.getValue().get() == type) {
                return e.getKey();
            }
        }
        return null;
    }

    private static boolean isPost(ServerLevel level, GlobalPos gp, Predicate<Holder<PoiType>> mine) {
        ServerLevel l = level.getServer().getLevel(gp.dimension());
        return l != null && l.getPoiManager().getType(gp.pos()).map(mine::test).orElse(false);
    }

    private static void release(ServerLevel level, GlobalPos gp) {
        ServerLevel l = level.getServer().getLevel(gp.dimension());
        if (l != null) {
            l.getPoiManager().release(gp.pos());
        }
    }

    /** The bread of Ilun feeds villagers as bread does (4 points): they pick it up, eat it and breed with it. */
    /**
     * Food of Béhémoon feeds villagers (bread of Ilun as bread, 4 points; the rest by its nourishment): they pick it up
     * and eat it. Only it counts for the Séléniens' children (ValFamily).
     */
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Map<Item, Integer> extra = ValFamily.food();
            if (extra.isEmpty()) {
                return;
            }
            try {
                for (var f : Villager.class.getDeclaredFields()) {
                    if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    f.setAccessible(true);
                    Object value = f.get(null);
                    if (value instanceof Map<?, ?> m && m.containsKey(Items.BREAD)) {
                        @SuppressWarnings("unchecked") Map<Item, Integer> food = (Map<Item, Integer>) m;
                        Map<Item, Integer> all = new java.util.LinkedHashMap<>(food);
                        extra.forEach(all::putIfAbsent);
                        patch(f, ImmutableMap.copyOf(all));
                    } else if (value instanceof Set<?> s && s.contains(Items.BREAD)) {
                        @SuppressWarnings("unchecked") Set<Item> wanted = (Set<Item>) s;
                        patch(f, ImmutableSet.<Item>builder().addAll(wanted).addAll(extra.keySet()).build());
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                BehemothMoon.LOGGER.warn("Behemoth Moon: the food of Béhémoon could not be made villager food", e);
            }
        });
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static void patch(java.lang.reflect.Field f, Object value) throws ReflectiveOperationException {
        var u = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        u.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) u.get(null);
        unsafe.putObject(unsafe.staticFieldBase(f), unsafe.staticFieldOffset(f), value);
    }

    /** One generic egg: a grown Sélénien without a trade, of any of the nine looks. */
    public static class Egg extends Item {
        public Egg(Properties p) {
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
                ValLife.Look look = new ValLife.Look(level.random.nextInt(3), level.random.nextInt(3));
                v.setVillagerData(new VillagerData(LOOKS.get(look).get(), VillagerProfession.NONE, 1));
                if (c.getPlayer() == null || !c.getPlayer().getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.gameEvent(c.getPlayer(), GameEvent.ENTITY_PLACE, clicked);
            }
            return InteractionResult.CONSUME;
        }
    }

    private ValCitizens() {
    }
}
