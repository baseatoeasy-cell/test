package dev.behemothmoon.client;

import dev.behemothmoon.arsenal.Alliages;
import dev.behemothmoon.arsenal.Arsenal;
import dev.behemothmoon.arsenal.Automate;
import dev.behemothmoon.arsenal.Festin;
import dev.behemothmoon.arsenal.Lames;
import dev.behemothmoon.arsenal.MarteauDore;
import dev.behemothmoon.arsenal.Peuples;
import dev.behemothmoon.arsenal.Reliques;
import dev.behemothmoon.camp.AnvilWork;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.heritage.Poignet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** v2.48.0 - test code only: the arsenal, in the real game. */
final class Essais252 {

    private static ServerLevel w;
    private static ServerPlayer p;
    private static BlockPos o;
    private static final List<LivingEntity> L = new ArrayList<>();
    private static final double[] V = new double[12];

    private Essais252() {
    }

    private static void log(String s) {
        SkyShots.log("q252 " + s);
    }

    private static void ok(boolean b, String s) {
        log((b ? "PASS " : "FAIL ") + s);
    }

    private static void photo(String n) {
        SkyShots.STEPS.add(mc -> {
            mc.getToasts().clear();
            return SkyShots.shot(mc, "scarlet_q252_" + n);
        });
    }

    private static void vue(String c) {
        SkyShots.STEPS.add(mc -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(c));
            return 3;
        });
    }

    private static void dis(MinecraftServer server, java.util.function.Consumer<ServerPlayer> c, int n) {
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
            c.accept(q);
        }, n);
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        o = new BlockPos(x, y, z);
        Essais250.lancer(server, x, y, z, "q250rien");
        if (part.contains("recettes")) {
            recettes(server);
        }
        if (part.contains("armes")) {
            armes(server);
        }
        if (part.contains("lames")) {
            lames(server);
        }
        if (part.contains("marteau")) {
            marteau(server);
        }
        if (part.contains("reliques")) {
            reliques(server);
        }
        if (part.contains("festin")) {
            festin(server);
        }
        if (part.contains("automate")) {
            automate(server);
        }
        if (part.contains("sceau")) {
            sceau(server);
        }
        if (part.contains("sac")) {
            sac(server);
        }
        if (part.contains("jei")) {
            Essais249.pages("q252", "behemothmoon:peuples_arc", "behemothmoon:lame_des_dragons", "behemothmoon:ignitium_ecarlate", "behemothmoon:sceau_eternel", "behemothmoon:relique_val", "behemothmoon:anneau_coeur_noir", "behemothmoon:marteau_dore",
                    "behemothmoon:festin_des_trois_peuples", "behemothmoon:plat_val", "behemothmoon:tete_selenienne");
        }
    }

    /** Has he the advancement? (One that belongs to a mod which is not here does not exist: said, not failed.) */
    private static boolean succes(String id) {
        if (p.server.getAdvancements().getAdvancement(dev.behemothmoon.BehemothMoon.id(id)) == null) {
            log("(the advancement " + id + " needs its mod, which is not here)");
            return true;
        }
        return Essais250.fait(id);
    }

    private static ItemStack i(String id) {
        return Essais.it(id);
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob> type(String id) {
        return (EntityType<? extends Mob>) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
    }

    private static void main(ItemStack s) {
        p.getInventory().selected = 0;
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.getCooldowns().removeCooldown(s.getItem());
    }

    private static void clic(boolean accroupi) {
        p.setShiftKeyDown(accroupi);
        p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
    }

    private static LivingEntity husk(double dx, double dz, double vie) {
        LivingEntity e = Essais250.cible(dx, dz, vie);
        e.getAttribute(Attributes.ARMOR).setBaseValue(0);
        L.add(e);
        return e;
    }

    private static double perdu(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    /** What a sword blow of 100 does to it now. */
    private static double cent(LivingEntity e) {
        e.invulnerableTime = 0;
        float a = e.getHealth();
        e.hurt(p.damageSources().playerAttack(p), 100);
        return a - e.getHealth();
    }

    // ------------------------------------------------------------------ the recipes, with their mods

    private static void recettes(MinecraftServer server) {
        dis(server, q -> {
            ItemStack h = i("heliorite"), hb = i("heliorite_block"), br = i("braise_de_vesh"), si = i("sanguinite_ingot"), ls = i("lunar_silver_ingot"), n = ItemStack.EMPTY;
            faire("peuples_lame", "", i("selenite_sword"), i("alliage_des_arts"), i("lunar_silver_sword"), hb, br, hb, n, i("sanguinite_sword"), n);
            faire("lame_des_dragons", "iceandfire", h, i("varkhun_scale"), h, i("iceandfire:fire_dragon_blood"), i("heliorite_sword"), i("iceandfire:ice_dragon_blood"), i("iceandfire:lightning_dragon_blood"), i("syrkha_stinger"), h);
            faire("ignitium_ecarlate", "cataclysm", si, h, si, si, i("cataclysm:ignitium_ingot"), si, si, h, si);
            faire("cursium_lunaire", "cataclysm", ls, h, ls, ls, i("cataclysm:cursium_ingot"), ls, ls, h, ls);
            faire("sceau_eternel", "forbidden_arcanus", br, hb, br, hb, i("forbidden_arcanus:eternal_stella"), hb, br, hb, br);
            ItemStack j = i("etoffe_de_jade"), g = i("selenite_gem"), c = i("crescent_crystal"), b = i("fragment_de_basalte"), e = i("enigmaticlegacy:evil_ingot");
            faire("relique_val", "artifacts", j, g, j, g, i("artifacts:crystal_heart"), g, j, h, j);
            faire("relique_croissant", "artifacts", ls, c, ls, c, i("artifacts:cloud_in_a_bottle"), c, ls, h, ls);
            faire("relique_legion", "artifacts", si, b, si, b, i("artifacts:fire_gauntlet"), b, si, h, si);
            faire("anneau_coeur_noir", "enigmaticlegacy", n, i("khar_zuul_heart"), n, e, i("enigmaticlegacy:twisted_heart"), e, e, br, e);
            ItemStack v = i("plat_val"), k = i("plat_croissant"), l = i("plat_legion");
            faire("festin_des_trois_peuples", "farmersdelight", v, k, l, v, k, l, ls, new ItemStack(Items.POLISHED_DEEPSLATE_SLAB), ls);
            for (String x : new String[]{"plat_val", "plat_croissant", "plat_legion", "katana_khar_zuul", "marteau_dore", "tete_selenienne"}) {
                var r = server.getRecipeManager().byKey(dev.behemothmoon.BehemothMoon.id("arsenal/" + x));
                log("recipe " + x + ": " + r.map(y -> y.getType() + " " + y.getIngredients().size() + " things, gives " + y.getResultItem(w.registryAccess()) + ", all known " + y.getIngredients().stream().noneMatch(t -> t.isEmpty())).orElse("absent (its mod is not here)"));
            }
            for (String x : new String[]{"cataclysm:the_incinerator", "cataclysm:soul_render", "cataclysm:the_annihilator", "cataclysm:ancient_spear", "cataclysm:cursed_bow", "cataclysm:void_forge", "cataclysm:tidal_claws", "cataclysm:ceraunus", "cataclysm:gauntlet_of_bulwark",
                    "cataclysm:meat_shredder", "cataclysm:wither_assault_shoulder_weapon", "cataclysm:ignitium_ingot", "cataclysm:ignitium_helmet"}) {
                if (ModList.get().isLoaded("cataclysm")) {
                    ItemStack s = i(x);
                    var r = AnvilWork.compute(p, RegionAnvil.Kind.HELIORITE, AnvilWork.Mode.FORGE, s, i("ignitium_ecarlate"), null);
                    boolean arme = !x.contains("ingot") && !x.contains("helmet");
                    if (r.ok() && x.endsWith("incinerator") || x.endsWith("soul_render")) {
                        LivingEntity cible = husk(0, 3, 100000);
                        main(s.copy());
                        double nu = cent(cible);
                        main(Alliages.plaquer(s, "ignitium"));
                        double feu = cent(cible);
                        boolean brule = cible.isOnFire();
                        main(Alliages.plaquer(s, "cursium"));
                        p.setHealth(4);
                        double lune = cent(cible);
                        ok(near(feu / nu, 1.4) && near(lune / nu, 1.4) && brule && p.getHealth() > 5, String.format("%s: plain %.0f, scarlet %.0f (burns %s), lunar %.0f, health 4 to %.1f; %s", x, nu, feu, brule, lune, p.getHealth(), Essais250.bulle(p.getMainHandItem())));
                        p.setHealth(p.getMaxHealth());
                        cible.discard();
                    }
                    ok(r.ok() == arme && (!arme || r.cost() == Alliages.PRIX && Alliages.plaque(r.out()).equals("ignitium")), "plate on " + x + ": " + (r.ok() ? r.cost() + " levels" : r.error().getString()));
                }
            }
        }, 10);
    }

    private static void faire(String quoi, String mod, ItemStack... s) {
        if (!mod.isEmpty() && !ModList.get().isLoaded(mod)) {
            log(quoi + ": " + mod + " is not here");
            return;
        }
        ItemStack r = Essais.craft(s);
        ok(r.is(i(quoi).getItem()), "recipe of " + quoi + ": " + r);
    }

    // ------------------------------------------------------------------ the weapon of the three peoples

    private static void armes(MinecraftServer server) {
        for (String a : new String[]{"peuples_lame", "peuples_arc", "peuples_marteau", "lame_des_dragons", "katana_khar_zuul", "marteau_dore"}) {
            dis(server, q -> {
                Essais250.sol(20);
                main(i(a));
                SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.4, o.getZ() + 8));
            }, 16);
            photo("main_" + a);
            vue("THIRD_PERSON_FRONT");
            photo("tiers_" + a);
            vue("FIRST_PERSON");
        }
        Essais250.hud(true);
        dis(server, q -> {
            for (String a : new String[]{"peuples_lame", "peuples_arc", "peuples_marteau", "lame_des_dragons", "katana_khar_zuul", "marteau_dore"}) {
                log(a + ": " + Essais250.bulle(i(a)));
            }
            ItemStack s = i("peuples_lame");
            s.enchant(Enchantments.SHARPNESS, 5);
            s.setHoverName(net.minecraft.network.chat.Component.literal("Trinity"));
            s.setDamageValue(321);
            main(s);
        }, 4);
        for (int k = 1; k <= 3; k++) {
            final int n = k;
            dis(server, q -> {
                clic(true);
                ItemStack s = p.getMainHandItem();
                ok(Peuples.forme(s) == n % 3 && s.getDamageValue() == 321 && s.getEnchantmentLevel(Enchantments.SHARPNESS) == 5 && s.getHoverName().getString().equals("Trinity"), "sneak and right click: " + s + ", wear " + s.getDamageValue() + ", " + s.getHoverName().getString());
            }, 12);
            photo("forme_" + n % 3);
        }
        dis(server, q -> ok(succes("trois_formes"), "advancement of the three shapes"), 60);
        // a blow of a hundred: plain, then the first after a change, then again at once
        dis(server, q -> {
            L.clear();
            LivingEntity e = husk(0, 3, 100000);
            main(i("peuples_marteau"));
            cent(e); // (the change of shape made before)
        }, 70);
        dis(server, q -> {
            LivingEntity e = L.get(0);
            V[0] = cent(e);
            clic(true); // the blade
            V[1] = cent(e);
            V[2] = cent(e);
            clic(true);
            clic(true); // the hammer: too soon for the surge
            V[3] = cent(e);
            ok(near(V[0], 100) && near(V[1], 150) && near(V[2], 100) && near(V[3], 100), String.format("blows of 100: hammer %.1f, blade just taken %.1f, again %.1f, changed too soon %.1f", V[0], V[1], V[2], V[3]));
        }, 70);
        // the bow, drawn and loosed by the game's own ways: two bodies, marked
        dis(server, q -> {
            Essais250.sol(20);
            L.clear();
            husk(0, 7, 5000);
            husk(0, 9, 5000);
            husk(0, 11, 5000);
            main(i("peuples_arc"));
            p.getInventory().setItem(9, new ItemStack(Items.ARROW, 16));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.35, o.getZ() + 8));
        }, 6);
        SkyShots.STEPS.add(mc -> {
            mc.options.keyUse.setDown(true);
            return 26;
        });
        photo("arc_tendu");
        vue("THIRD_PERSON_BACK");
        photo("arc_tendu_tiers");
        vue("FIRST_PERSON");
        dis(server, q -> {
            log("drawn for " + p.getTicksUsingItem() + " ticks, using " + p.isUsingItem());
        }, 1);
        SkyShots.STEPS.add(mc -> {
            mc.options.keyUse.setDown(false);
            return 24;
        });
        dis(server, q -> {
            ok(perdu(L.get(0)) > 50 && perdu(L.get(1)) > 40 && L.get(0).hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), String.format("one arrow: %.1f, %.1f, %.1f; marked %s", perdu(L.get(0)), perdu(L.get(1)), perdu(L.get(2)), L.get(0).hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)));
            clic(true); // the hammer
            double a = cent(L.get(0)), b = cent(L.get(0));
            ok(near(a, 187.5) && near(b, 125), String.format("on the marked one: first %.1f (150 x 1.25), then %.1f", a, b));
        }, 10);
        // the blade's dash
        dis(server, q -> {
            Essais250.sol(20);
            L.clear();
            for (int k = 0; k < 3; k++) {
                husk(k == 1 ? 0.6 : -0.3, 3 + 2 * k, 5000);
            }
            husk(6, 6, 5000);
            main(i("peuples_lame"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.4, o.getZ() + 8));
            V[4] = p.getZ();
        }, 10);
        dis(server, q -> clic(false), 5);
        photo("charge");
        dis(server, q -> {
        }, 14);
        dis(server, q -> ok(near(perdu(L.get(0)), Lames.CHARGE) && near(perdu(L.get(1)), Lames.CHARGE) && perdu(L.get(3)) == 0 && p.getZ() - V[4] > 4, String.format("the dash: %.0f, %.0f, %.0f, beside %.0f; %.1f blocks", perdu(L.get(0)), perdu(L.get(1)), perdu(L.get(2)), perdu(L.get(3)), p.getZ() - V[4])), 4);
        // the hammer's slam
        dis(server, q -> {
            Essais250.sol(20);
            L.clear();
            husk(0, 4, 5000);
            husk(3, 3, 5000);
            husk(0, 12, 5000);
            main(i("peuples_marteau"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 0.6, o.getZ() + 5));
        }, 10);
        dis(server, q -> clic(false), 8);
        photo("fracas");
        dis(server, q -> {
        }, 8);
        dis(server, q -> ok(perdu(L.get(0)) >= Lames.SEISME - 1 && perdu(L.get(1)) >= Lames.SEISME - 1 && perdu(L.get(2)) == 0, String.format("the slam: %.0f, %.0f, far %.0f", perdu(L.get(0)), perdu(L.get(1)), perdu(L.get(2)))), 4);
        // for the guide: an arrow has marked it, the hammer is about to fall
        dis(server, q -> {
            Essais250.sol(20);
            L.clear();
            LivingEntity e = husk(0, 4.5, 5000);
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0, false, false));
            main(i("peuples_marteau"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.2, o.getZ() + 5));
        }, 14);
        photo("marque");
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < Math.max(1, b * 0.02);
    }

    // ------------------------------------------------------------------ the blade of the dragons, the katana

    private static void lames(MinecraftServer server) {
        dis(server, q -> {
            Essais250.sol(20);
            L.clear();
            LivingEntity e = husk(0, 3, 100000);
            husk(3, 4, 5000);
            husk(-3, 4, 5000);
            main(i("lame_des_dragons"));
            log("dragon blade " + p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }, 4);
        for (int k = 0; k < 3; k++) {
            dis(server, q -> {
                LivingEntity e = L.get(0);
                e.clearFire();
                e.removeAllEffects();
                double a = cent(e);
                log(String.format("blow %.1f, fire %s, slowed %s, frozen %d", a, e.isOnFire(), e.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), e.getTicksFrozen()));
            }, 6);
        }
        dis(server, q -> {
            ok(near(perdu(L.get(1)), 50) && near(perdu(L.get(2)), 50), String.format("the lightning leapt: %.1f, %.1f", perdu(L.get(1)), perdu(L.get(2))));
            Essais250.sol(20);
            L.clear();
            LivingEntity d = SkyShots.foe(w, type("behemothmoon:drake_de_vesh"), o.getX() + 0.5, o.getY(), o.getZ() + 9.5, 100000, false);
            d.getAttribute(Attributes.ARMOR).setBaseValue(0);
            float a = d.getHealth();
            double c = cent(d);
            log("on a dragon (its own armour and hide apart): " + c);
            husk(0, 3, 100000);
            main(i("minecraft:diamond_sword"));
            double t = cent(d);
            ok(near(c / t, 1.5), String.format("against a dragon: x%.2f", c / t));
            d.discard();
            L.clear();
            Essais250.sol(20);
            for (int k = 0; k < 5; k++) {
                husk((k - 2) * 1.6, 6 + k % 2 * 2, 5000);
            }
            husk(0, -4, 5000);
            main(i("lame_des_dragons"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.2, o.getZ() + 8));
        }, 14);
        dis(server, q -> clic(false), 8);
        for (int k = 0; k < 3; k++) {
            photo("souffle_" + k);
            SkyShots.STEPS.add(mc -> 2);
        }
        dis(server, q -> {
        }, 24);
        dis(server, q -> ok(near(perdu(L.get(2)), Lames.SOUFFLE * 6) && perdu(L.get(5)) == 0, String.format("the breath: %.0f %.0f %.0f %.0f %.0f, behind %.0f", perdu(L.get(0)), perdu(L.get(1)), perdu(L.get(2)), perdu(L.get(3)), perdu(L.get(4)), perdu(L.get(5)))), 4);
        // the katana
        dis(server, q -> {
            Essais250.sol(24);
            L.clear();
            husk(0, 3, 5000);
            husk(-1.1, 8.2, 5000);
            husk(5, 6, 5000);
            main(i("katana_khar_zuul"));
            V[5] = p.getZ();
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.4, o.getZ() + 8));
        }, 14);
        vue("THIRD_PERSON_FRONT");
        dis(server, q -> clic(false), 4);
        for (int k = 0; k < 8; k++) {
            photo("katana_" + k);
            SkyShots.STEPS.add(mc -> 2);
        }
        vue("FIRST_PERSON");
        dis(server, q -> {
        }, 14);
        dis(server, q -> {
            ok(near(perdu(L.get(0)), Lames.ECLIPSE) && near(perdu(L.get(1)), Lames.ECLIPSE) && perdu(L.get(2)) == 0 && p.getZ() - o.getZ() > 9, String.format("the step: %.0f, %.0f, beside %.0f; now at %.1f; rests %s", perdu(L.get(0)), perdu(L.get(1)), perdu(L.get(2)), p.getZ() - o.getZ(), p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem())));
            // a wall in the way: he stops before it
            Essais250.sol(24);
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-4, 0, 5), o.offset(4, 5, 5))) {
                w.setBlock(b, Blocks.STONE.defaultBlockState(), 3);
            }
            L.clear();
            husk(0, 3, 100);
            main(i("katana_khar_zuul"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 1.4, o.getZ() + 8));
        }, 8);
        dis(server, q -> clic(false), 14);
        dis(server, q -> ok(p.getZ() - o.getZ() < 5 && w.noCollision(p) && Lames.soleils(p) == 1 && !L.get(0).isAlive(), String.format("a wall: he stands at %.2f, suns %d, prey alive %s", p.getZ() - o.getZ(), Lames.soleils(p), L.get(0).isAlive())), 34);
        dis(server, q -> {
            ok(!p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem()), "after a kill it is ready again");
            for (int k = 0; k < 4; k++) {
                husk(k, 3, 10).hurt(p.damageSources().playerAttack(p), 100);
            }
            LivingEntity e = husk(0, 3, 100000);
            double a = cent(e);
            e.setHealth(20000);
            double b = cent(e);
            ok(Lames.soleils(p) == 5 && near(a, 130) && near(b, 182) && succes("cinq_soleils"), String.format("five suns %d: %.1f, on one nearly dead %.1f", Lames.soleils(p), a, b));
        }, 6);
    }

    // ------------------------------------------------------------------ the golden hammer

    private static void marteau(MinecraftServer server) {
        BlockPos mur = o.offset(0, 2, 4);
        Runnable dresser = () -> {
            Essais250.sol(16);
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-4, 0, 4), o.offset(4, 6, 6))) {
                w.setBlock(b, (b.getX() + b.getY()) % 4 == 0 ? Blocks.DIRT.defaultBlockState() : b.getX() % 3 == 0 ? Blocks.IRON_ORE.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
            }
            w.setBlock(mur.offset(1, 1, 0), Blocks.CHEST.defaultBlockState(), 2);
            w.setBlock(mur.offset(-1, 1, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
            w.setBlock(mur.offset(-1, -1, 0), Blocks.BEDROCK.defaultBlockState(), 2);
        };
        dis(server, q -> {
        }, 120); // (the name of the land goes away)
        dis(server, q -> {
            dresser.run();
            Essais250.nu();
            main(i("marteau_dore"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() + 2.5, o.getZ() + 4));
        }, 16);
        photo("marteau_cadre");
        dis(server, q -> {
            float v = w.getBlockState(mur).getDestroyProgress(p, w, mur);
            p.gameMode.destroyBlock(mur);
            int vide = 0;
            for (BlockPos b : BlockPos.betweenClosed(mur.offset(-3, -2, 0), mur.offset(3, 4, 0))) {
                vide += w.getBlockState(b).isAir() ? 1 : 0;
            }
            ok(vide == 22 && w.getBlockState(mur.offset(1, 1, 0)).is(Blocks.CHEST) && w.getBlockState(mur.offset(-1, 1, 0)).is(Blocks.OBSIDIAN) && w.getBlockState(mur.offset(0, 0, 1)).isSolid(),
                    "one blow: " + vide + " blocks (25 less a chest, obsidian and bedrock), speed " + v + ", wear " + p.getMainHandItem().getDamageValue());
            log("on the ground: " + w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(o).inflate(12)).stream().map(e -> e.getItem().toString()).sorted().distinct().toList());
        }, 14);
        photo("marteau_apres");
        dis(server, q -> {
            dresser.run();
            p.setShiftKeyDown(true);
            p.gameMode.destroyBlock(mur);
            ok(MarteauDore.avec(p, mur.offset(0, 0, 1), Direction.NORTH).isEmpty() && !w.getBlockState(mur.above()).isAir() && w.getBlockState(mur).isAir(), "sneaking: one block");
            p.setShiftKeyDown(false);
            // all twenty-five, on the ground
            Essais250.sol(16);
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 0.5, o.getY() - 1, o.getZ() + 2.5));
        }, 10);
        dis(server, q -> {
            BlockPos s = o.offset(0, -1, 2);
            p.gameMode.destroyBlock(s);
            int vide = 0;
            for (BlockPos b : BlockPos.betweenClosed(s.offset(-3, 0, -3), s.offset(3, 0, 3))) {
                vide += w.getBlockState(b).isAir() ? 1 : 0;
            }
            ok(vide == 25 && succes("cinq_par_cinq"), "in the floor: " + vide);
        }, 4);
    }

    // ------------------------------------------------------------------ the relics, the ring

    private static void reliques(MinecraftServer server) {
        for (Reliques.Peuple x : Reliques.Peuple.values()) {
            dis(server, q -> {
                main(i(x.id));
                clic(false);
                ok(p.getMainHandItem().isEmpty() && Reliques.porte(p, x) == 0, x.id + " worn at level " + Reliques.porte(p, x) + ": " + Poignet.tous(p));
            }, 14);
        }
        dis(server, q -> {
            log("places " + Poignet.tous(p));
            float a = p.getMaxHealth();
            double s = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            for (int k = 0; k < 40; k++) {
                Reliques.vivre(p, 20);
            }
            V[0] = a;
            V[1] = s;
            for (Reliques.Peuple x : Reliques.Peuple.values()) {
                log(x.id + ": " + Essais250.bulle(Poignet.porte(p, i(x.id).getItem())));
            }
        }, 30);
        dis(server, q -> {
            int n = Reliques.porte(p, Reliques.Peuple.VAL);
            ok(n == 4 && near(p.getMaxHealth(), V[0] + 8) && p.getAttributeValue(Attributes.MOVEMENT_SPEED) > V[1] * 1.07, "800 of experience: level " + n + ", health " + V[0] + " to " + p.getMaxHealth() + ", speed " + V[1] + " to " + p.getAttributeValue(Attributes.MOVEMENT_SPEED));
            for (int k = 0; k < 200; k++) {
                Reliques.vivre(p, 20);
            }
            L.clear();
            main(i("minecraft:diamond_sword"));
            LivingEntity e = husk(0, 3, 100000);
            double c = cent(e);
            ok(Reliques.porte(p, Reliques.Peuple.LEGION) == 10 && near(c, 130) && e.isOnFire() && succes("relique_val_max") && succes("relique_croissant_max") && succes("relique_legion_max"), String.format("level 10: a blow of 100 does %.1f, burns %s", c, e.isOnFire()));
        }, 30);
        // the Vale's rescue, a fall, a real kill on the spot (not on Behemoon: it teaches nothing)
        dis(server, q -> {
            p.setHealth(p.getMaxHealth() * 0.2F);
            V[2] = p.getHealth();
        }, 14);
        dis(server, q -> {
            ok(p.getHealth() > p.getMaxHealth() * 0.55, "the Vale's rescue: " + V[2] + " to " + p.getHealth() + " of " + p.getMaxHealth());
            p.setHealth(p.getMaxHealth());
            p.causeFallDamage(40, 1, p.damageSources().fall());
            ok(p.getHealth() == p.getMaxHealth(), "a fall of 40 blocks: " + (p.getMaxHealth() - p.getHealth()));
            int evites = 0;
            LivingEntity m = husk(5, 5, 100);
            p.setInvulnerable(false);
            for (int k = 0; k < 600; k++) {
                p.invulnerableTime = 0;
                p.setHealth(p.getMaxHealth());
                p.hurt(p.damageSources().mobAttack(m), 4);
                evites += p.getHealth() == p.getMaxHealth() ? 1 : 0;
            }
            ok(evites > 35 && evites < 90, "of 600 blows, " + evites + " dodged");
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            p.causeFallDamage(20, 1, p.damageSources().fall());
            ok(p.getHealth() == p.getMaxHealth(), "a fall of 20 blocks, truly: " + (p.getMaxHealth() - p.getHealth()));
            p.setInvulnerable(true);
            p.setHealth(p.getMaxHealth() / 2);
            float h = p.getHealth();
            husk(1, 4, 10).hurt(p.damageSources().playerAttack(p), 1000);
            ok(near(p.getHealth() - h, p.getMaxHealth() * 0.05), "a kill gives back " + (p.getHealth() - h) + " of " + p.getMaxHealth());
            ItemStack r = Poignet.porte(p, i("relique_val").getItem());
            Reliques.avec(r, 1);
            int a = Reliques.xp(r);
            husk(0, 4, 100).hurt(p.damageSources().playerAttack(p), 1000);
            ok(Reliques.xp(r) == a == (w.dimension() != dev.behemothmoon.world.Behemoon.LEVEL), "a kill in " + w.dimension().location() + ": " + a + " to " + Reliques.xp(r));
        }, 6);
        curios("reliques_curios");
        // the ring
        dis(server, q -> {
            for (String x : new String[]{"necklace", "belt", "ring"}) {
                Essais250.accessoire(x, ItemStack.EMPTY);
            }
        }, 24);
        dis(server, q -> {
            V[0] = p.getMaxHealth();
            main(i("anneau_coeur_noir"));
            log("the ring: " + Essais250.bulle(p.getMainHandItem()));
        }, 4);
        dis(server, q -> {
            clic(false);
            ok(Reliques.anneau(p) && p.getMainHandItem().isEmpty() && succes("anneau_porte"), "the ring is on: " + Poignet.tous(p));
        }, 24);
        dis(server, q -> {
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            log("of 200 of health, " + p.getMaxHealth());
            V[3] = p.getMaxHealth();
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            p.setHealth(20);
            float a = p.getHealth();
            main(i("minecraft:diamond_sword"));
            LivingEntity e = husk(0, 3, 100000);
            double c = cent(e);
            float b = p.getHealth();
            p.heal(2);
            ok(near(p.getMaxHealth(), 50) && near(V[3], 100) && near(c, 160) && b > a && near(p.getHealth() - b, 1), String.format("health %.0f to %.0f, a blow of 100 does %.0f, drinks %.1f, a healing of 2 gives %.1f", 100.0, p.getMaxHealth(), c, b - a, p.getHealth() - b));
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        }, 4);
        curios("anneau_curios");
        SkyShots.STEPS.add(mc -> 2);
        dis(server, q -> {
            main(new ItemStack(dev.behemothmoon.vesh.VeshRegistre.BRAISE.get(), 2));
            net.minecraftforge.common.ForgeHooks.onItemRightClick(p, InteractionHand.MAIN_HAND);
            boolean encore = Reliques.anneau(p);
            p.setShiftKeyDown(true);
            net.minecraftforge.common.ForgeHooks.onItemRightClick(p, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            ok(encore && !Reliques.anneau(p) && p.getMainHandItem().getCount() == 1 && p.getInventory().countItem(i("anneau_coeur_noir").getItem()) == 1, "an ember, sneaking: worn " + Reliques.anneau(p) + ", embers left " + p.getMainHandItem().getCount());
        }, 24);
        dis(server, q -> ok(near(p.getMaxHealth(), V[0]), "health back to " + p.getMaxHealth()), 4);
    }

    /** The Curios inventory; what can and cannot be taken from it by hand. */
    private static void curios(String nom) {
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
        photo(nom);
        SkyShots.STEPS.add(mc -> {
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s) {
                for (var k : s.getMenu().slots) {
                    String c = k.getClass().getSimpleName();
                    if (!k.getItem().isEmpty() && c.contains("Curio")) {
                        log(c + " " + k.getItem() + ": can be taken off " + k.mayPickup(mc.player));
                    }
                }
            }
            return 2;
        });
        Essais250.ferme();
    }

    // ------------------------------------------------------------------ the feast

    private static void festin(MinecraftServer server) {
        BlockPos at = o.offset(0, 0, 3);
        dis(server, q -> {
            Essais250.sol(16);
            Essais250.nu();
            w.setBlock(at, Blocks.STONE.defaultBlockState(), 3);
            w.setBlock(o.offset(0, 0, 1), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 3);
            p.getInventory().selected = 0;
            main(i("festin_des_trois_peuples"));
            log("in hand: " + Essais250.bulle(p.getMainHandItem()));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY() + 0.5, o.getZ() + 2.0), new Vec3(at.getX() + 0.5, at.getY() + 1.15, at.getZ() + 0.5));
            var r = p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false));
            ok(w.getBlockState(at.above()).is(Arsenal.FESTIN.get()) && w.getBlockState(at.above()).getValue(Festin.PARTS) == 6, "set down: " + r + " " + w.getBlockState(at.above()));
        }, 16);
        Essais250.hud(false);
        photo("festin_6");
        Essais250.hud(true);
        dis(server, q -> {
            float v = p.getMaxHealth();
            p.setHealth(v);
            p.getFoodData().setFoodLevel(3);
            p.gameMode.useItemOn(p, w, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.above()), Direction.UP, at.above(), false));
            var e = p.getEffect(Arsenal.EFFET_FESTIN.get());
            p.gameMode.useItemOn(p, w, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.above()), Direction.UP, at.above(), false));
            ok(e != null && e.getAmplifier() == 1 && near(p.getMaxHealth(), v * 1.2) && w.getBlockState(at.above()).getValue(Festin.PARTS) == 5 && p.getFoodData().getFoodLevel() > 15 && succes("festin"),
                    "alone: " + e + ", health " + v + " to " + p.getMaxHealth() + ", left " + w.getBlockState(at.above()).getValue(Festin.PARTS) + " after a second try, hunger " + p.getFoodData().getFoodLevel());
        }, 10);
        dis(server, q -> p.removeAllEffects(), 60);
        for (int n : new int[]{5, 4, 3, 2, 1, 0}) {
            dis(server, q -> w.setBlock(at.above(), w.getBlockState(at.above()).setValue(Festin.PARTS, n), 3), 6);
            Essais250.hud(false);
            photo("festin_" + n);
            Essais250.hud(true);
        }
        dis(server, q -> {
            for (String x : new String[]{"plat_val", "plat_croissant", "plat_legion"}) {
                ItemStack s = i(x);
                s.setCount(2);
                ItemStack r = s.finishUsingItem(w, p);
                log(x + ": left " + r + ", bowls " + p.getInventory().countItem(Items.BOWL) + ", " + Essais250.bulle(i(x)));
            }
            log("effects " + p.getActiveEffects().stream().map(e -> e.getEffect().getDescriptionId() + " " + e.getAmplifier()).toList());
            w.destroyBlock(at.above(), true, p);
            log("an empty table gives " + w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(4)).stream().map(e -> e.getItem().toString()).toList());
            p.removeAllEffects();
        }, 6);
    }

    // ------------------------------------------------------------------ the automaton

    private static void automate(MinecraftServer server) {
        Automate[] a = {null};
        BlockPos bas = o.offset(2, 0, 5);
        dis(server, q -> {
            Essais250.sol(24);
            Essais250.nu();
            w.setBlock(bas, dev.behemothmoon.registry.MoonSets.SELENITE_BLOCK.get().defaultBlockState(), 3);
            w.setBlock(bas.above(), dev.behemothmoon.registry.MoonSets.SELENITE_BLOCK.get().defaultBlockState(), 3);
            main(i("tete_selenienne"));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 1.8, o.getY() + 1.1, o.getZ() + 5));
        }, 10);
        dis(server, q -> {
            var r = p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bas.above()).add(0, 0.5, 0), Direction.UP, bas.above(), false));
            log("head set: " + r);
        }, 10);
        dis(server, q -> {
            var l = w.getEntitiesOfClass(Automate.class, new AABB(o).inflate(20));
            ok(l.size() == 1 && w.getBlockState(bas).isAir() && p.getUUID().equals(l.get(0).getOwnerUUID()) && succes("automate"), "built: " + l + " blocks gone " + w.getBlockState(bas).isAir());
            a[0] = l.isEmpty() ? null : l.get(0);
        }, 16);
        photo("automate_ne");
        dis(server, q -> {
            a[0].interact(p, InteractionHand.MAIN_HAND);
            SkyShots.look(server, a[0].position().add(0.6, 0, -2.1), a[0].position().add(0, 0.95, 0));
        }, 30);
        Essais250.hud(false);
        photo("automate_pres");
        Essais250.hud(true);
        dis(server, q -> {
            // it stays; five gems; a golem of selenite with a quarter of its life, an iron one, an enemy, a cow
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5), new Vec3(o.getX() + 1.8, o.getY() + 1.1, o.getZ() + 5));
            main(new ItemStack(i("selenite_gem").getItem(), 5));
            p.setShiftKeyDown(true);
            a[0].interact(p, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            ok(a[0].garde() && a[0].charge() == 5 * Automate.PAR_GEMME && p.getMainHandItem().isEmpty(), "it stays " + a[0].garde() + ", charge " + a[0].charge());
            L.clear();
            Mob g = (Mob) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("behemothmoon:golem_de_selenite")).create(w);
            g.moveTo(o.getX() - 1.5, o.getY(), o.getZ() + 9, 180, 0);
            g.setNoAi(true);
            w.addFreshEntity(g);
            g.setHealth(g.getMaxHealth() * 0.25F);
            L.add(g);
            V[0] = g.getHealth();
            LivingEntity z = Essais250.cible(6, 10, 40);
            z.setHealth(10);
            L.add(z);
        }, 50);
        Essais250.hud(false);
        for (int k = 0; k < 3; k++) {
            photo("automate_rayon_" + k);
            SkyShots.STEPS.add(mc -> 5);
        }
        Essais250.hud(true);
        dis(server, q -> {
            V[1] = L.get(0).getHealth();
            V[2] = w.getGameTime();
            V[3] = a[0].charge();
        }, 100);
        dis(server, q -> {
            double s = (w.getGameTime() - V[2]) / 20, v = (L.get(0).getHealth() - V[1]) / s;
            ok(L.get(0).getHealth() > V[0] + 50 && L.get(1).getHealth() <= 10 && a[0].charge() < V[3], String.format("the golem: %.0f, %.0f, now %.0f of %.0f (%.1f a second, its own mending in it), charge %.0f to %d; the husk %.0f", V[0], V[1], L.get(0).getHealth(), L.get(0).getMaxHealth(), v, V[3], a[0].charge(), L.get(1).getHealth()));
            L.get(0).setHealth(L.get(0).getMaxHealth() - 5);
            var f = EntityType.IRON_GOLEM.create(w);
            f.moveTo(o.getX() + 5.5, o.getY(), o.getZ() + 9, 180, 0);
            f.setNoAi(true);
            w.addFreshEntity(f);
            f.setHealth(40);
            L.add(f);
        }, 120);
        dis(server, q -> {
            ok(L.get(2).getHealth() == L.get(2).getMaxHealth() && succes("golem_repare"), "the iron golem: " + L.get(2).getHealth() + " of " + L.get(2).getMaxHealth());
            L.forEach(net.minecraft.world.entity.Entity::discard);
            a[0].charge(0);
            var f = EntityType.IRON_GOLEM.create(w);
            f.moveTo(o.getX() + 3.5, o.getY(), o.getZ() + 8, 180, 0);
            f.setNoAi(true);
            w.addFreshEntity(f);
            f.setHealth(20);
            L.clear();
            L.add(f);
        }, 100);
        dis(server, q -> {
            ok(L.get(0).getHealth() > 28 && L.get(0).getHealth() < 60, "without gems, five seconds: 20 to " + L.get(0).getHealth());
            L.forEach(net.minecraft.world.entity.Entity::discard);
            main(ItemStack.EMPTY);
            a[0].interact(p, InteractionHand.MAIN_HAND);
            V[4] = a[0].distanceTo(p);
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() - 12.5), new Vec3(o.getX() + 0.5, o.getY() + 1.2, o.getZ()));
        }, 90);
        dis(server, q -> {
            ok(!a[0].garde() && a[0].distanceTo(p) < 8, "it follows: " + a[0].distanceTo(p) + " blocks from him");
            a[0].charge(3 * Automate.PAR_GEMME);
            a[0].hurt(p.damageSources().generic(), 10000);
        }, 12);
        photo("automate_mort");
        dis(server, q -> {
        }, 20);
        dis(server, q -> log("it leaves " + w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(p.blockPosition()).inflate(16)).stream().map(e -> e.getItem().toString()).toList()), 4);
    }

    // ------------------------------------------------------------------ the backpack of Vesh (its own mod)

    private static void ouvrir() {
        SkyShots.keepScreen = true;
        p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static void sac(MinecraftServer server) {
        dis(server, q -> {
            Essais250.nu();
            main(i("behemoon_backpacks:heliorite_backpack"));
            ouvrir();
            var m = p.containerMenu;
            log("the heliorite one: " + m.getClass().getSimpleName() + ", " + m.slots.size() + " places in all");
            V[0] = m.slots.size();
            m.getSlot(0).set(new ItemStack(Items.DIAMOND, 64));
            m.getSlot(239).set(new ItemStack(Items.EMERALD, 7));
        }, 20);
        Essais250.ferme();
        dis(server, q -> {
            p.closeContainer();
            ItemStack e = i("braise_de_vesh"), h = i("heliorite");
            ItemStack v = Essais.craft(e, i("khar_zuul_heart"), e, h, p.getMainHandItem(), h, e, h, e);
            log("made: " + v + " " + Essais250.bulle(v));
            main(v);
        }, 10);
        dis(server, q -> {
            ouvrir();
            var m = p.containerMenu;
            ok(p.getMainHandItem().is(i("behemoon_backpacks:vesh_backpack").getItem()) && m.slots.size() == V[0] + 40 && m.getSlot(0).getItem().getCount() == 64 && m.getSlot(239).getItem().is(Items.EMERALD),
                    "the backpack of Vesh: " + m.slots.size() + " places in all, kept " + m.getSlot(0).getItem() + " and " + m.getSlot(239).getItem());
            m.getSlot(279).set(new ItemStack(Items.NETHER_STAR));
        }, 20);
        photo("sac");
        Essais250.ferme();
        dis(server, q -> {
            p.closeContainer();
            var a = server.getAdvancements().getAdvancement(new ResourceLocation("behemoon_backpacks", "vesh"));
            ok(a != null && p.getAdvancements().getOrStartProgress(a).isDone(), "its advancement");
            BlockPos at = o.offset(0, 0, 3);
            p.setShiftKeyDown(true);
            p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false));
            p.setShiftKeyDown(false);
            log("set down: " + w.getBlockState(at));
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 1), new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5));
        }, 14);
        photo("sac_pose");
    }

    // ------------------------------------------------------------------ the anvil, and death

    private static void sceau(MinecraftServer server) {
        dis(server, q -> {
            ItemStack s = i("khar_zuul_chestplate");
            s.setDamageValue(200);
            for (String x : new String[]{"khar_zuul_chestplate", "heliorite_pickaxe", "legion_dragon", "peuples_arc", "vesh_chestplate", "minecraft:diamond_sword", "heliorite"}) {
                var r = AnvilWork.compute(p, RegionAnvil.Kind.HELIORITE, AnvilWork.Mode.FORGE, i(x), i("sceau_eternel"), null);
                boolean oui = !x.startsWith("minecraft") && !x.equals("heliorite");
                ok(r.ok() == oui && (!oui || r.cost() == Alliages.PRIX_SCEAU), "seal on " + x + ": " + (r.ok() ? r.cost() + " levels" : r.error().getString()));
            }
            var r = AnvilWork.compute(p, RegionAnvil.Kind.SANGUINITE, AnvilWork.Mode.FUSION, s, i("sceau_eternel"), null);
            log("at another anvil: " + (r.ok() ? "FAIL taken" : r.error().getString()));
            r = AnvilWork.compute(p, RegionAnvil.Kind.HELIORITE, AnvilWork.Mode.FORGE, s, i("sceau_eternel"), null);
            ItemStack f = r.out();
            f.hurtAndBreak(5000, p, x -> {
            });
            ok(f.getDamageValue() == 0 && !f.isDamageableItem(), "sealed: wear " + f.getDamageValue() + " after 5,000 blows, " + Essais250.bulle(f));
            w.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(false, server);
            Essais250.nu();
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, f);
            p.getInventory().setItem(4, Alliages.sceller(i("peuples_lame")));
            p.getInventory().setItem(5, i("heliorite_sword"));
        }, 10);
        dis(server, q -> p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE), 20);
        SkyShots.STEPS.add(mc -> {
            mc.player.respawn();
            mc.setScreen(null);
            return 30;
        });
        dis(server, q -> {
            ItemStack c = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST), l = p.getInventory().getItem(4);
            ok(p.isAlive() && Alliages.scelle(c) && Alliages.scelle(l) && p.getInventory().getItem(5).isEmpty(), "after death: " + c + ", " + l + ", the plain sword " + p.getInventory().getItem(5));
        }, 10);
    }
}
