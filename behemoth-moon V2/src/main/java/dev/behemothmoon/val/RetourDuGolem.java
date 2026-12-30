package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.ModCreatures;
import dev.behemothmoon.ronde.Soldats;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The golem of a village comes back (Alexandre, 30/12): a day after its fall its people have built it again, at the heart of
 * the village, as long as one Sélénien still lives there. Only the golem that came with a village (ForgeData: VILLAGE), not
 * the one of a player nor the one of an egg.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class RetourDuGolem extends SavedData {

    /** In the golem's ForgeData, written with the village that brings it. */
    public static final String VILLAGE = "GolemDeVillage";
    static final int DELAI = System.getenv("VAL_ESSAI") != null ? 400 : 24000;

    private record Attente(BlockPos coeur, long quand) {
    }

    private final List<Attente> attentes = new ArrayList<>();

    private static RetourDuGolem de(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(RetourDuGolem::lire, RetourDuGolem::new, "behemothmoon_golems_de_village");
    }

    private static RetourDuGolem lire(CompoundTag t) {
        RetourDuGolem r = new RetourDuGolem();
        for (Tag x : t.getList("Attentes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            r.attentes.add(new Attente(BlockPos.of(c.getLong("Coeur")), c.getLong("Quand")));
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        for (Attente a : attentes) {
            CompoundTag c = new CompoundTag();
            c.putLong("Coeur", a.coeur.asLong());
            c.putLong("Quand", a.quand);
            l.add(c);
        }
        t.put("Attentes", l);
        return t;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (!e.isCanceled() && e.getEntity() instanceof BehemoonCreature m && m.level() instanceof ServerLevel l && m.owner == null
                && m.home != null && GolemDuVal.is(m) && m.getPersistentData().getBoolean(VILLAGE)) {
            RetourDuGolem r = de(l);
            r.attentes.add(new Attente(m.home.immutable(), l.getGameTime() + DELAI));
            r.setDirty();
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 100 != 7) {
            return;
        }
        RetourDuGolem r = de(l);
        for (Iterator<Attente> i = r.attentes.iterator(); i.hasNext(); ) {
            Attente a = i.next();
            if (l.getGameTime() >= a.quand && l.isPositionEntityTicking(a.coeur) && revenir(l, a.coeur)) {
                i.remove();
                r.setDirty();
            }
        }
    }

    private static boolean revenir(ServerLevel l, BlockPos coeur) {
        if (l.getEntitiesOfClass(Villager.class, new AABB(coeur).inflate(64, 24, 64), v -> v.isAlive() && ValCitizens.look(v) != null).isEmpty()) {
            return false; // no one left to build it
        }
        var type = ModCreatures.TYPES.get(GolemDuVal.ID).get();
        Vec3 at = Soldats.place(l, type, Vec3.atBottomCenterOf(coeur), 8);
        BehemoonCreature g = at == null ? null : type.create(l);
        if (g == null) {
            return false;
        }
        g.moveTo(at.x, at.y, at.z, l.getRandom().nextFloat() * 360, 0);
        g.finalizeSpawn(l, l.getCurrentDifficultyAt(coeur), MobSpawnType.EVENT, null, null);
        g.owner = null;
        g.home = coeur;
        g.getPersistentData().putBoolean(VILLAGE, true);
        g.setPersistenceRequired();
        if (!l.addFreshEntity(g)) {
            return false;
        }
        g.perform(0, g.getYRot(), "eveil");
        return true;
    }
}
