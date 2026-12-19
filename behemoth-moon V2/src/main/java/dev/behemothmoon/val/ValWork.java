package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * v2.32.0 - a Sélénien works at his post as a villager does (the game's own "work at the job site", every 15 s or so
 * during the working hours), and it shows: he steps to his place at the post (ChatGPT's contact offsets), faces it,
 * plays his trade's 2 s gesture, and on the beat comes the sound and the post's own effect: grain spilling from the
 * grain bin, the horn over the trough, the shuttle's fluff, pollen, the paddle's splash, bubbles in the trap, the
 * chimes' notes, the anvil's strike and sparks, the watcher's reading of the paths, the fronds dipped and glowing, the
 * wax seal, the telescope's glint.
 */
public final class ValWork {

    private static final class Gesture {
        final ValBrain.Job job;
        final BlockPos post;
        final Vec3 stand;
        final float yaw;
        final long began;
        int phase; // 0 walking to the place, 1 settling, 2 at work
        long work;
        int settle;

        Gesture(ValBrain.Job job, BlockPos post, Vec3 stand, float yaw, long began) {
            this.job = job;
            this.post = post;
            this.stand = stand;
            this.yaw = yaw;
            this.began = began;
        }
    }

    private static final Map<Villager, Gesture> RUN = new WeakHashMap<>();
    private static final Map<Villager, Long> SEEN = new WeakHashMap<>();

    static void tick(Villager v, ValBrain.Job job) {
        ServerLevel level = (ServerLevel) v.level();
        long now = level.getGameTime();
        Brain<Villager> b = v.getBrain();
        // v2.33.0 - the innkeeper and the musicians have their own rounds
        if (job == ValBrain.Job.AUBERGISTE || job == ValBrain.Job.MUSICIEN) {
            boolean round = false;
            Optional<Long> last = b.getMemory(MemoryModuleType.LAST_WORKED_AT_POI);
            if (last.isPresent()) {
                Long seen = SEEN.put(v, last.get());
                round = !last.get().equals(seen) && now - last.get() <= 2;
            }
            if (job == ValBrain.Job.AUBERGISTE) {
                ValInn.tick(v, level, now, round);
            } else {
                ValMusic.tick(v, level, now, round);
            }
            return;
        }
        Gesture g = RUN.get(v);
        if (g == null) {
            Optional<Long> last = b.getMemory(MemoryModuleType.LAST_WORKED_AT_POI);
            if (last.isPresent()) {
                Long seen = SEEN.put(v, last.get());
                if (!last.get().equals(seen) && now - last.get() <= 2) {
                    start(v, job, level, now);
                }
            }
            return;
        }
        Optional<GlobalPos> site = b.getMemory(MemoryModuleType.JOB_SITE);
        if (g.job != job || v.isSleeping() || v.isTrading() || v.hurtTime > 0 || b.isActive(Activity.PANIC) || !v.isAlive()
                || site.isEmpty() || !site.get().pos().equals(g.post) || now - g.began > 160) {
            stop(v, g);
            return;
        }
        hold(v, g);
        Vec3 at = v.position();
        Vec3 to = g.stand == null ? at : g.stand;
        double dx = to.x - at.x, dz = to.z - at.z, d = Math.sqrt(dx * dx + dz * dz);
        if (g.phase == 0) {
            if (d < 0.08) {
                begin(v, g, now);
            } else if (d <= 0.75 || v.getNavigation().isDone() && d <= 1.25) {
                v.getNavigation().stop();
                g.phase = 1;
            } else if (now - g.began > 70) {
                begin(v, g, now); // could not reach the place: works from where he stands
            } else if (v.getNavigation().isDone()) {
                v.getNavigation().moveTo(to.x, to.y, to.z, 0.5);
            }
        } else if (g.phase == 1) {
            v.getNavigation().stop();
            v.setPos(at.x + dx * 0.4, at.y, at.z + dz * 0.4);
            if (d < 0.03 || ++g.settle >= 8) {
                begin(v, g, now);
            }
        } else {
            v.getNavigation().stop();
            v.setDeltaMovement(0, v.getDeltaMovement().y, 0);
            long t = now - g.work;
            if (t == g.job.beat) {
                beat(level, v, g);
            }
            if (t >= ValBrain.WORK_TICKS) {
                RUN.remove(v);
            }
        }
    }

    private static void start(Villager v, ValBrain.Job job, ServerLevel level, long now) {
        GlobalPos site = v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if (site == null || site.dimension() != level.dimension() || !site.pos().closerToCenterThan(v.position(), 3.0)) {
            return;
        }
        BlockPos pos = site.pos();
        BlockState state = level.getBlockState(pos);
        ValStations.Desk desk = ValStations.get(job);
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (key == null || !BehemothMoon.MOD_ID.equals(key.getNamespace()) || !desk.block().equals(key.getPath())) {
            return;
        }
        Direction face = ValStations.face(state);
        Vec3 stand = desk.stand(pos, face);
        BlockPos feet = BlockPos.containing(stand.x, stand.y + 0.01, stand.z);
        boolean room = level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
        Gesture g = new Gesture(job, pos, room ? stand : null, face.getOpposite().toYRot(), now);
        RUN.put(v, g);
        if (room) {
            v.getNavigation().moveTo(stand.x, stand.y, stand.z, 0.5);
        }
    }

    /** The post is his: nothing else steers him while he goes to it and works. */
    private static void hold(Villager v, Gesture g) {
        Brain<Villager> b = v.getBrain();
        b.eraseMemory(MemoryModuleType.WALK_TARGET);
        b.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(g.post));
        if (g.phase == 2 || g.phase == 1) {
            v.setYRot(g.yaw);
            v.setYBodyRot(g.yaw);
            v.setYHeadRot(g.yaw);
        }
    }

    private static void begin(Villager v, Gesture g, long now) {
        g.phase = 2;
        g.work = now;
        v.getNavigation().stop();
        v.setYRot(g.yaw);
        v.setYBodyRot(g.yaw);
        v.setYHeadRot(g.yaw);
        BMNetwork.valGesture(v, 1, now, ValBrain.WORK_TICKS, g.yaw);
    }

    private static void stop(Villager v, Gesture g) {
        RUN.remove(v);
        if (g.phase == 2) {
            BMNetwork.valGesture(v, 0, 0, 0, 0);
        }
    }

    /** The gesture lands: its sound, once, and the post's effect. */
    private static void beat(ServerLevel level, Villager v, Gesture g) {
        BlockPos pos = g.post;
        ValStations.Desk desk = ValStations.get(g.job);
        double x = pos.getX() + 0.5, top = pos.getY() + desk.box().y1() / 16.0, z = pos.getZ() + 0.5;
        var r = level.getRandom();
        boolean hand = switch (g.job) {
            case PATRE, PASSEUR, VEILLEUR, ASTRONOME -> true;
            default -> false;
        };
        double sx = hand ? v.getX() : x, sy = hand ? v.getY() + 1.08 : top, sz = hand ? v.getZ() : z;
        if (!v.isSilent()) {
            level.playSound(null, sx, sy, sz, ValSounds.of(g.job), SoundSource.NEUTRAL,
                    g.job == ValBrain.Job.FORGERON ? 0.82F : g.job == ValBrain.Job.PATRE ? 0.64F : 0.49F, 0.97F + r.nextFloat() * 0.06F);
        }
        switch (g.job) {
            case CULTIVATEUR -> level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item("graines_orge_ilun")), x, top + 0.05, z, 10, 0.18, 0.04, 0.18, 0.05);
            case PATRE -> level.sendParticles(ParticleTypes.SPLASH, x, top, z, 12, 0.32, 0.02, 0.18, 0.1);
            case TISSERAND -> level.sendParticles(ParticleTypes.WHITE_ASH, x, top - 0.15, z, 10, 0.3, 0.12, 0.08, 0.01);
            case FLEURISTE -> {
                level.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, x, top + 0.35, z, 6, 0.25, 0.1, 0.25, 0);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, top + 0.2, z, 4, 0.25, 0.1, 0.25, 0);
            }
            case PASSEUR -> {
                double a = Math.toRadians(g.yaw);
                level.sendParticles(ParticleTypes.SPLASH, v.getX() - Math.sin(a) * 0.7, v.getY() + 0.1, v.getZ() + Math.cos(a) * 0.7, 10, 0.15, 0.05, 0.15, 0.1);
            }
            case PECHEUR -> {
                level.sendParticles(ParticleTypes.SPLASH, x, pos.getY() + 0.66, z, 10, 0.25, 0.02, 0.25, 0.1);
                level.sendParticles(ParticleTypes.BUBBLE, x, pos.getY() + 0.5, z, 5, 0.25, 0.05, 0.25, 0.02);
            }
            case ACCORDEUR -> {
                for (int i = 0; i < 3; i++) {
                    level.sendParticles(ParticleTypes.NOTE, x + (i - 1) * 0.3, top + 0.15, z, 0, (4 + i * 5) / 24.0, 0, 0, 1);
                }
            }
            case FORGERON -> RegionAnvil.strike(level, pos);
            case VEILLEUR -> {
                if (level.getBlockEntity(pos) instanceof ValPostBlocks.Borne borne) {
                    borne.read(level);
                }
            }
            case SOIGNEUR -> {
                level.sendParticles(ParticleTypes.SPLASH, x, top, z, 6, 0.2, 0.02, 0.2, 0.08);
                level.sendParticles(ParticleTypes.GLOW, x, top + 0.1, z, 6, 0.2, 0.15, 0.2, 0.02);
            }
            case INTENDANT -> level.sendParticles(ParticleTypes.WAX_ON, x, top + 0.05, z, 6, 0.2, 0.03, 0.2, 0.02);
            case ASTRONOME -> level.sendParticles(ParticleTypes.END_ROD, x, top + 0.1, z, 5, 0.12, 0.2, 0.12, 0.01);
        }
    }

    private static ItemStack item(String id) {
        var i = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
        return i == null ? ItemStack.EMPTY : new ItemStack(i);
    }

    private ValWork() {
    }
}
