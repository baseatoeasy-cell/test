package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * v2.33.0 - the Val's inn and music (ChatGPT's lots "aubergistes" and "musiciens"): the inn's five pieces of furniture
 * (counter - the innkeeper's post -, chopping block, stove, barley tap, table), the musicians' stool, drawn from their
 * GLB and animated with the gestures done at them, and the Ilun phonograph. Each piece faces whoever set it down: he
 * who works at it stands on that side.
 */
public final class ValInnBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);

    /** A piece of furniture: its GLB, its height in sixteenths, its rest clip, the distance its worker stands at. */
    public enum Kind {
        BILLOT("billot_auberge", 16, 0.9675), FOURNEAU("fourneau_auberge", 15, 0.90125), TIREUSE("tireuse_auberge", 16, 0.97125),
        TABLE("table_auberge", 16, 0.97), COMPTOIR("comptoir_auberge", 16, 0.970625), TABOURET("tabouret_val", 9, 0.0);

        public final String id;
        final int height;
        public final double reach;

        Kind(String id, int height, double reach) {
            this.id = id;
            this.height = height;
            this.reach = reach;
        }

        /** Most a piece holds: prepared roots, portions in the pot, mugs drawn, a meal on the table. */
        public int max() {
            return this == TABLE ? 1 : this == TABOURET || this == COMPTOIR ? 0 : 4;
        }
    }

    public static final Map<Kind, RegistryObject<Block>> FURNITURE = new LinkedHashMap<>();
    public static final RegistryObject<BlockEntityType<Piece>> PIECE;
    public static final RegistryObject<Item> BOISSON = ITEMS.register("boisson_orge_mousseuse", () -> new Drink(new Item.Properties().stacksTo(16)
            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationMod(0.5F).alwaysEat()
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200, 0), 1.0F).build())));

    static {
        for (Kind k : Kind.values()) {
            RegistryObject<Block> b = BLOCKS.register(k.id, () -> new Furniture(k));
            FURNITURE.put(k, b);
            ITEMS.register(k.id, () -> new FurnitureItem(b.get(), k));
        }
        PIECE = BLOCK_ENTITIES.register("meuble_val", () -> BlockEntityType.Builder.of(Piece::new,
                FURNITURE.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
        PhonoRegistres.declarer(BLOCKS, ITEMS, BLOCK_ENTITIES);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }

    public static Block block(Kind k) {
        return FURNITURE.get(k).get();
    }

    /** The side of the piece that looks at its worker. */
    public static Direction face(BlockState s) {
        return s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    public static class Furniture extends HorizontalDirectionalBlock implements EntityBlock {
        public final Kind kind;
        private final VoxelShape shape;

        public Furniture(Kind kind) {
            super(BlockBehaviour.Properties.of().strength(kind == Kind.FOURNEAU ? 3.0F : 2.0F).sound(kind == Kind.FOURNEAU ? SoundType.STONE : SoundType.WOOD)
                    .noOcclusion().lightLevel(s -> kind == Kind.FOURNEAU ? 8 : 0));
            this.kind = kind;
            this.shape = kind == Kind.TABOURET ? Block.box(2.5, 0, 2.5, 13.5, 9, 13.5) : Block.box(0, 0, 0, 16, kind.height, 16);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
            return shape;
        }

        /** The stool lets its musician stand in it (he sits on it). */
        @Override
        public VoxelShape getCollisionShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
            return kind == Kind.TABOURET ? Shapes.empty() : shape;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Piece(pos, state);
        }

        /** The barley tap gives a mug drawn by the innkeeper, the laid table its meal. */
        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof Piece p) || hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            // v2.34.0 - one sits on a stool (sneak to get up)
            if (kind == Kind.TABOURET) {
                if (player.isSecondaryUseActive()) {
                    return InteractionResult.PASS;
                }
                if (level.isClientSide) {
                    return InteractionResult.SUCCESS;
                }
                return ValSeat.sit(player, level, pos) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            if (kind != Kind.TIREUSE && kind != Kind.TABLE && kind != Kind.FOURNEAU && kind != Kind.BILLOT) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (kind == Kind.TIREUSE && p.stock > 0) {
                p.take(1);
                give(player, new ItemStack(BOISSON.get()));
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.6F, 1.1F);
            } else if (kind == Kind.TABLE && p.stock > 0) {
                p.take(1);
                p.show("repos", level.getGameTime());
                for (ItemStack meal : ValInn.meal()) {
                    give(player, meal);
                }
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    dev.behemothmoon.advancement.ModTriggers.award(sp, "repas_auberge");
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            } else {
                player.displayClientMessage(Component.translatable("behemothmoon.val.auberge." + kind.name().toLowerCase(java.util.Locale.ROOT), p.stock, kind.max()), true);
            }
            return InteractionResult.CONSUME;
        }

        private static void give(Player player, ItemStack s) {
            if (!player.getInventory().add(s)) {
                player.drop(s, false);
            }
        }
    }

    /** The piece's synchronised clip (from the same tick as its worker's gesture), the state it rests in, its stock. */
    public static class Piece extends BlockEntity {
        public String clip = "repos";
        public String rest = "repos";
        public long start;
        public int stock;

        public Piece(BlockPos pos, BlockState state) {
            super(PIECE.get(), pos, state);
        }

        public Kind kind() {
            return getBlockState().getBlock() instanceof Furniture f ? f.kind : Kind.COMPTOIR;
        }

        /** A gesture's clip played from this tick, then this rest state. */
        public void play(String clip, String rest, long now) {
            this.clip = clip;
            this.rest = rest;
            this.start = now;
            publish();
        }

        public void show(String rest, long now) {
            this.clip = rest;
            this.rest = rest;
            this.start = now;
            publish();
        }

        public void add(int n) {
            stock = Math.min(kind().max(), stock + n);
            publish();
        }

        public void take(int n) {
            stock = Math.max(0, stock - n);
            publish();
        }

        void publish() {
            setChanged();
            if (level instanceof ServerLevel) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putString("Clip", clip);
            tag.putString("Etat", rest);
            tag.putLong("Depart", start);
            tag.putInt("Stock", stock);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            clip = tag.getString("Clip").isEmpty() ? "repos" : tag.getString("Clip");
            rest = tag.getString("Etat").isEmpty() ? "repos" : tag.getString("Etat");
            start = tag.getLong("Depart");
            stock = tag.getInt("Stock");
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    /** Drawn in the inventory from its GLB. */
    public static class FurnitureItem extends BlockItem {
        public final Kind kind;

        public FurnitureItem(Block b, Kind kind) {
            super(b, new Item.Properties());
            this.kind = kind;
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> consumer) {
            consumer.accept(new IClientItemExtensions() {
                @Override
                public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return ValInnClient.items();
                }
            });
        }
    }

    /** The barley drink: drunk from its mug, the mug stays empty (nothing to give back: it is the inn's). */
    public static class Drink extends Item {
        public Drink(Item.Properties p) {
            super(p);
        }

        @Override
        public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack s) {
            return net.minecraft.world.item.UseAnim.DRINK;
        }

        @Override
        public net.minecraft.sounds.SoundEvent getDrinkingSound() {
            return SoundEvents.GENERIC_DRINK;
        }

        @Override
        public net.minecraft.sounds.SoundEvent getEatingSound() {
            return SoundEvents.GENERIC_DRINK;
        }
    }

    private ValInnBlocks() {
    }
}
