package dev.behemothmoon.item;

import dev.behemothmoon.advancement.ModTriggers;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** A slow, crushing hammer: every hit sends a shockwave that hurts and throws back the monsters around the target. */
public class BehemothWarhammerItem extends SwordItem {

    private static final double RADIUS = 3.5;
    private static final float SPLASH = 0.4F;

    public BehemothWarhammerItem(Tier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker.level() instanceof ServerLevel level && attacker instanceof Player player) {
            float damage = (getDamage() + 1.0F) * SPLASH;
            List<LivingEntity> around = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(RADIUS),
                    e -> e != target && e != attacker && e.isAlive() && e instanceof Enemy);
            for (LivingEntity victim : around) {
                victim.hurt(level.damageSources().playerAttack(player), damage);
                Vec3 push = victim.position().subtract(target.position()).normalize().scale(0.8);
                victim.push(push.x, 0.35, push.z);
            }
            if (around.size() >= 4 && player instanceof ServerPlayer serverPlayer) {
                ModTriggers.award(serverPlayer, "earthshaker");
            }
            level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 0.2, target.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.DRAGON_BREATH, target.getX(), target.getY() + 0.2, target.getZ(), 30, RADIUS / 2, 0.1, RADIUS / 2, 0.02);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.35F, 1.4F);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.behemothmoon.behemoth_warhammer.desc").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
