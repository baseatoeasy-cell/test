package dev.lunardynasty.network;

import dev.lunardynasty.client.ClientMoonState;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Server -> client: is the Behemoth Moon up (in the Overworld)? Used to make the Behemoth set glow brighter. */
public record MoonStatePacket(boolean active) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
    }

    public static MoonStatePacket decode(FriendlyByteBuf buf) {
        return new MoonStatePacket(buf.readBoolean());
    }

    public static void handle(MoonStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ClientMoonState.set(msg.active());
    }
}
