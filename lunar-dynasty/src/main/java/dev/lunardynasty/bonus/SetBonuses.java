package dev.lunardynasty.bonus;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.advancement.ModAdvancements;
import dev.lunardynasty.compat.BehemothMoonCompat;
import dev.lunardynasty.item.SamuraiArmorItem;
import dev.lunardynasty.item.SamuraiTheme;
import dev.lunardynasty.item.SamuraiWeaponItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Set bonuses (all four pieces worn).
 * <ul>
 *   <li>Enderite, "Void Step": 25% chance to dodge a projectile by teleporting nearby; no ender pearl damage;
 *       Speed I in the End.</li>
 *   <li>Behemoth: Strength I + Resistance I while the Behemoth Moon is up; +20% damage with the set's weapons
 *       against Behemoth Moon monsters.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = LunarDynasty.MOD_ID)
public final class SetBonuses {
    public static final float DODGE_CHANCE = 0.25F;
    public static final float BEHEMOTH_DAMAGE_BONUS = 1.20F;

    private SetBonuses() {
    }

    // ------------------------------------------------------------------ effects, once per second

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0) {
            return;
        }
        if (SamuraiArmorItem.hasFullSet(player, SamuraiTheme.ENDERITE)) {
            ModAdvancements.award(player, ModAdvancements.ENDERITE_SET);
            if (player.level().dimension() == Level.END) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false, true));
            }
        } else if (SamuraiArmorItem.hasFullSet(player, SamuraiTheme.BEHEMOTH)) {
            if (player.level() instanceof ServerLevel level && BehemothMoonCompat.isBehemothMoon(level)) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
                ModAdvancements.award(player, ModAdvancements.BEHEMOTH_MOON_SET);
            }
        }
    }

    // ------------------------------------------------------------------ Enderite: dodge projectiles

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled()
                || !event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                || !SamuraiArmorItem.hasFullSet(player, SamuraiTheme.ENDERITE)
                || player.getRandom().nextFloat() >= DODGE_CHANCE) {
            return;
        }
        if (voidStep(player)) {
            event.setCanceled(true);
            ModAdvancements.award(player, ModAdvancements.VOID_STEP);
        }
    }

    /** Short random teleport, like an enderman dodging (within 4 blocks). */
    private static boolean voidStep(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        Vec3 from = player.position();
        for (int i = 0; i < 16; i++) {
            double x = player.getX() + (random.nextDouble() - 0.5) * 8.0;
            double y = Mth.clamp(player.getY() + (random.nextInt(5) - 2), level.getMinBuildHeight(),
                    level.getMinBuildHeight() + level.getLogicalHeight() - 1);
            double z = player.getZ() + (random.nextDouble() - 0.5) * 8.0;
            if (player.isPassenger()) {
                player.stopRiding();
            }
            if (player.randomTeleport(x, y, z, true)) {
                level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(player));
                level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.resetFallDistance();
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Enderite: no ender pearl damage

    @SubscribeEvent
    public static void onEnderPearl(EntityTeleportEvent.EnderPearl event) {
        if (SamuraiArmorItem.hasFullSet(event.getPlayer(), SamuraiTheme.ENDERITE)) {
            event.setAttackDamage(0.0F);
        }
    }

    // ------------------------------------------------------------------ Behemoth: bonus damage against moon monsters

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player
                || !(player.getMainHandItem().getItem() instanceof SamuraiWeaponItem weapon)
                || weapon.theme() != SamuraiTheme.BEHEMOTH
                || !SamuraiArmorItem.hasFullSet(player, SamuraiTheme.BEHEMOTH)
                || !BehemothMoonCompat.isBehemothMob(event.getEntity())) {
            return;
        }
        event.setAmount(event.getAmount() * BEHEMOTH_DAMAGE_BONUS);
    }
}
