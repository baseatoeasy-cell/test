package dev.behemothmoon.croissant;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.36.0 - the Crescent's six stations (ChatGPT's models): the three posts of its trades (map table, stopover pot,
 * sailmaker's table), the fish line the stewardess hangs her catch on, the winch the sailmaker hauls with, and the bundle
 * table where a player helps them pack: the masters around it become Grand Masters.
 */
public final class EscalePostes {

    /**
     * A station: its model's name, how many cells wide, its outline (a cell facing south, in sixteenths) and where the
     * middle of the resident's place is from the middle of the block or pair, along the model's own +X.
     */
    public record Fiche(String id, int large, double haut, double z0, double z1, double glisse) {
        /** Where he stands to work there, his back to the block's front. */
        public Vec3 place(BlockPos pos, Direction face, double recul) {
            Direction d = face.getCounterClockWise();
            double half = (large - 1) / 2.0;
            // (+X of the model is the resident's left hand, the block's clockwise side)
            return new Vec3(pos.getX() + 0.5 + d.getStepX() * (half - glisse) + face.getStepX() * recul, pos.getY(), pos.getZ() + 0.5 + d.getStepZ() * (half - glisse) + face.getStepZ() * recul);
        }
    }

    public static final Map<String, Fiche> FICHES = new LinkedHashMap<>();
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    private static final Map<String, RegistryObject<Block>> TOUS = new LinkedHashMap<>();

    static {
        poste(new Fiche("table_des_cartes", 2, 14.5, 2, 14, 0));
        poste(new Fiche("marmite_des_escales", 1, 14.5, 3, 13, 0));
        poste(new Fiche("table_du_voilier", 2, 14.5, 2, 14, 0));
        poste(new Fiche("etendoir_du_croissant", 2, 24, 6, 10, 0.51));
        poste(new Fiche("treuil_du_croissant", 1, 20, 5, 11, 0.08));
        poste(new Fiche("table_des_ballots", 2, 14.5, 2, 14, 0));
    }

    public static final RegistryObject<BlockEntityType<Etat>> ETAT = ENTITES.register("poste_du_croissant",
            () -> BlockEntityType.Builder.of(Etat::new, TOUS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    private EscalePostes() {
    }

    private static void poste(Fiche f) {
        FICHES.put(f.id, f);
        RegistryObject<Block> b = BLOCS.register(f.id, () -> f.large > 1 ? new Large(f) : new Simple(f));
        TOUS.put(f.id, b);
        OBJETS.register(f.id, () -> new Objet(b.get(), f));
    }

    /**
     * v2.37.0 (Alexandre: Easy Villagers' trader block did not show their stations) - a mod that draws one of these blocks away from the
     * world (a villager's trader block, a cart) asks its item to draw it: it is drawn from the same model, both cells of a pair
     * centred on the place of one.
     */
    static final class Objet extends BlockItem {
        final Fiche fiche;

        Objet(Block b, Fiche f) {
            super(b, new Item.Properties());
            fiche = f;
        }

        @Override
        public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> c) {
            c.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
                @Override
                public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return EscaleVue.seul();
                }
            });
        }
    }

    static void register(IEventBus bus) {
        BLOCS.register(bus);
        OBJETS.register(bus);
        ENTITES.register(bus);
    }

    public static List<Item> objets() {
        return OBJETS.getEntries().stream().map(RegistryObject::get).toList();
    }

    public static Block bloc(String id) {
        return TOUS.get(id).get();
    }

    /** The states of a post that count as the job site (its first cell). */
    static List<BlockState> etats(String id) {
        List<BlockState> out = new ArrayList<>();
        for (BlockState s : bloc(id).getStateDefinition().getPossibleStates()) {
            if (premier(s)) {
                out.add(s);
            }
        }
        return out;
    }

    static boolean premier(BlockState s) {
        return !s.hasProperty(ArchitectureCroissant.P2) || s.getValue(ArchitectureCroissant.P2) == 0;
    }

    /** The nearest station of this kind around a place (its first cell), or null. */
    static BlockPos pres(Level level, BlockPos o, String id, int r) {
        Block b = bloc(id);
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-r, -3, -r), o.offset(r, 3, r))) {
            if ((best == null || p.distSqr(o) < best.distSqr(o)) && level.isLoaded(p)) {
                BlockState s = level.getBlockState(p);
                if (s.is(b) && premier(s)) {
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    private static EnumMap<Direction, VoxelShape> formes(Fiche f) {
        EnumMap<Direction, VoxelShape> m = new EnumMap<>(Direction.class);
        double x0 = f.large > 1 ? 0 : 1, x1 = f.large > 1 ? 16 : 15;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            m.put(d, ArchitectureCroissant.boite(d, x0, 0, f.z0, x1, f.haut, f.z1));
        }
        return m;
    }

    private static final class Simple extends ArchitectureCroissant.Oriente implements EntityBlock {
        private final Fiche fiche;
        private final EnumMap<Direction, VoxelShape> f;

        Simple(Fiche f) {
            super("table", ArchitectureCroissant.materiau("wood", f.id.startsWith("marmite") ? 7 : 0, false, false));
            fiche = f;
            this.f = formes(f);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos a, CollisionContext c) {
            return f.get(s.getValue(FACING));
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
            return new Etat(p, s);
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
            return clic(fiche, l, p, who, hand);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (fiche.id.startsWith("marmite") && r.nextInt(3) == 0) {
                l.addParticle(r.nextInt(4) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.POOF, p.getX() + 0.3 + r.nextDouble() * 0.4, p.getY() + 0.95, p.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.03, 0);
            }
        }
    }

    private static final class Large extends ArchitectureCroissant.Ensemble implements EntityBlock {
        private final Fiche fiche;
        private final EnumMap<Direction, VoxelShape> f;

        Large(Fiche f) {
            super(2, "table", ArchitectureCroissant.materiau("wood", 0, false, true));
            fiche = f;
            this.f = formes(f);
        }

        @Override
        IntegerProperty partie() {
            return ArchitectureCroissant.P2;
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos a, CollisionContext c) {
            return f.get(s.getValue(FACING));
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return premier(s) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.INVISIBLE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
            return premier(s) ? new Etat(p, s) : null;
        }

        @Override
        public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
            return clic(fiche, l, origine(p, s), who, hand);
        }
    }

    // ------------------------------------------------------------------ what a player does there

    private static InteractionResult clic(Fiche f, Level l, BlockPos p, Player who, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || who.isSecondaryUseActive() || who.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (!(l instanceof ServerLevel level) || !(who instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        for (Escales.Metier m : Escales.Metier.values()) {
            if (m.poste.equals(f.id)) {
                boolean free = level.getPoiManager().getFreeTickets(p) > 0;
                sp.displayClientMessage(Component.translatable(free ? "behemothmoon.val.poste.libre" : "behemothmoon.val.poste.tenu",
                        Component.translatable("entity.minecraft.villager.behemothmoon." + m.id())).withStyle(free ? ChatFormatting.GRAY : ChatFormatting.GREEN), true);
                return InteractionResult.CONSUME;
            }
        }
        switch (f.id) {
            case "etendoir_du_croissant" -> {
                if (level.getBlockEntity(p) instanceof Etat e && e.poissons > 0) {
                    ItemStack s = new ItemStack(ForgeRegistries.ITEMS.getValue(BehemothMoon.id("poisson_seche")), e.poissons);
                    e.poissons(0);
                    level.playSound(null, p, Escales.son("cordage"), SoundSource.BLOCKS, 0.6F, 1.1F);
                    if (!sp.getInventory().add(s)) {
                        sp.drop(s, false);
                    }
                } else {
                    sp.displayClientMessage(Component.translatable("behemothmoon.croissant.etendoir.vide").withStyle(ChatFormatting.GRAY), true);
                }
            }
            case "table_des_ballots" -> sangler(level, p, sp);
            default -> sp.displayClientMessage(Component.translatable("behemothmoon.croissant.treuil").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.CONSUME;
    }

    /** A bundle strapped with them, once a departure (two days) for each player: every Master around becomes a Grand Master. */
    private static void sangler(ServerLevel level, BlockPos p, ServerPlayer who) {
        CompoundTag data = EscaleServices.donnees(who);
        long halte = EscaleServices.halte(level);
        List<Villager> masters = level.getEntitiesOfClass(Villager.class, new AABB(p).inflate(24, 8, 24),
                v -> Escales.metier(v) != null && Escales.variante(v) > 0 && v.getVillagerData().getLevel() >= 5 && !Escales.grand(v));
        String no = data.getLong("Ballot") == halte + 1 ? "deja" : masters.isEmpty() ? "personne"
                : who.getAbilities().instabuild || who.getInventory().contains(new ItemStack(EscaleObjets.TOILE.get())) && who.getInventory().contains(new ItemStack(EscaleObjets.CORDAGE.get())) ? null : "manque";
        if (no != null) {
            level.playSound(null, p, Escales.son("refus"), SoundSource.BLOCKS, 0.6F, 1);
            who.displayClientMessage(Component.translatable("behemothmoon.croissant.ballot." + no, EscaleServices.attente(level)).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (!who.getAbilities().instabuild) {
            who.getInventory().clearOrCountMatchingItems(s -> s.is(EscaleObjets.TOILE.get()), 1, who.inventoryMenu.getCraftSlots());
            who.getInventory().clearOrCountMatchingItems(s -> s.is(EscaleObjets.CORDAGE.get()), 1, who.inventoryMenu.getCraftSlots());
        }
        data.putLong("Ballot", halte + 1);
        level.playSound(null, p, Escales.son("cordage"), SoundSource.BLOCKS, 0.9F, 1);
        level.playSound(null, p, Escales.son("bois"), SoundSource.BLOCKS, 0.8F, 0.9F);
        level.sendParticles(ParticleTypes.WAX_ON, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 14, 0.6, 0.2, 0.4, 0.05);
        MutableComponent names = Component.empty();
        for (Villager v : masters) {
            v.getPersistentData().putBoolean("CroissantGrand", true);
            names.append(names.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("entity.minecraft.villager.behemothmoon." + Escales.metier(v).id()));
            level.sendParticles(ParticleTypes.END_ROD, v.getX(), v.getY() + 1.4, v.getZ(), 24, 0.4, 0.7, 0.4, 0.04);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.4, v.getZ(), 10, 0.4, 0.6, 0.4, 0);
            EscaleGestes.saluer(v, who);
        }
        level.playSound(null, p, net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.3F);
        who.giveExperiencePoints(60);
        who.sendSystemMessage(Component.translatable("behemothmoon.croissant.ballot.promus", names.withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.LIGHT_PURPLE));
        dev.behemothmoon.advancement.ModTriggers.award(who, "grand_maitre");
    }

    // ------------------------------------------------------------------ the block's own state

    /** Drawn from its GLB (EscaleVue.Postes); the fish line keeps its catch, three at most. */
    public static final class Etat extends BlockEntity {
        private int poissons;

        public Etat(BlockPos p, BlockState s) {
            super(ETAT.get(), p, s);
        }

        public int poissons() {
            return poissons;
        }

        void poissons(int n) {
            poissons = Math.max(0, Math.min(3, n));
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 2);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag t) {
            super.saveAdditional(t);
            t.putInt("Poissons", poissons);
        }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            poissons = t.getInt("Poissons");
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(getBlockPos()).inflate(1.5, 1, 1.5);
        }
    }
}
