package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.LegionBrain;
import dev.behemothmoon.creature.RoyalGuard;
import dev.behemothmoon.ronde.Soldats;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * v2.49.0 - soldiers of the Legion in a player's service: one bound for an hour by an oath (Occultism), or those he killed, raised again for a few
 * minutes (Goety). They follow him, fight whatever is hostile, never a player nor what belongs to one, and leave nothing behind them.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Serviteurs {

    /** Who can be bound by the oath; whose soul the Scarlet Focus keeps. */
    public static final TagKey<EntityType<?>> LIABLES = TagKey.create(Registries.ENTITY_TYPE, BehemothMoon.id("asservissables")), RELEVABLES = TagKey.create(Registries.ENTITY_TYPE, BehemothMoon.id("relevables"));
    public static final int HEURE = 72_000, RELEVE = 6_000, LIES = 2, RELEVES = 3, AMES = 8;
    public static final float FAIBLE = 0.35F;
    private static final String SOUVENIR = "bm_ames";
    private static final UUID BONUS = UUID.fromString("0e6d4b0a-61f4-4d0b-8f55-0a3f0c1f49a1");

    private Serviteurs() {
    }

    public static boolean est(@Nullable Entity e) {
        return e instanceof BehemoonCreature c && c.owner != null && c.baseSpecies().behavior.has("legion");
    }

    @Nullable
    public static ServerPlayer maitre(BehemoonCreature m) {
        return m.owner != null && m.level() instanceof ServerLevel w && w.getPlayerByUUID(m.owner) instanceof ServerPlayer p ? p : null;
    }

    /** Whom a servant fights. */
    public static boolean foe(BehemoonCreature m, Entity e) {
        if (!(e instanceof LivingEntity l) || e == m || !l.isAlive() || e instanceof Player || e instanceof ArmorStand || l.isInvulnerable() || est(e) || e instanceof AbstractVillager
                || e instanceof AbstractGolem || RoyalGuard.friend(e) || e instanceof OwnableEntity o && o.getOwnerUUID() != null) {
            return false;
        }
        if (LegionBrain.legion(e) || e instanceof Enemy) {
            return true;
        }
        ServerPlayer p = maitre(m);
        if (e instanceof Mob b && (b.getTarget() instanceof Player || est(b.getTarget()))) {
            return true;
        }
        return m.getLastHurtByMob() == e || p != null && (p.getLastHurtByMob() == e || p.getLastHurtMob() == e && p.tickCount - p.getLastHurtMobTimestamp() < 200);
    }

    /** What must not hurt it: its master, and the others in his service. */
    public static boolean epargne(BehemoonCreature m, DamageSource s) {
        Entity by = s.getEntity();
        return by != null && (by.getUUID().equals(m.owner) || est(by) && m.owner.equals(((BehemoonCreature) by).owner));
    }

    private static void bonus(BehemoonCreature m, Attribute a, double k, AttributeModifier.Operation o) {
        var i = m.getAttribute(a);
        if (i != null && i.getModifier(BONUS) == null) {
            i.addPermanentModifier(new AttributeModifier(BONUS, "In a player's service", k, o));
        }
    }

    /** It is his from now on, for that long. */
    public static void lier(BehemoonCreature m, ServerPlayer p, int ticks) {
        m.owner = p.getUUID();
        m.service = ticks;
        m.sitting = false;
        m.pierre = null;
        m.setTarget(null);
        m.setLastHurtByMob(null);
        m.getNavigation().stop();
        m.goalSelector.getRunningGoals().toList().forEach(WrappedGoal::stop);
        m.targetSelector.getRunningGoals().toList().forEach(WrappedGoal::stop);
        bonus(m, Attributes.MAX_HEALTH, 3, AttributeModifier.Operation.MULTIPLY_BASE);
        bonus(m, Attributes.ATTACK_DAMAGE, 2, AttributeModifier.Operation.MULTIPLY_BASE);
        bonus(m, Attributes.ARMOR, 8, AttributeModifier.Operation.ADDITION);
        m.setHealth(m.getMaxHealth());
        m.setPersistenceRequired();
        m.setCustomName(Component.translatable("behemothmoon.alliances.serviteur.nom", m.getType().getDescription(), p.getGameProfile().getName()));
        if (m.level() instanceof ServerLevel w) {
            w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + 1, m.getZ(), 40, 0.4, 0.9, 0.4, 0.05);
        }
    }

    public static int combien(ServerPlayer p, boolean releves) {
        int n = 0;
        for (Entity e : p.serverLevel().getAllEntities()) {
            n += est(e) && e.isAlive() && p.getUUID().equals(((BehemoonCreature) e).owner) && ((BehemoonCreature) e).releve == releves ? 1 : 0;
        }
        return n;
    }

    /** Every tick (BehemoonCreature). */
    public static void vivre(BehemoonCreature m) {
        ServerPlayer p = maitre(m);
        if (--m.service <= 0) {
            if (p != null) {
                p.displayClientMessage(Component.translatable("behemothmoon.alliances.serviteur.fini", m.getType().getDescription()).withStyle(ChatFormatting.GRAY), true);
            }
            partir(m);
            return;
        }
        if (m.service == 1200 && p != null) {
            p.displayClientMessage(Component.translatable("behemothmoon.alliances.serviteur.bientot", m.getType().getDescription()).withStyle(ChatFormatting.GOLD), true);
        }
        if (m.tickCount % 30 == 0) {
            ((ServerLevel) m.level()).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY(0.7), m.getZ(), 2, 0.3, 0.4, 0.3, 0.01);
        }
        if (p != null && m.tickCount % 10 == 0) {
            LivingEntity t = m.getTarget();
            if (t != null && (!foe(m, t) || t.distanceToSqr(p) > 40 * 40)) {
                m.setTarget(null);
            } else if (t == null && !m.sitting) {
                for (LivingEntity x : new LivingEntity[]{p.getLastHurtByMob(), p.getLastHurtMob()}) {
                    if (x != null && x.isAlive() && x.level() == m.level() && x.distanceToSqr(p) < 32 * 32 && foe(m, x)) {
                        m.setTarget(x);
                        break;
                    }
                }
            }
        }
    }

    public static void partir(BehemoonCreature m) {
        if (m.level() instanceof ServerLevel w) {
            w.sendParticles(ParticleTypes.ASH, m.getX(), m.getY() + 1, m.getZ(), 80, 0.5, 0.9, 0.5, 0.02);
            w.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 14, 0.4, 0.8, 0.4, 0.03);
            w.playSound(null, m.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.NEUTRAL, 1.6F, 0.8F);
        }
        m.discard();
    }

    /** His master's right click: stay here, or come along. */
    public static InteractionResult clic(BehemoonCreature m, Player p, InteractionHand h) {
        if (h != InteractionHand.MAIN_HAND || !p.getUUID().equals(m.owner)) {
            return InteractionResult.PASS;
        }
        m.sitting = !m.sitting;
        m.home = m.blockPosition();
        m.getNavigation().stop();
        int s = m.service / 20;
        p.displayClientMessage(Component.translatable("behemothmoon.alliances.serviteur." + (m.sitting ? "garde" : "suit"), String.format("%d:%02d", s / 60, s % 60)).withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }

    /** Behind his master, or where he was told to wait. */
    public static final class Suivre extends Goal {
        private final BehemoonCreature m;

        public Suivre(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!est(m) || m.getTarget() != null || m.busy()) {
                return false;
            }
            ServerPlayer p = maitre(m);
            return m.sitting ? m.home != null && m.distanceToSqr(Vec3.atBottomCenterOf(m.home)) > 9 : p != null && !p.isSpectator() && m.distanceToSqr(p) > 36;
        }

        @Override
        public boolean canContinueToUse() {
            ServerPlayer p = maitre(m);
            return est(m) && m.getTarget() == null && (m.sitting ? !m.getNavigation().isDone() : p != null && m.distanceToSqr(p) > 12);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            m.getNavigation().stop();
            m.fleeing = false;
        }

        @Override
        public void tick() {
            if (m.sitting) {
                if (m.getNavigation().isDone()) {
                    m.getNavigation().moveTo(m.home.getX() + 0.5, m.home.getY(), m.home.getZ() + 0.5, m.walkModifier());
                }
                return;
            }
            ServerPlayer p = maitre(m);
            if (p == null) {
                return;
            }
            m.getLookControl().setLookAt(p, 20, 20);
            double d = m.distanceToSqr(p);
            if (d > 26 * 26 && p.onGround() && m.tickCount % 20 == 0) {
                Vec3 v = Soldats.place(m.level(), m.getType(), p.position(), 4);
                if (v != null) {
                    m.moveTo(v.x, v.y, v.z, m.getYRot(), 0);
                    m.getNavigation().stop();
                    return;
                }
            }
            m.fleeing = d > 100; // (it runs)
            if (m.getNavigation().isDone() || m.tickCount % 10 == 0) {
                m.getNavigation().moveTo(p, d > 100 ? m.runModifier() : m.walkModifier() * 1.4);
            }
        }
    }

    // ------------------------------------------------------------------ the souls of those he killed (Goety)

    /** The unit types he may raise, the last killed at the end. */
    public static List<String> ames(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(SOUVENIR, Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
    }

    private static void ames(Player p, List<String> l) {
        CompoundTag g = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag t = new ListTag();
        l.forEach(s -> t.add(StringTag.valueOf(s)));
        g.put(SOUVENIR, t);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, g);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (!Alliances.la("goety") || !(e.getEntity() instanceof BehemoonCreature c) || est(c) || !c.getType().is(RELEVABLES) || !(e.getSource().getEntity() instanceof ServerPlayer p)
                || p instanceof net.minecraftforge.common.util.FakePlayer || !p.getInventory().contains(new ItemStack(dev.behemothmoon.arsenal.Arsenal.objet("focus_ecarlate"))) && !porte(p)) {
            return;
        }
        List<String> l = new java.util.ArrayList<>(ames(p));
        l.add(c.baseSpecies().id);
        while (l.size() > AMES) {
            l.remove(0);
        }
        ames(p, l);
        p.displayClientMessage(Component.translatable("behemothmoon.alliances.ame", c.getType().getDescription(), l.size(), AMES).withStyle(ChatFormatting.RED), true);
    }

    /** The focus may be set in a wand or kept in a bag: any thing carried whose tag names it. */
    private static boolean porte(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.hasTag() && s.getTag().toString().contains("behemothmoon:focus_ecarlate")) {
                return true;
            }
            var h = s.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
            for (int k = 0; h != null && k < h.getSlots(); k++) {
                if (h.getStackInSlot(k).is(dev.behemothmoon.arsenal.Arsenal.objet("focus_ecarlate"))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The last soul stands up again beside him; null: none, or enough of them already. */
    @Nullable
    public static BehemoonCreature relever(ServerPlayer p, float duree) {
        List<String> l = new java.util.ArrayList<>(ames(p));
        if (l.isEmpty() || combien(p, true) >= RELEVES) {
            return null;
        }
        ServerLevel w = p.serverLevel();
        var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id(l.remove(l.size() - 1)));
        ames(p, l);
        if (t == null || !(t.create(w) instanceof BehemoonCreature c)) {
            return null;
        }
        Vec3 look = p.getLookAngle(), v = Soldats.place(w, t, p.position().add(look.x * 2.5, 0, look.z * 2.5), 4);
        v = v == null ? p.position() : v;
        c.moveTo(v.x, v.y, v.z, p.getYRot(), 0);
        c.finalizeSpawn(w, w.getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        c.releve = true;
        lier(c, p, Math.round(RELEVE * duree));
        w.addFreshEntity(c);
        w.playSound(null, c.blockPosition(), SoundEvents.WITHER_SKELETON_AMBIENT, SoundSource.PLAYERS, 1.0F, 0.6F);
        ModTriggers.award(p, "releve");
        return c;
    }

    // ------------------------------------------------------------------ the oath (Occultism)

    /** Held out to a Legionnaire who can hardly stand: he serves for an hour. */
    public static final class Serment extends Alliances.Chose {
        Serment() {
            super("serment_legionnaire", 16, Rarity.RARE, ChatFormatting.RED);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack s, Player p, LivingEntity x, InteractionHand h) {
            if (!(x instanceof BehemoonCreature c) || !c.getType().is(LIABLES) || est(c) && !p.level().isClientSide) {
                return InteractionResult.PASS;
            }
            if (!(p instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            String non = c.getHealth() > c.getMaxHealth() * FAIBLE ? "fort" : combien(sp, false) >= LIES ? "trop" : null;
            if (non != null) {
                sp.displayClientMessage(Component.translatable("behemothmoon.alliances.serment." + non, Math.round(FAIBLE * 100), LIES).withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            lier(c, sp, HEURE);
            if (!sp.getAbilities().instabuild) {
                s.shrink(1);
            }
            sp.serverLevel().playSound(null, c.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
            sp.displayClientMessage(Component.translatable("behemothmoon.alliances.serment.fait").withStyle(ChatFormatting.AQUA), true);
            ModTriggers.award(sp, "serment");
            return InteractionResult.CONSUME;
        }
    }
}
