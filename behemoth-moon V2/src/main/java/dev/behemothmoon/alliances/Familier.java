package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.49.0 - the familiar Moonpecker (Occultism): called and sent back by its whistle, it flies beside its master, sits on his shoulder when he stands
 * still, and one time in five goes and pecks one more out of the ore he has just mined. It cannot be hurt and is never saved: it comes back to him.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Familier {

    public static final float CHANCE = 0.2F;
    private static final String CLE = "bm_picore";
    private static final Map<UUID, BehemoonCreature> OISEAUX = new HashMap<>();

    private Familier() {
    }

    public static boolean appele(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(CLE);
    }

    @Nullable
    public static BehemoonCreature de(Player p) {
        BehemoonCreature c = OISEAUX.get(p.getUUID());
        return c != null && c.isAlive() && !c.isRemoved() && c.level() == p.level() ? c : null;
    }

    public static final class Sifflet extends Alliances.Chose {
        Sifflet() {
            super("sifflet_picore_lune", 1, Rarity.RARE, ChatFormatting.LIGHT_PURPLE);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            if (p instanceof ServerPlayer sp) {
                boolean on = !appele(sp);
                CompoundTag g = sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
                g.putBoolean(CLE, on);
                sp.getPersistentData().put(Player.PERSISTED_NBT_TAG, g);
                l.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0F, on ? 1.6F : 1.1F);
                sp.displayClientMessage(Component.translatable("behemothmoon.alliances.picore." + (on ? "vient" : "part")).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                sp.getCooldowns().addCooldown(this, 20);
                if (on) {
                    ModTriggers.award(sp, "picore_familier");
                    venir(sp);
                } else {
                    renvoyer(sp);
                }
            }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(h), l.isClientSide);
        }
    }

    private static void renvoyer(Player p) {
        BehemoonCreature c = OISEAUX.remove(p.getUUID());
        if (c != null && !c.isRemoved()) {
            if (c.level() instanceof ServerLevel w) {
                w.sendParticles(ParticleTypes.END_ROD, c.getX(), c.getY() + 0.2, c.getZ(), 10, 0.15, 0.15, 0.15, 0.03);
            }
            c.discard();
        }
    }

    private static void venir(ServerPlayer p) {
        renvoyer(p);
        var t = ForgeRegistries.ENTITY_TYPES.getValue(BehemothMoon.id("picore_lune"));
        if (t == null || !(t.create(p.level()) instanceof BehemoonCreature c)) {
            return;
        }
        c.familier(true);
        c.owner = p.getUUID();
        c.goalSelector.removeAllGoals(g -> true);
        c.targetSelector.removeAllGoals(g -> true);
        Vec3 v = p.position().add(0, 2.4, 0);
        c.moveTo(v.x, v.y, v.z, p.getYRot(), 0);
        c.setNoGravity(true);
        c.noPhysics = true;
        c.setInvulnerable(true);
        p.serverLevel().addFreshEntity(c);
        OISEAUX.put(p.getUUID(), c);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 20 == 11) {
            boolean veut = appele(p) && p.isAlive() && !p.isSpectator();
            if (veut && de(p) == null) {
                venir(p);
            } else if (!veut && OISEAUX.containsKey(p.getUUID())) {
                renvoyer(p);
            }
        }
    }

    @SubscribeEvent
    public static void parti(PlayerEvent.PlayerLoggedOutEvent e) {
        renvoyer(e.getEntity());
    }

    /** Every tick of the bird (BehemoonCreature): beside him, on his shoulder, or at the ore. */
    public static void voler(BehemoonCreature c) {
        Player p = c.owner == null ? null : c.level().getPlayerByUUID(c.owner);
        if (p == null || OISEAUX.get(c.owner) != c) {
            c.discard();
            return;
        }
        c.noPhysics = true;
        c.fallDistance = 0;
        double d2 = c.distanceToSqr(p);
        if (d2 > 24 * 24) {
            c.moveTo(p.getX(), p.getY() + 2.4, p.getZ(), p.getYRot(), 0);
            return;
        }
        Vec3 cible;
        float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 droite = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)), devant = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        c.immobile = p.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4 && p.onGround() && p.xo == p.getX() && p.zo == p.getZ() ? c.immobile + 1 : 0;
        boolean pose = false;
        if (c.minerai != null) {
            cible = Vec3.atCenterOf(c.minerai);
            if (c.distanceToSqr(cible) < 0.4 || --c.patience <= 0) {
                pose = true;
                c.motion = "picore";
                if (--c.coups <= 0) {
                    ItemEntity i = new ItemEntity(c.level(), cible.x, cible.y, cible.z, c.trouvaille);
                    i.setDeltaMovement(p.getEyePosition().subtract(cible).scale(0.08));
                    c.level().addFreshEntity(i);
                    c.level().playSound(null, c.minerai, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 0.7F, 1.6F);
                    c.minerai = null;
                }
            }
        } else if (c.immobile > 60) {
            cible = p.position().add(droite.scale(0.38)).add(0, p.isCrouching() ? 1.12 : 1.42, 0);
            pose = c.distanceToSqr(cible) < 0.02;
        } else {
            double t = c.tickCount * 0.09;
            cible = p.position().add(droite.scale(1.0 + Math.sin(t * 0.7) * 0.35)).add(devant.scale(0.2 + Math.cos(t * 0.5) * 0.4)).add(0, 2.0 + Math.sin(t) * 0.16, 0);
        }
        Vec3 v = cible.subtract(c.position());
        c.setDeltaMovement(Vec3.ZERO);
        Vec3 pas = pose ? v : v.scale(Math.min(1, 0.22 + c.distanceToSqr(cible) * 0.02));
        c.setPos(c.getX() + pas.x, c.getY() + pas.y, c.getZ() + pas.z);
        if (c.minerai == null || !pose) {
            c.motion = pose ? "perche" : "vol";
        }
        float r = pose || pas.horizontalDistanceSqr() < 1.0E-3 ? p.yBodyRot : (float) (Mth.atan2(-pas.x, pas.z) * Mth.RAD_TO_DEG);
        c.setYRot(Mth.rotLerp(0.25F, c.getYRot(), r));
        c.yBodyRot = c.yHeadRot = c.getYRot();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mine(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || p instanceof FakePlayer || p.isCreative() || !(e.getLevel() instanceof ServerLevel w) || !e.getState().is(Tags.Blocks.ORES)) {
            return;
        }
        BehemoonCreature c = de(p);
        if (c == null || c.minerai != null || w.random.nextFloat() >= CHANCE || !e.getState().canHarvestBlock(w, e.getPos(), p)) {
            return;
        }
        for (ItemStack s : Block.getDrops(e.getState(), w, e.getPos(), w.getBlockEntity(e.getPos()), p, p.getMainHandItem())) {
            if (!s.isEmpty() && !(s.getItem() instanceof BlockItem)) { // (nothing when the ore comes out whole)
                envoyer(c, e.getPos(), s.copyWithCount(1));
                return;
            }
        }
    }

    public static void envoyer(BehemoonCreature c, BlockPos at, ItemStack s) {
        c.minerai = at.immutable();
        c.trouvaille = s;
        c.coups = 24;
        c.patience = 60;
    }
}
