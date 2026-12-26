package dev.behemothmoon.worldgen;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * v2.31.0 - a Drake de Vesh comes back to an empty nest (Alexandre's choice, 15/12): when a nest's drake dies, its
 * nest is noted with the day; five days later (120 000 ticks of the world), when the nest's chunk is loaded and no player
 * stands within 96 blocks of it, a new drake lies asleep on its bed. Saved with the dimension.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class DrakeReturn extends SavedData {

    public static final long DELAY = 120_000L;
    private static final String NAME = "behemothmoon_drake_return";
    private final Map<Long, Long> empty = new HashMap<>();

    private static DrakeReturn of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(DrakeReturn::load, DrakeReturn::new, NAME);
    }

    private static DrakeReturn load(CompoundTag t) {
        DrakeReturn d = new DrakeReturn();
        for (var e : t.getList("Nests", 10)) {
            CompoundTag c = (CompoundTag) e;
            d.empty.put(c.getLong("Pos"), c.getLong("Since"));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        empty.forEach((pos, since) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("Pos", pos);
            c.putLong("Since", since);
            l.add(c);
        });
        t.put("Nests", l);
        return t;
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof fr.behemoon.syrkha.Syrkha d) || !(d.level() instanceof ServerLevel level) || d.ash() || dev.behemothmoon.vesh.LuneVesh.tient(d)) {
            return;
        }
        CompoundTag t = new CompoundTag();
        d.saveWithoutId(t);
        if (t.contains("SyrkhaNest")) {
            DrakeReturn r = of(level);
            r.empty.put(t.getLong("SyrkhaNest"), level.getGameTime());
            r.setDirty();
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level) || level.getGameTime() % 600 != 0) {
            return;
        }
        DrakeReturn r = level.getDataStorage().get(DrakeReturn::load, NAME);
        if (r == null || r.empty.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        var it = r.empty.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            if (now - en.getValue() < DELAY) {
                continue;
            }
            BlockPos nest = BlockPos.of(en.getKey());
            if (!level.isPositionEntityTicking(nest) || level.getNearestPlayer(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 96, false) != null) {
                continue;
            }
            boolean taken = !level.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new net.minecraft.world.phys.AABB(nest).inflate(96)).isEmpty();
            if (!taken) {
                var d = fr.behemoon.syrkha.SyrkhaModule.DRAGON.get().create(level);
                if (d == null) {
                    continue;
                }
                d.moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
                CompoundTag t = new CompoundTag();
                t.putLong("SyrkhaNest", nest.asLong());
                t.putBoolean("SyrkhaAsleep", true);
                d.readAdditionalSaveData(t);
                d.setPersistenceRequired();
                d.finalizeSpawn(level, level.getCurrentDifficultyAt(nest), MobSpawnType.EVENT, null, null);
                level.addFreshEntityWithPassengers(d);
            }
            it.remove();
            r.setDirty();
        }
    }
}
