package dev.behemothmoon.farm;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.RegolithFarm;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.23.0 - the tools made from the Croissant's wildlife (sheet 04 of "Les terrasses du Croissant" V02).
 */
public final class RegolithItems {

    private RegolithItems() {
    }

    private static void hint(ItemStack stack, List<Component> tooltip, String key) {
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }

    /** Voile de traversee: used on a boat of crescent wood, it rigs a sail (RegolithGoods); on a block, it is set down
     *  like a banner (v2.24.0). */
    public static class Sail extends net.minecraft.world.item.StandingAndWallBlockItem {
        public Sail(net.minecraft.world.level.block.Block standing, net.minecraft.world.level.block.Block wall, Properties p) {
            super(standing, wall, p, net.minecraft.core.Direction.DOWN);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            hint(stack, tooltip, "item.behemothmoon.voile_de_traversee.hint");
        }
    }

    /**
     * Sifflet de rappel: the tamed Loups des iles of whoever blows it, within 24 blocks, come running to him (if the
     * way is practicable). 2 s between two calls.
     */
    public static class Whistle extends Item {
        public Whistle(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.2F, 1.6F);
            player.getCooldowns().addCooldown(this, 40);
            if (!level.isClientSide) {
                int n = 0;
                for (BehemoonCreature w : level.getEntitiesOfClass(BehemoonCreature.class, player.getBoundingBox().inflate(24.0),
                        e -> e.isAlive() && player.getUUID().equals(e.owner))) {
                    w.sitting = false;
                    w.setTarget(null);
                    var path = w.getNavigation().createPath(player, 1);
                    if (path != null && path.canReach()) {
                        w.getNavigation().moveTo(path, w.runModifier());
                        w.recalled = level.getGameTime() + 200;
                        n++;
                    }
                }
                player.displayClientMessage(Component.translatable(n > 0 ? "behemothmoon.whistle.called" : "behemothmoon.whistle.none", n)
                        .withStyle(s -> s.withColor(0xC9A0FF)), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            hint(stack, tooltip, "item.behemothmoon.sifflet_de_rappel.hint");
        }
    }

    /**
     * Harnais du Croissant: put on your own tamed Loup des iles (not a mount, Alexandre 11/12): a padded harness, +6
     * armour, +20 % health, a third less knockback. Shears take it back.
     */
    public static class Harness extends Item {
        public Harness(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof BehemoonCreature w) || !player.getUUID().equals(w.owner) || w.harnessed) {
                return InteractionResult.PASS;
            }
            if (!player.level().isClientSide) {
                RegolithGoods.harness(w, true);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                player.level().playSound(null, w.getX(), w.getY(), w.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            hint(stack, tooltip, "item.behemothmoon.harnais_du_croissant.hint");
        }
    }

    /**
     * Grappin de plongee: under the water, aimed at a solid block within 20 blocks, it hooks there and draws the diver to
     * it in about a second. 1.5 s between two throws; 128 uses.
     */
    public static class Grapple extends Item {
        static final Map<UUID, Object[]> PULLS = new HashMap<>();

        public Grapple(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isInWater()) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("behemothmoon.grapple.water").withStyle(s -> s.withColor(0xC9A0FF)), true);
                }
                return InteractionResultHolder.fail(stack);
            }
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getLookAngle().scale(20.0));
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.BLOCK) {
                return InteractionResultHolder.fail(stack);
            }
            player.getCooldowns().addCooldown(this, 30);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 0.6F);
            if (!level.isClientSide) {
                Vec3 to = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.8));
                PULLS.put(player.getUUID(), new Object[]{to, level.getGameTime() + 30});
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                if (level instanceof ServerLevel sl) {
                    for (int i = 0; i <= 10; i++) {
                        Vec3 c = eye.lerp(to, i / 10.0);
                        sl.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 2, 0.05, 0.05, 0.05, 0.0);
                    }
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        /** Every server tick: draws the hooked divers to their point. */
        public static void pull(Player player) {
            Object[] p = PULLS.get(player.getUUID());
            if (p == null) {
                return;
            }
            Vec3 to = (Vec3) p[0];
            long until = (Long) p[1];
            Vec3 d = to.subtract(player.position().add(0.0, 0.9, 0.0));
            if (player.level().getGameTime() > until || d.length() < 1.2 || !player.isAlive()) {
                PULLS.remove(player.getUUID());
                return;
            }
            player.setDeltaMovement(d.normalize().scale(Math.min(0.75, d.length() * 0.3 + 0.2)));
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            hint(stack, tooltip, "item.behemothmoon.grappin_de_plongee.hint");
        }
    }

    /** Palmes des criques: boots of the Fendecume's membranes; +15 % swimming speed worn. */
    public static class Fins extends ArmorItem {
        private static final UUID SWIM = UUID.fromString("6a1f3c2e-8b4d-4c7a-9e21-3f5d7b9c0a11");

        static final ArmorMaterial MATERIAL = new ArmorMaterial() {
            @Override
            public int getDurabilityForType(ArmorItem.Type type) {
                return 195;
            }

            @Override
            public int getDefenseForType(ArmorItem.Type type) {
                return 1;
            }

            @Override
            public int getEnchantmentValue() {
                return 12;
            }

            @Override
            public SoundEvent getEquipSound() {
                return SoundEvents.ARMOR_EQUIP_LEATHER;
            }

            @Override
            public Ingredient getRepairIngredient() {
                return Ingredient.of(RegolithFarm.MEMBRANE_FENDECUME.get());
            }

            @Override
            public String getName() {
                return BehemothMoon.MOD_ID + ":palmes_des_criques";
            }

            @Override
            public float getToughness() {
                return 0.0F;
            }

            @Override
            public float getKnockbackResistance() {
                return 0.0F;
            }
        };

        public Fins(Properties p) {
            super(MATERIAL, ArmorItem.Type.BOOTS, p);
        }

        public static Fins create() {
            return new Fins(new Item.Properties());
        }

        @Override
        public com.google.common.collect.Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            com.google.common.collect.Multimap<Attribute, AttributeModifier> base = super.getAttributeModifiers(slot, stack);
            if (slot != EquipmentSlot.FEET) {
                return base;
            }
            com.google.common.collect.ImmutableMultimap.Builder<Attribute, AttributeModifier> b = com.google.common.collect.ImmutableMultimap.builder();
            b.putAll(base);
            b.put(net.minecraftforge.common.ForgeMod.SWIM_SPEED.get(), new AttributeModifier(SWIM, "Palmes des criques", 0.15, AttributeModifier.Operation.MULTIPLY_BASE));
            return b.build();
        }

        @Override
        public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
            return BehemothMoon.MOD_ID + ":textures/models/armor/palmes_des_criques_layer_1.png";
        }
    }
}
