package dev.behemothmoon.ronde;

import dev.behemothmoon.ronde.PierreDeRonde.Entite;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/** v2.41.0 - the round stone's menu: what it shows (25), what is chosen in it (26). */
public final class RondeReseau {

    /** The orders as they are set, or: trace the way, forget it, send everyone back to his place alive. */
    public static final int REGLER = 0, TRACER = 1, OUBLIER = 2, RELEVER = 3;

    private static SimpleChannel canal;

    private RondeReseau() {
    }

    public static void register(SimpleChannel c, int id) {
        canal = c;
        c.registerMessage(id, Page.class, Page::ecrire, Page::lire, Page::recevoir, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        c.registerMessage(id + 1, Choix.class, Choix::ecrire, Choix::lire, Choix::recevoir, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void ouvrir(ServerPlayer p, Entite e) {
        canal.send(PacketDistributor.PLAYER.with(() -> p), page(e, true));
        Traces.montrer(p);
    }

    private static Page page(Entite e, boolean ouvre) {
        return new Page(e.getBlockPos(), e.camp(), ouvre, e.ordres(), e.soldats.size(), e.morts.size(), e.sansPlace, e.coince, e.coinceOu);
    }

    /** Asked by the client's menu. */
    public static void envoyer(BlockPos p, int quoi, CompoundTag ordres) {
        canal.sendToServer(new Choix(p, quoi, ordres));
    }

    public record Page(BlockPos pierre, int camp, boolean ouvre, CompoundTag ordres, int presents, int attendus, int sansPlace, int coince, int coinceOu) {
        void ecrire(FriendlyByteBuf b) {
            b.writeBlockPos(pierre).writeByte(camp).writeBoolean(ouvre);
            b.writeNbt(ordres);
            b.writeVarInt(presents);
            b.writeVarInt(attendus);
            b.writeByte(sansPlace);
            b.writeByte(coince);
            b.writeVarInt(coinceOu);
        }

        static Page lire(FriendlyByteBuf b) {
            return new Page(b.readBlockPos(), b.readByte(), b.readBoolean(), b.readNbt(), b.readVarInt(), b.readVarInt(), b.readByte(), b.readByte(), b.readVarInt());
        }

        static void recevoir(Page m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.RondeEcran.recevoir(m)));
            c.get().setPacketHandled(true);
        }
    }

    public record Choix(BlockPos pierre, int quoi, CompoundTag ordres) {
        void ecrire(FriendlyByteBuf b) {
            b.writeBlockPos(pierre).writeByte(quoi);
            b.writeNbt(ordres);
        }

        static Choix lire(FriendlyByteBuf b) {
            return new Choix(b.readBlockPos(), b.readByte(), b.readNbt());
        }

        static void recevoir(Choix m, Supplier<NetworkEvent.Context> c) {
            ServerPlayer p = c.get().getSender();
            c.get().enqueueWork(() -> {
                if (p == null || !p.isCreative() || m.ordres == null || p.distanceToSqr(Vec3.atCenterOf(m.pierre)) > 24 * 24 || !p.level().isLoaded(m.pierre)
                        || !(p.level().getBlockEntity(m.pierre) instanceof Entite e)) {
                    return;
                }
                e.ordonner(m.ordres);
                switch (m.quoi) {
                    case TRACER -> Traces.commencer(p, e);
                    case OUBLIER -> e.points.clear();
                    case RELEVER -> e.releverTout();
                    default -> {
                    }
                }
                e.change();
                e.veiller(p.serverLevel()); // (at once: he sees them come and go as he chooses)
                Traces.montrer(p);
                if (m.quoi != TRACER) {
                    canal.send(PacketDistributor.PLAYER.with(() -> p), page(e, false));
                }
            });
            c.get().setPacketHandled(true);
        }
    }
}
