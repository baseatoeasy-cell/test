package dev.behemothmoon.farm;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ValeFarm;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.21.0 - the Vale's soil and plants as the Overworld's (Alexandre: "une copie de l'Overworld, dans le thème du
 * mod"): a hoe on Selenian grass, soil or path makes Selenian farmland (nothing above), a shovel on Selenian grass or
 * soil makes a Selenian path; the dried frond block burns as long as a dried kelp block; the Vale's crops, seeds and
 * plants go in the composter.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ValeFarmEvents {

    private ValeFarmEvents() {
    }

    @SubscribeEvent
    public static void onTool(BlockEvent.BlockToolModificationEvent event) {
        BlockState state = event.getState();
        UseOnContext ctx = event.getContext();
        boolean grass = state.is(BehemoonBlocks.SELENIAN_GRASS_BLOCK.get());
        boolean soil = state.is(BehemoonBlocks.SELENIAN_SOIL.get());
        boolean path = state.is(ValeFarm.SELENIAN_PATH.get());
        if (event.getToolAction() == ToolActions.HOE_TILL && (grass || soil || path)) {
            if (ctx == null || ctx.getLevel().getBlockState(ctx.getClickedPos().above()).isAir()) {
                event.setFinalState(ValeFarm.SELENIAN_FARMLAND.get().defaultBlockState());
            }
        } else if (event.getToolAction() == ToolActions.SHOVEL_FLATTEN && (grass || soil)) {
            if (ctx == null || ctx.getLevel().getBlockState(ctx.getClickedPos().above()).isAir()) {
                event.setFinalState(ValeFarm.SELENIAN_PATH.get().defaultBlockState());
            }
        }
    }

    @SubscribeEvent
    public static void onFuel(FurnaceFuelBurnTimeEvent event) {
        if (event.getItemStack().is(ValeFarm.BLOC_FRONDES_ITEM.get())) {
            event.setBurnTime(4001); // as a dried kelp block: 20 items
        }
    }

    /** Called at common setup (enqueueWork): the composter takes the Vale's harvest like the Overworld's. */
    public static void compost() {
        java.util.function.BiConsumer<net.minecraft.world.level.ItemLike, Float> add = (item, chance) -> ComposterBlock.COMPOSTABLES.put(item.asItem(), chance);
        add.accept(ValeFarm.GRAINES_ORGE.get(), 0.3F);
        add.accept(ValeFarm.GRAINES_MELON.get(), 0.3F);
        add.accept(ValeFarm.FEVE.get(), 0.3F);
        add.accept(ValeFarm.FRONDE_SECHEE.get(), 0.3F);
        add.accept(ValeFarm.MOUSSE_DOUCE.get(), 0.3F);
        add.accept(ValeFarm.CRINIERE.get(), 0.3F);
        add.accept(ValeFarm.BLOC_FRONDES_ITEM.get(), 0.5F);
        add.accept(ValeFarm.TRANCHE_MELON.get(), 0.5F);
        add.accept(ValeFarm.GOUSSE.get(), 0.5F);
        add.accept(ValeFarm.TAPIS_MOUSSE_DOUCE_ITEM.get(), 0.3F);
        add.accept(ValeFarm.ORGE.get(), 0.65F);
        add.accept(ValeFarm.NAVET.get(), 0.65F);
        add.accept(ValeFarm.MELON_ITEM.get(), 0.65F);
        add.accept(ValeFarm.FOURRAGE.get(), 0.65F);
        add.accept(ValeFarm.BLOC_MOUSSE_DOUCE_ITEM.get(), 0.65F);
        add.accept(ValeFarm.NAVET_ROTI.get(), 0.85F);
        add.accept(ValeFarm.PAIN.get(), 0.85F);
        // v2.23.0 - the Croissant's terraces
        add.accept(dev.behemothmoon.registry.RegolithFarm.GRAINES_SEIGLE.get(), 0.3F);
        add.accept(dev.behemothmoon.registry.RegolithFarm.BOUTURE_PRUNELLIER.get(), 0.3F);
        add.accept(dev.behemothmoon.registry.RegolithFarm.LAMELLE.get(), 0.3F);
        add.accept(dev.behemothmoon.registry.RegolithFarm.PRUNELLE.get(), 0.5F);
        add.accept(dev.behemothmoon.registry.RegolithFarm.SEIGLE.get(), 0.65F);
        add.accept(dev.behemothmoon.registry.RegolithFarm.FOURRAGE.get(), 0.65F);
        add.accept(dev.behemothmoon.registry.RegolithFarm.PAIN.get(), 0.85F);
        add.accept(BehemoonBlocks.SELENIAN_GRASS.get(), 0.3F);
        add.accept(BehemoonBlocks.JADE_FERN.get(), 0.65F);
        add.accept(BehemoonBlocks.TALL_SELENIAN_GRASS.get(), 0.5F);
        add.accept(BehemoonBlocks.LUMEN_FROND.get(), 0.3F);
    }
}
