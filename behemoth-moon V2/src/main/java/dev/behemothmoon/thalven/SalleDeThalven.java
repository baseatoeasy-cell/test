package dev.behemothmoon.thalven;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.Thalven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v2.37.0 (Alexandre, 23/12: "beaucoup trop de mobs dans la grotte de Thalven, il faudrait qu'il y ait que lui dans son arène") - no
 * hostile creature, of this mod or of another, may appear in Thalven's hall or on its stair; one that wanders in goes back to
 * dust. What belongs to a player, or was given a name, is left alone. The hall is known by its vigil stone, wherever it is set.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class SalleDeThalven {
    /** The stones whose chunk is awake, and the last time each was seen (game time). */
    private static final Map<ResourceKey<Level>, Map<BlockPos, Long>> PIERRES = new ConcurrentHashMap<>();

    private SalleDeThalven() {
    }

    /** The hall, and the threshold before its south door. */
    private static AABB[] lieux(BlockPos p) {
        // v2.51.0: his new hall (its radius is 25) and its threshold; the street above it has its geodes
        return new AABB[]{new AABB(p.offset(-26, -3, -26), p.offset(27, 25, 27)), new AABB(p.offset(-7, -1, 24), p.offset(8, 12, 33))};
    }

    private static boolean dedans(BlockPos p, Entity e) {
        for (AABB a : lieux(p)) {
            if (a.contains(e.position())) {
                return true;
            }
        }
        return false;
    }

    private static boolean intrus(Entity e) {
        return e instanceof Mob m && !(m instanceof Thalven) && (m instanceof Enemy || m.getType().getCategory() == MobCategory.MONSTER) && !m.hasCustomName()
                && !(m instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    /** Called every second by the stone. */
    public static void veiller(ServerLevel w, BlockPos p) {
        PIERRES.computeIfAbsent(w.dimension(), k -> new ConcurrentHashMap<>()).put(p.immutable(), w.getGameTime());
        for (AABB a : lieux(p)) {
            for (Mob m : w.getEntitiesOfClass(Mob.class, a, SalleDeThalven::intrus)) {
                w.sendParticles(ParticleTypes.POOF, m.getX(), m.getY(0.5), m.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
                m.discard();
            }
        }
    }

    @SubscribeEvent
    public static void arrivee(EntityJoinLevelEvent e) {
        var stones = e.getLevel() instanceof ServerLevel w ? PIERRES.get(w.dimension()) : null;
        if (stones == null || stones.isEmpty() || !intrus(e.getEntity())) {
            return;
        }
        long now = e.getLevel().getGameTime();
        for (var s : stones.entrySet()) {
            if (now - s.getValue() > 200 || now < s.getValue()) {
                stones.remove(s.getKey()); // (its chunk sleeps, or the stone is gone)
            } else if (dedans(s.getKey(), e.getEntity())) {
                e.setCanceled(true);
                return;
            }
        }
    }
}
