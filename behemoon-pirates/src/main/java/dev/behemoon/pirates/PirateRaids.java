package dev.behemoon.pirates;

import com.mojang.brigadier.CommandDispatcher;
import dev.behemoon.pirates.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/** Coastal raids: now and then a pirate crew lands near a player who lives by the sea. */
public final class PirateRaids {
    private static final String LAST_RAID = "BehemoonPirateRaid";

    private PirateRaids() {}

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 1200 != 0 || !PiratesConfig.RAIDS_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL) return;
        long day = level.getDayTime() / 24000L;
        if (day < PiratesConfig.RAID_MIN_DAY.get()) return;
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator()) continue;
            CompoundTag data = persisted(player);
            if (level.getGameTime() - data.getLong(LAST_RAID) < PiratesConfig.RAID_COOLDOWN.get() * 1200L) continue;
            double chance = PiratesConfig.RAID_CHANCE.get() * (level.isNight() ? 2.0 : 1.0);
            if (player.getRandom().nextDouble() >= chance || !nearCoast(level, player.blockPosition())) continue;
            if (startRaid(level, player, false)) {
                data.putLong(LAST_RAID, level.getGameTime());
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            }
        }
    }

    private static CompoundTag persisted(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    static boolean nearCoast(ServerLevel level, BlockPos pos) {
        int sea = level.getSeaLevel();
        if (pos.getY() < sea - 12 || pos.getY() > sea + 40) return false;
        for (int r = 16; r <= 64; r += 16) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                Holder<Biome> biome = level.getBiome(new BlockPos(pos.getX() + (int) (Math.cos(a) * r), sea, pos.getZ() + (int) (Math.sin(a) * r)));
                if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH)) return true;
            }
        }
        return false;
    }

    /** @return true if a crew landed. */
    public static boolean startRaid(ServerLevel level, ServerPlayer player, boolean force) {
        RandomSource random = level.random;
        BlockPos landing = findLanding(level, player.blockPosition(), random, true);
        if (landing == null && force) landing = findLanding(level, player.blockPosition(), random, false);
        if (landing == null) return false;

        long day = level.getDayTime() / 24000L;
        int min = PiratesConfig.RAID_MIN_SIZE.get();
        int max = Math.max(min, PiratesConfig.RAID_MAX_SIZE.get());
        int count = min + random.nextInt(max - min + 1);
        boolean captain = force ? random.nextBoolean() : day >= PiratesConfig.CAPTAIN_MIN_DAY.get() && random.nextFloat() < 0.35F;

        for (int i = 0; i < count; i++) {
            EntityType<? extends PirateEntity> type = i == 0 && captain ? BehemoonPirates.PIRATE_CAPTAIN.get()
                    : i % 3 == 2 ? BehemoonPirates.PIRATE_GUNNER.get() : BehemoonPirates.PIRATE.get();
            PirateEntity pirate = type.create(level);
            if (pirate == null) continue;
            BlockPos spot = spotNear(level, landing, random);
            pirate.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
            pirate.startRaid(player.blockPosition(), landing);
            level.addFreshEntity(pirate);
        }

        Component message = Component.translatable("message.behemoon_pirates.raid").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(landing, 96.0)) {
                p.sendSystemMessage(message);
                p.playNotifySound(BehemoonPirates.RAID_HORN.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            }
        }
        return true;
    }

    @Nullable
    private static BlockPos findLanding(ServerLevel level, BlockPos center, RandomSource random, boolean shore) {
        for (int i = 0; i < 60; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            int d = 22 + random.nextInt(24);
            int x = center.getX() + (int) (Math.cos(a) * d);
            int z = center.getZ() + (int) (Math.sin(a) * d);
            if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
            BlockPos pos = standable(level, x, z);
            if (pos == null) continue;
            if (shore && !nearWater(level, pos.below(), 6)) continue;
            return pos;
        }
        return null;
    }

    private static BlockPos spotNear(ServerLevel level, BlockPos landing, RandomSource random) {
        for (int i = 0; i < 8; i++) {
            BlockPos pos = standable(level, landing.getX() + random.nextInt(5) - 2, landing.getZ() + random.nextInt(5) - 2);
            if (pos != null && Math.abs(pos.getY() - landing.getY()) <= 3) return pos;
        }
        return landing;
    }

    @Nullable
    private static BlockPos standable(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, pos.below(), Direction.UP)) return null;
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return null;
        if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return null;
        return pos;
    }

    private static boolean nearWater(ServerLevel level, BlockPos pos, int radius) {
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (level.getFluidState(pos.offset(dx, dy, dz)).is(FluidTags.WATER)) return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ /pirates raid (for testing / events)

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pirates").requires(s -> s.hasPermission(2))
                .then(Commands.literal("raid").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    boolean ok = startRaid(player.serverLevel(), player, true);
                    if (ok) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("commands.behemoon_pirates.raid.success"), true);
                        return 1;
                    }
                    ctx.getSource().sendFailure(Component.translatable("commands.behemoon_pirates.raid.failure"));
                    return 0;
                })));
    }
}
