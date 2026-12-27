package dev.behemothmoon.liens;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * v2.43.0 - a few of the greatest crafts of other mods now ask for something of Behemoon (Alexandre, 27/12). Our recipe is an ordinary file
 * (recipes/liens/remplace/&lt;mod&gt;/&lt;item&gt;.json); once every recipe is read, the ones of the other mod of the same name step aside - and
 * only then: were ours missing, theirs would stay.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Recettes {

    private static final String DOSSIER = "liens/remplace/";

    private Recettes() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void relire(AddReloadListenerEvent e) {
        RecipeManager m = e.getServerResources().getRecipeManager();
        e.addListener((ResourceManagerReloadListener) x -> remplacer(m));
    }

    private static void remplacer(RecipeManager m) {
        Set<String> noms = new HashSet<>(); // "<mod>/<name>", whatever the folder the other mod keeps it in
        for (Recipe<?> q : m.getRecipes()) {
            if (q.getId().getNamespace().equals(BehemothMoon.MOD_ID) && q.getId().getPath().startsWith(DOSSIER)) {
                noms.add(q.getId().getPath().substring(DOSSIER.length()));
            }
        }
        if (noms.isEmpty()) {
            return;
        }
        List<Recipe<?>> garde = new ArrayList<>();
        Set<String> vus = new HashSet<>();
        for (Recipe<?> q : m.getRecipes()) {
            String p = q.getId().getPath(), n = q.getId().getNamespace() + "/" + p.substring(p.lastIndexOf('/') + 1);
            if (noms.contains(n)) {
                vus.add(n);
            } else {
                garde.add(q);
            }
        }
        m.replaceRecipes(garde);
        noms.removeAll(vus);
        BehemothMoon.LOGGER.info("[Behemoon] links: {} crafts of other mods now ask for something of Behemoon{}", vus.size(), noms.isEmpty() ? "" : "; not found, so added beside: " + noms);
    }
}
