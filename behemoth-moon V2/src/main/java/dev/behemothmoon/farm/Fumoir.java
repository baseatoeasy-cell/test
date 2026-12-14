package dev.behemothmoon.farm;

import dev.behemothmoon.registry.ScarletFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * (v2.28.0: see below - five lanes, any fuel, salt.) v2.25.1 - the Fumoir de campagne: three slots (input, fuel, output) like the Overworld's smoker; its only fuel is a
 * vitrified slag (one for one piece, 200 ticks) and it only smokes raw Tusker meat. Its state "lit" is the delivered
 * "allume" (fire lit while it works). The progress is kept on saving; a full output waits for room.
 */
public final class Fumoir {

    private Fumoir() {
    }

    // ------------------------------------------------------------------ v2.28.0 - the Fumoir ecarlate
    // (Alexandre 14/12): one fuel slot, five cookings at once for the price of one, only what is raw (meat, fish); a
    // salt slot salts what comes out; the door opens and shuts, the meats hang in it and darken, the embers glow.

    public static final int LANES = 5, FUEL = 10, SALT = 11, SIZE = 12;

    public static class FumoirBlock extends net.minecraft.world.level.block.BaseEntityBlock {
        public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
                net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT =
                net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

        public FumoirBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LIT);
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        public BlockState mirror(BlockState s, net.minecraft.world.level.block.Mirror m) {
            return s.rotate(m.getRotation(s.getValue(FACING)));
        }

        @Override
        public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState s) {
            return net.minecraft.world.level.block.RenderShape.MODEL;
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new FumoirEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, ScarletFarm.FUMOIR_BE.get(), level.isClientSide ? FumoirEntity::clientTick : FumoirEntity::serverTick);
        }

        @Override
        public net.minecraft.world.InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand,
                                                         net.minecraft.world.phys.BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof FumoirEntity be) {
                if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
                    be.toggleDoor(); // crouched, bare-handed: the door left open (to show the meats) or shut
                } else {
                    player.openMenu(be);
                }
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void onRemove(BlockState s, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!s.is(now.getBlock())) {
                if (level.getBlockEntity(pos) instanceof FumoirEntity be) {
                    net.minecraft.world.Containers.dropContents(level, pos, be);
                }
                super.onRemove(s, level, pos, now, moved);
            }
        }

        @Override
        public boolean hasAnalogOutputSignal(BlockState s) {
            return true;
        }

        @Override
        public int getAnalogOutputSignal(BlockState s, Level level, BlockPos pos) {
            return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
        }

        /** Smoke out of the chimney, embers in the firebox, a crackle; smoke out of the door when it is open. */
        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
            if (!state.getValue(LIT)) {
                return;
            }
            net.minecraft.core.Direction f = state.getValue(FACING);
            // the chimney sits toward the back, (8, 21, 10) in the model facing north
            double bx = -f.getStepX() * 0.125, bz = -f.getStepZ() * 0.125;
            if (r.nextInt(3) == 0) {
                level.addParticle(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        pos.getX() + 0.5 + bx, pos.getY() + 1.35, pos.getZ() + 0.5 + bz, 0.0, 0.03, 0.0);
            }
            double fx = pos.getX() + 0.5 + f.getStepX() * 0.52, fz = pos.getZ() + 0.5 + f.getStepZ() * 0.52;
            if (r.nextInt(3) == 0) {
                double side = (r.nextDouble() - 0.5) * 0.6;
                level.addParticle(dev.behemothmoon.registry.ModParticles.BRAISE.get(), fx + f.getStepZ() * side, pos.getY() + 0.15, fz + f.getStepX() * side,
                        f.getStepX() * 0.02, 0.03, f.getStepZ() * 0.02);
            }
            if (r.nextInt(6) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F + r.nextFloat() * 0.3F, false);
            }
            if (level.getBlockEntity(pos) instanceof FumoirEntity be && be.door > 0.5F && r.nextInt(2) == 0) {
                level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, fx, pos.getY() + 0.75, fz, f.getStepX() * 0.02, 0.04, f.getStepZ() * 0.02);
            }
        }
    }

    public static class FumoirEntity extends BlockEntity implements net.minecraft.world.WorldlyContainer, net.minecraft.world.MenuProvider {
        private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        int litTime, litDuration, saltUses;
        final int[] cook = new int[LANES], total = new int[LANES];
        private int openers;
        private long lastSync;
        // client: the door's opening (0 shut, 1 open) and the lanes' progress
        public float door, doorO;
        public final float[] done = new float[LANES];

        public FumoirEntity(BlockPos pos, BlockState state) {
            super(ScarletFarm.FUMOIR_BE.get(), pos, state);
        }

        public final ContainerData data = new ContainerData() {
            @Override
            public int get(int i) {
                return i == 0 ? litTime : i == 1 ? litDuration : i < 2 + LANES ? cook[i - 2] : total[i - 2 - LANES];
            }

            @Override
            public void set(int i, int v) {
                if (i == 0) {
                    litTime = v;
                } else if (i == 1) {
                    litDuration = v;
                } else if (i < 2 + LANES) {
                    cook[i - 2] = v;
                } else {
                    total[i - 2 - LANES] = v;
                }
            }

            @Override
            public int getCount() {
                return 2 + 2 * LANES;
            }
        };

        // -------------------------------------------------------------- what it smokes

        /** Its recipe: the fumoir's own (Tusker meat), else the smoker's, whose result is a food. */
        public static AbstractCookingRecipe recipe(Level level, ItemStack in) {
            if (in.isEmpty() || level == null) {
                return null;
            }
            net.minecraft.world.SimpleContainer c = new net.minecraft.world.SimpleContainer(in);
            AbstractCookingRecipe r = level.getRecipeManager().getRecipeFor(ScarletFarm.FUMAGE.get(), c, level).orElse(null);
            if (r == null) {
                r = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMOKING, c, level).orElse(null);
            }
            return r != null && r.getResultItem(level.registryAccess()).isEdible() ? r : null;
        }

        public static boolean raw(Level level, ItemStack in) {
            return recipe(level, in) != null;
        }

        public static int burn(ItemStack fuel) {
            return net.minecraftforge.common.ForgeHooks.getBurnTime(fuel, net.minecraft.world.item.crafting.RecipeType.SMOKING);
        }

        private ItemStack resultFor(int lane, AbstractCookingRecipe r) {
            ItemStack out = r.getResultItem(level.registryAccess()).copy();
            if (items.get(SALT).is(ScarletFarm.SEL.get())) {
                salt(out);
            }
            return out;
        }

        private boolean canCook(int lane) {
            ItemStack in = items.get(lane);
            AbstractCookingRecipe r = recipe(level, in);
            if (r == null) {
                return false;
            }
            ItemStack out = items.get(LANES + lane), res = resultFor(lane, r);
            return out.isEmpty() || ItemStack.isSameItemSameTags(out, res) && out.getCount() + res.getCount() <= out.getMaxStackSize();
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, FumoirEntity be) {
            boolean was = be.litTime > 0, changed = false;
            if (be.litTime > 0) {
                be.litTime--;
            }
            boolean work = false;
            for (int i = 0; i < LANES; i++) {
                work |= be.canCook(i);
            }
            ItemStack fuel = be.items.get(FUEL);
            if (be.litTime <= 0 && work && !fuel.isEmpty()) {
                int b = burn(fuel);
                if (b > 0) {
                    be.litTime = be.litDuration = b;
                    ItemStack rest = fuel.getCraftingRemainingItem();
                    fuel.shrink(1);
                    if (fuel.isEmpty() && !rest.isEmpty()) {
                        be.items.set(FUEL, rest);
                    }
                    changed = true;
                }
            }
            for (int i = 0; i < LANES; i++) {
                if (be.litTime > 0 && be.canCook(i)) {
                    AbstractCookingRecipe r = recipe(level, be.items.get(i));
                    be.total[i] = r.getCookingTime();
                    if (++be.cook[i] >= be.total[i]) {
                        ItemStack res = be.resultFor(i, r), out = be.items.get(LANES + i);
                        if (out.isEmpty()) {
                            be.items.set(LANES + i, res);
                        } else {
                            out.grow(res.getCount());
                        }
                        be.items.get(i).shrink(1);
                        if (isSalted(res) && ++be.saltUses >= 4) {
                            be.saltUses = 0;
                            be.items.get(SALT).shrink(1); // a salt seasons four pieces
                        }
                        be.cook[i] = 0;
                        changed = true;
                    }
                } else if (be.cook[i] > 0 && !be.canCook(i)) {
                    be.cook[i] = 0;
                    changed = true;
                }
            }
            boolean lit = be.litTime > 0;
            if (lit != was) {
                level.setBlock(pos, state.setValue(FumoirBlock.LIT, lit), 3);
                changed = true;
            }
            if (changed) {
                be.setChanged();
            }
            // the meats seen by the players: their contents and how smoked they are, every second while it works
            if (changed || lit && level.getGameTime() - be.lastSync >= 20) {
                be.lastSync = level.getGameTime();
                level.sendBlockUpdated(pos, state, state, 3);
            }
        }

        public static void clientTick(Level level, BlockPos pos, BlockState state, FumoirEntity be) {
            be.doorO = be.door;
            float target = be.openers > 0 || be.propped ? 1.0F : 0.0F;
            be.door += Math.signum(target - be.door) * Math.min(Math.abs(target - be.door), 0.1F); // the door swings over half a second
        }

        // -------------------------------------------------------------- the door

        /** Left open by hand (crouched, bare-handed): it stays open until shut the same way. */
        private boolean propped;

        public void toggleDoor() {
            propped = !propped;
            level.playSound(null, worldPosition, propped ? net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN : net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 0.6F);
            level.blockEvent(worldPosition, getBlockState().getBlock(), 1, openers);
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        @Override
        public boolean triggerEvent(int id, int value) {
            if (id == 1) {
                openers = value;
                return true;
            }
            return super.triggerEvent(id, value);
        }

        @Override
        public void startOpen(Player p) {
            if (!p.isSpectator() && level != null) {
                if (openers++ == 0) {
                    level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 0.6F);
                    level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.9F);
                }
                level.blockEvent(worldPosition, getBlockState().getBlock(), 1, openers);
            }
        }

        @Override
        public void stopOpen(Player p) {
            if (!p.isSpectator() && level != null) {
                openers = Math.max(0, openers - 1);
                if (openers == 0) {
                    level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 0.7F);
                }
                level.blockEvent(worldPosition, getBlockState().getBlock(), 1, openers);
            }
        }

        // -------------------------------------------------------------- container

        public ItemStack shown(int lane) {
            return items.get(lane).isEmpty() ? items.get(LANES + lane) : items.get(lane);
        }

        @Override
        public int getContainerSize() {
            return SIZE;
        }

        @Override
        public boolean isEmpty() {
            return items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int i) {
            return items.get(i);
        }

        @Override
        public ItemStack removeItem(int i, int n) {
            ItemStack r = net.minecraft.world.ContainerHelper.removeItem(items, i, n);
            if (!r.isEmpty()) {
                setChanged();
            }
            return r;
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            return net.minecraft.world.ContainerHelper.takeItem(items, i);
        }

        @Override
        public void setItem(int i, ItemStack s) {
            items.set(i, s);
            if (s.getCount() > getMaxStackSize()) {
                s.setCount(getMaxStackSize());
            }
            if (i < LANES) {
                cook[i] = 0;
            }
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public boolean stillValid(Player p) {
            return net.minecraft.world.Container.stillValidBlockEntity(this, p);
        }

        @Override
        public void clearContent() {
            items.clear();
        }

        @Override
        public boolean canPlaceItem(int i, ItemStack s) {
            if (i < LANES) {
                return raw(level, s);
            }
            if (i == FUEL) {
                return burn(s) > 0;
            }
            return i == SALT && s.is(ScarletFarm.SEL.get());
        }

        private static final int[] TOP = {0, 1, 2, 3, 4}, SIDE = {FUEL, SALT}, BOTTOM = {5, 6, 7, 8, 9, FUEL};

        @Override
        public int[] getSlotsForFace(net.minecraft.core.Direction d) {
            return d == net.minecraft.core.Direction.UP ? TOP : d == net.minecraft.core.Direction.DOWN ? BOTTOM : SIDE;
        }

        @Override
        public boolean canPlaceItemThroughFace(int i, ItemStack s, @org.jetbrains.annotations.Nullable net.minecraft.core.Direction d) {
            return canPlaceItem(i, s);
        }

        @Override
        public boolean canTakeItemThroughFace(int i, ItemStack s, net.minecraft.core.Direction d) {
            return i >= LANES && i < 2 * LANES || i == FUEL && s.is(net.minecraft.world.item.Items.BUCKET);
        }

        private final net.minecraftforge.common.util.LazyOptional<?>[] handlers =
                net.minecraftforge.items.wrapper.SidedInvWrapper.create(this, net.minecraft.core.Direction.UP, net.minecraft.core.Direction.DOWN, net.minecraft.core.Direction.NORTH);

        @Override
        public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(net.minecraftforge.common.capabilities.Capability<T> cap, @org.jetbrains.annotations.Nullable net.minecraft.core.Direction side) {
            if (cap == net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER && side != null && !remove) {
                return (side == net.minecraft.core.Direction.UP ? handlers[0] : side == net.minecraft.core.Direction.DOWN ? handlers[1] : handlers[2]).cast();
            }
            return super.getCapability(cap, side);
        }

        @Override
        public void invalidateCaps() {
            super.invalidateCaps();
            for (var h : handlers) {
                h.invalidate();
            }
        }

        // -------------------------------------------------------------- saving and syncing

        @Override
        public void load(net.minecraft.nbt.CompoundTag tag) {
            super.load(tag);
            items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            net.minecraft.world.ContainerHelper.loadAllItems(tag, items);
            if (tag.contains("CookTimeTotal")) {
                // a fumoir of before 2.28.0 (a smoker's three slots): its fuel and its output to their new places
                ItemStack fuel = items.get(1), out = items.get(2);
                items.set(1, ItemStack.EMPTY);
                items.set(2, ItemStack.EMPTY);
                items.set(FUEL, fuel);
                items.set(LANES, out);
            }
            litTime = tag.getInt("Lit");
            litDuration = tag.getInt("LitDuration");
            saltUses = tag.getInt("SaltUses");
            propped = tag.getBoolean("Propped");
            int[] c = tag.getIntArray("Cook");
            for (int i = 0; i < LANES && i < c.length; i++) {
                cook[i] = c[i];
            }
            float[] d = new float[LANES];
            if (tag.contains("Done")) {
                int[] q = tag.getIntArray("Done");
                for (int i = 0; i < LANES && i < q.length; i++) {
                    done[i] = q[i] / 100.0F;
                }
            }
        }

        @Override
        protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
            super.saveAdditional(tag);
            net.minecraft.world.ContainerHelper.saveAllItems(tag, items);
            tag.putInt("Lit", litTime);
            tag.putInt("LitDuration", litDuration);
            tag.putInt("SaltUses", saltUses);
            tag.putBoolean("Propped", propped);
            tag.putIntArray("Cook", cook.clone());
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag() {
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            net.minecraft.world.ContainerHelper.saveAllItems(tag, items, true);
            int[] d = new int[LANES];
            for (int i = 0; i < LANES; i++) {
                // how smoked the piece on this hook is: its lane's progress, done when only the output is left
                d[i] = !items.get(i).isEmpty() ? (total[i] > 0 ? cook[i] * 100 / total[i] : 0) : items.get(LANES + i).isEmpty() ? 0 : 100;
            }
            tag.putIntArray("Done", d);
            tag.putBoolean("Propped", propped);
            return tag;
        }

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable("block.behemothmoon.fumoir_de_campagne");
        }

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
            return new FumoirMenu(id, inv, this, data);
        }
    }

    // ------------------------------------------------------------------ salting

    public static final String SALTED = "behemothmoon_sale";

    public static void salt(ItemStack s) {
        s.getOrCreateTag().putBoolean(SALTED, true);
    }

    public static boolean isSalted(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean(SALTED);
    }

    // ------------------------------------------------------------------ the menu

    public static class FumoirMenu extends AbstractContainerMenu {
        private final Container box;
        private final ContainerData data;
        private final Level level;

        public FumoirMenu(int id, Inventory inv) {
            this(id, inv, new net.minecraft.world.SimpleContainer(SIZE), new net.minecraft.world.inventory.SimpleContainerData(2 + 2 * LANES));
        }

        public FumoirMenu(int id, Inventory inv, Container box, ContainerData data) {
            super(ScarletFarm.FUMOIR_MENU.get(), id);
            checkContainerSize(box, SIZE);
            this.box = box;
            this.data = data;
            this.level = inv.player.level();
            box.startOpen(inv.player);
            for (int i = 0; i < LANES; i++) {
                addSlot(new net.minecraft.world.inventory.Slot(box, i, 44 + i * 18, 17) {
                    @Override
                    public boolean mayPlace(ItemStack s) {
                        return FumoirEntity.raw(level, s);
                    }
                });
            }
            for (int i = 0; i < LANES; i++) {
                addSlot(new net.minecraft.world.inventory.Slot(box, LANES + i, 44 + i * 18, 53) {
                    @Override
                    public boolean mayPlace(ItemStack s) {
                        return false;
                    }
                });
            }
            addSlot(new net.minecraft.world.inventory.Slot(box, FUEL, 17, 53) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return FumoirEntity.burn(s) > 0;
                }
            });
            addSlot(new net.minecraft.world.inventory.Slot(box, SALT, 143, 53) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return s.is(ScarletFarm.SEL.get());
                }
            });
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 9; c++) {
                    addSlot(new net.minecraft.world.inventory.Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
                }
            }
            for (int c = 0; c < 9; c++) {
                addSlot(new net.minecraft.world.inventory.Slot(inv, c, 8 + c * 18, 142));
            }
            addDataSlots(data);
        }

        public float burn() {
            int d = data.get(1);
            return d <= 0 ? 0.0F : Math.min(1.0F, data.get(0) / (float) d);
        }

        public float progress(int lane) {
            int t = data.get(2 + LANES + lane);
            return t <= 0 ? 0.0F : Math.min(1.0F, data.get(2 + lane) / (float) t);
        }

        @Override
        public ItemStack quickMoveStack(Player p, int index) {
            net.minecraft.world.inventory.Slot slot = slots.get(index);
            if (slot == null || !slot.hasItem()) {
                return ItemStack.EMPTY;
            }
            ItemStack s = slot.getItem(), copy = s.copy();
            int end = SIZE;
            if (index < end) {
                if (!moveItemStackTo(s, end, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (FumoirEntity.raw(level, s)) {
                if (!moveItemStackTo(s, 0, LANES, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (s.is(ScarletFarm.SEL.get())) {
                if (!moveItemStackTo(s, SALT, SALT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (FumoirEntity.burn(s) > 0) {
                if (!moveItemStackTo(s, FUEL, FUEL + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
            if (s.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (s.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(p, s);
            return copy;
        }

        @Override
        public boolean stillValid(Player p) {
            return box.stillValid(p);
        }

        @Override
        public void removed(Player p) {
            super.removed(p);
            box.stopOpen(p);
        }
    }

    /** The smoking recipe of the fumoir (type behemothmoon:fumage). */
    public static class FumageRecipe extends AbstractCookingRecipe {
        public FumageRecipe(ResourceLocation id, String group, CookingBookCategory cat, Ingredient in, ItemStack out, float xp, int time) {
            super(ScarletFarm.FUMAGE.get(), id, group, cat, in, out, xp, time);
        }

        @Override
        public net.minecraft.world.item.crafting.RecipeSerializer<?> getSerializer() {
            return ScarletFarm.FUMAGE_SERIALIZER.get();
        }

        @Override
        public ItemStack getToastSymbol() {
            return new ItemStack(ScarletFarm.FUMOIR_ITEM.get());
        }

        void write(net.minecraft.network.FriendlyByteBuf buf) {
            buf.writeUtf(group);
            buf.writeEnum(category());
            ingredient.toNetwork(buf);
            buf.writeItem(result);
            buf.writeFloat(experience);
            buf.writeVarInt(cookingTime);
        }
    }

    /** The "fumage" recipes' reader (the game's cooking serializer is closed to mods in 1.20.1). */
    public static class FumageSerializer implements net.minecraft.world.item.crafting.RecipeSerializer<FumageRecipe> {
        @Override
        public FumageRecipe fromJson(ResourceLocation id, com.google.gson.JsonObject json) {
            String group = net.minecraft.util.GsonHelper.getAsString(json, "group", "");
            CookingBookCategory cat = CookingBookCategory.CODEC.byName(net.minecraft.util.GsonHelper.getAsString(json, "category", null), CookingBookCategory.FOOD);
            com.google.gson.JsonElement in = net.minecraft.util.GsonHelper.isArrayNode(json, "ingredient")
                    ? net.minecraft.util.GsonHelper.getAsJsonArray(json, "ingredient") : net.minecraft.util.GsonHelper.getAsJsonObject(json, "ingredient");
            Ingredient ingredient = Ingredient.fromJson(in);
            ItemStack out;
            if (json.get("result").isJsonObject()) {
                out = net.minecraft.world.item.crafting.ShapedRecipe.itemStackFromJson(net.minecraft.util.GsonHelper.getAsJsonObject(json, "result"));
            } else {
                String r = net.minecraft.util.GsonHelper.getAsString(json, "result");
                out = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(new ResourceLocation(r))
                        .orElseThrow(() -> new IllegalStateException("Item: " + r + " does not exist")));
            }
            float xp = net.minecraft.util.GsonHelper.getAsFloat(json, "experience", 0.0F);
            int time = net.minecraft.util.GsonHelper.getAsInt(json, "cookingtime", 200);
            return new FumageRecipe(id, group, cat, ingredient, out, xp, time);
        }

        @Override
        public FumageRecipe fromNetwork(ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
            String group = buf.readUtf();
            CookingBookCategory cat = buf.readEnum(CookingBookCategory.class);
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack out = buf.readItem();
            float xp = buf.readFloat();
            int time = buf.readVarInt();
            return new FumageRecipe(id, group, cat, ingredient, out, xp, time);
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, FumageRecipe recipe) {
            recipe.write(buf);
        }
    }

    /**
     * The vitrified slag: v2.28.0 (Alexandre: give it a real use) - a fuel that burns long in every furnace, smoker and
     * fumoir: 2 400 ticks (12 smeltings, one and a half coal).
     */
    public static class Scorie extends net.minecraft.world.item.Item {
        public Scorie(Properties p) {
            super(p);
        }

        @Override
        public int getBurnTime(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.item.crafting.RecipeType<?> type) {
            return 2400;
        }
    }

    public static NonNullList<ItemStack> none() {
        return NonNullList.create();
    }
}
