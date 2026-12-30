package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * v2.48.0 - lot 6 of the bonds between mods: weapons, relics and companions (Alexandre, 30/12: "more ideas at once, without botching them").
 * The weapon of the three peoples ({@link Peuples}), the blade of the dragons and Khar'Zuul's katana ({@link Lame}, {@link Lames}), Cataclysm's
 * weapons plated under Behemoon's moon and the seal that nothing breaks ({@link Alliages}), a relic for each people and the ring of the black
 * heart ({@link Reliques}), the golden hammer ({@link MarteauDore}), the feast ({@link Festin}), the selenite automaton ({@link Automate}).
 * All of it is made from what Behemoon gives, and nobody else's recipe is touched.
 */
public final class Arsenal {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFETS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, BehemothMoon.MOD_ID);

    public static final RegistryObject<Block> FESTIN = BLOCS.register("festin_des_trois_peuples",
            () -> new Festin(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.6F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> TETE = BLOCS.register("tete_selenienne",
            () -> new Automate.Tete(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(2.0F, 12).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 7)));
    public static final RegistryObject<EntityType<Automate>> AUTOMATE = ENTITES.register("automate_selenien",
            () -> EntityType.Builder.<Automate>of(Automate::new, MobCategory.MISC).sized(0.8F, 1.65F).clientTrackingRange(8).fireImmune().build("automate_selenien"));
    public static final RegistryObject<MobEffect> EFFET_FESTIN = EFFETS.register("festin", Festin.Effet::new);

    static {
        ITEMS.register("peuples_lame", () -> new Lame("peuples_lame", 45, -2.4F, 8000, 0.5));
        ITEMS.register("peuples_arc", Peuples.Arc::new);
        ITEMS.register("peuples_marteau", () -> new Lame("peuples_marteau", 63, -3.1F, 8000, 0.5));
        ITEMS.register("lame_des_dragons", () -> new Lame("lame_des_dragons", 49, -2.4F, 7600, 0.5));
        ITEMS.register("katana_khar_zuul", () -> new Lame("katana_khar_zuul", 43, -2.0F, 7000, 0.5));
        ITEMS.register("soif_ysmera", () -> new Lame("soif_ysmera", 47, -2.2F, 7600, 0.5)); // v2.49.0
        ITEMS.register("marteau_dore", MarteauDore::new);
        for (Reliques.Peuple p : Reliques.Peuple.values()) {
            ITEMS.register(p.id, () -> new Reliques.Relique(p));
        }
        ITEMS.register("anneau_coeur_noir", Reliques.Anneau::new);
        for (String i : new String[]{"ignitium_ecarlate", "cursium_lunaire", "sceau_eternel"}) {
            ITEMS.register(i, () -> new Chose(i));
        }
        ITEMS.register("plat_val", () -> plat("plat_val", MobEffects.REGENERATION, 200, 1));
        ITEMS.register("plat_croissant", () -> plat("plat_croissant", MobEffects.MOVEMENT_SPEED, 3600, 1));
        ITEMS.register("plat_legion", () -> plat("plat_legion", MobEffects.DAMAGE_BOOST, 3600, 0));
        ITEMS.register("festin_des_trois_peuples", () -> new Pose(FESTIN.get(), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "festin"));
        ITEMS.register("tete_selenienne", () -> new Pose(TETE.get(), new Item.Properties().rarity(Rarity.RARE), "tete_selenienne"));
    }

    private Arsenal() {
    }

    public static void register(IEventBus bus) {
        BLOCS.register(bus);
        ENTITES.register(bus);
        EFFETS.register(bus);
        ITEMS.register(bus);
    }

    public static Item objet(String id) {
        return ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
    }

    /** What is written under its name: behemothmoon.arsenal.{key}.a, .b, .c, .d - the first in colour. */
    public static void lignes(String cle, List<Component> t, ChatFormatting c) {
        t.add(Component.translatable("behemothmoon.arsenal." + cle + ".a").withStyle(c));
        for (String k : new String[]{".b", ".c", ".d"}) {
            String key = "behemothmoon.arsenal." + cle + k;
            if (net.minecraft.locale.Language.getInstance().has(key)) {
                t.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** A thing with its lines of explanation. */
    static class Chose extends Item {
        private final String cle;

        Chose(String cle) {
            super(new Properties().fireResistant().rarity(Rarity.EPIC));
            this.cle = cle;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes(cle, t, ChatFormatting.AQUA);
        }
    }

    static final class Pose extends BlockItem {
        private final String cle;

        Pose(Block b, Properties p, String cle) {
            super(b, p);
            this.cle = cle;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes(cle, t, ChatFormatting.AQUA);
        }
    }

    private static Item plat(String cle, MobEffect e, int ticks, int amp) {
        FoodProperties f = new FoodProperties.Builder().nutrition(14).saturationMod(0.9F).effect(() -> new MobEffectInstance(e, ticks, amp), 1).build();
        return new Item(new Item.Properties().food(f).stacksTo(16).craftRemainder(Items.BOWL).rarity(Rarity.UNCOMMON)) {
            @Override
            public ItemStack finishUsingItem(ItemStack s, Level l, net.minecraft.world.entity.LivingEntity who) {
                ItemStack r = super.finishUsingItem(s, l, who);
                if (who instanceof net.minecraft.world.entity.player.Player p && !p.getAbilities().instabuild) {
                    if (r.isEmpty()) {
                        return new ItemStack(Items.BOWL);
                    }
                    if (!l.isClientSide && !p.getInventory().add(new ItemStack(Items.BOWL))) {
                        p.drop(new ItemStack(Items.BOWL), false);
                    }
                }
                return r;
            }

            @Override
            public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
                lignes(cle, t, ChatFormatting.GOLD);
            }
        };
    }
}
