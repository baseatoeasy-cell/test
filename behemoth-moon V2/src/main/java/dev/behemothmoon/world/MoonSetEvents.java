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

    private static boolean fullSet(Player player, MoonArmor material) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof MoonArmorItem item) || item.moon != material) {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.CLIENT || event.player.isInvisible() || event.player.isSpectator()) {
            return;
        }
        Player player = event.player;
        RandomSource random = player.getRandom();
        if (fullSet(player, MoonArmor.SELENITE)) {
            if (random.nextInt(6) == 0) {
                mote(player, random, ParticleTypes.GLOW, 0.012);
            }
        } else if (fullSet(player, MoonArmor.SANGUINITE)) {
            if (player.hurtTime > 0 || player.swinging) {
                FIGHTING.put(player, player.tickCount + 60);
            }
            Integer until = FIGHTING.get(player);
            if (until != null && player.tickCount <= until && random.nextInt(3) == 0) {
                mote(player, random, ParticleTypes.SMALL_FLAME, 0.03);
            }
        }
    }

    private static void mote(Player player, RandomSource random, ParticleOptions particle, double rise) {
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double radius = 0.45D + random.nextDouble() * 0.25D;
        player.level().addParticle(particle, player.getX() + Math.cos(angle) * radius, player.getY() + 0.2D + random.nextDouble() * 1.6D,
                player.getZ() + Math.sin(angle) * radius, 0.0D, rise, 0.0D);
    }
}
