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
    /** v2.51.0 - his place in a refuge (thalven/Refuge); null while he rests by his stone. */
    private net.minecraft.core.BlockPos chez;
    private final java.util.Map<UUID, Long> caps = new java.util.HashMap<>();
    private net.minecraft.world.entity.LivingEntity intrus;
    private int coup;

    public VoyageurLibere(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    void libere(Collection<UUID> qui) {
        amis.addAll(qui);
        if (level() instanceof net.minecraft.server.level.ServerLevel w) {
            dev.behemothmoon.thalven.Refuge.de(w).retenir(amis, servis, w.getServer().overworld().getGameTime());
        }
        leve = true;
        play("voyageur.releve", false);
    }

    public void installer(net.minecraft.core.BlockPos p, Set<UUID> amis, Set<UUID> servis) {
        chez = p.immutable();
        this.amis.addAll(amis);
        this.servis.addAll(servis);
    }

    /** He goes on his way; by his stone he leaves his mat and a lamp. */
    public void partir() {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel w)) {
            return;
        }
        if (chez == null) {
            String[] laisse = {"croissant_natte", "croissant_lanterne"};
            for (int i = 0; i < 2; i++) {
                net.minecraft.core.BlockPos p = blockPosition().offset(i, 0, 0);
                var b = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(dev.behemothmoon.BehemothMoon.id(laisse[i]));
                if (b != null && w.getBlockState(p).canBeReplaced()) {
                    w.setBlock(p, b.defaultBlockState(), 3);
                }
            }
        }
        w.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.05);
        discard();
    }

    /** In a refuge: a beast that comes in meets his staff; then he walks back to his place. */
    private boolean veiller() {
        if (coup > 0) {
            coup--;
            if (coup == 11 && intrus != null && intrus.isAlive() && distanceToSqr(intrus) < 4 * 4) { // (the staff lands half a second in)
                intrus.hurt(damageSources().mobAttack(this), 24);
                intrus.knockback(1.1, getX() - intrus.getX(), getZ() - intrus.getZ());
            }
            return true;
        }
        if (tickCount % 10 == 0 || intrus != null && !intrus.isAlive()) {
            intrus = null;
            double d = 18 * 18;
            for (var e : level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(chez).inflate(18, 8, 18), dev.behemothmoon.batir.Gardes::ennemi)) {
                if (e.distanceToSqr(this) < d) {
                    d = e.distanceToSqr(this);
                    intrus = e;
                }
            }
        }
        if (intrus == null && blockPosition().distSqr(chez) < 2) {
            return false;
        }
        Vec3 but = intrus != null ? intrus.position() : Vec3.atBottomCenterOf(chez);
        float y = net.minecraft.util.Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(but.z - getZ(), but.x - getX())) - 90, 12);
        setYRot(y);
        setYBodyRot(y);
        setYHeadRot(y);
        if (intrus != null && distanceToSqr(intrus) < 2.6 * 2.6) {
            getNavigation().stop();
            play("voyageur.baton", false);
            coup = 22;
            return true;
        }
        if (getNavigation().isDone() || tickCount % 15 == 0) {
            if (!getNavigation().moveTo(but.x, but.y, but.z, intrus != null ? 1.5 : 1)) {
                if (intrus == null && tickCount % 60 == 0) {
                    teleportTo(but.x, but.y, but.z);
                }
            }
        }
        if (!clip().equals("voyageur.marche")) {
            play("voyageur.marche", true);
        }
        return true;
    }

    /** Once a day, the way to some place of his people. */
    private boolean cap(ServerPlayer p) {
        long jour = p.serverLevel().getDayTime() / 24000;
        if (caps.getOrDefault(p.getUUID(), -1L) == jour) {
            return false;
        }
        caps.put(p.getUUID(), jour);
        var genres = new dev.behemothmoon.lieux.Genre[]{dev.behemothmoon.lieux.Genre.CAMPEMENT, dev.behemothmoon.lieux.Genre.GRAND_CERCLE, dev.behemothmoon.lieux.Genre.CHANTIER, dev.behemothmoon.lieux.Genre.RADEAU, dev.behemothmoon.lieux.Genre.PONTON};
        for (int i = 0; i < genres.length; i++) {
            var l = dev.behemothmoon.lieux.Lieux.pres(p.serverLevel(), genres[(int) Math.floorMod(jour + i, (long) genres.length)], null, p.blockPosition(), 1600);
            if (l != null) {
                var at = l.devant();
                voice.dire("cap", net.minecraft.network.chat.Component.translatable("behemothmoon.lieu." + dev.behemothmoon.lieux.Lieux.court(l.nom())), (int) Math.sqrt(at.distSqr(p.blockPosition())));
                dev.behemothmoon.val.Eclaireuse.route(p, 9, at);
                return true;
            }
        }
        return false;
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
        if (chez == null) {
            getNavigation().stop();
            if (!leve && tickCount % 200 == 90 && level() instanceof net.minecraft.server.level.ServerLevel w) {
                var r = dev.behemothmoon.thalven.Refuge.de(w);
                r.retenir(amis, servis, w.getServer().overworld().getGameTime()); // (one freed before v2.51.0 begins his three days now)
                if (r.remis(w) && w.getNearestPlayer(this, 12) == null) {
                    partir();
                    return;
                }
            }
        } else if (tickCount % 40 == 5 && level() instanceof net.minecraft.server.level.ServerLevel w && !dev.behemothmoon.thalven.Refuge.de(w).cestLui(this)) {
            discard();
            return;
        } else if (veiller()) {
            return;
        }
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
                if (chez == null) {
                    voice.dire("parole" + parole++ % 3);
                } else if (!cap(p)) {
                    voice.dire("refuge" + parole++ % 4);
                }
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
        super.travel(chez == null ? Vec3.ZERO : v);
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
        if (chez != null) {
            t.putLong("Chez", chez.asLong());
        }
        t.put("Amis", liste(amis));
        t.put("Servis", liste(servis));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        chez = t.contains("Chez") ? net.minecraft.core.BlockPos.of(t.getLong("Chez")) : null;
        for (Tag u : t.getList("Amis", 11)) {
            amis.add(NbtUtils.loadUUID(u));
        }
        for (Tag u : t.getList("Servis", 11)) {
            servis.add(NbtUtils.loadUUID(u));
        }
    }
}
