package dev.thievestides.item;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.MusketBallEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Flintlock pistol or musket. Hold right click to aim (zoom, sights on the crosshair), left click while aiming fires.
 * One gunpowder per shot, then a reload (item cooldown).
 * Extends ProjectileWeaponItem and sets the crossbow "Charged" tag while aiming: Epic Fight's crossbow capability
 * then plays its aiming animation (both arms forward) for the musket and the pistol (capabilities/weapons/*.json).
 */
public class FlintlockItem extends ProjectileWeaponItem {
    private static final String CHARGED = "Charged";
    /** (05/12) Broadside: the first of its two shots is fired. */
    private static final String SECOND = "TidesSecondShot";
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
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> stack.is(Items.GUNPOWDER);
    }

    @Override
    public int getDefaultProjectileRange() {
        return isLong ? 40 : 20;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (!level.isClientSide) gun.getOrCreateTag().putBoolean(CHARGED, true);
        return InteractionResultHolder.consume(gun);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        clearAim(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && stack.hasTag() && stack.getTag().getBoolean(CHARGED)) {
            if (!(entity instanceof LivingEntity living) || !living.isUsingItem() || living.getUseItem() != stack) clearAim(stack);
        }
    }

    private static void clearAim(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains(CHARGED)) {
            stack.getTag().remove(CHARGED);
            if (stack.getTag().isEmpty()) stack.setTag(null);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    /** Called on the server when the player left-clicks while aiming (see TidesNetwork). */
    public void fire(Player player) {
        if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof FlintlockItem)) return;
        ItemStack gun = player.getUseItem();
        InteractionHand hand = player.getUsedItemHand();
        Level level = player.level();
        if (player.getCooldowns().isOnCooldown(this)) return;
        boolean free = player.getAbilities().instabuild;
        int powder = free ? 0 : findPowder(player);
        if (!free && powder < 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6F, 1.4F);
            return;
        }
        int aimed = player.getTicksUsingItem();
        float spread = isLong ? (aimed > 8 ? 0.12F : 0.6F) : (aimed > 6 ? 0.45F : 1.1F);
        // (05/12) the enchantments of the seas: heavier balls, balls that go through, grapeshot
        float dmg = damage * (1.0F + 0.15F * dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.HEAVY_CALIBER, gun));
        int pierce = dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.PIERCING_BALL, gun);
        boolean grape = dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.GRAPESHOT, gun) > 0;
        Vec3 eye = player.getEyePosition();
        for (int i = 0; i < (grape ? 5 : 1); i++) {
            MusketBallEntity ball = new MusketBallEntity(level, player);
            ball.setDamage(grape ? dmg * 0.34F : dmg);
            ball.setPierce(pierce);
            ball.setPellet(grape);
            ball.setPos(eye.x, eye.y - 0.1, eye.z);
            ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, isLong ? 4.6F : 3.6F, grape ? spread + 6.0F : spread);
            level.addFreshEntity(ball);
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            dev.thievestides.Grudge.award(sp, "first_shot");
            if (dev.thievestides.TidesEnchantments.anyOurs(gun)) dev.thievestides.Grudge.award(sp, "enchanted_shot");
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), (isLong ? ThievesTides.MUSKET_SHOT : ThievesTides.PISTOL_SHOT).get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        if (level instanceof ServerLevel server) {
            Vec3 look = player.getLookAngle();
            server.sendParticles(ParticleTypes.LARGE_SMOKE, eye.x + look.x * 1.2, eye.y - 0.15 + look.y * 1.2, eye.z + look.z * 1.2, 5, 0.05, 0.05, 0.05, 0.01);
        }
        if (!free) {
            player.getInventory().getItem(powder).shrink(1);
            gun.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        // (05/12) Broadside: the second barrel fires before the reload
        if (dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.BROADSIDE, gun) > 0 && !gun.getOrCreateTag().getBoolean(SECOND)) {
            gun.getOrCreateTag().putBoolean(SECOND, true);
            player.getCooldowns().addCooldown(this, 6);
            return;
        }
        if (gun.hasTag() && gun.getTag().getBoolean(SECOND)) {
            gun.getTag().remove(SECOND);
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) dev.thievestides.Grudge.award(sp, "broadside");
        }
        int quick = dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.QUICK_RELOAD, gun);
        player.getCooldowns().addCooldown(this, Math.max(6, Math.round(reload * (1.0F - 0.2F * quick))));
    }

    /** (05/12) Enchantable at the table too (the books at the anvil always work). */
    @Override
    public int getEnchantmentValue() {
        return 12;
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
        tooltip.add(Component.translatable("item.thieves_tides.gun.controls").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(dev.thievestides.client.GunClient.extensions(isLong));
    }
}
