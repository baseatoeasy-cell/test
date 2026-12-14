package dev.behemothmoon.farm;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ScarletFarm;
import dev.behemothmoon.world.Behemoon;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * v2.26.0 - fishing in the Mer ecarlate (Fiches/03-Peche-ecarlate.md, Donnees-Ecarlate-v01.json "peche"): with an
 * ordinary rod, in the water of the scarlet sea, the fish of a catch become the sea's, drawn on the spot's table (the
 * game's junk and treasure stay as they are). Exactly one raw fish a catch. The spots, tried in this order:
 * <ul>
 * <li>vent - 4 blocks of water or more and a scarlet magma (#events_ecarlates) bathed by the same water within 4 blocks:
 * gobie 5, hareng 45, raie 38, anguille 12;</li>
 * <li>shore - 1 to 3 blocks of water, a shore within 6 blocks: gobie 65, hareng 25, raie 10;</li>
 * <li>basalt floor - 4 blocks of water or more over a floor of #fonds_peche_ecarlate: gobie 10, hareng 30, raie 60;</li>
 * <li>warm channel - the rest of the sea: gobie 15, hareng 65, raie 20.</li>
 * </ul>
 * An isolated pool keeps the game's fishing.
 */
public class ScarletFishingModifier extends LootModifier {

    public static final Supplier<Codec<ScarletFishingModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, ScarletFishingModifier::new)));
    private static final ResourceLocation FISHING = new ResourceLocation("minecraft", "gameplay/fishing");
    public static final TagKey<Block> VENTS = TagKey.create(Registries.BLOCK, BehemothMoon.id("events_ecarlates"));
    public static final TagKey<Block> FLOORS = TagKey.create(Registries.BLOCK, BehemothMoon.id("fonds_peche_ecarlate"));

    public ScarletFishingModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    /** Weights: gobie, hareng, raie, anguille. */
    public enum Spot {
        VENT(5, 45, 38, 12), SHORE(65, 25, 10, 0), FLOOR(10, 30, 60, 0), CHANNEL(15, 65, 20, 0);

        final int[] weights;

        Spot(int... w) {
            weights = w;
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
        if (!level.dimension().equals(Behemoon.LEVEL) || !level.getBiome(pos).is(Behemoon.SCARLET_SEA)) {
            return loot;
        }
        Spot spot = spot(level, origin);
        if (spot == null || loot.stream().noneMatch(s -> s.is(ItemTags.FISHES))) {
            return loot;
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
            loot.set(i, new ItemStack(draw(spot, ctx)));
        }
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    private static Item draw(Spot spot, LootContext ctx) {
        Item[] fish = {ScarletFarm.GOBIE_CRU.get(), ScarletFarm.HARENG_CRU.get(), ScarletFarm.RAIE_CRU.get(), ScarletFarm.ANGUILLE_CRU.get()};
        int[] ws = dev.behemothmoon.camp.Sechoir.bait(dev.behemothmoon.camp.Sechoir.angler(ctx), fish, spot.weights); // v2.29.0: a dried bait
        int total = 0;
        for (int x : ws) {
            total += x;
        }
        int roll = ctx.getRandom().nextInt(total);
        for (int i = 0; i < fish.length; i++) {
            roll -= ws[i];
            if (roll < 0) {
                return fish[i];
            }
        }
        return fish[1];
    }

    public static Spot spot(ServerLevel level, Vec3 origin) {
        BlockPos pos = BlockPos.containing(origin);
        int y = RegolithFishingModifier.surface(level, pos);
        if (y == Integer.MIN_VALUE) {
            return null;
        }
        BlockPos top = new BlockPos(pos.getX(), y, pos.getZ());
        if (!RegolithFishingModifier.sea(level, top)) {
            return null;
        }
        int depth = RegolithFishingModifier.depth(level, top);
        if (depth >= 4 && vent(level, top, depth)) {
            return Spot.VENT;
        }
        if (depth >= 1 && depth <= 3 && RegolithFishingModifier.shore(level, top, 6) <= 6) {
            return Spot.SHORE;
        }
        if (depth >= 4 && depth < 16 && level.getBlockState(top.below(depth)).is(FLOORS)) {
            return Spot.FLOOR;
        }
        return Spot.CHANNEL;
    }

    /** A scarlet magma within 4 blocks of the float's column, under the water and touching it (floor or wall). */
    static boolean vent(ServerLevel level, BlockPos top, int depth) {
        int bottom = top.getY() - Math.min(depth, 16);
        for (BlockPos p : BlockPos.betweenClosed(top.getX() - 4, bottom - 1, top.getZ() - 4, top.getX() + 4, top.getY(), top.getZ() + 4)) {
            if (!level.getBlockState(p).is(VENTS)) {
                continue;
            }
            for (Direction d : Direction.values()) {
                if (d != Direction.DOWN && level.getFluidState(p.relative(d)).is(FluidTags.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
