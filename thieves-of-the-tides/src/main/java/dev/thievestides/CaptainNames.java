package dev.thievestides;

import net.minecraft.util.RandomSource;

/** Names for pirate captains (shown above their head, on medallions and wanted posters). */
public final class CaptainNames {
    private static final String[] NAMES = {
            "Morgan", "Kidd", "Vane", "Rackham", "Teach", "Bonny", "Lafitte", "Corbin", "Malo", "Surcouf",
            "Sombrelame", "Brisecôte", "Noirflot", "Tempête", "Gueule-de-Rhum", "Barbe-Rousse", "Croc-d'Acier",
            "Œil-de-Sel", "La Murène", "Ventremort", "Salgrave", "Mortefosse", "Ravenel", "Goudron", "Haleine-de-Cale",
            "Tenemel", "Viveleviolet", "Dimetron", "Couillomax"
    };
    private static final String[] EPITHETS = {
            "le Cruel", "le Borgne", "Main-de-Fer", "Sans-Pitié", "le Noyé", "Dent-de-Requin", "le Maudit",
            "Fléau des Mers", "l'Écorcheur", "le Rouge", "Cœur-de-Plomb", "la Terreur"
    };

    private CaptainNames() {}

    public static String random(RandomSource random) {
        String name = NAMES[random.nextInt(NAMES.length)];
        return random.nextFloat() < 0.6F ? name + " " + EPITHETS[random.nextInt(EPITHETS.length)] : name;
    }
}
