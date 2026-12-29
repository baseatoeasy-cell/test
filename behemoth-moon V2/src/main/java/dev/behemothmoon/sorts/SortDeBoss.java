package dev.behemothmoon.sorts;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.heritage.Pouvoirs;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.46.0 - the five bosses' spells, for Iron's Spells 'n Spellbooks (3.16.3, as in the pack): real spells of that mod, of its schools, with its
 * mana, its spell power, its spell books. Never found in a chest nor made at the scroll forge: the scroll is made of what the boss leaves.
 */
public abstract class SortDeBoss extends AbstractSpell {

    /** At the first level, and what each level more adds (before the spell power of whoever casts it). */
    static final int FORCE = 200, PLUS = 80;

    public final Tenue tenue;
    private final ResourceLocation id;
    private final DefaultConfig conf;
    private final double large;
    private final int coups;

    /** large: how wide (0: a single prey); coups: in how many blows. */
    SortDeBoss(Tenue t, String nom, ResourceLocation ecole, int mana, int recharge, int temps, double large, int coups) {
        tenue = t;
        id = BehemothMoon.id(nom);
        this.large = large;
        this.coups = coups;
        conf = new DefaultConfig().setMinRarity(SpellRarity.LEGENDARY).setSchoolResource(ecole).setMaxLevel(3).setCooldownSeconds(recharge).setAllowCrafting(false).build();
        baseSpellPower = FORCE;
        spellPowerPerLevel = PLUS;
        baseManaCost = mana;
        manaCostPerLevel = mana / 4;
        castTime = temps;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return id;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return conf;
    }

    @Override
    public CastType getCastType() {
        return castTime > 0 ? CastType.LONG : CastType.INSTANT;
    }

    @Override
    public boolean allowLooting() {
        return false;
    }

    @Override
    public boolean allowCrafting() {
        return false;
    }

    @Override
    public boolean requiresLearning() {
        return false;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return castTime > 0 ? SpellAnimations.ANIMATION_LONG_CAST : SpellAnimations.SLASH_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return castTime > 0 ? SpellAnimations.ANIMATION_LONG_CAST_FINISH : super.getCastFinishAnimation();
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int level, LivingEntity who) {
        List<MutableComponent> l = new ArrayList<>();
        l.add(Component.translatable("behemothmoon.sort." + id.getPath()));
        String d = Utils.stringTruncation(getSpellPower(level, who) / coups, 0);
        l.add(coups > 1 ? Component.translatable("behemothmoon.sort.degats.fois", d, coups) : Component.translatable("behemothmoon.sort.degats", d));
        if (large > 0) {
            l.add(Component.translatable("behemothmoon.sort.large", Utils.stringTruncation(large, 0)));
        }
        return l;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity who, MagicData data) {
        if (tenue == Tenue.YSMERA && who instanceof ServerPlayer p && Pouvoirs.viseePar(p, 28) == null) {
            p.displayClientMessage(Component.translatable("behemothmoon.sort.personne").withStyle(ChatFormatting.RED), true);
            return false;
        }
        return super.checkPreCastConditions(level, spellLevel, who, data);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity who, CastSource source, MagicData data) {
        if (who instanceof ServerPlayer p) {
            float force = getSpellPower(spellLevel, p);
            Pouvoirs.sort(p, tenue, large, (e, part) -> DamageSources.applyDamage(e, force * part, getDamageSource(p).setIFrames(0)));
            ModTriggers.award(p, "sort_de_boss");
            if (Pouvoirs.cocher(p, "sorts_vus", tenue.ordinal()) == 31) {
                ModTriggers.award(p, "cinq_sorts");
            }
        }
        super.onCast(level, spellLevel, who, source, data);
    }

    // ------------------------------------------------------------------ the five (each its own class: the mod looks for them by their mark)

    @AutoSpellConfig
    public static final class Lune extends SortDeBoss {
        public Lune() {
            super(Tenue.THALVEN, "thalven_moon", SchoolRegistry.ENDER_RESOURCE, 150, 20, 20, 5, 1);
        }
    }

    @AutoSpellConfig
    public static final class Verdict extends SortDeBoss {
        public Verdict() {
            super(Tenue.KORVATH, "korvath_verdict", SchoolRegistry.EVOCATION_RESOURCE, 180, 25, 20, 6, 1);
        }
    }

    @AutoSpellConfig
    public static final class Rayon extends SortDeBoss {
        public Rayon() {
            super(Tenue.YSMERA, "ysmera_ray", SchoolRegistry.BLOOD_RESOURCE, 150, 20, 20, 0, 6);
        }
    }

    @AutoSpellConfig
    public static final class Croissants extends SortDeBoss {
        public Croissants() {
            super(Tenue.LEGION, "legion_crescents", SchoolRegistry.FIRE_RESOURCE, 200, 25, 0, 0, 3);
        }
    }

    @AutoSpellConfig
    public static final class SoleilNoir extends SortDeBoss {
        public SoleilNoir() {
            super(Tenue.KHAR_ZUUL, "khar_zuul_black_sun", SchoolRegistry.ELDRITCH_RESOURCE, 300, 40, 30, 7, 1);
        }
    }
}
