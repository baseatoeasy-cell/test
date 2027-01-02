package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkHooks;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.ISyncedContainer;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedcore.util.NoopStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;

/**
 * A Heliorite Chest opened from afar with an Ender Link. The usual screen looks for the chest in the world of the player, where
 * it may not be: here the player's side works on a copy of its settings, and the slots fill themselves as in any other screen.
 */
public class RemoteChestMenu extends StorageContainerMenuBase<IStorageWrapper> implements ISyncedContainer {

    public final Tier tier;
    /** On the server only. */
    @Nullable
    private final ChestBlockEntity chest;

    private RemoteChestMenu(int id, Player player, IStorageWrapper storage, Tier tier, @Nullable ChestBlockEntity chest) {
        super(Ironworks.REMOTE_MENU.get(), id, player, storage, NoopStorageWrapper.INSTANCE, -1, false);
        this.tier = tier;
        this.chest = chest;
    }

    public static void open(ServerPlayer player, ChestBlockEntity half) {
        ChestBlockEntity chest = ChestContent.main(half);
        Tier tier = Tier.of(chest.getBlockState());
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, p) -> new RemoteChestMenu(id, p, chest.getStorageWrapper(), tier, chest), chest.getMenuDisplayName()), buffer -> {
            CompoundTag settings = chest.getStorageWrapper().save(new CompoundTag());
            settings.remove(StorageWrapper.CONTENTS_TAG);
            buffer.writeEnum(tier);
            buffer.writeVarInt(chest.getStorageWrapper().getInventoryHandler().getSlots());
            buffer.writeVarInt(chest.getStorageWrapper().getUpgradeHandler().getSlots());
            buffer.writeNbt(settings);
        });
    }

    public static RemoteChestMenu read(int id, Inventory inventory, FriendlyByteBuf buffer) {
        Tier tier = buffer.readEnum(Tier.class);
        int slots = buffer.readVarInt();
        int upgrades = buffer.readVarInt();
        CompoundTag settings = buffer.readNbt();
        ChestBlockEntity copy = Ironworks.CHESTS.get(tier).get().newBlockEntity(BlockPos.ZERO, Ironworks.CHESTS.get(tier).get().defaultBlockState());
        StorageWrapper storage = copy.getStorageWrapper();
        if (settings != null) {
            storage.load(settings);
        }
        storage.changeSize(slots - storage.getInventoryHandler().getSlots(), upgrades - storage.getUpgradeHandler().getSlots());
        return new RemoteChestMenu(id, inventory.player, storage, tier, null);
    }

    @Nullable
    public ChestBlockEntity chest() {
        return chest;
    }

    @Override
    public Optional<BlockPos> getBlockPosition() {
        return Optional.ofNullable(chest).map(ChestBlockEntity::getBlockPos);
    }

    @Override
    public Optional<Entity> getEntity() {
        return Optional.empty();
    }

    @Override
    protected StorageUpgradeSlot instantiateUpgradeSlot(UpgradeHandler upgrades, int slot) {
        return new StorageUpgradeSlot(upgrades, slot) {
            @Override
            protected void onUpgradeChanged() {
                // nothing to draw on the chest from here
            }
        };
    }

    /** Its settings (memory, display...) are changed at the chest. */
    @Override
    public void openSettings() {
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.behemoon_ironworks.settings_far"), true);
    }

    @Override
    protected boolean storageItemHasChanged() {
        return false;
    }

    @Override
    public boolean detectSettingsChangeAndReload() {
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return chest == null || !chest.isRemoved() && !chest.isPacked() && chest.getLevel() != null && chest.getLevel().isLoaded(chest.getBlockPos()) && player.isAlive();
    }
}
