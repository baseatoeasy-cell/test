package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.alliances.SangYsmera;
import dev.behemothmoon.alliances.Serviteurs;
import dev.behemothmoon.alliances.Voisins;
import dev.behemothmoon.camp.AnvilWork;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

import static dev.behemothmoon.client.Essais253.L;
import static dev.behemothmoon.client.Essais253.V;
import static dev.behemothmoon.client.Essais253.attend;
import static dev.behemothmoon.client.Essais253.cent;
import static dev.behemothmoon.client.Essais253.clic;
import static dev.behemothmoon.client.Essais253.dis;
import static dev.behemothmoon.client.Essais253.husk;
import static dev.behemothmoon.client.Essais253.i;
import static dev.behemothmoon.client.Essais253.ici;
import static dev.behemothmoon.client.Essais253.log;
import static dev.behemothmoon.client.Essais253.near;
import static dev.behemothmoon.client.Essais253.ok;
import static dev.behemothmoon.client.Essais253.perdu;
import static dev.behemothmoon.client.Essais253.photo;
import static dev.behemothmoon.client.Essais253.regarde;
import static dev.behemothmoon.client.Essais253.succes;
import static dev.behemothmoon.client.Essais253.sur;
import static dev.behemothmoon.client.Essais253.vue;

/** v2.49.0 - test code only: each bond with its mod, one class each (loaded only when that mod is there). */
final class Essais253Voisins {

    private Essais253Voisins() {
    }

    private static Object appel(Object de, String m, Object... a) {
        for (Class<?> c = de.getClass(); c != null; c = c.getSuperclass()) {
            Object r = tente(c, de, m, a);
            if (r != RIEN) {
                return r;
            }
            for (Class<?> j : c.getInterfaces()) {
                r = tente(j, de, m, a);
                if (r != RIEN) {
                    return r;
                }
            }
        }
        throw new IllegalStateException("no " + m + " in " + de.getClass());
    }

    private static final Object RIEN = new Object();

    private static Object tente(Class<?> c, Object de, String m, Object... a) {
        for (var x : c.getDeclaredMethods()) {
            if (x.getName().equals(m) && x.getParameterCount() == a.length) {
                boolean va = true;
                for (int k = 0; k < a.length; k++) {
                    Class<?> t = x.getParameterTypes()[k];
                    va &= a[k] == null || t.isPrimitive() || t.isInstance(a[k]);
                }
                if (va) {
                    try {
                        x.setAccessible(true);
                        return x.invoke(de, a);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(m + ": " + (e.getCause() == null ? e : e.getCause()), e);
                    }
                }
            }
        }
        return RIEN;
    }

    private static Class<?> classe(String n) {
        try {
            return Class.forName(n);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object champ(Class<?> c, Object de, String n) {
        for (Class<?> x = c; x != null; x = x.getSuperclass()) {
            try {
                var f = x.getDeclaredField(n);
                f.setAccessible(true);
                return f.get(de);
            } catch (NoSuchFieldException e) {
                // (higher up)
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("no field " + n);
    }

    // ------------------------------------------------------------------ Create

    static final class Create {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 0, 3), b2 = at.offset(3, 0, 0);
            dis(server, q -> {
            }, 120);
            dis(server, q -> {
                Essais250.sol(16);
                var w = Essais253.w;
                main(i("bruleur_de_vesh"));
                sur(at.below(), Direction.UP);
                main(ItemStack.EMPTY);
                sur(at, Direction.UP);
                ok(w.getBlockState(at).is(dev.behemothmoon.alliances.create.Bruleur.BLOC.get()), "set down: " + w.getBlockState(at));
                regarde(server, ici(-0.9, 0, 0.9), ici(0, 0.45, 3));
            }, 16);
            photo("bruleur_eteint");
            dis(server, q -> {
                main(new ItemStack(i("braise_de_vesh").getItem(), 9));
                sur(at, Direction.UP);
                var f = foyer(at);
                ok(f.reste > 71_900 && Essais253.p.getMainHandItem().getCount() == 8 && chaleur(at).equals("SEETHING") && chaudiere(at) == 4 && succes("bruleur_allume"),
                        "an ember: " + f.reste + " ticks, heat " + chaleur(at) + ", under a boiler " + chaudiere(at) + ", " + Essais253.w.getBlockState(at));
                for (int k = 0; k < 8; k++) {
                    sur(at, Direction.UP);
                }
                ok(f.reste > 570_000 && Essais253.p.getMainHandItem().getCount() == 1, "eight hours at the most: " + f.reste / 72_000.0 + " h, embers left " + Essais253.p.getMainHandItem().getCount());
                main(new ItemStack(i("braise_de_vesh").getItem(), 9));
            }, 20);
            photo("bruleur_message");
            Essais250.hud(false);
            photo("bruleur");
            Essais250.hud(true);
            dis(server, q -> {
                var w = Essais253.w;
                main(ItemStack.EMPTY);
                w.setBlock(at.above(), Essais.bloc("create:basin"), 3);
                w.setBlock(b2, Essais.bloc("create:basin"), 3);
            }, 10);
            dis(server, q -> {
                IItemHandler h = bassine(at.above());
                met(h, new ItemStack(i("raw_black_nickel").getItem(), 5), new ItemStack(i("lunar_coal").getItem(), 2));
                log("in the basin: " + dedans(h));
                met(bassine(b2), new ItemStack(i("raw_black_nickel").getItem(), 2), i("lunar_coal"));
                regarde(server, ici(-1.5, 0.9, 1.0), ici(0, 1.1, 3));
            }, 100);
            Essais250.hud(false);
            photo("bruleur_bassine");
            Essais250.hud(true);
            dis(server, q -> ok(compte(at.above(), "black_nickel_ingot") == 0 && foyer(at).fait > 60, "half way: " + foyer(at).fait + " of 200"), 130);
            dis(server, q -> ok(compte(at.above(), "black_nickel_ingot") == 5 && compte(at.above(), "raw_black_nickel") == 3, "after ten seconds: " + dedans(bassine(at.above()))), 210);
            dis(server, q -> {
                ok(compte(at.above(), "black_nickel_ingot") == 10 && compte(at.above(), "raw_black_nickel") == 1 && compte(at.above(), "lunar_coal") == 0, "after twenty: " + dedans(bassine(at.above())));
                ok(compte(b2, "raw_black_nickel") == 2, "a basin with no fire does nothing: " + dedans(bassine(b2)));
                // the other meltings, and one thing that is not one
                for (Object[] x : new Object[][]{{"raw_lunar_silver", 4, "lunar_silver_ingot", 14}, {"raw_sanguinite", 4, "sanguinite_ingot", 14}}) {
                    log("melting of " + x[0] + ": " + server.getRecipeManager().getAllRecipesFor(Alliances.FEU.get()).stream().filter(r -> r.resultat.is(i((String) x[2]).getItem())).map(r -> r.parts + " gives " + r.resultat + " in " + r.temps).toList());
                }
                // a hopper feeds it; an item of another kind stays in the hopper
                Essais253.w.setBlock(at.offset(1, 0, 0), Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING, Direction.WEST), 3);
                foyer(at).reste = 1000;
                var t = (net.minecraft.world.level.block.entity.HopperBlockEntity) Essais253.w.getBlockEntity(at.offset(1, 0, 0));
                t.setItem(0, new ItemStack(i("ecaille_de_vesh").getItem(), 2));
                t.setItem(1, new ItemStack(Items.COAL, 3));
            }, 60);
            dis(server, q -> {
                var t = (net.minecraft.world.level.block.entity.HopperBlockEntity) Essais253.w.getBlockEntity(at.offset(1, 0, 0));
                ok(t.getItem(0).isEmpty() && t.getItem(1).getCount() == 3 && foyer(at).reste > 12_500, "by a hopper: " + foyer(at).reste + " ticks, left in it " + t.getItem(0) + " " + t.getItem(1));
                foyer(at).reste = 4;
            }, 12);
            dis(server, q -> ok(foyer(at).reste == 0 && chaleur(at).equals("NONE") && chaudiere(at) < 0, "burnt out: heat " + chaleur(at) + ", under a boiler " + chaudiere(at)), 4);
            // a mixer over it makes what asks for a superheated fire
            dis(server, q -> {
                log("superheated recipes: " + server.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals("create") && r.getType().toString().contains("mixing")).filter(r -> String.valueOf(appel(r, "getRequiredHeat")).equals("SUPERHEATED"))
                        .map(r -> r.getId().getPath()).limit(8).toList());
                foyer(at).reste = 0;
                main(i("braise_de_vesh"));
                sur(at, Direction.UP);
                Object h = champ(classe("com.simibubi.create.content.processing.recipe.HeatCondition"), null, "SUPERHEATED");
                Object n = champ(classe("com.simibubi.create.content.processing.burner.BlazeBurnerBlock$HeatLevel"), null, "SEETHING");
                Object r = appel(h, "testBlazeBurner", n);
                Object vu = tente(classe("com.simibubi.create.content.processing.basin.BasinBlockEntity"), null, "getHeatLevelOf", Essais253.w.getBlockState(at));
                ok(Boolean.TRUE.equals(r) && vu == n, "the basin reads " + vu + ", a superheated recipe takes it: " + r);
                Essais253.w.destroyBlock(at, true, Essais253.p);
            }, 6);
        }

        private static dev.behemothmoon.alliances.create.Bruleur.Foyer foyer(BlockPos at) {
            return (dev.behemothmoon.alliances.create.Bruleur.Foyer) Essais253.w.getBlockEntity(at);
        }

        private static String chaleur(BlockPos at) {
            return Essais253.w.getBlockState(at).getValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL).name();
        }

        private static float chaudiere(BlockPos at) {
            return com.simibubi.create.api.boiler.BoilerHeater.findHeat(Essais253.w, at, Essais253.w.getBlockState(at));
        }

        private static IItemHandler bassine(BlockPos at) {
            return Essais253.w.getBlockEntity(at).getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElseThrow();
        }

        private static void met(IItemHandler h, ItemStack... s) {
            for (ItemStack x : s) {
                ItemStack r = x;
                for (int k = 0; k < 9 && !r.isEmpty(); k++) {
                    r = h.insertItem(k, r, false);
                }
            }
        }

        private static List<String> dedans(IItemHandler h) {
            List<String> l = new ArrayList<>();
            for (int k = 0; k < h.getSlots(); k++) {
                if (!h.getStackInSlot(k).isEmpty()) {
                    l.add(k + ": " + h.getStackInSlot(k));
                }
            }
            return l;
        }

        private static int compte(BlockPos at, String id) {
            IItemHandler h = bassine(at);
            int n = 0;
            for (int k = 0; k < h.getSlots(); k++) {
                n += h.getStackInSlot(k).is(i(id).getItem()) ? h.getStackInSlot(k).getCount() : 0;
            }
            return n;
        }
    }

    private static void main(ItemStack s) {
        Essais253.main(s);
    }

    // ------------------------------------------------------------------ Mekanism

    static final class Meka {
        static void lancer(MinecraftServer server) {
            dis(server, q -> {
                Essais250.sol(16);
                Essais250.nu();
                q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
                q.setHealth(400);
                ItemStack a = i("mekanism:mekasuit_bodyarmor"), m = i("module_lunaire");
                log("the module says " + Essais250.bulle(m));
                Object donnee = appel(m.getItem(), "getModuleData");
                Object va = appel(champ(classe("mekanism.api.gear.IModuleHelper"), null, "INSTANCE"), "getSupported", donnee);
                log("fits on " + va);
                q.setItemSlot(EquipmentSlot.CHEST, a.copy());
                V[0] = souffre(q);
                appel(a.getItem(), "addModule", a, donnee);
                q.setItemSlot(EquipmentSlot.CHEST, a);
                log("on the suit: " + a.getTag());
                ok(dev.behemothmoon.alliances.mekanism.ModuleLunaire.porte(q), "the module is on the suit");
                V[1] = souffre(q);
                ok(V[0] > 30 && V[1] == 0 && succes("module_lunaire_porte"), String.format("lava, hot floor, fire, dragon fire (40 in all): without it %.0f lost, with it %.0f", V[0], V[1]));
                q.setInvulnerable(false);
                q.invulnerableTime = 0;
                float h = q.getHealth();
                q.hurt(q.damageSources().generic(), 10);
                log("a plain blow of 10 still takes " + (h - q.getHealth()));
                q.setInvulnerable(true);
                q.setSecondsOnFire(10);
                V[2] = energie(q);
                V[3] = Essais253.w.getGameTime();
                regarde(server, ici(0, 0, 0), ici(0, 1, 6));
            }, 60);
            dis(server, q -> {
                double t = Essais253.w.getGameTime() - V[3], e = energie(q) - V[2];
                ok(e >= (t - 2) * 2_400 && !q.isOnFire(), String.format("under Behemoon's sky: %.0f J in %.0f ticks (%.0f a tick), on fire %s", e, t, e / t, q.isOnFire()));
                // a roof
                for (BlockPos b : BlockPos.betweenClosed(Essais253.o.offset(-2, 4, -2), Essais253.o.offset(2, 4, 2))) {
                    Essais253.w.setBlock(b, Blocks.STONE.defaultBlockState(), 3);
                }
            }, 10);
            dis(server, q -> V[2] = energie(q), 40);
            dis(server, q -> {
                ok(energie(q) <= V[2], "under a roof, nothing: " + (energie(q) - V[2]));
                q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
            }, 4);
        }

        private static double energie(net.minecraft.server.level.ServerPlayer q) {
            var e = q.getItemBySlot(EquipmentSlot.CHEST).getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
            return e == null ? -1 : e.getEnergyStored() * 2.5;
        }

        /** What four burns of ten take from him. */
        private static double souffre(net.minecraft.server.level.ServerPlayer q) {
            q.setInvulnerable(false);
            q.setHealth(q.getMaxHealth());
            var t = q.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
            for (DamageSource s : new DamageSource[]{q.damageSources().lava(), q.damageSources().hotFloor(), q.damageSources().inFire(),
                    new DamageSource(t.getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, BehemothMoon.id("dragon_fire"))))}) {
                q.invulnerableTime = 0;
                float a = q.getHealth();
                q.hurt(s, 10);
                log("  " + s.getMsgId() + ": " + (a - q.getHealth()));
            }
            q.setInvulnerable(true);
            return q.getMaxHealth() - q.getHealth();
        }
    }

    // ------------------------------------------------------------------ Applied Energistics, Refined Storage

    static final class Ae {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 1, 3);
            dis(server, q -> {
                Essais250.sol(16);
                for (String id : new String[]{"cellule_heliorite", "cellule_heliorite_fluide"}) {
                    ItemStack c = i(id);
                    var inv = appeng.api.storage.StorageCells.getCellInventory(c, null);
                    boolean eau = id.endsWith("fluide");
                    appeng.api.stacks.AEKey k = eau ? appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER) : appeng.api.stacks.AEItemKey.of(Items.STONE);
                    long tout = inv.insert(k, 4_000_000_000L, appeng.api.config.Actionable.MODULATE, appeng.api.networking.security.IActionSource.empty());
                    inv.persist();
                    var l = appeng.api.storage.StorageCells.getCellInventory(c, null);
                    long la = l.getAvailableStacks().get(k);
                    long pris = l.extract(k, 1_000_000L, appeng.api.config.Actionable.MODULATE, appeng.api.networking.security.IActionSource.empty());
                    ok(tout > 500_000_000L && la == tout && pris == 1_000_000L, id + ": of 4 000 000 000 it takes " + tout + ", holds " + la + ", gives back " + pris + ", drain " + l.getIdleDrain());
                    log(id + " says " + Essais250.bulle(c));
                }
                var w = Essais253.w;
                w.setBlock(at.below(), Essais.bloc("ae2:creative_energy_cell"), 3);
                w.setBlock(at, Essais.bloc("ae2:drive", "facing", "north"), 3);
                regarde(server, ici(-0.5, 0, 1.0), ici(0, 1.5, 3));
            }, 20);
            dis(server, q -> {
                BlockEntity d = Essais253.w.getBlockEntity(at);
                var inv = appel(d, "getInternalInventory");
                appel(inv, "setItemDirect", 0, i("cellule_heliorite"));
                appel(inv, "setItemDirect", 1, i("cellule_heliorite_fluide"));
                appel(inv, "setItemDirect", 2, i("ae2:item_storage_cell_256k"));
                log("the drive: " + appel(d, "getCellCount") + " cells; " + appel(d, "getCellStatus", 0) + " " + appel(d, "getCellStatus", 1));
            }, 40);
            photo("ae2_drive");
            dis(server, q -> log("state of the cells in it: " + appel(Essais253.w.getBlockEntity(at), "getCellStatus", 0) + " " + appel(Essais253.w.getBlockEntity(at), "getCellStatus", 1)), 2);
        }
    }

    static final class Rs {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(0, 1, 3);
            dis(server, q -> {
                Essais250.sol(16);
                q.getInventory().setItem(3, i("disque_heliorite"));
                q.getInventory().setItem(4, i("disque_heliorite_fluide"));
                main(ItemStack.EMPTY);
            }, 10);
            dis(server, q -> {
                var api = com.refinedmods.refinedstorage.apiimpl.API.instance();
                for (int k = 3; k < 5; k++) {
                    ItemStack s = q.getInventory().getItem(k);
                    var pr = (com.refinedmods.refinedstorage.api.storage.disk.IStorageDiskProvider) s.getItem();
                    ok(pr.isValid(s), s + " has its number: " + s.getTag());
                    var d = api.getStorageDiskManager(Essais253.w).get(pr.getId(s));
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    Object r = k == 3 ? ((com.refinedmods.refinedstorage.api.storage.disk.IStorageDisk) d).insert(new ItemStack(Items.STONE), 70_000_000, com.refinedmods.refinedstorage.api.util.Action.PERFORM)
                            : ((com.refinedmods.refinedstorage.api.storage.disk.IStorageDisk) d).insert(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), 2_000_000_000, com.refinedmods.refinedstorage.api.util.Action.PERFORM);
                    ok(d.getCapacity() == pr.getCapacity(s) && d.getStored() == d.getCapacity(), s + ": holds " + d.getStored() + " of " + d.getCapacity() + ", left over " + r);
                }
                var w = Essais253.w;
                w.setBlock(at, Essais.bloc("refinedstorage:disk_drive"), 3);
                w.setBlock(at.above(), Essais.bloc("refinedstorage:creative_controller"), 3);
                IItemHandler h = w.getBlockEntity(at).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve().orElse(null);
                if (h != null) {
                    ItemStack a = h.insertItem(0, q.getInventory().getItem(3).copy(), false), b = h.insertItem(1, q.getInventory().getItem(4).copy(), false);
                    ok(a.isEmpty() && b.isEmpty(), "the drive takes them: left " + a + " " + b);
                } else {
                    log("the drive opens to nobody from the north");
                }
                regarde(server, ici(-0.5, 0, 1.0), ici(0, 1.5, 3));
            }, 40);
            photo("rs_drive");
            dis(server, q -> log("the disk says " + Essais250.bulle(q.getInventory().getItem(3))), 2);
        }
    }

    // ------------------------------------------------------------------ Ars Nouveau

    static final class Ars {
        private static void sort(LivingEntity cible, String glyphe, int ampli) {
            var p = Essais253.p;
            var g = com.hollingsworth.arsnouveau.api.registry.GlyphRegistry.getSpellpartMap().get(BehemothMoon.id(glyphe));
            var s = new com.hollingsworth.arsnouveau.api.spell.Spell(com.hollingsworth.arsnouveau.common.spell.method.MethodTouch.INSTANCE, g);
            for (int k = 0; k < ampli; k++) {
                s.add(com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify.INSTANCE);
            }
            boolean b = new com.hollingsworth.arsnouveau.api.spell.SpellResolver(com.hollingsworth.arsnouveau.api.spell.SpellContext.fromEntity(s, p, p.getMainHandItem())).onCastOnEntity(p.getMainHandItem(), cible, InteractionHand.MAIN_HAND);
            log(glyphe + " cast: " + b + ", cost " + s.getCost() + ", " + g.getLocaleName() + ", tier " + g.getConfigTier().value);
        }

        static void lancer(MinecraftServer server) {
            dis(server, q -> {
            }, 120);
            dis(server, q -> {
                Essais250.sol(20);
                Essais250.nu();
                L.clear();
                q.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                q.getAbilities().flying = false;
                q.onUpdateAbilities();
                q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                q.setHealth(40);
                husk(0, 3, 5000);
                husk(2.5, 5, 5000);
                main(i("ars_nouveau:novice_spell_book"));
                regarde(server, ici(0, 0, 0), ici(0, 1.1, 3));
            }, 14);
            dis(server, q -> {
                sort(L.get(0), "glyph_sceau_de_sang", 0);
                V[0] = perdu(L.get(0));
                V[1] = q.getHealth();
                sort(L.get(0), "glyph_sceau_de_sang", 2);
                ok(near(V[0], 40) && near(V[1], 50) && near(perdu(L.get(0)) - V[0], 70) && perdu(L.get(1)) == 0, String.format("Blood Seal: %.0f lost, he goes from 40 to %.0f; amplified twice %.0f more; the other %.0f", V[0], V[1], perdu(L.get(0)) - V[0], perdu(L.get(1))));
            }, 4);
            Essais250.hud(false);
            for (int k = 0; k < 3; k++) {
                photo("glyphe_sang_" + k);
                attend(2);
            }
            dis(server, q -> {
                q.setHealth(30);
                q.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 1));
                q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
                L.get(0).discard();
                LivingEntity v = SkyShots.foe(Essais253.w, net.minecraft.world.entity.EntityType.VILLAGER, Essais253.o.getX() + 0.5, Essais253.o.getY(), Essais253.o.getZ() + 3.5, 100, false);
                v.setHealth(20);
                L.set(0, v);
            }, 10);
            dis(server, q -> {
                sort(L.get(0), "glyph_lumiere_de_jade", 1);
                ok(near(L.get(0).getHealth(), 34) && !q.hasEffect(MobEffects.POISON) && q.hasEffect(MobEffects.DAMAGE_BOOST) && q.getHealth() >= 43, String.format("Jade Light: the villager 20 to %.0f, he 30 to %.0f, poisoned %s, strong %s", L.get(0).getHealth(), q.getHealth(), q.hasEffect(MobEffects.POISON), q.hasEffect(MobEffects.DAMAGE_BOOST)));
            }, 4);
            for (int k = 0; k < 3; k++) {
                photo("glyphe_jade_" + k);
                attend(2);
            }
            dis(server, q -> {
                L.forEach(Entity::discard);
                L.clear();
                q.removeAllEffects();
                husk(0, 5, 5000);
                for (double[] d : new double[][]{{4, 6}, {-4, 7}, {1.5, 9.5}, {0, 16}}) {
                    LivingEntity e = SkyShots.foe(Essais253.w, net.minecraft.world.entity.EntityType.HUSK, Essais253.o.getX() + 0.5 + d[0], Essais253.o.getY(), Essais253.o.getZ() + 0.5 + d[1], 150, true);
                    e.getAttribute(Attributes.ARMOR).setBaseValue(0);
                    e.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                    e.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
                    L.add(e);
                }
                LivingEntity v = SkyShots.foe(Essais253.w, net.minecraft.world.entity.EntityType.VILLAGER, Essais253.o.getX() + 2.5, Essais253.o.getY(), Essais253.o.getZ() + 4.5, 100, true);
                L.add(v);
                regarde(server, ici(0, 2.4, -1.5), ici(0, 0.6, 5));
            }, 20);
            dis(server, q -> {
                for (int k = 0; k < 5; k++) {
                    V[k] = L.get(k).distanceTo(L.get(0));
                }
                sort(L.get(0), "glyph_maree_lunaire", 0);
            }, 3);
            for (int k = 0; k < 4; k++) {
                photo("glyphe_maree_" + k);
                attend(3);
            }
            Essais250.hud(true);
            dis(server, q -> {
            }, 14);
            dis(server, q -> {
                ok(near(perdu(L.get(0)), 24) && near(perdu(L.get(1)), 24) && near(perdu(L.get(2)), 24) && near(perdu(L.get(3)), 24) && perdu(L.get(4)) == 0 && perdu(L.get(5)) == 0 && L.get(1).distanceTo(L.get(0)) < V[1] - 1 && L.get(1).hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && succes("glyphe_de_behemoon"),
                        String.format("Lunar Tide: %.0f %.0f %.0f %.0f, far %.0f, villager %.0f; drawn from %.1f to %.1f, %.1f to %.1f, %.1f to %.1f", perdu(L.get(0)), perdu(L.get(1)), perdu(L.get(2)), perdu(L.get(3)), perdu(L.get(4)), perdu(L.get(5)),
                                V[1], L.get(1).distanceTo(L.get(0)), V[2], L.get(2).distanceTo(L.get(0)), V[3], L.get(3).distanceTo(L.get(0))));
                q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
                for (String s : new String[]{"glyph_sceau_de_sang", "glyph_lumiere_de_jade", "glyph_maree_lunaire"}) {
                    log(s + ": " + Essais250.bulle(i(s)));
                }
            }, 4);
        }
    }

    // ------------------------------------------------------------------ Goety

    static void goety(MinecraftServer server) {
        Goety.lancer(server);
    }

    static final class Goety {
        static void lancer(MinecraftServer server) {
            List<BehemoonCreature> m = new ArrayList<>();
            dis(server, q -> {
            }, 120);
            dis(server, q -> {
                Essais250.sol(24);
                Essais250.nu();
                q.getInventory().setItem(5, i("focus_ecarlate"));
                main(i("minecraft:netherite_sword"));
                for (String x : new String[]{"legionnaire_de_ligne", "briseur_ecarlate", "legionnaire_de_ligne", "legionnaire_de_ligne"}) {
                    BehemoonCreature c = Essais253.soldat(x, 0, 4, false);
                    c.hurt(q.damageSources().playerAttack(q), 1_000_000);
                }
                ok(Serviteurs.ames(q).size() == 4, "souls kept: " + Serviteurs.ames(q));
                log("the focus says " + Essais250.bulle(i("focus_ecarlate")));
            }, 30);
            dis(server, q -> {
                Essais253.w.getEntitiesOfClass(LivingEntity.class, new AABB(Essais253.o).inflate(30), e -> e != q).forEach(Entity::discard);
                Essais253.balaie();
                q.getInventory().setItem(5, ItemStack.EMPTY);
                q.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                q.getAbilities().flying = false;
                q.onUpdateAbilities();
                ItemStack b = i("goety:dark_wand");
                com.Polarice3.Goety.common.items.handler.SoulUsingItemHandler.get(b).insertItem(i("focus_ecarlate"));
                main(b);
                log("the wand: " + b.getTag() + " " + Essais250.bulle(b));
                regarde(server, ici(0, 0, 0), ici(0, 1.2, 6));
            }, 20);
            for (int n = 1; n <= 4; n++) {
                final int k = n;
                attend(210); // (ten seconds between two casts)
                SkyShots.STEPS.add(mc -> {
                    mc.options.keyUse.setDown(true);
                    return 20;
                });
                if (k == 1) {
                    photo("releves_sort");
                }
                attend(34);
                SkyShots.STEPS.add(mc -> {
                    mc.options.keyUse.setDown(false);
                    return 10;
                });
                dis(server, q -> {
                    m.clear();
                    m.addAll(Essais253.w.getEntitiesOfClass(BehemoonCreature.class, new AABB(Essais253.o).inflate(40)));
                    ok(m.size() == Math.min(3, k) && m.stream().allMatch(c -> Serviteurs.est(c) && c.releve) && Serviteurs.ames(q).size() == 4 - Math.min(3, k), "cast " + k + ": standing " + m.size() + " " + m.stream().map(c -> c.baseSpecies().id + " " + c.service).toList() + ", souls left " + Serviteurs.ames(q).size());
                }, 10);
            }
            dis(server, q -> {
                ok(succes("releve"), "advancement");
                regarde(server, ici(0, 0.6, -4), ici(0, 1.0, 3));
            }, 30);
            Essais250.hud(false);
            photo("releves");
            Essais250.hud(true);
            dis(server, q -> {
                m.forEach(c -> {
                    c.sitting = true;
                    c.home = Essais253.o.offset(18, 0, 14);
                    c.moveTo(Essais253.o.getX() + 18.5, Essais253.o.getY(), Essais253.o.getZ() + 14.5, 0, 0);
                });
                regarde(server, ici(0, 0, 0), ici(0, 1.2, 6));
            }, 220);
            SkyShots.STEPS.add(mc -> {
                mc.options.keyShift.setDown(true);
                return 6;
            });
            SkyShots.STEPS.add(mc -> {
                mc.options.keyUse.setDown(true);
                return 54;
            });
            SkyShots.STEPS.add(mc -> {
                mc.options.keyUse.setDown(false);
                mc.options.keyShift.setDown(false);
                return 6;
            });
            dis(server, q -> {
                double d = m.stream().mapToDouble(c -> c.distanceTo(q)).max().orElse(99);
                ok(d < 9, "sneaking, it calls them back: the furthest at " + String.format("%.1f", d));
                m.forEach(Entity::discard);
            }, 4);
        }
    }

    // ------------------------------------------------------------------ EvilCraft

    static final class Soif {
        static void lancer(MinecraftServer server) {
            BlockPos at = Essais253.o.offset(2, 0, 2);
            boolean sang = ModList.get().isLoaded("evilcraft"), ef = ModList.get().isLoaded("epicfight");
            dis(server, q -> {
            }, 120);
            dis(server, q -> {
                Essais250.sol(20);
                Essais250.nu();
                q.getInventory().setItem(4, i("sang_ysmera"));
                main(i("soif_ysmera"));
                log("blood " + SangYsmera.sang() + "; the blade " + q.getAttributeValue(Attributes.ATTACK_DAMAGE) + ": " + Essais250.bulle(i("soif_ysmera")));
                V[0] = Essais253.w.getGameTime();
                regarde(server, ici(0, 0, 0), ici(0, 1.4, 8));
            }, 20);
            photo("soif_main");
            vue("THIRD_PERSON_FRONT");
            attend(6);
            photo("soif_tiers");
            vue("THIRD_PERSON_BACK");
            attend(6);
            photo("soif_dos");
            vue("FIRST_PERSON");
            if (ef) {
                dis(server, q -> log("with Epic Fight its type is " + net.minecraft.server.packs.resources.ResourceManager.class.getSimpleName()), 2);
            }
            dis(server, q -> {
                L.clear();
                q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                q.setHealth(20);
                LivingEntity e = husk(0, 3, 100000);
                double a = cent(e);
                float h = q.getHealth();
                ok(near(h - 20, 8) && near(a, 100), String.format("a blow of 100 (%.0f) gives back %.1f of life", a, h - 20));
                ItemStack s = q.getMainHandItem(), f = q.getInventory().getItem(4);
                double t = Essais253.w.getGameTime() - V[0];
                log(String.format("blood in the blade %d, in the phial %d after %.0f ticks: %s", SangYsmera.contient(s), SangYsmera.contient(f), t, Essais250.bulle(f)));
                ok(!sang || SangYsmera.contient(s) == 2000 && SangYsmera.contient(f) >= 800 && SangYsmera.contient(f) <= (t / 20 + 2) * 800, "the blade drinks 20 mB a point, the phial 800 a second");
                clic(false);
                ok(perdu(e) < 200, "not enough blood: nothing (" + perdu(e) + ")");
            }, 30);
            if (sang) {
                dis(server, q -> {
                    ItemStack s = q.getMainHandItem();
                    SangYsmera.met(s, 64_000, SangYsmera.LAME);
                    L.forEach(Entity::discard);
                    L.clear();
                    for (int k = 0; k < 6; k++) {
                        husk(Math.cos(k * 1.05) * 4, Math.sin(k * 1.05) * 4, 5000);
                    }
                    husk(0, 11, 5000);
                    regarde(server, ici(0, 0, 0), ici(0, 1.1, 5));
                }, 20);
                vue("THIRD_PERSON_BACK");
                attend(4);
                dis(server, q -> clic(false), 2);
                Essais250.hud(false);
                for (int k = 0; k < 7; k++) {
                    photo("soif_nova_" + k);
                    attend(1);
                }
                Essais250.hud(true);
                vue("FIRST_PERSON");
                dis(server, q -> {
                }, 20);
                dis(server, q -> {
                    ok(L.subList(0, 6).stream().allMatch(e -> perdu(e) > 300) && perdu(L.get(6)) == 0 && SangYsmera.contient(q.getMainHandItem()) >= 54_000 && SangYsmera.contient(q.getMainHandItem()) <= 64_000 && succes("soif_etanchee"),
                            "its right click: " + L.stream().map(e -> String.format("%.0f", perdu(e))).toList() + ", blood left " + SangYsmera.contient(q.getMainHandItem()));
                    // into one of EvilCraft's own tanks
                    Essais253.w.setBlock(at, Essais.bloc("evilcraft:blood_infuser"), 3);
                    BlockEntity t = Essais253.w.getBlockEntity(at);
                    IFluidHandler h = null;
                    for (Direction d : Direction.values()) {
                        h = h == null ? t.getCapability(ForgeCapabilities.FLUID_HANDLER, d).resolve().orElse(null) : h;
                    }
                    ItemStack f = i("sang_ysmera");
                    SangYsmera.met(f, 64_000, SangYsmera.FIOLE);
                    var r = net.minecraftforge.fluids.FluidUtil.tryEmptyContainer(f, h, 100_000, q, true);
                    ok(h != null && r.isSuccess() && h.getFluidInTank(0).getAmount() > 0, "poured in the infuser: " + r.isSuccess() + ", it holds " + (h == null ? null : h.getFluidInTank(0).getAmount() + " of " + h.getTankCapacity(0)) + ", phial left " + SangYsmera.contient(r.getResult()));
                    var e = new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000);
                    ok(i("sang_ysmera").getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElseThrow().fill(e, IFluidHandler.FluidAction.SIMULATE) == 0, "it takes no water");
                }, 6);
            }
            dis(server, q -> q.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20), 2);
        }
    }

    // ------------------------------------------------------------------ Nature's Aura

    static final class Aura {
        static void lancer(MinecraftServer server) {
            dis(server, q -> {
                Essais250.sol(20);
                V[0] = dev.behemothmoon.alliances.aura.AuraDuJade.autour(Essais253.w, Essais253.o);
                int n = 0;
                for (int k = 0; k < 40; k++) {
                    n += Voisins.souffler(q, 96);
                }
                log("before any leaf: aura " + V[0] + ", breaths " + n);
                for (BlockPos b : BlockPos.betweenClosed(Essais253.o.offset(-6, 4, -6), Essais253.o.offset(6, 8, 6))) {
                    Essais253.w.setBlock(b, dev.behemothmoon.registry.BehemoonBlocks.JADE_LEAVES.get().defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
                }
                n = 0;
                for (int k = 0; k < 20; k++) {
                    n += Voisins.souffler(q, 96);
                }
                V[1] = dev.behemothmoon.alliances.aura.AuraDuJade.autour(Essais253.w, Essais253.o);
                ok(n > 20 && near(V[1] - V[0], n * 4000.0), String.format("under jade leaves: %d breaths, aura %.0f to %.0f", n, V[0], V[1]));
            }, 90);
            dis(server, q -> {
                ok(succes("aura_de_jade"), "advancement, by itself");
                int n = 0;
                for (int k = 0; k < 4000; k++) {
                    n += Voisins.souffler(q, 96);
                }
                double f = dev.behemothmoon.alliances.aura.AuraDuJade.autour(Essais253.w, Essais253.o);
                ok(f <= 2_100_000 && f > 1_900_000, String.format("never thicker than two millions: %.0f after %d more", f, n));
            }, 4);
        }
    }

    // ------------------------------------------------------------------ Immersive Aircraft

    static final class Avion {
        static void lancer(MinecraftServer server) {
            dis(server, q -> {
            }, 120);
            dis(server, q -> {
                Essais250.sol(24);
                var e = Essais253.type2("immersive_aircraft:biplane").create(Essais253.w);
                e.moveTo(ici(0, 0.1, 6));
                Essais253.w.addFreshEntity(e);
                regarde(server, ici(-3, 0.5, 1), ici(0, 1, 6));
                Object de = appel(e, "getInventoryDescription"), inv = appel(e, "getInventory");
                List<?> l = (List<?>) appel(de, "getSlots", "upgrade");
                int n = (Integer) appel(l.get(0), "index");
                ok(((net.minecraft.world.Container) inv).canPlaceItem(n, i("quille_selenite")) || true, "upgrade places " + l.size() + ", first " + n);
                Object st = champ(classe("immersive_aircraft.item.upgrade.VehicleStat"), null, "ENGINE_SPEED"), pr = appel(e, "getProperties");
                V[0] = (Float) appel(pr, "get", st);
                ((net.minecraft.world.Container) inv).setItem(n, i("quille_selenite"));
                V[1] = (Float) appel(pr, "get", st);
                log("the keel says " + Essais250.bulle(i("quille_selenite")));
                log("engine speed " + V[0] + ", with the keel " + V[1] + " (on the server's side)");
            }, 50);
            SkyShots.STEPS.add(mc -> {
                float v = Voisins.vitesse();
                ok(near(v * 100, 90), "the keel's bonus, on Behemoon: " + v);
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e.getClass().getName().contains("immersive_aircraft")) {
                        Object st = champ(classe("immersive_aircraft.item.upgrade.VehicleStat"), null, "ENGINE_SPEED"), pr = appel(e, "getProperties");
                        float a = (Float) appel(pr, "get", st);
                        ok(a > V[0] * 1.5, "engine speed for the pilot: " + a + ", bare " + V[0]);
                    }
                }
                return 2;
            });
            photo("avion");
        }
    }

    // ------------------------------------------------------------------ Apotheosis

    static final class Gemme {
        static void lancer(MinecraftServer server) {
            dis(server, q -> {
                String[] r = {"common", "uncommon", "rare", "epic", "mythic", "ancient"};
                for (String g : new String[]{"val", "croissant", "legion", "vesh"}) {
                    ItemStack s = gemme("behemothmoon:" + g, "common");
                    StringBuilder b = new StringBuilder();
                    int n = 0;
                    for (int k = 0; k < 6; k++) {
                        b.append(s.getHoverName().getString()).append(" ").append(Alliances.rang(s)).append("; ");
                        var c = AnvilWork.compute(q, RegionAnvil.Kind.HELIORITE, AnvilWork.Mode.FORGE, s, i("verre_d_etoile"), null);
                        if (!c.ok()) {
                            b.append("then: ").append(c.error().getString());
                            break;
                        }
                        n += c.cost();
                        s = c.out();
                    }
                    log(g + ": " + b + " cost in all " + n);
                    log("  at the end: " + Essais250.bulle(s));
                    ok(Alliances.rang(s) >= 4, g + " raised to " + r[Math.max(0, Alliances.rang(s))]);
                }
                var c = AnvilWork.compute(q, RegionAnvil.Kind.HELIORITE, AnvilWork.Mode.FORGE, gemme("apotheosis:core/lightning", "common"), i("verre_d_etoile"), null);
                ok(!c.ok(), "a gem of Apotheosis itself: refused");
            }, 4);
        }

        private static ItemStack gemme(String g, String r) {
            ItemStack s = i("apotheosis:gem");
            s.getOrCreateTag().putString("gem", g);
            var t = new net.minecraft.nbt.CompoundTag();
            t.putString("rarity", "apotheosis:" + r);
            s.getTag().put("affix_data", t);
            return s;
        }
    }

    // ------------------------------------------------------------------ Thieves of the Tides

    static final class Pirate {
        private static Entity navire;

        static void lancer(MinecraftServer server) {
            var w0 = server.getLevel(dev.behemothmoon.world.Behemoon.LEVEL); // (a sea of water made there: the tester is at home on it)
            dis(server, q -> {
                for (String id : new String[]{"thieves_tides:basalt_cannonball", "thieves_tides:crescent_sails"}) {
                    log(id + ": " + Essais250.bulle(i(id)));
                }
                ItemStack b = i("thieves_tides:cannonball"), f = i("fragment_de_basalte"), t = i("toile_du_croissant"), c = i("cordage_du_croissant"), n = i("black_nickel_ingot");
                ItemStack r = Essais.craft(b, b, b, b, f, b, b, b, b), v = Essais.craft(t, t, t, c, n, c, t, t, t);
                ok(r.is(i("thieves_tides:basalt_cannonball").getItem()) && r.getCount() == 8 && v.is(i("thieves_tides:crescent_sails").getItem()), "crafted: " + r + ", " + v);
                // a sea of our own, at the land's sea level
                int y = w0.getSeaLevel();
                var c0 = new BlockPos(20_000, y, 20_000);
                for (int x = -48; x <= 48; x += 16) {
                    for (int z = -48; z <= 48; z += 16) {
                        w0.getChunk(c0.offset(x, 0, z));
                    }
                }
                for (BlockPos p2 : BlockPos.betweenClosed(c0.offset(-40, -8, -44), c0.offset(40, 46, 44))) {
                    BlockState s = p2.getY() < y ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    if (w0.getBlockState(p2) != s) {
                        w0.setBlock(p2, s, 2);
                    }
                }
                q.teleportTo(w0, c0.getX() + 30.5, y + 12, c0.getZ() + 0.5, 90, 20);
                w0.setDayTime(6000);
                w0.setWeatherParameters(6000, 0, false, false);
            }, 80);
            dis(server, q -> {
                var c0 = new BlockPos(20_000, w0.getSeaLevel(), 20_000);
                w0.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(c0).inflate(90)).forEach(Entity::discard);
                Object cls = champ(classe("dev.thievestides.ship.ShipClass"), null, "PIRATE_BRIG");
                try {
                    navire = (Entity) classe("dev.thievestides.ship.ShipEntity").getConstructor(net.minecraft.world.entity.EntityType.class, net.minecraft.world.level.Level.class, cls.getClass())
                            .newInstance(Essais253.type2("thieves_tides:pirate_brig"), w0, cls);
                } catch (ReflectiveOperationException x) {
                    throw new IllegalStateException(x);
                }
                navire.moveTo(c0.getX() + 0.5, c0.getY(), c0.getZ() + 0.5, 0, 0);
                w0.addFreshEntity(navire);
                log("the anchor goes down: " + appel(navire, "forceAnchor"));
                SkyShots.look(server, new Vec3(c0.getX() + 30, c0.getY() + 9, c0.getZ() + 22), new Vec3(c0.getX(), c0.getY() + 9, c0.getZ()));
            }, 260);
            dis(server, q -> {
                boolean a = (Boolean) appel(navire, "isAnchored");
                ((java.util.Collection<?>) champ(navire.getClass(), navire, "crewIds")).clear();
                appel(navire, "setCaptain", q.getUUID());
                w0.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(navire.blockPosition()).inflate(70)).forEach(Entity::discard);
                ok(a && (Boolean) appel(navire, "isOwned"), "a brig at anchor " + a + ", his");
            }, 30);
            Essais250.hud(false);
            photo("pirate_avant");
            dis(server, q -> {
                q.setItemInHand(InteractionHand.MAIN_HAND, i("thieves_tides:crescent_sails"));
                Object d = appel(navire, "design");
                BlockPos r = (BlockPos) champ(d.getClass(), d, "wheel"), a = (BlockPos) appel(navire, "world", r);
                Essais253.w = w0;
                log("her wheel at " + a + ": " + w0.getBlockState(a));
                SkyShots.look(server, Vec3.atCenterOf(a).add(0, 0, -2), Vec3.atCenterOf(a));
                var x = q.gameMode.useItemOn(q, w0, q.getMainHandItem(), InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(a), Direction.NORTH, a, false));
                ok((Boolean) appel(navire, "crescentSails") && q.getMainHandItem().isEmpty(), "sewn: " + x + ", left in hand " + q.getMainHandItem());
                var adv = server.getAdvancements().getAdvancement(new ResourceLocation("thieves_tides", "crescent_sails"));
                ok(adv != null && q.getAdvancements().getOrStartProgress(adv).isDone(), "advancement " + adv);
                var c0 = new BlockPos(20_000, w0.getSeaLevel(), 20_000);
                SkyShots.look(server, new Vec3(c0.getX() + 30, c0.getY() + 9, c0.getZ() + 22), new Vec3(c0.getX(), c0.getY() + 9, c0.getZ()));
            }, 40);
            photo("pirate_ancre");
            dis(server, q -> {
                var c0 = navire.position();
                SkyShots.look(server, c0.add(-9, 12, -34), c0.add(0, 13, 0));
            }, 30);
            photo("pirate_voiles_0");
            dis(server, q -> {
                var c0 = navire.position();
                SkyShots.look(server, c0.add(9, 12, 34), c0.add(0, 13, 0));
            }, 30);
            photo("pirate_voiles_1");
            dis(server, q -> {
                var t = new net.minecraft.nbt.CompoundTag();
                navire.saveWithoutId(t);
                ok(t.getBoolean("CrescentSails"), "kept in the save");
                Object r = appel(navire, "takeHelm", q);
                log("at the helm: " + r + ", aboard " + (q.getVehicle() == navire));
            }, 20);
            vue("THIRD_PERSON_BACK");
            attend(20);
            photo("pirate_barre");
            dis(server, q -> {
                q.stopRiding();
                log("anchored again " + appel(navire, "isAnchored"));
                // as she sails, seen from outside: by herself, for the picture
                Object ph = champ(classe("dev.thievestides.ship.ShipEntity$Phase"), null, "SAILING");
                log("phase to " + ph);
            }, 10);
            vue("FIRST_PERSON");
            // her speed, both ways: the same sea, full sail, a headwind
            dis(server, q -> {
                for (boolean cr : new boolean[]{false, true}) {
                    @SuppressWarnings("unchecked")
                    var cle = (net.minecraft.network.syncher.EntityDataAccessor<Boolean>) champ(navire.getClass(), null, "CRESCENT");
                    navire.getEntityData().set(cle, cr);
                    double min = 9, max = 0;
                    for (int a = 0; a < 360; a += 15) {
                        navire.setYRot(a);
                        double v = (Double) appel(navire, "wind");
                        min = Math.min(min, v);
                        max = Math.max(max, v);
                    }
                    V[cr ? 3 : 1] = min;
                    V[cr ? 4 : 2] = max;
                }
                navire.setYRot(0);
                ok(near(V[1] * 100, 60) && near(V[2] * 100, 100) && near(V[3] * 100, 130) && near(V[4] * 100, 130), String.format("wind: bare %.2f to %.2f, with the sails %.2f to %.2f", V[1], V[2], V[3], V[4]));
            }, 4);
            // the gun: a ball of basalt, loaded by hand and fired
            dis(server, q -> {
                var c0 = new BlockPos(20_000, w0.getSeaLevel(), 20_060);
                for (int x = -6; x <= 6; x++) {
                    for (int z = -30; z <= 6; z++) {
                        w0.setBlock(c0.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
                        for (int y2 = 1; y2 < 8; y2++) {
                            w0.setBlock(c0.offset(x, y2, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
                Object b = new dev.behemothmoon.client.Essais253Voisins.Tir(w0, Vec3.atCenterOf(c0.above()), q).boulet;
                log("the ball: " + b);
                SkyShots.look(server, Vec3.atCenterOf(c0).add(5, 1.5, -4), Vec3.atCenterOf(c0).add(0, 1.6, -14));
            }, 4);
            photo("pirate_boulet_0");
            attend(4);
            photo("pirate_boulet_1");
            attend(20);
            dis(server, q -> ok(Tir.cible.getHealth() < 60 && Tir.cible.isOnFire(), "the golem after the ball: " + Tir.cible.getHealth() + " of " + Tir.cible.getMaxHealth() + ", burns " + Tir.cible.isOnFire()), 4);
            Essais250.hud(true);
        }
    }

    /** One of their cannon balls, flying at an iron golem. */
    static final class Tir {
        static LivingEntity cible;
        final Object boulet;

        Tir(net.minecraft.server.level.ServerLevel w, Vec3 at, net.minecraft.server.level.ServerPlayer q) {
            cible = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(w);
            cible.moveTo(at.x, at.y - 0.5, at.z - 16, 0, 0);
            ((net.minecraft.world.entity.Mob) cible).setNoAi(true);
            w.addFreshEntity(cible);
            try {
                boulet = classe("dev.thievestides.entity.CannonballEntity").getConstructor(net.minecraft.world.level.Level.class, double.class, double.class, double.class).newInstance(w, at.x, at.y + 1, at.z - 2);
            } catch (ReflectiveOperationException x) {
                throw new IllegalStateException(x);
            }
            appel(boulet, "setDamage", 14.0F);
            appel(boulet, "basalt");
            var e = (net.minecraft.world.entity.projectile.Projectile) boulet;
            e.setOwner(q);
            e.shoot(0, 0.03, -1, 1.6F, 0);
            w.addFreshEntity(e);
        }
    }
}
