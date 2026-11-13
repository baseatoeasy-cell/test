package dev.behemoon.pirates.entity.ai;

import dev.behemoon.pirates.BehemoonPirates;
import dev.behemoon.pirates.entity.PirateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Walk to a nearby chest or barrel, open it (lid animation and sound) and steal up to three stacks. */
public class LootChestGoal extends Goal {
    public static final TagKey<Block> LOOTABLE = BlockTags.create(BehemoonPirates.id("lootable"));
    private static final int RADIUS = 10;

    private final PirateEntity pirate;
    private final Set<BlockPos> visited = new HashSet<>();
    @Nullable private BlockPos chest;
    private int cooldown;
    private int timer;
    private int openTicks;

    public LootChestGoal(PirateEntity pirate) {
        this.pirate = pirate;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = 40 + pirate.getRandom().nextInt(40);
        if (pirate.getTarget() != null || !pirate.canLoot()) return false;
        chest = findChest();
        return chest != null;
    }

    @Override
    public boolean canContinueToUse() {
        return chest != null && timer < 240 && pirate.getTarget() == null && pirate.canLoot() && isLootable(chest);
    }

    @Override
    public void start() {
        timer = 0;
        openTicks = -1;
        moveTo();
    }

    @Override
    public void stop() {
        if (chest != null && openTicks >= 0) close(chest);
        if (chest != null) visited.add(chest);
        if (visited.size() > 32) visited.clear();
        chest = null;
        pirate.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (chest == null) return;
        timer++;
        pirate.getLookControl().setLookAt(chest.getX() + 0.5, chest.getY() + 0.5, chest.getZ() + 0.5);
        if (pirate.distanceToSqr(chest.getX() + 0.5, chest.getY() + 0.5, chest.getZ() + 0.5) > 5.0) {
            if (timer % 20 == 0) moveTo();
            return;
        }
        pirate.getNavigation().stop();
        if (openTicks < 0) {
            open(chest);
            openTicks = 0;
        }
        openTicks++;
        if (openTicks == 12) steal(chest);
        if (openTicks >= 28) {
            close(chest);
            openTicks = -1;
            visited.add(chest);
            chest = null;
        }
    }

    private void moveTo() {
        if (chest != null && !pirate.getNavigation().moveTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5, 1.0)) {
            visited.add(chest);
            chest = null;
        }
    }

    @Nullable
    private BlockPos findChest() {
        Level level = pirate.level();
        BlockPos origin = pirate.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-RADIUS, -3, -RADIUS), origin.offset(RADIUS, 3, RADIUS))) {
            if (visited.contains(p) || !level.getBlockState(p).is(LOOTABLE)) continue;
            if (!isLootable(p)) continue;
            double d = p.distSqr(origin);
            if (d < bestDist) {
                bestDist = d;
                best = p.immutable();
            }
        }
        return best;
    }

    /** Has items, and is not an untouched structure chest (those keep their loot for the player). */
    private boolean isLootable(BlockPos pos) {
        BlockEntity be = pirate.level().getBlockEntity(pos);
        if (be == null) return false;
        if (be instanceof RandomizableContainerBlockEntity && be.saveWithoutMetadata().contains("LootTable")) return false;
        IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    private void steal(BlockPos pos) {
        BlockEntity be = pirate.level().getBlockEntity(pos);
        if (be == null) return;
        IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        if (handler == null) return;
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) slots.add(i);
        }
        Collections.shuffle(slots, new java.util.Random(pirate.getRandom().nextLong()));
        int taken = 0;
        for (int slot : slots) {
            if (taken >= 3) break;
            ItemStack simulated = handler.extractItem(slot, 64, true);
            if (simulated.isEmpty()) continue;
            ItemStack remainder = pirate.getLoot().addItem(simulated.copy());
            int moved = simulated.getCount() - remainder.getCount();
            if (moved > 0) {
                handler.extractItem(slot, moved, false);
                taken++;
            }
        }
        if (taken > 0) {
            pirate.playSound(SoundEvents.ITEM_PICKUP, 0.6F, 0.8F);
            pirate.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    private void open(BlockPos pos) {
        Level level = pirate.level();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock) {
            level.blockEvent(pos, state.getBlock(), 1, 1);
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6F, 1.0F);
        } else if (state.getBlock() instanceof BarrelBlock && state.hasProperty(BarrelBlock.OPEN)) {
            level.setBlock(pos, state.setValue(BarrelBlock.OPEN, true), 3);
            level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.6F, 1.0F);
        } else {
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
    }

    private void close(BlockPos pos) {
        Level level = pirate.level();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock) {
            level.blockEvent(pos, state.getBlock(), 1, 0);
            level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6F, 1.0F);
        } else if (state.getBlock() instanceof BarrelBlock && state.hasProperty(BarrelBlock.OPEN) && state.getValue(BarrelBlock.OPEN)) {
            level.setBlock(pos, state.setValue(BarrelBlock.OPEN, false), 3);
            level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
    }
}
