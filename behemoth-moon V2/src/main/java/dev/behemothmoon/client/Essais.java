package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * v2.45.0 - the links with the other mods, really used (Alexandre, 28/12: "you did run it on your side, with the mods installed?"): seeds
 * infused, planted, grown, harvested and crafted; Create's press, deployer, spout, wheels and fan; Mekanism's machines; the inscriber; Ars
 * Nouveau's apparatus; Draconic Evolution's fusion; bees born, turned, bred, their combs spun; models taught by hand, simulated and
 * fabricated; pots; gems set. Each trial builds its own machines in the world, waits, and says PASS or FAIL. Test code only.
 */
final class Essais {

    /** One trial: what it builds, what it waits for (each tick), what it says. */
    private record Essai(String nom, int max, Runnable debut, BooleanSupplier fini, Supplier<String> dire) {
    }

    private static final List<Essai> FILE = new ArrayList<>();
    private static final Map<Essai, Integer> COURS = new LinkedHashMap<>();
    private static int rates, reussis;
    private static ServerLevel w;
    private static ServerPlayer p;
    private static BlockPos o;

    private Essais() {
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        SkyShots.STEPS.add(mc -> {
            mc.options.hideGui = false;
            return 2;
        });
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
            o = new BlockPos(x, y, z);
            SkyShots.survive239(p);
            p.setExperienceLevels(100);
            for (BlockPos b : BlockPos.betweenClosed(x - 34, y - 4, z - 6, x + 34, y + 14, z + 62)) {
                w.setBlock(b, b.getY() < y ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
            w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(120)).forEach(Entity::discard);
            w.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
            for (int i = -30; i <= 30; i += 10) {
                for (int k = 0; k < 60; k += 10) {
                    w.setBlock(o.offset(i, 7, k), Blocks.SEA_LANTERN.defaultBlockState(), 2);
                }
            }
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(w).withPosition(Vec3.atCenterOf(o)).withSuppressedOutput(),
                    "fillbiome ~-30 ~-2 ~ ~30 ~6 ~10 behemothmoon:selenian_vale");
            SkyShots.log("q248 biome " + w.getBiome(o.offset(0, 0, 4)).unwrapKey().map(k -> k.location().toString()).orElse("?"));
            SkyShots.look(server, new Vec3(x + 0.5, y + 6, z - 5), new Vec3(x + 0.5, y, z + 14));
        }, 40);
        boolean tout = part.equals("q248a");
        SkyShots.say239(server, q -> {
            try {
                if (part.contains("graines") || tout) {
                    graines();
                }
                if (part.contains("create") || tout) {
                    create();
                }
                if (part.contains("machines") || tout) {
                    mekanism();
                    ae2();
                    ars();
                    draconic();
                }
                if (part.contains("abeilles") || tout) {
                    abeilles();
                }
                if (part.contains("modeles") || tout) {
                    modeles();
                    pots();
                    gemmes();
                    cartes();
                }
            } catch (RuntimeException | LinkageError e) {
                SkyShots.log("q248 FAIL while preparing: " + e + " at " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : ""));
            }
            SkyShots.log("q248 trials: " + FILE.size());
            MinecraftForge.EVENT_BUS.addListener(Essais::tick);
        }, 20);
        for (int i = 0; i < 90; i++) {
            final int k = i;
            SkyShots.STEPS.add(mc -> {
                if (k % 6 == 2 && (!FILE.isEmpty() || !COURS.isEmpty())) {
                    return SkyShots.shot(mc, "scarlet_q248_vue_" + k);
                }
                return FILE.isEmpty() && COURS.isEmpty() ? 1 : 100;
            });
        }
        SkyShots.say239(server, q -> {
            COURS.keySet().forEach(e -> SkyShots.log("q248 UNFINISHED " + e.nom + ": " + e.dire.get()));
            FILE.forEach(e -> SkyShots.log("q248 NOT BEGUN " + e.nom));
            SkyShots.log("q248 result: " + reussis + " passed, " + rates + " failed, " + (COURS.size() + FILE.size()) + " left");
        }, 4);
    }

    /** Eight at a time. */
    private static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        while (COURS.size() < 8 && !FILE.isEmpty()) {
            Essai x = FILE.remove(0);
            try {
                x.debut.run();
                COURS.put(x, 0);
            } catch (RuntimeException | LinkageError t) {
                fin(x, false, t + " at " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
            }
        }
        for (Essai x : new ArrayList<>(COURS.keySet())) {
            int n = COURS.merge(x, 1, Integer::sum);
            try {
                if (x.fini.getAsBoolean()) {
                    COURS.remove(x);
                    fin(x, true, x.dire.get() + " (" + n + " ticks)");
                } else if (n > x.max) {
                    COURS.remove(x);
                    fin(x, false, x.dire.get() + " after " + n + " ticks");
                }
            } catch (RuntimeException | LinkageError t) {
                COURS.remove(x);
                fin(x, false, t + " at " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
            }
        }
    }

    private static void fin(Essai x, boolean ok, String quoi) {
        if (ok) {
            reussis++;
        } else {
            rates++;
        }
        SkyShots.log("q248 " + (ok ? "PASS " : "FAIL ") + x.nom + ": " + quoi);
    }

    private static void essai(String nom, int max, Runnable debut, BooleanSupplier fini, Supplier<String> dire) {
        FILE.add(new Essai(nom, max, debut, fini, dire));
    }

    /** Said at once: no waiting. */
    private static void sur(String nom, Supplier<String> quoi, java.util.function.Predicate<String> bon) {
        String[] r = {""};
        essai(nom, 1, () -> r[0] = quoi.get(), () -> bon.test(r[0]), () -> r[0]);
    }

    // ------------------------------------------------------------------ tools

    static ResourceLocation rl(String id) {
        return new ResourceLocation(id.contains(":") ? id : BehemothMoon.MOD_ID + ":" + id);
    }

    static ItemStack it(String id, int n) {
        Item i = ForgeRegistries.ITEMS.getValue(rl(id));
        if (i == null || i == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("no item " + id);
        }
        return new ItemStack(i, n);
    }

    static ItemStack it(String id) {
        return it(id, 1);
    }

    static BlockState bloc(String id, String... props) {
        Block b = ForgeRegistries.BLOCKS.getValue(rl(id));
        if (b == null || b == Blocks.AIR) {
            throw new IllegalStateException("no block " + id);
        }
        BlockState s = b.defaultBlockState();
        for (int i = 0; i < props.length; i += 2) {
            s = avec(s, s.getBlock().getStateDefinition().getProperty(props[i]), props[i + 1]);
        }
        return s;
    }

    private static <T extends Comparable<T>> BlockState avec(BlockState s, Property<T> q, String v) {
        return q == null ? s : s.setValue(q, q.getValue(v).orElseThrow());
    }

    static BlockPos poser(BlockPos at, BlockState s) {
        w.setBlock(at, s, 3);
        return at;
    }

    static IItemHandler cases(BlockPos at, Direction d) {
        BlockEntity b = w.getBlockEntity(at);
        return b == null ? null : b.getCapability(ForgeCapabilities.ITEM_HANDLER, d).orElse(null);
    }

    static ItemStack mettre(BlockPos at, Direction d, ItemStack s) {
        IItemHandler h = cases(at, d);
        if (h == null) {
            throw new IllegalStateException("no place for things at " + w.getBlockState(at));
        }
        for (int i = 0; i < h.getSlots() && !s.isEmpty(); i++) {
            s = h.insertItem(i, s, false);
        }
        return s;
    }

    static ItemStack voir(BlockPos at, Direction d, int slot) {
        IItemHandler h = cases(at, d);
        return h == null || slot >= h.getSlots() ? ItemStack.EMPTY : h.getStackInSlot(slot);
    }

    static ItemStack chercher(BlockPos at, Item quoi) {
        BlockEntity b = w.getBlockEntity(at);
        for (Direction d : new Direction[]{null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.EAST}) {
            IItemHandler h = b == null ? null : b.getCapability(ForgeCapabilities.ITEM_HANDLER, d).orElse(null);
            for (int i = 0; h != null && i < h.getSlots(); i++) {
                if (h.getStackInSlot(i).is(quoi)) {
                    return h.getStackInSlot(i);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @SuppressWarnings("unchecked")
    static void avance(BlockPos at, int n) {
        BlockEntity b = w.getBlockEntity(at);
        BlockState s = w.getBlockState(at);
        if (b != null) {
            var t = (BlockEntityTicker<BlockEntity>) s.getTicker(w, (BlockEntityType<BlockEntity>) b.getType());
            for (int i = 0; i < n && t != null && !b.isRemoved(); i++) {
                t.tick(w, at, w.getBlockState(at), b);
            }
        }
    }

    /** A method of another mod's, by its name and what it is given. */
    static Object faire(Object on, String nom, Object... a) {
        Class<?> c = on instanceof Class<?> k ? k : on.getClass();
        for (Class<?> x = c; x != null; x = x.getSuperclass()) {
            for (Method m : x.getDeclaredMethods()) {
                if (m.getName().equals(nom) && m.getParameterCount() == a.length && convient(m, a)) {
                    try {
                        m.setAccessible(true);
                        return m.invoke(on instanceof Class<?> ? null : on, a);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        Throwable t = e.getCause() == null ? e : e.getCause();
                        throw new IllegalStateException(c.getSimpleName() + "." + nom + ": " + t);
                    }
                }
            }
        }
        for (Method m : c.getMethods()) {
            if (m.getName().equals(nom) && m.getParameterCount() == a.length && convient(m, a)) {
                try {
                    return m.invoke(on instanceof Class<?> ? null : on, a);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    throw new IllegalStateException(c.getSimpleName() + "." + nom + ": " + (e.getCause() == null ? e : e.getCause()));
                }
            }
        }
        throw new IllegalStateException("no " + nom + " in " + c.getName());
    }

    private static boolean convient(Method m, Object[] a) {
        Class<?>[] q = m.getParameterTypes();
        for (int i = 0; i < a.length; i++) {
            Class<?> k = q[i].isPrimitive() ? java.lang.invoke.MethodType.methodType(q[i]).wrap().returnType() : q[i];
            if (a[i] != null && !k.isInstance(a[i])) {
                return false;
            }
        }
        return true;
    }

    static Object champ(Object on, String nom) {
        for (Class<?> x = on instanceof Class<?> k ? k : on.getClass(); x != null; x = x.getSuperclass()) {
            try {
                var f = x.getDeclaredField(nom);
                f.setAccessible(true);
                return f.get(on instanceof Class<?> ? null : on);
            } catch (NoSuchFieldException ignored) {
                // (higher up)
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("no field " + nom);
    }

    static Class<?> classe(String nom) {
        try {
            return Class.forName(nom);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("no class " + nom);
        }
    }

    static boolean la(String... mods) {
        for (String m : mods) {
            if (!ModList.get().isLoaded(m)) {
                SkyShots.log("q248 (" + m + " is not here)");
                return false;
            }
        }
        return true;
    }

    /** What a crafting grid gives. */
    static ItemStack craft(ItemStack... s) {
        w = w == null ? Essais250.w : w;
        var c = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player q, int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player q) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < s.length; i++) {
            c.setItem(i, s[i].copy());
        }
        return w.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, c, w).map(r -> r.assemble(c, w.registryAccess())).orElse(ItemStack.EMPTY);
    }

    static ItemStack[] neuf(ItemStack s) {
        ItemStack[] a = new ItemStack[9];
        java.util.Arrays.fill(a, s);
        return a;
    }

    static Recipe<?> recette(String id) {
        return w.getServer().getRecipeManager().byKey(rl(id)).orElseThrow(() -> new IllegalStateException("no recipe " + id));
    }

    static BlockHitResult sur(BlockPos at) {
        return new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false);
    }

    static Map<String, Integer> tombe(AABB la) {
        Map<String, Integer> m = new TreeMap<>();
        for (ItemEntity e : w.getEntitiesOfClass(ItemEntity.class, la)) {
            m.merge(String.valueOf(ForgeRegistries.ITEMS.getKey(e.getItem().getItem())), e.getItem().getCount(), Integer::sum);
            e.discard();
        }
        return m;
    }

    // ------------------------------------------------------------------ Mystical Agriculture

    private static void graines() {
        if (!la("mysticalagriculture", "mysticalagradditions")) {
            return;
        }
        String[] especes = {"lunar_silver", "sanguinite", "selenite", "heliorite", "drake_de_vesh", "lava_golem", "valcorne"};
        BlockPos autel = o.offset(-26, 0, 18);
        int[][] socles = {{3, 0}, {0, 3}, {-3, 0}, {0, -3}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}};
        boolean[] libre = {true};
        for (int i = 0; i < especes.length; i++) {
            String n = especes[i];
            BlockPos champ = o.offset(-28 + i * 3, 0, 4);
            // the altar makes the seed
            ItemStack[] faite = {ItemStack.EMPTY};
            boolean[] pris = {false};
            essai("seeds " + n + ", infusion altar", 4000, () -> { }, () -> {
                if (!pris[0]) {
                    if (!libre[0]) {
                        return false;
                    }
                    libre[0] = false;
                    pris[0] = true;
                    Recipe<?> r = w.getServer().getRecipeManager().getRecipes().stream().filter(q -> String.valueOf(ForgeRegistries.RECIPE_TYPES.getKey(q.getType())).equals("mysticalagriculture:infusion")
                            && q.getResultItem(w.registryAccess()).is(it("mysticalagriculture:" + n + "_seeds").getItem())).findFirst().orElseThrow(() -> new IllegalStateException("no infusion for " + n));
                    poser(autel, bloc("mysticalagriculture:infusion_altar"));
                    var ing = r.getIngredients();
                    StringBuilder b = new StringBuilder();
                    for (int k = 0; k < 9; k++) {
                        BlockPos at = k == 0 ? autel : autel.offset(socles[k - 1][0], 0, socles[k - 1][1]);
                        if (k > 0) {
                            poser(at, bloc("mysticalagriculture:infusion_pedestal"));
                        }
                        ItemStack s = k < ing.size() && ing.get(k).getItems().length > 0 ? ing.get(k).getItems()[0].copy() : ItemStack.EMPTY;
                        b.append(s.getItem()).append(' ');
                        Object inv = faire(w.getBlockEntity(at), "getInventory");
                        ((net.minecraftforge.items.IItemHandlerModifiable) inv).setStackInSlot(0, s);
                    }
                    SkyShots.log("q248   the altar holds " + b);
                    faire(w.getBlockEntity(autel), "activate");
                    return false;
                }
                faite[0] = ((IItemHandler) faire(w.getBlockEntity(autel), "getInventory")).getStackInSlot(1).copy();
                if (faite[0].is(it("mysticalagriculture:" + n + "_seeds").getItem())) {
                    poser(autel, Blocks.AIR.defaultBlockState());
                    libre[0] = true;
                    return true;
                }
                return false;
            }, () -> "made " + faite[0]);
            // the field: planted by hand, left to the ground's own chance, broken by hand
            int[] tours = {0};
            Map<String, Integer> recolte = new TreeMap<>();
            boolean lente = n.equals("heliorite");
            essai("seeds " + n + ", planted, grown, harvested", 9000, () -> {
                if (lente) {
                    poser(champ.below(2), bloc("heliorite_block"));
                }
                poser(champ.below(), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                poser(champ.below().east(), Blocks.WATER.defaultBlockState());
                p.setItemInHand(InteractionHand.MAIN_HAND, it("mysticalagriculture:" + n + "_seeds"));
                p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, sur(champ.below())));
                if (!String.valueOf(ForgeRegistries.BLOCKS.getKey(w.getBlockState(champ).getBlock())).equals("mysticalagriculture:" + n + "_crop")) {
                    throw new IllegalStateException("not planted: " + w.getBlockState(champ));
                }
            }, () -> {
                for (int k = 0; k < 4; k++) {
                    BlockState s = w.getBlockState(champ);
                    if (s.getBlock() instanceof net.minecraft.world.level.block.CropBlock c && c.isMaxAge(s)) {
                        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        s.getBlock().playerDestroy(w, p, champ, s, null, ItemStack.EMPTY);
                        w.setBlock(champ, Blocks.AIR.defaultBlockState(), 3);
                        recolte.putAll(tombe(new AABB(champ).inflate(1.4)));
                        return true;
                    }
                    s.randomTick(w, champ, w.random);
                    tours[0]++;
                }
                return false;
            }, () -> "ripe after " + tours[0] + " random ticks (about " + Math.round(tours[0] * 68.27 / 1200 * 10) / 10.0 + " minutes of play), gave " + recolte + ", " + w.getBlockState(champ));
        }
        if (true) { // heliorite away from its block
            BlockPos champ = o.offset(-4, 0, 4);
            int[] t = {0};
            essai("heliorite seeds without the block below do not grow", 700, () -> {
                poser(champ.below(), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                poser(champ, bloc("mysticalagriculture:heliorite_crop"));
            }, () -> {
                w.getBlockState(champ).randomTick(w, champ, w.random);
                return ++t[0] >= 600 && w.getBlockState(champ) == bloc("mysticalagriculture:heliorite_crop");
            }, () -> t[0] + " random ticks, still " + w.getBlockState(champ));
        }
        for (var q : w.getServer().getRecipeManager().getRecipes()) {
            if (q.getId().getNamespace().equals("behemothmoon") && q.getId().getPath().startsWith("liens/mysticalagriculture/essence/")) {
                sur("essences crafted: " + q.getId().getPath().substring(34), () -> {
                    var ing = q.getIngredients();
                    ItemStack[] g = new ItemStack[9];
                    for (int k = 0; k < 9; k++) {
                        g[k] = k < ing.size() && ing.get(k).getItems().length > 0 ? ing.get(k).getItems()[0] : ItemStack.EMPTY;
                    }
                    return ing.stream().filter(k -> !k.isEmpty()).count() + " essences = " + craft(g);
                }, r -> r.contains(q.getResultItem(w.registryAccess()).getItem().toString()));
            }
        }
    }

    // ------------------------------------------------------------------ Create

    /** A machine of Create's with its creative motor at 128 turns. */
    private static void moteur(BlockPos at, Direction vers, int tours) {
        poser(at, bloc("create:creative_motor", "facing", vers.getName()));
        BlockEntity b = w.getBlockEntity(at);
        CompoundTag t = b.saveWithFullMetadata();
        t.putInt("ScrollValue", tours);
        b.load(t);
        faire(b, "updateGeneratedRotation");
    }

    private static void create() {
        if (!la("create")) {
            return;
        }
        int rang = 0;
        for (String id : new String[]{"liens/create/plaque_trempe_1", "liens/create/plaque_trempe_2", "liens/create/plaque_trempe_3", "fusion/feuille_heliorite"}) {
            BlockPos l = o.offset(0, 0, 16 + rang++ * 5);
            BlockPos presse = l, bras = l.offset(4, 0, 0), bec = l.offset(8, 0, 0);
            com.google.gson.JsonObject json = json("recipes/" + id);
            var suite = json.getAsJsonArray("sequence");
            int tours = json.get("loops").getAsInt();
            String but = json.getAsJsonArray("results").get(0).getAsJsonObject().get("item").getAsString();
            int[] pas = {0};
            BlockPos[] ici = {null};
            ItemStack[] piece = {ItemStack.EMPTY};
            essai("Create line " + id.substring(id.lastIndexOf('/') + 1), 9000, () -> {
                for (BlockPos q : new BlockPos[]{presse, bras, bec}) {
                    poser(q, bloc("create:depot"));
                }
                poser(presse.above(2), bloc("create:mechanical_press", "facing", "north"));
                moteur(presse.above(2).south(), Direction.NORTH, 128);
                poser(bras.above(2), bloc("create:deployer", "facing", "down", "axis_along_first", "false"));
                moteur(bras.above(2).south(), Direction.NORTH, 128);
                poser(bec.above(2), bloc("create:spout"));
                piece[0] = new ItemStack(net.minecraft.world.item.crafting.Ingredient.fromJson(json.get("ingredient")).getItems()[0].getItem());
            }, () -> {
                if (ici[0] != null) {
                    ItemStack la = voir(ici[0], Direction.UP, 0);
                    if (la.isEmpty() || ItemStack.isSameItemSameTags(la, piece[0])) {
                        return false; // (at work)
                    }
                    piece[0] = cases(ici[0], Direction.UP).extractItem(0, 64, false);
                    pas[0]++;
                    ici[0] = null;
                    if (piece[0].is(it(but).getItem())) {
                        return true;
                    }
                }
                var e = suite.get(pas[0] % suite.size()).getAsJsonObject();
                String t = e.get("type").getAsString();
                BlockPos at = t.endsWith("pressing") ? presse : t.endsWith("deploying") ? bras : bec;
                if (t.endsWith("deploying")) {
                    ItemStack outil = new ItemStack(net.minecraft.world.item.crafting.Ingredient.fromJson(e.getAsJsonArray("ingredients").get(1)).getItems()[0].getItem());
                    IItemHandler h = cases(bras.above(2), Direction.UP);
                    for (int i = 0; i < h.getSlots(); i++) {
                        h.extractItem(i, 64, false);
                    }
                    mettre(bras.above(2), Direction.UP, outil);
                } else if (t.endsWith("filling")) {
                    w.getBlockEntity(bec.above(2)).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).ifPresent(f -> f.fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE));
                }
                if (mettre(at, Direction.UP, piece[0].copy()).isEmpty()) {
                    ici[0] = at;
                }
                return false;
            }, () -> "step " + pas[0] + " of " + suite.size() * tours + ", holds " + piece[0] + (ici[0] == null ? "" : " at " + w.getBlockState(ici[0].above(2)).getBlock()));
        }
        // crushing wheels, one after the other
        BlockPos r = o.offset(16, 1, 18);
        String[] broyer = {"raw_lunar_silver", "raw_sanguinite", "lunar_silver_ore", "deep_sanguinite_ore", "selenite_ore"};
        for (int i = 0; i < broyer.length; i++) {
            BlockPos at = r.offset(0, 0, i * 5);
            String quoi = broyer[i];
            Map<String, Integer> rendu = new TreeMap<>();
            essai("Create crushing wheels: 8 " + quoi, 3000, () -> {
                poser(at.below(), Blocks.AIR.defaultBlockState());
                poser(at.west(), bloc("create:crushing_wheel", "axis", "z"));
                poser(at.east(), bloc("create:crushing_wheel", "axis", "z"));
                moteur(at.west().south(), Direction.NORTH, 256);
                moteur(at.east().south(), Direction.NORTH, -256);
            }, () -> {
                if (COURS.entrySet().stream().anyMatch(x -> x.getKey().nom.endsWith("8 " + quoi) && x.getValue() == 40)) {
                    var e = new ItemEntity(w, at.getX() + 0.5, at.getY() + 1.4, at.getZ() + 0.5, it(quoi, 8));
                    e.setDeltaMovement(0, 0, 0);
                    w.addFreshEntity(e);
                }
                for (ItemEntity e : w.getEntitiesOfClass(ItemEntity.class, new AABB(at.below()).inflate(1.5, 0.6, 1.5))) {
                    if (!e.getItem().is(it(quoi).getItem())) {
                        rendu.merge(e.getItem().getItem().toString(), e.getItem().getCount(), Integer::sum);
                        e.discard();
                    }
                }
                return rendu.values().stream().mapToInt(k -> k).sum() >= 8;
            }, () -> "gave " + rendu + ", between the wheels " + w.getBlockState(at));
        }
        // the fan through water
        for (String quoi : new String[]{"crushed_raw_lunar_silver", "crushed_raw_sanguinite"}) {
            BlockPos at = o.offset(24, 0, quoi.endsWith("silver") ? 18 : 24);
            essai("Create fan, washing " + quoi, 2400, () -> {
                poser(at, bloc("create:encased_fan", "facing", "east"));
                moteur(at.west(), Direction.EAST, 256);
                poser(at.east(), Blocks.OAK_FENCE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true));
                poser(at.east(2), bloc("create:depot"));
                mettre(at.east(2), Direction.UP, it(quoi, 4));
            }, () -> !voir(at.east(2), Direction.UP, 0).is(it(quoi).getItem()) || !voir(at.east(2), Direction.UP, 1).isEmpty(),
                    () -> "the depot holds " + voir(at.east(2), Direction.UP, 0) + " " + voir(at.east(2), Direction.UP, 1) + " " + voir(at.east(2), Direction.UP, 2));
        }
    }

    static com.google.gson.JsonObject json(String path) {
        try (var in = new java.io.InputStreamReader(w.getServer().getResourceManager().getResourceOrThrow(rl(path + ".json")).open(), java.nio.charset.StandardCharsets.UTF_8)) {
            return com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(path + ": " + e);
        }
    }

    // ------------------------------------------------------------------ Mekanism

    private static void mekanism() {
        if (!la("mekanism")) {
            return;
        }
        String[][] t = {
                {"enrichment_chamber", "raw_lunar_silver", "3", "", "mekanism?dust_lunar_silver"}, {"purification_chamber", "raw_lunar_silver", "1", "oxygen", "?clump_lunar_silver"},
                {"chemical_injection_chamber", "raw_sanguinite", "3", "hydrogen_chloride", "?shard_sanguinite"}, {"purification_chamber", "?shard_sanguinite", "1", "oxygen", "?clump_sanguinite"},
                {"crusher", "?clump_sanguinite", "1", "", "?dirty_dust_sanguinite"}, {"enrichment_chamber", "?dirty_dust_sanguinite", "1", "", "?dust_sanguinite"},
                {"energized_smelter", "?dust_sanguinite", "1", "", "sanguinite_ingot"}, {"antiprotonic_nucleosynthesizer", "heliorite", "1", "antimatter", "heliorite_chargee"},
                {"chemical_injection_chamber", "deep_heliorite_ore", "1", "antimatter", "heliorite"}};
        for (int i = 0; i < t.length; i++) {
            String[] q = t[i];
            BlockPos at = o.offset(-26 + i * 3, 0, 28);
            String entre = q[1].replace("?", ""), sort = q[4].replace("mekanism?", "").replace("?", "");
            Item but = ForgeRegistries.ITEMS.getValue(rl(sort));
            ItemStack[] eu = {ItemStack.EMPTY};
            essai("Mekanism " + q[0] + ": " + entre + " to " + sort, 3000, () -> {
                poser(at, bloc("mekanism:" + q[0], "facing", "south"));
                BlockEntity b = w.getBlockEntity(at);
                plein(b, q[3]);
                ItemStack reste = it(entre, 6);
                for (Object s : (List<?>) faire(b, "getInventorySlots", (Object) null)) {
                    if (!reste.isEmpty() && !s.getClass().getSimpleName().contains("Output") && !s.getClass().getSimpleName().contains("Energy")) {
                        Object ex = enumere("mekanism.api.Action", "EXECUTE"), in = enumere("mekanism.api.AutomationType", "INTERNAL");
                        reste = (ItemStack) faire(s, "insertItem", reste, ex, in);
                    }
                }
                if (reste.getCount() == 6) {
                    throw new IllegalStateException("the machine does not take " + entre);
                }
            }, () -> {
                BlockEntity b = w.getBlockEntity(at);
                plein(b, q[3]);
                for (Object s : (List<?>) faire(b, "getInventorySlots", (Object) null)) {
                    ItemStack k = (ItemStack) faire(s, "getStack");
                    if (k.is(but)) {
                        eu[0] = k;
                    }
                }
                return !eu[0].isEmpty();
            }, () -> "gave " + eu[0]);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object enumere(String c, String n) {
        return Enum.valueOf((Class) classe(c), n);
    }

    private static void plein(BlockEntity b, String gaz) {
        for (Object e : (List<?>) faire(b, "getEnergyContainers", (Object) null)) {
            faire(e, "setEnergy", faire(e, "getMaxEnergy"));
        }
        if (!gaz.isEmpty()) {
            Object g = faire(faire(classe("mekanism.api.MekanismAPI"), "gasRegistry"), "getValue", new ResourceLocation("mekanism", gaz));
            Object s;
            try {
                s = java.util.Arrays.stream(classe("mekanism.api.chemical.gas.GasStack").getConstructors()).filter(c -> c.getParameterCount() == 2 && c.getParameterTypes()[1] == long.class).findFirst().orElseThrow().newInstance(g, 900L);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            for (Object k : (List<?>) faire(b, "getGasTanks", (Object) null)) {
                if ((Boolean) faire(k, "isEmpty")) {
                    faire(k, "setStack", s);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Applied Energistics 2, Ars Nouveau, Draconic Evolution

    private static void graveur(BlockPos at, String nom, String haut, String milieu, String bas, String sort) {
        essai("AE2 inscriber: " + nom, 3000, () -> {
            poser(at, bloc("ae2:inscriber"));
            for (Direction d : Direction.values()) {
                poser(at.relative(d), bloc("ae2:creative_energy_cell"));
            }
            Object inv = faire(w.getBlockEntity(at), "getInternalInventory");
            faire(inv, "setItemDirect", 0, it(haut));
            if (!bas.isEmpty()) {
                faire(inv, "setItemDirect", 1, it(bas));
            }
            faire(inv, "setItemDirect", 2, it(milieu));
        }, () -> ((ItemStack) faire(faire(w.getBlockEntity(at), "getInternalInventory"), "getStackInSlot", 3)).is(it(sort).getItem()),
                () -> "gave " + faire(faire(w.getBlockEntity(at), "getInternalInventory"), "getStackInSlot", 3) + ", top " + faire(faire(w.getBlockEntity(at), "getInternalInventory"), "getStackInSlot", 0));
    }

    private static void ae2() {
        if (!la("ae2")) {
            return;
        }
        graveur(o.offset(4, 1, 40), "printed lunar circuit", "ae2:engineering_processor_press", "selenite_block", "", "circuit_lunaire");
        graveur(o.offset(10, 1, 40), "lunar processor", "circuit_lunaire", "ae2:fluix_crystal", "ae2:printed_silicon", "processeur_lunaire");
    }

    private static void ars() {
        if (!la("ars_nouveau")) {
            return;
        }
        BlockPos at = o.offset(-22, 1, 38);
        essai("Ars Nouveau apparatus: sanguinite soul", 1500, () -> {
            poser(at.below(), bloc("ars_nouveau:arcane_core"));
            poser(at, bloc("ars_nouveau:enchanting_apparatus"));
            BlockPos pot = poser(at.offset(0, -1, 5), bloc("ars_nouveau:source_jar"));
            CompoundTag t = w.getBlockEntity(pot).saveWithFullMetadata();
            t.putInt("source", 10000);
            w.getBlockEntity(pot).load(t);
            var l = json("recipes/fusion/ame_de_sanguinite").getAsJsonArray("pedestalItems");
            int[][] s = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}};
            for (int i = 0; i < l.size(); i++) {
                BlockPos q = poser(at.offset(s[i][0], -1, s[i][1]), bloc("ars_nouveau:arcane_pedestal"));
                ((Container) w.getBlockEntity(q)).setItem(0, it(l.get(i).getAsJsonObject().getAsJsonObject("item").get("item").getAsString()));
            }
            p.setItemInHand(InteractionHand.MAIN_HAND, it("sanguinite_block"));
            w.getBlockState(at).use(w, p, InteractionHand.MAIN_HAND, sur(at));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }, () -> ((Container) w.getBlockEntity(at)).getItem(0).is(it("ame_de_sanguinite").getItem()), () -> "holds " + ((Container) w.getBlockEntity(at)).getItem(0) + ", at work " + champ(w.getBlockEntity(at), "isCrafting"));
    }

    private static void fusion(BlockPos at, String recette, String sort) {
        essai("Draconic fusion: " + recette.substring(recette.lastIndexOf('/') + 1), 6000, () -> {
            var j = json("recipes/" + recette);
            poser(at, bloc("draconicevolution:crafting_core"));
            BlockEntity c = w.getBlockEntity(at);
            faire(c, "setCatalystStack", it(j.getAsJsonObject("catalyst").get("item").getAsString()));
            int[][] s = {{-4, 0, -1}, {-4, 0, 0}, {-4, 0, 1}, {-4, 1, 0}, {4, 0, -1}, {4, 0, 0}, {4, 0, 1}, {4, 1, 0}};
            var l = j.getAsJsonArray("ingredients");
            for (int i = 0; i < l.size(); i++) {
                BlockPos q = poser(at.offset(s[i][0], s[i][1], s[i][2]), bloc("draconicevolution:awakened_crafting_injector", "facing", s[i][0] < 0 ? "east" : "west"));
                faire(w.getBlockEntity(q), "setInjectorStack", net.minecraft.world.item.crafting.Ingredient.fromJson(l.get(i)).getItems()[0].copy());
            }
            faire(c, "startCraft");
            SkyShots.log("q248   fusion begins: " + faire(c, "isCrafting") + ", injectors " + ((List<?>) faire(c, "getInjectors")).size());
        }, () -> {
            BlockEntity c = w.getBlockEntity(at);
            for (Object i : (List<?>) faire(c, "getInjectors")) {
                faire(i, "setInjectorEnergy", faire(i, "getEnergyRequirement"));
            }
            return ((ItemStack) faire(c, "getOutputStack")).is(it(sort).getItem());
        }, () -> "gave " + faire(w.getBlockEntity(at), "getOutputStack") + ", state " + faire(w.getBlockEntity(at), "getFusionState"));
    }

    private static void draconic() {
        if (!la("draconicevolution", "ae2", "ars_nouveau", "mekanism", "create", "mysticalagradditions")) {
            return;
        }
        fusion(o.offset(-10, 1, 40), "fusion/alliage_des_arts", "alliage_des_arts");
        fusion(o.offset(-10, 1, 48), "liens/draconicevolution/chaos_shard", "draconicevolution:chaos_shard");
    }

    // ------------------------------------------------------------------ Productive Bees

    static String espece(Entity b) {
        CompoundTag t = new CompoundTag();
        b.saveWithoutId(t);
        return t.contains("type") ? t.getString("type") : String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(b.getType()));
    }

    static Bee abeille(String type, BlockPos at) {
        Bee b = (Bee) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("productivebees", "configurable_bee")).create(w);
        faire(b, "setBeeType", "behemothmoon:" + type);
        faire(b, "setDefaultAttributes");
        b.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 0, 0);
        w.addFreshEntity(b);
        return b;
    }

    private static void abeilles() {
        if (!la("productivebees")) {
            return;
        }
        for (int i = 0; i < 6; i++) { // (several nests: which bee comes out?)
            BlockPos nid = o.offset(-25 + i * 10, 0, 6);
            String[] ne = {""};
            Bee[] elle = {null};
            essai("bees: nest " + (i + 1) + " in the Vale", 600, () -> {
                poser(nid, bloc("productivebees:stone_nest", "facing", "south"));
                p.setItemInHand(InteractionHand.MAIN_HAND, it("pollen_jade", 2));
                w.getBlockState(nid).use(w, p, InteractionHand.MAIN_HAND, sur(nid));
                int c = (Integer) faire(w.getBlockEntity(nid), "getNestTickCooldown");
                if (c <= 0) {
                    throw new IllegalStateException("the nest does not take the pollen");
                }
                ne[0] = "cooldown " + c + ", pollen left " + p.getMainHandItem().getCount();
                avance(nid, c + 2);
            }, () -> {
                if (elle[0] == null) {
                    for (Bee b : w.getEntitiesOfClass(Bee.class, new AABB(nid).inflate(2))) {
                        elle[0] = b;
                        ne[0] += ", born " + espece(b);
                    }
                    if (elle[0] == null) {
                        return false;
                    }
                    if (!espece(elle[0]).equals("behemothmoon:jade_du_val")) { // the pollen turns the two others
                        p.setItemInHand(InteractionHand.MAIN_HAND, it("pollen_jade"));
                        elle[0].setAge(0);
                        p.interactOn(elle[0], InteractionHand.MAIN_HAND);
                        elle[0] = w.getEntitiesOfClass(Bee.class, new AABB(nid).inflate(3)).stream().findFirst().orElse(null);
                        ne[0] += ", with jade pollen " + (elle[0] == null ? "nothing" : espece(elle[0]));
                    }
                }
                boolean ok = elle[0] != null && espece(elle[0]).equals("behemothmoon:jade_du_val");
                w.getEntitiesOfClass(Bee.class, new AABB(nid).inflate(4)).forEach(Entity::discard);
                poser(nid, Blocks.AIR.defaultBlockState());
                return ok;
            }, () -> ne[0]);
        }
        for (String m : new String[]{"lunar_silver", "sanguinite"}) {
            BlockPos at = o.offset(m.equals("sanguinite") ? 20 : 26, 0, 20); // (well away from the nests, whose trials clear the bees around them)
            sur("bees: a jade bee and a block of " + m, () -> {
                Bee b = abeille("jade_du_val", at);
                p.setItemInHand(InteractionHand.MAIN_HAND, it(m + "_block"));
                p.interactOn(b, InteractionHand.MAIN_HAND);
                String r = w.getEntitiesOfClass(Bee.class, new AABB(at).inflate(2)).stream().map(Essais::espece).toList().toString();
                w.getEntitiesOfClass(Bee.class, new AABB(at).inflate(3)).forEach(Entity::discard);
                return r;
            }, r -> r.equals("[behemothmoon:" + m + "]"));
        }
        BlockPos noce = o.offset(10, 0, 22);
        String[] enfant = {""};
        essai("bees: lunar silver and sanguinite have a heliorite child", 1600, () -> {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int h = 0; h < 3; h++) {
                    poser(noce.relative(d).above(h), Blocks.GLASS.defaultBlockState());
                }
            }
            poser(noce.above(3), Blocks.GLASS.defaultBlockState());
            for (String m : new String[]{"lunar_silver", "sanguinite"}) {
                Bee b = abeille(m, noce);
                for (String fleur : new String[]{m + "_nugget"}) {
                    Item f = ForgeRegistries.ITEMS.getValue(rl(fleur));
                    if (f != null && f != net.minecraft.world.item.Items.AIR && !b.isInLove()) {
                        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(f, 8));
                        for (int k = 0; k < 4; k++) { // (four nuggets each, one at a time)
                            p.interactOn(b, InteractionHand.MAIN_HAND);
                        }
                        if (b.isInLove()) {
                            enfant[0] += m + " loves " + fleur + "; ";
                        }
                    }
                }
            }
        }, () -> {
            for (Bee b : w.getEntitiesOfClass(Bee.class, new AABB(noce).inflate(1, 4, 1))) {
                if (b.isBaby()) {
                    enfant[0] += "child " + espece(b);
                    w.getEntitiesOfClass(Bee.class, new AABB(noce).inflate(3)).forEach(Entity::discard);
                    return enfant[0].endsWith("behemothmoon:heliorite");
                }
            }
            return false;
        }, () -> enfant[0]);
        // the hive: she forages by herself, on a flower of the Vale
        String[] ruche = {""};
        BlockPos maison = o.offset(-20, 0, 34);
        Bee[] ouvriere = {null};
        essai("bees: a sanguinite bee forages, comes home and fills her comb", 7000, () -> {
            poser(maison.above(), bloc("productivebees:advanced_oak_beehive", "facing", "south"));
            for (int i = -1; i <= 1; i++) {
                poser(maison.offset(i, -1, 4), bloc("selenian_grass_block"));
                poser(maison.offset(i, 0, 4), bloc("selenite_rose"));
            }
            ouvriere[0] = abeille("sanguinite", maison.offset(0, 1, 2));
            // (she starts from her hive, as one does that was born there or carried there)
            ((net.minecraft.world.level.block.entity.BeehiveBlockEntity) w.getBlockEntity(maison.above())).addOccupant(ouvriere[0], false);
            ruche[0] = "in her hive, ";
            avance(maison.above(), 700);
        }, () -> {
            BlockEntity b = w.getBlockEntity(maison.above());
            int dedans = ((net.minecraft.world.level.block.entity.BeehiveBlockEntity) b).getOccupantCount();
            if (dedans > 0) {
                if (ruche[0].contains("nectar") && !ruche[0].contains("home")) {
                    ruche[0] += "home, ";
                }
                avance(maison.above(), 60); // (what she does inside, sixty times faster)
            } else {
                for (Bee x : w.getEntitiesOfClass(Bee.class, new AABB(maison).inflate(22))) {
                    ouvriere[0] = x;
                    if (!ruche[0].contains("out")) {
                        ruche[0] += "out, ";
                    }
                    if (x.hasNectar() && !ruche[0].contains("nectar")) {
                        ruche[0] += "nectar on " + x.getSavedFlowerPos() + ", ";
                    }
                }
            }
            ItemStack r = chercher(maison.above(), it("productivebees:configurable_honeycomb").getItem());
            if (!r.isEmpty()) {
                ruche[0] += "comb " + r + " " + r.getTag();
                return true;
            }
            return false;
        }, () -> ruche[0] + (ouvriere[0] == null ? "" : " bee at " + ouvriere[0].blockPosition().subtract(maison).toShortString() + " nectar " + ouvriere[0].hasNectar()));
        String[] rayons = {"jade_du_val", "lunar_silver", "sanguinite", "heliorite"};
        for (int i = 0; i < 4; i++) {
            BlockPos at = o.offset(4 + i * 3, 0, 44);
            String m = rayons[i];
            Map<String, Integer> eu = new TreeMap<>();
            int[] n = {0};
            essai("bees: 64 combs of " + m + " in a centrifuge", 1600, () -> poser(at, bloc("productivebees:centrifuge")), () -> {
                IItemHandler h = cases(at, null);
                if (h == null) {
                    throw new IllegalStateException("no inventory");
                }
                for (int k = 0; k < h.getSlots(); k++) {
                    ItemStack s = h.getStackInSlot(k);
                    if (!s.isEmpty() && !s.is(it("productivebees:configurable_honeycomb").getItem())) {
                        eu.merge(s.getItem().toString(), s.getCount(), Integer::sum);
                        ((net.minecraftforge.items.IItemHandlerModifiable) h).setStackInSlot(k, ItemStack.EMPTY);
                    }
                }
                var fl = w.getBlockEntity(at).getCapability(ForgeCapabilities.FLUID_HANDLER).orElse(null);
                if (fl != null) {
                    fl.drain(100000, IFluidHandler.FluidAction.EXECUTE);
                }
                if (n[0] < 64 && h.getStackInSlot(1).isEmpty()) {
                    ItemStack s = it("productivebees:configurable_honeycomb");
                    s.getOrCreateTagElement("EntityTag").putString("type", "behemothmoon:" + m);
                    if (h.insertItem(1, s, false).isEmpty()) {
                        n[0]++;
                    }
                }
                avance(at, 100);
                return n[0] >= 64 && h.getStackInSlot(1).isEmpty();
            }, () -> n[0] + " combs gave " + eu);
        }
    }

    // ------------------------------------------------------------------ Hostile Neural Networks, Botany Pots, Apotheosis, the cards

    private static void modeles() {
        if (!la("hostilenetworks")) {
            return;
        }
        String[] m = {"behemoth_tracker", "legionnaire_de_ligne", "drake_de_vesh", "lava_golem"};
        Map<Object, Object> tous = new LinkedHashMap<>();
        Object reg = champ(classe("dev.shadowsoffire.hostilenetworks.data.DataModelRegistry"), "INSTANCE");
        for (Object k : (java.util.Collection<?>) faire(reg, "getKeys")) {
            if (k.toString().startsWith("behemothmoon")) {
                tous.put(k, faire(reg, "getValue", k));
            }
        }
        SkyShots.log("q248   models " + tous.keySet());
        int i = 0;
        for (var e : tous.entrySet()) {
            Object dm = e.getValue();
            var type = (net.minecraft.world.entity.EntityType<?>) faire(dm, "type");
            BlockPos at = o.offset(18 + i * 4, 0, 44);
            i++;
            ItemStack[] appris = {ItemStack.EMPTY};
            sur("models: " + e.getKey() + " taken and taught by hand", () -> {
                var x = (Mob) type.create(w);
                x.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 6.5, 0, 0);
                x.setNoAi(true);
                w.addFreshEntity(x);
                p.setItemInHand(InteractionHand.MAIN_HAND, it("hostilenetworks:blank_data_model"));
                net.minecraftforge.common.ForgeHooks.onInteractEntityAt(p, x, new Vec3(0, 1, 0), InteractionHand.MAIN_HAND);
                ItemStack cadre = ItemStack.EMPTY;
                for (ItemStack s : p.getInventory().items) {
                    if (s.is(it("hostilenetworks:data_model").getItem())) {
                        cadre = s.copy();
                    }
                }
                p.getInventory().clearContent();
                if (cadre.isEmpty()) {
                    return "the blank model learns nothing from " + type;
                }
                ItemStack livre = it("hostilenetworks:deep_learner");
                var h = new net.minecraftforge.items.ItemStackHandler(4);
                h.setStackInSlot(0, cadre);
                livre.getOrCreateTag().put("learner_inv", h.serializeNBT());
                p.getInventory().setItem(5, livre);
                int morts = 0;
                for (int k = 0; k < 6; k++) {
                    x.setHealth(1);
                    x.invulnerableTime = 0;
                    x.hurt(p.damageSources().playerAttack(p), 1000);
                    if (x.isDeadOrDying()) {
                        morts++;
                    }
                    x.discard();
                    x = (Mob) type.create(w);
                    x.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 6.5, 0, 0);
                    w.addFreshEntity(x);
                }
                x.discard();
                h = new net.minecraftforge.items.ItemStackHandler(4);
                h.deserializeNBT(p.getInventory().getItem(5).getTag().getCompound("learner_inv"));
                appris[0] = h.getStackInSlot(0).copy();
                p.getInventory().clearContent();
                return morts + " kills taught " + appris[0].getTag();
            }, r -> r.contains("taught") && !r.contains("data:0") && r.contains("data:"));
            BlockPos fab = at.offset(0, 0, 3);
            Item prediction = it("hostilenetworks:prediction_matrix").getItem();
            essai("models: " + e.getKey() + " simulated, its loot fabricated", 2400, () -> {
                poser(at, bloc("hostilenetworks:sim_chamber"));
                ItemStack c = it("hostilenetworks:data_model");
                c.getOrCreateTagElement("data_model").putString("id", e.getKey().toString());
                c.getOrCreateTagElement("data_model").putInt("data", 100000);
                var h = (net.minecraftforge.items.IItemHandlerModifiable) cases(at, null);
                h.setStackInSlot(0, c);
                h.setStackInSlot(1, new ItemStack(prediction, 16));
                poser(fab, bloc("hostilenetworks:loot_fabricator"));
            }, () -> {
                for (BlockPos q : new BlockPos[]{at, fab}) {
                    w.getBlockEntity(q).getCapability(ForgeCapabilities.ENERGY).ifPresent(f -> {
                        for (int k = 0; k < 64; k++) {
                            f.receiveEnergy(Integer.MAX_VALUE, false);
                        }
                    });
                }
                avance(at, 20);
                var h = (net.minecraftforge.items.IItemHandlerModifiable) cases(at, null);
                ItemStack pred = h.getStackInSlot(3);
                var f = (net.minecraftforge.items.IItemHandlerModifiable) cases(fab, null);
                if (!pred.isEmpty() && f.getStackInSlot(0).isEmpty() && !pris(f)) {
                    f.setStackInSlot(0, pred.split(1));
                    Object holder = faire(classe("dev.shadowsoffire.hostilenetworks.item.DataModelItem"), "getStoredModel", f.getStackInSlot(0));
                    faire(w.getBlockEntity(fab), "setSelection", holder, 0);
                }
                avance(fab, 20);
                return pris(f) && !h.getStackInSlot(2).isEmpty();
            }, () -> {
                var h = cases(at, null);
                var f = cases(fab, null);
                List<String> l = new ArrayList<>();
                for (int k = 1; k < f.getSlots(); k++) {
                    if (!f.getStackInSlot(k).isEmpty()) {
                        l.add(f.getStackInSlot(k).toString());
                    }
                }
                return "chamber gave " + h.getStackInSlot(2) + " and " + h.getStackInSlot(3) + ", fabricator " + l;
            });
        }
        for (String q : new String[]{"argent_lunaire", "charbon_lunaire", "pierre_lunaire", "selenite"}) {
            sur("models: predictions crafted, " + q, () -> craft(recette("liens/hostilenetworks/" + q).getIngredients().stream().map(k -> k.getItems()[0]).toArray(ItemStack[]::new)).toString(), r -> !r.contains("air"));
        }
    }

    private static boolean pris(IItemHandler f) {
        for (int k = 1; k < f.getSlots(); k++) {
            if (!f.getStackInSlot(k).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void pots() {
        if (!la("botanypots")) {
            return;
        }
        int i = 0;
        for (String q : new String[]{"orge_ilun", "seigle_embruns", "prunellier", "jade"}) {
            BlockPos at = o.offset(-28 + i++ * 3, 0, 46);
            Map<String, Integer> eu = new TreeMap<>();
            String[] mot = {""};
            essai("Botany Pots: " + q, 400, () -> {
                poser(at, bloc("botanypots:terracotta_botany_pot"));
                var c = (Container) w.getBlockEntity(at);
                var j = json("recipes/liens/botanypots/culture/" + q);
                String graine = j.getAsJsonObject("seed").get("item").getAsString();
                String terre = q.equals("jade") ? "selenian_grass" : "minecraft:dirt";
                for (String s : new String[]{terre, graine}) {
                    p.setItemInHand(InteractionHand.MAIN_HAND, it(s, 4));
                    w.getBlockState(at).use(w, p, InteractionHand.MAIN_HAND, sur(at));
                    p.closeContainer();
                }
                mot[0] = "by hand " + c.getItem(0) + " " + c.getItem(1);
                if (c.getItem(0).isEmpty()) {
                    c.setItem(0, it(terre));
                }
                if (c.getItem(1).isEmpty()) {
                    c.setItem(1, it(graine));
                }
                c.setChanged();
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }, () -> {
                avance(at, 100);
                if ((Boolean) faire(w.getBlockEntity(at), "isCropHarvestable")) {
                    w.getBlockState(at).use(w, p, InteractionHand.MAIN_HAND, sur(at));
                    eu.putAll(tombe(new AABB(at).inflate(1.5)));
                    return !eu.isEmpty();
                }
                return false;
            }, () -> mot[0] + ", harvest " + eu + ", growth " + faire(w.getBlockEntity(at), "getGrowthTime"));
        }
    }

    private static void gemmes() {
        if (!la("apotheosis")) {
            return;
        }
        Object reg = champ(classe("dev.shadowsoffire.apotheosis.adventure.socket.gem.GemRegistry"), "INSTANCE");
        for (Object k : (java.util.Collection<?>) faire(reg, "getKeys")) {
            if (!k.toString().startsWith("behemothmoon")) {
                continue;
            }
            sur("Apotheosis gem " + k + " set in its gear", () -> {
                StringBuilder b = new StringBuilder();
                for (String arme : new String[]{"minecraft:diamond_sword", "minecraft:diamond_chestplate", "minecraft:diamond_boots", "minecraft:diamond_pickaxe", "minecraft:bow", "minecraft:shield", "minecraft:diamond_helmet", "minecraft:diamond_leggings"}) {
                    ItemStack g = it("apotheosis:gem"), a = it(arme);
                    g.getOrCreateTag().putString("gem", k.toString());
                    g.getOrCreateTagElement("affix_data").putString("rarity", "apotheosis:mythic");
                    a.getOrCreateTagElement("affix_data").putInt("sockets", 1);
                    var c = new SimpleContainer(4);
                    c.setItem(1, a);
                    c.setItem(2, g);
                    for (var r : w.getServer().getRecipeManager().getAllRecipesFor(RecipeType.SMITHING)) {
                        if (r.getId().toString().equals("apotheosis:socketing") && matches(r, c)) {
                            ItemStack s = r.assemble(c, w.registryAccess());
                            var mods = new ArrayList<String>();
                            for (var x : net.minecraft.world.entity.EquipmentSlot.values()) {
                                s.getAttributeModifiers(x).forEach((at, md) -> {
                                    if (a.getAttributeModifiers(x).get(at).stream().noneMatch(z -> z.getId().equals(md.getId()))) {
                                        mods.add(at.getDescriptionId() + " " + md.getAmount());
                                    }
                                });
                            }
                            b.append(arme.substring(10)).append(' ').append(mods).append("; ");
                        }
                    }
                }
                return b.toString();
            }, r -> r.contains(";"));
        }
    }

    private static boolean matches(net.minecraft.world.item.crafting.SmithingRecipe r, Container c) {
        return r.matches(c, w);
    }

    private static void cartes() {
        if (la("aeinfinitybooster")) {
            ItemStack s = it("selenite_gem"), l = it("lunar_silver_ingot"), i = it("aeinfinitybooster:infinity_card"), n = it("minecraft:nether_star");
            sur("dimension card, our recipe", () -> craft(s, l, s, l, i, l, s, l, s).toString(), r -> r.contains("dimension_card"));
            sur("dimension card, its own recipe", () -> craft(i, n, i, n, it("minecraft:ender_eye"), n, i, n, i).toString(), r -> r.contains("dimension_card"));
        }
    }
}
