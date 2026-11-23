package dev.thievestides.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Turrets of the Sentinelles mod set on the decks of a captured ship. They are real blocks the whole time: while she
 * sails, each one is moved block by block to keep its place on her deck, so it keeps working (aiming, firing) under
 * way. Sentinelles is optional and only reached by reflection (its per-player turret count follows the moves).
 */
final class DeckGuns {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private DeckGuns() {}

    static boolean carried(BlockState s) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
        return id != null && "sentinelles".equals(id.getNamespace()) && s.hasBlockEntity();
    }

    /** Sentinelles 1.5.1+: a carried turret is drawn by the ship (smoothly), not at its block. */
    static BlockState carriedState(BlockState s, boolean carried) {
        for (net.minecraft.world.level.block.state.properties.Property<?> p : s.getProperties()) {
            if (p.getName().equals("carried") && p instanceof net.minecraft.world.level.block.state.properties.BooleanProperty b) return s.setValue(b, carried);
        }
        return s;
    }

    static Rotation inverse(Rotation r) {
        return switch (r) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> r;
        };
    }

    /** Takes the block away without dropping anything. @return its block entity data. */
    @Nullable
    static CompoundTag lift(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        CompoundTag tag = be != null ? be.saveWithoutMetadata() : null;
        unregister(level, pos, be);
        level.removeBlockEntity(pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
        return tag;
    }

    /** Puts the block down with its data. */
    static void put(ServerLevel level, BlockPos pos, BlockState state, @Nullable CompoundTag tag) {
        level.setBlock(pos, state, FLAGS);
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null && tag != null) {
            be.load(tag);
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
        register(level, pos, be);
    }

    static void move(ServerLevel level, BlockPos from, BlockPos to, BlockState state) {
        CompoundTag tag = lift(level, from);
        put(level, to, state, tag);
    }

    // ---- Sentinelles' turret registry (per-player limits): keep it in step with the moves

    private static boolean looked;
    private static Method get, add, remove, owner, type;

    private static boolean bridge() {
        if (!looked) {
            looked = true;
            try {
                Class<?> registry = Class.forName("dev.sentinelles.turret.TurretRegistry");
                Class<?> turret = Class.forName("dev.sentinelles.turret.TurretBlockEntity");
                Class<?> turretType = Class.forName("dev.sentinelles.turret.TurretType");
                get = registry.getMethod("get", ServerLevel.class);
                add = registry.getMethod("add", UUID.class, net.minecraft.world.level.Level.class, BlockPos.class, turretType);
                remove = registry.getMethod("remove", UUID.class, net.minecraft.world.level.Level.class, BlockPos.class);
                owner = turret.getMethod("owner");
                type = turret.getMethod("type");
            } catch (ReflectiveOperationException | LinkageError e) {
                get = null;
            }
        }
        return get != null;
    }

    private static void unregister(ServerLevel level, BlockPos pos, @Nullable BlockEntity be) {
        if (be == null || !bridge() || !owner.getDeclaringClass().isInstance(be)) return;
        try {
            Object who = owner.invoke(be);
            if (who != null) remove.invoke(get.invoke(null, level), who, level, pos);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private static void register(ServerLevel level, BlockPos pos, @Nullable BlockEntity be) {
        if (be == null || !bridge() || !owner.getDeclaringClass().isInstance(be)) return;
        try {
            Object who = owner.invoke(be);
            if (who != null) add.invoke(get.invoke(null, level), who, level, pos, type.invoke(be));
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
