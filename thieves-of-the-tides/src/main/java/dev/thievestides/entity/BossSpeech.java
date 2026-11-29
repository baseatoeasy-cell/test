package dev.thievestides.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * What a boss says in a fight, like a boss of a real game (29/11, Alexandre): a line when the fight starts, a taunt now
 * and then, a line at some shares of his life (each once a fight), one when he kills a player, one when he falls.
 * The lines are translated (lang: speech.thieves_tides.&lt;boss&gt;.&lt;line&gt;): each player reads them in his game's
 * language. They go to the chat of the players within 48 blocks, and under the boss's bar (client/BossBars: the
 * line synced on the boss, SPEECH and when it was said).
 */
public final class BossSpeech {
    public static final double RANGE = 48.0;
    /** The synced line (its key, empty: none) and the game time it was said. */
    private final EntityDataAccessor<String> line;
    private final EntityDataAccessor<Integer> at;
    private final String boss;
    private final float[] thresholds;
    private final String[] keys;
    private final int taunts;
    /** Lines at shares of life already said (bits), whether the fight's opening was, the next taunt (game time). */
    private int said;
    private boolean engaged;
    private long nextTaunt;

    /** thresholds: shares of life (high to low) and their line ids; taunts: how many taunt.N lines. */
    public BossSpeech(EntityDataAccessor<String> line, EntityDataAccessor<Integer> at, String boss, float[] thresholds, String[] keys, int taunts) {
        this.line = line;
        this.at = at;
        this.boss = boss;
        this.thresholds = thresholds;
        this.keys = keys;
        this.taunts = taunts;
    }

    public static <T extends LivingEntity> EntityDataAccessor<String> lineData(Class<T> c) {
        return SynchedEntityData.defineId(c, EntityDataSerializers.STRING);
    }

    public static <T extends LivingEntity> EntityDataAccessor<Integer> atData(Class<T> c) {
        return SynchedEntityData.defineId(c, EntityDataSerializers.INT);
    }

    public void define(SynchedEntityData data) {
        data.define(line, "");
        data.define(at, 0);
    }

    /** The key of the line now said, or null (client: what to show under the bar). */
    public static String key(String boss, String id) {
        return "speech.thieves_tides." + boss + "." + id;
    }

    /** Says a line (its id under this boss: "engage", "life50", "taunt.2"...). */
    public void say(Mob mob, String id) {
        if (!(mob.level() instanceof ServerLevel sl)) return;
        String k = key(boss, id);
        mob.getEntityData().set(line, k);
        mob.getEntityData().set(at, (int) sl.getGameTime());
        Component msg = Component.empty()
                .append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
                .append(mob.getDisplayName().copy().withStyle(boss.equals("admiral") ? ChatFormatting.GOLD : ChatFormatting.DARK_AQUA))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(k).withStyle(boss.equals("admiral") ? ChatFormatting.RED : ChatFormatting.AQUA, ChatFormatting.ITALIC));
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(mob) < RANGE * RANGE) p.sendSystemMessage(msg);
        }
        nextTaunt = sl.getGameTime() + 400 + mob.getRandom().nextInt(300);
    }

    /** Each tick on the server: the opening when a player is first fought, the lines at shares of life, the taunts. */
    public void tick(Mob mob, boolean busy) {
        if (!(mob.level() instanceof ServerLevel sl) || mob.deathTime > 0) return;
        LivingEntity t = mob.getTarget();
        boolean fightingPlayer = t instanceof Player p && !p.isCreative() && !p.isSpectator();
        if (t == null) {
            if (engaged && mob.tickCount % 20 == 0 && mob.getHealth() >= mob.getMaxHealth()) {
                engaged = false;                                  // healed and alone: a new fight next time
                said = 0;
            }
            return;
        }
        if (!engaged && fightingPlayer) {
            engaged = true;
            say(mob, "engage");
            return;
        }
        if (!engaged) return;
        float share = mob.getHealth() / mob.getMaxHealth();
        for (int i = 0; i < thresholds.length; i++) {
            if ((said & (1 << i)) == 0 && share <= thresholds[i]) {
                said |= 1 << i;
                // a lower share already passed (a big blow): only the lowest is said
                boolean lower = false;
                for (int j = i + 1; j < thresholds.length; j++) if (share <= thresholds[j]) lower = true;
                if (!lower) {
                    say(mob, keys[i]);
                    return;
                }
            }
        }
        if (!busy && fightingPlayer && taunts > 0 && sl.getGameTime() >= nextTaunt) say(mob, "taunt." + mob.getRandom().nextInt(taunts));
    }

    /** Marks a share's line as said (said elsewhere, e.g. with the second phase). */
    public void markSaid(String id) {
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(id)) said |= 1 << i;
    }

    public void save(CompoundTag tag) {
        tag.putInt("SpeechSaid", said);
        tag.putBoolean("SpeechEngaged", engaged);
    }

    public void load(CompoundTag tag) {
        said = tag.getInt("SpeechSaid");
        engaged = tag.getBoolean("SpeechEngaged");
    }

    /** Client: the line now said by this boss and how long ago (ticks), or null. */
    public static String current(LivingEntity mob, EntityDataAccessor<String> line, EntityDataAccessor<Integer> at, int[] ago) {
        String k = mob.getEntityData().get(line);
        if (k.isEmpty()) return null;
        ago[0] = (int) (mob.level().getGameTime() - mob.getEntityData().get(at));
        return k;
    }
}
