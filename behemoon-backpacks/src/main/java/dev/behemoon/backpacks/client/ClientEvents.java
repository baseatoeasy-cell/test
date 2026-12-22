package dev.behemoon.backpacks.client;

import dev.behemoon.backpacks.BehemoonBackpacks;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;

/** Cloth / border dye colours, exactly like the Sophisticated Backpacks ones. */
@Mod.EventBusSubscriber(modid = BehemoonBackpacks.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    private static final int DEFAULT_MAIN = 13394234;
    private static final int DEFAULT_ACCENT = 6434330;

    private ClientEvents() {}

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            if (tint > 1 || !(stack.getItem() instanceof BackpackItem)) return -1;
            return tint == 0 ? BackpackItem.getMainColor(stack) : BackpackItem.getAccentColor(stack);
        }, BehemoonBackpacks.BACKPACKS.stream().map(RegistryObject::get).toArray(ItemLike[]::new));
    }

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (tint < 0 || tint > 1 || pos == null || level == null) return -1;
            return WorldHelper.getBlockEntity(level, pos, BackpackBlockEntity.class)
                    .map(be -> tint == 0 ? be.getMainColor() : be.getAccentColor())
                    .orElse(tint == 0 ? DEFAULT_MAIN : DEFAULT_ACCENT);
        }, BehemoonBackpacks.BACKPACK_BLOCKS.stream().map(RegistryObject::get).toArray(Block[]::new));
    }
}
