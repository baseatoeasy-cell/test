package dev.behemothmoon.ronde;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * v2.41.0 - the round stones, one for the Legion, one for the Val (Alexandre, 27/12: "une pierre, decorative en survie, mais qui sert qu'en creatif
 * pour moi ... que je puisse la comprendre facilement, pour ajouter des mobs a cette sorte de surveillance"). For whoever is in creative: a click
 * opens a menu - how many of each soldier, and what they do: stand guard before the stone, roam around it, or walk a round (he walks the way once,
 * the stone remembers it). For everyone else: a carved stone, that nothing breaks. Its orders are kept in the building when it is saved as a
 * structure (turned or mirrored), and its soldiers come when someone draws near.
 */
public final class PierreDeRonde extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The building was laid down mirrored: the way it keeps is read from the other side. */
    public static final BooleanProperty MIROIR = BooleanProperty.create("miroir");

    public static final int LEGION = 0, VAL = 1;
    public static final String[][] TROUPES = {
            {"legionnaire_de_ligne", "briseur_ecarlate", "aiguilleur_de_sang", "graveur_des_sceaux", "vigie_des_cretes", "cavalier_de_bronze", "molosse_de_garde_de_korvath", "tusker", "titan_de_korvath"},
            {"garde_lancier", "garde_rempart", "garde_archer", "garde_soigneuse", "garde_prismiste", "garde_eclaireuse", "garde_cavalier", "gardien_espadon", "gardien_gantelets"}};
    /** At most this many of one kind. */
    public static final int MAX = 9;

    public final int camp;
    /** v2.50.0 - the post of a single soldier in a building of the world: unseen, walked through, set where he stands (lieux/Pose). */
    public final boolean cache;

    public PierreDeRonde(int camp) {
        this(camp, false);
    }

    public PierreDeRonde(int camp, boolean cache) {
        super(cache ? BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable().replaceable().air().pushReaction(PushReaction.DESTROY)
                : BlockBehaviour.Properties.of().mapColor(camp == LEGION ? MapColor.COLOR_RED : MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).noLootTable()
                .sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_TILES).pushReaction(PushReaction.BLOCK).lightLevel(s -> 5));
        this.camp = camp;
        this.cache = cache;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MIROIR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, MIROIR);
    }

    /** Its arrow goes where the one who sets it is looking. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection());
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState s, Mirror m) {
        return m == Mirror.NONE ? s : s.setValue(FACING, m.mirror(s.getValue(FACING))).cycle(MIROIR);
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return cache ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
        return cache ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getShape(s, l, p, c);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
        return cache || super.propagatesSkylightDown(s, l, p);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new Entite(p, s);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : createTickerHelper(t, ModBlocks.RONDE.get(), Entite::tick);
    }

    @Override
    public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        if (cache || !player.isCreative()) {
            return InteractionResult.PASS; // (in survival it is a stone)
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof Entite e) {
            if (!Traces.finir(sp, p)) {
                RondeReseau.ouvrir(sp, e);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    /** Taken away (in creative: nothing else can): its soldiers go with it. */
    @Override
    public void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moving) {
        if (!s.is(now.getBlock()) && l instanceof ServerLevel w && l.getBlockEntity(p) instanceof Entite e) {
            e.renvoyer(w);
        }
        super.onRemove(s, l, p, now, moving);
    }

    // ------------------------------------------------------------------ what is asked of them

    /** The orders, as the soldiers read them: places in the world. */
    public record Consigne(BlockPos pierre, Direction vers, int mode, int rayon, boolean colonne, List<BlockPos> chemin, boolean boucle) {
        /** Standing guard: a line before the stone, the first in the middle. */
        public Vec3 poste(int rang, double ecart) {
            int k = rang % 5, l = rang / 5, c = k == 0 ? 0 : k % 2 == 1 ? (k + 1) / 2 : -k / 2;
            Vec3 f = Vec3.atLowerCornerOf(vers.getNormal()), r = Vec3.atLowerCornerOf(vers.getClockWise().getNormal());
            return Vec3.atBottomCenterOf(pierre.above()).add(f.scale(1 + Math.max(0, ecart - 1.6) / 2 + l * ecart)).add(r.scale(c * ecart));
        }
    }

    public static final int GARDE = 0, RODE = 1, RONDE = 2;
    public static final int[] RAYONS = {6, 12, 20, 32}, RELEVES = {0, 1, 3, 7};

    // ------------------------------------------------------------------ the stone's memory

    static final class Soldat {
        final UUID id;
        final int type;
        int absent;

        Soldat(UUID id, int type) {
            this.id = id;
            this.type = type;
        }
    }

    record Mort(int type, long retour) {
    }

    public static final class Entite extends BlockEntity {
        /** Those loaded in the server's worlds: to show their ways to whoever holds a stone. */
        static final Set<Entite> LA = Collections.newSetFromMap(new WeakHashMap<>());

        final int[] nombre = new int[MAX];
        int mode = GARDE, rayon = 1, releve = 3;
        boolean colonne = true;
        /** v2.50.0 - a mage's post in a tower. */
        boolean guet;
        /** The way, seen from the stone: ahead of its arrow, up, to its right. */
        final List<BlockPos> points = new ArrayList<>();

        // what is happening here and now: forgotten when the stone is copied elsewhere with a building
        private long origine = Long.MIN_VALUE;
        final List<Soldat> soldats = new ArrayList<>();
        final List<Mort> morts = new ArrayList<>();
        private boolean venue;
        /** The kind that found no room to stand, or -1; the kind that is stuck on the way, and where. */
        int sansPlace = -1, coince = -1, coinceOu;
        private Consigne consigne;
        /** The column's step on the way, and its direction. */
        int pas = -1, sens = 1;
        /** At the end of a way that does not close, the column turns about: the last one leads back (nobody has to walk through the others). */
        boolean retourne;
        long halte;

        public Entite(BlockPos p, BlockState s) {
            super(ModBlocks.RONDE.get(), p, s);
        }

        /** Written with a building of the world: this soldier, and what he does there. */
        public void ordonner(String soldat, int quoi, int rayon, boolean haut) {
            int i = java.util.Arrays.asList(TROUPES[camp()]).indexOf(soldat);
            if (i >= 0) {
                nombre[i] = 1;
                mode = quoi;
                this.rayon = rayon;
                guet = haut && quoi == GARDE && (soldat.equals("aiguilleur_de_sang") || soldat.equals("graveur_des_sceaux"));
                releve = 2;
                change();
            }
        }

        boolean cache() {
            return getBlockState().getBlock() instanceof PierreDeRonde b && b.cache;
        }

        /** Where one stands on the stone; the unseen post is where he stands. */
        private BlockPos dessus() {
            return cache() ? worldPosition : worldPosition.above();
        }

        int camp() {
            return getBlockState().getBlock() instanceof PierreDeRonde b ? b.camp : LEGION;
        }

        int total() {
            int n = 0;
            for (int i : nombre) {
                n += i;
            }
            return n;
        }

        static EntityType<?> type(int camp, int i) {
            return ModCreatures.TYPES.get(TROUPES[camp][i]).get();
        }

        // -------------------------------------------------- from the stone to the world and back

        private Vec3 devant() {
            return Vec3.atLowerCornerOf(getBlockState().getValue(FACING).getNormal());
        }

        private Vec3 droite() {
            return Vec3.atLowerCornerOf(getBlockState().getValue(FACING).getClockWise().getNormal()).scale(getBlockState().getValue(MIROIR) ? -1 : 1);
        }

        BlockPos monde(BlockPos q) {
            Vec3 v = devant().scale(q.getX()).add(droite().scale(q.getZ()));
            return worldPosition.offset((int) Math.round(v.x), q.getY(), (int) Math.round(v.z));
        }

        BlockPos ici(BlockPos q) {
            Vec3 v = Vec3.atLowerCornerOf(q.subtract(worldPosition));
            return new BlockPos((int) Math.round(v.dot(devant())), q.getY() - worldPosition.getY(), (int) Math.round(v.dot(droite())));
        }

        public Consigne consigne() {
            if (consigne == null) {
                List<BlockPos> l = new ArrayList<>();
                for (BlockPos q : points) {
                    l.add(monde(q));
                }
                // a loop when he came back to where he started; the few steps from the stone to the round itself are left out of it
                boolean boucle = false;
                for (int i = 0; i < 4 && i + 4 <= l.size() && !boucle; i++) {
                    if (l.get(i).distSqr(l.get(l.size() - 1)) <= 6.5 * 6.5) {
                        boucle = true;
                        l = l.subList(i, l.size());
                    }
                }
                // (a round that has not been traced yet: they roam around the stone meanwhile)
                int m = mode == RONDE && l.size() < 2 ? RODE : mode;
                BlockPos de = !cache() ? worldPosition : m == GARDE ? worldPosition.below().relative(getBlockState().getValue(FACING).getOpposite()) : worldPosition.below();
                consigne = new Consigne(de, getBlockState().getValue(FACING), m, RAYONS[Mth.clamp(rayon, 0, 3)], colonne, List.copyOf(l), boucle);
            }
            return consigne;
        }

        void change() {
            consigne = null;
            pas = -1;
            sens = 1;
            coince = -1;
            setChanged();
        }

        // -------------------------------------------------- its watch

        static void tick(Level l, BlockPos p, BlockState s, Entite e) {
            if (l instanceof ServerLevel w && Math.floorMod(w.getGameTime() + p.asLong(), 20L) == 0) {
                e.veiller(w);
            }
        }

        /** Copied with a building, it starts afresh where it is. */
        private void recommencer() {
            if (origine != worldPosition.asLong()) {
                origine = worldPosition.asLong();
                soldats.clear();
                morts.clear();
                venue = false;
                change();
            }
        }

        private boolean quelquUn(ServerLevel w) {
            for (ServerPlayer p : w.players()) {
                if (p.isSpectator()) {
                    continue;
                }
                if (p.distanceToSqr(Vec3.atCenterOf(worldPosition)) < 64 * 64) {
                    return true;
                }
                if (mode == RONDE) {
                    for (BlockPos q : consigne().chemin()) {
                        if (p.distanceToSqr(Vec3.atCenterOf(q)) < 56 * 56) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        private int compte(int type) {
            int n = 0;
            for (Soldat s : soldats) {
                n += s.type == type ? 1 : 0;
            }
            return n;
        }

        private int deuil(int type) {
            int n = 0;
            for (Mort m : morts) {
                n += m.type == type ? 1 : 0;
            }
            return n;
        }

        void veiller(ServerLevel w) {
            recommencer();
            if (total() == 0 && soldats.isEmpty() || !quelquUn(w)) {
                return;
            }
            long now = w.getGameTime();
            boolean neuf = morts.removeIf(m -> now >= m.retour);
            for (int i = soldats.size() - 1; i >= 0; i--) {
                Soldat s = soldats.get(i);
                if (w.getEntity(s.id) instanceof BehemoonCreature c && c.isAlive()) {
                    s.absent = 0;
                } else if (++s.absent > 180) { // (three minutes near the stone without a sign of him: another takes his place)
                    soldats.remove(i);
                    neuf = true;
                }
            }
            int camp = camp();
            boolean complet = true;
            sansPlace = -1;
            for (int t = 0; t < MAX; t++) {
                for (int trop = compte(t) + deuil(t) - nombre[t]; trop > 0; trop--) {
                    if (!oublier(t)) {
                        renvoyer(w, t);
                    }
                    neuf = true;
                }
                for (int manque = nombre[t] - compte(t) - deuil(t); manque > 0; manque--) {
                    int r = appeler(w, camp, t);
                    neuf |= r > 0;
                    complet &= r > 0;
                    if (r <= 0) {
                        sansPlace = r < 0 ? t : sansPlace;
                        break;
                    }
                }
            }
            if (complet && !venue && total() > 0) {
                venue = true;
                neuf = true;
            }
            ranger(w);
            if (neuf) {
                setChanged();
            }
        }

        /** Everyone knows his rank and the orders. */
        private void ranger(ServerLevel w) {
            soldats.sort(java.util.Comparator.comparingInt(s -> s.type));
            double large = 0;
            for (int t = 0; t < MAX; t++) {
                large = nombre[t] > 0 ? Math.max(large, type(camp(), t).getWidth()) : large;
            }
            for (int i = 0; i < soldats.size(); i++) {
                if (w.getEntity(soldats.get(i).id) instanceof BehemoonCreature c) {
                    c.rang = i;
                    c.effectif = soldats.size();
                    c.ecart = Math.max(1.6, large + 0.7);
                    c.consigne = consigne();
                    c.guet = guet;
                }
            }
        }

        private boolean oublier(int t) {
            for (int i = 0; i < morts.size(); i++) {
                if (morts.get(i).type == t) {
                    morts.remove(i);
                    return true;
                }
            }
            return false;
        }

        private void renvoyer(ServerLevel w, int t) {
            for (int i = soldats.size() - 1; i >= 0; i--) {
                if (soldats.get(i).type == t) {
                    Soldat s = soldats.remove(i);
                    partir(w, s.id);
                    return;
                }
            }
        }

        private static void partir(ServerLevel w, UUID id) {
            if (w.getEntity(id) instanceof BehemoonCreature c) {
                c.pierre = null;
                w.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, c.getX(), c.getY() + c.getBbHeight() / 2, c.getZ(), 12, c.getBbWidth() / 3, c.getBbHeight() / 3, c.getBbWidth() / 3, 0.02);
                c.discard();
            }
        }

        /** All of them sent away (the stone is removed). */
        void renvoyer(ServerLevel w) {
            List<Soldat> l = List.copyOf(soldats);
            soldats.clear();
            l.forEach(s -> partir(w, s.id));
        }

        /** One more soldier: 1 he is here, 0 not now (someone would see him appear), -1 there is no room for him. */
        private int appeler(ServerLevel w, int camp, int t) {
            EntityType<?> type = type(camp, t);
            Consigne c = consigne();
            int k = soldats.size(), n = Math.max(1, total());
            Vec3 want = switch (c.mode()) {
                case RONDE -> {
                    int i = c.colonne() ? Mth.clamp(pas, 0, c.chemin().size() - 1) : Mth.clamp(k * c.chemin().size() / n, 0, c.chemin().size() - 1);
                    yield Vec3.atBottomCenterOf(c.chemin().get(i));
                }
                case GARDE -> c.poste(k, Math.max(1.6, type.getWidth() + 0.7));
                default -> {
                    double a = w.random.nextDouble() * Math.PI * 2, d = 2 + w.random.nextDouble() * c.rayon() * 0.6;
                    yield Vec3.atBottomCenterOf(dessus()).add(Math.cos(a) * d, 0, Math.sin(a) * d);
                }
            };
            Vec3 ou = Soldats.place(w, type, want, c.mode() == GARDE ? 4 : 7);
            if (ou == null && c.mode() == RODE) {
                ou = Soldats.place(w, type, Vec3.atBottomCenterOf(dessus()), 7);
            }
            if (ou == null) {
                return -1;
            }
            if (venue) {
                // the relief does not appear before the eyes of those who fight here
                for (ServerPlayer p : w.players()) {
                    if (!p.isCreative() && !p.isSpectator() && p.distanceToSqr(ou) < 24 * 24) {
                        return 0;
                    }
                }
            }
            if (!(type.create(w) instanceof BehemoonCreature m)) {
                return -1;
            }
            float yaw = c.vers().toYRot();
            m.moveTo(ou.x, ou.y, ou.z, yaw, 0);
            m.setYHeadRot(yaw);
            m.yBodyRot = yaw;
            ForgeEventFactory.onFinalizeSpawn(m, w, w.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            m.setPersistenceRequired();
            Soldats.equiper(m);
            m.pierre = worldPosition.immutable();
            m.home = m.blockPosition();
            m.consigne = c;
            soldats.add(new Soldat(m.getUUID(), t));
            if (!w.addFreshEntity(m)) {
                soldats.remove(soldats.size() - 1);
                return -1;
            }
            return 1;
        }

        int rangDe(UUID id) {
            for (int i = 0; i < soldats.size(); i++) {
                if (soldats.get(i).id.equals(id)) {
                    return i;
                }
            }
            return 0;
        }

        int typeDe(UUID id) {
            for (Soldat s : soldats) {
                if (s.id.equals(id)) {
                    return s.type;
                }
            }
            return -1;
        }

        boolean connait(UUID id) {
            for (Soldat s : soldats) {
                if (s.id.equals(id)) {
                    return true;
                }
            }
            return false;
        }

        /** He has fallen: his place stays empty until the relief. */
        void tombe(ServerLevel w, UUID id) {
            for (int i = 0; i < soldats.size(); i++) {
                if (soldats.get(i).id.equals(id)) {
                    int t = soldats.remove(i).type;
                    int j = RELEVES[Mth.clamp(releve, 0, 3)];
                    morts.add(new Mort(t, j == 0 ? Long.MAX_VALUE : w.getGameTime() + j * 24000L));
                    setChanged();
                    return;
                }
            }
        }

        /** Everyone back at once (the menu's button). */
        void releverTout() {
            morts.clear();
            venue = false;
            setChanged();
        }

        /** The one who walks just ahead of this rank in the column, or null: he leads. */
        @Nullable
        BehemoonCreature avant(ServerLevel w, BehemoonCreature m) {
            int cote = retourne ? 1 : -1;
            for (int i = (retourne ? m.rang : Math.min(m.rang, soldats.size())) + cote; i >= 0 && i < soldats.size(); i += cote) {
                if (w.getEntity(soldats.get(i).id) instanceof BehemoonCreature c && c != m && c.isAlive() && c.getTarget() == null && c.distanceToSqr(m) < 40 * 40) {
                    return c;
                }
            }
            return null;
        }

        /** The one just behind, if he is on the way too. */
        @Nullable
        BehemoonCreature apres(ServerLevel w, BehemoonCreature m) {
            int cote = retourne ? -1 : 1;
            for (int i = (retourne ? Math.min(m.rang, soldats.size()) : m.rang) + cote; i >= 0 && i < soldats.size(); i += cote) {
                if (w.getEntity(soldats.get(i).id) instanceof BehemoonCreature c && c != m && c.isAlive() && c.getTarget() == null) {
                    return c;
                }
            }
            return null;
        }

        // -------------------------------------------------- kept

        /** What the one who builds chooses (also what the menu receives). */
        CompoundTag ordres() {
            CompoundTag t = new CompoundTag();
            t.putIntArray("Nombre", nombre.clone());
            t.putInt("Mode", mode);
            t.putInt("Rayon", rayon);
            t.putInt("Releve", releve);
            t.putBoolean("Colonne", colonne);
            ListTag l = new ListTag();
            points.forEach(q -> l.add(net.minecraft.nbt.NbtUtils.writeBlockPos(q)));
            t.put("Chemin", l);
            return t;
        }

        void ordonner(CompoundTag t) {
            int[] n = t.getIntArray("Nombre");
            for (int i = 0; i < MAX; i++) {
                nombre[i] = i < n.length ? Mth.clamp(n[i], 0, MAX) : 0;
            }
            mode = Mth.clamp(t.getInt("Mode"), 0, 2);
            rayon = Mth.clamp(t.getInt("Rayon"), 0, 3);
            releve = Mth.clamp(t.getInt("Releve"), 0, 3);
            colonne = t.getBoolean("Colonne");
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.putBoolean("Guet", guet);
            t.merge(ordres());
            t.putLong("Origine", origine);
            t.putBoolean("Venue", venue);
            ListTag l = new ListTag();
            for (Soldat s : soldats) {
                CompoundTag c = new CompoundTag();
                c.putUUID("Id", s.id);
                c.putInt("Type", s.type);
                l.add(c);
            }
            t.put("Soldats", l);
            ListTag d = new ListTag();
            for (Mort m : morts) {
                CompoundTag c = new CompoundTag();
                c.putInt("Type", m.type);
                c.putLong("Retour", m.retour);
                d.add(c);
            }
            t.put("Morts", d);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            guet = t.getBoolean("Guet");
            ordonner(t);
            points.clear();
            for (Tag q : t.getList("Chemin", Tag.TAG_COMPOUND)) {
                points.add(net.minecraft.nbt.NbtUtils.readBlockPos((CompoundTag) q));
            }
            origine = t.contains("Origine") ? t.getLong("Origine") : Long.MIN_VALUE;
            venue = t.getBoolean("Venue");
            soldats.clear();
            for (Tag q : t.getList("Soldats", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) q;
                int k = c.getInt("Type");
                if (c.hasUUID("Id") && k >= 0 && k < MAX) {
                    soldats.add(new Soldat(c.getUUID("Id"), k));
                }
            }
            morts.clear();
            for (Tag q : t.getList("Morts", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) q;
                morts.add(new Mort(Mth.clamp(c.getInt("Type"), 0, MAX - 1), c.getLong("Retour")));
            }
            consigne = null;
        }

        /** Turned in place (a debug stick, a building laid over itself): the places are read again. */
        @Override
        public void setBlockState(BlockState s) {
            super.setBlockState(s);
            consigne = null;
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && !level.isClientSide) {
                LA.add(this);
            }
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            LA.remove(this);
        }

        /** For the tests. */
        public List<UUID> soldats() {
            return soldats.stream().map(s -> s.id).toList();
        }

        public int attendus() {
            return morts.size();
        }
    }

    // ------------------------------------------------------------------ in the hand

    public static final class Objet extends BlockItem {
        public Objet(Block b, Properties p) {
            super(b, p);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
            for (int i = 1; i <= 3; i++) {
                t.add(Component.translatable("behemothmoon.ronde.objet." + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            }
        }
    }
}
