package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.AdmiralEntity;
import dev.thievestides.entity.BossSpeech;
import dev.thievestides.entity.SeaLordEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The bars of the Lord of the Seas and of the Admiral (29/11, Alexandre: "une barre de vie custom à lui, qui rend
 * bien"), drawn in place of the game's (textures/gui/boss_bars.png, tools/make_bossbars.py): a frame of his own
 * with his medallion (the Lord's skull and tridents, the Navy's anchor), the life as moving sea or fire (brighter in
 * the second phase: the server turns the bar's colour then), the life just lost fading after it, a mark where the
 * second phase begins, his name above, and under it what he has just said (BossSpeech).
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BossBars {
    private static final ResourceLocation TEX = ThievesTides.id("textures/gui/boss_bars.png");
    private static final int TEX_W = 256, TEX_H = 128, TRACK_X = 30, TRACK_Y = 13, TRACK_W = 220, TRACK_H = 8;
    /** Per bar: the life shown by the pale trail, and until when it holds before falling. */
    private static final Map<UUID, float[]> TRAIL = new HashMap<>();

    private BossBars() {}

    private static int kindOf(LerpingBossEvent b) {
        if (b.getName().getContents() instanceof TranslatableContents t) {
            if (t.getKey().equals("entity.thieves_tides.sea_lord")) return 0;
            if (t.getKey().equals("entity.thieves_tides.admiral")) return 1;
        }
        return -1;
    }

    @SubscribeEvent
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress ev) {
        LerpingBossEvent b = ev.getBossEvent();
        int kind = kindOf(b);
        if (kind < 0) return;
        ev.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = ev.getGuiGraphics();
        Font font = mc.font;
        int x = g.guiWidth() / 2 - 128, y = ev.getY();
        float time = mc.level == null ? 0.0F : (mc.level.getGameTime() % 100000L) + ev.getPartialTick();
        boolean second = kind == 0 ? b.getColor() == BossEvent.BossBarColor.PURPLE : b.getColor() == BossEvent.BossBarColor.YELLOW;
        float life = Mth.clamp(b.getProgress(), 0.0F, 1.0F);

        // the name, in his colours
        Component name = b.getName();
        int nw = font.width(name);
        g.drawString(font, name, g.guiWidth() / 2 - nw / 2, y - 9, kind == 0 ? 0xC8FFF0 : 0xFFE296, true);
        // the frame and medallion
        int fy = y - 2;
        g.blit(TEX, x, fy, 0, kind * 32, 256, 32, TEX_W, TEX_H);
        int tx = x + TRACK_X, ty = fy + TRACK_Y;
        // the life just lost: held a second, then falling after the bar
        float[] tr = TRAIL.computeIfAbsent(b.getId(), k -> new float[]{life, 0.0F});
        if (life > tr[0]) tr[0] = life;
        else if (life < tr[0] - 0.001F) {
            if (tr[1] <= 0.0F) tr[1] = time + 18.0F;
            if (time > tr[1]) tr[0] = Math.max(life, tr[0] - 0.004F);
        } else tr[1] = 0.0F;
        int trailW = Math.round(TRACK_W * tr[0]);
        if (trailW > 0) g.blit(TEX, tx, ty, 0, 96, trailW, TRACK_H, TEX_W, TEX_H);
        // the life: the sea or the fire running along the bar
        int w = Math.round(TRACK_W * life);
        int v = 64 + kind * 16 + (second ? 8 : 0);
        int u = (int) (time * (second ? 1.6F : 0.9F)) % 256;
        int first = Math.min(w, 256 - u);
        if (first > 0) g.blit(TEX, tx, ty, u, v, first, TRACK_H, TEX_W, TEX_H);
        if (w - first > 0) g.blit(TEX, tx + first, ty, 0, v, w - first, TRACK_H, TEX_W, TEX_H);
        // where his second phase begins (until it has)
        if (!second) {
            int mx = tx + Math.round(TRACK_W * (kind == 0 ? 0.5F : AdmiralEntity.PHASE2_AT));
            g.fill(mx, ty - 2, mx + 1, ty + TRACK_H + 2, kind == 0 ? 0xFFDCFFFA : 0xFFFFF0C8);
        }
        // a glint running along the bar's top
        int gx = tx + (int) ((time * 3.0F) % (TRACK_W + 40)) - 20;
        if (gx > tx && gx < tx + w - 3) g.fill(gx, ty, gx + 3, ty + 1, 0x80FFFFFF);
        int inc = 42;
        // what he has just said
        LivingEntity boss = nearest(mc, kind);
        if (boss != null) {
            EntityDataAccessor<String> line = kind == 0 ? SeaLordEntity.SPEECH : AdmiralEntity.SPEECH;
            EntityDataAccessor<Integer> at = kind == 0 ? SeaLordEntity.SPEECH_AT : AdmiralEntity.SPEECH_AT;
            int[] ago = new int[1];
            String key = BossSpeech.current(boss, line, at, ago);
            if (key != null && ago[0] < 110) {
                float a = Mth.clamp(Math.min(ago[0] / 4.0F, (110 - ago[0]) / 20.0F), 0.0F, 1.0F);
                int alpha = Math.max(8, (int) (a * 255)) << 24;
                Component said = Component.literal("« ").append(Component.translatable(key)).append(" »")
                        .withStyle(net.minecraft.ChatFormatting.ITALIC);
                List<FormattedCharSequence> lines = font.split(said, 300);
                int ly = fy + 33;
                for (FormattedCharSequence l : lines) {
                    int lw = font.width(l);
                    g.drawString(font, l, g.guiWidth() / 2 - lw / 2, ly, alpha | (kind == 0 ? 0x78F0DC : 0xFFAA50), true);
                    ly += 10;
                }
                inc += 10 * lines.size() + 2;
            }
        }
        ev.setIncrement(inc);
    }

    /** The boss of this kind nearest the player (within 64 blocks), whose line is shown. */
    private static LivingEntity nearest(Minecraft mc, int kind) {
        if (mc.level == null || mc.player == null) return null;
        Class<? extends LivingEntity> c = kind == 0 ? SeaLordEntity.class : AdmiralEntity.class;
        LivingEntity best = null;
        double bd = 64.0 * 64.0;
        for (LivingEntity e : mc.level.getEntitiesOfClass(c, mc.player.getBoundingBox().inflate(64.0))) {
            double d = e.distanceToSqr(mc.player);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }
}
