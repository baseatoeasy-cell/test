package dev.behemothmoon.vesh;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * The moon of Vesh as one player sees it: when it rose (game time; -1: it is not there), when it breaks (-1: it holds), how many of its
 * anchors are broken for him, and how far his night is (0: nothing asked of him, 1: the anchors, 2: the right arm, 3: won, 4: lost).
 */
public record EtatVesh(long lever, long brise, int ancres, int acte) {

    public static final int RIEN = 0, ANCRES = 1, BRAS = 2, GAGNE = 3, PERDU = 4;
    public static final EtatVesh AUCUN = new EtatVesh(-1, -1, 0, RIEN);

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, EtatVesh.class, EtatVesh::encode, EtatVesh::decode, EtatVesh::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    void envoyer(ServerPlayer p) {
        BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), this);
    }

    void encode(FriendlyByteBuf b) {
        b.writeLong(lever);
        b.writeLong(brise);
        b.writeByte(ancres);
        b.writeByte(acte);
    }

    static EtatVesh decode(FriendlyByteBuf b) {
        return new EtatVesh(b.readLong(), b.readLong(), b.readByte(), b.readByte());
    }

    static void handle(EtatVesh m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.fx.VeshCiel.recevoir(m)));
        ctx.get().setPacketHandled(true);
    }
}
