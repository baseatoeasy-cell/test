package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.entity.MeteorEntity;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.49.0 - falling stars: on Behemoon, now and then, one comes down near a player and leaves star glass where it lands. It harms nothing and breaks
 * nothing; whoever does not go for it within ten minutes loses it.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Etoiles {

    private static final int VIE = 12_000, CHUTE = 44;
    private static final Map<UUID, Long> PROCHAINE = new HashMap<>();

    private Etoiles() {
    }

    private static long delai(ServerLevel w) {
        return (long) (BMConfig.getI(BMConfig.STAR_MINUTES) * 1200 * (0.6 + w.random.nextDouble() * 0.8));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 7 || p.level().dimension() != Behemoon.LEVEL || p.isSpectator()
                || BMConfig.getI(BMConfig.STAR_MINUTES) <= 0) {
            return;
        }
        ServerLevel w = p.serverLevel();
        long now = w.getGameTime(), q = PROCHAINE.computeIfAbsent(p.getUUID(), k -> now + delai(w));
        if (now >= q) {
            PROCHAINE.put(p.getUUID(), now + (tomber(w, p) ? delai(w) : 600)); // (no room for it: again in half a minute)
        }
    }

    @SubscribeEvent
    public static void parti(PlayerEvent.PlayerLoggedOutEvent e) {
        PROCHAINE.remove(e.getEntity().getUUID());
    }

    /** One falls near this player; false: no fit place around him. */
    public static boolean tomber(ServerLevel w, ServerPlayer p) {
        for (int i = 0; i < 12; i++) {
            double a = w.random.nextDouble() * Math.PI * 2, d = 20 + w.random.nextDouble() * 24;
            int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
            if (!w.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos at = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
            if (!pose(w, at)) {
                continue;
            }
            Vec3 but = Vec3.atBottomCenterOf(at), de = but.add(w.random.nextGaussian() * 24, 58, w.random.nextGaussian() * 24);
            MeteorEntity m = MeteorEntity.shower(w, de, but.subtract(de).scale(1.0 / CHUTE), false);
            m.verre = true;
            w.addFreshEntity(m);
            w.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 1.2F, 0.5F);
            String[] vents = {"s", "so", "o", "no", "n", "ne", "e", "se"};
            String v = vents[Math.floorMod(Math.round((float) Math.toDegrees(Mth.atan2(-(but.x - p.getX()), but.z - p.getZ())) / 45), 8)];
            p.displayClientMessage(Component.translatable("behemothmoon.alliances.etoile.tombe", Component.translatable("behemothmoon.alliances.vent." + v), Math.round(Math.sqrt(p.distanceToSqr(but))))
                    .withStyle(ChatFormatting.AQUA), true);
            return true;
        }
        return false;
    }

    private static boolean pose(LevelReader w, BlockPos at) {
        return w.getBlockState(at).canBeReplaced() && w.getFluidState(at).isEmpty() && w.getBlockState(at.below()).isFaceSturdy(w, at.below(), Direction.UP);
    }

    /** It has landed (MeteorEntity). */
    public static void touche(ServerLevel w, Vec3 v) {
        BlockPos c = BlockPos.containing(v);
        for (BlockPos q : BlockPos.withinManhattan(c, 3, 4, 3)) {
            if (pose(w, q)) {
                w.setBlock(q, Alliances.ETOILE.get().defaultBlockState(), 3);
                w.sendParticles(ParticleTypes.FLASH, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 1, 0, 0, 0, 0);
                w.sendParticles(ParticleTypes.END_ROD, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 60, 0.4, 0.4, 0.4, 0.25);
                w.playSound(null, q, SoundEvents.GLASS_BREAK, SoundSource.AMBIENT, 3.0F, 0.6F);
                return;
            }
        }
    }

    public static final class Tombee extends Block {
        private static final VoxelShape FORME = Block.box(2, 0, 2, 14, 13, 14);

        Tombee(Properties p) {
            super(p);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter w, BlockPos at, CollisionContext c) {
            return FORME;
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean canSurvive(BlockState s, LevelReader w, BlockPos at) {
            return w.getBlockState(at.below()).isFaceSturdy(w, at.below(), Direction.UP);
        }

        /** Set down by a player it stays; fallen, it goes out after ten minutes. */
        @Override
        @SuppressWarnings("deprecation")
        public void onPlace(BlockState s, Level w, BlockPos at, BlockState avant, boolean bouge) {
            w.scheduleTick(at, this, VIE);
        }

        @Override
        public void setPlacedBy(Level w, BlockPos at, BlockState s, @Nullable net.minecraft.world.entity.LivingEntity who, net.minecraft.world.item.ItemStack i) {
            if (w instanceof ServerLevel l) {
                l.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(at));
            }
        }

        @Override
        @SuppressWarnings("deprecation")
        public void tick(BlockState s, ServerLevel w, BlockPos at, RandomSource r) {
            w.removeBlock(at, false);
            w.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.03);
        }

        /** A thread of light above it, to be found by. */
        @Override
        public void animateTick(BlockState s, Level w, BlockPos at, RandomSource r) {
            for (int i = 0; i < 3; i++) {
                w.addParticle(ParticleTypes.END_ROD, at.getX() + 0.5 + r.nextGaussian() * 0.08, at.getY() + 0.8 + r.nextDouble() * 14, at.getZ() + 0.5 + r.nextGaussian() * 0.08, 0, 0.02, 0);
            }
            if (r.nextInt(6) == 0) {
                w.playLocalSound(at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4F, 0.8F + r.nextFloat() * 0.6F, false);
            }
        }
    }
}
