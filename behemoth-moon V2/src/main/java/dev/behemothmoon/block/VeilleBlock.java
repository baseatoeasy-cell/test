package dev.behemothmoon.block;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.Veilleur;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * v2.36.0 - the vigil stones (Alexandre, 22/12: "ils veillent chez eux"). Set in the floor of a building, a stone keeps its
 * boss asleep on it: Korvath on one knee behind his hammer, Ysmera in her cocoon of blood, the Chief on his sword. Whoever
 * enters the circle wakes it. Once it has fallen the stone goes out for seven days, or until a block of sanguinite is burnt
 * on it. The Lord of the Legions never wakes by himself (v2.38.0): one speaks to him, and he fights only those who have beaten
 * Thalven, Korvath and Ysmera (creature/ChefDesLegions).
 */
public final class VeilleBlock extends BaseEntityBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Seven days. */
    private static final long REST = 7 * 24000L;

    /** The boss that sleeps on it. */
    public final String boss;

    public VeilleBlock(String boss, Properties p) {
        super(p);
        this.boss = boss;
        registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LIT, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        // (the boss looks at whoever sets the stone)
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new Entite(p, s);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : createTickerHelper(t, ModBlocks.VEILLE.get(), Entite::tick);
    }

    @Override
    public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState s, net.minecraft.world.level.block.Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        if (s.getValue(LIT) && r.nextInt(3) == 0) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.3 + r.nextDouble() * 1.6;
            l.addParticle(new DustParticleOptions(boss.equals("thalven") ? new Vector3f(0.70F, 0.36F, 1.0F) : new Vector3f(0.95F, 0.22F, 0.12F), 0.8F), p.getX() + 0.5 + Math.cos(a) * d, p.getY() + 1.05, p.getZ() + 0.5 + Math.sin(a) * d, 0, 0.03, 0);
        }
    }

    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean fuel = held.is(dev.behemothmoon.registry.MoonSets.SANGUINITE_BLOCK.get().asItem());
        if (s.getValue(LIT) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (l.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (boss.equals("thalven")) {
            player.displayClientMessage(Component.translatable("behemothmoon.veille.libre"), true); // (he is free: nothing sleeps here any more)
            return InteractionResult.CONSUME;
        }
        if (!fuel) {
            player.displayClientMessage(Component.translatable("behemothmoon.veille.eteinte"), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        light(l, p, s);
        return InteractionResult.CONSUME;
    }

    private static void light(Level l, BlockPos p, BlockState s) {
        l.setBlockAndUpdate(p, s.setValue(LIT, true));
        l.playSound(null, p, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.6F);
        if (l instanceof ServerLevel w) {
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 40, 0.5, 0.1, 0.5, 0.03);
        }
        if (l.getBlockEntity(p) instanceof Entite e) {
            e.sleeper = null;
            e.wait = 0;
        }
    }

    /** Its boss has been beaten: the stone goes out. */
    public static void fallen(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        if (s.getBlock() instanceof VeilleBlock) {
            l.setBlockAndUpdate(p, s.setValue(LIT, false));
            if (l.getBlockEntity(p) instanceof Entite e) {
                e.sleeper = null;
                e.out = l.getGameTime();
                e.setChanged();
            }
        }
    }

    /** Whom the Lord of the Legions waits for (v2.37.0, Alexandre: Thalven too must have been freed). */
    private static final String[] AVANT = {"thalven", "korvath", "ysmera"};

    /** Those this player has not beaten yet, among the three (their advancements), in the order of the way. */
    public static java.util.List<String> reste(ServerPlayer p) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String k : AVANT) {
            var a = p.server.getAdvancements().getAdvancement(BehemothMoon.id(k));
            if (a == null || !p.getAdvancements().getOrStartProgress(a).isDone()) {
                out.add(k);
            }
        }
        return out;
    }

    /** Has this player freed Thalven and beaten both arms of the Legion? */
    public static boolean worthy(ServerPlayer p) {
        return reste(p).isEmpty();
    }

    /** Whom this player still has to beat, by name (v2.38.0: the Lord himself says it, he is always on his stone). */
    public static Component noms(ServerPlayer p) {
        net.minecraft.network.chat.MutableComponent who = Component.empty();
        var left = reste(p);
        for (int i = 0; i < left.size(); i++) {
            who.append(i == 0 ? "" : ", ").append(Component.translatable("dialogue.behemothmoon." + left.get(i) + ".nom"));
        }
        return who;
    }

    /** The victory is everyone's who fought near: its advancement for all of them, not for the last blow alone. */
    public static void victory(LivingEntity boss, String advancement) {
        if (boss.level() instanceof ServerLevel w) {
            var a = w.getServer().getAdvancements().getAdvancement(BehemothMoon.id(advancement));
            if (a == null) {
                return;
            }
            if (advancement.equals("kharzuul_first_victory")) {
                dev.behemothmoon.vesh.LuneVesh.vaincu(w, w.players().stream().filter(p -> p.distanceToSqr(boss) < 96 * 96 && !p.isSpectator()).toList()); // (his moon will come)
            }
            for (ServerPlayer p : w.players()) {
                if (p.distanceToSqr(boss) < 48 * 48 && !p.isSpectator()) { // (v2.38.0: in creative too, since the Lord now asks it of everyone)
                    var g = p.getAdvancements().getOrStartProgress(a);
                    for (String c : g.getRemainingCriteria()) {
                        p.getAdvancements().award(a, c);
                    }
                    // (the Vale hears of it: Protector for one arm of the Legion, Champion for its Lord, Hero for his father)
                    var f = dev.behemothmoon.val.Causerie.faits(p);
                    int rank = advancement.equals("kharzuul_first_victory") ? 4 : advancement.equals("chef_des_legions") ? 3 : advancement.equals("korvath") || advancement.equals("ysmera") ? 2 : 0;
                    if (rank == 4) {
                        f.putBoolean("victoire", true); // (the Keeper of memories speaks of his flight, and of the moons)
                    }
                    if (f.getInt("rang") < rank) {
                        f.putInt("rang", rank);
                    }
                }
            }
        }
    }

    public static final class Entite extends BlockEntity {
        private UUID sleeper;
        private int wait;
        private long out;

        public Entite(BlockPos p, BlockState s) {
            super(ModBlocks.VEILLE.get(), p, s);
        }

        static void tick(Level l, BlockPos p, BlockState s, Entite e) {
            if (l instanceof ServerLevel v && v.getGameTime() % 4 == 0 && s.getBlock() instanceof VeilleBlock c) { // v2.51.0
                dev.behemothmoon.lieux.Arene.tenir(v, p, c.boss, s.getValue(FACING), e.sleeper != null && v.getEntity(e.sleeper) instanceof Mob m ? m : null);
                if (c.boss.equals("khar_zuul") && v.getGameTime() % 20 == 0) {
                    dev.behemothmoon.lieux.Arene.repousser(v, p);
                }
            }
            if (!(l instanceof ServerLevel w) || (w.getGameTime() + p.asLong()) % 20 != 0) {
                return;
            }
            VeilleBlock b = (VeilleBlock) s.getBlock();
            if (b.boss.equals("khar_zuul")) {
                dev.behemothmoon.boussole.Boussole.Trones.noter(w, p.above(), s.getValue(LIT)); // where the son's compass points
            }
            if (b.boss.equals("thalven")) {
                dev.behemothmoon.thalven.SalleDeThalven.veiller(w, p);
            }
            if (!s.getValue(LIT)) {
                if (w.getGameTime() - e.out > REST && !b.boss.equals("thalven")) {
                    light(w, p, s);
                }
                return;
            }
            Player near = w.getNearestPlayer(p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 48, (java.util.function.Predicate<Entity>) null); // (a spectator sees him asleep too: v2.36.1)
            if (near == null || !w.areEntitiesLoaded(ChunkPos.asLong(p))) {
                e.wait = 0;
                return;
            }
            if (e.sleeper != null && w.getEntity(e.sleeper) instanceof LivingEntity m && !m.isRemoved()) {
                return;
            }
            if (++e.wait < 3) {
                return; // (a world just opened: its entities are still coming)
            }
            for (Mob m : w.getEntitiesOfClass(Mob.class, new AABB(p).inflate(64), m -> m instanceof Veilleur v && p.equals(v.vigil()))) {
                e.sleeper = m.getUUID();
                e.setChanged();
                return;
            }
            e.call(w, p, s, b.boss);
        }

        private void call(ServerLevel w, BlockPos p, BlockState s, String boss) {
            var type = ModCreatures.TYPES.get(boss);
            Entity x = type == null || !type.isPresent() ? null : type.get().create(w);
            if (!(x instanceof Mob m) || !(m instanceof Veilleur v)) {
                return;
            }
            float yaw = s.getValue(FACING).toYRot();
            m.moveTo(p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, yaw, 0);
            m.finalizeSpawn(w, w.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
            m.setYRot(yaw);
            m.yBodyRot = m.yHeadRot = yaw;
            v.sleepAt(p.immutable());
            if (w.addFreshEntity(m)) {
                sleeper = m.getUUID();
                setChanged();
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            if (sleeper != null) {
                t.putUUID("Sleeper", sleeper);
            }
            t.putLong("Out", out);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            sleeper = t.hasUUID("Sleeper") ? t.getUUID("Sleeper") : null;
            out = t.getLong("Out");
        }
    }
}
