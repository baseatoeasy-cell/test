package dev.behemothmoon.creature;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.33.0 - the Val's two royal guards (Gardien à l'espadon, Gardien aux gantelets; ChatGPT's lot V5). They hold the
 * place where they were set down and protect the Séléniens and the players: they go for the Scarlet Legion, the
 * monsters, the creatures hunting a player or a villager, and whoever strikes a Sélénien or a guard (a player in
 * survival for 30 s). Never a villager, a player's pet, another guard, a creeper (it would blow up the village).
 * The swordsman covers the open ground (his run, his triple cut, his overhead cut); the fists clear the way when the
 * foe presses (one to three blows, the kick that throws back, the leaping crash). Their attacks are those of the
 * species files, played by the Legion's fight (LegionBrain.FightGoal). Spawned by their eggs only.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class RoyalGuard {

    /** Players who struck a Sélénien or a guard: until when the guards go for them. */
    static final Map<UUID, Long> ANGER = new HashMap<>();

    private RoyalGuard() {
    }

    public static boolean is(Entity e) {
        return e instanceof BehemoonCreature c && c.baseSpecies().behavior.has("guard");
    }

    static boolean friend(Entity e) {
        return is(e) || e instanceof Villager || e instanceof TamableAnimal t && t.isTame();
    }

    static boolean foe(BehemoonCreature m, Entity e) {
        if (!(e instanceof LivingEntity l) || e == m || !l.isAlive() || friend(e) || e instanceof Creeper) {
            return false;
        }
        if (e instanceof Player p) {
            Long until = ANGER.get(p.getUUID());
            return !p.isCreative() && !p.isSpectator() && until != null && until > m.level().getGameTime();
        }
        if (LegionBrain.legion(e) || e instanceof Enemy) {
            return true;
        }
        if (e instanceof net.minecraft.world.entity.Mob mob) {
            LivingEntity prey = mob.getTarget();
            if (prey != null && (prey instanceof Player || friend(prey))) {
                return true; // hunting a player, a villager or a guard
            }
        }
        return m.getTarget() == e || l.getLastHurtByMob() == m || m.getLastHurtByMob() == e;
    }

    static void install(BehemoonCreature m, GoalSelector goals, GoalSelector targets) {
        m.setPersistenceRequired();
        goals.addGoal(1, new LegionBrain.FightGoal(m));
        goals.addGoal(6, new LegionBrain.PostGoal(m));
        targets.addGoal(1, new LegionBrain.StruckGoal(m));
        targets.addGoal(2, new WatchGoal(m));
    }

    /** Every half second: the nearest foe in sight within its watch (20 blocks), the Legion first. */
    static final class WatchGoal extends TargetGoal {
        private final BehemoonCreature m;

        WatchGoal(BehemoonCreature m) {
            super(m, true);
            this.m = m;
            setUnseenMemoryTicks(100);
        }

        @Override
        public boolean canUse() {
            if (m.getTarget() != null || Math.floorMod(m.level().getGameTime() - m.getId(), 10L) != 0) {
                return false;
            }
            float range = LegionBrain.f(m.baseSpecies().behavior, "detect", 20.0F);
            LivingEntity best = null;
            double score = Double.MAX_VALUE;
            for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(range, 8.0, range), e -> foe(m, e))) {
                double d = e.distanceToSqr(m) * (LegionBrain.legion(e) ? 0.5 : 1.0);
                if (d < score && m.getSensing().hasLineOfSight(e)) {
                    score = d;
                    best = e;
                }
            }
            if (best == null) {
                return false;
            }
            m.setTarget(best);
            return true;
        }

        @Override
        protected double getFollowDistance() {
            return 32.0;
        }
    }

    /** A Sélénien or a guard struck: the striker becomes the guards' foe (a player for 30 s), the guards around go. */
    @SubscribeEvent
    public static void struck(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide() || !(e.getSource().getEntity() instanceof LivingEntity by) || by == victim) {
            return;
        }
        boolean ours = is(victim) || victim instanceof Villager v && dev.behemothmoon.val.ValCitizens.look(v) != null;
        if (!ours || is(by) || by instanceof Villager) {
            return;
        }
        if (by instanceof Player p) {
            if (p.isCreative() || p.isSpectator()) {
                return;
            }
            ANGER.put(p.getUUID(), victim.level().getGameTime() + 600);
        }
        for (BehemoonCreature g : victim.level().getEntitiesOfClass(BehemoonCreature.class, victim.getBoundingBox().inflate(24.0), RoyalGuard::is)) {
            if (g != victim && g.getTarget() == null && foe(g, by)) {
                g.setTarget(by);
            }
        }
    }
}
