package dev.behemothmoon.vesh;

import dev.behemothmoon.advancement.ModTriggers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The heart of the moon, where it has fallen: each of those who broke it opens it once. It waits two days. */
public final class CoeurTombe extends Entity {

    private static final int DUREE = 48000;
    /** Points of experience, for each (the rematch gives 240 000 in its first difficulty). */
    private static final int EXPERIENCE = 300_000;

    private final Set<UUID> pour = new HashSet<>(), servis = new HashSet<>();
    private boolean chef;
    private int age;

    public CoeurTombe(EntityType<? extends CoeurTombe> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    void pour(Collection<UUID> qui, boolean chef) {
        pour.addAll(qui);
        this.chef = chef;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (++age > DUREE || !pour.isEmpty() && servis.containsAll(pour) && age > 60 && finA > 0 && age > finA)) {
            discard();
        }
        if (level() instanceof ServerLevel w && tickCount % 38 == 0) {
            Siege.son(w, position(), "vesh_battement", 1.0F, 1.1F);
        }
    }

    private int finA;

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!(p instanceof ServerPlayer s) || !(level() instanceof ServerLevel w)) {
            return InteractionResult.SUCCESS;
        }
        if (!pour.contains(s.getUUID())) {
            s.displayClientMessage(Component.translatable("behemothmoon.vesh.coeur.autre").withStyle(x -> x.withColor(0xFF9BB5)), true);
            return InteractionResult.CONSUME;
        }
        if (!servis.add(s.getUUID())) {
            s.displayClientMessage(Component.translatable("behemothmoon.vesh.coeur.deja").withStyle(x -> x.withColor(0xFF9BB5)), true);
            return InteractionResult.CONSUME;
        }
        for (ItemStack i : butin(w, s)) {
            ItemHandlerHelper.giveItemToPlayer(s, i);
        }
        dev.behemothmoon.kharzuul.Revanche.donner(s, EXPERIENCE);
        Siege.son(w, position(), "creature.khar_zuul.coeur", 2.0F, 1.2F);
        dev.behemothmoon.kharzuul.Sorts.envoyer(w, position(), dev.behemothmoon.kharzuul.Sorts.ONDE, 9, 6, 1.0);
        LuneVesh.vaincue(w, s);
        if (servis.containsAll(pour)) {
            finA = age + 200;
        }
        return InteractionResult.CONSUME;
    }

    /** A heart (embers instead once one has them all), embers, and, very rarely, the Hand: a little less rare each time it is refused. */
    private List<ItemStack> butin(ServerLevel w, ServerPlayer p) {
        List<ItemStack> l = new ArrayList<>();
        RandomSource r = w.random;
        int braises = 2 + r.nextInt(3) + (chef ? 2 : 0);
        if (CoeurDeVesh.coeurs(p) + p.getInventory().countItem(VeshRegistre.COEUR.get()) < CoeurDeVesh.MAX) {
            l.add(new ItemStack(VeshRegistre.COEUR.get()));
        } else {
            braises += 2;
        }
        l.add(new ItemStack(VeshRegistre.BRAISE.get(), braises));
        VeshDonnees d = VeshDonnees.de(w);
        int n = d.patience.getOrDefault(p.getUUID(), 0);
        if (r.nextDouble() < chance(n)) {
            l.add(new ItemStack(VeshRegistre.MAIN.get()));
            d.patience.remove(p.getUUID());
            ModTriggers.award(p, "vesh_hand");
        } else {
            d.patience.put(p.getUUID(), n + 1);
        }
        d.setDirty();
        return l;
    }

    /** 4 % the first night, 3 more each night without it. */
    static double chance(int sans) {
        return 0.04 + 0.03 * sans;
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        lire(t, "Pour", pour);
        lire(t, "Servis", servis);
        chef = t.getBoolean("Chef");
        age = t.getInt("Age");
        finA = t.getInt("FinA");
    }

    private static void lire(CompoundTag t, String k, Set<UUID> s) {
        for (Tag u : t.getList(k, Tag.TAG_INT_ARRAY)) {
            s.add(NbtUtils.loadUUID(u));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        ListTag a = new ListTag(), b = new ListTag();
        pour.forEach(u -> a.add(NbtUtils.createUUID(u)));
        servis.forEach(u -> b.add(NbtUtils.createUUID(u)));
        t.put("Pour", a);
        t.put("Servis", b);
        t.putBoolean("Chef", chef);
        t.putInt("Age", age);
        t.putInt("FinA", finA);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
