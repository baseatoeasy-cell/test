package dev.behemothmoon.advancement;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.MeteorEntity;
import dev.behemothmoon.registry.ModSounds;
import dev.behemothmoon.world.BehemothSpawner;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.Map;

/**
 * The mod's advancements have a rarity (COMMON, RARE, EPIC, LEGENDARY). Instead of the plain vanilla line, the chat
 * gets a coloured announcement with the rarity, and RARE+ ones play their own sound. Wearing the full Behemoth armor
 * also gets an on-screen title and a burst of particles.
 * <p>
 * Also counts Behemoth mob kills (kept through death) and fires the kill and Starfall criteria.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class AdvancementEvents {

    public enum Rarity {
        COMMON("common", 0xBFBFBF),
        RARE("rare", 0x55AAFF),
        EPIC("epic", 0xC34DFF),
        LEGENDARY("legendary", 0xFFAA00);

        final String key;
        final int color;

        Rarity(String key, int color) {
            this.key = key;
            this.color = color;
        }
    }

    /** advancement path -> rarity (the root has none: it is never announced). */
    public static final Map<String, Rarity> RARITIES = Map.ofEntries(
            Map.entry("lunar_almanac", Rarity.COMMON),
            Map.entry("lunar_hourglass", Rarity.COMMON),
            Map.entry("behemoth_shard", Rarity.COMMON),
            Map.entry("behemoth_moon_seen", Rarity.RARE),
            Map.entry("first_behemoth_kill", Rarity.RARE),
            Map.entry("behemoth_ingot", Rarity.RARE),
            Map.entry("seal_used", Rarity.RARE),
            Map.entry("happy_merchant", Rarity.RARE),
            Map.entry("lunar_book", Rarity.RARE),
            Map.entry("moon_merchant", Rarity.RARE),
            Map.entry("unearthed", Rarity.RARE),
            Map.entry("abyss_slayer", Rarity.EPIC),
            Map.entry("chosen_book", Rarity.EPIC),
            Map.entry("mended_by_moon", Rarity.EPIC),
            Map.entry("nowhere_to_hide", Rarity.EPIC),
            Map.entry("selenian_emissary", Rarity.LEGENDARY),
            Map.entry("chronicles", Rarity.EPIC),
            Map.entry("selenian_altar", Rarity.LEGENDARY),
            Map.entry("behemoon", Rarity.LEGENDARY),
            Map.entry("kharzuul_first_victory", Rarity.LEGENDARY),
            Map.entry("well_fought", Rarity.LEGENDARY),
            Map.entry("survived_behemoth_moon", Rarity.EPIC),
            Map.entry("behemoth_hunter", Rarity.EPIC),
            Map.entry("behemoth_sword", Rarity.EPIC),
            Map.entry("behemoth_warhammer", Rarity.EPIC),
            Map.entry("earthshaker", Rarity.EPIC),
            Map.entry("meteor_beacon", Rarity.EPIC),
            Map.entry("starfall_kill", Rarity.EPIC),
            Map.entry("full_behemoth_armor", Rarity.EPIC),
            Map.entry("seal_behemoth", Rarity.LEGENDARY),
            Map.entry("behemoth_bane", Rarity.LEGENDARY),
            Map.entry("meteor_beacon_full", Rarity.LEGENDARY),
            Map.entry("all_lunar_books", Rarity.LEGENDARY)
    );

    private static final String KILLS = "behemothmoon_kills";

    private AdvancementEvents() {
    }

    // ------------------------------------------------------------------ announcements

    @SubscribeEvent
    public static void onEarn(AdvancementEvent.AdvancementEarnEvent event) {
        Advancement advancement = event.getAdvancement();
        if (!advancement.getId().getNamespace().equals(BehemothMoon.MOD_ID) || advancement.getDisplay() == null
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        String path = advancement.getId().getPath();
        Rarity rarity = RARITIES.get(path);
        if (rarity == null) {
            return;
        }
        Style style = Style.EMPTY.withColor(TextColor.fromRgb(rarity.color));
        // v2.19.0 (Alexandre): the same lines as Minecraft's own (task / goal / challenge), plus one orange line for
        // the legendary ones
        Component line = announcement(player, advancement, rarity == Rarity.LEGENDARY);
        if (player.serverLevel().getGameRules().getBoolean(GameRules.RULE_ANNOUNCE_ADVANCEMENTS)) {
            player.server.getPlayerList().broadcastSystemMessage(line, false);
        } else {
            player.sendSystemMessage(line);
        }

        switch (rarity) {
            case RARE -> player.playNotifySound(ModSounds.RARE_UNLOCK.get(), SoundSource.MASTER, 0.8F, 1.0F);
            case EPIC -> player.playNotifySound(ModSounds.EPIC_UNLOCK.get(), SoundSource.MASTER, 0.9F, 1.0F);
            case LEGENDARY -> player.playNotifySound(ModSounds.EPIC_UNLOCK.get(), SoundSource.MASTER, 1.0F, 0.84F);
            default -> {
            }
        }
        if (path.equals("full_behemoth_armor")) {
            armorFanfare(player, advancement, style);
        }
    }

    /**
     * The chat line of an advancement, as Minecraft writes it ("X a réalisé le progrès [..]", "a atteint l'objectif",
     * "a relevé le défi"), or for a legendary one "X a accompli l'exploit légendaire [..]" with the title in orange.
     */
    public static Component announcement(ServerPlayer player, Advancement advancement, boolean legendary) {
        if (!legendary) {
            return Component.translatable("chat.type.advancement." + advancement.getDisplay().getFrame().getName(),
                    player.getDisplayName(), advancement.getChatComponent());
        }
        net.minecraft.advancements.DisplayInfo d = advancement.getDisplay();
        MutableComponent hover = d.getTitle().copy().withStyle(net.minecraft.ChatFormatting.GOLD).append("\n").append(d.getDescription());
        MutableComponent title = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(d.getTitle().copy()
                .withStyle(st -> st.withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, hover))))
                .withStyle(net.minecraft.ChatFormatting.GOLD);
        return Component.translatable("behemothmoon.advancement.legendary", player.getDisplayName(), title);
    }

    /** Full Behemoth armor: big on-screen title, a roar everyone nearby hears and a violet burst. */
    private static void armorFanfare(ServerPlayer player, Advancement advancement, Style style) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 25));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("✦ ")
                .append(Component.translatable("behemothmoon.rarity.epic")).append(" ✦").withStyle(style.withBold(true))));
        player.connection.send(new ClientboundSetSubtitleTextPacket(advancement.getDisplay().getTitle().copy().withStyle(style)));

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BEHEMOTH_RISE.get(), SoundSource.PLAYERS, 0.35F, 1.5F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.PLAYERS, 1.0F, 0.6F);
        DustParticleOptions violet = new DustParticleOptions(new Vector3f(0.78F, 0.22F, 0.95F), 1.6F);
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0 * i / 48.0;
            level.sendParticles(violet, player.getX() + Math.cos(angle) * 1.4, player.getY() + 0.2, player.getZ() + Math.sin(angle) * 1.4,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
        level.sendParticles(ParticleTypes.DRAGON_BREATH, player.getX(), player.getY() + 1.0, player.getZ(), 80, 0.5, 1.0, 0.5, 0.03);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.4, 0.9, 0.4, 0.12);
    }

    // ------------------------------------------------------------------ kills

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer player)) {
            return;
        }
        if (event.getSource().getDirectEntity() instanceof MeteorEntity) {
            ModTriggers.award(player, "starfall_kill");
        }
        if (event.getEntity() instanceof dev.behemothmoon.entity.BehemothBurrower) {
            ModTriggers.award(player, "unearthed");
        }
        if (event.getEntity() instanceof dev.behemothmoon.entity.BehemothDeepBurrower) {
            ModTriggers.award(player, "abyss_slayer");
        }
        if (!BehemothSpawner.isBehemothMob(event.getEntity())) {
            return;
        }
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int kills = persisted.getInt(KILLS) + 1;
        persisted.putInt(KILLS, kills);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);

        ModTriggers.award(player, "behemoth_kill");
        if (kills >= 25) {
            ModTriggers.award(player, "behemoth_kill_25");
        }
        if (kills >= 100) {
            ModTriggers.award(player, "behemoth_kill_100");
        }
    }

    /** Behemoth mobs killed by this player (all time). */
    public static int kills(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(KILLS);
    }
}
