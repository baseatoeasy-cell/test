package dev.behemothmoon.heritage;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.simple.SimpleChannel;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * v2.38.0 - the Binding Bracelet at the wrist (Alexandre: "in the bracelet place, then a right click on a creature puts Ysmera's own
 * chains on it"). The places are Curios's, asked by their names: without that mod, the bracelet works from the hand as before.
 */
public final class Poignet {

    private static Method inventaire, premier, casier, piles, portes, dessins;
    private static boolean perdu;

    private Poignet() {
    }

    /** Is there a place for a bracelet at all? */
    public static boolean existe() {
        return !perdu && ModList.get().isLoaded("curios");
    }

    private static Object cases(LivingEntity e) throws ReflectiveOperationException {
        if (inventaire == null) {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi"), all = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            premier = all.getMethod("findFirstCurio", Item.class);
            casier = all.getMethod("getStacksHandler", String.class);
            portes = all.getMethod("getEquippedCurios");
            piles = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler").getMethod("getStacks");
            inventaire = api.getMethod("getCuriosInventory", LivingEntity.class);
        }
        return ((LazyOptional<?>) inventaire.invoke(null, e)).orElse(null);
    }

    private static void perdre(Throwable x) {
        perdu = true;
        BehemothMoon.LOGGER.warn("[Behemoon] the bracelet's place cannot be read, it works from the hand: {}", x.toString());
    }

    /** The bracelet worn at the wrist, or nothing. */
    public static ItemStack porte(LivingEntity e) {
        return porte(e, Heritages.objet("ysmera_bracelet"));
    }

    /** v2.44.0 - everything worn in Curios's places. */
    public static java.util.List<ItemStack> tous(LivingEntity e) {
        java.util.List<ItemStack> l = new java.util.ArrayList<>();
        if (existe()) {
            try {
                Object all = cases(e);
                if (all != null && portes.invoke(all) instanceof net.minecraftforge.items.IItemHandler h) {
                    for (int i = 0; i < h.getSlots(); i++) {
                        if (!h.getStackInSlot(i).isEmpty()) {
                            l.add(h.getStackInSlot(i));
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
                perdre(x);
            }
        }
        return l;
    }

    /** v2.47.0 - on this side, says that nothing worn in this place is to be drawn on the body (the eye of Curios's own screen, shut): any mod that draws trinkets reads it. */
    public static void cacher(LivingEntity e, String place) {
        if (existe()) {
            try {
                Object all = cases(e), row = all == null ? null : ((Optional<?>) casier.invoke(all, place)).orElse(null);
                if (row != null) {
                    if (dessins == null) {
                        dessins = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler").getMethod("getRenders");
                    }
                    @SuppressWarnings("unchecked") java.util.List<Boolean> l = (java.util.List<Boolean>) dessins.invoke(row);
                    for (int i = 0; i < l.size(); i++) {
                        l.set(i, false);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
                perdre(x);
            }
        }
    }

    /** v2.46.0 - takes this thing out of Curios's places, wherever it is worn; what was taken, or nothing. */
    public static ItemStack retirer(LivingEntity e, Item quoi) {
        if (existe()) {
            try {
                Object all = cases(e);
                if (all != null && portes.invoke(all) instanceof IItemHandlerModifiable h) {
                    for (int i = 0; i < h.getSlots(); i++) {
                        ItemStack s = h.getStackInSlot(i);
                        if (s.is(quoi)) {
                            ItemStack o = s.copy();
                            h.setStackInSlot(i, ItemStack.EMPTY);
                            return o;
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
                perdre(x);
            }
        }
        return ItemStack.EMPTY;
    }

    /** This thing, worn in one of Curios's places, or nothing. */
    public static ItemStack porte(LivingEntity e, Item quoi) {
        if (!existe()) {
            return ItemStack.EMPTY;
        }
        try {
            Object all = cases(e);
            Object found = all == null ? null : ((Optional<?>) premier.invoke(all, quoi)).orElse(null);
            return found == null ? ItemStack.EMPTY : (ItemStack) found.getClass().getMethod("stack").invoke(found);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
            perdre(x);
            return ItemStack.EMPTY;
        }
    }

    /** From the hand to the wrist, if a place is free. */
    static boolean passer(ServerPlayer p, ItemStack s) {
        return passer(p, s, "bracelet", "behemothmoon.heritage.poignet");
    }

    /** From the hand to a place of this name; what is said, whether there was one or not (the same words and ".plein"). */
    public static boolean passer(ServerPlayer p, ItemStack s, String place, String mots) {
        try {
            Object all = cases(p);
            Object row = all == null ? null : ((Optional<?>) casier.invoke(all, place)).orElse(null);
            if (row != null && piles.invoke(row) instanceof IItemHandlerModifiable h) {
                for (int i = 0; i < h.getSlots(); i++) {
                    if (h.getStackInSlot(i).isEmpty()) {
                        h.setStackInSlot(i, s.copy());
                        s.setCount(0);
                        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 1.0F, 0.9F);
                        p.displayClientMessage(Component.translatable(mots).withStyle(ChatFormatting.GOLD), true);
                        return true;
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError x) {
            perdre(x);
        }
        p.displayClientMessage(Component.translatable(mots + ".plein").withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    /** Someone was right-clicked by one who wears it (the server looks again at everything). */
    public record Enchainer(int cible) {
        static void handle(Enchainer m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null && p.level().getEntity(m.cible) instanceof LivingEntity e) {
                    Pouvoirs.enchainer(p, e);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Enchainer.class, (m, b) -> b.writeVarInt(m.cible), (FriendlyByteBuf b) -> new Enchainer(b.readVarInt()), Enchainer::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void demander(int cible) {
        BMNetwork.CHANNEL.sendToServer(new Enchainer(cible));
    }
}
