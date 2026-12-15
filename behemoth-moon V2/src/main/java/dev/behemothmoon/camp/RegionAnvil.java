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
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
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
import net.minecraftforge.registries.ForgeRegistries;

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

    public static class AnvilBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape X = Shapes.or(Block.box(1, 0, 2, 15, 4.5, 14), Block.box(5, 4.5, 5, 11, 11, 11), Block.box(-0.5, 11, 3.5, 16, 15, 12.5));
        private static final VoxelShape Z = Shapes.or(Block.box(2, 0, 1, 14, 4.5, 15), Block.box(5, 4.5, 5, 11, 11, 11), Block.box(3.5, 11, -0.5, 12.5, 15, 16));
        public final Kind kind;

        public AnvilBlock(Kind kind, Properties p) {
            super(p);
            this.kind = kind;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(USURE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, USURE);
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
            NetworkHooks.openScreen((ServerPlayer) player, new SimpleMenuProvider(
                    (id, inv, p) -> new Menu(id, inv, ContainerLevelAccess.create(level, pos), kind), getName()), buf -> buf.writeByte(kind.ordinal()));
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
                }
                return true;
            }
            return super.triggerEvent(id, param);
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

    public static class Menu extends AnvilMenu {
        public final Kind kind;
        /** 0 plain, 1 free renaming, 2 work penalty reset, 3 tempering. */
        public int action;

        public Menu(int id, Inventory inv, ContainerLevelAccess access, Kind kind) {
            super(id, inv, access);
            this.kind = kind;
        }

        @Override
        public MenuType<?> getType() {
            return CampFarm.ENCLUME_MENU.get();
        }

        @Override
        protected boolean isValidBlock(BlockState state) {
            return state.getBlock() instanceof AnvilBlock;
        }

        @Override
        public void createResult() {
            action = 0;
            ItemStack left = inputSlots.getItem(0);
            ItemStack right = inputSlots.getItem(1);
            // the tempering plates
            if (!left.isEmpty() && right.getItem() instanceof Tempering.Plate plate) {
                ItemStack out = plate.rank <= kind.temperMax ? Tempering.temper(left, plate.rank) : ItemStack.EMPTY;
                resultSlots.setItem(0, out);
                if (!out.isEmpty()) {
                    action = 3;
                    repairItemCountCost = 1;
                    setCost(kind == Kind.HELIORITE ? (Tempering.LEVELS[plate.rank] + 3) / 4 : Tempering.LEVELS[plate.rank]);
                } else {
                    setCost(0);
                }
                broadcastChanges();
                return;
            }
            // the lunar silver's reset of the work penalty (a damaged silver piece is repaired by the ingot instead)
            if (kind.reset && !left.isEmpty() && right.is(silver()) && left.getBaseRepairCost() > 0
                    && !(left.isDamaged() && left.getItem().isValidRepairItem(left, right))) {
                ItemStack out = left.copy();
                out.setRepairCost(0);
                resultSlots.setItem(0, out);
                action = 2;
                repairItemCountCost = 1;
                setCost(1);
                broadcastChanges();
                return;
            }
            int penalty = left.getBaseRepairCost();
            boolean creative = player.getAbilities().instabuild;
            if (kind == Kind.HELIORITE) {
                player.getAbilities().instabuild = true; // no numeric cap: the vanilla result is kept past 40
            }
            try {
                super.createResult();
            } finally {
                player.getAbilities().instabuild = creative;
            }
            ItemStack out = resultSlots.getItem(0);
            if (out.isEmpty()) {
                return;
            }
            int raw = getCost();
            if (right.isEmpty() && kind.thrift) {
                // renaming alone is free (a name added to a combination never makes it free)
                action = 1;
                setCost(0);
            } else if (kind == Kind.HELIORITE) {
                setCost(Math.max(1, (raw + 3) / 4));
            } else if (kind == Kind.SELENITE) {
                setCost(Math.max(1, (raw + 1) / 2));
            }
            if (kind.thrift && repairItemCountCost > 0) {
                repairItemCountCost = Math.max(1, (repairItemCountCost + 1) / 2);
            }
            if (kind == Kind.HELIORITE) {
                out.setRepairCost(penalty);
            }
            if (!creative && getCost() >= 40 && kind != Kind.HELIORITE) {
                resultSlots.setItem(0, ItemStack.EMPTY);
            }
            broadcastChanges();
        }

        private void setCost(int c) {
            setMaximumCost(c);
        }

        private static net.minecraft.world.item.Item silver() {
            return ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("behemothmoon", "lunar_silver_ingot"));
        }

        @Override
        protected boolean mayPickup(Player p, boolean has) {
            int c = getCost();
            return has && (p.getAbilities().instabuild || p.experienceLevel >= c) && (c > 0 || action == 1);
        }

        @Override
        protected void onTake(Player p, ItemStack stack) {
            super.onTake(p, stack);
            if (kind.life <= 0 || p.getAbilities().instabuild) {
                return;
            }
            access.execute((level, pos) -> {
                BlockState s = level.getBlockState(pos);
                if (s.getBlock() instanceof AnvilBlock && p.getRandom().nextFloat() < 0.12F / kind.life) {
                    int w = s.getValue(USURE);
                    if (w >= 2) {
                        level.removeBlock(pos, false);
                        level.levelEvent(1029, pos, 0);
                    } else {
                        level.setBlock(pos, s.setValue(USURE, w + 1), 2);
                        level.levelEvent(1030, pos, 0);
                    }
                }
            });
        }
    }
}
