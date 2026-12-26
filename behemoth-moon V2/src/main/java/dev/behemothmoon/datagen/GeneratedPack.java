package dev.behemothmoon.datagen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.resource.PathPackResources;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A built-in data pack whose content is generated from the config every time the game loads data.
 * It holds the Enhanced Celestials lunar event "behemothmoon:behemoth_moon".
 * The files are written to config/behemothmoon/generated_datapack/ so they can be inspected (not edited).
 */
public final class GeneratedPack {

    public static final String PACK_ID = "behemothmoon_generated";
    /** Data pack format of Minecraft 1.20.1. */
    private static final int PACK_FORMAT = 15;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private GeneratedPack() {
    }

    public static Path directory() {
        return FMLPaths.CONFIGDIR.get().resolve(BehemothMoon.MOD_ID).resolve("generated_datapack");
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        event.addRepositorySource(packConsumer -> {
            Pack pack = Pack.readMetaAndCreate(
                    PACK_ID,
                    Component.literal("Behemoth Moon (from config)"),
                    true, // always on: the lunar event must exist for the mod to work
                    GeneratedPack::open,
                    PackType.SERVER_DATA,
                    Pack.Position.TOP,
                    PackSource.DEFAULT);
            if (pack != null) {
                packConsumer.accept(pack);
            } else {
                BehemothMoon.LOGGER.error("Behemoth Moon: could not create the generated data pack in {}", directory());
            }
        });
    }

    private static synchronized PackResources open(String id) {
        Path dir = directory();
        try {
            writeFiles(dir);
        } catch (IOException e) {
            BehemothMoon.LOGGER.error("Behemoth Moon: failed to write the generated data pack to {}", dir, e);
        }
        return new PathPackResources(id, true, dir);
    }

    private static void writeFiles(Path dir) throws IOException {
        JsonObject mcmeta = new JsonObject();
        JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", PACK_FORMAT);
        pack.addProperty("description", "Behemoth Moon - generated from config/behemothmoon-common.toml");
        mcmeta.add("pack", pack);
        write(dir.resolve("pack.mcmeta"), GSON.toJson(mcmeta));

        write(dir.resolve("README.txt"),
                "This folder is generated automatically by the Behemoth Moon mod every time the game loads data.\n"
                        + "Do NOT edit it: change config/behemothmoon-common.toml instead, then restart the world.\n");

        Path eventFile = dir.resolve("data").resolve(BehemothMoon.MOD_ID)
                .resolve("enhancedcelestials").resolve("lunar").resolve("event")
                .resolve(BehemothMoon.LUNAR_EVENT_ID.getPath() + ".json");
        write(eventFile, GSON.toJson(LunarEventJson.build()));
        write(eventFile.resolveSibling(dev.behemothmoon.vesh.LuneVesh.ID.getPath() + ".json"), GSON.toJson(LunarEventJson.vesh()));
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        if (Files.exists(file) && Files.readString(file, StandardCharsets.UTF_8).equals(content)) {
            return;
        }
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
