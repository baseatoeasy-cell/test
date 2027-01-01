package dev.behemothmoon.val;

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
public final class ArchitectureVal {
    private static final String MOD = "behemothmoon";
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD);
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    private static final Map<String, RegistryObject<Block>> CATALOGUE = new LinkedHashMap<>();
    private ArchitectureVal() {}

    public static void register(IEventBus bus) {
        BLOCS.register(bus);
        OBJETS.register(bus);
    }

    private static void definir(String id, Supplier<Block> fabrique) {
        definir(id, fabrique, b -> new BlockItem(b, new Item.Properties()));
    }

    private static void definir(String id, Supplier<Block> fabrique, java.util.function.Function<Block, Item> objet) {
        RegistryObject<Block> bloc = BLOCS.register("val_" + id, fabrique);
        CATALOGUE.put(id, bloc);
        OBJETS.register("val_" + id, () -> objet.apply(bloc.get()));
    }

    // Distinguer une découpe à la main des faces couvrant la cellule entière.
    private static BlockBehaviour.Properties materiau(String type, int lumiere, boolean plein, boolean module) {
        boolean bois = type.equals("wood") || type.equals("gate");
        boolean drap = type.equals("cloth");
        SoundType son = bois ? SoundType.WOOD : drap ? SoundType.WOOL
            : type.equals("glass") ? SoundType.GLASS
            : type.equals("light") || type.equals("jade") ? SoundType.AMETHYST : SoundType.STONE;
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
        definir("pierre", () -> new Block(materiau("stone",0,true,false)));
        definir("pierre_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("brique", () -> new Block(materiau("stone",0,true,false)));
        definir("brique_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("appareil", () -> new Block(materiau("stone",0,true,false)));
        definir("appareil_dalle", () -> new SlabBlock(materiau("stone",0,false,false)));
        definir("pave", () -> new Block(materiau("stone",0,true,false)));
        definir("tuile", () -> new Block(materiau("roof",0,true,false)));
        definir("tuile_dalle", () -> new SlabBlock(materiau("roof",0,false,false)));
        definir("ecaille", () -> new Block(materiau("roof",0,true,false)));
        definir("ecaille_dalle", () -> new SlabBlock(materiau("roof",0,false,false)));
        definir("rosace", () -> new Block(materiau("stone",0,true,false)));
        definir("lisere", () -> new Oriente("plein",materiau("stone",0,true,false)));
        definir("borne", () -> new Oriente("plein",materiau("stone",0,true,false)));
        definir("liseret_jade", () -> new Block(materiau("stone",0,true,false)));
        definir("socle", () -> new Fixe("plein",materiau("stone",0,false,false)));
        definir("fut", () -> new Fixe("fut",materiau("jade",0,false,false)));
        definir("chapiteau", () -> new Fixe("plein",materiau("stone",0,false,false)));
        definir("claveau", () -> new Fixe("cle",materiau("stone",3,false,false)));
        definir("arche", () -> new Oriente("arche",materiau("stone",0,false,false)));
        definir("corniche", () -> new Oriente("fin",materiau("stone",0,false,false)));
        definir("balustre", () -> new Oriente("garde",materiau("stone",0,false,false)));
        definir("faitage", () -> new Oriente("bas",materiau("roof",0,false,false)));
        definir("fleuron", () -> new Fixe("pot",materiau("roof",5,false,false)));
        definir("lampe_sel", () -> new Fixe("vide",materiau("light",15,false,false).noCollission()));
        definir("lampe_sel_haute", () -> new Fixe("vide",materiau("light",15,false,false).noCollission()));
        definir("lampe_miel", () -> new Fixe("vide",materiau("light",14,false,false).noCollission()));
        definir("lampe_miel_haute", () -> new Fixe("vide",materiau("light",14,false,false).noCollission()));
        definir("brasero", () -> new Fixe("feu",materiau("light",13,false,false)));
        definir("ogive", () -> new Oriente("vitre",materiau("glass",1,false,false)));
        definir("oculus", () -> new Verriere(materiau("glass",1,false,true)));
        definir("tenture_ilun", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("tapis_ilun", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("tenture_jardin", () -> new DoubleHauteur("tissu",materiau("cloth",0,false,true).noCollission()));
        definir("tapis_jardin", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("passage", () -> new Oriente("tapis",materiau("cloth",0,false,false)));
        definir("table", () -> new Oriente("table",materiau("wood",0,false,false)));
        definir("chaise", () -> new Assis("siege",materiau("wood",0,false,false),8/16.0));
        definir("banc", () -> new Assis("banc",materiau("wood",0,false,false),8/16.0));
        definir("archives", () -> new Oriente("livres",materiau("wood",0,false,false)));
        definir("buffet", () -> new Oriente("meuble",materiau("wood",0,false,false)));
        definir("vase", () -> new Fixe("pot",materiau("wood",0,false,false)));
        definir("service", () -> new Oriente("plateau",materiau("wood",0,false,false)));
        definir("rive", () -> new Oriente("rive",materiau("stone",0,false,false)));
        definir("angle", () -> new Oriente("angle",materiau("stone",0,false,false)));
        definir("bassin", () -> new Fixe("bassin",materiau("stone",0,false,false)));
        definir("source", () -> new DoubleHauteur("source",materiau("light",9,false,true)));
        definir("valcorne", () -> new DoubleHauteur("statue",materiau("art",4,false,true)));
        definir("dragon", () -> new DoubleHauteur("statue",materiau("art",4,false,true)));
        definir("grande_porte", () -> new GrandePorte(materiau("gate",0,false,true)));
        definir("huis", () -> new Huis(materiau("gate",0,false,true)));
        definir("pierre_escalier", () -> new Marche("pierre",materiau("stone",0,false,false)));
        definir("brique_escalier", () -> new Marche("brique",materiau("stone",0,false,false)));
        definir("appareil_escalier", () -> new Marche("appareil",materiau("stone",0,false,false)));
        definir("tuile_escalier", () -> new Marche("tuile",materiau("roof",0,false,false)));
        definir("ecaille_escalier", () -> new Marche("ecaille",materiau("roof",0,false,false)));
        // v2.50.0 : les blocs des villages (batir/)
        definir("boiserie", () -> new Block(materiau("wood",0,true,false)));
        definir("boiserie_dalle", () -> new SlabBlock(materiau("wood",0,false,false)));
        definir("boiserie_escalier", () -> new Marche("boiserie",materiau("wood",0,false,false)));
        definir("lit", () -> new dev.behemothmoon.batir.Lit(materiau("wood",0,false,false).pushReaction(PushReaction.DESTROY)), b -> new net.minecraft.world.item.BedItem(b, new Item.Properties()));
        definir("tonneau", () -> new dev.behemothmoon.batir.Rangement(materiau("wood",0,false,false),3,false,Map.of(Direction.SOUTH,Block.box(1,0,1,15,16,15))));
        definir("caisse", () -> new dev.behemothmoon.batir.Rangement(materiau("wood",0,false,false),2,false,Map.of(Direction.SOUTH,Shapes.block())));
        definir("etagere", () -> new dev.behemothmoon.batir.Rangement.Etagere(materiau("wood",0,false,false),dev.behemothmoon.batir.Tissus.partout(d -> boite(d,0,0,0,16,15,7))));
        definir("auvent", () -> new dev.behemothmoon.batir.Tissus.Auvent(materiau("cloth",0,false,false)));
        definir("etoffe", () -> new dev.behemothmoon.batir.Tissus.Etoffe(materiau("cloth",0,false,false).noCollission()));
        definir("nenuphar", () -> new dev.behemothmoon.block.MoonLilyBlock(BlockBehaviour.Properties.copy(Blocks.LILY_PAD)), b -> new net.minecraft.world.item.PlaceOnWaterBlockItem(b, new Item.Properties()));
        definir("vitrail", () -> new Vitrail(materiau("glass",9,false,true)));
        definir("rose", () -> new Rose(materiau("glass",9,false,true)));
        definir("cloche", () -> new dev.behemothmoon.batir.Objets.Cloche(materiau("gate",0,false,false).sound(SoundType.ANVIL)));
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
            case "arche" -> Shapes.or(boite(d,0,0,2,4,16,14),boite(d,4,7,2,8,16,14),boite(d,8,11,2,16,16,14));
            case "garde" -> boite(d,0,0,4,16,16,12);
            case "vitre" -> boite(d,0,0,7,16,16,9);
            case "fin" -> boite(d,0,9,0,16,16,16);
            case "cle" -> boite(d,0,2,2,16,16,14);
            case "bas" -> boite(d,0,0,0,16,9,16);
            case "tapis" -> Block.box(0,0,0,16,1,16);
            case "pot", "vide" -> Block.box(3,0,3,13,16,13);
            case "feu" -> Block.box(1,0,1,15,12,15);
            case "table" -> Block.box(0,0,0,16,16,16);
            case "banc" -> boite(d,0,0,2,16,8,14);
            case "siege" -> Shapes.or(boite(d,2,0,2,14,8,14),boite(d,3,8,2,13,15,4));
            case "meuble" -> boite(d,0,0,0,16,16,14);
            case "livres" -> boite(d,0,0,0,16,16,10);
            case "plateau" -> boite(d,1,0,3,15,4,13);
            case "bassin" -> Block.box(0,0,0,16,6,16);
            case "rive" -> Shapes.or(Block.box(0,0,0,16,6,16),boite(d,0,6,10,16,8.25,16));
            case "angle" -> Shapes.or(volume("rive",d),boite(d,10,6,0,16,8.25,10));
            case "statue" -> Block.box(1,0,1,15,16,15);
            case "source" -> Block.box(1,0,1,15,16,15);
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

    private static final IntegerProperty P2 = IntegerProperty.create("part",0,1);
    private static final IntegerProperty P6 = IntegerProperty.create("part",0,5);
    private static final IntegerProperty P9 = IntegerProperty.create("part",0,8);
    private static final IntegerProperty P10 = IntegerProperty.create("part",0,9);
    private static final IntegerProperty P64 = IntegerProperty.create("part",0,63);
    private static final IntegerProperty P20 = IntegerProperty.create("part",0,19);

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

    /** v2.50.0 - a stained glass window, 2 x 5: the tree, the moon or the lantern (a bare hand, sneaking, changes what it shows). */
    private static final class Vitrail extends Ensemble {
        enum Sujet implements net.minecraft.util.StringRepresentable {
            ARBRE, LUNE, LANTERNE;
            @Override public String getSerializedName() {return name().toLowerCase(Locale.ROOT);}
        }
        static final EnumProperty<Sujet> SUJET = EnumProperty.create("sujet",Sujet.class);
        Vitrail(BlockBehaviour.Properties p) {
            super(2,"vitre",p);
            registerDefaultState(defaultBlockState().setValue(SUJET,Sujet.ARBRE));
        }
        @Override IntegerProperty partie() {return P10;}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(SUJET);
        }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player j, InteractionHand main, BlockHitResult touche) {
            if (!j.isShiftKeyDown() || !j.getItemInHand(main).isEmpty() || !j.mayBuild()) return InteractionResult.PASS;
            BlockPos a=origine(p,s);
            BlockState n=s.cycle(SUJET);
            for (int i=0;i<total;i++) {
                BlockPos q=cellule(a,s.getValue(FACING),i);
                if (correspond(l.getBlockState(q),s.getValue(FACING),i)) l.setBlock(q,n.setValue(partie(),i),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            }
            l.playSound(j,p,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,1);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }
    /** v2.50.0 - the great rose, 8 x 8: the twelve phases of the moon around the lotus of jade. */
    private static final class Rose extends Ensemble {
        Rose(BlockBehaviour.Properties p) {super(8,"vitre",p);}
        @Override IntegerProperty partie() {return P64;}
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
            if (i%largeur==0) v=boite(d,0,0,6,1.5,16,10);
            if (i%largeur==largeur-1) v=boite(d,14.5,0,6,16,16,10);
            if (i>=total-largeur) v=Shapes.or(v,boite(d,0,14.55,6,16,16,10));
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

    private static final class GrandePorte extends Porte {
        @Override public dev.behemothmoon.block.Vantaux.Genre genre() {return dev.behemothmoon.block.Vantaux.Genre.BATTANTS;}
        @Override public String modele() {return "val/grande_porte";}
        @Override public int duree() {return 26;}
        GrandePorte(BlockBehaviour.Properties p) {super(4,p);}
        @Override IntegerProperty partie() {return P20;}
    }
    private static final class Huis extends Porte {
        @Override public dev.behemothmoon.block.Vantaux.Genre genre() {return dev.behemothmoon.block.Vantaux.Genre.BATTANTS;}
        @Override public String modele() {return "val/huis";}
        @Override public int duree() {return 14;}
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
