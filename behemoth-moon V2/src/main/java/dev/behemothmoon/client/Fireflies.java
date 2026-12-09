package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModParticles;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The fireflies of the Selenian vale (v2.11.0), redone in v2.21.0 (Alexandre: they popped and blinked, and were gone
 * as soon as you went up a little): a swarm kept around the player instead of random sparks.
 * <ul>
 * <li>A steady number of fireflies (by night, eased through dusk and dawn) lives around you, within 26 blocks, in
 * the layer from the ground (the grass under the trees, or the water) to 5 blocks above it - under the great jades
 * too, never in caves nor in the canopies.</li>
 * <li>The ground is found per column under the trees' crowns and remembered a few seconds (no heavy scan).</li>
 * <li>They come in where you are not looking at them first: at the edge of the swarm, ahead of you when you move,
 * fading in slowly; the ones left behind fade out slowly. No pop, no blink: a slow glow.</li>
 * <li>Up to 30 blocks above the ground all of them (spread wider as you rise, up to 50 blocks around, and drawn a
 * little bigger from afar), then fewer, none above the great jades' crowns (60 blocks) - v2.21.1.</li>
 * <li>The particle setting is honoured (All 48, Decreased 24, Minimal 8).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class Fireflies {

    /** For the test captures. */
    static int tried, spawned, noSky, notVale, blocked;

    private static double radius = 26.0;
    private static final List<FireflyParticle> SWARM = new ArrayList<>();
    private static final Map<Long, long[]> GROUND = new HashMap<>();
    private static ClientLevel swarmLevel;

    private Fireflies() {
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Providers {
        private Providers() {
        }

        @SubscribeEvent
        public static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ModParticles.FIREFLY.get(), sprites -> new FireflyParticle.Provider(sprites, false));
            event.registerSpriteSet(ModParticles.JAR_FIREFLY.get(), sprites -> new FireflyParticle.Provider(sprites, true));
        }
    }

    /** Fireflies alive in the swarm (for the test captures). */
    static int alive() {
        return SWARM.size();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != swarmLevel) {
            SWARM.clear();
            GROUND.clear();
            swarmLevel = level;
        }
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        SWARM.removeIf(p -> !p.isAlive());
        Vec3 eye = mc.player.position();
        long now = level.getGameTime();
        if (now % 100 == 0) {
            GROUND.entrySet().removeIf(e -> now - e.getValue()[1] > 200);
        }

        // how many should be here
        int target = 0;
        boolean vale = Behemoon.is(level) && !level.isRaining() && level.getBiome(mc.player.blockPosition()).is(Behemoon.SELENIAN_VALE);
        if (vale) {
            float night = BehemoonSky.nightFactor(level, 1.0F);
            ParticleStatus status = mc.options.particles().get();
            int full = status == ParticleStatus.ALL ? 48 : status == ParticleStatus.DECREASED ? 24 : 8;
            // v2.21.1 (Alexandre: up a hillside, none left): the height above the nearest ground (the player's column
            // and four around it - a slope, a cliff), all of them until 30 blocks, none above the great jades (60)
            int below = Integer.MIN_VALUE;
            for (int[] o : new int[][]{{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}}) {
                below = Math.max(below, groundAt(level, Mth.floor(eye.x) + o[0], Mth.floor(eye.z) + o[1], Mth.floor(eye.y), now));
            }
            double altitude = below == Integer.MIN_VALUE ? 99.0 : eye.y - below;
            float high = (float) Mth.clamp(1.0 - (altitude - 30.0) / 30.0, 0.0, 1.0);
            float dusk = Mth.clamp((night - 0.15F) / 0.5F, 0.0F, 1.0F);
            // higher up you see more ground: the swarm spreads wider (26 to 50 blocks), a few more of them
            radius = 26.0 + Mth.clamp(altitude - 6.0, 0.0, 30.0) * 0.8;
            target = Math.round(full * dusk * high * (float) (radius / 26.0));
        }

        // the ones too far behind (or all of them, out of the Vale or at day) fade out
        int kept = 0;
        for (Iterator<FireflyParticle> it = SWARM.iterator(); it.hasNext(); ) {
            FireflyParticle p = it.next();
            double dx = p.x() - eye.x, dz = p.z() - eye.z;
            boolean far = dx * dx + dz * dz > (radius + 6.0) * (radius + 6.0) || Math.abs(p.y() - eye.y) > 72.0;
            if (far || kept >= target) {
                p.fadeOut();
                it.remove();
            } else {
                kept++;
            }
        }

        // the missing ones come in, a few per tick, from the edge of the swarm (ahead of you when you move)
        RandomSource random = level.getRandom();
        Vec3 motion = mc.player.getDeltaMovement().multiply(1, 0, 1);
        boolean moving = motion.lengthSqr() > 0.01;
        int missing = target - SWARM.size();
        for (int i = 0; i < Math.min(missing, 3); i++) {
            double a;
            if (moving && random.nextInt(3) != 0) {
                a = Math.atan2(motion.z, motion.x) + (random.nextDouble() - 0.5) * 2.0;
            } else {
                a = random.nextDouble() * Math.PI * 2.0;
            }
            // a first fill (just arrived, just landed) spreads them over the whole disc, then at the edge
            double r = SWARM.size() < target / 3 ? 4.0 + random.nextDouble() * (radius - 4.0) : radius * (0.6 + random.nextDouble() * 0.4);
            int x = Mth.floor(eye.x + Math.cos(a) * r);
            int z = Mth.floor(eye.z + Math.sin(a) * r);
            tried++;
            int ground = groundAt(level, x, z, Mth.floor(eye.y), now);
            if (ground == Integer.MIN_VALUE) {
                blocked++;
                continue;
            }
            BlockPos pos = new BlockPos(x, ground + random.nextInt(4), z);
            if (!level.getBiome(pos).is(Behemoon.SELENIAN_VALE)) {
                notVale++;
                continue;
            }
            if (level.getBrightness(LightLayer.SKY, pos) < 6) {
                noSky++;
                continue;
            }
            BlockState st = level.getBlockState(pos);
            if (!st.getCollisionShape(level, pos).isEmpty()) {
                blocked++;
                continue;
            }
            Particle made = mc.particleEngine.createParticle(ModParticles.FIREFLY.get(), x + random.nextDouble(), pos.getY() + 0.3 + random.nextDouble(),
                    z + random.nextDouble(), (random.nextDouble() - 0.5) * 0.02, 0.003, (random.nextDouble() - 0.5) * 0.02);
            if (made instanceof FireflyParticle f) {
                f.swarm(ground);
                SWARM.add(f);
                spawned++;
            }
        }
    }

    /**
     * The ground of a column: the first block that stops you (not leaves, not logs) or water, looked for under the
     * trees' crowns, from the top of the column down - remembered 10 s. Integer.MIN_VALUE if none (void,
     * unloaded).
     */
    static int groundAt(ClientLevel level, int x, int z, int near, long now) {
        long key = BlockPos.asLong(x, 0, z);
        long[] c = GROUND.get(key);
        if (c != null && now - c[1] < 200) {
            return (int) c[0];
        }
        if (!level.hasChunkAt(new BlockPos(x, near, z))) {
            return Integer.MIN_VALUE;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int found = Integer.MIN_VALUE;
        // under a great jade the crown is up to 60 blocks above the grass
        for (int y = top; y >= top - 72 && y > level.getMinBuildHeight(); y--) {
            cursor.set(x, y, z);
            BlockState state = level.getBlockState(cursor);
            if (!level.getFluidState(cursor).isEmpty()) {
                found = y + 1;
                break;
            }
            // the trees (crowns, branches, trunks) are not the ground: the grass is under them
            if (state.blocksMotion() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
                found = y + 1;
                break;
            }
        }
        GROUND.put(key, new long[]{found, now});
        return found;
    }
}
