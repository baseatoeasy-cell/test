package dev.behemothmoon.aelthir;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.*;

/** Inscription depuis le constructeur du mod existant, sur les deux distributions. */
public final class MiroirAelthir extends HorizontalDirectionalBlock {
    private static final String MOD = "behemothmoon", ID = "miroir_aelthir";
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD);
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    private static final DeferredRegister<SoundEvent> SONS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD);
    public static final RegistryObject<MiroirAelthir> BLOC = BLOCS.register(ID, MiroirAelthir::new);
    public static final RegistryObject<Item> OBJET = OBJETS.register(ID, () -> new BlockItem(BLOC.get(), new Item.Properties()));
    static final RegistryObject<SoundEvent> EVEIL = son("eveil"), REPONSE = son("reponse"), SILENCE = son("silence");
    private static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape BAS = Shapes.or(box(0,0,2,16,4,14),box(0,4,4,16,16,12));
    private static final VoxelShape BAS_X = Shapes.or(box(2,0,0,14,4,16),box(4,4,0,12,16,16));
    private static final VoxelShape HAUT = Shapes.or(box(0,0,4,16,12,12),box(4,12,5,12,16,11));
    private static final VoxelShape HAUT_X = Shapes.or(box(4,0,0,12,12,16),box(5,12,4,11,16,12));
    private static SimpleChannel canal;

    private static RegistryObject<SoundEvent> son(String nom) {
        String k = ID + "." + nom;
        return SONS.register(k, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MOD, k)));
    }

    /**
     * v2.36.0 - whoever has a mirror may speak to Aelthir at once (Alexandre, 22/12: no command, a menu). What this player has
     * lived opens more questions: bit 0 already spoken, 1 the scout, 2 and 3 the two arms, 4 the Chief, 5 Thalven.
     */
    private static int vecu(ServerPlayer p) {
        var f = dev.behemothmoon.val.Causerie.faits(p);
        int m = f.getBoolean("aelthir") ? 1 : 0;
        if (f.getInt("eclaireuse") >= 3) m |= 2;
        String[] hauts = {"korvath", "ysmera", "chef_des_legions"};
        for (int i=0;i<3;i++) {
            var a = p.server.getAdvancements().getAdvancement(new ResourceLocation(MOD, hauts[i]));
            if (a != null && p.getAdvancements().getOrStartProgress(a).isDone()) m |= 4<<i;
        }
        if (f.getBoolean("thalven")) m |= 32;
        return m;
    }

    public static void register(IEventBus bus) {
        if (canal != null) throw new IllegalStateException("Miroir déjà inscrit");
        BLOCS.register(bus);
        OBJETS.register(bus);
        SONS.register(bus);
        bus.addListener(MiroirAelthir::onglet);
        canal = NetworkRegistry.newSimpleChannel(new ResourceLocation(MOD, ID),
                () -> "2", "2"::equals, "2"::equals);
        canal.registerMessage(0, Ouverture.class, Ouverture::ecrire, Ouverture::lire, Ouverture::recevoir,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        canal.registerMessage(1, Parler.class, (m,b) -> b.writeBlockPos(m.pos), b -> new Parler(b.readBlockPos()), Parler::recevoir,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    /** The player calls Aelthir: from then on they have met (the Keeper's page, the first words). */
    private record Parler(BlockPos pos) {
        static void recevoir(Parler m, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context c = context.get();
            c.enqueueWork(() -> {
                ServerPlayer p = c.getSender();
                if (p != null && p.distanceToSqr(m.pos.getCenter()) < 100 && p.level().isLoaded(m.pos) && p.level().getBlockState(m.pos).is(BLOC.get()))
                    dev.behemothmoon.val.Causerie.faits(p).putBoolean("aelthir", true);
            });
            c.setPacketHandled(true);
        }
    }
    static void parler(BlockPos pos) { canal.sendToServer(new Parler(pos)); }
    private static void onglet(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) e.accept(OBJET.get());
    }
    private record Ouverture(BlockPos pos, int vecu) {
        static void ecrire(Ouverture msg, FriendlyByteBuf b) {
            b.writeBlockPos(msg.pos);
            b.writeByte(msg.vecu);
        }
        static Ouverture lire(FriendlyByteBuf b) { return new Ouverture(b.readBlockPos(), b.readByte()); }
        static void recevoir(Ouverture m, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context c = context.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> MiroirEcran.ouvrir(m.pos, m.vecu)));
            c.setPacketHandled(true);
        }
    }

    private MiroirAelthir() {
        super(BlockBehaviour.Properties.of().strength(2.5F, 5F).sound(SoundType.AMETHYST)
              .noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(LIT) ? 10 : 3));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH)
                .setValue(HALF, DoubleBlockHalf.LOWER).setValue(LIT, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(FACING, HALF, LIT);
    }
    @Override public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos p, CollisionContext c) {
        boolean x = s.getValue(FACING).getAxis() == Direction.Axis.X;
        return s.getValue(HALF) == DoubleBlockHalf.LOWER ? (x ? BAS_X : BAS) : (x ? HAUT_X : HAUT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockPos p = c.getClickedPos();
        Level l = c.getLevel();
        if (l.isOutsideBuildHeight(p.above()) || !l.getBlockState(p.above()).canBeReplaced(c)
                || !l.getFluidState(p.above()).isEmpty() || !l.getFluidState(p).isEmpty()) return null;
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }
    @Override public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        if (s.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState b = l.getBlockState(p.below());
            return b.is(this) && b.getValue(HALF) == DoubleBlockHalf.LOWER;
        }
        return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP);
    }
    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity placer, ItemStack stack) {
        if (s.getValue(HALF) == DoubleBlockHalf.LOWER)
            l.setBlock(p.above(), s.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }
    @Override public BlockState updateShape(BlockState s, Direction dir, BlockState adj,
                                            LevelAccessor l, BlockPos p, BlockPos q) {
        boolean bas = s.getValue(HALF) == DoubleBlockHalf.LOWER;
        if (dir == (bas ? Direction.UP : Direction.DOWN)) {
            if (!adj.is(this) || adj.getValue(HALF) == s.getValue(HALF)) return Blocks.AIR.defaultBlockState();
            return s.setValue(FACING,adj.getValue(FACING)).setValue(LIT,adj.getValue(LIT));
        }
        if (bas && dir == Direction.DOWN && !canSurvive(s,l,p)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(s, dir, adj, l, p, q);
    }
    @Override public void playerWillDestroy(Level l, BlockPos p, BlockState s, Player player) {
        if (!l.isClientSide && player.isCreative() && s.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState b = l.getBlockState(p.below());
            if (b.is(this) && b.getValue(HALF) == DoubleBlockHalf.LOWER)
                l.setBlock(p.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        super.playerWillDestroy(l,p,s,player);
    }
    @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player player,
                                            InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (l instanceof ServerLevel monde && player instanceof ServerPlayer sp) {
            BlockPos bas = s.getValue(HALF) == DoubleBlockHalf.UPPER ? p.below() : p;
            BlockState b = monde.getBlockState(bas), h = monde.getBlockState(bas.above());
            if (!b.is(this) || !h.is(this) || b.getValue(HALF) != DoubleBlockHalf.LOWER
                    || h.getValue(HALF) != DoubleBlockHalf.UPPER || sp.isSpectator()) return InteractionResult.FAIL;
            if (!b.getValue(LIT)) {
                monde.setBlock(bas, b.setValue(LIT,true), Block.UPDATE_ALL);
                monde.scheduleTick(bas,this,120);
            }
            canal.send(PacketDistributor.PLAYER.with(() -> sp), new Ouverture(bas, vecu(sp)));
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        if (s.getValue(HALF) == DoubleBlockHalf.LOWER && s.getValue(LIT))
            l.setBlock(p, s.setValue(LIT,false), Block.UPDATE_ALL);
    }
}
