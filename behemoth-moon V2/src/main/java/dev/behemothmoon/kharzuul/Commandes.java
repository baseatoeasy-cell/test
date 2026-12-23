package dev.behemothmoon.kharzuul;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.behemothmoon.block.VeilleBlock;
import dev.behemothmoon.boussole.Boussole;
import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;

/** To try him from one end to the other: /behemothmoon kharzuul arene | trone | phase (1 to 6) | vaincre. */
public final class Commandes {

    private static final int RAYON = 46;

    private Commandes() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> noeud() {
        return Commands.literal("kharzuul")
                .then(Commands.literal("arene").executes(c -> arene(c.getSource())))
                .then(Commands.literal("trone").executes(c -> trone(c.getSource())))
                .then(Commands.literal("phase").then(Commands.argument("phase", IntegerArgumentType.integer(1, 6)).executes(c -> phase(c.getSource(), IntegerArgumentType.getInteger(c, "phase")))))
                .then(Commands.literal("vaincre").executes(c -> vaincre(c.getSource())));
    }

    private static KharZuul roi(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(KharZuul.class, new AABB(p.blockPosition()).inflate(110), k -> k.isAlive()).stream().min(Comparator.comparingDouble(k -> k.distanceToSqr(p))).orElse(null);
    }

    private static int dire(CommandSourceStack s, String cle, boolean bien, Object... quoi) {
        Component c = Component.translatable("behemothmoon.kharzuul." + cle, quoi).withStyle(bien ? ChatFormatting.GOLD : ChatFormatting.RED);
        if (bien) {
            s.sendSuccess(() -> c, false);
        } else {
            s.sendFailure(c);
        }
        return bien ? 1 : 0;
    }

    /** The stone of a throne around the player, if there is one. */
    private static BlockPos pierre(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        BlockPos o = p.blockPosition();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int y = Math.max(w.getMinBuildHeight(), o.getY() - 12); y <= Math.min(w.getMaxBuildHeight() - 1, o.getY() + 12); y++) {
            for (int x = -64; x <= 64; x++) {
                for (int z = -64; z <= 64; z++) {
                    if (w.isLoaded(q.set(o.getX() + x, y, o.getZ() + z)) && w.getBlockState(q).is(ModBlocks.VEILLE_KHAR_ZUUL.get())) {
                        return q.immutable();
                    }
                }
            }
        }
        return null;
    }

    /** A round floor above the player, his stone in the middle, the player thirty blocks before him, the son's compass in hand. */
    public static int arene(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        ServerLevel w = p.serverLevel();
        BlockPos la = pierre(p);
        if (la == null) {
            int cx = p.getBlockX(), cz = p.getBlockZ(), y = p.getBlockY();
            for (int x = -RAYON; x <= RAYON; x += 2) {
                for (int z = -RAYON; z <= RAYON; z += 2) {
                    y = Math.max(y, w.getHeight(Heightmap.Types.MOTION_BLOCKING, cx + x, cz + z));
                }
            }
            int sol = y;
            y = Math.min(y + 24, w.getMaxBuildHeight() - 64); // (he flies high)
            if (y < sol + 6) {
                return dire(s, "haut", false);
            }
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            for (int x = -RAYON; x <= RAYON; x++) {
                for (int z = -RAYON; z <= RAYON; z++) {
                    double r = Math.sqrt(x * x + z * z);
                    if (r > RAYON) {
                        continue;
                    }
                    Block b = r > RAYON - 1.6 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Math.abs(r - 14) < 0.6 || Math.abs(r - 30) < 0.6 ? Blocks.POLISHED_BASALT
                            : Math.floorMod(x, 9) == 4 && Math.floorMod(z, 9) == 4 ? Blocks.CRYING_OBSIDIAN
                            : (Math.floorMod(x * 7 + z * 13 + x * z, 11) < 2) ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : (Math.floorDiv(x, 3) + Math.floorDiv(z, 3) & 1) == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE;
                    w.setBlock(q.set(cx + x, y, cz + z), b.defaultBlockState(), 2);
                    w.setBlock(q.set(cx + x, y - 1, cz + z), Blocks.BLACKSTONE.defaultBlockState(), 2);
                    if (r > RAYON - 1.1) {
                        w.setBlock(q.set(cx + x, y + 1, cz + z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
                    }
                }
            }
            la = new BlockPos(cx, y, cz);
        }
        BlockState b = ModBlocks.VEILLE_KHAR_ZUUL.get().defaultBlockState().setValue(VeilleBlock.FACING, Direction.NORTH);
        trone(w, p, la, b);
        p.teleportTo(w, la.getX() + 0.5, la.getY() + 1, la.getZ() - 29.5, 0, -8);
        ItemStack c = new ItemStack(Boussole.OBJET.get());
        if (!p.getInventory().contains(c)) {
            p.getInventory().add(c);
        }
        return dire(s, "arene", true);
    }

    /** The stone lit again, and no fight going on: he is on his throne as on the first day. */
    private static void trone(ServerLevel w, ServerPlayer p, BlockPos la, BlockState b) {
        for (KharZuul k : w.getEntitiesOfClass(KharZuul.class, new AABB(la).inflate(120))) {
            k.discard();
        }
        w.removeBlock(la, false);
        w.setBlock(la, b, 3);
    }

    private static int trone(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        BlockPos la = pierre(p);
        KharZuul k = roi(p);
        if (la == null && k == null) {
            return dire(s, "absent", false);
        }
        if (la != null) {
            BlockState b = p.serverLevel().getBlockState(la);
            trone(p.serverLevel(), p, la, b.setValue(VeilleBlock.LIT, true));
        } else {
            k.rentrer();
        }
        return dire(s, "trone", true);
    }

    private static int phase(CommandSourceStack s, int n) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        KharZuul k = roi(p);
        if (k == null) {
            return dire(s, "absent", false);
        }
        k.sauter(n > 3 ? 2 : 1, n > 3 ? n - 3 : n);
        k.provoquer(p);
        return dire(s, "phase", true, n);
    }

    private static int vaincre(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        KharZuul k = roi(p);
        if (k == null) {
            return dire(s, "absent", false);
        }
        k.sauter(2, 3);
        k.provoquer(p);
        k.hurt(k.damageSources().genericKill(), Float.MAX_VALUE);
        return dire(s, "vaincu", true);
    }
}
