package dev.behemothmoon.creature;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashSet;
import java.util.Set;

/**
 * v2.36.0 - what a boss says in a fight, in the chat, in the player's own language (as Korvath's lines, which this replaces).
 * The great moments are said once a fight and always pass; the remarks on the moment (someone drinks, runs, falls) are rare:
 * eight seconds at least after any line, and each one not again before a minute.
 */
public final class Voix {
    /** (A boss makes its voice in its constructor.) */
    public interface Factory {
        Voix make(LivingEntity who);
    }

    private static final ResourceLocation FONT = new ResourceLocation("behemothmoon", "korvath");
    private static final double RANGE = 48.0;
    private final LivingEntity who;
    private final String prefix;
    private final int icon, name, text;
    private final Set<String> said = new HashSet<>();
    private final java.util.Map<String, Long> last = new java.util.HashMap<>();
    private long quiet;

    public Voix(LivingEntity who, String id, int icon, int name, int text) {
        this.who = who;
        this.prefix = "dialogue.behemothmoon." + id + ".";
        this.icon = icon;
        this.name = name;
        this.text = text;
    }

    /** A line of the fight itself: once a fight. */
    public void once(String id) {
        if (said.add(id)) {
            send(id);
        }
    }

    /** A line that comes back with its moment (the great blow), at most every half minute. */
    public void again(String id) {
        long now = who.level().getGameTime();
        if (now - last.getOrDefault(id, -10000L) >= 600) {
            send(id);
        }
    }

    /** A remark. */
    public void remark(String id) {
        long now = who.level().getGameTime();
        if (now >= quiet && now - last.getOrDefault(id, -10000L) >= 1200) {
            send(id);
        }
    }

    /** v2.36.0 - said whatever was said before (an answer to a player). */
    public void dire(String id) {
        send(id);
    }

    /** v2.38.0 - the same, with something to name in it. */
    public void dire(String id, Object... with) {
        send(id, with);
    }

    private void send(String id, Object... with) {
        if (!(who.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        last.put(id, now);
        quiet = now + 160;
        Component line = Component.empty()
                .append(Component.literal("\uE872 ").withStyle(s -> s.withFont(FONT).withColor(icon)))
                .append(Component.translatable(prefix + "nom").append("  ").withStyle(s -> s.withFont(FONT).withColor(name)))
                .append(Component.translatable(prefix + id, with).withStyle(s -> s.withFont(FONT).withColor(text)));
        for (ServerPlayer p : level.players()) {
            if (who.distanceToSqr(p) <= RANGE * RANGE) {
                p.sendSystemMessage(line, false);
            }
        }
    }

    /** What everyone may remark on: the target drinks or eats, runs away, hides behind a shield; called every second. */
    public void watch(LivingEntity t, double distance) {
        if (t == null) {
            return;
        }
        if (t.isUsingItem() && (t.getUseItem().isEdible() || t.getUseItem().getItem() instanceof net.minecraft.world.item.PotionItem)) {
            remark("soin");
        } else if (distance > 20.0) {
            remark("fuite");
        } else if (t.isBlocking() && distance < 6.0) {
            remark("bouclier");
        } else if (RoyalGuard.is(t)) {
            remark("val");
        }
    }

    public void reset() {
        said.clear();
    }

    public void save(CompoundTag tag) {
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        said.forEach(s -> l.add(net.minecraft.nbt.StringTag.valueOf(s)));
        tag.put("VoixDites", l);
    }

    public void load(CompoundTag tag) {
        said.clear();
        tag.getList("VoixDites", 8).forEach(t -> said.add(t.getAsString()));
    }
}
