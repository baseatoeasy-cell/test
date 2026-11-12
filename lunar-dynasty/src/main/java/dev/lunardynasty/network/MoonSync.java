package dev.lunardynasty.network;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.compat.BehemothMoonCompat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/** Tells clients when the Behemoth Moon rises or sets (checked once per second). */
@Mod.EventBusSubscriber(modid = LunarDynasty.MOD_ID)
public final class MoonSync {
    private static boolean lastSent;
    private static int timer;

    private MoonSync() {
    }

    private static boolean current(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld != null && BehemothMoonCompat.isBehemothMoon(overworld);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++timer < 20) {
            return;
        }
        timer = 0;
        boolean now = current(event.getServer());
        if (now != lastSent) {
            lastSent = now;
            ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new MoonStatePacket(now));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MoonStatePacket(current(player.server)));
        }
    }
}
