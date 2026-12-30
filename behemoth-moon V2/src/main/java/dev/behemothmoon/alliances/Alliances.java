package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.AnvilWork;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * v2.49.0 - lot 7, the last twelve bonds between mods: black nickel ({@link NickelNoir}) and star glass ({@link Etoiles}), and what they make in the
 * others' hands - Create, Mekanism, Applied Energistics, Refined Storage, Ars Nouveau, Occultism, Goety, Nature's Aura, EvilCraft, the aircraft.
 * What needs another mod's classes lives in a package of its own, loaded only when that mod is there. Nobody's recipe is touched.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Alliances {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, BehemothMoon.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> LECTEURS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, BehemothMoon.MOD_ID);

    public static final RegistryObject<Block> MINERAI = bloc("black_nickel_ore", () -> new NickelNoir.Minerai(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE).strength(8.0F, 12.0F).lightLevel(s -> 3)));
    public static final RegistryObject<Block> BLOC = bloc("black_nickel_block", () -> new Block(BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK).mapColor(MapColor.COLOR_BLACK)));
    public static final RegistryObject<Block> ETOILE = bloc("etoile_tombee",
            () -> new Etoiles.Tombee(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.2F, 1200).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().lightLevel(s -> 15)));
    public static final RegistryObject<RecipeType<FeuDeVesh>> FEU = TYPES.register("feu_de_vesh", () -> new RecipeType<>() {
        @Override
        public String toString() {
            return "behemothmoon:feu_de_vesh";
        }
    });
    public static final RegistryObject<RecipeSerializer<FeuDeVesh>> LECTEUR_FEU = LECTEURS.register("feu_de_vesh", FeuDeVesh.Lecteur::new);

    /** At the anvil: what a gem gains a rank for. */
    public static final int PRIX_GEMME = 40;
    static final String[] RARETES = {"common", "uncommon", "rare", "epic", "mythic", "ancient"};

    static {
        for (String i : new String[]{"raw_black_nickel", "black_nickel_ingot"}) {
            ITEMS.register(i, () -> new Item(new Item.Properties().fireResistant()));
        }
        ITEMS.register("verre_d_etoile", () -> new Chose("verre_d_etoile", 64, Rarity.RARE, ChatFormatting.AQUA));
        ITEMS.register("quille_selenite", () -> new Chose("quille_selenite", 8, Rarity.RARE, ChatFormatting.AQUA));
        ITEMS.register("serment_legionnaire", Serviteurs.Serment::new);
        ITEMS.register("sifflet_picore_lune", Familier.Sifflet::new);
        ITEMS.register("sang_ysmera", SangYsmera.Fiole::new);
    }

    private Alliances() {
    }

    public static boolean la(String mod) {
        return ModList.get().isLoaded(mod);
    }

    private static RegistryObject<Block> bloc(String id, java.util.function.Supplier<Block> b) {
        RegistryObject<Block> r = BLOCS.register(id, b);
        ITEMS.register(id, () -> new BlockItem(r.get(), new Item.Properties().fireResistant()) {
            @Override
            public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
                lignes(id, t, ChatFormatting.AQUA);
            }
        });
        return r;
    }

    public static void register(IEventBus bus) {
        if (la("create")) {
            dev.behemothmoon.alliances.create.Bruleur.enregistrer(bus);
        }
        if (la("mekanism")) {
            dev.behemothmoon.alliances.mekanism.ModuleLunaire.enregistrer(bus);
        }
        if (la("ae2")) {
            dev.behemothmoon.alliances.ae2.Cellules.enregistrer(bus);
        }
        if (la("refinedstorage")) {
            dev.behemothmoon.alliances.rs.Disques.enregistrer();
        }
        if (la("ars_nouveau")) {
            dev.behemothmoon.alliances.ars.Glyphes.enregistrer();
        }
        if (la("goety")) {
            dev.behemothmoon.alliances.goety.FocusEcarlate.enregistrer();
        }
        BLOCS.register(bus);
        ENTITES.register(bus);
        TYPES.register(bus);
        LECTEURS.register(bus);
        ITEMS.register(bus);
    }

    /** behemothmoon.alliances.{key}.a, .b, .c, .d: the first in colour. */
    public static void lignes(String cle, List<Component> t, ChatFormatting c) {
        for (String k : new String[]{".a", ".b", ".c", ".d"}) {
            String key = "behemothmoon.alliances." + cle + k;
            if (Language.getInstance().has(key)) {
                t.add(Component.translatable(key).withStyle(k.equals(".a") ? c : ChatFormatting.GRAY));
            }
        }
    }

    /** A thing with its lines of explanation. */
    public static class Chose extends Item {
        private final String cle;
        private final ChatFormatting couleur;

        public Chose(String cle, int pile, Rarity r, ChatFormatting couleur) {
            super(new Properties().stacksTo(pile).fireResistant().rarity(r));
            this.cle = cle;
            this.couleur = couleur;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            lignes(cle, t, couleur);
        }
    }

    // ------------------------------------------------------------------ star glass on a gem of Behemoon (Apotheosis)

    /** Its rank, from 0 (common) to 5 (ancient); -1: not one of our gems. */
    public static int rang(ItemStack s) {
        var id = ForgeRegistries.ITEMS.getKey(s.getItem());
        if (id == null || !id.equals(new ResourceLocation("apotheosis", "gem")) || !s.hasTag() || !s.getTag().getString("gem").startsWith(BehemothMoon.MOD_ID + ":")) {
            return -1;
        }
        String r = s.getTag().getCompound("affix_data").getString("rarity");
        for (int i = 0; i < RARETES.length; i++) {
            if (r.equals("apotheosis:" + RARETES[i])) {
                return i;
            }
        }
        return -1;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void enclume(AnvilUpdateEvent e) {
        int r = AnvilWork.heliorite() && e.getRight().is(dev.behemothmoon.arsenal.Arsenal.objet("verre_d_etoile")) ? rang(e.getLeft()) : -1;
        if (r >= 0 && r < RARETES.length - 1) {
            ItemStack o = e.getLeft().copyWithCount(1);
            var t = o.getOrCreateTag().getCompound("affix_data");
            t.putString("rarity", "apotheosis:" + RARETES[r + 1]);
            o.getTag().put("affix_data", t);
            e.setOutput(o);
            e.setMaterialCost(1);
            e.setCost(PRIX_GEMME);
        }
    }
}
