package dev.sentinelles.villager;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.registry.ModItems;
import dev.sentinelles.registry.ModVillagers;
import dev.sentinelles.turret.TurretType;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Trades of the Sentinel Armorer. Like every villager, it offers two random trades of its list at each level.
 * Ammunition and parts early on; turrets only at Expert (level 4) and Master (level 5), and they are expensive.
 */
@Mod.EventBusSubscriber(modid = Sentinelles.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArmorerTrades {

    private ArmorerTrades() {
    }

    @SubscribeEvent
    public static void onTrades(VillagerTradesEvent event) {
        if (event.getType() != ModVillagers.SENTINEL_ARMORER.get()) {
            return;
        }
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = event.getTrades();

        // 1 Novice: buys raw materials, sells bullets
        trades.get(1).add(buy(Items.GUNPOWDER, 10, 16, 2));
        trades.get(1).add(buy(Items.IRON_INGOT, 4, 12, 2));
        trades.get(1).add(sell(ModItems.BULLETS.get(), 16, 2, 16, 1));

        // 2 Apprentice: fuel, harpoons, the turret frame
        trades.get(2).add(buy(Items.COAL, 15, 16, 10));
        trades.get(2).add(sell(ModItems.HARPOON.get(), 8, 3, 12, 5));
        trades.get(2).add(sell(ModItems.TURRET_FRAME.get(), 1, 6, 8, 10));

        // 3 Journeyman: shells and modules
        trades.get(3).add(buy(Items.REDSTONE, 12, 12, 20));
        trades.get(3).add(sell(ModItems.MORTAR_SHELL.get(), 4, 4, 12, 10));
        trades.get(3).add(sell(ModItems.BLANK_MODULE.get(), 1, 5, 8, 10));

        // 4 Expert: first turrets, range / speed modules
        trades.get(4).add(sell(turret(TurretType.CROSSBOW), 1, 20, 3, 15));
        trades.get(4).add(sell(turret(TurretType.GATLING), 1, 36, 2, 20));
        trades.get(4).add(sell(turret(TurretType.MORTAR), 1, 40, 2, 20));
        trades.get(4).add(sell(turret(TurretType.FLAK), 1, 40, 2, 20));
        trades.get(4).add(sell(turret(TurretType.AQUATIC), 1, 36, 2, 20));
        trades.get(4).add(sell(turret(TurretType.FLAMETHROWER), 1, 40, 2, 20));
        trades.get(4).add(sell(ModItems.RANGE_MODULE.get(), 1, 16, 4, 15));
        trades.get(4).add(sell(ModItems.SPEED_MODULE.get(), 1, 16, 4, 15));

        // 5 Master: high-end turrets, the sculk turret costs a full stack and echo shards
        trades.get(5).add(sell(turret(TurretType.TESLA), 1, 48, 1, 30));
        trades.get(5).add(sell(turret(TurretType.FROST), 1, 44, 1, 30));
        trades.get(5).add(sell(turret(TurretType.SUPPORT), 1, 44, 1, 30));
        trades.get(5).add(sell(ModItems.DAMAGE_MODULE.get(), 1, 24, 3, 30));
        trades.get(5).add(sell(ModItems.EFFICIENCY_MODULE.get(), 1, 24, 3, 30));
        trades.get(5).add((trader, random) -> new MerchantOffer(new ItemStack(Items.EMERALD, 64),
                new ItemStack(Items.ECHO_SHARD, 4), new ItemStack(turret(TurretType.SCULK)), 1, 30, 0.05F));
    }

    private static Item turret(TurretType type) {
        return ModItems.TURRETS.get(type).get();
    }

    /** The villager buys {@code count} items for one emerald. */
    private static VillagerTrades.ItemListing buy(ItemLike item, int count, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(new ItemStack(item, count), new ItemStack(Items.EMERALD), maxUses, xp, 0.05F);
    }

    /** The villager sells {@code count} items for {@code emeralds} emeralds. */
    private static VillagerTrades.ItemListing sell(ItemLike item, int count, int emeralds, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(new ItemStack(Items.EMERALD, emeralds), new ItemStack(item, count),
                maxUses, xp, 0.05F);
    }
}
