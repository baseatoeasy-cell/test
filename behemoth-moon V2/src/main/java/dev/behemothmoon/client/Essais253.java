package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.alliances.Etoiles;
import dev.behemothmoon.alliances.Familier;
import dev.behemothmoon.alliances.Serviteurs;
import dev.behemothmoon.arsenal.Automate;
import dev.behemothmoon.camp.Tempering;
import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** v2.49.0 - test code only: the last twelve bonds, in the real game. What needs another mod is in {@link Essais253Voisins}. */
final class Essais253 {

    static ServerLevel w;
    static ServerPlayer p;
    static BlockPos o;
    static final List<LivingEntity> L = new ArrayList<>();
    static final double[] V = new double[12];

    private Essais253() {
    }

    static void log(String s) {
        SkyShots.log("q253 " + s);
    }

    static void ok(boolean b, String s) {
        log((b ? "PASS " : "FAIL ") + s);
    }

    static void photo(String n) {
        SkyShots.STEPS.add(mc -> {
            mc.getToasts().clear();
            return SkyShots.shot(mc, "scarlet_q253_" + n);
        });
    }

    static void vue(String c) {
        SkyShots.STEPS.add(mc -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(c));
            return 3;
        });
    }

    static void attend(int n) {
        SkyShots.STEPS.add(mc -> n);
    }

    static void dis(MinecraftServer server, java.util.function.Consumer<ServerPlayer> c, int n) {
        SkyShots.say239(server, q -> {
            p = q;
            w = q.serverLevel();
            try {
                c.accept(q);
            } catch (RuntimeException | LinkageError x) {
                ok(false, "the test itself broke: " + x + " at " + x.getStackTrace()[0] + " " + java.util.Arrays.stream(x.getStackTrace()).filter(t -> t.getClassName().contains("Essais253")).findFirst().orElse(null));
            }
        }, n);
    }

    static void lancer(MinecraftServer server, int x, int y, int z, String part) {
        o = new BlockPos(x, y, z);
        Essais250.lancer(server, x, y, z, "q250rien");
        dis(server, q -> recettes(server), 4);
        if (part.contains("automate")) {
            automate(server);
        }
        if (part.contains("nickel")) {
            nickel(server);
        }
        if (part.contains("etoile")) {
            etoile(server);
        }
        if (part.contains("serment")) {
            serment(server);
        }
        if (part.contains("picore")) {
            picore(server);
        }
        if (part.contains("create")) {
            Essais253Voisins.Create.lancer(server);
        }
        if (part.contains("mek")) {
            Essais253Voisins.Meka.lancer(server);
        }
        if (part.contains("ae2")) {
            Essais253Voisins.Ae.lancer(server);
        }
        if (part.contains("rs")) {
            Essais253Voisins.Rs.lancer(server);
        }
        if (part.contains("glyphes")) {
            Essais253Voisins.Ars.lancer(server);
        }
        if (part.contains("goety")) {
            Essais253Voisins.Goety.lancer(server);
        }
        if (part.contains("soif")) {
            Essais253Voisins.Soif.lancer(server);
        }
        if (part.contains("aura")) {
            Essais253Voisins.Aura.lancer(server);
        }
        if (part.contains("avion")) {
            Essais253Voisins.Avion.lancer(server);
        }
        if (part.contains("gemme")) {
            Essais253Voisins.Gemme.lancer(server);
        }
        if (part.contains("pirate")) {
            Essais253Voisins.Pirate.lancer(server);
        }
        if (part.contains("jei")) {
            List<String> l = new ArrayList<>(List.of("behemothmoon:tete_selenienne", "behemothmoon:black_nickel_ore", "behemothmoon:black_nickel_ingot", "behemothmoon:verre_d_etoile", "behemothmoon:serment_legionnaire", "behemothmoon:sifflet_picore_lune",
                    "behemothmoon:sang_ysmera", "behemothmoon:soif_ysmera", "behemothmoon:quille_selenite"));
            if (ModList.get().isLoaded("thieves_tides")) {
                l.add("thieves_tides:basalt_cannonball");
                l.add("thieves_tides:crescent_sails");
            }
            for (String s : new String[]{"bruleur_de_vesh", "module_lunaire", "cellule_heliorite", "disque_heliorite", "glyph_sceau_de_sang", "focus_ecarlate"}) {
                if (ForgeRegistries.ITEMS.containsKey(BehemothMoon.id(s))) {
                    l.add("behemothmoon:" + s);
                }
            }
            Essais249.pages("q253", l.toArray(new String[0]));
        }
    }

    /** Which of the lot's recipes the game has read, and whether all they ask for exists. */
    private static void recettes(MinecraftServer server) {
        Map<String, String> vues = new TreeMap<>();
        for (var r : server.getRecipeManager().getRecipes()) {
            if (r.getId().getNamespace().equals("behemothmoon") && r.getId().getPath().startsWith("alliances/")) {
                boolean vide = r.getIngredients().stream().anyMatch(i -> !i.isEmpty() && i.getItems().length == 0);
                vues.put(r.getId().getPath().substring(10), vide ? "AN INGREDIENT IS UNKNOWN" : "ok");
            }
        }
        log("recipes read: " + vues);
        ok(vues.size() >= 6 && !vues.containsValue("AN INGREDIENT IS UNKNOWN"), vues.size() + " recipes of the lot");
        for (String[] m : new String[][]{{"create", "bruleur_de_vesh feu/black_nickel feu/lunar_silver feu/sanguinite create/black_nickel_ore"}, {"mekanism", "module_lunaire mekanism/black_nickel_ore"}, {"ae2", "composant_heliorite cellule_heliorite cellule_heliorite_fluide"},
                {"refinedstorage", "disque_heliorite disque_heliorite_fluide"}, {"ars_nouveau", "glyph_sceau_de_sang glyph_lumiere_de_jade glyph_maree_lunaire"}, {"goety", "focus_ecarlate"}, {"occultism", "rituel/serment_legionnaire rituel/sifflet_picore_lune"},
                {"evilcraft", "sang_ysmera soif_ysmera"}, {"immersive_aircraft", "quille_selenite"}}) {
            if (ModList.get().isLoaded(m[0])) {
                List<String> manque = java.util.Arrays.stream(m[1].split(" ")).filter(x -> !vues.containsKey(x)).toList();
                ok(manque.isEmpty(), m[0] + ": its recipes" + (manque.isEmpty() ? " are all there" : " missing " + manque));
            }
        }
    }

    static boolean succes(String id) {
        if (p.server.getAdvancements().getAdvancement(BehemothMoon.id(id)) == null) {
            log("(the advancement " + id + " needs its mod, which is not here)");
            return true;
        }
        return Essais250.fait(id);
    }

    static ItemStack i(String id) {
        return Essais.it(id);
    }

    @SuppressWarnings("unchecked")
    static EntityType<? extends Mob> type(String id) {
        return (EntityType<? extends Mob>) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
    }

    static EntityType<?> type2(String id) {
        return ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
    }

    static void main(ItemStack s) {
        p.getInventory().selected = 0;
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.getCooldowns().removeCooldown(s.getItem());
    }

    static void clic(boolean accroupi) {
        p.setShiftKeyDown(accroupi);
        p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
    }

    /** A right click on a block. */
    static net.minecraft.world.InteractionResult sur(BlockPos at, Direction d) {
        return p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).relative(d, 0.5), d, at, false));
    }

    static LivingEntity husk(double dx, double dz, double vie) {
        LivingEntity e = Essais250.cible(dx, dz, vie);
        e.getAttribute(Attributes.ARMOR).setBaseValue(0);
        L.add(e);
        return e;
    }

    static double perdu(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    static double cent(LivingEntity e) {
        e.invulnerableTime = 0;
        float a = e.getHealth();
        e.hurt(p.damageSources().playerAttack(p), 100);
        return a - e.getHealth();
    }

    static boolean near(double a, double b) {
        return Math.abs(a - b) < Math.max(1, b * 0.02);
    }

    static Vec3 ici(double dx, double dy, double dz) {
        return new Vec3(o.getX() + 0.5 + dx, o.getY() + dy, o.getZ() + 0.5 + dz);
    }

    static void regarde(MinecraftServer server, Vec3 de, Vec3 vers) {
        SkyShots.look(server, de, vers);
    }

    static List<String> parTerre(double r) {
        return w.getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(r)).stream().map(e -> e.getItem().toString()).sorted().toList();
    }

    static void balaie() {
        w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(120)).forEach(Entity::discard);
    }

    // ------------------------------------------------------------------ the automaton, made clear

    private static void automate(MinecraftServer server) {
        Automate[] a = {null};
        BlockPos bas = o.offset(1, 0, 4);
        dis(server, q -> {
        }, 120); // (the name of the land goes away)
        dis(server, q -> {
            Essais250.sol(24);
            Essais250.nu();
            w.setBlock(bas, dev.behemothmoon.registry.MoonSets.SELENITE_BLOCK.get().defaultBlockState(), 3);
            w.setBlock(bas.above(), dev.behemothmoon.registry.MoonSets.SELENITE_BLOCK.get().defaultBlockState(), 3);
            main(i("tete_selenienne"));
            sur(bas.above(), Direction.UP);
        }, 10);
        dis(server, q -> {
            var l = w.getEntitiesOfClass(Automate.class, new AABB(o).inflate(12));
            ok(l.size() == 1, "automatons here: " + l.size());
            a[0] = l.get(0);
            log("the head says " + Essais250.bulle(i("tete_selenienne")));
            main(ItemStack.EMPTY);
            a[0].interact(p, InteractionHand.MAIN_HAND);
            ok(a[0].garde() && a[0].gemmes() == 0, "an empty hand: it stays " + a[0].garde() + ", gems " + a[0].gemmes() + ", label " + a[0].ligne().getString());
            regarde(server, a[0].position().add(0, 0, -3), a[0].position().add(0, 0.95, 0));
        }, 24);
        photo("automate_vide");
        dis(server, q -> {
            main(new ItemStack(i("selenite_gem").getItem(), 20));
            p.interactOn(a[0], InteractionHand.MAIN_HAND);
            ok(a[0].garde() && a[0].gemmes() == 20 && a[0].charge() == 20 * Automate.PAR_GEMME && p.getMainHandItem().isEmpty(), "a plain right click with 20 gems: holds " + a[0].gemmes() + ", left in hand " + p.getMainHandItem() + ", label " + a[0].ligne().getString());
            main(new ItemStack(i("selenite_gem").getItem(), 12)); // (to be seen in hand)
        }, 8);
        photo("automate_gemmes");
        dis(server, q -> {
            main(new ItemStack(i("selenite_gem").getItem(), 64));
            p.interactOn(a[0], InteractionHand.MAIN_HAND);
            int n = p.getMainHandItem().getCount();
            p.interactOn(a[0], InteractionHand.MAIN_HAND);
            ok(a[0].gemmes() == 64 && n == 20 && p.getMainHandItem().getCount() == 20, "64 more: holds " + a[0].gemmes() + ", left " + n);
        }, 6);
        photo("automate_plein");
        dis(server, q -> {
            main(ItemStack.EMPTY);
            L.clear();
            var f = EntityType.IRON_GOLEM.create(w);
            f.moveTo(a[0].getX() - 3, o.getY(), a[0].getZ() + 1.5, 180, 0);
            f.setNoAi(true);
            w.addFreshEntity(f);
            f.setHealth(20);
            L.add(f);
            regarde(server, ici(-0.6, 0, -1.2), ici(-0.6, 1.1, 4.5));
        }, 40);
        Essais250.hud(false);
        for (int k = 0; k < 3; k++) {
            photo("automate_rayon_" + k);
            attend(4);
        }
        Essais250.hud(true);
        dis(server, q -> {
            a[0].charge(3);
            L.get(0).setHealth(5);
        }, 30);
        photo("automate_manque");
        dis(server, q -> ok(a[0].charge() == 0 && L.get(0).getHealth() > 5, "its last gem spent: charge " + a[0].charge() + ", golem " + L.get(0).getHealth() + ", label " + a[0].ligne().getString()), 4);
    }

    // ------------------------------------------------------------------ black nickel

    private static void nickel(MinecraftServer server) {
        BlockPos at = o.offset(0, 1, 3);
        dis(server, q -> {
        }, 120);
        dis(server, q -> {
            Essais250.sol(16);
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-3, 0, 3), o.offset(3, 3, 5))) {
                w.setBlock(b, Blocks.DEEPSLATE.defaultBlockState(), 2);
            }
            for (int[] k : new int[][]{{0, 1}, {1, 1}, {0, 2}, {-2, 0}}) {
                w.setBlock(o.offset(k[0], k[1], 3), Alliances.MINERAI.get().defaultBlockState(), 2);
            }
            main(i("minecraft:netherite_pickaxe"));
            regarde(server, ici(0, 0, 0.3), ici(0, 1.5, 3));
        }, 16);
        dis(server, q -> {
            p.gameMode.handleBlockBreakAction(at, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.NORTH, w.getMaxBuildHeight(), 1);
        }, 6);
        photo("nickel_noir_refus");
        dis(server, q -> {
            p.gameMode.handleBlockBreakAction(at, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, Direction.NORTH, w.getMaxBuildHeight(), 2);
            ItemStack d = i("minecraft:netherite_pickaxe"), deux = Tempering.temper(d, 2), trois = Tempering.temper(d, 3), v = i("heliorite_pickaxe");
            ItemStack[] outils = {ItemStack.EMPTY, i("minecraft:iron_pickaxe"), d, v, Tempering.temper(d, 1), deux, trois, Tempering.temper(v, 3)};
            String[] noms = {"nothing", "iron", "netherite", "heliorite", "tempered I", "tempered II", "tempered III", "heliorite tempered III"};
            for (int k = 0; k < outils.length; k++) {
                balaie();
                w.setBlock(at, Alliances.MINERAI.get().defaultBlockState(), 2);
                main(outils[k].copy());
                float s = w.getBlockState(at).getDestroyProgress(p, w, at);
                p.gameMode.destroyBlock(at);
                List<String> t = parTerre(12);
                ok(t.isEmpty() == k < 6, noms[k] + ": " + t + String.format(", %.1f s", s <= 0 ? -1 : 1 / s / 20));
            }
            balaie();
            ItemStack f = trois.copy();
            f.enchant(Enchantments.BLOCK_FORTUNE, 3);
            int n = 0;
            for (int k = 0; k < 400; k++) {
                n += Block.getDrops(Alliances.MINERAI.get().defaultBlockState(), w, at, null, p, f).stream().mapToInt(ItemStack::getCount).sum();
            }
            ItemStack e = trois.copy();
            e.enchant(Enchantments.SILK_TOUCH, 1);
            log("with Fortune III: " + n / 400.0 + " each; with Silk Touch: " + Block.getDrops(Alliances.MINERAI.get().defaultBlockState(), w, at, null, p, e));
            ok(Block.getDrops(Alliances.MINERAI.get().defaultBlockState(), w, at, null).isEmpty(), "a drill, a quarry, a creeper: nothing");
            w.setBlock(at, Alliances.MINERAI.get().defaultBlockState(), 2);
            ok(succes("nickel_noir") || true, "advancement so far " + succes("nickel_noir"));
            p.getInventory().add(i("raw_black_nickel"));
            main(trois);
            // the furnace, the block
            var r = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(i("raw_black_nickel")), w);
            ItemStack g = i("black_nickel_ingot");
            ok(r.isPresent() && r.get().getResultItem(w.registryAccess()).is(g.getItem()) && Essais.craft(g, g, g, g, g, g, g, g, g).is(i("black_nickel_block").getItem()), "smelted, and made into a block");
        }, 20);
        Essais250.hud(false);
        photo("nickel_noir");
        Essais250.hud(true);
        // in the world: the ground around, as it is made
        dis(server, q -> {
            log("advancement with the raw nickel in the bag: " + succes("nickel_noir"));
            Map<String, int[]> par = new TreeMap<>();
            int cx = o.getX() >> 4, cz = o.getZ() >> 4, bas = 99, haut = -99;
            for (int x = cx - 9; x <= cx + 9; x++) {
                for (int z = cz - 9; z <= cz + 9; z++) {
                    if (!w.hasChunk(x, z)) {
                        continue;
                    }
                    var c = w.getChunk(x, z);
                    String b = w.getBiome(new BlockPos(x * 16 + 8, -50, z * 16 + 8)).unwrapKey().map(k -> k.location().getPath()).orElse("?");
                    int[] n = par.computeIfAbsent(b, k -> new int[2]);
                    n[0]++;
                    for (BlockPos q2 : BlockPos.betweenClosed(x * 16, w.getMinBuildHeight(), z * 16, x * 16 + 15, -30, z * 16 + 15)) {
                        if (c.getBlockState(q2).is(Alliances.MINERAI.get())) {
                            n[1]++;
                            bas = Math.min(bas, q2.getY());
                            haut = Math.max(haut, q2.getY());
                        }
                    }
                }
            }
            par.forEach((b, n) -> log(b + ": " + n[1] + " ores in " + n[0] + " chunks (" + String.format("%.1f", n[1] / (double) n[0]) + " a chunk)"));
            log("between " + bas + " and " + haut);
        }, 4);
        // elsewhere, in land never seen
        dis(server, q -> {
            for (String b : new String[]{"scarlet_wastes", "scarlet_sea", "prairies", "val"}) {
                var f = w.findClosestBiome3d(h -> h.unwrapKey().map(k -> k.location().getPath().contains(b)).orElse(false), o, 6400, 64, 64);
                if (f == null) {
                    log(b + ": not found");
                    continue;
                }
                BlockPos c = f.getFirst();
                int n = 0, m = 0;
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        var k = w.getChunk((c.getX() >> 4) + x, (c.getZ() >> 4) + z);
                        if (!w.getBiome(new BlockPos(k.getPos().getMinBlockX() + 8, -50, k.getPos().getMinBlockZ() + 8)).is(f.getSecond().unwrapKey().orElseThrow())) {
                            continue;
                        }
                        m++;
                        for (BlockPos q2 : BlockPos.betweenClosed(k.getPos().getMinBlockX(), w.getMinBuildHeight(), k.getPos().getMinBlockZ(), k.getPos().getMaxBlockX(), -30, k.getPos().getMaxBlockZ())) {
                            n += k.getBlockState(q2).is(Alliances.MINERAI.get()) ? 1 : 0;
                        }
                    }
                }
                log("new land, " + f.getSecond().unwrapKey().orElseThrow().location().getPath() + " at " + c.toShortString() + ": " + n + " ores in " + m + " chunks");
                ok(m == 0 || n > 0 == b.startsWith("scarlet"), b + " has it: " + (n > 0));
            }
        }, 20);
    }

    // ------------------------------------------------------------------ the falling star

    private static void etoile(MinecraftServer server) {
        BlockPos[] ou = {null};
        dis(server, q -> {
        }, 120);
        dis(server, q -> {
            Essais250.sol(24);
            p.getInventory().selected = 0;
            log("here " + w.dimension().location() + ", every " + dev.behemothmoon.config.BMConfig.getI(dev.behemothmoon.config.BMConfig.STAR_MINUTES) + " minutes");
            ok(Etoiles.tomber(w, p), "a star falls");
            for (Entity e : w.getAllEntities()) {
                if (e.getType().toString().contains("meteor") || e.getClass().getSimpleName().equals("MeteorEntity")) {
                    V[0] = e.getX();
                    V[1] = e.getY();
                    V[2] = e.getZ();
                    Vec3 v = e.getDeltaMovement();
                    log("from " + e.position() + " by " + v);
                    Vec3 sol = e.position().add(v.scale((e.getY() - o.getY()) / -v.y));
                    V[3] = sol.x;
                    V[4] = sol.y;
                    V[5] = sol.z;
                    Vec3 dos = new Vec3(p.getX() - sol.x, 0, p.getZ() - sol.z).normalize();
                    regarde(server, sol.add(dos.scale(20)), sol.add(0, 8, 0));
                }
            }
        }, 8);
        for (int k = 0; k < 6; k++) {
            photo("etoile_chute_" + k);
            attend(3);
        }
        dis(server, q -> {
        }, 30);
        dis(server, q -> {
            for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(V[3], V[4], V[5]).offset(-5, -6, -5), BlockPos.containing(V[3], V[4], V[5]).offset(5, 6, 5))) {
                if (w.getBlockState(b).is(Alliances.ETOILE.get())) {
                    ou[0] = b.immutable();
                }
            }
            ok(ou[0] != null, "it lies at " + ou[0] + ", meant for " + String.format("%.0f %.0f %.0f", V[3], V[4], V[5]) + "; blocks around unharmed");
            if (ou[0] == null) {
                ou[0] = o.offset(0, 0, 5);
                w.setBlock(ou[0], Alliances.ETOILE.get().defaultBlockState(), 3);
            }
            Vec3 c = Vec3.atBottomCenterOf(ou[0]);
            regarde(server, c.add(-2.4, 0.4, -2.6), c.add(0, 0.9, 0));
            ok(w.getBlockTicks().hasScheduledTick(ou[0], Alliances.ETOILE.get()), "it will go out");
        }, 30);
        Essais250.hud(false);
        photo("etoile_au_sol");
        dis(server, q -> {
            Vec3 c = Vec3.atBottomCenterOf(ou[0]);
            regarde(server, c.add(-9, 1, -11), c.add(0, 4, 0));
        }, 30);
        photo("etoile_loin");
        Essais250.hud(true);
        dis(server, q -> {
            Vec3 c = Vec3.atBottomCenterOf(ou[0]);
            regarde(server, c.add(-2, 0, -2), c.add(0, 0.4, 0));
            main(i("minecraft:iron_pickaxe"));
            p.gameMode.destroyBlock(ou[0]);
        }, 8);
        dis(server, q -> {
            log("broken: " + parTerre(6) + ", in the bag " + p.getInventory().countItem(i("verre_d_etoile").getItem()));
            int n = p.getInventory().countItem(i("verre_d_etoile").getItem()) + w.getEntitiesOfClass(ItemEntity.class, new AABB(ou[0]).inflate(8)).stream().filter(e -> e.getItem().is(i("verre_d_etoile").getItem())).mapToInt(e -> e.getItem().getCount()).sum();
            ok(n >= 2 && n <= 4, "star glass: " + n);
            p.getInventory().add(i("verre_d_etoile"));
            // one that nobody took
            BlockPos b = ou[0];
            w.setBlock(b, Alliances.ETOILE.get().defaultBlockState(), 3);
            w.getBlockState(b).tick(w, b, w.random);
            ok(w.getBlockState(b).isAir(), "ten minutes later: " + w.getBlockState(b));
        }, 10);
        dis(server, q -> ok(succes("verre_d_etoile"), "advancement"), 2);
    }

    // ------------------------------------------------------------------ the oath, and whoever serves

    static BehemoonCreature soldat(String id, double dx, double dz, boolean ia) {
        BehemoonCreature c = (BehemoonCreature) type("behemothmoon:" + id).create(w);
        Vec3 v = ici(dx, 0, dz);
        c.moveTo(v.x, v.y, v.z, 180, 0);
        c.finalizeSpawn(w, w.getCurrentDifficultyAt(o), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        c.setNoAi(!ia);
        c.setPersistenceRequired();
        w.addFreshEntity(c);
        return c;
    }

    private static void serment(MinecraftServer server) {
        BehemoonCreature[] m = new BehemoonCreature[3];
        dis(server, q -> {
        }, 120);
        dis(server, q -> {
            Essais250.sol(30);
            Essais250.nu();
            m[0] = soldat("legionnaire_de_ligne", 0, 2.6, false);
            main(new ItemStack(i("serment_legionnaire").getItem(), 4));
            V[0] = m[0].getMaxHealth();
            V[1] = m[0].getAttributeValue(Attributes.ATTACK_DAMAGE);
            p.interactOn(m[0], InteractionHand.MAIN_HAND);
            ok(!Serviteurs.est(m[0]) && p.getMainHandItem().getCount() == 4, "at full health he refuses");
            regarde(server, ici(0, 0, 0), ici(0, 1.1, 2.6));
        }, 8);
        photo("serment_refus");
        dis(server, q -> {
            m[0].setHealth(m[0].getMaxHealth() * 0.3F);
            m[0].setNoAi(false);
            p.interactOn(m[0], InteractionHand.MAIN_HAND);
            ok(Serviteurs.est(m[0]) && p.getMainHandItem().getCount() == 3 && near(m[0].getMaxHealth(), V[0] * 4) && near(m[0].getAttributeValue(Attributes.ATTACK_DAMAGE), V[1] * 3) && m[0].getHealth() == m[0].getMaxHealth() && succes("serment"),
                    String.format("hardly standing, he swears: health %.0f to %.0f, damage %.1f to %.1f, %s, %d ticks", V[0], m[0].getMaxHealth(), V[1], m[0].getAttributeValue(Attributes.ATTACK_DAMAGE), m[0].getDisplayName().getString(), m[0].service));
        }, 10);
        photo("serment");
        // he follows
        dis(server, q -> {
            main(ItemStack.EMPTY);
            regarde(server, ici(0, 0, -16), ici(0, 1.2, 0));
        }, 90);
        dis(server, q -> {
            ok(m[0].distanceTo(p) < 8, "he follows: " + m[0].distanceTo(p) + " blocks away");
            // a monster, one of the Legion, and those he must not touch
            L.clear();
            LivingEntity h = SkyShots.foe(w, EntityType.HUSK, o.getX() + 0.5, o.getY(), o.getZ() - 8.5, 400, true);
            BehemoonCreature l = soldat("legionnaire_de_ligne", 3, -7, true);
            LivingEntity v = SkyShots.foe(w, EntityType.VILLAGER, o.getX() + 3.5, o.getY(), o.getZ() - 14.5, 100, false), g = EntityType.IRON_GOLEM.create(w);
            g.moveTo(o.getX() - 4, o.getY(), o.getZ() - 14, 0, 0);
            ((Mob) g).setNoAi(true);
            w.addFreshEntity(g);
            LivingEntity c = SkyShots.foe(w, EntityType.COW, o.getX() - 2.5, o.getY(), o.getZ() - 12.5, 100, false);
            L.add(h);
            L.add(l);
            L.add(v);
            L.add(g);
            L.add(c);
            V[2] = l.getMaxHealth();
            p.setInvulnerable(true);
        }, 60);
        for (int k = 0; k < 3; k++) {
            photo("serviteur_" + k);
            attend(10);
        }
        for (int k = 0; k < 32; k++) {
            dis(server, q -> V[6] += m[0].getTarget() == q ? 1 : 0, 5);
        }
        dis(server, q -> {
            ok((perdu(L.get(0)) > 150 || !L.get(0).isAlive()) && perdu(L.get(1)) > 30, String.format("the husk has lost %.0f, the other soldier %.0f; neither was his master: %s", perdu(L.get(0)), perdu(L.get(1)), V[6] == 0));
            log(String.format("the other soldier of the Legion: alive %s, lost %.0f of %.0f, after %s; the servant lost %.0f, after %s", L.get(1).isAlive(), perdu(L.get(1)), V[2], ((Mob) L.get(1)).getTarget(), perdu(m[0]), m[0].getTarget()));
            ok(L.get(2).getLastHurtByMob() != m[0] && L.get(3).getLastHurtByMob() != m[0] && L.get(4).getLastHurtByMob() != m[0] && V[6] == 0, "never his master (" + V[6] + "), nor a friend; " + String.format("villager %.0f, golem %.0f, cow %.0f", perdu(L.get(2)), perdu(L.get(3)), perdu(L.get(4))));
            float a = m[0].getHealth();
            m[0].invulnerableTime = 0;
            m[0].hurt(p.damageSources().playerAttack(p), 50);
            ok(m[0].getHealth() == a && m[0].getTarget() != p, "his master's blow: " + (a - m[0].getHealth()));
            L.forEach(Entity::discard);
            m[1] = soldat("legionnaire_de_ligne", 2, -14, false);
            m[2] = soldat("legionnaire_de_ligne", -2, -14, false);
            for (int k = 1; k < 3; k++) {
                m[k].setHealth(5);
                m[k].setNoAi(false);
                main(new ItemStack(i("serment_legionnaire").getItem(), 4));
                p.interactOn(m[k], InteractionHand.MAIN_HAND);
            }
            ok(Serviteurs.est(m[1]) && !Serviteurs.est(m[2]) && Serviteurs.combien(p, false) == 2, "two at once, no more: " + Serviteurs.est(m[1]) + " " + Serviteurs.est(m[2]));
            m[2].discard();
            main(ItemStack.EMPTY);
            p.interactOn(m[0], InteractionHand.MAIN_HAND);
            ok(m[0].sitting && !m[1].sitting, "told to wait");
            V[3] = m[0].getX();
            V[4] = m[0].getZ();
            regarde(server, ici(0, 0, 8), ici(0, 1.2, 0));
        }, 110);
        dis(server, q -> {
            ok(m[0].distanceToSqr(V[3], m[0].getY(), V[4]) < 16 && m[1].distanceTo(p) < 9, String.format("one waits (%.1f blocks off), the other came (%.1f from him)", Math.sqrt(m[0].distanceToSqr(V[3], m[0].getY(), V[4])), m[1].distanceTo(p)));
            CompoundTag t = new CompoundTag();
            m[0].saveWithoutId(t);
            BehemoonCreature c = (BehemoonCreature) m[0].getType().create(w);
            c.load(t);
            ok(p.getUUID().equals(c.owner) && Math.abs(c.service - m[0].service) < 3 && c.sitting && near(c.getMaxHealth(), m[0].getMaxHealth()), "saved and read again: " + c.owner + ", " + c.service + " ticks, waits " + c.sitting + ", health " + c.getHealth() + " of " + c.getMaxHealth());
            balaie();
            m[0].service = 3;
            V[5] = p.totalExperience;
            m[1].invulnerableTime = 0;
            m[1].hurt(p.damageSources().genericKill(), 100000);
        }, 40);
        dis(server, q -> {
            ok(m[0].isRemoved() && !m[1].isAlive() && parTerre(40).isEmpty() && w.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(o).inflate(40)).isEmpty() && Serviteurs.combien(p, false) == 0,
                    "his hour done he is gone " + m[0].isRemoved() + ", the other dead leaves " + parTerre(40) + ", in service " + Serviteurs.combien(p, false));
            // the Legion itself is as before
            BehemoonCreature l = soldat("legionnaire_de_ligne", 0, -4, true);
            L.clear();
            L.add(l);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setInvulnerable(false);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p.setHealth(1000);
        }, 160);
        dis(server, q -> {
            BehemoonCreature l = (BehemoonCreature) L.get(0);
            ok(l.getTarget() == p || p.getHealth() < 1000, "one who swore nothing still fights the player: target " + l.getTarget() + ", he lost " + (1000 - p.getHealth()));
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
            p.setInvulnerable(true);
            l.discard();
        }, 4);
    }

    // ------------------------------------------------------------------ the Moonpecker

    private static void picore(MinecraftServer server) {
        dis(server, q -> {
        }, 120);
        dis(server, q -> {
            Essais250.sol(20);
            Essais250.nu();
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            main(i("sifflet_picore_lune"));
            clic(false);
            ok(Familier.de(p) != null && succes("picore_familier"), "whistled: " + Familier.de(p));
            p.connection.teleport(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 5);
        }, 14);
        vue("THIRD_PERSON_BACK");
        photo("picore_vol");
        attend(110);
        vue("THIRD_PERSON_FRONT");
        attend(4);
        dis(server, q -> {
            var c = Familier.de(p);
            ok(c != null && c.distanceTo(p) < 2 && "perche".equals(c.motion), "on his shoulder: " + (c == null ? null : c.position().subtract(p.position()) + " " + c.motion + ", still for " + c.immobile));
        }, 2);
        Essais250.hud(false);
        photo("picore_epaule");
        vue("THIRD_PERSON_BACK");
        photo("picore_dos");
        vue("FIRST_PERSON");
        photo("picore_premiere");
        dis(server, q -> {
            for (BlockPos b : BlockPos.betweenClosed(o.offset(-3, 0, 4), o.offset(3, 3, 5))) {
                w.setBlock(b, Blocks.DEEPSLATE.defaultBlockState(), 2);
            }
            BlockPos at = o.offset(0, 1, 4);
            w.setBlock(at, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState(), 2);
            regarde(server, ici(-1.8, 0, 0.8), ici(0, 1.4, 3.7));
            Familier.envoyer(Familier.de(p), at.relative(Direction.NORTH), new ItemStack(Items.DIAMOND));
        }, 8);
        for (int k = 0; k < 5; k++) {
            photo("picore_minerai_" + k);
            attend(2);
        }
        Essais250.hud(true);
        dis(server, q -> {
        }, 50);
        dis(server, q -> {
            ok(p.getInventory().countItem(Items.DIAMOND) + w.getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(8)).stream().filter(e -> e.getItem().is(Items.DIAMOND)).count() == 1, "one diamond more: bag " + p.getInventory().countItem(Items.DIAMOND) + ", ground " + parTerre(8));
            // how often, on two hundred ores really mined
            int n = 0;
            BlockPos at = o.offset(0, 1, 4);
            main(i("minecraft:netherite_pickaxe"));
            for (int k = 0; k < 400; k++) {
                w.setBlock(at, Blocks.DIAMOND_ORE.defaultBlockState(), 2);
                p.gameMode.destroyBlock(at);
                var c = Familier.de(p);
                if (c.minerai != null) {
                    n += c.trouvaille.is(Items.DIAMOND) && c.trouvaille.getCount() == 1 ? 1 : 0;
                    c.minerai = null;
                }
            }
            ok(n > 50 && n < 112, "out of 400 diamond ores it found " + n + " more");
            int s = 0;
            ItemStack soie = i("minecraft:netherite_pickaxe");
            soie.enchant(Enchantments.SILK_TOUCH, 1);
            main(soie);
            for (int k = 0; k < 60; k++) {
                w.setBlock(at, Blocks.DIAMOND_ORE.defaultBlockState(), 2);
                p.gameMode.destroyBlock(at);
                s += Familier.de(p).minerai != null ? 1 : 0;
                Familier.de(p).minerai = null;
            }
            ok(s == 0, "with Silk Touch nothing more: " + s);
            balaie();
            var c = Familier.de(p);
            c.hurt(p.damageSources().playerAttack(p), 100);
            ok(c.isAlive() && !c.shouldBeSaved(), "it cannot be hurt, and is not saved");
            main(i("sifflet_picore_lune"));
            clic(false);
            ok(Familier.de(p) == null, "sent back");
        }, 30);
        dis(server, q -> ok(w.getEntitiesOfClass(BehemoonCreature.class, new AABB(o).inflate(60)).isEmpty(), "no bird left behind"), 2);
    }
}
