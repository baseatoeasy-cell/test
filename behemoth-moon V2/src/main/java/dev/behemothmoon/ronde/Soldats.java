package dev.behemothmoon.ronde;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.LegionBrain;
import dev.behemothmoon.creature.TuskerLife;
import dev.behemothmoon.ronde.PierreDeRonde.Consigne;
import dev.behemothmoon.ronde.PierreDeRonde.Entite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/** v2.41.0 - the soldiers of a round stone: what they do at peace, and how the stone knows them. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Soldats {

    private Soldats() {
    }

    /** Dry footing with room for this body, the nearest to a place (at most r blocks aside, four up or down); null: none. */
    @Nullable
    public static Vec3 place(Level l, EntityType<?> type, Vec3 want, int r) {
        BlockPos c = BlockPos.containing(want);
        for (int d = 0; d <= r; d++) {
            for (int dy : new int[]{0, -1, 1, -2, 2, -3, 3, -4, 4}) {
                Vec3 best = null;
                double score = Double.MAX_VALUE;
                for (int x = -d; x <= d; x++) {
                    for (int z = -d; z <= d; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) != d) {
                            continue;
                        }
                        BlockPos q = c.offset(x, dy, z);
                        Vec3 v = d == 0 && dy == 0 ? new Vec3(want.x, q.getY(), want.z) : Vec3.atBottomCenterOf(q);
                        double e = v.distanceToSqr(want);
                        if (e < score && l.isLoaded(q) && LegionBrain.dry(l, q) && l.noCollision(type.getAABB(v.x, v.y, v.z))
                                && l.getEntitiesOfClass(BehemoonCreature.class, type.getAABB(v.x, v.y, v.z)).isEmpty()) {
                            best = v;
                            score = e;
                        }
                    }
                }
                if (best != null) {
                    return best;
                }
            }
        }
        return null;
    }

    @Nullable
    static Entite pierre(BehemoonCreature m) {
        return m.pierre != null && m.level().isLoaded(m.pierre) && m.level().getBlockEntity(m.pierre) instanceof Entite e ? e : null;
    }

    /** Every two seconds (BehemoonCreature): he still belongs to his stone. The copy of a soldier saved with a building does not: his stone will call its own. */
    public static void verifier(BehemoonCreature m) {
        if (m.pierre == null) {
            return;
        }
        if (m.copie) {
            m.pierre = null;
            m.discard();
            return;
        }
        if (!m.level().isLoaded(m.pierre)) {
            return;
        }
        Entite e = pierre(m);
        if (e == null || !e.connait(m.getUUID())) {
            m.pierre = null;
            m.discard();
        } else {
            m.consigne = e.consigne();
            m.guet = e.guet;
            equiper(m);
            m.rang = e.rangDe(m.getUUID()); // (kept too when no one is near the stone itself)
        }
    }

    /** What a soldier on duty in a building needs: the heavy ones walk up a step instead of hopping, those who fit through a door open it. */
    static void equiper(BehemoonCreature m) {
        if (m.getBbWidth() >= 1.15F && m.maxUpStep() < 1.0F) {
            m.setMaxUpStep(1.0F);
        }
        if (m.getBbWidth() < 1.0F && m.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation g && !g.canOpenDoors()) {
            g.setCanOpenDoors(true);
        }
    }

    /** The doors on his way, closed again behind him (only for the soldiers of a stone, at peace). */
    public static final class Portes extends net.minecraft.world.entity.ai.goal.OpenDoorGoal {
        private final BehemoonCreature m;

        public Portes(BehemoonCreature m) {
            super(m, true);
            this.m = m;
        }

        @Override
        public boolean canUse() {
            return m.pierre != null && m.getTarget() == null && m.getBbWidth() < 1.0F && super.canUse();
        }
    }

    /** Gone for good, whatever the way: the stone counts one less. */
    @SubscribeEvent
    public static void parti(EntityLeaveLevelEvent ev) {
        if (ev.getLevel() instanceof ServerLevel w && ev.getEntity() instanceof BehemoonCreature m && m.pierre != null && !m.copie) {
            Entity.RemovalReason r = m.getRemovalReason();
            if (r != null && r.shouldDestroy()) {
                BlockPos p = m.pierre;
                UUID id = m.getUUID();
                // (after this tick: the stone may have to be fetched from a land that sleeps)
                w.getServer().tell(new TickTask(w.getServer().getTickCount() + 1, () -> {
                    if (w.getBlockEntity(p) instanceof Entite e) {
                        e.tombe(w, id);
                    }
                }));
            }
        }
    }

    // ------------------------------------------------------------------ at peace

    /** On guard before the stone, roaming around it, or on the way it remembers: until there is someone to fight. */
    public static final class Consignes extends Goal {
        private final BehemoonCreature m;
        private long suite, chemin, regard, attente;
        private boolean seul;
        private int pas = -1, sens = 1, echecs;
        private double restant = Double.MAX_VALUE;
        private long progres;
        private float tour;

        public Consignes(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return m.pierre != null && m.consigne != null && m.getTarget() == null && !m.busy() && !m.isLeashed() && !m.sitting && !m.asleep && !m.baby() && !(TuskerLife.is(m) && TuskerLife.calmed(m));
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            suite = 0;
            chemin = 0;
            pas = -1;
            echecs = 0;
            progres = m.level().getGameTime();
            restant = Double.MAX_VALUE;
        }

        @Override
        public void stop() {
            m.getNavigation().stop();
        }

        @Override
        public void tick() {
            Consigne c = m.consigne;
            if (c == null) {
                return;
            }
            switch (c.mode()) {
                case PierreDeRonde.GARDE -> garder(c);
                case PierreDeRonde.RONDE -> marcher(c);
                default -> roder(c);
            }
        }

        // -------------------------------------------------- on guard

        private Vec3 poste;
        private Consigne posteDe;
        private int posteRang = -1;

        private void garder(Consigne c) {
            long now = m.level().getGameTime();
            if (poste == null || posteDe != c || posteRang != m.rang) {
                posteDe = c;
                posteRang = m.rang;
                Vec3 v = c.poste(m.rang, m.ecart);
                BlockPos q = BlockPos.containing(v);
                poste = v;
                for (int dy : new int[]{0, -1, 1, -2, 2, -3, 3}) {
                    if (LegionBrain.dry(m.level(), q.above(dy)) && m.level().noCollision(m, m.getType().getAABB(v.x, q.getY() + dy, v.z))) {
                        poste = new Vec3(v.x, q.getY() + dy, v.z);
                        break;
                    }
                }
            }
            m.home = BlockPos.containing(poste);
            double dx = poste.x - m.getX(), dz = poste.z - m.getZ(), d = dx * dx + dz * dz;
            if (d > 2.25) {
                if (now >= chemin) {
                    chemin = now + 20;
                    m.getNavigation().moveTo(poste.x, poste.y, poste.z, m.walkModifier());
                }
                suite = now + 40;
                return;
            }
            m.getNavigation().stop();
            if (d > 0.3 && now > suite + 200) {
                suite = now + 40; // (pushed aside: he steps back to his place)
            }
            if (d > 0.1 && now < suite) { // (the last steps, for two seconds at most: a path ends a block away)
                m.getMoveControl().setWantedPosition(poste.x, m.getY(), poste.z, m.walkModifier() * 0.7);
                return;
            }
            // at his place: he faces where the arrow points, and his eyes go from one side to the other
            float yaw = Mth.approachDegrees(m.getYRot(), c.vers().toYRot(), 9.0F);
            m.setYRot(yaw);
            m.yBodyRot = yaw;
            if (now >= regard) {
                regard = now + 40 + m.getRandom().nextInt(80);
                tour = m.getRandom().nextInt(3) == 0 ? 0 : (m.getRandom().nextFloat() - 0.5F) * 90;
            }
            Vec3 f = Vec3.directionFromRotation(0, c.vers().toYRot() + tour);
            m.getLookControl().setLookAt(m.getX() + f.x * 8, m.getEyeY(), m.getZ() + f.z * 8, 5, 10);
        }

        // -------------------------------------------------- around the stone

        private void roder(Consigne c) {
            long now = m.level().getGameTime();
            Vec3 s = Vec3.atBottomCenterOf(c.pierre().above());
            m.home = c.pierre().above();
            if (!m.getNavigation().isDone()) {
                suite = Math.max(suite, now + 30 + m.getRandom().nextInt(120));
                return;
            }
            if (now < suite) {
                return;
            }
            suite = now + 40;
            double r = c.rayon();
            if (m.position().distanceToSqr(s) > r * r) {
                m.getNavigation().moveTo(s.x, s.y, s.z, m.walkModifier());
                return;
            }
            for (int i = 0; i < 10; i++) {
                Vec3 to = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(m, (int) Mth.clamp(r, 5, 12), 4);
                if (to == null || to.distanceToSqr(s) > r * r || to.distanceToSqr(m.position()) < 9) {
                    continue;
                }
                BlockPos q = BlockPos.containing(to);
                if (LegionBrain.dry(m.level(), q) && !(m.level().getBlockState(q.below()).getBlock() instanceof FarmBlock) && m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier())) {
                    return;
                }
            }
        }

        // -------------------------------------------------- the round

        private int proche(Consigne c) {
            int best = 0;
            double d = Double.MAX_VALUE;
            for (int i = 0; i < c.chemin().size(); i++) {
                double e = m.distanceToSqr(Vec3.atBottomCenterOf(c.chemin().get(i)));
                if (e < d) {
                    d = e;
                    best = i;
                }
            }
            return best;
        }

        private void marcher(Consigne c) {
            long now = m.level().getGameTime();
            ServerLevel w = (ServerLevel) m.level();
            Entite e = pierre(m);
            if (now % 20 == 0) {
                m.home = m.blockPosition(); // (he chases no farther from the way than from a post)
            }
            BehemoonCreature avant = c.colonne() && e != null ? e.avant(w, m) : null;
            boolean derriere = avant != null && avant.distanceToSqr(m) > (seul ? 6 * 6 : 12 * 12);
            if (derriere != seul) {
                seul = derriere;
                pas = -1;
            }
            if (seul) {
                avant = null; // (left behind: he follows the way itself, faster, until he has caught up)
            }
            if (avant != null) {
                // his place in the column: two steps behind the one ahead
                double gap = 1.3 + (m.getBbWidth() + avant.getBbWidth()) / 2, d = m.distanceTo(avant);
                if (d > gap + 0.5 && now >= chemin && m.onGround()) {
                    chemin = now + 10;
                    m.getNavigation().moveTo(avant, m.walkModifier() * (d > gap + 5 ? 1.7 : d > gap + 2 ? 1.35 : 1.08));
                } else if (d < gap) {
                    m.getNavigation().stop();
                }
                pas = -1;
                return;
            }
            int n = c.chemin().size();
            if (pas < 0 || pas >= n) {
                if (seul && e != null) {
                    pas = proche(c);
                    sens = e.sens;
                } else if (c.colonne() && e != null && e.pas >= 0 && e.pas < n && m.distanceToSqr(Vec3.atBottomCenterOf(c.chemin().get(e.pas))) < 24 * 24) {
                    pas = e.pas; // (he takes the lead where the other left it: at the nearest of the points that follow)
                    sens = e.sens;
                    for (int k = 1, i = pas + sens; !c.boucle() && k <= 8 && i >= 0 && i < n; k++, i += sens) {
                        if (m.distanceToSqr(Vec3.atBottomCenterOf(c.chemin().get(i))) < m.distanceToSqr(Vec3.atBottomCenterOf(c.chemin().get(pas)))) {
                            pas = i;
                        }
                    }
                    suite = Math.max(suite, e.halte);
                } else {
                    pas = proche(c);
                }
                restant = Double.MAX_VALUE;
                progres = now;
            }
            if (now < suite) {
                return;
            }
            BlockPos q = c.chemin().get(pas);
            Vec3 v = Vec3.atBottomCenterOf(q);
            double dx = v.x - m.getX(), dz = v.z - m.getZ(), d = Math.sqrt(dx * dx + dz * dz), pres = 0.9 + m.getBbWidth() / 2;
            if (d < pres && Math.abs(v.y - m.getY()) < 2.5) {
                echecs = 0;
                avancer(c, e, now);
                return;
            }
            if (d < restant - 0.4) {
                restant = d;
                progres = now;
            }
            if (now - progres > 200) {
                // ten seconds without getting any nearer: this point is not for him, he goes on to the next
                if (e != null && ++echecs >= 2) {
                    e.coince = e.typeDe(m.getUUID());
                    e.coinceOu = pas + 1;
                }
                avancer(c, e, now);
                return;
            }
            if (c.colonne() && !seul && e != null && now >= regard) {
                regard = now + 10;
                BehemoonCreature apres = e.apres(w, m);
                if (apres != null && apres.distanceToSqr(m) > 8 * 8 && apres.distanceToSqr(m) < 40 * 40) {
                    if (attente == 0) {
                        attente = now;
                    }
                    if (now - attente < 160) {
                        m.getNavigation().stop(); // he waits for his men, eight seconds at most: one who is stuck does not hold up the round
                        progres = now;
                        chemin = now + 10;
                        return;
                    }
                } else {
                    attente = 0;
                }
            }
            if (m.onGround() && (now >= chemin || m.getNavigation().isDone())) {
                chemin = now + 30;
                Path p = m.getNavigation().createPath(q, 0);
                if (p == null || !m.getNavigation().moveTo(p, m.walkModifier() * (seul ? 1.5 : 1))) {
                    m.getNavigation().moveTo(v.x, v.y, v.z, m.walkModifier() * (seul ? 1.5 : 1));
                }
            }
        }

        private void avancer(Consigne c, @Nullable Entite e, long now) {
            int n = c.chemin().size(), to = pas + sens;
            if (c.boucle()) {
                to = Math.floorMod(to, n);
            } else if (to < 0 || to >= n) {
                sens = -sens; // the end of the way: a halt, then back
                to = Mth.clamp(pas + sens, 0, n - 1);
                suite = now + 60;
                m.getNavigation().stop();
                if (c.colonne() && !seul && e != null) {
                    e.retourne = !e.retourne;
                    e.halte = suite;
                }
            }
            pas = to;
            restant = Double.MAX_VALUE;
            progres = Math.max(now, suite);
            chemin = 0;
            if (c.colonne() && !seul && e != null) {
                e.pas = pas;
                e.sens = sens;
            }
        }
    }
}
