package dev.behemothmoon.batir;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.51.0 - the loot of a chest found in the world (Alexandre, 29/12: "des coffres compatibles Lootr"). With Lootr in the pack each player finds his own share in
 * it, and the chest keeps the looks of its wood: Lootr would put its own chest in its place, so the table is kept here, where it does not
 * look. Without Lootr it is an ordinary chest, filled the first time it is opened.
 */
public final class Partage {
    private final BaseContainerBlockEntity la;
    @Nullable
    private ResourceLocation table;
    private long graine;
    private final Map<UUID, NonNullList<ItemStack>> parts = new HashMap<>();

    public Partage(BaseContainerBlockEntity la) {
        this.la = la;
    }

    private static Boolean lootr;

    private static boolean lootr() {
        if (lootr == null) {
            lootr = ModList.get().isLoaded("lootr");
        }
        return lootr;
    }

    /** Each player finds his own share in this one. */
    public boolean actif() {
        return table != null && lootr();
    }

    public void table(@Nullable ResourceLocation t, long g) {
        table = t;
        graine = g;
        parts.clear();
        la.setChanged();
    }

    public boolean lire(CompoundTag t) {
        if (!t.contains("LootTable", Tag.TAG_STRING)) {
            return false;
        }
        table = ResourceLocation.tryParse(t.getString("LootTable"));
        graine = t.getLong("LootTableSeed");
        parts.clear();
        for (Tag x : t.getList("Parts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            NonNullList<ItemStack> l = NonNullList.withSize(la.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(c, l);
            parts.put(c.getUUID("Qui"), l);
        }
        return table != null;
    }

    public boolean ecrire(CompoundTag t) {
        if (table == null) {
            return false;
        }
        t.putString("LootTable", table.toString());
        if (graine != 0) {
            t.putLong("LootTableSeed", graine);
        }
        if (!parts.isEmpty()) {
            ListTag l = new ListTag();
            parts.forEach((u, i) -> {
                CompoundTag c = new CompoundTag();
                c.putUUID("Qui", u);
                ContainerHelper.saveAllItems(c, i);
                l.add(c);
            });
            t.put("Parts", l);
        }
        return true;
    }

    /** An ordinary chest: filled for everyone, the first time something looks into it. */
    public void remplir(@Nullable Player p, Container c) {
        if (table != null && !lootr() && la.getLevel() instanceof ServerLevel w) {
            ResourceLocation t = table;
            table = null;
            tirer(w, t, graine, p, c);
        }
    }

    private void tirer(ServerLevel w, ResourceLocation t, long g, @Nullable Player p, Container c) {
        if (p instanceof ServerPlayer sp) {
            CriteriaTriggers.GENERATE_LOOT.trigger(sp, t);
        }
        LootParams.Builder b = new LootParams.Builder(w).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(la.getBlockPos()));
        if (p != null) {
            b.withLuck(p.getLuck()).withParameter(LootContextParams.THIS_ENTITY, p);
        }
        w.getServer().getLootData().getLootTable(t).fill(c, b.create(LootContextParamSets.CHEST), g);
    }

    /** This player's share: what he finds the first time, what he left there afterwards. */
    public Container part(Player p) {
        UUID u = p.getUUID();
        NonNullList<ItemStack> l = parts.get(u);
        boolean neuf = l == null;
        if (neuf) {
            l = NonNullList.withSize(la.getContainerSize(), ItemStack.EMPTY);
            parts.put(u, l);
        }
        Part c = new Part(la, l);
        if (neuf && table != null && la.getLevel() instanceof ServerLevel w) {
            tirer(w, table, graine == 0 ? 0 : graine ^ u.getLeastSignificantBits(), p, c);
            la.setChanged();
        }
        return c;
    }

    /** Broken by this player: his share falls, that of the others is lost with the chest. */
    public void casser(Player p) {
        if (actif() && !p.level().isClientSide && !p.getAbilities().instabuild) {
            SimpleContainer s = new SimpleContainer(la.getContainerSize());
            Container c = part(p);
            for (int i = 0; i < c.getContainerSize(); i++) {
                s.setItem(i, c.getItem(i));
            }
            parts.clear();
            table = null;
            Containers.dropContents(p.level(), la.getBlockPos(), s);
        }
    }

    /** (A pair of the chest with itself: the game counts who holds its lid open by asking whether the menu's pair holds this chest.) */
    private static final class Part extends CompoundContainer {
        private final BaseContainerBlockEntity la;
        private final NonNullList<ItemStack> l;

        Part(BaseContainerBlockEntity la, NonNullList<ItemStack> l) {
            super(la, la);
            this.la = la;
            this.l = l;
        }

        @Override
        public int getContainerSize() {
            return l.size();
        }

        @Override
        public boolean isEmpty() {
            return l.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int i) {
            return l.get(i);
        }

        @Override
        public ItemStack removeItem(int i, int n) {
            ItemStack s = ContainerHelper.removeItem(l, i, n);
            if (!s.isEmpty()) {
                setChanged();
            }
            return s;
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            return ContainerHelper.takeItem(l, i);
        }

        @Override
        public void setItem(int i, ItemStack s) {
            l.set(i, s);
            if (s.getCount() > getMaxStackSize()) {
                s.setCount(getMaxStackSize());
            }
            setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            la.setChanged();
        }

        @Override
        public boolean stillValid(Player p) {
            return la.stillValid(p);
        }

        @Override
        public void startOpen(Player p) {
            la.startOpen(p);
        }

        @Override
        public void stopOpen(Player p) {
            la.stopOpen(p);
        }

        @Override
        public boolean canPlaceItem(int i, ItemStack s) {
            return true;
        }

        @Override
        public void clearContent() {
            l.clear();
        }
    }
}
