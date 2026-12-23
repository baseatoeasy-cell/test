package dev.behemothmoon.creature;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * v2.36.0 - Thalven himself again: a traveller of the Crescent with his staff, who stays by the stones that held him. He gives
 * his Astrolabe to each of those who freed him, once, and says three things to whoever listens.
 */
public final class VoyageurLibere extends BehemoonCreature {
    private final Set<UUID> amis = new HashSet<>(), servis = new HashSet<>();
    private final Voix voice = new Voix(this, "thalven", 0xF3C778, 0xF3C778, 0xEADCF8);
    private int parole, attente;
    private boolean leve;

    public VoyageurLibere(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    void libere(Collection<UUID> qui) {
        amis.addAll(qui);
        leve = true;
        play("voyageur.releve", false);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        getNavigation().stop();
        if (leve) {
            if (clipTime() >= species().duration("voyageur.releve") - 0.05F) {
                leve = false;
                play("voyageur.repos", true);
                voice.once("liberte");
            }
            return;
        }
        attente = Math.max(0, attente - 1);
        if (!clip().equals("voyageur.repos")) {
            play("voyageur.repos", true);
        }
        Player p = level().getNearestPlayer(this, 9);
        if (p != null) {
            // he turns to whoever comes, without hurry
            float to = (float) (net.minecraft.util.Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
            float y = net.minecraft.util.Mth.approachDegrees(getYRot(), to, 2.5F);
            setYRot(y);
            setYBodyRot(y);
            setYHeadRot(y);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer p && !leve && attente == 0) {
            attente = 30;
            if (amis.contains(p.getUUID()) && servis.add(p.getUUID())) {
                ItemStack s = new ItemStack(dev.behemothmoon.thalven.Astrolabe.OBJET.get());
                if (!p.getInventory().add(s)) {
                    p.drop(s, false);
                }
                voice.dire("don");
                level().playSound(null, blockPosition(), dev.behemothmoon.croissant.Escales.son("carte"), SoundSource.NEUTRAL, 0.8F, 1);
            } else {
                voice.dire("parole" + parole++ % 3);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void travel(Vec3 v) {
        super.travel(Vec3.ZERO);
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    private static ListTag liste(Set<UUID> s) {
        ListTag l = new ListTag();
        s.forEach(u -> l.add(NbtUtils.createUUID(u)));
        return l;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.put("Amis", liste(amis));
        t.put("Servis", liste(servis));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        for (Tag u : t.getList("Amis", 11)) {
            amis.add(NbtUtils.loadUUID(u));
        }
        for (Tag u : t.getList("Servis", 11)) {
            servis.add(NbtUtils.loadUUID(u));
        }
    }
}
