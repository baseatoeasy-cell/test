package dev.sentinelles.turret;

import com.mojang.authlib.GameProfile;
import dev.sentinelles.config.SConfig;
import dev.sentinelles.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who is an ally, who is a valid target, what is a boss, what is flying. */
public final class TurretRules {

    /** Owner getters used by mods that do not implement vanilla's OwnableEntity (Recruits, summons...). */
    private static final String[] OWNER_METHODS = {"getOwnerUUID", "getOwnerUuid", "getOwnerId", "getSummonerUUID"};
    private static final Map<Class<?>, Optional<Method>> OWNER_GETTERS = new ConcurrentHashMap<>();

    private TurretRules() {
    }

    public static boolean isHostile(LivingEntity entity) {
        return entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER;
    }

    public static boolean isBoss(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        if (type.is(ModTags.FORGE_BOSSES) || type.is(ModTags.BOSSES)) {
            return true;
        }
        double threshold = SConfig.bossThreshold();
        return threshold > 0 && entity.getMaxHealth() >= threshold;
    }

    /** A true boss, not merely something big: by its tag, or by a life that no common creature has. */
    public static boolean isTrueBoss(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        return type.is(ModTags.FORGE_BOSSES) || type.is(ModTags.BOSSES) || entity.getMaxHealth() >= 600;
    }

    /** Flak targets: flying mobs, elytra flyers, riders of airborne vehicles, anything high in the air. */
    public static boolean isFlying(LivingEntity entity) {
        if (entity.getType().is(ModTags.FLYING)) {
            return true;
        }
        if (entity instanceof Player player && player.isFallFlying()) {
            return true;
        }
        if (entity.isPassenger()) {
            Entity vehicle = entity.getRootVehicle();
            return !vehicle.onGround() && !vehicle.isInWater() && airBelow(vehicle, 2);
        }
        if (entity instanceof FlyingMob || entity instanceof FlyingAnimal || entity.isNoGravity()) {
            return !entity.onGround();
        }
        return !entity.onGround() && !entity.isInWater() && airBelow(entity, 3);
    }

    private static boolean airBelow(Entity entity, int blocks) {
        Level level = entity.level();
        BlockPos pos = entity.blockPosition();
        for (int i = 1; i <= blocks; i++) {
            if (!level.getBlockState(pos.below(i)).getCollisionShape(level, pos.below(i)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Aquatic turret targets: swimming or wading mobs and players, boat passengers. */
    public static boolean isInWater(LivingEntity entity) {
        if (entity.isInWaterOrBubble()) {
            return true;
        }
        if (entity.isPassenger()) {
            Entity vehicle = entity.getRootVehicle();
            if (vehicle.isInWater()) {
                return true;
            }
            BlockPos below = vehicle.blockPosition();
            return entity.level().getFluidState(below).is(net.minecraft.tags.FluidTags.WATER)
                    || entity.level().getFluidState(below.below()).is(net.minecraft.tags.FluidTags.WATER);
        }
        return false;
    }

    /** The owner of a pet / recruit / summon, if the entity has one. */
    @Nullable
    public static UUID ownerOf(Entity entity) {
        if (entity instanceof OwnableEntity ownable) {
            return ownable.getOwnerUUID();
        }
        Optional<Method> getter = OWNER_GETTERS.computeIfAbsent(entity.getClass(), TurretRules::findOwnerGetter);
        if (getter.isEmpty()) {
            return null;
        }
        try {
            Object value = getter.get().invoke(entity);
            return value instanceof UUID uuid ? uuid : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Optional<Method> findOwnerGetter(Class<?> type) {
        for (String name : OWNER_METHODS) {
            try {
                Method method = type.getMethod(name);
                if (method.getParameterCount() == 0 && UUID.class.isAssignableFrom(method.getReturnType())) {
                    method.setAccessible(true);
                    return Optional.of(method);
                }
            } catch (NoSuchMethodException | SecurityException ignored) {
                // try the next name
            }
        }
        return Optional.empty();
    }

    /** Name of a player from their UUID: online players first, then the server's profile cache. */
    @Nullable
    public static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        GameProfileCache cache = server.getProfileCache();
        if (cache == null) {
            return null;
        }
        return cache.get(id).map(GameProfile::getName).orElse(null);
    }

    public static boolean isIgnored(LivingEntity entity) {
        return entity instanceof ArmorStand || entity.getType().is(ModTags.IGNORED) || entity.isInvulnerable();
    }
}
