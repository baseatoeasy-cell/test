package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.IWConfig;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;

/** The powers of the metals: magnet, refill, repair, chunk kept loaded. Their switches are kept with the chest, on both halves of a double one. */
public final class ChestPowers {

    public static final int MAGNET = 0;
    public static final int REFILL = 1;
    public static final int COUNT = 2;
    /** What the Selenite Chest must leave as it is, though it is a tool, a weapon or an armor. */
    public static final TagKey<Item> NOT_REPAIRED = ItemTags.create(Ironworks.id("not_repaired"));
    private static final String KEY = "Ironworks";
    private static final String[] OFF = {"MagnetOff", "RefillOff"};
    private static final Tier[] FROM = {Tier.LUNAR_SILVER, Tier.SANGUINITE};

    private ChestPowers() {
    }

    public static ParticleOptions particle(Tier tier) {
        return switch (tier) {
            case ENDERITE -> ParticleTypes.REVERSE_PORTAL;
            case LUNAR_SILVER -> ParticleTypes.END_ROD;
            case SANGUINITE -> ParticleTypes.CRIMSON_SPORE;
            case SELENITE -> ParticleTypes.GLOW;
            case HELIORITE -> ParticleTypes.WAX_ON;
        };
    }

    // ---- the switches and the owner

    public static boolean has(Tier tier, int power) {
        return power >= 0 && power < COUNT && tier.has(FROM[power]);
    }

    public static boolean isOn(ChestBlockEntity chest, int power) {
        return !chest.getPersistentData().getCompound(KEY).getBoolean(OFF[power]);
    }

    /** The switches as one number, for the screen. */
    public static int switches(ChestBlockEntity chest) {
        return (isOn(chest, MAGNET) ? 1 : 0) | (isOn(chest, REFILL) ? 2 : 0);
    }

    public static void toggle(ChestBlockEntity chest, int power) {
        CompoundTag data = chest.getPersistentData().getCompound(KEY).copy();
        data.putBoolean(OFF[power], isOn(chest, power));
        write(chest, data);
    }

    private static void write(ChestBlockEntity chest, CompoundTag data) {
        chest.getPersistentData().put(KEY, data.copy());
        chest.setChanged();
        ChestBlockEntity other = other(chest);
        if (other != null) {
            other.getPersistentData().put(KEY, data.copy());
            other.setChanged();
        }
    }

    @Nullable
    private static ChestBlockEntity other(ChestBlockEntity chest) {
        BlockPos pos = TierChestBlock.otherHalf(chest.getBlockPos(), chest.getBlockState());
        return pos != null && chest.getLevel() != null && chest.getLevel().isLoaded(pos) && chest.getLevel().getBlockEntity(pos) instanceof ChestBlockEntity other ? other : null;
    }

    static void copy(ChestBlockEntity from, ChestBlockEntity to) {
        to.getPersistentData().put(KEY, from.getPersistentData().getCompound(KEY).copy());
    }

    static void fromFirstVersion(ChestBlockEntity chest, CompoundTag tag) {
        CompoundTag data = new CompoundTag();
        data.putBoolean(OFF[MAGNET], tag.contains("Magnet") && !tag.getBoolean("Magnet"));
        data.putBoolean(OFF[REFILL], tag.contains("Refill") && !tag.getBoolean("Refill"));
        if (tag.hasUUID("Owner")) {
            data.putUUID("Owner", tag.getUUID("Owner"));
        }
        chest.getPersistentData().put(KEY, data);
    }

    /** A chest placed beside another one takes its settings and its owner. */
    static void placed(ChestBlockEntity chest, @Nullable UUID placer) {
        ChestBlockEntity other = other(chest);
        CompoundTag data = (other != null && other.getPersistentData().contains(KEY) ? other : chest).getPersistentData().getCompound(KEY).copy();
        if (placer != null && (other == null || !data.hasUUID("Owner"))) {
            data.putUUID("Owner", placer);
        }
        write(chest, data);
        if (chest.getLevel() instanceof ServerLevel server) {
            checkLoaded(server, chest.getBlockPos(), Tier.of(chest.getBlockState()));
            if (other != null) {
                checkLoaded(server, other.getBlockPos(), Tier.of(chest.getBlockState()));
            }
        }
    }

    static void grant(Player player, String name) {
        Advancement advancement = player instanceof ServerPlayer server ? server.server.getAdvancements().getAdvancement(Ironworks.id(name)) : null;
        if (advancement != null) {
            ((ServerPlayer) player).getAdvancements().award(advancement, "done");
        }
    }

    /** When the screen of a chest closes. */
    public static void closed(Player player, ChestBlockEntity chest) {
        if (!InventoryHelper.isEmpty(chest.getStorageWrapper().getUpgradeHandler())) {
            grant(player, "chest_upgrades_in");
        }
    }

    // ---- at work

    static void work(ServerLevel level, BlockPos pos, ChestBlockEntity chest) {
        if (chest.isPacked()) {
            ChestContent.giveBack(chest);
        }
        int beat = (int) Math.floorMod(level.getGameTime() + pos.hashCode(), 200L);
        Tier tier = Tier.of(chest.getBlockState());
        if (beat == 3) {
            checkLoaded(level, pos, tier);
        }
        if (beat % 10 != 0 && beat % 10 != 5 && beat % 20 != 7 || !chest.isMainChest()) {
            return;
        }
        if (beat % 10 == 0 && tier.has(Tier.LUNAR_SILVER) && IWConfig.MAGNET_RADIUS.get() > 0 && isOn(chest, MAGNET)) {
            draw(level, pos, chest, tier);
        }
        if (beat % 10 == 5 && tier.has(Tier.SANGUINITE) && IWConfig.REFILL_RADIUS.get() > 0 && isOn(chest, REFILL)) {
            refillOwner(level, pos, chest);
        }
        if (beat % 20 == 7 && tier.has(Tier.SELENITE) && IWConfig.REPAIR.get() > 0.0D) {
            repair(chest);
        }
    }

    /** Lunar Silver: the items dropped around it come in (the upgrades see them: a void upgrade voids them, and so on). */
    private static void draw(ServerLevel level, BlockPos pos, ChestBlockEntity chest, Tier tier) {
        AABB box = new AABB(pos);
        BlockPos other = TierChestBlock.otherHalf(pos, chest.getBlockState());
        if (other != null) {
            box = box.minmax(new AABB(other));
        }
        IItemHandler inventory = chest.getStorageWrapper().getInventoryForUpgradeProcessing();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box.inflate(IWConfig.MAGNET_RADIUS.get()),
                e -> e.isAlive() && !e.hasPickUpDelay() && !e.getPersistentData().contains("PreventRemoteMovement"))) {
            ItemStack stack = item.getItem();
            int before = stack.getCount();
            ItemStack rest = InventoryHelper.insertIntoInventory(stack.copy(), inventory, false);
            if (rest.getCount() == before) {
                continue;
            }
            level.sendParticles(particle(tier), item.getX(), item.getY() + 0.25D, item.getZ(), 4, 0.1D, 0.1D, 0.1D, 0.02D);
            level.sendParticles(particle(tier), pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 2, 0.2D, 0.05D, 0.2D, 0.02D);
            if (rest.isEmpty()) {
                item.discard();
            } else {
                item.setItem(rest);
            }
        }
    }

    /** Sanguinite: the stacks in the hands and the hotbar of its owner stay full, while it has some more of them. */
    private static void refillOwner(ServerLevel level, BlockPos pos, ChestBlockEntity chest) {
        CompoundTag data = chest.getPersistentData().getCompound(KEY);
        int radius = IWConfig.REFILL_RADIUS.get();
        Player player = data.hasUUID("Owner") ? level.getPlayerByUUID(data.getUUID("Owner")) : null;
        if (player == null || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > radius * radius) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i <= Inventory.getSelectionSize(); i++) {
            ItemStack stack = inventory.getItem(i < Inventory.getSelectionSize() ? i : Inventory.SLOT_OFFHAND);
            int missing = stack.getMaxStackSize() - stack.getCount();
            if (!stack.isEmpty() && stack.isStackable() && missing > 0) {
                stack.grow(InventoryHelper.extractFromInventory(stack.copyWithCount(missing), chest.getStorageWrapper().getInventoryForUpgradeProcessing(), false).getCount());
            }
        }
    }

    /** Selenite: the tools, the weapons and the armors it holds mend. */
    private static void repair(ChestBlockEntity chest) {
        InventoryHandler inventory = chest.getStorageWrapper().getInventoryHandler();
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getSlotStack(i);
            if (stack.isDamaged() && canRepair(stack)) {
                ItemStack mended = stack.copy();
                mended.setDamageValue(Math.max(0, stack.getDamageValue() - Math.max(1, (int) (stack.getMaxDamage() * IWConfig.REPAIR.get()))));
                inventory.setSlotStack(i, mended);
            }
        }
    }

    /** Only true tools, weapons and armors: an item whose uses are counted by its durability keeps its count. */
    public static boolean canRepair(ItemStack stack) {
        Item item = stack.getItem();
        return !stack.is(NOT_REPAIRED) && (item instanceof TieredItem || item instanceof ArmorItem || item instanceof ProjectileWeaponItem || item instanceof ShieldItem
                || item instanceof TridentItem || item instanceof ElytraItem || item instanceof FishingRodItem || item instanceof ShearsItem || item instanceof FlintAndSteelItem);
    }

    /** Heliorite: its chunk stays loaded, so that it can be opened (and filled) from anywhere. */
    private static void checkLoaded(ServerLevel level, BlockPos pos, Tier tier) {
        if (tier.has(Tier.HELIORITE) && IWConfig.HELIORITE_KEEPS_LOADED.get()) {
            keepLoaded(level, pos, true);
        }
    }

    public static void keepLoaded(ServerLevel level, BlockPos pos, boolean keep) {
        ForgeChunkManager.forceChunk(level, Ironworks.MODID, pos, pos.getX() >> 4, pos.getZ() >> 4, keep, false);
    }
}
