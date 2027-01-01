package dev.behemothmoon.batir;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.Veilleur;
import dev.behemothmoon.registry.ModCreatures;
import dev.behemothmoon.registry.MoonSets;
import dev.behemothmoon.ronde.Soldats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * v2.51.0 - the muster brazier of the Legion (Alexandre, 30/12: "des générateurs"): while it burns, a player at twenty blocks brings soldiers out of it, four at a time,
 * twelve in all; then it goes out. Broken, it is over, and only its bars are left; those it raised carry no sanguinite. One that is made is
 * out: a block of raw sanguinite lights it for one muster.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public class Levee extends BaseEntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** In the ForgeData of who came out of one. */
    public static final String LEVE = "Leve";

    /** How many at a time, how many in all, how near a player must be. */
    final int ensemble, total, portee;

    public Levee(Properties p, int ensemble, int total, int portee) {
        super(p);
        this.ensemble = ensemble;
        this.total = total;
        this.portee = portee;
        registerDefaultState(stateDefinition.any().setValue(feu(), false));
    }

    /** What says that it burns (asked while the block is being made: a constant). */
    protected BooleanProperty feu() {
        return LIT;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(feu());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState();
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
        return l.isClientSide || !s.getValue(feu()) ? null : createTickerHelper(t, BatirRegistre.LEVEE.get(), Entite::tick);
    }

    /** What lights it again. */
    protected boolean combustible(ItemStack i) {
        return i.is(MoonSets.RAW_SANGUINITE_BLOCK.get().asItem());
    }

    /** Who may come out of it, by the name of its troop. */
    protected String tirer(String troupe, RandomSource r) {
        return switch (troupe) {
            case "briseur" -> r.nextInt(3) == 0 ? "briseur_ecarlate" : "legionnaire_de_ligne";
            case "mage" -> r.nextInt(3) == 0 ? "legionnaire_de_ligne" : r.nextBoolean() ? "aiguilleur_de_sang" : "graveur_des_sceaux";
            case "bete" -> r.nextInt(3) == 0 ? "legionnaire_de_ligne" : "molosse_de_garde_de_korvath";
            case "cavalier" -> r.nextInt(4) == 0 ? "cavalier_de_bronze" : "legionnaire_de_ligne";
            case "vigie" -> r.nextInt(4) == 0 ? "vigie_des_cretes" : "legionnaire_de_ligne";
            default -> "legionnaire_de_ligne";
        };
    }

    /** One of them, where it comes out; null if there is no room. */
    @Nullable
    protected Mob creer(ServerLevel w, BlockPos p, String troupe, Player j) {
        var type = ModCreatures.TYPES.get(tirer(troupe, w.random));
        if (type == null || !type.isPresent()) {
            return null;
        }
        Vec3 ou = place(w, p, type.get());
        BehemoonCreature m = ou == null ? null : type.get().create(w);
        if (m != null) {
            m.moveTo(ou.x, ou.y, ou.z, 0, 0);
            m.home = BlockPos.containing(ou);
        }
        return m;
    }

    @Nullable
    protected static Vec3 place(ServerLevel w, BlockPos p, EntityType<?> t) {
        double a = w.random.nextDouble() * Math.PI * 2;
        Vec3 ou = Soldats.place(w, t, Vec3.atBottomCenterOf(p).add(Math.cos(a) * 2, 0, Math.sin(a) * 2), 4);
        return ou == null || Math.abs(ou.y - p.getY()) > 2.5 ? null : ou;
    }

    protected void paraitre(ServerLevel w, BlockPos p, Entity m) {
        w.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY(0.5), m.getZ(), 30, 0.35, 0.7, 0.35, 0.03);
        w.sendParticles(ParticleTypes.LAVA, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0);
        w.playSound(null, p, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.9F, 0.55F);
    }

    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand h, BlockHitResult hit) {
        ItemStack i = j.getItemInHand(h);
        if (s.getValue(feu()) || !combustible(i)) {
            return InteractionResult.PASS;
        }
        if (!l.isClientSide) {
            if (!j.getAbilities().instabuild) {
                i.shrink(1);
            }
            l.setBlock(p, s.setValue(feu(), true), 3);
            l.playSound(null, p, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, 0.6F);
            if (l.getBlockEntity(p) instanceof Entite e) {
                e.sortis = 0;
                e.pause = l.getGameTime() + 60;
                e.setChanged();
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        if (s.getValue(feu())) {
            l.addParticle(ParticleTypes.SMALL_FLAME, p.getX() + 0.3 + r.nextDouble() * 0.4, p.getY() + 1.02, p.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.02, 0);
            if (r.nextInt(12) == 0) {
                l.playLocalSound(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.6F, 0.8F, false);
            }
        }
    }

    public static final class Entite extends BlockEntity {
        private String troupe = "ligne";
        int sortis;
        long pause;
        private final List<UUID> dehors = new ArrayList<>();

        public Entite(BlockPos p, BlockState s) {
            super(BatirRegistre.LEVEE.get(), p, s);
        }

        public void troupe(String t) {
            troupe = t;
            setChanged();
        }

        static void tick(Level l, BlockPos p, BlockState s, Entite e) {
            if (!(l instanceof ServerLevel w) || Math.floorMod(w.getGameTime() + p.asLong(), 20L) != 0 || w.getDifficulty() == Difficulty.PEACEFUL || !(s.getBlock() instanceof Levee b)) {
                return;
            }
            e.dehors.removeIf(u -> !(w.getEntity(u) instanceof Mob m) || !m.isAlive());
            if (e.sortis >= b.total) {
                if (e.dehors.isEmpty()) {
                    w.setBlock(p, s.setValue(b.feu(), false), 3);
                    w.playSound(null, p, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, 0.7F);
                    w.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 20, 0.2, 0.2, 0.2, 0.02);
                }
                return;
            }
            if (w.getGameTime() < e.pause || e.dehors.size() >= b.ensemble) {
                return;
            }
            Player j = w.getNearestPlayer(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, b.portee, x -> x instanceof Player q && !q.isCreative() && !q.isSpectator() && q.isAlive());
            if (j == null || Math.abs(j.getY() - p.getY()) > 9 || duel(w, p)) {
                return;
            }
            Mob m = b.creer(w, p, e.troupe, j);
            if (m == null) {
                return;
            }
            m.setYRot((float) Math.toDegrees(Math.atan2(-(j.getX() - m.getX()), j.getZ() - m.getZ())));
            ForgeEventFactory.onFinalizeSpawn(m, w, w.getCurrentDifficultyAt(p), MobSpawnType.SPAWNER, null, null);
            m.getPersistentData().putBoolean(LEVE, true);
            m.setPersistenceRequired();
            if (!w.addFreshEntity(m)) {
                return;
            }
            m.setTarget(j);
            b.paraitre(w, p, m);
            e.dehors.add(m.getUUID());
            e.sortis++;
            e.pause = w.getGameTime() + 30 + w.random.nextInt(30);
            e.setChanged();
        }

        /** A master of the Legion fights near: he fights alone. */
        private static boolean duel(ServerLevel w, BlockPos p) {
            return !w.getEntitiesOfClass(Mob.class, new AABB(p).inflate(56, 24, 56), m -> m instanceof Veilleur && m.isAlive() && m.getTarget() != null).isEmpty();
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.putString("Troupe", troupe);
            t.putInt("Sortis", sortis);
            ListTag l = new ListTag();
            dehors.forEach(u -> l.add(NbtUtils.createUUID(u)));
            t.put("Dehors", l);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            troupe = t.contains("Troupe") ? t.getString("Troupe") : "ligne";
            sortis = t.getInt("Sortis");
            dehors.clear();
            for (Tag x : t.getList("Dehors", Tag.TAG_INT_ARRAY)) {
                dehors.add(NbtUtils.loadUUID(x));
            }
        }
    }

    /** Whoever was raised carries no sanguinite: a brazier is no mine. */
    @SubscribeEvent
    public static void butin(LivingDropsEvent e) {
        if (e.getEntity().getPersistentData().getBoolean(LEVE)) {
            e.getDrops().removeIf(d -> {
                var k = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(d.getItem().getItem());
                return k != null && k.getNamespace().equals(BehemothMoon.MOD_ID) && k.getPath().contains("sanguinite");
            });
        }
    }
}
