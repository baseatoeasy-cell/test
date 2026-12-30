package dev.sentinelles.turret;

import dev.sentinelles.config.SConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Who owns which turret, for the per-player limits. Stored once per world (data/sentinelles_turrets.dat).
 * Entries whose block is gone (world edit, other mods) are cleaned up when they are seen again.
 */
public class TurretRegistry extends SavedData {

    private static final String NAME = "sentinelles_turrets";

    /** owner -> ("dimension|x|y|z" -> turret id) */
    private final Map<UUID, Map<String, String>> owned = new HashMap<>();

    public static TurretRegistry get(ServerLevel anyLevel) {
        return anyLevel.getServer().overworld().getDataStorage()
                .computeIfAbsent(TurretRegistry::load, TurretRegistry::new, NAME);
    }

    private static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    public void add(UUID owner, Level level, BlockPos pos, TurretType type) {
        owned.computeIfAbsent(owner, k -> new HashMap<>()).put(key(level, pos), type.id());
        setDirty();
    }

    public void remove(UUID owner, Level level, BlockPos pos) {
        Map<String, String> map = owned.get(owner);
        if (map != null && map.remove(key(level, pos)) != null) {
            if (map.isEmpty()) {
                owned.remove(owner);
            }
            setDirty();
        }
    }

    /** Null when the player may place this turret, otherwise the reason shown to them. */
    @Nullable
    public Component checkPlacement(ServerPlayer player, TurretType type) {
        if (!SConfig.enabled(type)) {
            return Component.translatable("message.sentinelles.disabled");
        }
        if (SConfig.opsBypass() && player.hasPermissions(2)) {
            return null;
        }
        prune(player.serverLevel(), player.getUUID());
        Map<String, String> map = owned.getOrDefault(player.getUUID(), Map.of());
        int max = SConfig.maxTurrets();
        if (max > 0 && map.size() >= max) {
            return Component.translatable("message.sentinelles.limit", max);
        }
        if (type == TurretType.SCULK) {
            int maxSculk = SConfig.maxSculk();
            long sculk = map.values().stream().filter(TurretType.SCULK.id()::equals).count();
            if (maxSculk > 0 && sculk >= maxSculk) {
                return Component.translatable("message.sentinelles.limit_sculk", maxSculk);
            }
        }
        if (type == TurretType.HELIORITE) {
            int maxHeliorite = SConfig.maxHeliorite();
            long heliorite = map.values().stream().filter(TurretType.HELIORITE.id()::equals).count();
            if (maxHeliorite > 0 && heliorite >= maxHeliorite) {
                return Component.translatable("message.sentinelles.limit_heliorite", maxHeliorite);
            }
        }
        return null;
    }

    public int count(UUID owner) {
        return owned.getOrDefault(owner, Map.of()).size();
    }

    /** Drops entries whose chunk is loaded but whose block is no longer a turret of this owner. */
    private void prune(ServerLevel anyLevel, UUID owner) {
        Map<String, String> map = owned.get(owner);
        if (map == null) {
            return;
        }
        boolean changed = false;
        Iterator<Map.Entry<String, String>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            String[] parts = it.next().getKey().split("\\|");
            if (parts.length != 4) {
                it.remove();
                changed = true;
                continue;
            }
            ResourceLocation dim = ResourceLocation.tryParse(parts[0]);
            ServerLevel level = dim == null ? null
                    : anyLevel.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (level == null) {
                continue;
            }
            BlockPos pos;
            try {
                pos = new BlockPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
            } catch (NumberFormatException e) {
                it.remove();
                changed = true;
                continue;
            }
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof TurretBlockEntity turret) || !owner.equals(turret.owner())) {
                it.remove();
                changed = true;
            }
        }
        if (map.isEmpty()) {
            owned.remove(owner);
        }
        if (changed) {
            setDirty();
        }
    }

    // =================================================================== save

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag owners = new ListTag();
        for (Map.Entry<UUID, Map<String, String>> e : owned.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Owner", e.getKey());
            CompoundTag turrets = new CompoundTag();
            e.getValue().forEach(turrets::putString);
            entry.put("Turrets", turrets);
            owners.add(entry);
        }
        tag.put("Owners", owners);
        return tag;
    }

    private static TurretRegistry load(CompoundTag tag) {
        TurretRegistry registry = new TurretRegistry();
        ListTag owners = tag.getList("Owners", Tag.TAG_COMPOUND);
        for (int i = 0; i < owners.size(); i++) {
            CompoundTag entry = owners.getCompound(i);
            if (!entry.hasUUID("Owner")) {
                continue;
            }
            Map<String, String> map = new HashMap<>();
            CompoundTag turrets = entry.getCompound("Turrets");
            for (String key : turrets.getAllKeys()) {
                map.put(key, turrets.getString(key));
            }
            registry.owned.put(entry.getUUID("Owner"), map);
        }
        return registry;
    }
}
