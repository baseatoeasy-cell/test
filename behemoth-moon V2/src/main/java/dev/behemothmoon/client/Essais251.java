package dev.behemothmoon.client;

import dev.behemothmoon.fusion.Fusions;
import dev.behemothmoon.fusion.Prisme;
import dev.behemothmoon.heritage.Poignet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** v2.47.0 - test code only: the prism in its own place, the two turrets of Sentinelles made of Behemoon's materials. */
final class Essais251 {

    private static ServerLevel w;
    private static ServerPlayer p;
    private static BlockPos o;

    private Essais251() {
    }

    private static void log(String s) {
        SkyShots.log("q251 " + s);
    }

    private static void ok(boolean b, String s) {
        log((b ? "PASS " : "FAIL ") + s);
    }

    private static void photo(String n) {
        SkyShots.STEPS.add(mc -> {
            mc.getToasts().clear();
            return SkyShots.shot(mc, "scarlet_q251_" + n);
        });
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        o = new BlockPos(x, y, z);
        Essais250.lancer(server, x, y, z, "q250rien");
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
        }, 4);
        if (part.contains("prisme")) {
            prisme(server);
        }
        if (part.contains("tourelles") && ModList.get().isLoaded("sentinelles")) {
            tourelles(server);
        }
        if (part.contains("jei")) {
            Essais249.pages("q251", "sentinelles:ballista_turret", "sentinelles:heliorite_turret", "sentinelles:ballista_bolt", "behemothmoon:prisme_des_mondes");
        }
    }

    // ------------------------------------------------------------------ the prism

    private static boolean au(String place) {
        return !Poignet.porte(p, Fusions.objet("prisme_des_mondes")).isEmpty() && place != null;
    }

    private static void prisme(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            Essais250.nu();
            p.setItemSlot(EquipmentSlot.HEAD, Essais.it("sanguinite_helmet"));
            p.getInventory().setItem(20, Essais.it("prisme_des_mondes"));
        }, 45);
        SkyShots.say239(server, q -> {
            ok(Prisme.lue(p) == 0 && Prisme.mods(p).size() > 0, "in the bag it does nothing: mods " + Prisme.mods(p) + ", counted " + Prisme.lue(p));
            log("not worn: " + Essais250.bulle(Essais.it("prisme_des_mondes")));
            p.getInventory().setItem(20, ItemStack.EMPTY);
            p.getInventory().selected = 0;
            p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("prisme_des_mondes"));
            var r = p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND);
            ok(p.getMainHandItem().isEmpty() && au("relic"), "right click: " + r + ", hand " + p.getMainHandItem() + ", worn " + Poignet.tous(p));
        }, 45);
        photo("prisme_message");
        SkyShots.say239(server, q -> {
            ok(Prisme.lue(p) == Prisme.mods(p).size() && Prisme.lue(p) > 0, "worn it counts: " + Prisme.mods(p) + " = " + Prisme.lue(p));
            log("worn: " + Essais250.bulle(Poignet.porte(p, Fusions.objet("prisme_des_mondes"))));
            p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("prisme_des_mondes"));
            p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND);
            ok(!p.getMainHandItem().isEmpty() && Poignet.tous(p).size() == 1, "a second one stays in the hand: " + p.getMainHandItem() + ", worn " + Poignet.tous(p));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }, 30);
        Essais250.hud(false);
        for (String c : new String[]{"THIRD_PERSON_FRONT", "THIRD_PERSON_BACK"}) {
            SkyShots.STEPS.add(mc -> {
                PoignetClient.rien = 0;
                mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(c));
                return 20;
            });
            photo("prisme_" + c.toLowerCase(java.util.Locale.ROOT));
        }
        SkyShots.STEPS.add(mc -> {
            ok(PoignetClient.rien == 0, "Curios was asked " + PoignetClient.rien + " times to draw it (its eye is shut)");
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return 4;
        });
        Essais250.hud(true);
        // the Curios inventory, by its button
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true;
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            return 6;
        });
        SkyShots.STEPS.add(mc -> {
            for (var c : mc.screen.children()) {
                if (c.getClass().getName().contains("curios") && c instanceof net.minecraft.client.gui.components.AbstractButton b) {
                    log("the button " + c.getClass().getSimpleName());
                    b.onPress();
                    break;
                }
            }
            return 16;
        });
        photo("prisme_curios");
        SkyShots.STEPS.add(mc -> {
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s) {
                log("screen " + s.getClass().getSimpleName());
                for (var k : s.getMenu().slots) {
                    if (k.getItem().is(Fusions.objet("prisme_des_mondes"))) {
                        Essais249.souris(mc, s.getGuiLeft() + k.x + 8, s.getGuiTop() + k.y + 8);
                    }
                }
            }
            return 6;
        });
        photo("prisme_curios_bulle");
        Essais250.ferme();
        SkyShots.say239(server, q -> {
            Essais250.accessoire("relic", ItemStack.EMPTY);
            Essais250.nu();
        }, 30);
        SkyShots.say239(server, q -> ok(Prisme.lue(p) == 0, "taken off, nothing left: " + Prisme.lue(p)), 4);
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true;
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            return 6;
        });
        SkyShots.STEPS.add(mc -> {
            for (var c : mc.screen.children()) {
                if (c.getClass().getName().contains("curios") && c instanceof net.minecraft.client.gui.components.AbstractButton b) {
                    b.onPress();
                    break;
                }
            }
            return 16;
        });
        photo("prisme_curios_vide");
        Essais250.ferme();
    }

    // ------------------------------------------------------------------ the turrets

    private static ItemStack s(String id) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("sentinelles", id)));
    }

    private static BlockEntity poser(BlockPos at, String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("sentinelles", id));
        w.setBlock(at, b.defaultBlockState(), 3);
        b.setPlacedBy(w, at, w.getBlockState(at), p, s(id));
        return w.getBlockEntity(at);
    }

    private static void nourrir(BlockEntity e, ItemStack... quoi) {
        e.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(h -> {
            for (ItemStack i : quoi) {
                ItemStack r = net.minecraftforge.items.ItemHandlerHelper.insertItem(h, i, false);
                if (!r.isEmpty()) {
                    log("FAIL not taken: " + r);
                }
            }
        });
        e.getCapability(ForgeCapabilities.ENERGY).ifPresent(h -> {
            for (int i = 0; i < 400; i++) {
                h.receiveEnergy(Integer.MAX_VALUE, false);
            }
        });
    }

    private static Mob bete(String id, double dx, double dz, double vie) {
        @SuppressWarnings("unchecked") EntityType<? extends Mob> t = (EntityType<? extends Mob>) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
        Mob m = (Mob) SkyShots.foe(w, t, o.getX() + 0.5 + dx, o.getY(), o.getZ() + 0.5 + dz, vie, false);
        for (EquipmentSlot e : EquipmentSlot.values()) {
            m.setItemSlot(e, ItemStack.EMPTY);
        }
        m.getAttribute(Attributes.ARMOR).setBaseValue(0);
        if (m.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) {
            m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        }
        return m;
    }

    private static void tourelles(MinecraftServer server) {
        List<Mob> l = new ArrayList<>();
        BlockEntity[] t = new BlockEntity[2];
        // the recipes
        SkyShots.say239(server, q -> {
            Essais250.nu();
            Essais250.sol(26);
            ItemStack i = Essais.it("sanguinite_ingot"), r = new ItemStack(Items.REDSTONE_BLOCK), v = Essais.it("fragment_de_basalte"), g = Essais.it("selenite_gem"), h = Essais.it("heliorite"), b = Essais.it("sanguinite_block");
            ItemStack a = Essais.craft(i, r, i, i, Essais.it("legion_baliste"), i, v, s("turret_frame"), v);
            ItemStack c = Essais.craft(g, h, g, h, s("sculk_turret"), h, b, Essais.it("coeur_de_lava_golem"), b);
            ItemStack d = Essais.craft(i, Essais.it("charred_planks"), new ItemStack(Items.STRING));
            ok(a.is(s("ballista_turret").getItem()) && c.is(s("heliorite_turret").getItem()) && d.is(s("ballista_bolt").getItem()) && d.getCount() == 12, "recipes: " + a + ", " + c + ", " + d);
            for (String n : new String[]{"ballista_turret", "heliorite_turret", "ballista_bolt"}) {
                log(n + ": " + Essais250.bulle(s(n)));
                p.getInventory().add(s(n));
            }
        }, 20);
        SkyShots.say239(server, q -> {
            for (String n : new String[]{"ballista_turret", "heliorite_turret", "ballista_bolt"}) {
                var a = server.getAdvancements().getAdvancement(new ResourceLocation("sentinelles", n));
                ok(a != null && p.getAdvancements().getOrStartProgress(a).isDone(), "advancement " + n);
            }
            Essais250.nu();
            // both turrets, for their portrait
            t[0] = poser(o.offset(-2, 0, 5), "ballista_turret");
            t[1] = poser(o.offset(2, 0, 5), "heliorite_turret");
            nourrir(t[0], new ItemStack(s("ballista_bolt").getItem(), 32), new ItemStack(Items.COAL, 32));
            nourrir(t[1]);
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY() + 0.4, o.getZ() + 1.2), new Vec3(o.getX() + 0.5, o.getY() + 0.9, o.getZ() + 5));
        }, 30);
        Essais250.hud(false);
        photo("portrait");
        Essais250.hud(true);
        // their screens
        for (int i = 0; i < 2; i++) {
            final int k = i;
            SkyShots.say239(server, q -> {
                BlockPos at = t[k].getBlockPos();
                SkyShots.keepScreen = true;
                log("opened: " + p.gameMode.useItemOn(p, w, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            }, 14);
            photo("ecran_" + k);
            Essais250.ferme();
        }
        // the ballista: a line of six, a wolf of his among them
        SkyShots.say239(server, q -> {
            p.closeContainer();
            Essais250.sol(26);
            for (int i = 0; i < 6; i++) {
                l.add(bete("minecraft:husk", 0, 8 + i * 2, 500));
            }
            var loup = EntityType.WOLF.create(w);
            loup.moveTo(o.getX() + 0.5, o.getY(), o.getZ() + 7, 0, 0);
            loup.setNoAi(true);
            loup.tame(p);
            w.addFreshEntity(loup);
            l.add(loup);
            t[0] = poser(o.offset(0, 0, 2), "ballista_turret");
            nourrir(t[0], new ItemStack(s("ballista_bolt").getItem(), 32), new ItemStack(Items.COAL, 32));
            SkyShots.look(server, new Vec3(o.getX() - 4.5, o.getY() + 1.6, o.getZ() + 1), new Vec3(o.getX() + 0.5, o.getY() + 0.6, o.getZ() + 9));
        }, 1);
        Essais250.hud(false);
        for (int i = 0; i < 8; i++) {
            SkyShots.STEPS.add(mc -> 5);
            photo("baliste_" + i);
        }
        Essais250.hud(true);
        SkyShots.say239(server, q -> {
            List<String> v = l.stream().map(m -> String.format("%.0f", m.getMaxHealth() - m.getHealth())).toList();
            int tirs = Math.round((l.get(0).getMaxHealth() - l.get(0).getHealth()) / 60);
            ok(tirs > 0 && l.subList(0, 5).stream().allMatch(m -> Math.abs(m.getMaxHealth() - m.getHealth() - 60 * tirs) < 2) && l.get(5).getHealth() == l.get(5).getMaxHealth() && l.get(6).getHealth() == l.get(6).getMaxHealth(),
                    "the line lost " + v + " (six husks, then his wolf) in " + tirs + " shots; slowed: " + l.get(0).getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN));
        }, 4);
        // full strength on Behemoon's creatures, not on a boss; both turrets
        String[] qui = {"behemothmoon:legionnaire_de_ligne", "behemothmoon:behemoth_ravager", "behemothmoon:korvath", "minecraft:husk"};
        for (int i = 0; i < qui.length * 2; i++) {
            final String id = qui[i / 2];
            final boolean soleil = i % 2 == 1;
            double[] perdu = {0, 0, 0};
            SkyShots.say239(server, q -> {
                Essais250.sol(26);
                l.clear();
                if (ForgeRegistries.ENTITY_TYPES.getKey(ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id))).toString().equals(id)) {
                    l.add(bete(id, 0, 12, 1000));
                } else {
                    log("no such creature: " + id);
                }
                t[0] = poser(o.offset(0, 0, 2), soleil ? "heliorite_turret" : "ballista_turret");
                nourrir(t[0], soleil ? new ItemStack[0] : new ItemStack[]{new ItemStack(s("ballista_bolt").getItem(), 32), new ItemStack(Items.COAL, 32)});
                SkyShots.look(server, new Vec3(o.getX() - 3.5, o.getY() + 1.4, o.getZ() - 1), new Vec3(o.getX() + 0.5, o.getY() + 1.2, o.getZ() + 9));
                perdu[0] = 1000;
            }, 1);
            for (int j = 0; j < 80; j++) { // (every blow, as it comes)
                SkyShots.say239(server, q -> {
                    if (!l.isEmpty()) {
                        double d = perdu[0] - l.get(0).getHealth();
                        if (d > 0.5) {
                            perdu[1] = perdu[1] == 0 ? d : perdu[1];
                            perdu[2] = d;
                        }
                        l.get(0).setHealth(1000);
                        perdu[0] = l.get(0).getHealth();
                    }
                }, 2);
                if (soleil && id.equals("minecraft:husk") && (j == 12 || j == 70)) {
                    Essais250.hud(false);
                    photo("soleil_" + (j == 12 ? 1 : 2));
                    Essais250.hud(true);
                }
            }
            SkyShots.say239(server, q -> {
                if (!l.isEmpty()) {
                    // (a husk of 1000 lives counts as a boss, as for the other turrets; the ravager takes half of every arrow)
                    double k = id.endsWith("korvath") || id.endsWith("husk") ? 0.3 : id.endsWith("ravager") && !soleil ? 0.5 : 1, n = k == 0.3 ? (soleil ? 14 : 45) : soleil ? 60 : 200, a = n * k, b = (soleil ? 3 : 1) * n * k;
                    ok(Math.abs(perdu[1] - a) < 1.5 && Math.abs(perdu[2] - b) < 1.5, (soleil ? "the sun" : "the bolt") + " on " + id + ": first " + perdu[1] + ", last " + perdu[2] + " (hoped for " + a + " and " + b + ")");
                }
            }, 2);
        }
        // the kills' advancements
        for (int i = 0; i < 2; i++) {
            final int k = i;
            SkyShots.say239(server, q -> {
                Essais250.sol(26);
                bete("behemothmoon:legionnaire_de_ligne", 0, 9, 10);
                t[0] = poser(o.offset(0, 0, 2), k == 1 ? "heliorite_turret" : "ballista_turret");
                nourrir(t[0], k == 1 ? new ItemStack[0] : new ItemStack[]{new ItemStack(s("ballista_bolt").getItem(), 4), new ItemStack(Items.COAL, 4)});
            }, 90);
            SkyShots.say239(server, q -> {
                var a = server.getAdvancements().getAdvancement(new ResourceLocation("sentinelles", k == 1 ? "high_noon" : "own_medicine"));
                ok(a != null && p.getAdvancements().getOrStartProgress(a).isDone(), "advancement of the kill: " + a.getId());
            }, 4);
        }
        SkyShots.say239(server, q -> Essais250.sol(26), 4);
    }
}
