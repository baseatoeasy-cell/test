package dev.thievestides.client;

import dev.thievestides.CabaretArtists;
import dev.thievestides.Songs;
import dev.thievestides.entity.CabaretArtistEntity;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A singer's or a dancer's offer: her portrait in the candlelight, her price, and for a singer the song to choose. */
public class ArtistScreen extends Screen {
    private static final int W = 300, H = 190, LEFT = 100;
    private final TidesNetwork.ArtistTalk data;
    private int page;
    private int ticks;

    public ArtistScreen(TidesNetwork.ArtistTalk data) {
        super(Component.translatable("gui.thieves_tides.artist"));
        this.data = data;
        this.page = data.page();
    }

    public static void open(TidesNetwork.ArtistTalk data) {
        Minecraft.getInstance().setScreen(new ArtistScreen(data));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private CabaretArtistEntity artist() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(data.artist()) instanceof CabaretArtistEntity a ? a : null;
    }

    private boolean singer() {
        CabaretArtistEntity a = artist();
        return a == null || a.kind() == CabaretArtists.SINGER;
    }

    @Override
    protected void init() {
        int x0 = (width - W) / 2 + LEFT + 8, y0 = (height - H) / 2, w = W - LEFT - 16;
        boolean can = !data.busy() && data.doubloons() >= data.price();
        if (page == 2) {
            addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.artist.stop").withStyle(ChatFormatting.DARK_RED), b -> {
                TidesNetwork.artistAction(data.artist(), TidesNetwork.ARTIST_STOP, 0);
                onClose();
            }).bounds(x0, y0 + H - 50, w, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.artist.go_on"), b -> onClose())
                    .bounds(x0, y0 + H - 28, w, 18).build());
            return;
        }
        if (page == 0) {
            Button pay = addRenderableWidget(Button.builder(Component.translatable(singer() ? "gui.thieves_tides.artist.choose" : "gui.thieves_tides.artist.pay",
                    data.price()).withStyle(ChatFormatting.GOLD), b -> {
                if (singer()) {
                    page = 1;
                    rebuildWidgets();
                } else {
                    TidesNetwork.artistAction(data.artist(), TidesNetwork.ARTIST_PAY, 0);
                    onClose();
                }
            }).bounds(x0, y0 + H - 28, w, 18).build());
            pay.active = can;
        } else {
            for (int i = 0; i < Songs.SINGER.length; i++) {
                final int k = i;
                int len = Songs.SINGER[i] / 20;
                Component label = Component.translatable("song.thieves_tides.singer." + i).append(Component.literal(String.format("  %d:%02d", len / 60, len % 60)));
                Button b = addRenderableWidget(Button.builder(label, btn -> {
                    TidesNetwork.artistAction(data.artist(), TidesNetwork.ARTIST_PAY, k);
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F));
                    onClose();
                }).bounds(x0, y0 + 46 + i * 22, w, 18).build());
                b.active = can;
            }
            addRenderableWidget(Button.builder(Component.literal("◀"), b -> {
                page = 0;
                rebuildWidgets();
            }).bounds(x0, y0 + H - 24, 20, 16).build());
        }
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        float t = ticks + partial;
        PirateFrame.frame(g, x0, y0, W, H);
        // her portrait: deep red velvet, candles
        for (int y = y0; y < y0 + H; y++) {
            float k = (y - y0) / (float) H;
            int r = (int) (70 + 40 * k), gg = (int) (14 + 8 * k), b = (int) (24 + 10 * k);
            g.fill(x0, y, x0 + LEFT, y + 1, 0xFF000000 | r << 16 | gg << 8 | b);
        }
        for (int i = 0; i < 6; i++) {
            int fx = x0 + 6 + i * 16;
            g.fill(fx, y0, fx + 2, y0 + H, 0x22000000);
        }
        CabaretArtistEntity a = artist();
        if (a != null) {
            g.enableScissor(x0, y0, x0 + LEFT, y0 + H);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0 + LEFT / 2, y0 + H - 24, 52, x0 + LEFT / 2 - mouseX, y0 + 70 - mouseY, a);
            g.disableScissor();
            PirateFrame.nameplate(g, font, a.getDisplayName(), x0 + LEFT / 2, y0 + H - 16);
        }
        PirateFrame.candle(g, x0 + 8, y0 + H - 40, t, 0);
        PirateFrame.candle(g, x0 + LEFT - 12, y0 + H - 40, t, 3);
        g.fill(x0 + LEFT, y0, x0 + LEFT + 2, y0 + H, 0xFF2A1808);
        int px = x0 + LEFT + 2, cx = px + 6, cw = W - LEFT - 14;
        PirateFrame.parchment(g, px, y0, x0 + W, y0 + H);
        boolean singer = singer();
        PirateFrame.heading(g, font, Component.translatable(singer ? "gui.thieves_tides.artist.singer" : "gui.thieves_tides.artist.dancer"), cx, y0 + 8, cw);
        if (page == 2) {
            PirateFrame.text(g, font, Component.translatable("gui.thieves_tides.artist.stop_q"), cx, y0 + 24, cw, PirateFrame.INK);
        } else if (page == 0) {
            int y = PirateFrame.text(g, font, Component.translatable(singer ? "talk.thieves_tides.artist.offer_singer" : "talk.thieves_tides.artist.offer_dancer"),
                    cx, y0 + 24, cw, PirateFrame.INK);
            y += 6;
            y = PirateFrame.text(g, font, Component.translatable("gui.thieves_tides.artist.price", data.price()), cx, y, cw, PirateFrame.INK);
            PirateFrame.text(g, font, Component.translatable("gui.thieves_tides.artist.purse", data.doubloons()), cx, y, cw,
                    data.doubloons() >= data.price() ? PirateFrame.FADED : PirateFrame.RED);
            if (data.busy()) PirateFrame.text(g, font, Component.translatable("gui.thieves_tides.artist.busy"), cx, y0 + H - 44, cw, PirateFrame.RED);
        } else {
            PirateFrame.text(g, font, Component.translatable("gui.thieves_tides.artist.songs"), cx, y0 + 24, cw, PirateFrame.INK);
        }
        super.render(g, mouseX, mouseY, partial);
    }
}
