package dev.linkedcrafting;

import dev.linkedcrafting.storage.ItemKey;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;

import java.util.Map;

/** The advancements given by what the player does at the table (the files are made by tools/make_advancements.py). */
public final class ModAdvancements {

    /** Storage blocks linked to one table for "Spider's Web". */
    public static final int WEB_BLOCKS = 10;
    /** Different items within reach of one table for "Everything at Hand". */
    public static final int LIBRARY_ITEMS = 250;

    private ModAdvancements() {
    }

    /** What an open table reaches. */
    public static void storage(ServerPlayer player, int blocks, Map<ItemKey, Long> totals) {
        if (blocks > 0) {
            award(player, "linked");
        }
        if (blocks >= WEB_BLOCKS) {
            award(player, "web");
        }
        if (totals.size() >= LIBRARY_ITEMS && totals.keySet().stream().map(k -> k.toStack(1).getItem()).distinct().count() >= LIBRARY_ITEMS) {
            award(player, "library");
        }
    }

    public static void award(Player player, String name) {
        if (!(player instanceof ServerPlayer sp) || sp instanceof FakePlayer || sp.getServer() == null) {
            return;
        }
        Advancement advancement = sp.getServer().getAdvancements().getAdvancement(new ResourceLocation(LinkedCrafting.MOD_ID, name));
        if (advancement != null && !sp.getAdvancements().getOrStartProgress(advancement).isDone()) {
            for (String criterion : advancement.getCriteria().keySet()) {
                sp.getAdvancements().award(advancement, criterion);
            }
        }
    }
}
