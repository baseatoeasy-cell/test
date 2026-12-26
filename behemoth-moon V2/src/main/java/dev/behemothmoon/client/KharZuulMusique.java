package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** The music of his fight: one piece for the King, one for his anger, one for the Primordial, one for the end, one when he leaves. Slider "Music". */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class KharZuulMusique {

    private static final double PORTEE = 110;
    private static final List<Piste> PISTES = new ArrayList<>();
    private static String voulue = "";
    private static int attente;

    private KharZuulMusique() {
    }

    /** The piece for each moment; "" is silence. */
    private static String piece(int m) {
        return switch (m) {
            case 1 -> "roi";
            case 2, 3 -> "colere";
            case 4, 5 -> "primordial";
            case 6 -> "fin_des_mondes";
            case 7 -> "adieu";
            default -> "";
        };
    }

    public static String courante() {
        return voulue;
    }

    /** (for the automatic pictures) what the sound engine is really playing. */
    static String joue() {
        StringBuilder b = new StringBuilder();
        for (Piste p : PISTES) {
            b.append(p.getLocation().getPath()).append(Minecraft.getInstance().getSoundManager().isActive(p) ? " joue " : " NE JOUE PAS ").append(String.format("%.2f ", p.fort()));
        }
        return b.toString().trim();
    }

    /** (for the film) each piece, and how loud it is. */
    static java.util.Map<String, Float> volumes() {
        java.util.Map<String, Float> m = new java.util.TreeMap<>();
        PISTES.forEach(p -> m.merge(p.getLocation().getPath(), p.fort(), Math::max));
        return m;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            PISTES.forEach(p -> mc.getSoundManager().stop(p));
            PISTES.clear();
            voulue = "";
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        KharZuul roi = null;
        double pres = PORTEE * PORTEE;
        for (var x : mc.level.entitiesForRendering()) {
            if (x instanceof KharZuul k && k.musique() > 0 && k.distanceToSqr(mc.player) < pres) {
                pres = k.distanceToSqr(mc.player);
                roi = k;
            }
        }
        String v = piece(roi == null ? dev.behemothmoon.client.fx.VeshCiel.musique() : roi.musique());
        if (!v.equals(voulue)) {
            // what was playing dies away; his farewell is not a song that goes on once he has gone
            boolean suite = voulue.equals("adieu") && v.isEmpty();
            for (Piste p : PISTES) {
                p.pas = suite ? 1 / 90.0F : v.isEmpty() ? 1 / 50.0F : 1 / 24.0F;
                p.but = 0;
            }
            voulue = v;
            attente = 0;
            if (!v.isEmpty()) {
                jouer(mc, v, v.equals("adieu") || v.equals("roi") ? 1 : 0.35F);
            }
        } else if (!v.isEmpty() && !v.equals("adieu") && PISTES.stream().noneMatch(p -> p.but > 0 && mc.getSoundManager().isActive(p)) && ++attente > 60) {
            // (sounds reloaded in the middle of the fight, or no channel free: it comes back)
            attente = 0;
            PISTES.removeIf(p -> p.but > 0);
            jouer(mc, v, 0);
        }
        PISTES.removeIf(p -> {
            p.avancer();
            if (p.but == 0 && p.fort() <= 0) {
                mc.getSoundManager().stop(p);
                return true;
            }
            return false;
        });
        if (!PISTES.isEmpty()) {
            mc.getMusicManager().stopPlaying();
        }
    }

    private static void jouer(Minecraft mc, String nom, float depart) {
        Piste p = new Piste(nom, depart);
        PISTES.add(p);
        mc.getSoundManager().play(p);
    }

    /** No other music over his. */
    @SubscribeEvent
    public static void autre(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (!PISTES.isEmpty() && s != null && s.getSource() == SoundSource.MUSIC && !(s instanceof Piste)) {
            e.setSound(null);
        }
    }

    private static final class Piste extends AbstractTickableSoundInstance {
        private float but = 1, pas = 1 / 20.0F;

        private Piste(String nom, float depart) {
            super(SoundEvent.createVariableRangeEvent(BehemothMoon.id("musique.khar_zuul." + nom)), SoundSource.MUSIC, RandomSource.create());
            looping = !nom.equals("adieu");
            relative = true;
            attenuation = Attenuation.NONE;
            volume = Math.max(depart, 0.001F);
        }

        private void avancer() {
            volume = but > volume ? Math.min(but, volume + pas) : Math.max(but, volume - pas);
        }

        private float fort() {
            return volume;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
        }
    }
}
