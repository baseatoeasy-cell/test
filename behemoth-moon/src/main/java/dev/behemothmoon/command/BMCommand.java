package dev.behemothmoon.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.datagen.LunarEventJson;
import dev.behemothmoon.world.BehemothSavedData;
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
 * /behemothmoon check      which configured mobs were found
 * /behemothmoon mobs <mod> every mob id of a mod (click to copy)
 * /behemothmoon happyday start|stop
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
                .append(line("/behemothmoon check", "which configured mobs exist in your pack"))
                .append(line("/behemothmoon mobs <modid>", "list every mob id of a mod (click to copy)"))
                .append(line("/behemothmoon happyday start|stop", "test the Happy Day"))
                .append(line("/ec setLunarEvent " + BehemothMoon.LUNAR_EVENT_ID, "force the Behemoth Moon tonight"))
                .append(line("/ec lunarForecast", "see the upcoming moons"));
        source.sendSuccess(() -> text, false);
        return 1;
    }

    private static MutableComponent line(String command, String description) {
        return Component.literal("\n " + command).withStyle(style -> style.withColor(ChatFormatting.GOLD)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command.replace(" <modid>", " ").replace(" start|stop", " start"))))
                .append(Component.literal(" - " + description).withStyle(ChatFormatting.GRAY));
    }

    private static int status(CommandSourceStack source) {
        ServerLevel overworld = source.getServer().overworld();
        BehemothSavedData data = BehemothSavedData.get(overworld);
        long day = MoonTracker.dayIndex(overworld);
        boolean behemoth = MoonTracker.isBehemothActive(overworld);
        boolean happy = MoonTracker.isHappyDay(overworld);
        String lastNight = data.lastBehemothDay == Long.MIN_VALUE ? "never" : "day " + data.lastBehemothDay;

        MutableComponent text = Component.literal("Behemoth Moon status (day " + day + ")").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal("\n Behemoth Moon up now: " + (behemoth ? "YES" : "no")).withStyle(behemoth ? ChatFormatting.RED : ChatFormatting.GRAY))
                .append(Component.literal("\n Last Behemoth night: " + lastNight).withStyle(ChatFormatting.GRAY))
                .append(Component.literal("\n Happy Day now: " + (happy ? "YES" : "no")).withStyle(happy ? ChatFormatting.GOLD : ChatFormatting.GRAY))
                .append(Component.literal("\n Chance per night: " + BMConfig.getD(BMConfig.CHANCE)
                        + " | min nights between: " + BMConfig.get(BMConfig.MIN_NIGHTS_BETWEEN)).withStyle(ChatFormatting.GRAY));
        source.sendSuccess(() -> text, false);
        return 1;
    }

    private static int check(CommandSourceStack source) {
        LunarEventJson.Report report = LunarEventJson.checkSpawns();
        MutableComponent text = Component.literal("Behemoth Moon spawn list:").withStyle(ChatFormatting.LIGHT_PURPLE);
        report.found().forEach(e -> text.append(Component.literal("\n ✔ " + e.id() + "  (weight " + e.weight()
                + ", group " + e.minCount() + "-" + e.maxCount() + ")").withStyle(ChatFormatting.GREEN)));
        report.unusable().forEach(e -> text.append(Component.literal("\n ✖ " + e.id() + "  (cannot spawn naturally)").withStyle(ChatFormatting.YELLOW)));
        report.missing().forEach(e -> text.append(Component.literal("\n ✖ " + e.id() + "  (not found - try /behemothmoon mobs "
                + e.id().getNamespace() + ")").withStyle(ChatFormatting.RED)));
        if (report.found().isEmpty()) {
            text.append(Component.literal("\n Nothing valid: the Behemoth Moon will spawn no mob at all!").withStyle(ChatFormatting.RED));
        }
        text.append(Component.literal("\n Changes to the list apply after a world restart.").withStyle(ChatFormatting.DARK_GRAY));
        source.sendSuccess(() -> text, false);
        return report.found().size();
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
        ServerLevel overworld = source.getServer().overworld();
        if (!overworld.isDay()) {
            source.sendFailure(Component.literal("The Happy Day can only start during the day (try /time set day first)."));
            return 0;
        }
        MoonTracker.startHappyDay(overworld, BehemothSavedData.get(overworld), MoonTracker.dayIndex(overworld));
        source.sendSuccess(() -> Component.literal("Happy Day started.").withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static int happyStop(CommandSourceStack source) {
        MoonTracker.stopHappyDay(source.getServer().overworld());
        source.sendSuccess(() -> Component.literal("Happy Day stopped.").withStyle(ChatFormatting.GRAY), true);
        return 1;
    }

    private static Set<String> entityNamespaces() {
        Set<String> namespaces = new TreeSet<>();
        ForgeRegistries.ENTITY_TYPES.getKeys().forEach(id -> namespaces.add(id.getNamespace()));
        return namespaces;
    }
}
