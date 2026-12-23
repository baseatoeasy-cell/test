package dev.behemothmoon.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Khar'Zuul in stone: four blocks by four on the ground, eight high, set in one gesture and taken back in one.
 * Each block keeps its place in the statue (X, Y, Z, seen from its front); the drawing is carried by the column 1, 1.
 */
public final class StatueBlock extends Block {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty X = IntegerProperty.create("x", 0, 3), Y = IntegerProperty.create("y", 0, 7), Z = IntegerProperty.create("z", 0, 3);
    /** What is stone in each block, by eighths (tools: anim16/statue.py). */
    private static final String MASQUE = "ffffffffffffffffffffffffffffffff33333333b373b3733b373b373333333300000000a050a0500a050a050000000000000000a0f0e0502a0d0a05000000000000000020feff90421f0f090400000000cce404eaffffef1dcfcf060100040020f3f351bfffff33033f370100000100000010000033b3000007010000000000";
    private static final VoxelShape[][] FORMES = new VoxelShape[4][128];
    private static boolean tout;

    public StatueBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(X, 1).setValue(Y, 0).setValue(Z, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, X, Y, Z);
    }

    private static int masque(int x, int y, int z) {
        int i = 2 * (y * 16 + z * 4 + x);
        return Integer.parseInt(MASQUE.substring(i, i + 2), 16);
    }

    private static boolean plein(int x, int y, int z) {
        return x == 1 && z == 1 || masque(x, y, z) != 0;
    }

    /** From the statue's own columns to the world's, around its middle. */
    private static BlockPos vers(BlockPos coin, Direction f, int x, int y, int z) {
        int a = 2 * x - 3, b = 2 * z - 3;
        for (int i = f.get2DDataValue(); i > 0; i--) {
            int t = a;
            a = -b;
            b = t;
        }
        return coin.offset((a + 3) / 2, y, (b + 3) / 2);
    }

    /** The lowest corner (west, north) of the sixteen columns. */
    private static BlockPos coin(BlockPos p, BlockState s) {
        return p.subtract(vers(BlockPos.ZERO, s.getValue(FACING), s.getValue(X), s.getValue(Y), s.getValue(Z)));
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        int r = s.getValue(FACING).get2DDataValue(), k = s.getValue(Y) * 16 + s.getValue(Z) * 4 + s.getValue(X);
        VoxelShape v = FORMES[r][k];
        if (v == null) {
            v = Shapes.empty();
            int m = masque(s.getValue(X), s.getValue(Y), s.getValue(Z));
            for (int i = 0; i < 8; i++) {
                if ((m >> i & 1) != 0) {
                    int a = 2 * (i & 1) - 1, b = 2 * (i >> 2 & 1) - 1, y = i >> 1 & 1;
                    for (int j = r; j > 0; j--) {
                        int t = a;
                        a = -b;
                        b = t;
                    }
                    double x0 = (a + 1) / 4.0, y0 = y / 2.0, z0 = (b + 1) / 4.0;
                    v = Shapes.or(v, Shapes.box(x0, y0, z0, x0 + 0.5, y0 + 0.5, z0 + 0.5));
                }
            }
            FORMES[r][k] = v = v.optimize();
        }
        return v;
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return s.getValue(X) == 1 && s.getValue(Z) == 1 ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) {
        return 1.0F;
    }

    @Override
    public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    /** Touched: it remembers him, and asks (kharzuul.Revanche). */
    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, net.minecraft.world.InteractionHand h, net.minecraft.world.phys.BlockHitResult hit) {
        if (h != net.minecraft.world.InteractionHand.MAIN_HAND || j.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (j instanceof ServerPlayer x) {
            dev.behemothmoon.kharzuul.Revanche.demander(x, p);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    /** All its blocks, from its lowest corner (west, north): for whoever builds a place around one. */
    public static java.util.Map<BlockPos, BlockState> entiere(Block statue, Direction f) {
        java.util.Map<BlockPos, BlockState> m = new java.util.HashMap<>();
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 4; x++) {
                for (int z = 0; z < 4; z++) {
                    if (plein(x, y, z)) {
                        m.put(vers(BlockPos.ZERO, f, x, y, z), statue.defaultBlockState().setValue(FACING, f).setValue(X, x).setValue(Y, y).setValue(Z, z));
                    }
                }
            }
        }
        return m;
    }

    /** One block taken away: the whole statue comes with it (only the first one drops). */
    @Override
    public void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean moving) {
        super.onRemove(s, l, p, n, moving);
        if (tout || l.isClientSide || n.is(this)) {
            return;
        }
        tout = true;
        try {
            BlockPos c = coin(p, s);
            Direction f = s.getValue(FACING);
            for (int y = 7; y >= 0; y--) {
                for (int x = 0; x < 4; x++) {
                    for (int z = 0; z < 4; z++) {
                        BlockPos q = vers(c, f, x, y, z);
                        BlockState t = l.getBlockState(q);
                        if (t.is(this) && t.getValue(FACING) == f && t.getValue(X) == x && t.getValue(Y) == y && t.getValue(Z) == z) {
                            if ((x + y + z) % 3 == 0) {
                                l.levelEvent(2001, q, Block.getId(t));
                            }
                            l.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
                        }
                    }
                }
            }
        } finally {
            tout = false;
        }
    }

    // ------------------------------------------------------------------ the item

    public static final class Objet extends BlockItem {

        public Objet(Block b, Properties p) {
            super(b, p);
        }

        /** The block pointed at is in the middle of its front; the statue stands behind, turned to whoever sets it. */
        @Override
        public InteractionResult place(BlockPlaceContext c) {
            if (!c.canPlace()) {
                return InteractionResult.FAIL;
            }
            Level l = c.getLevel();
            Direction f = c.getHorizontalDirection().getOpposite();
            Vec3 h = c.getClickLocation().subtract(Vec3.atLowerCornerOf(c.getClickedPos()));
            Direction g = f.getCounterClockWise(); // (its left)
            double cote = (h.x - 0.5) * g.getStepX() + (h.z - 0.5) * g.getStepZ();
            BlockPos coin = c.getClickedPos().subtract(vers(BlockPos.ZERO, f, cote > 0 ? 1 : 2, 0, 3));
            Player j = c.getPlayer();
            BlockState s = getBlock().defaultBlockState().setValue(FACING, f);
            for (int passe = 0; passe < 2; passe++) {
                for (int y = 0; y < 8; y++) {
                    for (int x = 0; x < 4; x++) {
                        for (int z = 0; z < 4; z++) {
                            if (!plein(x, y, z)) {
                                continue;
                            }
                            BlockPos q = vers(coin, f, x, y, z);
                            BlockState t = s.setValue(X, x).setValue(Y, y).setValue(Z, z);
                            if (passe == 1) {
                                l.setBlock(q, t, 3);
                            } else if (l.isOutsideBuildHeight(q) || !l.getBlockState(q).canBeReplaced() || !l.getWorldBorder().isWithinBounds(q)
                                    || !l.isUnobstructed(t, q, j == null ? CollisionContext.empty() : CollisionContext.of(j))) {
                                if (j != null && !l.isClientSide) {
                                    j.displayClientMessage(Component.translatable("block.behemothmoon.statue_de_khar_zuul.place").withStyle(ChatFormatting.RED), true);
                                }
                                return InteractionResult.FAIL;
                            }
                        }
                    }
                }
            }
            BlockPos p = c.getClickedPos();
            l.playSound(j, p, SoundEvents.DEEPSLATE_PLACE, SoundSource.BLOCKS, 1.4F, 0.6F);
            l.playSound(j, p, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 0.5F);
            if (j == null || !j.getAbilities().instabuild) {
                c.getItemInHand().shrink(1);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("block.behemothmoon.statue_de_khar_zuul.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            t.add(Component.translatable("block.behemothmoon.statue_de_khar_zuul.hint2").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** What he leaves where his door has closed: one for each player who was there, at least one. */
    public static int tomber(ServerLevel w, Vec3 ou, ItemStack objet) {
        int n = 0;
        for (ServerPlayer p : w.players()) {
            n += p.position().distanceToSqr(ou) < 80 * 80 && !p.isSpectator() && !p.isCreative() ? 1 : 0;
        }
        n = Math.max(1, n);
        for (int i = 0; i < n; i++) {
            ItemEntity e = new ItemEntity(w, ou.x, ou.y + 0.6, ou.z, objet.copy());
            e.setDeltaMovement((w.random.nextDouble() - 0.5) * 0.12, 0.30, (w.random.nextDouble() - 0.5) * 0.12);
            e.setGlowingTag(true);
            e.setUnlimitedLifetime();
            e.setDefaultPickUpDelay();
            w.addFreshEntity(e);
        }
        w.playSound(null, ou.x, ou.y, ou.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        return n;
    }
}
