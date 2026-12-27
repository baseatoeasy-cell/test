package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.LunarSealItem;
import dev.behemothmoon.network.AlmanacData;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The Lunar Almanac: an open book with bookmark tabs. Each chapter is a list of elements (titles, text,
 * chance bars, item rows, crafting grids) flowed into page columns; arrows turn two pages at a time.
 */
public class AlmanacScreen extends Screen {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/gui/almanac.png");
    private static final int BOOK_W = 300;
    private static final int BOOK_H = 196;
    private static final int TEX_W = 512;
    private static final int TEX_H = 256;
    private static final int[] COLUMN_X = {22, 164};
    private static final int COLUMN_W = 114;
    private static final int COLUMN_TOP = 18;
    private static final int COLUMN_H = 146;

    private static final int INK = 0x3B2A1A;
    private static final int MUTED = 0x7A6650;
    private static final int TITLE = 0x4A1F5C;
    private static final int ACCENT = 0xB0185B;
    private static final int GOLD = 0xB8902F;
    private static final int LINK = 0x2F3F8A;

    /** Chapters, in tab order. */
    private enum Chapter {
        HOME("home", 0x5B2C83, () -> new ItemStack(ModItems.LUNAR_ALMANAC.get())),
        TONIGHT("tonight", 0x23395B, () -> new ItemStack(Items.CLOCK)),
        CALENDAR("calendar", 0x6B4426, () -> new ItemStack(Items.MAP)),
        CODEX("codex", 0xA3125F, () -> new ItemStack(ModItems.SEAL_SUPER_MOON.get())),
        HAPPY("happy", 0xC9921A, () -> new ItemStack(Items.SUNFLOWER)),
        SEALS("seals", 0x3A0F3C, () -> new ItemStack(ModItems.BLANK_LUNAR_SEAL.get())),
        ARSENAL("arsenal", 0x7A1F4F, () -> new ItemStack(ModItems.BEHEMOTH_SWORD.get())),
        BEACON("beacon", 0x2B1A5C, () -> new ItemStack(ModItems.METEOR_BEACON.get())),
        ENCHANTS("enchants", 0x1F4A7A, () -> new ItemStack(Items.ENCHANTED_BOOK)),
        INSTRUMENTS("instruments", 0x1E5E5A, () -> new ItemStack(ModItems.LUNAR_HOURGLASS.get()));

        final String key;
        final int color;
        final Supplier<ItemStack> icon;

        Chapter(String key, int color, Supplier<ItemStack> icon) {
            this.key = key;
            this.color = color;
            this.icon = icon;
        }

        Component title() {
            return Component.translatable("behemothmoon.almanac.chapter." + key);
        }
    }

    private static Chapter lastChapter = Chapter.HOME;

    private final AlmanacData data;
    private Chapter chapter;
    private int spread = 0;
    private List<List<Placed>> columns = new ArrayList<>();
    private int left;
    private int top;
    private PageButton previous;
    private PageButton next;
    private final List<Hotspot> hotspots = new ArrayList<>();

    public AlmanacScreen(AlmanacData data) {
        super(Component.translatable("behemothmoon.almanac.title"));
        this.data = data;
        this.chapter = lastChapter;
    }

    public static void open(AlmanacData data) {
        Minecraft.getInstance().setScreen(new AlmanacScreen(data));
    }

    // ------------------------------------------------------------------ screen lifecycle

    @Override
    protected void init() {
        left = (width - BOOK_W) / 2 - 10;
        top = Math.max(2, (height - BOOK_H) / 2);
        previous = addRenderableWidget(new PageButton(left + 20, top + BOOK_H - 27, false, b -> turn(-1), true));
        next = addRenderableWidget(new PageButton(left + BOOK_W - 43, top + BOOK_H - 27, true, b -> turn(1), true));
        relayout();
    }

    private void relayout() {
        columns = layout(build(chapter));
        spread = Mth.clamp(spread, 0, Math.max(0, (columns.size() - 1) / 2));
        updateButtons();
    }

    private void updateButtons() {
        if (previous != null) {
            previous.visible = spread > 0;
            next.visible = (spread + 1) * 2 < columns.size();
        }
    }

    private void turn(int direction) {
        int max = Math.max(0, (columns.size() - 1) / 2);
        spread = Mth.clamp(spread + direction, 0, max);
        updateButtons();
    }

    /** (for the automatic pictures) opened at a chapter, so many leaves in. */
    static void feuille(int chapitre, int n) {
        if (Minecraft.getInstance().screen instanceof AlmanacScreen s) {
            s.openChapter(Chapter.values()[chapitre]);
            s.spread = 0;
            s.turn(n);
        }
    }

    static int codex() {
        return Chapter.CODEX.ordinal();
    }

    static int sceaux() {
        return Chapter.SEALS.ordinal();
    }

    private void openChapter(Chapter target) {
        if (target != chapter) {
            chapter = target;
            lastChapter = target;
            spread = 0;
            relayout();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        hotspots.clear();

        renderTabs(g, mouseX, mouseY);
        g.blit(TEXTURE, left, top, 0, 0, BOOK_W, BOOK_H, TEX_W, TEX_H);

        for (int side = 0; side < 2; side++) {
            int index = spread * 2 + side;
            if (index >= columns.size()) {
                continue;
            }
            int x = left + COLUMN_X[side];
            for (Placed placed : columns.get(index)) {
                placed.element.render(this, g, x, top + COLUMN_TOP + placed.y, mouseX, mouseY);
            }
            String number = (index + 1) + " / " + columns.size();
            g.drawString(font, number, x + (COLUMN_W - font.width(number)) / 2, top + BOOK_H - 24, MUTED, false);
        }

        super.render(g, mouseX, mouseY, partialTick);

        for (Hotspot spot : hotspots) {
            if (spot.contains(mouseX, mouseY)) {
                if (spot.stack != null && !spot.stack.isEmpty()) {
                    g.renderTooltip(font, spot.stack, mouseX, mouseY);
                } else if (spot.tooltip != null) {
                    g.renderTooltip(font, spot.tooltip, mouseX, mouseY);
                }
                break;
            }
        }
    }

    private int tabY(int i) {
        return top + 6 + i * 18;
    }

    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        Chapter[] chapters = Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            Chapter c = chapters[i];
            boolean active = c == chapter;
            int x0 = left + BOOK_W - 6;
            int x1 = x0 + (active ? 32 : 26);
            int y0 = tabY(i);
            int y1 = y0 + 17;
            int color = 0xFF000000 | c.color;
            int dark = 0xFF000000 | darken(c.color, 0.55F);
            g.fill(x0, y0, x1, y1, dark);
            g.fill(x0, y0 + 1, x1 - 1, y1 - 1, color);
            g.fill(x0, y0 + 1, x1 - 1, y0 + 3, 0x30FFFFFF);
            g.renderItem(c.icon.get(), x1 - 19, y0 + 1);
            hotspots.add(new Hotspot(x0, y0, x1 - x0, 17, null, c.title(), c));
        }
    }

    private static int darken(int rgb, float factor) {
        int r = (int) (((rgb >> 16) & 0xFF) * factor);
        int gr = (int) (((rgb >> 8) & 0xFF) * factor);
        int b = (int) ((rgb & 0xFF) * factor);
        return (r << 16) | (gr << 8) | b;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Hotspot spot : new ArrayList<>(hotspots)) {
                if (spot.link != null && spot.contains(mouseX, mouseY)) {
                    openChapter(spot.link);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        turn(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_RIGHT || keyCode == InputConstants.KEY_PAGEDOWN) {
            turn(1);
            return true;
        }
        if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_PAGEUP) {
            turn(-1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ chapter contents

    private static Component t(String key, Object... args) {
        return Component.translatable("behemothmoon.almanac." + key, args);
    }

    private List<Element> build(Chapter c) {
        List<Element> out = new ArrayList<>();
        switch (c) {
            case HOME -> buildHome(out);
            case TONIGHT -> buildTonight(out);
            case CALENDAR -> buildCalendar(out);
            case CODEX -> buildCodex(out);
            case HAPPY -> buildHappy(out);
            case SEALS -> buildSeals(out);
            case ARSENAL -> buildArsenal(out);
            case BEACON -> buildBeacon(out);
            case ENCHANTS -> buildEnchants(out);
            case INSTRUMENTS -> buildInstruments(out);
        }
        return out;
    }

    private void buildHome(List<Element> out) {
        out.add(new Title(t("title")));
        out.add(new Para(t("day", data.currentDay()), MUTED, true));
        out.add(new Divider());
        out.add(new Para(t("home.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        if (data.behemothActive()) {
            out.add(new Spacer(4));
            out.add(new Para(t("home.behemoth_now"), ACCENT, false));
        } else if (data.happyActive()) {
            out.add(new Spacer(4));
            out.add(new Para(t(gloire() ? "home.gloire_now" : "home.happy_now"), GOLD, false));
        }
        emissary(out);
        out.add(new PageBreak());
        out.add(new Title(t("home.contents")));
        Chapter[] chapters = Chapter.values();
        for (int i = 1; i < chapters.length; i++) {
            out.add(new Link(chapters[i]));
        }
        out.add(new PageBreak());
        out.add(new Title(t("home.feats_title")));
        out.add(new Para(t("home.feats"), INK, false));
        out.add(new Spacer(3));
        out.add(new Para(t("home.feats_rarities"), MUTED, false));
    }

    /** The Selenian Emissary: the valid Behemoth Moons still needed before he comes, or where he is. */
    private void emissary(List<Element> out) {
        if (data.emissaryLines().isEmpty()) {
            return;
        }
        out.add(new Divider());
        for (Component line : data.emissaryLines()) {
            out.add(new Para(line, INK, false));
            out.add(new Spacer(2));
        }
    }

    private void buildTonight(List<Element> out) {
        out.add(new Title(Chapter.TONIGHT.title()));
        for (Component line : data.nowLines()) {
            out.add(new Para(line, INK, false));
            out.add(new Spacer(4));
        }
        emissary(out);
        out.add(new Divider());
        if (data.cycleActive()) {
            double special = 0;
            for (AlmanacData.Moon moon : data.moons()) {
                special += Math.max(0, moon.chance());
            }
            out.add(new Para(data.interval() <= 1 ? t("cycle", Math.round(special * 100))
                    : t("cycle_interval", data.interval(), Math.round(special * 100)), INK, false));
            for (AlmanacData.Moon moon : data.moons()) {
                if (moon.id().getNamespace().equals(BehemothMoon.MOD_ID)) {
                    out.add(new Bar(moon.name(), moon.chance(), colorOf(moon.name(), ACCENT)));
                }
            }
            out.add(new Bar(t("codex.special"), special, TITLE));
        } else {
            out.add(new Para(t("cycle_off"), INK, false));
        }
        out.add(new Spacer(4));
        out.add(new Para(t("tonight.lore").copy().withStyle(ChatFormatting.ITALIC), MUTED, false));
    }

    private Component when(long day) {
        long days = day - data.currentDay();
        if (days < 0) {
            return t("entry_past", day, -days);
        }
        return days == 0 ? t("entry_tonight", day) : t("entry_future", day, days);
    }

    private void buildCalendar(List<Element> out) {
        out.add(new Title(t("upcoming")));
        if (data.upcoming().isEmpty()) {
            out.add(new Para(t("none"), MUTED, false));
        }
        for (AlmanacData.Night night : data.upcoming()) {
            MutableComponent name = Component.literal("● ").append(night.name());
            if (night.summoned()) {
                name.append(Component.literal(" ✦").withStyle(ChatFormatting.DARK_PURPLE));
            }
            out.add(new Para(name, INK, false));
            out.add(new Para(Component.literal("   ").append(when(night.day())), MUTED, false));
        }
        out.add(new PageBreak());
        out.add(new Title(t("past")));
        if (data.past().isEmpty()) {
            out.add(new Para(t("none"), MUTED, false));
        }
        for (AlmanacData.Night night : data.past()) {
            MutableComponent name = Component.literal("○ ").append(night.name());
            if (night.summoned()) {
                name.append(Component.literal(" ✦").withStyle(ChatFormatting.DARK_PURPLE));
            }
            out.add(new Para(name, INK, false));
            out.add(new Para(Component.literal("   ").append(when(night.day())), MUTED, false));
        }
        out.add(new PageBreak());
        out.add(new Title(t("happy_days")));
        if (data.happyDays().isEmpty()) {
            out.add(new Para(t("none"), MUTED, false));
        }
        for (Long day : data.happyDays()) {
            out.add(new Para(Component.literal("☀ ").withStyle(s -> s.withColor(GOLD))
                    .append(day >= data.currentDay() ? t("today") : when(day)), INK, false));
        }
        out.add(new Spacer(6));
        out.add(new Para(t("calendar.legend"), MUTED, false));
    }

    private void buildCodex(List<Element> out) {
        out.add(new Title(Chapter.CODEX.title()));
        out.add(new Para(t("codex.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        double special = 0;
        for (AlmanacData.Moon moon : data.moons()) {
            out.add(new PageBreak());
            ItemStack seal = sealFor(moon.id());
            out.add(new ItemRow(seal, moon.name().copy().withStyle(ChatFormatting.BOLD)));
            if (moon.chance() >= 0) {
                out.add(new Bar(t("codex.chance"), moon.chance(), colorOf(moon.name(), ACCENT)));
                special += moon.chance();
            } else {
                out.add(new Para(t("codex.chance_unknown"), MUTED, false));
            }
            out.add(new Para(moon.nextDay() >= 0 ? t("codex.next", when(moon.nextDay())) : t("codex.next_none"), MUTED, false));
            out.add(new Spacer(3));
            String base = "behemothmoon.codex." + moon.id().getNamespace() + "." + moon.id().getPath();
            boolean known = net.minecraft.locale.Language.getInstance().has(base + ".effects");
            out.add(new Para(t("codex.effects").copy().withStyle(ChatFormatting.BOLD), TITLE, false));
            out.add(new Para(Component.translatable(known ? base + ".effects" : "behemothmoon.codex.unknown.effects"), INK, false));
            out.add(new Spacer(3));
            out.add(new Para(Component.translatable(known ? base + ".lore" : "behemothmoon.codex.unknown.lore")
                    .withStyle(ChatFormatting.ITALIC), MUTED, false));
        }
        if (data.cycleActive()) {
            out.add(new PageBreak());
            out.add(new ItemRow(new ItemStack(Items.CLOCK), t("codex.ordinary").copy().withStyle(ChatFormatting.BOLD)));
            out.add(new Bar(t("codex.chance"), Math.max(0, 1.0 - special), MUTED));
            out.add(new Spacer(3));
            out.add(new Para(t("codex.ordinary.lore").copy().withStyle(ChatFormatting.ITALIC), MUTED, false));
        }
        // The Presences
        out.add(new PageBreak());
        out.add(new Title(t("codex.presences")));
        out.add(new Para(t("codex.presences.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new Spacer(4));
        out.add(new ItemRow(new ItemStack(Items.SPYGLASS), t("codex.presence.dawn").copy().withStyle(ChatFormatting.BOLD)));
        out.add(new Para(t("codex.presence.dawn.lore"), 0x1F6F66, false));
        out.add(new Spacer(4));
        out.add(new ItemRow(new ItemStack(Items.ENDER_EYE), t("codex.presence.dusk").copy().withStyle(ChatFormatting.BOLD)));
        out.add(new Para(t("codex.presence.dusk.lore"), 0x8A1622, false));
    }

    private static boolean gloire() {
        var p = net.minecraft.client.Minecraft.getInstance().player;
        return p != null && p.hasEffect(dev.behemothmoon.registry.ModEffects.JOUR_DE_GLOIRE.get());
    }

    private void buildHappy(List<Element> out) {
        out.add(new Title(Chapter.HAPPY.title()));
        if (data.happyActive()) {
            out.add(new Para(t(gloire() ? "home.gloire_now" : "home.happy_now"), GOLD, false));
            out.add(new Spacer(4));
        }
        out.add(new Para(t("happy.lore").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new PageBreak());
        out.add(new Title(t("happy.blessings")));
        for (Component line : data.happyLines()) {
            out.add(new Para(line, INK, false));
        }
        out.add(new Spacer(4));
        out.add(new Para(t("happy.rule"), MUTED, false));
    }

    private void buildSeals(List<Element> out) {
        out.add(new Title(Chapter.SEALS.title()));
        out.add(new Para(t("seals.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new PageBreak());
        out.add(new Title(t("seals.rules_title")));
        out.add(new Para(t("seals.rules"), INK, false));
        out.add(new PageBreak());
        out.add(new ItemRow(new ItemStack(ModItems.BLANK_LUNAR_SEAL.get()), Component.translatable(ModItems.BLANK_LUNAR_SEAL.get().getDescriptionId())));
        out.add(new RecipeGrid(BehemothMoon.id("blank_lunar_seal")));
        out.add(new Para(t("seals.blank").copy().withStyle(ChatFormatting.ITALIC), MUTED, false));
        int[] stars = {1, 1, 2, 2, 3, 4, 4, 5};
        int i = 0;
        for (RegistryObject<Item> seal : ModItems.SEALS) {
            if (!(seal.get() instanceof LunarSealItem item)) {
                continue;
            }
            out.add(new PageBreak());
            out.add(new ItemRow(new ItemStack(item), Component.translatable(item.getDescriptionId())));
            String difficulty = "★".repeat(stars[Math.min(i, stars.length - 1)]) + "☆".repeat(5 - stars[Math.min(i, stars.length - 1)]);
            out.add(new Para(t("seals.calls", moonName(item.moon())), MUTED, false));
            out.add(new Para(t("seals.difficulty", difficulty), GOLD, false));
            out.add(new Para(Component.translatable("behemothmoon.seal.lore." + item.moon().getPath()).withStyle(ChatFormatting.ITALIC), MUTED, false));
            ResourceLocation vanilla = BehemothMoon.id(seal.getId().getPath() + "_vanilla");
            boolean hasVanilla = Minecraft.getInstance().level != null
                    && Minecraft.getInstance().level.getRecipeManager().byKey(vanilla).isPresent();
            if (hasVanilla) {
                out.add(new Para(t("seals.recipe_modded").copy().withStyle(ChatFormatting.BOLD), TITLE, false));
            }
            out.add(new RecipeGrid(BehemothMoon.id(seal.getId().getPath())));
            if (hasVanilla) {
                out.add(new Para(t("seals.recipe_vanilla").copy().withStyle(ChatFormatting.BOLD), TITLE, false));
                out.add(new RecipeGrid(vanilla));
            }
            i++;
        }
    }

    private ItemRow row(Item item) {
        return new ItemRow(new ItemStack(item), Component.translatable(item.getDescriptionId()));
    }

    private void buildArsenal(List<Element> out) {
        out.add(new Title(Chapter.ARSENAL.title()));
        out.add(new Para(t("arsenal.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new Spacer(4));
        out.add(row(ModItems.BEHEMOTH_SHARD.get()));
        out.add(new Para(t("arsenal.shards"), INK, false));
        out.add(new PageBreak());
        out.add(row(ModItems.BEHEMOTH_INGOT.get()));
        out.add(new RecipeGrid(BehemothMoon.id("behemoth_ingot")));
        out.add(new Para(t("arsenal.ingot"), MUTED, false));
        out.add(new PageBreak());
        out.add(row(ModItems.BEHEMOTH_SWORD.get()));
        out.add(new Para(t("arsenal.sword"), INK, false));
        out.add(new RecipeGrid(BehemothMoon.id("behemoth_sword")));
        out.add(new PageBreak());
        out.add(row(ModItems.BEHEMOTH_WARHAMMER.get()));
        out.add(new Para(t("arsenal.warhammer"), INK, false));
        out.add(new RecipeGrid(BehemothMoon.id("behemoth_warhammer")));
        out.add(new PageBreak());
        out.add(new Title(t("arsenal.stats_title")));
        out.add(new Bar(t("arsenal.stat_sword"), 16.0 / 25.0, TITLE, "16"));
        out.add(new Bar(t("arsenal.stat_warhammer"), 1.0, ACCENT, "25"));
        out.add(new Bar(t("arsenal.stat_armor"), 1.0, TITLE, "42"));
        out.add(new Bar(t("arsenal.stat_toughness"), 1.0, ACCENT, "28"));
        out.add(new Para(t("arsenal.stats_note"), MUTED, false));
        out.add(new PageBreak());
        out.add(new Title(t("arsenal.armor_title")));
        out.add(new Para(t("arsenal.armor"), INK, false));
        out.add(new Spacer(3));
        out.add(new Para(t("arsenal.set_bonus"), ACCENT, false));
        out.add(new Spacer(3));
        out.add(new Para(t("arsenal.upgrade"), MUTED, false));
        for (RegistryObject<Item> piece : List.of(ModItems.BEHEMOTH_HELMET, ModItems.BEHEMOTH_CHESTPLATE, ModItems.BEHEMOTH_LEGGINGS, ModItems.BEHEMOTH_BOOTS)) {
            out.add(new PageBreak());
            out.add(row(piece.get()));
            out.add(new RecipeGrid(BehemothMoon.id(piece.getId().getPath())));
        }
        out.add(new PageBreak());
        out.add(row(ModItems.BEHEMOTH_BLOCK.get()));
        out.add(new RecipeGrid(BehemothMoon.id("behemoth_block")));
        out.add(new Para(t("arsenal.block"), MUTED, false));
    }

    private void buildBeacon(List<Element> out) {
        out.add(new Title(Chapter.BEACON.title()));
        out.add(new Para(t("beacon.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new Spacer(4));
        out.add(new Para(t("beacon.rules"), INK, false));
        out.add(new PageBreak());
        out.add(new Title(t("beacon.menu_title")));
        out.add(new Para(t("beacon.menu"), INK, false));
        out.add(new PageBreak());
        out.add(new Title(t("beacon.layers_title")));
        out.add(new Para(t("beacon.layers"), INK, false));
        out.add(new PageBreak());
        out.add(new Title(t("beacon.materials_title")));
        Object[][] materials = {
                {Items.IRON_BLOCK, 1.0}, {Items.GOLD_BLOCK, 1.25}, {Items.EMERALD_BLOCK, 1.5},
                {Items.DIAMOND_BLOCK, 2.0}, {Items.NETHERITE_BLOCK, 3.0}, {ModItems.BEHEMOTH_BLOCK.get(), 4.0}};
        for (Object[] m : materials) {
            Item item = (Item) m[0];
            double value = (Double) m[1];
            String factor = "\u00d7" + (value == Math.floor(value) ? String.valueOf((int) value) : String.valueOf(value));
            out.add(new Bar(Component.translatable(item.getDescriptionId()), value / 4.0, value >= 4.0 ? ACCENT : TITLE, factor));
        }
        out.add(new Para(t("beacon.materials"), MUTED, false));
        out.add(new PageBreak());
        out.add(row(ModItems.METEOR_BEACON.get()));
        out.add(new RecipeGrid(BehemothMoon.id("meteor_beacon")));
        out.add(new Para(t("beacon.tip"), MUTED, false));
    }

    private void buildEnchants(List<Element> out) {
        out.add(new Title(Chapter.ENCHANTS.title()));
        out.add(new Para(t("enchants.intro").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new Spacer(4));
        out.add(new Para(t("enchants.rules"), INK, false));
        String[] ids = {"colossus_slayer", "starfall", "lunar_aegis"};
        for (String id : ids) {
            net.minecraft.world.item.enchantment.Enchantment enchantment =
                    net.minecraftforge.registries.ForgeRegistries.ENCHANTMENTS.getValue(BehemothMoon.id(id));
            if (enchantment == null) {
                continue;
            }
            out.add(new PageBreak());
            ItemStack bookStack = net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                    new net.minecraft.world.item.enchantment.EnchantmentInstance(enchantment, 1));
            out.add(new ItemRow(bookStack, Component.translatable(enchantment.getDescriptionId())));
            out.add(new Para(Component.translatable("enchantment.behemothmoon." + id + ".desc"), INK, false));
            out.add(new Para(t("enchants.max", enchantment.getMaxLevel()), MUTED, false));
            out.add(new RecipeGrid(BehemothMoon.id("book_" + id)));
        }
        out.add(new PageBreak());
        out.add(new Title(t("enchants.where_title")));
        out.add(new Para(t("enchants.where"), INK, false));
        out.add(new Spacer(3));
        out.add(new Para(t("enchants.feedback"), MUTED, false));
    }

    private void buildInstruments(List<Element> out) {
        out.add(new Title(Chapter.INSTRUMENTS.title()));
        out.add(new ItemRow(new ItemStack(ModItems.LUNAR_ALMANAC.get()), Component.translatable(ModItems.LUNAR_ALMANAC.get().getDescriptionId())));
        out.add(new Para(t("instruments.almanac").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new RecipeGrid(BehemothMoon.id("lunar_almanac")));
        out.add(new PageBreak());
        out.add(new ItemRow(new ItemStack(ModItems.LUNAR_HOURGLASS.get()), Component.translatable(ModItems.LUNAR_HOURGLASS.get().getDescriptionId())));
        out.add(new Para(t("instruments.hourglass").copy().withStyle(ChatFormatting.ITALIC), INK, false));
        out.add(new RecipeGrid(BehemothMoon.id("lunar_hourglass")));
    }

    private Component moonName(ResourceLocation id) {
        for (AlmanacData.Moon moon : data.moons()) {
            if (moon.id().equals(id)) {
                return moon.name();
            }
        }
        return Component.translatable("behemothmoon.moon." + id.getNamespace() + "." + id.getPath());
    }

    private static ItemStack sealFor(ResourceLocation moon) {
        for (RegistryObject<Item> seal : ModItems.SEALS) {
            if (seal.get() instanceof LunarSealItem item && item.moon().equals(moon)) {
                return new ItemStack(item);
            }
        }
        return new ItemStack(Items.CLOCK);
    }

    private static int colorOf(Component name, int fallback) {
        TextColor color = name.getStyle().getColor();
        return color == null ? fallback : color.getValue();
    }

    // ------------------------------------------------------------------ layout

    private record Placed(Element element, int y) {
    }

    private List<List<Placed>> layout(List<Element> elements) {
        List<List<Placed>> cols = new ArrayList<>();
        List<Placed> column = new ArrayList<>();
        int y = 0;
        List<Element> flat = new ArrayList<>();
        for (Element e : elements) {
            if (e instanceof Para para) {
                flat.addAll(para.lines(font));
            } else {
                flat.add(e);
            }
        }
        for (int i = 0; i < flat.size(); i++) {
            Element e = flat.get(i);
            if (e instanceof PageBreak) {
                if (!column.isEmpty()) {
                    cols.add(column);
                    column = new ArrayList<>();
                    y = 0;
                }
                continue;
            }
            int needed = e.height();
            if (e instanceof Title || e instanceof ItemRow) {
                needed += 22; // never leave a title alone at the bottom of a page
            }
            if (y + needed > COLUMN_H && !column.isEmpty()) {
                cols.add(column);
                column = new ArrayList<>();
                y = 0;
            }
            if (e instanceof Spacer && column.isEmpty()) {
                continue;
            }
            column.add(new Placed(e, y));
            y += e.height();
        }
        if (!column.isEmpty() || cols.isEmpty()) {
            cols.add(column);
        }
        return cols;
    }

    // ------------------------------------------------------------------ elements

    private record Hotspot(int x, int y, int w, int h, @Nullable ItemStack stack, @Nullable Component tooltip, @Nullable Chapter link) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private abstract static class Element {
        abstract int height();

        abstract void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY);
    }

    private static final class PageBreak extends Element {
        @Override
        int height() {
            return 0;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    private static final class Spacer extends Element {
        private final int size;

        Spacer(int size) {
            this.size = size;
        }

        @Override
        int height() {
            return size;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    private static final class Title extends Element {
        private final Component text;

        Title(Component text) {
            this.text = text.copy().withStyle(ChatFormatting.BOLD);
        }

        @Override
        int height() {
            return 17;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            Font font = screen.font;
            List<FormattedCharSequence> lines = font.split(text, COLUMN_W);
            FormattedCharSequence line = lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.get(0);
            g.drawString(font, line, x + (COLUMN_W - font.width(line)) / 2, y + 1, TITLE, false);
            int mid = x + COLUMN_W / 2;
            g.fill(x + 10, y + 12, mid - 4, y + 13, 0xFF000000 | GOLD);
            g.fill(mid + 4, y + 12, x + COLUMN_W - 10, y + 13, 0xFF000000 | GOLD);
            g.fill(mid - 2, y + 11, mid + 2, y + 14, 0xFF000000 | ACCENT);
        }
    }

    private static final class Divider extends Element {
        @Override
        int height() {
            return 9;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            int mid = x + COLUMN_W / 2;
            for (int dx = -12; dx <= 12; dx += 12) {
                g.fill(mid + dx - 1, y + 3, mid + dx + 1, y + 5, 0xFF000000 | (dx == 0 ? ACCENT : GOLD));
            }
        }
    }

    /** A paragraph; split into Lines during layout. */
    private static final class Para extends Element {
        private final Component text;
        private final int color;
        private final boolean centered;

        Para(Component text, int color, boolean centered) {
            this.text = text;
            this.color = color;
            this.centered = centered;
        }

        List<Element> lines(Font font) {
            List<Element> out = new ArrayList<>();
            for (FormattedCharSequence line : font.split(text, COLUMN_W)) {
                out.add(new Line(line, color, centered));
            }
            if (out.isEmpty()) {
                out.add(new Spacer(10));
            }
            return out;
        }

        @Override
        int height() {
            return 10;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    private static final class Line extends Element {
        private final FormattedCharSequence text;
        private final int color;
        private final boolean centered;

        Line(FormattedCharSequence text, int color, boolean centered) {
            this.text = text;
            this.color = color;
            this.centered = centered;
        }

        @Override
        int height() {
            return 10;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            int dx = centered ? (COLUMN_W - screen.font.width(text)) / 2 : 0;
            g.drawString(screen.font, text, x + dx, y, color, false);
        }
    }

    /** A labelled chance bar: "label ........ 10%". */
    private static final class Bar extends Element {
        private final Component label;
        private final double value;
        private final int color;
        /** Text on the right; null = the value as a percentage. */
        private final String right;

        Bar(Component label, double value, int color) {
            this(label, value, color, null);
        }

        Bar(Component label, double value, int color, String right) {
            this.label = label;
            this.value = Mth.clamp(value, 0.0, 1.0);
            this.color = color;
            this.right = right;
        }

        @Override
        int height() {
            return 19;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            Font font = screen.font;
            double percent = value * 100.0;
            String text = right != null ? right
                    : percent >= 10 || percent == 0 ? Math.round(percent) + "%" : String.format(java.util.Locale.ROOT, "%.1f%%", percent);
            int textWidth = font.width(text);
            int room = COLUMN_W - textWidth - 4;
            int labelWidth = font.width(label);
            if (labelWidth <= room) {
                g.drawString(font, label, x, y, INK, false);
            } else {
                // Too long for one line: shrink it to fit instead of cutting words off.
                float scale = Math.max(0.6F, room / (float) labelWidth);
                g.pose().pushPose();
                g.pose().translate(x, y + (1.0F - scale) * 4.0F, 0);
                g.pose().scale(scale, scale, 1.0F);
                List<FormattedCharSequence> lines = font.split(label, (int) (room / scale));
                if (!lines.isEmpty()) {
                    g.drawString(font, lines.get(0), 0, 0, INK, false);
                }
                g.pose().popPose();
            }
            g.drawString(font, text, x + COLUMN_W - textWidth, y, TITLE, false);
            int barY = y + 10;
            g.fill(x, barY, x + COLUMN_W, barY + 5, 0xFFB9AA86);
            g.fill(x + 1, barY + 1, x + COLUMN_W - 1, barY + 4, 0xFFE2D6B6);
            int filled = (int) Math.round((COLUMN_W - 2) * value);
            if (filled > 0) {
                g.fill(x + 1, barY + 1, x + 1 + filled, barY + 4, 0xFF000000 | color);
            }
        }
    }

    /** An item icon followed by a name. */
    private static final class ItemRow extends Element {
        private final ItemStack stack;
        private final Component name;

        ItemRow(ItemStack stack, Component name) {
            this.stack = stack;
            this.name = name;
        }

        @Override
        int height() {
            return 21;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            g.renderItem(stack, x, y + 1);
            screen.hotspots.add(new Hotspot(x, y + 1, 16, 16, stack, null, null));
            List<FormattedCharSequence> lines = screen.font.split(name, COLUMN_W - 20);
            if (lines.size() == 1) {
                g.drawString(screen.font, lines.get(0), x + 20, y + 5, TITLE, false);
            } else if (!lines.isEmpty()) {
                g.drawString(screen.font, lines.get(0), x + 20, y, TITLE, false);
                g.drawString(screen.font, lines.get(1), x + 20, y + 10, TITLE, false);
            }
        }
    }

    /** A clickable chapter entry of the table of contents. */
    private static final class Link extends Element {
        private final Chapter target;

        Link(Chapter target) {
            this.target = target;
        }

        @Override
        int height() {
            return 19;
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            boolean hover = mouseX >= x && mouseX < x + COLUMN_W && mouseY >= y && mouseY < y + 18;
            if (hover) {
                g.fill(x - 2, y, x + COLUMN_W + 2, y + 18, 0x22000000 | target.color);
            }
            g.renderItem(target.icon.get(), x, y + 1);
            MutableComponent text = target.title().copy();
            if (hover) {
                text.withStyle(ChatFormatting.UNDERLINE);
            }
            g.drawString(screen.font, text, x + 20, y + 5, hover ? ACCENT : LINK, false);
            screen.hotspots.add(new Hotspot(x - 2, y, COLUMN_W + 4, 18, null, null, target));
        }
    }

    /** A 3x3 crafting grid read from the recipe the client received from the server. */
    private static final class RecipeGrid extends Element {
        private final ResourceLocation id;

        RecipeGrid(ResourceLocation id) {
            this.id = id;
        }

        @Override
        int height() {
            return 60;
        }

        private static void slot(GuiGraphics g, int x, int y) {
            g.fill(x, y, x + 18, y + 18, 0xFF8A7A5C);
            g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFF4EBD3);
            g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFD8C9A3);
        }

        @Override
        void render(AlmanacScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return;
            }
            Optional<? extends Recipe<?>> found = mc.level.getRecipeManager().byKey(id);
            int gx = x + 4;
            int gy = y + 3;
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    slot(g, gx + col * 18, gy + row * 18);
                }
            }
            int rx = x + COLUMN_W - 24;
            int ry = gy + 18;
            g.drawString(screen.font, "➜", gx + 58, ry + 5, MUTED, false);
            slot(g, rx, ry);
            if (found.isEmpty()) {
                g.drawString(screen.font, "?", rx + 6, ry + 5, ACCENT, false);
                return;
            }
            Recipe<?> recipe = found.get();
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            List<Ingredient> ingredients = recipe.getIngredients();
            long tick = Util.getMillis() / 1000L;
            for (int i = 0; i < ingredients.size() && i < 9; i++) {
                ItemStack[] options = ingredients.get(i).getItems();
                if (options.length == 0) {
                    continue;
                }
                ItemStack stack = options[(int) (tick % options.length)];
                int sx = gx + (i % width) * 18 + 1;
                int sy = gy + (i / width) * 18 + 1;
                g.renderItem(stack, sx, sy);
                screen.hotspots.add(new Hotspot(sx, sy, 16, 16, stack, null, null));
            }
            ItemStack result = recipe.getResultItem(mc.level.registryAccess());
            g.renderItem(result, rx + 1, ry + 1);
            g.renderItemDecorations(screen.font, result, rx + 1, ry + 1);
            screen.hotspots.add(new Hotspot(rx + 1, ry + 1, 16, 16, result, null, null));
        }
    }
}
