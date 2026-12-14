package dev.behemothmoon.camp;

import dev.behemothmoon.config.BMConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * v2.29.0 - the tempering (Alexandre's zip, 01-REGLES "Presse et trempe"). A plate pressed at the tempering press is
 * spent at a Sanguinite anvil (ranks I-III) or the Heliorite anvil (I-IV) on one piece, in order, never skipping a rank.
 * <ul>
 * <li>Durability x1.25 / x1.5 / x2 / x2.5: the piece keeps its own maximum (nothing of the item is changed for anyone
 * else); of each damage it takes, its share above 1/x is given back at once (the wear fraction is kept).</li>
 * <li>At rank III a lasting specialization by kind, kept at IV, one per piece, each worked out on the piece's own base
 * value: sword +10 % base damage, axe +15 %, pickaxe +25 % mining speed, armour piece +10 % of its toughness, bow and
 * crossbow +10 % arrow damage, shield -25 % disabled time. Each share is capped in the config.</li>
 * <li>Refused: a kind none of these (or ambiguous), an item that holds energy (until an adapter exists), an item without
 * durability.</li>
 * <li>Stored under the mod's own key with its version: behemothmoon_trempe {rang, v, cat, dmg}.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = dev.behemothmoon.BehemothMoon.MOD_ID)
public final class Tempering {

    public static final String KEY = "behemothmoon_trempe";
    public static final float[] FACTOR = {1.0F, 1.25F, 1.5F, 2.0F, 2.5F};
    public static final int[] LEVELS = {0, 8, 16, 28, 48};
    private static final UUID DAMAGE_ID = UUID.fromString("3b0e6c1a-41f2-4d2c-9d3e-5a1b7c2e9f01");
    private static final UUID TOUGH_ID = UUID.fromString("7c2e9f01-3b0e-4d2c-9d3e-41f25a1b6c1a");

    private Tempering() {
    }

    public static class Plate extends Item {
        public final int rank;

        public Plate(int rank, Properties p) {
            super(p);
            this.rank = rank;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.trempe.plaque", roman(rank), Component.translatable("behemothmoon.trempe.facteur." + rank), LEVELS[rank]).withStyle(ChatFormatting.GOLD));
            if (rank >= 3) {
                t.add(Component.translatable("behemothmoon.trempe.plaque.spec").withStyle(ChatFormatting.GRAY));
            }
            t.add(Component.translatable(rank == 4 ? "behemothmoon.trempe.plaque.heliorite" : "behemothmoon.trempe.plaque.enclume").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static String roman(int r) {
        return switch (r) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> "";
        };
    }

    /** The kind of a piece, or null when it cannot be tempered. */
    public static String category(ItemStack s) {
        if (s.isEmpty() || !s.isDamageableItem() || s.getCount() != 1 || s.getCapability(ForgeCapabilities.ENERGY).isPresent()) {
            return null;
        }
        Item i = s.getItem();
        if (i instanceof SwordItem) {
            return "epee";
        }
        if (i instanceof AxeItem) {
            return "hache";
        }
        if (i instanceof PickaxeItem) {
            return "pioche";
        }
        if (i instanceof ArmorItem) {
            return "armure";
        }
        if (i instanceof ProjectileWeaponItem) {
            return "arc";
        }
        if (s.canPerformAction(ToolActions.SHIELD_BLOCK)) {
            return "bouclier";
        }
        return null;
    }

    public static int rank(ItemStack s) {
        CompoundTag t = s.getTag();
        return t == null || !t.contains(KEY) ? 0 : t.getCompound(KEY).getInt("rang");
    }

    /** The piece tempered to the plate's rank (from the rank just below), or empty. */
    public static ItemStack temper(ItemStack piece, int plate) {
        String cat = category(piece);
        if (cat == null || rank(piece) != plate - 1) {
            return ItemStack.EMPTY;
        }
        ItemStack out = piece.copy();
        CompoundTag k = out.getOrCreateTag().getCompound(KEY);
        k.putInt("rang", plate);
        k.putInt("v", 1);
        k.putString("cat", cat);
        k.putInt("dmg", out.getDamageValue());
        out.getOrCreateTag().put(KEY, k);
        return out;
    }

    // ---------------------------------------------------------------- the longer life: damage given back

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) {
            return;
        }
        Player p = e.player;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack s = p.getItemBySlot(slot);
            int r = rank(s);
            if (r <= 0) {
                continue;
            }
            CompoundTag k = s.getTag().getCompound(KEY);
            int last = k.getInt("dmg");
            int now = s.getDamageValue();
            if (now > last) {
                double back = (now - last) * (1.0 - 1.0 / FACTOR[r]);
                int whole = (int) back;
                if (p.getRandom().nextDouble() < back - whole) {
                    whole++;
                }
                now = Math.max(last, now - whole);
                s.setDamageValue(now);
            }
            if (now != last) {
                k.putInt("dmg", now);
            }
            if ("bouclier".equals(k.getString("cat")) && r >= 3) {
                shield(p, s);
            }
        }
    }

    /** The shield's disabled time, a quarter shorter: the 100 ticks of an axe's blow become 75. */
    private static void shield(Player p, ItemStack s) {
        var cd = p.getCooldowns();
        if (!cd.isOnCooldown(s.getItem())) {
            return;
        }
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();
        if (now - d.getLong("behemothmoon_bouclier") < 100) {
            return;
        }
        if (cd.getCooldownPercent(s.getItem(), 0.0F) > 0.97F) {
            d.putLong("behemothmoon_bouclier", now);
            cd.removeCooldown(s.getItem());
            cd.addCooldown(s.getItem(), (int) Math.round(100 * (1.0 - share("bouclier"))));
        }
    }

    // ---------------------------------------------------------------- the rank III specialization

    static double share(String cat) {
        return switch (cat) {
            case "epee" -> BMConfig.TREMPE_EPEE.get();
            case "hache" -> BMConfig.TREMPE_HACHE.get();
            case "pioche" -> BMConfig.TREMPE_PIOCHE.get();
            case "armure" -> BMConfig.TREMPE_ARMURE.get();
            case "arc" -> BMConfig.TREMPE_ARC.get();
            case "bouclier" -> BMConfig.TREMPE_BOUCLIER.get();
            default -> 0.0;
        };
    }

    static String spec(ItemStack s) {
        if (rank(s) < 3) {
            return null;
        }
        return s.getTag().getCompound(KEY).getString("cat");
    }

    @SubscribeEvent
    public static void attributes(ItemAttributeModifierEvent e) {
        String cat = spec(e.getItemStack());
        if (cat == null) {
            return;
        }
        if (("epee".equals(cat) || "hache".equals(cat)) && e.getSlotType() == EquipmentSlot.MAINHAND) {
            double base = sum(e.getOriginalModifiers().get(Attributes.ATTACK_DAMAGE));
            if (base > 0) {
                e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "Behemoth Moon tempering", base * share(cat), AttributeModifier.Operation.ADDITION));
            }
        } else if ("armure".equals(cat) && e.getItemStack().getItem() instanceof ArmorItem a && e.getSlotType() == a.getEquipmentSlot()) {
            double base = sum(e.getOriginalModifiers().get(Attributes.ARMOR_TOUGHNESS));
            if (base > 0) {
                e.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(TOUGH_ID, "Behemoth Moon tempering", base * share(cat), AttributeModifier.Operation.ADDITION));
            }
        }
    }

    private static double sum(Collection<AttributeModifier> mods) {
        double s = 0;
        for (AttributeModifier m : mods) {
            if (m.getOperation() == AttributeModifier.Operation.ADDITION) {
                s += m.getAmount();
            }
        }
        return s;
    }

    @SubscribeEvent
    public static void mining(PlayerEvent.BreakSpeed e) {
        ItemStack s = e.getEntity().getMainHandItem();
        if ("pioche".equals(spec(s)) && s.isCorrectToolForDrops(e.getState())) {
            e.setNewSpeed(e.getNewSpeed() * (float) (1.0 + share("pioche")));
        }
    }

    @SubscribeEvent
    public static void arrow(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || e.getLevel().isClientSide || !(e.getEntity() instanceof AbstractArrow a) || !(a.getOwner() instanceof Player p)) {
            return;
        }
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if ("arc".equals(spec(s))) {
                a.setBaseDamage(a.getBaseDamage() * (1.0 + share("arc")));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        int r = rank(e.getItemStack());
        if (r <= 0) {
            return;
        }
        String cat = e.getItemStack().getTag().getCompound(KEY).getString("cat");
        e.getToolTip().add(Component.translatable("behemothmoon.trempe.rang", roman(r), Component.translatable("behemothmoon.trempe.facteur." + r)).withStyle(ChatFormatting.GOLD));
        if (r >= 3) {
            e.getToolTip().add(Component.translatable("behemothmoon.trempe.spec." + cat, Math.round(share(cat) * 100)).withStyle(ChatFormatting.RED));
        }
    }
}
