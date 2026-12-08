package dev.behemothmoon.creature;

import dev.behemothmoon.registry.ValeFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * v2.20.0 - the Valcorne's husbandry and hunting (sheet 03, delivery v0.3), on the server, by the world's game time:
 * <ul>
 * <li>Habituation: a ration of Fourrage du Val to a calm adult, one every 3 s at most, plays prend-fourrage; after
 * three the adult is used to people (less flight distance, still protects the young).</li>
 * <li>Pairing: a used-to adult fed again, calm and off its 5-minute recovery, looks for a mate for 30 s: a used-to
 * adult of the other sex fed too and free. They come within 3 blocks; after 8 s together one young is born on a safe
 * spot next to them (it waits for one); both go into recovery. One pair at a time for each.</li>
 * <li>Growth: a young follows an adult, grows over 24 000 ticks (20 minutes) - it gets bigger - then becomes the male
 * or the female drawn at its birth, once there is room for the adult body. A young does not breed.</li>
 * <li>Moult: a calm adult drops 1-2 mane strands on firm ground every 36 000 ticks (30 minutes) at most.</li>
 * <li>Loot: adults 2-4 meat (roasted if it died burning) plus up to 2 with Looting, 1-2 hides, the male 1 antler; the
 * young nothing.</li>
 * </ul>
 */
public final class ValcorneLife {

    static final int MALE = 0;
    static final int FEMALE = 1;
    static final int YOUNG = 2;
    private static final long GROW_TICKS = 24000L;

    private ValcorneLife() {
    }

    static boolean is(BehemoonCreature m) {
        return m.baseSpecies().id.equals("valcorne");
    }

    static boolean young(BehemoonCreature m) {
        return m.variant() == YOUNG;
    }

    // ---------------------------------------------------------------- feeding

    public static InteractionResult feed(BehemoonCreature m, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ValeFarm.FOURRAGE.get()) || young(m) || m.busy() || m.fleeing || m.getTarget() != null) {
            return null;
        }
        if (m.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        long now = m.level().getGameTime();
        if (now - m.lastFeed < 60) {
            return InteractionResult.CONSUME;
        }
        m.lastFeed = now;
        boolean wasUsed = m.habituation >= 3;
        m.getNavigation().stop();
        m.perform(0, m.yawTo(player.position()), "prend-fourrage");
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        m.habituation = Math.min(5, m.habituation + 1);
        ServerLevel level = (ServerLevel) m.level();
        if (wasUsed && now >= m.breedCooldownUntil && m.partner == null) {
            m.loveUntil = now + 600;
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
        } else {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() * 0.8, m.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
        }
        return InteractionResult.CONSUME;
    }

    // ---------------------------------------------------------------- every 10 ticks

    static void tick(BehemoonCreature m) {
        ServerLevel level = (ServerLevel) m.level();
        long now = level.getGameTime();
        if (young(m)) {
            grow(m, now);
            return;
        }
        if (m.mueNext == 0L) {
            m.mueNext = now + 6000 + m.getRandom().nextInt(30000);
        }
        if (now >= m.mueNext && m.onGround() && !m.fleeing && m.getTarget() == null && now - m.lastAlarm > 600) {
            m.mueNext = now + 36000L;
            m.spawnAtLocation(new ItemStack(ValeFarm.CRINIERE.get(), 1 + m.getRandom().nextInt(2)));
        }
        breed(m, level, now);
    }

    private static void breed(BehemoonCreature m, ServerLevel level, long now) {
        if (m.partner == null) {
            if (now > m.loveUntil) {
                return;
            }
            int want = m.variant() == MALE ? FEMALE : MALE;
            List<BehemoonCreature> mates = level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(16.0),
                    o -> o != m && is(o) && o.variant() == want && o.partner == null && now <= o.loveUntil && o.isAlive());
            if (!mates.isEmpty()) {
                BehemoonCreature o = mates.get(0);
                m.partner = o.getUUID();
                o.partner = m.getUUID();
                m.pairSince = 0L;
                o.pairSince = 0L;
            }
            return;
        }
        BehemoonCreature o = level.getEntity(m.partner) instanceof BehemoonCreature c && c.isAlive() ? c : null;
        if (o == null || !m.getUUID().equals(o.partner) || (now > m.loveUntil + 1200 && m.pairSince == 0L)) {
            m.partner = null;
            m.pairSince = 0L;
            return;
        }
        double d = m.distanceTo(o);
        if (d > 3.0) {
            m.pairSince = 0L;
            if (!m.busy() && (m.getNavigation().isDone() || now % 40 == 0)) {
                m.getNavigation().moveTo(o, m.walkModifier());
            }
            return;
        }
        m.getNavigation().stop();
        if (m.pairSince == 0L) {
            m.pairSince = now;
        }
        // the female (lower id if ever two of a kind) brings the young, once
        if (m.variant() != FEMALE || now - m.pairSince < 160) {
            return;
        }
        BlockPos spot = safeSpot(level, m, o);
        if (spot == null) {
            return; // waits for a safe place
        }
        BehemoonCreature calf = (BehemoonCreature) m.getType().create(level);
        if (calf == null) {
            return;
        }
        calf.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, m.getYRot(), 0.0F);
        calf.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.BREEDING, null, null);
        calf.setVariant(YOUNG);
        calf.sex = m.getRandom().nextBoolean() ? MALE : FEMALE;
        calf.bornAt = now;
        calf.setPersistenceRequired();
        level.addFreshEntity(calf);
        level.sendParticles(ParticleTypes.HEART, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 7, 0.5, 0.4, 0.5, 0.0);
        for (BehemoonCreature p : new BehemoonCreature[]{m, o}) {
            p.partner = null;
            p.pairSince = 0L;
            p.loveUntil = 0L;
            p.breedCooldownUntil = now + 6000L;
        }
    }

    private static BlockPos safeSpot(ServerLevel level, BehemoonCreature a, BehemoonCreature b) {
        Vec3 mid = a.position().add(b.position()).scale(0.5);
        BlockPos c = BlockPos.containing(mid);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, -1, -2), c.offset(2, 1, 2))) {
            if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                    && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && level.getFluidState(p).isEmpty() && level.getFluidState(p.below()).isEmpty()
                    && !level.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)) {
                return p.immutable();
            }
        }
        return null;
    }

    private static void grow(BehemoonCreature m, long now) {
        if (m.bornAt < 0L) {
            // a wild young: somewhere in its growth
            m.bornAt = now - m.getRandom().nextInt((int) (GROW_TICKS / 2));
            m.sex = m.getRandom().nextBoolean() ? MALE : FEMALE;
        }
        float g = (float) Math.min(1.0, (now - m.bornAt) / (double) GROW_TICKS);
        if (Math.abs(g - m.growth()) > 0.02F) {
            m.setGrowth(g);
        }
        if (g >= 1.0F) {
            // becomes the adult drawn at birth, when its body fits
            int adult = m.sex == FEMALE ? FEMALE : MALE;
            CreatureSpecies s = CreatureSpecies.get(m.baseSpecies().variants.get(adult));
            if (s != null && m.level().noCollision(m, m.getBoundingBox().inflate((s.width - m.getBbWidth()) / 2.0, 0, (s.width - m.getBbWidth()) / 2.0)
                    .expandTowards(0, s.height - m.getBbHeight(), 0))) {
                float ratio = m.getHealth() / m.getMaxHealth();
                m.setGrowth(0.0F);
                m.setVariant(adult);
                m.applySpeciesAttributes();
                m.setHealth(m.getMaxHealth() * ratio);
            }
        }
    }

    // ---------------------------------------------------------------- loot

    static void drops(BehemoonCreature m, DamageSource source, int looting) {
        if (young(m)) {
            return;
        }
        int meat = 2 + m.getRandom().nextInt(3) + Math.min(2, m.getRandom().nextInt(looting + 1));
        m.spawnAtLocation(new ItemStack(m.isOnFire() ? ValeFarm.VIANDE_CUITE.get() : ValeFarm.VIANDE_CRUE.get(), meat));
        m.spawnAtLocation(new ItemStack(ValeFarm.PEAU.get(), 1 + m.getRandom().nextInt(2)));
        if (m.variant() == MALE) {
            m.spawnAtLocation(new ItemStack(ValeFarm.RAMURE.get()));
        }
    }
}
