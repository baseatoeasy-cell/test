package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The boosted Wandering Trader that visits on Happy Days, selling items from the modpack. */
public final class HappyMerchant {

    public static final String TAG = "behemothmoon_merchant";

    private HappyMerchant() {
    }

    public static boolean isItemKnown(ResourceLocation id) {
        return ForgeRegistries.ITEMS.containsKey(id) && ForgeRegistries.ITEMS.getValue(id) != Items.AIR;
    }

    @Nullable
    private static MerchantOffer toOffer(BMConfig.TradeEntry entry) {
        if (!isItemKnown(entry.result()) || !isItemKnown(entry.price())) {
            return null;
        }
        if (entry.result().getNamespace().equals(BehemothMoon.MOD_ID)) {
            return null; // the mod's own items are sold by the Moon Merchant only
        }
        Item result = ForgeRegistries.ITEMS.getValue(entry.result());
        Item price = ForgeRegistries.ITEMS.getValue(entry.price());
        if (result == null || price == null) {
            return null;
        }
        ItemStack resultStack = new ItemStack(result, Math.min(entry.resultCount(), result.getMaxStackSize()));
        ItemStack priceStack = new ItemStack(price, Math.min(entry.priceCount(), price.getMaxStackSize()));
        // priceMultiplier 0: no price increase when sold often; the Happy Day is generous.
        return new MerchantOffer(priceStack, resultStack, entry.maxUses(), 10, 0.0F);
    }

    /**
     * Spawns the merchant near the player. Returns false if there was no good spot (the caller retries later).
     * <ul>
     *     <li>Player in or on water: the merchant rows up in a boat.</li>
     *     <li>Otherwise: a free spot on the player's own level (works on sky bases, pillars, towers), else the
     *     ground nearby; with no floor at all around the player (a pillar, a jetpack...), he floats at their side,
     *     carried by the Happy Day's light. While the player is gliding there is no spot: try again when they land.</li>
     * </ul>
     */
    public static boolean visit(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (BehemothSpawner.isAtSea(level, player)) {
            return visitByBoat(level, player, random);
        }
        if (player.isFallFlying()) {
            return false;
        }
        BlockPos near = standableNear(level, player.blockPosition(), random);
        if (near != null && spawnAt(level, near, random)) {
            return true;
        }
        if (BehemothSpawner.isHighUp(level, player) && floatNear(level, player, random)) {
            return true;
        }
        if (!level.canSeeSky(player.blockPosition())) {
            return floatNear(level, player, random);
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            BlockPos around = BlockPos.containing(player.getX() + Math.cos(angle) * 6.0, player.getY(), player.getZ() + Math.sin(angle) * 6.0);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around);
            if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.below()).isEmpty()) {
                continue;
            }
            if (spawnAt(level, pos, random)) {
                return true;
            }
        }
        return floatNear(level, player, random);
    }

    /** No floor around the player: the merchant floats at their side (no gravity, he stays put). */
    private static boolean floatNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = 2.5 + random.nextDouble() * 1.5;
            double x = player.getX() + Math.cos(angle) * r;
            double z = player.getZ() + Math.sin(angle) * r;
            if (!level.noCollision(EntityType.WANDERING_TRADER.getAABB(x, player.getY(), z))) {
                continue;
            }
            WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
            if (trader == null) {
                return false;
            }
            trader.moveTo(x, player.getY(), z, random.nextFloat() * 360.0F, 0.0F);
            trader.finalizeSpawn(level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.EVENT, null, null);
            trader.setNoGravity(true);
            level.addFreshEntity(trader);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, x, player.getY() + 1.0, z, 20, 0.4, 0.6, 0.4, 0.02);
            setUp(level, trader, random);
            return true;
        }
        return false;
    }

    private static boolean spawnAt(ServerLevel level, BlockPos pos, RandomSource random) {
        WanderingTrader trader = EntityType.WANDERING_TRADER.spawn(level, pos, MobSpawnType.EVENT);
        if (trader == null) {
            return false;
        }
        setUp(level, trader, random);
        return true;
    }

    /** A free spot 3 to 7 blocks from the player, at about the same height, with solid ground and room to stand. */
    private static BlockPos standableNear(ServerLevel level, BlockPos center, RandomSource random) {
        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = 3.0 + random.nextDouble() * 4.0;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * r);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * r);
            for (int dy = 0; dy <= 4; dy++) {
                for (int sign : new int[]{1, -1}) {
                    BlockPos pos = new BlockPos(x, center.getY() + dy * sign, z);
                    if (isStandable(level, pos)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isStandable(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty() && level.getFluidState(below).isEmpty();
    }

    /** At sea: an oak boat with the merchant aboard, on the water next to the player. */
    private static boolean visitByBoat(ServerLevel level, ServerPlayer player, RandomSource random) {
        for (int attempt = 0; attempt < 30; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = 4.0 + random.nextDouble() * 4.0;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * r);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * r);
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            BlockPos water = new BlockPos(x, top, z);
            if (!level.getFluidState(water).is(FluidTags.WATER) || !level.getBlockState(water.above()).isAir()
                    || !level.getBlockState(water.above(2)).isAir()) {
                continue;
            }
            Boat boat = new Boat(level, x + 0.5, top + 1.0, z + 0.5);
            boat.setYRot(random.nextFloat() * 360.0F);
            if (!level.noCollision(boat)) {
                continue;
            }
            WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
            if (trader == null) {
                return false;
            }
            trader.moveTo(x + 0.5, top + 1.0, z + 0.5, boat.getYRot(), 0.0F);
            trader.finalizeSpawn(level, level.getCurrentDifficultyAt(water), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(boat);
            level.addFreshEntity(trader);
            trader.startRiding(boat, true);
            setUp(level, trader, random);
            return true;
        }
        return false;
    }

    private static void setUp(ServerLevel level, WanderingTrader trader, RandomSource random) {
        trader.getPersistentData().putBoolean(TAG, true);
        int color = BMConfig.rgb(BMConfig.get(BMConfig.HAPPY_COLOR), 0xFFCC33);
        trader.setCustomName(BMConfig.text(BMConfig.MERCHANT_NAME, "behemothmoon.merchant.name")
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color)).withBold(true)));
        trader.setCustomNameVisible(true);
        // Stays until dusk (+ a short margin), then leaves like any wandering trader.
        trader.setDespawnDelay((int) Math.max(2400, TimeUtil.ticksUntilNight(level) + 1200));

        MerchantOffers offers = trader.getOffers(); // generates the vanilla offers first...
        offers.clear(); // ...which are replaced by the Happy Day ones
        for (BMConfig.TradeEntry entry : BMConfig.guaranteedTrades()) {
            MerchantOffer offer = toOffer(entry);
            if (offer != null) {
                offers.add(offer);
            }
        }
        List<BMConfig.TradeEntry> pool = new ArrayList<>(BMConfig.poolTrades());
        Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        int wanted = BMConfig.getI(BMConfig.MERCHANT_RANDOM_OFFERS);
        for (BMConfig.TradeEntry entry : pool) {
            if (wanted <= 0) {
                break;
            }
            MerchantOffer offer = toOffer(entry);
            if (offer != null) {
                offers.add(offer);
                wanted--;
            }
        }
        if (offers.isEmpty()) {
            BehemothMoon.LOGGER.warn("Behemoth Moon: the Happy Day merchant has no valid offer (check happy_day.merchant in the config)");
        }
    }

    /** Config entries whose items are missing from the pack, for /behemothmoon check. */
    public static List<BMConfig.TradeEntry> invalidEntries() {
        List<BMConfig.TradeEntry> out = new ArrayList<>();
        List<BMConfig.TradeEntry> all = new ArrayList<>(BMConfig.guaranteedTrades());
        all.addAll(BMConfig.poolTrades());
        for (BMConfig.TradeEntry entry : all) {
            if (!isItemKnown(entry.result()) || !isItemKnown(entry.price())) {
                out.add(entry);
            }
        }
        return out;
    }
}
