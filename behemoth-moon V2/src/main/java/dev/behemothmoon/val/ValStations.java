package dev.behemothmoon.val;

import dev.behemothmoon.camp.RegionAnvil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * v2.32.0 - the twelve posts (ChatGPT's Val V4, Blocs/postes.json): which block, where the resident stands to work
 * there (the block's centre "left" and "forward" of his feet) and the block's outline when it faces north.
 */
public final class ValStations {

    public record Box(double x0, double y0, double z0, double x1, double y1, double z1) {
        public Box clockwise() {
            return new Box(16 - z1, y0, x0, 16 - z0, y1, x1);
        }
    }

    public record Desk(ValBrain.Job job, String block, boolean existing, double left, double forward, Box box) {
        /** The outline for a post whose face (toward the resident) looks this way. */
        public Box shape(Direction face) {
            Box b = box;
            int turns = switch (face) {
                case EAST -> 1;
                case SOUTH -> 2;
                case WEST -> 3;
                default -> 0;
            };
            for (int i = 0; i < turns; i++) {
                b = b.clockwise();
            }
            return b;
        }

        /** Where the resident's feet go to work at this post (same height as the post). */
        public Vec3 stand(BlockPos pos, Direction face) {
            double dx = -face.getStepX(), dz = -face.getStepZ();
            return new Vec3(pos.getX() + 0.5 - forward * dx - left * dz, pos.getY(), pos.getZ() + 0.5 - forward * dz + left * dx);
        }
    }

    public static final List<Desk> ALL = List.of(
            new Desk(ValBrain.Job.CULTIVATEUR, "grainier_ilun", false, -0.35, 0.815, new Box(1, 0, 2, 15, 12, 14)),
            new Desk(ValBrain.Job.PATRE, "abreuvoir", true, 0.15, 1.0, new Box(0.5, 0, 3, 15.5, 8, 13)),
            new Desk(ValBrain.Job.TISSERAND, "metier_jade", true, -0.2, 0.6535, new Box(1, 0, 3, 15, 13, 12)),
            new Desk(ValBrain.Job.FLEURISTE, "jardiniere_cimes", false, -0.35, 0.8, new Box(1, 0, 2, 15, 8, 14)),
            new Desk(ValBrain.Job.PASSEUR, "borne_gue", false, 0.15, 0.9, new Box(3, 0, 4, 13, 13, 13)),
            new Desk(ValBrain.Job.PECHEUR, "vivier_racines", false, -0.35, 0.8, new Box(1, 0, 1, 15, 11, 15)),
            new Desk(ValBrain.Job.ACCORDEUR, "carillon_echo", false, -0.2, 0.9, new Box(1, 0, 4, 15, 15, 12)),
            new Desk(ValBrain.Job.FORGERON, "enclume_selenite", true, -0.25, 0.85, new Box(1, 0, 4, 15, 14, 12)),
            new Desk(ValBrain.Job.VEILLEUR, "borne_tanieres", false, 0.15, 0.85, new Box(3, 0, 4, 13, 15, 12)),
            new Desk(ValBrain.Job.SOIGNEUR, "vasque_frondes", false, -0.35, 0.8, new Box(2, 0, 2, 14, 11, 14)),
            new Desk(ValBrain.Job.INTENDANT, "pupitre_departs", false, -0.225, 0.75, new Box(1, 0, 1, 15, 13, 15)),
            new Desk(ValBrain.Job.ASTRONOME, "cadran_ilun", false, 0.15, 0.9, new Box(2, 0, 3, 14, 14, 13)),
            // v2.33.0 - the inn's counter and the musicians' stool (ValInnBlocks)
            new Desk(ValBrain.Job.AUBERGISTE, "comptoir_auberge", true, 0.0, 0.970625, new Box(0, 0, 0, 16, 16, 16)),
            new Desk(ValBrain.Job.MUSICIEN, "tabouret_val", true, 0.0, 0.0, new Box(2.5, 0, 2.5, 13.5, 9, 13.5)));

    public static Desk get(ValBrain.Job job) {
        return ALL.get(job.ordinal());
    }

    /**
     * The side of a post that looks at its resident. The new posts and the trough and loom face whoever placed them;
     * the anvils' FACING is where the horn points, to the placer's left (as the vanilla anvil), so their front is one
     * turn counter-clockwise from it.
     */
    public static Direction face(BlockState state) {
        Direction f = state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        return state.getBlock() instanceof RegionAnvil.AnvilBlock ? f.getCounterClockWise() : f;
    }

    private ValStations() {
    }
}
