package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** v2.50.0 - barrels, crates and shelves one can keep things in; those of the world hold the loot of their building (Partage). */
public class Rangement extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public enum Garni implements net.minecraft.util.StringRepresentable {
        POTS, BOCAUX, VAISSELLE, ETOFFES;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Garni> GARNI = EnumProperty.create("garni", Garni.class);

    /** How many rows of nine it holds. */
    private final int rangs;
    private final Map<Direction, VoxelShape> formes;
    private final boolean sens;

    /** formes: by the side it looks at; a single one (SOUTH) for what looks the same from every side and has no facing. */
    public Rangement(Properties p, int rangs, boolean sens, Map<Direction, VoxelShape> formes) {
        super(p);
        this.rangs = rangs;
        this.sens = sens;
        this.formes = formes;
        BlockState s = stateDefinition.any();
        registerDefaultState(s.hasProperty(FACING) ? s.setValue(FACING, Direction.SOUTH) : s);
    }

    /** A wall shelf: what is on it changes with a bare hand, sneaking. */
    public static final class Etagere extends Rangement {
        public Etagere(Properties p, Map<Direction, VoxelShape> f) {
            super(p, 1, true, f);
            registerDefaultState(defaultBlockState().setValue(GARNI, Garni.POTS));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, GARNI);
        }
    }

    public static final class Tourne extends Rangement {
        public Tourne(Properties p, int rangs, Map<Direction, VoxelShape> f) {
            super(p, rangs, true, f);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return formes.get(s.hasProperty(FACING) ? s.getValue(FACING) : Direction.SOUTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return sens ? defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()) : defaultBlockState();
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        return sens ? s.setValue(FACING, r.rotate(s.getValue(FACING))) : s;
    }

    @Override
    public BlockState mirror(BlockState s, Mirror m) {
        return sens ? s.rotate(m.getRotation(s.getValue(FACING))) : s;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new Entite(p, s);
    }

    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        if (s.hasProperty(GARNI) && player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            l.setBlock(p, s.cycle(GARNI), 3);
            l.playSound(player, p, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        if (l.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (l.getBlockEntity(p) instanceof Entite e) {
            player.openMenu(e);
            net.minecraft.world.entity.monster.piglin.PiglinAi.angerNearbyPiglins(player, true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity qui, ItemStack i) {
        if (i.hasCustomHoverName() && l.getBlockEntity(p) instanceof Entite e) {
            e.setCustomName(i.getHoverName());
        }
    }

    @Override
    public void playerWillDestroy(Level l, BlockPos p, BlockState s, Player player) {
        if (l.getBlockEntity(p) instanceof Entite e) {
            e.partage.casser(player);
        }
        super.playerWillDestroy(l, p, s, player);
    }

    @Override
    public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moving) {
        if (!s.is(now.getBlock()) && l.getBlockEntity(p) instanceof Entite e) {
            Containers.dropContents(l, p, e);
            l.updateNeighbourForOutputSignal(p, this);
        }
        super.onRemove(s, l, p, now, moving);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState s) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(l.getBlockEntity(p));
    }

    public static final class Entite extends RandomizableContainerBlockEntity {
        final Partage partage;
        private NonNullList<ItemStack> objets;
        private final int rangs;

        public Entite(BlockPos p, BlockState s) {
            super(BatirRegistre.RANGEMENT.get(), p, s);
            rangs = s.getBlock() instanceof Rangement r ? r.rangs : 3;
            objets = NonNullList.withSize(rangs * 9, ItemStack.EMPTY);
            partage = new Partage(this);
        }

        @Override
        public int getContainerSize() {
            return rangs * 9;
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return objets;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> l) {
            objets = l;
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }

        @Override
        public void setLootTable(ResourceLocation t, long g) {
            partage.table(t, g);
        }

        @Override
        public void unpackLootTable(@Nullable Player p) {
            if (partage != null) {
                partage.remplir(p, this);
            }
        }

        @Override
        protected boolean tryLoadLootTable(CompoundTag t) {
            return partage.lire(t);
        }

        @Override
        protected boolean trySaveLootTable(CompoundTag t) {
            return partage.ecrire(t);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            objets = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            if (!tryLoadLootTable(t)) {
                ContainerHelper.loadAllItems(t, objets);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            if (!trySaveLootTable(t)) {
                ContainerHelper.saveAllItems(t, objets);
            }
        }

        private static MenuType<?> menu(int r) {
            return r == 1 ? MenuType.GENERIC_9x1 : r == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x3;
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new ChestMenu(menu(rangs), id, inv, partage.actif() ? partage.part(inv.player) : this, rangs);
        }

        @Override
        public void startOpen(Player p) {
            bruit(p, SoundEvents.BARREL_OPEN);
        }

        @Override
        public void stopOpen(Player p) {
            bruit(p, SoundEvents.BARREL_CLOSE);
        }

        private void bruit(Player p, SoundEvent s) {
            if (level != null && !level.isClientSide && !p.isSpectator()) {
                level.playSound(null, worldPosition, s, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
            }
        }
    }
}
