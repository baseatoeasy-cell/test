package dev.behemothmoon.alliances.create;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.alliances.FeuDeVesh;
import dev.behemothmoon.arsenal.Arsenal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * v2.49.0 - the Vesh Burner (Create): a fire over the blue one. Basins and boilers take it for a superheated burner; an Ember of Vesh keeps it an
 * hour, it counts twice as much as a blue fire under a boiler, and melts by itself, in the basin above, what no other fire can ({@link FeuDeVesh}).
 */
public final class Bruleur extends BaseEntityBlock {

    public static final int PAR_BRAISE = 72_000, PAR_ECAILLE = 6_000, MAX = 72_000 * 8;
    public static RegistryObject<Block> BLOC;
    public static RegistryObject<BlockEntityType<Foyer>> ENTITE;
    private static final VoxelShape FORME = Block.box(1, 0, 1, 15, 14, 15);

    private Bruleur() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(4, 1200).sound(SoundType.LODESTONE).requiresCorrectToolForDrops().noOcclusion()
                .lightLevel(s -> s.getValue(BlazeBurnerBlock.HEAT_LEVEL) == HeatLevel.NONE ? 0 : 15));
        registerDefaultState(stateDefinition.any().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE));
    }

    public static void enregistrer(IEventBus bus) {
        BLOC = Alliances.BLOCS.register("bruleur_de_vesh", Bruleur::new);
        Alliances.ITEMS.register("bruleur_de_vesh", () -> new BlockItem(BLOC.get(), new Item.Properties().fireResistant().rarity(Rarity.EPIC)) {
            @Override
            public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
                Alliances.lignes("bruleur_de_vesh", t, ChatFormatting.LIGHT_PURPLE);
            }
        });
        ENTITE = Alliances.ENTITES.register("bruleur_de_vesh", () -> BlockEntityType.Builder.of(Foyer::new, BLOC.get()).build(null));
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> BoilerHeater.REGISTRY.register(BLOC.get(),
                (l, at, s) -> s.getValue(BlazeBurnerBlock.HEAT_LEVEL) == HeatLevel.NONE ? BoilerHeater.NO_HEAT : 4)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BlazeBurnerBlock.HEAT_LEVEL);
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState s, BlockGetter w, BlockPos at, CollisionContext c) {
        return FORME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos at, BlockState s) {
        return new Foyer(at, s);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : createTickerHelper(t, ENTITE.get(), (w, at, st, f) -> f.brule((ServerLevel) w));
    }

    /** What this gives, in ticks. */
    static int feu(ItemStack s) {
        return s.is(Arsenal.objet("braise_de_vesh")) ? PAR_BRAISE : s.is(Arsenal.objet("ecaille_de_vesh")) ? PAR_ECAILLE : 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand h, BlockHitResult hit) {
        if (!(l.getBlockEntity(at) instanceof Foyer f)) {
            return InteractionResult.PASS;
        }
        ItemStack i = p.getItemInHand(h);
        if (!i.isEmpty() && feu(i) == 0) {
            return InteractionResult.PASS;
        }
        if (!l.isClientSide) {
            if (feu(i) > 0 && f.reste + feu(i) <= MAX) {
                f.nourrir(feu(i));
                if (!p.getAbilities().instabuild) {
                    i.shrink(1);
                }
                if (p instanceof ServerPlayer sp) {
                    ModTriggers.award(sp, "bruleur_allume");
                }
            }
            int m = f.reste / 1200;
            p.displayClientMessage((f.reste == 0 ? Component.translatable("behemothmoon.alliances.bruleur.vide") : Component.translatable("behemothmoon.alliances.bruleur.reste", m / 60, String.format("%02d", m % 60)))
                    .withStyle(f.reste == 0 ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE), true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
        if (s.getValue(BlazeBurnerBlock.HEAT_LEVEL) == HeatLevel.NONE) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            l.addParticle(r.nextBoolean() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.DRAGON_BREATH, at.getX() + 0.25 + r.nextDouble() * 0.5, at.getY() + 0.6 + r.nextDouble() * 0.4,
                    at.getZ() + 0.25 + r.nextDouble() * 0.5, 0, 0.03, 0);
        }
        if (r.nextInt(14) == 0) {
            l.playLocalSound(at, SoundEvents.BLAZE_BURN, SoundSource.BLOCKS, 0.5F, 0.6F, false);
        }
    }

    public static final class Foyer extends BlockEntity {
        public int reste;
        /** The melting under way: its recipe, how far. */
        private FeuDeVesh recette;
        public int fait;
        private final LazyOptional<IItemHandler> entree = LazyOptional.of(() -> new ItemStackHandler(1) {
            @Override
            public ItemStack insertItem(int slot, ItemStack s, boolean essai) {
                int f = feu(s);
                if (f == 0 || reste + f > MAX) {
                    return s;
                }
                if (!essai) {
                    nourrir(f);
                }
                ItemStack r = s.copy();
                r.shrink(1);
                return r;
            }
        });

        public Foyer(BlockPos at, BlockState s) {
            super(ENTITE.get(), at, s);
        }

        void nourrir(int t) {
            reste = Math.min(MAX, reste + t);
            setChanged();
            if (level != null) {
                if (getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL) == HeatLevel.NONE) {
                    level.setBlock(worldPosition, getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SEETHING), 3);
                    reveiller();
                }
                level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.8F, 0.6F);
            }
        }

        /** (Create's own burner tells the basin above that its heat has changed.) */
        private void reveiller() {
            BlockEntity b = level.getBlockEntity(worldPosition.above());
            if (b != null) {
                appel(b, "notifyChangeOfContents");
            }
        }

        void brule(ServerLevel w) {
            if (reste <= 0) {
                return;
            }
            if (--reste == 0) {
                w.setBlock(worldPosition, getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE), 3);
                w.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.8F);
                reveiller();
                setChanged();
                return;
            }
            if (reste % 200 == 0) {
                setChanged();
            }
            if (reste % 10 == 0) {
                fondre(w);
            }
        }

        private void fondre(ServerLevel w) {
            BlockEntity b = w.getBlockEntity(worldPosition.above());
            IItemHandler h = b == null || !b.getClass().getName().endsWith(".BasinBlockEntity") ? null : b.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
            if (h == null) {
                recette = null;
                fait = 0;
                return;
            }
            List<ItemStack> l = new ArrayList<>();
            for (int i = 0; i < Math.min(9, h.getSlots()); i++) { // (the nine that go in; the others come out)
                l.add(h.getStackInSlot(i));
            }
            FeuDeVesh r = recette != null && recette.prend(l) != null ? recette : w.getRecipeManager().getAllRecipesFor(Alliances.FEU.get()).stream().filter(x -> x.prend(l) != null)
                    .max(java.util.Comparator.comparingInt(x -> x.parts.size())).orElse(null);
            if (r != recette) {
                recette = r;
                fait = 0;
            }
            if (r == null) {
                return;
            }
            fait += 10;
            w.sendParticles(ParticleTypes.LAVA, worldPosition.getX() + 0.5, worldPosition.getY() + 1.7, worldPosition.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0);
            if (fait < r.temps) {
                return;
            }
            fait = 0;
            int[] n = r.prend(l);
            for (int i = 0; i < n.length; i++) {
                if (n[i] > 0) {
                    h.extractItem(i, n[i], false);
                }
            }
            ItemStack o = r.resultat.copy();
            if (!sortir(b, o)) {
                Block.popResource(w, worldPosition.above(2), o);
            }
            appel(b, "notifyChangeOfContents");
            w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 1.8, worldPosition.getZ() + 0.5, 24, 0.25, 0.15, 0.25, 0.04);
            w.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.4F);
        }

        /** Into what the basin gives back, by its own way. */
        private static boolean sortir(BlockEntity b, ItemStack o) {
            try {
                Method m = b.getClass().getMethod("acceptOutputs", List.class, List.class, boolean.class);
                return Boolean.TRUE.equals(m.invoke(b, List.of(o), new ArrayList<FluidStack>(), true)) && Boolean.TRUE.equals(m.invoke(b, List.of(o), new ArrayList<FluidStack>(), false));
            } catch (ReflectiveOperationException | RuntimeException e) {
                BehemothMoon.LOGGER.warn("[Behemoon] the basin took nothing back: {}", e.toString());
                return false;
            }
        }

        private static void appel(BlockEntity b, String m) {
            try {
                b.getClass().getMethod(m).invoke(b);
            } catch (ReflectiveOperationException | RuntimeException e) {
                // (not a basin)
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.putInt("Reste", reste);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            reste = t.getInt("Reste");
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> c, @Nullable Direction d) {
            return c == ForgeCapabilities.ITEM_HANDLER && d != Direction.UP ? entree.cast() : super.getCapability(c, d);
        }

        @Override
        public void invalidateCaps() {
            super.invalidateCaps();
            entree.invalidate();
        }
    }
}
