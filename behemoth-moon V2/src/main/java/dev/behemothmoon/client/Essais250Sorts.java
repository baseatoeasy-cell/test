package dev.behemothmoon.client;

import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.sorts.Parchemins;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.gui.arcane_anvil.ArcaneAnvilMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** v2.46.0 - test code only: the bosses' spells cast for good from their scrolls, with Iron's Spells. */
final class Essais250Sorts {

    private Essais250Sorts() {
    }

    static void sorts(MinecraftServer server) {
        SkyShots.say239(server, q -> {
            var p = Essais250.p;
            Essais250.nu();
            String[] m = {"thalven_geode", "korvath_ingot", "ysmera_sun", "legion_scale", "khar_zuul_meteor"};
            for (Tenue t : Tenue.values()) {
                var s = Parchemins.sort(t);
                ItemStack r = Essais.craft(Essais.it(m[t.ordinal()]), Essais.it("heliorite"), Essais.it("irons_spellbooks:legendary_ink"), Essais.it("minecraft:paper"));
                var d = r.isEmpty() ? null : ISpellContainer.get(r).getSpellAtIndex(0);
                Essais250.ok(d != null && d.getSpell() == s && d.getLevel() == 1, t + ": crafted " + r.getHoverName().getString() + " " + r.getTag());
                Essais250.log(s.getSpellId() + ": rarity " + s.getRarity(1) + ", mana " + s.getManaCost(1) + ", rest " + s.getSpellCooldown() / 20 + " s, cast " + s.getCastTime(1) + ", on " + s.isEnabled() + ", loot " + s.allowLooting() + ", forge " + s.allowCrafting()
                        + ", school " + s.getSchoolType().getId() + ", max " + s.getMaxLevel() + ", icon " + s.getSpellIconResource());
                ArcaneAnvilMenu a = new ArcaneAnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(Essais250.w, p.blockPosition()));
                a.getSlot(0).set(Parchemins.de(t, 1));
                a.getSlot(1).set(Essais.it("irons_spellbooks:legendary_ink"));
                ItemStack o = a.getSlot(2).getItem();
                var e = o.isEmpty() ? null : ISpellContainer.get(o).getSpellAtIndex(0);
                Essais250.ok(e != null && e.getSpell() == s && e.getLevel() == 2, "arcane anvil, with legendary ink: level " + (e == null ? "none" : e.getLevel()));
                a.getSlot(0).set(ItemStack.EMPTY);
                a.getSlot(1).set(ItemStack.EMPTY);
            }
            Essais250.log("a scroll says: " + Essais250.bulle(Parchemins.de(Tenue.KHAR_ZUUL, 3)));
            p.getInventory().setItem(20, Parchemins.de(Tenue.KHAR_ZUUL, 1));
        }, 6);
        SkyShots.STEPS.add(mc -> {
            var s = new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player);
            mc.setScreen(s);
            SkyShots.keepScreen = true;
            Essais249.souris(mc, s.getGuiLeft() + 16 + 36, s.getGuiTop() + 92 + 18);
            return 6;
        });
        Essais250.photo("sort_bulle");
        Essais250.ferme();
        for (Tenue t : Tenue.values()) {
            List<LivingEntity> l = new ArrayList<>();
            SkyShots.say239(server, q -> {
                var p = Essais250.p;
                Essais250.sol(16);
                Essais250.nu();
                l.clear();
                l.add(Essais250.cible(0, 9, 4000));
                l.add(Essais250.cible(2.2, 10, 4000));
                l.add(Essais250.cible(-2.2, 10.5, 4000));
                l.add(Essais250.cible(0, 22, 4000));
                SkyShots.look(server, Vec3.atBottomCenterOf(Essais250.o), Vec3.atBottomCenterOf(Essais250.o).add(0, 1.0, 9));
                p.setItemInHand(InteractionHand.MAIN_HAND, Parchemins.de(t, 1));
            }, 20);
            SkyShots.say239(server, q -> {
                var p = Essais250.p;
                var r = p.gameMode.useItem(p, Essais250.w, p.getMainHandItem(), InteractionHand.MAIN_HAND);
                Essais250.log(t + " cast from the scroll: " + r + ", casting " + MagicData.getPlayerMagicData(p).isCasting());
            }, t == Tenue.LEGION ? 4 : Parchemins.sort(t).getCastTime(1) + 3);
            Essais250.hud(false);
            for (int i = 0; i < 4; i++) {
                Essais250.photo("sort_" + t.id + "_" + i);
                SkyShots.STEPS.add(mc -> 3);
            }
            Essais250.hud(true);
            SkyShots.say239(server, q -> {
            }, 40);
            SkyShots.say239(server, q -> {
                List<String> v = l.stream().map(e -> String.format("%.0f", 4000 - e.getHealth())).toList();
                Essais250.ok(l.get(0).getHealth() < 3830 && l.get(0).getHealth() > 3600, t + ": lost " + v + " (in front, beside, beside, far), scroll left " + Essais250.p.getMainHandItem() + ", rest " + MagicData.getPlayerMagicData(Essais250.p).getPlayerCooldowns().isOnCooldown(Parchemins.sort(t)));
                l.forEach(LivingEntity::discard);
            }, 6);
        }
        SkyShots.say239(server, q -> Essais250.ok(Essais250.fait("sort_de_boss") && Essais250.fait("cinq_sorts"), "advancements " + Essais250.fait("sort_de_boss") + " " + Essais250.fait("cinq_sorts")), 4);
    }
}
