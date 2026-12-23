package dev.behemothmoon.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.cinema.Cinema;
import dev.behemothmoon.client.cinema.CinemaClient;
import dev.behemothmoon.world.Behemoon;
import dev.behemothmoon.world.BifrostTravel;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Timer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Semaphore;

/**
 * Never runs in a normal game: only for the build machine (behemothmoon.skyshots.cinema). The first journey to Behemoon and its film, lived
 * for real and recorded: each image is a fixed slice of game time, however long the machine takes to draw it, and the server walks in step.
 * Then it checks what a player must get back, and sees the film again by command, skipped.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class CinemaFilm {

    static final boolean ON = Boolean.getBoolean("behemothmoon.skyshots.cinema");
    private static final int FPS = Integer.getInteger("behemothmoon.skyshots.cinemafps", 24);
    private static final Semaphore STEP = new Semaphore(0);
    private static int stage;
    private static long since = System.currentTimeMillis();
    private static volatile boolean rolling;
    private static boolean seen;
    private static int images, after, ticks;
    private static double base;
    private static Timer timer;
    private static Field lastMs, msPerTick;
    private static Process ffmpeg;
    private static WritableByteChannel out;
    private static ByteBuffer image;
    private static PrintWriter sounds;
    private static String lastState = "";

    private CinemaFilm() {
    }

    private static void log(String s) {
        BehemothMoon.LOGGER.info("[SkyShots] cinema: {}", s);
    }

    private static ServerPlayer player(IntegratedServer s) {
        return s.getPlayerList().getPlayers().isEmpty() ? null : s.getPlayerList().getPlayers().get(0);
    }

    /** Called every client tick until it says it is over. */
    static boolean run(Minecraft mc) {
        IntegratedServer s = mc.getSingleplayerServer();
        long now = System.currentTimeMillis();
        if (s == null || mc.player == null) {
            return stage < 9;
        }
        ticks++;
        switch (stage) {
            case 0 -> {
                s.execute(() -> {
                    s.overworld().setDayTime(17500);
                    ServerPlayer p = player(s);
                    if (p != null) {
                        p.setGameMode(GameType.SURVIVAL);
                    }
                    Cinema.prepare(s);
                });
                mc.options.hideGui = false;
                since = now;
                stage = 1;
                log("looking for the places");
            }
            case 1 -> {
                if (ticks % 400 == 0) {
                    log("places: " + Cinema.status(s));
                }
                if (Cinema.ready(s) || now - since > 15 * 60_000L) {
                    log("places ready after " + (now - since) / 1000 + " s: " + Cinema.status(s));
                    s.execute(() -> BifrostTravel.sendNow(player(s)));
                    since = now;
                    stage = 2;
                }
            }
            case 2 -> {
                if (BehemoonArrival.filmStage() == 1 || now - since > 180_000L) {
                    log("coming down (film stage " + BehemoonArrival.filmStage() + ")");
                    try {
                        roll(mc);
                    } catch (Exception e) {
                        BehemothMoon.LOGGER.error("[SkyShots] cinema", e);
                        return false;
                    }
                    stage = 3;
                }
            }
            case 3 -> {
                String st = CinemaClient.describe();
                String brief = st.substring(0, Math.max(1, st.indexOf(" at ")));
                if (!brief.equals(lastState)) {
                    lastState = brief;
                    log("image " + images + ": " + st);
                }
                seen |= CinemaClient.active();
                if (seen && !CinemaClient.active() && ++after > 90 || images > FPS * 200) {
                    cut();
                    check(mc, s, "after the film");
                    stage = 4;
                    since = now;
                }
            }
            case 4 -> {
                if (now - since > 3000) {
                    s.execute(() -> {
                        ServerPlayer p = player(s);
                        p.teleportTo(p.getX() + 9, p.getY() + 3, p.getZ() + 4);
                    });
                    since = now;
                    stage = 5;
                }
            }
            case 5 -> {
                if (now - since > 4000) {
                    check(mc, s, "before seeing it again");
                    s.execute(() -> log("again: " + Cinema.replay(player(s))));
                    since = now;
                    stage = 6;
                }
            }
            case 6 -> {
                if (CinemaClient.active() && CinemaClient.shot() >= 4 || now - since > 120_000L) {
                    log("skipping at " + CinemaClient.describe());
                    since = now;
                    stage = 7;
                }
            }
            case 7 -> {
                if (mc.screen != null) {
                    mc.screen.keyPressed(32, 0, 0);
                }
                if (!CinemaClient.active() || now - since > 60_000L) {
                    log("skipped after " + (now - since) + " ms");
                    since = now;
                    stage = 8;
                }
            }
            case 8 -> {
                if (now - since > 6000) {
                    check(mc, s, "after skipping");
                    stage = 9;
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void check(Minecraft mc, IntegratedServer s, String when) {
        ServerPlayer p = player(s);
        var adv = s.getAdvancements().getAdvancement(BehemothMoon.id("behemoon"));
        var trip = s.getAdvancements().getAdvancement(BehemothMoon.id("voyage"));
        log(when + ": server at " + p.position() + ", screen at " + mc.player.position() + ", camera is the player " + (mc.getCameraEntity() == mc.player)
                + ", screen " + mc.screen + ", interface hidden " + mc.options.hideGui + ", chunks on screen " + mc.level.getChunkSource().getLoadedChunksCount()
                + ", under them " + mc.level.getBlockState(mc.player.blockPosition().below()) + ", hour " + mc.level.getDayTime() + " / " + s.overworld().getDayTime()
                + ", film due " + Cinema.due(p) + ", advancement " + (adv != null && p.getAdvancements().getOrStartProgress(adv).isDone())
                + ", lands visited " + (trip == null ? "?" : p.getAdvancements().getOrStartProgress(trip).getCompletedCriteria())
                + ", health " + p.getHealth() + ", on Behemoon " + Behemoon.is(p.level()));
    }

    // ------------------------------------------------------------------ the camera of the build machine

    private static void roll(Minecraft mc) throws Exception {
        for (Field f : Minecraft.class.getDeclaredFields()) {
            if (f.getType() == Timer.class) {
                f.setAccessible(true);
                timer = (Timer) f.get(mc);
            }
        }
        for (Field f : Timer.class.getDeclaredFields()) {
            f.setAccessible(true);
            if (f.getType() == long.class) {
                lastMs = f;
            } else if (f.getType() == float.class && Math.abs(f.getFloat(timer) - 50.0F) < 0.01F) {
                msPerTick = f;
            }
        }
        RenderTarget r = mc.getMainRenderTarget();
        Path d = mc.gameDirectory.toPath().resolve("screenshots");
        Files.createDirectories(d);
        String tag = System.getProperty("behemothmoon.skyshots.tag", "plain");
        sounds = new PrintWriter(Files.newBufferedWriter(d.resolve("cinema-" + tag + "-sons.txt")), true);
        ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", r.width + "x" + r.height, "-r", "" + FPS, "-i", "-",
                "-vf", "vflip", "-c:v", "libx264", "-preset", "veryfast", "-crf", "21", "-maxrate", "8M", "-bufsize", "16M", "-pix_fmt", "yuv420p",
                d.resolve("cinema-" + tag + ".mp4").toString()).redirectErrorStream(true).redirectOutput(d.resolve("cinema-" + tag + "-ffmpeg.txt").toFile()).start();
        out = Channels.newChannel(ffmpeg.getOutputStream());
        image = MemoryUtil.memAlloc(r.width * r.height * 4);
        base = System.currentTimeMillis() / 1000.0;
        CinemaClient.testClock = () -> base + images / (double) FPS;
        rolling = true;
    }

    private static void cut() {
        if (!rolling) {
            return;
        }
        rolling = false;
        CinemaClient.testClock = null;
        STEP.release(1000);
        try {
            lastMs.setLong(timer, Util.getMillis());
            msPerTick.setFloat(timer, 50.0F);
            out.close();
            ffmpeg.waitFor();
        } catch (Exception e) {
            BehemothMoon.LOGGER.error("[SkyShots] cinema", e);
        }
        sounds.close();
        log("recorded " + images + " images");
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (ON && rolling && e.phase == TickEvent.Phase.START) {
            long end = System.currentTimeMillis() + 60_000;
            e.getServer().managedBlock(() -> STEP.tryAcquire() || !rolling || System.currentTimeMillis() > end);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (!ON || !rolling || e.phase != TickEvent.Phase.START) {
            return;
        }
        STEP.release();
        for (int i = 0; i < 4000 && STEP.availablePermits() > 1; i++) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException x) {
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onRender(TickEvent.RenderTickEvent e) {
        if (!ON || !rolling || e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        try {
            if (mc.level != null && !CinemaClient.waiting()) {
                RenderTarget r = mc.getMainRenderTarget();
                image.clear();
                GlStateManager._pixelStore(GL11.GL_PACK_ALIGNMENT, 1);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, r.getColorTextureId());
                GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, image);
                while (image.hasRemaining()) {
                    out.write(image);
                }
                images++;
                if (images % (FPS * 2) == 0) {
                    log("image " + images + ", " + CinemaClient.describe() + ", " + mc.fpsString);
                }
            }
            lastMs.setLong(timer, Util.getMillis() - 1_000_000_000L);
            msPerTick.setFloat(timer, 1.0E9F / (20.0F / FPS));
        } catch (Exception x) {
            BehemothMoon.LOGGER.error("[SkyShots] cinema", x);
            cut();
        }
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (ON && rolling && s != null) {
            sounds.println(String.format(Locale.ROOT, "%.3f %s %s", images / (double) FPS, s.getLocation(), s.getSource()));
        }
    }
}
