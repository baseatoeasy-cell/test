package dev.thievestides;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.UUID;

/** Behemoon : Paliers (the tiers of the modpack), read by reflection: without it, nothing changes here. */
public final class PaliersLink {
    /** The damage bonuses Paliers puts on a mob's attack damage: ordinary mob, boss. */
    private static final UUID MOB = UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e02");
    private static final UUID BOSS = UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e04");
    private static Method tier;
    private static boolean resolved;

    private PaliersLink() {}

    /** His tier (0 Beginner ... 2 Expert ...), or -1 without Paliers. */
    public static int tier(ServerPlayer player) {
        if (!resolved) {
            resolved = true;
            if (ModList.get().isLoaded("paliers")) {
                try {
                    tier = Class.forName("dev.behemoon.paliers.logic.Progression").getMethod("tier", ServerPlayer.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    com.mojang.logging.LogUtils.getLogger().warn("Thieves of the Tides: could not read the tiers of Paliers, raids come for everyone ({})", e.toString());
                }
            }
        }
        if (tier == null) return -1;
        try {
            return (Integer) tier.invoke(null, player);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return -1;
        }
    }

    /** Do pirate raids come for this player yet? */
    public static boolean raidsAllowed(ServerPlayer player) {
        int t = tier(player);
        return t < 0 || t >= PiratesConfig.RAIDS_FROM_PALIER.get();
    }

    /** What the bullets of a levelled sailor are worth: the same bonus as his blows (1 = no level). */
    public static float gunScale(LivingEntity shooter) {
        AttributeInstance attack = shooter.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) return 1.0F;
        double bonus = 0;
        for (UUID id : new UUID[]{MOB, BOSS}) {
            AttributeModifier m = attack.getModifier(id);
            if (m != null) bonus += m.getAmount();
        }
        return (float) (1.0 + Math.max(0, bonus));
    }
}
