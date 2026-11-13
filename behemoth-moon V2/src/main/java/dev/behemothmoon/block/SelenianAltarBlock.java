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

/**
 * The Selenian altar, built from the plans of the Chronicles of Behemoon: a 5x5 platform of polished selenite, a
 * selenite pillar two blocks high on each corner crowned with a raw selenite crystal, and this altar (forged around the
 * Selenian Heart) in the centre. Awakened at night under an open sky, it raises a turquoise beam toward Behemoon.
 * The journey itself opens with the dimension, in a later version.
 */
public class SelenianAltarBlock extends BaseEntityBlock {

    public static final BooleanProperty AWAKE = BooleanProperty.create("awake");
    private static final DustParticleOptions TURQUOISE = new DustParticleOptions(new Vector3f(0.25F, 0.92F, 0.85F), 1.2F);
    private static final int TURQUOISE_RGB = 0x5FE8D6;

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
        String missing = missingPart(level, pos);
        if (missing != null) {
            say(player, "behemothmoon.altar.missing." + missing);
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

    /**
     * What is missing from the altar around this core, or null when it is complete. Two ways of building it are
     * accepted: the altar and the pillars standing on a full 5x5 platform, or set into the platform itself (the altar
     * in the middle of the platform layer, the pillars rising from its corners).
     */
    @Nullable
    public static String missingPart(Level level, BlockPos core) {
        String best = null;
        for (int platform : new int[]{-1, 0}) {
            String missing = missingPart(level, core, platform);
            if (missing == null) {
                return null;
            }
            // report the problem of the way of building that got the furthest
            if (best == null || rank(missing) > rank(best)) {
                best = missing;
            }
        }
        return best;
    }

    private static int rank(String missing) {
        return switch (missing) {
            case "platform" -> 0;
            case "pillars" -> 1;
            default -> 2;
        };
    }

    /** The altar checked with its platform at this height (-1: under the altar, 0: around it). */
    @Nullable
    private static String missingPart(Level level, BlockPos core, int platform) {
        Block polished = ModBlocks.POLISHED_SELENITE.get();
        Block pillar = ModBlocks.SELENITE_PILLAR.get();
        Block crystal = ModBlocks.SELENITE.get();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (platform == 0 && dx == 0 && dz == 0) {
                    continue; // the altar itself
                }
                BlockState state = level.getBlockState(core.offset(dx, platform, dz));
                if (!state.is(polished) && !(corner && state.is(pillar))) {
                    return "platform";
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
            if (height < 2) {
                return "pillars";
            }
            if (!level.getBlockState(core.offset(c[0], y + height, c[1])).is(crystal)) {
                return "crystals";
            }
        }
        return null;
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
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            if (random.nextInt(3) == 0) {
                level.addParticle(TURQUOISE, pos.getX() + 0.5 + c[0], pos.getY() + 3.2, pos.getZ() + 0.5 + c[1],
                        -c[0] * 0.08, 0.02, -c[1] * 0.08);
            }
        }
    }
}
