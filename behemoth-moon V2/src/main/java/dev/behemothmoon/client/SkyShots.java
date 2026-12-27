package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import dev.behemothmoon.world.BifrostTravel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Automatic in-game captures of Behemoon's sky (v2.11.0) - a test tool, inert in normal play.
 * <p>
 * Only when the game is started with {@code -Dbehemothmoon.skyshots=true} (the "Sky screenshots" workflow does it on a
 * virtual screen, without shaders, then with Oculus + Complementary): it creates a creative world, goes to each of the
 * four lands of Behemoon, and at dawn, by day, at dusk and at night takes screenshots toward the sun, the other way and
 * the zenith; then the eight phases of each moon, the Overworld, the arrival title and a view from under the water.
 * It writes a report (time spent drawing the sky, frames per second, shader detection) and quits.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class SkyShots {

    static final boolean ON = Boolean.getBoolean("behemothmoon.skyshots");
    private static final String TAG = System.getProperty("behemothmoon.skyshots.tag", "plain");
    private static final long BASE_DAY = 10L * 24000L;
    private static final String[] LAND_NAMES = {"vale", "regolith", "wastes", "sea"};
    @SuppressWarnings("unchecked")
    private static final ResourceKey<Biome>[] LANDS = new ResourceKey[]{Behemoon.SELENIAN_VALE, Behemoon.REGOLITH_SEAS,
            Behemoon.SCARLET_WASTES, Behemoon.SCARLET_SEA};

    private interface Step {
        /** Does its work; returns how many ticks to wait afterwards (frames are waited too). */
        int run(Minecraft mc);
    }

    private static final List<Step> STEPS = new ArrayList<>();
    private static int stage;
    private static int index;
    private static int waitTicks;
    private static int waitFrames;
    private static int idle;
    private static float yaw, pitch;
    private static boolean aiming;
    private static boolean freeMotion;
    /** A step that waits for something sets this: it runs again on the next tick, without waiting frames. */
    private static boolean polling;
    private static long started;
    private static PrintWriter report;
    private static final Vec3[] SITES = new Vec3[4];
    private static Vec3 water;

    private SkyShots() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (ON && stage == 0 && event.getScreen() instanceof TitleScreen) {
            stage = 1;
            started = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!ON) {
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            aim();
        } else if (waitFrames > 0) {
            waitFrames--;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (stage > 0 && System.currentTimeMillis() - started > 75L * 60L * 1000L) {
            log("watchdog: giving up after 75 minutes");
            finish(mc);
            return;
        }
        switch (stage) {
            case 1 -> {
                stage = 2;
                log("creating the test world");
                mc.createWorldOpenFlows().createFreshLevel("skyshots_" + TAG,
                        new LevelSettings("skyshots_" + TAG, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(),
                                WorldDataConfiguration.DEFAULT),
                        new WorldOptions(424242L, false, false), WorldPresets::createNormalWorldDimensions);
            }
            case 2 -> {
                if (mc.level != null && mc.player != null) {
                    closeStrayScreen(mc);
                    if (++idle % 200 == 0) {
                        log("in the world, waiting (screen: " + (mc.screen == null ? "none" : mc.screen.getClass().getName()) + ")");
                    }
                }
                if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && mc.screen == null) {
                    if (idle > 100) {
                        stage = 3;
                        openReport(mc);
                        mc.options.hideGui = true;
                        mc.options.bobView().set(false);
                        plan(mc);
                    }
                }
            }
            case 3 -> {
                closeStrayScreen(mc);
                aim();
                if (waitTicks > 0) {
                    waitTicks--;
                    return;
                }
                if (waitFrames > 0) {
                    return;
                }
                if (index >= STEPS.size()) {
                    stage = 4;
                    waitTicks = 100;
                    return;
                }
                try {
                    waitTicks = STEPS.get(index++).run(mc);
                } catch (Throwable t) {
                    log("step " + index + " failed: " + t);
                    BehemothMoon.LOGGER.error("[SkyShots] step failed", t);
                    waitTicks = 5;
                }
                waitFrames = polling ? 0 : 4;
                polling = false;
            }
            case 4 -> {
                if (--waitTicks <= 0 && !VeshReprise.tourner(mc)) {
                    finish(mc);
                }
            }
            default -> {
            }
        }
    }

    /** A pause menu or a message screen opened by itself (the virtual screen has no focus): close it. */
    /** v2.16.0: a screen opened on purpose by a step (menus to capture): left open. */
    private static boolean keepScreen;

    private static void closeStrayScreen(Minecraft mc) {
        if (keepScreen || mc.screen == null || mc.level == null) {
            return;
        }
        String name = mc.screen.getClass().getSimpleName();
        if (name.contains("Loading") || name.contains("Receiving") || name.contains("Progress") || name.contains("Connect") || name.equals("RondeEcran") || name.equals("RevancheEcran") || name.equals("ReinforcerScreen")) {
            return;
        }
        log("closing a stray screen: " + mc.screen.getClass().getName());
        mc.setScreen(null);
    }

    private static void finish(Minecraft mc) {
        stage = 5;
        log("done");
        if (report != null) {
            report.close();
        }
        mc.stop();
    }

    // ------------------------------------------------------------------ the plan

    private static void plan(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (KharZuulFilm.OUI) {
            keepScreen = true;
            aiming = false;
            STEPS.add(mc2 -> {
                if (KharZuulFilm.tourner(mc2)) {
                    index--;
                    polling = true;
                    return 1;
                }
                return 20;
            });
            return;
        }
        // find the four lands, and a place above the trees in each; and some water in the vale
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            if (moon == null) {
                log("Behemoon does not exist in this world!");
                return;
            }
            server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
            server.overworld().setWeatherParameters(1000000, 0, false, false);
            for (int l = 0; l < 4; l++) {
                ResourceKey<Biome> key = LANDS[l];
                var found = moon.findClosestBiome3d(h -> h.is(key), new BlockPos(0, 100, 0), 6400, 32, 64);
                if (found == null) {
                    log("land not found: " + LAND_NAMES[l]);
                    continue;
                }
                // in the heart of the land, not on its edge (the closest one to the centre touches its neighbour)
                BlockPos heart = dev.behemothmoon.world.BiomeHeart.find(moon, key, found.getFirst(), 128);
                log("land " + LAND_NAMES[l] + ": closest at " + found.getFirst().toShortString() + ", heart at " + heart.toShortString()
                        + " (reach " + dev.behemothmoon.world.BiomeHeart.reach(moon, key, heart.getX(), heart.getZ()) + ")");
                BlockPos p = surfaceOf(moon, heart, key, l != 3);
                int top = 0;
                for (int dx = -6; dx <= 6; dx += 3) {
                    for (int dz = -6; dz <= 6; dz += 3) {
                        moon.getChunk((p.getX() + dx) >> 4, (p.getZ() + dz) >> 4);
                        top = Math.max(top, moon.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX() + dx, p.getZ() + dz));
                    }
                }
                SITES[l] = new Vec3(p.getX() + 0.5, Math.max(top, moon.getSeaLevel()) + 6, p.getZ() + 0.5);
                log("land " + LAND_NAMES[l] + " at " + p.toShortString() + ", camera at y=" + (int) SITES[l].y);
                if (l == 0) {
                    for (int r = 0; r < 200 && water == null; r += 4) {
                        for (int a = 0; a < 16 && water == null; a++) {
                            int x = p.getX() + (int) (Math.cos(a * Math.PI / 8) * r), z = p.getZ() + (int) (Math.sin(a * Math.PI / 8) * r);
                            moon.getChunk(x >> 4, z >> 4);
                            int y = moon.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                            if (moon.getFluidState(new BlockPos(x, y, z)).isSource() && moon.getFluidState(new BlockPos(x, y - 2, z)).isSource()
                                    && moon.canSeeSky(new BlockPos(x, y + 1, z)) && moon.getBlockState(new BlockPos(x + 2, y + 3, z)).isAir()
                                    && moon.getBlockState(new BlockPos(x - 2, y + 3, z)).isAir() && moon.getBlockState(new BlockPos(x, y + 3, z + 2)).isAir()
                                    && moon.getBlockState(new BlockPos(x, y + 3, z - 2)).isAir()) {
                                water = new Vec3(x + 0.5, y - 1.5, z + 0.5);
                            }
                        }
                    }
                }
            }
        });
        log("shaders in use: " + BehemoonSky.shaders() + ", dome: " + BehemoonSky.domeMode());

        if (Boolean.getBoolean("behemothmoon.skyshots.census") && SITES[0] != null) {
            census(mc);
            log("census plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.regolith") && SITES[1] != null) {
            regolith(mc);
            log("regolith plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.scarlet") && SITES[2] != null) {
            scarlet(mc);
            log("scarlet plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.legion") && SITES[2] != null) {
            legion(mc);
            log("legion plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.terraces") && SITES[1] != null) {
            terraces(mc);
            log("terraces plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.jei") && SITES[0] != null) {
            jei(mc);
            log("jei plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.farm") && SITES[0] != null) {
            farm(mc);
            log("farm plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.habitat") && SITES[0] != null) {
            habitat(mc);
            log("habitat plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.kharzuul") && SITES[2] != null) {
            kharzuul(mc);
            log("kharzuul plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.creatures") && SITES[0] != null) {
            creatures(mc);
            log("creatures plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.ui")) {
            ui(mc);
            log("ui plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.showcase") && SITES[0] != null) {
            showcase(mc);
            log("showcase plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.repro")) {
            // Alexandre's view of the cut in the sky (v2.11.2): Scarlet wastes, day 0 at 14428, yaw 25.3, pitch -41.5,
            // with each layer of the sky left out in turn, to find the one that draws it
            net.minecraft.world.phys.Vec3 site = SITES[2] != null ? SITES[2] : SITES[0];
            if (site != null) {
                STEPS.add(mc2 -> teleport(mc2, site) ? 400 : 1);
                for (long dayTime : new long[]{14428, 16000}) {
                    STEPS.add(mc2 -> setTime(mc2, dayTime));
                    for (float[] view : new float[][]{{25.3F, -41.5F}, {25.3F, -70.0F}, {65.0F, -41.5F}, {-15.0F, -41.5F}}) {
                        for (String debug : new String[]{"", "nonebula", "nogalaxies", "nomoons,noworld", "nometeors,nolinks,nobright", "nodome",
                                "nonebula,nogalaxies,nomoons,noworld,nometeors,nolinks,nobright,nosun"}) {
                            STEPS.add(mc2 -> {
                                System.setProperty("behemothmoon.sky.debug", debug);
                                yaw = view[0];
                                pitch = view[1];
                                aiming = true;
                                return 30;
                            });
                            String name = "repro_" + dayTime + "_" + Math.round(view[0]) + "_" + Math.round(-view[1]) + "_"
                                    + (debug.isEmpty() ? "all" : debug.length() > 40 ? "bare" : debug.replace(",", "+"));
                            STEPS.add(mc2 -> shot(mc2, name));
                        }
                    }
                }
                STEPS.add(mc2 -> {
                    System.clearProperty("behemothmoon.sky.debug");
                    return 0;
                });
            }
            log("repro plan: " + STEPS.size() + " steps");
            return;
        }
        if (Boolean.getBoolean("behemothmoon.skyshots.quick") && SITES[0] != null) {
            long dusk = dayTimeForSun(11500, 13500, 0.0F);
            STEPS.add(mc2 -> teleport(mc2, SITES[0]) ? 400 : 1);
            for (long time : new long[]{3500, dusk, 18000}) {
                long dayTime = BASE_DAY + time;
                STEPS.add(mc2 -> setTime(mc2, dayTime));
                STEPS.add(mc2 -> look(mc2, dayTime, 0));
                STEPS.add(mc2 -> shot(mc2, "vale_quick_" + time + "_a"));
                STEPS.add(mc2 -> look(mc2, dayTime, 1));
                STEPS.add(mc2 -> shot(mc2, "vale_quick_" + time + "_b"));
            }
            for (int m = 0; m < 3; m++) {
                int moon = m;
                long dayTime = dayTimeForPhase(moon, 0);
                STEPS.add(mc2 -> setTime(mc2, dayTime));
                STEPS.add(mc2 -> aimAt(BehemoonSky.moonDirection(moon, timeOfDay(dayTime), dayTime / 24000.0)));
                STEPS.add(mc2 -> shot(mc2, "vale_quick_moon" + moon));
            }
            log("quick plan: " + STEPS.size() + " steps");
            return;
        }
        arrivalFilm();
        long sunrise = dayTimeForSun(22000, 24000, 0.04F);
        long sunset = dayTimeForSun(11500, 13500, 0.0F);
        long[] times = {sunrise, 3500, sunset, 18000};
        String[] timeNames = {"1sunrise", "2day", "3sunset", "4night"};
        for (int l = 0; l < 4; l++) {
            int land = l;
            if (SITES[l] == null) {
                continue;
            }
            STEPS.add(mc2 -> teleport(mc2, SITES[land]) ? (land == 0 ? 400 : 300) : 1);
            for (int t = 0; t < 4; t++) {
                long dayTime = BASE_DAY + times[t];
                String name = LAND_NAMES[land] + "_" + timeNames[t];
                STEPS.add(mc2 -> setTime(mc2, dayTime));
                STEPS.add(mc2 -> look(mc2, dayTime, 0));
                STEPS.add(mc2 -> shot(mc2, name + "_a_sun"));
                STEPS.add(mc2 -> look(mc2, dayTime, 1));
                STEPS.add(mc2 -> shot(mc2, name + "_b_opposite"));
                STEPS.add(mc2 -> look(mc2, dayTime, 2));
                STEPS.add(mc2 -> shot(mc2, name + "_c_zenith"));
            }
        }
        // in the vale: the Overworld, the eight phases of each moon, the title, under the water
        if (SITES[0] != null) {
            STEPS.add(mc2 -> teleport(mc2, SITES[0]) ? 300 : 1);
            STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 18000));
            STEPS.add(mc2 -> aimAt(BehemoonSky.worldDirection()));
            STEPS.add(mc2 -> shot(mc2, "vale_world"));
            // the two far galaxies (Alexandre saw the band of the galaxy cut along a straight line beside the orange one)
            for (int gi = 0; gi < 2; gi++) {
                int galaxy = gi;
                STEPS.add(mc2 -> {
                    Vector3f d = BehemoonSky.galaxyDirection(galaxy, timeOfDay(BASE_DAY + 18000));
                    if (d.y < 0.05F) {
                        log("galaxy " + galaxy + " below the horizon at 18000");
                    }
                    return aimAt(d);
                });
                STEPS.add(mc2 -> shot(mc2, "vale_galaxy_" + galaxy));
            }
            for (int m = 0; m < 3; m++) {
                for (int k = 0; k < 8; k++) {
                    int moon = m, phase = k;
                    long dayTime = dayTimeForPhase(moon, phase);
                    STEPS.add(mc2 -> setTime(mc2, dayTime));
                    STEPS.add(mc2 -> {
                        float tod = timeOfDay(dayTime);
                        return aimAt(BehemoonSky.moonDirection(moon, tod, dayTime / 24000.0));
                    });
                    STEPS.add(mc2 -> shot(mc2, "moon_" + moon + "_" + new String[]{"kaelun", "ilun", "vesh"}[moon] + "_phase" + phase));
                }
            }
            // without shaders: the sky's own soft shader against the game's (which cut a hard edge into glows)
            for (long time : new long[]{3500, 18000}) {
                for (String debug : new String[]{"", "vanillashader"}) {
                    long dayTime = BASE_DAY + time;
                    int v = time == 3500 ? 0 : 2;
                    STEPS.add(mc2 -> {
                        if (BehemoonSky.shaders()) {
                            return 0;
                        }
                        System.setProperty("behemothmoon.sky.debug", debug);
                        setTime(mc2, dayTime);
                        return look(mc2, dayTime, v) + 20;
                    });
                    STEPS.add(mc2 -> BehemoonSky.shaders() ? 0 : shot(mc2, "vale_soft_" + time + "_" + (debug.isEmpty() ? "mod" : debug)));
                }
            }
            STEPS.add(mc2 -> {
                System.clearProperty("behemothmoon.sky.debug");
                return 1;
            });
            STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 3500));
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                BehemoonTitle.show();
                yaw = 90.0F;
                pitch = -10.0F;
                return 45;
            });
            STEPS.add(mc2 -> shot(mc2, "vale_title"));
            STEPS.add(mc2 -> {
                mc2.options.hideGui = true;
                return 1;
            });
            // the fireflies over the prairie at night, and the glowing river from its bank
            STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 18000));
            STEPS.add(mc2 -> teleport(mc2, ground(mc2, SITES[0])) ? 220 : 1);
            STEPS.add(mc2 -> {
                yaw = 30.0F;
                pitch = 8.0F;
                aiming = true;
                return 60;
            });
            STEPS.add(mc2 -> {
                log("fireflies: tried " + Fireflies.tried + ", spawned " + Fireflies.spawned + ", not in the Vale " + Fireflies.notVale
                        + ", no sky " + Fireflies.noSky + ", blocked " + Fireflies.blocked + "; particles now " + mc2.particleEngine.countParticles());
                return shot(mc2, "vale_fireflies");
            });
            if (water != null) {
                STEPS.add(mc2 -> teleport(mc2, water.add(0, 5.5, 0)) ? 160 : 1);
                STEPS.add(mc2 -> {
                    yaw = 0.0F;
                    pitch = 55.0F;
                    aiming = true;
                    return 20;
                });
                STEPS.add(mc2 -> shot(mc2, "vale_river_night"));
            }
            STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 3500));
            if (water != null) {
                STEPS.add(mc2 -> teleport(mc2, water) ? 120 : 1);
                STEPS.add(mc2 -> {
                    yaw = 0.0F;
                    pitch = -45.0F;
                    return 10;
                });
                STEPS.add(mc2 -> shot(mc2, "vale_underwater"));
            }

        }
        log("plan: " + STEPS.size() + " steps");
    }

    /**
     * The arrival as a player lives it: up the light from the Overworld (as with the command), then the film of the
     * landing on the Vale, photographed at five moments, with the screen shown (bars, title).
     */
    private static void arrivalFilm() {
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2500));
        STEPS.add(mc2 -> {
            MinecraftServer server = mc2.getSingleplayerServer();
            server.executeBlocking(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
                if (player != null) {
                    player.getAbilities().flying = false;
                    player.getAbilities().mayfly = false;
                    player.onUpdateAbilities();
                    BifrostTravel.sendNow(player);
                }
            });
            if (mc2.player != null) {
                mc2.player.getAbilities().flying = false;
            }
            aiming = false;
            mc2.options.hideGui = false;
            log("arrival: sent up the light");
            return 10;
        });
        STEPS.add(untilFilm(0, 0.0F, "the light"));
        STEPS.add(untilFilm(1, 0.3F, "the world loaded"));
        STEPS.add(mc2 -> shot(mc2, "arrival_1_light"));
        STEPS.add(untilFilm(1, 1.9F, "the light opening"));
        STEPS.add(mc2 -> shot(mc2, "arrival_2_reveal"));
        STEPS.add(untilFilm(1, 4.0F, "the title"));
        STEPS.add(mc2 -> shot(mc2, "arrival_3_title"));
        STEPS.add(untilFilm(1, 7.0F, "the descent"));
        STEPS.add(mc2 -> shot(mc2, "arrival_4_descent"));
        STEPS.add(untilFilm(2, 0.35F, "the landing"));
        STEPS.add(mc2 -> shot(mc2, "arrival_5_landed"));
        STEPS.add(mc2 -> {
            log("arrival: film stage " + BehemoonArrival.filmStage() + ", player at " + (mc2.player == null ? "?" : mc2.player.blockPosition().toShortString()));
            mc2.options.hideGui = true;
            return 40;
        });
    }

    /** Waits (up to 90 s) until the film of the arrival reaches that stage and that many seconds into it. */
    private static Step untilFilm(int filmStage, float seconds, String what) {
        long[] deadline = {0L};
        return mc2 -> {
            long now = System.currentTimeMillis();
            if (deadline[0] == 0L) {
                deadline[0] = now + 90_000L;
            }
            int at = BehemoonArrival.filmStage();
            boolean reached = filmStage == 0 ? at >= 0 : at > filmStage || at == filmStage && BehemoonArrival.filmSeconds() >= seconds;
            if (!reached && now < deadline[0]) {
                index--;
                polling = true;
                return 0;
            }
            log("arrival: " + what + (reached ? "" : " NOT reached (film stage " + at + ")") + " after "
                    + (now - deadline[0] + 90_000L) + " ms");
            return 0;
        };
    }

    /** Near that point, a place whose surface really is that land (on land for the lands, on water for the sea). */
    private static BlockPos surfaceOf(ServerLevel moon, BlockPos near, ResourceKey<Biome> key, boolean land) {
        for (int r = 0; r <= 256; r += 8) {
            for (int a = 0; a < Math.max(1, r / 4); a++) {
                double angle = a * Math.PI * 2.0 / Math.max(1, r / 4);
                int x = near.getX() + (int) (Math.cos(angle) * r), z = near.getZ() + (int) (Math.sin(angle) * r);
                moon.getChunk(x >> 4, z >> 4);
                int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos at = new BlockPos(x, y, z);
                boolean wet = !moon.getFluidState(at.below()).isEmpty();
                if (moon.getBiome(at).is(key) && (land ? !wet && y > moon.getSeaLevel() + 2 : wet)) {
                    return at;
                }
            }
        }
        return near;
    }

    // ------------------------------------------------------------------ steps

    private static boolean teleport(Minecraft mc, Vec3 to) {
        MinecraftServer server = mc.getSingleplayerServer();
        boolean[] ok = {false};
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            ServerPlayer player = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
            if (moon == null || player == null) {
                return;
            }
            BifrostTravel.carry(player, moon, to, yaw, pitch);
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            ok[0] = true;
        });
        if (mc.player != null) {
            mc.player.getAbilities().flying = true;
        }
        BehemoonSky.snapLands();
        log("teleported to " + (int) to.x + " " + (int) to.y + " " + (int) to.z + " ok=" + ok[0]);
        return ok[0];
    }

    /** Standing on the ground there (eyes at 1.6 blocks). */



    // ------------------------------------------------------------------ v2.22.0: the Mers de Regolithe

    /** Clip sequences seen per creature (species/entity id -> clips in order), filled on the server while watching. */
    static final java.util.Map<String, java.util.List<String>> CLIPS_SEEN = new java.util.concurrent.ConcurrentSkipListMap<>();
    static volatile boolean watchClips;

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (!watchClips || event.phase != net.minecraftforge.event.TickEvent.Phase.END) {
            return;
        }
        ServerLevel moon = event.getServer().getLevel(Behemoon.LEVEL);
        if (moon == null || moon.players().isEmpty()) {
            return;
        }
        Vec3 at = moon.players().get(0).position();
        for (dev.behemothmoon.creature.BehemoonCreature c : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(96))) {
            var list = CLIPS_SEEN.computeIfAbsent(c.species().id + "#" + c.getId(), k -> new java.util.ArrayList<>());
            String clip = c.clip();
            if ((list.isEmpty() || !list.get(list.size() - 1).equals(clip)) && list.size() < 40) {
                list.add(clip);
            }
        }
    }

    private static void clipsLog(String what, String species) {
        CLIPS_SEEN.forEach((k, v) -> {
            if (k.startsWith(species + "#")) {
                log(what + " " + k + ": " + v);
            }
        });
    }

    /** The first water column around the site with at least this depth (its top water block), or null. */
    private static BlockPos sea(ServerLevel moon, Vec3 near, int minDepth, int maxDepth) {
        return sea(moon, near, minDepth, maxDepth, Behemoon.REGOLITH_SEAS);
    }

    private static BlockPos sea(ServerLevel moon, Vec3 near, int minDepth, int maxDepth, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> biome) {
        for (int r = 0; r < 160; r += 4) {
            for (int a = 0; a < 24; a++) {
                int x = (int) (near.x + Math.cos(a * Math.PI / 12) * r), z = (int) (near.z + Math.sin(a * Math.PI / 12) * r);
                moon.getChunk(x >> 4, z >> 4);
                if (!moon.getBiome(new BlockPos(x, 60, z)).is(biome)) {
                    continue;
                }
                int y = moon.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                BlockPos top = new BlockPos(x, y, z);
                int d = 0;
                while (d < 60 && moon.getFluidState(top.below(d)).is(net.minecraft.tags.FluidTags.WATER)) {
                    d++;
                }
                if (d >= minDepth && d <= maxDepth) {
                    return top;
                }
            }
        }
        return null;
    }

    /** A dry standing place at the water's edge (mineral ground, water within 2 blocks), or null. */
    private static BlockPos shore(ServerLevel moon, Vec3 near) {
        for (int r = 0; r < 160; r += 3) {
            for (int a = 0; a < 24; a++) {
                int x = (int) (near.x + Math.cos(a * Math.PI / 12) * r), z = (int) (near.z + Math.sin(a * Math.PI / 12) * r);
                moon.getChunk(x >> 4, z >> 4);
                int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos p = new BlockPos(x, y, z);
                if (!moon.getFluidState(p).isEmpty() || !moon.getFluidState(p.below()).isEmpty() || !moon.getBiome(p).is(Behemoon.REGOLITH_SEAS)) {
                    continue;
                }
                boolean w = false;
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 0, 2))) {
                    if (moon.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)) {
                        w = true;
                        break;
                    }
                }
                // and dry ground around (room for the herd and the pack)
                int dry = 0;
                for (int dx = -6; dx <= 6; dx += 3) {
                    for (int dz = -6; dz <= 6; dz += 3) {
                        BlockPos q = new BlockPos(x + dx, moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz), z + dz);
                        if (moon.getFluidState(q).isEmpty() && moon.getFluidState(q.below()).isEmpty()) {
                            dry++;
                        }
                    }
                }
                if (w && dry >= 14) {
                    return p;
                }
            }
        }
        return null;
    }

    private static dev.behemothmoon.creature.BehemoonCreature put(ServerLevel moon, String id, double x, double y, double z, float yaw) {
        var c = dev.behemothmoon.registry.ModCreatures.TYPES.get(id).get().create(moon);
        if (c == null) {
            return null;
        }
        c.moveTo(x, y, z, yaw, 0.0F);
        c.finalizeSpawn(moon, moon.getCurrentDifficultyAt(c.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        c.setPersistenceRequired();
        moon.addFreshEntity(c);
        return c;
    }

    private static ServerPlayer sp(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** The CI tester has no armour: Resistance IV for the fights (a real player comes over-equipped), full health. */
    private static void armoured(ServerPlayer p) {
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2400, 3, false, false));
        p.setHealth(p.getMaxHealth());
    }

    /**
     * The Mers de Regolithe: who lives there as generated (day, then dusk), and each new behaviour tried on the spot:
     * the Pelerin's surfacing and blow, the Fusants in its wake, the Kraken's grab and its release, the Meduse's
     * bubble, the Rosace closing and opening, the Fendecume's warning and attack, the wolves' growl and bite, the
     * Sautefaille's flight, the Retourne-galet's pebble, the Picore-lune's flights, the Voilier's sail at dusk.
     */
    // ------------------------------------------------------------------ v2.25.0: the Scarlet Legion (plan "legion")

    private static final String[] LEGION = {"legionnaire_de_ligne", "briseur_ecarlate", "cavalier_de_bronze", "vigie_des_cretes", "titan_de_korvath",
            "molosse_de_garde_de_korvath", "tusker", "graveur_des_sceaux", "aiguilleur_de_sang"};

    private static String legionCensus(ServerLevel moon, Vec3 at, double r) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        int leaders = 0;
        for (dev.behemothmoon.creature.BehemoonCreature c : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(r), dev.behemothmoon.creature.LegionBrain::legion)) {
            n.merge(c.species().id, 1, Integer::sum);
            leaders += c.getPersistentData().getBoolean("LegionPatrol") ? 1 : 0;
        }
        return n + ", patrols " + leaders;
    }

    /**
     * The Scarlet Legion: who appears on the wastes as generated (2 minutes by day around a player), then each unit on a
     * flat arena: its picture, its fight against the tester (who hurts him, with what, the clips played), the shield
     * from the front and from behind, no blow between allies, the Vigie's alarm in sight and out of sight, the lava and
     * the Scarlet Magma.
     */
    private static void legion(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        Vec3 site = SITES[2];
        int[] a = {0, 0, 0};
        server.executeBlocking(() -> {
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            server.setDifficulty(Difficulty.NORMAL, true);
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            int x = (int) site.x, z = (int) site.z;
            // dry ground with no lava within 4 blocks (CI 2.25.0: the heart of the wastes was a lava lake - the tester died)
            search:
            for (int r = 0; r < 120; r += 4) {
                for (int k = 0; k < Math.max(1, r * 2); k++) {
                    double ang = k * Math.PI * 2 / Math.max(1, r * 2);
                    int cx = (int) (site.x + Math.cos(ang) * r), cz = (int) (site.z + Math.sin(ang) * r);
                    moon.getChunk(cx >> 4, cz >> 4);
                    BlockPos g = dev.behemothmoon.world.ScarletLife.ground(moon, cx, cz);
                    if (g == null) {
                        continue;
                    }
                    boolean hot = false;
                    for (BlockPos q : BlockPos.betweenClosed(g.offset(-4, -2, -4), g.offset(4, 1, 4))) {
                        if (moon.getFluidState(q).is(net.minecraft.tags.FluidTags.LAVA) || moon.getBlockState(q).is(dev.behemothmoon.registry.BehemoonBlocks.SCARLET_MAGMA.get())) {
                            hot = true;
                            break;
                        }
                    }
                    if (!hot) {
                        x = cx;
                        z = cz;
                        break search;
                    }
                }
            }
            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            a[0] = x;
            a[1] = y;
            a[2] = z;
            log("legion site " + x + " " + y + " " + z + " biome " + moon.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
        });
        // 1. as generated: two minutes by day, the tester standing on the wastes
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 10.0F;
            aiming = true;
            listening = true;
            HEARD.clear();
            boolean ok = teleport(mc2, new Vec3(a[0] + 0.5, a[1] + 0.2, a[2] + 0.5));
            server.executeBlocking(() -> tank(sp(server)));
            return ok ? 100 : 1;
        });
        for (int k = 1; k <= 4; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    tank(p);
                    log("legion natural +" + (kk * 30) + " s: " + legionCensus(server.getLevel(Behemoon.LEVEL), p.position(), 96)
                            + ", player at " + p.blockPosition().toShortString() + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList());
                });
                return 600;
            });
        }
        STEPS.add(mc2 -> {
            // a picture of a unit found by itself
            Vec3[] at = {null};
            server.executeBlocking(() -> {
                var list = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                        sp(server).getBoundingBox().inflate(96), dev.behemothmoon.creature.LegionBrain::legion);
                if (!list.isEmpty()) {
                    at[0] = list.get(0).position();
                    log("legion natural shot: " + list.get(0).species().id + " at " + list.get(0).blockPosition().toShortString() + " clip " + list.get(0).clip());
                }
            });
            if (at[0] == null) {
                return 1;
            }
            yaw = 0.0F;
            pitch = 20.0F;
            server.executeBlocking(() -> sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE));
            return teleport(mc2, at[0].add(0, 3.5, -7)) ? 40 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "legion_natural"));
        // 2. the arena: a flat floor of scorched rock, 48 x 48, clear above
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                int x = a[0], y = a[1], z = a[2];
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..140]", x, y, z));
                for (int dy = 0; dy <= 14; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 24, y + dy, z - 24, x + 24, y + dy + 1, z + 24));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 24, y - 1, z - 24, x + 24, y - 1, z + 24));
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 24, y - 2, z - 24, x + 24, y - 2, z + 24));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (int i = 0; i < LEGION.length; i++) {
                    var c = put(moon, LEGION[i], x - 20 + i * 5 + 0.5, y, z + 0.5, 0.0F);
                    if (c != null) {
                        c.setNoAi(true);
                    }
                }
            });
            return 60;
        });
        for (int i = 0; i < LEGION.length; i++) {
            int ii = i;
            STEPS.add(mc2 -> {
                float[] size = {1.0F};
                server.executeBlocking(() -> {
                    var list = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                            new net.minecraft.world.phys.AABB(a[0] - 30, a[1] - 2, a[2] - 4, a[0] + 30, a[1] + 8, a[2] + 4), e -> e.species().id.equals(LEGION[ii]));
                    if (!list.isEmpty()) {
                        size[0] = Math.max(list.get(0).getBbWidth(), list.get(0).getBbHeight());
                        log("legion gallery " + LEGION[ii] + ": hp " + Math.round(list.get(0).getHealth()) + ", fire immune " + list.get(0).fireImmune()
                                + ", clip " + list.get(0).clip());
                    } else {
                        log("legion gallery " + LEGION[ii] + ": missing");
                    }
                });
                yaw = 160.0F;
                pitch = 12.0F;
                double d = 2.5 + size[0] * 1.3;
                return teleport(mc2, new Vec3(a[0] - 20 + ii * 5 + 0.5 - d * 0.34, a[1] + size[0] * 0.55 + 0.4, a[2] + 0.5 + d)) ? 30 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, "legion_" + LEGION[ii]));
        }
        // 3. each fighter against the tester (Resistance IV: a real player comes over-equipped)
        String[] fighters = {"legionnaire_de_ligne", "briseur_ecarlate", "cavalier_de_bronze", "titan_de_korvath", "molosse_de_garde_de_korvath",
                "tusker", "graveur_des_sceaux", "aiguilleur_de_sang"};
        int[] far = {5, 5, 15, 6, 7, 10, 9, 11};
        for (int f = 0; f < fighters.length; f++) {
            int ff = f;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                    put(server.getLevel(Behemoon.LEVEL), fighters[ff], a[0] + 0.5, a[1], a[2] + 0.5 - far[ff], 0.0F);
                });
                HEARD.clear();
                CLIPS_SEEN.clear();
                watchClips = true;
                yaw = 180.0F;
                pitch = 8.0F;
                boolean ok = teleport(mc2, new Vec3(a[0] + 0.5, a[1], a[2] + 0.5));
                server.executeBlocking(() -> tank(sp(server)));
                return ok ? 100 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, "legion_fight_" + fighters[ff]));
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> tank(sp(server)));
                // v2.26.0 - the units with several blows fight longer (their whole set shows)
                return java.util.Set.of("titan_de_korvath", "cavalier_de_bronze", "tusker", "legionnaire_de_ligne", "briseur_ecarlate").contains(fighters[ff]) ? 400 : 100;
            });
            if (fighters[f].equals("aiguilleur_de_sang")) {
                // come close to it: it slips away
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        ServerPlayer p = sp(server);
                        var list = p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(40), e -> e.species().id.equals("aiguilleur_de_sang"));
                        if (!list.isEmpty()) {
                            var c = list.get(0);
                            p.teleportTo((ServerLevel) p.level(), c.getX() + 2.0, c.getY(), c.getZ(), p.getYRot(), p.getXRot());
                            BLINK_FROM[0] = c.position();
                        }
                    });
                    return 60;
                });
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        ServerPlayer p = sp(server);
                        var list = p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(40), e -> e.species().id.equals("aiguilleur_de_sang"));
                        if (!list.isEmpty() && BLINK_FROM[0] != null) {
                            log(String.format("legion aiguilleur blink: moved %.1f blocks, now %.1f from the player", list.get(0).position().distanceTo(BLINK_FROM[0]), list.get(0).distanceTo(p)));
                        }
                    });
                    return 1;
                });
            }
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    var list = p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(40), e -> e.species().id.equals(fighters[ff]));
                    String clips = CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith(fighters[ff])).map(e -> e.getValue().toString()).findFirst().orElse("[]");
                    log("legion fight " + fighters[ff] + ": hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()
                            + ", clips " + clips + (list.isEmpty() ? ", gone" : String.format(", at %.1f from the player", list.get(0).distanceTo(p))));
                });
                watchClips = false;
                return 1;
            });
        }
        // 4. the Legionnaire's shield: 8 blows from the front, 8 from behind (held still)
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                var c = put(server.getLevel(Behemoon.LEVEL), "legionnaire_de_ligne", a[0] + 0.5, a[1], a[2] - 1.5, 0.0F);
                c.setNoAi(true);
                c.setYRot(0.0F);
                c.yBodyRot = 0.0F;
                ServerPlayer p = sp(server);
                tank(p);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.teleportTo((ServerLevel) p.level(), a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                SHIELD[0] = 0;
                SHIELD[1] = 0;
            });
            return 20;
        });
        for (int h = 0; h < 16; h++) {
            int hh = h;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    var list = p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(8), e -> e.species().id.equals("legionnaire_de_ligne"));
                    if (list.isEmpty()) {
                        return;
                    }
                    var c = list.get(0);
                    if (hh == 8) {
                        p.teleportTo((ServerLevel) p.level(), c.getX(), c.getY(), c.getZ() - 2.0, 0.0F, 0.0F); // behind it (it faces +Z)
                    }
                    c.setYRot(0.0F);
                    c.yBodyRot = 0.0F;
                    c.setHealth(c.getMaxHealth());
                    c.invulnerableTime = 0;
                    float before = c.getHealth();
                    p.resetAttackStrengthTicker();
                    p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(6.0);
                    c.hurt(p.damageSources().playerAttack(p), 6.0F);
                    if (c.getHealth() >= before) {
                        SHIELD[hh < 8 ? 0 : 1]++;
                    }
                });
                return 25;
            });
        }
        STEPS.add(mc2 -> {
            log("legion shield: blocked " + SHIELD[0] + "/8 from the front, " + SHIELD[1] + "/8 from behind");
            return 1;
        });
        // 5. no blow between allies: a Briseur among 4 Legionnaires against the tester, 15 s
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                put(moon, "briseur_ecarlate", a[0] + 0.5, a[1], a[2] - 2.5, 0.0F);
                for (int i = 0; i < 4; i++) {
                    put(moon, "legionnaire_de_ligne", a[0] + 0.5 + (i % 2 == 0 ? -1.8 : 1.8), a[1], a[2] - 1.5 - i, 0.0F);
                }
                put(moon, "molosse_de_garde_de_korvath", a[0] + 4.5, a[1], a[2] - 4.5, 0.0F);
                ServerPlayer p = sp(server);
                p.teleportTo((ServerLevel) p.level(), a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                tank(p);
            });
            HEARD.clear();
            return 150;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> tank(sp(server)));
            return 150;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                StringBuilder b = new StringBuilder();
                for (var c : p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(30), dev.behemothmoon.creature.LegionBrain::legion)) {
                    b.append(c.species().id).append(String.format(" %.0f/%.0f; ", c.getHealth(), c.getMaxHealth()));
                }
                log("legion allies after 15 s together: " + b + " player hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList());
            });
            return 1;
        });
        // 6. the Vigie: alarm in sight (3 Legionnaires 22 blocks behind it take the tester), then hidden behind a wall
        for (int v = 0; v < 2; v++) {
            int vv = v;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                    command(server, String.format("fill %d %d %d %d %d %d air", a[0] - 4, a[1], a[2] - 7, a[0] + 4, a[1] + 4, a[2] - 7));
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    put(moon, "vigie_des_cretes", a[0] + 0.5, a[1], a[2] - 11.5, 0.0F);
                    for (int i = 0; i < 3; i++) {
                        put(moon, "legionnaire_de_ligne", a[0] - 1.5 + i * 2, a[1], a[2] - 23.5, 180.0F);
                    }
                    ServerPlayer p = sp(server);
                    p.teleportTo((ServerLevel) p.level(), a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                    tank(p);
                    dev.behemothmoon.creature.LegionBrain.ALARMS.clear();
                });
                return vv == 0 ? 80 : 18;
            });
            if (v == 1) {
                STEPS.add(mc2 -> {
                    // a wall between them before the shutter opens
                    server.executeBlocking(() -> command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", a[0] - 4, a[1], a[2] - 7, a[0] + 4, a[1] + 4, a[2] - 7)));
                    return 62;
                });
            }
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    int targeting = 0;
                    for (var c : p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(40), e -> e.species().id.equals("legionnaire_de_ligne"))) {
                        targeting += c.getTarget() == p ? 1 : 0;
                    }
                    String vclip = p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(40), e -> e.species().id.equals("vigie_des_cretes"))
                            .stream().map(e -> e.clip() + String.format(" %.1f", e.clipTime())).findFirst().orElse("none");
                    log("legion vigie " + (vv == 0 ? "in sight" : "hidden by a wall") + ": alarms " + dev.behemothmoon.creature.LegionBrain.ALARMS.values()
                            + ", legionnaires after the player " + targeting + ", vigie clip " + vclip + ", player alive " + p.isAlive() + " " + Math.round(p.getHealth()));
                });
                return 1;
            });
        }
        // 7. lava and Scarlet Magma: two Legionnaires held still, 5 s
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                int x = a[0] + 8, y = a[1], z = a[2] + 8;
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 1, y, z - 1, x + 3, y + 1, z + 3));
                command(server, String.format("fill %d %d %d %d %d %d lava", x, y, z, x + 2, y + 1, z + 2));
                command(server, String.format("setblock %d %d %d behemothmoon:scarlet_magma", x - 8, y - 1, z));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var c1 = put(moon, "legionnaire_de_ligne", x + 1.5, y, z + 1.5, 0.0F);
                var c2 = put(moon, "legionnaire_de_ligne", x - 7.5, y, z + 0.5, 0.0F);
                c1.setNoAi(true);
                c2.setNoAi(true);
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
            yaw = 135.0F;
            pitch = 25.0F;
            return teleport(mc2, new Vec3(a[0] + 12, a[1] + 4, a[2] + 4)) ? 100 : 1;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                StringBuilder b = new StringBuilder();
                for (var c : p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(30), e -> e.species().id.equals("legionnaire_de_ligne"))) {
                    b.append(String.format("%s on %s in lava %s: %.0f/%.0f; ", c.species().id, p.level().getBlockState(c.blockPosition().below()).getBlock(), c.isInLava(),
                            c.getHealth(), c.getMaxHealth()));
                }
                log("legion lava and magma after 5 s: " + b);
            });
            return shot(mc2, "legion_lava");
        });
        STEPS.add(mc2 -> {
            listening = false;
            watchClips = false;
            log("legion sounds: " + HEARD);
            return 1;
        });
        // v2.26.0 - the kept Tusker: a ration calms it (no target, a lead), two more rations and a young is born
        STEPS.add(mc2 -> {
            listening = true;
            HEARD.clear();
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 6.5, 180.0F, 10.0F);
                var t1 = put(moon, "tusker", a[0] - 2.5, a[1], a[2] + 0.5, 0.0F);
                var t2 = put(moon, "tusker", a[0] + 3.5, a[1], a[2] + 0.5, 0.0F);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ScarletFarm.RATION.get(), 8));
                var r1 = dev.behemothmoon.creature.TuskerLife.feed(t1, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                var r2 = dev.behemothmoon.creature.TuskerLife.feed(t2, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                var legionnaire = put(moon, "legionnaire_de_ligne", a[0] + 0.5, a[1], a[2] - 14.5, 0.0F);
                legionnaire.setNoAi(true);
                log("legion tusker fed: " + r1 + " " + r2 + ", calmed " + dev.behemothmoon.creature.TuskerLife.calmed(t1) + " " + dev.behemothmoon.creature.TuskerLife.calmed(t2)
                        + ", leash " + t1.canBeLeashed(p) + ", leash a Legionnaire " + legionnaire.canBeLeashed(p) + ", rations left " + p.getMainHandItem().getCount());
            });
            return 120;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var ts = all(moon, new Vec3(a[0], a[1], a[2]), 40, "tusker");
                log("legion tusker after 6 s by the player: targets " + ts.stream().map(t -> String.valueOf(t.getTarget() == p)).toList() + ", hurt "
                        + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList());
                for (var t : ts) {
                    dev.behemothmoon.creature.TuskerLife.feed(t, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                log("legion tusker love: " + ts.stream().map(t -> String.valueOf(t.loveUntil > moon.getGameTime())).toList());
            });
            HEARD.clear();
            return 400;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var ts = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 40, "tusker");
                log("legion tusker breeding: adults " + ts.stream().filter(t -> !t.baby()).count() + ", young " + ts.stream().filter(t -> t.baby()).count()
                        + ts.stream().filter(t -> t.baby()).map(t -> String.format(" (size %.2f, calmed %s)", t.getBbWidth(), dev.behemothmoon.creature.TuskerLife.calmed(t))).findFirst().orElse(""));
            });
            return 1;
        });
    }

    private static final Vec3[] BLINK_FROM = {null};

    /** The tester for the Legion's fights: armoured (Resistance IV) and 200 health - its blows are meant for the over-equipped. */
    private static void tank(ServerPlayer p) {
        armoured(p);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }
    private static final int[] SHIELD = {0, 0};

    // ------------------------------------------------------------------ v2.25.1: the scarlet region's wildlife (plan "scarlet")

    /**
     * v2.27.0 - a short pass (plan scarlet, only=quick): the Tarantula's webs on a player in the open, the Cavalier
     * after a missed charge, the Drake's nest found by the locate search (its time) and seen from the air.
     */
    private static void scarletQuick(Minecraft mc, MinecraftServer server, int[] a) {
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(a[0] + 0.5, a[1] + 1, a[2] + 0.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                int x = a[0], y = a[1], z = a[2];
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..140]", x, y, z));
                for (int dy = 0; dy <= 14; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 24, y + dy, z - 24, x + 24, y + dy + 1, z + 24));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 24, y - 2, z - 24, x + 24, y - 1, z + 24));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var t = put(moon, "tarantule_des_failles", x + 0.5, y, z - 9.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, x + 0.5, y, z + 0.5, 180.0F, 0.0F);
                log("quick tarantula placed " + (t != null) + ", player " + p.gameMode.getGameModeForPlayer());
                if (t != null) {
                    t.setTarget(p);
                    t.lastSignal = moon.getGameTime();
                    t.signalAt = p.position();
                }
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            yaw = 180.0F;
            pitch = 5.0F;
            return 10;
        });
        for (int i = 0; i < 8; i++) {
            int ii = i;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    var ts = all(moon, new Vec3(a[0], a[1], a[2]), 40, "tarantule_des_failles");
                    for (var t : ts) {
                        log(String.format("quick tarantula +%d s: target %s, d %.1f, clip %s, busy %s, noai %s, signal %d ticks ago, player webbed %s",
                                ii, t.getTarget() == null ? "none" : t.getTarget().getType().toShortString(), t.distanceTo(p), t.clip(), t.busy(), t.isNoAi(),
                                moon.getGameTime() - t.lastSignal, p.hasEffect(dev.behemothmoon.registry.ModEffects.WEBBED.get())));
                        // the player walks on the spot: steps it can feel
                        t.lastSignal = moon.getGameTime();
                        t.signalAt = p.position();
                        if (t.getTarget() == null) {
                            t.setTarget(p);
                        }
                    }
                    if (ts.isEmpty()) {
                        log("quick tarantula +" + ii + " s: none");
                    }
                });
                return 20;
            });
            if (i == 2) {
                STEPS.add(mc2 -> shot(mc2, "scarlet_quick_tarantula"));
            }
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("quick tarantula clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("tarantule")).map(e -> e.getValue().toString()).toList());
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var c = put(moon, "cavalier_de_bronze", a[0] + 0.5, a[1], a[2] - 20.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.removeEffect(dev.behemothmoon.registry.ModEffects.WEBBED.get());
                p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                if (c != null) {
                    c.setTarget(p);
                }
                CAV.clear();
            });
            CLIPS_SEEN.clear();
            HEARD.clear();
            return 20;
        });
        for (int i = 0; i < 15; i++) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    tank(p);
                    var c = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 60, "cavalier_de_bronze");
                    CAV.add(c.isEmpty() ? "-" : String.format("%.0f %s", c.get(0).distanceTo(p), c.get(0).clip()));
                    p.teleportTo(p.serverLevel(), a[0] + 0.5 + (CAV.size() % 2 == 0 ? 4 : -4), a[1], a[2] + 0.5, 180.0F, 0.0F);
                });
                return 40;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("quick cavalier: every 2 s " + CAV + ", clips "
                    + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("cavalier")).map(e -> e.getValue().toString()).findFirst().orElse("[]")
                    + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()));
            return 1;
        });
        BlockPos[] nest = {null};
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                long t0 = System.nanoTime();
                var nests = dev.behemothmoon.worldgen.DrakeNests.near(moon.getSeed(), a[0], a[2], 2, 3, moon.getChunkSource().getGenerator(), moon.getChunkSource().randomState(), moon);
                log(String.format("quick drake nests near: %s (search %.0f ms)", nests, (System.nanoTime() - t0) / 1.0e6));
                if (!nests.isEmpty()) {
                    nest[0] = nests.get(0);
                    sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                }
            });
            yaw = 180.0F;
            pitch = 38.0F;
            return nest[0] == null ? 1 : teleport(mc2, new Vec3(nest[0].getX() + 0.5, nest[0].getY() + 24, nest[0].getZ() + 28.5)) ? 300 : 1;
        });
        STEPS.add(mc2 -> nest[0] == null ? 1 : shot(mc2, "scarlet_quick_nest"));
        STEPS.add(mc2 -> {
            if (nest[0] != null) {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    BlockPos c = nest[0];
                    int logs = 0, chests = 0, remains = 0;
                    for (BlockPos q : BlockPos.betweenClosed(c.offset(-16, -2, -16), c.offset(16, 6, 16))) {
                        var st = moon.getBlockState(q);
                        logs += st.is(dev.behemothmoon.registry.BehemoonBlocks.CHARRED_LOG.get()) ? 1 : 0;
                        chests += st.is(net.minecraft.world.level.block.Blocks.CHEST) ? 1 : 0;
                        remains += st.getBlock() instanceof dev.behemothmoon.block.RemainsBlock ? 1 : 0;
                    }
                    log("quick drake nest at " + c.toShortString() + ": charred logs " + logs + ", chests " + chests + ", remains " + remains
                            + ", drakes " + all(moon, Vec3.atCenterOf(c), 128, "drake_de_vesh").size());
                });
            }
            listening = false;
            watchClips = false;
            return 1;
        });
    }

    /** v2.28.0 - the checks of Alexandre's 14/12 feedback (plan scarlet, only=q228). */
    private static void scarlet228(Minecraft mc, MinecraftServer server, int[] a, BlockPos[] cave, BlockPos[] sea) {
        int x = a[0], y = a[1], z = a[2];
        BlockPos[] fum = {null};
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> {
            yaw = 180.0F;
            pitch = 15.0F;
            return teleport(mc2, new Vec3(x + 0.5, y + 1, z + 4.5)) ? 100 : 1;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                for (int dy = 0; dy <= 16; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 12, y + dy, z - 44, x + 12, y + dy + 1, z + 20));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 12, y - 2, z - 44, x + 12, y - 1, z + 20));
                // the showcase: ember rock by scarlet magma, a skeleton, the trough and the pan full, the fumoir
                command(server, String.format("setblock %d %d %d behemothmoon:roche_de_braise", x - 5, y, z - 3));
                command(server, String.format("setblock %d %d %d behemothmoon:scarlet_magma", x - 4, y, z - 3));
                command(server, String.format("setblock %d %d %d behemothmoon:squelette_humain[facing=south]", x - 2, y, z - 4));
                command(server, String.format("setblock %d %d %d behemothmoon:bac_a_scories[age=3,charge=true]", x + 1, y, z - 3));
                command(server, String.format("setblock %d %d %d behemothmoon:saline_de_basalte[age=3,remplie=true]", x + 3, y, z - 3));
                fum[0] = new BlockPos(x + 5, y, z - 3);
                command(server, String.format("setblock %d %d %d behemothmoon:fumoir_de_campagne[facing=south]", x + 5, y, z - 3));
                if (moon.getBlockEntity(fum[0]) instanceof dev.behemothmoon.farm.Fumoir.FumoirEntity be) {
                    net.minecraft.world.item.Item[] raw = {dev.behemothmoon.registry.ScarletFarm.TUSKER_CRU.get(), net.minecraft.world.item.Items.BEEF,
                            net.minecraft.world.item.Items.PORKCHOP, net.minecraft.world.item.Items.COD, net.minecraft.world.item.Items.SALMON};
                    for (int i = 0; i < 5; i++) {
                        be.setItem(i, new net.minecraft.world.item.ItemStack(raw[i], 4));
                    }
                    be.setItem(dev.behemothmoon.farm.Fumoir.FUEL, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 2));
                    be.setItem(dev.behemothmoon.farm.Fumoir.SALT, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ScarletFarm.SEL.get(), 3));
                    be.toggleDoor();
                }
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ScarletFarm.BAC_ITEM.get()));
                p.teleportTo(moon, x + 0.5, y, z + 3.5, 180.0F, 18.0F);
                int remains = dev.behemothmoon.world.ScarletLife.remains(moon, new BlockPos(x, y, z), 96, 1).size();
                log("q228 remains blocks within 96 of the site: " + remains);
            });
            yaw = 180.0F;
            pitch = 18.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228_showcase"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.teleportTo(server.getLevel(Behemoon.LEVEL), x + 5.5, y + 0.2, z - 0.6, 180.0F, 22.0F);
            });
            yaw = 180.0F;
            pitch = 22.0F;
            return 240;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228_fumoir"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                if (moon.getBlockEntity(fum[0]) instanceof dev.behemothmoon.farm.Fumoir.FumoirEntity be) {
                    StringBuilder b = new StringBuilder();
                    for (int i = 0; i < 12; i++) {
                        var st = be.getItem(i);
                        b.append(i).append('=').append(st.isEmpty() ? "-" : st.getCount() + " " + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()).getPath()
                                + (dev.behemothmoon.farm.Fumoir.isSalted(st) ? " (salted)" : "")).append("; ");
                    }
                    log("q228 fumoir after 12 s: " + b + "lit " + moon.getBlockState(fum[0]).getValue(dev.behemothmoon.farm.Fumoir.FumoirBlock.LIT));
                    sp(server).openMenu(be);
                }
            });
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228_fumoir_gui"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.closeContainer();
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                // the Drake at night on its place: it lies down and sleeps
                var d = put(moon, "drake_de_vesh", x + 0.5, y, z - 26.5, 0.0F);
                d.home = d.blockPosition();
                moon.setDayTime(BASE_DAY + 14000);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
                p.teleportTo(moon, x + 14.5, y + 5, z - 12.5, 135.0F, 14.0F);
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            yaw = 135.0F;
            pitch = 14.0F;
            return 240;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228_drake_sleep"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = all(moon, new Vec3(x, y, z - 26), 40, "drake_de_vesh");
                log("q228 drake at night: " + d.stream().map(e -> e.clip() + " asleep " + e.asleep + " target " + (e.getTarget() != null)).toList());
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                tank(p);
                p.teleportTo(moon, x + 0.5, y, z - 18.5, 180.0F, 0.0F);
            });
            return 50;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = all(moon, new Vec3(x, y, z - 26), 40, "drake_de_vesh");
                log("q228 drake, a player walking up to 8 blocks: " + d.stream().map(e -> e.clip() + " asleep " + e.asleep + " target " + (e.getTarget() != null)).toList()
                        + ", clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("drake")).map(e -> e.getValue().toString()).findFirst().orElse("[]"));
                moon.setDayTime(BASE_DAY + 2000);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, x + 0.5, y, z + 14.5, 180.0F, 0.0F); // 40 blocks off: it takes off after him
                DRAKE_Y.clear();
            });
            return 1;
        });
        for (int i = 0; i < 24; i++) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var d = all(server.getLevel(Behemoon.LEVEL), new Vec3(x, y, z - 10), 80, "drake_de_vesh");
                    tank(sp(server));
                    DRAKE_Y.add(d.isEmpty() ? "-" : String.format("%.1f/%.2f", d.get(0).getY() - y, d.get(0).getDeltaMovement().length() * 20));
                });
                return 5;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q228 drake take-off, height/speed (b/s) every 0.25 s: " + DRAKE_Y);
                var d = all(server.getLevel(Behemoon.LEVEL), new Vec3(x, y, z - 10), 80, "drake_de_vesh");
                if (!d.isEmpty()) {
                    var e = d.get(0);
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.teleportTo(server.getLevel(Behemoon.LEVEL), e.getX() + 22, y + 3, e.getZ(), 90.0F, -8.0F);
                }
            });
            yaw = 90.0F;
            pitch = -8.0F;
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228_drake_flight"));
        // the Tarantula over a wall 6 high
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..120]", x, y, z));
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 4, y, z - 6, x + 4, y + 5, z - 6));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                put(moon, "tarantule_des_failles", x + 0.5, y, z - 10.5, 0.0F);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                tank(p);
                p.teleportTo(moon, x + 0.5, y, z + 0.5, 180.0F, 10.0F);
                CAV.clear();
            });
            yaw = 180.0F;
            pitch = -5.0F;
            return 5;
        });
        for (int i = 0; i < 10; i++) {
            int ii = i;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    tank(p);
                    for (var t : all(moon, new Vec3(x, y, z), 40, "tarantule_des_failles")) {
                        t.setTarget(p);
                        t.lastSignal = moon.getGameTime();
                        t.signalAt = p.position();
                        CAV.add(String.format("z%.1f y+%.1f %s", t.getZ() - (z - 6), t.getY() - y, t.climbing() ? "climbing" : ""));
                    }
                });
                return 16;
            });
            if (i == 3) {
                STEPS.add(mc2 -> shot(mc2, "scarlet_q228_tarantula_wall"));
            }
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q228 tarantula and the wall (z from the wall, height): " + CAV);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..120]", x, y, z));
                command(server, String.format("fill %d %d %d %d %d %d air", x - 4, y, z - 6, x + 4, y + 5, z - 6));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                put(moon, "fauchecendre", x + 0.5, y, z - 40.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, x + 0.5, y, z + 18.5, 180.0F, 0.0F);
                DRAKE_Y.clear();
            });
            return 20;
        });
        Vec3[] last = {null};
        for (int i = 0; i < 16; i++) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var f = all(server.getLevel(Behemoon.LEVEL), new Vec3(x, y, z), 80, "fauchecendre");
                    ServerPlayer p = sp(server);
                    tank(p);
                    p.teleportTo(p.serverLevel(), x + 0.5, y, z + 18.5, 180.0F, 0.0F);
                    if (!f.isEmpty()) {
                        if (f.get(0).getTarget() == null) {
                            f.get(0).setTarget(p);
                        }
                        Vec3 now = f.get(0).position();
                        DRAKE_Y.add(last[0] == null ? "-" : String.format("%.1f", now.subtract(last[0]).horizontalDistance() * 4.0) + " " + f.get(0).clip());
                        last[0] = now;
                    }
                });
                return 5;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q228 fauchecendre speed (b/s) every 0.25 s: " + DRAKE_Y));
            return 1;
        });
        // the caves under the site
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..120]", x, y, z));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                int air = 0, all = 0;
                for (int cx = x - 64; cx <= x + 64; cx += 4) {
                    for (int cz = z - 64; cz <= z + 64; cz += 4) {
                        moon.getChunk(cx >> 4, cz >> 4);
                        int top = moon.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz) - 12;
                        for (int cy = -56; cy < Math.min(top, 60); cy += 4) {
                            all++;
                            if (moon.getBlockState(new BlockPos(cx, cy, cz)).isAir()) {
                                air++;
                            }
                        }
                    }
                }
                log(String.format("q228 caves: %.1f %% of the underground is open air (%d samples)", 100.0 * air / Math.max(1, all), all));
                sp(server).setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            });
            yaw = 30.0F;
            pitch = 10.0F;
            return cave[0] == null ? 1 : teleport(mc2, Vec3.atCenterOf(cave[0]).add(0, 3, 0)) ? 100 : 1;
        });
        STEPS.add(mc2 -> cave[0] == null ? 1 : shot(mc2, "scarlet_q228_cave_a"));
        STEPS.add(mc2 -> {
            yaw = 210.0F;
            pitch = 5.0F;
            return cave[0] == null ? 1 : teleport(mc2, Vec3.atCenterOf(cave[0]).add(0, 3, 0)) ? 40 : 1;
        });
        STEPS.add(mc2 -> cave[0] == null ? 1 : shot(mc2, "scarlet_q228_cave_b"));
        // the Mosasaure in deep water: it cruises, clear of the floor; its eyes
        STEPS.add(mc2 -> {
            if (sea[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos s0 = sea[0].below(6);
                var mo = put(moon, "mosasaure_des_gouffres", s0.getX() + 0.5, s0.getY(), s0.getZ() + 0.5, 0.0F);
                PRIO[0] = mo.position();
                DRAKE_Y.clear();
            });
            yaw = 0.0F;
            pitch = 0.0F;
            return teleport(mc2, Vec3.atCenterOf(sea[0].below(6)).add(0, 0, -12)) ? 20 : 1;
        });
        for (int i = 0; i < 12; i++) {
            STEPS.add(mc2 -> {
                if (sea[0] == null) {
                    return 1;
                }
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var mo = all(moon, Vec3.atCenterOf(sea[0]), 80, "mosasaure_des_gouffres");
                    if (!mo.isEmpty()) {
                        BlockPos b = mo.get(0).blockPosition();
                        int clear = 0;
                        while (clear < 12 && moon.getFluidState(b.below(clear + 1)).is(net.minecraft.tags.FluidTags.WATER)) {
                            clear++;
                        }
                        DRAKE_Y.add(String.format("%.0f/%d", mo.get(0).position().distanceTo(PRIO[0]), clear));
                    }
                });
                return 50;
            });
        }
        STEPS.add(mc2 -> {
            if (sea[0] != null) {
                server.executeBlocking(() -> log("q228 mosasaure, distance from its start / water under it, every 2.5 s: " + DRAKE_Y));
            }
            return 1;
        });
        STEPS.add(mc2 -> {
            if (sea[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var mo = all(moon, Vec3.atCenterOf(sea[0]), 80, "mosasaure_des_gouffres");
                if (!mo.isEmpty()) {
                    var e = mo.get(0);
                    e.setNoAi(true);
                    Vec3 eye = e.position().add(LegionBrain_forward(e.getYRot()).scale(9)).add(0, 1.5, 0);
                    sp(server).teleportTo(moon, eye.x, eye.y, eye.z, e.getYRot() + 180.0F, 5.0F);
                }
                moon.setDayTime(BASE_DAY + 18000);
            });
            return 40;
        });
        STEPS.add(mc2 -> sea[0] == null ? 1 : shot(mc2, "scarlet_q228_mosasaure"));
        STEPS.add(mc2 -> {
            listening = false;
            watchClips = false;
            return 1;
        });
    }

    /** v2.28.0 - the Drake's looks: asleep from above, in the air with its shadow; the fumoir closed and open. */
    // ---------------------------------------------------------------- v2.29.0: the regional fires, anvils and the press
    private static net.minecraft.world.InteractionResult useOn(ServerPlayer p, BlockPos pos, net.minecraft.world.item.ItemStack held) {
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        return p.level().getBlockState(pos).use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }

    private static net.minecraft.world.item.ItemStack bm(String id, int n) {
        return new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", id)), n);
    }

    /** v2.30.0 - one action at a regional anvil's screen, by the server's own path (the mode guessed from the items). */
    private static void anvilTry(ServerPlayer p, BlockPos pos, net.minecraft.world.item.ItemStack left, net.minecraft.world.item.ItemStack right, String name, String label) {
        p.closeContainer();
        p.teleportTo((ServerLevel) p.level(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5, 180.0F, 20.0F);
        useOn(p, pos, net.minecraft.world.item.ItemStack.EMPTY);
        if (!(p.containerMenu instanceof dev.behemothmoon.camp.AtelierMenu m)) {
            log("q230 " + label + ": no menu (" + p.containerMenu + ")");
            return;
        }
        m.getSlot(0).set(left.copy());
        m.getSlot(1).set(right.copy());
        var modes = dev.behemothmoon.camp.AnvilWork.modes(m.kind);
        dev.behemothmoon.camp.AnvilWork.Mode want = name != null ? dev.behemothmoon.camp.AnvilWork.Mode.RENAME
                : right.getItem() instanceof dev.behemothmoon.camp.Tempering.Plate ? dev.behemothmoon.camp.AnvilWork.Mode.TEMPER
                : right.is(bm("lunar_silver_ingot", 1).getItem()) && m.kind.reset && left.getBaseRepairCost() > 0 && !left.isDamaged() ? dev.behemothmoon.camp.AnvilWork.Mode.RESTORE
                : m.kind == dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE ? dev.behemothmoon.camp.AnvilWork.Mode.FORGE
                : m.kind == dev.behemothmoon.camp.RegionAnvil.Kind.SELENITE && left.isDamaged() && left.getItem().isValidRepairItem(left, right) ? dev.behemothmoon.camp.AnvilWork.Mode.REPAIR
                : dev.behemothmoon.camp.AnvilWork.Mode.FUSION;
        int tab = java.util.Arrays.asList(modes).indexOf(want);
        if (tab < 0) {
            log("q230 " + label + ": " + m.kind + " has no " + want + " tab");
            tab = 0;
        }
        m.clickMenuButton(p, tab);
        var r = dev.behemothmoon.camp.AnvilWork.compute(p, m.kind, want, m.getSlot(0).getItem(), m.getSlot(1).getItem(), name);
        int lv = p.experienceLevel;
        int rightBefore = right.getCount();
        log("q230 " + label + ": " + m.kind + " " + want + " raw " + r.raw() + " cost " + r.cost() + " units " + r.material() + " ok " + r.ok()
                + (r.error() != null ? " error '" + r.error().getString() + "'" : "") + " result " + r.out() + " " + (r.out().hasTag() ? r.out().getTag() : "{}"));
        dev.behemothmoon.camp.AnvilWork.act(p, m.containerId, m.getStateId(), tab, name == null ? "" : name, true);
        var out = m.getSlot(0).getItem().copy();
        log("q230 " + label + " done: levels " + lv + " -> " + p.experienceLevel + ", second " + m.getSlot(1).getItem().getCount() + "/" + rightBefore
                + ", piece now " + out + " " + (out.hasTag() ? out.getTag() : "{}"));
        m.clicked(0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
        p.closeContainer();
    }

    private static net.minecraft.world.item.ItemStack found(ServerPlayer p, net.minecraft.world.item.Item i) {
        for (var s : p.getInventory().items) {
            if (s.is(i)) {
                return s;
            }
        }
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    private static void scarlet229(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        BlockPos val = new BlockPos(x - 4, y, z), cro = new BlockPos(x, y, z), leg = new BlockPos(x + 4, y, z);
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 6.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                for (int dy = 0; dy <= 12; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 16, y + dy, z - 12, x + 16, y + dy + 1, z + 24));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 16, y - 3, z - 12, x + 16, y - 1, z + 24));
                command(server, String.format("setblock %d %d %d behemothmoon:feu_val[facing=south]", val.getX(), y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:feu_croissants[facing=south]", cro.getX(), y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:feu_legion[facing=south]", leg.getX(), y, z));
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.removeAllEffects();
                p.teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y, z + 3.5, 180.0F, 30.0F);
                log("q229 charge legion " + useOn(p, leg, bm("sanguinite_ingot", 1)) + ", val " + useOn(p, val, bm("pollen_jade", 1)) + ", croissants " + useOn(p, cro, bm("lunar_silver_ingot", 1)));
                var beef = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF, 9);
                for (int i = 0; i < 9; i++) {
                    useOn(p, leg, beef);
                }
                log("q229 legion after 9 beef: hand left " + beef.getCount());
                var chicken = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHICKEN, 6);
                for (int i = 0; i < 6; i++) {
                    useOn(p, val, chicken);
                }
                var cod = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COD, 6);
                for (int i = 0; i < 6; i++) {
                    useOn(p, cro, cod);
                }
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            yaw = 180.0F;
            pitch = 30.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229_feux_cuisson"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (BlockPos f : new BlockPos[]{val, cro, leg}) {
                    if (moon.getBlockEntity(f) instanceof dev.behemothmoon.camp.RegionFire.FireEntity be) {
                        int done = 0, on = 0;
                        for (int i = 0; i < 8; i++) {
                            on += be.items.get(i).isEmpty() ? 0 : 1;
                            done += be.done[i] ? 1 : 0;
                        }
                        log("q229 fire " + be.region() + " at 3 s: on " + on + " done " + done + " charge " + be.charge);
                    }
                }
            });
            return 300;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                for (BlockPos f : new BlockPos[]{val, cro, leg}) {
                    if (moon.getBlockEntity(f) instanceof dev.behemothmoon.camp.RegionFire.FireEntity be) {
                        int done = 0;
                        for (int i = 0; i < 8; i++) {
                            done += be.done[i] ? 1 : 0;
                        }
                        log("q229 fire " + be.region() + " at 18 s: done " + done + " charge " + be.charge + " lit " + moon.getBlockState(f).getValue(dev.behemothmoon.camp.RegionFire.FireBlock.LIT));
                    }
                }
                log("q229 aura near the Legion fire (4 blocks): " + p.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId() + " " + e.getDuration() + (e.isAmbient() ? " ambient" : "")).toList());
                p.getInventory().clearContent();
                p.getInventory().selected = 8;
                for (int i = 0; i < 9; i++) {
                    useOn(p, leg, net.minecraft.world.item.ItemStack.EMPTY);
                }
                var meat = found(p, net.minecraft.world.item.Items.COOKED_BEEF);
                log("q229 taken from the Legion fire: " + meat + " " + (meat.hasTag() ? meat.getTag() : "{}") + ", inventory " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList());
                p.getFoodData().setFoodLevel(6);
                p.removeAllEffects();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, meat.copyWithCount(1));
                p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
            });
            return 50;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                log("q229 after eating a Legion portion: food " + p.getFoodData().getFoodLevel() + ", effects "
                        + p.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId() + " " + e.getDuration()).toList());
                log("q229 douse with water: " + useOn(p, leg, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET)) + " lit "
                        + moon.getBlockState(leg).getValue(dev.behemothmoon.camp.RegionFire.FireBlock.LIT) + ", hand " + p.getMainHandItem());
                log("q229 light again: " + useOn(p, leg, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FLINT_AND_STEEL)) + " lit "
                        + moon.getBlockState(leg).getValue(dev.behemothmoon.camp.RegionFire.FireBlock.LIT));
                p.teleportTo(moon, cro.getX() + 0.5, y, z + 3.5, 180.0F, 30.0F);
                p.removeAllEffects();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            return 45;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                log("q229 aura near the Crescents' fire: " + p.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId() + " " + e.getDuration()).toList());
                p.teleportTo(moon, val.getX() + 0.5, y, z + 3.5, 180.0F, 30.0F);
                p.removeAllEffects();
            });
            return 260;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                log("q229 aura near the Vale fire after 13 s calm: " + p.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId() + " " + e.getDuration()).toList());
                // the anvils
                String[] kinds = {"enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"};
                for (int i = 0; i < 4; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=west,usure=%d]", x - 6 + i * 4, y, z + 8, kinds[i], i == 0 ? 1 : i == 1 ? 2 : 0));
                }
                p.teleportTo(moon, x + 0.5, y, z + 12.5, 180.0F, 25.0F);
                p.giveExperienceLevels(500);
                BlockPos sel = new BlockPos(x - 6, y, z + 8), arg = new BlockPos(x - 2, y, z + 8), san = new BlockPos(x + 2, y, z + 8), hel = new BlockPos(x + 6, y, z + 8);
                var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                sword.setRepairCost(15);
                anvilTry(p, arg, sword.copy(), bm("lunar_silver_ingot", 3), null, "silver reset");
                anvilTry(p, sel, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD), net.minecraft.world.item.ItemStack.EMPTY, "Lame du Val", "selenite rename");
                var worn = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                worn.setDamageValue(200);
                anvilTry(p, sel, worn, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 8), null, "selenite repair (vanilla: 4 ingots)");
                var dia = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                anvilTry(p, san, dia, bm("plaque_trempe_2", 1), null, "sanguinite plate II on a fresh sword (refused)");
                p.getInventory().clearContent();
                anvilTry(p, san, dia, bm("plaque_trempe_1", 1), null, "sanguinite plate I");
                var t = found(p, net.minecraft.world.item.Items.DIAMOND_SWORD).copy();
                p.getInventory().clearContent();
                anvilTry(p, san, t, bm("plaque_trempe_2", 1), null, "sanguinite plate II");
                t = found(p, net.minecraft.world.item.Items.DIAMOND_SWORD).copy();
                p.getInventory().clearContent();
                anvilTry(p, san, t, bm("plaque_trempe_3", 1), null, "sanguinite plate III");
                t = found(p, net.minecraft.world.item.Items.DIAMOND_SWORD).copy();
                double dmg = t.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                        .stream().mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum();
                log("q229 rank III sword attack damage modifiers sum " + dmg + " (plain diamond sword: 6.0)");
                p.getInventory().clearContent();
                anvilTry(p, san, t.copy(), bm("plaque_trempe_4", 1), null, "sanguinite plate IV (refused)");
                p.getInventory().clearContent();
                anvilTry(p, hel, t.copy(), bm("plaque_trempe_4", 1), null, "heliorite plate IV");
                var book = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
                net.minecraft.world.item.EnchantedBookItem.addEnchantment(book, new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 5));
                net.minecraft.world.item.EnchantedBookItem.addEnchantment(book, new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.MOB_LOOTING, 3));
                var costly = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                costly.setRepairCost(63);
                anvilTry(p, sel, costly.copy(), book.copy(), null, "selenite too expensive");
                anvilTry(p, hel, costly.copy(), book.copy(), null, "heliorite no cap");
                // the durability given back: a rank III sword (x2) in hand takes 100
                p.getInventory().clearContent();
                var held = t.copy();
                held.setDamageValue(0);
                held.getOrCreateTag().getCompound(dev.behemothmoon.camp.Tempering.KEY).putInt("dmg", 0);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
                p.getMainHandItem().hurtAndBreak(100, p, q -> { });
            });
            yaw = 180.0F;
            pitch = 25.0F;
            return 5;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log("q229 rank III sword after 100 damage: damage " + p.getMainHandItem().getDamageValue() + " (expected about 50)");
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                log("q229 anvil states: " + moon.getBlockState(new BlockPos(x - 6, y, z + 8)) + " / " + moon.getBlockState(new BlockPos(x + 6, y, z + 8)));
                // the press: one above lava, one without heat
                command(server, String.format("setblock %d %d %d minecraft:lava", x - 2, y - 1, z + 14));
                command(server, String.format("setblock %d %d %d behemothmoon:presse_trempe[facing=south]", x - 2, y, z + 14));
                command(server, String.format("setblock %d %d %d behemothmoon:presse_trempe[facing=south]", x + 2, y, z + 14));
                for (BlockPos pp : new BlockPos[]{new BlockPos(x - 2, y, z + 14), new BlockPos(x + 2, y, z + 14)}) {
                    if (moon.getBlockEntity(pp) instanceof dev.behemothmoon.camp.TemperPress.PressEntity be) {
                        be.box.setItem(0, bm("sanguinite_ingot", 4));
                        be.box.setItem(1, bm("fragment_de_basalte", 1));
                    }
                }
                p.teleportTo(moon, x + 0.5, y + 1, z + 19.5, 180.0F, 25.0F);
            });
            return 190;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229_presse_vis"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (BlockPos pp : new BlockPos[]{new BlockPos(x - 2, y, z + 14), new BlockPos(x + 2, y, z + 14)}) {
                    if (moon.getBlockEntity(pp) instanceof dev.behemothmoon.camp.TemperPress.PressEntity be) {
                        log("q229 press at " + pp + ": hot " + be.hot + " time " + be.time + " out " + be.box.getItem(3) + " in " + be.box.getItem(0) + " + " + be.box.getItem(1));
                    }
                }
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (BlockPos pp : new BlockPos[]{new BlockPos(x - 2, y, z + 14), new BlockPos(x + 2, y, z + 14)}) {
                    if (moon.getBlockEntity(pp) instanceof dev.behemothmoon.camp.TemperPress.PressEntity be) {
                        log("q229 press after 11 s at " + pp + ": hot " + be.hot + " time " + be.time + " out " + be.box.getItem(3) + " in " + be.box.getItem(0) + " + " + be.box.getItem(1));
                    }
                }
                sp(server).teleportTo(moon, x + 0.5, y + 3, z + 21.5, 180.0F, 18.0F);
            });
            yaw = 180.0F;
            pitch = 18.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229_ateliers"));
        // lot 2: trough, lighthouse, seismograph, drying rack, loom
        BlockPos tr = new BlockPos(x - 8, y, z - 6), ph = new BlockPos(x - 4, y, z - 6), si = new BlockPos(x, y, z - 6), se = new BlockPos(x + 4, y, z - 6), lo = new BlockPos(x + 8, y, z - 6);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                command(server, String.format("setblock %d %d %d behemothmoon:abreuvoir[facing=south]", tr.getX(), y, tr.getZ()));
                command(server, String.format("setblock %d %d %d behemothmoon:phare[facing=south]", ph.getX(), y, ph.getZ()));
                command(server, String.format("setblock %d %d %d behemothmoon:sismographe[facing=south]", si.getX(), y, si.getZ()));
                command(server, String.format("setblock %d %d %d behemothmoon:sechoir[facing=south]", se.getX(), y, se.getZ()));
                command(server, String.format("setblock %d %d %d behemothmoon:metier_jade[facing=south]", lo.getX(), y, lo.getZ()));
                p.teleportTo(moon, x + 0.5, y, z - 2.5, 180.0F, 20.0F);
                log("q229 trough filled: " + useOn(p, tr, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET)) + ", hand " + p.getMainHandItem()
                        + ", state " + moon.getBlockState(tr));
                var v = put(moon, "valcorne", tr.getX() - 6.5, y, tr.getZ() + 0.5, 90.0F);
                v.setVariant(0);
                v.applySpeciesAttributes();
                v.domestic = true;
                var wild = put(moon, "valcorne", tr.getX() - 6.5, y, tr.getZ() + 4.5, 90.0F);
                wild.setVariant(1);
                wild.applySpeciesAttributes();
                log("q229 lighthouse glass: " + useOn(p, ph, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CYAN_STAINED_GLASS)));
                var g = put(moon, "lava_golem", si.getX() + 20.5, y, si.getZ() + 0.5, 90.0F);
                g.setNoAi(true);
                log("q229 rack: raw fish " + useOn(p, se, bm("hareng_de_braise_cru", 1)) + ", loom: cloth " + useOn(p, lo, bm("etoffe_vert_mousse", 1))
                        + " fur " + useOn(p, lo, bm("fourrure_de_lynx", 1)));
                var chest = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);
                useOn(p, lo, chest);
                var lined = p.getMainHandItem().copy();
                log("q229 loom lined: " + lined + " " + (lined.hasTag() ? lined.getTag() : "{}"));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, lined);
                log("q229 hearing with one lined piece: " + dev.behemothmoon.camp.Loom.hearing(p) + " (expected 0.85)");
                int n = 0;
                for (int i = 0; i < 1000; i++) {
                    n += dev.behemothmoon.camp.Lighthouse.suppressed(moon, ph.getX() + 10, y, ph.getZ() + 10) ? 1 : 0;
                }
                log("q229 lighthouse before its first second: suppressed " + n + "/1000");
            });
            return 140;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                long now = moon.getGameTime();
                int n = 0;
                for (int i = 0; i < 1000; i++) {
                    n += dev.behemothmoon.camp.Lighthouse.suppressed(moon, ph.getX() + 10, y, ph.getZ() + 10) ? 1 : 0;
                }
                int far = 0;
                for (int i = 0; i < 1000; i++) {
                    far += dev.behemothmoon.camp.Lighthouse.suppressed(moon, ph.getX() + 80, y, ph.getZ()) ? 1 : 0;
                }
                log("q229 lighthouse: " + moon.getBlockState(ph) + ", suppressed within " + n + "/1000, at 80 blocks " + far + "/1000");
                for (var v : all(moon, Vec3.atCenterOf(tr), 20, "valcorne")) {
                    log("q229 valcorne domestic " + v.domestic + " drinking for " + (v.drinkUntil - now) + " ticks, at " + String.format("%.1f", Math.sqrt(v.distanceToSqr(Vec3.atCenterOf(tr)))));
                    if (v.domestic) {
                        v.mueNext = now;
                    }
                }
                if (moon.getBlockEntity(tr) instanceof dev.behemothmoon.camp.Trough.TroughEntity t) {
                    log("q229 trough quarters " + t.quarters + " " + moon.getBlockState(tr));
                }
                log("q229 seismograph (golem 20 blocks, awake): " + moon.getBlockState(si) + " signal " + moon.getSignal(si.north(), net.minecraft.core.Direction.NORTH));
                for (var g : all(moon, Vec3.atCenterOf(si), 30, "lava_golem")) {
                    g.drillUntil = now + 200;
                }
                if (moon.getBlockEntity(se) instanceof dev.behemothmoon.camp.Sechoir.RackEntity r) {
                    r.time[0] = dev.behemothmoon.camp.Sechoir.CYCLE - 1;
                }
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                log("q229 seismograph (golem drilling): " + moon.getBlockState(si));
                if (moon.getBlockEntity(tr) instanceof dev.behemothmoon.camp.Trough.TroughEntity t) {
                    log("q229 trough strands after the moult " + t.strands);
                }
                if (moon.getBlockEntity(se) instanceof dev.behemothmoon.camp.Sechoir.RackEntity r) {
                    log("q229 rack hook 0 after 60 s: " + r.hooks.get(0) + " " + (r.hooks.get(0).hasTag() ? r.hooks.get(0).getTag() : "{}"));
                    useOn(p, se, bm("lamelle_varech_du_croissant", 1));
                    r.time[0] = dev.behemothmoon.camp.Sechoir.CYCLE - 1;
                }
                p.teleportTo(moon, x + 0.5, y + 2.5, z - 0.5, 180.0F, 22.0F);
            });
            yaw = 180.0F;
            pitch = 22.0F;
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.getInventory().clearContent();
                p.getInventory().selected = 8;
                useOn(p, se, net.minecraft.world.item.ItemStack.EMPTY);
                var b = found(p, dev.behemothmoon.registry.CampFarm.APPAT_SECHE.get());
                log("q229 rack bait: " + b + " " + (b.hasTag() ? b.getTag() : "{}"));
                useOn(p, se, bm("hareng_de_braise_cru", 1));
                useOn(p, se, bm("poisson_jade_cru", 1));
            });
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229_camp"));
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 15000));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 4.5, y + 6, z + 10.5, 180.0F, -25.0F));
            yaw = 180.0F;
            pitch = -25.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229_phare_nuit"));
    }

    /** v2.30.0 - the V3 workshops side by side, the fumoir, the four anvil screens, the anvils' rules, the new Drake de Vesh. */
    private static void scarlet230(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        String[] row = {"feu_val", "feu_croissants", "feu_legion", "enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite",
                "abreuvoir", "phare", "sismographe", "metier_jade", "sechoir", "presse_trempe", "fumoir_de_campagne"};
        java.util.function.IntFunction<BlockPos> at = i -> new BlockPos(x - 13 + i * 2, y, z);
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 8.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                for (int dy = 0; dy <= 16; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 24, y + dy, z - 30, x + 24, y + dy + 1, z + 26));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 24, y - 3, z - 30, x + 24, y - 1, z + 26));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.giveExperienceLevels(500);
                for (int i = 0; i < row.length; i++) {
                    String b = row[i];
                    String st = b.startsWith("feu") || b.startsWith("fumoir") ? "[facing=south,lit=true]" : b.equals("enclume_argent_lunaire") ? "[facing=west,usure=2]"
                            : b.startsWith("enclume") ? "[facing=west]" : "[facing=south]";
                    if (b.equals("presse_trempe")) {
                        command(server, String.format("setblock %d %d %d minecraft:lava", at.apply(i).getX(), y - 1, z));
                    }
                    command(server, String.format("setblock %d %d %d behemothmoon:%s%s", at.apply(i).getX(), y, z, b, st));
                }
                p.teleportTo(moon, x + 0.5, y, z + 3.5, 180.0F, 20.0F);
                for (int i = 0; i < 3; i++) {
                    var food = new net.minecraft.world.item.ItemStack(i == 0 ? net.minecraft.world.item.Items.CHICKEN : i == 1 ? net.minecraft.world.item.Items.COD : net.minecraft.world.item.Items.BEEF, 8);
                    for (int k = 0; k < 8; k++) {
                        useOn(p, at.apply(i), food);
                    }
                }
                BlockPos tr = at.apply(7), ph = at.apply(8), si = at.apply(9), lo = at.apply(10), se = at.apply(11), pr = at.apply(12), fu = at.apply(13);
                for (int k = 0; k < 3; k++) {
                    useOn(p, tr, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
                }
                useOn(p, ph, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CYAN_STAINED_GLASS));
                useOn(p, lo, bm("etoffe_vert_mousse", 1));
                useOn(p, lo, bm("fourrure_de_lynx", 1));
                for (String fish : new String[]{"hareng_de_braise_cru", "poisson_jade_cru", "gobie_des_greves_cru"}) {
                    useOn(p, se, bm(fish, 1));
                }
                if (moon.getBlockEntity(pr) instanceof dev.behemothmoon.camp.TemperPress.PressEntity be) {
                    be.box.setItem(0, bm("sanguinite_ingot", 8));
                }
                if (moon.getBlockEntity(fu) instanceof dev.behemothmoon.farm.Fumoir.FumoirEntity be) {
                    be.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF));
                    be.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PORKCHOP));
                    be.setItem(10, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 4));
                    be.toggleDoor();
                }
                var g = put(moon, "lava_golem", si.getX() + 0.5, y, si.getZ() - 12.5, 0.0F);
                g.setNoAi(true);
                if (moon.getBlockEntity(tr) instanceof dev.behemothmoon.camp.Trough.TroughEntity t) {
                    log("q230 trough water " + t.quarters + "/16 quarters");
                }
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.teleportTo(moon, x + 0.5, y + 6, z + 22.5, 180.0F, 14.0F);
            });
            yaw = 180.0F;
            pitch = 14.0F;
            return 120;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q230_ateliers_tous"));
        // the left half and the right half, closer; then the fumoir and the press, the seismograph, three sides each
        double[][] views = {{-6.5, 2.4, 7.5, 180, 16}, {7.5, 2.4, 7.5, 180, 16}, {13.5, 1.5, 2.6, 180, 22}, {15.4, 1.6, -1.0, 90, 22},
                {13.5, 1.6, -2.4, 0, 22}, {11.5, 1.2, 2.2, 160, 18}, {5.5, 1.3, 1.9, 180, 16}, {-0.5, 1.6, 2.3, 180, 28}};
        String[] names = {"gauche", "droite", "fumoir_face", "fumoir_cote", "fumoir_dos", "presse", "sismographe", "enclumes"};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String n = names[i];
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + v[0], y + v[1], z + v[2], (float) v[3], (float) v[4]));
                yaw = (float) v[3];
                pitch = (float) v[4];
                return 25;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q230_" + n));
        }
        // the anvils' rules (04-VALIDATION): raw costs, material, rename, restore
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                p.teleportTo(moon, x + 0.5, y, z + 2.5, 180.0F, 20.0F);
                BlockPos sel = new BlockPos(x - 7, y, z), arg = new BlockPos(x - 5, y, z), san = new BlockPos(x - 3, y, z), hel = new BlockPos(x - 1, y, z);
                for (int pen : new int[]{3, 7, 15, 31, 63}) {
                    var sw = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                    sw.setRepairCost(pen);
                    var book = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
                    net.minecraft.world.item.EnchantedBookItem.addEnchantment(book, new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 5));
                    net.minecraft.world.item.EnchantedBookItem.addEnchantment(book, new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING, 3));
                    for (var k : new dev.behemothmoon.camp.RegionAnvil.Kind[]{dev.behemothmoon.camp.RegionAnvil.Kind.SELENITE, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE,
                            dev.behemothmoon.camp.RegionAnvil.Kind.SANGUINITE}) {
                        var mode = k == dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE ? dev.behemothmoon.camp.AnvilWork.Mode.FORGE : dev.behemothmoon.camp.AnvilWork.Mode.FUSION;
                        var r = dev.behemothmoon.camp.AnvilWork.compute(p, k, mode, sw, book, null);
                        log("q230 penalty " + pen + " + book, " + k + ": raw " + r.raw() + " -> " + r.cost() + (r.ok() ? "" : " refused '" + r.error().getString() + "'"));
                    }
                }
                var worn = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                worn.setDamageValue(150);
                anvilTry(p, sel, worn, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 8), null, "selenite repair (vanilla 3 ingots)");
                var worn1 = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                worn1.setDamageValue(50);
                anvilTry(p, sel, worn1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 8), null, "selenite repair (vanilla 1 ingot)");
                anvilTry(p, sel, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD), net.minecraft.world.item.ItemStack.EMPTY, "Lame du Val éternelle", "selenite rename");
                var named = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                named.setRepairCost(5);
                anvilTry(p, arg, named, net.minecraft.world.item.ItemStack.EMPTY, "Lune", "silver rename");
                var old = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                old.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 4);
                old.setRepairCost(31);
                anvilTry(p, arg, old, bm("lunar_silver_ingot", 3), null, "silver restore 31 -> 0");
                var t = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);
                anvilTry(p, san, t, bm("plaque_trempe_2", 1), null, "sanguinite plate II on a fresh piece (refused)");
                anvilTry(p, san, t, bm("plaque_trempe_1", 1), null, "sanguinite plate I");
                anvilTry(p, hel, dev.behemothmoon.camp.Tempering.temper(dev.behemothmoon.camp.Tempering.temper(dev.behemothmoon.camp.Tempering.temper(t, 1), 2), 3),
                        bm("plaque_trempe_4", 1), null, "heliorite plate IV");
                log("q230 sanguinite anvil after its work: " + moon.getBlockState(san));
                // the nest's chest: what it can hold (60 rolls), no gear any more
                var table = server.getLootData().getLootTable(dev.behemothmoon.worldgen.DrakeNestFeature.LOOT);
                java.util.Set<String> seen = new java.util.TreeSet<>();
                for (int i = 0; i < 60; i++) {
                    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(moon).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.position())
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
                    table.getRandomItems(params).forEach(st -> seen.add(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()).getPath()));
                }
                log("q230 nest chest, 60 rolls: " + seen);
            });
            return 20;
        });
        // the four screens, each with a real example
        String[][] screens = {{"selenite", "-7"}, {"argent_lunaire", "-5"}, {"sanguinite", "-3"}, {"heliorite", "-1"}};
        for (String[] sc : screens) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    BlockPos an = new BlockPos(x + Integer.parseInt(sc[1]), y, z);
                    p.closeContainer();
                    p.teleportTo(server.getLevel(Behemoon.LEVEL), an.getX() + 0.5, y, an.getZ() + 2.5, 180.0F, 20.0F);
                    useOn(p, an, net.minecraft.world.item.ItemStack.EMPTY);
                    if (p.containerMenu instanceof dev.behemothmoon.camp.AtelierMenu m) {
                        net.minecraft.world.item.ItemStack left, right;
                        switch (sc[0]) {
                            case "selenite" -> {
                                left = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
                                left.setDamageValue(1100);
                                left.setRepairCost(7);
                                right = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 6);
                            }
                            case "argent_lunaire" -> {
                                left = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                                left.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 5);
                                left.setRepairCost(31);
                                right = bm("lunar_silver_ingot", 6);
                            }
                            case "sanguinite" -> {
                                left = dev.behemothmoon.camp.Tempering.temper(dev.behemothmoon.camp.Tempering.temper(
                                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE), 1), 2);
                                right = bm("plaque_trempe_3", 1);
                            }
                            default -> {
                                left = dev.behemothmoon.camp.Tempering.temper(dev.behemothmoon.camp.Tempering.temper(dev.behemothmoon.camp.Tempering.temper(
                                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE), 1), 2), 3);
                                right = bm("plaque_trempe_4", 1);
                            }
                        }
                        m.getSlot(0).set(left);
                        m.getSlot(1).set(right);
                        m.broadcastChanges();
                    } else {
                        log("q230 screen " + sc[0] + ": no menu (" + p.containerMenu + ")");
                    }
                });
                keepScreen = true;
                mc2.options.hideGui = false;
                return 25;
            });
            STEPS.add(mc2 -> {
                log("q230 screen " + sc[0] + ": " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()));
                return shot(mc2, "scarlet_q230_ecran_" + sc[0]);
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> sp(server).closeContainer());
                keepScreen = false;
                mc2.options.hideGui = true;
                return 10;
            });
        }
        // the new Drake de Vesh: asleep, then awake when a player comes on foot
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                command(server, String.format("summon behemothmoon:drake_de_vesh %d %d %d {SyrkhaAsleep:1b,PersistenceRequired:1b}", x, y, z + 14));
                var d = moon.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z + 14)).inflate(8));
                log("q230 drake summoned: " + d.size() + (d.isEmpty() ? "" : ", name " + d.get(0).getDisplayName().getString() + ", health " + d.get(0).getHealth()
                        + "/" + d.get(0).getMaxHealth() + ", armour " + d.get(0).getArmorValue()));
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(false);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 120, 4, false, false));
                p.teleportTo(moon, x + 0.5, y + 3, z + 26.5, 180.0F, 15.0F);
            });
            yaw = 180.0F;
            pitch = 15.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q230_drake_dort"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y, z + 22.5, 180.0F, 5.0F));
            yaw = 180.0F;
            pitch = 5.0F;
            return 140;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = moon.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z + 14)).inflate(60));
                log("q230 drake with a player 8 blocks away for 7 s: " + d.stream().map(e -> "target " + (e.getTarget() == null ? "none" : e.getTarget().getName().getString())
                        + ", at " + String.format("%.1f", e.position().distanceTo(sp(server).position())) + " blocks, y+" + String.format("%.1f", e.getY() - y)).toList()
                        + ", player health " + sp(server).getHealth());
            });
            return 1;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q230_drake_eveil"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y + 4, z + 30.5, 180.0F, 5.0F));
            return 120;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q230_drake_combat"));
        // a nest as the world makes it, with its Drake
        final BlockPos[] nest = new BlockPos[1];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=behemothmoon:drake_de_vesh,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                var nests = dev.behemothmoon.worldgen.DrakeNests.near(moon.getSeed(), a[0], a[2], 2, 3, moon.getChunkSource().getGenerator(), moon.getChunkSource().randomState(), moon);
                log("q230 nests near: " + nests);
                if (!nests.isEmpty()) {
                    nest[0] = nests.get(0);
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                    p.teleportTo(moon, nest[0].getX() + 0.5, nest[0].getY() + 18, nest[0].getZ() + 20.5, 180.0F, 38.0F);
                }
            });
            yaw = 180.0F;
            pitch = 38.0F;
            return nest[0] == null ? 1 : 300;
        });
        STEPS.add(mc2 -> {
            if (nest[0] != null) {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var d = moon.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new net.minecraft.world.phys.AABB(nest[0]).inflate(96, 48, 96));
                    log("q230 nest at " + nest[0].toShortString() + ": drakes " + d.stream().map(e -> String.format("%.0f from the nest, health %.0f/%.0f",
                            e.position().distanceTo(Vec3.atCenterOf(nest[0])), e.getHealth(), e.getMaxHealth())).toList());
                });
            }
            return nest[0] == null ? 1 : shot(mc2, "scarlet_q230_nid");
        });
    }


    /** v2.31.0 - Alexandre's 15/12 19:07 batch (plan scarlet, only=q231). */
    private static Object field(Object o, String name) {
        try {
            Class<?> c = o.getClass();
            while (c != null) {
                try {
                    var f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.get(o);
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable t) {
            return "?" + t;
        }
        return null;
    }

    private static Object call(Object o, String name, Object... args) {
        try {
            for (var m : o.getClass().getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    return m.invoke(o, args);
                }
            }
        } catch (Throwable t) {
            return "?" + t;
        }
        return null;
    }

    private static net.minecraft.world.item.ItemStack ench(net.minecraft.world.item.ItemStack s, net.minecraft.world.item.enchantment.Enchantment e, int lvl) {
        var c = s.copy();
        var m = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(c);
        m.put(e, lvl);
        net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(m, c);
        return c;
    }

    private static double attr(net.minecraft.world.item.ItemStack s, net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.world.entity.ai.attributes.Attribute a) {
        double t = 0;
        for (var m : s.getAttributeModifiers(slot).get(a)) {
            if (m.getOperation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION) {
                t += m.getAmount();
            }
        }
        return t;
    }

    // ------------------------------------------------------------------ v2.35.0: the ten deliveries, the guards, Varkhûn

    private static final Object[] q235 = new Object[40];

    private static dev.behemothmoon.creature.BehemoonCreature q235c(int i) {
        return q235[i] instanceof dev.behemothmoon.creature.BehemoonCreature c ? c : null;
    }

    /** The tester placed around something (turn: degrees from its front), looking at it; in creative unless he fights. */
    private static void view(MinecraftServer server, net.minecraft.world.entity.Entity e, double dist, double turn, double up, double aim) {
        server.executeBlocking(() -> {
            float by = e instanceof net.minecraft.world.entity.LivingEntity l ? l.yBodyRot : e.getYRot();
            Vec3 at = e.position().add(Vec3.directionFromRotation(0, (float) (by + turn)).scale(dist)).add(0, up, 0);
            look(server, at, e.position().add(0, aim, 0));
        });
    }

    private static void look(MinecraftServer server, Vec3 feet, Vec3 to) {
        ServerPlayer p = sp(server);
        Vec3 d = to.subtract(feet.add(0, 1.62, 0));
        yaw = (float) (Math.atan2(d.z, d.x) * 180 / Math.PI) - 90;
        pitch = (float) -(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180 / Math.PI);
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.connection.teleport(feet.x, feet.y, feet.z, yaw, pitch);
    }

    /** Waits for a moment of the game, then takes the picture there and then. */
    private static void when(String name, java.util.function.BooleanSupplier ready, int max) {
        long[] since = {0};
        STEPS.add(mc2 -> {
            long now = mc2.level.getGameTime();
            if (since[0] == 0) {
                since[0] = now;
            }
            if (!ready.getAsBoolean()) {
                if (now - since[0] < max) {
                    index--;
                    polling = true;
                    return 0;
                }
                log("q235 " + name + ": the moment never came (" + max + " ticks)");
            }
            log("q235 " + name + ": magic " + dev.behemothmoon.client.fx.YsmeraMagic.drawn() + ", spells " + dev.behemothmoon.client.fx.ValSpells.active());
            return shot(mc2, "scarlet_q235_" + name);
        });
    }

    private static boolean at(int i, String clip, double t) {
        var c = q235c(i);
        return c != null && clip.equals(c.clip()) && c.clipTime() >= t;
    }

    private static net.minecraft.world.entity.LivingEntity foe(ServerLevel moon, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type, double x, double y, double z, double hp, boolean ai) {
        var m = type.create(moon);
        m.moveTo(x, y, z, 180, 0);
        m.setPersistenceRequired();
        m.setNoAi(!ai);
        m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(hp);
        m.setHealth((float) hp);
        moon.addFreshEntity(m);
        return m;
    }

    private static void scarlet235(Minecraft mc, MinecraftServer server, int[] a, String part) {
        int x = a[0], y = a[1], z = a[2];
        // who does what, every clip as it changes; every wound
        final java.util.Map<Integer, String> lastClip = new java.util.HashMap<>();
        final boolean[] on = {false};
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
            if (!on[0] || e.phase != net.minecraftforge.event.TickEvent.Phase.END) {
                return;
            }
            for (Object o : q235) {
                if (o instanceof dev.behemothmoon.creature.BehemoonCreature c && !c.isRemoved() && !c.clip().equals(lastClip.put(c.getId(), c.clip()))) {
                    log(String.format("q235 %d %s: %s, hp %.0f, target %s", c.level().getGameTime() % 100000, c.species().id, c.clip(), c.getHealth(),
                            c.getTarget() == null ? "-" : c.getTarget().getType().toShortString() + String.format(" %.1f", c.distanceTo(c.getTarget()))));
                }
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDamageEvent e) -> {
            if (on[0] && !e.getEntity().level().isClientSide) {
                log(String.format("q235 %d wound: %s -%.1f by %s", e.getEntity().level().getGameTime() % 100000, e.getEntity().getType().toShortString(), e.getAmount(),
                        e.getSource().getEntity() == null ? e.getSource().getMsgId() : e.getSource().getEntity().getType().toShortString()));
            }
        });
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 300));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 12.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..200]", x, y, z));
                for (int dy = 0; dy <= 30; dy += 3) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 30, y + dy, z - 30, x + 30, y + dy + 2, z + 50));
                }
                for (int dz = -30; dz <= 50; dz += 20) {
                    command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x - 30, y - 3, z + dz, x + 30, y - 1, z + Math.min(50, dz + 19)));
                }
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                log("q235 advancements loaded: " + server.getAdvancements().getAllAdvancements().stream().filter(v -> v.getId().getNamespace().equals("behemothmoon")).count()
                        + ", recipes " + server.getRecipeManager().getRecipes().stream().filter(v -> v.getId().getNamespace().equals("behemothmoon")).count());
                on[0] = true;
            });
            mc2.options.hideGui = true;
            return 20;
        });
        Runnable clear = () -> STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..140]", x, y, z));
                java.util.Arrays.fill(q235, null);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
            mc2.setScreen(null);
            keepScreen = false;
            return 10;
        });
        if (part.equals("q235")) {
            peaceful235(server, x, y, z, clear);
        } else if (part.equals("q235b")) {
            soldiers235(server, x, y, z, clear);
        } else if (part.equals("q235c")) {
            bosses235(server, x, y, z, clear);
        } else if (part.equals("q236")) {
            arms236(server, x, y, z, clear);
        } else if (part.equals("q236b")) {
            works236(server, x, y, z, clear);
        } else if (part.equals("q236c")) {
            lord236(server, x, y, z, clear);
        } else if (part.equals("q236d")) {
            fallen236(server, x, y, z, clear);
        } else if (part.equals("q236e")) {
            stopover236(server, x, y, z, clear);
        } else if (part.startsWith("q239")) {
            lord239(server, x, y, z, clear, part);
        } else if (part.startsWith("q240")) {
            combat240(server, x, y, z, part);
        } else if (part.startsWith("q247")) {
            fusions247(server, x, y, z, part);
        } else if (part.startsWith("q246")) {
            liens246(server, x, y, z, part);
        } else if (part.startsWith("q245")) {
            soir245(server, x, y, z, part);
        } else if (part.startsWith("q244")) {
            renforceur244(server, x, y, z);
        } else if (part.startsWith("q243")) {
            rondes243(server, x, y, z, part);
        } else if (part.startsWith("q242")) {
            reunion242(server, x, y, z, part);
        } else if (part.startsWith("q241")) {
            colle241(server, x, y, z, part);
        } else if (part.startsWith("q238")) {
            heirs238(server, x, y, z, clear, part);
        } else if (part.startsWith("q237")) {
            answers237(server, x, y, z, clear);
        } else {
            varkhun235(server, x, y, z, clear);
        }
        STEPS.add(mc2 -> {
            on[0] = false;
            log("q235 done");
            return 1;
        });
    }

    private static void screen235(String name, java.util.function.Consumer<Minecraft> open, int wait) {
        STEPS.add(mc2 -> {
            keepScreen = true;
            open.accept(mc2);
            return wait;
        });
        STEPS.add(mc2 -> {
            log("q235 screen " + name + ": " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()
                    + (mc2.screen instanceof CauserieScreen s ? " \"" + s.page().title().getString() + "\" " + s.page().choices().stream().map(c -> c.id()).toList() : "")));
            return shot(mc2, "scarlet_q235_" + name);
        });
    }

    /** A. the building blocks, the elders, the furniture, the mirror, the trophies. */
    private static void peaceful235(MinecraftServer server, int x, int y, int z, Runnable clear) {
        String[][] sites = {{"val/atelier", "val/parvis"}, {"legion/atelier", "legion/bastion"}, {"croissant/atelier", "croissant/bivouac"}, {"val/salle", "legion/sanctuaire"}, {"legion/nef", "croissant/escale"}};
        for (String[] pair : sites) {
            for (String t : pair) {
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        for (int dy = 0; dy <= 30; dy += 3) {
                            command(server, String.format("fill %d %d %d %d %d %d air", x - 30, y + dy, z - 30, x + 30, y + dy + 2, z + 50));
                        }
                        var tpl = server.getStructureManager().get(BehemothMoon.id(t));
                        var size = tpl.map(v -> v.getSize()).orElse(net.minecraft.core.Vec3i.ZERO);
                        command(server, String.format("place template behemothmoon:%s %d %d %d", t, x - size.getX() / 2, y, z));
                        log("q235 " + t + ": size " + size.toShortString() + ", placed "
                                + net.minecraft.core.BlockPos.betweenClosedStream(x - 30, y, z - 5, x + 30, y + 25, z + 50).filter(q -> !server.getLevel(Behemoon.LEVEL).getBlockState(q).isAir()).count() + " blocks");
                        double r = Math.max(6, Math.max(size.getX(), size.getZ()) * 0.75);
                        look(server, new Vec3(x + 0.5 - r * 0.55, y + r * 0.55, z - r * 0.62), new Vec3(x + 0.5, y + size.getY() * 0.3, z + size.getZ() * 0.45));
                    });
                    return 60;
                });
                STEPS.add(mc2 -> shot(mc2, "scarlet_q235_" + t.replace('/', '_')));
            }
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                for (int dy = 0; dy <= 30; dy += 3) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 30, y + dy, z - 30, x + 30, y + dy + 2, z + 50));
                }
                String[] f = {"banc_du_temple", "table_du_val", "jardiniere_de_jade", "lanterne_de_releve", "trophee_korvath", "trophee_ysmera"};
                for (int i = 0; i < f.length; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=north]", x - 5 + i * 2, y, z, f[i]));
                }
                command(server, String.format("setblock %d %d %d behemothmoon:miroir_aelthir[facing=north,half=lower]", x + 7, y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:miroir_aelthir[facing=north,half=upper]", x + 7, y + 1, z));
                look(server, new Vec3(x + 0.5, y + 0.6, z - 4.6), new Vec3(x + 0.8, y + 0.7, z + 0.5));
            });
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_mobilier"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(x + 4.3, y - 0.2, z - 1.9), new Vec3(x + 4.5, y + 0.7, z + 0.5)));
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_trophees"));
        screen235("miroir", mc2 -> server.executeBlocking(() -> {
            look(server, new Vec3(x + 7.5, y, z - 2), new Vec3(x + 7.5, y + 1.2, z + 0.5));
            ServerPlayer p = sp(server);
            BlockPos m = new BlockPos(x + 7, y, z);
            p.level().getBlockState(m).use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(m), net.minecraft.core.Direction.NORTH, m, false));
        }), 50);
        screen235("miroir_connu", mc2 -> {
            mc2.setScreen(null);
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                dev.behemothmoon.val.Causerie.faits(p).putBoolean("aelthir", true);
                BlockPos m = new BlockPos(x + 7, y, z);
                p.level().getBlockState(m).use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(m), net.minecraft.core.Direction.NORTH, m, false));
            });
        }, 60);
        clear.run();
        // the Keeper of Memories, from his egg
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("fill %d %d %d %d %d %d air", x - 8, y, z - 3, x + 9, y + 4, z + 4));
                look(server, new Vec3(x + 0.5, y, z + 6.5), new Vec3(x + 0.5, y + 1, z + 12.5));
                dev.behemothmoon.val.Causerie.faits(sp(server)).remove("aelthir");
                var c = dev.behemothmoon.registry.ModCreatures.TYPES.get("gardien_des_memoires").get().spawn(moon, new BlockPos(x, y, z + 12), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
                q235[0] = c;
                log("q235 keeper: " + c + ", chair " + moon.getBlockState(new BlockPos(x, y, z + 12)) + ", before him " + moon.getBlockState(new BlockPos(x, y, z + 11)));
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            view(server, q235c(0), 3.2, 28, 0.5, 1.2);
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_sage_lit"));
        screen235("sage_page", mc2 -> server.executeBlocking(() -> q235c(0).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND)), 30);
        screen235("sage_sommaire", mc2 -> dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "sommaire")), 40);
        screen235("sage_lunes", mc2 -> dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "p:soleils")), 30);
        when("sage_projection", () -> at(0, "expliquer", 1.5), 400);
        STEPS.add(mc2 -> {
            dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "p:aelthir")); // not his to read
            return 20;
        });
        STEPS.add(mc2 -> {
            log("q235 a private page asked for: still on " + (mc2.screen instanceof CauserieScreen s ? s.page().title().getString() : "no screen"));
            return 1;
        });
        clear.run();
        // the Great Guardian: words, gestures, night on the bench
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("fill %d %d %d %d %d %d air", x - 8, y, z + 5, x + 9, y + 4, z + 16));
                command(server, String.format("setblock %d %d %d behemothmoon:banc_du_temple[facing=north]", x + 3, y, z + 10));
                command(server, String.format("setblock %d %d %d behemothmoon:jardiniere_de_jade[facing=north]", x - 4, y, z + 10));
                q235[0] = put(moon, "grand_gardien", x + 0.5, y, z + 8.5, 180);
                look(server, new Vec3(x - 0.7, y, z + 4.9), new Vec3(x + 0.5, y + 1.3, z + 8.5));
            });
            return 40;
        });
        screen235("gardien_accueil", mc2 -> server.executeBlocking(() -> q235c(0).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND)), 45);
        screen235("gardien_pont", mc2 -> dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "depart")), 60);
        screen235("gardien_voile", mc2 -> dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "attente")), 50);
        STEPS.add(mc2 -> {
            mc2.setScreen(null);
            keepScreen = false;
            server.executeBlocking(() -> look(server, new Vec3(x + 1.0, y + 0.8, z + 4.0), new Vec3(x + 1.0, y + 0.8, z + 10)));
            return setTime(mc2, 24000L * 40 + 1000);
        });
        when("gardien_matin", () -> at(0, "floraison", 2.6), 900);
        STEPS.add(mc2 -> setTime(mc2, 24000L * 40 + 17000));
        when("gardien_nuit", () -> at(0, "meditation", 1.0), 1200);
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 300));
        clear.run();
        for (String id : new String[]{"ysmera_spawn_egg", "legion_autel", "miroir_aelthir"}) {
            screen235("jei_" + id, mc2 -> {
                try {
                    mc2.options.hideGui = false;
                    Class.forName("dev.behemothmoon.compat.BehemoonJei").getMethod("showUses", net.minecraft.world.item.ItemStack.class)
                            .invoke(null, new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id))));
                } catch (Throwable t) {
                    log("q235 jei: " + t);
                }
            }, 40);
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                mc2.options.hideGui = true;
                return 5;
            });
        }
    }

    /** B. the guards' leap and rest, the golem built and at work, the seven soldiers. */
    private static void soldiers235(MinecraftServer server, int x, int y, int z, Runnable clear) {
        var zombie = net.minecraft.world.entity.EntityType.HUSK;
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> q235[0] = put(server.getLevel(Behemoon.LEVEL), "gardien_espadon", x + 0.5, y, z + 8.5, 180));
            return 60;
        });
        for (int k = 0; k < 2; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                view(server, q235c(0), 1.7, kk == 0 ? 20 : -50, -0.3, 1.25);
                return 20;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q235_espadon_mains_" + kk));
        }
        clear.run();
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                look(server, new Vec3(x - 9, y + 1, z + 9), new Vec3(x + 0.5, y + 1.5, z + 9));
                q235[0] = put(moon, "gardien_gantelets", x + 0.5, y, z + 2.5, 0);
                foe(moon, zombie, x + 0.5, y, z + 13.5, 400, false);
            });
            return 5;
        });
        when("gantelets_bond", () -> at(0, "bond", 0.55), 200);
        when("gantelets_chute", () -> at(0, "bond", 1.0), 60);
        clear.run();
        // the golem: four selenite blocks, a pumpkin set by the player
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("setblock %d %d %d behemothmoon:selenite_block", x, y, z + 8));
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:selenite_block", x - 1, y + 1, z + 8, x + 1, y + 1, z + 8));
                look(server, new Vec3(x + 0.5, y, z + 3.8), new Vec3(x + 0.5, y + 1.7, z + 8.5));
                ServerPlayer p = sp(server);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CARVED_PUMPKIN));
                BlockPos chest = new BlockPos(x, y + 1, z + 8);
                var r = p.gameMode.useItemOn(p, moon, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(chest).add(0, 0.5, 0), net.minecraft.core.Direction.UP, chest, false));
                log("q235 golem: pumpkin " + r);
            });
            return 3;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z + 8)).inflate(4));
                q235[0] = l.isEmpty() ? null : l.get(0);
                log("q235 golem built: " + l.size() + ", blocks left " + server.getLevel(Behemoon.LEVEL).getBlockState(new BlockPos(x, y, z + 8)) + ", owner " + (l.isEmpty() ? "-" : l.get(0).owner));
                sp(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            return 1;
        });
        when("golem_construction", () -> at(0, "eveil", 0.3), 60);
        when("golem_eveil", () -> at(0, "eveil", 1.9), 100);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                look(server, new Vec3(x - 5.5, y + 1, z + 8), new Vec3(x + 0.5, y + 1.6, z + 6.5));
                foe(moon, zombie, x + 0.5, y, z + 3.5, 300, false);
                foe(moon, zombie, x + 1.6, y, z + 3.2, 300, false);
            });
            return 5;
        });
        when("golem_fracas", () -> at(0, "fracas", 1.3), 400);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=husk,x=%d,y=%d,z=%d,distance=..60]", x, y, z));
                var g = q235c(0);
                g.setHealth(200);
                ServerPlayer p = sp(server);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bm("selenite_gem", 3));
                var r = g.mobInteract(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("q235 golem mended: " + r + ", hp " + g.getHealth());
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                var v = net.minecraft.world.entity.EntityType.VILLAGER.create(server.getLevel(Behemoon.LEVEL));
                v.moveTo(g.getX() - 3, y, g.getZ() - 2, 0, 0);
                v.setAge(-20000);
                server.getLevel(Behemoon.LEVEL).addFreshEntity(v);
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            view(server, q235c(0), 4.6, 42, 0.4, 1.5);
            return 1;
        });
        when("golem_fleur", () -> at(0, "fleur", 2.6), 400);
        clear.run();
        // the seven, three looks each
        String[] ids = {"garde_lancier", "garde_rempart", "garde_archer", "garde_soigneuse", "garde_prismiste", "garde_cavalier", "garde_eclaireuse"};
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (int i = 0; i < ids.length; i++) {
                    for (int v = 0; v < 3; v++) {
                        var c = put(moon, ids[i], x - 6 + i * 2.1, y, z + 10.5 + v * 2.6, 180);
                        c.setVariant(v);
                        c.setNoAi(true);
                    }
                }
                look(server, new Vec3(x + 0.5, y + 2.6, z + 22.5), new Vec3(x + 0.5, y + 1.0, z + 13));
            });
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_soldats"));
        for (int i = 0; i < 2; i++) {
            int ii = i;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> look(server, new Vec3(x - 3.0 + ii * 7, y + 0.3, z + 20.0), new Vec3(x - 3.0 + ii * 7, y + 1.3, z + 15.5)));
                return 20;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q235_soldats_" + ii));
        }
        clear.run();
        Object[][] acts = { // who, foe's distance, foes, clip, moments, camera turn, camera distance
                {"garde_lancier", 2.4, 1, "hast", new double[]{0.94, 2.07}, 70.0, 5.0},
                {"garde_rempart", 2.0, 1, "riposte", new double[]{0.7, 1.62}, 60.0, 4.6},
                {"garde_archer", 11.0, 1, "archerie", new double[]{2.3, 2.75}, 50.0, 6.5},
                {"garde_prismiste", 10.0, 1, "eclats", new double[]{1.05, 1.5}, 50.0, 7.0},
                {"garde_prismiste", 10.0, 3, "geode", new double[]{1.7}, 65.0, 9.0},
                {"garde_prismiste", 13.0, 1, "prisme", new double[]{1.2, 2.0}, 50.0, 7.0},
                {"garde_cavalier", 11.0, 1, "salve", new double[]{1.5, 2.62}, 40.0, 8.0},
                {"garde_eclaireuse", 2.0, 1, "duo", new double[]{0.62, 1.2}, 60.0, 4.6},
                {"garde_eclaireuse", 3.6, 1, "assaut", new double[]{0.8, 1.3}, 80.0, 5.5}};
        for (Object[] t : acts) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var c = put(moon, (String) t[0], x + 0.5, y, z + 4.5, 0);
                    q235[0] = c;
                    for (int n = 0; n < (int) t[2]; n++) {
                        foe(moon, zombie, x + 0.5 + (n - ((int) t[2] - 1) / 2.0) * 1.2, y, z + 4.5 + (double) t[1], 600, false);
                    }
                });
                view(server, q235c(0), (double) t[6], (double) t[5], 0.8, 1.2);
                return 1;
            });
            int n = 0;
            for (double m : (double[]) t[4]) {
                when(t[0].toString().substring(6) + "_" + t[3] + "_" + n++, () -> at(0, (String) t[3], m), 700);
            }
            clear.run();
        }
        // the healer: a wounded lancer, then a circle of wounded
        for (int k = 0; k < 2; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    q235[0] = put(moon, "garde_soigneuse", x + 0.5, y, z + 6.5, 0);
                    for (int i = 0; i < (kk == 0 ? 1 : 3); i++) {
                        var w = put(moon, "garde_lancier", x + 0.5 + (kk == 0 ? 0 : (i - 1) * 2.6), y, z + (kk == 0 ? 11.5 : 9.5), 180);
                        w.setHealth(40);
                        q235[1 + i] = w;
                    }
                });
                view(server, q235c(0), 6.5, 70, 1.6, 1.0);
                return 1;
            });
            when(kk == 0 ? "soigneuse_soin" : "soigneuse_cercle", () -> at(0, kk == 0 ? "soin" : "aura", kk == 0 ? 1.75 : 1.6), 300);
            when(kk == 0 ? "soigneuse_soin_recu" : "soigneuse_cercle_recu", () -> at(0, kk == 0 ? "soin" : "aura", 2.2), 60);
            STEPS.add(mc2 -> {
                log("q235 healer: patient at " + q235c(1).getHealth() + " (from 40)");
                return 20;
            });
            clear.run();
        }
        // the mage pressed: her step of mist; the scout struck: her roll
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                q235[0] = put(moon, "garde_prismiste", x + 0.5, y, z + 6.5, 0);
                foe(moon, zombie, x + 0.5, y, z + 9.5, 600, false);
            });
            view(server, q235c(0), 9, 90, 2.5, 1.0);
            return 1;
        });
        when("prismiste_brume", () -> at(0, "transfert", 1.0), 300);
        clear.run();
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                q235[0] = put(moon, "garde_eclaireuse", x + 0.5, y, z + 6.5, 0);
                q235c(0).setHealth(q235c(0).getMaxHealth());
                q235[1] = put(moon, "legionnaire_de_ligne", x + 0.5, y, z + 9.5, 180);
                q235[2] = put(moon, "garde_rempart", x - 3.5, y, z + 6.5, 0);
                q235[3] = put(moon, "legionnaire_de_ligne", x - 3.5, y, z + 9.5, 180);
                q235[4] = put(moon, "legionnaire_de_ligne", x + 2.5, y, z + 9.5, 180);
                q235c(1).setTarget(q235c(0));
                q235c(4).setTarget(q235c(0));
            });
            view(server, q235c(0), 8, 100, 2.0, 1.0);
            return 1;
        });
        when("eclaireuse_roulade", () -> at(0, "roulade", 0.45), 500);
        STEPS.add(mc2 -> 200);
        STEPS.add(mc2 -> {
            log("q235 skirmish after 10 s more: scout " + q235c(0).getHealth() + ", legionnaires " + q235c(1).getHealth() + " / " + q235c(3).getHealth() + ", rampart " + q235c(2).getHealth());
            return shot(mc2, "scarlet_q235_melee");
        });
        clear.run();
        // the patrol paving: a line of five stones and a turn of three; three soldiers left at its start
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                int[][] stones = {{-8, 0}, {-4, 0}, {0, 0}, {4, 0}, {8, 0}, {8, 4}, {8, 8}, {4, 8}};
                for (int[] k : stones) {
                    command(server, String.format("setblock %d %d %d behemothmoon:val_borne", x + k[0], y - 1, z + k[1]));
                }
                q235[0] = put(moon, "garde_lancier", x - 7.5, y, z + 0.5, -90);
                q235[1] = put(moon, "garde_rempart", x - 9.5, y, z + 1.5, -90);
                q235[2] = put(moon, "garde_archer", x - 10.5, y, z - 0.5, -90);
                sp(server).setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                look(server, new Vec3(x + 0.5, y + 9, z - 9), new Vec3(x + 0.5, y, z + 3));
            });
            return 1;
        });
        for (int i = 0; i < 24; i++) {
            int ii = i;
            STEPS.add(mc2 -> {
                StringBuilder t = new StringBuilder("q235 patrol");
                for (int k = 0; k < 3; k++) {
                    t.append(String.format(" [%.1f %.1f %s]", q235c(k).getX() - x, q235c(k).getZ() - z, q235c(k).clip()));
                }
                var r = q235c(1);
                t.append(" | rempart: target ").append(r.getTarget()).append(", busy ").append(r.busy()).append(", nav ").append(r.getNavigation().isDone()).append(' ').append(r.getNavigation().getPath() == null ? "-" : r.getNavigation().getPath().getNodeCount() + "/" + r.getNavigation().getPath().getNextNodeIndex())
                        .append(", speed ").append(r.getSpeed()).append(' ').append(r.zza).append(", ground ").append(r.onGround()).append(", goals ").append(r.goalSelector.getRunningGoals().map(g -> g.getGoal().getClass().getSimpleName()).toList());
                log(t.toString());
                return ii == 11 ? shot(mc2, "scarlet_q235_ronde") : 50;
            });
        }
        clear.run();
    }

    /** The tester as a fighter: survival, unhurt, held where the camera must be. */
    private static void fighter(MinecraftServer server) {
        ServerPlayer p = sp(server);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setInvulnerable(true);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 24000, 4, false, false));
    }

    // ------------------------------------------------------------------ v2.36.0

    private static String moves236(ServerLevel l) {
        StringBuilder b = new StringBuilder();
        for (Object o : q235) {
            if (o instanceof dev.behemothmoon.creature.Duel d && !d.isRemoved()) {
                b.append(String.format("%s mode %d phase %d hp %.0f/%.0f clip %s speed %.2f; ", d.baseSpecies().id, d.mode(), d.phase(), d.getHealth(), d.getMaxHealth(), d.clip(), d.groundSpeed()));
            }
        }
        return b.toString();
    }

    /** A. the two arms on their vigil stones: asleep, woken by the circle, a whole fight each; the Legion against everyone. */
    private static void arms236(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                look(server, new Vec3(x + 5.5, y, z + 14.5), new Vec3(x + 0.5, y + 2, z + 0.5));
                command(server, String.format("setblock %d %d %d behemothmoon:veille_de_korvath[facing=south]", x, y - 1, z));
                command(server, String.format("setblock %d %d %d behemothmoon:veille_d_ysmera[facing=south]", x + 14, y - 1, z));
                command(server, String.format("setblock %d %d %d behemothmoon:veille_du_chef[facing=south]", x - 14, y - 1, z));
            });
            return 120;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var box = new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30, 10, 30);
                for (var d : l.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, box)) {
                    log("q236 asleep: " + d.baseSpecies().id + " " + d.clip() + " at " + d.blockPosition() + (d instanceof dev.behemothmoon.ysmera.Ysmera q ? ", cocoon " + q.cocoon() : ""));
                    if (d instanceof dev.behemothmoon.creature.Korvath) {
                        q235[0] = d;
                    } else if (d instanceof dev.behemothmoon.ysmera.Ysmera) {
                        q235[1] = d;
                    }
                }
                look(server, new Vec3(x + 4.5, y, z + 11.5), new Vec3(x + 0.5, y + 1.6, z + 0.5));
            });
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_korvath_veille"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(x + 17.5, y, z + 10.8), new Vec3(x + 14.5, y + 2, z + 0.5)));
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_ysmera_cocon"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                q235c(1).discard();
                command(server, String.format("setblock %d %d %d minecraft:stone", x + 14, y - 1, z));
                fighter(server);
                look(server, new Vec3(x + 1.5, y, z + 8.2), new Vec3(x + 0.5, y + 2, z + 0.5));
            });
            return 1;
        });
        when("korvath_releve", () -> at(0, "korvath.releve", 1.2), 120);
        when("korvath_defi", () -> at(0, "korvath.defi", 1.6), 160);
        // twenty seconds a phase, the tester walking round him; what he does is in the log (his moves, their distance, his blows)
        for (int ph = 0; ph < 3; ph++) {
            final float life = ph == 0 ? 0.98F : ph == 1 ? 0.55F : 0.35F;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    q235c(0).setHealth(q235c(0).getMaxHealth() * life);
                    log("q236 " + moves236(server.getLevel(Behemoon.LEVEL)));
                });
                return 20;
            });
            for (int k = 0; k < 9; k++) {
                final int kk = k;
                STEPS.add(mc2 -> {
                    view(server, q235c(0), kk % 3 == 0 ? 11 : kk % 3 == 1 ? 3.2 : 6, 25 * (kk % 5) - 50, 0.1, 2);
                    return 26;
                });
                if (k % 2 == 1) {
                    final int pp = ph;
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q236_korvath_p" + pp + "_" + kk));
                }
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> log("q236 " + moves236(server.getLevel(Behemoon.LEVEL)) + String.format("tester at %.1f", q235c(0).distanceTo(sp(server)))));
                    return 18;
                });
            }
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> q235c(0).hurt(server.getLevel(Behemoon.LEVEL).damageSources().playerAttack(sp(server)), 100000));
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                log("q236 after Korvath: stone " + l.getBlockState(new BlockPos(x, y - 1, z)) + ", worthy " + dev.behemothmoon.block.VeilleBlock.worthy(sp(server)));
            });
            return 1;
        });
        clear.run();
        // Ysmera on her stone, woken; then golem, guards and villagers against her and against line soldiers
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("setblock %d %d %d behemothmoon:veille_d_ysmera[facing=south]", x, y - 1, z));
                look(server, new Vec3(x + 0.5, y, z + 14.5), new Vec3(x + 0.5, y + 2, z + 0.5));
            });
            return 110;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                for (var d : l.getEntitiesOfClass(dev.behemothmoon.ysmera.Ysmera.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(10))) {
                    q235[0] = d;
                }
                fighter(server);
                look(server, new Vec3(x + 1.5, y, z + 8.2), new Vec3(x + 0.5, y + 2, z + 0.5));
            });
            return 8;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_ysmera_eveil"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> q235[2] = put(server.getLevel(Behemoon.LEVEL), "golem_de_selenite", x + 5.5, y, z + 7.5, 180));
            return 300;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q236 ysmera: cocoon " + ((dev.behemothmoon.ysmera.Ysmera) q235[0]).cocoon() + ", hp " + q235c(0).getHealth() + ", target " + q235c(0).getTarget() + "; golem hp " + q235c(2).getHealth());
                q235c(0).setHealth(q235c(0).getMaxHealth() * 0.55F);
            });
            return 200;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_ysmera_combat"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q236 golem hp " + q235c(2).getHealth());
                q235c(0).hurt(server.getLevel(Behemoon.LEVEL).damageSources().genericKill(), 100000);
            });
            return 90;
        });
        clear.run();
        // the Legion against the Vale: nobody told them; and who hurts most draws them
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("setblock %d %d %d minecraft:stone", x, y - 1, z));
                command(server, String.format("setblock %d %d %d minecraft:stone", x - 14, y - 1, z));
                for (int i = 0; i < 4; i++) {
                    q235[i] = put(l, "legionnaire_de_ligne", x - 3 + i * 2, y, z + 12.5, 180);
                }
                q235[4] = put(l, "golem_de_selenite", x + 0.5, y, z + 2.5, 0);
                q235[5] = put(l, "garde_lancier", x + 4.5, y, z + 2.5, 0);
                q235[6] = put(l, "garde_prismiste", x - 4.5, y, z + 1.5, 0);
                look(server, new Vec3(x + 12.5, y + 2.5, z + 7.5), new Vec3(x + 0.5, y + 1, z + 7.5));
            });
            return 200;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_legion_golem"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                StringBuilder t = new StringBuilder("q236 legion's targets:");
                for (int i = 0; i < 7; i++) {
                    if (q235c(i) != null) {
                        t.append(" ").append(q235c(i).baseSpecies().id).append(String.format(" %.0f -> ", q235c(i).getHealth())).append(q235c(i).getTarget() == null ? "-" : q235c(i).getTarget().getType().toShortString()).append(";");
                    }
                }
                log(t.toString());
                log("q236 names: " + q235c(5).getName().getString() + " / " + q235c(6).getName().getString() + " / " + q235c(6).species().id);
            });
            return 1;
        });
        clear.run();
        // the mage in the water
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("fill %d %d %d %d %d %d minecraft:water", x - 4, y - 2, z - 4, x + 4, y - 1, z + 4));
                q235[0] = put(l, "garde_prismiste", x + 0.5, y - 2, z + 0.5, 0);
                q235[1] = foe(l, net.minecraft.world.entity.EntityType.HUSK, x + 0.5, y, z + 11.5, 400, false);
                look(server, new Vec3(x + 11.5, y + 3, z + 5.5), new Vec3(x + 0.5, y, z + 5.5));
            });
            return 160;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q236 mage in water: " + q235c(0).isInWater() + ", foe at " + ((net.minecraft.world.entity.LivingEntity) q235[1]).getHealth() + " of 400"));
            return shot(mc2, "scarlet_q236_mage_eau");
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x - 4, y - 2, z - 4, x + 4, y - 1, z + 4)));
            return 1;
        });
        clear.run();
    }

    /** One move asked of a boss, the tester set at a distance, seen from the side at a moment of the clip. */
    private static Vec3 home236;

    private static void move236(MinecraftServer server, String id, double dist, double turn, double t, String shot) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var d = (dev.behemothmoon.creature.Duel) q235[0];
                if (d == null || d.isRemoved()) {
                    return;
                }
                sp(server).setHealth(20);
                if (home236 != null) {
                    d.teleportTo(home236.x, home236.y, home236.z);
                }
                view(server, d, dist, turn, 0.1, 2);
                d.setTarget(sp(server));
                d.begin(id);
                if (!d.doing(id)) {
                    log("q236 " + id + " was not begun");
                }
            });
            return Math.max(1, (int) Math.round(t * 20) - 2);
        });
        STEPS.add(mc2 -> {
            log("q236 " + shot + ": " + (q235c(0) == null ? "gone" : q235c(0).clip() + String.format(" %.2f s", q235c(0).clipTime())) + ", fire " + dev.behemothmoon.client.fx.FeuDuChef.drawn());
            return shot(mc2, "scarlet_q236_" + shot);
        });
        STEPS.add(mc2 -> 50);
    }

    /** C. the Lord of the Legions: his stone empty, then not; his three forms; every great technique; his fall. */
    private static void lord236(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                fighter(server);
                home236 = new Vec3(x + 0.5, y, z + 0.5);
                command(server, String.format("setblock %d %d %d behemothmoon:veille_du_chef[facing=south]", x, y - 1, z));
                look(server, new Vec3(x + 4.5, y, z + 14.5), new Vec3(x + 0.5, y + 2, z + 0.5));
            });
            return 120;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var box = new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(12);
                log("q236 before the arms: " + l.getEntitiesOfClass(dev.behemothmoon.creature.ChefDesLegions.class, box).size() + " Lord on the stone");
                for (String k : new String[]{"korvath", "ysmera"}) {
                    command(server, "advancement grant " + sp(server).getScoreboardName() + " only behemothmoon:" + k);
                }
                log("q236 worthy now: " + dev.behemothmoon.block.VeilleBlock.worthy(sp(server)));
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var all = l.getEntitiesOfClass(dev.behemothmoon.creature.ChefDesLegions.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(12));
                q235[0] = all.isEmpty() ? null : all.get(0);
                log("q236 after the arms: " + all.size() + " Lord on the stone, " + (all.isEmpty() ? "" : all.get(0).clip() + ", mode " + all.get(0).mode()));
                look(server, new Vec3(x + 3.5, y, z + 10.8), new Vec3(x + 0.5, y + 2.2, z + 0.5));
            });
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_chef_veille"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(x + 2.5, y, z + 8.0), new Vec3(x + 0.5, y + 2.2, z + 0.5)));
            return 1;
        });
        when("chef_defi", () -> at(0, "chef.defi", 1.2), 120);
        STEPS.add(mc2 -> 60);
        for (int ph = 0; ph < 3; ph++) {
            final int pp = ph;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    if (pp > 0) {
                        q235c(0).setHealth(q235c(0).getMaxHealth() * (pp == 1 ? 0.55F : 0.36F));
                        if (home236 != null) {
                            q235c(0).teleportTo(home236.x, home236.y, home236.z);
                        }
                    }
                    view(server, q235c(0), 11, 20, 0.1, 2);
                });
                return 1;
            });
            if (ph > 0) {
                when("chef_forme_" + (ph + 1), () -> at(0, pp == 1 ? "chef.fureur" : "chef.feu_noir", 1.2), 200);
                STEPS.add(mc2 -> 40);
            }
            // left to himself for a while
            for (int k = 0; k < 7; k++) {
                final int kk = k;
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        double r = kk % 3 == 0 ? 11 : kk % 3 == 1 ? 4 : 7, a = Math.toRadians(47 * kk + 30 * pp);
                        look(server, home236.add(Math.sin(a) * r, 0.1, Math.cos(a) * r), q235c(0).position().add(0, 2, 0));
                    });
                    return 24;
                });
                if (k % 3 == 1) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q236_chef_p" + (pp + 1) + "_" + kk));
                }
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> log("q236 " + moves236(server.getLevel(Behemoon.LEVEL)) + String.format("tester at %.1f%s", q235c(0).distanceTo(sp(server)), sp(server).isPassenger() ? " (held)" : "")));
                    return 18;
                });
            }
        }
        move236(server, "fendoir", 8, 30, 0.80, "chef_fendoir");
        move236(server, "salve", 15, 35, 1.30, "chef_salve");
        move236(server, "souffle", 10, 40, 1.50, "chef_souffle");
        move236(server, "cendres", 7, 60, 1.48, "chef_cendres");
        move236(server, "dragon", 13, 25, 1.60, "chef_dragon");
        move236(server, "foudre", 16, 10, 0.60, "chef_foudre");
        move236(server, "execution", 6, 50, 1.02, "chef_execution");
        move236(server, "eclipse", 13, 15, 2.30, "chef_eclipse");
        move236(server, "eclipse", 13, 15, 3.20, "chef_eclipse_ondes");
        move236(server, "poigne", 2.6, 0, 1.0, "chef_poigne");
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log("q236 after the grip: riding " + p.getVehicle());
                view(server, q235c(0), 9, 30, 0.1, 2);
                q235c(0).hurt(server.getLevel(Behemoon.LEVEL).damageSources().playerAttack(p), 100000);
            });
            return 1;
        });
        when("chef_mort", () -> q235c(0).deathTime > 62, 160);
        STEPS.add(mc2 -> 70);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var box = q235c(0).getBoundingBox().inflate(12, 12, 12);
                var ad = server.getAdvancements().getAdvancement(BehemothMoon.id("chef_des_legions"));
                log("q236 lord's loot: " + l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).stream().map(i -> i.getItem().toString()).toList() + ", advancement "
                        + (ad == null ? "missing" : sp(server).getAdvancements().getOrStartProgress(ad).isDone()) + ", rank " + dev.behemothmoon.val.Causerie.faits(sp(server)).getInt("rang") + ", stone " + l.getBlockState(new BlockPos(x, y - 1, z)));
            });
            return 5;
        });
        clear.run();
    }

    // ---- Thalven

    private static final BlockPos[] SANCT = new BlockPos[1];

    /** D. his sanctuary as the world makes it, his sleep, the three phases there, each technique, his release and his gift. */
    private static void fallen236(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                long t0 = System.nanoTime();
                BlockPos from = new BlockPos(x, y, z), at = dev.behemothmoon.thalven.Sanctuaires.pres(l, from, 8000);
                log("q236 sanctuary: " + at + (at == null ? "" : String.format(", %.0f blocks away", Math.sqrt(at.distSqr(from)))) + String.format(", found in %.0f ms", (System.nanoTime() - t0) / 1.0E6));
                SANCT[0] = at;
                if (at != null) {
                    sp(server).setInvulnerable(true);
                    look(server, new Vec3(at.getX() + 14.5, at.getY() + 9, at.getZ() + 44.5), new Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 19.5));
                }
            });
            return 700;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                BlockPos at = SANCT[0], stone = null;
                int chests = 0, looted = 0;
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-18, -64, -18), at.offset(18, 4, 24))) {
                    var st = l.getBlockState(q);
                    if (st.is(dev.behemothmoon.registry.ModBlocks.VEILLE_THALVEN.get())) {
                        stone = q.immutable();
                    }
                    if (l.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity e) {
                        chests++;
                        looted += e.saveWithoutMetadata().contains("LootTable") ? 1 : 0;
                    }
                }
                log("q236 natural sanctuary at " + at + ": stone " + stone + ", chests " + chests + " (loot " + looted + ")");
                if (stone == null) {
                    BlockPos f = new BlockPos(at.getX(), Mth.clamp(at.getY() - 30, 0, 36), at.getZ());
                    dev.behemothmoon.worldgen.SanctuaireTrait.batir(l, f, net.minecraft.util.RandomSource.create(5));
                    log("q236 built by hand");
                    stone = f;
                }
                SANCT[0] = stone;
                int top = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, stone.getX() + 3, stone.getZ() + 22), cam = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, stone.getX() + 9, stone.getZ() + 30);
                look(server, new Vec3(stone.getX() + 9.5, Math.max(top, cam) + 4, stone.getZ() + 30.5), new Vec3(stone.getX() + 0.5, top + 0.5, stone.getZ() + 19.5));
            });
            return 80;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_sanctuaire_surface"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(SANCT[0].getX() + 2.5, SANCT[0].getY() + 1.2, SANCT[0].getZ() + 13.5), new Vec3(SANCT[0].getX() + 0.5, SANCT[0].getY() + 3, SANCT[0].getZ() + 0.5)));
            return 140;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                home236 = Vec3.atBottomCenterOf(SANCT[0].above());
                for (var d : l.getEntitiesOfClass(dev.behemothmoon.creature.Thalven.class, new net.minecraft.world.phys.AABB(SANCT[0]).inflate(14))) {
                    q235[0] = d;
                    log("q236 asleep: thalven " + d.clip() + " at " + d.position() + ", mode " + d.mode() + ", hp " + d.getHealth() + ", light " + l.getMaxLocalRawBrightness(d.blockPosition().above()));
                }
            });
            return 5;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_thalven_sommeil"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, home236.add(-7, 1.5, 9), home236.add(0, 2, 0)));
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_thalven_sommeil_2"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                fighter(server);
                look(server, home236.add(2, 0.1, 7.6), home236.add(0, 2, 0));
            });
            return 1;
        });
        when("thalven_eveil", () -> at(0, "thalven.eveil", 1.0), 160);
        STEPS.add(mc2 -> 50);
        for (int ph = 0; ph < 3; ph++) {
            final int pp = ph;
            if (ph > 0) {
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        q235c(0).setHealth(q235c(0).getMaxHealth() * (pp == 1 ? 0.55F : 0.27F));
                        view(server, q235c(0), 9, 25, 0.1, 2);
                    });
                    return 1;
                });
                when("thalven_phase_" + (ph + 1), () -> at(0, pp == 1 ? "thalven.resonance" : "thalven.eclipse", 0.95), 200);
                STEPS.add(mc2 -> 30);
            }
            for (int k = 0; k < 8; k++) {
                final int kk = k;
                STEPS.add(mc2 -> {
                    sp(server).setHealth(20);
                    server.executeBlocking(() -> {
                        double r = kk % 3 == 0 ? 10.5 : kk % 3 == 1 ? 5 : 8, a = Math.toRadians(47 * kk + 30 * pp);
                        look(server, home236.add(Math.sin(a) * r, 0.1, Math.cos(a) * r), q235c(0).position().add(0, 2, 0));
                    });
                    return 26;
                });
                if (k % 3 == 1) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q236_thalven_p" + (pp + 1) + "_" + kk));
                }
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> log("q236 " + moves236(server.getLevel(Behemoon.LEVEL)) + String.format("tester at %.1f, drawn %d", q235c(0).distanceTo(sp(server)), dev.behemothmoon.client.fx.EclipseDeThalven.drawn())));
                    return 18;
                });
            }
        }
        Object[][] m = {{"balayage", 7.0, 40, .50}, {"remontee", 7.0, 50, .62}, {"faille", 9.0, 50, .84}, {"bond", 10.0, 35, 1.10}, {"geodes", 9.0, 30, 1.20}, {"rappel", 10.0, 20, 1.05}, {"egide", 7.0, 25, .55},
                {"croissant", 9.0, 40, .90}, {"croissant", 9.0, 40, 1.55}, {"constellation", 9.0, 35, 1.20}, {"charge", 10.0, 40, .72}, {"onde", 10.5, 15, 1.75}, {"onde", 10.5, 15, 3.10}};
        for (int i = 0; i < m.length; i++) {
            move236(server, (String) m[i][0], (double) m[i][1], (int) m[i][2], (double) m[i][3], "thalven_" + m[i][0] + (i > 0 && m[i][0].equals(m[i - 1][0]) ? "_2" : ""));
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var d = (dev.behemothmoon.creature.Duel) q235[0];
                d.teleportTo(home236.x, home236.y, home236.z);
                view(server, d, 7, 25, 0.1, 2);
                d.hurt(server.getLevel(Behemoon.LEVEL).damageSources().playerAttack(sp(server)), 100000);
            });
            return 1;
        });
        for (int i = 0; i < 5; i++) {
            final double t = new double[]{0.9, 2.1, 3.3, 4.6, 6.0}[i];
            when("thalven_liberation_" + i, () -> q235c(0) == null || q235c(0).isRemoved() || at(0, "thalven.liberation", t), 160);
        }
        STEPS.add(mc2 -> 120);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var box = new net.minecraft.world.phys.AABB(BlockPos.containing(home236)).inflate(14);
                for (var v : l.getEntitiesOfClass(dev.behemothmoon.creature.VoyageurLibere.class, box)) {
                    q235[1] = v;
                }
                log("q236 freed: traveller " + (q235[1] == null ? "missing" : q235c(1).clip() + " at " + q235c(1).position()) + ", loot " + l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).stream().map(i -> i.getItem().toString()).toList()
                        + ", xp orbs " + l.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).stream().mapToInt(o -> o.getValue()).sum());
                var ad = server.getAdvancements().getAdvancement(BehemothMoon.id("thalven"));
                log("q236 advancement " + (ad == null ? "missing" : sp(server).getAdvancements().getOrStartProgress(ad).isDone()) + ", stone " + l.getBlockState(SANCT[0]));
                if (q235[1] != null) {
                    view(server, q235c(1), 3.2, 25, 0.1, 1.2);
                }
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            if (q235[1] != null && mc2.level.getEntity(q235c(1).getId()) instanceof net.minecraft.world.entity.LivingEntity c) {
                log(String.format("q236 traveller's heading: server %.0f / %.0f / %.0f, client %.0f / %.0f / %.0f, tester at %.0f", q235c(1).getYRot(), q235c(1).yBodyRot, q235c(1).yHeadRot, c.getYRot(), c.yBodyRot, c.yHeadRot, q235c(1).yawTo(mc2.player.position())));
            }
            return shot(mc2, "scarlet_q236_voyageur");
        });
        for (int i = 0; i < 4; i++) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    if (q235[1] != null) {
                        log("q236 talk: " + q235c(1).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND) + ", astrolabes " + sp(server).getInventory().countItem(dev.behemothmoon.thalven.Astrolabe.OBJET.get()));
                    }
                });
                return 50;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.thalven.Astrolabe.OBJET.get()));
                p.setShiftKeyDown(true);
                p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
                p.setShiftKeyDown(false);
                BlockPos top = SANCT[0].offset(30, 0, 40);
                look(server, new Vec3(top.getX() + 0.5, p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, top.getX(), top.getZ()) + 1, top.getZ() + 0.5), Vec3.atCenterOf(SANCT[0]).add(0, 40, 0));
            });
            mc2.options.hideGui = false;
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
                p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
                log("q236 astrolabe: " + p.getMainHandItem().getTag() + ", effects " + p.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId() + " " + e.getDuration()).toList());
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            log("q236 cap: " + CapHud.cap());
            return shot(mc2, "scarlet_q236_astrolabe");
        });
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            server.executeBlocking(() -> look(server, new Vec3(x + 0.5, y + 1, z + 12.5), new Vec3(x + 0.5, y + 1, z + 0.5)));
            return 100;
        });
        clear.run();
    }

    // ---- the People of the Crescent

    private static net.minecraft.world.entity.npc.Villager v236(int i) {
        return q235[i] instanceof net.minecraft.world.entity.npc.Villager v ? v : null;
    }

    private static void counter236(MinecraftServer server, int i, String name, int[] tabs, String press) {
        STEPS.add(mc2 -> {
            keepScreen = true;
            server.executeBlocking(() -> {
                var v = v236(i);
                if (v != null) {
                    v.setNoAi(true);
                    view(server, v, 2.4, 0, 0.1, 1.2);
                }
            });
            return 25;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                if (v236(i) != null) {
                    log("q236 counter " + name + ": " + v236(i).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND) + ", offers " + v236(i).getOffers().size() + ", level " + v236(i).getVillagerData().getLevel());
                }
            });
            return 25;
        });
        for (int t : tabs) {
            STEPS.add(mc2 -> {
                if (mc2.screen instanceof dev.behemothmoon.croissant.ComptoirEscale c) {
                    c.onglet(t);
                }
                return 12;
            });
            STEPS.add(mc2 -> {
                var e = dev.behemothmoon.croissant.ComptoirEscale.etat();
                log("q236 screen " + name + " tab " + t + ": " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()) + (e == null ? ", no state" : ", note \"" + e.note().getString() + "\", grand " + e.grand() + ", "
                        + e.lignes().stream().filter(l -> l.onglet() == t).map(l -> l.id() + (l.possible() ? "+" : "-")).toList()));
                return shot(mc2, "scarlet_q236_comptoir_" + name + "_" + t);
            });
        }
        if (press != null) {
            STEPS.add(mc2 -> {
                if (mc2.screen instanceof dev.behemothmoon.croissant.ComptoirEscale c) {
                    c.presser(press);
                }
                return 40;
            });
            STEPS.add(mc2 -> {
                var e = dev.behemothmoon.croissant.ComptoirEscale.etat();
                log("q236 pressed " + press + ": " + (e == null ? "no state" : e.note().getString()) + ", cap " + CapHud.cap());
                return shot(mc2, "scarlet_q236_comptoir_" + name + "_fait");
            });
        }
        STEPS.add(mc2 -> {
            keepScreen = false;
            mc2.setScreen(null);
            server.executeBlocking(() -> {
                sp(server).closeContainer();
                if (v236(i) != null) {
                    v236(i).setNoAi(false);
                }
            });
            return 10;
        });
    }

    private static void posts236(MinecraftServer server, String id, int px, int py, int pz) {
        var l = server.getLevel(Behemoon.LEVEL);
        var st = dev.behemothmoon.croissant.EscalePostes.bloc(id).defaultBlockState();
        for (var pr : st.getProperties()) {
            if (pr instanceof net.minecraft.world.level.block.state.properties.DirectionProperty d) {
                st = st.setValue(d, net.minecraft.core.Direction.SOUTH);
            }
        }
        BlockPos at = new BlockPos(px, py, pz);
        l.setBlock(at, st, 3);
        st.getBlock().setPlacedBy(l, at, st, sp(server), net.minecraft.world.item.ItemStack.EMPTY);
    }

    /** E. the People of the Crescent: the egg, the posts taken, the trades and the counters, gestures, sleep, a birth, the Grand Masters. */
    private static void stopover236(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                look(server, new Vec3(x + 0.5, y, z + 9.5), new Vec3(x + 0.5, y + 1, z + 0.5));
                String[] ids = {"table_des_cartes", "marmite_des_escales", "table_du_voilier", "etendoir_du_croissant", "treuil_du_croissant", "table_des_ballots"};
                for (int i = 0; i < 6; i++) {
                    posts236(server, ids[i], x - 12 + 4 * i, y, z - 3);
                }
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.croissant.Escales.OEUF.get(), 16));
                for (int i = 0; i < 4; i++) {
                    BlockPos f = new BlockPos(x - 11 + 4 * i, y - 1, z);
                    dev.behemothmoon.croissant.Escales.OEUF.get().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(f).add(0, 0.5, 0), net.minecraft.core.Direction.UP, f, false)));
                }
                int i = 0;
                for (var v : l.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(20))) {
                    if (i < 4) {
                        q235[i++] = v;
                    }
                }
                log("q236 crescent born: " + i);
            });
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_croissant_postes"));
        STEPS.add(mc2 -> 500);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                java.util.Map<Object, Object> by = new java.util.HashMap<>();
                for (int i = 0; i < 4; i++) {
                    var v = v236(i);
                    if (v != null) {
                        var m = dev.behemothmoon.croissant.Escales.metier(v);
                        by.put(m == null ? "none" + i : m, v);
                        log(String.format("q236 crescent %d: outfit %d, trade %s, name \"%s\", height %.2f, at %s, gesture %s, activity %s", i, dev.behemothmoon.croissant.Escales.variante(v), m, v.getDisplayName().getString(), v.getBbHeight(),
                                v.blockPosition().toShortString(), dev.behemothmoon.croissant.EscaleGestes.etat(v), v.getBrain().getActiveNonCoreActivity().orElse(null)));
                    }
                }
                // (in order: cartographer, steward, sailmaker, the one without a trade)
                int i = 0;
                for (var m : dev.behemothmoon.croissant.Escales.Metier.values()) {
                    q235[i++] = by.remove(m);
                }
                q235[3] = by.isEmpty() ? null : by.values().iterator().next();
            });
            return 5;
        });
        for (int i = 0; i < 4; i++) {
            final int ii = i;
            STEPS.add(mc2 -> {
                if (v236(ii) != null) {
                    view(server, v236(ii), 3.4, 28, 0.1, 1.1);
                }
                return 16;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> log("q236 villager " + ii + ": " + (v236(ii) == null ? "missing" : dev.behemothmoon.croissant.EscaleGestes.etat(v236(ii)))));
                return shot(mc2, "scarlet_q236_croissant_" + ii);
            });
        }
        // every gesture, asked of the first of them
        String[] g = {"saluer", "donner", "charger", "sangler", "tracer", "observer", "viser", "suspendre", "mijoter", "servir", "coudre", "hisser", "guider"};
        for (int k = 0; k < g.length; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var v = v236(kk % 3);
                    if (v != null) {
                        v.setNoAi(false);
                        dev.behemothmoon.croissant.EscaleGestes.jouer(v, g[kk]);
                        view(server, v, 2.9, 24, 0.1, 1.1);
                    }
                });
                return 26;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q236_geste_" + g[kk]));
        }
        counter236(server, 0, "cartographe", new int[]{0, 1, 2}, "val");
        counter236(server, 1, "intendante", new int[]{0, 1, 2}, "pain_des_embruns");
        counter236(server, 2, "voilier", new int[]{0, 1, 2}, null);
        // masters all three; the bundle; the last page open
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                for (int i = 0; i < 3; i++) {
                    if (v236(i) != null) {
                        v236(i).setVillagerData(v236(i).getVillagerData().setLevel(5));
                        v236(i).setVillagerXp(250);
                        var all = new net.minecraft.world.item.trading.MerchantOffers();
                        for (int lv = 1; lv <= 5; lv++) {
                            v236(i).setVillagerData(v236(i).getVillagerData().setLevel(lv));
                            v236(i).setOffers(null);
                            all.addAll(v236(i).getOffers());
                        }
                        v236(i).setOffers(all);
                    }
                }
                BlockPos t = new BlockPos(x + 8, y, z - 3);
                look(server, new Vec3(x + 8.5, y, z + 1.5), Vec3.atCenterOf(t));
                sp(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                l.getBlockState(t).use(l, sp(server), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(t), net.minecraft.core.Direction.UP, t, false));
                StringBuilder b = new StringBuilder("q236 grand masters:");
                for (int i = 0; i < 3; i++) {
                    b.append(" ").append(v236(i) != null && dev.behemothmoon.croissant.Escales.grand(v236(i)));
                }
                log(b.toString());
            });
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_ballot"));
        counter236(server, 0, "maitre_cartographe", new int[]{0, 2}, "atlas");
        counter236(server, 1, "maitre_intendante", new int[]{0, 2}, "reserver");
        counter236(server, 2, "maitre_voilier", new int[]{0, 2}, null);
        // the charts, in hand
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q236 inventory: " + sp(server).getInventory().items.stream().filter(i -> !i.isEmpty()).map(Object::toString).toList());
                ServerPlayer p = sp(server);
                for (int i = 0; i < p.getInventory().items.size(); i++) {
                    if (p.getInventory().items.get(i).is(net.minecraft.world.item.Items.FILLED_MAP)) {
                        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, p.getInventory().items.get(i).copy());
                    }
                }
                look(server, new Vec3(x + 0.5, y, z + 12.5), new Vec3(x + 0.5, y + 0.2, z + 9.5));
            });
            mc2.options.hideGui = false;
            return 80;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_carte_en_main"));
        // each chart unrolled
        for (var so : dev.behemothmoon.croissant.EscaleObjets.Sorte.values()) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.croissant.EscaleObjets.CARTES.get(so).get()));
                    p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
                });
                return 140;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    log("q236 chart " + so + ": hand " + p.getMainHandItem() + " " + p.getMainHandItem().getTag());
                    for (int i = p.getInventory().items.size() - 1; i > 0 && !p.getMainHandItem().is(net.minecraft.world.item.Items.FILLED_MAP); i--) {
                        if (p.getInventory().items.get(i).is(net.minecraft.world.item.Items.FILLED_MAP)) {
                            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, p.getInventory().items.get(i).copy());
                        }
                    }
                });
                return 20;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q236_carte_" + so.name().toLowerCase(java.util.Locale.ROOT)));
        }
        // a boat on a pool, mended and moored
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            server.executeBlocking(() -> {
                command(server, String.format("fill %d %d %d %d %d %d minecraft:water", x - 6, y - 1, z + 14, x + 6, y - 1, z + 24));
                command(server, String.format("summon behemothmoon:boat %d %d %d", x, y, z + 18));
                log("q236 boat summoned: " + server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(net.minecraft.world.entity.vehicle.Boat.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z + 18)).inflate(8)).size());
            });
            return 40;
        });
        counter236(server, 2, "voilier_barque", new int[]{1}, "radoub");
        counter236(server, 2, "voilier_amarre", new int[]{1}, "amarre");
        // a child, and the night
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                for (int i = 0; i < 5; i++) {
                    command(server, String.format("setblock %d %d %d minecraft:red_bed[facing=south,part=foot]", x - 8 + 3 * i, y, z + 4));
                    command(server, String.format("setblock %d %d %d minecraft:red_bed[facing=south,part=head]", x - 8 + 3 * i, y, z + 5));
                }
                var child = net.minecraft.world.entity.EntityType.VILLAGER.create(l);
                dev.behemothmoon.croissant.Escales.heriter(v236(0), v236(1), child);
                child.setAge(-20000);
                child.moveTo(x + 0.5, y, z + 1.5, 0, 0);
                l.addFreshEntity(child);
                q235[4] = child;
                log("q236 child: outfit " + dev.behemothmoon.croissant.Escales.variante(child) + ", height " + child.getBbHeight());
                view(server, child, 2.4, 20, 0.1, 0.6);
            });
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_croissant_enfant"));
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 13500));
        STEPS.add(mc2 -> 700);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                for (int i = 0; i < 5; i++) {
                    if (v236(i) != null) {
                        log("q236 night " + i + ": sleeping " + v236(i).isSleeping() + ", at " + v236(i).blockPosition().toShortString() + ", bed " + v236(i).getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME).map(h -> h.pos().toShortString()).orElse("none")
                                + ", gesture " + dev.behemothmoon.croissant.EscaleGestes.etat(v236(i)) + ", activity " + v236(i).getBrain().getActiveNonCoreActivity().orElse(null) + ", going " + v236(i).getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET).map(w -> w.getTarget().currentBlockPosition().toShortString()).orElse("nowhere"));
                    }
                }
                look(server, new Vec3(x + 0.5, y + 3.5, z + 10.5), new Vec3(x - 1.5, y, z + 4.5));
            });
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_croissant_nuit"));
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 300));
        clear.run();
    }

    // ------------------------------------------------------------------ v2.37.0: the bosses' heritages

    /** A mouse button, by the game's own way in. */
    private static void mouse238(int button, int action) {
        Minecraft mc = Minecraft.getInstance();
        try {
            for (var m : net.minecraft.client.MouseHandler.class.getDeclaredMethods()) {
                if (java.util.Arrays.equals(m.getParameterTypes(), new Class<?>[]{long.class, int.class, int.class, int.class})) {
                    m.setAccessible(true);
                    m.invoke(mc.mouseHandler, mc.getWindow().getWindow(), button, action, 0);
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            log("q238 the mouse: " + e);
        }
    }

    private static net.minecraft.world.item.ItemStack it238(String id) {
        return id.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(dev.behemothmoon.heritage.Heritages.objet(id));
    }

    private static void dress238(net.minecraft.world.entity.LivingEntity e, String suit) {
        e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, suit.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : it238(suit + "_helmet"));
        e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, suit.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : it238(suit + "_chestplate"));
        e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, suit.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : it238(suit + "_leggings"));
        e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, suit.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : it238(suit + "_boots"));
    }

    private static void camera238(net.minecraft.client.CameraType t) {
        STEPS.add(mc2 -> {
            mc2.options.setCameraType(t);
            return 4;
        });
    }

    private static final java.util.List<net.minecraft.world.entity.LivingEntity> FOES238 = new java.util.ArrayList<>();
    /** Seen from the side: where the eye is, from the player's place (null: his own camera). */
    private static Vec3 eye238;

    private static void side238(MinecraftServer server, int x, int y, int z) {
        Vec3 e = eye238;
        STEPS.add(mc2 -> {
            if (e == null) {
                mc2.setCameraEntity(mc2.player);
                return 2;
            }
            int[] id = {0};
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var s = new net.minecraft.world.entity.decoration.ArmorStand(l, x + 0.5 + e.x, y + e.y, z + 0.5 + e.z);
                s.setInvisible(true);
                s.setNoGravity(true);
                Vec3 d = new Vec3(x + 0.5, y + 1.2, z + 0.5 + e.z).subtract(s.position().add(0, s.getEyeHeight(), 0));
                s.moveTo(s.getX(), s.getY(), s.getZ(), (float) (Math.atan2(d.z, d.x) * 180 / Math.PI) - 90, (float) -(Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI));
                s.setYHeadRot(s.getYRot());
                l.addFreshEntity(s);
                id[0] = s.getId();
                FOES238.add(s);
            });
            q235[39] = id;
            return 10;
        });
        if (e != null) {
            STEPS.add(mc2 -> {
                var s = mc2.level.getEntity(((int[]) q235[39])[0]);
                if (s != null) {
                    mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                    mc2.setCameraEntity(s);
                }
                return 3;
            });
        }
    }

    /** One gesture: the thing in the hand (and in the other), foes before the player, the right button held so long, a picture on the way, then what it did. */
    private static void power238(MinecraftServer server, int x, int y, int z, String name, String main, String off, String suit, double[][] foes, boolean sneak, int hold, int[] shots, boolean ai) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                FOES238.forEach(net.minecraft.world.entity.Entity::discard);
                FOES238.clear();
                ServerPlayer p = sp(server);
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.35, z + 10.5));
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.getAbilities().flying = false;
                p.getAbilities().mayfly = false;
                p.onUpdateAbilities();
                p.setInvulnerable(true);
                p.removeAllEffects();
                for (var g : dev.behemothmoon.heritage.Pouvoirs.Geste.values()) {
                    p.getCooldowns().removeCooldown(dev.behemothmoon.heritage.Heritages.objet(g.objet));
                }
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238(main));
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, it238(off));
                dress238(p, suit);
                for (double[] f : foes) {
                    FOES238.add(foe(l, net.minecraft.world.entity.EntityType.HUSK, x + 0.5 + f[0], y, z + 0.5 + f[1], 2000, ai));
                }
            });
            mc2.options.keyShift.setDown(sneak);
            return 24;
        });
        side238(server, x, y, z);
        long[] t0 = {0};
        STEPS.add(mc2 -> {
            t0[0] = mc2.level.getGameTime();
            mouse238(1, 1);
            if (hold == 0) {
                return 1;
            }
            return 1;
        });
        boolean[] up = {false};
        for (int k = 0; k <= shots.length; k++) {
            int at = k < shots.length ? shots[k] : Math.max(hold, 60);
            final int kk = k;
            STEPS.add(mc2 -> {
                long t = mc2.level.getGameTime() - t0[0];
                if (!up[0] && t >= Math.max(1, hold)) {
                    mouse238(1, 0);
                    up[0] = true;
                }
                if (t < at) {
                    index--;
                    polling = true;
                    return 0;
                }
                if (kk == shots.length) {
                    return 1;
                }
                log("q238 " + name + " at " + t + " ticks: light " + HeritageClient.traits + ", using " + mc2.player.isUsingItem());
                return shot(mc2, "scarlet_q238_" + name + (shots.length > 1 ? "_" + (kk + 1) : ""));
            });
        }
        STEPS.add(mc2 -> {
            mc2.options.keyShift.setDown(false);
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                StringBuilder b = new StringBuilder("q238 " + name + ": lost");
                for (var f : FOES238) {
                    b.append(f instanceof net.minecraft.world.entity.decoration.ArmorStand ? "" : String.format(" %.0f", 2000 - f.getHealth()));
                }
                b.append(String.format("; recharge of main %.2f, off %.2f; wear %d, absorption %.0f", p.getCooldowns().getCooldownPercent(p.getMainHandItem().getItem(), 0), p.getCooldowns().getCooldownPercent(p.getOffhandItem().getItem(), 0),
                        p.getMainHandItem().getDamageValue() + p.getOffhandItem().getDamageValue(), p.getAbsorptionAmount()));
                log(b.toString());
            });
            return 2;
        });
    }

    // ------------------------------------------------------------------ v2.38.0

    private static void say239(MinecraftServer server, java.util.function.Consumer<ServerPlayer> what, int wait) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> what.accept(sp(server)));
            return wait;
        });
    }

    private static dev.behemothmoon.creature.ChefDesLegions chef239(MinecraftServer server, int x, int y, int z) {
        var l = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.ChefDesLegions.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30));
        return l.isEmpty() ? null : l.get(0);
    }

    private static void survive239(ServerPlayer p) {
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getAbilities().flying = false;
        p.getAbilities().mayfly = false;
        p.onUpdateAbilities();
        p.setInvulnerable(true);
        p.removeAllEffects();
    }

    /** Another player, without a screen: put in the world as the game's own tests do. */
    private static ServerPlayer second245(MinecraftServer server, net.minecraft.server.level.ServerLevel w, Vec3 at, String name) {
        ServerPlayer q = new ServerPlayer(server, w, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(name.getBytes()), name));
        var c = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new io.netty.channel.embedded.EmbeddedChannel(c);
        ch.attr(net.minecraft.network.Connection.ATTRIBUTE_PROTOCOL).set(net.minecraft.network.ConnectionProtocol.PLAY);
        server.getPlayerList().placeNewPlayer(c, q);
        q.setGameMode(net.minecraft.world.level.GameType.CREATIVE); // (allowed through, as a builder is)
        dev.behemothmoon.world.BifrostTravel.carry(q, w, at, 0, 0);
        q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        q.setInvulnerable(true);
        return q;
    }

    /** v2.42.0: a round over steps, slabs, stairs, sand and through a door (q245a); the memory of the stone in Nightmare, a full bag, a second player (q245b); the moon's bar (q245c). */
    private static void soir245(MinecraftServer server, int x, int y, int z, String part) {
        STEPS.add(mc2 -> {
            mc2.options.hideGui = false;
            return 2;
        });
        final int fy = y - 1;
        var L = Behemoon.LEVEL;
        if (part.startsWith("q245a")) {
            BlockPos a = new BlockPos(x, fy, z);
            java.util.Map<java.util.UUID, java.util.Set<Integer>> vus = new java.util.HashMap<>();
            java.util.List<BlockPos> way = new java.util.ArrayList<>();
            say239(server, p -> {
                var w = server.getLevel(L);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.getInventory().clearContent();
                var S = net.minecraft.world.level.block.Blocks.SAND.defaultBlockState();
                for (BlockPos q : BlockPos.betweenClosed(x - 12, fy - 3, z - 8, x + 44, fy + 14, z + 26)) {
                    w.setBlock(q, q.getY() <= fy ? net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
                w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
                // along x, seven wide: up four steps of sand, down; a stair and slabs; a wall with a door
                java.util.function.BiConsumer<Integer, Integer> pile = (dx, h) -> {
                    for (int dz = -3; dz <= 3; dz++) {
                        for (int k = 1; k <= h; k++) {
                            w.setBlock(new BlockPos(x + dx, fy + k, z + dz), k == h ? S : net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState(), 2);
                        }
                        if ((dx + dz) % 2 == 0) {
                            w.setBlock(new BlockPos(x + dx, fy + h + 1, z + dz), net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState(), 2);
                        }
                    }
                };
                int[] h = {1, 1, 2, 2, 3, 3, 4, 4, 4, 3, 2, 2, 1, 1};
                for (int i = 0; i < h.length; i++) {
                    pile.accept(5 + i, h[i]);
                }
                for (int dz = -3; dz <= 3; dz++) {
                    for (int i = 0; i < 3; i++) {
                        w.setBlock(new BlockPos(x + 22 + i, fy + 1 + i, z + dz), net.minecraft.world.level.block.Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.EAST), 2);
                        for (int k = 1; k <= i; k++) {
                            w.setBlock(new BlockPos(x + 22 + i, fy + k, z + dz), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        }
                    }
                    for (int i = 0; i < 4; i++) { // then down by half blocks
                        w.setBlock(new BlockPos(x + 25 + i * 2, fy + 1 + (5 - 2 * i + 1) / 2 - 1 + (i == 3 ? 0 : 0), z + dz), net.minecraft.world.level.block.Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
                        for (int k = 1; k < 1 + (5 - 2 * i + 1) / 2 - 1; k++) {
                            w.setBlock(new BlockPos(x + 25 + i * 2, fy + k, z + dz), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2);
                            w.setBlock(new BlockPos(x + 26 + i * 2, fy + k, z + dz), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        }
                    }
                }
                if (part.endsWith("p")) { // a wall right across, one door
                    for (int dz = -8; dz <= 26; dz++) {
                        for (int k = 1; k <= 4; k++) {
                            w.setBlock(new BlockPos(x + 36, fy + k, z + dz), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2);
                        }
                    }
                    var d = net.minecraft.world.level.block.Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.EAST);
                    w.setBlock(new BlockPos(x + 36, fy + 1, z), d, 3);
                    w.setBlock(new BlockPos(x + 36, fy + 2, z), d.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
                }
                w.setBlock(a, dev.behemothmoon.registry.ModBlocks.RONDE_LEGION.get().defaultBlockState().setValue(dev.behemothmoon.ronde.PierreDeRonde.FACING, net.minecraft.core.Direction.EAST), 3);
                var e = (dev.behemothmoon.ronde.PierreDeRonde.Entite) w.getBlockEntity(a);
                var t = e.saveWithFullMetadata();
                t.putIntArray("Nombre", part.endsWith("p") ? new int[]{3, 0, 1, 0, 0, 0, 0, 0, 0} : new int[]{2, 2, 0, 0, 0, 1, 0, 0, 1});
                t.putInt("Mode", 2);
                t.putBoolean("Colonne", true);
                var l = new net.minecraft.nbt.ListTag();
                java.util.List<int[]> flat = new java.util.ArrayList<>();
                for (int dx = 2; dx <= 40; dx += 4) {
                    flat.add(new int[]{dx, 0});
                }
                if (!part.endsWith("p")) {
                    for (int dz = 6; dz <= 14; dz += 4) {
                        flat.add(new int[]{41, dz});
                    }
                    for (int dx = 37; dx >= 1; dx -= 4) {
                        flat.add(new int[]{dx, 14});
                    }
                    flat.add(new int[]{0, 9});
                    flat.add(new int[]{0, 4});
                }
                for (int[] q : flat) {
                    int top = w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x + q[0], z + q[1]);
                    way.add(new BlockPos(x + q[0], top, z + q[1]));
                    l.add(net.minecraft.nbt.NbtUtils.writeBlockPos(new BlockPos(q[0], top - fy, q[1])));
                }
                t.put("Chemin", l);
                e.load(t);
                look(server, new Vec3(x + 18.5, y + 12, z - 16), new Vec3(x + 20.5, y + 1, z + 5));
            }, 40);
            for (int i = 0; i < 60; i++) {
                final int k = i;
                say239(server, p -> {
                    var w = server.getLevel(L);
                    var e = (dev.behemothmoon.ronde.PierreDeRonde.Entite) w.getBlockEntity(a);
                    StringBuilder b = new StringBuilder();
                    for (java.util.UUID u : e.soldats()) {
                        if (w.getEntity(u) instanceof dev.behemothmoon.creature.BehemoonCreature m) {
                            for (int q = 0; q < way.size(); q++) {
                                if (m.distanceToSqr(Vec3.atBottomCenterOf(way.get(q))) < 9) {
                                    vus.computeIfAbsent(u, o -> new java.util.TreeSet<>()).add(q + 1);
                                }
                            }
                            b.append(String.format(" %s#%d(%.0f %.1f %.0f)", m.baseSpecies().id.split("_")[0], m.rang, m.getX() - x, m.getY() - fy - 1, m.getZ() - z));
                        }
                    }
                    if (k % 6 == 5) {
                        log("q245 " + (k + 1) * 2 + " s:" + b);
                    }
                    if (k == 59) {
                        for (java.util.UUID u : e.soldats()) {
                            log("q245 seen by " + (w.getEntity(u) instanceof dev.behemothmoon.creature.BehemoonCreature m ? m.baseSpecies().id : "?") + ": " + vus.getOrDefault(u, java.util.Set.of()).size() + " points of " + way.size() + " " + vus.get(u));
                        }
                    }
                }, 40);
                if (k == 8 || k == 16) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q245_marches_" + k));
                }
            }
        }
        if (part.startsWith("q245b")) {
            BlockPos statue = new BlockPos(x, y, z + 14);
            ServerPlayer[] deux = new ServerPlayer[1];
            java.util.function.BiConsumer<String, ServerPlayer> bag = (s, p) -> log("q245 " + s + ", " + p.getGameProfile().getName() + ": " + p.getInventory().items.stream().filter(i -> !i.isEmpty() && !i.is(net.minecraft.world.item.Items.DIRT)).toList() + ", dirt " + p.getInventory().countItem(net.minecraft.world.item.Items.DIRT)
                    + ", in " + p.level().dimension().location().getPath() + " at " + p.blockPosition().toShortString());
            say239(server, p -> {
                survive239(p);
                p.getInventory().clearContent();
                look(server, new Vec3(x + 0.5, y, z + 4.5), new Vec3(x + 0.5, y + 2, z + 12));
                for (int i = 0; i < 36; i++) {
                    p.getInventory().items.set(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64));
                }
                deux[0] = second245(server, server.getLevel(L), new Vec3(x + 2.5, y, z + 4.5), "Compagnon");
                deux[0].getInventory().clearContent();
                var w = server.getLevel(L);
                for (BlockPos q : BlockPos.betweenClosed(statue.offset(-6, -1, -6), statue.offset(6, 9, 8))) {
                    w.setBlock(q, q.getY() < statue.getY() ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
                var avant = p.getMainHandItem().copy();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModItems.STATUE_KHAR_ZUUL.get()));
                var r = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(statue), net.minecraft.core.Direction.UP, statue.below(), false)));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, avant);
                log("q245 statue: " + r + ", " + w.getBlockState(statue));
                dev.behemothmoon.kharzuul.Revanche.demander(p, statue);
            }, 60);
            STEPS.add(mc2 -> {
                log("q245 screen: " + mc2.screen);
                RevancheEcran.montrerNiveaux();
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q245_niveaux"));
            STEPS.add(mc2 -> {
                log("q245 screen: " + mc2.screen);
                RevancheEcran.choisirNiveau(2);
                return 30;
            });
            say239(server, p -> {
                try {
                    var m = dev.behemothmoon.kharzuul.Revanche.class.getDeclaredMethod("repondre", ServerPlayer.class, dev.behemothmoon.kharzuul.Revanche.Choix.class);
                    m.setAccessible(true);
                    m.invoke(null, deux[0], new dev.behemothmoon.kharzuul.Revanche.Choix(dev.behemothmoon.kharzuul.Revanche.Choix.OUI, statue, (byte) 0));
                } catch (ReflectiveOperationException e) {
                    log("q245 " + e);
                }
            }, 320);
            java.util.function.Function<ServerPlayer, dev.behemothmoon.kharzuul.KharZuul> roi = p -> p.serverLevel().getEntitiesOfClass(dev.behemothmoon.kharzuul.KharZuul.class, p.getBoundingBox().inflate(300)).stream().findFirst().orElse(null);
            say239(server, p -> {
                bag.accept("in the small room", p);
                bag.accept("in the small room", deux[0]);
            }, 60);
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                return 2;
            });
            say239(server, p -> { // to the edge of the arena, all lands loaded on the way
                p.connection.teleport(p.getX(), p.getY(), Math.round(p.getZ() / 512) * 512 + 0.5 - 60, 0, 0);
            }, 100);
            say239(server, p -> p.connection.teleport(p.getX(), p.getY(), p.getZ() + 26, 0, 0), 340);
            say239(server, p -> {
                var k = roi.apply(p);
                log("q245 seventeen seconds in the arena, untouched: " + (k == null ? "no one" : "seated " + k.assis() + ", " + k.etat()) + ", at " + (k == null ? "" : String.format("%.0f", k.distanceTo(p))) + " blocks");
            }, 4);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q245_attente"));
            say239(server, p -> { // back to the corridor and again to him: nothing holds him
                p.connection.teleport(p.getX(), p.getY(), p.getZ() - 40, 180, 0);
            }, 40);
            say239(server, p -> {
                log("q245 back in the corridor: " + p.blockPosition().toShortString());
                var k = roi.apply(p);
                p.connection.teleport(k.getX(), k.getY(), k.getZ() - 9, 0, -20);
            }, 30);
            say239(server, p -> log("q245 touched: " + p.interactOn(roi.apply(p), net.minecraft.world.InteractionHand.MAIN_HAND)), 260);
            say239(server, p -> log("q245 thirteen seconds later: " + roi.apply(p).etat() + ", seated " + roi.apply(p).assis()), 60);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q245_combat"));
            say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon kharzuul vaincre"), 700);
            say239(server, p -> {
                bag.accept("just after he has left", p);
                bag.accept("just after he has left", deux[0]);
            }, 420);
            say239(server, p -> {
                bag.accept("home", p);
                bag.accept("home", deux[0]);
                log("q245 by the statue: " + server.getLevel(L).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(statue).inflate(9)).stream().map(i -> i.getItem() + " at " + i.blockPosition().subtract(statue).toShortString()).toList());
            }, 4);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q245_statue"));
            say239(server, p -> {
                for (int i = 9; i < 36; i++) {
                    p.getInventory().items.set(i, net.minecraft.world.item.ItemStack.EMPTY);
                }
                server.getLevel(L).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(statue).inflate(9)).stream().findFirst().ifPresent(i -> p.connection.teleport(i.getX(), i.getY(), i.getZ(), 0, 0));
            }, 30);
            say239(server, p -> {
                bag.accept("picked up", p);
                server.getPlayerList().remove(deux[0]);
            }, 4);
        }
        if (part.startsWith("q245c")) {
            say239(server, p -> {
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var o = server.overworld();
                BlockPos s = o.getSharedSpawnPos();
                server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(true, server);
                dev.behemothmoon.world.BifrostTravel.carry(p, o, new Vec3(s.getX() + 0.5, o.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, s.getX(), s.getZ()) + 1, s.getZ() + 0.5), 0, -10);
            }, 200);
            for (int i = 0; i < 9; i++) {
                final int k = i;
                say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon vesh " + (k == 0 ? "ce_soir" : "avancer")), k == 0 ? 40 : 60);
                if (k == 0) {
                    say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "time add 1080"), 900);
                }
                STEPS.add(mc2 -> shot(mc2, "scarlet_q245_barre_" + k));
                say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon vesh etat"), 100);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q245_barre_" + k + "b"));
            }
        }
    }

    /** v2.43.0: the links with the other mods, with those mods (q246a what they have read, the pieces, the crops and the bees in sight, the gems found; q246b the pages of JEI). */
    /** v2.44.0: the scouts' blades (a round, a foe, the round again); then what melts the worlds together. */
    private static void fusions247(MinecraftServer server, int x, int y, int z, String part) {
        STEPS.add(mc2 -> {
            mc2.options.hideGui = false;
            return 2;
        });
        final int fy = y - 1;
        var L = Behemoon.LEVEL;
        if (part.startsWith("q247a")) {
            java.util.Map<Integer, String> avant = new java.util.TreeMap<>();
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            java.util.function.Supplier<java.util.List<dev.behemothmoon.creature.BehemoonCreature>> elles = () -> server.getLevel(L).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                    new net.minecraft.world.phys.AABB(x - 60, y - 20, z - 60, x + 60, y + 30, z + 60), c -> c.baseSpecies().id.equals("garde_eclaireuse"));
            java.util.function.Consumer<String> dire = quand -> {
                for (var c : elles.get()) {
                    if (!c.clip().equals(avant.put(c.getId(), c.clip()))) {
                        log("q247 " + quand + " scout " + c.getId() + ": " + c.clip() + " v " + String.format("%.3f", c.getDeltaMovement().horizontalDistance()) + " foe " + (c.getTarget() == null ? "none" : c.getTarget().getType().toShortString()));
                    }
                }
            };
            say239(server, p -> {
                var w = server.getLevel(L);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.getInventory().clearContent();
                w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
                for (BlockPos q : BlockPos.betweenClosed(x - 14, fy - 2, z - 8, x + 30, fy + 10, z + 16)) {
                    w.setBlock(q, q.getY() <= fy ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
                BlockPos a = new BlockPos(x - 8, fy, z + 5);
                w.setBlock(a, dev.behemothmoon.registry.ModBlocks.RONDE_VAL.get().defaultBlockState().setValue(dev.behemothmoon.ronde.PierreDeRonde.FACING, net.minecraft.core.Direction.EAST), 3);
                var e = (dev.behemothmoon.ronde.PierreDeRonde.Entite) w.getBlockEntity(a);
                var t = e.saveWithFullMetadata();
                t.putIntArray("Nombre", new int[]{0, 0, 0, 0, 0, 3, 0, 0, 0});
                t.putInt("Mode", 2);
                t.putBoolean("Colonne", true);
                var l = new net.minecraft.nbt.ListTag();
                for (int[] q : new int[][]{{3, 0}, {8, 0}, {13, 0}, {18, 0}, {23, 0}, {28, 0}, {28, 6}, {22, 6}, {16, 6}, {10, 6}, {4, 6}}) {
                    l.add(net.minecraft.nbt.NbtUtils.writeBlockPos(new BlockPos(q[0], 1, q[1])));
                }
                t.put("Chemin", l);
                e.load(t);
                look(server, new Vec3(x + 0.5, y + 0.4, z - 0.5), new Vec3(x + 1.5, y + 1.0, z + 5));
            }, 40);
            for (int i = 0; i < 14; i++) {
                final int k = i;
                say239(server, p -> dire.accept("on the round"), 6);
                if (i % 2 == 1) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q247_ronde_" + k));
                }
            }
            say239(server, p -> { // close by, beside the first
                var l = elles.get();
                if (!l.isEmpty()) {
                    var c = l.get(0);
                    var v = c.getLookAngle();
                    look(server, c.position().add(v.x * 2.2 + 1.6 * v.z, 0.2, v.z * 2.2 - 1.6 * v.x), c.position().add(0, 0.95, 0));
                }
            }, 4);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q247_pres"));
            say239(server, p -> { // from behind
                var l = elles.get();
                if (!l.isEmpty()) {
                    var c = l.get(l.size() - 1);
                    var v = c.getLookAngle();
                    look(server, c.position().add(-v.x * 2.2 - 1.2 * v.z, 0.3, -v.z * 2.2 + 1.2 * v.x), c.position().add(0, 0.95, 0));
                }
            }, 3);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q247_dos"));
            say239(server, p -> { // a foe
                var w = server.getLevel(L);
                var c = elles.get().isEmpty() ? null : elles.get().get(0);
                Vec3 at = c == null ? new Vec3(x + 6.5, y, z + 5.5) : c.position().add(c.getLookAngle().multiply(1, 0, 1).normalize().scale(8));
                for (int i = 0; i < 2; i++) {
                    var m = (net.minecraft.world.entity.Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id("legionnaire_de_ligne")).create(w);
                    m.moveTo(at.x, y, at.z + i * 1.5, 180, 0);
                    m.finalizeSpawn(w, w.getCurrentDifficultyAt(m.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
                    w.addFreshEntity(m);
                }
                look(server, at.add(0, 2.2, -7), at.add(0, 0.5, 0));
            }, 2);
            for (int i = 0; i < 60; i++) {
                final int k = i;
                say239(server, p -> {
                    dire.accept("with a foe");
                    if (k == 45) {
                        server.getLevel(L).getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(60), dev.behemothmoon.creature.LegionBrain::legion).forEach(net.minecraft.world.entity.Entity::discard);
                        log("q247 the foes are gone");
                    }
                    if (k < 45 && k % 8 == 0 && !elles.get().isEmpty()) {
                        Vec3 at = elles.get().get(0).position();
                        look(server, at.add(1, 2.0, -6), at.add(0, 0.8, 0));
                    }
                }, k < 12 ? 2 : 6);
                if (i < 12 && i % 2 == 0 || i % 9 == 0) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q247_combat_" + k));
                }
            }
            say239(server, p -> dire.accept("after"), 60);
            say239(server, p -> {
                dire.accept("long after");
                avant.forEach((k, v) -> log("q247 last " + k + " " + v));
                CLIPS_SEEN.forEach((k, v) -> log("q247 every clip of " + k + ": " + v));
                if (!elles.get().isEmpty()) {
                    Vec3 at = elles.get().get(0).position();
                    look(server, at.add(2.5, 0.6, -2.5), at.add(0, 0.9, 0));
                }
            }, 6);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q247_apres"));
            return;
        }
        java.util.function.Function<String, net.minecraft.world.item.ItemStack> st = n -> new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(n.contains(":") ? n : "behemothmoon:" + n)));
        java.util.function.Consumer<ServerPlayer> sol = p -> {
            var w = server.getLevel(L);
            w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
            for (BlockPos q : BlockPos.betweenClosed(x - 16, fy - 2, z - 10, x + 16, fy + 14, z + 22)) {
                w.setBlock(q, q.getY() <= fy ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
        };
        if (part.startsWith("q247b")) {
            java.util.function.BiFunction<ServerPlayer, net.minecraft.world.item.ItemStack[], net.minecraft.world.item.ItemStack> enclume = (p, q) -> {
                var m = new net.minecraft.world.inventory.AnvilMenu(1, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(p.level(), p.blockPosition()));
                m.getSlot(0).set(q[0].copy());
                m.getSlot(1).set(q[1].copy());
                var o = m.getSlot(2).getItem().copy();
                log("q247 anvil " + q[0].getItem() + " + " + q[1].getItem() + " = " + o.getItem() + " " + (o.hasTag() ? o.getTag() : "") + ", " + m.getCost() + " levels");
                return o;
            };
            var tenues = dev.behemothmoon.heritage.Heritages.Tenue.values();
            net.minecraft.world.entity.LivingEntity[] cible = new net.minecraft.world.entity.LivingEntity[2];
            float[] vie = new float[2];
            say239(server, p -> {
                sol.accept(p);
                survive239(p);
                p.getInventory().clearContent();
                p.setExperienceLevels(100);
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.2, z + 3));
                for (String n : new String[]{"minecraft:stick", "minecraft:iron_chestplate", "legion_sword", "minecraft:crossbow", "minecraft:trident", "minecraft:netherite_axe", "cataclysm:the_incinerator", "mekanism:meka_tool", "minecraft:stone"}) {
                    var i = st.apply(n);
                    if (!i.isEmpty()) {
                        log("q247 may " + n + " be grafted: " + dev.behemothmoon.fusion.Greffes.recoit(i));
                    }
                }
            }, 20);
            for (var t : tenues) {
                String arme = t.ordinal() == 1 && net.minecraftforge.fml.ModList.get().isLoaded("cataclysm") ? "cataclysm:the_incinerator" : "minecraft:netherite_sword";
                say239(server, p -> {
                    for (int i = 0; i < 2; i++) {
                        if (cible[i] != null) {
                            cible[i].discard();
                        }
                        cible[i] = foe(server.getLevel(L), net.minecraft.world.entity.EntityType.HUSK, x + 0.5 + i * 2, y, z + 3 + i, 4000, false);
                        cible[i].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
                        vie[i] = 4000;
                    }
                    var a2 = enclume.apply(p, new net.minecraft.world.item.ItemStack[]{st.apply(arme), st.apply("greffon_" + t.id)});
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, a2);
                    log("q247 " + a2.getTooltipLines(p, net.minecraft.world.item.TooltipFlag.NORMAL).stream().limit(4).map(net.minecraft.network.chat.Component::getString).toList());
                }, 24);
                int tous = dev.behemothmoon.fusion.Greffes.TOUS_LES[t.ordinal()];
                for (int i = 0; i < tous * 2; i++) {
                    final int k = i;
                    say239(server, p -> {
                        p.setHealth(10);
                        p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
                        p.attack(cible[0]);
                    }, k == tous - 1 ? 3 : 22);
                    if (i == tous - 1) {
                        for (int j = 0; j < 3; j++) {
                            final int n = j;
                            STEPS.add(mc2 -> shot(mc2, "scarlet_q247_greffe_" + t.id + "_" + n));
                            say239(server, p -> { }, 4);
                        }
                        say239(server, p -> { }, 14);
                    }
                    say239(server, p -> {
                        log(String.format("q247 %s blow %d: first -%.1f, second -%.1f, life +%.1f, speed %s", t.id, k + 1, vie[0] - cible[0].getHealth(), vie[1] - cible[1].getHealth(), p.getHealth() - 10, p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED)));
                        vie[0] = cible[0].getHealth();
                        vie[1] = cible[1].getHealth();
                    }, 1);
                }
                if (t.ordinal() == 4) {
                    say239(server, p -> {
                        cible[0].setHealth(1000);
                        vie[0] = 1000;
                        p.attack(cible[0]);
                        log(String.format("q247 under a third of its life: -%.1f", vie[0] - cible[0].getHealth()));
                    }, 10);
                }
            }
            say239(server, p -> { // a bow
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, enclume.apply(p, new net.minecraft.world.item.ItemStack[]{st.apply("minecraft:bow"), st.apply("greffon_ysmera")}));
                cible[0].setHealth(4000);
                vie[0] = 4000;
            }, 4);
            for (int i = 0; i < 5; i++) {
                final int k = i;
                say239(server, p -> {
                    var a2 = new net.minecraft.world.entity.projectile.Arrow(server.getLevel(L), p);
                    a2.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 3, 0);
                    server.getLevel(L).addFreshEntity(a2);
                }, 30);
                say239(server, p -> {
                    log(String.format("q247 arrow %d: -%.1f", k + 1, vie[0] - cible[0].getHealth()));
                    vie[0] = cible[0].getHealth();
                }, 1);
            }
            say239(server, p -> log("q247 powers let loose: " + java.util.Arrays.toString(dev.behemothmoon.fusion.Greffes.PARTIS)), 2);
            // the prism
            say239(server, p -> {
                for (var c : cible) {
                    c.discard();
                }
                p.getInventory().clearContent();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st.apply("prisme_des_mondes"));
                log("q247 the prism: " + p.getMainHandItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND).getResult() + ", worn " + dev.behemothmoon.fusion.Prisme.porte(p));
                String[][] tenue = {{"HEAD", "ars_nouveau:arcanist_hood", "minecraft:iron_helmet"}, {"CHEST", "cataclysm:ignitium_chestplate", "sanguinite_chestplate"}, {"LEGS", "mekanism:hazmat_pants", "minecraft:iron_leggings"}, {"FEET", "thalven_boots", "thalven_boots"}, {"OFFHAND", "ae2:wireless_terminal", "minecraft:shield"}, {"MAINHAND", "cataclysm:the_incinerator", "minecraft:iron_sword"}};
                for (String[] q : tenue) {
                    var i = st.apply(q[1]);
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.valueOf(q[0]), i.isEmpty() ? st.apply(q[2]) : i);
                }
            }, 45);
            say239(server, p -> {
                var m = dev.behemothmoon.fusion.Prisme.facettes(p);
                log("q247 facets " + m + ", attack " + p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) + " " + p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).getModifiers(net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
                log("q247 " + st.apply("prisme_des_mondes").getTooltipLines(p, net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList());
                var h = foe(server.getLevel(L), net.minecraft.world.entity.EntityType.HUSK, x + 0.5, y, z + 6, 400, false);
                p.setInvulnerable(false);
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
                for (int i = 0; i < 3; i++) {
                    p.setHealth(400);
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(h), 60);
                    log(String.format("q247 blow %d of 60 taken with the prism: -%.2f", i + 1, 400 - p.getHealth()));
                }
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
                p.setHealth(20);
                p.setInvulnerable(true);
                h.discard();
            }, 10);
            STEPS.add(mc2 -> { // its words
                mc2.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc2.player));
                keepScreen = true;
                return 6;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q247_prisme"));
            STEPS.add(mc2 -> {
                keepScreen = false;
                mc2.setScreen(null);
                return 4;
            });
            // the suits
            for (String n : new String[]{"thalven", "khar_zuul", "legion"}) {
                for (boolean haut : new boolean[]{false, true}) {
                    say239(server, p -> {
                        p.getInventory().clearContent();
                        dress238(p, n);
                        if (haut) {
                            for (var e : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                                p.setItemSlot(e, enclume.apply(p, new net.minecraft.world.item.ItemStack[]{p.getItemBySlot(e), st.apply("alliage_des_arts")}));
                            }
                        }
                    }, 40);
                    say239(server, p -> log(String.format("q247 %s transcended %s: armour %.1f, toughness %.1f, life %.1f, speed %.4f, attack x%.3f", n, dev.behemothmoon.fusion.Transcendance.complete(p), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS),
                            p.getMaxHealth(), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))), 2);
                    if (haut) {
                        camera238(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                        say239(server, p -> {
                            look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 0.2, z + 5));
                            survive239(p); // (on his feet)
                        }, 30);
                        STEPS.add(mc2 -> shot(mc2, "scarlet_q247_tenue_" + n));
                        camera238(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                        say239(server, p -> { }, 6);
                        STEPS.add(mc2 -> shot(mc2, "scarlet_q247_tenue_" + n + "_face"));
                        camera238(net.minecraft.client.CameraType.FIRST_PERSON);
                    }
                }
            }
            say239(server, p -> dress238(p, ""), 4);
            return;
        }
        if (part.startsWith("q247c")) { // the shard: a boss falls, the stone gives him back
            BlockPos statue = new BlockPos(x, y, z + 14);
            String[] bosses = net.minecraftforge.fml.ModList.get().isLoaded("cataclysm") ? new String[]{"cataclysm:ignis", "minecraft:wither"} : new String[]{"minecraft:wither"};
            java.util.function.Function<ServerPlayer, java.util.List<net.minecraft.world.entity.Mob>> qui = p -> p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(300), dev.behemothmoon.fusion.Souvenirs::boss);
            say239(server, p -> {
                sol.accept(p);
                survive239(p);
                p.getInventory().clearContent();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModItems.STATUE_KHAR_ZUUL.get()));
                log("q247 statue: " + p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(statue), net.minecraft.core.Direction.UP, statue.below(), false))));
                p.getInventory().clearContent();
                for (var t : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES) { // whom a shard would keep, of all that is there
                    try {
                        if (t.create(server.getLevel(L)) instanceof net.minecraft.world.entity.Mob m && dev.behemothmoon.fusion.Souvenirs.boss(m)) {
                            log("q247 a shard would keep " + net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(t) + ", life " + m.getMaxHealth());
                        }
                    } catch (RuntimeException e) {
                        log("q247 " + net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(t) + " " + e);
                    }
                }
            }, 10);
            for (int b = 0; b < bosses.length; b++) {
                String nom = bosses[b];
                final int rang = b;
                say239(server, p -> { // he falls, a shard in the bag
                    p.getInventory().clearContent();
                    p.setExperienceLevels(0);
                    p.getInventory().setItem(3, st.apply("eclat_de_memoire"));
                    look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 2, z + 9));
                    var m = (net.minecraft.world.entity.Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(nom)).create(server.getLevel(L));
                    m.moveTo(x + 0.5, y, z + 6.5, 180, 0);
                    server.getLevel(L).addFreshEntity(m);
                    m.setNoAi(true);
                    for (int i = 0; i < 400 && m.isAlive() && !m.isDeadOrDying(); i++) {
                        m.setHealth(Math.min(m.getHealth(), 1)); // (some take only so much from one blow)
                        m.invulnerableTime = 0;
                        m.hurt(p.damageSources().playerAttack(p), 2000);
                    }
                    if (!m.isDeadOrDying()) {
                        log("q247 " + nom + " would not fall by blows");
                        m.setHealth(0);
                        m.die(p.damageSources().playerAttack(p));
                    }
                    log("q247 " + nom + " fell " + m.isDeadOrDying() + ", life " + m.getHealth() + ": shard " + p.getInventory().getItem(3).getHoverName().getString() + " " + p.getInventory().getItem(3).getTag());
                }, 60);
                say239(server, p -> {
                    server.getLevel(L).getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
                    var s2 = p.getInventory().getItem(3);
                    p.getInventory().clearContent();
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s2.isEmpty() ? st.apply("eclat_de_memoire") : s2);
                    p.getInventory().setItem(8, new net.minecraft.world.item.ItemStack(dev.behemothmoon.fusion.Fusions.objet("heliorite"), 5));
                    look(server, new Vec3(x + 0.5, y, z + 5.5), new Vec3(x + 0.5, y + 3, z + 14));
                    dev.behemothmoon.kharzuul.Revanche.demander(p, statue);
                }, 40);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q247_ecran_" + rang));
                STEPS.add(mc2 -> {
                    log("q247 screen: " + mc2.screen);
                    RevancheEcran.montrerNiveaux();
                    return 30;
                });
                STEPS.add(mc2 -> shot(mc2, "scarlet_q247_niveaux_" + rang));
                STEPS.add(mc2 -> {
                    RevancheEcran.choisirNiveau(2);
                    return 300;
                });
                say239(server, p -> log("q247 gone to " + p.level().dimension().location() + ", heliorites left " + p.getInventory().countItem(dev.behemothmoon.fusion.Fusions.objet("heliorite"))), 40);
                STEPS.add(mc2 -> {
                    mc2.setScreen(null);
                    return 2;
                });
                say239(server, p -> p.connection.teleport(p.getX(), p.getY(), Math.round(p.getZ() / 512) * 512 + 0.5 - 60, 0, 0), 100);
                say239(server, p -> p.connection.teleport(p.getX(), p.getY(), p.getZ() + 34, 0, 0), 240);
                say239(server, p -> {
                    var l = qui.apply(p);
                    log("q247 in the arena, untouched: " + l.stream().map(m -> m.getType().toShortString() + " still " + m.isNoAi() + " life " + m.getHealth() + "/" + m.getMaxHealth() + " at " + String.format("%.0f", m.distanceTo(p))).toList());
                    if (!l.isEmpty()) {
                        p.connection.teleport(l.get(0).getX(), l.get(0).getY(), l.get(0).getZ() - 9, 0, -5);
                    }
                }, 30);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q247_attente_" + rang));
                say239(server, p -> {
                    if (!qui.apply(p).isEmpty()) {
                        log("q247 touched: " + p.interactOn(qui.apply(p).get(0), net.minecraft.world.InteractionHand.MAIN_HAND));
                    }
                }, 160);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q247_combat_souvenir_" + rang));
                say239(server, p -> {
                    var l = qui.apply(p);
                    log("q247 he fights: " + l.stream().map(m -> m.getType().toShortString() + " still " + m.isNoAi() + " foe " + (m.getTarget() == null ? "none" : m.getTarget().getName().getString()) + " at " + String.format("%.0f", m.distanceTo(p))).toList());
                    if (!l.isEmpty()) { // his blows, theirs
                        var m = l.get(0);
                        p.setInvulnerable(false);
                        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                        p.setHealth(1000);
                        p.invulnerableTime = 0;
                        p.hurt(p.damageSources().mobAttack(m), 100);
                        log(String.format("q247 a blow of 100 from him takes %.1f", 1000 - p.getHealth()));
                        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
                        p.setInvulnerable(true);
                        p.setHealth(20);
                        float h = m.getHealth();
                        m.invulnerableTime = 0;
                        m.hurt(p.damageSources().playerAttack(p), 20);
                        log(String.format("q247 a blow of 20 to him takes %.1f", h - m.getHealth()));
                        m.teleportTo(m.getX() + 80, m.getY(), m.getZ()); // (he leaves the arena)
                    }
                }, 30);
                say239(server, p -> {
                    var l = qui.apply(p);
                    log("q247 brought back: " + l.stream().map(m -> String.format("%.0f blocks from the middle", Math.hypot(m.getX() - Math.round(m.getX() / 2048) * 2048, m.getZ()))).toList());
                }, 2);
                for (int k = 0; k < 40; k++) {
                    say239(server, p -> {
                        for (var m : qui.apply(p)) {
                            if (m.isAlive()) {
                                m.setHealth(Math.min(m.getHealth(), 1));
                                m.invulnerableTime = 0;
                                m.hurt(p.damageSources().playerAttack(p), 2000);
                            }
                        }
                    }, 6);
                }
                say239(server, p -> log("q247 beaten: " + qui.apply(p).stream().map(m -> m.getType().toShortString() + " " + m.getHealth()).toList() + ", on the ground " + p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(200)).stream().map(i -> i.getItem().toString()).toList()), 320);
                say239(server, p -> log("q247 home: " + p.level().dimension().location() + " at " + p.blockPosition().subtract(statue).toShortString() + " from the statue, levels " + p.experienceLevel + ", bag " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList()), 20);
            }
            say239(server, p -> { // no heliorite, no fight
                p.getInventory().clearContent();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dev.behemothmoon.fusion.Souvenirs.de(net.minecraft.world.entity.EntityType.WITHER));
                try {
                    var m = dev.behemothmoon.kharzuul.Revanche.class.getDeclaredMethod("repondre", ServerPlayer.class, dev.behemothmoon.kharzuul.Revanche.Choix.class);
                    m.setAccessible(true);
                    look(server, new Vec3(x + 0.5, y, z + 6.5), new Vec3(x + 0.5, y + 3, z + 14));
                    m.invoke(null, p, new dev.behemothmoon.kharzuul.Revanche.Choix(dev.behemothmoon.kharzuul.Revanche.Choix.PARTIR, statue, (byte) 1));
                } catch (ReflectiveOperationException e) {
                    log("q247 " + e);
                }
            }, 320);
            say239(server, p -> log("q247 without a heliorite: still in " + p.level().dimension().location()), 4);
            return;
        }
        // q247d: the recipes, and their pages in JEI
        say239(server, p -> {
            java.util.Set<String> lues = new java.util.TreeSet<>(), ecrites = new java.util.TreeSet<>();
            for (var r : server.getRecipeManager().getRecipes()) {
                if (r.getId().getNamespace().equals("behemothmoon") && r.getId().getPath().startsWith("fusion/")) {
                    lues.add(r.getId().getPath());
                    log("q247 recipe " + r.getId().getPath() + " " + net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getKey(r.getType()) + ": " + r.getIngredients().stream().filter(i -> !i.isEmpty()).map(i -> i.getItems().length == 0 ? "NOTHING" : i.getItems()[0].getItem().toString()).toList() + " -> " + r.getResultItem(server.registryAccess()));
                }
            }
            server.getResourceManager().listResources("recipes/fusion", q -> q.getNamespace().equals("behemothmoon") && q.getPath().endsWith(".json")).keySet().forEach(q -> ecrites.add(q.getPath().substring(8, q.getPath().length() - 5)));
            log("q247 recipes written " + ecrites.size() + ", read " + lues.size() + ", missing " + ecrites.stream().filter(q -> !lues.contains(q)).toList());
        }, 10);
        String[] pages = {"=alliage_des_arts", "alliage_des_arts", "=processeur_lunaire", "=ame_de_sanguinite", "=heliorite_chargee", "=feuille_heliorite", "greffon_korvath", "#greffon_korvath", "#prisme_des_mondes", "=prisme_des_mondes", "#eclat_de_memoire", "=eclat_de_memoire", "#alliage_des_arts"};
        for (int i = 0; i < pages.length; i++) {
            String q = pages[i];
            final int k = i;
            STEPS.add(mc2 -> {
                keepScreen = true;
                var s = st.apply(q.replace("=", "").replace("#", ""));
                log("q247 page " + q + ": " + (q.startsWith("=") ? dev.behemothmoon.compat.BehemoonJei.showRecipes(s) : dev.behemothmoon.compat.BehemoonJei.showUses(s)) + ", information pages " + dev.behemothmoon.compat.BehemoonJei.infoPages(s));
                if (q.startsWith("#")) {
                    String tab = "";
                    for (int n = 0; n < 40 && !tab.startsWith("Info"); n++) {
                        tab = dev.behemothmoon.compat.BehemoonJei.montrerBraises(true);
                    }
                    log("q247 tab " + tab);
                }
                return 30;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q247_jei_" + k));
            STEPS.add(mc2 -> {
                keepScreen = false;
                mc2.setScreen(null);
                return 6;
            });
        }
    }

    private static void liens246(MinecraftServer server, int x, int y, int z, String part) {
        STEPS.add(mc2 -> {
            mc2.options.hideGui = part.startsWith("q246a");
            return 2;
        });
        final int fy = y - 1;
        var L = Behemoon.LEVEL;
        java.util.function.Function<String, net.minecraft.world.item.Item> item = n -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(n));
        if (part.startsWith("q246c")) { // the crafts of other mods that now ask for something of Behemoon
            say239(server, p -> {
                for (var r : server.getRecipeManager().getRecipes()) {
                    var o = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r.getResultItem(server.registryAccess()).getItem());
                    if (o != null && (o.getPath().matches("dimension_card|chaos_shard") || o.getNamespace().equals("draconicevolution") && o.getPath().matches("chaotic_(sword|pickaxe|axe|shovel|hoe|bow|chestpiece|staff|capacitor)"))) {
                        log("q246 " + o.getPath() + " by " + r.getId() + ": " + r.getIngredients().stream().map(i -> i.getItems().length == 0 ? "-" : i.getItems()[0].getItem().toString()).toList());
                    }
                }
            }, 10);
            return;
        }
        if (part.startsWith("q246a")) {
            say239(server, p -> {
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                // every recipe written, against every recipe read
                java.util.Set<String> lues = new java.util.TreeSet<>();
                int vides = 0;
                for (var r : server.getRecipeManager().getRecipes()) {
                    if (r.getId().getNamespace().equals("behemothmoon") && r.getId().getPath().startsWith("liens/")) {
                        lues.add(r.getId().getPath());
                        for (var i : r.getIngredients()) {
                            if (!i.isEmpty() && i.getItems().length == 0 || i.getItems().length > 0 && i.getItems()[0].is(net.minecraft.world.item.Items.BARRIER)) {
                                log("q246 EMPTY ingredient in " + r.getId());
                            }
                        }
                        if (r.isIncomplete()) {
                            log("q246 INCOMPLETE " + r.getId());
                            vides++;
                        }
                    }
                }
                java.util.Set<String> ecrites = new java.util.TreeSet<>();
                server.getResourceManager().listResources("recipes/liens", q -> q.getNamespace().equals("behemothmoon") && q.getPath().endsWith(".json")).keySet().forEach(q -> ecrites.add(q.getPath().substring(8, q.getPath().length() - 5)));
                log("q246 recipes written " + ecrites.size() + ", read " + lues.size() + ", incomplete " + vides);
                ecrites.stream().filter(q -> !lues.contains(q)).forEach(q -> log("q246 NOT READ " + q));
                for (String n : new String[]{"lunar_silver_seeds", "lunar_silver_essence", "sanguinite_seeds", "selenite_seeds", "heliorite_seeds", "heliorite_essence", "drake_de_vesh_seeds", "lava_golem_seeds", "valcorne_seeds"}) {
                    var i = item.apply("mysticalagriculture:" + n);
                    log("q246 " + n + ": " + new net.minecraft.world.item.ItemStack(i).getHoverName().getString() + (i == net.minecraft.world.item.Items.AIR ? " MISSING" : ""));
                }
                int infusion = 0;
                for (var r : server.getRecipeManager().getRecipes()) {
                    var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r.getResultItem(server.registryAccess()).getItem());
                    if (id != null && id.getNamespace().equals("mysticalagriculture") && id.getPath().matches("(lunar_silver|sanguinite|selenite|heliorite|drake_de_vesh|lava_golem|valcorne)_seeds")) {
                        log("q246 seed recipe " + r.getId() + " " + net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getKey(r.getType()) + ": " + r.getIngredients().stream().map(i -> i.getItems().length == 0 ? "NOTHING" : i.getItems()[0].toString()).toList());
                        infusion++;
                    }
                }
                try {
                    Object l = Class.forName("cy.jdkdigital.productivebees.setup.BeeReloadListener").getField("INSTANCE").get(null);
                    var m = (java.util.Map<?, ?>) l.getClass().getMethod("getData").invoke(l);
                    log("q246 bees: " + m.keySet().stream().filter(k -> k.toString().startsWith("behemothmoon")).toList());
                } catch (Throwable t) {
                    log("q246 bees " + t);
                }
                for (String[] q : new String[][]{{"dev.shadowsoffire.hostilenetworks.data.DataModelRegistry", "models"}, {"dev.shadowsoffire.apotheosis.adventure.socket.gem.GemRegistry", "gems"}}) {
                    try {
                        Object l = Class.forName(q[0]).getField("INSTANCE").get(null);
                        var m = (java.util.Collection<?>) l.getClass().getMethod("getKeys").invoke(l);
                        log("q246 " + q[1] + ": " + m.stream().filter(k -> k.toString().startsWith("behemothmoon")).toList() + " of " + m.size());
                    } catch (Throwable t) {
                        log("q246 " + q[1] + " " + t);
                    }
                }
                for (String g : new String[]{"val", "croissant", "legion", "vesh"}) {
                    var s = dev.behemothmoon.liens.Liens.gemme(g, "mythic", p.getRandom());
                    log("q246 gem " + g + ": " + s.getHoverName().getString() + " | " + s.getTooltipLines(p, net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList());
                }
            }, 10);
            // a wall of the pieces, a row of ripe plants, four bees
            java.util.List<net.minecraft.world.item.ItemStack> objets = new java.util.ArrayList<>();
            say239(server, p -> {
                var w = server.getLevel(L);
                w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
                for (BlockPos q : BlockPos.betweenClosed(x - 14, fy - 2, z - 6, x + 14, fy + 14, z + 14)) {
                    w.setBlock(q, q.getY() <= fy ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : q.getZ() == z + 10 && q.getY() < fy + 9 ? net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
                dev.behemothmoon.liens.Liens.ITEMS.getEntries().forEach(i -> objets.add(new net.minecraft.world.item.ItemStack(i.get())));
                String[] noms = {"lunar_silver", "sanguinite", "selenite", "heliorite", "drake_de_vesh", "lava_golem", "valcorne"};
                for (String n : noms) {
                    objets.add(new net.minecraft.world.item.ItemStack(item.apply("mysticalagriculture:" + n + "_essence")));
                    objets.add(new net.minecraft.world.item.ItemStack(item.apply("mysticalagriculture:" + n + "_seeds")));
                }
                for (String g : new String[]{"val", "croissant", "legion", "vesh"}) {
                    objets.add(dev.behemothmoon.liens.Liens.gemme(g, "mythic", p.getRandom()));
                }
                for (String b : new String[]{"jade_du_val", "lunar_silver", "sanguinite", "heliorite"}) {
                    var s = new net.minecraft.world.item.ItemStack(item.apply("productivebees:configurable_honeycomb"));
                    s.getOrCreateTagElement("EntityTag").putString("type", "behemothmoon:" + b);
                    objets.add(s);
                }
                for (int i = 0; i < objets.size(); i++) {
                    var f = new net.minecraft.world.entity.decoration.ItemFrame(w, new BlockPos(x + 5 - i % 11, fy + 6 - i / 11, z + 9), net.minecraft.core.Direction.NORTH);
                    f.setItem(objets.get(i), false);
                    f.setInvisible(true);
                    w.addFreshEntity(f);
                }
                for (int i = 0; i < noms.length; i++) {
                    var b = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("mysticalagriculture", noms[i] + "_crop"));
                    BlockPos q = new BlockPos(x + 6 - i * 2, fy, z + 5);
                    w.setBlock(q.below(), i == 3 ? net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(BehemothMoon.id("heliorite_block")).defaultBlockState() : net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
                    w.setBlock(q, net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                    w.setBlock(q.above(), ((net.minecraft.world.level.block.CropBlock) b).getStateForAge(7), 2);
                    log("q246 plant " + noms[i] + " gives " + net.minecraft.world.level.block.Block.getDrops(w.getBlockState(q.above()), w, q.above(), null));
                }
                String[] bees = {"jade_du_val", "lunar_silver", "sanguinite", "heliorite"};
                for (int i = 0; i < 4; i++) {
                    var e = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation("productivebees", "configurable_bee"));
                    var t = new net.minecraft.nbt.CompoundTag();
                    t.putString("id", "productivebees:configurable_bee");
                    t.putString("type", "behemothmoon:" + bees[i]);
                    t.putBoolean("NoAI", true);
                    var m = net.minecraft.world.entity.EntityType.loadEntityRecursive(t, w, u -> u);
                    if (m != null) {
                        m.moveTo(x - 0.5 - i * 1.6, fy + 1.6, z + 2.5, 215, 0);
                        w.addFreshEntity(m);
                        log("q246 bee " + bees[i] + ": " + m.getName().getString());
                    } else {
                        log("q246 bee " + bees[i] + " MISSING, " + e);
                    }
                }
                look(server, new Vec3(x + 0.5, y + 1.2, z - 1), new Vec3(x + 0.5, y + 2.4, z + 9));
            }, 60);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q246_mur"));
            say239(server, p -> look(server, new Vec3(x + 0.5, y + 1.2, z + 2.6), new Vec3(x + 0.5, y + 2.8, z + 9)), 20);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q246_objets"));
            say239(server, p -> look(server, new Vec3(x + 3.5, y + 0.6, z + 1.8), new Vec3(x + 3.5, y - 0.3, z + 5.5)), 20);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q246_plants_1"));
            say239(server, p -> look(server, new Vec3(x - 3.5, y + 0.6, z + 1.8), new Vec3(x - 3.5, y - 0.3, z + 5.5)), 20);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q246_plants_2"));
            say239(server, p -> look(server, new Vec3(x - 2.9, y + 1.1, z - 0.9), new Vec3(x - 2.9, y + 0.9, z + 2.5)), 20);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q246_bees"));
            say239(server, p -> { // how fast they answer: heliorite on its block, off its block, silver
                var w = server.getLevel(L);
                String[] n = {"lunar_silver", "heliorite", "heliorite"};
                for (int i = 0; i < 3; i++) {
                    var b = (net.minecraft.world.level.block.CropBlock) net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("mysticalagriculture", n[i] + "_crop"));
                    BlockPos q = new BlockPos(x + 6 - i * 4, fy + 1, z - 3);
                    w.setBlock(q.below(2), i == 1 ? net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(BehemothMoon.id("heliorite_block")).defaultBlockState() : net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
                    w.setBlock(q.below(), net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                    w.setBlock(q.east(), net.minecraft.world.level.block.Blocks.GLOWSTONE.defaultBlockState(), 3);
                    int ticks = 0, mures = 0;
                    for (int k = 0; k < 20000; k++) {
                        if (w.getBlockState(q).getBlock() != b || b.isMaxAge(w.getBlockState(q))) {
                            mures += w.getBlockState(q).getBlock() == b ? 1 : 0;
                            w.setBlock(q, b.getStateForAge(0), 2);
                        }
                        w.getBlockState(q).randomTick(w, q, w.random);
                        ticks++;
                    }
                    log("q246 " + n[i] + (i == 2 ? " without its block" : "") + ": ripe " + mures + " times in " + ticks + " random ticks");
                }
            }, 30);
            say239(server, p -> { // the gems: what is found, and how often
                survive239(p);
                var w = server.getLevel(L);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
                java.util.function.Supplier<java.util.Map<String, Integer>> ramasse = () -> {
                    java.util.Map<String, Integer> m = new java.util.TreeMap<>();
                    for (var e : w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(40))) {
                        if (e.getItem().hasTag() && e.getItem().getTag().contains("gem")) {
                            m.merge(e.getItem().getTag().getString("gem") + " " + e.getItem().getTagElement("affix_data").getString("rarity"), 1, Integer::sum);
                        }
                        e.discard();
                    }
                    return m;
                };
                Object[][] q = {{"legionnaire_de_ligne", 400}, {"drake_de_vesh", 100}, {"valcorne", 100}};
                for (Object[] o : q) {
                    for (int i = 0; i < (int) o[1]; i++) {
                        if (net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id((String) o[0])).create(w) instanceof net.minecraft.world.entity.Mob m) {
                            m.moveTo(x + 0.5, y, z + 1.5, 0, 0);
                            w.addFreshEntity(m);
                            m.setTarget(p);
                            var s = w.damageSources().playerAttack(p);
                            java.util.List<net.minecraft.world.entity.item.ItemEntity> l = new java.util.ArrayList<>();
                            net.minecraftforge.common.ForgeHooks.onLivingDrops(m, s, l, 0, true);
                            l.forEach(w::addFreshEntity);
                            m.discard();
                        }
                    }
                    log("q246 " + o[1] + " " + o[0] + " beaten: " + ramasse.get());
                }
            }, 10);
            say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "fillbiome " + (x - 8) + " " + (y - 8) + " " + (z - 12) + " " + (x + 8) + " " + (y + 8) + " " + (z + 4) + " behemothmoon:selenian_vale"), 20);
            say239(server, p -> {
                var w = server.getLevel(L);
                BlockPos q = new BlockPos(x, y, z - 2);
                int n = 0;
                for (int i = 0; i < 1000; i++) {
                    w.setBlock(q, net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(BehemothMoon.id("lunar_silver_ore")).defaultBlockState(), 2);
                    n += p.gameMode.destroyBlock(q) ? 1 : 0;
                }
                java.util.Map<String, Integer> m = new java.util.TreeMap<>();
                for (var e : w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(40))) {
                    m.merge(e.getItem().hasTag() && e.getItem().getTag().contains("gem") ? e.getItem().getTag().getString("gem") : e.getItem().getItem().toString(), e.getItem().getCount(), Integer::sum);
                    e.discard();
                }
                log("q246 " + n + " ores mined in " + w.getBiome(q).unwrapKey().get().location() + ": " + m);
            }, 4);
            return;
        }
        // the pages of JEI, as U shows them
        String[] pages = {"behemothmoon:crushed_raw_lunar_silver", "behemothmoon:dust_sanguinite", "behemothmoon:deep_heliorite_ore", "mysticalagriculture:heliorite_seeds", "mysticalagriculture:valcorne_seeds", "productivebees:stone_nest", "behemothmoon:behemoon_prediction", "behemothmoon:jade_sapling", "@vesh", "=behemothmoon:lunar_silver_ingot", "=behemothmoon:heliorite", "=mysticalagriculture:heliorite_seeds", "=behemothmoon:shard_sanguinite", "=behemothmoon:plaque_trempe_3", "behemothmoon:plaque_inachevee", "#behemothmoon:heliorite", "#productivebees:stone_nest"};
        for (int i = 0; i < pages.length; i++) {
            String q = pages[i];
            final int k = i;
            STEPS.add(mc2 -> {
                keepScreen = true;
                var s = q.startsWith("@") ? dev.behemothmoon.liens.Liens.gemme(q.substring(1), "epic", net.minecraft.util.RandomSource.create()) : new net.minecraft.world.item.ItemStack(item.apply(q.replace("=", "").replace("#", "")));
                log("q246 page " + q + ": " + (q.startsWith("=") ? dev.behemothmoon.compat.BehemoonJei.showRecipes(s) : dev.behemothmoon.compat.BehemoonJei.showUses(s)) + ", information pages " + dev.behemothmoon.compat.BehemoonJei.infoPages(s));
                if (q.startsWith("#")) { // (as far as its words)
                    String tab = "";
                    for (int n = 0; n < 40 && !tab.startsWith("Info"); n++) {
                        tab = dev.behemothmoon.compat.BehemoonJei.montrerBraises(true);
                    }
                    log("q246 tab " + tab);
                }
                return 30;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q246_jei_" + k));
            STEPS.add(mc2 -> {
                keepScreen = false;
                mc2.setScreen(null);
                return 6;
            });
        }
    }

    /** v2.41.0: the Reinforcer (his other mod) on Behemoon's gear, beside an iron sword; its page in JEI. */
    private static void renforceur244(MinecraftServer server, int x, int y, int z) {
        BlockPos a = new BlockPos(x, y, z + 3);
        java.util.function.BiFunction<net.minecraft.world.item.ItemStack, net.minecraft.world.entity.EquipmentSlot, String> stats = (s, slot) -> {
            StringBuilder b = new StringBuilder(s.getItem() + " durability " + s.getMaxDamage());
            s.getAttributeModifiers(slot).forEach((k, v) -> b.append(String.format(", %s %.2f", k.getDescriptionId().replaceAll(".*\\.", ""), v.getAmount())));
            return b.toString();
        };
        say239(server, p -> {
            survive239(p);
            p.getInventory().clearContent();
            p.setExperienceLevels(400);
            var block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("renforceur", "reinforcer"));
            p.serverLevel().setBlock(a, block.defaultBlockState(), 3);
            look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 0.6, z + 3.5));
        }, 20);
        Object[][] what = {{"minecraft:iron_sword", net.minecraft.world.entity.EquipmentSlot.MAINHAND, "behemothmoon:behemoth_ingot", 2, "minecraft:nether_star", 1},
                {"behemothmoon:heliorite_chestplate", net.minecraft.world.entity.EquipmentSlot.CHEST, "behemothmoon:heliorite", 32, "behemothmoon:syrkha_crystal", 4},
                {"behemothmoon:khar_zuul_chestplate", net.minecraft.world.entity.EquipmentSlot.CHEST, "behemothmoon:heliorite", 32, "behemothmoon:syrkha_crystal", 4}};
        for (int i = 0; i < what.length; i++) {
            Object[] o = what[i];
            java.util.function.Function<Object, net.minecraft.world.item.Item> item = n -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation((String) n));
            final int k = i;
            say239(server, p -> {
                p.setExperienceLevels(310);
                p.serverLevel().getBlockState(a).use(p.serverLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(a), net.minecraft.core.Direction.UP, a, false));
                var m = p.containerMenu;
                var t = new net.minecraft.world.item.ItemStack(item.apply(o[0]));
                log("q244 before: " + stats.apply(t, (net.minecraft.world.entity.EquipmentSlot) o[1]));
                m.getSlot(0).set(t);
                m.getSlot(1).set(new net.minecraft.world.item.ItemStack(item.apply(o[2]), (int) o[3]));
                m.getSlot(2).set(new net.minecraft.world.item.ItemStack(item.apply(o[4]), (int) o[5]));
                m.broadcastChanges();
            }, 14);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q244_prix_" + k));
            say239(server, p -> {
                var m = p.containerMenu;
                boolean done = m.clickMenuButton(p, 0);
                log("q244 reinforced " + done + ", levels left " + p.experienceLevel + ", price left " + m.getSlot(1).getItem() + " " + m.getSlot(2).getItem());
                log("q244 after: " + stats.apply(m.getSlot(0).getItem(), (net.minecraft.world.entity.EquipmentSlot) o[1]));
                log("q244 twice: " + m.clickMenuButton(p, 0));
                m.getSlot(0).set(net.minecraft.world.item.ItemStack.EMPTY);
                p.closeContainer();
            }, 10);
        }
        say239(server, p -> log("q244 advancement: " + p.getAdvancements().getOrStartProgress(server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation("renforceur", "forbidden"))).isDone()), 4);
    }

    /** v2.41.0: the round stones (q243a the menu and the three orders, b copied in a building, seen again after a trip, c the Val against a foe); q243d his spoils exactly as Alexandre asked for them. */
    private static void rondes243(MinecraftServer server, int x, int y, int z, String part) {
        STEPS.add(mc2 -> {
            mc2.options.hideGui = false;
            return 2;
        });
        final int fy = y - 1; // the ground
        var L = Behemoon.LEVEL;
        java.util.function.Function<BlockPos, dev.behemothmoon.ronde.PierreDeRonde.Entite> stone = p -> (dev.behemothmoon.ronde.PierreDeRonde.Entite) server.getLevel(L).getBlockEntity(p);
        java.util.function.BiConsumer<String, BlockPos> say = (what, p) -> {
            var w = server.getLevel(L);
            var e = stone.apply(p);
            StringBuilder b = new StringBuilder("q243 " + what + ": awaited " + e.attendus() + ", here");
            for (java.util.UUID u : e.soldats()) {
                var m = (dev.behemothmoon.creature.BehemoonCreature) w.getEntity(u);
                b.append(m == null ? " ?" : String.format(" %s#%d(%.1f %.1f %.1f, %.0f)", m.baseSpecies().id.split("_")[m.baseSpecies().id.startsWith("gard") ? 1 : 0], m.rang, m.getX() - p.getX() - 0.5, m.getY() - p.getY() - 1, m.getZ() - p.getZ() - 0.5, net.minecraft.util.Mth.wrapDegrees(m.yBodyRot)));
            }
            log(b.toString());
        };
        BlockPos a = new BlockPos(x, fy, z + 12);
        // a flat place, lit, without anyone
        say239(server, p -> {
            var w = server.getLevel(L);
            for (BlockPos q : BlockPos.betweenClosed(x - 30, fy, z - 10, x + 60, fy + 12, z + 60)) {
                w.setBlock(q, q.getY() == fy ? net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
            w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
            p.getInventory().clearContent();
        }, 20);
        if (part.equals("q243") || part.startsWith("q243a")) {
            say239(server, p -> { // set down by hand, looking south: its arrow goes south
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                look(server, new Vec3(x + 0.5, y, z + 8.5), new Vec3(x + 0.5, fy, z + 12.5));
                server.getLevel(L).setBlock(a, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                p.setYRot(0);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModItems.RONDE_LEGION.get()));
                var r = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(a), net.minecraft.core.Direction.UP, a, false)));
                log("q243 set: " + r + " " + server.getLevel(L).getBlockState(a));
            }, 10);
            java.util.function.Consumer<ServerPlayer> click = p -> log("q243 click in " + p.gameMode.getGameModeForPlayer() + ": " + server.getLevel(L).getBlockState(a).use(server.getLevel(L), p, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(a).add(0, 0.5, 0), net.minecraft.core.Direction.UP, a, false)));
            say239(server, ServerPlayer::closeContainer, 2);
            say239(server, p -> survive239(p), 6);
            say239(server, click, 12);
            STEPS.add(mc2 -> {
                log("q243 menu in survival: " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()) + ", hardness " + server.getLevel(L).getBlockState(a).getDestroySpeed(server.getLevel(L), a));
                return 2;
            });
            say239(server, p -> {
                p.gameMode.destroyBlock(a);
                log("q243 broken in survival: " + server.getLevel(L).getBlockState(a).isAir());
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                look(server, new Vec3(x + 0.5, y, z + 8.5), new Vec3(x + 0.5, fy, z + 12.5));
            }, 10);
            if (true) { // (whatever became of it: the test goes on with a stone)
                say239(server, p -> {
                    if (server.getLevel(L).getBlockState(a).isAir()) {
                        server.getLevel(L).setBlock(a, dev.behemothmoon.registry.ModBlocks.RONDE_LEGION.get().defaultBlockState().setValue(dev.behemothmoon.ronde.PierreDeRonde.FACING, net.minecraft.core.Direction.SOUTH), 3);
                    }
                }, 4);
            }
            say239(server, click, 16);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_menu_vide"));
            int[][] who = {{0, 3}, {1, 1}, {8, 1}};
            for (int[] w : who) {
                STEPS.add(mc2 -> {
                    RondeEcran.choisir(w[0], w[1], 0);
                    return 14;
                });
            }
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_menu_garde"));
            say239(server, p -> say.accept("just chosen", a), 160);
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                return 2;
            });
            say239(server, p -> {
                say.accept("on guard", a);
                look(server, new Vec3(x + 5.5, y + 2.4, z + 21.5), new Vec3(x + 0.5, y + 0.8, z + 13.5));
            }, 24);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_garde"));
            say239(server, p -> look(server, new Vec3(x + 0.5, y, z + 8.5), new Vec3(x + 0.5, fy, z + 12.5)), 6);
            say239(server, click, 14);
            STEPS.add(mc2 -> {
                RondeEcran.choisir(8, 0, 1);
                return 14;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_menu_rode"));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                return 2;
            });
            for (int i = 0; i < 4; i++) {
                say239(server, p -> say.accept("roaming", a), 120);
            }
            // the way: a loop of 60 blocks walked on foot, three blocks a second and a half
            say239(server, p -> look(server, new Vec3(x + 0.5, y, z + 8.5), new Vec3(x + 0.5, fy, z + 12.5)), 4);
            say239(server, click, 14);
            STEPS.add(mc2 -> {
                if (mc2.screen instanceof RondeEcran e) {
                    e.children().stream().filter(b -> b instanceof net.minecraft.client.gui.components.AbstractButton q && q.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("behemothmoon.ronde.mode.2").getString()))
                            .findFirst().ifPresent(b -> ((net.minecraft.client.gui.components.AbstractButton) b).onPress());
                }
                return 6;
            });
            double[][] way = {{0, 0}, {14, 0}, {14, 20}, {-8, 20}, {-8, 4}, {-2, 1}};
            for (int i = 0; i + 1 < way.length; i++) {
                double[] u = way[i], v = way[i + 1];
                int n = (int) Math.ceil(Math.hypot(v[0] - u[0], v[1] - u[1]) / 1.0);
                for (int k = 0; k <= n; k++) {
                    double f = k / (double) n;
                    say239(server, p -> {
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();
                        p.connection.teleport(x + 0.5 + u[0] + (v[0] - u[0]) * f, y, z + 16.5 + u[1] + (v[1] - u[1]) * f, (float) Math.toDegrees(Math.atan2(-(v[0] - u[0]), v[1] - u[1])), 12);
                    }, 3);
                }
            }
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_trace"));
            say239(server, p -> log("q243 tracing: " + dev.behemothmoon.ronde.Traces.trace(p) + ", on the ground " + p.onGround()), 2);
            STEPS.add(mc2 -> {
                mc2.options.keyShift.setDown(true);
                return 24;
            });
            STEPS.add(mc2 -> {
                mc2.options.keyShift.setDown(false);
                return 10;
            });
            say239(server, p -> log("q243 tracing after crouching: " + dev.behemothmoon.ronde.Traces.trace(p) + ", way " + stone.apply(a).consigne().chemin().size() + " points, loop " + stone.apply(a).consigne().boucle()), 4);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_menu_ronde"));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                return 2;
            });
            say239(server, p -> look(server, new Vec3(x + 3.5, y + 13, z + 2.5), new Vec3(x + 3.5, y, z + 24.5)), 10);
            for (int i = 0; i < 8; i++) {
                final int k = i;
                say239(server, p -> say.accept("in a column " + k * 6 + " s", a), 120);
                if (i == 2 || i == 5) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q243_colonne_" + k));
                }
            }
            say239(server, p -> { // apart, and one of them falls: his place waits
                var w = server.getLevel(L);
                var t = stone.apply(a).saveWithFullMetadata();
                t.putBoolean("Colonne", false);
                stone.apply(a).load(t);
            }, 400);
            say239(server, p -> say.accept("apart", a), 10);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_espaces"));
            say239(server, p -> {
                var w = server.getLevel(L);
                w.getEntity(stone.apply(a).soldats().get(0)).kill();
            }, 60);
            say239(server, p -> say.accept("one has fallen", a), 10);
            say239(server, p -> { // the days pass
                var t = stone.apply(a).saveWithFullMetadata();
                t.getList("Morts", 10).forEach(m -> ((net.minecraft.nbt.CompoundTag) m).putLong("Retour", server.getLevel(L).getGameTime() + 30));
                stone.apply(a).load(t);
            }, 80);
            say239(server, p -> say.accept("the relief has come", a), 4);
        }
        if (part.equals("q243") || part.startsWith("q243b")) {
            BlockPos b = new BlockPos(x - 6, fy, z + 6);
            say239(server, p -> {
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var w = server.getLevel(L);
                w.setBlock(b, dev.behemothmoon.registry.ModBlocks.RONDE_LEGION.get().defaultBlockState().setValue(dev.behemothmoon.ronde.PierreDeRonde.FACING, net.minecraft.core.Direction.EAST), 3);
                var t = stone.apply(b).saveWithFullMetadata();
                t.putIntArray("Nombre", new int[]{2, 1, 0, 0, 0, 0, 0, 0, 0});
                t.putInt("Mode", 2);
                t.putBoolean("Colonne", true);
                t.putInt("Releve", 3);
                var l = new net.minecraft.nbt.ListTag(); // (ahead, up, to the right)
                for (int[] q : new int[][]{{2, 1, 0}, {6, 1, 0}, {10, 1, 0}, {10, 1, 4}, {10, 1, 8}}) {
                    l.add(net.minecraft.nbt.NbtUtils.writeBlockPos(new BlockPos(q[0], q[1], q[2])));
                }
                t.put("Chemin", l);
                stone.apply(b).load(t);
                look(server, new Vec3(x + 0.5, y + 14, z - 6), new Vec3(x + 12.5, y, z + 20.5));
            }, 200);
            say239(server, p -> {
                say.accept("the first building", b);
                log("q243 its way: " + stone.apply(b).consigne().chemin().stream().map(q -> q.subtract(b).toShortString()).toList());
                var w = server.getLevel(L);
                var s = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
                s.fillFromWorld(w, new BlockPos(x - 8, fy, z + 2), new net.minecraft.core.Vec3i(20, 6, 20), true, null); // (with its soldiers in it, on purpose)
                var nbt = s.save(new net.minecraft.nbt.CompoundTag());
                log("q243 saved with " + nbt.getList("entities", 10).size() + " creatures");
                int i = 0;
                for (var o : new Object[][]{{net.minecraft.world.level.block.Rotation.CLOCKWISE_90, net.minecraft.world.level.block.Mirror.NONE, new BlockPos(x + 52, fy, z + 2)},
                        {net.minecraft.world.level.block.Rotation.NONE, net.minecraft.world.level.block.Mirror.LEFT_RIGHT, new BlockPos(x + 32, fy, z + 50)}}) {
                    var c = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
                    c.load(w.holderLookup(net.minecraft.core.registries.Registries.BLOCK), nbt.copy());
                    var set = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation((net.minecraft.world.level.block.Rotation) o[0]).setMirror((net.minecraft.world.level.block.Mirror) o[1]).setIgnoreEntities(false);
                    c.placeInWorld(w, (BlockPos) o[2], (BlockPos) o[2], set, w.random, 2);
                }
            }, 200);
            say239(server, p -> look(server, new Vec3(x + 20.5, y + 14, z + 8), new Vec3(x + 34.5, y, z + 34.5)), 300); // (within 64 blocks of the three)
            for (int r = 0; r < 2; r++) {
                final int k = r;
                say239(server, p -> {
                    var w = server.getLevel(L);
                    for (BlockPos q : BlockPos.betweenClosed(x - 30, fy, z - 10, x + 60, fy, z + 60)) {
                        if (w.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.RONDE_LEGION.get()) && !q.equals(a)) {
                            BlockPos s = q.immutable();
                            say.accept("stone at " + s.subtract(b).toShortString() + " " + w.getBlockState(s).getValue(dev.behemothmoon.ronde.PierreDeRonde.FACING) + " mirrored " + w.getBlockState(s).getValue(dev.behemothmoon.ronde.PierreDeRonde.MIROIR), s);
                            log("q243 its way: " + stone.apply(s).consigne().chemin().stream().map(c -> c.subtract(s).toShortString()).toList());
                        }
                    }
                    log("q243 the Legion here in all: " + w.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(new BlockPos(x + 15, y, z + 25)).inflate(70, 30, 70)).size());
                }, 10);
                if (k == 0) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q243_batiments"));
                    say239(server, p -> p.connection.teleport(x + 700.5, y + 60, z + 0.5, 0, 0), 500); // far away: they sleep
                    say239(server, p -> look(server, new Vec3(x + 0.5, y + 14, z - 6), new Vec3(x + 12.5, y, z + 20.5)), 400);
                }
            }
        }
        if (part.equals("q243") || part.startsWith("q243c")) {
            BlockPos v = new BlockPos(x + 4, fy, z + 30);
            say239(server, p -> {
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var w = server.getLevel(L);
                w.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(120)).forEach(m -> {
                    m.pierre = null;
                    m.discard();
                });
                for (BlockPos q : BlockPos.betweenClosed(x - 30, fy, z - 10, x + 60, fy, z + 60)) {
                    if (w.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.RONDE_LEGION.get())) {
                        w.setBlock(q, net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                    }
                }
                w.setBlock(v, dev.behemothmoon.registry.ModBlocks.RONDE_VAL.get().defaultBlockState().setValue(dev.behemothmoon.ronde.PierreDeRonde.FACING, net.minecraft.core.Direction.NORTH), 3);
                look(server, new Vec3(x + 4.5, y + 3, z + 18.5), new Vec3(x + 4.5, y + 0.5, z + 29.5));
            }, 10);
            say239(server, p -> server.getLevel(L).getBlockState(v).use(server.getLevel(L), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(v), net.minecraft.core.Direction.UP, v, false)), 14);
            for (int i = 0; i < 9; i++) {
                final int k = i;
                STEPS.add(mc2 -> {
                    RondeEcran.choisir(k, 1, 0);
                    return 8;
                });
            }
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_menu_val"));
            say239(server, p -> { }, 200);
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                return 6;
            });
            say239(server, p -> {
                say.accept("the Val on guard", v);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModItems.RONDE_VAL.get()));
            }, 30);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q243_val"));
            say239(server, p -> { // a foe: they go, then come back to their places
                var w = server.getLevel(L);
                for (int i = 0; i < 3; i++) {
                    var h = net.minecraft.world.entity.EntityType.HUSK.create(w);
                    h.moveTo(x + 2.5 + i * 2, y, z + 16.5, 0, 0);
                    w.addFreshEntity(h);
                }
            }, 60);
            say239(server, p -> say.accept("fighting", v), 500);
            say239(server, p -> {
                say.accept("back on guard", v);
                log("q243 foes left: " + server.getLevel(L).getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(60)).size());
                server.getLevel(L).setBlock(v, net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
            }, 10);
            say239(server, p -> log("q243 the stone taken away, soldiers left: " + server.getLevel(L).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(80)).size()), 4);
        }
        if (part.startsWith("q243d")) { // /kharzuul arene then vaincre, nothing in between: in creative, then in survival
            for (int turn = 0; turn < 2; turn++) {
                final int k = turn;
                say239(server, p -> {
                    if (k == 0) {
                        look(server, new Vec3(x + 0.5, y, z - 1.5), new Vec3(x + 0.5, y + 1, z + 8));
                        p.getInventory().clearContent();
                    }
                    if (k == 0) {
                        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    } else {
                        survive239(p);
                    }
                    server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon kharzuul arene");
                }, 100);
                say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon kharzuul vaincre"), 900);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q243_butin_" + k));
                say239(server, p -> log("q243 beaten " + (k == 0 ? "in creative" : "in survival") + ": in his bag " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList() + ", levels " + p.experienceLevel), 4);
            }
        }
    }

    /** v2.40.0: armour of any mod without a cap, the statue Fenwillow, what Khar'Zuul leaves (q242a, b, c; q242: all). */
    private static void reunion242(MinecraftServer server, int x, int y, int z, String part) {
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            return 2;
        });
        if (part.equals("q242") || part.startsWith("q242a")) {
            say239(server, p -> {
                p.getInventory().clearContent();
                dress238(p, "");
                survive239(p);
            }, 10);
            for (int points : new int[]{0, 20, 30, 34, 42, 60, 100}) {
                // (a suit that is not ours: the game's own iron, that says "points" as any mod's would)
                say239(server, p -> {
                    dress238(p, "");
                    if (points > 0) {
                        var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                        var things = new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_HELMET, net.minecraft.world.item.Items.IRON_CHESTPLATE, net.minecraft.world.item.Items.IRON_LEGGINGS, net.minecraft.world.item.Items.IRON_BOOTS};
                        for (int i = 0; i < 4; i++) {
                            var s = new net.minecraft.world.item.ItemStack(things[i]);
                            s.addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, new net.minecraft.world.entity.ai.attributes.AttributeModifier(java.util.UUID.randomUUID(), "essai", points / 4.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION), slots[i]);
                            s.addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS, new net.minecraft.world.entity.ai.attributes.AttributeModifier(java.util.UUID.randomUUID(), "essai", 3, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION), slots[i]);
                            p.setItemSlot(slots[i], s);
                        }
                    }
                }, 14);
                say239(server, p -> {
                    var from = foe(server.getLevel(Behemoon.LEVEL), net.minecraft.world.entity.EntityType.HUSK, x + 0.5, y, z + 12, 20, false);
                    var life = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    life.setBaseValue(2000);
                    p.setInvulnerable(false);
                    StringBuilder b = new StringBuilder(String.format("q242 it says %d: worn %.0f, toughness %.0f, shown %d;", points, p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS), p.getArmorValue()));
                    for (float hit : new float[]{10, 40, 100, 300}) {
                        p.setHealth(2000);
                        p.invulnerableTime = 0;
                        p.hurt(p.damageSources().mobAttack(from), hit);
                        b.append(String.format(" %.0f -> %.2f", hit, 2000 - p.getHealth()));
                    }
                    p.setInvulnerable(true);
                    life.setBaseValue(20);
                    p.setHealth(20);
                    from.discard();
                    log(b + " (Apothic " + net.minecraftforge.fml.ModList.get().isLoaded("attributeslib") + ")");
                }, 2);
            }
            say239(server, p -> dress238(p, ""), 4);
        }
        if (part.equals("q242") || part.startsWith("q242b")) {
            var statue = dev.behemothmoon.registry.ModBlocks.STATUE_FENWILLOW.get();
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    var p = server.getPlayerList().getPlayers().get(0);
                    int i = 0;
                    for (float yaw : new float[]{0, 90, 180, 270}) { // set down by hand, on each side
                        BlockPos at = new BlockPos(x - 3 + 2 * i++, y - 1, z + 4);
                        p.setYRot(yaw);
                        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(statue));
                        var r = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(at.above()), net.minecraft.core.Direction.UP, at, false)));
                        log("q242 statue " + yaw + ": " + r + " " + l.getBlockState(at.above()) + " / " + l.getBlockState(at.above(2)) + ", left in hand " + p.getMainHandItem().getCount());
                    }
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                });
                return 30;
            });
            double[][] eyes = {{0.5, 0.3, -0.6, 0.5, 0.9, 4.5}, {-2.5, 0.0, 2.6, -2.5, 0.9, 4.5}, {-1.4, -0.2, 2.9, -2.5, 0.8, 4.5}, {-2.5, 0.2, 3.3, -2.5, 1.55, 4.5}, {3.5, 0.0, 2.6, 3.5, 0.9, 4.5}, {0.5, 1.2, 9.5, 0.5, 0.9, 4.5}, {0.5, 3.0, -9.0, 0.5, 0.9, 4.5}};
            for (int i = 0; i < eyes.length; i++) {
                double[] e = eyes[i];
                final int k = i;
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> look(server, new Vec3(x + e[0], y + e[1], z + e[2]), new Vec3(x + e[3], y + e[4], z + e[5])));
                    return 16;
                });
                STEPS.add(mc2 -> shot(mc2, "scarlet_q242_statue_" + k));
            }
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    var p = server.getPlayerList().getPlayers().get(0);
                    var area = new net.minecraft.world.phys.AABB(x - 6, y - 2, z, x + 8, y + 5, z + 9);
                    java.util.function.Supplier<Integer> fallen = () -> {
                        var li = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area, q -> q.getItem().is(statue.asItem()));
                        int n = li.stream().mapToInt(q -> q.getItem().getCount()).sum();
                        li.forEach(net.minecraft.world.entity.Entity::discard);
                        return n;
                    };
                    var mode = p.gameMode.getGameModeForPlayer();
                    BlockPos a = new BlockPos(x - 3, y, z + 4), b = a.east(2), c = a.east(4), d = a.east(6);
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.gameMode.destroyBlock(a.above());
                    log("q242 upper half broken in survival: " + l.getBlockState(a).isAir() + l.getBlockState(a.above()).isAir() + ", items " + fallen.get());
                    p.gameMode.destroyBlock(b);
                    log("q242 lower half broken in survival: " + l.getBlockState(b).isAir() + l.getBlockState(b.above()).isAir() + ", items " + fallen.get());
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.gameMode.destroyBlock(c.above());
                    log("q242 broken in creative: " + l.getBlockState(c).isAir() + l.getBlockState(c.above()).isAir() + ", items " + fallen.get());
                    p.setGameMode(mode);
                    l.setBlockAndUpdate(d.below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    log("q242 ground taken away: " + l.getBlockState(d).isAir() + l.getBlockState(d.above()).isAir() + ", items " + fallen.get());
                    l.setBlockAndUpdate(d.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                    log("q242 recipe: " + server.getRecipeManager().byKey(BehemothMoon.id("val/fenwillow")).map(q -> q.getResultItem(l.registryAccess()).toString()).orElse("none"));
                });
                return 4;
            });
        }
        if (part.startsWith("q242d")) { // the throne, his last phase, his departure: what a true player holds at the end (twice)
            for (int turn = 0; turn < 2; turn++) {
                final int k = turn;
                say239(server, p -> {
                    if (k == 0) {
                        look(server, new Vec3(x + 0.5, y, z - 1.5), new Vec3(x + 0.5, y + 1, z + 8));
                        p.getInventory().clearContent();
                    }
                    survive239(p);
                    server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon kharzuul " + (k == 0 ? "arene" : "trone"));
                }, 160);
                say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon kharzuul phase 6"), 160);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q242_phase6_" + k));
                say239(server, p -> server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "behemothmoon kharzuul vaincre"), 500);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q242_depart_" + k));
                say239(server, p -> { }, 420);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q242_parti_" + k));
                say239(server, p -> log("q242 end of the fight " + (k + 1) + ": in his bag " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList() + ", levels " + p.experienceLevel + ", first victory "
                        + p.getAdvancements().getOrStartProgress(server.getAdvancements().getAdvancement(BehemothMoon.id("kharzuul_first_victory"))).isDone()), 4);
            }
        }
        if (part.equals("q242") || part.startsWith("q242c")) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var p = server.getPlayerList().getPlayers().get(0);
                    var w = server.overworld();
                    for (String t : new String[]{"khar_zuul", "khar_zuul_normal", "khar_zuul_difficile", "khar_zuul_cauchemar"}) {
                        var count = new java.util.TreeMap<String, Integer>();
                        for (int i = 0; i < 4000; i++) {
                            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(w).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.position()).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
                            server.getLootData().getLootTable(BehemothMoon.id("butin/" + t)).getRandomItemsRaw(new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(null), s -> count.merge(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem()).getPath(), s.getCount(), Integer::sum));
                        }
                        log("q242 4000 times " + t + ": " + count);
                    }
                    p.getInventory().clearContent();
                    for (var d : new dev.behemothmoon.kharzuul.Durete[]{dev.behemothmoon.kharzuul.Durete.PREMIERE, dev.behemothmoon.kharzuul.Durete.PREMIERE, dev.behemothmoon.kharzuul.Durete.NORMAL, dev.behemothmoon.kharzuul.Durete.CAUCHEMAR, dev.behemothmoon.kharzuul.Durete.CAUCHEMAR}) {
                        log("q242 left after " + d + ": " + dev.behemothmoon.kharzuul.Revanche.laisser(w, p, d, new java.util.ArrayList<>()));
                    }
                    log("q242 in his bag: " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList());
                });
                mc2.options.hideGui = false;
                return 10;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q242_message"));
            for (String id : new String[]{"khar_zuul_spawn_egg", "khar_zuul_bow", "khar_zuul_meteor"}) {
                screen235("butin_" + id, mc2 -> {
                    try {
                        dev.behemothmoon.compat.BehemoonJei.montrerButin(id);
                    } catch (Throwable t) {
                        log("q242 jei: " + t);
                    }
                }, 20);
            }
        }
    }

    /** v2.38.2: the auras hang on the body, and the water no longer comes over them (part q241: the game's own way; q241ef: Epic Fight's battle mode). */
    private static void colle241(MinecraftServer server, int x, int y, int z, String part) {
        var back = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
        var front = net.minecraft.client.CameraType.THIRD_PERSON_FRONT;
        boolean battle = part.contains("ef");
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            return 2;
        });
        say239(server, p -> { // a causeway between two basins, glass and chests along it
            command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x - 20, y - 2, z - 12, x + 20, y - 2, z + 30));
            command(server, String.format("fill %d %d %d %d %d %d minecraft:water", x - 20, y - 1, z - 12, x - 2, y - 1, z + 30));
            command(server, String.format("fill %d %d %d %d %d %d minecraft:water", x + 2, y - 1, z - 12, x + 20, y - 1, z + 30));
            command(server, String.format("fill %d %d %d %d %d %d minecraft:water", x - 1, y - 1, z + 7, x + 1, y - 1, z + 30));
            command(server, String.format("fill %d %d %d %d %d %d minecraft:light_blue_stained_glass", x + 3, y, z + 4, x + 3, y, z + 5));
            command(server, String.format("fill %d %d %d %d %d %d minecraft:chest", x + 3, y, z + 6, x + 3, y, z + 8));
            p.getInventory().clearContent();
            dress238(p, "");
            survive239(p);
            command(server, "epicfight mode " + (battle ? "epicfight" : "vanilla") + " @a");
        }, 30);
        for (String v : new String[]{"khar_zuul", "legion", "ysmera", "thalven", "korvath"}) {
            for (boolean low : new boolean[]{false, true}) {
                String n = "scarlet_q241_" + v + (low ? "_accroupi" : "_debout");
                say239(server, p -> {
                    look(server, new Vec3(x + 0.5, y, z + 5.5), new Vec3(x + 0.5, y - 3.4, z + 14.5));
                    dress238(p, v);
                }, 24);
                STEPS.add(mc2 -> {
                    mc2.options.keyShift.setDown(low);
                    return low ? 14 : 2;
                });
                camera238(back);
                STEPS.add(mc2 -> shot(mc2, n + "_dos"));
                camera238(front);
                say239(server, p -> look(server, new Vec3(x + 0.5, y, z + 5.5), new Vec3(x + 0.5, y + 4.4, z + 14.5)), 6);
                STEPS.add(mc2 -> shot(mc2, n + "_face"));
                eye238 = new Vec3(-4.6, 1.4, 5);
                side238(server, x, y, z);
                STEPS.add(mc2 -> shot(mc2, n + "_cote"));
                eye238 = null;
                side238(server, x, y, z);
                STEPS.add(mc2 -> {
                    log("q241 " + v + (low ? " crouching" : " standing") + ": auras " + HeritageAura.auras + ", on their bones " + HeritageAura.tenues);
                    mc2.options.keyShift.setDown(false);
                    return 2;
                });
            }
            // (he runs along the causeway, seen from the side: his eyes stay on the water)
            say239(server, p -> look(server, new Vec3(x + 0.5, y, z - 5.5), new Vec3(x - 8.5, y - 2.6, z - 5.5)), 10);
            camera238(back);
            STEPS.add(mc2 -> {
                mc2.options.keyLeft.setDown(true);
                return 18;
            });
            for (int i = 0; i < 2; i++) {
                final int k = i;
                STEPS.add(mc2 -> shot(mc2, "scarlet_q241_" + v + "_course_cote_" + k));
            }
            STEPS.add(mc2 -> {
                log("q241 " + v + " running: auras " + HeritageAura.auras + ", on their bones " + HeritageAura.tenues);
                mc2.options.keyLeft.setDown(false);
                return 6;
            });
        }
        say239(server, p -> dress238(p, ""), 4);
    }

    /** v2.38.1: the five suits drawn by Epic Fight in its battle mode (Alexandre's crash of 26/12: a leaning face has no direction for it). */
    private static void combat240(MinecraftServer server, int x, int y, int z, String part) {
        var back = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
        var front = net.minecraft.client.CameraType.THIRD_PERSON_FRONT;
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            return 2;
        });
        say239(server, p -> {
            p.getInventory().clearContent();
            dress238(p, "");
            look(server, new Vec3(x + 0.5, y, z - 1.5), new Vec3(x + 0.5, y + 1.0, z + 10.5));
            survive239(p);
            command(server, "epicfight mode epicfight @a");
        }, 20);
        String[] suits = part.length() > 5 ? new String[]{part.substring(4)} : new String[]{"ysmera", "thalven", "korvath", "legion", "khar_zuul"};
        for (String v : suits) {
            // the chestplate alone first, as he put it on
            camera238(front);
            say239(server, p -> {
                dress238(p, "");
                look(server, new Vec3(x + 0.5, y, z - 1.5), new Vec3(x + 0.5, y + 1.0, z + 10.5));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, it238(v + "_chestplate"));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            }, 14);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_plastron"));
            say239(server, p -> dress238(p, v), 14);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_face"));
            camera238(back);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_dos"));
            STEPS.add(mc2 -> {
                mc2.options.keyShift.setDown(true);
                return 14;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_accroupi"));
            STEPS.add(mc2 -> {
                mc2.options.keyShift.setDown(false);
                mc2.options.keyUp.setDown(true);
                mc2.player.setSprinting(true);
                return 24;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_course"));
            camera238(front);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_course_face"));
            STEPS.add(mc2 -> {
                mc2.options.keyUp.setDown(false);
                return 10;
            });
            STEPS.add(mc2 -> {
                net.minecraft.client.KeyMapping.click(mc2.options.keyAttack.getKey());
                mc2.options.keyAttack.setDown(true);
                return 5;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_coup"));
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
            STEPS.add(mc2 -> {
                mc2.options.keyAttack.setDown(false);
                mc2.options.hideGui = false;
                return 24;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_yeux"));
            STEPS.add(mc2 -> {
                mc2.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc2.player));
                return 6;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q240_" + v + "_inventaire"));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                mc2.options.hideGui = true;
                log("q240 " + v + ": drawn by Epic Fight " + mailles240(v) + "faces " + HeritageArmorModel.Cubes.donnees + ", cut " + HeritageArmorModel.Cubes.coupees + ", without direction " + HeritageArmorModel.Cubes.sansDirection);
                return 2;
            });
        }
        say239(server, p -> {
            dress238(p, "");
            command(server, "epicfight mode vanilla @a");
        }, 4);
    }

    /** Which of the four pieces Epic Fight has made its own of. */
    private static String mailles240(String suit) {
        StringBuilder b = new StringBuilder();
        for (String piece : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
            Object mesh = null;
            try {
                Class<?> c = Class.forName("yesman.epicfight.client.renderer.patched.layer.WearableItemLayer");
                for (var m : c.getMethods()) {
                    if (m.getName().equals("getCachedModel") && m.getParameterCount() == 1) {
                        mesh = m.invoke(null, it238(suit + "_" + piece).getItem());
                    }
                }
            } catch (ReflectiveOperationException | LinkageError e) {
                return e.toString();
            }
            b.append(piece).append(mesh != null ? " yes, " : " NO, ");
        }
        return b.toString();
    }

    private static void lord239(MinecraftServer server, int x, int y, int z, Runnable clear, String part) {
        var back = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
        var front = net.minecraft.client.CameraType.THIRD_PERSON_FRONT;
        if (part.startsWith("q239a")) { // what hangs on the body, and the bow in the hand
            String[][] bars = {{"legion_sword"}, {"korvath_hammer"}, {"khar_zuul_bow"}, {"thalven_claw", "ysmera_grimoire", "ysmera_bracelet", "korvath_hammer", "khar_zuul_bow", "legion_sword"}};
            STEPS.add(mc2 -> {
                SurLeCorps.sonde = SurLeCorps.essai = true;
                mc2.options.hideGui = true;
                return 2;
            });
            say239(server, p -> {
                dress238(p, "");
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.4, z + 10.5));
                survive239(p);
            }, 10);
            for (int i = 0; i < bars.length; i++) {
                String[] bar = bars[i];
                final int n = i;
                camera238(back);
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        ServerPlayer p = sp(server);
                        p.getInventory().clearContent();
                        for (int k = 0; k < bar.length; k++) {
                            p.getInventory().setItem(3 + k, it238(bar[k]));
                        }
                    });
                    mc2.player.getInventory().selected = 0;
                    return 24;
                });
                STEPS.add(mc2 -> shot(mc2, "scarlet_q239_porte_" + n + "_dos"));
            }
            camera238(front);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_porte_face"));
            STEPS.add(mc2 -> {
                SurLeCorps.essai = false;
                return 2;
            });
            // the bow, as the game's own
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                return 2;
            });
            for (String bow : new String[]{"minecraft:bow", "khar_zuul_bow"}) {
                say239(server, p -> {
                    p.getInventory().clearContent();
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow.contains(":") ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW) : it238(bow));
                    p.getInventory().setItem(20, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 64));
                }, 10);
                String name = bow.contains(":") ? "vanilla" : "astres";
                for (var cam : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.FIRST_PERSON, front, back}) {
                    camera238(cam);
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q239_arc_" + name + "_" + cam.ordinal() + "_repos"));
                    STEPS.add(mc2 -> {
                        mouse238(1, 1);
                        return 26;
                    });
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q239_arc_" + name + "_" + cam.ordinal() + "_bande"));
                    STEPS.add(mc2 -> {
                        mouse238(1, 0);
                        return 12;
                    });
                }
            }
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (part.startsWith("q239b")) { // the powers, on anyone
            double[][] near = {{0, 2.6}, {1.6, 2.8}, {-1.6, 3.0}}, far = {{0, 9}, {2.4, 10}, {-2.4, 10}};
            camera238(back);
            power238(server, x, y, z, "9_griffe", "thalven_claw", "", "", near, false, 1, new int[]{9}, false);
            power238(server, x, y, z, "9_marteau", "korvath_hammer", "", "", far, false, 14, new int[]{}, false);
            power238(server, x, y, z, "9_cor", "korvath_horn", "", "", near, false, 26, new int[]{}, false);
            power238(server, x, y, z, "9_grimoire", "ysmera_grimoire", "", "", far, false, 1, new int[]{20}, false);
            power238(server, x, y, z, "9_eclairs", "ysmera_grimoire", "", "", far, true, 1, new int[]{21}, false);
            power238(server, x, y, z, "9_bracelet", "ysmera_bracelet", "", "", new double[][]{{-1.0, 6}, {1.0, 7}}, false, 1, new int[]{50, 110}, true);
            power238(server, x, y, z, "9_espadon", "legion_sword", "", "", new double[][]{{0, 2.6}, {0.4, 12}, {4, 9}}, false, 1, new int[]{13, 18}, false);
            power238(server, x, y, z, "9_dragon", "legion_sword", "legion_dragon", "", new double[][]{{0, 15}, {2.4, 12}, {-1.0, 6}}, false, 104, new int[]{4, 10, 24, 60}, false);
            power238(server, x, y, z, "9_coeur", "khar_zuul_heart", "", "", new double[][]{{0, 2.6}, {4, 5}, {-5, -4}}, false, 60, new int[]{20, 64}, false);
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                return 2;
            });
            power238(server, x, y, z, "9_pp_dragon", "legion_sword", "legion_dragon", "", far, false, 60, new int[]{1, 10, 40}, false);
            power238(server, x, y, z, "9_pp_coeur", "khar_zuul_heart", "", "", near, false, 40, new int[]{20}, false);
            eye238 = new Vec3(-9, 2.6, 6);
            power238(server, x, y, z, "9_cote_dragon", "legion_sword", "legion_dragon", "", new double[][]{{0, 15}, {2.4, 12}}, false, 104, new int[]{16, 40}, false);
            eye238 = null;
            side238(server, x, y, z);
            // the bow: an ordinary arrow, then a poisoned one; what it costs
            for (String kind : new String[]{"simple", "poison", "proche"}) {
                eye238 = new Vec3(-8, 2.2, 7);
                power238(server, x, y, z, "9_prepare", "khar_zuul_bow", "", "", kind.equals("proche") ? new double[][]{{0, 4}} : new double[][]{{0, 20}}, false, 0, new int[]{}, false);
                eye238 = null;
                say239(server, p -> {
                    var a = kind.equals("poison") ? net.minecraft.world.item.alchemy.PotionUtils.setPotion(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TIPPED_ARROW, 5), net.minecraft.world.item.alchemy.Potions.STRONG_SLOWNESS) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 5);
                    p.getInventory().setItem(20, a);
                    FOES238.stream().filter(f -> !(f instanceof net.minecraft.world.entity.decoration.ArmorStand)).forEach(f -> f.setHealth(2000));
                }, 6);
                STEPS.add(mc2 -> {
                    mouse238(1, 1);
                    return 23;
                });
                STEPS.add(mc2 -> {
                    mouse238(1, 0);
                    return 2;
                });
                STEPS.add(mc2 -> kind.equals("simple") ? 2 : kind.equals("poison") ? 3 : 0);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q239_tir_" + kind));
                STEPS.add(mc2 -> 24);
                say239(server, p -> log("q239 bow " + kind + ": lost " + FOES238.stream().filter(f -> !(f instanceof net.minecraft.world.entity.decoration.ArmorStand)).map(f -> String.format("%.0f", 2000 - f.getHealth())).toList() + ", effects " + FOES238.stream().map(f -> f.getActiveEffects().toString()).toList() + ", arrows left " + p.getInventory().getItem(20).getCount()
                        + ", recharge " + p.getCooldowns().getCooldownPercent(p.getMainHandItem().getItem(), 0)), 2);
            }
            // anyone may be struck; one's own are spared
            say239(server, p -> {
                FOES238.forEach(net.minecraft.world.entity.Entity::discard);
                FOES238.clear();
                var l = server.getLevel(Behemoon.LEVEL);
                var cow = foe(l, net.minecraft.world.entity.EntityType.COW, x + 0.5, y, z + 5, 2000, false);
                var villager = foe(l, net.minecraft.world.entity.EntityType.VILLAGER, x + 2.5, y, z + 5, 2000, false);
                var golem = foe(l, net.minecraft.world.entity.EntityType.IRON_GOLEM, x - 2.5, y, z + 5, 2000, false);
                var wolf = (net.minecraft.world.entity.animal.Wolf) foe(l, net.minecraft.world.entity.EntityType.WOLF, x + 0.5, y, z + 3, 2000, false);
                wolf.tame(p);
                FOES238.addAll(java.util.List.of(cow, villager, golem, wolf));
                log("q239 may be struck: " + FOES238.stream().map(f -> f.getType().toShortString() + " " + dev.behemothmoon.heritage.Pouvoirs.victime(p, f)).toList());
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238("ysmera_grimoire"));
                p.getCooldowns().removeCooldown(dev.behemothmoon.heritage.Heritages.objet("ysmera_grimoire"));
            }, 10);
            STEPS.add(mc2 -> {
                mouse238(1, 1);
                return 2;
            });
            STEPS.add(mc2 -> {
                mouse238(1, 0);
                return 40;
            });
            say239(server, p -> log("q239 the grimoire on peaceful ones: " + FOES238.stream().map(f -> f.getType().toShortString() + String.format(" %.0f", 2000 - f.getHealth())).toList()), 2);
            clear.run();
        }
        if (part.startsWith("q239g")) { // Ysmera's magic and the chains, under a shader pack too
            eye238 = new Vec3(-6, 2.4, 5);
            power238(server, x, y, z, "9_chaines", "ysmera_bracelet", "", "", new double[][]{{0, 6}, {2.5, 8}}, false, 1, new int[]{45}, false);
            eye238 = null;
            side238(server, x, y, z);
            clear.run();
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
            say239(server, p -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var c = dev.behemothmoon.registry.ModCreatures.TYPES.get("ysmera").get().create(l);
                c.moveTo(x + 0.5, y, z + 13.5, 180, 0);
                l.addFreshEntity(c);
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 2, z + 13.5));
                survive239(p);
                c.hurt(p.damageSources().playerAttack(p), 5);
            }, 60);
            for (int i = 0; i < 8; i++) {
                final int n = i;
                STEPS.add(mc2 -> {
                    log("q239 ysmera's magic drawn " + dev.behemothmoon.client.fx.YsmeraMagic.drawn());
                    return shot(mc2, "scarlet_q239_ysmera_" + n);
                });
                STEPS.add(mc2 -> 18);
            }
        }
        if (part.startsWith("q239c")) { // the Lord, before and in his fight
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                return 2;
            });
            say239(server, p -> {
                command(server, "advancement revoke @p everything");
                command(server, String.format("setblock %d %d %d behemothmoon:veille_du_chef[lit=true]", x, y - 1, z + 6));
                survive239(p);
                p.getInventory().clearContent();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 2, z + 6.5));
            }, 120);
            say239(server, p -> {
                var c = chef239(server, x, y, z);
                log("q239 lord on his stone: " + (c == null ? "none" : "mode " + c.mode() + ", at " + c.position() + ", clip " + c.clip()) + "; left to beat " + dev.behemothmoon.block.VeilleBlock.reste(p));
                look(server, new Vec3(x + 0.5, y, z + 3.4), new Vec3(x + 0.5, y + 2, z + 6.5));
            }, 80);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_chef_pose"));
            STEPS.add(mc2 -> {
                keepScreen = true;
                mouse238(1, 1);
                return 3;
            });
            STEPS.add(mc2 -> {
                mouse238(1, 0);
                return 24;
            });
            for (String k : new String[]{"aide", "cherche", "autre", "combat"}) {
                STEPS.add(mc2 -> {
                    log("q239 menu: " + (mc2.screen instanceof CauserieScreen c ? c.page().choices().stream().map(v -> v.id()).toList() : String.valueOf(mc2.screen)));
                    return shot(mc2, "scarlet_q239_chef_menu_" + k);
                });
                STEPS.add(mc2 -> {
                    if (mc2.screen instanceof CauserieScreen c) {
                        c.repondre(k);
                    }
                    return 24;
                });
            }
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_chef_refus"));
            say239(server, p -> {
                var c = chef239(server, x, y, z);
                p.attack(c);
                boolean direct = c.hurt(p.damageSources().playerAttack(p), 50);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                boolean creative = c.hurt(p.damageSources().playerAttack(p), 50);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                log(String.format("q239 struck too soon: hurt %s, in creative %s, health %.0f, mode %d", direct, creative, c.getHealth(), c.mode()));
                for (String a : new String[]{"thalven", "korvath", "ysmera"}) {
                    command(server, "advancement grant @p only behemothmoon:" + a);
                }
            }, 20);
            STEPS.add(mc2 -> {
                mouse238(1, 1);
                return 3;
            });
            STEPS.add(mc2 -> {
                mouse238(1, 0);
                return 24;
            });
            STEPS.add(mc2 -> {
                if (mc2.screen instanceof CauserieScreen c) {
                    c.repondre("combat");
                }
                return 60;
            });
            say239(server, p -> {
                var c = chef239(server, x, y, z);
                log("q239 lord after the challenge: mode " + c.mode() + ", phase " + c.phase());
                c.setHealth(c.getMaxHealth() * 0.2F);
            }, 200);
            say239(server, p -> {
                var c = chef239(server, x, y, z);
                log("q239 lord at a fifth: phase " + c.phase() + String.format(", health %.0f of %.0f", c.getHealth(), c.getMaxHealth()));
                c.setHealth(c.getMaxHealth() * 0.08F);
            }, 60);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_chef_fin"));
            say239(server, p -> chef239(server, x, y, z).discard(), 4);
            // the two arms speak too
            for (String id : new String[]{"korvath", "ysmera"}) {
                say239(server, p -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    var c = dev.behemothmoon.registry.ModCreatures.TYPES.get(id).get().create(l);
                    c.moveTo(x + 0.5, y, z + 9.5, 180, 0);
                    l.addFreshEntity(c);
                    c.hurt(p.damageSources().playerAttack(p), 5);
                }, 160);
                say239(server, p -> {
                    for (var c : server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(40), e -> !(e instanceof net.minecraft.world.entity.player.Player))) {
                        c.discard();
                    }
                }, 4);
            }
            say239(server, p -> command(server, String.format("setblock %d %d %d minecraft:stone", x, y - 1, z + 6)), 2);
            // what they leave
            for (String id : new String[]{"thalven", "korvath", "ysmera", "chef_des_legions"}) {
                say239(server, p -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    var c = dev.behemothmoon.registry.ModCreatures.TYPES.get(id).get().create(l);
                    c.moveTo(x + 0.5, y, z + 9.5, 180, 0);
                    var t = server.getLootData().getLootTable(BehemothMoon.id("entities/" + id));
                    java.util.Map<String, Integer> got = new java.util.TreeMap<>();
                    var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, c)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, c.position()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, p.damageSources().playerAttack(p))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.LAST_DAMAGE_PLAYER, p).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
                    for (int i = 0; i < 1000; i++) {
                        for (var v : t.getRandomItems(ctx, i * 7919L + 13)) {
                            got.merge(v.getItem().toString(), v.getCount(), Integer::sum);
                        }
                    }
                    log("q239 " + id + " x1000: " + got);
                    c.discard();
                }, 4);
            }
        }
        if (part.startsWith("q239d")) { // the auras, walking and standing
            String[] suits = {"thalven", "korvath", "ysmera", "legion", "khar_zuul"};
            STEPS.add(mc2 -> {
                mc2.options.hideGui = true;
                return 2;
            });
            for (String v : suits) {
                say239(server, p -> {
                    p.getInventory().clearContent();
                    look(server, new Vec3(x + 0.5, y, z - 1.5), new Vec3(x + 0.5, y + 1.0, z + 10.5));
                    survive239(p);
                    dress238(p, v);
                }, 30);
                camera238(back);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q239_aura_" + v + "_dos"));
                camera238(front);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q239_aura_" + v + "_face"));
                camera238(back);
                STEPS.add(mc2 -> {
                    mc2.options.keyUp.setDown(true);
                    mc2.player.setSprinting(true);
                    return 26;
                });
                STEPS.add(mc2 -> {
                    log("q239 auras " + HeritageAura.auras);
                    return shot(mc2, "scarlet_q239_aura_" + v + "_course_dos");
                });
                camera238(front);
                STEPS.add(mc2 -> shot(mc2, "scarlet_q239_aura_" + v + "_course_face"));
                STEPS.add(mc2 -> {
                    mc2.options.keyUp.setDown(false);
                    return 4;
                });
                camera238(net.minecraft.client.CameraType.FIRST_PERSON);
                if (v.equals("khar_zuul") || v.equals("legion")) {
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q239_aura_" + v + "_yeux"));
                }
                say239(server, p -> log(String.format("q239 %s: armour %d, toughness %.0f, life %.0f, speed %.3f, attack %.2f, step %.1f", v, p.getArmorValue(), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS), p.getMaxHealth(),
                        p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), p.getAttributeValue(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get()))), 2);
            }
            // what a blow becomes behind each suit
            for (String v : new String[]{"", "sanguinite", "heliorite", "thalven", "ysmera", "korvath", "legion", "khar_zuul"}) {
                say239(server, p -> {
                    dress238(p, "");
                    if (!v.isEmpty()) {
                        dress238(p, v);
                    }
                }, 14);
                say239(server, p -> {
                    var from = foe(server.getLevel(Behemoon.LEVEL), net.minecraft.world.entity.EntityType.HUSK, x + 0.5, y, z + 12, 20, false);
                    StringBuilder b = new StringBuilder("q239 taken in " + (v.isEmpty() ? "nothing" : v) + String.format(" (armour %.0f, toughness %.0f):", p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS)));
                    var life = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    life.setBaseValue(2000);
                    p.setInvulnerable(false);
                    for (float hit : new float[]{20, 70, 146, 300}) {
                        p.setHealth(2000);
                        p.invulnerableTime = 0;
                        p.hurt(p.damageSources().mobAttack(from), hit);
                        b.append(String.format(" %.0f -> %.1f", hit, 2000 - p.getHealth()));
                    }
                    p.setInvulnerable(true);
                    life.setBaseValue(20);
                    p.setHealth(20);
                    from.discard();
                    log(b.toString());
                }, 2);
            }
            say239(server, p -> dress238(p, "khar_zuul"), 14);
            // the king dies twice
            say239(server, p -> {
                p.setInvulnerable(false);
                p.invulnerableTime = 0;
                p.setHealth(4);
                p.hurt(p.damageSources().generic(), 4000);
                log(String.format("q239 the king struck dead once: health %.0f, alive %s, waits %d", p.getHealth(), p.isAlive(), dev.behemothmoon.heritage.Pouvoirs.attente(p, "vie")));
                p.setInvulnerable(true);
            }, 8);
            camera238(front);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_seconde_vie"));
            say239(server, p -> {
                dress238(p, "");
                p.setInvulnerable(true);
            }, 12);
            say239(server, p -> log("q239 undressed: life " + p.getMaxHealth()), 2);
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (part.startsWith("q239e")) { // the bracelet at the wrist (with Curios)
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                return 2;
            });
            power238(server, x, y, z, "9_prepare", "ysmera_bracelet", "", "", new double[][]{{0, 6}, {2, 7}}, false, 1, new int[]{}, false);
            say239(server, p -> {
                log("q239 worn: " + dev.behemothmoon.heritage.Poignet.porte(p) + ", in hand " + p.getMainHandItem());
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
                p.getCooldowns().removeCooldown(dev.behemothmoon.heritage.Heritages.objet("ysmera_bracelet"));
            }, 10);
            camera238(front);
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_poignet_face"));
            camera238(back);
            STEPS.add(mc2 -> {
                mouse238(1, 1);
                return 2;
            });
            STEPS.add(mc2 -> {
                mouse238(1, 0);
                return 30;
            });
            STEPS.add(mc2 -> {
                log("q239 asked " + PoignetClient.demandes);
                return shot(mc2, "scarlet_q239_poignet_chaines");
            });
            STEPS.add(mc2 -> 75);
            say239(server, p -> log("q239 chained: lost " + FOES238.stream().map(f -> String.format("%.0f", 2000 - f.getHealth())).toList() + ", recharge " + p.getCooldowns().getCooldownPercent(dev.behemothmoon.heritage.Heritages.objet("ysmera_bracelet"), 0)), 2);
            STEPS.add(mc2 -> {
                mouse238(1, 1);
                return 2;
            });
            STEPS.add(mc2 -> {
                mouse238(1, 0);
                return 6;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q239_poignet_recharge"));
            clear.run();
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (part.startsWith("q239f")) { // the spoils in JEI
            for (String id : new String[]{"thalven_spawn_egg", "korvath_spawn_egg", "ysmera_spawn_egg", "chef_des_legions_spawn_egg"}) {
                screen235("butin_" + id, mc2 -> {
                    try {
                        dev.behemothmoon.compat.BehemoonJei.montrerButin(id);
                    } catch (Throwable t) {
                        log("q239 jei: " + t);
                    }
                }, 20);
            }
        }
    }

    private static void heirs238(MinecraftServer server, int x, int y, int z, Runnable clear, String part) {
        String[] suits = {"thalven", "korvath", "ysmera", "legion", "khar_zuul"};
        String[] things = {"thalven_claw", "korvath_hammer", "korvath_horn", "ysmera_grimoire", "ysmera_bracelet", "legion_sword", "legion_dragon", "khar_zuul_bow", "khar_zuul_heart", "astrolabe_des_routes_perdues"};
        boolean ef = part.startsWith("q238e");
        STEPS.add(mc2 -> {
            log("q238 " + dev.behemothmoon.heritage.Heritages.noms().size() + " heritages; health cap " + ((net.minecraft.world.entity.ai.attributes.RangedAttribute) net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getMaxValue()
                    + "; recipes " + server.getRecipeManager().getRecipes().stream().filter(v -> v.getId().getPath().startsWith("heritage/")).count());
            return 1;
        });
        if (part.equals("q238") || ef) {
            // the five suits on stands, front and back
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    for (int i = 0; i < 5; i++) {
                        net.minecraft.world.entity.LivingEntity s = ef ? foe(l, net.minecraft.world.entity.EntityType.ZOMBIE, x - 3.5 + 2 * i, y, z + 0.5, 100, false) : new net.minecraft.world.entity.decoration.ArmorStand(l, x - 3.5 + 2 * i, y, z + 0.5);
                        s.setYRot(0);
                        s.yBodyRot = 0;
                        s.yHeadRot = 0;
                        dress238(s, suits[i]);
                        if (!ef) {
                            l.addFreshEntity(s);
                        }
                    }
                    look(server, new Vec3(x + 0.5, y + 0.4, z + 6.6), new Vec3(x + 0.5, y + 1.15, z + 0.5));
                });
                return 60;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q238_tenues"));
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> look(server, new Vec3(x + 0.5, y + 0.4, z - 5.6), new Vec3(x + 0.5, y + 1.15, z + 0.5)));
                return 20;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q238_tenues_dos"));
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> look(server, new Vec3(x + 4.2, y + 0.6, z + 3.4), new Vec3(x + 2.5, y + 1.2, z + 0.5)));
                return 20;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q238_tenues_pres"));
            clear.run();
            // on the player, with what goes with it
            String[][] sets = {{"thalven", "thalven_claw", "astrolabe_des_routes_perdues"}, {"korvath", "korvath_hammer", ""}, {"ysmera", "ysmera_grimoire", "ysmera_bracelet"}, {"legion", "legion_sword", "legion_dragon"}, {"khar_zuul", "khar_zuul_bow", "khar_zuul_heart"}};
            for (var cam : new net.minecraft.client.CameraType[]{net.minecraft.client.CameraType.THIRD_PERSON_FRONT, net.minecraft.client.CameraType.THIRD_PERSON_BACK}) {
                camera238(cam);
                for (String[] v : sets) {
                    STEPS.add(mc2 -> {
                        server.executeBlocking(() -> {
                            ServerPlayer p = sp(server);
                            look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.4, z + 10.5));
                            p.getAbilities().flying = false;
                            p.onUpdateAbilities();
                            dress238(p, v[0]);
                            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238(v[1]));
                            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, it238(v[2]));
                        });
                        return 16;
                    });
                    STEPS.add(mc2 -> shot(mc2, "scarlet_q238_" + v[0] + (cam == net.minecraft.client.CameraType.THIRD_PERSON_FRONT ? "_face" : "_dos")));
                }
            }
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (part.equals("q238")) {
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                server.executeBlocking(() -> {
                    dress238(sp(server), "");
                    look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.2, z + 10.5));
                });
                return 4;
            });
            for (String t : things) {
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        sp(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, t.equals("legion_dragon") ? it238("legion_sword") : it238(t));
                        sp(server).setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, t.equals("legion_dragon") ? it238(t) : net.minecraft.world.item.ItemStack.EMPTY);
                    });
                    return 18;
                });
                STEPS.add(mc2 -> shot(mc2, "scarlet_q238_main_" + t));
            }
            // in frames and on the ground
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    sp(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                    sp(server).setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                    command(server, String.format("fill %d %d %d %d %d %d minecraft:smooth_stone", x - 4, y, z, x + 4, y + 2, z));
                    String[] all = {"thalven_claw", "korvath_hammer", "korvath_horn", "ysmera_grimoire", "ysmera_bracelet", "legion_sword", "legion_dragon", "khar_zuul_bow", "khar_zuul_heart", "astrolabe_des_routes_perdues", "thalven_geode", "korvath_ingot", "ysmera_sun", "legion_scale", "khar_zuul_meteor"};
                    for (int i = 0; i < all.length; i++) {
                        var f = new net.minecraft.world.entity.decoration.ItemFrame(l, new BlockPos(x - 3 + i % 8, y + 2 - i / 8, z + 1), net.minecraft.core.Direction.SOUTH);
                        f.setItem(it238(all[i]), false);
                        l.addFreshEntity(f);
                        var d = new net.minecraft.world.entity.item.ItemEntity(l, x - 3 + (i % 8) * 1.0 + 0.5, y + 0.2, z + 2.2 + i / 8, it238(all[i]));
                        d.setDeltaMovement(Vec3.ZERO);
                        d.setNoPickUpDelay();
                        d.setPickUpDelay(32767);
                        l.addFreshEntity(d);
                    }
                    look(server, new Vec3(x + 1.0, y + 0.9, z + 6.6), new Vec3(x + 1.0, y + 1.2, z + 1.0));
                });
                mc2.options.hideGui = true;
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q238_cadres"));
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> command(server, String.format("fill %d %d %d %d %d %d air", x - 4, y, z, x + 4, y + 2, z)));
                return 4;
            });
            clear.run();
            screen235("q238_onglet", mc2 -> {
                var sc = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc2.player, mc2.player.connection.enabledFeatures(), false);
                mc2.setScreen(sc);
                try {
                    var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.get(BehemothMoon.id("butin"));
                    for (var m : sc.getClass().getDeclaredMethods()) {
                        if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == net.minecraft.world.item.CreativeModeTab.class && m.getReturnType() == void.class) {
                            m.setAccessible(true);
                            m.invoke(sc, tab);
                        }
                    }
                    log("q238 tab holds " + (tab == null ? "nothing" : tab.getDisplayItems().size()));
                } catch (ReflectiveOperationException e) {
                    log("q238 tab: " + e);
                }
            }, 20);
        }
        if (part.equals("q238b") || part.equals("q238e")) {
            double[][] near = {{0, 2.6}, {1.6, 2.8}, {-1.6, 3.0}}, far = {{0, 9}, {2.4, 10}, {-2.4, 10}};
            var back = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
            camera238(back);
            power238(server, x, y, z, "griffe", "thalven_claw", "", "thalven", near, false, 1, new int[]{5, 9}, false);
            power238(server, x, y, z, "marteau_lance", "korvath_hammer", "", "korvath", far, false, 14, new int[]{12, 18, 24}, false);
            // the leap, as the hammer comes back
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    sp(server).getCooldowns().removeCooldown(dev.behemothmoon.heritage.Heritages.objet("korvath_hammer"));
                });
                return 4;
            });
            power238(server, x, y, z, "marteau_bond_a", "korvath_hammer", "", "korvath", new double[][]{{0, 5}, {1.5, 6}}, false, 14, new int[]{}, false);
            power238(server, x, y, z, "cor", "korvath_horn", "", "korvath", near, false, 26, new int[]{9, 16}, false);
            power238(server, x, y, z, "grimoire", "ysmera_grimoire", "", "ysmera", far, false, 1, new int[]{9, 20}, false);
            power238(server, x, y, z, "grimoire_eclairs", "ysmera_grimoire", "", "ysmera", far, true, 1, new int[]{14, 21}, false);
            power238(server, x, y, z, "bracelet", "ysmera_bracelet", "", "ysmera", new double[][]{{-1.5, 6}, {1.8, 7}, {0, 11}}, false, 1, new int[]{9, 24}, true);
            power238(server, x, y, z, "espadon", "legion_sword", "", "legion", new double[][]{{0, 2.6}, {0.4, 8}, {4, 9}}, false, 1, new int[]{8, 13, 17}, false);
            power238(server, x, y, z, "dragon", "legion_sword", "legion_dragon", "legion", far, false, 45, new int[]{6, 18, 32}, false);
            power238(server, x, y, z, "arc", "khar_zuul_bow", "", "khar_zuul", new double[][]{{2.5, 16}}, false, 26, new int[]{12, 23, 30, 33}, false);
            power238(server, x, y, z, "coeur", "khar_zuul_heart", "", "khar_zuul", near, false, 36, new int[]{8, 24}, false);
            power238(server, x, y, z, "astrolabe", "astrolabe_des_routes_perdues", "", "thalven", far, false, 1, new int[]{10}, false);
            camera238(net.minecraft.client.CameraType.FIRST_PERSON);
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                return 2;
            });
            power238(server, x, y, z, "pp_espadon", "legion_sword", "legion_dragon", "legion", far, true, 1, new int[]{6, 12}, false);
            power238(server, x, y, z, "pp_dragon", "legion_sword", "legion_dragon", "legion", far, false, 45, new int[]{22}, false);
            power238(server, x, y, z, "pp_arc", "khar_zuul_bow", "", "", far, false, 26, new int[]{23, 29}, false);
            power238(server, x, y, z, "pp_grimoire", "ysmera_grimoire", "", "", far, false, 1, new int[]{18}, false);
            power238(server, x, y, z, "pp_griffe", "thalven_claw", "", "", near, false, 1, new int[]{8}, false);
            power238(server, x, y, z, "pp_coeur", "khar_zuul_heart", "", "", near, false, 36, new int[]{20}, false);
        }
        if (part.equals("q238b")) {
            rules238(server, x, y, z);
        }
        if (part.equals("q238f") || part.equals("q238e")) {
            // from the side
            double[][] near = {{0, 2.6}, {1.6, 2.8}, {-1.6, 3.0}}, far = {{0, 9}, {2.4, 10}, {-2.4, 10}};
            eye238 = new Vec3(-5.5, 0.4, 2.0);
            power238(server, x, y, z, "cote_essai", "thalven_claw", "", "thalven", near, false, 1, new int[]{4}, false);
            power238(server, x, y, z, "cote_griffe", "thalven_claw", "", "thalven", near, false, 1, new int[]{4, 8, 11}, false);
            power238(server, x, y, z, "cote_espadon", "legion_sword", "", "legion", new double[][]{{0, 2.6}}, false, 1, new int[]{6, 10, 13}, false);
            power238(server, x, y, z, "cote_coeur", "khar_zuul_heart", "", "khar_zuul", near, false, 36, new int[]{20}, false);
            power238(server, x, y, z, "cote_astrolabe", "astrolabe_des_routes_perdues", "", "thalven", near, false, 1, new int[]{12}, false);
            eye238 = new Vec3(-9.0, 1.2, 5.0);
            power238(server, x, y, z, "cote_vague", "legion_sword", "", "legion", new double[][]{{0, 12}}, false, 1, new int[]{15, 19}, false);
            power238(server, x, y, z, "cote_marteau", "korvath_hammer", "", "korvath", far, false, 14, new int[]{11, 18, 21, 24}, false);
            power238(server, x, y, z, "cote_dragon", "legion_sword", "legion_dragon", "legion", far, false, 45, new int[]{6, 26}, false);
            power238(server, x, y, z, "cote_arc", "khar_zuul_bow", "", "khar_zuul", new double[][]{{2.5, 11}}, false, 26, new int[]{23, 28, 30}, false);
            power238(server, x, y, z, "cote_grimoire", "ysmera_grimoire", "", "ysmera", far, false, 1, new int[]{20}, false);
            power238(server, x, y, z, "cote_bracelet", "ysmera_bracelet", "", "ysmera", new double[][]{{-1.5, 6}, {1.8, 7}}, false, 1, new int[]{12, 26}, true);
            power238(server, x, y, z, "cote_cor", "korvath_horn", "", "korvath", near, false, 26, new int[]{8, 15}, false);
            eye238 = null;
            side238(server, x, y, z);
        }
        if (part.equals("q238c")) {
            bosses238(server, x, y, z, clear);
        }
        if (part.equals("q238d")) {
            others238(server, x, y, z, clear);
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                FOES238.forEach(net.minecraft.world.entity.Entity::discard);
                FOES238.clear();
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
            mc2.options.hideGui = true;
            return 2;
        });
    }

    /** The leap after the throw; the parry; the shield under a blow; whom a sweep spares; the suits' gifts; a recharge kept. */
    private static void rules238(MinecraftServer server, int x, int y, int z) {
        power238(server, x, y, z, "bond_lancer", "korvath_hammer", "", "korvath", new double[][]{{0, 5}, {1.5, 6}}, false, 14, new int[]{}, false);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                FOES238.forEach(f -> f.setHealth(2000));
                sp(server).getCooldowns().removeCooldown(dev.behemothmoon.heritage.Heritages.objet("korvath_hammer"));
            });
            mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            return 30;
        });
        STEPS.add(mc2 -> {
            mouse238(1, 1);
            return 14;
        });
        STEPS.add(mc2 -> {
            mouse238(1, 0);
            return 1;
        });
        long[] t0 = {0};
        STEPS.add(mc2 -> { // (the hammer has come back: the leap may follow)
            if (t0[0] == 0) {
                t0[0] = mc2.level.getGameTime();
            }
            boolean ready = server.submit(() -> dev.behemothmoon.heritage.Pouvoirs.auBond(sp(server))).join();
            if (!ready && mc2.level.getGameTime() - t0[0] < 90) {
                index--;
                polling = true;
                return 0;
            }
            log("q238 the hammer came back after " + (mc2.level.getGameTime() - t0[0]) + " ticks: leap ready " + ready);
            mouse238(1, 1);
            mouse238(1, 0);
            return 8;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_bond_1"));
        STEPS.add(mc2 -> {
            if (!mc2.player.onGround() && mc2.level.getGameTime() - t0[0] < 200) {
                index--;
                polling = true;
                return 0;
            }
            return 3;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_bond_2"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                log("q238 leap: at " + p.position() + ", lost " + FOES238.stream().map(f -> String.valueOf(Math.round(2000 - f.getHealth()))).toList() + ", recharge " + p.getCooldowns().getCooldownPercent(p.getMainHandItem().getItem(), 0));
                // whom a sweep spares
                var v = net.minecraft.world.entity.EntityType.VILLAGER.create(l);
                var c = net.minecraft.world.entity.EntityType.COW.create(l);
                var w = net.minecraft.world.entity.EntityType.WOLF.create(l);
                w.tame(p);
                log("q238 spared: villager " + !dev.behemothmoon.heritage.Pouvoirs.victime(p, v) + ", cow " + !dev.behemothmoon.heritage.Pouvoirs.victime(p, c) + ", own wolf " + !dev.behemothmoon.heritage.Pouvoirs.victime(p, w) + "; struck: husk " + dev.behemothmoon.heritage.Pouvoirs.victime(p, FOES238.get(0)));
                // the shield, a blow of 30 from the front then from behind, the suits' share
                p.setInvulnerable(false);
                for (String suit : new String[]{"", "heliorite", "thalven", "ysmera", "korvath", "legion", "khar_zuul"}) {
                    if (suit.equals("heliorite")) {
                        for (var e : new Object[][]{{net.minecraft.world.entity.EquipmentSlot.HEAD, "heliorite_helmet"}, {net.minecraft.world.entity.EquipmentSlot.CHEST, "heliorite_chestplate"}, {net.minecraft.world.entity.EquipmentSlot.LEGS, "heliorite_leggings"}, {net.minecraft.world.entity.EquipmentSlot.FEET, "heliorite_boots"}}) {
                            p.setItemSlot((net.minecraft.world.entity.EquipmentSlot) e[0], it238((String) e[1]));
                        }
                    } else {
                        dress238(p, suit);
                    }
                    p.getAttributes(); // (the armour is counted at the player's next tick: by hand here)
                    for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                        if (slot.isArmor()) {
                            p.getAttributes().addTransientAttributeModifiers(p.getItemBySlot(slot).getAttributeModifiers(slot));
                        }
                    }
                    StringBuilder b = new StringBuilder("q238 taken by a player in " + (suit.isEmpty() ? "nothing" : suit) + " (armour " + p.getArmorValue() + "):");
                    for (float hit : new float[]{20, 50, 100}) {
                        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                        p.setHealth(1000);
                        p.invulnerableTime = 0;
                        p.hurt(l.damageSources().mobAttack(FOES238.get(0)), hit);
                        b.append(String.format(" %.0f -> %.2f", hit, 1000 - p.getHealth()));
                    }
                    log(b.toString());
                    for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                        if (slot.isArmor()) {
                            p.getAttributes().removeAttributeModifiers(p.getItemBySlot(slot).getAttributeModifiers(slot));
                        }
                    }
                    dress238(p, "");
                }
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
                p.setHealth(20);
                p.setInvulnerable(true);
            });
            return 10;
        });
        // the black heart under a blow; the astrolabe under an arrow
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.35, z + 10.5));
                p.getAbilities().flying = false;
                p.setInvulnerable(false);
                FOES238.get(0).moveTo(x + 2.5, y, z + 2.5);
                FOES238.forEach(f -> f.setHealth(2000));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238("khar_zuul_heart"));
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
                p.setHealth(200);
            });
            return 16;
        });
        STEPS.add(mc2 -> {
            mouse238(1, 1);
            return 10;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.invulnerableTime = 0;
                boolean hurt = p.hurt(p.damageSources().mobAttack(FOES238.get(0)), 30);
                log("q238 heart raised: 30 from the front took " + (200 - p.getHealth()) + " (" + hurt + ", using " + p.isUsingItem() + "), striker at " + FOES238.get(0).position().subtract(p.position()));
            });
            return 5;
        });
        STEPS.add(mc2 -> {
            mouse238(1, 0);
            return 3;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_coeur_renvoi"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log("q238 heart let go: lost " + FOES238.stream().map(f -> String.valueOf(Math.round(2000 - f.getHealth()))).toList() + ", now " + FOES238.get(0).position().subtract(p.position()));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238("astrolabe_des_routes_perdues"));
                p.setHealth(200);
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1.35, z + 10.5));
                p.getAbilities().flying = false;
                p.getAbilities().mayfly = false;
                p.onUpdateAbilities();
            });
            return 14;
        });
        STEPS.add(mc2 -> {
            mouse238(1, 1);
            mouse238(1, 0);
            return 5;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                for (int i = 0; i < 2; i++) {
                    var a = new net.minecraft.world.entity.projectile.Arrow(p.level(), FOES238.get(0));
                    a.moveTo(x + 0.5, y + 1.4, z + 6.5 + i * 3);
                    a.setDeltaMovement(0, 0.02, -1.6);
                    a.setBaseDamage(4);
                    p.level().addFreshEntity(a);
                }
            });
            return 4;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_parade"));
        STEPS.add(mc2 -> 30);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log(String.format("q238 parry: two arrows, health %.0f of 200 (one stopped, one through)", p.getHealth()));
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
                p.setHealth(20);
                p.setInvulnerable(true);
                log("q238 recharges written with the player: " + p.getPersistentData().getCompound("bm_heritages"));
                // a graft keeps what the piece carries
                var r = server.getRecipeManager().byKey(BehemothMoon.id("heritage/legion_chestplate")).orElse(null);
                if (r instanceof net.minecraft.world.item.crafting.CraftingRecipe c) {
                    var grid = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
                        @Override
                        public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player q, int i) {
                            return net.minecraft.world.item.ItemStack.EMPTY;
                        }

                        @Override
                        public boolean stillValid(net.minecraft.world.entity.player.Player q) {
                            return true;
                        }
                    }, 3, 3);
                    var in = c.getIngredients();
                    for (int i = 0; i < in.size(); i++) {
                        grid.setItem(i, in.get(i).getItems().length == 0 ? net.minecraft.world.item.ItemStack.EMPTY : in.get(i).getItems()[0].copy());
                    }
                    var piece = ench(it238("heliorite_chestplate"), net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION, 4);
                    piece.setHoverName(net.minecraft.network.chat.Component.literal("Vieille amie"));
                    grid.setItem(4, piece);
                    log("q238 forged: matches " + c.matches(grid, p.level()) + ", " + c.assemble(grid, p.level().registryAccess()).save(new net.minecraft.nbt.CompoundTag()));
                }
                int[] bad = {0};
                server.getRecipeManager().getRecipes().stream().filter(v -> v.getId().getPath().startsWith("heritage/")).forEach(v -> {
                    for (var i : v.getIngredients()) {
                        bad[0] += !i.isEmpty() && java.util.Arrays.stream(i.getItems()).allMatch(q -> q.is(net.minecraft.world.item.Items.BARRIER)) ? 1 : 0;
                    }
                });
                log("q238 recipes with a missing ingredient: " + bad[0]);
            });
            return 4;
        });
    }

    /** The bosses' life and spoils, whom the throne waits for, Thalven's hall and its chests. */
    private static void bosses238(MinecraftServer server, int x, int y, int z, Runnable clear) {
        String[] ids = {"korvath", "ysmera", "chef_des_legions", "thalven"};
        for (String id : ids) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    var c = (dev.behemothmoon.creature.BehemoonCreature) dev.behemothmoon.registry.ModCreatures.TYPES.get(id).get().create(l);
                    c.moveTo(x + 0.5, y, z + 6.5, 180, 0);
                    c.finalizeSpawn(l, l.getCurrentDifficultyAt(c.blockPosition()), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, null, null);
                    l.addFreshEntity(c);
                    q235[0] = c;
                    look(server, new Vec3(x + 0.5, y, z - 2.5), new Vec3(x + 0.5, y + 2, z + 6.5));
                });
                return 30;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    var c = q235c(0);
                    float h = c.getHealth();
                    c.invulnerableTime = 0;
                    log(String.format("q238 %s: health %.0f of %.0f, armour %.0f, attack %.0f", id, h, c.getMaxHealth(), c.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), c.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)));
                    // what a thousand victories leave
                    var t = server.getLootData().getLootTable(BehemothMoon.id("entities/" + id));
                    var got = new java.util.TreeMap<String, Integer>();
                    var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, c)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, c.position()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, sp(server).damageSources().playerAttack(sp(server)))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.LAST_DAMAGE_PLAYER, sp(server)).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
                    for (int i = 0; i < 1000; i++) {
                        for (var s : t.getRandomItems(ctx, i * 7919L + 13)) {
                            got.merge(s.getItem().toString(), s.getCount(), Integer::sum);
                        }
                    }
                    log("q238 " + id + " x1000: " + got);
                    c.discard();
                });
                return 6;
            });
        }
        clear.run();
        // the throne
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("setblock %d %d %d behemothmoon:veille_du_chef[lit=true]", x, y - 1, z + 6));
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                command(server, "advancement revoke @p everything");
                command(server, "advancement grant @p only behemothmoon:korvath");
                command(server, "advancement grant @p only behemothmoon:ysmera");
                look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1, z + 6.5));
            });
            mc2.options.hideGui = false;
            return 110;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q238 throne with two of the three: lords " + server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.ChefDesLegions.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30)).size()
                    + ", left to beat " + dev.behemothmoon.block.VeilleBlock.reste(sp(server))));
            return 1;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_trone_vide"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> command(server, "advancement grant @p only behemothmoon:thalven"));
            return 110;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q238 throne with the three: lords " + server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.ChefDesLegions.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30)).size()));
            return 1;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_trone_chef"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> command(server, String.format("setblock %d %d %d minecraft:stone", x, y - 1, z + 6)));
            return 2;
        });
        clear.run();
        // Thalven's hall, built under the platform's side; beasts let loose in it
        BlockPos hall = new BlockPos(x, y - 45, z);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                dev.behemothmoon.worldgen.SanctuaireTrait.batir(l, hall, net.minecraft.util.RandomSource.create(5));
                look(server, new Vec3(hall.getX() + 0.5, hall.getY() + 1.2, hall.getZ() + 12.5), new Vec3(hall.getX() + 0.5, hall.getY() + 3, hall.getZ() + 0.5));
            });
            return 120;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                int in = 0, out = 0;
                for (String id : new String[]{"behemoth_stalker", "behemoth_ravager_minion", "behemoth_burrower", "behemoth_deep_burrower"}) {
                    var type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id(id));
                    for (int i = 0; i < 3; i++) {
                        var m = type == null ? null : type.create(l);
                        if (m != null) {
                            m.moveTo(hall.getX() + 4.5 - i, hall.getY() + 1, hall.getZ() + 6.5);
                            in += l.addFreshEntity(m) ? 1 : 0;
                        }
                    }
                }
                var z1 = net.minecraft.world.entity.EntityType.ZOMBIE.create(l);
                z1.moveTo(hall.getX() + 24.5, hall.getY() + 1, hall.getZ() + 0.5);
                out += l.addFreshEntity(z1) ? 1 : 0;
                z1.moveTo(hall.getX() + 6.5, hall.getY() + 1, hall.getZ() + 3.5);
                var cow = net.minecraft.world.entity.EntityType.COW.create(l);
                cow.moveTo(hall.getX() - 6.5, hall.getY() + 1, hall.getZ() + 3.5);
                log("q238 hall: beasts of the Behemoth let in " + in + " of 12, a zombie outside " + out + " (then brought inside), a cow " + l.addFreshEntity(cow));
            });
            return 50;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                log("q238 hall after two seconds: " + l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(hall).inflate(18)).stream().map(m -> m.getType().toShortString()).toList());
                var t = server.getLootData().getLootTable(BehemothMoon.id("chests/sanctuaire"));
                var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.atCenterOf(hall)).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
                int n = 0;
                for (int i = 0; i < 2000; i++) {
                    n += t.getRandomItems(ctx, i * 7919L + 5).stream().anyMatch(s -> s.is(dev.behemothmoon.registry.MoonSets.HELIORITE.get())) ? 1 : 0;
                }
                log("q238 sanctuary chests with heliorite: " + n + " of 2000");
                var offers = dev.behemothmoon.croissant.EscaleMarche.OFFRES.get(dev.behemothmoon.croissant.Escales.Metier.CARTOGRAPHE);
                log("q238 the cartographer's last trade: " + offers.get(offers.size() - 1));
            });
            return 2;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_salle"));
    }

    /** With the other mods of the pack, when they are here: Easy Villagers' trader block, Ars Nouveau's mana. */
    private static void others238(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var trader = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("easy_villagers", "trader"));
                String[][] posts = {{"behemothmoon:croissant_1", "behemothmoon:croissant_cartographe", "table_des_cartes"}, {"behemothmoon:croissant_2", "behemothmoon:croissant_intendante", "marmite_des_escales"}, {"behemothmoon:croissant_3", "behemothmoon:croissant_voilier", "table_du_voilier"},
                        {"behemothmoon:selenien_jade", "behemothmoon:val_cultivateur", "grainier_ilun"}, {"behemothmoon:selenien_turquoise", "behemothmoon:val_aubergiste", "comptoir_auberge"}};
                log("q238 easy villagers: " + trader);
                for (int i = 0; i < posts.length && trader != null && trader != net.minecraft.world.level.block.Blocks.AIR; i++) {
                    BlockPos p = new BlockPos(x - 2 + i, y + 1, z);
                    l.setBlockAndUpdate(p.below(), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
                    var st = trader.defaultBlockState();
                    for (var pr : st.getProperties()) {
                        if (pr instanceof net.minecraft.world.level.block.state.properties.DirectionProperty dp) {
                            st = st.setValue(dp, net.minecraft.core.Direction.SOUTH);
                        }
                    }
                    l.setBlockAndUpdate(p, st);
                    var v = net.minecraft.world.entity.EntityType.VILLAGER.create(l);
                    var tag = new net.minecraft.nbt.CompoundTag();
                    v.save(tag);
                    tag.remove("Offers");
                    var data = new net.minecraft.nbt.CompoundTag();
                    data.putString("type", posts[i][0]);
                    data.putString("profession", posts[i][1]);
                    data.putInt("level", 2);
                    tag.put("VillagerData", data);
                    v.load(tag);
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("easy_villagers", "villager"));
                    ServerPlayer sp = sp(server);
                    sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    sp.setInvulnerable(true);
                    sp.closeContainer();
                    sp.setPos(p.getX() + 0.5, y, p.getZ() + 2.5);
                    try {
                        var stack = new net.minecraft.world.item.ItemStack(item);
                        item.getClass().getMethod("setVillager", net.minecraft.world.item.ItemStack.class, net.minecraft.world.entity.npc.Villager.class).invoke(item, stack, v);
                        sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                        click236(server, p);
                        sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238(posts[i][2]));
                        click236(server, p);
                        var be = l.getBlockEntity(p);
                        log("q238 trader " + i + ": " + (be == null ? "none" : "holds " + String.valueOf(be.getClass().getMethod("hasVillager").invoke(be)) + ", works at " + be.getClass().getMethod("getWorkstation").invoke(be)));
                    } catch (Throwable e) {
                        log("q238 easy villagers " + i + ": " + e + " " + e.getCause());
                    }
                }
                look(server, new Vec3(x + 0.5, y + 0.6, z + 3.4), new Vec3(x + 0.5, y + 1.4, z + 0.5));
            });
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_easy_villagers"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(x - 0.6, y + 0.55, z + 1.9), new Vec3(x - 0.6, y + 1.35, z + 0.5)));
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q238_easy_villagers_pres"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                dress238(p, "");
                log("q238 mana " + dev.behemothmoon.heritage.Heritages.arsEtat(p));
                dress238(p, "ysmera");
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it238("ysmera_grimoire"));
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q238 mana in Ysmera's suit " + dev.behemothmoon.heritage.Heritages.arsEtat(sp(server))));
            return 200;
        });
        power238(server, x, y, z + 8, "ars_grimoire", "ysmera_grimoire", "", "ysmera", new double[][]{{0, 8}}, false, 1, new int[]{18}, false);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q238 mana after the ray " + dev.behemothmoon.heritage.Heritages.arsEtat(sp(server)));
                dress238(sp(server), "thalven");
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q238 mana in Thalven's suit " + dev.behemothmoon.heritage.Heritages.arsEtat(sp(server))));
            return 2;
        });
    }

    // ------------------------------------------------------------------ v2.36.1

    /** A press or a release of a mouse button, as the game hands it to the mods; true when one of them kept it. */
    private static boolean mouse237(int button, int action) {
        return net.minecraftforge.client.ForgeHooksClient.onMouseButtonPre(button, action, 0);
    }

    /** The ballista fired with the mouse; the two peoples side by side; how many bridges are left; a sanctuary in an old land. */
    private static void answers237(MinecraftServer server, int x, int y, int z, Runnable clear) {
        dev.behemothmoon.worldgen.SanctuaireTrait.ancien = true;
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("setblock %d %d %d behemothmoon:legion_baliste[facing=south]", x, y, z));
                ServerPlayer p = sp(server);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                p.getInventory().clearContent();
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 5));
                q235[1] = foe(l, net.minecraft.world.entity.EntityType.HUSK, x + 0.5, y, z + 22.5, 400, false);
                look(server, new Vec3(x + 0.5, y, z - 1.6), new Vec3(x + 0.5, y + 1.5, z + 22.5));
            });
            mc2.options.hideGui = false;
            return 20;
        });
        STEPS.add(mc2 -> {
            click236(server, new BlockPos(x, y, z));
            return 30;
        });
        STEPS.add(mc2 -> {
            mc2.player.setXRot(1.5F);
            mc2.player.setYRot(0);
            log("q237 riding " + mc2.player.getVehicle());
            return 6;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q237_baliste_ecran"));
        for (int b = 0; b < 2; b++) {
            final int bb = b;
            STEPS.add(mc2 -> {
                boolean kept = mouse237(bb, 1);
                mouse237(bb, 0);
                log("q237 button " + bb + " pressed: kept by the ballista " + kept);
                return 4;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q237_baliste_tir_" + bb));
            STEPS.add(mc2 -> 46);
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> log("q237 after it: arrows left " + sp(server).getInventory().countItem(net.minecraft.world.item.Items.ARROW) + ", foe at " + ((net.minecraft.world.entity.LivingEntity) q235[1]).getHealth() + " of 400"));
                return 1;
            });
        }
        STEPS.add(mc2 -> {
            mouse237(0, 1);
            return 130;
        });
        STEPS.add(mc2 -> {
            mouse237(0, 0);
            server.executeBlocking(() -> log("q237 button held 130 ticks: arrows left " + sp(server).getInventory().countItem(net.minecraft.world.item.Items.ARROW)));
            return 45;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q237_baliste_vide"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                sp(server).stopRiding();
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                command(server, String.format("setblock %d %d %d air", x, y, z));
            });
            mc2.options.hideGui = true;
            return 5;
        });
        clear.run();
        // the two peoples in a row, grown and children, standing, sitting on nothing, walking
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                String[][] who = {{"behemothmoon:selenien_turquoise", "minecraft:none"}, {"behemothmoon:croissant_1", "minecraft:none"}, {"behemothmoon:croissant_2", "behemothmoon:croissant_cartographe"}, {"behemothmoon:selenien_ivoire_apparat", "minecraft:none"},
                        {"behemothmoon:croissant_3", "behemothmoon:croissant_intendante"}, {"behemothmoon:croissant_1", "behemothmoon:croissant_voilier"}, {"behemothmoon:selenien_jade", "behemothmoon:val_cultivateur"}};
                for (int i = 0; i < who.length; i++) {
                    command(server, String.format(java.util.Locale.ROOT, "summon minecraft:villager %.1f %d %.1f {NoAI:1b,Rotation:[0f,0f],VillagerData:{type:\"%s\",profession:\"%s\",level:1},PersistenceRequired:1b}", x - 3.1 + 1.2 * i, y, z + 0.5, who[i][0], who[i][1]));
                }
                command(server, String.format(java.util.Locale.ROOT, "summon minecraft:villager %.1f %d %.1f {NoAI:1b,Age:-24000,Rotation:[0f,0f],VillagerData:{type:\"behemothmoon:selenien_turquoise\",profession:\"minecraft:none\",level:1}}", x - 1.0, y, z + 2.0));
                command(server, String.format(java.util.Locale.ROOT, "summon minecraft:villager %.1f %d %.1f {NoAI:1b,Age:-24000,Rotation:[0f,0f],VillagerData:{type:\"behemothmoon:croissant_1\",profession:\"minecraft:none\",level:1}}", x + 0.4, y, z + 2.0));
                look(server, new Vec3(x + 0.9, y + 0.1, z + 6.4), new Vec3(x + 0.6, y + 1.0, z + 0.5));
            });
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q237_deux_peuples"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(x + 0.9, y + 0.1, z - 5.0), new Vec3(x + 0.6, y + 1.0, z + 0.5)));
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q237_deux_peuples_dos"));
        clear.run();
        // the bridges, on paper: chunks of the Vale with a crossing, and those where a bridge would still be built
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var g = dev.behemothmoon.worldgen.PontDuVal.curve(l);
                var sampler = l.getChunkSource().randomState().sampler();
                var found = l.getChunkSource().getGenerator().getBiomeSource().findClosestBiome3d(new BlockPos(x, 64, z), 6400, 48, 64, b -> b.is(BehemothMoon.id("selenian_vale")), sampler, l);
                BlockPos o = found == null ? new BlockPos(x, 64, z) : found.getFirst();
                int vale = 0, crossing = 0, useful = 0;
                java.util.List<BlockPos> kept = new java.util.ArrayList<>(), before = new java.util.ArrayList<>();
                long t0 = System.nanoTime(), asked = 0;
                var r = net.minecraft.util.RandomSource.create(7);
                for (int i = -64; i < 64; i++) {
                    for (int k = -64; k < 64; k++) {
                        int cx = o.getX() + i * 16, cz = o.getZ() + k * 16;
                        if (!l.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(cx >> 2, 16, cz >> 2, sampler).is(BehemothMoon.id("selenian_vale"))) {
                            continue;
                        }
                        vale++;
                        var s = dev.behemothmoon.worldgen.PontDuVal.cross(g, cx, cz);
                        if (s == null) {
                            continue;
                        }
                        crossing++;
                        boolean drawn = r.nextInt(10) == 0;
                        if (drawn && before.stream().noneMatch(b -> b.distSqr(s.middle()) < 128 * 128)) {
                            before.add(s.middle());
                        }
                        if (!drawn) {
                            continue;
                        }
                        long t1 = System.nanoTime();
                        boolean u = dev.behemothmoon.worldgen.PontDuVal.utile(g, s);
                        asked = Math.max(asked, System.nanoTime() - t1);
                        if (u) {
                            useful++;
                            if (kept.stream().noneMatch(b -> b.distSqr(s.middle()) < 384 * 384)) {
                                kept.add(s.middle());
                            }
                        }
                    }
                }
                log(String.format("q237 bridges over 2048 x 2048 around %s: %d chunks of Vale, %d with a crossing, bridges before %d, now %d (%d useful crossings drawn) %s; %.0f ms in all, %.1f ms the longest question", o.toShortString(), vale, crossing, before.size(), kept.size(), useful, kept,
                        (System.nanoTime() - t0) / 1.0E6, asked / 1.0E6));
            });
            return 5;
        });
        // a land made before the sanctuaries: the chart, the arrow, and the stair that is dug on the way
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                SANCT[0] = dev.behemothmoon.thalven.Sanctuaires.pres(l, new BlockPos(x, y, z), 8000);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.croissant.EscaleObjets.CARTES.get(dev.behemothmoon.croissant.EscaleObjets.Sorte.RUINES).get()));
                p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
                command(server, "behemothmoon locate thalven");
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            mc2.options.hideGui = false;
            log("q237 chart: cap " + CapHud.cap() + ", sanctuary " + SANCT[0]);
            server.executeBlocking(() -> {
                sp(server).setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                var at = SANCT[0].offset(0, 0, 240);
                look(server, new Vec3(at.getX() + 0.5, 130, at.getZ() + 0.5), Vec3.atCenterOf(SANCT[0]));
            });
            return 300;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(SANCT[0].getX() + 0.5, 110, SANCT[0].getZ() + 162.5), Vec3.atCenterOf(SANCT[0]).add(0, 0, 19)));
            return 400;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                log("q237 160 blocks away: land there " + l.hasChunkAt(SANCT[0]) + ", under it " + (l.hasChunkAt(SANCT[0]) ? l.getBlockState(dev.behemothmoon.thalven.Sanctuaires.pied(SANCT[0])) : "?"));
                look(server, new Vec3(SANCT[0].getX() + 0.5, 110, SANCT[0].getZ() + 100.5), Vec3.atCenterOf(SANCT[0]).add(0, 0, 19));
            });
            return 240;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                log("q237 100 blocks away: under it " + l.getBlockState(dev.behemothmoon.thalven.Sanctuaires.pied(SANCT[0])));
                BlockPos e = dev.behemothmoon.thalven.Sanctuaires.entree(SANCT[0]);
                int top = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, e.getX() + 3, e.getZ() + 3);
                look(server, new Vec3(e.getX() + 14.5, top + 9, e.getZ() + 16.5), new Vec3(e.getX() + 0.5, top + 0.5, e.getZ() + 0.5));
            });
            return 80;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q237_sanctuaire_escalier"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                BlockPos f = dev.behemothmoon.thalven.Sanctuaires.pied(SANCT[0]);
                look(server, new Vec3(f.getX() + 2.5, f.getY() + 1.2, f.getZ() + 13.5), new Vec3(f.getX() + 0.5, f.getY() + 3, f.getZ() + 0.5));
            });
            return 140;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q237 in the hall: " + server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.Thalven.class, new net.minecraft.world.phys.AABB(dev.behemothmoon.thalven.Sanctuaires.pied(SANCT[0])).inflate(14)).size() + " Thalven"));
            return shot(mc2, "scarlet_q237_sanctuaire_salle");
        });
        STEPS.add(mc2 -> {
            dev.behemothmoon.worldgen.SanctuaireTrait.ancien = false;
            mc2.options.hideGui = true;
            server.executeBlocking(() -> {
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                look(server, new Vec3(x + 0.5, y + 1, z + 12.5), new Vec3(x + 0.5, y + 1, z + 0.5));
            });
            return 60;
        });
        clear.run();
    }

    private static void click236(MinecraftServer server, BlockPos m) {
        server.executeBlocking(() -> {
            ServerPlayer p = sp(server);
            p.level().getBlockState(m).use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(m), net.minecraft.core.Direction.NORTH, m, false));
        });
    }

    /** B. the doors in motion, the ballista, the mirror's menu, the Keeper's book, the scout's quest. */
    private static void works236(MinecraftServer server, int x, int y, int z, Runnable clear) {
        // five doors in a row, in a wall, seen from the front
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("fill %d %d %d %d %d %d minecraft:smooth_stone", x - 12, y, z, x + 12, y + 6, z));
                Object[][] d = {{"val_huis", -11, 2, 3}, {"val_grande_porte", -7, 4, 5}, {"legion_herse", -1, 3, 3}, {"legion_cachot", 4, 1, 2}, {"croissant_rideau", 7, 2, 3}};
                for (Object[] t : d) {
                    int x0 = x + (int) t[1], w = (int) t[2], h = (int) t[3];
                    command(server, String.format("fill %d %d %d %d %d %d air", x0, y, z, x0 + w - 1, y + h - 1, z));
                    // (facing south: the cells run along the counter-clockwise side, east)
                    for (int i = 0; i < w * h; i++) {
                        command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=south,part=%d]", x0 + i % w, y + i / w, z, t[0], i));
                    }
                }
                look(server, new Vec3(x + 0.5, y + 1.2, z + 11.5), new Vec3(x + 0.5, y + 2.4, z + 0.5));
            });
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_portes_fermees"));
        int[] cells = {-11, -7, -1, 4, 7};
        for (int k = 0; k < 2; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                for (int c : cells) {
                    click236(server, new BlockPos(x + c, y, z));
                }
                server.executeBlocking(() -> {
                    command(server, String.format("setblock %d %d %d minecraft:%s", x, y + 3, z, kk == 0 ? "redstone_block" : "smooth_stone"));
                    command(server, String.format("setblock %d %d %d minecraft:%s", x + 4, y + 2, z, kk == 0 ? "redstone_block" : "smooth_stone"));
                });
                return 9;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q236_portes_" + (kk == 0 ? "ouvrant" : "fermant")));
            STEPS.add(mc2 -> 40);
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var l = server.getLevel(Behemoon.LEVEL);
                    StringBuilder b = new StringBuilder("q236 doors " + (kk == 0 ? "open" : "shut") + ":");
                    for (int c : cells) {
                        b.append(" ").append(l.getBlockState(new BlockPos(x + c, y, z)));
                    }
                    log(b.toString());
                });
                return shot(mc2, "scarlet_q236_portes_" + (kk == 0 ? "ouvertes" : "refermees"));
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> command(server, String.format("fill %d %d %d %d %d %d air", x - 12, y, z, x + 12, y + 7, z)));
            return 5;
        });
        clear.run();
        // the ballista: seen, manned by the tester, shot; then a legionnaire serves one
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("setblock %d %d %d behemothmoon:legion_baliste[facing=south]", x, y, z));
                look(server, new Vec3(x + 3.3, y + 0.4, z + 3.6), new Vec3(x + 0.5, y + 1.0, z + 0.5));
            });
            return 50;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_baliste"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                p.getInventory().clearContent();
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 5));
                q235[1] = foe(l, net.minecraft.world.entity.EntityType.HUSK, x + 0.5, y, z + 22.5, 400, false);
                look(server, new Vec3(x + 0.5, y, z - 1.6), new Vec3(x + 0.5, y + 1.5, z + 22.5));
            });
            return 15;
        });
        STEPS.add(mc2 -> {
            click236(server, new BlockPos(x, y, z));
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q236 gunner: riding " + sp(server).getVehicle() + ", standing at " + sp(server).position().subtract(x, y, z)));
            mc2.player.setXRot(1.5F);
            mc2.player.setYRot(0);
            return 6;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_baliste_poste"));
        STEPS.add(mc2 -> {
            dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.legion.Baliste.Feu());
            return 3;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_baliste_tir"));
        STEPS.add(mc2 -> 14);
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_baliste_recharge"));
        STEPS.add(mc2 -> 30);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log("q236 after the shot: arrows left " + p.getInventory().countItem(net.minecraft.world.item.Items.ARROW) + ", foe at " + ((net.minecraft.world.entity.LivingEntity) q235[1]).getHealth() + " of 400");
                p.stopRiding();
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                ((net.minecraft.world.entity.Entity) q235[1]).discard();
                var l = server.getLevel(Behemoon.LEVEL);
                q235[1] = foe(l, net.minecraft.world.entity.EntityType.HUSK, x + 4.5, y, z + 27.5, 400, false);
                q235[0] = put(l, "legionnaire_de_ligne", x - 6.5, y, z - 5.5, 0);
                q235c(0).setTarget((net.minecraft.world.entity.LivingEntity) q235[1]);
                look(server, new Vec3(x - 4.5, y + 1.8, z - 4.5), new Vec3(x + 1.5, y + 1.0, z + 3.5));
            });
            return 170;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q236 legionnaire at " + q235c(0).position().subtract(x, y, z) + ", serving "
                    + (server.getLevel(Behemoon.LEVEL).getBlockEntity(new BlockPos(x, y, z)) instanceof dev.behemothmoon.legion.Baliste.Affut b ? b.servant + " (his id " + q235c(0).getId() + ")" : "none")
                    + ", foe at " + ((net.minecraft.world.entity.LivingEntity) q235[1]).getHealth() + " of 400"));
            return shot(mc2, "scarlet_q236_baliste_legion");
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> command(server, String.format("setblock %d %d %d air", x, y, z)));
            return 5;
        });
        clear.run();
        // the mirror
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("setblock %d %d %d behemothmoon:miroir_aelthir[facing=north,half=lower]", x, y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:miroir_aelthir[facing=north,half=upper]", x, y + 1, z));
                ServerPlayer p = sp(server);
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id("selenite_chestplate"))));
                look(server, new Vec3(x + 0.5, y, z - 2), new Vec3(x + 0.5, y + 1.2, z + 0.5));
            });
            return 30;
        });
        screen235("miroir_menu", mc2 -> click236(server, new BlockPos(x, y, z)), 45);
        screen235("miroir_reflet", mc2 -> {
            if (mc2.screen instanceof dev.behemothmoon.aelthir.MiroirEcran m) {
                m.aller(1);
            }
        }, 30);
        screen235("miroir_aelthir", mc2 -> {
            if (mc2.screen instanceof dev.behemothmoon.aelthir.MiroirEcran m) {
                m.aller(2);
                log("q236 mirror questions: " + m.questions());
            }
        }, 50);
        screen235("miroir_reponse", mc2 -> {
            if (mc2.screen instanceof dev.behemothmoon.aelthir.MiroirEcran m) {
                m.demander("seul");
            }
        }, 40);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("q236 spoken to Aelthir: " + dev.behemothmoon.val.Causerie.faits(sp(server)).getBoolean("aelthir"));
                command(server, String.format("fill %d %d %d %d %d %d air", x, y, z, x, y + 1, z));
            });
            return 1;
        });
        clear.run();
        // the scout's quest, in the Vale itself
        BlockPos[] at = new BlockPos[3];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var f = moon.findClosestBiome3d(b -> b.is(BehemothMoon.id("selenian_vale")), new BlockPos(x, 64, z), 6400, 32, 64);
                at[0] = f == null ? new BlockPos(0, 80, 0) : f.getFirst();
                log("q236 vale at " + at[0]);
                sp(server).teleportTo(moon, at[0].getX() + 0.5, 130, at[0].getZ() + 0.5, 0, 40);
                sp(server).getAbilities().flying = true;
                sp(server).onUpdateAbilities();
            });
            return 260;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                int gy = moon.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at[0].getX(), at[0].getZ());
                q235[0] = put(moon, "grand_gardien", at[0].getX() + 0.5, gy, at[0].getZ() + 0.5, 180);
                look(server, new Vec3(at[0].getX() - 0.7, gy, at[0].getZ() - 3.1), new Vec3(at[0].getX() + 0.5, gy + 1.3, at[0].getZ() + 0.5));
            });
            return 60;
        });
        screen235("gardien_1", mc2 -> server.executeBlocking(() -> q235c(0).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND)), 40);
        screen235("gardien_2", mc2 -> dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "depart")), 80);
        STEPS.add(mc2 -> {
            long t = System.currentTimeMillis();
            dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), "chemin"));
            log("q236 way asked");
            return 320;
        });
        STEPS.add(mc2 -> {
            log("q236 cap: " + CapHud.cap() + ", screen " + (mc2.screen instanceof CauserieScreen s ? s.page().title().getString() + " / " + s.page().words() : "none"));
            return shot(mc2, "scarlet_q236_gardien_chemin");
        });
        STEPS.add(mc2 -> {
            mc2.setScreen(null);
            keepScreen = false;
            mc2.options.hideGui = false;
            server.executeBlocking(() -> {
                sp(server).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                sp(server).setInvulnerable(true);
            });
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_fleche"));
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            server.executeBlocking(() -> {
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                at[1] = CapHud.cap() == null ? at[0] : CapHud.cap().to();
                look(server, new Vec3(at[1].getX() + 11.5, at[1].getY() + 19, at[1].getZ() + 14.5), Vec3.atCenterOf(at[1]));
            });
            return 200;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_pont_1"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(at[1].getX() - 5.5, at[1].getY() + 9, at[1].getZ() - 9.5), Vec3.atCenterOf(at[1])));
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_pont_2"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var all = l.getEntitiesOfClass(dev.behemothmoon.val.Eclaireuse.Tombee.class, new net.minecraft.world.phys.AABB(at[1]).inflate(8));
                q235[1] = all.isEmpty() ? null : all.get(0);
                log("q236 scout: " + all + ", block under " + l.getBlockState(at[1].below()) + ", at " + l.getBlockState(at[1]));
                if (q235[1] != null) {
                    look(server, q235c(1).position().add(1.2, 1.4, 1.2), q235c(1).position().add(0, 0.2, 0));
                }
            });
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_eclaireuse"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                if (q235c(1) != null) {
                    log("q236 picked up: " + q235c(1).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND) + ", stage " + dev.behemothmoon.val.Eclaireuse.stage(sp(server)) + ", lantern "
                            + sp(server).getInventory().countItem(dev.behemothmoon.registry.ModItems.LANTERNE_ETEINTE.get()));
                }
                var g = q235c(0);
                look(server, g.position().add(-1.2, 0, -3.4), g.position().add(0, 1.3, 0));
            });
            return 80;
        });
        STEPS.add(mc2 -> {
            // (his land went away with the camera: he is another object now)
            server.executeBlocking(() -> {
                for (var g : server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.val.GrandGardien.class, new net.minecraft.world.phys.AABB(sp(server).blockPosition()).inflate(24))) {
                    q235[0] = g;
                }
                look(server, q235c(0).position().add(-1.2, 0, -3.4), q235c(0).position().add(0, 1.3, 0));
            });
            return 30;
        });
        String[] talk = {"", "verite", "eclat", "guerre", "serment", "appel"};
        for (String t : talk) {
            screen235("gardien_" + (t.isEmpty() ? "retour" : t), mc2 -> {
                if (t.isEmpty()) {
                    server.executeBlocking(() -> q235c(0).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND));
                } else {
                    dev.behemothmoon.network.BMNetwork.CHANNEL.sendToServer(new dev.behemothmoon.val.Causerie.Answer(q235c(0).getId(), t));
                }
            }, 40);
        }
        STEPS.add(mc2 -> {
            mc2.setScreen(null);
            keepScreen = false;
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log("q236 quest end: stage " + dev.behemothmoon.val.Eclaireuse.stage(p) + ", inventory " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).map(Object::toString).toList()
                        + ", bridges known " + dev.behemothmoon.worldgen.PontDuVal.Ponts.of(server.getLevel(Behemoon.LEVEL)).all);
            });
            log("q236 cap after: " + CapHud.cap());
            return 5;
        });
        // a bridge made by the world, if one is near
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var all = dev.behemothmoon.worldgen.PontDuVal.Ponts.of(moon).all;
                var far = all.stream().map(dev.behemothmoon.worldgen.PontDuVal.Site::middle).filter(m -> !m.equals(at[1])).findFirst().orElse(null);
                if (far != null) {
                    sp(server).teleportTo(moon, far.getX() + 13.5, far.getY() + 6, far.getZ() + 13.5, 135, 20);
                    look(server, new Vec3(far.getX() + 13.5, far.getY() + 6, far.getZ() + 13.5), Vec3.atCenterOf(far));
                }
                log("q236 a bridge of the world: " + far);
            });
            return 160;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q236_pont_du_monde"));
    }

    /** C. Korvath and Ysmera, challenged, through their three phases, to the end. */
    private static void bosses235(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                q235[0] = put(server.getLevel(Behemoon.LEVEL), "korvath", x + 0.5, y, z + 0.5, 0);
                fighter(server);
                look(server, new Vec3(x + 2.5, y, z + 8), new Vec3(x + 0.5, y + 2, z + 0.5));
            });
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_korvath_repos"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q235 korvath challenged: " + q235c(0).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND)));
            return 1;
        });
        when("korvath_entree", () -> at(0, "korvath.entree", 5.5), 200);
        STEPS.add(mc2 -> 60);
        Runnable hold = () -> server.executeBlocking(() -> {
            var k = q235c(0);
            Vec3 at = k.position().add(Vec3.directionFromRotation(0, k.yBodyRot).scale(9)).add(0, 0.2, 0);
            look(server, at, k.position().add(0, 2, 0));
        });
        // an ordinary fight for 20 s: what he chooses, whom he wounds (log); a picture of a blow
        STEPS.add(mc2 -> {
            hold.run();
            return 1;
        });
        when("korvath_marteau", () -> q235c(0).clip().matches("korvath\\.(rappel|bond|seisme|revers|talon)") && q235c(0).clipTime() > 1.9, 600);
        STEPS.add(mc2 -> 200);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                q235c(0).setHealth(q235c(0).getMaxHealth() * 0.55F);
                log("q235 korvath titans: " + server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.KorvathTitan.class, q235c(0).getBoundingBox().inflate(60)).size());
            });
            hold.run();
            return 1;
        });
        when("korvath_ascension", () -> at(0, "korvath.ascension", 2.0), 400);
        STEPS.add(mc2 -> 80);
        STEPS.add(mc2 -> {
            hold.run();
            return 1;
        });
        // (his Judgment asks for a foe 7 to 17 blocks away and a free lane: the tester keeps 12 blocks away, without his Titans)
        long[] far = {0};
        when("korvath_jugement", () -> {
            long now = server.overworld().getGameTime();
            if (now > far[0] && !at(0, "korvath.jugement", 0.0) && !q235c(0).busy()) {
                far[0] = now + 12;
                server.executeBlocking(() -> {
                    for (var t : server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.KorvathTitan.class, q235c(0).getBoundingBox().inflate(60))) {
                        t.discard();
                    }
                    view(server, q235c(0), 12, 0, 0.2, 2);
                });
            }
            return at(0, "korvath.jugement", 5.0);
        }, 500);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> q235c(0).setHealth(q235c(0).getMaxHealth() * 0.35F));
            hold.run();
            return 1;
        });
        when("korvath_apogee", () -> at(0, "korvath.apogee", 2.9), 500);
        STEPS.add(mc2 -> {
            hold.run();
            return 40;
        });
        when("korvath_verdict", () -> at(0, "korvath.verdict", 4.2), 600);
        when("korvath_verdict_onde", () -> at(0, "korvath.verdict", 7.9), 200);
        STEPS.add(mc2 -> {
            log("q235 camera after the Verdict: " + mc2.options.getCameraType());
            server.executeBlocking(() -> {
                var k = q235c(0);
                log(String.format("q235 korvath: phase look %s, hp %.0f / %.0f, speed %.3f, attack %.1f, armour %.1f, titans %d", k.species().id, k.getHealth(), k.getMaxHealth(),
                        k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE),
                        k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR),
                        server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.KorvathTitan.class, k.getBoundingBox().inflate(60)).size()));
                k.hurt(server.getLevel(Behemoon.LEVEL).damageSources().playerAttack(sp(server)), 100000);
            });
            hold.run();
            return 1;
        });
        when("korvath_mort", () -> q235c(0).deathTime > 50, 120);
        STEPS.add(mc2 -> 80);
        Runnable loot = () -> STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var l = server.getLevel(Behemoon.LEVEL);
                var box = new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(45, 20, 45);
                log("q235 loot: " + l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).stream().map(i -> i.getItem().toString()).toList() + ", orbs "
                        + l.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).stream().mapToInt(o -> o.value).sum() + ", player total xp " + sp(server).totalExperience);
            });
            return 5;
        });
        loot.run();
        clear.run();
        // Ysmera
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                q235[0] = put(server.getLevel(Behemoon.LEVEL), "ysmera", x + 0.5, y, z + 0.5, 0);
                fighter(server);
                look(server, new Vec3(x + 2.5, y, z + 8), new Vec3(x + 0.5, y + 2, z + 0.5));
            });
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_ysmera_repos"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q235 ysmera challenged: " + q235c(0).mobInteract(sp(server), net.minecraft.world.InteractionHand.MAIN_HAND)));
            return 1;
        });
        when("ysmera_spectres", () -> at(0, "ysmera.spectres", 2.1), 300);
        when("ysmera_spectres_vol", () -> at(0, "ysmera.spectres", 3.9), 100);
        when("ysmera_chaines", () -> at(0, "ysmera.chaines", 1.35), 300);
        when("ysmera_chaines_prises", () -> at(0, "ysmera.chaines", 2.4), 100);
        STEPS.add(mc2 -> {
            // from outside, the camera's own body in the chains
            mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            return 1;
        });
        when("ysmera_rayon", () -> at(0, "ysmera.rayon", 2.2), 300);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                // a blow on the dome, a blow on one's own chain
                var k = q235c(0);
                boolean dome = k.hurt(k.damageSources().playerAttack(sp(server)), 40);
                var links = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, sp(server).getBoundingBox().inflate(4));
                boolean first = !links.isEmpty() && links.get(0).hurt(k.damageSources().playerAttack(sp(server)), 120);
                boolean second = !links.isEmpty() && links.get(0).hurt(k.damageSources().playerAttack(sp(server)), 120);
                log("q235 ysmera: blow through the dome " + dome + ", links " + links.size() + ", chain blows " + first + " " + second);
            });
            return 1;
        });
        when("ysmera_rupture", () -> true, 1);
        STEPS.add(mc2 -> {
            mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return 1;
        });
        when("ysmera_feu", () -> at(0, "ysmera.feu_celeste", 3.4), 400);
        when("ysmera_feu_2", () -> at(0, "ysmera.feu_celeste", 5.1), 200);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                q235c(0).setHealth(q235c(0).getMaxHealth() * 0.55F);
                var k = q235c(0);
                look(server, k.position().add(Vec3.directionFromRotation(0, k.yBodyRot).scale(9)).add(0, 0.2, 0), k.position().add(0, 2.6, 0));
            });
            return 1;
        });
        when("ysmera_ascension", () -> at(0, "ysmera.ascension", 3.2), 400);
        when("ysmera_ascension_eclat", () -> at(0, "ysmera.ascension", 3.75), 60);
        STEPS.add(mc2 -> 120);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> q235c(0).setHealth(q235c(0).getMaxHealth() * 0.35F));
            return 1;
        });
        when("ysmera_eclipse", () -> at(0, "ysmera.eclipse", 4.0), 400);
        STEPS.add(mc2 -> 100);
        when("ysmera_iii", () -> at(0, "ysmera.rayon", 2.4) || at(0, "ysmera.feu_celeste", 4.0), 900);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var k = q235c(0);
                var moon = server.getLevel(Behemoon.LEVEL);
                log(String.format("q235 ysmera: look %s, hp %.0f / %.0f, attack %.1f, armour %.1f, mages %d, wraiths %d", k.species().id, k.getHealth(), k.getMaxHealth(),
                        k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), k.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR),
                        all(moon, k.position(), 60, "graveur_des_sceaux").size() + all(moon, k.position(), 60, "aiguilleur_de_sang").size(),
                        moon.getEntitiesOfClass(dev.behemothmoon.ysmera.SpectreInfernal.class, k.getBoundingBox().inflate(60)).size()));
                k.setInvulnerable(false);
            });
            return 1;
        });
        when("ysmera_avant_mort", () -> !q235c(0).isInvulnerable() && !q235c(0).clip().equals("ysmera.rayon"), 300);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var k = q235c(0);
                boolean ok = k.hurt(k.damageSources().playerAttack(sp(server)), 100000);
                log("q235 ysmera last blow: " + ok + ", alive " + k.isAlive());
                look(server, k.position().add(Vec3.directionFromRotation(0, k.yBodyRot).scale(8)).add(0, 0.2, 0), k.position().add(0, 2.6, 0));
            });
            return 1;
        });
        when("ysmera_mort", () -> q235c(0).deathTime > 40, 120);
        when("ysmera_mort_fin", () -> q235c(0).deathTime > 67, 60);
        STEPS.add(mc2 -> 80);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var moon = server.getLevel(Behemoon.LEVEL);
                Vec3 c = new Vec3(x, y, z);
                log("q235 after her: mages " + (all(moon, c, 60, "graveur_des_sceaux").size() + all(moon, c, 60, "aiguilleur_de_sang").size()) + ", wraiths "
                        + moon.getEntitiesOfClass(dev.behemothmoon.ysmera.SpectreInfernal.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(60)).size()
                        + ", links " + moon.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(60)).size());
            });
            return 1;
        });
        loot.run();
        clear.run();
    }

    /** D. Varkhûn: his eyes, his skin, his walk, his blows one after the other, his flight. */
    private static void varkhun235(MinecraftServer server, int x, int y, int z, Runnable clear) {
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var v = fr.behemoon.varkhun.VarkhunModule.DRAGON.get().create(moon);
                v.moveTo(x + 0.5, y, z + 18.5, 180, 0);
                v.setPersistenceRequired();
                v.setNoAi(true);
                moon.addFreshEntity(v);
                q234[2] = v;
                look(server, new Vec3(x + 3.5, y + 3.5, z - 1), new Vec3(x + 0.5, y + 4.5, z + 10));
            });
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_varkhun_face"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> look(server, new Vec3(x - 14, y + 3, z + 6), new Vec3(x + 0.5, y + 4.5, z + 17)));
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q235_varkhun_flanc"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var v = (fr.behemoon.varkhun.Varkhun) q234[2];
                fr.behemoon.varkhun.Varkhun.TRACE = t -> log("q235 varkhun " + (moon.getGameTime() % 100000) + ": " + t);
                fighter(server);
                sp(server).setInvulnerable(false); // (what cannot be hurt is no prey to him)
                sp(server).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 24000, 4, false, false));
                look(server, new Vec3(x + 0.5, y, z - 8), new Vec3(x + 0.5, y + 4, z + 18));
                v.setNoAi(false);
                v.setTarget(sp(server));
            });
            return 40;
        });
        // each blow taken at its moment: the tester waits where the blow asks for him (near, middle, far), then looks
        double[] far = {9, 24, 12, 30, 9, 20, 34, 10, 26, 12, 40, 9};
        for (int i = 0; i < far.length; i++) {
            int ii = i;
            String[] what = {""};
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var v = (fr.behemoon.varkhun.Varkhun) q234[2];
                    Vec3 to = v.position().add(Vec3.directionFromRotation(0, v.getYRot() + (ii % 3 - 1) * 22).scale(far[ii]));
                    double px = net.minecraft.util.Mth.clamp(to.x, x - 26, x + 26), pz = net.minecraft.util.Mth.clamp(to.z, z - 26, z + 46);
                    look(server, new Vec3(px, y + 0.1, pz), v.position().add(0, 4.5, 0));
                    log(String.format("q235 varkhun put at %.1f, act %s", sp(server).distanceTo(v), v.doing()));
                });
                return 6;
            });
            long[] since = {0};
            STEPS.add(mc2 -> {
                var v = (fr.behemoon.varkhun.Varkhun) q234[2];
                String now = String.valueOf(v.doing());
                long t = mc2.level.getGameTime();
                if (since[0] == 0) {
                    since[0] = t;
                }
                if (java.util.Set.of("IDLE", "WALK", "RUN", "SLEEP", "FLIGHT", "WAKE", "LIE").contains(now) && t - since[0] < 160) {
                    index--;
                    polling = true;
                    return 0;
                }
                what[0] = now.toLowerCase(java.util.Locale.ROOT);
                return 9;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var v = (fr.behemoon.varkhun.Varkhun) q234[2];
                    // (seen from the side, from farther than he strikes)
                    Vec3 at = v.position().add(Vec3.directionFromRotation(0, v.getYRot() + (ii % 2 == 0 ? 55 : -40)).scale(27)).add(0, 3.5, 0);
                    look(server, new Vec3(at.x, Math.max(y + 2.0, at.y), at.z), v.position().add(0, 4, 0));
                });
                return 3;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q235_varkhun_" + ii + "_" + what[0]));
            STEPS.add(mc2 -> 25);
        }
        STEPS.add(mc2 -> {
            fr.behemoon.varkhun.Varkhun.TRACE = null;
            return 1;
        });
        clear.run();
    }

    /** v2.34.0 - Alexandre's 19/12 evening batch (plan scarlet, only=q234): treasures, wings, advancements, seats, inn jobs, guards, Varkhûn. */
    private static final Object[] q234 = new Object[8];

    private static float q234Face(ServerPlayer p, net.minecraft.world.entity.Entity e) {
        return (float) (Math.atan2(e.getZ() - p.getZ(), e.getX() - p.getX()) * 180.0 / Math.PI) - 90.0F;
    }

    private static void scarlet234(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        final java.util.List<String> heard = new java.util.ArrayList<>();
        final boolean[] on = new boolean[2];
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.PlayLevelSoundEvent.AtPosition e) -> {
            if (on[0] && e.getSound() != null) {
                heard.add(e.getSound().value().getLocation().getPath() + "@" + e.getSource().getName());
            }
        });
        // the guards' clips as they change, and the gauntlet guard's kick: the foe's distance before and 1.2 s after
        final java.util.Map<Integer, String> lastClip = new java.util.HashMap<>();
        final long[] kick = new long[2];
        final double[] kickFrom = new double[1];
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
            if (!on[1] || e.phase != net.minecraftforge.event.TickEvent.Phase.END) {
                return;
            }
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            long now = moon.getGameTime();
            for (int i = 0; i < 2; i++) {
                if (!(q234[i] instanceof dev.behemothmoon.creature.BehemoonCreature g) || !g.isAlive()) {
                    continue;
                }
                String c = g.clip();
                if (!c.equals(lastClip.get(i))) {
                    lastClip.put(i, c);
                    log(String.format("q234 %s %d: %s, target %s", g.baseSpecies().id, now % 100000, c, g.getTarget() == null ? "-" : String.format("%.1f", g.distanceTo(g.getTarget()))));
                    if (i == 1 && c.equals("expulsion") && g.getTarget() != null) {
                        kick[0] = now + 24;
                        kickFrom[0] = g.distanceTo(g.getTarget());
                        q234[7] = g.getTarget();
                    }
                }
            }
            if (kick[0] != 0 && now >= kick[0] && q234[7] instanceof net.minecraft.world.entity.LivingEntity t && q234[1] instanceof dev.behemothmoon.creature.BehemoonCreature g) {
                log(String.format("q234 kick: foe %s at %.1f blocks before, %.1f after", t.getType().toShortString(), kickFrom[0], g.distanceTo(t)));
                kick[0] = 0;
            }
        });
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 300));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 12.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..200]", x, y, z));
                for (int dy = 0; dy <= 15; dy += 3) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 30, y + dy, z - 30, x + 30, y + dy + 2, z + 50));
                }
                for (int dz = -30; dz <= 50; dz += 20) {
                    command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x - 30, y - 3, z + dz, x + 30, y - 1, z + Math.min(50, dz + 19)));
                }
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.teleportTo(moon, x + 0.5, y, z + 12.5, 180.0F, 15.0F);
                log("q234 advancements loaded: " + server.getAdvancements().getAllAdvancements().stream().filter(v -> v.getId().getNamespace().equals("behemothmoon")).count()
                        + "; tabs " + java.util.Arrays.stream(new String[]{"equipement", "nature", "faune", "peuple_du_val"})
                        .map(k -> k + (server.getAdvancements().getAdvancement(BehemothMoon.id(k)) != null ? " ok" : " MISSING")).toList());
                // A. the inn's jobs: three counters in a row, a fourth shut in stone (unreachable), six Séléniens without a trade
                for (int i = 0; i < 3; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:comptoir_auberge[facing=south]", x - 6 + 3 * i, y, z - 20));
                }
                command(server, String.format("fill %d %d %d %d %d %d minecraft:stone hollow", x + 5, y - 1, z - 22, x + 9, y + 3, z - 18));
                command(server, String.format("setblock %d %d %d behemothmoon:comptoir_auberge[facing=south]", x + 7, y, z - 20));
                String[] looks = {"ivoire", "jade", "ivoire", "jade", "ivoire", "jade"};
                for (int i = 0; i < 6; i++) {
                    command(server, String.format("summon minecraft:villager %d %d %d {VillagerData:{type:\"behemothmoon:selenien_%s\",profession:\"minecraft:none\",level:1},PersistenceRequired:1b}",
                            x - 5 + 2 * i, y, z - 10, looks[i]));
                }
                mc2.options.hideGui = true;
            });
            return 200;
        });
        STEPS.add(mc2 -> 200);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var all = moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(40));
                q234[6] = all;
                log("q234 inn jobs after 20 s: " + all.stream().map(SkyShots::q232Who).toList() + " -> innkeepers "
                        + all.stream().filter(v -> dev.behemothmoon.val.ValCitizens.job(v) == dev.behemothmoon.val.ValBrain.Job.AUBERGISTE).count() + "/3 (4th counter walled in)");
                // B. seats: two tables, a stool on each side of each, two more stools apart
                for (int t = 0; t < 2; t++) {
                    int tz = z - 12 + 4 * t;
                    command(server, String.format("setblock %d %d %d behemothmoon:table_auberge[facing=south]", x + 12, y, tz));
                    command(server, String.format("setblock %d %d %d behemothmoon:tabouret_val[facing=east]", x + 11, y, tz));
                    command(server, String.format("setblock %d %d %d behemothmoon:tabouret_val[facing=west]", x + 13, y, tz));
                }
                command(server, String.format("setblock %d %d %d behemothmoon:tabouret_val[facing=south]", x - 12, y, z - 6));
                command(server, String.format("setblock %d %d %d behemothmoon:tabouret_val[facing=south]", x - 14, y, z - 6));
            });
            return 200;
        });
        for (int k = 0; k < 2; k++) {
            final int kk = k;
            STEPS.add(mc2 -> 200);
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    @SuppressWarnings("unchecked") var all = (java.util.List<net.minecraft.world.entity.npc.Villager>) q234[6];
                    log("q234 seats at " + (20 + 10 * kk) + " s: " + all.stream().map(v -> q232Who(v) + (v.getVehicle() instanceof dev.behemothmoon.val.ValSeat s
                            ? String.format(" SEATED yaw %.0f at %s", s.getYRot(), s.blockPosition().toShortString()) : " standing at " + v.blockPosition().toShortString())).toList());
                    sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 16.5, y + 2.5, z - 1.5, 150.0F, 22.0F);
                });
                yaw = 150.0F;
                pitch = 22.0F;
                return 20;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q234_assis_" + kk));
        }
        // the player sits on a free stool (right-click), seen from the front
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                BlockPos stool = null;
                for (BlockPos q : new BlockPos[]{new BlockPos(x - 12, y, z - 6), new BlockPos(x - 14, y, z - 6), new BlockPos(x + 11, y, z - 12), new BlockPos(x + 13, y, z - 12),
                        new BlockPos(x + 11, y, z - 8), new BlockPos(x + 13, y, z - 8)}) {
                    if (moon.getEntitiesOfClass(dev.behemothmoon.val.ValSeat.class, new net.minecraft.world.phys.AABB(q)).isEmpty()) {
                        stool = q;
                        break;
                    }
                }
                if (stool == null) {
                    log("q234 player seat: no free stool");
                    return;
                }
                p.teleportTo(moon, stool.getX() + 0.5, y, stool.getZ() + 2.0, 180.0F, 30.0F);
                var st = moon.getBlockState(stool);
                var r = st.use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(stool), net.minecraft.core.Direction.UP, stool, false));
                var adv = server.getAdvancements().getAdvancement(BehemothMoon.id("tabouret"));
                log(String.format("q234 player seat: %s, vehicle %s, feet %.2f above the stool's block, advancement %s", r, p.getVehicle() == null ? "-" : p.getVehicle().getType().toShortString(),
                        p.getY() - stool.getY(), adv == null ? "missing" : p.getAdvancements().getOrStartProgress(adv).isDone() ? "done" : "not done"));
            });
            mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q234_joueur_assis"));
        STEPS.add(mc2 -> {
            mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.stopRiding();
                log(String.format("q234 player got up at %s", p.blockPosition().toShortString()));
                // C. the heliorite armour, all four pieces
                for (String piece : new String[]{"heliorite_helmet", "heliorite_chestplate", "heliorite_leggings", "heliorite_boots"}) {
                    p.getInventory().add(bm(piece, 1));
                }
            });
            return 10;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                for (String k : new String[]{"heliorite_armure", "heliorite_armure_complete"}) {
                    var adv = server.getAdvancements().getAdvancement(BehemothMoon.id(k));
                    log("q234 advancement " + k + ": " + (adv == null ? "missing" : p.getAdvancements().getOrStartProgress(adv).isDone() ? "done" : "not done"));
                }
                // D. the masters' treasures: ripe wheat 7 x 7, animals of Béhémoon and the Overworld, ores under the floor, items on the ground
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=minecraft:villager,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:farmland[moisture=7]", x - 3, y - 1, z + 12, x + 3, y - 1, z + 18));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:wheat[age=7]", x - 3, y, z + 12, x + 3, y, z + 18));
                command(server, String.format("setblock %d %d %d minecraft:diamond_ore", x + 2, y - 2, z + 15));
                command(server, String.format("setblock %d %d %d minecraft:iron_ore", x - 2, y - 2, z + 16));
                java.util.List<net.minecraft.world.entity.Entity> herd = new java.util.ArrayList<>();
                herd.add(put(moon, "valcorne", x + 22.5, y, z + 15.5, 0));
                herd.add(put(moon, "sautefaille_du_croissant", x - 20.5, y, z + 15.5, 0));
                herd.add(put(moon, "plieur_de_cime", x + 0.5, y, z + 38.5, 0));
                var cow = net.minecraft.world.entity.EntityType.COW.create(moon);
                cow.moveTo(x + 25.5, y, z + 28.5, 0, 0);
                cow.setPersistenceRequired();
                moon.addFreshEntity(cow);
                herd.add(cow);
                var horse = net.minecraft.world.entity.EntityType.HORSE.create(moon);
                horse.moveTo(x - 24.5, y, z + 30.5, 0, 0);
                horse.setPersistenceRequired();
                moon.addFreshEntity(horse);
                herd.add(horse);
                q234[5] = herd;
                command(server, String.format("summon minecraft:zombie %d %d %d {NoAI:1b,PersistenceRequired:1b}", x + 28, y, z + 45));
                for (int i = 0; i < 4; i++) {
                    command(server, String.format("summon minecraft:item %d %d %d {Item:{id:\"minecraft:apple\",Count:3b}}", x - 8 + 5 * i, y, z + 24));
                }
                p.teleportTo(moon, x + 0.5, y, z + 15.5, 0.0F, 60.0F);
                p.getInventory().add(bm("selenite_gem", 4));
                var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                sword.setDamageValue(200);
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, sword);
            });
            yaw = 0.0F;
            pitch = 60.0F;
            return 20;
        });
        String[] order = {"grelot_prairies", "faucille_ilun", "rosee_cimes", "bobine_brume", "amphore_gue", "nacre_racines", "diapason_voutes", "etau_nomade",
                "lanterne_ronde", "encensoir_frondes", "sceau_courrier", "oculaire_ilun"};
        for (String id : order) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    var stack = bm(id, 1);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                    int ripe = 0;
                    for (BlockPos q : BlockPos.betweenClosed(x - 3, y, z + 12, x + 3, y, z + 18)) {
                        ripe += moon.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.CropBlock c && c.isMaxAge(moon.getBlockState(q)) ? 1 : 0;
                    }
                    heard.clear();
                    on[0] = true;
                    var r = stack.getItem().use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                    on[0] = false;
                    int ripe2 = 0;
                    for (BlockPos q : BlockPos.betweenClosed(x - 3, y, z + 12, x + 3, y, z + 18)) {
                        ripe2 += moon.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.CropBlock c && c.isMaxAge(moon.getBlockState(q)) ? 1 : 0;
                    }
                    long glowing = moon.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(96), net.minecraft.world.entity.LivingEntity::hasGlowingTag).size();
                    log(String.format("q234 treasure %s: %s, sounds %s, ripe wheat %d -> %d, glowing %d, offhand damage %d, effects %s", id, r.getResult(), heard, ripe, ripe2, glowing,
                            p.getOffhandItem().getDamageValue(), p.getActiveEffects().stream().map(i -> i.getEffect().getDescriptionId().replace("effect.minecraft.", "")).toList()));
                });
                return 10;
            });
            if (id.equals("grelot_prairies")) {
                for (int k = 0; k < 2; k++) {
                    final int kk = k;
                    STEPS.add(mc2 -> {
                        server.executeBlocking(() -> {
                            ServerPlayer p = sp(server);
                            @SuppressWarnings("unchecked") var herd = (java.util.List<net.minecraft.world.entity.Entity>) q234[5];
                            log("q234 bell after " + (5 + 5 * kk) + " s: " + herd.stream().map(e -> e == null ? "-" : String.format("%s %.1f blocks%s", e.getType().toShortString(), e.distanceTo(p),
                                    e.hasGlowingTag() ? " glowing" : "")).toList());
                        });
                        return 100;
                    });
                }
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y + 4, z + 6.5, 0.0F, 25.0F));
                    yaw = 0.0F;
                    pitch = 25.0F;
                    return 10;
                });
                STEPS.add(mc2 -> shot(mc2, "scarlet_q234_grelot"));
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y, z + 15.5, 0.0F, 60.0F));
                    return 5;
                });
            }
        }
        // E. the Vesh wings: folded, spread, beating
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                String[] names = {"", "deploy", "beat"};
                for (int i = 0; i < 3; i++) {
                    var st = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(moon);
                    st.moveTo(x - 16.5 + 4 * i, y, z + 16.5, 0, 0);
                    st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(dev.behemothmoon.gear.VeshGear.ELYTRA.get()));
                    if (!names[i].isEmpty()) {
                        st.setCustomName(net.minecraft.network.chat.Component.literal(names[i]));
                    }
                    moon.addFreshEntity(st);
                }
                sp(server).teleportTo(moon, x - 12.5, y + 1.2, z + 11.5, 0.0F, 8.0F);
            });
            yaw = 0.0F;
            pitch = 8.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q234_ailes_dos"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 6.0, y + 1.5, z + 17.0, 90.0F, 10.0F));
            yaw = 90.0F;
            pitch = 10.0F;
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q234_ailes_cote"));
        // F. the royal guards: the greatsword at rest, then both against a legionnaire 9 blocks off and two zombies
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                q234[0] = put(moon, "gardien_espadon", x + 0.5, y, z + 5.5, 0);
                sp(server).teleportTo(moon, x + 4.0, y + 0.6, z + 6.0, 90.0F, 8.0F);
            });
            yaw = 90.0F;
            pitch = 8.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q234_espadon_repos"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                q234[1] = put(moon, "gardien_gantelets", x + 4.5, y, z + 5.5, 0);
                put(moon, "legionnaire_de_ligne", x + 0.5, y, z + 14.5, 180);
                for (int i = 0; i < 2; i++) {
                    command(server, String.format("summon minecraft:zombie %d %d %d {PersistenceRequired:1b}", x + 5 + 2 * i, y, z + 11));
                }
                sp(server).teleportTo(moon, x + 13.5, y + 2, z + 9.5, 90.0F, 12.0F);
                lastClip.clear();
                on[1] = true;
            });
            yaw = 90.0F;
            pitch = 12.0F;
            return 16;
        });
        for (int k = 0; k < 4; k++) {
            final int kk = k;
            STEPS.add(mc2 -> shot(mc2, "scarlet_q234_gardiens_" + kk));
            STEPS.add(mc2 -> 18);
        }
        STEPS.add(mc2 -> 120);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                on[1] = false;
                StringBuilder b = new StringBuilder();
                for (Object o : new Object[]{q234[0], q234[1]}) {
                    if (o instanceof dev.behemothmoon.creature.BehemoonCreature g) {
                        b.append(String.format(" %s hp %.0f/%.0f", g.baseSpecies().id, g.getHealth(), g.getMaxHealth()));
                    }
                }
                log("q234 guards after 9 s:" + b + "; zombies left " + moon.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class,
                        new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30)).size() + ", legion left " + moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                        new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30), c -> c.baseSpecies().behavior.has("legion")).size());
            });
            return 5;
        });
        // G. Varkhûn: in the open at 30 blocks, then on a 12-block pillar (out of reach: it should take off, pass and breathe)
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                fr.behemoon.varkhun.Varkhun.TRACE = s -> log("q234 varkhun " + (moon.getGameTime() % 100000) + ": " + s);
                ServerPlayer p = sp(server);
                p.teleportTo(moon, x + 0.5, y, z + 0.5, 0.0F, 0.0F);
                p.setInvulnerable(false);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 120, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 120, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 120, 0));
                var v = fr.behemoon.varkhun.VarkhunModule.DRAGON.get().create(moon);
                v.moveTo(x + 0.5, y, z + 30.5, 180, 0);
                v.setPersistenceRequired();
                moon.addFreshEntity(v);
                v.setTarget(p);
                q234[2] = v;
            });
            return 20;
        });
        for (int k = 0; k < 16; k++) {
            final int kk = k;
            if (k == 8) {
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                        command(server, String.format("fill %d %d %d %d %d %d minecraft:obsidian", x - 1, y, z - 13, x + 1, y + 11, z - 11));
                        sp(server).teleportTo(moon, x + 0.5, y + 12, z - 11.5, 0.0F, 0.0F);
                        log("q234 varkhun: the player climbs a 12-block obsidian pillar");
                    });
                    return 5;
                });
            }
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var v = (fr.behemoon.varkhun.Varkhun) q234[2];
                    ServerPlayer p = sp(server);
                    float f = q234Face(p, v);
                    p.setYRot(f);
                    p.setYHeadRot(f);
                    yaw = f;
                    pitch = (float) Math.max(-30.0, Math.min(30.0, -Math.toDegrees(Math.atan2(v.getY() + 6.0 - p.getEyeY(), Math.hypot(v.getX() - p.getX(), v.getZ() - p.getZ())))));
                    log(String.format("q234 varkhun %d s: at %.1f blocks, dy %.1f, airborne %s, player hp %.0f", kk * 2, v.distanceTo(p), v.getY() - p.getY(), !v.onGround(), p.getHealth()));
                    p.setHealth(p.getMaxHealth());
                });
                return 5;
            });
            if (k % 2 == 1) {
                STEPS.add(mc2 -> shot(mc2, "scarlet_q234_varkhun_" + kk));
            }
            STEPS.add(mc2 -> 30);
        }
        STEPS.add(mc2 -> {
            fr.behemoon.varkhun.Varkhun.TRACE = null;
            server.executeBlocking(() -> command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..120]", x, y, z)));
            mc2.setScreen(null);
            keepScreen = false;
            return 5;
        });
        // H. JEI: the greatsword guard, the stool, the bell
        for (String id : new String[]{"gardien_espadon_spawn_egg", "tabouret_val", "grelot_prairies"}) {
            STEPS.add(mc2 -> {
                try {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
                    keepScreen = true;
                    mc2.options.hideGui = false;
                    Class.forName("dev.behemothmoon.compat.BehemoonJei").getMethod("showUses", net.minecraft.world.item.ItemStack.class)
                            .invoke(null, new net.minecraft.world.item.ItemStack(item));
                    log("q234 jei: uses of " + id + " -> " + (mc2.screen == null ? "no screen" : mc2.screen.getClass().getSimpleName()));
                } catch (Throwable t) {
                    log("q234 jei: show " + id + " failed: " + t);
                }
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q234_jei_" + id));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                keepScreen = false;
                mc2.options.hideGui = true;
                return 5;
            });
        }
        STEPS.add(mc2 -> {
            log("q234 done");
            return 1;
        });
    }

    /** v2.34.0 - second look (only=q234b): the ore tuning fork, Varkhûn in the air against a player on a pillar. */
    private static void scarlet234b(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        final java.util.List<String> heard = new java.util.ArrayList<>();
        final boolean[] on = new boolean[1];
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.PlayLevelSoundEvent.AtPosition e) -> {
            if (on[0] && e.getSound() != null) {
                heard.add(e.getSound().value().getLocation().getPath());
            }
        });
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 300));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 12.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..200]", x, y, z));
                for (int dy = 0; dy <= 30; dy += 3) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 30, y + dy, z - 30, x + 30, y + dy + 2, z + 50));
                }
                for (int dz = -30; dz <= 50; dz += 20) {
                    command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x - 30, y - 3, z + dz, x + 30, y - 1, z + Math.min(50, dz + 19)));
                }
                command(server, String.format("setblock %d %d %d minecraft:diamond_ore", x + 2, y - 2, z + 15));
                command(server, String.format("setblock %d %d %d minecraft:iron_ore", x - 2, y - 2, z + 16));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.teleportTo(moon, x + 0.5, y, z + 15.5, 0.0F, 60.0F);
                // how a glowing block display is made (the fork found no ore in q234)
                try {
                    net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                    tag.putString("id", "minecraft:block_display");
                    tag.put("block_state", net.minecraft.nbt.NbtUtils.writeBlockState(moon.getBlockState(new BlockPos(x + 2, y - 2, z + 15))));
                    tag.putBoolean("Glowing", true);
                    var opt = net.minecraft.world.entity.EntityType.create(tag, moon);
                    log("q234b display: create " + opt.map(e -> e.getType().toShortString()).orElse("EMPTY") + ", by " + net.minecraft.world.entity.EntityType.by(tag).map(t -> t.toShortString()).orElse("EMPTY")
                            + ", in forge:ores " + moon.getBlockState(new BlockPos(x + 2, y - 2, z + 15)).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, new net.minecraft.resources.ResourceLocation("forge", "ores"))));
                    var e = net.minecraft.world.entity.EntityType.loadEntityRecursive(tag, moon, en -> {
                        en.moveTo(x + 2, y - 2, z + 15, 0, 0);
                        return en;
                    });
                    log("q234b display: recursive " + (e == null ? "null" : e.getType().toShortString()) + ", added " + (e != null && moon.addFreshEntity(e)));
                } catch (Throwable t) {
                    log("q234b display failed: " + t);
                }
                var stack = bm("diapason_voutes", 1);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                heard.clear();
                on[0] = true;
                var r = stack.getItem().use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                on[0] = false;
                log("q234b diapason: " + r.getResult() + ", sounds " + heard + ", diamond ore "
                        + moon.getBlockState(new BlockPos(x + 2, y - 2, z + 15)) + ", markers " + moon.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,
                        new net.minecraft.world.phys.AABB(new BlockPos(x, y, z + 15)).inflate(20)).size());
                mc2.options.hideGui = true;
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:obsidian", x - 1, y, z - 1, x + 1, y + 11, z + 1));
                fr.behemoon.varkhun.Varkhun.TRACE = s -> log("q234b varkhun " + (moon.getGameTime() % 100000) + ": " + s);
                ServerPlayer p = sp(server);
                p.teleportTo(moon, x + 0.5, y + 12, z + 0.5, 0.0F, 0.0F);
                p.setInvulnerable(false);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 120, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 120, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 120, 0));
                var v = fr.behemoon.varkhun.VarkhunModule.DRAGON.get().create(moon);
                v.moveTo(x + 0.5, y, z + 30.5, 180, 0);
                v.setPersistenceRequired();
                moon.addFreshEntity(v);
                v.setTarget(p);
                q234[2] = v;
            });
            return 20;
        });
        for (int k = 0; k < 18; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var v = (fr.behemoon.varkhun.Varkhun) q234[2];
                    ServerPlayer p = sp(server);
                    float f = q234Face(p, v);
                    p.setYRot(f);
                    p.setYHeadRot(f);
                    yaw = f;
                    pitch = (float) Math.max(-40.0, Math.min(40.0, -Math.toDegrees(Math.atan2(v.getY() + 5.0 - p.getEyeY(), Math.hypot(v.getX() - p.getX(), v.getZ() - p.getZ())))));
                    log(String.format("q234b varkhun %d s: at %.1f blocks, dy %.1f, airborne %s, target %s, player on the pillar %s, hp %.0f", kk * 2, v.distanceTo(p), v.getY() - p.getY(), !v.onGround(),
                            v.getTarget() == null ? "-" : "player", p.getY() > y + 11, p.getHealth()));
                    p.setHealth(p.getMaxHealth());
                    if (p.getY() < y + 11) {
                        p.teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y + 12, z + 0.5, f, 0.0F);
                    }
                });
                return 5;
            });
            if (k % 3 == 1) {
                STEPS.add(mc2 -> shot(mc2, "scarlet_q234b_varkhun_" + kk));
            }
            STEPS.add(mc2 -> 30);
        }
        STEPS.add(mc2 -> {
            fr.behemoon.varkhun.Varkhun.TRACE = null;
            log("q234b done");
            return 1;
        });
    }

    /** v2.33.0 - Alexandre's 19/12 batch (plan scarlet, only=q233): Séléniens, inn, music, phonograph, guards, wings, dragons, the Val's relief. */
    private static final Object[] q233 = new Object[8];

    private static String q233Pieces(ServerLevel moon, int x, int y, int z) {
        StringBuilder b = new StringBuilder();
        for (BlockPos p : BlockPos.betweenClosed(x - 8, y, z - 9, x + 8, y, z + 12)) {
            if (moon.getBlockEntity(p) instanceof dev.behemothmoon.val.ValInnBlocks.Piece q) {
                b.append(" ").append(q.kind().id).append("[").append(q.clip).append("/").append(q.rest).append(" stock ").append(q.stock).append("]");
            }
        }
        return b.toString();
    }

    private static void scarlet233(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        // the blows the player takes (before armour and Resistance), by kind
        final java.util.Map<String, float[]> blows = new java.util.TreeMap<>();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingAttackEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer && e.getSource().getEntity() != null) {
                float[] f = blows.computeIfAbsent(e.getSource().getEntity().getType().toShortString() + "/" + e.getSource().getMsgId(), k -> new float[2]);
                f[0]++;
                f[1] = Math.max(f[1], e.getAmount());
            }
        });
        final net.minecraft.world.entity.npc.Villager[] keeper = new net.minecraft.world.entity.npc.Villager[1];
        final java.util.List<net.minecraft.world.entity.npc.Villager> band = new java.util.ArrayList<>();
        final java.util.List<net.minecraft.world.entity.npc.Villager> couple = new java.util.ArrayList<>();
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 20.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..200]", x, y, z));
                for (int dy = 0; dy <= 12; dy += 3) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 24, y + dy, z - 14, x + 24, y + dy + 2, z + 28));
                }
                command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x - 24, y - 3, z - 14, x + 24, y - 1, z + 28));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.teleportTo(moon, x + 0.5, y, z + 20.5, 180.0F, 15.0F);
                // the inn in a row, fronts to the south; three stools facing north
                String[] inn = {"comptoir_auberge", "billot_auberge", "fourneau_auberge", "tireuse_auberge", "table_auberge"};
                for (int i = 0; i < inn.length; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=south]", x - 6 + 3 * i, y, z - 8, inn[i]));
                }
                for (int i = 0; i < 3; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:tabouret_val[facing=north]", x - 4 + 4 * i, y, z + 8));
                }
                command(server, String.format("setblock %d %d %d behemothmoon:phonographe_ilun[facing=south]", x + 12, y, z - 8));
                command(server, String.format("summon minecraft:villager %d %d %d {VillagerData:{type:\"behemothmoon:selenien_ivoire\",profession:\"minecraft:none\",level:1},PersistenceRequired:1b}", x - 6, y, z - 5));
                keeper[0] = moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(x - 10, y - 2, z - 9, x - 2, y + 3, z - 1)).stream().findFirst().orElse(null);
                log("q233 egg villager: " + (keeper[0] == null ? "none" : q232Who(keeper[0]) + " named " + (keeper[0].hasCustomName() ? keeper[0].getCustomName().getString() : "-")));
            });
            return 80;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                String[] looks = {"selenien_turquoise", "selenien_jade_echarpe", "selenien_ivoire_apparat"};
                for (int i = 0; i < 3; i++) {
                    command(server, String.format("summon minecraft:villager %d %d %d {VillagerData:{type:\"behemothmoon:%s\",profession:\"minecraft:none\",level:1},PersistenceRequired:1b}",
                            x - 4 + 4 * i, y, z + 6, looks[i]));
                }
                band.addAll(moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(x - 7, y - 1, z + 4, x + 7, y + 3, z + 9)));
                log("q233 keeper " + (keeper[0] == null ? "none" : q232Who(keeper[0]) + " named " + (keeper[0].hasCustomName() ? keeper[0].getCustomName().getString() : "-")));
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                log("q233 musicians " + band.stream().map(v -> q232Who(v) + " named " + (v.hasCustomName() ? v.getCustomName().getString() : "-")).toList());
                // the couple: a bed, Béhémoon food, nothing else around
                command(server, String.format("setblock %d %d %d minecraft:red_bed[facing=north,part=foot]", x + 18, y, z + 3));
                command(server, String.format("setblock %d %d %d minecraft:red_bed[facing=north,part=head]", x + 18, y, z + 2));
                for (int i = 0; i < 2; i++) {
                    var v = q232Egg(moon, p, new BlockPos(x + 16 + 4 * i, y - 1, z + 4));
                    if (v != null) {
                        v.getInventory().addItem(bm("pain_ilun", 3));
                        couple.add(v);
                    }
                }
                command(server, String.format("fill %d %d %d %d %d %d minecraft:glass", x + 14, y, z - 1, x + 22, y + 2, z - 1));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:glass", x + 14, y, z + 7, x + 22, y + 2, z + 7));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:glass", x + 14, y, z - 1, x + 14, y + 2, z + 7));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:glass", x + 22, y, z - 1, x + 22, y + 2, z + 7));
                log("q233 couple " + couple.stream().map(v -> q232Who(v)).toList() + ", food points " + net.minecraft.world.entity.npc.Villager.FOOD_POINTS.get(bm("pain_ilun", 1).getItem()));
                // an explorer of the Crescent beside a Sélénien, for their heights
                var ex = dev.behemothmoon.registry.ModEntities.CRESCENT_EXPLORER.get().create(moon);
                if (ex != null) {
                    ex.moveTo(x - 9.5, y, z + 16.5, 180, 0);
                    ex.setNoAi(true);
                    moon.addFreshEntity(ex);
                }
                command(server, String.format("summon minecraft:villager %d %d %d {VillagerData:{type:\"behemothmoon:selenien_jade\",profession:\"minecraft:none\",level:1},NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}", x - 11, y, z + 16));
                log("q233 explorer bbox " + (ex == null ? "-" : ex.getBbHeight()));
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 10.0, y + 0.6, z + 20.5, 180.0F, 5.0F));
            yaw = 180.0F;
            pitch = 5.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q233_taille"));
        // a minute of work: the inn and the concert
        for (int k = 0; k < 4; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    if (kk % 2 == 0) {
                        sp(server).teleportTo(moon, x + 0.5, y + 1.0, z - 2.5, 180.0F, 15.0F);
                    } else {
                        sp(server).teleportTo(moon, x - 3.5, y + 1.0, z + 2.5, 0.0F, 8.0F);
                    }
                    log("q233 inn at " + (kk * 20) + " s:" + q233Pieces(moon, x, y, z) + "; keeper " + (keeper[0] == null ? "-" : q232Who(keeper[0]) + " at " + keeper[0].blockPosition().toShortString()));
                    log("q233 couple at " + (kk * 20) + " s: children " + moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,
                            new net.minecraft.world.phys.AABB(x + 14, y - 1, z - 1, x + 22, y + 3, z + 7), net.minecraft.world.entity.npc.Villager::isBaby).size()
                            + ", bread left " + couple.stream().map(v -> v.getInventory().countItem(bm("pain_ilun", 1).getItem())).toList());
                });
                yaw = kk % 2 == 0 ? 180.0F : 0.0F;
                pitch = kk % 2 == 0 ? 15.0F : 8.0F;
                return 200;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q233_village_" + kk));
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                log("q233 inn at the end:" + q233Pieces(moon, x, y, z));
                log("q233 musicians at the end " + band.stream().map(v -> q232Who(v) + " at " + v.blockPosition().toShortString()).toList()
                        + ", player regen " + sp(server).hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION));
                // the innkeeper's trades, the player with barley in hand before him (or a musician, with string)
                ServerPlayer p = sp(server);
                if (keeper[0] == null) {
                    keeper[0] = moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(24),
                            v -> dev.behemothmoon.val.ValCitizens.job(v) == dev.behemothmoon.val.ValBrain.Job.AUBERGISTE).stream().findFirst().orElse(null);
                }
                boolean inn = keeper[0] != null;
                if (keeper[0] == null && !band.isEmpty()) {
                    keeper[0] = band.get(0);
                }
                log("q233 trader for the offer test: " + (keeper[0] == null ? "-" : q232Who(keeper[0])));
                if (keeper[0] != null) {
                    p.teleportTo(moon, keeper[0].getX(), y, keeper[0].getZ() + 2.5, 180.0F, 10.0F);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, inn ? bm("orge_ilun", 32) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STRING, 32));
                    log("q233 keeper offers " + keeper[0].getOffers().stream().map(o -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(o.getResult().getItem()).getPath()).toList());
                }
            });
            yaw = 180.0F;
            pitch = 10.0F;
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q233 keeper holds " + (keeper[0] == null ? "-" : keeper[0].getMainHandItem())));
            return shot(mc2, "scarlet_q233_offre");
        });
        STEPS.add(mc2 -> {
            keepScreen = true;
            mc2.options.hideGui = false;
            if (keeper[0] != null && mc2.level != null && mc2.gameMode != null && mc2.player != null) {
                var cv = mc2.level.getEntity(keeper[0].getId());
                if (cv != null) {
                    mc2.gameMode.interact(mc2.player, cv, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q233_comptoir"));
        STEPS.add(mc2 -> {
            mc2.execute(() -> {
                if (mc2.player != null) {
                    mc2.player.closeContainer();
                }
            });
            // the phonograph's screen, opened by a right click
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 12.5, y, z - 5.5, 180.0F, 30.0F));
            return 20;
        });
        STEPS.add(mc2 -> {
            if (mc2.player != null && mc2.gameMode != null) {
                BlockPos ph = new BlockPos(x + 12, y, z - 8);
                mc2.gameMode.useItemOn(mc2.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(ph), net.minecraft.core.Direction.SOUTH, ph, false));
            }
            return 30;
        });
        STEPS.add(mc2 -> {
            log("q233 phonograph screen: " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()));
            return shot(mc2, "scarlet_q233_phonographe");
        });
        STEPS.add(mc2 -> {
            mc2.setScreen(null);
            keepScreen = false;
            mc2.options.hideGui = true;
            return 5;
        });
        // JEI: the Sélénien's egg (U), a guard's egg, the stool
        for (String id : new String[]{"selenien_spawn_egg", "gardien_gantelets_spawn_egg", "tabouret_val"}) {
            STEPS.add(mc2 -> {
                try {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
                    keepScreen = true;
                    mc2.options.hideGui = false;
                    Class.forName("dev.behemothmoon.compat.BehemoonJei").getMethod("showUses", net.minecraft.world.item.ItemStack.class)
                            .invoke(null, new net.minecraft.world.item.ItemStack(item));
                    log("q233 jei: uses of " + id + " -> " + (mc2.screen == null ? "no screen" : mc2.screen.getClass().getSimpleName()));
                } catch (Throwable t) {
                    log("q233 jei: show " + id + " failed: " + t);
                }
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q233_jei_" + id));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                keepScreen = false;
                mc2.options.hideGui = true;
                return 5;
            });
        }
        // the Vesh wings: folded, spread, beating
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                String[] names = {"", "deploy", "beat"};
                for (int i = 0; i < 3; i++) {
                    var st = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(moon);
                    st.moveTo(x - 16.5 + 4 * i, y, z + 16.5, 0, 0);
                    st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(dev.behemothmoon.gear.VeshGear.ELYTRA.get()));
                    if (!names[i].isEmpty()) {
                        st.setCustomName(net.minecraft.network.chat.Component.literal(names[i]));
                    }
                    moon.addFreshEntity(st);
                }
                sp(server).teleportTo(moon, x - 12.5, y + 1.2, z + 12.0, 0.0F, 8.0F);
            });
            yaw = 0.0F;
            pitch = 8.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q233_ailes_dos"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 6.0, y + 1.5, z + 17.0, 90.0F, 10.0F));
            yaw = 90.0F;
            pitch = 10.0F;
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q233_ailes_cote"));
        // the royal guards against the Legion and zombies
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=minecraft:villager,x=%d,y=%d,z=%d,distance=..60]", x, y, z));
                var g1 = put(moon, "gardien_espadon", x + 0.5, y, z + 2.5, 0);
                var g2 = put(moon, "gardien_gantelets", x + 3.5, y, z + 2.5, 0);
                q233[0] = g1;
                q233[1] = g2;
                put(moon, "legionnaire_de_ligne", x + 1.5, y, z + 12.5, 180);
                for (int i = 0; i < 3; i++) {
                    command(server, String.format("summon minecraft:zombie %d %d %d {PersistenceRequired:1b}", x + 5 + i, y, z + 10));
                }
                sp(server).teleportTo(moon, x + 10.5, y + 2, z + 6.5, 90.0F, 15.0F);
            });
            yaw = 90.0F;
            pitch = 15.0F;
            return 50;
        });
        for (int k = 0; k < 3; k++) {
            final int kk = k;
            STEPS.add(mc2 -> shot(mc2, "scarlet_q233_gardiens_" + kk));
            STEPS.add(mc2 -> 30);
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    StringBuilder b = new StringBuilder();
                    for (Object o : new Object[]{q233[0], q233[1]}) {
                        if (o instanceof dev.behemothmoon.creature.BehemoonCreature g) {
                            b.append(" ").append(g.baseSpecies().id).append(" clip ").append(g.clip()).append(" target ")
                                    .append(g.getTarget() == null ? "-" : g.getTarget().getType().toShortString()).append(String.format(" hp %.0f", g.getHealth()));
                        }
                    }
                    moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30),
                            c -> c.baseSpecies().behavior.has("legion")).forEach(c -> b.append(String.format(" legionnaire hp %.0f/%.0f", c.getHealth(), c.getMaxHealth())));
                    log("q233 guards at " + kk + ":" + b + "; zombies left " + moon.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class,
                            new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30)).size()
                            + ", legion left " + moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z)).inflate(30),
                            c -> c.baseSpecies().behavior.has("legion")).size());
                });
                return 25;
            });
        }
        // Varkhûn against a player shut in a stone bunker behind a row of trees
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:stone hollow", x - 3, y - 1, z - 3, x + 3, y + 3, z + 3));
                for (int i = -6; i <= 6; i += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d minecraft:oak_log", x + i, y, z + 8, x + i, y + 6, z + 8));
                    command(server, String.format("fill %d %d %d %d %d %d minecraft:oak_leaves[persistent=true]", x + i - 1, y + 5, z + 7, x + i + 1, y + 7, z + 9));
                }
                ServerPlayer p = sp(server);
                p.teleportTo(moon, x + 0.5, y, z + 0.5, 0.0F, 0.0F);
                p.setInvulnerable(false);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 120, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 120, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 120, 0));
                var v = fr.behemoon.varkhun.VarkhunModule.DRAGON.get().create(moon);
                v.moveTo(x + 0.5, y, z + 26.5, 180, 0);
                v.setPersistenceRequired();
                moon.addFreshEntity(v);
                v.setTarget(p);
                q233[2] = v;
                int stone = 0;
                for (BlockPos b : BlockPos.betweenClosed(x - 3, y - 1, z - 3, x + 3, y + 3, z + 3)) {
                    stone += moon.getBlockState(b).is(net.minecraft.world.level.block.Blocks.STONE) ? 1 : 0;
                }
                q233[3] = stone;
                log("q233 bunker " + stone + " stone blocks; Varkhun at 26 blocks, target set");
            });
            return 1;
        });
        for (int k = 0; k < 6; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var v = (fr.behemoon.varkhun.Varkhun) q233[2];
                    int stone = 0, logs = 0;
                    for (BlockPos b : BlockPos.betweenClosed(x - 3, y - 1, z - 3, x + 3, y + 3, z + 3)) {
                        stone += moon.getBlockState(b).is(net.minecraft.world.level.block.Blocks.STONE) ? 1 : 0;
                    }
                    for (BlockPos b : BlockPos.betweenClosed(x - 7, y, z + 7, x + 7, y + 7, z + 9)) {
                        logs += moon.getBlockState(b).is(net.minecraft.world.level.block.Blocks.OAK_LOG) ? 1 : 0;
                    }
                    ServerPlayer p = sp(server);
                    log(String.format("q233 varkhun %d s: at %.1f blocks (dy %.1f), airborne %s, target %s; bunker stone %d/%s, logs %d/49, player hp %.0f",
                            kk * 4, v.distanceTo(p), v.getY() - p.getY(), !v.onGround(), v.getTarget() == null ? "-" : "player", stone, q233[3], logs, p.getHealth()));
                    log("q233 blows taken so far (count, max): " + blows.entrySet().stream().map(en -> en.getKey() + " " + (int) en.getValue()[0] + "x max " + Math.round(en.getValue()[1])).toList());
                    p.setHealth(p.getMaxHealth());
                });
                return 80;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 22.5, y + 10, z + 4.5, 90.0F, 25.0F));
            yaw = 90.0F;
            pitch = 25.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q233_varkhun"));
        // the drake: target a player 30 blocks off, out in the open
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                ServerPlayer p = sp(server);
                p.teleportTo(moon, x + 0.5, y, z - 10.5, 0.0F, 0.0F);
                p.setInvulnerable(false);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 60, 4));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 60, 0));
                var d = (fr.behemoon.syrkha.Syrkha) net.minecraft.world.entity.EntityType.byString("behemothmoon:drake_de_vesh").get().create(moon);
                d.moveTo(x + 0.5, y, z + 20.5, 180, 0);
                d.setPersistenceRequired();
                moon.addFreshEntity(d);
                d.setTarget(p);
                q233[4] = d;
            });
            return 1;
        });
        for (int k = 0; k < 8; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    var d = (fr.behemoon.syrkha.Syrkha) q233[4];
                    ServerPlayer p = sp(server);
                    log(String.format("q233 drake %d s: at %.1f blocks, dy %.1f, airborne %s, target %s, player hp %.0f", kk * 2, d.distanceTo(p), d.getY() - p.getY(),
                            !d.onGround(), d.getTarget() == null ? "-" : "player", p.getHealth()));
                    log("q233 blows taken so far (count, max): " + blows.entrySet().stream().map(en -> en.getKey() + " " + (int) en.getValue()[0] + "x max " + Math.round(en.getValue()[1])).toList());
                    p.setHealth(p.getMaxHealth());
                });
                return 40;
            });
            if (k == 4) {
                STEPS.add(mc2 -> shot(mc2, "scarlet_q233_drake"));
            }
        }
        // the Val's relief: heights of the ground around the nearest Vale
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", x, y, z));
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, BehemothMoon.id("selenian_vale"));
                var found = moon.findClosestBiome3d(h -> h.is(key), new BlockPos(x + 600, 80, z + 600), 3000, 32, 64);
                if (found == null) {
                    log("q233 relief: no Vale found");
                    return;
                }
                BlockPos c = found.getFirst();
                // the ground under the trees (the Vale's giant jades are 40-60 blocks tall)
                java.util.function.BiFunction<Integer, Integer, Integer> ground = (gx, gz) -> {
                    moon.getChunk(gx >> 4, gz >> 4);
                    int h = moon.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, gx, gz);
                    BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(gx, h - 1, gz);
                    while (q.getY() > 0) {
                        var st = moon.getBlockState(q);
                        if (!st.is(net.minecraft.tags.BlockTags.LOGS) && !st.is(net.minecraft.tags.BlockTags.LEAVES) && st.isSolid()) {
                            break;
                        }
                        q.move(0, -1, 0);
                    }
                    return q.getY() + 1;
                };
                int lo = 999, hi = -999, n = 0;
                double sum = 0;
                int[] hist = new int[8];
                BlockPos land = c;
                for (int dx = -128; dx <= 128; dx += 16) {
                    for (int dz = -128; dz <= 128; dz += 16) {
                        int h = ground.apply(c.getX() + dx, c.getZ() + dz);
                        if (moon.getBiome(new BlockPos(c.getX() + dx, h, c.getZ() + dz)).is(key)) {
                            lo = Math.min(lo, h);
                            hi = Math.max(hi, h);
                            sum += h;
                            n++;
                            hist[Math.max(0, Math.min(7, (h - 40) / 10))]++;
                            if (h >= 64 && h < 90) {
                                land = new BlockPos(c.getX() + dx, h, c.getZ() + dz);
                            }
                        }
                    }
                }
                log(String.format("q233 relief of the Vale (ground under the trees) around %s: %d samples, %d to %d (mean %.0f)", c.toShortString(), n, lo, hi, n == 0 ? 0 : sum / n));
                log("q233 relief histogram (<50, 50-59, 60-69, 70-79, 80-89, 90-99, 100-109, 110+): " + java.util.Arrays.toString(hist));
                var router = moon.getChunkSource().randomState().router();
                StringBuilder tw = new StringBuilder();
                for (int dx = -128; dx <= 128; dx += 64) {
                    var ctx = new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(c.getX() + dx, 64, c.getZ());
                    tw.append(String.format(" [%+d: T %.2f ground %d]", dx, router.temperature().compute(ctx), ground.apply(c.getX() + dx, c.getZ())));
                }
                log("q233 relief noise:" + tw);
                c = land;
                q233[5] = c;
                sp(server).teleportTo(moon, c.getX() + 0.5, c.getY() + 45, c.getZ() + 0.5, 0.0F, 25.0F);
            });
            yaw = 0.0F;
            pitch = 20.0F;
            return 200;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q233_val"));
    }

    /** v2.32.0 - Alexandre's 16/12 batch (plan scarlet, only=q232): dragons, scavengers, tempering, anvils, glaive, wings, the Val's people. */
    private static boolean q232Chat;

    private static net.minecraft.world.entity.npc.Villager q232Egg(ServerLevel moon, ServerPlayer p, BlockPos floor) {
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.val.ValCitizens.EGG.get()));
        dev.behemothmoon.val.ValCitizens.EGG.get().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), net.minecraft.core.Direction.UP, floor, false)));
        var v = moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(floor.above()).inflate(1.5));
        return v.stream().max(java.util.Comparator.comparingInt(net.minecraft.world.entity.Entity::getId)).orElse(null);
    }

    private static java.util.List<net.minecraft.world.entity.npc.Villager> q232People(ServerLevel moon, int x, int y, int z) {
        return moon.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(x - 20, y - 2, z - 14, x + 20, y + 4, z + 20),
                v -> dev.behemothmoon.val.ValCitizens.look(v) != null);
    }

    private static String q232Who(net.minecraft.world.entity.npc.Villager v) {
        var j = dev.behemothmoon.val.ValCitizens.job(v);
        return v.getVillagerData().getType() + "/" + (j == null ? v.getVillagerData().getProfession() : j.id())
                + v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).map(g -> "@" + g.pos().toShortString()).orElse("");
    }

    private static final BlockPos[] q232Spawn = new BlockPos[1];
    private static final fr.behemoon.syrkha.Syrkha[] q232Drake = new fr.behemoon.syrkha.Syrkha[1];

    private static void scarlet232(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        String[] posts = {"grainier_ilun", "abreuvoir", "metier_jade", "jardiniere_cimes", "borne_gue", "vivier_racines", "carillon_echo", "enclume_selenite",
                "borne_tanieres", "vasque_frondes", "pupitre_departs", "cadran_ilun"};
        BlockPos bed = new BlockPos(x - 4, y, z + 14), fall = new BlockPos(x + 14, y + 6, z + 14), sismo = new BlockPos(x + 10, y, z + 14);
        final net.minecraft.world.entity.npc.Villager[] sleeper = new net.minecraft.world.entity.npc.Villager[1];
        final Object[] golems = new Object[3];
        if (!q232Chat) {
            q232Chat = true;
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientChatReceivedEvent.System e) -> {
                if (e.isOverlay()) {
                    log("q232 action bar: " + e.getMessage().getString());
                }
            });
        }
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 8.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..200]", x, y, z));
                for (int[] pad : new int[][]{{x - 22, z - 10, x + 22, z + 18}, {x - 6, z + 22, x + 36, z + 58}}) {
                    for (int dy = 0; dy <= 12; dy += 3) {
                        command(server, String.format("fill %d %d %d %d %d %d air", pad[0], y + dy, pad[1], pad[2], y + dy + 2, pad[3]));
                    }
                    command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", pad[0], y - 3, pad[1], pad[2], y - 1, pad[3]));
                }
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.teleportTo(moon, x + 0.5, y, z + 8.5, 180.0F, 15.0F);
                // the twelve posts in a row, their fronts to the south; twelve Séléniens from the egg
                for (int i = 0; i < 12; i++) {
                    String f = posts[i].equals("enclume_selenite") ? "west" : "south";
                    command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=%s]", x - 11 + 2 * i, y, z - 6, posts[i], f));
                }
                StringBuilder born = new StringBuilder();
                for (int i = 0; i < 12; i++) {
                    var v = q232Egg(moon, p, new BlockPos(x - 11 + 2 * i, y - 1, z + 1));
                    born.append(" ").append(v == null ? "none" : q232Who(v));
                }
                log("q232 Séléniens from the egg:" + born);
                // in the Overworld, by the spawn: a plains villager between a free Val post and a composter; a Sélénien with only a composter
                ServerLevel ow = server.overworld();
                BlockPos sp0 = ow.getSharedSpawnPos();
                int oy = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp0.getX(), sp0.getZ()) + 6;
                q232Spawn[0] = new BlockPos(sp0.getX(), oy, sp0.getZ());
                for (BlockPos b2 : BlockPos.betweenClosed(sp0.getX() - 8, oy - 1, sp0.getZ() - 8, sp0.getX() + 8, oy - 1, sp0.getZ() + 8)) {
                    ow.setBlock(b2, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                }
                ow.setBlock(new BlockPos(sp0.getX() - 2, oy, sp0.getZ() - 5), dev.behemothmoon.val.ValPostBlocks.NEW.get(dev.behemothmoon.val.ValBrain.Job.CULTIVATEUR).get().defaultBlockState(), 3);
                ow.setBlock(new BlockPos(sp0.getX() + 4, oy, sp0.getZ() - 5), net.minecraft.world.level.block.Blocks.COMPOSTER.defaultBlockState(), 3);
                ow.setBlock(new BlockPos(sp0.getX() - 6, oy, sp0.getZ() + 6), net.minecraft.world.level.block.Blocks.COMPOSTER.defaultBlockState(), 3);
                var plains = net.minecraft.world.entity.EntityType.VILLAGER.spawn(ow, new BlockPos(sp0.getX() - 2, oy, sp0.getZ() - 2), net.minecraft.world.entity.MobSpawnType.COMMAND);
                var selOw = net.minecraft.world.entity.EntityType.VILLAGER.spawn(ow, new BlockPos(sp0.getX() - 6, oy, sp0.getZ() + 3), net.minecraft.world.entity.MobSpawnType.COMMAND);
                if (plains != null && selOw != null) {
                    plains.setVillagerData(new net.minecraft.world.entity.npc.VillagerData(net.minecraft.world.entity.npc.VillagerType.PLAINS, net.minecraft.world.entity.npc.VillagerProfession.NONE, 1));
                    selOw.setVillagerData(new net.minecraft.world.entity.npc.VillagerData(dev.behemothmoon.val.ValCitizens.LOOKS.get(new dev.behemothmoon.val.ValLife.Look(2, 1)).get(),
                            net.minecraft.world.entity.npc.VillagerProfession.NONE, 1));
                    plains.setPersistenceRequired();
                    selOw.setPersistenceRequired();
                }
                // a bed, a child, the food of the Val
                command(server, String.format("setblock %d %d %d minecraft:red_bed[facing=north,part=foot]", bed.getX(), y, bed.getZ() + 1));
                command(server, String.format("setblock %d %d %d minecraft:red_bed[facing=north,part=head]", bed.getX(), y, bed.getZ()));
                sleeper[0] = q232Egg(moon, p, new BlockPos(x - 6, y - 1, z + 14));
                command(server, String.format("summon minecraft:villager %d %d %d {Age:-24000,VillagerData:{type:\"behemothmoon:selenien_ivoire_apparat\",profession:\"minecraft:none\",level:1},PersistenceRequired:1b}", x - 2, y, z + 14));
                var pain = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", "pain_ilun"));
                log("q232 bread of Ilun is villager food: " + net.minecraft.world.entity.npc.Villager.FOOD_POINTS.get(pain) + " points; wanted "
                        + new net.minecraft.world.entity.npc.Villager(net.minecraft.world.entity.EntityType.VILLAGER, moon).wantsToPickUp(new net.minecraft.world.item.ItemStack(pain)));
                // the children take a parent's skin
                var pa = q232Egg(moon, p, new BlockPos(x - 14, y - 1, z + 14));
                var pb = q232Egg(moon, p, new BlockPos(x - 16, y - 1, z + 14));
                if (pa != null && pb != null) {
                    StringBuilder kids = new StringBuilder();
                    for (int k = 0; k < 4; k++) {
                        var child = net.minecraft.world.entity.EntityType.VILLAGER.create(moon);
                        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.BabyEntitySpawnEvent(pa, pb, child));
                        kids.append(" ").append(child.getVillagerData().getType());
                    }
                    log("q232 parents " + pa.getVillagerData().getType() + " + " + pb.getVillagerData().getType() + " -> children" + kids);
                    pa.discard();
                    pb.discard();
                }
                // dragon fire under Fire Resistance, the craters
                p.setInvulnerable(false);
                p.setHealth(p.getMaxHealth());
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 600));
                float h0 = p.getHealth();
                p.hurt(moon.damageSources().inFire(), 6.0F);
                float h1 = p.getHealth();
                p.invulnerableTime = 0;
                p.hurt(dev.behemothmoon.creature.DragonFire.source(moon, null, null), 6.0F);
                float h2 = p.getHealth();
                log("q232 Fire Resistance: in_fire 6 -> health " + h0 + " -> " + h1 + "; dragon fire 6 -> " + h2);
                p.setHealth(p.getMaxHealth());
                p.removeEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE);
                p.setInvulnerable(true);
                command(server, String.format("fill %d %d %d %d %d %d minecraft:stone", x + 4, y - 3, z + 34, x + 20, y - 1, z + 54));
                dev.behemothmoon.creature.DragonFire.crater(moon, new Vec3(x + 8.5, y - 0.5, z + 38.5), 2.4, null);
                dev.behemothmoon.creature.DragonFire.crater(moon, new Vec3(x + 14.5, y - 0.5, z + 48.5), 4.6, null);
                int c1 = 0, c2 = 0;
                for (BlockPos b : BlockPos.betweenClosed(x + 4, y - 3, z + 34, x + 20, y - 1, z + 54)) {
                    if (!moon.getBlockState(b).is(net.minecraft.world.level.block.Blocks.STONE)) {
                        if (b.getZ() < z + 44) {
                            c1++;
                        } else {
                            c2++;
                        }
                    }
                }
                log("q232 craters: cinder (2.4) " + c1 + " blocks gone, Black Sun (4.6) " + c2 + " blocks gone");
                // a drake beside a detritivore, nobody else in sight
                var drake = (fr.behemoon.syrkha.Syrkha) net.minecraft.world.entity.EntityType.byString("behemothmoon:drake_de_vesh").get().create(moon);
                drake.moveTo(x + 30.5, y, z + 50.5, 0, 0);
                q232Drake[0] = drake;
                drake.setPersistenceRequired();
                moon.addFreshEntity(drake);
                put(moon, "detritivore_volcanique", x + 33.5, y, z + 54.5, 0);
                command(server, String.format("setblock %d %d %d behemothmoon:squelette_humain", x + 16, y, z + 30));
                put(moon, "charognard_ecarlate", x + 18.5, y, z + 26.5, 0);
                // the Béhémoon-only chest loot: an Overworld chest roll and a Béhémoon one
                for (ServerLevel lv : new ServerLevel[]{server.overworld(), moon}) {
                    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(lv).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
                    var ctx = new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(null);
                    var list = new it.unimi.dsi.fastutil.objects.ObjectArrayList<net.minecraft.world.item.ItemStack>();
                    for (String id : new String[]{"selenite_gem", "vesh_helmet", "behemoth_ingot", "lunar_almanac", "faucille_ilun"}) {
                        list.add(bm(id, 1));
                    }
                    list.add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK));
                    var mod = new dev.behemothmoon.world.BehemoonOnlyLoot(new net.minecraft.world.level.storage.loot.predicates.LootItemCondition[0]);
                    var out = (java.util.List<?>) call(mod, "doApply", list, ctx);
                    log("q232 chest roll in " + lv.dimension().location() + " keeps " + (out == null ? "?" : out.stream().map(s -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(((net.minecraft.world.item.ItemStack) s).getItem()).getPath()).toList()));
                }
                // tempering prices
                var r = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.TEMPER, bm("heliorite_sword", 1), bm("plaque_trempe_4", 1), "");
                var r2 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.SANGUINITE, dev.behemothmoon.camp.AnvilWork.Mode.TEMPER, bm("sanguinite_sword", 1), bm("plaque_trempe_1", 1), "");
                var r3 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.TEMPER,
                        dev.behemothmoon.camp.Tempering.temper(bm("heliorite_sword", 1), 3), bm("plaque_trempe_4", 1), "");
                log("q232 temper prices: heliorite fresh -> IV " + r.cost() + ", sanguinite I " + r2.cost() + ", heliorite III -> IV " + r3.cost());
                // a regional anvil set in the air falls; a seismograph with a Lava Golem 20 blocks off
                moon.setBlock(fall, net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", "enclume_sanguinite")).defaultBlockState(), 3);
                command(server, String.format("setblock %d %d %d behemothmoon:sismographe[facing=north]", sismo.getX(), y, sismo.getZ()));
                put(moon, "lava_golem", sismo.getX() + 0.5, y, sismo.getZ() + 20.5, 0);
                // three iron golems before the glaive
                for (int k = 0; k < 3; k++) {
                    var g = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(moon);
                    g.moveTo(x - 20.5 + (k == 0 ? 0 : k == 1 ? -1.6 : 1.6), y, z + 11.0 + (k == 0 ? 0 : 0.8), 180, 0);
                    g.setNoAi(true);
                    moon.addFreshEntity(g);
                    golems[k] = g;
                }
                // advancements: a selenite gem, a Vesh helmet, a post placed by hand
                p.getInventory().add(bm("selenite_gem", 1));
                p.getInventory().add(bm("vesh_helmet", 1));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bm("carillon_echo", 1));
                BlockPos at = new BlockPos(x + 16, y - 1, z - 4);
                p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), net.minecraft.core.Direction.UP, at, false)));
                StringBuilder adv = new StringBuilder();
                for (String id : new String[]{"minerai_selenite", "vesh_piece", "val_poste"}) {
                    var ad = server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation("behemothmoon", id));
                    adv.append(" ").append(id).append("=").append(ad == null ? "missing" : p.getAdvancements().getOrStartProgress(ad).isDone());
                }
                log("q232 advancements:" + adv + "; carillon placed " + moon.getBlockState(at.above()));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bm("vesh_glaive", 1));
                p.teleportTo(moon, x - 20.5, y, z + 8.5, 0.0F, 10.0F);
                p.resetAttackStrengthTicker();
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                var g0 = (net.minecraft.world.entity.LivingEntity) golems[0];
                p.attack(g0);
                StringBuilder hp = new StringBuilder();
                for (Object o : golems) {
                    hp.append(" ").append(((net.minecraft.world.entity.LivingEntity) o).getHealth());
                }
                log("q232 one glaive blow on three iron golems (100 HP): health" + hp);
                for (Object o : golems) {
                    ((net.minecraft.world.entity.Entity) o).discard();
                }
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                // the scavenger's find: bones and iron left on the ground
                for (int k = 0; k < 2; k++) {
                    var it = new net.minecraft.world.entity.item.ItemEntity(moon, x + 20.5 + k, y + 0.2, z + 26.5, k == 0 ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE, 3)
                            : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 2));
                    moon.addFreshEntity(it);
                }
                p.teleportTo(moon, x + 6.5, y + 2.2, z + 10.5, 135.0F, 18.0F);
                if (q232Drake[0] != null) {
                    log("q232 drake 3 s beside a detritivore and a scavenger, nobody else in sight: target " + q232Drake[0].getTarget());
                    q232Drake[0].discard();
                }
            });
            yaw = 135.0F;
            pitch = 18.0F;
            return 200;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q232_val_arrivee"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                log("q232 after 10 s:" + q232People(moon, x, y, z).stream().map(v -> " " + q232Who(v)).reduce("", String::concat));
            });
            return 400;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var people = q232People(moon, x, y, z);
                log("q232 after 30 s (" + people.size() + "):" + people.stream().map(v -> " " + q232Who(v)).reduce("", String::concat));
                StringBuilder free = new StringBuilder();
                for (int i = 0; i < 12; i++) {
                    free.append(" ").append(posts[i]).append("=").append(moon.getPoiManager().getFreeTickets(new BlockPos(x - 11 + 2 * i, y, z - 6)));
                }
                log("q232 free tickets:" + free);
                if (q232Spawn[0] != null) {
                    for (var v : server.overworld().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, new net.minecraft.world.phys.AABB(q232Spawn[0]).inflate(12))) {
                        log("q232 Overworld, by the spawn: " + q232Who(v) + (dev.behemothmoon.val.ValCitizens.look(v) == null ? " (plains villager, Val post and composter near)" : " (Sélénien, a composter only)"));
                    }
                }
                StringBuilder adv2 = new StringBuilder();
                for (String id : new String[]{"minerai_selenite", "vesh_piece", "val_poste"}) {
                    var ad = server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation("behemothmoon", id));
                    adv2.append(" ").append(id).append("=").append(ad == null ? "missing" : sp(server).getAdvancements().getOrStartProgress(ad).isDone());
                }
                log("q232 advancements later:" + adv2);
                for (var v : people) {
                    if (dev.behemothmoon.val.ValCitizens.job(v) == dev.behemothmoon.val.ValBrain.Job.ASTRONOME) {
                        log("q232 astronome's schedule is the night one: " + (v.getBrain().getSchedule() == dev.behemothmoon.val.ValCitizens.NIGHT.get()));
                    }
                }
                for (var s : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x - 10, y - 4, z + 14, x + 60, y + 40, z + 70),
                        c -> c.species() != null && "charognard_ecarlate".equals(c.species().id))) {
                    log("q232 scavenger hoard: " + s.getPersistentData().get("behemothmoon_hoard") + ", items left on the ground "
                            + moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(x + 18, y - 2, z + 24, x + 24, y + 3, z + 29)).size());
                    s.kill();
                }
                log("q232 the anvil set in the air: " + moon.getBlockState(fall).getBlock() + " up there, on the ground " + moon.getBlockState(new BlockPos(fall.getX(), y, fall.getZ())));
                ServerPlayer p = sp(server);
                BlockPos[] clicks = {sismo, new BlockPos(x + 5, y, z - 6), new BlockPos(x - 11, y, z - 6), new BlockPos(x + 70, y, z - 2)};
                for (BlockPos c : clicks) {
                    net.minecraft.world.level.block.state.BlockState st = moon.getBlockState(c);
                    st.use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(c), net.minecraft.core.Direction.SOUTH, c, false));
                }
                // close-ups: the smith, the fisher and the grower work now
                for (var v : people) {
                    var j = dev.behemothmoon.val.ValCitizens.job(v);
                    if (j == dev.behemothmoon.val.ValBrain.Job.FORGERON || j == dev.behemothmoon.val.ValBrain.Job.PECHEUR || j == dev.behemothmoon.val.ValBrain.Job.CULTIVATEUR
                            || j == dev.behemothmoon.val.ValBrain.Job.ACCORDEUR) {
                        v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).ifPresent(gp -> v.moveTo(gp.pos().getX() + 0.5, y, gp.pos().getZ() + 1.6));
                        v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.LAST_WORKED_AT_POI, moon.getGameTime());
                    }
                }
                p.teleportTo(moon, x + 0.5, y + 1.2, z - 1.5, 180.0F, 22.0F);
            });
            yaw = 180.0F;
            pitch = 22.0F;
            return 18;
        });
        for (int k = 0; k < 3; k++) {
            int kk = k;
            STEPS.add(mc2 -> shot(mc2, "scarlet_q232_gestes_" + kk));
            STEPS.add(mc2 -> 7);
        }
        // the row at work, from the side
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 14.5, y + 2.5, z + 1.5, -120.0F, 15.0F));
            yaw = -120.0F;
            pitch = 15.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q232_postes"));
        // the smith's counter: the trade screen, then after a blow
        final net.minecraft.world.entity.npc.Villager[] smith = new net.minecraft.world.entity.npc.Villager[1];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                for (var v : q232People(moon, x, y, z)) {
                    if (dev.behemothmoon.val.ValCitizens.job(v) == dev.behemothmoon.val.ValBrain.Job.FORGERON) {
                        smith[0] = v;
                    }
                }
                if (smith[0] != null) {
                    var v = smith[0];
                    v.setVillagerData(v.getVillagerData().setLevel(5));
                    v.setVillagerXp(250);
                    p.teleportTo(moon, v.getX(), y, v.getZ() + 2.0, 180.0F, 10.0F);
                    for (String id : new String[]{"behemoth_ingot", "selenite_gem", "raw_lunar_silver"}) {
                        p.getInventory().add(bm(id, 32));
                    }
                    log("q232 smith's offers: " + v.getOffers().size() + " "
                            + v.getOffers().stream().map(o -> o.getCostA().getCount() + "x" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(o.getCostA().getItem()).getPath()
                            + (o.getCostB().isEmpty() ? "" : "+" + o.getCostB().getCount() + "x" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(o.getCostB().getItem()).getPath())
                            + "->" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(o.getResult().getItem()).getPath()).toList());
                } else {
                    log("q232 no smith");
                }
            });
            yaw = 180.0F;
            pitch = 10.0F;
            return 20;
        });
        STEPS.add(mc2 -> {
            // as a player does: a right click on him, from the client
            keepScreen = true;
            mc2.options.hideGui = false;
            if (smith[0] != null && mc2.level != null && mc2.gameMode != null && mc2.player != null) {
                var cv = mc2.level.getEntity(smith[0].getId());
                if (cv != null) {
                    mc2.gameMode.interact(mc2.player, cv, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }
            return 30;
        });
        STEPS.add(mc2 -> {
            log("q232 screen open: " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()));
            return shot(mc2, "scarlet_q232_comptoir");
        });
        STEPS.add(mc2 -> {
            mc2.execute(() -> {
                if (mc2.player != null) {
                    mc2.player.closeContainer();
                }
            });
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                if (smith[0] != null) {
                    smith[0].hurt(p.damageSources().playerAttack(p), 1.0F);
                    smith[0].setHealth(smith[0].getMaxHealth());
                }
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            if (smith[0] != null && mc2.level != null && mc2.gameMode != null && mc2.player != null) {
                var cv = mc2.level.getEntity(smith[0].getId());
                if (cv != null) {
                    mc2.gameMode.interact(mc2.player, cv, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                if (smith[0] != null) {
                    log("q232 after a blow, the smith asks: " + smith[0].getOffers().stream().map(o -> o.getCostA().getCount() + "/" + o.getBaseCostA().getCount()).toList());
                }
            });
            log("q232 screen after the blow: " + (mc2.screen == null ? "none" : mc2.screen.getClass().getSimpleName()));
            return 2;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q232_comptoir_mefiance"));
        STEPS.add(mc2 -> {
            mc2.execute(() -> {
                if (mc2.player != null) {
                    mc2.player.closeContainer();
                }
            });
            keepScreen = false;
            mc2.options.hideGui = true;
            return 10;
        });
        // the drake's head, asleep, from the side (the beak without its "witch's nose")
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("summon behemothmoon:drake_de_vesh %d %d %d {SyrkhaAsleep:1b,PersistenceRequired:1b,Rotation:[90f,0f]}", x + 30, y, z + 40));
                sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 24.5, y + 2.5, z + 46.5, 180.0F, 12.0F);
            });
            yaw = 180.0F;
            pitch = 12.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q232_drake_tete"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> command(server, String.format("kill @e[type=behemothmoon:drake_de_vesh,x=%d,y=%d,z=%d,distance=..30]", x + 30, y, z + 40)));
            return 5;
        });
        // the wings on armour stands, seen from behind
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                String[] names = {"", "deploy", "beat"};
                for (int i = 0; i < 3; i++) {
                    var as = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(moon);
                    as.moveTo(x + 4.5 + i * 2.2, y, z + 12.5, 180.0F, 0);
                    as.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, bm("vesh_elytra", 1));
                    if (!names[i].isEmpty()) {
                        as.setCustomName(net.minecraft.network.chat.Component.literal(names[i]));
                    }
                    moon.addFreshEntity(as);
                }
                sp(server).teleportTo(moon, x + 6.7, y + 1.6, z + 16.6, 180.0F, 8.0F);
            });
            yaw = 180.0F;
            pitch = 8.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q232_ailes"));
        // night: a Sélénien asleep, the child, the astronome at his telescope
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 18000));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 4.0, y + 2.6, z + 17.5, 180.0F, 38.0F);
            });
            yaw = 180.0F;
            pitch = 38.0F;
            return 500;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var v : q232People(moon, x, y, z)) {
                    if (v.isSleeping()) {
                        log("q232 asleep: " + q232Who(v) + " in " + v.getSleepingPos().map(BlockPos::toShortString).orElse("?"));
                    }
                }
                log("q232 bed " + moon.getBlockState(bed));
            });
            return shot(mc2, "scarlet_q232_lit");
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 11.5, y + 2.0, z - 1.0, 180.0F, 20.0F));
            yaw = 180.0F;
            pitch = 20.0F;
            return 200;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var v : q232People(moon, x, y, z)) {
                    if (dev.behemothmoon.val.ValCitizens.job(v) != null) {
                        log("q232 at night: " + q232Who(v) + " at " + v.blockPosition().toShortString() + (v.isSleeping() ? " asleep" : ""));
                    }
                }
            });
            return shot(mc2, "scarlet_q232_astronome_nuit");
        });
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
    }

    private static void scarlet231(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        BlockPos sel = new BlockPos(x - 6, y, z), arg = new BlockPos(x - 3, y, z), san = new BlockPos(x, y, z), hel = new BlockPos(x + 3, y, z);
        BlockPos phare = new BlockPos(x + 8, y, z), lava = new BlockPos(x - 12, y - 1, z + 8), water = new BlockPos(x + 12, y - 1, z + 8);
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 8.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                for (int dy = 0; dy <= 16; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 24, y + dy, z - 30, x + 24, y + dy + 1, z + 30));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 24, y - 3, z - 30, x + 24, y - 1, z + 30));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:lava", lava.getX() - 2, lava.getY(), lava.getZ() - 2, lava.getX() + 2, lava.getY(), lava.getZ() + 2));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:water", water.getX() - 2, water.getY(), water.getZ() - 2, water.getX() + 2, water.getY(), water.getZ() + 2));
                String[] anvils = {"enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"};
                BlockPos[] at = {sel, arg, san, hel};
                for (int i = 0; i < 4; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=west]", at[i].getX(), y, at[i].getZ(), anvils[i]));
                }
                command(server, String.format("setblock %d %d %d behemothmoon:phare[facing=south]", phare.getX(), y, phare.getZ()));
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.giveExperienceLevels(500);
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                p.teleportTo(moon, x + 0.5, y, z + 3.5, 180.0F, 20.0F);
                var E = net.minecraft.world.item.enchantment.Enchantments.SHARPNESS;
                // tempering: the Heliorite skips ranks, the Sanguinite keeps the order; each rank's bonus
                var sw = bm("heliorite_sword", 1);
                var r = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.TEMPER, sw, bm("plaque_trempe_4", 1), "");
                log("q231 heliorite plate IV on a fresh sword: ok " + r.ok() + ", rank " + r.rank() + ", raw " + r.raw() + " -> " + r.cost() + " levels");
                var r2 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.SANGUINITE, dev.behemothmoon.camp.AnvilWork.Mode.TEMPER, bm("sanguinite_sword", 1), bm("plaque_trempe_2", 1), "");
                log("q231 sanguinite plate II on a fresh sword: ok " + r2.ok() + (r2.error() == null ? "" : ", error '" + r2.error().getString() + "'"));
                var MH = net.minecraft.world.entity.EquipmentSlot.MAINHAND;
                var AD = net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE;
                StringBuilder dmg = new StringBuilder();
                for (int k = 0; k <= 4; k++) {
                    var t = k == 0 ? sw : dev.behemothmoon.camp.Tempering.temper(sw, k);
                    dmg.append(" ").append(k).append(":").append(String.format("%.2f", attr(t, MH, AD)));
                }
                log("q231 heliorite sword attack by rank" + dmg);
                var helm = bm("selenite_helmet", 1);
                var HS = net.minecraft.world.entity.EquipmentSlot.HEAD;
                log("q231 selenite helmet armour rank 0 " + attr(helm, HS, net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) + ", rank II "
                        + attr(dev.behemothmoon.camp.Tempering.temper(helm, 2), HS, net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) + ", rank IV "
                        + attr(dev.behemothmoon.camp.Tempering.temper(helm, 4), HS, net.minecraft.world.entity.ai.attributes.Attributes.ARMOR));
                // the Heliorite overcap
                var s5 = ench(sw, E, 5);
                var f = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.FORGE, s5, s5.copy(), "");
                log("q231 forge Sharpness V + V: " + (f.ok() ? net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(f.out()) + " for " + f.cost() : "refused " + f.error()));
                var pk = ench(bm("heliorite_pickaxe", 1), net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 9);
                var f2 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.FORGE, pk,
                        net.minecraft.world.item.EnchantedBookItem.createForEnchantment(new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 9)), "");
                log("q231 forge Efficiency IX + book IX: " + (f2.ok() ? net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(f2.out()) : "refused " + f2.error()));
                var p10 = ench(pk, net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 10);
                var f3 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.FORGE, p10, p10.copy(), "");
                log("q231 forge Efficiency X + X: " + (f3.ok() ? net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(f3.out()) : "refused " + f3.error()));
                var s6 = ench(bm("sanguinite_sword", 1), E, 6);
                var f4 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.SANGUINITE, dev.behemothmoon.camp.AnvilWork.Mode.FUSION, s6,
                        net.minecraft.world.item.EnchantedBookItem.createForEnchantment(new net.minecraft.world.item.enchantment.EnchantmentInstance(E, 5)), "");
                log("q231 sanguinite fusion Sharpness VI + book V keeps: " + (f4.ok() ? net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(f4.out()) : "refused " + f4.error()));
                var mend = ench(sw, net.minecraft.world.item.enchantment.Enchantments.MENDING, 1);
                var f5 = dev.behemothmoon.camp.AnvilWork.compute(p, dev.behemothmoon.camp.RegionAnvil.Kind.HELIORITE, dev.behemothmoon.camp.AnvilWork.Mode.FORGE, mend, mend.copy(), "");
                log("q231 forge Mending + Mending (one level only): " + (f5.ok() ? net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(f5.out()) : "refused " + f5.error()));
                // the rank IV pickaxe smelts what it mines
                BlockPos ore = new BlockPos(x - 8, y, z + 4);
                command(server, String.format("setblock %d %d %d minecraft:iron_ore", ore.getX(), ore.getY(), ore.getZ()));
                p.setInvulnerable(false);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dev.behemothmoon.camp.Tempering.temper(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE), 4));
                p.gameMode.destroyBlock(ore);
                var drops = moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(ore).inflate(2));
                log("q231 rank IV pickaxe on iron ore: " + drops.stream().map(d -> d.getItem().getCount() + "x" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(d.getItem().getItem())).toList());
                drops.forEach(net.minecraft.world.entity.Entity::discard);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.setInvulnerable(true);
                // the Vesh gear, worn by two armour stands; the rods and the gear's icons in item frames
                String[][] stand = {{"vesh_helmet", "vesh_chestplate", "vesh_leggings", "vesh_boots", "vesh_glaive", "vesh_shield"},
                        {"selenite_helmet", "vesh_elytra", "vesh_leggings", "vesh_boots", "canne_ecarlate", ""}};
                for (int i = 0; i < 2; i++) {
                    command(server, String.format(java.util.Locale.ROOT, "summon minecraft:armor_stand %.1f %d %.1f {ShowArms:1b,Rotation:[%df,0f],Tags:[\"q231\"]}", x - 3.5 + i * 3, y, z + 8.5, i == 0 ? 0 : 180));
                    var found = moon.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, new net.minecraft.world.phys.AABB(x - 4.0 + i * 3, y, z + 8.0, x - 3.0 + i * 3, y + 2, z + 9.0));
                    if (found.isEmpty()) {
                        continue;
                    }
                    var as = found.get(0);
                    var slots = new net.minecraft.world.entity.EquipmentSlot[]{HS, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                            net.minecraft.world.entity.EquipmentSlot.FEET, MH, net.minecraft.world.entity.EquipmentSlot.OFFHAND};
                    for (int k = 0; k < 6; k++) {
                        if (!stand[i][k].isEmpty()) {
                            as.setItemSlot(slots[k], bm(stand[i][k], 1));
                        }
                    }
                }
                String[] frames = {"vesh_helmet", "vesh_chestplate", "vesh_leggings", "vesh_boots", "vesh_glaive", "vesh_elytra", "vesh_shield", "canne_du_val", "canne_des_iles", "canne_ecarlate"};
                command(server, String.format("fill %d %d %d %d %d %d minecraft:smooth_stone", x - 5, y, z + 13, x + 4, y + 1, z + 13));
                for (int i = 0; i < frames.length; i++) {
                    var fr = new net.minecraft.world.entity.decoration.ItemFrame(moon, new BlockPos(x - 5 + i % 5 * 2, y + i / 5, z + 12), net.minecraft.core.Direction.NORTH);
                    fr.setItem(bm(frames[i], 1), false);
                    moon.addFreshEntity(fr);
                }
                // the full Vesh set in fire and lava
                p.setInvulnerable(false);
                for (String piece : new String[]{"vesh_helmet", "vesh_chestplate", "vesh_leggings", "vesh_boots"}) {
                    var st = bm(piece, 1);
                    p.setItemSlot(((net.minecraft.world.item.ArmorItem) st.getItem()).getEquipmentSlot(), st);
                }
                p.setHealth(p.getMaxHealth());
                log("q231 full Vesh set worn: " + dev.behemothmoon.gear.VeshGear.fullSet(p) + " " + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
                p.teleportTo(moon, lava.getX() + 0.5, lava.getY(), lava.getZ() + 0.5, 0.0F, 0.0F);
            });
            yaw = 0.0F;
            pitch = 0.0F;
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log("q231 full Vesh set 2 s in lava: health " + p.getHealth() + "/" + p.getMaxHealth() + ", fire resistance " + p.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE));
                p.teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y, z + 3.5, 180.0F, 20.0F);
                p.setHealth(p.getMaxHealth());
                p.clearFire();
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                for (var sl : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                        net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                    p.setItemSlot(sl, net.minecraft.world.item.ItemStack.EMPTY);
                }
                p.setInvulnerable(true);
                p.clearFire();
                // the lighthouse: has it risen to three storeys, and how bright is it
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                log("q231 lighthouse: " + moon.getBlockState(phare) + " / " + moon.getBlockState(phare.above()) + " / " + moon.getBlockState(phare.above(2))
                        + "; block light 4 blocks aside at the lantern " + moon.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, phare.above(2).east(4)));
                p.teleportTo(moon, x + 0.5, y + 2.5, z + 20.5, 180.0F, 12.0F);
            });
            yaw = 180.0F;
            pitch = 12.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q231_ensemble"));
        double[][] views = {{-2.0, 1.4, 11.2, 180, 8}, {-2.0, 1.4, 5.8, 0, 8}, {-0.5, 1.0, 10.0, 0, 10}, {8.5, 2.5, 7.5, 180, -12}};
        String[] names = {"vesh_face", "vesh_dos", "objets", "phare"};
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            String n = names[i];
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + v[0], y + v[1], z + v[2], (float) v[3], (float) v[4]));
                yaw = (float) v[3];
                pitch = (float) v[4];
                return 25;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q231_" + n));
        }
        // the forge sparks: each anvil struck, the shot when the top lands
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 1.0, y + 1.6, z + 3.2, 180.0F, 28.0F));
            yaw = 180.0F;
            pitch = 28.0F;
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (BlockPos b : new BlockPos[]{sel, arg, san, hel}) {
                    dev.behemothmoon.camp.RegionAnvil.strike(moon, b);
                }
            });
            return 10;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q231_etincelles"));
        // night: the glows of the gear and the lighthouse
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 18000));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x - 2.0, y + 1.4, z + 11.2, 180.0F, 8.0F));
            yaw = 180.0F;
            pitch = 8.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q231_vesh_nuit"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 8.5, y + 3.0, z + 12.5, 180.0F, -8.0F));
            yaw = 180.0F;
            pitch = -8.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q231_phare_nuit"));
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        // the rods: the scarlet one in lava, the Vale's light in water
        final Object[] hook = new Object[1];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.teleportTo(moon, lava.getX() + 0.5, y, lava.getZ() + 4.5, 180.0F, 30.0F);
                var rod = bm("canne_ecarlate", 1);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, rod);
                var h = new dev.behemothmoon.farm.BiomeRod.LavaHook(p, moon, 3, 5);
                h.moveTo(lava.getX() + 0.5, lava.getY() + 1.2, lava.getZ() + 0.5);
                h.setDeltaMovement(Vec3.ZERO);
                moon.addFreshEntity(h);
                hook[0] = h;
            });
            return 20;
        });
        for (int k = 0; k < 16; k++) {
            STEPS.add(mc2 -> {
                final int[] wait = {10};
                server.executeBlocking(() -> {
                    var h = (dev.behemothmoon.farm.BiomeRod.LavaHook) hook[0];
                    if (h == null || h.isRemoved()) {
                        wait[0] = 1;
                        return;
                    }
                    Object bite = field(h, "bite");
                    if (bite instanceof Integer b && b > 0) {
                        ServerPlayer p = sp(server);
                        int dmg = h.retrieve(p.getMainHandItem());
                        var caught = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, h.getBoundingBox().inflate(4));
                        log("q231 lava rod: bite, retrieved (" + dmg + "): " + caught.stream().map(d -> d.getItem().getCount() + "x" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(d.getItem().getItem())).toList()
                                + ", hook y " + String.format("%.2f", h.getY()) + " over lava at " + (lava.getY() + 1));
                        hook[0] = null;
                    }
                });
                return wait[0];
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                if (hook[0] != null) {
                    var h = (dev.behemothmoon.farm.BiomeRod.LavaHook) hook[0];
                    log("q231 lava rod: no bite in 8 s; bobbing " + field(h, "bobbing") + ", wait " + field(h, "wait") + ", y " + String.format("%.2f", h.getY()) + ", removed " + h.isRemoved());
                    h.discard();
                }
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.teleportTo(moon, water.getX() + 0.5, y, water.getZ() + 4.5, 180.0F, 30.0F);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bm("canne_du_val", 1));
                var h = new net.minecraft.world.entity.projectile.FishingHook(p, moon, 0, 1);
                h.moveTo(water.getX() + 0.5, water.getY() + 1.1, water.getZ() + 0.5);
                h.setDeltaMovement(Vec3.ZERO);
                moon.addFreshEntity(h);
                hook[0] = h;
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var h = (net.minecraft.world.entity.projectile.FishingHook) hook[0];
                BlockPos hp = h.blockPosition();
                log("q231 Vale rod: hook at " + hp.toShortString() + " in " + moon.getBlockState(hp) + ", block light " + moon.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, hp.above()));
                h.discard();
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos c = water;
                int lights = 0;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-3, -1, -3), c.offset(3, 2, 3))) {
                    if (moon.getBlockState(q).is(net.minecraft.world.level.block.Blocks.LIGHT)) {
                        lights++;
                    }
                }
                log("q231 Vale rod: light blocks left after the hook is gone: " + lights);
                sp(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            return 1;
        });
        // the drake: its stats, the scavengers spared, its breath on a moving target
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("summon behemothmoon:drake_de_vesh %d %d %d {PersistenceRequired:1b}", x, y, z - 16));
                for (int i = 0; i < 3; i++) {
                    put(moon, "charognard_ecarlate", x - 6 + i * 6, y + 3, z - 10, 0.0F);
                }
                var d = moon.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z - 16)).inflate(8));
                if (!d.isEmpty()) {
                    var e = d.get(0);
                    log("q231 drake: health " + e.getHealth() + "/" + e.getMaxHealth() + ", armour " + e.getArmorValue() + ", attack " + e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
                }
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(false);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 200, 4, false, false));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 200, 0, false, false));
                p.teleportTo(moon, x + 0.5, y, z - 2.5, 180.0F, 5.0F);
            });
            return 60;
        });
        final double[] worst = {0, 0, 0, 0, 0};
        for (int k = 0; k < 60; k++) {
            final int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    double side = Math.sin(kk * 0.35) * 7;
                    p.teleportTo(moon, x + 0.5 + side, y, z - 2.5, 180.0F, 5.0F);
                    for (var e : moon.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z - 16)).inflate(60))) {
                        if (e.getTarget() != null && !(e.getTarget() instanceof net.minecraft.world.entity.player.Player)) {
                            worst[2]++;
                        }
                        if (String.valueOf(call(e, "action")).equals("FIRE")) {
                            Object mouth = call(e, "point", 0, 0.0F), end = call(e, "end", 0.0F);
                            if (mouth instanceof Vec3 m && end instanceof Vec3 en && en.distanceToSqr(m) > 36) {
                                Vec3 dir = en.subtract(m).normalize(), want = p.getBoundingBox().getCenter().subtract(m).normalize();
                                double pitchDeg = Math.toDegrees(Math.asin(Math.abs(dir.y)));
                                double off = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, new Vec3(dir.x, 0, dir.z).normalize().dot(new Vec3(want.x, 0, want.z).normalize())))));
                                worst[0] = Math.max(worst[0], pitchDeg);
                                worst[1] += off;
                                worst[3]++;
                            }
                        }
                    }
                });
                if (worst[3] >= 6 && worst[4] == 0) {
                    worst[4] = 1;
                    return shot(mc2, "scarlet_q231_drake_feu");
                }
                return 4;
            });
            if (k == 30) {
                STEPS.add(mc2 -> shot(mc2, "scarlet_q231_drake_souffle"));
            }
        }
        STEPS.add(mc2 -> {
            log("q231 drake breath (6+ blocks long) on a player moving 7 blocks side to side: " + (int) worst[3] + " samples, steepest " + String.format("%.0f", worst[0])
                    + " deg, mean side gap " + String.format("%.0f", worst[3] == 0 ? 0 : worst[1] / worst[3]) + " deg; ticks with a non-player target: " + (int) worst[2]);
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var ch = moon.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z - 10)).inflate(40),
                        e -> "charognard_ecarlate".equals(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).getPath()));
                log("q231 scavengers after the fight: " + ch.size() + " alive, health " + ch.stream().map(e -> String.format("%.0f/%.0f", e.getHealth(), e.getMaxHealth())).toList());
                command(server, String.format("kill @e[type=behemothmoon:drake_de_vesh,x=%d,y=%d,z=%d,distance=..120]", x, y, z));
                ServerPlayer p = sp(server);
                p.setInvulnerable(true);
                // Varkhûn, from its egg
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bm("varkhun_spawn_egg", 1));
                var res = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(new Vec3(x + 0.5, y - 1, z - 20.5), net.minecraft.core.Direction.UP, new BlockPos(x, y - 1, z - 20), false)));
                var v = moon.getEntitiesOfClass(fr.behemoon.varkhun.Varkhun.class, new net.minecraft.world.phys.AABB(new BlockPos(x, y, z - 20)).inflate(12));
                log("q231 Varkhun egg used: " + res + ", Varkhun " + v.size() + (v.isEmpty() ? "" : ", health " + v.get(0).getHealth() + "/" + v.get(0).getMaxHealth()));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.teleportTo(moon, x + 0.5, y + 4, z - 1.5, 180.0F, 6.0F);
            });
            yaw = 180.0F;
            pitch = 6.0F;
            return 80;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q231_varkhun"));
        // the nests: how many around, and one as the world makes it
        final BlockPos[] nest = new BlockPos[1];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=behemothmoon:varkhun,x=%d,y=%d,z=%d,distance=..120]", x, y, z));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var nests = dev.behemothmoon.worldgen.DrakeNests.near(moon.getSeed(), a[0], a[2], 2, 25, moon.getChunkSource().getGenerator(), moon.getChunkSource().randomState(), moon);
                log("q231 nests within 2 territories of 640 (25 territories): " + nests.size() + " " + nests);
                if (!nests.isEmpty()) {
                    nest[0] = nests.get(0);
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                    p.teleportTo(moon, nest[0].getX() + 0.5, nest[0].getY() + 10, nest[0].getZ() + 30.5, 180.0F, 14.0F);
                }
            });
            yaw = 180.0F;
            pitch = 14.0F;
            return nest[0] == null ? 1 : 320;
        });
        STEPS.add(mc2 -> nest[0] == null ? 1 : shot(mc2, "scarlet_q231_nid_cote"));
        STEPS.add(mc2 -> {
            if (nest[0] != null) {
                server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), nest[0].getX() + 0.5, nest[0].getY() + 26, nest[0].getZ() + 16.5, 180.0F, 50.0F));
                yaw = 180.0F;
                pitch = 50.0F;
            }
            return nest[0] == null ? 1 : 40;
        });
        STEPS.add(mc2 -> nest[0] == null ? 1 : shot(mc2, "scarlet_q231_nid_dessus"));
        // the JEI guides (when JEI is there)
        for (String id : new String[]{"enclume_heliorite", "enclume_sanguinite", "presse_trempe", "sechoir", "metier_jade", "phare", "friandise_du_loup"}) {
            STEPS.add(mc2 -> {
                try {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
                    keepScreen = true;
                    mc2.options.hideGui = false;
                    Object ok = Class.forName("dev.behemothmoon.compat.BehemoonJei").getMethod(id.equals("friandise_du_loup") ? "showRecipes" : "showUses", net.minecraft.world.item.ItemStack.class)
                            .invoke(null, new net.minecraft.world.item.ItemStack(item));
                    log("q231 jei uses of " + id + ": " + ok + " -> " + (mc2.screen == null ? "no screen" : mc2.screen.getClass().getSimpleName()));
                } catch (Throwable t) {
                    log("q231 jei " + id + " failed: " + t);
                }
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_q231_jei_" + id));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                keepScreen = false;
                mc2.options.hideGui = true;
                return 5;
            });
        }
    }

    private static void scarlet229b(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        BlockPos tr = new BlockPos(x - 6, y, z + 6), si = new BlockPos(x + 6, y, z + 6);
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 6.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                for (int dy = 0; dy <= 12; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 16, y + dy, z - 4, x + 16, y + dy + 1, z + 24));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 16, y - 3, z - 4, x + 16, y - 1, z + 24));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                command(server, String.format("setblock %d %d %d behemothmoon:abreuvoir[facing=south]", tr.getX(), y, tr.getZ()));
                command(server, String.format("setblock %d %d %d behemothmoon:sismographe[facing=south]", si.getX(), y, si.getZ()));
                p.teleportTo(moon, x + 0.5, y, z + 12.5, 180.0F, 20.0F);
                useOn(p, tr, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
                var v = put(moon, "valcorne", tr.getX() - 3.5, y, tr.getZ() + 0.5, 90.0F);
                v.setVariant(0);
                v.applySpeciesAttributes();
                v.domestic = true;
                var g = put(moon, "lava_golem", si.getX() + 10.5, y, si.getZ() + 0.5, 90.0F);
                g.setNoAi(true);
                // the fires and the anvils, for a closer look
                command(server, String.format("setblock %d %d %d behemothmoon:feu_val[facing=south]", x - 2, y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:feu_croissants[facing=south]", x, y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:feu_legion[facing=south]", x + 2, y, z));
                useOn(p, new BlockPos(x - 2, y, z), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHICKEN, 6));
                for (int i = 0; i < 5; i++) {
                    useOn(p, new BlockPos(x - 2, y, z), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHICKEN));
                    useOn(p, new BlockPos(x, y, z), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COD));
                }
                for (int i = 0; i < 8; i++) {
                    useOn(p, new BlockPos(x + 2, y, z), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF));
                }
                String[] kinds = {"enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"};
                for (int i = 0; i < 4; i++) {
                    command(server, String.format("setblock %d %d %d behemothmoon:%s[facing=west,usure=%d]", x - 3 + i * 2, y, z + 3, kinds[i], i == 1 ? 2 : 0));
                }
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                long now = moon.getGameTime();
                for (var v : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(tr).inflate(20),
                        e -> e.baseSpecies().id.equals("valcorne"))) {
                    log("q229b valcorne domestic " + v.domestic + " drinking for " + (v.drinkUntil - now) + " ticks, " + String.format("%.1f", Math.sqrt(v.distanceToSqr(Vec3.atCenterOf(tr))))
                            + " from the trough, young " + v.isBaby());
                    v.mueNext = now;
                }
                if (moon.getBlockEntity(si) instanceof dev.behemothmoon.camp.Seismograph.SeismographEntity be) {
                    log("q229b seismograph, golem 10 blocks: " + moon.getBlockState(si) + " signal " + be.signal + " (expected about 12), lamp side "
                            + moon.getSignal(si.east(), net.minecraft.core.Direction.EAST));
                }
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                if (moon.getBlockEntity(tr) instanceof dev.behemothmoon.camp.Trough.TroughEntity t) {
                    log("q229b trough after the moult: quarters " + t.quarters + ", strands " + t.strands + ", strands on the ground "
                            + moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(tr).inflate(16)).size());
                }
                sp(server).teleportTo(moon, x + 0.5, y + 2.2, z + 3.2, 180.0F, 42.0F);
            });
            yaw = 180.0F;
            pitch = 42.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229b_feux"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y + 1.6, z + 6.5, 180.0F, 24.0F));
            yaw = 180.0F;
            pitch = 24.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229b_enclumes"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), tr.getX() + 0.5, y + 1.8, tr.getZ() + 3.0, 180.0F, 35.0F));
            yaw = 180.0F;
            pitch = 35.0F;
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q229b_abreuvoir"));
    }

    private static void scarlet228b(Minecraft mc, MinecraftServer server, int[] a) {
        int x = a[0], y = a[1], z = a[2];
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> teleport(mc2, new Vec3(x + 0.5, y + 1, z + 4.5)) ? 100 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                for (int dy = 0; dy <= 30; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 30, y + dy, z - 30, x + 30, y + dy + 1, z + 30));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 30, y - 2, z - 30, x + 30, y - 1, z + 30));
                var d = put(moon, "drake_de_vesh", x + 0.5, y, z + 0.5, 90.0F);
                d.home = d.blockPosition();
                moon.setDayTime(BASE_DAY + 14000);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
                p.teleportTo(moon, x + 0.5, y + 9, z + 17.5, 180.0F, 28.0F);
            });
            yaw = 180.0F;
            pitch = 28.0F;
            return 400;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("q228b drake at night: " + all(server.getLevel(Behemoon.LEVEL), new Vec3(x, y, z), 40, "drake_de_vesh").stream()
                    .map(e -> e.clip() + " asleep " + e.asleep).toList() + ", day time " + server.getLevel(Behemoon.LEVEL).getDayTime() % 24000L));
            return 1;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228b_drake_sleep"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                moon.setDayTime(BASE_DAY + 4000);
                for (var d : all(moon, new Vec3(x, y, z), 40, "drake_de_vesh")) {
                    d.setNoAi(true);
                    d.setAirborne(true);
                    d.setNoGravity(true);
                    d.setPos(x + 0.5, y + 9, z + 0.5);
                }
                sp(server).teleportTo(moon, x + 30.5, y + 6, z + 0.5, 90.0F, 6.0F);
            });
            yaw = 90.0F;
            pitch = 6.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228b_drake_air"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), x + 0.5, y + 34, z + 16.5, 180.0F, 62.0F));
            yaw = 180.0F;
            pitch = 62.0F;
            return 40;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228b_drake_shadow"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var d : all(moon, new Vec3(x, y, z), 60, "drake_de_vesh")) {
                    d.setNoAi(false);
                    d.setPos(x + 0.5, y, z + 0.5);
                    d.setAirborne(false);
                    d.setNoGravity(false);
                }
                sp(server).teleportTo(moon, x + 0.5, y + 4, z + 14.5, 180.0F, 12.0F);
            });
            yaw = 180.0F;
            pitch = 12.0F;
            return 60;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228b_drake_ground"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..160]", x, y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:fumoir_de_campagne[facing=south]", x, y, z));
                command(server, String.format("setblock %d %d %d behemothmoon:fumoir_de_campagne[facing=south]", x + 2, y, z));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                if (moon.getBlockEntity(new BlockPos(x + 2, y, z)) instanceof dev.behemothmoon.farm.Fumoir.FumoirEntity be) {
                    net.minecraft.world.item.Item[] raw = {dev.behemothmoon.registry.ScarletFarm.TUSKER_CRU.get(), net.minecraft.world.item.Items.BEEF,
                            net.minecraft.world.item.Items.PORKCHOP, net.minecraft.world.item.Items.COD, net.minecraft.world.item.Items.SALMON};
                    for (int i = 0; i < 5; i++) {
                        be.setItem(i, new net.minecraft.world.item.ItemStack(raw[i], 4));
                    }
                    be.setItem(dev.behemothmoon.farm.Fumoir.FUEL, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 2));
                    be.toggleDoor();
                }
                sp(server).teleportTo(moon, x + 1.5, y + 1.2, z + 3.2, 180.0F, 22.0F);
            });
            yaw = 180.0F;
            pitch = 22.0F;
            return 120;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_q228b_fumoirs"));
        STEPS.add(mc2 -> {
            listening = false;
            return 1;
        });
    }

    private static Vec3 LegionBrain_forward(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    private static final java.util.List<String> DRAKE_Y = new java.util.ArrayList<>();

    private static final int[] WEBBED = {0};
    private static final Vec3[] PRIO = {null};
    private static final java.util.List<String> CAV = new java.util.ArrayList<>();

    private static final String[] FAUNA = {"fauchecendre", "charognard_ecarlate", "detritivore_volcanique", "prionosuchus_des_greves",
            "mosasaure_des_gouffres", "tarantule_des_failles", "lava_golem", "roussette_des_fumerolles", "gecko_des_lianes"};

    private static String faunaCensus(ServerLevel moon, Vec3 at, double r) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        for (dev.behemothmoon.creature.BehemoonCreature c : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(r))) {
            n.merge(c.species().id + (c.clip().isEmpty() ? "" : ""), 1, Integer::sum);
        }
        return n.toString();
    }

    private static java.util.List<dev.behemothmoon.creature.BehemoonCreature> all(ServerLevel moon, Vec3 at, double r, String id) {
        return moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(at, at).inflate(r), e -> e.species().id.equals(id));
    }

    /**
     * The scarlet region's wildlife: who appears as generated on the wastes, in a cave under them and on the sea; the
     * pictures of the eleven; then each behaviour on an arena: the Tarantula and the Gecko's tail, the Golem's sleep,
     * waking and breach, the Scavengers over a death, the Detritivore's remains and burrow, the Roussettes' colony, the
     * Prionosuchus to the water, the fights of the Fauchecendre and the Drake.
     */
    private static void scarlet(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        Vec3 site = SITES[2];
        int[] a = {0, 0, 0};
        BlockPos[] cave = {null};
        BlockPos[] sea = {null};
        server.executeBlocking(() -> {
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            server.setDifficulty(Difficulty.NORMAL, true);
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            int x = (int) site.x, z = (int) site.z;
            search:
            for (int r = 0; r < 120; r += 4) {
                for (int k = 0; k < Math.max(1, r * 2); k++) {
                    double ang = k * Math.PI * 2 / Math.max(1, r * 2);
                    int cx = (int) (site.x + Math.cos(ang) * r), cz = (int) (site.z + Math.sin(ang) * r);
                    moon.getChunk(cx >> 4, cz >> 4);
                    BlockPos g = dev.behemothmoon.world.ScarletLife.ground(moon, cx, cz);
                    if (g == null) {
                        continue;
                    }
                    boolean hot = false;
                    for (BlockPos q : BlockPos.betweenClosed(g.offset(-4, -2, -4), g.offset(4, 1, 4))) {
                        if (moon.getFluidState(q).is(net.minecraft.tags.FluidTags.LAVA)) {
                            hot = true;
                            break;
                        }
                    }
                    if (!hot) {
                        x = cx;
                        z = cz;
                        break search;
                    }
                }
            }
            a[0] = x;
            a[1] = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            a[2] = z;
            // a cave under the wastes: air with rock above it, 20 blocks or more under the surface
            outer:
            for (int r = 0; r < 160; r += 8) {
                for (int k = 0; k < 12; k++) {
                    int cx = (int) (site.x + Math.cos(k * Math.PI / 6) * r), cz = (int) (site.z + Math.sin(k * Math.PI / 6) * r);
                    moon.getChunk(cx >> 4, cz >> 4);
                    int top = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
                    if (!moon.getBiome(new BlockPos(cx, top, cz)).is(Behemoon.SCARLET_WASTES)) {
                        continue;
                    }
                    for (int y = top - 20; y > -50; y--) {
                        BlockPos q = new BlockPos(cx, y, cz);
                        if (moon.getBlockState(q).isAir() && moon.getBlockState(q.above()).isAir() && moon.getBlockState(q.below()).isSolidRender(moon, q.below())
                                && moon.getFluidState(q).isEmpty() && dev.behemothmoon.world.RegolithLife.caveFloorsCountAt(moon, q) > 200) {
                            cave[0] = q;
                            break outer;
                        }
                    }
                }
            }
            var found = moon.findClosestBiome3d(h -> h.is(Behemoon.SCARLET_SEA), new BlockPos(x, 64, z), 3200, 32, 64);
            if (found != null) {
                BlockPos f = found.getFirst();
                moon.getChunk(f.getX() >> 4, f.getZ() >> 4);
                // v2.26.0 - deep water (12 blocks or more), not the edge of the sea
                BlockPos deep = sea(moon, Vec3.atCenterOf(f), 12, 60, Behemoon.SCARLET_SEA);
                sea[0] = deep != null ? deep.above() : new BlockPos(f.getX(), moon.getHeight(Heightmap.Types.MOTION_BLOCKING, f.getX(), f.getZ()), f.getZ());
            }
            log("scarlet site " + x + " " + a[1] + " " + z + ", cave " + cave[0] + ", sea " + sea[0]);
        });
        if ("quick".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarletQuick(mc, server, a);
            return;
        }
        if ("q228b".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet228b(mc, server, a);
            return;
        }
        if ("q229".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet229(mc, server, a);
            return;
        }
        if ("q229b".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet229b(mc, server, a);
            return;
        }
        if ("q230".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet230(mc, server, a);
            return;
        }
        if ("q231".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet231(mc, server, a);
            return;
        }
        if ("q232".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet232(mc, server, a);
            return;
        }
        if ("q234b".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet234b(mc, server, a);
            return;
        }
        if (System.getProperty("behemothmoon.skyshots.only", "").matches("q(23[56789]|24[0-9]).*")) {
            scarlet235(mc, server, a, System.getProperty("behemothmoon.skyshots.only", ""));
            return;
        }
        if ("q234".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet234(mc, server, a);
            return;
        }
        if ("q233".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet233(mc, server, a);
            return;
        }
        if ("q228".equals(System.getProperty("behemothmoon.skyshots.only", ""))) {
            scarlet228(mc, server, a, cave, sea);
            return;
        }
        // 1. as generated: the surface (90 s), a cave (90 s), the sea (60 s)
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        Vec3[] spots = {null, null, null};
        String[] names = {"surface", "cave", "sea"};
        for (int w = 0; w < 3; w++) {
            int ww = w;
            STEPS.add(mc2 -> {
                Vec3 at = ww == 0 ? new Vec3(a[0] + 0.5, a[1] + 0.2, a[2] + 0.5) : ww == 1 ? (cave[0] == null ? null : Vec3.atBottomCenterOf(cave[0]))
                        : (sea[0] == null ? null : Vec3.atBottomCenterOf(sea[0]).add(0, 1.5, 0));
                spots[ww] = at;
                if (at == null) {
                    log("scarlet " + names[ww] + ": no place found");
                    return 1;
                }
                yaw = 0.0F;
                pitch = 10.0F;
                aiming = true;
                listening = true;
                HEARD.clear();
                boolean ok = teleport(mc2, at);
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    if (ww == 2) {
                        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    } else {
                        tank(p);
                    }
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 6000, 0, false, false));
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 6000, 0, false, false));
                    log("scarlet " + names[ww] + " in a cave: " + dev.behemothmoon.world.RegolithLife.inCave(server.getLevel(Behemoon.LEVEL), p));
                });
                return ok ? 100 : 1;
            });
            for (int k = 1; k <= (w == 2 ? 2 : 3); k++) {
                int kk = k;
                STEPS.add(mc2 -> {
                    if (spots[ww] == null) {
                        return 1;
                    }
                    server.executeBlocking(() -> {
                        ServerPlayer p = sp(server);
                        if (ww != 2) {
                            tank(p);
                        }
                        log("scarlet " + names[ww] + " +" + (kk * 30) + " s: " + faunaCensus(server.getLevel(Behemoon.LEVEL), p.position(), 96)
                                + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList());
                    });
                    return 600;
                });
            }
            STEPS.add(mc2 -> {
                if (spots[ww] == null) {
                    return 1;
                }
                // a picture of a creature found there
                Vec3[] at = {null};
                float[] size = {1.0F};
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    for (var c : p.level().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(64),
                            e -> java.util.Arrays.asList(FAUNA).contains(e.species().id))) {
                        at[0] = c.position();
                        size[0] = Math.max(c.getBbWidth(), c.getBbHeight());
                        log("scarlet " + names[ww] + " shot: " + c.species().id + " at " + c.blockPosition().toShortString() + " clip " + c.clip());
                        break;
                    }
                });
                if (at[0] == null) {
                    return 1;
                }
                yaw = 0.0F;
                pitch = 25.0F;
                double d = 2.5 + size[0] * 2.0;
                return teleport(mc2, at[0].add(0, d * 0.5 + 0.5, -d)) ? 50 : 1;
            });
            STEPS.add(mc2 -> spots[ww] == null ? 1 : shot(mc2, "scarlet_found_" + names[ww]));
        }
        // 2. the arena on the wastes
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                int x = a[0], y = a[1], z = a[2];
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..140]", x, y, z));
                for (int dy = 0; dy <= 14; dy += 2) {
                    command(server, String.format("fill %d %d %d %d %d %d air", x - 24, y + dy, z - 24, x + 24, y + dy + 1, z + 24));
                }
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", x - 24, y - 2, z - 24, x + 24, y - 1, z + 24));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (int i = 0; i < FAUNA.length; i++) {
                    var c = put(moon, FAUNA[i], x - 22 + i * 5 + 0.5, y, z + 0.5, 0.0F);
                    if (c != null) {
                        c.setNoAi(true);
                    }
                }
            });
            return 60;
        });
        for (int i = 0; i < FAUNA.length; i++) {
            int ii = i;
            STEPS.add(mc2 -> {
                float[] size = {1.0F};
                server.executeBlocking(() -> {
                    var list = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 40, FAUNA[ii]);
                    if (!list.isEmpty()) {
                        size[0] = Math.max(list.get(0).getBbWidth(), list.get(0).getBbHeight());
                        log("scarlet gallery " + FAUNA[ii] + ": hp " + Math.round(list.get(0).getHealth()) + ", clip " + list.get(0).clip());
                    } else {
                        log("scarlet gallery " + FAUNA[ii] + ": missing");
                    }
                });
                yaw = 160.0F;
                pitch = 15.0F;
                double d = FAUNA[ii].equals("drake_de_vesh") ? 14.0 : 2.5 + size[0] * 1.4;
                return teleport(mc2, new Vec3(a[0] - 22 + ii * 5 + 0.5 - d * 0.34, a[1] + size[0] * 0.6 + 0.6, a[2] + 0.5 + d)) ? 30 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_" + FAUNA[ii]));
        }
        // 3. the behaviours, one after the other on the arena
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                put(moon, "tarantule_des_failles", a[0] + 0.5, a[1], a[2] - 6.5, 0.0F);
                put(moon, "gecko_des_lianes", a[0] + 0.5, a[1], a[2] - 2.5, 180.0F);
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.teleportTo(moon, a[0] + 0.5, a[1] + 6, a[2] + 12.5, 180.0F, 20.0F);
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            return 300;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                Vec3 at = new Vec3(a[0], a[1], a[2]);
                var g = all(moon, at, 40, "gecko_des_lianes");
                log("scarlet tarantula and gecko: gecko tail dropped " + (!g.isEmpty() && (g.get(0).state() & 1) != 0) + ", geckos " + g.size()
                        + ", decoys seen " + CLIPS_SEEN.keySet().stream().filter(k -> k.startsWith("queue_de_gecko")).count()
                        + ", tarantula clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("tarantule")).map(e -> e.getValue().toString()).toList());
                // v2.26.0 - the chase depends on the walls the gecko climbs: the defence itself checked with a bite given
                var t = all(moon, at, 40, "tarantule_des_failles");
                if (!g.isEmpty() && !t.isEmpty()) {
                    var gk = g.stream().filter(x -> (x.state() & 1) == 0).findFirst().orElse(g.get(0));
                    float hp = gk.getHealth();
                    gk.hurt(moon.damageSources().mobAttack(t.get(0)), 6.0F);
                    log("scarlet gecko bitten by the tarantula: tail dropped " + ((gk.state() & 1) != 0) + ", health " + hp + " -> " + gk.getHealth()
                            + ", decoys " + all(moon, at, 40, "queue_de_gecko").size() + ", tarantula now after " + (t.get(0).getTarget() != null ? t.get(0).getTarget().getType().toShortString() : "none"));
                }
            });
            return 1;
        });
        // v2.27.0 - the Tarantula's threat and its webs: its prey 9 blocks off, walking (it feels the steps)
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var t = put(moon, "tarantule_des_failles", a[0] + 0.5, a[1], a[2] - 9.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                t.setTarget(p);
                t.lastSignal = moon.getGameTime();
                t.signalAt = p.position();
            });
            CLIPS_SEEN.clear();
            HEARD.clear();
            return 20;
        });
        for (int i = 0; i < 6; i++) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    for (var t : all(moon, new Vec3(a[0], a[1], a[2]), 40, "tarantule_des_failles")) {
                        t.lastSignal = moon.getGameTime();
                        t.signalAt = p.position();
                        if (t.getTarget() == null) {
                            t.setTarget(p);
                        }
                    }
                    if (p.hasEffect(dev.behemothmoon.registry.ModEffects.WEBBED.get())) {
                        WEBBED[0]++;
                    }
                });
                return 20;
            });
        }
        STEPS.add(mc2 -> shot(mc2, "scarlet_tarantula_threat"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("scarlet tarantula webs: player webbed in " + WEBBED[0] + "/6 checks, clips "
                    + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("tarantule")).map(e -> e.getValue().toString()).findFirst().orElse("[]")
                    + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()));
            return 1;
        });
        // the Golem: asleep, a calm walk by it, then a sprint
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var gol = put(moon, "lava_golem", a[0] + 0.5, a[1], a[2] - 8.5, 0.0F);
                gol.setState(4, true);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 5.5, a[1], a[2] - 8.5, 90.0F, 0.0F);
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var gol = all(moon, new Vec3(a[0], a[1], a[2]), 40, "lava_golem");
                log("scarlet golem after a calm wait at 5 blocks: asleep " + (!gol.isEmpty() && (gol.get(0).state() & 4) != 0) + " clip " + (gol.isEmpty() ? "-" : gol.get(0).clip()));
                ServerPlayer p = sp(server);
                p.setSprinting(true);
            });
            return 80;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setSprinting(false);
                var gol = all(moon, new Vec3(a[0], a[1], a[2]), 40, "lava_golem");
                log("scarlet golem after a sprint: asleep " + (!gol.isEmpty() && (gol.get(0).state() & 4) != 0) + ", target " + (!gol.isEmpty() && gol.get(0).getTarget() == p));
                // the player walls himself in: 3 blocks of rock all around
                int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock hollow", x - 2, y, z - 2, x + 2, y + 3, z + 2));
                command(server, String.format("fill %d %d %d %d %d %d air", x - 1, y, z - 1, x + 1, y + 2, z + 1));
                HEARD.clear();
            });
            return 500;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
                int left = 0;
                for (BlockPos q : BlockPos.betweenClosed(x - 2, y, z - 2, x + 2, y + 3, z + 2)) {
                    left += moon.getBlockState(q).isAir() ? 0 : 1;
                }
                var gol = all(moon, new Vec3(a[0], a[1], a[2]), 40, "lava_golem");
                log("scarlet golem breach: blocks of the shelter left " + left + "/73, golem at " + (gol.isEmpty() ? "-" : String.format("%.1f", gol.get(0).distanceTo(p)))
                        + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()
                        + ", grudge " + (!gol.isEmpty() && gol.get(0).getPersistentData().hasUUID("GolemGrudge"))
                        + ", clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("lava_golem")).map(e -> e.getValue().toString()).findFirst().orElse("[]"));
                // v2.27.0 - its grudge: the player runs 40 blocks off; the golem must still be after him 15 s later
                command(server, String.format("fill %d %d %d %d %d %d air", x - 2, y, z - 2, x + 2, y + 3, z + 2));
                p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 22.5, 0.0F, 0.0F);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                tank(p);
            });
            return 300;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                var gol = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 60, "lava_golem");
                log("scarlet golem 15 s after the player ran off: target the player " + (!gol.isEmpty() && gol.get(0).getTarget() == p)
                        + ", at " + (gol.isEmpty() ? "-" : String.format("%.1f", gol.get(0).distanceTo(p))) + ", asleep " + (!gol.isEmpty() && (gol.get(0).state() & 4) != 0));
            });
            return 1;
        });
        // the Scavengers over a death, the Detritivore and its remains
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                command(server, String.format("fill %d %d %d %d %d %d air", a[0] - 6, a[1], a[2] - 14, a[0] + 10, a[1] + 5, a[2] - 2));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                // v2.27.0 - a place of death (a skeleton, a carcass, bones) 24 blocks off: the Scavengers come over it
                command(server, String.format("setblock %d %d %d behemothmoon:squelette_humain[facing=east]", a[0], a[1], a[2] - 8));
                command(server, String.format("setblock %d %d %d behemothmoon:carcasse_de_bete[facing=north]", a[0] + 3, a[1], a[2] - 10));
                command(server, String.format("setblock %d %d %d behemothmoon:ossements", a[0] - 2, a[1], a[2] - 6));
                ServerPlayer tp = sp(server);
                tp.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 24.5, 180.0F, 0.0F);
                int spawned = 0;
                for (int i = 0; i < 8 && spawned == 0; i++) {
                    spawned = dev.behemothmoon.world.ScarletLife.charognards(moon, tp, moon.random);
                }
                log("scarlet scavengers over the remains: " + spawned + " came, remains found " + dev.behemothmoon.world.ScarletLife.remains(moon, tp.blockPosition(), 64, 2).size());
                put(moon, "detritivore_volcanique", a[0] + 6.5, a[1], a[2] + 6.5, 0.0F);
                for (int i = 0; i < 3; i++) {
                    moon.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(moon, a[0] + 8.5, a[1] + 0.5, a[2] + 7.5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ROTTEN_FLESH)));
                }
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.teleportTo(moon, a[0] + 0.5, a[1] + 12, a[2] + 20.5, 180.0F, 25.0F);
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            return 600;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_scavengers"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                Vec3 at = new Vec3(a[0], a[1], a[2]);
                int flesh = moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(20),
                        e -> e.getItem().is(net.minecraft.world.item.Items.ROTTEN_FLESH)).stream().mapToInt(e -> e.getItem().getCount()).sum();
                int bones = moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(20),
                        e -> e.getItem().is(net.minecraft.world.item.Items.BONE)).size();
                var cg = all(moon, at, 60, "charognard_ecarlate");
                log("scarlet scavengers: clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("charognard")).map(e -> e.getValue().toString()).toList()
                        + ", " + cg.size() + " at " + cg.stream().map(c -> String.format("%.0f from the skeleton, y+%.0f", Math.sqrt(c.distanceToSqr(a[0] + 0.5, a[1], a[2] - 7.5)), c.getY() - a[1])).toList()
                        + ", bones left " + bones + "; detritivore: rotten flesh left " + flesh + "/3, clips "
                        + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("detritivore")).map(e -> e.getValue().toString()).findFirst().orElse("[]"));
                ServerPlayer p = sp(server);
                tank(p);
                var d = all(moon, at, 40, "detritivore_volcanique");
                if (!d.isEmpty()) {
                    p.teleportTo(moon, d.get(0).getX() + 3, d.get(0).getY(), d.get(0).getZ(), 90.0F, 0.0F);
                }
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var d = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 40, "detritivore_volcanique");
                log("scarlet detritivore with the player at 3 blocks: buried " + (!d.isEmpty() && (d.get(0).state() & 2) != 0)
                        + ", height " + (d.isEmpty() ? "-" : String.format("%.2f", d.get(0).getBbHeight())));
            });
            return 1;
        });
        // the Roussettes: a colony under a roof, disturbed, then back under a vault
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:scorched_rock", a[0] - 10, a[1] + 6, a[2] - 10, a[0] + 10, a[1] + 6, a[2] + 10));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                java.util.UUID lead = null;
                for (int i = 0; i < 4; i++) {
                    var c = put(moon, "roussette_des_fumerolles", a[0] + 0.5 + i, a[1] + 5.6, a[2] + 0.5, 0.0F);
                    c.setNoGravity(true);
                    if (lead == null) {
                        lead = c.getUUID();
                    }
                    c.getPersistentData().putUUID("Colony", lead);
                }
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.teleportTo(moon, a[0] + 12.5, a[1] + 2, a[2] + 0.5, 90.0F, -10.0F);
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var b = all(moon, new Vec3(a[0], a[1], a[2]), 40, "roussette_des_fumerolles");
                long hanging = b.stream().filter(e -> e.clip().equals("roussette.dort")).count();
                log("scarlet roussettes before: " + hanging + "/" + b.size() + " hanging");
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 2.5, a[1], a[2] + 2.5, 0.0F, -30.0F);
            });
            return 100;
        });
        STEPS.add(mc2 -> shot(mc2, "scarlet_roussettes_flying"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var b = all(moon, new Vec3(a[0], a[1], a[2]), 40, "roussette_des_fumerolles");
                log("scarlet roussettes disturbed: flying " + b.stream().filter(e -> e.flying).count() + "/" + b.size());
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.teleportTo(moon, a[0] + 22.5, a[1] + 2, a[2] + 22.5, 135.0F, 0.0F);
            });
            return 900;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var b = all(moon, new Vec3(a[0], a[1], a[2]), 40, "roussette_des_fumerolles");
                log("scarlet roussettes 45 s later: hanging " + b.stream().filter(e -> e.clip().equals("roussette.dort")).count() + "/" + b.size()
                        + b.stream().map(e -> String.format(" [y %.1f %s fly %s nograv %s]", e.getY() - a[1], e.clip(), e.flying, e.isNoGravity())).toList() + ", clips "
                        + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("roussette")).map(e -> e.getValue().toString()).findFirst().orElse("[]"));
                command(server, String.format("fill %d %d %d %d %d %d air", a[0] - 10, a[1] + 6, a[2] - 10, a[0] + 10, a[1] + 6, a[2] + 10));
            });
            return 1;
        });
        // the Prionosuchus: a pool by the shore, the player comes
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                command(server, String.format("fill %d %d %d %d %d %d water", a[0] - 12, a[1] - 2, a[2] - 12, a[0] - 4, a[1] - 1, a[2] - 4));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                put(moon, "prionosuchus_des_greves", a[0] - 1.5, a[1], a[2] - 7.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 4.5, a[1], a[2] - 7.5, 90.0F, 0.0F);
            });
            return 200;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var c = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 40, "prionosuchus_des_greves");
                log("scarlet prionosuchus disturbed: in the water " + (!c.isEmpty() && c.get(0).isInWater()) + ", clip " + (c.isEmpty() ? "-" : c.get(0).clip()));
                // v2.27.0 - left alone (Alexandre: it never moved until struck): a second one on the bank, the player away
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var q = put(moon, "prionosuchus_des_greves", a[0] - 2.5, a[1], a[2] - 2.5, 0.0F);
                PRIO[0] = q.position();
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.teleportTo(moon, a[0] + 20.5, a[1] + 6, a[2] + 0.5, 90.0F, 20.0F);
            });
            CLIPS_SEEN.clear();
            return 1200;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var c = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 40, "prionosuchus_des_greves");
                log("scarlet prionosuchus left alone 60 s: " + c.stream().map(e -> String.format("moved %.1f, in water %s", e.position().distanceTo(PRIO[0]), e.isInWater())).toList()
                        + ", clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("prionosuchus")).map(e -> e.getValue().toString()).findFirst().orElse("[]"));
            });
            return 1;
        });
        // the fights: the Fauchecendre, then the Drake
        for (String f : new String[]{"fauchecendre"}) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                    put(server.getLevel(Behemoon.LEVEL), f, a[0] + 0.5, a[1], a[2] - (f.equals("drake_de_vesh") ? 12.5 : 14.5), 0.0F);
                    ServerPlayer p = sp(server);
                    tank(p);
                    p.teleportTo(server.getLevel(Behemoon.LEVEL), a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                });
                HEARD.clear();
                CLIPS_SEEN.clear();
                watchClips = true;
                yaw = 180.0F;
                pitch = 0.0F;
                return 200;
            });
            STEPS.add(mc2 -> shot(mc2, "scarlet_fight_" + f));
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> tank(sp(server)));
                return f.equals("drake_de_vesh") ? 500 : 200;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> log("scarlet fight " + f + ": hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()
                        + ", clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith(f)).map(e -> e.getValue().toString()).findFirst().orElse("[]")));
                return 1;
            });
        }
        // v2.27.0 - the Cavalier comes back after a missed charge; the Graveur throws back who strikes it in melee
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                put(moon, "cavalier_de_bronze", a[0] + 0.5, a[1], a[2] - 20.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                CAV.clear();
            });
            CLIPS_SEEN.clear();
            HEARD.clear();
            return 20;
        });
        for (int i = 0; i < 15; i++) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    tank(p);
                    var c = all(server.getLevel(Behemoon.LEVEL), new Vec3(a[0], a[1], a[2]), 60, "cavalier_de_bronze");
                    CAV.add(c.isEmpty() ? "-" : String.format("%.0f", c.get(0).distanceTo(p)));
                    // the player sidesteps 4 blocks every 2 s (a charge to dodge)
                    p.teleportTo(p.serverLevel(), a[0] + 0.5 + (CAV.size() % 2 == 0 ? 4 : -4), a[1], a[2] + 0.5, 180.0F, 0.0F);
                });
                return 40;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> log("scarlet cavalier: distances every 2 s " + CAV + ", clips "
                    + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("cavalier")).map(e -> e.getValue().toString()).findFirst().orElse("[]")
                    + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()));
            return 1;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", a[0], a[1], a[2]));
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var g = put(moon, "graveur_des_sceaux", a[0] + 0.5, a[1], a[2] - 2.5, 0.0F);
                g.setNoAi(true);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                int thrown = 0;
                for (int i = 0; i < 12; i++) {
                    p.teleportTo(moon, a[0] + 0.5, a[1], a[2] + 0.5, 180.0F, 0.0F);
                    p.setDeltaMovement(Vec3.ZERO);
                    g.invulnerableTime = 0;
                    g.setHealth(g.getMaxHealth());
                    g.hurt(moon.damageSources().playerAttack(p), 2.0F);
                    if (p.getDeltaMovement().horizontalDistance() > 1.0) {
                        thrown++;
                    }
                }
                log("scarlet graveur struck 12 times in melee: threw the player back " + thrown + " times");
            });
            return 1;
        });
        // v2.27.0 - the Drake's nest as the world made it: the nearest by the locate search, seen from the air
        BlockPos[] nest = {null};
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                long t0 = System.nanoTime();
                var nests = dev.behemothmoon.worldgen.DrakeNests.near(moon.getSeed(), a[0], a[2], 2, 3, moon.getChunkSource().getGenerator(), moon.getChunkSource().randomState(), moon);
                log(String.format("scarlet drake nests near: %s (search %.0f ms)", nests, (System.nanoTime() - t0) / 1.0e6));
                if (!nests.isEmpty()) {
                    nest[0] = nests.get(0);
                    ServerPlayer p = sp(server);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.teleportTo(moon, nest[0].getX() + 0.5, nest[0].getY() + 20, nest[0].getZ() + 22.5, 180.0F, 38.0F);
                }
            });
            yaw = 180.0F;
            pitch = 38.0F;
            return nest[0] == null ? 1 : 300;
        });
        STEPS.add(mc2 -> nest[0] == null ? 1 : shot(mc2, "scarlet_drake_nest"));
        STEPS.add(mc2 -> {
            if (nest[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos c = nest[0];
                int logs = 0, chests = 0, remains = 0;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-12, -2, -12), c.offset(12, 6, 12))) {
                    var st = moon.getBlockState(q);
                    logs += st.is(dev.behemothmoon.registry.BehemoonBlocks.CHARRED_LOG.get()) ? 1 : 0;
                    chests += st.is(net.minecraft.world.level.block.Blocks.CHEST) ? 1 : 0;
                    remains += st.getBlock() instanceof dev.behemothmoon.block.RemainsBlock ? 1 : 0;
                }
                var d = all(moon, Vec3.atCenterOf(c), 128, "drake_de_vesh");
                log("scarlet drake nest at " + c.toShortString() + ": charred logs " + logs + ", chests " + chests + ", remains " + remains
                        + ", drakes " + d.stream().map(e -> String.format("%.0f from the nest, home %s, airborne %s", e.position().distanceTo(Vec3.atCenterOf(c)),
                        e.home == null ? "-" : e.home.toShortString(), e.airborne())).toList());
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            return 1200;
        });
        STEPS.add(mc2 -> {
            if (nest[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = all(moon, Vec3.atCenterOf(nest[0]), 160, "drake_de_vesh");
                log("scarlet drake 60 s later: " + d.stream().map(e -> String.format("%.0f from the nest, airborne %s, y+%.0f", e.position().distanceTo(Vec3.atCenterOf(nest[0])),
                        e.airborne(), e.getY() - nest[0].getY())).toList() + ", clips "
                        + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("drake")).map(e -> e.getValue().toString()).findFirst().orElse("[]"));
            });
            return 1;
        });
        STEPS.add(mc2 -> nest[0] == null ? 1 : shot(mc2, "scarlet_drake_round"));
        // the Mosasaure in the Scarlet Sea
        STEPS.add(mc2 -> {
            if (sea[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos w = sea[0];
                int depth = 0;
                while (depth < 40 && moon.getFluidState(w.below(depth + 1)).is(net.minecraft.tags.FluidTags.WATER)) {
                    depth++;
                }
                // v2.26.0 - in the same column of deep water as the tester, below it (aside, the floor may rise)
                put(moon, "mosasaure_des_gouffres", w.getX() + 0.5, w.getY() - Math.min(depth - 3, 11), w.getZ() + 0.5, 0.0F);
                ServerPlayer p = sp(server);
                tank(p);
                p.teleportTo(moon, w.getX() + 0.5, w.getY() - 2, w.getZ() + 0.5, 180.0F, 60.0F);
                log("scarlet sea depth " + depth);
            });
            HEARD.clear();
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            return 300;
        });
        STEPS.add(mc2 -> sea[0] == null ? 1 : shot(mc2, "scarlet_mosasaure"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> all(server.getLevel(Behemoon.LEVEL), Vec3.atCenterOf(sea[0]), 30, "mosasaure_des_gouffres").forEach(mo -> log(String.format(
                    "scarlet mosasaure at %.1f from the player (dy %.1f), in water %s, sees the player %s, player in water %s, target %s, clip %s", mo.distanceTo(sp(server)),
                    mo.getY() - sp(server).getY(), mo.isInWater(), mo.hasLineOfSight(sp(server)), sp(server).isInWater(),
                    mo.getTarget() == null ? "none" : mo.getTarget().getType().toShortString(), mo.clip()))));
            server.executeBlocking(() -> log("scarlet fight mosasaure: hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList()
                    + ", clips " + CLIPS_SEEN.entrySet().stream().filter(e -> e.getKey().startsWith("mosasaure")).map(e -> e.getValue().toString()).findFirst().orElse("[]")));
            listening = false;
            watchClips = false;
            log("scarlet sounds: " + HEARD);
            return 1;
        });
    }

    private static void regolith(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        Vec3 site = SITES[1];
        BlockPos[] deep = {null}, shoreAt = {null}, shallow = {null};
        server.executeBlocking(() -> {
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            server.setDifficulty(Difficulty.NORMAL, true);
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            deep[0] = sea(moon, site, 16, 60);
            shoreAt[0] = shore(moon, site);
            shallow[0] = sea(moon, shoreAt[0] != null ? Vec3.atCenterOf(shoreAt[0]) : site, 1, 2);
            log("regolith: deep water " + deep[0] + ", shore " + shoreAt[0] + ", shallow " + shallow[0]);
        });
        Vec3 view = site;
        // 1. as generated: two minutes by day around the heart of the land
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> {
            yaw = 30.0F;
            pitch = 15.0F;
            aiming = true;
            listening = true;
            return teleport(mc2, view) ? 200 : 1;
        });
        for (int k = 1; k <= 4; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> log("regolith day +" + (kk * 30) + " s: " + census(server.getLevel(Behemoon.LEVEL), view, 128)));
                return 600;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> health(server.getLevel(Behemoon.LEVEL), view));
            log("regolith sounds by day: " + HEARD);
            HEARD.clear();
            return shot(mc2, "regolith_view");
        });
        // a picture of each creature found
        for (String id : new String[]{"sautefaille_du_croissant", "loup_des_iles", "picore_lune", "retourne_galet", "meduse_lanterne",
                "voilier_des_brisants", "fusant_amethyste", "rosace_des_tombants", "fendecume", "kraken_des_profondeurs", "pelerin_du_croissant"}) {
            STEPS.add(mc2 -> {
                Vec3[] p = {null};
                float[] size = {1.0F};
                server.executeBlocking(() -> {
                    var list = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                            new net.minecraft.world.phys.AABB(view, view).inflate(128), e -> e.species().id.equals(id));
                    if (!list.isEmpty()) {
                        p[0] = list.get(0).position();
                        size[0] = Math.max(list.get(0).getBbWidth(), list.get(0).getBbHeight());
                        log("regolith " + id + " at " + BlockPos.containing(p[0]).toShortString() + " clip " + list.get(0).clip()
                                + " in " + server.getLevel(Behemoon.LEVEL).getBlockState(list.get(0).blockPosition()).getBlock());
                    }
                });
                if (p[0] == null) {
                    log("regolith: no " + id + " found by day");
                    return 1;
                }
                yaw = 0.0F;
                pitch = 25.0F;
                double d = 2.0 + size[0] * 2.2;
                return teleport(mc2, p[0].add(0, d * 0.5 + 0.8, -d)) ? 60 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, "regolith_found_" + id));
        }
        // 2. the sea: Pelerin, Fusants, Kraken, Meduses, Rosace
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                log("regolith: no deep water found");
                return 1;
            }
            BlockPos w = deep[0];
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..80]", w.getX(), w.getY(), w.getZ()));
                put(moon, "pelerin_du_croissant", w.getX() + 0.5, w.getY() - 6, w.getZ() + 0.5, 0.0F);
                for (int i = 0; i < 10; i++) {
                    put(moon, "fusant_amethyste", w.getX() + 0.5 + (i % 4) - 2, w.getY() - 3, w.getZ() - 14.5 + i / 4, 0.0F);
                }
                for (int i = 0; i < 3; i++) {
                    put(moon, "meduse_lanterne", w.getX() + 6.5 + i, w.getY() - 3, w.getZ() + 4.5, 0.0F);
                }
            });
            STEPS.add(mc2 -> {
                CLIPS_SEEN.clear();
                watchClips = true;
                return 2;
            });
            yaw = 0.0F;
            pitch = 20.0F;
            return teleport(mc2, Vec3.atCenterOf(w).add(0, 10, -24)) ? 100 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "regolith_pelerin_start"));
        for (int k = 1; k <= 6; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var pel = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(Vec3.atCenterOf(deep[0]), Vec3.atCenterOf(deep[0])).inflate(80),
                            e -> e.species().id.equals("pelerin_du_croissant"));
                    if (!pel.isEmpty()) {
                        var pp = pel.get(0);
                        if (pp.clip().equals("veille-surface") || pp.clip().equals("souffle") || pp.clip().equals("remontee")) {
                            // a school 12 blocks away when it surfaces (the first ones were left far behind)
                            for (int i = 0; i < 8; i++) {
                                put(moon, "fusant_amethyste", pp.getX() + 12 + (i % 3), pp.getY() - 1 + (i / 3) * 0.6, pp.getZ() + (i % 2), 0.0F);
                            }
                        }
                        long behind = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, pp.getBoundingBox().inflate(14),
                                e -> e.species().id.equals("fusant_amethyste")).size();
                        log("regolith pelerin +" + (kk * 15) + " s: at " + pp.blockPosition().toShortString() + " clip " + pp.clip()
                                + " wake " + (pp.wakeUntil > moon.getGameTime()) + ", fusants within 14: " + behind);
                    }
                });
                return 300;
            });
            if (k == 3 || k == 5) {
                STEPS.add(mc2 -> {
                    Vec3[] p = {null};
                    server.executeBlocking(() -> {
                        var pel = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                                new net.minecraft.world.phys.AABB(Vec3.atCenterOf(deep[0]), Vec3.atCenterOf(deep[0])).inflate(80), e -> e.species().id.equals("pelerin_du_croissant"));
                        if (!pel.isEmpty()) {
                            p[0] = pel.get(0).position();
                        }
                    });
                    if (p[0] == null) {
                        return 1;
                    }
                    yaw = 0.0F;
                    pitch = 20.0F;
                    return teleport(mc2, p[0].add(0, 9, -20)) ? 40 : 1;
                });
                STEPS.add(mc2 -> shot(mc2, "regolith_pelerin_" + kk));
            }
        }
        STEPS.add(mc2 -> {
            clipsLog("regolith clips", "pelerin_du_croissant");
            clipsLog("regolith clips", "meduse_lanterne");
            CLIPS_SEEN.forEach((k, v) -> {
                if (k.startsWith("fusant_amethyste#") && v.size() > 1) {
                    log("regolith clips " + k + ": " + v);
                }
            });
            return 1;
        });
        // the Meduse's bubble: a diver short of air beside it
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var jelly = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(Vec3.atCenterOf(deep[0]), Vec3.atCenterOf(deep[0])).inflate(40),
                        e -> e.species().id.equals("meduse_lanterne"));
                if (jelly.isEmpty()) {
                    log("regolith bubble: no jelly");
                    return;
                }
                var j = jelly.get(0);
                ServerPlayer p = sp(server);
                armoured(p);
                p.teleportTo(moon, j.getX() + 0.6, j.getY() - 1.5, j.getZ(), 0.0F, 0.0F);
                p.setAirSupply(40);
            });
            return 10;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var jelly = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(4),
                        e -> e.species().id.equals("meduse_lanterne"));
                if (jelly.isEmpty()) {
                    log("regolith bubble: the jelly drifted away");
                    return;
                }
                p.setAirSupply(40);
                int before = p.getAirSupply();
                dev.behemothmoon.creature.RegolithBrain.testBubble(jelly.get(0));
                log("regolith bubble: diver's air " + before + " -> " + p.getAirSupply() + " (eyes in water " + p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) + ")");
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setAirSupply(p.getMaxAirSupply());
            });
            return 20;
        });
        // the Kraken: a diver 6 blocks from it
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                return 1;
            }
            BlockPos w = deep[0];
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=behemothmoon:pelerin_du_croissant,x=%d,y=%d,z=%d,distance=..120]", w.getX(), w.getY(), w.getZ()));
                var k = put(moon, "kraken_des_profondeurs", w.getX() + 0.5, w.getY() - 9, w.getZ() + 7.5, 180.0F);
                ServerPlayer p = sp(server);
                armoured(p);
                p.teleportTo(moon, w.getX() + 0.5, w.getY() - 7, w.getZ() + 0.5, 0.0F, 0.0F);
                log("regolith kraken: hp " + (k == null ? "-" : Math.round(k.getHealth()) + "/" + Math.round(k.getMaxHealth())) + ", diver in water " + p.isInWater());
            });
            yaw = 0.0F;
            pitch = 10.0F;
            return 1;
        });
        for (int k = 1; k <= 4; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    var kr = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(30),
                            e -> e.species().id.equals("kraken_des_profondeurs"));
                    if (kr.isEmpty()) {
                        log("regolith kraken +" + kk + " s: none");
                        return;
                    }
                    var kraken = kr.get(0);
                    log("regolith kraken +" + kk + " s: clip " + kraken.clip() + ", target " + (kraken.getTarget() == p) + ", holds the diver "
                            + p.getUUID().equals(kraken.held) + ", distance " + String.format("%.1f", kraken.distanceTo(p)) + ", diver hp " + Math.round(p.getHealth()));
                    if (kk >= 3 && p.getUUID().equals(kraken.held)) {
                        p.attack(kraken);
                        log("regolith kraken: the diver strikes -> still held " + p.getUUID().equals(kraken.held));
                    }
                });
                return kk == 2 ? 1 : 20;
            });
            if (k == 2) {
                STEPS.add(mc2 -> shot(mc2, "regolith_kraken"));
            }
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setHealth(p.getMaxHealth());
                p.setAirSupply(p.getMaxAirSupply());
                command(server, String.format("kill @e[type=behemothmoon:kraken_des_profondeurs,x=%d,y=%d,z=%d,distance=..60]", deep[0].getX(), deep[0].getY(), deep[0].getZ()));
            });
            return 1;
        });
        // the Rosace: a little underwater cliff, a diver comes close then goes away
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                return 1;
            }
            BlockPos w = deep[0].offset(10, -6, -6);
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:lunar_stone", w.getX() + 1, w.getY() - 3, w.getZ() - 2, w.getX() + 2, w.getY() + 3, w.getZ() + 2));
                var r = put(moon, "rosace_des_tombants", w.getX() + 0.85, w.getY() - 0.2, w.getZ() + 0.5, net.minecraft.core.Direction.WEST.toYRot());
                log("regolith rosace placed, clip " + (r == null ? "-" : r.clip()));
            });
            yaw = 90.0F;
            pitch = 5.0F;
            return teleport(mc2, Vec3.atCenterOf(w).add(-9, 0.6, 0)) ? 80 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "regolith_rosace_open"));
        // v2.22.1: a diver keeping still 2.5 blocks away lets it open; touching it closes it
        STEPS.add(mc2 -> teleport(mc2, Vec3.atCenterOf(deep[0].offset(10, -6, -6)).add(-2.5, 0.6, 0)) ? 200 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var r = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp(server).getBoundingBox().inflate(6),
                        e -> e.species().id.equals("rosace_des_tombants"));
                log("regolith rosace with a still diver 2.5 blocks away for 10 s: " + (r.isEmpty() ? "none" : r.get(0).clip() + " (motion " + r.get(0).motion + ")"));
            });
            return shot(mc2, "regolith_rosace_still_diver");
        });
        STEPS.add(mc2 -> teleport(mc2, Vec3.atCenterOf(deep[0].offset(10, -6, -6)).add(-1.0, 0.6, 0)) ? 30 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var r = server.getLevel(Behemoon.LEVEL).getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp(server).getBoundingBox().inflate(6),
                        e -> e.species().id.equals("rosace_des_tombants"));
                log("regolith rosace touched by a diver: " + (r.isEmpty() ? "none" : r.get(0).clip() + " (motion " + r.get(0).motion + ")"));
            });
            return 1;
        });
        STEPS.add(mc2 -> teleport(mc2, Vec3.atCenterOf(deep[0].offset(10, -6, -6)).add(-9, 0.6, 0)) ? 40 : 1);
        STEPS.add(mc2 -> shot(mc2, "regolith_rosace_closed"));
        STEPS.add(mc2 -> 140);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> clipsLog("regolith clips", "rosace_des_tombants"));
            return shot(mc2, "regolith_rosace_reopened");
        });
        // 3. the shore: wolves, Sautefailles, Retourne-galets, Fendecume, Picore-lunes
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                log("regolith: no shore found");
                return 1;
            }
            BlockPos s0 = shoreAt[0];
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..60]", s0.getX(), s0.getY(), s0.getZ()));
                CLIPS_SEEN.clear();
                for (int i = 0; i < 2; i++) {
                    put(moon, "retourne_galet", s0.getX() + 0.5 + i, s0.getY(), s0.getZ() + 0.5, 0.0F);
                }
                java.util.function.BiFunction<Integer, Integer, double[]> at = (dx, dz) -> new double[]{s0.getX() + dx + 0.5,
                        moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s0.getX() + dx, s0.getZ() + dz), s0.getZ() + dz + 0.5};
                for (int i = 0; i < 3; i++) {
                    double[] a = at.apply(-6 + i, 6);
                    put(moon, "sautefaille_du_croissant", a[0], a[1], a[2], 0.0F);
                }
            });
            yaw = 0.0F;
            pitch = 30.0F;
            return teleport(mc2, Vec3.atCenterOf(s0).add(0, 4, -6)) ? 300 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "regolith_shore"));
        STEPS.add(mc2 -> 300);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                clipsLog("regolith clips", "retourne_galet");
                clipsLog("regolith clips", "sautefaille_du_croissant");
            });
            return 1;
        });
        // a Sautefaille fleeing a running player; then the wolves
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var herd = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(shoreAt[0]).inflate(24),
                        e -> e.species().id.equals("sautefaille_du_croissant"));
                if (herd.isEmpty()) {
                    return;
                }
                ServerPlayer p = sp(server);
                armoured(p);
                p.teleportTo(moon, herd.get(0).getX() + 3, herd.get(0).getY(), herd.get(0).getZ(), 0.0F, 0.0F);
                p.setSprinting(true);
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                sp(server).setSprinting(false);
                for (var h : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(shoreAt[0]).inflate(30),
                        e -> e.species().id.equals("sautefaille_du_croissant"))) {
                    log("regolith sautefaille after a running player: clip " + h.clip() + ", fleeing " + h.fleeing + ", distance " + String.format("%.1f", h.distanceTo(sp(server))));
                }
            });
            return 1;
        });
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos s0 = shoreAt[0];
                int y0 = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s0.getX() + 4, s0.getZ() - 4);
                put(moon, "loup_des_iles", s0.getX() + 4.5, y0, s0.getZ() - 3.5, 0.0F);
                put(moon, "loup_des_iles", s0.getX() + 5.5, y0, s0.getZ() - 4.5, 0.0F);
                ServerPlayer p = sp(server);
                armoured(p);
                p.teleportTo(moon, s0.getX() + 4.5, y0, s0.getZ() + 1.0, 180.0F, 0.0F);
                HEARD.clear();
            });
            return 80;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var wolves = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(16),
                        e -> e.species().id.equals("loup_des_iles"));
                log("regolith wolves, a player standing " + (wolves.isEmpty() ? "-" : String.format("%.1f", wolves.get(0).distanceTo(p))) + " blocks away: growl heard "
                        + HEARD.getOrDefault("behemothmoon:creature.loup_des_iles.growl", 0) + ", targets " + wolves.stream().filter(w -> w.getTarget() == p).count());
                if (!wolves.isEmpty()) {
                    p.teleportTo(moon, wolves.get(0).getX(), wolves.get(0).getY(), wolves.get(0).getZ() + 2.0, 180.0F, 0.0F);
                }
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var wolves = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(16),
                        e -> e.species().id.equals("loup_des_iles"));
                log("regolith wolves after the player stayed at 2 blocks: targets " + wolves.stream().filter(w -> w.getTarget() == p).count()
                        + ", player hp " + Math.round(p.getHealth()) + "/" + Math.round(p.getMaxHealth()));
                clipsLog("regolith clips", "loup_des_iles");
            });
            return shot(mc2, "regolith_wolves");
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setHealth(p.getMaxHealth());
                command(server, String.format("kill @e[type=behemothmoon:loup_des_iles,x=%d,y=%d,z=%d,distance=..60]", shoreAt[0].getX(), shoreAt[0].getY(), shoreAt[0].getZ()));
            });
            return 1;
        });
        // the Fendecume at its pool
        STEPS.add(mc2 -> {
            if (shallow[0] == null) {
                log("regolith: no shallow water for the Fendecume");
                return 1;
            }
            BlockPos f = shallow[0];
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                int d = 0;
                while (d < 4 && moon.getFluidState(f.below(d + 1)).is(net.minecraft.tags.FluidTags.WATER)) {
                    d++;
                }
                var fe = put(moon, "fendecume", f.getX() + 0.5, f.getY() - d, f.getZ() + 0.5, 0.0F);
                if (fe != null) {
                    fe.home = fe.blockPosition();
                }
                HEARD.clear();
                CLIPS_SEEN.clear();
            });
            yaw = 0.0F;
            pitch = 30.0F;
            return teleport(mc2, Vec3.atCenterOf(f).add(0, 5, -7)) ? 80 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "regolith_fendecume"));
        STEPS.add(mc2 -> {
            if (shallow[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var fe = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(shallow[0]).inflate(16),
                        e -> e.species().id.equals("fendecume"));
                if (fe.isEmpty()) {
                    log("regolith fendecume: gone");
                    return;
                }
                ServerPlayer p = sp(server);
                armoured(p);
                p.teleportTo(moon, fe.get(0).getX() + 3.2, fe.get(0).getY() + 0.5, fe.get(0).getZ(), 90.0F, 0.0F);
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var fe = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(shallow[0]).inflate(16),
                        e -> e.species().id.equals("fendecume"));
                log("regolith fendecume 1 s after a player came 3 blocks away: " + (fe.isEmpty() ? "-" : fe.get(0).clip()) + ", warn heard "
                        + HEARD.getOrDefault("behemothmoon:creature.fendecume.warn", 0));
            });
            return 80;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var fe = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(shallow[0]).inflate(16),
                        e -> e.species().id.equals("fendecume"));
                log("regolith fendecume after 5 s: target " + (!fe.isEmpty() && fe.get(0).getTarget() == p) + ", player hp " + Math.round(p.getHealth()) + "/"
                        + Math.round(p.getMaxHealth()));
                clipsLog("regolith clips", "fendecume");
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setHealth(p.getMaxHealth());
            });
            return shot(mc2, "regolith_fendecume_attack");
        });
        // the Picore-lunes on a crescent tree
        STEPS.add(mc2 -> {
            BlockPos[] leaf = {null};
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (int r = 0; r < 160 && leaf[0] == null; r += 4) {
                    for (int a = 0; a < 24 && leaf[0] == null; a++) {
                        int x = (int) (site.x + Math.cos(a * Math.PI / 12) * r), z = (int) (site.z + Math.sin(a * Math.PI / 12) * r);
                        moon.getChunk(x >> 4, z >> 4);
                        int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                        if (moon.getBlockState(new BlockPos(x, y - 1, z)).is(net.minecraft.tags.BlockTags.LEAVES) && moon.getBiome(new BlockPos(x, y, z)).is(Behemoon.REGOLITH_SEAS)) {
                            leaf[0] = new BlockPos(x, y, z);
                        }
                    }
                }
                if (leaf[0] == null && shoreAt[0] != null) {
                    BlockPos t0 = shoreAt[0].offset(-3, 0, 3);
                    t0 = t0.atY(moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, t0.getX(), t0.getZ()));
                    command(server, String.format("place feature behemothmoon:behemoon/crescent_tree %d %d %d", t0.getX(), t0.getY(), t0.getZ()));
                    for (int dx = -4; dx <= 4 && leaf[0] == null; dx++) {
                        for (int dz = -4; dz <= 4 && leaf[0] == null; dz++) {
                            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, t0.getX() + dx, t0.getZ() + dz);
                            if (moon.getBlockState(new BlockPos(t0.getX() + dx, y - 1, t0.getZ() + dz)).is(net.minecraft.tags.BlockTags.LEAVES)) {
                                leaf[0] = new BlockPos(t0.getX() + dx, y, t0.getZ() + dz);
                            }
                        }
                    }
                    log("regolith: a crescent tree grown at " + t0.toShortString() + ", leaves " + leaf[0]);
                }
                if (leaf[0] != null) {
                    command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..40]", leaf[0].getX(), leaf[0].getY(), leaf[0].getZ()));
                    put(moon, "picore_lune", leaf[0].getX() + 0.5, leaf[0].getY(), leaf[0].getZ() + 0.5, 0.0F);
                    put(moon, "picore_lune", leaf[0].getX() + 0.5, leaf[0].getY(), leaf[0].getZ() + 0.5, 90.0F);
                    CLIPS_SEEN.clear();
                    log("regolith picores on the leaves at " + leaf[0].toShortString());
                }
            });
            if (leaf[0] == null) {
                log("regolith: no crescent tree found");
                return 1;
            }
            setTime(mc2, BASE_DAY + 23200); // dawn: their busy time
            yaw = 0.0F;
            pitch = 25.0F;
            return teleport(mc2, Vec3.atCenterOf(leaf[0]).add(0, 5, -9)) ? 600 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "regolith_picore"));
        STEPS.add(mc2 -> 600);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> clipsLog("regolith clips", "picore_lune"));
            return 1;
        });
        // the Voiliers at dusk
        STEPS.add(mc2 -> {
            BlockPos s0 = shoreAt[0] != null ? shoreAt[0] : deep[0];
            if (s0 == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos w = sea(moon, Vec3.atCenterOf(s0), 5, 40);
                if (w == null) {
                    log("regolith: no water for the voiliers");
                    return;
                }
                CLIPS_SEEN.clear();
                for (int i = 0; i < 2; i++) {
                    put(moon, "voilier_des_brisants", w.getX() + 0.5 + i * 2, w.getY() - 3, w.getZ() + 0.5, 0.0F);
                }
                log("regolith voiliers placed at " + w.toShortString());
            });
            return setTime(mc2, BASE_DAY + 12600) + 1200;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var v : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp(server).getBoundingBox().inflate(120),
                        e -> e.species().id.equals("voilier_des_brisants"))) {
                    double s = dev.behemothmoon.creature.RegolithBrain.surface(moon, v.position());
                    log("regolith voilier at dusk: clip " + v.clip() + ", " + String.format("%.2f", Double.isNaN(s) ? -1 : s - v.getY()) + " blocks under the surface");
                }
                clipsLog("regolith clips", "voilier_des_brisants");
            });
            return 1;
        });
        // ---- v2.22.1 checks
        // the sea's food chain: a Pelerin with Meduses, Voiliers with Fusants, a Kraken with Fusants; 75 s by day
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                return 1;
            }
            setTime(mc2, BASE_DAY + 2000);
            BlockPos w = deep[0];
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..90]", w.getX(), w.getY(), w.getZ()));
                put(moon, "pelerin_du_croissant", w.getX() + 0.5, w.getY() - 6, w.getZ() + 0.5, 0.0F);
                for (int i = 0; i < 4; i++) {
                    put(moon, "meduse_lanterne", w.getX() + 0.5 + i * 2, w.getY() - 4, w.getZ() + 12.5, 0.0F);
                }
                for (int i = 0; i < 2; i++) {
                    put(moon, "voilier_des_brisants", w.getX() - 14.5 + i * 2, w.getY() - 5, w.getZ() - 10.5, 0.0F);
                }
                for (int i = 0; i < 10; i++) {
                    put(moon, "fusant_amethyste", w.getX() - 18.5 + (i % 4), w.getY() - 4, w.getZ() - 14.5 + i / 4, 0.0F);
                }
                put(moon, "kraken_des_profondeurs", w.getX() + 24.5, w.getY() - 10, w.getZ() + 0.5, 0.0F);
                for (int i = 0; i < 4; i++) {
                    put(moon, "fusant_amethyste", w.getX() + 18.5 + i, w.getY() - 6, w.getZ() + 4.5, 0.0F);
                }
                HEARD.clear();
                CLIPS_SEEN.clear();
            });
            yaw = 0.0F;
            pitch = 30.0F;
            return teleport(mc2, Vec3.atCenterOf(w).add(0, 14, -22)) ? 1 : 1;
        });
        for (int k = 1; k <= 5; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                if (deep[0] == null) {
                    return 1;
                }
                server.executeBlocking(() -> log("regolith sea +" + (kk * 15) + " s: " + census(server.getLevel(Behemoon.LEVEL), Vec3.atCenterOf(deep[0]), 60)
                        + ", eaten " + HEARD.getOrDefault("minecraft:entity.generic.eat", 0)));
                return 300;
            });
        }
        STEPS.add(mc2 -> {
            clipsLog("regolith clips", "pelerin_du_croissant");
            clipsLog("regolith clips", "kraken_des_profondeurs");
            clipsLog("regolith clips", "voilier_des_brisants");
            return shot(mc2, "regolith_sea_life");
        });
        // the island: what comes by itself in two minutes (and the thinning of the herds)
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=behemothmoon:sautefaille_du_croissant,x=%d,y=%d,z=%d,distance=..200]", shoreAt[0].getX(), shoreAt[0].getY(), shoreAt[0].getZ()));
                for (int i = 0; i < 16; i++) {
                    double x = shoreAt[0].getX() + 30.5 + (i % 4), z = shoreAt[0].getZ() + (i / 4);
                    var c = dev.behemothmoon.registry.ModCreatures.TYPES.get("sautefaille_du_croissant").get().create(moon);
                    c.moveTo(x, moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z), z, 0.0F, 0.0F);
                    c.finalizeSpawn(moon, moon.getCurrentDifficultyAt(c.blockPosition()), net.minecraft.world.entity.MobSpawnType.NATURAL, null, null);
                    moon.addFreshEntity(c);
                }
                log("regolith island: 16 Sautefailles piled up 30 blocks away (as 2.22.0 left them)");
            });
            yaw = 0.0F;
            pitch = 20.0F;
            return teleport(mc2, Vec3.atCenterOf(shoreAt[0]).add(0, 3, 0)) ? 1200 : 1;
        });
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                log("regolith island after 60 s: " + census(moon, Vec3.atCenterOf(shoreAt[0]), 64));
            });
            return 1200;
        });
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> log("regolith island after 120 s: " + census(server.getLevel(Behemoon.LEVEL), Vec3.atCenterOf(shoreAt[0]), 64)));
            return shot(mc2, "regolith_island_day");
        });
        // the wolves' hunt
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos s0 = shoreAt[0];
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..40]", s0.getX(), s0.getY(), s0.getZ()));
                java.util.function.BiFunction<Integer, Integer, Integer> y = (dx, dz) -> moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s0.getX() + dx, s0.getZ() + dz);
                put(moon, "loup_des_iles", s0.getX() - 5.5, y.apply(-6, -6), s0.getZ() - 5.5, 0.0F);
                put(moon, "loup_des_iles", s0.getX() - 6.5, y.apply(-7, -6), s0.getZ() - 5.5, 0.0F);
                put(moon, "sautefaille_du_croissant", s0.getX() + 6.5, y.apply(6, 6), s0.getZ() + 6.5, 0.0F);
                put(moon, "sautefaille_du_croissant", s0.getX() + 7.5, y.apply(7, 6), s0.getZ() + 6.5, 0.0F);
                CLIPS_SEEN.clear();
                HEARD.clear();
            });
            return 1;
        });
        for (int k = 1; k <= 4; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                if (shoreAt[0] != null) {
                    server.executeBlocking(() -> log("regolith hunt +" + (kk * 30) + " s: " + census(server.getLevel(Behemoon.LEVEL), Vec3.atCenterOf(shoreAt[0]), 40)
                            + ", " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("hurt sautefaille")).toList()));
                }
                return 600;
            });
        }
        STEPS.add(mc2 -> {
            clipsLog("regolith clips", "loup_des_iles");
            return shot(mc2, "regolith_hunt");
        });
        // the wolves chasing a player: the run
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                armoured(p);
                var wolves = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(shoreAt[0]).inflate(40),
                        e -> e.species().id.equals("loup_des_iles"));
                p.teleportTo(moon, shoreAt[0].getX() + 0.5, shoreAt[0].getY(), shoreAt[0].getZ() + 0.5, 0.0F, 0.0F);
                for (var wv : wolves) {
                    wv.setTarget(p);
                }
                CLIPS_SEEN.clear();
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var wv : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp(server).getBoundingBox().inflate(40),
                        e -> e.species().id.equals("loup_des_iles"))) {
                    log("regolith wolf after a player: clip " + wv.clip() + ", speed " + String.format("%.2f", wv.getDeltaMovement().horizontalDistance() * 20) + " b/s");
                }
                clipsLog("regolith clips", "loup_des_iles");
                ServerPlayer p = sp(server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setHealth(p.getMaxHealth());
                command(server, String.format("kill @e[type=behemothmoon:loup_des_iles,x=%d,y=%d,z=%d,distance=..60]", (int) p.getX(), (int) p.getY(), (int) p.getZ()));
            });
            return 1;
        });
        // the night on the island: the Behemoth's trio
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            yaw = 0.0F;
            pitch = 10.0F;
            teleport(mc2, Vec3.atCenterOf(shoreAt[0]).add(0, 2, 0));
            return setTime(mc2, BASE_DAY + 15000) + 1800;
        });
        STEPS.add(mc2 -> {
            if (shoreAt[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var box = new net.minecraft.world.phys.AABB(shoreAt[0]).inflate(80);
                log("regolith night on the island (90 s): stalkers " + moon.getEntities(dev.behemothmoon.registry.ModEntities.BEHEMOTH_STALKER.get(), box, e -> true).size()
                        + ", ravagers " + moon.getEntities(dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get(), box, e -> true).size());
            });
            return shot(mc2, "regolith_night");
        });
        // v2.24.0 - the luminous night at sea: the Meduses rise in glowing swarms, the Fusants under them, the Pelerin feeds
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                return 1;
            }
            yaw = 0.0F;
            pitch = 25.0F;
            teleport(mc2, Vec3.atCenterOf(deep[0]).add(0, 4, 0));
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                Vec3 o = Vec3.atCenterOf(deep[0]);
                put(moon, "pelerin_du_croissant", o.x + 14, o.y - 6, o.z + 4, 0.0F);
                for (int i = 0; i < 6; i++) {
                    put(moon, "fusant_amethyste", o.x - 6 + i, o.y - 7, o.z - 5, 0.0F);
                }
                HEARD.clear();
            });
            return setTime(mc2, BASE_DAY + 15000) + 1200;
        });
        STEPS.add(mc2 -> {
            if (deep[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                Vec3 o = Vec3.atCenterOf(deep[0]);
                var all = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(o, o).inflate(48, 30, 48), e -> e.isAlive());
                var jellies = all.stream().filter(e -> e.species().id.equals("meduse_lanterne")).toList();
                long high = jellies.stream().filter(e -> {
                    double sf = dev.behemothmoon.creature.RegolithBrain.surface(moon, e.position());
                    return !Double.isNaN(sf) && sf - e.getY() <= 3.5;
                }).count();
                long under = all.stream().filter(e -> e.species().id.equals("fusant_amethyste")
                        && jellies.stream().anyMatch(j -> j.distanceTo(e) < 4.5 && j.getY() > e.getY())).count();
                long fus = all.stream().filter(e -> e.species().id.equals("fusant_amethyste")).count();
                log("regolith luminous night (60 s): meduses " + jellies.size() + " (" + high + " within 3.5 of the surface), fusants " + fus + " (" + under
                        + " under a meduse), eaten " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("generic.eat")).map(java.util.Map.Entry::getValue).findFirst().orElse(0));
            });
            return shot(mc2, "regolith_luminous_night");
        });
        // a cave under the islands: all the Behemoth's beasts (v2.24.0)
        STEPS.add(mc2 -> {
            BlockPos[] cave = {null};
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                Vec3 c0 = shoreAt[0] != null ? Vec3.atCenterOf(shoreAt[0]) : site;
                // v2.24.1: the greatest of up to 12 caves found under the islands (Alexandre: a great cavern stayed empty)
                java.util.List<BlockPos> found = new java.util.ArrayList<>();
                for (int r = 0; r < 160 && found.size() < 12; r += 4) {
                    for (int a = 0; a < 16 && found.size() < 12; a += 4) {
                        int x = (int) (c0.x + Math.cos(a * Math.PI / 8) * r), z = (int) (c0.z + Math.sin(a * Math.PI / 8) * r);
                        int top = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        if (!moon.getBiome(new BlockPos(x, top, z)).is(Behemoon.REGOLITH_SEAS) || !moon.getFluidState(new BlockPos(x, top - 1, z)).isEmpty()) {
                            continue;
                        }
                        for (int y = top - 10; y > -50; y--) {
                            BlockPos q = new BlockPos(x, y, z);
                            if (moon.getBlockState(q).isAir() && moon.getBlockState(q.above()).isAir() && moon.getBlockState(q.below()).isSolidRender(moon, q.below())
                                    && moon.getFluidState(q).isEmpty()) {
                                found.add(q);
                                break;
                            }
                        }
                    }
                }
                int best = -1;
                ServerPlayer p0 = sp(server);
                for (BlockPos f : found) {
                    p0.teleportTo(moon, f.getX() + 0.5, f.getY(), f.getZ() + 0.5, 0.0F, 0.0F);
                    int n = dev.behemothmoon.world.RegolithLife.caveFloorsCount(moon, p0);
                    if (n > best) {
                        best = n;
                        cave[0] = f;
                    }
                }
                log("regolith cave under an island: " + cave[0] + " (the greatest of " + found.size() + ", " + best + " floors 12-40 blocks off)");
            });
            if (cave[0] == null) {
                return 1;
            }
            setTime(mc2, BASE_DAY + 2000);
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                // a survivor that the beasts can come for, but cannot hurt (Resistance V)
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 3000, 4, false, false));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 3000, 0, false, false));
                p.teleportTo(server.getLevel(Behemoon.LEVEL), cave[0].getX() + 0.5, cave[0].getY(), cave[0].getZ() + 0.5, 0.0F, 0.0F);
                log("regolith cave: reachable floors 12-40 blocks off " + dev.behemothmoon.world.RegolithLife.caveFloorsCount(server.getLevel(Behemoon.LEVEL), p));
            });
            return 900;
        });
        for (int k = 1; k <= 2; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    var box = p.getBoundingBox().inflate(48);
                    java.util.Map<String, Integer> n = new java.util.TreeMap<>();
                    int targeting = 0;
                    for (var e : moon.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box, e -> e.isAlive() && e.getType().getDescriptionId().contains("behemoth_"))) {
                        n.merge(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).getPath(), 1, Integer::sum);
                        if (e.getTarget() == p) {
                            targeting++;
                        }
                    }
                    log("regolith cave (" + (kk * 45) + " s, day): " + n + ", " + targeting + " after the player, player at y " + (int) p.getY()
                            + ", hurt " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt by behemoth_")).map(e -> e.getKey().trim() + "=" + e.getValue()).toList());
                });
                return kk == 1 ? 900 : 1;
            });
        }
        STEPS.add(mc2 -> shot(mc2, "regolith_cave_beasts"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE));
            return 1;
        });
        STEPS.add(mc2 -> {
            watchClips = false;
            listening = false;
            log("regolith sounds: " + HEARD);
            return 1;
        });
    }

    // ------------------------------------------------------------------ test branch: Khar'Zuul

    private static dev.behemothmoon.kharzuul.KharZuul zuul;

    private static dev.behemothmoon.kharzuul.KharZuul zuulClient(Minecraft mc) {
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof dev.behemothmoon.kharzuul.KharZuul k) {
                return k;
            }
        }
        return null;
    }

    private static int zuulRepond(Minecraft mc, String noeud, int choix) {
        var k = zuulClient(mc);
        log("trone: " + noeud + " -> " + choix + ", ecran " + (mc.screen == null ? "aucun" : mc.screen.getClass().getSimpleName()) + ", clip " + (k == null ? "?" : k.clip()));
        if (k != null) {
            dev.behemothmoon.kharzuul.Audience.envoyer(k.getId(), noeud, choix);
        }
        return 5;
    }

    /** His stone in the ground, the way there with the son's compass, what is said, the star, the rise, the throne that falls. */
    private static void kharzuulTrone(Minecraft mc, MinecraftServer server, Vec3 c, int bx, int y, int bz) {
        java.util.function.BiConsumer<Vec3, float[]> aller = (p, r) -> STEPS.add(mc2 -> {
            yaw = r[0];
            pitch = r[1];
            aiming = r[2] > 0;
            return teleport(mc2, p) ? (int) r[3] : 1;
        });
        aller.accept(c.add(0, 1.0, -30), new float[]{0, -4, 1, 20});
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> server.getLevel(Behemoon.LEVEL).setBlockAndUpdate(new BlockPos(bx, y, bz), dev.behemothmoon.registry.ModBlocks.VEILLE_KHAR_ZUUL.get().defaultBlockState()
                    .setValue(dev.behemothmoon.block.VeilleBlock.FACING, net.minecraft.core.Direction.NORTH)));
            command(server, "give @p behemothmoon:boussole_du_fils");
            return 140;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.getInventory().selected = 0;
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.boussole.Boussole.OBJET.get()));
                var r = dev.behemothmoon.boussole.Boussole.OBJET.get().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("boussole: " + r.getResult() + " " + p.getMainHandItem().getTag());
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            var k = zuulClient(mc2);
            log("trone: roi " + (k == null ? "ABSENT" : k.position() + " assis " + k.assis() + " trone " + k.trone() + " clip " + k.clip()) + ", cap " + dev.behemothmoon.client.CapHud.cap());
            mc2.options.hideGui = false;
            return 6;
        });
        STEPS.add(mc2 -> shot(mc2, "kz_trone_01_boussole"));
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            return 2;
        });
        aller.accept(c.add(-7.5, 0.4, -10.5), new float[]{-35.5F, -14, 1, 24});
        STEPS.add(mc2 -> shot(mc2, "kz_trone_02_statue"));
        aller.accept(c.add(0, 0.02, -8.2), new float[]{0, -30, 1, 10});
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                armoured(sp(server));
                sp(server).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            command(server, "effect give @a minecraft:resistance infinite 4 true");
            aiming = false;
            keepScreen = true;
            var k = zuulClient(mc2);
            if (k != null) {
                // (the way a click on a step goes: the part speaks for itself)
                k.getParts()[0].interact(mc2.player, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            return 46;
        });
        STEPS.add(mc2 -> shot(mc2, "kz_trone_03_il_s_eveille"));
        STEPS.add(mc2 -> 50);
        STEPS.add(mc2 -> {
            if (mc2.screen instanceof dev.behemothmoon.client.AudienceEcran e) {
                e.toutDire(1);
            }
            return 3;
        });
        STEPS.add(mc2 -> shot(mc2, "kz_trone_04_premiers_mots"));
        String[][] suite = {{"ouvre", "2", "30"}, {"r_silence", "0", "44"}, {"monde_1", "0", "30"}, {"monde_2", "1", "30"}, {"r_coeur", "0", "20"}, {"offre_1", "0", "20"}, {"offre_2", "0", "70"}, {"menace_1", "0", "30"}};
        for (int i = 0; i < suite.length; i++) {
            String[] q = suite[i];
            int n = i;
            STEPS.add(mc2 -> zuulRepond(mc2, q[0], Integer.parseInt(q[1])));
            STEPS.add(mc2 -> Integer.parseInt(q[2]));
            if (n == 1 || n == 2 || n == 6 || n == 7) {
                STEPS.add(mc2 -> {
                    if (mc2.screen instanceof dev.behemothmoon.client.AudienceEcran e) {
                        e.toutDire(0);
                    }
                    return 3;
                });
                STEPS.add(mc2 -> shot(mc2, "kz_trone_0" + (n == 1 ? "5_ce_qui_reste" : n == 2 ? "6_son_frere" : n == 6 ? "7_menace" : "8_dernier_choix")));
            }
        }
        STEPS.add(mc2 -> zuulRepond(mc2, "menace_2", 0));
        STEPS.add(mc2 -> 70);
        STEPS.add(mc2 -> zuulRepond(mc2, "debout", 0));
        // from the side, to see him rise
        int[][] leve = {{24, 1}, {38, 2}, {43, 3}, {110, 4}, {170, 5}, {222, 6}, {254, 7}, {268, 8}, {300, 9}};
        int[] depart = {0};
        STEPS.add(mc2 -> {
            depart[0] = 0;
            keepScreen = false;
            aiming = true;
            yaw = -30;
            pitch = -13;
            server.executeBlocking(() -> sp(server).connection.teleport(c.x - 6.4, c.y, c.z - 11.5, -30, -13));
            return 1;
        });
        for (int[] q : leve) {
            STEPS.add(mc2 -> {
                var k = zuulClient(mc2);
                int u = k == null ? 9999 : (int) mc2.level.getGameTime() - k.clipStart();
                if (k != null && (q[1] <= 7 ? k.clip().endsWith("trone_leve") && u < q[0] : depart[0]++ < (q[1] == 8 ? 8 : 40))) {
                    index--; // (not yet: the same step again)
                    polling = true;
                    mc2.options.hideGui = q[1] < 9; // (his name, on the last one)
                    return 1;
                }
                log("trone: " + (k == null ? "ABSENT" : k.clip() + " a " + u + " trone " + k.trone() + " en " + k.position()));
                return shot(mc2, "kz_trone_1" + q[1] + "_leve_" + q[0]);
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                moon.setBlockAndUpdate(new BlockPos(bx, y, bz), net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                moon.getEntitiesOfClass(dev.behemothmoon.kharzuul.KharZuul.class, new net.minecraft.world.phys.AABB(new BlockPos(bx, y, bz)).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
                sp(server).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
            mc2.options.hideGui = true;
            return 20;
        });
    }

    /** The boss in the real game: his poses at the instant of each blow, then his attacks for good against the tester. */
    private static void kharzuul(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        int y = 250;
        int bx = (int) Math.floor(SITES[2].x), bz = (int) Math.floor(SITES[2].z);
        Vec3 c = new Vec3(bx + 0.5, y + 1, bz + 0.5);
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 13500));
        yaw = 0.0F;
        pitch = 0.0F;
        aiming = true;
        STEPS.add(mc2 -> teleport(mc2, c.add(0, 4, -20)) ? 200 : 1);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (BlockPos p : BlockPos.betweenClosed(bx - 40, y, bz - 40, bx + 40, y, bz + 40)) {
                    int dx = p.getX() - bx, dz = p.getZ() - bz;
                    if (dx * dx + dz * dz < 40 * 40) {
                        moon.setBlock(p, ((dx + 400) / 4 + (dz + 400) / 4) % 2 == 0 ? net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
                    }
                }
                server.setDifficulty(Difficulty.HARD, true);
            });
            return 40;
        });
        kharzuulTrone(mc, server, c, bx, y, bz);
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                zuul = (dev.behemothmoon.kharzuul.KharZuul) dev.behemothmoon.registry.ModCreatures.TYPES.get("khar_zuul").get().create(moon);
                zuul.moveTo(c.x, c.y, c.z, 180, 0);
                zuul.setYRot(180);
                zuul.yBodyRot = 180;
                zuul.yHeadRot = 180;
                moon.addFreshEntity(zuul);
                zuul.poser(0, "garde");
            });
            return 140;
        });
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 3500)); // (in the middle of the day: that is where fire is hard to see)
        Object[][] poses = {{0, "garde", 1.5, 14.0}, {0, "poing_de_faille", 0.95, 14.0}, {0, "ruee", 0.8, 15.0}, {0, "ruee", 1.3, 14.0}, {0, "rafale", 1.4, 14.0}, {0, "parade", 0.5, 13.0}, {0, "repousse", 0.55, 13.0}, {0, "boules", 0.5, 14.0}, {0, "eclairs", 0.85, 15.0}, {0, "bond", 0.6, 17.0},
                {0, "eveil_1", 2.0, 15.0}, {0, "eveil_1", 3.4, 16.0}, {0, "eveil_2", 4.3, 18.0}, {0, "estoc_du_conquerant", 0.95, 16.0}, {0, "chute", 4.5, 14.0}, {0, "chute", 7.5, 20.0}, {0, "chute", 9.8, 22.0}, {1, "renaissance", 1.5, 26.0}, {1, "renaissance", 3.2, 30.0}, {1, "renaissance", 5.0, 34.0}, {1, "renaissance", 6.4, 36.0}, {2, "renaissance_fin", 1.6, 34.0},
                {2, "garde", 2.5, 24.0}, {2, "garde", 4.0, 44.0}, {2, "eveil_1", 2.9, 38.0}, {2, "eveil_1", 3.5, 38.0}, {2, "eveil_2", 4.6, 38.0}, {2, "vol", 1.0, 34.0}, {2, "vol_leve", 1.0, 30.0}, {2, "vol_jette", 0.5, 28.0}, {2, "vol_balaie", 1.8, 34.0}, {2, "atterrit", 0.55, 28.0}, {2, "claque", 1.05, 24.0}, {2, "lame", 3.4, 34.0}, {2, "appel", 2.0, 36.0}, {2, "marteau", 0.9, 38.0}, {2, "marteau", 3.6, 38.0}, {2, "marteau", 4.45, 34.0}, {2, "garde_blesse", 1.5, 26.0}, {2, "flechit", 2.4, 26.0}};
        for (Object[] p : poses) {
            int v = (Integer) p[0];
            double t = (Double) p[2], d = (Double) p[3];
            STEPS.add(mc2 -> {
                yaw = -28.0F;
                pitch = (float) -Math.toDegrees(Math.atan2((v == 0 ? 4.6 : 13.5) - 2.6, d));
                aiming = true;
                return teleport(mc2, c.add(-d * 0.47, 1.0, -d * 0.883)) ? 12 : 1;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    zuul.moveTo(c.x, c.y, c.z, 180, 0);
                    zuul.yBodyRot = 180;
                    zuul.poser(v, (String) p[1]);
                });
                return (int) Math.round(t * 20) + 2;
            });
            STEPS.add(mc2 -> shot(mc2, "kz_" + v + "_" + p[1] + "_" + Math.round(t * 100)));
        }
        // for good: the tester stands in the ring, in survival, too tough to die
        STEPS.add(mc2 -> {
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            command(server, "kill @e[type=!player,type=!behemothmoon:khar_zuul]");
            command(server, "gamemode survival @a");
            command(server, "effect give @a minecraft:resistance infinite 4 true");
            command(server, "effect give @a minecraft:regeneration infinite 4 true");
            command(server, "item replace entity @p armor.chest with minecraft:netherite_chestplate{Enchantments:[{id:\"minecraft:protection\",lvl:4s}]}");
            command(server, "item replace entity @p armor.legs with minecraft:netherite_leggings");
            return 10;
        });
        Object[][] attaques = {{1, 1, "RUEE", 18.0, new int[]{14, 18, 28}}, {1, 1, "RAFALE", 18.0, new int[]{20, 44}}, {1, 1, "BOULES", 18.0, new int[]{16, 26, 36}}, {1, 2, "ECLAIRS", 16.0, new int[]{22, 34}}, {1, 1, "TRAITS", 18.0, new int[]{34}}, {1, 2, "RELEVE", 14.0, new int[]{36, 60}}, {1, 3, "OMBRES", 14.0, new int[]{34, 60}}, {1, 3, "VEINES", 12.0, new int[]{16, 30}}, {1, 3, "ONDE", 14.0, new int[]{40, 74}},
                {2, 1, "METEORITES", 22.0, new int[]{32, 46, 64}}, {2, 1, "SAUT", 24.0, new int[]{22, 32}}, {2, 2, "FOUDRE", 22.0, new int[]{26, 36, 50}}, {2, 2, "PORTAILS", 24.0, new int[]{20, 28}}, {2, 2, "LAME", 28.0, new int[]{38, 64}}, {2, 2, "ENVOL", 26.0, new int[]{24, 60, 80, 100, 130, 160, 200, 240, 280, 330, 380}}, {2, 3, "ENVOL", 26.0, new int[]{70, 95, 120, 150, 190, 230}},
                {2, 1, "MARTEAU", 30.0, new int[]{14, 48, 74, 88, 94, 102, 120}}, {2, 3, "AILES", 36.0, new int[]{54, 80, 100, 130, 170, 210}}, {2, 3, "DEDOUBLEMENT", 26.0, new int[]{16, 26}}, {2, 3, "RAYON", 26.0, new int[]{40, 72, 100}}, {2, 3, "ANEANTISSEMENT", 24.0, new int[]{30, 66, 100}}};
        for (Object[] a : attaques) {
            double d = (Double) a[3];
            STEPS.add(mc2 -> {
                yaw = 0.0F;
                pitch = (Integer) a[0] == 1 ? -9.0F : -23.0F;
                aiming = true;
                return teleport(mc2, c.add(0, 0.1, -d)) ? 14 : 1;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    zuul.moveTo(c.x, c.y, c.z, 180, 0);
                    zuul.yBodyRot = 180;
                    zuul.sauter((Integer) a[0], (Integer) a[1]);
                    zuul.provoquer(p);
                    zuul.ordonner((String) a[2]);
                });
                return 0;
            });
            int avant = 0;
            for (int t : (int[]) a[4]) {
                int attente = t - avant;
                avant = t + 6;
                STEPS.add(mc2 -> attente);
                STEPS.add(mc2 -> shot(mc2, "kz_vrai_" + a[2] + (a[2].equals("AILES") ? a[1] : "") + "_" + t));
            }
            STEPS.add(mc2 -> {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                // (on the server's own thread: killing from this one broke its lists)
                server.executeBlocking(() -> {
                    command(server, "kill @e[type=!player,type=!behemothmoon:khar_zuul]");
                    command(server, "kill @e[type=behemothmoon:legionnaire_de_ligne]");
                    command(server, "kill @e[type=behemothmoon:briseur_ecarlate]");
                    command(server, "kill @e[type=behemothmoon:ombre_khar_zuul]");
                    command(server, "kill @e[type=behemothmoon:drake_de_vesh]");
                    command(server, "kill @e[type=behemothmoon:molosse_de_garde_de_korvath]");
                });
                log("scene: " + dev.behemothmoon.client.fx.KharZuulScene.etat());
                return 10;
            });
        }
        kharzuulAdieu(mc, server, c);
    }

    /** He is beaten: the knee, his words, the hole that becomes a door, his last look, and the door that closes. */
    private static void kharzuulAdieu(Minecraft mc, MinecraftServer server, Vec3 c) {
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = -20.0F;
            aiming = true;
            return teleport(mc2, c.add(0, 0.1, -20)) ? 14 : 1;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                zuul.moveTo(c.x, c.y, c.z, 180, 0);
                zuul.yBodyRot = 180;
                zuul.sauter(2, 3);
                zuul.provoquer(sp(server));
            });
            return 90; // (his name leaves the screen)
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                zuul.moveTo(c.x, c.y, c.z, 180, 0);
                zuul.yBodyRot = 180;
                sp(server).connection.teleport(c.x, c.y + 0.1, c.z - 20, 0, -18);
                zuul.hurt(zuul.damageSources().genericKill(), Float.MAX_VALUE);
            });
            return 4;
        });
        // seconds, x, y, z of the eye, yaw, pitch, with his words on screen
        double[][] vues = {{3.6, 0, 0.1, -20, 0, -18, 1}, {7.0, 0, 0.1, -20, 0, -24, 0}, {8.05, 0, 0.1, -20, 0, -20, 0}, {9.9, 0, 0.1, -20, 0, -20, 1}, {14.6, 0, 0.1, -20, 0, -20, 1}, {17.0, -13, 0.1, -15, -34, -18, 0}, {20.0, -13, 0.1, -15, -34, -18, 0}, {22.2, 0, 0.1, -13, 0, -22, 0}, {25.6, 0, 0.1, -13, 0, -22, 1},
                {27.6, -10, 0.1, -19, -28, -28, 1}, {28.12, -10, 0.1, -19, -28, -34, 0}, {28.8, -10, 0.1, -19, -28, -34, 0}, {30.2, -10, 0.1, -19, -28, -34, 0},
                {33.6, -15, 0.1, -3, -48, -18, 0}, {34.4, -15, 0.1, -3, -48, -18, 0}, {35.2, -15, 0.1, -3, -48, -18, 0}, {36.2, 0, 0.1, -12, 0, -14, 0}, {36.75, 0, 0.1, -12, 0, -14, 0}};
        for (double[] q : vues) {
            STEPS.add(mc2 -> {
                yaw = (float) q[4];
                pitch = (float) q[5];
                server.executeBlocking(() -> sp(server).connection.teleport(c.x + q[1], c.y + q[2], c.z + q[3], (float) q[4], (float) q[5]));
                return 1;
            });
            STEPS.add(mc2 -> {
                var k = zuulClient(mc2);
                if (k != null && k.adieuDepuis(0) < q[0]) {
                    index--; // (not yet: the same step again)
                    polling = true;
                    mc2.options.hideGui = q[6] < 0.5;
                    return 1;
                }
                log("adieu: musique [" + KharZuulMusique.joue() + "] " + (k == null ? "ABSENT" : k.clip() + " a " + k.adieuDepuis(0) + " en " + k.position() + " porte " + k.porte() + " cap " + k.yBodyRot));
                return shot(mc2, "kz_adieu_" + Math.round(q[0] * 100));
            });
        }
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            return 60;
        });
        STEPS.add(mc2 -> {
            log("adieu: apres la porte, " + (zuulClient(mc2) == null ? "plus personne" : "ENCORE LA") + ", musique [" + KharZuulMusique.joue() + "]");
            return 1;
        });
        kharzuulStatue(mc, server, c);
        kharzuulJoueur(mc, server);
    }

    /** What he leaves: on the ground, then set down like a player sets it. */
    private static void kharzuulStatue(Minecraft mc, MinecraftServer server, Vec3 c) {
        double[][] vues = {{0, 0.1, -9.5, 0, -14, 18000}, {-7.5, 0.1, -6.5, -48, -14, 18000}, {-7.5, 0.1, -6.5, -48, -14, 6000}, {0, 0.1, -5.0, 0, -34, 6000}, {9, 2.5, 5.5, 128, -4, 6000}, {-15, 0.1, -13, -49, -8, 6000}};
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var objet = dev.behemothmoon.registry.ModItems.STATUE_KHAR_ZUUL.get();
                log("statues au sol: " + moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(BlockPos.containing(c)).inflate(40), x -> x.getItem().is(objet)).size());
                ServerPlayer p = sp(server);
                p.connection.teleport(c.x, c.y + 0.1, c.z - 9.5, 0, 20);
                p.setYRot(0);
                net.minecraft.world.item.ItemStack avant = p.getMainHandItem().copy();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(objet));
                BlockPos sol = BlockPos.containing(c).below();
                var r = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(sol.above()), net.minecraft.core.Direction.UP, sol, false)));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, avant);
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(sol.offset(-5, 0, -5), sol.offset(5, 10, 7))) {
                    n += moon.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.STATUE_KHAR_ZUUL.get()) ? 1 : 0;
                }
                log("statue posee: " + r + ", " + n + " blocs");
            });
            return 30;
        });
        for (int i = 0; i < vues.length; i++) {
            double[] q = vues[i];
            int no = i;
            STEPS.add(mc2 -> {
                yaw = (float) q[3];
                pitch = (float) q[4];
                setTime(mc2, BASE_DAY + (long) q[5]);
                server.executeBlocking(() -> sp(server).connection.teleport(c.x + q[0], c.y + q[1], c.z + q[2], (float) q[3], (float) q[4]));
                return 24;
            });
            STEPS.add(mc2 -> shot(mc2, "kz_statue_" + no));
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos sol = BlockPos.containing(c).below();
                for (BlockPos q : BlockPos.betweenClosed(sol.offset(-5, 3, -5), sol.offset(5, 10, 7))) {
                    if (moon.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.STATUE_KHAR_ZUUL.get())) {
                        moon.destroyBlock(q.immutable(), true);
                        break;
                    }
                }
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(sol.offset(-5, 0, -5), sol.offset(5, 10, 7))) {
                    n += moon.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.STATUE_KHAR_ZUUL.get()) ? 1 : 0;
                }
                log("statue cassee: il reste " + n + " blocs");
            });
            return setTime(mc2, BASE_DAY + 13500);
        });
    }

    /** The whole test as a player makes it: /behemothmoon kharzuul arene, then phase 4, then trone. */
    private static void kharzuulJoueur(Minecraft mc, MinecraftServer server) {
        String[][] ordres = {{"arene", "test_arene"}, {"phase 1", "test_phase_1"}, {"phase 3", "test_phase_3"}, {"phase 4", "test_phase_4"}, {"phase 6", "test_phase_6"}, {"trone", "test_trone"}};
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 0.0F;
            Vec3 p = mc2.player == null ? Vec3.ZERO : mc2.player.position();
            return teleport(mc2, new Vec3(p.x + 260, 150, p.z)) ? 200 : 1; // (away from the high floor of the other pictures)
        });
        STEPS.add(mc2 -> {
            command(server, "effect give @a minecraft:resistance 600 4 true");
            command(server, "effect give @a minecraft:instant_health 1 10 true");
            return 5;
        });
        for (String[] o : ordres) {
            STEPS.add(mc2 -> {
                mc2.options.hideGui = false;
                server.executeBlocking(() -> server.getCommands().performPrefixedCommand(sp(server).createCommandSourceStack().withPermission(4), "behemothmoon kharzuul " + o[0]));
                return o[0].startsWith("phase") ? 70 : 220;
            });
            STEPS.add(mc2 -> {
                var k = zuulClient(mc2);
                if (k != null && mc2.player != null) {
                    Vec3 d = k.position().add(0, o[0].startsWith("phase") ? 9 : 4, 0).subtract(mc2.player.getEyePosition());
                    yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                    pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
                    server.executeBlocking(() -> sp(server).connection.teleport(sp(server).getX(), sp(server).getY(), sp(server).getZ(), yaw, pitch));
                }
                log("essai " + o[0] + ": " + (k == null ? "ABSENT" : k.etat() + " clip " + k.clip() + " assis " + k.assis() + " a " + String.format("%.1f", k.distanceTo(mc2.player)) + " blocs") + ", musique [" + KharZuulMusique.joue() + "]");
                return 6;
            });
            STEPS.add(mc2 -> shot(mc2, "kz_" + o[1]));
        }
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                moon.getEntitiesOfClass(dev.behemothmoon.kharzuul.KharZuul.class, new net.minecraft.world.phys.AABB(sp(server).blockPosition()).inflate(200)).forEach(net.minecraft.world.entity.Entity::discard);
            });
            return 20;
        });
    }

    // ------------------------------------------------------------------ v2.17.0: the bestiary's creatures (GLB pipeline)

    /**
     * Each creature of the bestiary on a stage in the Vale, still (NoAI), facing the camera: one shot per clip at
     * the middle of the clip, then a profile view - the authentic check of the GLB pipeline (size, orientation,
     * textures, emissive pass, skinning).
     */
    private static void creatures(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        BlockPos[] stage = new BlockPos[1];
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            int bx = (int) Math.floor(SITES[0].x), bz = (int) Math.floor(SITES[0].z);
            moon.getChunk(bx >> 4, bz >> 4);
            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            stage[0] = new BlockPos(bx, y, bz);
            command(server, String.format("fill %d %d %d %d %d %d behemothmoon:polished_lunar_stone", bx - 14, y - 1, bz - 22, bx + 14, y - 1, bz + 14));
            command(server, String.format("fill %d %d %d %d %d %d air", bx - 14, y, bz - 22, bx + 14, y + 16, bz + 14));
        });
        BlockPos st = stage[0];
        double cx = st.getX() + 0.5, cz = st.getZ() + 0.5;
        int y = st.getY();
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 6000));
        java.util.List<String[]> shown = new java.util.ArrayList<>(); // {entity id, species (variant) id, summon NBT}
        String only = System.getProperty("behemothmoon.skyshots.only", "");
        for (String id : dev.behemothmoon.registry.ModCreatures.TYPES.keySet()) {
            if (!only.isEmpty() && !java.util.Arrays.asList(only.split("[,+]")).contains(id)) {
                continue;
            }
            dev.behemothmoon.creature.CreatureSpecies b = dev.behemothmoon.creature.CreatureSpecies.get(id);
            if (b.variants.isEmpty()) {
                shown.add(new String[]{id, id, ""});
            } else {
                for (String v : b.variants) {
                    shown.add(new String[]{id, v, ",Variant:\"" + v + "\""});
                }
            }
        }
        for (String[] entry : shown) {
            String id = entry[0];
            String shot = entry[1];
            String extra = entry[2];
            dev.behemothmoon.creature.CreatureSpecies s = dev.behemothmoon.creature.CreatureSpecies.get(entry[1]);
            double d = Math.max(1.6, Math.max(s.height, s.width) * 2.2 + 0.8);
            Vec3 front = new Vec3(cx, y + Math.max(0.1, s.height * 0.35), cz - d);
            Vec3 side = new Vec3(cx - d, y + Math.max(0.1, s.height * 0.35), cz);
            STEPS.add(mc2 -> {
                command(server, "kill @e[type=!player,distance=..40,x=" + cx + ",y=" + y + ",z=" + cz + "]");
                command(server, String.format("summon behemothmoon:%s %.2f %d %.2f {NoAI:1b,Rotation:[180f,0f],PersistenceRequired:1b%s}", id, cx, y, cz, extra));
                yaw = 0.0F;
                pitch = 8.0F;
                aiming = true;
                return 0;
            });
            STEPS.add(mc2 -> teleport(mc2, front) ? 200 : 1);
            for (var clip : s.clips.entrySet()) {
                String name = clip.getKey();
                int half = Math.max(4, Math.round(clip.getValue() * 10.0F));
                STEPS.add(mc2 -> {
                    command(server, String.format("execute positioned %.2f %d %.2f run behemothmoon creature play \"%s\"", cx, y, cz, name));
                    return half;
                });
                STEPS.add(mc2 -> shot(mc2, "creature_" + shot + "_" + name.replace('.', '_')));
            }
            STEPS.add(mc2 -> {
                command(server, String.format("execute positioned %.2f %d %.2f run behemothmoon creature play \"%s\"", cx, y, cz, s.idle));
                yaw = -90.0F;
                pitch = 8.0F;
                return 0;
            });
            STEPS.add(mc2 -> teleport(mc2, side) ? 60 : 1);
            STEPS.add(mc2 -> shot(mc2, "creature_" + shot + "_profile"));
        }
    }

    // ------------------------------------------------------------------ v2.18.0: the creatures living in their habitat

    /**
     * A corner of the Vale arranged for each species (meadow, pond with shallows and fronds, a jade tree, a stone
     * gallery), the creatures summoned with their AI on, then shots over time from several cameras: the herd grazing
     * and following, the fish schooling under the surface, the Echassier wading, the Plieurs on the canopy, the
     * Oriflammes in the air, the Sonde-roches against the wall, the Dragon at home; then the night.
     */
    // ------------------------------------------------------------------ v2.20.0: living in the Vale

    /**
     * A garden of the Vale: every crop at every age (barley, turnip, trellis bean against a fence, lantern melon with its
     * fruit), the frond's four ages in a pool, an echo beacon lit and unlit; day and night shots. Then the Plastron
     * d'Envol de jade: worn on the ground, then gliding (wings open), seen from behind and the side; and the speed: the
     * same glide (same start, same pitch, no input, 40 ticks) with elytra and with the chestplate, distances logged.
     */
    // ------------------------------------------------------------------ v2.21.0: the Vale as it is generated

    /** Sounds heard by the client during the census (id -> count). */
    static final java.util.Map<String, Integer> HEARD = new java.util.concurrent.ConcurrentSkipListMap<>();
    static volatile boolean listening;

    /** The sounds the world plays (the CI's client has no sound device: the server side is counted). */
    @SubscribeEvent
    public static void onSound(net.minecraftforge.event.PlayLevelSoundEvent event) {
        if (listening && event.getSound() != null) {
            String id = event.getSound().get().getLocation().toString();
            HEARD.merge(id, 1, Integer::sum);
            if (id.endsWith("generic.splash") || id.endsWith("generic.swim")) {
                String who = "position";
                if (event instanceof net.minecraftforge.event.PlayLevelSoundEvent.AtEntity at && at.getEntity() != null) {
                    who = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(at.getEntity().getType()));
                } else if (event instanceof net.minecraftforge.event.PlayLevelSoundEvent.AtPosition at) {
                    // the entity standing there (the splash is played at its feet)
                    Vec3 p = at.getPosition();
                    var near = event.getLevel().getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(p, p).inflate(1.5), e -> true);
                    if (!near.isEmpty()) {
                        var e = near.get(0);
                        who = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()))
                                + (e instanceof dev.behemothmoon.creature.BehemoonCreature c ? "/" + c.species().id : "")
                                + (e instanceof net.minecraft.world.entity.item.ItemEntity it ? "/" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it.getItem().getItem())
                                + " age " + (it.getAge() / 200 * 10) + "s" : "")
                                + (event.getLevel().isClientSide() ? " (client)" : " (server)");
                    }
                }
                HEARD.merge("  " + id.substring(id.lastIndexOf('.') + 1) + " by " + who + " in " + event.getLevel().dimension().location(), 1, Integer::sum);
            }
        }
    }

    /** What hurts the creatures during the census (species and cause). */
    @SubscribeEvent
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (listening && event.getEntity() instanceof dev.behemothmoon.creature.BehemoonCreature c && !c.level().isClientSide) {
            HEARD.merge("  hurt " + c.species().id + " by " + event.getSource().getMsgId(), 1, Integer::sum);
        }
        // v2.22.0 - who hurts the tester (the Regolithe's fights)
        if (listening && event.getEntity() instanceof net.minecraft.world.entity.player.Player && !event.getEntity().level().isClientSide
                && event.getSource().getEntity() instanceof net.minecraft.world.entity.Mob attacker && !(attacker instanceof dev.behemothmoon.creature.BehemoonCreature)
                && net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(attacker.getType()).getPath().startsWith("behemoth_")) {
            // v2.24.0: the Behemoth's beasts too
            HEARD.merge("  player hurt by " + net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(attacker.getType()).getPath(), 1, Integer::sum);
        }
        if (listening && event.getEntity() instanceof net.minecraft.world.entity.player.Player && !event.getEntity().level().isClientSide
                && event.getSource().getEntity() instanceof dev.behemothmoon.creature.BehemoonCreature c) {
            HEARD.merge("  player hurt by " + c.species().id + String.format(" (%.1f)", event.getAmount()), 1, Integer::sum);
        }
    }

    private static String census(ServerLevel moon, Vec3 at, double r) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        for (dev.behemothmoon.creature.BehemoonCreature c : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(r))) {
            n.merge(c.species().id, 1, Integer::sum);
        }
        return n.toString();
    }

    private static void health(ServerLevel moon, Vec3 at) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (net.minecraft.world.entity.Mob c : moon.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(96))) {
            String id = c instanceof dev.behemothmoon.creature.BehemoonCreature b ? b.species().id
                    : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(c.getType()).toString();
            if (!seen.add(id)) {
                continue;
            }
            var attr = c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            log("census health: " + id + " hp " + Math.round(c.getHealth()) + "/" + Math.round(c.getMaxHealth()) + " base " + (attr == null ? "-" : Math.round(attr.getBaseValue()))
                    + " level " + c.getPersistentData().getInt("paliers.level") + " res " + Math.round(c.getPersistentData().getFloat("paliers.resistance") * 100) + "%");
        }
    }

    /**
     * The Vale as it is generated (no arranged corner): who lives around a meadow by day (ValLife and the biome), the
     * sounds heard, the fireflies' swarm by night at the ground, 20 and 50 blocks up and back down, the nearest dragon
     * den (the locate command) and its dragon, then a cave of the Vale with its moths and mosslings.
     */
    private static void census(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        Vec3 site = ground(mc, SITES[0]);
        Vec3[] cave = {null};
        server.executeBlocking(() -> {
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            server.setDifficulty(Difficulty.NORMAL, true);
        });
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 2000));
        STEPS.add(mc2 -> {
            yaw = 30.0F;
            pitch = 10.0F;
            aiming = true;
            listening = true;
            return teleport(mc2, site.add(0, 1.0, 0)) ? 220 : 1;
        });
        for (int k = 1; k <= 4; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> log("census day +" + (kk * 30) + " s: " + census(server.getLevel(Behemoon.LEVEL), site, 96)));
                return 600;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> health(server.getLevel(Behemoon.LEVEL), site));
            // what the client sees (Jade reads it there)
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (var e : mc2.level.entitiesForRendering()) {
                if (e instanceof dev.behemothmoon.creature.BehemoonCreature c && seen.add(c.species().id)) {
                    log("census client health: " + c.species().id + " " + Math.round(c.getHealth()) + "/" + Math.round(c.getMaxHealth()));
                }
            }
            log("census sounds by day: " + HEARD);
            HEARD.clear();
            return shot(mc2, "census_meadow");
        });
        // the plieurs: a picture of one if there is one
        STEPS.add(mc2 -> {
            Vec3[] p = {null};
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var list = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(site, site).inflate(96),
                        e -> e.species().id.equals("plieur_de_cime"));
                if (!list.isEmpty()) {
                    p[0] = list.get(0).position();
                    log("census plieur at " + BlockPos.containing(p[0]).toShortString() + " on " + moon.getBlockState(list.get(0).blockPosition().below()).getBlock()
                            + " clip " + list.get(0).clip());
                }
            });
            if (p[0] == null) {
                log("census: no plieur to show");
                return 1;
            }
            yaw = 0.0F;
            pitch = 30.0F;
            return teleport(mc2, p[0].add(0, 3.0, -5.0)) ? 80 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "census_plieur"));
        // night: the fireflies around you, then up, then down again
        STEPS.add(mc2 -> {
            setTime(mc2, BASE_DAY + 18000);
            yaw = 30.0F;
            pitch = 8.0F;
            return teleport(mc2, site.add(0, 1.0, 0)) ? 260 : 1;
        });
        STEPS.add(mc2 -> {
            log("census fireflies at the ground: " + Fireflies.alive() + " (spawned " + Fireflies.spawned + ")");
            HEARD.clear();
            return shot(mc2, "census_fireflies_ground");
        });
        for (int up : new int[]{20, 50}) {
            STEPS.add(mc2 -> teleport(mc2, site.add(0, up, 0)) ? 120 : 1);
            STEPS.add(mc2 -> {
                log("census fireflies " + up + " blocks up: " + Fireflies.alive());
                return 1;
            });
        }
        STEPS.add(mc2 -> {
            int before = Fireflies.spawned;
            teleport(mc2, site.add(0, 1.0, 0));
            STEPS.add(index, mc3 -> {
                log("census fireflies 1 s after coming down: " + Fireflies.alive() + " (" + (Fireflies.spawned - before) + " new)");
                return 100;
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            log("census fireflies 6 s after coming down: " + Fireflies.alive() + "; sounds by night: " + HEARD);
            return shot(mc2, "census_fireflies_back");
        });
        // the nearest den, as the command gives it, and its dragon
        Vec3[] den = {null};
        Vec3[] exitTo = {null};
        STEPS.add(mc2 -> {
            setTime(mc2, BASE_DAY + 4000);
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "behemothmoon locate dragon");
                var dens = dev.behemothmoon.worldgen.JadeDens.near(moon.getSeed(), (int) site.x, (int) site.z, 6, 3,
                        moon.getChunkSource().getGenerator(), moon.getChunkSource().randomState(), moon);
                log("census dens: " + dens);
                if (!dens.isEmpty()) {
                    den[0] = Vec3.atBottomCenterOf(dens.get(0));
                }
            });
            if (den[0] == null) {
                return 1;
            }
            yaw = 0.0F;
            pitch = 35.0F;
            return teleport(mc2, den[0].add(0, 24, -18)) ? 400 : 1;
        });
        STEPS.add(mc2 -> {
            if (den[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(den[0], den[0]).inflate(40, 30, 40),
                        e -> e.species().id.equals("dragon_de_jade"));
                log("census den " + BlockPos.containing(den[0]).toShortString() + ": " + (d.isEmpty() ? "no dragon" : "dragon at "
                        + d.get(0).blockPosition().toShortString() + " hp " + Math.round(d.get(0).getHealth()) + "/" + Math.round(d.get(0).getMaxHealth())));
                // the tree: is anything of it floating? logs with air under them below the trunk's foot
                BlockPos c = BlockPos.containing(den[0]);
                int floating = 0, arches = 0;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-14, -4, -14), c.offset(14, 6, 14))) {
                    if (!moon.getBlockState(q).is(dev.behemothmoon.registry.BehemoonBlocks.JADE_LOG.get()) || !moon.getBlockState(q.below()).isAir()) {
                        continue;
                    }
                    int gap = 0;
                    while (gap < 12 && moon.getBlockState(q.below(gap + 1)).isAir()) {
                        gap++;
                    }
                    if (gap >= 4) {
                        floating++;
                    } else {
                        arches++;
                    }
                }
                log("census den tree: root/foot logs 4+ blocks over the void " + floating + ", low arches " + arches);
                // v2.21.1: scales only by an axe of Behemoon (or its death); the dragon turns on whoever takes them
                if (!d.isEmpty()) {
                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    var dragon = d.get(0);
                    int before = moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, dragon.getBoundingBox().inflate(8),
                            it -> it.getItem().is(dev.behemothmoon.registry.ValeFarm.ECAILLE.get())).size();
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_AXE));
                    var r1 = dragon.mobInteract(sp, net.minecraft.world.InteractionHand.MAIN_HAND);
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.MoonSets.SELENITE_AXE.get()));
                    var r2 = dragon.mobInteract(sp, net.minecraft.world.InteractionHand.MAIN_HAND);
                    int after = moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, dragon.getBoundingBox().inflate(8),
                            it -> it.getItem().is(dev.behemothmoon.registry.ValeFarm.ECAILLE.get())).size();
                    log("census dragon scales: diamond axe " + r1 + ", selenite axe " + r2 + " -> scale items " + before + " -> " + after
                            + ", axe damage " + sp.getMainHandItem().getDamageValue() + ", dragon target " + (dragon.getTarget() == sp));
                    dragon.setTarget(null);
                    sp.setGameMode(GameType.CREATIVE);
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                }
            });
            return shot(mc2, "census_den");
        });
        // the burrow's mouth, near then from afar (v2.21.1: no steps seen from far away)
        for (double far : new double[]{10.0, 30.0}) {
            STEPS.add(mc2 -> {
                Vec3 d = dev.behemothmoon.worldgen.GiantJadeTreeFeature.lastDen, dir = dev.behemothmoon.worldgen.GiantJadeTreeFeature.lastDenDir;
                if (den[0] == null || d == null || dir == null || d.distanceTo(den[0]) > 40.0) {
                    log("census: no den mouth to show");
                    return 1;
                }
                Vec3 mouth = d.add(dir.scale(4.5 + 13.0));
                Vec3 eye = mouth.add(dir.scale(far)).add(0, 9.0 + far * 0.15 + (mouth.y < d.y + 8 ? 8 : 0), 0);
                Vec3 look = mouth.add(0, 8.0, 0).subtract(eye);
                yaw = (float) (Mth.atan2(look.z, look.x) * (180.0 / Math.PI)) - 90.0F;
                pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * (180.0 / Math.PI));
                return teleport(mc2, eye.subtract(0, 1.62, 0)) ? 160 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, "census_den_mouth_" + (int) far));
        }
        // v2.23.0 - the Vale is peaceful: the player stands 4.5 blocks in front of the sleeping den dragon without striking
        // it (CI: a dragon placed by the test on a platform in the air got lost with its chunk's entities): no attack at
        // once, a warning; after 5 s that close it attacks
        STEPS.add(mc2 -> {
            if (den[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(den[0], den[0]).inflate(40, 30, 40),
                        e -> e.species().id.equals("dragon_de_jade"));
                if (d.isEmpty()) {
                    log("census peaceful dragon: no dragon in the den");
                    return;
                }
                var dragon = d.get(0);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                Vec3 f = Vec3.directionFromRotation(0.0F, dragon.getYRot());
                sp.setGameMode(GameType.SURVIVAL);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 1200, 3, false, false));
                sp.teleportTo(moon, dragon.getX() + f.x * 4.5, dragon.getY(), dragon.getZ() + f.z * 4.5, dragon.getYRot() + 180.0F, 0.0F);
                HEARD.clear();
                CLIPS_SEEN.clear();
                watchClips = true;
                log("census peaceful dragon: a player 4.5 blocks in front of the den's dragon (clip " + dragon.clip() + ", target " + (dragon.getTarget() != null) + ")");
            });
            return 40;
        });
        for (int k = 0; k < 2; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                if (den[0] != null) {
                    server.executeBlocking(() -> {
                        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                        ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                        var d = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(den[0], den[0]).inflate(40, 30, 40),
                                e -> e.species().id.equals("dragon_de_jade"));
                        if (!d.isEmpty()) {
                            log("census peaceful dragon after " + (kk == 0 ? "2" : "8") + " s: target " + (d.get(0).getTarget() == sp) + ", clip " + d.get(0).clip()
                                    + ", player hp " + Math.round(sp.getHealth()));
                        }
                    });
                }
                return kk == 0 ? 120 : 1;
            });
        }
        // v2.22.1 - struck from outside, the den's dragon comes out through its tunnel
        STEPS.add(mc2 -> {
            if (den[0] == null) {
                return 1;
            }
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var d = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(den[0], den[0]).inflate(40, 30, 40),
                        e -> e.species().id.equals("dragon_de_jade"));
                if (d.isEmpty()) {
                    log("census den exit: no dragon");
                    return;
                }
                var dragon = d.get(0);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                Vec3 dd = dev.behemothmoon.worldgen.GiantJadeTreeFeature.lastDen, dir = dev.behemothmoon.worldgen.GiantJadeTreeFeature.lastDenDir;
                Vec3 out = dd != null && dir != null && dd.distanceTo(den[0]) < 40.0 ? dd.add(dir.scale(4.5 + 13.0 + 6.0)) : dragon.position().add(12, 0, 0);
                int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) out.x, (int) out.z);
                sp.setGameMode(GameType.SURVIVAL);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 1200, 4, false, false));
                // the player comes down into the den, strikes it from 4 blocks, then (next step) climbs out by the tunnel
                Vec3 f = Vec3.directionFromRotation(0.0F, dragon.getYRot());
                sp.teleportTo(moon, dragon.getX() + f.x * 4.5, dragon.getY(), dragon.getZ() + f.z * 4.5, dragon.getYRot() + 180.0F, 0.0F);
                dragon.hurt(moon.damageSources().playerAttack(sp), 1.0F);
                exitTo[0] = new Vec3(out.x, y, out.z);
                log("census den exit: dragon at " + dragon.blockPosition().toShortString() + " (sky " + moon.canSeeSky(dragon.blockPosition().above(3))
                        + "), struck in its den by a player at " + BlockPos.containing(sp.position()).toShortString());
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                var d = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp.getBoundingBox().inflate(30),
                        e -> e.species().id.equals("dragon_de_jade"));
                log("census den exit, 2 s after the blow: target " + (!d.isEmpty() && d.get(0).getTarget() == sp) + ", player hp " + Math.round(sp.getHealth()));
                if (exitTo[0] != null) {
                    sp.teleportTo(moon, exitTo[0].x, exitTo[0].y, exitTo[0].z, 0.0F, 0.0F); // out of the den, out of its sight
                }
            });
            return 1;
        });
        for (int k = 1; k <= 6; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                if (den[0] != null) {
                    server.executeBlocking(() -> {
                        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                        ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                        var d = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(den[0], den[0]).inflate(60, 40, 60),
                                e -> e.species().id.equals("dragon_de_jade"));
                        if (!d.isEmpty()) {
                            var dragon = d.get(0);
                            log("census den exit +" + (kk * 5) + " s: dragon at " + dragon.blockPosition().toShortString() + " sky " + moon.canSeeSky(dragon.blockPosition().above(3))
                                    + ", clip " + dragon.clip() + ", distance to the player " + String.format("%.1f (%.1f above)", dragon.distanceTo(sp), sp.getY() - dragon.getY())
                                    + ", target " + (dragon.getTarget() == sp) + ", player hp " + Math.round(sp.getHealth()));
                        }
                    });
                }
                return 100;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                log("census den exit: hurts " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt")).toList()
                        + " (morsure x1.3, colonnes x1.2, souffle x0.5 of its blow)");
                clipsLog("census den dragon clips", "dragon_de_jade");
                watchClips = false;
                sp.setGameMode(GameType.CREATIVE);
                sp.setHealth(sp.getMaxHealth());
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var d : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp.getBoundingBox().inflate(80),
                        e -> e.species().id.equals("dragon_de_jade"))) {
                    d.setTarget(null);
                }
            });
            yaw = 0.0F;
            pitch = 30.0F;
            return shot(mc2, "census_den_exit");
        });

        // a cave of the Vale: vines hanging in the dark, room to stand
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                BlockPos s = BlockPos.containing(site);
                int best = -1;
                for (int r = 0; r <= 96 && cave[0] == null; r += 8) {
                    for (int a = 0; a < 16 && cave[0] == null; a++) {
                        int x = s.getX() + (int) (Math.cos(a * Math.PI / 8) * r), z = s.getZ() + (int) (Math.sin(a * Math.PI / 8) * r);
                        moon.getChunk(x >> 4, z >> 4);
                        int top = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        for (int y = top - 12; y > -40 && cave[0] == null; y--) {
                            BlockPos q = new BlockPos(x, y, z);
                            if (moon.getBlockState(q).getBlock() instanceof dev.behemothmoon.block.MoonVineBlock
                                    && moon.getBrightness(net.minecraft.world.level.LightLayer.SKY, q) == 0) {
                                int vines = 0;
                                for (BlockPos v : BlockPos.betweenClosed(q.offset(-5, -5, -5), q.offset(5, 5, 5))) {
                                    if (moon.getBlockState(v).getBlock() instanceof dev.behemothmoon.block.MoonVineBlock) {
                                        vines++;
                                    }
                                }
                                if (vines >= 6) {
                                    cave[0] = Vec3.atCenterOf(q).add(2.5, 0, 0);
                                    log("census cave: vines " + vines + " around " + q.toShortString());
                                }
                            }
                        }
                    }
                }
            });
            if (cave[0] == null) {
                log("census: no cave of the Vale with vines found");
                return 1;
            }
            HEARD.clear();
            yaw = 90.0F;
            pitch = 10.0F;
            return teleport(mc2, cave[0]) ? 200 : 1;
        });
        for (int k = 1; k <= 3; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                if (cave[0] != null) {
                    server.executeBlocking(() -> log("census cave +" + (kk * 20) + " s: " + census(server.getLevel(Behemoon.LEVEL), cave[0], 40)));
                }
                return 400;
            });
        }
        // their goods: a sip at a flowering vine, a rub against a rock (the delays cleared for the test)
        STEPS.add(mc2 -> {
            if (cave[0] != null) {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    command(server, "effect give @a minecraft:night_vision 600 0 true");
                    int sip = 0, rub = 0;
                    for (var e : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(cave[0], cave[0]).inflate(48))) {
                        if (e.species().id.equals("papillon_des_voutes") && e.clip().equals("papillon.perche")) {
                            e.goodsNext[0] = 0L;
                            e.play("papillon.butinage", false);
                            sip++;
                        } else if (e.species().id.equals("mousselet_des_corniches")) {
                            if (dev.behemothmoon.creature.CreatureBrain.flankRock(e) == null) {
                                // a rock put by its flank for the test (where it does not touch its body)
                                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                                    BlockPos side = e.blockPosition().relative(d);
                                    if (moon.getBlockState(side).canBeReplaced() && !new net.minecraft.world.phys.AABB(side).intersects(e.getBoundingBox())) {
                                        moon.setBlockAndUpdate(side, dev.behemothmoon.registry.ModBlocks.LUNAR_STONE.get().defaultBlockState());
                                        break;
                                    }
                                }
                            }
                            if (dev.behemothmoon.creature.CreatureBrain.flankRock(e) != null) {
                                e.goodsNext[0] = 0L;
                                e.getNavigation().stop();
                                e.play("mousselet.frottement", false);
                                rub++;
                            }
                        }
                    }
                    log("census cave goods: " + sip + " papillons sip, " + rub + " mousselets rub");
                });
            }
            return 60;
        });
        STEPS.add(mc2 -> {
            if (cave[0] != null) {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    int flakes = 0, moss = 0;
                    for (var it : moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(cave[0], cave[0]).inflate(48))) {
                        if (it.getItem().is(dev.behemothmoon.registry.ValeFarm.PAILLETTE.get())) {
                            flakes++;
                        } else if (it.getItem().is(dev.behemothmoon.registry.ValeFarm.MOUSSE_DOUCE.get())) {
                            moss++;
                        }
                    }
                    log("census cave goods: paillettes on the ground " + flakes + ", mousses douces " + moss);
                });
            }
            return 1;
        });
        for (String who : new String[]{"papillon_des_voutes", "mousselet_des_corniches"}) {
            for (int nth = 0; nth < 2; nth++) {
                int which = nth;
                STEPS.add(mc2 -> {
                    Vec3[] p = {null};
                    if (cave[0] != null) {
                        server.executeBlocking(() -> {
                            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                            var list = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                                    new net.minecraft.world.phys.AABB(cave[0], cave[0]).inflate(48), e -> e.species().id.equals(who));
                            if (which == 0) {
                                for (var e : list) {
                                    log("census " + who + " at " + e.blockPosition().toShortString() + " clip " + e.clip() + " pitch " + Math.round(e.bodyPitch())
                                            + " in " + moon.getBlockState(e.blockPosition()).getBlock() + " on " + moon.getBlockState(e.blockPosition().below()).getBlock());
                                }
                            }
                            if (list.size() > which) {
                                var e = list.get(which);
                                Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
                                // a still camera 2 blocks off, on a side with a clear view of it
                                for (int a = 0; a < 16 && p[0] == null; a++) {
                                    double ang = a * Math.PI / 8 + e.getYRot() * Math.PI / 180.0 + Math.PI / 2;
                                    Vec3 eye = c.add(Math.cos(ang) * 2.2, 0.5, Math.sin(ang) * 2.2);
                                    if (moon.getBlockState(BlockPos.containing(eye)).isAir()
                                            && moon.clip(new net.minecraft.world.level.ClipContext(eye, c, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                            net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                                        p[0] = eye.subtract(0, 1.62, 0);
                                        Vec3 d = c.subtract(eye);
                                        yaw = (float) (Mth.atan2(d.z, d.x) * (180.0 / Math.PI)) - 90.0F;
                                        pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (180.0 / Math.PI));
                                    }
                                }
                            }
                        });
                    }
                    if (p[0] == null) {
                        log("census: no " + who + " (" + which + ") to show");
                        return 1;
                    }
                    return teleport(mc2, p[0]) ? 40 : 1;
                });
                STEPS.add(mc2 -> shot(mc2, "census_" + who + "_" + which));
            }
        }
        STEPS.add(mc2 -> {
            log("census sounds in the cave: " + HEARD);
            listening = false;
            return 1;
        });
    }

    /** v2.21.0 - JEI's pages: how many of the Vale's items have one, and a few opened as with the U key (French). */
    private static void jei(Minecraft mc) {
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 10.0F;
            aiming = true;
            return teleport(mc2, ground(mc2, SITES[0]).add(0, 1.0, 0)) ? 200 : 1;
        });
        STEPS.add(mc2 -> {
            try {
                java.lang.reflect.Method info = Class.forName("dev.behemothmoon.compat.BehemoonJei").getMethod("infoPages", net.minecraft.world.item.ItemStack.class);
                List<String> ids = new ArrayList<>();
                try (var in = SkyShots.class.getResourceAsStream("/behemothmoon_creatures/jei_info.json")) {
                    com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray()
                            .forEach(e -> ids.add(e.getAsString()));
                }
                List<String> missing = new ArrayList<>();
                for (String id : ids) {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
                    int n = item == null ? 0 : (int) info.invoke(null, new net.minecraft.world.item.ItemStack(item));
                    if (n <= 0) {
                        missing.add(id + "(" + n + ")");
                    }
                }
                log("jei: " + (ids.size() - missing.size()) + "/" + ids.size() + " items of the Vale have an information page; missing " + missing);
            } catch (Throwable t) {
                log("jei: not available: " + t);
            }
            return 1;
        });
        for (String id : new String[]{"fourrage_val", "feve_treille", "selenian_farmland", "cor_patre", "valcorne_spawn_egg", "papillon_des_voutes_spawn_egg"}) {
            STEPS.add(mc2 -> {
                try {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
                    keepScreen = true;
                    Class.forName("dev.behemothmoon.compat.BehemoonJei").getMethod("showUses", net.minecraft.world.item.ItemStack.class)
                            .invoke(null, new net.minecraft.world.item.ItemStack(item));
                    log("jei: uses of " + id + " -> " + (mc2.screen == null ? "no screen" : mc2.screen.getClass().getSimpleName()));
                } catch (Throwable t) {
                    log("jei: show " + id + " failed: " + t);
                }
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "jei_" + id));
            STEPS.add(mc2 -> {
                mc2.setScreen(null);
                keepScreen = false;
                return 5;
            });
        }
    }

    /**
     * v2.21.0 - the Vale's farming as the Overworld's, tested on the server with a real player: hoe and shovel on the
     * Selenian grass, seeds on the Selenian farmland, antler powder; the dried frond block's burn time; the Valcorne:
     * spawn eggs (adults of both sexes), following the fodder, love, the birth, a calf from an egg used on an adult, the
     * experience of a kill.
     */
    private static void farmLife(Minecraft mc, double x, int y, double z) {
        MinecraftServer server = mc.getSingleplayerServer();
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                sp.setGameMode(GameType.SURVIVAL);
                BlockPos g = new BlockPos((int) Math.floor(x) + 9, y - 1, (int) Math.floor(z) - 9);
                String[] tools = {"minecraft:iron_hoe", "minecraft:iron_shovel"};
                for (int k = 0; k < 2; k++) {
                    BlockPos p = g.offset(k * 2, 0, 0);
                    moon.setBlockAndUpdate(p, dev.behemothmoon.registry.BehemoonBlocks.SELENIAN_GRASS_BLOCK.get().defaultBlockState());
                    moon.setBlockAndUpdate(p.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    var stack = new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(tools[k])));
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                    var r = stack.useOn(new net.minecraft.world.item.context.UseOnContext(sp, net.minecraft.world.InteractionHand.MAIN_HAND,
                            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(p).add(0, 0.5, 0), net.minecraft.core.Direction.UP, p, false)));
                    log("farm life: " + tools[k] + " on Selenian grass -> " + moon.getBlockState(p).getBlock() + " (" + r + ")");
                }
                // barley seeds on the Selenian farmland, then antler powder
                var seeds = new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ValeFarm.GRAINES_ORGE.get(), 4);
                sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, seeds);
                var r = seeds.useOn(new net.minecraft.world.item.context.UseOnContext(sp, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(g).add(0, 0.5, 0), net.minecraft.core.Direction.UP, g, false)));
                log("farm life: barley seeds on Selenian farmland -> " + moon.getBlockState(g.above()) + " (" + r + ")");
                var powder = new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ValeFarm.POUDRE_RAMURE.get(), 8);
                sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, powder);
                for (int k = 0; k < 3; k++) {
                    powder.useOn(new net.minecraft.world.item.context.UseOnContext(sp, net.minecraft.world.InteractionHand.MAIN_HAND,
                            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(g.above()), net.minecraft.core.Direction.UP, g.above(), false)));
                }
                log("farm life: after 3 antler powders -> " + moon.getBlockState(g.above()) + ", powder left " + powder.getCount());
                // wheat of the Overworld on the Selenian farmland too
                BlockPos w = g.offset(0, 0, 2);
                moon.setBlockAndUpdate(w, dev.behemothmoon.registry.ValeFarm.SELENIAN_FARMLAND.get().defaultBlockState());
                var wheat = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS, 2);
                sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, wheat);
                wheat.useOn(new net.minecraft.world.item.context.UseOnContext(sp, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(w).add(0, 0.5, 0), net.minecraft.core.Direction.UP, w, false)));
                log("farm life: wheat seeds on Selenian farmland -> " + moon.getBlockState(w.above()).getBlock());
                // v2.21.1: the Vale's food gives its effect
                for (var food : new net.minecraft.world.item.Item[]{dev.behemothmoon.registry.ValeFarm.PAIN.get(), dev.behemothmoon.registry.ValeFarm.RAGOUT.get(),
                        dev.behemothmoon.registry.ValeFarm.TRANCHE_MELON.get(), dev.behemothmoon.registry.ValeFarm.VIANDE_CUITE.get()}) {
                    sp.removeAllEffects();
                    sp.getFoodData().setFoodLevel(2);
                    sp.eat(moon, new net.minecraft.world.item.ItemStack(food));
                    log("farm life: ate " + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(food).getPath() + " -> food " + sp.getFoodData().getFoodLevel()
                            + ", effects " + sp.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId().replace("effect.minecraft.", "") + " " + e.getDuration() / 20 + "s").toList());
                }
                sp.removeAllEffects();
                log("farm life: dried frond block burns " + net.minecraftforge.common.ForgeHooks.getBurnTime(
                        new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ValeFarm.BLOC_FRONDES_ITEM.get()), null) + " ticks");
                // the Valcornes: twelve from the egg
                var egg = new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModCreatures.SPAWN_EGGS.get("valcorne").get());
                var type = dev.behemothmoon.registry.ModCreatures.TYPES.get("valcorne").get();
                java.util.Map<String, Integer> sexes = new java.util.TreeMap<>();
                for (int k = 0; k < 12; k++) {
                    var e = type.spawn(moon, egg, sp, new BlockPos((int) x + 30, y + 40, (int) z + 30 + k * 4), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG, true, false);
                    if (e != null) {
                        sexes.merge(e.species().id, 1, Integer::sum);
                        e.discard();
                    }
                }
                log("farm life: 12 Valcornes from the egg: " + sexes);
                command(server, "kill @e[type=behemothmoon:valcorne]");
                command(server, String.format("summon behemothmoon:valcorne %.1f %d %.1f {Variant:\"male\",PersistenceRequired:1b}", x + 4, y, z - 3));
                command(server, String.format("summon behemothmoon:valcorne %.1f %d %.1f {Variant:\"femelle\",PersistenceRequired:1b}", x + 13, y, z - 3));
                sp.setGameMode(GameType.CREATIVE);
                sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ValeFarm.FOURRAGE.get(), 16));
            });
            yaw = 0.0F;
            pitch = 20.0F;
            aiming = true;
            return teleport(mc2, new Vec3(x + 9, y + 0.1, z - 11)) ? 20 : 1;
        });
        double[] d0 = new double[1];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                for (var v : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp.getBoundingBox().inflate(30), e -> e.baseSpecies().id.equals("valcorne"))) {
                    d0[0] = Math.max(d0[0], v.distanceTo(sp));
                    log("farm life: " + v.species().id + " " + String.format("%.1f", v.distanceTo(sp)) + " blocks away, fodder in hand");
                }
            });
            return 300;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                for (var v : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp.getBoundingBox().inflate(30), e -> e.baseSpecies().id.equals("valcorne"))) {
                    log("farm life: after 15 s, " + v.species().id + " " + String.format("%.1f", v.distanceTo(sp)) + " blocks away (was up to "
                            + String.format("%.1f", d0[0]) + ")");
                    var res = v.mobInteract(sp, net.minecraft.world.InteractionHand.MAIN_HAND);
                    log("farm life: fed " + v.species().id + " -> " + res + ", in love until " + v.loveUntil + " (now " + moon.getGameTime() + ")");
                }
            });
            return 300;
        });
        STEPS.add(mc2 -> shot(mc2, "farm_valcorne_love"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                var all = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp.getBoundingBox().inflate(30), e -> e.baseSpecies().id.equals("valcorne"));
                java.util.Map<String, Integer> n = new java.util.TreeMap<>();
                all.forEach(v -> n.merge(v.species().id, 1, Integer::sum));
                int orbs = moon.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, sp.getBoundingBox().inflate(30)).size();
                log("farm life: after 30 s: " + n + ", experience orbs " + orbs);
                // a spawn egg used on an adult gives a calf
                var adult = all.stream().filter(v -> !v.species().id.equals("valcorne_petit")).findFirst().orElse(null);
                if (adult != null) {
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModCreatures.SPAWN_EGGS.get("valcorne").get()));
                    adult.mobInteract(sp, net.minecraft.world.InteractionHand.MAIN_HAND);
                    long calves = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp.getBoundingBox().inflate(30),
                            e -> e.species().id.equals("valcorne_petit")).size();
                    log("farm life: egg used on an adult -> calves now " + calves);
                    // the experience of a kill by a player
                    log("farm life: player experience points before the kill " + sp.totalExperience);
                    adult.hurt(sp.damageSources().playerAttack(sp), 1000.0F);
                }
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                var orbs = moon.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, sp.getBoundingBox().inflate(30));
                log("farm life: after the kill, experience orbs " + orbs.size() + " worth " + orbs.stream().mapToInt(o -> o.getValue()).sum()
                        + "; player experience points now " + sp.totalExperience);
            });
            return shot(mc2, "farm_valcorne_calf");
        });
    }

    // ------------------------------------------------------------------ v2.23.0: the Croissant's terraces

    private static String dropsAround(ServerLevel moon, Vec3 at, double r) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        for (var e : moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r))) {
            n.merge(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).getPath(), e.getItem().getCount(), Integer::sum);
            e.discard();
        }
        return n.toString();
    }

    private static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = 0;
        for (var s : p.getInventory().items) {
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n + (p.getOffhandItem().is(item) ? p.getOffhandItem().getCount() : 0);
    }

    private static net.minecraft.world.phys.BlockHitResult hitAt(BlockPos p) {
        return new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(p), net.minecraft.core.Direction.UP, p, false);
    }

    private static void hold(ServerPlayer p, net.minecraft.world.item.ItemStack s) {
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
    }

    private static void terraces(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        Vec3 site = SITES[1];
        int bx = (int) Math.floor(site.x), bz = (int) Math.floor(site.z), by = 120; // under the clouds (CI: at 150 the camera was in them)
        BlockPos[] deep = {null}, shallow = {null}, reefAt = {null};
        net.minecraft.world.entity.Entity[] boat = {null};
        dev.behemothmoon.creature.BehemoonCreature[] pair = {null, null}, moults = {null}, sitting = {null};
        double[] run = new double[4];
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 10; dz++) {
                    moon.getChunk((bx >> 4) + dx, (bz >> 4) + dz);
                }
            }
            // the sea's spots first, before the terrace is built (CI 2.23.0: the scans found the terrace's own pool)
            deep[0] = sea(moon, site, 8, 60);
            shallow[0] = shore(moon, site);
            // a real reef: the surface over a regolith or opal coral of the sea
            for (int r = 0; r <= 96 && reefAt[0] == null; r += 4) {
                for (int a = 0; a < 24 && reefAt[0] == null; a++) {
                    int cx = (int) (site.x + Math.cos(a * Math.PI / 12) * r), cz = (int) (site.z + Math.sin(a * Math.PI / 12) * r);
                    moon.getChunk(cx >> 4, cz >> 4);
                    int top = Math.min(100, moon.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz) - 1);
                    if (!moon.getFluidState(new BlockPos(cx, top, cz)).is(net.minecraft.tags.FluidTags.WATER)) {
                        continue;
                    }
                    for (BlockPos q : BlockPos.betweenClosed(new BlockPos(cx - 2, top - 5, cz - 2), new BlockPos(cx + 2, top, cz + 2))) {
                        if (moon.getBlockState(q).is(dev.behemothmoon.registry.RegolithFarm.REEFS)) {
                            reefAt[0] = new BlockPos(cx, top, cz);
                            break;
                        }
                    }
                }
            }
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            server.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
            server.setDifficulty(Difficulty.NORMAL, true);
            String f = "fill %d %d %d %d %d %d %s";
            // a terrace in the air over the Mers de Regolithe: soil 5 deep, grass on top, a pool, rows of farmland
            command(server, String.format(f, bx - 14, by - 6, bz - 14, bx + 14, by - 2, bz + 14, "behemothmoon:selenian_soil"));
            command(server, String.format(f, bx - 14, by - 1, bz - 14, bx + 14, by - 1, bz + 14, "behemothmoon:selenian_grass_block"));
            command(server, String.format(f, bx - 14, by, bz - 14, bx + 14, by + 12, bz + 14, "air"));
            command(server, String.format(f, bx + 6, by - 5, bz + 6, bx + 10, by - 1, bz + 10, "water"));
            for (int a = 0; a < 8; a++) {
                command(server, String.format("setblock %d %d %d minecraft:farmland[moisture=7]", bx - 8 + a * 2, by - 1, bz - 6));
                command(server, String.format("setblock %d %d %d behemothmoon:culture_seigle_embruns[age=%d]", bx - 8 + a * 2, by, bz - 6, a));
            }
            for (int a = 0; a < 5; a++) {
                command(server, String.format("setblock %d %d %d behemothmoon:selenian_farmland[moisture=7]", bx - 8 + a * 3, by - 1, bz - 3));
                command(server, String.format("setblock %d %d %d behemothmoon:prunellier_du_croissant[age=%d]", bx - 8 + a * 3, by, bz - 3, a));
            }
            command(server, String.format("setblock %d %d %d water", bx - 9, by - 1, bz - 6));
            for (int a = 0; a < 4; a++) {
                command(server, String.format("setblock %d %d %d behemothmoon:varech_du_croissant_cultive[age=%d]", bx + 6 + a, by - 5, bz + 7, a));
            }
            command(server, String.format("setblock %d %d %d behemothmoon:balise_de_plongee", bx + 9, by - 5, bz + 9));
            command(server, String.format("setblock %d %d %d behemothmoon:regolith_coral", bx + 6, by - 5, bz + 10));
            command(server, String.format("setblock %d %d %d behemothmoon:mangeoire_croissant", bx, by, bz + 4));
            // a little tree for the Picore-lune, a field of ripe seigle for later
            command(server, String.format(f, bx - 5, by + 2, bz + 3, bx - 3, by + 3, bz + 5, "minecraft:oak_leaves[persistent=true]"));
            command(server, String.format(f, bx - 4, by, bz + 4, bx - 4, by + 1, bz + 4, "minecraft:oak_log"));
            command(server, String.format(f, bx + 1, by - 1, bz + 1, bx + 3, by - 1, bz + 1, "minecraft:farmland[moisture=7]"));
            // a channel of water for the boat, along +z
            for (int dz = 0; dz <= 9; dz++) {
                moon.getChunk((bx + 20) >> 4, (bz >> 4) + dz);
            }
            command(server, String.format(f, bx + 16, by - 3, bz + 16, bx + 24, by, bz + 160, "minecraft:glass"));
            command(server, String.format(f, bx + 17, by - 2, bz + 17, bx + 23, by - 1, bz + 159, "water"));
            command(server, String.format(f, bx + 17, by, bz + 17, bx + 23, by + 4, bz + 159, "air"));
            log("terraces: base " + bx + " " + by + " " + bz + ", deep " + deep[0] + ", shore " + shallow[0] + ", reef " + reefAt[0]);
            // the delivery's data: recipes and loot tables loaded
            int recipes = 0;
            for (String r : new String[]{"appat_des_chenaux", "balise_de_plongee", "bouture_varech", "compote_de_prunelles", "cuir_de_sautefaille",
                    "fourrage_des_iles", "grappin_de_plongee", "harnais_du_croissant", "mangeoire_croissant", "pain_des_embruns", "palmes_des_criques",
                    "sifflet_de_rappel", "teinture_de_plume_lilas", "voile_de_traversee", "gobie_des_greves_cuit_smelting", "sautefaille_cuit_smoking",
                    "fusant_amethyste_cuit_campfire_cooking"}) {
                if (server.getRecipeManager().byKey(BehemothMoon.id("regolithe/" + r)).isPresent()) {
                    recipes++;
                } else {
                    log("terraces: recipe missing " + r);
                }
            }
            log("terraces: recipes found " + recipes + "/17");
        });
        double x = bx + 0.5, z = bz + 0.5;
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 3000));
        Object[][] cams = {
                {"terraces_overview", new Vec3(x, by + 9, z - 17), 0.0F, 30.0F},
                {"terraces_crops", new Vec3(x - 1, by + 2.4, z - 10.5), 0.0F, 18.0F},
                {"terraces_pool", new Vec3(x + 8, by + 3, z + 3.5), 0.0F, 55.0F},
        };
        for (Object[] cam : cams) {
            STEPS.add(mc2 -> {
                yaw = (Float) cam[2];
                pitch = (Float) cam[3];
                aiming = true;
                return teleport(mc2, (Vec3) cam[1]) ? 160 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, (String) cam[0]));
        }
        // 1. harvests: ripe seigle broken, sloes picked, a cutting with shears, kelp blades with shears, the feeder filled
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setGameMode(GameType.SURVIVAL);
                BlockPos ripe = new BlockPos(bx + 6, by, bz - 6), green = new BlockPos(bx - 6, by, bz - 6);
                moon.destroyBlock(ripe, true, p);
                log("terraces seigle ripe broken: " + dropsAround(moon, Vec3.atCenterOf(ripe), 2.5));
                moon.destroyBlock(green, true, p);
                log("terraces seigle green broken: " + dropsAround(moon, Vec3.atCenterOf(green), 2.5));
                BlockPos bush = new BlockPos(bx + 4, by, bz - 3);
                hold(p, net.minecraft.world.item.ItemStack.EMPTY);
                var r1 = moon.getBlockState(bush).use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND, hitAt(bush));
                log("terraces prunellier picked: " + r1 + " " + dropsAround(moon, Vec3.atCenterOf(bush), 2.5) + ", age now "
                        + moon.getBlockState(bush).getValue(dev.behemothmoon.farm.PrunellierBlock.AGE));
                moon.setBlock(bush, moon.getBlockState(bush).setValue(dev.behemothmoon.farm.PrunellierBlock.AGE, 4), 3);
                hold(p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHEARS));
                p.setShiftKeyDown(true);
                var r2 = moon.getBlockState(bush).use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND, hitAt(bush));
                p.setShiftKeyDown(false);
                log("terraces prunellier cutting: " + r2 + " " + dropsAround(moon, Vec3.atCenterOf(bush), 2.5) + ", age now "
                        + moon.getBlockState(bush).getValue(dev.behemothmoon.farm.PrunellierBlock.AGE));
                BlockPos kelp = new BlockPos(bx + 9, by - 5, bz + 7);
                var r3 = moon.getBlockState(kelp).use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND, hitAt(kelp));
                log("terraces varech sheared: " + r3 + " " + dropsAround(moon, Vec3.atCenterOf(kelp), 2.5) + ", age now "
                        + moon.getBlockState(kelp).getValue(dev.behemothmoon.farm.VarechCultiveBlock.AGE) + ", water " + moon.getFluidState(kelp).isSource());
                BlockPos feeder = new BlockPos(bx, by, bz + 4);
                hold(p, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.GRAINES_SEIGLE.get(), 6));
                for (int i = 0; i < 5; i++) {
                    moon.getBlockState(feeder).use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND, hitAt(feeder));
                }
                var st = moon.getBlockState(feeder);
                log("terraces mangeoire after 5 uses: grains " + st.getValue(dev.behemothmoon.farm.MangeoireBlock.GRAINS) + " garnie "
                        + st.getValue(dev.behemothmoon.farm.MangeoireBlock.GARNIE) + ", seeds left in hand " + p.getMainHandItem().getCount());
                hold(p, net.minecraft.world.item.ItemStack.EMPTY);
                // 2. growth: fresh plants, random ticks sped up for 10 s
                command(server, String.format("setblock %d %d %d behemothmoon:culture_seigle_embruns[age=0]", bx - 8, by, bz - 6));
                command(server, String.format("setblock %d %d %d behemothmoon:prunellier_du_croissant[age=0]", bx - 8, by, bz - 3));
                command(server, String.format("setblock %d %d %d behemothmoon:varech_du_croissant_cultive[age=0]", bx + 6, by - 5, bz + 7));
                server.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(300, server);
            });
            return 200;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                server.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
                log("terraces growth in 10 s (random ticks x100): seigle " + moon.getBlockState(new BlockPos(bx - 8, by, bz - 6))
                        + ", prunellier " + moon.getBlockState(new BlockPos(bx - 8, by, bz - 3)) + ", varech " + moon.getBlockState(new BlockPos(bx + 6, by - 5, bz + 7)));
                // 3. a Picore-lune by the filled feeder, the player standing 10 blocks off
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
                var bird = put(moon, "picore_lune", bx - 4 + 0.5, by + 4, bz + 4 + 0.5, 0.0F);
                bird.goodsNext[0] = 1L; // its feather delay over: the next meal at the feeder leaves one
                ServerPlayer p = sp(server);
                p.teleportTo(moon, bx + 0.5, by, bz - 6.5, 0.0F, 20.0F);
                watchClips = true;
                CLIPS_SEEN.clear();
            });
            return 300;
        });
        STEPS.add(mc2 -> {
            yaw = 40.0F;
            pitch = 25.0F;
            aiming = true;
            return teleport(mc2, new Vec3(x + 3.5, by + 2.8, z - 0.5)) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "terraces_picore"));
        for (int k = 1; k <= 3; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var st = moon.getBlockState(new BlockPos(bx, by, bz + 4));
                    var birds = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x, by, z, x, by, z).inflate(20),
                            e -> e.species().id.equals("picore_lune"));
                    long plumes = moon.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(x, by, z, x, by, z).inflate(20),
                            e -> e.getItem().is(dev.behemothmoon.registry.RegolithFarm.PLUME.get())).size();
                    log("terraces picore +" + (kk * 20) + " s: mangeoire grains " + st.getValue(dev.behemothmoon.farm.MangeoireBlock.GRAINS) + ", birds " + birds.size()
                            + (birds.isEmpty() ? "" : " at " + birds.get(0).blockPosition().toShortString() + " clip " + birds.get(0).clip()) + ", plumes " + plumes);
                });
                return 400;
            });
        }
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                clipsLog("terraces picore clips", "picore_lune");
                // the ripe field next: the feeder empty, three ripe ears
                command(server, String.format("setblock %d %d %d behemothmoon:mangeoire_croissant", bx, by, bz + 4));
                command(server, String.format("setblock %d %d %d water", bx, by - 1, bz + 1));
                for (int i = 1; i <= 3; i++) {
                    command(server, String.format("setblock %d %d %d minecraft:farmland[moisture=7]", bx + i, by - 1, bz + 1));
                    command(server, String.format("setblock %d %d %d behemothmoon:culture_seigle_embruns[age=7]", bx + i, by, bz + 1));
                }
                CLIPS_SEEN.clear();
            });
            return 1400;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                StringBuilder ages = new StringBuilder();
                for (int i = 1; i <= 3; i++) {
                    var st = moon.getBlockState(new BlockPos(bx + i, by, bz + 1));
                    ages.append(st.hasProperty(net.minecraft.world.level.block.CropBlock.AGE) ? String.valueOf(st.getValue(net.minecraft.world.level.block.CropBlock.AGE)) : st.toString()).append(' ');
                }
                log("terraces picore on the ripe field, 70 s: ages " + ages + "(7 untouched, 6 pecked; a meal every 30 to 60 s, one a plot every 60 s)");
                clipsLog("terraces picore clips (field)", "picore_lune");
                watchClips = false;
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
                // 4. two Sautefailles fed with Fourrage des iles
                var a = put(moon, "sautefaille_du_croissant", bx - 6.5, by, bz + 9.5, 90.0F);
                var b = put(moon, "sautefaille_du_croissant", bx - 2.5, by, bz + 9.5, -90.0F);
                ServerPlayer p = sp(server);
                p.teleportTo(moon, bx - 4.5, by, bz + 5.5, 0.0F, 20.0F);
                hold(p, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.FOURRAGE.get(), 8));
                var r1 = a.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                var r2 = b.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("terraces sautefailles fed: " + r1 + " " + r2 + ", fodder left " + p.getMainHandItem().getCount());
                pair[0] = a;
                pair[1] = b;
            });
            return 100;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                var a = pair[0];
                var b = pair[1];
                if (a != null && b != null) {
                    log(String.format("terraces pair after 5 s: partners %s/%s, distance %.1f, clips %s/%s", a.partner != null, b.partner != null, a.distanceTo(b), a.clip(), b.clip()));
                }
            });
            return 200;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var all = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x, by, z, x, by, z).inflate(24),
                        e -> e.species().id.equals("sautefaille_du_croissant"));
                StringBuilder sb = new StringBuilder();
                for (var c : all) {
                    sb.append(c.baby() ? "young" : "adult").append(String.format(" w%.2f h%.2f scale %.2f; ", c.getBbWidth(), c.getBbHeight(), c.growthScale()));
                }
                log("terraces sautefailles after 15 s: " + all.size() + " - " + sb);
                ServerPlayer p = sp(server);
                for (var c : all) {
                    if (c.baby()) {
                        float before = (moon.getGameTime() - c.bornAt) / 24000.0F;
                        c.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                        log(String.format("terraces young fed: grown %.3f -> %.3f", before, (moon.getGameTime() - c.bornAt) / 24000.0F));
                    } else {
                        var r = c.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                        log("terraces parent fed again during its rest: " + r);
                    }
                }
            });
            return 1;
        });
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 25.0F;
            aiming = true;
            return teleport(mc2, new Vec3(x - 4.5, by + 2.5, z + 3.5)) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "terraces_young"));
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var c : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x, by, z, x, by, z).inflate(24),
                        e -> e.baby())) {
                    c.bornAt = moon.getGameTime() - 23000;
                }
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                for (var c : moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x, by, z, x, by, z).inflate(24),
                        e -> e.baby())) {
                    log(String.format("terraces young near grown: w%.2f scale %.2f", c.getBbWidth(), c.growthScale()));
                    c.bornAt = moon.getGameTime() - 24001;
                }
            });
            return 40;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var all = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x, by, z, x, by, z).inflate(24),
                        e -> e.species().id.equals("sautefaille_du_croissant"));
                StringBuilder sb = new StringBuilder();
                for (var c : all) {
                    sb.append(c.baby() ? "young" : "adult").append(String.format(" w%.2f; ", c.getBbWidth()));
                }
                log("terraces after growing up: " + sb);
                // drops: an adult, a burning adult, a young
                var adult = all.isEmpty() ? put(moon, "sautefaille_du_croissant", bx - 6.5, by, bz + 12.5, 0.0F) : all.get(0);
                adult.hurt(moon.damageSources().playerAttack(p), 10000.0F);
                var burning = put(moon, "sautefaille_du_croissant", bx - 9.5, by, bz + 12.5, 0.0F);
                burning.setSecondsOnFire(5);
                burning.hurt(moon.damageSources().playerAttack(p), 10000.0F);
                var young = put(moon, "sautefaille_du_croissant", bx - 12.5, by, bz + 12.5, 0.0F);
                young.setBaby(true);
                young.hurt(moon.damageSources().playerAttack(p), 10000.0F);
                log("terraces drops: adult " + dropsAround(moon, adult.position(), 2.0) + ", burning " + dropsAround(moon, burning.position(), 2.0)
                        + ", young " + dropsAround(moon, young.position(), 2.0));
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
                // 5. the Loup des iles: taming, sitting, the whistle, the harness, the brush
                var wolf = put(moon, "loup_des_iles", bx + 6.5, by, bz - 9.5, 0.0F);
                p.teleportTo(moon, bx + 6.5, by, bz - 11.5, 0.0F, 10.0F);
                // v2.24.0: standing (no longer crouching), an Overworld cod
                hold(p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COD, 30));
                int tries = 0;
                while (wolf.owner == null && tries < 30) {
                    wolf.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                    tries++;
                }
                log("terraces wolf tamed standing with cod: " + (wolf.owner != null) + " after " + tries + " fish (one chance in three)");
                hold(p, net.minecraft.world.item.ItemStack.EMPTY);
                wolf.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("terraces wolf sits: " + wolf.sitting + ", clip after a second: see the next line");
                sitting[0] = wolf;
                hold(p, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.HARNAIS.get()));
                var hr = dev.behemothmoon.registry.RegolithFarm.HARNAIS.get().interactLivingEntity(p.getMainHandItem(), p, wolf, net.minecraft.world.InteractionHand.MAIN_HAND);
                log(String.format("terraces harness: %s, armour %.1f, max health %.1f", hr, wolf.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR),
                        wolf.getMaxHealth()));
                hold(p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BRUSH));
                wolf.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                wolf.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("terraces brushed twice: " + dropsAround(moon, wolf.position(), 3.0));
                // the player walks 16 blocks off, the wolf sitting; then the whistle
                p.teleportTo(moon, bx - 9.5, by, bz - 9.5, 0.0F, 10.0F);
            });
            return 40;
        });
        // the sitting wolf, seen from 3 blocks (v2.24.1: its "assis" pose)
        STEPS.add(mc2 -> {
            // from its side, 3.5 blocks off, a little above
            Vec3 w = sitting[0] != null ? sitting[0].position() : new Vec3(x + 7.5, by, z - 3.5);
            float wy = sitting[0] != null ? sitting[0].getYRot() : 0.0F;
            Vec3 side = Vec3.directionFromRotation(0.0F, wy + 90.0F).scale(3.5);
            Vec3 cam = w.add(side).add(0.0, 1.4, 0.0);
            yaw = (float) Math.toDegrees(Math.atan2(-(w.x - cam.x), w.z - cam.z));
            pitch = 15.0F;
            aiming = true;
            return teleport(mc2, cam) ? 40 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "terraces_wolf_sitting"));
        STEPS.add(mc2 -> {
            aiming = false;
            server.executeBlocking(() -> sp(server).teleportTo(server.getLevel(Behemoon.LEVEL), bx - 9.5, by, bz - 9.5, 0.0F, 10.0F));
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var wolves = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(30), e -> e.owner != null);
                if (sitting[0] != null) {
                    log("terraces sitting wolf clip: " + sitting[0].clip());
                }
                log("terraces sitting wolf after 5 s: distance " + (wolves.isEmpty() ? "-" : String.format("%.1f", wolves.get(0).distanceTo(p))) + " clip "
                        + (wolves.isEmpty() ? "-" : wolves.get(0).clip()));
                hold(p, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.SIFFLET.get()));
                p.getMainHandItem().use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND);
            });
            return 160;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var wolves = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, p.getBoundingBox().inflate(30), e -> e.owner != null);
                log("terraces wolf 8 s after the whistle: distance " + (wolves.isEmpty() ? "-" : String.format("%.1f", wolves.get(0).distanceTo(p))) + ", sitting "
                        + (!wolves.isEmpty() && wolves.get(0).sitting));
                // 6. moults and deaths
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
                p.setGameMode(GameType.CREATIVE);
                long now = moon.getGameTime();
                var voilier = put(moon, "voilier_des_brisants", bx + 7.5, by - 3, bz + 9.5, 0.0F);
                var meduse = put(moon, "meduse_lanterne", bx + 8.5, by - 2, bz + 8.5, 0.0F);
                var retourne = put(moon, "retourne_galet", bx - 10.5, by, bz + 10.5, 0.0F);
                var fende = put(moon, "fendecume", bx - 6.5, by, bz + 0.5, 0.0F);
                moults[0] = fende;
                for (var c : new dev.behemothmoon.creature.BehemoonCreature[]{voilier, meduse, retourne, fende}) {
                    c.mueNext = now + 20;
                }
            });
            return 80;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var fe = moults[0];
                log("terraces moults: pool " + dropsAround(moon, new Vec3(x + 8, by - 3, z + 8), 6.0) + ", retourne " + dropsAround(moon, new Vec3(x - 10, by, z + 10), 6.0)
                        + ", fendecume " + (fe == null ? "-" : dropsAround(moon, fe.position(), 4.0) + String.format(" (at %s, %.1f from its refuge, alive %s)",
                        fe.blockPosition().toShortString(), fe.home == null ? -1.0 : fe.position().distanceTo(Vec3.atCenterOf(fe.home)), fe.isAlive())));
                var kraken = put(moon, "kraken_des_profondeurs", bx + 8.5, by - 3, bz + 8.5, 0.0F);
                kraken.hurt(moon.damageSources().playerAttack(p), 100000.0F);
                log("terraces kraken dead: " + dropsAround(moon, kraken.position(), 6.0));
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
                // 7. the fins, the seeds of an explorer, the feeder broken full
                command(server, "item replace entity @p armor.feet with behemothmoon:palmes_des_criques");
                int before = count(p, dev.behemothmoon.registry.RegolithFarm.GRAINES_SEIGLE.get());
                var tr = dev.behemothmoon.registry.ModEntities.CRESCENT_TRAVELLER.get().create(moon);
                tr.moveTo(bx + 2.5, by, bz - 8.5, 0.0F, 0.0F);
                moon.addFreshEntity(tr);
                hold(p, net.minecraft.world.item.ItemStack.EMPTY);
                tr.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                int once = count(p, dev.behemothmoon.registry.RegolithFarm.GRAINES_SEIGLE.get());
                tr.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("terraces explorer gift: seeds " + before + " -> " + once + " -> " + count(p, dev.behemothmoon.registry.RegolithFarm.GRAINES_SEIGLE.get())
                        + " (once only), cuttings " + count(p, dev.behemothmoon.registry.RegolithFarm.BOUTURE_PRUNELLIER.get()));
                tr.discard();
                BlockPos feeder = new BlockPos(bx, by, bz + 4);
                hold(p, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.GRAINES_SEIGLE.get(), 3));
                for (int i = 0; i < 3; i++) {
                    moon.getBlockState(feeder).use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND, hitAt(feeder));
                }
                p.setGameMode(GameType.SURVIVAL);
                moon.destroyBlock(feeder, true, p);
                log("terraces feeder with 3 seeds broken: " + dropsAround(moon, Vec3.atCenterOf(feeder), 2.5));
                p.setGameMode(GameType.CREATIVE);
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            if (mc2.screen != null) {
                mc2.setScreen(null); // the explorer's dialogue
            }
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log(String.format("terraces fins worn: swim speed %.2f", p.getAttributeValue(net.minecraftforge.common.ForgeMod.SWIM_SPEED.get())));
                command(server, "item replace entity @p armor.feet with minecraft:air");
                // the real Fusants and a Pelerin swimming by the deep spot, a second before the casts
                if (deep[0] != null) {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    Vec3 o = Vec3.atCenterOf(deep[0]);
                    for (int i = 0; i < 3; i++) {
                        put(moon, "fusant_amethyste", o.x + i, o.y - 2, o.z + 1, 0.0F);
                    }
                    put(moon, "voilier_des_brisants", o.x - 3, o.y - 3, o.z, 0.0F);
                }
            });
            return 30;
        });
        // 8. fishing: each spot's table, 400 casts each; the bait; a real Fusant taken
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                var table = server.getLootData().getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.FISHING);
                var hook0 = new net.minecraft.world.entity.projectile.FishingHook(p, moon, 0, 0);
                if (deep[0] != null) {
                    Vec3 o = Vec3.atCenterOf(deep[0]);
                    var near = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(o, o).inflate(10), e -> e.isAlive());
                    var fus = near.stream().filter(e -> e.species().id.equals("fusant_amethyste")).toList();
                    var sail = near.stream().filter(e -> e.species().id.equals("voilier_des_brisants")).findFirst().orElse(null);
                    log("terraces deep spot, quiet: " + dev.behemothmoon.farm.RegolithFishingModifier.spot(moon, o));
                    if (sail != null && !fus.isEmpty()) {
                        sail.hunting = fus.get(0);
                        log("terraces deep spot, a Voilier hunting the Fusants within 10 blocks: " + dev.behemothmoon.farm.RegolithFishingModifier.spot(moon, o));
                        sail.hunting = null;
                        sail.discard();
                    }
                    int before = fus.size();
                    int taken = 0;
                    for (int i = 0; i < 40; i++) {
                        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(moon)
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, o)
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FISHING_ROD))
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, hook0)
                                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.FISHING);
                        for (var it : table.getRandomItems(params)) {
                            if (it.is(dev.behemothmoon.registry.RegolithFarm.FUSANT_CRU.get())) {
                                taken++;
                            }
                        }
                    }
                    int left = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(o, o).inflate(12),
                            e -> e.species().id.equals("fusant_amethyste") && e.isAlive()).size();
                    log("terraces real fusants: " + before + " swimming within 10 blocks, " + taken + " fusants caught, " + left + " left in the water");
                }
                hook0.discard();
                java.util.List<Object[]> spots = new java.util.ArrayList<>();
                if (reefAt[0] != null) {
                    spots.add(new Object[]{"reef", Vec3.atCenterOf(reefAt[0])});
                }
                if (deep[0] != null) {
                    spots.add(new Object[]{"deep", Vec3.atCenterOf(deep[0])});
                }
                if (shallow[0] != null) {
                    BlockPos w = null;
                    for (BlockPos q : BlockPos.betweenClosed(shallow[0].offset(-3, -2, -3), shallow[0].offset(3, 0, 3))) {
                        if (moon.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER) && !moon.getFluidState(q.above()).is(net.minecraft.tags.FluidTags.WATER)) {
                            w = q.immutable();
                            break;
                        }
                    }
                    if (w != null) {
                        spots.add(new Object[]{"shore", Vec3.atCenterOf(w)});
                    }
                }
                spots.add(new Object[]{"pool on the terrace (isolated)", new Vec3(x - 9, by - 1, z - 6)});
                for (Object[] s : spots) {
                    Vec3 o = (Vec3) s[1];
                    var hook = new net.minecraft.world.entity.projectile.FishingHook(p, moon, 0, 0);
                    hook.setPos(o);
                    java.util.Map<String, Integer> n = new java.util.TreeMap<>();
                    for (int i = 0; i < 400; i++) {
                        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(moon)
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, o)
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FISHING_ROD))
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, hook)
                                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.FISHING);
                        for (var it : table.getRandomItems(params)) {
                            n.merge(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it.getItem()).getPath(), 1, Integer::sum);
                        }
                    }
                    log("terraces fishing " + s[0] + " -> spot " + dev.behemothmoon.farm.RegolithFishingModifier.spot(moon, o) + ": " + n);
                }
                // the bait at the reef: 200 casts with 64 baits in the off hand
                Vec3 reef = reefAt[0] != null ? Vec3.atCenterOf(reefAt[0]) : new Vec3(x + 8, by - 1, z + 8);
                var hook = new net.minecraft.world.entity.projectile.FishingHook(p, moon, 0, 0);
                hook.setPos(reef);
                p.setGameMode(GameType.SURVIVAL);
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.APPAT.get(), 64));
                int voiliers = 0, fish = 0;
                for (int i = 0; i < 200 && !p.getOffhandItem().isEmpty(); i++) {
                    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(moon)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, reef)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FISHING_ROD))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, hook)
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.FISHING);
                    for (var it : table.getRandomItems(params)) {
                        if (it.is(dev.behemothmoon.registry.RegolithFarm.RAW_FISH)) {
                            fish++;
                        }
                        if (it.is(dev.behemothmoon.registry.RegolithFarm.VOILIER_CRU.get())) {
                            voiliers++;
                        }
                    }
                }
                log("terraces bait at the reef: baits left " + p.getOffhandItem().getCount() + "/64 after " + fish + " fish, voiliers " + voiliers);
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.setGameMode(GameType.CREATIVE);
                hook.discard();
            });
            return 20;
        });
        // 9. the sail: 8 s ahead without it, then 8 s with it, on a straight channel; speed over the last 2 s each time
        for (int pass = 0; pass < 2; pass++) {
            int ps = pass;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    ServerPlayer p = sp(server);
                    if (boat[0] != null) {
                        p.stopRiding();
                        boat[0].discard();
                    }
                    var b = new dev.behemothmoon.entity.MoonBoat(moon, bx + 20.5, by - 0.12, bz + 20.5, 1);
                    b.setYRot(0.0F);
                    b.setSail(ps == 1);
                    moon.addFreshEntity(b);
                    boat[0] = b;
                    p.setGameMode(GameType.SURVIVAL);
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.teleportTo(moon, bx + 20.5, by + 0.5, bz + 19.0, 0.0F, 10.0F);
                });
                aiming = false;
                return 20;
            });
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer p = sp(server);
                    boolean ok = p.startRiding(boat[0], true);
                    log("terraces boat mounted: " + ok + ", vehicle " + p.getVehicle() + ", boat at " + BlockPos.containing(boat[0].position()).toShortString()
                            + ", in water " + boat[0].isInWater());
                });
                return 20;
            });
            STEPS.add(mc2 -> {
                log("terraces boat, client side: vehicle " + (mc2.player == null ? "-" : mc2.player.getVehicle()));
                if (mc2.player != null) {
                    mc2.player.input = new net.minecraft.client.player.Input() {
                        @Override
                        public void tick(boolean slow, float f) {
                            up = true;
                            forwardImpulse = 1.0F;
                        }
                    };
                }
                return 120;
            });
            STEPS.add(mc2 -> {
                if (mc2.player != null && mc2.player.getVehicle() != null) {
                    run[0] = mc2.player.getVehicle().getZ();
                    run[1] = mc2.level.getGameTime();
                    return 80;
                } else {
                    log("terraces boat after 6 s: the player is not in the boat (client " + (mc2.player == null ? "-" : mc2.player.position()) + ", server vehicle "
                            + sp(server).getVehicle() + ", boat " + (boat[0] == null ? "-" : boat[0].position() + " alive " + boat[0].isAlive()) + ")");
                }
                return 40;
            });
            STEPS.add(mc2 -> {
                if (mc2.player != null && mc2.player.getVehicle() instanceof dev.behemothmoon.entity.MoonBoat b) {
                    double v = (b.getZ() - run[0]) / Math.max(1, mc2.level.getGameTime() - run[1]);
                    run[2 + ps] = v;
                    log(String.format("terraces boat %s: %.4f blocks a tick over %d ticks, now %.4f (wind %.2f, sail %s)", ps == 0 ? "without a sail" : "with the sail", v,
                            mc2.level.getGameTime() - (long) run[1], b.getDeltaMovement().horizontalDistance(), b.wind, b.hasSail())
                            + (ps == 1 ? String.format(", ratio %.3f (expected about 1.12)", v / Math.max(1.0E-4, run[2])) : ""));
                }
                if (ps == 1) {
                    mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                }
                return 10;
            });
            if (pass == 1) {
                STEPS.add(mc2 -> shot(mc2, "terraces_sail"));
                // the pilot's own view: the way ahead clear, the sail above (v2.24.0)
                STEPS.add(mc2 -> {
                    mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                    if (mc2.player != null) {
                        mc2.player.setXRot(0.0F);
                    }
                    return 10;
                });
                STEPS.add(mc2 -> shot(mc2, "terraces_sail_pilot"));
                STEPS.add(mc2 -> {
                    if (mc2.player != null) {
                        mc2.player.setXRot(-40.0F);
                    }
                    return 10;
                });
                STEPS.add(mc2 -> shot(mc2, "terraces_sail_pilot_up"));
                STEPS.add(mc2 -> {
                    mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                    if (mc2.player != null) {
                        mc2.player.setXRot(15.0F);
                    }
                    return 10;
                });
                STEPS.add(mc2 -> shot(mc2, "terraces_sail_front"));
            }
        }
        STEPS.add(mc2 -> {
            if (mc2.player != null) {
                mc2.player.input = new net.minecraft.client.player.KeyboardInput(mc2.options);
            }
            mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                p.stopRiding();
                if (boat[0] != null) {
                    // broken, the boat gives back its sail
                    boat[0].hurt(server.getLevel(Behemoon.LEVEL).damageSources().playerAttack(p), 1000.0F);
                    log("terraces sailed boat broken: " + dropsAround(server.getLevel(Behemoon.LEVEL), boat[0].position(), 3.0));
                }
            });
            return 20;
        });
        // 10. the grapple, under water in the channel: aimed at a block 10 blocks ahead
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                armoured(p);
                command(server, String.format("setblock %d %d %d minecraft:stone", bx + 20, by - 2, bz + 50));
                p.teleportTo(moon, bx + 20.5, by - 2, bz + 40.5, 0.0F, 0.0F);
                run[0] = p.getZ();
            });
            return 20;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                p.setYRot(0.0F);
                p.setXRot(8.0F);
                hold(p, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.GRAPPIN.get()));
                var r = p.getMainHandItem().use(moon, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                log("terraces grapple thrown: " + r.getResult() + ", in water " + p.isInWater() + ", from z " + String.format("%.1f", p.getZ()));
            });
            return 30;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer p = sp(server);
                log(String.format("terraces grapple after 1.5 s: z %.1f (moved %.1f towards the block at z %d)", p.getZ(), p.getZ() - run[0], bz + 50));
                p.setGameMode(GameType.CREATIVE);
            });
            return 1;
        });
        // 11. two wild wolves set on a player 15 blocks away: they run (clip course), faster than they walk
        double[] wolfAt = new double[3];
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
                var w1 = put(moon, "loup_des_iles", bx - 10.5, by, bz + 10.5, 0.0F);
                var w2 = put(moon, "loup_des_iles", bx - 9.5, by, bz + 11.5, 0.0F);
                ServerPlayer p = sp(server);
                armoured(p);
                p.teleportTo(moon, bx + 0.5, by, bz + 0.5, 0.0F, 0.0F);
                w1.setTarget(p);
                w2.setTarget(p);
            });
            return 15;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var w = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp(server).getBoundingBox().inflate(30), e -> e.species().id.equals("loup_des_iles"));
                if (!w.isEmpty()) {
                    wolfAt[0] = w.get(0).getX();
                    wolfAt[1] = w.get(0).getZ();
                    wolfAt[2] = moon.getGameTime();
                    log("terraces wolf chasing: clip " + w.get(0).clip() + ", distance " + String.format("%.1f", w.get(0).distanceTo(sp(server))));
                }
            });
            return 10;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                var w = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, sp(server).getBoundingBox().inflate(30), e -> e.species().id.equals("loup_des_iles"));
                if (!w.isEmpty()) {
                    var c = w.get(0);
                    double d = Math.hypot(c.getX() - wolfAt[0], c.getZ() - wolfAt[1]) / Math.max(1, moon.getGameTime() - wolfAt[2]) * 20.0;
                    log(String.format("terraces wolf chasing 0.5 s later: clip %s, %.2f blocks a second (walk %.2f), distance %.1f", c.clip(), d,
                            c.species().walkSpeed, c.distanceTo(sp(server))));
                }
            });
            return 60;
        });
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                log("terraces wolves on the player: " + HEARD.entrySet().stream().filter(e -> e.getKey().contains("player hurt")).toList()
                        + ", player hp " + Math.round(sp(server).getHealth()));
                sp(server).setGameMode(GameType.CREATIVE);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..30]", bx, by, bz));
            });
            return 1;
        });
        // 12. v2.24.0 - the sail set down like a banner (standing on a block, hung on a wall), and a filled feeder that draws
        // the Moonpeckers of the trees around
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                ServerPlayer p = sp(server);
                command(server, String.format("kill @e[type=!player,x=%d,y=%d,z=%d,distance=..40]", bx, by, bz));
                p.setGameMode(GameType.SURVIVAL);
                // a wall to hang it on
                command(server, String.format("fill %d %d %d %d %d %d behemothmoon:crescent_planks", bx - 12, by, bz - 12, bx - 8, by + 3, bz - 12));
                var sail = new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.RegolithFarm.VOILE.get());
                p.teleportTo(moon, bx - 6.5, by, bz - 14.5, 0.0F, 30.0F); // facing south: the standing sail turns to face north, towards the camera
                hold(p, sail.copy());
                BlockPos ground = new BlockPos(bx - 6, by - 1, bz - 9);
                var r1 = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), net.minecraft.core.Direction.UP, ground, false)));
                hold(p, sail.copy());
                BlockPos wallAt = new BlockPos(bx - 10, by + 2, bz - 12);
                var r2 = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(wallAt).add(0, 0, -0.5), net.minecraft.core.Direction.NORTH, wallAt, false)));
                log("terraces sail set down: standing " + r1 + " " + moon.getBlockState(ground.above()) + ", on the wall " + r2 + " " + moon.getBlockState(wallAt.north()));
                p.setGameMode(GameType.CREATIVE);
                // the feeder, filled, and no bird within 24 blocks: RegolithLife sends one or two from the trees
                command(server, String.format("setblock %d %d %d behemothmoon:mangeoire_croissant[grains=4,garnie=true]", bx, by, bz + 4));
                command(server, String.format("fill %d %d %d %d %d %d minecraft:oak_leaves[persistent=true]", bx + 10, by + 2, bz + 10, bx + 12, by + 3, bz + 12));
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
                p.teleportTo(moon, bx - 4.5, by, bz - 10.5, 0.0F, 10.0F);
            });
            return setTime(mc2, BASE_DAY + 4000); // by day: the Moonpeckers fly by day
        });
        STEPS.add(mc2 -> {
            yaw = 18.0F;
            pitch = 12.0F;
            aiming = true;
            return teleport(mc2, new Vec3(x - 5.5, by + 2.5, z - 19.5)) ? 80 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "terraces_sail_deco"));
        for (int k = 1; k <= 4; k++) {
            int kk = k;
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    var st = moon.getBlockState(new BlockPos(bx, by, bz + 4));
                    var birds = moon.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new net.minecraft.world.phys.AABB(x, by, z + 4, x, by, z + 4).inflate(26),
                            e -> e.species().id.equals("picore_lune"));
                    StringBuilder on = new StringBuilder();
                    for (var b : birds) {
                        double ox = b.getX() - bx, oz = b.getZ() - (bz + 4), oy = b.getY() - by;
                        if (ox > -0.2 && ox < 1.2 && oz > -0.2 && oz < 1.2 && oy > 0.6 && oy < 1.2) {
                            on.append(String.format("(%.2f,%.2f,%.2f %s) ", ox, oy, oz, b.clip()));
                        }
                    }
                    log("terraces feeder alone +" + (kk * 20) + " s: grains " + (st.hasProperty(dev.behemothmoon.farm.MangeoireBlock.GRAINS) ? st.getValue(dev.behemothmoon.farm.MangeoireBlock.GRAINS) : -1)
                            + ", Moonpeckers within 26: " + birds.size() + ", on the feeder (x, y, z in the block): " + on);
                });
                return 400;
            });
        }
        STEPS.add(mc2 -> {
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            return 1;
        });
        // 13. the beacon at night
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 18000));
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 50.0F;
            aiming = true;
            return teleport(mc2, new Vec3(x + 8.5, by + 3, z + 4.5)) ? 100 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "terraces_balise_night"));
    }

    private static void farm(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        int[] base = new int[3];
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            int bx = (int) Math.floor(SITES[0].x), bz = (int) Math.floor(SITES[0].z);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    moon.getChunk((bx >> 4) + dx, (bz >> 4) + dz); // loaded before reading its height (CI flake: y=4)
                }
            }
            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            base[0] = bx;
            base[1] = y;
            base[2] = bz;
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            server.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
            command(server, "kill @e[type=!player]");
            String f = "fill %d %d %d %d %d %d %s";
            command(server, String.format(f, bx - 12, y - 3, bz - 12, bx + 12, y - 2, bz + 12, "behemothmoon:selenian_soil"));
            command(server, String.format(f, bx - 12, y - 1, bz - 12, bx + 12, y - 1, bz + 12, "behemothmoon:selenian_grass_block"));
            command(server, String.format(f, bx - 12, y, bz - 12, bx + 12, y + 12, bz + 12, "air"));
            // rows of tilled earth, water at their ends
            for (int row = 0; row < 4; row++) {
                int z = bz - 6 + row * 3;
                command(server, String.format(f, bx - 8, y - 1, z, bx + 8, y - 1, z, "minecraft:farmland[moisture=7]"));
                command(server, String.format("setblock %d %d %d water", bx - 9, y - 1, z));
            }
            for (int a = 0; a < 8; a++) {
                command(server, String.format("setblock %d %d %d behemothmoon:orge_ilun_culture[age=%d]", bx - 8 + a * 2, y, bz - 6, a));
            }
            for (int a = 0; a < 4; a++) {
                command(server, String.format("setblock %d %d %d behemothmoon:navet_nacre_culture[age=%d]", bx - 8 + a * 3, y, bz - 3, a));
                command(server, String.format("setblock %d %d %d minecraft:oak_fence", bx - 8 + a * 3, y, bz + 1));
                command(server, String.format("setblock %d %d %d minecraft:oak_fence", bx - 8 + a * 3, y + 1, bz + 1));
                command(server, String.format("setblock %d %d %d behemothmoon:feve_treille_culture[age=%d]", bx - 8 + a * 3, y, bz, a));
                command(server, String.format("setblock %d %d %d behemothmoon:melon_lanterne_tige[age=%d]", bx - 8 + a * 3, y, bz + 3, a));
            }
            command(server, String.format("setblock %d %d %d behemothmoon:melon_lanterne", bx + 5, y, bz + 3));
            command(server, String.format("setblock %d %d %d behemothmoon:melon_lanterne_tige_liee[facing=east]", bx + 4, y, bz + 3));
            // the frond's ages in a pool
            command(server, String.format(f, bx + 2, y - 2, bz + 6, bx + 9, y - 1, bz + 8, "water"));
            for (int a = 0; a < 4; a++) {
                command(server, String.format("setblock %d %d %d behemothmoon:lumen_frond[age=%d]", bx + 3 + a * 2, y - 2, bz + 7, a));
            }
            command(server, String.format("setblock %d %d %d behemothmoon:balise_echo[facing=north,lit=false]", bx - 4, y, bz + 7));
            command(server, String.format("setblock %d %d %d behemothmoon:balise_echo[facing=north,lit=true]", bx - 2, y, bz + 7));
        });
        double x = base[0] + 0.5, z = base[2] + 0.5;
        int y = base[1];
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 4000));
        Object[][] cams = {
                {"farm_overview", new Vec3(x, y + 9, z - 16), 0.0F, 30.0F},
                {"farm_barley", new Vec3(x - 1, y + 2.2, z - 10), 0.0F, 15.0F},
                {"farm_rows", new Vec3(x - 2, y + 3.5, z - 5.5), 0.0F, 25.0F},
                {"farm_pool", new Vec3(x + 6, y + 2.5, z + 3.5), 0.0F, 40.0F},
        };
        for (Object[] cam : cams) {
            STEPS.add(mc2 -> {
                yaw = (Float) cam[2];
                pitch = (Float) cam[3];
                aiming = true;
                return teleport(mc2, (Vec3) cam[1]) ? 220 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, (String) cam[0]));
        }
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 18000));
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 30.0F;
            aiming = true;
            return teleport(mc2, new Vec3(x, y + 6, z - 8)) ? 80 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "farm_night"));
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 4000));
        // the chestplate, worn on the ground
        STEPS.add(mc2 -> {
            command(server, "item replace entity @p armor.chest with behemothmoon:plastron_envol_jade");
            aiming = false;
            mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            return teleport(mc2, new Vec3(x + 9, y, z - 9)) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "plastron_ground_back"));
        STEPS.add(mc2 -> {
            mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            return 20;
        });
        STEPS.add(mc2 -> shot(mc2, "plastron_ground_front"));
        // gliding: wings open; then the same glide with elytra, for the speed
        double[] gl = new double[6];
        for (String chest : new String[]{"plastron_envol_jade", "minecraft:elytra"}) {
            boolean ours = chest.startsWith("plastron");
            STEPS.add(mc2 -> {
                command(server, "item replace entity @p armor.chest with " + (ours ? "behemothmoon:" : "") + chest);
                mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                yaw = 0.0F;
                pitch = 15.0F;
                aiming = true;
                return teleport(mc2, new Vec3(x, y + 70, z - 60)) ? 40 : 1;
            });
            STEPS.add(mc2 -> {
                // let it fall: no creative flight on either side
                server.executeBlocking(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    sp.getAbilities().flying = false;
                    sp.onUpdateAbilities();
                });
                mc2.player.getAbilities().flying = false;
                // keep the view fixed (south, nose 15 degrees down) but let the body move
                freeMotion = true;
                return 6;
            });
            STEPS.add(mc2 -> {
                mc2.player.startFallFlying();
                mc2.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc2.player,
                        net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                gl[ours ? 0 : 3] = mc2.player.getX();
                gl[ours ? 1 : 4] = mc2.player.getY();
                gl[ours ? 2 : 5] = mc2.player.getZ();
                log("farm: glide start with " + chest + " at " + mc2.player.blockPosition().toShortString() + " flying " + mc2.player.isFallFlying());
                return 20;
            });
            STEPS.add(mc2 -> {
                double d = Math.sqrt(Math.pow(mc2.player.getX() - gl[ours ? 0 : 3], 2) + Math.pow(mc2.player.getY() - gl[ours ? 1 : 4], 2)
                        + Math.pow(mc2.player.getZ() - gl[ours ? 2 : 5], 2));
                log("farm: glide " + chest + ": " + String.format("%.2f", d) + " blocks in about 21 ticks, flying " + mc2.player.isFallFlying());
                return 2;
            });
            if (ours) {
                // the pictures: a short, low glide over the garden, where the world around is drawn
                STEPS.add(mc2 -> {
                    freeMotion = false;
                    server.executeBlocking(() -> {
                        ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                        sp.getAbilities().flying = true;
                        sp.onUpdateAbilities();
                    });
                    // not exactly along the motion: vanilla's glide pose takes acos of (view . motion), NaN at 1 + epsilon
                    yaw = 4.0F;
                    return teleport(mc2, new Vec3(x, y + 36, z - 24)) ? 220 : 1;
                });
                STEPS.add(mc2 -> {
                    server.executeBlocking(() -> {
                        ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                        sp.getAbilities().flying = false;
                        sp.onUpdateAbilities();
                    });
                    mc2.player.getAbilities().flying = false;
                    freeMotion = true;
                    mc2.player.setDeltaMovement(0, -0.3, 0.6);
                    mc2.player.startFallFlying();
                    mc2.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc2.player,
                            net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                    return 8;
                });
                STEPS.add(mc2 -> {
                    log("farm: low glide at " + mc2.player.blockPosition().toShortString() + " flying " + mc2.player.isFallFlying());
                    return shot(mc2, "plastron_glide_plastron");
                });
                STEPS.add(mc2 -> {
                    mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                    return 2;
                });
                STEPS.add(mc2 -> shot(mc2, "plastron_glide_front"));
            }
            STEPS.add(mc2 -> {
                freeMotion = false;
                mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                return 1;
            });
        }
        STEPS.add(mc2 -> {
            mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return 1;
        });
        farmLife(mc, x, y, z);
    }

    /** The den placed by the habitat plan (CI): its floor centre and its opening. */
    private static Vec3 denAt;
    private static Vec3 denDir;

    private static void habitat(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        int[] base = new int[3];
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            int bx = (int) Math.floor(SITES[0].x), bz = (int) Math.floor(SITES[0].z);
            for (int dx = -48; dx <= 48; dx += 16) {
                for (int dz = -48; dz <= 48; dz += 16) {
                    moon.getChunk((bx + dx) >> 4, (bz + dz) >> 4);
                }
            }
            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            base[0] = bx;
            base[1] = y;
            base[2] = bz;
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            command(server, "kill @e[type=!player]");
            String f = "fill %d %d %d %d %d %d %s";
            command(server, String.format(f, bx - 24, y - 6, bz - 24, bx + 24, y - 2, bz + 24, "behemothmoon:selenian_soil"));
            command(server, String.format(f, bx - 24, y - 1, bz - 24, bx + 24, y - 1, bz + 24, "behemothmoon:selenian_grass_block"));
            for (int k = 0; k < 4; k++) {
                command(server, String.format(f, bx - 24, y + k * 8, bz - 24, bx + 24, y + k * 8 + 7, bz + 24, "air"));
            }
            // the pond: 3 deep, with a shallow edge (1 deep) and lumen fronds at the bottom
            command(server, String.format(f, bx + 4, y - 3, bz - 6, bx + 13, y - 1, bz + 5, "water"));
            command(server, String.format(f, bx + 2, y - 1, bz - 6, bx + 3, y - 1, bz + 5, "water"));
            for (int[] fr : new int[][]{{6, -4}, {9, 2}, {12, -1}, {5, 3}}) {
                command(server, String.format("setblock %d %d %d behemothmoon:lumen_frond", bx + fr[0], y - 3, bz + fr[1]));
            }
            // a jade tree, and the gallery: a block of stone with a lit corridor
            command(server, String.format("place feature behemothmoon:behemoon/jade_tree %d %d %d", bx - 10, y, bz - 6));
            // v2.18.1: a great jade with its den (forced by -Dbehemothmoon.den.always in this plan)
            System.setProperty("behemothmoon.den.always", "true");
            command(server, String.format(f, bx - 50, y - 1, bz - 16, bx - 25, y - 1, bz + 16, "behemothmoon:selenian_grass_block"));
            command(server, String.format(f, bx - 50, y, bz - 16, bx - 25, y + 30, bz + 16, "air"));
            command(server, String.format("place feature behemothmoon:behemoon/jade_giant %d %d %d", bx - 38, y, bz));
            System.clearProperty("behemothmoon.den.always");
            denAt = dev.behemothmoon.worldgen.GiantJadeTreeFeature.lastDen;
            denDir = dev.behemothmoon.worldgen.GiantJadeTreeFeature.lastDenDir;
            log("habitat: den at " + denAt + " opening " + denDir);
            command(server, String.format(f, bx - 22, y, bz + 8, bx - 12, y + 5, bz + 22, "behemothmoon:lunar_stone"));
            command(server, String.format(f, bx - 19, y, bz + 9, bx - 15, y + 2, bz + 21, "air"));
            command(server, String.format(f, bx - 17, y + 2, bz + 11, bx - 17, y + 2, bz + 19, "minecraft:light[level=12]"));
        });
        double x = base[0] + 0.5, z = base[2] + 0.5;
        int y = base[1];
        String sum = "summon behemothmoon:%s %.2f %.2f %.2f {PersistenceRequired:1b%s}";
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 4000));
        STEPS.add(mc2 -> {
            String[] herd = {"valcorne_male", "valcorne_femelle", "valcorne_femelle", "valcorne_petit", "valcorne_male"};
            for (int i = 0; i < herd.length; i++) {
                command(server, String.format(sum, "valcorne", x - 6 + i * 2.5, (double) y, z - 2 + (i % 2) * 3.0, ",Variant:\"" + herd[i] + "\""));
            }
            for (int i = 0; i < 8; i++) {
                command(server, String.format(sum, "poisson_de_jade", x + 8 + (i % 4) * 0.8, y - 2.0, z - 2 + (i / 4) * 0.8, ""));
            }
            for (int i = 0; i < 5; i++) {
                command(server, String.format(sum, "deux_rames", x + 10.5, y - 2.5, z + 2 + i * 0.6, ""));
            }
            command(server, String.format(sum, "echassier_ilun", x + 2.5, (double) y - 1, z - 3, ""));
            command(server, String.format(sum, "echassier_ilun", x + 3.0, (double) y - 1, z + 2, ""));
            command(server, String.format(sum, "sonde_roche", x - 17, (double) y, z + 14, ""));
            command(server, String.format(sum, "sonde_roche", x - 16.5, (double) y, z + 18, ""));
            command(server, String.format(sum, "lynx_du_val", x - 4, (double) y, z - 14, ""));
            command(server, String.format(sum, "dragon_de_jade", x + 10, (double) y, z + 16, ""));
            for (int i = 0; i < 3; i++) {
                command(server, String.format(sum, "oriflamme_du_val", x - 2 + i * 2.0, y + 8.0 + i, z + 8, ""));
            }
            return 20;
        });
        STEPS.add(mc2 -> {
            // the Plieurs on the top of the tree's canopy
            server.executeBlocking(() -> {
                ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                int n = 0;
                // the highest leaves with air above, anywhere around the tree (whatever its exact shape)
                java.util.List<BlockPos> tops = new java.util.ArrayList<>();
                for (int dx = -7; dx <= 7; dx++) {
                    for (int dz = -7; dz <= 7; dz++) {
                        for (int h = y + 25; h > y + 1; h--) {
                            BlockPos q = new BlockPos((int) Math.floor(x - 10 + dx), h, (int) Math.floor(z - 6 + dz));
                            if (moon.getBlockState(q).is(net.minecraft.tags.BlockTags.LEAVES)) {
                                if (moon.getBlockState(q.above()).isAir() && moon.getBlockState(q.above(2)).isAir()) {
                                    tops.add(q.above());
                                }
                                break;
                            }
                        }
                    }
                }
                tops.sort((p1, p2) -> p2.getY() - p1.getY());
                for (BlockPos q : tops) {
                    if (n >= 3) {
                        break;
                    }
                    if (n == 0 || Math.abs(q.getX() - tops.get(0).getX()) + Math.abs(q.getZ() - tops.get(0).getZ()) > n) {
                        command(server, String.format(sum, "plieur_de_cime", q.getX() + 0.5, (double) q.getY(), q.getZ() + 0.5, ""));
                        n++;
                    }
                }
                log("habitat: canopy tops " + tops.size());
                log("habitat: " + n + " plieurs on the canopy");
            });
            return 20;
        });
        Object[][] cams = {
                {"overview", new Vec3(x, y + 16, z - 30), 0.0F, 28.0F},
                {"herd", new Vec3(x - 3, y + 3.5, z - 13), 0.0F, 10.0F},
                {"pond", new Vec3(x + 8, y + 6, z - 10), 0.0F, 38.0F},
                {"underwater", new Vec3(x + 8, y - 2.0, z - 5.5), 0.0F, 5.0F},
                {"tree", new Vec3(x - 10, y + 9, z - 20), 0.0F, 12.0F},
                {"sky", new Vec3(x, y + 4, z - 6), 0.0F, -28.0F},
                {"gallery", new Vec3(x - 17, y + 1.0, z + 9.6), 0.0F, 8.0F},
                {"dragon", new Vec3(x + 10, y + 5, z + 4), 0.0F, 15.0F},
        };
        STEPS.add(mc2 -> {
            // inside the den, looking at the dragon from the foot of the tunnel
            Vec3 d = denAt, dir = denDir;
            if (d == null) {
                return 1;
            }
            Vec3 eye = d.add(dir.scale(6.0)).add(0, 3.5, 0);
            yaw = (float) Math.toDegrees(Math.atan2(dir.x, -dir.z));
            pitch = 20.0F;
            aiming = true;
            return teleport(mc2, eye) ? 300 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "habitat_den_inside"));
        STEPS.add(mc2 -> {
            // the mouth of the tunnel, from outside
            Vec3 d = denAt, dir = denDir;
            if (d == null) {
                return 1;
            }
            Vec3 eye = d.add(dir.scale(27.0)).add(0, 15.0, 0);
            yaw = (float) Math.toDegrees(Math.atan2(dir.x, -dir.z));
            pitch = 30.0F;
            aiming = true;
            return teleport(mc2, eye) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "habitat_den_front"));
        for (int round = 0; round < 3; round++) {
            int r = round;
            for (Object[] cam : cams) {
                STEPS.add(mc2 -> {
                    yaw = (Float) cam[2];
                    pitch = (Float) cam[3];
                    aiming = true;
                    return teleport(mc2, (Vec3) cam[1]) ? (r == 0 ? 160 : 60) : 1;
                });
                STEPS.add(mc2 -> shot(mc2, "habitat_" + cam[0] + "_" + r));
            }
            STEPS.add(mc2 -> 400);
        }
        // night: the herd lies down, the Echassier rests on one leg, the Dragon sleeps
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 17000));
        STEPS.add(mc2 -> 900);
        for (Object[] cam : new Object[][]{cams[0], cams[1], cams[2], cams[7]}) {
            STEPS.add(mc2 -> {
                yaw = (Float) cam[2];
                pitch = (Float) cam[3];
                aiming = true;
                return teleport(mc2, (Vec3) cam[1]) ? 60 : 1;
            });
            STEPS.add(mc2 -> shot(mc2, "habitat_" + cam[0] + "_night"));
        }
        // the pose corrections at work: a Valcorne grazing (muzzle on the grass), the Dragon gliding (wings spread)
        STEPS.add(mc2 -> setTime(mc2, BASE_DAY + 6000));
        double sx = x + 16, sz = z - 16;
        STEPS.add(mc2 -> {
            command(server, String.format(sum, "valcorne", sx, (double) y, sz, ",NoAI:1b,Rotation:[90f,0f],Variant:\"valcorne_male\""));
            command(server, String.format(sum, "dragon_de_jade", sx, y + 6.0, sz + 8, ",NoAI:1b,NoGravity:1b,Rotation:[0f,0f]"));
            command(server, String.format("execute positioned %.2f %d %.2f run behemothmoon creature play \"broute\"", sx, y, sz));
            command(server, String.format("execute positioned %.2f %.2f %.2f run behemothmoon creature play \"plane\"", sx, y + 6.0, sz + 8));
            return 60;
        });
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 5.0F;
            aiming = true;
            return teleport(mc2, new Vec3(sx, y + 1.0, sz - 5.5)) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "habitat_graze_profile"));
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 89.0F;
            aiming = true;
            return teleport(mc2, new Vec3(sx, y + 16.0, sz + 8)) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "habitat_dragon_glide_top"));
        STEPS.add(mc2 -> {
            yaw = 180.0F;
            pitch = 5.0F;
            aiming = true;
            return teleport(mc2, new Vec3(sx, y + 6.5, sz + 17)) ? 60 : 1;
        });
        STEPS.add(mc2 -> shot(mc2, "habitat_dragon_glide_front"));
        STEPS.add(mc2 -> {
            // where each one is, what it plays: the log tells what the shots cannot
            server.executeBlocking(() -> {
                for (var e : server.getLevel(Behemoon.LEVEL).getAllEntities()) {
                    if (e instanceof dev.behemothmoon.creature.BehemoonCreature c) {
                        log("habitat " + c.species().id + " at " + c.blockPosition().toShortString() + " hp " + (int) c.getHealth() + "/" + (int) c.getMaxHealth() + " clip " + c.clip()
                                + (c.isInWater() ? " in water" : "") + (c.onGround() ? " on ground" : ""));
                    }
                }
            });
            return 1;
        });
    }

    // ------------------------------------------------------------------ v2.16.0: the interface (Paliers, Chronicles)

    /** Runs a command as the player (so that screens open on their client). */
    private static void asPlayer(MinecraftServer server, String line) {
        server.executeBlocking(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4), line);
        });
    }

    private static void press(Minecraft mc, int key) {
        if (mc.screen != null) {
            mc.screen.keyPressed(key, 0, 0);
        }
    }

    /**
     * The Paliers menu around the two astral tiers (if Paliers is installed): Legend with Ascendant next, the arrival
     * (advancement behemothmoon:behemoon) giving Ascendant, the reserved victory giving Astral Hero; then the Chronicles
     * open on "The Path" (the Star of Passage). In English, then in French.
     */
    private static void ui(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        boolean paliers = net.minecraftforge.fml.ModList.get().isLoaded("paliers");
        log("paliers installed: " + paliers);
        for (String lang : new String[]{"en_us", "fr_fr"}) {
            STEPS.add(mc2 -> {
                keepScreen = false;
                mc2.setScreen(null);
                mc2.options.hideGui = false;
                if (!mc2.options.languageCode.equals(lang)) {
                    mc2.options.languageCode = lang;
                    mc2.getLanguageManager().setSelected(lang);
                    mc2.reloadResourcePacks();
                    return 400;
                }
                return 20;
            });
            if (paliers) {
                STEPS.add(mc2 -> {
                    asPlayer(server, "advancement revoke @s only behemothmoon:kharzuul_first_victory");
                    asPlayer(server, "advancement revoke @s only behemothmoon:behemoon");
                    asPlayer(server, "paliers set @s 4");
                    return 120;
                });
                STEPS.add(mc2 -> {
                    keepScreen = true;
                    asPlayer(server, "paliers menu");
                    return 40;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_paliers_legend"));
                STEPS.add(mc2 -> {
                    press(mc2, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT);
                    return 20;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_paliers_ascendant_next"));
                STEPS.add(mc2 -> {
                    press(mc2, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT);
                    return 20;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_paliers_hero_next"));
                STEPS.add(mc2 -> {
                    keepScreen = false;
                    mc2.setScreen(null);
                    // the first arrival through the light: Paliers gives Ascendant
                    asPlayer(server, "advancement grant @s only behemothmoon:behemoon");
                    return 50;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_ascendant_title"));
                STEPS.add(mc2 -> {
                    keepScreen = true;
                    asPlayer(server, "paliers menu");
                    return 40;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_paliers_ascendant"));
                STEPS.add(mc2 -> {
                    keepScreen = false;
                    mc2.setScreen(null);
                    asPlayer(server, "advancement grant @s only behemothmoon:kharzuul_first_victory");
                    return 50;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_hero_title"));
                STEPS.add(mc2 -> {
                    keepScreen = true;
                    asPlayer(server, "paliers menu");
                    return 40;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_paliers_hero"));
                STEPS.add(mc2 -> {
                    keepScreen = false;
                    mc2.setScreen(null);
                    asPlayer(server, "paliers");
                    mc2.setScreen(new net.minecraft.client.gui.screens.ChatScreen(""));
                    keepScreen = true;
                    return 30;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_chat_badge"));
            }
            for (int spread = 0; spread < 2; spread++) {
                int at = spread;
                STEPS.add(mc2 -> {
                    keepScreen = true;
                    ChroniclesScreen.openAt("path", at);
                    return 30;
                });
                STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_chronicles_path_" + at));
            }
            STEPS.add(mc2 -> {
                keepScreen = true;
                EmissaryScreen.openPage(5); // talk.6: the Star of Passage
                return 30;
            });
            STEPS.add(mc2 -> shot(mc2, "ui_" + lang + "_emissary"));
        }
        STEPS.add(mc2 -> {
            keepScreen = false;
            mc2.setScreen(null);
            return 5;
        });
    }

    // ------------------------------------------------------------------ v2.13.0: the showcase (armours, items, lights, caves)

    private static void command(MinecraftServer server, String line) {
        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(moon).withSuppressedOutput()
                .withPermission(4), line);
    }

    private static String armour(String head, String chest, String legs, String feet) {
        return "ArmorItems:[{id:\"behemothmoon:" + feet + "\",Count:1b},{id:\"behemothmoon:" + legs + "\",Count:1b},{id:\"behemothmoon:"
                + chest + "\",Count:1b},{id:\"behemothmoon:" + head + "\",Count:1b}]";
    }

    /**
     * A little stage in the Vale: four armour stands (the three full sets, walking, and a mixed set), the doors,
     * trapdoors and boats of the three woods, the ores and the crystals, by day and by night; the tools in the hand and
     * the hotbar; then a great cave under each land, with and without night vision.
     */
    private static void showcase(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        BlockPos[] stage = new BlockPos[1];
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            int bx = (int) Math.floor(SITES[0].x), bz = (int) Math.floor(SITES[0].z);
            moon.getChunk(bx >> 4, bz >> 4);
            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            stage[0] = new BlockPos(bx, y, bz);
            command(server, String.format("fill %d %d %d %d %d %d behemothmoon:polished_lunar_stone", bx - 8, y - 1, bz - 3, bx + 8, y - 1, bz + 11));
            command(server, String.format("fill %d %d %d %d %d %d air", bx - 8, y, bz - 3, bx + 8, y + 9, bz + 11));
            String walk = ",Pose:{LeftLeg:[-28f,0f,0f],RightLeg:[28f,0f,0f],LeftArm:[30f,0f,-8f],RightArm:[-35f,0f,8f]}";
            String[][] sets = {{"selenite_helmet", "selenite_chestplate", "selenite_leggings", "selenite_boots"},
                    {"lunar_silver_helmet", "lunar_silver_chestplate", "lunar_silver_leggings", "lunar_silver_boots"},
                    {"sanguinite_helmet", "sanguinite_chestplate", "sanguinite_leggings", "sanguinite_boots"},
                    {"heliorite_helmet", "heliorite_chestplate", "heliorite_leggings", "heliorite_boots"}};
            String[] swords = {"selenite_sword", "lunar_silver_sword", "sanguinite_sword", "heliorite_sword"};
            for (int i = 0; i < 4; i++) {
                command(server, String.format("summon minecraft:armor_stand %.1f %d %.1f {ShowArms:1b,NoBasePlate:1b,Rotation:[180f,0f]%s,%s,"
                                + "HandItems:[{id:\"behemothmoon:%s\",Count:1b},{}]}", bx - 4.5 + i * 3, y, bz + 5.5, i < 3 ? walk : "",
                        armour(sets[i][0], sets[i][1], sets[i][2], sets[i][3]), swords[i]));
            }
            String[] woods = {"jade", "crescent", "charred"};
            for (int i = 0; i < 3; i++) {
                int x = bx - 6 + i * 6;
                command(server, String.format("setblock %d %d %d behemothmoon:%s_door[half=lower,facing=north]", x, y, bz + 10, woods[i]));
                command(server, String.format("setblock %d %d %d behemothmoon:%s_door[half=upper,facing=north]", x, y + 1, bz + 10, woods[i]));
                command(server, String.format("setblock %d %d %d behemothmoon:%s_trapdoor[half=bottom,open=false]", x + 1, y, bz + 9, woods[i]));
                command(server, String.format("summon behemothmoon:%s %.1f %d %.1f {MoonWood:%d,Rotation:[%df,0f]}", i == 1 ? "chest_boat" : "boat",
                        x + 2.5, y, bz + 2.5, i, 90));
            }
            String[] ores = {"selenite_ore", "deep_selenite_ore", "lunar_silver_ore", "deep_heliorite_ore", "sanguinite_ore",
                    "deep_sanguinite_ore", "behemoth_ore", "crescent_bud[facing=up]", "scarlet_crystal[facing=up]"};
            for (int i = 0; i < ores.length; i++) {
                command(server, String.format("setblock %d %d %d behemothmoon:%s", bx - 7 + i * 2 - (i > 6 ? 0 : 0), y + (i > 6 ? 0 : 2), bz + 11, ores[i]));
                if (i > 6) {
                    command(server, String.format("setblock %d %d %d behemothmoon:polished_lunar_stone", bx - 7 + i * 2, y - 1, bz + 11));
                }
            }
            for (int i = 0; i < 7; i++) {
                command(server, String.format("setblock %d %d %d behemothmoon:polished_lunar_stone", bx - 7 + i * 2, y + 1, bz + 11));
                command(server, String.format("setblock %d %d %d behemothmoon:polished_lunar_stone", bx - 7 + i * 2, y, bz + 11));
            }
            String[] spikes = {"jade_spike", "crescent_spike", "scarlet_spike"};
            for (int i = 0; i < 3; i++) {
                int x = bx + 3 + i * 2;
                command(server, String.format("setblock %d %d %d behemothmoon:%s[vertical_direction=up,thickness=base]", x, y, bz + 8, spikes[i]));
                command(server, String.format("setblock %d %d %d behemothmoon:%s[vertical_direction=up,thickness=frustum]", x, y + 1, bz + 8, spikes[i]));
                command(server, String.format("setblock %d %d %d behemothmoon:%s[vertical_direction=up,thickness=tip]", x, y + 2, bz + 8, spikes[i]));
            }
            command(server, String.format("setblock %d %d %d behemothmoon:jade_moss", bx - 7, y - 1, bz + 8));
            // v2.15.0: the crafting tables and chests of the three woods (a double crescent chest)
            command(server, String.format("setblock %d %d %d behemothmoon:jade_crafting_table", bx - 7, y, bz + 3));
            command(server, String.format("setblock %d %d %d behemothmoon:jade_chest[facing=north]", bx - 7, y, bz + 1));
            command(server, String.format("setblock %d %d %d behemothmoon:crescent_crafting_table", bx + 7, y, bz + 3));
            command(server, String.format("setblock %d %d %d behemothmoon:crescent_chest[facing=north,type=right]", bx + 6, y, bz + 1));
            command(server, String.format("setblock %d %d %d behemothmoon:crescent_chest[facing=north,type=left]", bx + 7, y, bz + 1));
            command(server, String.format("setblock %d %d %d behemothmoon:charred_crafting_table", bx - 7, y, bz + 5));
            command(server, String.format("setblock %d %d %d behemothmoon:charred_chest[facing=north]", bx + 7, y, bz + 5));
            // open the jade chest and the double crescent one, to see their inside
            for (BlockPos open : new BlockPos[]{new BlockPos(bx - 7, y, bz + 1), new BlockPos(bx + 6, y, bz + 1), new BlockPos(bx + 7, y, bz + 1)}) {
                moon.blockEvent(open, moon.getBlockState(open).getBlock(), 1, 1);
            }
            command(server, String.format("setblock %d %d %d behemothmoon:crescent_moss", bx - 6, y - 1, bz + 8));
        });
        BlockPos st = stage[0];
        Vec3 front = new Vec3(st.getX() + 0.5, st.getY() + 0.2, st.getZ() - 1.5);
        STEPS.add(mc2 -> {
            yaw = 0.0F;
            pitch = 12.0F;
            return 0;
        });
        STEPS.add(mc2 -> teleport(mc2, front) ? 400 : 1);
        for (long time : new long[]{6000, 18000}) {
            long dayTime = BASE_DAY + time;
            STEPS.add(mc2 -> setTime(mc2, dayTime));
            STEPS.add(mc2 -> {
                yaw = 0.0F;
                pitch = 12.0F;
                aiming = true;
                return 40;
            });
            STEPS.add(mc2 -> shot(mc2, "showcase_" + time + "_stage"));
            // close to the armour stands: from the front, the side and the back
            for (float[] v : new float[][]{{0.0F, 2.6F, 0.0F, 8.0F}, {-6.0F, 5.5F, -90.0F, 6.0F}, {0.0F, 9.2F, 180.0F, 8.0F}}) {
                Vec3 at = new Vec3(st.getX() + 0.5 + v[0], st.getY() + 0.4, st.getZ() + v[1]);
                STEPS.add(mc2 -> {
                    yaw = v[2];
                    pitch = v[3];
                    return 0;
                });
                STEPS.add(mc2 -> teleport(mc2, at) ? 60 : 1);
                STEPS.add(mc2 -> shot(mc2, "showcase_" + time + "_armour_" + Math.round(v[2] < 0 ? 360 + v[2] : v[2])));
            }
        }
        // the tools in the hand and in the hotbar
        STEPS.add(mc2 -> {
            server.executeBlocking(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                String[] items = {"sanguinite_sword", "selenite_pickaxe", "lunar_silver_axe", "sanguinite_shovel", "selenite_hoe",
                        "selenite_gem", "lunar_silver_ingot", "raw_sanguinite", "sanguinite_ingot"};
                for (int i = 0; i < items.length; i++) {
                    player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(
                            net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehothId.of(items[i]))));
                }
                player.getInventory().selected = 0;
            });
            mc2.options.hideGui = false;
            yaw = 0.0F;
            pitch = 20.0F;
            return 40;
        });
        STEPS.add(mc2 -> teleport(mc2, front) ? 60 : 1);
        STEPS.add(mc2 -> shot(mc2, "showcase_hand_sword"));
        STEPS.add(mc2 -> {
            if (mc2.player != null) {
                mc2.player.getInventory().selected = 1;
            }
            server.executeBlocking(() -> server.getPlayerList().getPlayers().get(0).getInventory().selected = 1);
            return 30;
        });
        STEPS.add(mc2 -> shot(mc2, "showcase_hand_pickaxe"));
        STEPS.add(mc2 -> {
            mc2.options.hideGui = true;
            return 1;
        });
        // v2.15.0: the player wearing each set, seen from the front at night (with Epic Fight in the CI: its glow)
        String[] sets = {"selenite", "lunar_silver", "sanguinite", "heliorite"};
        for (String set : sets) {
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                    String[] slots = {"head", "chest", "legs", "feet"};
                    String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
                    for (int i = 0; i < 4; i++) {
                        command(server, "item replace entity @p armor." + slots[i] + " with behemothmoon:" + set + "_" + pieces[i]);
                    }
                    command(server, "item replace entity @p weapon.mainhand with behemothmoon:" + set + "_sword");
                });
                mc2.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                yaw = 0.0F;
                pitch = 5.0F;
                return 60;
            });
            STEPS.add(mc2 -> teleport(mc2, front) ? 60 : 1);
            STEPS.add(mc2 -> shot(mc2, "player_" + set + "_night"));
        }
        STEPS.add(mc2 -> {
            mc2.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server.executeBlocking(() -> command(server, "clear @p"));
            return 5;
        });
        // a great cave under the Vale, the Crescent's seas and the Legion's wastes
        for (int l = 0; l < 3; l++) {
            int land = l;
            if (SITES[land] == null) {
                continue;
            }
            float[] look = new float[1];
            Vec3[] cave = new Vec3[1];
            STEPS.add(mc2 -> {
                server.executeBlocking(() -> {
                    ServerLevel moon = server.getLevel(Behemoon.LEVEL);
                    cave[0] = findCave(moon, SITES[land], look);
                });
                log("cave under " + LAND_NAMES[land] + ": " + (cave[0] == null ? "none found" : cave[0].toString()));
                if (cave[0] == null) {
                    return 1;
                }
                yaw = look[0];
                pitch = 8.0F;
                server.executeBlocking(() -> server.getPlayerList().getPlayers().get(0).addEffect(
                        new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 120, 0, false, false)));
                return teleport(mc2, cave[0]) ? 260 : 1;
            });
            STEPS.add(mc2 -> cave[0] == null ? 1 : shot(mc2, "cave_" + LAND_NAMES[land] + "_seen"));
            STEPS.add(mc2 -> {
                yaw += 120.0F;
                return 40;
            });
            STEPS.add(mc2 -> cave[0] == null ? 1 : shot(mc2, "cave_" + LAND_NAMES[land] + "_seen_b"));
            STEPS.add(mc2 -> {
                yaw -= 120.0F;
                server.executeBlocking(() -> server.getPlayerList().getPlayers().get(0).removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION));
                return 60;
            });
            STEPS.add(mc2 -> cave[0] == null ? 1 : shot(mc2, "cave_" + LAND_NAMES[land] + "_dark"));
        }
    }

    /** A point in a great cave under a site (air far around it), and the most open way to look. */
    private static Vec3 findCave(ServerLevel moon, Vec3 site, float[] look) {
        int best = 0;
        Vec3 found = null;
        for (int r = 0; r <= 96; r += 12) {
            for (int a = 0; a < (r == 0 ? 1 : 8); a++) {
                int x = (int) site.x + (int) (Math.cos(a * Math.PI / 4) * r), z = (int) site.z + (int) (Math.sin(a * Math.PI / 4) * r);
                moon.getChunk(x >> 4, z >> 4);
                for (int y = 40; y > -52; y -= 2) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!moon.getBlockState(p).isAir() || !moon.getBlockState(p.above(3)).isAir()) {
                        continue;
                    }
                    int open = 0;
                    float dirYaw = 0.0F;
                    int longest = 0;
                    for (int d = 0; d < 8; d++) {
                        double ang = d * Math.PI / 4;
                        int run = 0;
                        while (run < 24 && moon.getBlockState(p.offset((int) Math.round(-Math.sin(ang) * run), 0, (int) Math.round(Math.cos(ang) * run))).isAir()) {
                            run++;
                        }
                        open += run;
                        if (run > longest) {
                            longest = run;
                            dirYaw = (float) Math.toDegrees(ang);
                        }
                    }
                    if (open > best) {
                        best = open;
                        found = new Vec3(x + 0.5, y, z + 0.5);
                        look[0] = dirYaw;
                    }
                }
            }
            if (best > 110) {
                break;
            }
        }
        return found;
    }

    private static final class BehothId {
        static net.minecraft.resources.ResourceLocation of(String name) {
            return BehemothMoon.id(name);
        }
    }

    private static Vec3 ground(Minecraft mc, Vec3 near) {
        MinecraftServer server = mc.getSingleplayerServer();
        Vec3[] out = {near};
        server.executeBlocking(() -> {
            ServerLevel moon = server.getLevel(Behemoon.LEVEL);
            if (moon != null) {
                int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(near.x), (int) Math.floor(near.z));
                out[0] = new Vec3(near.x, y + 0.1, near.z);
            }
        });
        return out[0];
    }

    private static int setTime(Minecraft mc, long dayTime) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.executeBlocking(() -> server.overworld().setDayTime(dayTime));
        BehemoonSky.snapLands();
        return 30;
    }

    /** 0: toward the sun (at night: toward the Overworld), 1: the other way, near the horizon, 2: the zenith. */
    private static int look(Minecraft mc, long dayTime, int view) {
        float tod = timeOfDay(dayTime);
        Vector3f sun = BehemoonSky.sunDirection(tod);
        boolean night = BehemoonSky.nightFactorAt(tod) > 0.5F;
        Vector3f target = night ? BehemoonSky.worldDirection() : sun;
        float targetYaw = yawOf(target);
        switch (view) {
            case 0 -> {
                yaw = targetYaw;
                pitch = Mth.clamp(pitchOf(target), -70.0F, -6.0F);
            }
            case 1 -> {
                yaw = targetYaw + 180.0F;
                pitch = -14.0F;
            }
            default -> {
                yaw = targetYaw + 90.0F;
                pitch = -88.0F;
            }
        }
        aiming = true;
        return 8;
    }

    private static int aimAt(Vector3f direction) {
        yaw = yawOf(direction);
        pitch = pitchOf(direction);
        aiming = true;
        return 8;
    }

    private static float yawOf(Vector3f d) {
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    private static float pitchOf(Vector3f d) {
        return (float) -Math.toDegrees(Math.asin(Mth.clamp(d.y, -1.0F, 1.0F)));
    }

    private static void aim() {
        Minecraft mc = Minecraft.getInstance();
        if (!aiming || mc.player == null) {
            return;
        }
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
        mc.player.setYHeadRot(yaw);
        mc.player.yHeadRotO = yaw;
        mc.player.yBodyRot = yaw;
        mc.player.yBodyRotO = yaw;
        if (!freeMotion) {
            mc.player.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static int shot(Minecraft mc, String name) {
        String file = TAG + "_" + name + ".png";
        float ms = BehemoonSky.renderFrames > 0 ? BehemoonSky.renderNanos / 1.0E6F / BehemoonSky.renderFrames : 0.0F;
        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), message -> {
        });
        log(String.format("shot %s  sky=%.3f ms/frame over %d frames  fps=%d  land=%s  dome=%s", file, ms, BehemoonSky.renderFrames,
                mc.getFps(), mc.level == null ? "?" : mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?"),
                BehemoonSky.domeMode()));
        BehemoonSky.renderNanos = 0L;
        BehemoonSky.renderFrames = 0;
        return 6;
    }

    // ------------------------------------------------------------------ time maths

    /** The game's own formula (DimensionType#timeOfDay). */
    static float timeOfDay(long dayTime) {
        double d0 = Mth.frac(dayTime / 24000.0 - 0.25);
        double d1 = 0.5 - Math.cos(d0 * Math.PI) / 2.0;
        return (float) (d0 * 2.0 + d1) / 3.0F;
    }

    private static long dayTimeForSun(int from, int to, float height) {
        long best = from;
        float bestError = Float.MAX_VALUE;
        for (int t = from; t <= to; t += 20) {
            float h = Mth.cos(timeOfDay(t) * Mth.TWO_PI);
            float error = Math.abs(h - height);
            if (error < bestError) {
                bestError = error;
                best = t;
            }
        }
        return best;
    }

    /** A night when that moon shows that phase, as high in the sky as it gets. */
    private static long dayTimeForPhase(int moon, int phase) {
        long best = BASE_DAY + 18000;
        float bestHeight = -2.0F;
        for (long t = BASE_DAY; t < BASE_DAY + 60L * 24000L; t += 250) {
            double days = t / 24000.0;
            if (BehemoonSky.phase(BehemoonSky.elongation(moon, days)) != phase) {
                continue;
            }
            float tod = timeOfDay(t);
            if (BehemoonSky.nightFactorAt(tod) < 0.95F) {
                continue;
            }
            float h = BehemoonSky.moonDirection(moon, tod, days).y;
            if (h > bestHeight) {
                bestHeight = h;
                best = t;
            }
        }
        log("moon " + moon + " phase " + phase + ": day time " + best + ", height " + bestHeight);
        return best;
    }

    // ------------------------------------------------------------------ report

    private static void openReport(Minecraft mc) {
        try {
            File dir = new File(mc.gameDirectory, "screenshots");
            dir.mkdirs();
            report = new PrintWriter(new FileWriter(new File(dir, "skyshots_" + TAG + "_report.txt")), true);
        } catch (IOException e) {
            BehemothMoon.LOGGER.error("[SkyShots] cannot write the report", e);
        }
    }

    private static void log(String line) {
        BehemothMoon.LOGGER.info("[SkyShots] {}", line);
        if (report != null) {
            report.println(line);
        }
    }
}
