package dev.behemothmoon.camp;

import dev.behemothmoon.registry.CampFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * v2.29.0 - the mist lighthouse (Alexandre's board 02, catalogue row phare): lit under the open sky (nothing above its
 * lantern), it sends a beam up, coloured with a stained glass (right-click with one), and within 64 blocks (96 on a full
 * 3x3 bed of lunar silver blocks under it):
 * <ul>
 * <li>four in five of the ordinary hostile creatures that would come up naturally in the water stay away (the Kraken,
 * the bosses, the events and the spawners are left alone);</li>
 * <li>a boat sailing straight ahead goes a quarter faster, once, however many lighthouses cover it (where the boat is
 * driven: the pilot's game).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = dev.behemothmoon.BehemothMoon.MOD_ID)
public final class Lighthouse {

    /** Lit lighthouses per dimension (the server's, and the client's own for the boats): position, radius. */
    public static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> LIT = new HashMap<>();
    public static final Map<BlockPos, Integer> CLIENT = new HashMap<>();

    private Lighthouse() {
    }

    public static boolean covers(Map<BlockPos, Integer> lit, double x, double y, double z) {
        for (Map.Entry<BlockPos, Integer> e : lit.entrySet()) {
            BlockPos p = e.getKey();
            double dx = p.getX() + 0.5 - x, dz = p.getZ() + 0.5 - z;
            if (dx * dx + dz * dz <= (double) e.getValue() * e.getValue()) {
                return true;
            }
        }
        return false;
    }

    /** Should a hostile creature coming up in the water there be kept away (4 in 5)? */
    public static boolean suppressed(Level level, double x, double y, double z) {
        Map<BlockPos, Integer> lit = LIT.get(level.dimension());
        return lit != null && !lit.isEmpty() && covers(lit, x, y, z) && level.random.nextFloat() < 0.8F;
    }

    @SubscribeEvent
    public static void spawn(MobSpawnEvent.FinalizeSpawn e) {
        MobSpawnType t = e.getSpawnType();
        if (t != MobSpawnType.NATURAL && t != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        Mob m = e.getEntity();
        if (!(m instanceof Enemy) || !m.level().getFluidState(m.blockPosition()).is(net.minecraft.tags.FluidTags.WATER)) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
        if (id != null && id.getPath().contains("kraken") || !m.canChangeDimensions()) {
            return; // the Kraken and the bosses (which cannot change dimensions) are left alone
        }
        if (suppressed(m.level(), m.getX(), m.getY(), m.getZ())) {
            e.setSpawnCancelled(true);
        }
    }

    /**
     * v2.31.0 - three blocks tall (Alexandre: "fais-le sur 3 blocs de haut, une vraie source de lumière puissante"):
     * part 0 the base (the block entity, the drop), 1 the tower with its crescent banners, 2 the lantern and roof. Lit,
     * all three shine at 15 (the lantern 15 and the tower 15: the whole coast around); unlit, the lantern keeps 9.
     * Placed whole when two blocks above are free; any part broken takes the others (the base drops the item).
     */
    public static class LighthouseBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
        private static final VoxelShape[] SHAPES = {
                Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(3.5, 2, 3.5, 12.5, 16, 12.5)),
                Block.box(3.5, 0, 3.5, 12.5, 16, 12.5),
                Shapes.or(Block.box(3.5, 0, 3.5, 12.5, 8, 12.5), Block.box(2.7, 8, 2.7, 13.3, 16, 13.3))};

        public LighthouseBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LIT, PART);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockPos p = ctx.getClickedPos();
            Level l = ctx.getLevel();
            if (p.getY() > l.getMaxBuildHeight() - 3 || !l.getBlockState(p.above()).canBeReplaced(ctx) || !l.getBlockState(p.above(2)).canBeReplaced(ctx)) {
                return null; // no room for the tower
            }
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
            raise(level, pos, state);
        }

        /** The tower and the lantern above the base (when the room is free). */
        static void raise(Level level, BlockPos pos, BlockState base) {
            for (int k = 1; k <= 2; k++) {
                level.setBlock(pos.above(k), base.setValue(PART, k), 3);
            }
        }

        @Override
        @SuppressWarnings("deprecation")
        public BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
            int part = s.getValue(PART);
            boolean below = d == Direction.DOWN && part > 0, above = d == Direction.UP && part < 2;
            if (below && !(n.is(this) && n.getValue(PART) == part - 1)) {
                return Blocks.AIR.defaultBlockState();
            }
            if (above && part > 0 && !(n.is(this) && n.getValue(PART) == part + 1)) {
                return Blocks.AIR.defaultBlockState(); // the tower without its lantern (the base stays, and rises again)
            }
            return super.updateShape(s, d, n, l, p, np);
        }

        @Override
        public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            int part = state.getValue(PART);
            if (!level.isClientSide && part > 0) {
                BlockPos base = pos.below(part);
                BlockState b = level.getBlockState(base);
                if (b.is(this) && b.getValue(PART) == 0) {
                    if (!player.isCreative()) {
                        Block.dropResources(b, level, base, level.getBlockEntity(base), player, player.getMainHandItem());
                    }
                    level.setBlock(base, Blocks.AIR.defaultBlockState(), 35);
                    level.levelEvent(player, 2001, base, Block.getId(b));
                }
            }
            super.playerWillDestroy(level, pos, state, player);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES[s.getValue(PART)];
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(PART) == 0 ? new LighthouseEntity(pos, state) : null;
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide || state.getValue(PART) != 0 ? null : createTickerHelper(type, CampFarm.PHARE_BE.get(), (l, p, s, be) -> be.serverTick());
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            pos = pos.below(state.getValue(PART));
            state = level.getBlockState(pos);
            if (!state.is(this)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            DyeColor c = held.getItem() instanceof BlockItem bi ? bi.getBlock() instanceof StainedGlassBlock g ? g.getColor()
                    : bi.getBlock() instanceof StainedGlassPaneBlock pane ? pane.getColor() : null : null;
            if (c == null || !(level.getBlockEntity(pos) instanceof LighthouseEntity be)) {
                if (!level.isClientSide && held.isEmpty() && level.getBlockEntity(pos) instanceof LighthouseEntity b) {
                    player.displayClientMessage(Component.translatable(state.getValue(LIT) ? "behemothmoon.phare.allume" : "behemothmoon.phare.eteint", b.radius), true);
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                be.color = c.getId();
                be.sync();
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class LighthouseEntity extends BlockEntity {
        /** The beam's dye colour id, or -1: the lantern's own violet. */
        public int color = -1;
        public int radius = 64;
        private int tick;

        public LighthouseEntity(BlockPos pos, BlockState state) {
            super(CampFarm.PHARE_BE.get(), pos, state);
        }

        public float[] beam() {
            return color < 0 ? new float[]{0.78F, 0.52F, 1.0F} : DyeColor.byId(color).getTextureDiffuseColors();
        }

        void serverTick() {
            if (++tick % 20 != 1) {
                return;
            }
            // v2.31.0 - a lighthouse of an older version (one block): its tower rises when the room is free
            BlockState up1 = level.getBlockState(worldPosition.above()), up2 = level.getBlockState(worldPosition.above(2));
            if (!up1.is(getBlockState().getBlock()) && up1.isAir() && up2.isAir()) {
                LighthouseBlock.raise(level, worldPosition, getBlockState());
            }
            boolean sky = level.canSeeSky(worldPosition.above(3));
            int r = bed() ? 96 : 64;
            BlockState s = getBlockState();
            Map<BlockPos, Integer> lit = LIT.computeIfAbsent(level.dimension(), k -> new HashMap<>());
            if (sky) {
                lit.put(worldPosition.immutable(), r);
            } else {
                lit.remove(worldPosition);
            }
            if (s.getValue(LighthouseBlock.LIT) != sky || r != radius) {
                radius = r;
                level.setBlock(worldPosition, s.setValue(LighthouseBlock.LIT, sky), 3);
                for (int k = 1; k <= 2; k++) {
                    BlockState u = level.getBlockState(worldPosition.above(k));
                    if (u.is(s.getBlock()) && u.getValue(LighthouseBlock.PART) == k) {
                        level.setBlock(worldPosition.above(k), u.setValue(LighthouseBlock.LIT, sky), 3);
                    }
                }
                sync();
            }
        }

        private boolean bed() {
            var silver = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("behemothmoon", "lunar_silver_block"));
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!level.getBlockState(worldPosition.offset(dx, -1, dz)).is(silver)) {
                        return false;
                    }
                }
            }
            return true;
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            if (level != null) {
                if (level.isClientSide) {
                    CLIENT.remove(worldPosition);
                } else {
                    Map<BlockPos, Integer> lit = LIT.get(level.dimension());
                    if (lit != null) {
                        lit.remove(worldPosition);
                    }
                }
            }
        }

        void sync() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).expandTowards(0, 323, 0);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putInt("Color", color);
            tag.putInt("Radius", radius);
            tag.putBoolean("Lit", getBlockState().getValue(LighthouseBlock.LIT));
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            color = tag.contains("Color") ? tag.getInt("Color") : -1;
            radius = tag.contains("Radius") ? tag.getInt("Radius") : 64;
            if (level != null && level.isClientSide) {
                if (tag.getBoolean("Lit")) {
                    CLIENT.put(worldPosition.immutable(), radius);
                } else {
                    CLIENT.remove(worldPosition);
                }
            }
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag t = new CompoundTag();
            saveAdditional(t);
            return t;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
