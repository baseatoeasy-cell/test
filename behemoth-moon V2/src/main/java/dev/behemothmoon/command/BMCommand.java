package dev.behemothmoon.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
 * /behemothmoon emissary fought <n> | call | depart | reset   the Selenian Emissary (tests)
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
                // v2.50.0: every ore the Create robot mines, every rock it digs, with the mods there are
                .then(Commands.literal("minerais").executes(ctx -> minerais(ctx.getSource())))
                // v2.15.0: find the nearest heliorite (to check that it generates)
                .then(Commands.literal("heliorite").executes(ctx -> heliorite(ctx.getSource(), 8))
                        .then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 32))
                                .executes(ctx -> heliorite(ctx.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "radius")))))
                // v2.21.0 (Alexandre: the dragon is rarer, a command to find one): the nearest Jade Dragons' dens
                .then(Commands.literal("locate").then(Commands.literal("dragon").executes(ctx -> locateDragon(ctx.getSource())))
                        .then(Commands.literal("drake").executes(ctx -> locateDrake(ctx.getSource())))
                        .then(Commands.literal("thalven").executes(ctx -> locateThalven(ctx.getSource()))))
                // v2.51.0: the places of Béhémoon - the nearest of a kind, and going there
                .then(Commands.literal("lieu").then(Commands.argument("nom", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(dev.behemothmoon.lieux.Lieux.noms(), b))
                        .executes(ctx -> lieu(ctx.getSource(), StringArgumentType.getString(ctx, "nom"), false))
                        .then(Commands.literal("aller").executes(ctx -> lieu(ctx.getSource(), StringArgumentType.getString(ctx, "nom"), true)))))
                // v2.17.0: the bestiary's creatures - list, play or release a clip on the nearest one (16 blocks)
                .then(Commands.literal("creature")
                        .then(Commands.literal("clips").executes(ctx -> creature(ctx.getSource(), null)))
                        .then(Commands.literal("release").executes(ctx -> creature(ctx.getSource(), "")))
                        .then(Commands.literal("play").then(Commands.argument("clip", StringArgumentType.string())
                                .suggests((ctx, b) -> {
                                    dev.behemothmoon.creature.BehemoonCreature c = nearestCreature(ctx.getSource());
                                    return SharedSuggestionProvider.suggest(c == null ? java.util.List.of()
                                            : c.species().clips.keySet().stream().map(k -> "\"" + k + "\"").toList(), b);
                                })
                                .executes(ctx -> creature(ctx.getSource(), StringArgumentType.getString(ctx, "clip"))))))
                // v2.35.0: what a player has lived in the Val - their scenes do not exist yet; to try the elders' pages and the mirror
                .then(Commands.literal("val")
                        .then(Commands.literal("fait").then(Commands.argument("fait", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(dev.behemothmoon.val.Causerie.FAITS, b))
                                .then(Commands.argument("oui", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(ctx -> {
                                    String f = StringArgumentType.getString(ctx, "fait");
                                    if (!dev.behemothmoon.val.Causerie.FAITS.contains(f)) {
                                        return 0;
                                    }
                                    boolean on = com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "oui");
                                    dev.behemothmoon.val.Causerie.faits(ctx.getSource().getPlayerOrException()).putBoolean(f, on);
                                    ctx.getSource().sendSuccess(() -> Component.literal("val: " + f + " = " + on), false);
                                    return 1;
                                }))))
                        .then(Commands.literal("rang").then(Commands.argument("rang", IntegerArgumentType.integer(0, 4)).executes(ctx -> {
                            int r = IntegerArgumentType.getInteger(ctx, "rang");
                            dev.behemothmoon.val.Causerie.faits(ctx.getSource().getPlayerOrException()).putInt("rang", r);
                            ctx.getSource().sendSuccess(() -> Component.literal("val: rang = " + r), false);
                            return 1;
                        }))))
                .then(dev.behemothmoon.kharzuul.Commandes.noeud())
                .then(dev.behemothmoon.vesh.VeshCommandes.noeud())
                .then(Commands.literal("check").executes(ctx -> check(ctx.getSource())))
                .then(Commands.literal("sweep").executes(ctx -> sweep(ctx.getSource())))
                .then(Commands.literal("presence")
                        .then(Commands.literal("dawn").executes(ctx -> presence(ctx.getSource(), dev.behemothmoon.world.WatcherEvents.DAWN)))
                        .then(Commands.literal("dusk").executes(ctx -> presence(ctx.getSource(), dev.behemothmoon.world.WatcherEvents.DUSK)))
                        .then(Commands.literal("none").executes(ctx -> presence(ctx.getSource(), dev.behemothmoon.world.WatcherEvents.NONE))))
                .then(Commands.literal("behemoon").executes(ctx -> {
                    net.minecraft.server.level.ServerPlayer player = ctx.getSource().getPlayerOrException();
                    dev.behemothmoon.world.BifrostTravel.sendNow(player);
                    return 1;
                }))
                .then(Commands.literal("explorers")
                        .executes(ctx -> travellers(ctx.getSource(), false))
                        .then(Commands.literal("near").executes(ctx -> travellers(ctx.getSource(), false)))
                        .then(Commands.literal("far").executes(ctx -> travellers(ctx.getSource(), true)))
                        .then(Commands.literal("next").executes(ctx -> travellersNext(ctx.getSource()))))
                .then(Commands.literal("emissary")
                        .executes(ctx -> emissaryStatus(ctx.getSource()))
                        .then(Commands.literal("fought")
                                .then(Commands.argument("moons", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 1000))
                                        .executes(ctx -> emissaryFought(ctx.getSource(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "moons")))))
                        .then(Commands.literal("call").executes(ctx -> emissaryCall(ctx.getSource())))
                        .then(Commands.literal("depart").executes(ctx -> emissaryDepart(ctx.getSource())))
                        .then(Commands.literal("reset").executes(ctx -> emissaryReset(ctx.getSource()))))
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

    private static int minerais(CommandSourceStack source) {
        java.util.List<String> l = dev.behemothmoon.robot.Minerais.rapport(source.getServer());
        java.nio.file.Path f = net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get().resolve("behemothmoon-robot-ores.txt");
        try {
            java.nio.file.Files.write(f, l);
        } catch (java.io.IOException e) {
            source.sendFailure(Component.literal(String.valueOf(e)));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(l.get(0) + "; " + l.stream().filter(x -> x.startsWith("ROCKS")).findFirst().orElse("") + ". The whole list: " + f.getFileName()), false);
        return 1;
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
                .append(line("/behemothmoon behemoon", "the light carries you to Behemoon now, or back home (test)"))
                .append(line("/behemothmoon explorers [near|far]", "the Crescent travellers pass by now, near you or far away (test)"))
                .append(line("/behemothmoon explorers next", "when you will next meet the Crescent travellers"))
                .append(line("/behemothmoon emissary", "your Behemoth Moons fought, and the Emissary"))
                .append(line("/behemothmoon emissary fought <n>", "set your Behemoth Moons fought (test)"))
                .append(line("/behemothmoon emissary call", "the Emissary's meteorite falls near you now (test)"))
                .append(line("/behemothmoon emissary depart", "your visitors go back to Behemoon now (test)"))
                .append(line("/behemothmoon emissary reset", "forget the Emissary for you (test)"))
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
        if (kind == dev.behemothmoon.world.WatcherEvents.NONE) {
            source.sendSuccess(() -> Component.literal("The Presence leaves the sky.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return 1;
    }

    private static int travellers(CommandSourceStack source, boolean far) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        if (!dev.behemothmoon.world.TravellerEvents.visit(player.serverLevel(), player, far)) {
            source.sendFailure(Component.literal("No room for them around you here (solid ground, open air, not built on). Move a little and try again."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("The Crescent travellers pass by " + (far ? "far away." : "near you.")).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 1;
    }

    private static int travellersNext(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        long ticks = dev.behemothmoon.world.TravellerEvents.untilNext(source.getServer().overworld(), player.getUUID());
        String text = ticks < 0 ? "Not planned yet (in a few seconds)." : "Next meeting in about " + String.format(java.util.Locale.ROOT, "%.1f", ticks / 24000.0)
                + " in-game day(s) (" + ticks / 20 / 60 + " min), in any dimension but the Overworld.";
        source.sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return 1;
    }

    private static int emissaryStatus(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        ServerLevel overworld = source.getServer().overworld();
        dev.behemothmoon.world.EmissaryData data = dev.behemothmoon.world.EmissaryData.get(overworld);
        java.util.UUID id = player.getUUID();
        boolean counting = dev.behemothmoon.world.EmissaryEvents.counts(source.getServer(), id);
        String text = "Behemoth Moons fought: " + data.foughtBy(id) + "/" + dev.behemothmoon.config.BMConfig.getI(dev.behemothmoon.config.BMConfig.EMISSARY_MOONS)
                + (counting ? "" : " (not counting yet: Paliers tier below Master)")
                + (data.arrived.contains(id) ? " | the Emissary has come" + (data.camps.containsKey(id) ? " (camp at " + data.camps.get(id).toShortString() + ")" : "") : "")
                + (data.launched.containsKey(id) ? " | his meteorite is on its way" : "")
                + (data.leaves.containsKey(id) ? " | they leave in " + Math.max(0L, (data.leaves.get(id) - overworld.getDayTime()) / 20L) + " s" : "")
                + (data.departed.contains(id) ? " | they went back to Behemoon" : "")
                + (data.awakened.contains(id) ? " | altar awakened" : "");
        source.sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int emissaryFought(CommandSourceStack source, int moons) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        dev.behemothmoon.world.EmissaryData data = dev.behemothmoon.world.EmissaryData.get(source.getServer().overworld());
        data.fought.put(player.getUUID(), moons);
        data.setDirty();
        source.sendSuccess(() -> Component.literal("Behemoth Moons fought set to " + moons + ".").withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int emissaryCall(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            source.sendFailure(Component.literal("The Emissary only comes to the Overworld."));
            return 0;
        }
        dev.behemothmoon.world.EmissaryData data = dev.behemothmoon.world.EmissaryData.get(level);
        dev.behemothmoon.world.EmissaryEvents.removeVisitors(level, player.getUUID()); // the earlier visitors make room
        data.arrived.remove(player.getUUID());
        data.departed.remove(player.getUUID());
        data.leaves.remove(player.getUUID());
        data.setDirty();
        if (!dev.behemothmoon.world.EmissaryEvents.send(level, player)) {
            source.sendFailure(Component.literal("No natural spot 24 to 80 blocks around you (you seem to be surrounded by water or buildings). Move a little and try again."));
            return 0;
        }
        return 1;
    }

    private static int emissaryDepart(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        ServerLevel overworld = source.getServer().overworld();
        dev.behemothmoon.world.EmissaryData data = dev.behemothmoon.world.EmissaryData.get(overworld);
        if (!data.arrived.contains(player.getUUID()) || data.departed.contains(player.getUUID())) {
            source.sendFailure(Component.literal("Your visitors are not here."));
            return 0;
        }
        dev.behemothmoon.world.EmissaryEvents.depart(overworld, data, player.getUUID());
        source.sendSuccess(() -> Component.literal("Your visitors go back to Behemoon.").withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int emissaryReset(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerPlayer player = source.getPlayerOrException();
        dev.behemothmoon.world.EmissaryData data = dev.behemothmoon.world.EmissaryData.get(source.getServer().overworld());
        java.util.UUID id = player.getUUID();
        data.fought.remove(id);
        data.arrived.remove(id);
        data.launched.remove(id);
        data.camps.remove(id);
        data.awakened.remove(id);
        data.leaves.remove(id);
        data.departed.remove(id);
        data.gifted.remove(id);
        data.owed.remove(id);
        data.setDirty();
        source.sendSuccess(() -> Component.literal("The Emissary forgot you (the visitors already here stay).").withStyle(ChatFormatting.AQUA), true);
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

    /**
     * The nearest deep heliorite ore around the player, within a radius in chunks (the chunks are generated if they
     * were not), with a clickable teleport. Searches the depth it generates at (Y -64 to -36).
     */
    @org.jetbrains.annotations.Nullable
    private static dev.behemothmoon.creature.BehemoonCreature nearestCreature(CommandSourceStack source) {
        var box = new net.minecraft.world.phys.AABB(source.getPosition(), source.getPosition()).inflate(16.0);
        return source.getLevel().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, box).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(source.getPosition()))).orElse(null);
    }

    /** null: list the clips; "": release the forced clip; otherwise play and keep that clip (test of the animations). */
    private static int creature(CommandSourceStack source, @org.jetbrains.annotations.Nullable String clip) {
        dev.behemothmoon.creature.BehemoonCreature c = nearestCreature(source);
        if (c == null) {
            source.sendFailure(Component.literal("No creature of the bestiary within 16 blocks."));
            return 0;
        }
        if (clip == null) {
            StringBuilder sb = new StringBuilder();
            c.species().clips.forEach((k, v) -> sb.append(sb.length() == 0 ? "" : ", ").append(k).append(String.format(" (%.2f s)", v)));
            source.sendSuccess(() -> Component.literal(c.species().id + ": " + sb), false);
            return 1;
        }
        if (!c.hold(clip)) {
            source.sendFailure(Component.literal("No clip \"" + clip + "\" on " + c.species().id + "."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(clip.isEmpty() ? c.species().id + ": back to its own clips"
                : c.species().id + " plays \"" + clip + "\" in a loop (release: /behemothmoon creature release)"), false);
        return 1;
    }

    /** The three nearest dens of the Jade Dragon (one per territory of 320 blocks, where the Vale is level and dry). */
    private static int locateDragon(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        if (!level.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
            source.sendFailure(Component.translatable("behemothmoon.locate.dragon.not_here"));
            return 0;
        }
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(source.getPosition());
        var gen = level.getChunkSource().getGenerator();
        var rs = level.getChunkSource().randomState();
        java.util.List<net.minecraft.core.BlockPos> dens = dev.behemothmoon.worldgen.JadeDens.near(level.getSeed(), at.getX(), at.getZ(), 6, 3, gen, rs, level);
        if (dens.isEmpty()) {
            source.sendFailure(Component.translatable("behemothmoon.locate.dragon.none"));
            return 0;
        }
        for (net.minecraft.core.BlockPos den : dens) {
            int dist = (int) Math.round(Math.sqrt(den.distSqr(new net.minecraft.core.BlockPos(at.getX(), den.getY(), at.getZ()))));
            Component coords = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(
                    Component.translatable("chat.coordinates", den.getX(), den.getY(), den.getZ())).withStyle(st -> st
                    .withColor(net.minecraft.ChatFormatting.GREEN)
                    .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,
                            "/tp @s " + den.getX() + " " + (den.getY() + 1) + " " + den.getZ()))
                    .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                            Component.translatable("chat.coordinates.tooltip"))));
            String state = "unknown";
            if (level.hasChunkAt(den)) {
                boolean alive = !level.getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class,
                        new net.minecraft.world.phys.AABB(den).inflate(40.0, 24.0, 40.0), e -> e.baseSpecies().id.equals("dragon_de_jade")).isEmpty();
                state = alive ? "home" : "away";
            }
            String st = state;
            source.sendSuccess(() -> Component.translatable("behemothmoon.locate.dragon.found", coords, dist,
                    Component.translatable("behemothmoon.locate.dragon." + st)), false);
        }
        return dens.size();
    }

    /** v2.27.0 - the three nearest nests of the Drake de Vesh (one per territory of 320 blocks of the scarlet wastes, on its summit). */
    /** v2.36.1 - the stair of the nearest sanctuary, and the arrow to it. */
    private static int locateThalven(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        net.minecraft.core.BlockPos from = net.minecraft.core.BlockPos.containing(source.getPosition());
        net.minecraft.core.BlockPos at = level.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL) ? dev.behemothmoon.thalven.Sanctuaires.pres(level, from, 8000) : null;
        if (at == null) {
            source.sendFailure(Component.translatable("behemothmoon.croissant.carte.ailleurs"));
            return 0;
        }
        net.minecraft.core.BlockPos way = dev.behemothmoon.thalven.Sanctuaires.entree(at);
        int dist = (int) Math.round(Math.hypot(way.getX() - from.getX(), way.getZ() - from.getZ()));
        Component coords = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", way.getX(), way.getY(), way.getZ())).withStyle(st -> st
                .withColor(net.minecraft.ChatFormatting.GREEN)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + way.getX() + " " + (way.getY() + 6) + " " + way.getZ()))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))));
        source.sendSuccess(() -> Component.translatable("behemothmoon.locate.thalven.found", coords, dist), false);
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
            dev.behemothmoon.val.Eclaireuse.route(p, 7, way);
        }
        return 1;
    }

    /** v2.51.0 - the nearest place of this name, found by the relief alone: nobody needs to have been there. */
    private static int lieu(CommandSourceStack source, String nom, boolean aller) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        net.minecraft.server.level.ServerLevel moon = source.getServer().getLevel(dev.behemothmoon.world.Behemoon.LEVEL);
        if (moon == null || !aller && source.getLevel() != moon) {
            source.sendFailure(Component.translatable("behemothmoon.lieu.ailleurs"));
            return 0;
        }
        net.minecraft.core.BlockPos from = source.getLevel() == moon ? net.minecraft.core.BlockPos.containing(source.getPosition()) : net.minecraft.core.BlockPos.ZERO;
        dev.behemothmoon.lieux.Lieu l = dev.behemothmoon.lieux.Lieux.parNom(moon, nom, from, 12000);
        if (l == null) {
            source.sendFailure(Component.translatable("behemothmoon.lieu.aucun"));
            return 0;
        }
        net.minecraft.core.BlockPos at = l.devant();
        int dist = (int) Math.round(Math.hypot(at.getX() - from.getX(), at.getZ() - from.getZ()));
        Component coords = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", at.getX(), at.getY(), at.getZ())).withStyle(st -> st
                .withColor(net.minecraft.ChatFormatting.GREEN)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/behemothmoon lieu " + nom + " aller"))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))));
        source.sendSuccess(() -> Component.translatable("behemothmoon.lieu.trouve", Component.translatable("behemothmoon.lieu." + nom), coords, dist), false);
        if (aller) {
            net.minecraft.server.level.ServerPlayer p = source.getPlayerOrException();
            moon.getChunk(at.getX() >> 4, at.getZ() >> 4);
            int y = Math.max(at.getY(), moon.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()));
            net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(l.x, y, l.z);
            float yaw = (float) Math.toDegrees(Math.atan2(-(c.getX() - at.getX()), c.getZ() - at.getZ()));
            dev.behemothmoon.world.BifrostTravel.carry(p, moon, net.minecraft.world.phys.Vec3.atBottomCenterOf(new net.minecraft.core.BlockPos(at.getX(), y, at.getZ())), yaw, 0);
        }
        return 1;
    }

    private static int locateDrake(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        if (!level.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
            source.sendFailure(Component.translatable("behemothmoon.locate.dragon.not_here"));
            return 0;
        }
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(source.getPosition());
        var gen = level.getChunkSource().getGenerator();
        var rs = level.getChunkSource().randomState();
        java.util.List<net.minecraft.core.BlockPos> nests = dev.behemothmoon.worldgen.DrakeNests.near(level.getSeed(), at.getX(), at.getZ(), 2, 3, gen, rs, level);
        if (nests.isEmpty()) {
            source.sendFailure(Component.translatable("behemothmoon.locate.drake.none"));
            return 0;
        }
        for (net.minecraft.core.BlockPos nest : nests) {
            int dist = (int) Math.round(Math.sqrt(nest.distSqr(new net.minecraft.core.BlockPos(at.getX(), nest.getY(), at.getZ()))));
            Component coords = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(
                    Component.translatable("chat.coordinates", nest.getX(), nest.getY(), nest.getZ())).withStyle(st -> st
                    .withColor(net.minecraft.ChatFormatting.GREEN)
                    .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,
                            "/tp @s " + nest.getX() + " " + (nest.getY() + 1) + " " + nest.getZ()))
                    .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                            Component.translatable("chat.coordinates.tooltip"))));
            String state = "unknown";
            if (level.hasChunkAt(nest)) {
                boolean alive = !level.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class,
                        new net.minecraft.world.phys.AABB(nest).inflate(96.0, 48.0, 96.0), e -> e.isAlive()).isEmpty();
                state = alive ? "home" : "away";
            }
            String st = state;
            source.sendSuccess(() -> Component.translatable("behemothmoon.locate.drake.found", coords, dist,
                    Component.translatable("behemothmoon.locate.drake." + st)), false);
        }
        return nests.size();
    }

    private static int heliorite(CommandSourceStack source, int radius) {
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        net.minecraft.core.BlockPos origin = net.minecraft.core.BlockPos.containing(source.getPosition());
        net.minecraft.world.level.block.Block ore = dev.behemothmoon.registry.MoonSets.DEEP_HELIORITE_ORE.get();
        int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
        net.minecraft.core.BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        int found = 0;
        int minY = Math.max(level.getMinBuildHeight(), -64), maxY = -36;
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int r = 0; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(cx + dx, cz + dz);
                    int x0 = (cx + dx) << 4, z0 = (cz + dz) << 4;
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            for (int y = minY; y <= maxY; y++) {
                                p.set(x0 + x, y, z0 + z);
                                if (chunk.getBlockState(p).is(ore)) {
                                    found++;
                                    double d = p.distSqr(origin);
                                    if (d < bestDist) {
                                        bestDist = d;
                                        best = p.immutable();
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (best != null && r >= 2) {
                break; // the nearest ring that has some, and one more ring around it for a fair "nearest"
            }
        }
        if (best == null) {
            int r = radius;
            source.sendFailure(net.minecraft.network.chat.Component.literal("No heliorite within " + r + " chunks."));
            return 0;
        }
        net.minecraft.core.BlockPos b = best;
        String tp = "/tp @s " + b.getX() + " " + (b.getY() + 1) + " " + b.getZ();
        int count = found;
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Heliorite at " + b.getX() + " " + b.getY() + " " + b.getZ()
                        + " (" + (int) Math.sqrt(b.distSqr(origin)) + " blocks; " + count + " found) ")
                .append(net.minecraft.network.chat.Component.literal("[teleport]").withStyle(style -> style
                        .withColor(net.minecraft.ChatFormatting.GOLD).withUnderlined(true)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, tp)))), false);
        return count;
    }
}
