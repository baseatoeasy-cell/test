package dev.behemothmoon.heritage;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.MoonArmorItem;
import dev.behemothmoon.item.MoonMaterials.MoonArmor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * v2.37.0 - the bosses' heritages (Alexandre and ChatGPT's lot "Behemoon-Heritages", 23/12): for each of the five - Thalven, Korvath,
 * Ysmera, the Lord of the Legions, Khar'Zuul - a suit of four pieces, a weapon, a relic and the material his defeat leaves. The
 * lot's shapes, names, gestures and recipes are kept; its damage was written for the 2.29.0 and has been brought to this mod's own
 * scale (a heliorite sword strikes for 40: the Lord's sword cannot strike for 19). What each thing does is in {@link Pouvoirs}.
 */
public final class Heritages {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> ONGLETS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BehemothMoon.MOD_ID);

    /** A boss's suit: its number, the armour material of {@link MoonArmor}, its colour in the tooltips. */
    public enum Tenue {
        THALVEN("thalven", ChatFormatting.LIGHT_PURPLE), KORVATH("korvath", ChatFormatting.GOLD), YSMERA("ysmera", ChatFormatting.RED), LEGION("legion", ChatFormatting.DARK_RED),
        KHAR_ZUUL("khar_zuul", ChatFormatting.GOLD);

        public final String id;
        final ChatFormatting couleur;

        Tenue(String id, ChatFormatting c) {
            this.id = id;
            couleur = c;
        }

        MoonArmor matiere() {
            return MoonArmor.valueOf("HERITAGE_" + name());
        }
    }

    public static final RegistryObject<EntityType<Trait>> TRAIT = ENTITES.register("trait_heritage",
            () -> EntityType.Builder.<Trait>of(Trait::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(6).updateInterval(1).fireImmune().build("trait_heritage"));

    static {
        for (Tenue t : Tenue.values()) {
            for (ArmorItem.Type type : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
                ITEMS.register(t.id + "_" + type.getName(), () -> new Piece(t, type));
            }
            switch (t) {
                case THALVEN -> ITEMS.register("thalven_claw", () -> new Arme("thalven_claw", 19, -2.0F, 4200, 0.0));
                case KORVATH -> {
                    ITEMS.register("korvath_hammer", () -> new Arme("korvath_hammer", 39, -3.1F, 6200, 0.5));
                    ITEMS.register("korvath_horn", () -> new Relique("korvath_horn", 1200));
                }
                case YSMERA -> {
                    ITEMS.register("ysmera_grimoire", () -> new Relique("ysmera_grimoire", 2400));
                    ITEMS.register("ysmera_bracelet", () -> new Relique("ysmera_bracelet", 2400));
                }
                case LEGION -> {
                    ITEMS.register("legion_sword", () -> new Arme("legion_sword", 41, -2.5F, 7000, 0.5));
                    ITEMS.register("legion_dragon", () -> new Relique("legion_dragon", 3000));
                }
                case KHAR_ZUUL -> {
                    ITEMS.register("khar_zuul_bow", Arc::new);
                    ITEMS.register("khar_zuul_heart", () -> new Relique("khar_zuul_heart", 2400));
                }
            }
            ITEMS.register(matiere(t), () -> new Matiere(matiere(t)));
        }
        ONGLETS.register("butin", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.behemothmoon.butin")).icon(() -> new ItemStack(objet("legion_sword")))
                .displayItems((p, out) -> {
                    ITEMS.getEntries().forEach(i -> out.accept(i.get()));
                    out.accept(dev.behemothmoon.thalven.Astrolabe.OBJET.get());
                }).build());
    }

    private Heritages() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITES.register(bus);
        ONGLETS.register(bus);
    }

    static String matiere(Tenue t) {
        return switch (t) {
            case THALVEN -> "thalven_geode";
            case KORVATH -> "korvath_ingot";
            case YSMERA -> "ysmera_sun";
            case LEGION -> "legion_scale";
            case KHAR_ZUUL -> "khar_zuul_meteor";
        };
    }

    public static Item objet(String id) {
        return ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
    }

    /** The boss whose thing this is, from its name. */
    static Tenue de(String id) {
        for (Tenue t : Tenue.values()) {
            if (id.startsWith(t.id)) {
                return t;
            }
        }
        throw new IllegalArgumentException(id);
    }

    // ------------------------------------------------------------------ the suits

    public static int pieces(LivingEntity e, Tenue t) {
        int n = 0;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            n += e.getItemBySlot(s).getItem() instanceof Piece p && p.tenue == t ? 1 : 0;
        }
        return n;
    }

    public static boolean complete(LivingEntity e, Tenue t) {
        return pieces(e, t) == 4;
    }

    public static final class Piece extends MoonArmorItem {
        public final Tenue tenue;
        private Multimap<Attribute, AttributeModifier> mods;

        Piece(Tenue t, Type type) {
            super(t.matiere(), type, new Properties().fireResistant().rarity(Rarity.EPIC));
            tenue = t;
        }

        @Override
        public String atlas(EquipmentSlot slot) {
            return "behemothmoon:textures/models/armor/" + moon.id + ".png";
        }

        @Override
        public String glow(EquipmentSlot slot) {
            return "behemothmoon:textures/models/armor/" + moon.id + "_glow.png";
        }

        /** Always its own atlas (there is no flat version of these). */
        @Override
        public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
            return atlas(slot);
        }

        /**
         * The magic of the two casters, by the names of the attributes (without the mod, nothing is added). Ars Nouveau: Thalven's pieces
         * give 10 mana and 5 % of regeneration each, Ysmera's 60 and 10 %. Iron's Spells: Ysmera's give 100 mana, 8 % of spell power and
         * 5 % of regeneration each.
         */
        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            var all = siens(slot, stack);
            return slot == getEquipmentSlot() && dev.behemothmoon.fusion.Transcendance.est(stack) ? dev.behemothmoon.fusion.Transcendance.monter(all) : all;
        }

        private Multimap<Attribute, AttributeModifier> siens(EquipmentSlot slot, ItemStack stack) {
            var base = super.getAttributeModifiers(slot, stack);
            if (slot != getEquipmentSlot() || tenue != Tenue.THALVEN && tenue != Tenue.YSMERA) {
                return base;
            }
            if (mods == null) {
                boolean y = tenue == Tenue.YSMERA;
                ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
                don(b, slot, Ars.attribut("max_mana"), "mana", y ? 60 : 10, AttributeModifier.Operation.ADDITION);
                don(b, slot, Ars.attribut("mana_regen"), "regen", y ? 0.10 : 0.05, AttributeModifier.Operation.MULTIPLY_TOTAL);
                if (y && net.minecraftforge.fml.ModList.get().isLoaded("irons_spellbooks")) {
                    don(b, slot, ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("irons_spellbooks", "max_mana")), "iss mana", 100, AttributeModifier.Operation.ADDITION);
                    don(b, slot, ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("irons_spellbooks", "spell_power")), "iss power", 0.08, AttributeModifier.Operation.MULTIPLY_BASE);
                    don(b, slot, ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("irons_spellbooks", "mana_regen")), "iss regen", 0.05, AttributeModifier.Operation.MULTIPLY_BASE);
                }
                mods = b.build();
            }
            return mods.isEmpty() ? base : ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(base).putAll(mods).build();
        }

        private static void don(ImmutableMultimap.Builder<Attribute, AttributeModifier> b, EquipmentSlot slot, Attribute what, String name, double n, AttributeModifier.Operation how) {
            if (what != null) {
                b.put(what, new AttributeModifier(UUID.nameUUIDFromBytes(("behemothmoon " + name + " " + slot).getBytes()), "Heritage " + name, n, how));
            }
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.heritage.tenue." + tenue.id).withStyle(tenue.couleur));
            for (String k : new String[]{".a", ".b", ".c"}) {
                boolean haut = k.equals(".a") && dev.behemothmoon.fusion.Transcendance.est(s); // v2.46.0: with its quarter more
                t.add(Component.translatable("behemothmoon.heritage.tenue." + tenue.id + (haut ? ".haut" : k)).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    // ------------------------------------------------------------------ weapons, relics, materials

    private static void lignes(String id, List<Component> t) {
        ChatFormatting c = de(id).couleur;
        t.add(Component.translatable("behemothmoon.heritage." + id + ".a").withStyle(c));
        for (String k : new String[]{".b", ".c", ".d"}) {
            String key = "behemothmoon.heritage." + id + k;
            if (net.minecraft.locale.Language.getInstance().has(key)) {
                MutableComponent m = Component.translatable(key);
                t.add(m.withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** What is drawn in 3D in the hand: its model is creatures/butin_{name}.glb. */
    public interface Relief {
        String modele();
    }

    public static void rendu(Consumer<IClientItemExtensions> c) {
        c.accept(dev.behemothmoon.client.HeritageRenderer.extension());
    }

    private enum Forge implements Tier {
        THALVEN(4200, "thalven_geode"), KORVATH(6200, "korvath_ingot"), LEGION(7000, "legion_scale");

        private final int uses;
        private final String matiere;

        Forge(int uses, String matiere) {
            this.uses = uses;
            this.matiere = matiere;
        }

        @Override
        public int getUses() {
            return uses;
        }

        @Override
        public float getSpeed() {
            return 14.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 6.0F;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 18;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(objet(matiere));
        }
    }

    private static final UUID PORTEE = UUID.fromString("0b9b7a54-7f3e-4f0e-9d55-6a37e1c1d2f7");

    /** The claw, the hammer, the sword: each blow is a sword's, the right click is the boss's gesture. */
    public static final class Arme extends SwordItem implements Relief {
        final String id;
        private final Multimap<Attribute, AttributeModifier> mods;

        Arme(String id, int damage, float speed, int uses, double reach) {
            super(Forge.valueOf(de(id).name()), damage, speed, new Properties().durability(uses).fireResistant().rarity(Rarity.EPIC));
            this.id = id;
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
            if (reach > 0) {
                b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(PORTEE, "Heritage reach", reach, AttributeModifier.Operation.ADDITION));
            }
            mods = b.build();
        }

        @Override
        public String modele() {
            return "butin_" + id;
        }

        @Override
        @SuppressWarnings("deprecation")
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.MAINHAND ? mods : super.getDefaultAttributeModifiers(slot);
        }

        /** The claw and the hammer have a sweep of their own. */
        @Override
        public boolean canPerformAction(ItemStack stack, net.minecraftforge.common.ToolAction action) {
            return (id.equals("legion_sword") || action != net.minecraftforge.common.ToolActions.SWORD_SWEEP) && super.canPerformAction(stack, action);
        }

        @Override
        public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
            return id.equals("korvath_hammer") && Pouvoirs.marteauDehors(player); // (his hammer is away: an empty hand does not strike with it)
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (attacker instanceof net.minecraft.server.level.ServerPlayer p) {
                Pouvoirs.balayage(p, target, id);
            }
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResultHolder.pass(s);
            }
            if (id.equals("legion_sword") && !p.isSecondaryUseActive() && p.getOffhandItem().is(objet("legion_dragon")) && !p.getCooldowns().isOnCooldown(objet("legion_dragon"))) {
                return InteractionResultHolder.pass(s); // (with the dragon on the other arm, the simple click is its breath; sneaking keeps the crescent)
            }
            if (id.equals("korvath_hammer") && !Pouvoirs.pretAuBond(p)) {
                if (Pouvoirs.marteauDehors(p)) {
                    return InteractionResultHolder.fail(s);
                }
                p.startUsingItem(hand);
                return InteractionResultHolder.consume(s);
            }
            boolean ok = Pouvoirs.demander(p, hand, id.equals("thalven_claw") ? Pouvoirs.Geste.ASCENSION : id.equals("korvath_hammer") ? Pouvoirs.Geste.BOND : Pouvoirs.Geste.CROISSANT);
            return ok ? InteractionResultHolder.consume(s) : InteractionResultHolder.fail(s);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack s) {
            return id.equals("korvath_hammer") ? UseAnim.SPEAR : UseAnim.NONE;
        }

        @Override
        public int getUseDuration(ItemStack s) {
            return id.equals("korvath_hammer") ? 72000 : 0;
        }

        @Override
        public void releaseUsing(ItemStack s, Level l, LivingEntity e, int left) {
            if (e instanceof Player p && id.equals("korvath_hammer") && getUseDuration(s) - left >= Pouvoirs.ARMER) {
                Pouvoirs.demander(p, p.getUsedItemHand(), Pouvoirs.Geste.LANCER);
            }
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes(id, t);
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> c) {
            rendu(c);
        }
    }

    /** The horn, the book, the bracelet, the dragon and the heart: in either hand. */
    public static final class Relique extends Item implements Relief {
        final String id;

        Relique(String id, int uses) {
            super(new Properties().durability(uses).fireResistant().rarity(Rarity.EPIC));
            this.id = id;
        }

        @Override
        public String modele() {
            return "butin_" + id;
        }

        @Override
        public boolean isValidRepairItem(ItemStack s, ItemStack with) {
            return with.is(objet(matiere(de(id))));
        }

        @Override
        public int getEnchantmentValue() {
            return 12;
        }

        /** Those one holds down: the horn's call, the breath, the shield. */
        @Override
        public int getUseDuration(ItemStack s) {
            return switch (id) {
                case "korvath_horn" -> Pouvoirs.Geste.APPEL.duree;
                case "legion_dragon" -> Pouvoirs.SOUFFLER;
                case "khar_zuul_heart" -> Pouvoirs.Geste.BOUCLIER.duree;
                default -> 0;
            };
        }

        @Override
        public UseAnim getUseAnimation(ItemStack s) {
            return id.equals("korvath_horn") ? UseAnim.TOOT_HORN : UseAnim.NONE;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (id.equals("ysmera_bracelet") && Poignet.existe()) {
                if (p instanceof net.minecraft.server.level.ServerPlayer sp) {
                    Poignet.passer(sp, s);
                }
                return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), l.isClientSide);
            }
            Pouvoirs.Geste g = switch (id) {
                case "korvath_horn" -> Pouvoirs.Geste.APPEL;
                case "ysmera_grimoire" -> p.isSecondaryUseActive() ? Pouvoirs.Geste.ECLAIRS : Pouvoirs.Geste.RAYON;
                case "ysmera_bracelet" -> Pouvoirs.Geste.ENTRAVE;
                case "legion_dragon" -> Pouvoirs.Geste.SOUFFLE;
                default -> Pouvoirs.Geste.BOUCLIER;
            };
            if (!Pouvoirs.demander(p, hand, g)) {
                return InteractionResultHolder.fail(s);
            }
            if (getUseDuration(s) > 0) {
                p.startUsingItem(hand);
            }
            return InteractionResultHolder.consume(s);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            Pouvoirs.relacher(e);
            return s;
        }

        @Override
        public void releaseUsing(ItemStack s, Level l, LivingEntity e, int left) {
            Pouvoirs.relacher(e);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes(id, t);
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> c) {
            rendu(c);
        }
    }

    /** The Bow of the Three Stars (v2.38.0): any arrow, no recharge; each becomes one great arrow that opens into three. */
    public static final class Arc extends BowItem implements Relief {
        Arc() {
            super(new Properties().durability(4800).fireResistant().rarity(Rarity.EPIC));
        }

        @Override
        public String modele() {
            return "butin_khar_zuul_bow";
        }

        @Override
        public boolean isValidRepairItem(ItemStack s, ItemStack with) {
            return with.is(objet("khar_zuul_meteor"));
        }

        @Override
        public int getEnchantmentValue() {
            return 18;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
            InteractionResultHolder<ItemStack> r = super.use(l, p, hand);
            if (r.getResult() == net.minecraft.world.InteractionResult.FAIL && p instanceof net.minecraft.server.level.ServerPlayer && p.getProjectile(p.getItemInHand(hand)).isEmpty()) {
                p.displayClientMessage(Component.translatable("behemothmoon.heritage.refus.fleche").withStyle(ChatFormatting.GRAY), true);
            }
            return r;
        }

        @Override
        public void releaseUsing(ItemStack s, Level l, LivingEntity e, int left) {
            if (!(e instanceof Player p)) {
                return;
            }
            boolean free = p.getAbilities().instabuild || s.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.INFINITY_ARROWS) > 0;
            ItemStack ammo = p.getProjectile(s);
            int held = net.minecraftforge.event.ForgeEventFactory.onArrowLoose(s, l, p, getUseDuration(s) - left, !ammo.isEmpty() || free);
            if (held < 0 || ammo.isEmpty() && !free) {
                return;
            }
            float power = getPowerForTime(held);
            if (power < 0.1F) {
                return;
            }
            boolean kept = p.getAbilities().instabuild || ammo.isEmpty() || ammo.getItem() instanceof net.minecraft.world.item.ArrowItem a && a.isInfinite(ammo, s, p);
            if (p instanceof net.minecraft.server.level.ServerPlayer sp) {
                Pouvoirs.tirer(sp, s, ammo.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.ARROW) : ammo.copyWithCount(1), power);
                s.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(p.getUsedItemHand()));
            }
            if (!kept) {
                ammo.shrink(1);
                if (ammo.isEmpty()) {
                    p.getInventory().removeItem(ammo);
                }
            }
            p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes("khar_zuul_bow", t);
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> c) {
            rendu(c);
        }
    }

    public static final class Matiere extends Item implements Relief {
        private final String id;

        Matiere(String id) {
            super(new Properties().fireResistant().rarity(Rarity.RARE));
            this.id = id;
        }

        @Override
        public String modele() {
            return "butin_" + id;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes(id, t);
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> c) {
            rendu(c);
        }
    }

    /** Every heritage's name, in the order of the way (the tests read it). */
    public static List<String> noms() {
        List<String> out = new ArrayList<>();
        ITEMS.getEntries().forEach(i -> out.add(i.getId().getPath()));
        return out;
    }

    /** What Ars Nouveau says of this one's mana (for the tests). */
    public static String arsEtat(LivingEntity e) {
        Attribute max = Ars.attribut("max_mana"), regen = Ars.attribut("mana_regen");
        return String.format("%.1f, maximum attribute %s, regeneration %s", Ars.mana(e), max == null || e.getAttribute(max) == null ? "none" : String.valueOf(e.getAttributeValue(max)), regen == null || e.getAttribute(regen) == null ? "none" : String.valueOf(e.getAttributeValue(regen)));
    }

    /** Ars Nouveau, if it is there: its two attributes and its reserve, by their names. */
    static final class Ars {
        private static final Map<String, java.util.Optional<Attribute>> CONNUS = new java.util.concurrent.ConcurrentHashMap<>();
        private static java.lang.reflect.Method capacite, solde, prendre;
        private static boolean absent;

        static Attribute attribut(String k) {
            return CONNUS.computeIfAbsent(k, n -> java.util.Optional.ofNullable(
                    net.minecraftforge.fml.ModList.get().isLoaded("ars_nouveau") ? ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("ars_nouveau", "ars_nouveau.perk." + n)) : null)).orElse(null);
        }

        private static Object reserve(LivingEntity e) {
            if (absent || !net.minecraftforge.fml.ModList.get().isLoaded("ars_nouveau")) {
                return null;
            }
            try {
                if (capacite == null) {
                    capacite = Class.forName("com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry").getMethod("getMana", LivingEntity.class);
                    Class<?> cap = Class.forName("com.hollingsworth.arsnouveau.api.mana.IManaCap");
                    solde = cap.getMethod("getCurrentMana");
                    prendre = cap.getMethod("removeMana", double.class);
                }
                return ((net.minecraftforge.common.util.LazyOptional<?>) capacite.invoke(null, e)).orElse(null);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
                absent = true;
                BehemothMoon.LOGGER.warn("[Behemoon] Ars Nouveau's mana cannot be read, the solar grimoire costs none: {}", x.toString());
                return null;
            }
        }

        /** The mana left, or -1 without Ars Nouveau. */
        static double mana(LivingEntity e) {
            Object r = reserve(e);
            try {
                return r == null ? -1 : (double) solde.invoke(r);
            } catch (ReflectiveOperationException x) {
                absent = true;
                return -1;
            }
        }

        /** Pays, or says it cannot; free without Ars Nouveau. */
        static boolean payer(LivingEntity e, double n) {
            Object r = reserve(e);
            if (r == null) {
                return true;
            }
            try {
                if ((double) solde.invoke(r) < n) {
                    return false;
                }
                prendre.invoke(r, n);
                return true;
            } catch (ReflectiveOperationException x) {
                absent = true;
                return true;
            }
        }

        private Ars() {
        }
    }
}
