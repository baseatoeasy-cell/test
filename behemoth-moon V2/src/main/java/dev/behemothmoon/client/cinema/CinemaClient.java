package dev.behemothmoon.client.cinema;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.cinema.CinemaNet;
import dev.behemothmoon.cinema.Plan;
import dev.behemothmoon.client.BehemoonArrival;
import dev.behemothmoon.client.BehemoonSky;
import dev.behemothmoon.client.BehemoonTitle;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ToastAddEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * v2.38.0 - the film of the first arrival, on the screen of the one who arrives. Drawn by the game itself (its blocks,
 * its creatures, its sky, the shader in use): only the camera, the hour of the day and a few creatures that exist on
 * this screen alone are the film's. The cuts between lands wait in the black until the next land is drawn.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class CinemaClient {

    /** Where each shot of the script (1 to 10) takes place. */
    private static final String[] PLACE = {"", "val", "val", "val", "mer", "mer", "grotte", "ecarlate", "ecarlate", "val", "val"};
    private static final float[] LENGTH = {0, 5, 7, 7, 7, 7, 7, 7, 6, 7, 5};
    /** Seconds: the screen goes black, stays so at least, and opens again, when the land changes. */
    private static final float OUT = 0.5F, BLACK = 0.45F, IN = 0.7F;
    private static final float SKIP = 1.3F;

    private enum State { OFF, PLAY, WAIT, CLOSE }

    /** A clock for the test films, where each image is a fixed slice of time; null: the real one. */
    public static DoubleSupplier testClock;

    private static State state = State.OFF;
    private static boolean again;
    private static ClientLevel level;
    private static final Plan[] plans = new Plan[11];
    private static final float[] ends = new float[11];
    private static int shot;
    private static String place = "val";
    private static double clock, last, shotStart, waitStart;
    private static boolean landThere;
    private static int steady, viewed, counted;
    private static double waitReal;
    private static boolean dressed;
    private static double hour;
    private static boolean realHour;
    private static long realDay, realAt, lastSet;
    private static Vec3 home;
    private static float homeYaw;
    private static Eye eye;
    private static float yaw, pitch, fov = 70;
    private static float skyYaw, skyPitch;
    private static double skyHour;
    private static boolean skyFound;
    private static CameraType view;
    private static boolean gui;
    private static float held;
    private static final List<Live> cast = new ArrayList<>();
    private static final List<Toast> toasts = new ArrayList<>();
    private static CinemaMusic music, bed;
    private static int nextId = -7_300_000;

    /** The camera's bearer: an entity that belongs to no world. Its eyes are at a player's height, so nothing eases at the first cut. */
    private static final class Eye extends Marker {
        Eye(Level level) {
            super(EntityType.MARKER, level);
        }

        @Override
        protected float getEyeHeight(Pose pose, EntityDimensions size) {
            return 1.62F;
        }
    }

    private static final class Live {
        final BehemoonCreature body;
        final Plan.Actor part;
        final boolean free;
        int clip, sound;

        Live(BehemoonCreature body, Plan.Actor part) {
            this.body = body;
            this.part = part;
            String move = body.baseSpecies().move();
            this.free = "swim".equals(move) || "flyer".equals(move) || "perch".equals(move);
        }
    }

    private CinemaClient() {
    }

    public static boolean active() {
        return state != State.OFF;
    }

    public static String describe() {
        return state + " shot " + shot + " (" + place + ") at " + String.format(java.util.Locale.ROOT, "%.2f", clock) + ", cast " + cast.size();
    }

    public static int shot() {
        return shot;
    }

    /** The clock of the title and of the descent: the film's own when one is being tested. */
    public static long millis() {
        return testClock != null ? (long) (testClock.getAsDouble() * 1000.0) : System.currentTimeMillis();
    }

    private static double now() {
        return testClock != null ? testClock.getAsDouble() : System.nanoTime() / 1.0E9;
    }

    // ------------------------------------------------------------------ messages

    public static void receive(int what, String where, CompoundTag data) {
        switch (what) {
            case 0 -> start(data);
            case 1 -> {
                if (active() && where.equals(place)) {
                    if (!where.equals("val")) {
                        Plan.loadAll(data).forEach(p -> plans[p.number] = p);
                    }
                    Plan first = nextOf(place);
                    if (first != null) {
                        aim(first, 0);
                        carry(first);
                    }
                }
            }
            case 2 -> {
                if (active() && where.equals(place)) {
                    if (data.getBoolean("there")) {
                        landThere = true;
                    } else {
                        skipPlace();
                    }
                }
            }
            default -> {
                if (active()) {
                    close(false);
                }
            }
        }
    }

    private static void start(CompoundTag data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            CinemaNet.ask("");
            return;
        }
        if (active()) {
            leave();
        }
        java.util.Arrays.fill(plans, null);
        Plan.loadAll(data).forEach(p -> plans[p.number] = p);
        again = data.getBoolean("again");
        skyFound = false;
        level = mc.level;
        hour = again || !BehemoonArrival.first() ? 23600 : BehemoonArrival.dawn();
        realDay = BehemoonArrival.first() && dawnReal >= 0 ? dawnReal + level.getGameTime() - dawnAt : level.getDayTime();
        realAt = level.getGameTime();
        dawnReal = -1;
        lastSet = -1;
        BehemoonArrival.handOver();
        BlockPos altar = BlockPos.of(data.getLong("altar"));
        double onIt = altar.getY() + 1.0;
        home = new Vec3(altar.getX() + 0.5, Math.abs(mc.player.getY() - onIt) < 0.6 ? onIt : mc.player.getY(), altar.getZ() + 0.5);
        homeYaw = mc.player.getYRot();
        float e = 0;
        for (int i = 1; i <= 10; i++) {
            e += LENGTH[i];
            ends[i] = e;
        }
        clock = 0;
        last = now();
        place = "val";
        held = 0;
        view = mc.options.getCameraType();
        gui = mc.options.hideGui;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = true;
        eye = new Eye(level);
        state = State.PLAY;
        mc.setScreen(new CinemaScreen());
        mc.getMusicManager().stopPlaying();
        music = CinemaMusic.play(ModSounds.CINEMA_VOYAGE.get(), SoundSource.MUSIC, 0.0F, 1.0F);
        if (Plan.STUDIO && !wanted(1)) {
            shot = 0;
            next();
        } else {
            play(1);
        }
        mc.setCameraEntity(eye);
        BehemothMoon.LOGGER.info("[Cinema] the film begins{}", again ? " (again)" : "");
    }

    /** The real hour before the first descent turned it to dawn. */
    private static long dawnReal = -1, dawnAt;

    // ------------------------------------------------------------------ the cutting

    private static final java.util.Set<String> WANTED = java.util.Set.of(System.getProperty("behemothmoon.studio.shots", "1+2+3+4+5+6+7+8+9+10").split("\\+"));
    /** How long the machine that shoots may take to draw a place (seconds). */
    private static final int STUDIO_WAIT = Integer.getInteger("behemothmoon.studio.wait", 1800);

    private static boolean wanted(int number) {
        return !Plan.STUDIO || WANTED.contains(Integer.toString(number));
    }

    /** The machine that shoots records only the shots themselves. */
    public static boolean playing() {
        return state == State.PLAY;
    }

    private static Plan nextOf(String where) {
        for (int i = shot + (state == State.WAIT ? 0 : 1); i <= 10; i++) {
            if (PLACE[i].equals(where) && plans[i] != null) {
                return plans[i];
            }
            if (!PLACE[i].equals(where) && i > shot) {
                break;
            }
        }
        return null;
    }

    private static void play(int number) {
        clearCast();
        shot = number;
        Plan p = plans[number];
        shotStart = clock;
        state = State.PLAY;
        if (Plan.STUDIO) {
            ends[number] = (float) clock + LENGTH[number];
        }
        float least = LENGTH[number] * 0.74F;
        if (ends[number] - clock < least) { // the land came late: the shot keeps enough time to be seen, the rest follows
            float shift = (float) (least - (ends[number] - clock));
            for (int i = number; i <= 10; i++) {
                ends[i] += shift;
            }
        }
        realHour = p.hour == -2;
        if (p.hour >= 0) {
            hour = p.hour;
        }
        BehemoonSky.redMoonScale = Plan.STUDIO && p.redMoon ? 2.3F : 1.0F;
        if (p.redMoon) {
            redMoon(p);
        }
        if (p.sky) {
            if (!skyFound) {
                night();
            }
            hour = skyHour;
        }
        BehemoonSky.snapLands();
        for (Plan.Actor a : p.actors) {
            Live l = enter(p, a);
            if (l != null) {
                cast.add(l);
            }
        }
        if (!Plan.STUDIO && place.equals("val") && number != 1 && number != 10) {
            standIn();
        }
        carry(p);
        aim(p, 0);
        if (number == 9) {
            if (music != null) {
                music.fade(2.2F);
            }
            music = CinemaMusic.play(ModSounds.CINEMA_CIEL.get(), SoundSource.MUSIC, 0.6F, 1.0F);
        }
        SoundEvent air = switch (number) {
            case 1, 10 -> null;
            case 2 -> ModSounds.CINEMA_AIR_VAL.get();
            case 4 -> ModSounds.CINEMA_AIR_MER.get();
            case 5 -> ModSounds.CINEMA_AIR_FOND.get();
            case 6 -> ModSounds.CINEMA_AIR_GROTTE.get();
            case 7 -> ModSounds.CINEMA_AIR_CENDRE.get();
            case 8 -> ModSounds.CINEMA_AIR_RIVAGE.get();
            case 9 -> ModSounds.CINEMA_AIR_NUIT.get();
            default -> null;
        };
        if (air != null || number == 10) {
            if (bed != null) {
                bed.fade(number == 5 ? 0.25F : 0.9F);
            }
            bed = air == null ? null : CinemaMusic.play(air, SoundSource.AMBIENT, number == 5 ? 0.1F : 0.7F, 0.9F);
        }
        if (number == 10) {
            title = false;
        }
    }

    private static boolean title;
    private static double over = -1;

    private static void change(String where) {
        Minecraft mc = Minecraft.getInstance();
        state = State.WAIT;
        waitStart = clock;
        waitReal = System.nanoTime() / 1.0E9;
        landThere = false;
        steady = 0;
        viewed = 0;
        dressed = false;
        place = where;
        clearCast();
        CinemaNet.ask(where);
    }

    /** The next shot of the script after this one; its place first if it is another. */
    private static void next() {
        if (Plan.STUDIO) {
            for (int i = shot + 1; i <= 10; i++) {
                if (wanted(i)) {
                    boolean here = shot > 0 && PLACE[i].equals(place) && plans[i] != null;
                    shot = here ? shot : i;
                    if (here) {
                        play(i);
                    } else {
                        change(PLACE[i]);
                    }
                    return;
                }
            }
            close(true);
            return;
        }
        for (int i = shot + 1; i <= 10; i++) {
            if (!PLACE[i].equals(place)) {
                shot = i;
                change(PLACE[i]);
                return;
            }
            if (plans[i] != null) {
                play(i);
                return;
            }
        }
        close(true);
    }

    /** That place is not to be had: on with the following one, without leaving the black. */
    private static void skipPlace() {
        BehemothMoon.LOGGER.info("[Cinema] no {} in this world: on with the film", place);
        String gone = place;
        int i = shot;
        while (i <= 10 && PLACE[i].equals(gone)) {
            i++;
        }
        if (i > 10) {
            close(true);
            return;
        }
        float cut = ends[i - 1] - (float) clock;
        if (cut > 0) {
            for (int k = i - 1; k <= 10; k++) {
                ends[k] -= cut;
            }
        }
        shot = i;
        change(PLACE[i]);
    }

    /** The lights and stones only the film shows. */
    private static void dress() {
        for (int i = shot; i <= 10 && PLACE[i].equals(place); i++) {
            if (plans[i] == null) {
                continue;
            }
            for (Plan.Prop p : plans[i].props) {
                try {
                    if (level.hasChunkAt(p.at())) {
                        level.setBlock(p.at(), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), p.block(), false).blockState(), 3);
                    }
                } catch (Exception e) {
                    BehemothMoon.LOGGER.debug("[Cinema] {}: {}", p.block(), e.toString());
                }
            }
        }
    }

    private static void advance() {
        Minecraft mc = Minecraft.getInstance();
        double n = now(), dt = Mth.clamp(n - last, 0.0, 0.25);
        last = n;
        clock += dt;
        if (state == State.PLAY) {
            Plan p = plans[shot];
            hour += dt * p.hourSpeed;
            boolean leaving = !Plan.STUDIO && shot < 10 && nextPlace() != null;
            if (shot == 10 && !title && clock - shotStart > 0.5) {
                title = true;
                BehemoonTitle.show();
            }
            if (clock >= ends[shot] - (leaving ? BLACK * 0.8F : 0)) {
                next();
            } else {
                carry(p);
                aim(p, (float) (clock - shotStart));
            }
        }
        if (state == State.WAIT) {
            if (landThere) {
                Plan p = plans[shot];
                if (p == null) {
                    next();
                    return;
                }
                if (!dressed && level.isLightUpdateQueueEmpty()) { // (the light that comes with the land would put these out)
                    dressed = true;
                    dress();
                }
                // the camera goes over the whole place in the black first: every view of it is drawn before the first image
                List<float[]> views = new ArrayList<>();
                for (int i = shot; i <= 10 && PLACE[i].equals(place); i++) {
                    if (plans[i] != null && wanted(i)) {
                        if (plans[i].sky && !skyFound) {
                            night();
                        }
                        for (float f : plans[i].sky || i == 10 ? new float[]{0} : new float[]{0.95F, 0.5F, 0}) {
                            views.add(new float[]{i, plans[i].seconds * f});
                        }
                    }
                }
                if (views.isEmpty()) {
                    views.add(new float[]{shot, 0});
                }
                java.util.Collections.reverse(views);
                views.add(new float[]{shot, 0});
                float[] v = views.get(Math.min(viewed, views.size() - 1));
                Plan seen = plans[(int) v[0]];
                aim(seen, v[1]);
                carryTo(seen.cameraAt(v[1]));
                // (Embeddium hands out its sections a few at a time: "all done" says little, the number on screen must stop growing)
                int count = mc.levelRenderer.countRenderedChunks();
                steady = dressed && level.isLightUpdateQueueEmpty() && mc.levelRenderer.hasRenderedAllChunks() && count == counted ? steady + 1 : 0;
                counted = count;
                if (steady > 4 && viewed < views.size()) {
                    viewed++;
                    steady = 0;
                }
                boolean drawn = viewed >= views.size();
                if (drawn && (Plan.STUDIO || clock - waitStart > BLACK * 0.8F + 0.1F) || clock - waitStart > 4.0 || System.nanoTime() / 1.0E9 - waitReal > (Plan.STUDIO ? STUDIO_WAIT : 90)) {
                    BehemothMoon.LOGGER.info("[Cinema] {} on screen after {} s in the black{}", place, String.format(java.util.Locale.ROOT, "%.2f", System.nanoTime() / 1.0E9 - waitReal), drawn ? "" : " (not all drawn)");
                    play(shot);
                }
            } else if (clock - waitStart > 14.0 || System.nanoTime() / 1.0E9 - waitReal > (Plan.STUDIO ? 1500 : 420)) {
                BehemothMoon.LOGGER.warn("[Cinema] {} never came", place);
                skipPlace();
            }
        } else if (state == State.CLOSE) {
            boolean there = mc.player != null && level.getChunkSource().hasChunk(mc.player.getBlockX() >> 4, mc.player.getBlockZ() >> 4);
            if (there && clock - waitStart > 0.8 || clock - waitStart > 6.0 || Plan.STUDIO) {
                leave();
            }
        }
        if (again && (state == State.PLAY || state == State.WAIT)) {
            held = CinemaScreen.holding() ? held + (float) dt : Math.max(0, held - (float) dt * 3);
            if (held >= SKIP) {
                close(false);
                CinemaNet.ask("");
            }
        }
    }

    /** The place after this one, when the shot being played is the last here (null: it goes on here, or it is the end). */
    private static String nextPlace() {
        for (int i = shot + 1; i <= 10; i++) {
            if (!PLACE[i].equals(place)) {
                return PLACE[i];
            }
            if (plans[i] != null) {
                return null;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ the end

    /** Normal: the camera is in the traveller's eyes, they are given back at once. Otherwise through the black. */
    private static void close(boolean normal) {
        clearCast();
        restore();
        if (normal) {
            CinemaNet.ask("");
            leave();
            return;
        }
        if (music != null) {
            music.fade(1.2F);
        }
        if (bed != null) {
            bed.fade(0.6F);
        }
        state = State.CLOSE;
        waitStart = clock;
    }

    private static void restore() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != null && home != null) {
            place(p, home);
            p.setYRot(homeYaw);
            p.yRotO = homeYaw;
            p.setYHeadRot(homeYaw);
            p.yHeadRotO = homeYaw;
            p.setXRot(0);
            p.xRotO = 0;
        }
        if (level != null && mc.level == level && lastSet >= 0) {
            level.setDayTime(real());
        }
        lastSet = -1;
        realHour = true;
    }

    private static void leave() {
        Minecraft mc = Minecraft.getInstance();
        state = State.OFF;
        over = now();
        clearCast();
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
        if (view != null) {
            mc.options.setCameraType(view);
        }
        mc.options.hideGui = gui;
        if (mc.screen instanceof CinemaScreen) {
            mc.setScreen(null);
        }
        eye = null;
        level = null;
        music = null;
        if (bed != null) {
            bed.fade(1.0F);
            bed = null;
        }
        BehemothMoon.LOGGER.info("[Cinema] the film is over");
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        dawnReal = -1;
        if (active()) {
            leave();
        }
    }

    // ------------------------------------------------------------------ camera, traveller, hour

    private static void aim(Plan p, float t) {
        Vec3 at = p.cameraAt(t);
        yaw = Plan.at(p.camera, t, 4, true);
        pitch = Plan.at(p.camera, t, 5, false);
        fov = Plan.at(p.camera, t, 6, false);
        if (p.sky) {
            float f = Mth.clamp(t / p.seconds, 0, 1);
            f = f * f * (3 - 2 * f);
            yaw = skyYaw - 5 + 10 * f;
            pitch = skyPitch + 5 - 5 * f;
        }
        if (p.number == 10) {
            float k = Mth.clamp((t - p.seconds + 0.9F) / 0.9F, 0, 1);
            fov = Mth.lerp(k * k * (3 - 2 * k), fov, Minecraft.getInstance().options.fov().get());
            yaw = homeYaw + Mth.wrapDegrees(yaw - homeYaw);
        }
        if (eye != null) {
            double y = at.y - 1.62;
            eye.setPos(at.x, y, at.z);
            eye.xo = eye.xOld = at.x;
            eye.yo = eye.yOld = y;
            eye.zo = eye.zOld = at.z;
            eye.setYRot(yaw);
            eye.yRotO = yaw;
            eye.setXRot(pitch);
            eye.xRotO = pitch;
        }
    }

    private static boolean inFrame() {
        return state == State.PLAY && (shot == 1 || shot == 10);
    }

    /** The traveller's own body on this screen: on the altar when it is filmed, else just behind the camera, unseen (the game draws the land around it). */
    private static void carry(Plan p) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) {
            return;
        }
        if (p.number == 1 || p.number == 10) {
            place(me, home);
            me.setYRot(homeYaw);
            me.yRotO = homeYaw;
            me.setYHeadRot(homeYaw);
            me.yHeadRotO = homeYaw;
            me.yBodyRot = me.yBodyRotO = homeYaw;
            me.setXRot(0);
            me.xRotO = 0;
            return;
        }
        Vec3 at = p.cameraAt(state == State.PLAY ? (float) (clock - shotStart) : 0);
        carryTo(at);
    }

    private static void carryTo(Vec3 at) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me != null) {
            double r = Math.toRadians(yaw);
            place(me, at.add(Math.sin(r) * 1.4, -1.62, -Math.cos(r) * 1.4));
        }
    }

    /** For the test films: the machine that makes them is slow; what it waits for in the black is left out. */
    public static boolean waiting() {
        return state == State.WAIT && (Plan.STUDIO || clock - waitStart > 0.6);
    }

    private static void place(LocalPlayer me, Vec3 at) {
        me.setPos(at.x, at.y, at.z);
        me.xo = me.xOld = at.x;
        me.yo = me.yOld = at.y;
        me.zo = me.zOld = at.z;
        me.setDeltaMovement(Vec3.ZERO);
        me.fallDistance = 0;
    }

    private static long real() {
        return realDay + (level == null ? 0 : level.getGameTime() - realAt);
    }

    /** The film's hour, on this screen only (the server's own keeps coming, and is given back at the end). */
    private static void setHour() {
        long day = level.getDayTime();
        if (lastSet < 0 || day < lastSet || day > lastSet + 12) {
            if (lastSet >= 0) {
                realDay = day;
                realAt = level.getGameTime();
            }
        }
        lastSet = realHour ? real() : (long) hour;
        level.setDayTime(lastSet);
        level.setRainLevel(0);
        level.setThunderLevel(0);
    }

    /** A dusk when Vesh, nearly full, hangs low over the horizon in the middle of what the camera sees. */
    private static void redMoon(Plan p) {
        float towards = Plan.at(p.camera, p.seconds * 0.55F, 4, true);
        double best = -1.0E9;
        double az = 0, high = 0;
        for (int day = 0; day < 700; day++) {
            for (int t = 12500; t <= 14100; t += 100) {
                long when = day * 24000L + t;
                float tod = level.dimensionType().timeOfDay(when);
                org.joml.Vector3f m = BehemoonSky.moonDirection(2, tod, when / 24000.0);
                double e = Math.toDegrees(Math.asin(Mth.clamp(m.y, -1, 1)));
                double a = Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-m.x, m.z)) - towards));
                double score = Math.cos(Math.toRadians(BehemoonSky.elongation(2, when / 24000.0))) * 1.2 - Math.abs(e - 11) * 0.12 - Math.max(0, a - 8) * 0.09 - Math.abs(t - 13100) * 0.0008;
                if (score > best) {
                    best = score;
                    hour = when;
                    az = a;
                    high = e;
                }
            }
        }
        BehemothMoon.LOGGER.info("[Cinema] the red moon: day time {}, {} degrees from the middle, {} up", (long) hour, (int) az, (int) high);
        if (az > 40) {
            hour = p.hour;
        }
    }

    /** The most beautiful night of the coming moons: Ilun, Kaelun and Vesh up together around the Overworld. */
    private static void night() {
        org.joml.Vector3f world = BehemoonSky.worldDirection();
        double best = -1.0E9;
        hour = 18000;
        for (int day = 0; day < 240; day++) {
            for (int t = 14800; t <= 21200; t += 400) {
                long when = day * 24000L + t;
                float tod = level.dimensionType().timeOfDay(when);
                org.joml.Vector3f[] m = new org.joml.Vector3f[3];
                double score = 0;
                double wa = Math.toDegrees(Math.atan2(-world.x, world.z)), we = Math.toDegrees(Math.asin(world.y));
                double a0 = 0, a1 = 0, e0 = we, e1 = we; // the box they stand in, in degrees around the Overworld
                for (int i = 0; i < 3; i++) {
                    m[i] = BehemoonSky.moonDirection(i, tod, when / 24000.0);
                    float lit = BehemoonSky.elongation(i, when / 24000.0);
                    score += Math.cos(Math.toRadians(lit)) * 0.35; // full rather than new
                    double e = Math.toDegrees(Math.asin(Mth.clamp(m[i].y, -1, 1)));
                    score -= e < 14 ? (14 - e) * 0.3 : e > 58 ? (e - 58) * 0.2 : 0;
                    double w = Math.toDegrees(m[i].angle(world));
                    score -= w > 40 ? (w - 40) * 0.12 : w < 17 ? (17 - w) * 0.25 : 0;
                    double az = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-m[i].x, m[i].z)) - wa);
                    a0 = Math.min(a0, az);
                    a1 = Math.max(a1, az);
                    e0 = Math.min(e0, e);
                    e1 = Math.max(e1, e);
                }
                for (int i = 0; i < 3; i++) {
                    double w = Math.toDegrees(m[i].angle(m[(i + 1) % 3]));
                    score -= w < 15 ? (15 - w) * 0.2 : w > 66 ? (w - 66) * 0.12 : 0;
                }
                score -= Math.max(0, e1 - e0 - 27) * 0.3 + Math.max(0, a1 - a0 - 62) * 0.15;
                if (score > best) {
                    best = score;
                    hour = when;
                    skyYaw = (float) (wa + (a0 + a1) / 2);
                    skyPitch = (float) Mth.clamp(-(e0 + e1) / 2 + 0.5, -46, -14);
                }
            }
        }
        skyHour = hour;
        skyFound = true;
        BehemothMoon.LOGGER.info("[Cinema] the sky: day time {}, yaw {}, pitch {} (score {})", (long) hour, skyYaw, skyPitch, String.format(java.util.Locale.ROOT, "%.2f", best));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!active()) {
            if (BehemoonArrival.first() && mc.level != null && dev.behemothmoon.world.Behemoon.is(mc.level)) { // coming down for the first time: at dawn
                if (dawnReal < 0) {
                    dawnReal = mc.level.getDayTime();
                    dawnAt = mc.level.getGameTime();
                }
                mc.level.setDayTime(BehemoonArrival.dawn());
            } else if (!toasts.isEmpty()) { // the film could not be shown
                List<Toast> late = new ArrayList<>(toasts);
                toasts.clear();
                late.forEach(t -> mc.getToasts().addToast(t));
            }
            return;
        }
        if (mc.level != level || mc.player == null) {
            leave();
            return;
        }
        advance();
        if (!active()) {
            return;
        }
        if (mc.getCameraEntity() != eye && state != State.CLOSE) {
            mc.setCameraEntity(eye);
        }
        if (state != State.CLOSE) {
            setHour();
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        dev.behemothmoon.cinema.Cinema.beamOnScreen = beam();
        if (!active() || event.phase != TickEvent.Phase.END || Minecraft.getInstance().level != level) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.getMusicManager().stopPlaying();
        if (state == State.PLAY) {
            float t = (float) (clock - shotStart);
            for (Live l : cast) {
                act(plans[shot], l, t);
            }
            carry(plans[shot]);
        }
        if (state != State.CLOSE && !(mc.screen instanceof CinemaScreen)) {
            mc.setScreen(new CinemaScreen());
        }
    }

    // ------------------------------------------------------------------ the cast

    private static Live enter(Plan p, Plan.Actor a) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id(a.species));
        Entity e = type == null || a.way.isEmpty() ? null : type.create(level);
        if (!(e instanceof BehemoonCreature c)) {
            BehemothMoon.LOGGER.warn("[Cinema] no {}", a.species);
            return null;
        }
        c.setVariant(a.variant);
        c.setSilent(true);
        c.setNoGravity(true);
        c.noPhysics = true;
        Live l = new Live(c, a);
        int id = nextId--;
        c.setId(id);
        act(p, l, 0);
        settle(c);
        level.putNonPlayerEntity(id, c);
        if (c.clip().isEmpty()) {
            c.act(c.species().idle, true);
        }
        return l;
    }

    private static void settle(BehemoonCreature c) {
        c.xo = c.xOld = c.getX();
        c.yo = c.yOld = c.getY();
        c.zo = c.zOld = c.getZ();
        c.yRotO = c.getYRot();
        c.yBodyRotO = c.yBodyRot;
        c.yHeadRotO = c.yHeadRot;
    }

    private static void act(Plan p, Live l, float t) {
        BehemoonCreature c = l.body;
        Vec3 at = p.actorAt(l.part, t);
        c.setPos(at.x, at.y, at.z);
        float turn = Plan.at(l.part.way, t, 4, true);
        Vec3 d = p.actorAt(l.part, t + 0.15F).subtract(p.actorAt(l.part, Math.max(0, t - 0.15F)));
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        if (Float.isNaN(turn)) {
            turn = flat > 1.0E-3 ? (float) Plan.yaw(d) : c.getYRot();
        }
        c.setYRot(turn);
        c.yBodyRot = turn;
        c.yHeadRot = turn;
        if (l.free && flat > 1.0E-3) {
            c.setBodyPitch((float) Mth.clamp(-Math.toDegrees(Math.atan2(d.y, flat)) * 0.75, -40, 40));
        }
        while (l.clip < l.part.clips.size()) {
            String[] q = l.part.clips.get(l.clip).split("\\|");
            if (t < Float.parseFloat(q[0])) {
                break;
            }
            c.act(q[1], q.length < 3 || q[2].equals("1"));
            l.clip++;
        }
        while (l.sound < l.part.sounds.size()) {
            String[] q = l.part.sounds.get(l.sound).split("\\|");
            if (t < Float.parseFloat(q[0])) {
                break;
            }
            l.sound++;
            SoundEvent s = c.sound(q[1]);
            if (s != null) {
                // heard as from near the lens: the frame decides, not the distance
                Vec3 from = eye == null ? at : eye.position().add(at.subtract(eye.position()).normalize().scale(Math.min(9, at.distanceTo(eye.position()))));
                level.playLocalSound(from.x, from.y, from.z, s, SoundSource.NEUTRAL, 0.9F, c.getVoicePitch(), false);
            }
        }
    }

    /** Whoever watches stands on the altar all along: when their own body follows the camera, this one is seen in their place. */
    private static final class Double extends net.minecraft.client.player.RemotePlayer {
        private final java.util.UUID who;

        Double(ClientLevel level, LocalPlayer of) {
            super(level, of.getGameProfile());
            who = of.getUUID();
            setUUID(java.util.UUID.randomUUID());
            for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                setItemSlot(slot, of.getItemBySlot(slot).copy());
            }
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, of.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
        }

        @Override
        protected net.minecraft.client.multiplayer.PlayerInfo getPlayerInfo() {
            var net = Minecraft.getInstance().getConnection();
            return net == null ? null : net.getPlayerInfo(who);
        }

        @Override
        public boolean shouldShowName() {
            return false;
        }
    }

    private static int standIn;

    private static void standIn() {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || home == null) {
            return;
        }
        Double d = new Double(level, me);
        standIn = nextId--;
        d.setId(standIn);
        d.setPos(home.x, home.y, home.z);
        d.xo = d.xOld = home.x;
        d.yo = d.yOld = home.y;
        d.zo = d.zOld = home.z;
        d.setNoGravity(true);
        d.setYRot(homeYaw);
        d.yRotO = d.yBodyRot = d.yBodyRotO = d.yHeadRot = d.yHeadRotO = homeYaw;
        level.putNonPlayerEntity(standIn, d);
    }

    private static void clearCast() {
        if (standIn != 0 && level != null) {
            level.removeEntity(standIn, Entity.RemovalReason.DISCARDED);
            standIn = 0;
        }
        for (Live l : cast) {
            if (level != null) {
                level.removeEntity(l.body.getId(), Entity.RemovalReason.DISCARDED);
            }
        }
        cast.clear();
    }

    // ------------------------------------------------------------------ what the screen shows

    /** 0 to 1: how black the screen is. */
    static float black() {
        if (Plan.STUDIO) {
            return 0; // the fades and the bars are laid on afterwards
        }
        if (state == State.WAIT || state == State.CLOSE) {
            return state == State.CLOSE ? (float) Mth.clamp((clock - waitStart) * 6, 0, 1) : 1;
        }
        float t = (float) (clock - shotStart), b = 0;
        boolean opened = shot == 4 || shot == 6 || shot == 7 || shot == 9 || again && shot == 1;
        if (opened) {
            b = Math.max(b, 1 - t / IN);
        }
        if (nextPlace() != null) {
            b = Math.max(b, 1 - (ends[shot] - BLACK * 0.8F - (float) clock) / OUT);
        }
        if (shot == 1) { // from the dawn to the morning
            b = Math.max(b, 1 - (ends[1] - (float) clock) / 0.35F);
        } else if (shot == 2) {
            b = Math.max(b, 1 - t / 0.5F);
        }
        // the night gives way to the hour it really is
        if (shot == 9) {
            b = Math.max(b, 1 - (ends[9] - (float) clock) / 0.4F);
        } else if (shot == 10) {
            b = Math.max(b, 1 - t / 0.6F);
        }
        b = Mth.clamp(b, 0, 1);
        return b * b * (3 - 2 * b);
    }

    /** 0 to 1: how far the bars are in. */
    static float bars() {
        if (Plan.STUDIO) {
            return 0;
        }
        float b = 1;
        if (again && shot == 1) {
            b = (float) Mth.clamp((clock - shotStart) / 0.8, 0, 1);
        }
        if (shot == 10) {
            b = Mth.clamp((ends[10] - (float) clock) / 1.1F, 0, 1);
        }
        return b * b * (3 - 2 * b);
    }

    static float skipping() {
        return again ? held / SKIP : -1;
    }

    static float beganAgo() {
        return (float) clock;
    }

    /** The beam of the altar on this screen: it goes out at the first shot (SelenianAltarRenderer). */
    public static float beam() {
        if (!active()) {
            return over < 0 ? 1 : Mth.clamp((float) (now() - over - 0.5) / 4, 0, 1); // it lights up again once the film is over
        }
        if (shot == 1 && state == State.PLAY) {
            float f = Mth.clamp(1 - ((float) (clock - shotStart) - 0.3F) / 3.2F, 0, 1);
            return f * f;
        }
        return 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (active() && state != State.CLOSE) {
            event.setYaw(yaw);
            event.setPitch(pitch);
            event.setRoll(0);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active() && state != State.CLOSE) {
            event.setFOV(fov);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (active()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockOverlay(RenderBlockScreenEffectEvent event) {
        if (active()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayer(RenderPlayerEvent.Pre event) {
        if (active() && event.getEntity() == Minecraft.getInstance().player) {
            boolean close = eye != null && shot == 10 && eye.position().distanceTo(home) < 0.95;
            if (!inFrame() || close) {
                event.setCanceled(true);
            }
        }
    }

    /** The advancements won meanwhile are shown when the film is over. */
    @SubscribeEvent
    public static void onToast(ToastAddEvent event) {
        if (active() || BehemoonArrival.first()) {
            toasts.add(event.getToast());
            event.setCanceled(true);
        }
    }

    /** Nothing opens over the film. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreen(ScreenEvent.Opening event) {
        if (active() && state != State.CLOSE && event.getNewScreen() != null && !(event.getNewScreen() instanceof CinemaScreen)
                && !(event.getNewScreen() instanceof net.minecraft.client.gui.screens.DeathScreen)
                && !(event.getNewScreen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen)) {
            event.setCanceled(true);
        }
    }

    /** In the black between two lands the camera goes ahead over the next one: none of it is heard. Nor the altar's hum, but at the first shot. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (!active() || event.getSound() == null) {
            return;
        }
        ResourceLocation s = event.getSound().getLocation();
        if (s.getPath().startsWith("cinema.")) {
            return;
        }
        if (state == State.WAIT || s.getPath().startsWith("block.beacon.") && shot != 1) {
            event.setSound(null);
        }
    }
}
