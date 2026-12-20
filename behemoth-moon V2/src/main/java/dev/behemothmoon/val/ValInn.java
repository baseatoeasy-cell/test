package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * v2.33.0 - the innkeeper at work (ChatGPT's lot "aubergistes", Integration/gestes.json and 02-ANIMATIONS.md): at each
 * work round (the game's "work at the job site") he picks what the inn needs - the stew to serve on a free table, a
 * pot to fill from the prepared roots, roots to cut, a mug to draw - goes to that piece of furniture (one worker at a
 * time on it), stands at its mark facing it, and plays the gesture with the piece itself, both from the same tick; the
 * sounds come at their marks, and at the gesture's mark the inn's stock moves: 4 slices cut = 1 prepared portion on
 * the block, a stew cooked = 1 portion in the pot (from 1 prepared), a mug drawn = 1 drink at the tap, a tray carried =
 * the table laid. Players take the drinks at the tap and the meal on the laid table. With nothing to do he eats a bite
 * or drinks a sip at his counter, and greets the players who come to it. No rooms (Alexandre: not wanted).
 */
public final class ValInn {

    /** A gesture: its clip, length in ticks, the piece it is done at, the piece's state after, the stock mark, its sounds. */
    public record Gesture(String clip, int ticks, ValInnBlocks.Kind at, String after, int mark, Object[][] sounds) {
    }

    public static final Gesture COUPER = new Gesture("couper", 72, ValInnBlocks.Kind.BILLOT, "decoupe", 54,
            new Object[][]{{16, "coupe_1", 0.67F}, {29, "coupe_2", 0.6F}, {42, "coupe_3", 0.67F}, {54, "coupe_4", 0.6F}});
    public static final Gesture MIJOTER = new Gesture("mijoter", 96, ValInnBlocks.Kind.FOURNEAU, "repos", 95,
            new Object[][]{{0, "bouillon", 0.34F}, {5, "louche_1", 0.225F}, {52, "louche_2", 0.225F}});
    public static final Gesture TIRER = new Gesture("tirer", 84, ValInnBlocks.Kind.TIREUSE, "repos", 59,
            new Object[][]{{22, "levier_ouvert", 0.32F}, {24, "orge", 0.416F}, {58, "levier_ferme", 0.38F}});
    public static final Gesture SERVIR = new Gesture("servir", 72, ValInnBlocks.Kind.TABLE, "dresse", 42,
            new Object[][]{{14, "tissu", 0.123F}, {42, "plateau", 0.492F}});
    public static final Gesture BOIRE = new Gesture("boire", 76, null, null, -1, new Object[][]{{31, "gorge_1", 0.238F}, {41, "gorge_2", 0.238F}});
    public static final Gesture GRIGNOTER = new Gesture("grignoter", 68, null, null, -1,
            new Object[][]{{22, "croute", 0.47F}, {34, "mie", 0.226F}, {42, "mie", 0.226F}});
    public static final Gesture SALUER = new Gesture("saluer", 56, null, null, -1, new Object[][]{{2, "tissu", 0.123F}});
    /** The gestures in the order of their kinds in ValGestureFx (10 + index). */
    public static final List<Gesture> ALL = List.of(COUPER, MIJOTER, TIRER, SERVIR, BOIRE, GRIGNOTER, SALUER);

    private static final DeferredRegister<SoundEvent> REG = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BehemothMoon.MOD_ID);
    private static final Map<String, RegistryObject<SoundEvent>> SOUNDS = new HashMap<>();

    static {
        for (String s : new String[]{"bouillon", "cle", "cloche", "coupe_1", "coupe_2", "coupe_3", "coupe_4", "croute", "gorge_1", "gorge_2",
                "levier_ferme", "levier_ouvert", "louche_1", "louche_2", "mie", "orge", "pas_1", "pas_2", "plateau", "tissu", "trousseau"}) {
            SOUNDS.put(s, REG.register("val.auberge." + s, () -> SoundEvent.createVariableRangeEvent(BehemothMoon.id("val.auberge." + s))));
        }
    }

    public static void register(IEventBus modBus) {
        REG.register(modBus);
    }

    private static final class Work {
        final Gesture g;
        final BlockPos post;
        final Vec3 stand;
        final float yaw;
        final long began;
        int phase;
        long at;

        Work(Gesture g, BlockPos post, Vec3 stand, float yaw, long began) {
            this.g = g;
            this.post = post;
            this.stand = stand;
            this.yaw = yaw;
            this.began = began;
        }
    }

    private static final Map<Villager, Work> RUN = new WeakHashMap<>();
    /** Furniture in use: by whom, until when. */
    private static final Map<BlockPos, Long> TAKEN = new HashMap<>();
    private static final Map<UUID, Long> GREETED = new HashMap<>();

    /** The meal laid on a table: a slice of bread, a roasted turnip and a cut of Valcorne. */
    static List<ItemStack> meal() {
        List<ItemStack> out = new ArrayList<>();
        for (String id : new String[]{"pain_ilun", "navet_nacre_roti", "viande_valcorne_cuite"}) {
            var i = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
            if (i != null && i != net.minecraft.world.item.Items.AIR) {
                out.add(new ItemStack(i));
            }
        }
        return out;
    }

    static boolean busy(Villager v) {
        return RUN.containsKey(v);
    }

    /** Every tick of an innkeeper; {@code round} when the game has him work at his counter now. */
    static void tick(Villager v, ServerLevel level, long now, boolean round) {
        Work w = RUN.get(v);
        if (w == null) {
            if (round) {
                start(v, level, now);
            } else if (now % 20 == v.getId() % 20) {
                greet(v, level, now);
            }
            return;
        }
        var b = v.getBrain();
        if (v.isSleeping() || v.isTrading() || v.hurtTime > 0 || b.isActive(Activity.PANIC) || !v.isAlive() || now - w.began > 260
                || w.post != null && !(level.getBlockEntity(w.post) instanceof ValInnBlocks.Piece)) {
            stop(v, w, level);
            return;
        }
        b.eraseMemory(MemoryModuleType.WALK_TARGET);
        if (w.post != null) {
            b.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(w.post));
        }
        Vec3 at = v.position();
        double dx = w.stand.x - at.x, dz = w.stand.z - at.z, d = Math.sqrt(dx * dx + dz * dz);
        if (w.phase == 0) {
            if (d < 0.08) {
                begin(v, w, level, now);
            } else if (d <= 0.75 || v.getNavigation().isDone() && d <= 1.25) {
                v.getNavigation().stop();
                w.phase = 1;
            } else if (now - w.began > 100) {
                stop(v, w, level);
            } else if (v.getNavigation().isDone()) {
                v.getNavigation().moveTo(w.stand.x, w.stand.y, w.stand.z, 0.5);
            }
        } else if (w.phase == 1) {
            v.getNavigation().stop();
            v.setPos(at.x + dx * 0.4, at.y, at.z + dz * 0.4);
            face(v, w.yaw);
            if (d < 0.012 || now - w.began > 90) {
                begin(v, w, level, now);
            }
        } else {
            v.getNavigation().stop();
            v.setDeltaMovement(0, v.getDeltaMovement().y, 0);
            face(v, w.yaw);
            long t = now - w.at;
            for (Object[] s : w.g.sounds()) {
                if ((Integer) s[0] == t && !v.isSilent()) {
                    level.playSound(null, w.post != null ? w.post.getX() + 0.5 : v.getX(), v.getY() + 1.0, w.post != null ? w.post.getZ() + 0.5 : v.getZ(),
                            SOUNDS.get((String) s[1]).get(), SoundSource.NEUTRAL, (Float) s[2] * 1.6F, 0.97F + level.random.nextFloat() * 0.06F);
                }
            }
            if (t == w.g.mark()) {
                mark(v, w, level, now);
            }
            if (t >= w.g.ticks()) {
                RUN.remove(v);
                if (w.post != null) {
                    TAKEN.remove(w.post);
                }
            }
        }
    }

    private static void face(Villager v, float yaw) {
        v.setYRot(yaw);
        v.setYBodyRot(yaw);
        v.setYHeadRot(yaw);
    }

    /** What the inn needs now, at which piece within 12 blocks of his counter (free, reachable). */
    private static void start(Villager v, ServerLevel level, long now) {
        GlobalPos site = v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if (site == null || site.dimension() != level.dimension()) {
            return;
        }
        BlockPos counter = site.pos();
        Map<ValInnBlocks.Kind, List<ValInnBlocks.Piece>> near = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(counter.offset(-12, -3, -12), counter.offset(12, 3, 12))) {
            if (level.getBlockEntity(p) instanceof ValInnBlocks.Piece piece) {
                Long until = TAKEN.get(p);
                if (until == null || until < now) {
                    near.computeIfAbsent(piece.kind(), k -> new ArrayList<>()).add(piece);
                }
            }
        }
        ValInnBlocks.Piece pot = pick(near, ValInnBlocks.Kind.FOURNEAU, p -> p.stock > 0);
        ValInnBlocks.Piece table = pick(near, ValInnBlocks.Kind.TABLE, p -> p.stock == 0);
        ValInnBlocks.Piece block = pick(near, ValInnBlocks.Kind.BILLOT, p -> p.stock > 0);
        ValInnBlocks.Piece emptyPot = pick(near, ValInnBlocks.Kind.FOURNEAU, p -> p.stock < 4);
        ValInnBlocks.Piece freeBlock = pick(near, ValInnBlocks.Kind.BILLOT, p -> p.stock < 4);
        ValInnBlocks.Piece tap = pick(near, ValInnBlocks.Kind.TIREUSE, p -> p.stock < 4);
        Gesture g;
        ValInnBlocks.Piece piece;
        if (pot != null && table != null) {
            g = SERVIR;
            piece = table;
        } else if (block != null && emptyPot != null && level.random.nextInt(3) != 0) {
            g = MIJOTER;
            piece = emptyPot;
        } else if (freeBlock != null && level.random.nextInt(2) == 0) {
            g = COUPER;
            piece = freeBlock;
        } else if (tap != null) {
            g = TIRER;
            piece = tap;
        } else if (freeBlock != null) {
            g = COUPER;
            piece = freeBlock;
        } else {
            // nothing to do: a bite or a sip at his counter
            if (level.random.nextInt(3) == 0) {
                Gesture pause = level.random.nextBoolean() ? BOIRE : GRIGNOTER;
                Work w = new Work(pause, null, v.position(), v.getYRot(), now);
                RUN.put(v, w);
                begin(v, w, level, now);
            } else if (level.random.nextBoolean()) {
                // v2.34.0 - or a stroll through his inn, at an easy pace (Alexandre, 19/12: "qu'ils se baladent un peu
                // plus naturellement")
                Vec3 to = net.minecraft.world.entity.ai.util.LandRandomPos.getPosTowards(v, 6, 2, Vec3.atBottomCenterOf(counter));
                if (to != null && to.distanceToSqr(Vec3.atBottomCenterOf(counter)) < 64) {
                    v.getNavigation().moveTo(to.x, to.y, to.z, 0.42);
                }
            }
            return;
        }
        BlockPos pos = piece.getBlockPos();
        Direction face = ValInnBlocks.face(piece.getBlockState());
        Vec3 stand = new Vec3(pos.getX() + 0.5 + face.getStepX() * g.at().reach, pos.getY(), pos.getZ() + 0.5 + face.getStepZ() * g.at().reach);
        BlockPos feet = BlockPos.containing(stand.x, stand.y + 0.01, stand.z);
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
            return;
        }
        Work w = new Work(g, pos.immutable(), stand, face.getOpposite().toYRot(), now);
        TAKEN.put(w.post, now + 260);
        RUN.put(v, w);
        v.getNavigation().moveTo(stand.x, stand.y, stand.z, 0.5);
    }

    private static ValInnBlocks.Piece pick(Map<ValInnBlocks.Kind, List<ValInnBlocks.Piece>> near, ValInnBlocks.Kind k, java.util.function.Predicate<ValInnBlocks.Piece> ok) {
        for (ValInnBlocks.Piece p : near.getOrDefault(k, List.of())) {
            if (ok.test(p)) {
                return p;
            }
        }
        return null;
    }

    private static void begin(Villager v, Work w, ServerLevel level, long now) {
        w.phase = 2;
        w.at = now;
        v.getNavigation().stop();
        face(v, w.yaw);
        BMNetwork.valGesture(v, 10 + ALL.indexOf(w.g), now, w.g.ticks(), w.yaw);
        if (w.post != null && level.getBlockEntity(w.post) instanceof ValInnBlocks.Piece p) {
            p.play(w.g.clip(), w.g == COUPER ? "decoupe" : w.g == SERVIR ? "dresse" : p.rest.equals("decoupe") && w.g.at() == ValInnBlocks.Kind.BILLOT ? "decoupe" : "repos", now);
        }
    }

    /** The gesture's mark: the stock moves, once. */
    private static void mark(Villager v, Work w, ServerLevel level, long now) {
        if (w.post == null || !(level.getBlockEntity(w.post) instanceof ValInnBlocks.Piece p)) {
            return;
        }
        double x = w.post.getX() + 0.5, y = w.post.getY() + 1.05, z = w.post.getZ() + 0.5;
        switch (p.kind()) {
            case BILLOT -> p.add(1);
            case FOURNEAU -> {
                ValInnBlocks.Piece block = nearest(level, w.post, ValInnBlocks.Kind.BILLOT, q -> q.stock > 0);
                if (block != null) {
                    block.take(1);
                    if (block.stock == 0) {
                        block.show("repos", now);
                    }
                    p.add(1);
                    level.sendParticles(ParticleTypes.CLOUD, x, y, z, 4, 0.15, 0.05, 0.15, 0.01);
                }
            }
            case TIREUSE -> p.add(1);
            case TABLE -> {
                ValInnBlocks.Piece pot = nearest(level, w.post, ValInnBlocks.Kind.FOURNEAU, q -> q.stock > 0);
                if (pot != null) {
                    pot.take(1);
                    p.add(1);
                } else {
                    p.show("repos", now); // nothing to serve after all: the table stays bare
                }
            }
            default -> {
            }
        }
    }

    private static ValInnBlocks.Piece nearest(ServerLevel level, BlockPos from, ValInnBlocks.Kind k, java.util.function.Predicate<ValInnBlocks.Piece> ok) {
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-14, -3, -14), from.offset(14, 3, 14))) {
            if (level.getBlockEntity(p) instanceof ValInnBlocks.Piece q && q.kind() == k && ok.test(q)) {
                return q;
            }
        }
        return null;
    }

    private static void stop(Villager v, Work w, ServerLevel level) {
        RUN.remove(v);
        if (w.post != null) {
            TAKEN.remove(w.post);
            if (w.phase == 2 && level.getBlockEntity(w.post) instanceof ValInnBlocks.Piece p && !p.clip.equals(p.rest)) {
                p.show(p.stock > 0 && p.kind() == ValInnBlocks.Kind.TABLE ? "dresse" : p.stock > 0 && p.kind() == ValInnBlocks.Kind.BILLOT ? "decoupe" : "repos", level.getGameTime());
            }
        }
        if (w.phase == 2) {
            BMNetwork.valGesture(v, 0, 0, 0, 0);
        }
    }

    /** A player who comes up to a free innkeeper is greeted (once in a while). */
    private static void greet(Villager v, ServerLevel level, long now) {
        if (v.isSleeping() || v.isTrading() || !v.onGround()) {
            return;
        }
        Player p = level.getNearestPlayer(v, 4.0);
        if (p == null || p.isSpectator() || now < GREETED.getOrDefault(p.getUUID(), 0L) || !v.hasLineOfSight(p)) {
            return;
        }
        GREETED.put(p.getUUID(), now + 2400);
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - v.getX()), p.getZ() - v.getZ()));
        Work w = new Work(SALUER, null, v.position(), yaw, now);
        RUN.put(v, w);
        begin(v, w, level, now);
    }

    private ValInn() {
    }
}
