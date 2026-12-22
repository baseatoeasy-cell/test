package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.35.0 - the two elders' furniture (ChatGPT's lots): the Memory Keeper's armchair and lectern, the Great Guardian's
 * bench, table, planter and watch lantern. Blocks drawn from their own GLB (client/glb/MeubleRenderer), moving with the
 * elder who uses them.
 */
public final class Meubles {

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    public static final Map<String, RegistryObject<Block>> ALL = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> OBJETS = new LinkedHashMap<>();

    public static final RegistryObject<Block> FAUTEUIL = add("fauteuil_des_memoires", Block.box(2.5, 0, 2.5, 13.5, 9, 13.5), 0, 9);
    public static final RegistryObject<Block> PUPITRE = add("pupitre_des_memoires", Block.box(1, 0, 1, 15, 14, 15), 9, -1);
    public static final RegistryObject<Block> BANC = add("banc_du_temple", Block.box(0, 0, 3, 16, 8, 13), 0, 8);
    public static final RegistryObject<Block> TABLE = add("table_du_val", Block.box(0, 0, 1, 16, 14, 15), 4, -1);
    public static final RegistryObject<Block> JARDINIERE = add("jardiniere_de_jade", Block.box(1, 0, 1, 15, 9, 15), 0, -1);
    public static final RegistryObject<Block> LANTERNE = add("lanterne_de_releve", Block.box(3, 0, 3, 13, 20, 13), 14, -1);
    /** The two bosses' trophies: the helm, the mask, on a plinth (the plinth is an ordinary block model). */
    public static final RegistryObject<Block> HEAUME = add("trophee_korvath", net.minecraft.world.phys.shapes.Shapes.or(Block.box(2, 0, 2, 14, 5, 14), Block.box(3, 5, 3, 13, 16, 13)), 5, -1);
    public static final RegistryObject<Block> MASQUE = add("trophee_ysmera", net.minecraft.world.phys.shapes.Shapes.or(Block.box(2, 0, 2, 14, 5, 14), Block.box(4, 5, 4, 12, 16, 12)), 5, -1);

    /** v2.36.0 - the dragon of the Lord's pauldron. */
    public static final RegistryObject<Block> DRAGON = add("trophee_chef", net.minecraft.world.phys.shapes.Shapes.or(Block.box(2, 0, 2, 14, 5, 14), Block.box(2, 5, 1, 14, 16, 15)), 5, -1);

    public static final RegistryObject<BlockEntityType<Meuble>> MEUBLE = ENTITIES.register("meuble_des_anciens",
            () -> BlockEntityType.Builder.of(Meuble::new, ALL.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    private Meubles() {
    }

    private static RegistryObject<Block> add(String id, VoxelShape shape, int light, int seat) {
        RegistryObject<Block> b = BLOCKS.register(id, () -> new Bloc(id, shape, light, seat));
        ALL.put(id, b);
        OBJETS.put(id, ITEMS.register(id, () -> new BlockItem(b.get(), new Item.Properties())));
        return b;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }

    public static final class Bloc extends BaseEntityBlock implements Assise {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        public final String model;
        private final VoxelShape shape;
        private final int seat;

        Bloc(String model, VoxelShape shape, int light, int seat) {
            super(BlockBehaviour.Properties.of().strength(2.0F, model.startsWith("trophee_") ? 1200.0F : 6.0F).sound(model.startsWith("trophee_") ? SoundType.NETHERITE_BLOCK : SoundType.WOOD).noOcclusion().lightLevel(s -> light));
            this.model = model;
            this.shape = shape;
            this.seat = seat;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        public BlockState mirror(BlockState s, net.minecraft.world.level.block.Mirror m) {
            return s.rotate(m.getRotation(s.getValue(FACING)));
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
            return shape;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return model.startsWith("trophee_") ? RenderShape.MODEL : RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return new Meuble(pos, s);
        }

        /** A seat for visitors - the Keeper's armchair only while he is not in it, and never kept from him long. */
        @Override
        public double siege(BlockState s) {
            return seat < 0 ? -1 : seat / 16.0;
        }

        @Override
        public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            // the lectern answers for the Keeper sitting behind it
            BehemoonElder elder = BehemoonElder.near(level, pos, 1.6);
            if (elder != null) {
                return elder.talk(player);
            }
            return seat < 0 ? InteractionResult.PASS : ValSeat.use(player, level, pos);
        }
    }

    public static final class Meuble extends BlockEntity {
        public Meuble(BlockPos pos, BlockState state) {
            super(MEUBLE.get(), pos, state);
        }

        @Override
        public net.minecraft.world.phys.AABB getRenderBoundingBox() {
            return new net.minecraft.world.phys.AABB(getBlockPos()).inflate(1.0, 1.5, 1.0);
        }
    }

    /** The nearest piece of this furniture around a point, or null (loaded blocks only). */
    static BlockPos find(Level level, BlockPos around, RegistryObject<Block> what, int r) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -4, -r), around.offset(r, 4, r))) {
            if (level.isLoaded(p) && level.getBlockState(p).is(what.get()) && (best == null || p.distSqr(around) < best.distSqr(around))) {
                best = p.immutable();
            }
        }
        return best;
    }

    public static List<Item> objets() {
        return OBJETS.values().stream().map(RegistryObject::get).toList();
    }
}
