package dev.behemothmoon.lieux;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.ronde.PierreDeRonde;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** v2.51.0 - the places tried on a server without anyone (.github/workflows/essai-lieux.yml, LIEUX_ESSAI=1); nothing in play. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class EssaiLieux {
    private static final boolean OUI = System.getenv("LIEUX_ESSAI") != null;
    private static final List<String> LIGNES = new ArrayList<>();
    private static List<String> noms;
    private static int rang = -1, attente;
    private static Lieu la;
    private static long debut;

    private EssaiLieux() {
    }

    private static void dire(String s, Object... a) {
        String t = a.length == 0 ? s : String.format(java.util.Locale.ROOT, s, a);
        LIGNES.add(t);
        BehemothMoon.LOGGER.info("[essai] {}", t);
        try {
            Files.write(Path.of("lieux-essai.txt"), LIGNES);
        } catch (java.io.IOException e) {
            BehemothMoon.LOGGER.error("essai", e);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (!OUI || e.phase != TickEvent.Phase.END || e.getServer().getTickCount() < 40) {
            return;
        }
        ServerLevel l = e.getServer().getLevel(Behemoon.LEVEL);
        try {
            if (noms == null) {
                debut(l);
                return;
            }
            if (la == null) {
                if (++rang >= noms.size()) {
                    dire("FIN");
                    e.getServer().halt(false);
                    return;
                }
                la = Lieux.parNom(l, noms.get(rang), BlockPos.ZERO, 9000);
                if (la == null) {
                    dire("%s : AUCUN a moins de 9000 blocs", noms.get(rang));
                    return;
                }
                debut = System.nanoTime();
                int n = 0;
                for (int x = la.zone[0] >> 4; x <= la.zone[2] >> 4; x++) {
                    for (int z = la.zone[1] >> 4; z <= la.zone[3] >> 4; z++) {
                        l.getChunk(x, z);
                        n++;
                    }
                }
                double ms = (System.nanoTime() - debut) / 1e6;
                for (int x = la.zone[0] >> 4; x <= la.zone[2] >> 4; x++) {
                    for (int z = la.zone[1] >> 4; z <= la.zone[3] >> 4; z++) {
                        l.setChunkForced(x, z, true);
                    }
                }
                dire("== %s : %s en %d %d %d, tourne %d ; %d chunks en %.0f ms", noms.get(rang), la.nom(), la.x, la.y, la.z, la.k, n, ms);
                attente = 160;
                return;
            }
            if (--attente > 0) {
                return;
            }
            examiner(l, la);
            for (int x = la.zone[0] >> 4; x <= la.zone[2] >> 4; x++) {
                for (int z = la.zone[1] >> 4; z <= la.zone[3] >> 4; z++) {
                    l.setChunkForced(x, z, false);
                }
            }
            la = null;
        } catch (RuntimeException x) {
            dire("ERREUR %s", x);
            BehemothMoon.LOGGER.error("essai", x);
            la = null;
            if (noms == null) {
                noms = List.of();
            }
        }
    }

    private static void debut(ServerLevel l) {
        noms = new ArrayList<>(Lieux.noms());
        Lieux.Monde w = Lieux.Monde.de(l);
        // how true the curve is, and how high the lands are
        for (Genre.Pays p : Genre.Pays.values()) {
            for (String b : p.biomes) {
                var c = l.findClosestBiome3d(h -> h.is(BehemothMoon.id(b)), new BlockPos(0, 80, 0), 6400, 64, 64);
                if (c == null) {
                    dire("biome %s : introuvable", b);
                    continue;
                }
                BlockPos at = c.getFirst();
                double err = 0, max = 0, biais = 0, sur = 0;
                int n = 0;
                TreeMap<Integer, Integer> h = new TreeMap<>();
                for (int x = -160; x <= 160; x += 32) {
                    for (int z = -160; z <= 160; z += 32) {
                        int X = at.getX() + x, Z = at.getZ() + z;
                        double v = w.haut(X, Z);
                        h.merge((int) Math.floor(v / 10) * 10, 1, Integer::sum);
                        if (Math.abs(x) <= 64 && Math.abs(z) <= 64) {
                            l.getChunk(X >> 4, Z >> 4);
                            int reel = l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, X, Z) - 1;
                            double d = Math.abs(reel - v);
                            biais += reel - v;
                            sur += Math.abs(reel - w.vrai(X, Z));
                            err += d;
                            max = Math.max(max, d);
                            n++;
                        }
                    }
                }
                dire("biome %s en %s : courbe a %.1f bloc pres (au pire %.1f), biais %+.1f, hauteur vraie a %.1f pres ; hauteurs %s", b, at.toShortString(), err / n, max, biais / n, sur / n, h);
            }
        }
        for (Genre g : Genre.values()) {
            long t = System.nanoTime();
            int n = 0, cases = 0, R = g == Genre.ARRIVEE ? 0 : Math.max(1, 2400 / (g.pas * 16));
            StringBuilder s = new StringBuilder();
            for (int a = -R; a <= R; a++) {
                for (int b = -R; b <= R; b++) {
                    cases++;
                    Lieu q = Lieux.dans(w, g, a, b);
                    if (q != null) {
                        n++;
                        if (n <= 6) {
                            s.append(' ').append(q.nom().replaceAll(".*/", "")).append('@').append(q.x).append(',').append(q.y).append(',').append(q.z);
                        }
                    }
                }
            }
            dire("%s : %d pour %d cases, %.0f ms ;%s", g.cle(), n, cases, (System.nanoTime() - t) / 1e6, s);
        }
        BlockPos a = Lieux.autel(l);
        dire("autel d'arrivee : %s, ciel %s", a, a != null && l.canSeeSky(a.above()));
    }

    private static void examiner(ServerLevel l, Lieu q) {
        int bon = 0, faux = 0, coffres = 0, postes = 0, levees = 0, sansTable = 0;
        Map<String, Integer> ecarts = new TreeMap<>();
        for (Lieu.Corps c : q.corps()) {
            BlockState[] e = Pose.etats(c.plan(), c.k());
            int[] r = new int[2];
            Plan p = c.plan();
            for (int a = p.x0; a < p.x0 + p.larg; a++) {
                for (int b = p.z0; b < p.z0 + p.prof; b++) {
                    int x = c.wx(a, b), z = c.wz(a, b);
                    p.colonne(a, b, (y, n, i) -> {
                        for (int k = 0; k < n; k++) {
                            BlockState s = l.getBlockState(new BlockPos(x, c.y() + y + k, z)), v = e[i];
                            if (v == null || s.is(v.getBlock()) || v.isAir() && (s.isAir() || s.getBlock() instanceof PierreDeRonde)) {
                                r[0]++;
                            } else {
                                r[1]++;
                                ecarts.merge(v.getBlock().getDescriptionId().replaceAll(".*\\.", "") + ">" + s.getBlock().getDescriptionId().replaceAll(".*\\.", ""), 1, Integer::sum);
                            }
                        }
                    });
                }
            }
            bon += r[0];
            faux += r[1];
            for (Plan.Marque m : p.butins) {
                var be = l.getBlockEntity(new BlockPos(c.wx(m.x(), m.z()), c.y() + m.y(), c.wz(m.x(), m.z())));
                coffres += be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity t && t.saveWithoutMetadata().getString("LootTable").equals(m.quoi()) ? 1 : 0;
                sansTable += l.getServer().getLootData().getLootTable(new net.minecraft.resources.ResourceLocation(m.quoi())) == LootTable.EMPTY ? 1 : 0;
            }
            for (Plan.Marque m : p.levees) {
                levees += l.getBlockEntity(new BlockPos(c.wx(m.x(), m.z()), c.y() + m.y(), c.wz(m.x(), m.z()))) instanceof dev.behemothmoon.batir.Levee.Entite t && t.saveWithoutMetadata().getString("Troupe").equals(m.quoi()) ? 1 : 0;
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(q.zone[0], q.y - 100, q.zone[1], q.zone[2], Math.min(318, q.y + 130), q.zone[3])) {
            if (p.getY() > l.getMinBuildHeight() && l.getBlockState(p).getBlock() instanceof PierreDeRonde b && b.cache) {
                postes++;
            }
        }
        Map<String, Integer> gens = new TreeMap<>();
        for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(q.zone[0], -64, q.zone[1], q.zone[2], 320, q.zone[3]))) {
            gens.merge(m.getType().toShortString() + (Prisonniers.captif(m) ? "(captif)" : ""), 1, Integer::sum);
        }
        int tb = q.corps().stream().mapToInt(c -> c.plan().butins.length).sum(), tl = q.corps().stream().mapToInt(c -> c.plan().levees.length).sum();
        dire("   blocs justes %d, faux %d %s", bon, faux, ecarts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8).toList());
        dire("   coffres %d/%d (tables absentes %d), brasiers %d/%d, postes %d, gens %s", coffres, tb, sansTable, levees, tl, postes, gens);
        // the ground just outside: a wall of earth or a cliff by its edge?
        int pire = 0;
        for (int i = 0; i < 2; i++) {
            for (int x = q.zone[0]; x < q.zone[2]; x++) {
                int z = i == 0 ? q.zone[1] + 2 : q.zone[3] - 2;
                pire = Math.max(pire, Math.abs(sol(l, x, z) - sol(l, x, z + 3)));
            }
        }
        dire("   marche au bord : %d ; pieces %s", pire, q.village == null ? "-" : q.village.pieces.size() + " " + q.village.forme + " " + q.village.manque);
        image(l, q, rang + "-" + noms.get(rang));
    }

    private static int sol(ServerLevel l, int x, int z) {
        return l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    /** Seen from above, and two slices through its middle. */
    private static void image(ServerLevel l, Lieu q, String nom) {
        int x0 = q.zone[0] - 12, z0 = q.zone[1] - 12, w = q.zone[2] + 12 - x0, d = q.zone[3] + 12 - z0, H = 150;
        for (int cx = x0 >> 4; cx <= x0 + w >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z0 + d >> 4; cz++) {
                l.getChunk(cx, cz);
            }
        }
        BufferedImage im = new BufferedImage(Math.max(w, 1) * 2, (d + 2 * H) * 2, BufferedImage.TYPE_INT_RGB);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int a = 0; a < w; a++) {
            for (int b = 0; b < d; b++) {
                int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + a, z0 + b) - 1;
                int c = couleur(l, m.set(x0 + a, y, z0 + b)), n = l.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + a, z0 + b - 1) - 1;
                carre(im, a, b, ombre(c, y > n ? 1.15 : y < n ? .72 : .95));
            }
            for (int s = 0; s < 2; s++) { // (a slice along x through the middle, one along z)
                for (int h = 0; h < H; h++) {
                    int y = q.y + 95 - h;
                    if (y <= l.getMinBuildHeight() || s == 1 && a >= d) {
                        continue;
                    }
                    m.set(s == 0 ? x0 + a : x0 + w / 2, y, s == 0 ? z0 + d / 2 : z0 + a);
                    BlockState t = l.getBlockState(m);
                    carre(im, a, d + s * H + h, t.isAir() ? 0x9FB4C8 : ombre(couleur(l, m), .9));
                }
            }
        }
        try {
            javax.imageio.ImageIO.write(im, "png", new File("lieux-" + nom + ".png"));
        } catch (java.io.IOException e) {
            dire("image : %s", e);
        }
    }

    private static int couleur(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        int c = s.getMapColor(l, p).col;
        return s.is(Blocks.WATER) ? 0x3E63C8 : c == 0 ? 0x888888 + (s.getBlock().hashCode() & 0x1F1F1F) : c;
    }

    private static int ombre(int c, double k) {
        return (int) Math.min(255, (c >> 16 & 255) * k) << 16 | (int) Math.min(255, (c >> 8 & 255) * k) << 8 | (int) Math.min(255, (c & 255) * k);
    }

    private static void carre(BufferedImage im, int x, int y, int c) {
        for (int i = 0; i < 4; i++) {
            if (x * 2 + 1 < im.getWidth() && y * 2 + 1 < im.getHeight()) {
                im.setRGB(x * 2 + (i & 1), y * 2 + (i >> 1), c);
            }
        }
    }
}
