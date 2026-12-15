package dev.behemothmoon.camp;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.CampFarm;
import dev.behemothmoon.registry.ValeFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashSet;
import java.util.Set;

/**
 * v2.29.0 - the Valcornes' trough (Alexandre's board 02, catalogue row abreuvoir): it holds four buckets of water, a
 * quarter of a bucket a drink. Every 2 s it calls one domestic Valcorne within 12 blocks (fed by hand once, or born of
 * breeding; the wild ones ignore it) that has not drunk in the last 5 minutes; once at the trough it drinks: for 5
 * minutes a young grows half as fast again, an adult rests 30 % less after a birth and moults a quarter more often (the
 * same lengths, never stacked). The strands a watered Valcorne moults within 12 blocks go into the trough (they do not
 * also fall to the ground): bare-handed, a right-click takes them. Breeding still asks for the fodder.
 */
public final class Trough {

    public static final IntegerProperty NIVEAU = IntegerProperty.create("niveau", 0, 4);
    public static final int QUARTERS = 16;
    private static final Set<BlockPos> LOADED = new HashSet<>();

    private Trough() {
    }

    /** A watered Valcorne's moult: into a trough within 12 blocks if one has room. */
    public static boolean collect(ServerLevel level, BlockPos at, ItemStack strands) {
        for (BlockPos p : LOADED) {
            if (p.distSqr(at) <= 144 && level.isLoaded(p) && level.getBlockEntity(p) instanceof TroughEntity t && t.strands + strands.getCount() <= 64) {
                t.strands += strands.getCount();
                t.changed();
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.0);
                return true;
            }
        }
        return false;
    }

    public static class TroughBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape X = Block.box(0, 0, 2, 16, 8, 14);
        private static final VoxelShape Z = Block.box(2, 0, 0, 14, 8, 16);

        public TroughBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(NIVEAU, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, NIVEAU);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(FACING).getAxis() == Direction.Axis.Z ? X : Z;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TroughEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type, CampFarm.ABREUVOIR_BE.get(), (l, p, s, be) -> be.serverTick());
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof TroughEntity t)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            if (held.is(Items.WATER_BUCKET)) {
                if (!level.isClientSide) {
                    if (t.quarters + 4 > QUARTERS) {
                        player.displayClientMessage(Component.translatable("behemothmoon.abreuvoir.plein"), true);
                    } else {
                        t.quarters += 4;
                        t.changed();
                        if (!player.getAbilities().instabuild) {
                            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                        }
                        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (held.isEmpty()) {
                if (!level.isClientSide) {
                    if (t.strands > 0) {
                        ItemStack s = new ItemStack(ValeFarm.CRINIERE.get(), t.strands);
                        t.strands = 0;
                        t.changed();
                        if (!player.getInventory().add(s)) {
                            player.drop(s, false);
                        }
                        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.0F);
                    } else {
                        player.displayClientMessage(Component.translatable("behemothmoon.abreuvoir.etat", t.quarters / 4.0F), true);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof TroughEntity t && t.strands > 0) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(ValeFarm.CRINIERE.get(), t.strands));
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static class TroughEntity extends BlockEntity {
        public int quarters;
        public int strands;
        private int tick;

        public TroughEntity(BlockPos pos, BlockState state) {
            super(CampFarm.ABREUVOIR_BE.get(), pos, state);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && !level.isClientSide) {
                LOADED.add(worldPosition.immutable());
            }
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            LOADED.remove(worldPosition);
        }

        void serverTick() {
            if (++tick % 40 != 0 || quarters <= 0) {
                return;
            }
            long now = level.getGameTime();
            BehemoonCreature best = null;
            double bd = 145;
            for (BehemoonCreature m : level.getEntitiesOfClass(BehemoonCreature.class, new AABB(worldPosition).inflate(12),
                    c -> c.isAlive() && c.domestic && c.baseSpecies().id.startsWith("valcorne") && now >= c.drinkUntil && c.getTarget() == null && !c.fleeing)) {
                double d = m.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5);
                if (d < bd) {
                    bd = d;
                    best = m;
                }
            }
            if (best == null) {
                return;
            }
            if (bd > 6.5) {
                best.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, 1.0);
                return;
            }
            best.getNavigation().stop();
            best.getLookControl().setLookAt(worldPosition.getX() + 0.5, worldPosition.getY() + 0.4, worldPosition.getZ() + 0.5);
            best.drinkUntil = now + 6000L;
            quarters--;
            changed();
            level.playSound(null, worldPosition, SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.8F, 0.8F);
            ((ServerLevel) level).sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 12, 0.3, 0.05, 0.3, 0.0);
        }

        void changed() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); // v2.30.0: the water's level drawn
            int lvl = (quarters + 3) / 4;
            BlockState s = getBlockState();
            if (s.getValue(NIVEAU) != lvl) {
                level.setBlock(worldPosition, s.setValue(NIVEAU, lvl), 3);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putInt("Quarters", quarters);
            tag.putInt("Strands", strands);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            quarters = tag.getInt("Quarters");
            strands = tag.getInt("Strands");
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag t = new CompoundTag();
            saveAdditional(t);
            return t;
        }

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
