package dev.behemothmoon.ysmera;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * v2.35.0 - Ysmera, on the field (ChatGPT's lot V6: YsmeraCombat decides, YsmeraForge applies, YsmeraPilot chains the
 * spells). She waits; a click or a first blow is the challenge. This class gives her a body: her clips, her bar, what the
 * clients must know to draw the magic (client/fx/YsmeraMagic), her retreat when no one is left to fight.
 */
public final class Ysmera extends BehemoonCreature implements dev.behemothmoon.creature.Veilleur {

    /** Kinds of the ValSpell message that are hers (10 and up). */
    public static final int FX_BOLT = 10, FX_CHAIN = 11, FX_FREE = 12, FX_ARRIVAL = 13, FX_SHIELD = 14, FX_CHAIN_HIT = 15;
    private static final double RAY = 36.0, STORM = 80.0, FIELD = 46.0;
    private static final EntityDataAccessor<Integer> AIMED = SynchedEntityData.defineId(Ysmera.class, EntityDataSerializers.INT);
    /** v2.36.0 - asleep on her vigil stone, in her cocoon of blood. */
    private static final EntityDataAccessor<Boolean> COCOON = SynchedEntityData.defineId(Ysmera.class, EntityDataSerializers.BOOLEAN);
    private final dev.behemothmoon.creature.Voix voice = new dev.behemothmoon.creature.Voix(this, "ysmera", 0xE2203A, 0xF0A8B4, 0xFFE4DE);
    private BlockPos vigil;
    private int fightFor;
    private List<LivingEntity> foes = List.of();

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.behemothmoon.ysmera"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private YsmeraPilot pilot;
    private String cast = "";
    private long castAt;
    private int alone;
    private long lastRing;

    public Ysmera(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        bar.setVisible(false);
        bar.setDarkenScreen(true);
    }

    /** Her blows go through armour like any blow, and a raised shield stops them. */
    static DamageSource source(Mob boss) {
        return boss.damageSources().mobAttack(boss);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AIMED, -1);
        entityData.define(COCOON, false);
    }

    public boolean cocoon() {
        return entityData.get(COCOON);
    }

    @Override
    public BlockPos vigil() {
        return vigil;
    }

    @Override
    public void sleepAt(BlockPos stone) {
        vigil = stone;
        entityData.set(COCOON, true);
    }

    /** Whom the ray follows (client: where it ends). */
    public int aimed() {
        return entityData.get(AIMED);
    }

    /** 0, 1, 2: her three attires. */
    @Override
    public CreatureSpecies species() {
        return switch (variant()) {
            case 1 -> CreatureSpecies.get("ysmera_ii");
            case 2 -> CreatureSpecies.get("ysmera_iii");
            default -> baseSpecies();
        };
    }

    private static boolean fighter(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative();
    }

    private boolean enemy(LivingEntity e) {
        return e != this && e.isAlive() && (dev.behemothmoon.creature.LegionBrain.prey(this, e) || e == getLastHurtByMob() && !dev.behemothmoon.creature.LegionBrain.legion(e) && !(e instanceof Player p && !fighter(p)));
    }

    /** v2.36.0 - whoever fights the Legion, not the players alone; looked for twice a second. */
    private List<LivingEntity> fighters() {
        if (tickCount % 10 == 0 || foes.isEmpty()) {
            foes = new ArrayList<>(level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FIELD, 24, FIELD), this::enemy));
            foes.sort((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this)));
            if (foes.size() > 24) {
                foes = new ArrayList<>(foes.subList(0, 24));
            }
        } else {
            foes.removeIf(e -> !enemy(e) || e.level() != level() || e.distanceToSqr(this) > FIELD * FIELD);
        }
        return foes;
    }

    private void challenge(LivingEntity p) {
        if (pilot != null || level().isClientSide || !isAlive() || !enemy(p)) {
            return;
        }
        setTarget(p);
        setInvulnerable(false);
        // (v2.37.0 - what strengthens her blows strengthens her spells: the bonus Paliers gives a boss reached Korvath's hammer, not her ray)
        var in = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        double k = in == null || in.getBaseValue() <= 0 ? 1 : Math.max(1, in.getValue() / in.getBaseValue());
        pilot = new YsmeraPilot(this, RAY * k, STORM * k);
        alone = 0;
        cast = "";
        bar.setVisible(true);
        fightFor = 0;
        playAt("garde", position());
        if (cocoon()) {
            // the cocoon bursts
            entityData.set(COCOON, false);
            playAt("rupture", position());
            if (level() instanceof ServerLevel w) {
                w.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.75F, 0.03F, 0.08F), 2.2F), getX(), getY() + 2, getZ(), 220, 1.3, 1.6, 1.3, 0.2);
                BMNetwork.shake(w, position(), 16, 1.6F, 12);
            }
            voice.once("reveil");
        } else {
            voice.once("defi");
        }
        for (ServerPlayer s : ((ServerLevel) level()).getPlayers(q -> q.distanceToSqr(this) < FIELD * FIELD)) {
            s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 51, 14));
            s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("YSMERA").withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD)));
        }
    }

    /** Called down by the moon of Vesh: she does not wait to be spoken to. */
    public void appelee(LivingEntity p) {
        challenge(p);
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (p.isSpectator()) {
            return InteractionResult.PASS;
        }
        challenge(p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isAlive()) {
            if (pilot != null && pilot.logic().invulnerable() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                if (source.getEntity() != null && level().getGameTime() - lastRing > 6) {
                    // the dome refuses the blow, and shows it
                    lastRing = level().getGameTime();
                    playAt("bouclier", position());
                    Vec3 from = (source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity()).getEyePosition();
                    BMNetwork.valSpell(this, FX_SHIELD, List.of(), List.of(from));
                }
                return false;
            }
            if (source.getEntity() instanceof LivingEntity p && !dev.behemothmoon.creature.LegionBrain.legion(p)) {
                setLastHurtByMob(p);
                challenge(p);
            }
        }
        boolean ok = super.hurt(source, amount);
        if (!isAlive() && !level().isClientSide) {
            retire();
        }
        return ok;
    }

    void playAt(String kind, Vec3 at) {
        var s = sound(kind);
        if (s != null) {
            level().playSound(null, at.x, at.y + 1, at.z, s, SoundSource.HOSTILE, 1.0F, 0.97F + random.nextFloat() * 0.06F);
        }
    }

    /** The end of the challenge, whatever the reason: allies, chains and boosts are taken back. */
    private void retire() {
        if (pilot != null) {
            for (var r : pilot.stop()) {
                free(r);
            }
            pilot = null;
        }
        entityData.set(AIMED, -1);
        bar.setVisible(false);
    }

    private void free(YsmeraCombat.Release r) {
        Player p = level().getPlayerByUUID(r.owner());
        boolean broke = r.reason() == YsmeraCombat.End.DAMAGE;
        BMNetwork.valSpell(this, FX_FREE, List.of(p == null ? -1 : p.getId(), broke ? 1 : 0), List.of());
        if (p != null) {
            playAt(broke ? "rupture" : "expiration", p.position());
        }
    }

    private void loop(String clip) {
        if (!clip().equals(clip) || !clipLoops()) {
            play(clip, true);
        }
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel world) || !isAlive()) {
            return;
        }
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        if (pilot == null) {
            loop("ysmera.veille");
            if (cocoon() && tickCount % 5 == 0) {
                for (Player p : world.players()) {
                    if (fighter(p) && p.distanceToSqr(this) < 81 && hasLineOfSight(p)) {
                        challenge(p);
                        break;
                    }
                }
            }
            return;
        }
        fightFor++;
        List<LivingEntity> all = fighters();
        if (all.isEmpty()) {
            if (++alone > 200) {
                // no one left for ten seconds: she takes her first attire and her strength back
                retire();
                setVariant(0);
                setHealth(getMaxHealth());
                voice.reset();
                dev.behemothmoon.creature.Menace.forget(this);
                if (vigil != null) {
                    moveTo(vigil.getX() + 0.5, vigil.getY() + 1.0, vigil.getZ() + 0.5, getYRot(), 0);
                    entityData.set(COCOON, true);
                }
                return;
            }
        } else {
            alone = 0;
            LivingEntity t = getTarget();
            boolean good = t != null && all.contains(t);
            if (!good || tickCount % 20 == 0) {
                // (whoever hurts her most; else the nearest, a player first)
                LivingEntity worst = dev.behemothmoon.creature.Menace.worst(this, FIELD, all::contains);
                if (worst != null && (!good || dev.behemothmoon.creature.Menace.of(this, worst) > dev.behemothmoon.creature.Menace.of(this, t) * 1.25 + 6)) {
                    setTarget(worst);
                } else if (!good) {
                    setTarget(all.stream().filter(e -> e instanceof Player).findFirst().orElse(all.get(0)));
                }
            }
        }
        if (fightFor == 70) {
            voice.once("mages");
        }
        if (fightFor % 20 == 0) {
            LivingEntity t = getTarget();
            voice.watch(t, t == null ? 0 : distanceTo(t));
            if (getHealth() < getMaxHealth() * 0.12F) {
                voice.once("fin");
            }
        }
        YsmeraCombat.Frame f = pilot.step(all);
        show(world, f);
        String clip = f.spell() == null ? "" : f.spell().clip;
        long began = world.getGameTime() - Math.max(0, f.age());
        if (!clip.equals(cast) || !clip.isEmpty() && began != castAt) {
            cast = clip;
            castAt = began;
            if (!clip.isEmpty()) {
                getNavigation().stop();
                play(clip, false);
                switch (f.spell()) {
                    case BIND -> voice.again("chaines");
                    case RAY -> voice.again("rayon");
                    case STORM -> voice.again("feu");
                    case SPECTRES -> voice.again("spectres");
                    case ASCENSION -> voice.once("ascension");
                    case ECLIPSE -> voice.once("eclipse");
                }
                if (f.spell() == YsmeraCombat.Spell.SPECTRES) {
                    playAt("spectres_" + YsmeraCombat.quantity(f.phase()), position());
                }
            }
        }
        if (variant() != f.phase().ordinal()) {
            setVariant(f.phase().ordinal());
            bar.setColor(variant() == 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        }
        LivingEntity t = getTarget();
        if (f.ray() != null) {
            Entity aim = world.getEntity(f.ray().target());
            entityData.set(AIMED, aim == null ? -1 : aim.getId());
            if (aim != null) {
                faceYaw(yawTo(aim.position()), 14);
            }
        } else {
            entityData.set(AIMED, -1);
            if (f.spell() == null && t != null) {
                faceYaw(yawTo(t.position()), 10);
                double d = distanceTo(t);
                if (d > 14 && onGround()) {
                    if (tickCount % 5 == 0 || getNavigation().isDone()) {
                        getNavigation().moveTo(t, walkModifier() * 1.4);
                    }
                } else {
                    getNavigation().stop();
                }
            }
        }
        if (clip.isEmpty()) {
            loop(groundSpeed() > 0.2F ? "ysmera.marche" : "ysmera.veille");
        }
    }

    /** What this tick's frame tells the clients: the fire announced, the chains closed and opened; its sounds. */
    private void show(ServerLevel world, YsmeraCombat.Frame f) {
        if (!f.warnings().isEmpty()) {
            List<Vec3> where = new ArrayList<>();
            for (var b : f.warnings()) {
                where.add(new Vec3(b.ground().x(), b.ground().y(), b.ground().z()));
            }
            int wait = (int) (f.warnings().get(0).impact() - world.getGameTime());
            BMNetwork.valSpell(this, FX_BOLT, List.of(f.phase().ordinal(), wait), where);
        }
        // (the sound of a fall rises 4 ticks before it strikes; one by volley)
        for (var b : f.warnings()) {
            Vec3 at = new Vec3(b.ground().x(), b.ground().y(), b.ground().z());
            boolean last = f.age() + 11 + f.phase().interval > 132;
            falls.add(new Fall(b.impact() - 4, at, last ? "chute_9" : "chute"));
            break;
        }
        falls.removeIf(x -> {
            if (x.at > world.getGameTime()) {
                return false;
            }
            playAt(x.kind, x.where);
            return true;
        });
        for (var c : f.held()) {
            if (c.expires() - YsmeraCombat.LOCK_TICKS == world.getGameTime()) {
                Player p = world.getPlayerByUUID(c.owner());
                if (p != null) {
                    BMNetwork.valSpell(this, FX_CHAIN, List.of(p.getId()), List.of(new Vec3(c.anchor().x(), c.anchor().y(), c.anchor().z())));
                }
            }
        }
        for (var r : f.released()) {
            free(r);
        }
    }

    private record Fall(long at, Vec3 where, String kind) {
    }

    private final List<Fall> falls = new ArrayList<>();

    /** Participants who leave or die let go of their chains at once (called by the players' events too). */
    public void gone(UUID player) {
        if (pilot != null) {
            pilot.logic().leave(player);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bar != null) {
            bar.removeAllPlayers();
            if (!level().isClientSide) {
                retire();
            }
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            if (vigil != null) {
                dev.behemothmoon.block.VeilleBlock.fallen(level(), vigil);
            }
            dev.behemothmoon.block.VeilleBlock.victory(this, "ysmera");
        }
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide && deathTime == 6) {
            voice.once("mort1");
        } else if (!level().isClientSide && deathTime == 46) {
            voice.once("mort2");
        }
        super.tickDeath();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(clip().equals("ysmera.veille") || clip().equals("ysmera.marche") ? 4 : 20);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // a fight cut short by a save: the dome of that moment is not kept, she waits for the next challenge
        setInvulnerable(tag.getBoolean("YsmeraKept"));
        setVariant(0);
        pilot = null;
        vigil = tag.contains("Vigil") ? BlockPos.of(tag.getLong("Vigil")) : null;
        entityData.set(COCOON, vigil != null);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("YsmeraKept", pilot == null && isInvulnerable());
        if (vigil != null) {
            tag.putLong("Vigil", vigil.asLong());
        }
    }
}
