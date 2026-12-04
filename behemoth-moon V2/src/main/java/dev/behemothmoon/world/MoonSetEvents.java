package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.MoonArmorItem;
import dev.behemothmoon.item.MoonMaterials.MoonArmor;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.MoonSets;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Behemoon's materials in play (v2.12.0): the axe strips the moon's logs, and the full sets show themselves - a few
 * turquoise motes around whoever wears the whole selenite, embers off the whole sanguinite while fighting.
 * Only for the eyes: the particles are made on each client.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class MoonSetEvents {

    /** Until when each player near us counts as fighting (client ticks). */
    private static final Map<Player, Integer> FIGHTING = new WeakHashMap<>();

    private MoonSetEvents() {
    }

    @SubscribeEvent
    public static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.getToolAction() != ToolActions.AXE_STRIP) {
            return;
        }
        BlockState state = event.getState();
        Block stripped = null;
        if (state.is(BehemoonBlocks.JADE_LOG.get())) {
            stripped = MoonSets.JADE.strippedLog.get();
        } else if (state.is(BehemoonBlocks.CRESCENT_LOG.get())) {
            stripped = MoonSets.CRESCENT.strippedLog.get();
        } else if (state.is(BehemoonBlocks.CHARRED_LOG.get())) {
            stripped = MoonSets.CHARRED.strippedLog.get();
        }
        if (stripped != null && state.hasProperty(RotatedPillarBlock.AXIS)) {
            event.setFinalState(stripped.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)));
        }
    }

    /** v2.15.0: the block of lunar coal burns ten times as long as a lunar coal (640 items). */
    @SubscribeEvent
    public static void onFuel(net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent event) {
        if (event.getItemStack().is(MoonSets.LUNAR_COAL_BLOCK.get().asItem())) {
            event.setBurnTime(128000);
        }
    }

    private static boolean fullSet(Player player, MoonArmor material) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof MoonArmorItem item) || item.moon != material) {
                return false;
            }
        }
        return true;
    }

    /** v2.14.0: who struck with the heliorite sword at full strength this tick (the strength is reset right after). */
    private static final Map<java.util.UUID, Integer> CHARGED = new java.util.HashMap<>();

    @SubscribeEvent
    public static void onAttack(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.getMainHandItem().is(MoonSets.HELIORITE_SWORD.get())
                && player.getAttackStrengthScale(0.5F) > 0.9F) {
            CHARGED.put(player.getUUID(), player.tickCount);
        }
    }

    @SubscribeEvent
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (event.getSource().getDirectEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            Integer tick = CHARGED.remove(player.getUUID());
            if (tick != null && tick == player.tickCount) {
                dev.behemothmoon.network.BMNetwork.swordPulse(player);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.CLIENT || event.player.isInvisible() || event.player.isSpectator()) {
            return;
        }
        Player player = event.player;
        RandomSource random = player.getRandom();
        boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.002D;
        if (fullSet(player, MoonArmor.SELENITE)) {
            // the Seleniens' light: turquoise motes rising around the wearer, a few bright sparks
            if (random.nextInt(4) == 0) {
                mote(player, random, TURQUOISE, 0.015);
            }
            if (random.nextInt(12) == 0) {
                mote(player, random, ParticleTypes.GLOW, 0.02);
            }
            if (moving && random.nextInt(3) == 0) {
                trail(player, random, TURQUOISE);
            }
        } else if (fullSet(player, MoonArmor.LUNAR_SILVER)) {
            // the Crescent's moon dust: lilac and silver motes drifting down
            if (random.nextInt(4) == 0) {
                mote(player, random, random.nextBoolean() ? LILAC : SILVER, -0.01);
            }
            if (moving && random.nextInt(3) == 0) {
                trail(player, random, LILAC);
            }
        } else if (fullSet(player, MoonArmor.HELIORITE)) {
            // v2.15.0, the heliorite's light: champagne and gold motes rising slowly, a white spark now and then
            if (random.nextInt(4) == 0) {
                mote(player, random, random.nextInt(3) == 0 ? CHAMPAGNE : GOLD, 0.012);
            }
            if (random.nextInt(16) == 0) {
                mote(player, random, ParticleTypes.END_ROD, 0.01);
            }
            if (moving && random.nextInt(3) == 0) {
                trail(player, random, GOLD);
            }
        } else if (fullSet(player, MoonArmor.SANGUINITE)) {
            // the Legion's fire: embers always, flames while fighting
            if (random.nextInt(5) == 0) {
                mote(player, random, EMBER, 0.03);
            }
            if (player.hurtTime > 0 || player.swinging) {
                FIGHTING.put(player, player.tickCount + 60);
            }
            Integer until = FIGHTING.get(player);
            if (until != null && player.tickCount <= until) {
                if (random.nextInt(2) == 0) {
                    mote(player, random, ParticleTypes.SMALL_FLAME, 0.03);
                }
                if (random.nextInt(10) == 0) {
                    mote(player, random, ParticleTypes.LAVA, 0.0);
                }
            }
        }
    }

    private static final ParticleOptions TURQUOISE = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.25F, 0.95F, 0.85F), 0.7F);
    private static final ParticleOptions LILAC = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.80F, 0.62F, 1.0F), 0.7F);
    private static final ParticleOptions SILVER = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.92F, 0.90F, 1.0F), 0.5F);
    private static final ParticleOptions GOLD = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.80F, 0.30F), 0.7F);
    private static final ParticleOptions CHAMPAGNE = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.98F, 0.92F, 0.72F), 0.6F);
    private static final ParticleOptions EMBER = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.45F, 0.10F), 0.6F);

    /** A few motes left at the feet while walking. */
    private static void trail(Player player, RandomSource random, ParticleOptions particle) {
        player.level().addParticle(particle, player.getX() + (random.nextDouble() - 0.5D) * 0.5D, player.getY() + 0.1D,
                player.getZ() + (random.nextDouble() - 0.5D) * 0.5D, 0.0D, 0.01D, 0.0D);
    }

    private static void mote(Player player, RandomSource random, ParticleOptions particle, double rise) {
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double radius = 0.45D + random.nextDouble() * 0.25D;
        player.level().addParticle(particle, player.getX() + Math.cos(angle) * radius, player.getY() + 0.2D + random.nextDouble() * 1.6D,
                player.getZ() + Math.sin(angle) * radius, 0.0D, rise, 0.0D);
    }
}
