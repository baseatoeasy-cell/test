package dev.behemothmoon.world;

import dev.behemothmoon.advancement.ModTriggers;
import net.minecraft.resources.ResourceLocation;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.compat.ECBridge;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Server-side brain of the mod. Works on transitions:
 * moon rises -> roar + own spawner; moon ends -> a Happy Day is owed; first daylight -> the Behemoth mobs
 * vanish and the Happy Day starts; dusk -> the Happy Day ends.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class MoonTracker {

    /** Duration of refreshed buffs; above 200 ticks so HUD icons do not blink. */
    private static final int BUFF_TICKS = 220;

    private static volatile boolean behemothActive = false;
    private static volatile boolean happyActive = false;
    private static volatile boolean gloryActive = false;
    private static long currentSerial = 0;
    private static long lastSpawnTick = 0;
    /** True on a Behemoth night (from just before dusk): rain is not allowed. */
    private static boolean holdSkies = false;
    private static final Queue<Entity> PENDING_REMOVAL = new ConcurrentLinkedQueue<>();
    private static final Set<String> WARNED_EFFECTS = new HashSet<>();
    /** Player -> serial of the last Behemoth Moon whose roar they heard. */
    private static final Map<UUID, Long> HEARD_ROAR = new HashMap<>();

    private MoonTracker() {
    }

    // ------------------------------------------------------------------ queries

    public static long dayIndex(Level level) {
        return Math.floorDiv(level.getDayTime(), TimeUtil.DAY_LENGTH);
    }

    public static boolean isOverworld(Level level) {
        return level.dimension() == Level.OVERWORLD;
    }

    /** True while the Behemoth Moon is up in this level (only the Overworld has it). */
    public static boolean isBehemothActive(ServerLevel level) {
        return behemothActive && isOverworld(level);
    }

    /** True during a Happy Day in this level (only the Overworld has it). */
    public static boolean isHappyDay(ServerLevel level) {
        return happyActive && isOverworld(level) && level.isDay();
    }

    /** True when this Happy Day is a Day of Glory: everything it gives is stronger. */
    public static boolean isGloryDay(ServerLevel level) {
        return gloryActive && isHappyDay(level);
    }

    /** v2.38.2-vesh2 - the moon of Vesh was broken in the night: the day is his who broke it. */
    public static void gloire(ServerLevel level) {
        BehemothSavedData data = BehemothSavedData.get(level);
        if (!BMConfig.getB(BMConfig.GLOIRE_ENABLED)) {
            return;
        }
        if (data.happyActive) {
            endHappyDay(level, data);
        }
        data.gloire = gloryActive = true;
        startHappyDay(level, data);
        ModTriggers.awardAll(level, "jour_de_gloire");
    }

    // ------------------------------------------------------------------ main loop

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.level instanceof ServerLevel level) || !isOverworld(level)) {
            return;
        }

        Entity pending;
        while ((pending = PENDING_REMOVAL.poll()) != null) {
            if (!pending.isRemoved()) {
                poof(level, pending);
                pending.discard();
            }
        }

        long time = level.getGameTime();
        if (time % 20 == 0) {
            update(level);
            WatcherEvents.tick(level);
            EmissaryEvents.tick(level);
            holdSkies = shouldHoldSkies(level);
        }
        // Checked every tick so the rain is stopped before it even starts falling (EC drops the moon at rain level 0.2).
        if (holdSkies && (level.getLevelData().isRaining() || level.getLevelData().isThundering())) {
            level.setWeatherParameters(6000 + level.random.nextInt(6000), 0, false, false);
        }
        if (time % 100 == 13) {
            MoonScheduler.tick(level);
        }
        if (behemothActive) {
            // The spawner speeds up with every wave (MoonWaves.intervalTicks).
            int interval = MoonWaves.intervalTicks(Math.max(1, MoonWaves.currentWave(level)));
            if (time - lastSpawnTick >= interval || time < lastSpawnTick) {
                lastSpawnTick = time;
                BehemothSpawner.tick(level, currentSerial);
                BehemothSpawner.tickWave(level, currentSerial);
            }
            if (time % 20 == 11) {
                MoonWaves.tick(level, currentSerial); // wave changes, stat bonus, the hunt
            }
        }
    }

    /** Behemoth Moon up, or due tonight and dusk is near (so a shower cannot cancel its rise). */
    private static boolean shouldHoldSkies(ServerLevel level) {
        if (!BMConfig.getB(BMConfig.CLEAR_SKIES)) {
            return false;
        }
        if (behemothActive || dev.behemothmoon.vesh.LuneVesh.levee(level)) {
            return true;
        }
        if (!ECBridge.available(level)) {
            return false;
        }
        long timeOfDay = Math.floorMod(level.getDayTime(), TimeUtil.DAY_LENGTH);
        if (level.isDay() && timeOfDay < 11000) {
            return false; // daytime: the weather is free
        }
        long day = ECBridge.currentDay(level);
        for (ECBridge.LunarDay entry : ECBridge.forecast(level)) {
            if (entry.day() == day) {
                return BehemothMoon.LUNAR_EVENT_ID.equals(entry.event()) || dev.behemothmoon.vesh.LuneVesh.ID.equals(entry.event());
            }
            if (entry.day() > day) {
                break;
            }
        }
        return false;
    }

    private static boolean moonUpNow(ServerLevel level) {
        if (ECBridge.available(level)) {
            return BehemothMoon.LUNAR_EVENT_ID.equals(ECBridge.currentEvent(level));
        }
        // Fallback: Enhanced Celestials gives our marker effect to players while the moon is up.
        if (level.isDay()) {
            return false;
        }
        MobEffect marker = ModEffects.BEHEMOTH_MOON.get();
        for (ServerPlayer player : level.players()) {
            if (player.hasEffect(marker)) {
                return true;
            }
        }
        return false;
    }

    private static void update(ServerLevel level) {
        BehemothSavedData data = BehemothSavedData.get(level);
        boolean isDay = level.isDay();
        long day = dayIndex(level);
        boolean up = moonUpNow(level);

        // 1. Moon rises (or comes back in the same night after a rain shower).
        if (up && !data.behemothActive) {
            if (data.lastBehemothDay != day) {
                data.moonSerial++;
                data.remember(data.behemothHistory, day);
                data.moonStartTick = level.getGameTime(); // the waves start counting
            }

            data.behemothActive = true;
            data.happyPending = false;
            data.lastBehemothDay = day;
            data.setDirty();
        }
        // 2. Moon ends: a Happy Day is owed (dawn, /time set day, rain...), but ONLY for the Behemoth Moon:
        //    if another moon took its place during the night, no Happy Day follows that other moon.
        if (!up && data.behemothActive) {
            data.behemothActive = false;
            ResourceLocation now = ECBridge.available(level) ? ECBridge.currentEvent(level) : null;
            data.happyPending = isDay || now == null;
            data.setDirty();
        }
        behemothActive = data.behemothActive;
        currentSerial = data.moonSerial;
        if (data.behemothActive && (data.moonStartTick <= 0 || data.moonStartTick > level.getGameTime())) {
            data.moonStartTick = level.getGameTime(); // old save, or a moon from before the waves existed
            data.setDirty();
        }

        if (data.behemothActive) {
            roar(level, data.moonSerial);
            ModTriggers.awardAll(level, "behemoth_moon_seen");
        }

        // 3. First daylight after the moon: sweep + Happy Day.
        if (isDay && data.happyPending) {
            data.happyPending = false;
            ModTriggers.awardAll(level, "survived_behemoth_moon");
            EmissaryEvents.countMoon(level, data); // one more Behemoth Moon fought, for those who fought it
            data.lastBehemothDay = Long.MIN_VALUE; // the next moon is always a new one (even after /time set)
            data.setDirty();
            if (BMConfig.getB(BMConfig.DESPAWN_WHEN_MOON_ENDS)) {
                sweepBehemothMobs(level);
            }
            if (BMConfig.getB(BMConfig.HAPPY_ENABLED)) {
                startHappyDay(level, data);
            }
        }

        // 4. Happy Day running / ending at dusk.
        if (data.happyActive) {
            if (isDay) {
                retryMerchant(level);
                applyHappyEffects(level);
                HappyDayRewards.tick(level, data);
            } else {
                endHappyDay(level, data);
            }
        }
        happyActive = data.happyActive;
        gloryActive = data.gloire;
    }

    private static void roar(ServerLevel level, long serial) {
        for (ServerPlayer player : level.players()) {
            Long heard = HEARD_ROAR.get(player.getUUID());
            if (heard == null || heard != serial) {
                HEARD_ROAR.put(player.getUUID(), serial);
                if (BMConfig.getB(BMConfig.RISE_SOUND)) {
                    float volume = (float) BMConfig.getD(BMConfig.RISE_SOUND_VOLUME);
                    player.playNotifySound(ModSounds.BEHEMOTH_RISE.get(), SoundSource.HOSTILE, volume, 1.0F);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Happy Day

    public static void startHappyDay(ServerLevel level, BehemothSavedData data) {
        data.happyActive = true;
        data.remember(data.happyHistory, dayIndex(level));
        happyActive = true;

        if (data.gloire) {
            glory(level, "behemothmoon.gloire.start_message", true);
        } else {
            broadcast(level, BMConfig.HAPPY_START_MESSAGE, "behemothmoon.happy.start_message", true);
        }

        RandomSource random = level.random;
        for (ServerPlayer player : level.players()) {
            if (BMConfig.getB(BMConfig.HAPPY_HEAL)) {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().eat(20, 1.0F);
            }
            if (BMConfig.getB(BMConfig.HAPPY_SOUND)) {
                player.playNotifySound(ModSounds.HAPPY_DAY.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
            }
            if (BMConfig.getB(BMConfig.HAPPY_FIREWORKS)) {
                launchFireworks(level, player, random);
            }
        }
        HappyDayRewards.begin(level, data);
        if (BMConfig.getB(BMConfig.MERCHANT_ENABLED)) {
            merchantPending = !tryMerchant(level, random);
        }
        applyHappyEffects(level);
        HappyDayRewards.tick(level, data);
    }

    /** True while the Happy Day merchant still has to find a spot (player gliding, no room...): retried every 5 s. */
    private static boolean merchantPending = false;
    private static long nextMerchantTry = 0;

    private static boolean tryMerchant(ServerLevel level, RandomSource random) {
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            // Everywhere (land, sea, sky bases) except underground or while gliding: then he waits.
            if (!player.isSpectator() && player.isAlive() && HappyDayRewards.canReceive(level, player)) {
                candidates.add(player);
            }
        }
        Collections.shuffle(candidates, new java.util.Random(random.nextLong()));
        for (ServerPlayer player : candidates) {
            if (HappyMerchant.visit(level, player, random)) {
                return true;
            }
        }
        return false;
    }

    private static void retryMerchant(ServerLevel level) {
        if (!merchantPending || !BMConfig.getB(BMConfig.MERCHANT_ENABLED) || level.getGameTime() < nextMerchantTry) {
            return;
        }
        nextMerchantTry = level.getGameTime() + 100;
        if (tryMerchant(level, level.random)) {
            merchantPending = false;
        }
    }

    public static void endHappyDay(ServerLevel level, BehemothSavedData data) {
        merchantPending = false;
        data.happyActive = false;
        data.setDirty();
        happyActive = false;
        if (data.gloire) {
            glory(level, "behemothmoon.gloire.end_message", false);
        } else {
            broadcast(level, BMConfig.HAPPY_END_MESSAGE, "behemothmoon.happy.end_message", false);
        }
        data.gloire = gloryActive = false;
        HappyDayRewards.sendMerchantsAway(level); // both merchants leave with the Happy Day
        MobEffect happy = ModEffects.HAPPY_DAY.get();
        for (ServerPlayer player : level.players()) {
            player.removeEffect(happy);
            player.removeEffect(ModEffects.JOUR_DE_GLOIRE.get());
        }
    }

    private static void applyHappyEffects(ServerLevel level) {
        int untilDusk = (int) Math.max(BUFF_TICKS, TimeUtil.ticksUntilNight(level));
        MobEffect happy = gloryActive ? ModEffects.JOUR_DE_GLOIRE.get() : ModEffects.HAPPY_DAY.get();
        List<BMConfig.EffectEntry> effects = gloryActive ? BMConfig.gloryEffects() : BMConfig.happyEffects();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) {
                continue;
            }
            MobEffectInstance current = player.getEffect(happy);
            if (current == null || Math.abs(current.getDuration() - untilDusk) > 100) {
                player.addEffect(new MobEffectInstance(happy, untilDusk, 0, false, false, true));
            }
            for (BMConfig.EffectEntry entry : effects) {
                MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(entry.id());
                if (effect == null) {
                    if (WARNED_EFFECTS.add(entry.raw())) {
                        BehemothMoon.LOGGER.warn("Behemoth Moon: unknown Happy Day effect '{}' (check happy_day.effects in the config)", entry.raw());
                    }
                    continue;
                }
                player.addEffect(new MobEffectInstance(effect, BUFF_TICKS, entry.amplifier(), true, false, true));
            }
        }
    }

    private static void launchFireworks(ServerLevel level, ServerPlayer player, RandomSource random) {
        int[][] palettes = {
                {0xFFCC33, 0xFFF176},
                {0xFF6FB5, 0xFFD1E8},
                {0x4DD0E1, 0xB2EBF2},
                {0xAED581, 0xFFFFFF}
        };
        for (int i = 0; i < 4; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 6.0 + random.nextDouble() * 4.0; // far enough that the bursts never hurt anyone
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);

            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fireworks = rocket.getOrCreateTagElement("Fireworks");
            fireworks.putByte("Flight", (byte) (1 + random.nextInt(2)));
            CompoundTag star = new CompoundTag();
            star.putByte("Type", (byte) random.nextInt(5));
            int[] palette = palettes[random.nextInt(palettes.length)];
            star.putIntArray("Colors", new int[]{palette[0]});
            star.putIntArray("FadeColors", new int[]{palette[1]});
            star.putBoolean("Trail", true);
            star.putBoolean("Flicker", random.nextBoolean());
            ListTag explosions = new ListTag();
            explosions.add(star);
            fireworks.put("Explosions", explosions);

            level.addFreshEntity(new FireworkRocketEntity(level, x + 0.5, y + 0.5, z + 0.5, rocket));
        }
    }

    private static void glory(ServerLevel level, String key, boolean bold) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!Behemoon.is(player.level())) {
                player.sendSystemMessage(Component.translatable(key).withStyle(s -> s.withColor(0xFF6A8E).withBold(bold)));
            }
        }
    }

    private static void broadcast(ServerLevel level, net.minecraftforge.common.ForgeConfigSpec.ConfigValue<String> message,
                                  String key, boolean bold) {
        String raw = BMConfig.get(message);
        if (raw == null || raw.isBlank()) {
            return;
        }
        int color = BMConfig.rgb(BMConfig.get(BMConfig.HAPPY_COLOR), 0xFFCC33);
        MutableComponent text = BMConfig.text(message, key)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color)).withBold(bold));
        // nobody hears of the Happy Day up on Behemoon (v2.11.0)
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!Behemoon.is(player.level())) {
                player.sendSystemMessage(text);
            }
        }
    }

    // ------------------------------------------------------------------ Behemoth mobs

    /** Behemoth mob that must go: from an older moon, or the moon is over. Name-tagged mobs are kept. */
    private static boolean isExpiredBehemothMob(ServerLevel overworld, Entity entity) {
        if (!(entity instanceof Mob mob) || mob.hasCustomName() || mob.isPersistenceRequired()) {
            return false;
        }
        CompoundTag tag = entity.getPersistentData();
        if (tag.contains(BehemothSpawner.TAG_LEGACY)) {
            return true;
        }
        if (!tag.contains(BehemothSpawner.TAG_MOON)) {
            return false;
        }
        // Read the saved state (not the cached one): chunks can load before the server has fully started.
        BehemothSavedData data = BehemothSavedData.get(overworld);
        return !data.behemothActive || tag.getLong(BehemothSpawner.TAG_MOON) != data.moonSerial;
    }

    public static int sweepBehemothMobs(ServerLevel level) {
        List<Entity> expired = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (isExpiredBehemothMob(level, entity)) {
                expired.add(entity);
            }
        }
        for (Entity entity : expired) {
            poof(level, entity);
            entity.discard();
        }
        if (!expired.isEmpty()) {
            BehemothMoon.LOGGER.info("Behemoth Moon: {} heavy hitters vanished", expired.size());
        }
        return expired.size();
    }

    private static void poof(ServerLevel level, Entity entity) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(),
                20, entity.getBbWidth() / 2.0, entity.getBbHeight() / 2.0, entity.getBbWidth() / 2.0, 0.02);
    }

    // ------------------------------------------------------------------ spawn hooks

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) {
            return;
        }
        ServerLevel level = event.getLevel().getLevel();
        if (event.getEntity().getType().getCategory() != MobCategory.MONSTER) {
            return;
        }
        // ONLY two cases block natural hostile spawns; every other night (Blue, Blood, Harvest, Super, ordinary...)
        // is left completely alone.
        // 1. The Behemoth Moon: only our own spawner (MobSpawnType.EVENT) may add hostile mobs.
        if (isBehemothActive(level)) {
            event.setSpawnCancelled(true);
            blockedSpawns++;
            return;
        }
        // 2. The Happy Day (daytime only).
        if (BMConfig.getB(BMConfig.HAPPY_BLOCK_HOSTILES) && isHappyDay(level)) {
            event.setSpawnCancelled(true);
            blockedSpawns++;
        }
    }

    /** Natural hostile spawns this mod cancelled since the current moon / Happy Day began (for /behemothmoon status). */
    private static long blockedSpawns = 0;
    private static String blockingState = "";

    public static long blockedSpawns(ServerLevel level) {
        String state = isBehemothActive(level) ? "moon" : isHappyDay(level) ? "happy" : "none";
        if (!state.equals(blockingState)) {
            blockingState = state;
            blockedSpawns = 0;
        }
        return blockedSpawns;
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isOverworld(level)) {
            return;
        }
        BehemothSpawner.tagIfSpawning(event.getEntity());
        // A Happy Day merchant left in a chunk that was unloaded at dusk: gone when the chunk loads again.
        if (event.loadedFromDisk() && event.getEntity().getPersistentData().getBoolean(HappyMerchant.TAG)
                && !BehemothSavedData.get(level).happyActive) {
            PENDING_REMOVAL.add(event.getEntity());
        }
        // Behemoth mobs sitting in chunks that were unloaded when the moon ended vanish when the chunk loads again.
        if (event.loadedFromDisk() && BMConfig.getB(BMConfig.DESPAWN_WHEN_MOON_ENDS) && isExpiredBehemothMob(level, event.getEntity())) {
            PENDING_REMOVAL.add(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        double multiplier = 1.0;
        if (BehemothSpawner.isBehemothMob(entity)) {
            multiplier *= BMConfig.getD(BMConfig.BEHEMOTH_XP_MULTIPLIER);
        }
        Player killer = event.getAttackingPlayer();
        if (killer != null && isHappyDay(level)) {
            multiplier *= BMConfig.getD(isGloryDay(level) ? BMConfig.GLOIRE_XP : BMConfig.HAPPY_XP_MULTIPLIER);
        }
        if (multiplier != 1.0) {
            event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * multiplier));
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        BehemothSavedData data = BehemothSavedData.get(event.getServer().overworld());
        behemothActive = data.behemothActive;
        happyActive = data.happyActive;
        gloryActive = data.gloire;
        currentSerial = data.moonSerial;
        SpawnReport.logReport();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        behemothActive = false;
        happyActive = false;
        gloryActive = false;
        currentSerial = 0;
        lastSpawnTick = 0;
        holdSkies = false;
        MoonWaves.reset();
        WatcherEvents.reset();
        PENDING_REMOVAL.clear();
        WARNED_EFFECTS.clear();
        HEARD_ROAR.clear();
        BehemothSpawner.reset();
    }

    /** Happy Day controls for the command. */
    public static boolean commandStartHappyDay(ServerLevel overworld) {
        if (!overworld.isDay()) {
            return false;
        }
        BehemothSavedData data = BehemothSavedData.get(overworld);
        if (!data.happyActive) {
            sweepBehemothMobs(overworld);
            startHappyDay(overworld, data);
        } else {
            HappyDayRewards.begin(overworld, data); // test again: fresh rewards, new visit
            HappyDayRewards.tick(overworld, data);
        }
        return true;
    }

    public static void commandStopHappyDay(ServerLevel overworld) {
        BehemothSavedData data = BehemothSavedData.get(overworld);
        if (data.happyActive) {
            endHappyDay(overworld, data);
        }
    }

}
