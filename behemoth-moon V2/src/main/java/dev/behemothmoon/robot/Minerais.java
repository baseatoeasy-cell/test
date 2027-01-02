package dev.behemothmoon.robot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.alliances.NickelNoir;
import dev.behemothmoon.arsenal.Arsenal;
import dev.behemothmoon.camp.Tempering;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * v2.50.0 (Alexandre, 01/01/2027: the Create robot of AutonomRobotic must mine every ore there is, with every mod, in every dimension).
 * <p>The robot only knew the ores under Forge's tag, and could only dig through the stone of the Overworld and of the Nether: in the End, the
 * Aether, the Undergarden, on Behemoon... it was stopped before the first ore. Nothing is listed by hand here: it is read in the game itself,
 * once the world is open, with whatever mods there are.
 * <ul>
 * <li><b>Ores</b>: Forge's tag; the blocks named "ore"; what the ore veins of the world place and that gives a raw metal, a gem, a dust.</li>
 * <li><b>Rocks it may dig</b>: the stone every dimension is made of, what its surface is laid with, what the veins replace, the other rocks the
 * veins place (granite, tuff...), the rock an ore is named after. Never a block made by a player (bricks, polished stone...), never a machine.</li>
 * <li><b>What an ore gives</b>: itself, what drops from it, what that melts into: any of them shows the robot what to look for.</li>
 * </ul>
 * The robot asks through the mixins of {@code mixin/robot}; without AutonomRobotic none of this runs.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Minerais {

    private static final Logger LOG = LogUtils.getLogger();
    /** More rocks the robot may dig, and blocks it must never touch: for a datapack. */
    public static final TagKey<Block> CREUSE = BlockTags.create(BehemothMoon.id("robot_digs"));
    public static final TagKey<Block> INTERDIT = BlockTags.create(BehemothMoon.id("robot_never_digs"));

    private static volatile Set<Block> minerais = Set.of();
    private static volatile Set<Block> roches = Set.of();
    private static volatile Map<Item, Set<Block>> sources = Map.of();

    private Minerais() {
    }

    // ---- what the robot asks

    public static boolean minerai(BlockState s) {
        return minerais.contains(s.getBlock());
    }

    public static boolean roche(BlockState s) {
        return roches.contains(s.getBlock());
    }

    /** The ores that give this item (or that are it). */
    public static Set<Block> donnent(ItemStack s) {
        return s.isEmpty() ? Set.of() : sources.getOrDefault(s.getItem(), Set.of());
    }

    private static final int PIOCHE = 27, MODELE = 29;

    /** What a robot carries: its bag is 0 to 26, its pickaxe 27, its sample 29. */
    @Nullable
    private static IItemHandler sac(Entity robot) {
        try {
            return robot.getClass().getField("inventory").get(robot) instanceof IItemHandler h && h.getSlots() > MODELE ? h : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** How fast the robot digs this block (0: not with this pickaxe). */
    public static float vitesse(Mob robot, BlockPos at, float v) {
        IItemHandler sac = sac(robot);
        if (sac == null) {
            return v;
        }
        BlockState s = robot.level().getBlockState(at);
        ItemStack pioche = sac.getStackInSlot(PIOCHE);
        if (s.is(Alliances.MINERAI.get())) {
            return NickelNoir.assez(pioche) ? v : 0.0F;
        }
        BooleanProperty vu = cache(s);
        if (vu != null && !s.getValue(vu)) { // Occultism's iesnium hides in the netherrack: only its own pickaxes bring it out, any other spoils it
            if (!pioche.canPerformAction(ToolActions.PICKAXE_DIG) || !"occultism".equals(BuiltInRegistries.ITEM.getKey(pioche.getItem()).getNamespace())) {
                return 0.0F;
            }
            robot.level().setBlock(at, s.setValue(vu, true), Block.UPDATE_ALL);
            return v;
        }
        if (v <= 0.0F && (minerai(s) || roche(s)) && !s.is(BlockTags.MINEABLE_WITH_PICKAXE) && pioche.canPerformAction(ToolActions.PICKAXE_DIG) && pioche.getItem() instanceof TieredItem t
                && TierSortingRegistry.isCorrectTierForDrops(t.getTier(), s)) {
            return pioche.getDestroySpeed(Blocks.STONE.defaultBlockState()) / Math.max(0.1F, s.getDestroySpeed(robot.level(), at)) / 30.0F;
        }
        return v;
    }

    /** A block the robot's path refuses only because it is for a shovel, and that it digs all the same. */
    public static boolean alaPelle(Object chemin, BlockPos at) {
        try {
            if (robotDuChemin == null) {
                robotDuChemin = chemin.getClass().getDeclaredField("robot");
                robotDuChemin.setAccessible(true);
            }
            if (!(robotDuChemin.get(chemin) instanceof Mob robot) || !robot.level().isLoaded(at)) {
                return false;
            }
            Level w = robot.level();
            BlockState s = w.getBlockState(at);
            if (!(minerai(s) || roche(s)) || !s.requiresCorrectToolForDrops() || s.hasBlockEntity() || s.is(BlockTags.MINEABLE_WITH_PICKAXE) || !w.getFluidState(at).isEmpty()) {
                return false;
            }
            for (Direction d : Direction.values()) {
                if (!w.isLoaded(at.relative(d)) || !w.getFluidState(at.relative(d)).isEmpty()) {
                    return false;
                }
            }
            return vitesse(robot, at, 0.0F) > 0.0F;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** The robot's own planks in its way. */
    public static boolean planches(Object chemin, BlockPos at) {
        Mob robot = Chantier.robot(chemin);
        return robot != null && robot.level().isLoaded(at) && Chantier.enlevable(robot.level(), at);
    }

    @Nullable
    private static java.lang.reflect.Field robotDuChemin;

    @Nullable
    private static BooleanProperty cache(BlockState s) {
        return minerai(s) && "occultism".equals(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace()) && s.getBlock().getStateDefinition().getProperty("uncovered") instanceof BooleanProperty b ? b : null;
    }

    /**
     * The robot never touches a block that holds something. Powah's uraninite says that it does (every block of that mod does), and holds nothing:
     * it is looked at for real. Everything else the robot asks stays asked: a place it may touch, no liquid against it.
     */
    public static boolean permis(Mob robot, BlockPos at) {
        Level w = robot.level();
        BlockState s = w.getBlockState(at);
        if (Chantier.enlevable(w, at)) {
            return Chantier.permis(robot, at);
        }
        if (!s.hasBlockEntity() || !minerai(s) || w.getBlockEntity(at) != null || s.getDestroySpeed(w, at) < 0.0F || !s.getFluidState().isEmpty()) {
            return false;
        }
        for (Direction d : Direction.values()) {
            if (!w.isLoaded(at.relative(d)) || !w.getFluidState(at.relative(d)).isEmpty()) {
                return false;
            }
        }
        try {
            if (permitted == null) {
                for (Method m : Class.forName("fr.behemoon.robotics.behavior.RobotWork").getMethods()) {
                    if (m.getName().equals("permitted") && m.getParameterCount() == 2) {
                        permitted = m;
                    }
                }
            }
            return permitted != null && Boolean.TRUE.equals(permitted.invoke(null, robot, at));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    @Nullable
    private static Method permitted;

    /** The Aether's gravitite flies away as soon as nothing is above it: the robot that is digging it out catches it. */
    @SubscribeEvent
    public static void envol(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel w) || minerais.isEmpty() || !"aether:floating_block".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType())))) {
            return;
        }
        BlockState s = NbtUtils.readBlockState(w.holderLookup(Registries.BLOCK), e.getEntity().saveWithoutId(new CompoundTag()).getCompound("BlockState"));
        if (!minerai(s)) {
            return;
        }
        for (Mob robot : w.getEntitiesOfClass(Mob.class, e.getEntity().getBoundingBox().inflate(6.0D), m -> "behemoon_robotics:create_robot".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(m.getType()))))) {
            IItemHandler sac = sac(robot);
            if (sac == null || !donnent(sac.getStackInSlot(MODELE)).contains(s.getBlock()) || sac.getStackInSlot(PIOCHE).isEmpty()) {
                continue;
            }
            for (ItemStack x : Block.getDrops(s, w, e.getEntity().blockPosition(), null, robot, sac.getStackInSlot(PIOCHE))) {
                ItemStack reste = x;
                for (int k = 0; k < PIOCHE && !reste.isEmpty(); k++) {
                    reste = sac.insertItem(k, reste, false);
                }
                if (!reste.isEmpty()) {
                    robot.spawnAtLocation(reste);
                }
            }
            e.setCanceled(true);
            return;
        }
    }

    public static Set<Block> minerais() {
        return minerais;
    }

    public static Set<Block> roches() {
        return roches;
    }

    // ---- reading the game

    @SubscribeEvent
    public static void ouvert(ServerStartedEvent e) {
        if (ModList.get().isLoaded("behemoon_robotics")) {
            lis(e.getServer());
        }
    }

    @SubscribeEvent
    public static void ferme(ServerStoppedEvent e) {
        minerais = Set.of();
        roches = Set.of();
        sources = Map.of();
    }

    @SubscribeEvent
    public static void recharge(OnDatapackSyncEvent e) {
        if (!ModList.get().isLoaded("behemoon_robotics")) {
            return;
        }
        if (e.getPlayer() == null) {
            lis(e.getPlayerList().getServer());
            e.getPlayerList().getPlayers().forEach(Minerais::envoie);
        } else {
            envoie(e.getPlayer());
        }
    }

    public static void lis(MinecraftServer server) {
        long debut = System.nanoTime();
        RegistryAccess r = server.registryAccess();
        Set<Block> places = new LinkedHashSet<>(), pierre = new LinkedHashSet<>();
        // 1. the veins of every dimension: what they place, and in what
        Set<String> vues = new HashSet<>();
        for (ConfiguredFeature<?, ?> f : r.registryOrThrow(Registries.CONFIGURED_FEATURE)) {
            if (f.config() instanceof OreConfiguration ore) {
                for (OreConfiguration.TargetBlockState t : ore.targetStates) {
                    places.add(t.state.getBlock());
                    cible(t.target, pierre, vues);
                }
            }
        }
        // 2. what every dimension is made of, and laid with
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, r);
        for (NoiseGeneratorSettings n : r.registryOrThrow(Registries.NOISE_SETTINGS)) {
            pierre.add(n.defaultBlock().getBlock());
            try {
                NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops, n).result().ifPresent(j -> noms(j, pierre));
            } catch (RuntimeException x) {
                LOG.debug("surface not read", x);
            }
        }
        for (TagKey<Block> t : List.of(BlockTags.BASE_STONE_OVERWORLD, BlockTags.BASE_STONE_NETHER, BlockTags.DIRT, BlockTags.STONE_ORE_REPLACEABLES, BlockTags.DEEPSLATE_ORE_REPLACEABLES,
                BlockTags.NETHER_CARVER_REPLACEABLES, Tags.Blocks.STONE, Tags.Blocks.END_STONES, Tags.Blocks.NETHERRACK, Tags.Blocks.SAND, Tags.Blocks.GRAVEL)) {
            tag(t, pierre);
        }
        pierre.addAll(List.of(Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.DRIPSTONE_BLOCK));
        // 3. the ores
        ServerLevel w = server.overworld();
        Set<Block> trouves = new LinkedHashSet<>();
        Map<Block, Set<Item>> butin = new HashMap<>();
        for (Block b : BuiltInRegistries.BLOCK) {
            BlockState s = b.defaultBlockState();
            boolean connu = s.is(Tags.Blocks.ORES), nomme = nomme(b), place = places.contains(b);
            if (!connu && !nomme && !place || b instanceof LiquidBlock || s.isAir() || s.is(INTERDIT)) {
                continue;
            }
            Set<Item> donne = butin(w, s);
            boolean precieux = donne.stream().map(ItemStack::new).anyMatch(Minerais::precieux);
            if (connu || (nomme || place && precieux) && minable(b)) {
                trouves.add(b);
                butin.put(b, donne);
            }
        }
        // 4. the rocks: also the other rocks of the veins, and the one an ore is named after (galena_iron_ore is in galena)
        pierre.addAll(places);
        trouves.forEach(b -> hote(b, pierre));
        Set<Block> creuse = new LinkedHashSet<>();
        for (Block b : pierre) {
            if (!trouves.contains(b) && minable(b) && naturelle(b)) {
                creuse.add(b);
            }
        }
        tag(CREUSE, creuse);
        creuse.removeIf(b -> b.defaultBlockState().is(INTERDIT) || b.defaultBlockState().hasBlockEntity());
        // 5. what shows the robot which ore to look for
        Map<Item, Set<Block>> de = new HashMap<>();
        for (Block b : trouves) {
            Set<Item> signes = new LinkedHashSet<>(butin.getOrDefault(b, Set.of()));
            signes.add(b.asItem());
            for (Item i : List.copyOf(signes)) {
                fond(server, i, signes);
            }
            for (Item i : signes) {
                if (i != Items.AIR && !(Block.byItem(i) != b && creuse.contains(Block.byItem(i)))) {
                    de.computeIfAbsent(i, k -> new HashSet<>()).add(b);
                }
            }
        }
        minerais = Set.copyOf(trouves);
        roches = Set.copyOf(creuse);
        sources = Map.copyOf(de);
        LOG.info("[Behemoth Moon] robot: {} ores, {} rocks it may dig, {} items that show an ore ({} ms)", trouves.size(), creuse.size(), de.size(), (System.nanoTime() - debut) / 1_000_000L);
    }

    /** "..._ore", or "ore" among its words: uraninite_ore_poor, ore_coal. */
    private static boolean nomme(Block b) {
        List<String> mots = mots(b);
        return (mots.contains("ore") || mots.contains("ores")) && naturelle(b) && !mots.contains("raw") && !mots.contains("reinforced");
    }

    private static List<String> mots(Block b) {
        return List.of(BuiltInRegistries.BLOCK.getKey(b).getPath().split("[_/.]"));
    }

    private static final Set<String> FABRIQUE = Set.of("brick", "bricks", "polished", "tile", "tiles", "chiseled", "cut", "smooth", "pillar", "planks", "slab", "stairs", "wall", "cobblestone",
            "cobbled", "carved", "engraved", "lamp", "lantern", "glass", "door", "fence", "column", "machine", "generator", "core", "spawner", "seed", "seeds", "crop", "pedestal", "button", "sample", "concrete", "wool");

    /** Not worked by hand: its name has none of the words of what is built. */
    private static boolean naturelle(Block b) {
        return mots(b).stream().noneMatch(FABRIQUE::contains) || b == Blocks.BASALT;
    }

    /** A whole block that can be dug, and that holds nothing. */
    private static boolean minable(Block b) {
        BlockState s = b.defaultBlockState();
        try {
            return !s.isAir() && !(b instanceof LiquidBlock) && !(b instanceof EntityBlock) && !(b instanceof InfestedBlock) && b.defaultDestroyTime() >= 0.0F && s.getFluidState().isEmpty()
                    && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean precieux(ItemStack s) {
        return s.is(Tags.Items.RAW_MATERIALS) || s.is(Tags.Items.GEMS) || s.is(Tags.Items.DUSTS) || s.is(Tags.Items.INGOTS) || s.is(Tags.Items.NUGGETS) || s.is(Tags.Items.ORES);
    }

    private static void tag(TagKey<Block> t, Set<Block> dans) {
        BuiltInRegistries.BLOCK.getTag(t).ifPresent(l -> l.forEach(h -> dans.add(h.value())));
    }

    /** What a vein replaces: read in its own words (a block, a state, a tag), or else tried on every block. */
    private static void cible(RuleTest t, Set<Block> dans, Set<String> vues) {
        JsonElement j;
        try {
            j = RuleTest.CODEC.encodeStart(JsonOps.INSTANCE, t).result().orElse(null);
        } catch (RuntimeException e) {
            j = null;
        }
        if (j instanceof JsonObject o) {
            if (!vues.add(o.toString())) {
                return;
            }
            if (o.has("tag") && o.get("tag").isJsonPrimitive()) {
                ResourceLocation id = ResourceLocation.tryParse(o.get("tag").getAsString());
                if (id != null) {
                    tag(BlockTags.create(id), dans);
                }
                return;
            }
            if (o.has("block") && o.get("block").isJsonPrimitive()) {
                bloc(o.get("block").getAsString(), dans);
                return;
            }
            if (o.has("block_state")) {
                noms(o, dans);
                return;
            }
        }
        RandomSource h = RandomSource.create(1);
        for (Block b : BuiltInRegistries.BLOCK) {
            try {
                if (t.test(b.defaultBlockState(), h)) {
                    dans.add(b);
                }
            } catch (RuntimeException e) {
                return;
            }
        }
    }

    private static void bloc(String nom, Set<Block> dans) {
        ResourceLocation id = ResourceLocation.tryParse(nom);
        if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
            dans.add(BuiltInRegistries.BLOCK.get(id));
        }
    }

    /** Every block state written in there. */
    private static void noms(JsonElement j, Set<Block> dans) {
        if (j instanceof JsonObject o) {
            if (o.has("Name") && o.get("Name").isJsonPrimitive()) {
                bloc(o.get("Name").getAsString(), dans);
            }
            o.entrySet().forEach(x -> noms(x.getValue(), dans));
        } else if (j instanceof JsonArray a) {
            a.forEach(x -> noms(x, dans));
        }
    }

    /** galena_iron_ore: galena, of the same mod or of the game. */
    private static void hote(Block b, Set<Block> dans) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
        for (String nom = id.getPath(); nom.contains("_"); ) {
            nom = nom.substring(0, nom.lastIndexOf('_'));
            for (String mod : List.of(id.getNamespace(), "minecraft")) {
                ResourceLocation x = new ResourceLocation(mod, nom);
                if (BuiltInRegistries.BLOCK.containsKey(x) && !nom.endsWith("ore")) {
                    Block h = BuiltInRegistries.BLOCK.get(x);
                    if (minable(h) && h.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE) && !h.defaultBlockState().is(Tags.Blocks.STORAGE_BLOCKS)) {
                        dans.add(h);
                        return;
                    }
                }
            }
        }
    }

    /** What drops from it, for a good pickaxe: what comes at least every other time. */
    private static Set<Item> butin(ServerLevel w, BlockState s) {
        Map<Item, Integer> n = new HashMap<>();
        ItemStack pioche = s.is(Alliances.MINERAI.get()) ? Tempering.temper(Arsenal.objet("heliorite_pickaxe").getDefaultInstance(), NickelNoir.RANG) : new ItemStack(Items.NETHERITE_PICKAXE);
        if (s.getBlock().getStateDefinition().getProperty("uncovered") instanceof BooleanProperty b) {
            s = s.setValue(b, true);
        }
        try {
            for (int k = 0; k < 6; k++) {
                Set<Item> fois = new HashSet<>();
                Block.getDrops(s, w, BlockPos.ZERO, null, null, pioche).forEach(x -> fois.add(x.getItem()));
                fois.forEach(i -> n.merge(i, 1, Integer::sum));
            }
        } catch (RuntimeException e) {
            LOG.debug("drops of {} not read", s, e);
        }
        Set<Item> l = new LinkedHashSet<>();
        n.forEach((i, k) -> {
            if (k >= 3 && i != Items.AIR) {
                l.add(i);
            }
        });
        return l;
    }

    private static void fond(MinecraftServer server, Item i, Set<Item> dans) {
        try {
            server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(new ItemStack(i)), server.overworld())
                    .ifPresent(x -> dans.add(x.getResultItem(server.registryAccess()).getItem()));
        } catch (RuntimeException e) {
            LOG.debug("smelting of {} not read", i, e);
        }
    }

    // ---- the players of a server must know the same things: the robot's screen asks on their side too

    private static void envoie(ServerPlayer p) {
        BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Liste(nombres(minerais, BuiltInRegistries.BLOCK::getId), nombres(sources.keySet(), BuiltInRegistries.ITEM::getId)));
    }

    private static <T> int[] nombres(Collection<T> l, java.util.function.ToIntFunction<T> id) {
        return l.stream().mapToInt(id).toArray();
    }

    /** Server -> client: the ores, and the items that show one. */
    public record Liste(int[] blocs, int[] objets) {

        public static void encode(Liste m, FriendlyByteBuf b) {
            b.writeVarIntArray(m.blocs);
            b.writeVarIntArray(m.objets);
        }

        public static Liste decode(FriendlyByteBuf b) {
            return new Liste(b.readVarIntArray(), b.readVarIntArray());
        }

        public static void handle(Liste m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                if (net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() != null) {
                    return; // alone in the world, or host: it is all there already
                }
                Set<Block> l = new HashSet<>();
                for (int k : m.blocs) {
                    l.add(BuiltInRegistries.BLOCK.byId(k));
                }
                Map<Item, Set<Block>> d = new HashMap<>();
                for (int k : m.objets) {
                    d.put(BuiltInRegistries.ITEM.byId(k), Set.of(Blocks.STONE)); // (only that there is one)
                }
                minerais = Set.copyOf(l);
                sources = Map.copyOf(d);
            });
            c.get().setPacketHandled(true);
        }
    }

    // ---- /behemothmoon minerais: the whole list, for the whole modpack

    public static List<String> rapport(MinecraftServer server) {
        if (minerais.isEmpty()) {
            lis(server);
        }
        List<String> l = new java.util.ArrayList<>();
        Map<String, Set<String>> parMod = new java.util.TreeMap<>();
        minerais.forEach(b -> parMod.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(b).getNamespace(), k -> new TreeSet<>()).add(BuiltInRegistries.BLOCK.getKey(b).getPath()));
        l.add("ORES the robot mines: " + minerais.size());
        parMod.forEach((m, n) -> l.add("  " + m + " (" + n.size() + "): " + String.join(", ", n)));
        Map<String, Set<String>> r = new java.util.TreeMap<>();
        roches.forEach(b -> r.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(b).getNamespace(), k -> new TreeSet<>()).add(BuiltInRegistries.BLOCK.getKey(b).getPath()));
        l.add("ROCKS it digs to reach them: " + roches.size());
        r.forEach((m, n) -> l.add("  " + m + " (" + n.size() + "): " + String.join(", ", n)));
        return l;
    }
}
