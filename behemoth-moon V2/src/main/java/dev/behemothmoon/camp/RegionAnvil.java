package dev.behemothmoon.camp;

import dev.behemothmoon.registry.CampFarm;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;

/**
 * v2.29.0 - the four regional anvils (Alexandre's board 01; the Eclipsy anvil became the Heliorite anvil, 14/12). Each
 * is the vanilla anvil (its result, events and every mod's additions kept: enchantments, affixes, sockets, names) with
 * its region's gift, worked on the raw cost before the "Too Expensive" threshold:
 * <ul>
 * <li>Selenite: half the levels (rounded up) and half the repair material (ceil, at least 1); renaming alone is free;
 * three times the life (its wear chance a third of the vanilla 12 %).</li>
 * <li>Lunar silver: a piece's work penalty (RepairCost) back to zero for one lunar silver ingot, a distinct action seen
 * in the result before it is taken; five times the life.</li>
 * <li>Sanguinite: the tempering plates I to III and the rank III specialization; three times the life.</li>
 * <li>Heliorite: all three, the cost a quarter of the raw one (rounded up, never a second discount), no wear, no
 * numeric cap, the work penalty never grows, and the plate IV.</li>
 * </ul>
 * Worn regional anvils keep their wear as an item (chipped, damaged) and still go into the Heliorite anvil's recipe.
 */
public final class RegionAnvil {

    public enum Kind {
        SELENITE(3, true, false, 0), ARGENT(5, false, true, 0), SANGUINITE(3, false, false, 3), HELIORITE(0, true, true, 4);

        /** Life factor (wear chance divided by it); 0: never wears. */
        public final int life;
        public final boolean thrift;
        public final boolean reset;
        public final int temperMax;

        Kind(int life, boolean thrift, boolean reset, int temperMax) {
            this.life = life;
            this.thrift = thrift;
            this.reset = reset;
            this.temperMax = temperMax;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final IntegerProperty USURE = IntegerProperty.create("usure", 0, 2);

    private RegionAnvil() {
    }

    // ---------------------------------------------------------------- the block

    public static class AnvilBlock extends Block implements net.minecraft.world.level.block.EntityBlock, net.minecraft.world.level.block.Fallable {
        /** v2.32.0 - true while it falls (its top is drawn with the body: the falling block has no renderer of its own). */
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty CHUTE = net.minecraft.world.level.block.state.properties.BooleanProperty.create("chute");
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape X = Shapes.or(Block.box(1, 0, 2, 15, 4.5, 14), Block.box(5, 4.5, 5, 11, 11, 11), Block.box(-0.5, 11, 3.5, 16, 15, 12.5));
        private static final VoxelShape Z = Shapes.or(Block.box(2, 0, 1, 14, 4.5, 15), Block.box(5, 4.5, 5, 11, 11, 11), Block.box(3.5, 11, -0.5, 12.5, 15, 16));
        public final Kind kind;

        // v2.32.0 - gravity, as the vanilla anvil: it falls when nothing holds it, hurts what it lands on, rings
        @Override
        @SuppressWarnings("deprecation")
        public void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moving) {
            l.scheduleTick(p, this, 2);
            super.onPlace(s, l, p, old, moving);
        }

        @Override
        @SuppressWarnings("deprecation")
        public BlockState updateShape(BlockState s, Direction d, BlockState n, net.minecraft.world.level.LevelAccessor l, BlockPos p, BlockPos np) {
            l.scheduleTick(p, this, 2);
            return super.updateShape(s, d, n, l, p, np);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState s, net.minecraft.server.level.ServerLevel l, BlockPos p, net.minecraft.util.RandomSource r) {
            if (net.minecraft.world.level.block.FallingBlock.isFree(l.getBlockState(p.below())) && p.getY() >= l.getMinBuildHeight()) {
                var f = net.minecraft.world.entity.item.FallingBlockEntity.fall(l, p, s.setValue(CHUTE, true));
                f.setHurtsEntities(2.0F, 40);
            } else if (s.getValue(CHUTE)) {
                l.setBlock(p, s.setValue(CHUTE, false), 3);
            }
        }

        @Override
        public void onLand(Level l, BlockPos p, BlockState s, BlockState replaced, net.minecraft.world.entity.item.FallingBlockEntity e) {
            if (s.getValue(CHUTE)) {
                l.setBlock(p, s.setValue(CHUTE, false), 3);
            }
            if (!e.isSilent()) {
                l.levelEvent(1031, p, 0);
            }
        }

        @Override
        public void onBrokenAfterFall(Level l, BlockPos p, net.minecraft.world.entity.item.FallingBlockEntity e) {
            if (!e.isSilent()) {
                l.levelEvent(1029, p, 0);
            }
        }

        @Override
        public net.minecraft.world.damagesource.DamageSource getFallDamageSource(net.minecraft.world.entity.Entity e) {
            return e.damageSources().anvil(e);
        }

        public AnvilBlock(Kind kind, Properties p) {
            super(p);
            this.kind = kind;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(USURE, 0).setValue(CHUTE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, USURE, CHUTE);
        }

        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new AnvilEntity(pos, state);
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
            super.triggerEvent(state, level, pos, id, param);
            var be = level.getBlockEntity(pos);
            return be != null && be.triggerEvent(id, param);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            // FACING is where the horn points: to the player's left, as the vanilla anvil
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getCounterClockWise());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(FACING).getAxis() == Direction.Axis.X ? X : Z;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            level.getBlockEntity(pos); // (an anvil placed before v2.30.0 gets its block entity: its moving top)
            NetworkHooks.openScreen((ServerPlayer) player, new SimpleMenuProvider(
                    (id, inv, p) -> new AtelierMenu(id, inv, ContainerLevelAccess.create(level, pos), kind), getName()), buf -> buf.writeByte(kind.ordinal()));
            return InteractionResult.CONSUME;
        }
    }

    public static class AnvilItem extends BlockItem {
        public AnvilItem(Block b, Properties p) {
            super(b, p);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            Kind k = ((AnvilBlock) getBlock()).kind;
            t.add(Component.translatable("behemothmoon.enclume." + k.id()).withStyle(ChatFormatting.GRAY));
            int w = wear(s);
            if (w > 0) {
                t.add(Component.translatable("behemothmoon.enclume.usure." + w).withStyle(ChatFormatting.DARK_RED));
            }
        }
    }

    /** v2.30.0 - the anvil's block entity: only for its moving top (the client's strike time, by a block event). */
    public static class AnvilEntity extends net.minecraft.world.level.block.entity.BlockEntity {
        public long strikeAt = -100;

        public AnvilEntity(BlockPos pos, BlockState state) {
            super(CampFarm.ENCLUME_BE.get(), pos, state);
        }

        @Override
        public boolean triggerEvent(int id, int param) {
            if (id == 1) {
                if (level != null) {
                    strikeAt = level.getGameTime();
                    if (level.isClientSide && getBlockState().getBlock() instanceof AnvilBlock b) {
                        sparks(level, worldPosition, b.kind);
                    }
                }
                return true;
            }
            return super.triggerEvent(id, param);
        }
    }

    /**
     * v2.31.0 - the forge sparks of this anvil, thrown from the work on its top (client side; they wait for the top to
     * land, ForgeSparks.DELAY): selenite shards, lunar silver stars, sanguinite embers, heliorite rays and a flash.
     */
    static void sparks(Level level, BlockPos pos, Kind kind) {
        var r = level.random;
        double x = pos.getX() + 0.5, y = pos.getY() + 0.93, z = pos.getZ() + 0.5;
        net.minecraft.core.particles.SimpleParticleType type = switch (kind) {
            case SELENITE -> dev.behemothmoon.registry.ModParticles.FORGE_SELENITE.get();
            case ARGENT -> dev.behemothmoon.registry.ModParticles.FORGE_ARGENT.get();
            case SANGUINITE -> dev.behemothmoon.registry.ModParticles.FORGE_SANGUINITE.get();
            case HELIORITE -> dev.behemothmoon.registry.ModParticles.FORGE_HELIORITE.get();
        };
        int n = switch (kind) {
            case SELENITE -> 14;
            case ARGENT -> 16;
            case SANGUINITE -> 24;
            case HELIORITE -> 20;
        };
        double out = kind == Kind.SANGUINITE ? 0.2 : kind == Kind.HELIORITE ? 0.16 : kind == Kind.SELENITE ? 0.11 : 0.05;
        double up = kind == Kind.ARGENT ? 0.03 : kind == Kind.SELENITE ? 0.12 : 0.18;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, v = out * (0.4 + 0.6 * r.nextDouble());
            level.addParticle(type, x + (r.nextDouble() - 0.5) * 0.3, y + (kind == Kind.ARGENT ? 0.12 : 0.0), z + (r.nextDouble() - 0.5) * 0.3,
                    Math.cos(a) * v, up * (0.5 + r.nextDouble()), Math.sin(a) * v);
        }
        if (kind == Kind.HELIORITE) {
            level.addParticle(dev.behemothmoon.registry.ModParticles.FORGE_FLASH.get(), x, y + 0.05, z, 0, 0, 0);
        }
    }

    /** The top comes down on the work (all who see the anvil). */
    public static void strike(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof AnvilBlock) {
            level.blockEvent(pos, s.getBlock(), 1, 0);
        }
    }

    static int wear(ItemStack s) {
        CompoundTag t = s.getTag();
        if (t == null || !t.contains("BlockStateTag")) {
            return 0;
        }
        try {
            return Integer.parseInt(t.getCompound("BlockStateTag").getString("usure"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ---------------------------------------------------------------- its menu: the vanilla anvil, then the region's gift

}
