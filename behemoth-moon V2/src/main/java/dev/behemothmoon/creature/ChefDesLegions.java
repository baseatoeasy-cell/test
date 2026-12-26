package dev.behemothmoon.creature;

import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * v2.36.0 - the Lord of the Legions (ChatGPT's lot V6: his model, his clips, his fire, his sounds), his fight written on Duel.
 * The clips are the lot's own at a fighter's pace (tools/v236/chef.py), the great travels of the leaps are the game's. Three
 * forms: orange fire, red fire under 60 % of his life, black fire under 40 %. He appears once his two arms have fallen
 * (block/VeilleBlock), so it is their shades he calls, for a single blow each.
 */
public final class ChefDesLegions extends Duel {

    /** The lot's own unit: he is 112 high. */
    public static final double U = 4.35 / 112.0;
    private boolean called, open;
    private int guarded;

    public ChefDesLegions(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level, w -> new Voix(w, "chef_des_legions", 0xFF3B22, 0xFF7A55, 0xFFDCCB), BossEvent.BossBarColor.RED);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.6F, 0.4F};
    }

    @Override
    protected String opening(int phase) {
        return switch (phase) {
            case 1 -> "defi";
            case 2 -> "fureur";
            default -> "feu_noir";
        };
    }

    @Override
    protected String rest() {
        return "chef.garde";
    }

    @Override
    protected void woken() {
        voice.once("reveil");
    }

    @Override
    protected double closeness() {
        return 3.0;
    }

    // ------------------------------------------------------------------ v2.38.0 - before the fight, one speaks to him

    /** Nobody wakes him by coming near: he stands on his sword until someone speaks to him, or strikes him. */
    @Override
    protected double wakeRange() {
        return 0;
    }

    /** On his stone he fights only who has beaten Thalven, Korvath and Ysmera; called by his egg, he fights anyone (for the tests). */
    private boolean digne(Player p) {
        return vigil == null || p instanceof ServerPlayer s && dev.behemothmoon.block.VeilleBlock.worthy(s);
    }

    @Override
    protected boolean accepte(LivingEntity by) {
        return !(by instanceof Player p) || digne(p);
    }

    /** What this player has already heard, in this conversation. */
    private final java.util.Map<java.util.UUID, Set<String>> entendu = new java.util.HashMap<>();
    private long refus;

    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player p, net.minecraft.world.InteractionHand hand) {
        if (mode() == FIGHT || mode() == AFTER || !isAlive() || p.isSpectator()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (p instanceof ServerPlayer s && hand == net.minecraft.world.InteractionHand.MAIN_HAND) {
            entendu.put(s.getUUID(), new HashSet<>());
            voice.dire("accueil");
            menu(s);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** The answers one may give him: his own words are in the chat. */
    private void menu(ServerPlayer p) {
        Set<String> seen = entendu.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
        List<dev.behemothmoon.val.Causerie.Choice> out = new java.util.ArrayList<>();
        for (String k : new String[]{"aide", "cherche", "autre"}) {
            if (!seen.contains(k) && (!k.equals("autre") || seen.contains("cherche"))) {
                out.add(choix(k));
            }
        }
        out.add(choix("combat"));
        out.add(choix("adieu"));
        dev.behemothmoon.val.Causerie.ouvrir(p, new dev.behemothmoon.val.Causerie.Page(getId(), dev.behemothmoon.val.Causerie.CHEF, 0, getType().getDescription(), List.of(), out));
    }

    private static dev.behemothmoon.val.Causerie.Choice choix(String k) {
        return new dev.behemothmoon.val.Causerie.Choice(k, net.minecraft.network.chat.Component.translatable("behemothmoon.chef.choix." + k));
    }

    /** An answer clicked in the menu (the server checks that it was offered). */
    public void repondre(ServerPlayer p, String k) {
        Set<String> seen = entendu.get(p.getUUID());
        if (seen == null || mode() == FIGHT || mode() == AFTER || !isAlive() || p.distanceToSqr(this) > 100) {
            return;
        }
        switch (k) {
            case "aide", "cherche", "autre" -> {
                if (seen.contains(k) || k.equals("autre") && !seen.contains("cherche")) {
                    return;
                }
                seen.add(k);
                voice.dire(k);
                menu(p);
            }
            case "combat" -> {
                entendu.remove(p.getUUID());
                if (!digne(p)) {
                    voice.dire("pas_encore", dev.behemothmoon.block.VeilleBlock.noms(p));
                } else if (p.isCreative()) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.chef.creatif"), true);
                } else {
                    challenge(p);
                }
            }
            default -> entendu.remove(p.getUUID());
        }
    }

    /** Until he has accepted the fight, nothing touches him. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isAlive() && mode() != FIGHT && mode() != AFTER && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Entity by = source.getEntity();
            if (by instanceof ServerPlayer p && !p.isCreative() && !digne(p)) {
                if (level().getGameTime() - refus > 100) {
                    refus = level().getGameTime();
                    voice.dire("pas_encore", dev.behemothmoon.block.VeilleBlock.noms(p));
                }
                return false;
            }
            if (!(by instanceof LivingEntity) || by instanceof Player p && p.isCreative() || vigil != null && !(by instanceof Player)) {
                return false; // (a wolf or a golem does not open the fight in its master's place)
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void presqueVaincu() {
        voice.once("echec");
    }

    @Override
    protected int chain(int p) {
        return p + 1 + random.nextInt(3);
    }

    @Override
    protected int breath(int p) {
        return 14 - 3 * p;
    }

    /** A point of the lot's own drawings (its unit, +Z ahead) in the world. */
    public static Vec3 local(double x, double y, double z, Vec3 from, float yaw) {
        double r = Math.toRadians(yaw), c = Math.cos(r), s = Math.sin(r);
        return from.add((x * c - z * s) * U, y * U, (x * s + z * c) * U);
    }

    private Vec3 out(double x, double y, double z) {
        return local(x, y, z, position(), aim);
    }

    @Override
    protected void moves(List<Move> all) {
        all.add(move("defi", "chef.defi").weight(0, 0).turn(8, 0.4F).beat(at(0.1F, () -> voice.once("defi")), form(0.5F, 1)));
        all.add(move("fureur", "chef.fureur").weight(0, 0).turn(8, 0.4F).beat(at(0.1F, () -> voice.once("fureur")), form(0.5F, 2)));
        all.add(move("feu_noir", "chef.feu_noir").weight(0, 0).turn(8, 0.4F).beat(at(0.1F, () -> voice.once("feu_noir")), form(0.5F, 3)));

        // the great sword, one stroke out of the other
        all.add(move("taille", "chef.taille").range(0, 6.2).weight(6, 22).end(0.56F).turn(13, 0.34F).family("lame").then("revers", "fendoir", "poigne", "contre")
                .beat(dash(0.06F, 0.38F, 3.0, 2.9), swing(0.30F, 0.50F, 5.0, 170, 0.95, 0.5, 0.08, false)));
        all.add(move("revers", "chef.revers").range(0, 6.2).weight(6, 8).only().end(0.46F).turn(14, 0.16F).family("lame").then("tournante", "crochet", "plongeon", "fendoir")
                .beat(dash(0.02F, 0.26F, 2.4, 2.9), swing(0.14F, 0.40F, 5.0, 170, 1.0, 0.6, 0.08, false)));
        all.add(move("tournante", "chef.tournante").range(0, 7).weight(4, 90).crowd().end(0.66F).turn(12, 0.12F).family("tour").then("croisee", "fendoir", "foudre")
                .beat(dash(0.04F, 0.40F, 3.2, 2.6), swing(0.14F, 0.48F, 5.2, 360, 1.1, 1.0, 0.2, false)));
        all.add(move("croisee", "chef.croisee").range(0, 6.6).weight(5, 60).end(0.76F).turn(12, 0.46F).family("lame").then("bondissante", "tournante", "contre")
                .beat(dash(0.02F, 0.36F, 3.0, 2.8), swing(0.21F, 0.42F, 5.0, 160, 0.9, 0.3, 0.05, false), dash(0.44F, 0.62F, 2.0, 2.8), swing(0.48F, 0.72F, 5.0, 160, 1.0, 0.7, 0.1, false)));
        all.add(move("bondissante", "chef.bondissante").range(3, 11).weight(5, 60).end(0.84F).turn(12, 0.2F).family("saut").then("taille", "revers", "poigne")
                .beat(dash(0.12F, 0.46F, 9.0, 2.6), swing(0.28F, 0.52F, 5.0, 120, 1.15, 0.9, 0.2, false)));
        all.add(move("crochet", "chef.crochet").range(0, 6).weight(4, 30).end(0.54F).turn(14, 0.22F).family("lame").then("plongeon", "tournante", "contre")
                .beat(dash(0.04F, 0.34F, 2.6, 2.8), swing(0.22F, 0.46F, 5.0, 170, 1.0, 0.7, 0.3, false)));
        all.add(move("fendoir", "chef.fendoir").range(0, 9).weight(5, 95).end(0.92F).turn(9, 0.42F).family("sol").then("crochet", "foudre", "taille")
                .beat(dash(0.10F, 0.44F, 2.4, 3.2), rift(0.60F, 10.5, 1.45)));
        all.add(move("plongeon", "chef.plongeon").range(4, 17).weight(6, 115).blind().end(1.18F).turn(12, 0.2F).family("saut").then("taille", "tournante", "fendoir")
                .beat(leap(0.22F, 0.90F, 15, 3.4, 3.0), quake(0.92F, 3.0, 5.2, 1.5)));
        all.add(move("foudre", "chef.foudre").range(8, 30).weight(6, 170).blind().end(1.06F).turn(12, 0.4F).family("saut").says("foudre").then("taille", "croisee", "souffle")
                .beat(leap(0.42F, 0.68F, 28, 5.5, 0.4), quake(0.70F, 0.2, 4.4, 1.7)));

        // what his other hand does
        all.add(move("contre", "chef.contre").range(0, 5).weight(2, 130).end(0.98F).turn(16, 0.78F).family("garde").then("revers", "tournante", "poigne")
                .more(t -> struckLately >= 2 ? 18 : 0).beat(dash(0.62F, 0.86F, 3.0, 2.8), swing(0.78F, 0.96F, 5.0, 180, 1.35, 1.6, 0.3, true)));
        all.add(move("poigne", "chef.poigne").range(0, 3.6).weight(3, 260).end(1.76F).turn(14, 0.30F).family("main").then("bondissante", "foudre", "fendoir")
                .more(t -> t.isBlocking() ? 14 : 0).beat(grip()));
        all.add(move("salve", "chef.salve_infernale").range(7, 26).weight(5, 230).from(2).end(2.42F).turn(9, 1.44F).family("feu").then("foudre", "plongeon").beat(crescents(), quake(2.08F, 3.6, 4.0, 1.2)));
        all.add(move("souffle", "chef.souffle").range(3, 15).weight(4, 280).from(2).end(2.42F).turn(7, 0.5F).family("feu").says("souffle").then("tournante", "foudre").beat(breath()));
        all.add(move("cendres", "chef.cendres").range(0, 8).weight(3, 200).from(2).crowd().end(1.72F).turn(8, 0.7F).family("tour").then("fendoir", "poigne")
                .beat(swing(0.18F, 0.40F, 5.0, 200, 0.85, 0.3, 0.05, false), swing(0.62F, 0.86F, 5.0, 200, 0.85, 0.3, 0.05, false), wave(1.31F, 0.34F, 0, 8.2, 1.2, 0.85, 1.7, 0.45, true)));
        all.add(move("appel", "chef.appel").range(0, 40).weight(14, 100000).from(2).blind().end(1.9F).turn(6, 1).family("appel").when((t, d) -> !called).beat(at(0.5F, () -> voice.once("appel")), at(1.15F, this::shades)));
        all.add(move("dragon", "chef.dragon").range(6, 24).weight(6, 330).from(3).end(2.5F).turn(8, 1.0F).family("feu").says("dragon").then("foudre", "taille").beat(beast()));
        all.add(move("execution", "chef.execution").range(0, 8).weight(2, 200).from(3).end(1.36F).turn(9, 0.86F).family("sol").says("execution").then("tournante", "foudre")
                .more(t -> t.getHealth() < t.getMaxHealth() * 0.3F ? 16 : 0).beat(dash(0.84F, 1.06F, 3.0, 2.8), swing(1.0F, 1.18F, 5.4, 70, 1.8, 0.6, 0.2, true)));
        all.add(move("eclipse", "chef.eclipse").range(0, 24).weight(12, 900).from(3).turn(0, 0).end(3.8F).family("eclipse").says("eclipse").beat(hover(), rings()));
    }

    // ------------------------------------------------------------------ his forms

    /** The fire takes him: whoever stands near is thrown back, and he comes out of it stronger. */
    private Beat form(float t, int phase) {
        return at(t, () -> {
            if (phase() < phase) {
                setPhase(phase);
            }
            double r = 6.0 + 1.6 * phase;
            for (LivingEntity e : around(r)) {
                strike(e, 0.3, 1.6 + 0.4 * phase, 0.45, false);
            }
            if (level() instanceof ServerLevel w) {
                BMNetwork.shake(w, position(), 26, 2.2F + 0.4F * phase, 20);
                w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.4, getZ(), 30, 1.6, 0.3, 1.6, 0.1);
            }
        });
    }

    @Override
    protected void phaseBegins(int p) {
        if (p == 1) {
            named();
        }
        bar.setColor(p == 1 ? BossEvent.BossBarColor.RED : p == 2 ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.PURPLE);
        if (p == 3) {
            delay("eclipse", 160);
        }
    }

    private void named() {
        if (level() instanceof ServerLevel w) {
            for (ServerPlayer p : w.players()) {
                if (distanceToSqr(p) < 48 * 48) {
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 51, 14));
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(getType().getDescription().copy().withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.BOLD)));
                }
            }
        }
    }

    // ------------------------------------------------------------------ the ground

    /** Where the sword comes down, the ground splits ahead of it: a lane two blocks wide. */
    private Beat rift(float t0, double length, double dmg) {
        return new Beat() {
            Vec3 from;
            float way;

            @Override
            void reset() {
                super.reset();
                from = null;
            }

            @Override
            void tick(float before, float now) {
                if (now < t0 || before > t0 + 0.45F || !(level() instanceof ServerLevel w)) {
                    return;
                }
                if (from == null) {
                    from = position();
                    way = aim;
                    BMNetwork.shake(w, position(), 16, 2.2F, 12);
                }
                double r1 = 3.0 + length * Mth.clamp((now - t0) / 0.34, 0, 1);
                Vec3 f = ahead(way);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from.add(f.scale(r1))).inflate(2.2, 3, 2.2), ChefDesLegions.this::enemy)) {
                    Vec3 v = e.position().subtract(from);
                    double z = v.x * f.x + v.z * f.z, x = Math.abs(v.x * f.z - v.z * f.x) - e.getBbWidth() * 0.5;
                    if (z < 0.6 || z > r1 + 0.4 || x > 1.25 || v.y > 2.2 || v.y < -2 || !hit.add(e.getId())) {
                        continue;
                    }
                    strikeFrom(from, e, z < 5 ? dmg : dmg * 0.75, 0.5, 0.62, z < 5);
                }
            }
        };
    }

    private Beat quake(float t0, double ahead, double radius, double dmg) {
        return wave(t0, 0.24F, ahead, radius, dmg, 0.6, 1.0, 0.45, true);
    }

    // ------------------------------------------------------------------ the hand

    /** Whom he holds (they ride his hand: smooth for everyone), or null. */
    public LivingEntity held() {
        return getFirstPassenger() instanceof LivingEntity e ? e : null;
    }

    private Beat grip() {
        return new Beat() {
            @Override
            void tick(float before, float now) {
                LivingEntity t = getTarget();
                if (before < 0.36F && now >= 0.36F && t != null && enemy(t) && within(t, 3.4, 120) && t.getBbWidth() <= 1.6F && t.getBbHeight() < 3.2F) {
                    if (t.isPassenger()) {
                        t.stopRiding();
                    }
                    if (t.isBlocking()) {
                        t.stopUsingItem();
                    }
                    strike(t, 0.35, 0, 0, false);
                    if (t.isAlive() && t.startRiding(ChefDesLegions.this, true)) {
                        voice.again("poigne");
                    }
                }
                if (now >= 1.60F) {
                    release(true);
                }
            }
        };
    }

    private void release(boolean thrown) {
        LivingEntity e = held();
        if (e == null) {
            return;
        }
        Vec3 at = e.position();
        open = true;
        ejectPassengers();
        open = false;
        if (e instanceof ServerPlayer p) {
            p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
        }
        if (thrown) {
            strike(e, 1.1, 2.6, 0.55, false);
            e.fallDistance = 0;
        }
    }

    @Override
    protected void positionRider(Entity e, Entity.MoveFunction move) {
        if (!hasPassenger(e)) {
            return;
        }
        float[] h = species().fxAt(sourceClip() + "@paume", sourceTime(0));
        Vec3 p = h == null ? position().add(ahead(yBodyRot).scale(1.4)).add(0, 1.4, 0) : fxWorld(h, yBodyRot)[0].add(0, -e.getBbHeight() * 0.72, 0);
        move.accept(e, p.x, p.y, p.z);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().isEmpty();
    }

    /** Nobody slips out of his hand by crouching (a second and a quarter at most). */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "behemothmoon")
    public static final class Hand {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void mount(net.minecraftforge.event.entity.EntityMountEvent e) {
            if (e.isDismounting() && e.getEntityBeingMounted() instanceof ChefDesLegions c && c.isAlive() && e.getEntityMounting() instanceof Player p && p.isAlive() && p.isShiftKeyDown() && !c.open && c.doing("poigne")) {
                e.setCanceled(true);
            }
        }
    }

    // ------------------------------------------------------------------ the fire

    /** The lot's three crescents: where the arc is after dt ticks (its own unit). */
    public static Vec3 crescent(int j, double dt, double a) {
        double slope = j == 0 ? -0.28 : 0.32, u = Mth.clamp(dt / 4.8, 0, 1);
        Vec3 axis = j == 2 ? new Vec3(0, 1, 0) : new Vec3(1, slope, 0).normalize();
        double r = (j == 2 ? 59 : 41) * (0.53 + 0.49 * u * u * (3 - 2 * u));
        return new Vec3(-6, j == 2 ? 56 : 38, 93 + 20.1 * dt + r * (Math.cos(a) - 0.62)).add(axis.scale(r * Math.sin(a)));
    }

    public static final float[] SALVE = {0.46F, 0.98F, 1.46F};
    /** How long a crescent flies, in ticks of the lot. */
    public static final double FLIGHT = 28;
    /** Where each left from, and which way (the client draws them from it: kept on both sides by the clip's own clock). */
    private Beat crescents() {
        return new Beat() {
            final Vec3[] from = new Vec3[3];
            final float[] way = new float[3];
            final List<Set<Integer>> hits = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());

            @Override
            void reset() {
                for (int i = 0; i < 3; i++) {
                    from[i] = null;
                    hits.get(i).clear();
                }
            }

            @Override
            void tick(float before, float now) {
                for (int j = 0; j < 3; j++) {
                    double q = (now - SALVE[j]) * 20;
                    if (q < 0 || q > FLIGHT) {
                        continue;
                    }
                    if (from[j] == null) {
                        from[j] = position();
                        way[j] = aim;
                        BMNetwork.valSpell(ChefDesLegions.this, 30 + j, List.of(phase()), List.of(from[j], new Vec3(aim, 0, 0)));
                    }
                    for (int i = -6; i <= 6; i++) {
                        double a = 1.41 * i / 6;
                        Vec3 p = local2(crescent(j, Math.max(0, q - 1), a), from[j], way[j]), r = local2(crescent(j, q, a), from[j], way[j]);
                        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(p, r).inflate(0.6), ChefDesLegions.this::enemy)) {
                            if (hits.get(j).contains(e.getId()) || !LegionBrain.clear(level(), from[j].add(0, 1.5, 0), e.getEyePosition(), ChefDesLegions.this)) {
                                continue;
                            }
                            hits.get(j).add(e.getId());
                            strikeFrom(from[j], e, 0.95, 0.8, 0.2, false);
                            e.setSecondsOnFire(4);
                        }
                    }
                }
            }
        };
    }

    public static Vec3 local2(Vec3 v, Vec3 from, float yaw) {
        return local(v.x, v.y, v.z, from, yaw);
    }

    /** How far the breath reaches at this moment of the clip (0..1 of BREATH). */
    public static final double BREATH = 13.0;

    public static float jet(float t) {
        return Mth.clamp((t - 0.55F) / 0.32F, 0, 1);
    }

    /** The dragon of his pauldron: a cone of fire that a wall stops; he turns slowly behind it. */
    private Beat breath() {
        return during(0.55F, 2.35F, (before, now) -> {
            LivingEntity t = getTarget();
            if (t != null) {
                aim = Mth.approachDegrees(aim, yawTo(t.position()), 2.1F + 0.4F * phase());
            }
            if ((int) (now * 20) % 5 != 0) {
                return;
            }
            Vec3 f = ahead(aim), a = position().add(0, 2.7, 0).add(f.scale(0.9));
            double far = BREATH * jet(now);
            for (LivingEntity e : around(BREATH + 2)) {
                Vec3 v = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(a);
                double z = v.x * f.x + v.z * f.z, x = Math.abs(v.x * f.z - v.z * f.x) - e.getBbWidth() * 0.5;
                if (z < 0.4 || z > far || x > 0.5 + z * 0.24 || Math.abs(v.y + z * 0.14) > 1.6 + z * 0.12
                        || !LegionBrain.clear(level(), a, e.position().add(0, e.getBbHeight() * 0.5, 0), this)) {
                    continue;
                }
                strike(e, 0.42, 0.22, 0.02, false);
                e.setSecondsOnFire(5);
            }
        });
    }

    /** Where the dragon falls: settled as it leaves his shoulder. */
    private Beat beast() {
        return new Beat() {
            Vec3 mark;
            boolean done;

            @Override
            void reset() {
                mark = null;
                done = false;
            }

            @Override
            void tick(float before, float now) {
                if (!(level() instanceof ServerLevel w)) {
                    return;
                }
                if (now >= 0.95F && mark == null) {
                    LivingEntity t = getTarget();
                    Vec3 p = t == null ? position().add(ahead(aim).scale(10)) : t.position().add((t.getX() - t.xo) * 6, 0, (t.getZ() - t.zo) * 6);
                    var g = w.clip(new ClipContext(p.add(0, 1.5, 0), p.add(0, -12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ChefDesLegions.this));
                    mark = g.getType() == HitResult.Type.MISS ? p : g.getLocation();
                    BMNetwork.valSpell(ChefDesLegions.this, 33, List.of(phase()), List.of(mark));
                }
                if (mark != null && !done && now >= 1.92F) {
                    done = true;
                    BMNetwork.shake(w, mark, 22, 2.4F, 14);
                    for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(mark, mark).inflate(4.4, 3, 4.4), ChefDesLegions.this::enemy)) {
                        double d = e.position().subtract(mark).horizontalDistance() - e.getBbWidth() * 0.5;
                        if (d < 4.2) {
                            strikeFrom(mark, e, d < 2 ? 1.5 : 1.0, 1.0, 0.5, d < 2);
                            e.setSecondsOnFire(5);
                        }
                    }
                }
            }
        };
    }

    /** The Eclipse: he rises before a black sun, and comes down; three waves to be jumped. */
    private Beat hover() {
        return new Beat() {
            double y0;
            boolean up;

            @Override
            void reset() {
                up = false;
            }

            @Override
            void tick(float before, float now) {
                if (!up) {
                    up = true;
                    y0 = getY();
                }
                if (now > 2.85F) {
                    setNoGravity(false);
                    return;
                }
                float[] r = species().fxAt("chef.eclipse@racine", now);
                setNoGravity(true);
                setDeltaMovement(Vec3.ZERO);
                fallDistance = 0;
                if (r != null) {
                    ChefDesLegions.this.move(MoverType.SELF, new Vec3(0, y0 + r[1] - getY(), 0));
                }
            }
        };
    }

    public static final float[] WAVES = {2.78F, 3.06F, 3.34F};

    public static double ring(int i, double dt) {
        if (dt < 0 || dt > 20) {
            return -1;
        }
        return (17 + (205 + 37 * i) * (1 - Math.pow(1 - dt / 20, 2.21))) * U * 1.35;
    }

    private Beat rings() {
        return new Beat() {
            final List<Set<Integer>> hits = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());

            @Override
            void reset() {
                hits.forEach(Set::clear);
            }

            @Override
            void tick(float before, float now) {
                Vec3 c = position().add(ahead(aim).scale(2.6));
                for (int i = 0; i < 3; i++) {
                    double dt = (now - WAVES[i]) * 20, r = ring(i, dt), r0 = Math.max(0, ring(i, Math.max(0, dt - 1)) - 0.5);
                    if (r < 0) {
                        continue;
                    }
                    if (dt < 1 && level() instanceof ServerLevel w) {
                        BMNetwork.shake(w, c, 30, 2.6F, 14);
                    }
                    for (LivingEntity e : around(16)) {
                        Vec3 v = e.position().subtract(c);
                        double d = v.horizontalDistance();
                        if (d <= r + 0.3 && d >= r0 - 0.3 && v.y < 0.7 && v.y > -1.8 && hits.get(i).add(e.getId())) {
                            strikeFrom(c, e, 0.95 + 0.2 * i, 0.7 + 0.3 * i, 0.42, i == 2);
                        }
                    }
                }
            }
        };
    }

    // ------------------------------------------------------------------ the shades of his two arms

    private void shades() {
        if (called || !(level() instanceof ServerLevel w)) {
            return;
        }
        called = true;
        LivingEntity t = getTarget();
        for (int s = -1; s <= 1; s += 2) {
            var type = ModCreatures.TYPES.get(s < 0 ? "ombre_de_korvath" : "ombre_d_ysmera");
            if (type == null || !type.isPresent() || !(type.get().create(w) instanceof OmbreDuBras o)) {
                continue;
            }
            Vec3 p = out(107 * s, 0, 47);
            BlockPos b = BlockPos.containing(p);
            for (int dy = 2; dy >= -3; dy--) {
                if (!w.getBlockState(b.above(dy - 1)).getCollisionShape(w, b.above(dy - 1)).isEmpty() && w.getBlockState(b.above(dy)).getCollisionShape(w, b.above(dy)).isEmpty()) {
                    p = new Vec3(p.x, b.getY() + dy, p.z);
                    break;
                }
            }
            o.moveTo(p.x, p.y, p.z, t == null ? aim : (float) (Mth.atan2(t.getZ() - p.z, t.getX() - p.x) * Mth.RAD_TO_DEG) - 90, 0);
            o.serve(this, t);
            w.addFreshEntity(o);
        }
    }

    // ------------------------------------------------------------------ what he takes

    @Override
    protected float received(DamageSource source, float amount) {
        if (doing("contre") && now() >= 0.06F && now() <= 0.58F && source.getEntity() != null && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)
                && Math.abs(Mth.wrapDegrees(yawTo(source.getEntity().position()) - getYRot())) < 65) {
            level().playSound(null, getX(), getY() + 2, getZ(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, 1.2F);
            if (level() instanceof ServerLevel w) {
                BloodFx.shield(w, position().add(0, 2.4, 0).add(ahead(getYRot()).scale(1.2)), ahead(getYRot()));
            }
            if (++guarded % 3 == 1) {
                voice.again("contre");
            }
            return -1;
        }
        return amount;
    }

    @Override
    protected void leave() {
        super.leave();
        if (!level().isClientSide) {
            release(false);
        }
    }

    @Override
    protected void giveUp() {
        release(false);
        called = false;
        super.giveUp();
    }

    @Override
    public void die(DamageSource source) {
        release(false);
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide) {
            if (deathTime == 26) {
                voice.once("mort1");
            }
            if (deathTime == 66) {
                voice.once("mort2");
            }
            if (deathTime == 74) {
                dev.behemothmoon.boussole.Boussole.tomber(this); // the compass that leads to his father
            }
        }
        super.tickDeath();
    }

    /** His mantle, his sword, his fire reach far past his body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        boolean calm = clip().equals("chef.garde") || clip().equals("chef.en_garde") || clip().equals("chef.marche") || clip().equals("chef.course");
        return getBoundingBox().inflate(calm ? 5 : 26);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("ChefCalled", called);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        called = t.getBoolean("ChefCalled");
    }
}
