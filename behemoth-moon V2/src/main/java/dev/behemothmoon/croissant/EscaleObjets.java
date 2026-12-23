package dev.behemothmoon.croissant;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.MoonBoat;
import dev.behemothmoon.thalven.Sanctuaires;
import dev.behemothmoon.worldgen.PontDuVal;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * v2.36.0 - what the Crescent's three trades make: rope, canvas, a mooring and a hull kit for the Crescent's own boats, and the
 * cartographer's charts. A chart is rolled up; unrolled (right-click) in Behemoon it is drawn from the true relief around the
 * player, unexplored land included, as an ordinary map.
 */
public final class EscaleObjets {
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    /** Coast (islands and seas, 512 blocks), depths (256 blocks), channels (1024 blocks), the lost sanctuary, the stopovers (2048 blocks). */
    public enum Sorte {
        COTIERE(2), FONDS(1), COURANTS(3), RUINES(3), ESCALES(4);

        final byte echelle;

        Sorte(int s) {
            echelle = (byte) s;
        }

        public String id() {
            return name().equals("COTIERE") ? "carte_cotiere" : "carte_des_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final RegistryObject<Item> CORDAGE = OBJETS.register("cordage_du_croissant", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TOILE = OBJETS.register("toile_du_croissant", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> AMARRE = OBJETS.register("amarre_du_croissant", () -> new Notice(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> KIT = OBJETS.register("kit_de_radoub", () -> new Notice(new Item.Properties().stacksTo(16)));
    public static final java.util.Map<Sorte, RegistryObject<Item>> CARTES = new java.util.EnumMap<>(Sorte.class);

    static {
        for (Sorte s : Sorte.values()) {
            CARTES.put(s, OBJETS.register(s.id(), () -> new Carte(s)));
        }
    }

    private EscaleObjets() {
    }

    static void register(IEventBus bus) {
        OBJETS.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EscaleObjets::barque);
    }

    public static List<Item> objets() {
        return OBJETS.getEntries().stream().map(RegistryObject::get).toList();
    }

    /** An item with a line that tells its use. */
    private static final class Notice extends Item {
        Notice(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------------ on a boat

    private static void barque(PlayerInteractEvent.EntityInteract e) {
        ItemStack held = e.getItemStack();
        if (!(e.getTarget() instanceof MoonBoat b) || !held.is(AMARRE.get()) && !held.is(KIT.get())) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (e.getEntity() instanceof ServerPlayer p) {
            p.displayClientMessage(held.is(KIT.get()) ? radouber(p, b) : amarrer(p, b), true);
        }
    }

    static Component radouber(ServerPlayer p, MoonBoat b) {
        if (b.radoubee()) {
            return Component.translatable("behemothmoon.croissant.barque.deja").withStyle(ChatFormatting.GRAY);
        }
        prendre(p, KIT.get());
        b.radouber();
        b.level().playSound(null, b.blockPosition(), Escales.son("bois"), SoundSource.NEUTRAL, 0.9F, 1);
        return Component.translatable("behemothmoon.croissant.barque.radoub").withStyle(ChatFormatting.GREEN);
    }

    static Component amarrer(ServerPlayer p, MoonBoat b) {
        if (b.amarree()) {
            return Component.translatable("behemothmoon.croissant.barque.deja").withStyle(ChatFormatting.GRAY);
        }
        prendre(p, AMARRE.get());
        b.amarrer(true);
        b.level().playSound(null, b.blockPosition(), Escales.son("cordage"), SoundSource.NEUTRAL, 0.9F, 1);
        return Component.translatable("behemothmoon.croissant.barque.amarre").withStyle(ChatFormatting.GREEN);
    }

    static boolean prendre(ServerPlayer p, Item i) {
        return p.getAbilities().instabuild || p.getInventory().clearOrCountMatchingItems(s -> s.is(i), 1, p.inventoryMenu.getCraftSlots()) > 0;
    }

    // ------------------------------------------------------------------ the charts

    public static final class Carte extends Item {
        public final Sorte sorte;

        Carte(Sorte s) {
            super(new Item.Properties().stacksTo(16));
            sorte = s;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("item.behemothmoon." + sorte.id() + ".hint").withStyle(ChatFormatting.GRAY));
            t.add(Component.translatable("behemothmoon.croissant.carte.derouler").withStyle(ChatFormatting.DARK_PURPLE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (!(l instanceof ServerLevel level) || !(p instanceof ServerPlayer sp)) {
                return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
            }
            if (!level.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
                sp.displayClientMessage(Component.translatable("behemothmoon.croissant.carte.ailleurs").withStyle(ChatFormatting.GOLD), true);
                return InteractionResultHolder.fail(s);
            }
            BlockPos ruin = sorte == Sorte.RUINES ? Sanctuaires.pres(level, sp.blockPosition(), 6000) : null;
            if (sorte == Sorte.RUINES && ruin == null) {
                sp.displayClientMessage(Component.translatable("behemothmoon.croissant.carte.rien").withStyle(ChatFormatting.GOLD), true);
                return InteractionResultHolder.fail(s);
            }
            sp.getCooldowns().addCooldown(this, 40);
            if (!sp.getAbilities().instabuild) {
                s.shrink(1);
            }
            derouler(level, sp, sorte, ruin);
            return InteractionResultHolder.consume(s);
        }
    }

    /** Draws the chart away from the game's thread, then hands it over. */
    static void derouler(ServerLevel level, ServerPlayer p, Sorte sorte, BlockPos ruin) {
        BlockPos c = ruin != null ? ruin : p.blockPosition();
        ItemStack map = MapItem.create(level, c.getX(), c.getZ(), sorte.echelle, true, sorte == Sorte.RUINES || sorte == Sorte.ESCALES);
        map.setHoverName(Component.translatable("item.behemothmoon." + sorte.id()).withStyle(st -> st.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)));
        MapItemSavedData d = MapItem.getSavedData(map, level);
        if (d == null) {
            return;
        }
        level.playSound(null, p.blockPosition(), Escales.son("carte"), SoundSource.PLAYERS, 0.8F, 1);
        if (ruin != null) {
            // (the cross on the stair, and the arrow to it: v2.36.1)
            BlockPos way = Sanctuaires.entree(ruin);
            MapItemSavedData.addTargetDecoration(map, way, "+", MapDecoration.Type.RED_X);
            dev.behemothmoon.val.Causerie.faits(p).putBoolean("ruines", true);
            dev.behemothmoon.val.Eclaireuse.route(p, 7, way);
        }
        if (sorte == Sorte.ESCALES) {
            marques(level, map, p.blockPosition());
        }
        PontDuVal.Ground relief = PontDuVal.curve(level);
        int n = 1 << sorte.echelle, x0 = d.centerX - 64 * n, z0 = d.centerZ - 64 * n;
        var biomes = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        CompletableFuture.supplyAsync(() -> {
            int[][] h = new int[129][129];
            byte[] land = new byte[128 * 128];
            for (int i = 0; i <= 128; i++) {
                for (int k = 0; k <= 128; k++) {
                    h[i][k] = relief.at(x0 + i * n + n / 2, z0 + (k - 1) * n + n / 2);
                }
            }
            for (int i = 0; i < 128; i += 2) {
                for (int k = 0; k < 128; k += 2) {
                    var b = biomes.getNoiseBiome(x0 + i * n >> 2, 16, z0 + k * n >> 2, sampler);
                    byte t = (byte) (b.is(BehemothMoon.id("selenian_vale")) ? 1 : b.is(BehemothMoon.id("regolith_seas")) ? 0 : 2);
                    land[i + k * 128] = land[i + 1 + k * 128] = land[i + (k + 1) * 128] = land[i + 1 + (k + 1) * 128] = t;
                }
            }
            byte[] out = new byte[128 * 128];
            for (int i = 0; i < 128; i++) {
                for (int k = 0; k < 128; k++) {
                    out[i + k * 128] = couleur(sorte, h[i][k + 1], h[i][k], land[i + k * 128], i, k, n);
                }
            }
            return out;
        }, Util.backgroundExecutor()).whenCompleteAsync((out, err) -> {
            if (out == null) {
                BehemothMoon.LOGGER.warn("[Behemoon] a chart could not be drawn", err);
                return;
            }
            for (int i = 0; i < 128; i++) {
                for (int k = 0; k < 128; k++) {
                    d.setColor(i, k, out[i + k * 128]);
                }
            }
        }, level.getServer());
        if (!p.getInventory().add(map)) {
            p.drop(map, false);
        }
    }

    /** The stopover itself, the known bridges of the Vale, the sanctuary if there is one near. */
    private static void marques(ServerLevel level, ItemStack map, BlockPos here) {
        MapItemSavedData.addTargetDecoration(map, here, "escale", MapDecoration.Type.BANNER_PURPLE);
        int i = 0;
        for (PontDuVal.Site s : PontDuVal.Ponts.of(level).all) {
            if (s.middle().distSqr(here) < 1400 * 1400 && i++ < 12) {
                MapItemSavedData.addTargetDecoration(map, s.middle(), "pont" + i, MapDecoration.Type.BANNER_GREEN);
            }
        }
        BlockPos r = Sanctuaires.pres(level, here, 1400);
        if (r != null) {
            MapItemSavedData.addTargetDecoration(map, r, "+", MapDecoration.Type.RED_X);
        }
    }

    /** h: the ground here, north: just north of it (the shade); land: 0 the Crescent's seas, 1 the Vale, 2 the Scarlet lands. */
    private static byte couleur(Sorte sorte, int h, int north, int land, int i, int k, int n) {
        int slope = h - north;
        MapColor.Brightness lit = slope > n / 2 ? MapColor.Brightness.HIGH : slope < -n / 2 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
        int deep = PontDuVal.WATER + 1 - h;
        if (deep > 0) {
            if (sorte == Sorte.FONDS) {
                // the shallows first: a boat's worry
                return deep <= 1 ? MapColor.COLOR_ORANGE.getPackedId(MapColor.Brightness.HIGH) : deep <= 3 ? MapColor.COLOR_LIGHT_BLUE.getPackedId(MapColor.Brightness.HIGH)
                        : deep <= 7 ? MapColor.COLOR_LIGHT_BLUE.getPackedId(MapColor.Brightness.LOW) : deep <= 12 ? MapColor.COLOR_BLUE.getPackedId(MapColor.Brightness.HIGH) : MapColor.COLOR_BLUE.getPackedId(MapColor.Brightness.LOW);
            }
            if (sorte == Sorte.COURANTS && deep >= 7) {
                // the channels: deep water, combed by the current
                return (i + k * 2) % 6 < 2 ? MapColor.COLOR_CYAN.getPackedId(MapColor.Brightness.HIGH) : MapColor.COLOR_LIGHT_BLUE.getPackedId(MapColor.Brightness.NORMAL);
            }
            MapColor sea = land == 2 ? MapColor.COLOR_RED : MapColor.COLOR_PURPLE;
            return deep <= 2 ? sea.getPackedId(MapColor.Brightness.HIGH) : (k + (i / 4 % 2)) % 4 == 0 ? sea.getPackedId(MapColor.Brightness.NORMAL) : sea.getPackedId(MapColor.Brightness.LOW);
        }
        boolean shore = north <= PontDuVal.WATER;
        MapColor ground = shore ? MapColor.SAND : land == 1 ? MapColor.EMERALD : land == 2 ? MapColor.TERRACOTTA_RED : MapColor.METAL;
        return ground.getPackedId(lit);
    }

    /** The Crescent's needle: an ordinary compass that points to the cartographer's own table. */
    static ItemStack aiguille(Level level, BlockPos to) {
        ItemStack s = new ItemStack(net.minecraft.world.item.Items.COMPASS);
        var t = s.getOrCreateTag();
        t.put("LodestonePos", net.minecraft.nbt.NbtUtils.writeBlockPos(to));
        Level.RESOURCE_KEY_CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, level.dimension()).result().ifPresent(k -> t.put("LodestoneDimension", k));
        t.putBoolean("LodestoneTracked", false);
        s.setHoverName(Component.translatable("behemothmoon.croissant.aiguille").withStyle(st -> st.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)));
        return s;
    }
}
