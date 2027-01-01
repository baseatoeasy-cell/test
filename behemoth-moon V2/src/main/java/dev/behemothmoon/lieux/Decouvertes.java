package dev.behemothmoon.lieux;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** v2.51.0 - the places a traveller has found: their name is shown the first time he walks into each kind, and they count for the advancements. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Decouvertes {
    private static final String CLE = "behemothmoon_lieux";

    private Decouvertes() {
    }

    @SubscribeEvent
    public static void marcher(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer j) || (j.tickCount + j.getId()) % 20 != 0 || j.isSpectator()
                || !(j.level() instanceof ServerLevel l) || !l.dimension().equals(Behemoon.LEVEL)) {
            return;
        }
        int x = j.getBlockX(), z = j.getBlockZ();
        for (Lieu o : Lieux.sur(Lieux.Monde.de(l), x - 2, z - 2, x + 2, z + 2, null)) {
            double y = j.getY() - o.y;
            if (o.plan != null && (y < o.plan.y0 - 2 || y > o.plan.y0 + o.plan.haut + 3)) {
                continue; // (walking over a hidden refuge tells nothing of it)
            }
            if (o.genre.sol == Genre.Sol.SOUS_ILE && y > -4) {
                continue;
            }
            trouver(j, o);
        }
    }

    private static Set<String> connus(Player j) {
        CompoundTag t = j.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        Set<String> s = new HashSet<>();
        for (Tag n : t.getList(CLE, Tag.TAG_STRING)) {
            s.add(n.getAsString());
        }
        return s;
    }

    private static void trouver(ServerPlayer j, Lieu o) {
        String nom = o.plan == null ? o.genre == Genre.ARRIVEE ? "arrivee" : "village" : o.genre.plans.length == 1 ? o.genre.cle() : Lieux.court(o.plan.nom);
        Set<String> s = connus(j);
        if (!s.add(nom)) {
            return;
        }
        CompoundTag d = j.getPersistentData(), t = d.getCompound(Player.PERSISTED_NBT_TAG);
        ListTag l = t.getList(CLE, Tag.TAG_STRING);
        l.add(StringTag.valueOf(nom));
        t.put(CLE, l);
        d.put(Player.PERSISTED_NBT_TAG, t);
        if (o.genre != Genre.THALVEN) { // (that cave keeps its own surprise)
            j.displayClientMessage(Component.translatable("behemothmoon.lieu." + nom), true);
        }
        switch (o.genre.pays) {
            case VAL -> {
                if (o.genre.sol == Genre.Sol.VILLAGE) {
                    ModTriggers.award(j, "village_du_val");
                }
                if (tous(s, List.of(Genre.PETIT_VAL))) {
                    ModTriggers.award(j, "lieux_du_val");
                }
            }
            case LEGION -> {
                ModTriggers.award(j, "place_forte");
                if (o.genre == Genre.CHATEAU) {
                    ModTriggers.award(j, "chateau_du_chef");
                }
                if (tous(s, List.of(Genre.CHATEAU, Genre.BAGNE, Genre.BASTION, Genre.FUSEAU, Genre.FOSSE, Genre.PORT, Genre.CAMP, Genre.MINE, Genre.AVANT_POSTE, Genre.PUITS_ABANDONNE, Genre.TOUR, Genre.NAVIRE))) {
                    ModTriggers.award(j, "lieux_de_la_legion");
                }
            }
            default -> {
                if (o.genre == Genre.CAMPEMENT || o.genre == Genre.GRAND_CERCLE) {
                    ModTriggers.award(j, "campement_du_croissant");
                }
                if (o.genre == Genre.REFUGE) {
                    ModTriggers.award(j, "refuge_du_croissant");
                }
                if (tous(s, List.of(Genre.MINE_DU_CROISSANT, Genre.REFUGE, Genre.GRAND_CERCLE, Genre.CAMPEMENT, Genre.CHANTIER, Genre.PONTON, Genre.PETIT_CROISSANT, Genre.RADEAU))) {
                    ModTriggers.award(j, "lieux_du_croissant");
                }
            }
        }
    }

    private static boolean tous(Set<String> s, List<Genre> l) {
        for (Genre g : l) {
            if (g.plans.length == 1) {
                if (!s.contains(g.cle())) {
                    return false;
                }
            } else {
                for (String p : g.plans) {
                    if (!s.contains(Lieux.court(p))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
