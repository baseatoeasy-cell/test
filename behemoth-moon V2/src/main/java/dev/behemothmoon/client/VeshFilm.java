package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.vesh.AncreVesh;
import dev.behemothmoon.vesh.CoeurTombe;
import dev.behemothmoon.vesh.LuneVesh;
import dev.behemothmoon.vesh.Siege;
import dev.behemothmoon.vesh.VeshRegistre;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.IntConsumer;

/** Never runs in a normal game (see KharZuulFilm): the night of Vesh, from the moonrise to the fallen heart, filmed in the real game. */
final class VeshFilm {

    private static final boolean VUES = Boolean.getBoolean("behemothmoon.skyshots.film.court");
    private static volatile BlockPos rive, plaine, mur = BlockPos.ZERO;
    /** (the short film: these moments only, the rest of the night goes by unseen) */
    private static final java.util.Set<String> COURT = java.util.Set.of("sa garde", "la lune se brise", "on l'ouvre", "le jour se leve", "la Main", "l'almanach", "JEI, les braises");
    /** What the eyes follow. */
    private static volatile Vec3 vise;

    private VeshFilm() {
    }

    static Vec3 vise() {
        return vise;
    }

    private static void log(String s) {
        BehemothMoon.LOGGER.info("[SkyShots] film: {}", s);
    }

    private static void moment(String nom, double s, boolean f, Runnable debut, IntConsumer chaque) {
        KharZuulFilm.moment(nom, s, f && (KharZuulFilm.PACK || !VUES || COURT.contains(nom)), debut, chaque);
    }

    private static boolean mer(ServerLevel w, int x, int z) {
        Holder<Biome> b = w.getUncachedNoiseBiome(x >> 2, 16, z >> 2);
        return b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER);
    }

    private static boolean ras(ServerLevel w, int x, int z) {
        Holder<Biome> b = w.getUncachedNoiseBiome(x >> 2, 16, z >> 2);
        return b.is(net.minecraft.world.level.biome.Biomes.PLAINS) || b.is(net.minecraft.world.level.biome.Biomes.SUNFLOWER_PLAINS) || b.is(net.minecraft.world.level.biome.Biomes.SAVANNA) || b.is(net.minecraft.world.level.biome.Biomes.DESERT)
                || b.is(net.minecraft.world.level.biome.Biomes.MEADOW);
    }

    private static int haut(ServerLevel w, int x, int z) {
        return w.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
    }

    private static boolean sec(ServerLevel w, int x, int y, int z) {
        return w.getFluidState(new BlockPos(x, y, z)).isEmpty();
    }

    /** A shore with the sea to the east, where the moon rises; a plain, flat all round. */
    private static void chercher(ServerLevel w) {
        for (int r = 0; r < 6000 && (rive == null || plaine == null); r += 32) {
            for (int k = 0; k < Math.max(1, r / 6); k++) {
                double a = 6.283 * k / Math.max(1, r / 6);
                int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a));
                if (rive == null && !mer(w, x, z) && mer(w, x + 26, z) && mer(w, x + 60, z) && mer(w, x + 100, z) && mer(w, x + 70, z + 40) && mer(w, x + 70, z - 40)) {
                    for (int q = x + 16; q > x - 48 && rive == null; q -= 2) { // (from the sea back to the first dry ground that sees it)
                        int h = haut(w, q, z);
                        boolean libre = h > 62 && h < 72 && sec(w, q, h, z);
                        for (int v = 3; v < 90 && libre; v += 6) {
                            libre = haut(w, q + v, z) <= h && haut(w, q + v, z + v / 3) <= h + 1 && haut(w, q + v, z - v / 3) <= h + 1;
                        }
                        if (libre) {
                            rive = new BlockPos(q, h + 1, z);
                        }
                    }
                }
                if (plaine == null && ras(w, x, z)) {
                    boolean b = true;
                    for (int q = 0; q < 8 && b; q++) {
                        b = ras(w, x + (int) (62 * Math.cos(q * 0.785)), z + (int) (62 * Math.sin(q * 0.785)));
                    }
                    int h = b ? haut(w, x, z) : 0;
                    b &= h > 63 && h < 90 && sec(w, x, h, z);
                    for (int q = 0; q < 24 && b; q++) { // (dry and nearly flat, as far as the anchors fall)
                        int d = 14 + 20 * (q / 8), xx = x + (int) (d * Math.cos(q * 0.785)), zz = z + (int) (d * Math.sin(q * 0.785)), hh = haut(w, xx, zz);
                        b = Math.abs(hh - h) < 8 && sec(w, xx, hh, zz);
                    }
                    if (b) {
                        plaine = new BlockPos(x, h + 1, z);
                    }
                }
            }
        }
        log("rive " + rive + ", plaine " + plaine);
    }

    private static void aller(BlockPos q, float yaw, float pitch) {
        KharZuulFilm.serveur((p, k) -> {
            BlockPos o = q == null ? new BlockPos(0, 100, 0) : q;
            int y = p.serverLevel().getChunk(o.getX() >> 4, o.getZ() >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o.getX() & 15, o.getZ() & 15) + 1;
            p.connection.teleport(o.getX() + 0.5, y, o.getZ() + 0.5, yaw, pitch);
            p.setDeltaMovement(Vec3.ZERO);
        });
    }

    private static void solide(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 3, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, -1, 3, false, false, false));
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    private static void tenir(int i) {
        if (i % 5 == 0) {
            KharZuulFilm.serveur((p, k) -> {
                p.setHealth(p.getMaxHealth());
                p.clearFire();
            });
        }
        if (i % 40 == 20) {
            KharZuulFilm.serveur((p, k) -> LuneVesh.sieges().forEach(s -> log("siege : " + s.etat())));
        }
    }

    private static Siege siege() {
        List<Siege> l = LuneVesh.sieges();
        return l.isEmpty() ? null : l.get(0);
    }

    /** Set down some way from a point, turned towards it, the moon behind it if one can. */
    private static void devant(Vec3 c, double loin, double haut) {
        KharZuulFilm.serveur((p, k) -> {
            // (from the side from which one sees it whole: no hill between, about as high, the moon behind it if one can)
            Vec3 o = c;
            double note = Double.MAX_VALUE;
            for (int i = 0; i < 16; i++) {
                double an = Math.PI + (i % 2 == 0 ? 1 : -1) * 0.39 * ((i + 1) / 2), x = c.x + Math.cos(an) * loin, z = c.z + Math.sin(an) * loin;
                int h = haut(p.serverLevel(), (int) Math.floor(x), (int) Math.floor(z)) + 1;
                Vec3 oeil = new Vec3(x, h + 1.7, z);
                boolean vu = true;
                for (double b : haut < 2 ? new double[]{0.7, 1.6} : new double[]{1.2, 4, 7}) {
                    vu &= p.level().clip(new net.minecraft.world.level.ClipContext(oeil, c.add(oeil.subtract(c).multiply(1, 0, 1).normalize().scale(2)).add(0, b, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
                }
                double n = 0.6 * i + 2 * Math.abs(h - c.y) + (vu ? 0 : 60) + (sec(p.serverLevel(), (int) Math.floor(x), h - 1, (int) Math.floor(z)) ? 0 : 200);
                if (n < note) {
                    note = n;
                    o = new Vec3(x, h, z);
                }
            }
            p.connection.teleport(o.x, o.y + 0.1, o.z, (float) Math.toDegrees(Math.atan2(-(c.x - o.x), c.z - o.z)), -6);
            p.setDeltaMovement(Vec3.ZERO);
            vise = c.add(0, haut, 0);
        });
    }

    static void scenario(Minecraft mc) {
        if (VeshReprise.OUI) {
            moment("rien", 1, false, null, null);
            return;
        }
        moment("voyage", 16, false, () -> {
            LuneVesh.retenue = true;
            mc.options.hideGui = false;
            mc.options.bobView().set(true);
            mc.options.renderDistance().set(KharZuulFilm.PACK ? 6 : 10);
            for (String o : new String[]{"gamemode creative @s", "execute in minecraft:overworld run tp @s 0 160 0", "time set 9000", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false", "gamerule announceAdvancements false",
                    "gamerule doWeatherCycle false", "weather clear", "gamerule keepInventory true", "difficulty hard"}) {
                KharZuulFilm.ordre(o);
            }
            KharZuulFilm.serveur((p, k) -> chercher(p.serverLevel()));
        }, null);
        moment("la rive", 14, false, () -> aller(rive, -90, -14), null);
        moment("ce soir", 3, false, () -> KharZuulFilm.ordre("behemothmoon vesh ce_soir"), i -> {
            if (i == 30) {
                KharZuulFilm.serveur((p, k) -> p.serverLevel().setDayTime(Math.floorDiv(p.serverLevel().getDayTime(), 24000L) * 24000L + 13350));
            }
        });
        moment("l'attendre", 90, false, () -> KharZuulFilm.fixer(-90, -9), i -> {
            if (dev.behemothmoon.client.fx.VeshCiel.depuis() > 6) {
                KharZuulFilm.passer = true;
            }
        });
        moment("elle se leve", 8, true, null, i -> KharZuulFilm.fixer(-90, -8));
        moment("elle monte, sans film", 12, false, null, null);
        moment("elle monte", 7, true, null, i -> KharZuulFilm.fixer(-90, -13 - 0.05F * i));
        moment("elle monte encore, sans film", 12, false, null, null);
        moment("elle est la", 7, true, null, i -> KharZuulFilm.fixer(-90 + 0.10F * (i - 60), i < 100 ? -16 : -4));
        moment("la terre", 6.5, true, null, i -> KharZuulFilm.fixer(-90 + 1.4F * i, -3));
        if (Boolean.getBoolean("behemothmoon.skyshots.film.essai")) {
            return;
        }
        moment("la plaine", 14, false, () -> {
            aller(plaine, -90, -10);
            KharZuulFilm.serveur((p, k) -> {
                KharZuulFilm.equiper(p);
                solide(p);
            });
        }, null);
        moment("le siege, avant", 2, false, null, null);
        moment("le siege", 4.4, true, () -> {
            LuneVesh.retenue = false;
            KharZuulFilm.fixer(-90, -14);
        }, VeshFilm::tenir);
        moment("on attend l'ancre", 12, false, null, i -> {
            Siege s = siege();
            if (s != null && !s.chutes().isEmpty()) {
                KharZuulFilm.fixer();
                devant(s.chutes().get(0), 24, 7);
                KharZuulFilm.passer = true;
            }
        });
        moment("une ancre tombe", 5, true, null, VeshFilm::tenir);
        moment("vers une ancre", 3, false, () -> KharZuulFilm.serveur((p, k) -> {
            Siege s = siege();
            log("ancres : " + (s == null ? "pas de siege" : s.ancres()));
            if (s != null && !s.ancres().isEmpty()) {
                devant(s.ancres().get(0), 14, 4.2);
            }
        }), VeshFilm::tenir);
        moment("sa garde", 9, true, null, VeshFilm::tenir);
        // (not filmed: a wall between a Titan and the player, then what is left of it)
        moment("un mur devant le Titan", 13, false, () -> KharZuulFilm.serveur((p, k) -> {
            ServerLevel w = p.serverLevel();
            var m = w.getEntitiesOfClass(dev.behemothmoon.creature.KorvathTitan.class, new AABB(p.blockPosition()).inflate(170), LuneVesh::tient).stream().findFirst().orElse(null);
            log("titan : " + m);
            if (m == null) {
                return;
            }
            BlockPos o = m.blockPosition();
            int y = o.getY();
            for (BlockPos q : BlockPos.betweenClosed(o.offset(-4, 0, -4), o.offset(14, 5, 4))) {
                w.setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            for (BlockPos q : BlockPos.betweenClosed(o.offset(-4, -1, -4), o.offset(14, -1, 4))) {
                w.setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
            for (BlockPos q : BlockPos.betweenClosed(o.offset(5, 0, -4), o.offset(5, 4, 4))) {
                w.setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState());
            }
            mur = o.offset(5, 0, 0);
            p.connection.teleport(o.getX() + 10.5, y, o.getZ() + 0.5, 90, 0);
            m.setTarget(p);
        }), i -> {
            tenir(i);
            if (i % 60 == 59) {
                KharZuulFilm.serveur((p, k) -> {
                    int n = 0;
                    for (BlockPos q : BlockPos.betweenClosed(mur.offset(0, 0, -4), mur.offset(0, 4, 4))) {
                        n += p.serverLevel().getBlockState(q).is(net.minecraft.world.level.block.Blocks.COBBLESTONE) ? 1 : 0;
                    }
                    log("mur : il reste " + n + "/45 blocs");
                });
            }
        });
        moment("la garde tombee, avant", 1.5, false, () -> KharZuulFilm.serveur((p, k) -> {
            Siege s = siege();
            if (s != null) {
                s.sansGarde(p.serverLevel());
                devant(s.ancres().get(0), 9, 4.2);
            }
        }), VeshFilm::tenir);
        moment("on la frappe", 4, true, null, i -> {
            tenir(i);
            if (i % 9 == 4) {
                KharZuulFilm.serveur((p, k) -> {
                    AncreVesh a = p.serverLevel().getEntitiesOfClass(AncreVesh.class, new AABB(p.blockPosition()).inflate(30)).stream().findFirst().orElse(null);
                    if (a != null) {
                        a.hurt(p.damageSources().playerAttack(p), 60);
                    }
                });
            }
        });
        moment("elle cede", 5, true, () -> KharZuulFilm.ordre("behemothmoon vesh avancer"), VeshFilm::tenir);
        moment("le poing, avant", 2, false, () -> {
            vise = null;
            KharZuulFilm.serveur((p, k) -> {
                BlockPos q = plaine;
                if (siege() != null) {
                    siege().sansPoing(p.serverLevel());
                }
                p.serverLevel().getEntitiesOfClass(dev.behemothmoon.vesh.PoingDeVesh.class, new AABB(p.blockPosition()).inflate(160)).forEach(net.minecraft.world.entity.Entity::discard);
                p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(160), LuneVesh::tient).forEach(net.minecraft.world.entity.Entity::discard);
                p.connection.teleport(q.getX() + 0.5, haut(p.serverLevel(), q.getX(), q.getZ()) + 1.05, q.getZ() + 0.5, -90, -10);
            });
            KharZuulFilm.fixer(-90, -14);
        }, VeshFilm::tenir);
        moment("le poing", 5.2, true, () -> KharZuulFilm.ordre("behemothmoon vesh poing"), i -> {
            tenir(i);
            KharZuulFilm.fixer(-90, i < 44 ? -26 : -8);
        });
        moment("les autres", 6, false, () -> KharZuulFilm.ordre("behemothmoon vesh avancer"), i -> {
            tenir(i);
            if (i == 60) {
                KharZuulFilm.ordre("behemothmoon vesh avancer");
            }
        });
        moment("avant le bras", 2, false, null, VeshFilm::tenir);
        moment("le bras droit", 12, true, null, i -> {
            tenir(i);
            Siege s = siege();
            Vec3 b = s == null ? null : s.descente();
            if (b != null) {
                KharZuulFilm.fixer();
                vise = b.add(0, 2.4, 0);
            }
        });
        moment("contre lui", 7, true, null, i -> {
            tenir(i);
            Siege s = siege();
            Vec3 b = s == null ? null : s.lieuBras();
            if (b != null) {
                vise = b.add(0, 2.2, 0);
            }
        });
        moment("il tombe", 2.2, true, () -> KharZuulFilm.ordre("behemothmoon vesh avancer"), VeshFilm::tenir);
        moment("la lune se brise", 14, true, () -> {
            vise = null;
            KharZuulFilm.fixer(-90, -21);
        }, i -> {
            var c = coeur(mc);
            if (c != null) {
                KharZuulFilm.fixer();
                vise = c.position().add(0, 1, 0);
            }
        });
        moment("vers le coeur", 1.5, false, () -> KharZuulFilm.serveur((p, k) -> p.serverLevel().getEntitiesOfClass(CoeurTombe.class, new AABB(p.blockPosition()).inflate(60)).stream().findFirst().ifPresent(c -> devant(c.position(), 4.2, 1))), null);
        moment("le coeur", 3, true, null, null);
        moment("on l'ouvre", 3.5, true, () -> KharZuulFilm.serveur((p, k) -> p.serverLevel().getEntitiesOfClass(CoeurTombe.class, new AABB(p.blockPosition()).inflate(20)).stream().findFirst().ifPresent(c -> {
            c.interact(p, InteractionHand.MAIN_HAND);
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                if (!p.getInventory().getItem(i).isEmpty()) {
                    log("dans le sac : " + p.getInventory().getItem(i));
                }
            }
        })), null);
        moment("le jour se leve", 8, true, () -> {
            vise = null;
            KharZuulFilm.fixer(-90, -12);
        }, i -> {
            if (i == 150) {
                KharZuulFilm.serveur((p, k) -> log("jour : heure " + p.serverLevel().getDayTime() % 24000 + ", gloire " + dev.behemothmoon.world.MoonTracker.isGloryDay(p.serverLevel()) + ", lune " + LuneVesh.levee(p.serverLevel()) + ", effets " + p.getActiveEffects().stream().map(x -> x.getDescriptionId() + " " + (x.getAmplifier() + 1)).toList()));
            }
        });
        moment("la Main, avant", 2, false, () -> {
            vise = null;
            KharZuulFilm.serveur((p, k) -> {
                p.clearFire();
                p.serverLevel().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new AABB(plaine).inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
                p.connection.teleport(plaine.getX() + 0.5, haut(p.serverLevel(), plaine.getX(), plaine.getZ()) + 1.1, plaine.getZ() + 0.5, -90, 2);
                p.setPos(plaine.getX() + 0.5, haut(p.serverLevel(), plaine.getX(), plaine.getZ()) + 1.1, plaine.getZ() + 0.5);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VeshRegistre.MAIN.get()));
                p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
                ServerLevel w = p.serverLevel();
                // (somewhere in sight, on ground that does not hide them)
                Vec3 oeil = new Vec3(plaine.getX() + 0.5, haut(w, plaine.getX(), plaine.getZ()) + 2.6, plaine.getZ() + 0.5);
                double x = plaine.getX() + 17.5, z = plaine.getZ() + 0.5, note = Double.MAX_VALUE;
                for (int i = 0; i < 96; i++) {
                    double an = 0.262 * (i % 24), d = 12 + 2.5 * (i / 24), px = oeil.x + Math.cos(an) * d, pz = oeil.z + Math.sin(an) * d;
                    int h = haut(w, (int) Math.floor(px), (int) Math.floor(pz)), ecart = 0;
                    for (int q = 0; q < 9; q++) {
                        ecart += Math.abs(haut(w, (int) Math.floor(px) + 2 * (q % 3) - 2, (int) Math.floor(pz) + 2 * (q / 3) - 2) - h);
                    }
                    boolean vu = w.clip(new net.minecraft.world.level.ClipContext(oeil, new Vec3(px, h + 1.4, pz), net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.ANY, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
                    double n = 3 * ecart + (vu ? 0 : 100) + (Math.cos(an) > 0 ? 0 : 6);
                    if (n < note) {
                        note = n;
                        x = px;
                        z = pz;
                    }
                }
                log("cible en " + x + " " + z + ", note " + note);
                for (int i = 0; i < 4; i++) {
                    var m = dev.behemothmoon.registry.ModCreatures.TYPES.get("legionnaire_de_ligne").get().create(w);
                    double mx = x - 1.2 + (i % 2) * 2.4, mz = z - 2.4 + 1.6 * i;
                    m.moveTo(mx, haut(w, (int) Math.floor(mx), (int) Math.floor(mz)) + 1, mz, 90, 0);
                    m.setNoAi(true);
                    m.setPersistenceRequired();
                    log("soldat pose : " + w.addFreshEntity(m) + " en " + m.position());
                }
                vise = new Vec3(x, haut(w, (int) Math.floor(x), (int) Math.floor(z)) + 1.7, z);
            });
            KharZuulFilm.fixer();
        }, null);
        moment("la Main", 5.4, true, null, i -> {
            if (i == 14 || i == 90) {
                KharZuulFilm.serveur((p, k) -> log("soldats : " + p.serverLevel().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new AABB(p.blockPosition()).inflate(40)).stream().map(m -> m.getType().toShortString() + " " + Math.round(m.getHealth())).toList()
                        + ", poings " + p.serverLevel().getEntitiesOfClass(dev.behemothmoon.vesh.PoingDeVesh.class, new AABB(p.blockPosition()).inflate(80)).size() + ", regard " + p.getXRot() + " " + p.getYRot()));
            }
            if (i == 14) {
                log("la Main : " + mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND) + ", regard " + mc.player.getXRot() + " " + mc.player.getYRot());
            }
        });
        moment("l'almanach, avant", 1.5, false, () -> KharZuulFilm.serveur((p, k) -> dev.behemothmoon.network.BMNetwork.openAlmanac(p, dev.behemothmoon.world.LunarReport.almanacData(p.server.overworld(), p))), i -> {
            if (i == 20) {
                AlmanacScreen.feuille(AlmanacScreen.codex(), 0);
            }
        });
        moment("l'almanach", 7, true, null, i -> {
            if (i == 40) {
                AlmanacScreen.feuille(AlmanacScreen.codex(), 1);
            } else if (i == 90) {
                AlmanacScreen.feuille(AlmanacScreen.sceaux(), 10);
            }
        });
        moment("on le ferme", 0.5, false, () -> mc.setScreen(null), null);
        // the embers of Vesh in JEI (when it is there): U on an ember, then each page
        if (net.minecraftforge.fml.ModList.get().isLoaded("jei")) {
            moment("JEI, les braises", 26, true, () -> log("JEI : " + dev.behemothmoon.compat.BehemoonJei.showUses(new ItemStack(VeshRegistre.BRAISE.get()))), i -> {
                if (i == 20) {
                    dev.behemothmoon.compat.BehemoonJei.montrerBraises(false);
                } else if (i > 20 && i % 120 == 20) {
                    log("JEI, onglet suivant : " + dev.behemothmoon.compat.BehemoonJei.montrerBraises(true));
                } else if (i > 20 && i % 40 == 20 && mc.screen != null) {
                    mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN, 0, 0);
                }
            });
            moment("JEI ferme", 0.5, false, () -> mc.setScreen(null), null);
        }
        moment("fin", 1, false, () -> KharZuulFilm.serveur((p, k) -> {
            log("coeurs, avant " + p.getMaxHealth());
            KharZuulFilm.ordre("behemothmoon vesh coeurs 4");
        }), null);
        if (net.minecraftforge.fml.ModList.get().isLoaded("paliers")) {
            // for whom the moon rises: beaten or not, Ascendant (5) or Astral Hero (6)
            String[] pas = {"paliers set @s 6", "advancement grant @s only behemothmoon:kharzuul_first_victory", "paliers set @s 5", "paliers set @s 6"};
            for (int q = 0; q <= pas.length; q++) {
                int n = q;
                moment("palier " + n, 1.5, false, () -> KharZuulFilm.serveur((p, k) -> {
                    var d = dev.behemothmoon.vesh.VeshDonnees.de(p.serverLevel());
                    if (n == 0) {
                        d.vainqueurs.clear();
                        d.essais.clear();
                    }
                    log("palier, avant le pas " + n + " : prete " + LuneVesh.pret(p) + ", ouverte " + d.ouverte + ", chance " + LuneVesh.chance(p.serverLevel()));
                    if (n < pas.length) {
                        KharZuulFilm.ordre(pas[n]);
                    }
                }), null);
            }
            moment("palier, fin", 6, false, null, null);
            moment("palier, ouverte", 0.5, false, () -> KharZuulFilm.serveur((p, k) -> log("palier, fin : prete " + LuneVesh.pret(p) + ", ouverte " + dev.behemothmoon.vesh.VeshDonnees.de(p.serverLevel()).ouverte + ", chance " + LuneVesh.chance(p.serverLevel()))), null);
        }
        moment("les rangs", 1, false, () -> KharZuulFilm.serveur((p, k) -> rangs(p)), null);
        moment("fin des fins", 1, false, () -> KharZuulFilm.serveur((p, k) -> log("coeurs, apres " + p.getMaxHealth())), null);
    }

    /** The embers at the anvils, and what a rank is worth in a blow given and received. */
    private static void rangs(ServerPlayer p) {
        ItemStack epee = new ItemStack(dev.behemothmoon.heritage.Heritages.objet("legion_sword"));
        for (int i = 1; i <= 4; i++) {
            var m = new net.minecraft.world.inventory.AnvilMenu(0, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL);
            m.getSlot(0).set(epee.copy());
            m.getSlot(1).set(new ItemStack(VeshRegistre.BRAISE.get(), 5));
            ItemStack o = m.getSlot(2).getItem();
            StringBuilder t = new StringBuilder();
            for (var g : dev.behemothmoon.camp.RegionAnvil.Kind.values()) {
                var q = dev.behemothmoon.camp.AnvilWork.compute(p, g, g == dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE ? dev.behemothmoon.camp.AnvilWork.Mode.FORGE : dev.behemothmoon.camp.AnvilWork.Mode.FUSION, epee.copy(), new ItemStack(VeshRegistre.BRAISE.get(), 5), null);
                t.append(' ').append(g).append(" rang ").append(dev.behemothmoon.vesh.Braises.rang(q.out())).append(" pour ").append(q.cost()).append(" niveaux et ").append(q.material()).append(" braises;");
            }
            log("enclume " + i + " : rang " + dev.behemothmoon.vesh.Braises.rang(o) + ", " + m.getCost() + " niveaux, " + m.repairItemCountCost + " braises ;" + t);
            epee = o.isEmpty() ? epee : o.copy();
        }
        log("une epee ordinaire : " + dev.behemothmoon.vesh.Braises.recoit(new ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD)));
        for (int j = 0; j < 4; j++) {
            var z = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
            z.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            z.setHealth(1000);
            p.setItemInHand(InteractionHand.MAIN_HAND, j == 1 ? epee : new ItemStack(dev.behemothmoon.heritage.Heritages.objet("legion_sword")));
            if (j >= 2) {
                int n = 0;
                for (String q : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                    z.setItemSlot(new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}[n++],
                            dev.behemothmoon.vesh.Braises.avec(new ItemStack(dev.behemothmoon.heritage.Heritages.objet("legion_" + q)), j == 3 ? 3 : 0));
                }
            }
            p.serverLevel().addFreshEntity(z);
            z.hurt(p.damageSources().playerAttack(p), 100);
            log("coup de 100, " + new String[]{"epee sans rang", "epee de rang III", "tenue sans rang", "tenue de rang III"}[j] + " : " + (1000 - z.getHealth()));
            z.discard();
        }
    }

    private static CoeurTombe coeur(Minecraft mc) {
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof CoeurTombe c) {
                return c;
            }
        }
        return null;
    }
}
