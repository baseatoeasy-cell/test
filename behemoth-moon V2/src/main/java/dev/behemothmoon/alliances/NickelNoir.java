package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.Tempering;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** v2.49.0 - black nickel: at the very bottom of the scarlet lands, and only for a pickaxe tempered to rank III. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class NickelNoir {

    public static final int RANG = 3;

    private NickelNoir() {
    }

    public static boolean assez(ItemStack s) {
        return s != null && s.canPerformAction(ToolActions.PICKAXE_DIG) && Tempering.rank(s) >= RANG;
    }

    public static final class Minerai extends DropExperienceBlock {
        Minerai(Properties p) {
            super(p, UniformInt.of(8, 16));
        }

        @Override
        public boolean canHarvestBlock(BlockState s, BlockGetter w, BlockPos at, Player p) {
            return assez(p.getMainHandItem());
        }

        /** (Drills, quarries and explosions carry no such pickaxe either.) */
        @Override
        @SuppressWarnings("deprecation")
        public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) {
            return assez(b.getOptionalParameter(LootContextParams.TOOL)) ? super.getDrops(s, b) : List.of();
        }
    }

    @SubscribeEvent
    public static void frappe(PlayerInteractEvent.LeftClickBlock e) {
        Player p = e.getEntity();
        if (!e.getLevel().isClientSide && !p.isCreative() && e.getLevel().getBlockState(e.getPos()).is(Alliances.MINERAI.get()) && !assez(p.getMainHandItem())) {
            p.displayClientMessage(Component.translatable("behemothmoon.alliances.nickel.rang").withStyle(ChatFormatting.RED), true);
        }
    }
}
