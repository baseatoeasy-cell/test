package dev.behemothmoon.val;

import com.mojang.authlib.GameProfile;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Never runs in a normal game: only when the environment says VAL_ESSAI (the automatic trial on GitHub). A village's golem
 * and a player's golem on a flat ground with two streets, Séléniens, a zombie, two stand-ins for players; what each golem
 * does is written to val-essai.txt.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EssaiGolem {

    private static final boolean OUI = System.getenv("VAL_ESSAI") != null;
    private static final List<String> LIGNES = new ArrayList<>();
    private static final int LOIN = 160;
    private static BehemoonCreature village, bati;
    private static ServerPlayer a, b;
    private static Villager pres, pres2;
    private static LivingEntity zombie;
    private static int t = -300, y, rue, vus, vues;
    private static double large, large2, proche = 99;
    private static String gestes = "";
    private static boolean fini;

    private EssaiGolem() {
    }

    private static void ecrire(String s) {
        LIGNES.add(String.format("%7.2f  %s", t / 20.0, s));
        BehemothMoon.LOGGER.info("[val-essai] " + s);
    }

    private static String qui(LivingEntity e) {
        return e == null ? "personne" : e == a ? "joueur A" : e == b ? "joueur B" : e.getType().toShortString();
    }

    private static Villager habitant(ServerLevel w, double x, double z) {
        Villager v = EntityType.VILLAGER.create(w);
        v.setVillagerData(v.getVillagerData().setType(ValCitizens.LOOKS.values().iterator().next().get()));
        v.moveTo(x, y, z, 0, 0);
        v.setPersistenceRequired();
        w.addFreshEntity(v);
        return v;
    }

    private static BehemoonCreature golem(ServerLevel w, int x, int z, UUID owner) {
        BehemoonCreature g = (BehemoonCreature) ModCreatures.TYPES.get(GolemDuVal.ID).get().spawn(w, new BlockPos(x, y, z), MobSpawnType.COMMAND);
        g.owner = owner;
        g.home = new BlockPos(x, y, z);
        return g;
    }

    /** A golem that takes a villager for its foe: who asked it ? */
    @SubscribeEvent
    public static void cible(net.minecraftforge.event.entity.living.LivingChangeTargetEvent e) {
        if (OUI && !fini && (e.getEntity() == village || e.getEntity() == bati) && e.getNewTarget() instanceof Villager v && vues++ < 3) {
            StringBuilder s = new StringBuilder("?? cible villageois : " + v.getVillagerData().getType() + " a " + Math.round(v.distanceTo(e.getEntity())) + " blocs, par");
            for (StackTraceElement x : new Throwable().getStackTrace()) {
                if (x.getClassName().startsWith("dev.behemothmoon") || x.getClassName().contains("goal")) {
                    s.append(" ").append(x.getFileName()).append(":").append(x.getLineNumber());
                }
            }
            ecrire(s.toString());
        }
    }

    private static void suivre(String s, BehemoonCreature g, LivingEntity c) {
        ecrire(String.format("%s golem %.1f %.1f %.1f, cible %s, but %.1f %.1f %.1f, chemin %s, geste %s, occupe %s", s, g.getX(), g.getY(), g.getZ(), qui(g.getTarget()),
                c.getX(), c.getY(), c.getZ(), g.getNavigation().isDone() ? "fini" : "en cours", g.clip(), g.busy()));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (!OUI || fini || e.phase != TickEvent.Phase.END) {
            return;
        }
        ServerLevel w = e.getServer().overworld();
        try {
            t++;
            if (t == -299) {
                for (int x = -5; x <= 14; x++) {
                    for (int z = -5; z <= 5; z++) {
                        w.setChunkForced(x, z, true);
                    }
                }
            } else if (t == -60) {
                y = w.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                Block path = ForgeRegistries.BLOCKS.getValue(BehemothMoon.id("selenian_path"));
                for (int i = -60; i <= 60; i++) {
                    for (int j = -1; j <= 1; j++) {
                        w.setBlock(new BlockPos(i, y - 1, j), path.defaultBlockState(), 2);
                        w.setBlock(new BlockPos(j, y - 1, i), path.defaultBlockState(), 2);
                    }
                }
                w.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, e.getServer());
                w.setDayTime(1000);
                a = FakePlayerFactory.get(w, new GameProfile(UUID.fromString("11111111-1111-4111-8111-111111111111"), "EssaiA"));
                b = FakePlayerFactory.get(w, new GameProfile(UUID.fromString("22222222-2222-4222-8222-222222222222"), "EssaiB"));
            } else if (t == 0) {
                village = golem(w, 0, 0, null);
                bati = golem(w, LOIN, 0, b.getUUID());
                ecrire("sol " + y + ", golem du village et golem de B poses");
            } else if (t > 0 && t <= 6000) {
                large = Math.max(large, Math.sqrt(village.distanceToSqr(0.5, y, 0.5)));
                large2 = Math.max(large2, Math.sqrt(bati.distanceToSqr(LOIN + 0.5, y, 0.5)));
                if (t % 20 == 0) {
                    vus++;
                    rue += w.getBlockState(village.blockPosition().below()).is(GolemDuVal.STREETS) ? 1 : 0;
                }
                if (t == 6000) {
                    ecrire(String.format("1. promenade, 5 min : le golem du village s'eloigne jusqu'a %.0f blocs, %d %% du temps dans une rue ; celui de B jusqu'a %.0f blocs", large, 100 * rue / vus, large2));
                    village.getNavigation().stop();
                    village.teleportTo(0.5, y, 0.5);
                    pres = habitant(w, village.getX() + 14, village.getZ());
                    zombie = EntityType.ZOMBIE.create(w);
                    zombie.moveTo(village.getX() + 17, y, village.getZ(), 0, 0);
                    zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
                    w.addFreshEntity(zombie);
                }
            } else if (t > 6000 && t <= 6600) {
                if (zombie != null && t % 40 == 0) {
                    suivre("2.", village, zombie);
                }
                if (zombie != null && !zombie.isAlive()) {
                    ecrire("2. zombie pres d'un habitant : abattu en " + (t - 6000) / 20 + " s, habitant " + (pres.isAlive() ? "vivant" : "mort"));
                    zombie = null;
                }
                if (t == 6600) {
                    if (zombie != null) {
                        ecrire("2. ECHEC : le zombie est encore la, cible " + qui(village.getTarget()));
                        zombie.discard();
                    }
                    pres.discard();
                    village.getNavigation().stop();
                    village.teleportTo(0.5, y, 0.5);
                    // 28 blocks away: farther than a soldier hears
                    pres = habitant(w, village.getX() + 28, village.getZ());
                    a.setPos(village.getX() + 30, y, village.getZ());
                    village.setTarget(null);
                }
            } else if (t == 6605) {
                ecrire("3. avant le coup, cible : " + qui(village.getTarget()));
                pres.hurt(w.damageSources().playerAttack(a), 1.0F);
                ecrire("3. A frappe un Selenien a " + Math.round(village.distanceTo(pres)) + " blocs, cible : " + qui(village.getTarget()));
            } else if (t > 6605 && t <= 7400) {
                pres.setHealth(pres.getMaxHealth());
                if (t < 6860 && t % 40 == 0) {
                    suivre("3.", village, a);
                }
                double d = village.distanceTo(a);
                proche = Math.min(proche, d);
                String c = village.clip();
                if (d < 5 && c != null && c.matches("revers|soulever|fracas") && !gestes.contains(c)) {
                    gestes += " " + c;
                    ecrire(String.format("3. sur A : %s, a %.1f blocs, %.1f s apres le coup", c, d, (t - 6605) / 20.0));
                }
                if (t >= 6900 && t < 7100) {
                    // he walks away (4.3 blocks a second)
                    a.setPos(a.getX(), y, a.getZ() + 0.215);
                    if (t % 20 == 0) {
                        suivre("3bis. A s'en va en marchant :", village, a);
                    }
                }
                if (t == 7180 || t == 7400) {
                    ecrire("3. " + (t - 6605) / 20 + " s apres le coup, cible : " + qui(village.getTarget()) + String.format(", au plus pres %.1f blocs", proche));
                }
                if (t == 7400) {
                    pres2 = habitant(w, bati.getX() + 6, bati.getZ());
                    b.setPos(bati.getX() + 8, y, bati.getZ());
                    a.setPos(0, y + 60, 300);
                }
            } else if (t == 7404) {
                suivre("4.", bati, pres2);
            } else if (t == 7405) {
                pres2.hurt(w.damageSources().playerAttack(b), 1.0F);
            } else if (t == 7440) {
                ecrire("4. B frappe un Selenien devant le golem qu'il a construit, cible : " + qui(bati.getTarget()));
                a.setPos(bati.getX() + 8, y, bati.getZ() + 2);
                pres2.hurt(w.damageSources().playerAttack(a), 1.0F);
            } else if (t == 7480) {
                ecrire("4. A fait pareil, cible : " + qui(bati.getTarget()));
                a.setPos(0, y + 60, 300);
                // 5. the village's golem falls: it comes back; one from an egg does not
                habitant(w, 6, 6);
                village.getPersistentData().putBoolean(RetourDuGolem.VILLAGE, true);
                BehemoonCreature oeuf = golem(w, 0, 60, null);
                oeuf.hurt(w.damageSources().fellOutOfWorld(), 100000.0F);
                village.hurt(w.damageSources().fellOutOfWorld(), 100000.0F);
                ecrire("5. les deux golems tombent : village " + (village.isAlive() ? "VIVANT" : "mort") + ", oeuf " + (oeuf.isAlive() ? "VIVANT" : "mort"));
            } else if (t == 7780 || t == 8080) {
                List<BehemoonCreature> l = w.getEntitiesOfClass(BehemoonCreature.class, new net.minecraft.world.phys.AABB(-90, y - 5, -90, 90, y + 20, 90), g -> g.isAlive() && GolemDuVal.is(g));
                StringBuilder s = new StringBuilder("5. " + (t - 7480) / 20 + " s apres (delai d'essai " + RetourDuGolem.DELAI / 20 + " s) : " + l.size() + " golem(s)");
                for (BehemoonCreature g : l) {
                    s.append(String.format(" en %.0f %.0f, coeur %s, du village %s", g.getX(), g.getZ(), g.home.toShortString(), g.getPersistentData().getBoolean(RetourDuGolem.VILLAGE)));
                }
                ecrire(s.toString());
                if (t == 8080) {
                    rapport(e);
                }
            }
        } catch (Throwable x) {
            ecrire("ERREUR " + x);
            BehemothMoon.LOGGER.error("Val trial", x);
            rapport(e);
        }
    }

    private static void rapport(TickEvent.ServerTickEvent e) {
        fini = true;
        try {
            Files.write(Path.of("val-essai.txt"), LIGNES);
        } catch (java.io.IOException x) {
            BehemothMoon.LOGGER.error("Val trial", x);
        }
        e.getServer().halt(false);
    }
}
