package dev.behemothmoon.lieux;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * v2.51.0 - the captives of the Legion (Alexandre, 30/12: "ils s'enfuient, et un des leurs récompense le joueur plus tard dans son village"). Behind his bars a captive waits, and the
 * Legion leaves him be; his door opened, he runs away. Later someone of his people, in a village, comes to thank who opened it.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Prisonniers {
    /** In his ForgeData: {Porte: his door, Fuite: the time he was freed}. */
    public static final String CAPTIF = "Captif";
    private static final String MERCI = "behemothmoon_liberes";
    /** How long before his people hear of it, in ticks. */
    private static final int NOUVELLE = 6000;
    private static final Set<Mob> LA = Collections.newSetFromMap(new WeakHashMap<>());

    private Prisonniers() {
    }

    public static boolean captif(net.minecraft.world.entity.Entity m) {
        return m.getPersistentData().contains(CAPTIF);
    }

    private static boolean porte(BlockState s) {
        var k = ForgeRegistries.BLOCKS.getKey(s.getBlock());
        return k != null && k.getPath().equals("legion_cachot");
    }

    /** Is a captive locked up behind this cell door? */
    public static boolean derriere(ServerLevel l, BlockPos porte) {
        for (Mob m : LA) {
            if (m.level() == l && m.isAlive() && captif(m)) {
                CompoundTag t = m.getPersistentData().getCompound(CAPTIF);
                if (t.contains("Porte") && !t.contains("Fuite") && NbtUtils.readBlockPos(t.getCompound("Porte")).distManhattan(porte) <= 2) {
                    return true;
                }
            }
        }
        return false;
    }

    static void enfermer(ServerLevel l, Mob m) {
        CompoundTag t = new CompoundTag();
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(m.blockPosition().offset(-5, -1, -5), m.blockPosition().offset(5, 2, 5))) {
            if (porte(l.getBlockState(p)) && (best == null || p.distSqr(m.blockPosition()) < best.distSqr(m.blockPosition()))) {
                best = p.immutable();
            }
        }
        if (best != null) {
            t.put("Porte", NbtUtils.writeBlockPos(best));
        }
        m.getPersistentData().put(CAPTIF, t);
        m.setNoAi(true);
        m.setInvulnerable(true);
        if (m instanceof BehemoonCreature c) {
            c.desarmer(true);
        }
    }

    @SubscribeEvent
    public static void arrivee(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob m && captif(m)) {
            LA.add(m);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        int now = e.getServer().getTickCount();
        if (e.phase != TickEvent.Phase.END || now % 10 != 4) {
            return;
        }
        for (Mob m : new ArrayList<>(LA)) {
            if (m.isRemoved() || !m.isAlive() || !(m.level() instanceof ServerLevel l)) {
                LA.remove(m);
                continue;
            }
            CompoundTag t = m.getPersistentData().getCompound(CAPTIF);
            if (t.contains("Fuite")) {
                fuir(l, m, t);
            } else if (t.contains("Porte") && (now / 10 + m.getId()) % 2 == 0) {
                BlockPos p = NbtUtils.readBlockPos(t.getCompound("Porte"));
                BlockState s = l.isLoaded(p) ? l.getBlockState(p) : null;
                if (s != null && (!porte(s) || s.getValue(BlockStateProperties.OPEN))) {
                    Player j = l.getNearestPlayer(m, 24);
                    if (j instanceof ServerPlayer sp) {
                        liberer(l, m, sp);
                    }
                }
            }
        }
        if (now % 40 == 4) {
            for (ServerPlayer j : e.getServer().getPlayerList().getPlayers()) {
                remercier(j);
            }
        }
    }

    /** One without a door (in chains): a click sets him free. */
    @SubscribeEvent
    public static void main(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget() instanceof Mob m && !e.getLevel().isClientSide && captif(m)) {
            CompoundTag t = m.getPersistentData().getCompound(CAPTIF);
            if (!t.contains("Porte") && !t.contains("Fuite") && e.getEntity() instanceof ServerPlayer j) {
                liberer((ServerLevel) e.getLevel(), m, j);
            }
            e.setCanceled(true);
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        } else if (e.getLevel().isClientSide && e.getTarget() instanceof Villager v && v.isNoAi()) {
            e.setCanceled(true); // (no trading through the bars)
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

    private static String peuple(Mob m) {
        return m instanceof Villager v && v.getVillagerData().getType().toString().contains("croissant") ? "Croissant" : "Val";
    }

    private static void liberer(ServerLevel l, Mob m, ServerPlayer j) {
        CompoundTag t = m.getPersistentData().getCompound(CAPTIF);
        t.putLong("Fuite", l.getGameTime());
        t.putDouble("X", m.getX());
        t.putDouble("Y", m.getY());
        t.putDouble("Z", m.getZ());
        m.getPersistentData().put(CAPTIF, t);
        m.setNoAi(false);
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY(1), m.getZ(), 8, 0.4, 0.4, 0.4, 0);
        l.playSound(null, m.blockPosition(), m instanceof Villager ? SoundEvents.VILLAGER_YES : SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 1, 1);
        j.displayClientMessage(Component.translatable("behemothmoon.prisonnier.libre", m.getDisplayName()), true);
        CompoundTag p = j.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), f = p.getCompound(MERCI);
        String q = peuple(m);
        f.putInt(q, f.getInt(q) + 1);
        f.putLong("Quand", j.server.overworld().getGameTime());
        p.put(MERCI, f);
        j.getPersistentData().put(Player.PERSISTED_NBT_TAG, p);
        dev.behemothmoon.advancement.ModTriggers.award(j, "liberateur");
    }

    /** He runs for some twenty seconds; then, out of sight or not, he is gone. */
    private static void fuir(ServerLevel l, Mob m, CompoundTag t) {
        long age = l.getGameTime() - t.getLong("Fuite");
        m.setTarget(null);
        Player j = l.getNearestPlayer(m, 32);
        if (age > 400 || age > 120 && (j == null || !j.hasLineOfSight(m))) {
            l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY(0.5), m.getZ(), 14, 0.3, 0.5, 0.3, 0.02);
            m.discard();
            return;
        }
        if (m instanceof PathfinderMob p && p.getNavigation().isDone()) {
            Vec3 cellule = t.contains("X") ? new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z")) : m.position(), to;
            if (t.contains("Porte") && m.position().distanceTo(cellule) < 4 && age < 200) { // (out of his cell first, straight through the door)
                Vec3 porte = Vec3.atBottomCenterOf(NbtUtils.readBlockPos(t.getCompound("Porte"))), v = porte.subtract(cellule).multiply(1, 0, 1);
                v = Math.abs(v.x) > Math.abs(v.z) ? new Vec3(Math.signum(v.x), 0, 0) : new Vec3(0, 0, Math.signum(v.z));
                to = porte.add(v.scale(3.5));
            } else {
                to = DefaultRandomPos.getPosAway(p, 16, 7, cellule.add(m.getRandom().nextDouble() - 0.5, 0, m.getRandom().nextDouble() - 0.5));
            }
            if (to != null) {
                p.getNavigation().moveTo(to.x, to.y, to.z, m instanceof Villager ? 0.95 : 1.3);
            }
        }
    }

    // ------------------------------------------------------------------ their people's thanks

    private static void remercier(ServerPlayer j) {
        CompoundTag p = j.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!p.contains(MERCI) || j.isSpectator()) {
            return;
        }
        CompoundTag f = p.getCompound(MERCI);
        if (j.server.overworld().getGameTime() - f.getLong("Quand") < NOUVELLE) {
            return;
        }
        for (Villager v : j.serverLevel().getEntitiesOfClass(Villager.class, j.getBoundingBox().inflate(10, 4, 10), v -> v.isAlive() && !v.isBaby() && !v.isSleeping() && !captif(v) && v.hasLineOfSight(j))) {
            String type = v.getVillagerData().getType().toString(), q = type.contains("croissant") ? "Croissant" : type.contains("selenien") ? "Val" : "";
            int n = f.getInt(q);
            if (n <= 0) {
                continue;
            }
            f.remove(q);
            if (f.getInt("Val") + f.getInt("Croissant") <= 0) {
                p.remove(MERCI);
            } else {
                p.put(MERCI, f);
            }
            j.getPersistentData().put(Player.PERSISTED_NBT_TAG, p);
            v.getLookControl().setLookAt(j, 30, 30);
            v.getNavigation().moveTo(j, 0.7);
            v.playSound(SoundEvents.VILLAGER_CELEBRATE, 1, v.getVoicePitch());
            j.serverLevel().sendParticles(ParticleTypes.HEART, v.getX(), v.getY() + 2.1, v.getZ(), 6, 0.3, 0.2, 0.3, 0);
            j.sendSystemMessage(Component.translatable("behemothmoon.prisonnier.merci." + q.toLowerCase(java.util.Locale.ROOT) + (n > 1 ? ".plusieurs" : ""), n));
            ResourceLocation t = BehemothMoon.id("dons/" + q.toLowerCase(java.util.Locale.ROOT));
            LootParams.Builder b = new LootParams.Builder(j.serverLevel()).withParameter(LootContextParams.ORIGIN, v.position()).withParameter(LootContextParams.THIS_ENTITY, v);
            for (int i = 0; i < Math.min(5, 1 + n / 4); i++) { // (one gift, and one more for every four of them)
                for (ItemStack s : j.server.getLootData().getLootTable(t).getRandomItems(b.create(LootContextParamSets.GIFT))) {
                    net.minecraft.world.entity.ai.behavior.BehaviorUtils.throwItem(v, s, j.position().add(0, 1, 0));
                }
            }
            return;
        }
    }
}
