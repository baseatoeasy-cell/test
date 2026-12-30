package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Heritages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * v2.48.0 - the hammer of ancient gold (Golden Warden): it takes five blocks by five in the face it strikes, stone and earth alike; sneaking, one.
 * Each block is broken by the player himself, so that claims, enchantments, experience and every mod have their say.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class MarteauDore extends PickaxeItem implements Heritages.Relief {

    public static final int RAYON = 2;
    private static boolean casse;

    MarteauDore() {
        super(new Lame.Metal(9000, 16), 11, -3.0F, new Properties().durability(9000).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public String modele() {
        return "butin_marteau_dore";
    }

    private static boolean terre(BlockState s) {
        return s.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    @Override
    public float getDestroySpeed(ItemStack s, BlockState b) {
        return terre(b) ? speed : super.getDestroySpeed(s, b);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack s, BlockState b) {
        return terre(b) || super.isCorrectToolForDrops(s, b);
    }

    @Override
    public boolean canPerformAction(ItemStack s, ToolAction a) {
        return super.canPerformAction(s, a) || a == ToolActions.SHOVEL_DIG;
    }

    /** What goes with the block he strikes (that one not counted), or nothing if he sneaks. */
    public static List<BlockPos> avec(Player p, BlockPos at, Direction face) {
        List<BlockPos> l = new ArrayList<>();
        Level w = p.level();
        ItemStack s = p.getMainHandItem();
        BlockState c = w.getBlockState(at);
        if (p.isSecondaryUseActive() || c.isAir() || !s.isCorrectToolForDrops(c)) {
            return l;
        }
        float dur = c.getDestroySpeed(w, at);
        for (int a = -RAYON; a <= RAYON; a++) {
            for (int b = -RAYON; b <= RAYON; b++) {
                BlockPos q = switch (face.getAxis()) {
                    case Y -> at.offset(a, 0, b);
                    case X -> at.offset(0, a, b);
                    default -> at.offset(a, b, 0);
                };
                if (q.equals(at)) {
                    continue;
                }
                BlockState o = w.getBlockState(q);
                float d = o.getDestroySpeed(w, q);
                // (nothing much harder than the one he struck; no chest, no machine)
                if (!o.isAir() && d >= 0 && d <= Math.max(dur * 3, dur + 3) && o.getFluidState().isEmpty() && !o.hasBlockEntity() && s.isCorrectToolForDrops(o)) {
                    l.add(q);
                }
            }
        }
        return l;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void brise(BlockEvent.BreakEvent e) {
        if (casse || !(e.getPlayer() instanceof ServerPlayer p) || !(p.getMainHandItem().getItem() instanceof MarteauDore) || p.isCreative() && p.isSecondaryUseActive()) {
            return;
        }
        HitResult h = p.pick(Math.max(5, p.getAttributeValue(ForgeMod.BLOCK_REACH.get())) + 1, 1, false);
        Direction face = h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK ? b.getDirection() : Direction.orderedByNearest(p)[0].getOpposite();
        List<BlockPos> l = avec(p, e.getPos(), face);
        casse = true;
        try {
            for (BlockPos q : l) {
                if (!(p.getMainHandItem().getItem() instanceof MarteauDore)) {
                    break; // (it broke)
                }
                p.gameMode.destroyBlock(q);
            }
        } finally {
            casse = false;
        }
        if (l.size() >= 24) {
            dev.behemothmoon.advancement.ModTriggers.award(p, "cinq_par_cinq");
        }
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        Arsenal.lignes("marteau_dore", t, ChatFormatting.GOLD);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> c) {
        Heritages.rendu(c);
    }
}
