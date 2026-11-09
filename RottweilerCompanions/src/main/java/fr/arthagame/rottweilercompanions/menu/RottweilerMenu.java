package fr.arthagame.rottweilercompanions.menu;

import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import fr.arthagame.rottweilercompanions.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Menu du Rottweiler (sans slot). Les valeurs affichées passent par un ContainerData
 * synchronisé automatiquement par Minecraft, et les boutons passent par
 * {@link #clickMenuButton} (paquet vanilla) : aucun canal réseau custom n'est nécessaire.
 */
public class RottweilerMenu extends AbstractContainerMenu {
    public static final int D_MODE = 0;
    public static final int D_LEVEL = 1;
    public static final int D_XP = 2;
    public static final int D_XP_NEXT = 3;
    public static final int D_POINTS = 4;
    /** 4 index consécutifs : un rang par {@link fr.arthagame.rottweilercompanions.entity.DogStat}. */
    public static final int D_RANK_0 = 5;
    public static final int D_GROWTH = 9;
    public static final int D_HEALTH = 10;
    public static final int D_MAX_HEALTH = 11;
    public static final int D_DAMAGE = 12;
    public static final int D_ARMOR = 13;
    public static final int D_SPEED = 14;
    public static final int D_KILLS = 15;
    public static final int DATA_COUNT = 16;

    @Nullable
    private final RottweilerEntity dog;
    private final ContainerData data;

    /** Côté serveur. */
    public RottweilerMenu(int containerId, Inventory inventory, RottweilerEntity dog) {
        this(containerId, dog, dog.createMenuData());
    }

    /** Côté client : l'id de l'entité est envoyé par NetworkHooks.openScreen. */
    public RottweilerMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, findDog(inventory, buf), new SimpleContainerData(DATA_COUNT));
    }

    private RottweilerMenu(int containerId, @Nullable RottweilerEntity dog, ContainerData data) {
        super(ModMenus.ROTTWEILER.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.dog = dog;
        this.data = data;
        this.addDataSlots(data);
    }

    @Nullable
    private static RottweilerEntity findDog(Inventory inventory, @Nullable FriendlyByteBuf buf) {
        if (buf == null) return null;
        Entity entity = inventory.player.level().getEntity(buf.readVarInt());
        return entity instanceof RottweilerEntity rottweiler ? rottweiler : null;
    }

    @Nullable
    public RottweilerEntity getDog() {
        return dog;
    }

    public int get(int index) {
        return data.get(index);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return dog != null && dog.isAlive() && dog.handleMenuButton(player, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return dog != null && dog.isAlive() && dog.isOwnedBy(player) && player.distanceToSqr(dog) < 12.0D * 12.0D;
    }
}
