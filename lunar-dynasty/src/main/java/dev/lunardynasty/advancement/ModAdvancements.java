package dev.lunardynasty.advancement;

import dev.lunardynasty.LunarDynasty;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerPlayer;

/** Advancements granted from code (their JSON uses a single "minecraft:impossible" criterion named "code"). */
public final class ModAdvancements {
    public static final String ENDERITE_SET = "enderite_samurai_set";
    public static final String VOID_STEP = "void_step";
    public static final String BEHEMOTH_MOON_SET = "behemoth_samurai_set";

    private ModAdvancements() {
    }

    public static void award(ServerPlayer player, String name) {
        Advancement adv = player.server.getAdvancements().getAdvancement(LunarDynasty.id(name));
        if (adv == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criterion);
            }
        }
    }
}
