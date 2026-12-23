package dev.behemothmoon.boussole;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.val.Causerie;
import dev.behemothmoon.val.Eclaireuse;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The son's compass, taken from the Lord of the Legions: it does not point north but at his father. The needle turns to
 * Khar'Zuul's throne; right-click sets the heading (arrow and distance over the player's life). The throne is known as soon
 * as its stone has been set or seen; one that waits in a structure not yet explored is found by the structures' tag
 * behemothmoon:trone_de_khar_zuul.
 */
public final class Boussole extends Item {

    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final RegistryObject<Item> OBJET = OBJETS.register("boussole_du_fils", () -> new Boussole(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    private static final TagKey<Structure> ILE = TagKey.create(Registries.STRUCTURE, BehemothMoon.id("trone_de_khar_zuul"));
    /** The heading's kind in the arrow over the hearts. */
    public static final int CAP = 10;

    private Boussole(Properties p) {
        super(p);
    }

    public static void register(IEventBus bus) {
        OBJETS.register(bus);
    }

    // ------------------------------------------------------------------ where his father is

    /** The thrones known in this world, and those whose master has fallen. */
    public static final class Trones extends SavedData {
        private final Set<Long> la = new LinkedHashSet<>(), vides = new LinkedHashSet<>();

        static Trones de(ServerLevel w) {
            return w.getDataStorage().computeIfAbsent(t -> {
                Trones d = new Trones();
                for (long l : t.getLongArray("La")) {
                    d.la.add(l);
                }
                for (long l : t.getLongArray("Vides")) {
                    d.vides.add(l);
                }
                return d;
            }, Trones::new, "behemothmoon_trones");
        }

        @Override
        public CompoundTag save(CompoundTag t) {
            t.put("La", new LongArrayTag(new ArrayList<>(la)));
            t.put("Vides", new LongArrayTag(new ArrayList<>(vides)));
            return t;
        }

        public static void noter(ServerLevel w, BlockPos p, boolean present) {
            Trones d = de(w);
            long l = p.asLong();
            if (present ? d.la.add(l) | d.vides.remove(l) : d.la.remove(l) | d.vides.add(l)) {
                d.setDirty();
            }
        }

        /** The nearest one; a throne that has been taken away is forgotten. */
        static BlockPos proche(ServerLevel w, BlockPos de) {
            Trones d = de(w);
            BlockPos r = null;
            for (long l : new ArrayList<>(d.la)) {
                BlockPos p = BlockPos.of(l);
                if (w.isLoaded(p) && w.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(p)) && !(w.getBlockState(p.below()).getBlock() instanceof dev.behemothmoon.block.VeilleBlock)
                        && w.getEntitiesOfClass(dev.behemothmoon.kharzuul.KharZuul.class, new net.minecraft.world.phys.AABB(p).inflate(90)).isEmpty()) {
                    d.la.remove(l);
                    d.setDirty();
                    continue;
                }
                r = r == null || p.distSqr(de) < r.distSqr(de) ? p : r;
            }
            return r;
        }
    }

    private static BlockPos chercher(ServerLevel w, BlockPos de) {
        BlockPos p = Trones.proche(w, de);
        if (p != null || !Trones.de(w).vides.isEmpty()) {
            return p;
        }
        // an island of the world not yet seen
        return w.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(ILE).map(t -> t.size() > 0).orElse(false) ? w.findNearestMapStructure(ILE, de, 100, false) : null;
    }

    private static void retenir(ItemStack s, ServerLevel w, BlockPos p) {
        CompoundTag t = s.getOrCreateTag();
        if (p == null) {
            t.remove("Vers");
            t.remove("Monde");
        } else {
            t.putLong("Vers", p.asLong());
            t.putString("Monde", w.dimension().location().toString());
        }
    }

    /** What the needle turns to (null: it spins). */
    public static GlobalPos cible(ItemStack s) {
        CompoundTag t = s.getTag();
        ResourceLocation m = t == null || !t.contains("Vers") ? null : ResourceLocation.tryParse(t.getString("Monde"));
        return m == null ? null : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, m), BlockPos.of(t.getLong("Vers")));
    }

    @Override
    public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean tenu) {
        if (l instanceof ServerLevel w && (e.tickCount + slot) % 40 == 0) {
            BlockPos p = Trones.proche(w, e.blockPosition());
            GlobalPos c = cible(s);
            boolean ici = c != null && c.dimension().equals(w.dimension());
            // (a place read from the structures stays until its throne is known, or lost)
            if (p != null ? !ici || !c.pos().equals(p) : ici && !Trones.de(w).vides.isEmpty()) {
                retenir(s, w, p);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player who, InteractionHand hand) {
        ItemStack s = who.getItemInHand(hand);
        if (!(who instanceof ServerPlayer p) || !(l instanceof ServerLevel w)) {
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }
        p.getCooldowns().addCooldown(this, 30);
        if (suivi(p)) {
            Eclaireuse.route(p, CAP, null);
            dire(p, "lache");
            return InteractionResultHolder.consume(s);
        }
        BlockPos c = chercher(w, p.blockPosition());
        retenir(s, w, c);
        if (c == null) {
            dire(p, !Trones.de(w).vides.isEmpty() ? "vide" : w.dimension().equals(Behemoon.LEVEL) ? "perdue" : "ailleurs");
            l.playSound(null, p.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.8F, 0.5F);
            return InteractionResultHolder.consume(s);
        }
        Eclaireuse.route(p, CAP, c);
        // (in the chat: the arrow has just taken the place of the short messages)
        p.sendSystemMessage(Component.translatable("behemothmoon.boussole.suit").withStyle(ChatFormatting.RED), false);
        l.playSound(null, p.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 0.7F);
        return InteractionResultHolder.consume(s);
    }

    private static boolean suivi(ServerPlayer p) {
        return Causerie.faits(p).getCompound("route").getInt("Genre") == CAP;
    }

    /** He has found him: the arrow goes out. */
    public static void arrive(ServerPlayer p) {
        if (suivi(p)) {
            Eclaireuse.route(p, CAP, null);
        }
    }

    private static void dire(ServerPlayer p, String cle) {
        p.displayClientMessage(Component.translatable("behemothmoon.boussole." + cle).withStyle(ChatFormatting.RED), true);
    }

    // ------------------------------------------------------------------ the Lord of the Legions drops it

    /** One for each player who fought there and has none; at least one. */
    public static void tomber(LivingEntity chef) {
        if (!(chef.level() instanceof ServerLevel w)) {
            return;
        }
        int n = 0;
        for (ServerPlayer p : w.players()) {
            n += p.distanceToSqr(chef) < 64 * 64 && !p.isSpectator() && !p.isCreative() && !p.getInventory().contains(new ItemStack(OBJET.get())) ? 1 : 0;
        }
        for (int i = 0; i < Math.max(1, n); i++) {
            ItemEntity e = new ItemEntity(w, chef.getX(), chef.getY() + 1.6, chef.getZ(), new ItemStack(OBJET.get()));
            e.setDeltaMovement((w.random.nextDouble() - 0.5) * 0.14, 0.32, (w.random.nextDouble() - 0.5) * 0.14);
            e.setGlowingTag(true);
            e.setUnlimitedLifetime();
            e.setDefaultPickUpDelay();
            w.addFreshEntity(e);
        }
        w.playSound(null, chef.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean autre) {
        return autre;
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> info, TooltipFlag f) {
        info.add(Component.translatable("item.behemothmoon.boussole_du_fils.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        info.add(Component.translatable("item.behemothmoon.boussole_du_fils.hint2").withStyle(ChatFormatting.DARK_RED));
    }
}
