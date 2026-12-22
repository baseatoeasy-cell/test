package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * v2.36.0 - the leaves of the great doors (the Vale's door and gate, the Legion's portcullis and cell, the Crescent's
 * curtain): they turn, rise or gather for real (Alexandre, 22/12). Closed and still, a door is a plain block; as soon as it
 * moves, its cells show the frame alone and the block entity of its first cell draws the leaf (client/VantauxRenderer).
 */
public final class Vantaux {

    public static final BooleanProperty MOUVEMENT = BooleanProperty.create("mouvement");

    public enum Genre {
        /** Two leaves on their hinges, one leaf, a gate that rises, a curtain that gathers to both sides. */
        BATTANTS, BATTANT, HERSE, RIDEAU
    }

    public interface Porte {
        Genre genre();

        int largeur();

        int hauteur();

        /** Folder and name of its models ("val/huis"). */
        String modele();

        /** How long it takes, in ticks. */
        int duree();
    }

    private static final java.util.List<RegistryObject<Block>> BLOCS = new java.util.ArrayList<>();
    public static RegistryObject<BlockEntityType<Entite>> TYPE;

    private Vantaux() {
    }

    private static RegistryObject<Block> bloc(String id) {
        return RegistryObject.create(new net.minecraft.resources.ResourceLocation("behemothmoon", id), ForgeRegistries.BLOCKS);
    }

    public static void register(net.minecraftforge.registries.DeferredRegister<BlockEntityType<?>> types) {
        for (String s : new String[]{"val_huis", "val_grande_porte", "legion_herse", "legion_cachot", "croissant_rideau"}) {
            BLOCS.add(bloc(s));
        }
        TYPE = types.register("vantaux", () -> BlockEntityType.Builder.of(Entite::new, BLOCS.stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    }

    /** The first cell only. */
    public static BlockEntity entite(BlockPos p, BlockState s, int part) {
        return part == 0 ? new Entite(p, s) : null;
    }

    /** The sound of a door of its people as it starts, heavier for the great ones. */
    public static void son(Level l, BlockPos a, Porte porte, boolean ouvrir) {
        SoundEvent s = switch (porte.genre()) {
            case HERSE -> SoundEvents.CHAIN_PLACE;
            case RIDEAU -> SoundEvents.WOOL_PLACE;
            case BATTANT -> ouvrir ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE;
            case BATTANTS -> ouvrir ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE;
        };
        l.playSound(null, a, s, SoundSource.BLOCKS, 1.1F, porte.largeur() >= 3 ? 0.6F : ouvrir ? 1.0F : 0.88F);
        if (porte.genre() == Genre.HERSE || porte.largeur() >= 4) {
            l.playSound(null, a, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.7F, 0.5F);
        }
    }

    public static final class Entite extends BlockEntity {
        /** Client: where the leaf is (0 shut, 1 open), and where it was when it was last told to move. */
        public boolean vu;
        public boolean cible;
        public float depart;
        public double debut;

        public Entite(BlockPos p, BlockState s) {
            super(TYPE.get(), p, s);
        }

        /** How far it is open now; asked every frame. */
        public float ouverture(double now, int duree) {
            boolean open = getBlockState().hasProperty(BlockStateProperties.OPEN) && getBlockState().getValue(BlockStateProperties.OPEN);
            if (!vu) {
                vu = true;
                cible = open;
                // (just born with a door that is only starting to move: it is seen moving)
                boolean moving = getBlockState().getValue(MOUVEMENT);
                depart = moving ? (open ? 0 : 1) : open ? 1 : 0;
                debut = now;
            } else if (open != cible) {
                depart = place(now, duree);
                cible = open;
                debut = now;
            }
            return place(now, duree);
        }

        private float place(double now, int duree) {
            float end = cible ? 1 : 0;
            float k = (float) Math.min(1.0, Math.max(0.0, (now - debut) / duree));
            k = k * k * (3 - 2 * k);
            return depart + (end - depart) * k;
        }

        @Override
        public AABB getRenderBoundingBox() {
            Direction d = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            Porte p = (Porte) getBlockState().getBlock();
            AABB b = new AABB(worldPosition).minmax(new AABB(worldPosition.relative(d.getCounterClockWise(), p.largeur() - 1).above(p.hauteur() - 1)));
            return b.inflate(p.largeur() * 0.5 + 0.5, 0.5, p.largeur() * 0.5 + 0.5);
        }
    }
}
