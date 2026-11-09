package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.WanderingTrader;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Server-side brain of the mod:
 * - notices the Behemoth Moon (Enhanced Celestials gives players our marker effect while it is up),
 * - plays the boss roar, tags the mobs it spawns, removes them at dawn,
 * - runs the Happy Day the morning after.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class MoonTracker {

    public static final long DAY_LENGTH = 24000L;
    /** On mobs: day index of the Behemoth night that spawned them. */
    public static final String TAG_NIGHT = "behemothmoon_night";
    /** Duration of refreshed buffs; above 200 ticks so HUD icons do not blink. */
    private static final int BUFF_TICKS = 220;

    private static volatile boolean behemothActive = false;
    private static final Queue<Entity> PENDING_REMOVAL = new ConcurrentLinkedQueue<>();
    private static final Set<String> WARNED_EFFECTS = new HashSet<>();
    /** Player -> day index of the last roar they heard (kept across deaths, reset on restart). */
    private static final Map<UUID, Long> HEARD_ROAR = new HashMap<>();

    private MoonTracker() {
    }

    // ------------------------------------------------------------------ queries

    public static long dayIndex(Level level) {
        return Math.floorDiv(level.getDayTime(), DAY_LENGTH);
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
        if (!isOverworld(level) || !level.isDay()) {
            return false;
        }
        return BehemothSavedData.get(level).happyDay == dayIndex(level);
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

        if (level.getGameTime() % 20 == 0) {
            tickOverworld(level);
        }
    }

    private static void tickOverworld(ServerLevel level) {
        BehemothSavedData data = BehemothSavedData.get(level);
        long day = dayIndex(level);
        boolean isDay = level.isDay();
        MobEffect marker = ModEffects.BEHEMOTH_MOON.get();

        // 1. Is the Behemoth Moon up?
        boolean active = false;
        if (!isDay) {
            for (ServerPlayer player : level.players()) {
                if (!player.hasEffect(marker)) {
                    continue;
                }
                active = true;
                Long heard = HEARD_ROAR.get(player.getUUID());
                if (heard == null || heard != day) {
                    HEARD_ROAR.put(player.getUUID(), day);
                    if (BMConfig.getB(BMConfig.RISE_SOUND)) {
                        float volume = (float) BMConfig.getD(BMConfig.RISE_SOUND_VOLUME);
                        player.playNotifySound(ModSounds.BEHEMOTH_RISE.get(), SoundSource.HOSTILE, volume, 1.0F);
                    }
                }
            }
        }
        behemothActive = active;
        if (active && data.lastBehemothDay != day) {
            data.lastBehemothDay = day;
            data.setDirty();
        }

        // 2. Dawn: the Behemoth's mobs vanish.
        if (data.lastSweepDay != day) {
            data.lastSweepDay = day;
            data.setDirty();
            if (BMConfig.getB(BMConfig.DESPAWN_AT_DAWN)) {
                sweepBehemothMobs(level, day);
            }
        }

        // 3. Happy Day.
        if (isDay && data.lastBehemothDay != Long.MIN_VALUE && data.lastBehemothDay + 1 == day && data.happyRolledDay != day) {
            data.happyRolledDay = day;
            data.setDirty();
            if (BMConfig.getB(BMConfig.HAPPY_ENABLED) && level.random.nextDouble() < BMConfig.getD(BMConfig.HAPPY_CHANCE)) {
                startHappyDay(level, data, day);
            }
        }
        if (data.happyDay == day) {
            if (isDay) {
                applyHappyEffects(level);
            } else if (data.happyEndAnnouncedDay != day) {
                endHappyDay(level, data, day);
            }
        }
    }

    // ------------------------------------------------------------------ Happy Day

    public static void startHappyDay(ServerLevel level, BehemothSavedData data, long day) {
        data.happyDay = day;
        data.happyRolledDay = day;
        data.setDirty();

        broadcast(level, BMConfig.get(BMConfig.HAPPY_START_MESSAGE), true);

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
        if (BMConfig.getB(BMConfig.HAPPY_TRADER) && !level.players().isEmpty()) {
            spawnTrader(level, level.players().get(random.nextInt(level.players().size())), random);
        }
        applyHappyEffects(level);
    }

    public static void endHappyDay(ServerLevel level, BehemothSavedData data, long day) {
        data.happyEndAnnouncedDay = day;
        data.setDirty();
        broadcast(level, BMConfig.get(BMConfig.HAPPY_END_MESSAGE), false);
        MobEffect happy = ModEffects.HAPPY_DAY.get();
        for (ServerPlayer player : level.players()) {
            player.removeEffect(happy);
        }
    }

    /** Stops a Happy Day early (command). */
    public static void stopHappyDay(ServerLevel level) {
        BehemothSavedData data = BehemothSavedData.get(level);
        long day = dayIndex(level);
        if (data.happyDay == day) {
            data.happyDay = Long.MIN_VALUE;
            endHappyDay(level, data, day);
        }
    }

    private static void applyHappyEffects(ServerLevel level) {
        int untilDusk = (int) Math.max(BUFF_TICKS, 12500L - Math.floorMod(level.getDayTime(), DAY_LENGTH));
        MobEffect happy = ModEffects.HAPPY_DAY.get();
        List<BMConfig.EffectEntry> effects = BMConfig.happyEffects();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive()) {
                continue;
            }
            if (!player.hasEffect(happy)) {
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

    private static void spawnTrader(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (!level.canSeeSky(player.blockPosition())) {
            return; // player underground: no good spot for a visitor
        }
        double angle = random.nextDouble() * Math.PI * 2.0;
        BlockPos around = BlockPos.containing(player.getX() + Math.cos(angle) * 6.0, player.getY(), player.getZ() + Math.sin(angle) * 6.0);
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around);
        WanderingTrader trader = EntityType.WANDERING_TRADER.spawn(level, pos, MobSpawnType.EVENT);
        if (trader != null) {
            trader.setDespawnDelay(12000);
        }
    }

    private static void broadcast(ServerLevel level, String message, boolean bold) {
        if (message == null || message.isBlank()) {
            return;
        }
        int color = BMConfig.rgb(BMConfig.get(BMConfig.HAPPY_COLOR), 0xFFCC33);
        MutableComponent text = Component.literal(message)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color)).withBold(bold));
        level.getServer().getPlayerList().broadcastSystemMessage(text, false);
    }

    // ------------------------------------------------------------------ Behemoth mobs

    private static boolean isExpiredBehemothMob(Entity entity, long day) {
        if (!(entity instanceof Mob mob) || mob.hasCustomName() || mob.isPersistenceRequired()) {
            return false; // name-tagged / persistent mobs are kept
        }
        CompoundTag tag = entity.getPersistentData();
        return tag.contains(TAG_NIGHT) && tag.getLong(TAG_NIGHT) < day;
    }

    private static void sweepBehemothMobs(ServerLevel level, long day) {
        List<Entity> expired = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (isExpiredBehemothMob(entity, day)) {
                expired.add(entity);
            }
        }
        for (Entity entity : expired) {
            poof(level, entity);
            entity.discard();
        }
        if (!expired.isEmpty()) {
            BehemothMoon.LOGGER.debug("Behemoth Moon: {} heavy hitters vanished at dawn", expired.size());
        }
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
        Mob mob = event.getEntity();

        if (BMConfig.getB(BMConfig.HAPPY_BLOCK_HOSTILES) && mob.getType().getCategory() == MobCategory.MONSTER && isHappyDay(level)) {
            event.setSpawnCancelled(true);
            return;
        }
        if (isBehemothActive(level)) {
            mob.getPersistentData().putLong(TAG_NIGHT, dayIndex(level));
        }
    }

    /** Behemoth mobs sitting in chunks that were unloaded at dawn vanish when the chunk loads again. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || !isOverworld(level)) {
            return;
        }
        if (BMConfig.getB(BMConfig.DESPAWN_AT_DAWN) && isExpiredBehemothMob(event.getEntity(), dayIndex(level))) {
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
        if (entity.getPersistentData().contains(TAG_NIGHT)) {
            multiplier *= BMConfig.getD(BMConfig.BEHEMOTH_XP_MULTIPLIER);
        }
        Player killer = event.getAttackingPlayer();
        if (killer != null && isHappyDay(level)) {
            multiplier *= BMConfig.getD(BMConfig.HAPPY_XP_MULTIPLIER);
        }
        if (multiplier != 1.0) {
            event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * multiplier));
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        SpawnReport.logReport();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        behemothActive = false;
        PENDING_REMOVAL.clear();
        WARNED_EFFECTS.clear();
        HEARD_ROAR.clear();
    }
}
