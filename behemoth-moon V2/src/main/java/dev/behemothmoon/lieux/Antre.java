package dev.behemothmoon.lieux;

import fr.behemoon.varkhun.Varkhun;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

/** v2.50.0 - Varkhûn's lair, under the Chief's castle: the Legion watches over him and cannot tame him; he sleeps until someone strikes him. */
final class Antre {
    private Antre() {
    }

    static boolean poser(ServerLevel l, BlockPos p, int yaw) {
        var t = ForgeRegistries.ENTITY_TYPES.getValue(dev.behemothmoon.BehemothMoon.id("varkhun"));
        Entity e = t == null ? null : t.create(l);
        if (!(e instanceof Varkhun v)) {
            dev.behemothmoon.BehemothMoon.LOGGER.error("[Behemoon] Varkhûn could not come to his lair");
            return false;
        }
        v.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0);
        ForgeEventFactory.onFinalizeSpawn(v, l, l.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
        v.getPersistentData().putBoolean("Antre", true);
        v.setPersistenceRequired();
        v.coucher(p);
        return l.addFreshEntity(v);
    }
}
