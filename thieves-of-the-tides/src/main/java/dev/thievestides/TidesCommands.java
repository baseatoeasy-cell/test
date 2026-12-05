package dev.thievestides;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.thievestides.ship.SeaSpawner;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Arrays;

/** /tides raid | ship <class> [hunt] | anchor | grudge [set <points>] */
public final class TidesCommands {
    private TidesCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        // the ransom buttons in the chat (any player)
        event.getDispatcher().register(Commands.literal("tidesransom")
                .then(Commands.literal("pay").executes(ctx -> PirateRaids.payRansom(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("refuse").executes(ctx -> {
                    PirateRaids.refuseRansom(ctx.getSource().getPlayerOrException());
                    return 1;
                })));
        event.getDispatcher().register(Commands.literal("tides").requires(s -> s.hasPermission(2))
                .then(Commands.literal("fort")
                        .then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, 10)).executes(ctx -> {
                            boolean ok = dev.thievestides.fort.Forts.commandLevel(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "level"));
                            if (ok) ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.fort.level"), true);
                            else ctx.getSource().sendFailure(Component.translatable("commands.thieves_tides.fort.none"));
                            return ok ? 1 : 0;
                        })))
                        .then(Commands.literal("raid").executes(ctx -> {
                            boolean ok = dev.thievestides.fort.Forts.commandRaid(ctx.getSource().getPlayerOrException());
                            if (ok) ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.fort.raid"), true);
                            else ctx.getSource().sendFailure(Component.translatable("commands.thieves_tides.fort.none"));
                            return ok ? 1 : 0;
                        }))
                        .then(Commands.literal("fall").executes(ctx -> {
                            boolean ok = dev.thievestides.fort.Forts.commandFall(ctx.getSource().getPlayerOrException());
                            if (ok) ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.fort.raid"), true);
                            else ctx.getSource().sendFailure(Component.translatable("commands.thieves_tides.fort.none"));
                            return ok ? 1 : 0;
                        }))
                        .then(Commands.literal("bonus").then(Commands.argument("n", IntegerArgumentType.integer(1, 3)).executes(ctx -> {
                            boolean ok = dev.thievestides.fort.Forts.commandBonus(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "n"));
                            if (ok) ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.fort.raid"), true);
                            else ctx.getSource().sendFailure(Component.translatable("commands.thieves_tides.fort.none"));
                            return ok ? 1 : 0;
                        }))))
                .then(Commands.literal("raid").executes(ctx -> raid(ctx.getSource(), false))
                        .then(Commands.literal("direct").executes(ctx -> raid(ctx.getSource(), true))))
                .then(Commands.literal("ship").then(Commands.argument("class", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(ShipClass.values()).map(cl -> cl.id), b))
                        .executes(ctx -> ship(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "class"), false, ctx.getSource()))
                        .then(Commands.literal("hunt").executes(ctx -> ship(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "class"), true, ctx.getSource())))))
                .then(Commands.literal("anchor").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ShipEntity best = null;
                    for (ShipEntity ship : player.serverLevel().getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(160))) {
                        if (!ship.isAnchored() && (best == null || ship.distanceToSqr(player) < best.distanceToSqr(player))) best = ship;
                    }
                    if (best != null && best.forceAnchor()) {
                        ShipEntity found = best;
                        ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.anchor.success", found.shipName()), true);
                        return 1;
                    }
                    ctx.getSource().sendFailure(Component.translatable("commands.thieves_tides.anchor.failure"));
                    return 0;
                }))
                .then(Commands.literal("grudge")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.grudge", Grudge.points(player), Grudge.level(player)), false);
                            return Grudge.points(player);
                        })
                        .then(Commands.literal("set").then(Commands.argument("points", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Grudge.set(player, IntegerArgumentType.getInteger(ctx, "points"));
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.grudge", Grudge.points(player), Grudge.level(player)), true);
                            return 1;
                        }))))
                // tests: the Navy's and the pirates' opinion, a map to Tortuga
                .then(Commands.literal("navy").then(Commands.argument("points", IntegerArgumentType.integer(-100, 100)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    Standing.set(player, IntegerArgumentType.getInteger(ctx, "points"));
                    ctx.getSource().sendSuccess(() -> Component.literal("Navy: " + Standing.points(player) + " (" + Standing.rank(player).id + ")"), true);
                    return 1;
                })))
                .then(Commands.literal("pirates").then(Commands.argument("points", IntegerArgumentType.integer(-100, 100)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PirateStanding.set(player, IntegerArgumentType.getInteger(ctx, "points"));
                    ctx.getSource().sendSuccess(() -> Component.literal("Pirates: " + PirateStanding.points(player) + " (" + PirateStanding.rank(player).id + ")"), true);
                    return 1;
                })))
                .then(Commands.literal("sealord")
                        .then(Commands.literal("spawn").executes(ctx -> seaLordSpawn(ctx.getSource())))
                        .then(Commands.literal("ship").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ShipEntity ship = dev.thievestides.ship.SeaSpawner.spawnLordsShip(player.serverLevel(), player);
                            if (ship == null) {
                                ctx.getSource().sendFailure(Component.translatable("commands.thieves_tides.sealord.ship_none"));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.sealord.ship"), true);
                            return 1;
                        }))
                        .then(Commands.literal("hunt").executes(ctx -> {
                            // tests the hunt: marked as if Copix had just died, and 10 seconds at sea from his coming
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            dev.thievestides.ship.LordHunt.mark(player);
                            net.minecraft.nbt.CompoundTag d = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
                            d.putInt(dev.thievestides.ship.LordHunt.SEA, dev.thievestides.ship.LordHunt.COME - 10);
                            player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, d);
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.thieves_tides.sealord.hunt"), true);
                            return 1;
                        }))
                        .then(Commands.literal("anim").then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, sb) -> SharedSuggestionProvider.suggest(new String[]{"draw", "sheathe", "attack1", "attack2", "attack3", "cut_diag",
                                        "lunge", "whirl", "parry", "riposte", "deflect", "wave", "dash_charge", "maelstrom", "drink", "phase2", "hurt", "death"}, sb))
                                .executes(ctx -> seaLord(ctx.getSource(), lord -> {
                                    String name = StringArgumentType.getString(ctx, "name");
                                    switch (name) {
                                        case "draw" -> lord.play(dev.thievestides.entity.SeaLordEntity.DRAW);
                                        case "sheathe" -> lord.play(dev.thievestides.entity.SeaLordEntity.SHEATHE);
                                        case "hurt" -> lord.hurt(lord.damageSources().generic(), 1.0F);
                                        case "death" -> lord.kill();
                                        case "phase2" -> lord.forcePhase2();
                                        default -> {
                                            int i = java.util.Arrays.asList(dev.thievestides.client.SeaLordAnims.NAMES).indexOf(name);
                                            if (i < 0) return;
                                            if (!lord.drawn()) lord.play(dev.thievestides.entity.SeaLordEntity.DRAW);
                                            else lord.play(i);
                                        }
                                    }
                                }))))
                        .then(Commands.literal("aura").then(Commands.argument("level", IntegerArgumentType.integer(0, 4))
                                .executes(ctx -> seaLord(ctx.getSource(), lord -> lord.setAura(IntegerArgumentType.getInteger(ctx, "level"))))))
                        .then(Commands.literal("blade")
                                .then(Commands.literal("on").executes(ctx -> seaLord(ctx.getSource(), lord -> lord.setBladeFx(true))))
                                .then(Commands.literal("off").executes(ctx -> seaLord(ctx.getSource(), lord -> lord.setBladeFx(false)))))
                        .then(Commands.literal("calm")
                                .then(Commands.literal("on").executes(ctx -> seaLord(ctx.getSource(), lord -> lord.setCalm(true))))
                                .then(Commands.literal("off").executes(ctx -> seaLord(ctx.getSource(), lord -> lord.setCalm(false))))))
                .then(Commands.literal("admiral")
                        .then(Commands.literal("spawn").executes(ctx -> admiralSpawn(ctx.getSource())))
                        .then(Commands.literal("anim").then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, sb) -> SharedSuggestionProvider.suggest(new String[]{"draw", "sheathe", "cleave", "backhand", "sweep",
                                        "lava_bite", "flame_tide", "inferno", "phase2", "hurt", "death"}, sb))
                                .executes(ctx -> admiral(ctx.getSource(), adm -> {
                                    String name = StringArgumentType.getString(ctx, "name");
                                    switch (name) {
                                        case "draw" -> adm.play(dev.thievestides.entity.AdmiralEntity.TURN_DRAW);
                                        case "sheathe" -> adm.play(dev.thievestides.entity.AdmiralEntity.SHEATHE);
                                        case "hurt" -> adm.hurt(adm.damageSources().generic(), 1.0F);
                                        case "death" -> adm.kill();
                                        case "phase2" -> adm.forcePhase2();
                                        default -> {
                                            int i = java.util.Arrays.asList(dev.thievestides.client.AdmiralAnims.NAMES).indexOf(name);
                                            if (i < 0) return;
                                            if (!adm.drawn()) adm.play(dev.thievestides.entity.AdmiralEntity.TURN_DRAW);
                                            else adm.play(i);
                                        }
                                    }
                                }))))
                        .then(Commands.literal("desk").executes(ctx -> {
                            // (04/12) his desk: the Admiral's seat nearest the player (16 blocks) becomes his; he goes and sits
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            net.minecraft.core.BlockPos found = null;
                            for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(player.blockPosition().offset(-16, -6, -16),
                                    player.blockPosition().offset(16, 6, 16))) {
                                var st = player.level().getBlockState(p);
                                if (st.is(dev.thievestides.ThievesTides.ADMIRAL_SEAT.get())
                                        && st.getValue(dev.thievestides.block.AdmiralSeatBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                                        && (found == null || p.distSqr(player.blockPosition()) < found.distSqr(player.blockPosition()))) found = p.immutable();
                            }
                            if (found == null) {
                                ctx.getSource().sendFailure(Component.literal("No Admiral's seat within 16 blocks"));
                                return 0;
                            }
                            net.minecraft.core.BlockPos seat = found;
                            return admiral(ctx.getSource(), adm -> adm.setDesk(seat));
                        }))
                        .then(Commands.literal("calm")
                                .then(Commands.literal("on").executes(ctx -> admiral(ctx.getSource(), adm -> adm.setCalm(true))))
                                .then(Commands.literal("off").executes(ctx -> admiral(ctx.getSource(), adm -> adm.setCalm(false)))))
                        .then(Commands.literal("inspect").executes(ctx -> {
                            // (05/12) the Admiral of the fortress off on his daily inspection now
                            int n = dev.thievestides.NavyBase.inspectNow(ctx.getSource().getLevel(), 0);
                            ctx.getSource().sendSuccess(() -> Component.literal(n > 0 ? "The Admiral goes on his inspection" : "No Admiral at his fortress here"), false);
                            return n;
                        })))
                .then(Commands.literal("navybase")
                        .then(Commands.literal("build").executes(ctx -> {
                            // the Admiral's fortress raised on the sea, its centre where the player stands (to test it)
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            net.minecraft.server.level.ServerLevel level = player.serverLevel();
                            net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(player.getBlockX(), level.getSeaLevel(), player.getBlockZ());
                            dev.thievestides.world.NavyBasePiece.buildNow(level, c, net.minecraft.world.level.block.Rotation.NONE);
                            player.teleportTo(c.getX() + 0.5, c.getY() + 2, c.getZ() + 72.5);
                            ctx.getSource().sendSuccess(() -> Component.literal("Navy base raised at " + c.toShortString()), true);
                            return 1;
                        })))
                .then(Commands.literal("tortuga").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    net.minecraft.world.item.ItemStack map = Tortuga.map(player.serverLevel(), player.blockPosition());
                    if (map.isEmpty()) {
                        ctx.getSource().sendFailure(Component.literal("No Tortuga within reach of the map."));
                        return 0;
                    }
                    if (!player.getInventory().add(map)) player.drop(map, false);
                    return 1;
                })));
    }

    /** Puts the Lord of the Seas six blocks in front of the player, facing him, calm (to look at him). */
    private static int seaLordSpawn(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var lord = ThievesTides.SEA_LORD.get().create(player.serverLevel());
        if (lord == null) return 0;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double x = player.getX() - Mth.sin(yaw) * 6.0, z = player.getZ() + Mth.cos(yaw) * 6.0;
        lord.moveTo(x, player.getY(), z, player.getYRot() + 180.0F, 0.0F);
        lord.finalizeSpawn(player.serverLevel(), player.serverLevel().getCurrentDifficultyAt(lord.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        lord.setCalm(true);
        player.serverLevel().addFreshEntity(lord);
        source.sendSuccess(() -> Component.translatable("commands.thieves_tides.sealord.spawned"), true);
        return 1;
    }

    /** Puts the Admiral six blocks in front of the player, facing him, calm (to look at him). */
    private static int admiralSpawn(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var adm = ThievesTides.ADMIRAL.get().create(player.serverLevel());
        if (adm == null) return 0;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double x = player.getX() - Mth.sin(yaw) * 6.0, z = player.getZ() + Mth.cos(yaw) * 6.0;
        adm.moveTo(x, player.getY(), z, player.getYRot() + 180.0F, 0.0F);
        adm.setYBodyRot(player.getYRot() + 180.0F);
        adm.setYHeadRot(player.getYRot() + 180.0F);
        adm.finalizeSpawn(player.serverLevel(), player.serverLevel().getCurrentDifficultyAt(adm.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
        adm.setCalm(true);
        player.serverLevel().addFreshEntity(adm);
        source.sendSuccess(() -> Component.translatable("commands.thieves_tides.admiral.spawned"), true);
        return 1;
    }

    /** Acts on the nearest Admiral within 64 blocks. */
    private static int admiral(CommandSourceStack source, java.util.function.Consumer<dev.thievestides.entity.AdmiralEntity> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var all = player.serverLevel().getEntitiesOfClass(dev.thievestides.entity.AdmiralEntity.class, player.getBoundingBox().inflate(64.0), e -> e.isAlive());
        if (all.isEmpty()) {
            source.sendFailure(Component.translatable("commands.thieves_tides.admiral.none"));
            return 0;
        }
        all.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        what.accept(all.get(0));
        source.sendSuccess(() -> Component.translatable("commands.thieves_tides.sealord.done"), false);
        return 1;
    }

    /** Acts on the nearest Lord of the Seas within 64 blocks. */
    private static int seaLord(CommandSourceStack source, java.util.function.Consumer<dev.thievestides.entity.SeaLordEntity> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var lords = player.serverLevel().getEntitiesOfClass(dev.thievestides.entity.SeaLordEntity.class, player.getBoundingBox().inflate(64.0), e -> e.isAlive());
        if (lords.isEmpty()) {
            source.sendFailure(Component.translatable("commands.thieves_tides.sealord.none"));
            return 0;
        }
        lords.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        what.accept(lords.get(0));
        source.sendSuccess(() -> Component.translatable("commands.thieves_tides.sealord.done"), false);
        return 1;
    }

    private static int ship(ServerPlayer player, String id, boolean hunt, net.minecraft.commands.CommandSourceStack source) {
        ShipClass cls = ShipClass.byId(id);
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        int x = (int) (player.getX() - Mth.sin(yaw) * 40), z = (int) (player.getZ() + Mth.cos(yaw) * 40);
        ShipEntity ship = SeaSpawner.spawnShip(player.serverLevel(), cls, x, z, player);
        if (ship == null) {
            source.sendFailure(Component.translatable("commands.thieves_tides.ship.failure"));
            return 0;
        }
        if (hunt) ship.setHunting(player.getUUID());
        source.sendSuccess(() -> Component.translatable("commands.thieves_tides.ship.success", Component.translatable("entity.thieves_tides." + cls.id)), true);
        return 1;
    }

    /** /tides raid: the emissary comes first (on land), as in a real raid; /tides raid direct: straight away. */
    private static int raid(CommandSourceStack source, boolean direct) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int r = PirateRaids.commandRaid(player.serverLevel(), player, direct);
        if (r == 2) {
            source.sendSuccess(() -> Component.translatable("commands.thieves_tides.raid.emissary"), true);
        } else if (r == 1) {
            source.sendSuccess(() -> Component.translatable("commands.thieves_tides.raid.success"), true);
        } else {
            source.sendFailure(Component.translatable("commands.thieves_tides.raid.failure"));
        }
        return r;
    }
}
