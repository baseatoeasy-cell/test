package dev.thievestides.fort;

import dev.thievestides.Standing;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * The war table of the legendary fortress: the whole state of the fort at a glance, and five improvements in two ranks
 * each, bought by its commander.
 * <ul>
 *   <li>GUNS: more guns on the walls (7 per rank, see make_forts.extra_guns);</li>
 *   <li>AUTO: the guns fire by themselves, slowly at rank I, as fast as a served gun at rank II;</li>
 *   <li>WALLS: round shot breaks less of the fort (masonry as hard as against powder at I, nearly twice at II);</li>
 *   <li>DRILL: the garrison's health and blows, +25 % per rank;</li>
 *   <li>INFIRMARY: the hurt heal 1 (I) or 2 (II) more points a second in bed.</li>
 * </ul>
 */
public final class FortUpgrades {
    public static final int GUNS = 0, AUTO = 1, WALLS = 2, DRILL = 3, INFIRMARY = 4, COUNT = 5, MAX_RANK = 2;
    public static final int BUY = 40;
    public static final String[] NAMES = {"guns", "auto", "walls", "drill", "infirmary"};
    private static final int[][] COST = {{160, 260}, {200, 320}, {150, 250}, {120, 200}, {80, 140}};

    private FortUpgrades() {}

    public static int cost(ServerPlayer player, int kind, int rank) {
        return Math.max(1, Math.round(COST[kind][rank] * Math.max(0.5F, Standing.rank(player).prices)));
    }

    @Nullable
    public static FortData.Fort fortAt(ServerLevel level, BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos);
        for (FortData.Fort f : FortData.get(level).all()) {
            if (f.builtLevel > 0 && Forts.box(f, 2).contains(c)) return f;
        }
        return null;
    }

    /** Rank of automatic fire of the fort this gun stands in (0: a sailor must serve it). */
    public static int autoFire(ServerLevel level, BlockPos gun, dev.thievestides.block.PirateCannonBlockEntity.Crew crew) {
        FortData.Fort f = fortAt(level, gun);
        if (f == null) return 0;
        if (crew == dev.thievestides.block.PirateCannonBlockEntity.Crew.PIRATE) return f.fallen ? 2 : 0;   // a pirate fort fires at will
        return f.fallen ? 0 : f.upgrade(AUTO);
    }

    /** How hard the masonry of the fort at this spot stands up to round shot (1.0 = as against powder). */
    public static float walls(ServerLevel level, BlockPos pos) {
        FortData.Fort f = fortAt(level, pos);
        int rank = f == null || f.fallen ? 0 : f.upgrade(WALLS);
        return rank == 0 ? 0.5F : rank == 1 ? 1.0F : 1.8F;
    }

    /** Right-click on the war table: the whole state of the fort. */
    public static void open(ServerPlayer player, BlockPos table) {
        ServerLevel level = player.serverLevel();
        FortData.Fort f = fortAt(level, table);
        if (f == null) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.table.no_fort").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        TidesNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), TidesNetwork.WarTable.of(player, level, f, table));
    }

    /** A button of the table. */
    public static void action(ServerPlayer player, BlockPos table, int action) {
        ServerLevel level = player.serverLevel();
        FortData.Fort f = fortAt(level, table);
        if (f == null || player.distanceToSqr(Vec3.atCenterOf(table)) > 64) return;
        int kind = action - BUY;
        if (kind >= 0 && kind < COUNT) buy(player, level, f, kind);
        open(player, table);
    }

    private static void buy(ServerPlayer player, ServerLevel level, FortData.Fort f, int kind) {
        if (!player.getUUID().equals(f.warden)) {
            Forts.say(player, "message.thieves_tides.fort.not_warden", ChatFormatting.RED);
            return;
        }
        if (f.fallen || f.raid || f.job != null || f.builtLevel < FortPlans.MAX) {
            Forts.say(player, "message.thieves_tides.fort.busy", ChatFormatting.RED);
            return;
        }
        int rank = f.upgrade(kind);
        if (rank >= MAX_RANK) return;
        if (!Forts.pay(player, cost(player, kind, rank))) return;
        f.upgrades[kind] = rank + 1;
        if (kind == GUNS) f.job = FortBuilder.extraJob(rank + 1);   // the guns go up like any works
        FortData.get(level).setDirty();
        Forts.tell(level, f, "message.thieves_tides.table.bought", ChatFormatting.GOLD,
                Component.translatable("gui.thieves_tides.table." + NAMES[kind]), rank + 1);
        level.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
