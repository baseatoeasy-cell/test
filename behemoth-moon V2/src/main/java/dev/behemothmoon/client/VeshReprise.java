package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.vesh.CoeurTombe;
import dev.behemothmoon.vesh.LuneVesh;
import dev.behemothmoon.vesh.VeshDonnees;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;

import java.util.List;

/**
 * Automatic trial (GitHub only, never in a normal game): the world is closed and opened again in the middle of a night of Vesh, at each of
 * its moments, and what comes back is written down.
 */
final class VeshReprise {

    static final boolean OUI = Boolean.getBoolean("behemothmoon.skyshots.film.reprise");

    /** Closed after one anchor, before the right arm, beside him, just after the victory, once the heart is there. */
    private static final String[] ETAPES = {"une ancre", "avant le bras", "le bras la", "gagne", "le coeur la"};

    private static int etape, attente, dedans, essais;
    private static boolean lance, ferme, occupe;
    private static volatile String etat = "";
    private static String monde = "";

    private VeshReprise() {
    }

    private static void log(String s) {
        BehemothMoon.LOGGER.info("[SkyShots] reprise: {}", s);
    }

    private static void ordre(MinecraftServer s, String c) {
        s.execute(() -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withPermission(4).withEntity(p).withPosition(p.position()).withLevel(p.serverLevel()), c);
        });
    }

    private static void lire(MinecraftServer s) {
        s.execute(() -> {
            ServerLevel w = s.overworld();
            StringBuilder b = new StringBuilder("levee " + LuneVesh.levee(w) + ", ");
            LuneVesh.sieges().forEach(g -> b.append(g.etat()).append(" ; "));
            int n = 0, c = 0;
            for (Entity e : w.getAllEntities()) {
                n += LuneVesh.tient(e) && !(e instanceof CoeurTombe) ? 1 : 0;
                c += e instanceof CoeurTombe ? 1 : 0;
            }
            etat = b + "marques " + n + ", coeurs " + c + ", avancee " + VeshDonnees.de(w).avancee.values() + ", heure " + w.getDayTime() % 24000 + ", aube dans " + LuneVesh.reste(w) / 20 + " s";
        });
    }

    /** Has the night come to where it must be closed? If not, it is pushed on. */
    private static boolean pret(MinecraftServer s) {
        boolean avance = attente % 60 == 0;
        switch (etape) {
            case 0 -> {
                if (etat.contains("ancres 1/3") && etat.contains("acte 1")) {
                    return true;
                }
            }
            case 1 -> {
                if (etat.contains("acte 2") && !etat.contains(" la ;")) {
                    return true;
                }
            }
            case 2 -> {
                return etat.contains("acte 2") && etat.contains(" la ;");
            }
            case 3 -> {
                if (etat.contains("acte 3")) {
                    return etat.contains("coeurs 0");
                }
            }
            default -> {
                return etat.contains("coeurs 1");
            }
        }
        if (avance && etat.contains("acte")) {
            ordre(s, "behemothmoon vesh avancer");
        }
        return false;
    }

    /** Called every tick once the film is over; false when there is nothing left to do. */
    static boolean tourner(Minecraft mc) {
        if (!OUI || etape > ETAPES.length || occupe) {
            return OUI && occupe;
        }
        attente++;
        MinecraftServer s = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || s == null) {
            dedans = 0;
            if (ferme && mc.screen instanceof TitleScreen && attente > 40) {
                ferme = false;
                attente = 0;
                log("on rouvre " + monde);
                mc.createWorldOpenFlows().loadLevel(new TitleScreen(), monde);
            } else if (attente % 40 == 0 && mc.screen != null && !(mc.screen instanceof TitleScreen)) {
                repondre(mc);
            }
            if (attente > 6000) {
                log("ECHEC : le monde ne revient pas, ecran " + mc.screen);
                return false;
            }
            return true;
        }
        mc.noRender = true;
        if (mc.screen instanceof PauseScreen) {
            mc.setScreen(null);
        }
        if (dedans++ == 0) {
            attente = 0;
            etat = "";
        }
        if (dedans == 60 && !lance) {
            lance = true;
            monde = s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
            for (String c : new String[]{"difficulty hard", "gamemode survival @s", "effect give @s minecraft:resistance infinite 5 true", "effect give @s minecraft:saturation infinite 1 true", "gamerule doImmediateRespawn true", "behemothmoon vesh ce_soir"}) {
                ordre(s, c);
            }
        }
        if (dedans > 60 && dedans % 5 == 0) {
            lire(s);
        }
        if (dedans == 200 || dedans == 500) {
            log((etape == 0 ? "au depart" : "rouvert apres « " + ETAPES[etape - 1] + " »") + ", " + dedans / 20 + " s : " + etat);
        }
        if (dedans < 520 && etape != 3 && etape != 4) {
            return true;
        }
        if (etape == ETAPES.length) {
            log("fini");
            etape++;
            return false;
        }
        if (dedans > 70 && pret(s)) {
            log("on ferme, « " + ETAPES[etape] + " » : " + etat);
            etape++;
            fermer(mc);
            return true;
        }
        if (dedans > 9000) {
            log("ECHEC : jamais « " + ETAPES[etape] + " » : " + etat);
            return false;
        }
        return true;
    }

    /** As the pause menu does. */
    private static void fermer(Minecraft mc) {
        occupe = true;
        try {
            mc.level.disconnect();
            mc.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
            mc.setScreen(new TitleScreen());
        } finally {
            occupe = false;
        }
        ferme = true;
        attente = 0;
        dedans = 0;
    }

    /** The questions the game asks before it opens a world of an experimental kind. */
    private static void repondre(Minecraft mc) {
        List<? extends GuiEventListener> l = mc.screen.children();
        StringBuilder t = new StringBuilder();
        for (GuiEventListener g : l) {
            if (g instanceof Button b) {
                String k = b.getMessage().getContents() instanceof TranslatableContents c ? c.getKey() : b.getMessage().getString();
                t.append(k).append(' ');
                if (k.equals("selectWorld.backupJoinSkipButton") || k.equals("gui.yes") || k.equals("gui.proceed")) {
                    log("ecran " + mc.screen.getClass().getSimpleName() + " : " + k);
                    b.onPress();
                    return;
                }
            }
        }
        if (essais++ < 40) {
            log("ecran " + mc.screen.getClass().getSimpleName() + " : " + t);
        }
    }
}
