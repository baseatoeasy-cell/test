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

    // ------------------------------------------------------------------ the bridge

    /** The river is looked at as soon as he speaks of the bridge, away from the game's own thread. */
    static void seek(GrandGardien g, ServerPlayer p) {
        if (!(g.level() instanceof ServerLevel l) || SEEKING.containsKey(p.getUUID()) || stage(p) != RIEN || known(l, g.blockPosition()) != null) {
            return;
        }
        var gen = l.getChunkSource().getGenerator();
        var state = l.getChunkSource().randomState();
        int x = g.blockPosition().getX(), z = g.blockPosition().getZ();
        SEEKING.put(p.getUUID(), CompletableFuture.supplyAsync(() -> PontDuVal.seek((a, b) -> gen.getBaseHeight(a, b, Heightmap.Types.OCEAN_FLOOR_WG, l, state), x, z, 48, 420, 5), Util.backgroundExecutor()));
    }

    private static PontDuVal.Site known(ServerLevel l, BlockPos from) {
        PontDuVal.Site best = null;
        double bd = 420 * 420;
        for (PontDuVal.Site s : PontDuVal.Ponts.of(l).all) {
            double d = s.middle().distSqr(from);
            if (d < bd && d > 24 * 24) {
                bd = d;
                best = s;
            }
        }
        return best;
    }

    /** "Show me the way": the bridge chosen (built if there is none yet); false when no river of the Vale is near. */
    static boolean accept(GrandGardien g, ServerPlayer p) {
        if (!(g.level() instanceof ServerLevel l)) {
            return false;
        }
        PontDuVal.Site site = known(l, g.blockPosition());
        if (site == null) {
            seek(g, p);
            var f = SEEKING.remove(p.getUUID());
            List<PontDuVal.Site> all = List.of();
            try {
                all = f == null ? all : f.get(12, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception e) {
                BehemothMoon.LOGGER.warn("[Behemoon] no bridge found for the scout's quest: {}", e.toString());
            }
            PontDuVal.Ground live = PontDuVal.live(l);
            for (PontDuVal.Site s : all) {
                BlockPos m = s.middle();
                for (int cx = m.getX() - 20 >> 4; cx <= m.getX() + 20 >> 4; cx++) {
                    for (int cz = m.getZ() - 20 >> 4; cz <= m.getZ() + 20 >> 4; cz++) {
                        l.getChunk(cx, cz);
                    }
                }
                // (the true ground there, plants and trees aside)
                PontDuVal.Site real = PontDuVal.cross(live, m.getX(), m.getZ());
                if (real != null && PontDuVal.free(l, real)) {
                    PontDuVal.build(l, real, live);
                    PontDuVal.Ponts.of(l).add(real);
                    site = real;
                    break;
                }
            }
        }
        if (site == null) {
            return false;
        }
        CompoundTag f = Causerie.faits(p);
        f.putInt("eclaireuse", ALLER);
        f.putLong("pont", site.middle().asLong());
        f.putLong("gardien", g.blockPosition().asLong());
        f.putString("monde", l.dimension().location().toString());
        tell(p);
        BehemothMoon.LOGGER.info("[Behemoon] the scout's bridge for {}: {}", p.getScoreboardName(), site.middle());
        return true;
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
        p.giveExperiencePoints(600);
        for (ItemStack s : List.of(new ItemStack(item("lanterne_de_releve")), new ItemStack(item("selenite_gem"), 12), new ItemStack(item("heliorite"), 2))) {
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
        tell(p);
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

    static void tell(ServerPlayer p) {
        CompoundTag f = Causerie.faits(p);
        int s = f.getInt("eclaireuse");
        Cap c = s == ALLER ? new Cap(1, BlockPos.of(f.getLong("pont")), f.getString("monde")) : s == RETOUR ? new Cap(2, BlockPos.of(f.getLong("gardien")), f.getString("monde")) : new Cap(0, BlockPos.ZERO, "");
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
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 7) {
            return;
        }
        tell(p);
        CompoundTag f = Causerie.faits(p);
        int s = f.getInt("eclaireuse");
        if (s != ALLER && s != RETOUR || !p.level().dimension().location().toString().equals(f.getString("monde"))) {
            return;
        }
        ServerLevel l = p.serverLevel();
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
