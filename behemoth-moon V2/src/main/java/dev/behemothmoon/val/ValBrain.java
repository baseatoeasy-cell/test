package dev.behemothmoon.val;

import java.util.Locale;

/**
 * v2.32.0 - the twelve trades of the Séléniens (ChatGPT's Val V4). Trimmed to what the game runs now: each trade, its
 * post and its gesture there. The field rounds (fields, river, fords, dens) come later, with the villages.
 */
public final class ValBrain {

    public enum Job {
        CULTIVATEUR(20, "val.grain"), PATRE(15, "val.cor"), TISSERAND(16, "val.navette"), FLEURISTE(20, "val.pollen"),
        PASSEUR(15, "val.pagaie"), PECHEUR(20, "val.vivier"), ACCORDEUR(20, "val.clochette"), FORGERON(20, "val.forge"),
        VEILLEUR(16, "val.fanion"), SOIGNEUR(20, "val.frondes"), INTENDANT(20, "val.cachet"), ASTRONOME(6, "val.lunette"),
        // v2.33.0 - the inn and the music (their own gestures: ValInn, ValMusic)
        AUBERGISTE(0, "val.comptoir"), MUSICIEN(0, "val.accord");

        /** Tick of the 40-tick "travail" clip where the gesture lands: its sound and the post's effect. */
        public final int beat;
        public final String sound;

        Job(int beat, String sound) {
            this.beat = beat;
            this.sound = sound;
        }

        public String id() {
            return "val_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Length of the "travail" clip in ticks (the GLBs' 2 s). */
    public static final int WORK_TICKS = 40;

    private ValBrain() {
    }
}
