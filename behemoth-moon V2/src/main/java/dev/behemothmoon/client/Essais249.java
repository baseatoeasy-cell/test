package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.fusion.Faille;
import dev.behemothmoon.fusion.Failles;
import dev.behemothmoon.fusion.Foyer;
import dev.behemothmoon.fusion.Greffes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** v2.45.0 - test code only: the hearth with real machines, the grafts on five weapons, the prism's words, the rifts fought to the end, every new advancement, JEI's pages. */
final class Essais249 {

    private static ServerLevel w;
    private static ServerPlayer p;
    private static BlockPos o;
    private static Faille faille;
    private static final Map<String, Integer> VUS = new TreeMap<>();

    private Essais249() {
    }

    private static void log(String s) {
        SkyShots.log("q249 " + s);
    }

    private static void ok(boolean b, String s) {
        log((b ? "PASS " : "FAIL ") + s);
    }

    private static void hud(boolean montre) {
        SkyShots.STEPS.add(mc -> {
            mc.options.hideGui = !montre;
            mc.gui.getChat().clearMessages(true);
            mc.getToasts().clear();
            return 3;
        });
    }

    private static void photo(String n) {
        SkyShots.STEPS.add(mc -> {
            mc.getToasts().clear();
            return SkyShots.shot(mc, "scarlet_q249_" + n);
        });
    }

    private static void sol(int r) {
        for (BlockPos b : BlockPos.betweenClosed(o.offset(-r, -3, -r), o.offset(r, 14, r + 10))) {
            w.setBlock(b, b.getY() < o.getY() ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(120)).forEach(Entity::discard);
        w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(120)).forEach(Entity::discard);
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
            o = new BlockPos(x, y, z);
            SkyShots.survive239(p);
            p.getInventory().clearContent();
            p.setExperienceLevels(300);
            w.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
            sol(26);
            SkyShots.look(server, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 0.5, y + 1, z + 6));
        }, 40);
        if (part.contains("foyer") || part.equals("q249a")) {
            foyer(server);
        }
        if (part.contains("greffons") || part.equals("q249a")) {
            greffons(server);
        }
        if (part.contains("failles") || part.equals("q249a")) {
            failles(server);
        }
        if (part.contains("succes") || part.equals("q249a")) {
            succes(server);
        }
        if (part.contains("jei")) {
            jei(server);
        }
        if (part.contains("graines")) {
            graines(server);
        }
    }

    // ------------------------------------------------------------------ the hearth

    private static long fe(BlockPos at, Direction d) {
        var b = w.getBlockEntity(at);
        return b == null ? -1 : b.getCapability(ForgeCapabilities.ENERGY, d).map(e -> (long) e.getEnergyStored()).orElse(-1L);
    }

    private static void foyer(MinecraftServer server) {
        BlockPos[] at = new BlockPos[1];
        long[] avant = new long[3];
        SkyShots.say239(server, q -> {
            at[0] = o.offset(0, 0, 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("foyer_de_vesh"));
            var r = p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at[0].below()).add(0, 0.5, 0), Direction.UP, at[0].below(), false));
            ok(w.getBlockState(at[0]).is(dev.behemothmoon.fusion.Fusions.FOYER.get()), "set down by hand: " + r + " " + w.getBlockState(at[0]));
            if (ModList.get().isLoaded("mekanism")) {
                w.setBlock(at[0].east(), Essais.bloc("mekanism:ultimate_energy_cube"), 3);
            }
            if (ModList.get().isLoaded("ae2")) {
                w.setBlock(at[0].west(), Essais.bloc("ae2:energy_acceptor"), 3);
                w.setBlock(at[0].west(2), Essais.bloc("ae2:dense_energy_cell"), 3);
            }
        }, 30);
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = true;
            return 2;
        });
        SkyShots.say239(server, q -> {
            log("before: cube " + fe(at[0].east(), Direction.WEST) + ", lit " + w.getBlockState(at[0]).getValue(BlockStateProperties.LIT));
            var r = w.getBlockState(at[0]).use(w, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at[0]), Direction.NORTH, at[0], false));
            ok(p.containerMenu instanceof Foyer.Menu, "opened by hand: " + r + " " + p.containerMenu.getClass().getSimpleName());
            p.getInventory().setItem(9, Essais.it("braise_de_vesh", 3));
            p.getInventory().setItem(10, Essais.it("minecraft:coal", 3));
        }, 10);
        SkyShots.say239(server, q -> {
            AbstractContainerMenu m = p.containerMenu;
            int braise = -1, charbon = -1;
            for (int i = 0; i < m.slots.size(); i++) {
                if (m.getSlot(i).container == p.getInventory()) {
                    braise = m.getSlot(i).getContainerSlot() == 9 ? i : braise;
                    charbon = m.getSlot(i).getContainerSlot() == 10 ? i : charbon;
                }
            }
            m.clicked(charbon, 0, ClickType.QUICK_MOVE, p);
            ok(p.getInventory().getItem(10).getCount() == 3, "ordinary coal is refused");
            m.clicked(braise, 0, ClickType.QUICK_MOVE, p);
            m.broadcastChanges();
            log("shift-click: fuel " + m.getSlot(0).getItem() + ", left in the bag " + p.getInventory().getItem(9));
            avant[0] = fe(at[0].east(), Direction.WEST);
        }, 40);
        photo("foyer_ecran");
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = false;
            mc.setScreen(null);
            mc.player.closeContainer();
            return 4;
        });
        SkyShots.say239(server, q -> {
            long n = fe(at[0].east(), Direction.WEST);
            boolean lit = w.getBlockState(at[0]).getValue(BlockStateProperties.LIT);
            log("burning: lit " + lit + ", light " + w.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at[0].above()) + ", cube " + avant[0] + " -> " + n);
            ok(lit, "it burns");
            if (n >= 0) {
                ok(n > avant[0], "Mekanism's cube fills by itself");
            }
            if (ModList.get().isLoaded("ae2")) {
                try {
                    Object s = Essais.faire(w.getBlockEntity(at[0].west(2)), "getAECurrentPower");
                    ok(((Number) s).doubleValue() > 0, "Applied Energistics' cell behind its acceptor: " + s + " AE");
                } catch (RuntimeException e) {
                    log("ae2: " + e.getMessage());
                }
            }
            // alone, it fills itself; then full, it waits
            for (Direction d : Direction.values()) {
                if (d != Direction.DOWN) {
                    w.setBlock(at[0].relative(d), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            avant[1] = fe(at[0], Direction.UP);
            var t = w.getBlockEntity(at[0]).saveWithoutMetadata();
            log("its own tag: " + t);
        }, 20);
        SkyShots.say239(server, q -> {
            long n = fe(at[0], Direction.UP);
            log("alone, 20 ticks and some: " + avant[1] + " -> " + n);
            ok(n - avant[1] >= 60_000 * 15 && n - avant[1] <= 60_000 * 45, "an ember gives 60,000 a tick (" + (n - avant[1]) / 60_000 + " ticks)");
            var b = w.getBlockEntity(at[0]);
            var t = b.saveWithoutMetadata();
            t.putInt("Reserve", Foyer.PLEIN - 50_000);
            b.load(t);
            avant[2] = t.getInt("Reste");
            w.setBlock(at[0].south(), Blocks.COMPARATOR.defaultBlockState(), 3);
        }, 20);
        SkyShots.say239(server, q -> {
            var t = w.getBlockEntity(at[0]).saveWithoutMetadata();
            ok(t.getInt("Reste") == avant[2] && t.getInt("Reserve") == Foyer.PLEIN - 50_000, "full, it keeps its fuel: " + avant[2] + " -> " + t.getInt("Reste") + ", comparator " + w.getBlockState(at[0]).getAnalogOutputSignal(w, at[0]));
            w.setBlock(at[0].south(), Blocks.AIR.defaultBlockState(), 3);
            // by a hopper
            var b = w.getBlockEntity(at[0]);
            var n = b.saveWithoutMetadata();
            n.putInt("Reserve", 0);
            n.putInt("Reste", 0);
            n.remove("Feu");
            n.put("Feu", ItemStack.EMPTY.save(new net.minecraft.nbt.CompoundTag()));
            b.load(n);
            w.setBlock(at[0].above(), Blocks.HOPPER.defaultBlockState(), 3);
            ((net.minecraft.world.Container) w.getBlockEntity(at[0].above())).setItem(0, Essais.it("lunar_coal", 2));
        }, 40);
        SkyShots.say239(server, q -> {
            var t = w.getBlockEntity(at[0]).saveWithoutMetadata();
            ok(t.getInt("Debit") == 4_000 && t.getInt("Reserve") > 0, "a hopper feeds it with lunar coal: " + t.getInt("Debit") + "/t, " + t.getInt("Reserve"));
            w.setBlock(at[0].above(), Blocks.AIR.defaultBlockState(), 3);
            // the moon of Vesh, in the Overworld
            ServerLevel terre = server.overworld();
            BlockPos s = new BlockPos(0, 200, 0);
            terre.setBlock(s, w.getBlockState(at[0]).setValue(BlockStateProperties.LIT, false), 3);
            var b = terre.getBlockEntity(s);
            b.load(w.getBlockEntity(at[0]).saveWithoutMetadata());
            try {
                var f = dev.behemothmoon.vesh.LuneVesh.class.getDeclaredField("lever");
                f.setAccessible(true);
                long garde = f.getLong(null);
                int[] n = new int[3];
                n[0] = b.saveWithoutMetadata().getInt("Reserve");
                unTick(terre, s);
                n[1] = b.saveWithoutMetadata().getInt("Reserve");
                f.setLong(null, 0);
                unTick(terre, s);
                n[2] = b.saveWithoutMetadata().getInt("Reserve");
                f.setLong(null, garde);
                ok(n[1] - n[0] == 4_000 && n[2] - n[1] == 8_000, "Overworld: +" + (n[1] - n[0]) + " a tick, +" + (n[2] - n[1]) + " under the moon of Vesh");
            } catch (ReflectiveOperationException e) {
                log("moon: " + e);
            }
            terre.setBlock(s, Blocks.AIR.defaultBlockState(), 3);
            // the picture: with a machine beside it
            var c = w.getBlockEntity(at[0]);
            var k = c.saveWithoutMetadata();
            k.putInt("Reste", 4000);
            k.putInt("Total", 4000);
            k.putInt("Debit", 60_000);
            c.load(k);
            w.setBlock(at[0].east(), ModList.get().isLoaded("mekanism") ? Essais.bloc("mekanism:ultimate_energy_cube") : Blocks.IRON_BLOCK.defaultBlockState(), 3);
            if (ModList.get().isLoaded("mekanism")) {
                w.setBlock(at[0].west(), Essais.bloc("mekanism:enrichment_chamber"), 3);
            }
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 1.4), Vec3.atCenterOf(at[0]).add(0, 0.2, 0));
        }, 20);
        hud(false);
        photo("foyer");
        SkyShots.say239(server, q -> SkyShots.look(server, new Vec3(o.getX() - 1.6, o.getY() + 0.6, o.getZ() + 1.6), Vec3.atCenterOf(at[0]).add(0, 0.3, 0)), 14);
        photo("foyer_2");
        hud(true);
        SkyShots.say239(server, q -> {
            w.destroyBlock(at[0], true, p);
            log("broken: " + w.getEntitiesOfClass(ItemEntity.class, new AABB(at[0]).inflate(4)).stream().map(i -> i.getItem().toString()).toList());
            sol(8);
        }, 10);
    }

    private static void unTick(ServerLevel l, BlockPos at) {
        ServerLevel g = Essais249.w;
        var b = l.getBlockEntity(at);
        @SuppressWarnings("unchecked")
        var t = (net.minecraft.world.level.block.entity.BlockEntityTicker<net.minecraft.world.level.block.entity.BlockEntity>) l.getBlockState(at).getTicker(l, (net.minecraft.world.level.block.entity.BlockEntityType<net.minecraft.world.level.block.entity.BlockEntity>) b.getType());
        t.tick(l, at, l.getBlockState(at), b);
        Essais249.w = g;
    }

    // ------------------------------------------------------------------ the grafts, the prism's words

    private static void souris(net.minecraft.client.Minecraft mc, double gx, double gy) {
        double k = mc.getWindow().getGuiScale();
        double sx = gx * k * mc.getWindow().getScreenWidth() / mc.getWindow().getWidth(), sy = gy * k * mc.getWindow().getScreenHeight() / mc.getWindow().getHeight();
        ObfuscationReflectionHelper.setPrivateValue(net.minecraft.client.MouseHandler.class, mc.mouseHandler, sx, "f_91507_");
        ObfuscationReflectionHelper.setPrivateValue(net.minecraft.client.MouseHandler.class, mc.mouseHandler, sy, "f_91508_");
    }

    private static void greffons(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            p.getInventory().clearContent();
            p.getInventory().setItem(20, Essais.it("greffon_korvath"));
            p.setExperienceLevels(300);
            for (int i = 1; i <= 6; i++) {
                ItemStack g = ItemStack.EMPTY;
                int ou = -1;
                for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
                    if (p.getInventory().getItem(k).is(Essais.it("greffon_korvath").getItem())) {
                        g = p.getInventory().getItem(k);
                        ou = k;
                    }
                }
                if (g.isEmpty()) {
                    ok(i == 6, "no graft left for weapon " + i);
                    break;
                }
                p.getInventory().setItem(ou, ItemStack.EMPTY);
                AnvilMenu m = new AnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(w, p.blockPosition()));
                m.getSlot(0).set(Essais.it(i % 2 == 0 ? "minecraft:netherite_axe" : "minecraft:diamond_sword"));
                m.getSlot(1).set(g);
                ItemStack r = m.getSlot(2).getItem().copy();
                m.clicked(2, 0, i % 2 == 0 ? ClickType.PICKUP : ClickType.QUICK_MOVE, p);
                m.setCarried(ItemStack.EMPTY);
                log("weapon " + i + ": " + r + " graft " + Greffes.de(r) + ", levels " + p.experienceLevel + ", still in the anvil " + m.getSlot(1).getItem() + ", tag of the graft used " + g.getTag());
                m.removed(p);
            }
            ItemStack use = Essais.it("greffon_ysmera");
            use.getOrCreateTag().putInt("Reste", 2);
            p.getInventory().clearContent();
            p.getInventory().setItem(9, use);
            p.getInventory().setItem(10, Essais.it("prisme_des_mondes"));
            String[][] tenue = {{"HEAD", "ars_nouveau:arcanist_hood", "minecraft:iron_helmet"}, {"CHEST", "sanguinite_chestplate", ""}, {"LEGS", "mekanism:hazmat_pants", "minecraft:iron_leggings"}, {"OFFHAND", "ae2:wireless_terminal", "minecraft:shield"}};
            for (String[] t : tenue) {
                ItemStack i = ItemStack.EMPTY;
                try {
                    i = Essais.it(t[1]);
                } catch (IllegalStateException e) {
                    i = Essais.it(t[2]);
                }
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.valueOf(t[0]), i);
            }
            log("the graft: " + use.getTooltipLines(p, net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(Component::getString).toList());
        }, 20);
        for (int i = 0; i < 2; i++) {
            final int k = i;
            SkyShots.STEPS.add(mc -> {
                var s = new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player);
                mc.setScreen(s);
                SkyShots.keepScreen = true;
                souris(mc, s.getGuiLeft() + 16 + 18 * k, s.getGuiTop() + 92);
                return 6;
            });
            SkyShots.STEPS.add(mc -> {
                var s = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.screen;
                souris(mc, s.getGuiLeft() + 16 + 18 * k, s.getGuiTop() + 92);
                return 3;
            });
            photo("bulle_" + k);
        }
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = false;
            mc.setScreen(null);
            return 4;
        });
    }

    // ------------------------------------------------------------------ the rifts

    private static List<Mob> sortis() {
        return w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(80), m -> m.getTags().contains(Failles.MARQUE) && m.isAlive());
    }

    private static void failles(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            sol(26);
            p.getInventory().clearContent();
            for (var m : Failles.mondes(server)) {
                log("world " + m.id() + " \"" + Failles.nom(m.id()).getString() + "\" colours " + Integer.toHexString(m.clair()) + " " + Integer.toHexString(m.fonce()) + ": " + m.monstres().keySet().stream().map(t -> net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(t).toString()).toList() + " ; chests " + m.coffres());
            }
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() - 4), new Vec3(o.getX() + 0.5, o.getY() + 1.8, o.getZ() + 4.5));
            p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("cle_des_mondes", 8));
        }, 20);
        SkyShots.say239(server, q -> log("key, in the air: " + p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND) + " " + p.getMainHandItem().getTag() + " " + p.getMainHandItem().getTooltipLines(p, net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(Component::getString).toList()), 6);
        photo("cle_monde");
        String[] choix = {"minecraft:the_nether", "minecraft:the_end", "autre"};
        for (int c = 0; c < 3; c++) {
            final int k = c;
            SkyShots.say239(server, q -> {
                w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(60)).forEach(Entity::discard);
                String id = choix[k];
                if (id.equals("autre")) {
                    id = Failles.mondes(server).stream().map(m -> m.id().toString()).filter(s -> !s.startsWith("minecraft:")).findFirst().orElse("minecraft:the_nether");
                }
                p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("cle_des_mondes", 3 - k));
                p.getMainHandItem().getOrCreateTag().putString("Monde", id);
                BlockPos s = o.offset(0, -1, 4);
                var r = p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(s).add(0, 0.5, 0), Direction.UP, s, false));
                var l = w.getEntitiesOfClass(Faille.class, new AABB(o).inflate(40));
                faille = l.isEmpty() ? null : l.get(0);
                ok(faille != null, "the key opens a rift of " + id + ": " + r + ", keys left " + p.getMainHandItem().getCount());
                var r2 = p.gameMode.useItemOn(p, w, Essais.it("cle_des_mondes"), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(s).add(3, 0.5, 0), Direction.UP, s.east(3), false));
                ok(w.getEntitiesOfClass(Faille.class, new AABB(o).inflate(40)).size() == 1, "a second one beside it is refused: " + r2);
                VUS.clear();
            }, 34);
            hud(false);
            photo("faille_" + k);
            hud(true);
            SkyShots.say239(server, q -> {
                ok(faille.etat() == Faille.ATTEND && sortis().isEmpty(), "untouched for " + faille.tickCount + " ticks, nothing comes out");
                log("touched: " + p.interactOn(faille, InteractionHand.MAIN_HAND));
            }, 30);
            photo("faille_ouvre_" + k);
            int[] vagues = {0}, temps = {0};
            for (int i = 0; i < 135; i++) {
                final int n = i;
                SkyShots.say239(server, q -> {
                    for (Mob m : sortis()) {
                        VUS.merge(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.getType()) + (m.hasCustomName() ? " HERALD " + m.getCustomName().getString() + " life " + Math.round(m.getMaxHealth()) + " foe " + (m.getTarget() == null ? "none" : m.getTarget().getName().getString()) : " life " + Math.round(m.getMaxHealth())), 1, Integer::sum);
                    }
                    vagues[0] = Math.max(vagues[0], faille.vague());
                    if (faille.isRemoved()) {
                        return;
                    }
                    temps[0] += 10;
                    // (the first seconds of each wave are left alive for the picture)
                    if (n % 14 >= 9 || n > 42) {
                        for (Mob m : sortis()) {
                            m.invulnerableTime = 0;
                            m.hurt(p.damageSources().playerAttack(p), 5000);
                        }
                    }
                }, 10);
                if (i == 8 || i == 36) {
                    hud(i == 8);
                    photo("faille_vague_" + k + "_" + (i == 8 ? 1 : 2));
                    hud(true);
                }
            }
            SkyShots.say239(server, q -> {
                ok(faille.isRemoved() && vagues[0] == 3, "closed after " + vagues[0] + " waves (about " + temps[0] + " ticks), state " + faille.etat());
                log("came out: " + VUS);
                log("on the ground: " + w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(40)).stream().map(i -> i.getItem().toString()).toList());
                ok(w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(40)).stream().anyMatch(i -> i.getItem().is(Essais.it("eclat_de_faille").getItem())), "shards on the ground");
                var reste = w.getEntitiesOfClass(Mob.class, new AABB(o).inflate(60), Entity::isAlive);
                ok(reste.isEmpty(), "no one left behind, marked or not: " + reste.stream().map(m -> m.getType().toShortString()).toList());
            }, 4);
            hud(false);
            photo("faille_butin_" + k);
            hud(true);
        }
        SkyShots.say239(server, q -> { // left alone, it falls; a natural one opens; none in the Vale
            for (String a : new String[]{"faille", "faille_trois", "eclat_de_faille", "cle_des_mondes"}) {
                log("advancement " + a + " " + fait(a));
            }
            Faille f = Failles.naturelle(p);
            log("a natural one: " + (f == null ? "none" : f.blockPosition().subtract(p.blockPosition()).toShortString()));
            if (f != null) {
                faille = f;
                SkyShots.look(server, f.position().add(-14, 1, -14), f.position().add(0, 4, 0));
            }
        }, 40);
        hud(false);
        photo("faille_naturelle");
        hud(true);
        SkyShots.say239(server, q -> {
            faille.interact(p, InteractionHand.MAIN_HAND);
        }, 90);
        SkyShots.say239(server, q -> {
            log("natural, begun: state " + faille.etat() + ", out " + faille.sortisVivants());
            p.connection.teleport(o.getX() + 200, o.getY() + 60, o.getZ(), 0, 0);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }, 420);
        SkyShots.say239(server, q -> {
            int n = w.getEntitiesOfClass(Mob.class, new AABB(faille.blockPosition()).inflate(100), m -> m.getTags().contains(Failles.MARQUE)).size();
            ok(faille.isRemoved() && n == 0, "everyone gone, it has collapsed; left behind: " + n);
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY(), o.getZ() - 4), new Vec3(o.getX() + 0.5, o.getY() + 1.8, o.getZ() + 4.5));
        }, 40);
        SkyShots.say239(server, q -> {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(w).withPosition(Vec3.atCenterOf(o)).withSuppressedOutput(), "fillbiome ~-20 ~-2 ~-20 ~20 ~6 ~20 behemothmoon:selenian_vale");
            p.setItemInHand(InteractionHand.MAIN_HAND, Essais.it("cle_des_mondes", 1));
            BlockPos s = o.offset(0, -1, 4);
            var r = p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(s).add(0, 0.5, 0), Direction.UP, s, false));
            ok(w.getEntitiesOfClass(Faille.class, new AABB(o).inflate(40)).isEmpty() && p.getMainHandItem().getCount() == 1, "refused in the Vale: " + r);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(w).withPosition(Vec3.atCenterOf(o)).withSuppressedOutput(), "fillbiome ~-20 ~-2 ~-20 ~20 ~6 ~20 behemothmoon:scarlet_wastes");
        }, 10);
    }

    // ------------------------------------------------------------------ the advancements

    private static boolean fait(String id) {
        var a = p.server.getAdvancements().getAdvancement(BehemothMoon.id(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    /** Each new advancement: is it there, does its own object give it (the objects handed over one at a time). */
    private static void succes(MinecraftServer server) {
        List<String> tous = new ArrayList<>(), la = new ArrayList<>();
        List<ItemStack> objets = new ArrayList<>();
        SkyShots.say239(server, q -> {
            p.getInventory().clearContent();
            try (var in = Essais249.class.getResourceAsStream("/behemothmoon_creatures/succes245.json")) {
                for (var e : com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray()) {
                    var j = e.getAsJsonObject();
                    tous.add(j.get("id").getAsString());
                    var a = server.getAdvancements().getAdvancement(BehemothMoon.id(j.get("id").getAsString()));
                    if (a == null) {
                        continue;
                    }
                    la.add(j.get("id").getAsString());
                    for (var i : j.getAsJsonArray("items")) {
                        var k = i.getAsJsonObject();
                        ItemStack s;
                        try {
                            s = Essais.it(k.get("item").getAsString());
                        } catch (IllegalStateException x) {
                            log("FAIL " + j.get("id").getAsString() + ": " + x.getMessage());
                            continue;
                        }
                        if (k.has("nbt")) {
                            s.setTag(net.minecraft.nbt.TagParser.parseTag(k.get("nbt").getAsString()));
                        }
                        objets.add(s);
                    }
                }
            } catch (Exception e) {
                log("FAIL succes " + e);
            }
            List<String> absents = new ArrayList<>(tous);
            absents.removeAll(la);
            log("advancements: " + la.size() + " of " + tous.size() + " are there; left out (absent mods): " + absents);
        }, 4);
        for (int i = 0; i < 18; i++) {
            final int k = i;
            SkyShots.say239(server, q -> {
                for (int n = 0; n < 27; n++) {
                    int j = k * 27 + n;
                    p.getInventory().setItem(9 + n, j < objets.size() ? objets.get(j) : ItemStack.EMPTY);
                }
            }, 3);
        }
        SkyShots.say239(server, q -> {
            List<String> non = la.stream().filter(a -> !fait(a)).toList();
            log("advancements given by their own objects: " + (la.size() - non.size()) + "; not (" + non.size() + "): " + non);
            p.getInventory().clearContent();
        }, 10);
    }

    // ------------------------------------------------------------------ JEI

    private static void jei(MinecraftServer server) {
        SkyShots.STEPS.add(mc -> {
            int trop = 0;
            for (var g : dev.behemothmoon.compat.PasAPas.pages()) {
                for (int i = 1; !g.tableau() && i <= 3; i++) {
                    int n = mc.font.split(dev.behemothmoon.compat.PasAPas.texte(g.cle(), i), 107).size();
                    if (n > 4) {
                        log("too long: " + g.cle() + "." + i + " " + n + " lines");
                        trop++;
                    }
                }
                log("page " + g.cle());
            }
            ok(trop == 0, "JEI's sentences hold in their place");
            SkyShots.keepScreen = true;
            dev.behemothmoon.compat.BehemoonJei.montrerPas(false);
            return 14;
        });
        for (int i = 0; i < 12; i++) {
            photo("jei_" + i);
            SkyShots.STEPS.add(mc -> {
                String s = dev.behemothmoon.compat.BehemoonJei.montrerPas(true);
                if (!s.equals("next")) {
                    log("JEI " + s);
                }
                return 8;
            });
        }
        for (String n : new String[]{"foyer_de_vesh", "cle_des_mondes"}) {
            SkyShots.STEPS.add(mc -> {
                dev.behemothmoon.compat.BehemoonJei.showRecipes(Essais.it(n));
                return 12;
            });
            photo("jei_r_" + n);
            SkyShots.STEPS.add(mc -> {
                dev.behemothmoon.compat.BehemoonJei.showUses(Essais.it(n));
                return 12;
            });
            photo("jei_u_" + n);
        }
        SkyShots.STEPS.add(mc -> {
            SkyShots.keepScreen = false;
            mc.setScreen(null);
            return 4;
        });
    }

    // ------------------------------------------------------------------ the seeds' pictures

    private static void graines(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            sol(12);
            String[] n = {"lunar_silver", "sanguinite", "selenite"};
            for (int i = 0; i < 9; i++) {
                BlockPos b = o.offset(-1 + i % 3, 0, 4 + i / 3);
                w.setBlock(b, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                BlockState s = Essais.bloc("mysticalagriculture:" + n[i % 3] + "_crop", "age", "7");
                w.setBlock(b.above(), s, 2);
            }
            w.setBlock(o.offset(8, 0, 4), Essais.bloc("heliorite_block"), 2);
            w.setBlock(o.offset(8, 1, 4), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
            w.setBlock(o.offset(8, 2, 4), Essais.bloc("mysticalagriculture:heliorite_crop", "age", "7"), 2);
            SkyShots.look(server, new Vec3(o.getX() + 0.5, o.getY() + 1.2, o.getZ() + 1.2), new Vec3(o.getX() + 0.5, o.getY() + 1.4, o.getZ() + 5));
        }, 20);
        hud(false);
        photo("graines");
        SkyShots.say239(server, q -> SkyShots.look(server, new Vec3(o.getX() + 6.9, o.getY() + 0.4, o.getZ() + 1.2), new Vec3(o.getX() + 8.5, o.getY() + 1.6, o.getZ() + 4.5)), 14);
        photo("graine_heliorite");
        hud(true);
    }
}
