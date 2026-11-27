package dev.behemothmoon.item;

import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ModParticles;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;

/**
 * The glass jar (v2.11.0): place it like a lantern, or use it in the air where the fireflies dance - at night, outdoors,
 * over the Selenian vale - to catch a few in it (a jar of fireflies).
 */
public class GlassJarItem extends BlockItem {

    public GlassJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Where fireflies dance: the Selenian vale, at night, under the open sky, no rain. */
    public static boolean firefliesHere(Level level, BlockPos pos) {
        if (!Behemoon.is(level) || !level.getBiome(pos).is(Behemoon.SELENIAN_VALE) || level.isRaining()) {
            return false;
        }
        float sun = Mth.cos(level.getTimeOfDay(1.0F) * Mth.TWO_PI);
        return sun < -0.1F && level.getBrightness(LightLayer.SKY, pos) >= 10;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockPos pos = BlockPos.containing(player.getEyePosition());
        if (!firefliesHere(level, pos)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("behemothmoon.jar.no_fireflies").withStyle(s -> s.withColor(0x9FE8D0).withItalic(true)), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server) {
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.3F);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.8F);
            ItemStack full = new ItemStack(BehemoonBlocks.FIREFLY_JAR.get());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (stack.isEmpty()) {
                player.setItemInHand(hand, full);
            } else if (!player.getInventory().add(full)) {
                player.drop(full, false);
            }
            player.getCooldowns().addCooldown(this, 20);
        } else {
            // the fireflies swirl into the jar
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                level.addParticle(ModParticles.FIREFLY.get(), player.getX() + Math.cos(a) * 1.2, player.getEyeY() - 0.3, player.getZ() + Math.sin(a) * 1.2,
                        -Math.cos(a) * 0.08, 0.0, -Math.sin(a) * 0.08);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
