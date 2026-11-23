package dev.thievestides;

import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Navy's opinion of a player, from -100 (outlaw) to 100 (hero of the Navy). It grows by fighting the pirates and
 * doing the Navy's work, it falls by hurting sailors or merchants. Better standing = cheaper prices at the forts and
 * special contracts.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Standing {
    private static final String KEY = "TidesNavyStanding";
    private static final String HURT_AT = "TidesNavyHurtAt";
    public static final int MIN = -100, MAX = 100;

    /** Ranks, lowest first. */
    public enum Rank {
        OUTLAW("outlaw", -100, 0.0F),
        SUSPECT("suspect", -39, 1.25F),
        STRANGER("stranger", 0, 1.0F),
        ALLY("ally", 20, 0.9F),
        PRIVATEER("privateer", 45, 0.8F),
        HERO("hero", 75, 0.7F);

        public final String id;
        public final int from;
        /** Price multiplier at the forts (0 = the Navy won't trade). */
        public final float prices;

        Rank(String id, int from, float prices) {
            this.id = id;
            this.from = from;
            this.prices = prices;
        }

        public Component title() {
            return Component.translatable("standing.thieves_tides." + id);
        }

        public static Rank of(int points) {
            Rank r = OUTLAW;
            for (Rank k : values()) if (points >= k.from) r = k;
            return r;
        }
    }

    private Standing() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int points(Player player) {
        return data(player).getInt(KEY);
    }

    public static Rank rank(Player player) {
        return Rank.of(points(player));
    }

    public static void add(ServerPlayer player, int amount) {
        if (amount == 0 || player.isCreative()) return;
        set(player, points(player) + amount);
    }

    public static void set(ServerPlayer player, int value) {
        CompoundTag data = data(player);
        int before = data.getInt(KEY);
        int now = Math.max(MIN, Math.min(MAX, value));
        data.putInt(KEY, now);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        Rank was = Rank.of(before), is = Rank.of(now);
        if (is.ordinal() > was.ordinal()) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.standing.up", is.title()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.3F);
            if (is.ordinal() >= Rank.PRIVATEER.ordinal()) Grudge.award(player, "privateer");
            if (is == Rank.HERO) Grudge.award(player, "navy_hero");
        } else if (is.ordinal() < was.ordinal()) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.standing.down", is.title()).withStyle(ChatFormatting.BLUE));
        }
    }

    /** Every day, a bad name with the Navy fades a little (a good one stays). */
    public static void daily(ServerPlayer player) {
        int p = points(player);
        if (p < 0) set(player, p + 1);
    }

    // ------------------------------------------------------------------ what changes it

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getEntity() instanceof PirateEntity pirate) add(player, pirate.grudgeValue());
        else if (event.getEntity() instanceof NavyEntity) add(player, -15);
        else if (event.getEntity() instanceof MerchantEntity) add(player, -10);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getEntity() instanceof NavyEntity) && !(event.getEntity() instanceof MerchantEntity)) return;
        CompoundTag data = data(player);
        long now = player.level().getGameTime();
        if (now - data.getLong(HURT_AT) < 100) return;     // at most once every 5 seconds
        data.putLong(HURT_AT, now);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        add(player, -2);
    }

    // ------------------------------------------------------------------ what people say about you

    /** A sailor of the Navy (or a merchant) tells the player what he thinks of him, and what the pirates say. */
    public static void talk(ServerPlayer player, Component speaker, boolean merchant) {
        Rank r = rank(player);
        Component line = Component.translatable("talk.thieves_tides." + (merchant ? "merchant." : "navy.") + r.id);
        player.sendSystemMessage(Component.translatable("talk.thieves_tides.say", speaker, line)
                .withStyle(merchant ? ChatFormatting.YELLOW : ChatFormatting.AQUA));
        player.sendSystemMessage(Component.translatable("talk.thieves_tides.standing", r.title(), points(player))
                .withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.translatable("talk.thieves_tides.rumor." + Grudge.level(player))
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
