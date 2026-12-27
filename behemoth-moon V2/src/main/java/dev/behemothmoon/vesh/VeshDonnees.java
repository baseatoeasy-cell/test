package dev.behemothmoon.vesh;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What the world remembers of the moon of Vesh: that Khar'Zuul has fallen, who beat him, the night under way, what each one is owed. */
public final class VeshDonnees extends SavedData {

    public static final int VAINCU = 4, RENDU = 5;
    private static final String NOM = "behemothmoon_vesh";

    /** Someone of this world has beaten Khar'Zuul and reached the last tier of Paliers: from then on the moon may come. */
    public boolean ouverte;
    /** Those who have beaten him (the moon answers to them). */
    public final Set<UUID> vainqueurs = new HashSet<>();
    /** Those for whom a command has called it, for one night: they count as ready. */
    public final Set<UUID> essais = new HashSet<>();
    /** Broken this night: the day that comes is a Day of Glory. */
    public boolean brisee;
    /** The moon is up; how many of them this world has seen; the day it rose. */
    public boolean levee;
    public long numero;
    public long jour = Long.MIN_VALUE;
    /** This night (for the siege to go on where it was after a restart): anchors already broken by each one's group; then VAINCU, the arm has fallen; RENDU, the heart too. */
    public final Map<UUID, Integer> avancee = new HashMap<>();
    /** Relic not found yet: nights won without it. */
    public final Map<UUID, Integer> patience = new HashMap<>();

    public static VeshDonnees de(ServerLevel monde) {
        return monde.getServer().overworld().getDataStorage().computeIfAbsent(VeshDonnees::lire, VeshDonnees::new, NOM);
    }

    private static VeshDonnees lire(CompoundTag t) {
        VeshDonnees d = new VeshDonnees();
        d.ouverte = t.getBoolean("astrale"); // (before vesh2 it opened for whoever had beaten him: asked again)
        d.brisee = t.getBoolean("brisee");
        d.levee = t.getBoolean("levee");
        d.numero = t.getLong("numero");
        d.jour = t.contains("jour") ? t.getLong("jour") : Long.MIN_VALUE;
        for (Tag u : t.getList("vainqueurs", Tag.TAG_INT_ARRAY)) {
            d.vainqueurs.add(NbtUtils.loadUUID(u));
        }
        for (Tag u : t.getList("essais", Tag.TAG_INT_ARRAY)) {
            d.essais.add(NbtUtils.loadUUID(u));
        }
        lire(t.getCompound("avancee"), d.avancee);
        lire(t.getCompound("patience"), d.patience);
        return d;
    }

    private static void lire(CompoundTag t, Map<UUID, Integer> m) {
        for (String k : t.getAllKeys()) {
            try {
                m.put(UUID.fromString(k), t.getInt(k));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static CompoundTag ecrire(Map<UUID, Integer> m) {
        CompoundTag t = new CompoundTag();
        m.forEach((k, v) -> t.putInt(k.toString(), v));
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("astrale", ouverte);
        t.putBoolean("brisee", brisee);
        ListTag q = new ListTag();
        essais.forEach(u -> q.add(NbtUtils.createUUID(u)));
        t.put("essais", q);
        t.putBoolean("levee", levee);
        t.putLong("numero", numero);
        t.putLong("jour", jour);
        ListTag l = new ListTag();
        vainqueurs.forEach(u -> l.add(NbtUtils.createUUID(u)));
        t.put("vainqueurs", l);
        t.put("avancee", ecrire(avancee));
        t.put("patience", ecrire(patience));
        return t;
    }
}
