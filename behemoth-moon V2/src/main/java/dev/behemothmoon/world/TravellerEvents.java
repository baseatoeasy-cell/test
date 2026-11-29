package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.entity.CrescentTraveller;
import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Crescent travellers' visits (v2.6). Scouts sent by the People of the Crescent to find a new land, far from the
 * war: every two to four days, each player meets a pair of them (an explorer and a mage with their wheelbarrow)
 * in any dimension except the Overworld - in the Nether, then later in the Aether, the End... Each player has their
 * own meetings, so several pairs can roam the server at once. Half the time they pass close by, half the time far
 * away (a message tells in which direction their lantern glows). They stay a day and a half, then move on: they
 * never stay still for long, for fear that the Lord of the Legions finds them.
 * <p>
 * Monsters that hunt players hunt them too; they kill whatever comes after them.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class TravellerEvents {

    private static final int VIOLET = 0xC9A0FF;

    private TravellerEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getTickCount() % 20 == 0) {
            tick(server);
        }
    }

    private static void tick(MinecraftServer server) {
        if (!BMConfig.getB(BMConfig.TRAVELLERS_ENABLED)) {
            return;
        }
        ServerLevel overworld = server.overworld();
        TravellerData data = TravellerData.get(overworld);
        long now = overworld.getGameTime();
        RandomSource random = overworld.random;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) {
                continue;
            }
            UUID id = player.getUUID();
            Long next = data.next.get(id);
            if (next == null) {
                data.next.put(id, now + (long) ((0.5 + random.nextDouble()) * 24000L)); // the first meeting comes sooner
                data.setDirty();
                continue;
            }
            ServerLevel level = player.serverLevel();
            // v2.15.0: never on Behemoon - the explorers of the Crescent are at home there, they explore the other worlds
            if (now < next || level.dimension().equals(Behemoon.LEVEL)
                    || !BMConfig.explorersAllowedIn(level.dimension().location().toString()) || random.nextInt(90) != 0) {
                continue; // never in the Overworld; once due, they show up within a minute or two in another world
            }
            if (!level.getEntitiesOfClass(CrescentTraveller.class, player.getBoundingBox().inflate(160.0)).isEmpty()) {
                data.next.put(id, now + 1200L); // a pair is already around this player
                data.setDirty();
                continue;
            }
            boolean far = random.nextBoolean();
            boolean met = visit(level, player, far) || visit(level, player, !far);
            data.next.put(id, met ? now + betweenVisits(random) : now + 600L);
            data.setDirty();
        }
    }

    private static long betweenVisits(RandomSource random) {
        double min = BMConfig.getD(BMConfig.TRAVELLERS_MIN_DAYS);
        double max = Math.max(min, BMConfig.getD(BMConfig.TRAVELLERS_MAX_DAYS));
        return (long) ((min + random.nextDouble() * (max - min)) * 24000.0);
    }

    /** Brings the travellers near (18-30 blocks) or far (60-96 blocks) from this player. False if there is no room here. */
    public static boolean visit(ServerLevel level, ServerPlayer player, boolean far) {
        BlockPos at = findSpot(level, player, far, level.random);
        if (at == null) {
            return false;
        }
        CrescentTraveller explorer = ModEntities.CRESCENT_TRAVELLER.get().create(level);
        if (explorer == null) {
            return false;
        }
        // they come along the road, roughly across the player's way
        float yaw = (float) (Mth.atan2(player.getZ() - at.getZ(), player.getX() - at.getX()) * Mth.RAD_TO_DEG) - 90.0F
                + (level.random.nextBoolean() ? 70.0F : -70.0F);
        explorer.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0.0F);
        explorer.setYHeadRot(yaw);
        explorer.setYBodyRot(yaw);
        explorer.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(explorer);
        explorer.setVisit(level.getServer().overworld().getGameTime() + (long) (BMConfig.getD(BMConfig.TRAVELLERS_VISIT_DAYS) * 24000.0));
        if (far) {
            player.sendSystemMessage(Component.translatable("behemothmoon.traveller.far", direction(player, at))
                    .withStyle(s -> s.withColor(VIOLET).withItalic(true)));
        }
        return true;
    }

    /**
     * Every monster that hunts players hunts the travellers too (with the same urgency): the same target goal, aimed at
     * them. Neutral mobs (endermen, zombified piglins...) are left alone.
     */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof net.minecraft.world.entity.Mob mob)
                || !(mob instanceof net.minecraft.world.entity.monster.Enemy) || mob instanceof net.minecraft.world.entity.NeutralMob
                || mob instanceof dev.behemothmoon.entity.TravellerMob) {
            return;
        }
        int priority = -1;
        for (net.minecraft.world.entity.ai.goal.WrappedGoal goal : mob.targetSelector.getAvailableGoals()) {
            if (goal.getGoal() instanceof net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<?>) {
                priority = priority < 0 ? goal.getPriority() : Math.min(priority, goal.getPriority());
            }
        }
        if (priority >= 0) {
            mob.targetSelector.addGoal(priority, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(
                    mob, dev.behemothmoon.entity.TravellerMob.class, true));
        }
    }

    /** "north", "south-east"... from the player toward this spot. */
    private static String direction(ServerPlayer player, BlockPos at) {
        double angle = Math.toDegrees(Math.atan2(at.getX() + 0.5 - player.getX(), -(at.getZ() + 0.5 - player.getZ())));
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[Math.floorMod((int) Math.round(angle / 45.0), 8)];
    }

    /** Solid ground with room for the three of them, not built on, not in a fluid. */
    @Nullable
    private static BlockPos findSpot(ServerLevel level, ServerPlayer player, boolean far, RandomSource random) {
        double min = far ? 60.0 : 18.0;
        double max = far ? 96.0 : 30.0;
        boolean ceiling = level.dimensionType().hasCeiling();
        for (int attempt = 0; attempt < 48; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = min + random.nextDouble() * (max - min);
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            if (!level.hasChunkAt(new BlockPos(x, player.getBlockY(), z))) {
                continue;
            }
            BlockPos spot = null;
            if (!ceiling) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (top > level.getMinBuildHeight() + 1) {
                    spot = new BlockPos(x, top, z);
                }
            } else {
                for (int y = player.getBlockY() + 10; y >= player.getBlockY() - 20 && spot == null; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (fits(level, p)) {
                        spot = p;
                    }
                }
            }
            if (spot == null || !fits(level, spot)) {
                continue;
            }
            if (!far && Math.abs(spot.getY() - player.getY()) > 12) {
                continue; // close by means at the player's level, not on the surface above their cave
            }
            return spot;
        }
        return null;
    }

    private static boolean fits(ServerLevel level, BlockPos pos) {
        return CrescentTraveller.canStand(level, pos) && level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()
                && !EmissaryEvents.isBuilt(level.getBlockState(pos.below())) && level.getFluidState(pos.below()).isEmpty()
                && !level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
    }

    /** Ticks until this player's next meeting (for the command). */
    public static long untilNext(ServerLevel overworld, UUID player) {
        Long next = TravellerData.get(overworld).next.get(player);
        return next == null ? -1L : Math.max(0L, next - overworld.getGameTime());
    }
}
