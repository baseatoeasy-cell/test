package dev.thievestides.item;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.MusketBallEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Flintlock pistol or musket: one gunpowder per shot, then a reload. */
public class FlintlockItem extends Item {
    private final float damage;
    private final int reload;
    private final boolean isLong;

    public FlintlockItem(Properties properties, float damage, int reload, boolean isLong) {
        super(properties);
        this.damage = damage;
        this.reload = reload;
        this.isLong = isLong;
    }

    /** Musket: held with both hands. */
    public boolean isLong() {
        return isLong;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pistol = player.getItemInHand(hand);
        boolean free = player.getAbilities().instabuild;
        int powder = free ? 0 : findPowder(player);
        if (!free && powder < 0) {
            player.playSound(net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, 0.6F, 1.4F);
            return InteractionResultHolder.fail(pistol);
        }
        if (!level.isClientSide) {
            MusketBallEntity ball = new MusketBallEntity(level, player);
            ball.setDamage(damage);
            ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, isLong ? 4.2F : 3.5F, isLong ? 0.4F : 1.0F);
            level.addFreshEntity(ball);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), (isLong ? ThievesTides.MUSKET_SHOT : ThievesTides.PISTOL_SHOT).get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            if (level instanceof ServerLevel server) {
                float yaw = player.getYRot() * Mth.DEG_TO_RAD;
                server.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX() - Mth.sin(yaw) * 0.8, player.getEyeY() - 0.2,
                        player.getZ() + Mth.cos(yaw) * 0.8, 5, 0.05, 0.05, 0.05, 0.01);
            }
            if (!free) {
                player.getInventory().getItem(powder).shrink(1);
                pistol.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
        }
        player.getCooldowns().addCooldown(this, reload);
        return InteractionResultHolder.sidedSuccess(pistol, level.isClientSide);
    }

    private static int findPowder(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(Items.GUNPOWDER)) return i;
        }
        return -1;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thieves_tides.flintlock_pistol.tooltip", (int) damage, String.format("%.1f", reload / 20.0F)).withStyle(ChatFormatting.GRAY));
    }
}
