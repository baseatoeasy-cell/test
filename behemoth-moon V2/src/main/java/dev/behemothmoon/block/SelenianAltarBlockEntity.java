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
 * The Selenian altar's block entity: draws its beam (SelenianAltarRenderer), puts the altar back to sleep if its
 * structure is broken, and greets whoever steps into the beam (the journey opens with the dimension, later).
 */
public class SelenianAltarBlockEntity extends BlockEntity {

    public static final float[] BEAM_COLOR = {0.30F, 0.95F, 0.86F};

    public SelenianAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SELENIAN_ALTAR_ENTITY.get(), pos, state);
    }

    /** The beam goes up to the sky: never cull it (otherwise it vanishes as soon as the altar leaves the screen). */
    @Override
    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public boolean isAwake() {
        return getBlockState().hasProperty(SelenianAltarBlock.AWAKE) && getBlockState().getValue(SelenianAltarBlock.AWAKE);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SelenianAltarBlockEntity altar) {
        if (!state.getValue(SelenianAltarBlock.AWAKE) || level.getGameTime() % 20 != 0) {
            return;
        }
        if (level.getGameTime() % 80 == 0) {
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 1.6F, 0.6F);
        }
        if (SelenianAltarBlock.missingPart(level, pos) != null) {
            level.setBlock(pos, state.setValue(SelenianAltarBlock.AWAKE, false), 3); // broken: the beam goes out
            return;
        }
        AABB beam = new AABB(pos.above()).expandTowards(0, 6, 0).inflate(0.2, 0, 0.2);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, beam)) {
            if (level.getGameTime() % 100 == 0) {
                player.displayClientMessage(Component.translatable("behemothmoon.altar.not_yet")
                        .withStyle(s -> s.withColor(0x5FE8D6).withItalic(true)), true);
            }
        }
    }
}
