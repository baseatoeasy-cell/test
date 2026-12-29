package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.AnvilWork;
import dev.behemothmoon.camp.AtelierMenu;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.fusion.Blason;
import dev.behemothmoon.fusion.Failles;
import dev.behemothmoon.fusion.Fusions;
import dev.behemothmoon.fusion.Greffes;
import dev.behemothmoon.fusion.Prisme;
import dev.behemothmoon.fusion.Transcendance;
import dev.behemothmoon.heritage.Heritages.Tenue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** v2.46.0 - test code only: the creative tab, the Heliorite anvil's prices, the hearts, the prism in the bag, the crest, the bosses' spells, whose creatures the rifts call. */
final class Essais250 {

    static ServerLevel w;
    static ServerPlayer p;
    static BlockPos o;
    private static final EquipmentSlot[] ARMURE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

    private Essais250() {
    }

    static void log(String s) {
        SkyShots.log("q250 " + s);
    }

    static void ok(boolean b, String s) {
        log((b ? "PASS " : "FAIL ") + s);
    }

    static void hud(boolean montre) {
        SkyShots.STEPS.add(mc -> {
            mc.options.hideGui = !montre;
            mc.gui.getChat().clearMessages(true);
            mc.getToasts().clear();
            return 3;
        });
    }

    static void photo(String n) {
        SkyShots.STEPS.add(mc -> {
            mc.getToasts().clear();
            return SkyShots.shot(mc, "scarlet_q250_" + n);
        });
    }

    static void ferme() {
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = false;
            mc.setScreen(null);
            return 4;
        });
    }

    static void sol(int r) {
        for (BlockPos b : BlockPos.betweenClosed(o.offset(-r, -3, -r), o.offset(r, 14, r + 10))) {
            w.setBlock(b, b.getY() < o.getY() ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(120)).forEach(Entity::discard);
        w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(120)).forEach(Entity::discard);
    }

    static LivingEntity cible(double dx, double dz, double vie) {
        return SkyShots.foe(w, EntityType.HUSK, o.getX() + 0.5 + dx, o.getY(), o.getZ() + 0.5 + dz, vie, false);
    }

    static void nu() {
        p.getInventory().clearContent();
        for (EquipmentSlot s : ARMURE) {
            p.setItemSlot(s, ItemStack.EMPTY);
        }
    }

    static void habiller(Tenue t, boolean haut) {
        for (int i = 0; i < 4; i++) {
            ItemStack s = Essais.it(t.id + "_" + PIECES[i]);
            p.setItemSlot(ARMURE[i], haut ? Transcendance.avec(s) : s);
        }
    }

    static List<String> bulle(ItemStack s) {
        return s.getTooltipLines(p, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
    }

    static boolean fait(String id) {
        var a = p.server.getAdvancements().getAdvancement(BehemothMoon.id(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        o = new BlockPos(x, y, z);
        hud(true);
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
            o = new BlockPos(x, y, z);
            SkyShots.survive239(p);
            nu();
            p.setExperienceLevels(300);
            w.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
            sol(26);
            SkyShots.look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1, z + 6));
        }, 40);
        boolean tout = part.equals("q250a");
        if (tout || part.contains("vitrine")) {
            vitrine(server);
        }
        if (tout || part.contains("enclume")) {
            enclume(server);
        }
        if (tout || part.contains("coeurs")) {
            coeurs(server);
        }
        if (tout || part.contains("prisme")) {
            prisme(server);
        }
        if (tout || part.contains("blason")) {
            blason(server);
        }
        if ((tout || part.contains("sorts")) && ModList.get().isLoaded("irons_spellbooks")) {
            Essais250Sorts.sorts(server);
        }
        if (part.contains("effets")) { // (the spells' looks, from a little further)
            for (Tenue t : Tenue.values()) {
                for (int d : new int[]{3, 6, 9, 13, 17, 21}) {
                    SkyShots.say239(server, q -> {
                        if (d == 3) {
                            sol(24);
                            for (int j = -1; j <= 1; j++) {
                                cible(j * 2.4, 13 + Math.abs(j), 4000);
                            }
                            SkyShots.look(server, Vec3.atBottomCenterOf(o), Vec3.atBottomCenterOf(o).add(0, 2.6, 13));
                        }
                    }, d == 3 ? 20 : 4);
                    hud(false);
                    SkyShots.say239(server, q -> dev.behemothmoon.heritage.Pouvoirs.sort(p, t, t == Tenue.KHAR_ZUUL ? 7 : t == Tenue.KORVATH ? 6 : t == Tenue.THALVEN ? 5 : 0, (e, k) -> true), d);
                    photo("effet_" + t.id + "_" + d);
                    SkyShots.STEPS.add(mc -> 40);
                }
            }
            hud(true);
        }
        if (tout || part.contains("mondes")) {
            mondes(server);
        }
    }

    // ------------------------------------------------------------------ the creative tab

    private static void vitrine(MinecraftServer server) {
        SkyShots.say239(server, q -> p.setGameMode(GameType.CREATIVE), 10);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            SkyShots.STEPS.add(mc -> {
                try {
                    if (k == 0) {
                        var s = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true);
                        SkyShots.keepScreen = true;
                        mc.setScreen(s);
                        var t = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.get(BehemothMoon.id("autres_mods"));
                        ok(t != null, "the tab is there: " + (t == null ? "" : t.getDisplayName().getString() + ", " + t.getDisplayItems().size() + " things"));
                        log("in it: " + t.getDisplayItems().stream().map(x -> x.getHoverName().getString()).toList());
                        var tabs = net.minecraftforge.common.CreativeModeTabRegistry.getSortedCreativeModeTabs();
                        log("tabs of ours: " + tabs.stream().filter(x -> x.getDisplayName().getString().matches(".*(Behem|Boss|Khar|Vale).*")).map(x -> x.getDisplayName().getString()).toList());
                        var pages = (List<?>) ObfuscationReflectionHelper.getPrivateValue(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class, s, "pages");
                        for (var g : pages) {
                            if (((net.minecraftforge.client.gui.CreativeTabsScreenPage) g).getVisibleTabs().contains(t)) {
                                s.setCurrentPage((net.minecraftforge.client.gui.CreativeTabsScreenPage) g);
                            }
                        }
                        ObfuscationReflectionHelper.findMethod(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class, "m_98560_", net.minecraft.world.item.CreativeModeTab.class).invoke(s, t);
                    } else {
                        mc.screen.mouseScrolled(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0, -5);
                        if (k == 2) {
                            for (int n = 0; n < 3; n++) {
                                mc.screen.mouseScrolled(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0, -5);
                            }
                        }
                    }
                } catch (ReflectiveOperationException | RuntimeException e) {
                    log("FAIL vitrine " + e);
                }
                return 8;
            });
            photo("onglet_" + i);
        }
        ferme();
        SkyShots.say239(server, q -> {
            p.setGameMode(GameType.SURVIVAL);
            SkyShots.survive239(p);
            nu();
        }, 6);
    }

    // ------------------------------------------------------------------ the anvils

    private static ItemStack vanille(ItemStack a, ItemStack b) {
        AnvilMenu m = new AnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(w, p.blockPosition()));
        m.getSlot(0).set(a);
        m.getSlot(1).set(b);
        ItemStack r = m.getSlot(2).getItem().copy();
        m.getSlot(0).set(ItemStack.EMPTY);
        m.getSlot(1).set(ItemStack.EMPTY);
        return r;
    }

    private static void enclume(MinecraftServer server) {
        BlockPos at = o.offset(0, 0, 3);
        SkyShots.say239(server, q -> {
            ItemStack piece = Essais.it("khar_zuul_chestplate"), alliage = Essais.it("alliage_des_arts"), greffon = Essais.it("greffon_korvath"), epee = Essais.it("minecraft:diamond_sword");
            ok(vanille(piece.copy(), alliage.copy()).isEmpty() && vanille(epee.copy(), greffon.copy()).isEmpty(), "Minecraft's anvil takes neither the alloy nor a graft");
            for (var k : RegionAnvil.Kind.values()) {
                var m = Arrays.asList(AnvilWork.modes(k)).contains(AnvilWork.Mode.FORGE) ? AnvilWork.Mode.FORGE : AnvilWork.Mode.FUSION;
                var r1 = AnvilWork.compute(p, k, m, piece, alliage, null);
                var r2 = AnvilWork.compute(p, k, m, epee, greffon, null);
                boolean h = k == RegionAnvil.Kind.HELIORITE;
                ok(r1.ok() == h && r2.ok() == h && (!h || r1.cost() == 150 && r2.cost() == 60), k + " " + m + ": alloy " + (r1.ok() ? r1.cost() + " levels" : r1.error().getString()) + ", graft " + (r2.ok() ? r2.cost() + " levels" : r2.error().getString()));
            }
            var t = AnvilWork.compute(p, RegionAnvil.Kind.HELIORITE, AnvilWork.Mode.TEMPER, piece, alliage, null);
            log("alloy in the Temper tab: " + (t.error() == null ? "no word" : t.error().getString()));
            w.setBlock(at, Essais.bloc("enclume_heliorite"), 3);
        }, 6);
        int[] niveaux = {149, 150, 300};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            SkyShots.say239(server, q -> {
                nu();
                p.setExperienceLevels(niveaux[k]);
                SkyShots.keepScreen = true;
                SkyShots.useOn(p, at, ItemStack.EMPTY);
                if (!(p.containerMenu instanceof AtelierMenu m)) {
                    ok(false, "no menu");
                    return;
                }
                m.getSlot(0).set(k == 2 ? Essais.it("minecraft:diamond_sword") : Essais.it("khar_zuul_chestplate"));
                m.getSlot(1).set(k == 2 ? Essais.it("greffon_korvath") : Essais.it("alliage_des_arts"));
                m.broadcastChanges();
            }, 16);
            if (k > 0) {
                photo("enclume_" + k);
            }
            SkyShots.say239(server, q -> {
                if (!(p.containerMenu instanceof AtelierMenu m)) {
                    return;
                }
                int tab = Arrays.asList(AnvilWork.modes(m.kind)).indexOf(AnvilWork.Mode.FORGE), avant = p.experienceLevel;
                ok(m.mode() == AnvilWork.Mode.FORGE, "the Forge tab opened by itself: " + m.mode());
                AnvilWork.act(p, m.containerId, m.getStateId(), tab, "", true);
                ItemStack r = m.getSlot(0).getItem();
                boolean la = k == 2 ? Greffes.de(r) == Tenue.KORVATH : Transcendance.est(r);
                ok(la == k > 0 && avant - p.experienceLevel == (k == 0 ? 0 : k == 1 ? 150 : 60), "with " + avant + " levels: " + r + (la ? " done" : " not done") + ", levels left " + p.experienceLevel + ", second place " + m.getSlot(1).getItem() + " " + m.getSlot(1).getItem().getTag());
                if (k == 2) { // four more swords with the same graft
                    int n = 1;
                    for (int j = 0; j < 5 && !m.getSlot(1).getItem().isEmpty(); j++) {
                        m.getSlot(0).set(Essais.it("minecraft:netherite_axe"));
                        AnvilWork.act(p, m.containerId, m.getStateId(), tab, "", true);
                        n += Greffes.de(m.getSlot(0).getItem()) == Tenue.KORVATH ? 1 : 0;
                        if (p.experienceLevel < 60) {
                            p.setExperienceLevels(300);
                        }
                    }
                    ok(n == 5, "one graft served " + n + " weapons");
                }
                m.getSlot(0).set(ItemStack.EMPTY);
                m.getSlot(1).set(ItemStack.EMPTY);
                p.closeContainer();
            }, 6);
        }
        ferme();
        SkyShots.say239(server, q -> {
            ok(fait("transcendance") && fait("greffe"), "advancements of the alloy and the graft: " + fait("transcendance") + " " + fait("greffe"));
            w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            nu();
        }, 4);
    }

    // ------------------------------------------------------------------ the hearts

    private static void coeurs(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
            p.setHealth(20);
            log("nothing worn: " + p.getHealth() + "/" + p.getMaxHealth());
        }, 10);
        photo("coeurs_0");
        for (int i = 1; i <= 3; i++) {
            final int k = i;
            SkyShots.say239(server, q -> {
                if (k == 3) {
                    p.setHealth(p.getMaxHealth() / 2);
                    nu();
                } else {
                    habiller(Tenue.KHAR_ZUUL, k == 2);
                }
            }, 30);
            photo("coeurs_" + k);
            SkyShots.say239(server, q -> {
                float m = k == 1 ? 40 : k == 2 ? 45 : 20;
                ok(Math.abs(p.getMaxHealth() - m) < 0.1 && Math.abs(p.getHealth() - (k == 3 ? m / 2 : m)) < (k == 3 ? 3 : 1.1), (k == 1 ? "suit" : k == 2 ? "transcended" : "half its life, then taken off") + ": " + p.getHealth() + "/" + p.getMaxHealth());
                if (k < 3) {
                    log(bulle(p.getItemBySlot(EquipmentSlot.CHEST)).toString());
                }
            }, 2);
        }
    }

    // ------------------------------------------------------------------ the prism

    static boolean accessoire(String slot, ItemStack s) {
        try {
            Object l = Essais.faire(Essais.classe("top.theillusivec4.curios.api.CuriosApi"), "getCuriosInventory", p);
            Object h = ((Optional<?>) Essais.faire(l, "resolve")).orElseThrow();
            Essais.faire(h, "setEquippedCurio", slot, 0, s);
            return true;
        } catch (RuntimeException e) {
            log("curios " + slot + ": " + e);
            return false;
        }
    }

    private static ItemStack un(String... ids) {
        for (String i : ids) {
            var x = ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(i));
            if (x != null && x != net.minecraft.world.item.Items.AIR) {
                return new ItemStack(x);
            }
        }
        return ItemStack.EMPTY;
    }

    private static void prisme(MinecraftServer server) {
        LivingEntity[] c = new LivingEntity[2];
        float[] sans = {0};
        SkyShots.say239(server, q -> {
            nu();
            sol(12);
            c[0] = cible(0, 5, 4000);
            c[1] = cible(1.5, 6, 4000);
            for (var e : c) {
                for (EquipmentSlot s : EquipmentSlot.values()) {
                    e.setItemSlot(s, ItemStack.EMPTY);
                }
                e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
            }
            log("the prism, nothing worn: " + bulle(Essais.it("prisme_des_mondes")));
        }, 10);
        String[][] tenues = {
                {},
                {"HEAD create:goggles", "CHEST behemothmoon:sanguinite_chestplate", "LEGS mekanism:hazmat_pants"},
                {"HEAD create:goggles", "CHEST behemothmoon:sanguinite_chestplate", "LEGS mekanism:hazmat_pants", "FEET ars_nouveau:arcanist_boots ars_nouveau:battlemage_boots", "MAINHAND mysticalagriculture:supremium_sword", "OFFHAND minecraft:shield"},
                {"HEAD create:goggles", "CHEST behemothmoon:sanguinite_chestplate", "LEGS mekanism:hazmat_pants", "FEET ars_nouveau:arcanist_boots ars_nouveau:battlemage_boots", "MAINHAND mysticalagriculture:supremium_sword", "OFFHAND ae2:wireless_terminal",
                        "ring irons_spellbooks:silver_ring irons_spellbooks:mana_ring", "necklace draconicevolution:wyvern_capacitor draconicevolution:dislocator"}};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            SkyShots.say239(server, q -> {
                for (String s : tenues[k]) {
                    String[] t = s.split(" ");
                    ItemStack v = un(Arrays.copyOfRange(t, 1, t.length));
                    if (Character.isLowerCase(t[0].charAt(0))) {
                        accessoire(t[0], v);
                    } else {
                        p.setItemSlot(EquipmentSlot.valueOf(t[0]), v);
                    }
                }
                p.getInventory().setItem(20, k == 0 ? ItemStack.EMPTY : Essais.it("prisme_des_mondes"));
                dev.behemothmoon.heritage.Pouvoirs.repos(p, "prisme", 0);
                dev.behemothmoon.heritage.Pouvoirs.repos(p, "prisme_vie", 0);
            }, 45);
            SkyShots.say239(server, q -> {
                int n = Prisme.lue(p);
                float[] v = {c[0].getHealth(), c[1].getHealth()};
                c[0].invulnerableTime = 0;
                c[0].hurt(p.damageSources().playerAttack(p), 100);
                float d = v[0] - c[0].getHealth(), a = v[1] - c[1].getHealth();
                if (k == 0) {
                    sans[0] = d;
                }
                ok(Math.abs(d / sans[0] - (1 + 0.05 * n)) < 0.02 && a > 0 == n >= Prisme.SPECTRE, "mods " + Prisme.mods(p) + " = " + n + ": a blow of 100 does " + d + ", beside " + a);
                p.setInvulnerable(false);
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
                List<String> coups = new ArrayList<>();
                for (int j = 0; j < 2; j++) {
                    p.setHealth(400);
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(c[0]), 60);
                    coups.add(String.format("%.1f", 400 - p.getHealth()));
                }
                ok(coups.get(0).startsWith("0") == n >= Prisme.GARDE && !coups.get(1).startsWith("0"), "blows of 60 taken: " + coups);
                p.invulnerableTime = 0;
                if (n >= Prisme.VIE) {
                    p.hurt(p.damageSources().indirectMagic(c[0], c[0]), 90000);
                    ok(p.isAlive(), "a deadly blow: " + (dev.behemothmoon.heritage.Pouvoirs.attente(p, "prisme_vie") > 0 ? "saved, " : "not by the prism, ") + p.getHealth() + "/" + p.getMaxHealth() + " alive " + p.isAlive());
                }
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
                p.setHealth(p.getMaxHealth());
                p.setInvulnerable(true);
                log(bulle(Essais.it("prisme_des_mondes")).toString());
            }, 10);
        }
        SkyShots.STEPS.add(mc -> {
            var s = new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player);
            mc.setScreen(s);
            SkyShots.keepScreen = true;
            Essais249.souris(mc, s.getGuiLeft() + 16 + 18 * 2, s.getGuiTop() + 92 + 18);
            return 6;
        });
        SkyShots.STEPS.add(mc -> {
            var s = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.screen;
            Essais249.souris(mc, s.getGuiLeft() + 16 + 18 * 2, s.getGuiTop() + 92 + 18);
            return 3;
        });
        photo("prisme_bulle");
        ferme();
        SkyShots.say239(server, q -> { // one that was worn as a charm
            nu();
            accessoire("ring", Essais.it("prisme_des_mondes"));
        }, 30);
        SkyShots.say239(server, q -> {
            if (ModList.get().isLoaded("curios")) {
                ok(p.getInventory().contains(Essais.it("prisme_des_mondes")) && !dev.behemothmoon.heritage.Poignet.tous(p).stream().anyMatch(s -> s.is(Fusions.objet("prisme_des_mondes"))), "a prism left in a trinket's place came back to the bag");
            }
            for (var e : c) {
                e.discard();
            }
            accessoire("ring", ItemStack.EMPTY);
            accessoire("necklace", ItemStack.EMPTY);
            nu();
        }, 4);
    }

    // ------------------------------------------------------------------ the crest

    private static void blason(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            sol(12);
            nu();
            ItemStack h = Essais.it("heliorite_block"), m = Essais.it("khar_zuul_meteor");
            java.util.function.Function<String, ItemStack> t = i -> Transcendance.avec(Essais.it(i));
            ItemStack r = Essais.craft(t.apply("thalven_boots"), t.apply("khar_zuul_helmet"), t.apply("korvath_chestplate"), h, m, h, t.apply("ysmera_leggings"), h, t.apply("legion_boots"));
            ok(r.is(Fusions.objet("blason_des_cinq")), "five transcended pieces make " + r);
            r = Essais.craft(t.apply("thalven_boots"), Essais.it("khar_zuul_helmet"), t.apply("korvath_chestplate"), h, m, h, t.apply("ysmera_leggings"), h, t.apply("legion_boots"));
            ok(r.isEmpty(), "with one that is not transcended: " + r);
            log("the crest: " + bulle(Essais.it("blason_des_cinq")));
            p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("blason_des_cinq"));
            habiller(Tenue.KHAR_ZUUL, false);
            ok(Blason.refus(p) != null && !Blason.changer(p, Tenue.YSMERA), "not transcended: " + Blason.refus(p));
            habiller(Tenue.KHAR_ZUUL, true);
            for (EquipmentSlot s : ARMURE) {
                p.getItemBySlot(s).enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
                p.getItemBySlot(s).setDamageValue(p.getItemBySlot(s).getMaxDamage() / 4);
            }
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1, o.getZ() + 6));
        }, 30);
        for (int i = 0; i < 5; i++) {
            final int k = i == 4 ? 4 : i; // (Thalven, Korvath, Ysmera, the Lord, then the king again)
            SkyShots.STEPS.add(mc -> {
                SkyShots.keepScreen = true;
                var r = mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                if (k == 0) {
                    log("right click: " + r + ", screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
                }
                return 14;
            });
            if (k == 0 || k == 2) {
                SkyShots.STEPS.add(mc -> {
                    int a = k == 0 ? 2 : 3;
                    double z = -Math.PI / 2 + a * Math.PI * 2 / 5;
                    Essais249.souris(mc, mc.getWindow().getGuiScaledWidth() / 2.0 + Math.cos(z) * 80, mc.getWindow().getGuiScaledHeight() / 2.0 + Math.sin(z) * 80);
                    BlasonEcran.viser(a);
                    return 4;
                });
                photo("blason_roue_" + k);
            }
            SkyShots.STEPS.add(mc -> {
                if (mc.screen != null) {
                    mc.screen.keyPressed(49 + k, 0, 0);
                }
                SkyShots.keepScreen = false;
                return 6;
            });
            SkyShots.say239(server, q -> {
                Tenue t = Tenue.values()[k];
                boolean tout = true;
                List<String> l = new ArrayList<>();
                for (EquipmentSlot s : ARMURE) {
                    ItemStack v = p.getItemBySlot(s);
                    double u = (double) v.getDamageValue() / v.getMaxDamage();
                    tout &= EnchantmentHelper.getTagEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, v) == 4 && Transcendance.est(v) && Math.abs(u - 0.25) < 0.02;
                    l.add(v.getHoverName().getString() + " " + v.getDamageValue() + "/" + v.getMaxDamage());
                }
                ok(tout && Blason.tenue(p) == t, "turned into " + t + ": " + l);
                ok(!Blason.changer(p, Tenue.values()[(k + 1) % 5]), "again at once: refused");
            }, 12);
            hud(false);
            SkyShots.STEPS.add(mc -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                return 6;
            });
            photo("blason_" + k);
            SkyShots.STEPS.add(mc -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                return 100;
            });
            hud(true);
        }
        SkyShots.say239(server, q -> {
            ok(fait("blason_des_cinq") && fait("blason_change") && fait("cinq_tenues"), "advancements " + fait("blason_des_cinq") + " " + fait("blason_change") + " " + fait("cinq_tenues"));
            nu();
        }, 6);
    }

    // ------------------------------------------------------------------ whose creatures

    private static void mondes(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            for (var m : Failles.mondes(server)) {
                List<String> l = m.monstres().keySet().stream().map(t -> ForgeRegistries.ENTITY_TYPES.getKey(t).toString()).toList();
                String ns = m.id().getNamespace();
                boolean bon = l.stream().allMatch(s -> ns.equals("minecraft") ? s.startsWith("minecraft:") : s.startsWith(ns + ":") || !s.startsWith("minecraft:"));
                ok(bon && !l.isEmpty() && l.stream().noneMatch(s -> s.startsWith("born_in_chaos") || ns.equals("minecraft") && !s.startsWith("minecraft:")), "world " + m.id() + " \"" + Failles.nom(m.id()).getString() + "\": " + l + " ; chests " + m.coffres().size());
            }
        }, 4);
    }
}
