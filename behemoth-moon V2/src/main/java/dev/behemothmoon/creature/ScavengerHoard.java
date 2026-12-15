package dev.behemothmoon.creature;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.32.0 - the scarlet scavengers' hoard (Alexandre: "qu'ils picorent les items aussi, ils les ramassent, et si on les
 * tue ils droppent les items picorés"): an item lying on the ground within reach (old enough not to be a fresh drop, no
 * player within 6 blocks of it) draws a scavenger down; it pecks it twice and takes it. What it took (8 stacks at most,
 * kept with the bird) falls when it dies.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ScavengerHoard {

    static final String KEY = "behemothmoon_hoard";
    public static final String LEFT = "behemothmoon_scavenger_left";
    static final int MAX = 8;

    private ScavengerHoard() {
    }

    static ListTag hoard(BehemoonCreature m) {
        return m.getPersistentData().getList(KEY, Tag.TAG_COMPOUND);
    }

    /** The nearest item worth taking, within the radius (null when its hoard is full). */
    static ItemEntity spot(BehemoonCreature m, double radius) {
        if (hoard(m).size() >= MAX) {
            return null;
        }
        ItemEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (ItemEntity it : m.level().getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(radius, 40, radius),
                i -> i.isAlive() && i.getAge() > 100 && i.onGround() && !i.isInWater() && !i.isInLava() && !i.getPersistentData().getBoolean(LEFT))) {
            if (m.level().getNearestPlayer(it.getX(), it.getY(), it.getZ(), 6.0, false) instanceof Player) {
                continue;
            }
            double d = it.distanceToSqr(m);
            if (d < bestD) {
                bestD = d;
                best = it;
            }
        }
        return best;
    }

    static void take(BehemoonCreature m, ItemEntity it) {
        ListTag list = hoard(m);
        if (list.size() >= MAX || it.isRemoved()) {
            return;
        }
        list.add(it.getItem().save(new CompoundTag()));
        m.getPersistentData().put(KEY, list);
        it.discard();
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof BehemoonCreature m) || !m.getPersistentData().contains(KEY)) {
            return;
        }
        for (Tag t : hoard(m)) {
            ItemStack s = ItemStack.of((CompoundTag) t);
            if (!s.isEmpty()) {
                e.getDrops().add(new ItemEntity(m.level(), m.getX(), m.getY() + 0.3, m.getZ(), s));
            }
        }
        m.getPersistentData().remove(KEY);
    }
}
