package dev.behemothmoon.camp;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.ScarletFauna;
import dev.behemothmoon.registry.CampFarm;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * v2.29.0 - the basalt seismograph (Alexandre's board 02, catalogue row sismographe): it feels the Lava Golem within 256 (v2.33.0; 48 before)
 * blocks, once a second. Its three crystals light at 256, 128 and 64 blocks, in the golem's state's colour (amber asleep,
 * red awake, white-hot drilling through a wall); its needle says the same. Redstone: nothing without a golem, else 1 to
 * 15 with its nearness. A drilling golem comes first and rings the alarm; at rest it is silent. The portable
 * seismograph (a seismograph and a compass) tells it in hand every second, without redstone.
 */
public final class Seismograph {

    public static final IntegerProperty CRISTAUX = IntegerProperty.create("cristaux", 0, 3);
    /** 0 asleep, 1 awake, 2 drilling. */
    public static final IntegerProperty ETAT = IntegerProperty.create("etat", 0, 2);
    public static final int RANGE = 256; // v2.33.0 (Alexandre: 48 is not enough)

    private Seismograph() {
    }

    /** What is felt: the state (0 asleep, 1 awake, 2 drilling) and the distance, or null. */
    public record Felt(int state, double distance, Vec3 pos) {
    }

    public static Felt feel(Level level, Vec3 at) {
        List<BehemoonCreature> golems = level.getEntitiesOfClass(BehemoonCreature.class, new AABB(at, at).inflate(RANGE),
                c -> c.isAlive() && "lava_golem".equals(c.baseSpecies().id) && c.position().distanceTo(at) <= RANGE);
        Felt best = null;
        long now = level.getGameTime();
        for (BehemoonCreature g : golems) {
            int st = now < g.drillUntil ? 2 : ScarletFauna.dormant(g) ? 0 : 1;
            double d = g.position().distanceTo(at);
            if (best == null || st == 2 && best.state != 2 || (st == 2) == (best.state == 2) && d < best.distance) {
                best = new Felt(st, d, g.position());
            }
        }
        return best;
    }

    public static class SeismographBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape SHAPE = Block.box(0.5, 0, 0.5, 15.5, 12, 15.5);

        public SeismographBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CRISTAUX, 0).setValue(ETAT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, CRISTAUX, ETAT);
        }

        /**
         * v2.32.0 - a reading by hand (Alexandre: "on peut pas interagir, il sert à rien"): right-click and the
         * seismograph says what it feels, how far and which way, with the signal it gives the redstone.
         */
        @Override
        @SuppressWarnings("deprecation")
        public net.minecraft.world.InteractionResult use(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                         net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            if (!level.isClientSide) {
                Felt f = feel(level, Vec3.atCenterOf(pos));
                Component c;
                if (f == null) {
                    c = Component.translatable("behemothmoon.sismographe.rien", RANGE).withStyle(ChatFormatting.GRAY);
                } else {
                    double a = Math.toDegrees(Math.atan2(f.pos().x - (pos.getX() + 0.5), -(f.pos().z - (pos.getZ() + 0.5))));
                    String[] dirs = {"n", "ne", "e", "se", "s", "so", "o", "no"};
                    String dir = dirs[(int) Math.floorMod(Math.round(a / 45.0), 8)];
                    int sig = Math.max(1, (int) Math.round(15 * (1.0 - f.distance() / RANGE)));
                    c = Component.translatable("behemothmoon.sismographe.lecture", Component.translatable("behemothmoon.sismographe.etat." + f.state(), (int) Math.round(f.distance())),
                            Component.translatable("behemothmoon.sismographe.dir." + dir), sig)
                            .withStyle(f.state() == 2 ? ChatFormatting.RED : f.state() == 1 ? ChatFormatting.GOLD : ChatFormatting.YELLOW);
                }
                player.displayClientMessage(c, true);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASEDRUM.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, f == null ? 0.6F : 0.9F + f.state() * 0.2F);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean isSignalSource(BlockState s) {
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getSignal(BlockState s, BlockGetter level, BlockPos pos, Direction d) {
            return level.getBlockEntity(pos) instanceof SeismographEntity be ? be.signal : 0;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SeismographEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type, CampFarm.SISMOGRAPHE_BE.get(), (l, p, s, be) -> be.serverTick());
        }
    }

    public static class SeismographEntity extends BlockEntity {
        public int signal;
        private int tick;

        public SeismographEntity(BlockPos pos, BlockState state) {
            super(CampFarm.SISMOGRAPHE_BE.get(), pos, state);
        }

        void serverTick() {
            if (++tick % 20 != 0) {
                return;
            }
            Felt f = feel(level, Vec3.atCenterOf(worldPosition));
            int crystals = f == null ? 0 : f.distance <= 64 ? 3 : f.distance <= 128 ? 2 : 1; // v2.33.0: 256, 128, 64
            int state = f == null ? 0 : f.state;
            int sig = f == null ? 0 : Math.max(1, (int) Math.round(15 * (1.0 - f.distance / RANGE)));
            BlockState s = getBlockState();
            if (s.getValue(CRISTAUX) != crystals || s.getValue(ETAT) != state) {
                level.setBlock(worldPosition, s.setValue(CRISTAUX, crystals).setValue(ETAT, state), 3);
            }
            if (sig != signal) {
                signal = sig;
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
            if (f != null && f.state == 2 && tick % 40 == 0) {
                level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2F, 0.6F);
            }
        }
    }

    /** The portable seismograph: in hand, once a second, what it feels. */
    public static class Portable extends Item {
        public Portable(Properties p) {
            super(p);
        }

        @Override
        public void inventoryTick(ItemStack s, Level level, Entity e, int slot, boolean selected) {
            if (level.isClientSide || !(e instanceof ServerPlayer p) || level.getGameTime() % 20 != 0
                    || !(selected || p.getOffhandItem() == s)) {
                return;
            }
            Felt f = feel(level, p.position());
            Component c = f == null ? Component.translatable("behemothmoon.sismographe.rien", RANGE).withStyle(ChatFormatting.GRAY)
                    : Component.translatable("behemothmoon.sismographe.etat." + f.state, (int) Math.round(f.distance))
                    .withStyle(f.state == 2 ? ChatFormatting.RED : f.state == 1 ? ChatFormatting.GOLD : ChatFormatting.YELLOW);
            p.displayClientMessage(c, true);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.sismographe.portatif").withStyle(ChatFormatting.GRAY));
        }
    }
}
