package dev.behemothmoon.vesh;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/** Two hearts more, for good (Alexandre, 27/12: two by two): ten times at most, kept through death. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class CoeurDeVesh extends Item {

    public static final int MAX = 10;
    private static final String CLE = "BehemothMoonCoeursDeVesh";
    private static final UUID MODIF = UUID.fromString("5e54a1c0-0000-4e55-8000-00000000c0e2");

    CoeurDeVesh() {
        super(new Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC));
    }

    public static int coeurs(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(CLE);
    }

    static void mettre(ServerPlayer p, int n) {
        CompoundTag t = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        t.putInt(CLE, Math.max(0, Math.min(MAX, n)));
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, t);
        appliquer(p);
    }

    private static void appliquer(Player p) {
        var a = p.getAttribute(Attributes.MAX_HEALTH);
        if (a == null) {
            return;
        }
        a.removeModifier(MODIF);
        int n = coeurs(p);
        if (n > 0) {
            a.addPermanentModifier(new AttributeModifier(MODIF, "Hearts of Vesh", 4.0 * n, AttributeModifier.Operation.ADDITION));
        }
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!(p instanceof ServerPlayer q)) {
            return InteractionResultHolder.consume(s);
        }
        int n = coeurs(q);
        if (n >= MAX) {
            q.displayClientMessage(Component.translatable("behemothmoon.vesh.coeur.plein", MAX).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(s);
        }
        mettre(q, n + 1);
        q.heal(4);
        if (!q.getAbilities().instabuild) {
            s.shrink(1);
        }
        q.displayClientMessage(Component.translatable("behemothmoon.vesh.coeur.pris", n + 1, MAX).withStyle(x -> x.withColor(0xFF5C8A)), true);
        Siege.son((ServerLevel) l, q.position(), "vesh_battement", 2.0F, 1.0F);
        ModTriggers.award(q, "vesh_heart");
        if (n + 1 == MAX) {
            ModTriggers.award(q, "vesh_hearts_all");
        }
        q.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(s);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("behemothmoon.vesh.coeur.a").withStyle(ChatFormatting.LIGHT_PURPLE));
        t.add(Component.translatable("behemothmoon.vesh.coeur.b", MAX).withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void entree(PlayerEvent.PlayerLoggedInEvent e) {
        appliquer(e.getEntity());
        if (e.getEntity() instanceof ServerPlayer p) {
            LuneVesh.pret(p);
        }
    }

    @SubscribeEvent
    public static void retour(PlayerEvent.PlayerRespawnEvent e) {
        appliquer(e.getEntity());
        if (!e.isEndConquered()) {
            e.getEntity().setHealth(e.getEntity().getMaxHealth());
        }
    }

    /** (from one body to the next: what is kept through death is copied by Forge, coming back from the End copies all of it) */
    @SubscribeEvent
    public static void copie(PlayerEvent.Clone e) {
        appliquer(e.getEntity());
    }
}
