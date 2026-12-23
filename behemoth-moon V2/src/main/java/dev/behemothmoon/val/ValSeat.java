package dev.behemothmoon.val;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.34.0 - a seat on a Val stool (Alexandre, 19/12: "tout le monde doit pouvoir s'asseoir : les Séléniens, les
 * aubergistes, les joueurs"). An invisible rider's mount on the stool: the player right-clicks the stool and leaves it
 * with sneak; a Sélénien with nothing to do walks to a free stool near him, sits 30 to 90 s and gets up when work, night,
 * danger or a concert at that stool calls him.
 */
public class ValSeat extends Entity {
    /** The top of the stool's seat (9 px). */
    public static final double TOP = 9.0 / 16.0;
    /** The player model's hip above its feet (12 px of legs at 0.9375). */
    private static final double PLAYER_HIP = 0.703;

    private int age;
    private int sitFor = 1200;

    public ValSeat(EntityType<? extends ValSeat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        sitFor = tag.contains("SitFor") ? tag.getInt("SitFor") : 1200;
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("SitFor", sitFor);
        tag.putInt("Age", age);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        BlockPos at = blockPosition();
        Entity rider = getFirstPassenger();
        if (rider == null || !stool(level().getBlockState(at)) || ValMusic.uses(at)) {
            ejectPassengers();
            discard();
            return;
        }
        age++;
        if (rider instanceof Villager v) {
            Brain<Villager> b = v.getBrain();
            boolean work = b.isActive(Activity.WORK) && b.hasMemoryValue(MemoryModuleType.JOB_SITE);
            boolean leave = (age > sitFor && !v.isTrading()) || v.hurtTime > 0 || b.isActive(Activity.PANIC) || b.isActive(Activity.REST)
                    || work || v.isSleeping() || !v.isAlive() || ValInn.busy(v) || ValMusic.busy(v) || dev.behemothmoon.croissant.EscaleGestes.occupe(v);
            if (leave) {
                v.stopRiding();
                discard();
                return;
            }
            b.eraseMemory(MemoryModuleType.WALK_TARGET);
            v.getNavigation().stop();
        }
    }

    /** Where the rider sits: a player with his hips on the seat; a Sélénien on the block (his renderer seats him). */
    @Override
    protected void positionRider(Entity p, Entity.MoveFunction move) {
        if (!hasPassenger(p)) {
            return;
        }
        double y = p instanceof Player ? getY() + top() - PLAYER_HIP : getY();
        move.accept(p, getX(), y, getZ());
        clamp(p);
    }

    @Override
    public void onPassengerTurned(Entity p) {
        clamp(p);
    }

    /** As a boat does: the body faces the seat's way, the head turns within 105°. */
    private void clamp(Entity p) {
        if (!(p instanceof LivingEntity le)) {
            return;
        }
        le.setYBodyRot(getYRot());
        le.yBodyRotO = getYRot();
        if (p instanceof Player) {
            float d = Mth.wrapDegrees(p.getYRot() - getYRot());
            float c = Mth.clamp(d, -105.0F, 105.0F);
            p.yRotO += c - d;
            p.setYRot(p.getYRot() + c - d);
            p.setYHeadRot(p.getYRot());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity p) {
        Direction front = Direction.fromYRot(getYRot());
        for (Direction d : new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
            Vec3 v = DismountHelper.findSafeDismountLocation(p.getType(), level(), blockPosition().relative(d), true);
            if (v != null) {
                return v;
            }
        }
        return super.getDismountLocationForPassenger(p);
    }

    // ---------------------------------------------------------------------------------------------------------------

    static boolean stool(BlockState s) {
        return top(s) > 0;
    }

    /** v2.35.0 - the seat's height: the Val's stool, and every {@link Assise} (chairs, benches, cushions, thrones); -1 for none. */
    static double top(BlockState s) {
        if (s.getBlock() instanceof ValInnBlocks.Furniture f && f.kind == ValInnBlocks.Kind.TABOURET) {
            return TOP;
        }
        return s.getBlock() instanceof Assise a ? a.siege(s) : -1;
    }

    public double hauteur() {
        return top();
    }

    /** The seat's height under this rider. */
    double top() {
        double h = top(level().getBlockState(blockPosition()));
        return h > 0 ? h : TOP;
    }

    /** v2.35.0 - a right-click on an {@link Assise}. */
    public static net.minecraft.world.InteractionResult use(Player player, Level level, BlockPos pos) {
        if (player.isSecondaryUseActive()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return sit(player, level, pos) ? net.minecraft.world.InteractionResult.CONSUME : net.minecraft.world.InteractionResult.PASS;
    }

    static boolean occupied(Level level, BlockPos pos) {
        return !level.getEntitiesOfClass(ValSeat.class, new AABB(pos)).isEmpty();
    }

    /** The way a sitter faces: the table or the counter beside the stool, else the stool's own facing. */
    static float yawFor(Level level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof Assise && level.getBlockState(pos).hasProperty(HorizontalDirectionalBlock.FACING)) {
            return level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).toYRot(); // its back is behind the sitter
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(d)).getBlock() instanceof ValInnBlocks.Furniture f
                    && (f.kind == ValInnBlocks.Kind.TABLE || f.kind == ValInnBlocks.Kind.COMPTOIR)) {
                return d.toYRot();
            }
        }
        BlockState s = level.getBlockState(pos);
        return s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.getValue(HorizontalDirectionalBlock.FACING).toYRot() : 0.0F;
    }

    private static ValSeat place(Level level, BlockPos pos, int ticks) {
        ValSeat s = new ValSeat(dev.behemothmoon.registry.ModEntities.SIEGE_VAL.get(), level);
        s.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yawFor(level, pos), 0.0F);
        s.sitFor = ticks;
        level.addFreshEntity(s);
        return s;
    }

    /** A player's right-click on a stool (not sneaking): he sits, unless someone already does. */
    static boolean sit(Player p, Level level, BlockPos pos) {
        if (p.isPassenger() || p.isSecondaryUseActive() || occupied(level, pos) || ValMusic.uses(pos)
                || p.distanceToSqr(Vec3.atBottomCenterOf(pos)) > 9.0) {
            return false;
        }
        ValSeat s = place(level, pos, Integer.MAX_VALUE);
        if (!p.startRiding(s)) {
            s.discard();
            return false;
        }
        if (p instanceof ServerPlayer sp) {
            dev.behemothmoon.advancement.ModTriggers.award(sp, "assis");
        }
        return true;
    }

    // ---- the Séléniens --------------------------------------------------------------------------------------------

    private record Going(BlockPos pos, long until) {
    }

    private static final Map<Villager, Going> GOING = new WeakHashMap<>();
    private static final Map<Villager, Long> NEXT = new WeakHashMap<>();

    /** Every second, for each Val villager: on his way to a stool, sitting down, or (now and then) looking for one. */
    public static void consider(Villager v, ServerLevel level) {
        Brain<Villager> b = v.getBrain();
        boolean idle = b.isActive(Activity.IDLE) || b.isActive(Activity.MEET);
        if (v.isPassenger() || v.isBaby() || v.isSleeping() || v.isTrading() || v.hurtTime > 0 || !idle || b.isActive(Activity.PANIC)
                || ValInn.busy(v) || ValMusic.busy(v)) {
            GOING.remove(v);
            return;
        }
        long now = level.getGameTime();
        Going g = GOING.get(v);
        if (g != null) {
            if (now > g.until || !stool(level.getBlockState(g.pos)) || occupied(level, g.pos) || ValMusic.uses(g.pos)) {
                GOING.remove(v);
                return;
            }
            if (v.position().distanceToSqr(Vec3.atBottomCenterOf(g.pos)) < 1.7) {
                GOING.remove(v);
                ValSeat s = place(level, g.pos, 600 + v.getRandom().nextInt(1200));
                if (!v.startRiding(s)) {
                    s.discard();
                }
                return;
            }
            b.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(g.pos, 0.5F, 0));
            return;
        }
        Long next = NEXT.get(v);
        if (next != null && now < next) {
            return;
        }
        NEXT.put(v, now + 300 + v.getRandom().nextInt(600));
        if (v.getRandom().nextInt(2) != 0) {
            return;
        }
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos o = v.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-10, -3, -10), o.offset(10, 3, 10))) {
            if (stool(level.getBlockState(p))) {
                double d = p.distSqr(o);
                if (d < bestD && !occupied(level, p) && !ValMusic.uses(p) && !claimed(p, v)) {
                    best = p.immutable();
                    bestD = d;
                }
            }
        }
        if (best != null) {
            GOING.put(v, new Going(best, now + 400));
        }
    }

    /** A stool another Sélénien is already walking to. */
    private static boolean claimed(BlockPos p, Villager self) {
        for (var e : GOING.entrySet()) {
            if (e.getKey() != self && e.getValue().pos.equals(p)) {
                return true;
            }
        }
        return false;
    }
}
