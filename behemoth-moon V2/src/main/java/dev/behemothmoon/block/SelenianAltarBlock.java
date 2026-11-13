package dev.behemothmoon.block;

import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.world.EmissaryData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The Selenian altar, built from the plans of the Chronicles of Behemoon, in four layers: a 5x5 platform of polished
 * selenite; a selenite pillar on each corner and this altar (forged around the Selenian Heart) in the centre; a second
 * pillar on each pillar; a block of raw selenite on top of each. If something is missing, a right-click says what and
 * where, and red sparks light up every faulty spot. Awakened at night under an open sky, it raises a turquoise beam toward Behemoon.
 * The journey itself opens with the dimension, in a later version.
 */
public class SelenianAltarBlock extends BaseEntityBlock {

    public static final BooleanProperty AWAKE = BooleanProperty.create("awake");
    private static final DustParticleOptions TURQUOISE = new DustParticleOptions(new Vector3f(0.25F, 0.92F, 0.85F), 1.2F);
    private static final int TURQUOISE_RGB = 0x5FE8D6;
    private static final DustParticleOptions FAULT = new DustParticleOptions(new Vector3f(1.0F, 0.3F, 0.25F), 1.4F);

    public SelenianAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AWAKE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKE);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SelenianAltarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlocks.SELENIAN_ALTAR_ENTITY.get(), SelenianAltarBlockEntity::serverTick);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(AWAKE)) {
            say(player, "behemothmoon.altar.awake");
            return InteractionResult.CONSUME;
        }
        List<Fault> faults = faults(level, pos);
        if (!faults.isEmpty()) {
            showFaults(level, player, faults);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 0.5F);
            return InteractionResult.CONSUME;
        }
        long time = Math.floorMod(level.getDayTime(), 24000L);
        if (time < 12500L || time > 23500L) {
            say(player, "behemothmoon.altar.wait_night");
            return InteractionResult.CONSUME;
        }
        if (!level.canSeeSky(pos.above())) {
            say(player, "behemothmoon.altar.no_sky");
            return InteractionResult.CONSUME;
        }
        level.setBlock(pos, state.setValue(AWAKE, true), 3);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 120, 0.4, 6.0, 0.4, 0.05);
            for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
                server.sendParticles(TURQUOISE, pos.getX() + 0.5 + c[0], pos.getY() + 3.0, pos.getZ() + 0.5 + c[1], 30, 0.2, 0.3, 0.2, 0.0);
            }
            // a shockwave of light rolling out over the ground
            for (int i = 0; i < 72; i++) {
                double a = Math.PI * 2.0 * i / 72.0;
                server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5 + Math.cos(a) * 1.5, pos.getY() + 0.3, pos.getZ() + 0.5 + Math.sin(a) * 1.5,
                        0, Math.cos(a), 0.02, Math.sin(a), 0.6);
            }
            server.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 6.0, pos.getZ() + 0.5, 80, 0.6, 5.0, 0.6, 0.05);
            server.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 1.0F, 1.6F);
            server.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.7F);
            server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.0F, 0.6F);
            server.playSound(null, pos, dev.behemothmoon.registry.ModSounds.PRESENCE_DAWN_GAZE.get(), SoundSource.BLOCKS, 2.0F, 1.0F);
            if (player instanceof ServerPlayer serverPlayer) {
                EmissaryData data = EmissaryData.get(serverPlayer.server.overworld());
                data.awakened.add(player.getUUID());
                data.setDirty();
                ModTriggers.award(serverPlayer, "selenian_altar");
            }
        }
        say(player, "behemothmoon.altar.awakened");
        return InteractionResult.CONSUME;
    }

    private static void say(Player player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(s -> s.withColor(TURQUOISE_RGB).withItalic(true)), false);
    }

    /** A block of the altar that is missing or wrong: where, and what should be there. */
    public record Fault(BlockPos pos, Block expected) {
    }

    /**
     * What is missing from the altar around this core (empty when it is complete). Two ways of building it are
     * accepted: the altar and the pillars standing on a full 5x5 platform (as in the Chronicles), or set into the
     * platform itself (the altar in the middle of the platform layer, the pillars rising from its corners). The way
     * that is closest to complete is the one reported.
     */
    public static List<Fault> faults(Level level, BlockPos core) {
        List<Fault> on = faults(level, core, -1);
        if (on.isEmpty()) {
            return on;
        }
        List<Fault> in = faults(level, core, 0);
        return in.size() < on.size() ? in : on;
    }

    /** Null when the altar is complete (kept for the block entity). */
    @Nullable
    public static String missingPart(Level level, BlockPos core) {
        return faults(level, core).isEmpty() ? null : "incomplete";
    }

    /** The altar checked with its platform at this height (-1: under the altar, 0: around it). */
    private static List<Fault> faults(Level level, BlockPos core, int platform) {
        Block polished = ModBlocks.POLISHED_SELENITE.get();
        Block pillar = ModBlocks.SELENITE_PILLAR.get();
        Block crystal = ModBlocks.SELENITE.get();
        List<Fault> out = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (platform == 0 && dx == 0 && dz == 0) {
                    continue; // the altar itself
                }
                BlockPos pos = core.offset(dx, platform, dz);
                BlockState state = level.getBlockState(pos);
                if (!state.is(polished) && !(corner && state.is(pillar))) {
                    out.add(new Fault(pos, polished));
                }
            }
        }
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            // the pillar rises from the platform (set into its corner) or stands on it, two or three blocks high
            int y = level.getBlockState(core.offset(c[0], platform, c[1])).is(pillar) ? platform : platform + 1;
            int height = 0;
            while (height < 3 && level.getBlockState(core.offset(c[0], y + height, c[1])).is(pillar)) {
                height++;
            }
            for (int i = height; i < 2; i++) {
                out.add(new Fault(core.offset(c[0], y + i, c[1]), pillar));
            }
            BlockPos crown = core.offset(c[0], y + Math.max(2, height), c[1]);
            if (!level.getBlockState(crown).is(crystal)) {
                out.add(new Fault(crown, crystal));
            }
        }
        return out;
    }

    /** Tells the player what is missing, and lights up every faulty spot with red sparks. */
    private static void showFaults(Level level, Player player, List<Fault> faults) {
        Fault first = faults.get(0);
        player.displayClientMessage(Component.translatable("behemothmoon.altar.missing", faults.size(),
                        Component.translatable(first.expected().getDescriptionId()),
                        first.pos().getX() + " " + first.pos().getY() + " " + first.pos().getZ())
                .withStyle(s -> s.withColor(0xFF8A6A).withItalic(true)), false);
        if (level instanceof ServerLevel server) {
            for (Fault fault : faults) {
                BlockPos p = fault.pos();
                server.sendParticles(FAULT, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.0);
            }
            BlockPos p = first.pos();
            server.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 12, 0.2, 0.6, 0.2, 0.02);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(AWAKE)) {
            if (random.nextInt(3) == 0) {
                level.addParticle(TURQUOISE, pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.01, 0);
            }
            return;
        }
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 1.2 + random.nextDouble() * 3.0,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4, 0, 0.12, 0);
        }
        // a double helix of light winding up around the beam
        double turn = (level.getGameTime() % 360L) * 0.35;
        for (int strand = 0; strand < 2; strand++) {
            double a = turn + strand * Math.PI;
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + Math.cos(a) * 1.1, pos.getY() + 1.1, pos.getZ() + 0.5 + Math.sin(a) * 1.1,
                    -Math.sin(a) * 0.06, 0.22, Math.cos(a) * 0.06);
        }
        // motes drawn in from the whole platform toward the beam
        if (random.nextInt(2) == 0) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double r = 2.0 + random.nextDouble() * 1.5;
            level.addParticle(TURQUOISE, pos.getX() + 0.5 + Math.cos(a) * r, pos.getY() + 0.2, pos.getZ() + 0.5 + Math.sin(a) * r,
                    -Math.cos(a) * 0.12, 0.04, -Math.sin(a) * 0.12);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.5, pos.getY() + 4.0 + random.nextDouble() * 10.0,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.5, 0, 0.05, 0);
        }
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            if (random.nextInt(3) == 0) {
                level.addParticle(TURQUOISE, pos.getX() + 0.5 + c[0], pos.getY() + 3.2, pos.getZ() + 0.5 + c[1],
                        -c[0] * 0.08, 0.02, -c[1] * 0.08);
            }
        }
    }
}
