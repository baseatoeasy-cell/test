package dev.behemothmoon.ysmera;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import dev.behemothmoon.network.BMNetwork;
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
public final class Ysmera extends BehemoonCreature {

    /** Kinds of the ValSpell message that are hers (10 and up). */
    public static final int FX_BOLT = 10, FX_CHAIN = 11, FX_FREE = 12, FX_ARRIVAL = 13, FX_SHIELD = 14, FX_CHAIN_HIT = 15;
    private static final double RAY = 13.0, STORM = 22.0, FIELD = 46.0;
    private static final EntityDataAccessor<Integer> AIMED = SynchedEntityData.defineId(Ysmera.class, EntityDataSerializers.INT);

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

    private List<ServerPlayer> fighters() {
        List<ServerPlayer> l = new ArrayList<>();
        if (level() instanceof ServerLevel w) {
            for (ServerPlayer p : w.players()) {
                if (fighter(p) && p.distanceToSqr(this) < FIELD * FIELD) {
                    l.add(p);
                }
            }
        }
        return l;
    }

    private void challenge(Player p) {
        if (pilot != null || level().isClientSide || !isAlive() || !fighter(p)) {
            return;
        }
        setTarget(p);
        setInvulnerable(false);
        pilot = new YsmeraPilot(this, RAY, STORM);
        alone = 0;
        cast = "";
        bar.setVisible(true);
        playAt("garde", position());
        for (ServerPlayer s : fighters()) {
            s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 51, 14));
            s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("YSMERA").withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD)));
        }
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
            if (source.getEntity() instanceof Player p) {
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
            return;
        }
        List<ServerPlayer> all = fighters();
        if (all.isEmpty()) {
            if (++alone > 200) {
                // no one left for ten seconds: she takes her first attire and her strength back
                retire();
                setVariant(0);
                setHealth(getMaxHealth());
                return;
            }
        } else {
            alone = 0;
            LivingEntity t = getTarget();
            if (!(t instanceof ServerPlayer sp) || !all.contains(sp)) {
                all.sort((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this)));
                setTarget(all.get(0));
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
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("YsmeraKept", pilot == null && isInvulnerable());
    }
}
