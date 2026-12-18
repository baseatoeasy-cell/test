package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/**
 * v2.32.0 - the nine new posts of the Val (ChatGPT's models, Blocs/Nouveaux); the trough, the jade loom and the
 * selenite anvil keep their own blocks. A click tells whether a Sélénien holds the post; the watchtower post (borne des
 * tanières) shows its watcher's last reading. Each has its own small life (motes, bubbles, glints).
 */
public final class ValPostBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    public static final Map<ValBrain.Job, RegistryObject<Block>> NEW = new EnumMap<>(ValBrain.Job.class);
    /** 0 the path is safe (arrow to the right), 1 the left branch (the field rounds, later), 2 closed. The trap: 0 empty, 1 one catch, 2 more. */
    public static final IntegerProperty ETAT = IntegerProperty.create("etat", 0, 2);
    public static final RegistryObject<BlockEntityType<Borne>> BORNE;

    static {
        for (ValStations.Desk d : ValStations.ALL) {
            if (d.existing()) {
                continue;
            }
            RegistryObject<Block> block = BLOCKS.register(d.block(), () -> switch (d.job()) {
                case VEILLEUR -> new Watch(d);
                case PECHEUR -> new Stateful(d);
                default -> new Post(d);
            });
            NEW.put(d.job(), block);
            ITEMS.register(d.block(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
        BORNE = BLOCK_ENTITIES.register("borne_tanieres", () -> BlockEntityType.Builder.of(Borne::new, NEW.get(ValBrain.Job.VEILLEUR).get()).build(null));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }

    public static class Post extends HorizontalDirectionalBlock {
        final ValStations.Desk desk;
        private final EnumMap<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        public Post(ValStations.Desk d) {
            super(BlockBehaviour.Properties.of().strength(2.5F, 5.0F).noOcclusion()
                    .sound(switch (d.job()) {
                        case ASTRONOME, ACCORDEUR, SOIGNEUR -> SoundType.STONE;
                        default -> SoundType.WOOD;
                    })
                    .lightLevel(s -> switch (d.job()) {
                        case VEILLEUR, PASSEUR -> 8;
                        case ASTRONOME -> 4;
                        default -> 0;
                    }));
            this.desk = d;
            for (Direction f : Direction.Plane.HORIZONTAL) {
                ValStations.Box b = d.shape(f);
                shapes.put(f, Block.box(b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1()));
            }
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes.get(state.getValue(FACING));
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND || p.isShiftKeyDown() || p.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel server) {
                p.displayClientMessage(message(server, pos, state), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        Component message(ServerLevel level, BlockPos pos, BlockState state) {
            return occupancy(level, pos, desk.job());
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
            switch (desk.job()) {
                case ASTRONOME -> {
                    long t = Math.floorMod(level.getDayTime(), 24000L);
                    if (t > 13000 && t < 23000 && r.nextInt(4) == 0) {
                        level.addParticle(ParticleTypes.END_ROD, x + (r.nextDouble() - 0.5) * 0.5, y + 0.95, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.004, 0);
                    }
                }
                case SOIGNEUR -> {
                    if (r.nextInt(5) == 0) {
                        level.addParticle(ParticleTypes.GLOW, x + (r.nextDouble() - 0.5) * 0.5, y + 0.72, z + (r.nextDouble() - 0.5) * 0.5, 0, 0.02, 0);
                    }
                }
                case FLEURISTE -> {
                    if (r.nextInt(10) == 0) {
                        level.addParticle(ParticleTypes.FALLING_SPORE_BLOSSOM, x + (r.nextDouble() - 0.5) * 0.7, y + 0.9, z + (r.nextDouble() - 0.5) * 0.7, 0, 0, 0);
                    }
                }
                case PECHEUR -> {
                    if (r.nextInt(6) == 0) {
                        level.addParticle(ParticleTypes.BUBBLE_POP, x + (r.nextDouble() - 0.5) * 0.6, y + 0.64, z + (r.nextDouble() - 0.5) * 0.6, 0, 0.01, 0);
                    }
                }
                default -> {
                }
            }
        }
    }

    /** Free or held: one Sélénien per post, as a village's job sites. */
    static Component occupancy(ServerLevel level, BlockPos pos, ValBrain.Job job) {
        boolean free = level.getPoiManager().getFreeTickets(pos) > 0;
        return Component.translatable(free ? "behemothmoon.val.poste.libre" : "behemothmoon.val.poste.tenu",
                Component.translatable("entity.minecraft.villager.behemothmoon." + job.id())).withStyle(free ? ChatFormatting.GRAY : ChatFormatting.GREEN);
    }

    public static class Stateful extends Post {
        public Stateful(ValStations.Desk d) {
            super(d);
            registerDefaultState(defaultBlockState().setValue(ETAT, d.job() == ValBrain.Job.VEILLEUR ? 2 : 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ETAT);
        }
    }

    /** The watchtower post: closed until a watcher has read the paths, then the arrow or the cross. */
    public static class Watch extends Stateful implements EntityBlock {
        public Watch(ValStations.Desk d) {
            super(d);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Borne(pos, state);
        }

        @Override
        Component message(ServerLevel level, BlockPos pos, BlockState state) {
            return level.getBlockEntity(pos) instanceof Borne b ? b.describe(level) : occupancy(level, pos, desk.job());
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
            // a day without a reading: closed by caution
            if (level.getBlockEntity(pos) instanceof Borne b && b.stale(level) && state.getValue(ETAT) != 2) {
                level.setBlock(pos, state.setValue(ETAT, 2), 3);
            }
        }
    }

    /** The last reading of a watchtower post: when, and whether a Jade Dragon was abroad. */
    public static class Borne extends BlockEntity {
        public static final long FRESH = 24000L;
        private long read = -1;
        private int dragon = -1;

        public Borne(BlockPos pos, BlockState state) {
            super(BORNE.get(), pos, state);
        }

        boolean stale(ServerLevel level) {
            return read < 0 || level.getGameTime() - read >= FRESH;
        }

        /** The watcher reads the paths: a Jade Dragon hunting within 48 blocks, or abroad within 24, closes them. */
        public void read(ServerLevel level) {
            BlockPos p = getBlockPos();
            dragon = -1;
            for (BehemoonCreature c : level.getEntitiesOfClass(BehemoonCreature.class, new net.minecraft.world.phys.AABB(p).inflate(48),
                    c -> c.isAlive() && c.species() != null && "dragon_de_jade".equals(c.species().id))) {
                int d = (int) Math.sqrt(c.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
                if (d <= 48 && (c.getTarget() != null || d <= 24) && (dragon < 0 || d < dragon)) {
                    dragon = d;
                }
            }
            read = level.getGameTime();
            setChanged();
            BlockState s = getBlockState();
            int etat = dragon >= 0 ? 2 : 0;
            if (s.getValue(ETAT) != etat) {
                level.setBlock(p, s.setValue(ETAT, etat), 3);
            }
            level.scheduleTick(p, s.getBlock(), (int) FRESH + 20);
        }

        Component describe(ServerLevel level) {
            if (read < 0) {
                return Component.translatable("behemothmoon.val.borne.aucun").withStyle(ChatFormatting.GRAY);
            }
            long minutes = (level.getGameTime() - read) / 1200L;
            if (stale(level)) {
                return Component.translatable("behemothmoon.val.borne.ancien", minutes).withStyle(ChatFormatting.GOLD);
            }
            return dragon >= 0 ? Component.translatable("behemothmoon.val.borne.ferme", dragon, minutes).withStyle(ChatFormatting.RED)
                    : Component.translatable("behemothmoon.val.borne.sur", minutes).withStyle(ChatFormatting.GREEN);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putLong("Releve", read);
            tag.putInt("Dragon", dragon);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            read = tag.contains("Releve") ? tag.getLong("Releve") : -1;
            dragon = tag.contains("Dragon") ? tag.getInt("Dragon") : -1;
        }
    }

    private ValPostBlocks() {
    }
}
