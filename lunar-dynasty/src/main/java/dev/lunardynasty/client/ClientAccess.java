package dev.lunardynasty.client;

import dev.lunardynasty.item.SamuraiArmorItem;
import dev.lunardynasty.item.SamuraiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** Client-only helpers (only called from client code paths such as tooltips and renderers). */
public final class ClientAccess {
    private ClientAccess() {
    }

    public static int wornPieces(SamuraiTheme theme) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : SamuraiArmorItem.countWorn(mc.player, theme);
    }

    /** True while the Behemoth Moon is up and the player is in the Overworld. */
    public static boolean behemothMoonHere() {
        Minecraft mc = Minecraft.getInstance();
        return ClientMoonState.active() && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
    }
}
