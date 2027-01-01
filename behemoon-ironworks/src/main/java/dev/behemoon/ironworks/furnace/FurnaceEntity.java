package dev.behemoon.ironworks.furnace;

import dev.behemoon.ironworks.IWConfig;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Link;
import dev.behemoon.ironworks.Tier;
import ironfurnaces.items.augments.ItemAugmentFuel;
import ironfurnaces.items.augments.ItemAugmentSpeed;
import ironfurnaces.tileentity.furnaces.BlockIronFurnaceTileBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.Tags;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The furnaces: everything of Iron Furnaces, several items at once, and the powers of their tier. */
public class FurnaceEntity extends BlockIronFurnaceTileBase {

    /** The inputs of the Factory Augment are 7 to 12, its outputs 13 to 18. */
    private static final int FACTORY_OUTPUT = 13;
    private static final int FACTORY_SLOTS = 6;
    /** The last tick at which a furnace was hurried by a Selenite Furnace: once a tick, however many there are. */
    private static final Map<BlockEntity, Long> HURRIED = new WeakHashMap<>();

    public final Tier tier;
    @Nullable
    private Link link;
    private final double[] bonus = new double[1 + FACTORY_SLOTS];
    private final Item[] bonusItem = new Item[1 + FACTORY_SLOTS];
    private List<BlockPos> neighbours = List.of();
    private int age;
    private boolean free;

    public FurnaceEntity(BlockPos pos, BlockState state) {
        super(Ironworks.FURNACE_ENTITY.get(), pos, state);
        this.tier = Tier.of(state);
    }

    // ---- what Iron Furnaces asks

    @Override
    public ForgeConfigSpec.IntValue getCookTimeConfig() {
        return IWConfig.TICKS[Tier.of(getBlockState()).ordinal()];
    }

    @Override
    public int getTier() {
        return 2;
    }

    @Override
    public String IgetName() {
        return "block.behemoon_ironworks." + tier.id + "_furnace";
    }

    @Override
    public AbstractContainerMenu IcreateMenu(int id, Inventory inventory, Player player) {
        return new FurnaceMenu(id, inventory, worldPosition);
    }

    @Override
    public int getGeneration() {
        int rf = IWConfig.GENERATION[tier.ordinal()].get();
        Item augment = getItem(AUGMENT_GREEN).getItem();
        return augment instanceof ItemAugmentSpeed ? rf * 2 : augment instanceof ItemAugmentFuel ? (int) (rf * 0.75D) : rf;
    }

    // ---- the work of a tick

    public void work(Level level, BlockPos pos, BlockState state) {
        age++;
        if (age % 20 == 1) {
            free = burnsForNothing(level, pos);
        }
        cook(level, pos, state);
        if (link != null) {
            send((ServerLevel) level);
        }
        if (tier.has(Tier.SELENITE) && IWConfig.SELENITE_RADIUS.get() > 0) {
            hurryTheOthers(level, pos);
        }
    }

    private void cook(Level level, BlockPos pos, BlockState state) {
        if (free && isFurnace() && furnaceBurnTime <= 1 && !getItem(INPUT).isEmpty() && canSmelt(getRecipe(getItem(INPUT)).orElse(null))) {
            furnaceBurnTime = 20;
            recipesUsed = 20;
        }
        tick(level, pos, state, this);
    }

    /** Lunar Silver: at night under the sky, and always on Behemoon. Heliorite: always. */
    private boolean burnsForNothing(Level level, BlockPos pos) {
        if (tier.has(Tier.HELIORITE)) {
            return true;
        }
        if (!tier.has(Tier.LUNAR_SILVER)) {
            return false;
        }
        if (level.dimension().location().getNamespace().equals("behemothmoon")) {
            return true;
        }
        long time = level.getDayTime() % 24000L;
        return !level.dimensionType().hasFixedTime() && time >= 13000L && time < 23000L && level.canSeeSky(pos.above());
    }

    public boolean isFree() {
        return free;
    }

    /** With the Factory Augment it is energy that is not needed: what is stored stays as it is, and nothing can be drawn from it. */
    @Override
    public int getEnergy() {
        return free && isFactory() ? getCapacity() : super.getEnergy();
    }

    @Override
    public void setEnergy(int energy) {
        if (!(free && isFactory())) {
            super.setEnergy(energy);
        }
    }

    // ---- cooking

    @Override
    protected void smelt(Recipe<?> recipe) {
        ItemStack in = getItem(INPUT).copy();
        int before = getItem(OUTPUT).getCount();
        smeltItemMult(recipe, IWConfig.BATCH[tier.ordinal()].get());
        addBonus(in, before, OUTPUT, 0);
    }

    @Override
    protected void factorySmelt(Recipe<?> recipe, int slot) {
        ItemStack in = getItem(slot).copy();
        int before = getItem(slot + FACTORY_SLOTS).getCount();
        smeltFactoryItemMult(recipe, slot, IWConfig.BATCH[tier.ordinal()].get());
        addBonus(in, before, slot + FACTORY_SLOTS, 1 + slot + FACTORY_SLOTS - FACTORY_OUTPUT);
    }

    /** Sanguinite: ores and raw ores give half as many more. Heliorite: twice as many. */
    private void addBonus(ItemStack in, int before, int output, int index) {
        double rate = tier.has(Tier.HELIORITE) ? IWConfig.HELIORITE_ORE_BONUS.get() : tier.has(Tier.SANGUINITE) ? IWConfig.SANGUINITE_ORE_BONUS.get() : 0.0D;
        ItemStack out = getItem(output);
        int made = out.getCount() - before;
        if (rate <= 0.0D || made <= 0 || !(in.is(Tags.Items.ORES) || in.is(Tags.Items.RAW_MATERIALS))) {
            return;
        }
        if (bonusItem[index] != out.getItem()) {
            bonusItem[index] = out.getItem();
            bonus[index] = 0.0D;
        }
        bonus[index] = Math.min(64.0D, bonus[index] + made * rate);
        int more = Math.min((int) bonus[index], out.getMaxStackSize() - out.getCount());
        if (more > 0) {
            out.grow(more);
            bonus[index] -= more;
        }
    }

    /** Selenite: three times the experience. */
    @Override
    public void setRecipeUsed(@Nullable Recipe<?> recipe) {
        int times = tier.has(Tier.SELENITE) ? IWConfig.SELENITE_XP.get() : 1;
        for (int i = 0; i < times; i++) {
            super.setRecipeUsed(recipe);
        }
    }

    // ---- Enderite: what is cooked goes to the linked chest, wherever it is

    @Nullable
    public Link getLink() {
        return link;
    }

    public void setLink(@Nullable Link link) {
        this.link = link;
        setChanged();
    }

    private void send(ServerLevel level) {
        int first = isFactory() ? FACTORY_OUTPUT : OUTPUT;
        int last = isFactory() ? FACTORY_OUTPUT + FACTORY_SLOTS - 1 : OUTPUT;
        if (isGenerator()) {
            return;
        }
        IItemHandler target = null;
        for (int slot = first; slot <= last; slot++) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (target == null) {
                target = link.handler(level.getServer(), this);
                if (target == null) {
                    return; // not loaded, or no longer there: everything waits in the furnace
                }
            }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                setItem(slot, rest);
                setChanged();
                if (age % 5 == 0) {
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, worldPosition.getX() + 0.5D, worldPosition.getY() + 1.05D, worldPosition.getZ() + 0.5D, 4, 0.2D, 0.05D, 0.2D, 0.02D);
                }
            }
        }
    }

    // ---- Selenite: the furnaces around it cook twice as fast

    private void hurryTheOthers(Level level, BlockPos pos) {
        if (age % 40 == 1) {
            neighbours = findFurnaces(level, pos, IWConfig.SELENITE_RADIUS.get());
        }
        long now = level.getGameTime();
        for (BlockPos at : neighbours) {
            BlockEntity other = level.getBlockEntity(at);
            if (other == null || other.isRemoved() || Long.valueOf(now).equals(HURRIED.get(other))) {
                continue;
            }
            if (other instanceof FurnaceEntity mine) {
                if (!mine.isGenerator()) {
                    HURRIED.put(other, now);
                    mine.cook(level, at, other.getBlockState());
                }
            } else if (other instanceof AbstractFurnaceBlockEntity || other instanceof BlockIronFurnaceTileBase iron && !iron.isGenerator()) {
                HURRIED.put(other, now);
                tickOnce(level, at, other);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void tickOnce(Level level, BlockPos pos, T entity) {
        BlockState state = entity.getBlockState();
        BlockEntityTicker<T> ticker = (BlockEntityTicker<T>) state.getTicker(level, entity.getType());
        if (ticker != null) {
            ticker.tick(level, pos, state, entity);
        }
    }

    private List<BlockPos> findFurnaces(Level level, BlockPos pos, int radius) {
        List<BlockPos> found = new ArrayList<>();
        for (int cx = (pos.getX() - radius) >> 4; cx <= (pos.getX() + radius) >> 4; cx++) {
            for (int cz = (pos.getZ() - radius) >> 4; cz <= (pos.getZ() + radius) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                chunk.getBlockEntities().forEach((at, entity) -> {
                    if (entity != this && (entity instanceof AbstractFurnaceBlockEntity || entity instanceof BlockIronFurnaceTileBase)
                            && Math.abs(at.getX() - pos.getX()) <= radius && Math.abs(at.getY() - pos.getY()) <= radius && Math.abs(at.getZ() - pos.getZ()) <= radius) {
                        found.add(at.immutable());
                    }
                });
            }
        }
        return found;
    }

    // ---- what is kept

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        link = tag.contains("EnderLink", Tag.TAG_COMPOUND) ? Link.read(tag.getCompound("EnderLink")) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (link != null) {
            tag.put("EnderLink", link.write());
        }
    }
}
