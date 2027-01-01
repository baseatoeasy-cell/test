package dev.behemothmoon.lieux;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.ModCreatures;
import dev.behemothmoon.val.GolemDuVal;
import dev.behemothmoon.val.RetourDuGolem;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * v2.51.0 - who lives in the places: villagers, beasts, golems, captives. The land is made by many hands at once, off the game's own beat:
 * each chunk only notes that someone is expected there, and they come, once, the first time it wakes. (Soldiers have their posts: ronde/PierreDeRonde.)
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Peuplement extends SavedData {
    private static final ConcurrentLinkedQueue<Long> NOUVEAUX = new ConcurrentLinkedQueue<>();
    private final Set<Long> attendus = new HashSet<>();

    /** From the making of a chunk: someone is expected there. */
    static void attendre(int cx, int cz) {
        NOUVEAUX.add(ChunkPos.asLong(cx, cz));
    }

    private static Peuplement de(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(t -> {
            Peuplement p = new Peuplement();
            for (long k : t.getLongArray("Attendus")) {
                p.attendus.add(k);
            }
            return p;
        }, Peuplement::new, "behemothmoon_peuplement");
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putLongArray("Attendus", attendus.stream().mapToLong(Long::longValue).toArray());
        return t;
    }

    // ------------------------------------------------------------------ who is who

    private static final Map<String, String> GARDES = Map.of("lancier", "garde_lancier", "rempart", "garde_rempart", "archer", "garde_archer", "soigneuse", "garde_soigneuse", "prismiste", "garde_prismiste",
            "eclaireuse", "garde_eclaireuse", "cavalier", "garde_cavalier");

    /** {"legion" or "val", the soldier's name in the round stones}; null: no soldier. In the Legion's places, those of the Vale are captives. */
    @Nullable
    static String[] soldat(boolean legion, String qui) {
        if (java.util.Arrays.asList(dev.behemothmoon.ronde.PierreDeRonde.TROUPES[0]).contains(qui)) {
            return new String[]{"legion", qui};
        }
        if (legion) {
            return null;
        }
        if (qui.equals("gardien_espadon") || qui.equals("gardien_gantelets")) {
            return new String[]{"val", qui};
        }
        String g = GARDES.get(qui.split("_")[0]);
        return g == null ? null : new String[]{"val", g};
    }

    /** The masters come from their vigil stones. */
    static boolean personne(String qui) {
        return qui.equals("korvath") || qui.equals("ysmera") || qui.equals("chef_des_legions") || qui.equals("thalven");
    }

    private static final List<String> COULEURS = List.of("turquoise", "ivoire", "jade");

    /** One of them, where he is expected; null if he cannot come. */
    @Nullable
    static Mob creer(ServerLevel w, boolean legion, String qui, double x, double y, double z, float yaw) {
        Mob m;
        if (qui.startsWith("crescent_")) {
            var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id(qui.replaceAll("_\\d$", "")));
            if (t == null || !(t.create(w) instanceof dev.behemothmoon.entity.TravellerMob v)) {
                return null;
            }
            v.moveTo(x, y, z, yaw, 0); // (not "finalized": a scout would bring his own mage and his cart)
            if (v instanceof dev.behemothmoon.entity.CrescentTraveller e && qui.matches(".*_\\d")) {
                CompoundTag s = new CompoundTag();
                e.addAdditionalSaveData(s);
                s.putInt("Skin", qui.charAt(qui.length() - 1) - '0');
                e.readAdditionalSaveData(s);
            }
            v.rester(v.blockPosition());
            v.setPersistenceRequired();
            return v;
        }
        String couleur = COULEURS.stream().filter(qui::contains).findFirst().orElse(null);
        if (qui.startsWith("val_") || qui.startsWith("croissant_")) {
            Villager v = EntityType.VILLAGER.create(w);
            if (v == null) {
                return null;
            }
            v.moveTo(x, y, z, yaw, 0);
            ForgeEventFactory.onFinalizeSpawn(v, w, w.getCurrentDifficultyAt(v.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            String type = qui.startsWith("val_") ? "selenien_" + (couleur == null ? COULEURS.get(w.random.nextInt(3)) : couleur) + (qui.endsWith("_echarpe") ? "_echarpe" : qui.endsWith("_apparat") ? "_apparat" : "")
                    : "croissant_" + qui.substring(qui.length() - 1);
            var t = BuiltInRegistries.VILLAGER_TYPE.getOptional(BehemothMoon.id(type));
            if (t.isEmpty()) {
                BehemothMoon.LOGGER.error("[Behemoon] no such people: {}", type);
                return null;
            }
            v.setVillagerData(new VillagerData(t.get(), VillagerProfession.NONE, 1));
            if (qui.contains("_enfant_")) {
                v.setAge(-24000);
            }
            m = v;
        } else {
            String[] g = soldat(false, qui.replace("_nu", ""));
            String id = g != null ? g[1] : qui.startsWith("valcorne_") ? "valcorne" : qui;
            var type = ModCreatures.TYPES.get(id);
            if (type == null || !type.isPresent()) {
                var autre = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id(id));
                Entity e = autre == null || autre == EntityType.PIG ? null : autre.create(w);
                if (!(e instanceof Mob q)) {
                    BehemothMoon.LOGGER.error("[Behemoon] no such creature: {}", qui);
                    return null;
                }
                m = q;
                m.moveTo(x, y, z, yaw, 0);
                ForgeEventFactory.onFinalizeSpawn(m, w, w.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            } else {
                BehemoonCreature c = type.get().create(w);
                if (c == null) {
                    return null;
                }
                m = c;
                c.moveTo(x, y, z, yaw, 0);
                ForgeEventFactory.onFinalizeSpawn(c, w, w.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.STRUCTURE, null, null);
                var v = c.baseSpecies().variants;
                for (int i = 0; i < v.size(); i++) {
                    if (v.get(i).equals(qui) || g != null && couleur != null && v.get(i).endsWith("_" + couleur)) {
                        c.setVariant(i);
                        c.applySpeciesAttributes();
                    }
                }
                c.home = c.blockPosition();
                if (id.equals(GolemDuVal.ID)) {
                    c.getPersistentData().putBoolean(RetourDuGolem.VILLAGE, true);
                }
            }
        }
        m.setYHeadRot(yaw);
        m.yBodyRot = yaw;
        m.setPersistenceRequired();
        return m;
    }

    // ------------------------------------------------------------------ their coming

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 10 != 3 || !l.dimension().equals(Behemoon.LEVEL)) {
            return;
        }
        Peuplement p = de(l);
        for (Long k = NOUVEAUX.poll(); k != null; k = NOUVEAUX.poll()) {
            p.attendus.add(k);
            p.setDirty();
        }
        List<Long> faits = new ArrayList<>();
        for (long k : p.attendus) {
            ChunkPos c = new ChunkPos(k);
            if (l.getChunkSource().isPositionTicking(k) && l.areEntitiesLoaded(k)) {
                faits.add(k);
                venir(l, c);
                if (faits.size() >= 6) {
                    break;
                }
            }
        }
        if (!faits.isEmpty()) {
            faits.forEach(p.attendus::remove);
            p.setDirty();
        }
    }

    private static void venir(ServerLevel l, ChunkPos c) {
        int x0 = c.getMinBlockX(), z0 = c.getMinBlockZ(), n = 0;
        for (Lieu q : Lieux.sur(Lieux.Monde.de(l), x0, z0, x0 + 15, z0 + 15, null)) {
            BlockPos coeur = q.village == null ? null : new BlockPos(q.x, q.y + q.village.pieces.get(0).y + 1, q.z);
            for (Lieu.Corps b : q.corps()) {
                boolean legion = b.plan().nom.startsWith("legion/");
                for (Plan.Habitant h : b.plan().habitants) {
                    int x = b.wx(h.x(), h.z()), z = b.wz(h.x(), h.z());
                    if (x >> 4 == c.x && z >> 4 == c.z && soldat(legion, h.qui()) == null && !personne(h.qui())) {
                        n += poser(l, legion, h.qui(), h.geste(), x, b.y() + h.y(), z, h.yaw() + 90 * b.k(), coeur);
                    }
                }
            }
            if (q.village != null) {
                for (Village.Hote h : q.village.hotes) {
                    int x = q.x + h.x(), z = q.z + h.z();
                    if (x >> 4 == c.x && z >> 4 == c.z && soldat(false, h.qui()) == null) {
                        int i = Village.c(h.x(), h.z()), y = q.y + h.y();
                        if (q.village.garde[i]) { // (the land there is the relief's own: its true ground)
                            y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + Math.max(0, h.y() - q.village.sol[i] - 1);
                        }
                        n += poser(l, false, h.qui(), "", x, y, z, h.yaw(), coeur);
                    }
                }
            }
        }
        if (n > 0) {
            BehemothMoon.LOGGER.debug("[Behemoon] {} came to live in the chunk {}", n, c);
        }
    }

    /** Left aside: Thalven comes to the refuge by himself (thalven/Refuge), a cart is a block. */
    private static boolean ailleurs(String qui) {
        return qui.equals("thalven_voyageur") || qui.equals("crescent_cart");
    }

    private static int poser(ServerLevel l, boolean legion, String qui, String geste, int x, int y, int z, int yaw, @Nullable BlockPos coeur) {
        if (ailleurs(qui)) {
            return 0;
        }
        if (qui.equals("varkhun")) {
            return Antre.poser(l, new BlockPos(x, y, z), yaw) ? 1 : 0;
        }
        Mob m = creer(l, legion, qui, x + 0.5, y, z + 0.5, yaw);
        if (m == null) {
            return 0;
        }
        for (int i = 0; i < 3 && !l.noCollision(m); i++) { // (a slab under his feet, a step)
            m.setPos(m.getX(), m.getY() + 0.5, m.getZ());
        }
        if (m instanceof BehemoonCreature c && qui.equals(GolemDuVal.ID) && coeur != null) {
            c.home = coeur;
        }
        if (legion && (m instanceof Villager || qui.endsWith("_nu") || soldat(false, qui) != null)) {
            Prisonniers.enfermer(l, m);
        }
        return l.addFreshEntity(m) ? 1 : 0;
    }

    /** Nor by the mod's own hand (world/RegolithLife, ScarletLife): the night's Trackers, the caves' beasts stay out of every place. */
    @SubscribeEvent
    public static void intrus(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getLevel() instanceof ServerLevel l) || !(e.getEntity() instanceof Mob m) || !l.dimension().equals(Behemoon.LEVEL) || Pose.ancien) {
            return;
        }
        MobSpawnType t = m.getSpawnType();
        if ((t == MobSpawnType.NATURAL || t == null && m instanceof dev.behemothmoon.entity.BehemothCreature) && !m.getPersistentData().contains(dev.behemothmoon.batir.Levee.LEVE)
                && !Lieux.sur(Lieux.Monde.de(l), m.getBlockX(), m.getBlockZ(), m.getBlockX(), m.getBlockZ(), null).isEmpty()) {
            e.setCanceled(true);
        }
    }

    /** No beast of the wild appears by itself inside a village or a stronghold: who lives there has been brought there. */
    @SubscribeEvent
    public static void apparition(MobSpawnEvent.PositionCheck e) {
        net.minecraft.world.level.ServerLevelAccessor a = e.getLevel();
        if (e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION
                || !a.getLevel().dimension().equals(Behemoon.LEVEL) || Pose.ancien) {
            return;
        }
        int x = (int) Math.floor(e.getX()), z = (int) Math.floor(e.getZ());
        if (!Lieux.sur(Lieux.Monde.de(a.getLevel()), x, z, x, z, null).isEmpty()) {
            e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }
}
