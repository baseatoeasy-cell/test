package dev.thievestides;

import dev.thievestides.entity.PirateEntity;
import dev.thievestides.ship.SeaSpawner;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The pirates' answer to a grudge. The bigger the grudge (0-100), the bigger the party:
 * 10 points = 3 swords + 2 pistols, 50 = a captain with 5 + 5, 100 = a Grand Corsair, 2 captains and 10 + 10.
 * They come by ship to the coast, by ship at sea when the player sails, and on foot when he lives far inland.
 */
public final class PirateRaids {
    private static final String LAST_RAID = "TidesRaid";
    private static final int[] COOLDOWN_MINUTES = {25, 20, 16, 13, 10};

    public record Party(int melee, int ranged, int captains, int corsairs) {
        public int size() {
            return melee + ranged + captains + corsairs;
        }

        /** Highest rank first: he takes the helm and leads. */
        public List<EntityType<? extends PirateEntity>> types() {
            List<EntityType<? extends PirateEntity>> list = new ArrayList<>();
            for (int i = 0; i < corsairs; i++) list.add(ThievesTides.GRAND_CORSAIR.get());
            for (int i = 0; i < captains; i++) list.add(ThievesTides.PIRATE_CAPTAIN.get());
            for (int i = 0; i < ranged; i++) list.add(ThievesTides.PIRATE_GUNNER.get());
            for (int i = 0; i < melee; i++) list.add(ThievesTides.PIRATE.get());
            return list;
        }
    }

    private PirateRaids() {}

    private static int between(int points, int p0, int v0, int p1, int v1) {
        return Math.round(v0 + (v1 - v0) * Mth.clamp((points - p0) / (float) (p1 - p0), 0.0F, 1.0F));
    }

    /** Grudge points of a whole group are capped here: beyond 100, the raid keeps growing up to twice the size. */
    public static final int GROUP_MAX = 200;

    public static Party partyFor(int points) {
        int all = Mth.clamp(points, 1, GROUP_MAX);
        int p = Math.min(all, Grudge.MAX);
        double scale = PiratesConfig.RAID_SIZE_SCALE.get();
        int melee = p <= 50 ? between(p, 10, 3, 50, 5) : between(p, 50, 5, 100, 10);
        int ranged = p <= 50 ? between(p, 10, 2, 50, 5) : between(p, 50, 5, 100, 10);
        int captains = p >= 80 ? 2 : p >= 40 ? 1 : 0;
        int corsairs = p >= 80 ? 1 : 0;
        if (all > Grudge.MAX) {                       // a crew of players: more of everything
            melee = between(all, 100, melee, GROUP_MAX, 18);
            ranged = between(all, 100, ranged, GROUP_MAX, 18);
            captains += (all - Grudge.MAX) / 50;
            corsairs += all >= 180 ? 1 : 0;
        }
        return new Party(Math.max(1, (int) Math.round(melee * scale)), Math.max(1, (int) Math.round(ranged * scale)), captains, corsairs);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 400 != 211 || !PiratesConfig.RAIDS_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
            weathered(level, player);
            int grudge = Grudge.level(player);
            if (grudge <= 0 || !PaliersLink.raidsAllowed(player)) continue;
            CompoundTag data = persisted(player);
            long cooldown = (long) (COOLDOWN_MINUTES[grudge - 1] * PiratesConfig.RAID_COOLDOWN_SCALE.get() * 1200L);
            if (level.getGameTime() - data.getLong(LAST_RAID) < cooldown) continue;
            if (player.getRandom().nextFloat() >= 0.3F) continue;
            List<ServerPlayer> group = group(level, player);
            if (pendingEmissary(level, group) != null) continue;
            for (ServerPlayer p : group) mark(p, level.getGameTime(), false);   // no other raid for them meanwhile
            if (!atSea(level, player) && player.getRandom().nextFloat() < PiratesConfig.RANSOM_CHANCE.get()
                    && sendEmissary(level, player, ransomFor(groupPoints(group)))) continue;
            startRaid(level, player, group);
        }
    }

    // ------------------------------------------------------------------ groups of players

    /** The players near this one (himself first) who get the same raid. */
    public static List<ServerPlayer> group(ServerLevel level, ServerPlayer leader) {
        List<ServerPlayer> group = new ArrayList<>();
        group.add(leader);
        int r = PiratesConfig.GROUP_RADIUS.get();
        if (r <= 0) return group;
        for (ServerPlayer p : level.players()) {
            if (p != leader && p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(leader) < (double) r * r) group.add(p);
        }
        return group;
    }

    /** Their grudges added up: the leader's in full, the others' at half (a crew is stronger, but not twice as hated). */
    public static int groupPoints(List<ServerPlayer> group) {
        int total = Grudge.points(group.get(0));
        for (int i = 1; i < group.size(); i++) total += Grudge.points(group.get(i)) / 2;
        return Mth.clamp(total, 1, GROUP_MAX);
    }

    /** How strong the raid under way is (its points): surviving the strongest kind has its own advancement. */
    private static void remember(ServerPlayer p, int points) {
        CompoundTag data = persisted(p);
        data.putInt(RAID_POINTS, points);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
    }

    private static void mark(ServerPlayer p, long time, boolean active) {
        CompoundTag data = persisted(p);
        data.putLong(LAST_RAID, time);
        data.putBoolean(RAID_ACTIVE, active);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
    }

    /** Sends the raid on the leader's group. @return true if the pirates are on their way. */
    public static boolean startRaid(ServerLevel level, ServerPlayer leader, List<ServerPlayer> group) {
        int points = groupPoints(group);
        if (!launch(level, leader, points)) return false;
        for (ServerPlayer p : group) {
            mark(p, level.getGameTime(), true);
            remember(p, points);
            if (p != leader) {
                p.sendSystemMessage(Component.translatable("message.thieves_tides.raid_group", leader.getDisplayName(), points).withStyle(ChatFormatting.DARK_RED));
                p.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
            }
        }
        if (group.size() > 1) {
            leader.sendSystemMessage(Component.translatable("message.thieves_tides.raid_group_leader", group.size(), points).withStyle(ChatFormatting.DARK_RED));
        }
        return true;
    }

    // ------------------------------------------------------------------ the ransom

    public static int ransomFor(int points) {
        return 6 + points / 3;
    }

    @Nullable
    private static PirateEntity pendingEmissary(ServerLevel level, List<ServerPlayer> group) {
        for (ServerPlayer p : group) {
            for (PirateEntity e : level.getEntitiesOfClass(PirateEntity.class, p.getBoundingBox().inflate(128), PirateEntity::isEmissary)) {
                for (ServerPlayer q : group) if (q.getUUID().equals(e.emissaryFor())) return e;
            }
        }
        return null;
    }

    /**
     * The /tides raid command, same path as a real raid: on land an emissary comes first with the ransom offer
     * (always, not by chance), at sea or with {@code direct} the raid comes at once. @return 2 emissary, 1 raid, 0 failed
     */
    public static int commandRaid(ServerLevel level, ServerPlayer player, boolean direct) {
        List<ServerPlayer> group = group(level, player);
        PirateEntity pending = pendingEmissary(level, group);
        if (pending != null) pending.leaveInPeace();
        for (ServerPlayer p : group) mark(p, level.getGameTime(), false);
        if (!direct && !atSea(level, player) && sendEmissary(level, player, ransomFor(groupPoints(group)))) return 2;
        return startRaid(level, player, group) ? 1 : 0;
    }

    /** A pirate under a white flag walks up to the player and offers to spare him for a ransom. */
    private static boolean sendEmissary(ServerLevel level, ServerPlayer player, int cost) {
        BlockPos at = null;
        for (int i = 0; i < 30 && at == null; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            int d = 18 + level.random.nextInt(8);
            BlockPos p = standable(level, player.getBlockX() + (int) (Math.cos(a) * d), player.getBlockZ() + (int) (Math.sin(a) * d));
            if (p != null && Math.abs(p.getY() - player.getBlockY()) < 12) at = p;
        }
        if (at == null) return false;
        PirateEntity e = ThievesTides.PIRATE.get().create(level);
        if (e == null) return false;
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
        e.becomeEmissary(player, cost);
        level.addFreshEntity(e);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.emissary_coming").withStyle(ChatFormatting.GOLD));
        player.playNotifySound(net.minecraft.sounds.SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.0F, 0.8F);
        return true;
    }

    /** The emissary is in front of the player: the offer, with buttons in the chat. */
    public static void offerRansom(ServerLevel level, PirateEntity emissary, ServerPlayer leader) {
        int cost = emissary.ransom();
        Component pay = Component.translatable("message.thieves_tides.ransom.pay_button", cost).withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/tidesransom pay"))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("message.thieves_tides.ransom.pay_hover", cost))));
        Component refuse = Component.translatable("message.thieves_tides.ransom.refuse_button").withStyle(s -> s.withColor(ChatFormatting.RED).withBold(true)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/tidesransom refuse"))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("message.thieves_tides.ransom.refuse_hover"))));
        for (ServerPlayer p : group(level, leader)) {
            p.sendSystemMessage(Component.translatable("talk.thieves_tides.say", emissary.getDisplayName(),
                    Component.translatable("message.thieves_tides.ransom.offer", cost)).withStyle(ChatFormatting.GOLD));
            p.sendSystemMessage(Component.empty().append(pay).append("   ").append(refuse));
        }
    }

    /** Pays the emissary of the raid on this player's group. @return false if there is none or not enough doubloons. */
    public static boolean payRansom(ServerPlayer payer) {
        ServerLevel level = payer.serverLevel();
        PirateEntity e = emissaryFor(level, payer);
        if (e == null) {
            payer.sendSystemMessage(Component.translatable("message.thieves_tides.ransom.none").withStyle(ChatFormatting.GRAY));
            return false;
        }
        int cost = e.ransom();
        var inv = payer.getInventory();
        int have = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(ThievesTides.DOUBLOON.get())) have += inv.getItem(i).getCount();
        if (have < cost && !payer.isCreative()) {
            payer.sendSystemMessage(Component.translatable("message.thieves_tides.ransom.poor", cost, have).withStyle(ChatFormatting.RED));
            return false;
        }
        int left = cost;
        for (int i = 0; i < inv.getContainerSize() && left > 0 && !payer.isCreative(); i++) {
            var stack = inv.getItem(i);
            if (!stack.is(ThievesTides.DOUBLOON.get())) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        ServerPlayer leader = level.getPlayerByUUID(e.emissaryFor()) instanceof ServerPlayer l ? l : payer;
        for (ServerPlayer p : group(level, leader)) {
            Grudge.add(p, -8);
            mark(p, level.getGameTime(), false);              // they come back, but only after the usual delay
            p.sendSystemMessage(Component.translatable("message.thieves_tides.ransom.paid", payer.getDisplayName(), cost).withStyle(ChatFormatting.GOLD));
        }
        level.playSound(null, e.blockPosition(), net.minecraft.sounds.SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.0F, 1.2F);
        e.leaveInPeace();
        return true;
    }

    /** Refused (or no answer, or the messenger was killed): the raid comes now, and the emissary turns on them. */
    public static void refuseRansom(ServerPlayer player) {
        PirateEntity e = emissaryFor(player.serverLevel(), player);
        if (e == null) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.ransom.none").withStyle(ChatFormatting.GRAY));
            return;
        }
        ransomRefused(e, "message.thieves_tides.ransom.refused");
    }

    public static void ransomRefused(PirateEntity emissary, String message) {
        if (!(emissary.level() instanceof ServerLevel level)) return;
        java.util.UUID id = emissary.emissaryFor();
        if (id == null) return;
        emissary.endEmissary(emissary.isAlive());
        ServerPlayer leader = id != null && level.getPlayerByUUID(id) instanceof ServerPlayer l ? l : null;
        if (leader == null || !leader.isAlive()) return;
        List<ServerPlayer> group = group(level, leader);
        for (ServerPlayer p : group) {
            p.sendSystemMessage(Component.translatable(message).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        if (!startRaid(level, leader, group)) {
            for (ServerPlayer p : group) mark(p, level.getGameTime(), false);
        }
    }

    @Nullable
    private static PirateEntity emissaryFor(ServerLevel level, ServerPlayer player) {
        for (PirateEntity e : level.getEntitiesOfClass(PirateEntity.class, player.getBoundingBox().inflate(48), PirateEntity::isEmissary)) {
            if (player.getUUID().equals(e.emissaryFor())) return e;
            if (level.getPlayerByUUID(e.emissaryFor()) instanceof ServerPlayer leader && group(level, leader).contains(player)) return e;
        }
        return null;
    }

    // ------------------------------------------------------------------ the end of a raid

    @SubscribeEvent
    public static void onPlayerDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !persisted(player).getBoolean(RAID_ACTIVE)) return;
        CompoundTag data = persisted(player);
        data.putBoolean(RAID_ACTIVE, false);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.raid_lost").withStyle(ChatFormatting.DARK_RED));
    }

    /** Raid repelled: a chest of what the pirates left behind (or straight into the bags at sea), and the Navy hears of it. */
    private static void reward(ServerLevel level, ServerPlayer player) {
        int lvl = Math.max(1, Grudge.level(player));
        String tier = lvl <= 1 ? "small" : lvl == 2 ? "medium" : lvl <= 4 ? "large" : "huge";
        net.minecraft.resources.ResourceLocation table = ThievesTides.id("chests/" + tier + "/pirate_hoard");
        Standing.add(player, 3 + 2 * lvl);
        BlockPos spot = null;
        BlockPos c = player.blockPosition();
        for (int r = 2; r <= 5 && spot == null; r++) {
            for (int dx = -r; dx <= r && spot == null; dx++) {
                for (int dz = -r; dz <= r && spot == null; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = -2; dy <= 2; dy++) {
                        BlockPos p = c.offset(dx, dy, dz);
                        if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                                && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                            spot = p;
                            break;
                        }
                    }
                }
            }
        }
        if (spot != null) {
            level.setBlock(spot, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
            net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(level, level.random, spot, table);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 1, spot.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0);
            player.sendSystemMessage(Component.translatable("message.thieves_tides.raid_reward", spot.getX(), spot.getY(), spot.getZ()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, player.position())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (var stack : level.getServer().getLootData().getLootTable(table).getRandomItems(params)) {
                if (!player.getInventory().add(stack)) player.drop(stack, false);
            }
            player.sendSystemMessage(Component.translatable("message.thieves_tides.raid_reward_bags").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        player.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    private static final String RAID_ACTIVE = "TidesRaidActive";
    private static final String RAID_POINTS = "TidesRaidPoints";

    /** The strongest raid there is: sent at the highest grudge (level 5), led by a Grand Corsair. */
    public static boolean strongest(int points) {
        return points >= Grudge.THRESHOLDS[Grudge.THRESHOLDS.length - 1];
    }

    /**
     * For the logbook: -1 = the pirates don't hunt this player, -2 = a raid is under way, 0 = one may come at any
     * moment, n = at least n minutes of peace left, -3 = they wait for his tier (Behemoon : Paliers).
     */
    public static int minutesToRaid(ServerPlayer player) {
        int grudge = Grudge.level(player);
        if (grudge <= 0 || !PiratesConfig.RAIDS_ENABLED.get()) return -1;
        if (!PaliersLink.raidsAllowed(player)) return -3;
        CompoundTag data = persisted(player);
        if (data.getBoolean(RAID_ACTIVE)) return -2;
        long cooldown = (long) (COOLDOWN_MINUTES[grudge - 1] * PiratesConfig.RAID_COOLDOWN_SCALE.get() * 1200L);
        long left = cooldown - (player.level().getGameTime() - data.getLong(LAST_RAID));
        return left <= 0 ? 0 : (int) ((left + 1199) / 1200);
    }

    /** A raid on this player is over (2 min at least, no raider or hunting ship left around him) and he is alive. */
    private static void weathered(ServerLevel level, ServerPlayer player) {
        CompoundTag data = persisted(player);
        if (!data.getBoolean(RAID_ACTIVE) || level.getGameTime() - data.getLong(LAST_RAID) < 2400) return;
        if (!level.getEntitiesOfClass(dev.thievestides.entity.PirateEntity.class, player.getBoundingBox().inflate(96), p -> p.isRaider() && p.isAlive()).isEmpty()) return;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(160))) {
            if (ship.cls.isPirate() && ship.isHunting(player)) return;
        }
        data.putBoolean(RAID_ACTIVE, false);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        Grudge.award(player, "weathered_raid");
        if (strongest(data.getInt(RAID_POINTS))) Grudge.award(player, "strongest_raid");
        reward(level, player);
    }

    private static CompoundTag persisted(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Sends the party that matches the player's grudge. @return true if the pirates are on their way. */
    public static boolean launch(ServerLevel level, ServerPlayer player) {
        return launch(level, player, Math.max(1, Grudge.points(player)));
    }

    public static boolean launch(ServerLevel level, ServerPlayer player, int points) {
        Party party = partyFor(points);
        ShipClass cls = ShipClass.hunter(Math.max(1, Grudge.levelFor(Math.min(points, Grudge.MAX))));
        boolean sailing = atSea(level, player);
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, player.getBoundingBox().inflate(240))) {
            if (ship.cls.isPirate() && ship.isHunting(player)) return false; // already one on the way
        }
        if (sailing || nearCoast(level, player.blockPosition())) {
            ShipEntity ship = SeaSpawner.spawnHunter(level, player, cls, party, !sailing);
            if (ship != null) {
                if (!sailing && PiratesConfig.BOMBARD.get()) ship.setBombard(3 + 2 * Grudge.levelFor(Math.min(points, Grudge.MAX)));
                player.sendSystemMessage(Component.translatable(sailing ? "message.thieves_tides.hunter" : "message.thieves_tides.raid_ship", ship.shipName())
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                player.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
                return true;
            }
            if (sailing) return false;
        }
        return landRaid(level, player, party);
    }

    public static boolean atSea(ServerLevel level, Player player) {
        Entity root = player.getRootVehicle();
        BlockPos p = root.blockPosition();
        boolean wet = root.isInWater() || level.getFluidState(p).is(FluidTags.WATER) || level.getFluidState(p.below()).is(FluidTags.WATER);
        return wet && SeaSpawner.canSail(level, ShipClass.PIRATE_SLOOP, p.getX(), p.getZ());
    }

    public static boolean nearCoast(ServerLevel level, BlockPos pos) {
        int sea = level.getSeaLevel();
        if (pos.getY() < sea - 12 || pos.getY() > sea + 40) return false;
        for (int r = 16; r <= 80; r += 16) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                Holder<Biome> biome = level.getBiome(new BlockPos(pos.getX() + (int) (Math.cos(a) * r), sea, pos.getZ() + (int) (Math.sin(a) * r)));
                if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH)) return true;
            }
        }
        return false;
    }

    /** Far from the sea: the party arrives on foot, some 30 to 45 blocks away. */
    public static boolean landRaid(ServerLevel level, ServerPlayer player, Party party) {
        RandomSource random = level.random;
        BlockPos landing = findLanding(level, player.blockPosition(), random);
        if (landing == null) return false;
        for (EntityType<? extends PirateEntity> type : party.types()) {
            PirateEntity pirate = type.create(level);
            if (pirate == null) continue;
            BlockPos spot = spotNear(level, landing, random);
            pirate.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
            pirate.startRaid(player.blockPosition(), landing);
            level.addFreshEntity(pirate);
        }
        Component message = Component.translatable("message.thieves_tides.raid").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(landing, 96.0)) {
                p.sendSystemMessage(message);
                p.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
            }
        }
        return true;
    }

    @Nullable
    public static BlockPos findLanding(ServerLevel level, BlockPos center, RandomSource random) {
        for (int i = 0; i < 80; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            int d = 30 + random.nextInt(16);
            int x = center.getX() + (int) (Math.cos(a) * d);
            int z = center.getZ() + (int) (Math.sin(a) * d);
            if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
            BlockPos pos = standable(level, x, z);
            if (pos != null && Math.abs(pos.getY() - center.getY()) < 24) return pos;
        }
        return null;
    }

    public static BlockPos spotNear(ServerLevel level, BlockPos landing, RandomSource random) {
        for (int i = 0; i < 10; i++) {
            BlockPos pos = standable(level, landing.getX() + random.nextInt(9) - 4, landing.getZ() + random.nextInt(9) - 4);
            if (pos != null && Math.abs(pos.getY() - landing.getY()) <= 3) return pos;
        }
        return landing;
    }

    /** A spot where a mob can stand within the given radius of a position. */
    @Nullable
    public static BlockPos standableNear(ServerLevel level, BlockPos center, RandomSource random, int radius) {
        BlockPos at = standable(level, center.getX(), center.getZ());
        if (at != null) return at;
        for (int i = 0; i < 40; i++) {
            BlockPos pos = standable(level, center.getX() + random.nextInt(radius * 2 + 1) - radius, center.getZ() + random.nextInt(radius * 2 + 1) - radius);
            if (pos != null) return pos;
        }
        return null;
    }

    @Nullable
    private static BlockPos standable(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, pos.below(), Direction.UP)) return null;
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return null;
        if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return null;
        return pos;
    }
}
