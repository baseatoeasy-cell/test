package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.item.TooltipItem;
import dev.sentinelles.item.TurretBlockItem;
import dev.sentinelles.item.UpgradeItem;
import dev.sentinelles.turret.TurretType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Sentinelles.MOD_ID);

    public static final Map<TurretType, RegistryObject<TurretBlockItem>> TURRETS = new EnumMap<>(TurretType.class);

    static {
        for (TurretType type : TurretType.values()) {
            Rarity rarity = type == TurretType.SCULK || type == TurretType.HELIORITE ? Rarity.EPIC
                    : type == TurretType.CROSSBOW ? Rarity.COMMON : Rarity.UNCOMMON;
            TURRETS.put(type, ITEMS.register(type.blockId(),
                    () -> new TurretBlockItem(ModBlocks.turret(type), new Item.Properties().rarity(rarity))));
        }
    }

    public static final RegistryObject<Item> ENGINEER_WORKBENCH = ITEMS.register("engineer_workbench",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.ENGINEER_WORKBENCH.get(), new Item.Properties()));

    /** Crafting component shared by every turret. */
    public static final RegistryObject<Item> TURRET_FRAME = ITEMS.register("turret_frame",
            () -> new TooltipItem(new Item.Properties(), "item.sentinelles.turret_frame.desc"));

    /** Ammunition of the gatling and the flak. */
    public static final RegistryObject<Item> BULLETS = ITEMS.register("bullets",
            () -> new TooltipItem(new Item.Properties(), "item.sentinelles.bullets.desc"));

    /** Ammunition of the mortar. */
    public static final RegistryObject<Item> MORTAR_SHELL = ITEMS.register("mortar_shell",
            () -> new TooltipItem(new Item.Properties().stacksTo(16), "item.sentinelles.mortar_shell.desc"));

    /** Ammunition of the aquatic turret. */
    public static final RegistryObject<Item> HARPOON = ITEMS.register("harpoon",
            () -> new TooltipItem(new Item.Properties().stacksTo(32), "item.sentinelles.harpoon.desc"));

    /** Ammunition of the Legion's ballista. */
    public static final RegistryObject<Item> BALLISTA_BOLT = ITEMS.register("ballista_bolt",
            () -> new TooltipItem(new Item.Properties(), "item.sentinelles.ballista_bolt.desc"));

    public static final RegistryObject<Item> BLANK_MODULE = ITEMS.register("blank_module",
            () -> new TooltipItem(new Item.Properties(), "item.sentinelles.blank_module.desc"));

    public static final RegistryObject<UpgradeItem> RANGE_MODULE = ITEMS.register("range_module",
            () -> new UpgradeItem(UpgradeItem.Kind.RANGE, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<UpgradeItem> SPEED_MODULE = ITEMS.register("speed_module",
            () -> new UpgradeItem(UpgradeItem.Kind.SPEED, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<UpgradeItem> DAMAGE_MODULE = ITEMS.register("damage_module",
            () -> new UpgradeItem(UpgradeItem.Kind.DAMAGE, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<UpgradeItem> EFFICIENCY_MODULE = ITEMS.register("efficiency_module",
            () -> new UpgradeItem(UpgradeItem.Kind.EFFICIENCY, new Item.Properties().stacksTo(16)));

    private ModItems() {
    }
}
