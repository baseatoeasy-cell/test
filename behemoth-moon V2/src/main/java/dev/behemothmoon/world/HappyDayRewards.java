package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.entity.MoonMerchant;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.network.MoonMerchantView;
import dev.behemothmoon.registry.ModEnchantments;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What the Happy Day gives back for the night each player went through:
 * <ul>
 *     <li>the kills of Behemoth Moon monsters are counted per player, and give a tier (1 to 4);</li>
 *     <li>at dawn, the Moon mends their worn armor (25 / 50 / 75 / 100 % by tier), with a chat message;</li>
 *     <li>the Moon Merchant comes down next to each player (except underground: he waits until they come up),
 *     with a gift that depends on the tier, and his shop.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class HappyDayRewards {

    private static final int VIOLET = 0xD98CFF;
    private static final int GOLD = 0xFFD86B;
    private static final String[] TIER_KEYS = {"survivor", "fighter", "champion", "legend"};

    private HappyDayRewards() {
    }

    // ------------------------------------------------------------------ kills and tiers

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !MoonTracker.isOverworld(level)
                || !entity.getPersistentData().contains(BehemothSpawner.TAG_MOON)) {
            return;
        }
        BehemothSavedData data = BehemothSavedData.get(level);
        if (!data.behemothActive || entity.getPersistentData().getLong(BehemothSpawner.TAG_MOON) != data.moonSerial) {
            return;
        }
        Entity source = event.getSource().getEntity();
        ServerPlayer player = source instanceof ServerPlayer p ? p : entity.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (player == null) {
            return;
        }
        if (data.killSerial != data.moonSerial) {
            data.killSerial = data.moonSerial;
            data.kills.clear();
        }
        data.kills.merge(player.getUUID(), 1, Integer::sum);
        data.setDirty();
        if (BehemothSpawner.isInCave(level, player)) {
            ModTriggers.award(player, "nowhere_to_hide");
        }
    }

    public static int tier(int kills) {
        int tier = 1;
        for (int i = 0; i < 3; i++) {
            if (kills >= BMConfig.tierValue(BMConfig.KILL_TIERS, i + 1, new int[]{20, 45, 80}[i])) {
                tier = i + 2;
            }
        }
        return tier;
    }

    /** On a Day of Glory everyone is a legend. */
    private static int tierOf(BehemothSavedData data, UUID id) {
        return data.gloire ? 4 : tier(data.killsOf(id));
    }

    public static Component tierName(int tier) {
        return Component.translatable("behemothmoon.tier." + TIER_KEYS[Mth.clamp(tier, 1, 4) - 1]);
    }

    // ------------------------------------------------------------------ the Happy Day

    /** Dawn of a Happy Day: a fresh set of rewards for the moon that just ended. */
    public static void begin(ServerLevel level, BehemothSavedData data) {
        data.resetRewards(data.moonSerial);
    }

    /** Every second of the Happy Day: armor mended at once, the Moon Merchant as soon as there is room for him. */
    public static void tick(ServerLevel level, BehemothSavedData data) {
        if (data.rewardSerial != data.moonSerial) {
            data.resetRewards(data.moonSerial);
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) {
                continue;
            }
            UUID id = player.getUUID();
            if (!data.repaired.contains(id)) {
                data.repaired.add(id);
                data.setDirty();
                if (BMConfig.getB(BMConfig.HAPPY_REPAIR)) {
                    repair(level, player, data.killsOf(id));
                }
            }
            if (BMConfig.getB(BMConfig.MOON_MERCHANT_ENABLED) && !data.moonVisited.contains(id)
                    && (level.getGameTime() + id.hashCode()) % 40 < 20 && canReceive(level, player)
                    && MoonMerchant.arrive(level, player)) {
                data.moonVisited.add(id);
                data.setDirty();
            }
        }
    }

    /** Underground, or gliding: no visitor for now (he comes as soon as they are back up / have landed). */
    public static boolean canReceive(ServerLevel level, ServerPlayer player) {
        return !player.isFallFlying() && !BehemothSpawner.isInCave(level, player);
    }

    /** Dusk: both merchants leave. */
    public static int sendMerchantsAway(ServerLevel level) {
        List<Entity> leaving = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof MoonMerchant || entity.getPersistentData().getBoolean(HappyMerchant.TAG)) {
                leaving.add(entity);
            }
        }
        for (Entity entity : leaving) {
            if (entity instanceof MoonMerchant merchant) {
                merchant.leave();
            } else {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, entity.getX(), entity.getY() + 1.0, entity.getZ(), 20, 0.4, 0.6, 0.4, 0.0);
                if (entity.getVehicle() != null) {
                    entity.getVehicle().discard(); // his boat goes with him
                }
                entity.discard();
            }
        }
        return leaving.size();
    }

    // ------------------------------------------------------------------ armor

    private static void repair(ServerLevel level, ServerPlayer player, int kills) {
        boolean gloire = BehemothSavedData.get(level).gloire;
        int tier = gloire ? 4 : tier(kills);
        int percent = gloire ? 100 : BMConfig.tierValue(BMConfig.REPAIR_PERCENTS, tier, 25 * tier);
        boolean wearsArmor = false;
        int mended = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) {
                continue;
            }
            wearsArmor = true;
            if (!stack.isDamaged() || percent <= 0) {
                continue;
            }
            int restore = (int) Math.ceil(stack.getMaxDamage() * percent / 100.0);
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - restore));
            mended++;
        }
        MutableComponent message;
        if (!wearsArmor) {
            message = Component.translatable("behemothmoon.repair.none", percent);
        } else if (mended == 0) {
            message = Component.translatable("behemothmoon.repair.intact");
        } else {
            message = Component.translatable("behemothmoon.repair.done", percent, mended);
            level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.4, 0.8, 0.4, 0.5);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (percent >= 100) {
                ModTriggers.award(player, "mended_by_moon");
            }
        }
        player.sendSystemMessage(Component.literal("☾ ").append(message).withStyle(s -> s.withColor(VIOLET)));
        if (gloire) {
            return;
        }
        player.sendSystemMessage(Component.translatable("behemothmoon.repair.night", kills, tier, tierName(tier))
                .withStyle(s -> s.withColor(0xB9A6D6).withItalic(true)));
    }

    // ------------------------------------------------------------------ the Moon Merchant

    /** When he lands: a few words for the player he came for. */
    public static void greet(ServerLevel level, ServerPlayer player, MoonMerchant merchant) {
        BehemothSavedData data = BehemothSavedData.get(level);
        int kills = data.killsOf(player.getUUID());
        int tier = tier(kills);
        player.sendSystemMessage(Component.literal("[").append(merchant.getDisplayName()).append("] ")
                .append(Component.translatable("behemothmoon.moon_merchant.landed." + (data.gloire ? "gloire" : TIER_KEYS[tier - 1]), player.getDisplayName(), kills)
                        .withStyle(s -> s.withColor(0xE9DDFF)))
                .withStyle(s -> s.withColor(VIOLET)));
        player.sendSystemMessage(Component.translatable("behemothmoon.moon_merchant.hint").withStyle(s -> s.withColor(0x9C8AB8).withItalic(true)));
    }

    public static void open(ServerPlayer player, MoonMerchant merchant) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ModTriggers.award(player, "moon_merchant");
        BMNetwork.openMoonMerchant(player, view(level, player, merchant));
    }

    /** A button of the screen: 0 = take the gift, 1 = buy an offer, 2 = buy a lunar book. */
    public static void action(ServerPlayer player, int entityId, int action, int index) {
        if (!(player.level() instanceof ServerLevel level) || !(level.getEntity(entityId) instanceof MoonMerchant merchant)
                || merchant.isFalling() || player.distanceToSqr(merchant) > 8 * 8 || !MoonTracker.isHappyDay(level)) {
            return;
        }
        BehemothSavedData data = BehemothSavedData.get(level);
        UUID id = player.getUUID();
        switch (action) {
            case 0 -> claimGift(level, player, data);
            case 1 -> buyOffer(level, player, data, index);
            case 2 -> buyBook(level, player, data, index);
            default -> {
            }
        }
        BMNetwork.openMoonMerchant(player, view(level, player, merchant));
        if (data.giftClaimed.contains(id) && action == 0) {
            level.broadcastEntityEvent(merchant, MoonMerchant.EVENT_GREET);
        }
    }

    private static MoonMerchantView view(ServerLevel level, ServerPlayer player, MoonMerchant merchant) {
        BehemothSavedData data = BehemothSavedData.get(level);
        UUID id = player.getUUID();
        int kills = data.killsOf(id);
        int tier = tierOf(data, id);
        List<Component> speech = new ArrayList<>();
        speech.add(Component.translatable("behemothmoon.moon_merchant.speech." + TIER_KEYS[tier - 1], player.getDisplayName()));
        speech.add(data.gloire ? Component.translatable("behemothmoon.moon_merchant.speech.gloire") : Component.translatable("behemothmoon.moon_merchant.speech.kills", kills));
        List<ItemStack> gift = data.giftClaimed.contains(id) ? List.of() : giftFor(level, player, data, tier);
        List<MoonMerchantView.Offer> offers = new ArrayList<>();
        List<BMConfig.TradeEntry> shop = BMConfig.moonShop();
        for (int i = 0; i < shop.size(); i++) {
            BMConfig.TradeEntry entry = shop.get(i);
            Item result = item(entry.result());
            Item price = item(entry.price());
            if (result == null || price == null) {
                offers.add(new MoonMerchantView.Offer(ItemStack.EMPTY, ItemStack.EMPTY, 0)); // keeps the indices
                continue;
            }
            int used = data.shopUses.getOrDefault(id + "/" + i, 0);
            offers.add(new MoonMerchantView.Offer(new ItemStack(result, Math.min(entry.resultCount(), result.getMaxStackSize())),
                    new ItemStack(price, Math.min(entry.priceCount(), price.getMaxStackSize())), Math.max(0, entry.maxUses() - used)));
        }
        List<ItemStack> books = BMConfig.getB(BMConfig.MERCHANT_LUNAR_BOOK) ? books() : List.of();
        return new MoonMerchantView(merchant.getId(), merchant.getDisplayName(), speech, kills, tier, gift,
                data.giftClaimed.contains(id), offers, books, bookPrice(), data.bookBought.contains(id));
    }

    @javax.annotation.Nullable
    private static Item item(ResourceLocation id) {
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || item == Items.AIR ? null : item;
    }

    // ------------------------------------------------------------------ gift

    private static List<ItemStack> giftFor(ServerLevel level, ServerPlayer player, BehemothSavedData data, int tier) {
        List<ItemStack> gift = data.gifts.get(player.getUUID());
        if (gift == null) {
            gift = rollGift(level.random, tier);
            data.gifts.put(player.getUUID(), gift);
            data.setDirty();
        }
        return gift;
    }

    private static List<ItemStack> rollGift(RandomSource random, int tier) {
        List<ItemStack> out = new ArrayList<>();
        int shards = BMConfig.tierValue(BMConfig.GIFT_SHARDS, tier, 3 * tier);
        if (shards > 0) {
            out.add(new ItemStack(ModItems.BEHEMOTH_SHARD.get(), shards));
        }
        if (tier >= 3) {
            out.add(new ItemStack(ModItems.BEHEMOTH_INGOT.get(), tier - 2));
        }
        if (tier >= 2) {
            out.add(ArsenalEvents.randomLunarBook(random, tier < 4));
        }
        if (tier >= 4) {
            Item seal = item(BehemothMoon.id("seal_behemoth_moon"));
            if (seal != null) {
                out.add(new ItemStack(seal));
            }
        }
        // items drawn from the tier's list (no duplicates)
        List<BMConfig.SpawnEntry> pool = new ArrayList<>();
        for (BMConfig.SpawnEntry entry : BMConfig.giftEntries(tier)) {
            if (item(entry.id()) != null && entry.weight() > 0) {
                pool.add(entry);
            }
        }
        int rolls = BMConfig.tierValue(BMConfig.GIFT_ROLLS, tier, tier + 1);
        for (int r = 0; r < rolls && !pool.isEmpty(); r++) {
            int total = pool.stream().mapToInt(BMConfig.SpawnEntry::weight).sum();
            int roll = random.nextInt(total);
            BMConfig.SpawnEntry picked = pool.get(pool.size() - 1);
            for (BMConfig.SpawnEntry entry : pool) {
                roll -= entry.weight();
                if (roll < 0) {
                    picked = entry;
                    break;
                }
            }
            pool.remove(picked);
            Item item = item(picked.id());
            int count = Mth.nextInt(random, Math.max(1, picked.minCount()), Math.max(1, Math.max(picked.minCount(), picked.maxCount())));
            out.add(new ItemStack(item, Math.min(count, item.getMaxStackSize())));
        }
        return out;
    }

    private static void claimGift(ServerLevel level, ServerPlayer player, BehemothSavedData data) {
        UUID id = player.getUUID();
        if (data.giftClaimed.contains(id)) {
            return;
        }
        int tier = tierOf(data, id);
        for (ItemStack stack : giftFor(level, player, data, tier)) {
            give(player, stack.copy());
        }
        data.giftClaimed.add(id);
        data.setDirty();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.6, 0.4, 0.1);
        if (tier >= 4) {
            ModTriggers.award(player, "well_fought");
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            player.drop(stack, false);
        }
    }

    // ------------------------------------------------------------------ shop

    private static boolean pay(ServerPlayer player, ItemStack price) {
        if (price.isEmpty()) {
            return true;
        }
        Item item = price.getItem();
        if (!player.getAbilities().instabuild && player.getInventory().countItem(item) < price.getCount()) {
            return false;
        }
        if (!player.getAbilities().instabuild) {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), price.getCount(), player.inventoryMenu.getCraftSlots());
        }
        return true;
    }

    private static void buyOffer(ServerLevel level, ServerPlayer player, BehemothSavedData data, int index) {
        List<BMConfig.TradeEntry> shop = BMConfig.moonShop();
        if (index < 0 || index >= shop.size()) {
            return;
        }
        BMConfig.TradeEntry entry = shop.get(index);
        Item result = item(entry.result());
        Item price = item(entry.price());
        String key = player.getUUID() + "/" + index;
        int used = data.shopUses.getOrDefault(key, 0);
        if (result == null || price == null || used >= entry.maxUses()) {
            return;
        }
        if (!pay(player, new ItemStack(price, Math.min(entry.priceCount(), price.getMaxStackSize())))) {
            return;
        }
        give(player, new ItemStack(result, Math.min(entry.resultCount(), result.getMaxStackSize())));
        data.shopUses.put(key, used + 1);
        data.setDirty();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static List<ItemStack> books() {
        List<ItemStack> out = new ArrayList<>();
        int level = BMConfig.getI(BMConfig.MERCHANT_LUNAR_BOOK_LEVEL);
        for (RegistryObject<Enchantment> holder : ModEnchantments.all()) {
            Enchantment enchantment = holder.get();
            out.add(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, Math.max(1, Math.min(level, enchantment.getMaxLevel())))));
        }
        return out;
    }

    private static ItemStack bookPrice() {
        return new ItemStack(ModItems.BEHEMOTH_SHARD.get(), Math.max(0, Math.min(64, BMConfig.getI(BMConfig.MOON_BOOK_PRICE))));
    }

    private static void buyBook(ServerLevel level, ServerPlayer player, BehemothSavedData data, int index) {
        List<ItemStack> books = BMConfig.getB(BMConfig.MERCHANT_LUNAR_BOOK) ? books() : List.of();
        if (index < 0 || index >= books.size() || data.bookBought.contains(player.getUUID()) || !pay(player, bookPrice())) {
            return;
        }
        give(player, books.get(index).copy());
        data.bookBought.add(player.getUUID());
        data.setDirty();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        ModTriggers.award(player, "chosen_book");
    }
}
