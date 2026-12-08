package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.DecorBlock;
import dev.thievestides.entity.CopixEntity;
import dev.thievestides.entity.SeaLordEntity;
import dev.thievestides.entity.SeatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Pictures of the mod in the game, taken on its own by the CI (gradlew runClient -Pautoshot=1 under a virtual screen):
 * a flat world is made, the Lord of the Seas stands there beside Copix, Copix sits on his throne further on, and the
 * camera goes round them (day, night with the aura and the sabre out), a screenshot each time. Then a short film:
 * another Lord, seen in profile, stands, walks, runs and stops (the game is paused and the film's own clock moves him
 * 1/60 of a second a frame, every frame written to run/screenshots/seq/, so the film is smooth however slow the
 * virtual screen draws; the CI makes an MP4 of it). Then the game quits.
 * Only when the system property thieves_tides.autoshot is set.
 */
public final class AutoShot {
    private record Shot(String name, double dx, double dy, double dz, float yaw, float pitch, long time, Runnable setup, int settle) {
        Shot(String name, double dx, double dy, double dz, float yaw, float pitch, long time, Runnable setup) {
            this(name, dx, dy, dz, yaw, pitch, time, setup, 70);
        }
    }

    private final List<Shot> shots = new ArrayList<>();
    private int ticks, state, index, wait;
    private BlockPos origin;
    private SeaLordEntity lord;
    /** The Admiral (29/11): his pictures; the film's walker. */
    private dev.thievestides.entity.AdmiralEntity admiral, walker;
    /** The film: its clock (ticks), its frame count, the walker's path (x at each tick of the film, by integrating the speed). */
    private double filmT;
    private int frame;
    private double[] pathX;
    private java.lang.reflect.Field pausePartial;
    private java.io.File seqDir;
    static final int FILM_TICKS = 240;
    static final double FILM_Z = -14.0, FILM_X0 = -22.0;

    public static void init() {
        String p = System.getProperty("thieves_tides.autoshot", "");
        if (!p.isEmpty() && !p.equals("0")) MinecraftForge.EVENT_BUS.register(new AutoShot());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        try {
            switch (state) {
                case 0 -> {
                    // the game has loaded: make the world
                    if (mc.getOverlay() != null || ticks < 60) return;
                    log("creating the world");
                    // not peaceful: the pirates are monsters, peaceful would take them away at once
                    LevelSettings settings = new LevelSettings("autoshot", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(),
                            WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel("autoshot" + System.currentTimeMillis() % 100000, settings, new WorldOptions(42L, false, false),
                            reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
                    state = 1;
                    ticks = 0;
                }
                case 1 -> {
                    if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || mc.screen != null && ticks < 400) {
                        if (ticks > 3000) quit(mc, "the world never opened");
                        return;
                    }
                    if (ticks < 100) return;
                    mc.options.hideGui = true;
                    mc.mouseHandler.releaseMouse();
                    origin = mc.player.blockPosition();
                    log("in the world at " + origin);
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> setUp(server.overworld()));
                    plan();
                    state = 2;
                    wait = 80;
                }
                case 2 -> {
                    if (--wait > 0) return;
                    if (index >= shots.size()) {
                        trialStart(mc);
                        return;
                    }
                    Shot s = shots.get(index);
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        ServerLevel level = server.overworld();
                        level.setDayTime(s.time());
                        level.getEntities(net.minecraft.world.entity.EntityType.SLIME, e -> true).forEach(net.minecraft.world.entity.Entity::discard);
                        if (s.setup() != null) s.setup().run();
                        var p = server.getPlayerList().getPlayers().get(0);
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();
                        // the fortress's prison and rooms are dark: the camera sees them as with a torch
                        if (s.name().startsWith("navybase_") && !s.name().endsWith("night")) {
                            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 600, 0, false, false));
                        } else {
                            p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
                        }
                        double[] fc = flagCam(s.name(), flagship);
                        if (fc != null) p.teleportTo(level, fc[0], fc[1], fc[2], (float) fc[3], (float) fc[4]);
                        else p.teleportTo(level, origin.getX() + 0.5 + s.dx(), origin.getY() + s.dy(), origin.getZ() + 0.5 + s.dz(), s.yaw(), s.pitch());
                    });
                    mc.options.hideGui = !s.name().startsWith("bar_");
                    state = 3;
                    wait = s.settle();
                }
                case 3 -> {
                    Shot s = shots.get(index);
                    // the camera looks exactly where it should (whatever the mouse of the virtual screen does)
                    if (mc.player != null) {
                        double[] fc = flagship == null || mc.level == null ? null : flagCam(s.name(), mc.level.getEntity(flagship.getId()));
                        float yaw = fc != null ? (float) fc[3] : s.yaw(), pitch = fc != null ? (float) fc[4] : s.pitch();
                        mc.player.getAbilities().flying = true;
                        mc.player.setDeltaMovement(0.0, 0.0, 0.0);
                        if (fc != null) mc.player.setPos(fc[0], fc[1], fc[2]);
                        else mc.player.setPos(origin.getX() + 0.5 + s.dx(), origin.getY() + s.dy(), origin.getZ() + 0.5 + s.dz());
                        mc.player.setYRot(yaw);
                        mc.player.setXRot(pitch);
                        mc.player.yRotO = yaw;
                        mc.player.xRotO = pitch;
                        mc.player.setYHeadRot(yaw);
                    }
                    if (--wait > 0) return;
                    Screenshot.grab(mc.gameDirectory, "tides_" + s.name() + ".png", mc.getMainRenderTarget(), msg -> log(msg.getString()));
                    log("picture " + s.name() + " (" + mc.getFps() + " fps)");
                    if (s.name().startsWith("flagship") && mc.level != null) {
                        long seen = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                                .filter(e -> e instanceof dev.thievestides.ship.ShipEntity).count();
                        log("  flagship: " + seen + " ship(s) on the client; on the server " + (flagship == null ? "none"
                                : (flagship.isRemoved() ? "removed (" + flagship.getRemovalReason() + ")" : "at " + flagship.position()) + ", crew " + flagship.getPassengers().size()));
                    }
                    index++;
                    state = 2;
                    wait = 5;
                }
                case 4 -> {
                    // the walker is there: pause the game (an invisible pause screen), then the frames come by RenderTickEvent
                    if (--wait > 0) return;
                    if (walker != null && mc.level != null) {
                        var e = mc.level.getEntity(walker.getId());
                        if (e instanceof dev.thievestides.entity.AdmiralEntity c) walker = c;
                    }
                    if (walker == null || walker.level() != mc.level) {
                        quit(mc, "the walker never showed up");
                        return;
                    }
                    mc.setScreen(new Freeze());
                    state = 5;
                    wait = 10;
                }
                case 5 -> {
                    if (--wait > 0 || !mc.isPaused()) return;
                    log("film: paused, " + FILM_TICKS + " ticks at 60 frames a second");
                    filmT = 0.0;
                    frame = 0;
                    state = 6;
                }
                case 7 -> quit(mc, "all pictures taken, film of " + frame + " frames");
                case 8, 9, 10 -> trialTick(mc);
                default -> {
                }
            }
        } catch (Exception ex) {
            log("failed: " + ex);
            ex.printStackTrace();
            quit(mc, "error");
        }
    }

    // ------------------------------------------------------------------ the film

    /** An empty pause screen: the game stops ticking (the server too) but goes on drawing the world, with nothing over it. */
    private static final class Freeze extends net.minecraft.client.gui.screens.Screen {
        Freeze() {
            super(net.minecraft.network.chat.Component.empty());
        }

        @Override
        public boolean isPauseScreen() {
            return true;
        }

        @Override
        public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float partial) {
        }

        @Override
        public void renderBackground(net.minecraft.client.gui.GuiGraphics g) {
        }
    }

    /** The Admiral's speed in blocks a tick at tick t of the film: standing, his patrol step, then (the sword out at
     *  tick 118) closing in, stopping, his guard. */
    static double filmSpeed(double t) {
        double walk = 0.0725, advance = 0.15;
        if (t < 30) return 0.0;
        if (t < 45) return walk * smooth((t - 30) / 15.0);
        if (t < 112) return walk;
        if (t < 130) return walk + (advance - walk) * smooth((t - 112) / 18.0);
        if (t < 185) return advance;
        if (t < 200) return advance * (1.0 - smooth((t - 185) / 15.0));
        return 0.0;
    }

    static final double FILM_DRAW = 118.0;

    private static double smooth(double u) {
        u = Math.max(0.0, Math.min(1.0, u));
        return u * u * (3.0 - 2.0 * u);
    }

    // ------------------------------------------------------------------ (08/12) the trial of the Admiral's inspection

    private dev.thievestides.entity.AdmiralEntity trialAdm;
    private net.minecraft.world.entity.LivingEntity trialFoe;
    private int trialTicks, trialLastStep = -1, trialSince, trialStucks;
    private final java.util.List<String> trialReport = new java.util.ArrayList<>();

    /**
     * The Admiral of the fortress back at his desk, then off on his inspection with no help on his way: every block of
     * it is logged as he reaches it, every place he is stuck for 10 s too (with what is around him), and he is put past
     * it to find the next. At the end: how long, and where he was stuck.
     */
    private void trialStart(Minecraft mc) {
        // over the fortress first: its chunks (and its Admiral) loaded
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(2000L);
            BlockPos c = origin.offset(NB_X, 0, NB_Z);
            var p = server.getPlayerList().getPlayers().get(0);
            p.teleportTo(level, c.getX() + 0.5, SEA + 60.0, c.getZ() + 0.5, 0.0F, 90.0F);
        });
        state = 8;
        trialTicks = 0;
        trialAdm = null;
    }

    private void trialFind(ServerLevel level) {
        BlockPos c = origin.offset(NB_X, 0, NB_Z);
        var list = level.getEntitiesOfClass(dev.thievestides.entity.AdmiralEntity.class,
                new net.minecraft.world.phys.AABB(c.getX() - 160, level.getMinBuildHeight(), c.getZ() - 160, c.getX() + 160, level.getMaxBuildHeight(), c.getZ() + 160));
        if (list.isEmpty()) {
            log("trial: no Admiral at the fortress");
            return;
        }
        var a = list.get(0);
        dev.thievestides.NavyBase.inspectNow(level, -1);               // his way given (-1: not started)
        a.stopInspection();
        java.util.List<BlockPos> way = a.inspectWay();
        if (way.isEmpty()) {
            log("trial: the Admiral has no way");
            return;
        }
        a.teleportTo(way.get(0).getX() + 0.5, way.get(0).getY(), way.get(0).getZ() + 0.5);
        dev.thievestides.entity.AdmiralEntity.noHelp = true;
        trialAdm = a;
        log("trial: the Admiral at " + a.blockPosition() + ", way of " + way.size() + " blocks; to his desk first");
    }

    /**
     * (08/12) The fights of the trial, as Alexandre fought him: a pirate (who does not fight back nor die) in his office,
     * then down the stairs in the main hall (he must follow, and not lose him), back up in the office, gone (he must go
     * back to his seat); again in his office, in the hall, gone there (home up the stairs, to his seat). Each step logged;
     * a step not done in time is a FIGHT failure in the report.
     */
    private static final String[] STAGES = {"office", "hall", "office", "home", "office", "hall", "home"};
    private int trialStage = -1, trialStageAt;
    private boolean trialLost;

    private void fightTrial(MinecraftServer server) {
        var a = trialAdm;
        if (trialStage < 0 || trialStageAt < 0) {
            trialStage++;
            if (trialStage >= STAGES.length) {
                log("trial: fights over; the inspection starts");
                server.execute(() -> a.startInspection(0));
                state = 9;
                trialTicks = 0;
                trialLastStep = -1;
                return;
            }
            trialStageAt = trialTicks;
            trialLost = false;
            String st = STAGES[trialStage];
            server.execute(() -> {
                ServerLevel level = server.overworld();
                java.util.List<BlockPos> way = a.inspectWay();
                if (st.equals("home")) {
                    if (trialFoe != null) trialFoe.discard();
                    trialFoe = null;
                    return;
                }
                BlockPos at = way.get(0).offset(-6, 0, 6);
                if (st.equals("hall")) {
                    for (BlockPos p : way) if (p.getY() <= way.get(0).getY() - 34) {
                        at = p;
                        break;
                    }
                }
                if (trialFoe == null || !trialFoe.isAlive()) {
                    var pirate = ThievesTides.PIRATE.get().create(level);
                    pirate.setNoAi(true);
                    pirate.setPersistenceRequired();
                    pirate.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000000.0);
                    pirate.setHealth(pirate.getMaxHealth());
                    pirate.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
                    level.addFreshEntity(pirate);
                    trialFoe = pirate;
                } else {
                    trialFoe.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                }
            });
            log("trial: FIGHT stage " + trialStage + " (" + st + ") at tick " + trialTicks);
            return;
        }
        if ((trialTicks - trialStageAt) % 20 != 0 || trialTicks - trialStageAt < 20) return;
        int t = trialTicks - trialStageAt;
        String st = STAGES[trialStage];
        if (st.equals("home")) {
            if (a.isPassenger()) {
                log("trial: FIGHT stage " + trialStage + " (home): back in his seat after " + t + " ticks");
                trialStageAt = -1;
            } else if (t >= 1800) {
                String msg = "FIGHT stage " + trialStage + " (home): not back in his seat in 90 s: at " + String.format("%.2f %.2f %.2f", a.getX(), a.getY(), a.getZ())
                        + ", box " + a.getBbWidth() + "x" + a.getBbHeight() + ", desk mode " + a.deskMode() + ", target " + a.getTarget();
                log("trial: " + msg);
                trialReport.add(msg);
                trialStucks++;
                server.execute(() -> a.teleportTo(a.inspectWay().get(0).getX() + 0.5, a.inspectWay().get(0).getY(), a.inspectWay().get(0).getZ() + 0.5));
                trialStageAt = -1;
            }
            return;
        }
        var foe = trialFoe;
        if (foe == null) return;
        server.execute(() -> {
            foe.setHealth(foe.getMaxHealth());
            foe.clearFire();
        });
        if (a.getTarget() != foe && !trialLost && t >= 100) {
            trialLost = true;
            String msg = "FIGHT stage " + trialStage + " (" + st + "): his foe is not his target (" + a.getTarget() + ") at " + a.blockPosition();
            log("trial: " + msg);
            trialReport.add(msg);
            trialStucks++;
        }
        double d = a.distanceTo(foe);
        if (d < 4.5) {
            log("trial: FIGHT stage " + trialStage + " (" + st + "): at his foe after " + t + " ticks");
            trialStageAt = -1;
        } else if (t >= 1200) {
            String msg = "FIGHT stage " + trialStage + " (" + st + "): not at his foe in 60 s: at " + String.format("%.2f %.2f %.2f", a.getX(), a.getY(), a.getZ())
                    + ", foe at " + foe.blockPosition() + ", distance " + String.format("%.1f", d) + ", box " + a.getBbWidth() + "x" + a.getBbHeight()
                    + ", action " + a.action() + ", target " + (a.getTarget() == foe ? "his foe" : String.valueOf(a.getTarget())) + ", navigation done " + a.getNavigation().isDone();
            log("trial: " + msg);
            trialReport.add(msg);
            trialStucks++;
            trialStageAt = -1;
        }
    }

    private void trialTick(Minecraft mc) throws Exception {
        trialTicks++;
        MinecraftServer server = mc.getSingleplayerServer();
        if (state == 8) {
            // over the fortress for 5 s; the Admiral found and set before his desk; seated (or 15 s more), then off
            if (trialTicks == 100) server.execute(() -> trialFind(server.overworld()));
            if (trialTicks < 140) return;
            if (trialAdm == null) {
                log("trial: skipped");
                startFilm(mc);
                return;
            }
            if (trialTicks < 440 && !trialAdm.isPassenger()) return;
            log("trial: seated " + trialAdm.isPassenger() + " after " + trialTicks + " ticks; the fights start");
            state = 10;
            trialTicks = 0;
            trialStage = -1;
            return;
        }
        if (state == 10) {
            fightTrial(server);
            return;
        }
        var a = trialAdm;
        java.util.List<BlockPos> way = a.inspectWay();
        int step = a.inspectStep();
        if (step != trialLastStep) {
            if (step % 20 == 0 || trialTicks - trialSince > 40) log("trial: block " + step + "/" + way.size() + " at tick " + trialTicks);
            trialLastStep = step;
            trialSince = trialTicks;
        } else if (trialTicks - trialSince == 200 && step < way.size()) {
            BlockPos to = way.get(step);
            StringBuilder around = new StringBuilder();
            ServerLevel level = server.overworld();
            BlockPos at = a.blockPosition();
            for (int dy = -1; dy <= 4; dy++) {
                around.append(" y").append(dy).append(':');
                for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    var st = level.getBlockState(at.offset(d[0], dy, d[1]));
                    around.append(st.isAir() ? "." : net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(st.getBlock()).getPath()).append(',');
                }
            }
            BlockPos rel = to.subtract(origin.offset(NB_X, 0, NB_Z));
            String msg = "STUCK at block " + step + " for 10 s: going to " + to + " (plan " + (rel.getX() + 76) + "," + (to.getY() - origin.getY() + 35) + "," + (rel.getZ() + 66)
                    + "), at " + String.format("%.2f %.2f %.2f", a.getX(), a.getY(), a.getZ()) + ", box " + a.getBbWidth() + "x" + a.getBbHeight()
                    + ", desk mode " + a.deskMode() + ", action " + a.action() + ", riding " + a.isPassenger() + ", around:" + around;
            log("trial: " + msg);
            trialReport.add(msg);
            trialStucks++;
            server.execute(a::nudge);
            trialSince = trialTicks;
        }
        if (trialTicks > 60 && !a.inspecting() || trialTicks > 12000 || trialStucks > 25) {
            log("trial: ended at tick " + trialTicks + ", inspecting " + a.inspecting() + ", block " + step + "/" + way.size() + ", stuck " + trialStucks + " time(s)");
            for (String r : trialReport) log("trial report: " + r);
            dev.thievestides.entity.AdmiralEntity.noHelp = false;
            startFilm(mc);
        }
    }

    private void startFilm(Minecraft mc) throws Exception {
        pathX = new double[FILM_TICKS * 30 + 2];
        double x = 0.0, dt = 1.0 / 30.0;
        for (int i = 0; i < pathX.length; i++) {
            pathX[i] = x;
            x += filmSpeed(i * dt) * dt;
        }
        pausePartial = Minecraft.class.getDeclaredField("pausePartialTick");
        pausePartial.setAccessible(true);
        seqDir = new java.io.File(mc.gameDirectory, "screenshots/seq");
        seqDir.mkdirs();
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(6000L);
            level.getEntities(net.minecraft.world.entity.EntityType.SLIME, e -> true).forEach(net.minecraft.world.entity.Entity::discard);
            if (lord != null) lord.setAura(1);
            dev.thievestides.entity.AdmiralEntity w = ThievesTides.ADMIRAL.get().create(level);
            place(level, w, origin.getX() + 0.5 + FILM_X0, origin.getY(), origin.getZ() + 0.5 + FILM_Z);
            w.setYRot(-90.0F);
            w.setYBodyRot(-90.0F);
            w.setYHeadRot(-90.0F);
            walker = w;
        });
        var p = mc.player;
        if (p != null) p.setPos(origin.getX() + 0.5 + FILM_X0, origin.getY() + 1.1, origin.getZ() + 0.5 + FILM_Z + 7.5);
        state = 4;
        wait = 60;
    }

    private double filmX(double t) {
        double f = Math.max(0.0, t * 30.0);
        int i = Math.min(pathX.length - 2, (int) f);
        return pathX[i] + (pathX[i + 1] - pathX[i]) * (f - i);
    }

    /** Before each frame of the film: put the walker and the camera where the film's clock says, as the game would draw them. */
    @SubscribeEvent
    public void frameStart(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || state != 6) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            int whole = (int) Math.floor(filmT);
            pausePartial.setFloat(mc, (float) (filmT - whole));
            double x = origin.getX() + 0.5 + FILM_X0 + filmX(filmT), y = origin.getY(), z = origin.getZ() + 0.5 + FILM_Z;
            dev.thievestides.entity.AdmiralEntity e = walker;
            e.tickCount = whole;
            if (filmT >= FILM_DRAW && !e.drawn()) e.setDrawnForFilm(true);
            e.setPos(x, y, z);
            e.xo = e.xOld = x;
            e.yo = e.yOld = y;
            e.zo = e.zOld = z;
            e.setYRot(-90.0F);
            e.yRotO = -90.0F;
            e.yBodyRot = e.yBodyRotO = -90.0F;
            e.yHeadRot = e.yHeadRotO = -90.0F;
            e.setXRot(0.0F);
            e.xRotO = 0.0F;
            var p = mc.player;
            if (p != null) {
                // in profile, from his right, 7.5 blocks away, following him: his feet and the ground both in view
                double cx = x, cy = y + 1.1, cz = z + 7.5;
                p.setPos(cx, cy, cz);
                p.xo = p.xOld = cx;
                p.yo = p.yOld = cy;
                p.zo = p.zOld = cz;
                p.setYRot(180.0F);
                p.yRotO = 180.0F;
                p.setYHeadRot(180.0F);
                p.yHeadRotO = 180.0F;
                p.setXRot(7.0F);
                p.xRotO = 7.0F;
            }
        } catch (Exception ex) {
            log("film failed: " + ex);
            state = 7;
        }
    }

    /** After each frame of the film: write it, move the clock on by 1/60 s. */
    @SubscribeEvent
    public void frameEnd(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || state != 6) return;
        Minecraft mc = Minecraft.getInstance();
        try (com.mojang.blaze3d.platform.NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            img.writeToFile(new java.io.File(seqDir, String.format("f%04d.png", frame)));
        } catch (Exception ex) {
            log("frame " + frame + " failed: " + ex);
        }
        if (frame % 60 == 0) log("film frame " + frame + " at tick " + String.format("%.1f", filmT) + ", speed " + String.format("%.3f", filmSpeed(filmT)));
        frame++;
        filmT += 1.0 / 3.0;
        if (filmT > FILM_TICKS) {
            state = 7;
        }
    }

    /** On the server: a clear sky, nothing else about, the Lord and Copix side by side, Copix's throne further on. */
    private void setUp(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        level.setWeatherParameters(6000, 0, false, false);
        BlockPos at = origin.offset(0, 0, 12);
        lord = ThievesTides.SEA_LORD.get().create(level);
        place(level, lord, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        CopixEntity copix = ThievesTides.COPIX.get().create(level);
        place(level, copix, at.getX() + 4.5, at.getY(), at.getZ() + 0.5);
        // the throne, 24 blocks east, on a dais of dark bricks, a gold wall behind it, and Copix on it
        BlockPos t = origin.offset(24, 0, 12);
        for (int x = -3; x <= 3; x++) for (int z = -1; z <= 2; z++) level.setBlockAndUpdate(t.offset(x, 0, z), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 3; y++) level.setBlockAndUpdate(t.offset(x, y, -1), Blocks.GOLD_BLOCK.defaultBlockState());
        BlockPos seat = t.offset(0, 1, 0);
        level.setBlockAndUpdate(seat, ThievesTides.COPIX_THRONE.get().defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        CopixEntity sitter = ThievesTides.COPIX.get().create(level);
        place(level, sitter, seat.getX() + 0.5, seat.getY(), seat.getZ() + 1.5);
        SeatEntity.sit(sitter, seat);
        // the Admiral (29/11), 34 blocks south of the spawn, facing south
        admiral = ThievesTides.ADMIRAL.get().create(level);
        place(level, admiral, origin.getX() + 0.5, origin.getY(), origin.getZ() + ADM_Z + 0.5);
        // the Lord's tricorne worn: a zombie and an armour stand, 12 blocks west of the Lord
        net.minecraft.world.entity.monster.Zombie hatZombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
        place(level, hatZombie, origin.getX() - 11.5, origin.getY(), origin.getZ() + 12.5);
        hatZombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(ThievesTides.LORD_HAT.get()));
        hatZombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        hatZombie.setYHeadRot(0.0F);
        net.minecraft.world.entity.decoration.ArmorStand stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level);
        stand.moveTo(origin.getX() - 13.5, origin.getY(), origin.getZ() + 12.5, 0.0F, 0.0F);
        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(ThievesTides.LORD_HAT.get()));
        level.addFreshEntity(stand);
        // (V4.4) the Lord's flagship, 160 blocks south, bow to the east, on a sheet of sea dug into the flat world,
        // the Lord at his wheel
        // (ships ride at the sea level, 63, even on a flat world: a basin of glass up there, three blocks of water)
        BlockPos sea = new BlockPos(origin.getX(), SEA, origin.getZ() + FLAG_Z);
        for (int x = -76; x <= 76; x++) {
            for (int z = -39; z <= 39; z++) {
                boolean rim = Math.abs(x) == 76 || Math.abs(z) == 39;
                level.setBlock(sea.offset(x, -4, z), Blocks.GLASS.defaultBlockState(), 2);
                for (int y = -3; y <= -1; y++) level.setBlock(sea.offset(x, y, z), rim ? Blocks.GLASS.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
            }
        }
        // (04/12) the Admiral's fortress, 400 blocks west, raised out of a deep basin of sea (its prison is under the
        // waves: 36 blocks of water on a glass floor), as it is built in the world, with its garrison and prisoners
        BlockPos nb = new BlockPos(origin.getX() + NB_X, SEA, origin.getZ() + NB_Z);
        BlockState glass = Blocks.GLASS.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        for (int x = -108; x <= 108; x++) {
            for (int z = -104; z <= 104; z++) {
                boolean rim = Math.abs(x) == 108 || Math.abs(z) == 104;
                level.setBlock(nb.offset(x, -37, z), glass, 2);
                for (int y = -36; y <= -1; y++) level.setBlock(nb.offset(x, y, z), rim ? glass : water, 2);
            }
        }
        dev.thievestides.world.NavyBasePiece.buildNow(level, nb, net.minecraft.world.level.block.Rotation.NONE);
        log("navy base raised at " + nb);
    }

    /** Where the Admiral's fortress stands, from the spawn (its centre at the sea level). */
    static final int NB_X = -400, NB_Z = 0;

    /** A picture of the fortress: the camera in the schematic's coordinates (tools/make_navy_base.py: its centre 76, 35, 66). */
    private Shot nbShot(String name, double sx, double sy, double sz, float yaw, float pitch, long time, int settle) {
        // (05/12) the garrison at its places for the hour of the picture (they get there by themselves; not in 4 seconds)
        return new Shot(name, NB_X + sx - 76.5, SEA - origin.getY() + sy - 35.0, NB_Z + sz - 66.5, yaw, pitch, time, () -> {
            net.minecraft.server.level.ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
            dev.thievestides.NavyBase.settle(level);
        }, settle);
    }

    private static dev.thievestides.ship.ShipEntity flagship;

    /** The flagship's pictures follow her (she sails a little while the camera waits): the camera and what it looks at,
     *  in her frame (x port, y above the sea, z towards the bow). */
    private static final java.util.Map<String, double[]> FLAG_CAMS = java.util.Map.ofEntries(
            java.util.Map.entry("flagship_side", new double[]{-66.0, 20.0, 4.0, 0.0, 16.0, 0.0}),
            java.util.Map.entry("flagship_bow", new double[]{-42.0, 15.0, 72.0, 0.0, 15.0, 4.0}),
            java.util.Map.entry("flagship_night", new double[]{-66.0, 20.0, 4.0, 0.0, 16.0, 0.0}),
            java.util.Map.entry("flagship_helm", new double[]{5.0, 14.0, -21.5, 0.0, 12.5, -28.0}),
            java.util.Map.entry("flagship_wheel", new double[]{3.5, 16.0, -34.0, 0.0, 11.5, -27.0}),
            java.util.Map.entry("flagship_helm_night", new double[]{5.0, 14.0, -21.5, 0.0, 12.5, -28.0}),
            java.util.Map.entry("flagship_glow_low", new double[]{-36.0, 2.2, 6.0, 0.0, 0.6, 2.0}),
            java.util.Map.entry("flagship_glow_top", new double[]{-34.0, 46.0, -18.0, -4.0, 0.0, -2.0}),
            java.util.Map.entry("flagship_glow_stern", new double[]{-18.0, 7.0, -78.0, 0.0, 1.0, -30.0}),
            java.util.Map.entry("flagship_arrival_fog", new double[]{-75.0, 6.0, 0.0, 0.0, 28.0, 0.0}),
            java.util.Map.entry("flagship_arrival_landed", new double[]{-75.0, 6.0, 0.0, 0.0, 10.0, 0.0}));

    /** x, y, z, yaw, pitch of a flagship picture's camera, from where she is now. */
    @org.jetbrains.annotations.Nullable
    private static double[] flagCam(String name, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity ship) {
        double[] c = FLAG_CAMS.get(name);
        if (c == null || ship == null) return null;
        double t = Math.toRadians(-ship.getYRot()), cos = Math.cos(t), sin = Math.sin(t);
        double cx = ship.getX() + c[0] * cos + c[2] * sin, cz = ship.getZ() - c[0] * sin + c[2] * cos;
        double tx = ship.getX() + c[3] * cos + c[5] * sin, tz = ship.getZ() - c[3] * sin + c[5] * cos;
        double cy = ship.getY() + c[1], ty = ship.getY() + c[4];
        double dx = tx - cx, dy = ty - cy, dz = tz - cz;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        return new double[]{cx, cy - 1.62, cz, yaw, pitch};
    }

    static final int FLAG_Z = 160, SEA = 63;

    private static void place(ServerLevel level, Mob mob, double x, double y, double z) {
        mob.moveTo(x, y, z, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.setYRot(0.0F);
        mob.setYBodyRot(0.0F);
        mob.setYHeadRot(0.0F);
        level.addFreshEntity(mob);
    }

    static final int ADM_Z = 34;

    /** The Admiral back on his spot, facing south, then a move (or none: -1). */
    private void admiralDoes(int action, boolean draw) {
        if (admiral == null) return;
        admiral.teleportTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + ADM_Z + 0.5);
        admiral.setYRot(0.0F);
        admiral.setYBodyRot(0.0F);
        admiral.setYHeadRot(0.0F);
        if (draw && !admiral.drawn()) admiral.play(dev.thievestides.entity.AdmiralEntity.TURN_DRAW);
        else if (action >= 0) admiral.play(action);
    }

    /** The camera: (offset from the world's spawn, then yaw and pitch); the Lord stands at +12 south of it, Copix 4 east of him. */
    private void plan() {
        double lx = 2.0, lz = 12.0;          // between the two
        shots.add(new Shot("pair_front", lx, 1.3, lz + 7.5, 180.0F, 0.0F, 6000L, null));
        shots.add(new Shot("pair_34", lx + 5.5, 1.3, lz + 6.0, 137.0F, 0.0F, 6000L, null));
        shots.add(new Shot("lord_side", -7.0, 1.3, lz, -90.0F, 0.0F, 6000L, null));
        shots.add(new Shot("lord_back", 0.0, 1.3, lz - 7.0, 0.0F, 0.0F, 6000L, null));
        shots.add(new Shot("lord_face", 0.0, 3.3, lz + 2.7, 180.0F, 0.0F, 6000L, null));
        shots.add(new Shot("night_aura", lx, 1.3, lz + 8.0, 180.0F, 0.0F, 18000L, () -> {
            if (lord != null) {
                lord.setAura(2);
                lord.play(SeaLordEntity.DRAW);
            }
        }));
        shots.add(new Shot("night_aura_34", lx - 6.0, 1.3, lz + 6.0, -135.0F, 0.0F, 18000L, null));
        shots.add(new Shot("night_blade", -1.5, 2.4, lz + 4.0, 200.0F, 8.0F, 18000L, null));
        shots.add(new Shot("day_guard", lx - 0.5, 1.3, lz + 7.0, 186.0F, 0.0F, 6000L, null));
        shots.add(new Shot("hat_front", -12.5, 1.6, lz + 3.2, 180.0F, 10.0F, 6000L, null));
        shots.add(new Shot("hat_34", -15.0, 2.4, lz + 2.4, -135.0F, 22.0F, 6000L, null));
        shots.add(new Shot("hat_side", -8.6, 1.9, lz, 90.0F, 12.0F, 6000L, null));
        shots.add(new Shot("throne", 24.0 + 3.5, 1.8, 12.0 + 6.5, 152.0F, 6.0F, 6000L, () -> {
            if (lord != null) {
                lord.setAura(1);
                lord.play(SeaLordEntity.SHEATHE);
            }
        }));
        shots.add(new Shot("throne_side", 24.0 + 5.5, 1.4, 12.0 + 3.0, 119.0F, 4.0F, 6000L, null));
        // the rum barrel (V4.4): at his mouth (tick 30 of the drink), then thrown (tick 57)
        shots.add(new Shot("lord_drink", 7.0, 3.0, 12.0 + 7.0, 135.0F, 0.0F, 6000L, () -> {
            if (lord != null) {
                lord.setAura(1);
                lord.play(SeaLordEntity.DRINK);
            }
        }, 30));
        shots.add(new Shot("lord_drink_throw", 7.0, 3.0, 12.0 + 7.0, 135.0F, 0.0F, 6000L, null, 25));
        // the Admiral: around him sheathed (day), his face and cigar, drawn at night (the sword of fire), his moves
        double az = ADM_Z;
        shots.add(new Shot("admiral_front", 0.0, 1.0, az + 8.0, 180.0F, 0.0F, 6000L, null));
        shots.add(new Shot("admiral_34", 5.8, 1.0, az + 6.2, 137.0F, 0.0F, 6000L, null));
        shots.add(new Shot("admiral_side", -8.0, 1.0, az, -90.0F, 0.0F, 6000L, null));
        shots.add(new Shot("admiral_back", 0.0, 1.0, az - 8.0, 0.0F, 0.0F, 6000L, null));
        shots.add(new Shot("admiral_back_34", -5.5, 1.0, az - 6.0, -42.0F, 0.0F, 6000L, null));
        shots.add(new Shot("admiral_face", 0.4, 2.75, az + 3.2, 172.0F, 4.0F, 6000L, null));
        shots.add(new Shot("admiral_night_drawn", 1.5, 1.0, az + 7.5, 168.0F, 0.0F, 18000L, () -> admiralDoes(-1, true)));
        shots.add(new Shot("admiral_night_34", -5.5, 1.4, az + 5.5, -135.0F, 0.0F, 18000L, null));
        shots.add(new Shot("admiral_day_drawn", 1.5, 1.0, az + 7.5, 168.0F, 0.0F, 6000L, null));
        shots.add(new Shot("admiral_cleave_wind", 6.0, 1.0, az + 5.0, 130.0F, 0.0F, 6000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.CLEAVE, false), 10));
        shots.add(new Shot("admiral_cleave_hit", 6.0, 1.0, az + 5.0, 130.0F, 0.0F, 6000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.CLEAVE, false), 13));
        shots.add(new Shot("admiral_sweep", 6.0, 1.0, az + 5.0, 130.0F, 0.0F, 6000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.SWEEP, false), 8));
        shots.add(new Shot("admiral_inferno", 0.0, 3.0, az + 10.0, 180.0F, 14.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.INFERNO, false), 14));
        shots.add(new Shot("admiral_inferno_day", 0.0, 3.0, az + 10.0, 180.0F, 14.0F, 6000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.INFERNO, false), 15));
        shots.add(new Shot("admiral_bite_coil", 8.0, 1.0, az + 2.5, 90.0F, 0.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.LAVA_BITE, false), 9));
        shots.add(new Shot("admiral_bite_trail", 9.0, 1.5, az + 3.5, 90.0F, 4.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.LAVA_BITE, false), 22));
        // the second phase: the fire gathering, the cigar in his hand, the eruption, burning for good; his bar and his line
        shots.add(new Shot("admiral_phase2_gather", 6.0, 1.0, az + 6.0, 135.0F, 0.0F, 18000L, () -> {
            admiralDoes(-1, false);
            if (admiral != null) admiral.forcePhase2();
        }, 24));
        shots.add(new Shot("admiral_phase2_cigar", 3.0, 2.2, az + 3.5, 140.0F, 6.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.PHASE2, false), 40));
        shots.add(new Shot("admiral_phase2_erupt", 6.0, 1.0, az + 7.0, 140.0F, 0.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.PHASE2, false), 60));
        shots.add(new Shot("admiral_phase2_burning", 1.5, 1.0, az + 7.5, 168.0F, 0.0F, 18000L, null, 90));
        shots.add(new Shot("admiral_phase2_day", 5.8, 1.0, az + 6.2, 137.0F, 0.0F, 6000L, null, 30));
        shots.add(new Shot("bar_bosses", 2.0, 1.0, az - 12.0, 180.0F, 0.0F, 6000L, () -> {
            if (admiral != null) admiral.sayForShow("life40");
            if (lord != null) lord.sayForShow("taunt.1");
        }, 30));
        shots.add(new Shot("admiral_tide_raise", 9.0, 1.5, az + 4.0, 90.0F, 2.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.FLAME_TIDE, false), 12));
        shots.add(new Shot("admiral_tide_geysers", 10.0, 2.0, az + 5.0, 90.0F, 6.0F, 18000L,
                () -> admiralDoes(dev.thievestides.entity.AdmiralEntity.FLAME_TIDE, false), 22));
        // the Admiral's fortress: from the sky and from the sea, by day and by night; its gate, its pier and a tower with
        // their gunners, the ramparts and their patrols, his office (seat and desk), the rest rooms, the three floors of
        // the prison (the guards on their chairs, the prisoners in their cells), the beast behind the netherite door
        shots.add(nbShot("navybase_aerial", 128.0, 100.0, 118.0, 135.0F, 38.0F, 6000L, 260));
        shots.add(nbShot("navybase_sea", 76.5, 37.5, 164.0, 180.0F, -6.0F, 6000L, 120));
        shots.add(nbShot("navybase_aerial_night", 128.0, 100.0, 118.0, 135.0F, 38.0F, 18000L, 80));
        shots.add(nbShot("navybase_gate", 76.5, 44.0, 112.0, 180.0F, 10.0F, 6000L, 100));
        shots.add(nbShot("navybase_pier", 76.5, 48.0, -30.0, 0.0F, 10.0F, 6000L, 100));
        shots.add(nbShot("navybase_tower", 41.0, 66.0, 92.0, 142.0F, 22.0F, 6000L, 80));
        shots.add(nbShot("navybase_walls", 44.5, 50.0, 17.5, 63.0F, 6.0F, 6000L, 80));
        shots.add(nbShot("navybase_office", 76.5, 84.0, 39.5, 180.0F, 14.0F, 6000L, 80));
        shots.add(nbShot("navybase_office_west", 83.5, 84.0, 39.5, 125.0F, 14.0F, 6000L, 60));
        shots.add(nbShot("navybase_office_east", 70.0, 84.0, 30.0, -70.0F, 12.0F, 6000L, 60));
        shots.add(nbShot("navybase_office_back", 76.5, 85.5, 29.6, 0.0F, 25.0F, 6000L, 60));
        shots.add(nbShot("navybase_admiral_desk", 78.5, 85.2, 37.5, 160.0F, 14.0F, 6000L, 60));
        shots.add(nbShot("navybase_admiral_desk_side", 82.5, 85.0, 32.5, 100.0F, 10.0F, 6000L, 60));
        shots.add(nbShot("navybase_infirmary", 58.5, 48.2, 45.0, 180.0F, 15.0F, 6000L, 80));
        shots.add(nbShot("navybase_prison_top", 76.5, 33.2, 64.5, 180.0F, 4.0F, 6000L, 80));
        shots.add(nbShot("navybase_prison_mid", 60.5, 20.2, 47.5, -90.0F, 0.0F, 6000L, 80));
        shots.add(nbShot("navybase_prison_deep", 76.5, 7.2, 58.5, 180.0F, 0.0F, 6000L, 80));
        shots.add(nbShot("navybase_beast", 76.5, 7.2, 57.0, 0.0F, 6.0F, 6000L, 80));
        // (05/12) the life of the fortress: the meals, the classes, the library, the training ground, the workshops, the
        // war room, the courtyard in the evening, the dormitories at night, the ramparts and their patrols
        shots.add(nbShot("navybase_mess", 42.0, 46.8, 65.0, 150.0F, 22.0F, 5800L, 140));
        shots.add(nbShot("navybase_mess_close", 44.0, 45.6, 58.5, 90.0F, 12.0F, 5800L, 60));
        shots.add(nbShot("navybase_cooks_close", 118.5, 45.9, 38.5, 110.0F, 18.0F, 5800L, 60));
        shots.add(nbShot("navybase_kitchen", 114.5, 46.4, 46.0, 180.0F, 16.0F, 5800L, 100));
        shots.add(nbShot("navybase_class", 102.5, 60.8, 19.5, 40.0F, 18.0F, 2500L, 140));
        shots.add(nbShot("navybase_class_front", 94.5, 60.6, 33.6, 180.0F, 18.0F, 2500L, 80));
        shots.add(nbShot("navybase_class_side", 89.5, 59.8, 31.5, 260.0F, 12.0F, 2500L, 60));
        shots.add(nbShot("navybase_library", 60.5, 61.0, 27.5, 90.0F, 25.0F, 2500L, 100));
        shots.add(nbShot("navybase_training", 57.5, 48.5, 76.0, 180.0F, 22.0F, 2500L, 100));
        shots.add(nbShot("navybase_workshop", 102.5, 50.5, 54.0, 150.0F, 15.0F, 2500L, 100));
        shots.add(nbShot("navybase_warroom", 97.5, 70.5, 48.5, 140.0F, 22.0F, 8000L, 140));
        shots.add(nbShot("navybase_courtyard", 76.5, 50.0, 76.0, 180.0F, 25.0F, 12800L, 120));
        shots.add(nbShot("navybase_dormitory", 66.5, 50.5, 54.5, 140.0F, 20.0F, 18000L, 160));
        shots.add(nbShot("navybase_rampart", 40.5, 54.0, 98.0, 120.0F, 25.0F, 6000L, 100));
        // (05/12) the Admiral's inspection: on the training ground, his men saluting him
        shots.add(new Shot("navybase_inspection", NB_X + 64.5 - 76.5, SEA - origin.getY() + 48.5 - 35.0, NB_Z + 74.5 - 66.5, 120.0F, 22.0F, 8000L, () -> {
            net.minecraft.server.level.ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
            dev.thievestides.NavyBase.settle(level);
            dev.thievestides.NavyBase.inspectNow(level, 34);
        }, 70));
        shots.add(nbShot("navybase_prison_guard", 76.5, 34.6, 54.5, 180.0F, 18.0F, 6000L, 60));
        // the flagship (bow east): broadside, from the bow quarter, at night (the ghostly sea), the Lord at his wheel
        // (she is put to sea when the camera gets there: her chunks were only loaded for the water before)
        shots.add(new Shot("flagship_side", 0.0, SEA - origin.getY() + 24.0, FLAG_Z + 68.0, 180.0F, 10.0F, 6000L, () -> {
            ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
            flagship = dev.thievestides.ship.SeaSpawner.placeLordsShip(level, origin.getX() + 0.5, SEA, origin.getZ() + FLAG_Z + 0.5, -90.0F);
        }, 100));
        shots.add(new Shot("flagship_bow", 75.0, SEA - origin.getY() + 18.0, FLAG_Z + 40.0, 118.0F, 6.0F, 6000L, null));
        shots.add(new Shot("flagship_night", 0.0, SEA - origin.getY() + 24.0, FLAG_Z + 68.0, 180.0F, 10.0F, 18000L, null));
        shots.add(new Shot("flagship_helm", -22.0, SEA - origin.getY() + 13.5, FLAG_Z - 4.0, 58.0F, 8.0F, 6000L, null));
        shots.add(new Shot("flagship_wheel", -33.0, SEA - origin.getY() + 15.0, FLAG_Z - 4.0, -56.0F, 22.0F, 6000L, null));
        shots.add(new Shot("flagship_glow_low", 0.0, SEA - origin.getY() + 3.0, FLAG_Z + 40.0, 180.0F, 0.0F, 18000L, null));
        shots.add(new Shot("flagship_glow_top", 0.0, SEA - origin.getY() + 46.0, FLAG_Z + 40.0, 180.0F, 50.0F, 18000L, null));
        shots.add(new Shot("flagship_glow_stern", 0.0, SEA - origin.getY() + 7.0, FLAG_Z - 80.0, 0.0F, 0.0F, 18000L, null));
        shots.add(new Shot("flagship_helm_night", -22.0, SEA - origin.getY() + 13.5, FLAG_Z - 4.0, 58.0F, 8.0F, 18000L, null));
        // the Lord's hunt: she comes down out of a fog and a storm, then lands (the fog clearing)
        shots.add(new Shot("flagship_arrival_fog", 0.0, 0.0, 0.0, 90.0F, 0.0F, 18000L, () -> {
            if (flagship != null) flagship.beginArrival();
        }, 75));
        shots.add(new Shot("flagship_arrival_landed", 0.0, 0.0, 0.0, 90.0F, 0.0F, 18000L, null, 75));
    }

    private static void quit(Minecraft mc, String why) {
        log("done: " + why);
        mc.stop();
    }

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    private static void log(String s) {
        LOG.info("[autoshot] " + s);
    }
}
