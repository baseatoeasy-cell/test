package dev.behemothmoon.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.datagen.LunarEventJson;
import dev.behemothmoon.world.BehemothSavedData;
import dev.behemothmoon.world.HappyMerchant;
import dev.behemothmoon.world.MoonTracker;
import dev.behemothmoon.world.SpawnReport;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * /behemothmoon            help
 * /behemothmoon status     moon / Happy Day state
 * /behemothmoon check      which configured mobs and merchant items were found
 * /behemothmoon mobs <mod> every mob id of a mod (click to copy)
 * /behemothmoon happyday start|stop
 * /behemothmoon sweep      remove the Behemoth mobs left over from a finished moon
 * /behemothmoon wave <n>   jump to wave n of the current Behemoth Moon (testing)
 * /behemothmoon kills <n>  set your Behemoth Moon kill count (tests the Happy Day tiers)
 * /behemothmoon presence dawn|dusk|none   force the Presence of the current day / night (tests)
 */
public final class BMCommand {

    private BMCommand() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(BehemothMoon.MOD_ID)
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> help(ctx.getSource()))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("check").executes(ctx -> check(ctx.getSource())))
                .then(Commands.literal("sweep").executes(ctx -> sweep(ctx.getSource())))
                .then(Commands.literal("presence")
                        .then(Commands.literal("dawn").executes(ctx -> presence(ctx.getSource(), dev.behemothmoon.world.WatcherEvents.DAWN)))
                        .then(Commands.literal("dusk").executes(ctx -> presence(ctx.getSource(), dev.behemothmoon.world.WatcherEvents.DUSK)))
                        .then(Commands.literal("none").executes(ctx -> presence(ctx.getSource(), dev.behemothmoon.world.WatcherEvents.NONE))))
                .then(Commands.literal("kills")
                        .then(Commands.argument("kills", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 10000))
                                .executes(ctx -> kills(ctx.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "kills")))))
                .then(Commands.literal("wave")
                        .then(Commands.argument("wave", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 20))
                                .executes(ctx -> wave(ctx.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "wave")))))
                .then(Commands.literal("mobs")
                        .then(Commands.argument("modid", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(entityNamespaces(), builder))
                                .executes(ctx -> mobs(ctx.getSource(), StringArgumentType.getString(ctx, "modid")))))
                .then(Commands.literal("happyday")
                        .then(Commands.literal("start").executes(ctx -> happyStart(ctx.getSource())))
                        .then(Commands.literal("stop").executes(ctx -> happyStop(ctx.getSource())))));
    }

    private static int help(CommandSourceStack source) {
        MutableComponent text = Component.literal("Behemoth Moon commands:").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(line("/behemothmoon status", "moon and Happy Day state"))
                .append(line("/behemothmoon check", "which configured mobs and merchant items exist in your pack"))
                .append(line("/behemothmoon mobs <modid>", "list every mob id of a mod (click to copy)"))
                .append(line("/behemothmoon happyday start|stop", "test the Happy Day"))
                .append(line("/behemothmoon sweep", "remove leftover Behemoth mobs"))
                .append(line("/behemothmoon wave <n>", "jump to wave n of the Behemoth Moon (test)"))
                .append(line("/behemothmoon presence <dawn|dusk|none>", "force the Presence of this day (dawn) or night (dusk) (test)"))
                .append(line("/behemothmoon kills <n>", "set your moon kills, then /behemothmoon happyday start (test the tiers)"))
                .append(line("/ec setLunarEvent " + BehemothMoon.LUNAR_EVENT_ID, "force the Behemoth Moon tonight"))
                .append(line("/ec lunarForecast", "see the upcoming moons"));
        source.sendSuccess(() -> text, false);
        return 1;
    }

    private static MutableComponent line(String command, String description) {
        return Component.literal("\n " + command).withStyle(style -> style.withColor(ChatFormatting.GOLD)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command.replace(" <modid>", " ").replace(" <n>", " ").replace(" <dawn|dusk|none>", " ").replace(" start|stop", " start"))))
                .append(Component.literal(" - " + description).withStyle(ChatFormatting.GRAY));
    }

    private static int status(CommandSourceStack source) {
        ServerLevel overworld = source.getServer().overworld();
        BehemothSavedData data = BehemothSavedData.get(overworld);
        long day = MoonTracker.dayIndex(overworld);
        boolean behemoth = MoonTracker.isBehemothActive(overworld);
        boolean happy = MoonTracker.isHappyDay(overworld);
        String lastNight = data.behemothHistory.isEmpty() ? "never" : "day " + data.behemothHistory.get(0);

        MutableComponent text = Component.literal("Behemoth Moon status (day " + day + ")").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal("\n Behemoth Moon up now: " + (behemoth ? "YES (moon #" + data.moonSerial + ")" : "no"))
                        .withStyle(behemoth ? ChatFormatting.RED : ChatFormatting.GRAY))
                .append(Component.literal(behemoth ? "\n Wave: " + dev.behemothmoon.world.MoonWaves.currentWave(overworld) + "/"
                        + dev.behemothmoon.world.MoonWaves.maxWaves() + " (monsters +"
                        + Math.round(dev.behemothmoon.world.MoonWaves.statBonus(dev.behemothmoon.world.MoonWaves.currentWave(overworld)) * 100)
                        + "% health & attack, cap " + Math.round(BMConfig.getI(BMConfig.MAX_MOBS_PER_PLAYER)
                        * dev.behemothmoon.world.MoonWaves.capMultiplier(dev.behemothmoon.world.MoonWaves.currentWave(overworld)))
                        + " per player)" : "").withStyle(ChatFormatting.RED))
                .append(Component.literal("\n Last Behemoth night: " + lastNight).withStyle(ChatFormatting.GRAY))
                .append(Component.literal("\n Happy Day now: " + (happy ? "YES" : data.happyPending ? "starts at dawn" : "no"))
                        .withStyle(happy ? ChatFormatting.GOLD : ChatFormatting.GRAY))
                .append(Component.literal("\n Natural hostile spawns blocked by this mod: "
                        + (behemoth ? "YES (Behemoth Moon: its own spawner replaces them), " + MoonTracker.blockedSpawns(overworld) + " blocked"
                        : happy ? "YES (Happy Day, daytime only), " + MoonTracker.blockedSpawns(overworld) + " blocked"
                        : "NO - normal spawning (" + MoonTracker.blockedSpawns(overworld) + ")"))
                        .withStyle(behemoth || happy ? ChatFormatting.YELLOW : ChatFormatting.GREEN))
                .append(Component.literal("\n Chance per night: " + BMConfig.getD(BMConfig.CHANCE)
                        + " | min nights between: " + BMConfig.get(BMConfig.MIN_NIGHTS_BETWEEN)).withStyle(ChatFormatting.GRAY));
        source.sendSuccess(() -> text, false);
        return 1;
    }

    private static int presence(CommandSourceStack source, int kind) {
        ServerLevel overworld = source.getServer().overworld();
        boolean day = dev.behemothmoon.world.WatcherEvents.isDayTimeNow(overworld);
        if ((kind == dev.behemothmoon.world.WatcherEvents.DAWN && !day) || (kind == dev.behemothmoon.world.WatcherEvents.DUSK && day)) {
            source.sendFailure(Component.literal(day ? "It is daytime: only the Watcher of the Dawn can come now (or /time set night)."
                    : "It is night: only the Watcher of the Dusk can come now (or /time set day)."));
            return 0;
        }
        dev.behemothmoon.world.WatcherEvents.force(overworld, kind);
        source.sendSuccess(() -> Component.literal(kind == dev.behemothmoon.world.WatcherEvents.NONE ? "The Presence leaves the sky."
                : "The Presence rises beyond the horizon (it takes about 12 seconds to fully appear).").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int kills(CommandSourceStack source, int kills) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        ServerLevel overworld = source.getServer().overworld();
        BehemothSavedData data = BehemothSavedData.get(overworld);
        if (data.killSerial != data.moonSerial) {
            data.killSerial = data.moonSerial;
            data.kills.clear();
        }
        data.kills.put(player.getUUID(), kills);
        data.setDirty();
        int tier = dev.behemothmoon.world.HappyDayRewards.tier(kills);
        source.sendSuccess(() -> Component.literal("Behemoth Moon kills set to " + kills + " (tier " + tier + "). Use /behemothmoon happyday start (daytime) to get the repair, the Moon Merchant and his gift again.")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int wave(CommandSourceStack source, int wave) {
        ServerLevel overworld = source.getServer().overworld();
        if (!MoonTracker.isBehemothActive(overworld)) {
            source.sendFailure(Component.literal("The Behemoth Moon is not up. Use /ec setLunarEvent " + BehemothMoon.LUNAR_EVENT_ID + " first."));
            return 0;
        }
        int target = Math.min(wave, dev.behemothmoon.world.MoonWaves.maxWaves());
        BehemothSavedData data = BehemothSavedData.get(overworld);
        long waveTicks = Math.max(20, BMConfig.getI(BMConfig.WAVE_SECONDS) * 20L);
        data.moonStartTick = overworld.getGameTime() - (target - 1) * waveTicks - 1;
        data.setDirty();
        source.sendSuccess(() -> Component.literal("Behemoth Moon: wave " + target + " (announced within a second).")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int check(CommandSourceStack source) {
        LunarEventJson.Report report = LunarEventJson.checkSpawns();
        MutableComponent text = Component.literal("Behemoth Moon spawn lists:").withStyle(ChatFormatting.LIGHT_PURPLE);
        java.util.Set<String> sea = new java.util.HashSet<>();
        BMConfig.seaMobs().forEach(e -> sea.add(e.raw()));
        java.util.Set<String> cave = new java.util.HashSet<>();
        BMConfig.caveMobs().forEach(e -> cave.add(e.raw()));
        report.found().forEach(e -> text.append(Component.literal("\n ✔ " + (e.flying() ? "[fly] " : sea.contains(e.raw()) ? "[sea] "
                : cave.contains(e.raw()) ? "[cave] " : "[walk] ") + e.id()
                + "  (weight " + e.weight() + ", group " + e.minCount() + "-" + e.maxCount() + ")").withStyle(ChatFormatting.GREEN)));
        report.unusable().forEach(e -> text.append(Component.literal("\n ✖ " + e.id() + "  (not a mob)").withStyle(ChatFormatting.YELLOW)));
        report.missing().forEach(e -> text.append(Component.literal("\n ✖ " + e.id() + "  (not found - try /behemothmoon mobs "
                + e.id().getNamespace() + ")").withStyle(ChatFormatting.RED)));
        if (report.found().isEmpty()) {
            text.append(Component.literal("\n Nothing valid: the Behemoth Moon will spawn no mob at all!").withStyle(ChatFormatting.RED));
        }

        List<BMConfig.TradeEntry> badTrades = HappyMerchant.invalidEntries();
        text.append(Component.literal("\nHappy Day merchant: ").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(badTrades.isEmpty() ? "all offers valid" : badTrades.size() + " offer(s) skipped:")
                        .withStyle(badTrades.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        badTrades.forEach(t -> text.append(Component.literal("\n ✖ " + t.raw()).withStyle(ChatFormatting.YELLOW)));
        source.sendSuccess(() -> text, false);
        return report.found().size();
    }

    private static int sweep(CommandSourceStack source) {
        int removed = MoonTracker.sweepBehemothMobs(source.getServer().overworld());
        source.sendSuccess(() -> Component.literal(removed + " leftover Behemoth mob(s) removed.").withStyle(ChatFormatting.GRAY), true);
        return removed;
    }

    private static int mobs(CommandSourceStack source, String namespace) {
        List<String> ids = SpawnReport.entityIdsOf(namespace);
        if (ids.isEmpty()) {
            source.sendFailure(Component.literal("No mob with the namespace '" + namespace + "'. Press Tab after 'mobs ' to see the installed ones."));
            return 0;
        }
        MutableComponent text = Component.literal("Mobs in '" + namespace + "' (" + ids.size() + ") - click an id to copy it:")
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        for (String id : ids) {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
            String category = type == null ? "?" : type.getCategory().getName();
            text.append(Component.literal("\n " + id).withStyle(style -> style
                            .withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, id))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy")))))
                    .append(Component.literal("  [" + category + "]").withStyle(ChatFormatting.DARK_GRAY));
        }
        source.sendSuccess(() -> text, false);
        BehemothMoon.LOGGER.info("Behemoth Moon: mobs in '{}': {}", namespace, String.join(", ", ids));
        return ids.size();
    }

    private static int happyStart(CommandSourceStack source) {
        if (!MoonTracker.commandStartHappyDay(source.getServer().overworld())) {
            source.sendFailure(Component.literal("The Happy Day can only start during the day (try /time add 12000 first)."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Happy Day started.").withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static int happyStop(CommandSourceStack source) {
        MoonTracker.commandStopHappyDay(source.getServer().overworld());
        source.sendSuccess(() -> Component.literal("Happy Day stopped.").withStyle(ChatFormatting.GRAY), true);
        return 1;
    }

    private static Set<String> entityNamespaces() {
        Set<String> namespaces = new TreeSet<>();
        ForgeRegistries.ENTITY_TYPES.getKeys().forEach(id -> namespaces.add(id.getNamespace()));
        return namespaces;
    }
}
