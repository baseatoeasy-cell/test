package dev.behemothmoon.farm;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.RegolithFarm;
import dev.behemothmoon.world.Behemoon;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * v2.23.0 - fishing in the Mers de Regolithe (sheet 03 of "Les terrasses du Croissant" V02): with an ordinary rod, the
 * fish of a catch made from a Regolithe spot become the Croissant's, drawn on the spot's table (the game's junk and
 * treasure stay as they are). Exactly one raw fish a catch.
 * <ul>
 * <li>reef - a regolith or opal coral within 4 blocks of the float: chabot 45, hareng 30, gobie 20, voilier 5;</li>
 * <li>open sea - 5 blocks of water or more under the float and no shore within 5 blocks: hareng 50, fusant 50; in the
 * wake (a Pelerin swimming, a Voilier hunting or a school of Fusants fleeing within 10 blocks): hareng 25, fusant 75;</li>
 * <li>shore - a shore within 8 blocks, 1 to 4 blocks of water connected to the sea: gobie 65, hareng 25, chabot 10.</li>
 * </ul>
 * An isolated pool keeps the game's fishing. An Appat des chenaux in the off hand is used by a catch of the Regolithe:
 * gobie +10 on the shore, voilier +8 on the reef, fusant +15 in the open sea and the wake. A Fusant caught is a real one
 * if one swims within 10 blocks of the float (it leaves the water, without its loot).
 */
public class RegolithFishingModifier extends LootModifier {

    public static final Supplier<Codec<RegolithFishingModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, RegolithFishingModifier::new)));
    private static final ResourceLocation FISHING = new ResourceLocation("minecraft", "gameplay/fishing");

    public RegolithFishingModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    /** Weights: gobie, hareng, chabot, fusant, voilier; then the bait's fish and its bonus. */
    public enum Spot {
        SHORE(new int[]{65, 25, 10, 0, 0}, 0, 10), REEF(new int[]{20, 30, 45, 0, 5}, 4, 8),
        OPEN(new int[]{0, 50, 0, 50, 0}, 3, 15), WAKE(new int[]{0, 25, 0, 75, 0}, 3, 15);

        final int[] weights;
        final int baitFish;
        final int baitBonus;

        Spot(int[] w, int baitFish, int baitBonus) {
            weights = w;
            this.baitFish = baitFish;
            this.baitBonus = baitBonus;
        }
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        if (!FISHING.equals(ctx.getQueriedLootTableId()) || !ctx.hasParam(LootContextParams.ORIGIN)) {
            return loot;
        }
        ServerLevel level = ctx.getLevel();
        Vec3 origin = ctx.getParam(LootContextParams.ORIGIN);
        BlockPos pos = BlockPos.containing(origin);
        if (!level.dimension().equals(Behemoon.LEVEL) || !level.getBiome(pos).is(Behemoon.REGOLITH_SEAS)) {
            return loot;
        }
        Spot spot = spot(level, origin);
        if (spot == null || loot.stream().noneMatch(s -> s.is(ItemTags.FISHES))) {
            return loot;
        }
        Player angler = null;
        if (ctx.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof FishingHook hook) {
            angler = hook.getPlayerOwner();
        }
        if (angler == null && ctx.getParamOrNull(LootContextParams.KILLER_ENTITY) instanceof Player p) {
            angler = p;
        }
        boolean bait = angler != null && angler.getOffhandItem().is(RegolithFarm.APPAT.get());
        if (bait && !angler.getAbilities().instabuild) {
            angler.getOffhandItem().shrink(1);
        }
        boolean caught = false;
        for (int i = 0; i < loot.size(); i++) {
            if (!loot.get(i).is(ItemTags.FISHES)) {
                continue;
            }
            if (caught) {
                loot.set(i, ItemStack.EMPTY);
                continue;
            }
            caught = true;
            Item fish = draw(spot, bait, ctx, angler);
            loot.set(i, new ItemStack(fish));
            if (fish == RegolithFarm.FUSANT_CRU.get()) {
                takeOne(level, origin);
            }
        }
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    private static Item draw(Spot spot, boolean bait, LootContext ctx, Player angler) {
        Item[] fish = {RegolithFarm.GOBIE_CRU.get(), RegolithFarm.HARENG_CRU.get(), RegolithFarm.CHABOT_CRU.get(),
                RegolithFarm.FUSANT_CRU.get(), RegolithFarm.VOILIER_CRU.get()};
        int[] w = spot.weights.clone();
        if (bait) {
            w[spot.baitFish] += spot.baitBonus;
        }
        w = dev.behemothmoon.camp.Sechoir.bait(angler, fish, w); // v2.29.0: a dried bait
        int total = 0;
        for (int x : w) {
            total += x;
        }
        int roll = ctx.getRandom().nextInt(total);
        for (int i = 0; i < fish.length; i++) {
            roll -= w[i];
            if (roll < 0) {
                return fish[i];
            }
        }
        return fish[1];
    }

    /** The real Fusant nearest to the float, if one swims within 10 blocks: it is the one caught. */
    private static void takeOne(ServerLevel level, Vec3 origin) {
        BehemoonCreature best = null;
        double bd = Double.MAX_VALUE;
        for (BehemoonCreature c : level.getEntitiesOfClass(BehemoonCreature.class, new AABB(origin, origin).inflate(10.0),
                e -> e.isAlive() && e.isInWater() && e.baseSpecies().id.equals("fusant_amethyste") && e.hunting == null)) {
            double d = c.distanceToSqr(origin);
            if (d < bd) {
                bd = d;
                best = c;
            }
        }
        if (best != null) {
            level.sendParticles(ParticleTypes.SPLASH, best.getX(), best.getY() + 0.3, best.getZ(), 12, 0.3, 0.2, 0.3, 0.1);
            best.remove(Entity.RemovalReason.DISCARDED);
        }
    }

    /** The water's surface over (or at) the float. */
    static int surface(ServerLevel level, BlockPos pos) {
        BlockPos p = pos;
        while (!level.getFluidState(p).is(FluidTags.WATER) && p.getY() > pos.getY() - 2) {
            p = p.below();
        }
        if (!level.getFluidState(p).is(FluidTags.WATER)) {
            return Integer.MIN_VALUE;
        }
        while (level.getFluidState(p.above()).is(FluidTags.WATER) && p.getY() < pos.getY() + 4) {
            p = p.above();
        }
        return p.getY();
    }

    static int depth(ServerLevel level, BlockPos top) {
        int d = 0;
        BlockPos p = top;
        while (level.getFluidState(p).is(FluidTags.WATER) && d < 16) {
            d++;
            p = p.below();
        }
        return d;
    }

    /** The distance to the nearest shore (a column whose surface block is not water), up to max; max+1 if none. */
    static int shore(ServerLevel level, BlockPos top, int max) {
        for (int r = 1; r <= max; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    BlockPos q = top.offset(dx, 0, dz);
                    if (!level.getFluidState(q).is(FluidTags.WATER) && (!level.getBlockState(q).isAir()
                            || level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP))) {
                        return r;
                    }
                }
            }
        }
        return max + 1;
    }

    /** The surface water reached from the float, in the same plane: more than 256 blocks is the sea, not a pool. */
    static boolean sea(ServerLevel level, BlockPos top) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(top);
        seen.add(top.asLong());
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                if (seen.size() > 256) {
                    return true;
                }
                if (Math.abs(q.getX() - top.getX()) > 48 || Math.abs(q.getZ() - top.getZ()) > 48 || !seen.add(q.asLong())) {
                    continue;
                }
                if (level.getFluidState(q).is(FluidTags.WATER)) {
                    queue.add(q);
                }
            }
        }
        return seen.size() > 256;
    }

    public static Spot spot(ServerLevel level, Vec3 origin) {
        BlockPos pos = BlockPos.containing(origin);
        int y = surface(level, pos);
        if (y == Integer.MIN_VALUE) {
            return null;
        }
        BlockPos top = new BlockPos(pos.getX(), y, pos.getZ());
        if (!sea(level, top)) {
            return null;
        }
        for (BlockPos p : BlockPos.betweenClosed(top.offset(-4, -6, -4), top.offset(4, 1, 4))) {
            if (level.getBlockState(p).is(RegolithFarm.REEFS)) {
                return Spot.REEF;
            }
        }
        int depth = depth(level, top);
        int shore = shore(level, top, 8);
        if (depth >= 5 && shore >= 6) {
            return wake(level, origin) ? Spot.WAKE : Spot.OPEN;
        }
        if (shore <= 8 && depth >= 1 && depth <= 4) {
            return Spot.SHORE;
        }
        return null;
    }

    /** A Pelerin swimming, a Voilier hunting or a school of Fusants fleeing, within 10 blocks. */
    static boolean wake(ServerLevel level, Vec3 origin) {
        return !level.getEntitiesOfClass(BehemoonCreature.class, new AABB(origin, origin).inflate(10.0), e -> {
            String id = e.baseSpecies().id;
            return e.isAlive() && e.isInWater() && (id.equals("pelerin_du_croissant") && e.getDeltaMovement().lengthSqr() > 0.004
                    || id.equals("voilier_des_brisants") && e.hunting != null || id.equals("fusant_amethyste") && e.fleeing);
        }).isEmpty();
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
