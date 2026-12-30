package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.48.0 - the feast of the three peoples (Farmer's Delight's pot cooks its dishes): six helpings on a table, and an effect that grows with those
 * who share it. Alone, its second degree; each other guest of the last minutes gives one more to all of them, up to the fifth.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Festin extends HorizontalDirectionalBlock {

    public static final IntegerProperty PARTS = IntegerProperty.create("parts", 0, 6);
    private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 4, 16);
    public static final int DUREE = 20 * 60 * 20, ENSEMBLE = 20 * 60 * 3;
    private static final Map<GlobalPos, Map<UUID, Long>> CONVIVES = new HashMap<>();

    Festin(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PARTS, 6));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PARTS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) || l.getBlockState(p.below()).isSolid();
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState s, Direction d, BlockState o, net.minecraft.world.level.LevelAccessor l, BlockPos p, BlockPos q) {
        return d == Direction.DOWN && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : super.updateShape(s, d, o, l, p, q);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState s) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
        return s.getValue(PARTS);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand h, BlockHitResult hit) {
        int n = s.getValue(PARTS);
        if (n == 0) {
            if (!l.isClientSide) {
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.festin.vide").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        if (p instanceof ServerPlayer sp && l instanceof ServerLevel w) {
            Map<UUID, Long> c = CONVIVES.computeIfAbsent(GlobalPos.of(l.dimension(), at.immutable()), k -> new LinkedHashMap<>());
            long now = l.getGameTime();
            c.values().removeIf(t -> now - t > ENSEMBLE || t > now);
            if (c.containsKey(p.getUUID())) { // (one helping each: the others are for the others)
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.festin.deja").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            c.put(p.getUUID(), now);
            l.setBlock(at, s.setValue(PARTS, n - 1), 3);
            p.getFoodData().eat(14, 1.0F);
            w.playSound(null, at, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.8F, 0.9F);
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0.02);
            int rang = Math.min(4, c.size()); // (amplifier: II alone, V at four)
            for (UUID u : c.keySet()) {
                ServerPlayer o = w.getServer().getPlayerList().getPlayer(u);
                if (o != null && o.isAlive()) {
                    float part = o.getHealth() / o.getMaxHealth();
                    o.addEffect(new MobEffectInstance(Arsenal.EFFET_FESTIN.get(), DUREE, rang, false, true));
                    o.setHealth(Math.max(o.getHealth(), part * o.getMaxHealth()));
                    o.displayClientMessage(Component.translatable("behemothmoon.arsenal.festin.convives", c.size(), 5 * (rang + 1) * 2, 5 * (rang + 1)).withStyle(ChatFormatting.GOLD), true);
                }
            }
            ModTriggers.award(sp, "festin");
            if (c.size() >= 3) {
                c.keySet().forEach(u -> {
                    ServerPlayer o = w.getServer().getPlayerList().getPlayer(u);
                    if (o != null) {
                        ModTriggers.award(o, "festin_partage");
                    }
                });
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @SubscribeEvent
    public static void fin(ServerStoppedEvent e) {
        CONVIVES.clear();
    }

    /** A tenth more life and a twentieth more damage a degree. */
    public static final class Effet extends MobEffect {
        Effet() {
            super(MobEffectCategory.BENEFICIAL, 0xE6BC5C);
            addAttributeModifier(Attributes.MAX_HEALTH, "8a3b1b52-7f77-4c35-9f0f-2f1b1f3c6a01", 0.10, AttributeModifier.Operation.MULTIPLY_BASE);
            addAttributeModifier(Attributes.ATTACK_DAMAGE, "8a3b1b52-7f77-4c35-9f0f-2f1b1f3c6a02", 0.05, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
    }
}
