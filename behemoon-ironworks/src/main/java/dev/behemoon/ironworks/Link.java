package dev.behemoon.ironworks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** A chest remembered by an Ender Link: its dimension, its place, its name. */
public record Link(ResourceLocation dimension, BlockPos pos, Component name) {

    public static Link of(Level level, BlockPos pos, Component name) {
        return new Link(level.dimension().location(), pos.immutable(), name);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dimension", dimension.toString());
        tag.putLong("Pos", pos.asLong());
        tag.putString("Name", Component.Serializer.toJson(name));
        return tag;
    }

    @Nullable
    public static Link read(@Nullable CompoundTag tag) {
        ResourceLocation dimension = tag == null ? null : ResourceLocation.tryParse(tag.getString("Dimension"));
        if (dimension == null || !tag.contains("Pos")) {
            return null;
        }
        Component name = null;
        try {
            name = Component.Serializer.fromJson(tag.getString("Name"));
        } catch (RuntimeException ignored) {
            // a name that cannot be read is only a name
        }
        return new Link(dimension, BlockPos.of(tag.getLong("Pos")), name == null ? Component.literal("?") : name);
    }

    @Nullable
    public ServerLevel level(MinecraftServer server) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
    }

    /** The block entity, if its chunk is loaded: nothing is ever loaded for it. */
    @Nullable
    public BlockEntity find(MinecraftServer server) {
        ServerLevel level = level(server);
        return level != null && level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
    }

    @Nullable
    public IItemHandler handler(MinecraftServer server, BlockEntity from) {
        BlockEntity entity = find(server);
        return entity == null || entity == from ? null : handlerOf(entity);
    }

    @Nullable
    public static IItemHandler handlerOf(BlockEntity entity) {
        IItemHandler handler = entity.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        return handler != null ? handler : entity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null);
    }

    /** "Heliorite Chest (12, 64, -8, the_nether)" */
    public MutableComponent describe() {
        return Component.empty().append(name).append(" (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ", " + dimension.getPath() + ")");
    }
}
