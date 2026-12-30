package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Heritages.Tenue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * v2.44.0 - what melts the pack's mods together once Behemoon is reached (Alexandre, 27/12: "you can have better ideas than that"). Not one
 * more recipe between two mods, but things that take any mod as it is: a boss's power grafted on any weapon ({@link Greffes}), a prism that
 * lights up with the worlds one wears ({@link Prisme}), a shard that remembers any boss and gives him back at Khar'Zuul's statue
 * ({@link Souvenirs}); and the alloy five mods must make together, which transcends the bosses' suits ({@link Transcendance}).
 * All of it is made from what Behemoon gives: nothing here stands on the way of the tiers.
 */
public final class Fusions {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> AMES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BehemothMoon.MOD_ID);

    // v2.45.0 - the hearth of Vesh, the rifts of the worlds
    public static final RegistryObject<Foyer.Bloc> FOYER = BLOCS.register("foyer_de_vesh", () -> new Foyer.Bloc(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK).strength(5, 1200).requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK).noOcclusion()
            .lightLevel(s -> s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 15 : 0)));
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<Foyer.Ame>> FOYER_BE = AMES.register("foyer_de_vesh",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(Foyer.Ame::new, FOYER.get()).build(null));
    public static final RegistryObject<net.minecraft.world.inventory.MenuType<Foyer.Menu>> FOYER_MENU = MENUS.register("foyer_de_vesh",
            () -> new net.minecraft.world.inventory.MenuType<>(Foyer.Menu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final RegistryObject<net.minecraft.world.entity.EntityType<Faille>> FAILLE = ENTITES.register("faille",
            () -> net.minecraft.world.entity.EntityType.Builder.<Faille>of(Faille::new, net.minecraft.world.entity.MobCategory.MISC).sized(1.8F, 3.6F).clientTrackingRange(10).updateInterval(10).fireImmune().noSave().build("faille"));

    private Fusions() {
    }

    /** A thing with its two lines of explanation. */
    static class Chose extends Item {
        private final String cle;
        private final ChatFormatting couleur;

        Chose(String cle, Rarity r, ChatFormatting couleur) {
            super(new Properties().fireResistant().rarity(r));
            this.cle = cle;
            this.couleur = couleur;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.fusion." + cle + ".a").withStyle(couleur));
            t.add(Component.translatable("behemothmoon.fusion." + cle + ".b").withStyle(ChatFormatting.GRAY));
        }
    }

    /** What is set on a weapon at an anvil. */
    public static final class Greffon extends Chose {
        public final Tenue tenue;

        Greffon(Tenue t) {
            super("greffon_" + t.id, Rarity.EPIC, Greffes.couleur(t));
            tenue = t;
        }

        /** v2.45.0 (Alexandre, 28/12): one graft serves five weapons. */
        public static final int FOIS = 5;

        public static int reste(ItemStack s) {
            return s.hasTag() && s.getTag().contains("Reste") ? net.minecraft.util.Mth.clamp(s.getTag().getInt("Reste"), 1, FOIS) : FOIS;
        }

        /** The same graft once it has served, or nothing after the fifth weapon. */
        public static ItemStack servi(ItemStack s) {
            int n = reste(s) - 1;
            if (n <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack o = s.copyWithCount(1);
            o.getOrCreateTag().putInt("Reste", n);
            return o;
        }

        @Override
        public int getMaxStackSize(ItemStack s) {
            return 1;
        }

        @Override
        public boolean isBarVisible(ItemStack s) {
            return reste(s) < FOIS;
        }

        @Override
        public int getBarWidth(ItemStack s) {
            return Math.round(13F * reste(s) / FOIS);
        }

        @Override
        public int getBarColor(ItemStack s) {
            Integer c = Greffes.couleur(tenue).getColor();
            return c == null ? 0xFFFFFF : c;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            super.appendHoverText(s, l, t, f);
            t.add(Component.translatable("behemothmoon.fusion.greffon.pose").withStyle(ChatFormatting.DARK_GRAY));
            t.add(Component.translatable("behemothmoon.fusion.greffon.reste", reste(s), FOIS).withStyle(ChatFormatting.WHITE));
        }
    }

    public static void register(IEventBus bus) {
        ModList m = ModList.get();
        if (m.isLoaded("create")) {
            simple("feuille_heliorite_inachevee");
            simple("feuille_heliorite");
        }
        if (m.isLoaded("mekanism")) {
            simple("heliorite_chargee");
        }
        if (m.isLoaded("ae2")) {
            simple("circuit_lunaire");
            simple("processeur_lunaire");
        }
        if (m.isLoaded("ars_nouveau")) {
            simple("ame_de_sanguinite");
        }
        ITEMS.register("alliage_des_arts", () -> new Chose("alliage", Rarity.EPIC, ChatFormatting.AQUA));
        for (Tenue t : Tenue.values()) {
            ITEMS.register("greffon_" + t.id, () -> new Greffon(t));
        }
        ITEMS.register("blason_des_cinq", Blason.Objet::new); // v2.46.0
        ITEMS.register("prisme_des_mondes", Prisme.Objet::new);
        ITEMS.register("eclat_de_memoire", Souvenirs.Eclat::new);
        ITEMS.register("foyer_de_vesh", () -> new Foyer.Piece(FOYER.get()));
        ITEMS.register("eclat_de_faille", () -> new Chose("eclat_de_faille", Rarity.RARE, ChatFormatting.LIGHT_PURPLE));
        ITEMS.register("cle_des_mondes", Failles.Cle::new);
        BLOCS.register(bus);
        AMES.register(bus);
        MENUS.register(bus);
        ENTITES.register(bus);
        ITEMS.register(bus);
    }

    private static void simple(String id) {
        ITEMS.register(id, () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON)));
    }

    /** What only the forge of the Heliorite anvil can set, at a price that nothing lowers. */
    public static boolean aLaForge(ItemStack s) {
        return s.getItem() instanceof Greffon || s.is(objet("alliage_des_arts")) || dev.behemothmoon.arsenal.Alliages.aLaForge(s)
                || s.is(objet("verre_d_etoile")); // v2.49.0
    }

    public static Item objet(String id) {
        return ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
    }
}
