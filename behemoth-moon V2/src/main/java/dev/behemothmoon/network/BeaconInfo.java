package dev.behemothmoon.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** What the Meteor Beacon menu shows. Texts are built client-side, so they are in the player's language. */
public record BeaconInfo(BlockPos pos, int layers, double power, int range, int intervalTicks, float damage, int shots,
                         boolean enabled, boolean silent, boolean roofed, List<Material> materials) {

    public record Material(ResourceLocation block, int count, double value) {
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(layers);
        buf.writeDouble(power);
        buf.writeVarInt(range);
        buf.writeVarInt(intervalTicks);
        buf.writeFloat(damage);
        buf.writeVarInt(shots);
        buf.writeBoolean(enabled);
        buf.writeBoolean(silent);
        buf.writeBoolean(roofed);
        buf.writeVarInt(materials.size());
        for (Material m : materials) {
            buf.writeResourceLocation(m.block());
            buf.writeVarInt(m.count());
            buf.writeDouble(m.value());
        }
    }

    public static BeaconInfo decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int layers = buf.readVarInt();
        double power = buf.readDouble();
        int range = buf.readVarInt();
        int interval = buf.readVarInt();
        float damage = buf.readFloat();
        int shots = buf.readVarInt();
        boolean enabled = buf.readBoolean();
        boolean silent = buf.readBoolean();
        boolean roofed = buf.readBoolean();
        int n = buf.readVarInt();
        List<Material> materials = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            materials.add(new Material(buf.readResourceLocation(), buf.readVarInt(), buf.readDouble()));
        }
        return new BeaconInfo(pos, layers, power, range, interval, damage, shots, enabled, silent, roofed, materials);
    }
}
