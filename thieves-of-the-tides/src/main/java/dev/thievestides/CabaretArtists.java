package dev.thievestides;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Paying the cabaret's singers and dancers in doubloons. */
public final class CabaretArtists {
    public static final int SINGER = 0, DANCER = 1;
    public static final int SINGER_PRICE = 10, DANCER_PRICE = 15;
    /** Their names (made up). */
    public static final String[] NAMES = {"Rosalía", "Marisol", "Céleste", "Zélie", "Isabela", "Nayeli", "Ondine", "Perla", "Esmeralda", "Coralie",
            "Solène", "Ambre", "Luna", "Inès", "Maëlys", "Carmen",
            "Louna", "Daisy", "Estelle", "Megan", "Lana", "Mia K", "Sabrina"};

    private CabaretArtists() {}

    public static int doubloons(ServerPlayer player) {
        int n = 0;
        for (ItemStack s : player.getInventory().items) if (s.is(ThievesTides.DOUBLOON.get())) n += s.getCount();
        return n;
    }

    /** Takes n doubloons from the player's inventory (false if he has not got them: nothing taken). */
    public static boolean take(ServerPlayer player, int n) {
        if (player.isCreative()) return true;
        if (doubloons(player) < n) return false;
        for (ItemStack s : player.getInventory().items) {
            if (n <= 0) break;
            if (!s.is(ThievesTides.DOUBLOON.get())) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k);
            n -= k;
        }
        player.getInventory().setChanged();
        return true;
    }
}
