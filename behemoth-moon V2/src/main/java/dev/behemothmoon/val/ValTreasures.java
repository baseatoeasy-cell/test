package dev.behemothmoon.val;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.33.0 - the Selenian masters' twelve treasures, made end-game (Alexandre, 19/12: "boost-les, plus utiles, plus
 * forts, des recharges plus basses ; la lanterne au moins 64 blocs"). First drawn by ChatGPT (commerce V5). Every
 * effect is resolved by the server; each treasure has its own recharge. They never break and do not burn.
 */
public final class ValTreasures extends Item {
    private static final String MOD = "behemothmoon";
    private static final DeferredRegister<Item> REG = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();
    private static final String[] IDS = {"faucille_ilun", "grelot_prairies", "bobine_brume", "rosee_cimes", "amphore_gue", "nacre_racines", "diapason_voutes",
            "etau_nomade", "lanterne_ronde", "encensoir_frondes", "sceau_courrier", "oculaire_ilun"};
    /** Recharge in seconds. */
    private static final int[] SECONDS = {3, 15, 30, 20, 45, 60, 15, 20, 20, 45, 5, 60};
    private static final TagKey<Block> ORES = TagKey.create(net.minecraft.core.registries.Registries.BLOCK, new ResourceLocation("forge", "ores"));
    /** The tuning fork's glowing ore markers, and when they go. */
    private static final Map<UUID, Long> MARKERS = new HashMap<>();
    private static final String MARKER_TAG = "behemothmoon_diapason";
    private final int role;

    private ValTreasures(int role) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.role = role;
    }

    public static void register(IEventBus bus) {
        for (int i = 0; i < IDS.length; i++) {
            int j = i;
            ALL.add(REG.register(IDS[j], () -> new ValTreasures(j)));
        }
        REG.register(bus);
        MinecraftForge.EVENT_BUS.addListener(ValTreasures::fall);
        MinecraftForge.EVENT_BUS.addListener(ValTreasures::serverTick);
        MinecraftForge.EVENT_BUS.addListener(ValTreasures::join);
    }

    @Override
    public void appendHoverText(ItemStack s, Level w, List<Component> lines, TooltipFlag f) {
        lines.add(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("behemothmoon.val.tresor.recharge", SECONDS[role]).withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack held = user.getItemInHand(hand);
        if (user.isSpectator() || user.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(held);
        }
        if (world.isClientSide) {
            return InteractionResultHolder.success(held);
        }
        if (!(world instanceof ServerLevel w) || !(user instanceof ServerPlayer p)) {
            return InteractionResultHolder.pass(held);
        }
        boolean used = switch (role) {
            case 0 -> reap(w, p);
            case 1 -> herd(w, p);
            case 2 -> aid(w, p, 16, e -> {
                effect(e, MobEffects.SLOW_FALLING, 1200, 0);
                effect(e, MobEffects.JUMP, 1200, 1);
            });
            case 3 -> grow(w, p);
            case 4 -> aid(w, p, 16, e -> {
                effect(e, MobEffects.CONDUIT_POWER, 3600, 0);
                effect(e, MobEffects.DOLPHINS_GRACE, 3600, 0);
            });
            case 5 -> {
                effect(p, MobEffects.WATER_BREATHING, 9600, 0);
                effect(p, MobEffects.NIGHT_VISION, 9600, 0);
                glow(w, p, 64, 600, e -> e instanceof WaterAnimal || e instanceof Drowned || e instanceof Guardian
                        || e instanceof dev.behemothmoon.creature.BehemoonCreature c && c.isInWater());
                yield true;
            }
            case 6 -> ores(w, p);
            case 7 -> repair(p, hand);
            case 8 -> glow(w, p, 96, 800, e -> e instanceof Enemy || e instanceof Mob m && m.getTarget() == p) > 0;
            case 9 -> aid(w, p, 12, e -> {
                for (MobEffectInstance i : new ArrayList<>(e.getActiveEffects())) {
                    if (i.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                        e.removeEffect(i.getEffect());
                    }
                }
                e.clearFire();
                effect(e, MobEffects.REGENERATION, 300, 1);
                effect(e, MobEffects.ABSORPTION, 1200, 1);
            });
            case 10 -> recall(w, p);
            case 11 -> {
                effect(p, MobEffects.NIGHT_VISION, 12000, 0);
                glow(w, p, 64, 400, e -> true);
                long t = Math.floorMod(w.getDayTime(), 24000L);
                p.displayClientMessage(Component.translatable(t < 12000 ? "behemothmoon.val.oculaire.crepuscule" : "behemothmoon.val.oculaire.aube",
                        ((t < 12000 ? 12000 : 24000) - t + 19) / 20), true);
                yield true;
            }
            default -> false;
        };
        if (!used) {
            // v2.34.0 - a dull note: nothing to do here (Alexandre: "avec un son")
            w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 0.6F);
            p.displayClientMessage(Component.translatable(role == 7 ? "behemothmoon.val.etau.usage" : "behemothmoon.val.tresor.rien"), true);
            return InteractionResultHolder.fail(held);
        }
        p.getCooldowns().addCooldown(this, 20 * SECONDS[role]);
        sound(w, p, role);
        w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 10, .4, .5, .4, .02);
        w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 8, .3, .5, .3, .03);
        return InteractionResultHolder.consume(held);
    }

    private static void effect(LivingEntity e, MobEffect f, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(f, ticks, amp, false, true, true));
    }

    private static int glow(ServerLevel w, ServerPlayer p, int radius, int ticks, java.util.function.Predicate<LivingEntity> which) {
        int n = 0;
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius))) {
            if (e.isAlive() && e != p && !(e instanceof Player) && p.distanceToSqr(e) <= (double) radius * radius && which.test(e)) {
                effect(e, MobEffects.GLOWING, ticks, 0);
                if (++n == 160) {
                    break;
                }
            }
        }
        return n;
    }

    /** The bearer, his allies (same team), and for the censer the villagers: within the radius. */
    private static boolean aid(ServerLevel w, ServerPlayer p, int radius, java.util.function.Consumer<LivingEntity> what) {
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius))) {
            if (!e.isAlive() || p.distanceToSqr(e) > (double) radius * radius) {
                continue;
            }
            boolean friend = e == p || e instanceof Player && p.isAlliedTo(e) || e instanceof Villager
                    || e instanceof TamableAnimal t && p.getUUID().equals(t.getOwnerUUID());
            if (friend) {
                what.accept(e);
            }
        }
        return true;
    }

    /** The meadow bell: the herd animals within 48 blocks come to you, and all the animals within 96 shine for 30 s. */
    private static boolean herd(ServerLevel w, ServerPlayer p) {
        int n = glow(w, p, 96, 600, ValTreasures::passive);
        long until = w.getGameTime() + 300;
        for (net.minecraft.world.entity.Mob a : w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(48),
                a -> a.isAlive() && passive(a) && !(a instanceof TamableAnimal t && t.isOrderedToSit()))) {
            if (a instanceof dev.behemothmoon.creature.BehemoonCreature c) {
                c.calledBy = p.getUUID();
                c.calledUntil = until;
            }
            CALLED.put(a.getUUID(), new Call(p.getUUID(), until, w.dimension()));
            a.getNavigation().moveTo(p, 1.25);
        }
        return n > 0;
    }

    /**
     * v2.34.0 - every animal, the Overworld's and Béhémoon's (Alexandre: "ça devrait attirer tous les animaux, le
     * Sautefaille, le Plieur de cime…"): not the monsters, the Legion, the guards, nor the creatures that hunt or bite
     * (Jade Dragon, Lynx, Fendécume, Prionosuchus, Kraken).
     */
    static boolean passive(LivingEntity e) {
        if (e instanceof Enemy || e instanceof Player) {
            return false;
        }
        if (e instanceof dev.behemothmoon.creature.BehemoonCreature c) {
            var s = c.baseSpecies();
            return !"monster".equals(s.category) && !s.behavior.has("legion") && !s.behavior.has("guard") && !s.behavior.has("drake")
                    && !java.util.Set.of("dragon_de_jade", "lynx_du_val", "fendecume", "prionosuchus_des_greves", "kraken_des_profondeurs").contains(s.id);
        }
        return e instanceof Animal || e instanceof WaterAnimal || e instanceof net.minecraft.world.entity.ambient.AmbientCreature;
    }

    /** The animals called by the bell: they keep coming to their caller for 15 s (their own goals would lead them off). */
    private record Call(UUID player, long until, net.minecraft.resources.ResourceKey<Level> dim) {
    }

    private static final Map<UUID, Call> CALLED = new HashMap<>();

    /** v2.34.0 - each treasure has its own sound (Alexandre: "avec un son"). */
    private static void sound(ServerLevel w, ServerPlayer p, int role) {
        record S(net.minecraft.sounds.SoundEvent e, float v, float pitch) {
        }
        S[] all = switch (role) {
            case 0 -> new S[]{new S(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.3F), new S(net.minecraft.sounds.SoundEvents.CROP_BREAK, 1.0F, 1.0F)};
            case 1 -> new S[]{new S(net.minecraft.sounds.SoundEvents.BELL_BLOCK, 1.0F, 1.6F), new S(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 1.2F)};
            case 2 -> new S[]{new S(net.minecraft.sounds.SoundEvents.WOOL_PLACE, 1.0F, 0.8F), new S(net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, 0.7F, 1.4F)};
            case 3 -> new S[]{new S(net.minecraft.sounds.SoundEvents.BONE_MEAL_USE, 1.0F, 1.0F), new S(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F)};
            case 4 -> new S[]{new S(net.minecraft.sounds.SoundEvents.CONDUIT_ACTIVATE, 0.8F, 1.2F), new S(net.minecraft.sounds.SoundEvents.GENERIC_SPLASH, 0.6F, 1.0F)};
            case 5 -> new S[]{new S(net.minecraft.sounds.SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.0F, 1.0F), new S(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.7F)};
            case 6 -> new S[]{new S(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.0F), new S(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0F, 1.5F)};
            case 7 -> new S[]{new S(net.minecraft.sounds.SoundEvents.ANVIL_USE, 0.7F, 1.4F), new S(net.minecraft.sounds.SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.0F)};
            case 8 -> new S[]{new S(net.minecraft.sounds.SoundEvents.LANTERN_PLACE, 1.0F, 0.8F), new S(net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.5F)};
            case 9 -> new S[]{new S(net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, 1.0F, 1.0F), new S(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, 0.5F, 1.6F)};
            case 10 -> new S[]{new S(net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.4F), new S(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 1.0F, 0.8F)};
            default -> new S[]{new S(net.minecraft.sounds.SoundEvents.SPYGLASS_USE, 1.0F, 1.0F), new S(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.6F)};
        };
        for (S x : all) {
            w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), x.e(), net.minecraft.sounds.SoundSource.PLAYERS, x.v(), x.pitch());
        }
    }

    private static boolean repair(ServerPlayer p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return false;
        }
        Item gem = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MOD, "selenite_gem"));
        ItemStack pay = p.getInventory().items.stream().filter(i -> !i.isEmpty() && i.is(gem)).findFirst().orElse(ItemStack.EMPTY);
        if (pay.isEmpty() && !p.getAbilities().instabuild) {
            return false;
        }
        boolean done = false;
        ItemStack off = p.getOffhandItem();
        if (!off.isEmpty()) {
            done = mend(off, 0.40);
        } else {
            for (ItemStack armour : p.getArmorSlots()) {
                done |= mend(armour, 0.20);
            }
        }
        if (done && !p.getAbilities().instabuild) {
            pay.shrink(1);
        }
        return done;
    }

    private static boolean mend(ItemStack s, double part) {
        if (s.isEmpty() || !s.isDamageableItem() || !s.isDamaged()) {
            return false;
        }
        s.setDamageValue(Math.max(0, s.getDamageValue() - (int) Math.ceil(s.getMaxDamage() * part)));
        return true;
    }

    /** The courier's seal: every item and experience orb within 32 blocks comes back to you (pickup rights kept). */
    private static boolean recall(ServerLevel w, ServerPlayer p) {
        int n = 0;
        AABB box = p.getBoundingBox().inflate(32);
        for (ItemEntity item : w.getEntitiesOfClass(ItemEntity.class, box, i -> i.isAlive() && i.distanceToSqr(p) <= 1024)) {
            item.setNoPickUpDelay();
            int before = item.getItem().getCount();
            item.playerTouch(p);
            if (item.isRemoved() || item.getItem().getCount() < before) {
                n++;
            }
        }
        for (ExperienceOrb orb : w.getEntitiesOfClass(ExperienceOrb.class, box, o -> o.isAlive() && o.distanceToSqr(p) <= 1024)) {
            p.takeXpDelay = 0;
            orb.playerTouch(p);
            n++;
        }
        return n > 0;
    }

    /** The vaults' tuning fork: every ore within 16 blocks shows through the rock for 20 s (64 at most). */
    private static boolean ores(ServerLevel w, ServerPlayer p) {
        int n = 0;
        long until = w.getGameTime() + 400;
        BlockPos at = p.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-16, -16, -16), at.offset(16, 16, 16))) {
            if (!b.closerToCenterThan(p.position(), 16)) {
                continue;
            }
            BlockState s = w.getBlockState(b);
            // v2.34.0 - the ores tag, or any block named as an ore (a pack without the tag found nothing)
            if (!s.is(ORES) && !ForgeRegistries.BLOCKS.getKey(s.getBlock()).getPath().endsWith("_ore")) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:block_display");
            tag.put("block_state", NbtUtils.writeBlockState(s));
            tag.putBoolean("Glowing", true);
            tag.putInt("glow_color_override", 0x6FF2D8);
            net.minecraft.nbt.ListTag tags = new net.minecraft.nbt.ListTag();
            tags.add(net.minecraft.nbt.StringTag.valueOf(MARKER_TAG));
            tag.put("Tags", tags);
            Entity marker = EntityType.loadEntityRecursive(tag, w, e -> {
                e.moveTo(b.getX(), b.getY(), b.getZ(), 0, 0);
                return e;
            });
            // v2.34.0 - known before it joins (the join check below turned every new marker away: the fork never showed an ore)
            if (marker != null) {
                MARKERS.put(marker.getUUID(), until);
            }
            if (marker != null && !w.addFreshEntity(marker)) {
                MARKERS.remove(marker.getUUID());
            } else if (marker != null) {
                if (++n == 64) {
                    break;
                }
            }
        }
        return n > 0;
    }

    /** The canopy dew: up to 24 plants in a 9 × 9 square grow to maturity. */
    private static boolean grow(ServerLevel w, ServerPlayer p) {
        if (!p.mayBuild()) {
            return false;
        }
        // v2.34.0 - around the block aimed at, or around the bearer's feet
        BlockPos aimed = p.pick(6, 0, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : p.blockPosition();
        int n = 0;
        for (BlockPos cur : BlockPos.betweenClosed(aimed.offset(-4, -1, -4), aimed.offset(4, 1, 4))) {
            BlockPos pos = cur.immutable();
            if (!w.mayInteract(p, pos)) {
                continue;
            }
            boolean grew = false;
            for (int k = 0; k < 8; k++) {
                BlockState s = w.getBlockState(pos);
                if (!(s.getBlock() instanceof BonemealableBlock b) || s.getBlock() instanceof net.minecraft.world.level.block.GrassBlock
                        || !b.isValidBonemealTarget(w, pos, s, false)) {
                    break;
                }
                b.performBonemeal(w, w.getRandom(), pos, s);
                grew = true;
            }
            if (grew) {
                w.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 4, .3, .3, .3, 0);
                if (++n == 24) {
                    break;
                }
            }
        }
        return n > 0;
    }

    /** The Ilun sickle: ripe crops in a 7 × 7 square harvested and replanted from their own harvest; half the time one more. */
    private static boolean reap(ServerLevel w, ServerPlayer p) {
        if (!p.mayBuild()) {
            return false;
        }
        // v2.34.0 - around the block aimed at, or around the bearer's feet
        BlockPos aimed = p.pick(6, 0, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : p.blockPosition();
        int n = 0;
        for (BlockPos cur : BlockPos.betweenClosed(aimed.offset(-3, -1, -3), aimed.offset(3, 1, 3))) {
            BlockPos pos = cur.immutable();
            BlockState s = w.getBlockState(pos);
            if (!(s.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(s) || !w.mayInteract(p, pos)) {
                continue;
            }
            List<ItemStack> drops = Block.getDrops(s, w, pos, null, p, p.getMainHandItem());
            ItemStack seed = crop.getCloneItemStack(w, pos, s);
            boolean replanted = false;
            for (ItemStack d : drops) {
                if (!replanted && !seed.isEmpty() && d.is(seed.getItem())) {
                    d.shrink(1);
                    replanted = true;
                }
            }
            if (!replanted) {
                continue;
            }
            if (w.random.nextBoolean()) {
                for (ItemStack d : drops) {
                    if (!d.isEmpty() && !d.is(seed.getItem())) {
                        d.grow(1);
                        break;
                    }
                }
            }
            w.setBlock(pos, crop.getStateForAge(0), 3);
            w.levelEvent(2001, pos, Block.getId(s));
            for (ItemStack d : drops) {
                if (!d.isEmpty() && !p.getInventory().add(d)) {
                    Block.popResource(w, pos, d);
                }
            }
            n++;
        }
        return n > 0;
    }

    /** The mist spool in either hand: no fall hurts. */
    private static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p && (p.getMainHandItem().getItem() instanceof ValTreasures a && a.role == 2
                || p.getOffhandItem().getItem() instanceof ValTreasures b && b.role == 2)) {
            e.setDamageMultiplier(0.0F);
        }
    }

    private static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 10 != 0) {
            return;
        }
        // the called animals keep coming
        if (!CALLED.isEmpty()) {
            Iterator<Map.Entry<UUID, Call>> calls = CALLED.entrySet().iterator();
            while (calls.hasNext()) {
                var c = calls.next();
                ServerLevel l = e.getServer().getLevel(c.getValue().dim());
                Entity a = l == null ? null : l.getEntity(c.getKey());
                Player who = l == null ? null : l.getPlayerByUUID(c.getValue().player());
                if (!(a instanceof net.minecraft.world.entity.Mob mob) || who == null || !mob.isAlive() || l.getGameTime() > c.getValue().until()) {
                    calls.remove();
                    continue;
                }
                if (mob.distanceToSqr(who) > 9.0) {
                    mob.getNavigation().moveTo(who, 1.25);
                } else {
                    mob.getNavigation().stop();
                    mob.getLookControl().setLookAt(who);
                }
            }
        }
        if (MARKERS.isEmpty()) {
            return;
        }
        long now = e.getServer().overworld().getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = MARKERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> m = it.next();
            if (now < m.getValue()) {
                continue;
            }
            for (ServerLevel l : e.getServer().getAllLevels()) {
                Entity x = l.getEntity(m.getKey());
                if (x != null) {
                    x.discard();
                }
            }
            it.remove();
        }
    }

    /** A marker saved by a stop before its time is not brought back. */
    private static void join(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity().getTags().contains(MARKER_TAG) && !MARKERS.containsKey(e.getEntity().getUUID())) {
            e.setCanceled(true);
        }
    }
}
