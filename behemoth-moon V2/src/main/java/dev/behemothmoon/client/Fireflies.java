package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModParticles;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The fireflies of the Selenian vale (v2.11.0): at night, outdoors, they rise from the grass and the flowers around
 * you and drift low over the prairies - not creatures, only lights. A glass jar used among them catches a few.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class Fireflies {

    /** For the test captures: fireflies tried, and spawned, since the game started. */
    static int tried, spawned, noSky, notVale, blocked;

    private Fireflies() {
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Providers {
        private Providers() {
        }

        @SubscribeEvent
        public static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ModParticles.FIREFLY.get(), sprites -> new FireflyParticle.Provider(sprites, false));
            event.registerSpriteSet(ModParticles.JAR_FIREFLY.get(), sprites -> new FireflyParticle.Provider(sprites, true));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || !Behemoon.is(level) || level.isRaining()) {
            return;
        }
        float night = BehemoonSky.nightFactor(level, 1.0F);
        if (night < 0.35F) {
            return;
        }
        RandomSource random = level.getRandom();
        BlockPos at = mc.player.blockPosition();
        int tries = night > 0.8F ? 3 : 1;
        for (int i = 0; i < tries; i++) {
            int x = at.getX() + random.nextInt(33) - 16;
            int z = at.getZ() + random.nextInt(33) - 16;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(ground - at.getY()) > 24) {
                continue;
            }
            BlockPos pos = new BlockPos(x, ground + random.nextInt(4), z);
            tried++;
            if (!level.getBiome(pos).is(Behemoon.SELENIAN_VALE)) {
                notVale++;
                continue;
            }
            if (level.getBrightness(LightLayer.SKY, pos) < 10) {
                noSky++;
                continue;
            }
            if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).canBeReplaced() && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                blocked++;
                continue;
            }
            spawned++;
            level.addParticle(ModParticles.FIREFLY.get(), x + random.nextDouble(), pos.getY() + 0.3 + random.nextDouble(), z + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.02, 0.005, (random.nextDouble() - 0.5) * 0.02);
        }
    }
}
