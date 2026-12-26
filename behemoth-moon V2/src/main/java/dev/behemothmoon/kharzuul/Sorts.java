package dev.behemothmoon.kharzuul;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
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

/**
 * What his blows look like: one small message when each begins, and every client draws it by itself until it ends. (They used to be
 * clouds of particles sent one by one, twenty times a second.)
 */
public record Sorts(byte genre, long debut, double x, double y, double z, float[] v) {

    /** Radius, ticks until the blow. */
    public static final int MARQUE = 0;
    /** Blocks per second, last radius, height of the fire. */
    public static final int ONDE = 1;
    /** Direction (degrees), blocks per second, length, half width, ticks before it runs, ticks it burns. */
    public static final int VEINE = 2;
    /** Speed (three, blocks per tick), ticks, number; 1 in the last: a ball of fire. */
    public static final int TRAIT = 3;
    /** Radius, ticks until it falls, turn of the sky it comes from (degrees). */
    public static final int METEORE = 4;
    /** Size. */
    public static final int ECLAIR = 5;
    /** Strength. */
    public static final int IMPACT = 6;
    /** Safe radius, ticks before it closes, ticks it lasts. */
    public static final int EFFONDREMENT = 7;
    /** Number of the arrow that has struck something. */
    public static final int FIN = 8;
    /** Radius, height, ticks before, ticks it burns. */
    public static final int COLONNE = 9;
    /** Direction (degrees). */
    public static final int CLAQUE = 10;
    /** Direction (degrees), length, half width, ticks before, ticks the ground stays open. */
    public static final int LAME = 11;
    /** Normal (three), radius, ticks. */
    public static final int PORTE = 12;
    /** Numbers of the creatures tied to his heart. */
    public static final int LIENS = 13;
    /** Blocks per second, last radius: the wave of the hammer. */
    public static final int RAZ = 14;
    /** Strength: a burst of his own fire (change of phase). */
    public static final int ECLAT = 15;
    /** Radius of the arc, its width (degrees), direction (degrees), height. */
    public static final int COUPE = 16;
    /** Where his arm comes out: the way out (three), ticks, his number, which arm (1 right, 2 left), where it goes in (three, his own axes), radius. */
    public static final int PASSAGE = 18;
    /** How hard he fights here: all that is his takes the colour of it. */
    public static final int NIVEAU = 17;

    public static void envoyer(ServerLevel w, Vec3 c, int genre, double... v) {
        float[] f = new float[v.length];
        for (int i = 0; i < f.length; i++) {
            f[i] = (float) v[i];
        }
        Sorts s = new Sorts((byte) genre, w.getGameTime(), c.x, c.y, c.z, f);
        for (ServerPlayer p : w.players()) {
            if (p.distanceToSqr(c) < 144 * 144 && !KharZuul.ESSAI.contains(p)) {
                BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), s);
            }
        }
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Sorts.class, Sorts::encode, Sorts::decode, Sorts::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    void encode(FriendlyByteBuf b) {
        b.writeByte(genre);
        b.writeVarLong(debut);
        b.writeDouble(x);
        b.writeDouble(y);
        b.writeDouble(z);
        b.writeByte(v.length);
        for (float f : v) {
            b.writeFloat(f);
        }
    }

    static Sorts decode(FriendlyByteBuf b) {
        byte g = b.readByte();
        long t = b.readVarLong();
        double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
        float[] v = new float[Math.min(64, b.readUnsignedByte())];
        for (int i = 0; i < v.length; i++) {
            v[i] = b.readFloat();
        }
        return new Sorts(g, t, x, y, z, v);
    }

    static void handle(Sorts m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.fx.KharZuulScene.recevoir(m)));
        ctx.get().setPacketHandled(true);
    }

    public Vec3 lieu() {
        return new Vec3(x, y, z);
    }

    public float v(int i) {
        return i < v.length ? v[i] : 0;
    }
}
