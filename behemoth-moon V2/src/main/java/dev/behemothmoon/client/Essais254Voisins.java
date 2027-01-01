package dev.behemothmoon.client;

import dev.behemothmoon.alliances.mekanism.ModuleLunaire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import static dev.behemothmoon.client.Essais253.dis;
import static dev.behemothmoon.client.Essais253.i;
import static dev.behemothmoon.client.Essais253.ici;
import static dev.behemothmoon.client.Essais253.log;
import static dev.behemothmoon.client.Essais253.main;
import static dev.behemothmoon.client.Essais253.ok;
import static dev.behemothmoon.client.Essais253.photo;
import static dev.behemothmoon.client.Essais253.regarde;
import static dev.behemothmoon.client.Essais253.sur;

/**
 * v2.50.0 - test code only. Alexandre (01/01): "I don't know how to use the Lunar Module, can't you check it yourself? The same for the
 * Heliorite Item Cell and Item Disk, the same for all that is Goety." So: everything as a player does it, from the machine to the use.
 */
final class Essais254Voisins {

    private Essais254Voisins() {
    }

    // ------------------------------------------------------------------ Mekanism: the Modification Station

    static final class Meka {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 0, 3);
            dis(server, q -> {
                Essais250.sol(16);
                Essais250.nu();
                main(i("mekanism:modification_station"));
                sur(at.below(), Direction.UP);
                BlockEntity s = Essais253.w.getBlockEntity(at);
                ok(s != null, "the Modification Station is set down: " + Essais253.w.getBlockState(at));
                Object e = Essais.champ(s, "energyContainer");
                Essais.faire(e, "setEnergy", Essais.faire(e, "getMaxEnergy"));
                main(ItemStack.EMPTY);
                sur(at, Direction.NORTH);
                log("its screen: " + q.containerMenu.getClass().getName());
                // by shift click, from the player's bag, as a player does
                q.getInventory().setItem(9, i("mekanism:mekasuit_bodyarmor"));
                q.getInventory().setItem(10, i("module_lunaire"));
                regarde(server, ici(-1.2, 0, 0.6), ici(0, 0.8, 3));
            }, 10);
            dis(server, q -> {
                for (var t : q.containerMenu.slots) {
                    if (t.container == q.getInventory() && (t.getContainerSlot() == 9 || t.getContainerSlot() == 10)) {
                        q.containerMenu.quickMoveStack(q, t.index);
                    }
                }
                BlockEntity s = Essais253.w.getBlockEntity(at);
                log("in the station: module " + Essais.faire(Essais.champ(s, "moduleSlot"), "getStack") + ", suit " + Essais.faire(Essais.champ(s, "containerSlot"), "getStack"));
            }, 6);
            Essais254.ecran("station");
            dis(server, q -> {
            }, 60);
            Essais254.ecran("station_faite");
            dis(server, q -> {
                BlockEntity s = Essais253.w.getBlockEntity(at);
                ItemStack a = (ItemStack) Essais.faire(Essais.champ(s, "containerSlot"), "getStack"), m = (ItemStack) Essais.faire(Essais.champ(s, "moduleSlot"), "getStack");
                ok(m.isEmpty() && a.toString().contains("mekasuit") && String.valueOf(a.getTag()).contains("module_lunaire"), "the station put the module in the suit: " + a + " " + a.getTag() + ", left " + m);
                q.closeContainer();
                q.setItemSlot(EquipmentSlot.CHEST, a.copy());
                ok(ModuleLunaire.porte(q), "worn, it works");
                log("the suit says " + Essais250.bulle(a));
                q.setInvulnerable(false);
                q.setHealth(20);
                q.invulnerableTime = 0;
                q.hurt(q.damageSources().lava(), 12);
                ok(q.getHealth() == 20, "twelve points of lava: " + q.getHealth() + " of 20 left");
                q.setInvulnerable(true);
                // standing in lava, for real
                for (BlockPos x : BlockPos.betweenClosed(Essais253.o.offset(-1, 0, 5), Essais253.o.offset(1, 0, 7))) {
                    Essais253.w.setBlock(x, Blocks.LAVA.defaultBlockState(), 3);
                }
                q.teleportTo(Essais253.o.getX() + 0.5, Essais253.o.getY(), Essais253.o.getZ() + 6.5);
                q.setInvulnerable(false);
            }, 60);
            dis(server, q -> {
                ok(q.getHealth() == 20 && !q.isOnFire(), "three seconds in lava: " + q.getHealth() + " of 20 left, on fire " + q.isOnFire());
                q.setInvulnerable(true);
            }, 4);
        }
    }

    // ------------------------------------------------------------------ Applied Energistics 2: a small network, with its terminal

    static final class Ae {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 0, 3), cable = at.above(), bout = cable.above();
            dis(server, q -> {
                Essais250.sol(16);
                Essais250.nu();
                var w = Essais253.w;
                w.setBlock(at, Essais.bloc("ae2:drive", "facing", "north"), 3);
                w.setBlock(at.east(), Essais.bloc("ae2:creative_energy_cell"), 3);
                w.setBlock(at.east().above(), Essais.bloc("ae2:controller"), 3);
                // the cell goes in by a click, as a player does
                main(i("cellule_heliorite"));
                sur(at, Direction.NORTH);
                log("the drive's screen: " + q.containerMenu.getClass().getSimpleName());
                for (var t : q.containerMenu.slots) {
                    if (t.container == q.getInventory() && t.getItem().is(i("cellule_heliorite").getItem())) {
                        q.containerMenu.quickMoveStack(q, t.index);
                        break;
                    }
                }
                ok(q.getMainHandItem().isEmpty(), "a shift click puts the Heliorite Item Cell in the drive: " + q.getMainHandItem());
                q.closeContainer();
                q.setShiftKeyDown(true); // (otherwise the click opens the drive)
                main(i("ae2:fluix_glass_cable"));
                sur(at, Direction.UP);
                q.setShiftKeyDown(false);
                main(i("ae2:terminal"));
                sur(cable, Direction.NORTH);
                log("above the drive: " + w.getBlockState(cable) + " " + w.getBlockState(bout));
            }, 60);
            dis(server, q -> {
                var n = ((appeng.api.networking.IInWorldGridNodeHost) Essais253.w.getBlockEntity(at)).getGridNode(Direction.UP);
                ok(n != null && n.isActive(), "the network is on: " + (n == null ? "no node" : n.isPowered() + " " + n.isActive()));
                var st = n.getGrid().getStorageService().getInventory();
                var k = appeng.api.stacks.AEItemKey.of(Items.COBBLESTONE);
                long mis = st.insert(k, 300_000_000L, appeng.api.config.Actionable.MODULATE, appeng.api.networking.security.IActionSource.ofPlayer(q));
                long la = st.getAvailableStacks().get(k);
                long pris = st.extract(k, 1_234_567L, appeng.api.config.Actionable.MODULATE, appeng.api.networking.security.IActionSource.ofPlayer(q));
                ok(mis == 300_000_000L && la == mis && pris == 1_234_567L, "through the network: put in " + mis + ", seen " + la + ", taken out " + pris);
                q.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 64));
                q.getInventory().setItem(10, new ItemStack(Items.EMERALD, 64));
                regarde(server, ici(0, 0, 1.2), ici(0, 1.5, 3));
            }, 10);
            dis(server, q -> {
                main(ItemStack.EMPTY);
                sur(cable, Direction.NORTH);
                log("the terminal's screen: " + q.containerMenu.getClass().getSimpleName());
            }, 10); // (it has to see the network first)
            dis(server, q -> {
                log("ten ticks later: " + q.containerMenu.getClass().getSimpleName() + ", slots of the bag " + q.containerMenu.slots.stream().filter(t -> t.container == q.getInventory() && !t.getItem().isEmpty()).map(t -> t.index + " " + t.getItem()).toList());
                var n = ((appeng.api.networking.IInWorldGridNodeHost) Essais253.w.getBlockEntity(at)).getGridNode(Direction.UP);
                long plus = n.getGrid().getStorageService().getInventory().insert(appeng.api.stacks.AEItemKey.of(Items.GOLD_INGOT), 1000, appeng.api.config.Actionable.MODULATE, appeng.api.networking.security.IActionSource.ofPlayer(q));
                ok(plus == 1000, "a second kind of thing in the same cell: " + plus);
                var hote = (appeng.api.parts.IPartHost) Essais253.w.getBlockEntity(cable);
                for (Direction d : new Direction[]{null, Direction.NORTH}) {
                    var part = hote.getPart(d);
                    var g = part == null ? null : part.getGridNode();
                    log((d == null ? "cable " : "terminal ") + part + ", node " + (g == null ? "none" : "powered " + g.isPowered() + ", active " + g.isActive() + ", links " + g.getConnections().size()));
                }
                log("with the network: " + Essais.faire(q.containerMenu, "canInteractWithGrid") + ", power " + Essais.faire(q.containerMenu, "isPowered"));
            }, 4);
            SkyShots.STEPS.add(mc -> { // by real shift clicks
                for (var t : mc.player.containerMenu.slots) {
                    if (t.container == mc.player.getInventory() && (t.getContainerSlot() == 9 || t.getContainerSlot() == 10)) {
                        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, t.index, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player);
                    }
                }
                return 20;
            });
            Essais254.ecran("ae2_terminal");
            dis(server, q -> {
                var n = ((appeng.api.networking.IInWorldGridNodeHost) Essais253.w.getBlockEntity(at)).getGridNode(Direction.UP);
                var l = n.getGrid().getStorageService().getInventory().getAvailableStacks();
                ok(l.get(appeng.api.stacks.AEItemKey.of(Items.DIAMOND)) == 64 && q.getInventory().countItem(Items.DIAMOND) == 0, "from the bag, through the terminal: " + l.get(appeng.api.stacks.AEItemKey.of(Items.DIAMOND)) + " diamonds, "
                        + l.get(appeng.api.stacks.AEItemKey.of(Items.EMERALD)) + " emeralds in the cell");
                q.closeContainer();
            }, 4);
        }
    }

    // ------------------------------------------------------------------ Refined Storage: a small network, with its grid

    static final class Rs {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 0, 3);
            dis(server, q -> {
                Essais250.sol(16);
                Essais250.nu();
                var w = Essais253.w;
                main(i("refinedstorage:creative_controller"));
                sur(at.below(), Direction.UP);
                q.setShiftKeyDown(true); // (a player sneaks to set a block against a machine)
                main(i("refinedstorage:disk_drive"));
                sur(at, Direction.EAST);
                main(i("refinedstorage:grid"));
                sur(at, Direction.UP);
                q.setShiftKeyDown(false);
                log("set down: " + w.getBlockState(at) + " " + w.getBlockState(at.east()) + " " + w.getBlockState(at.above()));
                q.getInventory().setItem(9, i("disque_heliorite"));
                q.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 64));
                main(ItemStack.EMPTY);
            }, 20); // (the disk gets its number)
            dis(server, q -> {
                sur(at.east(), Direction.NORTH);
                log("the drive's screen: " + q.containerMenu.getClass().getSimpleName());
                for (var t : q.containerMenu.slots) {
                    if (t.container == q.getInventory() && t.getContainerSlot() == 9) {
                        q.containerMenu.quickMoveStack(q, t.index);
                    }
                }
                ok(q.getInventory().getItem(9).isEmpty(), "a shift click puts the Heliorite Item Disk in the drive");
                q.closeContainer();
            }, 40);
            dis(server, q -> {
                var n = com.refinedmods.refinedstorage.apiimpl.API.instance().getNetworkManager(Essais253.w).getNetwork(at);
                ok(n != null && n.canRun(), "the network is on: " + (n != null && n.canRun()));
                ItemStack reste = n.insertItem(new ItemStack(Items.COBBLESTONE), 50_000_000, com.refinedmods.refinedstorage.api.util.Action.PERFORM);
                ItemStack pris = n.extractItem(new ItemStack(Items.COBBLESTONE), 64, com.refinedmods.refinedstorage.api.util.Action.PERFORM);
                int la = n.getItemStorageCache().getList().getCount(new ItemStack(Items.COBBLESTONE));
                ok(reste.isEmpty() && pris.getCount() == 64 && la == 50_000_000 - 64, "through the network: left over " + reste + ", taken out " + pris + ", seen " + la);
                sur(at.above(), Direction.NORTH);
                log("the grid's screen: " + q.containerMenu.getClass().getSimpleName());
            }, 10);
            dis(server, q -> {
                for (var t : q.containerMenu.slots) {
                    if (t.container == q.getInventory() && t.getContainerSlot() == 10) {
                        q.containerMenu.quickMoveStack(q, t.index);
                    }
                }
            }, 20);
            Essais254.ecran("rs_grille");
            dis(server, q -> {
                var n = com.refinedmods.refinedstorage.apiimpl.API.instance().getNetworkManager(Essais253.w).getNetwork(at);
                int d = n.getItemStorageCache().getList().getCount(new ItemStack(Items.DIAMOND));
                ok(d == 64 && q.getInventory().countItem(Items.DIAMOND) == 0, "from the bag, through the grid: " + d + " diamonds on the disk");
                q.closeContainer();
            }, 4);
        }
    }

    // ------------------------------------------------------------------ Goety: the focus made at the Dark Altar, then cast

    static final class Autel {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 1, 4);
            long[] heure = {0};
            dis(server, q -> {
                Essais250.sol(16);
                Essais250.nu();
                q.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                var w = Essais253.w;
                heure[0] = server.overworld().getDayTime();
                server.overworld().setDayTime(18000); // (a necroturgy ritual is for the night)
                w.setBlock(at.below(), Essais.bloc("goety:cursed_cage"), 3);
                w.setBlock(at, Essais.bloc("goety:dark_altar"), 3);
                ItemStack t = i("goety:totem_of_souls");
                t.getOrCreateTag().putInt("Souls", 10_000);
                Essais.faire(w.getBlockEntity(at.below()), "setItem", t);
                // what a necroturgy altar wants around it: sculk, slabs, flower pots
                for (int k = 0; k < 20; k++) {
                    w.setBlock(at.offset(-5 + k % 10, -2, -3 + (k / 10) * 6), Blocks.SCULK.defaultBlockState(), 3);
                    w.setBlock(at.offset(-5 + k % 10, -1, -4 + (k / 10) * 8), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState(), 3);
                }
                for (int k = 0; k < 10; k++) {
                    w.setBlock(at.offset(-5 + k, -1, 5), Blocks.POTTED_WITHER_ROSE.defaultBlockState(), 3);
                }
                String[] l = {"sanguinite_block", "sanguinite_block", "verre_d_etoile", "black_nickel_ingot", "fragment_de_basalte", "legion_scale", "goety:ectoplasm", "goety:ectoplasm"};
                int[][] ou = {{-3, 0}, {3, 0}, {-2, 2}, {2, 2}, {-2, -2}, {2, -2}, {0, 3}, {-4, 2}};
                int mis = 0;
                for (int k = 0; k < 8; k++) {
                    BlockPos p = at.offset(ou[k][0], -1, ou[k][1]);
                    w.setBlock(p, Essais.bloc("goety:pedestal"), 3);
                    q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    main(i(l[k]));
                    sur(p, Direction.UP);
                    mis += q.getMainHandItem().isEmpty() ? 1 : 0;
                }
                ok(mis == 8, "on the pedestals: " + mis + " of 8");
                regarde(server, ici(0, 1.2, -1.6), ici(0, 0.8, 4));
            }, 40);
            dis(server, q -> {
                log("how dark the sky is: " + Essais253.w.getSkyDarken());
                main(i("goety:empty_focus"));
                sur(at, Direction.UP);
                Object r = Essais.faire(Essais253.w.getBlockEntity(at), "getCurrentRitualRecipe");
                ok(r != null, "the ritual starts: " + r + ", in hand " + q.getMainHandItem() + ", souls " + Essais.faire(Essais253.w.getBlockEntity(at.below()), "getSouls"));
            }, 60);
            photo("autel");
            dis(server, q -> {
            }, 720);
            dis(server, q -> {
                var l = Essais253.w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(8)).stream().map(ItemEntity::getItem).toList();
                boolean au_sol = l.stream().anyMatch(x -> x.is(i("focus_ecarlate").getItem())), sac = q.getInventory().contains(i("focus_ecarlate"));
                ok(au_sol || sac || contient(at), "thirty seconds later the Scarlet Focus is made: on the ground " + l + ", in the bag " + sac + ", on the altar " + contient(at) + ", souls left "
                        + Essais.faire(Essais253.w.getBlockEntity(at.below()), "getSouls"));
                server.overworld().setDayTime(heure[0]);
            }, 10);
            photo("autel_fini");
            Essais253Voisins.goety(server);
        }

        private static boolean contient(BlockPos at) {
            var h = Essais253.w.getBlockEntity(at).getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
            for (int k = 0; h != null && k < h.getSlots(); k++) {
                if (h.getStackInSlot(k).is(i("focus_ecarlate").getItem())) {
                    return true;
                }
            }
            return false;
        }
    }
}
