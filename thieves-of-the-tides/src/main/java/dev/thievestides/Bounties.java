package dev.thievestides;

import dev.thievestides.entity.PirateEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import java.util.List;
import dev.thievestides.entity.PirateCaptainEntity;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import dev.thievestides.ship.SeaSpawner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Makes the captain of a wanted poster appear when its holder reaches the target. */
public final class Bounties {
    private Bounties() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 40 != 0) return;
        if (player.level().dimension() != Level.OVERWORLD || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(ThievesTides.WANTED_POSTER.get()) || stack.getTag() == null || !stack.getTag().contains("BountyId")) continue;
            CompoundTag tag = stack.getTag();
            int x = tag.getInt("TargetX"), z = tag.getInt("TargetZ");
            double dx = player.getX() - x, dz = player.getZ() - z;
            if (dx * dx + dz * dz > 80 * 80) continue;
            if (tag.hasUUID("Captain")) {
                Entity captain = level.getEntity(tag.getUUID("Captain"));
                if (captain != null && captain.isAlive()) continue;
                if (level.getGameTime() - tag.getLong("SpawnedAt") < 2400 || dx * dx + dz * dz > 40 * 40) continue;
            }
            Entity captain = spawn(level, player, tag);
            if (captain != null) {
                tag.putUUID("Captain", captain.getUUID());
                tag.putLong("SpawnedAt", level.getGameTime());
                player.sendSystemMessage(Component.translatable("message.thieves_tides.poster.found", tag.getString("CaptainName"))
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                player.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 1.0F, 0.7F);
            }
            return;
        }
    }

    private static Entity spawn(ServerLevel level, ServerPlayer player, CompoundTag tag) {
        String name = tag.getString("CaptainName");
        long id = tag.getLong("BountyId");
        int x = tag.getInt("TargetX"), z = tag.getInt("TargetZ");
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) return null;
        BlockPos ground = PirateRaids.standableNear(level, new BlockPos(x, 64, z), level.random, 12);
        if (ground != null && ground.getY() > level.getSeaLevel()) {
            PirateCaptainEntity captain = ThievesTides.PIRATE_CAPTAIN.get().create(level);
            if (captain == null) return null;
            captain.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            captain.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), MobSpawnType.EVENT, null, null);
            captain.makeBounty(name, id);
            captain.setHome(ground, 16);
            level.addFreshEntity(captain);
            for (int i = 0; i < 4; i++) {
                PirateEntity mate = (i < 2 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get()).create(level);
                if (mate == null) continue;
                BlockPos p = PirateRaids.standableNear(level, ground, level.random, 4);
                if (p == null) p = ground;
                mate.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, level.random.nextFloat() * 360, 0);
                mate.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null, null);
                mate.setHome(ground, 16);
                level.addFreshEntity(mate);
            }
            return captain;
        }
        // Out at sea: the wanted captain commands a brig.
        List<EntityType<? extends Mob>> crew = List.of(ThievesTides.PIRATE_CAPTAIN.get(), ThievesTides.PIRATE_GUNNER.get(), ThievesTides.PIRATE_GUNNER.get(),
                ThievesTides.PIRATE_GUNNER.get(), ThievesTides.PIRATE.get(), ThievesTides.PIRATE.get(), ThievesTides.PIRATE.get());
        ShipEntity ship = SeaSpawner.spawnWithCrew(level, ShipClass.PIRATE_BRIG, x, z, player, crew);
        if (ship == null) return null;
        ship.setPersistent();
        for (Entity e : ship.getPassengers()) {
            if (e instanceof PirateCaptainEntity captain) {
                captain.makeBounty(name, id);
                return captain;
            }
        }
        return null;
    }

}
