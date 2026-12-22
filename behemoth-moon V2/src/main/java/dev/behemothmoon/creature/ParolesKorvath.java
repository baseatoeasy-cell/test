package dev.behemothmoon.creature;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import java.util.List;

/** One instance per boss. The client localizes the payload using its language pack. */
public final class ParolesKorvath {
    private static final ResourceLocation FONT = new ResourceLocation("behemothmoon", "korvath");
    public static final String PREFIX = "dialogue.behemothmoon.korvath.";
    private static final String KEY = "KvMessagesV8";
    private static final int RANGE = 48;
    record Cue(String action, int at, String id, int once) {}
    static final List<Cue> LINES = List.of(
        new Cue("entree",    15, "defi",          1),
        new Cue("entree",   105, "titans",        2),
        new Cue("charge",    21, "charge",        0),
        new Cue("ascension",  7, "force",         4),
        new Cue("ascension", 54, "accord",        8),
        new Cue("cercle",    20, "cercle",        0),
        new Cue("rempart",   16, "rempart",       0),
        new Cue("apogee",     2, "assez",        16),
        new Cue("apogee",    25, "sentence",     32),
        new Cue("verdict",    3, "verdict",       0),
        new Cue("chute",      5, "pardon",       64),
        new Cue("chute",     46, "seigneur",    128)
    );
    private int seen;
    private String previousAction="";
    private int previousFrame=-1;

    String due(String action,int frame) {
        if (previousFrame==frame && previousAction.equals(action)) return null;
        previousAction=action;
        previousFrame=frame;
        for (Cue cue : LINES) {
            if (cue.at()!=frame || !cue.action().equals(action) || (seen & cue.once())!=0) continue;
            seen |= cue.once();
            return cue.id();
        }
        return null;
    }
    static Component message(String id) {
        return Component.empty()
            .append(Component.literal("\uE872 ").withStyle(s -> s.withFont(FONT).withColor(0xFF5743)))
            .append(Component.literal("Korvath  ").withStyle(s -> s.withFont(FONT).withColor(0xFFC66F)))
            .append(Component.translatable(PREFIX+id).withStyle(s -> s.withFont(FONT).withColor(0xFFE1C6)));
    }
    void tick(Korvath owner,ServerLevel world,String action,int frame) {
        String id=due(action,frame);
        if (id==null) return;
        Component line=message(id);
        for (ServerPlayer player:world.players()) {
            if (owner.distanceToSqr(player)<=RANGE*RANGE) player.sendSystemMessage(line,false);
        }
    }
    void save(CompoundTag tag) {tag.putInt(KEY,seen);}
    void load(CompoundTag tag) {
        seen=tag.getInt(KEY);
        previousAction="";
        previousFrame=-1;
    }
}

