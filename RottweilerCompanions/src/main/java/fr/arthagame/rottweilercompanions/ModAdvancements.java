package fr.arthagame.rottweilercompanions;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Succès du mod : tous (sauf la racine) utilisent le critère « done » de type minecraft:impossible, accordé par le code. */
public final class ModAdvancements {
    private ModAdvancements() {}

    public static void award(ServerPlayer player, String id) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        Advancement advancement = server.getAdvancements().getAdvancement(new ResourceLocation(RottweilerCompanions.MOD_ID, id));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }
}
