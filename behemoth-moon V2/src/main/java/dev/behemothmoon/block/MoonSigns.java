package dev.behemothmoon.block;

import dev.behemothmoon.registry.MoonSets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * The signs and hanging signs of Behemoon's woods (v2.12.0). The game's sign blocks make the game's block entities,
 * which refuse other blocks than the game's: these make ours (MoonSets.SIGN_ENTITY, HANGING_SIGN_ENTITY), drawn by the
 * game's renderers with our wood's atlas (entity/signs/, entity/signs/hanging/, gui/hanging_signs/).
 */
public final class MoonSigns {

    private MoonSigns() {
    }

    public static final class SignEntity extends SignBlockEntity {
        public SignEntity(BlockPos pos, BlockState state) {
            super(MoonSets.SIGN_ENTITY.get(), pos, state);
        }
    }

    /** Must stay a HangingSignBlockEntity: the game opens the hanging sign's editing screen only for those. */
    public static final class HangingSignEntity extends HangingSignBlockEntity {
        public HangingSignEntity(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public BlockEntityType<?> getType() {
            return MoonSets.HANGING_SIGN_ENTITY.get();
        }
    }

    private static <T extends BlockEntity> BlockEntityTicker<T> ticker(BlockEntityType<T> type, BlockEntityType<?> ours) {
        return type == ours ? (level, pos, state, entity) -> SignBlockEntity.tick(level, pos, state, (SignBlockEntity) entity) : null;
    }

    public static final class Standing extends StandingSignBlock {
        public Standing(Properties properties, WoodType type) {
            super(properties, type);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SignEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(type, MoonSets.SIGN_ENTITY.get());
        }
    }

    public static final class Wall extends WallSignBlock {
        public Wall(Properties properties, WoodType type) {
            super(properties, type);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SignEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(type, MoonSets.SIGN_ENTITY.get());
        }
    }

    public static final class Ceiling extends CeilingHangingSignBlock {
        public Ceiling(Properties properties, WoodType type) {
            super(properties, type);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new HangingSignEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(type, MoonSets.HANGING_SIGN_ENTITY.get());
        }
    }

    public static final class WallHanging extends WallHangingSignBlock {
        public WallHanging(Properties properties, WoodType type) {
            super(properties, type);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new HangingSignEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(type, MoonSets.HANGING_SIGN_ENTITY.get());
        }
    }
}
