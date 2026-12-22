package dev.behemothmoon.val;

import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * v2.35.0 - the Great Guardian of the Val (ChatGPT's lot V2): his days and his words, not yet his quest (Alexandre: it
 * waits for the Temple). Morning by the jade planter, day on the forecourt, evening round with his lantern, night on the
 * bench - each where the furniture stands around his place, or simply about it. Spoken to, he stops and speaks.
 */
public final class GrandGardien extends BehemoonElder {

    private boolean seated;
    private long gestureAt, walkAt;
    private Vec3 to;
    private String speech;
    private final java.util.Map<String, BlockPos> places = new java.util.HashMap<>();
    private long lookAt;

    public GrandGardien(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
    }

    private BlockPos place(String key, net.minecraftforge.registries.RegistryObject<net.minecraft.world.level.block.Block> what) {
        BlockPos p = places.get(key);
        return p != null && level().isLoaded(p) && level().getBlockState(p).is(what.get()) ? p : null;
    }

    private void look(long now) {
        if (now < lookAt) {
            return;
        }
        lookAt = now + 200;
        BlockPos around = home != null ? home : blockPosition();
        places.put("banc", Meubles.find(level(), around, Meubles.BANC, 16));
        places.put("jardiniere", Meubles.find(level(), around, Meubles.JARDINIERE, 16));
    }

    /** Plays a gesture he was asked for in the conversation, then goes back to the word. */
    void speak(String clip) {
        speech = clip;
        if (!seated) {
            play(clip, species().clips.containsKey(clip) && (clip.equals("dialogue") || clip.equals("ecoute")));
        }
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel world) || !isAlive()) {
            return;
        }
        long now = world.getGameTime();
        if (home == null) {
            home = blockPosition();
        }
        look(now);
        guests.keySet().removeIf(id -> !(world.getPlayerByUUID(id) instanceof ServerPlayer p) || !near(p));
        if (clip().equals("asseoir") || clip().equals("lever")) {
            if (!done()) {
                return;
            }
            seated = clip().equals("asseoir");
        }
        if (!guests.isEmpty()) {
            getNavigation().stop();
            if (seated) {
                play("lever", false);
                return;
            }
            var p = world.getPlayerByUUID(guests.keySet().iterator().next());
            if (p != null && !clip().equals("projection")) {
                hold(Mth.approachDegrees(getYRot(), yawTo(p.position()), 8));
            }
            if (speech == null) {
                speak("dialogue");
            } else if (!clip().equals(speech) && clipLoops() || !clipLoops() && done()) {
                loop(speech.equals("ecoute") ? "ecoute" : "dialogue");
            }
            return;
        }
        speech = null;
        int h = (int) Math.floorMod(world.getDayTime(), 24000L);
        boolean evening = h >= 11800 && h < 15300;
        BlockPos bench = place("banc", Meubles.BANC);
        if (h >= 15300 && bench != null) {
            Direction f = level().getBlockState(bench).getValue(Meubles.Bloc.FACING);
            Vec3 stand = Vec3.atBottomCenterOf(bench).add(f.getStepX() * 0.397, 0, f.getStepZ() * 0.397);
            if (seated) {
                setPos(stand);
                hold(f.toYRot());
                loop("meditation");
            } else if (distanceToSqr(stand) < 2.6) {
                getNavigation().stop();
                noPhysics = true;
                setNoGravity(true);
                setPos(stand);
                hold(f.toYRot());
                play("asseoir", false);
            } else {
                go(stand, 1.2);
                walk(true);
            }
            return;
        }
        if (seated) {
            play("lever", false);
            return;
        }
        if (noPhysics) {
            noPhysics = false;
            setNoGravity(false);
        }
        if (!clipLoops() && !done()) {
            getNavigation().stop();
            return; // a gesture under way
        }
        BlockPos garden = place("jardiniere", Meubles.JARDINIERE);
        if (gestureAt == 0) {
            gestureAt = now;
        }
        if (h < 3200 && garden != null && now >= gestureAt) {
            Direction f = level().getBlockState(garden).getValue(Meubles.Bloc.FACING);
            // (his gesture is made for a planter 0.96 block ahead of him and 0.56 to his right)
            Direction ahead = f.getOpposite(), right = ahead.getClockWise();
            Vec3 spot = Vec3.atBottomCenterOf(garden).subtract(ahead.getStepX() * 0.96 + right.getStepX() * 0.5625, 0, ahead.getStepZ() * 0.96 + right.getStepZ() * 0.5625);
            Vec3 left = new Vec3(spot.x - getX(), 0, spot.z - getZ());
            if (left.length() > 2.0 && now < gestureAt + 900) {
                if (tickCount % 10 == 0) { // (to the very block: the game's own way stops one block short)
                    getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(spot), 0), walkModifier());
                }
                walk(false);
            } else if (left.length() > 0.06 && now < gestureAt + 900) {
                // the last steps, to the very place his gesture is made for
                getNavigation().stop();
                hold(ahead.toYRot());
                move(net.minecraft.world.entity.MoverType.SELF, left.normalize().scale(Math.min(0.045, left.length())));
                loop("marche");
            } else {
                hold(ahead.toYRot());
                if (now < gestureAt + 900) {
                    play("floraison", false);
                }
                gestureAt = now + 1200;
            }
            return;
        }
        if (now >= walkAt) {
            walkAt = now + (evening ? 160 : 300) + random.nextInt(200);
            to = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(this, evening ? 10 : 6, 2);
            if (to != null && to.distanceToSqr(Vec3.atCenterOf(home)) < (evening ? 196 : 64)) {
                getNavigation().moveTo(to.x, to.y, to.z, walkModifier());
            } else {
                getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, walkModifier());
            }
        }
        walk(evening);
    }

    private void walk(boolean lantern) {
        loop(groundSpeed() > 0.12F ? lantern ? "ronde" : "marche" : "repos");
    }

    @Override
    protected void welcome(ServerPlayer p) {
        guests.put(p.getUUID(), "");
        Causerie.gardien(this, p, null);
    }

    @Override
    protected void answer(ServerPlayer p, String choice) {
        if (near(p) && guests.containsKey(p.getUUID())) {
            Causerie.gardien(this, p, choice);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("NoGravity", false);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setNoGravity(false);
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.0, 2.0, 3.0);
    }
}
