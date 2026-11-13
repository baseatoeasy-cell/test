package dev.thievestides.item;

import dev.thievestides.CaptainNames;
import dev.thievestides.ThievesTides;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A Navy wanted poster. Read it (right-click) to receive a target: a named pirate captain hiding on a pirate
 * island (or sailing nearby). Bring his medallion back to the Navy for the bounty.
 */
public class WantedPosterItem extends Item {
    public static final TagKey<Structure> PIRATE_ISLANDS = TagKey.create(Registries.STRUCTURE, ThievesTides.id("pirate_islands"));

    public WantedPosterItem(Properties properties) {
        super(properties);
    }

    public static boolean isAssigned(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains("BountyId");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (isAssigned(stack)) {
            CompoundTag tag = stack.getTag();
            int x = tag.getInt("TargetX"), z = tag.getInt("TargetZ");
            int dist = (int) Math.sqrt(player.distanceToSqr(x + 0.5, player.getY(), z + 0.5));
            player.sendSystemMessage(Component.translatable("message.thieves_tides.poster.where", tag.getString("CaptainName"), x, z, dist,
                    direction(player, x, z)).withStyle(ChatFormatting.GOLD));
            return InteractionResultHolder.success(stack);
        }
        ServerLevel server = (ServerLevel) level;
        BlockPos target = server.findNearestMapStructure(PIRATE_ISLANDS, player.blockPosition(), 64, false);
        boolean island = target != null && target.distSqr(player.blockPosition()) > 48 * 48;
        if (!island) {
            double a = player.getRandom().nextDouble() * Math.PI * 2;
            int d = 350 + player.getRandom().nextInt(250);
            target = new BlockPos(player.getBlockX() + (int) (Math.cos(a) * d), level.getSeaLevel(), player.getBlockZ() + (int) (Math.sin(a) * d));
        }
        // Split one poster out of the stack.
        ItemStack poster = stack.split(1);
        CompoundTag tag = poster.getOrCreateTag();
        String name = CaptainNames.random(player.getRandom());
        long id = player.getRandom().nextLong();
        if (id == 0) id = 1;
        tag.putString("CaptainName", name);
        tag.putLong("BountyId", id);
        tag.putInt("TargetX", target.getX());
        tag.putInt("TargetZ", target.getZ());
        tag.putBoolean("Island", island);
        if (stack.isEmpty()) player.setItemInHand(hand, poster);
        else if (!player.getInventory().add(poster)) player.drop(poster, false);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.poster.assigned", name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.translatable(island ? "message.thieves_tides.poster.island" : "message.thieves_tides.poster.sea",
                target.getX(), target.getZ(), direction(player, target.getX(), target.getZ())).withStyle(ChatFormatting.YELLOW));
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    private static Component direction(Player player, int x, int z) {
        double a = Math.toDegrees(Math.atan2(z - player.getZ(), x - player.getX()));
        // 0° = east; convert to compass (N = -Z)
        String[] keys = {"east", "southeast", "south", "southwest", "west", "northwest", "north", "northeast"};
        int i = Mth.positiveModulo((int) Math.round(a / 45.0), 8);
        return Component.translatable("direction.thieves_tides." + keys[i]);
    }

    /** Removes the poster that matches a redeemed bounty. */
    public static void removeMatching(Player player, long bountyId) {
        if (bountyId == 0) return;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ThievesTides.WANTED_POSTER.get()) && s.getTag() != null && s.getTag().getLong("BountyId") == bountyId) {
                inv.removeItem(i, 1);
                return;
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isAssigned(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!isAssigned(stack)) {
            tooltip.add(Component.translatable("item.thieves_tides.wanted_poster.blank").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return;
        }
        CompoundTag tag = stack.getTag();
        tooltip.add(Component.translatable("item.thieves_tides.wanted_poster.target", tag.getString("CaptainName")).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("item.thieves_tides.wanted_poster.coords", tag.getInt("TargetX"), tag.getInt("TargetZ")).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("item.thieves_tides.wanted_poster.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
