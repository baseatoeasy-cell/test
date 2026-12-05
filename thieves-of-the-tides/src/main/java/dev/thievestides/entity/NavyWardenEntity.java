package dev.thievestides.entity;

import dev.thievestides.Grudge;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.SaberAttackGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * (05/12) A guard of the Admiral's prison: a Navy man of his own, in the dark uniform of the jail, the ring of keys at
 * his belt. The deeper his floor, the higher his rank (his variant): Gardien on the first, Gardien-chef on the second,
 * Maitre geolier at the bottom, each stronger than the one above. Spoken to (right click), he tells what is kept on
 * his floor and warns of what is below.
 */
public class NavyWardenEntity extends NavyEntity {
    public static final int RANKS = 3;
    /** The ranks met (bits, in the player's persistent data): all three, an advancement. */
    private static final String MET = "thieves_tides_wardens_met";
    private int talks;

    public NavyWardenEntity(EntityType<? extends NavyWardenEntity> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return navyAttributes(40.0, 1.0, 8.0);
    }

    public int rank() {
        return Math.floorMod(getVariant(), RANKS);
    }

    /** His rank (his floor of the prison, 0 at the top): stronger, better armoured, deeper down. */
    public void setRank(int rank) {
        rank = Math.floorMod(rank, RANKS);
        setVariant(rank);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0 + 25.0 * rank);
        getAttribute(Attributes.ARMOR).setBaseValue(8.0 + 2.0 * rank);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1.0 + 1.5 * rank);
        setHealth(getMaxHealth());
        setPersistenceRequired();
    }

    @Override
    protected int variantCount() {
        return RANKS;
    }

    @Override
    protected void registerAttackGoals() {
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.2, 15, () -> true, SLASH_R, THRUST, SLASH_L, OVERHEAD));
    }

    @Override
    protected void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.NAVY_CUTLASS.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.03F);
    }

    /** His rank is his name: Gardien, Gardien-chef, Maitre geolier. */
    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.thieves_tides.navy_warden.rank" + rank());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        talks = tag.getInt("Talks");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Talks", talks);
    }

    /** Spoken to: who he is first, then what his floor keeps and what lies below (a line each time, in turn). */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive() || getTarget() != null || prisoner()) return super.mobInteract(player, hand);
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            int line = talks++ % 4;
            sp.sendSystemMessage(Component.empty()
                    .append(Component.literal("<").withStyle(ChatFormatting.DARK_GRAY))
                    .append(getDisplayName().copy().withStyle(rank() == 2 ? ChatFormatting.GOLD : rank() == 1 ? ChatFormatting.GRAY : ChatFormatting.DARK_AQUA))
                    .append(Component.literal("> ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("talk.thieves_tides.warden." + rank() + "." + line).withStyle(ChatFormatting.ITALIC)));
            getLookControl().setLookAt(sp);
            CompoundTag d = sp.getPersistentData();
            int met = d.getInt(MET) | 1 << rank();
            d.putInt(MET, met);
            if (met == 7) Grudge.award(sp, "navy_base_wardens");
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
