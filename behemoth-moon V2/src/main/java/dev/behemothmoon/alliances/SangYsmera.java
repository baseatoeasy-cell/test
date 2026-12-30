package dev.behemothmoon.alliances;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.arsenal.Arsenal;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * v2.49.0 - Ysmera's blood (EvilCraft): a phial that never runs dry for long, whose blood any of EvilCraft's tanks takes; and Ysmera's Thirst, the
 * sword that drinks: each blow gives life back and fills it, and the right click spends that blood all around ({@link dev.behemothmoon.arsenal.Lames}).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class SangYsmera {

    public static final int FIOLE = 64_000, LAME = 64_000, REVIENT = 40, PAR_DEGAT = 20, NOVA = 10_000;
    public static final float BOIRE = 0.10F, GORGEE = 8;

    private SangYsmera() {
    }

    /** EvilCraft's blood; null without it. */
    @Nullable
    public static Fluid sang() {
        Fluid f = ForgeRegistries.FLUIDS.getValue(new ResourceLocation("evilcraft", "blood"));
        return f == null || f == Fluids.EMPTY ? null : f;
    }

    /** What holds blood and nothing else. */
    public static ICapabilityProvider cuve(ItemStack s, int combien) {
        return new FluidHandlerItemStack(s, combien) {
            @Override
            public boolean canFillFluidType(FluidStack f) {
                return f.getFluid() == sang();
            }
        };
    }

    public static int contient(ItemStack s) {
        return s.hasTag() ? s.getTag().getCompound(FluidHandlerItemStack.FLUID_NBT_KEY).getInt("Amount") : 0;
    }

    /** (Written as the capability writes it.) */
    public static void met(ItemStack s, int mb, int max) {
        Fluid f = sang();
        if (f == null) {
            return;
        }
        mb = Math.max(0, Math.min(max, mb));
        if (mb == 0) {
            s.removeTagKey(FluidHandlerItemStack.FLUID_NBT_KEY);
        } else {
            CompoundTag t = new CompoundTag();
            new FluidStack(f, mb).writeToNBT(t);
            s.getOrCreateTag().put(FluidHandlerItemStack.FLUID_NBT_KEY, t);
        }
    }

    public static Component jauge(ItemStack s, int max) {
        return Component.translatable("behemothmoon.alliances.sang.jauge", String.format("%,d", contient(s)), String.format("%,d", max)).withStyle(ChatFormatting.DARK_RED);
    }

    public static final class Fiole extends Alliances.Chose {
        Fiole() {
            super("sang_ysmera", 1, Rarity.EPIC, ChatFormatting.RED);
        }

        @Override
        public ICapabilityProvider initCapabilities(ItemStack s, @Nullable CompoundTag nbt) {
            return cuve(s, FIOLE);
        }

        /** It comes back by itself: two buckets of it in fifty seconds. */
        @Override
        public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean tenu) {
            if (!l.isClientSide && l.getGameTime() % 20 == 0 && contient(s) < FIOLE) {
                met(s, contient(s) + REVIENT * 20, FIOLE);
            }
        }

        @Override
        public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean change) {
            return change;
        }

        @Override
        public boolean isBarVisible(ItemStack s) {
            return contient(s) < FIOLE;
        }

        @Override
        public int getBarWidth(ItemStack s) {
            return Math.round(13F * contient(s) / FIOLE);
        }

        @Override
        public int getBarColor(ItemStack s) {
            return 0xB01828;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            super.appendHoverText(s, l, t, f);
            t.add(jauge(s, FIOLE));
        }
    }

    public static boolean soif(ItemStack s) {
        return s.is(Arsenal.objet("soif_ysmera"));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getSource().getDirectEntity() != p || e.getEntity() == p || e.getAmount() <= 0 || Pouvoirs.enGeste() || !soif(p.getMainHandItem())) {
            return;
        }
        LivingEntity v = e.getEntity();
        float k = Math.min(e.getAmount(), v.getHealth());
        p.heal(Math.min(GORGEE, k * BOIRE));
        met(p.getMainHandItem(), contient(p.getMainHandItem()) + Math.round(k * PAR_DEGAT), LAME);
        p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.12F), 1.3F), v.getX(), v.getY(0.6), v.getZ(), 10, 0.25, 0.35, 0.25, 0.02);
    }
}
