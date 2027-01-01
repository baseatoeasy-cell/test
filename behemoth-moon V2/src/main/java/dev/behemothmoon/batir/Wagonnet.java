package dev.behemothmoon.batir;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** v2.51.0 - the Legion's mine cart (Alexandre, 30/12: "le wagonnet devra fonctionner sur les rails"): on rails a true minecart of 27 slots; elsewhere it stands where it was left. */
public final class Wagonnet extends Rangement {
    public enum Charge implements StringRepresentable {
        VIDE, SANGUINITE, ROCHE, COUCHE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Charge> CHARGE = EnumProperty.create("charge", Charge.class);

    public Wagonnet(Properties p, Map<Direction, VoxelShape> f) {
        super(p, 3, true, f);
        registerDefaultState(defaultBlockState().setValue(CHARGE, Charge.VIDE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, CHARGE);
    }

    /** Set on rails it rolls; anywhere else it is a block. */
    public static final class Objet extends BlockItem {
        public Objet(Block b, Item.Properties p) {
            super(b, p);
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Level l = c.getLevel();
            BlockPos p = c.getClickedPos();
            BlockState s = l.getBlockState(p);
            if (!(s.getBlock() instanceof BaseRailBlock r)) {
                return super.useOn(c);
            }
            ItemStack i = c.getItemInHand();
            if (!l.isClientSide) {
                Chariot m = BatirRegistre.CHARIOT.get().create(l);
                if (m == null) {
                    return InteractionResult.FAIL;
                }
                boolean pente = r.getRailDirection(s, l, p, null).isAscending();
                double x = p.getX() + 0.5, y = p.getY() + 0.0625 + (pente ? 0.5 : 0), z = p.getZ() + 0.5;
                m.setPos(x, y, z);
                m.xo = x;
                m.yo = y;
                m.zo = z;
                if (i.hasCustomHoverName()) {
                    m.setCustomName(i.getHoverName());
                }
                l.addFreshEntity(m);
                l.gameEvent(GameEvent.ENTITY_PLACE, p, GameEvent.Context.of(c.getPlayer(), l.getBlockState(p.below())));
            }
            i.shrink(1);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }

    public static final class Chariot extends AbstractMinecartContainer {
        public Chariot(EntityType<? extends Chariot> t, Level l) {
            super(t, l);
        }

        @Override
        protected Item getDropItem() {
            return BatirRegistre.WAGONNET.get();
        }

        @Override
        public ItemStack getPickResult() {
            return new ItemStack(getDropItem());
        }

        @Override
        public int getContainerSize() {
            return 27;
        }

        @Override
        public AbstractMinecart.Type getMinecartType() {
            return AbstractMinecart.Type.CHEST;
        }

        /** What one sees in it: empty, or the heap of what it carries most. */
        public Charge charge() {
            return Charge.values()[entityData.get(TAS)];
        }

        private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> TAS = net.minecraft.network.syncher.SynchedEntityData.defineId(Chariot.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(TAS, 0);
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide && tickCount % 20 == 3) {
                int n = 0, rouge = 0;
                for (ItemStack s : getItemStacks()) {
                    n += s.isEmpty() ? 0 : 1;
                    rouge += s.getDescriptionId().contains("sanguinite") ? 1 : 0;
                }
                entityData.set(TAS, n == 0 ? 0 : rouge * 2 >= n ? Charge.SANGUINITE.ordinal() : Charge.ROCHE.ordinal());
            }
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return ChestMenu.threeRows(id, inv, this);
        }
    }
}
