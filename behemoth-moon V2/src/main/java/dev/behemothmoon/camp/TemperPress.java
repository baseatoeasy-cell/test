package dev.behemothmoon.camp;

import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.CampFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * v2.29.0 - the tempering press (Alexandre's board 02, catalogue row presse_trempe; 01-REGLES "Presse et trempe"). Set
 * above a lava source (or the region's Scarlet Magma), it presses one plate per cycle of 10 s from its three slots:
 * <ul>
 * <li>I, compressed sanguinite: 2 sanguinite ingots;</li>
 * <li>II, reinforced sanguinite: 4 sanguinite ingots + 1 basalt fragment (Lava Golem);</li>
 * <li>III, volcanic heart: 1 sanguinite block + 1 Lava Golem heart + 1 Vesh scale;</li>
 * <li>IV, heliorite: 2 heliorite + 1 Lava Golem heart + 2 Vesh scales.</li>
 * </ul>
 * Without heat the cycle waits, nothing spent; the ingredients go only when the plate is out. The screw comes down at the
 * end of each cycle (its renderer), the plate glows on the bed while hot.
 */
public final class TemperPress {

    public static final int IN = 3;
    public static final int OUT = 3;
    public static final int CYCLE = 200;

    private TemperPress() {
    }

    static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("behemothmoon", id));
    }

    /** The four recipes, the most demanding first (a richer load is never pressed into a lesser plate). */
    public static Map<Supplier<Item>, Map<Supplier<Item>, Integer>> recipes() {
        Map<Supplier<Item>, Map<Supplier<Item>, Integer>> m = new LinkedHashMap<>();
        Map<Supplier<Item>, Integer> r4 = new LinkedHashMap<>();
        r4.put(() -> item("heliorite"), 2);
        r4.put(CampFarm.COEUR_GOLEM, 1);
        r4.put(CampFarm.ECAILLE_VESH, 2);
        m.put(CampFarm.PLAQUE_4, r4);
        Map<Supplier<Item>, Integer> r3 = new LinkedHashMap<>();
        r3.put(() -> item("sanguinite_block"), 1);
        r3.put(CampFarm.COEUR_GOLEM, 1);
        r3.put(CampFarm.ECAILLE_VESH, 1);
        m.put(CampFarm.PLAQUE_3, r3);
        Map<Supplier<Item>, Integer> r2 = new LinkedHashMap<>();
        r2.put(() -> item("sanguinite_ingot"), 4);
        r2.put(CampFarm.FRAGMENT_BASALTE, 1);
        m.put(CampFarm.PLAQUE_2, r2);
        Map<Supplier<Item>, Integer> r1 = new LinkedHashMap<>();
        r1.put(() -> item("sanguinite_ingot"), 2);
        m.put(CampFarm.PLAQUE_1, r1);
        return m;
    }

    static boolean ingredient(ItemStack s) {
        for (Map<Supplier<Item>, Integer> r : recipes().values()) {
            for (Supplier<Item> i : r.keySet()) {
                if (s.is(i.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- the block

    public static class PressBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

        public PressBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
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
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new PressEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide ? createTickerHelper(type, CampFarm.PRESSE_BE.get(), (l, p, s, be) -> be.clientTick())
                    : createTickerHelper(type, CampFarm.PRESSE_BE.get(), (l, p, s, be) -> be.serverTick());
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof PressEntity be) {
                NetworkHooks.openScreen((net.minecraft.server.level.ServerPlayer) player, be, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof PressEntity be) {
                Containers.dropContents(level, pos, be.box);
            }
            super.onRemove(state, level, pos, next, moving);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (level.getBlockEntity(pos) instanceof PressEntity be && be.hot && r.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.45, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.03, 0);
                if (be.time > 0 && r.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 0, 0, 0);
                }
            }
        }
    }

    // ---------------------------------------------------------------- its block entity

    public static class PressEntity extends BlockEntity implements MenuProvider {
        public final SimpleContainer box = new SimpleContainer(IN + 1) {
            @Override
            public void setChanged() {
                super.setChanged();
                PressEntity.this.setChanged();
            }
        };
        public int time;
        public boolean hot;
        /** Client: the screw's stroke, 0 at rest, 1 down on the plate. */
        public float stroke;
        public float strokeO;
        /** Synced: a plate on the bed (being pressed, or waiting in the output); the press at work. */
        public boolean plate;
        public boolean working;
        public float crank;
        public float crankO;

        public PressEntity(BlockPos pos, BlockState state) {
            super(CampFarm.PRESSE_BE.get(), pos, state);
        }

        boolean heat() {
            BlockState below = level.getBlockState(worldPosition.below());
            return level.getFluidState(worldPosition.below()).is(FluidTags.LAVA) && level.getFluidState(worldPosition.below()).isSource()
                    || below.is(BehemoonBlocks.SCARLET_MAGMA.get());
        }

        Item matching() {
            for (Map.Entry<Supplier<Item>, Map<Supplier<Item>, Integer>> e : recipes().entrySet()) {
                boolean ok = true;
                for (Map.Entry<Supplier<Item>, Integer> need : e.getValue().entrySet()) {
                    int have = 0;
                    for (int i = 0; i < IN; i++) {
                        if (box.getItem(i).is(need.getKey().get())) {
                            have += box.getItem(i).getCount();
                        }
                    }
                    if (have < need.getValue()) {
                        ok = false;
                        break;
                    }
                }
                if (ok) {
                    return e.getKey().get();
                }
            }
            return null;
        }

        void serverTick() {
            boolean h = heat();
            Item plate = matching();
            ItemStack out = box.getItem(OUT);
            boolean room = plate != null && (out.isEmpty() || out.is(plate) && out.getCount() < out.getMaxStackSize());
            boolean pl = room || !out.isEmpty();
            boolean wk = room && h;
            if (h != hot || pl != this.plate || wk != working) {
                hot = h;
                this.plate = pl;
                working = wk;
                sync();
            }
            if (!room) {
                if (time != 0) {
                    time = 0;
                    sync();
                }
                return;
            }
            if (!h) {
                return; // the cycle waits, nothing spent
            }
            time++;
            if (time == CYCLE - 16) {
                sync(); // the screw starts down
            }
            if (time >= CYCLE) {
                time = 0;
                for (Map.Entry<Supplier<Item>, Integer> need : recipesFor(plate).entrySet()) {
                    int left = need.getValue();
                    for (int i = 0; i < IN && left > 0; i++) {
                        if (box.getItem(i).is(need.getKey().get())) {
                            int k = Math.min(left, box.getItem(i).getCount());
                            box.getItem(i).shrink(k);
                            left -= k;
                        }
                    }
                }
                if (out.isEmpty()) {
                    box.setItem(OUT, new ItemStack(plate));
                } else {
                    out.grow(1);
                }
                level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 0.7F);
                level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
                ((ServerLevel) level).sendParticles(ParticleTypes.LAVA, worldPosition.getX() + 0.5, worldPosition.getY() + 0.45, worldPosition.getZ() + 0.5, 8, 0.2, 0.05, 0.2, 0.0);
                sync();
            }
            setChanged();
        }

        private static Map<Supplier<Item>, Integer> recipesFor(Item plate) {
            for (Map.Entry<Supplier<Item>, Map<Supplier<Item>, Integer>> e : recipes().entrySet()) {
                if (e.getKey().get() == plate) {
                    return e.getValue();
                }
            }
            return Map.of();
        }

        void clientTick() {
            strokeO = stroke;
            // down over the cycle's last 16 ticks, held, then back up
            crankO = crank;
            if (working) {
                crank += 4.5F; // the crank turns while it works
            }
            float target = time >= CYCLE - 16 ? 1.0F : 0.0F;
            stroke += (target - stroke) * (target > stroke ? 0.35F : 0.12F);
        }

        void sync() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        public final ContainerData data = new ContainerData() {
            @Override
            public int get(int i) {
                return i == 0 ? time : hot ? 1 : 0;
            }

            @Override
            public void set(int i, int v) {
                if (i == 0) {
                    time = v;
                } else {
                    hot = v != 0;
                }
            }

            @Override
            public int getCount() {
                return 2;
            }
        };

        @Override
        public Component getDisplayName() {
            return Component.translatable("block.behemothmoon.presse_trempe");
        }

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
            return new PressMenu(id, inv, box, data);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            NonNullList<ItemStack> l = NonNullList.withSize(IN + 1, ItemStack.EMPTY);
            for (int i = 0; i <= IN; i++) {
                l.set(i, box.getItem(i));
            }
            ContainerHelper.saveAllItems(tag, l);
            tag.putInt("Time", time);
            tag.putBoolean("Hot", hot);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            NonNullList<ItemStack> l = NonNullList.withSize(IN + 1, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, l);
            for (int i = 0; i <= IN; i++) {
                box.setItem(i, l.get(i));
            }
            time = tag.getInt("Time");
            hot = tag.getBoolean("Hot");
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag t = new CompoundTag();
            t.putInt("Time", time);
            t.putBoolean("Hot", hot);
            t.putBoolean("Plate", plate);
            t.putBoolean("Working", working);
            return t;
        }

        @Override
        public void handleUpdateTag(CompoundTag tag) {
            time = tag.getInt("Time");
            hot = tag.getBoolean("Hot");
            plate = tag.getBoolean("Plate");
            working = tag.getBoolean("Working");
        }

        @Override
        public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {
            if (pkt.getTag() != null) {
                handleUpdateTag(pkt.getTag());
            }
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    // ---------------------------------------------------------------- its menu

    public static class PressMenu extends AbstractContainerMenu {
        private final Container box;
        private final ContainerData data;

        public PressMenu(int id, Inventory inv) {
            this(id, inv, new SimpleContainer(IN + 1), new SimpleContainerData(2));
        }

        public PressMenu(int id, Inventory inv, Container box, ContainerData data) {
            super(CampFarm.PRESSE_MENU.get(), id);
            checkContainerSize(box, IN + 1);
            this.box = box;
            this.data = data;
            for (int i = 0; i < IN; i++) {
                addSlot(new Slot(box, i, 30 + i * 18, 35) {
                    @Override
                    public boolean mayPlace(ItemStack s) {
                        return ingredient(s);
                    }
                });
            }
            addSlot(new Slot(box, OUT, 124, 35) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return false;
                }
            });
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 9; c++) {
                    addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
                }
            }
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c, 8 + c * 18, 142));
            }
            addDataSlots(data);
        }

        public float progress() {
            return data.get(0) / (float) CYCLE;
        }

        public boolean hot() {
            return data.get(1) != 0;
        }

        @Override
        public ItemStack quickMoveStack(Player p, int index) {
            Slot slot = slots.get(index);
            if (!slot.hasItem()) {
                return ItemStack.EMPTY;
            }
            ItemStack s = slot.getItem();
            ItemStack copy = s.copy();
            int own = IN + 1;
            if (index < own) {
                if (!moveItemStackTo(s, own, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (ingredient(s)) {
                if (!moveItemStackTo(s, 0, IN, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
            if (s.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            return copy;
        }

        @Override
        public boolean stillValid(Player p) {
            return box.stillValid(p);
        }
    }
}
