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

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            super.appendHoverText(s, l, t, f);
            t.add(Component.translatable("behemothmoon.fusion.greffon.pose").withStyle(ChatFormatting.DARK_GRAY));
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
        ITEMS.register("prisme_des_mondes", Prisme.Objet::new);
        ITEMS.register("eclat_de_memoire", Souvenirs.Eclat::new);
        ITEMS.register(bus);
    }

    private static void simple(String id) {
        ITEMS.register(id, () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON)));
    }

    public static Item objet(String id) {
        return ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
    }
}
