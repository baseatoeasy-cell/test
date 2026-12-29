package dev.behemothmoon.camp;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * v2.30.0 - the regional anvils' work, server and client alike (ChatGPT's 01-INTERFACES / 02-GAMEPLAY): each tab is a
 * mode. The vanilla anvil does the reckoning (its result, every mod's additions through its events: enchantments,
 * affixes, sockets, names), on the raw cost before its "Too Expensive" threshold; then the region's gift. The client
 * computes it to show it; the server computes it again at the action and never takes a cost or a result from the client.
 */
public final class AnvilWork {

    public enum Mode { REPAIR, FUSION, RENAME, RESTORE, TEMPER, FORGE }

    /** What a mode would give: the piece, the raw and final levels, the units spent of the second slot, or the error. */
    public record Result(ItemStack out, int raw, int cost, int material, Component error, int penalty, int rank) {
        public boolean ok() {
            return error == null && !out.isEmpty();
        }

        static Result fail(String key, Object... args) {
            return new Result(ItemStack.EMPTY, 0, 0, 0, Component.translatable("behemothmoon.atelier.err." + key, args), 0, 0);
        }
    }

    private AnvilWork() {
    }

    // ---------------------------------------------------------------- the tabs of each anvil (as AnvilLayouts)

    public static Mode[] modes(RegionAnvil.Kind k) {
        return switch (k) {
            case SELENITE -> new Mode[]{Mode.REPAIR, Mode.FUSION, Mode.RENAME};
            case ARGENT -> new Mode[]{Mode.FUSION, Mode.RENAME, Mode.RESTORE};
            case SANGUINITE -> new Mode[]{Mode.FUSION, Mode.RENAME, Mode.TEMPER};
            case HELIORITE -> new Mode[]{Mode.FORGE, Mode.RENAME, Mode.RESTORE, Mode.TEMPER};
        };
    }

    /** Each anvil opens on its own special mode. */
    public static int defaultTab(RegionAnvil.Kind k) {
        return switch (k) {
            case SELENITE -> 0;
            case ARGENT, SANGUINITE -> 2;
            case HELIORITE -> 3;
        };
    }

    /** The piece's and the second item's places on each theme's screen (top-left corners). */
    public static int[] slots(RegionAnvil.Kind k) {
        return switch (k) {
            case SELENITE -> new int[]{35, 68, 88, 68};
            case ARGENT -> new int[]{38, 51, 38, 88};
            case SANGUINITE -> new int[]{39, 74, 92, 74};
            case HELIORITE -> new int[]{29, 70, 84, 70};
        };
    }

    static Item silver() {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("behemothmoon", "lunar_silver_ingot"));
    }

    // ---------------------------------------------------------------- the reckoning

    /** v2.46.0 - the Heliorite anvil is reckoning now, at its forge: only there do the alloy and the grafts take (they ask it). */
    private static final ThreadLocal<Boolean> HELIORITE = ThreadLocal.withInitial(() -> false);

    public static boolean heliorite() {
        return HELIORITE.get();
    }

    /** The vanilla anvil's result for these two items and this name, with no numeric cap: (result, raw cost, units). */
    private static Result vanilla(Player p, ItemStack left, ItemStack right, String name) {
        boolean creative = p.getAbilities().instabuild;
        p.getAbilities().instabuild = true; // the raw cost, before the "Too Expensive" threshold
        try {
            AnvilMenu calc = new AnvilMenu(0, p.getInventory(), ContainerLevelAccess.NULL);
            calc.getSlot(0).set(left.copy());
            calc.getSlot(1).set(right.copy());
            calc.setItemName(name);
            ItemStack out = calc.getSlot(2).getItem().copy();
            return new Result(out, calc.getCost(), calc.getCost(), calc.repairItemCountCost, null, left.getBaseRepairCost(), 0);
        } finally {
            p.getAbilities().instabuild = creative;
        }
    }

    public static Result compute(Player p, RegionAnvil.Kind kind, Mode mode, ItemStack left, ItemStack right, String name) {
        if (left.isEmpty()) {
            return Result.fail("piece");
        }
        boolean creative = p.getAbilities().instabuild;
        String current = left.getHoverName().getString();
        switch (mode) {
            case RENAME -> {
                if (!right.isEmpty()) {
                    return Result.fail("vider");
                }
                boolean clear = (name == null || name.isBlank()) && left.hasCustomHoverName();
                if (!clear && (name == null || name.isBlank() || name.equals(current))) {
                    return Result.fail("nom");
                }
                Result v = vanilla(p, left, ItemStack.EMPTY, clear ? "" : name);
                if (v.out.isEmpty()) {
                    return Result.fail("incompatible");
                }
                int cost = kind.thrift ? 0 : Math.min(39, v.raw);
                return new Result(v.out, v.raw, cost, 0, null, v.penalty, 0);
            }
            case RESTORE -> {
                if (!right.is(silver())) {
                    return Result.fail("lingot");
                }
                if (left.getBaseRepairCost() <= 0) {
                    return Result.fail("zero");
                }
                ItemStack out = left.copy();
                out.setRepairCost(0);
                return new Result(out, 0, 0, 1, null, left.getBaseRepairCost(), 0);
            }
            case TEMPER -> {
                if (!(right.getItem() instanceof Tempering.Plate plate)) {
                    return Result.fail(dev.behemothmoon.fusion.Fusions.aLaForge(right) ? kind == RegionAnvil.Kind.HELIORITE ? "forge" : "heliorite" : "plaque");
                }
                if (plate.rank > kind.temperMax) {
                    return Result.fail("max");
                }
                if (Tempering.category(left) == null) {
                    return Result.fail("refus");
                }
                int has = Tempering.rank(left);
                if (has >= plate.rank) {
                    return Result.fail("deja", Tempering.roman(has));
                }
                // v2.31.0 - the Heliorite anvil may skip ranks (each one skipped is paid); the Sanguinite keeps the order
                if (has != plate.rank - 1 && kind != RegionAnvil.Kind.HELIORITE) {
                    return Result.fail("ordre", Tempering.roman(has + 1));
                }
                ItemStack out = Tempering.temper(left, plate.rank);
                int raw = 0;
                for (int r = has + 1; r <= plate.rank; r++) {
                    raw += Tempering.LEVELS[r];
                }
                int cost = raw; // v2.32.0 - fixed, at every anvil
                return new Result(out, raw, cost, 1, null, left.getBaseRepairCost(), plate.rank);
            }
            default -> {
                // REPAIR, FUSION, FORGE: the vanilla combination of the two, never renamed here
                if (right.isEmpty()) {
                    return Result.fail("second");
                }
                if (mode == Mode.REPAIR && !(left.isDamaged() && left.getItem().isValidRepairItem(left, right))) {
                    return Result.fail(left.isDamaged() ? "materiau" : "intacte");
                }
                boolean fixe = dev.behemothmoon.fusion.Fusions.aLaForge(right); // v2.46.0 (Alexandre, 29/12: "obligatoirement" there, at their full price)
                if (fixe && kind != RegionAnvil.Kind.HELIORITE) {
                    return Result.fail("heliorite");
                }
                Result v;
                HELIORITE.set(mode == Mode.FORGE && kind == RegionAnvil.Kind.HELIORITE);
                try {
                    v = vanilla(p, left, right, current);
                } finally {
                    HELIORITE.set(false);
                }
                if (v.out.isEmpty() || v.raw <= 0) {
                    return Result.fail("incompatible");
                }
                ItemStack out = v.out;
                int raw = v.raw + keep(left, right, out, mode == Mode.FORGE && kind == RegionAnvil.Kind.HELIORITE);
                int cost = fixe ? raw : switch (kind) {
                    case SELENITE -> (raw + 1) / 2;
                    case HELIORITE -> (raw + 3) / 4;
                    default -> raw;
                };
                int units = v.material > 0 && kind.thrift && !right.is(dev.behemothmoon.vesh.VeshRegistre.BRAISE.get()) ? /* (the embers of Vesh are not spared) */ Math.max(1, (v.material + 1) / 2) : v.material;
                if (kind == RegionAnvil.Kind.HELIORITE) {
                    out.setRepairCost(left.getBaseRepairCost()); // the work penalty grows no more
                }
                if (cost >= 40 && kind != RegionAnvil.Kind.HELIORITE && !creative) {
                    return new Result(ItemStack.EMPTY, raw, cost, units, Component.translatable("container.repair.expensive"), v.penalty, 0);
                }
                return new Result(out, raw, cost, units, null, v.penalty, 0);
            }
        }
    }

    /** v2.31.0 - the highest level an enchantment reaches at the Heliorite anvil (Alexandre: "jusqu'à un niveau max de 10"). */
    public static final int OVERCAP = 10;

    /**
     * v2.31.0 - the levels the vanilla reckoning would cap. Everywhere, a level above the enchantment's maximum already
     * on the piece is kept (the vanilla anvil would bring a Sharpness VI back to V). At the Heliorite anvil's forge, two
     * equal levels of an enchantment with several levels go one higher than its maximum, up to 10 (Sharpness V + V =
     * VI), and a book above the maximum gives its level. Returns the extra raw cost: the vanilla price of each level
     * raised (the enchantment's weight times the new level, halved from a book).
     */
    static int keep(ItemStack left, ItemStack right, ItemStack out, boolean overcap) {
        if (out.isEmpty()) {
            return 0;
        }
        java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Integer> a = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(left);
        java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Integer> b = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(right);
        java.util.Map<net.minecraft.world.item.enchantment.Enchantment, Integer> o = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(out);
        boolean changed = false, book = right.is(net.minecraft.world.item.Items.ENCHANTED_BOOK);
        int extra = 0;
        for (var en : o.keySet()) {
            int l = a.getOrDefault(en, 0), r = b.getOrDefault(en, 0), now = o.get(en);
            int want = Math.max(now, l);
            if (overcap && en.getMaxLevel() > 1 && r > 0) {
                want = Math.max(want, Math.min(OVERCAP, l == r ? l + 1 : Math.max(l, r)));
            }
            if (want > now) {
                o.put(en, want);
                changed = true;
                if (want > l) {
                    int weight = switch (en.getRarity()) {
                        case COMMON -> 1;
                        case UNCOMMON -> 2;
                        case RARE -> 4;
                        case VERY_RARE -> 8;
                    };
                    extra += Math.max(1, (book ? weight / 2 : weight)) * want;
                }
            }
        }
        if (changed) {
            net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(o, out);
        }
        return extra;
    }

    /** What the screen calls the piece (selenite's repair tab: "Tool", "Weapon", "Armour"). */
    public static String pieceKind(ItemStack s) {
        Item i = s.getItem();
        return i instanceof ArmorItem ? "armure" : i instanceof SwordItem ? "arme" : i instanceof TieredItem ? "outil" : "piece";
    }

    /** What the second item is to the fusion. */
    public static String secondKind(ItemStack left, ItemStack right) {
        if (right.getItem() instanceof EnchantedBookItem) {
            return "livre";
        }
        if (!left.isEmpty() && right.is(left.getItem())) {
            return "meme";
        }
        if (!left.isEmpty() && left.getItem().isValidRepairItem(left, right)) {
            return "reparation";
        }
        return right.isEmpty() ? "vide" : "objet";
    }

    // ---------------------------------------------------------------- the action (server)

    /** One action of an open regional anvil's screen: checked again from scratch, applied once. */
    public static void act(ServerPlayer p, int containerId, int stateId, int tab, String name, boolean confirm) {
        if (!(p.containerMenu instanceof AtelierMenu m) || m.containerId != containerId || !m.stillValid(p)) {
            return;
        }
        Mode[] modes = modes(m.kind);
        if (tab < 0 || tab >= modes.length) {
            return;
        }
        if (stateId != m.getStateId()) {
            m.sendAllDataToRemote(); // a stale preview: refreshed, nothing done
            return;
        }
        Mode mode = modes[tab];
        ItemStack left = m.input.getItem(0);
        ItemStack right = m.input.getItem(1);
        Result r = compute(p, m.kind, mode, left, right, name);
        if (!r.ok()) {
            p.displayClientMessage(r.error == null ? Component.translatable("behemothmoon.atelier.err.incompatible") : r.error, true);
            return;
        }
        if (mode == Mode.TEMPER && r.rank >= 3 && Tempering.rank(left) < 3 && !confirm) {
            return; // the specialization is confirmed on the screen before anything is spent
        }
        boolean creative = p.getAbilities().instabuild;
        if (!creative && p.experienceLevel < r.cost) {
            p.displayClientMessage(Component.translatable("behemothmoon.atelier.err.niveaux", r.cost), true);
            return;
        }
        float breakChance = ForgeHooks.onAnvilRepair(p, r.out, left.copy(), right.copy());
        m.input.setItem(0, r.out.copy());
        if (mode != Mode.RENAME) {
            if (right.getItem() instanceof dev.behemothmoon.fusion.Fusions.Greffon) { // (it serves five weapons, and stays on the anvil till then)
                m.input.setItem(1, dev.behemothmoon.fusion.Fusions.Greffon.servi(right));
            } else if (r.material > 0 && right.getCount() > r.material) {
                right.shrink(r.material);
                m.input.setItem(1, right);
            } else {
                m.input.setItem(1, ItemStack.EMPTY);
            }
        }
        if (!creative && r.cost > 0) {
            p.giveExperienceLevels(-r.cost);
        }
        m.access.execute((level, pos) -> {
            BlockState s = level.getBlockState(pos);
            RegionAnvil.strike(level, pos);
            if (!creative && m.kind.life > 0 && s.getBlock() instanceof RegionAnvil.AnvilBlock && p.getRandom().nextFloat() < breakChance / m.kind.life) {
                int w = s.getValue(RegionAnvil.USURE);
                if (w >= 2) {
                    level.removeBlock(pos, false);
                    level.levelEvent(1029, pos, 0);
                    return;
                }
                level.setBlock(pos, s.setValue(RegionAnvil.USURE, w + 1), 2);
            }
            level.levelEvent(1030, pos, 0);
            if (mode == Mode.TEMPER) {
                level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.3F);
            }
        });
        m.broadcastChanges();
    }
}
