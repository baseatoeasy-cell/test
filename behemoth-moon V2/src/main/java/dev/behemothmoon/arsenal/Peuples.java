package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * v2.48.0 - the weapon of the three peoples: one weapon, three shapes (three items that hand each other their tag, so that Epic Fight, Better
 * Combat and every mod sees a real sword, a real bow and a real hammer). Sneak and right click: the next shape. The first blow after a change
 * strikes half as hard again; the bow's arrows mark their prey for the two others.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Peuples {

    public static final String[] FORMES = {"peuples_lame", "peuples_arc", "peuples_marteau"};
    public static final float ELAN = 1.5F, MARQUE = 1.25F;
    static final int REPOS = 60, DUREE = 120;
    /** Whose next blow is the first of a new shape (until when); when the last such blow was; whom an arrow has marked, by whom, until when. */
    private static final Map<UUID, Long> PRETS = new HashMap<>(), DERNIERS = new HashMap<>();
    private static final Map<UUID, Map.Entry<UUID, Long>> MARQUES = new HashMap<>();

    private Peuples() {
    }

    public static int forme(ItemStack s) {
        for (int i = 0; i < 3; i++) {
            if (s.is(Arsenal.objet(FORMES[i]))) {
                return i;
            }
        }
        return -1;
    }

    public static boolean est(ItemStack s) {
        return forme(s) >= 0;
    }

    /** The same weapon in its next shape: its tag, its wear, its name go with it. */
    public static ItemStack suivante(ItemStack s) {
        ItemStack n = new ItemStack(Arsenal.objet(FORMES[(forme(s) + 1) % 3]));
        if (s.hasTag()) {
            n.setTag(s.getTag().copy());
        }
        return n;
    }

    static void changer(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (!est(s) || p.isUsingItem()) {
            return;
        }
        ItemStack n = suivante(s);
        p.setItemInHand(InteractionHand.MAIN_HAND, n);
        int f = forme(n);
        long now = p.level().getGameTime();
        boolean pret = now - DERNIERS.getOrDefault(p.getUUID(), -1000L) >= REPOS;
        if (pret) {
            PRETS.put(p.getUUID(), now + 100);
        }
        float[][] c = {{0.35F, 0.95F, 0.8F}, {0.8F, 0.76F, 1}, {0.95F, 0.25F, 0.2F}};
        p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(c[f]), 1.3F), p.getX(), p.getY() + 1.1, p.getZ(), 24, 0.35, 0.45, 0.35, 0.02);
        p.level().playSound(null, p.blockPosition(), f == 1 ? SoundEvents.CROSSBOW_LOADING_END : f == 2 ? SoundEvents.ANVIL_PLACE : SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, f == 2 ? 0.35F : 0.8F, f == 2 ? 1.5F : 1.2F);
        p.displayClientMessage(Component.translatable("behemothmoon.arsenal.peuples.forme." + f).withStyle(f == 0 ? ChatFormatting.AQUA : f == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED), true);
        if (Pouvoirs.cocher(p, "peuples", f) == 7) {
            ModTriggers.award(p, "trois_formes");
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || e.getAmount() <= 0 || Pouvoirs.enGeste()) {
            return;
        }
        LivingEntity v = e.getEntity();
        long now = p.level().getGameTime();
        var par = e.getSource().getDirectEntity();
        boolean trait = par instanceof AbstractArrow a && a.getPersistentData().getBoolean("bm_peuples");
        ItemStack s = p.getMainHandItem();
        if (!trait && (par != p || forme(s) != 0 && forme(s) != 2)) {
            return;
        }
        float k = 1;
        Long pret = PRETS.get(p.getUUID());
        if (pret != null && pret >= now) {
            k *= ELAN;
            PRETS.remove(p.getUUID());
            DERNIERS.put(p.getUUID(), now);
            p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, v.getX(), v.getY(0.6), v.getZ(), 18, 0.3, 0.4, 0.3, 0.3);
            p.level().playSound(null, v.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
        if (trait) {
            MARQUES.put(v.getUUID(), Map.entry(p.getUUID(), now + DUREE));
            v.addEffect(new MobEffectInstance(MobEffects.GLOWING, DUREE, 0, false, false));
        } else {
            var m = MARQUES.get(v.getUUID());
            if (m != null && m.getKey().equals(p.getUUID()) && m.getValue() >= now) {
                k *= MARQUE;
            }
        }
        e.setAmount(e.getAmount() * k);
        if (MARQUES.size() > 200) {
            MARQUES.values().removeIf(m -> m.getValue() < now);
        }
    }

    @SubscribeEvent
    public static void sort(PlayerEvent.PlayerLoggedOutEvent e) {
        PRETS.remove(e.getEntity().getUUID());
        DERNIERS.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void fin(ServerStoppedEvent e) {
        PRETS.clear();
        DERNIERS.clear();
        MARQUES.clear();
    }

    /** The Crescent's shape: any arrow, that goes through two bodies and marks them. */
    public static final class Arc extends BowItem implements Heritages.Relief {
        Arc() {
            super(new Item.Properties().durability(8000).fireResistant().rarity(Rarity.EPIC));
        }

        @Override
        public String modele() {
            return "butin_peuples_arc";
        }

        @Override
        public AbstractArrow customArrow(AbstractArrow a) {
            a.setBaseDamage(a.getBaseDamage() + 18);
            a.setPierceLevel((byte) Math.max(2, a.getPierceLevel()));
            a.getPersistentData().putBoolean("bm_peuples", true);
            return a;
        }

        @Override
        public boolean isValidRepairItem(ItemStack s, ItemStack with) {
            return with.is(Heritages.objet("heliorite"));
        }

        @Override
        public int getEnchantmentValue() {
            return 20;
        }

        @Override
        public boolean canApplyAtEnchantingTable(ItemStack s, Enchantment e) {
            return super.canApplyAtEnchantingTable(s, e) || e.category.canEnchant(Items.DIAMOND_SWORD);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
            if (hand == InteractionHand.MAIN_HAND && p.isSecondaryUseActive()) {
                if (p instanceof ServerPlayer sp) {
                    changer(sp);
                }
                return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), l.isClientSide);
            }
            return super.use(l, p, hand);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            Arsenal.lignes("peuples_arc", t, ChatFormatting.LIGHT_PURPLE);
            t.add(Component.translatable("behemothmoon.arsenal.peuples.changer").withStyle(ChatFormatting.WHITE));
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> c) {
            Heritages.rendu(c);
        }
    }
}
