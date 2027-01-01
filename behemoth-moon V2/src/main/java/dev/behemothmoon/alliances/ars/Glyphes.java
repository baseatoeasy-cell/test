package dev.behemothmoon.alliances.ars;

import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellSchools;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAOE;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentDampen;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Set;

/** v2.49.0 - three glyphs of Ars Nouveau, one for each people: the seal of blood, the light of jade, the lunar tide. */
public final class Glyphes {

    private Glyphes() {
    }

    public static void enregistrer() {
        GlyphRegistry.registerSpell(new Sang());
        GlyphRegistry.registerSpell(new Jade());
        GlyphRegistry.registerSpell(new Maree());
    }

    private static void poudre(ServerLevel w, Vec3 at, float r, float g, float b, int n, double d) {
        w.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), 1.5F), at.x, at.y, at.z, n, d, d, d, 0.02);
    }

    private static void lance(LivingEntity who) {
        if (who instanceof ServerPlayer p) {
            ModTriggers.award(p, "glyphe_de_behemoon");
        }
    }

    /** The common ground of the three. */
    private abstract static class Glyphe extends AbstractEffect implements IDamageEffect {
        private final int mana;
        private final String livre;

        Glyphe(String id, String nom, int mana, String livre) {
            super(BehemothMoon.id(id), nom);
            this.mana = mana;
            this.livre = livre;
        }

        @Override
        protected int getDefaultManaCost() {
            return mana;
        }

        @Override
        public SpellTier defaultTier() {
            return SpellTier.THREE;
        }

        @Override
        protected Set<AbstractAugment> getCompatibleAugments() {
            return augmentSetOf(AugmentAmplify.INSTANCE, AugmentDampen.INSTANCE, AugmentAOE.INSTANCE);
        }

        @Override
        public String getBookDescription() {
            return livre;
        }
    }

    /** It bursts the blood of the one it touches, and gives the caster a quarter of it. */
    static final class Sang extends Glyphe {
        Sang() {
            super("glyph_sceau_de_sang", "Blood Seal", 300, "Scarlet Legion: heavy damage to one foe, a quarter of which heals you. Amplify makes it stronger.");
        }

        @Override
        public void onResolveEntity(EntityHitResult hit, Level l, LivingEntity who, SpellStats st, SpellContext c, SpellResolver r) {
            if (!(l instanceof ServerLevel w) || !(hit.getEntity() instanceof LivingEntity e)) {
                return;
            }
            float avant = e.getHealth();
            e.invulnerableTime = 0;
            if (attemptDamage(l, who, st, c, r, e, buildDamageSource(l, who), (float) (40 + 15 * st.getAmpMultiplier()))) {
                who.heal(Math.min(20, Math.max(0, avant - e.getHealth()) * 0.25F));
                poudre(w, e.position().add(0, e.getBbHeight() * 0.6, 0), 0.75F, 0.03F, 0.1F, 40, 0.4);
                w.sendParticles(ParticleTypes.CRIMSON_SPORE, e.getX(), e.getY(0.6), e.getZ(), 20, 0.3, 0.4, 0.3, 0.02);
                w.playSound(null, e.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
                lance(who);
            }
        }

        @Override
        protected Set<SpellSchool> getSchools() {
            return setOf(SpellSchools.ELEMENTAL_FIRE);
        }
    }

    /** It heals whoever it touches, and those of his side around him, and takes away what weighs on them. */
    static final class Jade extends Glyphe {
        Jade() {
            super("glyph_lumiere_de_jade", "Jade Light", 250, "The Vale: heals the target and the players around it, and removes their harmful effects. Amplify heals more, AOE reaches further.");
        }

        @Override
        public void onResolve(HitResult hit, Level l, LivingEntity who, SpellStats st, SpellContext c, SpellResolver r) {
            if (!(l instanceof ServerLevel w)) {
                return;
            }
            Vec3 at = hit.getLocation();
            float k = (float) (10 + 4 * st.getAmpMultiplier());
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(3.5 + 2 * st.getAoeMultiplier()))) {
                if (!(e instanceof Player) && !(hit instanceof EntityHitResult h && h.getEntity() == e) || e.isInvertedHealAndHarm()) {
                    continue;
                }
                e.heal(k);
                for (MobEffect x : e.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(x -> x.getCategory() == MobEffectCategory.HARMFUL).toList()) {
                    e.removeEffect(x);
                }
                e.clearFire();
                boolean lui = e == who; // (on the caster, at his feet: not in his eyes)
                poudre(w, e.position().add(0, lui ? 0.15 : e.getBbHeight() * 0.6, 0), 0.35F, 0.95F, 0.72F, lui ? 12 : 24, lui ? 0.15 : 0.4);
                w.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), lui ? e.getY() + 0.1 : e.getY(0.6), e.getZ(), lui ? 5 : 10, 0.4, lui ? 0.1 : 0.5, 0.4, 0);
            }
            w.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.8F);
            lance(who);
        }

        @Override
        protected Set<SpellSchool> getSchools() {
            return setOf(SpellSchools.ELEMENTAL_WATER, SpellSchools.ABJURATION);
        }
    }

    /** The tide goes out - they are drawn to the point - and comes back upon them. */
    static final class Maree extends Glyphe {
        Maree() {
            super("glyph_maree_lunaire", "Lunar Tide", 350, "The Crescent: draws every foe around to the point struck, then breaks on them and slows them. Amplify strikes harder, AOE reaches further.");
        }

        @Override
        public void onResolve(HitResult hit, Level l, LivingEntity who, SpellStats st, SpellContext c, SpellResolver r) {
            if (!(l instanceof ServerLevel w)) {
                return;
            }
            Vec3 at = hit.getLocation();
            double large = 6 + 2 * st.getAoeMultiplier();
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24;
                w.sendParticles(ParticleTypes.SPLASH, at.x + Math.cos(a) * large, at.y + 0.2, at.z + Math.sin(a) * large, 2, 0.1, 0.1, 0.1, 0);
                poudre(w, at.add(Math.cos(a) * large * 0.6, 0.3, Math.sin(a) * large * 0.6), 0.62F, 0.55F, 0.95F, 1, 0.1);
            }
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(large))) {
                if (e == who || who instanceof Player p && !Pouvoirs.passant(p, e)) {
                    continue;
                }
                e.invulnerableTime = 0;
                attemptDamage(l, who, st, c, r, e, buildDamageSource(l, who), (float) (24 + 10 * st.getAmpMultiplier()));
                Vec3 v = at.subtract(e.position());
                Pouvoirs.pousser(e, v, Pouvoirs.lourd(e) ? 0.15 : Math.min(1.4, v.horizontalDistance() * 0.24), Pouvoirs.lourd(e) ? 0 : 0.25);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), who);
            }
            w.playSound(null, BlockPos.containing(at), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.2F, 0.7F);
            lance(who);
        }

        @Override
        protected Set<SpellSchool> getSchools() {
            return setOf(SpellSchools.ELEMENTAL_WATER);
        }
    }
}
