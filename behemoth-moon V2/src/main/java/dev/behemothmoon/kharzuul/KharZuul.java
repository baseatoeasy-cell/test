package dev.behemothmoon.kharzuul;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.CreatureSpecies;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Khar'Zuul, the last boss: the King (eight blocks), then the Primordial (sixteen). Cerveau decides, Deroule keeps the
 * phases and the heart, this class gives them a body: his clips, his blows at the very instant the clip strikes, the dead
 * and the shadows he raises. TEST VERSION (branch khar-zuul): the figures are bases to be tuned.
 */
public final class KharZuul extends BehemoonCreature implements dev.behemothmoon.creature.Veilleur {

    public static final String PRE = "khar_zuul.";
    /** How far from him a player is in the fight. */
    static final double ARENE = 64.0;
    /** State bit of the creatures he raises: drawn as black stone and embers. */
    public static final int CENDRE = 1 << 10;
    public static final String LIEN = "KzRoi";

    private static final EntityDataAccessor<Float> RYTHME = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.FLOAT);

    /** Strength of the aura (hundredths) and size of the hole above him (tenths of a block), for the client. */
    private static final EntityDataAccessor<Integer> AURA = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TROU = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    /** Where his ray strikes: the light is drawn from it. */
    private static final EntityDataAccessor<org.joml.Vector3f> VISEE = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.VECTOR3);
    /** His throne: where it stands, the way it looks, its state (0 none, 1 whole, 2 breaking, 3 coming back) and since when. */
    /** The way he faces once he is beaten: his door is behind him, and it stays where it opened. */
    private static final EntityDataAccessor<Integer> DURETE = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ADIEU_CAP = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<java.util.Optional<BlockPos>> SIEGE = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Float> SIEGE_CAP = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TRONE = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRONE_T = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    /** How much of him is still stone (hundredths). */
    private static final EntityDataAccessor<Integer> PIERRE = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    /** What is played around him: 0 nothing, 1 to 6 his phases, 7 his farewell, 8 between his two lives. */
    private static final EntityDataAccessor<Integer> MUSIQUE = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    public static final double TRONE_BRISE = 3.1;
    private PartieDeTrone[] pieces;
    private Audience audience;
    /** The stone set in the ground of his island that keeps his place (null: he was called by an egg). */
    private BlockPos veille;
    private long dernierTick = -1;
    private float pierreVue;
    private float auraVue, trouVue;
    /** Who he looks at (an entity's number, -1: nobody). */
    private static final EntityDataAccessor<Integer> REGARD = SynchedEntityData.defineId(KharZuul.class, EntityDataSerializers.INT);
    /** Client: where the hole hangs, where his ray strikes, which way his head is turned (degrees to his left are negative, up is positive, how much of it). */
    private Vec3 trouOu, trouOuO, trouVit, viseeOu, viseeOuO;
    private final float[] regard = new float[3], regardO = new float[3];
    /** What the players have built since the fight began: nothing of it stops him. */
    private Set<BlockPos> bati;
    private int niveau;
    /** Arrows he has already looked at, and whoever has struck him once too often. */
    private Set<Integer> jugees;
    private UUID repousse;
    /** Where the point that strikes is, off the line he looks along (degrees). */
    private float decalage;
    private int bolts;
    private Vol vol;
    /** What the hammer takes: through armour, shield, enchantments and potions. */
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> COUP_DE_MARTEAU = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, dev.behemothmoon.BehemothMoon.id("marteau_de_khar_zuul"));
    /** Share of the player's own life it takes in phases 4, 5 and 6: whoever is whole survives, whoever is not dies. */
    private static final double[] MARTEAU = {0.60, 0.70, 0.80};
    /** All his attacks, 10 % stronger (Alexandre, 26/12). Here and not in his attribute: a king already seated in a world keeps the attribute he was saved with. */
    static final double FORCE = 1.10;

    /** For the automatic trial only: players that are not in the world's list, and who wants to read what happens. */
    static final List<ServerPlayer> ESSAI = new ArrayList<>();
    static Consumer<String> journal;
    /** (the trials only: he strikes when he is told to) */
    public boolean sage;

    private final ServerBossEvent barre = new ServerBossEvent(Component.translatable("entity.behemothmoon.khar_zuul"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final Deroule deroule;
    private final Cerveau cerveau;
    private final Paroles paroles;
    private final List<Effets.Effet> effets;
    private final Map<UUID, Suivi> suivis;
    private List<ServerPlayer> presents = new ArrayList<>();

    private boolean eveille;
    /** The attack under way, or the scene that is not an attack (its clip's name); both empty: he is free. */
    private Attaque action;
    private String scene = "";
    private double temps, duree, rythme = 1;
    private float cap;
    private boolean fixe;
    /** Travel of a leap or a lunge: blocks to cover, over what the clip covers. */
    private double course = -1, denivele;
    private Vec3 visee = Vec3.ZERO, verrou = Vec3.ZERO, depart = Vec3.ZERO;
    private boolean aTouche;
    private final Set<UUID> pris;
    private UUID saisi;
    private final List<UUID> morts, ombres, ailes;
    private int releves, ombresFin, ombresNombre;
    private double subiOnde, seuilOnde;
    private int absentJusqua, seul;
    private double rayonX, rayonZ;
    private boolean tue;
    private int bloque;

    /** What he knows of one player. */
    private static final class Suivi {
        Vec3 pos, vit = Vec3.ZERO;
        double degats, immobile, derriere, cache, loin;
        int soigne = -1000;
        final List<Integer> coups = new ArrayList<>(), fleches = new ArrayList<>();
        /** Where it stood when the warning began, when it left that line (seconds of the warning), to which side. */
        Vec3 debut;
        double parti = -1;
    }

    public KharZuul(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        deroule = new Deroule();
        cerveau = new Cerveau();
        paroles = new Paroles();
        effets = new ArrayList<>();
        suivis = new HashMap<>();
        pris = new HashSet<>();
        morts = new ArrayList<>();
        ombres = new ArrayList<>();
        ailes = new ArrayList<>();
        bati = new HashSet<>();
        jugees = new HashSet<>();
        audience = new Audience(this);
        pieces = new PartieDeTrone[PartieDeTrone.PIECES.length];
        for (int i = 0; i < pieces.length; i++) {
            pieces[i] = new PartieDeTrone(this, PartieDeTrone.PIECES[i]);
            if (level.isClientSide) {
                pieces[i].setId(-1000 - getId() * 8 - i); // (a number the server does not know: a click on the throne speaks for itself)
            }
        }
        setPersistenceRequired();
        setMaxUpStep(2.1F);
        barre.setVisible(false);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RYTHME, 1.0F);
        entityData.define(AURA, 0);
        entityData.define(TROU, 0);
        entityData.define(VISEE, new org.joml.Vector3f());
        entityData.define(ADIEU_CAP, 0.0F);
        entityData.define(DURETE, 0);
        entityData.define(SIEGE, java.util.Optional.empty());
        entityData.define(SIEGE_CAP, 0.0F);
        entityData.define(TRONE, 0);
        entityData.define(TRONE_T, 0);
        entityData.define(PIERRE, 0);
        entityData.define(MUSIQUE, 0);
        entityData.define(REGARD, -1);
    }

    // ------------------------------------------------------------------ the throne

    /** The middle of the throne, on the ground of the arena; null: he has none. */
    public Vec3 siege() {
        BlockPos p = entityData.get(SIEGE).orElse(null);
        return p == null ? null : new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }

    public float siegeCap() {
        return entityData.get(SIEGE_CAP);
    }

    public int trone() {
        return entityData.get(TRONE);
    }

    /** Seconds since the throne began to break, or to come back. */
    public float troneDepuis(float partial) {
        return ((int) level().getGameTime() - entityData.get(TRONE_T) + partial) / 20.0F;
    }

    public float pierreVue() {
        return pierreVue;
    }

    /** On his throne, or rising from it: the fight has not begun. */
    public boolean assis() {
        return !eveille && siege() != null && trone() != 0;
    }

    public Audience audience() {
        return audience;
    }

    private void trone(int etat) {
        entityData.set(TRONE, etat);
        entityData.set(TRONE_T, (int) level().getGameTime());
    }

    /** He sits: at the place he already has, or here. Straight along an axis, for the steps are blocks. */
    private void asseoir(BlockPos ou, float yaw) {
        entityData.set(SIEGE, java.util.Optional.of(ou.immutable()));
        entityData.set(SIEGE_CAP, Mth.wrapDegrees(Math.round(yaw / 90.0F) * 90.0F));
        reprendrePlace(1);
    }

    private void reprendrePlace(int etat) {
        if (siege() == null) {
            asseoir(blockPosition(), getYRot());
            return;
        }
        trone(etat);
        entityData.set(PIERRE, 100);
        audience.dormir();
        play(PRE + "trone_dort", true);
        tenir(siege());
    }

    private void tenir(Vec3 ou) {
        getNavigation().stop();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        setPos(ou.x, ou.y, ou.z);
        float y = siegeCap();
        setYRot(y);
        yBodyRot = y;
        yHeadRot = y;
        cap = y;
    }

    @Override
    public BlockPos vigil() {
        return veille;
    }

    @Override
    public void sleepAt(BlockPos stone) {
        veille = stone;
        asseoir(stone.above(), getYRot());
    }

    void assisJoue(String nom, boolean boucle) {
        if (!clip().equals(PRE + nom) || clipLoops() != boucle) {
            entityData.set(RYTHME, 1.0F);
            play(PRE + nom, boucle);
        }
    }

    double dureeDe(String nom) {
        return species().duration(PRE + nom);
    }

    void pierre(int centiemes) {
        entityData.set(PIERRE, centiemes);
    }

    boolean penche() {
        return clip().equals(PRE + "trone_menace") || clip().equals(PRE + "trone_menace_tient");
    }

    /** The crust of stone gives way when he moves: dust falls from him at these instants. */
    void crisse(ServerLevel w, double t, double... quand) {
        for (double q : quand) {
            if (t >= q && t < q + 0.05) {
                son("pierre", position().add(0, 6, 0), 0.9F + random.nextFloat() * 0.2F);
                Vec3 f = Vec3.directionFromRotation(0, siegeCap());
                BlockState b = net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState();
                w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, b), getX() + f.x * 1.2, getY() + 6.4, getZ() + f.z * 1.2, 46, 1.3, 0.9, 1.3, 0.05);
                w.sendParticles(ParticleTypes.ASH, getX() + f.x * 1.4, getY() + 5.6, getZ() + f.z * 1.4, 60, 1.6, 1.4, 1.6, 0.01);
            }
        }
    }

    /** Where the clip puts him, from the seat. */
    private Vec3 auLeve(double t) {
        float[] q = species().rootAt(clip(), (float) Mth.clamp(t, 0, species().duration(clip())));
        Vec3 s = siege();
        if (q == null || s == null) {
            return position();
        }
        double r = Math.toRadians(siegeCap()), c = Math.cos(r), n = Math.sin(r);
        return s.add(q[0] * c - q[2] * n, 0, q[0] * n + q[2] * c);
    }

    /** He rises, one image after the other. True once he stands in front of the ruins of his throne. */
    boolean seLeve(ServerLevel w, double t, boolean vite) {
        double fin = species().duration(clip()), casse = vite ? 7.75 : 12.25, av = t - 0.05;
        tenir(auLeve(t));
        double etoile = 2.05;
        pierre(vite ? (t < 0.4 ? 45 : t < 1.6 ? 18 : 0) : t < etoile ? 42 : t < 3.4 ? 16 : 0);
        if (!vite) {
            if (passe(av, t, 0.10)) {
                son("etoile", position().add(0, 12, 0), 1.0F);
            }
            if (passe(av, t, etoile)) {
                Vec3 c = position().add(Vec3.directionFromRotation(0, siegeCap()).scale(0.9)).add(0, 6.0, 0);
                son("eveil", c, 1.0F);
                Effets.part(w, Effets.ROUGE, c, 90, 0.7, 0.35);
                Effets.part(w, ParticleTypes.FLASH, c, 1, 0, 0);
                Effets.part(w, ParticleTypes.LAVA, c, 24, 0.5, 0);
                crisse(w, 0, 0);
            }
        }
        double pousse = vite ? 1.0 : 3.9;
        crisse(w, t, vite ? 0.5 : 2.5, pousse, pousse + 0.7, pousse + 1.5);
        if (passe(av, t, pousse + 0.3)) {
            son("rugit", position().add(0, 6, 0), 0.8F);
        }
        for (double pas : vite ? new double[]{5.15, 6.15, 7.0, 8.0} : new double[]{9.2, 10.45, 11.55, 12.6}) {
            if (passe(av, t, pas)) {
                son("pas", position(), 0.9F);
                Effets.part(w, ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 0.4, 0), 6, 0.8, 0.01);
            }
        }
        // whoever stands in his way is moved aside
        for (ServerPlayer p : w.players()) {
            Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
            if (t > pousse && !p.isSpectator() && d.length() < 2.4 && Math.abs(p.getY() - getY()) < 6) {
                d = d.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, siegeCap() + 90) : d.normalize();
                p.setDeltaMovement(d.x * 0.45, 0.12, d.z * 0.45);
                p.hurtMarked = true;
            }
        }
        if (passe(av, t, casse)) {
            briser(w);
        }
        return t >= fin;
    }

    /** What is left of his throne falls down behind him: the arena is free. */
    private void briser(ServerLevel w) {
        trone(2);
        Vec3 s = siege();
        son("trone", s.add(0, 3, 0), 1.0F);
        BlockState b = net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES.defaultBlockState();
        w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, b), s.x, s.y + 3.5, s.z, 260, 2.2, 2.4, 2.2, 0.1);
        w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, s.x, s.y + 1, s.z, 50, 2.4, 0.8, 2.4, 0.03);
    }

    /** He is standing: the fight begins with the one who has made him rise, or with whoever is there. */
    void debout(ServerLevel w, UUID id) {
        setNoGravity(false);
        entityData.set(PIERRE, 0);
        boucle("garde");
        recenser(w);
        ServerPlayer p = null;
        for (ServerPlayer x : presents) {
            p = p == null || x.getUUID().equals(id) ? x : p;
        }
        if (p != null) {
            commencer(p);
            return;
        }
        for (ServerPlayer x : w.players()) {
            if (x.getUUID().equals(id)) {
                x.displayClientMessage(Component.translatable("behemothmoon.trone.creatif"), true);
            }
        }
        reprendrePlace(3);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public net.minecraftforge.entity.PartEntity<?>[] getParts() {
        return pieces;
    }

    @Override
    public boolean canCollideWith(Entity e) {
        return !(e instanceof PartieDeTrone) && super.canCollideWith(e);
    }

    /** Client: where his face is, for whoever speaks to him. */
    public Vec3 visage() {
        float t = clipLoops() ? 0 : ((int) level().getGameTime() - clipStart()) / 20.0F;
        float[] f = species().fxAt(clip() + "@tete", t);
        return f == null ? position().add(0, 6.8, 0) : fxWorld(f, yBodyRot)[0];
    }

    private void placerPieces() {
        if (pieces == null) {
            return;
        }
        Vec3 s = siege();
        boolean la = s != null && !isRemoved() && (trone() == 1 || trone() == 3);
        for (PartieDeTrone p : pieces) {
            p.xo = p.getX();
            p.yo = p.getY();
            p.zo = p.getZ();
            p.placer(s, siegeCap(), la);
        }
    }

    public float auraVue() {
        return auraVue;
    }

    public Vec3 visee() {
        return new Vec3(entityData.get(VISEE));
    }

    public float trouVue() {
        return trouVue;
    }

    /** Client: how far a blow has pushed his chest (forward and sideways, radians), its speed, and the same thing a little later. */
    private final float[] choc = new float[8], chocO = new float[4];

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        Vec3 o = source.getSourcePosition();
        Vec3 d = o == null ? Vec3.directionFromRotation(0, yBodyRot) : o.subtract(position()).multiply(1, 0, 1);
        d = d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, yBodyRot) : d.normalize();
        Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
        float grand = species().id.equals("khar_zuul_ii") ? 0.75F : 1.0F, force = grand * (clip().endsWith("flechit") || clip().endsWith("lien_rompu") || clip().endsWith("onde_interrompue") ? 4.4F : 3.3F);
        choc[4] = Mth.clamp(choc[4] - force * (float) (d.x * f.x + d.z * f.z), -5.0F, 5.0F);
        choc[5] = Mth.clamp(choc[5] + force * (float) (d.x * f.z - d.z * f.x), -5.0F, 5.0F);
    }

    private void amortir() {
        System.arraycopy(choc, 0, chocO, 0, 4);
        float raideur = species().id.equals("khar_zuul_ii") ? 120.0F : 190.0F, frein = species().id.equals("khar_zuul_ii") ? 13.0F : 17.0F;
        for (int k = 0; k < 4; k++) {
            float dt = 0.0125F;
            for (int i = 0; i < 2; i++) {
                choc[4 + i] += dt * (-raideur * choc[i] - frein * choc[4 + i]);
                choc[i] += dt * choc[4 + i];
                choc[2 + i] += (choc[i] - choc[2 + i]) * 0.13F;
            }
        }
    }

    public float[] sursaut(float partial) {
        return new float[]{Mth.lerp(partial, chocO[0], choc[0]), Mth.lerp(partial, chocO[1], choc[1]), Mth.lerp(partial, chocO[2], choc[2]), Mth.lerp(partial, chocO[3], choc[3])};
    }

    public int musique() {
        return entityData.get(MUSIQUE);
    }

    /** Little is left of him: he holds his heart, and drags a leg. */
    private boolean blesse() {
        return deroule.phase() == 3 && getHealth() < getMaxHealth() * 0.15F;
    }

    @Override
    public float loopSpeed(String clip) {
        return clip.equals(PRE + "marche_blesse") ? (species().id.equals("khar_zuul_ii") ? 42 : 37) / 16.0F : 0.0F;
    }

    /** The middle of the hole: above his head, whatever he does; it follows him as a heavy thing would, never stiffly. */
    public Vec3 trouLieu(float partial) {
        return trouOu == null ? trouVoulu() : trouOuO.lerp(trouOu, partial);
    }

    public float trouHaut(float partial) {
        return (float) (trouLieu(partial).y - getPosition(partial).y);
    }

    public Vec3 viseeVue(float partial) {
        return viseeOu == null ? visee() : viseeOuO.lerp(viseeOu, partial);
    }

    /** {degrees from straight ahead, as a heading goes; degrees up; how much of it, 0 to 1}. */
    public float[] regard(float partial) {
        return new float[]{Mth.lerp(partial, regardO[0], regard[0]), Mth.lerp(partial, regardO[1], regard[1]), Mth.lerp(partial, regardO[2], regard[2])};
    }

    /** (both sides) seconds of the clip under way. */
    private float seconde() {
        return clipLoops() ? 0 : (level().getGameTime() - clipStart()) / 20.0F * clipRate();
    }

    private static double doux(double x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** Eight blocks and a half of air between his head and it. */
    private static final double AU_DESSUS = 8.5, POUR_LE_MARTEAU = 24.9;

    private Vec3 trouVoulu() {
        Vec3 o = position();
        if (clip().equals(PRE + "marteau")) {
            return o.add(0, POUR_LE_MARTEAU, 0); // (his gestures were made for that height)
        }
        float c = seconde();
        float[] f = species().fxAt(clip() + "@tete", c);
        Vec3 t = f == null ? o.add(0, getBbHeight(), 0) : fxWorld(f, yBodyRot)[0];
        double h = t.y + AU_DESSUS + trouVue;
        if (variant() == 2 && clip().equals(PRE + "eveil_1")) {
            // he pulls it down on himself, and it bursts
            h = Mth.lerp(doux((c - 2.4) / 0.7) * (1 - doux((c - 3.5) / 1.3)), h, o.y + 17.5 + 0.9 * trouVue);
        }
        return new Vec3(Mth.lerp(0.35, o.x, t.x), h, Mth.lerp(0.35, o.z, t.z));
    }

    private void suivreTrou() {
        Vec3 v = trouVoulu();
        if (trouOu == null || trouOu.distanceToSqr(v) > 45 * 45) {
            trouOu = v;
            trouVit = Vec3.ZERO;
        }
        trouOuO = trouOu;
        double k = clip().equals(PRE + "marteau") ? 0.12 : 0.045;
        trouVit = trouVit.scale(1 - 2 * Math.sqrt(k)).add(v.subtract(trouOu).scale(k));
        trouOu = trouOu.add(trouVit);
        Vec3 w = visee();
        viseeOuO = viseeOu = viseeOu == null || viseeOu.distanceToSqr(w) > 30 * 30 ? w : viseeOu;
        viseeOu = viseeOu.lerp(w, 0.45);
    }

    /** How free his head is in this clip: his gestures have their own looks. */
    private float libre() {
        if (!clip().startsWith(PRE)) {
            return 0;
        }
        String c = clip().substring(PRE.length());
        float t = seconde();
        return switch (c) {
            case "garde", "marche", "garde_blesse", "marche_blesse", "tourne_g", "tourne_d", "vol", "trone_ecoute", "trone_parle" -> 1;
            case "trone_eveil" -> t > 2.0F ? 1 : 0;
            case "trone_geste" -> 0.25F;
            case "trone_menace", "trone_menace_tient", "trone_recule" -> 0.7F;
            case "trone_leve" -> t > 3.0F ? 1 : 0;
            case "trone_leve_vite" -> t > 0.6F ? 1 : 0;
            case "boules", "parade" -> 0.5F;
            default -> 0;
        };
    }

    private void regarderVers() {
        System.arraycopy(regard, 0, regardO, 0, 3);
        float l = libre(), k = 0;
        Entity e = l > 0 ? level().getEntity(entityData.get(REGARD)) : null;
        if (e != null) {
            float[] f = species().fxAt(clip() + "@tete", seconde());
            Vec3 d = e.getEyePosition().subtract(f == null ? position().add(0, getBbHeight() * 0.85, 0) : fxWorld(f, yBodyRot)[0]);
            float y = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-d.x, d.z)) - yBodyRot), x = (float) Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
            // someone behind him: he does not turn his head like an owl, he looks ahead again (and turns his body)
            k = l * Mth.clamp((140 - Math.abs(y)) / 30, 0, 1);
            if (k > 0) {
                regard[0] += Mth.clamp((Mth.clamp(y, -70, 70) - regard[0]) * 0.20F, -9, 9);
                regard[1] += Mth.clamp((Mth.clamp(x, -54, 42) - regard[1]) * 0.20F, -7, 7);
            }
        }
        regard[2] += (k - regard[2]) * 0.11F;
        if (regard[2] < 0.01F) {
            regard[0] *= 0.9F;
            regard[1] *= 0.9F;
        }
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
    public void tick() {
        super.tick();
        placerPieces();
        if (!level().isClientSide) {
            int m = !isAlive() ? adieu() ? 7 : 0 : !eveille || mannequin || barre == null ? 0 : (scene.startsWith("chute") || scene.startsWith("renaissance")) && deroule.vie() == 1 ? 8 : (deroule.vie() - 1) * 3 + deroule.phase();
            if (m != entityData.get(MUSIQUE)) {
                entityData.set(MUSIQUE, m);
                note("musique " + m);
            }
        }
        if (level().isClientSide) {
            pierreVue += (entityData.get(PIERRE) / 100.0F - pierreVue) * (tickCount < 3 ? 1.0F : 0.14F);
            float u = ((int) level().getGameTime() - clipStart()) / 20.0F;
            if (siege() != null && clip().startsWith(PRE + "trone_leve") && u >= 0 && u < species().duration(clip())) {
                // his feet are on the steps: his place is read from the very image that is drawn, not from the server's messages
                Vec3 a = auLeve(u), b = auLeve(u + 0.05);
                setPos(b.x, b.y, b.z);
                xo = xOld = a.x;
                yo = yOld = a.y;
                zo = zOld = a.z;
                lerpSteps = 0;
            }
            if (adieu()) {
                // (the game would turn him towards wherever he walks, and his door with him)
                setYRot(adieuCap());
                yRotO = yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = getYRot();
                Vec3 a = auDepart(adieuDepuis(0)), b = auDepart(adieuDepuis(1));
                setPos(b.x, b.y, b.z);
                xo = xOld = a.x;
                yo = yOld = a.y;
                zo = zOld = a.z;
                lerpSteps = 0;
            }
            // eased by the client: the aura is born and dies, it is not switched
            auraVue += (entityData.get(AURA) / 100.0F - auraVue) * 0.07F;
            amortir();
            trouVue += (entityData.get(TROU) / 10.0F - trouVue) * (clip().equals(PRE + "marteau") ? 0.22F : 0.05F);
            suivreTrou();
            regarderVers();
        }
    }

    /** Speed his clip plays at: his phases make the warning, the blow and the recovery shorter. */
    @Override
    public float clipRate() {
        return entityData.get(RYTHME);
    }

    /** 0 the King, 1 the stones changing place, 2 the Primordial. */
    @Override
    public CreatureSpecies species() {
        return switch (variant()) {
            case 1 -> CreatureSpecies.get("khar_zuul_renaissance");
            case 2 -> CreatureSpecies.get("khar_zuul_ii");
            default -> CreatureSpecies.get("khar_zuul");
        };
    }

    // ------------------------------------------------------------------ who fights

    static boolean combattant(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative();
    }

    /** The players of the fight, as of this tick. */
    public List<ServerPlayer> combattants() {
        return presents;
    }

    /** For what he calls: who may be hunted, and whom to hunt first. */
    public boolean fights(LivingEntity e) {
        return e instanceof ServerPlayer p && p.isAlive() && presents.contains(p);
    }

    public LivingEntity prey(net.minecraft.util.RandomSource r) {
        return presents.isEmpty() ? null : presents.get(r.nextInt(presents.size()));
    }

    private void recenser(ServerLevel w) {
        presents = new ArrayList<>();
        for (ServerPlayer p : w.players()) {
            if (combattant(p) && p.distanceToSqr(this) < ARENE * ARENE) {
                presents.add(p);
            }
        }
        for (ServerPlayer p : ESSAI) {
            if (p.level() == w && p.distanceToSqr(this) < ARENE * ARENE) {
                presents.add(p);
            }
        }
        Set<UUID> la = new HashSet<>();
        for (ServerPlayer p : presents) {
            la.add(p.getUUID());
            Suivi s = suivis.computeIfAbsent(p.getUUID(), k -> new Suivi());
            Vec3 q = p.position();
            if (s.pos != null) {
                Vec3 v = q.subtract(s.pos).scale(20);
                s.vit = v.lengthSqr() > 900 ? Vec3.ZERO : s.vit.lerp(v, 0.35);
            }
            s.pos = q;
            s.degats *= 0.995;
            ItemStack main = p.getUseItem();
            if (p.isUsingItem() && (main.isEdible() || main.getItem() instanceof PotionItem)) {
                s.soigne = tickCount;
            }
            boolean vu = hasLineOfSight(p);
            double angle = Math.abs(Mth.wrapDegrees(yawTo(q) - getYRot()));
            s.immobile = s.vit.horizontalDistance() < 0.6 ? s.immobile + 0.05 : 0;
            s.derriere = angle > 100 ? s.derriere + 0.05 : 0;
            s.cache = vu ? 0 : s.cache + 0.05;
            s.loin = plat(q) > 20 ? s.loin + 0.05 : 0;
            s.coups.removeIf(t -> t < tickCount - 40);
            s.fleches.removeIf(t -> t < tickCount - 40);
        }
        suivis.keySet().removeIf(k -> !la.contains(k) && w.getPlayerByUUID(k) == null);
    }

    private double plat(Vec3 p) {
        return Math.hypot(p.x - getX(), p.z - getZ());
    }

    private ServerPlayer cible() {
        return getTarget() instanceof ServerPlayer p && presents.contains(p) ? p : null;
    }

    private void commencer(Player p) {
        if (eveille || level().isClientSide || !isAlive() || !combattant(p)) {
            return;
        }
        eveille = true;
        seul = 0;
        bati.clear();
        if (combat != null) {
            bati.addAll(combat.poses);
        }
        niveau = Mth.floor(getY() + 0.01);
        setTarget(p);
        cerveau.oublier();
        cerveau.souffle(tickCount, 2.6);
        if (trone() == 1 || trone() == 3) {
            trone(0);
        }
        setNoGravity(false);
        entityData.set(PIERRE, 0);
        barre.setVisible(true);
        note("combat");
        if (level() instanceof ServerLevel w) {
            son("rugit", position(), 1.0F);
            for (ServerPlayer s : w.players()) {
                if (s.distanceToSqr(this) < ARENE * ARENE) {
                    s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 60, 16));
                    s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.translatable(combat == null ? "behemothmoon.trone.titre" : "behemothmoon.revanche.dur." + durete.nom).withStyle(x -> x.withColor(durete.motEn()))));
                    s.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("KHAR'ZUUL").withStyle(x -> x.withColor(durete.nomEn()).withBold(true))));
                }
            }
        }
    }

    /** For the pictures taken by the build machine: he holds this clip and thinks of nothing. */
    private boolean mannequin;

    public void poser(int variante, String clip) {
        mannequin = true;
        if (clip.startsWith("trone_")) {
            asseoir(blockPosition(), getYRot());
            entityData.set(PIERRE, clip.equals("trone_dort") ? 100 : clip.startsWith("trone_menace") ? 40 : clip.startsWith("trone_leve") ? 0 : 52);
        } else {
            trone(0);
            entityData.set(PIERRE, 0);
        }
        entityData.set(AURA, clip.startsWith("trone_") ? 0 : variante == 2 ? 95 : variante == 1 ? 0 : 60);
        entityData.set(TROU, variante == 2 ? 52 : variante == 1 ? 36 : 0);
        if (variant() != variante) {
            setVariant(variante);
        }
        entityData.set(RYTHME, 1.0F);
        play(PRE + clip, false);
    }

    /** For the pictures too: straight to a phase, or to one attack. */
    public void sauter(int vie, int phase) {
        mannequin = false;
        deroule.restaure(vie, phase, 0);
        setVariant(vie == 1 ? 0 : 2);
        applySpeciesAttributes();
        boolean e = eveille;
        eveille = false;
        setHealth((float) (getMaxHealth() * (phase == 1 ? 1 : Deroule.SEUILS[phase - 2])));
        eveille = e;
    }

    public void ordonner(String attaque) {
        if (level() instanceof ServerLevel w && cible() != null) {
            scene = "";
            effets.clear();
            lancer(w, Attaque.valueOf(attaque), cible());
        }
    }

    public void provoquer(Player p) {
        eveille = false;
        trone(0);
        if (level() instanceof ServerLevel w) {
            recenser(w);
        }
        commencer(p);
        eveille = true;
        setTarget(p);
    }

    /** (the test command) */
    void rentrer() {
        abandonner();
    }

    /** (the test command) straight to one of his six phases, with nothing left of the one before. */
    void aller(Player p, int n) {
        boolean attend = trone() != 0 || !eveille;
        congedier();
        action = null;
        scene = "";
        vol = null;
        effets.clear();
        setInvisible(false);
        setNoGravity(false);
        sauter(n > 3 ? 2 : 1, n > 3 ? n - 3 : n);
        if (attend) {
            provoquer(p);
        } else {
            setTarget(p);
        }
    }

    /** No one left for ten seconds: he goes back to what he was, whole. */
    private void abandonner() {
        note("abandon");
        vol = null;
        bati.clear();
        jugees.clear();
        barre.setName(Component.translatable("entity.behemothmoon.khar_zuul"));
        entityData.set(AURA, 0);
        entityData.set(TROU, 0);
        congedier();
        eveille = false;
        action = null;
        scene = "";
        effets.clear();
        paroles.oublier();
        cerveau.oublier();
        deroule.restaure(1, 1, 0);
        montrerBrides();
        setVariant(0);
        applySpeciesAttributes();
        setHealth(getMaxHealth());
        setInvisible(false);
        setNoGravity(false);
        barre.setVisible(false);
        // no one is left standing: his throne comes back under him, and he waits again
        reprendrePlace(3);
        if (level() instanceof ServerLevel w) {
            Vec3 c = position();
            son("trone", c.add(0, 3, 0), 0.7F);
            w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 1, c.z, 60, 2.4, 1.2, 2.4, 0.02);
        }
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (p.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (combat != null) {
            // (in the memory of the stone there is nothing left to say: the hand laid on him wakes him - v2.42.0)
            return hand == InteractionHand.MAIN_HAND && assis() && (level().isClientSide || p instanceof ServerPlayer x && Revanche.toucher(this, x)) ? InteractionResult.sidedSuccess(level().isClientSide) : InteractionResult.PASS;
        }
        if (assis()) {
            if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer x) {
                audience.ouvrir(x, false);
            }
            return hand == InteractionHand.MAIN_HAND ? InteractionResult.sidedSuccess(level().isClientSide) : InteractionResult.PASS;
        }
        commencer(p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ------------------------------------------------------------------ blows he takes

    /** Nothing reaches him while he changes, while he is one with the night, or high above the ground. */
    private boolean hors() {
        return scene.startsWith("eveil_") || scene.equals("chute") || scene.startsWith("renaissance") || scene.equals("absent") || isInvisible() || enVol();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            tue = true;
            return super.hurt(source, amount);
        }
        if (tourelle(source)) {
            return false; // neither wakes him nor wounds him
        }
        Entity qui = source.getEntity();
        if (!eveille) {
            if (assis()) {
                if (combat == null && qui instanceof ServerPlayer p && audience.etat() == Audience.Etat.DORT && p.distanceToSqr(siege()) < 14 * 14) {
                    audience.ouvrir(p, true);
                } else if (combat != null && qui instanceof ServerPlayer p) {
                    Revanche.toucher(this, p); // (a blow wakes him as well as a hand)
                }
            } else if (qui instanceof Player p) {
                commencer(p);
            }
            return false;
        }
        if (hors() || !(qui instanceof Player) && !(source.getDirectEntity() instanceof Projectile)) {
            return false;
        }
        Suivi s = qui == null ? null : suivis.get(qui.getUUID());
        boolean fleche = source.getDirectEntity() instanceof Projectile;
        if (s != null) {
            (fleche ? s.fleches : s.coups).add(tickCount);
        }
        Vec3 dou = source.getSourcePosition();
        if (deroule.vie() == 1 && scene.isEmpty() && dou != null && face(dou, 150)) {
            boolean leve = action == Attaque.PARADE && temps > 0.04 && temps < 1.02 || action == Attaque.REPOUSSE && temps < 0.80;
            // struck again and again: he has had enough, his shield comes up and throws them back
            boolean assez = !leve && !fleche && s != null && s.coups.size() >= 3 && interrompre() && cerveau.pret(Attaque.REPOUSSE, tickCount) && plat(dou) < 7;
            if (assez || leve && !fleche && action == Attaque.PARADE) {
                repousse = qui.getUUID();
            }
            if (assez || leve) {
                son("bouclier", position(), fleche ? 1.15F : 1.0F);
                if (level() instanceof ServerLevel w) {
                    Vec3 c = position().add(Vec3.directionFromRotation(0, getYRot()).scale(2.6)).add(0, Mth.clamp(dou.y - getY(), 2.2, 5.0), 0);
                    Effets.part(w, ParticleTypes.CRIT, c, 16, 0.6, 0.5);
                    Effets.part(w, Effets.OR, c, 8, 0.4, 0.2);
                }
                note(fleche ? "fleche arretee" : "coup arrete");
                return false;
            }
        }
        float avant = getHealth();
        boolean ok = super.hurt(source, (float) (deroule.subit(amount, tickCount) * durete.subi));
        float perdu = Math.max(0, avant - getHealth());
        if (ok) {
            if (s != null) {
                s.degats += perdu;
            }
            if (scene.equals("") && action == Attaque.ONDE) {
                subiOnde += perdu;
            }
        }
        return ok;
    }

    /** His health stops at the end of a phase, however great the blow. */
    @Override
    public void setHealth(float v) {
        if (deroule != null && eveille && !tue && !level().isClientSide && v < getHealth()) {
            float bas = (float) (deroule.plancher() * getMaxHealth());
            if (deroule.vie() == 1 || enLAir()) {
                bas = Math.max(bas, 1.0F); // (and he does not fall while he is in the air: he comes down first)
            }
            v = Math.max(v, Math.min(bas, getHealth()));
        }
        super.setHealth(v);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ------------------------------------------------------------------ blows he gives

    /** One player struck by one attack. mult: over his attack damage; bouclier: a raised shield stops it, and pays for it. */
    void frappe(ServerPlayer p, Attaque a, double mult, double recul, double haut, Vec3 centre, boolean bouclier) {
        if (!presents.contains(p)) {
            return;
        }
        aTouche = true;
        cerveau.touche(a);
        note("touche " + a);
        boolean pare = bouclier && p.isBlocking();
        if (pare) {
            ItemStack b = p.getUseItem();
            InteractionHand main = p.getUsedItemHand();
            b.hurtAndBreak(24, p, x -> x.broadcastBreakEvent(main));
            p.getCooldowns().addCooldown(b.getItem(), 80);
            p.stopUsingItem();
            level().broadcastEntityEvent(p, (byte) 30);
            mult *= 0.35;
            recul *= 0.6;
        }
        p.hurt(damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * FORCE * mult * (1 + deroule.bonus()) * durete.degats));
        Vec3 d = p.position().subtract(centre).multiply(1, 0, 1);
        d = d.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, cap) : d.normalize();
        if (recul > 0 && combat == null && level() instanceof ServerLevel w) { // (in the memory the walls hold)
            // he strikes you down, he does not push you off his island
            for (double q = 1.5; q <= 3 + 7 * recul; q += 1.5) {
                Vec3 z = p.position().add(d.scale(q));
                double y = Effets.sol(w, z.x, z.z, p.getY());
                if (w.getBlockState(BlockPos.containing(z.x, y - 0.5, z.z)).isAir()) {
                    recul = Math.min(recul, 0.07 * (q - 1.5));
                    haut = Math.min(haut, 0.22);
                    break;
                }
            }
        }
        p.setDeltaMovement(p.getDeltaMovement().scale(recul < 0.3 ? 0.1 : 0.4).add(d.x * recul, haut, d.z * recul));
        p.hurtMarked = true;
    }

    /** What he is doing is not so far gone that he could not raise his shield. */
    private boolean interrompre() {
        return scene.isEmpty() && (action == null || !fixe && !action.mecanique() && !action.reflexe() && temps < Math.min(0.45, action.impact - 0.3));
    }

    private boolean face(Vec3 p, double largeur) {
        return Math.abs(Mth.wrapDegrees(yawTo(p) - getYRot())) <= largeur / 2;
    }

    /** One arrow out of three: he sees it come, and takes it on his shield. */
    private void intercepter(ServerLevel w) {
        if (deroule.vie() != 1 || !scene.isEmpty() || presents.isEmpty()) {
            return;
        }
        if (tickCount % 60 == 0) {
            jugees.removeIf(i -> w.getEntity(i) == null);
        }
        Vec3 c = position().add(0, getBbHeight() * 0.55, 0);
        for (Projectile f : w.getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(18), x -> x.getOwner() instanceof Player && !jugees.contains(x.getId()))) {
            Vec3 v = f.getDeltaMovement(), d = c.subtract(f.position());
            double l = d.length(), n = v.length();
            if (n < 0.4 || l < 1.5 || v.dot(d) / (n * l) < 0.90 || l / n > 9) {
                continue; // (not for him, or not yet)
            }
            jugees.add(f.getId());
            if (interrompre() && face(f.position(), 130) && random.nextDouble() < durete.garde) {
                ServerPlayer p = f.getOwner() instanceof ServerPlayer q && presents.contains(q) ? q : cible();
                if (p != null) {
                    faceYaw(yawTo(f.position()), 40);
                    lancer(w, Attaque.PARADE, p);
                }
                return;
            }
        }
    }

    /** Only players fight him: no machine does it for them. */
    static boolean tourelle(Entity e) {
        var k = e == null || e instanceof Player ? null : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return k != null && TOURELLES.contains(k.getNamespace());
    }

    /** Sentinelles credits its owner with every shot: the kind of damage is what gives the machine away. */
    static boolean tourelle(DamageSource d) {
        return tourelle(d.getDirectEntity()) || tourelle(d.getEntity())
                || d.typeHolder().unwrapKey().map(k -> TOURELLES.contains(k.location().getNamespace())).orElse(false);
    }

    static final Set<String> TOURELLES = Set.of("sentinelles", "mekanism_turrets", "mekanismturrets", "openmodularturrets", "k_turrets");

    // ------------------------------------------------------------------ what you build against him

    /** A block set down in the middle of the fight. */
    void batir(BlockPos p) {
        if (eveille && bati.size() < 6000) {
            bati.add(p.immutable());
        }
    }

    /** What the players have built there falls (and drops what it was): never the ground itself. */
    int abattre(ServerLevel w, java.util.function.Predicate<Vec3> la) {
        if (bati.isEmpty()) {
            return 0;
        }
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos q : bati) {
            if (q.getY() >= niveau && la.test(Vec3.atCenterOf(q))) {
                l.add(q);
            }
        }
        int n = 0;
        for (BlockPos q : l) {
            bati.remove(q);
            BlockState b = w.getBlockState(q);
            if (b.isAir() || b.getDestroySpeed(w, q) < 0) {
                continue;
            }
            if (n++ < 9) {
                w.destroyBlock(q, true, this);
            } else {
                net.minecraft.world.level.block.Block.dropResources(b, w, q, b.hasBlockEntity() ? w.getBlockEntity(q) : null);
                w.removeBlock(q, false);
            }
        }
        if (n > 2) {
            son("pierre", Vec3.atCenterOf(l.get(0)), 0.8F);
            note("abri brise " + n);
            dire("cachette");
        }
        return n;
    }

    /** What hides this player from him is what it has built. */
    private boolean abri(ServerPlayer p) {
        if (bati.isEmpty()) {
            return false;
        }
        int n = 0;
        for (BlockPos q : bati) {
            n += q.getY() >= niveau && q.distToCenterSqr(p.getX(), p.getY() + 1, p.getZ()) < 3.2 * 3.2 ? 1 : 0;
        }
        var h = level().clip(new ClipContext(getEyePosition(), p.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return n >= 4 || h.getType() == HitResult.Type.BLOCK && bati.contains(h.getBlockPos());
    }

    /** Blocks of ground behind him, up to ten. */
    private double derriere() {
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        ServerLevel w = (ServerLevel) level();
        for (int i = 1; i <= 10; i++) {
            Vec3 q = position().subtract(f.scale(i + (i == 10 ? 1.5 : 0)));
            double y = Effets.sol(w, q.x, q.z, getY());
            if (Math.abs(y - getY()) > 3 || w.getBlockState(BlockPos.containing(q.x, y - 0.5, q.z)).isAir()) {
                return i - 1.5;
            }
        }
        return 10;
    }

    private boolean devant(Vec3 p, double largeur) {
        return Math.abs(Mth.wrapDegrees(yawTo(p) - cap)) <= largeur / 2;
    }

    /** Everyone within a radius of a point (and not far above or below it), once by blow. */
    private boolean rond(Vec3 c, double r, double haut, Attaque a, double mult, double recul, double leve) {
        boolean ok = false;
        for (ServerPlayer p : presents) {
            if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) <= r + 0.3 && p.getY() - c.y < haut && p.getY() - c.y > -3 && pris.add(p.getUUID())) {
                frappe(p, a, mult, recul, leve, c, true);
                ok = true;
            }
        }
        return ok;
    }

    private void arc(double portee, double largeur, Attaque a, double mult, double recul, double leve) {
        pris.clear();
        for (ServerPlayer p : presents) {
            if (plat(p.position()) <= portee + 0.3 && Math.abs(p.getY() - getY()) < 5 && devant(p.position(), largeur) && pris.add(p.getUUID())) {
                frappe(p, a, mult, recul, leve, position(), true);
            }
        }
    }

    /** A point of the body along the clip under way (fists, heart, head), in the world. */
    private Vec3 point(String quoi, double t) {
        float[] f = species().fxAt(clip() + "@" + quoi, (float) t);
        return f == null ? position().add(0, getBbHeight() * 0.6, 0) : fxWorld(f, cap)[0];
    }

    private int tonnerre;

    /** The voice of a bolt: the crack each time, the roll of the thunder now and then. */
    void tonne(Vec3 c) {
        if (tickCount - tonnerre < 3) {
            return;
        }
        boolean roule = tickCount - tonnerre > 14;
        tonnerre = tickCount;
        level().playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 2.2F, 0.75F + random.nextFloat() * 0.3F);
        if (roule) {
            level().playSound(null, c.x, c.y + 20, c.z, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 5.0F, 0.6F + random.nextFloat() * 0.25F);
        }
    }

    void son(String quoi, Vec3 ou, float hauteur) {
        var s = sound(quoi);
        if (s != null) {
            level().playSound(null, ou.x, ou.y, ou.z, s, SoundSource.HOSTILE, 4.0F, hauteur * (0.97F + random.nextFloat() * 0.06F));
        }
    }

    private void dire(String cle) {
        Component l = paroles.dire(cle, tickCount);
        if (l == null || !(level() instanceof ServerLevel w)) {
            return;
        }
        note("dit " + cle);
        for (ServerPlayer p : w.players()) {
            if (p.distanceToSqr(this) < ARENE * ARENE) {
                // (on the screen, as when he sits: not in the chat, where nobody reads in the middle of a fight)
                Audience.envoyer(p, new Audience.Parole(getId(), cle, List.of(), (byte) 4));
            }
        }
    }

    /** (for the film and the trial) told each thing he does. */
    public static void ecouter(java.util.function.Consumer<String> qui) {
        journal = qui;
    }

    static void note(String quoi) {
        if (journal != null) {
            journal.accept(quoi);
        }
    }

    // ------------------------------------------------------------------ the fight, tick by tick

    private void boucle(String nom) {
        if (blesse() && (nom.equals("garde") || nom.equals("marche"))) {
            nom += "_blesse";
        }
        if (!clip().equals(PRE + nom) || !clipLoops()) {
            entityData.set(RYTHME, 1.0F);
            play(PRE + nom, true);
        }
    }

    private void jouer(String nom, double r) {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        rythme = r;
        entityData.set(RYTHME, (float) r);
        play(PRE + nom, false);
        temps = 0;
        duree = species().duration(PRE + nom);
        cap = getYRot();
        fixe = false;
        course = -1;
        denivele = 0;
        pris.clear();
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel w) || !isAlive() || mannequin) {
            return;
        }
        long maintenant = w.getGameTime();
        boolean longtemps = dernierTick >= 0 && maintenant - dernierTick > 200;
        dernierTick = maintenant;
        if (!eveille) {
            if (audience.etat() != Audience.Etat.LEVE && (siege() == null || trone() == 0 || trone() == 2)) {
                asseoir(siege() == null ? blockPosition() : BlockPos.containing(siege()), siege() == null ? getYRot() : siegeCap());
            }
            if (audience.etat() != Audience.Etat.LEVE) {
                tenir(siege());
            }
            if (tickCount % 100 == 5) {
                if (combat == null) {
                    dev.behemothmoon.boussole.Boussole.Trones.noter(w, BlockPos.containing(siege()), true); // (the son's compass knows it)
                }
            }
            audience.tick(w);
            Entity e = eveille ? null : audience.celui(w);
            entityData.set(REGARD, e == null ? -1 : e.getId());
            return;
        }
        if (longtemps) {
            // the place has been left for a long while in the middle of the fight: he has gone back to his throne
            abandonner();
            return;
        }
        if (trone() == 2 && troneDepuis(0) > TRONE_BRISE + 0.5) {
            trone(0);
        }
        recenser(w);
        barre.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        // (the colour is what the drawn bar reads: yellow, his heart is open; blue, nothing reaches him)
        barre.setColor(deroule.ouvert(tickCount) ? BossEvent.BossBarColor.YELLOW : hors() && !scene.equals("absent") ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.RED);
        barre.setName(Component.translatable(deroule.vie() == 1 ? "entity.behemothmoon.khar_zuul" : "behemothmoon.barre.primordial"));
        entityData.set(REGARD, cible() == null ? -1 : cible().getId());
        if (presents.isEmpty()) {
            if (++seul > 200) {
                abandonner();
                return;
            }
        } else {
            seul = 0;
            viserQui();
        }
        for (int i = effets.size() - 1; i >= 0; i--) {
            if (!effets.get(i).tick(w, this, tickCount)) {
                effets.remove(i);
            }
        }
        aura(w);
        lien(w);
        suivreOmbres(w);
        suivreAiles(w);
        intercepter(w);
        if (repousse != null) {
            for (ServerPlayer x : presents) {
                if (x.getUUID().equals(repousse) && plat(x.position()) < 8 && scene.isEmpty() && (interrompre() || action == Attaque.PARADE)) {
                    faceYaw(yawTo(x.position()), 60);
                    lancer(w, Attaque.REPOUSSE, x);
                    break;
                }
            }
            repousse = null;
        }
        if (scene.isEmpty() && !enLAir()) {
            if (deroule.franchit(getHealth() / getMaxHealth()) && deroule.plancher() > 0 || deroule.vie() == 1 && deroule.phase() == 3 && getHealth() <= 1.01F) {
                if (deroule.vie() == 2 && !cerveau.volFait(deroule.phase()) && cible() != null) {
                    // (nor does he leave a phase without having left the ground)
                    setNoGravity(false);
                    setInvisible(false);
                    lancer(w, Attaque.ENVOL, cible());
                    return;
                }
                if (deroule.vie() == 2 && !cerveau.marteauDonne(deroule.phase()) && cible() != null) {
                    // struck down to the end of the phase before he could use it: the hammer falls first
                    setNoGravity(false);
                    setInvisible(false);
                    lancer(w, Attaque.MARTEAU, cible());
                    return;
                }
                passage(w);
                return;
            }
        }
        if (!scene.isEmpty()) {
            jouerScene(w);
        } else if (action != null) {
            jouerAttaque(w);
        } else {
            decider(w);
        }
    }

    /** In the middle of a leap, or hanging above the arena: the change of phase waits until he is down. */
    private boolean enLAir() {
        if (action == null) {
            return false;
        }
        return switch (action) {
            case SAUT, PIQUE -> temps > 0.7 && temps < action.impact + 0.25;
            case RAYON -> temps > 0.5 && temps < 6.6;
            case ANEANTISSEMENT -> temps > 0.5 && temps < 7.4;
            case DEDOUBLEMENT -> temps > 0.3 && temps < 3.7;
            case MARTEAU -> temps < 6.9;
            case BOND -> temps > 0.3 && temps < 1.05;
            case RUEE -> temps > 0.5 && temps < 1.2;
            default -> false;
        };
    }

    private void viserQui() {
        List<Cerveau.Rival> l = new ArrayList<>();
        for (ServerPlayer p : presents) {
            Suivi s = suivis.get(p.getUUID());
            l.add(new Cerveau.Rival(p.getUUID(), plat(p.position()), s.degats, tickCount - s.soigne < 10, s.cache < 0.2, p.getHealth() / p.getMaxHealth()));
        }
        ServerPlayer actuelle = cible();
        if (actuelle != null && action != null) {
            return;
        }
        UUID id = cerveau.cible(l, actuelle == null ? null : actuelle.getUUID(), tickCount, random::nextDouble);
        for (ServerPlayer p : presents) {
            if (p.getUUID().equals(id) && p != actuelle) {
                setTarget(p);
            }
        }
    }

    private Vue regarder(ServerPlayer p) {
        Suivi s = suivis.get(p.getUUID());
        Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
        double l = Math.max(0.01, d.length());
        int proches = 0;
        double ecart = 0;
        for (ServerPlayer a : presents) {
            proches += plat(a.position()) < 10 ? 1 : 0;
            for (ServerPlayer b : presents) {
                ecart = Math.max(ecart, a.distanceTo(b));
            }
        }
        boolean arc = p.isUsingItem() && (p.getUseItem().getItem() instanceof BowItem || p.getUseItem().getItem() instanceof CrossbowItem);
        return new Vue(tickCount, deroule.vie(), deroule.phase(), getHealth() / getMaxHealth(), l, Mth.wrapDegrees(yawTo(p.position()) - getYRot()), p.getY() - getY(),
                s.vit.horizontalDistance(), s.vit.dot(d.scale(1 / l)), s.cache < 0.25, p.onGround(), p.isBlocking(), tickCount - s.soigne < 6, arc,
                presents.size(), proches, ecart, debout(morts), debout(ombres), debout(ailes), s.coups.size(), s.fleches.size(), s.immobile, s.derriere, s.cache, s.loin, voie(p), abri(p), derriere() >= 6);
    }

    /** A body his size can go straight to the target: solid ground, no wall. */
    private boolean voie(ServerPlayer p) {
        Vec3 o = position(), d = p.position().subtract(o);
        double l = d.horizontalDistance();
        for (double s = 2; s < l; s += 2.5) {
            Vec3 q = o.add(d.x / l * s, 0, d.z / l * s);
            double y = Effets.sol((ServerLevel) level(), q.x, q.z, o.y + d.y * s / l);
            if (level().getBlockState(BlockPos.containing(q.x, y - 0.5, q.z)).isAir()) {
                return false;
            }
        }
        HitResult h = level().clip(new ClipContext(o.add(0, 2.6, 0), p.position().add(0, 1.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return h.getType() == HitResult.Type.MISS || h instanceof net.minecraft.world.phys.BlockHitResult b && bati.contains(b.getBlockPos());
    }

    private void decider(ServerLevel w) {
        ServerPlayer p = cible();
        if (p == null) {
            boucle("garde");
            return;
        }
        float ecart = Mth.wrapDegrees(yawTo(p.position()) - getYRot());
        boolean tourne = clip().startsWith(PRE + "tourne_");
        Vue v = regarder(p);
        situation(v, p);
        Attaque a = sage ? null : cerveau.choisir(v, random::nextDouble);
        if (a != null && (Math.abs(v.angle()) < 50 || a == Attaque.TAILLE || a.mecanique())) {
            lancer(w, a, p);
            return;
        }
        boolean marche = !sage && cerveau.allure(v) == Cerveau.Allure.MARCHER;
        if (Math.abs(ecart) > (tourne ? 7 : marche ? 55 : 24)) {
            // he turns on his feet, step by step, at the pace his steps were made for
            faceYaw(yawTo(p.position()), deroule.vie() == 1 ? 6.0F : 4.5F);
            boucle(ecart > 0 ? "tourne_d" : "tourne_g");
        } else if (marche) {
            faceYaw(yawTo(p.position()), deroule.vie() == 1 ? 6 : 4.5F);
            marcher(w, p, v);
        } else {
            faceYaw(yawTo(p.position()), 1.5F);
            bloque = 0;
            if (v.cache() > 3.0 && !v.abri()) {
                casser(w, p.position().add(0, 1, 0));
            }
            boucle("garde");
        }
    }

    /** What the target does gives him something to say. */
    private void situation(Vue v, ServerPlayer p) {
        if (v.soigne()) {
            dire("soin");
        } else if (v.loin() > 7 && v.recul() > 1.5) {
            dire("fuite");
        } else if (v.cache() > 5) {
            dire("cachette");
        } else if (v.sante() < 0.10 && deroule.vie() == 1) {
            dire("dix");
        }
    }

    private void marcher(ServerLevel w, ServerPlayer p, Vue v) {
        double vitesse = species().walkSpeed * (1 + deroule.bonus()) / 20 * (blesse() ? 0.62 : 1);
        Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
        Vec3 pas = d.normalize().scale(Math.min(vitesse, d.length()));
        Vec3 av = position();
        // never off the edge of the world he stands on
        Vec3 pied = position().add(d.normalize().scale(getBbWidth() * 0.5 + 0.6));
        double y = Effets.sol(w, pied.x, pied.z, getY());
        if (w.getBlockState(BlockPos.containing(pied.x, y - 0.5, pied.z)).isAir()) {
            boucle("garde");
            return;
        }
        if (Math.abs(v.angle()) < 70) {
            move(MoverType.SELF, pas);
        }
        boolean avance = position().subtract(av).horizontalDistance() > vitesse * 0.3;
        bloque = avance ? 0 : bloque + 1;
        // he walks through what you have built
        abattre(w, q -> Math.hypot(q.x - getX(), q.z - getZ()) < getBbWidth() * 0.5 + 1.5 && q.y < getY() + getBbHeight());
        if (bloque > 14) {
            casser(w, position().add(d.normalize().scale(getBbWidth() * 0.5 + 1)).add(0, 1.5, 0));
        }
        boucle(avance || bloque < 6 ? "marche" : "garde");
    }

    private int prochaineCasse;

    /** The stone that hides you: he breaks it (never what holds an inventory), if the world lets mobs do so. */
    private void casser(ServerLevel w, Vec3 vers) {
        if (tickCount < prochaineCasse || !ForgeEventFactory.getMobGriefingEvent(w, this)) {
            return;
        }
        prochaineCasse = tickCount + 8;
        Vec3 o = position().add(0, 2.2, 0), d = vers.subtract(o);
        double l = Math.min(d.length(), 24);
        d = d.normalize();
        int n = 0;
        for (double s = getBbWidth() * 0.4; s <= l && n < 18; s += 0.8) {
            Vec3 c = o.add(d.scale(s));
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(c.add(-1.2, -1, -1.2)), BlockPos.containing(c.add(1.2, 2, 1.2)))) {
                BlockState b = w.getBlockState(q);
                float dur = b.getDestroySpeed(w, q);
                if (!b.isAir() && !b.hasBlockEntity() && dur >= 0 && dur <= 50 && q.getY() >= Mth.floor(getY()) && ForgeEventFactory.onEntityDestroyBlock(this, q, b)) {
                    w.destroyBlock(q.immutable(), false, this);
                    if (++n >= 18) {
                        break;
                    }
                }
            }
        }
        if (n > 0) {
            dire("cachette");
        }
    }

    // ------------------------------------------------------------------ attacks

    private void lancer(ServerLevel w, Attaque a, ServerPlayer p) {
        double r = a.rythme((1 + deroule.bonus()) * durete.rythme * cerveau.feinte(a, deroule.phase(), random::nextDouble));
        cerveau.lance(a, tickCount, deroule.phase());
        if (a == Attaque.ENVOL) {
            decoller(w);
            return;
        }
        bolts = 0;
        action = a;
        scene = "";
        aTouche = false;
        saisi = null;
        jouer(a.clip, a == Attaque.ONDE ? 0.73 : r);
        cap = getYRot();
        decalage = 0;
        if (a == Attaque.POING || a == Attaque.FAILLE) {
            // his fist does not fall straight ahead of him: he turns so that it falls on you
            float[] m = species().fxAt(clip() + "@main_d", (float) a.impact);
            decalage = m == null ? 0 : (float) Math.toDegrees(Math.atan2(m[0], m[2]));
        }
        depart = position();
        subiOnde = 0;
        seuilOnde = getMaxHealth() * (0.035 + 0.015 * (presents.size() - 1));
        for (Suivi s : suivis.values()) {
            s.debut = s.pos;
            s.parti = -1;
        }
        note("attaque " + a);
        son(switch (a) {
            case TRAITS, RAFALE, BOULES, ECLAIRS, FOUDRE, METEORITES, RAYON, ONDE, ANEANTISSEMENT, LAME, AILES, MARTEAU -> "charge";
            case PARADE, REPOUSSE -> "bouclier";
            case NUIT -> "coeur";
            default -> "elan";
        }, position().add(0, 4, 0), 1.0F);
        switch (a) {
            case RELEVE -> dire("releve");
            case OMBRES -> dire("ombres");
            case AILES -> dire("ailes");
            case NUIT -> dire("nuit");
            case DEDOUBLEMENT -> dire("dieux");
            case ANEANTISSEMENT -> dire("aneantissement");
            default -> {
            }
        }
    }

    /** Seconds before the blow at which its direction is set for good. */
    private static double verrouA(Attaque a) {
        return switch (a) {
            case SAUT -> 0.80;
            case PIQUE -> 2.10;
            case ESTOC -> 0.68;
            case LAME -> 2.72;
            case CLAQUE -> 0.86;
            case MARTEAU -> 0.80;
            case RAYON -> 99;
            case RUEE -> 0.48;
            case BOND -> 0.24;
            case FOUDRE, METEORITES, PORTAILS, RELEVE, OMBRES, ONDE, NUIT, ANEANTISSEMENT, RAFALE, BOULES, ECLAIRS, PARADE, DEDOUBLEMENT -> 99;
            default -> a.impact - 0.22;
        };
    }

    private int dans(double t) {
        return tickCount + Math.max(1, (int) Math.round((t - temps) / rythme * 20));
    }

    private void jouerAttaque(ServerLevel w) {
        Attaque a = action;
        double av = temps;
        temps += 0.05 * rythme;
        ServerPlayer p = cible();
        // aim, until the blow is locked
        double v = verrouA(a);
        if (p != null && !fixe && temps < v) {
            Vec3 left = gauche(p.position());
            Suivi s = suivis.get(p.getUUID());
            double lead = v > 90 ? 0 : cerveau.visee(deroule.phase(), s.vit.dot(left), Math.max(0, (a.impact - temps) / rythme));
            visee = p.position().add(left.scale(lead));
            float tour = v > 90 ? a == Attaque.RAYON && temps > 3.1 ? 1.6F : a.distance() ? 9 : 5 : temps < 0.35 ? 12 : 8;
            faceYaw(yawTo(visee) + decalage, tour);
            cap = getYRot();
        }
        if (!fixe && passe(av, temps, v)) {
            verrouiller(w, a);
        }
        setYRot(cap);
        yBodyRot = cap;
        yHeadRot = cap;
        for (ServerPlayer q : presents) {
            Suivi s = suivis.get(q.getUUID());
            if (s.debut != null && s.parti < 0 && temps < a.impact && Math.abs(q.position().subtract(s.debut).dot(gauche(s.debut))) > 1.6) {
                s.parti = temps / a.impact;
            }
        }
        racine(av, temps);
        coups(w, a, av, temps, p);
        if (action != a || !scene.isEmpty()) {
            return;
        }
        if (temps >= duree) {
            finAttaque(w, a);
        }
    }

    private static boolean passe(double a, double b, double t) {
        return a < t && t <= b;
    }

    /** His left, looking at a point. */
    private Vec3 gauche(Vec3 p) {
        Vec3 f = p.subtract(position()).multiply(1, 0, 1).normalize();
        return new Vec3(f.z, 0, -f.x);
    }

    private void verrouiller(ServerLevel w, Attaque a) {
        fixe = true;
        verrou = visee;
        double d = plat(visee);
        Vec3 f = Vec3.directionFromRotation(0, cap);
        switch (a) {
            case SAUT, PIQUE -> {
                course = Mth.clamp(d - 2.9, 0, 44);
                // he lands on something: a leap that would end in the void stops short
                while (course > 0) {
                    Vec3 q = position().add(f.scale(course));
                    double y = Effets.sol(w, q.x, q.z, visee.y);
                    if (!w.getBlockState(BlockPos.containing(q.x, y - 0.5, q.z)).isAir()) {
                        denivele = y - getY();
                        break;
                    }
                    course -= 1.5;
                }
                course = Math.max(0, course);
                Vec3 c = Effets.auSol(w, position().add(f.scale(course + 2.9)).add(0, denivele, 0));
                effets.add(new Effets.Marque(c, a == Attaque.PIQUE ? 5.5 : 4.5, tickCount, dans(a.impact)));
            }
            case RUEE -> {
                // straight to you, as far as there is ground
                course = Mth.clamp(d - 4.6, 0, 26);
                while (course > 0) {
                    Vec3 q = position().add(f.scale(course + 2));
                    double y = Effets.sol(w, q.x, q.z, getY());
                    if (Math.abs(y - getY()) < 6 && !w.getBlockState(BlockPos.containing(q.x, y - 0.5, q.z)).isAir()) {
                        break;
                    }
                    course -= 1.5;
                }
                course = Math.max(0, course);
                Sorts.envoyer(w, Effets.auSol(w, position()), Sorts.VEINE, cap, Math.max(12, course / 0.45), course + 3, 1.5, dans(0.60) - tickCount, 34);
            }
            case BOND -> course = derriere();
            case ESTOC -> course = Mth.clamp(d - 6.0, 0, 8);
            case TAILLE -> course = Mth.clamp(d - 5.0, 0, 4.5);
            case SAISIE -> course = Mth.clamp(d - 3.6, 0, 4);
            case POING -> effets.add(new Effets.Marque(Effets.auSol(w, point("main_d", a.impact)), 2.6, tickCount, dans(a.impact)));
            case FAILLE -> effets.add(new Effets.Marque(Effets.auSol(w, point("main_d", a.impact)), 4.2, tickCount, dans(a.impact)));
            case LAME -> Sorts.envoyer(w, Effets.auSol(w, position()), Sorts.LAME, cap, 50, 2.7, dans(3.12) - tickCount, 60);
            default -> {
            }
        }
    }

    /** The travel of the clip, given to the entity: nothing slides, and a leap ends where he aimed. */
    private void racine(double a, double b) {
        float[] p = species().rootAt(clip(), (float) a), q = species().rootAt(clip(), (float) Math.min(b, duree));
        if (p == null || q == null) {
            return;
        }
        float[][] rows = species().root(clip());
        boolean ruee = action == Attaque.RUEE && scene.isEmpty(), bond = action == Attaque.BOND && scene.isEmpty();
        double fin = rows[rows.length - 1][3], k = course >= 0 && !ruee && Math.abs(fin) > 0.2 ? course / Math.abs(fin) : 1;
        double dx = q[0] - p[0], dz = (q[2] - p[2]) * k;
        double part = Math.abs(fin) > 0.2 ? (q[2] - p[2]) / fin : 0;
        if (ruee && course > 0) {
            // the dash itself: all of the way in half a second
            dz += course * (doux((b - 0.55) / 0.58) - doux((a - 0.55) / 0.58));
        }
        boolean vol = action == Attaque.SAUT || action == Attaque.PIQUE || bond;
        if (Math.abs(dx) + Math.abs(dz) < 1e-6 && (!vol || Math.abs(part) < 1e-6)) {
            if (isNoGravity() && variant() != 1) {
                setNoGravity(false);
            }
            return;
        }
        float r = cap * Mth.DEG_TO_RAD, c = Mth.cos(r), s = Mth.sin(r);
        setNoGravity(vol);
        move(MoverType.SELF, new Vec3(dx * c - dz * s, vol && !bond ? denivele * part + (denivele > 0 ? 0.02 : 0) : 0, dx * s + dz * c));
    }

    private void coups(ServerLevel w, Attaque a, double av, double ap, ServerPlayer p) {
        Vec3 f = Vec3.directionFromRotation(0, cap);
        switch (a) {
            case POING -> {
                if (passe(av, ap, 0.90)) {
                    Vec3 c = Effets.auSol(w, point("main_d", 0.90));
                    Effets.eclats(w, c, 1);
                    son("poing", c, 1.05F);
                    abattre(w, q -> q.distanceTo(c) < 4);
                    boolean ok = rond(c, 2.6, 3, a, 1.0, 1.1, 0.45);
                    effets.add(new Effets.Onde(c, 26, 5.8, 0.45, 0.6, a, tickCount).sans(pris));
                    juger(a);
                    if (!ok) {
                        // the fist opened the stone and nothing else: it stays in it
                        coince(w);
                    }
                }
            }
            case TAILLE -> {
                if (passe(av, ap, 1.05)) {
                    arc(8.5, 200, a, 0.85, 0.7, 0.25);
                    balaye(w, 8.5, 200, 1.6);
                    juger(a);
                }
                if (p != null && ap > 1.15 && ap < 1.60) {
                    faceYaw(yawTo(p.position()), 7);
                    cap = getYRot();
                }
                if (passe(av, ap, 1.85)) {
                    arc(9.0, 180, a, 1.0, 1.2, 0.35);
                    balaye(w, 9.0, 180, 2.4);
                }
            }
            case RUEE -> {
                if (passe(av, ap, 0.56)) {
                    son("souffle", position().add(0, 3, 0), 1.15F);
                }
                if (ap > 0.55 && ap < 1.2) {
                    abattre(w, q -> Math.hypot(q.x - getX(), q.z - getZ()) < 3.6);
                    for (ServerPlayer q : presents) {
                        if (plat(q.position()) < 2.6 && Math.abs(q.getY() - getY()) < 5 && pris.add(q.getUUID())) {
                            frappe(q, a, 0.45, 0.6, 0.35, position().subtract(f), true);
                        }
                    }
                }
                // four cuts, and he turns with you between them
                if (p != null && ap > 1.30 && ap < 2.92) {
                    faceYaw(yawTo(p.position()), 9);
                    cap = getYRot();
                }
                double[] coup = {1.26, 1.76, 2.37, 3.00};
                for (int i = 0; i < 4; i++) {
                    if (passe(av, ap, coup[i])) {
                        arc(i == 3 ? 8.4 : 7.6, i == 3 ? 200 : 180, a, i == 3 ? 0.95 : 0.55, i == 3 ? 1.7 : 0.35, i == 3 ? 0.45 : 0.12);
                        balaye(w, 7.6, i == 3 ? 200 : 180, i == 3 ? 1.8 : 2.4, i % 2 == 0 ? 1 : -1);
                        abattre(w, q -> plat(q) < 7.5 && devant(q, 200) && q.y < getY() + 6);
                        if (i == 0) {
                            juger(a);
                        }
                    }
                }
            }
            case PARADE -> {
                if (ap >= 1.0 && av < 1.0) {
                    cerveau.riposte(tickCount);
                }
            }
            case REPOUSSE -> {
                if (passe(av, ap, 0.52)) {
                    son("bouclier", position().add(f.scale(3)), 0.7F);
                    arc(6.6, 150, a, 0.40, 2.7, 0.55);
                    Sorts.envoyer(w, position().add(f.scale(2.4)).add(0, 3.0, 0), Sorts.CLAQUE, cap, 0.42);
                    abattre(w, q -> plat(q) < 6.5 && devant(q, 150) && q.y < getY() + 6);
                    cerveau.riposte(tickCount + 12);
                }
            }
            case TRAITS -> {
                if (passe(av, ap, 1.55)) {
                    Vec3 o = point("main_g", 1.55).add(f.scale(1.2)), but = p == null ? o.add(f.scale(20)) : predire(p, o, 2.7, 0.9);
                    for (int k = -1; k <= 1; k++) {
                        Vec3 d = but.subtract(o).normalize(), g = new Vec3(d.z, 0, -d.x).normalize();
                        effets.add(new Effets.Trait(o, d.add(g.scale(k * 0.070)).normalize().scale(2.7), 0.65));
                    }
                    son("trait", o, 1.0F);
                    juger(a);
                }
            }
            case RAFALE -> {
                for (int i = 0; i < 5; i++) {
                    if (passe(av, ap, 0.86 + 0.62 * i)) {
                        // one where you will be, one where you are: running straight is not enough, neither is stopping
                        Vec3 o = point("main_g", ap).add(f.scale(1.2)), but = p == null ? o.add(f.scale(20)) : predire(p, o, 2.9, i % 2 == 0 ? 1.0 : 0.35);
                        int large = i == 4 ? 1 : 0;
                        for (int k = -large; k <= large; k++) {
                            Vec3 d = but.subtract(o).normalize(), g = new Vec3(d.z, 0, -d.x).normalize();
                            effets.add(new Effets.Trait(o, d.add(g.scale(k * 0.075)).normalize().scale(2.9), 0.45, a, false, 1.6, 45));
                        }
                        son("trait", o, 1.0F + 0.05F * i);
                    }
                }
            }
            case BOULES -> {
                double[] quand = {0.60, 1.10, 1.61};
                for (int i = 0; i < 3; i++) {
                    if (passe(av, ap, quand[i])) {
                        Vec3 o = point(i == 1 ? "main_g" : "main_d", ap).add(0, -0.2, 0);
                        ServerPlayer q = presents.isEmpty() ? null : i == 0 && p != null ? p : presents.get(random.nextInt(presents.size()));
                        jeter(w, o, q == null ? o.add(f.scale(24)) : predire(q, o, 1.55, i == 1 ? 0.9 : 0.55).add(0, -0.9, 0), 1.55, 0.75, 3.0, a);
                        son("souffle", o, 1.3F);
                    }
                }
            }
            case ECLAIRS -> {
                if (passe(av, ap, 0.30)) {
                    volee(w, a, 1, 0, dans(1.04) - tickCount, 5, 0.62);
                }
                if (passe(av, ap, 1.04)) {
                    Vec3 c = Effets.auSol(w, point("main_d", 1.1));
                    Effets.eclats(w, c, 0.8);
                    son("poing", c, 1.1F);
                    // three more waves of them, each where you are now
                    for (int i = 1; i <= 3; i++) {
                        int k = i;
                        effets.add(Effets.alors(tickCount + 9 * i - 2, () -> volee(w, a, 1, 0.45, 13, 4 + k, 0.55)));
                    }
                }
            }
            case BOND -> {
                if (passe(av, ap, 0.32)) {
                    Effets.eclats(w, position(), 0.7);
                    son("souffle", position(), 1.0F);
                }
                if (passe(av, ap, 1.0)) {
                    Vec3 c = Effets.auSol(w, position());
                    Effets.eclats(w, c, 0.8);
                    son("pas", c, 0.6F);
                    effets.add(new Effets.Onde(c, 20, 5, 0.25, 0.8, a, tickCount));
                    cerveau.riposte(tickCount + 6);
                }
            }
            case ESTOC -> {
                if (passe(av, ap, 0.95)) {
                    Vec3 o = position().add(f.scale(1));
                    for (ServerPlayer q : presents) {
                        Vec3 v = q.position().subtract(o);
                        double s = v.x * f.x + v.z * f.z, e = Math.abs(v.x * f.z - v.z * f.x);
                        if (s > -1 && s < 10.5 && e < 1.7 && Math.abs(v.y) < 4 && pris.add(q.getUUID())) {
                            frappe(q, a, 1.2, 1.5, 0.3, o, true);
                        }
                    }
                    Sorts.envoyer(w, o.add(f.scale(3)).add(0, 2.4, 0), Sorts.CLAQUE, cap, 0.30);
                    abattre(w, q -> {
                        double x = q.x - getX(), z = q.z - getZ(), l = x * f.x + z * f.z;
                        return l > 0 && l < 11.5 && Math.abs(x * f.z - z * f.x) < 1.8 && q.y < getY() + 5;
                    });
                    son("epee", position().add(f.scale(5)), 1.2F);
                    juger(a);
                }
            }
            case SAISIE -> saisie(w, av, ap, f);
            case VEINES -> {
                if (passe(av, ap, 0.45)) {
                    double base = cap;
                    int n = 0;
                    List<Double> caps = new ArrayList<>();
                    for (ServerPlayer q : presents) {
                        caps.add((double) yawTo(q.position().add(suivis.get(q.getUUID()).vit.scale(0.35))));
                    }
                    for (int k = -2; k <= 2; k++) {
                        caps.add(base + 36 * k + 18);
                    }
                    for (double c : caps) {
                        if (n++ < 9) {
                            Vec3 d = Vec3.directionFromRotation(0, (float) c);
                            effets.add(new Effets.Veine(position().add(d.scale(1.5)), d, 24, 28, 0.9, 0.7, dans(1.25), 70, a));
                        }
                    }
                }
                if (passe(av, ap, 1.25)) {
                    son("poing", position(), 0.8F);
                    juger(a);
                }
            }
            case RELEVE -> {
                if (passe(av, ap, 1.45)) {
                    relever(w);
                }
            }
            case OMBRES -> {
                if (passe(av, ap, 1.35)) {
                    appelerOmbres(w);
                }
            }
            case NUIT -> {
                if (passe(av, ap, 1.20)) {
                    for (ServerPlayer q : presents) {
                        q.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 110, 0, false, false));
                        q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 62, 0, false, false));
                    }
                    son("nuit", position(), 1.0F);
                }
                if (ap >= duree) {
                    action = null;
                    scene = "absent";
                    absentJusqua = tickCount + 23;
                    setInvisible(true);
                }
            }
            case ONDE -> {
                if (tickCount % 10 == 0) {
                    son("coeur", position().add(0, 5, 0), 1.0F + (float) (0.5 * ap / duree));
                }
                if (subiOnde >= seuilOnde) {
                    ouvrir(w, "onde_interrompue", 3, 4.0, "onde_rompue");
                } else if (ap >= duree) {
                    action = null;
                    scene("onde_du_coeur", 1 + deroule.bonus());
                }
            }
            // ---------------------------------------------------------------- the Primordial
            case FAILLE -> {
                if (passe(av, ap, 0.90)) {
                    Vec3 c = Effets.auSol(w, point("main_d", 0.90));
                    impact(w, c, 1.7);
                    rond(c, 4.2, 5, a, 1.0, 1.2, 0.5);
                    effets.add(new Effets.Onde(c, 26, 9.5, 0.45, 0.7, a, tickCount).sans(pris));
                    juger(a);
                }
            }
            case SAUT -> {
                if (passe(av, ap, 0.85)) {
                    Effets.eclats(w, position(), 1.3);
                    son("souffle", position(), 0.8F);
                }
                if (passe(av, ap, 1.55)) {
                    Vec3 c = Effets.auSol(w, position().add(f.scale(2.9)));
                    impact(w, c, 2.2);
                    rond(c, 4.5, 5, a, 1.2, 1.3, 0.6);
                    effets.add(new Effets.Onde(c, 24, 13, 0.55, 0.9, a, tickCount).sans(pris));
                    juger(a);
                }
            }
            case CLAQUE -> {
                if (passe(av, ap, 1.05)) {
                    claque(w, position(), cap, a);
                }
                if (passe(av, ap, 1.72)) {
                    juger(a); // (once the wave has run)
                }
            }
            case METEORITES -> {
                if (passe(av, ap, 1.25)) {
                    int n = 16 + 7 * deroule.phase() + 4 * (presents.size() - 1);
                    for (int k = 0; k < n && !presents.isEmpty(); k++) {
                        ServerPlayer q = presents.get(k % presents.size());
                        int t = dans(1.80 + 0.105 * k);
                        // one out of four for you, the others all around: the sky is full of them
                        double loin = k % 4 == 0 ? 0 : 4 + 17 * Math.sqrt(random.nextDouble()), an = random.nextDouble() * 6.283;
                        Vec3 c = Effets.auSol(w, q.position().add(suivis.get(q.getUUID()).vit.scale(k % 8 == 0 ? 0.6 : 0)).add(Math.cos(an) * loin, 0, Math.sin(an) * loin));
                        effets.add(new Effets.Chute(c, 2.8, 0.70, t, false, a));
                    }
                    son("rugit", position(), 1.1F);
                    juger(a);
                }
            }
            case PIQUE -> {
                if (passe(av, ap, 0.75)) {
                    Effets.eclats(w, position(), 1.5);
                    son("souffle", position(), 0.7F);
                }
                if (passe(av, ap, 2.35)) {
                    son("elan", position().add(f.scale(course)), 0.6F);
                }
                if (passe(av, ap, 2.69)) {
                    Vec3 c = Effets.auSol(w, position().add(f.scale(2.9)));
                    impact(w, c, 3.0);
                    rond(c, 5.5, 6, a, 1.6, 1.6, 0.75);
                    effets.add(new Effets.Onde(c, 26, 17, 0.6, 1.0, a, tickCount).sans(pris));
                    juger(a);
                    // his arm is in the ground up to the elbow
                    deroule.ouvre(1, (4.95 - 2.69) / rythme, tickCount);
                }
            }
            case FOUDRE -> {
                if (ap > 0.80 && ap < 2.70 && !presents.isEmpty()) {
                    // one at each instant: one out of three where you stand
                    int k = bolts++;
                    ServerPlayer q = presents.get(k % presents.size());
                    double loin = k % 3 == 0 ? 0 : 3.4 + 12 * Math.sqrt(random.nextDouble()), an = random.nextDouble() * 6.283;
                    Vec3 c = Effets.auSol(w, q.position().add(suivis.get(q.getUUID()).vit.scale(k % 6 == 0 ? 0.35 : 0)).add(Math.cos(an) * loin, 0, Math.sin(an) * loin));
                    int t = tickCount + 13;
                    effets.add(new Effets.Marque(c, 1.8, tickCount, t));
                    effets.add(new Effets.Chute(c, 1.9, 0.5, t, true, a));
                }
                if (passe(av, ap, 1.10)) {
                    juger(a);
                }
            }
            case PORTAILS -> portails(w, av, ap, f);
            case LAME -> {
                if (passe(av, ap, 3.12)) {
                    son("lame", position().add(f.scale(16)), 1.0F);
                    abattre(w, q -> {
                        double x = q.x - getX(), z = q.z - getZ(), l = x * f.x + z * f.z;
                        return l > 0 && l < 53 && Math.abs(x * f.z - z * f.x) < 3.2;
                    });
                    for (ServerPlayer q : presents) {
                        Vec3 v = q.position().subtract(position());
                        double s = v.x * f.x + v.z * f.z, e = Math.abs(v.x * f.z - v.z * f.x);
                        if (s > -1 && s < 53 && e < 2.7 && v.y < 12 && v.y > -4 && pris.add(q.getUUID())) {
                            frappe(q, a, 2.1, 1.6, 0.6, position().add(f.scale(s)).add(f.z * 0.1, 0, -f.x * 0.1), true);
                        }
                    }
                    effets.add(new Effets.Veine(position().add(f.scale(3)), f, 400, 50, 1.4, 0.4, tickCount + 6, 56, a).muette());
                    juger(a);
                    deroule.ouvre(2, (4.95 - 3.12) / rythme, tickCount);
                }
            }
            case DEDOUBLEMENT -> {
                if (passe(av, ap, 0.45) && p != null) {
                    dedouble(w, p, "claque", 1.05 / 1.0, 1.70, 1, 14);
                    dedouble(w, p, "saut", 1.55, 1.70, -1, 17);
                }
                if (passe(av, ap, 2.00) && p != null) {
                    dedouble(w, p, "saut", 1.55, 3.55, 1, 16);
                    dedouble(w, p, "claque", 1.05, 3.40, -1, 13);
                }
                if (passe(av, ap, 1.70)) {
                    juger(a);
                }
            }
            case AILES -> {
                if (passe(av, ap, 1.3)) {
                    son("rugit", trou(ap), 0.62F);
                }
                // two in the fifth phase, four in the sixth, one side after the other
                for (int i = 0; i < 6; i++) {
                    if (passe(av, ap, 2.50 + (durete.ailes > 0 ? 0.36 : 0.60) * i) && debout(ailes) < Cerveau.ailes(deroule.phase()) + durete.ailes) {
                        aile(w, f, i % 2 == 0 ? 1 : -1, i / 2);
                    }
                }
                if (passe(av, ap, 4.85)) {
                    lacher(w);
                }
            }
            case MARTEAU -> marteau(w, av, ap);
            case RAYON -> rayon(w, av, ap, p);
            case ANEANTISSEMENT -> {
                if (passe(av, ap, 0.1)) {
                    son("rugit", position(), 0.7F);
                }
                if (ap > 0.4 && ap < 3.0 && tickCount % 5 == 0) {
                    eclairs(w, 1);
                }
                if (passe(av, ap, 3.0)) {
                    son("fin", position(), 1.0F);
                    Effets.eclats(w, position(), 3);
                    effets.add(new Effets.Effondrement(position(), tickCount, tickCount + 20 * 16));
                    effets.add(new Effets.Onde(position(), 30, 60, 0.8, 0.8, a, tickCount));
                    juger(a);
                }
            }
            default -> {
            }
        }
    }

    /**
     * The hammer that broke his world. The hole gives it to him, he plunges it back into the hole, the hole goes into it: that is the
     * warning. Then he brings it down, and no one in the arena is spared, wherever they stand.
     */
    private void marteau(ServerLevel w, double av, double ap) {
        if (passe(av, ap, 0.42)) {
            son("marteau_naissance", trou(ap), 1.0F);
        }
        if (passe(av, ap, 1.20)) {
            Effets.part(w, Effets.OR, point("main_d", ap), 24, 1.2, 0.1);
        }
        if (passe(av, ap, 1.75)) {
            dire("marteau");
        }
        if (passe(av, ap, 2.24)) {
            son("marteau_monte", position().add(0, 6, 0), 1.0F);
        }
        if (ap > 2.4 && ap < 4.4 && tickCount % 6 == 0) {
            eclairs(w, 1);
        }
        if (passe(av, ap, 4.52)) {
            Vec3 c = Effets.auSol(w, point("marteau", 4.52));
            son("marteau", c, 1.0F);
            Effets.eclats(w, c, 3.2);
            dev.behemothmoon.network.BMNetwork.shake(w, c, ARENE + 24, 2.6F, 34);
            effets.add(new Effets.Raz(c, Math.min(0.95, (MARTEAU[deroule.phase() - 1] + durete.marteau) * FORCE), tickCount));
            // the head stays in the stone: it is the moment to give it back to him
            deroule.ouvre(1, (6.85 - 4.52) / rythme, tickCount);
        }
        for (double x : new double[]{5.78, 6.34}) {
            if (passe(av, ap, x)) {
                Vec3 c = Effets.auSol(w, point("marteau", 4.52));
                Effets.eclats(w, c, 1.1);
                son("bouclier", c, 0.55F);
            }
        }
        if (passe(av, ap, 6.95)) {
            son("portail", position().add(0, 12, 0), 0.7F);
        }
    }

    /** The wave has reached this player: a share of their whole life, whatever they wear and whatever they hold. */
    void marteler(ServerPlayer p, double part, Vec3 centre) {
        if (!presents.contains(p)) {
            return;
        }
        aTouche = true;
        cerveau.touche(Attaque.MARTEAU);
        p.stopUsingItem();
        p.invulnerableTime = 0;
        var type = level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(COUP_DE_MARTEAU);
        float avant = p.getHealth() + p.getAbsorptionAmount();
        p.hurt(new DamageSource(type, this), (float) (p.getMaxHealth() * part));
        note(String.format(java.util.Locale.ROOT, "touche MARTEAU %.0f%%", 100 * part));
        note(String.format(java.util.Locale.ROOT, "marteau : %s %.1f -> %.1f sur %.1f", p.getGameProfile().getName(), avant, p.getHealth() + p.getAbsorptionAmount(), p.getMaxHealth()));
        if (System.getProperty("behemothmoon.skyshots.kharzuul") != null) {
            dev.behemothmoon.BehemothMoon.LOGGER.info("[SkyShots] marteau : {} -> {} sur {}, armure {}", avant, p.getHealth() + p.getAbsorptionAmount(), p.getMaxHealth(), p.getArmorValue());
        }
        Vec3 d = p.position().subtract(centre).multiply(1, 0, 1);
        d = d.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, cap) : d.normalize();
        // it takes life, it does not throw anyone off the edge of the arena
        double recul = 1.7;
        for (double s = 3; s <= 15; s += 3) {
            Vec3 q = p.position().add(d.scale(s));
            if (level().getBlockState(BlockPos.containing(q.x, Effets.sol((ServerLevel) level(), q.x, q.z, p.getY()) - 0.5, q.z)).isAir()) {
                recul = Math.min(recul, 0.10 * (s - 3));
            }
        }
        p.setDeltaMovement(d.x * recul, 0.75, d.z * recul);
        p.hurtMarked = true;
    }

    private void impact(ServerLevel w, Vec3 c, double force) {
        Effets.eclats(w, c, force);
        son("poing", c, 0.75F);
    }

    private void balaye(ServerLevel w, double r, double largeur, double h) {
        balaye(w, r, largeur, h, h > 2 ? -1 : 1);
    }

    /** The wake of his blade. */
    private void balaye(ServerLevel w, double r, double largeur, double h, int sens) {
        Sorts.envoyer(w, position().add(0, 0, 0), Sorts.COUPE, r, largeur, cap, h, sens);
        son("epee", position().add(0, 4, 0), 1.0F);
        Vec3 o = position();
        abattre(w, q -> Math.hypot(q.x - o.x, q.z - o.z) < r - 0.5 && Math.abs(Mth.wrapDegrees(yawTo(q) - cap)) <= largeur / 2 && q.y < o.y + 6);
    }

    /** Where a player will be when what leaves this point reaches it; part: how much of its run he counts on. */
    private Vec3 predire(ServerPlayer p, Vec3 o, double vitesse, double part) {
        Vec3 c = p.position().add(0, p.getBbHeight() * 0.5, 0), v = suivis.get(p.getUUID()).vit.multiply(1, 0, 1);
        double t = 0;
        for (int i = 0; i < 3; i++) {
            t = c.add(v.scale(t)).distanceTo(o) / vitesse / 20;
        }
        return c.add(v.scale(t * part));
    }

    /** A ball of fire from a point to another: it bursts there, or on what it meets. */
    private void jeter(ServerLevel w, Vec3 o, Vec3 but, double vitesse, double mult, double r, Attaque a) {
        Vec3 c = Effets.auSol(w, but), d = c.add(0, 0.4, 0).subtract(o);
        int t = Math.max(2, (int) Math.round(d.length() / vitesse));
        effets.add(new Effets.Marque(c, r, tickCount, tickCount + t));
        effets.add(new Effets.Trait(o, d.scale(1.0 / t), mult, a, true, r, t));
    }

    /** Bolts called at once: n on each player (counting on a part of its run), and others around them. */
    private void volee(ServerLevel w, Attaque a, int n, double devance, int ticks, int autour, double mult) {
        for (ServerPlayer q : presents) {
            Vec3 v = suivis.get(q.getUUID()).vit;
            for (int i = 0; i < n + autour; i++) {
                double an = 6.283 * (i + random.nextDouble() * 0.7) / Math.max(1, autour), loin = i < n ? 0 : 3.6 + 5.5 * random.nextDouble();
                Vec3 c = Effets.auSol(w, q.position().add(v.scale(i < n ? devance : 0)).add(Math.cos(an) * loin, 0, Math.sin(an) * loin));
                effets.add(new Effets.Marque(c, 1.9, tickCount, tickCount + ticks));
                effets.add(new Effets.Chute(c, 2.0, mult, tickCount + ticks + (i < n ? 0 : i % 3), true, a));
            }
        }
    }

    /** The two hands meet, and the air itself strikes: a cone. Also the doubles' blow. */
    void claque(ServerLevel w, Vec3 o, float yaw, Attaque a) {
        Vec3 f = Vec3.directionFromRotation(0, yaw);
        son("claque", o.add(f.scale(4)).add(0, 6, 0), 1.0F);
        Sorts.envoyer(w, o.add(f.scale(4)).add(0, 6, 0), Sorts.CLAQUE, yaw, 1);
        effets.add(new Effets.Souffle(o, yaw, a));
    }

    /** The wave of the clap has just gone from the distance d0 to the distance d1: whoever and whatever it has met. */
    void souffler(ServerLevel w, Vec3 o, Vec3 f, double d0, double d1, double large, Attaque a, java.util.Set<java.util.UUID> pris) {
        abattre(w, q -> {
            Vec3 v = q.subtract(o).multiply(1, 0, 1);
            double l = v.dot(f);
            return l >= d0 - 1 && l < d1 && v.subtract(f.scale(l)).length() < large && q.y < o.y + 9;
        });
        for (ServerPlayer p : presents) {
            Vec3 v = p.position().subtract(o).multiply(1, 0, 1);
            double l = v.dot(f), d = v.length();
            if (!pris.contains(p.getUUID()) && (l >= d0 - 1 && l < d1 && v.subtract(f.scale(l)).length() < large || d0 <= 0 && d < 3) && Math.abs(p.getY() - o.y) < 9 + large * 0.5) {
                pris.add(p.getUUID());
                // (carried off by the air itself: far when one is near, still off one's feet at the end of its run)
                frappe(p, a, Math.max(0.36, 0.95 - 0.02 * d), Math.max(1.35, 2.9 - 0.05 * d), 0.70, o, true);
            }
        }
    }

    private void saisie(ServerLevel w, double av, double ap, Vec3 f) {
        if (passe(av, ap, 1.15)) {
            ServerPlayer q = null;
            for (ServerPlayer x : presents) {
                if (plat(x.position()) < 6.4 && devant(x.position(), 70) && Math.abs(x.getY() - getY()) < 4 && (q == null || plat(x.position()) < plat(q.position()))) {
                    q = x;
                }
            }
            if (q != null) {
                saisi = q.getUUID();
                q.stopRiding();
                q.stopUsingItem();
                frappe(q, Attaque.SAISIE, 0.35, 0, 0, position(), false);
                son("poing", q.position(), 1.5F);
            }
            juger(Attaque.SAISIE);
        }
        if (saisi == null) {
            return;
        }
        ServerPlayer q = null;
        for (ServerPlayer x : presents) {
            q = x.getUUID().equals(saisi) ? x : q;
        }
        if (q == null) {
            saisi = null;
            return;
        }
        if (ap < 2.29) {
            Vec3 m = point("main_g", ap).add(0, -q.getBbHeight() * 0.6, 0);
            q.teleportTo(m.x, m.y, m.z);
            q.setDeltaMovement(Vec3.ZERO);
            q.fallDistance = 0;
        } else {
            // thrown ahead, or to the side where there is ground to land on: never off the island
            float lance = cap;
            for (float c : new float[]{0, 40, -40, 80, -80, 130, -130}) {
                Vec3 d = Vec3.directionFromRotation(0, cap + c);
                Vec3 l = position().add(d.scale(13));
                double y = Effets.sol(w, l.x, l.z, getY());
                if (!w.getBlockState(BlockPos.containing(l.x, y - 0.5, l.z)).isAir()) {
                    lance = cap + c;
                    break;
                }
            }
            Vec3 d = Vec3.directionFromRotation(0, lance);
            q.hurt(damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * FORCE * 0.6 * (1 + deroule.bonus()) * durete.degats));
            q.setDeltaMovement(d.x * 1.9, 0.75, d.z * 1.9);
            q.hurtMarked = true;
            saisi = null;
        }
    }

    /** The door before him, in his own axes: where his right arm goes in, then his left one, and how far ahead of him (anim21/directs.py). */
    private static final double[][] ENTREE = {{-1.45, 8.0}, {1.90, 8.05}};
    private static final double DEVANT = 8.7;

    /**
     * Two straight blows through two doors. What goes into the first one comes out of the other, close to the target and in its sight:
     * his own arm, seen by the clients (Sorts.PASSAGE, GlbCreatureRenderer).
     */
    private void portails(ServerLevel w, double av, double ap, Vec3 f) {
        double[] coup = {1.30, 2.20};
        for (int k = 0; k < 2; k++) {
            if (passe(av, ap, coup[k] - 0.62) && cible() != null) {
                ServerPlayer q = presents.size() > 1 ? presents.get(random.nextInt(presents.size())) : cible();
                Vec3 c = Effets.auSol(w, q.position().add(suivis.get(q.getUUID()).vit.scale(0.35 / rythme)));
                visee = c;
                if (k == 0) {
                    depart = c;
                } else {
                    verrou = c;
                }
                effets.add(new Effets.Marque(c, 3.4, tickCount, dans(coup[k])));
                son("portail", c, k == 0 ? 1.0F : 0.85F);
            }
            Vec3 c = k == 0 ? depart : verrou;
            if (passe(av, ap, coup[k] - 0.58)) {
                Vec3 g = new Vec3(f.z, 0, -f.x), a = position().add(f.scale(DEVANT)).add(g.scale(ENTREE[k][0])).add(0, ENTREE[k][1], 0);
                int t = (int) Math.round(1.02 / rythme * 20);
                Sorts.envoyer(w, a, Sorts.PORTE, f.x, f.y, f.z, 2.8, t);
                // beside the target, between it and him, a little higher than its head: his fist stops where it stands
                Vec3 r = position().subtract(c).multiply(1, 0, 1);
                r = r.lengthSqr() < 1 ? f.scale(-1) : r.normalize();
                Vec3 b = c.add(r.scale(2.40)).add(g.scale(k == 0 ? -2.85 : 2.85)).add(0, 3.3, 0), n = c.add(0, 1.0, 0).subtract(b).normalize();
                Sorts.envoyer(w, b, Sorts.PASSAGE, n.x, n.y, n.z, t, getId(), k + 1, ENTREE[k][0], ENTREE[k][1], DEVANT, 2.8);
            }
            if (passe(av, ap, coup[k])) {
                pris.clear();
                abattre(w, q -> q.distanceTo(c) < 4.2);
                impact(w, c, 1.4);
                rond(c, 3.6, 6, Attaque.PORTAILS, 1.0, 1.1, 0.5);
                if (k == 0) {
                    juger(Attaque.PORTAILS);
                }
            }
        }
    }

    /** Hands joined, then the ray: it follows the target, always a little late. */
    private void rayon(ServerLevel w, double av, double ap, ServerPlayer p) {
        Vec3 o = point("main_d", ap).add(point("main_g", ap)).scale(0.5);
        if (ap < 3.2) {
            if (p != null) {
                rayonX = p.getX();
                rayonZ = p.getZ();
                entityData.set(VISEE, p.position().toVector3f());
            }
            return;
        }
        if (passe(av, ap, 3.2)) {
            son("rayon", o, 1.0F);
            juger(Attaque.RAYON);
        }
        if (ap > 6.2) {
            return;
        }
        if (p != null) {
            double dx = p.getX() - rayonX, dz = p.getZ() - rayonZ, d = Math.hypot(dx, dz), v = Math.min(d, (3.9 + 0.7 * deroule.phase()) / 20);
            if (d > 1e-3) {
                rayonX += dx / d * v;
                rayonZ += dz / d * v;
            }
        }
        Vec3 c = Effets.auSol(w, new Vec3(rayonX, getY(), rayonZ));
        entityData.set(VISEE, c.toVector3f());
        Vec3 d = c.subtract(o);
        double l = d.length();
        abattre(w, q -> q.distanceTo(c) < 3 || q.subtract(o).subtract(d.scale(Mth.clamp(q.subtract(o).dot(d) / (l * l), 0, 1))).length() < 1.8);
        if (tickCount % 4 == 0) {
            for (ServerPlayer q : presents) {
                Vec3 e = q.position().add(0, 1, 0).subtract(o);
                double s = Mth.clamp(e.dot(d) / (l * l), 0, 1);
                if (e.subtract(d.scale(s)).length() < 2.3) {
                    q.invulnerableTime = 0;
                    frappe(q, Attaque.RAYON, 0.26, 0.25, 0.05, c, false);
                }
            }
        }
    }

    /** A double of himself in black stone: it strikes once, at the same instant as in the clip, and goes back to the dark. */
    private void dedouble(ServerLevel w, ServerPlayer p, String clip, double frappe, double quand, int cote, double loin) {
        Ombre o = Ombre.naitre(w, this, Ombre.REFLET);
        if (o == null) {
            return;
        }
        Vec3 d = gauche(p.position()).scale(cote);
        Vec3 q = Effets.auSol(w, p.position().add(d.scale(loin * 0.8)).add(p.position().subtract(position()).multiply(1, 0, 1).normalize().scale(-loin * 0.5)));
        o.moveTo(q.x, q.y, q.z, 0, 0);
        double attente = (quand - temps) / rythme;
        o.reflet(p, clip, frappe / Math.max(0.35, attente), frappe);
        w.addFreshEntity(o);
        Effets.eclats(w, q, 1);
    }

    /** The instant of the blow has passed: who got out of its way, and how. */
    private void juger(Attaque a) {
        if (aTouche) {
            return;
        }
        ServerPlayer p = cible();
        Suivi s = p == null ? null : suivis.get(p.getUUID());
        if (s != null && s.debut != null && verrouA(a) < 90) {
            double l = p.position().subtract(s.debut).dot(gauche(s.debut));
            if (Math.abs(l) > 1.2) {
                cerveau.esquive(l > 0 ? 1 : -1, s.parti < 0 ? 1 : s.parti);
            }
        }
    }

    private void finAttaque(ServerLevel w, Attaque a) {
        action = null;
        setNoGravity(false);
        cerveau.fini(tickCount, deroule.phase(), deroule.ouvert(tickCount), random::nextDouble);
        boucle("garde");
    }

    // ------------------------------------------------------------------ scenes

    private void scene(String nom, double r) {
        scene = nom;
        jouer(nom, r);
        note("scene " + nom);
    }

    private void jouerScene(ServerLevel w) {
        if (scene.equals("absent")) {
            absence(w);
            return;
        }
        if (scene.equals("vol")) {
            voler(w);
            return;
        }
        double av = temps;
        temps += 0.05 * rythme;
        setYRot(cap);
        yBodyRot = cap;
        yHeadRot = cap;
        racine(av, temps);
        Vec3 f = Vec3.directionFromRotation(0, cap);
        switch (scene) {
            case "flechit" -> {
                if (passe(av, temps, 0.02)) {
                    son("rugit", position().add(0, 8, 0), 1.25F);
                }
                if (passe(av, temps, 0.95)) {
                    Vec3 g = position().add(f.z * -2.4, 0, f.x * 2.4);
                    son("poing", g, 0.85F);
                    Effets.eclats(w, Effets.auSol(w, g), 1.2);
                }
                if (temps > 1 && temps < 3.4 && tickCount % 18 == 0) {
                    son("coeur", position().add(0, 6, 0), 0.75F);
                }
                if (deroule.ouvert(tickCount) && tickCount % 2 == 0) {
                    Effets.part(w, Effets.OR, point("coeur", temps), 4, 0.6, 0);
                }
            }
            case "poing_coince", "lien_rompu", "onde_interrompue" -> {
                if (deroule.ouvert(tickCount) && tickCount % 3 == 0) {
                    Effets.part(w, Effets.OR, point("coeur", temps), 5, 0.4, 0);
                    Effets.part(w, ParticleTypes.END_ROD, point("coeur", temps), 1, 0.3, 0.06);
                }
            }
            case "onde_du_coeur" -> {
                if (passe(av, temps, 0.25)) {
                    son("onde", position(), 1.0F);
                    Effets.eclats(w, position(), 2);
                    effets.add(new Effets.Onde(position(), 26, 46, 1.4, 1.3, Attaque.ONDE, tickCount));
                }
            }
            case "coup_dans_le_noir" -> {
                ServerPlayer c0 = cible();
                if (c0 != null && temps < 0.80) {
                    collerA(w, c0, 1.19 - temps, 3.7);
                }
                if (passe(av, temps, 0.80)) {
                    // from here on his fist has its place: where your run takes you
                    effets.add(new Effets.Marque(Effets.auSol(w, position().add(Vec3.directionFromRotation(0, cap).scale(3.7))), 3.4, tickCount, dans(1.19)));
                }
                if (passe(av, temps, 0.85)) {
                    setInvisible(false);
                }
                if (passe(av, temps, 1.19)) {
                    Vec3 c = Effets.auSol(w, position().add(Vec3.directionFromRotation(0, cap).scale(3.7)));
                    Effets.eclats(w, c, 1.3);
                    son("poing", c, 0.9F);
                    abattre(w, q -> q.distanceTo(c) < 4.5);
                    if (rond(c, 3.6, 4, Attaque.NUIT, 1.3, 1.5, 0.5)) {
                        note("nuit reussie");
                    }
                    for (ServerPlayer p : presents) {
                        p.removeEffect(MobEffects.DARKNESS);
                        p.removeEffect(MobEffects.BLINDNESS);
                    }
                }
            }
            case "eveil_1", "eveil_2" -> eveil(w, av);
            case "atterrit" -> atterrir(w, av);
            case "chute" -> chute(w, av);
            case "renaissance" -> {
                // the sky falls on him, stone after stone: that is what he is made of now
                if (temps < 6.3 && tickCount % (temps < 3 ? 5 : 3) == 0) {
                    son("meteore", position().add(0, 4 + temps * 1.6, 0), 0.75F + random.nextFloat() * 0.6F);
                }
                if (tickCount % (temps < 3 ? 6 : 3) == 0) {
                    eclairs(w, 1);
                }
                if (tickCount % 22 == 0) {
                    son("coeur", position().add(0, 6, 0), 0.8F);
                }
                if (passe(av, temps, 0.6) || passe(av, temps, 3.0)) {
                    repousser(w, 13, 1.1);
                }
                for (int i = 0; i < 3; i++) {
                    if (passe(av, temps, 1.6 + 1.9 * i)) {
                        colonnes(w, 10 + 2 * i, 13 + 6.0 * i, 9 + 2 * i, 0);
                        son("souffle", position(), 0.7F);
                    }
                }
            }
            case "renaissance_fin" -> {
                setHealth(Math.max(getHealth(), (float) (getMaxHealth() * Math.min(1, temps / (duree * 0.75)))));
                if (passe(av, temps, 1.45)) {
                    son("fin", position(), 1.1F);
                    son("rugit", position(), 0.6F);
                    Sorts.envoyer(w, position().add(0, 10, 0), Sorts.ECLAT, 2.2);
                    dev.behemothmoon.network.BMNetwork.shake(w, position(), ARENE + 24, 2.2F, 40);
                    repousser(w, 20, 1.6);
                    colonnes(w, 16, 17, 13, 0);
                    eclairs(w, 14);
                }
                if (passe(av, temps, 2.2)) {
                    dire("dieu");
                }
                if (passe(av, temps, 5.3)) {
                    Effets.eclats(w, position(), 2);
                    effets.add(new Effets.Onde(position(), 22, 18, 0.4, 1.4, Attaque.SAUT, tickCount));
                    son("poing", position(), 0.7F);
                }
            }
            default -> {
            }
        }
        if (temps >= duree) {
            finScene(w);
        }
    }

    /** Bolts that only show his wrath: never on anyone. */
    private void eclairs(ServerLevel w, int n) {
        for (int k = 0; k < n; k++) {
            for (int essai = 0; essai < 5; essai++) {
                double an = random.nextDouble() * 6.283, r = 6 + 26 * Math.sqrt(random.nextDouble());
                Vec3 c = position().add(Math.cos(an) * r, 0, Math.sin(an) * r);
                if (presents.stream().noneMatch(p -> Math.hypot(p.getX() - c.x, p.getZ() - c.z) < 4)) {
                    effets.add(new Effets.Chute(Effets.auSol(w, c), 0.1, 0, tickCount + 1 + 2 * k, true, Attaque.FOUDRE));
                    break;
                }
            }
        }
    }

    /** A ring of columns of fire around him. mult 0: to be seen, not felt. */
    private void colonnes(ServerLevel w, int n, double r, double haut, double mult) {
        double a0 = random.nextDouble() * 6.283;
        for (int i = 0; i < n; i++) {
            Vec3 c = position().add(Math.cos(a0 + 6.283 * i / n) * r, 0, Math.sin(a0 + 6.283 * i / n) * r);
            if (mult <= 0 && presents.stream().anyMatch(p -> Math.hypot(p.getX() - c.x, p.getZ() - c.z) < 3.2 || Math.abs(Mth.wrapDegrees(yawTo(p.position()) - yawTo(c))) < 20 && plat(p.position()) > r)) {
                continue; // (nothing between you and him: it is him you must see)
            }
            effets.add(new Effets.Colonne(Effets.auSol(w, c), 1.7, haut, mult, mult > 0 ? 16 : 5 + i % 4, 34, Attaque.ONDE));
        }
    }

    /** His breath pushes everyone away; it hurts nobody, and drops nobody off the arena. */
    private void repousser(ServerLevel w, double r, double force) {
        abattre(w, q -> Math.hypot(q.x - getX(), q.z - getZ()) < r);
        for (ServerPlayer p : presents) {
            Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
            double l = d.length();
            if (l > r || Math.abs(p.getY() - getY()) > 12) {
                continue;
            }
            d = l < 0.1 ? Vec3.directionFromRotation(0, getYRot()) : d.scale(1 / l);
            double f = force * (0.5 + 0.7 * (1 - l / r));
            for (double q = 2; q <= 8; q += 2) {
                Vec3 z = p.position().add(d.scale(q));
                if (w.getBlockState(BlockPos.containing(z.x, Effets.sol(w, z.x, z.z, p.getY()) - 0.5, z.z)).isAir()) {
                    f = Math.min(f, 0.08 * (q - 2));
                }
            }
            p.setDeltaMovement(d.x * f, 0.30, d.z * f);
            p.hurtMarked = true;
        }
    }

    /** The change of phase: he gathers all the fire there is around him, and it bursts out of him. Nothing reaches him then. */
    private void eveil(ServerLevel w, double av) {
        boolean roi = deroule.vie() == 1, un = scene.equals("eveil_1");
        double g = roi ? 1 : 1.9, eclat = un ? roi ? 3.10 : 3.30 : roi ? 3.05 : 3.25, second = un ? roi ? 4.20 : 4.35 : 4.15, choc = un ? 99 : roi ? 5.24 : 5.56;
        Vec3 coeur = position().add(0, 5.2 * g, 0);
        if (passe(av, temps, 0.12)) {
            son("charge", coeur, 0.75F);
            repousser(w, 7 * g, 0.9);
        }
        if (temps < eclat && tickCount % Math.max(5, 17 - (int) (temps * 4)) == 0) {
            son("coeur", coeur, 0.8F + (float) (0.2 * temps));
        }
        if (temps > 0.7 && temps < duree - 1.2 && tickCount % (temps < eclat ? 7 : 4) == 0) {
            eclairs(w, roi && un ? 1 : 2);
        }
        if (passe(av, temps, eclat - 0.35)) {
            son("rugit", coeur, roi ? 0.90F : 0.70F);
        }
        if (passe(av, temps, eclat) || passe(av, temps, second)) {
            boolean grand = temps < second - 0.2;
            son(grand ? "phase" : "souffle", coeur, 1.0F);
            Sorts.envoyer(w, coeur, Sorts.ECLAT, g * (grand ? 1.0 : 1.25));
            Sorts.envoyer(w, Effets.auSol(w, position()), Sorts.ONDE, 26, 30 + 8 * g, 1.6);
            dev.behemothmoon.network.BMNetwork.shake(w, position(), ARENE + 24, roi ? 1.5F : 2.0F, 26);
            repousser(w, 11 * g, 1.3);
            colonnes(w, grand ? 9 : 14, (grand ? 8 : 15) * (roi ? 1 : 1.35), (grand ? 7 : 10) * (roi ? 1 : 1.3), 0);
            eclairs(w, 5);
        }
        if (!un && passe(av, temps, choc - 1.1)) {
            effets.add(new Effets.Marque(Effets.auSol(w, position().add(Vec3.directionFromRotation(0, cap).scale(2.6 * g))), 5.5 * g, tickCount, dans(choc)));
        }
        if (passe(av, temps, choc)) {
            Vec3 c = Effets.auSol(w, point("main_d", choc));
            impact(w, c, 2.2 * g);
            son("fin", c, 1.05F);
            dev.behemothmoon.network.BMNetwork.shake(w, position(), ARENE + 24, 2.4F, 30);
            pris.clear();
            rond(c, 5.5 * g, 6, Attaque.ONDE, 0.7, 1.5, 0.6);
            effets.add(new Effets.Onde(c, 22, 30, 0.45, 1.0, Attaque.ONDE, tickCount).sans(pris));
            colonnes(w, 12, 13 * g, 9 * (roi ? 1 : 1.3), 0);
            eclairs(w, 6);
        }
    }

    // ------------------------------------------------------------------ in the air: out of reach, and the sky is his weapon

    /** One flight. */
    private static final class Vol {
        double t, repos = 1.4, sol, angle;
        Vec3 centre = Vec3.ZERO, but;
        int suivant, jets, petits, tapis;
        String geste = "", suite = "";
        double seconde;
        int pose = -1;
    }

    /** How high his feet are above the arena; how long he stays at least, and at most (seconds). */
    private static final double HAUT = 15, VOL_MIN = 13, VOL_MAX = 36;
    private static final String[][] VOLS = {
            {"lances", "pluie", "colonnes", "foudre", "lances", "balaie"},
            {"pluie", "balaie", "anneaux", "lances", "foudre", "colonnes"},
            {"balaie", "pluie", "foudre", "anneaux", "lances", "colonnes", "balaie", "pluie"}};

    private boolean enVol() {
        return vol != null && (scene.equals("envol") || scene.equals("vol") || scene.equals("atterrit") && temps < 0.44);
    }

    private void decoller(ServerLevel w) {
        action = null;
        saisi = null;
        vol = new Vol();
        vol.sol = Effets.sol(w, getX(), getZ(), getY());
        vol.centre = new Vec3(getX(), vol.sol, getZ());
        ServerPlayer p = cible();
        if (p != null) {
            // over the middle of the fight, not over the void
            Vec3 m = position().lerp(p.position(), 0.5);
            vol.centre = new Vec3(m.x, vol.sol, m.z);
        }
        vol.suivant = 0;
        scene("envol", 1);
        dire("vol");
        note("il s'envole");
    }

    /** From the take-off to the moment he comes down. */
    private void voler(ServerLevel w) {
        Vol v = vol;
        v.t += 0.05;
        ServerPlayer p = cible();
        if (v.pose < 0) {
            v.angle += 0.008;
            // before your eyes, not above your head: he glides round the arena and keeps his distance
            Vec3 q = v.centre.add(Math.cos(v.angle) * 8, 0, Math.sin(v.angle) * 8);
            if (p != null) {
                Vec3 d = position().subtract(p.position()).multiply(1, 0, 1);
                d = d.length() < 1 ? Vec3.directionFromRotation(0, p.getYRot()) : d.normalize();
                q = p.position().add(d.yRot(0.10F).scale(27));
                Vec3 e = q.subtract(v.centre).multiply(1, 0, 1);
                q = e.length() > 34 ? v.centre.add(e.normalize().scale(34)) : q;
            }
            monter(v.sol + HAUT + 0.9 * Math.sin(v.t * 1.3), q.x, q.z, 0.022);
        }
        boolean fige = v.geste.equals("vol_balaie") && v.seconde > 0.9;
        if (p != null && !fige) {
            faceYaw(yawTo(p.position()), 5);
            cap = getYRot();
        }
        setYRot(cap);
        yBodyRot = cap;
        yHeadRot = cap;
        if (passe(v.t - 0.05, v.t, 0.5) && debout(ailes) < 2) {
            morts.clear();
            releves = 0;
            v.petits = lever(w, new String[]{"molosse_de_garde_de_korvath", "legionnaire_de_ligne", "molosse_de_garde_de_korvath"}, (int) Math.round((3 + deroule.phase() + 2 * (presents.size() - 1)) * durete.foule), 0.30, 9, morts);
            son("releve", position().add(0, -10, 0), 1.0F);
            note("petits monstres " + v.petits);
        }
        if (!v.geste.isEmpty()) {
            double av = v.seconde;
            v.seconde += 0.05 * rythme;
            geste(w, v, av, v.seconde, p);
            if (v.seconde >= species().duration(PRE + v.geste)) {
                if (v.geste.equals("vol_jette") && ++v.jets < 2 + deroule.phase()) {
                    v.seconde = 0;
                    play(PRE + "vol_jette", false);
                    return;
                }
                v.geste = "";
                v.repos = v.t + (deroule.phase() == 3 ? 0.25 : 0.55);
                entityData.set(RYTHME, 1.0F);
                boucle("vol");
            }
            return;
        }
        if (v.pose >= 0) {
            // he hangs over the place he has chosen, then falls on it
            monter(v.sol + HAUT, v.but.x, v.but.z, 0.20);
            if (tickCount >= v.pose) {
                scene("atterrit", 1);
                depart = position();
                son("elan", position(), 0.6F);
            }
            return;
        }
        boolean fini = v.t > VOL_MAX || v.t > VOL_MIN && debout(morts) == 0;
        if (fini) {
            Vec3 c = p == null ? v.centre : p.position().add(suivis.get(p.getUUID()).vit.scale(0.3));
            c = Effets.auSol(w, new Vec3(c.x, v.sol, c.z));
            float[] m = species().fxAt(PRE + "atterrit@main_d", 0.46F);
            float y = p == null ? getYRot() : yawTo(p.position());
            cap = y;
            setYRot(y);
            // (his fist falls on you, not his feet)
            double rr = Math.toRadians(y), co = Math.cos(rr), si = Math.sin(rr);
            v.but = m == null ? c : new Vec3(c.x - (m[0] * co - m[2] * si), c.y, c.z - (m[0] * si + m[2] * co));
            if (w.getBlockState(BlockPos.containing(v.but.x, Effets.sol(w, v.but.x, v.but.z, v.sol) - 0.5, v.but.z)).isAir()) {
                v.but = v.centre;
            }
            v.pose = tickCount + 15;
            effets.add(new Effets.Marque(c, 6, tickCount, tickCount + 15 + 9));
            son("charge", position(), 0.8F);
            rappeler(w, morts);
            return;
        }
        if (v.t > v.repos && v.t > 1.6 && p != null) {
            String[] l = VOLS[deroule.phase() - 1];
            v.suite = l[v.suivant++ % l.length];
            v.geste = v.suite.equals("lances") ? "vol_jette" : v.suite.equals("balaie") ? "vol_balaie" : "vol_leve";
            v.seconde = 0;
            v.jets = 0;
            rythme = 1 + 0.12 * (deroule.phase() - 1);
            entityData.set(RYTHME, (float) rythme);
            play(PRE + v.geste, false);
            son("charge", position().add(0, 8, 0), 1.1F);
            note("vol " + v.suite);
        }
    }

    private void monter(double y, double x, double z, double k) {
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        double dy = Mth.clamp((y - getY()) * 0.09, -1.2, 1.2);
        setPos(getX() + (x - getX()) * k, getY() + dy, getZ() + (z - getZ()) * k);
    }

    /** What falls from him while he hangs there; everything is told on the ground before it strikes. */
    private void geste(ServerLevel w, Vol v, double av, double ap, ServerPlayer p) {
        Vec3 ici = p == null ? v.centre : p.position();
        switch (v.suite) {
            case "lances" -> {
                if (passe(av, ap, 0.54) && p != null) {
                    Vec3 o = point("main_d", v.seconde), f = ici.subtract(position()).multiply(1, 0, 1).normalize(), g = new Vec3(f.z, 0, -f.x);
                    int cote = deroule.phase() >= 3 ? 2 : 1;
                    for (int k = -cote; k <= cote; k++) {
                        ServerPlayer q = presents.get((v.jets + presents.size()) % presents.size());
                        jeter(w, o, predire(q, o, 1.35, v.jets % 2 == 0 ? 0.9 : 0.4).add(g.scale(k * 5.4)), 1.35, 0.6, 2.8, Attaque.ENVOL);
                    }
                    son("souffle", o, 0.8F);
                }
            }
            case "pluie" -> {
                if (passe(av, ap, 1.17)) {
                    // rows of stones that march across the arena; one gap in each, never far from the last
                    double an = random.nextDouble() * 6.283, x = Math.cos(an), z = Math.sin(an);
                    int trou = random.nextInt(5) - 2;
                    for (int i = 0; i < 8; i++) {
                        trou = Mth.clamp(trou + random.nextInt(3) - 1, -3, 3);
                        for (int j = -5; j <= 5; j++) {
                            if (j == trou) {
                                continue;
                            }
                            double a = (i - 3.0) * 4.8, b = j * 4.8;
                            Vec3 c = Effets.auSol(w, new Vec3(ici.x + x * a - z * b, v.sol, ici.z + z * a + x * b));
                            if (Math.abs(c.y - v.sol) < 8 && Math.hypot(c.x - v.centre.x, c.z - v.centre.z) < 46) {
                                effets.add(new Effets.Chute(c, 2.5, 0.65, tickCount + 24 + 9 * i, false, Attaque.ENVOL));
                            }
                        }
                    }
                    son("rugit", position(), 0.9F);
                }
            }
            case "colonnes" -> {
                if (passe(av, ap, 1.17)) {
                    // fire that runs after you
                    int n = 13 + 3 * deroule.phase();
                    for (int i = 0; i < n; i++) {
                        int k = i;
                        effets.add(Effets.alors(tickCount + 5 * i, () -> {
                            for (ServerPlayer q : presents) {
                                Vec3 c = q.position().add(suivis.get(q.getUUID()).vit.scale(k % 3 == 0 ? 0.45 : 0));
                                effets.add(new Effets.Colonne(Effets.auSol(w, c), 1.9, 8, 0.55, 15, 26, Attaque.ENVOL));
                            }
                        }));
                    }
                }
            }
            case "foudre" -> {
                if (passe(av, ap, 1.17)) {
                    for (int i = 0; i < 6; i++) {
                        int k = i;
                        effets.add(Effets.alors(tickCount + 8 * i, () -> volee(w, Attaque.ENVOL, 1, k % 2 == 0 ? 0.5 : 0, 15, 5, 0.5)));
                    }
                }
            }
            case "anneaux" -> {
                if (passe(av, ap, 1.17)) {
                    Vec3 c = Effets.auSol(w, new Vec3(getX(), v.sol, getZ()));
                    impact(w, c, 1.4);
                    for (int i = 0; i < 2 + deroule.phase(); i++) {
                        effets.add(Effets.alors(tickCount + 17 * i, () -> {
                            effets.add(new Effets.Onde(c, 17, 40, 0.55, 0.9, Attaque.ENVOL, tickCount));
                            son("onde", c, 1.1F);
                        }));
                    }
                }
            }
            case "balaie" -> {
                Vec3 g = gauche(ici);
                if (passe(av, ap, 0.10)) {
                    // from his left to his right, through the place where you stand
                    v.but = Effets.auSol(w, new Vec3(ici.x, v.sol, ici.z)).add(g.scale(17));
                    verrou = g.scale(-1);
                    effets.add(new Effets.Veine(v.but, verrou, 34 / 1.28 * rythme, 34, 1.7, 0.9, tickCount + Math.max(1, (int) Math.round((1.12 - ap) / rythme * 20)), 46, Attaque.ENVOL));
                }
                if (ap > 0.10 && v.but != null) {
                    entityData.set(VISEE, v.but.add(verrou.scale(34 * Mth.clamp((ap - 1.12) / 1.28, 0, 1))).toVector3f());
                }
                if (passe(av, ap, 1.12)) {
                    son("rayon", position().add(0, 8, 0), 1.2F);
                }
            }
            default -> {
            }
        }
    }

    /** He falls on you, and his heart stays bare: it is your turn. */
    private void atterrir(ServerLevel w, double av) {
        Vol v = vol;
        if (v == null) {
            return;
        }
        if (temps < 0.46) {
            double u = Math.min(1, temps / 0.44);
            double y = Effets.sol(w, v.but.x, v.but.z, v.sol);
            setNoGravity(true);
            setPos(Mth.lerp(u, depart.x, v.but.x), Mth.lerp(u * u, depart.y, y), Mth.lerp(u, depart.z, v.but.z));
        }
        if (passe(av, temps, 0.44)) {
            setPos(v.but.x, Effets.sol(w, v.but.x, v.but.z, v.sol), v.but.z);
            setNoGravity(false);
            Vec3 c = Effets.auSol(w, point("main_d", 0.46));
            impact(w, c, 3.2);
            son("fin", c, 1.15F);
            dev.behemothmoon.network.BMNetwork.shake(w, c, ARENE + 24, 2.3F, 30);
            pris.clear();
            rond(c, 6, 6, Attaque.ENVOL, 1.3, 1.6, 0.7);
            effets.add(new Effets.Onde(c, 24, 22, 0.55, 1.0, Attaque.ENVOL, tickCount).sans(pris));
            colonnes(w, 10, 11, 9, 0);
            deroule.ouvre(1, 5.0 * durete.coeur, tickCount);
            montrerBrides();
            son("bride", c, 0.9F);
            dire("vol_fini");
            note("il se pose, coeur ouvert 5 s");
            vol = null;
        }
    }

    /** Stuck to this player's back while the night lasts, wherever it runs; loin: blocks between them, t: seconds before the blow. */
    private void collerA(ServerLevel w, ServerPlayer p, double t, double loin) {
        Vec3 v = suivis.get(p.getUUID()).vit.multiply(1, 0, 1), d = v.length() > 1.5 ? v.normalize() : Vec3.directionFromRotation(0, p.getYRot());
        Vec3 but = p.position().add(v.scale(t));
        for (int i = 0; i < 8; i++) {
            Vec3 q = but.subtract(d.yRot((float) (i * 0.785 * (i % 2 == 0 ? 1 : -1))).scale(loin));
            double y = Effets.sol(w, q.x, q.z, p.getY());
            if (Math.abs(y - p.getY()) < 5 && !w.getBlockState(BlockPos.containing(q.x, y - 0.5, q.z)).isAir()) {
                teleportTo(q.x, y, q.z);
                break;
            }
        }
        faceYaw(yawTo(but), 360);
        cap = getYRot();
    }

    private void finScene(ServerLevel w) {
        String s = scene;
        scene = "";
        if (s.equals("envol")) {
            scene = "vol";
            entityData.set(RYTHME, 1.0F);
            boucle("vol");
            return;
        }
        setNoGravity(false);
        switch (s) {
            case "atterrit" -> {
                vol = null;
                cerveau.fini(tickCount, deroule.phase(), true, random::nextDouble);
                boucle("garde");
            }
            case "chute" -> {
                setVariant(1);
                scene("renaissance", 1);
                setNoGravity(true);
            }
            case "renaissance" -> {
                setVariant(2);
                float moitie = getHealth();
                applySpeciesAttributes();
                setHealth(moitie);
                deroule.renait();
                montrerBrides();
                scene("renaissance_fin", 1);
            }
            case "renaissance_fin" -> {
                setHealth(getMaxHealth());
                cerveau.oublier();
                cerveau.souffle(tickCount, 1.2);
                boucle("garde");
                dire("fils");
            }
            default -> {
                deroule.referme();
                setInvisible(false);
                cerveau.fini(tickCount, deroule.phase(), false, random::nextDouble);
                boucle("garde");
            }
        }
    }

    /** The end of a phase: what he was doing stops, and the next one begins with a roar. */
    private void passage(ServerLevel w) {
        action = null;
        saisi = null;
        setNoGravity(false);
        setInvisible(false);
        deroule.referme();
        if (!deroule.avance()) {
            if (deroule.vie() == 1) {
                congedier();
                effets.clear();
                scene("chute", 1);
                note("fin de la premiere vie");
            }
            return;
        }
        int p = deroule.phase();
        note("vie " + deroule.vie() + " phase " + p);
        cerveau.souffle(tickCount, 0.4);
        if (deroule.vie() == 1) {
            if (p == 3) {
                rappeler(w, morts);
                releves = 0;
            }
            dire(p == 2 ? "phase_2" : "phase_3");
            scene(p == 2 ? "eveil_1" : "eveil_2", 1);
        } else {
            dire(p == 2 ? "phase_5" : "phase_6");
            scene(p == 2 ? "eveil_1" : "eveil_2", 1);
        }
    }

    private void chute(ServerLevel w, double av) {
        if (passe(av, temps, 1.75) || passe(av, temps, 2.65)) {
            son("poing", position(), 0.9F);
            Effets.eclats(w, position().add(Vec3.directionFromRotation(0, cap).scale(1.5)), 0.8);
        }
        if (temps > 3.4 && temps < 8 && tickCount % 24 == 0) {
            son("coeur", position().add(0, 3, 0), 0.7F);
        }
        if (passe(av, temps, 6.0)) {
            // it opens above him, and the sky turns
            son("nuit", position().add(0, 12, 0), 0.8F);
            repousser(w, 12, 1.0);
        }
        if (temps > 6.3 && tickCount % (temps < 9 ? 9 : 5) == 0) {
            eclairs(w, 1);
        }
        if (passe(av, temps, 8.4) || passe(av, temps, 11.0)) {
            son("phase", position(), 1.1F);
            Sorts.envoyer(w, position().add(0, 4, 0), Sorts.ECLAT, 0.8);
            dev.behemothmoon.network.BMNetwork.shake(w, position(), ARENE + 24, 1.6F, 26);
            repousser(w, 12, 1.1);
            colonnes(w, 9, 9, 7, 0);
            eclairs(w, 5);
        }
        if (temps > 8.4 && tickCount % 6 == 0) {
            son("meteore", position().add(0, 3, 0), 0.9F + random.nextFloat() * 0.6F);
        }
        if (passe(av, temps, 9.4)) {
            dire("frere");
        }
    }

    /** The night: he is nowhere. Then his heart beats behind you. */
    private void absence(ServerLevel w) {
        ServerPlayer p = cible();
        int reste = absentJusqua - tickCount;
        if (p != null && reste <= 12) {
            // he is behind you, and he stays there, whether you run or not
            collerA(w, p, 0.15, 4.6);
        }
        if (p != null && reste == 12) {
            son("coeur", position().add(0, 3, 0), 1.2F);
        } else if (reste == 4) {
            son("coeur", position().add(0, 3, 0), 1.35F);
        }
        if (reste <= 0) {
            scene("coup_dans_le_noir", 1 + 0.5 * deroule.bonus());
            course = 0.01;
        }
    }

    // ------------------------------------------------------------------ his heart

    private boolean garde() {
        return debout(ombres) > 0;
    }

    /** The fist that struck only stone. The heart opens, unless the shadows still stand before it. */
    private void coince(ServerLevel w) {
        if (garde()) {
            return;
        }
        ouvrir(w, "poing_coince", 1, 2.7, "blessure");
    }

    private void ouvrir(ServerLevel w, String clip, int bride, double secondes, String parole) {
        action = null;
        double d = deroule.ouvre(bride, secondes * durete.coeur, tickCount);
        montrerBrides();
        scene(clip, 1);
        // a heart opened for less closes sooner: he gets up faster too
        rythme = secondes / d;
        entityData.set(RYTHME, (float) rythme);
        son("bride", point("coeur", 0), 1.0F);
        Effets.part(w, ParticleTypes.FLASH, point("coeur", 0), 1, 0, 0);
        dire(parole);
        note("coeur ouvert " + bride + " " + d + " s");
    }

    private void montrerBrides() {
        for (int k = 0; k < 3; k++) {
            setState(1 << k, (deroule.brides() & (1 << k)) != 0);
        }
    }

    // ------------------------------------------------------------------ the dead, the shadows

    private int debout(List<UUID> l) {
        if (!(level() instanceof ServerLevel w)) {
            return 0;
        }
        int n = 0;
        for (UUID u : l) {
            n += w.getEntity(u) instanceof LivingEntity e && e.isAlive() ? 1 : 0;
        }
        return n;
    }

    private void relever(ServerLevel w) {
        morts.clear();
        ServerPlayer p = cible();
        Vec3 c = p == null ? position() : position().lerp(p.position(), 0.5);
        releves = lever(w, new String[]{"legionnaire_de_ligne", "briseur_ecarlate", "legionnaire_de_ligne", "legionnaire_de_ligne", "briseur_ecarlate"}, Math.min(20, (int) Math.round(Deroule.morts(presents.size()) * durete.foule)), 0.6, 6.5, morts);
        son("releve", c, 1.0F);
        note("morts releves " + releves);
    }

    /** What stands up out of the ground, round the middle of the fight. */
    private int lever(ServerLevel w, String[] ids, int n, double part, double rayon, List<UUID> dans) {
        ServerPlayer p = cible();
        Vec3 c = p == null ? position() : position().lerp(p.position(), 0.5);
        double bas = vol != null ? vol.sol : getY();
        for (int i = 0; i < n; i++) {
            var type = ModCreatures.TYPES.get(ids[i % ids.length]);
            BehemoonCreature m = type == null || !type.isPresent() ? null : type.get().create(w);
            if (m == null) {
                continue;
            }
            for (int k = 0; k < 24; k++) {
                double an = 6.283 * (i + 0.37 * k) / n, r = rayon + (i % 2) * 2 + k * 0.4;
                double x = c.x + Math.cos(an) * r, z = c.z + Math.sin(an) * r, y = Effets.sol(w, x, z, bas);
                m.moveTo(x, y, z, 0, 0);
                boolean collee = presents.stream().anyMatch(q -> q.distanceToSqr(x, y, z) < 16);
                if (collee || w.getBlockState(BlockPos.containing(x, y - 0.5, z)).isAir() || !w.noCollision(m)) {
                    continue;
                }
                m.finalizeSpawn(w, w.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
                var vie = m.getAttribute(Attributes.MAX_HEALTH);
                if (vie != null) {
                    vie.setBaseValue(vie.getBaseValue() * part);
                }
                m.setHealth(m.getMaxHealth());
                m.setPersistenceRequired();
                m.setState(CENDRE, true);
                m.getPersistentData().putUUID(LIEN, getUUID());
                m.home = m.blockPosition();
                if (w.addFreshEntity(m)) {
                    if (!presents.isEmpty()) {
                        m.setTarget(presents.get(i % presents.size()));
                    }
                    dans.add(m.getUUID());
                    Sorts.envoyer(w, m.position(), Sorts.COLONNE, 1.1, 4.5, 0, 16);
                }
                break;
            }
        }
        return dans.size();
    }

    /** Each of the dead that stands gives a little back to his heart; when the last one falls, the link tears it open. */
    private void lien(ServerLevel w) {
        if (releves == 0) {
            return;
        }
        int n = debout(morts);
        if (n > 0) {
            if (tickCount % 20 == 0) {
                double plafond = getMaxHealth() * (deroule.phase() >= 2 ? Deroule.SEUILS[deroule.phase() - 2] : 1);
                if (getHealth() < plafond) {
                    setHealth((float) Math.min(plafond, getHealth() + getMaxHealth() * Deroule.lien(n, releves)));
                }
            }
            if (tickCount % 10 == 0) {
                List<Double> l = new ArrayList<>(List.of((double) getId()));
                for (UUID u : morts) {
                    if (w.getEntity(u) instanceof LivingEntity e && e.isAlive()) {
                        l.add((double) e.getId());
                    }
                }
                Sorts.envoyer(w, position(), Sorts.LIENS, l.stream().mapToDouble(x -> x).toArray());
            }
        } else if (scene.isEmpty() && (action == null || !fixe)) {
            releves = 0;
            morts.clear();
            if (deroule.vie() == 1) {
                ouvrir(w, "lien_rompu", 2, 3.6, "lien_rompu");
            }
        }
    }

    private void appelerOmbres(ServerLevel w) {
        ombres.clear();
        ServerPlayer p = cible();
        for (int role : new int[]{Ombre.KORVATH, Ombre.YSMERA}) {
            Ombre o = Ombre.naitre(w, this, role);
            if (o == null) {
                continue;
            }
            Vec3 g = gauche(p == null ? position().add(1, 0, 0) : p.position());
            Vec3 q = Effets.auSol(w, position().add(g.scale(role == Ombre.KORVATH ? 6 : -6)));
            o.moveTo(q.x, q.y, q.z, cap, 0);
            o.setTarget(p);
            if (w.addFreshEntity(o)) {
                ombres.add(o.getUUID());
                Effets.eclats(w, q, 1.2);
            }
        }
        ombresNombre = ombres.size();
        ombresFin = tickCount + 1200;
        son("releve", position(), 0.8F);
        note("ombres " + ombresNombre);
    }

    /** Both must fall before his heart can be reached. After a minute they crumble by themselves, and he takes a little back. */
    private void suivreOmbres(ServerLevel w) {
        if (ombres.isEmpty()) {
            return;
        }
        int n = debout(ombres);
        if (n > 0 && tickCount >= ombresFin) {
            rappeler(w, ombres);
            double plafond = getMaxHealth() * (deroule.vie() == 1 ? Deroule.SEUILS[1] : 1);
            setHealth((float) Math.min(plafond, getHealth() + getMaxHealth() * 0.03 * n));
            note("ombres effritees " + n);
            n = 0;
        } else if (n == 0) {
            note("ombres vaincues");
        }
        if (n == 0) {
            ombres.clear();
            return;
        }
    }

    // ------------------------------------------------------------------ the wyverns of ash

    /** The middle of the hole above his head, as the players see it. */
    private Vec3 trou(double t) {
        double r = entityData.get(TROU) / 10.0;
        return clip().equals(PRE + "marteau") ? position().add(0, POUR_LE_MARTEAU, 0) : point("tete", t).add(0, AU_DESSUS + r, 0);
    }

    /** One comes out of the hole, to his left (1) or to his right (-1): a Drake de Vesh that had died long ago. */
    private void aile(ServerLevel w, Vec3 f, int cote, int rang) {
        Vec3 h = trou(temps), g = new Vec3(f.z, 0, -f.x).scale(cote);
        Vec3 out = f.scale(rang == 0 ? 0.75 : 0.15).add(g.scale(0.70)).add(0, rang == 0 ? 0.42 : 0.70, 0).normalize();
        fr.behemoon.syrkha.Syrkha s = fr.behemoon.syrkha.Syrkha.raise(w, getUUID(), position(), h, out, cote, rang, presents.isEmpty() ? null : presents.get(ailes.size() % presents.size()));
        if (s == null) {
            return;
        }
        s.getPersistentData().putUUID(LIEN, getUUID());
        if (w.addFreshEntity(s)) {
            ailes.add(s.getUUID());
            note("aile " + ailes.size() + " " + Math.round(s.getHealth()) + "/" + Math.round(s.getMaxHealth()) + " pv");
        }
        son("portail", h, 0.62F);
        son("releve", h, 0.7F);
        var cri = fr.behemoon.syrkha.SyrkhaModule.SOUNDS.get("cry");
        w.playSound(null, h.x, h.y, h.z, cri.get(), SoundSource.HOSTILE, 5.0F, cote > 0 ? 0.72F : 0.64F);
        Sorts.envoyer(w, h.add(out.scale(entityData.get(TROU) / 10.0)), Sorts.ECLAT, 0.7);
        Effets.part(w, Effets.CENDRE, h.add(out.scale(entityData.get(TROU) / 10.0)), 40, 2.6, 0.1);
    }

    /** He points at someone: they go. */
    private void lacher(ServerLevel w) {
        int i = 0;
        for (UUID u : ailes) {
            if (w.getEntity(u) instanceof fr.behemoon.syrkha.Syrkha s && s.isAlive()) {
                s.loose(presents.isEmpty() ? null : presents.size() == 1 || cible() == null ? presents.get(i++ % presents.size()) : i++ == 0 ? cible() : presents.get(random.nextInt(presents.size())));
            }
        }
        dire("brulez");
        note("ailes lachees " + i);
    }

    /** All of them down: their ash falls back on him, and his heart stays bare for four seconds. */
    private void suivreAiles(ServerLevel w) {
        if (ailes.isEmpty() || action == Attaque.AILES || debout(ailes) > 0) {
            return;
        }
        if (enLAir() || !scene.isEmpty() || deroule.vie() != 2) {
            return;
        }
        ailes.clear();
        // what he was doing stops: he goes down on one knee, his hand on his heart
        action = null;
        setNoGravity(false);
        scene("flechit", 1);
        deroule.ouvre(3, 4.0 * durete.coeur, tickCount);
        Vec3 c = position().add(0, getBbHeight() * 0.68, 0);
        Sorts.envoyer(w, c, Sorts.ECLAT, 0.8);
        Effets.part(w, Effets.OR, c, 24, 1.4, 0);
        son("bride", c, 0.9F);
        dire("ailes_tombees");
        note("ailes abattues, coeur ouvert 4 s");
    }

    private void rappeler(ServerLevel w, List<UUID> l) {
        for (UUID u : l) {
            Entity e = w.getEntity(u);
            if (e != null) {
                Effets.part(w, ParticleTypes.LARGE_SMOKE, e.position().add(0, 1.4, 0), 30, 0.6, 0.02);
                e.discard();
            }
        }
        l.clear();
    }

    void congedier() {
        if (level() instanceof ServerLevel w) {
            rappeler(w, morts);
            rappeler(w, ombres);
            rappeler(w, ailes);
        }
        releves = 0;
        vol = null;
    }

    // ------------------------------------------------------------------ aura

    /** None at first, a little, a lot; it goes out with his first life and comes back, slowly, in the second. */
    private void aura(ServerLevel w) {
        boolean change = scene.equals("chute") || scene.equals("renaissance");
        // the hole opens when he dies the first time, and never leaves the second life
        double trou = scene.equals("chute") ? temps < 6 ? 0 : 1.4 + 0.45 * (temps - 6) : scene.equals("renaissance") ? 3.8 + 0.16 * temps : deroule.vie() == 1 ? 0 : 4.2 + 0.7 * deroule.phase() + (action == Attaque.ANEANTISSEMENT ? 3 : action == Attaque.AILES && temps < 3.6 ? 1.3 : 0);
        if (action == Attaque.MARTEAU && scene.isEmpty()) {
            // the whole hole goes into the hammer, and only comes back above his head when the stones do
            trou *= temps < 2.7 ? 1.08 : temps < 7.0 ? Math.max(0, 1 - (temps - 2.7) / 0.9) : Math.min(1, (temps - 7.0) / 0.9);
        }
        entityData.set(TROU, (int) Math.round(trou * 10));
        if (isInvisible() || change) {
            entityData.set(AURA, 0);
            return;
        }
        double k = deroule.vie() == 1 ? new double[]{0, 0.42, 1.0}[deroule.phase() - 1] : new double[]{0.75, 1.0, 1.35}[deroule.phase() - 1];
        if (scene.startsWith("eveil_") && temps < 3.0) {
            // it is taken back into him before it bursts
            k = Math.max(0.15, (deroule.vie() == 1 && deroule.phase() == 2 ? 0 : k * 0.6) * (1 - temps / 3.0));
        } else if (scene.equals("vol") || scene.equals("envol")) {
            k = Math.max(k, 1.15);
        }
        if (deroule.vie() == 1 && deroule.ouvert(tickCount)) {
            k *= 0.3;
        }
        if (k > 0 && action != null && !action.mecanique() && !fixe) {
            k += 0.35 * Math.min(1, temps / action.impact);
        }
        entityData.set(AURA, (int) Math.round(k * 100));
    }

    // ------------------------------------------------------------------ the rest

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB b = super.getBoundingBoxForCulling();
        if (adieu()) {
            return b.inflate(30);
        }
        b = clipLoops() ? b.inflate(4) : b.inflate(variant() == 0 ? 14 : 54);
        Vec3 s = trone() == 0 ? null : siege();
        return s == null ? b : b.minmax(new AABB(s.x - 7, s.y, s.z - 7, s.x + 7, s.y + 11, s.z + 7));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        barre.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        barre.removePlayer(p);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            entityData.set(RYTHME, 1.0F);
            congedier();
            effets.clear();
            barre.setVisible(false);
            setInvisible(false);
            son("rugit", position(), 0.55F);
            note("mort");
            trone(0);
            vainqueurs.clear();
            // (v2.41.0: counted again at this very instant, and in creative too, as for his first victory: beaten by a command before his first
            // second of fight, or by someone building in creative, he left his statue and nothing else - Alexandre, 27/12)
            for (ServerPlayer p : ((ServerLevel) level()).players()) {
                if (!p.isSpectator() && (presents.contains(p) || p.isAlive() && p.distanceToSqr(this) < ARENE * ARENE)) {
                    vainqueurs.add(p.getUUID());
                }
            }
            for (ServerPlayer p : presents) {
                if (!vainqueurs.contains(p.getUUID())) {
                    vainqueurs.add(p.getUUID());
                }
            }
            if (siege() != null && combat == null) {
                dev.behemothmoon.boussole.Boussole.Trones.noter((ServerLevel) level(), BlockPos.containing(siege()), false);
            }
            if (veille != null) {
                dev.behemothmoon.block.VeilleBlock.fallen(level(), veille);
            }
            dev.behemothmoon.block.VeilleBlock.victory(this, "kharzuul_first_victory");
        }
    }

    // ------------------------------------------------------------------ he is beaten: he does not die, he leaves

    public static final String ADIEU = PRE + "adieu";
    /** The door behind him: how far, when it opens, when it closes (seconds of the clip); his words: when, how long. */
    public static final double PORTE = 12.0, OUVRE = 6.3, SORT = 28.0, FERME = 35.8;
    public static final double[][] MOTS = {{2.3, 3.2}, {8.3, 3.0}, {11.7, 3.7}, {23.1, 3.0}, {27.0, 3.4}};
    private static final double[] PAS = {6.65, 7.45, 16.22, 16.84, 17.62, 18.36, 19.32, 20.20, 21.18, 21.81, 22.45, 23.09, 31.80, 32.51, 33.46, 34.34, 35.28};

    public boolean adieu() {
        return variant() == 2 && clip().equals(ADIEU);
    }

    /** Client and server: seconds since his last fall. */
    public double adieuDepuis(float partial) {
        return ((int) level().getGameTime() - clipStart() + partial) / 20.0;
    }

    /** Where he stood when he was beaten. */
    public Vec3 adieuOu() {
        return new Vec3(entityData.get(VISEE));
    }

    private Durete durete = Durete.PREMIERE;
    /** The fight in the memory of the stone he belongs to; null on his island. */
    Revanche.Combat combat;
    /** Those who were there when he fell. */
    private final List<UUID> vainqueurs = new ArrayList<>();

    void durcir(Durete d) {
        durete = d;
        cerveau.durcir(d);
        entityData.set(DURETE, d.ordinal());
    }

    /** Client and server. */
    public Durete durete() {
        return Durete.de(entityData.get(DURETE));
    }

    /** What he is worth is given by Revanche.recompenser, once he has gone: not in loose orbs at the last blow. */
    @Override
    public int getExperienceReward() {
        return 0;
    }

    public float adieuCap() {
        return entityData.get(ADIEU_CAP);
    }

    /** The middle of the door's threshold. */
    public Vec3 porte() {
        return adieuOu().subtract(Vec3.directionFromRotation(0, adieuCap()).scale(PORTE));
    }

    private Vec3 auDepart(double t) {
        float[] q = species().rootAt(ADIEU, (float) Mth.clamp(t, 0, species().duration(ADIEU)));
        double r = Math.toRadians(adieuCap()), c = Math.cos(r), n = Math.sin(r);
        return q == null ? adieuOu() : adieuOu().add(q[0] * c - q[2] * n, 0, q[0] * n + q[2] * c);
    }

    /** He faces the one who has beaten him, with solid ground behind him for the door: he turns as little as he can to find it. */
    private void seRendre(ServerLevel w) {
        LivingEntity k = getKillCredit() != null ? getKillCredit() : getTarget();
        float vers = k == null ? getYRot() : yawTo(k.position()), y = vers;
        double sol = Effets.sol(w, getX(), getZ(), getY());
        Vec3 ici = new Vec3(getX(), Math.abs(sol - getY()) < 40 ? sol : getY(), getZ());
        int mieux = -1;
        for (int e : new int[]{0, 12, -12, 24, -24, 36, -36, 50, -50, 65, -65, 80, -80, 100, -100, 130, -130, 160, -160}) {
            int bon = 0;
            for (double d : new double[]{3, 6, 9, 12, 13.5}) {
                for (int c = -1; c <= 1; c++) {
                    Vec3 f = Vec3.directionFromRotation(0, vers + e), q = ici.subtract(f.scale(d)).add(f.z * 3 * c, 0, -f.x * 3 * c);
                    double h = Effets.sol(w, q.x, q.z, ici.y);
                    bon += Math.abs(h - ici.y) < 1.2 && !w.getBlockState(BlockPos.containing(q.x, h - 0.5, q.z)).isAir() ? 1 : 0;
                }
            }
            if (bon > mieux) {
                mieux = bon;
                y = vers + e;
            }
            if (bon == 15) {
                break;
            }
        }
        cap = Mth.wrapDegrees(y);
        action = null;
        scene = "";
        entityData.set(AURA, 0);
        entityData.set(TROU, 36);
        entityData.set(RYTHME, 1.0F);
        entityData.set(VISEE, ici.toVector3f());
        entityData.set(ADIEU_CAP, cap);
        setPos(ici.x, ici.y, ici.z);
        setYRot(cap);
        yBodyRot = cap;
        yHeadRot = cap;
        play(ADIEU, false);
        note("adieu, sol derriere lui " + mieux + "/15");
    }

    @Override
    protected void tickDeath() {
        if (variant() != 2) {
            super.tickDeath();
            return;
        }
        deathTime++;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        hurtTime = 0;
        if (!(level() instanceof ServerLevel w)) {
            return;
        }
        if (!clip().equals(ADIEU)) {
            seRendre(w);
        }
        double t = adieuDepuis(0), av = t - 0.05;
        Vec3 q = auDepart(t);
        setPos(q.x, q.y, q.z);
        cap = adieuCap();
        setYRot(cap);
        yBodyRot = cap;
        yHeadRot = cap;
        Vec3 f = Vec3.directionFromRotation(0, cap), porte = porte();
        if (passe(av, t, 0.10)) {
            son("bride", q.add(0, 11, 0), 0.6F);
            Effets.part(w, Effets.ROUGE, point("coeur", t), 70, 0.9, 0.3);
        }
        if (passe(av, t, 0.95)) {
            Vec3 g = q.add(f.z * -2.4, 0, f.x * 2.4);
            son("poing", g, 0.75F);
            Effets.eclats(w, Effets.auSol(w, g), 1.6);
        }
        for (double b = 1.6; b < 31.5; b += 1.35) {
            if (passe(av, t, b)) {
                son("coeur", q.add(0, 9, 0), 0.7F);
            }
        }
        for (double p : PAS) {
            if (passe(av, t, p)) {
                son("pas", q, 0.72F);
                Effets.part(w, ParticleTypes.CAMPFIRE_COSY_SMOKE, q.add(0, 0.3, 0), 5, 1.2, 0.01);
            }
        }
        if (passe(av, t, OUVRE)) {
            son("porte", porte.add(0, 8, 0), 1.0F);
        }
        if (t > OUVRE + 0.6 && t < FERME && tickCount % 3 == 0) {
            // what lies around goes to it
            double a = random.nextDouble() * Math.PI * 2, d = 5 + random.nextDouble() * 8;
            Effets.part(w, Effets.BRAISE, porte.add(f.z * Math.cos(a) * d, 0.6 + random.nextDouble() * 14, -f.x * Math.cos(a) * d).add(f.scale(random.nextDouble() * 5)), 2, 0.4, 0.05);
        }
        if (passe(av, t, SORT - 0.9)) {
            son("charge", q.add(0, 14, 0), 0.9F);
        }
        if (passe(av, t, SORT)) {
            // the last spell: his wrath goes up to the moons
            Vec3 m = point("main_d", t);
            son("sort", m, 1.0F);
            Effets.part(w, ParticleTypes.FLASH, m, 1, 0, 0);
            Effets.part(w, Effets.ROUGE, m, 90, 0.7, 0.4);
            for (int i = 0; i < 14; i++) {
                Effets.part(w, Effets.BRAISE, m.add(0, 2 + i * 3.5, 0), 5, 0.3, 0.06);
            }
        }
        if (passe(av, t, FERME)) {
            son("porte_ferme", porte.add(0, 8, 0), 1.0F);
        }
        if (passe(av, t, FERME + 0.85)) {
            Vec3 c = porte.add(0, 8.4, 0);
            Effets.part(w, ParticleTypes.FLASH, c, 1, 0, 0);
            Effets.part(w, Effets.ROUGE, c, 120, 1.2, 0.5);
            Effets.part(w, Effets.CENDRE, c, 60, 2.4, 0.05);
        }
        if (t >= species().duration(ADIEU) && !isRemoved()) {
            note("il est parti");
            Vec3 sol = porte.add(f.scale(3));
            Revanche.recompenser(w, vainqueurs, durete, porte.add(0, 3, 0), combat, sol);
            if (combat != null) {
                combat.vaincu(); // (his statue already stands: this was its memory)
            } else {
                note("statues laissees : " + dev.behemothmoon.block.StatueBlock.tomber(w, sol, new net.minecraft.world.item.ItemStack(dev.behemothmoon.registry.ModItems.STATUE_KHAR_ZUUL.get())));
            }
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (barre != null) {
            barre.removeAllPlayers();
        }
        if (!level().isClientSide && morts != null && reason.shouldDestroy()) {
            congedier();
        }
        super.remove(reason);
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    // what the shadows and the doubles leave in the world is his too
    void marque(Vec3 c, double r, int ticks) {
        effets.add(new Effets.Marque(Effets.auSol((ServerLevel) level(), c), r, tickCount, tickCount + ticks));
    }

    void onde(Vec3 c, double vitesse, double max, double mult) {
        effets.add(new Effets.Onde(c, vitesse, max, mult, 0.8, Attaque.OMBRES, tickCount));
    }

    void trait(Vec3 o, Vec3 v, double mult) {
        effets.add(new Effets.Trait(o, v, mult));
    }

    void chute(Vec3 c, double r, double mult, int ticks) {
        Vec3 s = Effets.auSol((ServerLevel) level(), c);
        effets.add(new Effets.Marque(s, r, tickCount, tickCount + ticks));
        effets.add(new Effets.Chute(s, r, mult, tickCount + ticks, false, Attaque.OMBRES));
    }

    /** Called when a player dies in the fight. */
    void deuil(ServerPlayer p) {
        audience.mort(p.getUUID());
        dire("deuil");
    }

    private static ListTag ecrire(List<UUID> l) {
        ListTag t = new ListTag();
        l.forEach(u -> t.add(NbtUtils.createUUID(u)));
        return t;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("KzEveille", eveille);
        BlockPos siege = entityData.get(SIEGE).orElse(null);
        if (siege != null) {
            t.putLong("KzSiege", siege.asLong());
            t.putFloat("KzSiegeCap", siegeCap());
        }
        if (veille != null) {
            t.putLong("KzVeille", veille.asLong());
        }
        t.putLong("KzTick", dernierTick);
        audience.ecrire(t);
        t.putInt("KzVie", deroule.vie());
        t.putInt("KzPhase", deroule.phase());
        t.putInt("KzBrides", deroule.brides());
        t.putBoolean("KzChange", scene.equals("chute") || scene.startsWith("renaissance"));
        t.put("KzMorts", ecrire(morts));
        t.put("KzOmbres", ecrire(ombres));
        t.put("KzAiles", ecrire(ailes));
        t.putInt("KzFaits", cerveau.faits());
        t.putInt("KzDurete", durete.ordinal());
        t.putInt("KzReleves", releves);
        paroles.ecrire(t);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        eveille = t.getBoolean("KzEveille");
        veille = t.contains("KzVeille") ? BlockPos.of(t.getLong("KzVeille")) : null;
        dernierTick = t.contains("KzTick") ? t.getLong("KzTick") : -1;
        audience.lire(t);
        if (t.contains("KzSiege")) {
            entityData.set(SIEGE, java.util.Optional.of(BlockPos.of(t.getLong("KzSiege"))));
            entityData.set(SIEGE_CAP, t.getFloat("KzSiegeCap"));
            trone(eveille ? 0 : 1);
            entityData.set(PIERRE, eveille ? 0 : 100);
        }
        deroule.restaure(t.getInt("KzVie"), t.getInt("KzPhase"), t.getInt("KzBrides"));
        if (t.getBoolean("KzChange")) {
            // saved in the middle of his rebirth: he wakes up as what he was becoming
            deroule.restaure(2, 1, 0);
        }
        setVariant(deroule.vie() == 1 ? 0 : 2);
        float h = getHealth();
        applySpeciesAttributes();
        boolean e = eveille;
        eveille = false;
        setHealth(t.getBoolean("KzChange") ? getMaxHealth() : Math.max(1, h));
        eveille = e;
        for (Tag u : t.getList("KzMorts", Tag.TAG_INT_ARRAY)) {
            morts.add(NbtUtils.loadUUID(u));
        }
        for (Tag u : t.getList("KzOmbres", Tag.TAG_INT_ARRAY)) {
            ombres.add(NbtUtils.loadUUID(u));
        }
        cerveau.faits(t.getInt("KzFaits"));
        durcir(Durete.de(t.getInt("KzDurete")));
        for (Tag u : t.getList("KzAiles", Tag.TAG_INT_ARRAY)) {
            ailes.add(NbtUtils.loadUUID(u));
        }
        releves = t.getInt("KzReleves");
        ombresFin = tickCount + 600;
        montrerBrides();
        paroles.lire(t);
        setInvisible(false);
        setNoGravity(false);
        action = null;
        scene = "";
        barre.setVisible(eveille);
        if (!eveille && siege() != null) {
            play(PRE + "trone_dort", true);
            tenir(siege());
        }
    }

    /** For the trial's report. */
    public String etat() {
        return "vie " + deroule.vie() + " phase " + deroule.phase() + " pv " + Math.round(getHealth()) + "/" + Math.round(getMaxHealth()) + " " + (action != null ? action.name() : scene.isEmpty() ? "libre" : scene);
    }
}
