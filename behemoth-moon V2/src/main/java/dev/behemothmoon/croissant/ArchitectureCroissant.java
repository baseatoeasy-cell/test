package dev.behemothmoon.croissant;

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
public final class ArchitectureCroissant {
    private static final String MOD = "behemothmoon";
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD);
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    private static final Map<String, RegistryObject<Block>> CATALOGUE = new LinkedHashMap<>();
    private ArchitectureCroissant() {}

    public static void register(IEventBus bus) {
        BLOCS.register(bus);
        OBJETS.register(bus);
    }

    private static void definir(String id, Supplier<Block> fabrique) {
        definir(id, fabrique, b -> new BlockItem(b, new Item.Properties()));
    }

    private static void definir(String id, Supplier<Block> fabrique, java.util.function.Function<Block, Item> objet) {
        RegistryObject<Block> bloc = BLOCS.register("croissant_" + id, fabrique);
        CATALOGUE.put(id, bloc);
        OBJETS.register("croissant_" + id, () -> objet.apply(bloc.get()));
    }

    /** v2.51.0 - a box against the side the block looks at. */
    private static Map<Direction, VoxelShape> contre(double x, double y, double X, double Y, double epais) {
        return dev.behemothmoon.batir.Tissus.partout(d -> dev.behemothmoon.batir.Tissus.boite(d.getOpposite(), x, y, 0, X, Y, epais));
    }

    // Distinguer une découpe à la main des faces couvrant la cellule entière.
    static BlockBehaviour.Properties materiau(String type, int lumiere, boolean plein, boolean module) {
        boolean bois = type.equals("wood") || type.equals("gate");
        boolean drap = type.equals("cloth");
        SoundType son = bois ? SoundType.WOOD : drap ? SoundType.WOOL
            : type.equals("glass") ? SoundType.GLASS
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
        // v2.51.0 : les campements et les refuges (batir/)
        definir("matelas", () -> new dev.behemothmoon.batir.Lit(materiau("cloth",0,false,false).pushReaction(PushReaction.DESTROY)), b -> new net.minecraft.world.item.BedItem(b, new Item.Properties()));
        definir("roue", () -> new dev.behemothmoon.batir.Caleche.Roue(materiau("wood",0,false,true)));
        definir("ridelle", () -> new dev.behemothmoon.batir.Caleche.Bord(materiau("wood",0,false,false),false,contre(0,0,16,12,3)));
        definir("bache_flanc", () -> new dev.behemothmoon.batir.Caleche.Bord(materiau("cloth",0,false,false),true,contre(0,0,16,16,2)));
        definir("bache_courbe", () -> new dev.behemothmoon.batir.Caleche.Bord(materiau("cloth",0,false,false),true,dev.behemothmoon.batir.Tissus.partout(d -> Shapes.or(Block.box(0,12,0,16,16,16),dev.behemothmoon.batir.Tissus.boite(d.getOpposite(),0,0,0,16,12,2)))));
        definir("bache_dessus", () -> new dev.behemothmoon.batir.Caleche.Bord(materiau("cloth",0,false,false),true,dev.behemothmoon.batir.Tissus.partout(d -> Block.box(0,14,0,16,16,16))));
        definir("brancard", () -> new dev.behemothmoon.batir.Caleche.Brancard(materiau("wood",0,false,false),dev.behemothmoon.batir.Tissus.partout(d -> dev.behemothmoon.batir.Tissus.boite(d,6,8,0,10,13,16))));
        definir("geode_fendue", () -> new dev.behemothmoon.batir.Caleche.Geode(materiau("glass",0,false,true).strength(3F,1200F).sound(SoundType.AMETHYST).lightLevel(s -> s.getValue(dev.behemothmoon.batir.Caleche.Geode.EVEILLEE) ? 10 : 0)));
        definir("pierre_garde", () -> new dev.behemothmoon.batir.Gardes.Pierre(materiau("stone",0,false,true).lightLevel(s -> s.getValue(dev.behemothmoon.batir.Gardes.Pierre.CHARGEE) ? 12 : 0)));
        definir("carillon", () -> new dev.behemothmoon.batir.Gardes.Carillon(materiau("glass",0,false,false).sound(SoundType.AMETHYST)));
        definir("cercle", () -> new dev.behemothmoon.batir.Gardes.Cercle(materiau("stone",0,false,true).lightLevel(s -> 7)));
        definir("gres", () -> new Block(materiau("stone",0,true,false)));
        definir("gres_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("ruines", () -> new Block(materiau("stone",0,true,false)));
        definir("ruines_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("quai", () -> new Block(materiau("wood",0,true,false)));
        definir("quai_dalle", () -> new SlabBlock(materiau("wood",0,false,false)));
        definir("tuile", () -> new Block(materiau("roof",0,true,false)));
        definir("tuile_dalle", () -> new SlabBlock(materiau("roof",0,false,false)));
        definir("fissure", () -> new Block(materiau("stone",0,true,false)));
        definir("rose_vents", () -> new Oriente("plein",materiau("stone",0,true,false)));
        definir("frise", () -> new Block(materiau("stone",0,true,false)));
        definir("base", () -> new Fixe("plein",materiau("stone",0,false,false)));
        definir("colonne", () -> new Fixe("fut",materiau("stone",0,false,false)));
        definir("bris", () -> new Oriente("fut",materiau("stone",0,false,false)));
        definir("arc", () -> new Oriente("arche",materiau("stone",0,false,false)));
        definir("cle", () -> new Oriente("cle",materiau("stone",5,false,false)));
        definir("piquet", () -> new Fixe("mat",materiau("wood",0,false,false)));
        definir("vergue", () -> new Oriente("vergue",materiau("wood",0,false,false)));
        definir("hauban", () -> new Fixe("corde",materiau("wood",0,false,false).noCollission()));
        definir("crochet", () -> new Fixe("pot",materiau("wood",0,false,false)));
        definir("toile_nuit", () -> new Toile(materiau("cloth",0,false,false)));
        definir("pente_nuit", () -> new Oriente("pente",materiau("cloth",0,false,false)));
        definir("frange_nuit", () -> new Oriente("frange",materiau("cloth",0,false,false).noCollission()));
        definir("toile_marche", () -> new Toile(materiau("cloth",0,false,false)));
        definir("pente_marche", () -> new Oriente("pente",materiau("cloth",0,false,false)));
        definir("frange_marche", () -> new Oriente("frange",materiau("cloth",0,false,false).noCollission()));
        definir("rideau", () -> new Huis(materiau("cloth",0,false,true)));
        definir("crete", () -> new Oriente("pot",materiau("light",8,false,false)));
        definir("lanterne", () -> new Fixe("vide",materiau("light",14,false,false).noCollission()));
        definir("lanterne_s", () -> new Fixe("vide",materiau("light",14,false,false).noCollission()));
        definir("meduse", () -> new Fixe("vide",materiau("light",12,false,false).noCollission()));
        definir("meduse_s", () -> new Fixe("vide",materiau("light",12,false,false).noCollission()));
        definir("guirlande", () -> new Oriente("frange",materiau("light",9,false,false).noCollission()));
        definir("hublot", () -> new Oriente("vitre",materiau("glass",1,false,false)));
        definir("traversee", () -> new Verriere(materiau("glass",2,false,true)));
        definir("memoire", () -> new DoubleHauteur("statue",materiau("art",4,false,true)));
        definir("tenture_kaelun", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("tenture_route", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("tenture_veille", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("natte", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("couloir", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("tapis", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("pouf", () -> new Assis("pouf",materiau("cloth",0,false,false),6.5/16));
        definir("duvet", () -> new Oriente("lit",materiau("cloth",0,false,false)));
        definir("banc", () -> new Assis("banc",materiau("wood",0,false,false),8/16.0));
        definir("table", () -> new Oriente("table",materiau("wood",0,false,false)));
        definir("etal", () -> new Oriente("table",materiau("wood",0,false,false)));
        definir("prunelles", () -> new Oriente("plateau",materiau("wood",0,false,false)));
        definir("poissons", () -> new Oriente("plateau",materiau("wood",0,false,false)));
        definir("pains", () -> new Oriente("plateau",materiau("wood",0,false,false)));
        definir("fardeaux", () -> new Oriente("pot",materiau("wood",0,false,false)));
        definir("brouette", () -> new Brouette(materiau("wood",0,false,true)));
        definir("astrolabe", () -> new DoubleHauteur("astrolabe",materiau("light",7,false,true)));
        definir("carte", () -> new Oriente("plateau",materiau("light",4,false,false)));
        definir("atlas", () -> new Oriente("pot",materiau("wood",0,false,false)));
        definir("lunette", () -> new Oriente("pot",materiau("wood",0,false,false)));
        definir("amarrage", () -> new Fixe("pot",materiau("wood",0,false,false)));
        definir("filet", () -> new Oriente("garde",materiau("wood",0,false,false)));
        definir("voiles", () -> new Oriente("banc",materiau("cloth",0,false,false)));
        definir("barque", () -> new Oriente("pot",materiau("art",0,false,false)));
        definir("gres_escalier", () -> new Marche("gres",materiau("stone",0,false,false)));
        definir("ruines_escalier", () -> new Marche("ruines",materiau("stone",0,false,false)));
        definir("quai_escalier", () -> new Marche("quai",materiau("wood",0,false,false)));
        definir("tuile_escalier", () -> new Marche("tuile",materiau("roof",0,false,false)));
    }

    static VoxelShape boite(Direction sens, double x, double y, double z, double X, double Y, double Z) {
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
            case "arche" -> Shapes.or(boite(d,0,0,2,4,16,14),boite(d,4,7,2,8,16,14),boite(d,8,11,2,16,16,14));
            case "garde" -> boite(d,0,0,6,16,15,10);
            case "vitre" -> boite(d,0,0,7,16,16,9);
            case "cle" -> boite(d,0,2,2,16,16,14);
            case "tapis" -> Block.box(0,0,0,16,1,16);
            case "pot", "vide" -> Block.box(2,0,2,14,16,14);
            case "pouf" -> Block.box(1,0,1,15,7,15);
            case "statue", "astrolabe" -> Block.box(1,0,1,15,16,15);
            case "lit" -> boite(d,1,0,0,15,4.5,16);
            case "banc" -> boite(d,0,0,2,16,8,14);
            case "mat" -> Block.box(4.5,0,4.5,11.5,16,11.5);
            case "vergue" -> Shapes.or(boite(d,0,10,5,16,16,11),Block.box(0,14.7,0,16,16,16));
            case "corde" -> Block.box(6.7,0,6.7,9.3,16,9.3);
            case "frange" -> Shapes.or(boite(d,0,0,6,16,16,10),Block.box(0,15,0,16,16,16));
            case "toile" -> boite(d,0,0,6,16,16,10);
            case "pente" -> pente(d);
            case "chariot" -> boite(d,0,0,2,16,13,14);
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

    static class Oriente extends HorizontalDirectionalBlock {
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
            RegistryObject<Block> h = CATALOGUE.get("hublot");
            return (autre instanceof Toile || autre instanceof Huis ||
                     (h!=null && h.isPresent() && autre==h.get()))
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

    private static VoxelShape pente(Direction d) {
        VoxelShape v = Shapes.empty();
        for (int z=0;z<16;z+=2) v=Shapes.or(v,boite(d,0,0,z,16,16-z,z+2));
        return v;
    }

    static final IntegerProperty P2 = IntegerProperty.create("part",0,1);
    private static final IntegerProperty P6 = IntegerProperty.create("part",0,5);
    private static final IntegerProperty P9 = IntegerProperty.create("part",0,8);

    // Les propriétés sont demandées par Block avant l'initialisation des champs de l'instance.
    static abstract class Ensemble extends Oriente {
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
            if (i%largeur==0) v=boite(d,0,0,5,3,16,11);
            if (i%largeur==largeur-1) v=boite(d,13,0,5,16,16,11);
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
            if (!joueur.mayBuild() || !l.mayInteract(joueur,p)) return InteractionResult.PASS;
            if (!l.isClientSide) bascule(l,p,s,true);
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
            bascule(l,p,s,false);
        }

        private void bascule(Level l, BlockPos p, BlockState s, boolean manuel) {
            BlockPos a=origine(p,s);
            Direction d=s.getValue(FACING);
            boolean signal=false;
            for (int i=0;i<total;i++) {
                BlockPos q=cellule(a,d,i);
                if (!l.hasChunkAt(q) || !correspond(l.getBlockState(q),d,i)) return;
                signal|=l.hasNeighborSignal(q);
            }
            boolean etait=s.getValue(OUVERT), alim=s.getValue(ALIM);
            if (!manuel && signal==alim) return;
            boolean ouvrir=signal || (manuel && !etait);
            if (etait==ouvrir && signal==alim) return;
            if (!ouvrir) {
                for (int i=0;i<total;i++) {
                    BlockPos q=cellule(a,d,i);
                    AABB seuil=boite(d,0,0,5,16,16,11).bounds().move(q);
                    if (!l.getEntitiesOfClass(LivingEntity.class,seuil,v -> v.isAlive() && !v.isSpectator()).isEmpty()) {
                        if (!manuel) l.scheduleTick(a,this,10);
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

    private static final class Brouette extends Ensemble {
        Brouette(BlockBehaviour.Properties p) {super(2,"chariot",p);}
        @Override IntegerProperty partie() {return P2;}
    }
    private static final class Huis extends Porte {
        @Override public dev.behemothmoon.block.Vantaux.Genre genre() {return dev.behemothmoon.block.Vantaux.Genre.RIDEAU;}
        @Override public String modele() {return "croissant/rideau";}
        @Override public int duree() {return 12;}
        Huis(BlockBehaviour.Properties p) {super(2,p);}
        @Override IntegerProperty partie() {return P6;}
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

    /** Every item of the pack, in catalogue order (the creative tab). */
    public static java.util.Collection<RegistryObject<Item>> objets() {return OBJETS.getEntries();}
}
