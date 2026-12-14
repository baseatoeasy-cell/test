package dev.behemothmoon.farm;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ValeFarm;
import dev.behemothmoon.world.Behemoon;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * v2.20.0 - fishing in the Vale (sheet 04): with an ordinary rod, the fish of a catch made from a Vale spot become the
 * Vale's own, drawn on the spot's table (the junk and treasure of the game stay as they are):
 * <ul>
 * <li>frond bank - 1 to 3 blocks of water under the float, an adult frond within 4 blocks (takes precedence):
 * jade fish 28, Deux-Rames 36, frond gudgeon 24, Ilun trout 8, root eel 4;</li>
 * <li>root pool - 2 blocks of water or more under the cover of a cave of the Vale, a jade root within 4 blocks:
 * 18 / 0 / 10 / 12 / 60;</li>
 * <li>open river - 2 blocks of water or more in a large enough water: 56 / 0 / 18 / 22 / 4.</li>
 * </ul>
 * A small isolated pond keeps the game's fishing. Exactly one raw fish per catch; when it is a Jade Fish or a
 * Deux-Rames and one swims within 8 blocks of the float, that one is the fish caught (it leaves the water).
 */
public class ValeFishingModifier extends LootModifier {

    public static final Supplier<Codec<ValeFishingModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, ValeFishingModifier::new)));
    private static final ResourceLocation FISHING = new ResourceLocation("minecraft", "gameplay/fishing");

    public ValeFishingModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    enum Spot {
        RIVER(56, 0, 18, 22, 4), FRONDS(28, 36, 24, 8, 4), ROOTS(18, 0, 10, 12, 60);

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
        if (!level.dimension().equals(Behemoon.LEVEL) || !level.getBiome(pos).is(Behemoon.SELENIAN_VALE)) {
            return loot;
        }
        Spot spot = spot(level, pos);
        if (spot == null) {
            return loot;
        }
        boolean caught = false;
        for (int i = 0; i < loot.size(); i++) {
            if (!loot.get(i).is(ItemTags.FISHES) || caught) {
                if (loot.get(i).is(ItemTags.FISHES)) {
                    loot.set(i, ItemStack.EMPTY);
                }
                continue;
            }
            caught = true;
            Item fish = draw(spot, ctx);
            loot.set(i, new ItemStack(fish));
            if (fish == ValeFarm.POISSON_JADE_CRU.get()) {
                takeOne(level, origin, "poisson_de_jade");
            } else if (fish == ValeFarm.DEUX_RAMES_CRU.get()) {
                takeOne(level, origin, "deux_rames");
            }
        }
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    private static Item draw(Spot spot, LootContext ctx) {
        Item[] fish = {ValeFarm.POISSON_JADE_CRU.get(), ValeFarm.DEUX_RAMES_CRU.get(), ValeFarm.GOUJON_CRU.get(),
                ValeFarm.TRUITE_CRU.get(), ValeFarm.ANGUILLE_CRU.get()};
        int[] ws = dev.behemothmoon.camp.Sechoir.bait(dev.behemothmoon.camp.Sechoir.angler(ctx), fish, spot.weights); // v2.29.0: a dried bait
        int total = 0;
        for (int w : ws) {
            total += w;
        }
        int roll = ctx.getRandom().nextInt(total);
        for (int i = 0; i < fish.length; i++) {
            roll -= ws[i];
            if (roll < 0) {
                return fish[i];
            }
        }
        return fish[0];
    }

    /** The real fish nearest to the float, if one swims there: it is the one caught. */
    private static void takeOne(ServerLevel level, Vec3 origin, String species) {
        BehemoonCreature best = null;
        double bd = Double.MAX_VALUE;
        for (BehemoonCreature c : level.getEntitiesOfClass(BehemoonCreature.class, new AABB(origin, origin).inflate(8.0),
                e -> e.isAlive() && e.isInWater() && e.baseSpecies().id.equals(species))) {
            double d = c.distanceToSqr(origin);
            if (d < bd) {
                bd = d;
                best = c;
            }
        }
        if (best != null) {
            best.remove(Entity.RemovalReason.DISCARDED);
        }
    }

    static int depth(ServerLevel level, BlockPos pos) {
        BlockPos p = pos;
        while (!level.getFluidState(p).is(FluidTags.WATER) && p.getY() > pos.getY() - 2) {
            p = p.below();
        }
        int d = 0;
        while (level.getFluidState(p).is(FluidTags.WATER) && d < 16) {
            d++;
            p = p.below();
        }
        return d;
    }

    static Spot spot(ServerLevel level, BlockPos pos) {
        int depth = depth(level, pos);
        if (depth == 0) {
            return null;
        }
        boolean frond = false;
        boolean root = false;
        int water = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -4, -4), pos.offset(4, 2, 4))) {
            var st = level.getBlockState(p);
            if (st.is(BehemoonBlocks.LUMEN_FROND.get()) && st.getValue(LumenFrondBlock.AGE) == 3) {
                frond = true;
            }
            if (st.is(BlockTags.LOGS) && st.is(BehemoonBlocks.JADE_LOG.get())) {
                root = true;
            }
            if (level.getFluidState(p).is(FluidTags.WATER)) {
                water++;
            }
        }
        if (frond && depth <= 3) {
            return Spot.FRONDS;
        }
        if (depth >= 2 && root && !level.canSeeSky(pos.above())) {
            return Spot.ROOTS;
        }
        // a stream of the Vale, not a small pond: enough water around the float
        if (depth >= 2 && water >= 120) {
            return Spot.RIVER;
        }
        return null;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
