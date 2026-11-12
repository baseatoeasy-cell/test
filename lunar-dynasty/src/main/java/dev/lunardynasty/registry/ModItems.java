package dev.lunardynasty.registry;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.item.LunarTemplate;
import dev.lunardynasty.item.SamuraiArmorItem;
import dev.lunardynasty.item.SamuraiTheme;
import dev.lunardynasty.item.SamuraiWeaponItem;
import dev.lunardynasty.item.WeaponKind;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private ModItems() {
    }

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LunarDynasty.MOD_ID);

    public static final RegistryObject<Item> ENDERITE_SAMURAI_HELMET = armor(SamuraiTheme.ENDERITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ENDERITE_SAMURAI_CHESTPLATE = armor(SamuraiTheme.ENDERITE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ENDERITE_SAMURAI_LEGGINGS = armor(SamuraiTheme.ENDERITE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ENDERITE_SAMURAI_BOOTS = armor(SamuraiTheme.ENDERITE, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> BEHEMOTH_SAMURAI_HELMET = armor(SamuraiTheme.BEHEMOTH, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> BEHEMOTH_SAMURAI_CHESTPLATE = armor(SamuraiTheme.BEHEMOTH, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> BEHEMOTH_SAMURAI_LEGGINGS = armor(SamuraiTheme.BEHEMOTH, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BEHEMOTH_SAMURAI_BOOTS = armor(SamuraiTheme.BEHEMOTH, ArmorItem.Type.BOOTS);

    /** weapons.get(theme).get(kind) */
    public static final Map<SamuraiTheme, Map<WeaponKind, RegistryObject<Item>>> WEAPONS = new EnumMap<>(SamuraiTheme.class);

    static {
        for (SamuraiTheme theme : SamuraiTheme.values()) {
            Map<WeaponKind, RegistryObject<Item>> byKind = new EnumMap<>(WeaponKind.class);
            for (WeaponKind kind : WeaponKind.values()) {
                byKind.put(kind, ITEMS.register(theme.id() + "_" + kind.id(),
                        () -> new SamuraiWeaponItem(theme, kind, new Item.Properties().rarity(Rarity.RARE).fireResistant())));
            }
            WEAPONS.put(theme, byKind);
        }
    }

    public static final RegistryObject<Item> LUNAR_UPGRADE_SMITHING_TEMPLATE =
            ITEMS.register("lunar_upgrade_smithing_template", LunarTemplate::create);

    private static RegistryObject<Item> armor(SamuraiTheme theme, ArmorItem.Type type) {
        return ITEMS.register(theme.id() + "_samurai_" + type.getName(),
                () -> new SamuraiArmorItem(theme, type, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    }

    public static List<RegistryObject<Item>> armorSet(SamuraiTheme theme) {
        return theme == SamuraiTheme.ENDERITE
                ? List.of(ENDERITE_SAMURAI_HELMET, ENDERITE_SAMURAI_CHESTPLATE, ENDERITE_SAMURAI_LEGGINGS, ENDERITE_SAMURAI_BOOTS)
                : List.of(BEHEMOTH_SAMURAI_HELMET, BEHEMOTH_SAMURAI_CHESTPLATE, BEHEMOTH_SAMURAI_LEGGINGS, BEHEMOTH_SAMURAI_BOOTS);
    }

    /** Creative tab order: each set (armor then weapons), then the template. */
    public static List<RegistryObject<Item>> displayOrder() {
        List<RegistryObject<Item>> out = new ArrayList<>();
        for (SamuraiTheme theme : SamuraiTheme.values()) {
            out.addAll(armorSet(theme));
            for (WeaponKind kind : new WeaponKind[]{WeaponKind.KATANA, WeaponKind.WAKIZASHI, WeaponKind.NAGINATA, WeaponKind.ODACHI}) {
                out.add(WEAPONS.get(theme).get(kind));
            }
        }
        out.add(LUNAR_UPGRADE_SMITHING_TEMPLATE);
        return out;
    }
}
