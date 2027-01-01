package dev.behemothmoon.liens;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.LegionBrain;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.43.0 - what ties Behemoon to the pack's other great mods (Alexandre, 27/12), first lot. The recipes, bees, data models, pots and gems are
 * data (tools/v243/liens.py); here are the few pieces their machines need - only when the mod that uses them is there - and the way
 * the gems of Behemoon are found. The seeds are in {@link CulturesMystiques}, read by Mystical Agriculture alone.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Liens {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    /** The same chances as Apotheosis gives to its own monsters; the Drake de Vesh, far rarer, much more; an ore of the Vale, little. */
    private static final float COMBAT = 0.045F, DRAKE = 0.20F, MINERAI = 0.015F;
    private static final TagKey<Block> MINERAIS = TagKey.create(net.minecraft.core.registries.Registries.BLOCK, new ResourceLocation("forge", "ores"));

    private Liens() {
    }

    static boolean la(String mod) {
        return ModList.get().isLoaded(mod);
    }

    public static void register(IEventBus bus) {
        for (String m : new String[]{"lunar_silver", "sanguinite"}) {
            if (la("create")) {
                piece("crushed_raw_" + m);
            }
            if (la("mekanism")) {
                for (String k : new String[]{"dust_", "dirty_dust_", "clump_", "shard_"}) {
                    piece(k + m);
                }
            }
        }
        if (la("create")) {
            piece("plaque_inachevee");
        }
        if (la("hostilenetworks")) {
            piece("behemoon_prediction");
        }
        ITEMS.register(bus);
    }

    private static void piece(String id) {
        ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    // ------------------------------------------------------------------ the gems (Apotheosis)

    /** One of the four gems of Behemoon (data/behemothmoon/gems), of a rarity drawn at random or given; empty without Apotheosis. */
    public static ItemStack gemme(String nom, @Nullable String rarete, RandomSource r) {
        Item i = la("apotheosis") ? ForgeRegistries.ITEMS.getValue(new ResourceLocation("apotheosis", "gem")) : null;
        if (i == null || i == net.minecraft.world.item.Items.AIR) {
            return ItemStack.EMPTY;
        }
        if (rarete == null) {
            float f = r.nextFloat();
            rarete = nom.equals("vesh") ? f < 0.65F ? "epic" : f < 0.93F ? "mythic" : "ancient" : f < 0.60F ? "rare" : f < 0.88F ? "epic" : f < 0.98F ? "mythic" : "ancient";
        }
        ItemStack s = new ItemStack(i);
        CompoundTag t = s.getOrCreateTag();
        t.putString("gem", BehemothMoon.MOD_ID + ":" + nom);
        CompoundTag a = new CompoundTag();
        a.putString("rarity", "apotheosis:" + rarete);
        t.put("affix_data", a);
        return s;
    }

    /** Whose gem this creature may carry: the Legion's soldiers, the Drake, whatever fights by the seas of the Crescent; null: none. */
    @Nullable
    static String porteur(Mob m) {
        if (m instanceof fr.behemoon.syrkha.Syrkha) {
            return "vesh";
        }
        if (LegionBrain.legion(m)) {
            return "legion";
        }
        if (m instanceof Monster || m.getAttribute(Attributes.ATTACK_DAMAGE) == null || m.getAttributeValue(Attributes.ATTACK_DAMAGE) <= 0 || !(m.getTarget() instanceof ServerPlayer)) {
            return null; // (Apotheosis looks after the monsters itself; a beast that did not fight carries nothing)
        }
        var b = m.level().getBiome(m.blockPosition());
        return b.is(Behemoon.SELENIAN_VALE) ? null : b.unwrapKey().map(k -> k.location().getPath().startsWith("regolith")).orElse(false) ? "croissant" : "legion";
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void butin(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel w) || w.dimension() != Behemoon.LEVEL || !(e.getSource().getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer || !la("apotheosis")) {
            return;
        }
        String g = porteur(m);
        if (g != null && w.random.nextFloat() < (g.equals("vesh") ? DRAKE : COMBAT)) {
            e.getDrops().add(new ItemEntity(w, m.getX(), m.getY() + 0.3, m.getZ(), gemme(g, null, w.random)));
        }
    }

    /** The Vale is at peace: its gem sleeps in its ores (not with Silk Touch). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void mine(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel w) || w.dimension() != Behemoon.LEVEL || !(e.getPlayer() instanceof ServerPlayer p) || p instanceof FakePlayer || p.isCreative() || !e.getState().is(MINERAIS) || !la("apotheosis")) {
            return;
        }
        BlockPos q = e.getPos();
        if (w.getBiome(q).is(Behemoon.SELENIAN_VALE) && e.getState().canHarvestBlock(w, q, p) && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, p.getMainHandItem()) == 0 && w.random.nextFloat() < MINERAI) {
            Vec3 c = q.getCenter();
            w.addFreshEntity(new ItemEntity(w, c.x, c.y, c.z, gemme("val", null, w.random)));
        }
    }

    // ------------------------------------------------------------------ the seed of heliorite (Mystical Agriculture)

    private static final ResourceLocation HELIORITE = new ResourceLocation("mysticalagriculture", "heliorite_crop");

    /** Heliorite, grown: three times in four the plant does not answer, whoever hurries it. */
    @SubscribeEvent
    public static void pousse(BlockEvent.CropGrowEvent.Pre e) {
        if (HELIORITE.equals(ForgeRegistries.BLOCKS.getKey(e.getState().getBlock())) && e.getLevel().getRandom().nextInt(4) != 0) {
            e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    // ------------------------------------------------------------------ JEI

    /** A page of JEI: its text, the mods it speaks of, and the things it is found on. */
    public record Page(String cle, String mods, String objets) {
    }

    private static final String MINES = "lunar_silver_ore deep_lunar_silver_ore sanguinite_ore deep_sanguinite_ore selenite_ore deep_selenite_ore ";
    private static final String ARTS = "alliage_des_arts feuille_heliorite heliorite_chargee circuit_lunaire processeur_lunaire ame_de_sanguinite";
    private static final String GREFFONS = "greffon_thalven greffon_korvath greffon_ysmera greffon_legion greffon_khar_zuul";
    private static final String TOURELLES = "sentinelles:ballista_turret sentinelles:heliorite_turret sentinelles:ballista_bolt legion_baliste";
    public static final List<Page> PAGES = List.of(
            new Page("create", "create", MINES + "raw_lunar_silver raw_sanguinite crushed_raw_lunar_silver crushed_raw_sanguinite"),
            new Page("plaques", "create", "plaque_inachevee plaque_trempe_1 plaque_trempe_2 plaque_trempe_3 presse_trempe"),
            new Page("mekanism", "mekanism", MINES + "raw_lunar_silver raw_sanguinite dust_lunar_silver dust_sanguinite dirty_dust_lunar_silver dirty_dust_sanguinite clump_lunar_silver clump_sanguinite shard_lunar_silver shard_sanguinite"),
            new Page("antimatiere", "mekanism", "deep_heliorite_ore heliorite"),
            new Page("graines", "mysticalagriculture", "lunar_silver_ingot sanguinite_ingot selenite_gem mysticalagriculture:lunar_silver_seeds mysticalagriculture:sanguinite_seeds mysticalagriculture:selenite_seeds"),
            new Page("graines_heliorite", "mysticalagriculture mysticalagradditions", "heliorite heliorite_block mysticalagriculture:heliorite_seeds mysticalagriculture:heliorite_essence"),
            new Page("graines_creatures", "mysticalagriculture", "ecaille_de_vesh fragment_de_basalte criniere_valcorne peau_valcorne mysticalagriculture:drake_de_vesh_seeds mysticalagriculture:lava_golem_seeds mysticalagriculture:valcorne_seeds"),
            new Page("abeilles", "productivebees", "pollen_jade jade_bell selenite_rose lunar_silver_block sanguinite_block heliorite productivebees:stone_nest"),
            new Page("modeles", "hostilenetworks", "behemoon_prediction hostilenetworks:blank_data_model"),
            new Page("pots", "botanypots", "graines_orge_ilun graines_seigle_embruns bouture_prunellier jade_sapling selenian_soil selenian_grass"),
            new Page("reseau", "aeinfinitybooster", "selenite_gem lunar_silver_ingot aeinfinitybooster:dimension_card"),
            new Page("chaos", "draconicevolution", "khar_zuul_meteor draconicevolution:chaos_shard"),
            new Page("alliage", "create mekanism ae2 ars_nouveau mysticalagradditions draconicevolution", ARTS), new Page("alliage2", "create mekanism ae2 ars_nouveau mysticalagradditions draconicevolution", ARTS),
            new Page("transcendance", "", "enclume_heliorite alliage_des_arts thalven_chestplate korvath_chestplate ysmera_chestplate legion_chestplate khar_zuul_chestplate"),
            new Page("greffes", "", GREFFONS), new Page("greffes2", "", GREFFONS),
            new Page("prisme", "", "prisme_des_mondes"), new Page("blason", "", "blason_des_cinq"), // v2.46.0
            // v2.48.0
            new Page("peuples", "", "peuples_lame peuples_arc peuples_marteau"), new Page("dragons", "iceandfire", "lame_des_dragons"), new Page("katana", "lunardynasty", "katana_khar_zuul"),
            new Page("plaque", "cataclysm", "ignitium_ecarlate cursium_lunaire"), new Page("sceau", "forbidden_arcanus", "sceau_eternel"), new Page("reliques", "artifacts", "relique_val relique_croissant relique_legion"),
            new Page("anneau", "enigmaticlegacy", "anneau_coeur_noir"), new Page("marteau", "goldenwarden", "marteau_dore"), new Page("festin", "farmersdelight", "festin_des_trois_peuples plat_val plat_croissant plat_legion"),
            new Page("automate", "behemoon_robotics", "tete_selenienne selenite_gem"),
            new Page("robot", "behemoon_robotics", "behemoon_robotics:mechanical_head behemoon_robotics:create_robot_spawn_egg"), // v2.50.0
            // v2.49.0
            new Page("nickel", "", "black_nickel_ore raw_black_nickel black_nickel_ingot black_nickel_block"), new Page("etoile", "", "etoile_tombee verre_d_etoile"), new Page("bruleur", "create", "bruleur_de_vesh"),
            new Page("module", "mekanism", "module_lunaire"), new Page("cellules", "ae2", "composant_heliorite cellule_heliorite cellule_heliorite_fluide"), new Page("cellules", "refinedstorage", "disque_heliorite disque_heliorite_fluide"),
            new Page("glyphes", "ars_nouveau", "glyph_sceau_de_sang glyph_lumiere_de_jade glyph_maree_lunaire"), new Page("serment", "occultism", "serment_legionnaire"), new Page("picore", "occultism", "sifflet_picore_lune"),
            new Page("focus", "goety", "focus_ecarlate"), new Page("sang", "evilcraft", "sang_ysmera soif_ysmera"), new Page("aura", "naturesaura", "jade_sapling jade_leaves jade_blossom_leaves"),
            new Page("quille", "immersive_aircraft", "quille_selenite"), new Page("pirates", "thieves_tides", "fragment_de_basalte toile_du_croissant thieves_tides:basalt_cannonball thieves_tides:crescent_sails"),
            new Page("tourelles", "sentinelles", TOURELLES), new Page("tourelles2", "sentinelles", TOURELLES), // v2.47.0
            new Page("sorts", "irons_spellbooks", "thalven_geode korvath_ingot ysmera_sun legion_scale khar_zuul_meteor"),
            new Page("foyer", "", "foyer_de_vesh"), new Page("failles", "", "eclat_de_faille cle_des_mondes"), // v2.45.0
            new Page("souvenirs", "", "eclat_de_memoire statue_de_khar_zuul"), new Page("souvenirs2", "", "eclat_de_memoire statue_de_khar_zuul"),
            new Page("gemmes", "apotheosis", "ecaille_de_vesh lunar_silver_ore selenite_ore @val @croissant @legion @vesh"));

    /** What a page is found on, the things of absent mods left out. */
    public static List<ItemStack> objets(Page g) {
        List<ItemStack> l = new ArrayList<>();
        for (String mod : g.mods.split(" ")) {
            if (!mod.isEmpty() && !la(mod)) {
                return l;
            }
        }
        for (String o : g.objets.split(" ")) {
            if (o.startsWith("@")) {
                l.add(gemme(o.substring(1), "epic", RandomSource.create()));
                continue;
            }
            Item i = ForgeRegistries.ITEMS.getValue(o.contains(":") ? new ResourceLocation(o) : BehemothMoon.id(o));
            if (i == null || i == net.minecraft.world.item.Items.AIR) {
                BehemothMoon.LOGGER.warn("[Behemoon] links: no item {} for the page {}", o, g.cle);
            } else {
                l.add(new ItemStack(i));
            }
        }
        l.removeIf(ItemStack::isEmpty);
        return l;
    }
}
