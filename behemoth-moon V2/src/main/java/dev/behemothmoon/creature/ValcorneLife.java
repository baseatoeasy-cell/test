package dev.behemothmoon.creature;

import dev.behemothmoon.registry.ValeFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
 * v2.20.0 - the Valcorne's husbandry and hunting (sheet 03, delivery v0.3), on the server, by the world's game time.
 * v2.21.0 (Alexandre: "comme dans l'Overworld"): it works like the Overworld's cows and sheep.
 * <ul>
 * <li>Tempted: a player holding Fourrage du Val within 10 blocks is followed (no flight from that player); the
 * herder's horn (Cor du pâtre) calls the Valcornes around for 30 s the same way.</li>
 * <li>Fed an adult: one Fourrage puts it in love for 30 s (hearts), unless it is already in love or rests after a
 * birth (5 minutes). Two adults in love, a male and a female (the female has the short antlers and the paler coat;
 * Jade and the name say which), come together within 8 blocks; after 3 s side by side the female gives birth to one
 * young, with a little experience, as in the Overworld.</li>
 * <li>Fed a young: it grows a tenth of what it has left. A young grows into an adult in 20 minutes (it gets
 * bigger), into the male or the female drawn at its birth, once there is room for the adult body.</li>
 * <li>Moult: a calm adult drops 1-2 mane strands on firm ground every 36 000 ticks (30 minutes) at most.</li>
 * <li>Loot: adults 2-4 meat (roasted if it died burning) plus up to 2 with Looting, 1-2 hides, the male 1 antler; the
 * young nothing. Experience: 1-3 for an adult killed by a player, as the Overworld's animals.</li>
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

    public static boolean food(ItemStack stack) {
        return stack.is(ValeFarm.FOURRAGE.get());
    }

    /** This player is tempting the Valcorne (fodder in a hand) or has called it with the horn: it comes, it does not flee. */
    public static boolean tempting(BehemoonCreature m, Player p) {
        if (!is(m) || p == null || p.isSpectator()) {
            return false;
        }
        if (m.calledBy != null && m.calledBy.equals(p.getUUID()) && m.level().getGameTime() < m.calledUntil) {
            return true;
        }
        return food(p.getMainHandItem()) || food(p.getOffhandItem());
    }

    public static InteractionResult feed(BehemoonCreature m, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!food(stack) || m.getTarget() != null) {
            return null;
        }
        long now = m.level().getGameTime();
        boolean canLove = !young(m) && now >= m.breedCooldownUntil && now > m.loveUntil;
        if (!young(m) && !canLove) {
            return null; // in love already, or resting after a birth: as in the Overworld, nothing
        }
        if (m.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        m.lastFeed = now;
        m.domestic = true;
        m.habituation = Math.min(5, m.habituation + 1);
        ServerLevel level = (ServerLevel) m.level();
        if (!m.busy() && !m.fleeing) {
            m.getNavigation().stop();
            m.perform(0, m.yawTo(player.position()), "prend-fourrage");
        }
        if (young(m)) {
            // a tenth of what it has left to grow
            long left = Math.max(0L, GROW_TICKS - (now - m.bornAt));
            m.bornAt -= left / 10;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() * 0.8, m.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
        } else {
            m.loveUntil = now + 600;
            m.partner = null;
            m.pairSince = 0L;
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
        }
        return InteractionResult.CONSUME;
    }

    /** The herder's horn: the Valcornes within 48 blocks come to this player for 30 s. Returns how many heard it. */
    public static int call(Player player) {
        long now = player.level().getGameTime();
        int n = 0;
        for (BehemoonCreature m : player.level().getEntitiesOfClass(BehemoonCreature.class, player.getBoundingBox().inflate(48.0), ValcorneLife::is)) {
            if (m.getTarget() != null) {
                continue;
            }
            m.calledBy = player.getUUID();
            m.calledUntil = now + 600;
            n++;
        }
        return n;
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
            boolean watered = now < m.drinkUntil;
            m.mueNext = now + (watered ? 28800L : 36000L); // v2.29.0: the trough's benefit, moult x1.25
            ItemStack strands = new ItemStack(ValeFarm.CRINIERE.get(), 1 + m.getRandom().nextInt(2));
            if (!(watered && dev.behemothmoon.camp.Trough.collect(level, m.blockPosition(), strands))) {
                m.spawnAtLocation(strands);
            }
        }
        breed(m, level, now);
    }

    private static void breed(BehemoonCreature m, ServerLevel level, long now) {
        boolean inLove = now <= m.loveUntil;
        if (inLove && now % 20 == m.getId() % 20) {
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 1, 0.3, 0.2, 0.3, 0.0);
        }
        if (m.partner == null) {
            if (!inLove) {
                return;
            }
            int want = m.variant() == MALE ? FEMALE : MALE;
            BehemoonCreature best = null;
            double bd = Double.MAX_VALUE;
            for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(8.0),
                    o -> o != m && is(o) && o.variant() == want && o.partner == null && now <= o.loveUntil && o.isAlive())) {
                double d = o.distanceToSqr(m);
                if (d < bd) {
                    bd = d;
                    best = o;
                }
            }
            if (best != null) {
                m.partner = best.getUUID();
                best.partner = m.getUUID();
                m.pairSince = 0L;
                best.pairSince = 0L;
            }
            return;
        }
        BehemoonCreature o = level.getEntity(m.partner) instanceof BehemoonCreature c && c.isAlive() ? c : null;
        if (o == null || !m.getUUID().equals(o.partner) || now > m.loveUntil || now > o.loveUntil) {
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
        m.getLookControl().setLookAt(o, 30.0F, 30.0F);
        if (m.pairSince == 0L) {
            m.pairSince = now;
        }
        // the female brings the young, after 3 s side by side (the Overworld's 60 ticks)
        if (m.variant() != FEMALE || now - m.pairSince < 60) {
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
        CompoundTag young = new CompoundTag();
        young.putString("Variant", "petit");
        calf.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.BREEDING, null, young);
        calf.setVariant(YOUNG);
        calf.applySpeciesAttributes();
        calf.sex = m.getRandom().nextBoolean() ? MALE : FEMALE;
        calf.bornAt = now;
        calf.domestic = true;
        calf.setPersistenceRequired();
        level.addFreshEntity(calf);
        level.sendParticles(ParticleTypes.HEART, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 7, 0.5, 0.4, 0.5, 0.0);
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)) {
            level.addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(level, m.getX(), m.getY(), m.getZ(), m.getRandom().nextInt(7) + 1));
        }
        for (BehemoonCreature p : new BehemoonCreature[]{m, o}) {
            p.partner = null;
            p.pairSince = 0L;
            p.loveUntil = 0L;
            p.breedCooldownUntil = now + (now < p.drinkUntil ? 4200L : 6000L); // v2.29.0: the trough, x0.7
        }
    }

    /** A young from a spawn egg used on an adult (as in the Overworld). */
    public static void youngFromEgg(BehemoonCreature adult, Player player) {
        ServerLevel level = (ServerLevel) adult.level();
        BehemoonCreature calf = (BehemoonCreature) adult.getType().create(level);
        if (calf == null) {
            return;
        }
        calf.moveTo(adult.getX(), adult.getY(), adult.getZ(), adult.getYRot(), 0.0F);
        CompoundTag young = new CompoundTag();
        young.putString("Variant", "petit");
        calf.finalizeSpawn(level, level.getCurrentDifficultyAt(adult.blockPosition()), MobSpawnType.SPAWN_EGG, null, young);
        calf.setVariant(YOUNG);
        calf.applySpeciesAttributes();
        calf.sex = adult.getRandom().nextBoolean() ? MALE : FEMALE;
        calf.bornAt = level.getGameTime();
        level.addFreshEntity(calf);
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
        if (now < m.drinkUntil) {
            m.bornAt -= 5; // v2.29.0: watered at the trough, it grows half as fast again (5 more ticks every 10)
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
