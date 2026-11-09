package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import net.minecraft.core.BlockPos;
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

    /** Spawns the merchant near the player (outdoors only). */
    public static void visit(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (!level.canSeeSky(player.blockPosition())) {
            return; // underground: no good spot for a visitor
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            BlockPos around = BlockPos.containing(player.getX() + Math.cos(angle) * 6.0, player.getY(), player.getZ() + Math.sin(angle) * 6.0);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around);
            if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.below()).isEmpty()) {
                continue;
            }
            WanderingTrader trader = EntityType.WANDERING_TRADER.spawn(level, pos, MobSpawnType.EVENT);
            if (trader != null) {
                setUp(level, trader, random);
                return;
            }
        }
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
        if (BMConfig.getB(BMConfig.MERCHANT_LUNAR_BOOK) && BMConfig.getB(BMConfig.ENCHANTS_IN_TRADES)) {
            int bookLevel = BMConfig.getI(BMConfig.MERCHANT_LUNAR_BOOK_LEVEL);
            offers.add(new MerchantOffer(new ItemStack(Items.EMERALD, 16 + 12 * bookLevel), new ItemStack(Items.BOOK),
                    ArsenalEvents.lunarBook(random, bookLevel), 1, 30, 0.0F));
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
