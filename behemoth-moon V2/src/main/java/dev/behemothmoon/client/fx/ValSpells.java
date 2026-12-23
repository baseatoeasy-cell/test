package dev.behemothmoon.client.fx;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.ValArts;
import dev.behemothmoon.entity.ValBolt;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * v2.35.0 - the light of the Val soldiers' spells, drawn after the film's own code (ChatGPT's lot V3: Source/energy.py):
 * the healer's threads and garden circle, the mage's open book, its three prisms, the crystal fault, the prism ray and the
 * step of mist. Each spell is one message of the server; where hands, staff and book are comes from the clip under way.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class ValSpells {

    private static final int ICE = 0x54CBFF, SPRING = 0x59FF9D, MINT = 0xCAFF98, GOLD = 0xFFCE60, VIOLET = 0xB1A2FF, PALE = 0xA4ECFF;
    private static final float[] LIFE = {3.3F, 3.7F, 3.2F, 3.6F, 3.6F, 1.7F};
    private static final String[] CLIP = {"soin", "aura", "eclats", "geode", "prisme", ""};
    private static final int[] CRYSTAL = {0x2267B0, 0x247DB5, 0x28A2CE, 0x59C1E4, 0x288DE6, 0x70E7FF, 0xFFFFFF};

    private static final class Spell {
        final BMNetwork.ValSpell m;
        float fade = 1.0F;
        double last;

        Spell(BMNetwork.ValSpell m) {
            this.m = m;
        }
    }

    private record Shard(Vec3 at, double from, long seed) {
    }

    private static final List<Spell> SPELLS = new ArrayList<>();
    private static final List<Shard> SHARDS = new ArrayList<>();

    private ValSpells() {
    }

    public static void begin(BMNetwork.ValSpell m) {
        if (m.kind() >= 40) {
            EclipseDeThalven.begin(m); // v2.36.0 - Thalven's
        } else if (m.kind() >= 30) {
            FeuDuChef.begin(m); // v2.36.0 - the Lord of the Legions'
        } else if (m.kind() >= 10) {
            YsmeraMagic.begin(m); // hers
        } else {
            SPELLS.add(new Spell(m));
        }
    }

    public static void shatter(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && SHARDS.size() < 64) {
            SHARDS.add(new Shard(at, mc.level.getGameTime() + mc.getFrameTime(), mc.level.random.nextLong()));
        }
    }

    /** Spells drawn at this moment (the CI counts them). */
    public static int active() {
        return SPELLS.size();
    }

    @SubscribeEvent
    public static void out(ClientPlayerNetworkEvent.LoggingOut e) {
        SPELLS.clear();
        SHARDS.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SPELLS.clear();
            return;
        }
        float partial = e.getPartialTick();
        double now = mc.level.getGameTime() + partial;
        List<ValBolt> flying = new ArrayList<>();
        for (Entity x : mc.level.entitiesForRendering()) {
            if (x instanceof ValBolt b && b.kind() == ValBolt.SHARD) {
                flying.add(b);
            }
        }
        if (SPELLS.isEmpty() && SHARDS.isEmpty() && flying.isEmpty()) {
            return;
        }
        Vec3 cam = e.getCamera().getPosition();
        Vector3f left = e.getCamera().getLeftVector();
        // (each of the two passes fills its own buffer; the glows are added over the boxes)
        var own = net.minecraft.client.renderer.MultiBufferSource.immediateWithBuffers(java.util.Map.of(LightPart.Type.SOLID, SOLID, LightPart.Type.GLOW, GLOW), SPARE);
        LightPart g = new LightPart(own.getBuffer(LightPart.Type.SOLID), own.getBuffer(LightPart.Type.GLOW), e.getPoseStack().last().pose(),
                new Vector3f(left).negate(), new Vector3f(e.getCamera().getUpVector()));
        for (Iterator<Spell> it = SPELLS.iterator(); it.hasNext(); ) {
            Spell s = it.next();
            float t = (float) ((now - s.m.start()) / 20.0);
            Entity who = mc.level.getEntity(s.m.caster());
            BehemoonCreature c = who instanceof BehemoonCreature b ? b : null;
            if (t > LIFE[s.m.kind()] || t < -2 || s.fade <= 0.01F || c == null && s.m.kind() != ValArts.GEODE && s.m.kind() != ValArts.BRUME) {
                it.remove();
                continue;
            }
            // broken off: its light goes out in a quarter of a second
            String clip = CLIP[s.m.kind()];
            boolean still = c != null && c.isAlive() && clip.equals(c.clip());
            if (!clip.isEmpty() && s.m.kind() != ValArts.GEODE && t > 0.3F && !still) {
                s.fade -= (float) Math.min(1.0, (now - s.last) / 5.0);
            }
            s.last = now;
            g.fade = Math.max(0, s.fade);
            draw(g, mc, s, c, t, partial, cam);
        }
        g.fade = 1;
        for (Iterator<Shard> it = SHARDS.iterator(); it.hasNext(); ) {
            Shard s = it.next();
            float k = (float) ((now - s.from) / 20.0 / 0.55);
            if (k >= 1) {
                it.remove();
            } else {
                g.burst(s.at.subtract(cam), ICE, Math.max(0, k), 1.27F, s.seed);
            }
        }
        for (ValBolt b : flying) {
            Vec3 p = b.getPosition(partial).subtract(cam), d = b.getDeltaMovement();
            Matrix3f m = facing(d).rotateX(90 * Mth.DEG_TO_RAD);
            g.gem(p, 1.25F, m, ICE);
            g.light(p, ICE, 12, 0.9F);
            Vec3 back = d.normalize().scale(-1);
            for (int i = 0; i < 10; i++) {
                g.line(i < 3 ? LightPart.WHITE : ICE, p.add(back.scale(i * 0.16)), p.add(back.scale((i + 1) * 0.16)), 0.8F * (1 - i / 10F));
            }
        }
        own.endBatch(LightPart.Type.SOLID);
        own.endBatch(LightPart.Type.GLOW);
    }

    private static final com.mojang.blaze3d.vertex.BufferBuilder SOLID = new com.mojang.blaze3d.vertex.BufferBuilder(1 << 18);
    private static final com.mojang.blaze3d.vertex.BufferBuilder GLOW = new com.mojang.blaze3d.vertex.BufferBuilder(1 << 18);
    private static final com.mojang.blaze3d.vertex.BufferBuilder SPARE = new com.mojang.blaze3d.vertex.BufferBuilder(256);

    /** The frame of a direction: +Z along it, +Y as high as it can. */
    static Matrix3f facing(Vec3 d) {
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        return new Matrix3f().rotateY((float) Math.atan2(d.x, d.z)).rotateX((float) -Math.atan2(d.y, flat));
    }

    /** A point of the caster's clip (hand, staff, book), relative to the camera. */
    private static Vec3 of(BehemoonCreature c, String track, float t, float partial, Vec3 cam) {
        float[] l = c.species().fxAt(track, t);
        if (l == null) {
            return c.getPosition(partial).add(0, c.getBbHeight() * 0.6, 0).subtract(cam);
        }
        float yaw = Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot) * Mth.DEG_TO_RAD;
        float k = Mth.cos(yaw), n = Mth.sin(yaw);
        return c.getPosition(partial).add(l[0] * k - l[2] * n, l[1], l[0] * n + l[2] * k).subtract(cam);
    }

    private static Vec3 lift(Vec3 p, double px) {
        return p.add(0, px / 16.0, 0);
    }

    private static void draw(LightPart g, Minecraft mc, Spell s, BehemoonCreature c, float t, float partial, Vec3 cam) {
        switch (s.m.kind()) {
            case ValArts.SOIN, ValArts.AURA -> heal(g, mc, s, c, t, partial, cam);
            case ValArts.ECLATS -> {
                book(g, c, "eclats", t, 2.5F, 3.1F, partial, cam);
                Vec3 hand = of(c, "eclats@main", t, partial, cam);
                Matrix3f body = LightPart.y(-Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot));
                for (int i = 0; i < 3; i++) {
                    if (t < 1.16F + i * 0.265F) {
                        float f = LightPart.ease(t, 0.47F + i * 0.09F, 0.86F + i * 0.08F);
                        Vec3 p = hand.add(LightPart.at(body, (i - 1) * 3, 7.8F - Math.abs(i - 1) * 1.6F, 1));
                        g.gem(p, 1.25F * f, LightPart.y(53 * t).rotateX(18 * (1 - i) * Mth.DEG_TO_RAD), ICE);
                        g.light(p, ICE, 10, f * 0.84F);
                    }
                }
            }
            case ValArts.GEODE -> geode(g, s, c, t, partial, cam);
            case ValArts.PRISME -> prism(g, mc, s, c, t, partial, cam);
            default -> {
                warp(g, s.m.where().get(0).subtract(cam), t + 0.35F);
                warp(g, s.m.where().get(1).subtract(cam), t + 0.05F);
            }
        }
    }

    private static void heal(LightPart g, Minecraft mc, Spell s, BehemoonCreature c, float t, float partial, Vec3 cam) {
        boolean big = s.m.kind() == ValArts.AURA;
        String clip = big ? "aura" : "soin";
        float amp = LightPart.gate(t, 0.01F, 0.95F, 2.35F, big ? 3.54F : 3.16F);
        Vec3 feet = c.getPosition(partial).subtract(cam);
        g.ring(lift(feet, 0.4), 11 + 1.12F * amp, SPRING, (0.21F + amp * 0.11F) * amp, 48, 0, null);
        if (amp <= 0.01F) {
            return;
        }
        Vec3 src = of(c, clip + "@main", t, partial, cam), top = of(c, clip + "@pointe", t, partial, cam);
        g.light(top, SPRING, 16, amp);
        g.light(src, SPRING, 14, 0.9F * amp);
        for (int k = 0; k < 2; k++) {
            float ph = k * Mth.PI;
            g.ribbon(d -> top.scale(1 - d).add(src.scale(d)).add(new Vec3(3 * Mth.cos(d * 9 + ph), 2.3 * Mth.sin(6 * d), 3 * Mth.sin(9 * d + ph)).scale(Mth.sin(d * Mth.PI) / 16)),
                    Math.min(t, 1.58F), 0.56F, 0.41F, SPRING, 18);
        }
        g.star(src, 1.54F * amp, SPRING, LightPart.y(211 * t));
        List<Entity> whom = new ArrayList<>();
        if (big) {
            var care = c.species().behavior.has("care") ? c.species().behavior.getAsJsonObject("care") : null;
            float radius = care != null && care.has("radius") ? care.get("radius").getAsFloat() : 4.5F, wide = radius / 2.25F;
            float r = radius * 16 * LightPart.ease(t, 0.57F, 1.51F);
            for (int n = 0; n < 2; n++) {
                g.ring(lift(feet, 0.6 + n * 0.15), r * (1 - n * 0.092F), n == 0 ? SPRING : MINT, 0.42F * amp, 72, n * 6 + t * 20, null);
            }
            for (int n = 0; n < 12; n++) {
                Matrix3f u = LightPart.y(n * 30 + 26 * t);
                g.box(GOLD, feet.add(LightPart.at(u, 0, 0.9F, r * 0.952F)), 2.6F * amp, 0.25F, 2.6F * amp, new Matrix3f(u).rotateY(Mth.PI / 4));
            }
            for (int n = 0; n < 4; n++) {
                int q = n;
                g.ribbon(u -> feet.add(LightPart.at(LightPart.y(220 * u + 90 * q), 0, 3.25F + 3.1F * Mth.sin(6 * u), (8 + 13 * Math.min(u, 1.8F)) * wide)), t - 0.65F, 0.32F, 0.4F * amp, SPRING, 11);
            }
            whom.addAll(mc.level.getEntities((Entity) null, c.getBoundingBox().inflate(radius, 3, radius),
                    x -> x instanceof net.minecraft.world.entity.LivingEntity l && l.isAlive() && x.distanceToSqr(c) <= radius * radius
                            && (x instanceof net.minecraft.world.entity.player.Player || dev.behemothmoon.creature.RoyalGuard.friend(x))));
        } else {
            for (int id : s.m.whom()) {
                Entity x = mc.level.getEntity(id);
                if (x != null) {
                    whom.add(x);
                }
            }
        }
        for (int k = 0; k < whom.size(); k++) {
            Entity x = whom.get(k);
            Vec3 p = x.getPosition(partial).subtract(cam);
            Vec3 end = p.add(0, x.getBbHeight() * 0.55, 0);
            float wide = Math.max(1, x.getBbWidth() / 0.6F);
            float d = t - (big ? 1.17F + 0.08F * k : 1.14F);
            if (!big) {
                for (int h = -1; h <= 1; h += 2) {
                    g.arc(src, end, d / 0.76F, SPRING, new Vec3(3 * h, 6 + h * 2, 0).scale(1 / 16.0), 0.61F);
                }
            }
            float effect = LightPart.gate(d, big ? 0.36F : 0.64F, big ? 0.7F : 0.84F, 1.51F, big ? 2.15F : 2.01F);
            if (effect <= 0) {
                continue;
            }
            g.light(end, SPRING, 23 * wide, 0.6F * effect);
            g.ring(lift(p, 1 + 4 * effect), 9 * effect * wide, SPRING, 0.4F * effect, 36, 65 * t, null);
            for (int i = 0; i < 5; i++) {
                Vec3 at = p.add(LightPart.at(LightPart.y(i * 72 + t * 41), 0, 8 + (d * 12 + i * 4) % 19, 9.67F * wide));
                float size = (1 + 0.3F * Mth.sin(t * 9 + i)) * effect;
                Matrix3f m = LightPart.y(-50);
                g.box(SPRING, at, size * 0.85F, size * 3.1F, size * 0.67F, m);
                g.box(0xA3FFB2, at, size * 3.1F, size * 0.85F, size * 0.65F, m);
            }
        }
    }

    /** The mage's book opens: a double lozenge of light and four rising glyphs over its pages. */
    private static void book(LightPart g, BehemoonCreature c, String clip, float t, float a, float b, float partial, Vec3 cam) {
        float op = LightPart.gate(t, 0.11F, 0.73F, a, b);
        if (op <= 0.01F) {
            return;
        }
        Vec3 mid = of(c, clip + "@livre", t, partial, cam);
        g.light(mid, ICE, 16, op * 0.86F);
        for (int i = 0; i < 2; i++) {
            g.ring(lift(mid, 0.4 + i * 1.04), op * (3.02F - i), ICE, op * 0.18F, 4, t * 86 + i * 45, null);
        }
        for (int i = 0; i < 4; i++) {
            float d = (t + i * 0.25F) % 1;
            float z = 0.33F * Mth.sin(d * Mth.PI) * op;
            g.box(PALE, mid.add(LightPart.at(LightPart.y(i * 90 + t * 99), 0, 4.29F * d, 2.9F)), z, z, z, LightPart.y(t * 88));
        }
    }

    private static void geode(LightPart g, Spell s, BehemoonCreature c, float t0, float partial, Vec3 cam) {
        float t = t0 + 1.03F; // the message leaves as the fault opens
        if (c != null && "geode".equals(c.clip())) {
            book(g, c, "geode", t, 2.5F, 3.1F, partial, cam);
        }
        List<Vec3> w = s.m.where();
        for (int i = 0; i < w.size(); i++) {
            Vec3 here = w.get(i).subtract(cam);
            float y = LightPart.gate(t, 1.03F + 0.086F * i, 1.2F + 0.086F * i, 2.6F + 0.065F * i, 3.1F + 0.05F * i);
            if (y > 0) {
                g.ring(lift(here, 0.4), 13 * Mth.sqrt(y), ICE, 0.42F * y, 6, 60 * t, null);
                for (int q = 0; q < 3; q++) {
                    float k0 = q == 0 ? 1.45F : 0.85F;
                    Matrix3f m = LightPart.y(q * 120 + i * 47).rotateZ((i % 2 == 0 ? 1 : -1) * (7 + i + q * 9) * Mth.DEG_TO_RAD).rotateX((14 + q * 6) * Mth.DEG_TO_RAD);
                    Vec3 foot = here.add(LightPart.at(LightPart.y(q * 120 + i * 47), 0, 0, q == 0 ? 0 : 6));
                    float h = (1.9F + i * 0.2F) * k0;
                    for (int k = 0; k < 7; k++) {
                        float sz = (k < 4 ? 3.27F : 3.27F - (k - 3) * 0.86F) * (1 + i * 0.047F) * k0;
                        g.box(CRYSTAL[k], foot.add(LightPart.at(m, 0, y * (k + 0.5F) * h, 0)), sz, y * h + 0.04F, sz, new Matrix3f(m).rotateY(Mth.PI / 4));
                    }
                }
                g.light(lift(here, 12), ICE, 24, y * 0.5F);
            }
            g.burst(lift(here, 3), ICE, (t - 1.11F - i * 0.086F) / 0.41F, 1.1F, i + 54);
        }
    }

    private static void prism(LightPart g, Minecraft mc, Spell s, BehemoonCreature c, float t, float partial, Vec3 cam) {
        book(g, c, "prisme", t, 2.9F, 3.5F, partial, cam);
        float amp = LightPart.gate(t, 0.65F, 1.32F, 2.62F, 3.15F), q = LightPart.gate(t, 1.38F, 1.52F, 2.29F, 2.55F);
        if (amp <= 0.01F) {
            return;
        }
        Vec3 hand = of(c, "prisme@main", t, partial, cam);
        Entity x = s.m.whom().isEmpty() ? null : mc.level.getEntity(s.m.whom().get(0));
        Vec3 focus = x != null ? x.getPosition(partial).add(0, x.getBbHeight() * 0.55, 0).subtract(cam)
                : hand.add(Vec3.directionFromRotation(0, Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot)).scale(8));
        Vec3 dir = focus.subtract(hand).normalize();
        Vec3 center = hand.add(dir.scale(9 / 16.0));
        Matrix3f m = facing(dir), flat = new Matrix3f(m).rotateX(Mth.HALF_PI);
        for (int k = 0; k < 3; k++) {
            g.ring(center, amp * (7.58F + k), k == 1 ? VIOLET : ICE, amp * 0.34F, k == 2 ? 36 : 3, t * (k != 1 ? 1 : -1) * 76, flat);
            Matrix3f z = new Matrix3f(m).rotateZ((76 * t + 120 * k) * Mth.DEG_TO_RAD);
            g.gem(center.add(LightPart.at(z, 7.58F * amp, 0, 0)), amp * 0.66F, z, ICE);
        }
        g.light(center, ICE, 16, amp * 0.84F);
        g.star(center, amp * (1.7F + Mth.sin(t * 16) * 0.76F), LightPart.WHITE, m);
        if (q <= 0.01F) {
            return;
        }
        var hit = mc.level.clip(new ClipContext(center.add(cam), focus.add(cam), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c));
        Vec3 stop = hit.getType() == HitResult.Type.MISS ? focus : hit.getLocation().subtract(cam);
        Vec3 end = center.add(stop.subtract(center).scale(LightPart.ease(t, 1.4F, 1.61F)));
        g.line(LightPart.WHITE, center, end, q * 1.9F);
        float turns = 13 * (float) Math.max(1, center.distanceTo(end) / 3.0);
        int parts = (int) Mth.clamp(center.distanceTo(end) * 6, 27, 90);
        for (int n = 0; n < 3; n++) {
            float ph = Mth.TWO_PI * n / 3 - t * 24;
            g.ribbon(u -> center.add(end.subtract(center).scale(u)).add(LightPart.at(m, Mth.sin(u * turns + ph), Mth.cos(u * turns + ph), 0).scale(Mth.sin(u * Mth.PI) * q * 2.7F)),
                    1, 1, 0.8F * q, n == 1 ? 0xA988FF : ICE, parts);
        }
        g.star(end, 3.4F * q, LightPart.WHITE, LightPart.y(180 * t));
        g.light(end, ICE, 20, q);
        for (int i = 0; i < 4; i++) {
            g.burst(end, ICE, (t - 1.57F - i * 0.23F) / 0.47F, 1.23F, i + 8);
        }
    }

    private static void warp(LightPart g, Vec3 loc, float z) {
        for (int sign = -1; sign <= 1; sign += 2) {
            for (int i = 0; i < 3; i++) {
                float u = z * 0.62F + i * 0.148F;
                if (u > 0 && u < 1) {
                    g.ring(lift(loc, 1 + u * 34), (7 + 3 * Mth.sin(Mth.PI * u)) * (float) Math.pow(Mth.sin(Mth.PI * u), 0.33), ICE, 0.45F, 8, sign * z * 180 + 30 * i, null);
                    g.box(LightPart.WHITE, lift(loc, 1 + u * 34), 0.43F, 0.17F, 8, LightPart.y(160 * z));
                }
            }
        }
        float out = 1 - Mth.clamp((z - 1.2F) / 0.4F, 0, 1);
        g.light(lift(loc, 17), ICE, 22, Mth.sin(Mth.PI * Mth.clamp(z / 1.6F, 0, 1)));
        for (int k = 0; k < 12; k++) {
            float u = (0.078F * k + z * 0.91F) % 1;
            float w = Mth.sin(Mth.PI * u) * out;
            g.box(ICE, loc.add(LightPart.at(LightPart.y(k * 30 + z * 160), 0, 33 * u, 9.6F + 1.17F * Mth.sin(k))), 0.52F * w, 3 * w, 0.51F * w, null);
        }
    }
}
