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
import net.minecraft.world.item.DiggerItem;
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
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * v2.29.0 - the tempering (Alexandre's zip, 01-REGLES "Presse et trempe"). A plate pressed at the tempering press is
 * spent at a Sanguinite anvil (ranks I-III, in order) or the Heliorite anvil (I-IV; v2.31.0: it may skip ranks, paying
 * the levels of each one skipped).
 * <p>v2.31.0 (Alexandre: "des effets qui changent la partie") - each rank also gives, on top of the durability: weapon
 * +5/10/15/25 % damage, armour piece +0.5/1/1.5/2 armour, tool +10/20/35/50 % mining speed, bow +5/10/15/25 % arrow
 * damage, shield disabled 10/20/30/40 % shorter; and rank IV a solar effect: the weapon sets its target alight, the
 * armour burns who strikes its wearer, the pickaxe (or shovel, hoe) smelts the raw ores it mines, the bow's arrows
 * burn, the shield burns who it blocks.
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
    /** v2.32.0 - fixed costs in player levels (Alexandre): 50, 75, 100, 150; skipping ranks pays each one. */
    public static final int[] LEVELS = {0, 50, 75, 100, 150};
    /** v2.31.0 - the rank's own bonuses (cumulative values, by rank 0-IV). */
    public static final double[] DAMAGE = {0, 0.05, 0.10, 0.15, 0.25};
    public static final double[] ARMOR = {0, 0.5, 1.0, 1.5, 2.0};
    public static final double[] SPEED = {0, 0.10, 0.20, 0.35, 0.50};
    public static final double[] SHIELD = {0, 0.10, 0.20, 0.30, 0.40};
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
            if (rank >= 2) {
                t.add(Component.translatable("behemothmoon.trempe.plaque.saut").withStyle(ChatFormatting.DARK_GRAY)); // v2.31.0
            }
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
        if (i instanceof DiggerItem) {
            return "outil"; // v2.31.0 - shovel, hoe (and any other digging tool)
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

    /** The piece tempered to the plate's rank (from any rank below: the anvil decides whether a rank may be skipped), or empty. */
    public static ItemStack temper(ItemStack piece, int plate) {
        String cat = category(piece);
        if (cat == null || rank(piece) >= plate) {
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
            if ("bouclier".equals(k.getString("cat"))) {
                shield(p, s, r);
            }
        }
    }

    /** The shield's disabled time, shorter by its rank (and its rank III specialization): the 100 ticks of an axe's blow. */
    private static void shield(Player p, ItemStack s, int r) {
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
            cd.addCooldown(s.getItem(), (int) Math.round(100 * (1.0 - shieldShare(r))));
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

    /** v2.31.0 - each kind's total of its rank's bonus and (from III) its specialization. */
    public static double damageShare(String cat, int r) {
        return DAMAGE[r] + (r >= 3 ? share(cat) : 0);
    }

    public static double speedShare(String cat, int r) {
        return SPEED[r] + (r >= 3 && !"hache".equals(cat) ? share("pioche") : 0);
    }

    public static double shieldShare(int r) {
        return SHIELD[r] + (r >= 3 ? share("bouclier") : 0);
    }

    static String cat(ItemStack s) {
        return rank(s) <= 0 ? null : s.getTag().getCompound(KEY).getString("cat");
    }

    static String spec(ItemStack s) {
        if (rank(s) < 3) {
            return null;
        }
        return s.getTag().getCompound(KEY).getString("cat");
    }

    @SubscribeEvent
    public static void attributes(ItemAttributeModifierEvent e) {
        ItemStack st = e.getItemStack();
        int r = rank(st);
        String cat = cat(st);
        if (cat == null) {
            return;
        }
        if (("epee".equals(cat) || "hache".equals(cat)) && e.getSlotType() == EquipmentSlot.MAINHAND) {
            double base = sum(e.getOriginalModifiers().get(Attributes.ATTACK_DAMAGE));
            if (base > 0) {
                e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "Behemoth Moon tempering", base * damageShare(cat, r), AttributeModifier.Operation.ADDITION));
            }
        } else if ("armure".equals(cat) && st.getItem() instanceof ArmorItem a && e.getSlotType() == a.getEquipmentSlot()) {
            // one id per slot: the four pieces add up (the same id would replace each other)
            e.addModifier(Attributes.ARMOR, new AttributeModifier(slotId("armor", a.getEquipmentSlot()), "Behemoth Moon tempering", ARMOR[r], AttributeModifier.Operation.ADDITION));
            double base = sum(e.getOriginalModifiers().get(Attributes.ARMOR_TOUGHNESS));
            if (r >= 3 && base > 0) {
                e.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(slotId("tough", a.getEquipmentSlot()), "Behemoth Moon tempering", base * share(cat), AttributeModifier.Operation.ADDITION));
            }
        }
    }

    private static UUID slotId(String what, EquipmentSlot slot) {
        return UUID.nameUUIDFromBytes(("behemothmoon_trempe_" + what + "_" + slot.getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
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
        String cat = cat(s);
        if (cat != null && ("pioche".equals(cat) || "hache".equals(cat) || "outil".equals(cat)) && s.isCorrectToolForDrops(e.getState())) {
            e.setNewSpeed(e.getNewSpeed() * (float) (1.0 + speedShare(cat, rank(s))));
        }
    }

    @SubscribeEvent
    public static void arrow(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || e.getLevel().isClientSide || !(e.getEntity() instanceof AbstractArrow a) || !(a.getOwner() instanceof Player p)) {
            return;
        }
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if ("arc".equals(cat(s))) {
                int r = rank(s);
                a.setBaseDamage(a.getBaseDamage() * (1.0 + damageShare("arc", r)));
                if (r >= 4) {
                    a.setSecondsOnFire(100); // the solar arrow
                }
                return;
            }
        }
    }

    // ---------------------------------------------------------------- v2.31.0 - rank IV, the solar effects

    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        var src = e.getSource();
        // the weapon: its target alight (a melee blow only)
        if (src.getEntity() instanceof Player p && src.getDirectEntity() == p) {
            ItemStack w = p.getMainHandItem();
            String c = cat(w);
            if (rank(w) >= 4 && ("epee".equals(c) || "hache".equals(c)) && !victim.fireImmune()) {
                victim.setSecondsOnFire(4);
            }
        }
        // the armour: who strikes its wearer in melee burns, one second per piece of rank IV
        if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker && attacker != victim && !attacker.fireImmune()) {
            int pieces = 0;
            for (ItemStack a : victim.getArmorSlots()) {
                if (rank(a) >= 4 && "armure".equals(cat(a))) {
                    pieces++;
                }
            }
            if (pieces > 0) {
                attacker.setSecondsOnFire(pieces);
            }
        }
    }

    @SubscribeEvent
    public static void blocked(ShieldBlockEvent e) {
        LivingEntity holder = e.getEntity();
        if (holder.level().isClientSide || !(e.getDamageSource().getDirectEntity() instanceof LivingEntity attacker) || attacker.fireImmune()) {
            return;
        }
        ItemStack s = holder.getUseItem();
        if (rank(s) >= 4 && "bouclier".equals(cat(s))) {
            attacker.setSecondsOnFire(3);
        }
    }

    /** The bonus line of a rank for a kind (the tooltip and the anvil's screen), or null. */
    public static Component bonus(String cat, int r) {
        if (cat == null || r <= 0) {
            return null;
        }
        return switch (cat) {
            case "epee", "hache" -> Component.translatable("behemothmoon.trempe.bonus.degats", pct(DAMAGE[r]));
            case "armure" -> Component.translatable("behemothmoon.trempe.bonus.armure", num(ARMOR[r]));
            case "pioche", "outil" -> Component.translatable("behemothmoon.trempe.bonus.minage", pct(SPEED[r]));
            case "arc" -> Component.translatable("behemothmoon.trempe.bonus.fleches", pct(DAMAGE[r]));
            case "bouclier" -> Component.translatable("behemothmoon.trempe.bonus.bouclier", pct(SHIELD[r]));
            default -> null;
        };
    }

    private static long pct(double v) {
        return Math.round(v * 100);
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((int) v) : String.valueOf(v);
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        int r = rank(e.getItemStack());
        if (r <= 0) {
            return;
        }
        String cat = e.getItemStack().getTag().getCompound(KEY).getString("cat");
        e.getToolTip().add(Component.translatable("behemothmoon.trempe.rang", roman(r), Component.translatable("behemothmoon.trempe.facteur." + r)).withStyle(ChatFormatting.GOLD));
        Component b = bonus(cat, r);
        if (b != null) {
            e.getToolTip().add(b.copy().withStyle(ChatFormatting.YELLOW));
        }
        if (r >= 3) {
            e.getToolTip().add(Component.translatable("behemothmoon.trempe.spec." + cat, Math.round(share("outil".equals(cat) ? "pioche" : cat) * 100)).withStyle(ChatFormatting.RED));
        }
        if (r >= 4) {
            e.getToolTip().add(Component.translatable("behemothmoon.trempe.solaire." + cat).withStyle(ChatFormatting.GOLD));
        }
    }
}
