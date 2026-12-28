package dev.behemothmoon.fusion;

import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.vesh.LuneVesh;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v2.45.0 - the hearth of Vesh: it burns what fell from Vesh and from the scarlet lands, and makes of it the energy every machine of the
 * pack drinks (Forge's own: Mekanism, Applied Energistics, Powah, Draconic Evolution...). It feeds what touches it by itself. Full, it keeps
 * its fuel; and while a moon of Vesh is up, it burns twice as hot.
 */
public final class Foyer {

    /** What a fuel gives each tick, and for how many ticks. */
    public record Feu(int parTick, int duree) {
    }

    public static final int PLEIN = 1_000_000_000;
    private static final Map<String, Feu> FEUX = new LinkedHashMap<>();

    static {
        FEUX.put("lunar_coal", new Feu(4_000, 800));
        FEUX.put("lunar_coal_block", new Feu(4_000, 8_000));
        FEUX.put("ecaille_de_vesh", new Feu(15_000, 1_200));
        FEUX.put("braise_de_vesh", new Feu(60_000, 4_800));
        FEUX.put("coeur_de_lava_golem", new Feu(120_000, 6_000));
    }

    private Foyer() {
    }

    public static Map<String, Feu> feux() {
        return FEUX;
    }

    @Nullable
    public static Feu feu(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        }
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        return id == null || !id.getNamespace().equals("behemothmoon") ? null : FEUX.get(id.getPath());
    }

    public static final class Bloc extends BaseEntityBlock {
        private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 13, 16);

        Bloc(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(BlockStateProperties.LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HorizontalDirectionalBlock.FACING, BlockStateProperties.LIT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return FORME;
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
            return new Ame(p, s);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide ? null : createTickerHelper(t, Fusions.FOYER_BE.get(), (w, p, q, be) -> be.tick());
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            if (!l.isClientSide && l.getBlockEntity(p) instanceof Ame a) {
                NetworkHooks.openScreen((ServerPlayer) j, a, p);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable net.minecraft.world.entity.LivingEntity e, ItemStack i) {
            if (e instanceof ServerPlayer j && l.getBlockEntity(p) instanceof Ame a) {
                a.maitre = j.getUUID();
            }
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean m) {
            if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof Ame a) {
                Containers.dropContents(l, p, a.boite);
            }
            super.onRemove(s, l, p, n, m);
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean hasAnalogOutputSignal(BlockState s) {
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
            return l.getBlockEntity(p) instanceof Ame a ? (int) (15L * a.reserve / PLEIN) : 0;
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (!s.getValue(BlockStateProperties.LIT)) {
                return;
            }
            if (r.nextInt(8) == 0) {
                l.playLocalSound(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 0.6F, false);
            }
            for (int i = 0; i < 2; i++) {
                l.addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1, 0.25F + r.nextFloat() * 0.3F, 0.65F), 0.9F), p.getX() + 0.25 + r.nextDouble() * 0.5, p.getY() + 0.9 + r.nextDouble() * 0.6,
                        p.getZ() + 0.25 + r.nextDouble() * 0.5, 0, 0.06, 0);
            }
            if (r.nextInt(6) == 0) {
                l.addParticle(ParticleTypes.LAVA, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 0, 0, 0);
            }
        }
    }

    public static final class Ame extends BlockEntity implements MenuProvider {
        final SimpleContainer boite = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                Ame.this.setChanged();
            }

            @Override
            public boolean canPlaceItem(int i, ItemStack s) {
                return feu(s) != null;
            }
        };
        int reserve, reste, total, debit;
        boolean double_;
        java.util.UUID maitre;
        private final LazyOptional<IItemHandler> cases = LazyOptional.of(() -> new InvWrapper(boite));
        private final LazyOptional<IEnergyStorage> force = LazyOptional.of(() -> new IEnergyStorage() {
            @Override
            public int receiveEnergy(int n, boolean faux) {
                return 0;
            }

            @Override
            public int extractEnergy(int n, boolean faux) {
                int k = Math.max(0, Math.min(n, reserve));
                if (!faux && k > 0) {
                    reserve -= k;
                    setChanged();
                }
                return k;
            }

            @Override
            public int getEnergyStored() {
                return reserve;
            }

            @Override
            public int getMaxEnergyStored() {
                return PLEIN;
            }

            @Override
            public boolean canExtract() {
                return true;
            }

            @Override
            public boolean canReceive() {
                return false;
            }
        });
        /** Shorts travel to the screen: each number in two halves. */
        private final ContainerData chiffres = new ContainerData() {
            @Override
            public int get(int i) {
                int v = switch (i / 2) {
                    case 0 -> reserve;
                    case 1 -> reste;
                    case 2 -> total;
                    case 3 -> reste > 0 ? debit * (double_ ? 2 : 1) : 0;
                    default -> double_ ? 1 : 0;
                };
                return i % 2 == 0 ? v & 0xFFFF : v >>> 16;
            }

            @Override
            public void set(int i, int v) {
            }

            @Override
            public int getCount() {
                return 10;
            }
        };

        public Ame(BlockPos p, BlockState s) {
            super(Fusions.FOYER_BE.get(), p, s);
        }

        void tick() {
            double_ = LuneVesh.levee(level);
            if (reste <= 0 && reserve < PLEIN) {
                Feu f = feu(boite.getItem(0));
                if (f != null) {
                    boite.getItem(0).shrink(1);
                    boite.setChanged();
                    reste = total = f.duree;
                    debit = f.parTick;
                    if (maitre != null && level.getPlayerByUUID(maitre) instanceof ServerPlayer p) {
                        ModTriggers.award(p, "foyer");
                    }
                }
            }
            if (reste > 0) {
                int k = debit * (double_ ? 2 : 1);
                if (reserve <= PLEIN - k) { // (full, the fuel waits)
                    reserve += k;
                    reste--;
                    setChanged();
                }
            }
            if (reserve > 0) {
                for (Direction d : Direction.values()) {
                    BlockEntity b = reserve <= 0 || !level.isLoaded(worldPosition.relative(d)) ? null : level.getBlockEntity(worldPosition.relative(d));
                    if (b != null && !(b instanceof Ame)) {
                        b.getCapability(ForgeCapabilities.ENERGY, d.getOpposite()).ifPresent(e -> {
                            if (e.canReceive()) {
                                int k = e.receiveEnergy(reserve, false);
                                if (k > 0) {
                                    reserve = Math.max(0, reserve - k);
                                    setChanged();
                                }
                            }
                        });
                    }
                }
            }
            boolean feu = reste > 0;
            if (feu != getBlockState().getValue(BlockStateProperties.LIT)) {
                level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.LIT, feu), 3);
                level.playSound(null, worldPosition, feu ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.6F);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.put("Feu", boite.getItem(0).save(new CompoundTag()));
            t.putInt("Reserve", reserve);
            t.putInt("Reste", reste);
            t.putInt("Total", total);
            t.putInt("Debit", debit);
            if (maitre != null) {
                t.putUUID("Maitre", maitre);
            }
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            boite.setItem(0, ItemStack.of(t.getCompound("Feu")));
            reserve = Mth.clamp(t.getInt("Reserve"), 0, PLEIN);
            reste = t.getInt("Reste");
            total = t.getInt("Total");
            debit = t.getInt("Debit");
            maitre = t.hasUUID("Maitre") ? t.getUUID("Maitre") : null;
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> c, @Nullable Direction d) {
            return c == ForgeCapabilities.ENERGY ? force.cast() : c == ForgeCapabilities.ITEM_HANDLER ? cases.cast() : super.getCapability(c, d);
        }

        @Override
        public void invalidateCaps() {
            super.invalidateCaps();
            force.invalidate();
            cases.invalidate();
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("block.behemothmoon.foyer_de_vesh");
        }

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
            return new Menu(id, inv, boite, chiffres, this);
        }
    }

    public static final class Menu extends AbstractContainerMenu {
        private final Container boite;
        private final ContainerData d;
        private final Ame ame;

        public Menu(int id, Inventory inv) {
            this(id, inv, new SimpleContainer(1), new SimpleContainerData(10), null);
        }

        Menu(int id, Inventory inv, Container boite, ContainerData d, Ame ame) {
            super(Fusions.FOYER_MENU.get(), id);
            this.boite = boite;
            this.d = d;
            this.ame = ame;
            addSlot(new Slot(boite, 0, 26, 47) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return feu(s) != null;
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
            addDataSlots(d);
        }

        private int lire(int i) {
            return d.get(i * 2) & 0xFFFF | d.get(i * 2 + 1) << 16;
        }

        public int reserve() {
            return lire(0);
        }

        public int reste() {
            return lire(1);
        }

        public int total() {
            return lire(2);
        }

        public int debit() {
            return lire(3);
        }

        public boolean vesh() {
            return lire(4) != 0;
        }

        @Override
        public ItemStack quickMoveStack(Player p, int i) {
            Slot s = slots.get(i);
            if (!s.hasItem()) {
                return ItemStack.EMPTY;
            }
            ItemStack a = s.getItem(), b = a.copy();
            if (i == 0 ? !moveItemStackTo(a, 1, slots.size(), true) : feu(a) == null || !moveItemStackTo(a, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
            if (a.isEmpty()) {
                s.set(ItemStack.EMPTY);
            } else {
                s.setChanged();
            }
            return b;
        }

        @Override
        public boolean stillValid(Player p) {
            return ame == null || !ame.isRemoved() && p.distanceToSqr(ame.getBlockPos().getCenter()) < 64;
        }
    }

    /** Its item: what it does, in two lines. */
    public static final class Piece extends net.minecraft.world.item.BlockItem {
        Piece(Block b) {
            super(b, new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.RARE));
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, java.util.List<Component> t, net.minecraft.world.item.TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.foyer.a").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
            t.add(Component.translatable("behemothmoon.foyer.b").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
