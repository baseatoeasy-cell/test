package dev.behemothmoon.gear;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.MoonArmorItem;
import dev.behemothmoon.item.MoonMaterials;
import dev.behemothmoon.registry.CampFarm;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.UUID;

/**
 * v2.31.0 - the Drake de Vesh's gear (Alexandre, 15/12: its items served only the mantle). Made from the selenite
 * pieces (and the elytra) with the drake's scales, membranes, crystals and stinger:
 * <ul>
 * <li>the armour, a little above the selenite (60 armour, toughness 10.5); the full set: no harm from fire, lava or
 * scarlet magma, and whoever strikes its wearer in melee catches fire;</li>
 * <li>the glaive: a polearm with the stinger for a blade, a block longer reach, Poison II and fire on each blow;</li>
 * <li>the shield: whoever it blocks in melee catches fire;</li>
 * <li>the elytra: jump while gliding for a wing beat (a push forward and up), once every 8 seconds.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class VeshGear {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    public static final RegistryObject<Item> HELMET = armor("vesh_helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> CHESTPLATE = armor("vesh_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> LEGGINGS = armor("vesh_leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BOOTS = armor("vesh_boots", ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> GLAIVE = ITEMS.register("vesh_glaive", Glaive::new);
    public static final RegistryObject<Item> SHIELD = ITEMS.register("vesh_shield", Shield::new);
    public static final RegistryObject<Item> ELYTRA = ITEMS.register("vesh_elytra", Elytra::new);

    /** The wing beat's recharge (ticks). */
    public static final int FLAP_COOLDOWN = 160;

    private VeshGear() {
    }

    private static RegistryObject<Item> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new MoonArmorItem(MoonMaterials.MoonArmor.VESH, type, new Item.Properties().fireResistant().rarity(Rarity.RARE)) {
            @Override
            public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
                t.add(Component.translatable("behemothmoon.vesh.set").withStyle(ChatFormatting.GOLD));
                t.add(Component.translatable("behemothmoon.vesh.set.feu").withStyle(ChatFormatting.GRAY));
                t.add(Component.translatable("behemothmoon.vesh.set.riposte").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    static Ingredient scale() {
        return Ingredient.of(CampFarm.ECAILLE_VESH.get());
    }

    // ---------------------------------------------------------------- the glaive

    enum VeshTier implements Tier {
        INSTANCE;

        @Override
        public int getUses() {
            return 4000;
        }

        @Override
        public float getSpeed() {
            return 12.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 6.0F;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 18;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return scale();
        }
    }

    private static final UUID REACH = UUID.fromString("5d7a1c2e-9b3f-4e61-8a2d-1f0c3b9e7a51");

    public static class Glaive extends SwordItem {
        private final Multimap<Attribute, AttributeModifier> mods;

        Glaive() {
            super(VeshTier.INSTANCE, 21, -2.6F, new Item.Properties().fireResistant().rarity(Rarity.RARE)); // v2.32.0 - 28 attack
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
            b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Vesh glaive reach", 1.0, AttributeModifier.Operation.ADDITION));
            mods = b.build();
        }

        @Override
        @SuppressWarnings("deprecation")
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.MAINHAND ? mods : super.getDefaultAttributeModifiers(slot);
        }

        /** v2.32.0 - its own cleave (up to 3 enemies a swing) replaces the sword's sweep. */
        @Override
        public boolean canPerformAction(ItemStack stack, net.minecraftforge.common.ToolAction action) {
            return action != net.minecraftforge.common.ToolActions.SWORD_SWEEP && super.canPerformAction(stack, action);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), attacker);
            if (!target.fireImmune()) {
                target.setSecondsOnFire(4);
            }
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.vesh.glaive").withStyle(ChatFormatting.GRAY));
        }
    }

    // ---------------------------------------------------------------- the shield

    public static class Shield extends ShieldItem {
        Shield() {
            super(new Item.Properties().durability(1200).fireResistant().rarity(Rarity.RARE));
        }

        @Override
        public boolean isValidRepairItem(ItemStack s, ItemStack repair) {
            return scale().test(repair) || repair.is(fr.behemoon.syrkha.SyrkhaModule.MEMBRANE.get());
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.vesh.bouclier").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
            consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
                @Override
                public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return dev.behemothmoon.client.VeshClient.shieldRenderer();
                }
            });
        }
    }

    // ---------------------------------------------------------------- the elytra

    public static class Elytra extends ElytraItem {
        Elytra() {
            super(new Item.Properties().durability(640).fireResistant().rarity(Rarity.RARE));
        }

        @Override
        public boolean isValidRepairItem(ItemStack s, ItemStack repair) {
            return repair.is(fr.behemoon.syrkha.SyrkhaModule.MEMBRANE.get());
        }

        @Override
        public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
            return ElytraItem.isFlyEnabled(stack);
        }

        @Override
        public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int ticks) {
            if (!entity.level().isClientSide) {
                int next = ticks + 1;
                if (next % 10 == 0) {
                    if (next % 20 == 0) {
                        stack.hurtAndBreak(1, entity, e -> e.broadcastBreakEvent(EquipmentSlot.CHEST));
                    }
                    entity.gameEvent(net.minecraft.world.level.gameevent.GameEvent.ELYTRA_GLIDE);
                }
            }
            return true;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.vesh.elytres").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The wing beat, asked by the client (jump while gliding): checked here. */
    public static void flap(ServerPlayer p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!p.isFallFlying() || !chest.is(ELYTRA.get()) || !ElytraItem.isFlyEnabled(chest) || p.getCooldowns().isOnCooldown(chest.getItem())) {
            return;
        }
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(p.getDeltaMovement().scale(0.6).add(look.scale(1.05)).add(0, 0.45, 0));
        p.hurtMarked = true;
        p.getCooldowns().addCooldown(chest.getItem(), FLAP_COOLDOWN);
        chest.hurtAndBreak(3, p, e -> e.broadcastBreakEvent(EquipmentSlot.CHEST));
        dev.behemothmoon.network.BMNetwork.veshFlapFx(p); // v2.32.0 - the wings beat on every screen
        dev.behemothmoon.advancement.ModTriggers.award(p, "battement");
        var wing = fr.behemoon.syrkha.SyrkhaModule.SOUNDS.get("wing");
        if (wing != null) {
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), wing.get(), SoundSource.PLAYERS, 0.9F, 1.35F);
        }
    }

    // ---------------------------------------------------------------- the set's effects

    public static boolean fullSet(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.HEAD).is(HELMET.get()) && e.getItemBySlot(EquipmentSlot.CHEST).is(CHESTPLATE.get())
                && e.getItemBySlot(EquipmentSlot.LEGS).is(LEGGINGS.get()) && e.getItemBySlot(EquipmentSlot.FEET).is(BOOTS.get());
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent e) {
        LivingEntity v = e.getEntity();
        if (!v.level().isClientSide && e.getSource().is(DamageTypeTags.IS_FIRE) && fullSet(v)) {
            e.setCanceled(true); // fire, lava, the scarlet magma's heat: nothing
            v.clearFire();
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide) {
            return;
        }
        var src = e.getSource();
        if (!cleaving && src.getEntity() instanceof Player p && src.getDirectEntity() == p && p.getMainHandItem().is(GLAIVE.get())) {
            cleave(p, v, e.getAmount());
        }
        if (src.is(DamageTypeTags.IS_FIRE) && fullSet(v)) {
            e.setCanceled(true); // (a second guard, after the attack event)
            return;
        }
        if (dev.behemothmoon.creature.DragonFire.is(src) && fullSet(v)) {
            e.setAmount(e.getAmount() * 0.5F); // v2.32.0 - the drake's own scales: half the dragons' fire
        }
        if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker && attacker != v && !attacker.fireImmune() && fullSet(v)) {
            attacker.setSecondsOnFire(4);
        }
    }

    private static boolean cleaving;

    /**
     * v2.32.0 - the glaive's swing (Alexandre: "par swing, il peut toucher jusqu'à 3 ennemis"): besides its target, the
     * two nearest enemies within 3.5 blocks of it, in front of the wielder and within his reach, take the same blow,
     * with its poison and fire. Players, tamed animals and villagers are spared.
     */
    static void cleave(Player p, LivingEntity first, float amount) {
        double reach = p.getEntityReach() + 1.0;
        Vec3 look = p.getLookAngle();
        var others = p.level().getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(3.5), x -> x != first && x != p && x.isAlive()
                && !(x instanceof Player) && !(x instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()) && !(x instanceof net.minecraft.world.entity.npc.AbstractVillager)
                && !(x instanceof net.minecraft.world.entity.decoration.ArmorStand) && !x.isAlliedTo(p)
                && x.distanceTo(p) <= reach && x.position().subtract(p.position()).normalize().dot(look) > 0.2);
        others.sort(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(first)));
        cleaving = true;
        try {
            for (int i = 0; i < Math.min(2, others.size()); i++) {
                LivingEntity x = others.get(i);
                if (x.hurt(p.damageSources().playerAttack(p), amount)) {
                    x.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), p);
                    if (!x.fireImmune()) {
                        x.setSecondsOnFire(4);
                    }
                    x.knockback(0.4, p.getX() - x.getX(), p.getZ() - x.getZ());
                }
            }
        } finally {
            cleaving = false;
        }
        if (!others.isEmpty() && p.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK, first.getX(), first.getY(0.5), first.getZ(), 1, 0, 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void blocked(ShieldBlockEvent e) {
        LivingEntity holder = e.getEntity();
        if (!holder.level().isClientSide && holder.getUseItem().is(SHIELD.get())
                && e.getDamageSource().getDirectEntity() instanceof LivingEntity attacker && !attacker.fireImmune()) {
            attacker.setSecondsOnFire(4);
        }
    }

    /** The full set on a player: Fire Resistance kept up (hidden), the fire put out. */
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        Player p = e.player;
        if (e.phase != TickEvent.Phase.END || p.level().isClientSide || !fullSet(p)) {
            return;
        }
        var fr = p.getEffect(MobEffects.FIRE_RESISTANCE);
        if (fr == null || fr.getDuration() < 40) {
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false, true));
        }
        if (p.tickCount % 10 == 0 && p.isOnFire()) {
            p.clearFire();
        }
    }
}
