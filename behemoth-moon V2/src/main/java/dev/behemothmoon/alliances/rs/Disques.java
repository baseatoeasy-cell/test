package dev.behemothmoon.alliances.rs;

import com.refinedmods.refinedstorage.api.storage.StorageType;
import com.refinedmods.refinedstorage.api.storage.disk.IStorageDiskProvider;
import com.refinedmods.refinedstorage.api.storage.disk.StorageDiskSyncData;
import com.refinedmods.refinedstorage.apiimpl.API;
import dev.behemothmoon.alliances.Alliances;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/** v2.49.0 - the heliorite disks of Refined Storage: 64 million things, or a million buckets. */
public final class Disques {

    public static final int OBJETS = 65_536_000, MB = 1_048_576_000;

    private Disques() {
    }

    public static void enregistrer() {
        Alliances.ITEMS.register("disque_heliorite", () -> new Disque("disque_heliorite", StorageType.ITEM, OBJETS));
        Alliances.ITEMS.register("disque_heliorite_fluide", () -> new Disque("disque_heliorite_fluide", StorageType.FLUID, MB));
    }

    static final class Disque extends Alliances.Chose implements IStorageDiskProvider {
        private static final String ID = "Id";
        private final StorageType type;
        private final int place;

        Disque(String cle, StorageType type, int place) {
            super(cle, 1, Rarity.EPIC, ChatFormatting.GOLD);
            this.type = type;
            this.place = place;
        }

        @Override
        public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean tenu) {
            if (l instanceof ServerLevel w && !isValid(s) && e instanceof Player p) {
                UUID id = UUID.randomUUID();
                var m = API.instance().getStorageDiskManager(w);
                m.set(id, type == StorageType.ITEM ? API.instance().createDefaultItemDisk(w, place, p) : API.instance().createDefaultFluidDisk(w, place, p));
                m.markForSaving();
                setId(s, id);
            }
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            super.appendHoverText(s, l, t, f);
            if (isValid(s)) {
                API.instance().getStorageDiskSync().sendRequest(getId(s));
                StorageDiskSyncData d = API.instance().getStorageDiskSync().getData(getId(s));
                if (d != null) {
                    var q = API.instance().getQuantityFormatter();
                    boolean eau = type == StorageType.FLUID;
                    t.add(Component.translatable("misc.refinedstorage.storage.stored_capacity", eau ? q.formatInBucketForm(d.getStored()) : q.format(d.getStored()), eau ? q.formatInBucketForm(d.getCapacity()) : q.format(d.getCapacity()))
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        }

        @Override
        public int getEntityLifespan(ItemStack s, Level l) {
            return Integer.MAX_VALUE;
        }

        @Override
        public UUID getId(ItemStack s) {
            return s.getTag().getUUID(ID);
        }

        @Override
        public void setId(ItemStack s, UUID id) {
            s.getOrCreateTag().putUUID(ID, id);
        }

        @Override
        public boolean isValid(ItemStack s) {
            return s.hasTag() && s.getTag().hasUUID(ID);
        }

        @Override
        public int getCapacity(ItemStack s) {
            return place;
        }

        @Override
        public StorageType getType() {
            return type;
        }
    }
}
