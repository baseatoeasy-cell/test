package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.datagen.LunarEventJson;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Tells the pack maker which configured mobs exist, and suggests real ids when one is wrong. */
public final class SpawnReport {

    private SpawnReport() {
    }

    public static List<String> entityIdsOf(String namespace) {
        return ForgeRegistries.ENTITY_TYPES.getKeys().stream()
                .filter(id -> id.getNamespace().equals(namespace))
                .map(ResourceLocation::toString)
                .sorted()
                .collect(Collectors.toList());
    }

    public static void logReport() {
        LunarEventJson.Report report = LunarEventJson.checkSpawns();
        BehemothMoon.LOGGER.info("Behemoth Moon: {} mob(s) will spawn under the Behemoth Moon: {}",
                report.found().size(),
                report.found().stream().map(e -> e.id().toString()).collect(Collectors.joining(", ")));

        for (BMConfig.SpawnEntry entry : report.unusable()) {
            BehemothMoon.LOGGER.warn("Behemoth Moon: '{}' exists but cannot spawn naturally (category MISC) - skipped.", entry.id());
        }
        if (report.missing().isEmpty()) {
            return;
        }

        Set<String> namespaces = new TreeSet<>();
        for (BMConfig.SpawnEntry entry : report.missing()) {
            BehemothMoon.LOGGER.warn("Behemoth Moon: mob '{}' not found (mod not installed or wrong id) - skipped.", entry.id());
            namespaces.add(entry.id().getNamespace());
        }
        for (String namespace : namespaces) {
            List<String> ids = entityIdsOf(namespace);
            if (ids.isEmpty()) {
                BehemothMoon.LOGGER.warn("Behemoth Moon: no mob at all with the namespace '{}' (is the mod installed? is its id different?).", namespace);
            } else {
                BehemothMoon.LOGGER.warn("Behemoth Moon: mobs available in '{}': {}", namespace, String.join(", ", ids));
            }
        }
        Set<String> installed = new TreeSet<>();
        ForgeRegistries.ENTITY_TYPES.getKeys().forEach(id -> installed.add(id.getNamespace()));
        BehemothMoon.LOGGER.info("Behemoth Moon: namespaces that have mobs: {}", String.join(", ", installed));
        BehemothMoon.LOGGER.info("Behemoth Moon: fix the list in config/behemothmoon-common.toml, then restart the world.");
    }
}
