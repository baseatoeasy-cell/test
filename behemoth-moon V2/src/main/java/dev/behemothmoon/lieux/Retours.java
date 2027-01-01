package dev.behemothmoon.lieux;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.TravellerMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** v2.51.0 - a mage or a scout who guards a place of the Crescent comes back to it a day after his death, as the Vale's golems do (val/RetourDuGolem). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Retours extends SavedData {
    private static final int DELAI = 24000;

    private record Attente(String type, BlockPos ou, long quand, int skin) {
    }

    private final List<Attente> l = new ArrayList<>();

    private static Retours de(ServerLevel w) {
        return w.getDataStorage().computeIfAbsent(t -> {
            Retours r = new Retours();
            for (Tag x : t.getList("L", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) x;
                r.l.add(new Attente(c.getString("Type"), BlockPos.of(c.getLong("Ou")), c.getLong("Quand"), c.getInt("Skin")));
            }
            return r;
        }, Retours::new, "behemothmoon_retours_du_croissant");
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag n = new ListTag();
        for (Attente a : l) {
            CompoundTag c = new CompoundTag();
            c.putString("Type", a.type);
            c.putLong("Ou", a.ou.asLong());
            c.putLong("Quand", a.quand);
            c.putInt("Skin", a.skin);
            n.add(c);
        }
        t.put("L", n);
        return t;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (!e.isCanceled() && e.getEntity() instanceof TravellerMob m && m.level() instanceof ServerLevel w && m.chezLui() != null) {
            Retours r = de(w);
            r.l.add(new Attente(EntityType.getKey(m.getType()).getPath(), m.chezLui(), w.getGameTime() + DELAI, m instanceof dev.behemothmoon.entity.CrescentTraveller t ? t.skin() : -1));
            r.setDirty();
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel w) || w.getGameTime() % 100 != 31) {
            return;
        }
        Retours r = de(w);
        for (Iterator<Attente> i = r.l.iterator(); i.hasNext(); ) {
            Attente a = i.next();
            if (w.getGameTime() < a.quand || !w.isPositionEntityTicking(a.ou)) {
                continue;
            }
            var m = Peuplement.creer(w, false, a.type + (a.skin >= 0 ? "_" + a.skin : ""), a.ou.getX() + 0.5, a.ou.getY(), a.ou.getZ() + 0.5, w.random.nextFloat() * 360);
            if (m != null && w.addFreshEntity(m)) {
                w.sendParticles(ParticleTypes.REVERSE_PORTAL, m.getX(), m.getY() + 1, m.getZ(), 50, 0.3, 0.8, 0.3, 0.1);
                w.playSound(null, a.ou, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1, 0.8F);
            }
            i.remove();
            r.setDirty();
        }
    }
}
