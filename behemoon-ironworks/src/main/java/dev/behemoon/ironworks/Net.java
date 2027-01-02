package dev.behemoon.ironworks;

import dev.behemoon.ironworks.chest.ChestContent;
import dev.behemoon.ironworks.chest.ChestPowers;
import dev.behemoon.ironworks.chest.RemoteChestMenu;
import dev.behemoon.ironworks.chest.TierChestBlock;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;

/** The switches of the powers, between the chest and its screen. */
@Mod.EventBusSubscriber(modid = Ironworks.MODID)
public final class Net {

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Ironworks.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Net() {
    }

    static void register() {
        CHANNEL.registerMessage(0, Switches.class, Switches::write, Switches::read, Switches::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Press.class, Press::write, Press::read, Press::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void press(int menu, int power) {
        CHANNEL.sendToServer(new Press(menu, power));
    }

    /** The chest that this player has open, if it is one of ours. */
    @Nullable
    private static ChestBlockEntity open(AbstractContainerMenu menu) {
        ChestBlockEntity chest = menu instanceof RemoteChestMenu remote ? remote.chest()
                : menu instanceof StorageContainerMenu storage && storage.getStorageBlockEntity() instanceof ChestBlockEntity here ? here : null;
        return chest != null && chest.getBlockState().getBlock() instanceof TierChestBlock ? chest : null;
    }

    private static void tell(ServerPlayer player, AbstractContainerMenu menu, ChestBlockEntity chest) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Switches(menu.containerId, ChestPowers.switches(chest)));
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        ChestBlockEntity chest = open(event.getContainer());
        if (chest != null && event.getEntity() instanceof ServerPlayer player) {
            tell(player, event.getContainer(), chest);
        }
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        ChestBlockEntity chest = open(event.getContainer());
        if (chest != null && event.getEntity() instanceof ServerPlayer player) {
            ChestPowers.closed(player, chest);
        }
    }

    /** Sophisticated Storage forbids breaking a chest that would spill too many stacks. Ours spill nothing. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeBreak(BlockEvent.BreakEvent event) {
        pack(event, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void afterBreak(BlockEvent.BreakEvent event) {
        pack(event, false);
    }

    private static void pack(BlockEvent.BreakEvent event, boolean packed) {
        if (event.getState().getBlock() instanceof TierChestBlock && event.getLevel().getBlockEntity(event.getPos()) instanceof ChestBlockEntity half) {
            ChestBlockEntity chest = ChestContent.main(half);
            if (!chest.isLinkedStorage()) {
                chest.setPacked(packed);
            }
        }
    }

    public record Switches(int menu, int on) {

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(menu).writeByte(on);
        }

        static Switches read(FriendlyByteBuf buffer) {
            return new Switches(buffer.readVarInt(), buffer.readByte());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemoon.ironworks.client.PowerButtons.receive(menu, on)));
            context.get().setPacketHandled(true);
        }
    }

    public record Press(int menu, int power) {

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(menu).writeByte(power);
        }

        static Press read(FriendlyByteBuf buffer) {
            return new Press(buffer.readVarInt(), buffer.readByte());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                ChestBlockEntity chest = player == null || player.containerMenu.containerId != menu ? null : open(player.containerMenu);
                if (chest != null && player.containerMenu.stillValid(player) && ChestPowers.has(Tier.of(chest.getBlockState()), power)) {
                    ChestPowers.toggle(chest, power);
                    tell(player, player.containerMenu, chest);
                }
            });
            context.get().setPacketHandled(true);
        }
    }
}
