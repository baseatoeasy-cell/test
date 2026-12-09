package dev.behemothmoon.farm;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ValeFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * v2.20.0 - what the Vale's wildlife leaves behind (sheet 05), on the server, by the world's game time:
 * <ul>
 * <li>Plieur de cime: perched on a jade in flower, now and then 1 Pollen de jade on the leaves (6 000 ticks between two
 * for one Plieur); perched, 1 Membrane de mue every 48 000 ticks at most.</li>
 * <li>Sonde-roche: at the second knock of a sounding, 1 Plaquette de résonance by the wall (6 000 ticks at most).</li>
 * <li>Deux-Rames: digging at the foot of an adult frond, at tick 22, dislodges 1 Perle de lune (one per 8 x 8 water
 * sector every 6 000 ticks, shared by the fish there).</li>
 * <li>Dragon de jade: rising calm after its rest, 2 Écailles draconiques where it lay (48 000 ticks at most); defeated
 * for the first time in its territory, 1 scale (remembered for the world).</li>
 * <li>Jade draconique trim: 5 % knockback resistance per trimmed piece, 15 % at most.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class FaunaGoods {

    private record Task(ServerLevel level, long at, Runnable run) {
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final java.util.Map<Long, Long> PEARL_SECTORS = new java.util.HashMap<>();
    private static final UUID TRIM_KNOCKBACK = UUID.fromString("6d1d2f5e-5c2e-4b9a-9d6b-1a5e0a7d3c11");

    private FaunaGoods() {
    }

    /** Runs a task on the server after some ticks. */
    public static void later(ServerLevel level, int ticks, Runnable run) {
        synchronized (TASKS) {
            TASKS.add(new Task(level, level.getGameTime() + ticks, run));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        List<Task> due = new ArrayList<>();
        synchronized (TASKS) {
            for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
                Task t = it.next();
                if (t.level.getGameTime() >= t.at) {
                    due.add(t);
                    it.remove();
                }
            }
        }
        due.forEach(t -> t.run.run());
    }

    /** Called every tick by the creatures (server), after their clip moved on. */
    public static void tick(BehemoonCreature m, String clip, float prev, float now) {
        ServerLevel level = (ServerLevel) m.level();
        long time = level.getGameTime();
        switch (m.baseSpecies().id) {
            case "plieur_de_cime" -> {
                if (!clip.equals("perche") || m.tickCount % 100 != 0) {
                    return;
                }
                BlockPos below = m.blockPosition().below();
                if (level.getBlockState(below).is(BehemoonBlocks.JADE_BLOSSOM_LEAVES.get()) && time >= m.goodsNext[0] && m.getRandom().nextInt(4) == 0) {
                    m.goodsNext[0] = time + 6000L;
                    m.spawnAtLocation(new ItemStack(ValeFarm.POLLEN.get()));
                }
                if (m.goodsNext[1] == 0L) {
                    m.goodsNext[1] = time + 12000L + m.getRandom().nextInt(36000);
                }
                if (time >= m.goodsNext[1] && level.getBlockState(below).is(net.minecraft.tags.BlockTags.LEAVES)) {
                    m.goodsNext[1] = time + 48000L;
                    m.spawnAtLocation(new ItemStack(ValeFarm.MEMBRANE.get()));
                }
            }
            // v2.21.0 - the caves (delivery "Faune des grottes")
            case "papillon_des_voutes" -> {
                // at the end of the sip (tick 25 of butinage), once per 12 000 ticks: a Paillette on the ledge under it
                if (clip.equals("papillon.butinage") && prev < 1.24F && now >= 1.24F && time >= m.goodsNext[0]) {
                    BlockPos vine = null;
                    for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-1, -1, -1), m.blockPosition().offset(1, 1, 1))) {
                        if (level.getBlockState(q).getBlock() instanceof dev.behemothmoon.block.MoonVineBlock) {
                            vine = q.immutable();
                            break;
                        }
                    }
                    if (vine == null || !dev.behemothmoon.creature.CreatureBrain.flowering(level, vine)) {
                        return;
                    }
                    BlockPos ledge = null;
                    for (int k = 1; k <= 10; k++) {
                        BlockPos q = m.blockPosition().below(k);
                        if (level.getBlockState(q).isFaceSturdy(level, q, net.minecraft.core.Direction.UP)) {
                            if (level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()) {
                                ledge = q.above();
                            }
                            break;
                        }
                    }
                    if (ledge == null) {
                        return;
                    }
                    m.goodsNext[0] = time + 12000L;
                    net.minecraft.world.entity.item.ItemEntity flake = new net.minecraft.world.entity.item.ItemEntity(level,
                            m.getX(), m.getY() - 0.1, m.getZ(), new ItemStack(ValeFarm.PAILLETTE.get()));
                    flake.setDeltaMovement(0, -0.02, 0);
                    level.addFreshEntity(flake);
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW, m.getX(), m.getY(), m.getZ(), 6, 0.1, 0.1, 0.1, 0.01);
                }
            }
            case "mousselet_des_corniches" -> {
                // the flank against the rock at 1.37 s of frottement, once per 18 000 ticks: one Mousse douce beside it
                if (clip.equals("mousselet.frottement") && prev < 1.37F && now >= 1.37F && time >= m.goodsNext[0]) {
                    BlockPos rock = dev.behemothmoon.creature.CreatureBrain.flankRock(m);
                    BlockPos at = m.blockPosition();
                    if (rock == null || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                        return;
                    }
                    m.goodsNext[0] = time + 18000L;
                    net.minecraft.world.phys.Vec3 c = net.minecraft.world.phys.Vec3.atBottomCenterOf(at).lerp(net.minecraft.world.phys.Vec3.atBottomCenterOf(rock), 0.3);
                    net.minecraft.world.entity.item.ItemEntity moss = new net.minecraft.world.entity.item.ItemEntity(level, c.x, at.getY() + 0.2, c.z,
                            new ItemStack(ValeFarm.MOUSSE_DOUCE.get()));
                    moss.setDeltaMovement(0, 0.05, 0);
                    level.addFreshEntity(moss);
                }
            }
            case "sonde_roche" -> {
                if (clip.equals("sondage") && prev < 1.70F && now >= 1.70F && time >= m.goodsNext[0] && m.getRandom().nextInt(3) == 0) {
                    m.goodsNext[0] = time + 6000L;
                    m.spawnAtLocation(new ItemStack(ValeFarm.PLAQUETTE.get()));
                }
            }
            case "deux_rames" -> {
                if (clip.equals("fouille-rive") && prev < 1.1F && now >= 1.1F) {
                    BlockPos frond = null;
                    for (BlockPos p : BlockPos.betweenClosed(m.blockPosition().offset(-2, -2, -2), m.blockPosition().offset(2, 1, 2))) {
                        var s = level.getBlockState(p);
                        if (s.is(BehemoonBlocks.LUMEN_FROND.get()) && s.getValue(LumenFrondBlock.AGE) == 3) {
                            frond = p.immutable();
                            break;
                        }
                    }
                    long sector = (((long) (m.getBlockX() >> 3)) << 32) ^ ((m.getBlockZ() >> 3) & 0xffffffffL);
                    Long last = PEARL_SECTORS.get(sector);
                    if (frond != null && (last == null || time - last >= 6000L)) {
                        PEARL_SECTORS.put(sector, time);
                        net.minecraft.world.entity.item.ItemEntity pearl = new net.minecraft.world.entity.item.ItemEntity(level,
                                frond.getX() + 0.5, frond.getY() + 0.2, frond.getZ() + 0.5, new ItemStack(BehemoonBlocks.MOON_PEARLS.get()));
                        pearl.setDeltaMovement(0, 0.05, 0);
                        level.addFreshEntity(pearl);
                    }
                }
            }
            // v2.21.1 (Alexandre): no more scales lying about - only an axe of Behemoon on the dragon, or its death
            default -> {
            }
        }
    }

    /**
     * v2.21.1 - the Jade Dragon's scales (Alexandre: only by an axe of the dimension on the dragon, or by killing it):
     * on its death, 3 to 5 scales and one more per level of Looting.
     */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof BehemoonCreature m) || m.level().isClientSide || !m.baseSpecies().id.equals("dragon_de_jade")) {
            return;
        }
        int looting = event.getSource().getEntity() instanceof LivingEntity killer
                ? net.minecraft.world.item.enchantment.EnchantmentHelper.getMobLooting(killer) : 0;
        m.spawnAtLocation(new ItemStack(ValeFarm.ECAILLE.get(), 3 + m.getRandom().nextInt(3) + looting));
    }

    /**
     * v2.21.1 - scaling a living dragon: right-click it with an axe of Behemoon (tag behemothmoon:dragon_scale_axes:
     * lunar silver, selenite, sanguinite, heliorite). 1 or 2 scales, 8 of the axe's durability; the scales grow back in
     * 10 minutes. It does not like it: awake or asleep, it turns on whoever did it.
     */
    public static net.minecraft.world.InteractionResult scale(BehemoonCreature m, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack axe = player.getItemInHand(hand);
        if (!m.baseSpecies().id.equals("dragon_de_jade") || !axe.is(net.minecraft.tags.ItemTags.create(BehemothMoon.id("dragon_scale_axes")))) {
            return null;
        }
        if (m.level().isClientSide) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        long now = m.level().getGameTime();
        if (now < m.goodsNext[1]) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.dragon.scales_regrowing"), true);
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        m.goodsNext[1] = now + 12000L;
        m.spawnAtLocation(new ItemStack(ValeFarm.ECAILLE.get(), 1 + m.getRandom().nextInt(2)));
        axe.hurtAndBreak(8, player, p -> p.broadcastBreakEvent(hand));
        m.level().playSound(null, m, net.minecraft.sounds.SoundEvents.SHEEP_SHEAR, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 0.5F);
        if (!player.getAbilities().instabuild) {
            m.setTarget(player);
        }
        m.lastAlarm = now;
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    /** Jade draconique trims: knockback resistance, applied once on each change of armour. */
    @SubscribeEvent
    public static void onEquip(LivingEquipmentChangeEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getSlot().getType() != EquipmentSlot.Type.ARMOR) {
            return;
        }
        int n = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = e.getItemBySlot(slot);
            var trim = ArmorTrim.getTrim(e.level().registryAccess(), s);
            if (trim.isPresent() && trim.get().material().unwrapKey().map(k -> k.location().getPath().equals("jade_draconique")
                    && k.location().getNamespace().equals(BehemothMoon.MOD_ID)).orElse(false)) {
                n++;
            }
        }
        AttributeInstance kb = e.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb == null) {
            return;
        }
        kb.removeModifier(TRIM_KNOCKBACK);
        if (n > 0) {
            kb.addTransientModifier(new AttributeModifier(TRIM_KNOCKBACK, "Jade draconique trim", Math.min(0.15, 0.05 * n),
                    AttributeModifier.Operation.ADDITION));
        }
    }

    /** The territories whose dragon has been beaten once. */
    public static final class Victories extends SavedData {
        private final Set<Long> cells = new HashSet<>();

        static Victories get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Victories::load, Victories::new, "behemothmoon_dragon_victories");
        }

        static Victories load(CompoundTag tag) {
            Victories v = new Victories();
            for (long l : tag.getLongArray("Cells")) {
                v.cells.add(l);
            }
            return v;
        }

        boolean add(long cell) {
            boolean added = cells.add(cell);
            if (added) {
                setDirty();
            }
            return added;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.put("Cells", new LongArrayTag(cells.stream().mapToLong(Long::longValue).toArray()));
            return tag;
        }
    }
}
