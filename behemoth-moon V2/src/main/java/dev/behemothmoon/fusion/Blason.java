package dev.behemothmoon.fusion;

import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Heritages.Piece;
import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.heritage.Pouvoirs;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Vector3f;

import java.util.function.Supplier;

/**
 * v2.46.0 - the crest of the five. Five transcended pieces, one from each boss, melted into one: whoever wears a whole transcended suit and
 * carries the crest may turn it, in a breath, into the suit of any of the five. The pieces stay his own: enchantments, temper, wear, embers.
 */
public final class Blason {

    public static final int REPOS = 100;

    private Blason() {
    }

    public static final class Objet extends Fusions.Chose {
        Objet() {
            super("blason", Rarity.EPIC, ChatFormatting.GOLD);
        }

        @Override
        public int getMaxStackSize(ItemStack s) {
            return 1;
        }

        @Override
        public boolean isFoil(ItemStack s) {
            return false;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            if (l.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.BlasonEcran.ouvrir());
            }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(h), l.isClientSide);
        }
    }

    public static boolean porte(Player p) {
        return p.getInventory().contains(new ItemStack(Fusions.objet("blason_des_cinq")));
    }

    /** The boss whose whole transcended suit he wears, or null. */
    public static Tenue tenue(Player p) {
        return Transcendance.complete(p) && p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Piece x ? x.tenue : null;
    }

    /** Why it cannot be done now (a text), or null. */
    public static String refus(Player p) {
        return !porte(p) ? "behemothmoon.fusion.blason.absent" : tenue(p) == null ? "behemothmoon.fusion.blason.manque" : null;
    }

    /** The same piece, of another boss: all that was set in it stays, and it is as worn as it was. */
    public static ItemStack muer(ItemStack s, Tenue t) {
        if (!(s.getItem() instanceof Piece x) || x.tenue == t) {
            return s;
        }
        ItemStack o = new ItemStack(Heritages.objet(t.id + "_" + ((ArmorItem) x).getType().getName()));
        if (s.hasTag()) {
            o.setTag(s.getTag().copy());
        }
        if (s.isDamaged()) {
            o.setDamageValue((int) Math.min(o.getMaxDamage() - 1L, Math.round((double) s.getDamageValue() * o.getMaxDamage() / Math.max(1, s.getMaxDamage()))));
        }
        return o;
    }

    public static boolean changer(ServerPlayer p, Tenue t) {
        String non = refus(p);
        int reste = Pouvoirs.attente(p, "blason");
        if (non != null || t == tenue(p) || reste > 0 || !p.isAlive() || p.isSpectator()) {
            if (non != null) {
                p.displayClientMessage(Component.translatable(non).withStyle(ChatFormatting.RED), true);
            } else if (reste > 0) {
                p.displayClientMessage(Component.translatable("behemothmoon.fusion.blason.repos", (reste + 19) / 20).withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        for (int i = 0; i < 4; i++) {
            p.getInventory().armor.set(i, muer(p.getInventory().armor.get(i), t));
        }
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
        Pouvoirs.repos(p, "blason", REPOS);
        p.getCooldowns().addCooldown(Fusions.objet("blason_des_cinq"), REPOS);
        int c = Greffes.couleur(t).getColor() == null ? 0xFFFFFF : Greffes.couleur(t).getColor();
        var poudre = new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.5F);
        for (int i = 0; i < 90; i++) { // (a double helix climbs him)
            double a = i * 0.42 + (i % 2) * Math.PI, h = i * p.getBbHeight() * 1.1 / 90;
            p.serverLevel().sendParticles(poudre, p.getX() + Math.cos(a) * 0.75, p.getY() + h, p.getZ() + Math.sin(a) * 0.75, 1, 0.03, 0.03, 0.03, 0);
        }
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(0.5), p.getZ(), 24, 0.35, 0.7, 0.35, 0.08);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.PLAYERS, 1.4F, 0.8F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.0F, 1.3F);
        ModTriggers.award(p, "blason_change");
        if (Pouvoirs.cocher(p, "blason_vus", t.ordinal()) == 31) {
            ModTriggers.award(p, "cinq_tenues");
        }
        return true;
    }

    /** What the wheel answers. */
    public record Choix(byte tenue) {
        public void encode(FriendlyByteBuf b) {
            b.writeByte(tenue);
        }

        public static Choix decode(FriendlyByteBuf b) {
            return new Choix(b.readByte());
        }

        public static void handle(Choix m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null && m.tenue >= 0 && m.tenue < Tenue.values().length) {
                    changer(p, Tenue.values()[m.tenue]);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static void envoyer(Tenue t) {
        BMNetwork.CHANNEL.sendToServer(new Choix((byte) t.ordinal()));
    }
}
