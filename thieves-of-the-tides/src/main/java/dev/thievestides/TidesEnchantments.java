package dev.thievestides;

import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.PirateEntity;
import dev.thievestides.item.FlintlockItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * (05/12) The enchantments of the seas, put on with a book at the anvil (or at the enchanting table):
 * <ul>
 * <li>Quick Reload (I-III, pistol and musket): 20% less time to reload per level;</li>
 * <li>Heavy Caliber (I-V, pistol and musket): 15% more damage per level;</li>
 * <li>Piercing Ball (I-II, pistol and musket): the ball goes through one more foe per level;</li>
 * <li>Grapeshot (I, pistol and musket): five balls in a cone, each a third of the shot (not with Piercing Ball);</li>
 * <li>Lunge (I-III, swords): the Lunge key (G) throws you forward, the blade striking whoever you go through;</li>
 * <li>Plunder (I-III, swords, axes and firearms): a pirate or a Navy man killed with it may drop doubloons;</li>
 * <li>Broadside (I, pistol): two shots before the reload;</li>
 * <li>Sea Legs (I, boots): on a ship, no knockback and a quicker step;</li>
 * <li>Sea Wolf (I, helmet): under water, breathing and seeing in the dark.</li>
 * </ul>
 * Their books tell what they do (TidesEnchantments.Tooltips), unless Enchantment Descriptions does.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TidesEnchantments {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, ThievesTides.MODID);
    public static final EnchantmentCategory FIREARM = EnchantmentCategory.create("THIEVES_TIDES_FIREARM", item -> item instanceof FlintlockItem);
    public static final EnchantmentCategory BLADE_OR_GUN = EnchantmentCategory.create("THIEVES_TIDES_BLADE_OR_GUN",
            item -> item instanceof SwordItem || item instanceof AxeItem || item instanceof FlintlockItem);

    public static final EnchantmentCategory PISTOL = EnchantmentCategory.create("THIEVES_TIDES_PISTOL", item -> item instanceof FlintlockItem f && !f.isLong());

    public static final RegistryObject<Enchantment> QUICK_RELOAD = ENCHANTMENTS.register("quick_reload",
            () -> new Sea(Enchantment.Rarity.UNCOMMON, FIREARM, 3, 12, 20, false));
    public static final RegistryObject<Enchantment> HEAVY_CALIBER = ENCHANTMENTS.register("heavy_caliber",
            () -> new Sea(Enchantment.Rarity.COMMON, FIREARM, 5, 1, 10, false));
    public static final RegistryObject<Enchantment> PIERCING_BALL = ENCHANTMENTS.register("piercing_ball",
            () -> new Sea(Enchantment.Rarity.RARE, FIREARM, 2, 15, 25, false));
    public static final RegistryObject<Enchantment> GRAPESHOT = ENCHANTMENTS.register("grapeshot",
            () -> new Sea(Enchantment.Rarity.RARE, FIREARM, 1, 20, 0, false));
    public static final RegistryObject<Enchantment> LUNGE = ENCHANTMENTS.register("lunge",
            () -> new Sea(Enchantment.Rarity.RARE, EnchantmentCategory.WEAPON, 3, 15, 20, false));
    public static final RegistryObject<Enchantment> PLUNDER = ENCHANTMENTS.register("plunder",
            () -> new Sea(Enchantment.Rarity.RARE, BLADE_OR_GUN, 3, 15, 18, false));

    public static final RegistryObject<Enchantment> BROADSIDE = ENCHANTMENTS.register("broadside",
            () -> new Sea(Enchantment.Rarity.RARE, PISTOL, 1, 20, 0, false, EquipmentSlot.MAINHAND));
    public static final RegistryObject<Enchantment> SEA_LEGS = ENCHANTMENTS.register("sea_legs",
            () -> new Sea(Enchantment.Rarity.UNCOMMON, EnchantmentCategory.ARMOR_FEET, 1, 15, 0, false, EquipmentSlot.FEET));
    public static final RegistryObject<Enchantment> SEA_WOLF = ENCHANTMENTS.register("sea_wolf",
            () -> new Sea(Enchantment.Rarity.RARE, EnchantmentCategory.ARMOR_HEAD, 1, 20, 0, false, EquipmentSlot.HEAD));

    private TidesEnchantments() {}

    /** An enchantment of ours: its levels, its costs at the table, what it does not go with. */
    static final class Sea extends Enchantment {
        private final int max, base, per;
        private final boolean treasure;

        Sea(Rarity rarity, EnchantmentCategory category, int max, int base, int per, boolean treasure) {
            this(rarity, category, max, base, per, treasure, EquipmentSlot.MAINHAND);
        }

        Sea(Rarity rarity, EnchantmentCategory category, int max, int base, int per, boolean treasure, EquipmentSlot slot) {
            super(rarity, category, new EquipmentSlot[]{slot});
            this.max = max;
            this.base = base;
            this.per = per;
            this.treasure = treasure;
        }

        @Override
        public int getMaxLevel() {
            return max;
        }

        @Override
        public int getMinCost(int level) {
            return base + (level - 1) * Math.max(per, 8);
        }

        @Override
        public int getMaxCost(int level) {
            return getMinCost(level) + 30;
        }

        @Override
        public boolean isTreasureOnly() {
            return treasure;
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (this == GRAPESHOT.get() && other == PIERCING_BALL.get() || this == PIERCING_BALL.get() && other == GRAPESHOT.get()) return false;
            return super.checkCompatibility(other);
        }
    }

    public static int level(RegistryObject<Enchantment> e, ItemStack stack) {
        return stack.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(e.get(), stack);
    }

    /** One of ours on it (for the advancement of the first enchanted shot). */
    public static boolean anyOurs(ItemStack stack) {
        for (Enchantment e : EnchantmentHelper.getEnchantments(stack).keySet()) {
            net.minecraft.resources.ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(e);
            if (id != null && id.getNamespace().equals(ThievesTides.MODID)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Lunge

    private static final String LUNGE_END = "thieves_tides_lunge_end", LUNGE_READY = "thieves_tides_lunge_ready", LUNGE_HIT = "thieves_tides_lunge_hit";
    private static final int LUNGE_TICKS = 7;

    /** The Lunge key (TidesNetwork.LUNGE): forward, if the sword in hand has Lunge and it is not too soon. */
    public static void lunge(ServerPlayer player) {
        ItemStack blade = player.getMainHandItem();
        int lvl = level(LUNGE, blade);
        if (lvl <= 0 || player.isSpectator() || player.isPassenger() || player.isFallFlying()) return;
        long now = player.level().getGameTime();
        CompoundTag d = player.getPersistentData();
        if (now < d.getLong(LUNGE_READY)) return;
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        if (flat.lengthSqr() < 1.0E-4) return;
        flat = flat.normalize().scale(1.05 + 0.3 * lvl);
        player.setDeltaMovement(flat.x, player.onGround() ? 0.16 : Math.max(player.getDeltaMovement().y, 0.05), flat.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        d.putLong(LUNGE_END, now + LUNGE_TICKS);
        d.putLong(LUNGE_READY, now + 60 - 12L * lvl);
        d.putIntArray(LUNGE_HIT, new int[0]);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 1.3F);
        player.causeFoodExhaustion(0.4F);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
    }

    @SubscribeEvent
    public static void lungeTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        CompoundTag d = player.getPersistentData();
        if (!d.contains(LUNGE_END)) return;
        long now = player.level().getGameTime();
        if (now > d.getLong(LUNGE_END)) {
            d.remove(LUNGE_END);
            return;
        }
        ServerLevel level = player.serverLevel();
        player.fallDistance = 0.0F;
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 2, 0.2, 0.05, 0.2, 0.01);
        // the blade strikes whoever is in the way, once each
        int[] hit = d.getIntArray(LUNGE_HIT);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE)
                + EnchantmentHelper.getDamageBonus(player.getMainHandItem(), net.minecraft.world.entity.MobType.UNDEFINED);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.8, 0.3, 0.8),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand))) {
            if (java.util.Arrays.stream(hit).anyMatch(id -> id == e.getId())) continue;
            if (e.hurt(player.damageSources().playerAttack(player), damage)) {
                e.knockback(0.5, player.getX() - e.getX(), player.getZ() - e.getZ());
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.5), e.getZ(), 1, 0, 0, 0, 0);
                Grudge.award(player, "lunge_hit");
            }
            int[] more = java.util.Arrays.copyOf(hit, hit.length + 1);
            more[hit.length] = e.getId();
            hit = more;
        }
        d.putIntArray(LUNGE_HIT, hit);
    }

    // ------------------------------------------------------------------ Sea Legs, Sea Wolf

    private static final java.util.UUID SEA_LEGS_SPEED = java.util.UUID.fromString("6f1d2c3e-8b1a-4c55-9d1e-5a7e0b3c2d41");
    private static final String SEA_WOLF_SIGHT = "thieves_tides_sea_wolf";

    /** On (or in) a ship: one whose hull or decks hold this point. */
    public static boolean onShip(LivingEntity who) {
        if (who.getVehicle() instanceof dev.thievestides.ship.ShipEntity) return true;
        for (dev.thievestides.ship.ShipEntity ship : who.level().getEntitiesOfClass(dev.thievestides.ship.ShipEntity.class, who.getBoundingBox().inflate(40.0))) {
            if (ship.contains(who.position())) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void seaTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        // Sea Legs: a quicker step on a ship's deck
        net.minecraft.world.entity.ai.attributes.AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean legs = level(SEA_LEGS, player.getItemBySlot(EquipmentSlot.FEET)) > 0 && onShip(player);
        if (speed != null) {
            boolean has = speed.getModifier(SEA_LEGS_SPEED) != null;
            if (legs && !has) {
                speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SEA_LEGS_SPEED, "Sea Legs", 0.25,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE));
            } else if (!legs && has) {
                speed.removeModifier(SEA_LEGS_SPEED);
            }
        }
        // Sea Wolf: under water, breath and sight (the sight goes when the head is out)
        CompoundTag d = player.getPersistentData();
        boolean under = level(SEA_WOLF, player.getItemBySlot(EquipmentSlot.HEAD)) > 0 && player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        if (under) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 60, 0, true, false, true));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 260, 0, true, false, true));
            d.putBoolean(SEA_WOLF_SIGHT, true);
            Grudge.award(player, "sea_wolf");
        } else if (d.getBoolean(SEA_WOLF_SIGHT)) {
            net.minecraft.world.effect.MobEffectInstance nv = player.getEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            if (nv != null && nv.isAmbient() && nv.getDuration() <= 260) player.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            d.remove(SEA_WOLF_SIGHT);
        }
    }

    /** Sea Legs: on a ship, not a step back (blows, blasts, the roll of the sea). */
    @SubscribeEvent
    public static void seaLegsKnockback(net.minecraftforge.event.entity.living.LivingKnockBackEvent event) {
        LivingEntity who = event.getEntity();
        if (level(SEA_LEGS, who.getItemBySlot(EquipmentSlot.FEET)) > 0 && onShip(who)) {
            event.setCanceled(true);
            if (who instanceof ServerPlayer sp) Grudge.award(sp, "sea_legs");
        }
    }

    // ------------------------------------------------------------------ Plunder

    @SubscribeEvent
    public static void plunder(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || !(dead instanceof PirateEntity || dead instanceof NavyEntity)) return;
        if (dead instanceof NavyEntity n && n.prisoner() || dead instanceof PirateEntity p && p.prisoner()) return;
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof Player player)) return;
        int lvl = level(PLUNDER, player.getMainHandItem());
        if (lvl <= 0 || dead.getRandom().nextFloat() >= 0.25F * lvl) return;
        int n = 1 + dead.getRandom().nextInt(lvl);
        ItemEntity coins = new ItemEntity(dead.level(), dead.getX(), dead.getY() + 0.5, dead.getZ(), new ItemStack(ThievesTides.DOUBLOON.get(), n));
        coins.setDefaultPickUpDelay();
        dead.level().addFreshEntity(coins);
        dead.level().playSound(null, dead.getX(), dead.getY(), dead.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.6F, 1.6F);
        if (player instanceof ServerPlayer sp) Grudge.award(sp, "plunder");
    }
}
