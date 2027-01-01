package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** v2.50.0 - the mine's powder keg: fire or a signal sets it off; it opens rock better than the game's TNT, and nothing it breaks is lost. */
public final class Poudre extends TntBlock {
    private static final VoxelShape FORME = box(2, 0, 2, 14, 16, 14);

    public Poudre(Properties p) {
        super(p);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORME;
    }

    @Override
    public void onCaughtFire(BlockState s, Level l, BlockPos p, @Nullable net.minecraft.core.Direction f, @Nullable LivingEntity qui) {
        allumer(l, p, qui, 60);
    }

    @Override
    public void wasExploded(Level l, BlockPos p, Explosion x) {
        allumer(l, p, x.getIndirectSourceEntity(), 8 + l.random.nextInt(12));
    }

    private static void allumer(Level l, BlockPos p, @Nullable LivingEntity qui, int meche) {
        if (l.isClientSide) {
            return;
        }
        Charge c = BatirRegistre.CHARGE.get().create(l);
        if (c == null) {
            return;
        }
        c.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        c.qui = qui;
        c.setFuse(meche);
        l.addFreshEntity(c);
        l.playSound(null, p, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 0.8F);
        l.gameEvent(qui, GameEvent.PRIME_FUSE, p);
    }

    public static final class Charge extends PrimedTnt {
        /** Rock gives way twice as easily; what cannot be blown up still cannot. */
        private static final ExplosionDamageCalculator MINE = new ExplosionDamageCalculator() {
            @Override
            public Optional<Float> getBlockExplosionResistance(Explosion x, BlockGetter l, BlockPos p, BlockState s, FluidState f) {
                return super.getBlockExplosionResistance(x, l, p, s, f).map(r -> r < 30 && f.isEmpty() ? r * 0.45F : r);
            }
        };
        @Nullable
        LivingEntity qui;

        public Charge(EntityType<? extends PrimedTnt> t, Level l) {
            super(t, l);
        }

        @Nullable
        @Override
        public LivingEntity getOwner() {
            return qui;
        }

        @Override
        public void tick() {
            if (getFuse() <= 1) {
                discard();
                if (!level().isClientSide) {
                    level().explode(this, level().damageSources().explosion(this, qui), MINE, getX(), getY(0.5), getZ(), 4.6F, false, Level.ExplosionInteraction.TNT);
                }
                return;
            }
            super.tick();
            if (level().isClientSide && tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.FLAME, getX(), getY() + 1.05, getZ(), 0, 0.03, 0);
            }
        }
    }
}
