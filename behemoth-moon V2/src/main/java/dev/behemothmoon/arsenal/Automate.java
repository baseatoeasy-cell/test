package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.MoonSets;
import dev.behemothmoon.val.GolemDuVal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

/**
 * v2.48.0 - the selenite automaton (AutonomRobotic's fourth, in its own way): its head set on two selenite blocks, like the other automatons'. It
 * does not fight: it follows its master or keeps a place, and mends with a ray whatever is built - the Val's golem, iron golems, the automatons of
 * AutonomRobotic (tag behemothmoon:se_repare). Selenite gems are its charge; without them it still mends, slowly.
 */
public final class Automate extends PathfinderMob implements OwnableEntity {

    public static final TagKey<EntityType<?>> SE_REPARE = TagKey.create(Registries.ENTITY_TYPE, BehemothMoon.id("se_repare"));
    private static final EntityDataAccessor<Optional<UUID>> MAITRE = SynchedEntityData.defineId(Automate.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> GARDE = SynchedEntityData.defineId(Automate.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SOIGNE = SynchedEntityData.defineId(Automate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(Automate.class, EntityDataSerializers.INT);
    /** What one gem mends; how many it holds; what a pulse mends, charged or not (two pulses a second). */
    public static final int PAR_GEMME = 400, GEMMES = 64, IMPULSION = 15, LENTE = 2;
    public static final double LOIN = 24, PORTEE = 7;
    private BlockPos poste;
    private int rappel;

    public Automate(EntityType<? extends Automate> t, Level l) {
        super(t, l);
        setPersistenceRequired();
        setMaxUpStep(1.1F);
    }

    static AttributeSupplier.Builder attributs() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ARMOR, 14).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Attributs {
        @SubscribeEvent
        public static void creer(EntityAttributeCreationEvent e) {
            e.put(Arsenal.AUTOMATE.get(), attributs().build());
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MAITRE, Optional.empty());
        entityData.define(GARDE, false);
        entityData.define(SOIGNE, 0);
        entityData.define(CHARGE, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Reparer());
        goalSelector.addGoal(2, new Suivre());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ whose it is, what it holds

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return entityData.get(MAITRE).orElse(null);
    }

    public void maitre(@Nullable UUID u) {
        entityData.set(MAITRE, Optional.ofNullable(u));
    }

    public boolean garde() {
        return entityData.get(GARDE);
    }

    /** In hit points it can still mend. */
    public int charge() {
        return entityData.get(CHARGE);
    }

    public void charge(int n) {
        entityData.set(CHARGE, Math.max(0, Math.min(PAR_GEMME * GEMMES, n)));
    }

    /** What it is mending now, as the clients see it. */
    @Nullable
    public Entity soigne() {
        int i = entityData.get(SOIGNE);
        return i == 0 ? null : level().getEntity(i);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        if (getOwnerUUID() != null) {
            t.putUUID("Maitre", getOwnerUUID());
        }
        t.putBoolean("Garde", garde());
        t.putInt("Charge", charge());
        if (poste != null) {
            t.putLong("Poste", poste.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        maitre(t.hasUUID("Maitre") ? t.getUUID("Maitre") : null);
        entityData.set(GARDE, t.getBoolean("Garde"));
        charge(t.getInt("Charge"));
        poste = t.contains("Poste") ? BlockPos.of(t.getLong("Poste")) : null;
    }

    /** Something built, that is damaged and nobody's enemy. */
    public boolean repare(Entity x) {
        return x != this && x instanceof LivingEntity e && e.isAlive() && e.getHealth() < e.getMaxHealth() - 0.5F && construit(e);
    }

    public static boolean construit(LivingEntity e) {
        return e instanceof BehemoonCreature b && GolemDuVal.is(b) || e.getType().is(SE_REPARE) || e instanceof AbstractGolem && !(e instanceof Enemy);
    }

    // ------------------------------------------------------------------ what it does

    private final class Reparer extends Goal {
        private LivingEntity but;
        private int vu, chemin;

        Reparer() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private LivingEntity trouver() {
            LivingEntity best = null;
            double b = 0;
            Entity centre = garde() || getOwner() == null ? Automate.this : getOwner();
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(LOIN, 10, LOIN), Automate.this::repare)) {
                if (centre.level() == level() && e.distanceTo(centre) > LOIN + 8) {
                    continue; // (it does not leave its master for one that is far)
                }
                double k = (1 - e.getHealth() / e.getMaxHealth()) * 30 - distanceTo(e) * 0.5;
                if (best == null || k > b) {
                    best = e;
                    b = k;
                }
            }
            return best;
        }

        @Override
        public boolean canUse() {
            if (tickCount < vu) {
                return false;
            }
            vu = tickCount + 15;
            but = trouver();
            return but != null;
        }

        @Override
        public boolean canContinueToUse() {
            return but != null && repare(but) && but.level() == level() && distanceTo(but) < LOIN * 1.6;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            entityData.set(SOIGNE, 0);
            getNavigation().stop();
            if (but != null && but.isAlive() && but.getHealth() >= but.getMaxHealth() - 0.5F && getOwner() instanceof ServerPlayer p) {
                ModTriggers.award(p, "golem_repare");
            }
            but = null;
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(but, 30, 30);
            double d = distanceTo(but) - but.getBbWidth() / 2;
            boolean voit = d <= PORTEE && hasLineOfSight(but);
            if (voit && d < PORTEE - 2) {
                getNavigation().stop();
            } else if (--chemin <= 0) {
                chemin = 10;
                getNavigation().moveTo(but, 1.15);
            }
            int id = voit ? but.getId() : 0;
            if (entityData.get(SOIGNE) != id) {
                entityData.set(SOIGNE, id);
            }
            if (!voit || tickCount % 10 != 0 || !(level() instanceof ServerLevel w)) {
                return;
            }
            if (charge() <= 0 && tickCount >= rappel && getOwner() instanceof ServerPlayer p) {
                rappel = tickCount + 6000; // (it says so once in five minutes at most)
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.automate.manque").withStyle(ChatFormatting.YELLOW), false);
            }
            float avant = but.getHealth();
            but.heal(charge() > 0 ? Math.min(IMPULSION, charge()) : LENTE);
            if (charge() > 0) {
                charge(charge() - Math.max(1, Math.round(but.getHealth() - avant)));
            }
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, but.getX(), but.getY(0.6), but.getZ(), 3, but.getBbWidth() * 0.4, but.getBbHeight() * 0.25, but.getBbWidth() * 0.4, 0);
            if (tickCount % 20 == 0) {
                w.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.5F, 1.3F + 0.4F * (but.getHealth() / but.getMaxHealth()));
            }
        }
    }

    private final class Suivre extends Goal {
        private int chemin;

        Suivre() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (garde()) {
                return poste != null && distanceToSqr(poste.getCenter()) > 9;
            }
            return getOwner() != null && getOwner().level() == level() && !getOwner().isSpectator() && distanceToSqr(getOwner()) > 49;
        }

        @Override
        public boolean canContinueToUse() {
            return garde() ? poste != null && distanceToSqr(poste.getCenter()) > 2.5 && !getNavigation().isDone() : getOwner() != null && getOwner().level() == level() && distanceToSqr(getOwner()) > 12;
        }

        @Override
        public void start() {
            chemin = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--chemin > 0) {
                return;
            }
            chemin = 10;
            if (garde()) {
                getNavigation().moveTo(poste.getX() + 0.5, poste.getY(), poste.getZ() + 0.5, 1);
                return;
            }
            LivingEntity o = getOwner();
            getLookControl().setLookAt(o, 10, 30);
            if (distanceToSqr(o) > 24 * 24) {
                rejoindre(o);
            } else {
                getNavigation().moveTo(o, distanceToSqr(o) > 144 ? 1.35 : 1.1);
            }
        }
    }

    private void rejoindre(LivingEntity o) {
        for (int i = 0; i < 12; i++) {
            BlockPos q = o.blockPosition().offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            if (level().getBlockState(q.below()).isSolid() && level().noCollision(this, getBoundingBox().move(q.getX() + 0.5 - getX(), q.getY() - getY(), q.getZ() + 0.5 - getZ()))) {
                moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, getYRot(), getXRot());
                getNavigation().stop();
                return;
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 20 == 0 && getHealth() < getMaxHealth()) {
            heal(charge() > 0 ? 4 : 1);
        }
        if (level().isClientSide && random.nextInt(6) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 0.3, getY() + 0.12, getZ() + (random.nextDouble() - 0.5) * 0.3, 0, -0.03, 0);
        }
    }

    // ------------------------------------------------------------------ its master's hand

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand h) {
        if (h != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (getOwnerUUID() != null && !p.getUUID().equals(getOwnerUUID())) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (getOwnerUUID() == null) {
            maitre(p.getUUID());
        }
        ItemStack s = p.getItemInHand(h);
        if (s.is(MoonSets.SELENITE_GEM.get())) {
            int place = (PAR_GEMME * GEMMES - charge()) / PAR_GEMME, n = Math.min(place, s.getCount()); // (v2.49.0: all he holds, without sneaking)
            if (n > 0) {
                charge(charge() + n * PAR_GEMME);
                if (!p.getAbilities().instabuild) {
                    s.shrink(n);
                }
                level().playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.NEUTRAL, 1.0F, 1.2F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 10, 0.35, 0.5, 0.35, 0);
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.automate.recu", n, gemmes(), GEMMES).withStyle(ChatFormatting.GREEN), true);
            } else {
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.automate.plein", GEMMES).withStyle(ChatFormatting.YELLOW), true);
            }
        } else if (p.isSecondaryUseActive()) {
            etat(p);
        } else {
            boolean g = !garde();
            entityData.set(GARDE, g);
            poste = g ? blockPosition() : null;
            getNavigation().stop();
            level().playSound(null, blockPosition(), SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 0.8F, g ? 0.8F : 1.2F);
            var mot = Component.translatable("behemothmoon.arsenal.automate." + (g ? "garde" : "suit")).withStyle(ChatFormatting.AQUA);
            p.displayClientMessage(charge() > 0 ? mot : mot.append(Component.literal(" - ")).append(Component.translatable("behemothmoon.arsenal.automate.faim").withStyle(ChatFormatting.YELLOW)), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Whole gems left in it. */
    public int gemmes() {
        return (charge() + PAR_GEMME - 1) / PAR_GEMME;
    }

    /** What is read above it, under its name: what it holds, or what it wants. */
    public Component ligne() {
        return gemmes() == 0 ? Component.translatable("behemothmoon.arsenal.automate.faim").withStyle(ChatFormatting.YELLOW)
                : Component.translatable("behemothmoon.arsenal.automate.reste", gemmes(), GEMMES).withStyle(ChatFormatting.AQUA);
    }

    private void etat(Player p) {
        p.displayClientMessage(Component.translatable("behemothmoon.arsenal.automate.etat", gemmes(), GEMMES, Math.round(getHealth()), Math.round(getMaxHealth())).withStyle(ChatFormatting.AQUA), true);
    }

    @Override
    public boolean isAlliedTo(Entity x) {
        LivingEntity o = getOwner();
        return x == o || o != null && o.isAlliedTo(x) || super.isAlliedTo(x);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource s, int looting, boolean player) {
        spawnAtLocation(new ItemStack(Arsenal.objet("tete_selenienne")));
        int n = charge() / PAR_GEMME;
        if (n > 0) {
            spawnAtLocation(new ItemStack(MoonSets.SELENITE_GEM.get(), n));
        }
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected int calculateFallDamage(float d, float k) {
        return 0;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos p, BlockState s) {
        // (it floats)
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(Arsenal.objet("tete_selenienne"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    // ------------------------------------------------------------------ its head, and how it is built

    public static final class Tete extends HorizontalDirectionalBlock {
        private static final VoxelShape FORME = Block.box(2, 0, 2, 14, 10, 14);

        Tete(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return FORME;
        }
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
    public static final class Montage {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void pose(BlockEvent.EntityPlaceEvent e) {
            if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel w) || !(e.getEntity() instanceof ServerPlayer p) || !e.getPlacedBlock().is(Arsenal.TETE.get())) {
                return;
            }
            BlockPos at = e.getPos().immutable();
            // (once the head is really there: a claim or another mod may still refuse it)
            w.getServer().tell(new net.minecraft.server.TickTask(w.getServer().getTickCount(), () -> monter(w, at, p)));
        }

        public static Automate monter(ServerLevel w, BlockPos tete, ServerPlayer p) {
            BlockState s = w.getBlockState(tete);
            Block pierre = MoonSets.SELENITE_BLOCK.get();
            if (!s.is(Arsenal.TETE.get()) || !w.getBlockState(tete.below()).is(pierre) || !w.getBlockState(tete.below(2)).is(pierre)) {
                return null;
            }
            for (int i = 0; i < 3; i++) {
                BlockPos q = tete.below(i);
                w.levelEvent(2001, q, Block.getId(w.getBlockState(q)));
                w.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
            Automate a = new Automate(Arsenal.AUTOMATE.get(), w);
            BlockPos bas = tete.below(2);
            a.moveTo(bas.getX() + 0.5, bas.getY() + 0.05, bas.getZ() + 0.5, s.getValue(HorizontalDirectionalBlock.FACING).toYRot(), 0);
            a.yBodyRot = a.yHeadRot = a.getYRot();
            a.maitre(p.getUUID());
            w.addFreshEntity(a);
            w.playSound(null, bas, SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 1.0F, 1.5F);
            w.sendParticles(ParticleTypes.END_ROD, bas.getX() + 0.5, bas.getY() + 1, bas.getZ() + 0.5, 40, 0.4, 0.7, 0.4, 0.05);
            ModTriggers.award(p, "automate");
            p.displayClientMessage(Component.translatable("behemothmoon.arsenal.automate.ne").withStyle(ChatFormatting.AQUA), true);
            return a;
        }
    }
}
