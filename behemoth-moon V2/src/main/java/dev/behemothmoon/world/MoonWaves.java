package dev.behemothmoon.world;

import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The Behemoth Moon gets worse as the night goes on, and its monsters hunt.
 * <ul>
 *     <li>Waves: a new wave every 2 minutes (5 in a 10-minute night). Each wave: +15% health and damage for every
 *     monster of the moon (the ones already there too), a higher cap and a faster spawner, an announcement and an
 *     immediate burst of spawns.</li>
 *     <li>Hunt: every moon monster smells players up to 64 blocks away, through walls, picks one and never lets go
 *     for the rest of the night; it keeps walking towards its prey even without seeing it.</li>
 * </ul>
 */
public final class MoonWaves {

    private static final UUID HEALTH_ID = UUID.fromString("7c1f6b9e-4d2a-4e8b-9a51-3f0b2d6c8e11");
    private static final UUID DAMAGE_ID = UUID.fromString("a52d0c34-91e7-4b6f-8c2d-6e4f1a9b7d22");
    private static final UUID RANGE_ID = UUID.fromString("e3b98a10-5c4d-4f7e-b1a2-8d6c0f3e9a33");
    private static final String PREY = "behemothmoon_prey";
    private static final int SCARLET = 0xE0306A;

    private static int announcedWave = 0;
    private static long announcedSerial = -1;
    private static final java.util.Map<java.util.UUID, Integer> ENDGEL_WAVE = new java.util.HashMap<>();
    private static long endgelSerial = -1;
    private static final net.minecraft.resources.ResourceLocation ENDGEL = new net.minecraft.resources.ResourceLocation("hedges_bestiary", "endgel");

    private MoonWaves() {
    }

    static void reset() {
        announcedWave = 0;
        announcedSerial = -1;
        ENDGEL_WAVE.clear();
        endgelSerial = -1;
    }

    // ------------------------------------------------------------------ wave maths

    public static boolean enabled() {
        return BMConfig.getB(BMConfig.WAVES_ENABLED);
    }

    public static int maxWaves() {
        return Math.max(1, BMConfig.getI(BMConfig.WAVE_COUNT));
    }

    /** 1 = the first wave (no bonus). 0 when the Behemoth Moon is not up. */
    public static int currentWave(ServerLevel level) {
        if (!MoonTracker.isBehemothActive(level)) {
            return 0;
        }
        if (!enabled()) {
            return 1;
        }
        BehemothSavedData data = BehemothSavedData.get(level);
        long elapsed = Math.max(0, level.getGameTime() - data.moonStartTick);
        long waveTicks = Math.max(20, BMConfig.getI(BMConfig.WAVE_SECONDS) * 20L);
        return (int) Math.min(maxWaves(), 1 + elapsed / waveTicks);
    }

    /** +15% per wave after the first (wave 3 = +30%). */
    public static double statBonus(int wave) {
        return wave <= 1 ? 0.0 : BMConfig.getD(BMConfig.WAVE_STAT_BONUS) * (wave - 1);
    }

    /** Monster cap multiplier: +50% per wave after the first (x1, x1.5, x2, x2.5, x3). */
    public static double capMultiplier(int wave) {
        return wave <= 1 ? 1.0 : 1.0 + BMConfig.getD(BMConfig.WAVE_SPAWN_BOOST) * (wave - 1);
    }

    /** Spawner interval in ticks: -15% per wave after the first (4 s, 3.4 s, 2.8 s, 2.2 s, 1.6 s). */
    public static int intervalTicks(int wave) {
        int base = Math.max(1, BMConfig.getI(BMConfig.SPAWN_INTERVAL_SECONDS)) * 20;
        double factor = wave <= 1 ? 1.0 : Math.max(0.2, 1.0 - BMConfig.getD(BMConfig.WAVE_INTERVAL_CUT) * (wave - 1));
        return Math.max(10, (int) Math.round(base * factor));
    }

    // ------------------------------------------------------------------ every second while the moon is up

    public static void tick(ServerLevel level, long moonSerial) {
        int wave = currentWave(level);
        if (wave <= 0) {
            return;
        }
        if (announcedSerial != moonSerial || wave < announcedWave) {
            announcedSerial = moonSerial;
            announcedWave = wave;      // joining mid-night, or wave 1 at moonrise: no announcement
        } else if (wave > announcedWave) {
            announcedWave = wave;
            announce(level, wave);
            // The wave arrives: the ranks are refilled at once, up to the new cap, around every player.
            for (int i = 0; i < 16; i++) {
                BehemothSpawner.tick(level, moonSerial);
            }
        }
        endgels(level, moonSerial, wave);
        hunt(level, moonSerial, wave);
    }

    /**
     * Hedge's Bestiary's Endgels come for the players in the air or high up: 1 or 2 per wave (config) around each of
     * them, once per wave (a player who flies up in the middle of a wave gets them then).
     */
    private static void endgels(ServerLevel level, long moonSerial, int wave) {
        if (!BMConfig.getB(BMConfig.ENDGELS_ENABLED) || !net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(ENDGEL)) {
            return;
        }
        if (endgelSerial != moonSerial) {
            endgelSerial = moonSerial;
            ENDGEL_WAVE.clear();
        }
        net.minecraft.world.entity.EntityType<?> type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(ENDGEL);
        if (type == null) {
            return;
        }
        int min = Math.max(0, BMConfig.getI(BMConfig.ENDGELS_MIN));
        int max = Math.max(min, BMConfig.getI(BMConfig.ENDGELS_MAX));
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || ENDGEL_WAVE.getOrDefault(player.getUUID(), 0) >= wave
                    || BehemothSpawner.isAtSea(level, player) || !BehemothSpawner.isHighUp(level, player)) {
                continue;
            }
            int count = min + (max > min ? level.random.nextInt(max - min + 1) : 0);
            if (count <= 0 || BehemothSpawner.spawnInAir(level, player, type, count, moonSerial) > 0) {
                ENDGEL_WAVE.put(player.getUUID(), wave);
            }
        }
    }

    private static void announce(ServerLevel level, int wave) {
        int percent = (int) Math.round(statBonus(wave) * 100);
        String key = "behemothmoon.wave." + Math.min(wave, 5);
        Style style = Style.EMPTY.withColor(TextColor.fromRgb(SCARLET));
        MutableComponent line = Component.literal("☾ ").append(Component.translatable(key))
                .append(Component.translatable("behemothmoon.wave.stats", wave, maxWaves(), percent).withStyle(ChatFormatting.GRAY))
                .withStyle(style.withBold(false));
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(line);
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
            player.connection.send(new ClientboundSetTitleTextPacket(
                    Component.translatable("behemothmoon.wave.title", wave, maxWaves()).withStyle(style.withBold(true))));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(key).withStyle(style)));
            player.playNotifySound(ModSounds.BEHEMOTH_RISE.get(), SoundSource.HOSTILE, 0.6F, 1.0F - 0.06F * wave);
        }
    }

    // ------------------------------------------------------------------ the hunt + the stat bonus

    private static void hunt(ServerLevel level, long moonSerial, int wave) {
        double bonus = statBonus(wave);
        double range = BMConfig.getD(BMConfig.HUNT_RANGE);
        Set<Mob> seen = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            AABB box = player.getBoundingBox().inflate(range + 16, 64, range + 16);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && isMoonMob(m, moonSerial))) {
                if (!seen.add(mob)) {
                    continue;
                }
                applyBonus(mob, bonus, range);
                if (mob.getTarget() != null && mob.getTarget() != mob && MoonTruce.isMoonSide(mob.getTarget())) {
                    mob.setTarget(null); // the truce: never another monster of the moon
                }
                // The minions already hunt the one who killed their master: leave them to it.
                if (range > 0 && !(mob instanceof dev.behemothmoon.entity.BehemothRavagerMinion)) {
                    chase(level, mob, range);
                }
            }
        }
    }

    /** A monster the moon is about to spawn: give it the current wave's bonus at full health. */
    public static void prepare(ServerLevel level, Mob mob) {
        applyBonus(mob, statBonus(Math.max(1, currentWave(level))), BMConfig.getD(BMConfig.HUNT_RANGE));
        mob.setHealth(mob.getMaxHealth());
    }

    private static boolean isMoonMob(Mob mob, long moonSerial) {
        return mob.getPersistentData().contains(BehemothSpawner.TAG_MOON)
                && mob.getPersistentData().getLong(BehemothSpawner.TAG_MOON) == moonSerial;
    }

    private static void applyBonus(Mob mob, double bonus, double range) {
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            float oldMax = mob.getMaxHealth();
            if (setModifier(health, HEALTH_ID, "Behemoth wave health", bonus, AttributeModifier.Operation.MULTIPLY_BASE)) {
                float ratio = oldMax > 0 ? mob.getHealth() / oldMax : 1.0F;
                mob.setHealth(Math.max(1.0F, ratio * mob.getMaxHealth()));
            }
        }
        AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            setModifier(damage, DAMAGE_ID, "Behemoth wave damage", bonus, AttributeModifier.Operation.MULTIPLY_BASE);
        }
        AttributeInstance follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (follow != null && range > 0) {
            double missing = Math.max(0.0, range - follow.getBaseValue());
            setModifier(follow, RANGE_ID, "Behemoth hunt range", missing, AttributeModifier.Operation.ADDITION);
        }
    }

    /** Puts the modifier at this amount (0 removes it). True if something changed. */
    private static boolean setModifier(AttributeInstance attribute, UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeModifier current = attribute.getModifier(id);
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-6) {
            return false;
        }
        if (current != null) {
            attribute.removeModifier(id);
        }
        if (amount != 0.0) {
            attribute.addPermanentModifier(new AttributeModifier(id, name, amount, op));
        }
        return true;
    }

    private static void chase(ServerLevel level, Mob mob, double range) {
        ServerPlayer prey = null;
        if (mob.getPersistentData().hasUUID(PREY) && level.getPlayerByUUID(mob.getPersistentData().getUUID(PREY)) instanceof ServerPlayer p
                && isValidPrey(p) && p.distanceToSqr(mob) < (range * 1.5) * (range * 1.5)) {
            prey = p;
        }
        if (prey == null) {
            prey = nearestPrey(level, mob, range);
            if (prey == null) {
                return;
            }
            mob.getPersistentData().putUUID(PREY, prey.getUUID());
        }
        if (mob.getTarget() != prey) {
            mob.setTarget(prey);
        }
        // Keep walking towards it even through walls, where the vanilla AI would give up.
        // (cave dwellers find their own way: they never follow a prey out under the open sky)
        if (mob instanceof PathfinderMob && !(mob instanceof dev.behemothmoon.entity.CaveDweller) && !mob.isNoGravity()
                && mob.getNavigation().isDone() && mob.distanceToSqr(prey) > 6 * 6) {
            mob.getNavigation().moveTo(prey, 1.1);
        }
    }

    private static boolean isValidPrey(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    @Nullable
    private static ServerPlayer nearestPrey(ServerLevel level, Mob mob, double range) {
        ServerPlayer best = null;
        double bestDist = range * range;
        for (ServerPlayer player : level.players()) {
            double d = player.distanceToSqr(mob);
            if (isValidPrey(player) && d < bestDist) {
                bestDist = d;
                best = player;
            }
        }
        return best;
    }

    /** The almanac's "right now" line while the moon is up. */
    @Nullable
    public static Component statusLine(ServerLevel level) {
        int wave = currentWave(level);
        if (wave <= 0 || !enabled()) {
            return null;
        }
        return Component.translatable("behemothmoon.almanac.wave_now", wave, maxWaves(), (int) Math.round(statBonus(wave) * 100))
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(SCARLET)));
    }
}
