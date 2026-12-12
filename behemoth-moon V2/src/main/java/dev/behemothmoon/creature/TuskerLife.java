package dev.behemothmoon.creature;

import dev.behemothmoon.registry.ScarletFarm;
import dev.behemothmoon.world.ScarletLife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * v2.26.0 - Korvath's Tusker kept (Fiches/02-Tusker-et-cuisine.md; Alexandre 12/12: a Ration de siege calms it toward
 * its player). A ration given by hand to a Tusker that is not charging calms it: it leaves its column, never takes a
 * player for its foe on sight again (it still answers a blow, but never its calmer's) and can be leashed. A calmed adult
 * fed a ration (by hand, or one lying in its pen within 8 blocks) is in love for 600 ticks; two in love come together and
 * give one young on a dry, clear spot (6 000 ticks of rest for both). The young is born at 52 % of the adult's size,
 * grows in 24 000 ticks (a ration takes 10 % of what is left), follows an adult, flees a blow, never fights.
 */
public final class TuskerLife {

    private TuskerLife() {
    }

    public static final long GROW_TICKS = 24000L;

    public static boolean is(Entity e) {
        return e instanceof BehemoonCreature c && c.baseSpecies().id.equals("tusker");
    }

    public static UUID calmer(BehemoonCreature m) {
        var tag = m.getPersistentData();
        return tag.hasUUID("CalmedBy") ? tag.getUUID("CalmedBy") : null;
    }

    public static boolean calmed(BehemoonCreature m) {
        return calmer(m) != null;
    }

    static boolean ration(ItemStack s) {
        return s.is(ScarletFarm.RATION.get());
    }

    static void calm(BehemoonCreature m, UUID by) {
        var tag = m.getPersistentData();
        tag.putUUID("CalmedBy", by);
        tag.remove("LegionLeader");
        tag.remove(ScarletLife.TAG); // not the army's any more: never cleaned up with it
        m.setPersistenceRequired();
        m.home = m.blockPosition();
        if (m.getTarget() instanceof Player) {
            m.setTarget(null);
        }
        m.setLastHurtByMob(null);
    }

    public static InteractionResult feed(BehemoonCreature m, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!is(m) || !ration(stack)) {
            return null;
        }
        // a charge or a blow under way: it eats when its engagement is over
        if (m.busy()) {
            return InteractionResult.PASS;
        }
        long now = m.level().getGameTime();
        boolean wild = !calmed(m);
        if (!wild && !m.baby() && (now < m.breedCooldownUntil || now <= m.loveUntil)) {
            return InteractionResult.PASS;
        }
        if (m.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        eat(m, stack.isEmpty() ? new ItemStack(ScarletFarm.RATION.get()) : stack);
        if (wild) {
            calm(m, player.getUUID());
            m.getNavigation().stop();
            m.perform(0, m.yawTo(player.position()), "tusker.grognement");
            ((ServerLevel) m.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 8, 0.6, 0.3, 0.6, 0.0);
            return InteractionResult.CONSUME;
        }
        fed(m, now);
        return InteractionResult.CONSUME;
    }

    private static void eat(BehemoonCreature m, ItemStack what) {
        ServerLevel level = (ServerLevel) m.level();
        Vec3 mouth = m.position().add(LegionBrain.forward(m.getYRot()).scale(m.getBbWidth() * 0.55)).add(0, m.getBbHeight() * 0.45, 0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, what), mouth.x, mouth.y, mouth.z, 8, 0.15, 0.1, 0.15, 0.05);
        level.playSound(null, m.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 0.6F);
        m.lastFeed = level.getGameTime();
    }

    /** A ration eaten by a calmed one: the young grows faster, the adult is in love. */
    private static void fed(BehemoonCreature m, long now) {
        ServerLevel level = (ServerLevel) m.level();
        if (m.baby()) {
            long left = Math.max(0L, GROW_TICKS - (now - m.bornAt));
            m.bornAt -= left / 10;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() * 0.8, m.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
        } else {
            m.loveUntil = now + 600;
            m.partner = null;
            m.pairSince = 0L;
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 4, 0.5, 0.3, 0.5, 0.0);
        }
    }

    /** Every 10 ticks for a Tusker: the young's growth and flight, the calmed one's post, the rations in the pen, love and births. */
    public static void tick(BehemoonCreature m) {
        ServerLevel level = (ServerLevel) m.level();
        long now = level.getGameTime();
        if (m.baby()) {
            growYoung(m, level, now);
            return;
        }
        if (!calmed(m)) {
            return;
        }
        if (m.isLeashed()) {
            m.home = m.blockPosition(); // its post is where it is led
        }
        boolean free = m.getTarget() == null && !m.busy() && now >= m.breedCooldownUntil && now > m.loveUntil;
        if (free) {
            // a ration lying in its pen
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(8.0), e -> ration(e.getItem()) && e.isAlive())) {
                if (e.distanceTo(m) > m.getBbWidth() * 0.5 + 1.2) {
                    if (m.getNavigation().isDone()) {
                        m.getNavigation().moveTo(e, m.walkModifier());
                    }
                } else {
                    m.getNavigation().stop();
                    ItemStack s = e.getItem();
                    eat(m, s.copyWithCount(1));
                    s.shrink(1);
                    if (s.isEmpty()) {
                        e.discard();
                    } else {
                        e.setItem(s);
                    }
                    fed(m, now);
                }
                break;
            }
        }
        boolean inLove = now <= m.loveUntil;
        if (inLove && level.random.nextInt(4) == 0) {
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 1, 0.4, 0.2, 0.4, 0.0);
        }
        if (m.partner == null) {
            if (!inLove) {
                return;
            }
            BehemoonCreature best = null;
            double bd = Double.MAX_VALUE;
            for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(10.0),
                    o -> o != m && is(o) && calmed(o) && !o.baby() && o.partner == null && now <= o.loveUntil && o.isAlive())) {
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
        if (m.distanceTo(o) > m.getBbWidth() + 1.5) {
            m.pairSince = 0L; // RegolithBrain.LoveGoal brings them together
            return;
        }
        if (m.pairSince == 0L) {
            m.pairSince = now;
        }
        // the pair is reserved on the server: the one with the smaller id brings the one young, after 3 s side by side
        if (m.getId() > o.getId() || now - m.pairSince < 60) {
            return;
        }
        BlockPos spot = spot(level, m.position().add(o.position()).scale(0.5), m);
        if (spot == null) {
            return;
        }
        BehemoonCreature young = (BehemoonCreature) m.getType().create(level);
        if (young == null) {
            return;
        }
        young.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, m.getYRot(), 0.0F);
        young.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.BREEDING, null, null);
        young.setBaby(true);
        young.setGrowth(0.0F);
        young.bornAt = now;
        calm(young, calmer(m));
        level.addFreshEntity(young);
        level.sendParticles(ParticleTypes.HEART, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 7, 0.6, 0.4, 0.6, 0.0);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            level.addFreshEntity(new ExperienceOrb(level, m.getX(), m.getY(), m.getZ(), m.getRandom().nextInt(7) + 1));
        }
        for (BehemoonCreature p : new BehemoonCreature[]{m, o}) {
            p.partner = null;
            p.pairSince = 0L;
            p.loveUntil = 0L;
            p.breedCooldownUntil = now + 6000L;
        }
    }

    private static void growYoung(BehemoonCreature m, ServerLevel level, long now) {
        float g = (float) Math.min(1.0, (now - m.bornAt) / (double) GROW_TICKS);
        if (Math.abs(g - m.growth()) > 0.02F || g >= 1.0F) {
            float k = g >= 1.0F ? 1.0F : 0.52F + 0.48F * g;
            float w = m.species().width * k, h = m.species().height * k;
            // a bigger body only where it fits (under a low roof it waits)
            if (level.noCollision(m, m.getBoundingBox().inflate((w - m.getBbWidth()) / 2.0, 0, (w - m.getBbWidth()) / 2.0).expandTowards(0, h - m.getBbHeight(), 0))) {
                if (g >= 1.0F) {
                    m.setBaby(false);
                    m.setGrowth(0.0F);
                    return;
                }
                m.setGrowth(g);
            }
        }
        // a blow: it runs from it (it never fights while young)
        if (m.getLastHurtByMob() != null && m.tickCount - m.getLastHurtByMobTimestamp() < 80) {
            Vec3 away = m.position().subtract(m.getLastHurtByMob().position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1.0E-4 && (m.getNavigation().isDone() || !m.fleeing)) {
                Vec3 to = m.position().add(away.normalize().scale(10.0));
                m.fleeing = true;
                m.getNavigation().moveTo(to.x, to.y, to.z, m.runModifier());
            }
            return;
        }
        m.fleeing = false;
        if (!m.busy() && m.getNavigation().isDone()) {
            BehemoonCreature adult = null;
            double bd = Double.MAX_VALUE;
            for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(16.0), o -> o != m && is(o) && !o.baby() && o.isAlive())) {
                double d = o.distanceToSqr(m);
                if (d < bd) {
                    bd = d;
                    adult = o;
                }
            }
            if (adult != null && bd > 25.0) {
                m.getNavigation().moveTo(adult, m.walkModifier() * 1.4);
            }
        }
    }

    /** A dry, clear spot for the young beside its parents (not over the void, the water or the lava). */
    private static BlockPos spot(ServerLevel level, Vec3 mid, BehemoonCreature parent) {
        BlockPos c = BlockPos.containing(mid);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, -1, -2), c.offset(2, 1, 2))) {
            if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getFluidState(p).isEmpty() && level.getFluidState(p.below()).isEmpty()) {
                boolean clear = true;
                for (int y = 0; y < 2 && clear; y++) {
                    for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP}) {
                        BlockPos q = (d == Direction.UP ? p : p.relative(d)).above(y);
                        if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty()) {
                            clear = false;
                            break;
                        }
                    }
                }
                if (clear) {
                    return p.immutable();
                }
            }
        }
        return null;
    }
}
