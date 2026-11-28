package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * The Lord's flagship sings: her dark sea music ("The Drowned Crown", tools/make_lord_music.py) loops around her, heard
 * from about a hundred blocks, louder as one comes closer (the jukebox volume slider), and the game's own music keeps
 * quiet near her.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipMusic {
    private static final double HEAR = 120.0;
    private static final Map<Integer, Song> PLAYING = new HashMap<>();

    private ShipMusic() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            PLAYING.clear();
            return;
        }
        PLAYING.values().removeIf(s -> s.isStopped() || !mc.getSoundManager().isActive(s) && s.age > 40);
        if (mc.level.getGameTime() % 10 != 0) return;
        boolean near = false;
        for (Entity e : mc.level.entitiesForRendering()) {
            // silent once she is taken (her Lord beaten, the ship someone's own)
            if (!(e instanceof ShipEntity ship) || !ship.cls.isLords() || ship.sinkingTicks() > 0 || ship.isOwned()) continue;
            double d = ship.distanceTo(mc.player);
            if (d > HEAR) continue;
            if (d < HEAR * 0.75) near = true;
            if (!PLAYING.containsKey(ship.getId())) {
                Song s = new Song(ship);
                PLAYING.put(ship.getId(), s);
                mc.getSoundManager().play(s);
            }
        }
        if (near) mc.getMusicManager().stopPlaying();
    }

    private static final class Song extends AbstractTickableSoundInstance {
        private final ShipEntity ship;
        int age;

        Song(ShipEntity ship) {
            super(ThievesTides.LORD_SHIP_MUSIC.get(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.ship = ship;
            looping = true;
            delay = 0;
            volume = 0.01F;
            attenuation = Attenuation.LINEAR;
            x = ship.getX();
            y = ship.getY() + 6.0;
            z = ship.getZ();
        }

        @Override
        public void tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (ship.isRemoved() || ship.sinkingTicks() > 0 || ship.isOwned() || mc.player == null || ship.level() != mc.player.level()
                    || ship.distanceTo(mc.player) > HEAR + 10.0) {
                // fades out, then stops
                volume -= 0.05F;
                if (volume <= 0.0F) stop();
                return;
            }
            volume = Math.min(1.0F, volume + 0.02F);
            x = ship.getX();
            y = ship.getY() + 6.0;
            z = ship.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
