package dev.behemothmoon.creature;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * v2.36.0 - who hurts a soldier of the Legion the most (Alexandre, 22/12: "ils attaquent en priorité celui qui fait le plus
 * de dégâts"). What each foe has really dealt is counted, and fades by half every ten seconds, so an old wound does not
 * hold a boss on someone who has stopped fighting. The Val's golem counts more than it deals: it is there to be struck.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Menace {

    private static final double HALF_LIFE = 200.0;

    private static final class Score {
        double value;
        long at;
    }

    private static final Map<LivingEntity, Map<UUID, Score>> ALL = new WeakHashMap<>();

    private Menace() {
    }

    private static boolean minded(LivingEntity e) {
        return e instanceof BehemoonCreature c && c.baseSpecies().behavior.has("legion") || e instanceof Duel;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dealt(LivingDamageEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide || !minded(victim) || !(e.getSource().getEntity() instanceof LivingEntity by) || by == victim) {
            return;
        }
        boolean golem = by instanceof BehemoonCreature c && c.baseSpecies().behavior.has("golem");
        add(victim, by, e.getAmount() * (golem ? 2.5 : 1.0) + (golem ? 10.0 : 0.0));
    }

    public static void add(LivingEntity victim, LivingEntity by, double amount) {
        Score s = ALL.computeIfAbsent(victim, k -> new HashMap<>()).computeIfAbsent(by.getUUID(), k -> new Score());
        long now = victim.level().getGameTime();
        s.value = faded(s, now) + amount;
        s.at = now;
    }

    private static double faded(Score s, long now) {
        return s.value * Math.pow(0.5, Math.max(0, now - s.at) / HALF_LIFE);
    }

    public static double of(LivingEntity victim, LivingEntity by) {
        Map<UUID, Score> m = by == null ? null : ALL.get(victim);
        Score s = m == null ? null : m.get(by.getUUID());
        return s == null ? 0.0 : faded(s, victim.level().getGameTime());
    }

    public static void forget(LivingEntity victim) {
        ALL.remove(victim);
    }

    /** The worst foe in range, or null when nobody has hurt it lately. */
    public static LivingEntity worst(Mob m, double range, Predicate<LivingEntity> foe) {
        if (!ALL.containsKey(m)) {
            return null;
        }
        LivingEntity best = null;
        double top = 1.0;
        for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(range), foe)) {
            double v = of(m, e);
            if (v > top) {
                top = v;
                best = e;
            }
        }
        return best;
    }

    /** The nearest foe in sight; a player a little before the others. */
    public static LivingEntity nearest(Mob m, double range, Predicate<LivingEntity> foe) {
        LivingEntity best = null;
        double bd = range * range;
        AABB box = m.getBoundingBox().inflate(range, Math.min(range, 12.0), range);
        for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, box, foe)) {
            double d = e.distanceToSqr(m) * (e instanceof net.minecraft.world.entity.player.Player ? 0.7 : 1.0);
            if (d < bd && !e.isInvisible() && m.getSensing().hasLineOfSight(e)) {
                bd = d;
                best = e;
            }
        }
        return best;
    }
}
