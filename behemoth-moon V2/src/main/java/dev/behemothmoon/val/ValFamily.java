package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.BehemoonOnlyLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.33.0 - the Séléniens' family life and names (Alexandre, 19/12):
 * <ul>
 * <li>Breeding: two grown Séléniens, with or without a trade, each fed with food of Béhémoon (12 points: a bread of
 * Ilun is 4), and a bed near them. They court a few seconds (hearts), then 7 times in 10 a child is born; otherwise
 * angry sparks, and more food lets them try again. The game's own love-making (three beds, any food) is off for them.</li>
 * <li>Their name: "Villageois sélénien", or their trade's title once they have one (a name tag given by a player wins).</li>
 * <li>Villager Recruits makes a jobless villager a "noble" now and then: never a Sélénien.</li>
 * </ul>
 */
public final class ValFamily {

    /** Food of Béhémoon and what it is worth to a villager (bread of Ilun 4). */
    private static Map<Item, Integer> food;
    private static final Map<Villager, Courtship> COURTING = new WeakHashMap<>();
    private static final Map<Villager, Boolean> UNNOBLED = new WeakHashMap<>();
    private static final String NAME_KEY = "entity.behemothmoon.selenien";

    /** v2.36.0 - 1 a Sélénien, 2 one of the Crescent (croissant/Escales), 0 any other villager. */
    public static int folk(Villager v) {
        return ValCitizens.look(v) != null ? 1 : dev.behemothmoon.croissant.Escales.variante(v) > 0 ? 2 : 0;
    }

    private record Courtship(Villager partner, long until, boolean leader) {
    }

    public static Map<Item, Integer> food() {
        if (food == null) {
            Map<Item, Integer> m = new HashMap<>();
            for (Item item : ForgeRegistries.ITEMS) {
                if (item.isEdible() && BehemoonOnlyLoot.behemoon(item)) {
                    var props = item.getFoodProperties(new ItemStack(item), null);
                    m.put(item, props == null ? 1 : Math.max(1, Math.round(props.getNutrition() * 0.8F)));
                }
            }
            Item bread = ForgeRegistries.ITEMS.getValue(BehemothMoon.id("pain_ilun"));
            if (bread != null && m.containsKey(bread)) {
                m.put(bread, 4);
            }
            food = m;
        }
        return food;
    }

    static int points(Villager v) {
        SimpleContainer inv = v.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            n += food().getOrDefault(s.getItem(), 0) * s.getCount();
        }
        return n;
    }

    private static void eat(Villager v, int need) {
        SimpleContainer inv = v.getInventory();
        for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
            ItemStack s = inv.getItem(i);
            int each = food().getOrDefault(s.getItem(), 0);
            while (each > 0 && need > 0 && !s.isEmpty()) {
                s.shrink(1);
                need -= each;
            }
        }
    }

    private static boolean ready(Villager v) {
        return v.isAlive() && !v.isBaby() && v.getAge() == 0 && !v.isSleeping() && folk(v) != 0 && points(v) >= 12;
    }

    public static void tick(Villager v, ServerLevel level, int phase) {
        // the game's love-making (three beds, any food) stays off for them: ours replaces it
        v.getBrain().eraseMemory(MemoryModuleType.BREED_TARGET);
        if (!UNNOBLED.containsKey(v)) {
            UNNOBLED.put(v, Boolean.TRUE);
            unnoble(v);
        }
        if (phase % 40 == 0) {
            name(v);
        }
        Courtship c = COURTING.get(v);
        long now = level.getGameTime();
        if (c != null) {
            Villager p = c.partner();
            if (!p.isAlive() || p.distanceTo(v) > 10 || v.isSleeping() || v.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.PANIC)) {
                COURTING.remove(v);
                COURTING.remove(p);
                return;
            }
            v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(p, true));
            if (v.distanceTo(p) > 2.0) {
                v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(p, false), 0.5F, 1));
            }
            if ((now - c.until()) % 20 == 0) {
                level.broadcastEntityEvent(v, (byte) 12);
            }
            if (c.leader() && now >= c.until()) {
                COURTING.remove(v);
                COURTING.remove(p);
                resolve(level, v, p);
            }
            return;
        }
        if (phase % 40 != 20 || !ready(v)) {
            return;
        }
        Villager partner = null;
        double best = Double.MAX_VALUE;
        for (Villager o : level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(6.0), o -> o != v && !COURTING.containsKey(o) && folk(o) == folk(v) && ready(o))) {
            double d = o.distanceToSqr(v);
            if (d < best) {
                best = d;
                partner = o;
            }
        }
        if (partner == null || !bedNear(level, v.blockPosition())) {
            return;
        }
        long until = now + 100;
        COURTING.put(v, new Courtship(partner, until, true));
        COURTING.put(partner, new Courtship(v, until, false));
    }

    private static boolean bedNear(ServerLevel level, BlockPos at) {
        return level.getPoiManager().findClosest(h -> h.is(PoiTypes.HOME), at, 8, PoiManager.Occupancy.ANY).isPresent();
    }

    private static void resolve(ServerLevel level, Villager a, Villager b) {
        if (!ready(a) || !ready(b) || !bedNear(level, a.blockPosition())) {
            return;
        }
        eat(a, 12);
        eat(b, 12);
        if (level.random.nextFloat() >= 0.7F) {
            level.broadcastEntityEvent(a, (byte) 13);
            level.broadcastEntityEvent(b, (byte) 13);
            return;
        }
        Villager child = a.getBreedOffspring(level, b);
        if (child == null) {
            return;
        }
        if (!ValCitizens.inheritIfBoth(a, b, child)) {
            dev.behemothmoon.croissant.Escales.heriter(a, b, child);
        }
        a.setAge(6000);
        b.setAge(6000);
        child.setAge(-24000);
        child.moveTo((a.getX() + b.getX()) / 2, Math.min(a.getY(), b.getY()), (a.getZ() + b.getZ()) / 2, 0.0F, 0.0F);
        level.addFreshEntityWithPassengers(child);
        level.broadcastEntityEvent(child, (byte) 12);
        level.broadcastEntityEvent(a, (byte) 12);
        level.broadcastEntityEvent(b, (byte) 12);
    }

    /** Whether this name is one we gave (a player's name tag is never replaced). */
    public static boolean autoName(Component name) {
        return name != null && name.getContents() instanceof TranslatableContents t
                && (t.getKey().equals(NAME_KEY) || t.getKey().startsWith("entity.minecraft.villager.behemothmoon.val_")
                || t.getKey().startsWith("entity.behemothmoon.voyageur_du_croissant") || t.getKey().startsWith("entity.minecraft.villager.behemothmoon.croissant_"));
    }

    private static void name(Villager v) {
        Component now = v.getCustomName();
        if (now != null && !autoName(now)) {
            return;
        }
        String key;
        if (folk(v) == 2) {
            var trade = dev.behemothmoon.croissant.Escales.metier(v);
            key = trade == null ? "entity.behemothmoon.voyageur_du_croissant" : "entity.minecraft.villager.behemothmoon." + trade.id();
        } else {
            ValBrain.Job job = ValCitizens.job(v);
            key = job == null ? NAME_KEY : "entity.minecraft.villager.behemothmoon." + job.id();
        }
        if (now == null || !((TranslatableContents) now.getContents()).getKey().equals(key)) {
            v.setCustomName(Component.translatable(key));
            v.setCustomNameVisible(false);
        }
    }

    /** Villager Recruits' "become a noble" goal, taken out of a Sélénien's goals. */
    private static void unnoble(Villager v) {
        try {
            GoalSelector goals = ObfuscationReflectionHelper.getPrivateValue(Mob.class, v, "f_21345_");
            if (goals != null) {
                goals.removeAllGoals(g -> g.getClass().getName().endsWith("VillagerBecomeNobleGoal"));
            }
        } catch (RuntimeException e) {
            BehemothMoon.LOGGER.debug("Behemoth Moon: Sélénien goals unreachable: {}", e.toString());
        }
    }

    private ValFamily() {
    }
}
