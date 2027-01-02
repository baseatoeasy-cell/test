package dev.behemothmoon.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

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
import static dev.behemothmoon.client.Essais254.IW;
import static dev.behemothmoon.client.Essais254.T;
import static dev.behemothmoon.client.Essais254.b;
import static dev.behemothmoon.client.Essais254.coffre;
import static dev.behemothmoon.client.Essais254.compte;
import static dev.behemothmoon.client.Essais254.ecran;
import static dev.behemothmoon.client.Essais254.succes;

/** v2.52.0 - test code only: the chests of Ironworks 1.1.0 (double chests, upgrades of Sophisticated Storage), what reads them, the robot. */
final class Essais256 {

    private static final String SS = "sophisticatedstorage:";
    private static final int[] PLACES = {144, 180, 216, 264, 324};

    private Essais256() {
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        Essais253.o = new BlockPos(x, y, z);
        Essais250.lancer(server, x, y, z, "q250rien");
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true;
            return 1;
        });
        if (part.contains("vitrine")) {
            vitrine(server);
        }
        if (part.contains("coffres")) {
            coffres(server);
            ameliorations(server);
            pouvoirs(server);
            ecrans(server);
        }
        if (part.contains("table")) {
            table(server);
        }
        if (part.contains("robot")) {
            Essais256Robot.lancer(server, part);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static BlockPos la() {
        return Essais253.o.offset(0, 0, 4);
    }

    /** The other half, for a chest that looks north (the right half is the main one: its neighbour is to the west). */
    private static String type(BlockPos at) {
        String s = Essais253.w.getBlockState(at).toString();
        return s.contains("type=single") ? "single" : s.contains("type=left") ? "left" : s.contains("type=right") ? "right" : s;
    }

    private static List<ItemEntity> tombe(BlockPos at) {
        return Essais253.w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(4));
    }

    private static void propre() {
        Essais250.sol(16);
        tombe(la()).forEach(Entity::discard);
        Essais253.p.setDeltaMovement(Vec3.ZERO);
        Essais253.p.teleportTo(Essais253.w, Essais253.o.getX() + 0.5, Essais253.o.getY(), Essais253.o.getZ() + 0.5, 0, 0);
    }

    private static boolean estLa(BlockPos at, String id) {
        return Essais253.w.getBlockState(at).is(b(id).getBlock());
    }

    private static Object stock(BlockPos at) {
        return Essais.faire(Essais.faire(Essais253.w.getBlockEntity(at), "getMainChestBlockEntity"), "getStorageWrapper");
    }

    // ------------------------------------------------------------------ placed, side by side, broken, put back

    static void coffres(MinecraftServer server) {
        dis(server, q -> {
            BlockPos at = la(), cote = at.east();
            var w = Essais253.w;
            for (int k = 0; k < 5; k++) {
                propre();
                Essais250.nu();
                q.setGameMode(GameType.SURVIVAL);
                String id = IW + T[k] + "_chest";
                StringBuilder s = new StringBuilder(T[k]).append(": ");
                // one
                main(new ItemStack(i(id).getItem(), 2));
                sur(at.below(), Direction.UP);
                boolean bon = estLa(at, id) && type(at).equals("single") && coffre(w, at).getContainerSize() == PLACES[k];
                coffre(w, at).setItem(0, new ItemStack(Items.DIAMOND, 11));
                // two
                sur(cote.below(), Direction.UP);
                Container c = coffre(w, at);
                s.append(type(at)).append('+').append(type(cote)).append(' ').append(c.getContainerSize());
                bon &= !type(at).equals("single") && !type(cote).equals("single") && !type(at).equals(type(cote)) && c.getContainerSize() == 2 * PLACES[k] && compte(c, Items.DIAMOND) == 11
                        && compte(coffre(w, cote), Items.DIAMOND) == 11 && q.getMainHandItem().isEmpty();
                ItemStack epee = i("minecraft:diamond_sword");
                epee.setHoverName(Component.literal("mine"));
                c.setItem(2 * PLACES[k] - 1, epee);
                bon &= tombe(at).isEmpty();
                // written and read again
                for (BlockPos x : new BlockPos[]{at, cote}) {
                    CompoundTag t = w.getBlockEntity(x).saveWithFullMetadata();
                    BlockEntity lu = BlockEntity.loadStatic(x, w.getBlockState(x), t);
                    w.removeBlockEntity(x);
                    w.setBlockEntity(lu);
                }
                c = coffre(w, at);
                bon &= c.getContainerSize() == 2 * PLACES[k] && c.getItem(2 * PLACES[k] - 1).getHoverName().getString().equals("mine") && tombe(at).isEmpty();
                s.append(bon ? " saved" : " WRONG");
                // broken by each half in turn, in survival then in creative: one item, everything in it
                for (int n = 0; n < 4; n++) {
                    BlockPos x = n % 2 == 0 ? at : cote;
                    q.setGameMode(n < 2 ? GameType.SURVIVAL : GameType.CREATIVE);
                    main(ItemStack.EMPTY);
                    boolean fait = q.gameMode.destroyBlock(x);
                    var l = tombe(at);
                    boolean ici = fait && w.getBlockState(at).isAir() && w.getBlockState(cote).isAir() && l.size() == 1 && String.valueOf(l.get(0).getItem().getTag()).contains("doubleChest");
                    if (!ici) {
                        s.append(" broken ").append(n).append(" WRONG: ").append(fait).append(' ').append(w.getBlockState(at)).append(' ').append(w.getBlockState(cote)).append(' ').append(l.stream().map(e -> e.getItem() + " " + e.getItem().getTag()).toList());
                        bon = false;
                        break;
                    }
                    ItemStack y = l.get(0).getItem().copy();
                    bon &= !l.get(0).hurt(w.damageSources().lava(), 1000) && !l.get(0).hurt(w.damageSources().explosion(null, null), 1000) && l.get(0).isAlive() && y.getMaxStackSize() == 1;
                    if (n == 0) {
                        log(Essais250.bulle(y).toString());
                    }
                    l.forEach(Entity::discard);
                    q.setGameMode(GameType.SURVIVAL);
                    main(y);
                    sur(cote.below(), Direction.UP); // (the second half goes to the right of the player: to the west)
                    c = estLa(at, id) ? coffre(w, at) : null;
                    bon &= c != null && estLa(cote, id) && c.getContainerSize() == 2 * PLACES[k] && c.getItem(2 * PLACES[k] - 1).getHoverName().getString().equals("mine") && compte(c, Items.DIAMOND) == 11 && q.getMainHandItem().isEmpty();
                    if (!bon) {
                        s.append(" put back ").append(n).append(" WRONG ").append(w.getBlockState(at)).append(' ').append(w.getBlockState(cote)).append(" at the west of it ").append(w.getBlockState(at.west())).append(c == null ? "" : " " + c.getContainerSize() + " " + compte(c, Items.DIAMOND)
                                + " " + c.getItem(2 * PLACES[k] - 1));
                        break;
                    }
                }
                s.append(bon ? ", broken 4 times and put back" : "");
                // an explosion beside it
                w.explode(null, at.getX() + 1.0, at.getY() + 0.5, at.getZ() + 2.5, 8, Level.ExplosionInteraction.BLOCK);
                bon &= estLa(at, id) && estLa(cote, id);
                // removed by a command, full: one item
                if (bon) {
                    tombe(at).forEach(Entity::discard);
                    w.setBlock(cote, Blocks.AIR.defaultBlockState(), 3);
                    var l = tombe(at);
                    bon = l.size() == 1 && l.get(0).getItem().hasTag() && w.getBlockState(at).isAir();
                    s.append(bon ? ", removed" : ", removed WRONG " + l + w.getBlockState(at));
                    l.forEach(Entity::discard);
                }
                // empty, one half at a time
                propre();
                q.setGameMode(GameType.SURVIVAL);
                main(new ItemStack(i(id).getItem(), 2));
                sur(at.below(), Direction.UP);
                sur(cote.below(), Direction.UP);
                main(ItemStack.EMPTY);
                q.gameMode.destroyBlock(cote);
                var l = tombe(at);
                boolean moitie = type(at).equals("single") && coffre(w, at).getContainerSize() == PLACES[k] && l.size() == 1 && !l.get(0).getItem().hasTag();
                s.append(moitie ? ", halves ok" : ", halves WRONG " + w.getBlockState(at) + l.stream().map(e -> e.getItem() + " " + e.getItem().getTag()).toList());
                ok(bon && moitie, s.toString());
            }
            ok(succes("double_chest"), "advancement: a double chest");
            propre();
        }, 30);
        // light, and too many stacks to be broken by hand for the chests it comes from
        dis(server, q -> {
            var w = Essais253.w;
            BlockPos at = la();
            propre();
            q.setGameMode(GameType.SURVIVAL);
            main(i(IW + "heliorite_chest"));
            sur(at.below(), Direction.UP);
            Container c = coffre(w, at);
            for (int k = 0; k < c.getContainerSize(); k++) {
                c.setItem(k, new ItemStack(Items.ANDESITE, 64));
            }
        }, 20);
        dis(server, q -> {
            var w = Essais253.w;
            BlockPos at = la();
            ok(w.getBrightness(LightLayer.BLOCK, at) == 12, "the light of the Heliorite Chest: " + w.getBrightness(LightLayer.BLOCK, at));
            main(ItemStack.EMPTY);
            boolean b = q.gameMode.destroyBlock(at);
            ok(b && tombe(at).size() == 1, "324 stacks of 64, broken without sneaking: " + b + ", on the ground " + tombe(at).size());
        }, 10);
        // what the version 1.0.0 wrote
        dis(server, q -> {
            var w = Essais253.w;
            BlockPos at = la();
            propre();
            q.setGameMode(GameType.SURVIVAL);
            CompoundTag t = new CompoundTag();
            ListTag l = new ListTag();
            for (int k : new int[]{0, 7, 323}) {
                CompoundTag x = new ItemStack(Items.EMERALD, 10 + k % 50).save(new CompoundTag());
                x.putInt("IWSlot", k);
                l.add(x);
            }
            t.put("IWItems", l);
            t.putBoolean("Magnet", false);
            t.putBoolean("Refill", true);
            t.putUUID("Owner", q.getUUID());
            t.putString("CustomName", Component.Serializer.toJson(Component.literal("Old")));
            w.setBlock(at, b(IW + "heliorite_chest"), 3);
            CompoundTag monde = t.copy();
            monde.putString("id", IW + "chest");
            BlockEntity lu = BlockEntity.loadStatic(at, w.getBlockState(at), monde);
            w.removeBlockEntity(at);
            w.setBlockEntity(lu);
            Container c = coffre(w, at);
            CompoundTag apres = w.getBlockEntity(at).saveWithFullMetadata();
            ok(c.getItem(0).getCount() == 10 && c.getItem(7).getCount() == 17 && c.getItem(323).getCount() == 33 && apres.getString("id").equals(SS + "chest") && apres.toString().contains("MagnetOff:1b") && apres.toString().contains("Old"),
                    "a chest placed with 1.0.0: " + compte(c, Items.EMERALD) + " emeralds, now saved as " + apres.getString("id"));
            // and one picked up with it
            propre();
            ItemStack s = i(IW + "heliorite_chest");
            CompoundTag k = s.getOrCreateTagElement("IronworksChest");
            k.putUUID("Id", (java.util.UUID) Essais.faire(Essais.faire(Essais.classe("dev.behemoon.ironworks.chest.ChestStore"), "of", server), "put", t.copy()));
            k.putInt("Used", 3);
            q.getInventory().setItem(5, s);
        }, 6);
        dis(server, q -> {
            ItemStack s = q.getInventory().getItem(5).copy();
            log("in the bag: " + s + " " + s.getTag());
            q.getInventory().setItem(5, ItemStack.EMPTY);
            main(s);
            sur(la().below(), Direction.UP);
            ok(!String.valueOf(s.getTag()).contains("IronworksChest") && estLa(la(), IW + "heliorite_chest") && compte(coffre(Essais253.w, la()), Items.EMERALD) == 60, "a chest picked up with 1.0.0: " + compte(coffre(Essais253.w, la()), Items.EMERALD) + " emeralds");
        }, 6);
    }

    // ------------------------------------------------------------------ the upgrades: of the chest, in the chest, in the crafting grid

    private static void ameliorations(MinecraftServer server) {
        BlockPos[] places = {la(), la().east()};
        dis(server, q -> {
            var w = Essais253.w;
            BlockPos at = places[0], cote = places[1];
            propre();
            Essais250.nu();
            q.setGameMode(GameType.SURVIVAL);
            StringBuilder s = new StringBuilder();
            boolean bon = true;
            for (String de : new String[]{"diamond", "crystal", "obsidian"}) {
                w.setBlock(at, b("ironchest:" + de + "_chest", "facing", "north"), 3);
                ((Container) w.getBlockEntity(at)).setItem(107, new ItemStack(Items.GOLD_INGOT, 21));
                main(new ItemStack(i(IW + "enderite_chest_upgrade").getItem(), 2));
                sur(at, Direction.NORTH);
                bon &= estLa(at, IW + "enderite_chest") && coffre(w, at).getItem(107).getCount() == 21 && q.getMainHandItem().getCount() == 1 && tombe(at).isEmpty();
                s.append(de).append(' ').append(compte(coffre(w, at), Items.GOLD_INGOT)).append("; ");
                w.removeBlockEntity(at);
                w.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            }
            ok(bon, "from Iron Chests, in place: " + s);
            for (String de : new String[]{"diamond", "netherite"}) {
                for (boolean deux : new boolean[]{false, true}) {
                    propre();
                    q.closeContainer();
                    s.setLength(0);
                    main(new ItemStack(i(SS + de + "_chest").getItem(), deux ? 2 : 1));
                    sur(at.below(), Direction.UP);
                    if (deux) {
                        sur(cote.below(), Direction.UP);
                    }
                    int avant = coffre(w, at).getContainerSize();
                    main(i(SS + "stack_upgrade_tier_2"));
                    sur(at, Direction.NORTH);
                    main(i(SS + "void_upgrade"));
                    sur(at, Direction.NORTH);
                    boolean ok = q.getMainHandItem().isEmpty();
                    coffre(w, at).setItem(avant - 1, new ItemStack(Items.GOLD_INGOT, 200));
                    coffre(w, at).setItem(0, new ItemStack(Items.DIAMOND, 7));
                    for (int k = 0; k < 5; k++) {
                        if (deux) { // one is not enough
                            main(i(IW + T[k] + "_chest_upgrade"));
                            sur(at, Direction.NORTH);
                            ok &= k == 0 ? estLa(at, SS + de + "_chest") : estLa(at, IW + T[k - 1] + "_chest");
                            ok &= q.getMainHandItem().getCount() == 1;
                        }
                        main(new ItemStack(i(IW + T[k] + "_chest_upgrade").getItem(), 3));
                        sur(k % 2 == 1 && deux ? cote : at, Direction.NORTH);
                        Container c = coffre(w, at);
                        Object u = Essais.faire(stock(at), "getUpgradeHandler");
                        ok &= estLa(at, IW + T[k] + "_chest") && estLa(cote, IW + T[k] + "_chest") == deux && c.getContainerSize() == PLACES[k] * (deux ? 2 : 1) && c.getItem(avant - 1).getCount() == 200 && compte(c, Items.DIAMOND) == 7
                                && q.getMainHandItem().getCount() == (deux ? 1 : 2) && tombe(at).isEmpty() && (int) Essais.faire(u, "getSlots") == 6 + k && !((ItemStack) Essais.faire(u, "getStackInSlot", 0)).isEmpty() && !((ItemStack) Essais.faire(u, "getStackInSlot", 1)).isEmpty();
                        s.append(T[k]).append(' ').append(c.getContainerSize()).append(' ').append(c.getItem(avant - 1)).append(' ').append(Essais.faire(u, "getSlots")).append(ok ? "; " : " WRONG; ");
                    }
                    ok(ok, "from a " + (deux ? "double " : "") + de + " chest of Sophisticated Storage (" + avant + " slots, two upgrades in it), in place: " + s);
                }
            }
            // the last one: every kind of upgrade goes in, and does its work
            propre();
            main(new ItemStack(i(IW + "heliorite_chest").getItem(), 2));
            sur(at.below(), Direction.UP);
            sur(cote.below(), Direction.UP);
            Object u = Essais.faire(stock(at), "getUpgradeHandler");
            s.setLength(0);
            bon = true;
            int n = 0;
            for (String x : new String[]{"stack_upgrade_tier_5", "stack_upgrade_tier_4", "advanced_void_upgrade", "crafting_upgrade", "stonecutter_upgrade", "advanced_pickup_upgrade", "advanced_filter_upgrade", "auto_smelting_upgrade", "advanced_hopper_upgrade", "advanced_compacting_upgrade"}) {
                main(i(SS + x));
                sur(n % 2 == 0 ? at : cote, Direction.NORTH);
                boolean mis = q.getMainHandItem().isEmpty() && ((ItemStack) Essais.faire(u, "getStackInSlot", n)).is(i(SS + x).getItem());
                s.append(x).append(mis ? " " : " NO ");
                bon &= mis;
                n++;
            }
            ok(bon, "ten upgrades in a double Heliorite Chest, by hand: " + s);
            log("a slot of stone now holds " + Essais.faire(Essais.faire(stock(at), "getInventoryHandler"), "getStackLimit", 0, new ItemStack(Items.STONE)));
        }, 10);
        dis(server, q -> {
            var w = Essais253.w;
            BlockPos at = places[0];
            int limite = (int) Essais.faire(Essais.faire(stock(at), "getInventoryHandler"), "getStackLimit", 0, new ItemStack(Items.STONE));
            ok(limite > 64 * 100, "the two stack upgrades multiply: " + limite + " stone in one slot");
            // a stack downgrade
            propre();
            main(i(IW + "enderite_chest"));
            sur(at.below(), Direction.UP);
            main(i(SS + "stack_downgrade_tier_2"));
            sur(at, Direction.NORTH);
            int petit = (int) Essais.faire(Essais.faire(stock(at), "getInventoryHandler"), "getStackLimit", 0, new ItemStack(Items.STONE));
            ok(petit < 64, "a stack downgrade: " + petit + " stone in one slot");
            // the packing tape, and the dye, do nothing to them
            main(i(SS + "packing_tape"));
            sur(at, Direction.NORTH);
            ok(!Boolean.TRUE.equals(Essais.faire(w.getBlockEntity(at), "isPacked")), "packing tape leaves it as it is");
            // full, in the crafting grid
            coffre(w, at).setItem(9, new ItemStack(Items.STONE, 5));
            q.gameMode.destroyBlock(at);
            ItemStack plein = tombe(at).get(0).getItem().copy();
            tombe(at).forEach(Entity::discard);
            ItemStack a = i("behemothmoon:lunar_silver_ingot"), p = i("behemothmoon:lunar_silver_nugget"), l = i("minecraft:lodestone");
            ItemStack r = Essais.craft(a, p, a, p, plein, p, a, l, a);
            log("full, in the recipe of the next one: " + r + " " + r.getTag());
            main(r);
            sur(at.below(), Direction.UP);
            ok(estLa(at, IW + "lunar_silver_chest") && compte(coffre(w, at), Items.STONE) == 5 && coffre(w, at).getContainerSize() == 180 && (int) Essais.faire(Essais.faire(stock(at), "getUpgradeHandler"), "getSlots") == 7, "crafted full, placed: "
                    + compte(coffre(w, at), Items.STONE) + " stone, " + coffre(w, at).getContainerSize() + " slots");
            ItemStack e = i("enderite:enderite_ingot"), o = i("minecraft:ender_eye"), c = i("minecraft:ender_chest");
            ok(Essais.craft(e, o, e, o, i(SS + "netherite_chest"), o, e, c, e).is(i(IW + "enderite_chest").getItem()) && Essais.craft(e, o, e, o, i("ironchest:diamond_chest"), o, e, c, e).is(i(IW + "enderite_chest").getItem()),
                    "the first one, from either mod");
            // the controller sees it
            propre();
            w.setBlock(at, b(SS + "controller"), 3);
            main(new ItemStack(i(IW + "selenite_chest").getItem(), 2));
            sur(at.east().below(), Direction.UP);
            sur(at.east(2).below(), Direction.UP);
            coffre(w, at.east()).setItem(3, new ItemStack(Items.APPLE, 12));
            ok(w.getBlockEntity(at).getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).map(h -> h.getSlots()).orElse(0) >= 528, "the Storage Controller sees a double Selenite Chest: "
                    + w.getBlockEntity(at).getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).map(h -> h.getSlots()).orElse(0) + " slots");
            propre();
        }, 10);
    }

    // ------------------------------------------------------------------ the powers

    private static void pouvoirs(MinecraftServer server) {
        BlockPos at = la();
        dis(server, q -> {
            var w = Essais253.w;
            propre();
            Essais250.nu();
            q.setGameMode(GameType.SURVIVAL);
            main(new ItemStack(i(IW + "heliorite_chest").getItem(), 2));
            sur(at.below(), Direction.UP);
            sur(at.east().below(), Direction.UP);
            Container c = coffre(w, at);
            c.setItem(600, new ItemStack(Items.TORCH, 64));
            c.setItem(601, new ItemStack(Items.TORCH, 64));
            ItemStack e1 = i("minecraft:diamond_sword"), e2 = i("minecraft:carrot_on_a_stick"), e3 = i("minecraft:netherite_chestplate");
            e1.setDamageValue(1000);
            e2.setDamageValue(20);
            e3.setDamageValue(500);
            c.setItem(0, e1);
            c.setItem(1, e2);
            c.setItem(2, e3);
            q.getInventory().setItem(3, new ItemStack(Items.TORCH, 10));
            q.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.TORCH, 60));
            q.getInventory().setItem(20, new ItemStack(Items.TORCH, 1));
            for (int k = 0; k < 5; k++) {
                ItemEntity x = new ItemEntity(w, at.getX() + 0.5 + (k - 2) * 2.5, at.getY() + 0.2, at.getZ() + 4.5, new ItemStack(Items.BONE, 30));
                x.setNoPickUpDelay();
                w.addFreshEntity(x);
            }
            ItemEntity loin = new ItemEntity(w, at.getX() + 13.5, at.getY() + 0.2, at.getZ() + 0.5, new ItemStack(Items.BONE, 30));
            loin.setNoPickUpDelay();
            w.addFreshEntity(loin);
        }, 62);
        dis(server, q -> {
            Container c = coffre(Essais253.w, at);
            ok(compte(c, Items.BONE) == 150, "the magnet: bones in the chest " + compte(c, Items.BONE) + ", on the ground " + Essais253.parTerre(20));
            var n = q.getInventory();
            ok(n.getItem(3).getCount() == 64 && n.getItem(40).getCount() == 64 && n.getItem(20).getCount() == 1 && compte(c, Items.TORCH) == 70, "the refill: hotbar " + n.getItem(3) + ", other hand " + n.getItem(40) + ", in the bag "
                    + n.getItem(20) + ", left in the chest " + compte(c, Items.TORCH));
            ok(c.getItem(0).getDamageValue() < 950 && c.getItem(1).getDamageValue() == 20 && c.getItem(2).getDamageValue() < 480, "the repair: sword 1000 -> " + c.getItem(0).getDamageValue() + ", chestplate 500 -> "
                    + c.getItem(2).getDamageValue() + ", carrot on a stick 20 -> " + c.getItem(1).getDamageValue());
        }, 4);
    }

    // ------------------------------------------------------------------ the screens

    private static void clicBouton(int n) {
        SkyShots.STEPS.add(mc -> {
            int k = 0;
            for (var x : mc.screen.children()) {
                if (x instanceof net.minecraft.client.gui.components.AbstractButton bouton && x.getClass().getSimpleName().equals("PowerButton")) {
                    if (k++ == n) {
                        mc.screen.mouseClicked(bouton.getX() + 9, bouton.getY() + 9, 0);
                        mc.screen.mouseReleased(bouton.getX() + 9, bouton.getY() + 9, 0);
                    }
                }
            }
            log("the buttons of the powers on the screen: " + k + ", the screen " + mc.screen.getClass().getSimpleName());
            return 10;
        });
    }

    private static void ecrans(MinecraftServer server) {
        BlockPos at = la();
        dis(server, q -> {
            Container c = coffre(Essais253.w, at);
            c.clearContent();
            int k = 0;
            for (Item it : ForgeRegistries.ITEMS) {
                if (k < 560 && it != Items.AIR && !it.toString().contains("_egg")) {
                    c.setItem((k * 7) % 648, new ItemStack(it, 1 + k % Math.max(1, it.getMaxStackSize())));
                    k++;
                }
            }
            for (String x : new String[]{"stack_upgrade_tier_3", "advanced_void_upgrade", "crafting_upgrade"}) {
                main(i(SS + x));
                sur(at, Direction.NORTH);
            }
            main(ItemStack.EMPTY);
            regarde(server, ici(0, 0, 0), ici(0, 1, 4));
            sur(at, Direction.NORTH);
        }, 20);
        ecran("double_ecran");
        clicBouton(0);
        dis(server, q -> ok(Essais253.w.getBlockEntity(at).saveWithFullMetadata().toString().contains("MagnetOff:1b"), "its button turns the magnet off"), 2);
        ecran("double_aimant_coupe");
        // a real click through the screen: the last slot of 648
        SkyShots.STEPS.add(mc -> {
            var m = mc.player.containerMenu;
            V[7] = -1;
            for (int k = 647; k >= 0 && V[7] < 0; k--) {
                V[7] = m.slots.get(k).hasItem() ? k : -1;
            }
            log("on the player's side, the last stack is in slot " + V[7] + ": " + (V[7] < 0 ? "" : m.slots.get((int) V[7]).getItem()) + " of " + m.slots.size());
            if (V[7] >= 0) {
                mc.gameMode.handleInventoryMouseClick(m.containerId, (int) V[7], 0, ClickType.QUICK_MOVE, mc.player);
            }
            return 10;
        });
        dis(server, q -> {
            Container c = coffre(Essais253.w, at);
            ok(V[7] > 600 && c.getItem((int) V[7]).isEmpty() && q.getInventory().items.stream().anyMatch(x -> !x.isEmpty()), "a shift click on slot " + V[7] + " of a double chest: " + q.getInventory().items.stream().filter(x -> !x.isEmpty()).toList());
            q.closeContainer();
            ItemEntity x = new ItemEntity(Essais253.w, at.getX() + 2.5, at.getY() + 0.2, at.getZ() + 2.5, new ItemStack(Items.DRAGON_EGG, 3));
            x.setNoPickUpDelay();
            Essais253.w.addFreshEntity(x);
        }, 30);
        dis(server, q -> {
            ok(compte(coffre(Essais253.w, at), Items.DRAGON_EGG) == 0, "off, the magnet takes nothing");
            ok(succes("chest_upgrades_in"), "advancement: an upgrade in one of these chests");
            tombe(at).forEach(Entity::discard);
            // from afar: 3000 blocks away, where the player's side has never heard of this chest
            ItemStack l = i(IW + "ender_link");
            main(l);
            sur(at.east(), Direction.NORTH);
            log("the link: " + l.getTag());
            q.teleportTo(Essais253.w, Essais253.o.getX() + 3000.5, 200, Essais253.o.getZ() + 0.5, 0, 0);
            q.getAbilities().flying = true;
            q.onUpdateAbilities();
        }, 60);
        dis(server, q -> clic(false), 16);
        ecran("loin_ecran");
        SkyShots.STEPS.add(mc -> {
            var m = mc.player.containerMenu;
            V[7] = -1;
            for (int k = 0; k < 648 && V[7] < 0; k++) {
                V[7] = m.slots.size() > k && m.slots.get(k).hasItem() ? k : -1;
            }
            log("from afar: " + mc.screen + ", " + m.slots.size() + " slots, the first stack " + V[7]);
            if (V[7] >= 0) {
                mc.gameMode.handleInventoryMouseClick(m.containerId, (int) V[7], 0, ClickType.QUICK_MOVE, mc.player);
            }
            return 10;
        });
        clicBouton(0);
        dis(server, q -> {
            ok(V[7] >= 0 && coffre(Essais253.w, at).getItem((int) V[7]).isEmpty() && q.containerMenu.getClass().getSimpleName().equals("RemoteChestMenu"), "from 3000 blocks away: a shift click takes slot " + V[7]);
            ok(Essais253.w.getBlockEntity(at).saveWithFullMetadata().toString().contains("MagnetOff:0b"), "and the button turns the magnet on again");
            q.closeContainer();
            propre();
        }, 50);
        for (String t : new String[]{"enderite", "sanguinite"}) {
            dis(server, q -> {
                propre();
                main(i(IW + t + "_chest"));
                sur(at.below(), Direction.UP);
                coffre(Essais253.w, at).setItem(5, new ItemStack(Items.GOLD_BLOCK, 9));
                main(ItemStack.EMPTY);
                sur(at, Direction.NORTH);
            }, 16);
            ecran("simple_ecran_" + t);
            dis(server, q -> q.closeContainer(), 4);
        }
    }

    // ------------------------------------------------------------------ the Linked Crafting Table, in the middle of all that

    private static long voit(String id) {
        Object menu = net.minecraft.client.Minecraft.getInstance().player.containerMenu;
        long n = 0;
        for (Object e : (List<?>) Essais.faire(menu, "getClientEntries")) {
            n += ((ItemStack) Essais.faire(e, "stack")).is(i(id).getItem()) ? (long) Essais.faire(e, "count") : 0;
        }
        return n;
    }

    private static void table(MinecraftServer server) {
        BlockPos at = la();
        String[][] l = { // the block, what is put in it, how many, where
                {IW + "heliorite_chest", "minecraft:diamond", "70", "4 0 0"}, {IW + "selenite_chest", "minecraft:emerald", "33", "-4 0 2"}, {IW + "sanguinite_chest", "minecraft:redstone", "12", "0 3 3"},
                {IW + "enderite_chest", "minecraft:quartz", "9", "6 0 6"}, {"ironchest:gold_chest", "minecraft:iron_ingot", "41", "-3 0 -2"}, {"ironchest:diamond_chest", "minecraft:gold_ingot", "22", "-6 1 5"},
                {SS + "diamond_chest", "minecraft:copper_ingot", "55", "2 0 4"}, {SS + "barrel", "minecraft:coal", "17", "3 1 4"}, {SS + "limited_barrel_1", "minecraft:lapis_lazuli", "19", "-2 0 5"}, {SS + "shulker_box", "minecraft:string", "8", "5 1 2"},
                {"minecraft:chest", "minecraft:oak_log", "30", "1 0 0"}, {"minecraft:barrel", "minecraft:oak_planks", "64", "8 0 0"}, {"farmersdelight:oak_cabinet", "minecraft:wheat", "23", "-5 0 -4"},
                {"minecraft:chest", "minecraft:bedrock", "3", "11 0 0"}};
        dis(server, q -> {
            propre();
            Essais250.nu();
            q.setGameMode(GameType.SURVIVAL);
            var w = Essais253.w;
            w.setBlock(at, b("linkedcrafting:linked_crafting_table"), 3);
            for (String[] x : l) {
                String[] d = x[3].split(" ");
                BlockPos la = at.offset(Integer.parseInt(d[0]), Integer.parseInt(d[1]), Integer.parseInt(d[2]));
                w.setBlock(la, b(x[0]), 3);
                var h = (net.minecraftforge.items.IItemHandlerModifiable) w.getBlockEntity(la).getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);
                if (x[0].contains("limited")) {
                    h.insertItem(0, new ItemStack(i(x[1]).getItem(), Integer.parseInt(x[2])), false);
                } else {
                    h.setStackInSlot(h.getSlots() - 1, new ItemStack(i(x[1]).getItem(), Math.min(64, Integer.parseInt(x[2]))));
                }
            }
            // a wall between the table and some of them
            for (int k = -4; k <= 4; k++) {
                w.setBlock(at.offset(k, 0, 1), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            }
            // a double chest of Ironworks: counted once
            w.setBlock(at.offset(-6, 0, 0), b(IW + "lunar_silver_chest", "facing", "south", "type", "left"), 18);
            w.setBlock(at.offset(-7, 0, 0), b(IW + "lunar_silver_chest", "facing", "south", "type", "right"), 18);
            coffre(w, at.offset(-6, 0, 0)).setItem(300, new ItemStack(Items.GLOWSTONE_DUST, 40));
            // the furnaces: what is cooked, and not the rest
            String[] f = {"minecraft:furnace", "minecraft:blast_furnace", "ironfurnaces:diamond_furnace", IW + "heliorite_furnace"};
            for (int k = 0; k < 4; k++) {
                w.setBlock(at.offset(2 + k, 0, -3), b(f[k]), 3);
                Container c = (Container) w.getBlockEntity(at.offset(2 + k, 0, -3));
                c.setItem(2, new ItemStack(Items.GLASS, 5));
                c.setItem(1, new ItemStack(Items.CHARCOAL, 6));
            }
            regarde(server, ici(0, 0, 2.2), ici(0, 0.6, 4));
        }, 20);
        dis(server, q -> {
            main(ItemStack.EMPTY);
            sur(at, Direction.NORTH);
            ok(q.containerMenu.getClass().getSimpleName().equals("LinkedCraftingMenu"), "the table opens: " + q.containerMenu.getClass().getSimpleName());
        }, 30);
        ecran("table");
        SkyShots.STEPS.add(mc -> {
            StringBuilder s = new StringBuilder();
            boolean bon = true;
            for (String[] x : l) {
                long n = voit(x[1]), veut = x[1].endsWith("bedrock") ? 0 : Math.min(64, Integer.parseInt(x[2]));
                bon &= n == veut;
                s.append(x[0]).append(' ').append(n).append(n == veut ? "; " : " WRONG (" + veut + "); ");
            }
            ok(bon, "what the player sees in the table: " + s);
            ok(voit("minecraft:glowstone_dust") == 40, "a double chest, once: " + voit("minecraft:glowstone_dust"));
            ok(voit("minecraft:glass") == 20 && voit("minecraft:charcoal") == 0, "the furnaces: " + voit("minecraft:glass") + " glass cooked, their fuel " + voit("minecraft:charcoal"));
            // a real click: a stack of diamonds
            int id = -1;
            for (Object e : (List<?>) Essais.faire(mc.player.containerMenu, "getClientEntries")) {
                id = ((ItemStack) Essais.faire(e, "stack")).is(Items.DIAMOND) ? (int) Essais.faire(e, "id") : id;
            }
            V[8] = id;
            return 2;
        });
        dis(server, q -> {
            Essais.faire(q.containerMenu, "handleStorageClick", q, (int) V[8], 3); // to the inventory
            ok(q.getInventory().countItem(Items.DIAMOND) == 64 && compte(coffre(Essais253.w, at.offset(4, 0, 0)), Items.DIAMOND) == 0, "taken from the Heliorite Chest: " + q.getInventory().countItem(Items.DIAMOND) + " diamonds");
            // what is put away goes with its like
            q.getInventory().setItem(12, new ItemStack(Items.IRON_INGOT, 10));
            q.getInventory().setItem(13, new ItemStack(Items.GLASS, 7));
            Essais.faire(q.containerMenu, "clickMenuButton", q, 1);
            ok(compte((Container) Essais253.w.getBlockEntity(at.offset(-3, 0, -2)), Items.IRON_INGOT) == 51, "the inventory is put away: the iron with the iron");
            int verre = 0;
            for (int k = 0; k < 4; k++) {
                verre += ((Container) Essais253.w.getBlockEntity(at.offset(2 + k, 0, -3))).getItem(2).getCount();
            }
            ok(verre == 20 && q.getInventory().countItem(Items.GLASS) == 0, "and nothing in the furnaces: " + verre + " glass in them");
            // the recipe button of JEI: a chest, eight planks, as many as possible
            List<List<ItemStack>> o = new java.util.ArrayList<>();
            for (int k = 0; k < 9; k++) {
                o.add(k == 4 ? List.of() : List.of(new ItemStack(Items.OAK_PLANKS)));
            }
            Essais.faire(q.containerMenu, "fillGrid", q, o, true);
            ok(q.containerMenu.getSlot(0).getItem().is(Items.CHEST) && q.containerMenu.getSlot(1).getItem().getCount() == 8, "sixty-four planks from eight blocks away: " + q.containerMenu.getSlot(1).getItem() + " in each slot, gives " + q.containerMenu.getSlot(0).getItem());
        }, 20);
        ecran("table_grille");
        dis(server, q -> {
            q.containerMenu.clicked(0, 0, ClickType.QUICK_MOVE, q);
            ok(q.getInventory().countItem(Items.CHEST) == 8, "a shift click makes them all: " + q.getInventory().countItem(Items.CHEST) + " chests");
        }, 20);
        SkyShots.STEPS.add(mc -> {
            ok(voit("minecraft:oak_planks") == 0 && voit("minecraft:iron_ingot") == 51 && voit("minecraft:emerald") == 33, "the list follows: planks " + voit("minecraft:oak_planks") + ", iron " + voit("minecraft:iron_ingot") + ", emeralds " + voit("minecraft:emerald"));
            return 2;
        });
        dis(server, q -> {
            q.closeContainer();
            propre();
        }, 4);
    }

    // ------------------------------------------------------------------ the pictures: nothing must flicker where the lid meets the body

    private static void rangee(MinecraftServer server, boolean deux, int z) {
        for (int k = 0; k < 5; k++) {
            int x = deux ? 6 - 3 * k : 4 - 2 * k;
            BlockPos at = Essais253.o.offset(x, 0, z);
            Essais253.w.setBlock(at, b(IW + T[k] + "_chest", "facing", "north", "type", deux ? "left" : "single"), 18);
            if (deux) {
                Essais253.w.setBlock(at.east(), b(IW + T[k] + "_chest", "facing", "north", "type", "right"), 18);
            }
        }
    }

    static void vitrine(MinecraftServer server) {
        Essais250.hud(false);
        dis(server, q -> {
            Essais250.sol(16);
            rangee(server, false, 6);
            regarde(server, ici(0, 0.6, 1.6), ici(0, 0.5, 6));
        }, 30);
        photo("simples");
        dis(server, q -> regarde(server, ici(2.9, -0.4, 4.0), ici(4, 0.6, 6)), 20);
        photo("simple_pres");
        // far away and aslant: where two faces in the same place flicker the most
        dis(server, q -> regarde(server, ici(-7, -0.9, -1), ici(1, 0.6, 6)), 20);
        photo("simples_loin");
        dis(server, q -> {
            Essais250.sol(16);
            rangee(server, true, 6);
            regarde(server, ici(0, 1.2, 0.2), ici(0, 0.5, 6));
        }, 30);
        photo("doubles");
        dis(server, q -> regarde(server, ici(5.2, -0.4, 3.9), ici(6.3, 0.6, 6)), 20);
        photo("double_pres");
        dis(server, q -> regarde(server, ici(-5.2, -0.3, 3.9), ici(-5.4, 0.6, 6)), 20);
        photo("double_pres2");
        dis(server, q -> regarde(server, ici(0, 1.5, 11.5), ici(0, 0.4, 6)), 20);
        photo("doubles_dos");
        dis(server, q -> {
            regarde(server, ici(0, 1.9, 1.2), ici(0, 0.5, 6));
        }, 20);
        SkyShots.STEPS.add(mc -> {
            for (int k = 0; k < 5; k++) {
                Essais.faire(mc.level.getBlockEntity(Essais253.o.offset(7 - 3 * k, 0, 6)), "setShouldBeOpen", true);
            }
            return 14;
        });
        photo("doubles_ouverts");
        dis(server, q -> {
            for (int k = 0; k < 5; k++) {
                q.getInventory().setItem(k, i(IW + T[k] + "_chest"));
                ItemStack d = i(IW + T[k] + "_chest");
                d.getOrCreateTag().putBoolean("doubleChest", true);
                q.getInventory().setItem(9 + k, d);
            }
            main(i(IW + "heliorite_chest"));
        }, 10);
        Essais250.hud(true);
        photo("main");
        SkyShots.STEPS.add(mc -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            return 6;
        });
        ecran("inventaire");
    }
}
