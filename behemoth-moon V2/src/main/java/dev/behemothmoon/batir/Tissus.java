package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumMap;
import java.util.Map;

/** v2.50.0 - what is made of cloth: awnings and drying cloths of the Vale, tent canvas and silk of the Legion. */
public final class Tissus {
    private Tissus() {
    }

    /** A box seen by who faces the block, its back at z = 0 when it looks south. */
    public static VoxelShape boite(Direction d, double x, double y, double z, double X, double Y, double Z) {
        return switch (d) {
            case NORTH -> Block.box(16 - X, y, 16 - Z, 16 - x, Y, 16 - z);
            case WEST -> Block.box(16 - Z, y, x, 16 - z, Y, X);
            case EAST -> Block.box(z, y, 16 - X, Z, Y, 16 - x);
            default -> Block.box(x, y, z, X, Y, Z);
        };
    }

    public static Map<Direction, VoxelShape> partout(java.util.function.Function<Direction, VoxelShape> f) {
        Map<Direction, VoxelShape> m = new EnumMap<>(Direction.class);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            m.put(d, f.apply(d));
        }
        return m;
    }

    /** Soft underfoot: no one is hurt by falling on it. */
    private static void tomber(Level l, BlockState s, BlockPos p, Entity e) {
        e.causeFallDamage(0, 0, l.damageSources().fall());
    }

    private static class Sens extends HorizontalDirectionalBlock {
        final Map<Direction, VoxelShape> formes;

        Sens(Properties p, Map<Direction, VoxelShape> f) {
            super(p);
            formes = f;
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
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return formes.get(s.getValue(FACING));
        }
    }

    public enum Teinte implements StringRepresentable {
        ILUN, MIEL, JADE, VIOLET, ECRU;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Teinte> TOILE = EnumProperty.create("couleur", Teinte.class, Teinte.ILUN, Teinte.MIEL, Teinte.JADE, Teinte.VIOLET);
    public static final EnumProperty<Teinte> ETOFFE = EnumProperty.create("couleur", Teinte.class);

    /** A bare hand turns it to its next colour. */
    private static InteractionResult teindre(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, EnumProperty<Teinte> q) {
        if (!j.getItemInHand(h).isEmpty() || !j.mayBuild()) {
            return InteractionResult.PASS;
        }
        l.setBlock(p, s.cycle(q), 3);
        l.playSound(j, p, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    /** An awning, hung on the wall behind it. */
    public static final class Auvent extends Sens {
        public Auvent(Properties p) {
            super(p, partout(d -> Shapes.or(boite(d, 0, 11, 0, 16, 15, 6), boite(d, 0, 8, 6, 16, 12, 11), boite(d, 0, 5, 11, 16, 9, 16))));
            registerDefaultState(defaultBlockState().setValue(TOILE, Teinte.ILUN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, TOILE);
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            return teindre(s, l, p, j, h, TOILE);
        }

        @Override
        public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float d) {
            tomber(l, s, p, e);
        }
    }

    public enum Partie implements StringRepresentable {
        HAUT, MILIEU, BAS;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** A length of cloth that dries: as long as one likes, from the beam down. */
    public static final class Etoffe extends Sens {
        public static final EnumProperty<Partie> PARTIE = EnumProperty.create("partie", Partie.class);

        public Etoffe(Properties p) {
            super(p, partout(d -> boite(d, 0, 0, 6.5, 16, 16, 9.5)));
            registerDefaultState(defaultBlockState().setValue(ETOFFE, Teinte.ILUN).setValue(PARTIE, Partie.HAUT));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, ETOFFE, PARTIE);
        }

        private BlockState partie(BlockState s, BlockGetter l, BlockPos p) {
            boolean dessus = l.getBlockState(p.above()).is(this), dessous = l.getBlockState(p.below()).is(this);
            return s.setValue(PARTIE, !dessus ? Partie.HAUT : dessous ? Partie.MILIEU : Partie.BAS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = super.getStateForPlacement(c), haut = c.getLevel().getBlockState(c.getClickedPos().above());
            return partie(haut.is(this) ? s.setValue(FACING, haut.getValue(FACING)).setValue(ETOFFE, haut.getValue(ETOFFE)) : s, c.getLevel(), c.getClickedPos());
        }

        @Override
        public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos q) {
            return d.getAxis().isVertical() ? partie(s, l, p) : s;
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            return teindre(s, l, p, j, h, ETOFFE);
        }
    }

    /** The Legion's tent canvas: high at its back, sloping to its front; a scarlet drape closes the triangle at the end of a tent. */
    public static final class Pente extends Sens {
        public static final BooleanProperty PIGNON = BooleanProperty.create("pignon");

        public Pente(Properties p) {
            super(p, partout(d -> Shapes.or(boite(d, 0, 9, 0, 16, 16, 4), boite(d, 0, 5, 4, 16, 12, 8), boite(d, 0, 1, 8, 16, 8, 12), boite(d, 0, 0, 12, 16, 4, 16))));
            registerDefaultState(defaultBlockState().setValue(PIGNON, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, PIGNON);
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            ItemStack i = j.getItemInHand(h);
            if (s.getValue(PIGNON) || !i.is(ForgeRegistries.ITEMS.getValue(dev.behemothmoon.BehemothMoon.id("legion_laize"))) || !j.mayBuild()) {
                return InteractionResult.PASS;
            }
            if (!l.isClientSide) {
                l.setBlock(p, s.setValue(PIGNON, true), 3);
                if (!j.getAbilities().instabuild) {
                    i.shrink(1);
                }
            }
            l.playSound(j, p, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }

        @Override
        public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float d) {
            tomber(l, s, p, e);
        }
    }

    /** The silk of Ysmera's mages. */
    public static final class Soie extends Block {
        public Soie(Properties p) {
            super(p);
        }

        @Override
        public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float d) {
            tomber(l, s, p, e);
        }
    }
}
