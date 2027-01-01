package dev.behemothmoon.client;

import dev.behemothmoon.robot.Minerais;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dev.behemothmoon.client.Essais253.dis;
import static dev.behemothmoon.client.Essais253.log;
import static dev.behemothmoon.client.Essais253.ok;

/** v2.50.0 - test code only: the true robot of AutonomRobotic (its jar is put here with Alexandre's agreement) before every ore there is. */
final class Essais254Robot {

    private static final int COTE = 4, PAS = 80, HAUT = 7;
    private static final String PAQUET = "fr.behemoon.robotics.";

    private static final class Essai {
        Block minerai, roche;
        Item signe;
        Mob robot;
        BlockPos at, coffre;
        ServerLevel w;
        int pris = -1;
    }

    /** Only these, when the plan asks for the hard cases. */
    private static final String CAS = "uraninite xpetrified nightfall gravitite black_nickel grimstone_deepsilver soulium iesnium heliorite";
    private static boolean sans;

    private Essais254Robot() {
    }

    static String nom(Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).toString();
    }

    static void lancer(MinecraftServer server, String part) {
        dis(server, q -> {
            Essais250.nu();
            List<String> l = Minerais.rapport(server);
            l.forEach(x -> log(x.length() > 1500 ? x.substring(0, 1500) + "..." : x));
            ok(Minerais.minerais().size() > 15 && Minerais.roches().size() > 10, "the game was read");
            // what the robot itself answers now
            Class<?> travail = Essais.classe(PAQUET + "behavior.RobotWork"), creuse = Essais.classe(PAQUET + "behavior.mechanical.MechanicalExcavation"), filtre = Essais.classe(PAQUET + "behavior.mechanical.OreFilter");
            List<String> non = new ArrayList<>();
            for (Block b : Minerais.minerais()) {
                if (!Boolean.TRUE.equals(Essais.faire(travail, "isOre", b.defaultBlockState())) || !Boolean.TRUE.equals(Essais.faire(creuse, "terrain", b.defaultBlockState()))) {
                    non.add("ore " + nom(b));
                }
                ItemStack s = new ItemStack(b);
                if (!s.isEmpty() && (!Boolean.TRUE.equals(Essais.faire(filtre, "valid", s)) || !((Set<?>) Essais.faire(filtre, "blocks", s)).contains(b))) {
                    non.add("sample " + nom(b));
                }
            }
            for (Block b : Minerais.roches()) {
                if (!Boolean.TRUE.equals(Essais.faire(creuse, "terrain", b.defaultBlockState()))) {
                    non.add("rock " + nom(b));
                }
            }
            ok(non.isEmpty(), "the robot knows them all, and takes each as a sample; not: " + non);
            // and never what is built
            List<String> bati = new ArrayList<>();
            for (Block b : new Block[]{Blocks.STONE_BRICKS, Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.CHEST, Blocks.POLISHED_ANDESITE, Blocks.GLASS, Blocks.IRON_BLOCK, Blocks.BEDROCK, Blocks.CRAFTING_TABLE, Blocks.BRICKS,
                    Blocks.END_STONE_BRICKS, Blocks.SMOOTH_STONE, Blocks.QUARTZ_BLOCK, Blocks.BOOKSHELF, Blocks.WHITE_WOOL, Blocks.SPAWNER, Blocks.WATER, Blocks.LAVA}) {
                if (Boolean.TRUE.equals(Essais.faire(creuse, "terrain", b.defaultBlockState()))) {
                    bati.add(nom(b));
                }
            }
            ok(bati.isEmpty(), "it still touches nothing built; it would dig " + bati);
        }, 10);
        if (part.contains("arenes")) {
            arenes(server, part);
        }
        if (part.contains("mondes")) {
            mondes(server);
        }
    }

    private static Mob robot(ServerLevel w, double x, double y, double z, BlockPos coffre, ItemStack signe, BlockState minerai) {
        Mob r = (Mob) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("behemoon_robotics:create_robot")).create(w);
        r.moveTo(x, y, z, 0, 0);
        Essais.faire(r, "setOwner", Essais253.p.getUUID());
        r.setPersistenceRequired();
        r.setInvulnerable(true);
        Essais.faire(r, "setChatEnabled", false);
        Essais.faire(r, "setPower", Essais.faire(r, "powerCapacity"));
        IItemHandlerModifiable inv = (IItemHandlerModifiable) Essais.champ(r, "inventory");
        ItemStack pioche = new ItemStack(Items.NETHERITE_PICKAXE);
        if (!pioche.isCorrectToolForDrops(minerai)) {
            pioche = Essais253.i("heliorite_pickaxe");
        }
        if (minerai.is(dev.behemothmoon.alliances.Alliances.MINERAI.get()) && !sans) {
            pioche = dev.behemothmoon.camp.Tempering.temper(Essais253.i("heliorite_pickaxe"), 3);
        }
        if (nom(minerai.getBlock()).startsWith("occultism:iesnium")) {
            pioche = Essais253.i("occultism:iesnium_pickaxe");
        }
        pioche.enchant(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 5);
        inv.setStackInSlot(27, pioche);
        inv.setStackInSlot(29, signe);
        try {
            var f = Essais.classe(PAQUET + "entity.AbstractRobotEntity").getDeclaredField("depot");
            f.setAccessible(true);
            f.set(r, coffre);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        w.addFreshEntity(r);
        Essais.faire(r, "setMode", Essais.enumere(PAQUET + "behavior.RobotMode", "MINE"));
        return r;
    }

    private static void pourquoi(Essai e) {
        BlockState m = e.minerai.defaultBlockState();
        IItemHandlerModifiable inv = (IItemHandlerModifiable) Essais.champ(e.robot, "inventory");
        Class<?> c = Essais.classe(PAQUET + "behavior.mechanical.MechanicalExcavation");
        ItemStack pioche = inv.getStackInSlot(27);
        e.robot.teleportTo(e.at.getX() + 1.5, e.at.getY(), e.at.getZ() + 0.5);
        var acteur = (net.minecraftforge.common.util.FakePlayer) Essais.faire(Essais.classe(PAQUET + "behavior.RobotWork"), "actor", e.robot);
        acteur.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pioche);
        int xp = net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(e.w, net.minecraft.world.level.GameType.SURVIVAL, acteur, e.at);
        acteur.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        log("why not " + nom(e.minerai) + " (" + e.minerai.getClass().getName() + "): there " + e.w.getBlockState(e.at) + ", holds something " + m.hasBlockEntity() + ", hardness " + e.minerai.defaultDestroyTime() + ", pickaxe " + pioche + " right "
                + pioche.isCorrectToolForDrops(m) + ", speed " + Essais.faire(c, "speed", e.robot, e.at) + ", allowed " + Essais.faire(c, "allowed", e.robot, e.at) + ", terrain " + Essais.faire(c, "terrain", m) + ", reachable "
                + Essais.faire(c, "reachable", e.robot, e.at) + ", breaking it gives " + xp + " xp, drops " + Block.getDrops(m, e.w, e.at, null, e.robot, pioche));
    }

    private static Item signe(Block b) {
        // what drops from it rather than the block itself: it is what a player has in hand
        return BuiltInRegistries.ITEM.stream().filter(x -> x != b.asItem() && Minerais.donnent(new ItemStack(x)).contains(b)).min(Comparator.comparingInt(x -> Minerais.donnent(new ItemStack(x)).size())).orElse(b.asItem());
    }

    /** Every ore, buried in a block of one of the rocks, a robot on top: sixteen at a time, far enough from each other. */
    private static void arenes(MinecraftServer server, String part) {
        List<Essai> tous = new ArrayList<>();
        dis(server, q -> {
            List<Block> r = new ArrayList<>(Minerais.roches());
            r.sort(Comparator.comparing(Essais254Robot::nom));
            List<Block> m = new ArrayList<>(Minerais.minerais());
            m.sort(Comparator.comparing(Essais254Robot::nom));
            if (part.contains("cas")) {
                m.removeIf(b -> java.util.Arrays.stream(CAS.split(" ")).noneMatch(nom(b)::contains));
                r.removeIf(b -> !nom(b).contains("stone") && !nom(b).contains("layer") && !nom(b).contains("aseterite") && !nom(b).contains("clorite"));
            }
            int k = 0;
            for (int n = 0; n < Math.max(r.size(), m.size()); n++) { // (every rock has its turn too)
                Essai e = new Essai();
                e.minerai = m.get(n % m.size());
                e.roche = r.get(k++ % r.size());
                tous.add(e);
            }
            log("trials: " + tous.size() + " (" + m.size() + " ores, " + r.size() + " rocks)");
        }, 2);
        for (int tour = 0; tour < 22; tour++) {
            final int t = tour;
            dis(server, q -> {
                ServerLevel w = Essais253.w;
                for (int k = 0; k < COTE * COTE; k++) {
                    int n = t * COTE * COTE + k;
                    if (n >= tous.size()) {
                        return;
                    }
                    Essai e = tous.get(n);
                    e.w = w;
                    BlockPos a = new BlockPos(Essais253.o.getX() + (k % COTE) * PAS + 60, 200, Essais253.o.getZ() + (k / COTE) * PAS + 60);
                    for (int cx = (a.getX() - 16) >> 4; cx <= (a.getX() + 30) >> 4; cx++) {
                        for (int cz = (a.getZ() - 16) >> 4; cz <= (a.getZ() + 30) >> 4; cz++) {
                            w.setChunkForced(cx, cz, true);
                            w.getChunk(cx, cz);
                        }
                    }
                    for (BlockPos x : BlockPos.betweenClosed(a.offset(-1, -2, -1), a.offset(14, HAUT + 6, 14))) {
                        int y = x.getY() - a.getY();
                        boolean dedans = x.getX() >= a.getX() && x.getX() < a.getX() + 14 && x.getZ() >= a.getZ() && x.getZ() < a.getZ() + 14;
                        w.setBlock(x, y < 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : y >= HAUT || !dedans ? (y < HAUT ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState() : e.roche.defaultBlockState(), 2);
                    }
                    w.getEntitiesOfClass(ItemEntity.class, new AABB(a).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
                    w.getEntitiesOfClass(Mob.class, new AABB(a).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
                    e.at = a.offset(8, 2, 6);
                    e.coffre = a.offset(6, HAUT, 9);
                    w.setBlock(e.at, e.minerai.defaultBlockState(), 2);
                    w.setBlock(e.coffre, Blocks.CHEST.defaultBlockState(), 2);
                    e.signe = signe(e.minerai);
                    e.robot = robot(w, a.getX() + 3.5, a.getY() + HAUT, a.getZ() + 3.5, e.coffre, new ItemStack(e.signe), e.minerai.defaultBlockState());
                }
            }, 20);
            for (int k = 0; k < 9; k++) {
                final int s = k;
                SkyShots.STEPS.add(mc -> {
                    server.executeBlocking(() -> {
                    for (int n = t * COTE * COTE; n < Math.min(tous.size(), (t + 1) * COTE * COTE); n++) {
                        Essai e = tous.get(n);
                        if (e.pris < 0 && e.robot != null && !e.w.getBlockState(e.at).is(e.minerai)) {
                            e.pris = s;
                        }
                    }
                    });
                    return t * COTE * COTE < tous.size() ? 100 : 1; // (how many there are is known only now)
                });
            }
            dis(server, q -> {
                int bon = 0, total = 0;
                StringBuilder non = new StringBuilder(), vide = new StringBuilder();
                for (int n = t * COTE * COTE; n < Math.min(tous.size(), (t + 1) * COTE * COTE); n++) {
                    Essai e = tous.get(n);
                    total++;
                    IItemHandlerModifiable inv = (IItemHandlerModifiable) Essais.champ(e.robot, "inventory");
                    int porte = 0;
                    for (int c = 0; c < 27; c++) {
                        porte += Minerais.donnent(inv.getStackInSlot(c)).contains(e.minerai) ? inv.getStackInSlot(c).getCount() : 0;
                    }
                    Container c = (Container) e.w.getBlockEntity(e.coffre);
                    int range = 0;
                    for (int x = 0; c != null && x < c.getContainerSize(); x++) {
                        range += Minerais.donnent(c.getItem(x)).contains(e.minerai) ? c.getItem(x).getCount() : 0;
                    }
                    if (e.pris >= 0) {
                        bon++;
                        if (porte + range == 0) {
                            vide.append(nom(e.minerai)).append(" in ").append(nom(e.roche)).append("; ");
                        }
                    } else {
                        pourquoi(e);
                        non.append(nom(e.minerai)).append(" in ").append(nom(e.roche)).append(" shown ").append(e.signe).append(" (").append(Essais.faire(e.robot, "statusKey")).append(", at ")
                                .append(e.robot.blockPosition().subtract(e.at).toShortString()).append("); ");
                    }
                    e.robot.discard();
                }
                if (total > 0) {
                    ok(bon == total, "round " + (t + 1) + ": " + bon + " of " + total + " mined" + (non.isEmpty() ? "" : "; NOT: " + non) + (vide.isEmpty() ? "" : "; mined but nothing brought: " + vide));
                }
            }, 4);
        }
        // without its tempering, the pickaxe does not spoil the black nickel
        Essai[] n = {null};
        dis(server, q -> {
            sans = true;
            Essai e = n[0] = new Essai();
            e.w = Essais253.w;
            e.minerai = dev.behemothmoon.alliances.Alliances.MINERAI.get();
            BlockPos a = new BlockPos(Essais253.o.getX() + 60, 200, Essais253.o.getZ() + 60);
            for (BlockPos x : BlockPos.betweenClosed(a, a.offset(13, HAUT - 1, 13))) {
                e.w.setBlock(x, Blocks.STONE.defaultBlockState(), 2);
            }
            e.at = a.offset(8, 4, 6);
            e.coffre = a.offset(6, HAUT, 9);
            e.w.setBlock(e.at, e.minerai.defaultBlockState(), 2);
            e.w.setBlock(e.coffre, Blocks.CHEST.defaultBlockState(), 2);
            e.robot = robot(e.w, a.getX() + 3.5, a.getY() + HAUT, a.getZ() + 3.5, e.coffre, new ItemStack(Essais253.i("raw_black_nickel").getItem()), e.minerai.defaultBlockState());
            sans = false;
        }, 400);
        dis(server, q -> {
            ok(n[0].w.getBlockState(n[0].at).is(n[0].minerai), "a pickaxe without tempering leaves the black nickel where it is; the robot says " + Essais.faire(n[0].robot, "statusKey"));
            n[0].robot.discard();
        }, 4);
        dis(server, q -> {
            Set<Block> faits = new HashSet<>(), rates = new HashSet<>();
            tous.forEach(e -> (e.pris >= 0 ? faits : rates).add(e.minerai));
            rates.removeAll(faits);
            Set<Block> rf = new HashSet<>(), rr = new HashSet<>();
            tous.forEach(e -> (e.pris >= 0 ? rf : rr).add(e.roche));
            rr.removeAll(rf);
            ok(rates.isEmpty(), "ALL: ores mined by the true robot " + faits.size() + ", never mined " + rates.stream().map(Essais254Robot::nom).toList());
            ok(rr.isEmpty(), "rocks dug by the true robot " + rf.size() + ", never dug " + rr.stream().map(Essais254Robot::nom).toList());
            log("slowest: " + tous.stream().filter(e -> e.pris > 5).map(e -> nom(e.minerai) + " in " + nom(e.roche)).toList());
        }, 4);
    }

    // ------------------------------------------------------------------ in the dimensions themselves

    /** In every dimension: what its ground is made of, which of it the robot cannot dig, and an ore found where the world put it, mined. */
    private static void mondes(MinecraftServer server) {
        List<ServerLevel> l = new ArrayList<>();
        server.getAllLevels().forEach(l::add);
        for (ServerLevel w : l) {
            String nom = w.dimension().location().toString();
            List<Essai> ici = new ArrayList<>();
            dis(server, q -> {
                long debut = System.currentTimeMillis();
                Map<Block, Integer> sol = new HashMap<>();
                Map<Block, List<BlockPos>> mines = new HashMap<>();
                int cx0 = 64, cz0 = 64, r = 3;
                for (int cx = cx0 - r; cx <= cx0 + r && System.currentTimeMillis() - debut < 50_000; cx++) {
                    for (int cz = cz0 - r; cz <= cz0 + r; cz++) {
                        LevelChunk c = w.getChunk(cx, cz);
                        for (int x = 0; x < 16; x++) {
                            for (int z = 0; z < 16; z++) {
                                int h = c.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                                for (int y = w.getMinBuildHeight(); y < h - 2; y++) {
                                    BlockState s = c.getBlockState(new BlockPos(x, y, z));
                                    if (s.isAir() || !s.getFluidState().isEmpty() || s.getBlock().defaultDestroyTime() < 0) {
                                        continue;
                                    }
                                    sol.merge(s.getBlock(), 1, Integer::sum);
                                    if (Minerais.minerai(s)) {
                                        mines.computeIfAbsent(s.getBlock(), k -> new ArrayList<>()).add(new BlockPos((cx << 4) + x, y, (cz << 4) + z));
                                    }
                                }
                            }
                        }
                    }
                }
                int total = sol.values().stream().mapToInt(x -> x).sum();
                int creuse = sol.entrySet().stream().filter(e -> Minerais.roche(e.getKey().defaultBlockState()) || Minerais.minerai(e.getKey().defaultBlockState())).mapToInt(Map.Entry::getValue).sum();
                log(nom + ": ground of " + total + " blocks, the robot digs " + String.format("%.2f%%", 100.0 * creuse / Math.max(1, total)) + "; not: "
                        + sol.entrySet().stream().filter(e -> !Minerais.roche(e.getKey().defaultBlockState()) && !Minerais.minerai(e.getKey().defaultBlockState())).sorted((a, b) -> b.getValue() - a.getValue()).limit(14)
                        .map(e -> nom(e.getKey()) + " " + e.getValue()).toList());
                log(nom + ": ores " + mines.entrySet().stream().sorted((a, b) -> b.getValue().size() - a.getValue().size()).map(e -> nom(e.getKey()) + " " + e.getValue().size()).toList());
                // four robots, each after another ore, set down in a hole eight blocks away from it
                int n = 0;
                Set<Long> pres = new HashSet<>();
                for (var e : mines.entrySet().stream().sorted(Comparator.comparingInt(x -> x.getValue().size())).toList()) {
                    if (n >= 4) {
                        break;
                    }
                    for (BlockPos m : e.getValue()) {
                        int bx = (m.getX() >> 4) - cx0, bz = (m.getZ() >> 4) - cz0;
                        if (Math.abs(bx) > 1 || Math.abs(bz) > 1 || m.getY() < w.getMinBuildHeight() + 8 || mouille(w, m)) {
                            continue;
                        }
                        BlockPos trou = m.offset(6, 0, 5);
                        if (!sec(w, trou) || !pres.add((long) (m.getX() >> 3) << 32 | (m.getZ() >> 3) & 0xffff)) {
                            continue;
                        }
                        for (BlockPos x : BlockPos.betweenClosed(trou.offset(-1, 0, -1), trou.offset(1, 2, 1))) {
                            w.setBlock(x, Blocks.AIR.defaultBlockState(), 2);
                        }
                        for (BlockPos x : BlockPos.betweenClosed(trou.offset(-1, -1, -1), trou.offset(1, -1, 1))) {
                            w.setBlock(x, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                        }
                        for (int cx = (m.getX() >> 4) - 2; cx <= (m.getX() >> 4) + 2; cx++) {
                            for (int cz = (m.getZ() >> 4) - 2; cz <= (m.getZ() >> 4) + 2; cz++) {
                                w.setChunkForced(cx, cz, true);
                            }
                        }
                        Essai s = new Essai();
                        s.w = w;
                        s.minerai = e.getKey();
                        s.at = m;
                        s.coffre = trou.offset(1, 0, 1);
                        w.setBlock(s.coffre, Blocks.CHEST.defaultBlockState(), 2);
                        s.signe = signe(s.minerai);
                        s.robot = robot(w, trou.getX() + 0.5, trou.getY(), trou.getZ() + 0.5, s.coffre, new ItemStack(s.signe), s.minerai.defaultBlockState());
                        ici.add(s);
                        n++;
                        break;
                    }
                }
            }, 1000);
            dis(server, q -> {
                int bon = 0;
                StringBuilder d = new StringBuilder();
                for (Essai e : ici) {
                    IItemHandlerModifiable inv = (IItemHandlerModifiable) Essais.champ(e.robot, "inventory");
                    int porte = 0;
                    for (int c = 0; c < 27; c++) {
                        porte += Minerais.donnent(inv.getStackInSlot(c)).contains(e.minerai) ? inv.getStackInSlot(c).getCount() : 0;
                    }
                    Container c = (Container) w.getBlockEntity(e.coffre);
                    for (int x = 0; c != null && x < c.getContainerSize(); x++) {
                        porte += Minerais.donnent(c.getItem(x)).contains(e.minerai) ? c.getItem(x).getCount() : 0;
                    }
                    bon += porte > 0 ? 1 : 0;
                    d.append(nom(e.minerai)).append(": ").append(porte).append(' ').append(e.signe).append(" brought (").append(Essais.faire(e.robot, "statusKey")).append("); ");
                    e.robot.discard();
                }
                if (ici.isEmpty()) {
                    log(nom + ": no dry ore in these 9 chunks for a robot");
                } else {
                    ok(bon == ici.size(), nom + ": robots that bring back ore where the world put it: " + bon + " of " + ici.size() + ": " + d);
                }
                w.getForcedChunks().forEach(k -> w.setChunkForced(net.minecraft.world.level.ChunkPos.getX(k), net.minecraft.world.level.ChunkPos.getZ(k), false));
            }, 10);
        }
    }

    private static boolean mouille(ServerLevel w, BlockPos m) {
        for (BlockPos x : BlockPos.betweenClosed(m.offset(-2, -2, -2), m.offset(2, 2, 2))) {
            if (!w.getFluidState(x).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** A place to set a robot down: no liquid, and solid ground around. */
    private static boolean sec(ServerLevel w, BlockPos t) {
        int plein = 0;
        for (BlockPos x : BlockPos.betweenClosed(t.offset(-3, -2, -3), t.offset(3, 3, 3))) {
            BlockState s = w.getBlockState(x);
            if (!s.getFluidState().isEmpty() || s.getBlock() instanceof FallingBlock) {
                return false;
            }
            plein += s.isAir() ? 0 : 1;
        }
        return plein > 150;
    }
}
