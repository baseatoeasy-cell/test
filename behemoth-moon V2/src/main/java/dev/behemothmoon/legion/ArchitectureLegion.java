package dev.behemothmoon.legion;

import java.util.*;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** À raccorder une fois au bus MOD du mod Béhémoon. Pas de second @Mod. */
public final class ArchitectureLegion {
    private static final String MOD = "behemothmoon";
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD);
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    private static final Map<String, RegistryObject<Block>> CATALOGUE = new LinkedHashMap<>();
    private ArchitectureLegion() {}

    public static void register(IEventBus bus) {
        BLOCS.register(bus);
        OBJETS.register(bus);
    }

    private static void definir(String id, Supplier<Block> fabrique) {
        definir(id, fabrique, b -> new BlockItem(b, new Item.Properties()));
    }

    private static void definir(String id, Supplier<Block> fabrique, java.util.function.Function<Block, Item> objet) {
        RegistryObject<Block> bloc = BLOCS.register("legion_" + id, fabrique);
        CATALOGUE.put(id, bloc);
        OBJETS.register("legion_" + id, () -> objet.apply(bloc.get()));
    }

    /** v2.51.0 - the shapes of a barrel, of a crate, by the side they look at. */
    private static Map<Direction, VoxelShape> formes(String nom) {
        return dev.behemothmoon.batir.Tissus.partout(d -> volume(nom, d));
    }

    // Distinguer une découpe à la main des faces couvrant la cellule entière.
    private static BlockBehaviour.Properties materiau(String type, int lumiere, boolean plein, boolean module) {
        boolean bois = type.equals("wood");
        boolean drap = type.equals("cloth");
        SoundType son = bois ? SoundType.WOOD : drap ? SoundType.WOOL
            : type.equals("metal") ? SoundType.METAL : type.equals("glass") ? SoundType.GLASS
            : type.equals("light") || type.equals("art") ? SoundType.AMETHYST : SoundType.STONE;
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(drap ? 0.6F : bois ? 2F :
            type.equals("glass") ? 0.5F : 1.8F, drap ? 0.7F : 5F).sound(son);
        if (!plein) p.noOcclusion();
        if (lumiere > 0) p.lightLevel(etat -> lumiere);
        if (module) p.pushReaction(PushReaction.BLOCK);
        return p;
    }

    private static final class Marche extends StairBlock {
        Marche(String base, BlockBehaviour.Properties p) {
            super(() -> CATALOGUE.get(base).get().defaultBlockState(), p);
        }
    }

    static {
        definir("rempart", () -> new Block(materiau("stone",0,true,false)));
        definir("rempart_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("pave", () -> new Block(materiau("stone",0,true,false)));
        definir("pave_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("tuile", () -> new Block(materiau("roof",0,true,false)));
        definir("tuile_dalle", () -> new SlabBlock(materiau("roof",0,false,false)));
        definir("bordage", () -> new Block(materiau("wood",0,true,false)));
        definir("bordage_dalle", () -> new SlabBlock(materiau("wood",0,false,false)));
        definir("frise", () -> new Block(materiau("stone",0,true,false)));
        definir("plaque", () -> new Block(materiau("metal",0,true,false)));
        definir("conduit", () -> new Oriente("plein",materiau("stone",6,true,false)));
        definir("archere", () -> new Oriente("cuirasse",materiau("stone",0,false,false)));
        definir("socle", () -> new Oriente("plein",materiau("stone",0,false,false)));
        definir("pilier", () -> new Oriente("fut",materiau("stone",0,false,false)));
        definir("chapiteau", () -> new Oriente("plein",materiau("stone",0,false,false)));
        definir("console", () -> new Oriente("console",materiau("stone",0,false,false)));
        definir("merlon", () -> new Oriente("plein",materiau("stone",0,false,false)));
        definir("herse", () -> new Herse(materiau("metal",0,false,true)));
        definir("cachot", () -> new Cachot(materiau("metal",0,false,true)));
        definir("treuil", () -> new Signal("treuil","mural",materiau("metal",0,false,true),0));
        definir("gong", () -> new Signal("gong","pot",materiau("metal",10,false,true),10));
        definir("fanal", () -> new Signal("fanal","pot",materiau("metal",15,false,true),15));
        definir("brasero", () -> new Signal("brasero","pot",materiau("metal",14,false,true),14));
        definir("lanterne", () -> new Oriente("lanterne",materiau("light",13,false,false)));
        definir("lanterne_haute", () -> new Oriente("lanterne",materiau("light",13,false,false)));
        definir("tusker", () -> new Oriente("mural",materiau("metal",0,false,false)));
        definir("sentinelle", () -> new DoubleHauteur("statue",materiau("metal",0,false,true)));
        definir("banniere_chef", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("banniere_korvath", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("banniere_ysmera", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("tapis", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("rosace", () -> new Verriere(materiau("glass",5,false,true)));
        definir("arsenal", () -> new DoubleHauteur("banc",materiau("metal",0,false,true)));
        definir("barreaux", () -> new Toile(materiau("metal",0,false,false)));
        definir("anneaux", () -> new Oriente("mural",materiau("metal",0,false,false)));
        definir("paillasse", () -> new Oriente("lit",materiau("wood",0,false,false)));
        definir("gamelle", () -> new Oriente("plateau",materiau("metal",0,false,false)));
        definir("registre", () -> new Signal("registre","livre",materiau("wood",3,false,true),3));
        definir("chaine", () -> new Oriente("corde",materiau("metal",0,false,false).noCollission()));
        definir("tabouret", () -> new Assis("pouf",materiau("wood",0,false,false),8.6/16));
        definir("caisse", () -> new dev.behemothmoon.batir.Rangement.Tourne(materiau("wood",0,true,false),3,formes("plein")));
        definir("carte", () -> new Signal("carte","table",materiau("wood",5,false,true),5));
        definir("codex", () -> new Signal("codex","livre",materiau("art",10,false,true),10));
        definir("sceau", () -> new Disque(materiau("art",7,false,true)));
        definir("autel", () -> new Signal("autel","plein",materiau("art",14,false,true),14));
        definir("prisme", () -> new Oriente("pot",materiau("art",10,false,false)));
        definir("bassin", () -> new Oriente("pot",materiau("art",8,false,false)));
        definir("rayonnage", () -> new Oriente("plein",materiau("wood",0,false,false)));
        definir("fleche", () -> new Oriente("mat",materiau("metal",0,false,false)));
        definir("voile", () -> new Verriere(materiau("cloth",0,false,true)));
        definir("laize", () -> new Oriente("vitre",materiau("cloth",0,false,false)));
        definir("vergue", () -> new Oriente("vergue",materiau("wood",0,false,false)));
        definir("mat", () -> new Oriente("mat",materiau("wood",0,false,false)));
        definir("proue", () -> new Oriente("mural",materiau("metal",0,false,false)));
        definir("hublot", () -> new Oriente("plein",materiau("wood",6,false,false)));
        definir("bastingage", () -> new Toile(materiau("wood",0,false,false)));
        definir("baril", () -> new dev.behemothmoon.batir.Rangement.Tourne(materiau("wood",0,false,false),3,formes("pot")));
        // v2.51.0 : les blocs de ses places fortes (batir/)
        definir("email", () -> new Block(materiau("stone",0,true,false)));
        definir("levee", () -> new dev.behemothmoon.batir.Levee(materiau("metal",0,true,true).strength(4F,1200F).lightLevel(s -> s.getValue(dev.behemothmoon.batir.Levee.LIT) ? 14 : 0),4,12,20));
        definir("rail", () -> new RailBlock(BlockBehaviour.Properties.copy(Blocks.RAIL)));
        definir("wagonnet", () -> new dev.behemothmoon.batir.Wagonnet(materiau("metal",0,false,true),dev.behemothmoon.batir.Tissus.partout(d -> boite(d,1,0,0,15,14,16))), b -> new dev.behemothmoon.batir.Wagonnet.Objet(b, new Item.Properties()));
        definir("poudre", () -> new dev.behemothmoon.batir.Poudre(BlockBehaviour.Properties.of().instabreak().sound(SoundType.WOOD).ignitedByLava().noOcclusion()));
        definir("fil", () -> new dev.behemothmoon.batir.Fil(BlockBehaviour.Properties.of().instabreak().sound(SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
        definir("soie", () -> new dev.behemothmoon.batir.Tissus.Soie(materiau("cloth",0,true,false)));
        definir("pente", () -> new dev.behemothmoon.batir.Tissus.Pente(materiau("cloth",0,false,false)));
        definir("cible", () -> new dev.behemothmoon.batir.Objets.Cible(materiau("cloth",0,false,false)));
        definir("mannequin", () -> new dev.behemothmoon.batir.Mannequin(materiau("wood",0,false,true)));
        definir("longue_vue", () -> new dev.behemothmoon.batir.Objets.LongueVue(materiau("metal",0,false,true)));
        definir("paroi", () -> new dev.behemothmoon.batir.Objets.Paroi(BlockBehaviour.Properties.of().strength(-1F,3600000F).noLootTable().sound(SoundType.SCULK).lightLevel(s -> s.getValue(dev.behemothmoon.batir.Objets.Paroi.VEINE).ordinal() * 3)));
        definir("amarre", () -> new Oriente("pot",materiau("wood",0,false,false)));
        definir("baliste", () -> new Engin(materiau("wood",0,false,true)));
        definir("siege", () -> new Trone(materiau("wood",0,false,true)));
        definir("rempart_escalier", () -> new Marche("rempart",materiau("stone",0,false,false)));
        definir("pave_escalier", () -> new Marche("pave",materiau("stone",0,false,false)));
        definir("tuile_escalier", () -> new Marche("tuile",materiau("roof",0,false,false)));
        definir("bordage_escalier", () -> new Marche("bordage",materiau("wood",0,false,false)));
    }

    private static VoxelShape boite(Direction sens, double x, double y, double z, double X, double Y, double Z) {
        return switch (sens) {
            case NORTH -> Block.box(16-X, y, 16-Z, 16-x, Y, 16-z);
            case WEST  -> Block.box(16-Z, y, x, 16-z, Y, X);
            case EAST  -> Block.box(z, y, 16-X, Z, Y, 16-x);
            default    -> Block.box(x, y, z, X, Y, Z);
        };
    }

    private static VoxelShape volume(String nom, Direction d) {
        return switch(nom) {
            case "fut" -> Block.box(2,0,2,14,16,14);
            case "console" -> Shapes.or(boite(d,0,0,0,16,16,4),boite(d,0,4,4,16,16,8),boite(d,0,8,8,16,16,12),boite(d,0,12,12,16,16,16));
            case "pupitre" -> Block.box(0,0,0,16,9.5,16);
            case "mural" -> boite(d,0,0,0,16,16,13);
            case "lanterne" -> Block.box(3,0,3,13,16,13);
            case "table" -> Block.box(0,0,0,16,13,16);
            case "livre" -> Block.box(1,0,1,15,12,15);
            case "cuirasse" -> Shapes.or(boite(d,0,0,0,6,16,16),boite(d,10,0,0,16,16,16),boite(d,6,0,0,10,3,16),boite(d,6,13,0,10,16,16));
            case "vergue" -> boite(d,0,0,5,16,6.36,11);
            case "garde" -> boite(d,0,0,6,16,15,10);
            case "vitre" -> boite(d,0,0,7,16,16,9);
            case "tapis" -> Block.box(0,0,0,16,1,16);
            case "pot", "vide" -> Block.box(2,0,2,14,16,14);
            case "pouf" -> Block.box(1,0,1,15,7,15);
            case "statue" -> Block.box(1,0,1,15,16,15);
            case "lit" -> boite(d,1,0,0,15,4.5,16);
            case "banc" -> boite(d,0,0,2,16,16,14);
            case "mat" -> Block.box(4.5,0,4.5,11.5,16,11.5);
            case "corde" -> Block.box(6.7,0,6.7,9.3,16,9.3);
            case "toile" -> boite(d,0,0,6,16,16,10);
            case "plateau" -> boite(d,1,0,1,15,5,15);
            case "tissu" -> boite(d,0,0,0,16,16,2);
            default -> Shapes.block();
        };
    }

    private static class Fixe extends Block {
        final VoxelShape forme;
        Fixe(String nom, BlockBehaviour.Properties p) {
            super(p);
            forme = volume(nom, Direction.SOUTH);
        }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos a, CollisionContext c) {
            return forme;
        }
    }

    private static class Oriente extends HorizontalDirectionalBlock {
        final EnumMap<Direction,VoxelShape> formes = new EnumMap<>(Direction.class);
        Oriente(String nom, BlockBehaviour.Properties p) {
            super(p);
            for (Direction d : Direction.Plane.HORIZONTAL) formes.put(d,volume(nom,d));
            registerDefaultState(stateDefinition.any().setValue(FACING,Direction.SOUTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            b.add(FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
        }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos a, CollisionContext c) {
            return formes.get(s.getValue(FACING));
        }
        @Override public BlockState rotate(BlockState s, Rotation r) {
            return s.setValue(FACING,r.rotate(s.getValue(FACING)));
        }
        @Override public BlockState mirror(BlockState s, Mirror m) {
            return rotate(s,m.getRotation(s.getValue(FACING)));
        }
    }

    /** v2.36.0 - the ballista that shoots (legion/Baliste). */
    private static final class Engin extends Oriente implements EntityBlock {
        private static final VoxelShape FORME = Shapes.or(Block.box(0,0,0,16,4,16),Block.box(4,4,4,12,14,12),Block.box(2,14,4,14,23,12));
        Engin(BlockBehaviour.Properties p) {super("pot",p);}
        // (elle vise là où regarde celui qui la pose)
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {return defaultBlockState().setValue(FACING,c.getHorizontalDirection());}
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos a, CollisionContext c) {return FORME;}
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) {return new Baliste.Affut(p,s);}
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            return main==InteractionHand.MAIN_HAND && l.getBlockEntity(p) instanceof Baliste.Affut a ? a.man(joueur) : InteractionResult.PASS;
        }
        @SuppressWarnings("unchecked")
        @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level l, BlockState s, net.minecraft.world.level.block.entity.BlockEntityType<T> t) {
            return l.isClientSide ? null : (w,p,e,b) -> {if (b instanceof Baliste.Affut a && w instanceof ServerLevel n) a.tick(n);};
        }
    }

    // La valeur est relative au pan. Les rotations conservent les raccords.
    // 1 côté face, 2 côté dos, 3 des deux côtés.
    private static final class Toile extends Oriente {
        private static final IntegerProperty RACCORD = IntegerProperty.create("raccord",0,3);
        private final EnumMap<Direction,VoxelShape[]> jonctions = new EnumMap<>(Direction.class);
        Toile(BlockBehaviour.Properties p) {
            super("toile",p);
            registerDefaultState(defaultBlockState().setValue(RACCORD,0));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape pan = formes.get(d);
                VoxelShape devant = boite(d,6,0,10,10,16,16);
                VoxelShape derriere = boite(d,6,0,0,10,16,6);
                jonctions.put(d,new VoxelShape[] {pan,Shapes.or(pan,devant),
                        Shapes.or(pan,derriere),Shapes.or(pan,devant,derriere)});
            }
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RACCORD);
        }
        private static boolean rejoint(BlockState voisin, Direction face) {
            Block autre = voisin.getBlock();
            return (autre instanceof Toile || autre instanceof Porte)
                     && voisin.getValue(FACING).getAxis()!=face.getAxis();
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = super.getStateForPlacement(c);
            Direction d = s.getValue(FACING);
            BlockPos p = c.getClickedPos();
            int a = rejoint(c.getLevel().getBlockState(p.relative(d)),d) ? 1 : 0;
            int b = rejoint(c.getLevel().getBlockState(p.relative(d.getOpposite())),d) ? 2 : 0;
            return s.setValue(RACCORD,a|b);
        }
        @Override public BlockState updateShape(BlockState s, Direction cote, BlockState voisin,
                    LevelAccessor niveau, BlockPos ici, BlockPos voisinPos) {
            Direction d = s.getValue(FACING);
            if (cote.getAxis()!=d.getAxis()) return s;
            int bit = (cote==d) ? 1 : 2;
            int avant = s.getValue(RACCORD);
            int apres = rejoint(voisin,d) ? (avant|bit) : (avant & ~bit);
            return avant==apres ? s : s.setValue(RACCORD,apres);
        }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos a, CollisionContext c) {
            return jonctions.get(s.getValue(FACING))[s.getValue(RACCORD)];
        }
    }

    private static final IntegerProperty P2 = IntegerProperty.create("part",0,1);

    private static final IntegerProperty P9 = IntegerProperty.create("part",0,8);

    // Les propriétés sont demandées par Block avant l'initialisation des champs de l'instance.
    private static abstract class Ensemble extends Oriente {
        final int largeur, total;
        abstract IntegerProperty partie();
        private static final ThreadLocal<Boolean> DEMONTAGE = ThreadLocal.withInitial(() -> false);
        Ensemble(int w,String nom,BlockBehaviour.Properties p) {
            super(nom,p);
            largeur=w;
            total=partie().getPossibleValues().size();
            registerDefaultState(defaultBlockState().setValue(partie(),0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(partie());
        }
        BlockPos cellule(BlockPos a, Direction f, int part) {
            return a.relative(f.getCounterClockWise(),part%largeur).above(part/largeur);
        }
        BlockPos origine(BlockPos p, BlockState s) {
            int k=s.getValue(partie());
            return p.relative(s.getValue(FACING).getCounterClockWise(),-(k%largeur)).below(k/largeur);
        }
        boolean correspond(BlockState s, Direction f, int i) {
            return s.is(this) && s.getValue(FACING)==f && s.getValue(partie())==i;
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            Level l=c.getLevel();
            BlockState s=super.getStateForPlacement(c);
            if (s==null) return null;
            Direction f=s.getValue(FACING);
            for (int i=0;i<total;i++) {
                BlockPos p=cellule(c.getClickedPos(),f,i);
                if (l.isOutsideBuildHeight(p) || !l.hasChunkAt(p) || !l.getWorldBorder().isWithinBounds(p)) return null;
                if (i>0 && !l.isEmptyBlock(p)) return null;
                if (c.getPlayer()!=null && (!l.mayInteract(c.getPlayer(),p) ||
                   !c.getPlayer().mayUseItemAt(p,c.getClickedFace(),c.getItemInHand()))) return null;
                if (!l.isUnobstructed(s.setValue(partie(),i),p,CollisionContext.empty())) return null;
            }
            return s;
        }

        @Override public void setPlacedBy(Level l, BlockPos a, BlockState s, LivingEntity e, ItemStack stack) {
            if (l.isClientSide) return;
            Direction d=s.getValue(FACING);
            for (int i=1;i<total;i++) {
                BlockPos p=cellule(a,d,i);
                if (!l.isEmptyBlock(p) || !l.setBlock(p,s.setValue(partie(),i),Block.UPDATE_CLIENTS)) {
                    l.removeBlock(a,false);
                    if (e instanceof Player joueur && !joueur.getAbilities().instabuild) popResource(l,a,new ItemStack(this));
                    return;
                }
            }
            for(int i=0;i<total;i++) l.updateNeighborsAt(cellule(a,d,i),this);
            if (this instanceof Porte) l.scheduleTick(a,this,1);
        }

        @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState suite, boolean piston) {
            if (!suite.is(this) && !l.isClientSide && !DEMONTAGE.get()) {
                DEMONTAGE.set(true);
                try {
                    BlockPos a=origine(p,s);
                    Direction d=s.getValue(FACING);
                    for (int i=0;i<total;i++) {
                        BlockPos q=cellule(a,d,i);
                        if (!p.equals(q) && l.hasChunkAt(q) && correspond(l.getBlockState(q),d,i))
                            l.removeBlock(q,false);
                    }
                } finally { DEMONTAGE.remove(); }
            }
            super.onRemove(s,l,p,suite,piston);
        }
        @Override public void playerDestroy(Level l, Player p, BlockPos a, BlockState s, BlockEntity entite, ItemStack outil) {
            // Le joueur reçoit un seul objet, y compris si la pièce visée est en hauteur.
            super.playerDestroy(l,p,a,s.setValue(partie(),0),entite,outil);
        }
        @Override public BlockState mirror(BlockState s, Mirror m) {
            if (m==Mirror.NONE) return s;
            int k=s.getValue(partie());
            return super.mirror(s,m).setValue(partie(),k+largeur-1-2*(k%largeur));
        }
    }
    private static class DoubleHauteur extends Ensemble {
        DoubleHauteur(String nom, BlockBehaviour.Properties p) {super(1,nom,p);}
        @Override IntegerProperty partie() {return P2;}
    }
    private static final class Verriere extends Ensemble {
        Verriere(BlockBehaviour.Properties p) {super(3,"vitre",p);}
        @Override IntegerProperty partie() {return P9;}
    }

    private static abstract class Porte extends Ensemble implements net.minecraft.world.level.block.EntityBlock, dev.behemothmoon.block.Vantaux.Porte {
        static final BooleanProperty MOUVEMENT = dev.behemothmoon.block.Vantaux.MOUVEMENT;
        static final BooleanProperty OUVERT = BlockStateProperties.OPEN;
        static final BooleanProperty ALIM = BlockStateProperties.POWERED;
        Porte(int w, BlockBehaviour.Properties p) {
            super(w,"vitre",p);
            registerDefaultState(defaultBlockState().setValue(OUVERT,false).setValue(ALIM,false).setValue(MOUVEMENT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OUVERT,ALIM,MOUVEMENT);
        }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            Direction d=s.getValue(FACING);
            if (!s.getValue(OUVERT)) return boite(d,0,0,6,16,16,10);
            int i=s.getValue(partie());
            VoxelShape v=Shapes.empty();
            if (i%largeur==0) v=boite(d,0,0,5,2,16,11);
            if (i%largeur==largeur-1) v=Shapes.or(v,boite(d,14,0,5,16,16,11));
            if (i>=total-largeur) v=Shapes.or(v,boite(d,0,13,6,16,16,10));
            return v;
        }
        @Override public int largeur() {return largeur;}
        @Override public int hauteur() {return total/largeur;}
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) {return dev.behemothmoon.block.Vantaux.entite(p,s,s.getValue(partie()));}
        @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
            return s.getValue(OUVERT) ? Shapes.empty() : getShape(s,l,p,c);
        }
        @Override public boolean isPathfindable(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.level.pathfinder.PathComputationType t) {
            return s.getValue(OUVERT) && t!=net.minecraft.world.level.pathfinder.PathComputationType.WATER;
        }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            if (!l.mayInteract(joueur,p)) return InteractionResult.PASS;
            if (!l.isClientSide) dire(joueur,"grille");
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override public void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos autre,boolean piston) {
            if (!l.isClientSide) l.scheduleTick(origine(p,s),this,1);
        }
        @Override public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (s.getValue(MOUVEMENT)) {
                BlockPos a=origine(p,s);
                for (int i=0;i<total;i++) {
                    BlockPos q=cellule(a,s.getValue(FACING),i);
                    BlockState c=l.getBlockState(q);
                    if (correspond(c,s.getValue(FACING),i)) l.setBlock(q,c.setValue(MOUVEMENT,false),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
                }
                s=l.getBlockState(p);
                if (!s.is(this)) return;
            }
            bascule(l,p,s);
        }

        /** v2.51.0 - its lock broken by hand, without a signal. */
        void forcer(Level l, BlockPos p, BlockState s) {
            BlockPos a=origine(p,s);
            Direction d=s.getValue(FACING);
            for (int i=0;i<total;i++) if (!correspond(l.getBlockState(cellule(a,d,i)),d,i)) return;
            for (int i=0;i<total;i++)
                l.setBlock(cellule(a,d,i),s.setValue(partie(),i).setValue(OUVERT,true).setValue(ALIM,false).setValue(MOUVEMENT,true),Block.UPDATE_CLIENTS);
            dev.behemothmoon.block.Vantaux.son(l,a,this,true);
            l.scheduleTick(a,this,duree()+1);
        }

        private void bascule(Level l, BlockPos p, BlockState s) {
            BlockPos a=origine(p,s);
            Direction d=s.getValue(FACING);
            boolean signal=false;
            for (int i=0;i<total;i++) {
                BlockPos q=cellule(a,d,i);
                if (!l.hasChunkAt(q) || !correspond(l.getBlockState(q),d,i)) return;
                signal|=l.hasNeighborSignal(q);
            }
            boolean etait=s.getValue(OUVERT), alim=s.getValue(ALIM);
            
            boolean ouvrir=signal;
            if (etait && !alim && !signal) return; // v2.51.0: forced open by hand, it stays so
            if (etait==ouvrir && signal==alim) return;
            if (!ouvrir) {
                for (int i=0;i<total;i++) {
                    BlockPos q=cellule(a,d,i);
                    AABB seuil=boite(d,0,0,5,16,16,11).bounds().move(q);
                    if (!l.getEntitiesOfClass(LivingEntity.class,seuil,v -> v.isAlive() && !v.isSpectator()).isEmpty()) {
                        l.scheduleTick(a,this,10);
                        return;
                    }
                }
            }
            for (int i=0;i<total;i++)
                l.setBlock(cellule(a,d,i),s.setValue(partie(),i).setValue(OUVERT,ouvrir).setValue(ALIM,signal).setValue(MOUVEMENT,ouvrir!=etait || s.getValue(MOUVEMENT)),Block.UPDATE_CLIENTS);
            if (ouvrir!=etait) {
                dev.behemothmoon.block.Vantaux.son(l,a,this,ouvrir);
                l.scheduleTick(a,this,duree()+1);
                for (int i=0;i<total;i++) l.updateNeighborsAt(cellule(a,d,i),this);
            }
        }
    }

    private static final class Herse extends Porte {
        @Override public dev.behemothmoon.block.Vantaux.Genre genre() {return dev.behemothmoon.block.Vantaux.Genre.HERSE;}
        @Override public String modele() {return "legion/herse";}
        @Override public int duree() {return 24;}
        Herse(BlockBehaviour.Properties p) {super(3,p);}
        @Override IntegerProperty partie() {return P9;}
    }
    private static final class Cachot extends Porte {
        @Override public dev.behemothmoon.block.Vantaux.Genre genre() {return dev.behemothmoon.block.Vantaux.Genre.BATTANT;}
        @Override public String modele() {return "legion/cachot";}
        @Override public int duree() {return 14;}
        Cachot(BlockBehaviour.Properties p) {super(1,p);}
        @Override IntegerProperty partie() {return P2;}
        /** v2.51.0 - someone is locked up behind it: one only has to open. */
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            if (l instanceof ServerLevel w && !s.getValue(OUVERT) && l.mayInteract(joueur,p) && dev.behemothmoon.lieux.Prisonniers.derriere(w,p)) {
                forcer(l,p,s);
                return InteractionResult.SUCCESS;
            }
            return super.use(s,l,p,joueur,main,touche);
        }
    }

    private static void dire(Player p,String cle,Object... valeurs) {
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.legion."+cle,valeurs),true);
    }
    private static final class Disque extends Oriente {
        static final IntegerProperty SIGNE = IntegerProperty.create("signe",0,3);
                Disque(BlockBehaviour.Properties p){
            super("pupitre",p.lightLevel(s -> s.getValue(SIGNE)==0 ? 0 : 7));
            registerDefaultState(defaultBlockState().setValue(SIGNE,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(SIGNE);
        }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            if (!l.mayInteract(joueur,p)) return InteractionResult.PASS;
            if (!l.isClientSide) {
                int i=(s.getValue(SIGNE)+1)%4;
                l.setBlockAndUpdate(p,s.setValue(SIGNE,i));
                l.updateNeighbourForOutputSignal(p,this);
                l.playSound(null,p,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.64F,.68F+.18F*i);
                dire(joueur,"signe."+i);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override public boolean hasAnalogOutputSignal(BlockState s) {return true;}
        @Override public int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {return 5*s.getValue(SIGNE);}
    }

    private static final class Signal extends Oriente {
        static final BooleanProperty ACTIF = BlockStateProperties.LIT;
        final String type;
        final int delai;
        Signal(String k,String profil,BlockBehaviour.Properties p,int lum) {
            super(profil,p.lightLevel(s -> s.getValue(ACTIF) ? lum : 0));
            type=k;
            delai=k.equals("gong") ? 40 : k.equals("autel") ? 160 : 0;
            registerDefaultState(defaultBlockState().setValue(ACTIF,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ACTIF);
        }
        @Override public boolean isSignalSource(BlockState s) {return delai>0 || "treuil".equals(type);}
        @Override public int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) {
            return isSignalSource(s) && s.getValue(ACTIF) ? 15 : 0;
        }
        @Override public boolean hasAnalogOutputSignal(BlockState s) {return true;}
        @Override public int getAnalogOutputSignal(BlockState s,Level l,BlockPos p) {return s.getValue(ACTIF) ? 15 : 0;}
        private boolean accord(Level l,BlockPos p,Direction d) {
            for(int i=0;i<3;i++){
                BlockPos q=p.below().relative(d,2).relative(d.getCounterClockWise(),i-1);
                if(!l.hasChunkAt(q))return false;
                BlockState a=l.getBlockState(q);
                if(!(a.getBlock() instanceof Disque)||a.getValue(FACING)!=d||a.getValue(Disque.SIGNE)!=i+1)return false;
            }
            return true;
        }
        private void commuter(Level l,BlockPos p,BlockState s,boolean actif) {
            l.setBlockAndUpdate(p,s.setValue(ACTIF,actif));
            l.updateNeighbourForOutputSignal(p,this);
        }
        @Override public void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r) {
            if(delai>0 && s.getValue(ACTIF))commuter(l,p,s,false);
        }
        @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player joueur,InteractionHand main,BlockHitResult touche) {
            if(!l.mayInteract(joueur,p))return InteractionResult.PASS;
            if(l.isClientSide)return InteractionResult.SUCCESS;
            boolean prochain=!s.getValue(ACTIF);
            if(delai>0 && !prochain)return InteractionResult.CONSUME;
            if(type.equals("autel")){
                Direction d=s.getValue(FACING);
                boolean derriere=touche.getDirection()==d.getOpposite()
                    && joueur.position().subtract(Vec3.atCenterOf(p)).dot(Vec3.atLowerCornerOf(d.getNormal()))<-.48;
                if(!derriere && !accord(l,p,d)){
                    l.playSound(null,p,SoundEvents.ANVIL_LAND,SoundSource.BLOCKS,.24F,.56F);
                    dire(joueur,"verrou");
                    return InteractionResult.CONSUME;
                }
                dire(joueur,"passage");
            }
            commuter(l,p,s,prochain);
            if(delai>0)l.scheduleTick(p,this,delai);
            if(prochain) switch(type){
                case "codex" -> dire(joueur,"codex");
                case "registre" -> {
                    int n=0,libres=0;
                    for(BlockPos a:BlockPos.betweenClosed(p.offset(-7,-1,-7),p.offset(7,1,7))){
                        if(!l.hasChunkAt(a))continue;
                        BlockState cellule=l.getBlockState(a);
                        if(cellule.getBlock() instanceof Cachot && cellule.getValue(P2)==0){
                            n++;
                            if(cellule.getValue(Porte.OUVERT))libres++;
                        }
                    }
                    dire(joueur,"registre",libres,n);
                }
                case "carte" -> dire(joueur,"large");
            }
            if(type.equals("carte") && !prochain)dire(joueur,"cote");
            var son=switch(type){
                case "gong" -> SoundEvents.BELL_BLOCK;
                case "registre","codex","carte" -> SoundEvents.BOOK_PAGE_TURN;
                case "fanal","brasero" -> prochain ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH;
                case "autel" -> SoundEvents.AMETHYST_BLOCK_CHIME;
                default -> SoundEvents.LEVER_CLICK;
            };
            l.playSound(null,p,son,SoundSource.BLOCKS,type.equals("gong")?1.5F:.73F,type.equals("gong")?.57F:prochain?1.05F:.8F);
            return InteractionResult.CONSUME;
        }
    }

    /** v2.35.0 - a seat one sits on (right-click; sneak to get up), as the Val's stools. */
    private static final class Assis extends Oriente implements dev.behemothmoon.val.Assise {
        private final double haut;
        Assis(String nom, BlockBehaviour.Properties p, double haut) {super(nom,p);this.haut=haut;}
        @Override public double siege(BlockState s) {return haut;}
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            return dev.behemothmoon.val.ValSeat.use(joueur,l,p);
        }
    }

    private static final class Trone extends DoubleHauteur implements dev.behemothmoon.val.Assise {
        Trone(BlockBehaviour.Properties p) {super("banc",p);}
        @Override public double siege(BlockState s) {return s.getValue(partie())==0 ? 9/16.0 : -1;}
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player joueur, InteractionHand main, BlockHitResult touche) {
            return dev.behemothmoon.val.ValSeat.use(joueur,l,origine(p,s));
        }
    }

    /** Every item of the pack, in catalogue order (the creative tab). */
    public static java.util.Collection<RegistryObject<Item>> objets() {return OBJETS.getEntries();}
}
