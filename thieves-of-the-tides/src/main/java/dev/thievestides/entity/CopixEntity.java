package dev.thievestides.entity;

import dev.thievestides.Grudge;
import dev.thievestides.PirateStanding;
import dev.thievestides.Standing;
import dev.thievestides.ThievesTides;
import dev.thievestides.Tortuga;
import dev.thievestides.TortugaTrade;
import dev.thievestides.entity.ai.SaberAttackGoal;
import dev.thievestides.item.CaptainMedallionItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Copix L'exterminateur, right hand of the Lord of the Seas and master of Tortuga: he runs the island's trade. He lost
 * his left arm long ago and fights with his sword alone, dashes six blocks at his foes, and has four bottles of rum.
 * Killing him wipes the player's name among the pirates and makes him the Navy's hero; he is back some days later.
 */
public class CopixEntity extends PirateCaptainEntity implements Merchant {
    private static final double DASH_SPEED = 1.5;     // 4 ticks: six blocks
    private static final int DASH_TICKS = 4;
    @Nullable private Player tradingPlayer;
    @Nullable private MerchantOffers offers;
    @Nullable private BlockPos home;
    /** Where the residents and the traders of his island live: [pos, kind] pairs (kind 0 sailor, 1 gunner, 10+ trader). */
    private long[] spots = new long[0];
    private final Set<UUID> foes = new HashSet<>();
    private int dashCooldown = 60;
    private int dashTicks;
    private Vec3 dashDir = Vec3.ZERO;
    private boolean dashHit;
    private int chain;
    private boolean roared;
    @Nullable private UUID talkingTo;
    private int talkTicks;

    public CopixEntity(EntityType<? extends CopixEntity> type, Level level) {
        super(type, level);
        xpReward = 600;
        setPersistenceRequired();
        addTag(Tortuga.RESIDENT);
        bossEvent.setColor(BossEvent.BossBarColor.RED);
        bossEvent.setOverlay(BossEvent.BossBarOverlay.NOTCHED_20);
        bossEvent.setDarkenScreen(true);
    }

    public static AttributeSupplier.Builder createCopixAttributes() {
        return createAttributes()
                .add(Attributes.MAX_HEALTH, 420.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    /** At home in his lair, with the places of his people (worldgen, or back from the dead). */
    public void settle(BlockPos home, long[] spots) {
        this.home = home.immutable();
        this.spots = spots;
        setHome(home, 18);
    }

    @Override
    public int grudgeValue() {
        return 20;
    }

    @Override
    protected int variantCount() {
        return 1;
    }

    @Override
    protected int startingRum() {
        return 4;
    }

    @Override
    public boolean drinksWithWeaponHand() {
        return true;                                    // no left hand: the bottle goes in the sword hand
    }

    @Override
    public float getVoicePitch() {
        return 0.55F;
    }

    @Override
    public void setCaptainName(String name) {
        setCustomName(Component.translatable("entity.thieves_tides.copix").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    @Nullable
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, DifficultyInstance difficulty,
                                                                   MobSpawnType reason, @Nullable net.minecraft.world.entity.SpawnGroupData data,
                                                                   @Nullable CompoundTag tag) {
        var result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setCaptainName("Copix");
        return result;
    }

    @Override
    protected ItemStack medallion(String name) {
        ItemStack stack = CaptainMedallionItem.create("Copix", 0L);
        stack.getOrCreateTag().putBoolean("Grand", true);
        return stack;
    }

    @Override
    protected void registerAttackGoal() {
        // one arm, one sword: quick cuts, thrusts and a sweeping spin; the dash closes the distance (customServerAiStep)
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.35, 9, () -> dashTicks == 0, SLASH_R, THRUST, OVERHEAD, SLASH_L, SPIN, LUNGE));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, TortugaTrade.copixSaber());
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public void strike(int anim, LivingEntity target) {
        if (anim == SPIN) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.6, 1.0, 3.6),
                    x -> x != this && (x == getTarget() || x instanceof Player p && foes.contains(p.getUUID())))) {
                doHurtTarget(e);
                e.knockback(0.8, getX() - e.getX(), getZ() - e.getZ());
            }
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY(1.0), getZ(), 8, 1.6, 0.2, 1.6, 0.0);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.7F);
        } else {
            doHurtTarget(target);
            if (anim == LUNGE || anim == OVERHEAD) playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.75F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player p && !p.isCreative()) {
            foes.add(p.getUUID());
            callGuards(p);
        }
        return super.hurt(source, amount);
    }

    /** His guard falls on whoever attacks him. */
    private void callGuards(Player foe) {
        for (PirateEntity g : level().getEntitiesOfClass(PirateEntity.class, getBoundingBox().inflate(32.0, 12.0, 32.0),
                q -> q.isAlive() && q.getTags().contains(Tortuga.GUARD))) {
            if (g.getTarget() == null) g.setTarget(foe);
        }
    }

    // ------------------------------------------------------------------ the dash

    /** His throne on the dais of his hall (found near his home), where he sits when nothing calls him away. */
    @Nullable private BlockPos throne;
    private int throneSearch;

    private void toThrone() {
        if (isPassenger() || home == null) return;
        if (throne == null || !level().getBlockState(throne).is(dev.thievestides.ThievesTides.COPIX_THRONE.get())) {
            throne = null;
            if (--throneSearch > 0) return;
            throneSearch = 10;
            for (BlockPos p : BlockPos.betweenClosed(home.offset(-8, -3, -10), home.offset(8, 4, 10))) {
                if (level().getBlockState(p).is(dev.thievestides.ThievesTides.COPIX_THRONE.get())) {
                    throne = p.immutable();
                    break;
                }
            }
            if (throne == null) return;
        }
        // he walks up to the front of it (the throne itself is solid), then sits down; close to it and not getting any
        // closer (a step, a guard in the way), he just takes his seat
        Vec3 seat = Vec3.atBottomCenterOf(throne);
        net.minecraft.core.Direction face = level().getBlockState(throne).getValue(dev.thievestides.block.DecorBlock.FACING);
        Vec3 front = Vec3.atBottomCenterOf(throne.relative(face));
        double d = position().distanceTo(seat);
        double fx = getX() - front.x, fz = getZ() - front.z;
        boolean near = d < 2.6 || fx * fx + fz * fz < 1.6 * 1.6 && Math.abs(getY() - front.y) < 1.5;
        if (d < 10.0 && Math.abs(d - throneDist) < 0.1) throneStill++;
        else throneStill = 0;
        throneDist = d;
        if (near || throneStill >= 3) {
            getNavigation().stop();
            throneStill = 0;
            SeatEntity.sit(this, throne);
        } else if (d < 32.0) {
            getNavigation().moveTo(front.x, front.y, front.z, 0.9);
        }
    }

    private int throneStill;
    private double throneDist;

    /** For the game tests: what he is up to. */
    public String debugState() {
        StringBuilder b = new StringBuilder("pos " + position() + " ground " + onGround() + " speed "
                + getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) + " nav done " + getNavigation().isDone()
                + " to " + getNavigation().getTargetPos() + " throne " + throne + " d " + String.format("%.2f", throneDist) + " goals");
        goalSelector.getRunningGoals().forEach(g -> b.append(' ').append(g.getGoal().getClass().getSimpleName()));
        return b.toString();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target == null && tradingPlayer == null && dashTicks == 0 && tickCount % 10 == 7) toThrone();
        if (dashTicks > 0) {
            dashTicks--;
            move(MoverType.SELF, dashDir.scale(DASH_SPEED));
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 4, 0.3, 0.1, 0.3, 0.01);
                server.sendParticles(ParticleTypes.CRIT, getX(), getY(1.0), getZ(), 3, 0.4, 0.6, 0.4, 0.05);
            }
            if (!dashHit && target != null && target.isAlive() && distanceToSqr(target) < 3.2 * 3.2) {
                dashHit = true;
                target.hurt(damageSources().mobAttack(this), 10.0F);
                target.knockback(1.0, getX() - target.getX(), getZ() - target.getZ());
                playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.7F);
            }
            if (dashTicks == 0) setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (target == null || !target.isAlive() || crew().anim != 0 || !onGround()) return;
        boolean fury = getHealth() < getMaxHealth() * 0.5F;
        if (--dashCooldown > 0) return;
        double d = distanceTo(target);
        if (d < 2.5 || d > 14.0 || !getSensing().hasLineOfSight(target)) {
            dashCooldown = 6;
            return;
        }
        Vec3 dir = target.position().subtract(position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4) return;
        // close in, or now and then cut sideways past the target to come at it from the flank
        dashDir = dir.normalize();
        if (d < 5.0 && random.nextInt(3) == 0) dashDir = dashDir.yRot((random.nextBoolean() ? 1 : -1) * 1.1F);
        dashTicks = DASH_TICKS;
        dashHit = false;
        // a chain: a second dash right behind the first one, more often once he is wounded
        if (chain == 0 && random.nextInt(fury ? 2 : 3) == 0) {
            chain = 1;
            dashCooldown = 12;
        } else {
            chain = 0;
            dashCooldown = fury ? 22 + random.nextInt(16) : 30 + random.nextInt(21);
        }
        getNavigation().stop();
        getLookControl().setLookAt(target, 90.0F, 30.0F);
        setYRot((float) (Math.atan2(dashDir.z, dashDir.x) * 180.0 / Math.PI) - 90.0F);
        yBodyRot = getYRot();
        playAnim(LUNGE);
        playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.9F, 1.6F);
    }

    // ------------------------------------------------------------------ his people come back while he lives

    @Override
    public void aiStep() {
        super.aiStep();
        if (tradingPlayer != null) {
            getNavigation().stop();
            getLookControl().setLookAt(tradingPlayer);
        }
        if (!level().isClientSide && tickCount % 1200 == 600 && getTarget() == null && spots.length >= 2) repopulate((ServerLevel) level());
        if (!level().isClientSide && !roared && getTarget() != null && getHealth() < getMaxHealth() * 0.5F) {
            // wounded, he flies into a rage: faster, and his dashes come one after another
            roared = true;
            var speed = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(speed.getBaseValue() * 1.25);
            playSound(SoundEvents.RAVAGER_ROAR, 1.6F, 0.8F);
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY(1.1), getZ(), 8, 0.6, 0.4, 0.6, 0.0);
            if (getTarget() instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("talk.thieves_tides.say", getDisplayName(),
                        Component.translatable("talk.thieves_tides.copix.fury")).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            }
        }
        // talking with someone: he stays by him and looks at him
        if (!level().isClientSide && talkingTo != null) {
            Player p = level().getPlayerByUUID(talkingTo);
            if (p == null || !p.isAlive() || p.distanceToSqr(this) > 9 * 9 || ++talkTicks > 2400 || getTarget() != null) {
                talkingTo = null;
            } else {
                getNavigation().stop();
                getLookControl().setLookAt(p, 30.0F, 30.0F);
                float to = (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                yBodyRot = Mth.approachDegrees(yBodyRot, to, 12.0F);
                setYRot(yBodyRot);
            }
        }
    }

    private void repopulate(ServerLevel level) {
        int residents = level.getEntitiesOfClass(PirateEntity.class, getBoundingBox().inflate(110.0, 60.0, 110.0),
                p -> p.getTags().contains(Tortuga.RESIDENT) && !(p instanceof TortugaTraderEntity) && p != this).size();
        int wanted = 0;
        java.util.List<Long> seats = new java.util.ArrayList<>();
        for (int i = 1; i < spots.length; i += 2) {
            if (spots[i] < 9 && spots[i] != 6 && spots[i] != 7) wanted++;
            if (spots[i] == 8 || spots[i] == 9) seats.add(spots[i - 1]);
        }
        for (int i = 0; i + 1 < spots.length; i += 2) {
            int kind = (int) spots[i + 1];
            if (kind != 6 && kind != 7) continue;
            BlockPos at = BlockPos.of(spots[i]);
            if (!level.isLoaded(at) || level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 12.0, false) != null) continue;
            if (!level.getEntitiesOfClass(PirateEntity.class, new net.minecraft.world.phys.AABB(at).inflate(6.0, 3.0, 6.0),
                    q -> q.getTags().contains(Tortuga.GUARD) && q.isAlive() && (q instanceof PirateGunnerEntity) == (kind == 7)).isEmpty()) continue;
            Mob m = (kind == 7 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get()).create(level);
            if (!(m instanceof PirateEntity g)) continue;
            g.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
            g.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
            g.addTag(Tortuga.RESIDENT);
            g.addTag(Tortuga.GUARD);
            g.setHome(at, 3);
            level.addFreshEntity(g);
        }
        int tries = 3;
        for (int i = 0; i < spots.length && tries > 0; i += 2) {
            int k = (int) ((i / 2 + tickCount / 1200) % (spots.length / 2)) * 2;
            BlockPos at = BlockPos.of(spots[k]);
            int kind = (int) spots[k + 1];
            if (kind == 9 || kind == 6 || kind == 7) continue;
            if (!level.isLoaded(at) || level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 20.0, false) != null) continue;
            if (kind >= 10) {
                if (!level.getEntitiesOfClass(TortugaTraderEntity.class, new net.minecraft.world.phys.AABB(at).inflate(1.5)).isEmpty()) continue;
                TortugaTraderEntity t = ThievesTides.TORTUGA_TRADER.get().create(level);
                if (t == null) continue;
                t.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                t.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
                t.setKind(TortugaTrade.KINDS[Math.min(TortugaTrade.KINDS.length - 2, kind - 10)]);
                t.setHome(at, 1);
                level.addFreshEntity(t);
                tries--;
            } else if (residents < wanted) {
                if (kind >= 3 && kind <= 5 && !level.getEntitiesOfClass(PirateEntity.class, new net.minecraft.world.phys.AABB(at).inflate(1.5), q -> q.role() != 0).isEmpty()) continue;
                Mob m = (kind == 1 || kind == 2 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get()).create(level);
                if (!(m instanceof PirateEntity p)) continue;
                p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                p.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
                p.addTag(Tortuga.RESIDENT);
                if (kind == 2) p.addTag(Tortuga.WATCH);
                p.setHome(at, kind == 2 ? 2 : kind == 8 ? 4 : kind >= 3 ? 0 : 10);
                if (kind >= 3 && kind <= 5) p.setRole(kind - 2, p.getYRot());
                if (kind == 8) p.setNightSeat(at, true);
                else if (kind == 0 && !seats.isEmpty()) p.setNightSeat(BlockPos.of(seats.get(random.nextInt(seats.size()))), false);
                p.setPersistenceRequired();
                level.addFreshEntity(p);
                residents++;
                tries--;
            }
        }
    }

    // ------------------------------------------------------------------ his death

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        if (source.getEntity() instanceof Player p) foes.add(p.getUUID());
        for (UUID id : foes) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;
            // the Brethren forget the name of whoever killed their master's right hand; the Navy honours him
            PirateStanding.set(p, 0);
            Standing.set(p, Standing.MAX);
            Grudge.award(p, "copix_slain");
            var data = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            data.putBoolean("TidesSeaLordAwake", true);
            p.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(this) < 200 * 200) {
                p.sendSystemMessage(Component.translatable("message.thieves_tides.copix.slain").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                p.sendSystemMessage(Component.translatable("message.thieves_tides.copix.sea_lord").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            }
        }
        level.playSound(null, blockPosition(), SoundEvents.WITHER_DEATH, net.minecraft.sounds.SoundSource.HOSTILE, 1.2F, 0.6F);
        Tortuga.copixDied(level, home != null ? home : blockPosition(), spots);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean hitByPlayer) {
        super.dropCustomDeathLoot(source, looting, hitByPlayer);
        if (hitByPlayer) spawnAtLocation(TortugaTrade.copixSaber());
    }

    // ------------------------------------------------------------------ talk and trade

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || getTarget() == player || foes.contains(player.getUUID())) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            getNavigation().stop();
            getLookControl().setLookAt(sp);
            playSound(SoundEvents.VILLAGER_AMBIENT, 1.0F, 0.55F);
            talkingTo = sp.getUUID();
            talkTicks = 0;
            dev.thievestides.net.TidesNetwork.sendCopix(sp, this, 0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** He only fights those who struck him, or who called him out. */
    @Override
    protected boolean wantsToAttack(LivingEntity e) {
        return e instanceof Player p && !p.isCreative() && !p.isSpectator() && foes.contains(p.getUUID());
    }

    /** A choice made on his screen. */
    public void answer(ServerPlayer player, int action, int arg) {
        if (foes.contains(player.getUUID())) return;
        switch (action) {
            case dev.thievestides.net.TidesNetwork.COPIX_TRADE -> {
                if (PirateStanding.friend(player)) {
                    TortugaTrade.open(player, this, "copix", Component.translatable("gui.thieves_tides.copix_shop"), getDisplayName());
                } else {
                    player.sendSystemMessage(Component.translatable("talk.thieves_tides.say", getDisplayName(),
                            Component.translatable("talk.thieves_tides.copix.stranger")).withStyle(ChatFormatting.GOLD));
                }
            }
            case dev.thievestides.net.TidesNetwork.COPIX_TAKE -> {
                dev.thievestides.CopixJobs.take(player, arg);
                dev.thievestides.net.TidesNetwork.sendCopix(player, this, 2);
            }
            case dev.thievestides.net.TidesNetwork.COPIX_CLAIM -> {
                dev.thievestides.CopixJobs.claim(player, arg);
                dev.thievestides.net.TidesNetwork.sendCopix(player, this, 2);
            }
            case dev.thievestides.net.TidesNetwork.COPIX_DROP -> {
                dev.thievestides.CopixJobs.drop(player, arg);
                dev.thievestides.net.TidesNetwork.sendCopix(player, this, 2);
            }
            case dev.thievestides.net.TidesNetwork.COPIX_CLOSE -> {
                if (player.getUUID().equals(talkingTo)) talkingTo = null;
            }
            case dev.thievestides.net.TidesNetwork.COPIX_CHALLENGE -> {
                if (player.isCreative() || player.isSpectator()) return;
                foes.add(player.getUUID());
                setTarget(player);
                callGuards(player);
                player.sendSystemMessage(Component.translatable("talk.thieves_tides.say", getDisplayName(),
                        Component.translatable("talk.thieves_tides.copix.challenged")).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                playSound(SoundEvents.RAVAGER_ROAR, 1.4F, 1.0F);
                dashCooldown = 15;
            }
            default -> {
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) offers = new MerchantOffers();
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 0.6F);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.EXPERIENCE_ORB_PICKUP;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("Lair", home.asLong());
        tag.putLongArray("Spots", spots);
        ListTag list = new ListTag();
        for (UUID id : foes) list.add(StringTag.valueOf(id.toString()));
        tag.put("Foes", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Lair")) home = BlockPos.of(tag.getLong("Lair"));
        spots = tag.getLongArray("Spots");
        ListTag list = tag.getList("Foes", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            try {
                foes.add(UUID.fromString(list.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
