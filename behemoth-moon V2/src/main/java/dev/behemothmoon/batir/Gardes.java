package dev.behemothmoon.batir;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.LegionBrain;
import dev.behemothmoon.entity.BehemothCreature;
import dev.behemothmoon.entity.CrescentMage;
import dev.behemothmoon.entity.TravellerMob;
import dev.behemothmoon.lieux.Prisonniers;
import dev.behemothmoon.registry.MoonSets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * v2.51.0 - what keeps the Crescent's people since Thalven fell (Alexandre, 01/01: "je garde toutes tes idées"): guard stones that strike what comes near, a watch chime that calls
 * the mages, and a circle where everyone else takes shelter.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Gardes {
    static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.62F, 0.40F, 1.0F), 1.1F);

    private Gardes() {
    }

    static boolean gemme(ItemStack i) {
        return i.is(MoonSets.SELENITE_GEM.get());
    }

    /** An enemy of the Crescent: the Behemoth's beasts, the Legion, the monsters. */
    public static boolean ennemi(Entity e) {
        return e.isAlive() && !e.isInvulnerable() && (e instanceof BehemothCreature || e instanceof Enemy && !(e instanceof dev.behemothmoon.creature.BehemoonCreature) || LegionBrain.legion(e))
                && !e.getPersistentData().contains("Antre");
    }

    /** One of the Crescent's own: a villager of theirs, a mage, a scout. */
    public static boolean desLeurs(Entity e) {
        return e instanceof TravellerMob || e instanceof Villager v && v.getVillagerData().getType().toString().contains("croissant") && !Prisonniers.captif(v);
    }

    private static final String FAUTE = "behemothmoon_faute_croissant";

    /** A player who strikes one of them is an enemy of their stones for a minute. */
    @SubscribeEvent
    public static void faute(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof Player j && !j.level().isClientSide && desLeurs(e.getEntity())) {
            j.getPersistentData().putLong(FAUTE, j.level().getGameTime() + 1200);
        }
    }

    private static boolean fautif(Player j) {
        return !j.isCreative() && !j.isSpectator() && j.isAlive() && j.getPersistentData().getLong(FAUTE) > j.level().getGameTime();
    }

    // ------------------------------------------------------------------ the guard stone

    /** Two blocks tall; its crystal holds thirty-two bolts. */
    public static final class Pierre extends DeuxHauteurs implements EntityBlock {
        public static final BooleanProperty CHARGEE = BooleanProperty.create("chargee");

        public Pierre(Properties p) {
            super(p, box(2, 0, 2, 14, 16, 14), box(2, 0, 2, 14, 16, 14));
            registerDefaultState(defaultBlockState().setValue(CHARGEE, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, PART, CHARGEE);
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
            return s.getValue(PART) == 0 ? new PierreEntite(p, s) : null;
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide || s.getValue(PART) != 0 ? null : (w, p, q, e) -> ((PierreEntite) e).veiller((ServerLevel) w, p, q);
        }

        static void charger(Level l, BlockPos pied, boolean plein) {
            for (int i = 0; i < 2; i++) {
                BlockState s = l.getBlockState(pied.above(i));
                if (s.getBlock() instanceof Pierre) {
                    l.setBlock(pied.above(i), s.setValue(CHARGEE, plein), 18);
                }
            }
            if (l.getBlockEntity(pied) instanceof PierreEntite e) {
                e.traits = plein ? PierreEntite.TRAITS : 0;
                e.setChanged();
            }
            l.playSound(null, pied, plein ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1, 1.5F);
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            ItemStack i = j.getItemInHand(h);
            BlockPos pied = pied(s, p);
            if (!gemme(i) || l.getBlockEntity(pied) instanceof PierreEntite e && e.traits >= PierreEntite.TRAITS) {
                return InteractionResult.PASS;
            }
            if (!l.isClientSide) {
                if (!j.getAbilities().instabuild) {
                    i.shrink(1);
                }
                charger(l, pied, true);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (s.getValue(PART) == 1 && s.getValue(CHARGEE) && r.nextInt(3) == 0) {
                l.addParticle(VIOLET, p.getX() + 0.2 + r.nextDouble() * 0.6, p.getY() + 0.4 + r.nextDouble() * 0.7, p.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.02, 0);
            }
        }
    }

    public static final class PierreEntite extends BlockEntity {
        static final int TRAITS = 32;
        private static final double PORTEE = 16;
        /** Those awake on this server. */
        private static final Set<PierreEntite> LA = Collections.newSetFromMap(new WeakHashMap<>());
        int traits = TRAITS;

        public PierreEntite(BlockPos p, BlockState s) {
            super(BatirRegistre.PIERRE_DE_GARDE.get(), p, s);
        }

        void veiller(ServerLevel w, BlockPos p, BlockState s) {
            long t = Math.floorMod(w.getGameTime() + p.asLong(), 60L);
            if (t % 20 != 0) {
                return;
            }
            LA.add(this);
            if (traits <= 0 || t != 0) {
                return;
            }
            Vec3 de = Vec3.atBottomCenterOf(p).add(0, 1.55, 0);
            LivingEntity but = null;
            double best = PORTEE * PORTEE;
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(PORTEE), e -> e instanceof Player j ? fautif(j) : ennemi(e))) {
                double d = e.distanceToSqr(de);
                if (d < best && w.clip(new net.minecraft.world.level.ClipContext(de.add(e.getEyePosition().subtract(de).normalize().scale(0.9)), e.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                    best = d;
                    but = e;
                }
            }
            if (but == null) {
                return;
            }
            Vec3 a = but.position().add(0, but.getBbHeight() * 0.6, 0);
            int n = (int) (de.distanceTo(a) * 3);
            for (int i = 0; i <= n; i++) {
                Vec3 q = de.lerp(a, i / (double) n);
                w.sendParticles(VIOLET, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0);
            }
            w.sendParticles(ParticleTypes.END_ROD, a.x, a.y, a.z, 8, 0.2, 0.2, 0.2, 0.05);
            w.playSound(null, p, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.3F, 0.6F);
            but.hurt(w.damageSources().magic(), 8.0F);
            if (--traits <= 0) {
                Pierre.charger(w, p, false);
            }
            setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.putInt("Traits", traits);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            traits = t.contains("Traits") ? t.getInt("Traits") : TRAITS;
        }
    }

    /** Three stones, each within 32 blocks of the others, hide the place: the Legion does not notice who is there from farther than 16 blocks. */
    public static boolean cache(Level l, BlockPos p) {
        int n = 0;
        PierreEntite[] v = new PierreEntite[6];
        for (PierreEntite e : PierreEntite.LA) {
            if (n < 6 && !e.isRemoved() && e.getLevel() == l && e.traits > 0 && e.getBlockPos().distSqr(p) < 32 * 32) {
                v[n++] = e;
            }
        }
        for (int a = 0; a < n; a++) {
            for (int b = a + 1; b < n; b++) {
                for (int c = b + 1; c < n; c++) {
                    if (v[a].getBlockPos().distSqr(v[b].getBlockPos()) < 32 * 32 && v[b].getBlockPos().distSqr(v[c].getBlockPos()) < 32 * 32 && v[a].getBlockPos().distSqr(v[c].getBlockPos()) < 32 * 32) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** At night a mage walks to a stone that has gone out, and fills it again. */
    @Nullable
    public static BlockPos aRecharger(Level l, BlockPos p, double r) {
        for (PierreEntite e : PierreEntite.LA) {
            if (!e.isRemoved() && e.getLevel() == l && e.traits < PierreEntite.TRAITS / 2 && e.getBlockPos().distSqr(p) < r * r) {
                return e.getBlockPos();
            }
        }
        return null;
    }

    public static void recharger(Level l, BlockPos p) {
        if (l.getBlockEntity(p) instanceof PierreEntite) {
            Pierre.charger(l, p, true);
        }
    }

    // ------------------------------------------------------------------ the watch chime

    public static final class Carillon extends HorizontalDirectionalBlock implements EntityBlock {
        public static final BooleanProperty SONNE = BlockStateProperties.POWERED;
        private static final Map<Direction, VoxelShape> FORMES = Tissus.partout(d -> Tissus.boite(d, 1, 0, 5, 15, 16, 11));

        public Carillon(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(SONNE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, SONNE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return FORMES.get(s.getValue(FACING));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
            return new CarillonEntite(p, s);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide ? null : (w, p, q, e) -> ((CarillonEntite) e).ecouter((ServerLevel) w, p, q);
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            if (!l.isClientSide) {
                l.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 1.2F);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }

        @Override
        public boolean isSignalSource(BlockState s) {
            return true;
        }

        @Override
        public int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) {
            return s.getValue(SONNE) ? 15 : 0;
        }

        @Override
        public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (s.getValue(SONNE)) {
                l.setBlock(p, s.setValue(SONNE, false), 3);
            }
        }
    }

    public static final class CarillonEntite extends BlockEntity {
        private long silence;

        public CarillonEntite(BlockPos p, BlockState s) {
            super(BatirRegistre.CARILLON.get(), p, s);
        }

        void ecouter(ServerLevel w, BlockPos p, BlockState s) {
            if (Math.floorMod(w.getGameTime() + p.asLong(), 20L) != 0 || w.getGameTime() < silence) {
                return;
            }
            LivingEntity e = danger(w, p, 32);
            if (e == null) {
                return;
            }
            silence = w.getGameTime() + 160;
            w.setBlock(p, s.setValue(Carillon.SONNE, true), 3);
            w.scheduleTick(p, s.getBlock(), 40);
            for (int i = 0; i < 3; i++) {
                BatirRegistre.plusTard(w, 1 + i * 9, () -> w.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 3.0F, 0.9F + w.random.nextFloat() * 0.3F));
            }
            w.sendParticles(ParticleTypes.NOTE, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 1);
            for (CrescentMage m : w.getEntitiesOfClass(CrescentMage.class, new AABB(p).inflate(48, 24, 48), LivingEntity::isAlive)) {
                m.appeler(e);
            }
            CercleEntite.alerter(w, p, e);
        }
    }

    /** What threatens this place, the nearest: an enemy that hunts someone, or that is already close. */
    @Nullable
    static LivingEntity danger(ServerLevel w, BlockPos p, double r) {
        LivingEntity best = null;
        double bd = r * r;
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(r, 14, r), e -> e instanceof Player j ? fautif(j) : ennemi(e))) {
            double d = e.distanceToSqr(Vec3.atCenterOf(p));
            if (d < bd && (d < 20 * 20 || e instanceof Player || e instanceof Mob m && m.getTarget() != null)) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ the circle of shelter

    /** Three blocks by three, drawn on the ground; part 4, its middle, keeps its memory. */
    public static final class Cercle extends Block implements EntityBlock {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 8);
        private static final VoxelShape FORME = box(0, 0, 0, 16, 1, 16);

        public Cercle(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 4));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(PART);
        }

        static BlockPos milieu(BlockPos p, BlockState s) {
            int i = s.getValue(PART);
            return p.offset(1 - i % 3, 0, 1 - i / 3);
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            for (int i = 0; i < 9; i++) {
                BlockPos q = c.getClickedPos().offset(i % 3 - 1, 0, i / 3 - 1);
                if (!c.getLevel().getBlockState(q).canBeReplaced(c) || !c.getLevel().getBlockState(q.below()).isFaceSturdy(c.getLevel(), q.below(), Direction.UP)) {
                    return null;
                }
            }
            return defaultBlockState();
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) {
            for (int k = 0; k < 9; k++) {
                if (k != 4) {
                    l.setBlock(p.offset(k % 3 - 1, 0, k / 3 - 1), s.setValue(PART, k), 3);
                }
            }
        }

        @Override
        public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moving) {
            if (!now.is(this) && !l.isClientSide) {
                BlockPos m = milieu(p, s);
                if (l.getBlockEntity(m) instanceof CercleEntite e) {
                    e.rendre((ServerLevel) l, true);
                }
                for (int k = 0; k < 9; k++) {
                    BlockPos q = m.offset(k % 3 - 1, 0, k / 3 - 1);
                    BlockState t = l.getBlockState(q);
                    if (!q.equals(p) && t.is(this) && t.getValue(PART) == k) {
                        l.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
                    }
                }
            }
            super.onRemove(s, l, p, now, moving);
        }

        @Override
        public void playerDestroy(Level l, Player j, BlockPos p, BlockState s, @Nullable BlockEntity b, ItemStack i) {
            super.playerDestroy(l, j, p, s.setValue(PART, 0), b, i); // (its table gives it for the first part)
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return FORME;
        }

        @Override
        public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
            return s.getValue(PART) == 4 ? new CercleEntite(p, s) : null;
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
            return l.isClientSide || s.getValue(PART) != 4 ? null : (w, p, q, e) -> ((CercleEntite) e).veiller((ServerLevel) w, p);
        }

        /** With a selenite gem: the first circle is remembered by the gem, the second is bound to it. */
        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
            ItemStack i = j.getItemInHand(h);
            if (!gemme(i)) {
                return InteractionResult.PASS;
            }
            if (l.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            BlockPos m = milieu(p, s);
            CompoundTag t = j.getPersistentData().getCompound("behemothmoon_cercle");
            BlockPos autre = t.contains("X") ? NbtUtils.readBlockPos(t) : null;
            if (autre == null || autre.equals(m) || !t.getString("Dim").equals(l.dimension().location().toString()) || !(l.getBlockEntity(autre) instanceof CercleEntite a)) {
                CompoundTag n = NbtUtils.writeBlockPos(m);
                n.putString("Dim", l.dimension().location().toString());
                j.getPersistentData().put("behemothmoon_cercle", n);
                j.displayClientMessage(Component.translatable("behemothmoon.cercle.premier"), true);
            } else if (autre.distSqr(m) > 128 * 128) {
                j.displayClientMessage(Component.translatable("behemothmoon.cercle.loin"), true);
            } else if (l.getBlockEntity(m) instanceof CercleEntite b) {
                a.lien = m;
                b.lien = autre;
                a.setChanged();
                b.setChanged();
                j.getPersistentData().remove("behemothmoon_cercle");
                if (!j.getAbilities().instabuild) {
                    i.shrink(1);
                }
                l.playSound(null, m, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1, 1.6F);
                j.displayClientMessage(Component.translatable("behemothmoon.cercle.lies"), true);
            }
            return InteractionResult.CONSUME;
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (r.nextInt(6) == 0) {
                l.addParticle(VIOLET, p.getX() + r.nextDouble(), p.getY() + 0.1, p.getZ() + r.nextDouble(), 0, 0.04, 0);
            }
        }
    }

    public static final class CercleEntite extends BlockEntity {
        private static final Set<CercleEntite> LA = Collections.newSetFromMap(new WeakHashMap<>());
        /** In the ForgeData of who hides in it. */
        private static final String REPLI = "Repli";
        BlockPos lien;
        private long alerte = -100000;
        private final Map<UUID, Integer> debout = new java.util.HashMap<>();

        public CercleEntite(BlockPos p, BlockState s) {
            super(BatirRegistre.CERCLE.get(), p, s);
        }

        static void alerter(ServerLevel w, BlockPos p, LivingEntity de) {
            for (CercleEntite c : LA) {
                if (!c.isRemoved() && c.getLevel() == w && c.getBlockPos().distSqr(p) < 40 * 40) {
                    c.alerte = w.getGameTime();
                }
            }
        }

        private List<Villager> gens(ServerLevel w, double r) {
            return w.getEntitiesOfClass(Villager.class, new AABB(worldPosition).inflate(r, 10, r), v -> v.isAlive() && desLeurs(v));
        }

        void veiller(ServerLevel w, BlockPos p) {
            long now = w.getGameTime();
            if (now % 5 != 0) {
                return;
            }
            if (now % 20 == 0) {
                LA.add(this);
                boolean peur = now - alerte < 600;
                if (peur && danger(w, p, 28) != null) {
                    alerte = Math.max(alerte, now - 1); // (thirty seconds after the last of them is gone)
                }
                if (peur) {
                    for (Villager v : gens(w, 24)) {
                        if (v.getPersistentData().contains(REPLI)) {
                            continue;
                        }
                        if (v.distanceToSqr(Vec3.atBottomCenterOf(p)) < 2.6 * 2.6) {
                            cacher(w, v);
                        } else {
                            v.stopSleeping();
                            v.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
                            v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET, new net.minecraft.world.entity.ai.memory.WalkTarget(p, 0.95F, 1));
                        }
                    }
                } else {
                    rendre(w, false);
                }
            }
            passage(w, p);
        }

        /** Gone from sight and out of reach, in the circle. */
        private void cacher(ServerLevel w, Villager v) {
            v.getPersistentData().put(REPLI, NbtUtils.writeBlockPos(worldPosition));
            v.setNoAi(true);
            v.setInvulnerable(true);
            v.setInvisible(true);
            v.setSilent(true);
            w.sendParticles(ParticleTypes.REVERSE_PORTAL, v.getX(), v.getY() + 1, v.getZ(), 40, 0.3, 0.8, 0.3, 0.1);
            w.playSound(null, v.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.7F, 1.6F);
        }

        void rendre(ServerLevel w, boolean tous) {
            for (Villager v : gens(w, 8)) {
                if (v.getPersistentData().contains(REPLI)) {
                    v.getPersistentData().remove(REPLI);
                    v.setNoAi(false);
                    v.setInvulnerable(false);
                    v.setInvisible(false);
                    v.setSilent(false);
                    w.sendParticles(ParticleTypes.PORTAL, v.getX(), v.getY() + 1, v.getZ(), 30, 0.3, 0.8, 0.3, 0.1);
                }
            }
        }

        /** Standing still in the middle for a second and a half leads to the other circle. */
        private void passage(ServerLevel w, BlockPos p) {
            if (lien == null) {
                return;
            }
            Vec3 m = Vec3.atBottomCenterOf(p);
            List<ServerPlayer> l = w.getEntitiesOfClass(ServerPlayer.class, new AABB(p).inflate(0.3, 1, 0.3), j -> !j.isSpectator());
            debout.keySet().removeIf(u -> l.stream().noneMatch(j -> j.getUUID().equals(u)));
            for (ServerPlayer j : l) {
                int t = debout.merge(j.getUUID(), 5, Integer::sum);
                w.sendParticles(VIOLET, m.x, m.y + 0.3 + t * 0.05, m.z, 6, 0.5, 0.1, 0.5, 0);
                if (t < 30) {
                    continue;
                }
                debout.put(j.getUUID(), -100000);
                w.getChunk(lien);
                if (!(w.getBlockEntity(lien) instanceof CercleEntite c)) {
                    lien = null;
                    setChanged();
                    return;
                }
                c.debout.put(j.getUUID(), -100000); // (one steps off it before going back)
                w.sendParticles(ParticleTypes.REVERSE_PORTAL, j.getX(), j.getY() + 1, j.getZ(), 50, 0.3, 0.8, 0.3, 0.1);
                j.teleportTo(lien.getX() + 0.5, lien.getY() + 0.1, lien.getZ() + 0.5);
                w.playSound(null, lien, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1.4F);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            if (lien != null) {
                t.put("Lien", NbtUtils.writeBlockPos(lien));
            }
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            lien = t.contains("Lien") ? NbtUtils.readBlockPos(t.getCompound("Lien")) : null;
        }
    }
}
