package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Poignet;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.44.0 - the prism of the worlds: worn, it looks at what one carries - armour, both hands, every place of Curios - and lights a facet for
 * each mod it finds there. Magic, machines, adventure: three facets each, no more. The more worlds one wears together, the stronger; a
 * single mod's whole set lights only one. With the three families lit, it takes one blow a minute upon itself.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Prisme {

    public enum Famille {
        MAGIE(ChatFormatting.LIGHT_PURPLE), MACHINE(ChatFormatting.AQUA), AVENTURE(ChatFormatting.GOLD);

        final ChatFormatting couleur;

        Famille(ChatFormatting c) {
            couleur = c;
        }

        String cle() {
            return "behemothmoon.fusion.prisme." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final int MAX = 3, REPOS = 1200;
    static final float SORT = 0.05F, GARDE = 0.03F, FORCE = 0.05F;
    private static final Set<String> MAGIE = Set.of("ars_nouveau", "ars_elemental", "arseng", "ars_creo", "irons_spellbooks", "occultism", "goety", "naturesaura", "evilcraft", "forbidden_arcanus", "enigmaticlegacy", "enigmaticaddons",
            "apotheosis", "eidolon", "relics", "bloodmagic", "botania", "mahoutsukai", "theurgy", "hexerei", "malum", "traveloptics", "ess_requiem", "cataclysm_spellbooks", "wizards_reborn");
    private static final Set<String> MACHINE = Set.of("mekanism", "mekanismtools", "mekanismgenerators", "mekanismadditions", "mekaweapons", "ae2", "ae2wtlib", "expatternprovider", "appflux", "aeinfinitybooster", "powah", "draconicevolution", "refinedstorage",
            "mysticalagriculture", "mysticalagradditions", "hostilenetworks", "productivebees", "industrialforegoing", "botanypots", "pneumaticcraft", "immersive_aircraft", "sophisticatedbackpacks", "renforceur", "ironfurnaces", "ironjetpacks", "xnet", "rftoolsbase");
    private static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> EST_MAGIE = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, new net.minecraft.resources.ResourceLocation("forge", "is_magic"));
    private static final UUID CLE = UUID.fromString("5d1c4b7e-0c43-4e0b-9d8e-7a1f6f5b2c44");
    private static final Map<UUID, Map<Famille, Integer>> LUS = new HashMap<>();

    private Prisme() {
    }

    public static final class Objet extends Fusions.Chose {
        Objet() {
            super("prisme", Rarity.EPIC, ChatFormatting.AQUA);
        }

        @Override
        public int getMaxStackSize(ItemStack s) {
            return 1;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            if (!Poignet.existe()) {
                return InteractionResultHolder.pass(p.getItemInHand(h));
            }
            if (p instanceof ServerPlayer sp) {
                Poignet.passer(sp, sp.getItemInHand(h), "charm", "behemothmoon.fusion.prisme.porte");
            }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(h), l.isClientSide);
        }
    }

    /** Whose world this mod is; null: none (the game itself). */
    static Famille famille(String mod) {
        return mod.equals("minecraft") ? null : MAGIE.contains(mod) ? Famille.MAGIE : MACHINE.contains(mod) || mod.startsWith("create") ? Famille.MACHINE : Famille.AVENTURE;
    }

    /** The mods he wears, by family. */
    public static Map<Famille, Set<String>> facettes(LivingEntity e) {
        Map<Famille, Set<String>> m = new EnumMap<>(Famille.class);
        for (Famille f : Famille.values()) {
            m.put(f, new LinkedHashSet<>());
        }
        java.util.List<ItemStack> l = new java.util.ArrayList<>(Poignet.tous(e));
        for (EquipmentSlot x : EquipmentSlot.values()) {
            ItemStack s = e.getItemBySlot(x);
            // (in the hands, only what is a tool, a weapon, a relic: not a stack of blocks)
            if (x.getType() == EquipmentSlot.Type.ARMOR || s.getMaxStackSize() == 1) {
                l.add(s);
            }
        }
        for (ItemStack s : l) {
            if (s.isEmpty() || s.getItem() instanceof Objet) {
                continue;
            }
            var id = ForgeRegistries.ITEMS.getKey(s.getItem());
            Famille f = id == null ? null : famille(id.getNamespace());
            if (f != null) {
                m.get(f).add(id.getNamespace());
            }
        }
        return m;
    }

    public static boolean porte(LivingEntity e) {
        Objet o = (Objet) Fusions.objet("prisme_des_mondes");
        return Poignet.existe() ? !Poignet.porte(e, o).isEmpty() : e.getOffhandItem().is(o);
    }

    /** How many facets of this family shine on him now (server). */
    public static int lue(Player p, Famille f) {
        var m = LUS.get(p.getUUID());
        return m == null ? 0 : m.getOrDefault(f, 0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 7) {
            return;
        }
        Map<Famille, Integer> n = null;
        if (p.isAlive() && porte(p)) {
            n = new EnumMap<>(Famille.class);
            for (var x : facettes(p).entrySet()) {
                n.put(x.getKey(), Math.min(MAX, x.getValue().size()));
            }
            LUS.put(p.getUUID(), n);
        } else {
            LUS.remove(p.getUUID());
        }
        double k = n == null ? 0 : FORCE * n.get(Famille.AVENTURE);
        var in = p.getAttribute(Attributes.ATTACK_DAMAGE);
        var old = in == null ? null : in.getModifier(CLE);
        if (in != null && (old == null ? 0 : old.getAmount()) != k) {
            in.removeModifier(CLE);
            if (k > 0) {
                in.addTransientModifier(new AttributeModifier(CLE, "Prism of the worlds", k, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    private static boolean magie(DamageSource s) {
        return s.is(DamageTypeTags.WITCH_RESISTANT_TO) || s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC) || s.is(EST_MAGIE);
    }

    private static boolean pret(ServerPlayer p) {
        return Pouvoirs.attente(p, "prisme") <= 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void blesse(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer a && a != e.getEntity() && magie(e.getSource())) {
            e.setAmount(e.getAmount() * (1 + SORT * lue(a, Famille.MAGIE)));
        }
        if (!(e.getEntity() instanceof ServerPlayer p) || !LUS.containsKey(p.getUUID()) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        boolean trois = true;
        for (Famille f : Famille.values()) {
            trois &= lue(p, f) > 0;
        }
        if (trois && e.getSource().getEntity() != null && e.getAmount() >= 4 && pret(p)) {
            Pouvoirs.repos(p, "prisme", REPOS);
            e.setCanceled(true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 0.7F);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.4F);
            float[][] arc = {{1, 0.3F, 0.35F}, {1, 0.65F, 0.2F}, {1, 0.95F, 0.4F}, {0.35F, 0.95F, 0.5F}, {0.3F, 0.85F, 0.95F}, {0.7F, 0.4F, 1}};
            for (int i = 0; i < 48; i++) {
                double t = i * Math.PI / 24;
                p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(arc[i % 6]), 1.4F), p.getX() + Math.cos(t) * 1.1, p.getY() + 1 + 0.5 * Math.sin(t * 3), p.getZ() + Math.sin(t) * 1.1, 1, 0.02, 0.02, 0.02, 0);
            }
            return;
        }
        e.setAmount(e.getAmount() * (1 - GARDE * lue(p, Famille.MACHINE)));
    }

    @SubscribeEvent
    public static void sort(PlayerEvent.PlayerLoggedOutEvent e) {
        LUS.remove(e.getEntity().getUUID());
    }

    /** What it would show him now: three little squares for each family, and the mods' own names. */
    @SubscribeEvent
    public static void infobulle(ItemTooltipEvent e) {
        if (!(e.getItemStack().getItem() instanceof Objet) || e.getEntity() == null) {
            return;
        }
        for (var x : facettes(e.getEntity()).entrySet()) {
            int n = Math.min(MAX, x.getValue().size());
            float k = switch (x.getKey()) {
                case MAGIE -> SORT;
                case MACHINE -> GARDE;
                case AVENTURE -> FORCE;
            };
            MutableComponent c = Component.literal("■".repeat(n)).withStyle(x.getKey().couleur).append(Component.literal("□".repeat(MAX - n) + " ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable(x.getKey().cle(), Math.round(100 * k * n)).withStyle(n > 0 ? x.getKey().couleur : ChatFormatting.DARK_GRAY));
            e.getToolTip().add(c);
            if (n > 0) {
                e.getToolTip().add(Component.literal("    " + String.join(", ", x.getValue().stream().map(m -> ModList.get().getModContainerById(m).map(y -> y.getModInfo().getDisplayName()).orElse(m)).toList())).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        e.getToolTip().add(Component.translatable("behemothmoon.fusion.prisme.spectre").withStyle(facettes(e.getEntity()).values().stream().allMatch(s -> !s.isEmpty()) ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
    }
}
