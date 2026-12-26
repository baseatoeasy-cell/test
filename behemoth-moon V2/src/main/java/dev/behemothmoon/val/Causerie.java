package dev.behemothmoon.val;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * v2.35.0 - the words of the Val's two elders. The server composes each page from what this very player has lived (his
 * facts, kept with him) and sends it to him alone, as translation keys: each reads it in his own language. The client
 * only sends back which answer was clicked; what was not offered is refused.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Causerie {

    public static final int MEMOIRES = 0, GARDIEN = 1, SOMMAIRE = 2, CHEF = 3;
    private static final String BASE = "behemothmoon.memoires.", GG = "behemothmoon.gardien.";
    private static ValMemoires registre;

    /** One page shown: who speaks, how it is drawn, which leaf adorns it, its title, its words, its answers. */
    public record Page(int elder, int style, int leaf, Component title, List<Component> words, List<Choice> choices) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(elder);
            b.writeByte(style);
            b.writeByte(leaf);
            b.writeComponent(title);
            b.writeVarInt(words.size());
            words.forEach(b::writeComponent);
            b.writeVarInt(choices.size());
            choices.forEach(c -> {
                b.writeUtf(c.id, 40);
                b.writeComponent(c.label);
            });
        }

        static Page decode(FriendlyByteBuf b) {
            int e = b.readVarInt(), s = b.readByte(), l = b.readByte();
            Component t = b.readComponent();
            List<Component> w = new ArrayList<>();
            for (int n = Math.min(16, b.readVarInt()); n > 0; n--) {
                w.add(b.readComponent());
            }
            List<Choice> c = new ArrayList<>();
            for (int n = Math.min(40, b.readVarInt()); n > 0; n--) {
                c.add(new Choice(b.readUtf(40), b.readComponent()));
            }
            return new Page(e, s, l, t, w, c);
        }

        static void handle(Page m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.CauserieScreen.show(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Choice(String id, Component label) {
    }

    /** An answer clicked; empty when the conversation is closed. */
    public record Answer(int elder, String choice) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(elder);
            b.writeUtf(choice, 40);
        }

        static Answer decode(FriendlyByteBuf b) {
            return new Answer(b.readVarInt(), b.readUtf(40));
        }

        static void handle(Answer m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null && p.level().getEntity(m.elder) instanceof BehemoonElder e) {
                    if (m.choice.isEmpty()) {
                        e.farewell(p.getUUID());
                    } else {
                        e.answer(p, m.choice);
                    }
                } else if (p != null && p.level().getEntity(m.elder) instanceof dev.behemothmoon.creature.ChefDesLegions c) {
                    c.repondre(p, m.choice);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    private Causerie() {
    }

    public static void register(SimpleChannel channel, int first) {
        channel.registerMessage(first, Page.class, Page::encode, Page::decode, Page::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        channel.registerMessage(first + 1, Answer.class, Answer::encode, Answer::decode, Answer::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** v2.38.0 - a page written by someone else than the two elders (the Lord of the Legions). */
    public static void ouvrir(ServerPlayer p, Page page) {
        send(p, page);
    }

    private static void send(ServerPlayer p, Page page) {
        BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), page);
    }

    // ------------------------------------------------------------------ what each player has lived

    /**
     * The campaign's facts of a player (rank in the Val, the scout, meeting with Aelthir, with Thalven...): kept with him
     * through deaths. v2.36.0 - the mirror, Thalven's rest and the scout's quest set theirs; an operator may too, to try the pages.
     */
    public static CompoundTag faits(Player p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, kept);
        }
        if (!kept.contains("BMVal")) {
            kept.put("BMVal", new CompoundTag());
        }
        return kept.getCompound("BMVal");
    }

    public static final List<String> FAITS = List.of("aelthir", "thalven", "refrain", "victoire");

    private static ValMemoires.Faits lus(ServerPlayer p) {
        CompoundTag f = faits(p);
        CompoundTag d = p.getPersistentData();
        int rank = Math.max(0, Math.min(4, f.getInt("rang")));
        return new ValMemoires.Faits(ValMemoires.Rang.values()[rank], f.getBoolean("thalven"), f.getBoolean("aelthir"), f.getBoolean("victoire"), f.getBoolean("refrain"), Eclaireuse.stage(p) >= Eclaireuse.FAIT,
                "", d.getLong("BMValHitUntil"), d.getLong("BMValKillUntil"));
    }

    // ------------------------------------------------------------------ the Keeper of Memories

    private static ValMemoires registre() {
        if (registre == null) {
            List<ValMemoires.Entree> l = new ArrayList<>();
            try (var in = new InputStreamReader(Causerie.class.getResourceAsStream("/behemothmoon_creatures/memoires.json"), StandardCharsets.UTF_8)) {
                for (JsonElement e : JsonParser.parseReader(in).getAsJsonArray()) {
                    JsonObject o = e.getAsJsonObject();
                    String id = o.get("id").getAsString();
                    l.add(new ValMemoires.Entree(id, o.get("chapitre").getAsString(), id, id + ".titre", id + ".bref", id + ".relance", id + ".detail",
                            o.get("renvoi").getAsString(), o.get("si").getAsString()));
                }
            } catch (Exception ex) {
                throw new IllegalStateException("Memory Keeper's register unreadable", ex);
            }
            registre = new ValMemoires(l);
        }
        return registre;
    }

    private static final List<String> CHAPITRES = List.of("Le ciel", "La vie du Val", "Les trois peuples", "Mon histoire");

    private static ValMemoires.Signet signet(CompoundTag f, String k) {
        String s = f.getString(k);
        return s.isEmpty() ? null : new ValMemoires.Signet(s.replace("+", ""), s.endsWith("+"));
    }

    private static String write(ValMemoires.Signet s) {
        return s.id() + (s.detail() ? "+" : "");
    }

    static void memoires(GardienMemoires elder, ServerPlayer p, String choice) {
        ValMemoires r = registre();
        ValMemoires.Faits faits = lus(p);
        CompoundTag f = faits(p);
        long now = p.server.overworld().getGameTime();
        if ("sommaire".equals(choice)) {
            List<Choice> all = new ArrayList<>();
            for (var t : r.sommaire(faits)) {
                all.add(new Choice("p:" + t.id(), Component.translatable(BASE + t.id() + ".nom")));
            }
            ValMemoires.Signet mark = signet(f, "signet");
            if (mark != null && r.consulter(faits, mark, now).isPresent()) {
                all.add(new Choice("marque", Component.translatable(BASE + "marque", Component.translatable(BASE + mark.id() + ".nom"))));
            }
            all.add(new Choice("adieu", Component.translatable(BASE + "adieu")));
            send(p, new Page(elder.getId(), SOMMAIRE, 0, Component.translatable(BASE + "sommaire"), List.of(), all));
            return;
        }
        ValMemoires.Reponse a;
        if (choice == null) {
            a = r.reprendre(faits, signet(f, "derniere"), now);
        } else if (choice.equals("marque")) {
            a = r.reprendre(faits, signet(f, "signet"), now);
        } else if (choice.equals("noter")) {
            a = r.reprendre(faits, signet(f, "derniere"), now);
            f.putString("signet", write(a.page()));
        } else if (choice.startsWith("p:") || choice.startsWith("d:")) {
            var asked = r.consulter(faits, new ValMemoires.Signet(choice.substring(2), choice.startsWith("d:")), now);
            if (asked.isEmpty()) {
                return; // not a page this player may read
            }
            a = asked.get();
        } else {
            return;
        }
        f.putString("derniere", write(a.page()));
        if (choice != null && !choice.equals("noter")) {
            elder.illustrate(a);
        }
        String id = a.page().id();
        List<Component> words = new ArrayList<>();
        words.add(Component.translatable(BASE + a.texte()));
        if (a.position() != null) {
            words.add(Component.translatable(BASE + "rang", Component.translatable(BASE + "rang." + a.position().rang().ordinal())));
            words.add(a.position().hausse() > 0 ? Component.translatable(BASE + "hausse", a.position().hausse()) : Component.translatable(BASE + "prix"));
        }
        List<Choice> c = new ArrayList<>();
        c.add(a.page().detail() ? new Choice("p:" + id, Component.translatable(BASE + "resume")) : new Choice("d:" + id, Component.translatable(BASE + id + ".relance")));
        if (a.voirAussi() != null) {
            c.add(new Choice("p:" + a.voirAussi().id(), Component.translatable(BASE + "voir", Component.translatable(BASE + a.voirAussi().id() + ".nom"))));
        }
        boolean marked = write(a.page()).equals(f.getString("signet"));
        c.add(new Choice("noter", Component.translatable(BASE + (marked ? "note" : "noter"))));
        c.add(new Choice("sommaire", Component.translatable(BASE + "sommaire")));
        c.add(new Choice("adieu", Component.translatable(BASE + "adieu")));
        send(p, new Page(elder.getId(), MEMOIRES, leaf(id), Component.translatable(BASE + a.question()), words, c));
    }

    private static int leaf(String id) {
        int k = 0;
        for (var t : registre().sommaire(new ValMemoires.Faits(ValMemoires.Rang.HEROS, true, true, true, true, true, "", 0, 0))) {
            if (t.id().equals(id)) {
                k = Math.max(0, CHAPITRES.indexOf(t.chapitre()));
            }
        }
        return k;
    }

    // ------------------------------------------------------------------ the Great Guardian

    /**
     * His scenes: scene -> its gesture, then its answers (the scene each leads to). v2.36.0 - the scout of the ford, rewritten
     * after Alexandre (22/12): the bridge, the body, her lantern, and what it says of the Legion's war (val/Eclaireuse).
     */
    private static final java.util.Map<String, String[]> SCENES = java.util.Map.ofEntries(
            java.util.Map.entry("rencontre", new String[]{"salut", "depart", "maitre"}),
            java.util.Map.entry("reprise", new String[]{"dialogue", "depart", "maitre"}),
            java.util.Map.entry("maitre", new String[]{"dialogue", "depart", "miroir"}),
            java.util.Map.entry("miroir", new String[]{"ecoute", "depart"}),
            java.util.Map.entry("depart", new String[]{"projection", "chemin", "indice"}),
            java.util.Map.entry("indice", new String[]{"ecoute", "chemin"}),
            java.util.Map.entry("chemin", new String[]{"chemin"}),
            java.util.Map.entry("loin", new String[]{"ecoute", "maitre"}),
            java.util.Map.entry("en_route", new String[]{"dialogue", "maitre"}),
            java.util.Map.entry("mains_vides", new String[]{"ecoute", "maitre"}),
            java.util.Map.entry("retour", new String[]{"ecoute", "verite"}),
            java.util.Map.entry("verite", new String[]{"ecoute", "eclat"}),
            java.util.Map.entry("eclat", new String[]{"dialogue", "guerre"}),
            java.util.Map.entry("guerre", new String[]{"dialogue", "serment"}),
            java.util.Map.entry("serment", new String[]{"rallumer", "appel"}),
            java.util.Map.entry("appel", new String[]{"dialogue", "miroir"}),
            java.util.Map.entry("souvenir", new String[]{"dialogue", "appel", "maitre", "miroir"}));

    static void gardien(GrandGardien elder, ServerPlayer p, String choice) {
        CompoundTag f = faits(p);
        int stage = Eclaireuse.stage(p);
        String scene;
        if (choice == null) {
            scene = switch (stage) {
                case Eclaireuse.ALLER -> "en_route";
                case Eclaireuse.RETOUR -> Eclaireuse.lantern(p) ? "retour" : "mains_vides";
                case Eclaireuse.FAIT -> "souvenir";
                default -> f.getBoolean("gardien_vu") ? "reprise" : "rencontre";
            };
        } else {
            String on = elder.guests.getOrDefault(p.getUUID(), "");
            String[] was = SCENES.get(on);
            if (was == null || !List.of(was).subList(1, was.length).contains(choice) || choice.equals("depart") && stage != Eclaireuse.RIEN) {
                return;
            }
            scene = choice;
        }
        switch (scene) {
            case "depart", "indice" -> Eclaireuse.seek(elder, p);
            case "chemin" -> {
                if (!Eclaireuse.accept(elder, p)) {
                    scene = "loin";
                }
            }
            case "serment" -> Eclaireuse.finish(p);
            default -> {
            }
        }
        stage = Eclaireuse.stage(p);
        f.putBoolean("gardien_vu", true);
        elder.guests.put(p.getUUID(), scene);
        String[] s = SCENES.get(scene);
        elder.speak(s[0]);
        List<Choice> c = new ArrayList<>();
        for (int i = 1; i < s.length; i++) {
            if (!s[i].equals("depart") || stage == Eclaireuse.RIEN) {
                c.add(new Choice(s[i], Component.translatable(GG + scene + "." + s[i])));
            }
        }
        c.add(new Choice("adieu", Component.translatable(GG + (scene.equals("chemin") ? "partir" : "pause"))));
        send(p, new Page(elder.getId(), GARDIEN, 0, Component.translatable(GG + scene + ".titre"), List.of(Component.translatable(GG + scene + ".texte")), c));
    }

    /** The facts follow the player through his deaths (Forge keeps PERSISTED_NBT_TAG); nothing else to copy. */
    @SubscribeEvent
    public static void left(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity().level() instanceof net.minecraft.server.level.ServerLevel w) {
            for (var x : w.getEntitiesOfClass(BehemoonElder.class, e.getEntity().getBoundingBox().inflate(12))) {
                x.farewell(e.getEntity().getUUID());
            }
        }
    }
}
