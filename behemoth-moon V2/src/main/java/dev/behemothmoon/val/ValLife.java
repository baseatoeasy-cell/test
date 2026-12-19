package dev.behemothmoon.val;

import java.util.List;

/** v2.32.0 - a Sélénien's looks (ChatGPT's Val V4): three skins, three outfits; the model of each age and trade. */
public final class ValLife {

    public static final List<String> SKINS = List.of("turquoise", "ivoire", "jade");
    public static final List<String> OUTFITS = List.of("", "_echarpe", "_apparat");

    public record Look(int skin, int outfit) {
        public Look {
            if (skin < 0 || skin >= 3 || outfit < 0 || outfit >= 3) {
                throw new IllegalArgumentException("aspect");
            }
        }

        public String suffix() {
            return SKINS.get(skin) + OUTFITS.get(outfit);
        }

        /** The GLB under assets/behemothmoon/creatures: a child, an adult without a trade, or one of the 108 at work. */
        public String model(ValBrain.Job job, boolean baby) {
            if (baby) {
                return "val_enfant_" + SKINS.get(skin);
            }
            // v2.33.0 - the innkeepers have one model a skin; the musicians one an instrument (the outfit) and a look (the skin)
            if (job == ValBrain.Job.AUBERGISTE) {
                return "val_aubergiste_" + SKINS.get(skin);
            }
            if (job == ValBrain.Job.MUSICIEN) {
                return "val_musicien_" + List.of("lyre", "flute", "tambour").get(outfit) + "_" + List.of("ilun", "rives", "veillee").get(skin);
            }
            return (job == null ? "val_habitant" : job.id()) + "_" + suffix();
        }

        /** A child takes one parent's skin and any of the three outfits. */
        public static Look inherit(Look a, Look b, boolean first, int cloth) {
            return new Look((first ? a : b).skin, cloth);
        }
    }

    private ValLife() {
    }
}
