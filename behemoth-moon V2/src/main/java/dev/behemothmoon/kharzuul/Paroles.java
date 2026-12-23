package dev.behemothmoon.kharzuul;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** What he says, rarely. The turning points always speak, once; the rest waits its turn and does not come back before four others. */
public final class Paroles {

    public static final String PREFIXE = "dialogue.behemothmoon.khar_zuul.";
    private static final Set<String> TOURNANTS = Set.of("rencontre", "phase_2", "phase_3", "frere", "dieu", "fils", "phase_5", "phase_6", "ailes", "brulez", "ailes_tombees", "marteau", "aneantissement", "fin");
    private static final int ECART = 600;

    private final Set<String> dites = new HashSet<>();
    private final Deque<String> recentes = new ArrayDeque<>();
    private int derniere = -ECART;

    /** The line to say, or null: too soon, already said, or not worth it. */
    public Component dire(String cle, int tick) {
        boolean tournant = TOURNANTS.contains(cle);
        if (tournant ? dites.contains(cle) : tick - derniere < ECART || recentes.contains(cle)) {
            return null;
        }
        dites.add(cle);
        derniere = tick;
        if (!tournant) {
            recentes.addLast(cle);
            if (recentes.size() > 4) {
                recentes.removeFirst();
            }
        }
        return ligne(cle);
    }

    /** His name, then his words. */
    public static Component ligne(String cle) {
        return Component.empty()
                .append(Component.literal("Khar'Zuul  ").withStyle(s -> s.withColor(0xFF9E54).withBold(true)))
                .append(Component.translatable(PREFIXE + cle).withStyle(s -> s.withColor(0xFFE8D2)))
                .withStyle(ChatFormatting.RESET);
    }

    public void oublier() {
        dites.clear();
        recentes.clear();
        derniere = -ECART;
    }

    public void ecrire(CompoundTag t) {
        t.putString("KzDites", String.join(",", dites));
    }

    public void lire(CompoundTag t) {
        oublier();
        for (String s : t.getString("KzDites").split(",")) {
            if (!s.isEmpty()) {
                dites.add(s);
            }
        }
    }
}
