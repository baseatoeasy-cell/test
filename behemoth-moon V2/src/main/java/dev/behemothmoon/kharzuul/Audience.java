package dev.behemothmoon.kharzuul;

import dev.behemothmoon.boussole.Boussole;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Khar'Zuul on his throne. He does not move; he speaks to whoever touches him, one at a time, and leaves him a last chance to
 * go home. Accepted, he turns to stone again. Refused, he rises. He remembers those he has killed and those who ran.
 */
public final class Audience {

    /** One thing he says. clip: how he says it; pause: ticks he takes to say it; suite: what follows when there is nothing to answer. */
    private record Noeud(String clip, int pause, String suite, String... choix) {
    }

    private static final Map<String, Noeud> N = new HashMap<>();

    static {
        N.put("fer", new Noeud("trone_parle", 60, "ouvre"));
        N.put("ouvre", new Noeud("trone_parle", 90, "", "tombe>r_tombe", "boussole>r_boussole", "silence>r_silence"));
        N.put("r_tombe", new Noeud("trone_parle", 130, "monde_1"));
        N.put("r_boussole", new Noeud("trone_parle", 120, "monde_1"));
        N.put("r_qui", new Noeud("trone_parle", 90, "monde_1"));
        N.put("r_silence", new Noeud("trone_parle", 70, "monde_1"));
        N.put("monde_1", new Noeud("trone_geste", 100, "monde_2"));
        N.put("monde_2", new Noeud("trone_parle", 150, "", "pourquoi>r_pourquoi", "coeur>r_coeur", "arreter>r_arreter"));
        N.put("r_pourquoi", new Noeud("trone_parle", 140, "offre_1"));
        N.put("r_coeur", new Noeud("trone_parle", 130, "offre_1"));
        N.put("r_arreter", new Noeud("trone_parle", 130, "offre_1"));
        N.put("offre_1", new Noeud("trone_parle", 110, "offre_2"));
        N.put("offre_2", new Noeud("trone_parle", 90, "menace_1"));
        N.put("menace_1", new Noeud("trone_menace", 80, "menace_2"));
        N.put("menace_2", new Noeud("trone_menace_tient", 150, "", "combat>debout", "gagner>r_gagner", "fuir>fuir"));
        N.put("r_gagner", new Noeud("trone_menace_tient", 110, "", "combat>debout", "fuir>fuir"));
        N.put("debout", new Noeud("trone_menace_tient", 110, "!leve"));
        N.put("fuir", new Noeud("trone_recule", 150, "!pierre"));
        // he has already been spoken to
        N.put("mort_1", new Noeud("trone_parle", 100, "", "releve>debout_encore", "reste>r_reste", "fuir>fuir"));
        N.put("mort_2", new Noeud("trone_parle", 70, "", "releve>debout_encore", "reste>r_reste", "fuir>fuir"));
        N.put("mort_3", new Noeud("trone_parle", 110, "", "releve>debout_encore", "reste>r_reste", "fuir>fuir"));
        N.put("mort_4", new Noeud("trone_parle", 80, "", "releve>debout_encore", "fuir>fuir"));
        N.put("fuite", new Noeud("trone_parle", 90, "", "change>ordre", "reste>r_reste", "fuir>fuir"));
        N.put("connu", new Noeud("trone_parle", 60, "ordre"));
        N.put("r_reste", new Noeud("trone_parle", 130, "ordre"));
        N.put("ordre", new Noeud("trone_menace", 110, "", "combat>debout_encore", "fuir>fuir"));
        N.put("debout_encore", new Noeud("trone_menace", 80, "!leve"));
    }

    enum Etat {DORT, EVEIL, PARLE, RENDORT, LEVE}

    /** What he remembers of one player. */
    private static final class Souvenir {
        int morts, fuites;
        boolean connu;
    }

    private final KharZuul roi;
    private final Map<UUID, Souvenir> souvenirs = new HashMap<>();
    private Etat etat = Etat.DORT;
    private int debut, noeudDebut;
    private UUID qui;
    private String noeud = "", ouverture = "", dit = "";
    private boolean encore;

    Audience(KharZuul roi) {
        this.roi = roi;
    }

    Etat etat() {
        return etat;
    }

    String noeud() {
        return noeud;
    }

    private Souvenir de(UUID id) {
        return souvenirs.computeIfAbsent(id, k -> new Souvenir());
    }

    void mort(UUID id) {
        de(id).morts++;
    }

    /** Whom he speaks to, or whoever comes near while he is awake. */
    net.minecraft.world.entity.Entity celui(ServerLevel w) {
        return qui == null || etat == Etat.DORT ? null : interlocuteur(w);
    }

    void dormir() {
        etat = Etat.DORT;
        qui = null;
        noeud = "";
        debut = roi.tickCount;
    }

    private void passer(Etat e, String clip) {
        etat = e;
        debut = roi.tickCount;
        roi.assisJoue(clip, false);
    }

    // ------------------------------------------------------------------ who comes to him

    public void ouvrir(ServerPlayer p, boolean frappe) {
        if (etat == Etat.LEVE || etat == Etat.RENDORT || !p.isAlive() || p.isSpectator()) {
            return;
        }
        if (qui != null && !qui.equals(p.getUUID())) {
            p.displayClientMessage(Component.translatable("behemothmoon.trone.occupe"), true);
            return;
        }
        if (qui != null) {
            montrer(p);
            return;
        }
        qui = p.getUUID();
        Souvenir s = de(qui);
        encore = s.morts > 0 || s.fuites > 0 || s.connu;
        ouverture = s.morts > 0 ? "mort_" + (s.morts <= 3 ? s.morts : 4) : s.fuites > 0 ? "fuite" : s.connu ? "connu" : frappe ? "fer" : "ouvre";
        noeud = "";
        Boussole.arrive(p);
        KharZuul.note("audience " + ouverture);
        passer(Etat.EVEIL, "trone_eveil");
        envoyer(p, new Parole(roi.getId(), "", List.of(), (byte) 0));
    }

    /** What the player answers. -1: he turns his back. */
    void repondre(ServerPlayer p, String a, int choix) {
        if (qui == null || !qui.equals(p.getUUID())) {
            return;
        }
        if (etat == Etat.LEVE) {
            return; // (too late to turn one's back)
        }
        if (choix < 0) {
            partir();
            return;
        }
        if (etat != Etat.PARLE || !a.equals(noeud) || roi.tickCount - noeudDebut < 4) {
            return;
        }
        Noeud n = N.get(noeud);
        if (n.choix.length == 0) {
            aller(p, n.suite);
        } else {
            List<String> l = choix(p, n);
            if (choix < l.size()) {
                String c = l.get(choix);
                KharZuul.note("reponse " + c.substring(0, c.indexOf('>')));
                aller(p, c.substring(c.indexOf('>') + 1));
            }
        }
    }

    private static List<String> choix(ServerPlayer p, Noeud n) {
        List<String> l = new ArrayList<>(List.of(n.choix));
        // only the one who holds the son's compass can speak of it
        if (!p.getInventory().contains(new net.minecraft.world.item.ItemStack(Boussole.OBJET.get()))) {
            l.replaceAll(c -> c.startsWith("boussole>") ? "qui>r_qui" : c);
        }
        return l;
    }

    private void aller(ServerPlayer p, String vers) {
        if (vers.equals("!leve")) {
            // (he finishes leaning over him before he rises)
            if (roi.tickCount - noeudDebut > 50 || !dit.equals("trone_menace")) {
                lever(p);
            }
            return;
        }
        if (vers.equals("!pierre")) {
            fermer(p);
            pierre();
            return;
        }
        if (vers.equals("fuir")) {
            de(p.getUUID()).fuites++;
        }
        noeud = vers;
        noeudDebut = roi.tickCount;
        Noeud n = N.get(vers);
        // from the posture he is in: he does not lean twice, nor sit back when he has not moved
        dit = n.clip.equals("trone_menace") && roi.penche() ? "trone_menace_tient" : n.clip.equals("trone_recule") && !roi.penche() ? "trone_parle" : n.clip;
        roi.assisJoue(dit, dit.equals("trone_parle") || dit.equals("trone_menace_tient"));
        roi.voix(dit.startsWith("trone_menace") ? 0.82F : 0.95F);
        KharZuul.note("parole " + vers);
        montrer(p);
        Component l = Paroles.ligne("trone." + vers);
        for (ServerPlayer x : ((ServerLevel) roi.level()).players()) {
            if (x != p && x.distanceToSqr(roi) < 48 * 48) {
                x.sendSystemMessage(l, false);
            }
        }
    }

    private void montrer(ServerPlayer p) {
        if (noeud.isEmpty()) {
            envoyer(p, new Parole(roi.getId(), "", List.of(), (byte) 0));
            return;
        }
        List<String> l = new ArrayList<>();
        for (String c : choix(p, N.get(noeud))) {
            l.add(c.substring(0, c.indexOf('>')));
        }
        envoyer(p, new Parole(roi.getId(), noeud, l, (byte) 1));
    }

    private void fermer(ServerPlayer p) {
        envoyer(p, new Parole(roi.getId(), "", List.of(), (byte) 2));
    }

    private void partir() {
        KharZuul.note("audience rompue");
        de(qui).connu = true;
        pierre();
    }

    private void pierre() {
        qui = null;
        noeud = "";
        if (etat == Etat.EVEIL && roi.tickCount - debut < 30) {
            dormir();
        } else {
            passer(Etat.RENDORT, roi.penche() ? "trone_recule" : "trone_rendort");
        }
    }

    private void lever(ServerPlayer p) {
        de(p.getUUID()).connu = true;
        // (the screen stays, without words: it is time to look at him)
        envoyer(p, new Parole(roi.getId(), "", List.of(), (byte) 3));
        noeud = "";
        KharZuul.note("il se leve");
        passer(Etat.LEVE, encore ? "trone_leve_vite" : "trone_leve");
    }

    /** For the trial and the pictures. */
    void leverPour(ServerPlayer p, boolean vite) {
        qui = p.getUUID();
        encore = vite;
        lever(p);
    }

    // ------------------------------------------------------------------ tick by tick

    void tick(ServerLevel w) {
        double t = (roi.tickCount - debut) * 0.05;
        ServerPlayer p = qui == null ? null : interlocuteur(w);
        if (qui != null && etat != Etat.LEVE && (p == null || !p.isAlive() || p.distanceToSqr(roi.siege()) > 18 * 18)) {
            if (p != null) {
                fermer(p);
            }
            partir();
            return;
        }
        switch (etat) {
            case DORT -> {
                roi.pierre(100);
                roi.assisJoue("trone_dort", true);
            }
            case EVEIL -> {
                roi.pierre(t < 1.6 ? 100 : 58);
                roi.crisse(w, t, 0.25, 0.85, 1.75, 2.3);
                if (t >= roi.dureeDe("trone_eveil")) {
                    etat = Etat.PARLE;
                    aller(p, ouverture);
                }
            }
            case PARLE -> {
                Noeud n = N.get(noeud);
                double u = (roi.tickCount - noeudDebut) * 0.05;
                boolean penche = dit.startsWith("trone_menace");
                roi.pierre(penche ? 40 : 52);
                if (dit.equals("trone_geste")) {
                    roi.crisse(w, u, 0.2, 0.7, 1.3);
                } else if (dit.equals("trone_menace")) {
                    roi.crisse(w, u, 0.15, 0.9, 1.7);
                }
                if (dit.equals("trone_geste") || dit.equals("trone_menace") || dit.equals("trone_recule")) {
                    if (u >= roi.dureeDe(dit)) {
                        roi.assisJoue(penche ? "trone_menace_tient" : u * 20 < n.pause ? "trone_parle" : "trone_ecoute", true);
                    }
                } else if (dit.equals("trone_parle") && u * 20 > n.pause) {
                    roi.assisJoue("trone_ecoute", true);
                }
                if (n.suite.startsWith("!") && u * 20 > n.pause + 40) {
                    aller(p, n.suite);
                }
            }
            case RENDORT -> {
                boolean recule = roi.clip().endsWith("trone_recule");
                roi.pierre(recule ? 52 : t < 2.4 ? 60 : 100);
                if (recule && t >= roi.dureeDe("trone_recule")) {
                    passer(Etat.RENDORT, "trone_rendort");
                } else if (!recule && t >= roi.dureeDe("trone_rendort")) {
                    dormir();
                }
            }
            case LEVE -> {
                if (roi.seLeve(w, t, encore)) {
                    UUID a = qui;
                    dormir();
                    roi.debout(w, a);
                }
            }
        }
    }

    private ServerPlayer interlocuteur(ServerLevel w) {
        for (ServerPlayer x : KharZuul.ESSAI) {
            if (x.getUUID().equals(qui)) {
                return x;
            }
        }
        ServerPlayer x = w.getServer().getPlayerList().getPlayer(qui);
        return x != null && x.level() == w ? x : null;
    }

    /** What he said, for the trial. */
    String resume() {
        return etat + (noeud.isEmpty() ? "" : " " + noeud);
    }

    void ecrire(CompoundTag t) {
        ListTag l = new ListTag();
        souvenirs.forEach((k, s) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Qui", k);
            c.putInt("Morts", s.morts);
            c.putInt("Fuites", s.fuites);
            c.putBoolean("Connu", s.connu);
            l.add(c);
        });
        t.put("KzSouvenirs", l);
    }

    void lire(CompoundTag t) {
        souvenirs.clear();
        for (Tag u : t.getList("KzSouvenirs", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) u;
            Souvenir s = de(c.getUUID("Qui"));
            s.morts = c.getInt("Morts");
            s.fuites = c.getInt("Fuites");
            s.connu = c.getBoolean("Connu");
        }
        dormir();
    }

    // ------------------------------------------------------------------ between the server and the screen

    private static void envoyer(ServerPlayer p, Parole m) {
        if (!KharZuul.ESSAI.contains(p)) {
            BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
        }
    }

    /** From the client: he has touched the throne. */
    public static void demander(KharZuul roi) {
        BMNetwork.CHANNEL.sendToServer(new Reponse(roi.getId(), "", -2));
    }

    public static void envoyer(int roi, String noeud, int choix) {
        BMNetwork.CHANNEL.sendToServer(new Reponse(roi, noeud, choix));
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Parole.class, Parole::encode, Parole::decode, Parole::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        c.registerMessage(id + 1, Reponse.class, Reponse::encode, Reponse::decode, Reponse::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** genre: 0 he is waking, 1 a line and its answers, 2 it is over, 3 he rises. */
    public record Parole(int roi, String noeud, List<String> choix, byte genre) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(roi);
            b.writeUtf(noeud, 64);
            b.writeCollection(choix, (x, s) -> x.writeUtf(s, 64));
            b.writeByte(genre);
        }

        static Parole decode(FriendlyByteBuf b) {
            return new Parole(b.readVarInt(), b.readUtf(64), b.readList(x -> x.readUtf(64)), b.readByte());
        }

        static void handle(Parole m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.AudienceEcran.recevoir(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** choix: the answer's rank, -1 he leaves, -2 he asks to be heard. */
    public record Reponse(int roi, String noeud, int choix) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(roi);
            b.writeUtf(noeud, 64);
            b.writeByte(choix);
        }

        static Reponse decode(FriendlyByteBuf b) {
            return new Reponse(b.readVarInt(), b.readUtf(64), b.readByte());
        }

        static void handle(Reponse m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null && p.level().getEntity(m.roi) instanceof KharZuul k && k.assis() && p.distanceToSqr(k.siege()) < 20 * 20) {
                    if (m.choix == -2) {
                        k.audience().ouvrir(p, false);
                    } else {
                        k.audience().repondre(p, m.noeud, Mth.clamp(m.choix, -1, 8));
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
