package dev.behemoon.ironworks;

import dev.behemoon.ironworks.chest.RemoteChestMenu;
import dev.behemoon.ironworks.furnace.FurnaceEntity;
import ironfurnaces.tileentity.furnaces.BlockIronFurnaceTileBase;
import dev.behemoon.ironworks.chest.TierChestBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;

/**
 * Right-click a chest: the link remembers it. Right-click one of the furnaces: what it cooks goes to that chest, wherever it is.
 * Right-click in the air: a remembered Heliorite Chest opens, from anywhere.
 */
public class EnderLink extends Item {

    public EnderLink(Properties properties) {
        super(properties);
    }

    @Nullable
    public static Link linkOf(ItemStack stack) {
        return Link.read(stack.getTagElement("EnderLink"));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockEntity entity = level.getBlockEntity(context.getClickedPos());
        if (player == null || entity == null) {
            return InteractionResult.PASS;
        }
        if (entity instanceof FurnaceEntity furnace) {
            if (!level.isClientSide) {
                linkFurnace(stack, player, furnace);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (entity instanceof BlockIronFurnaceTileBase) {
            tell(player, "low_furnace", ChatFormatting.RED);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (Link.handlerOf(entity) == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            Component name = entity instanceof Nameable nameable ? nameable.getDisplayName() : entity.getBlockState().getBlock().getName();
            Link link = Link.of(level, context.getClickedPos(), name);
            stack.getOrCreateTag().put("EnderLink", link.write());
            tell(player, entity instanceof ChestBlockEntity && isHeliorite(entity) ? "remembered_heliorite" : "remembered", ChatFormatting.AQUA, link.describe());
            ding(player, 1.4F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean isHeliorite(BlockEntity entity) {
        return entity.getBlockState().getBlock() instanceof TierChestBlock && Tier.of(entity.getBlockState()).has(Tier.HELIORITE);
    }

    private static void linkFurnace(ItemStack stack, Player player, FurnaceEntity furnace) {
        if (player.isSecondaryUseActive()) {
            furnace.setLink(null);
            tell(player, "unlinked", ChatFormatting.GRAY);
            ding(player, 0.7F);
            return;
        }
        Link link = linkOf(stack);
        if (link == null) {
            tell(player, "empty", ChatFormatting.RED);
            return;
        }
        furnace.setLink(link);
        tell(player, "linked", ChatFormatting.GREEN, link.describe());
        ding(player, 1.8F);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            Link link = linkOf(stack);
            if (link == null) {
                tell(player, "empty", ChatFormatting.RED);
            } else if (!(link.find(server.server) instanceof ChestBlockEntity chest)) {
                tell(player, link.level(server.server) != null && link.level(server.server).isLoaded(link.pos()) ? "not_heliorite" : "far", ChatFormatting.RED);
            } else if (!isHeliorite(chest)) {
                tell(player, "not_heliorite", ChatFormatting.RED);
            } else {
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS, 0.5F, 1.2F);
                RemoteChestMenu.open(server, chest);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void tell(Player player, String key, ChatFormatting color, Object... args) {
        if (!player.level().isClientSide) {
            player.displayClientMessage(Component.translatable("message.behemoon_ironworks." + key, args).withStyle(color), true);
        }
    }

    private static void ding(Player player, float pitch) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, pitch);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return linkOf(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        Link link = linkOf(stack);
        if (link != null) {
            lines.add(Component.translatable("tooltip.behemoon_ironworks.linked", link.describe()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        for (int i = 1; i <= 3; i++) {
            lines.add(Component.translatable("tooltip.behemoon_ironworks.link." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
