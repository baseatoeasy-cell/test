package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.behemothmoon.client.Essais253.V;
import static dev.behemothmoon.client.Essais253.clic;
import static dev.behemothmoon.client.Essais253.dis;
import static dev.behemothmoon.client.Essais253.i;
import static dev.behemothmoon.client.Essais253.ici;
import static dev.behemothmoon.client.Essais253.log;
import static dev.behemothmoon.client.Essais253.main;
import static dev.behemothmoon.client.Essais253.ok;
import static dev.behemothmoon.client.Essais253.photo;
import static dev.behemothmoon.client.Essais253.regarde;
import static dev.behemothmoon.client.Essais253.sur;

/** v2.50.0 - test code only: Behemoon Ironworks (furnaces and chests), in the real game with Iron Furnaces, Iron Chests and Enderite. */
final class Essais254 {

    static final String IW = "behemoon_ironworks:";
    static final String[] T = {"enderite", "lunar_silver", "sanguinite", "selenite", "heliorite"};

    private Essais254() {
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        Essais253.o = new BlockPos(x, y, z);
        Essais250.lancer(server, x, y, z, "q250rien");
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true; // (the screens that the tests open stay open)
            return 1;
        });
        if (part.contains("fours")) {
            recettes(server);
            vitrine(server);
            fours(server);
            aLaMain(server);
        }
        if (part.contains("coffres")) {
            Essais256.coffres(server);
        }
        if (part.contains("mek")) {
            Essais254Voisins.Meka.lancer(server);
        }
        if (part.contains("ae2")) {
            Essais254Voisins.Ae.lancer(server);
        }
        if (part.contains("refined")) {
            Essais254Voisins.Rs.lancer(server);
        }
        if (part.contains("autel")) {
            Essais254Voisins.Autel.lancer(server);
        }
        if (part.contains("robot")) {
            Essais254Robot.lancer(server, part);
        }
        if (part.contains("jeipas")) {
            Essais249.jei(server);
        } else if (part.contains("jei")) {
            List<String> l = new ArrayList<>();
            for (String t : T) {
                l.add(IW + t + "_furnace");
                l.add(IW + t + "_chest");
            }
            l.addAll(List.of(IW + "ender_link", IW + "enderite_furnace_upgrade", IW + "enderite_chest_upgrade", "ironfurnaces:netherite_furnace"));
            Essais249.pages("q253", l.toArray(new String[0]));
        }
    }

    /** A picture with the screen that is open. */
    static void ecran(String n) {
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true;
            return 6;
        });
        photo(n);
    }

    static BlockState b(String id, String... p) {
        return Essais.bloc(id, p);
    }

    static Object lien(Level w, BlockPos at, String nom) {
        return Essais.faire(Essais.classe("dev.behemoon.ironworks.Link"), "of", w, at, Component.literal(nom));
    }

    static void travaille(ServerLevel w, BlockPos at, int n, Runnable avant) {
        for (int k = 0; k < n; k++) {
            avant.run();
            Essais.faire(w.getBlockEntity(at), "work", w, at, w.getBlockState(at));
        }
    }

    /** What a chest holds: any block that stores items. */
    static Container coffre(Level w, BlockPos at) {
        return new net.minecraftforge.items.wrapper.RecipeWrapper((net.minecraftforge.items.IItemHandlerModifiable) w.getBlockEntity(at).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElseThrow(() -> new IllegalStateException("no items in " + w.getBlockState(at))));
    }

    static int compte(Container c, net.minecraft.world.item.Item x) {
        int n = 0;
        for (int k = 0; k < c.getContainerSize(); k++) {
            n += c.getItem(k).is(x) ? c.getItem(k).getCount() : 0;
        }
        return n;
    }

    static boolean succes(String id) {
        var a = Essais253.p.server.getAdvancements().getAdvancement(new ResourceLocation("behemoon_ironworks", id));
        return a != null && Essais253.p.getAdvancements().getOrStartProgress(a).isDone();
    }

    // ------------------------------------------------------------------ recipes, advancements

    private static void recettes(MinecraftServer server) {
        dis(server, q -> {
            Map<String, String> m = new java.util.TreeMap<>();
            for (var r : server.getRecipeManager().getRecipes()) {
                if (r.getId().getNamespace().equals("behemoon_ironworks")) {
                    boolean vide = r.getIngredients().stream().anyMatch(x -> !x.isEmpty() && x.getItems().length == 0);
                    m.put(r.getId().getPath(), vide ? "AN INGREDIENT IS UNKNOWN" : r.getResultItem(server.registryAccess()).toString());
                }
            }
            log("recipes: " + m);
            ok(m.size() == 25 && !m.containsValue("AN INGREDIENT IS UNKNOWN"), m.size() + " recipes read, every ingredient known: " + !m.containsValue("AN INGREDIENT IS UNKNOWN"));
            List<String> manque = new ArrayList<>(), pas = new ArrayList<>();
            for (var e : ForgeRegistries.ITEMS.getEntries()) {
                if (e.getKey().location().getNamespace().equals("behemoon_ironworks")) {
                    ItemStack s = new ItemStack(e.getValue());
                    if (server.getRecipeManager().getRecipes().stream().noneMatch(r -> r.getResultItem(server.registryAccess()).is(e.getValue()))) {
                        manque.add(s.toString());
                    }
                    if (s.getHoverName().getString().contains(".") || Essais250.bulle(s).stream().anyMatch(x -> x.contains("behemoon_ironworks."))) {
                        pas.add(s + " " + Essais250.bulle(s));
                    }
                    log(Essais250.bulle(s).toString());
                    q.getInventory().add(s.copy());
                }
            }
            ok(manque.isEmpty() && pas.isEmpty(), "every item can be made " + manque + ", every text is there " + pas);
        }, 20);
        dis(server, q -> {
            List<String> faits = new ArrayList<>(), non = new ArrayList<>();
            for (var a : server.getAdvancements().getAllAdvancements()) {
                if (a.getId().getNamespace().equals("behemoon_ironworks") && a.getDisplay() != null) {
                    (succes(a.getId().getPath()) ? faits : non).add(a.getId().getPath());
                }
            }
            ok(faits.size() == 14 && non.size() == 2, "advancements done by having the items: " + faits.size() + ", not done " + non);
            Essais250.nu();
        }, 4);
    }

    // ------------------------------------------------------------------ pictures

    private static void vitrine(MinecraftServer server) {
        dis(server, q -> {
            Essais250.sol(16);
            var w = Essais253.w;
            for (int k = 0; k < 5; k++) {
                for (int h = 0; h < 3; h++) {
                    w.setBlock(Essais253.o.offset(2 - k, h, 5), b(IW + T[k] + "_furnace", "facing", "north", "lit", h == 1 ? "true" : "false", "type", h == 2 ? "2" : "0"), 2);
                }
                w.setBlock(Essais253.o.offset(4 - 2 * k, 0, 9), b(IW + T[k] + "_chest", "facing", "north"), 2);
            }
            regarde(server, ici(0, 0.1, 0.9), ici(0, 1.4, 5));
        }, 40);
        Essais250.hud(false);
        photo("fours");
        dis(server, q -> {
            for (BlockPos x : BlockPos.betweenClosed(Essais253.o.offset(-3, 0, 5), Essais253.o.offset(3, 3, 5))) {
                Essais253.w.setBlock(x, Blocks.AIR.defaultBlockState(), 2);
            }
            regarde(server, ici(0, 1.2, 3.2), ici(0, 0.6, 9));
        }, 30);
        photo("coffres");
        dis(server, q -> regarde(server, ici(2.6, 1.4, 6.3), ici(3.4, 0.4, 9)), 20);
        photo("coffres_pres");
        Essais250.hud(true);
    }

    // ------------------------------------------------------------------ the furnaces

    private static void fours(MinecraftServer server) {
        dis(server, q -> {
            Essais250.sol(16);
            Essais250.nu();
            var w = Essais253.w;
            BlockPos puits = Essais253.o.offset(7, 0, 2), at = Essais253.o.offset(0, 0, 4);
            w.setBlock(puits, b(IW + "heliorite_chest"), 3);
            Container c = coffre(w, puits);
            StringBuilder s = new StringBuilder();
            boolean bon = true;
            int avant = 0;
            int[] attendu = {20, 40, 80, 160, 320};
            for (int k = 0; k < 5; k++) {
                w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                w.setBlock(at, b(IW + T[k] + "_furnace"), 3);
                Container f = (Container) w.getBlockEntity(at);
                Essais.faire(f, "setLink", lien(w, puits, "sink"));
                c.clearContent();
                travaille(w, at, 20, () -> {
                    f.setItem(0, new ItemStack(Items.SAND, 64));
                    f.setItem(1, new ItemStack(Items.COAL, 64));
                });
                c.clearContent();
                travaille(w, at, 120, () -> {
                    f.setItem(0, new ItemStack(Items.SAND, 64));
                    f.setItem(1, new ItemStack(Items.COAL, 64));
                });
                double v = compte(c, Items.GLASS) / 6.0;
                s.append(T[k]).append(' ').append(String.format("%.1f", v)).append("/s; ");
                bon &= Math.abs(v - attendu[k]) <= attendu[k] * 0.11 && v > avant;
                avant = (int) v;
            }
            // the best of the other mod, in the same conditions
            w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            ok(bon, "speed: " + s);
            s.setLength(0);
            bon = true;
            int[] lingots = {32, 32, 48, 48, 64};
            for (int k = 0; k < 5; k++) {
                w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                w.setBlock(at, b(IW + T[k] + "_furnace"), 3);
                Container f = (Container) w.getBlockEntity(at);
                Essais.faire(f, "setLink", lien(w, puits, "sink"));
                c.clearContent();
                f.setItem(0, new ItemStack(Items.RAW_IRON, 32));
                f.setItem(1, new ItemStack(Items.COAL, 64));
                travaille(w, at, 80, () -> {
                });
                int n = compte(c, Items.IRON_INGOT);
                s.append(T[k]).append(' ').append(n).append("; ");
                bon &= n == lingots[k];
                var r = (it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<?>) Essais.champ(f, "recipes");
                int xp = r.values().intStream().sum();
                s.append("(xp of ").append(xp).append(") ");
                bon &= xp == (k >= 3 ? 96 : 32);
            }
            ok(bon, "32 raw iron give: " + s);
            w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        }, 4);
        // fuel: in the Overworld, by day, at night, under a roof (the light needs some time to change)
        BlockPos dehors = new BlockPos(8, 250, 8), dessous = new BlockPos(8, 250, 40);
        long[] heure = {0};
        dis(server, q -> {
            ServerLevel v = server.overworld();
            heure[0] = v.getDayTime();
            for (int cx = -1; cx < 2; cx++) {
                for (int cz = -1; cz < 4; cz++) {
                    v.setChunkForced(cx, cz, true);
                }
            }
            for (BlockPos x : BlockPos.betweenClosed(dessous.offset(-4, 3, -4), dessous.offset(4, 3, 4))) {
                v.setBlock(x, Blocks.STONE.defaultBlockState(), 3);
            }
        }, 60);
        dis(server, q -> {
            ServerLevel v = server.overworld();
            Map<String, String> m = new LinkedHashMap<>();
            boolean bon = true;
            for (int k = 0; k < 5; k++) {
                int[] n = new int[3];
                for (int cas = 0; cas < 3; cas++) {
                    BlockPos at = cas == 2 ? dessous : dehors;
                    v.setDayTime(cas == 0 ? 6000 : 18000);
                    v.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    v.setBlock(at, b(IW + T[k] + "_furnace"), 3);
                    Container f = (Container) v.getBlockEntity(at);
                    f.setItem(0, new ItemStack(Items.SAND, 64));
                    travaille(v, at, 41, () -> {
                    });
                    n[cas] = 64 - f.getItem(0).getCount();
                    f.clearContent();
                }
                m.put(T[k], "day " + n[0] + ", night " + n[1] + ", night under a roof " + n[2]);
                bon &= k == 4 ? n[0] > 0 && n[1] > 0 && n[2] > 0 : k == 0 ? n[0] + n[1] + n[2] == 0 : n[0] == 0 && n[1] > 0 && n[2] == 0;
            }
            v.setBlock(dehors, Blocks.AIR.defaultBlockState(), 3);
            v.setBlock(dessous, Blocks.AIR.defaultBlockState(), 3);
            v.setDayTime(heure[0]);
            ok(bon, "without fuel, in the Overworld: " + m);
        }, 4);
        // the augments
        dis(server, q -> {
            var w = Essais253.w;
            BlockPos puits = Essais253.o.offset(7, 0, 2), at = Essais253.o.offset(0, 0, 4);
            Container c = coffre(w, puits);
            StringBuilder s = new StringBuilder();
            boolean bon = true;
            for (int k : new int[]{0, 4}) {
                w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                w.setBlock(at, b(IW + T[k] + "_furnace"), 3);
                BlockEntity f = w.getBlockEntity(at);
                Container fc = (Container) f;
                Essais.faire(f, "setLink", lien(w, puits, "sink"));
                fc.setItem(5, i("ironfurnaces:augment_factory"));
                c.clearContent();
                Runnable remplit = () -> {
                    for (int x = 7; x <= 12; x++) {
                        fc.setItem(x, new ItemStack(Items.RAW_IRON, 64));
                    }
                };
                travaille(w, at, 40, remplit);
                int rien = compte(c, Items.IRON_INGOT);
                c.clearContent();
                Essais.faire(f, "setEnergy", 1_000_000);
                travaille(w, at, 40, remplit);
                int n = compte(c, Items.IRON_INGOT);
                var e = f.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
                s.append(T[k]).append(" factory: without energy ").append(rien).append(", with ").append(n).append(" in 2 s, energy it lets go of ").append(e == null ? "none" : e.extractEnergy(1_000_000, true)).append("; ");
                bon &= k == 0 ? rien == 0 && n > 0 : rien > 0;
                w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                w.setBlock(at, b(IW + T[k] + "_furnace"), 3);
                BlockEntity g = w.getBlockEntity(at);
                ((Container) g).setItem(5, i("ironfurnaces:augment_generator"));
                travaille(w, at, 1, () -> { // (putting an augment in empties the furnace)
                });
                ((Container) g).setItem(6, new ItemStack(Items.COAL, 8));
                travaille(w, at, 20, () -> {
                });
                int rf = (int) Essais.faire(g, "getEnergy");
                s.append("generator: ").append(rf).append(" RF in 1 s; ");
                bon &= rf >= (k == 0 ? 20_000 : 100_000);
            }
            for (ItemStack x : new ItemStack[]{i("ironfurnaces:augment_speed"), i("ironfurnaces:augment_blasting"), i("ironfurnaces:augment_smoking")}) {
                w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                w.setBlock(at, b(IW + "heliorite_furnace"), 3);
                Container f = (Container) w.getBlockEntity(at);
                Essais.faire(f, "setLink", lien(w, puits, "sink"));
                boolean vite = x.toString().contains("speed"), feu = x.toString().contains("blasting");
                f.setItem(vite ? 4 : 3, x);
                c.clearContent();
                var entre = vite ? Items.SAND : feu ? Items.RAW_GOLD : Items.BEEF;
                var sort = vite ? Items.GLASS : feu ? Items.GOLD_INGOT : Items.COOKED_BEEF;
                travaille(w, at, 20, () -> f.setItem(0, new ItemStack(entre, 64)));
                c.clearContent();
                travaille(w, at, 20, () -> f.setItem(0, new ItemStack(entre, 64)));
                s.append(x).append(": ").append(compte(c, sort)).append("/s; ");
                bon &= compte(c, sort) >= 600;
            }
            ok(bon, "augments: " + s);
            w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        }, 4);
        // the furnaces around a Selenite one
        int[][] v = {{2, 0, 6}, {-14, 0, 6}, {3, 0, 6}, {-15, 0, 6}};
        dis(server, q -> {
            var w = Essais253.w;
            Essais250.sol(20);
            w.setBlock(Essais253.o.offset(1, 0, 4), b(IW + "selenite_furnace"), 3);
            w.setBlock(Essais253.o.offset(0, 0, 4), b(IW + "heliorite_furnace"), 3);
            for (int k = 0; k < 4; k++) {
                BlockPos at = Essais253.o.offset(v[k][0], v[k][1], v[k][2]);
                w.setBlock(at, k < 2 ? Blocks.FURNACE.defaultBlockState() : b("ironfurnaces:iron_furnace"), 3);
                Container f = (Container) w.getBlockEntity(at);
                f.setItem(0, new ItemStack(Items.SAND, 64));
                f.setItem(1, new ItemStack(Items.COAL, 64));
            }
            V[5] = w.getGameTime();
        }, 420);
        dis(server, q -> {
            int[] n = new int[4];
            for (int k = 0; k < 4; k++) {
                n[k] = ((Container) Essais253.w.getBlockEntity(Essais253.o.offset(v[k][0], v[k][1], v[k][2]))).getItem(2).getCount();
            }
            ok(n[0] == 4 && n[1] == 2 && n[2] >= 5 && Math.abs(n[2] - 2 * n[3]) <= 1, "in " + (Essais253.w.getGameTime() - V[5]) + " ticks: a furnace beside the Selenite and the Heliorite ones " + n[0] + ", far away " + n[1]
                    + "; an Iron Furnace beside them " + n[2] + ", far away " + n[3]);
        }, 4);
    }

    // ------------------------------------------------------------------ by hand: the link, the upgrades, the screens

    private static void aLaMain(MinecraftServer server) {
        BlockPos at = Essais253.o.offset(0, 0, 3), coffre = Essais253.o.offset(2, 0, 4), loin = new BlockPos(40, 250, 40);
        dis(server, q -> {
            Essais250.sol(16);
            Essais250.nu();
            var w = Essais253.w;
            w.setBlock(at, b("ironfurnaces:netherite_furnace"), 3);
            Container f = (Container) w.getBlockEntity(at);
            f.setItem(0, new ItemStack(Items.SAND, 13));
            f.setItem(4, i("ironfurnaces:augment_speed"));
            w.setBlock(coffre, Blocks.CHEST.defaultBlockState(), 3);
            main(i(IW + "ender_link"));
            log("empty, on a furnace too low: " + sur(at, Direction.NORTH));
            main(new ItemStack(i(IW + "enderite_furnace_upgrade").getItem(), 2));
            sur(at, Direction.NORTH);
            ok(w.getBlockState(at).is(b(IW + "enderite_furnace").getBlock()) && ((Container) w.getBlockEntity(at)).getItem(0).getCount() == 13 && ((Container) w.getBlockEntity(at)).getItem(4).getCount() == 1
                    && q.getMainHandItem().getCount() == 1, "the upgrade, in place: " + w.getBlockState(at) + ", inside " + ((Container) w.getBlockEntity(at)).getItem(0) + " and " + ((Container) w.getBlockEntity(at)).getItem(4) + ", left " + q.getMainHandItem());
            ItemStack l = i(IW + "ender_link");
            main(l);
            sur(coffre, Direction.NORTH);
            ok(l.hasTag() && q.containerMenu == q.inventoryMenu, "the link remembers the chest, and the chest does not open: " + l.getTag());
            sur(at, Direction.NORTH);
            Object k = Essais.faire(w.getBlockEntity(at), "getLink");
            ok(k != null, "the furnace is linked: " + k);
            regarde(server, ici(0.3, 0, 0), ici(0.6, 0.7, 3.5));
        }, 10);
        photo("lien_message");
        dis(server, q -> {
            var w = Essais253.w;
            for (int k = 1; k < 5; k++) {
                main(i(IW + T[k] + "_furnace_upgrade"));
                sur(at, Direction.NORTH);
                ok(w.getBlockState(at).is(b(IW + T[k] + "_furnace").getBlock()) && Essais.faire(w.getBlockEntity(at), "getLink") != null && ((Container) w.getBlockEntity(at)).getItem(4).getCount() == 1,
                        "up to " + T[k] + ": the link and the augment are kept, in the input " + ((Container) w.getBlockEntity(at)).getItem(0));
            }
            ((Container) w.getBlockEntity(at)).setItem(0, new ItemStack(Items.RAW_GOLD, 64));
        }, 10);
        dis(server, q -> {
            ok(compte(coffre(Essais253.w, coffre), Items.GOLD_INGOT) == 128, "64 raw gold, no fuel: in the linked chest " + compte(coffre(Essais253.w, coffre), Items.GOLD_INGOT));
            main(ItemStack.EMPTY);
            q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            ((Container) Essais253.w.getBlockEntity(at)).setItem(0, new ItemStack(Items.SAND, 64));
            sur(at, Direction.NORTH);
        }, 12);
        ecran("four_ecran");
        dis(server, q -> {
            log("the furnace's screen: " + q.containerMenu.getClass().getName());
            ok(q.containerMenu.getClass().getSimpleName().equals("FurnaceMenu"), "it opens");
            q.closeContainer();
            // broken and put back: its link and its augments
            q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            main(i("minecraft:netherite_pickaxe"));
            q.gameMode.destroyBlock(at);
            var l = Essais253.w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3));
            log("broken, it drops " + l.stream().map(e -> e.getItem() + " " + e.getItem().getTag()).toList());
            ok(l.stream().anyMatch(e -> e.getItem().is(i(IW + "heliorite_furnace").getItem()) && String.valueOf(e.getItem().getTag()).contains("EnderLink")), "its item keeps the link");
            // from another world
            ServerLevel v = server.overworld();
            v.getChunk(loin);
            v.setBlock(loin, b(IW + "heliorite_chest"), 3);
            v.getBlockState(loin).getBlock().setPlacedBy(v, loin, v.getBlockState(loin), q, i(IW + "heliorite_chest"));
            coffre(v, loin).setItem(300, new ItemStack(Items.DIAMOND, 7));
            coffre(v, loin).setItem(0, new ItemStack(Items.EMERALD, 64));
        }, 160);
        dis(server, q -> {
            ServerLevel v = server.overworld();
            ok(v.isLoaded(loin), "eight seconds later its chunk, in the Overworld where nobody is, is loaded: " + v.isLoaded(loin));
            ItemStack l = i(IW + "ender_link");
            l.getOrCreateTag().put("EnderLink", (CompoundTag) Essais.faire(lien(v, loin, "Heliorite Chest"), "write"));
            main(l);
            clic(false);
            ok(q.containerMenu.getClass().getSimpleName().equals("RemoteChestMenu"), "opened from Behemoon: " + q.containerMenu.getClass().getSimpleName());
            q.containerMenu.quickMoveStack(q, 300);
            ok(q.getInventory().countItem(Items.DIAMOND) == 7 && coffre(v, loin).getItem(300).isEmpty(), "seven diamonds come out of slot 300: " + q.getInventory().countItem(Items.DIAMOND));
        }, 30);
        ecran("coffre_de_loin");
        dis(server, q -> {
            ok(q.containerMenu.getClass().getSimpleName().equals("RemoteChestMenu"), "a second and a half later it is still open");
            q.closeContainer();
            server.overworld().setBlock(loin, Blocks.AIR.defaultBlockState(), 3);
            clic(false);
            ok(q.containerMenu == q.inventoryMenu, "once the chest is gone, nothing opens");
        }, 4);
    }

}
