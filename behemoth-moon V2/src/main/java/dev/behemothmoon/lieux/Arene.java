package dev.behemothmoon.lieux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.51.0 - the halls of the Legion's masters close behind whoever comes to fight them: while the fight lasts a veil of blood holds him in, and it falls with the last blow
 * (or when no one is left to fight). Only in their own strongholds: a vigil stone set elsewhere keeps an open field. Also Khar'Zuul's gate: no one
 * reaches his isle before the Lord of the Legions has been beaten.
 */
public final class Arene {
    private static final DustParticleOptions SANG = new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.06F), 2.2F);
    /** By stone: who is held in. */
    private static final Map<BlockPos, Set<UUID>> DEDANS = new HashMap<>();
    private static final Map<BlockPos, Boolean> CHEZ_LUI = new HashMap<>();

    private Arene() {
    }

    /** The hall around the stone, as its master looks south: x0, y0, z0, x1, y1, z1. */
    @Nullable
    private static double[] salle(String boss) {
        return switch (boss) {
            case "korvath" -> new double[]{-26, -3, -26, 27, 42, 27};
            case "ysmera" -> new double[]{-21, -4, -21, 22, 46, 22};
            case "chef_des_legions" -> new double[]{-24, -3, -24, 25, 46, 33};
            default -> null;
        };
    }

    private static AABB tourner(double[] a, BlockPos p, Direction f) {
        int k = switch (f) {
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
        double x0 = a[0], z0 = a[2], x1 = a[3], z1 = a[5];
        for (int i = 0; i < k; i++) {
            double x = -z1 + 1, X = -z0 + 1;
            z1 = x1;
            z0 = x0;
            x0 = x;
            x1 = X;
        }
        return new AABB(x0, a[1], z0, x1, a[4], z1).move(p);
    }

    /** Every few ticks, by the vigil stone; lui: its master, if he is here. */
    public static void tenir(ServerLevel w, BlockPos p, String boss, Direction f, @Nullable Mob lui) {
        double[] a = salle(boss);
        if (a == null) {
            return;
        }
        boolean combat = lui != null && lui.isAlive() && lui.getTarget() != null;
        Set<UUID> s = DEDANS.get(p);
        if (!combat) {
            if (s != null) {
                DEDANS.remove(p);
                if (!s.isEmpty()) {
                    w.playSound(null, p, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2, 0.6F);
                }
            }
            return;
        }
        if (!CHEZ_LUI.computeIfAbsent(p, q -> Lieux.sur(Lieux.Monde.de(w), q.getX(), q.getZ(), q.getX(), q.getZ(), null).stream().anyMatch(l -> l.genre == Genre.BASTION || l.genre == Genre.FUSEAU || l.genre == Genre.CHATEAU))) {
            return;
        }
        AABB b = tourner(a, p, f);
        if (s == null) {
            DEDANS.put(p.immutable(), s = new HashSet<>());
            w.playSound(null, p, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 3, 0.4F);
        }
        boolean trace = w.getGameTime() % 12 < 4;
        for (ServerPlayer j : w.players()) {
            if (j.isSpectator() || j.isCreative() || !j.isAlive()) {
                s.remove(j.getUUID());
                continue;
            }
            if (b.contains(j.position())) {
                if (s.add(j.getUUID())) {
                    j.displayClientMessage(Component.translatable("behemothmoon.arene.ferme"), true);
                }
            } else if (s.contains(j.getUUID())) {
                Vec3 q = j.position();
                if (b.distanceToSqr(q) > 40 * 40) {
                    s.remove(j.getUUID()); // (a way out of his own: a death, a spell of return)
                    continue;
                }
                Vec3 in = new Vec3(net.minecraft.util.Mth.clamp(q.x, b.minX + 1.5, b.maxX - 1.5), q.y < b.minY ? p.getY() + 1 : Math.min(q.y, b.maxY - 2), net.minecraft.util.Mth.clamp(q.z, b.minZ + 1.5, b.maxZ - 1.5));
                j.teleportTo(in.x, in.y, in.z);
                j.fallDistance = 0;
                w.playSound(null, j.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 1.5F, 0.5F);
            }
            if (trace && s.contains(j.getUUID())) { // the veil, seen where he comes near it
                for (int i = 0; i < 24; i++) {
                    double y = j.getY() + w.random.nextDouble() * 4, t = (w.random.nextDouble() - 0.5) * 9;
                    for (double x : new double[]{b.minX, b.maxX}) {
                        if (Math.abs(j.getX() - x) < 7) {
                            w.sendParticles(j, SANG, true, x, y, j.getZ() + t, 1, 0, 0, 0, 0);
                        }
                    }
                    for (double z : new double[]{b.minZ, b.maxZ}) {
                        if (Math.abs(j.getZ() - z) < 7) {
                            w.sendParticles(j, SANG, true, j.getX() + t, y, z, 1, 0, 0, 0, 0);
                        }
                    }
                }
            }
        }
    }

    /** Around Khar'Zuul's stone: whoever has not beaten his son is thrown back. */
    public static void repousser(ServerLevel w, BlockPos p) {
        var a = w.getServer().getAdvancements().getAdvancement(dev.behemothmoon.BehemothMoon.id("chef_des_legions"));
        for (ServerPlayer j : w.players()) {
            double d = Math.hypot(j.getX() - p.getX(), j.getZ() - p.getZ());
            if (d > 90 || Math.abs(j.getY() - p.getY()) > 70 || j.isCreative() || j.isSpectator() || a == null || j.getAdvancements().getOrStartProgress(a).isDone()) {
                continue;
            }
            Vec3 v = new Vec3(j.getX() - p.getX(), 0, j.getZ() - p.getZ());
            v = (v.lengthSqr() < 1 ? new Vec3(0, 0, 1) : v.normalize()).scale(d < 60 ? 2.4 : 1.4);
            if (j.getVehicle() != null) {
                j.stopRiding();
            }
            j.stopFallFlying();
            j.setDeltaMovement(v.x, 0.45, v.z);
            j.hurtMarked = true;
            j.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 200, 0, false, false));
            j.displayClientMessage(Component.translatable("behemothmoon.khar_zuul.porte"), true);
            w.playSound(null, j.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 0.8F, 0.5F);
        }
    }
}
