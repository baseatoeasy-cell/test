package dev.behemothmoon.legion;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * v2.36.0 - the deck ballista works (Alexandre, 22/12: "elle doit tirer de vraies flèches, réaliste ; les petits soldats de la
 * Légion et les joueurs peuvent l'utiliser, même dans leur base"). One mans it with a right-click and stands behind it; it
 * follows the eyes, 80 degrees to each side; the attack key looses a bolt, one arrow of the inventory each; the winch then
 * takes two seconds to draw it again. A Legion's line soldier who sees a foe afar runs to a free one and shoots with it.
 */
public final class Baliste {
    public static final int RELOAD = 40;
    public static final float SIDE = 80.0F, DOWN = 22.0F, UP = 50.0F;
    /** Height of the stock's axis over the block's floor; where the bolt leaves, ahead of it. */
    public static final double AXIS = 1.31, MUZZLE = 1.45, BEHIND = 1.72;
    private static final float DAMAGE = 10.0F, SPEED = 4.2F;

    private Baliste() {
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Feu.class, (m, b) -> { }, b -> new Feu(), Feu::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** The gunner's attack key. */
    public record Feu() {
        static void handle(Feu m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null && p.getVehicle() instanceof Poste s && s.affut() != null) {
                    s.affut().fire(p);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static Vec3 look(float yaw, float pitch) {
        return Vec3.directionFromRotation(pitch, yaw);
    }

    // ------------------------------------------------------------------ the engine

    public static final class Affut extends BlockEntity {
        private static final Map<Level, Set<BlockPos>> ALL = new WeakHashMap<>();
        /** Where it points at rest (degrees from its facing, and pitch), its last shot, who serves it. */
        public float yaw, pitch;
        public long shot = -1000;
        public int servant = -1;
        private int heard;

        public Affut(BlockPos p, BlockState s) {
            super(ModBlocks.BALISTE.get(), p, s);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && !level.isClientSide) {
                ALL.computeIfAbsent(level, l -> ConcurrentHashMap.newKeySet()).add(worldPosition);
            }
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            if (level != null && ALL.containsKey(level)) {
                ALL.get(level).remove(worldPosition);
            }
        }

        public float facing() {
            return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        }

        public LivingEntity gunner() {
            return level != null && servant >= 0 && level.getEntity(servant) instanceof LivingEntity e && e.isAlive()
                    && e.distanceToSqr(Vec3.atBottomCenterOf(worldPosition)) < 16 ? e : null;
        }

        /** Degrees from its facing, within what the mount allows. */
        public float side(float worldYaw) {
            return Mth.clamp(Mth.wrapDegrees(worldYaw - facing()), -SIDE, SIDE);
        }

        public float yawNow(float partial) {
            LivingEntity g = gunner();
            return g == null ? yaw : side(g.getViewYRot(partial));
        }

        public float pitchNow(float partial) {
            LivingEntity g = gunner();
            return g == null ? pitch : Mth.clamp(g.getViewXRot(partial), -UP, DOWN);
        }

        /** 0 just loosed, 1 drawn and ready. */
        public float drawn(float partial) {
            return level == null ? 1 : Mth.clamp((level.getGameTime() - shot + partial - 6) / (RELOAD - 6.0F), 0, 1);
        }

        public boolean ready() {
            return level != null && level.getGameTime() - shot >= RELOAD;
        }

        public Vec3 stand(float side) {
            Vec3 d = look(facing() + side, 0);
            return Vec3.atBottomCenterOf(worldPosition).subtract(d.scale(BEHIND));
        }

        void serve(LivingEntity by) {
            servant = by == null ? -1 : by.getId();
            sync();
        }

        void rest(float side, float p) {
            yaw = side;
            pitch = p;
            servant = -1;
            sync();
        }

        private void sync() {
            setChanged();
            if (level instanceof ServerLevel w) {
                w.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }

        /** The winch's voice, while it is drawn again. */
        void tick(ServerLevel w) {
            long t = w.getGameTime() - shot;
            if (t == 10 || t == 18 || t == 26) {
                w.playSound(null, worldPosition, SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.BLOCKS, 0.8F, 0.55F + (t - 10) * 0.008F);
            } else if (t == RELOAD - 2) {
                w.playSound(null, worldPosition, SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 1.0F, 0.6F);
            }
            if (servant >= 0 && ++heard % 10 == 0 && gunner() == null) {
                rest(yaw, pitch);
            }
        }

        /** Looses its bolt along the gunner's eyes; false when it is not drawn, or he has no arrow left. */
        public boolean fire(LivingEntity by) {
            if (!(level instanceof ServerLevel w) || !ready()) {
                return false;
            }
            ItemStack ammo = new ItemStack(Items.ARROW);
            boolean keep = true;
            if (by instanceof Player p && !p.getAbilities().instabuild) {
                ItemStack found = arrows(p);
                if (found.isEmpty()) {
                    p.displayClientMessage(Component.translatable("behemothmoon.baliste.vide"), true);
                    w.playSound(null, worldPosition, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 0.7F, 0.8F);
                    return false;
                }
                ammo = found.copyWithCount(1);
                found.shrink(1);
                keep = false;
            } else if (by instanceof Player p && !arrows(p).isEmpty()) {
                ammo = arrows(p).copyWithCount(1);
            }
            float s = side(by.getViewYRot(1)), pit = Mth.clamp(by.getViewXRot(1), -UP, DOWN);
            Vec3 d = look(facing() + s, pit), from = Vec3.atBottomCenterOf(worldPosition).add(0, AXIS + 0.12, 0).add(d.scale(MUZZLE));
            Carreau b = new Carreau(ModEntities.CARREAU.get(), w);
            b.setOwner(by);
            b.moveTo(from.x, from.y, from.z, 0, 0);
            b.setEffectsFromItem(ammo);
            b.bright = ammo.is(Items.SPECTRAL_ARROW);
            b.setBaseDamage(DAMAGE);
            b.setPierceLevel((byte) 2);
            b.setKnockback(2);
            b.pickup = by instanceof Player && !keep ? net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED : net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY;
            b.shoot(d.x, d.y, d.z, SPEED, by instanceof Player ? 0.15F : 0.8F);
            w.addFreshEntity(b);
            w.playSound(null, worldPosition, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 1.6F, 0.5F);
            w.playSound(null, worldPosition, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 0.9F, 0.6F);
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, from.x, from.y, from.z, 6, 0.1, 0.1, 0.1, 0.03);
            shot = w.getGameTime();
            yaw = s;
            pitch = pit;
            sync();
            return true;
        }

        private static ItemStack arrows(Player p) {
            if (p.getOffhandItem().is(ItemTags.ARROWS)) {
                return p.getOffhandItem();
            }
            for (ItemStack i : p.getInventory().items) {
                if (i.is(ItemTags.ARROWS)) {
                    return i;
                }
            }
            return ItemStack.EMPTY;
        }

        InteractionResult man(Player p) {
            if (level == null || p.isPassenger() || p.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (gunner() != null) {
                p.displayClientMessage(Component.translatable("behemothmoon.baliste.prise"), true);
                return InteractionResult.CONSUME;
            }
            float s = yaw;
            if (!room(level, stand(s), p)) {
                s = 0;
                if (!room(level, stand(0), p)) {
                    p.displayClientMessage(Component.translatable("behemothmoon.baliste.place"), true);
                    return InteractionResult.CONSUME;
                }
            }
            Poste seat = new Poste(ModEntities.POSTE_BALISTE.get(), level);
            Vec3 at = stand(s);
            seat.moveTo(at.x, at.y, at.z, facing() + s, 0);
            seat.at = worldPosition;
            level.addFreshEntity(seat);
            p.setYRot(facing() + s);
            p.startRiding(seat, true);
            serve(p);
            p.displayClientMessage(Component.translatable("behemothmoon.baliste.aide"), true);
            return InteractionResult.CONSUME;
        }

        static boolean room(Level l, Vec3 at, LivingEntity who) {
            var size = who.getDimensions(net.minecraft.world.entity.Pose.STANDING);
            return l.noCollision(who, AABB.ofSize(at.add(0, size.height / 2 + 0.02, 0), size.width * 0.9, size.height - 0.05, size.width * 0.9));
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.putFloat("Yaw", yaw);
            t.putFloat("Pitch", pitch);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            yaw = t.getFloat("Yaw");
            pitch = t.getFloat("Pitch");
            if (t.contains("Shot")) {
                shot = t.getLong("Shot");
                servant = t.getInt("Servant");
            }
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag t = saveWithoutMetadata();
            t.putLong("Shot", shot);
            t.putInt("Servant", servant);
            return t;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(2.2, 1.6, 2.2);
        }
    }

    // ------------------------------------------------------------------ the player's place behind it

    public static final class Poste extends Entity {
        private static final net.minecraft.network.syncher.EntityDataAccessor<BlockPos> AT = net.minecraft.network.syncher.SynchedEntityData.defineId(Poste.class,
                net.minecraft.network.syncher.EntityDataSerializers.BLOCK_POS);
        BlockPos at;

        public Poste(EntityType<? extends Poste> type, Level level) {
            super(type, level);
            noPhysics = true;
        }

        @Override
        protected void defineSynchedData() {
            entityData.define(AT, BlockPos.ZERO);
        }

        public Affut affut() {
            BlockPos p = level().isClientSide ? entityData.get(AT) : at;
            return p != null && level().getBlockEntity(p) instanceof Affut a ? a : null;
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide && at != null) {
                entityData.set(AT, at);
            }
            Affut a = affut();
            Entity r = getFirstPassenger();
            if (!level().isClientSide && (r == null || a == null || !r.isAlive())) {
                ejectPassengers();
                discard();
                return;
            }
            if (a != null && r instanceof LivingEntity l) {
                // it walks round the mount with the gunner's eyes, as far as there is room
                Vec3 to = a.stand(a.side(l.getYRot()));
                if (Affut.room(level(), to, l)) {
                    setPos(to.x, to.y, to.z);
                }
            }
        }

        @Override
        public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        }

        @Override
        protected void positionRider(Entity p, Entity.MoveFunction move) {
            if (hasPassenger(p)) {
                move.accept(p, getX(), getY(), getZ());
            }
        }

        @Override
        public boolean shouldRiderSit() {
            return false;
        }

        @Override
        public Vec3 getDismountLocationForPassenger(LivingEntity p) {
            return position().add(0, 0.02, 0);
        }

        @Override
        protected void removePassenger(Entity p) {
            super.removePassenger(p);
            Affut a = affut();
            if (!level().isClientSide && a != null) {
                a.rest(a.side(p.getYRot()), Mth.clamp(p.getXRot(), -UP, DOWN));
            }
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag t) {
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag t) {
        }

        @Override
        public Packet<ClientGamePacketListener> getAddEntityPacket() {
            return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
        }
    }

    // ------------------------------------------------------------------ its bolt: a true arrow, heavier

    public static final class Carreau extends Arrow {
        boolean bright;

        public Carreau(EntityType<? extends Arrow> type, Level level) {
            super(type, level);
        }

        @Override
        protected boolean canHitEntity(Entity e) {
            // (the Legion's bolts do not strike the Legion)
            return super.canHitEntity(e) && !(getOwner() instanceof BehemoonCreature c && dev.behemothmoon.creature.LegionBrain.legion(c) && dev.behemothmoon.creature.LegionBrain.legion(e));
        }

        @Override
        protected void onHitEntity(EntityHitResult hit) {
            if (hit.getEntity() instanceof LivingEntity e) {
                e.invulnerableTime = 0;
                if (bright) {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0));
                }
            }
            super.onHitEntity(hit);
        }

        @Override
        public Packet<ClientGamePacketListener> getAddEntityPacket() {
            return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
        }
    }

    // ------------------------------------------------------------------ the Legion's line soldiers serve it too

    /** A foe seen from 9 to 44 blocks, a free ballista that can bear on him within 14: he runs to it, aims and shoots. */
    public static final class Tir extends Goal {
        private final BehemoonCreature m;
        private Affut a;
        private int wait, lost;
        private boolean set;

        public Tir(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private static boolean bears(Affut a, LivingEntity t) {
            Vec3 v = t.position().subtract(Vec3.atBottomCenterOf(a.getBlockPos()));
            float y = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90.0F;
            return v.horizontalDistance() > 7.0 && Math.abs(Mth.wrapDegrees(y - a.facing())) < SIDE - 4 && Math.abs(v.y) < v.horizontalDistance() * 0.8;
        }

        @Override
        public boolean canUse() {
            LivingEntity t = m.getTarget();
            if (Math.floorMod(m.level().getGameTime() - m.getId(), 20L) >= 2 || t == null || !t.isAlive() || m.asleep || m.busy()) {
                return false;
            }
            double d = m.distanceToSqr(t);
            if (d < 9 * 9 || d > 44 * 44) {
                return false;
            }
            Set<BlockPos> all = Affut.ALL.get(m.level());
            if (all == null || all.isEmpty()) {
                return false;
            }
            a = null;
            double best = 14 * 14;
            for (BlockPos p : all) {
                double k = p.distToCenterSqr(m.position());
                if (k < best && m.level().isLoaded(p) && m.level().getBlockEntity(p) instanceof Affut x && x.gunner() == null && bears(x, t) && Affut.room(m.level(), x.stand(0), m)) {
                    best = k;
                    a = x;
                }
            }
            return a != null;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = m.getTarget();
            return a != null && !a.isRemoved() && t != null && t.isAlive() && lost < 100 && m.distanceToSqr(t) > 36 && bears(a, t) && (!set || a.servant == m.getId() || a.gunner() == null) && m.hurtTime == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            wait = 14;
            lost = 0;
            set = false;
        }

        @Override
        public void stop() {
            if (a != null && a.servant == m.getId()) {
                a.rest(a.side(m.getYRot()), 0);
            }
            a = null;
            m.setXRot(0);
            m.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity t = m.getTarget();
            if (t == null || a == null) {
                return;
            }
            Vec3 pivot = Vec3.atBottomCenterOf(a.getBlockPos()).add(0, AXIS, 0);
            Vec3 at = a.stand(set ? a.side(m.getYRot()) : 0);
            if (!set) {
                if (m.position().distanceToSqr(at) > 1.0) {
                    if (m.getNavigation().isDone() || m.tickCount % 10 == 0) {
                        m.getNavigation().moveTo(at.x, at.y, at.z, m.runModifier());
                    }
                    lost++;
                    return;
                }
                set = true;
                a.serve(m);
            }
            m.getNavigation().stop();
            // where he will be when the bolt arrives, and the drop of the way
            Vec3 aim = t.position().add(0, t.getBbHeight() * 0.6, 0);
            double flat = aim.subtract(pivot).horizontalDistance(), time = flat / (SPEED * 0.93);
            aim = aim.add((t.getX() - t.xo) * time, 0.025 * time * time, (t.getZ() - t.zo) * time);
            Vec3 v = aim.subtract(pivot);
            float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90.0F, pitch = (float) -(Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG);
            float now = Mth.approachDegrees(m.getYRot(), a.facing() + a.side(yaw), 6);
            m.setYRot(now);
            m.yBodyRot = m.yHeadRot = now;
            m.setXRot(Mth.approach(m.getXRot(), Mth.clamp(pitch, -UP, DOWN), 4));
            Vec3 to = a.stand(a.side(now));
            if (Affut.room(m.level(), to, m)) {
                m.setPos(to.x, m.getY(), to.z);
                m.setDeltaMovement(0, Math.min(0, m.getDeltaMovement().y), 0);
            }
            boolean sees = m.level().clip(new net.minecraft.world.level.ClipContext(pivot.add(v.normalize().scale(1.6)), t.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, m)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
            lost = sees ? 0 : lost + 1;
            if (wait > 0) {
                wait--;
            } else if (sees && a.ready() && Math.abs(Mth.wrapDegrees(yaw - now)) < 2.5 && Math.abs(m.getXRot() - Mth.clamp(pitch, -UP, DOWN)) < 2.5 && a.fire(m)) {
                wait = 12;
            }
        }
    }
}
