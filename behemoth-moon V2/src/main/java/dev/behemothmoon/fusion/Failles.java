package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.kharzuul.Revanche;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.45.0 - the rifts of the worlds: on Behemoon, away from the Vale, the sky tears and another world of the pack looks through. Nothing is
 * listed by hand: every dimension that is installed is read as its own mod made it - the monsters of its biomes, the chests of its
 * structures - so a mod added tomorrow has its rift too. One touches it; three waves come out, the last one led by a herald; it closes and gives
 * what that world hides in its chests, and shards that make a key to open another.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Failles {

    public static final String MARQUE = "behemothmoon_faille";

    /** A world as its mod made it: what walks there, what its chests hold, its colours. */
    public record Monde(ResourceLocation id, Map<EntityType<?>, Integer> monstres, List<ResourceLocation> coffres, int clair, int fonce) {
    }

    /** The colours we know better than their fog does. */
    private static final Map<String, int[]> TEINTES = Map.of("minecraft:the_nether", new int[]{0xFF6A1E, 0xFFC94A}, "minecraft:the_end", new int[]{0xC47AFF, 0xF2EFA0}, "twilightforest:twilight_forest", new int[]{0x46D08A, 0xC2F59A},
            "aether:the_aether", new int[]{0x86D4FF, 0xFFE9A6}, "undergarden:undergarden", new int[]{0x8FBF3C, 0xD8E27A}, "deeperdarker:otherside", new int[]{0x1FD0C8, 0x0E5F78}, "eternal_starlight:starlight", new int[]{0x6F8CFF, 0xBFE4FF},
            "the_bumblezone:the_bumblezone", new int[]{0xFFB000, 0xFFE57A});
    private static final java.util.regex.Pattern PAS_UN_COFFRE = java.util.regex.Pattern.compile("boss|trophy|reward|jackpot|bonus|useless|dropper|dispenser|_key|spawner");
    private static List<Monde> mondes;
    private static final Map<ResourceLocation, Map<EntityType<?>, Integer>> HABITANTS = new HashMap<>();
    private static final Map<UUID, Long> DERNIERE = new HashMap<>();
    /** Kinds that no blow can hurt, found out when the first of them comes (the Aether's whirlwinds): they stay on their side. */
    static final java.util.Set<EntityType<?>> INTOUCHABLES = new java.util.HashSet<>();
    private static final java.util.Set<EntityType<?>> ESSAYES = new java.util.HashSet<>();
    private static final net.minecraft.tags.TagKey<EntityType<?>> SANS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, BehemothMoon.id("sans_faille"));
    private static final List<Faille> OUVERTES = new ArrayList<>();

    private Failles() {
    }

    // ------------------------------------------------------------------ the worlds

    public static List<Monde> mondes(MinecraftServer s) {
        if (mondes == null) {
            List<Monde> l = new ArrayList<>();
            for (ServerLevel w : s.getAllLevels()) {
                try {
                    Monde m = lire(s, w);
                    if (m != null) {
                        l.add(m);
                    }
                } catch (RuntimeException e) {
                    BehemothMoon.LOGGER.warn("[Behemoon] no rift for {}: {}", w.dimension().location(), e.toString());
                }
            }
            l.sort(java.util.Comparator.comparing(m -> m.id.toString()));
            mondes = l;
            HABITANTS.clear();
            BehemothMoon.LOGGER.info("[Behemoon] rifts: {}", l.stream().map(m -> m.id + " (" + m.monstres.size() + " monsters, " + m.coffres.size() + " chests)").toList());
        }
        return mondes;
    }

    @Nullable
    private static Monde lire(MinecraftServer s, ServerLevel w) {
        ResourceLocation id = w.dimension().location();
        if (w.dimension() == Level.OVERWORLD || id.getNamespace().equals(BehemothMoon.MOD_ID) || w.dimension() == Revanche.MONDE) {
            return null;
        }
        // v2.46.0 (Alexandre, 29/12: "for the End, only creatures of the End, the Nether the same"): mods that add their monsters to every biome
        // of every dimension put them here too. Only those of this world are kept: made by its own mod, or by a mod that peoples no other world
        // (the End's own mods, those that add to the Aether; not Born in Chaos, that keeps two of its monsters for the Nether alone).
        Map<EntityType<?>, Integer> tous = habitants(s, w), m = new LinkedHashMap<>();
        java.util.Set<String> ailleurs = new java.util.HashSet<>();
        for (ServerLevel o : s.getAllLevels()) {
            if (o != w && !o.dimension().location().getNamespace().equals(BehemothMoon.MOD_ID)) {
                habitants(s, o).keySet().forEach(t -> ailleurs.add(EntityType.getKey(t).getNamespace()));
            }
        }
        tous.forEach((t, poids) -> {
            String mod = EntityType.getKey(t).getNamespace();
            if (!mod.equals("minecraft") && (mod.equals(id.getNamespace()) || !ailleurs.contains(mod))) {
                m.put(t, poids);
            }
        });
        // (and those a tag names: the vanilla ones, whom no name tells apart, and those that only live in the structures of a mod)
        int moyen = Math.max(1, (int) m.values().stream().mapToInt(x -> x).average().orElse(10));
        for (var h : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, BehemothMoon.id("faille/" + id.getNamespace() + "/" + id.getPath())))) {
            if (convient(h.value())) {
                m.putIfAbsent(h.value(), Math.min(moyen, tous.getOrDefault(h.value(), moyen)));
            }
        }
        if (m.isEmpty()) {
            BehemothMoon.LOGGER.info("[Behemoon] no rift for {}: it has no monster of its own ({} from elsewhere)", id, tous.size());
            return null;
        }
        int brume = -1, ciel = -1;
        for (Holder<Biome> b : w.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
            brume = b.value().getSpecialEffects().getFogColor();
            ciel = b.value().getSpecialEffects().getSkyColor();
            break;
        }
        boolean nether = w.dimension() == Level.NETHER, end = w.dimension() == Level.END;
        List<ResourceLocation> c = new ArrayList<>();
        for (ResourceLocation t : s.getLootData().getKeys(LootDataType.TABLE)) {
            String p = t.getPath();
            // (what a mod itself calls a chest's table, wherever it keeps it: never what a boss guards)
            if (t.getNamespace().equals(id.getNamespace()) && !PAS_UN_COFFRE.matcher(p).find() && (nether || end || !p.contains("treasure")) && (!nether || p.contains("nether") || p.contains("bastion")) && (!end || p.contains("end_city"))
                    && s.getLootData().getLootTable(t).getParamSet() == LootContextParamSets.CHEST) {
                c.add(t);
            }
        }
        c.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        int[] k = TEINTES.get(id.toString());
        return new Monde(id, m, c, k != null ? k[0] : vive(brume, 0), k != null ? k[1] : vive(ciel, 0.09F));
    }

    /** All the monsters its biomes and the structures built there may bring, whoever added them. */
    private static Map<EntityType<?>, Integer> habitants(MinecraftServer s, ServerLevel w) {
        return HABITANTS.computeIfAbsent(w.dimension().location(), k -> relever(s, w));
    }

    private static Map<EntityType<?>, Integer> relever(MinecraftServer s, ServerLevel w) {
        Map<EntityType<?>, Integer> m = new LinkedHashMap<>();
        var biomes = w.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        for (Holder<Biome> b : biomes) {
            for (MobCategory g : MobCategory.values()) { // (a mod may have its own families of monsters, as the Aether does)
                if (!g.isFriendly()) {
                    b.value().getMobSettings().getMobs(g).unwrap().forEach(x -> compter(m, x.type, x.getWeight().asInt()));
                }
            }
        }
        for (var st : s.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)) {
            if (st.spawnOverrides().isEmpty() || st.biomes().stream().noneMatch(biomes::contains)) {
                continue;
            }
            st.spawnOverrides().forEach((g, o) -> {
                if (!g.isFriendly()) {
                    o.spawns().unwrap().forEach(x -> compter(m, x.type, x.getWeight().asInt()));
                }
            });
        }
        return m;
    }

    private static void compter(Map<EntityType<?>, Integer> m, EntityType<?> t, int poids) {
        if (convient(t)) {
            m.merge(t, Math.max(1, poids), Math::max);
        }
    }

    private static boolean convient(EntityType<?> t) {
        var p = SpawnPlacements.getPlacementType(t);
        return !t.is(Tags.EntityTypes.BOSSES) && !t.is(SANS) && !t.getCategory().isFriendly() && t.getWidth() <= 3 && t.getHeight() <= 4.5F && p != SpawnPlacements.Type.IN_WATER && p != SpawnPlacements.Type.IN_LAVA
                && t != EntityType.CREEPER;
    }

    /** The first of each kind takes one light blow as it comes out: if nothing happens, none of its kind will come. */
    static boolean touchable(net.minecraft.world.entity.Mob m) {
        if (ESSAYES.add(m.getType())) {
            float v = m.getHealth();
            m.hurt(m.damageSources().generic(), 2);
            if (m.isAlive() && m.getHealth() >= v) {
                INTOUCHABLES.add(m.getType());
                BehemothMoon.LOGGER.info("[Behemoon] rifts: {} cannot be hurt, it stays in its world", EntityType.getKey(m.getType()));
            } else {
                m.setHealth(m.getMaxHealth());
                m.invulnerableTime = 0;
            }
        }
        if (INTOUCHABLES.contains(m.getType())) {
            m.discard();
            return false;
        }
        return true;
    }

    private static int vive(int c, float tour) {
        float[] h = Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null);
        return Color.HSBtoRGB(h[0] + tour, Math.max(0.55F, h[1]), 1) & 0xFFFFFF;
    }

    @Nullable
    public static Monde monde(MinecraftServer s, String id) {
        return mondes(s).stream().filter(m -> m.id.toString().equals(id)).findFirst().orElse(null);
    }

    /** Its name: ours when we know it, else its own, tidied. */
    public static MutableComponent nom(ResourceLocation id) {
        StringBuilder b = new StringBuilder();
        for (String w : id.getPath().replace("the_", "").split("[_/]")) {
            if (!w.isEmpty()) {
                b.append(b.isEmpty() ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return Component.translatableWithFallback("behemothmoon.faille.monde." + id.getNamespace() + "." + id.getPath(), b.toString());
    }

    // ------------------------------------------------------------------ how they open

    static boolean val(Level l, BlockPos p) {
        return l.getBiome(p).is(BehemothMoon.id("selenian_vale"));
    }

    static boolean place(ServerLevel w, BlockPos p) {
        if (!w.getBlockState(p.below()).isFaceSturdy(w, p.below(), Direction.UP) || val(w, p)) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (!w.getBlockState(p.above(i)).getCollisionShape(w, p.above(i)).isEmpty() || !w.getFluidState(p.above(i)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static Faille ouvrir(ServerLevel w, Vec3 at, Monde m) {
        Faille f = new Faille(Fusions.FAILLE.get(), w);
        f.moveTo(at.x, at.y, at.z, 0, 0);
        f.monde(m);
        w.addFreshEntity(f);
        OUVERTES.add(f);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.6F, 1.5F);
        return f;
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel w && w.dimension() == Behemoon.LEVEL && w.getGameTime() % 20 == 0) {
            OUVERTES.removeIf(f -> !f.veiller());
        }
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel w) || w.dimension() != Behemoon.LEVEL || w.getGameTime() % 200 != 0 || w.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        int minutes = BMConfig.getI(BMConfig.RIFT_MINUTES);
        if (minutes <= 0) {
            return;
        }
        for (ServerPlayer p : w.players()) {
            long now = w.getGameTime();
            long avant = DERNIERE.computeIfAbsent(p.getUUID(), k -> now); // (never at once on arriving)
            // (a third of the time surely quiet; then one chance each ten seconds)
            if (p.isSpectator() || now - avant < minutes * 400L || w.random.nextInt(Math.max(1, minutes * 4)) != 0 || !w.canSeeSky(p.blockPosition()) || val(w, p.blockPosition())) {
                continue;
            }
            naturelle(p);
        }
    }

    /** One opens within sight of him, if there is room. */
    @Nullable
    public static Faille naturelle(ServerPlayer p) {
        ServerLevel w = p.serverLevel();
        List<Monde> l = mondes(w.getServer());
        if (l.isEmpty() || !w.getEntitiesOfClass(Faille.class, p.getBoundingBox().inflate(200)).isEmpty()) {
            return null;
        }
        for (int i = 0; i < 24; i++) {
            double a = w.random.nextDouble() * Math.PI * 2, d = 24 + w.random.nextDouble() * 20;
            BlockPos q = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p.getX() + Math.cos(a) * d, 0, p.getZ() + Math.sin(a) * d));
            if (Math.abs(q.getY() - p.getY()) > 14 || !place(w, q)) {
                continue;
            }
            Monde m = l.get(w.random.nextInt(l.size()));
            DERNIERE.put(p.getUUID(), w.getGameTime());
            Faille f = ouvrir(w, Vec3.atBottomCenterOf(q), m);
            for (ServerPlayer o : w.players()) {
                if (o.distanceTo(f) < 96) {
                    DERNIERE.put(o.getUUID(), w.getGameTime());
                    o.sendSystemMessage(Component.translatable("behemothmoon.faille.ouverte", nom(m.id).withStyle(x -> x.withColor(m.clair)), Math.round(o.distanceTo(f))).withStyle(ChatFormatting.GRAY));
                }
            }
            return f;
        }
        return null;
    }

    /** Those who came out of a rift do not outlive it: not even a server's sleep. */
    @SubscribeEvent
    public static void retour(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.loadedFromDisk() && e.getEntity().getTags().contains(MARQUE)) {
            e.setCanceled(true);
        }
    }

    /** A piglin that rots here, a creature another mod turns into something else: still of the rift. */
    @SubscribeEvent
    public static void change(net.minecraftforge.event.entity.living.LivingConversionEvent.Post e) {
        if (e.getEntity().getTags().contains(MARQUE) && e.getEntity().level() instanceof ServerLevel w) {
            w.getEntitiesOfClass(Faille.class, e.getEntity().getBoundingBox().inflate(80)).stream().findFirst().ifPresent(f -> f.compter(e.getOutcome()));
        }
    }

    @SubscribeEvent
    public static void fin(ServerStoppedEvent e) {
        mondes = null;
        DERNIERE.clear();
        OUVERTES.clear();
    }

    /** The worlds whose rift he has closed. */
    static int fermee(ServerPlayer p, ResourceLocation id) {
        var t = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag l = t.getList("BehemoonFailles", Tag.TAG_STRING);
        if (l.stream().noneMatch(x -> x.getAsString().equals(id.toString()))) {
            l.add(StringTag.valueOf(id.toString()));
        }
        t.put("BehemoonFailles", l);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, t);
        return l.size();
    }

    // ------------------------------------------------------------------ the key

    public static final class Cle extends Item {
        Cle() {
            super(new Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC));
        }

        @Nullable
        private static ResourceLocation choisi(ItemStack s) {
            return s.hasTag() && s.getTag().contains("Monde") ? ResourceLocation.tryParse(s.getTag().getString("Monde")) : null;
        }

        /** In the air: another world. */
        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            ItemStack s = p.getItemInHand(h);
            if (l instanceof ServerLevel w) {
                List<Monde> m = mondes(w.getServer());
                if (!m.isEmpty()) {
                    ResourceLocation id = choisi(s);
                    int i = -1;
                    for (int k = 0; k < m.size(); k++) {
                        i = m.get(k).id.equals(id) ? k : i;
                    }
                    Monde n = m.get((i + 1) % m.size());
                    s.getOrCreateTag().putString("Monde", n.id.toString());
                    p.displayClientMessage(Component.translatable("behemothmoon.faille.cle.choisi", nom(n.id).withStyle(x -> x.withColor(n.clair))), true);
                    w.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8F + 0.1F * i);
                }
            }
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }

        /** On the ground: its rift. */
        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel w) || !(c.getPlayer() instanceof ServerPlayer p)) {
                return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
            }
            BlockPos q = c.getClickedPos().relative(c.getClickedFace());
            String non = w.dimension() != Behemoon.LEVEL ? "ici" : val(w, q) ? "val" : w.getDifficulty() == Difficulty.PEACEFUL ? "paisible" : !place(w, q) ? "place"
                    : !w.getEntitiesOfClass(Faille.class, new AABB(q).inflate(64)).isEmpty() ? "deja" : null;
            if (non != null) {
                p.displayClientMessage(Component.translatable("behemothmoon.faille.non." + non).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            List<Monde> l = mondes(w.getServer());
            ResourceLocation id = choisi(c.getItemInHand());
            Monde m = id == null ? null : monde(w.getServer(), id.toString());
            if (m == null) {
                if (l.isEmpty()) {
                    return InteractionResult.FAIL;
                }
                m = l.get(w.random.nextInt(l.size()));
            }
            ouvrir(w, Vec3.atBottomCenterOf(q), m);
            if (!p.getAbilities().instabuild) {
                c.getItemInHand().shrink(1);
            }
            return InteractionResult.CONSUME;
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
            ResourceLocation id = choisi(s);
            t.add(Component.translatable("behemothmoon.faille.cle.monde", id == null ? Component.translatable("behemothmoon.faille.cle.hasard") : nom(id)).withStyle(ChatFormatting.LIGHT_PURPLE));
            t.add(Component.translatable("behemothmoon.faille.cle.a").withStyle(ChatFormatting.GRAY));
            t.add(Component.translatable("behemothmoon.faille.cle.b").withStyle(ChatFormatting.GRAY));
        }
    }

    static int couleurBarre(int c) {
        float[] h = Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null);
        return Mth.floor(h[0] * 360);
    }
}
