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
 * v2.25.1 - the Fumoir de campagne: three slots (input, fuel, output) like the Overworld's smoker; its only fuel is a
 * vitrified slag (one for one piece, 200 ticks) and it only smokes raw Tusker meat. Its state "lit" is the delivered
 * "allume" (fire lit while it works). The progress is kept on saving; a full output waits for room.
 */
public final class Fumoir {

    private Fumoir() {
    }

    public static class FumoirBlock extends AbstractFurnaceBlock {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

        public FumoirBlock(Properties p) {
            super(p);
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
            return level.isClientSide ? null : createTickerHelper(type, ScarletFarm.FUMOIR_BE.get(), AbstractFurnaceBlockEntity::serverTick);
        }

        @Override
        protected void openContainer(Level level, BlockPos pos, Player player) {
            if (level.getBlockEntity(pos) instanceof FumoirEntity be) {
                player.openMenu(be);
            }
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
            if (state.getValue(LIT)) {
                level.addParticle(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.05, 0);
                if (r.nextInt(8) == 0) {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, net.minecraft.sounds.SoundEvents.SMOKER_SMOKE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.9F, false);
                }
            }
        }
    }

    public static class FumoirEntity extends AbstractFurnaceBlockEntity {
        public FumoirEntity(BlockPos pos, BlockState state) {
            super(ScarletFarm.FUMOIR_BE.get(), pos, state, ScarletFarm.FUMAGE.get());
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.behemothmoon.fumoir_de_campagne");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new FumoirMenu(id, inv, this, this.dataAccess);
        }

        @Override
        protected int getBurnDuration(ItemStack fuel) {
            return fuel.is(ScarletFarm.SCORIE.get()) ? 200 : 0;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (slot == 2) {
                return false;
            }
            return slot == 1 ? stack.is(ScarletFarm.SCORIE.get()) : stack.is(ScarletFarm.TUSKER_CRU.get());
        }
    }

    public static class FumoirMenu extends AbstractFurnaceMenu {
        public FumoirMenu(int id, Inventory inv) {
            super(ScarletFarm.FUMOIR_MENU.get(), ScarletFarm.FUMAGE.get(), RecipeBookType.SMOKER, id, inv);
        }

        public FumoirMenu(int id, Inventory inv, Container container, ContainerData data) {
            super(ScarletFarm.FUMOIR_MENU.get(), ScarletFarm.FUMAGE.get(), RecipeBookType.SMOKER, id, inv, container, data);
        }

        @Override
        protected boolean isFuel(ItemStack stack) {
            return stack.is(ScarletFarm.SCORIE.get());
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

    /** The fuel: a vitrified slag burns only in the fumoir (200 ticks), nowhere else. */
    public static class Scorie extends net.minecraft.world.item.Item {
        public Scorie(Properties p) {
            super(p);
        }

        @Override
        public int getBurnTime(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.item.crafting.RecipeType<?> type) {
            return type == ScarletFarm.FUMAGE.get() ? 200 : 0;
        }
    }

    public static NonNullList<ItemStack> none() {
        return NonNullList.create();
    }
}
