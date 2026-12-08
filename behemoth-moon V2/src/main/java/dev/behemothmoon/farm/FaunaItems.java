package dev.behemothmoon.farm;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** v2.20.0 - the items of the Vale's wildlife that do something (sheet 05). */
public final class FaunaItems {

    private FaunaItems() {
    }

    /**
     * Pollen de jade: on the leaves of a jade grown from a sapling, makes one branch of 4 to 8 leaves of that tree
     * flower (jade blossom leaves); used up if at least one leaf changes; a branch already in flower takes no second dose.
     */
    public static class Pollen extends Item {
        public Pollen(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            BlockPos at = ctx.getClickedPos();
            BlockState st = level.getBlockState(at);
            if (!st.is(BehemoonBlocks.JADE_LEAVES.get()) && !st.is(BehemoonBlocks.JADE_BLOSSOM_LEAVES.get())) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            ServerLevel sl = (ServerLevel) level;
            if (!planted(sl, at)) {
                ctx.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.pollen.not_planted"), true);
                return InteractionResult.FAIL;
            }
            // the branch: the jade leaves connected to the clicked one, nearest first
            List<BlockPos> branch = new ArrayList<>();
            int blossoms = 0;
            ArrayDeque<BlockPos> open = new ArrayDeque<>();
            Set<BlockPos> seen = new HashSet<>();
            open.add(at);
            seen.add(at);
            while (!open.isEmpty() && seen.size() < 64) {
                BlockPos p = open.poll();
                BlockState s = sl.getBlockState(p);
                if (s.is(BehemoonBlocks.JADE_BLOSSOM_LEAVES.get()) && p.distSqr(at) <= 4) {
                    blossoms++;
                }
                if (s.is(BehemoonBlocks.JADE_LEAVES.get())) {
                    branch.add(p);
                }
                for (Direction d : Direction.values()) {
                    BlockPos q = p.relative(d);
                    if (seen.add(q) && q.distSqr(at) <= 9 && sl.getBlockState(q).getBlock() instanceof LeavesBlock) {
                        open.add(q);
                    }
                }
            }
            if (blossoms >= 4 || branch.isEmpty()) {
                return InteractionResult.FAIL;
            }
            int n = Math.min(branch.size(), 4 + sl.random.nextInt(5));
            for (int i = 0; i < n; i++) {
                BlockPos p = branch.get(i);
                BlockState old = sl.getBlockState(p);
                BlockState now = BehemoonBlocks.JADE_BLOSSOM_LEAVES.get().defaultBlockState()
                        .setValue(LeavesBlock.DISTANCE, old.getValue(LeavesBlock.DISTANCE)).setValue(LeavesBlock.PERSISTENT, old.getValue(LeavesBlock.PERSISTENT));
                sl.setBlock(p, now, 3);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.0);
            }
            if (!ctx.getPlayer().getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.CONSUME;
        }

        /** The leaves belong to a jade grown from a sapling: a jade trunk within 8 blocks whose foot is remembered. */
        private static boolean planted(ServerLevel level, BlockPos at) {
            PlantedTrees trees = PlantedTrees.get(level);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-6, -10, -6), at.offset(6, 2, 6))) {
                if (level.getBlockState(p).is(BehemoonBlocks.JADE_LOG.get()) && !level.getBlockState(p.below()).is(BehemoonBlocks.JADE_LOG.get())
                        && trees.has(p)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** Membrane de mue du Plieur: while falling, unfolds once - 4 s of slow fall, 15 s before the next one. */
    public static class Membrane extends Item {
        public Membrane(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.onGround() || player.isInWater() || player.fallDistance < 1.5F || player.hasEffect(MobEffects.SLOW_FALLING)
                    || player.isFallFlying()) {
                return InteractionResultHolder.pass(stack);
            }
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, true));
                level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.6F, 1.6F);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            player.getCooldowns().addCooldown(this, 300);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /**
     * Clochette de jade: rings; the three nearest Balises d'écho within 24 blocks answer, one after the other; a
     * Sonde-roche near the player turns its head toward the first ring. 3 s between two rings.
     */
    public static class Bell extends Item {
        public Bell(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                ServerLevel sl = (ServerLevel) level;
                net.minecraft.sounds.SoundEvent ring = dev.behemothmoon.registry.ModCreatureSounds.byName("echo.clochette");
                if (ring != null) {
                    sl.playSound(null, player.blockPosition(), ring, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
                List<BlockPos> near = EchoBeacons.get(sl).near(player.blockPosition(), 24.0);
                for (int i = 0; i < Math.min(3, near.size()); i++) {
                    BlockPos p = near.get(i);
                    int delay = 12 + i * 10;
                    FaunaGoods.later(sl, delay, () -> BaliseEchoBlock.answer(sl, p));
                }
                for (BehemoonCreature c : sl.getEntitiesOfClass(BehemoonCreature.class, new AABB(player.blockPosition()).inflate(16.0),
                        e -> e.baseSpecies().id.equals("sonde_roche") && !e.busy())) {
                    c.getLookControl().setLookAt(player, 30.0F, 30.0F);
                    c.faceYaw(c.yawTo(player.position()), 40.0F);
                }
            }
            player.getCooldowns().addCooldown(this, 60);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /**
     * v2.21.0 - Cor du pâtre (Valcorne antler and hide): blown like a goat horn (7 s before the next call), the
     * Valcornes within 48 blocks hear it and come to whoever blew it for 30 s, without fleeing - to bring a herd home.
     */
    public static class HerderHorn extends Item {
        public HerderHorn(Properties p) {
            super(p);
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, net.minecraft.world.entity.player.Player player,
                net.minecraft.world.InteractionHand hand) {
            net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
            player.startUsingItem(hand);
            if (!level.isClientSide) {
                net.minecraft.sounds.SoundEvent sound = dev.behemothmoon.registry.ModCreatureSounds.byName("item.cor_patre");
                if (sound != null) {
                    level.playSound(null, player, sound, net.minecraft.sounds.SoundSource.RECORDS, 4.0F, 1.0F);
                }
                level.gameEvent(net.minecraft.world.level.gameevent.GameEvent.INSTRUMENT_PLAY, player.position(),
                        net.minecraft.world.level.gameevent.GameEvent.Context.of(player));
                int n = dev.behemothmoon.creature.ValcorneLife.call(player);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        n == 0 ? "behemothmoon.cor_patre.none" : "behemothmoon.cor_patre.heard", n), true);
            }
            player.getCooldowns().addCooldown(this, 140);
            return net.minecraft.world.InteractionResultHolder.consume(stack);
        }

        @Override
        public int getUseDuration(net.minecraft.world.item.ItemStack stack) {
            return 40;
        }

        @Override
        public net.minecraft.world.item.UseAnim getUseAnimation(net.minecraft.world.item.ItemStack stack) {
            return net.minecraft.world.item.UseAnim.TOOT_HORN;
        }
    }
}
