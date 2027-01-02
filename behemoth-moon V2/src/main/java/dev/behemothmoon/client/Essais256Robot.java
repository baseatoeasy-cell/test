package dev.behemothmoon.client;

import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.robot.Minerais;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.behemothmoon.client.Essais253.dis;
import static dev.behemothmoon.client.Essais253.ici;
import static dev.behemothmoon.client.Essais253.log;
import static dev.behemothmoon.client.Essais253.ok;
import static dev.behemothmoon.client.Essais253.photo;
import static dev.behemothmoon.client.Essais253.regarde;

/** v2.52.0 - test code only: the true Create robot of AutonomRobotic on soul sand, under ores out of its reach, over holes and lava, and in the real Nether. */
final class Essais256Robot {

    private static final class Suivi {
        String nom;
        ServerLevel w;
        Mob robot;
        Block minerai;
        List<BlockPos> ores = new ArrayList<>();
        BlockPos coffre;
        Vec3 avant = Vec3.ZERO;
        int immobile, pire, pris = -1, rendu = -1, planches, lave;
        String ou = "";
        final Map<BlockPos, BlockState> lieu = new HashMap<>();
        BlockPos coin, coin2;
    }

    private Essais256Robot() {
    }

    static void lancer(MinecraftServer server, String part) {
        if (part.contains("monde")) {
            nether(server);
        } else {
            arenes(server);
        }
    }

    private static int porte(Suivi s) {
        IItemHandlerModifiable inv = (IItemHandlerModifiable) Essais.champ(s.robot, "inventory");
        int n = 0;
        for (int c = 0; c < 27; c++) {
            n += Minerais.donnent(inv.getStackInSlot(c)).contains(s.minerai) ? inv.getStackInSlot(c).getCount() : 0;
        }
        return n;
    }

    private static int range(Suivi s) {
        int n = 0;
        if (s.w.getBlockEntity(s.coffre) instanceof Container c) {
            for (int x = 0; x < c.getContainerSize(); x++) {
                n += Minerais.donnent(c.getItem(x)).contains(s.minerai) ? c.getItem(x).getCount() : 0;
            }
        }
        return n;
    }

    /** Every second: does it move, does it dig, has it what it came for? */
    private static void regardeLe(Suivi s, int seconde) {
        if (s.rendu >= 0) {
            return;
        }
        String dit = String.valueOf(Essais.faire(s.robot, "statusKey"));
        boolean bouge = s.robot.position().distanceToSqr(s.avant) > 0.04D || dit.endsWith("mining") && Essais.champ(Essais.champ(Essais.champ(s.robot, "brain"), "mechanical"), "dig") != null;
        s.avant = s.robot.position();
        s.immobile = bouge ? 0 : s.immobile + 1;
        if (s.immobile > s.pire) {
            s.pire = s.immobile;
            s.ou = dit + " on " + s.w.getBlockState(s.robot.blockPosition().below()).getBlock() + " at " + s.robot.blockPosition().toShortString();
        }
        if (s.pris < 0 && porte(s) > 0) {
            s.pris = seconde;
        }
        if (range(s) > 0 && porte(s) == 0) {
            s.rendu = seconde;
        }
    }

    // ------------------------------------------------------------------ five places made for it

    private static Suivi lieu(ServerLevel w, String nom, BlockPos a, int lx, int ly, int lz) {
        Suivi s = new Suivi();
        s.nom = nom;
        s.w = w;
        s.minerai = Blocks.ANCIENT_DEBRIS;
        s.coin = a;
        s.coin2 = a.offset(lx - 1, ly - 1, lz - 1);
        for (BlockPos x : BlockPos.betweenClosed(a.offset(-3, -3, -3), s.coin2.offset(3, 3, 3))) {
            w.setBlock(x, Blocks.AIR.defaultBlockState(), 2);
        }
        return s;
    }

    private static void plein(ServerLevel w, BlockPos a, int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        for (BlockPos x : BlockPos.betweenClosed(a.offset(x0, y0, z0), a.offset(x1, y1, z1))) {
            w.setBlock(x, b.defaultBlockState(), 2);
        }
    }

    private static void pret(Suivi s, BlockPos robot, BlockPos coffre, BlockPos... ores) {
        s.coffre = coffre;
        s.w.setBlock(coffre, Blocks.CHEST.defaultBlockState(), 2);
        for (BlockPos o : ores) {
            s.w.setBlock(o, s.minerai.defaultBlockState(), 2);
            s.ores.add(o);
        }
        for (BlockPos x : BlockPos.betweenClosed(s.coin, s.coin2)) {
            s.lieu.put(x.immutable(), s.w.getBlockState(x));
        }
        s.robot = Essais254Robot.robot(s.w, robot.getX() + 0.5, robot.getY(), robot.getZ() + 0.5, coffre, new ItemStack(Items.ANCIENT_DEBRIS), s.minerai.defaultBlockState());
        s.robot.setInvulnerable(false);
        s.robot.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        s.robot.setHealth(200);
    }

    private static void arenes(MinecraftServer server) {
        List<Suivi> l = new ArrayList<>();
        dis(server, q -> {
            ServerLevel w = Essais253.w;
            int y = 150;
            BlockPos o = new BlockPos(Essais253.o.getX() - 40, y, Essais253.o.getZ() - 40);
            // soul sand, and the ore under it; it is the way in the picture of Alexandre
            Suivi s = lieu(w, "under soul sand", o, 22, 12, 12);
            plein(w, o, 0, 0, 0, 21, 4, 11, Blocks.NETHERRACK);
            plein(w, o, 0, 5, 0, 21, 7, 11, Blocks.SOUL_SAND);
            pret(s, o.offset(3, 8, 5), o.offset(1, 8, 5), o.offset(16, 3, 6), o.offset(17, 3, 6));
            l.add(s);
            // soul sand all along, and the ore beyond a wall of it
            o = o.offset(0, 0, 30);
            s = lieu(w, "behind hills of soul sand", o, 26, 12, 9);
            plein(w, o, 0, 0, 0, 25, 2, 8, Blocks.SOUL_SAND);
            plein(w, o, 8, 3, 0, 12, 4, 8, Blocks.SOUL_SAND);
            plein(w, o, 15, 3, 0, 24, 6, 8, Blocks.SOUL_SAND);
            pret(s, o.offset(3, 3, 4), o.offset(1, 3, 4), o.offset(21, 4, 4));
            l.add(s);
            // high above, in the open air
            o = o.offset(0, 0, 30);
            s = lieu(w, "fourteen blocks above, in the air", o, 22, 24, 15);
            plein(w, o, 0, 0, 0, 21, 2, 14, Blocks.NETHERRACK);
            pret(s, o.offset(3, 3, 7), o.offset(1, 3, 7), o.offset(13, 17, 7), o.offset(13, 18, 7));
            l.add(s);
            // in the ceiling of a cave
            o = o.offset(40, 0, -60);
            s = lieu(w, "in the ceiling of a cave", o, 20, 24, 15);
            plein(w, o, 0, 0, 0, 19, 2, 14, Blocks.NETHERRACK);
            plein(w, o, 0, 19, 0, 19, 23, 14, Blocks.NETHERRACK);
            pret(s, o.offset(3, 3, 7), o.offset(1, 3, 7), o.offset(10, 20, 7), o.offset(11, 21, 7), o.offset(10, 21, 8));
            l.add(s);
            // across a chasm
            o = o.offset(0, 0, 30);
            s = lieu(w, "across a chasm", o, 26, 14, 9);
            plein(w, o, 0, 0, 0, 7, 6, 8, Blocks.NETHERRACK);
            plein(w, o, 16, 0, 0, 25, 6, 8, Blocks.NETHERRACK);
            pret(s, o.offset(3, 7, 4), o.offset(1, 7, 4), o.offset(21, 5, 4));
            l.add(s);
            // across a lake of lava, that must still be there afterwards
            o = o.offset(0, 0, 30);
            s = lieu(w, "across a lake of lava", o, 26, 12, 11);
            plein(w, o, 0, 0, 0, 25, 4, 10, Blocks.NETHERRACK);
            plein(w, o, 8, 3, 1, 15, 4, 9, Blocks.LAVA);
            plein(w, o, 8, 5, 0, 15, 11, 0, Blocks.BEDROCK);
            plein(w, o, 8, 5, 10, 15, 11, 10, Blocks.BEDROCK);
            plein(w, o, 8, 11, 0, 15, 11, 10, Blocks.BEDROCK);
            pret(s, o.offset(3, 5, 5), o.offset(1, 5, 5), o.offset(21, 2, 5));
            l.add(s);
        }, 5);
        for (int t = 1; t <= 150; t++) {
            int n = t;
            dis(server, q -> l.forEach(s -> {
                regardeLe(s, n);
                int p = 0;
                for (BlockPos x : s.lieu.keySet()) {
                    p += s.w.getBlockState(x).is(ModBlocks.PLANCHES.get()) ? 1 : 0;
                }
                s.planches = Math.max(s.planches, p);
            }), 20);
            if (t == 14 || t == 30) {
                dis(server, q -> {
                    Suivi s = l.get(2);
                    Vec3 r = s.robot.position();
                    regarde(server, r.add(-9, 2, -9), r.add(0, 1, 0));
                }, 12);
                Essais250.hud(false);
                photo("robot_monte_" + t);
                Essais250.hud(true);
            }
        }
        dis(server, q -> l.forEach(s -> ok(s.pris >= 0 && s.rendu >= 0 && s.robot.isAlive() && s.pire < 12, s.nom + ": dug at " + s.pris + " s, in the chest at " + s.rendu + " s (" + range(s) + " of " + s.ores.size() + "), longest stop " + s.pire + " s ("
                + s.ou + "), up to " + s.planches + " planks at once, health " + s.robot.getHealth() + ", now " + Essais.faire(s.robot, "statusKey") + " at " + s.robot.blockPosition().subtract(s.coin).toShortString()))), 1600);
        dis(server, q -> l.forEach(s -> {
            int p = 0, autre = 0;
            Map<String, Integer> quoi = new HashMap<>();
            for (var e : s.lieu.entrySet()) {
                BlockState x = s.w.getBlockState(e.getKey());
                p += x.is(ModBlocks.PLANCHES.get()) ? 1 : 0;
                if (!e.getValue().getFluidState().isEmpty() && x != e.getValue() || e.getValue().isAir() && !x.isAir()) {
                    autre++;
                    quoi.merge(e.getValue() + " -> " + x, 1, Integer::sum);
                }
            }
            ok(p == 0 && autre == 0, s.nom + ", 80 s later: " + p + " planks left, places not as they were " + quoi);
            s.robot.discard();
        }), 10);
        // the player breaks them: nothing falls
        dis(server, q -> {
            BlockPos at = Essais253.o.offset(0, 0, 3);
            Essais253.w.setBlock(at, ModBlocks.PLANCHES.get().defaultBlockState(), 3);
            q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            boolean b = q.gameMode.destroyBlock(at);
            ok(b && Essais253.w.getBlockState(at).isAir() && Essais253.parTerre(8).isEmpty(), "broken by a player, they drop nothing: " + Essais253.parTerre(8));
            for (int k = 0; k < 3; k++) {
                Essais253.w.setBlock(Essais253.o.offset(1 - k, 0, 4), ModBlocks.PLANCHES.get().defaultBlockState().setValue(dev.behemothmoon.robot.Planches.USURE, k), 3);
            }
            regarde(server, ici(0, 0.2, 1.4), ici(0, 0.5, 4));
        }, 12);
        Essais250.hud(false);
        photo("planches");
        Essais250.hud(true);
    }

    // ------------------------------------------------------------------ the Nether itself: the soul sand valleys

    private static void nether(MinecraftServer server) {
        List<Suivi> l = new ArrayList<>();
        dis(server, q -> {
            ServerLevel w = server.getLevel(Level.NETHER);
            int n = 0;
            for (int essai = 0; essai < 12 && n < 5; essai++) {
                BlockPos de = new BlockPos(essai * 700 - 3000, 60, essai % 3 * 900);
                var ou = w.findClosestBiome3d(h -> h.is(Biomes.SOUL_SAND_VALLEY), de, 1200, 32, 64);
                if (ou == null) {
                    continue;
                }
                BlockPos la = ou.getFirst();
                BlockPos sol = null;
                for (int x = -24; x <= 24 && sol == null; x += 3) {
                    for (int z = -24; z <= 24 && sol == null; z += 3) {
                        for (int y = 40; y < 100 && sol == null; y++) {
                            BlockPos p = new BlockPos(la.getX() + x, y, la.getZ() + z);
                            boolean bon = w.getBiome(p).is(Biomes.SOUL_SAND_VALLEY);
                            for (BlockPos c : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, -1, 2))) {
                                bon &= w.getBlockState(c).is(Blocks.SOUL_SAND);
                            }
                            for (BlockPos c : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 3, 2))) {
                                bon &= w.getBlockState(c).isAir();
                            }
                            sol = bon ? p : null;
                        }
                    }
                }
                if (sol == null) {
                    continue;
                }
                for (int cx = (sol.getX() >> 4) - 3; cx <= (sol.getX() >> 4) + 3; cx++) {
                    for (int cz = (sol.getZ() >> 4) - 3; cz <= (sol.getZ() >> 4) + 3; cz++) {
                        w.setChunkForced(cx, cz, true);
                        w.getChunk(cx, cz);
                    }
                }
                Suivi s = new Suivi();
                s.w = w;
                s.minerai = n < 3 ? Blocks.ANCIENT_DEBRIS : n == 3 ? Blocks.NETHER_QUARTZ_ORE : Blocks.NETHER_GOLD_ORE;
                s.nom = "soul sand valley " + sol.toShortString();
                s.coffre = sol.offset(2, 0, 0);
                w.setBlock(s.coffre, Blocks.CHEST.defaultBlockState(), 2);
                s.robot = Essais254Robot.robot(w, sol.getX() + 0.5, sol.getY() - 0.125, sol.getZ() + 0.5, s.coffre, new ItemStack(s.minerai), s.minerai.defaultBlockState());
                l.add(s);
                n++;
            }
            log("soul sand valleys found: " + l.size());
        }, 60);
        for (int t = 1; t <= 300; t++) {
            int n = t;
            dis(server, q -> l.forEach(s -> {
                int rendu = s.rendu;
                regardeLe(s, n);
                s.rendu = -1; // (it goes on after its first delivery)
                if (rendu < 0 && range(s) > 0 && s.lave == 0) {
                    s.lave = n;
                }
                if (n % 60 == 0) {
                    log(s.nom + " at " + n + " s: " + s.robot.blockPosition().toShortString() + " " + Essais.faire(s.robot, "statusKey") + ", carries " + porte(s) + ", in the chest " + range(s));
                }
            }), 20);
        }
        dis(server, q -> {
            for (Suivi s : l) {
                String dit = String.valueOf(Essais.faire(s.robot, "statusKey"));
                ok(porte(s) + range(s) > 0 && s.pire < 25, s.nom + ", " + s.minerai + ": first dug at " + s.pris + " s, after five minutes " + (porte(s) + range(s)) + " (in the chest " + range(s) + "), longest stop " + s.pire + " s (" + s.ou + "), now " + dit);
                s.robot.discard();
            }
            ServerLevel w = server.getLevel(Level.NETHER);
            w.getForcedChunks().forEach(k -> w.setChunkForced(net.minecraft.world.level.ChunkPos.getX(k), net.minecraft.world.level.ChunkPos.getZ(k), false));
        }, 10);
    }
}
