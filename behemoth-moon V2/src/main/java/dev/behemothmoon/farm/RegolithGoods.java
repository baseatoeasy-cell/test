package dev.behemothmoon.farm;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.entity.MoonBoat;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.RegolithFarm;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.23.0 - the Croissant's husbandry, taming and wildlife goods ("Les terrasses du Croissant" V02, sheets 02 and 04).
 * <ul>
 * <li>Sautefaille: Fourrage des iles tempts it; given to an adult, 600 ticks of love; two adults in love within 8 blocks
 * come together and, after 3 s side by side on a safe spot, one young is born (one only: the pair is reserved on the
 * server); the parents rest 6 000 ticks. The young is born at 52 % of the adult's size and grows (body and model
 * together) in 24 000 ticks; fodder takes 10 % off what is left; it follows an adult. Adults: 1-3 raw meat (cooked if
 * it burned) and 0-1 hide (+ Looting); the young nothing.</li>
 * <li>Loup des iles: approached crouching with a raw fish (the Croissant's or the Overworld's), one chance in three to
 * be tamed; tamed, it follows its master, sits / stands at an empty hand, defends him and attacks what he attacks; a
 * brush gives its collar down (Duvet de collerette, every 6 000 ticks); a raw fish heals it; the harness protects it.
 * It is not a mount (Alexandre, 11/12).</li>
 * <li>Moults, on the server, at most once a deadline: the Voilier's sail membrane near a reef (7 200 ticks), the
 * Retourne-galet's moult shard on its shore (9 600), the Meduse's pearly veil (9 600), the Fendecume's membrane near its
 * refuge (12 000). The Kraken leaves an abyssal tendon when it dies.</li>
 * <li>The Picore-lune at the Mangeoire: a seed for each first touch of its beak (two pecks a visit, a visit every 30 to 60
 * s); a lilac feather a bird every 7 200 ticks (the first one 1 to 3 minutes after its first meal there).</li>
 * <li>The travelling explorers of the Croissant hand a first sachet of seeds and two cuttings to whoever speaks to them
 * (once a player and an explorer); the ripe seigle then gives 1 to 3 seeds.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class RegolithGoods {

    public static final long GROW_TICKS = 24000L;
    private static final UUID HARNESS_ARMOR = UUID.fromString("2f0a6c9e-3b7d-4e51-8a1c-5d9e7f3b2a40");
    private static final UUID HARNESS_HEALTH = UUID.fromString("7c3e1a5b-9d2f-4b68-a4e0-1f6b8c2d9e53");
    private static final UUID HARNESS_KNOCK = UUID.fromString("b5d9e2a7-4c1f-4e83-9a6b-2e7f1c3d8a64");
    /** The seigle fields the Picore-lunes have pecked at: chunk -> next allowed time (1 200 ticks between two). */
    private static final Map<Long, Long> FIELD_NEXT = new HashMap<>();

    private RegolithGoods() {
    }

    static boolean is(BehemoonCreature m, String id) {
        return m.baseSpecies().id.equals(id);
    }

    // ================================================================ Sautefaille

    public static boolean fodder(ItemStack s) {
        return s.is(RegolithFarm.FOURRAGE.get());
    }

    public static boolean tempting(BehemoonCreature m, Player p) {
        return is(m, "sautefaille_du_croissant") && p != null && !p.isSpectator() && (fodder(p.getMainHandItem()) || fodder(p.getOffhandItem()));
    }

    public static InteractionResult feedSautefaille(BehemoonCreature m, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!is(m, "sautefaille_du_croissant") || !fodder(stack) || m.getTarget() != null) {
            return null;
        }
        long now = m.level().getGameTime();
        boolean young = m.baby();
        if (!young && (now < m.breedCooldownUntil || now <= m.loveUntil)) {
            return null;
        }
        if (m.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        m.lastFeed = now;
        m.habituation = Math.min(5, m.habituation + 1);
        m.setPersistenceRequired(); // a fed animal is kept: never thinned out nor despawned
        ServerLevel level = (ServerLevel) m.level();
        if (!m.busy() && !m.fleeing && m.species().has("broute")) {
            m.getNavigation().stop();
            m.perform(0, m.yawTo(player.position()), "broute");
        }
        if (young) {
            long left = Math.max(0L, GROW_TICKS - (now - m.bornAt));
            m.bornAt -= left / 10;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() * 0.8, m.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
        } else {
            m.loveUntil = now + 600;
            m.partner = null;
            m.pairSince = 0L;
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
        }
        return InteractionResult.CONSUME;
    }

    /** Every 10 ticks, for a Sautefaille: growth of the young and following an adult; love and births of the adults. */
    public static void tickSautefaille(BehemoonCreature m) {
        ServerLevel level = (ServerLevel) m.level();
        long now = level.getGameTime();
        if (m.baby()) {
            float g = (float) Math.min(1.0, (now - m.bornAt) / (double) GROW_TICKS);
            if (Math.abs(g - m.growth()) > 0.02F || g >= 1.0F) {
                if (g >= 1.0F) {
                    // grown: the adult's body, if it fits
                    float w = m.species().width, h = m.species().height;
                    if (level.noCollision(m, m.getBoundingBox().inflate((w - m.getBbWidth()) / 2.0, 0, (w - m.getBbWidth()) / 2.0).expandTowards(0, h - m.getBbHeight(), 0))) {
                        m.setBaby(false);
                        m.setGrowth(0.0F);
                    }
                } else {
                    // a bigger body: only if it fits where it stands (on a ledge it waits)
                    float k = 0.52F + 0.48F * g, w = m.species().width * k, h = m.species().height * k;
                    if (level.noCollision(m, m.getBoundingBox().inflate((w - m.getBbWidth()) / 2.0, 0, (w - m.getBbWidth()) / 2.0).expandTowards(0, h - m.getBbHeight(), 0))) {
                        m.setGrowth(g);
                    }
                }
            }
            // it follows an adult
            if (!m.fleeing && !m.busy() && m.getNavigation().isDone()) {
                BehemoonCreature adult = null;
                double bd = Double.MAX_VALUE;
                for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(16.0),
                        o -> o != m && is(o, "sautefaille_du_croissant") && !o.baby() && o.isAlive())) {
                    double d = o.distanceToSqr(m);
                    if (d < bd) {
                        bd = d;
                        adult = o;
                    }
                }
                if (adult != null && bd > 16.0) {
                    m.getNavigation().moveTo(adult, m.walkModifier() * 1.3);
                }
            }
            return;
        }
        boolean inLove = now <= m.loveUntil;
        if (inLove && Math.floorMod(now - m.getId(), 20L) < 10 && now % 20 < 10 && level.random.nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 1, 0.3, 0.2, 0.3, 0.0);
        }
        if (m.partner == null) {
            if (!inLove) {
                return;
            }
            BehemoonCreature best = null;
            double bd = Double.MAX_VALUE;
            for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(8.0),
                    o -> o != m && is(o, "sautefaille_du_croissant") && !o.baby() && o.partner == null && now <= o.loveUntil && o.isAlive())) {
                double d = o.distanceToSqr(m);
                if (d < bd) {
                    bd = d;
                    best = o;
                }
            }
            if (best != null) {
                m.partner = best.getUUID();
                best.partner = m.getUUID();
                m.pairSince = 0L;
                best.pairSince = 0L;
            }
            return;
        }
        BehemoonCreature o = level.getEntity(m.partner) instanceof BehemoonCreature c && c.isAlive() ? c : null;
        if (o == null || !m.getUUID().equals(o.partner) || now > m.loveUntil || now > o.loveUntil) {
            m.partner = null;
            m.pairSince = 0L;
            return;
        }
        if (m.distanceTo(o) > 3.0) {
            m.pairSince = 0L; // RegolithBrain.LoveGoal brings them together
            return;
        }
        if (m.pairSince == 0L) {
            m.pairSince = now;
        }
        // the one with the smaller id brings the young, after 3 s side by side: the pair gives one young only
        if (m.getId() > o.getId() || now - m.pairSince < 60) {
            return;
        }
        BlockPos spot = safeSpot(level, m.position().add(o.position()).scale(0.5));
        if (spot == null) {
            return;
        }
        BehemoonCreature young = (BehemoonCreature) m.getType().create(level);
        if (young == null) {
            return;
        }
        young.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, m.getYRot(), 0.0F);
        young.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.BREEDING, null, null);
        young.setBaby(true);
        young.setGrowth(0.0F);
        young.bornAt = now;
        young.setPersistenceRequired();
        level.addFreshEntity(young);
        level.sendParticles(ParticleTypes.HEART, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 7, 0.5, 0.4, 0.5, 0.0);
        if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)) {
            level.addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(level, m.getX(), m.getY(), m.getZ(), m.getRandom().nextInt(7) + 1));
        }
        for (BehemoonCreature p : new BehemoonCreature[]{m, o}) {
            p.partner = null;
            p.pairSince = 0L;
            p.loveUntil = 0L;
            p.breedCooldownUntil = now + 6000L;
        }
    }

    /** A dry, stable spot for the young (on a terrace, not over the void or in the water). */
    private static BlockPos safeSpot(ServerLevel level, Vec3 mid) {
        BlockPos c = BlockPos.containing(mid);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, -1, -2), c.offset(2, 1, 2))) {
            if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                    && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && level.getFluidState(p).isEmpty() && level.getFluidState(p.below()).isEmpty()) {
                return p.immutable();
            }
        }
        return null;
    }

    public static void sautefailleDrops(BehemoonCreature m, int looting) {
        if (m.baby()) {
            return;
        }
        m.spawnAtLocation(new ItemStack(m.isOnFire() ? RegolithFarm.SAUTEFAILLE_CUIT.get() : RegolithFarm.SAUTEFAILLE_CRU.get(),
                1 + m.getRandom().nextInt(3) + Math.min(2, m.getRandom().nextInt(looting + 1))));
        int hide = m.getRandom().nextInt(2) + Math.min(1, m.getRandom().nextInt(looting + 1));
        if (hide > 0) {
            m.spawnAtLocation(new ItemStack(RegolithFarm.PEAU.get(), hide));
        }
    }

    // ================================================================ Loup des iles

    /** Raw fish: the Croissant's, the Vale's and the Overworld's. */
    public static boolean rawFish(ItemStack s) {
        return s.is(RegolithFarm.RAW_FISH) || s.is(Items.COD) || s.is(Items.SALMON) || s.is(Items.TROPICAL_FISH)
                || s.is(dev.behemothmoon.registry.ValeFarm.POISSON_JADE_CRU.get()) || s.is(dev.behemothmoon.registry.ValeFarm.DEUX_RAMES_CRU.get())
                || s.is(dev.behemothmoon.registry.ValeFarm.GOUJON_CRU.get()) || s.is(dev.behemothmoon.registry.ValeFarm.TRUITE_CRU.get())
                || s.is(dev.behemothmoon.registry.ValeFarm.ANGUILLE_CRU.get());
    }

    public static InteractionResult wolfInteract(BehemoonCreature m, Player player, InteractionHand hand) {
        if (!is(m, "loup_des_iles")) {
            return null;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean client = m.level().isClientSide;
        if (m.owner == null) {
            // v2.24.0 (Alexandre: fish given, nothing happened) - crouching is no longer needed, only a wolf that is not
            // after you; an angry one turns the fish down and says so
            if (!rawFish(held)) {
                return null;
            }
            if (m.getTarget() == player || m.hunting == player) {
                if (!client) {
                    player.displayClientMessage(Component.translatable("behemothmoon.wolf.angry").withStyle(s -> s.withColor(0xC9A0FF)), true);
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (client) {
                return InteractionResult.SUCCESS;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            ServerLevel level = (ServerLevel) m.level();
            if (m.getRandom().nextInt(3) == 0) {
                m.owner = player.getUUID();
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    dev.behemothmoon.advancement.ModTriggers.award(sp, "apprivoise_loup"); // v2.34.0
                }
                m.sitting = false;
                m.setTarget(null);
                m.hunting = null;
                m.setPersistenceRequired();
                level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 7, 0.4, 0.3, 0.4, 0.0);
                player.displayClientMessage(Component.translatable("behemothmoon.wolf.tamed").withStyle(s -> s.withColor(0xC9A0FF)), true);
            } else {
                level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 7, 0.4, 0.3, 0.4, 0.0);
            }
            return InteractionResult.CONSUME;
        }
        if (!player.getUUID().equals(m.owner)) {
            return null;
        }
        if (client) {
            return InteractionResult.SUCCESS;
        }
        long now = m.level().getGameTime();
        if (held.is(Items.BRUSH)) {
            if (now < m.brushNext) {
                player.displayClientMessage(Component.translatable("behemothmoon.wolf.brushed"), true);
            } else {
                m.brushNext = now + 6000L;
                m.spawnAtLocation(new ItemStack(RegolithFarm.DUVET.get()));
                held.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
                m.level().playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (held.is(Items.SHEARS) && m.harnessed) {
            harness(m, false);
            m.spawnAtLocation(new ItemStack(RegolithFarm.HARNAIS.get()));
            m.level().playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.CONSUME;
        }
        if (rawFish(held) && m.getHealth() < m.getMaxHealth()) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            m.heal(8.0F);
            ((ServerLevel) m.level()).sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            m.sitting = !m.sitting;
            m.getNavigation().stop();
            m.setTarget(null);
            player.displayClientMessage(Component.translatable(m.sitting ? "behemothmoon.wolf.sit" : "behemothmoon.wolf.follow"), true);
            return InteractionResult.CONSUME;
        }
        return null;
    }

    public static void harness(BehemoonCreature w, boolean on) {
        w.harnessed = on;
        var armor = w.getAttribute(Attributes.ARMOR);
        var health = w.getAttribute(Attributes.MAX_HEALTH);
        var knock = w.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (armor == null || health == null || knock == null) {
            return;
        }
        armor.removeModifier(HARNESS_ARMOR);
        health.removeModifier(HARNESS_HEALTH);
        knock.removeModifier(HARNESS_KNOCK);
        if (on) {
            armor.addPermanentModifier(new AttributeModifier(HARNESS_ARMOR, "Harnais du Croissant", 6.0, AttributeModifier.Operation.ADDITION));
            health.addPermanentModifier(new AttributeModifier(HARNESS_HEALTH, "Harnais du Croissant", 0.2, AttributeModifier.Operation.MULTIPLY_TOTAL));
            knock.addPermanentModifier(new AttributeModifier(HARNESS_KNOCK, "Harnais du Croissant", 0.33, AttributeModifier.Operation.ADDITION));
        }
        if (w.getHealth() > w.getMaxHealth()) {
            w.setHealth(w.getMaxHealth());
        }
    }

    /** A master struck, or striking: his tamed wolves within 24 blocks take on the other one. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        if (victim instanceof Player master && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != master) {
            defend(master, attacker);
        } else if (event.getSource().getEntity() instanceof Player master && victim != master
                && !(victim instanceof BehemoonCreature w && master.getUUID().equals(w.owner))) {
            defend(master, victim);
        }
    }

    private static void defend(Player master, LivingEntity other) {
        if (other instanceof BehemoonCreature w2 && master.getUUID().equals(w2.owner)) {
            return;
        }
        for (BehemoonCreature w : master.level().getEntitiesOfClass(BehemoonCreature.class, master.getBoundingBox().inflate(24.0),
                e -> e.isAlive() && master.getUUID().equals(e.owner) && !e.sitting && !dev.behemothmoon.creature.RoyalGuard.is(e))) { // (a golem has its own foes: it went for the villager its builder struck)
            w.setTarget(other);
        }
    }

    // ================================================================ moults and deaths

    /** Every 20 ticks for the Regolithe's moulting creatures. */
    public static void moult(BehemoonCreature m) {
        String id = m.baseSpecies().id;
        long period;
        net.minecraft.world.item.Item item;
        switch (id) {
            case "voilier_des_brisants" -> {
                period = 7200L;
                item = RegolithFarm.MEMBRANE_VOILE.get();
            }
            case "retourne_galet" -> {
                period = 9600L;
                item = RegolithFarm.ECLAT.get();
            }
            case "meduse_lanterne" -> {
                period = 9600L;
                item = RegolithFarm.VOILE_NACRE.get();
            }
            case "fendecume" -> {
                period = 12000L;
                item = RegolithFarm.MEMBRANE_FENDECUME.get();
            }
            default -> {
                return;
            }
        }
        ServerLevel level = (ServerLevel) m.level();
        long now = level.getGameTime();
        if (m.mueNext == 0L) {
            m.mueNext = now + period / 4 + m.getRandom().nextInt((int) period);
            return;
        }
        if (now < m.mueNext || m.getTarget() != null || m.fleeing || now - m.lastAlarm < 600) {
            return;
        }
        boolean place = switch (id) {
            // the reef moult: near a coral
            case "voilier_des_brisants" -> near(level, m.blockPosition(), 6, st -> st.is(RegolithFarm.REEFS));
            // on its shore, out of the water
            case "retourne_galet" -> m.onGround() && !m.isInWater();
            // near its refuge
            case "fendecume" -> m.home == null || m.position().distanceTo(Vec3.atCenterOf(m.home)) < 10.0;
            default -> true;
        };
        if (!place) {
            return;
        }
        m.mueNext = now + period;
        m.spawnAtLocation(new ItemStack(item));
        level.sendParticles(ParticleTypes.BUBBLE, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 6, 0.3, 0.2, 0.3, 0.02);
    }

    private static boolean near(ServerLevel level, BlockPos at, int r, java.util.function.Predicate<BlockState> test) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) {
            if (test.test(level.getBlockState(p))) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof BehemoonCreature m) || m.level().isClientSide) {
            return;
        }
        int looting = event.getSource().getEntity() instanceof LivingEntity killer
                ? net.minecraft.world.item.enchantment.EnchantmentHelper.getMobLooting(killer) : 0;
        switch (m.baseSpecies().id) {
            case "kraken_des_profondeurs" -> m.spawnAtLocation(new ItemStack(RegolithFarm.TENDON.get(), 1 + Math.min(1, m.getRandom().nextInt(looting + 1))));
            case "sautefaille_du_croissant" -> sautefailleDrops(m, looting);
            default -> {
            }
        }
    }

    // ================================================================ the Picore-lune's food

    /**
     * The nearest filled Mangeoire (v2.24.0: within 24 blocks - Alexandre: a filled feeder drew no bird; it flies there),
     * else a ripe Seigle within 8 blocks not pecked lately; null if none.
     */
    public static BlockPos food(BehemoonCreature m) {
        ServerLevel level = (ServerLevel) m.level();
        BlockPos at = m.blockPosition();
        var feeder = level.getPoiManager().findClosest(h -> h.is(RegolithFarm.MANGEOIRE_POI_KEY), p -> {
            BlockState st = level.getBlockState(p);
            return st.getBlock() instanceof MangeoireBlock && st.getValue(MangeoireBlock.GRAINS) > 0 && level.getBlockState(p.above()).isAir();
        }, at, 24, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
        if (feeder.isPresent()) {
            return feeder.get();
        }
        BlockPos best = null, ear = null;
        double bd = Double.MAX_VALUE, be = Double.MAX_VALUE;
        long now = level.getGameTime();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, -6, -8), at.offset(8, 4, 8))) {
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof MangeoireBlock && st.getValue(MangeoireBlock.GRAINS) > 0 && level.getBlockState(p.above()).isAir()) {
                double d = p.distSqr(at);
                if (d < bd) {
                    bd = d;
                    best = p.immutable();
                }
            } else if (best == null && st.is(RegolithFarm.SEIGLE_CULTURE.get()) && st.getValue(net.minecraft.world.level.block.CropBlock.AGE) == 7
                    && now >= FIELD_NEXT.getOrDefault(new net.minecraft.world.level.ChunkPos(p).toLong(), 0L)) {
                double d = p.distSqr(at);
                if (d < be) {
                    be = d;
                    ear = p.immutable();
                }
            }
        }
        return best != null ? best : ear;
    }

    /**
     * The first touch of the beak (27 % of picore): the block is checked again at that instant; a Mangeoire loses a seed
     * (and maybe a feather falls), a ripe ear goes back from age 7 to 6 and the field rests 1 200 ticks.
     */
    public static boolean peck(BehemoonCreature m, BlockPos pos) {
        ServerLevel level = (ServerLevel) m.level();
        BlockState st = level.getBlockState(pos);
        long now = level.getGameTime();
        if (st.getBlock() instanceof MangeoireBlock) {
            if (!MangeoireBlock.peck(level, pos)) {
                return false;
            }
            // a feather at the feeder, once the bird's delay (7 200 ticks, counted from its first meal) is over
            if (m.goodsNext[0] == 0L) {
                m.goodsNext[0] = now + 1200L + m.getRandom().nextInt(2400);
            } else if (now >= m.goodsNext[0]) {
                m.goodsNext[0] = now + 7200L;
                net.minecraft.world.entity.item.ItemEntity feather = new net.minecraft.world.entity.item.ItemEntity(level,
                        pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, new ItemStack(RegolithFarm.PLUME.get()));
                feather.setDeltaMovement(0.0, 0.05, 0.0);
                level.addFreshEntity(feather);
            }
            return true;
        }
        if (st.is(RegolithFarm.SEIGLE_CULTURE.get()) && st.getValue(net.minecraft.world.level.block.CropBlock.AGE) == 7) {
            long key = new net.minecraft.world.level.ChunkPos(pos).toLong();
            if (now < FIELD_NEXT.getOrDefault(key, 0L)) {
                return false;
            }
            FIELD_NEXT.put(key, now + 1200L);
            level.setBlock(pos, st.setValue(net.minecraft.world.level.block.CropBlock.AGE, 6), 3);
            if (FIELD_NEXT.size() > 512) {
                FIELD_NEXT.clear();
            }
            return true;
        }
        return false;
    }

    // ================================================================ seeds, sails, divers

    /** A travelling explorer of the Croissant gives a first sachet of seeds and a prunellier cutting, once a player. */
    public static void seedsGift(net.minecraft.world.entity.Entity explorer, ServerPlayer player) {
        var tag = explorer.getPersistentData();
        String key = "behemothmoon_seeds_" + player.getUUID();
        if (tag.getBoolean(key)) {
            return;
        }
        tag.putBoolean(key, true);
        ItemStack seeds = new ItemStack(RegolithFarm.GRAINES_SEIGLE.get(), 4);
        ItemStack cutting = new ItemStack(RegolithFarm.BOUTURE_PRUNELLIER.get(), 2);
        if (!player.getInventory().add(seeds)) {
            player.drop(seeds, false);
        }
        if (!player.getInventory().add(cutting)) {
            player.drop(cutting, false);
        }
        player.displayClientMessage(Component.translatable("behemothmoon.traveller.seeds").withStyle(s -> s.withColor(0xC9A0FF).withItalic(true)), false);
    }

    /** The Voile de traversee on a boat of crescent wood; shears crouching take it back. */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof MoonBoat boat)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        if (held.is(RegolithFarm.VOILE.get())) {
            if (boat.wood() != 1 || boat.hasSail()) {
                if (!event.getLevel().isClientSide) {
                    player.displayClientMessage(Component.translatable(boat.hasSail() ? "behemothmoon.sail.already" : "behemothmoon.sail.crescent"), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (!event.getLevel().isClientSide) {
                boat.setSail(true);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                event.getLevel().playSound(null, boat.getX(), boat.getY(), boat.getZ(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        } else if (held.is(Items.SHEARS) && player.isShiftKeyDown() && boat.hasSail()) {
            if (!event.getLevel().isClientSide) {
                boat.setSail(false);
                boat.spawnAtLocation(new ItemStack(RegolithFarm.VOILE.get()));
                event.getLevel().playSound(null, boat.getX(), boat.getY(), boat.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide) {
            RegolithItems.Grapple.pull(event.player);
        }
    }
}
