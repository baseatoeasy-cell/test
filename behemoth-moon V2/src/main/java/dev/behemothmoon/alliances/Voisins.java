package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.alliances.aura.AuraDuJade;
import dev.behemothmoon.arsenal.Arsenal;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.SaplingGrowTreeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.Map;

/** v2.49.0 - the small things done for two neighbours: the jade trees' aura (Nature's Aura), the selenite keel (Immersive Aircraft). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Voisins {

    private Voisins() {
    }

    // ------------------------------------------------------------------ the jade trees

    /** Around each player, every two seconds, some leaves are looked at: those of jade breathe. */
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (e.player.tickCount % 20 == 5) {
            quille(e.player.level());
        }
        if (e.player instanceof ServerPlayer p && p.tickCount % 40 == 17 && Alliances.la("naturesaura") && souffler(p, 96) > 0) {
            ModTriggers.award(p, "aura_de_jade");
        }
    }

    public static int souffler(ServerPlayer p, int essais) {
        ServerLevel w = p.serverLevel();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int i = 0; i < essais && n < 4; i++) {
            q.set(p.getX() + w.random.nextInt(49) - 24, p.getY() + w.random.nextInt(25) - 6, p.getZ() + w.random.nextInt(49) - 24);
            if (w.isLoaded(q) && AuraDuJade.feuille(w.getBlockState(q)) && AuraDuJade.souffle(w, q.immutable(), AuraDuJade.FEUILLE)) {
                n++;
            }
        }
        return n;
    }

    @SubscribeEvent
    public static void pousse(SaplingGrowTreeEvent e) {
        if (Alliances.la("naturesaura") && e.getLevel() instanceof ServerLevel w && w.getBlockState(e.getPos()).is(BehemoonBlocks.JADE_SAPLING.get())) {
            AuraDuJade.souffle(w, e.getPos(), AuraDuJade.ARBRE);
        }
    }

    // ------------------------------------------------------------------ the selenite keel

    /** What it adds to the engine: on Behemoon, elsewhere (the pilot's own game reckons it, so it is set there, for the world he is in). */
    public static final float LA_HAUT = 0.9F, AILLEURS = 0.3F;
    private static Object registre;
    private static Object vitesse;
    private static Method lire, mettre;
    private static boolean rate;

    @SuppressWarnings("unchecked")
    public static void quille(Level l) {
        if (rate || !l.isClientSide || !Alliances.la("immersive_aircraft")) {
            return;
        }
        try {
            if (registre == null) {
                Class<?> r = Class.forName("immersive_aircraft.item.upgrade.VehicleUpgradeRegistry"), s = Class.forName("immersive_aircraft.item.upgrade.VehicleStat"),
                        u = Class.forName("immersive_aircraft.item.upgrade.VehicleUpgrade");
                vitesse = ((Map<String, Object>) s.getField("STATS").get(null)).get("engineSpeed");
                lire = r.getMethod("getUpgrade", Item.class);
                mettre = u.getMethod("set", s, float.class);
                registre = r.getField("INSTANCE").get(null);
            }
            Object u = lire.invoke(registre, Arsenal.objet("quille_selenite"));
            if (u != null) {
                mettre.invoke(u, vitesse, l.dimension() == Behemoon.LEVEL ? LA_HAUT : AILLEURS);
            }
        } catch (ReflectiveOperationException | RuntimeException x) {
            rate = true;
            BehemothMoon.LOGGER.warn("[Behemoon] the selenite keel keeps one speed everywhere: {}", x.toString());
        }
    }

    /** (The tests.) */
    public static float vitesse() {
        try {
            Object u = lire.invoke(registre, Arsenal.objet("quille_selenite"));
            for (Method m : u.getClass().getMethods()) {
                if (m.getName().equals("get")) {
                    return (Float) m.invoke(u, vitesse);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException x) {
            return -1;
        }
        return -1;
    }
}
