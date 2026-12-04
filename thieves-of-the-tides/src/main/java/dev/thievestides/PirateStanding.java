package dev.thievestides;

import dev.thievestides.entity.CopixEntity;
import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.NavyCommanderEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What the Brethren of the Coast think of a player, from -100 (enemy of every pirate) to 100 (a legend of Tortuga).
 * It grows by preying on the merchants and the Navy, it falls by killing pirates. A friend of the pirates may walk
 * into Tortuga and trade there; an enemy is shot on sight.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PirateStanding {
    private static final String KEY = "TidesPirateRep";
    private static final String KILLS = "TidesPirateKills";
    public static final int MIN = -100, MAX = 100;
    /** Every so many pirates killed (outside Tortuga), the last one carries a map to Tortuga. */
    public static final int MAP_EVERY = 25;

    public enum Rank {
        ENEMY("enemy", -100, 0.0F),
        STRANGER("stranger", 0, 0.0F),
        DECKHAND("deckhand", 20, 1.0F),
        BROTHER("brother", 50, 0.85F),
        LEGEND("legend", 80, 0.7F);

        public final String id;
        public final int from;
        /** Price multiplier in Tortuga (0 = no trade). */
        public final float prices;

        Rank(String id, int from, float prices) {
            this.id = id;
            this.from = from;
            this.prices = prices;
        }

        public Component title() {
            return Component.translatable("pirate_standing.thieves_tides." + id);
        }

        public static Rank of(int points) {
            Rank r = ENEMY;
            for (Rank k : values()) if (points >= k.from) r = k;
            return r;
        }
    }

    private PirateStanding() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void save(Player player, CompoundTag data) {
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
    }

    public static int points(Player player) {
        return data(player).getInt(KEY);
    }

    public static Rank rank(Player player) {
        return Rank.of(points(player));
    }

    /** Welcome in Tortuga: may walk its streets and trade. */
    public static boolean friend(Player player) {
        return rank(player).ordinal() >= Rank.DECKHAND.ordinal();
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
        save(player, data);
        Rank was = Rank.of(before), is = Rank.of(now);
        if (is.ordinal() > was.ordinal()) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.pirate_rep.up", is.title()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 0.7F);
            if (is == Rank.BROTHER) Grudge.award(player, "brethren");
            if (is == Rank.LEGEND) Grudge.award(player, "tortuga_legend");
        } else if (is.ordinal() < was.ordinal()) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.pirate_rep.down", is.title()).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Every day, a bad name with the pirates fades a little (a good one stays). */
    public static void daily(ServerPlayer player) {
        int p = points(player);
        if (p < 0) set(player, p + 1);
    }

    /** Does this pirate leave this player alone (as long as the player does not strike first)? */
    public static boolean spares(PirateEntity pirate, Player player) {
        if (pirate.getLastHurtByMob() == player) return false;
        if (pirate.getTags().contains(Tortuga.RESIDENT)) return friend(player);
        // out at sea and on the islands: only a legend of Tortuga is left in peace (never by the raiders sent after him)
        return rank(player) == Rank.LEGEND && !pirate.isRaider();
    }

    // ------------------------------------------------------------------ what changes it

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var dead = event.getEntity();
        AdmiralJobs.onKill(player, dead);
        if (dead instanceof CopixEntity) return;              // Copix settles it himself (CopixEntity.die)
        CopixJobs.onKill(player, dead);
        if (dead instanceof NavyCommanderEntity) add(player, 15);
        else if (dead instanceof NavyOfficerEntity) add(player, 10);
        else if (dead instanceof NavyEntity) add(player, 5);
        else if (dead instanceof MerchantEntity) add(player, 6);
        else if (dead instanceof PirateEntity pirate) {
            boolean resident = pirate.getTags().contains(Tortuga.RESIDENT);
            add(player, -2 * Math.max(1, pirate.grudgeValue()) - (resident ? 6 : 0));
            if (!resident && !pirate.getTags().contains("thieves_tides_prisoner")) {
                CompoundTag data = data(player);
                int kills = data.getInt(KILLS) + 1;
                data.putInt(KILLS, kills);
                save(player, data);
                if (kills % MAP_EVERY == 0 && player.level() instanceof ServerLevel level) {
                    ItemStack map = Tortuga.map(level, pirate.blockPosition());
                    if (!map.isEmpty()) {
                        pirate.spawnAtLocation(map);
                        player.sendSystemMessage(Component.translatable("message.thieves_tides.tortuga.map_dropped").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
                    }
                }
            }
        }
    }

    public static int kills(Player player) {
        return data(player).getInt(KILLS);
    }
}
