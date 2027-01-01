package dev.behemothmoon.thalven;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.VoyageurLibere;
import dev.behemothmoon.lieux.Genre;
import dev.behemothmoon.lieux.Lieu;
import dev.behemothmoon.lieux.Lieux;
import dev.behemothmoon.lieux.Plan;
import dev.behemothmoon.registry.ModCreatures;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.51.0 - Thalven after his cave (Alexandre, 01/01: "on doit pouvoir le croiser dans les refuges"): freed, he rests three days by his stone; then he goes from refuge
 * to refuge. He is always there the first time one comes to one of them, and about every other day afterwards; there is but one of him.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Refuge extends SavedData {
    private static final long REPOS = 3 * 24000L;
    private long libre = -1;
    private final Set<UUID> amis = new HashSet<>(), servis = new HashSet<>();
    private final Set<Long> vus = new HashSet<>();
    /** Each refuge's last throw: the day, and whether he is there. */
    private final Map<Long, long[]> jours = new HashMap<>();
    @Nullable
    private UUID lui;
    private long ou;

    public static Refuge de(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(Refuge::lire, Refuge::new, "behemothmoon_thalven_libre");
    }

    private static Refuge lire(CompoundTag t) {
        Refuge r = new Refuge();
        r.libre = t.contains("Libre") ? t.getLong("Libre") : -1;
        for (Tag u : t.getList("Amis", 11)) {
            r.amis.add(NbtUtils.loadUUID(u));
        }
        for (Tag u : t.getList("Servis", 11)) {
            r.servis.add(NbtUtils.loadUUID(u));
        }
        for (long k : t.getLongArray("Vus")) {
            r.vus.add(k);
        }
        r.lui = t.hasUUID("Lui") ? t.getUUID("Lui") : null;
        r.ou = t.getLong("Ou");
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        if (libre >= 0) {
            t.putLong("Libre", libre);
        }
        ListTag a = new ListTag(), s = new ListTag();
        amis.forEach(u -> a.add(NbtUtils.createUUID(u)));
        servis.forEach(u -> s.add(NbtUtils.createUUID(u)));
        t.put("Amis", a);
        t.put("Servis", s);
        t.putLongArray("Vus", vus.stream().mapToLong(Long::longValue).toArray());
        if (lui != null) {
            t.putUUID("Lui", lui);
            t.putLong("Ou", ou);
        }
        return t;
    }

    /** What he owes to whom goes with him. */
    public void retenir(Set<UUID> amis, Set<UUID> servis, long quand) {
        this.amis.addAll(amis);
        this.servis.addAll(servis);
        if (libre < 0) {
            libre = quand;
        }
        setDirty();
    }

    public boolean remis(ServerLevel l) {
        return libre >= 0 && l.getServer().overworld().getGameTime() - libre > REPOS;
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 100 != 57 || !l.dimension().equals(Behemoon.LEVEL) || l.players().isEmpty()) {
            return;
        }
        Refuge r = de(l);
        if (!r.remis(l)) {
            return;
        }
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator()) {
                continue;
            }
            Lieu q = Lieux.pres(l, Genre.REFUGE, null, p.blockPosition(), 90);
            if (q == null) {
                continue;
            }
            BlockPos at = place(q);
            if (at == null || !l.isPositionEntityTicking(at)) {
                continue;
            }
            long k = at.asLong(), jour = l.getDayTime() / 24000;
            long[] d = r.jours.get(k);
            if (d == null || d[0] != jour) {
                boolean premiere = !r.vus.contains(k);
                d = new long[]{jour, premiere || new java.util.Random(k ^ jour * 7919 ^ l.getSeed()).nextInt(2) == 0 ? 1 : 0};
                r.jours.put(k, d);
            }
            boolean la = r.lui != null && r.ou == k && l.getEntity(r.lui) instanceof LivingEntity v && v.isAlive();
            if (d[1] == 1 && !la) {
                r.venir(l, at, k);
            } else if (d[1] == 0 && la && l.getEntity(r.lui) instanceof VoyageurLibere v && l.getNearestPlayer(v, 24) == null) {
                v.partir();
                r.lui = null;
                r.setDirty();
            }
            return;
        }
    }

    @Nullable
    private static BlockPos place(Lieu q) {
        for (Lieu.Corps c : q.corps()) {
            for (Plan.Habitant h : c.plan().habitants) {
                if (h.qui().equals("thalven_voyageur")) {
                    return new BlockPos(c.wx(h.x(), h.z()), c.y() + h.y(), c.wz(h.x(), h.z()));
                }
            }
        }
        return null;
    }

    private void venir(ServerLevel l, BlockPos at, long k) {
        if (lui != null && l.getEntity(lui) instanceof VoyageurLibere v) {
            v.partir();
        }
        var t = ModCreatures.TYPES.get("thalven_voyageur");
        if (t == null || !(t.get().create(l) instanceof VoyageurLibere v)) {
            return;
        }
        v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, l.random.nextFloat() * 360, 0);
        v.installer(at, amis, servis);
        if (l.addFreshEntity(v)) {
            lui = v.getUUID();
            ou = k;
            vus.add(k);
            setDirty();
        }
    }

    /** Is this one the Thalven of today? (One left asleep in a far chunk while another came elsewhere is not.) */
    public boolean cestLui(VoyageurLibere v) {
        return lui == null || lui.equals(v.getUUID());
    }
}
