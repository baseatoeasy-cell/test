package dev.thievestides.ship;

import dev.thievestides.Grudge;
import dev.thievestides.ThievesTides;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Lord's hunt. Whoever killed Copix (his right hand) is marked: the chat warns him not to stay too long at sea.
 * Every second spent at sea (on a boat, a ship, swimming, flying over open water, in an ocean) fills a counter, every
 * second ashore empties it twice as fast; after 3 minutes a cold fog warns him, after 5 the Lord's flagship comes out
 * of it, 80 to 160 blocks away, and chases him.
 * <p>
 * She gives up when he has been out of her reach (ashore, or more than 220 blocks away) for 2 minutes: she sails off and
 * vanishes once nobody sees her, and the counter starts again. The hunt is over for good when the Lord dies (Copix
 * killed again marks the killer anew).
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LordHunt {
    public static final String MARK = "TidesSeaLordAwake", SEA = "TidesLordSea", WARNED = "TidesLordWarned", HUNTER = "TidesLordHunter";
    /** Seconds at sea before the warning, before he comes. */
    public static final int WARN = 180, COME = 300;

    private LordHunt() {
    }

    private static CompoundTag data(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void save(Player p, CompoundTag data) {
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
    }

    public static boolean marked(Player p) {
        return data(p).getBoolean(MARK);
    }

    /** Copix is dead: his killers are marked, and told. */
    public static void mark(ServerPlayer p) {
        CompoundTag d = data(p);
        d.putBoolean(MARK, true);
        d.putInt(SEA, 0);
        d.putBoolean(WARNED, false);
        save(p, d);
        p.sendSystemMessage(Component.translatable("message.thieves_tides.lord_hunt.marked").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
        Grudge.award(p, "lord_hunted");
    }

    /** The Lord is dead: the hunt is over for the players around. */
    public static void end(ServerPlayer p) {
        CompoundTag d = data(p);
        if (!d.getBoolean(MARK)) return;
        d.remove(MARK);
        d.remove(SEA);
        d.remove(WARNED);
        d.remove(HUNTER);
        save(p, d);
        p.sendSystemMessage(Component.translatable("message.thieves_tides.lord_hunt.over").withStyle(ChatFormatting.GOLD));
    }

    /** At sea: on a boat or ship over an ocean, or with open water under him. */
    public static boolean atSea(Player p) {
        Level level = p.level();
        if (level.dimension() != Level.OVERWORLD || p.isCreative() || p.isSpectator()) return false;
        BlockPos at = p.blockPosition();
        if (!level.getBiome(at).is(BiomeTags.IS_OCEAN)) return false;
        Entity v = p.getRootVehicle();
        if (v != p) return true;
        if (p.getY() > level.getSeaLevel() + 40) return false;
        for (int dy = 0; dy < 48; dy++) {
            BlockPos q = at.below(dy);
            BlockState s = level.getBlockState(q);
            if (s.isAir()) continue;
            return s.getFluidState().is(FluidTags.WATER) && !s.isFaceSturdy(level, q, net.minecraft.core.Direction.UP);
        }
        return false;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 20 != 7) return;
        CompoundTag d = data(p);
        if (!d.getBoolean(MARK)) return;
        ServerLevel level = p.serverLevel();
        ShipEntity hunter = hunter(level, d);
        if (hunter != null) return;                 // she is already after him
        int sea = d.getInt(SEA);
        sea = atSea(p) ? sea + 1 : Math.max(0, sea - 2);
        if (sea >= WARN && !d.getBoolean(WARNED)) {
            d.putBoolean(WARNED, true);
            p.sendSystemMessage(Component.translatable("message.thieves_tides.lord_hunt.warning").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
            level.playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.6F, 0.6F);
        }
        if (sea < WARN / 2) d.putBoolean(WARNED, false);
        if (sea >= COME) {
            ShipEntity ship = come(level, p);
            if (ship != null) {
                d.putUUID(HUNTER, ship.getUUID());
                sea = 0;
                d.putBoolean(WARNED, false);
            } else {
                sea = COME - 20;            // no open water for her here: she tries again in 20 s
            }
        }
        d.putInt(SEA, sea);
        save(p, d);
    }

    /** Her flagship after him: one already near (another hunted player's, or met at sea), or a new one. */
    @Nullable
    private static ShipEntity come(ServerLevel level, ServerPlayer p) {
        ShipEntity ship = null;
        for (Entity e : level.getAllEntities()) {
            // his own flagship still at sea after another hunted player (never one taken by players, nor at anchor)
            if (e instanceof ShipEntity s && s.isAlive() && s.cls.isLords() && s.sinkingTicks() == 0 && !s.isOwned() && !s.isAnchored()
                    && s.lordsHunt() && s.distanceToSqr(p) < 300.0 * 300.0) {
                ship = s;
                break;
            }
        }
        boolean fresh = ship == null;
        if (fresh) ship = SeaSpawner.spawnLordsShipNear(level, p);
        if (ship == null) return null;
        ship.setHunting(p.getUUID());
        ship.setLordsHunt(true);
        if (fresh) {
            // out of a fog and a storm, down onto the sea before his eyes, her broadside to him
            ship.setYRot((float) Math.toDegrees(Math.atan2(p.getZ() - ship.getZ(), p.getX() - ship.getX())));
            ship.beginArrival();
        }
        p.sendSystemMessage(Component.translatable("message.thieves_tides.lord_hunt.found").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        Grudge.award(p, "lord_found");
        return ship;
    }

    @Nullable
    private static ShipEntity hunter(ServerLevel level, CompoundTag d) {
        if (!d.hasUUID(HUNTER)) return null;
        UUID id = d.getUUID(HUNTER);
        Entity e = level.getEntity(id);
        if (e instanceof ShipEntity s && s.isAlive() && s.sinkingTicks() == 0 && s.lordsHunt()) return s;
        d.remove(HUNTER);
        return null;
    }

    /** She lost his trail (ShipEntity): told, and he earned it. */
    public static void lost(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("message.thieves_tides.lord_hunt.lost").withStyle(ChatFormatting.DARK_AQUA));
        Grudge.award(p, "lord_escaped");
        CompoundTag d = data(p);
        d.remove(HUNTER);
        d.putInt(SEA, 0);
        save(p, d);
    }
}
