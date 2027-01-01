package dev.behemothmoon.val;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModCreatures;
import dev.behemothmoon.registry.ModItems;
import dev.behemothmoon.worldgen.PontDuVal;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * v2.36.0 - the scout of the ford (Alexandre, 22/12). The Great Guardian lights the way; an arrow over the player's life
 * leads to a bridge of the Vale; the scout lies there, struck down; her lantern, a shard of a scarlet blade in its glass,
 * goes back to the Guardian, who reads in it that the Legion's war is coming to the peaceful Vale. The player's facts (kept
 * with him) hold where he is: "eclaireuse" 0 nothing, 1 on his way, 2 on his way back, 3 done; "pont", "gardien" the places.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Eclaireuse {
    public static final int RIEN = 0, ALLER = 1, RETOUR = 2, FAIT = 3;
    private static final Map<UUID, CompletableFuture<List<PontDuVal.Site>>> SEEKING = new ConcurrentHashMap<>();
    private static final Map<UUID, Cap> TOLD = new ConcurrentHashMap<>();

    private Eclaireuse() {
    }

    public static int stage(Player p) {
        return Causerie.faits(p).getInt("eclaireuse");
    }

    /** The bridges already standing are known before any new land is made. */
    @SubscribeEvent
    public static void onLoad(net.minecraftforge.event.level.LevelEvent.Load e) {
        if (e.getLevel() instanceof ServerLevel l && l.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
            PontDuVal.Ponts.of(l);
        }
    }

    // ------------------------------------------------------------------ the bridge

    /** The river is looked at as soon as he speaks of the bridge, away from the game's own thread. */
    static void seek(GrandGardien g, ServerPlayer p) {
        if (g.level() instanceof ServerLevel l && stage(p) == RIEN && known(l, g.blockPosition()) == null) {
            seek(l, g.blockPosition(), p.getUUID());
        }
    }

    /**
     * First by the relief's own curve (depth, a hundred times cheaper than a column of the generator), then the few crossings
     * it promises are measured for real.
     */
    private static void seek(ServerLevel l, BlockPos o, UUID who) {
        if (SEEKING.containsKey(who)) {
            return;
        }
        var gen = l.getChunkSource().getGenerator();
        var state = l.getChunkSource().randomState();
        SEEKING.put(who, CompletableFuture.supplyAsync(() -> {
            PontDuVal.Ground curve = PontDuVal.curve(state);
            PontDuVal.Ground real = (a, b) -> gen.getBaseHeight(a, b, Heightmap.Types.OCEAN_FLOOR_WG, l, state);
            List<PontDuVal.Site> out = new java.util.ArrayList<>();
            int tried = 0;
            long t0 = System.currentTimeMillis();
            // (those that cut the way come first; any other only if there is none)
            List<PontDuVal.Site> some = PontDuVal.seek(curve, o.getX(), o.getZ(), 40, 600, 24), all = new java.util.ArrayList<>();
            some.stream().filter(s -> PontDuVal.utile(curve, s)).forEach(all::add);
            some.stream().filter(s -> !all.contains(s)).forEach(all::add);
            for (PontDuVal.Site s : all) {
                BlockPos m = s.middle();
                PontDuVal.Site r = null;
                for (int[] d : new int[][]{{0, 0}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
                    r = r == null ? PontDuVal.cross(real, m.getX() + d[0], m.getZ() + d[1]) : r;
                }
                if (r != null) {
                    out.add(r);
                }
                if (out.size() >= 2 || ++tried > 16) {
                    break;
                }
            }
            BehemothMoon.LOGGER.info("[Behemoon] the Vale's rivers around {}: {} crossings looked at, {} good, {} ms", o, tried, out.size(), System.currentTimeMillis() - t0);
            return out;
        }, Util.backgroundExecutor()));
    }

    private static PontDuVal.Site known(ServerLevel l, BlockPos from) {
        PontDuVal.Site best = null;
        double bd = 620 * 620;
        for (PontDuVal.Site s : PontDuVal.Ponts.of(l).all) {
            double d = s.middle().distSqr(from);
            if (d < bd && d > 24 * 24) {
                bd = d;
                best = s;
            }
        }
        return best;
    }

    /** "Show me the way": at once when a bridge is known, else as soon as the river has been found (tick, below). */
    static boolean accept(GrandGardien g, ServerPlayer p) {
        if (!(g.level() instanceof ServerLevel l) || !l.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
            return false;
        }
        CompoundTag f = Causerie.faits(p);
        f.putInt("eclaireuse", ALLER);
        f.putLong("gardien", g.blockPosition().asLong());
        f.putString("monde", l.dimension().location().toString());
        f.remove("pont");
        PontDuVal.Site site = known(l, g.blockPosition());
        if (site != null) {
            go(p, site);
        } else {
            seek(l, g.blockPosition(), p.getUUID());
        }
        return true;
    }

    private static void go(ServerPlayer p, PontDuVal.Site site) {
        Causerie.faits(p).putLong("pont", site.middle().asLong());
        SEEKING.remove(p.getUUID());
        CHOSEN.remove(p.getUUID());
        tell(p);
        BehemothMoon.LOGGER.info("[Behemoon] the scout's bridge for {}: {}", p.getScoreboardName(), site.middle());
    }

    /** The crossings still to be looked at in the world itself, for each player who waits for his way. */
    private static final Map<UUID, java.util.ArrayDeque<PontDuVal.Site>> CHOSEN = new ConcurrentHashMap<>();

    /** Waits for the river, then for its land, then builds: nothing of it stops the game. */
    private static void find(ServerPlayer p, ServerLevel l) {
        UUID id = p.getUUID();
        BlockPos from = BlockPos.of(Causerie.faits(p).getLong("gardien"));
        PontDuVal.Site site = known(l, from);
        if (site != null) {
            go(p, site);
            return;
        }
        var left = CHOSEN.get(id);
        if (left == null) {
            seek(l, from, id);
            var f = SEEKING.get(id);
            if (!f.isDone()) {
                return;
            }
            List<PontDuVal.Site> all = List.of();
            try {
                all = f.get();
            } catch (Exception e) {
                BehemothMoon.LOGGER.warn("[Behemoon] the scout's river: {}", e.toString());
            }
            CHOSEN.put(id, left = new java.util.ArrayDeque<>(all));
        }
        PontDuVal.Site s = left.peek();
        if (s == null) {
            // no river of the Vale around his garden
            SEEKING.remove(id);
            CHOSEN.remove(id);
            Causerie.faits(p).putInt("eclaireuse", RIEN);
            p.sendSystemMessage(Component.translatable("behemothmoon.gardien.loin.texte").withStyle(net.minecraft.ChatFormatting.ITALIC, net.minecraft.ChatFormatting.AQUA));
            tell(p);
            return;
        }
        BlockPos m = s.middle();
        var at = new net.minecraft.world.level.ChunkPos(m);
        l.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, at, 3, m);
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                if (!l.hasChunk(at.x + cx, at.z + cz)) {
                    return;
                }
            }
        }
        // (the land may have made its own bridge there, now that it stands)
        for (PontDuVal.Site o : PontDuVal.Ponts.of(l).all) {
            if (o.middle().distSqr(m) < 72 * 72) {
                go(p, o);
                return;
            }
        }
        left.poll();
        // (the true ground there, plants and trees aside)
        PontDuVal.Ground live = PontDuVal.live(l);
        PontDuVal.Site real = null;
        for (int[] d : new int[][]{{0, 0}, {5, 0}, {-5, 0}, {0, 5}, {0, -5}}) {
            real = real == null ? PontDuVal.cross(live, m.getX() + d[0], m.getZ() + d[1]) : real;
        }
        if (real != null && PontDuVal.eau(l, live, real) && PontDuVal.free(l, real)) {
            PontDuVal.build(l, real, live);
            PontDuVal.Ponts.of(l).add(real);
            go(p, real);
        }
    }

    // ------------------------------------------------------------------ what she leaves, and the end of it

    static boolean lantern(Player p) {
        return p.getInventory().contains(new ItemStack(ModItems.LANTERNE_ETEINTE.get()));
    }

    /** The Guardian lights her lantern again: the player is thanked. */
    static void finish(ServerPlayer p) {
        CompoundTag f = Causerie.faits(p);
        if (f.getInt("eclaireuse") != RETOUR) {
            return;
        }
        p.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.LANTERNE_ETEINTE.get()), 1, p.inventoryMenu.getCraftSlots());
        f.putInt("eclaireuse", FAIT);
        f.putInt("rang", Math.max(1, f.getInt("rang")));
        p.giveExperiencePoints(60);
        for (ItemStack s : List.of(new ItemStack(item("pain_ilun"), 4), new ItemStack(item("boisson_orge_mousseuse"), 2), new ItemStack(item("lanterne_de_releve")))) {
            if (!p.getInventory().add(s)) {
                p.drop(s, false);
            }
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 0.8F);
        var a = p.server.getAdvancements().getAdvancement(BehemothMoon.id("eclaireuse_du_gue"));
        if (a != null) {
            for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) {
                p.getAdvancements().award(a, c);
            }
        }
        rallumer(p);
        tell(p);
    }

    /** v2.51.0 - on the wall of lanterns, at the end of the Temple's garden, one place was empty: hers. */
    private static void rallumer(ServerPlayer p) {
        net.minecraft.server.level.ServerLevel l = p.serverLevel();
        if (!l.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
            return;
        }
        var v = dev.behemothmoon.lieux.Lieux.pres(l, dev.behemothmoon.lieux.Genre.ARRIVEE, null, p.blockPosition(), 400);
        if (v == null) {
            return;
        }
        for (var c : v.corps()) {
            if (c.plan().nom.equals("val/temple")) {
                BlockPos at = new BlockPos(c.wx(11, -20), c.y() + 6, c.wz(11, -20)), pres = new BlockPos(c.wx(10, -20), c.y() + 6, c.wz(10, -20));
                var s = l.getBlockState(pres);
                if (l.isLoaded(at) && l.getBlockState(at).isAir() && net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(s.getBlock()).getPath().equals("lanterne_de_releve")) {
                    l.setBlock(at, s, 3);
                    l.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.02);
                    l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, 0.8F);
                }
            }
        }
    }

    private static net.minecraft.world.item.Item item(String id) {
        return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
    }

    // ------------------------------------------------------------------ the arrow over the player's life

    /** Where to go: kind 0 nowhere, 1 the bridge, 2 the Great Guardian. */
    public record Cap(int kind, BlockPos to, String world) {
        void encode(FriendlyByteBuf b) {
            b.writeByte(kind);
            b.writeBlockPos(to);
            b.writeUtf(world, 128);
        }

        static Cap decode(FriendlyByteBuf b) {
            return new Cap(b.readByte(), b.readBlockPos(), b.readUtf(128));
        }

        static void handle(Cap m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.CapHud.set(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Cap.class, Cap::encode, Cap::decode, Cap::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** v2.36.0 - a heading taken with a cartographer of the Crescent (3 the Vale, 4 the Scarlet lands, 5 the seas, 6 a bridge, 7 the sanctuary, 8 the stopover). */
    private static Cap route(CompoundTag f) {
        CompoundTag r = f.getCompound("route");
        return r.isEmpty() ? new Cap(0, BlockPos.ZERO, "") : new Cap(r.getInt("Genre"), BlockPos.of(r.getLong("Vers")), r.getString("Monde"));
    }

    public static void route(ServerPlayer p, int kind, BlockPos to) {
        CompoundTag f = Causerie.faits(p);
        if (to == null) {
            f.remove("route");
        } else {
            CompoundTag r = new CompoundTag();
            r.putInt("Genre", kind);
            r.putLong("Vers", to.asLong());
            r.putString("Monde", p.level().dimension().location().toString());
            f.put("route", r);
        }
        tell(p);
    }

    static void tell(ServerPlayer p) {
        CompoundTag f = Causerie.faits(p);
        int s = f.contains("pont") ? f.getInt("eclaireuse") : 0;
        Cap c = s == ALLER ? new Cap(1, BlockPos.of(f.getLong("pont")), f.getString("monde")) : s == RETOUR ? new Cap(2, BlockPos.of(f.getLong("gardien")), f.getString("monde")) : route(f);
        if (!c.equals(TOLD.put(p.getUUID(), c))) {
            BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), c);
        }
    }

    @SubscribeEvent
    public static void in(PlayerEvent.PlayerLoggedInEvent e) {
        TOLD.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void out(PlayerEvent.PlayerLoggedOutEvent e) {
        TOLD.remove(e.getEntity().getUUID());
        SEEKING.remove(e.getEntity().getUUID());
        CHOSEN.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 7) {
            return;
        }
        tell(p);
        CompoundTag f = Causerie.faits(p);
        CompoundTag way = f.getCompound("route");
        if (!way.isEmpty() && p.level().dimension().location().toString().equals(way.getString("Monde"))) {
            BlockPos to = BlockPos.of(way.getLong("Vers"));
            double dx = to.getX() + 0.5 - p.getX(), dz = to.getZ() + 0.5 - p.getZ();
            if (dx * dx + dz * dz < 144) {
                p.displayClientMessage(Component.translatable("behemothmoon.cap.arrive").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                route(p, 0, null);
            }
        }
        int s = f.getInt("eclaireuse");
        if (s != ALLER && s != RETOUR || !p.level().dimension().location().toString().equals(f.getString("monde"))) {
            return;
        }
        ServerLevel l = p.serverLevel();
        if (!f.contains("pont")) {
            find(p, l);
            return;
        }
        BlockPos b = BlockPos.of(f.getLong("pont"));
        if (b.distSqr(p.blockPosition()) < 72 * 72 && l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(b)) && p.tickCount > 100
                && l.getEntitiesOfClass(Tombee.class, new AABB(b).inflate(6)).isEmpty()) {
            var type = ModCreatures.TYPES.get("eclaireuse_tombee");
            var x = type == null || !type.isPresent() ? null : type.get().create(l);
            if (x != null) {
                // she lies along the way, a step to the side of its middle
                double y = b.getY();
                var shape = l.getBlockState(b).getCollisionShape(l, b);
                y = shape.isEmpty() ? l.getBlockState(b.below()).getCollisionShape(l, b.below()).isEmpty() ? y : y - 1 + l.getBlockState(b.below()).getCollisionShape(l, b.below()).max(net.minecraft.core.Direction.Axis.Y) : y + shape.max(net.minecraft.core.Direction.Axis.Y);
                x.moveTo(b.getX() + 0.5, y, b.getZ() + 0.5, 35, 0);
                x.yBodyRot = x.yHeadRot = 35;
                x.home = b;
                l.addFreshEntity(x);
            }
        }
    }

    // ------------------------------------------------------------------ she

    public static final class Tombee extends BehemoonCreature {
        public Tombee(EntityType<? extends BehemoonCreature> type, Level level) {
            super(type, level);
            setPersistenceRequired();
        }

        @Override
        protected void registerGoals() {
        }

        @Override
        protected void updateClip() {
            if (!clip().equals("gisante")) {
                play("gisante", true);
            }
            getNavigation().stop();
            if (level() instanceof ServerLevel l && tickCount % 200 == 0) {
                // the watch carries her home once nobody has anything left to do here
                for (ServerPlayer p : l.players()) {
                    int s = stage(p);
                    if (p.distanceToSqr(this) < 96 * 96 && (s == ALLER || s == RETOUR)) {
                        return;
                    }
                }
                discard();
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean isInvulnerable() {
            return true;
        }

        @Override
        public boolean canBeCollidedWith() {
            return false;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return null;
        }

        @Override
        public InteractionResult mobInteract(Player p, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (p instanceof ServerPlayer sp) {
                CompoundTag f = Causerie.faits(sp);
                int s = f.getInt("eclaireuse");
                if (s != ALLER && s != RETOUR || lantern(sp)) {
                    sp.displayClientMessage(Component.translatable("behemothmoon.eclaireuse.repos"), true);
                    return InteractionResult.CONSUME;
                }
                ItemStack it = new ItemStack(ModItems.LANTERNE_ETEINTE.get());
                if (!sp.getInventory().add(it)) {
                    sp.drop(it, false);
                }
                f.putInt("eclaireuse", RETOUR);
                tell(sp);
                sp.sendSystemMessage(Component.translatable("behemothmoon.eclaireuse.lanterne").withStyle(net.minecraft.ChatFormatting.ITALIC, net.minecraft.ChatFormatting.AQUA));
                level().playSound(null, blockPosition(), SoundEvents.LANTERN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.6F);
                level().playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 0.5F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public AABB getBoundingBoxForCulling() {
            return getBoundingBox().inflate(1.6);
        }
    }
}
