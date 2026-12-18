package dev.behemothmoon.farm;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.behemothmoon.BehemothMoon;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * v2.31.0 - a fishing rod for each biome (Alexandre, 15/12), the vanilla rod's cast and hands:
 * <ul>
 * <li>the Val's (jade wood, a pollen lure): its lure lights the water around it (a real light, 12) and the fish bite a
 * quarter sooner (Lure +1);</li>
 * <li>the Isles' (crescent wood, pearl veil, Sautefaille skin): Luck of the Sea +2, and 15 % of the catches double;</li>
 * <li>the scarlet one, the best (charred wood, sanguinite, Fendecume membrane): Lure +2, Luck +3, 25 % doubled, and it
 * fishes in lava too (behemothmoon:gameplay/peche_lave).</li>
 * </ul>
 * The rods' bonuses add to their enchantments (the lure stays at 5 or less: more stops the bites).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public class BiomeRod extends FishingRodItem {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final RegistryObject<Item> VAL = ITEMS.register("canne_du_val", () -> new BiomeRod("val", 1, 0, 0.0F, false, true, 320, Rarity.COMMON));
    public static final RegistryObject<Item> ILES = ITEMS.register("canne_des_iles", () -> new BiomeRod("iles", 0, 2, 0.15F, false, false, 420, Rarity.UNCOMMON));
    public static final RegistryObject<Item> ECARLATE = ITEMS.register("canne_ecarlate", () -> new BiomeRod("ecarlate", 2, 3, 0.25F, true, false, 640, Rarity.RARE));
    public static final ResourceLocation LAVA_TABLE = BehemothMoon.id("gameplay/peche_lave");

    public final String key;
    public final int lure, luck;
    public final float twice;
    public final boolean lava, lamp;

    BiomeRod(String key, int lure, int luck, float twice, boolean lava, boolean lamp, int durability, Rarity rarity) {
        super(new Item.Properties().durability(durability).rarity(rarity));
        this.key = key;
        this.lure = lure;
        this.luck = luck;
        this.twice = twice;
        this.lava = lava;
        this.lamp = lamp;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.fishing != null) {
            if (!level.isClientSide) {
                int dmg = player.fishing.retrieve(stack);
                stack.hurtAndBreak(dmg, player, p -> p.broadcastBreakEvent(hand));
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 1.0F,
                    0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
            player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
        } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F,
                    0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
            if (!level.isClientSide) {
                int speed = Math.min(5, EnchantmentHelper.getFishingSpeedBonus(stack) + lure);
                int fortune = EnchantmentHelper.getFishingLuckBonus(stack) + luck;
                level.addFreshEntity(lava ? new LavaHook(player, level, fortune, speed) : new FishingHook(player, level, fortune, speed));
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            player.gameEvent(GameEvent.ITEM_INTERACT_START);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("behemothmoon.canne." + key).withStyle(ChatFormatting.GRAY));
    }

    static BiomeRod held(Player p) {
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if (s.getItem() instanceof BiomeRod r) {
                return r;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- the Val's lure: a light that follows the bobber

    private static final Map<UUID, BlockPos> LAMPS = new HashMap<>();

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player.level() instanceof ServerLevel level)) {
            return;
        }
        Player p = e.player;
        BiomeRod rod = held(p);
        FishingHook hook = p.fishing;
        BlockPos want = null;
        if (rod != null && rod.lamp && hook != null && !hook.isRemoved()) {
            BlockPos at = hook.blockPosition();
            BlockState s = level.getBlockState(at);
            boolean source = s.is(Blocks.WATER) && s.getFluidState().isSource();
            if (hook.isInWater() || level.getFluidState(at).is(FluidTags.WATER)) {
                want = source || s.is(Blocks.LIGHT) ? at : null;
            }
            if (p.tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.GLOW, hook.getX(), hook.getY() + 0.15, hook.getZ(), 1, 0.12, 0.05, 0.12, 0.0);
            }
        }
        BlockPos had = LAMPS.get(p.getUUID());
        if (had != null && !had.equals(want)) {
            unlight(level, had);
            LAMPS.remove(p.getUUID());
        }
        if (want != null && !want.equals(had)) {
            BlockState s = level.getBlockState(want);
            if (s.is(Blocks.WATER)) {
                level.setBlock(want, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12).setValue(BlockStateProperties.WATERLOGGED, true), 3);
                LAMPS.put(p.getUUID(), want.immutable());
            }
        }
    }

    private static void unlight(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(Blocks.LIGHT)) {
            level.setBlock(pos, s.getValue(BlockStateProperties.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        }
    }

    @SubscribeEvent
    public static void left(PlayerEvent.PlayerLoggedOutEvent e) {
        BlockPos had = LAMPS.remove(e.getEntity().getUUID());
        if (had != null && e.getEntity().level() instanceof ServerLevel level) {
            unlight(level, had);
        }
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent e) {
        for (var p : e.getServer().getPlayerList().getPlayers()) {
            BlockPos had = LAMPS.remove(p.getUUID());
            if (had != null) {
                unlight(p.serverLevel(), had);
            }
        }
        LAMPS.clear();
    }

    // ---------------------------------------------------------------- the scarlet rod's hook: it floats on lava too

    public static class LavaHook extends FishingHook {
        private final int fortune, speed;
        private boolean bobbing;
        private int wait = -1, bite;

        public LavaHook(Player p, Level level, int fortune, int speed) {
            super(p, level, fortune, speed);
            this.fortune = fortune;
            this.speed = speed;
        }

        @Override
        public boolean fireImmune() {
            return true;
        }

        private boolean stop(Player p) {
            boolean rod = p.getMainHandItem().canPerformAction(ToolActions.FISHING_ROD_CAST) || p.getOffhandItem().canPerformAction(ToolActions.FISHING_ROD_CAST);
            return p.isRemoved() || !p.isAlive() || !rod || distanceToSqr(p) > 1024.0;
        }

        @Override
        public void tick() {
            if (level().isClientSide || !(bobbing || level().getFluidState(blockPosition()).is(FluidTags.LAVA))) {
                super.tick();
                return;
            }
            baseTick();
            Player p = getPlayerOwner();
            if (p == null || stop(p)) {
                discard();
                return;
            }
            BlockPos bp = blockPosition();
            FluidState fs = level().getFluidState(bp);
            float h = fs.is(FluidTags.LAVA) ? fs.getHeight(level(), bp) : 0.0F;
            if (!bobbing) {
                bobbing = true;
                setDeltaMovement(getDeltaMovement().multiply(0.3, 0.2, 0.3));
            }
            Vec3 v = getDeltaMovement();
            if (h > 0) {
                double d = getY() + v.y - bp.getY() - h;
                if (Math.abs(d) < 0.01) {
                    d += Math.signum(d) * 0.1;
                }
                setDeltaMovement(v.x * 0.9, v.y - d * random.nextFloat() * 0.2, v.z * 0.9);
                fish();
            } else {
                setDeltaMovement(v.add(0, -0.03, 0));
                if (onGround()) {
                    bobbing = false; // out of the lava: the ordinary hook again
                }
            }
            move(MoverType.SELF, getDeltaMovement());
            updateRotation();
            setDeltaMovement(getDeltaMovement().scale(0.92));
            reapplyPosition();
        }

        private void fish() {
            ServerLevel level = (ServerLevel) level();
            if (bite > 0) {
                if (--bite <= 0) {
                    wait = -1;
                }
                return;
            }
            if (wait < 0) {
                wait = Math.max(40, Mth.nextInt(random, 100, 600) - speed * 100);
            } else if (--wait <= 0) {
                bite = Mth.nextInt(random, 20, 40); // it bites: pull now
                playSound(SoundEvents.LAVA_POP, 1.0F, 0.8F + random.nextFloat() * 0.4F);
                level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.1, getZ(), 6, 0.2, 0.05, 0.2, 0.0);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.3, getZ(), 4, 0.15, 0.1, 0.15, 0.01);
                setDeltaMovement(getDeltaMovement().add(0, -0.35, 0));
            } else if (wait < 50 && wait % 8 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, getX() + (random.nextDouble() - 0.5) * wait / 12.0, getY() + 0.1,
                        getZ() + (random.nextDouble() - 0.5) * wait / 12.0, 1, 0, 0.02, 0, 0.0); // something comes
            }
        }

        @Override
        public int retrieve(ItemStack rod) {
            Player p = getPlayerOwner();
            if (level().isClientSide || p == null || !bobbing) {
                return super.retrieve(rod);
            }
            int dmg = 0;
            if (bite > 0 && level() instanceof ServerLevel level) {
                LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
                        .withParameter(LootContextParams.TOOL, rod).withParameter(LootContextParams.THIS_ENTITY, this)
                        .withLuck(fortune + p.getLuck()).create(LootContextParamSets.FISHING);
                for (ItemStack s : level.getServer().getLootData().getLootTable(LAVA_TABLE).getRandomItems(params)) {
                    ItemEntity it = new ItemEntity(level, getX(), getY() + 0.3, getZ(), s);
                    double dx = p.getX() - getX(), dy = p.getY() - getY(), dz = p.getZ() - getZ();
                    it.setDeltaMovement(dx * 0.1, dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08 + 0.1, dz * 0.1);
                    it.setInvulnerable(true); // out of the lava without burning
                    level.addFreshEntity(it);
                    p.awardStat(Stats.FISH_CAUGHT, 1);
                }
                level.addFreshEntity(new ExperienceOrb(level, p.getX(), p.getY() + 0.5, p.getZ() + 0.5, random.nextInt(6) + 2));
                if (p instanceof net.minecraft.server.level.ServerPlayer sp) {
                    dev.behemothmoon.advancement.ModTriggers.award(sp, "peche_lave"); // v2.32.0 - haut fait
                }
                dmg = 1;
            }
            discard();
            return dmg;
        }
    }

    // ---------------------------------------------------------------- double catches

    /** The Isles' and the scarlet rods' double catches: the first fish (or, from lava, the first catch) twice. */
    public static class Twice extends LootModifier {
        public static final Supplier<Codec<Twice>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(i -> codecStart(i).apply(i, Twice::new)));
        private static final ResourceLocation FISHING = new ResourceLocation("minecraft", "gameplay/fishing");

        public Twice(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
            ResourceLocation id = ctx.getQueriedLootTableId();
            ItemStack tool = ctx.getParamOrNull(LootContextParams.TOOL);
            if (tool == null || !(tool.getItem() instanceof BiomeRod rod) || rod.twice <= 0 || loot.isEmpty()
                    || !(FISHING.equals(id) || LAVA_TABLE.equals(id)) || ctx.getRandom().nextFloat() >= rod.twice) {
                return loot;
            }
            for (ItemStack s : loot) {
                if (s.is(ItemTags.FISHES) || LAVA_TABLE.equals(id)) {
                    loot.add(s.copy());
                    break;
                }
            }
            return loot;
        }

        @Override
        public Codec<? extends IGlobalLootModifier> codec() {
            return CODEC.get();
        }
    }
}
