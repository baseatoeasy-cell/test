package dev.behemothmoon.batir;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.LegionBrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** v2.51.0 - Ysmera's thread: stretched across a way, it cuts who goes through it (half a heart, and a slow), unless he is of the Legion; a signal too. */
public final class Fil extends Block {
    public enum Forme implements StringRepresentable {
        X, Z, Y, XZ, ZX, NOEUD, MONTE_NORD, MONTE_EST, MONTE_SUD, MONTE_OUEST;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        Forme suivante() {
            return switch (this) { // (a quarter turn to the right)
                case X -> Z;
                case Z -> X;
                case XZ -> ZX;
                case ZX -> XZ;
                case MONTE_NORD -> MONTE_EST;
                case MONTE_EST -> MONTE_SUD;
                case MONTE_SUD -> MONTE_OUEST;
                case MONTE_OUEST -> MONTE_NORD;
                default -> this;
            };
        }
    }

    public static final EnumProperty<Forme> FORME = EnumProperty.create("forme", Forme.class);
    /** A strand that goes up or down to the silk or the thread there. */
    public static final BooleanProperty HAUT = BooleanProperty.create("haut"), BAS = BooleanProperty.create("bas");
    /** (Not drawn: who cut it gave a signal.) */
    public static final BooleanProperty TENDU = BlockStateProperties.POWERED;
    private static final Map<Forme, VoxelShape> FORMES = new java.util.EnumMap<>(Map.of(Forme.X, box(0, 5, 5, 16, 11, 11), Forme.Z, box(5, 5, 0, 11, 11, 16), Forme.Y, box(5, 0, 5, 11, 16, 11)));
    private static final VoxelShape LARGE = box(1, 3, 1, 15, 13, 15);

    public Fil(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FORME, Forme.X).setValue(HAUT, false).setValue(BAS, false).setValue(TENDU, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FORME, HAUT, BAS, TENDU);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORMES.getOrDefault(s.getValue(FORME), LARGE);
    }

    private static boolean tient(BlockState s) {
        return s.getBlock() instanceof Fil || s.getBlock() instanceof Tissus.Soie;
    }

    private static BlockState brins(BlockState s, BlockGetter l, BlockPos p) {
        boolean y = s.getValue(FORME) == Forme.Y;
        return s.setValue(HAUT, !y && tient(l.getBlockState(p.above()))).setValue(BAS, !y && tient(l.getBlockState(p.below())));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        Forme o;
        if (f.getAxis().isVertical() && c.isSecondaryUseActive()) {
            o = Forme.Y;
        } else {
            float a = Math.floorMod(Math.round(c.getRotation() / 45.0F), 4); // (south, south-west, west, north-west)
            o = f.getAxis().isHorizontal() ? f.getAxis() == Direction.Axis.X ? Forme.X : Forme.Z : a == 0 ? Forme.Z : a == 2 ? Forme.X : a == 1 ? Forme.ZX : Forme.XZ;
        }
        return brins(defaultBlockState().setValue(FORME, o), c.getLevel(), c.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos q) {
        return d.getAxis().isVertical() ? brins(s, l, p) : s;
    }

    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
        if (!j.getItemInHand(h).isEmpty() || !j.mayBuild()) {
            return InteractionResult.PASS;
        }
        l.setBlock(p, brins(s.cycle(FORME), l, p), 3);
        l.playSound(j, p, SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 0.5F, 1.4F);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
        if (l.isClientSide || !(e instanceof LivingEntity v) || e instanceof BehemoonCreature m && LegionBrain.legion(m) || !v.isAlive() || v.isSpectator()) {
            return;
        }
        if (v.invulnerableTime <= 10) {
            v.hurt(l.damageSources().cactus(), 1.0F);
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
        if (!s.getValue(TENDU)) {
            signal((ServerLevel) l, p, s);
        }
    }

    private void signal(ServerLevel l, BlockPos p, BlockState s) {
        l.setBlock(p, s.setValue(TENDU, true), 3);
        l.playSound(null, p, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.5F, 0.7F);
        l.scheduleTick(p, this, 20);
    }

    @Override
    public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        if (s.getValue(TENDU)) {
            l.setBlock(p, s.setValue(TENDU, false), 3);
        }
    }

    @Override
    public boolean isSignalSource(BlockState s) {
        return true;
    }

    @Override
    public int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) {
        return s.getValue(TENDU) ? 15 : 0;
    }

    /** Cut without shears, it snaps: the blocks around it feel it. */
    @Override
    public void playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) {
        if (l instanceof ServerLevel w && !j.getMainHandItem().is(Items.SHEARS) && !s.getValue(TENDU)) {
            w.setBlock(p, s.setValue(TENDU, true), 3);
            w.playSound(null, p, SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 0.5F, 0.8F);
        }
        super.playerWillDestroy(l, p, s, j);
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        Forme f = s.getValue(FORME);
        for (int i = 0; i < r.ordinal(); i++) {
            f = f.suivante();
        }
        return s.setValue(FORME, f);
    }

    @Override
    public boolean isPathfindable(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.level.pathfinder.PathComputationType t) {
        return true;
    }
}
