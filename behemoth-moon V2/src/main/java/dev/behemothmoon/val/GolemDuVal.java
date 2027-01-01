package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.MoonSets;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * v2.35.0 - the Val's selenite golem (ChatGPT's lot): built like an iron golem, four selenite blocks in a T and a carved
 * pumpkin set last, by a player. It guards the place where it was built (RoyalGuard: monsters, the Legion, who hunts a
 * Sélénien or a player), never its builder; a selenite gem mends 80 HP; by day it holds a flower out to a child.
 * A golem nobody built belongs to its village: it walks all its streets and goes for the player who strikes a Sélénien.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class GolemDuVal {

    public static final String ID = "golem_de_selenite";

    private GolemDuVal() {
    }

    public static boolean is(BehemoonCreature m) {
        return m.baseSpecies().behavior.has("golem");
    }

    // ------------------------------------------------------------------ built

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof Player player)
                || !e.getPlacedBlock().is(Blocks.CARVED_PUMPKIN) || e.getBlockSnapshot().getReplacedBlock().is(Blocks.CARVED_PUMPKIN)) {
            return;
        }
        BlockPos head = e.getPos().immutable();
        // (once the pumpkin is really there: a claim or another mod may still refuse it)
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
            if (level.isLoaded(head) && level.getBlockState(head).is(Blocks.CARVED_PUMPKIN)) {
                build(level, head, player);
            }
        }));
    }

    /** The T under a head, or null: four selenite blocks along x or z, air on both sides of the foot, never both ways. */
    static List<BlockPos> shape(ServerLevel level, BlockPos head) {
        Block stone = MoonSets.SELENITE_BLOCK.get();
        BlockPos chest = head.below(), foot = chest.below();
        if (!level.getBlockState(chest).is(stone) || !level.getBlockState(foot).is(stone)) {
            return null;
        }
        List<BlockPos> found = null;
        for (Direction d : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            BlockPos a = chest.relative(d), b = chest.relative(d.getOpposite());
            if (level.getBlockState(a).is(stone) && level.getBlockState(b).is(stone)
                    && level.getBlockState(foot.relative(d)).isAir() && level.getBlockState(foot.relative(d.getOpposite())).isAir()) {
                if (found != null) {
                    return null;
                }
                found = List.of(head, chest, foot, a, b);
            }
        }
        return found;
    }

    static boolean build(ServerLevel level, BlockPos head, Player player) {
        List<BlockPos> t = shape(level, head);
        if (t == null) {
            return false;
        }
        BlockPos foot = t.get(2);
        var type = ModCreatures.TYPES.get(ID).get();
        List<BlockState> was = new ArrayList<>();
        for (BlockPos p : t) {
            was.add(level.getBlockState(p));
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        Vec3 at = Vec3.atBottomCenterOf(foot);
        BehemoonCreature golem = type.create(level);
        boolean ok = golem != null && level.noCollision(type.getAABB(at.x, at.y, at.z).deflate(0.02));
        if (ok) {
            // it faces across its bar, toward its builder
            boolean alongX = t.get(3).getX() != head.getX();
            float yaw = alongX ? (player.getZ() >= at.z ? 0 : 180) : (player.getX() >= at.x ? -90 : 90);
            golem.moveTo(at.x, at.y, at.z, yaw, 0);
            golem.setYBodyRot(yaw);
            golem.setYHeadRot(yaw);
            golem.finalizeSpawn(level, level.getCurrentDifficultyAt(foot), MobSpawnType.MOB_SUMMONED, null, null);
            golem.owner = player.getUUID();
            golem.home = foot;
            golem.setPersistenceRequired();
            ok = level.addFreshEntity(golem);
        }
        if (!ok) {
            for (int i = 0; i < t.size(); i++) {
                level.setBlock(t.get(i), was.get(i), 2); // no room for it: nothing is lost
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.golem.place"), true);
            return false;
        }
        for (int i = 0; i < t.size(); i++) {
            level.levelEvent(2001, t.get(i), Block.getId(was.get(i)));
            level.blockUpdated(t.get(i), Blocks.AIR);
        }
        golem.perform(0, golem.getYRot(), "eveil");
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            net.minecraft.advancements.CriteriaTriggers.SUMMONED_ENTITY.trigger(sp, golem);
        }
        return true;
    }

    // ------------------------------------------------------------------ the golem of a village

    static final net.minecraft.tags.TagKey<Block> STREETS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, BehemothMoon.id("rues_du_val"));

    /** Where the golem of a village walks next: once in three towards a villager who is out, else along a street, else over the grass. */
    public static Vec3 stroll(BehemoonCreature m, float round) {
        Vec3 home = Vec3.atBottomCenterOf(m.home);
        if (m.getRandom().nextInt(3) == 0) {
            List<Villager> out = m.level().getEntitiesOfClass(Villager.class, m.getBoundingBox().inflate(24, 6, 24),
                    v -> !v.isSleeping() && v.distanceToSqr(m) > 36 && v.distanceToSqr(home) < round * round && m.level().canSeeSky(v.blockPosition().above()));
            if (!out.isEmpty()) {
                return out.get(m.getRandom().nextInt(out.size())).position();
            }
        }
        // a street within 20 blocks, under the open sky, rather far from where it stands
        for (int i = 0; i < 80; i++) {
            int x = m.getBlockX() + m.getRandom().nextInt(41) - 20, z = m.getBlockZ() + m.getRandom().nextInt(41) - 20;
            BlockPos feet = m.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            double d = feet.distSqr(m.blockPosition());
            if (d > 49 && d < 400 && feet.distToCenterSqr(home) < round * round && Math.abs(feet.getY() - m.getY()) < 6
                    && m.level().getBlockState(feet.below()).is(STREETS)) {
                return Vec3.atBottomCenterOf(feet);
            }
        }
        // no street here: back towards the middle of its village
        return net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosTowards(m, 16, 5, home, Math.PI / 2);
    }

    // ------------------------------------------------------------------ mended

    public static InteractionResult mend(BehemoonCreature m, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(MoonSets.SELENITE_GEM.get()) || m.getHealth() >= m.getMaxHealth() || !m.isAlive()) {
            return null;
        }
        if (!m.level().isClientSide) {
            m.heal(80.0F); // (v2.36.0: 1000 HP to mend)
            m.playKind("reparer");
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(m.level().isClientSide);
    }

    // ------------------------------------------------------------------ the flower

    /** By day, at peace: a child who passes is shown the flower grown on its shoulder (once in two minutes). */
    public static final class FlowerGoal extends Goal {
        private final BehemoonCreature m;
        private Villager child;
        private long next, until;

        public FlowerGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (now < next || Math.floorMod(now - m.getId(), 20L) > 1 || m.getTarget() != null || m.busy() || !m.level().isDay()) {
                return false;
            }
            for (Villager v : m.level().getEntitiesOfClass(Villager.class, new AABB(m.blockPosition()).inflate(7, 3, 7), v -> v.isBaby() && !v.isSleeping())) {
                if (m.getSensing().hasLineOfSight(v)) {
                    child = v;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            next = m.level().getGameTime() + 2400;
            until = m.level().getGameTime() + 110;
            m.getNavigation().stop();
            m.perform(0, m.yawTo(child.position()), "fleur");
        }

        @Override
        public boolean canContinueToUse() {
            return m.level().getGameTime() < until && m.getTarget() == null && child.isAlive() && m.hurtTime == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            // the child comes and stops an arm's length away, looking up
            m.setLockedYaw(net.minecraft.util.Mth.approachDegrees(m.getYRot(), m.yawTo(child.position()), 4));
            Vec3 stand = m.position().add(Vec3.directionFromRotation(0, m.getYRot()).scale(1.9));
            if (child.distanceToSqr(stand) > 0.6) {
                child.getNavigation().moveTo(stand.x, stand.y, stand.z, 0.55);
            } else {
                child.getNavigation().stop();
            }
            child.getLookControl().setLookAt(m.getX(), m.getY() + 3.0, m.getZ());
        }

        @Override
        public void stop() {
            if (m.level().getGameTime() < until) {
                m.stopActions();
            }
            child = null;
        }
    }
}
