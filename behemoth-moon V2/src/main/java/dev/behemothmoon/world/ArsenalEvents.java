package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.entity.BehemothCreature;
import dev.behemothmoon.entity.BehemothRavagerMinion;
import dev.behemothmoon.entity.MeteorEntity;
import dev.behemothmoon.registry.ModEnchantments;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import java.util.List;

/** Behemoth Shards, the armor set bonus and the exclusive enchantments. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ArsenalEvents {

    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.78F, 0.22F, 0.95F), 1.3F);
    private static final DustParticleOptions SCARLET = new DustParticleOptions(new Vector3f(0.95F, 0.18F, 0.42F), 1.1F);

    private ArsenalEvents() {
    }

    public static boolean hasFullSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.BEHEMOTH_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.BEHEMOTH_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.BEHEMOTH_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.BEHEMOTH_BOOTS.get());
    }

    /** A Behemoth enchanted book with a random enchantment; level I most of the time. */
    /** A Behemoth enchanted book with a random enchantment at this exact level (capped at its maximum). */
    public static ItemStack lunarBook(RandomSource random, int level) {
        List<RegistryObject<Enchantment>> all = ModEnchantments.all();
        Enchantment enchantment = all.get(random.nextInt(all.size())).get();
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, Math.max(1, Math.min(level, enchantment.getMaxLevel()))));
    }

    public static ItemStack randomLunarBook(RandomSource random, boolean levelOneOnly) {
        List<RegistryObject<Enchantment>> all = ModEnchantments.all();
        Enchantment enchantment = all.get(random.nextInt(all.size())).get();
        int level = 1;
        if (!levelOneOnly) {
            float roll = random.nextFloat();
            level = roll < 0.12F ? 3 : roll < 0.40F ? 2 : 1;
        }
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, Math.min(level, enchantment.getMaxLevel())));
    }

    // ------------------------------------------------------------------ shards

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !BehemothSpawner.isBehemothMob(entity)) {
            return;
        }
        Player player = event.getSource().getEntity() instanceof Player p ? p
                : entity.getKillCredit() instanceof Player p ? p : null;
        if (player == null) {
            return;
        }
        // The mod's own creatures: Ravager and Stalker always drop 1-3 shards; a Ravager Minion only sometimes drops one.
        if (entity instanceof BehemothCreature) {
            int shards = entity instanceof BehemothRavagerMinion
                    ? (level.random.nextFloat() < 0.35F ? 1 : 0)
                    : 1 + level.random.nextInt(3);
            if (shards > 0 && BMConfig.getB(BMConfig.SET_BONUS) && hasFullSet(player)) {
                shards++;
            }
            if (shards > 0) {
                event.getDrops().add(new ItemEntity(level, entity.getX(), entity.getY() + 0.5, entity.getZ(),
                        new ItemStack(ModItems.BEHEMOTH_SHARD.get(), shards)));
            }
            return;
        }
        if (level.random.nextDouble() >= BMConfig.getD(BMConfig.SHARD_DROP_CHANCE)) {
            return;
        }
        int count = 1 + (int) Math.floor(entity.getMaxHealth() / 60.0 * BMConfig.getD(BMConfig.SHARDS_PER_60_HEALTH));
        if (BMConfig.getB(BMConfig.SET_BONUS) && hasFullSet(player)) {
            count++;
        }
        ItemStack shards = new ItemStack(ModItems.BEHEMOTH_SHARD.get(), Math.min(count, 16));
        event.getDrops().add(new ItemEntity(level, entity.getX(), entity.getY() + 0.5, entity.getZ(), shards));
    }

    // ------------------------------------------------------------------ set bonus

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        boolean fullSet = hasFullSet(player);
        if (fullSet) {
            ModTriggers.award(player, "full_behemoth_armor");
        }
        if (!BMConfig.getB(BMConfig.SET_BONUS) || !fullSet) {
            return;
        }
        if (player.level() instanceof ServerLevel level && MoonTracker.isBehemothActive(level)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 220, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 0, true, false, true));
        }
    }

    // ------------------------------------------------------------------ enchantments

    /** Does this attacker count as a monster for Lunar Aegis? */
    private static boolean isHostile(Entity source, LivingEntity victim) {
        return source instanceof Enemy
                || BehemothSpawner.isBehemothMob(source)
                || (source instanceof Mob mob && mob.getTarget() == victim);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || event.getAmount() <= 0.0F) {
            return;
        }
        Entity source = event.getSource().getEntity();

        // Lunar Aegis (chestplate of the victim): melee hits and projectiles alike, the attacker is what counts.
        int aegis = victim.getItemBySlot(EquipmentSlot.CHEST).getEnchantmentLevel(ModEnchantments.LUNAR_AEGIS.get());
        if (aegis > 0 && source != null && source != victim && isHostile(source, victim)) {
            boolean behemoth = BehemothSpawner.isBehemothMob(source);
            double reduction = Math.min(0.9, (behemoth ? 0.10 : 0.04) * aegis);
            event.setAmount((float) (event.getAmount() * (1.0 - reduction)));
            // Visible proof: a violet ward flashes around the wearer.
            level.sendParticles(VIOLET, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(),
                    behemoth ? 14 : 7, 0.45, 0.5, 0.45, 0.0);
            level.sendParticles(ParticleTypes.ENCHANT, victim.getX(), victim.getY() + 1.0, victim.getZ(), 10, 0.4, 0.5, 0.4, 0.6);
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                    SoundSource.PLAYERS, behemoth ? 0.9F : 0.5F, 1.4F);
        }

        // Weapon enchantments: only direct melee hits from a player
        if (!(source instanceof Player player) || event.getSource().getDirectEntity() != player) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        int colossus = weapon.getEnchantmentLevel(ModEnchantments.COLOSSUS_SLAYER.get());
        if (colossus > 0) {
            float bonus = 0.0F;
            if (BehemothSpawner.isBehemothMob(victim)) {
                bonus = 0.25F * colossus;
            } else if (victim.getMaxHealth() >= 40.0F) {
                bonus = 0.15F * colossus;
            }
            if (bonus > 0.0F) {
                event.setAmount(event.getAmount() * (1.0F + bonus));
                // Visible proof: scarlet sparks and a heavy crit sound on the target.
                level.sendParticles(SCARLET, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(),
                        6 + 4 * colossus, victim.getBbWidth() * 0.4, victim.getBbHeight() * 0.3, victim.getBbWidth() * 0.4, 0.0);
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(),
                        8, 0.3, 0.3, 0.3, 0.4);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_CRIT,
                        SoundSource.PLAYERS, 1.0F, 0.55F);
            }
        }
        int starfall = weapon.getEnchantmentLevel(ModEnchantments.STARFALL.get());
        if (starfall > 0 && victim instanceof Enemy && level.random.nextFloat() < 0.08F * starfall) {
            double x = victim.getX() + (level.random.nextDouble() - 0.5) * 8.0;
            double z = victim.getZ() + (level.random.nextDouble() - 0.5) * 8.0;
            double y = Math.min(level.getMaxBuildHeight() - 2, victim.getY() + 18.0);
            level.addFreshEntity(MeteorEntity.create(level, x, y, z, victim, 4.0F * starfall, player));
        }
    }
}
