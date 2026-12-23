package dev.behemothmoon.croissant;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.MoonBoat;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.RegolithFarm;
import dev.behemothmoon.thalven.Sanctuaires;
import dev.behemothmoon.val.Causerie;
import dev.behemothmoon.val.Eclaireuse;
import dev.behemothmoon.world.Behemoon;
import dev.behemothmoon.worldgen.PontDuVal;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * v2.36.0 - the two other tabs of each counter of the Crescent (ChatGPT's design; Alexandre: "comme le Val", so the camp does
 * not move: a "stopover" is two days). Cartographer: a heading, then the chart of the stopovers. Stewardess: a dish served hot,
 * then a basket kept for the next stopover. Sailmaker: the boat rigged, mended or moored on the spot, then hauled back to the
 * quay. The third tab is a Grand Master's. Everything is decided here, on the server; the screen only shows it.
 */
public final class EscaleServices {
    public static final long ESCALE = 48000L;

    /** A line of a tab: what it is, what it says, its button, its price. */
    public record Ligne(int onglet, String id, ItemStack icone, Component titre, Component detail, Component bouton, boolean possible, ItemStack a, ItemStack b) {
    }

    /** What the screen shows. */
    public record Etat(int villageois, boolean grand, Component note, int humeur, List<Ligne> lignes) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(villageois);
            b.writeBoolean(grand);
            b.writeComponent(note);
            b.writeByte(humeur);
            b.writeVarInt(lignes.size());
            for (Ligne l : lignes) {
                b.writeByte(l.onglet);
                b.writeUtf(l.id, 32);
                b.writeItem(l.icone);
                b.writeComponent(l.titre);
                b.writeComponent(l.detail);
                b.writeComponent(l.bouton);
                b.writeBoolean(l.possible);
                b.writeItem(l.a);
                b.writeItem(l.b);
            }
        }

        static Etat decode(FriendlyByteBuf b) {
            int v = b.readVarInt();
            boolean g = b.readBoolean();
            Component n = b.readComponent();
            int h = b.readByte();
            List<Ligne> l = new ArrayList<>();
            for (int k = Math.min(32, b.readVarInt()); k > 0; k--) {
                l.add(new Ligne(b.readByte(), b.readUtf(32), b.readItem(), b.readComponent(), b.readComponent(), b.readComponent(), b.readBoolean(), b.readItem(), b.readItem()));
            }
            return new Etat(v, g, n, h, l);
        }

        static void handle(Etat m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ComptoirEscale.recevoir(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** A button pressed. */
    public record Demande(int villageois, String id) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(villageois);
            b.writeUtf(id, 32);
        }

        static Demande decode(FriendlyByteBuf b) {
            return new Demande(b.readVarInt(), b.readUtf(32));
        }

        static void handle(Demande m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null && p.level().getEntity(m.villageois) instanceof Villager v && v.isAlive() && v.getTradingPlayer() == p && EscaleGestes.near(p, v)
                        && Escales.metier(v) != null && Escales.variante(v) > 0) {
                    agir(p, v, Escales.metier(v), m.id);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    private EscaleServices() {
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Etat.class, Etat::encode, Etat::decode, Etat::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        c.registerMessage(id + 1, Demande.class, Demande::encode, Demande::decode, Demande::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        MinecraftForge.EVENT_BUS.addListener(EscaleServices::descente);
    }

    // ------------------------------------------------------------------ time and memory

    /** The number of the stopover under way, the same for all. */
    static long halte(ServerLevel l) {
        return l.getServer().overworld().getGameTime() / ESCALE;
    }

    /** "1 j 4 h" until the next one. */
    static Component attente(ServerLevel l) {
        long left = ESCALE - l.getServer().overworld().getGameTime() % ESCALE;
        return left >= 24000 ? Component.translatable("behemothmoon.croissant.attente.jours", left / 24000, left % 24000 / 1000) : left >= 1200
                ? Component.translatable("behemothmoon.croissant.attente.minutes", left / 1200) : Component.translatable("behemothmoon.croissant.attente.bientot");
    }

    /** What the Crescent keeps in mind of a player, through death. */
    static CompoundTag donnees(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG, 10)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains("BMCroissant", 10)) {
            kept.put("BMCroissant", new CompoundTag());
        }
        return kept.getCompound("BMCroissant");
    }

    /** The last boat he steered: the one the sailmaker hauls back. */
    private static void descente(EntityMountEvent e) {
        if (e.isDismounting() && e.getEntityMounting() instanceof ServerPlayer p && e.getEntityBeingMounted() instanceof Boat b && b.isAlive()) {
            CompoundTag d = donnees(p);
            d.putUUID("Barque", b.getUUID());
            d.putLong("BarqueLieu", b.blockPosition().asLong());
            d.putString("BarqueMonde", b.level().dimension().location().toString());
        }
    }

    // ------------------------------------------------------------------ what is offered

    /** Called when a counter opens (ValMarket). */
    public static void ouvrir(ServerPlayer p, Villager v) {
        if (Escales.metier(v) != null && Escales.variante(v) > 0) {
            String m = Escales.metier(v).id();
            envoyer(p, v, Component.translatable("behemothmoon.croissant.parole." + m.substring(10) + "." + p.getRandom().nextInt(3)), 0);
        }
    }

    private static void envoyer(ServerPlayer p, Villager v, Component note, int humeur) {
        BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Etat(v.getId(), Escales.grand(v), note, humeur, lignes(p, v, Escales.metier(v))));
    }

    private static Item objet(String id) {
        return ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
    }

    private static boolean a(ServerPlayer p, Item i, int n) {
        return p.getAbilities().instabuild || p.getInventory().countItem(i) >= n;
    }

    private static boolean paie(ServerPlayer p, Item i, int n) {
        if (p.getAbilities().instabuild) {
            return true;
        }
        return a(p, i, n) && p.getInventory().clearOrCountMatchingItems(s -> s.is(i), n, p.inventoryMenu.getCraftSlots()) >= n;
    }

    private static Component t(String k, Object... args) {
        return Component.translatable("behemothmoon.croissant." + k, args);
    }

    private static final List<String> CAPS = List.of("val", "ecarlate", "regolithe", "pont", "sanctuaire", "ici");

    private static List<Ligne> lignes(ServerPlayer p, Villager v, Escales.Metier m) {
        List<Ligne> out = new ArrayList<>();
        ServerLevel l = p.serverLevel();
        CompoundTag d = donnees(p);
        long halte = halte(l);
        boolean grand = Escales.grand(v), moon = l.dimension().equals(Behemoon.LEVEL);
        ItemStack none = ItemStack.EMPTY;
        switch (m) {
            case CARTOGRAPHE -> {
                boolean paper = a(p, Items.PAPER, 1);
                for (String c : CAPS) {
                    boolean known = !c.equals("sanctuaire") || Causerie.faits(p).getBoolean("ruines");
                    Item icon = switch (c) {
                        case "val" -> objet("jade_sapling");
                        case "ecarlate" -> objet("ember_bloom");
                        case "regolithe" -> objet("crescent_crystal");
                        case "pont" -> objet("val_brique");
                        case "sanctuaire" -> objet("carte_des_ruines");
                        default -> objet("table_des_cartes");
                    };
                    out.add(new Ligne(1, c, new ItemStack(icon == null ? Items.PAPER : icon), t("cap." + c), t(known ? "cap." + c + ".detail" : "cap.sanctuaire.inconnu"),
                            t("cap.bouton"), paper && known && moon, new ItemStack(Items.PAPER), none));
                }
                if (Causerie.faits(p).contains("route")) {
                    out.add(new Ligne(1, "replier", new ItemStack(Items.BARRIER), t("cap.replier"), t("cap.replier.detail"), t("cap.replier"), true, none, none));
                }
                Item atlas = EscaleObjets.CARTES.get(EscaleObjets.Sorte.ESCALES).get();
                boolean done = d.getLong("Atlas") == halte + 1;
                out.add(new Ligne(2, "atlas", new ItemStack(atlas), t("atlas"), !grand ? t("grand") : done ? t("attendre", attente(l)) : t("atlas.detail"), t("atlas.bouton"),
                        grand && !done && moon && a(p, Items.MAP, 1) && a(p, objet("behemoth_ingot"), 2), new ItemStack(Items.MAP), new ItemStack(objet("behemoth_ingot"), 2)));
            }
            case INTENDANTE -> {
                for (String f : new String[]{"pain_des_embruns", "gobie_des_greves_cuit", "compote_de_prunelles", "ration_des_iles"}) {
                    out.add(new Ligne(1, f, new ItemStack(objet(f)), Component.translatable("item.behemothmoon." + f), t("plat." + f), t("plat.bouton"), a(p, objet(f), 1), new ItemStack(objet(f)), none));
                }
                long basket = d.getLong("Panier");
                ItemStack rations = new ItemStack(objet("ration_des_iles"), 6);
                if (basket > 0) {
                    boolean ready = halte + 1 > basket;
                    out.add(new Ligne(2, "retirer", rations, t("panier"), ready ? t("panier.pret") : t("panier.attente", attente(l)), t("panier.retirer"), ready, none, none));
                } else {
                    out.add(new Ligne(2, "reserver", rations, t("panier"), grand ? t("panier.detail") : t("grand"), t("panier.bouton"),
                            grand && a(p, objet("gobie_des_greves_cru"), 3) && a(p, objet("pain_des_embruns"), 3), new ItemStack(objet("gobie_des_greves_cru"), 3), new ItemStack(objet("pain_des_embruns"), 3)));
                }
            }
            case VOILIER -> {
                MoonBoat b = barque(p, v);
                out.add(new Ligne(1, "greer", new ItemStack(RegolithFarm.VOILE.get()), t("greer"), t(b == null ? "barque.aucune" : b.hasSail() ? "barque.deja" : "greer.detail"), t("greer.bouton"),
                        b != null && b.wood() == 1 && !b.hasSail() && a(p, RegolithFarm.VOILE.get(), 1), new ItemStack(RegolithFarm.VOILE.get()), none));
                out.add(new Ligne(1, "radoub", new ItemStack(EscaleObjets.KIT.get()), t("radoub"), t(b == null ? "barque.aucune" : b.radoubee() ? "barque.deja" : "radoub.detail"), t("radoub.bouton"),
                        b != null && !b.radoubee() && a(p, EscaleObjets.KIT.get(), 1), new ItemStack(EscaleObjets.KIT.get()), none));
                out.add(new Ligne(1, "amarre", new ItemStack(EscaleObjets.AMARRE.get()), t("amarre"), t(b == null ? "barque.aucune" : b.amarree() ? "barque.deja" : "amarre.detail"), t("amarre.bouton"),
                        b != null && !b.amarree() && a(p, EscaleObjets.AMARRE.get(), 1), new ItemStack(EscaleObjets.AMARRE.get()), none));
                boolean done = d.getLong("Remorque") == halte + 1;
                boolean winch = EscalePostes.pres(l, v.blockPosition(), "treuil_du_croissant", 16) != null;
                out.add(new Ligne(2, "remorquer", new ItemStack(objet("crescent_boat")), t("remorquer"), !grand ? t("grand") : done ? t("attendre", attente(l)) : !winch ? t("remorquer.treuil") : !d.hasUUID("Barque") ? t("remorquer.aucune") : t("remorquer.detail"),
                        t("remorquer.bouton"), grand && !done && winch && d.hasUUID("Barque"), none, none));
            }
        }
        return out;
    }

    /** The nearest boat of the moon's woods around the counter. */
    private static MoonBoat barque(ServerPlayer p, Villager v) {
        MoonBoat best = null;
        for (MoonBoat b : p.serverLevel().getEntitiesOfClass(MoonBoat.class, v.getBoundingBox().inflate(28, 12, 28), Entity::isAlive)) {
            if (best == null || b.distanceToSqr(p) < best.distanceToSqr(p)) {
                best = b;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ what is done

    private static void agir(ServerPlayer p, Villager v, Escales.Metier m, String id) {
        Ligne l = lignes(p, v, m).stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
        if (l == null || !l.possible) {
            refus(p, v, l == null ? t("refus") : l.detail);
            return;
        }
        ServerLevel level = p.serverLevel();
        CompoundTag d = donnees(p);
        long halte = halte(level);
        Component said;
        switch (id) {
            case "replier" -> {
                Eclaireuse.route(p, 0, null);
                said = t("cap.replie");
            }
            case "atlas" -> {
                if (!paie(p, Items.MAP, 1) || !paie(p, objet("behemoth_ingot"), 2)) {
                    refus(p, v, t("refus"));
                    return;
                }
                d.putLong("Atlas", halte + 1);
                EscaleObjets.derouler(level, p, EscaleObjets.Sorte.ESCALES, null);
                said = t("atlas.fait");
            }
            case "reserver" -> {
                if (!paie(p, objet("gobie_des_greves_cru"), 3) || !paie(p, objet("pain_des_embruns"), 3)) {
                    refus(p, v, t("refus"));
                    return;
                }
                d.putLong("Panier", halte + 1);
                level.playSound(null, v.blockPosition(), Escales.son("marmite"), SoundSource.NEUTRAL, 0.7F, 1);
                said = t("panier.fait", attente(level));
            }
            case "retirer" -> {
                ItemStack s = new ItemStack(objet("ration_des_iles"), 6);
                if (!p.getInventory().add(s)) {
                    // (what found no room goes back into the basket: nothing is lost nor doubled)
                    p.getInventory().clearOrCountMatchingItems(x -> x.is(s.getItem()), 6 - s.getCount(), p.inventoryMenu.getCraftSlots());
                    refus(p, v, t("panier.plein"));
                    return;
                }
                d.remove("Panier");
                said = t("panier.rendu");
            }
            case "greer" -> {
                MoonBoat b = barque(p, v);
                paie(p, RegolithFarm.VOILE.get(), 1);
                b.setSail(true);
                level.playSound(null, b.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1, 0.8F);
                said = t("greer.fait");
            }
            case "radoub" -> said = EscaleObjets.radouber(p, barque(p, v));
            case "amarre" -> said = EscaleObjets.amarrer(p, barque(p, v));
            case "remorquer" -> {
                Component no = remorquer(p, v, level, d);
                if (no != null) {
                    refus(p, v, no);
                    return;
                }
                d.putLong("Remorque", halte + 1);
                said = t("remorquer.fait");
            }
            default -> {
                if (m == Escales.Metier.CARTOGRAPHE) {
                    paie(p, Items.PAPER, 1);
                    cap(p, v, level, id);
                    said = t("cap.trace");
                } else {
                    said = servir(p, level, id);
                }
            }
        }
        EscaleGestes.jouer(v, m == Escales.Metier.INTENDANTE ? "servir" : "donner");
        envoyer(p, v, said, 1);
    }

    private static void refus(ServerPlayer p, Villager v, Component why) {
        p.level().playSound(null, v.blockPosition(), Escales.son("refus"), SoundSource.NEUTRAL, 0.5F, 1);
        envoyer(p, v, why, 2);
    }

    /** Eaten there and then, still hot: it feeds as it does, and its effect lasts twice as long. */
    private static Component servir(ServerPlayer p, ServerLevel level, String id) {
        ItemStack one = new ItemStack(objet(id));
        paie(p, one.getItem(), 1);
        p.getFoodData().eat(one.getItem(), one, p);
        switch (id) {
            case "pain_des_embruns" -> p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1800));
            case "gobie_des_greves_cuit" -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800));
            case "compote_de_prunelles" -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 320));
            default -> p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1));
        }
        level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1);
        return t("plat.fait");
    }

    /** The heading: looked for away from the game's thread, then the arrow. */
    private static void cap(ServerPlayer p, Villager v, ServerLevel level, String id) {
        BlockPos from = p.blockPosition();
        level.playSound(null, v.blockPosition(), Escales.son("plume"), SoundSource.NEUTRAL, 0.7F, 1);
        BlockPos home = v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).map(g -> g.pos()).orElse(v.blockPosition());
        BlockPos bridge = id.equals("pont") ? PontDuVal.Ponts.of(level).all.stream().map(PontDuVal.Site::middle).min(java.util.Comparator.comparingDouble(b -> b.distSqr(from))).orElse(null) : null;
        CompletableFuture.supplyAsync(() -> switch (id) {
            case "val" -> biome(level, from, "selenian_vale");
            case "ecarlate" -> biome(level, from, "scarlet_wastes");
            case "regolithe" -> biome(level, from, "regolith_seas");
            case "pont" -> bridge;
            case "sanctuaire" -> {
                BlockPos at = Sanctuaires.pres(level, from, 6000);
                yield at == null ? null : Sanctuaires.entree(at);
            }
            default -> home;
        }, Util.backgroundExecutor()).whenCompleteAsync((to, err) -> {
            boolean here = to != null && Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ()) < 14;
            if (to == null || here) {
                p.displayClientMessage(t(here ? "cap.deja" : "cap.rien").copy().withStyle(ChatFormatting.GOLD), false);
                if (!p.getAbilities().instabuild) {
                    p.getInventory().add(new ItemStack(Items.PAPER));
                }
            } else {
                Eclaireuse.route(p, 3 + CAPS.indexOf(id), to);
            }
        }, level.getServer());
    }

    private static BlockPos biome(ServerLevel level, BlockPos from, String id) {
        var found = level.getChunkSource().getGenerator().getBiomeSource().findClosestBiome3d(from.atY(64), 6400, 48, 64, b -> b.is(BehemothMoon.id(id)), level.getChunkSource().randomState().sampler(), level);
        return found == null ? null : found.getFirst();
    }

    /** The last boat he steered, wherever he left it within 256 blocks, back on the water nearest to the winch. Null when it is done. */
    private static Component remorquer(ServerPlayer p, Villager v, ServerLevel level, CompoundTag d) {
        BlockPos left = BlockPos.of(d.getLong("BarqueLieu")), winch = EscalePostes.pres(level, v.blockPosition(), "treuil_du_croissant", 16);
        if (!d.getString("BarqueMonde").equals(level.dimension().location().toString()) || left.distSqr(v.blockPosition()) > 256 * 256) {
            return t("remorquer.loin");
        }
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(left), 3, left);
        level.getChunk(left);
        Entity e = level.getEntity(d.getUUID("Barque"));
        if (!(e instanceof Boat b) || !b.isAlive()) {
            return t("remorquer.perdue");
        }
        if (b.isVehicle()) {
            return t("remorquer.occupee");
        }
        if (b instanceof Container c && !c.isEmpty()) {
            return t("remorquer.pleine");
        }
        BlockPos quay = null;
        for (BlockPos q : BlockPos.betweenClosed(winch.offset(-14, -4, -14), winch.offset(14, 2, 14))) {
            if ((quay == null || q.distSqr(winch) < quay.distSqr(winch)) && level.getFluidState(q).is(FluidTags.WATER) && level.getBlockState(q.above()).isAir() && level.getBlockState(q.above(2)).isAir()) {
                boolean open = true;
                for (int i = -1; i <= 1 && open; i++) {
                    for (int k = -1; k <= 1 && open; k++) {
                        open = level.getFluidState(q.offset(i, 0, k)).is(FluidTags.WATER) && level.getBlockState(q.offset(i, 1, k)).isAir();
                    }
                }
                if (open && level.getEntitiesOfClass(Boat.class, new net.minecraft.world.phys.AABB(q).inflate(1, 1, 1), x -> x != b).isEmpty()) {
                    quay = q.immutable();
                }
            }
        }
        if (quay == null) {
            return t("remorquer.quai");
        }
        level.sendParticles(ParticleTypes.SPLASH, b.getX(), b.getY() + 0.3, b.getZ(), 30, 0.7, 0.1, 0.7, 0.1);
        b.moveTo(quay.getX() + 0.5, quay.getY() + 0.9, quay.getZ() + 0.5, b.getYRot(), 0);
        b.setDeltaMovement(0, 0, 0);
        level.sendParticles(ParticleTypes.SPLASH, b.getX(), b.getY() + 0.3, b.getZ(), 60, 0.8, 0.1, 0.8, 0.15);
        level.playSound(null, winch, Escales.son("bois"), SoundSource.BLOCKS, 1, 0.8F);
        level.playSound(null, quay, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.8F, 0.9F);
        d.putLong("BarqueLieu", quay.asLong());
        return null;
    }
}
