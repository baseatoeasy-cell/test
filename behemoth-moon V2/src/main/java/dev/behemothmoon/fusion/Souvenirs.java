package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.kharzuul.Revanche;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v2.44.0 - the shard of memory: carried empty while a boss of any mod falls, it keeps him. Held before the statue of Khar'Zuul, it is that
 * boss the stone gives back, in the king's own arena, as hard as one asks ({@link Revanche}). The shard stays; each fight costs a
 * heliorite.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Souvenirs {

    private static final String CLE = "Souvenir";
    /** Bosses a pack may add, or forbid. */
    private static final TagKey<EntityType<?>> AVEC = TagKey.create(Registries.ENTITY_TYPE, BehemothMoon.id("souvenirs")), SANS = TagKey.create(Registries.ENTITY_TYPE, BehemothMoon.id("sans_souvenir"));
    /** Those who cannot live away from their own place: Behemoon's own (they have their ways), the pirates' (their ships), the chaos guardian (his crystals). */
    private static final Set<String> CHEZ_EUX = Set.of(BehemothMoon.MOD_ID, "thieves_tides", "draconicevolution");
    private static final Map<Class<?>, Boolean> BARRES = new ConcurrentHashMap<>();

    private Souvenirs() {
    }

    public static final class Eclat extends Item {
        Eclat() {
            super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        }

        @Override
        public boolean isFoil(ItemStack s) {
            return type(s) != null;
        }

        @Override
        public Component getName(ItemStack s) {
            EntityType<?> t = type(s);
            return t == null ? super.getName(s) : Component.translatable("behemothmoon.fusion.eclat.plein", t.getDescription());
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            String k = type(s) == null ? "vide" : "statue";
            t.add(Component.translatable("behemothmoon.fusion.eclat." + k + ".a").withStyle(ChatFormatting.AQUA));
            t.add(Component.translatable("behemothmoon.fusion.eclat." + k + ".b").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Whom this shard remembers, or null. */
    @Nullable
    public static EntityType<?> type(ItemStack s) {
        if (!(s.getItem() instanceof Eclat) || !s.hasTag() || !s.getTag().contains(CLE)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(s.getTag().getString(CLE));
        return id != null && ForgeRegistries.ENTITY_TYPES.containsKey(id) ? ForgeRegistries.ENTITY_TYPES.getValue(id) : null;
    }

    public static ItemStack de(EntityType<?> t) {
        ItemStack s = new ItemStack(Fusions.objet("eclat_de_memoire"));
        s.getOrCreateTag().putString(CLE, String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(t)));
        return s;
    }

    /** The one he holds out to the statue: a name, or "". */
    public static String enMain(ServerPlayer p) {
        EntityType<?> t = type(p.getMainHandItem());
        return t == null || !admis(t) ? "" : String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(t));
    }

    private static boolean admis(EntityType<?> t) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(t);
        return id != null && !CHEZ_EUX.contains(id.getNamespace()) && t != EntityType.ENDER_DRAGON && !t.is(SANS);
    }

    /** A boss: his mod says so, or he has a bar of his own and a hundred points of life. */
    public static boolean boss(LivingEntity e) {
        if (!(e instanceof Mob) || !admis(e.getType())) {
            return false;
        }
        return e.getType().is(Tags.EntityTypes.BOSSES) || e.getType().is(AVEC) || e.getMaxHealth() >= 100 && barre(e.getClass());
    }

    private static boolean barre(Class<?> c) {
        return BARRES.computeIfAbsent(c, k -> {
            for (Class<?> x = k; x != null && x != Mob.class && x != Entity.class; x = x.getSuperclass()) {
                try {
                    for (var f : x.getDeclaredFields()) {
                        if (BossEvent.class.isAssignableFrom(f.getType())) {
                            return true;
                        }
                    }
                } catch (LinkageError ignored) {
                    // (a class that speaks of a mod that is not there)
                }
            }
            return false;
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        LivingEntity b = e.getEntity();
        if (b.level().isClientSide || b.level().dimension() == Revanche.MONDE || !boss(b)) {
            return;
        }
        ServerPlayer p = e.getSource().getEntity() instanceof ServerPlayer s ? s : b.getKillCredit() instanceof ServerPlayer s ? s : null;
        if (p == null || p instanceof FakePlayer) {
            return;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof Eclat && type(s) == null) {
                p.getInventory().setItem(i, de(b.getType()));
                p.displayClientMessage(Component.translatable("behemothmoon.fusion.eclat.pris", b.getType().getDescription()).withStyle(ChatFormatting.AQUA), false);
                p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 0.6F);
                return;
            }
        }
    }
}
