package dev.behemothmoon.kharzuul;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * What Khar'Zuul calls out of the dark: the shadow of Korvath (strikes close), the shadow of Ysmera (strikes from afar), and
 * his own doubles, which strike once. 35 % of the health of the real ones, no loot, no experience.
 */
public final class Ombre extends BehemoonCreature {

    static final int KORVATH = 0, YSMERA = 1, REFLET = 2;
    private static final EntityDataAccessor<Float> RYTHME = SynchedEntityData.defineId(Ombre.class, EntityDataSerializers.FLOAT);

    private UUID roi;
    private String coup = "";
    private int temps, repos = 30, orphelin;
    private float cap;
    private double sec, rythme = 1, instant, course;
    private String dernier = "";
    private final Set<UUID> pris = new HashSet<>();

    public Ombre(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.3F);
    }

    static Ombre naitre(ServerLevel w, KharZuul roi, int role) {
        var t = ModCreatures.TYPES.get("ombre_khar_zuul");
        if (t == null || !t.isPresent() || !(t.get().create(w) instanceof Ombre o)) {
            return null;
        }
        o.roi = roi.getUUID();
        o.setVariant(role);
        var vie = o.getAttribute(Attributes.MAX_HEALTH);
        if (vie != null) {
            vie.setBaseValue(role == KORVATH ? CreatureSpecies.get("korvath").health * 0.35 : role == YSMERA ? CreatureSpecies.get("ysmera").health * 0.35 : 20);
        }
        o.setHealth(o.getMaxHealth());
        o.setState(KharZuul.CENDRE, true);
        o.getPersistentData().putUUID(KharZuul.LIEN, roi.getUUID());
        return o;
    }

    /**
     * His place on the player's screen. A message that only says where he faces must not stop him short of where he is going
     * (the game does that: after a leap he was drawn up to a third of the way behind, for three seconds); and two steps, not three: he strikes where he is seen.
     */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        boolean tourne = lerpSteps > 0 && x == getX() && y == getY() && z == getZ();
        super.lerpTo(tourne ? lerpX : x, tourne ? lerpY : y, tourne ? lerpZ : z, yaw, pitch, Math.min(steps, 2), teleport);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RYTHME, 1.0F);
    }

    @Override
    public float clipRate() {
        return entityData.get(RYTHME);
    }

    @Override
    public CreatureSpecies species() {
        return CreatureSpecies.get(switch (variant()) {
            case YSMERA -> "ysmera_iii";
            case REFLET -> "khar_zuul_ii";
            default -> "korvath_iii";
        });
    }

    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        return net.minecraft.network.chat.Component.translatable("entity.behemothmoon.ombre_khar_zuul." + variant());
    }

    /** A double: it plays this clip at this speed, strikes at its instant, and is gone. */
    void reflet(ServerPlayer p, String clip, double r, double quand) {
        coup = clip;
        rythme = r;
        instant = quand;
        entityData.set(RYTHME, (float) r);
        faceYaw(yawTo(p.position()), 360);
        cap = getYRot();
        play(KharZuul.PRE + clip, false);
        course = Math.max(0, Math.hypot(p.getX() - getX(), p.getZ() - getZ()) - 2.9);
        setNoGravity(true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (variant() == REFLET || !(source.getEntity() instanceof Player))) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel w) || !isAlive()) {
            return;
        }
        if (!(roi != null && w.getEntity(roi) instanceof KharZuul k && k.isAlive())) {
            if (++orphelin > 40) {
                discard();
            }
            return;
        }
        orphelin = 0;
        if (variant() == REFLET) {
            refleter(w, k);
            return;
        }
        ServerPlayer p = null;
        for (ServerPlayer q : k.combattants()) {
            if (p == null || q.distanceToSqr(this) < p.distanceToSqr(this)) {
                p = q;
            }
        }
        if (!coup.isEmpty()) {
            temps++;
            setYRot(cap);
            yBodyRot = cap;
            yHeadRot = cap;
            if (variant() == KORVATH) {
                korvath(w, k);
            } else {
                ysmera(w, k, p);
            }
            if (temps >= species().duration(clip()) * 20) {
                coup = "";
                repos = 16 + random.nextInt(18);
            }
            return;
        }
        if (p == null) {
            boucle(variant() == KORVATH ? "korvath.veille" : "ysmera.veille");
            return;
        }
        faceYaw(yawTo(p.position()), 11);
        double d = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
        repos--;
        if (variant() == KORVATH) {
            if (repos <= 0 && d < 5.6) {
                String c = d < 2.4 && !dernier.equals("talon") ? "talon" : d > 2.2 && !dernier.equals("seisme") && random.nextInt(5) < 2 ? "seisme" : dernier.equals("revers") ? "rotation" : "revers";
                frapper("korvath.", c);
                return;
            }
            if (d > 2.6) {
                boolean vite = d > 6;
                avancer(w, p.position(), vite ? 4.2 : 1.9);
                boucle(vite ? "korvath.assaut" : "korvath.marche");
            } else {
                boucle("korvath.veille");
            }
        } else {
            if (repos <= 0 && d < 32 && hasLineOfSight(p)) {
                frapper("ysmera.", dernier.equals("chaines") ? "spectres" : "chaines");
                return;
            }
            if (d < 7) {
                avancer(w, position().add(position().subtract(p.position())), 2.4);
                boucle("ysmera.marche");
            } else if (d > 20) {
                avancer(w, p.position(), 2.4);
                boucle("ysmera.marche");
            } else {
                boucle("ysmera.veille");
            }
        }
    }

    private void frapper(String prefixe, String c) {
        coup = c;
        dernier = c;
        temps = 0;
        cap = getYRot();
        pris.clear();
        play(prefixe + c, false);
    }

    private void boucle(String c) {
        if (!clip().equals(c) || !clipLoops()) {
            play(c, true);
        }
    }

    private void avancer(ServerLevel w, Vec3 vers, double vitesse) {
        Vec3 d = vers.subtract(position()).multiply(1, 0, 1).normalize();
        Vec3 pied = position().add(d.scale(1.4));
        double y = Effets.sol(w, pied.x, pied.z, getY());
        if (!w.getBlockState(net.minecraft.core.BlockPos.containing(pied.x, y - 0.5, pied.z)).isAir()) {
            move(MoverType.SELF, d.scale(vitesse / 20));
        }
    }

    private void korvath(ServerLevel w, KharZuul k) {
        Vec3 f = Vec3.directionFromRotation(0, cap);
        switch (coup) {
            case "revers" -> {
                if (temps == 33 || temps == 53) {
                    arc(w, k, 4.4, 150, 0.55);
                }
            }
            case "rotation" -> {
                if (temps == 24 || temps == 38 || temps == 52) {
                    arc(w, k, 4.2, 360, 0.50);
                }
            }
            case "talon" -> {
                if (temps == 22) {
                    onde(w, k, position(), 3.2, 0.45);
                }
            }
            case "seisme" -> {
                if (temps == 30) {
                    // (the mark on the ground, as for his father)
                    k.marque(position().add(f.scale(2.9)), 2.4, 25);
                }
                if (temps == 55) {
                    onde(w, k, position().add(f.scale(2.9)), 6, 0.75);
                }
            }
            default -> {
            }
        }
    }

    private void arc(ServerLevel w, KharZuul k, double r, double largeur, double mult) {
        pris.clear();
        for (ServerPlayer p : k.combattants()) {
            if (p.distanceTo(this) < r + 0.4 && Math.abs(Mth.wrapDegrees(yawTo(p.position()) - cap)) <= largeur / 2 && pris.add(p.getUUID())) {
                k.frappe(p, Attaque.OMBRES, mult, 0.8, 0.2, position(), true);
            }
        }
        Sorts.envoyer(w, position(), Sorts.COUPE, r, largeur, cap, 1.4, 1);
    }

    private void onde(ServerLevel w, KharZuul k, Vec3 c, double r, double mult) {
        Vec3 s = Effets.auSol(w, c);
        Effets.eclats(w, s, 0.6);
        k.onde(s, 20, r, mult);
        k.son("poing", s, 1.3F);
    }

    private void ysmera(ServerLevel w, KharZuul k, ServerPlayer p) {
        if (p == null) {
            return;
        }
        if (coup.equals("chaines")) {
            if (temps < 24) {
                faceYaw(yawTo(p.position()), 8);
                cap = getYRot();
            }
            if (temps == 26 || temps == 33 || temps == 40) {
                Vec3 o = position().add(0, 2.4, 0).add(Vec3.directionFromRotation(0, cap).scale(0.9));
                k.trait(o, p.position().add(0, 1, 0).subtract(o).normalize().scale(1.25), 0.40);
                k.son("trait", o, 1.35F);
            }
        } else if (temps == 20 || temps == 32 || temps == 44) {
            k.chute(p.position(), 2.4, 0.5, 24);
        }
    }

    /** A double of himself (the client draws his fire at his size). */
    public boolean reflet() {
        return variant() == REFLET;
    }

    private void refleter(ServerLevel w, KharZuul k) {
        double av = sec;
        sec += 0.05 * rythme;
        setYRot(cap);
        yBodyRot = cap;
        yHeadRot = cap;
        if (coup.equals("saut")) {
            float[] a = species().rootAt(clip(), (float) av), b = species().rootAt(clip(), (float) sec);
            float[][] rows = species().root(clip());
            if (a != null && b != null && Math.abs(rows[rows.length - 1][3]) > 0.5) {
                move(MoverType.SELF, Vec3.directionFromRotation(0, cap).scale((b[2] - a[2]) * course / rows[rows.length - 1][3]));
            }
        }
        if (av < instant && sec >= instant) {
            if (coup.equals("claque")) {
                k.claque(w, position(), cap, Attaque.DEDOUBLEMENT);
            } else {
                Vec3 c = Effets.auSol(w, position().add(Vec3.directionFromRotation(0, cap).scale(2.9)));
                Effets.eclats(w, c, 1.8);
                k.son("poing", c, 0.8F);
                k.onde(c, 24, 9, 0.6);
            }
        }
        if (sec > instant + 0.55 * rythme || tickCount > 160) {
            Sorts.envoyer(w, position().add(0, 9.9, 0), Sorts.ECLAT, 0.9);
            Effets.part(w, Effets.CENDRE, getX(), getY() + 7, getZ(), 40, 2, 4.5, 2, 0);
            discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(variant() == REFLET ? 40 : 6);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        if (roi != null) {
            t.putUUID("KzRoi", roi);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.hasUUID("KzRoi")) {
            roi = t.getUUID("KzRoi");
        }
        if (variant() == REFLET) {
            discard();
        }
    }
}
