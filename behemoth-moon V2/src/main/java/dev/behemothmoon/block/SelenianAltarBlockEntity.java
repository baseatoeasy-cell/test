package dev.behemothmoon.block;

import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Selenian altar's block entity: plays the awakening (the light gathers for three seconds, drawing everything
 * toward the altar, then bursts: a flash, a shockwave of light that throws every creature and item around back, and the
 * beam opens - v2.7), draws its beam and its aura (SelenianAltarRenderer), puts the altar back to sleep if its
 * structure is broken, and lets the light carry whoever stands still in the beam (BifrostTravel, v2.8.0).
 */
public class SelenianAltarBlockEntity extends BlockEntity {

    public static final float[] BEAM_COLOR = {0.30F, 0.95F, 0.86F};
    /** Ticks of gathering light before the burst. */
    public static final int CHARGE = 60;
    /** Ticks the shockwave takes to roll out (drawn by the renderer). */
    public static final int WAVE = 18;
    /** How far the burst throws creatures back. */
    private static final double BLAST_RADIUS = 12.0;
    private static final int EVENT_AWAKEN = 1;
    private static final net.minecraft.core.particles.DustParticleOptions TURQUOISE =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.30F, 0.95F, 0.86F), 1.6F);

    /** Game time the awakening started at (both sides), -1 when none is playing. */
    private long awakenStart = -1L;

    public SelenianAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SELENIAN_ALTAR_ENTITY.get(), pos, state);
    }

    /** The beam goes up to the sky: never cull it (otherwise it vanishes as soon as the altar leaves the screen). */
    @Override
    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** Starts the awakening on the server and tells the clients around (block event). */
    public void startAwakening() {
        if (level != null) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_AWAKEN, 0);
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == EVENT_AWAKEN) {
            awakenStart = level != null ? level.getGameTime() : 0L;
            return true;
        }
        return super.triggerEvent(id, param);
    }

    /** Ticks since the awakening started (with the partial tick), or -1 if none is playing. */
    public float awakeningAge(float partialTick) {
        if (awakenStart < 0 || level == null) {
            return -1.0F;
        }
        float age = level.getGameTime() - awakenStart + partialTick;
        return age > CHARGE + 60 ? -1.0F : age;
    }

    public boolean isAwake() {
        return getBlockState().hasProperty(SelenianAltarBlock.AWAKE) && getBlockState().getValue(SelenianAltarBlock.AWAKE);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SelenianAltarBlockEntity altar) {
        if (altar.awakenStart >= 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
            altar.awakeningTick(server, pos, (int) (level.getGameTime() - altar.awakenStart));
        }
        if (level.getGameTime() % 200 == 0 && level.getServer() != null) {
            dev.behemothmoon.cinema.Cinema.prepare(level.getServer()); // v2.38.0: the film's places are found long before the journey
        }
        if (!state.getValue(SelenianAltarBlock.AWAKE)) {
            return;
        }
        // the light carries whoever stands still in it (once the awakening is over)
        if (altar.awakenStart < 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
            dev.behemothmoon.world.BifrostTravel.tickAltar(server, pos);
        }
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        if (level.getGameTime() % 80 == 0) {
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 1.6F, 0.6F);
        }
        if (SelenianAltarBlock.missingPart(level, pos) != null) {
            level.setBlock(pos, state.setValue(SelenianAltarBlock.AWAKE, false), 3); // broken: the beam goes out
            return;
        }
    }

    // ------------------------------------------------------------------ the awakening

    private void awakeningTick(net.minecraft.server.level.ServerLevel level, BlockPos pos, int age) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;
        if (age < CHARGE) {
            float f = age / (float) CHARGE;
            // threads of light from the four crowns, and motes spiralling in from all around
            if (age % 2 == 0) {
                for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
                    double k = (age % 10) / 10.0;
                    level.sendParticles(TURQUOISE, cx + c[0] * (1 - k), pos.getY() + 3.2 - k * 1.8, cz + c[1] * (1 - k), 2, 0.05, 0.05, 0.05, 0.0);
                }
                for (int i = 0; i < 6; i++) {
                    double a = age * 0.25 + i * Math.PI / 3.0;
                    double r = 7.0 * (1.0 - f) + 1.5;
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, cx + Math.cos(a) * r, cy + 0.3 + f * 1.5, cz + Math.sin(a) * r,
                            0, -Math.cos(a), 0.05, -Math.sin(a), 0.25);
                }
            }
            // everything around is slowly drawn toward the altar
            for (net.minecraft.world.entity.Entity e : blastTargets(level, pos)) {
                net.minecraft.world.phys.Vec3 in = new net.minecraft.world.phys.Vec3(cx - e.getX(), 0.0, cz - e.getZ());
                double d = in.length();
                if (d > 1.5) {
                    e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(0.025 * f)));
                    e.hurtMarked = true;
                }
            }
            if (age % 15 == 0) {
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, net.minecraft.sounds.SoundSource.BLOCKS,
                        1.5F, 0.5F + f);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.RESPAWN_ANCHOR_CHARGE, net.minecraft.sounds.SoundSource.BLOCKS,
                        1.2F, 0.6F + f * 0.6F);
            }
            return;
        }
        if (age == CHARGE) {
            burst(level, pos);
        }
        if (age > CHARGE + 60) {
            awakenStart = -1L;
        }
    }

    /** The burst: a flash, the shockwave of light, every creature and item around thrown back. */
    private void burst(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        double cx = pos.getX() + 0.5;
        double cz = pos.getZ() + 0.5;
        for (net.minecraft.world.entity.Entity e : blastTargets(level, pos)) {
            net.minecraft.world.phys.Vec3 out = new net.minecraft.world.phys.Vec3(e.getX() - cx, 0.0, e.getZ() - cz);
            double d = Math.max(0.5, out.length());
            double power = Math.max(0.0, 1.0 - d / BLAST_RADIUS);
            if (power <= 0.0) {
                continue;
            }
            if (e instanceof net.minecraft.world.entity.LivingEntity living) {
                power *= 1.0 - living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) * 0.5;
            }
            net.minecraft.world.phys.Vec3 dir = out.lengthSqr() < 1.0E-4 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : out.normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(dir.x * (0.6 + 2.0 * power), 0.35 + 0.6 * power, dir.z * (0.6 + 2.0 * power)));
            e.hurtMarked = true;
            e.hasImpulse = true;
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLASH, cx, pos.getY() + 1.5, cz, 3, 0.2, 0.5, 0.2, 0);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, cx, pos.getY() + 2.0, cz, 160, 0.5, 8.0, 0.5, 0.08);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW, cx, pos.getY() + 6.0, cz, 120, 1.0, 6.0, 1.0, 0.08);
        for (int ring = 0; ring < 3; ring++) {
            for (int i = 0; i < 96; i++) {
                double a = Math.PI * 2.0 * i / 96.0;
                level.sendParticles(ring == 1 ? TURQUOISE : net.minecraft.core.particles.ParticleTypes.END_ROD,
                        cx + Math.cos(a) * 2.5, pos.getY() + 0.2 + ring * 0.6, cz + Math.sin(a) * 2.5,
                        0, Math.cos(a), 0.0, Math.sin(a), 0.9 - ring * 0.2);
            }
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2.0 * i / 12.0;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, cx + Math.cos(a) * 3.5, pos.getY() + 0.5, cz + Math.sin(a) * 3.5, 1, 0, 0, 0, 0);
        }
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.BLOCKS, 2.0F, 0.5F);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.BLOCKS, 1.5F, 1.4F);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 2.5F, 0.7F);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.BLOCKS, 2.5F, 0.6F);
        level.playSound(null, pos, dev.behemothmoon.registry.ModSounds.PRESENCE_DAWN_GAZE.get(), net.minecraft.sounds.SoundSource.BLOCKS, 2.0F, 1.0F);
    }

    /** Creatures (players included, not spectators) and items around the altar. */
    private static java.util.List<net.minecraft.world.entity.Entity> blastTargets(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(pos).inflate(BLAST_RADIUS, 6.0, BLAST_RADIUS),
                e -> e.isAlive() && !e.isSpectator()
                        && (e instanceof net.minecraft.world.entity.LivingEntity || e instanceof net.minecraft.world.entity.item.ItemEntity)
                        && !(e instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().flying));
    }
}
