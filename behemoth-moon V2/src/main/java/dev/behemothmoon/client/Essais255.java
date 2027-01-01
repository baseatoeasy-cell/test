package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.VoyageurLibere;
import dev.behemothmoon.lieux.Genre;
import dev.behemothmoon.lieux.Lieu;
import dev.behemothmoon.lieux.Lieux;
import dev.behemothmoon.lieux.Plan;
import dev.behemothmoon.lieux.Prisonniers;
import fr.behemoon.varkhun.Varkhun;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** v2.51.0 - test code only: the places of the three peoples, seen and lived in, in the real game. Parts: val, legion, chateau, croissant (pictures), jeu (what happens there). */
final class Essais255 {
    private static ServerLevel w;
    private static ServerPlayer p;
    private static Lieu la;
    private static final Map<String, Object> M = new TreeMap<>();

    private Essais255() {
    }

    private static void log(String s) {
        SkyShots.log("q255 " + s);
    }

    private static void ok(boolean b, String s) {
        log((b ? "PASS " : "FAIL ") + s);
    }

    private static void attend(int n) {
        SkyShots.STEPS.add(mc -> n);
    }

    private static void dis(MinecraftServer server, Consumer<ServerPlayer> c, int n) {
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
            try {
                c.accept(q);
            } catch (RuntimeException | LinkageError x) {
                ok(false, "the test itself broke: " + x + " at " + java.util.Arrays.stream(x.getStackTrace()).filter(t -> t.getClassName().contains("behemo")).limit(3).toList());
            }
        }, n);
    }

    private static void photo(String n) {
        SkyShots.STEPS.add(mc -> {
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
            mc.options.hideGui = true;
            return SkyShots.shot(mc, "scarlet_q255_" + n);
        });
    }

    private static void horizon(int chunks) {
        SkyShots.STEPS.add(mc -> {
            mc.options.renderDistance().set(chunks);
            return 2;
        });
    }

    private static void heure(MinecraftServer server, int t) {
        dis(server, q -> {
            w.setDayTime(t);
            q.server.overworld().setDayTime(t);
        }, 4);
    }

    private static Vec3 en(double a, double b, double c) {
        // (the middle of a column of its plan, turned)
        int x = (int) Math.floor(a), z = (int) Math.floor(c);
        return new Vec3(la.x + Plan.tx(x, z, la.k) + 0.5, la.y + b, la.z + Plan.tz(x, z, la.k) + 0.5);
    }

    private static void aller(MinecraftServer server, String nom, double recul, double haut, int patience) {
        dis(server, q -> {
            q.setGameMode(GameType.CREATIVE);
            la = Lieux.parNom(w, nom, BlockPos.ZERO, 9000);
            if (la == null) {
                ok(false, nom + ": not found");
                return;
            }
            double r = Math.max(la.zone[2] - la.zone[0], la.zone[3] - la.zone[1]) / 2.0;
            BlockPos d = la.devant();
            Vec3 c = new Vec3((la.zone[0] + la.zone[2]) / 2.0, la.y + 4, (la.zone[1] + la.zone[3]) / 2.0), v = new Vec3(d.getX() + 0.5 - c.x, 0, d.getZ() + 0.5 - c.z);
            v = v.lengthSqr() < 4 ? new Vec3(0.25, 0, 1) : v;
            v = v.normalize().yRot(0.35F);
            SkyShots.look(p.server, c.add(v.x * r * recul, r * haut, v.z * r * recul), c);
            log(nom + " at " + la.x + " " + la.y + " " + la.z + ", turned " + la.k);
        }, patience);
    }

    /** Standing in one of its rooms, looking where the view is longest. */
    private static void piece(MinecraftServer server, String nom, String plan, double a, double b, double c, String photo) {
        dis(server, q -> {
            if (la == null) {
                return;
            }
            Vec3 at = en(a, b, c);
            if (plan != null) {
                for (Lieu.Corps k : la.corps()) {
                    if (k.plan().nom.equals(plan)) {
                        at = new Vec3(k.wx((int) a, (int) c) + 0.5, k.y() + b, k.wz((int) a, (int) c) + 0.5);
                    }
                }
            }
            SkyShots.look(q.server, at, at.add(0, 1.4, 1));
        }, 50);
        dis(server, q -> {
            Vec3 o = q.position(), oeil = o.add(0, 1.62, 0), best = oeil.add(0, 0, 1);
            double d = 0;
            for (int i = 0; i < 24; i++) {
                Vec3 v = new Vec3(Math.cos(i * Math.PI / 12), -0.06, Math.sin(i * Math.PI / 12));
                double e = Math.min(40, w.clip(new ClipContext(oeil, oeil.add(v.scale(60)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, q)).getLocation().distanceTo(oeil));
                if (e > d) {
                    d = e;
                    best = oeil.add(v.scale(5));
                }
            }
            SkyShots.look(q.server, o, best);
        }, 30);
        photo(photo);
    }

    private static void vue(MinecraftServer server, String nom, double recul, double haut) {
        aller(server, nom, recul, haut, 170);
        photo(nom);
    }

    private static void bilan(MinecraftServer server, String nom) {
        dis(server, q -> {
            Map<String, Integer> g = new TreeMap<>();
            if (la != null) {
                for (Mob m : w.getEntitiesOfClass(Mob.class, new AABB(la.zone[0], -64, la.zone[1], la.zone[2], 320, la.zone[3]))) {
                    g.merge(m.getType().toShortString(), 1, Integer::sum);
                }
            }
            log(nom + ": " + g + ", " + String.format("%.1f ms a tick", q.server.getAverageTickTime()));
        }, 2);
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        horizon(10);
        heure(server, 2500);
        if (part.contains("val")) {
            vue(server, "arrivee", 1.0, .75);
            dis(server, q -> {
                BlockPos d = la.devant();
                SkyShots.look(q.server, Vec3.atBottomCenterOf(d.offset(0, 1, 8)), Vec3.atCenterOf(d.offset(0, 12, -40)));
            }, 60);
            photo("arrivee_place");
            for (Object[] o : new Object[][]{{"val/temple", 9, 4, 30, "temple_nef"}, {"val/temple", 9, 4, 2, "temple_jardin"}, {"val/auberge", 8, 1, 4, "auberge"}, {"val/tisserand", 4, 1, 5, "tisserand"}, {"val/mine", 4, -7, -6, "mine_du_val"}}) {
                piece(server, "arrivee", (String) o[0], (int) o[1], (int) o[2], (int) o[3], (String) o[4]);
            }
            bilan(server, "arrivee");
            heure(server, 17000);
            aller(server, "arrivee", .8, .5, 100);
            photo("arrivee_nuit");
            heure(server, 2500);
            for (String n : new String[]{"bourg", "village", "hameau"}) {
                vue(server, n, 1.0, .7);
                bilan(server, n);
            }
            for (String n : new String[]{"ferme_isolee", "moulin", "cabane_arbre", "estive", "bucheron", "abri_voyageur", "oratoire", "puits", "cercle_pierres", "ponton_de_peche", "champ_abandonne", "tour_ruine", "ferme_brulee"}) {
                vue(server, n, .9, .5);
            }
        }
        if (part.contains("legion")) {
            for (String n : new String[]{"bagne", "bastion", "fuseau", "fosse", "port", "camp", "mine", "mine_du_croissant", "avant_poste", "puits_abandonne", "tour", "navire"}) {
                vue(server, n, n.equals("fuseau") ? 1.3 : 1.0, n.equals("fuseau") ? 1.1 : .65);
                switch (n) {
                    case "bagne" -> {
                        piece(server, n, null, 4, 1, -4, "bagne_carrefour");
                        piece(server, n, null, -35, 9, -17, "bagne_aile");
                    }
                    case "bastion" -> piece(server, n, null, 0, 1, 20, "bastion_arene");
                    case "fuseau" -> {
                        piece(server, n, null, 0, 1, 3, "fuseau_seuil");
                        piece(server, n, null, -8, 59, 5, "fuseau_arene");
                    }
                    case "navire" -> piece(server, n, null, 0, -2, 1, "navire_entrepont");
                    case "mine" -> piece(server, n, null, 3, -12, -22, "mine_salle");
                    case "camp" -> piece(server, n, null, 2, 12, -6, "camp_conseil");
                    default -> {
                    }
                }
                bilan(server, n);
            }
        }
        if (part.contains("chateau")) {
            horizon(14);
            vue(server, "chateau", 1.15, .7);
            bilan(server, "chateau");
            for (Object[] o : new Object[][]{{0, 13, 24, "trone"}, {0, 1, -3, "prison"}, {-33, 13, -34, "refectoire"}, {0, 26, -70, "conseil"}, {0, 65, -66, "appartement"}, {26, -51, 3, "balcon"}, {-8, -95, -6, "antre"}, {0, -20, -74, "fond_du_puits"}}) {
                piece(server, "chateau", null, (int) o[0], (int) o[1], (int) o[2], "chateau_" + o[3]);
            }
            heure(server, 17000);
            aller(server, "chateau", 1.0, .45, 160);
            photo("chateau_nuit");
        }
        if (part.contains("croissant")) {
            for (String n : new String[]{"refuge", "thalven", "grand_cercle", "campement", "chantier", "ponton", "caleche_brisee", "halte", "cercle_de_veille", "lanternes", "champ_perdu", "radeau_habite", "radeau_du_pecheur", "radeau_double", "radeau_epave"}) {
                vue(server, n, .9, .5);
                if (n.equals("refuge") || n.equals("thalven")) {
                    dis(server, q -> {
                        Plan.Habitant h = la.plan.habitants.length > 0 ? la.plan.habitants[0] : null;
                        M.put("dedans", h == null ? new int[]{12, -20, 20} : new int[]{h.x(), h.y(), h.z()});
                        int[] v = la.plan.chercher("behemothmoon:veille_de_thalven");
                        if (v != null) {
                            M.put("dedans", new int[]{v[0], v[1] + 1, v[2] + 12});
                        }
                        int[] e = (int[]) M.get("dedans");
                        SkyShots.look(q.server, en(e[0], e[1], e[2]), en(e[0], e[1] + 3, e[2] - 10));
                    }, 120);
                    photo(n + "_dedans");
                    dis(server, q -> SkyShots.look(q.server, q.position(), q.position().add(10, 3, 4)), 30);
                    photo(n + "_dedans2");
                }
                bilan(server, n);
            }
            heure(server, 17000);
            vue(server, "campement", .8, .35);
            SkyShots.STEPS.add(mc -> SkyShots.shot(mc, "scarlet_q255_campement_nuit"));
            heure(server, 2500);
        }
        if (part.contains("jeu")) {
            jeu(server);
        }
        if (part.contains("vitrine")) {
            horizon(12);
            vitrine(server);
        }
        if (part.contains("lootr")) {
            lootr(server);
        }
        if (part.contains("usages")) {
            usages(server, new BlockPos(x, y, z));
        }
        if (part.contains("blocs")) {
            blocs(server, new BlockPos(x, y, z));
        }
    }

    // ------------------------------------------------------------------ what happens there

    private static void survie(ServerPlayer q) {
        SkyShots.survive239(q);
    }

    private static void poser(ServerPlayer q, Vec3 at) {
        q.connection.teleport(at.x, at.y, at.z, 0, 0);
        q.fallDistance = 0;
    }

    private static boolean fait(String id) {
        var a = p.server.getAdvancements().getAdvancement(BehemothMoon.id(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static int soldats(double r) {
        return w.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(r), m -> dev.behemothmoon.creature.LegionBrain.legion(m)).size();
    }

    private static void jeu(MinecraftServer server) {
        // ---- a village by day, then by night
        aller(server, "village", .2, .3, 100);
        dis(server, q -> {
            survie(q);
            poser(q, Vec3.atBottomCenterOf(la.devant()));
        }, 60);
        dis(server, q -> {
            ok(fait("village_du_val"), "walking into a village: its advancement");
            int n = 0, plein = 0;
            for (Lieu.Corps c : la.corps()) {
                for (Plan.Marque m : c.plan().butins) {
                    BlockPos at = new BlockPos(c.wx(m.x(), m.z()), c.y() + m.y(), c.wz(m.x(), m.z()));
                    if (w.getBlockEntity(at) instanceof RandomizableContainerBlockEntity b) {
                        n++;
                        b.unpackLootTable(q);
                        plein += b.isEmpty() ? 0 : 1;
                    }
                }
            }
            ok(n > 0 && plein > n * .8, "its chests: " + plein + " of " + n + " hold something");
            w.setDayTime(18000);
            q.server.overworld().setDayTime(18000);
            ((net.minecraft.world.level.storage.ServerLevelData) q.server.overworld().getLevelData()).setGameTime(200000);
            q.setGameMode(GameType.CREATIVE);
        }, 1400);
        dis(server, q -> {
            var v = w.getEntitiesOfClass(Villager.class, new AABB(la.zone[0], la.y - 20, la.zone[1], la.zone[2], la.y + 60, la.zone[3]));
            long dort = v.stream().filter(LivingEntity::isSleeping).count(), chez = v.stream().filter(a -> a.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME).isPresent()).count();
            ok(dort > 0, "at night " + dort + " villagers of " + v.size() + " sleep, " + chez + " have a home");
            Map<String, Integer> quoi = new TreeMap<>();
            for (Villager a : v) {
                var h = a.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME).orElse(null);
                BlockState l = h == null ? null : w.getBlockState(h.pos());
                quoi.merge(a.getBrain().getActiveNonCoreActivity().map(Object::toString).orElse("-") + (h == null ? " homeless" : a.isSleeping() ? " asleep" : h.pos().closerToCenterThan(a.position(), 3) ? " by the bed " + l : " far") + (a.isPassenger() ? " sitting" : ""), 1, Integer::sum);
            }
            log("time " + w.getDayTime() + ", " + quoi);
            BlockPos lit = null;
            for (Villager a : v) {
                lit = a.isSleeping() ? a.getSleepingPos().orElse(null) : lit;
            }
            if (lit != null) {
                SkyShots.look(q.server, Vec3.atCenterOf(lit).add(0, .4, 0).add(1.5, 0, 1.5), Vec3.atCenterOf(lit));
            }
        }, 40);
        photo("jeu_dort");
        heure(server, 2500);

        // ---- an outpost: its soldiers come, the brazier lets others out
        aller(server, "avant_poste", .6, .5, 60);
        dis(server, q -> {
            survie(q);
            poser(q, Vec3.atBottomCenterOf(la.devant()));
        }, 160);
        dis(server, q -> {
            log("outpost: " + soldats(50) + " soldiers, of whom raised " + w.getEntitiesOfClass(Mob.class, new AABB(q.blockPosition()).inflate(60), m -> m.getPersistentData().getBoolean("Leve")).size());
            ok(soldats(50) >= 4, "its soldiers are there");
            Plan.Marque b = la.plan.levees[0];
            poser(q, en(b.x(), b.y() + 2, b.z()));
            ok(fait("place_forte"), "walking into a place of the Legion: its advancement");
        }, 400);
        dis(server, q -> {
            int n = w.getEntitiesOfClass(Mob.class, new AABB(q.blockPosition()).inflate(60), m -> m.getPersistentData().getBoolean("Leve")).size();
            ok(n >= 2 && n <= 4, "the brazier: " + n + " out at once");
            w.getEntitiesOfClass(Mob.class, new AABB(q.blockPosition()).inflate(60), m -> dev.behemothmoon.creature.LegionBrain.legion(m)).stream().findFirst().ifPresent(m -> SkyShots.look(q.server, q.position(), m.getEyePosition()));
        }, 10);
        photo("jeu_brasier");

        // ---- Korvath's bastion: the hall closes, the captives flee
        aller(server, "bastion", .6, .5, 100);
        dis(server, q -> {
            q.setGameMode(GameType.CREATIVE);
            poser(q, en(0, 1, 14));
        }, 120);
        dis(server, q -> {
            Mob k = boss("korvath");
            ok(k != null, "Korvath waits on his stone");
            Mob c = w.getEntitiesOfClass(Mob.class, new AABB(la.zone[0], la.y - 5, la.zone[1], la.zone[2], la.y + 40, la.zone[3]), Prisonniers::captif).stream().findFirst().orElse(null);
            M.put("captif", c);
            CompoundTag t = c == null ? null : c.getPersistentData().getCompound(Prisonniers.CAPTIF);
            ok(c != null && t.contains("Porte"), "a captive behind a door: " + c);
            if (c != null && t.contains("Porte")) {
                BlockPos d = net.minecraft.nbt.NbtUtils.readBlockPos(t.getCompound("Porte"));
                M.put("d'ou", c.position());
                q.setGameMode(GameType.CREATIVE);
                poser(q, c.position().add(0, 6, 0));
                BlockState s = w.getBlockState(d);
                var r = s.use(w, q, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(d), net.minecraft.core.Direction.NORTH, d, false));
                log("the cell's door: " + r + ", open " + (w.getBlockState(d).hasProperty(BlockStateProperties.OPEN) && w.getBlockState(d).getValue(BlockStateProperties.OPEN)));
            }
        }, 120);
        dis(server, q -> {
            Mob c = (Mob) M.get("captif");
            if (c != null) {
                ok(c.getPersistentData().getCompound(Prisonniers.CAPTIF).contains("Fuite") && c.position().distanceTo((Vec3) M.get("d'ou")) > 2, "freed, he runs: " + String.format("%.1f blocks", c.position().distanceTo((Vec3) M.get("d'ou"))));
                ok(fait("liberateur"), "its advancement");
            }
            survie(q);
            poser(q, en(0, 1, 10));
        }, 30);
        dis(server, q -> {
            Mob k = boss("korvath");
            if (k != null) {
                k.hurt(q.damageSources().playerAttack(q), 20);
                k.setTarget(q);
            }
        }, 60);
        dis(server, q -> {
            Mob k = boss("korvath");
            log("Korvath's target: " + (k == null ? "gone" : k.getTarget()));
            poser(q, en(0, 1, 34));
        }, 14);
        dis(server, q -> {
            Vec3 a = en(0, 1, 27), o = en(0, 1, 0);
            ok(q.position().distanceTo(o) < a.distanceTo(o) + 1, "the hall holds him in: " + String.format("%.1f from the stone", q.position().distanceTo(o)));
            SkyShots.look(q.server, q.position(), en(0, 4, 34));
        }, 10);
        photo("jeu_voile");
        dis(server, q -> {
            q.setGameMode(GameType.CREATIVE);
            Mob k = boss("korvath");
            if (k != null) {
                k.discard();
            }
            w.getEntitiesOfClass(Mob.class, new AABB(q.blockPosition()).inflate(80)).forEach(Entity::discard);
            poser(q, en(0, 1, 40));
        }, 30);
        dis(server, q -> ok(q.position().distanceTo(en(0, 1, 40)) < 6, "without a fight, it lets him out"), 2);

        // ---- thanks, later, in a village
        dis(server, q -> {
            CompoundTag d = q.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), m = d.getCompound("behemothmoon_liberes");
            log("freed so far: " + m);
            m.putLong("Quand", q.server.overworld().getGameTime() - 9000);
            d.put("behemothmoon_liberes", m);
            q.getPersistentData().put(Player.PERSISTED_NBT_TAG, d);
            q.getInventory().clearContent();
        }, 2);
        aller(server, "campement", .2, .3, 100);
        dis(server, q -> {
            survie(q);
            Villager v = w.getEntitiesOfClass(Villager.class, new AABB(la.zone[0], la.y - 5, la.zone[1], la.zone[2], la.y + 20, la.zone[3])).stream().findFirst().orElse(null);
            poser(q, v == null ? Vec3.atBottomCenterOf(la.devant()) : v.position().add(1, 0, 0));
        }, 300);
        dis(server, q -> {
            int n = w.getEntitiesOfClass(ItemEntity.class, new AABB(q.blockPosition()).inflate(12)).size() + (int) q.getInventory().items.stream().filter(s -> !s.isEmpty()).count();
            ok(n > 0, "someone of his people thanks him: " + n + " stacks " + q.getInventory().items.stream().filter(s -> !s.isEmpty()).toList());
        }, 2);

        // ---- Khar'Zuul's isle, before the Lord is beaten
        dis(server, q -> {
            BlockPos o = new BlockPos(la.x, 200, la.z);
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-40, -1, -40), o.offset(40, -1, 40))) {
                w.setBlock(b, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            }
            w.setBlock(o.below(), bloc("veille_de_khar_zuul").defaultBlockState(), 3);
            survie(q);
            poser(q, Vec3.atBottomCenterOf(o.offset(0, 0, 30)));
            M.put("o", o);
        }, 50);
        dis(server, q -> {
            double d = q.position().distanceTo(Vec3.atBottomCenterOf((BlockPos) M.get("o")));
            ok(d > 38, "Khar'Zuul: whoever has not beaten his son is thrown back, " + String.format("%.0f blocks away (30 at first)", d));
            q.setGameMode(GameType.CREATIVE);
            w.removeBlock(((BlockPos) M.get("o")).below(), false);
            w.getEntitiesOfClass(Mob.class, new AABB((BlockPos) M.get("o")).inflate(60, 30, 60)).forEach(Entity::discard);
        }, 2);

        // ---- Varkhun in his lair
        aller(server, "chateau", .3, .3, 120);
        dis(server, q -> {
            Varkhun v = varkhun();
            if (v == null) {
                poser(q, en(-8, -95, -6));
            }
        }, 100);
        dis(server, q -> {
            Varkhun v = varkhun();
            ok(v != null, "Varkhun is in his lair");
            if (v != null) {
                M.put("nid", v.position());
                survie(q);
                poser(q, v.position().add(14, 1, 0));
            }
        }, 120);
        dis(server, q -> {
            Varkhun v = varkhun();
            if (v != null) {
                ok(dort(v), "someone walks beside him: he sleeps on");
                q.setInvulnerable(false);
                q.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 6000, 4, false, false));
                log("struck: " + v.hurt(q.damageSources().playerAttack(q), 30) + ", " + v.getHealth() + " of " + v.getMaxHealth());
            }
        }, 120);
        dis(server, q -> {
            Varkhun v = varkhun();
            if (v != null) {
                ok(!dort(v), "struck, he wakes");
                ok(fait("varkhun_reveille"), "its advancement");
                SkyShots.look(q.server, q.position().add(6, 3, 6), v.position().add(0, 4, 0));
            }
        }, 40);
        photo("jeu_varkhun");
        attend(300);
        dis(server, q -> {
            Varkhun v = varkhun();
            if (v != null) {
                ok(v.getY() < la.y - 30, "he stays under the castle: y " + (int) v.getY() + ", the castle at " + la.y);
            }
            q.setGameMode(GameType.CREATIVE);
            poser(q, en(0, 120, 40));
        }, 900);
        dis(server, q -> {
            Varkhun v = varkhun();
            if (v != null) {
                ok(dort(v) && v.position().distanceTo((Vec3) M.get("nid")) < 30, "left alone, he sleeps again: " + dort(v) + ", " + (int) v.position().distanceTo((Vec3) M.get("nid")) + " blocks from his isle");
            }
            int bon = 0, n = 0;
            var e = la.plan.palette;
            for (int a = -24; a <= 24; a += 4) {
                for (int c = -50; c <= 20; c += 4) {
                    boolean plein = la.plan.plein(a, c, 11);
                    n += plein ? 1 : 0;
                    Vec3 v2 = en(a, 12, c);
                    bon += plein && !w.getBlockState(BlockPos.containing(v2)).isAir() ? 1 : 0;
                }
            }
            log("the throne room's floor: " + bon + " of " + n + " columns whole, palette " + e.length);
        }, 2);

        // ---- the Crescent: the chime, the circle, the stones
        aller(server, "refuge", .1, .1, 60);
        dis(server, q -> {
            BlockPos at = premier("croissant_carillon");
            log("the refuge's chime: " + at);
            if (at != null) {
                poser(q, Vec3.atBottomCenterOf(at));
            }
        }, 60);
        dis(server, q -> {
            long n = w.getEntitiesOfClass(Villager.class, new AABB(q.blockPosition()).inflate(40)).stream().filter(a -> !a.isInvisible()).count();
            M.put("gens", n);
            Mob m = (Mob) ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id("legionnaire_de_ligne")).create(w);
            m.moveTo(q.getX() + 3, q.getY(), q.getZ() + 3, 0, 0);
            w.addFreshEntity(m);
            M.put("intrus", m);
        }, 240);
        dis(server, q -> {
            long n = w.getEntitiesOfClass(Villager.class, new AABB(q.blockPosition()).inflate(40)).stream().filter(a -> !a.isInvisible()).count();
            Mob m = (Mob) M.get("intrus");
            log("the alarm: " + M.get("gens") + " people before, " + n + " still seen; the soldier has " + m.getHealth() + " of " + m.getMaxHealth());
            ok(m.getHealth() < m.getMaxHealth() || !m.isAlive(), "the refuge defends itself");
            ok(n < (long) M.get("gens"), "its people withdraw");
            m.discard();
        }, 900);
        dis(server, q -> {
            long n = w.getEntitiesOfClass(Villager.class, new AABB(q.blockPosition()).inflate(40)).stream().filter(a -> !a.isInvisible()).count();
            ok(n >= (long) M.get("gens") - 2, "calm again, they come back: " + n);
            dev.behemothmoon.thalven.Refuge.de(w).retenir(java.util.Set.of(q.getUUID()), java.util.Set.of(), q.server.overworld().getGameTime() - 80000);
        }, 240);
        dis(server, q -> {
            var v = w.getEntitiesOfClass(VoyageurLibere.class, new AABB(la.zone[0], -64, la.zone[1], la.zone[2], 320, la.zone[3]));
            ok(!v.isEmpty(), "Thalven, three days after: in the refuge, " + v);
            if (!v.isEmpty()) {
                SkyShots.look(q.server, v.get(0).position().add(3, 0, 3), v.get(0).getEyePosition());
            }
        }, 40);
        photo("jeu_thalven");

        // ---- the drowned street's geodes
        aller(server, "thalven", .1, .1, 60);
        dis(server, q -> {
            BlockPos at = premier("croissant_geode_fendue");
            log("a geode: " + at);
            if (at != null) {
                survie(q);
                poser(q, Vec3.atBottomCenterOf(at).add(0, 1, 0));
            }
        }, 260);
        dis(server, q -> {
            int n = w.getEntitiesOfClass(Mob.class, new AABB(q.blockPosition()).inflate(40), m -> m.getPersistentData().getBoolean("Leve")).size();
            ok(n >= 1, "the geodes wake: " + n + " beasts");
        }, 10);
        photo("jeu_geode");
        dis(server, q -> {
            q.setGameMode(GameType.CREATIVE);
            log("the trial is over");
        }, 2);
    }

    private static void oeil(MinecraftServer server, String nom, double a, double b, double c, double va, double vb, double vc, int patience, String photo) {
        dis(server, q -> {
            if (la == null || !nom.equals(M.get("ici"))) {
                la = Lieux.parNom(w, nom, BlockPos.ZERO, 9000);
                M.put("ici", nom);
            }
            q.setGameMode(GameType.CREATIVE);
            SkyShots.look(q.server, en(a, b, c), en(va, vb, vc));
        }, patience);
        photo(photo);
    }

    private static void vitrine(MinecraftServer server) {
        aller(server, "arrivee", .55, .3, 260);
        photo("vitrine_arrivee");
        dis(server, q -> {
            BlockPos d = la.devant();
            SkyShots.look(q.server, Vec3.atBottomCenterOf(d.offset(5, 3, 24)), Vec3.atCenterOf(d.offset(0, 18, -40)));
            M.put("ici", "arrivee");
        }, 160);
        photo("vitrine_place");
        oeil(server, "chateau", 40, 40, 150, 0, 30, 0, 320, "vitrine_chateau");
        oeil(server, "chateau", 0, 14, 12, 0, 20, -40, 200, "vitrine_trone");
        oeil(server, "chateau", -2, -88, 12, -28, -90, 0, 200, "vitrine_antre");
        oeil(server, "fuseau", 30, 40, 100, 0, 50, 0, 260, "vitrine_fuseau");
        oeil(server, "bastion", 20, 30, 100, 0, 20, 0, 260, "vitrine_bastion");
        aller(server, "bagne", .8, .45, 300);
        photo("vitrine_bagne");
        aller(server, "port", .9, .5, 220);
        photo("vitrine_port");
        oeil(server, "refuge", 0, -14, 14, 0, -24, -10, 220, "vitrine_refuge");
        heure(server, 17000);
        aller(server, "campement", .55, .25, 220);
        photo("vitrine_campement_nuit");
        aller(server, "radeau_habite", .9, .35, 160);
        photo("vitrine_radeau_nuit");
        heure(server, 2500);
    }

    private static java.util.List<String> prendre(ServerPlayer q, BlockPos at, boolean vider) {
        q.getInventory().clearContent();
        BlockState s = w.getBlockState(at);
        q.connection.teleport(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 90);
        var r = s.use(w, q, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
        java.util.List<String> l = new java.util.ArrayList<>();
        int n = q.containerMenu.slots.size() - 36;
        for (int i = 0; i < n; i++) {
            var slot = q.containerMenu.slots.get(i);
            if (slot.hasItem()) {
                l.add(slot.getItem().toString());
                if (vider) {
                    slot.set(net.minecraft.world.item.ItemStack.EMPTY);
                }
            }
        }
        log("   " + q.getGameProfile().getName() + ": " + r + ", " + q.containerMenu.getClass().getSimpleName() + " of " + n + " slots, " + l);
        q.closeContainer();
        return l;
    }

    private static void lootr(MinecraftServer server) {
        ok(net.minecraftforge.fml.ModList.get().isLoaded("lootr"), "Lootr is here");
        for (String n : new String[]{"avant_poste", "village", "campement"}) {
            aller(server, n, .3, .3, 120);
            dis(server, q -> {
                ServerPlayer deux = (ServerPlayer) M.get("deux");
                if (deux == null) {
                    M.put("deux", deux = SkyShots.second245(q.server, w, q.position(), "Ami"));
                }
                int vus = 0;
                java.util.Set<String> sortes = new java.util.HashSet<>();
                for (Lieu.Corps c : la.corps()) {
                    for (Plan.Marque m : c.plan().butins) {
                        BlockPos at = new BlockPos(c.wx(m.x(), m.z()), c.y() + m.y(), c.wz(m.x(), m.z()));
                        String b = String.valueOf(ForgeRegistries.BLOCKS.getKey(w.getBlockState(at).getBlock()));
                        if (vus >= 4 || !sortes.add(b)) {
                            continue;
                        }
                        vus++;
                        log(n + ", " + b + ", " + w.getBlockEntity(at).getClass().getSimpleName() + ", table " + m.quoi());
                        var un = prendre(q, at, true);
                        var de = prendre(deux, at, false);
                        var encore = prendre(q, at, false);
                        ok(!un.isEmpty() && !de.isEmpty() && encore.isEmpty(), "each his own share, and only once");
                    }
                }
                ok(vus > 0, n + ": " + vus + " sorts of chests tried");
            }, 20);
        }
        dis(server, q -> q.server.getPlayerList().remove((ServerPlayer) M.get("deux")), 4);
    }

    private static void mettre(String n, BlockPos at, int k) {
        BlockState b = bloc(n).defaultBlockState();
        w.setBlock(at, b, 3);
        b.getBlock().setPlacedBy(w, at, b, p, net.minecraft.world.item.ItemStack.EMPTY);
    }

    private static net.minecraft.world.InteractionResult clic(ServerPlayer q, BlockPos at, String objet) {
        q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, objet == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(objet)), 4));
        return q.gameMode.useItemOn(q, w, q.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at).add(0, .5, 0), net.minecraft.core.Direction.UP, at, false));
    }

    private static LivingEntity husk(Vec3 at, double vie) {
        Mob m = net.minecraft.world.entity.EntityType.HUSK.create(w);
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(vie);
        m.setHealth((float) vie);
        w.addFreshEntity(m);
        return m;
    }

    /** What each block is for. */
    private static void usages(MinecraftServer server, BlockPos o) {
        dis(server, q -> {
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-46, -4, -46), o.offset(46, 24, 46))) {
                w.setBlock(b, b.getY() < o.getY() ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(120)).forEach(Entity::discard);
            survie(q);
            poser(q, Vec3.atBottomCenterOf(o));
            // the cart on its rails
            for (int i = 0; i < 16; i++) {
                w.setBlock(o.offset(-8 + i, 0, -6), bloc("legion_rail").defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST), 2);
            }
            q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(ForgeRegistries.ITEMS.getValue(BehemothMoon.id("legion_wagonnet"))));
            BlockPos r = o.offset(-7, 0, -6);
            log("cart: " + q.gameMode.useItemOn(q, w, q.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(r), net.minecraft.core.Direction.UP, r, false)));
        }, 10);
        dis(server, q -> {
            var c = w.getEntitiesOfClass(net.minecraft.world.entity.vehicle.AbstractMinecart.class, new AABB(o).inflate(20));
            ok(c.size() == 1, "a cart stands on the rails: " + c);
            if (!c.isEmpty()) {
                M.put("x", c.get(0).getX());
                M.put("cart", c.get(0));
                c.get(0).setDeltaMovement(.4, 0, 0);
                ((net.minecraft.world.Container) c.get(0)).setItem(5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
                ok(((net.minecraft.world.Container) c.get(0)).getContainerSize() == 27, "27 slots");
            }
        }, 50);
        dis(server, q -> {
            Entity c = (Entity) M.get("cart");
            ok(c != null && c.getX() - (double) M.get("x") > 2, "pushed, it rolls: " + (c == null ? "" : String.format("%.1f blocks", c.getX() - (double) M.get("x"))));
            if (c != null) {
                BlockPos h = BlockPos.containing(c.position()).below();
                w.setBlock(h, net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
                c.setDeltaMovement(Vec3.ZERO);
                M.put("hopper", h);
            }
        }, 60);
        dis(server, q -> {
            var h = w.getBlockEntity((BlockPos) M.get("hopper"));
            ok(h instanceof net.minecraft.world.Container c && c.countItem(net.minecraft.world.item.Items.DIAMOND) > 0, "a hopper empties it");
            ((Entity) M.get("cart")).discard();
            // powder
            BlockPos a = o.offset(20, 0, 20);
            mettre("legion_poudre", a, 0);
            w.setBlock(a.east(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        }, 120);
        dis(server, q -> {
            BlockPos a = o.offset(20, 0, 20);
            int t = 0;
            for (BlockPos b : BlockPos.betweenClosed(a.offset(-6, -4, -6), a.offset(6, -1, 6))) {
                t += w.getBlockState(b).isAir() ? 1 : 0;
            }
            int d = w.getEntitiesOfClass(ItemEntity.class, new AABB(a).inflate(16)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            ok(t > 20 && d > t * .8, "powder: " + t + " blocks dug, " + d + " of them dropped");
            // thread, silk
            q.setInvulnerable(false);
            q.setHealth(20);
            q.getFoodData().setFoodLevel(10);
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    w.setBlock(o.offset(i - 20, 0, j), bloc("legion_fil").defaultBlockState(), 3);
                }
            }
            poser(q, Vec3.atBottomCenterOf(o.offset(-20, 0, 0)));
        }, 40);
        dis(server, q -> {
            ok(q.getHealth() < 20, "the thread cuts: " + q.getHealth());
            LivingEntity l = (LivingEntity) ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id("legionnaire_de_ligne")).create(w);
            l.moveTo(o.getX() - 19.5, o.getY(), o.getZ() + .5, 0, 0);
            ((Mob) l).setNoAi(true);
            w.addFreshEntity(l);
            M.put("l", l);
            q.setHealth(20);
            w.setBlock(o.offset(0, 0, 10), bloc("legion_soie").defaultBlockState(), 3);
            poser(q, Vec3.atBottomCenterOf(o.offset(0, 20, 10)));
            q.getAbilities().flying = false;
            q.onUpdateAbilities();
        }, 60);
        dis(server, q -> {
            LivingEntity l = (LivingEntity) M.get("l");
            ok(l.getHealth() == l.getMaxHealth(), "not the Legion's own");
            l.discard();
            ok(q.getHealth() > 16 && q.getY() < o.getY() + 3, "silk breaks a fall of 20 blocks: " + q.getHealth() + " at y +" + String.format("%.1f", q.getY() - o.getY()));
            q.setInvulnerable(true);
            q.setHealth(20);
            // target
            BlockPos a = o.offset(-20, 1, 20);
            w.setBlock(a, bloc("legion_cible").defaultBlockState(), 3);
            var f = new net.minecraft.world.entity.projectile.Arrow(w, a.getX() + .5, a.getY() + .5, a.getZ() + 6.5);
            f.shoot(0, 0.02, -1, 2.5F, 0);
            w.addFreshEntity(f);
        }, 8);
        dis(server, q -> {
            BlockState s = w.getBlockState(o.offset(-20, 1, 20));
            ok(s.getValue(BlockStateProperties.POWER) > 0, "an arrow in the target gives a signal: " + s.getValue(BlockStateProperties.POWER));
            // mannequin
            BlockPos a = o.offset(-10, 0, 25);
            mettre("legion_mannequin", a, 0);
            poser(q, Vec3.atBottomCenterOf(a.offset(0, 0, 2)));
        }, 20);
        dis(server, q -> {
            BlockPos a = o.offset(-10, 0, 25);
            var l = w.getEntitiesOfClass(LivingEntity.class, new AABB(a).inflate(1.5), e -> e != q);
            log("mannequin: " + l);
            l.forEach(e -> log("   struck: " + e.hurt(q.damageSources().playerAttack(q), 12)));
        }, 10);
        dis(server, q -> {
            BlockPos a = o.offset(-10, 0, 25);
            ok(w.getBlockState(a).is(bloc("legion_mannequin")), "the mannequin stands");
            // the guard stone and the chime, a foe
            BlockPos g = o.offset(25, 0, -20);
            mettre("croissant_pierre_garde", g, 0);
            w.setBlock(g.offset(0, 2, -2), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), 3);
            w.setBlock(g.offset(0, 2, -1), bloc("croissant_carillon").defaultBlockState(), 3);
            M.put("husk", husk(Vec3.atBottomCenterOf(g.offset(8, 0, 4)), 400));
            q.setGameMode(GameType.CREATIVE);
        }, 160);
        dis(server, q -> {
            LivingEntity h = (LivingEntity) M.get("husk");
            BlockPos g = o.offset(25, 0, -20);
            ok(h.getHealth() < 400, "the guard stone strikes: " + (400 - h.getHealth()) + " in 8 s");
            ok(w.getBlockState(g.offset(0, 2, -1)).getValue(BlockStateProperties.POWERED), "the chime rings");
            h.discard();
            // two circles
            mettre("croissant_cercle", o.offset(-30, 0, -30), 0);
            mettre("croissant_cercle", o.offset(30, 0, 30), 0);
            survie(q);
            poser(q, Vec3.atBottomCenterOf(o.offset(-30, 0, -33)));
            log("circles: " + clic(q, o.offset(-30, 0, -30), "behemothmoon:selenite_gem") + " " + clic(q, o.offset(30, 0, 30), "behemothmoon:selenite_gem"));
            for (int i = 0; i < 9; i++) {
                BlockState s = w.getBlockState(o.offset(-31 + i % 3, 0, -31 + i / 3));
                if (!s.is(bloc("croissant_cercle"))) {
                    log("   part " + i + " is " + s);
                }
            }
            poser(q, Vec3.atBottomCenterOf(o.offset(-30, 0, -30)));
        }, 100);
        dis(server, q -> {
            ok(q.position().distanceTo(Vec3.atBottomCenterOf(o.offset(30, 0, 30))) < 6, "two circles, one goes from one to the other: at " + q.blockPosition().subtract(o));
            // the brazier and the geode, lit again
            BlockPos a = o.offset(0, 0, -20);
            w.setBlock(a, bloc("legion_levee").defaultBlockState(), 3);
            log("brazier: " + clic(q, a, "behemothmoon:raw_sanguinite_block") + " " + w.getBlockState(a));
            BlockPos b = o.offset(6, 0, -20);
            w.setBlock(b, bloc("croissant_geode_fendue").defaultBlockState(), 3);
            log("geode: " + clic(q, b, "behemothmoon:selenite_gem") + " " + w.getBlockState(b));
            w.removeBlock(a, false);
            w.removeBlock(b, false);
            w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(60)).forEach(Entity::discard);
            // bed, bell
            w.setDayTime(18000);
            q.server.overworld().setDayTime(18000);
            BlockPos c = o.offset(10, 4, 10);
            w.setBlock(c.above(), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), 3);
            w.setBlock(c, bloc("val_cloche").defaultBlockState(), 3);
            poser(q, Vec3.atBottomCenterOf(o.offset(10, 1, 10)));
            log("bell: " + clic(q, c, null) + " " + w.getBlockState(c));
            BlockPos d = o.offset(-5, 0, 5);
            mettre("val_lit", d, 0);
            poser(q, Vec3.atBottomCenterOf(d.offset(1, 0, 0)));
        }, 10);
        dis(server, q -> {
            BlockPos d = o.offset(-5, 0, 5);
            log("bed: " + clic(q, d, null) + ", asleep " + q.isSleeping());
            ok(q.isSleeping(), "one sleeps in the bed of the Vale");
            q.stopSleepInBed(true, true);
            // barrels hold things
            BlockPos b = o.offset(-8, 0, 8);
            for (String n : new String[]{"val_tonneau", "val_caisse", "val_etagere", "legion_baril"}) {
                w.setBlock(b, bloc(n).defaultBlockState(), 3);
                var l = prendre(q, b, false);
                ok(q.containerMenu == q.inventoryMenu && w.getBlockEntity(b) instanceof net.minecraft.world.Container, n + " opens, " + ((net.minecraft.world.Container) w.getBlockEntity(b)).getContainerSize() + " slots");
            }
            q.setGameMode(GameType.CREATIVE);
            w.setDayTime(2500);
            q.server.overworld().setDayTime(2500);
            log("the uses are done");
        }, 4);
    }

    /** Every new block, set down by hand as a player would, then taken back. */
    private static void blocs(MinecraftServer server, BlockPos o) {
        String[] tous = {"val_lit", "val_tonneau", "val_caisse", "val_etagere", "val_auvent", "val_etoffe", "val_boiserie", "val_boiserie_dalle", "val_boiserie_escalier", "val_vitrail", "val_rose", "val_cloche",
                "legion_email", "legion_levee", "legion_pente", "legion_cible", "legion_mannequin", "legion_rail", "legion_wagonnet", "legion_poudre", "legion_fil", "legion_soie", "legion_longue_vue",
                "croissant_matelas", "croissant_roue", "croissant_ridelle", "croissant_bache_flanc", "croissant_bache_courbe", "croissant_bache_dessus", "croissant_brancard", "croissant_geode_fendue", "croissant_pierre_garde", "croissant_carillon", "croissant_cercle"};
        dis(server, q -> {
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-46, -2, -46), o.offset(46, 14, 46))) {
                w.setBlock(b, b.getY() < o.getY() ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            q.setGameMode(GameType.CREATIVE);
            poser(q, Vec3.atBottomCenterOf(o.offset(0, 0, 20)));
        }, 20);
        for (int i = 0; i < tous.length; i++) {
            String n = tous[i];
            BlockPos at = o.offset(-25 + i % 6 * 10, 0, -30 + i / 6 * 10);
            dis(server, q -> {
                var it = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(n));
                var st = new net.minecraft.world.item.ItemStack(it, 8);
                boolean mur = n.equals("val_etagere") || n.equals("val_auvent") || n.equals("croissant_carillon"), plafond = n.equals("val_cloche") || n.equals("val_etoffe");
                if (mur || plafond) {
                    for (int a = -2; a <= 2; a++) {
                        for (int b = 0; b <= 4; b++) {
                            w.setBlock(mur ? at.offset(a, b, -1) : at.offset(a, 4, b - 2), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState(), 2);
                        }
                    }
                }
                q.setShiftKeyDown(false);
                q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st);
                q.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 4.5, 180, 30);
                BlockPos sur = mur ? at.offset(0, 2, -1) : plafond ? at.offset(0, 4, 0) : at.below();
                net.minecraft.core.Direction d = mur ? net.minecraft.core.Direction.SOUTH : plafond ? net.minecraft.core.Direction.DOWN : net.minecraft.core.Direction.UP;
                var r = q.gameMode.useItemOn(q, w, st, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(sur).relative(d, .5), d, sur, false));
                int poses = 0;
                BlockPos un = null;
                for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, 0, -4), at.offset(4, 9, 4))) {
                    if (w.getBlockState(b).is(bloc(n))) {
                        poses++;
                        un = b.immutable(); // (the last one: breaking any part takes it all)
                    }
                }
                ok(poses > 0, n + ": " + r + ", " + poses + " parts, last " + (un == null ? "none" : w.getBlockState(un)));
                M.put("un" + n, un == null ? at : un);
            }, 3);
            dis(server, q -> SkyShots.look(q.server, Vec3.atBottomCenterOf(at).add(n.equals("val_rose") ? 7 : 2, n.equals("val_rose") ? 4 : 1, n.equals("val_rose") ? 9 : 3.2), Vec3.atBottomCenterOf(at).add(0, n.equals("val_rose") ? 4 : mur(n) ? 2 : n.equals("val_cloche") || n.equals("val_etoffe") ? 3 : .6, 0)), 24);
            photo("bloc_" + n);
        }
        dis(server, q -> {
            q.setGameMode(GameType.SURVIVAL);
            q.getInventory().clearContent();
            for (int i = 0; i < tous.length; i++) {
                if (i < 36) {
                    q.getInventory().items.set(i, new net.minecraft.world.item.ItemStack(ForgeRegistries.ITEMS.getValue(BehemothMoon.id(tous[i]))));
                }
            }
        }, 10);
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true;
            mc.options.hideGui = false;
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player) {
                @Override
                public void containerTick() {
                }
            });
            return 20;
        });
        SkyShots.STEPS.add(mc -> SkyShots.shot(mc, "scarlet_q255_blocs_objets"));
        SkyShots.STEPS.add(mc -> {
            mc.setScreen(null);
            SkyShots.keepScreen = false;
            return 4;
        });
        for (String n : tous) {
            dis(server, q -> {
                q.setGameMode(GameType.SURVIVAL);
                q.setInvulnerable(true);
                q.getInventory().clearContent();
                BlockPos un = (BlockPos) M.get("un" + n);
                poser(q, Vec3.atBottomCenterOf(un.offset(0, 0, 3)));
                w.getEntitiesOfClass(ItemEntity.class, new AABB(un).inflate(30)).forEach(Entity::discard);
                q.gameMode.destroyBlock(un);
                int reste = 0;
                for (BlockPos b : BlockPos.betweenClosed(un.offset(-5, -4, -5), un.offset(5, 9, 5))) {
                    reste += w.getBlockState(b).is(bloc(n)) ? 1 : 0;
                }
                var l = w.getEntitiesOfClass(ItemEntity.class, new AABB(un).inflate(12)).stream().map(e -> e.getItem().toString()).toList();
                ok(reste == 0 && (l.size() == 1 || n.equals("legion_levee") || n.equals("croissant_geode_fendue")), n + " broken: " + reste + " parts left, drops " + l);
            }, 2);
        }
        dis(server, q -> {
            q.setGameMode(GameType.CREATIVE);
            log("the blocks are done");
        }, 2);
    }

    private static boolean mur(String n) {
        return n.equals("val_etagere") || n.equals("val_auvent") || n.equals("croissant_carillon");
    }

    private static Block bloc(String n) {
        return ForgeRegistries.BLOCKS.getValue(BehemothMoon.id(n));
    }

    /** The first such block of this place, in the world. */
    private static BlockPos premier(String n) {
        for (Lieu.Corps c : la.corps()) {
            int[] a = c.plan().chercher("behemothmoon:" + n);
            if (a != null) {
                return new BlockPos(c.wx(a[0], a[2]), c.y() + a[1], c.wz(a[0], a[2]));
            }
        }
        return null;
    }

    private static Mob boss(String n) {
        return w.getEntitiesOfClass(Mob.class, new AABB(la.zone[0], -64, la.zone[1], la.zone[2], 320, la.zone[3]), m -> m.getType() == ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id(n))).stream().findFirst().orElse(null);
    }

    private static Varkhun varkhun() {
        return w.getEntitiesOfClass(Varkhun.class, new AABB(la.zone[0], -64, la.zone[1], la.zone[2], 320, la.zone[3])).stream().findFirst().orElse(null);
    }

    private static boolean dort(Varkhun v) {
        CompoundTag t = new CompoundTag();
        v.addAdditionalSaveData(t);
        return t.getBoolean("VarkhunAsleep");
    }
}
